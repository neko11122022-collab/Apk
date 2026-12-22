package com.riseup.smartalarm.media

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteOrder
import kotlin.math.abs

data class WaveformData(
    val durationMs: Long,
    val sampleRate: Int,
    val channels: Int,
    val peaks: List<Float>
)

object AudioWaveformExtractor {

    /**
     * Decodes a media file's first audio track via MediaExtractor + MediaCodec
     * and computes normalized amplitude peaks (`0f..1f`) across [barCount] bins.
     */
    suspend fun extractWaveform(
        context: Context,
        uri: Uri,
        barCount: Int = 96
    ): Result<WaveformData> = withContext(Dispatchers.IO) {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(context, uri, null)
            val audioTrackIndex = findAudioTrack(extractor)
                ?: return@withContext Result.failure(
                    IllegalArgumentException("No audio track found in the selected file.")
                )

            extractor.selectTrack(audioTrackIndex)
            val format = extractor.getTrackFormat(audioTrackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME)
                ?: return@withContext Result.failure(
                    IllegalArgumentException("Unsupported audio format.")
                )

            val durationUs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                format.getLong(MediaFormat.KEY_DURATION)
            } else 0L
            val durationMs = (durationUs / 1_000L).coerceAtLeast(0L)

            val sampleRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            } else 44_100
            val channels = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            } else 2

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val bins = FloatArray(barCount.coerceAtLeast(24))
            val bufferInfo = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false

            // Fallback streaming index when container omits duration metadata
            var fallbackSamplesSeen = 0L
            val estimatedTotalSamples = if (durationUs > 0L) {
                (durationUs * sampleRate) / 1_000_000L
            } else {
                sampleRate * 30L
            }.coerceAtLeast(1L)

            // Sample stride for very long files so waveform extraction stays fast & responsive
            val step = when {
                durationMs > 180_000L -> 16
                durationMs > 60_000L -> 8
                durationMs > 20_000L -> 4
                else -> 2
            }

            var currentSampleRate = sampleRate
            var currentChannels = channels

            while (!outputDone) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        val size = if (inBuf != null) extractor.readSampleData(inBuf, 0) else -1
                        if (size < 0) {
                            codec.queueInputBuffer(
                                inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM
                            )
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(
                                inIdx, 0, size, extractor.sampleTime, 0
                            )
                            extractor.advance()
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(bufferInfo, 10_000L)
                when {
                    outIdx >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && bufferInfo.size > 0) {
                            outBuf.position(bufferInfo.offset)
                            outBuf.limit(bufferInfo.offset + bufferInfo.size)
                            val shortBuf = outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                            val totalShorts = shortBuf.remaining()
                            val ch = currentChannels.coerceAtLeast(1)
                            val frames = totalShorts / ch

                            val frameTimeUs = bufferInfo.presentationTimeUs.coerceAtLeast(0L)
                            val startBinRatio = if (durationUs > 0L) {
                                (frameTimeUs.toDouble() / durationUs.toDouble()).coerceIn(0.0, 0.9999)
                            } else {
                                (fallbackSamplesSeen.toDouble() / estimatedTotalSamples.toDouble()).coerceIn(0.0, 0.9999)
                            }
                            val frameDurationUs = (frames * 1_000_000L) / currentSampleRate.coerceAtLeast(1)

                            var i = 0
                            while (i < frames) {
                                val sample = abs(shortBuf.get(i * ch).toInt()) / 32_768f
                                val ratio = if (durationUs > 0L) {
                                    val tUs = frameTimeUs + (frameDurationUs * i) / frames.coerceAtLeast(1)
                                    (tUs.toDouble() / durationUs.toDouble()).coerceIn(0.0, 0.9999)
                                } else {
                                    ((fallbackSamplesSeen + i).toDouble() / estimatedTotalSamples.toDouble())
                                        .coerceIn(0.0, 0.9999)
                                }
                                val bin = (ratio * bins.size).toInt().coerceIn(0, bins.lastIndex)
                                if (sample > bins[bin]) {
                                    bins[bin] = sample
                                }
                                i += step
                            }
                            // Guard against sparse bins in short files
                            val firstBin = (startBinRatio * bins.size).toInt().coerceIn(0, bins.lastIndex)
                            if (frames > 0 && bins[firstBin] == 0f) {
                                bins[firstBin] = (abs(shortBuf.get(0).toInt()) / 32_768f)
                            }
                            fallbackSamplesSeen += frames
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }

                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val outFmt = codec.outputFormat
                        if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            currentSampleRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        }
                        if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            currentChannels = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        }
                    }
                }
            }

            val maxPeak = bins.maxOrNull()?.coerceAtLeast(0.01f) ?: 1f
            val normalized = bins.map { (it / maxPeak).coerceIn(0.08f, 1f) }
            val resolvedDurationMs = if (durationMs > 0L) {
                durationMs
            } else {
                (fallbackSamplesSeen * 1_000L) / currentSampleRate.coerceAtLeast(1)
            }

            Result.success(
                WaveformData(
                    durationMs = resolvedDurationMs.coerceAtLeast(500L),
                    sampleRate = currentSampleRate,
                    channels = currentChannels,
                    peaks = normalized
                )
            )
        } catch (t: Throwable) {
            Result.failure(
                IllegalStateException(
                    t.message ?: "Could not decode audio waveform from this file.",
                    t
                )
            )
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    internal fun findAudioTrack(extractor: MediaExtractor): Int? {
        for (i in 0 until extractor.trackCount) {
            val fmt = extractor.getTrackFormat(i)
            val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
            if (mime.startsWith("audio/")) return i
        }
        return null
    }
}
