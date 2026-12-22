package com.riseup.smartalarm.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Reliable alarm & preview audio engine supporting:
 * - Built-in synthesized tones ("builtin://...") generated in PCM via AudioTrack
 * - Device default alarm ringtone ("system://default_alarm")
 * - User-imported content:// audio files via MediaPlayer with USAGE_ALARM
 */
class AlarmAudioPlayer(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var synthJob: Job? = null
    private var mediaPlayer: MediaPlayer? = null
    private var activeTrack: AudioTrack? = null

    fun play(soundUri: String, volume: Float = 0.85f, loop: Boolean = true) {
        stop()
        val safeVol = volume.coerceIn(0.05f, 1.0f)

        when {
            soundUri.startsWith("builtin://") -> startSynthesizedTone(soundUri, safeVol, loop)
            soundUri == "system://default_alarm" -> {
                val systemUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                if (systemUri != null) {
                    startMediaPlayer(systemUri, safeVol, loop)
                } else {
                    startSynthesizedTone("builtin://horizon_pulse", safeVol, loop)
                }
            }
            else -> {
                val parsed = runCatching { Uri.parse(soundUri) }.getOrNull()
                if (parsed != null) {
                    startMediaPlayer(parsed, safeVol, loop)
                } else {
                    startSynthesizedTone("builtin://horizon_pulse", safeVol, loop)
                }
            }
        }
    }

    private fun startMediaPlayer(uri: Uri, volume: Float, loop: Boolean) {
        runCatching {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(context, uri)
                isLooping = loop
                setVolume(volume, volume)
                setOnErrorListener { _, _, _ ->
                    stop()
                    startSynthesizedTone("builtin://horizon_pulse", volume, loop)
                    true
                }
                prepare()
                start()
            }
            mediaPlayer = player
        }.onFailure {
            startSynthesizedTone("builtin://horizon_pulse", volume, loop)
        }
    }

    private fun startSynthesizedTone(preset: String, volume: Float, loop: Boolean) {
        synthJob = scope.launch {
            val sampleRate = 24000
            val patternHz = when (preset) {
                "builtin://morning_beacon" -> doubleArrayOf(587.33, 783.99, 987.77, 783.99)
                "builtin://zen_glass" -> doubleArrayOf(392.00, 493.88, 587.33, 739.99)
                "builtin://solar_strike" -> doubleArrayOf(880.00, 1174.66, 880.00, 1318.51)
                else -> doubleArrayOf(523.25, 659.25, 783.99, 1046.50) // horizon_pulse
            }
            val noteDurationMs = if (preset == "builtin://zen_glass") 650 else 300
            val samplesPerNote = (sampleRate * noteDurationMs) / 1000
            val gapSamples = (sampleRate * 80) / 1000
            val totalSamples = patternHz.size * (samplesPerNote + gapSamples) + (sampleRate / 3)
            val pcm = ShortArray(totalSamples)

            var cursor = 0
            for (freq in patternHz) {
                for (i in 0 until samplesPerNote) {
                    val t = i.toDouble() / sampleRate
                    val attack = (i.toDouble() / (sampleRate * 0.015)).coerceAtMost(1.0)
                    val decay = exp(-3.5 * i.toDouble() / samplesPerNote)
                    val env = attack * decay
                    val wave = sin(2.0 * PI * freq * t) + 0.25 * sin(2.0 * PI * (freq * 2.0) * t)
                    pcm[cursor++] = (wave * env * volume * 0.55 * Short.MAX_VALUE)
                        .toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        .toShort()
                }
                cursor += gapSamples
            }

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return@launch

            activeTrack = track
            runCatching {
                track.play()
                do {
                    if (!isActive) break
                    track.write(pcm, 0, pcm.size)
                } while (loop && isActive)
            }
            runCatching {
                track.stop()
                track.release()
            }
            if (activeTrack === track) {
                activeTrack = null
            }
        }
    }

    fun startVibration(loop: Boolean = true) {
        val vibrator = getVibrator() ?: return
        val pattern = longArrayOf(0L, 650L, 450L, 650L, 900L)
        val repeatIndex = if (loop) 0 else -1
        runCatching {
            val effect = VibrationEffect.createWaveform(pattern, repeatIndex)
            vibrator.vibrate(effect)
        }
    }

    fun stopVibration() {
        val vibrator = getVibrator() ?: return
        runCatching { vibrator.cancel() }
    }

    fun stop() {
        synthJob?.cancel()
        synthJob = null
        activeTrack?.let { track ->
            runCatching {
                track.pause()
                track.flush()
                track.release()
            }
        }
        activeTrack = null
        mediaPlayer?.let { player ->
            runCatching {
                if (player.isPlaying) player.stop()
                player.reset()
                player.release()
            }
        }
        mediaPlayer = null
        stopVibration()
    }

    private fun getVibrator(): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }
}
