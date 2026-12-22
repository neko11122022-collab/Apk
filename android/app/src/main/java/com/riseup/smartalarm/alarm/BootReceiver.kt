package com.riseup.smartalarm.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.riseup.smartalarm.RiseUpApplication
import com.riseup.smartalarm.domain.AlarmScheduleCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.ZoneId

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val validActions = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            "android.intent.action.QUICKBOOT_POWERON",
            "com.htc.intent.action.QUICKBOOT_POWERON"
        )
        if (action !in validActions) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                rescheduleAll(context)
            }
            pendingResult.finish()
        }
    }

    companion object {
        suspend fun rescheduleAll(context: Context) {
            val app = context.applicationContext as RiseUpApplication
            val scheduler = AlarmScheduler(context)
            val now = System.currentTimeMillis()
            val zone = ZoneId.systemDefault()

            val enabledAlarms = app.repository.getEnabledAlarms()
            for (alarm in enabledAlarms) {
                val nextTrigger = AlarmScheduleCalculator.computeNextTriggerMillis(
                    hour = alarm.hour,
                    minute = alarm.minute,
                    repeatDaysBitmask = alarm.repeatDaysBitmask,
                    nowMillis = now,
                    zoneId = zone
                )
                app.repository.updateAlarmNextTrigger(alarm.id, nextTrigger)
                scheduler.scheduleAlarm(alarm.copy(nextTriggerMillis = nextTrigger), nextTrigger)
            }

            val routineReminders = app.repository.getTasksWithReminders()
            for (task in routineReminders) {
                scheduler.scheduleRoutineReminder(task)
            }

            // Restore active countdown timer if still pending after reboot
            val settings = app.repository.settings.first()
            if (settings.timerIsRunning && settings.timerEndEpochMillis > now) {
                scheduler.scheduleTimerCompletion(
                    endEpochMillis = settings.timerEndEpochMillis,
                    label = settings.timerLabel,
                    soundEnabled = settings.timerSoundEnabled,
                    soundUri = settings.defaultSoundUri,
                    vibrate = settings.timerVibrateEnabled
                )
            } else if (settings.timerIsRunning && settings.timerEndEpochMillis <= now) {
                app.repository.clearTimerState()
            }
        }
    }
}
