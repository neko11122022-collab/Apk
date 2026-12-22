package com.riseup.smartalarm.media

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Dedicated audio preview controller for Unified Settings & Audio Editor.
 * Supports play, pause, resume, stop, seek, and region-bounded `[startMs, endMs]` playback.
 */
class AudioPreviewPlayer(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var tickerJob: Job? = null
    private var regionStartMs: Long = 0L
    private var regionEndMs: Long = Long.MAX_VALUE

    private val _activeUri = MutableStateFlow<String?>(null)
    val activeUri: StateFlow<String?> = _activeUri.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    fun play(
        uriString: String,
        volume: Float = 0.85f,
        startMs: Long = 0L,
        endMs: Long = Long.MAX_VALUE,
        loop: Boolean = false,
        onError: ((String) -> Unit)? = null
    ) {
        if (uriString.isBlank()) {
            onError?.invoke("No audio file selected.")
            return
        }

        // If same URI is paused and caller did not change region, simply resume
        val existing = mediaPlayer
        if (_activeUri.value == uriString && existing != null && !_isPlaying.value &&
            regionStartMs == startMs && regionEndMs == endMs
        ) {
            resume()
            return
        }

        stop()
        regionStartMs = startMs.coerceAtLeast(0L)
        regionEndMs = endMs

        runCatching {
            val uri = Uri.parse(uriString)
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(context, uri)
                val safeVol = volume.coerceIn(0.05f, 1.0f)
                setVolume(safeVol, safeVol)
                isLooping = loop && endMs == Long.MAX_VALUE
                setOnCompletionListener {
                    if (loop && endMs != Long.MAX_VALUE) {
                        seekTo(regionStartMs.toInt())
                        start()
                    } else {
                        _isPlaying.value = false
                        _positionMs.value = 0L
                        stopTicker()
                    }
                }
                setOnErrorListener { _, _, _ ->
                    stop()
                    onError?.invoke("Cannot play this audio file.")
                    true
                }
                prepare()
                if (regionStartMs > 0L && regionStartMs < duration.toLong()) {
                    seekTo(regionStartMs.toInt())
                }
                start()
            }

            mediaPlayer = player
            _activeUri.value = uriString
            _durationMs.value = player.duration.toLong().coerceAtLeast(0L)
            _positionMs.value = regionStartMs
            _isPlaying.value = true
            startTicker(loop)
        }.onFailure { err ->
            stop()
            onError?.invoke(err.message ?: "Unable to play the selected audio file.")
        }
    }

    fun pause() {
        val player = mediaPlayer ?: return
        runCatching {
            if (player.isPlaying) {
                player.pause()
            }
            _isPlaying.value = false
            stopTicker()
        }
    }

    fun resume() {
        val player = mediaPlayer ?: return
        runCatching {
            if (!player.isPlaying) {
                player.start()
                _isPlaying.value = true
                startTicker(loop = false)
            }
        }
    }

    fun seekTo(targetMs: Long) {
        val player = mediaPlayer ?: return
        runCatching {
            val clamped = targetMs.coerceIn(0L, _durationMs.value.coerceAtLeast(0L))
            player.seekTo(clamped.toInt())
            _positionMs.value = clamped
        }
    }

    fun stop() {
        stopTicker()
        mediaPlayer?.let { player ->
            runCatching {
                if (player.isPlaying) player.stop()
                player.reset()
                player.release()
            }
        }
        mediaPlayer = null
        _activeUri.value = null
        _isPlaying.value = false
        _positionMs.value = 0L
        _durationMs.value = 0L
        regionStartMs = 0L
        regionEndMs = Long.MAX_VALUE
    }

    private fun startTicker(loop: Boolean) {
        stopTicker()
        tickerJob = scope.launch {
            while (isActive) {
                val player = mediaPlayer ?: break
                val pos = runCatching { player.currentPosition.toLong() }.getOrDefault(0L)
                _positionMs.value = pos
                if (regionEndMs != Long.MAX_VALUE && pos >= regionEndMs) {
                    if (loop) {
                        runCatching {
                            player.seekTo(regionStartMs.toInt())
                            _positionMs.value = regionStartMs
                        }
                    } else {
                        stop()
                        break
                    }
                }
                delay(50L)
            }
        }
    }

    private fun stopTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }
}
