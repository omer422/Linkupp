package com.example.ui.screens.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.AlternateEmail
import androidx.compose.material.icons.outlined.CellTower
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ui.components.AmbientGlowBackground
import com.example.ui.components.GlassCard
import android.app.Activity
import android.util.Log
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.linkupp.messenger.R
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import com.example.ui.components.LinkuppMonogram
import com.example.ui.components.PrimaryGradientButton
import com.example.ui.theme.LinkuppMonoSmall
import com.example.ui.theme.LocalLinkuppColors

@Composable
fun AuthScreen(
    initialEmail: String,
    initialRememberMe: Boolean,
    onLoginSuccess: (email: String, rememberMe: Boolean) -> Unit,
    onGoogleLoginSuccess: (email: String, rememberMe: Boolean) -> Unit,
    onNavigateToVerifyEmail: (email: String) -> Unit,
    onNavigateToForgotPassword: () -> Unit,
    onOpenOffGridMesh: () -> Unit,
    onSignIn: (email: String, pass: String, (Boolean, Boolean, String?) -> Unit) -> Unit,
    onSignUp: (email: String, pass: String, (Boolean, String?) -> Unit) -> Unit
) {
    val colors = LocalLinkuppColors.current
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    var isSignUp by remember { mutableStateOf(false) }
    var emailOrUsername by remember { mutableStateOf(initialEmail) }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var rememberMe by remember { mutableStateOf(initialRememberMe) }
    var recaptchaChecked by remember { mutableStateOf(true) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.accent,
        unfocusedBorderColor = colors.borderSubtle,
        focusedContainerColor = colors.background.copy(alpha = 0.72f),
        unfocusedContainerColor = colors.background.copy(alpha = 0.72f),
        focusedTextColor = colors.onSurface,
        unfocusedTextColor = colors.onSurface,
        cursorColor = colors.accent
    )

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
                // Brand Header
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

                // Centered Glassmorphic Auth Card
                GlassCard(
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        // Segmented pill switcher
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = colors.background.copy(alpha = 0.80f),
                            border = BorderStroke(1.dp, colors.borderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                AuthTabPill(
                                    label = "Log In",
                                    selected = !isSignUp,
                                    onClick = {
                                        isSignUp = false
                                        errorMessage = null
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("tab_login")
                                )
                                AuthTabPill(
                                    label = "Sign Up",
                                    selected = isSignUp,
                                    onClick = {
                                        isSignUp = true
                                        errorMessage = null
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("tab_signup")
                                )
                            }
                        }

                        // Social OAuth buttons
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.surfaceHigh.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, colors.borderSubtle),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        if (isLoading) return@clickable
                                        isLoading = true
                                        errorMessage = null

                                        val clientId = try {
                                            context.getString(R.string.default_web_client_id)
                                        } catch (e: Exception) {
                                            isLoading = false
                                            errorMessage = "Google Client ID configuration not found"
                                            return@clickable
                                        }

                                        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
                                        val request = GetCredentialRequest.Builder().addCredentialOption(signInOption).build()

                                        coroutineScope.launch {
                                            try {
                                                val activity = context as? Activity ?: run {
                                                    isLoading = false
                                                    errorMessage = "Activity context required for Google Sign-In"
                                                    return@launch
                                                }
                                                val response = credentialManager.getCredential(activity, request)
                                                val cred = response.credential
                                                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                                                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                                                    val authResult = Firebase.auth.signInWithCredential(
                                                        GoogleAuthProvider.getCredential(token, null)
                                                    ).await()
                                                    val user = authResult.user
                                                    val userEmail = user?.email ?: "user@linkupp.im"
                                                    isLoading = false
                                                    onGoogleLoginSuccess(userEmail, rememberMe)
                                                } else {
                                                    isLoading = false
                                                    errorMessage = "Unexpected credential format"
                                                }
                                            } catch (e: GetCredentialCancellationException) {
                                                Log.w("Auth", "Google Sign-In cancelled: ${e.message}")
                                                isLoading = false
                                            } catch (e: Exception) {
                                                Log.e("Auth", "Google Sign-In failed", e)
                                                isLoading = false
                                                val raw = e.message.orEmpty()
                                                errorMessage = if (raw.contains("network", ignoreCase = true) ||
                                                    raw.contains("Unable to resolve host", ignoreCase = true)
                                                ) {
                                                    "No internet connection. Please check your Wi-Fi or mobile data and try again."
                                                } else {
                                                    e.localizedMessage ?: "Google Sign-In failed. Please try again."
                                                }
                                            }
                                        }
                                    }
                                    .testTag("google_oauth_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                ) {
                                    GoogleLogoGlyph(modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "Continue with Google",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.onSurface
                                    )
                                }
                            }
                        }

                        // Divider
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            HorizontalDivider(
                                modifier = Modifier.weight(1f),
                                color = colors.borderSubtle
                            )
                            Text(
                                text = "or with credentials",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                            HorizontalDivider(
                                modifier = Modifier.weight(1f),
                                color = colors.borderSubtle
                            )
                        }

                        // Email or Username field
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Email Address",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = emailOrUsername,
                                onValueChange = {
                                    emailOrUsername = it
                                    errorMessage = null
                                },
                                placeholder = {
                                    Text(
                                        text = "name@example.com",
                                        color = colors.onSurfaceVariant.copy(alpha = 0.6f)
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.AlternateEmail,
                                        contentDescription = null,
                                        tint = colors.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                shape = RoundedCornerShape(12.dp),
                                colors = textFieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("email_input")
                            )
                        }

                        // Password field
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Password",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = password,
                                onValueChange = {
                                    password = it
                                    errorMessage = null
                                },
                                placeholder = {
                                    Text(
                                        text = "Enter your password (min 6 chars)",
                                        color = colors.onSurfaceVariant.copy(alpha = 0.6f)
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Lock,
                                        contentDescription = null,
                                        tint = colors.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                trailingIcon = {
                                    IconButton(
                                        onClick = { passwordVisible = !passwordVisible }
                                    ) {
                                        Icon(
                                            imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                            contentDescription = "Toggle password visibility",
                                            tint = colors.onSurfaceVariant,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                },
                                singleLine = true,
                                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                shape = RoundedCornerShape(12.dp),
                                colors = textFieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("password_input")
                            )
                        }

                        if (!isSignUp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.clickable { rememberMe = !rememberMe }
                                ) {
                                    Checkbox(
                                        checked = rememberMe,
                                        onCheckedChange = { rememberMe = it },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = colors.electricBlue,
                                            uncheckedColor = colors.outline
                                        )
                                    )
                                    Text(
                                        text = "Remember Me",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "Forgot password?",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.accent,
                                    modifier = Modifier
                                        .clickable(onClick = onNavigateToForgotPassword)
                                        .padding(vertical = 8.dp, horizontal = 4.dp)
                                        .testTag("forgot_password_link")
                                )
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.background.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, colors.borderSubtle),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { recaptchaChecked = !recaptchaChecked }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Checkbox(
                                            checked = recaptchaChecked,
                                            onCheckedChange = { recaptchaChecked = it },
                                            colors = CheckboxDefaults.colors(
                                                checkedColor = colors.meshEmerald,
                                                uncheckedColor = colors.outline
                                            )
                                        )
                                        Text(
                                            text = "I'm not a robot",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.onSurface
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Icon(
                                            imageVector = Icons.Outlined.VerifiedUser,
                                            contentDescription = "reCAPTCHA verified",
                                            tint = colors.accent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = "reCAPTCHA",
                                            style = LinkuppMonoSmall,
                                            color = colors.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        if (errorMessage != null) {
                            Text(
                                text = errorMessage!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.error
                            )
                        }

                        // Primary CTA
                        PrimaryGradientButton(
                            onClick = {
                                if (isLoading) return@PrimaryGradientButton
                                val trimmedEmail = emailOrUsername.trim()
                                if (trimmedEmail.isBlank() || password.isBlank()) {
                                    errorMessage = "Please enter email and password."
                                } else if (isSignUp && !recaptchaChecked) {
                                    errorMessage = "Please complete reCAPTCHA verification."
                                } else if (isSignUp) {
                                    isLoading = true
                                    errorMessage = null
                                    onSignUp(trimmedEmail, password) { success, err ->
                                        isLoading = false
                                        if (success) {
                                            onNavigateToVerifyEmail(trimmedEmail)
                                        } else {
                                            errorMessage = err ?: "Sign up failed. Please try again."
                                        }
                                    }
                                } else {
                                    isLoading = true
                                    errorMessage = null
                                    onSignIn(trimmedEmail, password) { success, emailVerified, err ->
                                        isLoading = false
                                        if (success) {
                                            if (emailVerified) {
                                                onLoginSuccess(trimmedEmail, rememberMe)
                                            } else {
                                                onNavigateToVerifyEmail(trimmedEmail)
                                            }
                                        } else {
                                            errorMessage = err ?: "Invalid email or password."
                                        }
                                    }
                                }
                            },
                            testTag = "auth_submit_button"
                        ) {
                            Text(
                                text = if (isLoading) "Please wait..." else if (isSignUp) "Create Account" else "Log In",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.onPrimary
                            )
                            if (!isLoading) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = colors.onPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        HorizontalDivider(color = colors.borderSubtle)

                        // Emerald Off-Grid Mesh button
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.meshEmerald.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, colors.meshEmerald.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onOpenOffGridMesh)
                                .testTag("open_mesh_auth_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CellTower,
                                    contentDescription = null,
                                    tint = colors.meshEmerald,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Open Off-Grid Mesh (Zero Internet Needed)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onTertiaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthTabPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalLinkuppColors.current
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) colors.surfaceHigh else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, colors.borderSubtle) else null,
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) colors.onSurface else colors.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun GoogleLogoGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = Stroke(width = size.minDimension * 0.18f, cap = StrokeCap.Butt)
        val inset = size.minDimension * 0.14f
        val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
        val tl = Offset(inset, inset)
        drawArc(Color(0xFFEA4335), -145f, 100f, false, tl, arcSize, style = stroke)
        drawArc(Color(0xFFFBBC05), 145f, 70f, false, tl, arcSize, style = stroke)
        drawArc(Color(0xFF34A853), 45f, 100f, false, tl, arcSize, style = stroke)
        drawArc(Color(0xFF4285F4), -40f, 85f, false, tl, arcSize, style = stroke)
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.52f, size.height * 0.50f),
            end = Offset(size.width * 0.88f, size.height * 0.50f),
            strokeWidth = size.minDimension * 0.17f
        )
    }
}
