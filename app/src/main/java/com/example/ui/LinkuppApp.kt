package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.example.ui.components.LinkuppBottomNavBar
import com.example.ui.components.MainNavTab
import com.example.ui.screens.auth.AuthScreen
import com.example.ui.screens.auth.BootScreen
import com.example.ui.screens.auth.EmailVerificationScreen
import com.example.ui.screens.auth.ForgotPasswordScreen
import com.example.ui.screens.calls.CallHudScreen
import com.example.ui.screens.calls.CallsScreen
import com.example.ui.screens.chats.ActiveChatScreen
import com.example.ui.screens.chats.ChatsListScreen
import com.example.ui.screens.contacts.ContactsScreen
import com.example.ui.screens.mesh.OffGridMeshScreen
import com.example.ui.screens.settings.AppearanceThemesScreen
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.screens.updates.StoryViewerScreen
import com.example.ui.screens.updates.UpdatesScreen
import com.example.ui.theme.LocalLinkuppColors

object LinkuppRoutes {
    const val BOOT = "boot"
    const val AUTH = "auth"
    const val VERIFY_EMAIL = "verify_email"
    const val FORGOT_PASSWORD = "forgot_password"
    const val ACTIVE_CHAT = "active_chat"
    const val STORY_VIEWER = "story_viewer"
    const val APPEARANCE_THEMES = "appearance_themes"
}

@Composable
fun LinkuppApp(viewModel: LinkuppViewModel) {
    val colors = LocalLinkuppColors.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val prefs by viewModel.sessionPrefs.collectAsStateWithLifecycle()
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val contacts by viewModel.contacts.collectAsStateWithLifecycle()
    val incomingRequests by viewModel.incomingRequests.collectAsStateWithLifecycle()
    val userSearchResults by viewModel.userSearchResults.collectAsStateWithLifecycle()
    val isSearchingUsers by viewModel.isSearchingUsers.collectAsStateWithLifecycle()
    val callRecords by viewModel.callRecords.collectAsStateWithLifecycle()
    val statusUpdates by viewModel.statusUpdates.collectAsStateWithLifecycle()
    val meshPeers by viewModel.meshPeers.collectAsStateWithLifecycle()
    val totalMessageCount by viewModel.totalMessageCount.collectAsStateWithLifecycle()
    val activeConversationId by viewModel.activeConversationId.collectAsStateWithLifecycle()
    val selectedConversationFallback by viewModel.selectedConversationFallback.collectAsStateWithLifecycle()
    val activeMessages by viewModel.activeMessages.collectAsStateWithLifecycle()
    val sendingMessageIds by viewModel.sendingMessageIds.collectAsStateWithLifecycle()
    val activeStoryId by viewModel.activeStoryId.collectAsStateWithLifecycle()
    val activeStoryActivities by viewModel.activeStoryActivities.collectAsStateWithLifecycle()
    val activeCall by viewModel.activeCall.collectAsStateWithLifecycle()
    val pendingEmail by viewModel.pendingEmailVerification.collectAsStateWithLifecycle()
    val isEmailVerified by viewModel.isEmailVerified.collectAsStateWithLifecycle()
    val firestoreError by viewModel.firestoreError.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && Firebase.auth.currentUser != null) {
                viewModel.refreshEmailVerificationStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(firestoreError) {
        firestoreError?.let { errorText ->
            snackbarHostState.showSnackbar(
                message = errorText,
                duration = SnackbarDuration.Long
            )
        }
    }

    val currentMainTab = MainNavTab.entries.firstOrNull { it.route == currentRoute }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = colors.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (currentMainTab != null) {
                    LinkuppBottomNavBar(
                        currentTab = currentMainTab,
                        isMeshActive = prefs.isMeshEnabled,
                        onSelectTab = { targetTab ->
                            if (targetTab.route != currentRoute) {
                                navController.navigate(targetTab.route) {
                                    popUpTo(MainNavTab.CHATS.route) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        }
                    )
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (firestoreError != null) {
                    Surface(
                        color = Color(0xFF450A0A),
                        border = BorderStroke(1.dp, Color(0xFFEF4444)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("firestore_error_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Firebase Sync Error",
                                color = Color(0xFFFCA5A5),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = firestoreError!!,
                                color = Color.White
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = { viewModel.syncCurrentUserToFirestore() }) {
                                    Text("Retry", color = Color(0xFF38BDF8))
                                }
                                TextButton(onClick = { viewModel.dismissFirestoreError() }) {
                                    Text("Dismiss", color = Color(0xFFFCA5A5))
                                }
                            }
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = LinkuppRoutes.BOOT,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                composable(LinkuppRoutes.BOOT) {
                    BootScreen(
                        onBootComplete = {
                            val currentUser = Firebase.auth.currentUser
                            val destination = if (currentUser != null) {
                                viewModel.onAutoLogin()
                                if (currentUser.isEmailVerified) {
                                    MainNavTab.CHATS.route
                                } else {
                                    viewModel.setPendingEmail(currentUser.email.orEmpty())
                                    LinkuppRoutes.VERIFY_EMAIL
                                }
                            } else {
                                LinkuppRoutes.AUTH
                            }
                            navController.navigate(destination) {
                                popUpTo(LinkuppRoutes.BOOT) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    )
                }

                composable(LinkuppRoutes.AUTH) {
                    AuthScreen(
                        initialEmail = prefs.userEmail,
                        initialRememberMe = prefs.rememberMe,
                        onLoginSuccess = { email, rememberMe ->
                            viewModel.completeLogin(email, rememberMe)
                            navController.navigate(MainNavTab.CHATS.route) {
                                popUpTo(LinkuppRoutes.AUTH) { inclusive = true }
                                launchSingleTop = true
                            }
                        },
                        onGoogleSignInWithToken = { idToken, rememberMe, cb ->
                            viewModel.signInWithGoogleIdToken(idToken, rememberMe) { success, emailVerified, err ->
                                cb(success, emailVerified, err)
                                if (success) {
                                    val dest = if (emailVerified) {
                                        MainNavTab.CHATS.route
                                    } else {
                                        viewModel.setPendingEmail(Firebase.auth.currentUser?.email.orEmpty())
                                        LinkuppRoutes.VERIFY_EMAIL
                                    }
                                    navController.navigate(dest) {
                                        popUpTo(LinkuppRoutes.AUTH) { inclusive = true }
                                        launchSingleTop = true
                                    }
                                }
                            }
                        },
                        onNavigateToVerifyEmail = { email ->
                            viewModel.setPendingEmail(email)
                            navController.navigate(LinkuppRoutes.VERIFY_EMAIL)
                        },
                        onNavigateToForgotPassword = {
                            navController.navigate(LinkuppRoutes.FORGOT_PASSWORD)
                        },
                        onOpenOffGridMesh = {
                            navController.navigate(MainNavTab.OFF_GRID.route) {
                                launchSingleTop = true
                            }
                        },
                        onSignIn = { email, pass, cb -> viewModel.signIn(email, pass, cb) },
                        onSignUp = { email, pass, cb -> viewModel.signUp(email, pass, cb) }
                    )
                }

                composable(LinkuppRoutes.VERIFY_EMAIL) {
                    val effectiveEmail = pendingEmail.ifBlank { Firebase.auth.currentUser?.email.orEmpty() }
                    LaunchedEffect(isEmailVerified) {
                        if (isEmailVerified && Firebase.auth.currentUser != null) {
                            viewModel.completeLogin(effectiveEmail, rememberMe = true)
                            navController.navigate(MainNavTab.CHATS.route) {
                                popUpTo(0) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    }
                    EmailVerificationScreen(
                        email = effectiveEmail,
                        onVerified = {
                            viewModel.completeLogin(effectiveEmail, rememberMe = true)
                            navController.navigate(MainNavTab.CHATS.route) {
                                popUpTo(0) { inclusive = true }
                                launchSingleTop = true
                            }
                        },
                        onBackToLogin = {
                            viewModel.logout()
                            navController.navigate(LinkuppRoutes.AUTH) {
                                popUpTo(0) { inclusive = true }
                                launchSingleTop = true
                            }
                        },
                        onCheckVerified = { cb ->
                            viewModel.refreshEmailVerificationStatus(cb)
                        },
                        onResendEmail = { cb ->
                            viewModel.resendEmailVerification(cb)
                        }
                    )
                }

                composable(LinkuppRoutes.FORGOT_PASSWORD) {
                    ForgotPasswordScreen(
                        onResetComplete = {
                            navController.popBackStack()
                        },
                        onBackToLogin = {
                            navController.popBackStack()
                        },
                        onSendPasswordReset = { email, cb ->
                            viewModel.sendPasswordResetEmail(email, cb)
                        }
                    )
                }

                composable(MainNavTab.CHATS.route) {
                    ChatsListScreen(
                        conversations = conversations,
                        contacts = contacts,
                        onOpenConversation = { conversationId ->
                            viewModel.selectConversation(conversationId)
                            navController.navigate(LinkuppRoutes.ACTIVE_CHAT)
                        },
                        onStartChatWithContact = { contact ->
                            viewModel.openChatForContact(contact) {
                                navController.navigate(LinkuppRoutes.ACTIVE_CHAT)
                            }
                        }
                    )
                }

                composable(LinkuppRoutes.ACTIVE_CHAT) {
                    val activeConv = conversations.firstOrNull { it.id == activeConversationId }
                        ?: selectedConversationFallback
                    if (activeConv != null) {
                        ActiveChatScreen(
                            conversation = activeConv,
                            messages = activeMessages,
                            sendingMessageIds = sendingMessageIds,
                            onBack = { navController.popBackStack() },
                            onStartVoiceCall = {
                                viewModel.startCall(
                                    contactId = activeConv.id,
                                    contactName = activeConv.title,
                                    initials = activeConv.initials,
                                    avatarUrl = activeConv.avatarUrl,
                                    isVideo = false,
                                    isIncoming = false
                                )
                            },
                            onStartVideoCall = {
                                viewModel.startCall(
                                    contactId = activeConv.id,
                                    contactName = activeConv.title,
                                    initials = activeConv.initials,
                                    avatarUrl = activeConv.avatarUrl,
                                    isVideo = true,
                                    isIncoming = false
                                )
                            },
                            onSendText = { text ->
                                viewModel.sendTextMessage(activeConv.id, text)
                            },
                            onSendVoiceNote = { duration ->
                                viewModel.sendVoiceNote(activeConv.id, duration)
                            },
                            onReactMessage = { message, emoji ->
                                viewModel.reactToMessage(message, emoji)
                            }
                        )
                    }
                }

                composable(MainNavTab.CONTACTS.route) {
                    ContactsScreen(
                        contacts = contacts,
                        incomingRequests = incomingRequests,
                        searchResults = userSearchResults,
                        isSearching = isSearchingUsers,
                        onSearchQueryChange = { query -> viewModel.updateContactSearchQuery(query) },
                        onSendRequest = { target -> viewModel.sendContactRequest(target) },
                        onAcceptRequest = { req -> viewModel.acceptContactRequest(req) },
                        onDeclineRequest = { reqId -> viewModel.declineContactRequest(reqId) },
                        onOpenChat = { contact ->
                            viewModel.openChatForContact(contact) {
                                navController.navigate(LinkuppRoutes.ACTIVE_CHAT)
                            }
                        },
                        onCallContact = { contact ->
                            viewModel.startCall(
                                contactId = contact.id,
                                contactName = contact.name,
                                initials = contact.initials,
                                avatarUrl = contact.avatarUrl,
                                isVideo = false,
                                isIncoming = false
                            )
                        }
                    )
                }

                composable(MainNavTab.CALLS.route) {
                    CallsScreen(
                        callRecords = callRecords,
                        contacts = contacts,
                        onStartCall = { contactId, name, initials, avatarUrl, isVideo, isIncoming ->
                            viewModel.startCall(
                                contactId = contactId,
                                contactName = name,
                                initials = initials,
                                avatarUrl = avatarUrl,
                                isVideo = isVideo,
                                isIncoming = isIncoming
                            )
                        }
                    )
                }

                composable(MainNavTab.OFF_GRID.route) {
                    OffGridMeshScreen(
                        isMeshEnabled = prefs.isMeshEnabled,
                        isSosActive = prefs.isSosBeaconActive,
                        sosNote = prefs.sosNote,
                        peers = meshPeers,
                        onToggleMesh = { enabled -> viewModel.setMeshEnabled(enabled) },
                        onToggleSos = { active, note -> viewModel.setSosBeacon(active, note) },
                        onAddPeerAsContact = { peerId -> viewModel.markPeerAdded(peerId) }
                    )
                }

                composable(MainNavTab.UPDATES.route) {
                    UpdatesScreen(
                        statuses = statusUpdates,
                        onOpenStory = { storyId ->
                            viewModel.selectStory(storyId)
                            navController.navigate(LinkuppRoutes.STORY_VIEWER)
                        },
                        onCreateStatus = { caption, textBody ->
                            viewModel.postMyStatus(caption, textBody)
                        }
                    )
                }

                composable(LinkuppRoutes.STORY_VIEWER) {
                    StoryViewerScreen(
                        stories = statusUpdates,
                        initialStoryId = activeStoryId,
                        activities = activeStoryActivities,
                        onSelectStory = { storyId -> viewModel.selectStory(storyId) },
                        onReact = { storyId, emoji -> viewModel.reactToStory(storyId, emoji) },
                        onReply = { storyId, reply -> viewModel.replyToStory(storyId, reply) },
                        onClose = { navController.popBackStack() }
                    )
                }

                composable(MainNavTab.SETTINGS.route) {
                    LaunchedEffect(Unit) {
                        viewModel.refreshEmailVerificationStatus()
                    }
                    val firebaseUser = Firebase.auth.currentUser
                    val currentEmail = firebaseUser?.email ?: prefs.userEmail
                    SettingsScreen(
                        prefs = prefs,
                        conversationCount = conversations.size,
                        messageCount = totalMessageCount,
                        contactCount = contacts.count { it.isAdded },
                        callCount = callRecords.size,
                        isEmailVerified = isEmailVerified,
                        userEmail = currentEmail,
                        onOpenAppearanceThemes = {
                            navController.navigate(LinkuppRoutes.APPEARANCE_THEMES)
                        },
                        onUpdateProfile = { displayName, bio ->
                            viewModel.updateProfile(displayName, bio)
                        },
                        onUpdatePrivacyAndNotifications = { notifications, readReceipts, timer ->
                            viewModel.updatePrivacyAndNotifications(notifications, readReceipts, timer)
                        },
                        onResendVerificationEmail = { cb ->
                            viewModel.resendEmailVerification(cb)
                        },
                        onRefreshVerificationStatus = { cb ->
                            viewModel.refreshEmailVerificationStatus(cb)
                        },
                        onLogout = {
                            viewModel.logout()
                            navController.navigate(LinkuppRoutes.AUTH) {
                                popUpTo(0) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    )
                }

                composable(LinkuppRoutes.APPEARANCE_THEMES) {
                    AppearanceThemesScreen(
                        currentPalette = prefs.paletteId,
                        currentFontSize = prefs.chatFontSize,
                        onSelectPalette = { palette -> viewModel.setPalette(palette) },
                        onSelectFontSize = { fontSize -> viewModel.setChatFontSize(fontSize) },
                        onBack = { navController.popBackStack() }
                    )
                }
                }
            }
        }

        // Fullscreen Voice / Video Call HUD overlay
        AnimatedVisibility(
            visible = activeCall != null,
            enter = fadeIn() + slideInVertically { it / 8 },
            exit = fadeOut() + slideOutVertically { it / 8 }
        ) {
            activeCall?.let { call ->
                BackHandler {
                    viewModel.endCall()
                }
                CallHudScreen(
                    call = call,
                    onDeclineOrEnd = { viewModel.endCall() }
                )
            }
        }
    }
}
