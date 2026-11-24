package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.RepeatMode
import com.example.data.ScrubMode
import com.example.data.TapeFilterPreset
import com.example.data.formatDurationMs
import com.example.ui.WlkmnUiState
import com.example.ui.theme.LocalWlkmnFonts
import com.example.ui.theme.LocalWlkmnPalette
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.PureWhite
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun CassetteDeckScreen(
    uiState: WlkmnUiState,
    onTogglePlayPause: () -> Unit,
    onStop: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onFastForwardStart: () -> Unit,
    onRewindStart: () -> Unit,
    onScrubEnd: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onOpenCustomizer: () -> Unit,
    onOpenSongList: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalWlkmnPalette.current
    val fonts = LocalWlkmnFonts.current
    val playback = uiState.playback
    val settings = uiState.settings
    val durationMs = playback.durationMs.coerceAtLeast(1L)
    val currentProgress = (playback.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)

    var isScrubbingSlider by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }
    val displayFraction = if (isScrubbingSlider) scrubFraction else currentProgress

    // Simulated mechanical tape counter (0000 - 0999)
    val tapeCounter = ((playback.positionMs / 250L) % 1000L).toInt()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.bgDeep, palette.chassis, palette.deepBlack)
                )
            )
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 580.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Walkman Silver & Navy Top Bezel
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(palette.surface, palette.chassis)
                        )
                    )
                    .border(1.dp, palette.silverMetallic.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "WLKMN",
                        color = palette.onDark,
                        fontFamily = fonts.display,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        letterSpacing = 3.sp
                    )
                    Text(
                        text = "STEREO CASSETTE PLAYER",
                        color = palette.silverMetallic,
                        fontFamily = fonts.mono,
                        fontSize = 9.sp,
                        letterSpacing = 1.sp
                    )
                }

                // Live Red LED + Tape Filter Quick Badge
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val statusText = when (playback.scrubMode) {
                        ScrubMode.FAST_FORWARD -> "FF >>"
                        ScrubMode.REWIND -> "<< REW"
                        ScrubMode.NONE -> if (playback.isPlaying) "PLAY" else "STBY"
                    }
                    val ledLit = playback.isPlaying || playback.scrubMode != ScrubMode.NONE

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.deepBlack)
                            .border(1.dp, palette.silverMuted.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (ledLit) palette.accentBright else palette.silverMuted.copy(alpha = 0.4f))
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = statusText,
                            color = if (ledLit) PureWhite else palette.silverMuted,
                            fontFamily = fonts.mono,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (settings.preset != TapeFilterPreset.OFF) palette.accent else palette.panel)
                            .clickable(onClick = onOpenCustomizer)
                            .minimumInteractiveComponentSize()
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("deck_tape_filter_badge")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Open Tape Filter Customizer",
                            tint = PureWhite,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = settings.preset.badge,
                            color = PureWhite,
                            fontFamily = fonts.mono,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Recessed Cassette Bay Window holding the animated Cassette Tape
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.deepBlack)
                    .border(2.dp, palette.silverMetallic.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                    .padding(10.dp)
                    .clickable {
                        if (playback.currentTrack == null) onOpenSongList()
                    }
            ) {
                CassetteTapeVisual(
                    songTitle = playback.currentTrack?.title,
                    artistName = playback.currentTrack?.artist,
                    albumName = playback.currentTrack?.album,
                    isPlaying = playback.isPlaying,
                    progress = displayFraction,
                    speedMultiplier = settings.tapeSpeed,
                    shellStyle = settings.shellStyle,
                    tapePreset = settings.preset,
                    labelStyle = settings.labelStyle,
                    reelStyle = settings.reelStyle,
                    customLabelText = settings.customLabelText,
                    customLabelNote = settings.customLabelNote,
                    scrubMode = playback.scrubMode
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Black LCD Tape Counter + Time Scrubber Panel
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.deepBlack)
                    .border(1.dp, palette.silverMetallic.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CNT %04d".format(tapeCounter),
                        color = palette.accentBright,
                        fontFamily = fonts.mono,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    val modeReadout = when (playback.scrubMode) {
                        ScrubMode.FAST_FORWARD -> "CUE FAST 3.25x >>"
                        ScrubMode.REWIND -> "<< REVIEW REV 3.25x"
                        ScrubMode.NONE -> "SPD %.2fx • HISS %d%%".format(settings.tapeSpeed, (settings.tapeHiss * 100).toInt())
                    }
                    Text(
                        text = modeReadout,
                        color = if (playback.scrubMode != ScrubMode.NONE) palette.accentBright else palette.silverMetallic,
                        fontFamily = fonts.mono,
                        fontWeight = if (playback.scrubMode != ScrubMode.NONE) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 11.sp
                    )
                    val shownPosMs = (displayFraction * durationMs).toLong()
                    Text(
                        text = "${formatDurationMs(shownPosMs)} / ${formatDurationMs(playback.durationMs)}",
                        color = PureWhite,
                        fontFamily = fonts.mono,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp
                    )
                }

                Slider(
                    value = displayFraction,
                    onValueChange = { fraction ->
                        isScrubbingSlider = true
                        scrubFraction = fraction
                    },
                    onValueChangeFinished = {
                        isScrubbingSlider = false
                        onSeekTo((scrubFraction * durationMs).toLong())
                    },
                    enabled = playback.currentTrack != null,
                    colors = SliderDefaults.colors(
                        thumbColor = palette.silverBright,
                        activeTrackColor = palette.accent,
                        inactiveTrackColor = palette.surface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cassette_seek_slider")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Brushed Silver & Navy Mechanical Cassette Transport Keys (REW / PLAY / STOP / FF)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(palette.silverBright.copy(alpha = 0.14f), palette.panel)
                        )
                    )
                    .border(1.dp, palette.silverMetallic.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onToggleShuffle,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("transport_shuffle_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shuffle,
                            contentDescription = stringResource(R.string.action_shuffle),
                            tint = if (settings.isShuffle) palette.accentBright else palette.silverMuted
                        )
                    }

                    HoldToScrubTransportButton(
                        isEngaged = playback.scrubMode == ScrubMode.REWIND,
                        contentDescription = stringResource(R.string.action_rewind),
                        onShortTap = onSkipPrevious,
                        onHoldStart = onRewindStart,
                        onHoldEnd = onScrubEnd,
                        testTag = "transport_rewind_button"
                    ) { tint ->
                        Icon(
                            imageVector = Icons.Default.FastRewind,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    TransportKeyButton(
                        onClick = onTogglePlayPause,
                        isAccent = true,
                        sizeDp = 62,
                        testTag = "transport_play_pause_button"
                    ) {
                        Icon(
                            imageVector = if (playback.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = stringResource(
                                if (playback.isPlaying) R.string.action_pause else R.string.action_play
                            ),
                            tint = PureWhite,
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    TransportKeyButton(
                        onClick = onStop,
                        isAccent = false,
                        testTag = "transport_stop_button"
                    ) {
                        Icon(
                            imageVector = Icons.Default.Stop,
                            contentDescription = stringResource(R.string.action_stop),
                            tint = PitchBlack,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    HoldToScrubTransportButton(
                        isEngaged = playback.scrubMode == ScrubMode.FAST_FORWARD,
                        contentDescription = stringResource(R.string.action_fast_forward),
                        onShortTap = onSkipNext,
                        onHoldStart = onFastForwardStart,
                        onHoldEnd = onScrubEnd,
                        testTag = "transport_fast_forward_button"
                    ) { tint ->
                        Icon(
                            imageVector = Icons.Default.FastForward,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    IconButton(
                        onClick = onCycleRepeat,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("transport_repeat_button")
                    ) {
                        Icon(
                            imageVector = if (settings.repeatMode == RepeatMode.ONE) {
                                Icons.Default.RepeatOne
                            } else {
                                Icons.Default.Repeat
                            },
                            contentDescription = stringResource(R.string.action_repeat),
                            tint = if (settings.repeatMode == RepeatMode.OFF) palette.silverMuted else palette.accentBright
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = stringResource(R.string.transport_scrub_hint),
                    color = palette.silverMuted,
                    fontFamily = fonts.mono,
                    fontSize = 9.sp,
                    textAlign = TextAlign.Center,
                    letterSpacing = 0.5.sp
                )
            }
        }
    }
}

@Composable
private fun TransportKeyButton(
    onClick: () -> Unit,
    isAccent: Boolean,
    testTag: String,
    sizeDp: Int = 50,
    content: @Composable () -> Unit
) {
    val palette = LocalWlkmnPalette.current
    val bgBrush = if (isAccent) {
        Brush.verticalGradient(listOf(palette.accentBright, palette.accent))
    } else {
        Brush.verticalGradient(listOf(PureWhite, palette.silverMetallic))
    }
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bgBrush)
            .border(
                width = 1.5.dp,
                color = if (isAccent) PureWhite.copy(alpha = 0.5f) else PitchBlack.copy(alpha = 0.6f),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
fun HoldToScrubTransportButton(
    isEngaged: Boolean,
    contentDescription: String,
    onShortTap: () -> Unit,
    onHoldStart: () -> Unit,
    onHoldEnd: () -> Unit,
    testTag: String,
    sizeDp: Int = 50,
    isCircle: Boolean = false,
    content: @Composable (tint: androidx.compose.ui.graphics.Color) -> Unit
) {
    val palette = LocalWlkmnPalette.current
    val scope = rememberCoroutineScope()
    val currentShortTap by rememberUpdatedState(onShortTap)
    val currentHoldStart by rememberUpdatedState(onHoldStart)
    val currentHoldEnd by rememberUpdatedState(onHoldEnd)

    var isPressedLocally by remember { mutableStateOf(false) }
    val active = isEngaged || isPressedLocally
    val shape = if (isCircle) CircleShape else RoundedCornerShape(12.dp)

    val bgBrush = if (active) {
        Brush.verticalGradient(listOf(palette.accentBright, palette.accent))
    } else {
        Brush.verticalGradient(listOf(PureWhite, palette.silverMetallic))
    }

    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(sizeDp.dp)
            .clip(shape)
            .background(bgBrush)
            .border(
                width = if (active) 2.dp else 1.5.dp,
                color = if (active) PureWhite else PitchBlack.copy(alpha = 0.6f),
                shape = shape
            )
            .semantics {
                this.contentDescription = contentDescription
                this.role = Role.Button
                onClick {
                    currentShortTap()
                    true
                }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    isPressedLocally = true
                    var holdTriggered = false
                    val holdJob = scope.launch {
                        delay(175L)
                        holdTriggered = true
                        currentHoldStart()
                    }
                    try {
                        val up = waitForUpOrCancellation()
                        holdJob.cancel()
                        isPressedLocally = false
                        if (holdTriggered) {
                            currentHoldEnd()
                        } else if (up != null) {
                            currentShortTap()
                        }
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        holdJob.cancel()
                        isPressedLocally = false
                        if (holdTriggered) {
                            currentHoldEnd()
                        }
                        throw e
                    }
                }
            }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        content(if (active) PureWhite else PitchBlack)
    }
}

@Composable
fun LandscapeFullCassetteScreen(
    uiState: WlkmnUiState,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onFastForwardStart: () -> Unit,
    onRewindStart: () -> Unit,
    onScrubEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalWlkmnPalette.current
    val fonts = LocalWlkmnFonts.current
    val playback = uiState.playback
    val settings = uiState.settings
    val durationMs = playback.durationMs.coerceAtLeast(1L)
    val progress = (playback.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)

    // Show compact transport HUD when paused, scrubbing, or when the user taps the cassette
    var showOverlayHud by remember(playback.isPlaying) {
        mutableStateOf(!playback.isPlaying)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(palette.chassis, palette.deepBlack)
                )
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                showOverlayHud = !showOverlayHud
            }
            .testTag("landscape_cassette_root"),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            val safeW = maxWidth
            val safeH = maxHeight
            val aspect = safeW / safeH.coerceAtLeast(1.dp)
            val targetW = if (aspect > 1.58f) safeH * 1.58f else safeW
            val targetH = if (aspect > 1.58f) safeH else safeW / 1.58f

            CassetteTapeVisual(
                songTitle = playback.currentTrack?.title,
                artistName = playback.currentTrack?.artist,
                albumName = playback.currentTrack?.album,
                isPlaying = playback.isPlaying,
                progress = progress,
                speedMultiplier = settings.tapeSpeed,
                shellStyle = settings.shellStyle,
                tapePreset = settings.preset,
                labelStyle = settings.labelStyle,
                reelStyle = settings.reelStyle,
                customLabelText = settings.customLabelText,
                customLabelNote = settings.customLabelNote,
                scrubMode = playback.scrubMode,
                applyDefaultSizing = false,
                modifier = Modifier
                    .size(width = targetW, height = targetH)
                    .testTag("landscape_full_cassette")
            )
        }

        AnimatedVisibility(
            visible = showOverlayHud || playback.scrubMode != ScrubMode.NONE,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .safeDrawingPadding()
                .padding(bottom = 10.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(28.dp))
                    .background(palette.deepBlack.copy(alpha = 0.86f))
                    .border(1.dp, palette.silverMetallic.copy(alpha = 0.45f), RoundedCornerShape(28.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .testTag("landscape_hud_pill"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HoldToScrubTransportButton(
                    isEngaged = playback.scrubMode == ScrubMode.REWIND,
                    contentDescription = stringResource(R.string.action_rewind),
                    onShortTap = onSkipPrevious,
                    onHoldStart = onRewindStart,
                    onHoldEnd = onScrubEnd,
                    testTag = "landscape_rewind_button",
                    sizeDp = 44,
                    isCircle = true
                ) { tint ->
                    Icon(
                        imageVector = Icons.Default.FastRewind,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(palette.accent)
                        .clickable(onClick = onTogglePlayPause)
                        .testTag("landscape_play_pause_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (playback.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = stringResource(
                            if (playback.isPlaying) R.string.action_pause else R.string.action_play
                        ),
                        tint = PureWhite,
                        modifier = Modifier.size(28.dp)
                    )
                }

                HoldToScrubTransportButton(
                    isEngaged = playback.scrubMode == ScrubMode.FAST_FORWARD,
                    contentDescription = stringResource(R.string.action_fast_forward),
                    onShortTap = onSkipNext,
                    onHoldStart = onFastForwardStart,
                    onHoldEnd = onScrubEnd,
                    testTag = "landscape_fast_forward_button",
                    sizeDp = 44,
                    isCircle = true
                ) { tint ->
                    Icon(
                        imageVector = Icons.Default.FastForward,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Text(
                    text = "${formatDurationMs(playback.positionMs)} / ${formatDurationMs(playback.durationMs)}",
                    color = palette.silverBright,
                    fontFamily = fonts.mono,
                    fontSize = 11.sp
                )

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (settings.preset == TapeFilterPreset.OFF) palette.surface else palette.accent)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = settings.preset.badge,
                        color = PureWhite,
                        fontFamily = fonts.mono,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}
