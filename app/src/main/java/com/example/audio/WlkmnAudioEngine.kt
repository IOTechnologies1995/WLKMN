package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.net.Uri
import android.os.Build
import com.example.data.RepeatMode
import com.example.data.ScrubMode
import com.example.data.TapeSettings
import com.example.data.TrackEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class AudioPlaybackState(
    val currentTrack: TrackEntity? = null,
    val isPlaying: Boolean = false,
    val isPrepared: Boolean = false,
    val scrubMode: ScrubMode = ScrubMode.NONE,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val bandCenterFreqsHz: List<Int> = listOf(60, 230, 910, 3600, 14000),
    val minBandMb: Int = -1500,
    val maxBandMb: Int = 1500,
    val isHardwareEqActive: Boolean = false,
    val errorMessage: String? = null
)

class WlkmnAudioEngine(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private val hissGenerator = TapeHissGenerator()
    private val scrubAudioPlayer = TapeScrubAudioPlayer()

    private var currentQueue: List<TrackEntity> = emptyList()
    private var currentSettings: TapeSettings = TapeSettings()
    private var tickerJob: Job? = null
    private var decodeJob: Job? = null
    private var fallbackScrubJob: Job? = null

    @Volatile
    private var decodedBuffer: PcmTrackBuffer? = null
    private var wasPlayingBeforeScrub: Boolean = false

    private val _state = MutableStateFlow(AudioPlaybackState())
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    fun updateQueue(queue: List<TrackEntity>) {
        currentQueue = queue
        val active = _state.value.currentTrack
        if (active != null && queue.none { it.id == active.id }) {
            stop()
            _state.update { it.copy(currentTrack = null, durationMs = 0L, positionMs = 0L) }
        }
    }

    fun applySettings(settings: TapeSettings) {
        currentSettings = settings
        applyEqAndEffects()
        if (_state.value.scrubMode == ScrubMode.NONE) {
            applyPlaybackSpeed()
        }
        hissGenerator.update(_state.value.isPlaying && _state.value.scrubMode == ScrubMode.NONE, settings.tapeHiss)
    }

    fun playTrack(track: TrackEntity, queue: List<TrackEntity>) {
        currentQueue = queue
        releasePlayer()

        _state.update {
            it.copy(
                currentTrack = track,
                isPlaying = false,
                isPrepared = false,
                scrubMode = ScrubMode.NONE,
                positionMs = 0L,
                durationMs = track.durationMs,
                errorMessage = null
            )
        }

        // Pre-decode PCM in background so hold-to-FF/REW plays instant fast & reverse audio
        decodeJob?.cancel()
        decodedBuffer = null
        decodeJob = scope.launch {
            val buffer = scrubAudioPlayer.decodeTrack(context, track)
            if (buffer != null && _state.value.currentTrack?.id == track.id) {
                decodedBuffer = buffer
            }
        }

        val player = MediaPlayer()
        mediaPlayer = player

        try {
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )

            val rawName = track.rawResName
            if (rawName != null) {
                val resId = context.resources.getIdentifier(rawName, "raw", context.packageName)
                if (resId == 0) {
                    handleError("Audio resource not found: $rawName")
                    return
                }
                val afd = context.resources.openRawResourceFd(resId)
                player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
            } else {
                val uri = Uri.parse(track.uriString)
                player.setDataSource(context, uri)
            }

            player.setOnPreparedListener { mp ->
                attachAudioEffects(mp.audioSessionId)
                applyEqAndEffects()
                applyPlaybackSpeed()

                val duration = mp.duration.toLong().coerceAtLeast(track.durationMs)
                mp.start()
                _state.update {
                    it.copy(
                        isPlaying = true,
                        isPrepared = true,
                        durationMs = duration,
                        positionMs = 0L,
                        errorMessage = null
                    )
                }
                hissGenerator.update(true, currentSettings.tapeHiss)
                startProgressTicker()
            }

            player.setOnCompletionListener {
                if (_state.value.scrubMode == ScrubMode.NONE) {
                    handleTrackCompletion()
                }
            }

            player.setOnErrorListener { _, what, extra ->
                handleError("Playback error ($what/$extra) for ${track.title}")
                true
            }

            player.prepareAsync()
        } catch (e: Exception) {
            handleError("Could not open ${track.title}: ${e.localizedMessage ?: "Unsupported file"}")
        }
    }

    fun startFastForward() {
        startScrubbing(ScrubMode.FAST_FORWARD)
    }

    fun startRewind() {
        startScrubbing(ScrubMode.REWIND)
    }

    private fun startScrubbing(mode: ScrubMode) {
        if (mode == ScrubMode.NONE) return
        val currentState = _state.value
        val activeTrack = currentState.currentTrack
        if (activeTrack == null) {
            val first = currentQueue.firstOrNull() ?: return
            playTrack(first, currentQueue)
            return
        }

        if (currentState.scrubMode == mode) return

        // Stop any previous scrub session cleanly
        scrubAudioPlayer.stopScrub()
        fallbackScrubJob?.cancel()
        fallbackScrubJob = null

        if (currentState.scrubMode == ScrubMode.NONE) {
            wasPlayingBeforeScrub = currentState.isPlaying || (mediaPlayer?.isPlaying == true)
        }

        val startPosMs = runCatching {
            if (currentState.isPrepared) mediaPlayer?.currentPosition?.toLong() else null
        }.getOrNull() ?: currentState.positionMs

        stopProgressTicker()
        hissGenerator.update(false, currentSettings.tapeHiss)

        val buffer = decodedBuffer?.takeIf { it.trackId == activeTrack.id }
        _state.update { it.copy(scrubMode = mode, positionMs = startPosMs) }

        if (buffer != null) {
            // Pause MediaPlayer and play true fast-forward or true REVERSE PCM audio via AudioTrack
            runCatching {
                if (mediaPlayer?.isPlaying == true) {
                    mediaPlayer?.pause()
                }
            }
            scrubAudioPlayer.startScrub(
                scope = scope,
                buffer = buffer,
                startPosMs = startPosMs,
                isForward = (mode == ScrubMode.FAST_FORWARD),
                speedFactor = 3.25f,
                onPositionUpdate = { newPosMs ->
                    _state.update { it.copy(positionMs = newPosMs) }
                },
                onReachedEdge = {
                    scope.launch {
                        stopScrubbing(reachedEdge = mode)
                    }
                }
            )
        } else {
            // Fallback while PCM is still decoding or for unsupported codecs
            startFallbackScrub(mode, startPosMs)
        }
    }

    private fun startFallbackScrub(mode: ScrubMode, startPosMs: Long) {
        val mp = mediaPlayer ?: return
        if (!_state.value.isPrepared) return

        if (mode == ScrubMode.FAST_FORWARD) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    val params = mp.playbackParams
                    params.speed = 2.5f
                    mp.playbackParams = params
                }
                if (!mp.isPlaying) mp.start()
            }
            fallbackScrubJob = scope.launch {
                while (isActive && _state.value.scrubMode == ScrubMode.FAST_FORWARD) {
                    val pos = runCatching { mp.currentPosition.toLong() }.getOrElse { _state.value.positionMs }
                    val dur = _state.value.durationMs.coerceAtLeast(1L)
                    _state.update { it.copy(positionMs = pos.coerceIn(0L, dur)) }
                    if (pos >= dur - 120L) {
                        stopScrubbing(reachedEdge = ScrubMode.FAST_FORWARD)
                        break
                    }
                    delay(60L)
                }
            }
        } else {
            // Audible reverse hop fallback when PCM buffer isn't ready yet
            runCatching {
                if (!mp.isPlaying) mp.start()
            }
            fallbackScrubJob = scope.launch {
                var pos = startPosMs
                while (isActive && _state.value.scrubMode == ScrubMode.REWIND) {
                    pos = (pos - 320L).coerceAtLeast(0L)
                    runCatching { mp.seekTo(pos.toInt()) }
                    _state.update { it.copy(positionMs = pos) }
                    if (pos <= 0L) {
                        stopScrubbing(reachedEdge = ScrubMode.REWIND)
                        break
                    }
                    delay(85L)
                }
            }
        }
    }

    fun stopScrubbing(reachedEdge: ScrubMode = ScrubMode.NONE) {
        if (_state.value.scrubMode == ScrubMode.NONE) return

        scrubAudioPlayer.stopScrub()
        fallbackScrubJob?.cancel()
        fallbackScrubJob = null

        val targetPosMs = _state.value.positionMs
        val resumePlay = wasPlayingBeforeScrub

        _state.update { it.copy(scrubMode = ScrubMode.NONE) }

        if (reachedEdge == ScrubMode.FAST_FORWARD && currentQueue.size > 1) {
            skipNext()
            return
        }

        val mp = mediaPlayer
        if (mp != null && _state.value.isPrepared) {
            runCatching {
                mp.seekTo(targetPosMs.toInt().coerceIn(0, _state.value.durationMs.toInt().coerceAtLeast(0)))
                applyPlaybackSpeed()
                if (resumePlay) {
                    if (!mp.isPlaying) mp.start()
                    _state.update { it.copy(isPlaying = true, positionMs = targetPosMs) }
                    hissGenerator.update(true, currentSettings.tapeHiss)
                    startProgressTicker()
                } else {
                    if (mp.isPlaying) mp.pause()
                    _state.update { it.copy(isPlaying = false, positionMs = targetPosMs) }
                    hissGenerator.update(false, currentSettings.tapeHiss)
                }
            }
        }
    }

    fun togglePlayPause() {
        if (_state.value.scrubMode != ScrubMode.NONE) {
            stopScrubbing()
        }
        val mp = mediaPlayer
        val activeTrack = _state.value.currentTrack
        if (mp == null || !_state.value.isPrepared) {
            val target = activeTrack ?: currentQueue.firstOrNull()
            if (target != null) {
                playTrack(target, currentQueue)
            }
            return
        }

        runCatching {
            if (mp.isPlaying) {
                mp.pause()
                _state.update { it.copy(isPlaying = false) }
                hissGenerator.update(false, currentSettings.tapeHiss)
                stopProgressTicker()
            } else {
                applyPlaybackSpeed()
                mp.start()
                _state.update { it.copy(isPlaying = true) }
                hissGenerator.update(true, currentSettings.tapeHiss)
                startProgressTicker()
            }
        }
    }

    fun stop() {
        scrubAudioPlayer.stopScrub()
        fallbackScrubJob?.cancel()
        fallbackScrubJob = null
        stopProgressTicker()
        hissGenerator.stop()
        val mp = mediaPlayer
        if (mp != null && _state.value.isPrepared) {
            runCatching {
                if (mp.isPlaying) mp.pause()
                mp.seekTo(0)
            }
        }
        _state.update {
            it.copy(
                isPlaying = false,
                scrubMode = ScrubMode.NONE,
                positionMs = 0L
            )
        }
    }

    fun seekTo(positionMs: Long) {
        val mp = mediaPlayer ?: return
        if (!_state.value.isPrepared) return
        val clamped = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(1L))
        runCatching {
            mp.seekTo(clamped.toInt())
            _state.update { it.copy(positionMs = clamped) }
        }
    }

    fun skipNext() {
        if (currentQueue.isEmpty()) return
        val current = _state.value.currentTrack
        if (currentSettings.isShuffle && currentQueue.size > 1) {
            val candidates = currentQueue.filter { it.id != current?.id }
            playTrack(candidates.random(), currentQueue)
            return
        }
        val idx = currentQueue.indexOfFirst { it.id == current?.id }
        val nextIdx = if (idx < 0) 0 else (idx + 1) % currentQueue.size
        playTrack(currentQueue[nextIdx], currentQueue)
    }

    fun skipPrevious() {
        if (currentQueue.isEmpty()) return
        if (_state.value.positionMs > 3000L) {
            seekTo(0L)
            return
        }
        val current = _state.value.currentTrack
        val idx = currentQueue.indexOfFirst { it.id == current?.id }
        val prevIdx = if (idx <= 0) currentQueue.lastIndex else idx - 1
        playTrack(currentQueue[prevIdx], currentQueue)
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    private fun handleTrackCompletion() {
        if (currentQueue.isEmpty()) {
            stop()
            return
        }
        when (currentSettings.repeatMode) {
            RepeatMode.ONE -> {
                _state.value.currentTrack?.let { playTrack(it, currentQueue) }
            }
            RepeatMode.ALL -> {
                skipNext()
            }
            RepeatMode.OFF -> {
                val idx = currentQueue.indexOfFirst { it.id == _state.value.currentTrack?.id }
                if (currentSettings.isShuffle || (idx >= 0 && idx < currentQueue.lastIndex)) {
                    skipNext()
                } else {
                    stop()
                }
            }
        }
    }

    private fun attachAudioEffects(sessionId: Int) {
        releaseEffects()
        runCatching {
            val eq = Equalizer(0, sessionId).apply { enabled = true }
            equalizer = eq

            val numBands = eq.numberOfBands.toInt().coerceAtLeast(1)
            val freqs = (0 until numBands).map { band ->
                (eq.getCenterFreq(band.toShort()) / 1000).coerceAtLeast(20)
            }
            val range = eq.bandLevelRange
            val minMb = range.getOrNull(0)?.toInt() ?: -1500
            val maxMb = range.getOrNull(1)?.toInt() ?: 1500

            _state.update {
                it.copy(
                    bandCenterFreqsHz = if (freqs.size >= 5) freqs.take(5) else it.bandCenterFreqsHz,
                    minBandMb = minMb,
                    maxBandMb = maxMb,
                    isHardwareEqActive = true
                )
            }
        }.onFailure {
            _state.update { it.copy(isHardwareEqActive = false) }
        }

        runCatching {
            bassBoost = BassBoost(0, sessionId).apply { enabled = true }
        }
    }

    private fun applyEqAndEffects() {
        val eq = equalizer
        if (eq != null) {
            runCatching {
                eq.enabled = true
                val numBands = eq.numberOfBands.toInt()
                val minMb = _state.value.minBandMb
                val maxMb = _state.value.maxBandMb
                for (i in 0 until minOf(numBands, currentSettings.eqBandsMb.size)) {
                    val target = currentSettings.eqBandsMb[i].coerceIn(minMb, maxMb).toShort()
                    eq.setBandLevel(i.toShort(), target)
                }
            }
        }

        val bb = bassBoost
        if (bb != null) {
            runCatching {
                if (bb.strengthSupported) {
                    val strength = (currentSettings.tapeWarmth * 850f).toInt().coerceIn(0, 1000).toShort()
                    bb.enabled = strength > 0
                    bb.setStrength(strength)
                }
            }
        }
    }

    private fun applyPlaybackSpeed() {
        val mp = mediaPlayer ?: return
        if (!_state.value.isPrepared && !_state.value.isPlaying) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching {
                val params = mp.playbackParams
                params.speed = currentSettings.tapeSpeed.coerceIn(0.85f, 1.15f)
                mp.playbackParams = params
            }
        }
    }

    private fun startProgressTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (isActive) {
                val mp = mediaPlayer
                if (mp != null && _state.value.isPrepared && _state.value.scrubMode == ScrubMode.NONE) {
                    runCatching {
                        val pos = mp.currentPosition.toLong()
                        val dur = mp.duration.toLong().coerceAtLeast(_state.value.durationMs)
                        _state.update {
                            it.copy(
                                positionMs = pos.coerceAtLeast(0L),
                                durationMs = dur,
                                isPlaying = mp.isPlaying
                            )
                        }
                    }
                }
                delay(100L)
            }
        }
    }

    private fun stopProgressTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }

    private fun handleError(message: String) {
        scrubAudioPlayer.stopScrub()
        fallbackScrubJob?.cancel()
        fallbackScrubJob = null
        stopProgressTicker()
        hissGenerator.stop()
        _state.update {
            it.copy(
                isPlaying = false,
                isPrepared = false,
                scrubMode = ScrubMode.NONE,
                errorMessage = message
            )
        }
    }

    private fun releaseEffects() {
        runCatching { equalizer?.release() }
        equalizer = null
        runCatching { bassBoost?.release() }
        bassBoost = null
    }

    private fun releasePlayer() {
        scrubAudioPlayer.stopScrub()
        fallbackScrubJob?.cancel()
        fallbackScrubJob = null
        decodeJob?.cancel()
        decodeJob = null
        decodedBuffer = null
        stopProgressTicker()
        hissGenerator.stop()
        releaseEffects()
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
    }

    fun release() {
        releasePlayer()
    }
}
