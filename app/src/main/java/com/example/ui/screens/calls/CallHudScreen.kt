package com.example.ui.screens.calls

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material.icons.filled.VolumeUp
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.ActiveCallUiState
import com.example.ui.components.AmbientGlowBackground
import com.example.ui.components.GlassCard
import com.example.ui.components.LinkuppAvatar
import com.example.ui.theme.LinkuppMonoSmall
import com.example.ui.theme.LocalLinkuppColors
import kotlinx.coroutines.delay

@Composable
fun CallHudScreen(
    call: ActiveCallUiState,
    onDeclineOrEnd: () -> Unit
) {
    val colors = LocalLinkuppColors.current
    var isConnected by remember { mutableStateOf(!call.isIncoming) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var isMuted by remember { mutableStateOf(false) }
    var isCameraOff by remember { mutableStateOf(!call.isVideo) }
    var isSpeakerOn by remember { mutableStateOf(true) }

    LaunchedEffect(isConnected) {
        if (isConnected) {
            while (true) {
                delay(1000L)
                elapsedSeconds++
            }
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "call_pulse")
    val ring1 by pulseTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(tween(2200), RepeatMode.Restart),
        label = "ring1"
    )
    val ring2 by pulseTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(tween(2200, delayMillis = 700), RepeatMode.Restart),
        label = "ring2"
    )

    val statusText = if (isConnected) {
        "Connected • %02d:%02d".format(elapsedSeconds / 60, elapsedSeconds % 60)
    } else if (call.isVideo) {
        "Incoming Video Call..."
    } else {
        "Incoming Voice Call..."
    }

    AmbientGlowBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            GlassCard(
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(28.dp),
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colors.meshEmerald.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, colors.meshEmerald.copy(alpha = 0.28f))
                    ) {
                        Text(
                            text = "🔒 End-to-End Encrypted • Linkupp Call",
                            style = LinkuppMonoSmall,
                            color = colors.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }

                    // Pulsing concentric rings + Avatar
                    Box(
                        modifier = Modifier.size(144.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(136.dp)
                                .scale(ring1)
                                .border(1.dp, colors.accent.copy(alpha = 0.35f), CircleShape)
                        )
                        Box(
                            modifier = Modifier
                                .size(116.dp)
                                .scale(ring2)
                                .border(1.dp, colors.meshEmerald.copy(alpha = 0.35f), CircleShape)
                        )
                        LinkuppAvatar(
                            imageUrl = call.avatarUrl,
                            initials = call.initials,
                            contentDescription = call.contactName,
                            size = 96.dp,
                            modifier = Modifier.border(2.dp, colors.accent.copy(alpha = 0.65f), CircleShape)
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = call.contactName,
                            style = MaterialTheme.typography.headlineLarge,
                            color = colors.onSurface
                        )
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isConnected) colors.meshEmerald else colors.accent
                        )
                    }

                    if (!isConnected) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(32.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(colors.error, CircleShape)
                                        .clickable(onClick = onDeclineOrEnd)
                                        .testTag("decline_call_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CallEnd,
                                        contentDescription = "Decline call",
                                        tint = Color.White,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                Text(
                                    text = "Decline",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.onSurfaceVariant
                                )
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(colors.meshEmerald, CircleShape)
                                        .clickable { isConnected = true }
                                        .testTag("answer_call_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Videocam,
                                        contentDescription = "Answer call",
                                        tint = Color(0xFF002113),
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                Text(
                                    text = "Answer",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.onTertiaryContainer
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CallControlChip(
                                icon = if (isMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                                label = if (isMuted) "Unmute" else "Mute",
                                active = isMuted,
                                onClick = { isMuted = !isMuted }
                            )
                            CallControlChip(
                                icon = if (isCameraOff) Icons.Filled.VideocamOff else Icons.Filled.Videocam,
                                label = if (isCameraOff) "Cam Off" else "Camera",
                                active = !isCameraOff,
                                onClick = { isCameraOff = !isCameraOff }
                            )
                            CallControlChip(
                                icon = Icons.Filled.VolumeUp,
                                label = "Speaker",
                                active = isSpeakerOn,
                                onClick = { isSpeakerOn = !isSpeakerOn }
                            )
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(colors.error, CircleShape)
                                        .clickable(onClick = onDeclineOrEnd)
                                        .testTag("end_call_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CallEnd,
                                        contentDescription = "End call",
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Text(
                                    text = "End",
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

@Composable
private fun CallControlChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalLinkuppColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = if (active) colors.primaryContainer.copy(alpha = 0.7f) else colors.surfaceHigh,
            border = BorderStroke(1.dp, if (active) colors.accent.copy(alpha = 0.45f) else colors.borderSubtle),
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .clickable(onClick = onClick)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (active) colors.accent else colors.onSurface,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant
        )
    }
}
