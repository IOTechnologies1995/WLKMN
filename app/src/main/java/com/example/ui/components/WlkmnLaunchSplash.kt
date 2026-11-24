package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ScrubMode
import com.example.data.TapeSettings
import com.example.ui.theme.LocalWlkmnFonts
import com.example.ui.theme.LocalWlkmnPalette
import com.example.ui.theme.PureWhite

@Composable
fun WlkmnLaunchSplash(
    settings: TapeSettings,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalWlkmnPalette.current
    val fonts = LocalWlkmnFonts.current
    val loadProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        loadProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1550, easing = LinearEasing)
        )
        onFinished()
    }

    // Spin rapidly during the first 60% of loading (tape tensioning), then ease into normal play spin
    val activeScrub = if (loadProgress.value < 0.62f) ScrubMode.FAST_FORWARD else ScrubMode.NONE

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(palette.bgDeep, palette.chassis, palette.deepBlack)
                )
            )
            .safeDrawingPadding()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished
            )
            .testTag("wlkmn_launch_splash"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "WLKMN",
                color = PureWhite,
                fontFamily = fonts.display,
                fontWeight = FontWeight.Bold,
                fontSize = 36.sp,
                letterSpacing = 7.sp
            )
            Text(
                text = "PERSONAL STEREO CASSETTE SYSTEM",
                color = palette.silverMetallic,
                fontFamily = fonts.mono,
                fontSize = 10.sp,
                letterSpacing = 1.6.sp
            )

            Spacer(modifier = Modifier.height(22.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.deepBlack)
                    .border(2.dp, palette.silverMetallic.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                    .padding(12.dp)
            ) {
                CassetteTapeVisual(
                    songTitle = settings.customLabelText.ifBlank { "WLKMN SYSTEM TAPE" },
                    artistName = "READY TO PLAY",
                    albumName = settings.preset.badge,
                    isPlaying = true,
                    progress = 0.25f + loadProgress.value * 0.45f,
                    speedMultiplier = 1.8f,
                    shellStyle = settings.shellStyle,
                    tapePreset = settings.preset,
                    labelStyle = settings.labelStyle,
                    reelStyle = settings.reelStyle,
                    customLabelText = settings.customLabelText,
                    customLabelNote = settings.customLabelNote,
                    scrubMode = activeScrub,
                    modifier = Modifier.testTag("splash_spinning_cassette")
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Mechanical tension progress bar + glowing red LED
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(palette.accentBright)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.splash_loading_status),
                    color = palette.silverBright,
                    fontFamily = fonts.mono,
                    fontSize = 11.sp,
                    letterSpacing = 0.8.sp
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(palette.deepBlack)
                    .border(1.dp, palette.silverMuted.copy(alpha = 0.4f), RoundedCornerShape(3.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(loadProgress.value.coerceIn(0.05f, 1f))
                        .height(6.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(palette.accent, palette.accentBright)
                            )
                        )
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "TAPE CHECK %03d%%".format((loadProgress.value * 100f).toInt()),
                color = palette.accentBright,
                fontFamily = fonts.mono,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            )
        }
    }
}
