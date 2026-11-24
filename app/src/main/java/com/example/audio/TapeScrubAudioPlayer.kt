package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import com.example.data.TrackEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.floor

data class PcmTrackBuffer(
    val trackId: Long,
    val samples: ShortArray,
    val sampleRate: Int
) {
    val durationMs: Long
        get() = if (sampleRate <= 0) 0L else (samples.size.toLong() * 1000L) / sampleRate.toLong()
}

/**
 * Decodes tracks to mono 16-bit PCM and streams true high-speed forward
 * or high-speed REVERSE audio via AudioTrack while the user holds FF or REW.
 */
class TapeScrubAudioPlayer {

    private var scrubJob: Job? = null
    @Volatile
    private var activeTrack: AudioTrack? = null

    suspend fun decodeTrack(context: Context, track: TrackEntity): PcmTrackBuffer? =
        withContext(Dispatchers.IO) {
            runCatching {
                val rawName = track.rawResName
                if (rawName != null) {
                    decodeRawWav(context, track.id, rawName)
                } else {
                    decodeUriWithCodec(context, track.id, Uri.parse(track.uriString))
                }
            }.getOrNull()
        }

    private fun decodeRawWav(context: Context, trackId: Long, rawName: String): PcmTrackBuffer? {
        val resId = context.resources.getIdentifier(rawName, "raw", context.packageName)
        if (resId == 0) return null
        val bytes = context.resources.openRawResource(resId).use { it.readBytes() }
        if (bytes.size < 44) return null

        val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        // Verify RIFF header
        if (bytes[0] != 'R'.code.toByte() || bytes[1] != 'I'.code.toByte()) return null

        var sampleRate = 22050
        var channels = 1
        var dataOffset = 44
        var dataSize = bytes.size - 44

        // Parse chunks robustly
        var pos = 12
        while (pos + 8 <= bytes.size) {
            val chunkId = String(bytes, pos, 4, Charsets.US_ASCII)
            val chunkSize = bb.getInt(pos + 4).coerceAtLeast(0)
            val chunkDataStart = pos + 8
            if (chunkId == "fmt " && chunkDataStart + 16 <= bytes.size) {
                channels = bb.getShort(chunkDataStart + 2).toInt().coerceAtLeast(1)
                sampleRate = bb.getInt(chunkDataStart + 4).coerceIn(8000, 96000)
            } else if (chunkId == "data") {
                dataOffset = chunkDataStart
                dataSize = chunkSize.coerceAtMost(bytes.size - chunkDataStart)
                break
            }
            pos = chunkDataStart + chunkSize + (chunkSize % 2)
        }

        val totalFrames = dataSize / (2 * channels)
        if (totalFrames <= 0) return null

        val out = ShortArray(totalFrames)
        var offset = dataOffset
        for (i in 0 until totalFrames) {
            var sum = 0
            for (c in 0 until channels) {
                if (offset + 1 < bytes.size) {
                    sum += bb.getShort(offset).toInt()
                }
                offset += 2
            }
            out[i] = (sum / channels).toShort()
        }
        return PcmTrackBuffer(trackId = trackId, samples = out, sampleRate = sampleRate)
    }

    private fun decodeUriWithCodec(context: Context, trackId: Long, uri: Uri): PcmTrackBuffer? {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(context, uri, null)
            var audioTrackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val trackFormat = extractor.getTrackFormat(i)
                val mime = trackFormat.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    format = trackFormat
                    break
                }
            }
            if (audioTrackIndex < 0 || format == null) return null

            extractor.selectTrack(audioTrackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return null
            val srcRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            } else {
                44100
            }
            var channels = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            } else {
                2
            }.coerceAtLeast(1)

            // Downsample stride so target rate sits nicely around ~16kHz–22kHz for low memory
            val decimation = when {
                srcRate >= 44100 -> 2
                else -> 1
            }
            val targetRate = (srcRate / decimation).coerceAtLeast(8000)
            // Cap decoded cache to ~6.5 minutes (~17MB max)
            val maxSamples = targetRate * 390

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val pcmOut = ByteArrayOutputStream(262_144)
            val bufferInfo = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var writtenSamples = 0
            var frameCounter = 0

            while (!outputDone && writtenSamples < maxSamples) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            val sampleSize = extractor.readSampleData(inBuf, 0)
                            if (sampleSize < 0) {
                                codec.queueInputBuffer(
                                    inIdx, 0, 0, 0L,
                                    MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                )
                                inputDone = true
                            } else {
                                codec.queueInputBuffer(
                                    inIdx, 0, sampleSize, extractor.sampleTime, 0
                                )
                                extractor.advance()
                            }
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(bufferInfo, 10_000L)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val newFmt = codec.outputFormat
                        if (newFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            channels = newFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
                        }
                    }

                    outIdx >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && bufferInfo.size > 0) {
                            outBuf.position(bufferInfo.offset)
                            outBuf.limit(bufferInfo.offset + bufferInfo.size)
                            val chunk = ByteArray(bufferInfo.size)
                            outBuf.get(chunk)
                            val shortBuf = ByteBuffer.wrap(chunk).order(ByteOrder.LITTLE_ENDIAN)
                            val frameBytes = 2 * channels
                            var pos = 0
                            while (pos + frameBytes <= chunk.size && writtenSamples < maxSamples) {
                                if (frameCounter % decimation == 0) {
                                    var sum = 0
                                    for (c in 0 until channels) {
                                        sum += shortBuf.getShort(pos + c * 2).toInt()
                                    }
                                    val mono = (sum / channels).toShort()
                                    pcmOut.write(mono.toInt() and 0xFF)
                                    pcmOut.write((mono.toInt() shr 8) and 0xFF)
                                    writtenSamples++
                                }
                                frameCounter++
                                pos += frameBytes
                            }
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                }
            }

            if (writtenSamples <= 0) return null
            val rawBytes = pcmOut.toByteArray()
            val sampleArray = ShortArray(writtenSamples)
            ByteBuffer.wrap(rawBytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(sampleArray)
            return PcmTrackBuffer(trackId = trackId, samples = sampleArray, sampleRate = targetRate)
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    fun startScrub(
        scope: CoroutineScope,
        buffer: PcmTrackBuffer,
        startPosMs: Long,
        isForward: Boolean,
        speedFactor: Float = 3.25f,
        onPositionUpdate: (Long) -> Unit,
        onReachedEdge: () -> Unit
    ) {
        stopScrub()
        if (buffer.samples.isEmpty() || buffer.sampleRate <= 0) return

        scrubJob = scope.launch(Dispatchers.IO) {
            val samples = buffer.samples
            val sampleRate = buffer.sampleRate
            val chunkSize = 1024
            val outChunk = ShortArray(chunkSize)

            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(chunkSize * 4)

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return@launch

            activeTrack = track
            val maxIndex = (samples.size - 1).toDouble()
            var cursor = ((startPosMs.toDouble() / 1000.0) * sampleRate.toDouble())
                .coerceIn(0.0, maxIndex)
            val step = if (isForward) speedFactor.toDouble() else -speedFactor.toDouble()

            try {
                track.setVolume(0.85f)
                track.play()

                var hitEdge = false
                while (isActive && !hitEdge) {
                    var produced = 0
                    for (i in 0 until chunkSize) {
                        val idx0 = floor(cursor).toInt()
                        if (idx0 < 0 || idx0 >= samples.size) {
                            hitEdge = true
                            break
                        }
                        val idx1 = (idx0 + 1).coerceAtMost(samples.size - 1)
                        val frac = (cursor - idx0).toFloat()
                        val s0 = samples[idx0].toFloat()
                        val s1 = samples[idx1].toFloat()
                        val interpolated = (s0 + (s1 - s0) * frac)
                            .toInt()
                            .coerceIn(-32767, 32767)
                        outChunk[i] = interpolated.toShort()
                        produced++

                        cursor += step
                        if (cursor < 0.0) {
                            cursor = 0.0
                            hitEdge = true
                            break
                        } else if (cursor > maxIndex) {
                            cursor = maxIndex
                            hitEdge = true
                            break
                        }
                    }

                    if (produced > 0) {
                        track.write(outChunk, 0, produced)
                    }

                    val currentPosMs = ((cursor / sampleRate.toDouble()) * 1000.0)
                        .toLong()
                        .coerceIn(0L, buffer.durationMs)
                    onPositionUpdate(currentPosMs)
                }

                if (hitEdge && isActive) {
                    onReachedEdge()
                }
            } catch (_: Exception) {
                // Clean exit when AudioTrack is stopped from main thread
            } finally {
                runCatching {
                    track.pause()
                    track.flush()
                    track.stop()
                    track.release()
                }
                if (activeTrack === track) {
                    activeTrack = null
                }
            }
        }
    }

    fun stopScrub() {
        scrubJob?.cancel()
        scrubJob = null
        val track = activeTrack
        activeTrack = null
        if (track != null) {
            runCatching {
                track.pause()
                track.flush()
                track.stop()
                track.release()
            }
        }
    }
}
