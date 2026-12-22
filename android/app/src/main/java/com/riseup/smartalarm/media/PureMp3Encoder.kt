package com.riseup.smartalarm.media

import de.sciss.jump3r.mp3.BitStream
import de.sciss.jump3r.mp3.GainAnalysis
import de.sciss.jump3r.mp3.ID3Tag
import de.sciss.jump3r.mp3.Lame
import de.sciss.jump3r.mp3.LameGlobalFlags
import de.sciss.jump3r.mp3.MPEGMode
import de.sciss.jump3r.mp3.Presets
import de.sciss.jump3r.mp3.PsyModel
import de.sciss.jump3r.mp3.Quantize
import de.sciss.jump3r.mp3.QuantizePVT
import de.sciss.jump3r.mp3.Reservoir
import de.sciss.jump3r.mp3.Takehiro
import de.sciss.jump3r.mp3.VBRTag
import de.sciss.jump3r.mp3.VbrMode
import de.sciss.jump3r.mp3.Version
import de.sciss.jump3r.mpg.Common
import de.sciss.jump3r.mpg.Interface
import de.sciss.jump3r.mpg.MPGLib
import java.io.Closeable
import java.io.OutputStream

/**
 * Pure-Java/Kotlin LAME MP3 encoder backed by `io.github.raphimc:jump3r:1.0.6`.
 * Avoids `de.sciss.jump3r.lowlevel.LameEncoder` because that wrapper references
 * `javax.sound.sampled.*` which does not exist on Android.
 *
 * `Lame.lame_encode_buffer_int` scales each input int by `1 / 65536f`, so signed
 * 16-bit PCM samples must be shifted left by 16 bits (`sample.toInt() shl 16`).
 */
class PureMp3Encoder(
    private val outputStream: OutputStream,
    sampleRate: Int,
    private val channels: Int,
    bitrateKbps: Int = 128,
    quality: Int = 5
) : Closeable {

    private val lame: Lame = Lame()
    private val gfp: LameGlobalFlags
    private val mp3Buffer = ByteArray(16_384)
    private var leftBuf = IntArray(4_096)
    private var rightBuf = IntArray(4_096)
    private var closed = false

    init {
        val ga = GainAnalysis()
        val bs = BitStream()
        val presets = Presets()
        val quantPvt = QuantizePVT()
        val quant = Quantize()
        val vbr = VBRTag()
        val ver = Version()
        val id3 = ID3Tag()
        val mpg = MPGLib()
        val takehiro = Takehiro()
        val reservoir = Reservoir()
        val psy = PsyModel()
        val iface = Interface()
        val common = Common()

        lame.setModules(ga, bs, presets, quantPvt, quant, vbr, ver, id3, mpg)
        bs.setModules(ga, mpg, ver, vbr)
        presets.setModules(lame)
        quantPvt.setModules(takehiro, reservoir, psy)
        quant.setModules(bs, reservoir, quantPvt, takehiro)
        vbr.setModules(lame, bs, ver)
        id3.setModules(bs, ver)
        mpg.setModules(iface, common)
        takehiro.setModules(quantPvt)
        reservoir.setModules(bs)
        iface.setModules(vbr, common)

        val safeChannels = if (channels <= 1) 1 else 2
        val safeRate = sampleRate.coerceIn(8_000, 48_000)
        val targetOutRate = chooseStandardMp3SampleRate(safeRate)

        gfp = lame.lame_init()
        gfp.num_channels = safeChannels
        gfp.in_samplerate = safeRate
        gfp.out_samplerate = targetOutRate
        gfp.brate = bitrateKbps
        gfp.quality = quality.coerceIn(0, 9)
        gfp.VBR = VbrMode.vbr_off
        gfp.mode = if (safeChannels == 1) MPEGMode.MONO else MPEGMode.JOINT_STEREO

        val rc = lame.lame_init_params(gfp)
        require(rc >= 0) { "Failed to initialize MP3 encoder (code=$rc)" }
    }

    /**
     * Encodes interleaved 16-bit signed PCM samples into genuine MP3 frames.
     */
    fun encodePcm16(pcmInterleaved: ShortArray, sampleCountTotal: Int) {
        if (closed || sampleCountTotal <= 0) return
        val effectiveChannels = if (channels <= 1) 1 else 2
        val frames = sampleCountTotal / effectiveChannels
        if (frames <= 0) return

        var offset = 0
        while (offset < frames) {
            val chunk = minOf(4_096, frames - offset)
            if (leftBuf.size < chunk) {
                leftBuf = IntArray(chunk)
                rightBuf = IntArray(chunk)
            }
            if (effectiveChannels == 1) {
                for (i in 0 until chunk) {
                    val v = pcmInterleaved[offset + i].toInt() shl 16
                    leftBuf[i] = v
                    rightBuf[i] = v
                }
            } else {
                for (i in 0 until chunk) {
                    val base = (offset + i) * effectiveChannels
                    leftBuf[i] = pcmInterleaved[base].toInt() shl 16
                    rightBuf[i] = pcmInterleaved[base + 1].toInt() shl 16
                }
            }

            val encodedBytes = lame.lame_encode_buffer_int(
                gfp,
                leftBuf,
                rightBuf,
                chunk,
                mp3Buffer,
                0,
                mp3Buffer.size
            )
            if (encodedBytes > 0) {
                outputStream.write(mp3Buffer, 0, encodedBytes)
            } else if (encodedBytes < 0) {
                error("MP3 encoding failed (code=$encodedBytes)")
            }
            offset += chunk
        }
    }

    /**
     * Encodes interleaved PCM coming from a multi-channel source by downmixing
     * channels > 2 into stereo before feeding LAME.
     */
    fun encodePcm16Flexible(pcmInterleaved: ShortArray, totalShorts: Int, sourceChannels: Int) {
        if (sourceChannels <= 2) {
            encodePcm16(pcmInterleaved, totalShorts)
            return
        }
        val frames = totalShorts / sourceChannels
        if (frames <= 0) return
        val stereo = ShortArray(frames * 2)
        for (i in 0 until frames) {
            val base = i * sourceChannels
            stereo[i * 2] = pcmInterleaved[base]
            stereo[i * 2 + 1] = pcmInterleaved[base + 1]
        }
        encodePcm16(stereo, stereo.size)
    }

    fun finish() {
        if (closed) return
        val flushed = lame.lame_encode_flush(gfp, mp3Buffer, 0, mp3Buffer.size)
        if (flushed > 0) {
            outputStream.write(mp3Buffer, 0, flushed)
        }
        outputStream.flush()
    }

    override fun close() {
        if (closed) return
        runCatching { finish() }
        runCatching { lame.lame_close(gfp) }
        closed = true
    }

    companion object {
        private fun chooseStandardMp3SampleRate(inputRate: Int): Int {
            return when {
                inputRate >= 46_000 -> 48_000
                inputRate >= 38_000 -> 44_100
                inputRate >= 28_000 -> 32_000
                inputRate >= 23_000 -> 24_000
                inputRate >= 19_000 -> 22_050
                else -> 16_000
            }
        }
    }
}
