package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.LinkuppRepository
import com.example.data.local.CallRecordEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ContactEntity
import com.example.data.local.ConversationEntity
import com.example.data.local.LinkuppDatabase
import com.example.data.local.MeshPeerEntity
import com.example.data.local.StatusUpdateEntity
import com.example.data.local.StoryActivityEntity
import com.example.data.preferences.LinkuppPreferences
import com.example.data.preferences.UserSessionPrefs
import com.example.ui.theme.ChatFontSize
import com.example.ui.theme.LinkuppPaletteId
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ActiveCallUiState(
    val contactId: String,
    val contactName: String,
    val initials: String,
    val avatarUrl: String?,
    val isVideo: Boolean,
    val isIncoming: Boolean
)

@OptIn(ExperimentalCoroutinesApi::class)
class LinkuppViewModel(application: Application) : AndroidViewModel(application) {
    private val db = LinkuppDatabase.getInstance(application)
    private val prefs = LinkuppPreferences(application)
    private val repository = LinkuppRepository(application, db.dao(), prefs)

    val sessionPrefs: StateFlow<UserSessionPrefs> = repository.sessionPrefs.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        UserSessionPrefs()
    )

    val conversations: StateFlow<List<ConversationEntity>> = repository.conversations.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    val contacts: StateFlow<List<ContactEntity>> = repository.contacts.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    val callRecords: StateFlow<List<CallRecordEntity>> = repository.callRecords.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    val statusUpdates: StateFlow<List<StatusUpdateEntity>> = repository.statusUpdates.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    val meshPeers: StateFlow<List<MeshPeerEntity>> = repository.meshPeers.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    val totalMessageCount: StateFlow<Int> = repository.totalMessageCount.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        0
    )

    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    val activeMessages: StateFlow<List<ChatMessageEntity>> = _activeConversationId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else repository.observeMessages(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _activeStoryId = MutableStateFlow("story_official")
    val activeStoryId: StateFlow<String> = _activeStoryId.asStateFlow()

    val activeStoryActivities: StateFlow<List<StoryActivityEntity>> = _activeStoryId
        .flatMapLatest { id -> repository.observeStoryActivities(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _activeCall = MutableStateFlow<ActiveCallUiState?>(null)
    val activeCall: StateFlow<ActiveCallUiState?> = _activeCall.asStateFlow()

    private val _pendingEmailVerification = MutableStateFlow("")
    val pendingEmailVerification: StateFlow<String> = _pendingEmailVerification.asStateFlow()

    private val _isEmailVerified = MutableStateFlow(Firebase.auth.currentUser?.isEmailVerified ?: false)
    val isEmailVerified: StateFlow<Boolean> = _isEmailVerified.asStateFlow()

    private val _firestoreError = MutableStateFlow<String?>(null)
    val firestoreError: StateFlow<String?> = _firestoreError.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            if (Firebase.auth.currentUser != null) {
                syncCurrentUserToFirestore()
                refreshEmailVerificationStatus()
            }
        }
    }

    private fun formatFirebaseError(e: Throwable): String {
        val rawMsg = e.message.orEmpty()
        return when (e) {
            is FirebaseNetworkException,
            is UnknownHostException,
            is ConnectException,
            is SocketTimeoutException -> {
                "No internet connection or network timed out. Please check your connection and try again."
            }
            is IOException -> {
                rawMsg.ifBlank { "Network connection error. Please check your internet and try again." }
            }
            is FirebaseFirestoreException -> when (e.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    "Database access denied. Ensure your Firestore Security Rules are published in Firebase Console."
                FirebaseFirestoreException.Code.NOT_FOUND ->
                    "Cloud Firestore database does not exist yet in Firebase Console. Create the (default) Firestore database first."
                FirebaseFirestoreException.Code.UNAVAILABLE,
                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
                    "Unable to reach Cloud Firestore. Please check your internet connection and try again."
                FirebaseFirestoreException.Code.UNAUTHENTICATED ->
                    "Your session has expired. Please sign in again."
                else -> "Cloud Firestore error: ${e.localizedMessage ?: "Please try again."}"
            }
            is FirebaseAuthInvalidUserException ->
                "No account found with this email address."
            is FirebaseAuthInvalidCredentialsException ->
                "Incorrect email or password. Please check your credentials and try again."
            is FirebaseAuthUserCollisionException ->
                "An account with this email address already exists."
            is FirebaseAuthWeakPasswordException ->
                "Password is too weak. Please enter at least 6 characters."
            is FirebaseAuthException -> when (e.errorCode) {
                "ERROR_TOO_MANY_REQUESTS" ->
                    "Too many attempts. Please wait a few minutes and try again."
                "ERROR_INVALID_EMAIL" ->
                    "Please enter a valid email address."
                "ERROR_NETWORK_REQUEST_FAILED" ->
                    "Network error. Please check your internet connection and try again."
                else -> e.localizedMessage ?: "Authentication failed. Please try again."
            }
            else -> {
                if (rawMsg.contains("network", ignoreCase = true) ||
                    rawMsg.contains("Unable to resolve host", ignoreCase = true)
                ) {
                    "No internet connection. Please check your Wi-Fi or mobile data and try again."
                } else {
                    e.localizedMessage ?: e.message ?: "An unexpected error occurred. Please try again."
                }
            }
        }
    }

    fun dismissFirestoreError() {
        _firestoreError.value = null
    }

    fun syncCurrentUserToFirestore() {
        val user = Firebase.auth.currentUser ?: return
        viewModelScope.launch {
            try {
                repository.persistUserAndE2eeKeys(user)
                _firestoreError.value = null
            } catch (e: Exception) {
                _firestoreError.value = formatFirebaseError(e)
            }
        }
    }

    fun onAutoLogin() {
        syncCurrentUserToFirestore()
        refreshEmailVerificationStatus()
    }

    fun refreshEmailVerificationStatus(onResult: ((Boolean, String?) -> Unit)? = null) {
        viewModelScope.launch {
            val result = repository.reloadUserEmailVerified()
            if (result.isSuccess) {
                val verified = result.getOrDefault(false)
                _isEmailVerified.value = verified
                onResult?.invoke(verified, null)
            } else {
                val err = result.exceptionOrNull()?.let { formatFirebaseError(it) } ?: "Failed to refresh verification status"
                onResult?.invoke(_isEmailVerified.value, err)
            }
        }
    }

    fun selectConversation(conversationId: String) {
        _activeConversationId.value = conversationId
        viewModelScope.launch {
            repository.markConversationRead(conversationId)
        }
    }

    fun sendTextMessage(conversationId: String, body: String) {
        if (body.isBlank()) return
        val sender = sessionPrefs.value.displayName
        viewModelScope.launch {
            repository.sendTextMessage(conversationId, sender, body.trim())
        }
    }

    fun sendVoiceNote(conversationId: String, duration: String) {
        val sender = sessionPrefs.value.displayName
        viewModelScope.launch {
            repository.sendVoiceNote(conversationId, sender, duration)
        }
    }

    fun reactToMessage(message: ChatMessageEntity, emoji: String) {
        viewModelScope.launch {
            repository.toggleReaction(message, emoji)
        }
    }

    fun openChatForContact(contact: ContactEntity, onReady: (String) -> Unit) {
        viewModelScope.launch {
            val convId = repository.createOrOpenChatForContact(contact)
            _activeConversationId.value = convId
            onReady(convId)
        }
    }

    fun acceptContact(contactId: String) {
        viewModelScope.launch { repository.acceptContact(contactId) }
    }

    fun declineContact(contactId: String) {
        viewModelScope.launch { repository.declineContact(contactId) }
    }

    fun addSearchContact(contactId: String) {
        viewModelScope.launch { repository.addSearchContact(contactId) }
    }

    fun startCall(
        contactId: String,
        contactName: String,
        initials: String,
        avatarUrl: String?,
        isVideo: Boolean,
        isIncoming: Boolean = false
    ) {
        _activeCall.value = ActiveCallUiState(
            contactId = contactId,
            contactName = contactName,
            initials = initials,
            avatarUrl = avatarUrl,
            isVideo = isVideo,
            isIncoming = isIncoming
        )
        if (!isIncoming) {
            viewModelScope.launch {
                repository.logOutgoingCall(
                    contactId = contactId,
                    contactName = contactName,
                    initials = initials,
                    avatarUrl = avatarUrl,
                    callType = if (isVideo) "video" else "voice"
                )
            }
        }
    }

    fun endCall() {
        _activeCall.value = null
    }

    fun selectStory(storyId: String) {
        _activeStoryId.value = storyId
    }

    fun postMyStatus(caption: String, textCardBody: String?) {
        viewModelScope.launch {
            repository.postMyStatus(caption, textCardBody)
        }
    }

    fun reactToStory(storyId: String, emoji: String) {
        val actor = sessionPrefs.value.displayName
        viewModelScope.launch { repository.reactToStory(storyId, emoji, actor) }
    }

    fun replyToStory(storyId: String, reply: String) {
        if (reply.isBlank()) return
        val actor = sessionPrefs.value.displayName
        viewModelScope.launch { repository.replyToStory(storyId, reply.trim(), actor) }
    }

    fun markPeerAdded(peerId: String) {
        viewModelScope.launch { repository.markPeerAdded(peerId) }
    }

    fun setPendingEmail(email: String) {
        _pendingEmailVerification.value = email
    }

    fun completeLogin(email: String, rememberMe: Boolean) {
        viewModelScope.launch {
            repository.setSession(loggedIn = true, email = email, rememberMe = rememberMe)
        }
    }

    fun onGoogleSignInSuccess(email: String, rememberMe: Boolean) {
        viewModelScope.launch {
            val user = Firebase.auth.currentUser
            repository.setSession(loggedIn = true, email = email, rememberMe = rememberMe)
            _isEmailVerified.value = user?.isEmailVerified ?: true
            if (user != null) {
                try {
                    repository.onAuthSuccess(user)
                    _firestoreError.value = null
                } catch (e: Exception) {
                    _firestoreError.value = formatFirebaseError(e)
                }
            }
        }
    }

    fun signIn(email: String, password: String, onResult: (Boolean, Boolean, String?) -> Unit) {
        viewModelScope.launch {
            try {
                val user = repository.signIn(email, password)
                repository.setSession(loggedIn = true, email = email, rememberMe = true)
                _isEmailVerified.value = user.isEmailVerified
                _firestoreError.value = null
                onResult(true, user.isEmailVerified, null)
            } catch (e: Exception) {
                val formatted = formatFirebaseError(e)
                if (Firebase.auth.currentUser != null || e is FirebaseFirestoreException) {
                    _firestoreError.value = formatted
                }
                onResult(false, false, formatted)
            }
        }
    }

    fun signUp(email: String, password: String, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            try {
                val (user, verificationError) = repository.signUp(email, password)
                repository.setSession(loggedIn = true, email = email, rememberMe = true)
                _isEmailVerified.value = user.isEmailVerified
                _firestoreError.value = if (verificationError != null) {
                    "Account created, but verification email failed: $verificationError"
                } else {
                    null
                }
                onResult(true, null)
            } catch (e: Exception) {
                val formatted = formatFirebaseError(e)
                if (Firebase.auth.currentUser != null || e is FirebaseFirestoreException) {
                    _firestoreError.value = formatted
                }
                onResult(false, formatted)
            }
        }
    }

    fun sendPasswordResetEmail(email: String, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            val result = repository.sendPasswordResetEmail(email)
            if (result.isSuccess) {
                onResult(true, null)
            } else {
                val err = result.exceptionOrNull()?.let { formatFirebaseError(it) } ?: "Failed to send reset email"
                onResult(false, err)
            }
        }
    }

    fun resendEmailVerification(onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            val result = repository.resendEmailVerification()
            if (result.isSuccess) {
                onResult(true, result.getOrNull())
            } else {
                val err = result.exceptionOrNull()?.let { formatFirebaseError(it) } ?: "Failed to resend verification"
                onResult(false, err)
            }
        }
    }

    fun logout() {
        _firestoreError.value = null
        viewModelScope.launch { repository.logout() }
    }

    fun setPalette(paletteId: LinkuppPaletteId) {
        viewModelScope.launch { repository.setPalette(paletteId) }
    }

    fun setChatFontSize(fontSize: ChatFontSize) {
        viewModelScope.launch { repository.setChatFontSize(fontSize) }
    }

    fun setMeshEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setMeshEnabled(enabled) }
    }

    fun setSosBeacon(active: Boolean, note: String) {
        viewModelScope.launch { repository.setSosBeacon(active, note) }
    }

    fun updateProfile(displayName: String, bio: String) {
        viewModelScope.launch { repository.updateProfile(displayName, bio) }
    }

    fun updatePrivacyAndNotifications(
        notificationsEnabled: Boolean,
        readReceiptsEnabled: Boolean,
        disappearingTimer: String
    ) {
        viewModelScope.launch {
            repository.updatePrivacyAndNotifications(
                notificationsEnabled = notificationsEnabled,
                readReceiptsEnabled = readReceiptsEnabled,
                disappearingTimer = disappearingTimer
            )
        }
    }
}
