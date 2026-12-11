package com.example.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MarkEmailUnread
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.TableView
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.preferences.UserSessionPrefs
import com.example.ui.components.GlassCard
import com.example.ui.components.LinkuppAvatar
import com.example.ui.theme.LinkuppMonoSmall
import com.example.ui.theme.LocalLinkuppColors

private enum class SettingsDialogKind {
    PROFILE, PRIVACY, NOTIFICATIONS, STORAGE, HELP, ABOUT, SHEETS_SYNC, DB_USERS, SQLITE_ANALYTICS
}

@Composable
fun SettingsScreen(
    prefs: UserSessionPrefs,
    conversationCount: Int,
    messageCount: Int,
    contactCount: Int,
    callCount: Int,
    isEmailVerified: Boolean = true,
    userEmail: String = "",
    onOpenAppearanceThemes: () -> Unit,
    onUpdateProfile: (displayName: String, bio: String) -> Unit,
    onUpdatePrivacyAndNotifications: (Boolean, Boolean, String) -> Unit,
    onResendVerificationEmail: ((Boolean, String?) -> Unit) -> Unit = {},
    onRefreshVerificationStatus: (((Boolean, String?) -> Unit)?) -> Unit = {},
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalLinkuppColors.current
    var activeDialog by remember { mutableStateOf<SettingsDialogKind?>(null) }
    var isResendingEmail by remember { mutableStateOf(false) }
    var isRefreshingStatus by remember { mutableStateOf(false) }
    var resendBannerStatus by remember { mutableStateOf<String?>(null) }
    var resendBannerIsSuccess by remember { mutableStateOf(false) }
    val resolvedName = prefs.displayName.ifBlank { userEmail.substringBefore("@").ifBlank { "Linkupp User" } }
    val resolvedHandle = prefs.handle.ifBlank { if (userEmail.isNotBlank()) "@${userEmail.substringBefore("@")}" else "" }
    val resolvedInitials = resolvedName.trim().split(" ").filter { it.isNotBlank() }
        .take(2).joinToString("") { it.take(1).uppercase() }.ifBlank { "U" }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Header
        Surface(
            color = colors.glassCard.copy(alpha = if (colors.isDark) 0.86f else 0.96f),
            border = BorderStroke(1.dp, colors.borderSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colors.tertiaryContainer,
                    border = BorderStroke(1.dp, colors.meshEmerald.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "E2EE ON",
                        style = LinkuppMonoSmall,
                        color = colors.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Profile Hero Card
            item {
                GlassCard(
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(14.dp),
                    onClick = { activeDialog = SettingsDialogKind.PROFILE },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box {
                            LinkuppAvatar(
                                imageUrl = null,
                                initials = resolvedInitials,
                                contentDescription = resolvedName,
                                size = 56.dp,
                                modifier = Modifier.border(1.dp, colors.accent.copy(alpha = 0.45f), CircleShape)
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(20.dp)
                                    .background(colors.primary, CircleShape)
                                    .border(1.dp, colors.accent.copy(alpha = 0.5f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PhotoCamera,
                                    contentDescription = "Edit avatar",
                                    tint = colors.onPrimary,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = resolvedName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(
                                    imageVector = Icons.Filled.Verified,
                                    contentDescription = "Verified",
                                    tint = colors.accent,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            if (resolvedHandle.isNotBlank()) {
                                Text(
                                    text = resolvedHandle,
                                    style = LinkuppMonoSmall,
                                    color = colors.accent
                                )
                            }
                            if (prefs.bio.isNotBlank()) {
                                Text(
                                    text = prefs.bio,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            if (!isEmailVerified) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFFFA000).copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, Color(0xFFFFA000).copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("unverified_email_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.MarkEmailUnread,
                                        contentDescription = "Unverified Email",
                                        tint = Color(0xFFFFA000),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Unverified Email",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFFFA000)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color(0xFFFFA000).copy(alpha = 0.2f),
                                    border = BorderStroke(1.dp, Color(0xFFFFA000).copy(alpha = 0.5f))
                                ) {
                                    Text(
                                        text = "Unverified",
                                        style = LinkuppMonoSmall,
                                        color = Color(0xFFFFA000),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Your email address (${userEmail.ifBlank { "account" }}) is not verified yet. Check your inbox, then tap Refresh Status after clicking the link.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        if (isResendingEmail) return@Button
                                        isResendingEmail = true
                                        resendBannerStatus = null
                                        onResendVerificationEmail { success, msg ->
                                            isResendingEmail = false
                                            resendBannerIsSuccess = success
                                            resendBannerStatus = if (success) {
                                                msg ?: "Verification email sent! Please check your inbox."
                                            } else {
                                                msg ?: "Failed to resend verification email"
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFFFA000),
                                        contentColor = Color.Black
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .height(36.dp)
                                        .testTag("resend_verification_button")
                                ) {
                                    Text(
                                        text = if (isResendingEmail) "Sending..." else "Resend Verification Email",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        if (isRefreshingStatus) return@TextButton
                                        isRefreshingStatus = true
                                        resendBannerStatus = null
                                        onRefreshVerificationStatus { verified, err ->
                                            isRefreshingStatus = false
                                            if (err != null) {
                                                resendBannerIsSuccess = false
                                                resendBannerStatus = err
                                            } else if (!verified) {
                                                resendBannerIsSuccess = false
                                                resendBannerStatus = "Still unverified. Click the link in your email, then tap Refresh Status."
                                            }
                                        }
                                    },
                                    modifier = Modifier.testTag("refresh_verification_status_button")
                                ) {
                                    Text(
                                        text = if (isRefreshingStatus) "Checking..." else "Refresh Status",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.accent
                                    )
                                }
                            }
                            if (resendBannerStatus != null) {
                                Text(
                                    text = resendBannerStatus!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (resendBannerIsSuccess) colors.meshEmerald else colors.error
                                )
                            }
                        }
                    }
                }
            } else if (userEmail.isNotBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.meshEmerald.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, colors.meshEmerald.copy(alpha = 0.40f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("verified_email_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Verified,
                                    contentDescription = "Email Verified",
                                    tint = colors.meshEmerald,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = userEmail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = colors.meshEmerald.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, colors.meshEmerald.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "Verified ✓",
                                    style = LinkuppMonoSmall,
                                    color = colors.meshEmerald,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 7 Navigation Rows
            item {
                GlassCard(
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SettingsNavRow(
                        icon = Icons.Outlined.Person,
                        iconTint = colors.accent,
                        label = "Account & Profile",
                        onClick = { activeDialog = SettingsDialogKind.PROFILE }
                    )
                    SettingsNavRow(
                        icon = Icons.Outlined.Shield,
                        iconTint = colors.meshEmerald,
                        label = "Privacy & Security",
                        onClick = { activeDialog = SettingsDialogKind.PRIVACY }
                    )
                    SettingsNavRow(
                        icon = Icons.Outlined.Notifications,
                        iconTint = colors.onSurface,
                        label = "Notifications & Sounds",
                        onClick = { activeDialog = SettingsDialogKind.NOTIFICATIONS }
                    )
                    SettingsNavRow(
                        icon = Icons.Outlined.Palette,
                        iconTint = colors.accent,
                        label = "Appearance & Themes",
                        onClick = onOpenAppearanceThemes,
                        modifier = Modifier.testTag("open_appearance_themes_row")
                    )
                    SettingsNavRow(
                        icon = Icons.Outlined.Storage,
                        iconTint = colors.onSurface,
                        label = "Data and Storage",
                        onClick = { activeDialog = SettingsDialogKind.STORAGE }
                    )
                    SettingsNavRow(
                        icon = Icons.AutoMirrored.Outlined.HelpOutline,
                        iconTint = colors.onSurface,
                        label = "Help & Support",
                        onClick = { activeDialog = SettingsDialogKind.HELP }
                    )
                    SettingsNavRow(
                        icon = Icons.Outlined.Info,
                        iconTint = colors.onSurface,
                        label = "About Linkupp",
                        onClick = { activeDialog = SettingsDialogKind.ABOUT }
                    )
                }
            }

            // Admin Controls
            item {
                GlassCard(
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "ADMIN CONTROLS",
                        style = LinkuppMonoSmall,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                    SettingsNavRow(
                        icon = Icons.Outlined.TableView,
                        iconTint = colors.meshEmerald,
                        label = "Google Sheets Sync",
                        onClick = { activeDialog = SettingsDialogKind.SHEETS_SYNC }
                    )
                    SettingsNavRow(
                        icon = Icons.Outlined.AdminPanelSettings,
                        iconTint = colors.accent,
                        label = "Database & Users",
                        onClick = { activeDialog = SettingsDialogKind.DB_USERS }
                    )
                    SettingsNavRow(
                        icon = Icons.Outlined.QueryStats,
                        iconTint = colors.officialGold,
                        label = "SQLite Analytics",
                        onClick = { activeDialog = SettingsDialogKind.SQLITE_ANALYTICS }
                    )
                }
            }

            // Log Out button
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.sosRedDeep.copy(alpha = 0.25f),
                    border = BorderStroke(1.dp, colors.sosRed.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onLogout)
                        .testTag("logout_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = null,
                            tint = colors.sosRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Log Out",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurface
                        )
                    }
                }
            }
        }
    }

    activeDialog?.let { dialogKind ->
        SettingsDetailDialog(
            kind = dialogKind,
            prefs = prefs,
            conversationCount = conversationCount,
            messageCount = messageCount,
            contactCount = contactCount,
            callCount = callCount,
            onDismiss = { activeDialog = null },
            onSaveProfile = { name, bio ->
                onUpdateProfile(name, bio)
                activeDialog = null
            },
            onSavePrivacy = { notif, receipts, timer ->
                onUpdatePrivacyAndNotifications(notif, receipts, timer)
                activeDialog = null
            }
        )
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalLinkuppColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(19.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurface
            )
        }
        Icon(
            imageVector = Icons.Filled.ChevronRight,
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun SettingsDetailDialog(
    kind: SettingsDialogKind,
    prefs: UserSessionPrefs,
    conversationCount: Int,
    messageCount: Int,
    contactCount: Int,
    callCount: Int,
    onDismiss: () -> Unit,
    onSaveProfile: (String, String) -> Unit,
    onSavePrivacy: (Boolean, Boolean, String) -> Unit
) {
    val colors = LocalLinkuppColors.current
    var nameInput by remember { mutableStateOf(prefs.displayName) }
    var bioInput by remember { mutableStateOf(prefs.bio) }
    var notifEnabled by remember { mutableStateOf(prefs.notificationsEnabled) }
    var readReceipts by remember { mutableStateOf(prefs.readReceiptsEnabled) }
    var timer by remember { mutableStateOf(prefs.disappearingTimer) }

    val title = when (kind) {
        SettingsDialogKind.PROFILE -> "Account & Profile"
        SettingsDialogKind.PRIVACY -> "Privacy & Security"
        SettingsDialogKind.NOTIFICATIONS -> "Notifications & Sounds"
        SettingsDialogKind.STORAGE -> "Data and Storage"
        SettingsDialogKind.HELP -> "Help & Support"
        SettingsDialogKind.ABOUT -> "About Linkupp"
        SettingsDialogKind.SHEETS_SYNC -> "Google Sheets Sync"
        SettingsDialogKind.DB_USERS -> "Database & Users"
        SettingsDialogKind.SQLITE_ANALYTICS -> "SQLite Analytics"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.glassCard,
        titleContentColor = colors.onSurface,
        textContentColor = colors.onSurfaceVariant,
        title = { Text(title, style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when (kind) {
                    SettingsDialogKind.PROFILE -> {
                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it },
                            label = { Text("Display Name") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.accent,
                                unfocusedBorderColor = colors.borderSubtle,
                                focusedTextColor = colors.onSurface,
                                unfocusedTextColor = colors.onSurface
                            )
                        )
                        OutlinedTextField(
                            value = bioInput,
                            onValueChange = { bioInput = it },
                            label = { Text("Bio") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.accent,
                                unfocusedBorderColor = colors.borderSubtle,
                                focusedTextColor = colors.onSurface,
                                unfocusedTextColor = colors.onSurface
                            )
                        )
                    }
                    SettingsDialogKind.PRIVACY -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Read Receipts", color = colors.onSurface)
                            Switch(checked = readReceipts, onCheckedChange = { readReceipts = it })
                        }
                        Text("Disappearing Messages: $timer", style = LinkuppMonoSmall, color = colors.accent)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("24h", "7d", "Off").forEach { opt ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (timer == opt) colors.primaryContainer else colors.surfaceHigh,
                                    modifier = Modifier.clickable { timer = opt }
                                ) {
                                    Text(
                                        text = opt,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                    SettingsDialogKind.NOTIFICATIONS -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Push & Mesh Alerts", color = colors.onSurface)
                            Switch(checked = notifEnabled, onCheckedChange = { notifEnabled = it })
                        }
                        Text(
                            "Acoustic FSK distress chirps always bypass silent mode for SOS beacons.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    SettingsDialogKind.STORAGE -> {
                        Text("Local Room SQLite: 1.4 MB", color = colors.onSurface)
                        Text("Encrypted Media Cache: 4.8 MB", color = colors.onSurfaceVariant)
                    }
                    SettingsDialogKind.HELP -> {
                        Text(
                            "Off-Grid Mesh routes encrypted payloads via BLE, Wi-Fi Direct, and Acoustic FSK when internet is unavailable.",
                            color = colors.onSurface
                        )
                    }
                    SettingsDialogKind.ABOUT -> {
                        Text("Linkupp Mobile v2.4.0", color = colors.onSurface)
                        Text("Protocol: X25519 + AES-256-GCM + Acoustic FSK", style = LinkuppMonoSmall, color = colors.accent)
                    }
                    SettingsDialogKind.SHEETS_SYNC -> {
                        Text("Telemetry export ready for local audit log.", color = colors.onSurface)
                        Text("Last local snapshot: Today • Verified", style = LinkuppMonoSmall, color = colors.onTertiaryContainer)
                    }
                    SettingsDialogKind.DB_USERS -> {
                        Text("Active Local Account: ${prefs.userEmail}", color = colors.onSurface)
                        Text("Verified Peers in Directory: $contactCount", style = LinkuppMonoSmall, color = colors.accent)
                    }
                    SettingsDialogKind.SQLITE_ANALYTICS -> {
                        Text("linkupp_local.db (Room SQLite)", style = LinkuppMonoSmall, color = colors.accent)
                        Text("• Conversations: $conversationCount", color = colors.onSurface)
                        Text("• Encrypted Messages: $messageCount", color = colors.onSurface)
                        Text("• Contacts & Requests: $contactCount", color = colors.onSurface)
                        Text("• Call Records: $callCount", color = colors.onSurface)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    when (kind) {
                        SettingsDialogKind.PROFILE -> onSaveProfile(nameInput, bioInput)
                        SettingsDialogKind.PRIVACY, SettingsDialogKind.NOTIFICATIONS ->
                            onSavePrivacy(notifEnabled, readReceipts, timer)
                        else -> onDismiss()
                    }
                }
            ) {
                Text(
                    if (kind == SettingsDialogKind.PROFILE || kind == SettingsDialogKind.PRIVACY || kind == SettingsDialogKind.NOTIFICATIONS) {
                        "Save"
                    } else {
                        "Close"
                    },
                    color = colors.accent
                )
            }
        },
        dismissButton = if (kind == SettingsDialogKind.PROFILE || kind == SettingsDialogKind.PRIVACY || kind == SettingsDialogKind.NOTIFICATIONS) {
            {
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = colors.onSurfaceVariant)
                }
            }
        } else null
    )
}
