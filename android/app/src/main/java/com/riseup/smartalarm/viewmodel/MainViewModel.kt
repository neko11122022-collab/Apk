package com.riseup.smartalarm.viewmodel

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.riseup.smartalarm.RiseUpApplication
import com.riseup.smartalarm.alarm.AlarmAudioPlayer
import com.riseup.smartalarm.alarm.PermissionHelper
import com.riseup.smartalarm.alarm.PermissionStatus
import com.riseup.smartalarm.alarm.ScheduleOutcome
import com.riseup.smartalarm.data.local.entity.AlarmEntity
import com.riseup.smartalarm.data.local.entity.MotivationQuoteEntity
import com.riseup.smartalarm.data.local.entity.RoutineTaskEntity
import com.riseup.smartalarm.data.local.entity.SoundItemEntity
import com.riseup.smartalarm.data.preferences.UserSettings
import com.riseup.smartalarm.ui.navigation.RiseUpOverlay
import com.riseup.smartalarm.ui.navigation.RiseUpTab
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as RiseUpApplication
    private val repository = app.repository
    private val scheduler = app.alarmScheduler
    private val audioPlayer = AlarmAudioPlayer(application)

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

    private val _currentTab = MutableStateFlow(RiseUpTab.CLOCK)
    val currentTab: StateFlow<RiseUpTab> = _currentTab.asStateFlow()

    private val _overlay = MutableStateFlow(RiseUpOverlay.NONE)
    val overlay: StateFlow<RiseUpOverlay> = _overlay.asStateFlow()

    private val _previewingUri = MutableStateFlow<String?>(null)
    val previewingUri: StateFlow<String?> = _previewingUri.asStateFlow()

    private val _permissionStatus = MutableStateFlow(PermissionHelper.getStatus(application))
    val permissionStatus: StateFlow<PermissionStatus> = _permissionStatus.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    fun selectTab(tab: RiseUpTab) {
        _overlay.value = RiseUpOverlay.NONE
        _currentTab.value = tab
    }

    fun openOverlay(target: RiseUpOverlay) {
        _overlay.value = target
    }

    fun closeOverlay() {
        _overlay.value = RiseUpOverlay.NONE
    }

    fun refreshPermissions() {
        _permissionStatus.value = PermissionHelper.getStatus(app)
    }

    fun clearBanner() {
        _statusBanner.value = null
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

    fun updateRoutineTask(task: RoutineTaskEntity) {
        viewModelScope.launch {
            repository.updateRoutineTask(task)
            scheduler.scheduleRoutineReminder(task)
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

    // Sound library actions
    fun togglePreviewSound(uri: String) {
        if (_previewingUri.value == uri) {
            stopSoundPreview()
            return
        }
        viewModelScope.launch {
            val vol = settings.first().alarmVolume
            _previewingUri.value = uri
            audioPlayer.play(uri, volume = vol, loop = false)
            delay(5_000L)
            if (_previewingUri.value == uri) {
                stopSoundPreview()
            }
        }
    }

    fun stopSoundPreview() {
        audioPlayer.stop()
        _previewingUri.value = null
    }

    fun testVibration() {
        viewModelScope.launch {
            audioPlayer.startVibration(loop = false)
            delay(1_500L)
            audioPlayer.stopVibration()
        }
    }

    fun setDefaultSound(sound: SoundItemEntity) {
        viewModelScope.launch {
            repository.setDefaultSound(sound.uri, sound.title)
        }
    }

    fun addImportedSound(uri: String, title: String) {
        viewModelScope.launch {
            repository.addImportedSound(uri, title)
            repository.setDefaultSound(uri, title)
        }
    }

    fun deleteImportedSound(sound: SoundItemEntity) {
        viewModelScope.launch {
            if (_previewingUri.value == sound.uri) stopSoundPreview()
            repository.deleteSound(sound)
        }
    }

    // World Clock actions
    fun toggleWorldCity(cityId: String) {
        viewModelScope.launch {
            repository.toggleWorldCity(cityId)
        }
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
        audioPlayer.stop()
        super.onCleared()
    }
}
