package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp
import com.example.data.AppColorScheme
import com.example.data.AppFontStyle

val LocalWlkmnPalette = staticCompositionLocalOf {
    paletteForScheme(AppColorScheme.WALKMAN_NAVY)
}

val LocalWlkmnFonts = staticCompositionLocalOf {
    fontsForStyle(AppFontStyle.CLASSIC_PEN)
}

private val WlkmnShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

@Composable
fun WlkmnTheme(
    colorSchemePreset: AppColorScheme = AppColorScheme.WALKMAN_NAVY,
    fontStylePreset: AppFontStyle = AppFontStyle.CLASSIC_PEN,
    content: @Composable () -> Unit
) {
    val palette = paletteForScheme(colorSchemePreset)
    val fonts = fontsForStyle(fontStylePreset)

    val materialColors = darkColorScheme(
        primary = palette.accent,
        onPrimary = PureWhite,
        primaryContainer = palette.surface,
        onPrimaryContainer = palette.onDark,
        secondary = palette.silverMetallic,
        onSecondary = palette.deepBlack,
        secondaryContainer = palette.chassis,
        onSecondaryContainer = palette.silverBright,
        tertiary = palette.paperBg,
        onTertiary = palette.ink,
        background = palette.bgDeep,
        onBackground = palette.onDark,
        surface = palette.chassis,
        onSurface = palette.onDark,
        surfaceVariant = palette.panel,
        onSurfaceVariant = palette.silverMetallic,
        outline = palette.silverMuted,
        outlineVariant = palette.surface,
        error = palette.accentBright,
        onError = PureWhite
    )

    CompositionLocalProvider(
        LocalWlkmnPalette provides palette,
        LocalWlkmnFonts provides fonts
    ) {
        MaterialTheme(
            colorScheme = materialColors,
            typography = buildWlkmnTypography(fonts),
            shapes = WlkmnShapes,
            content = content
        )
    }
}
