package com.example.security

import android.content.Context
import android.util.Base64
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.PublicKey
import java.security.SecureRandom
import java.security.interfaces.ECPublicKey
import java.security.spec.ECGenParameterSpec
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

object LinkuppCrypto {
    private const val EC_ALGORITHM = "EC"
    private const val CURVE_NAME = "secp256r1"
    private const val AES_GCM = "AES/GCM/NoPadding"
    private const val GCM_TAG_LENGTH = 128
    private const val SALT = "Linkupp-E2EE-Salt-v1"
    private const val INFO = "Linkupp-E2EE-DM-AES256GCM-v1"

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

    fun generateOrGetLocalKeys(context: Context): Pair<PublicKey, PrivateKey> {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        val sharedPrefs = EncryptedSharedPreferences.create(
            context,
            "linkupp_secure_e2ee_prefs",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )

        val pubB64 = sharedPrefs.getString("e2ee_pub", null)
        val privB64 = sharedPrefs.getString("e2ee_priv", null)

        val kf = KeyFactory.getInstance(EC_ALGORITHM)
        if (pubB64 != null && privB64 != null) {
            try {
                val pubBytes = Base64.decode(pubB64, Base64.NO_WRAP)
                val privBytes = Base64.decode(privB64, Base64.NO_WRAP)
                val pub = kf.generatePublic(X509EncodedKeySpec(pubBytes))
                val priv = kf.generatePrivate(PKCS8EncodedKeySpec(privBytes))
                return Pair(pub, priv)
            } catch (_: Exception) {
                // Fallthrough to regenerate if invalid
            }
        }

        val kpg = KeyPairGenerator.getInstance(EC_ALGORITHM)
        kpg.initialize(ECGenParameterSpec(CURVE_NAME))
        val pair = kpg.generateKeyPair()

        val newPubB64 = Base64.encodeToString(pair.public.encoded, Base64.NO_WRAP)
        val newPrivB64 = Base64.encodeToString(pair.private.encoded, Base64.NO_WRAP)

        sharedPrefs.edit()
            .putString("e2ee_pub", newPubB64)
            .putString("e2ee_priv", newPrivB64)
            .apply()

        return Pair(pair.public, pair.private)
    }

    fun publicKeyToJwk(publicKey: PublicKey): JwkKey {
        val ecPub = publicKey as ECPublicKey
        val w = ecPub.w
        val affineX = w.affineX.toByteArray()
        val affineY = w.affineY.toByteArray()

        val xBytes = fixCoordinateLength(affineX)
        val yBytes = fixCoordinateLength(affineY)

        val xB64 = Base64.encodeToString(xBytes, Base64.NO_WRAP or Base64.URL_SAFE or Base64.NO_PADDING)
        val yB64 = Base64.encodeToString(yBytes, Base64.NO_WRAP or Base64.URL_SAFE or Base64.NO_PADDING)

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
        val xBytes = Base64.decode(jwk.x, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        val yBytes = Base64.decode(jwk.y, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        
        val xBig = java.math.BigInteger(1, xBytes)
        val yBig = java.math.BigInteger(1, yBytes)
        val point = java.security.spec.ECPoint(xBig, yBig)

        val parameters = java.security.AlgorithmParameters.getInstance("EC")
        parameters.init(java.security.spec.ECGenParameterSpec(CURVE_NAME))
        val ecParameters = parameters.getParameterSpec(java.security.spec.ECParameterSpec::class.java)
        
        val pubSpec = java.security.spec.ECPublicKeySpec(point, ecParameters)
        val kf = KeyFactory.getInstance(EC_ALGORITHM)
        return kf.generatePublic(pubSpec)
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

    fun encryptMessageWithJwk(plaintext: String, myPrivateKey: PrivateKey, peerJwk: JwkKey): EncryptedPayload {
        val peerPub = jwkToPublicKey(peerJwk)
        val aesKey = deriveAesKey(myPrivateKey, peerPub)
        val cipher = Cipher.getInstance(AES_GCM)
        val iv = ByteArray(12)
        SecureRandom().nextBytes(iv)
        val spec = GCMParameterSpec(GCM_TAG_LENGTH, iv)
        cipher.init(Cipher.ENCRYPT_MODE, aesKey, spec)
        val ctBytes = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))

        return EncryptedPayload(
            ct = Base64.encodeToString(ctBytes, Base64.NO_WRAP),
            iv = Base64.encodeToString(iv, Base64.NO_WRAP)
        )
    }

    fun decryptMessage(ctB64: String, ivB64: String, myPrivateKey: PrivateKey, peerJwk: JwkKey): String {
        val peerPub = jwkToPublicKey(peerJwk)
        val aesKey = deriveAesKey(myPrivateKey, peerPub)
        val cipher = Cipher.getInstance(AES_GCM)
        val iv = Base64.decode(ivB64, Base64.DEFAULT)
        val ct = Base64.decode(ctB64, Base64.DEFAULT)
        val spec = GCMParameterSpec(GCM_TAG_LENGTH, iv)
        cipher.init(Cipher.DECRYPT_MODE, aesKey, spec)
        val plainBytes = cipher.doFinal(ct)
        return String(plainBytes, Charsets.UTF_8)
    }
}
