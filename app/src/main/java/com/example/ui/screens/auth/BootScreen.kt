package com.example.ui.screens.auth

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.AmbientGlowBackground
import com.example.ui.components.LinkuppMonogram
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LinkuppMonoSmall
import com.example.ui.theme.LocalLinkuppColors
import kotlinx.coroutines.delay

@Composable
fun BootScreen(
    onBootComplete: () -> Unit
) {
    val colors = LocalLinkuppColors.current
    val sweepFraction = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        sweepFraction.animateTo(
            targetValue = 0.78f,
            animationSpec = tween(
                durationMillis = 1500,
                easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
            )
        )
        delay(350L)
        onBootComplete()
    }

    AmbientGlowBackground(
        modifier = Modifier
            .testTag("boot_screen")
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onBootComplete
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(32.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                // Circular progress ring + Glass Medallion
                Box(
                    modifier = Modifier.size(112.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                        drawCircle(
                            color = colors.onSurface.copy(alpha = 0.08f),
                            style = stroke
                        )
                        drawArc(
                            brush = Brush.linearGradient(listOf(ElectricBlue, CyanHighlight)),
                            startAngle = -90f,
                            sweepAngle = 360f * sweepFraction.value,
                            useCenter = false,
                            style = stroke
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(CircleShape)
                            .background(colors.glassCard.copy(alpha = 0.85f))
                            .border(1.dp, colors.borderSubtle, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        LinkuppMonogram(size = 44.dp)
                    }
                }

                // Brand title & tagline
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Linkupp",
                        style = MaterialTheme.typography.displayLarge,
                        color = colors.onSurface
                    )
                    Text(
                        text = "Connect freely. Chat privately.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }

                // Live status chip
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colors.surfaceHigh.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, colors.borderSubtle)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(colors.accent, CircleShape)
                        )
                        Text(
                            text = "Starting Linkupp...",
                            style = LinkuppMonoSmall,
                            color = colors.accent
                        )
                    }
                }
            }

            // Bottom E2EE badge
            Surface(
                modifier = Modifier.padding(bottom = 12.dp),
                shape = RoundedCornerShape(999.dp),
                color = colors.meshEmerald.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, colors.meshEmerald.copy(alpha = 0.28f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = "Encrypted",
                        tint = colors.meshEmerald,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "End-to-End Encrypted",
                        style = LinkuppMonoSmall,
                        color = colors.onTertiaryContainer
                    )
                }
            }
        }
    }
}
