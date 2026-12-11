package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Core Stitch Design Palette Tokens
val ObsidianBg = Color(0xFF060B17)
val GlassCardBg = Color(0xFF0D162A)
val SurfaceContainerHigh = Color(0xFF161B28)
val ElectricBlue = Color(0xFF1877F2)
val CyanHighlight = Color(0xFF00D2FF)
val MeshEmerald = Color(0xFF10B981)
val OfficialGold = Color(0xFFF59E0B)
val PttPurple = Color(0xFF7C3AED)
val SosRed = Color(0xFFEF4444)
val SosRedDeep = Color(0xFFB91C1C)

val LightCanvas = Color(0xFFF4F6FB)
val LightCard = Color(0xFFFFFFFF)
val LightInk = Color(0xFF0F172A)
val LightMuted = Color(0xFF475569)
val LightBorder = Color(0xFFCBD5E1)

val CrispWhite = Color(0xFFF8FAFC)
val MutedSlate = Color(0xFF94A3B8)
val OutlineGray = Color(0xFF414755)
val OutlineVariant = Color(0xFF2B303E)

val PrimaryBlue = Color(0xFF005BC0)
val PrimaryContainerBlue = Color(0xFF002E69)
val OnPrimaryContainerBlue = Color(0xFFD8E2FF)
val OnSecondaryDark = Color(0xFF001F28)
val OnTertiaryDark = Color(0xFF002113)
val TertiaryContainerEmerald = Color(0xFF003824)
val OnTertiaryContainerEmerald = Color(0xFF6FFBBE)
val ErrorRed = Color(0xFFDD3739)
val OnErrorDark = Color(0xFF060606)

enum class LinkuppPaletteId(
    val title: String,
    val subtitle: String,
    val isDark: Boolean
) {
    SIGNATURE("Linkupp Signature", "Obsidian-Glass Dark (Default)", true),
    MIDNIGHT_NAVY("Midnight Navy", "Deep oceanic slate", true),
    OBSIDIAN_CHARCOAL("Obsidian Charcoal", "Stealth monochrome dark", true),
    DEEP_AMETHYST("Deep Amethyst", "Velvet violet accents", true),
    RUBY_NOIR("Ruby Noir", "Crimson obsidian contrast", true),
    MATRIX_EMERALD("Matrix Emerald", "Off-grid phosphor dark", true),
    PURE_CLOUD("Pure Cloud", "Crisp daylight canvas", false),
    WARM_SAND("Warm Sand", "Soft parchment daylight", false),
    MINT_BLOSSOM("Mint Blossom", "Fresh botanical light", false),
    ROSE_SUNSET("Rose Sunset", "Warm blush light", false),
    NORDIC_FROST("Nordic Frost", "Cool glacial light", false);

    companion object {
        fun fromName(name: String?): LinkuppPaletteId =
            entries.firstOrNull { it.name == name } ?: SIGNATURE
    }
}

enum class ChatFontSize(val label: String, val scale: Float) {
    SMALL("S", 0.88f),
    MEDIUM("M", 1.0f),
    LARGE("L", 1.15f);

    companion object {
        fun fromName(name: String?): ChatFontSize =
            entries.firstOrNull { it.name == name } ?: MEDIUM
    }
}

@Immutable
data class LinkuppExtendedColors(
    val isDark: Boolean,
    val background: Color,
    val glassCard: Color,
    val surfaceHigh: Color,
    val primary: Color,
    val primaryContainer: Color,
    val onPrimary: Color,
    val onPrimaryContainer: Color,
    val electricBlue: Color,
    val accent: Color,
    val onAccent: Color,
    val meshEmerald: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color,
    val officialGold: Color,
    val pttPurple: Color,
    val sosRed: Color,
    val sosRedDeep: Color,
    val error: Color,
    val onError: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val borderSubtle: Color,
    val outline: Color
)

fun paletteColors(id: LinkuppPaletteId): LinkuppExtendedColors = when (id) {
    LinkuppPaletteId.SIGNATURE -> LinkuppExtendedColors(
        isDark = true,
        background = ObsidianBg,
        glassCard = GlassCardBg,
        surfaceHigh = SurfaceContainerHigh,
        primary = PrimaryBlue,
        primaryContainer = PrimaryContainerBlue,
        onPrimary = Color.White,
        onPrimaryContainer = OnPrimaryContainerBlue,
        electricBlue = ElectricBlue,
        accent = CyanHighlight,
        onAccent = OnSecondaryDark,
        meshEmerald = MeshEmerald,
        tertiaryContainer = TertiaryContainerEmerald,
        onTertiaryContainer = OnTertiaryContainerEmerald,
        officialGold = OfficialGold,
        pttPurple = PttPurple,
        sosRed = SosRed,
        sosRedDeep = SosRedDeep,
        error = ErrorRed,
        onError = OnErrorDark,
        onSurface = CrispWhite,
        onSurfaceVariant = MutedSlate,
        borderSubtle = CrispWhite.copy(alpha = 0.10f),
        outline = OutlineGray
    )
    LinkuppPaletteId.MIDNIGHT_NAVY -> LinkuppExtendedColors(
        isDark = true,
        background = Color(0xFF040D1F),
        glassCard = Color(0xFF0A1936),
        surfaceHigh = Color(0xFF122447),
        primary = Color(0xFF1D4ED8),
        primaryContainer = Color(0xFF1E3A8A),
        onPrimary = Color.White,
        onPrimaryContainer = Color(0xFFDBEAFE),
        electricBlue = Color(0xFF3B82F6),
        accent = Color(0xFF38BDF8),
        onAccent = Color(0xFF082F49),
        meshEmerald = MeshEmerald,
        tertiaryContainer = TertiaryContainerEmerald,
        onTertiaryContainer = OnTertiaryContainerEmerald,
        officialGold = OfficialGold,
        pttPurple = PttPurple,
        sosRed = SosRed,
        sosRedDeep = SosRedDeep,
        error = ErrorRed,
        onError = OnErrorDark,
        onSurface = CrispWhite,
        onSurfaceVariant = Color(0xFF93C5FD).copy(alpha = 0.78f),
        borderSubtle = Color(0xFF38BDF8).copy(alpha = 0.14f),
        outline = Color(0xFF334155)
    )
    LinkuppPaletteId.OBSIDIAN_CHARCOAL -> LinkuppExtendedColors(
        isDark = true,
        background = Color(0xFF090A0F),
        glassCard = Color(0xFF12151E),
        surfaceHigh = Color(0xFF1B1F2C),
        primary = PrimaryBlue,
        primaryContainer = Color(0xFF1E293B),
        onPrimary = Color.White,
        onPrimaryContainer = CrispWhite,
        electricBlue = ElectricBlue,
        accent = CyanHighlight,
        onAccent = OnSecondaryDark,
        meshEmerald = MeshEmerald,
        tertiaryContainer = TertiaryContainerEmerald,
        onTertiaryContainer = OnTertiaryContainerEmerald,
        officialGold = OfficialGold,
        pttPurple = PttPurple,
        sosRed = SosRed,
        sosRedDeep = SosRedDeep,
        error = ErrorRed,
        onError = OnErrorDark,
        onSurface = CrispWhite,
        onSurfaceVariant = Color(0xFFA1A1AA),
        borderSubtle = CrispWhite.copy(alpha = 0.10f),
        outline = Color(0xFF3F3F46)
    )
    LinkuppPaletteId.DEEP_AMETHYST -> LinkuppExtendedColors(
        isDark = true,
        background = Color(0xFF0B0617),
        glassCard = Color(0xFF160E2B),
        surfaceHigh = Color(0xFF21163D),
        primary = Color(0xFF6D28D9),
        primaryContainer = Color(0xFF3B0764),
        onPrimary = Color.White,
        onPrimaryContainer = Color(0xFFF3E8FF),
        electricBlue = Color(0xFF8B5CF6),
        accent = Color(0xFFC084FC),
        onAccent = Color(0xFF2E1065),
        meshEmerald = MeshEmerald,
        tertiaryContainer = TertiaryContainerEmerald,
        onTertiaryContainer = OnTertiaryContainerEmerald,
        officialGold = OfficialGold,
        pttPurple = PttPurple,
        sosRed = SosRed,
        sosRedDeep = SosRedDeep,
        error = ErrorRed,
        onError = OnErrorDark,
        onSurface = CrispWhite,
        onSurfaceVariant = Color(0xFFC4B5FD).copy(alpha = 0.78f),
        borderSubtle = Color(0xFFC084FC).copy(alpha = 0.14f),
        outline = Color(0xFF4C1D95)
    )
    LinkuppPaletteId.RUBY_NOIR -> LinkuppExtendedColors(
        isDark = true,
        background = Color(0xFF13060B),
        glassCard = Color(0xFF220B14),
        surfaceHigh = Color(0xFF2E121D),
        primary = Color(0xFFBE123C),
        primaryContainer = Color(0xFF4C0519),
        onPrimary = Color.White,
        onPrimaryContainer = Color(0xFFFFE4E6),
        electricBlue = Color(0xFFE11D48),
        accent = Color(0xFFFB7185),
        onAccent = Color(0xFF4C0519),
        meshEmerald = MeshEmerald,
        tertiaryContainer = TertiaryContainerEmerald,
        onTertiaryContainer = OnTertiaryContainerEmerald,
        officialGold = OfficialGold,
        pttPurple = PttPurple,
        sosRed = SosRed,
        sosRedDeep = SosRedDeep,
        error = ErrorRed,
        onError = OnErrorDark,
        onSurface = CrispWhite,
        onSurfaceVariant = Color(0xFFFDA4AF).copy(alpha = 0.78f),
        borderSubtle = Color(0xFFFB7185).copy(alpha = 0.14f),
        outline = Color(0xFF881337)
    )
    LinkuppPaletteId.MATRIX_EMERALD -> LinkuppExtendedColors(
        isDark = true,
        background = Color(0xFF03100B),
        glassCard = Color(0xFF081C14),
        surfaceHigh = Color(0xFF0F291E),
        primary = Color(0xFF059669),
        primaryContainer = Color(0xFF064E3B),
        onPrimary = Color.White,
        onPrimaryContainer = Color(0xFFD1FAE5),
        electricBlue = Color(0xFF10B981),
        accent = Color(0xFF34D399),
        onAccent = Color(0xFF022C22),
        meshEmerald = MeshEmerald,
        tertiaryContainer = TertiaryContainerEmerald,
        onTertiaryContainer = OnTertiaryContainerEmerald,
        officialGold = OfficialGold,
        pttPurple = PttPurple,
        sosRed = SosRed,
        sosRedDeep = SosRedDeep,
        error = ErrorRed,
        onError = OnErrorDark,
        onSurface = CrispWhite,
        onSurfaceVariant = Color(0xFF6EE7B7).copy(alpha = 0.78f),
        borderSubtle = Color(0xFF34D399).copy(alpha = 0.14f),
        outline = Color(0xFF065F46)
    )
    LinkuppPaletteId.PURE_CLOUD -> LinkuppExtendedColors(
        isDark = false,
        background = LightCanvas,
        glassCard = LightCard,
        surfaceHigh = Color(0xFFE9EEF7),
        primary = PrimaryBlue,
        primaryContainer = Color(0xFFDBEAFE),
        onPrimary = Color.White,
        onPrimaryContainer = Color(0xFF002E69),
        electricBlue = ElectricBlue,
        accent = Color(0xFF0284C7),
        onAccent = Color.White,
        meshEmerald = Color(0xFF059669),
        tertiaryContainer = Color(0xFFD1FAE5),
        onTertiaryContainer = Color(0xFF065F46),
        officialGold = Color(0xFFD97706),
        pttPurple = PttPurple,
        sosRed = Color(0xFFDC2626),
        sosRedDeep = Color(0xFF991B1B),
        error = Color(0xFFDC2626),
        onError = Color.White,
        onSurface = LightInk,
        onSurfaceVariant = LightMuted,
        borderSubtle = LightBorder,
        outline = Color(0xFF94A3B8)
    )
    LinkuppPaletteId.WARM_SAND -> LinkuppExtendedColors(
        isDark = false,
        background = Color(0xFFFAF6EE),
        glassCard = Color(0xFFFFFFFF),
        surfaceHigh = Color(0xFFF3ECE0),
        primary = Color(0xFFB45309),
        primaryContainer = Color(0xFFFEF3C7),
        onPrimary = Color.White,
        onPrimaryContainer = Color(0xFF78350F),
        electricBlue = Color(0xFFD97706),
        accent = Color(0xFFD97706),
        onAccent = Color.White,
        meshEmerald = Color(0xFF059669),
        tertiaryContainer = Color(0xFFD1FAE5),
        onTertiaryContainer = Color(0xFF065F46),
        officialGold = Color(0xFFD97706),
        pttPurple = PttPurple,
        sosRed = Color(0xFFDC2626),
        sosRedDeep = Color(0xFF991B1B),
        error = Color(0xFFDC2626),
        onError = Color.White,
        onSurface = Color(0xFF1C1917),
        onSurfaceVariant = Color(0xFF57534E),
        borderSubtle = Color(0xFFE7E0D3),
        outline = Color(0xFFA8A29E)
    )
    LinkuppPaletteId.MINT_BLOSSOM -> LinkuppExtendedColors(
        isDark = false,
        background = Color(0xFFECFDF5),
        glassCard = Color(0xFFFFFFFF),
        surfaceHigh = Color(0xFFD1FAE5),
        primary = Color(0xFF047857),
        primaryContainer = Color(0xFFA7F3D0),
        onPrimary = Color.White,
        onPrimaryContainer = Color(0xFF064E3B),
        electricBlue = Color(0xFF059669),
        accent = Color(0xFF059669),
        onAccent = Color.White,
        meshEmerald = Color(0xFF059669),
        tertiaryContainer = Color(0xFFD1FAE5),
        onTertiaryContainer = Color(0xFF065F46),
        officialGold = Color(0xFFD97706),
        pttPurple = PttPurple,
        sosRed = Color(0xFFDC2626),
        sosRedDeep = Color(0xFF991B1B),
        error = Color(0xFFDC2626),
        onError = Color.White,
        onSurface = Color(0xFF064E3B),
        onSurfaceVariant = Color(0xFF374151),
        borderSubtle = Color(0xFFA7F3D0),
        outline = Color(0xFF6EE7B7)
    )
    LinkuppPaletteId.ROSE_SUNSET -> LinkuppExtendedColors(
        isDark = false,
        background = Color(0xFFFFF1F2),
        glassCard = Color(0xFFFFFFFF),
        surfaceHigh = Color(0xFFFFE4E6),
        primary = Color(0xFFBE123C),
        primaryContainer = Color(0xFFFECDD3),
        onPrimary = Color.White,
        onPrimaryContainer = Color(0xFF881337),
        electricBlue = Color(0xFFE11D48),
        accent = Color(0xFFE11D48),
        onAccent = Color.White,
        meshEmerald = Color(0xFF059669),
        tertiaryContainer = Color(0xFFD1FAE5),
        onTertiaryContainer = Color(0xFF065F46),
        officialGold = Color(0xFFD97706),
        pttPurple = PttPurple,
        sosRed = Color(0xFFDC2626),
        sosRedDeep = Color(0xFF991B1B),
        error = Color(0xFFDC2626),
        onError = Color.White,
        onSurface = Color(0xFF1F2937),
        onSurfaceVariant = Color(0xFF6B7280),
        borderSubtle = Color(0xFFFECDD3),
        outline = Color(0xFFFDA4AF)
    )
    LinkuppPaletteId.NORDIC_FROST -> LinkuppExtendedColors(
        isDark = false,
        background = Color(0xFFF1F5F9),
        glassCard = Color(0xFFFFFFFF),
        surfaceHigh = Color(0xFFE2E8F0),
        primary = Color(0xFF0369A1),
        primaryContainer = Color(0xFFE0F2FE),
        onPrimary = Color.White,
        onPrimaryContainer = Color(0xFF0C4A6E),
        electricBlue = Color(0xFF0284C7),
        accent = Color(0xFF0284C7),
        onAccent = Color.White,
        meshEmerald = Color(0xFF059669),
        tertiaryContainer = Color(0xFFD1FAE5),
        onTertiaryContainer = Color(0xFF065F46),
        officialGold = Color(0xFFD97706),
        pttPurple = PttPurple,
        sosRed = Color(0xFFDC2626),
        sosRedDeep = Color(0xFF991B1B),
        error = Color(0xFFDC2626),
        onError = Color.White,
        onSurface = LightInk,
        onSurfaceVariant = LightMuted,
        borderSubtle = LightBorder,
        outline = Color(0xFF94A3B8)
    )
}

val LocalLinkuppColors = staticCompositionLocalOf { paletteColors(LinkuppPaletteId.SIGNATURE) }
