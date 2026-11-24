package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ReelStyle
import com.example.data.ScrubMode
import com.example.data.TapeFilterPreset
import com.example.data.TrackEntity
import com.example.ui.theme.LocalWlkmnFonts
import com.example.ui.theme.LocalWlkmnPalette
import com.example.ui.theme.PureWhite

@Composable
fun MiniCassetteBar(
    track: TrackEntity,
    isPlaying: Boolean,
    scrubMode: ScrubMode,
    reelStyle: ReelStyle,
    tapePreset: TapeFilterPreset,
    onOpenDeck: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onRewindStart: () -> Unit,
    onFastForwardStart: () -> Unit,
    onScrubEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalWlkmnPalette.current
    val fonts = LocalWlkmnFonts.current
    var angle by remember { mutableFloatStateOf(0f) }

    val shouldSpin = isPlaying || scrubMode != ScrubMode.NONE
    LaunchedEffect(shouldSpin, scrubMode) {
        if (!shouldSpin) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val dt = (now - lastNanos) / 1_000_000_000f
                    val speed = when (scrubMode) {
                        ScrubMode.FAST_FORWARD -> 520f
                        ScrubMode.REWIND -> -520f
                        ScrubMode.NONE -> 110f
                    }
                    angle = (angle + dt * speed) % 360f
                }
                lastNanos = now
            }
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(palette.chassis)
            .border(1.5.dp, palette.silverMetallic.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
            .clickable(onClick = onOpenDeck)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("mini_cassette_bar"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Spinning mini custom cassette reel icon
            Canvas(modifier = Modifier.size(34.dp)) {
                val r = size.minDimension / 2f
                val center = Offset(r, r)
                drawCircle(color = palette.deepBlack, radius = r, center = center)
                drawCustomReelHub(
                    center = center,
                    radius = r * 0.78f,
                    rotationDeg = -angle,
                    reelStyle = reelStyle,
                    palette = palette
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    color = palette.onDark,
                    fontFamily = fonts.body,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = track.artist,
                        color = palette.silverMetallic,
                        fontFamily = fonts.body,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (tapePreset == TapeFilterPreset.OFF) palette.deepBlack else palette.accent)
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = tapePreset.badge,
                            color = PureWhite,
                            fontFamily = fonts.mono,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HoldToScrubTransportButton(
                isEngaged = scrubMode == ScrubMode.REWIND,
                contentDescription = stringResource(R.string.action_rewind),
                onShortTap = onSkipPrevious,
                onHoldStart = onRewindStart,
                onHoldEnd = onScrubEnd,
                testTag = "mini_rewind_button",
                sizeDp = 38,
                isCircle = true
            ) { tint ->
                Icon(
                    imageVector = Icons.Default.FastRewind,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(19.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(palette.accent)
                    .clickable(onClick = onTogglePlayPause)
                    .minimumInteractiveComponentSize()
                    .testTag("mini_play_pause_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = stringResource(
                        if (isPlaying) R.string.action_pause else R.string.action_play
                    ),
                    tint = PureWhite,
                    modifier = Modifier.size(22.dp)
                )
            }

            HoldToScrubTransportButton(
                isEngaged = scrubMode == ScrubMode.FAST_FORWARD,
                contentDescription = stringResource(R.string.action_fast_forward),
                onShortTap = onSkipNext,
                onHoldStart = onFastForwardStart,
                onHoldEnd = onScrubEnd,
                testTag = "mini_fast_forward_button",
                sizeDp = 38,
                isCircle = true
            ) { tint ->
                Icon(
                    imageVector = Icons.Default.FastForward,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}
