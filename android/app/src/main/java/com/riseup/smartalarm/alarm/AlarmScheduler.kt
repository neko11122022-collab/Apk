package com.riseup.smartalarm.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.riseup.smartalarm.MainActivity
import com.riseup.smartalarm.data.local.entity.AlarmEntity
import com.riseup.smartalarm.data.local.entity.RoutineTaskEntity
import com.riseup.smartalarm.domain.AlarmScheduleCalculator
import java.time.ZoneId

enum class ScheduleOutcome {
    SCHEDULED_EXACT,
    SCHEDULED_INEXACT_FALLBACK,
    CANCELLED,
    FAILED
}

class AlarmScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun scheduleAlarm(alarm: AlarmEntity, triggerMillis: Long, isSnooze: Boolean = false): ScheduleOutcome {
        if (!alarm.isEnabled && !isSnooze) {
            cancelAlarm(alarm.id)
            return ScheduleOutcome.CANCELLED
        }

        val triggerIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmConstants.ACTION_ALARM_TRIGGER
            putExtra(AlarmConstants.EXTRA_ALARM_ID, alarm.id)
            putExtra(AlarmConstants.EXTRA_ALARM_LABEL, alarm.label)
            putExtra(AlarmConstants.EXTRA_SNOOZE_MINUTES, alarm.snoozeMinutes)
            putExtra(AlarmConstants.EXTRA_SOUND_URI, alarm.soundUri)
            putExtra(AlarmConstants.EXTRA_VIBRATE, alarm.vibrate)
            putExtra(AlarmConstants.EXTRA_IS_SNOOZE, isSnooze)
        }

        val requestCode = if (isSnooze) snoozeRequestCode(alarm.id) else alarm.id.toInt()
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            triggerIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val showIntent = PendingIntent.getActivity(
            context,
            alarm.id.toInt() + 100_000,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val canScheduleExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else true

        return runCatching {
            if (canScheduleExact) {
                val info = AlarmManager.AlarmClockInfo(triggerMillis, showIntent)
                alarmManager.setAlarmClock(info, pendingIntent)
                ScheduleOutcome.SCHEDULED_EXACT
            } else {
                // Graceful fallback when Android 12+ exact alarm permission is revoked
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
                ScheduleOutcome.SCHEDULED_INEXACT_FALLBACK
            }
        }.onFailure { err ->
            Log.e(TAG, "Failed to schedule alarm ${alarm.id}", err)
        }.getOrDefault(ScheduleOutcome.FAILED)
    }

    fun scheduleSnooze(
        alarmId: Long,
        label: String,
        soundUri: String,
        vibrate: Boolean,
        snoozeMinutes: Int
    ): ScheduleOutcome {
        val triggerMillis = AlarmScheduleCalculator.computeSnoozeTriggerMillis(
            nowMillis = System.currentTimeMillis(),
            snoozeMinutes = snoozeMinutes
        )
        val temp = AlarmEntity(
            id = alarmId,
            hour = 0,
            minute = 0,
            label = label,
            isEnabled = true,
            vibrate = vibrate,
            snoozeMinutes = snoozeMinutes,
            soundUri = soundUri,
            nextTriggerMillis = triggerMillis
        )
        return scheduleAlarm(temp, triggerMillis, isSnooze = true)
    }

    fun cancelAlarm(alarmId: Long) {
        val baseIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmConstants.ACTION_ALARM_TRIGGER
        }
        val primaryPi = PendingIntent.getBroadcast(
            context,
            alarmId.toInt(),
            baseIntent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (primaryPi != null) {
            alarmManager.cancel(primaryPi)
            primaryPi.cancel()
        }

        val snoozePi = PendingIntent.getBroadcast(
            context,
            snoozeRequestCode(alarmId),
            baseIntent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (snoozePi != null) {
            alarmManager.cancel(snoozePi)
            snoozePi.cancel()
        }
    }

    fun scheduleRoutineReminder(task: RoutineTaskEntity): ScheduleOutcome {
        if (!task.reminderEnabled) {
            cancelRoutineReminder(task.id)
            return ScheduleOutcome.CANCELLED
        }
        val nextMillis = AlarmScheduleCalculator.computeNextRoutineReminderMillis(
            hour = task.reminderHour,
            minute = task.reminderMinute,
            nowMillis = System.currentTimeMillis(),
            zoneId = ZoneId.systemDefault()
        )
        val intent = Intent(context, RoutineReminderReceiver::class.java).apply {
            action = AlarmConstants.ACTION_ROUTINE_REMINDER
            putExtra(AlarmConstants.EXTRA_ROUTINE_TASK_ID, task.id)
            putExtra(AlarmConstants.EXTRA_ROUTINE_TASK_TITLE, task.title)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            routineRequestCode(task.id),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else true
        return runCatching {
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextMillis, pi)
                ScheduleOutcome.SCHEDULED_EXACT
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextMillis, pi)
                ScheduleOutcome.SCHEDULED_INEXACT_FALLBACK
            }
        }.getOrDefault(ScheduleOutcome.FAILED)
    }

    fun cancelRoutineReminder(taskId: Long) {
        val intent = Intent(context, RoutineReminderReceiver::class.java).apply {
            action = AlarmConstants.ACTION_ROUTINE_REMINDER
        }
        val pi = PendingIntent.getBroadcast(
            context,
            routineRequestCode(taskId),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }

    fun scheduleTimerCompletion(
        endEpochMillis: Long,
        label: String,
        soundEnabled: Boolean,
        soundUri: String,
        vibrate: Boolean
    ): ScheduleOutcome {
        val intent = Intent(context, com.riseup.smartalarm.timer.TimerReceiver::class.java).apply {
            action = com.riseup.smartalarm.timer.TimerConstants.ACTION_TIMER_COMPLETE
            putExtra(com.riseup.smartalarm.timer.TimerConstants.EXTRA_TIMER_LABEL, label)
            putExtra(com.riseup.smartalarm.timer.TimerConstants.EXTRA_TIMER_SOUND_ENABLED, soundEnabled)
            putExtra(com.riseup.smartalarm.timer.TimerConstants.EXTRA_TIMER_SOUND_URI, soundUri)
            putExtra(com.riseup.smartalarm.timer.TimerConstants.EXTRA_TIMER_VIBRATE, vibrate)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            com.riseup.smartalarm.timer.TimerConstants.TIMER_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else true
        return runCatching {
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endEpochMillis, pi)
                ScheduleOutcome.SCHEDULED_EXACT
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endEpochMillis, pi)
                ScheduleOutcome.SCHEDULED_INEXACT_FALLBACK
            }
        }.getOrDefault(ScheduleOutcome.FAILED)
    }

    fun cancelTimerCompletion() {
        val intent = Intent(context, com.riseup.smartalarm.timer.TimerReceiver::class.java).apply {
            action = com.riseup.smartalarm.timer.TimerConstants.ACTION_TIMER_COMPLETE
        }
        val pi = PendingIntent.getBroadcast(
            context,
            com.riseup.smartalarm.timer.TimerConstants.TIMER_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }

    private fun snoozeRequestCode(alarmId: Long): Int = 200_000 + alarmId.toInt()
    private fun routineRequestCode(taskId: Long): Int = 300_000 + taskId.toInt()

    companion object {
        private const val TAG = "RiseUpAlarmScheduler"
    }
}
