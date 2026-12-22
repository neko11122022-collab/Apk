package com.riseup.smartalarm.data.repository

import com.riseup.smartalarm.data.local.RiseUpDatabase
import com.riseup.smartalarm.data.local.entity.AlarmEntity
import com.riseup.smartalarm.data.local.entity.MotivationQuoteEntity
import com.riseup.smartalarm.data.local.entity.RoutineCompletionEntity
import com.riseup.smartalarm.data.local.entity.RoutineTaskEntity
import com.riseup.smartalarm.data.local.entity.SoundItemEntity
import com.riseup.smartalarm.data.preferences.SettingsDataStore
import com.riseup.smartalarm.data.preferences.UserSettings
import com.riseup.smartalarm.domain.AlarmScheduleCalculator
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.ZoneId

class RiseUpRepository(
    private val database: RiseUpDatabase,
    private val settingsDataStore: SettingsDataStore
) {
    private val alarmDao = database.alarmDao()
    private val motivationDao = database.motivationDao()
    private val routineDao = database.routineDao()
    private val soundDao = database.soundDao()

    val settings: Flow<UserSettings> = settingsDataStore.settingsFlow
    val alarms: Flow<List<AlarmEntity>> = alarmDao.observeAll()
    val quotes: Flow<List<MotivationQuoteEntity>> = motivationDao.observeAll()
    val routineTasks: Flow<List<RoutineTaskEntity>> = routineDao.observeTasks()
    val sounds: Flow<List<SoundItemEntity>> = soundDao.observeAll()

    fun observeCompletedTaskIds(dateIso: String = LocalDate.now().toString()): Flow<List<Long>> =
        routineDao.observeCompletedTaskIdsForDate(dateIso)

    suspend fun ensureSeeded() {
        soundDao.deleteLegacyBuiltInSounds()
        if (motivationDao.count() == 0) {
            motivationDao.insertAll(DefaultSeeds.motivationQuotes)
        }
        if (routineDao.taskCount() == 0) {
            routineDao.insertTasks(DefaultSeeds.starterRoutineTasks)
        }
    }

    // Alarms
    suspend fun getAlarmById(id: Long): AlarmEntity? = alarmDao.getById(id)
    suspend fun getEnabledAlarms(): List<AlarmEntity> = alarmDao.getEnabledAlarms()

    suspend fun saveAlarm(alarm: AlarmEntity, zoneId: ZoneId = ZoneId.systemDefault()): AlarmEntity {
        val nextTrigger = if (alarm.isEnabled) {
            AlarmScheduleCalculator.computeNextTriggerMillis(
                hour = alarm.hour,
                minute = alarm.minute,
                repeatDaysBitmask = alarm.repeatDaysBitmask,
                nowMillis = System.currentTimeMillis(),
                zoneId = zoneId
            )
        } else 0L

        val withTrigger = alarm.copy(nextTriggerMillis = nextTrigger)
        return if (withTrigger.id == 0L) {
            val newId = alarmDao.insert(withTrigger)
            withTrigger.copy(id = newId)
        } else {
            alarmDao.update(withTrigger)
            withTrigger
        }
    }

    suspend fun setAlarmEnabled(alarm: AlarmEntity, enabled: Boolean, zoneId: ZoneId = ZoneId.systemDefault()): AlarmEntity {
        val nextTrigger = if (enabled) {
            AlarmScheduleCalculator.computeNextTriggerMillis(
                hour = alarm.hour,
                minute = alarm.minute,
                repeatDaysBitmask = alarm.repeatDaysBitmask,
                nowMillis = System.currentTimeMillis(),
                zoneId = zoneId
            )
        } else 0L
        alarmDao.updateEnabledState(alarm.id, enabled, nextTrigger)
        return alarm.copy(isEnabled = enabled, nextTriggerMillis = nextTrigger)
    }

    suspend fun updateAlarmNextTrigger(id: Long, nextTriggerMillis: Long) {
        alarmDao.updateNextTrigger(id, nextTriggerMillis)
    }

    suspend fun deleteAlarm(alarm: AlarmEntity) = alarmDao.delete(alarm)

    // Motivation
    suspend fun getQuoteById(id: Long): MotivationQuoteEntity? = motivationDao.getById(id)
    suspend fun addQuote(quote: MotivationQuoteEntity): Long = motivationDao.insert(quote)
    suspend fun updateQuote(quote: MotivationQuoteEntity) = motivationDao.update(quote)
    suspend fun deleteQuote(quote: MotivationQuoteEntity) = motivationDao.delete(quote)

    // Routine
    suspend fun getTasksWithReminders(): List<RoutineTaskEntity> = routineDao.getTasksWithReminders()
    suspend fun getTaskById(id: Long): RoutineTaskEntity? = routineDao.getTaskById(id)
    suspend fun addRoutineTask(task: RoutineTaskEntity): Long = routineDao.insertTask(task)
    suspend fun updateRoutineTask(task: RoutineTaskEntity) = routineDao.updateTask(task)

    suspend fun deleteRoutineTask(task: RoutineTaskEntity) {
        routineDao.deleteCompletionsForTask(task.id)
        routineDao.deleteTask(task)
    }

    suspend fun setTaskCompleted(taskId: Long, completed: Boolean, dateIso: String = LocalDate.now().toString()) {
        if (completed) {
            routineDao.markCompleted(RoutineCompletionEntity(taskId = taskId, dateIso = dateIso))
        } else {
            routineDao.unmarkCompleted(taskId, dateIso)
        }
    }

    // Sounds (Custom user audio only)
    suspend fun addCustomSound(uri: String, title: String, subtitle: String = "Custom audio file") {
        soundDao.insert(
            SoundItemEntity(
                uri = uri,
                title = title,
                subtitle = subtitle,
                isBuiltIn = false
            )
        )
    }

    suspend fun deleteSound(sound: SoundItemEntity) {
        if (!sound.isBuiltIn) {
            soundDao.delete(sound)
        }
    }

    // Settings
    suspend fun setLanguage(language: String) = settingsDataStore.setLanguage(language)
    suspend fun setDarkMode(enabled: Boolean) = settingsDataStore.setDarkMode(enabled)
    suspend fun set24HourFormat(enabled: Boolean) = settingsDataStore.set24HourFormat(enabled)
    suspend fun setVibrationEnabled(enabled: Boolean) = settingsDataStore.setVibrationEnabled(enabled)
    suspend fun setHapticsEnabled(enabled: Boolean) = settingsDataStore.setHapticsEnabled(enabled)
    suspend fun setNotificationsEnabled(enabled: Boolean) = settingsDataStore.setNotificationsEnabled(enabled)
    suspend fun setAlarmVolume(volume: Float) = settingsDataStore.setAlarmVolume(volume)
    suspend fun setDefaultSnoozeMinutes(minutes: Int) = settingsDataStore.setDefaultSnoozeMinutes(minutes)
    suspend fun setDefaultSound(uri: String, name: String) = settingsDataStore.setDefaultSound(uri, name)
    suspend fun setClockFaceStyle(style: String) = settingsDataStore.setClockFaceStyle(style)
    suspend fun toggleWorldCity(cityId: String) = settingsDataStore.toggleWorldCity(cityId)

    // Timer persistence
    suspend fun saveTimerState(
        endEpochMillis: Long,
        remainingMillis: Long,
        totalMillis: Long,
        label: String,
        isRunning: Boolean,
        soundEnabled: Boolean,
        vibrateEnabled: Boolean
    ) = settingsDataStore.saveTimerState(
        endEpochMillis = endEpochMillis,
        remainingMillis = remainingMillis,
        totalMillis = totalMillis,
        label = label,
        isRunning = isRunning,
        soundEnabled = soundEnabled,
        vibrateEnabled = vibrateEnabled
    )

    suspend fun clearTimerState() = settingsDataStore.clearTimerState()
}
