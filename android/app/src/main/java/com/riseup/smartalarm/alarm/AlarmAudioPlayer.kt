package com.riseup.smartalarm.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Alarm & timer audio playback engine using user-selected custom audio files only.
 * No bundled preset tones are synthesized. If no custom audio file is selected or the
 * file is missing/unreadable, playback fails gracefully without crashing while vibration
 * continues if enabled.
 */
class AlarmAudioPlayer(private val context: Context) {

    private var mediaPlayer: MediaPlayer? = null

    fun play(soundUri: String, volume: Float = 0.85f, loop: Boolean = true): Boolean {
        stopAudioOnly()
        val clean = soundUri.trim()
        if (clean.isEmpty() || clean.startsWith("builtin://") || clean.startsWith("system://")) {
            return false
        }
        val safeVol = volume.coerceIn(0.05f, 1.0f)
        val parsed = runCatching { Uri.parse(clean) }.getOrNull() ?: return false

        return runCatching {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(context, parsed)
                isLooping = loop
                setVolume(safeVol, safeVol)
                setOnErrorListener { _, _, _ ->
                    stopAudioOnly()
                    true
                }
                prepare()
                start()
            }
            mediaPlayer = player
            true
        }.getOrDefault(false)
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

    private fun stopAudioOnly() {
        mediaPlayer?.let { player ->
            runCatching {
                if (player.isPlaying) player.stop()
                player.reset()
                player.release()
            }
        }
        mediaPlayer = null
    }

    fun stop() {
        stopAudioOnly()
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
