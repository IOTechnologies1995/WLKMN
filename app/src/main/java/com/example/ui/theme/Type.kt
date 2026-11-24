package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppFontStyle

val HandwrittenBodyFont = FontFamily(
    Font(R.font.patrick_hand, FontWeight.Normal)
)

val HandwrittenScriptFont = FontFamily(
    Font(R.font.caveat, FontWeight.Normal)
)

val PermanentMarkerFont = FontFamily(
    Font(R.font.permanent_marker, FontWeight.Normal)
)

val ShadowsIntoLightFont = FontFamily(
    Font(R.font.shadows_into_light, FontWeight.Normal)
)

val IndieFlowerFont = FontFamily(
    Font(R.font.indie_flower, FontWeight.Normal)
)

val HardwareDisplayFont = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Normal)
)

val OrbitronDisplayFont = FontFamily(
    Font(R.font.orbitron, FontWeight.Normal)
)

val TechnicalMonoFont = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal)
)

val ShareTechMonoFont = FontFamily(
    Font(R.font.share_tech_mono, FontWeight.Normal)
)

data class WlkmnFonts(
    val script: FontFamily,
    val body: FontFamily,
    val display: FontFamily,
    val mono: FontFamily
)

fun fontsForStyle(style: AppFontStyle): WlkmnFonts = when (style) {
    AppFontStyle.CLASSIC_PEN -> WlkmnFonts(
        script = HandwrittenScriptFont,
        body = HandwrittenBodyFont,
        display = HardwareDisplayFont,
        mono = TechnicalMonoFont
    )

    AppFontStyle.SHARPIE_MARKER -> WlkmnFonts(
        script = PermanentMarkerFont,
        body = HandwrittenBodyFont,
        display = HardwareDisplayFont,
        mono = ShareTechMonoFont
    )

    AppFontStyle.NEAT_NOTEBOOK -> WlkmnFonts(
        script = ShadowsIntoLightFont,
        body = ShadowsIntoLightFont,
        display = HardwareDisplayFont,
        mono = TechnicalMonoFont
    )

    AppFontStyle.INDIE_JOURNAL -> WlkmnFonts(
        script = IndieFlowerFont,
        body = IndieFlowerFont,
        display = HardwareDisplayFont,
        mono = ShareTechMonoFont
    )

    AppFontStyle.STUDIO_MONO -> WlkmnFonts(
        script = ShareTechMonoFont,
        body = TechnicalMonoFont,
        display = TechnicalMonoFont,
        mono = ShareTechMonoFont
    )

    AppFontStyle.RETRO_HIFI -> WlkmnFonts(
        script = PermanentMarkerFont,
        body = ShareTechMonoFont,
        display = OrbitronDisplayFont,
        mono = ShareTechMonoFont
    )
}

fun buildWlkmnTypography(fonts: WlkmnFonts): Typography = Typography(
    displaySmall = TextStyle(
        fontFamily = fonts.display,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = 2.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = fonts.script,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 32.sp,
        letterSpacing = 0.2.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = fonts.display,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = 1.sp
    ),
    titleLarge = TextStyle(
        fontFamily = fonts.body,
        fontWeight = FontWeight.Normal,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleMedium = TextStyle(
        fontFamily = fonts.display,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.4.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = fonts.body,
        fontWeight = FontWeight.Normal,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = fonts.display,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelLarge = TextStyle(
        fontFamily = fonts.display,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.8.sp
    ),
    labelMedium = TextStyle(
        fontFamily = fonts.mono,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp
    ),
    labelSmall = TextStyle(
        fontFamily = fonts.mono,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.4.sp
    )
)
