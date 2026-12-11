package com.example.security

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigInteger
import java.security.AlgorithmParameters
import java.security.GeneralSecurityException
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.PublicKey
import java.security.SecureRandom
import java.security.interfaces.ECPublicKey
import java.security.spec.ECGenParameterSpec
import java.security.spec.ECParameterSpec
import java.security.spec.ECPoint
import java.security.spec.ECPublicKeySpec
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

typealias E2eeCryptoManager = LinkuppCrypto

object LinkuppCrypto {
    private const val PREFS_FILE = "linkupp_secure_e2ee_prefs"
    private const val KEY_ACTIVE_BUNDLE_PREFIX = "e2ee_bundle_"
    private const val KEY_KEYRING_PREFIX = "e2ee_keyring_"

    // Legacy non-UID keys (read-only migration candidate when matching Firestore e2ee_keys/{uid})
    private const val LEGACY_PUB_KEY = "e2ee_pub"
    private const val LEGACY_PRIV_KEY = "e2ee_priv"

    private const val EC_ALGORITHM = "EC"
    private const val CURVE_NAME = "secp256r1"
    private const val AES_GCM = "AES/GCM/NoPadding"
    private const val GCM_TAG_LENGTH = 128
    private const val SALT = "Linkupp-E2EE-Salt-v1"
    private const val INFO = "Linkupp-E2EE-DM-AES256GCM-v1"

    private const val JWK_BASE64_FLAGS = Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP

    private val prefsLock = Any()
    private val keyLock = Any()

    @Volatile
    private var cachedPrefs: SharedPreferences? = null

    private val cachedEcParams: ECParameterSpec by lazy {
        val parameters = AlgorithmParameters.getInstance(EC_ALGORITHM)
        parameters.init(ECGenParameterSpec(CURVE_NAME))
        parameters.getParameterSpec(ECParameterSpec::class.java)
    }

    private val secureRandom = SecureRandom()

    // 3-Tier In-Memory Caches (+ parsed peer PublicKey cache)
    private val identityCache = ConcurrentHashMap<String, IdentityBundle>()
    private val keyringCache = ConcurrentHashMap<String, List<IdentityBundle>>()
    private val sharedSecretCache = ConcurrentHashMap<String, SecretKey>()
    private val plaintextCache = ConcurrentHashMap<String, String>()
    private val peerPublicKeyCache = ConcurrentHashMap<String, PublicKey>()

    data class EncryptedPayload(
        val ct: String,
        val iv: String,
        val senderPub: String = "",
        val recipientPub: String = ""
    )

    data class JwkKey(
        val kty: String = "EC",
        val crv: String = "P-256",
        val x: String,
        val y: String
    ) {
        fun toJsonString(): String {
            return "{\"kty\":\"$kty\",\"crv\":\"$crv\",\"x\":\"$x\",\"y\":\"$y\"}"
        }
    }

    data class IdentityBundle(
        val uid: String,
        val publicKey: PublicKey,
        val privateKey: PrivateKey,
        val jwk: JwkKey,
        val fingerprint: String,
        val pubEncodedB64: String,
        val privEncodedB64: String,
        val createdAtMs: Long = System.currentTimeMillis()
    )

    fun clearMemoryCachesForSignOut() {
        identityCache.clear()
        keyringCache.clear()
        sharedSecretCache.clear()
        plaintextCache.clear()
        peerPublicKeyCache.clear()
    }

    private fun getEncryptedPrefs(context: Context): SharedPreferences {
        cachedPrefs?.let { return it }
        synchronized(prefsLock) {
            cachedPrefs?.let { return it }
            val appCtx = context.applicationContext
            val masterKey = MasterKey.Builder(appCtx)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            return EncryptedSharedPreferences.create(
                appCtx,
                PREFS_FILE,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            ).also { cachedPrefs = it }
        }
    }

    /**
     * Loads or creates the per-UID P-256 identity bundle ("e2ee_bundle_<uid>") and ensures it is
     * recorded in the user's historical keyring ("e2ee_keyring_<uid>").
     * MUST be called off the Main thread.
     */
    fun getOrCreateIdentityBundle(context: Context, uid: String): IdentityBundle {
        require(uid.isNotBlank()) { "Firebase UID must not be blank for E2EE identity storage" }
        identityCache[uid]?.let { return it }

        synchronized(keyLock) {
            identityCache[uid]?.let { return it }
            val prefs = getEncryptedPrefs(context)
            val bundleKey = "$KEY_ACTIVE_BUNDLE_PREFIX$uid"
            val existingRaw = prefs.getString(bundleKey, null)

            if (!existingRaw.isNullOrBlank()) {
                val parsed = parseBundleJson(uid, existingRaw)
                if (parsed != null) {
                    val updatedRing = appendBundleToKeyring(prefs, uid, parsed)
                    keyringCache[uid] = updatedRing
                    identityCache[uid] = parsed
                    return parsed
                }
            }

            // Generate brand-new P-256 keypair strictly scoped to this UID
            val kpg = KeyPairGenerator.getInstance(EC_ALGORITHM)
            kpg.initialize(ECGenParameterSpec(CURVE_NAME))
            val pair = kpg.generateKeyPair()
            val jwk = publicKeyToJwk(pair.public)
            val bundle = IdentityBundle(
                uid = uid,
                publicKey = pair.public,
                privateKey = pair.private,
                jwk = jwk,
                fingerprint = calculateFingerprint(jwk),
                pubEncodedB64 = Base64.encodeToString(pair.public.encoded, Base64.NO_WRAP),
                privEncodedB64 = Base64.encodeToString(pair.private.encoded, Base64.NO_WRAP),
                createdAtMs = System.currentTimeMillis()
            )

            prefs.edit()
                .putString(bundleKey, serializeBundleJson(bundle).toString())
                .apply()

            val updatedRing = appendBundleToKeyring(prefs, uid, bundle)
            keyringCache[uid] = updatedRing
            identityCache[uid] = bundle
            return bundle
        }
    }

    /**
     * Checks if this device already holds the matching private key for [remoteJwk] (either in
     * "e2ee_bundle_<uid>", "e2ee_keyring_<uid>", or matching legacy pre-UID keys) and promotes it
     * to the active bundle for [uid]. Returns null if no local private key matches [remoteJwk].
     * MUST be called off the Main thread.
     */
    fun findAndActivateMatchingBundle(
        context: Context,
        uid: String,
        remoteJwk: JwkKey
    ): IdentityBundle? {
        require(uid.isNotBlank()) { "Firebase UID must not be blank" }
        synchronized(keyLock) {
            val prefs = getEncryptedPrefs(context)
            val bundleKey = "$KEY_ACTIVE_BUNDLE_PREFIX$uid"

            // 1. Check active bundle
            prefs.getString(bundleKey, null)?.let { raw ->
                parseBundleJson(uid, raw)?.let { active ->
                    if (active.jwk.x == remoteJwk.x && active.jwk.y == remoteJwk.y) {
                        identityCache[uid] = active
                        keyringCache[uid] = appendBundleToKeyring(prefs, uid, active)
                        return active
                    }
                }
            }

            // 2. Check historical keyring for this UID
            val ring = readKeyringFromPrefs(prefs, uid)
            val matchInRing = ring.firstOrNull { it.jwk.x == remoteJwk.x && it.jwk.y == remoteJwk.y }
            if (matchInRing != null) {
                prefs.edit()
                    .putString(bundleKey, serializeBundleJson(matchInRing).toString())
                    .apply()
                identityCache[uid] = matchInRing
                keyringCache[uid] = ring
                return matchInRing
            }

            // 3. Read-only migration from legacy non-UID keys ONLY if public (x, y) matches Firestore
            val legacyPub = prefs.getString(LEGACY_PUB_KEY, null)
            val legacyPriv = prefs.getString(LEGACY_PRIV_KEY, null)
            if (!legacyPub.isNullOrBlank() && !legacyPriv.isNullOrBlank()) {
                val legacyBundle = buildBundleFromBase64(uid, legacyPub, legacyPriv, System.currentTimeMillis())
                if (legacyBundle != null && legacyBundle.jwk.x == remoteJwk.x && legacyBundle.jwk.y == remoteJwk.y) {
                    prefs.edit()
                        .putString(bundleKey, serializeBundleJson(legacyBundle).toString())
                        .apply()
                    val updatedRing = appendBundleToKeyring(prefs, uid, legacyBundle)
                    keyringCache[uid] = updatedRing
                    identityCache[uid] = legacyBundle
                    return legacyBundle
                }
            }

            return null
        }
    }

    /**
     * Returns all historical + active identity bundles for [uid] from memory cache or
     * "e2ee_keyring_<uid>". MUST be called off the Main thread.
     */
    fun getKeyring(context: Context, uid: String): List<IdentityBundle> {
        if (uid.isBlank()) return emptyList()
        keyringCache[uid]?.let { return it }

        synchronized(keyLock) {
            keyringCache[uid]?.let { return it }
            val prefs = getEncryptedPrefs(context)
            val active = getOrCreateIdentityBundle(context, uid)
            val ring = appendBundleToKeyring(prefs, uid, active)
            keyringCache[uid] = ring
            return ring
        }
    }

    /**
     * Verifies that [bundle] actually holds the matching private key for its public JWK before
     * allowing upload to Firestore e2ee_keys/{uid}.
     */
    fun verifyBundlePrivateMatchesPublic(bundle: IdentityBundle): Boolean {
        return runCatching {
            val recomputedJwk = publicKeyToJwk(bundle.publicKey)
            if (recomputedJwk.x != bundle.jwk.x || recomputedJwk.y != bundle.jwk.y) return false
            // Verify ECDH self-agreement succeeds with the held private key
            val ka = KeyAgreement.getInstance("ECDH")
            ka.init(bundle.privateKey)
            ka.doPhase(bundle.publicKey, true)
            ka.generateSecret().isNotEmpty()
        }.getOrDefault(false)
    }

    private fun readKeyringFromPrefs(prefs: SharedPreferences, uid: String): List<IdentityBundle> {
        val ringKey = "$KEY_KEYRING_PREFIX$uid"
        val raw = prefs.getString(ringKey, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val list = ArrayList<IdentityBundle>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                parseBundleJsonObject(uid, obj)?.let { list.add(it) }
            }
            list
        }.getOrElse { emptyList() }
    }

    private fun appendBundleToKeyring(
        prefs: SharedPreferences,
        uid: String,
        bundle: IdentityBundle
    ): List<IdentityBundle> {
        val current = readKeyringFromPrefs(prefs, uid)
        val alreadyPresent = current.any { it.jwk.x == bundle.jwk.x && it.jwk.y == bundle.jwk.y }
        if (alreadyPresent) return current

        val updated = listOf(bundle) + current
        val arr = JSONArray()
        updated.forEach { arr.put(serializeBundleJson(it)) }
        prefs.edit().putString("$KEY_KEYRING_PREFIX$uid", arr.toString()).apply()
        return updated
    }

    private fun serializeBundleJson(bundle: IdentityBundle): JSONObject {
        return JSONObject().apply {
            put("pub", bundle.pubEncodedB64)
            put("priv", bundle.privEncodedB64)
            put("x", bundle.jwk.x)
            put("y", bundle.jwk.y)
            put("createdAt", bundle.createdAtMs)
        }
    }

    private fun parseBundleJson(uid: String, raw: String): IdentityBundle? {
        return runCatching {
            parseBundleJsonObject(uid, JSONObject(raw))
        }.getOrNull()
    }

    private fun parseBundleJsonObject(uid: String, obj: JSONObject): IdentityBundle? {
        val pubB64 = obj.optString("pub", "")
        val privB64 = obj.optString("priv", "")
        val createdAt = obj.optLong("createdAt", System.currentTimeMillis())
        if (pubB64.isBlank() || privB64.isBlank()) return null
        return buildBundleFromBase64(uid, pubB64, privB64, createdAt)
    }

    private fun buildBundleFromBase64(
        uid: String,
        pubB64: String,
        privB64: String,
        createdAtMs: Long
    ): IdentityBundle? {
        return runCatching {
            val kf = KeyFactory.getInstance(EC_ALGORITHM)
            val pubBytes = Base64.decode(pubB64, Base64.NO_WRAP)
            val privBytes = Base64.decode(privB64, Base64.NO_WRAP)
            val pub = kf.generatePublic(X509EncodedKeySpec(pubBytes))
            val priv = kf.generatePrivate(PKCS8EncodedKeySpec(privBytes))
            val jwk = publicKeyToJwk(pub)
            IdentityBundle(
                uid = uid,
                publicKey = pub,
                privateKey = priv,
                jwk = jwk,
                fingerprint = calculateFingerprint(jwk),
                pubEncodedB64 = pubB64,
                privEncodedB64 = privB64,
                createdAtMs = createdAtMs
            )
        }.getOrNull()
    }

    fun publicKeyToJwk(publicKey: PublicKey): JwkKey {
        val ecPub = publicKey as ECPublicKey
        val w = ecPub.w
        val xBytes = fixCoordinateLength(w.affineX.toByteArray())
        val yBytes = fixCoordinateLength(w.affineY.toByteArray())

        val xB64 = Base64.encodeToString(xBytes, JWK_BASE64_FLAGS)
        val yB64 = Base64.encodeToString(yBytes, JWK_BASE64_FLAGS)
        return JwkKey(x = xB64, y = yB64)
    }

    private fun fixCoordinateLength(bytes: ByteArray): ByteArray {
        if (bytes.size == 32) return bytes
        if (bytes.size > 32) {
            return bytes.copyOfRange(bytes.size - 32, bytes.size)
        }
        val padded = ByteArray(32)
        System.arraycopy(bytes, 0, padded, 32 - bytes.size, bytes.size)
        return padded
    }

    fun jwkToPublicKey(jwk: JwkKey): PublicKey {
        val cacheKey = "${jwk.x}:${jwk.y}"
        peerPublicKeyCache[cacheKey]?.let { return it }

        val xBytes = fixCoordinateLength(Base64.decode(jwk.x, JWK_BASE64_FLAGS))
        val yBytes = fixCoordinateLength(Base64.decode(jwk.y, JWK_BASE64_FLAGS))

        val xBig = BigInteger(1, xBytes)
        val yBig = BigInteger(1, yBytes)
        val point = ECPoint(xBig, yBig)

        val pubSpec = ECPublicKeySpec(point, cachedEcParams)
        val kf = KeyFactory.getInstance(EC_ALGORITHM)
        val pub = kf.generatePublic(pubSpec)
        return peerPublicKeyCache.putIfAbsent(cacheKey, pub) ?: pub
    }

    fun calculateFingerprint(jwk: JwkKey): String {
        val canonicalJson = jwk.toJsonString()
        val digest = MessageDigest.getInstance("SHA-256").digest(canonicalJson.toByteArray(Charsets.UTF_8))
        val sb = StringBuilder()
        for (i in 0 until 4) {
            if (i > 0) sb.append(" · ")
            val b1 = digest[i * 2].toInt() and 0xFF
            val b2 = digest[i * 2 + 1].toInt() and 0xFF
            sb.append(String.format("%02X%02X", b1, b2))
        }
        return sb.toString()
    }

    fun deriveAesKey(privateKey: PrivateKey, peerPublicKey: PublicKey): SecretKey {
        val keyAgreement = KeyAgreement.getInstance("ECDH")
        keyAgreement.init(privateKey)
        keyAgreement.doPhase(peerPublicKey, true)
        val rawSecret = keyAgreement.generateSecret()
        val sharedSecret = fixCoordinateLength(rawSecret)
        return hkdfSha256(sharedSecret, SALT.toByteArray(Charsets.UTF_8), INFO.toByteArray(Charsets.UTF_8), 32)
    }

    private fun getOrDeriveAesKey(myBundle: IdentityBundle, peerJwk: JwkKey): SecretKey {
        val cacheKey = "${myBundle.jwk.x}:${peerJwk.x}"
        sharedSecretCache[cacheKey]?.let { return it }

        val peerPub = jwkToPublicKey(peerJwk)
        val derived = deriveAesKey(myBundle.privateKey, peerPub)
        return sharedSecretCache.putIfAbsent(cacheKey, derived) ?: derived
    }

    private fun hkdfSha256(secret: ByteArray, salt: ByteArray, info: ByteArray, length: Int): SecretKey {
        val mac = Mac.getInstance("HmacSHA256")
        val prk = if (salt.isEmpty()) {
            SecretKeySpec(ByteArray(32), "HmacSHA256")
        } else {
            mac.init(SecretKeySpec(salt, "HmacSHA256"))
            SecretKeySpec(mac.doFinal(secret), "HmacSHA256")
        }

        mac.init(prk)
        mac.update(info)
        mac.update(1.toByte())
        val okm = mac.doFinal()
        val aesBytes = okm.copyOf(length)
        return SecretKeySpec(aesBytes, "AES")
    }

    private fun encryptWithAesKey(plaintext: String, aesKey: SecretKey): EncryptedPayload {
        val cipher = Cipher.getInstance(AES_GCM)
        val iv = ByteArray(12)
        secureRandom.nextBytes(iv)
        val spec = GCMParameterSpec(GCM_TAG_LENGTH, iv)
        cipher.init(Cipher.ENCRYPT_MODE, aesKey, spec)
        val ctBytes = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))

        return EncryptedPayload(
            ct = Base64.encodeToString(ctBytes, Base64.NO_WRAP),
            iv = Base64.encodeToString(iv, Base64.NO_WRAP)
        )
    }

    private fun decryptWithAesKey(ctB64: String, ivB64: String, aesKey: SecretKey): String {
        val cipher = Cipher.getInstance(AES_GCM)
        val iv = Base64.decode(ivB64, Base64.NO_WRAP)
        val ct = Base64.decode(ctB64, Base64.NO_WRAP)
        val spec = GCMParameterSpec(GCM_TAG_LENGTH, iv)
        cipher.init(Cipher.DECRYPT_MODE, aesKey, spec)
        val plainBytes = cipher.doFinal(ct)
        return String(plainBytes, Charsets.UTF_8)
    }

    fun parseJwk(raw: Any?): JwkKey? {
        return when (raw) {
            is String -> {
                if (raw.isBlank()) return null
                runCatching {
                    val obj = JSONObject(raw)
                    val x = obj.optString("x", "")
                    val y = obj.optString("y", "")
                    if (x.isBlank() || y.isBlank()) null else JwkKey(x = x, y = y)
                }.getOrNull()
            }
            is Map<*, *> -> {
                val x = raw["x"] as? String ?: return null
                val y = raw["y"] as? String ?: return null
                if (x.isBlank() || y.isBlank()) null else JwkKey(x = x, y = y)
            }
            else -> null
        }
    }

    fun encryptDirectMessage(
        plaintext: String,
        myBundle: IdentityBundle,
        peerJwk: JwkKey
    ): EncryptedPayload {
        val aesKey = getOrDeriveAesKey(myBundle, peerJwk)
        val base = encryptWithAesKey(plaintext, aesKey)
        return EncryptedPayload(
            ct = base.ct,
            iv = base.iv,
            senderPub = myBundle.jwk.toJsonString(),
            recipientPub = peerJwk.toJsonString()
        )
    }

    /**
     * Decrypts a direct message using the 3-tier cache:
     * 1. Plaintext cache ("$messageId:$iv")
     * 2. Active identity bundle + cached derived AES-256 secret
     * 3. Historical keyring fallback matching senderPub or recipientPub (plus any remaining keys)
     * MUST be called off the Main thread.
     */
    fun decryptDirectMessage(
        messageId: String,
        e2eePayload: Map<*, *>,
        senderId: String,
        myUid: String,
        myActiveBundle: IdentityBundle,
        keyring: List<IdentityBundle>,
        fallbackPeerJwk: JwkKey? = null
    ): String {
        val ct = e2eePayload["ct"] as? String ?: return "🔒 [Missing ciphertext]"
        val iv = e2eePayload["iv"] as? String ?: return "🔒 [Missing IV]"

        val plaintextKey = "$messageId:$iv"
        plaintextCache[plaintextKey]?.let { return it }

        val senderPubJwk = parseJwk(e2eePayload["senderPub"])
        val recipientPubJwk = parseJwk(e2eePayload["recipientPub"])

        val isOutgoing = senderId == myUid
        val peerJwk = (if (isOutgoing) recipientPubJwk else senderPubJwk)
            ?: fallbackPeerJwk
            ?: return "🔒 [Encrypted message — missing peer public key]"
        val myTargetJwk = if (isOutgoing) senderPubJwk else recipientPubJwk

        // Build ordered candidate key list: active -> keyring matching sender/recipient pub -> remaining keyring
        val candidates = ArrayList<IdentityBundle>(keyring.size + 1)
        candidates.add(myActiveBundle)

        val matchedHistorical = keyring.filter { hist ->
            (hist.jwk.x != myActiveBundle.jwk.x || hist.jwk.y != myActiveBundle.jwk.y) &&
                ((myTargetJwk != null && hist.jwk.x == myTargetJwk.x && hist.jwk.y == myTargetJwk.y) ||
                    (senderPubJwk != null && hist.jwk.x == senderPubJwk.x && hist.jwk.y == senderPubJwk.y) ||
                    (recipientPubJwk != null && hist.jwk.x == recipientPubJwk.x && hist.jwk.y == recipientPubJwk.y))
        }
        candidates.addAll(matchedHistorical)

        val otherHistorical = keyring.filter { hist ->
            (hist.jwk.x != myActiveBundle.jwk.x || hist.jwk.y != myActiveBundle.jwk.y) &&
                matchedHistorical.none { it.jwk.x == hist.jwk.x && it.jwk.y == hist.jwk.y }
        }
        candidates.addAll(otherHistorical)

        for (candidate in candidates) {
            try {
                val aesKey = getOrDeriveAesKey(candidate, peerJwk)
                val decrypted = decryptWithAesKey(ct, iv, aesKey)
                plaintextCache.putIfAbsent(plaintextKey, decrypted)
                return decrypted
            } catch (_: AEADBadTagException) {
                // Key mismatch — try next historical key in keyring
            } catch (_: GeneralSecurityException) {
                // Try next historical key in keyring
            }
        }

        return "🔒 [Encrypted with an older or mismatched key]"
    }

    fun cacheOptimisticPlaintext(messageId: String, iv: String, plaintext: String) {
        if (messageId.isNotBlank() && iv.isNotBlank()) {
            plaintextCache["$messageId:$iv"] = plaintext
        }
    }
}
