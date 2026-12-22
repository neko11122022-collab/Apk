package com.riseup.smartalarm.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.riseup.smartalarm.RiseUpApplication
import com.riseup.smartalarm.alarm.PermissionHelper
import com.riseup.smartalarm.alarm.PermissionStatus
import com.riseup.smartalarm.alarm.ScheduleOutcome
import com.riseup.smartalarm.data.local.entity.AlarmEntity
import com.riseup.smartalarm.data.local.entity.MotivationQuoteEntity
import com.riseup.smartalarm.data.local.entity.RoutineTaskEntity
import com.riseup.smartalarm.data.local.entity.SoundItemEntity
import com.riseup.smartalarm.data.preferences.UserSettings
import com.riseup.smartalarm.domain.StopwatchLap
import com.riseup.smartalarm.domain.TimerLogic
import com.riseup.smartalarm.media.AudioPreviewPlayer
import com.riseup.smartalarm.media.AudioProcessor
import com.riseup.smartalarm.timer.TimerConstants
import com.riseup.smartalarm.timer.TimerForegroundService
import com.riseup.smartalarm.ui.navigation.RiseUpOverlay
import com.riseup.smartalarm.ui.navigation.RiseUpTab
import com.riseup.smartalarm.ui.screens.StopwatchUiState
import com.riseup.smartalarm.ui.screens.TimerUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import java.time.ZoneId

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as RiseUpApplication
    private val repository = app.repository
    private val scheduler = app.alarmScheduler
    private val previewPlayer = AudioPreviewPlayer(application)

    val settings: StateFlow<UserSettings> = repository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UserSettings()
    )

    val alarms: StateFlow<List<AlarmEntity>> = repository.alarms.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val quotes: StateFlow<List<MotivationQuoteEntity>> = repository.quotes.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val routineTasks: StateFlow<List<RoutineTaskEntity>> = repository.routineTasks.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val completedTodayIds: StateFlow<List<Long>> = repository.observeCompletedTaskIds(
        dateIso = LocalDate.now().toString()
    ).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val sounds: StateFlow<List<SoundItemEntity>> = repository.sounds.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    // Preview player state forwarded directly to Unified Settings & Audio Editor
    val previewActiveUri: StateFlow<String?> = previewPlayer.activeUri
    val previewIsPlaying: StateFlow<Boolean> = previewPlayer.isPlaying
    val previewPositionMs: StateFlow<Long> = previewPlayer.positionMs
    val previewDurationMs: StateFlow<Long> = previewPlayer.durationMs

    private val _currentTab = MutableStateFlow(RiseUpTab.CLOCK)
    val currentTab: StateFlow<RiseUpTab> = _currentTab.asStateFlow()

    private val _overlay = MutableStateFlow(RiseUpOverlay.NONE)
    val overlay: StateFlow<RiseUpOverlay> = _overlay.asStateFlow()

    private val _permissionStatus = MutableStateFlow(PermissionHelper.getStatus(application))
    val permissionStatus: StateFlow<PermissionStatus> = _permissionStatus.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    // Audio editor processing state
    private val _audioProcessing = MutableStateFlow(false)
    val audioProcessing: StateFlow<Boolean> = _audioProcessing.asStateFlow()

    private val _audioProgress = MutableStateFlow(0f)
    val audioProgress: StateFlow<Float> = _audioProgress.asStateFlow()

    private val _audioError = MutableStateFlow<String?>(null)
    val audioError: StateFlow<String?> = _audioError.asStateFlow()

    // Timer state (preserved across tabs & restored from DataStore)
    private val _timerState = MutableStateFlow(TimerUiState())
    val timerState: StateFlow<TimerUiState> = _timerState.asStateFlow()
    private var timerJob: Job? = null
    private var timerEndEpochMillis: Long = 0L

    // Stopwatch state (preserved across tab navigation, uses monotonic elapsedRealtime)
    private val _stopwatchState = MutableStateFlow(StopwatchUiState())
    val stopwatchState: StateFlow<StopwatchUiState> = _stopwatchState.asStateFlow()
    private var stopwatchJob: Job? = null
    private var stopwatchBaseElapsedRealtime: Long = 0L
    private var stopwatchAccumulatedMs: Long = 0L
    private var lastLapTotalMs: Long = 0L

    init {
        restorePersistedTimer()
    }

    private fun restorePersistedTimer() {
        viewModelScope.launch {
            val s = repository.settings.first()
            if (s.timerIsRunning && s.timerEndEpochMillis > System.currentTimeMillis()) {
                timerEndEpochMillis = s.timerEndEpochMillis
                _timerState.value = TimerUiState(
                    totalMillis = s.timerTotalMillis.coerceAtLeast(1_000L),
                    remainingMillis = s.timerEndEpochMillis - System.currentTimeMillis(),
                    isRunning = true,
                    isPaused = false,
                    label = s.timerLabel,
                    soundEnabled = s.timerSoundEnabled,
                    vibrateEnabled = s.timerVibrateEnabled
                )
                startTimerTicker()
            } else if (!s.timerIsRunning && s.timerRemainingMillis > 0L && s.timerTotalMillis > 0L) {
                _timerState.value = TimerUiState(
                    totalMillis = s.timerTotalMillis,
                    remainingMillis = s.timerRemainingMillis,
                    isRunning = false,
                    isPaused = true,
                    label = s.timerLabel,
                    soundEnabled = s.timerSoundEnabled,
                    vibrateEnabled = s.timerVibrateEnabled
                )
            }
        }
    }

    // Navigation
    fun selectTab(tab: RiseUpTab) {
        _overlay.value = RiseUpOverlay.NONE
        _currentTab.value = tab
    }

    fun openOverlay(target: RiseUpOverlay) {
        if (target != RiseUpOverlay.SETTINGS) {
            previewPlayer.stop()
        }
        _overlay.value = target
    }

    fun closeOverlay() {
        if (_overlay.value == RiseUpOverlay.SETTINGS) {
            previewPlayer.stop()
        }
        _overlay.value = RiseUpOverlay.NONE
    }

    fun refreshPermissions() {
        _permissionStatus.value = PermissionHelper.getStatus(app)
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun clearAudioError() {
        _audioError.value = null
    }

    // Timer actions
    fun updateTimerPicker(hours: Int, minutes: Int, seconds: Int) {
        _timerState.update { it.copy(pickerHours = hours, pickerMinutes = minutes, pickerSeconds = seconds) }
    }

    fun updateTimerLabel(label: String) {
        _timerState.update { it.copy(label = label) }
    }

    fun updateTimerSoundEnabled(enabled: Boolean) {
        _timerState.update { it.copy(soundEnabled = enabled) }
    }

    fun updateTimerVibrateEnabled(enabled: Boolean) {
        _timerState.update { it.copy(vibrateEnabled = enabled) }
    }

    fun startTimer() {
        val st = _timerState.value
        val total = TimerLogic.hmsToMillis(st.pickerHours, st.pickerMinutes, st.pickerSeconds)
        if (total <= 0L) return
        val endEpoch = System.currentTimeMillis() + total
        timerEndEpochMillis = endEpoch

        _timerState.update {
            it.copy(
                totalMillis = total,
                remainingMillis = total,
                isRunning = true,
                isPaused = false
            )
        }
        scheduleTimerBackend(endEpoch, st.label, st.soundEnabled, st.vibrateEnabled, total)
        startTimerTicker()
    }

    fun pauseTimer() {
        timerJob?.cancel()
        val remaining = (timerEndEpochMillis - System.currentTimeMillis()).coerceAtLeast(0L)
        scheduler.cancelTimerCompletion()
        stopTimerBgService()
        _timerState.update { it.copy(remainingMillis = remaining, isRunning = false, isPaused = true) }
        val st = _timerState.value
        viewModelScope.launch {
            repository.saveTimerState(0L, remaining, st.totalMillis, st.label, false, st.soundEnabled, st.vibrateEnabled)
        }
    }

    fun resumeTimer() {
        val st = _timerState.value
        if (st.remainingMillis <= 0L) return
        val endEpoch = System.currentTimeMillis() + st.remainingMillis
        timerEndEpochMillis = endEpoch
        _timerState.update { it.copy(isRunning = true, isPaused = false) }
        scheduleTimerBackend(endEpoch, st.label, st.soundEnabled, st.vibrateEnabled, st.totalMillis)
        startTimerTicker()
    }

    fun resetTimer() {
        timerJob?.cancel()
        timerEndEpochMillis = 0L
        scheduler.cancelTimerCompletion()
        stopTimerBgService()
        _timerState.update {
            it.copy(totalMillis = 0L, remainingMillis = 0L, isRunning = false, isPaused = false)
        }
        viewModelScope.launch { repository.clearTimerState() }
    }

    private fun scheduleTimerBackend(
        endEpoch: Long,
        label: String,
        soundEnabled: Boolean,
        vibrateEnabled: Boolean,
        totalMillis: Long
    ) {
        viewModelScope.launch {
            val s = settings.first()
            scheduler.scheduleTimerCompletion(
                endEpochMillis = endEpoch,
                label = label,
                soundEnabled = soundEnabled,
                soundUri = s.defaultSoundUri,
                vibrate = vibrateEnabled
            )
            repository.saveTimerState(
                endEpochMillis = endEpoch,
                remainingMillis = (endEpoch - System.currentTimeMillis()).coerceAtLeast(0L),
                totalMillis = totalMillis,
                label = label,
                isRunning = true,
                soundEnabled = soundEnabled,
                vibrateEnabled = vibrateEnabled
            )
            runCatching {
                val bgIntent = Intent(app, TimerForegroundService::class.java).apply {
                    action = TimerConstants.ACTION_TIMER_START_BG
                    putExtra(TimerConstants.EXTRA_TIMER_END_EPOCH, endEpoch)
                    putExtra(TimerConstants.EXTRA_TIMER_LABEL, label)
                }
                ContextCompat.startForegroundService(app, bgIntent)
            }
        }
    }

    private fun stopTimerBgService() {
        runCatching {
            val stopIntent = Intent(app, TimerForegroundService::class.java).apply {
                action = TimerConstants.ACTION_TIMER_DISMISS_BG
            }
            app.startService(stopIntent)
        }
    }

    private fun startTimerTicker() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive) {
                val rem = (timerEndEpochMillis - System.currentTimeMillis()).coerceAtLeast(0L)
                _timerState.update { it.copy(remainingMillis = rem) }
                if (rem <= 0L) {
                    _timerState.update { it.copy(isRunning = false, isPaused = false, remainingMillis = 0L, totalMillis = 0L) }
                    break
                }
                delay(100L)
            }
        }
    }

    // Stopwatch actions
    fun startStopwatch() {
        if (_stopwatchState.value.isRunning) return
        stopwatchBaseElapsedRealtime = SystemClock.elapsedRealtime()
        _stopwatchState.update { it.copy(isRunning = true) }
        stopwatchJob?.cancel()
        stopwatchJob = viewModelScope.launch {
            while (isActive) {
                val total = stopwatchAccumulatedMs + (SystemClock.elapsedRealtime() - stopwatchBaseElapsedRealtime)
                _stopwatchState.update { it.copy(elapsedMillis = total) }
                delay(33L)
            }
        }
    }

    fun pauseStopwatch() {
        if (!_stopwatchState.value.isRunning) return
        stopwatchJob?.cancel()
        stopwatchAccumulatedMs += SystemClock.elapsedRealtime() - stopwatchBaseElapsedRealtime
        _stopwatchState.update { it.copy(elapsedMillis = stopwatchAccumulatedMs, isRunning = false) }
    }

    fun resetStopwatch() {
        stopwatchJob?.cancel()
        stopwatchAccumulatedMs = 0L
        lastLapTotalMs = 0L
        _stopwatchState.value = StopwatchUiState()
    }

    fun recordStopwatchLap() {
        val currentTotal = if (_stopwatchState.value.isRunning) {
            stopwatchAccumulatedMs + (SystemClock.elapsedRealtime() - stopwatchBaseElapsedRealtime)
        } else {
            stopwatchAccumulatedMs
        }
        if (currentTotal <= 0L) return
        val split = (currentTotal - lastLapTotalMs).coerceAtLeast(0L)
        lastLapTotalMs = currentTotal
        val nextNumber = _stopwatchState.value.laps.size + 1
        val newLap = StopwatchLap(number = nextNumber, splitMillis = split, totalMillis = currentTotal)
        _stopwatchState.update { it.copy(laps = listOf(newLap) + it.laps) }
    }

    // Alarm actions
    fun saveAlarm(alarm: AlarmEntity) {
        viewModelScope.launch {
            val saved = repository.saveAlarm(alarm, ZoneId.systemDefault())
            val outcome = if (saved.isEnabled) {
                scheduler.scheduleAlarm(saved, saved.nextTriggerMillis)
            } else {
                scheduler.cancelAlarm(saved.id)
                ScheduleOutcome.CANCELLED
            }
            if (outcome == ScheduleOutcome.SCHEDULED_INEXACT_FALLBACK) {
                _statusBanner.value = "Exact alarm permission is off. Scheduled with battery-aware fallback."
            } else if (outcome == ScheduleOutcome.FAILED) {
                _statusBanner.value = "Could not schedule alarm with Android AlarmManager."
            }
            refreshPermissions()
        }
    }

    fun toggleAlarm(alarm: AlarmEntity, enabled: Boolean) {
        viewModelScope.launch {
            val updated = repository.setAlarmEnabled(alarm, enabled, ZoneId.systemDefault())
            val outcome = if (enabled) {
                scheduler.scheduleAlarm(updated, updated.nextTriggerMillis)
            } else {
                scheduler.cancelAlarm(updated.id)
                ScheduleOutcome.CANCELLED
            }
            if (outcome == ScheduleOutcome.SCHEDULED_INEXACT_FALLBACK) {
                _statusBanner.value = "Exact alarm permission is off. Enable it in Settings for exact timing."
            }
        }
    }

    fun deleteAlarm(alarm: AlarmEntity) {
        viewModelScope.launch {
            scheduler.cancelAlarm(alarm.id)
            repository.deleteAlarm(alarm)
        }
    }

    // Motivation actions
    fun addCustomQuote(text: String, author: String) {
        val cleanText = text.trim()
        if (cleanText.isEmpty()) return
        viewModelScope.launch {
            repository.addQuote(
                MotivationQuoteEntity(
                    text = cleanText,
                    author = author.trim().ifEmpty { "Personal" },
                    language = "custom",
                    isCustom = true,
                    isFavorite = false
                )
            )
        }
    }

    fun toggleQuoteFavorite(quote: MotivationQuoteEntity) {
        viewModelScope.launch {
            repository.updateQuote(quote.copy(isFavorite = !quote.isFavorite))
        }
    }

    fun deleteQuote(quote: MotivationQuoteEntity) {
        viewModelScope.launch {
            repository.deleteQuote(quote)
        }
    }

    // Routine actions
    fun addRoutineTask(title: String, reminderEnabled: Boolean, hour: Int, minute: Int) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        viewModelScope.launch {
            val newId = repository.addRoutineTask(
                RoutineTaskEntity(
                    title = cleanTitle,
                    reminderEnabled = reminderEnabled,
                    reminderHour = hour,
                    reminderMinute = minute,
                    sortOrder = routineTasks.value.size
                )
            )
            if (reminderEnabled) {
                val created = repository.getTaskById(newId)
                if (created != null) {
                    scheduler.scheduleRoutineReminder(created)
                }
            }
        }
    }

    fun toggleTaskCompleted(taskId: Long, completed: Boolean) {
        viewModelScope.launch {
            repository.setTaskCompleted(taskId, completed, LocalDate.now().toString())
        }
    }

    fun deleteRoutineTask(task: RoutineTaskEntity) {
        viewModelScope.launch {
            scheduler.cancelRoutineReminder(task.id)
            repository.deleteRoutineTask(task)
        }
    }

    // Unified Settings — Custom Audio Preview & Editor / MP4->MP3
    fun playPausePreview(uri: String) {
        if (previewActiveUri.value == uri && previewIsPlaying.value) {
            previewPlayer.pause()
            return
        }
        viewModelScope.launch {
            val vol = settings.first().alarmVolume
            previewPlayer.play(uri, volume = vol) { err ->
                _statusBanner.value = err
            }
        }
    }

    fun playRegionPreview(uri: String, startMs: Long, endMs: Long) {
        viewModelScope.launch {
            val vol = settings.first().alarmVolume
            previewPlayer.play(uri, volume = vol, startMs = startMs, endMs = endMs, loop = true) { err ->
                _audioError.value = err
            }
        }
    }

    fun pausePreview() = previewPlayer.pause()
    fun stopPreview() = previewPlayer.stop()
    fun seekPreview(targetMs: Long) = previewPlayer.seekTo(targetMs)

    fun importDirectAudio(sourceUri: Uri, displayName: String) {
        viewModelScope.launch {
            _statusBanner.value = "Importing audio…"
            val result = AudioProcessor.copyAudioIntoAppStorage(app, sourceUri, displayName)
            result.onSuccess { processed ->
                val sec = (processed.durationMs / 1_000L).coerceAtLeast(1L)
                repository.addCustomSound(
                    uri = processed.uri.toString(),
                    title = processed.displayName,
                    subtitle = "${processed.file.extension.uppercase()} · ${sec}s"
                )
                repository.setDefaultSound(processed.uri.toString(), processed.displayName)
                _statusBanner.value = "Saved \"${processed.displayName}\""
            }.onFailure { err ->
                _statusBanner.value = err.message ?: "Could not import audio file."
            }
        }
    }

    fun saveTrimmedOrConvertedMp3(sourceUri: Uri, outputName: String, startMs: Long, endMs: Long) {
        if (_audioProcessing.value) return
        viewModelScope.launch {
            _audioProcessing.value = true
            _audioProgress.value = 0f
            _audioError.value = null
            val result = AudioProcessor.extractAndEncodeToMp3(
                context = app,
                sourceUri = sourceUri,
                outputName = outputName,
                startMs = startMs,
                endMs = endMs,
                onProgress = { pct -> _audioProgress.value = pct }
            )
            result.onSuccess { processed ->
                val sec = (processed.durationMs / 1_000L).coerceAtLeast(1L)
                repository.addCustomSound(
                    uri = processed.uri.toString(),
                    title = processed.displayName,
                    subtitle = "MP3 · ${sec}s"
                )
                repository.setDefaultSound(processed.uri.toString(), processed.displayName)
                _statusBanner.value = "Saved MP3 \"${processed.displayName}\""
            }.onFailure { err ->
                _audioError.value = err.message ?: "Failed to save MP3 audio."
            }
            _audioProcessing.value = false
        }
    }

    fun setDefaultSound(sound: SoundItemEntity) {
        viewModelScope.launch {
            repository.setDefaultSound(sound.uri, sound.title)
        }
    }

    fun deleteCustomSound(sound: SoundItemEntity) {
        viewModelScope.launch {
            if (previewActiveUri.value == sound.uri) previewPlayer.stop()
            runCatching {
                val uri = Uri.parse(sound.uri)
                if (uri.scheme == "file" && uri.path != null) {
                    val file = File(uri.path!!)
                    if (file.exists() && file.absolutePath.startsWith(app.filesDir.absolutePath)) {
                        file.delete()
                    }
                }
            }
            repository.deleteSound(sound)
            if (settings.first().defaultSoundUri == sound.uri) {
                repository.setDefaultSound("", "")
            }
        }
    }

    // Clock & World Clock actions
    fun setClockFaceStyle(style: String) {
        viewModelScope.launch { repository.setClockFaceStyle(style) }
    }

    fun toggleWorldCity(cityId: String) {
        viewModelScope.launch { repository.toggleWorldCity(cityId) }
    }

    // Settings actions
    fun setLanguage(language: String) {
        viewModelScope.launch {
            repository.setLanguage(language)
            val localeTag = if (language == "my") "my" else "en"
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(localeTag))
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch { repository.setDarkMode(enabled) }
    }

    fun set24HourFormat(enabled: Boolean) {
        viewModelScope.launch { repository.set24HourFormat(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setHapticsEnabled(enabled) }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setVibrationEnabled(enabled) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setNotificationsEnabled(enabled) }
    }

    fun setAlarmVolume(volume: Float) {
        viewModelScope.launch { repository.setAlarmVolume(volume) }
    }

    override fun onCleared() {
        previewPlayer.stop()
        timerJob?.cancel()
        stopwatchJob?.cancel()
        super.onCleared()
    }
}
