package com.example.ui.screens.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.ui.components.AmbientGlowBackground
import com.example.ui.components.GlassCard
import com.example.ui.components.LinkuppMonogram
import com.example.ui.components.PrimaryGradientButton
import com.example.ui.theme.LinkuppMonoSmall
import com.example.ui.theme.LocalLinkuppColors
import kotlinx.coroutines.delay

@Composable
fun EmailVerificationScreen(
    email: String,
    onVerified: () -> Unit,
    onBackToLogin: () -> Unit,
    onCheckVerified: ((Boolean, String?) -> Unit) -> Unit = {},
    onResendEmail: ((Boolean, String?) -> Unit) -> Unit = {}
) {
    val colors = LocalLinkuppColors.current
    var resendSeconds by remember { mutableIntStateOf(30) }
    var isChecking by remember { mutableStateOf(false) }
    var isResending by remember { mutableStateOf(false) }
    var resendFeedback by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            if (resendSeconds > 0) resendSeconds--
        }
    }

    val resendFormatted = "00:%02d".format(resendSeconds)

    AmbientGlowBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                modifier = Modifier.widthIn(max = 460.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LinkuppMonogram(size = 34.dp)
                    Column {
                        Text(
                            text = "Linkupp",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface
                        )
                        Text(
                            text = "Connect freely. Chat privately.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                }

                GlassCard(
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Verify your email",
                                style = MaterialTheme.typography.headlineMedium,
                                color = colors.onSurface
                            )
                            Text(
                                text = "Email verification is required before entering Linkupp. Check your inbox and click the verification link we sent.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant
                            )
                        }

                        // Delivery notice banner
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.primaryContainer.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, colors.electricBlue.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MarkEmailRead,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Verification link sent",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.onPrimaryContainer
                                    )
                                    Text(
                                        text = buildAnnotatedString {
                                            append("Open the verification link sent to ")
                                            withStyle(SpanStyle(fontWeight = FontWeight.Medium, color = colors.onSurface)) {
                                                append(email.ifBlank { "your email" })
                                            }
                                            append(", then tap \"I've Verified My Email\" below.")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (resendFeedback != null) {
                            Text(
                                text = resendFeedback!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.meshEmerald
                            )
                        }

                        if (errorMsg != null) {
                            Text(
                                text = errorMsg!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.error
                            )
                        }

                        PrimaryGradientButton(
                            onClick = {
                                if (isChecking) return@PrimaryGradientButton
                                isChecking = true
                                errorMsg = null
                                resendFeedback = null
                                onCheckVerified { verified, err ->
                                    isChecking = false
                                    if (err != null) {
                                        errorMsg = err
                                    } else if (verified) {
                                        onVerified()
                                    } else {
                                        errorMsg = "Email is not verified yet. Please click the verification link in your inbox (or spam folder) and try again."
                                    }
                                }
                            },
                            testTag = "verify_email_button"
                        ) {
                            Text(
                                text = if (isChecking) "Checking Verification..." else "I've Verified My Email",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.onPrimary
                            )
                            if (!isChecking) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = colors.onPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        HorizontalDivider(color = colors.borderSubtle)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .clickable(enabled = resendSeconds == 0 && !isResending) {
                                        isResending = true
                                        errorMsg = null
                                        resendFeedback = null
                                        onResendEmail { success, msg ->
                                            isResending = false
                                            if (success) {
                                                resendSeconds = 30
                                                resendFeedback = msg ?: "Verification link resent! Check your inbox."
                                            } else {
                                                errorMsg = msg ?: "Could not resend verification email."
                                            }
                                        }
                                    }
                                    .padding(vertical = 8.dp)
                                    .testTag("resend_verification_link_button")
                            ) {
                                Text(
                                    text = if (isResending) "Sending..." else "Resend Email",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (resendSeconds == 0 && !isResending) colors.accent else colors.onSurfaceVariant
                                )
                                if (resendSeconds > 0 && !isResending) {
                                    Text(
                                        text = "($resendFormatted)",
                                        style = LinkuppMonoSmall,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .clickable(onClick = onBackToLogin)
                                    .padding(vertical = 8.dp)
                                    .testTag("back_to_login_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = null,
                                    tint = colors.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Back to Log In",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
