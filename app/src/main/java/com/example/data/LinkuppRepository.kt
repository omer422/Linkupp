package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.example.data.local.CallRecordEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ContactEntity
import com.example.data.local.ConversationEntity
import com.example.data.local.LinkuppDao
import com.example.data.local.LinkuppDatabase
import com.example.data.local.MeshPeerEntity
import com.example.data.local.StatusUpdateEntity
import com.example.data.local.StoryActivityEntity
import com.example.data.preferences.LinkuppPreferences
import com.example.data.preferences.UserSessionPrefs
import com.example.security.E2eeCryptoManager
import com.example.security.LinkuppCrypto
import com.example.ui.theme.ChatFontSize
import com.example.ui.theme.LinkuppPaletteId
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

@OptIn(ExperimentalCoroutinesApi::class)
class LinkuppRepository(
    private val context: Context,
    private val dao: LinkuppDao,
    private val prefs: LinkuppPreferences
) {
    // Explicitly targets the "(default)" Firestore database for project_id in google-services.json
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
    private val auth = Firebase.auth
    private val backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _listenerErrors = MutableSharedFlow<FirebaseFirestoreException>(extraBufferCapacity = 16)
    val listenerErrors: SharedFlow<FirebaseFirestoreException> = _listenerErrors.asSharedFlow()

    private val lastClientTs = AtomicLong(0L)
    private val existingThreadIds = ConcurrentHashMap.newKeySet<String>()
    private val peerJwkCache = ConcurrentHashMap<String, LinkuppCrypto.JwkKey>()
    private val refreshedPeerKeys = ConcurrentHashMap.newKeySet<String>()
    private val timeFormatter: ThreadLocal<SimpleDateFormat> = ThreadLocal.withInitial {
        SimpleDateFormat("HH:mm", Locale.getDefault())
    }

    fun nextClientTimestampMs(): Long {
        while (true) {
            val prev = lastClientTs.get()
            val next = maxOf(System.currentTimeMillis(), prev + 1L)
            if (lastClientTs.compareAndSet(prev, next)) return next
        }
    }

    private fun reportListenerError(tag: String, error: FirebaseFirestoreException) {
        Log.e(tag, "Firestore listener error [${error.code}]: ${error.message}", error)
        if (auth.currentUser != null) {
            _listenerErrors.tryEmit(error)
        }
    }

    private val currentUidFlow: Flow<String?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser?.uid)
        }
        auth.addAuthStateListener(listener)
        trySend(auth.currentUser?.uid)
        awaitClose { auth.removeAuthStateListener(listener) }
    }.distinctUntilChanged()

    val sessionPrefs: Flow<UserSessionPrefs> = prefs.prefsFlow
    val callRecords: Flow<List<CallRecordEntity>> = dao.observeCallRecords()
    val statusUpdates: Flow<List<StatusUpdateEntity>> = dao.observeStatusUpdates()
    val meshPeers: Flow<List<MeshPeerEntity>> = dao.observeMeshPeers()
    val totalMessageCount: Flow<Int> = dao.observeMessageCount()

    // Live accepted contacts stream from Firestore contacts/{uid}/list
    val contacts: Flow<List<ContactEntity>> = currentUidFlow.flatMapLatest { uid ->
        if (uid == null) flowOf(emptyList()) else observeAcceptedContacts(uid)
    }

    // Live incoming pending contact requests from Firestore contact_requests
    val incomingContactRequests: Flow<List<ContactRequestUi>> = currentUidFlow.flatMapLatest { uid ->
        if (uid == null) flowOf(emptyList()) else observeIncomingRequests(uid)
    }

    // Live outgoing pending request recipient UIDs
    val outgoingPendingRequestIds: Flow<Set<String>> = currentUidFlow.flatMapLatest { uid ->
        if (uid == null) flowOf(emptySet()) else observeOutgoingRequestIds(uid)
    }

    // Live 1:1 threads stream from Firestore threads (decrypted locally in memory)
    val conversations: Flow<List<ConversationEntity>> = currentUidFlow.flatMapLatest { uid ->
        if (uid == null) flowOf(emptyList()) else observeUserThreads(uid)
    }

    suspend fun ensureSeeded() {
        LinkuppDatabase.seedIfEmpty(dao)
    }

    private fun requireNetworkOrThrow() {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        val network = cm.activeNetwork
        val caps = cm.getNetworkCapabilities(network)
        val hasInternet = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        if (!hasInternet) {
            throw IOException("No internet connection. Please check your Wi-Fi or mobile data and try again.")
        }
    }

    private fun deriveInitials(name: String): String {
        return name.trim()
            .split(" ", "_", ".")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.take(1).uppercase() }
            .ifBlank { "U" }
    }

    fun threadIdFor(uidA: String, uidB: String): String {
        return listOf(uidA, uidB).sorted().joinToString("_")
    }

    suspend fun persistUserAndE2eeKeys(user: FirebaseUser) = withContext(Dispatchers.IO) {
        requireNetworkOrThrow()

        val email = user.email ?: ""
        val username = user.displayName?.takeIf { it.isNotBlank() }
            ?: if (email.contains("@")) email.substringBefore("@") else "User"

        prefs.ensureDisplayName(username)

        // 1. Write user profile to users/{uid} in "(default)" Firestore database
        val userMap = hashMapOf<String, Any>(
            "username" to username,
            "email" to email,
            "avatarColor" to "#00F0FF",
            "presenceStatus" to "online",
            "createdAt" to Timestamp.now(),
            "updatedAt" to Timestamp.now()
        )
        Log.d("LinkuppFirestore", "Writing users/${user.uid} to FirebaseFirestore.getInstance() [(default)]...")
        try {
            withTimeout(12_000L) {
                firestore.collection("users")
                    .document(user.uid)
                    .set(userMap, SetOptions.merge())
                    .await()
            }
        } catch (_: TimeoutCancellationException) {
            throw IOException("Connection timed out while saving your profile. Please check your internet connection and try again.")
        }
        Log.d("LinkuppFirestore", "Successfully wrote users/${user.uid}")

        // 2. Load/create per-UID P-256 keypair in EncryptedSharedPreferences and sync e2ee_keys/{uid} safely
        val remoteKeyDoc = try {
            withTimeout(10_000L) {
                firestore.collection("e2ee_keys").document(user.uid).get().await()
            }
        } catch (_: TimeoutCancellationException) {
            throw IOException("Connection timed out while checking your encryption key. Please check your internet connection and try again.")
        }

        val remoteIdentityMap = remoteKeyDoc.get("identityKey") as? Map<*, *>
        val remoteJwk = if (remoteKeyDoc.exists()) {
            val rx = (remoteIdentityMap?.get("x") as? String) ?: remoteKeyDoc.getString("x")
            val ry = (remoteIdentityMap?.get("y") as? String) ?: remoteKeyDoc.getString("y")
            if (!rx.isNullOrBlank() && !ry.isNullOrBlank()) LinkuppCrypto.JwkKey(x = rx, y = ry) else null
        } else {
            null
        }

        // Check if we already hold a matching private key in e2ee_bundle_<uid>, e2ee_keyring_<uid>, or legacy store
        val matchedRemoteBundle = if (remoteJwk != null) {
            withContext(Dispatchers.Default) {
                E2eeCryptoManager.findAndActivateMatchingBundle(context, user.uid, remoteJwk)
            }
        } else {
            null
        }

        val activeBundle = matchedRemoteBundle ?: withContext(Dispatchers.Default) {
            E2eeCryptoManager.getOrCreateIdentityBundle(context, user.uid)
        }

        // Only upload e2ee_keys/{uid} if remote is missing or differs AND this device actually holds the matching private key
        val remoteNeedsUpdate = remoteJwk == null ||
            remoteJwk.x != activeBundle.jwk.x ||
            remoteJwk.y != activeBundle.jwk.y

        if (remoteNeedsUpdate) {
            val privateMatchesPublic = withContext(Dispatchers.Default) {
                E2eeCryptoManager.verifyBundlePrivateMatchesPublic(activeBundle)
            }
            if (!privateMatchesPublic) {
                throw IllegalStateException("Local E2EE private/public key verification failed.")
            }

            val identityKeyMap = hashMapOf<String, Any>(
                "kty" to activeBundle.jwk.kty,
                "crv" to activeBundle.jwk.crv,
                "x" to activeBundle.jwk.x,
                "y" to activeBundle.jwk.y
            )
            val e2eeData = hashMapOf<String, Any>(
                "identityKey" to identityKeyMap,
                "fingerprint" to activeBundle.fingerprint,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!remoteKeyDoc.exists()) {
                e2eeData["createdAt"] = FieldValue.serverTimestamp()
            }
            Log.d("LinkuppFirestore", "Writing e2ee_keys/${user.uid} (fingerprint=${activeBundle.fingerprint})...")
            try {
                withTimeout(12_000L) {
                    firestore.collection("e2ee_keys")
                        .document(user.uid)
                        .set(e2eeData, SetOptions.merge())
                        .await()
                }
            } catch (_: TimeoutCancellationException) {
                throw IOException("Connection timed out while saving your encryption key. Please check your internet connection and try again.")
            }
            Log.d("LinkuppFirestore", "Successfully wrote e2ee_keys/${user.uid}")
        } else {
            Log.d("LinkuppFirestore", "Verified existing e2ee_keys/${user.uid} matches local per-UID private key; skipped overwrite.")
        }
    }

    suspend fun signIn(email: String, password: String): FirebaseUser = withContext(Dispatchers.IO) {
        requireNetworkOrThrow()
        val result = auth.signInWithEmailAndPassword(email, password).await()
        val user = result.user ?: throw IllegalStateException("Firebase user is null after sign in")
        persistUserAndE2eeKeys(user)
        user
    }

    suspend fun signInWithGoogleIdToken(idToken: String): FirebaseUser = withContext(Dispatchers.IO) {
        requireNetworkOrThrow()
        val result = auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await()
        val user = result.user ?: throw IllegalStateException("Firebase user is null after Google sign in")
        persistUserAndE2eeKeys(user)
        user
    }

    suspend fun signUp(email: String, password: String): Pair<FirebaseUser, String?> = withContext(Dispatchers.IO) {
        requireNetworkOrThrow()
        val result = auth.createUserWithEmailAndPassword(email, password).await()
        val user = result.user ?: throw IllegalStateException("Firebase user is null after sign up")

        var verificationError: String? = null
        try {
            user.sendEmailVerification().await()
            Log.d("LinkuppAuth", "Verification email sent to $email")
        } catch (e: Exception) {
            Log.e("LinkuppAuth", "sendEmailVerification failed: ${e.message}", e)
            verificationError = e.localizedMessage ?: e.message ?: "Failed to send verification email"
        }

        // Write users/{uid} and e2ee_keys/{uid} without swallowing Firestore exceptions
        persistUserAndE2eeKeys(user)

        Pair(user, verificationError)
    }

    suspend fun sendPasswordResetEmail(email: String): Result<Unit> = withContext(Dispatchers.IO) {
        return@withContext try {
            requireNetworkOrThrow()
            auth.sendPasswordResetEmail(email.trim()).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("LinkuppAuth", "Password reset error: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun resendEmailVerification(): Result<String> = withContext(Dispatchers.IO) {
        return@withContext try {
            requireNetworkOrThrow()
            val user = auth.currentUser ?: throw IllegalStateException("No signed-in user")
            user.sendEmailVerification().await()
            val emailLabel = user.email?.takeIf { it.isNotBlank() } ?: "your email"
            Result.success("Verification email sent to $emailLabel! Please check your inbox.")
        } catch (e: Exception) {
            Log.e("LinkuppAuth", "Resend verification error: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun reloadUserEmailVerified(): Result<Boolean> = withContext(Dispatchers.IO) {
        return@withContext try {
            requireNetworkOrThrow()
            val user = auth.currentUser ?: return@withContext Result.success(false)
            user.reload().await()
            Result.success(auth.currentUser?.isEmailVerified ?: false)
        } catch (e: Exception) {
            Log.e("LinkuppAuth", "Failed to reload auth user: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun onAuthSuccess(user: FirebaseUser?) {
        if (user != null) {
            persistUserAndE2eeKeys(user)
        }
    }

    // --- PHASE 2: CONTACTS & USER DIRECTORY ---

    private fun observeAcceptedContacts(myUid: String): Flow<List<ContactEntity>> = callbackFlow {
        val reg = firestore.collection("contacts")
            .document(myUid)
            .collection("list")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    reportListenerError("LinkuppContacts", error)
                    return@addSnapshotListener
                }
                val items = snapshot?.documents?.map { doc ->
                    val peerUid = doc.getString("uid") ?: doc.id
                    val username = doc.getString("username").orEmpty().ifBlank {
                        doc.getString("email")?.substringBefore("@") ?: "User"
                    }
                    val email = doc.getString("email").orEmpty()
                    val presence = doc.getString("presenceStatus") ?: "online"
                    val handle = if (email.isNotBlank()) email else "@$username"
                    ContactEntity(
                        id = peerUid,
                        name = username,
                        handle = handle,
                        initials = deriveInitials(username),
                        avatarUrl = null,
                        subtitle = "E2EE key verified",
                        statusKind = presence,
                        isPendingRequest = false,
                        isAdded = true
                    )
                }?.sortedBy { it.name.lowercase() } ?: emptyList()
                trySend(items)
            }
        awaitClose { reg.remove() }
    }

    private fun observeIncomingRequests(myUid: String): Flow<List<ContactRequestUi>> = callbackFlow {
        val reg = firestore.collection("contact_requests")
            .whereEqualTo("toUserId", myUid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    reportListenerError("LinkuppContacts", error)
                    return@addSnapshotListener
                }
                val items = snapshot?.documents
                    ?.filter { it.getString("status") == "pending" }
                    ?.map { doc ->
                        val fromUid = doc.getString("fromUserId").orEmpty()
                        val fromUsername = doc.getString("fromUsername").orEmpty().ifBlank {
                            doc.getString("fromEmail")?.substringBefore("@") ?: "User"
                        }
                        val fromEmail = doc.getString("fromEmail").orEmpty()
                        ContactRequestUi(
                            requestId = doc.id,
                            fromUserId = fromUid,
                            fromUsername = fromUsername,
                            fromEmail = fromEmail,
                            initials = deriveInitials(fromUsername)
                        )
                    } ?: emptyList()
                trySend(items)
            }
        awaitClose { reg.remove() }
    }

    private fun observeOutgoingRequestIds(myUid: String): Flow<Set<String>> = callbackFlow {
        val reg = firestore.collection("contact_requests")
            .whereEqualTo("fromUserId", myUid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    reportListenerError("LinkuppContacts", error)
                    return@addSnapshotListener
                }
                val ids = snapshot?.documents
                    ?.filter { it.getString("status") == "pending" }
                    ?.mapNotNull { it.getString("toUserId") }
                    ?.toSet() ?: emptySet()
                trySend(ids)
            }
        awaitClose { reg.remove() }
    }

    suspend fun searchUsers(query: String): List<UserDirectoryEntry> = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.isBlank()) return@withContext emptyList()
        requireNetworkOrThrow()

        val myUid = auth.currentUser?.uid
        val byUid = linkedMapOf<String, UserDirectoryEntry>()

        // Exact email match first (works even on very large collections)
        if (q.contains("@")) {
            val emailSnap = withTimeout(10_000L) {
                firestore.collection("users")
                    .whereEqualTo("email", q)
                    .get()
                    .await()
            }
            for (doc in emailSnap.documents) {
                if (doc.id == myUid) continue
                val username = doc.getString("username").orEmpty().ifBlank {
                    doc.getString("email")?.substringBefore("@") ?: "User"
                }
                val email = doc.getString("email").orEmpty()
                byUid[doc.id] = UserDirectoryEntry(
                    uid = doc.id,
                    username = username,
                    email = email,
                    initials = deriveInitials(username),
                    presenceStatus = doc.getString("presenceStatus") ?: "online"
                )
            }
        }

        // Case-insensitive username or email scan across directory
        val dirSnap = withTimeout(10_000L) {
            firestore.collection("users")
                .limit(100)
                .get()
                .await()
        }
        for (doc in dirSnap.documents) {
            if (doc.id == myUid) continue
            val email = doc.getString("email").orEmpty()
            val username = doc.getString("username").orEmpty().ifBlank {
                email.substringBefore("@").ifBlank { "User" }
            }
            if (username.contains(q, ignoreCase = true) || email.contains(q, ignoreCase = true)) {
                byUid[doc.id] = UserDirectoryEntry(
                    uid = doc.id,
                    username = username,
                    email = email,
                    initials = deriveInitials(username),
                    presenceStatus = doc.getString("presenceStatus") ?: "online"
                )
            }
        }

        byUid.values.sortedBy { it.username.lowercase() }
    }

    suspend fun sendContactRequest(target: UserDirectoryEntry) = withContext(Dispatchers.IO) {
        requireNetworkOrThrow()
        val user = auth.currentUser ?: throw IllegalStateException("Please sign in to send contact requests.")
        val myUid = user.uid
        if (myUid == target.uid) return@withContext

        val myProfileDoc = runCatching {
            withTimeout(8_000L) { firestore.collection("users").document(myUid).get().await() }
        }.getOrNull()

        val myEmail = myProfileDoc?.getString("email") ?: user.email.orEmpty()
        val myUsername = myProfileDoc?.getString("username")?.takeIf { it.isNotBlank() }
            ?: user.displayName?.takeIf { it.isNotBlank() }
            ?: myEmail.substringBefore("@").ifBlank { "User" }

        val reqId = "${myUid}_${target.uid}"
        val reqData = hashMapOf<String, Any>(
            "fromUserId" to myUid,
            "toUserId" to target.uid,
            "fromUsername" to myUsername,
            "fromEmail" to myEmail,
            "toUsername" to target.username,
            "toEmail" to target.email,
            "status" to "pending",
            "createdAt" to Timestamp.now(),
            "updatedAt" to Timestamp.now()
        )
        try {
            withTimeout(12_000L) {
                firestore.collection("contact_requests").document(reqId).set(reqData).await()
            }
        } catch (_: TimeoutCancellationException) {
            throw IOException("Connection timed out while sending contact request. Please try again.")
        }
    }

    suspend fun acceptContactRequest(request: ContactRequestUi) = withContext(Dispatchers.IO) {
        requireNetworkOrThrow()
        val user = auth.currentUser ?: throw IllegalStateException("Please sign in to accept requests.")
        val myUid = user.uid

        val myProfileDoc = runCatching {
            withTimeout(8_000L) { firestore.collection("users").document(myUid).get().await() }
        }.getOrNull()

        val myEmail = myProfileDoc?.getString("email") ?: user.email.orEmpty()
        val myUsername = myProfileDoc?.getString("username")?.takeIf { it.isNotBlank() }
            ?: user.displayName?.takeIf { it.isNotBlank() }
            ?: myEmail.substringBefore("@").ifBlank { "User" }

        val myContactEntry = mapOf(
            "uid" to request.fromUserId,
            "username" to request.fromUsername,
            "email" to request.fromEmail,
            "presenceStatus" to "online",
            "addedAt" to Timestamp.now()
        )
        val peerContactEntry = mapOf(
            "uid" to myUid,
            "username" to myUsername,
            "email" to myEmail,
            "presenceStatus" to "online",
            "addedAt" to Timestamp.now()
        )

        val batch = firestore.batch()
        batch.set(
            firestore.collection("contacts").document(myUid).collection("list").document(request.fromUserId),
            myContactEntry,
            SetOptions.merge()
        )
        batch.set(
            firestore.collection("contacts").document(request.fromUserId).collection("list").document(myUid),
            peerContactEntry,
            SetOptions.merge()
        )
        batch.update(
            firestore.collection("contact_requests").document(request.requestId),
            mapOf("status" to "accepted", "updatedAt" to Timestamp.now())
        )

        try {
            withTimeout(12_000L) { batch.commit().await() }
        } catch (_: TimeoutCancellationException) {
            throw IOException("Connection timed out while accepting contact request. Please try again.")
        }
    }

    suspend fun declineContactRequest(requestId: String) = withContext(Dispatchers.IO) {
        requireNetworkOrThrow()
        try {
            withTimeout(12_000L) {
                firestore.collection("contact_requests")
                    .document(requestId)
                    .update(mapOf("status" to "declined", "updatedAt" to Timestamp.now()))
                    .await()
            }
        } catch (_: TimeoutCancellationException) {
            throw IOException("Connection timed out while declining contact request. Please try again.")
        }
    }

    // --- PHASE 2: LIVE E2EE 1:1 THREADS & MESSAGES ---

    private fun observeUserThreads(myUid: String): Flow<List<ConversationEntity>> = callbackFlow {
        val reg = firestore.collection("threads")
            .whereArrayContains("participants", myUid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    reportListenerError("LinkuppChats", error)
                    return@addSnapshotListener
                }
                trySend(snapshot?.documents.orEmpty())
            }
        awaitClose { reg.remove() }
    }.mapLatest { docs ->
        withContext(Dispatchers.Default) {
            val activeBundle = E2eeCryptoManager.getOrCreateIdentityBundle(context, myUid)
            val keyring = E2eeCryptoManager.getKeyring(context, myUid)
            docs.mapNotNull { doc ->
                val participants = (doc.get("participants") as? List<*>)?.mapNotNull { it as? String }
                    ?: return@mapNotNull null
                val peerUid = participants.firstOrNull { it != myUid } ?: myUid
                val profiles = doc.get("participantProfiles") as? Map<*, *>
                val peerProfile = profiles?.get(peerUid) as? Map<*, *>
                val peerName = (peerProfile?.get("username") as? String)?.takeIf { it.isNotBlank() }
                    ?: (peerProfile?.get("email") as? String)?.substringBefore("@")
                    ?: "Encrypted Peer"

                val lastMsgMap = doc.get("lastMessage") as? Map<*, *>
                val updatedAt = doc.getTimestamp("updatedAt")
                val lastTs = (lastMsgMap?.get("timestamp") as? Timestamp) ?: updatedAt
                val clientMs = (lastMsgMap?.get("clientTimestampMs") as? Number)?.toLong()

                val preview = if (lastMsgMap != null) {
                    val senderId = lastMsgMap["senderId"] as? String ?: ""
                    val payload = lastMsgMap["e2eePayload"] as? Map<*, *>
                    if (payload != null) {
                        val cacheMsgId = (lastMsgMap["msgId"] as? String)?.takeIf { it.isNotBlank() }
                            ?: "${doc.id}_last_${clientMs ?: lastTs?.toDate()?.time ?: 0L}"
                        val decrypted = runCatching {
                            E2eeCryptoManager.decryptDirectMessage(
                                messageId = cacheMsgId,
                                e2eePayload = payload,
                                senderId = senderId,
                                myUid = myUid,
                                myActiveBundle = activeBundle,
                                keyring = keyring,
                                fallbackPeerJwk = peerJwkCache[peerUid]
                            )
                        }.getOrElse { "🔒 Encrypted message" }
                        if (senderId == myUid) "You: $decrypted" else decrypted
                    } else {
                        "🔒 Encrypted message"
                    }
                } else {
                    "Encrypted E2EE session ready"
                }

                val sortKeyMillis = clientMs ?: lastTs?.toDate()?.time ?: 0L
                val timeLabel = formatMillisOrTimestamp(clientMs, lastTs)
                Pair(
                    sortKeyMillis,
                    ConversationEntity(
                        id = doc.id,
                        title = peerName,
                        initials = deriveInitials(peerName),
                        avatarUrl = null,
                        isVerified = true,
                        isOnline = true,
                        isMeshGroup = false,
                        isChannel = false,
                        lastMessagePreview = preview,
                        timestampLabel = timeLabel,
                        unreadCount = 0,
                        pinnedMessage = "End-to-End Encrypted • P-256 ECDH + AES-256-GCM",
                        statusSubtitle = "E2EE 🔒",
                        sortOrder = 0
                    )
                )
            }.sortedByDescending { it.first }.map { it.second }
        }
    }

    fun observeMessages(threadId: String): Flow<List<ChatMessageEntity>> {
        val myUid = auth.currentUser?.uid
        if (myUid == null || threadId.isBlank()) {
            return flowOf(emptyList())
        }
        val peerUid = threadId.split("_").firstOrNull { it != myUid }

        return callbackFlow {
            val reg = firestore.collection("threads")
                .document(threadId)
                .collection("messages")
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        reportListenerError("LinkuppChats", error)
                        return@addSnapshotListener
                    }
                    // Emit ALL documents cleanly on every emission without skipping pending timestamps
                    trySend(snapshot?.documents.orEmpty())
                }
            awaitClose { reg.remove() }
        }.mapLatest { docs ->
            withContext(Dispatchers.Default) {
                val activeBundle = E2eeCryptoManager.getOrCreateIdentityBundle(context, myUid)
                val keyring = E2eeCryptoManager.getKeyring(context, myUid)
                val fallbackPeerJwk = peerUid?.let { peerJwkCache[it] }

                docs.map { doc ->
                    val senderId = doc.getString("senderId").orEmpty()
                    val isOutgoing = senderId == myUid
                    val serverTs = doc.getTimestamp("timestamp")
                    val clientTsMs = doc.getLong("clientTimestampMs")
                    val effectiveMs = clientTsMs ?: serverTs?.toDate()?.time ?: System.currentTimeMillis()
                    val payload = doc.get("e2eePayload") as? Map<*, *>

                    val decryptedBody = if (payload != null) {
                        runCatching {
                            E2eeCryptoManager.decryptDirectMessage(
                                messageId = doc.id,
                                e2eePayload = payload,
                                senderId = senderId,
                                myUid = myUid,
                                myActiveBundle = activeBundle,
                                keyring = keyring,
                                fallbackPeerJwk = fallbackPeerJwk
                            )
                        }.getOrElse {
                            "🔒 [Unable to decrypt message]"
                        }
                    } else {
                        "🔒 [Invalid encrypted payload]"
                    }

                    val stableId = stableMessageId(doc.id)
                    Pair(
                        effectiveMs,
                        ChatMessageEntity(
                            id = stableId,
                            conversationId = threadId,
                            senderName = if (isOutgoing) "You" else senderId,
                            isOutgoing = isOutgoing,
                            body = decryptedBody,
                            timestampLabel = formatMillisOrTimestamp(clientTsMs, serverTs),
                            createdAt = effectiveMs
                        )
                    )
                }
                    .sortedWith(compareBy<Pair<Long, ChatMessageEntity>> { it.first }.thenBy { it.second.id })
                    .map { it.second }
            }
        }
    }

    private suspend fun ensureThreadExists(
        threadId: String,
        myUid: String,
        peerUid: String,
        peerNameHint: String? = null,
        peerEmailHint: String? = null
    ) {
        val threadRef = firestore.collection("threads").document(threadId)
        val existing = withTimeout(10_000L) { threadRef.get().await() }
        if (existing.exists()) {
            existingThreadIds.add(threadId)
            return
        }

        val myDoc = runCatching {
            withTimeout(8_000L) { firestore.collection("users").document(myUid).get().await() }
        }.getOrNull()
        val peerDoc = if (peerNameHint.isNullOrBlank()) {
            runCatching {
                withTimeout(8_000L) { firestore.collection("users").document(peerUid).get().await() }
            }.getOrNull()
        } else null

        val myEmail = myDoc?.getString("email") ?: auth.currentUser?.email.orEmpty()
        val myName = myDoc?.getString("username")?.takeIf { it.isNotBlank() }
            ?: auth.currentUser?.displayName?.takeIf { it.isNotBlank() }
            ?: myEmail.substringBefore("@").ifBlank { "User" }

        val peerEmail = peerEmailHint ?: peerDoc?.getString("email").orEmpty()
        val peerName = peerNameHint?.takeIf { it.isNotBlank() }
            ?: peerDoc?.getString("username")?.takeIf { it.isNotBlank() }
            ?: peerEmail.substringBefore("@").ifBlank { "Peer" }

        val participants = listOf(myUid, peerUid).sorted()
        val threadData = hashMapOf<String, Any>(
            "participants" to participants,
            "participantProfiles" to mapOf(
                myUid to mapOf("username" to myName, "email" to myEmail),
                peerUid to mapOf("username" to peerName, "email" to peerEmail)
            ),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        withTimeout(12_000L) { threadRef.set(threadData).await() }
        existingThreadIds.add(threadId)
    }

    private suspend fun fetchPeerJwkFromFirestore(peerUid: String): LinkuppCrypto.JwkKey {
        val peerKeyDoc = withTimeout(10_000L) {
            firestore.collection("e2ee_keys").document(peerUid).get().await()
        }
        if (!peerKeyDoc.exists()) {
            throw IllegalStateException("Recipient has not published their E2EE public key yet.")
        }
        val identityMap = peerKeyDoc.get("identityKey") as? Map<*, *>
        val peerX = (identityMap?.get("x") as? String) ?: peerKeyDoc.getString("x")
        val peerY = (identityMap?.get("y") as? String) ?: peerKeyDoc.getString("y")
        if (peerX.isNullOrBlank() || peerY.isNullOrBlank()) {
            throw IllegalStateException("Recipient's E2EE public key is incomplete.")
        }
        return LinkuppCrypto.JwkKey(x = peerX, y = peerY).also {
            peerJwkCache[peerUid] = it
        }
    }

    private suspend fun fetchPeerJwk(peerUid: String, forceRefresh: Boolean = false): LinkuppCrypto.JwkKey {
        if (!forceRefresh) {
            peerJwkCache[peerUid]?.let { cached ->
                if (refreshedPeerKeys.add(peerUid)) {
                    backgroundScope.launch {
                        runCatching { fetchPeerJwkFromFirestore(peerUid) }
                    }
                }
                return cached
            }
        }
        return fetchPeerJwkFromFirestore(peerUid).also {
            refreshedPeerKeys.add(peerUid)
        }
    }

    suspend fun createOrOpenChatForContact(contact: ContactEntity): Pair<String, ConversationEntity> = withContext(Dispatchers.IO) {
        requireNetworkOrThrow()
        val user = auth.currentUser ?: throw IllegalStateException("Please sign in to open an encrypted chat.")
        val myUid = user.uid
        val peerUid = contact.id
        val threadId = threadIdFor(myUid, peerUid)

        ensureThreadExists(
            threadId = threadId,
            myUid = myUid,
            peerUid = peerUid,
            peerNameHint = contact.name,
            peerEmailHint = contact.handle
        )

        val fingerprintLabel = runCatching {
            val peerJwk = fetchPeerJwk(peerUid, forceRefresh = true)
            "Safety Fingerprint: ${E2eeCryptoManager.calculateFingerprint(peerJwk)}"
        }.getOrElse {
            "End-to-End Encrypted • P-256 ECDH + AES-256-GCM"
        }

        val conv = ConversationEntity(
            id = threadId,
            title = contact.name,
            initials = contact.initials,
            avatarUrl = contact.avatarUrl,
            isVerified = true,
            isOnline = contact.statusKind == "online",
            isMeshGroup = false,
            isChannel = false,
            lastMessagePreview = "Encrypted E2EE session ready",
            timestampLabel = "Now",
            unreadCount = 0,
            pinnedMessage = fingerprintLabel,
            statusSubtitle = if (contact.statusKind == "online") "Online • E2EE 🔒" else "E2EE 🔒",
            sortOrder = 0
        )
        Pair(threadId, conv)
    }

    suspend fun markConversationRead(id: String) {
        // Unread counts tracked via live Firestore state
    }

    suspend fun sendTextMessage(
        threadId: String,
        body: String,
        msgUuid: String = UUID.randomUUID().toString(),
        clientTs: Long = nextClientTimestampMs()
    ) = withContext(Dispatchers.IO) {
        requireNetworkOrThrow()
        val user = auth.currentUser ?: throw IllegalStateException("Please sign in to send messages.")
        val myUid = user.uid

        val threadRef = firestore.collection("threads").document(threadId)
        val peerUid = if (existingThreadIds.contains(threadId)) {
            threadId.split("_").firstOrNull { it != myUid }
                ?: throw IllegalStateException("Could not determine recipient for this thread.")
        } else {
            val threadDoc = withTimeout(10_000L) { threadRef.get().await() }
            val participantsFromDoc = (threadDoc.get("participants") as? List<*>)?.mapNotNull { it as? String }
            val resolvedPeer = participantsFromDoc?.firstOrNull { it != myUid }
                ?: threadId.split("_").firstOrNull { it != myUid }
                ?: throw IllegalStateException("Could not determine recipient for this thread.")
            if (!threadDoc.exists()) {
                ensureThreadExists(threadId = threadId, myUid = myUid, peerUid = resolvedPeer)
            } else {
                existingThreadIds.add(threadId)
            }
            resolvedPeer
        }

        // Fetch peer public (x, y) key from session cache (with lazy background refresh) or Firestore
        val peerJwk = fetchPeerJwk(peerUid)

        // Load per-UID identity bundle & encrypt strictly on Dispatchers.Default using 3-tier cache
        val encrypted = withContext(Dispatchers.Default) {
            val myBundle = E2eeCryptoManager.getOrCreateIdentityBundle(context, myUid)
            E2eeCryptoManager.encryptDirectMessage(
                plaintext = body,
                myBundle = myBundle,
                peerJwk = peerJwk
            )
        }

        // Pre-populate Tier-3 plaintext cache so Firestore listener echo avoids re-decryption
        E2eeCryptoManager.cacheOptimisticPlaintext(msgUuid, encrypted.iv, body)

        val e2eePayload = mapOf(
            "ct" to encrypted.ct,
            "iv" to encrypted.iv,
            "senderPub" to encrypted.senderPub,
            "recipientPub" to encrypted.recipientPub
        )
        val msgDoc = mapOf(
            "msgId" to msgUuid,
            "senderId" to myUid,
            "isEncrypted" to true,
            "e2eePayload" to e2eePayload,
            "clientTimestampMs" to clientTs,
            "timestamp" to FieldValue.serverTimestamp()
        )

        val msgRef = threadRef.collection("messages").document(msgUuid)
        try {
            withTimeout(12_000L) {
                msgRef.set(msgDoc).await()
                threadRef.update(
                    mapOf(
                        "lastMessage" to msgDoc,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (_: TimeoutCancellationException) {
            throw IOException("Connection timed out while sending encrypted message. Please try again.")
        }
    }

    suspend fun sendVoiceNote(
        threadId: String,
        duration: String,
        msgUuid: String = UUID.randomUUID().toString(),
        clientTs: Long = nextClientTimestampMs()
    ) {
        sendTextMessage(
            threadId = threadId,
            body = "🎤 Voice Note ($duration)",
            msgUuid = msgUuid,
            clientTs = clientTs
        )
    }

    suspend fun toggleReaction(message: ChatMessageEntity, emoji: String) {
        // Reactions for Firestore messages handled in future phase
    }

    fun observeStoryActivities(storyId: String): Flow<List<StoryActivityEntity>> =
        dao.observeStoryActivities(storyId)

    suspend fun logOutgoingCall(
        contactId: String,
        contactName: String,
        initials: String,
        avatarUrl: String?,
        callType: String
    ) {
        dao.insertCallRecord(
            CallRecordEntity(
                contactId = contactId,
                contactName = contactName,
                initials = initials,
                avatarUrl = avatarUrl,
                callType = callType,
                direction = "outgoing",
                timeLabel = currentShortTime()
            )
        )
    }

    suspend fun postMyStatus(caption: String, textCardBody: String?) {
        val initials = (auth.currentUser?.displayName ?: auth.currentUser?.email ?: "U")
            .take(2).uppercase()
        dao.upsertStatusUpdate(
            StatusUpdateEntity(
                id = "story_mine",
                authorName = "My Status",
                initials = initials,
                avatarUrl = null,
                isOfficial = false,
                isMine = true,
                timeAgo = "Just now",
                imageUrl = null,
                textCardBody = textCardBody,
                caption = caption,
                viewCount = 1,
                replyCount = 0,
                reactionCount = 0,
                sortOrder = 0
            )
        )
    }

    suspend fun reactToStory(storyId: String, emoji: String, actorName: String) {
        val initials = actorName.ifBlank { "U" }.take(2).uppercase()
        dao.incrementStoryReactionCount(storyId)
        dao.insertStoryActivity(
            StoryActivityEntity(
                storyId = storyId,
                actorName = actorName,
                initials = initials,
                avatarUrl = null,
                timeAgo = "Just now",
                kind = "reaction",
                reactionEmoji = emoji
            )
        )
    }

    suspend fun replyToStory(storyId: String, reply: String, actorName: String) {
        val initials = actorName.ifBlank { "U" }.take(2).uppercase()
        dao.incrementStoryReplyCount(storyId)
        dao.insertStoryActivity(
            StoryActivityEntity(
                storyId = storyId,
                actorName = actorName,
                initials = initials,
                avatarUrl = null,
                timeAgo = "Just now",
                kind = "reply",
                replyText = "\"$reply\""
            )
        )
    }

    suspend fun markPeerAdded(peerId: String) = dao.markPeerAdded(peerId)

    suspend fun setPalette(paletteId: LinkuppPaletteId) = prefs.setPalette(paletteId)
    suspend fun setChatFontSize(fontSize: ChatFontSize) = prefs.setChatFontSize(fontSize)
    suspend fun setSession(loggedIn: Boolean, email: String, rememberMe: Boolean) =
        prefs.setSession(loggedIn, email, rememberMe)

    suspend fun logout() {
        existingThreadIds.clear()
        peerJwkCache.clear()
        refreshedPeerKeys.clear()
        E2eeCryptoManager.clearMemoryCachesForSignOut()
        withContext(Dispatchers.IO) {
            try {
                auth.signOut()
            } catch (_: Exception) {}
        }
        prefs.logout()
    }

    suspend fun setMeshEnabled(enabled: Boolean) = prefs.setMeshEnabled(enabled)
    suspend fun setSosBeacon(active: Boolean, note: String) = prefs.setSosBeacon(active, note)
    suspend fun updateProfile(displayName: String, bio: String) = prefs.updateProfile(displayName, bio)
    suspend fun updatePrivacyAndNotifications(
        notificationsEnabled: Boolean,
        readReceiptsEnabled: Boolean,
        disappearingTimer: String
    ) = prefs.updatePrivacyAndNotifications(notificationsEnabled, readReceiptsEnabled, disappearingTimer)

    fun formatTimestampMs(ms: Long): String =
        timeFormatter.get()?.format(Date(ms)) ?: "Now"

    private fun currentShortTime(): String =
        timeFormatter.get()?.format(Date()) ?: "Now"

    private fun formatMillisOrTimestamp(clientMs: Long?, ts: Timestamp?): String {
        val date = ts?.toDate() ?: clientMs?.let { Date(it) } ?: return "Now"
        return timeFormatter.get()?.format(date) ?: "Now"
    }

    fun stableMessageId(docId: String): Long {
        var hash = -3750763034362895579L // FNV-1a 64-bit offset basis
        for (ch in docId) {
            hash = hash xor ch.code.toLong()
            hash *= 1099511628211L
        }
        return hash
    }
}
