package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.data.AppColorScheme

// Core WLKMN Default Palette: Navy Blue, Silver, White, Black, Red
val NavyDeep = Color(0xFF0B1A30)
val NavyChassis = Color(0xFF13294B)
val NavySurface = Color(0xFF1A355E)
val NavyInk = Color(0xFF142A4F)

val SilverBright = Color(0xFFE2E8F0)
val SilverMetallic = Color(0xFFC0C9D6)
val SilverMuted = Color(0xFF8C99AB)

val PureWhite = Color(0xFFFFFFFF)
val PaperCream = Color(0xFFFAF8F2)
val PaperLineNavy = Color(0xFF1A355E)

val PitchBlack = Color(0xFF0A0D12)
val CassetteBlack = Color(0xFF141820)
val CharcoalPanel = Color(0xFF1C222D)

val WalkmanRed = Color(0xFFD92626)
val WalkmanRedBright = Color(0xFFEF4444)
val WalkmanRedDark = Color(0xFF991B1B)

data class WlkmnPalette(
    val bgDeep: Color,
    val chassis: Color,
    val surface: Color,
    val panel: Color,
    val deepBlack: Color,
    val ink: Color,
    val accent: Color,
    val accentBright: Color,
    val accentDark: Color,
    val silverBright: Color,
    val silverMetallic: Color,
    val silverMuted: Color,
    val paperBg: Color,
    val paperRule: Color,
    val onDark: Color
)

fun paletteForScheme(scheme: AppColorScheme): WlkmnPalette = when (scheme) {
    AppColorScheme.WALKMAN_NAVY -> WlkmnPalette(
        bgDeep = NavyDeep,
        chassis = NavyChassis,
        surface = NavySurface,
        panel = CharcoalPanel,
        deepBlack = PitchBlack,
        ink = NavyInk,
        accent = WalkmanRed,
        accentBright = WalkmanRedBright,
        accentDark = WalkmanRedDark,
        silverBright = SilverBright,
        silverMetallic = SilverMetallic,
        silverMuted = SilverMuted,
        paperBg = PaperCream,
        paperRule = PaperLineNavy,
        onDark = PureWhite
    )

    AppColorScheme.CYBER_CHROME -> WlkmnPalette(
        bgDeep = Color(0xFF090B0E),
        chassis = Color(0xFF161A20),
        surface = Color(0xFF232933),
        panel = Color(0xFF1A1F27),
        deepBlack = Color(0xFF050608),
        ink = Color(0xFF181C24),
        accent = Color(0xFFE11D48),
        accentBright = Color(0xFFFB7185),
        accentDark = Color(0xFF9F1239),
        silverBright = Color(0xFFF1F5F9),
        silverMetallic = Color(0xFFCBD5E1),
        silverMuted = Color(0xFF94A3B8),
        paperBg = Color(0xFFF8FAFC),
        paperRule = Color(0xFF334155),
        onDark = PureWhite
    )

    AppColorScheme.STUDIO_CRIMSON -> WlkmnPalette(
        bgDeep = Color(0xFF1A090D),
        chassis = Color(0xFF2B1016),
        surface = Color(0xFF3E1720),
        panel = Color(0xFF221116),
        deepBlack = Color(0xFF0E0507),
        ink = Color(0xFF4C111E),
        accent = Color(0xFFDC2626),
        accentBright = Color(0xFFF87171),
        accentDark = Color(0xFF7F1D1D),
        silverBright = Color(0xFFF3ECEC),
        silverMetallic = Color(0xFFD1C4C7),
        silverMuted = Color(0xFFA08D91),
        paperBg = Color(0xFFFFFBF5),
        paperRule = Color(0xFF7F1D1D),
        onDark = PureWhite
    )

    AppColorScheme.ROYAL_COBALT -> WlkmnPalette(
        bgDeep = Color(0xFF081433),
        chassis = Color(0xFF0F2557),
        surface = Color(0xFF1D3B82),
        panel = Color(0xFF112042),
        deepBlack = Color(0xFF060B1C),
        ink = Color(0xFF0F296B),
        accent = Color(0xFFEF4444),
        accentBright = Color(0xFFFF6B6B),
        accentDark = Color(0xFFB91C1C),
        silverBright = Color(0xFFEBF2FF),
        silverMetallic = Color(0xFFB8C9E8),
        silverMuted = Color(0xFF7D93BD),
        paperBg = Color(0xFFF5F8FF),
        paperRule = Color(0xFF1D4ED8),
        onDark = PureWhite
    )

    AppColorScheme.MIDNIGHT_SLATE -> WlkmnPalette(
        bgDeep = Color(0xFF0F172A),
        chassis = Color(0xFF1E293B),
        surface = Color(0xFF334155),
        panel = Color(0xFF18202F),
        deepBlack = Color(0xFF070B14),
        ink = Color(0xFF0F172A),
        accent = Color(0xFFD97706),
        accentBright = Color(0xFFF59E0B),
        accentDark = Color(0xFF92400E),
        silverBright = Color(0xFFE2E8F0),
        silverMetallic = Color(0xFFCBD5E1),
        silverMuted = Color(0xFF94A3B8),
        paperBg = Color(0xFFFEFCE8),
        paperRule = Color(0xFF475569),
        onDark = PureWhite
    )

    AppColorScheme.VINTAGE_PAPER -> WlkmnPalette(
        bgDeep = Color(0xFF1E2430),
        chassis = Color(0xFF2B3445),
        surface = Color(0xFF3B475E),
        panel = Color(0xFF242B38),
        deepBlack = Color(0xFF11151C),
        ink = Color(0xFF1E293B),
        accent = Color(0xFFC81E1E),
        accentBright = Color(0xFFE03E3E),
        accentDark = Color(0xFF881313),
        silverBright = Color(0xFFEDEBE4),
        silverMetallic = Color(0xFFD1CFC7),
        silverMuted = Color(0xFF9A9890),
        paperBg = Color(0xFFF5EFE0),
        paperRule = Color(0xFF3B4F73),
        onDark = PureWhite
    )
}
