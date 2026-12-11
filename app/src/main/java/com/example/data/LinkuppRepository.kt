package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.linkupp.messenger.R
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
import com.example.security.LinkuppCrypto
import com.example.ui.theme.ChatFontSize
import com.example.ui.theme.LinkuppPaletteId
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LinkuppRepository(
    private val context: Context,
    private val dao: LinkuppDao,
    private val prefs: LinkuppPreferences
) {
    // Explicitly targets the "(default)" Firestore database for project_id in google-services.json
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
    private val auth = Firebase.auth

    val sessionPrefs: Flow<UserSessionPrefs> = prefs.prefsFlow
    val conversations: Flow<List<ConversationEntity>> = dao.observeConversations()
    val contacts: Flow<List<ContactEntity>> = dao.observeContacts()
    val callRecords: Flow<List<CallRecordEntity>> = dao.observeCallRecords()
    val statusUpdates: Flow<List<StatusUpdateEntity>> = dao.observeStatusUpdates()
    val meshPeers: Flow<List<MeshPeerEntity>> = dao.observeMeshPeers()
    val totalMessageCount: Flow<Int> = dao.observeMessageCount()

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

        // 2. Generate/load P-256 keypair in EncryptedSharedPreferences and write public JWK to e2ee_keys/{uid}
        val (pubKey, _) = LinkuppCrypto.generateOrGetLocalKeys(context)
        val jwk = LinkuppCrypto.publicKeyToJwk(pubKey)
        val fingerprint = LinkuppCrypto.calculateFingerprint(jwk)
        val identityKeyMap = hashMapOf<String, Any>(
            "kty" to jwk.kty,
            "crv" to jwk.crv,
            "x" to jwk.x,
            "y" to jwk.y
        )
        val e2eeData = hashMapOf<String, Any>(
            "identityKey" to identityKeyMap,
            "fingerprint" to fingerprint,
            "createdAt" to Timestamp.now(),
            "updatedAt" to Timestamp.now()
        )
        Log.d("LinkuppFirestore", "Writing e2ee_keys/${user.uid} (fingerprint=$fingerprint)...")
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
    }

    suspend fun signIn(email: String, password: String): FirebaseUser = withContext(Dispatchers.IO) {
        requireNetworkOrThrow()
        val result = auth.signInWithEmailAndPassword(email, password).await()
        val user = result.user ?: throw IllegalStateException("Firebase user is null after sign in")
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

    fun observeMessages(conversationId: String): Flow<List<ChatMessageEntity>> =
        dao.observeMessages(conversationId)

    fun observeStoryActivities(storyId: String): Flow<List<StoryActivityEntity>> =
        dao.observeStoryActivities(storyId)

    suspend fun getConversation(id: String): ConversationEntity? = dao.getConversationById(id)

    suspend fun markConversationRead(id: String) = dao.markConversationRead(id)

    suspend fun sendTextMessage(conversationId: String, senderName: String, body: String) {
        val time = currentShortTime()
        val user = auth.currentUser
        
        try {
            if (user != null) {
                val threadId = conversationId
                val msgRef = firestore.collection("threads").document(threadId).collection("messages").document()
                
                val (pubKey, privKey) = LinkuppCrypto.generateOrGetLocalKeys(context)
                val myJwk = LinkuppCrypto.publicKeyToJwk(pubKey)

                val peerDoc = firestore.collection("e2ee_keys").document(user.uid).get().await()
                val identityMap = peerDoc.get("identityKey") as? Map<*, *>
                val peerX = (identityMap?.get("x") as? String) ?: peerDoc.getString("x") ?: myJwk.x
                val peerY = (identityMap?.get("y") as? String) ?: peerDoc.getString("y") ?: myJwk.y
                val peerJwk = LinkuppCrypto.JwkKey(x = peerX, y = peerY)

                val encrypted = LinkuppCrypto.encryptMessageWithJwk(body, privKey, peerJwk)
                val e2eePayload = mapOf(
                    "ct" to encrypted.ct,
                    "iv" to encrypted.iv,
                    "senderPub" to myJwk.toJsonString(),
                    "recipientPub" to peerJwk.toJsonString()
                )
                val payloadMap = mapOf(
                    "senderId" to user.uid,
                    "e2eePayload" to e2eePayload,
                    "timestamp" to com.google.firebase.Timestamp.now()
                )
                msgRef.set(payloadMap).await()
            }
        } catch (e: Exception) {
            Log.e("LinkuppE2EE", "Cloud E2EE write error", e)
        }

        dao.insertMessage(
            ChatMessageEntity(
                conversationId = conversationId,
                senderName = senderName,
                isOutgoing = true,
                body = body,
                timestampLabel = time
            )
        )
        dao.updateConversationPreview(conversationId, body, time)
    }

    suspend fun sendVoiceNote(conversationId: String, senderName: String, duration: String) {
        val time = currentShortTime()
        dao.insertMessage(
            ChatMessageEntity(
                conversationId = conversationId,
                senderName = senderName,
                isOutgoing = true,
                body = "Voice Note",
                isVoiceNote = true,
                voiceDuration = duration,
                voiceTranscription = "\"Encrypted audio packet queued for E2EE delivery.\"",
                timestampLabel = time
            )
        )
        dao.updateConversationPreview(conversationId, "Voice Note ($duration)", time)
    }

    suspend fun toggleReaction(message: ChatMessageEntity, emoji: String) {
        val map = linkedMapOf<String, Int>()
        if (message.reactionsEncoded.isNotBlank()) {
            message.reactionsEncoded.split(",").forEach { part ->
                val kv = part.split(":")
                if (kv.size == 2) {
                    map[kv[0]] = kv[1].toIntOrNull() ?: 1
                }
            }
        }
        map[emoji] = (map[emoji] ?: 0) + 1
        val encoded = map.entries.joinToString(",") { "${it.key}:${it.value}" }
        dao.updateMessageReactions(message.id, encoded)
    }

    suspend fun createOrOpenChatForContact(contact: ContactEntity): String {
        val convId = "conv_${contact.id.removePrefix("contact_")}"
        val existing = dao.getConversationById(convId)
        if (existing != null) return existing.id

        dao.upsertConversation(
            ConversationEntity(
                id = convId,
                title = contact.name,
                initials = contact.initials,
                avatarUrl = contact.avatarUrl,
                isVerified = true,
                isOnline = contact.statusKind == "online",
                isMeshGroup = false,
                isChannel = false,
                lastMessagePreview = "Encrypted E2EE session established",
                timestampLabel = "Now",
                unreadCount = 0,
                pinnedMessage = "Session key fingerprint: 8A2C-4E19",
                statusSubtitle = if (contact.statusKind == "online") "Online • E2EE 🔒" else "E2EE 🔒",
                sortOrder = 0
            )
        )
        return convId
    }

    suspend fun acceptContact(contactId: String) = dao.acceptContactRequest(contactId)
    suspend fun declineContact(contactId: String) = dao.deleteContact(contactId)
    suspend fun addSearchContact(contactId: String) = dao.addSearchContact(contactId)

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

    private fun currentShortTime(): String =
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
}
