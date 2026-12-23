package com.riseup.smartalarm.media

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import kotlin.math.PI
import kotlin.math.sin

class PureMp3EncoderTest {

    @Test
    fun encodesStereo44100SineWaveWithoutId3Crash() {
        val mp3Bytes = encodeTestTone(sampleRate = 44_100, channels = 2, durationMs = 500)
        assertTrue("Expected non-empty MP3 bytes, got ${mp3Bytes.size}", mp3Bytes.size > 1_000)
        assertTrue(
            "Expected valid MPEG audio frame sync header (0xFFEx/0xFFFx)",
            hasMpegFrameSync(mp3Bytes)
        )
    }

    @Test
    fun encodesMonoAndRepeatedConversionsCleanly() {
        repeat(3) {
            val bytes = encodeTestTone(sampleRate = 48_000, channels = 1, durationMs = 300)
            assertTrue("Run #$it produced too few bytes: ${bytes.size}", bytes.size > 500)
            assertTrue("Run #$it missing MPEG sync header", hasMpegFrameSync(bytes))
        }
    }

    @Test
    fun finishFollowedByCloseIsIdempotent() {
        val out = ByteArrayOutputStream()
        val pcm = generateSinePcm(sampleRate = 44_100, channels = 2, durationMs = 250)
        val encoder = PureMp3Encoder(out, sampleRate = 44_100, channels = 2)
        encoder.encodePcm16(pcm, pcm.size)
        encoder.finish()
        encoder.finish()
        encoder.close()
        encoder.close()
        val result = out.toByteArray()
        assertTrue("Expected valid MP3 output after repeated finish/close", result.size > 500)
        assertTrue(hasMpegFrameSync(result))
    }

    private fun encodeTestTone(sampleRate: Int, channels: Int, durationMs: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val pcm = generateSinePcm(sampleRate, channels, durationMs)
        PureMp3Encoder(out, sampleRate = sampleRate, channels = channels).use { encoder ->
            encoder.encodePcm16(pcm, pcm.size)
            encoder.finish()
        }
        return out.toByteArray()
    }

    private fun generateSinePcm(sampleRate: Int, channels: Int, durationMs: Int): ShortArray {
        val frames = (sampleRate * durationMs) / 1_000
        val pcm = ShortArray(frames * channels)
        val freq = 440.0
        for (i in 0 until frames) {
            val sample = (sin(2.0 * PI * freq * i / sampleRate) * 16_000.0).toInt().toShort()
            for (c in 0 until channels) {
                pcm[i * channels + c] = sample
            }
        }
        return pcm
    }

    private fun hasMpegFrameSync(bytes: ByteArray): Boolean {
        for (i in 0 until bytes.size - 1) {
            val b0 = bytes[i].toInt() and 0xFF
            val b1 = bytes[i + 1].toInt() and 0xFF
            if (b0 == 0xFF && (b1 and 0xE0) == 0xE0) return true
        }
        return false
    }
}
