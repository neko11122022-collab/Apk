package com.riseup.smartalarm.media

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteOrder
import kotlin.coroutines.coroutineContext

data class ProcessedAudioFile(
    val file: File,
    val uri: Uri,
    val displayName: String,
    val durationMs: Long,
    val sizeBytes: Long
)

object AudioProcessor {

    private const val CUSTOM_ALARMS_DIR = "custom_alarms"

    /**
     * Extracts the first audio track from any supported audio or MP4 container,
     * decodes `[startMs, endMs]` to 16-bit signed PCM via `MediaCodec`, and encodes
     * a real MP3 file via `PureMp3Encoder` (no extension renaming).
     */
    suspend fun extractAndEncodeToMp3(
        context: Context,
        sourceUri: Uri,
        outputName: String,
        startMs: Long = 0L,
        endMs: Long = Long.MAX_VALUE,
        onProgress: (Float) -> Unit = {}
    ): Result<ProcessedAudioFile> = withContext(Dispatchers.IO) {
        val outputDir = File(context.filesDir, CUSTOM_ALARMS_DIR).apply { mkdirs() }
        val safeBase = sanitizeFilename(outputName.ifBlank { resolveDisplayName(context, sourceUri) })
        val outFile = uniqueFile(outputDir, safeBase, "mp3")

        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        var encoder: PureMp3Encoder? = null
        var outStream: BufferedOutputStream? = null

        try {
            extractor.setDataSource(context, sourceUri, null)
            val audioTrackIndex = AudioWaveformExtractor.findAudioTrack(extractor)
                ?: return@withContext Result.failure(
                    IllegalArgumentException("This file does not contain an audio track.")
                )

            extractor.selectTrack(audioTrackIndex)
            val inputFormat = extractor.getTrackFormat(audioTrackIndex)
            val mime = inputFormat.getString(MediaFormat.KEY_MIME)
                ?: return@withContext Result.failure(
                    IllegalArgumentException("Unsupported or missing audio codec metadata.")
                )

            val sourceDurationUs = if (inputFormat.containsKey(MediaFormat.KEY_DURATION)) {
                inputFormat.getLong(MediaFormat.KEY_DURATION)
            } else 0L

            val startUs = startMs.coerceAtLeast(0L) * 1_000L
            val clampedEndUs = when {
                endMs == Long.MAX_VALUE && sourceDurationUs > 0L -> sourceDurationUs
                endMs == Long.MAX_VALUE -> Long.MAX_VALUE
                sourceDurationUs > 0L -> (endMs * 1_000L).coerceAtMost(sourceDurationUs)
                else -> endMs * 1_000L
            }

            if (clampedEndUs <= startUs && sourceDurationUs > 0L) {
                return@withContext Result.failure(
                    IllegalArgumentException("End point must be after the start point.")
                )
            }

            if (startUs > 0L) {
                extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
            }

            var currentSampleRate = if (inputFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                inputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            } else 44_100
            var currentChannels = if (inputFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                inputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            } else 2

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(inputFormat, null, null, 0)
            codec.start()

            // Create output stream only after confirming a valid audio track & decoder started.
            outStream = BufferedOutputStream(FileOutputStream(outFile), 32_768)
            val bufferInfo = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var pcmScratch = ShortArray(8_192)
            var framesEncoded = 0L
            var lastReported = -1f

            val spanUs = if (clampedEndUs != Long.MAX_VALUE && clampedEndUs > startUs) {
                (clampedEndUs - startUs).coerceAtLeast(1L)
            } else sourceDurationUs.coerceAtLeast(1L)

            while (!outputDone) {
                coroutineContext.ensureActive()

                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        val sampleSize = if (inBuf != null) extractor.readSampleData(inBuf, 0) else -1
                        val sampleTimeUs = extractor.sampleTime

                        if (sampleSize < 0 || (clampedEndUs != Long.MAX_VALUE && sampleTimeUs > clampedEndUs + 200_000L)) {
                            codec.queueInputBuffer(
                                inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM
                            )
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(inIdx, 0, sampleSize, sampleTimeUs, 0)
                            extractor.advance()
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(bufferInfo, 10_000L)
                when {
                    outIdx >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        val ptsUs = bufferInfo.presentationTimeUs

                        if (outBuf != null && bufferInfo.size > 0 && ptsUs <= clampedEndUs) {
                            outBuf.position(bufferInfo.offset)
                            outBuf.limit(bufferInfo.offset + bufferInfo.size)
                            val shortBuf = outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                            val totalShorts = shortBuf.remaining()
                            val ch = currentChannels.coerceAtLeast(1)
                            val bufferFrames = totalShorts / ch
                            val bufferDurationUs = (bufferFrames * 1_000_000L) / currentSampleRate.coerceAtLeast(1)
                            val bufferEndUs = ptsUs + bufferDurationUs

                            if (bufferEndUs > startUs) {
                                // Initialize encoder lazily right before writing the first decoded PCM frames
                                // so sampleRate/channels reflect INFO_OUTPUT_FORMAT_CHANGED if emitted.
                                val activeEncoder = encoder ?: PureMp3Encoder(
                                    outputStream = outStream,
                                    sampleRate = currentSampleRate,
                                    channels = if (ch <= 1) 1 else 2,
                                    bitrateKbps = 128,
                                    quality = 5
                                ).also { encoder = it }

                                if (pcmScratch.size < totalShorts) {
                                    pcmScratch = ShortArray(totalShorts)
                                }
                                shortBuf.get(pcmScratch, 0, totalShorts)

                                // Slice exact sample range when crossing startUs or clampedEndUs
                                val skipFrames = if (ptsUs < startUs) {
                                    (((startUs - ptsUs) * currentSampleRate) / 1_000_000L)
                                        .toInt().coerceIn(0, bufferFrames)
                                } else 0
                                val takeEndFrames = if (clampedEndUs != Long.MAX_VALUE && bufferEndUs > clampedEndUs) {
                                    (((clampedEndUs - ptsUs) * currentSampleRate) / 1_000_000L)
                                        .toInt().coerceIn(skipFrames, bufferFrames)
                                } else bufferFrames

                                val validFrames = takeEndFrames - skipFrames
                                if (validFrames > 0) {
                                    val sliceStart = skipFrames * ch
                                    val sliceLen = validFrames * ch
                                    if (sliceStart == 0 && sliceLen == totalShorts) {
                                        activeEncoder.encodePcm16Flexible(pcmScratch, sliceLen, ch)
                                    } else {
                                        val sliced = pcmScratch.copyOfRange(sliceStart, sliceStart + sliceLen)
                                        activeEncoder.encodePcm16Flexible(sliced, sliced.size, ch)
                                    }
                                    framesEncoded += validFrames
                                }

                                val progress = ((ptsUs - startUs).toFloat() / spanUs.toFloat()).coerceIn(0f, 0.99f)
                                if (progress - lastReported >= 0.02f) {
                                    lastReported = progress
                                    onProgress(progress)
                                }
                            }
                        }

                        codec.releaseOutputBuffer(outIdx, false)
                        if (ptsUs > clampedEndUs || (bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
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

            val finishedEncoder = encoder
            if (framesEncoded == 0L || finishedEncoder == null) {
                throw IllegalStateException("No decodable audio samples found in the selected range.")
            }

            // Strictly ordered flush -> close encoder -> flush/close stream
            finishedEncoder.finish()
            finishedEncoder.close()
            encoder = null
            outStream.flush()
            outStream.close()
            outStream = null

            // Validate output file integrity & readable MP3 audio track
            if (!outFile.exists() || outFile.length() == 0L) {
                throw IllegalStateException("MP3 output file is empty.")
            }
            val verifiedDurationMs = verifyMp3OutputDurationMs(outFile)
            val savedDurationMs = if (verifiedDurationMs > 0L) {
                verifiedDurationMs
            } else {
                (framesEncoded * 1_000L) / currentSampleRate.coerceAtLeast(1)
            }

            onProgress(1f)
            Result.success(
                ProcessedAudioFile(
                    file = outFile,
                    uri = Uri.fromFile(outFile),
                    displayName = safeBase.ifBlank { "Custom Alarm" },
                    durationMs = savedDurationMs,
                    sizeBytes = outFile.length()
                )
            )
        } catch (t: Throwable) {
            runCatching { encoder?.close() }
            encoder = null
            runCatching { outStream?.close() }
            outStream = null
            runCatching { if (outFile.exists()) outFile.delete() }
            Result.failure(
                IllegalStateException(
                    t.message ?: "Failed to convert or trim audio. Ensure the format is supported.",
                    t
                )
            )
        } finally {
            runCatching { encoder?.close() }
            runCatching { outStream?.close() }
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun verifyMp3OutputDurationMs(mp3File: File): Long {
        val verifier = MediaExtractor()
        return try {
            verifier.setDataSource(mp3File.absolutePath)
            val idx = AudioWaveformExtractor.findAudioTrack(verifier)
                ?: throw IllegalStateException("Encoded MP3 output contains no readable audio track.")
            val fmt = verifier.getTrackFormat(idx)
            val outMime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
            if (!outMime.startsWith("audio/")) {
                throw IllegalStateException("Encoded MP3 output has invalid media type: $outMime")
            }
            if (fmt.containsKey(MediaFormat.KEY_DURATION)) {
                (fmt.getLong(MediaFormat.KEY_DURATION) / 1_000L).coerceAtLeast(0L)
            } else 0L
        } finally {
            runCatching { verifier.release() }
        }
    }

    /**
     * Copies a user-selected audio file (MP3/M4A/WAV/AAC) into internal app storage
     * so alarms keep working reliably even if temporary document permissions expire.
     */
    suspend fun copyAudioIntoAppStorage(
        context: Context,
        sourceUri: Uri,
        displayName: String
    ): Result<ProcessedAudioFile> = withContext(Dispatchers.IO) {
        try {
            val dir = File(context.filesDir, CUSTOM_ALARMS_DIR).apply { mkdirs() }
            val resolvedName = displayName.ifBlank { resolveDisplayName(context, sourceUri) }
            val ext = resolveExtension(context, sourceUri, resolvedName)
            val base = sanitizeFilename(resolvedName.substringBeforeLast('.'))
            val outFile = uniqueFile(dir, base, ext)

            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(outFile).use { output ->
                    input.copyTo(output, bufferSize = 16_384)
                }
            } ?: return@withContext Result.failure(
                IllegalStateException("Could not open the selected audio file.")
            )

            val extractor = MediaExtractor()
            var durationMs = 0L
            try {
                extractor.setDataSource(outFile.absolutePath)
                val idx = AudioWaveformExtractor.findAudioTrack(extractor)
                    ?: throw IllegalArgumentException("The selected file has no readable audio track.")
                val fmt = extractor.getTrackFormat(idx)
                if (fmt.containsKey(MediaFormat.KEY_DURATION)) {
                    durationMs = fmt.getLong(MediaFormat.KEY_DURATION) / 1_000L
                }
            } finally {
                runCatching { extractor.release() }
            }

            Result.success(
                ProcessedAudioFile(
                    file = outFile,
                    uri = Uri.fromFile(outFile),
                    displayName = base.ifBlank { "Custom Audio" },
                    durationMs = durationMs,
                    sizeBytes = outFile.length()
                )
            )
        } catch (t: Throwable) {
            Result.failure(
                IllegalStateException(t.message ?: "Unsupported audio file.", t)
            )
        }
    }

    fun resolveDisplayName(context: Context, uri: Uri): String {
        val cursor = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        }.getOrNull()
        cursor?.use {
            if (it.moveToFirst()) {
                val idx = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) {
                    val value = it.getString(idx)
                    if (!value.isNullOrBlank()) return value
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "custom_alarm"
    }

    fun isMp4Video(context: Context, uri: Uri, displayName: String = ""): Boolean {
        val mime = context.contentResolver.getType(uri).orEmpty().lowercase()
        val name = (displayName.ifBlank { resolveDisplayName(context, uri) }).lowercase()
        return mime.startsWith("video/") || mime == "video/mp4" || name.endsWith(".mp4")
    }

    private fun resolveExtension(context: Context, uri: Uri, displayName: String): String {
        val fromName = displayName.substringAfterLast('.', "").lowercase()
        if (fromName in setOf("mp3", "m4a", "wav", "aac")) return fromName
        return when (context.contentResolver.getType(uri)?.lowercase()) {
            "audio/mpeg", "audio/mp3" -> "mp3"
            "audio/mp4", "audio/x-m4a", "audio/m4a" -> "m4a"
            "audio/wav", "audio/x-wav" -> "wav"
            "audio/aac", "audio/aacp" -> "aac"
            else -> "mp3"
        }
    }

    private fun sanitizeFilename(raw: String): String {
        return raw
            .replace(Regex("[^a-zA-Z0-9._\\-\\s]"), "")
            .trim()
            .replace(Regex("\\s+"), " ")
            .take(48)
            .ifBlank { "RISEUP Alarm" }
    }

    private fun uniqueFile(dir: File, base: String, ext: String): File {
        val cleanBase = base.replace(' ', '_').ifBlank { "riseup_alarm" }
        var candidate = File(dir, "$cleanBase.$ext")
        var counter = 1
        while (candidate.exists()) {
            candidate = File(dir, "${cleanBase}_$counter.$ext")
            counter++
        }
        return candidate
    }
}
