package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stream
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CellTower
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Stream
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LocalLinkuppColors
import com.example.ui.theme.MeshEmerald

@Composable
fun AmbientGlowBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalLinkuppColors.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Lightweight multi-stop radial ambient glow matching Stitch Boot/Auth backgrounds without GPU blur passes
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(440.dp)
                .offset(x = (-16).dp, y = (-24).dp)
                .background(
                    Brush.radialGradient(
                        0.0f to colors.electricBlue.copy(alpha = if (colors.isDark) 0.16f else 0.08f),
                        0.55f to colors.electricBlue.copy(alpha = if (colors.isDark) 0.06f else 0.03f),
                        1.0f to Color.Transparent
                    ),
                    CircleShape
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(320.dp)
                .offset(x = 36.dp, y = 24.dp)
                .background(
                    Brush.radialGradient(
                        0.0f to colors.accent.copy(alpha = if (colors.isDark) 0.12f else 0.06f),
                        0.55f to colors.accent.copy(alpha = if (colors.isDark) 0.04f else 0.02f),
                        1.0f to Color.Transparent
                    ),
                    CircleShape
                )
        )
        content()
    }
}

/**
 * Exact Linkupp interlocking chat-bubble + L monogram rendered cleanly on Compose Canvas.
 */
@Composable
fun LinkuppMonogram(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp
) {
    val colors = LocalLinkuppColors.current
    val primaryStroke = if (colors.isDark) colors.onSurface else colors.primary
    Canvas(modifier = modifier.size(size)) {
        val s = this.size.minDimension / 48f
        val strokeWidth = 3f * s

        // Left speech bubble
        val bubble1 = Path().apply {
            moveTo(12f * s, 10f * s)
            lineTo(29f * s, 10f * s)
            cubicTo(30.6569f * s, 10f * s, 32f * s, 11.3431f * s, 32f * s, 13f * s)
            lineTo(32f * s, 16f * s)
            moveTo(12f * s, 10f * s)
            cubicTo(10.3431f * s, 10f * s, 9f * s, 11.3431f * s, 9f * s, 13f * s)
            lineTo(9f * s, 31f * s)
            cubicTo(9f * s, 32.6569f * s, 10.3431f * s, 34f * s, 12f * s, 34f * s)
            lineTo(15f * s, 34f * s)
            lineTo(12f * s, 39f * s)
            lineTo(19.5f * s, 34f * s)
            lineTo(29f * s, 34f * s)
            cubicTo(30.6569f * s, 34f * s, 32f * s, 32.6569f * s, 32f * s, 31f * s)
            lineTo(32f * s, 27f * s)
        }
        drawPath(
            path = bubble1,
            color = primaryStroke,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Inner 'L'
        val letterL = Path().apply {
            moveTo(16f * s, 16f * s)
            lineTo(16f * s, 27f * s)
            lineTo(25f * s, 27f * s)
        }
        drawPath(
            path = letterL,
            color = primaryStroke,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Interlocking cyan-blue speech bubble
        val bubble2 = Path().apply {
            moveTo(22f * s, 14f * s)
            cubicTo(22f * s, 11.7909f * s, 23.7909f * s, 10f * s, 26f * s, 10f * s)
            lineTo(36f * s, 10f * s)
            cubicTo(37.6569f * s, 10f * s, 39f * s, 11.3431f * s, 39f * s, 13f * s)
            lineTo(39f * s, 28f * s)
            cubicTo(39f * s, 29.6569f * s, 37.6569f * s, 31f * s, 36f * s, 31f * s)
            lineTo(33f * s, 31f * s)
            lineTo(36f * s, 36f * s)
            lineTo(28.5f * s, 31f * s)
            lineTo(26f * s, 31f * s)
        }
        drawPath(
            path = bubble2,
            brush = Brush.linearGradient(
                colors = listOf(CyanHighlight, ElectricBlue),
                start = Offset(16f * s, 8f * s),
                end = Offset(40f * s, 36f * s)
            ),
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
    backgroundColor: Color? = null,
    cornerRadius: Dp = 16.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalLinkuppColors.current
    val shape = RoundedCornerShape(cornerRadius)
    val bg = backgroundColor ?: colors.glassCard.copy(alpha = if (colors.isDark) 0.86f else 1f)
    val border = borderColor ?: colors.borderSubtle

    Surface(
        modifier = modifier
            .then(
                if (onClick != null) Modifier.clip(shape).clickable(onClick = onClick) else Modifier
            ),
        shape = shape,
        color = bg,
        border = BorderStroke(1.dp, border),
        tonalElevation = if (colors.isDark) 2.dp else 1.dp
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun PrimaryGradientButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    testTag: String? = null,
    content: @Composable RowScope.() -> Unit
) {
    val colors = LocalLinkuppColors.current
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .fillMaxWidth()
            .height(48.dp)
            .clip(shape)
            .background(
                brush = Brush.horizontalGradient(
                    listOf(
                        colors.primaryContainer.copy(alpha = if (enabled) 1f else 0.5f),
                        colors.primary.copy(alpha = if (enabled) 1f else 0.5f)
                    )
                ),
                shape = shape
            )
            .border(
                width = 1.dp,
                color = colors.accent.copy(alpha = if (enabled) 0.40f else 0.15f),
                shape = shape
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 20.dp),
            content = content
        )
    }
}

@Composable
fun LinkuppAvatar(
    imageUrl: String?,
    initials: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    statusColor: Color? = null,
    ringBrush: Brush? = null
) {
    val colors = LocalLinkuppColors.current
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        val innerModifier = if (ringBrush != null) {
            Modifier
                .fillMaxSize()
                .background(ringBrush, CircleShape)
                .padding(2.dp)
                .clip(CircleShape)
                .background(colors.background, CircleShape)
                .padding(2.dp)
                .clip(CircleShape)
        } else {
            Modifier
                .fillMaxSize()
                .clip(CircleShape)
        }

        Box(
            modifier = innerModifier
                .background(colors.surfaceHigh, CircleShape)
                .border(1.dp, colors.borderSubtle, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (!imageUrl.isNullOrBlank()) {
                SubcomposeAsyncImage(
                    model = imageUrl,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                    loading = {
                        Text(
                            text = initials,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.accent
                        )
                    },
                    error = {
                        Text(
                            text = initials,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.accent
                        )
                    }
                )
            } else {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.accent
                )
            }
        }

        if (statusColor != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(12.dp)
                    .background(statusColor, CircleShape)
                    .border(2.dp, colors.background, CircleShape)
            )
        }
    }
}

enum class MainNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    CHATS("chats", "Chats", Icons.Filled.ChatBubble, Icons.Outlined.ChatBubbleOutline),
    CONTACTS("contacts", "Contacts", Icons.Filled.Group, Icons.Outlined.Group),
    CALLS("calls", "Calls", Icons.Filled.Call, Icons.Outlined.Call),
    OFF_GRID("mesh", "Off-Grid", Icons.Filled.CellTower, Icons.Outlined.CellTower),
    UPDATES("updates", "Updates", Icons.Filled.Stream, Icons.Outlined.Stream),
    SETTINGS("settings", "Settings", Icons.Filled.Settings, Icons.Outlined.Settings)
}

@Composable
fun LinkuppBottomNavBar(
    currentTab: MainNavTab,
    isMeshActive: Boolean,
    onSelectTab: (MainNavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalLinkuppColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = colors.glassCard.copy(alpha = if (colors.isDark) 0.94f else 0.98f),
        border = BorderStroke(1.dp, colors.borderSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MainNavTab.entries.forEach { tab ->
                val isSelected = tab == currentTab
                val isOffGrid = tab == MainNavTab.OFF_GRID
                val itemColor = when {
                    isOffGrid && isMeshActive -> MeshEmerald
                    isOffGrid -> colors.onTertiaryContainer
                    isSelected -> colors.accent
                    else -> colors.onSurfaceVariant
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectTab(tab) }
                        .padding(vertical = 6.dp)
                        .testTag("nav_tab_${tab.route}"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box {
                            Icon(
                                imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label,
                                tint = itemColor,
                                modifier = Modifier.size(21.dp)
                            )
                            if (isOffGrid && isMeshActive) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 3.dp, y = (-1).dp)
                                        .size(6.dp)
                                        .background(MeshEmerald, CircleShape)
                                )
                            }
                        }
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = itemColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
