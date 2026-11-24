package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CassetteShellStyle
import com.example.data.ReelStyle
import com.example.data.ScrubMode
import com.example.data.TapeFilterPreset
import com.example.data.TapeLabelStyle
import com.example.ui.theme.CassetteBlack
import com.example.ui.theme.LocalWlkmnFonts
import com.example.ui.theme.LocalWlkmnPalette
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SilverBright
import com.example.ui.theme.SilverMetallic
import com.example.ui.theme.SilverMuted
import com.example.ui.theme.WlkmnPalette
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CassetteTapeVisual(
    songTitle: String?,
    artistName: String?,
    albumName: String?,
    isPlaying: Boolean,
    progress: Float,
    speedMultiplier: Float,
    shellStyle: CassetteShellStyle,
    tapePreset: TapeFilterPreset,
    modifier: Modifier = Modifier,
    labelStyle: TapeLabelStyle = TapeLabelStyle.CLASSIC_LINED,
    reelStyle: ReelStyle = ReelStyle.CLASSIC_SIX,
    customLabelText: String = "",
    customLabelNote: String = "",
    scrubMode: ScrubMode = ScrubMode.NONE,
    applyDefaultSizing: Boolean = true
) {
    val palette = LocalWlkmnPalette.current
    val fonts = LocalWlkmnFonts.current
    var rotationDeg by remember { mutableFloatStateOf(0f) }

    val shouldSpin = isPlaying || scrubMode != ScrubMode.NONE
    LaunchedEffect(shouldSpin, speedMultiplier, scrubMode) {
        if (!shouldSpin) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dtSec = (frameNanos - lastNanos) / 1_000_000_000f
                    val angularVel = when (scrubMode) {
                        ScrubMode.FAST_FORWARD -> 560f
                        ScrubMode.REWIND -> -560f
                        ScrubMode.NONE -> 85f * speedMultiplier
                    }
                    rotationDeg = (rotationDeg + dtSec * angularVel) % 360f
                }
                lastNanos = frameNanos
            }
        }
    }

    val shellColor = when (shellStyle) {
        CassetteShellStyle.CLASSIC_BLACK -> CassetteBlack
        CassetteShellStyle.NAVY_WALKMAN -> palette.chassis
        CassetteShellStyle.SILVER_CHROME -> palette.silverMetallic
        CassetteShellStyle.RED_STUDIO -> palette.accentDark
    }
    val shellBorder = when (shellStyle) {
        CassetteShellStyle.SILVER_CHROME -> palette.deepBlack
        else -> palette.silverMuted.copy(alpha = 0.65f)
    }

    val clampedProgress = progress.coerceIn(0f, 1f)
    val displayTitle = songTitle?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.cassette_no_track_title)
    val displayArtist = artistName?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.cassette_no_track_artist)

    val containerModifier = if (applyDefaultSizing) {
        modifier
            .fillMaxWidth()
            .aspectRatio(1.58f)
    } else {
        modifier
    }

    BoxWithConstraints(
        modifier = containerModifier
            .shadow(14.dp, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .background(shellColor)
            .border(2.dp, shellBorder, RoundedCornerShape(14.dp))
    ) {
        val cassetteW = maxWidth
        val titleSize = (cassetteW.value * 0.056f).coerceIn(16f, 34f).sp
        val titleLineHeight = (cassetteW.value * 0.062f).coerceIn(18f, 38f).sp
        val artistSize = (cassetteW.value * 0.039f).coerceIn(12f, 22f).sp
        val albumSize = (cassetteW.value * 0.032f).coerceIn(10f, 18f).sp
        val badgeSize = (cassetteW.value * 0.025f).coerceIn(8.5f, 14f).sp
        val labelTopPad = (cassetteW * 0.030f).coerceIn(8.dp, 20.dp)
        val labelHorizPad = (cassetteW * 0.032f).coerceIn(9.dp, 20.dp)
        val labelVertPad = (cassetteW * 0.016f).coerceIn(4.dp, 11.dp)
        val stripeHeight = (cassetteW * 0.008f).coerceIn(2.5.dp, 5.dp)

        // Cassette mechanical casing, tape reels, and bottom head bridge
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Subtle inner bevel frame
            drawRoundRect(
                color = palette.silverBright.copy(alpha = 0.14f),
                topLeft = Offset(w * 0.025f, h * 0.035f),
                size = Size(w * 0.95f, h * 0.93f),
                cornerRadius = CornerRadius(10.dp.toPx()),
                style = Stroke(width = 1.5.dp.toPx())
            )

            // 5 Cassette Shell Screws
            val screwPositions = listOf(
                Offset(w * 0.055f, h * 0.08f),
                Offset(w * 0.945f, h * 0.08f),
                Offset(w * 0.055f, h * 0.91f),
                Offset(w * 0.945f, h * 0.91f),
                Offset(w * 0.50f, h * 0.87f)
            )
            screwPositions.forEach { center ->
                drawScrew(center, radius = w * 0.017f, silver = palette.silverMetallic)
            }

            // Center dark window cutout (around spools)
            val winLeft = w * 0.19f
            val winTop = h * 0.43f
            val winW = w * 0.62f
            val winH = h * 0.25f

            drawRoundRect(
                color = palette.deepBlack,
                topLeft = Offset(winLeft, winTop),
                size = Size(winW, winH),
                cornerRadius = CornerRadius(18.dp.toPx())
            )
            drawRoundRect(
                color = palette.silverMetallic.copy(alpha = 0.45f),
                topLeft = Offset(winLeft, winTop),
                size = Size(winW, winH),
                cornerRadius = CornerRadius(18.dp.toPx()),
                style = Stroke(width = 1.5.dp.toPx())
            )

            // Tape window transparent glass sheen & measurement ticks
            val glassLeft = w * 0.36f
            val glassTop = h * 0.455f
            val glassW = w * 0.28f
            val glassH = h * 0.20f
            drawRoundRect(
                color = palette.bgDeep.copy(alpha = 0.68f),
                topLeft = Offset(glassLeft, glassTop),
                size = Size(glassW, glassH),
                cornerRadius = CornerRadius(6.dp.toPx())
            )
            drawRoundRect(
                color = palette.silverBright.copy(alpha = 0.35f),
                topLeft = Offset(glassLeft, glassTop),
                size = Size(glassW, glassH),
                cornerRadius = CornerRadius(6.dp.toPx()),
                style = Stroke(width = 1.dp.toPx())
            )
            // White gauge ticks inside tape window
            for (i in 0..6) {
                val tx = glassLeft + glassW * (0.14f + i * 0.12f)
                val tickH = if (i == 3) glassH * 0.32f else glassH * 0.18f
                drawLine(
                    color = PureWhite.copy(alpha = 0.65f),
                    start = Offset(tx, glassTop + glassH * 0.72f - tickH),
                    end = Offset(tx, glassTop + glassH * 0.72f),
                    strokeWidth = 1.2.dp.toPx()
                )
            }

            // Left (supply) and Right (take-up) magnetic tape spools
            val leftCenter = Offset(w * 0.295f, h * 0.555f)
            val rightCenter = Offset(w * 0.705f, h * 0.555f)
            val hubRadius = w * 0.058f
            val maxTapeRadius = w * 0.112f
            val minTapeRadius = w * 0.068f

            val leftTapeRadius = maxTapeRadius - (maxTapeRadius - minTapeRadius) * clampedProgress
            val rightTapeRadius = minTapeRadius + (maxTapeRadius - minTapeRadius) * clampedProgress

            // Dark brown/black magnetic tape ribbon on spools
            drawCircle(color = Color(0xFF231C1A), radius = leftTapeRadius, center = leftCenter)
            drawCircle(
                color = palette.silverMuted.copy(alpha = 0.22f),
                radius = leftTapeRadius * 0.85f,
                center = leftCenter,
                style = Stroke(width = 1.dp.toPx())
            )

            drawCircle(color = Color(0xFF231C1A), radius = rightTapeRadius, center = rightCenter)
            drawCircle(
                color = palette.silverMuted.copy(alpha = 0.22f),
                radius = rightTapeRadius * 0.85f,
                center = rightCenter,
                style = Stroke(width = 1.dp.toPx())
            )

            // Rotating custom cassette hubs
            drawCustomReelHub(
                center = leftCenter,
                radius = hubRadius,
                rotationDeg = -rotationDeg,
                reelStyle = reelStyle,
                palette = palette
            )
            drawCustomReelHub(
                center = rightCenter,
                radius = hubRadius,
                rotationDeg = -rotationDeg * 1.18f,
                reelStyle = reelStyle,
                palette = palette
            )

            // Bottom trapezoid head bridge
            val bridgePath = Path().apply {
                moveTo(w * 0.20f, h * 0.99f)
                lineTo(w * 0.24f, h * 0.75f)
                lineTo(w * 0.76f, h * 0.75f)
                lineTo(w * 0.80f, h * 0.99f)
                close()
            }
            drawPath(bridgePath, color = palette.deepBlack.copy(alpha = 0.55f))
            drawPath(
                bridgePath,
                color = palette.silverMetallic.copy(alpha = 0.4f),
                style = Stroke(width = 1.2.dp.toPx())
            )

            // Magnetic tape ribbon passing behind bridge cutouts
            drawLine(
                color = Color(0xFF3A2D28),
                start = Offset(w * 0.27f, h * 0.87f),
                end = Offset(w * 0.73f, h * 0.87f),
                strokeWidth = 3.5.dp.toPx()
            )

            // Capstan holes and guide pins along bottom bridge
            val holeRadius = w * 0.022f
            drawCircle(color = palette.bgDeep, radius = holeRadius, center = Offset(w * 0.30f, h * 0.88f))
            drawCircle(color = palette.silverMetallic, radius = holeRadius, center = Offset(w * 0.30f, h * 0.88f), style = Stroke(1.2.dp.toPx()))

            drawCircle(color = palette.bgDeep, radius = holeRadius, center = Offset(w * 0.70f, h * 0.88f))
            drawCircle(color = palette.silverMetallic, radius = holeRadius, center = Offset(w * 0.70f, h * 0.88f), style = Stroke(1.2.dp.toPx()))

            // Pressure pad center felt
            drawRoundRect(
                color = palette.accent.copy(alpha = 0.9f),
                topLeft = Offset(w * 0.47f, h * 0.89f),
                size = Size(w * 0.06f, h * 0.045f),
                cornerRadius = CornerRadius(2.dp.toPx())
            )
        }

        // Top Custom Paper/Metallic/Dark Cassette Label displaying Custom Header + Song & Artist Name
        val labelBackgroundBrush = when (labelStyle) {
            TapeLabelStyle.CLASSIC_LINED -> Brush.verticalGradient(listOf(palette.paperBg, palette.paperBg))
            TapeLabelStyle.RACING_STRIPE -> Brush.verticalGradient(listOf(PureWhite, Color(0xFFF2F5FA)))
            TapeLabelStyle.STUDIO_DARK -> Brush.verticalGradient(listOf(Color(0xFF161A22), Color(0xFF0C0F14)))
            TapeLabelStyle.MASKING_TAPE -> Brush.verticalGradient(listOf(Color(0xFFF3E5C8), Color(0xFFE7D5B0)))
            TapeLabelStyle.CHROME_FOIL -> Brush.horizontalGradient(
                listOf(palette.silverMetallic, palette.silverBright, palette.silverMetallic)
            )
        }
        val isDarkLabel = labelStyle == TapeLabelStyle.STUDIO_DARK
        val labelPrimaryInk = if (isDarkLabel) PureWhite else PitchBlack
        val labelSecondaryInk = if (isDarkLabel) palette.silverBright else palette.ink
        val labelMutedInk = if (isDarkLabel) palette.silverMuted else palette.ink.copy(alpha = 0.65f)
        val labelBorderColor = if (isDarkLabel) palette.silverMetallic.copy(alpha = 0.5f) else palette.ink.copy(alpha = 0.4f)

        val headerText = customLabelText.trim().ifEmpty { "WLKMN ${shellStyle.tapeSpec}" }
        val rightSubtitleText = customLabelNote.trim().ifEmpty { albumName.orEmpty() }

        Box(
            modifier = Modifier
                .fillMaxWidth(0.84f)
                .align(Alignment.TopCenter)
                .padding(top = labelTopPad)
                .clip(RoundedCornerShape(if (labelStyle == TapeLabelStyle.MASKING_TAPE) 2.dp else 6.dp))
                .background(labelBackgroundBrush)
                .border(1.dp, labelBorderColor, RoundedCornerShape(if (labelStyle == TapeLabelStyle.MASKING_TAPE) 2.dp else 6.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = labelHorizPad, vertical = labelVertPad)
            ) {
                // Label top badge row (Side A, Custom Label Banner, Active Filter/Scrub)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (isDarkLabel) palette.accent else palette.ink)
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "A",
                                color = PureWhite,
                                fontFamily = fonts.display,
                                fontWeight = FontWeight.Bold,
                                fontSize = badgeSize
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = headerText,
                            color = if (customLabelText.isNotBlank()) palette.accent else labelSecondaryInk,
                            fontFamily = if (customLabelText.isNotBlank()) fonts.body else fonts.mono,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (customLabelText.isNotBlank()) (badgeSize.value + 1.5f).sp else badgeSize,
                            letterSpacing = 0.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    val badgeText = when (scrubMode) {
                        ScrubMode.FAST_FORWARD -> "FF >>"
                        ScrubMode.REWIND -> "<< REW"
                        ScrubMode.NONE -> tapePreset.badge
                    }
                    val badgeBg = when {
                        scrubMode != ScrubMode.NONE -> palette.accentBright
                        tapePreset == TapeFilterPreset.OFF -> palette.silverBright
                        else -> palette.accent
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(badgeBg)
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = badgeText,
                            color = if (tapePreset == TapeFilterPreset.OFF && scrubMode == ScrubMode.NONE) PitchBlack else PureWhite,
                            fontFamily = fonts.mono,
                            fontWeight = FontWeight.Bold,
                            fontSize = badgeSize
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                // Handwritten Song Title on Ruled Label Line
                Text(
                    text = displayTitle,
                    color = labelPrimaryInk,
                    fontFamily = fonts.script,
                    fontWeight = FontWeight.Bold,
                    fontSize = titleSize,
                    lineHeight = titleLineHeight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(labelSecondaryInk.copy(alpha = 0.28f))
                )

                // Handwritten Artist + Custom Note / Album Subtitle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 1.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = displayArtist,
                        color = labelSecondaryInk,
                        fontFamily = fonts.body,
                        fontSize = artistSize,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (rightSubtitleText.isNotBlank()) {
                        Text(
                            text = rightSubtitleText,
                            color = labelMutedInk,
                            fontFamily = fonts.body,
                            fontSize = albumSize,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 6.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(3.dp))

                // Bottom Label Accent Stripes styled per TapeLabelStyle
                when (labelStyle) {
                    TapeLabelStyle.RACING_STRIPE -> {
                        Box(modifier = Modifier.fillMaxWidth().height(stripeHeight * 1.4f).background(palette.accent))
                        Spacer(modifier = Modifier.height(1.5.dp))
                        Box(modifier = Modifier.fillMaxWidth().height(stripeHeight).background(palette.chassis))
                        Spacer(modifier = Modifier.height(1.5.dp))
                        Box(modifier = Modifier.fillMaxWidth().height(stripeHeight * 0.8f).background(palette.silverMetallic))
                    }

                    TapeLabelStyle.MASKING_TAPE -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(stripeHeight * 0.7f)
                                .background(palette.accent.copy(alpha = 0.75f))
                        )
                    }

                    TapeLabelStyle.STUDIO_DARK -> {
                        Box(modifier = Modifier.fillMaxWidth().height(stripeHeight).background(palette.silverMetallic))
                        Spacer(modifier = Modifier.height(1.5.dp))
                        Box(modifier = Modifier.fillMaxWidth().height(stripeHeight).background(palette.accentBright))
                    }

                    TapeLabelStyle.CHROME_FOIL -> {
                        Box(modifier = Modifier.fillMaxWidth().height(stripeHeight).background(PitchBlack))
                        Spacer(modifier = Modifier.height(1.5.dp))
                        Box(modifier = Modifier.fillMaxWidth().height(stripeHeight).background(palette.accent))
                    }

                    TapeLabelStyle.CLASSIC_LINED -> {
                        Box(modifier = Modifier.fillMaxWidth().height(stripeHeight).background(palette.ink))
                        Spacer(modifier = Modifier.height(1.5.dp))
                        Box(modifier = Modifier.fillMaxWidth().height(stripeHeight).background(palette.accent))
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawScrew(center: Offset, radius: Float, silver: Color) {
    drawCircle(color = silver, radius = radius, center = center)
    drawCircle(color = PitchBlack.copy(alpha = 0.4f), radius = radius, center = center, style = Stroke(1.dp.toPx()))
    drawLine(
        color = PitchBlack.copy(alpha = 0.7f),
        start = Offset(center.x - radius * 0.55f, center.y - radius * 0.35f),
        end = Offset(center.x + radius * 0.55f, center.y + radius * 0.35f),
        strokeWidth = 1.2.dp.toPx(),
        cap = StrokeCap.Round
    )
}

fun DrawScope.drawCustomReelHub(
    center: Offset,
    radius: Float,
    rotationDeg: Float,
    reelStyle: ReelStyle,
    palette: WlkmnPalette
) {
    rotate(degrees = rotationDeg, pivot = center) {
        when (reelStyle) {
            ReelStyle.CLASSIC_SIX -> {
                drawCircle(color = PureWhite, radius = radius, center = center)
                drawCircle(color = PitchBlack, radius = radius * 0.74f, center = center)
                for (i in 0 until 6) {
                    val angleRad = Math.toRadians((i * 60).toDouble())
                    val start = Offset(
                        center.x + (radius * 0.44f * cos(angleRad)).toFloat(),
                        center.y + (radius * 0.44f * sin(angleRad)).toFloat()
                    )
                    val end = Offset(
                        center.x + (radius * 0.76f * cos(angleRad)).toFloat(),
                        center.y + (radius * 0.76f * sin(angleRad)).toFloat()
                    )
                    drawLine(
                        color = SilverBright,
                        start = start,
                        end = end,
                        strokeWidth = radius * 0.24f,
                        cap = StrokeCap.Butt
                    )
                }
                drawCircle(color = palette.bgDeep, radius = radius * 0.34f, center = center)
                drawCircle(color = palette.silverMetallic, radius = radius * 0.34f, center = center, style = Stroke(1.dp.toPx()))
            }

            ReelStyle.STUDIO_NAB -> {
                // Iconic 3-window brushed silver studio reel-to-reel flange
                drawCircle(color = palette.silverBright, radius = radius * 1.15f, center = center)
                drawCircle(color = palette.silverMuted, radius = radius * 1.15f, center = center, style = Stroke(1.4.dp.toPx()))
                for (i in 0 until 3) {
                    val startAngle = i * 120f + 16f
                    drawArc(
                        color = PitchBlack,
                        startAngle = startAngle,
                        sweepAngle = 74f,
                        useCenter = true,
                        topLeft = Offset(center.x - radius * 0.88f, center.y - radius * 0.88f),
                        size = Size(radius * 1.76f, radius * 1.76f)
                    )
                }
                drawCircle(color = palette.silverMetallic, radius = radius * 0.44f, center = center)
                drawCircle(color = palette.accent, radius = radius * 0.26f, center = center)
                drawCircle(color = PitchBlack, radius = radius * 0.14f, center = center)
            }

            ReelStyle.RED_TURBINE -> {
                // Red & White high-contrast turbine spokes
                drawCircle(color = palette.accent, radius = radius * 1.08f, center = center)
                drawCircle(color = PitchBlack, radius = radius * 0.84f, center = center)
                for (i in 0 until 6) {
                    val a1 = Math.toRadians((i * 60).toDouble())
                    val a2 = Math.toRadians((i * 60 + 26).toDouble())
                    val start = Offset(
                        center.x + (radius * 0.32f * cos(a1)).toFloat(),
                        center.y + (radius * 0.32f * sin(a1)).toFloat()
                    )
                    val end = Offset(
                        center.x + (radius * 0.88f * cos(a2)).toFloat(),
                        center.y + (radius * 0.88f * sin(a2)).toFloat()
                    )
                    drawLine(
                        color = if (i % 2 == 0) PureWhite else palette.accentBright,
                        start = start,
                        end = end,
                        strokeWidth = radius * 0.22f,
                        cap = StrokeCap.Round
                    )
                }
                drawCircle(color = PureWhite, radius = radius * 0.32f, center = center)
                drawCircle(color = PitchBlack, radius = radius * 0.18f, center = center)
            }

            ReelStyle.STAR_SPOKE -> {
                // 5-Point Silver Star Hub
                drawCircle(color = palette.silverBright, radius = radius * 1.06f, center = center)
                drawCircle(color = palette.chassis, radius = radius * 0.82f, center = center)
                val starPath = Path()
                for (i in 0 until 10) {
                    val r = if (i % 2 == 0) radius * 0.86f else radius * 0.38f
                    val angle = Math.toRadians((i * 36 - 90).toDouble())
                    val px = center.x + (r * cos(angle)).toFloat()
                    val py = center.y + (r * sin(angle)).toFloat()
                    if (i == 0) starPath.moveTo(px, py) else starPath.lineTo(px, py)
                }
                starPath.close()
                drawPath(starPath, color = PureWhite)
                drawCircle(color = palette.accent, radius = radius * 0.24f, center = center)
            }

            ReelStyle.CHROME_DISC -> {
                // Solid brushed chrome platter with 3 red/black timing dots
                drawCircle(color = SilverBright, radius = radius * 1.1f, center = center)
                drawCircle(color = SilverMetallic, radius = radius * 0.78f, center = center)
                drawCircle(color = PitchBlack, radius = radius * 1.1f, center = center, style = Stroke(1.2.dp.toPx()))
                for (i in 0 until 3) {
                    val rad = Math.toRadians((i * 120).toDouble())
                    val dotCenter = Offset(
                        center.x + (radius * 0.62f * cos(rad)).toFloat(),
                        center.y + (radius * 0.62f * sin(rad)).toFloat()
                    )
                    drawCircle(
                        color = if (i == 0) palette.accent else PitchBlack,
                        radius = radius * 0.19f,
                        center = dotCenter
                    )
                }
                drawCircle(color = PitchBlack, radius = radius * 0.26f, center = center)
                drawCircle(color = PureWhite, radius = radius * 0.10f, center = center)
            }
        }
    }
}
