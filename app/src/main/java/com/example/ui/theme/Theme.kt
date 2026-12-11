package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

val LinkuppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun LinkuppTheme(
    paletteId: LinkuppPaletteId = LinkuppPaletteId.SIGNATURE,
    chatFontSize: ChatFontSize = ChatFontSize.MEDIUM,
    content: @Composable () -> Unit
) {
    val extended = paletteColors(paletteId)
    val materialScheme = if (extended.isDark) {
        darkColorScheme(
            primary = extended.primary,
            onPrimary = extended.onPrimary,
            primaryContainer = extended.primaryContainer,
            onPrimaryContainer = extended.onPrimaryContainer,
            secondary = extended.accent,
            onSecondary = extended.onAccent,
            tertiary = extended.meshEmerald,
            onTertiary = OnTertiaryDark,
            tertiaryContainer = extended.tertiaryContainer,
            onTertiaryContainer = extended.onTertiaryContainer,
            background = extended.background,
            onBackground = extended.onSurface,
            surface = extended.background,
            onSurface = extended.onSurface,
            surfaceVariant = extended.glassCard,
            onSurfaceVariant = extended.onSurfaceVariant,
            surfaceContainer = extended.glassCard,
            surfaceContainerHigh = extended.surfaceHigh,
            outline = extended.outline,
            outlineVariant = extended.borderSubtle,
            error = extended.error,
            onError = extended.onError
        )
    } else {
        lightColorScheme(
            primary = extended.primary,
            onPrimary = extended.onPrimary,
            primaryContainer = extended.primaryContainer,
            onPrimaryContainer = extended.onPrimaryContainer,
            secondary = extended.accent,
            onSecondary = extended.onAccent,
            tertiary = extended.meshEmerald,
            onTertiary = extended.onPrimary,
            tertiaryContainer = extended.tertiaryContainer,
            onTertiaryContainer = extended.onTertiaryContainer,
            background = extended.background,
            onBackground = extended.onSurface,
            surface = extended.background,
            onSurface = extended.onSurface,
            surfaceVariant = extended.glassCard,
            onSurfaceVariant = extended.onSurfaceVariant,
            surfaceContainer = extended.glassCard,
            surfaceContainerHigh = extended.surfaceHigh,
            outline = extended.outline,
            outlineVariant = extended.borderSubtle,
            error = extended.error,
            onError = extended.onError
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !extended.isDark
                controller.isAppearanceLightNavigationBars = !extended.isDark
            }
        }
    }

    CompositionLocalProvider(
        LocalLinkuppColors provides extended,
        LocalChatFontScale provides chatFontSize.scale
    ) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = LinkuppTypography,
            shapes = LinkuppShapes,
            content = content
        )
    }
}
