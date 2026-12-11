package com.example.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.GlassCard
import com.example.ui.theme.ChatFontSize
import com.example.ui.theme.LightBorder
import com.example.ui.theme.LightCard
import com.example.ui.theme.LightInk
import com.example.ui.theme.LinkuppMonoSmall
import com.example.ui.theme.LinkuppPaletteId
import com.example.ui.theme.LocalLinkuppColors
import com.example.ui.theme.paletteColors

@Composable
fun AppearanceThemesScreen(
    currentPalette: LinkuppPaletteId,
    currentFontSize: ChatFontSize,
    onSelectPalette: (LinkuppPaletteId) -> Unit,
    onSelectFontSize: (ChatFontSize) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalLinkuppColors.current
    val darkPalettes = listOf(
        LinkuppPaletteId.MIDNIGHT_NAVY,
        LinkuppPaletteId.OBSIDIAN_CHARCOAL,
        LinkuppPaletteId.DEEP_AMETHYST,
        LinkuppPaletteId.RUBY_NOIR,
        LinkuppPaletteId.MATRIX_EMERALD
    )
    val lightPalettes = listOf(
        LinkuppPaletteId.PURE_CLOUD,
        LinkuppPaletteId.WARM_SAND,
        LinkuppPaletteId.MINT_BLOSSOM,
        LinkuppPaletteId.ROSE_SUNSET,
        LinkuppPaletteId.NORDIC_FROST
    )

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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.background.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, colors.borderSubtle),
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onBack)
                        .testTag("themes_back_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Settings",
                            tint = colors.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Text(
                    text = "Appearance & Themes",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.onSurface
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Active / Signature Hero Card
            item {
                val isSignature = currentPalette == LinkuppPaletteId.SIGNATURE
                GlassCard(
                    cornerRadius = 20.dp,
                    borderColor = if (isSignature) colors.accent.copy(alpha = 0.45f) else colors.borderSubtle,
                    contentPadding = PaddingValues(16.dp),
                    onClick = { onSelectPalette(LinkuppPaletteId.SIGNATURE) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = currentPalette.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface
                            )
                            Text(
                                text = currentPalette.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = colors.primaryContainer.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.40f))
                        ) {
                            Text(
                                text = "ACTIVE",
                                style = LinkuppMonoSmall,
                                color = colors.accent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            // Dark Palettes
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Dark Palettes",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                    PaletteGrid(
                        palettes = darkPalettes,
                        currentPalette = currentPalette,
                        isLightGrid = false,
                        onSelect = onSelectPalette
                    )
                }
            }

            // Light Palettes
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Light Palettes",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                    PaletteGrid(
                        palettes = lightPalettes,
                        currentPalette = currentPalette,
                        isLightGrid = true,
                        onSelect = onSelectPalette
                    )
                }
            }

            // Chat Font Size
            item {
                GlassCard(
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Chat Font Size",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurface
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.background.copy(alpha = 0.82f),
                            border = BorderStroke(1.dp, colors.borderSubtle)
                        ) {
                            Row(
                                modifier = Modifier.padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                ChatFontSize.entries.forEach { sizeOption ->
                                    val selected = sizeOption == currentFontSize
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (selected) colors.primaryContainer.copy(alpha = 0.75f) else Color.Transparent,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { onSelectFontSize(sizeOption) }
                                            .testTag("font_size_${sizeOption.label}")
                                    ) {
                                        Text(
                                            text = sizeOption.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) colors.onSurface else colors.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PaletteGrid(
    palettes: List<LinkuppPaletteId>,
    currentPalette: LinkuppPaletteId,
    isLightGrid: Boolean,
    onSelect: (LinkuppPaletteId) -> Unit
) {
    val colors = LocalLinkuppColors.current
    val rows = palettes.chunked(2)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { palette ->
                    val selected = palette == currentPalette
                    val previewColors = paletteColors(palette)
                    val cardBg = if (isLightGrid) LightCard else previewColors.glassCard
                    val cardText = if (isLightGrid) LightInk else previewColors.onSurface
                    val borderColor = when {
                        selected -> previewColors.accent
                        isLightGrid -> LightBorder
                        else -> colors.borderSubtle
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = cardBg,
                        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelect(palette) }
                            .testTag("palette_${palette.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = palette.title,
                                style = MaterialTheme.typography.labelMedium,
                                color = cardText
                            )
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .background(previewColors.accent, RoundedCornerShape(999.dp))
                            )
                        }
                    }
                }
            }
        }
    }
}
