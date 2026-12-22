package com.riseup.smartalarm.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.riseup.smartalarm.RiseUpApplication
import com.riseup.smartalarm.domain.AlarmScheduleCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.ZoneId

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val alarmId = intent.getLongExtra(AlarmConstants.EXTRA_ALARM_ID, -1L)
        val label = intent.getStringExtra(AlarmConstants.EXTRA_ALARM_LABEL).orEmpty()
        val quoteText = intent.getStringExtra(AlarmConstants.EXTRA_QUOTE_TEXT).orEmpty()
        val soundUri = intent.getStringExtra(AlarmConstants.EXTRA_SOUND_URI) ?: "builtin://horizon_pulse"
        val vibrate = intent.getBooleanExtra(AlarmConstants.EXTRA_VIBRATE, true)
        val snoozeMinutes = intent.getIntExtra(AlarmConstants.EXTRA_SNOOZE_MINUTES, 9)
        val isSnooze = intent.getBooleanExtra(AlarmConstants.EXTRA_IS_SNOOZE, false)

        when (action) {
            AlarmConstants.ACTION_ALARM_DISMISS -> {
                val stopIntent = Intent(context, AlarmForegroundService::class.java).apply {
                    this.action = AlarmConstants.ACTION_ALARM_DISMISS
                }
                context.startService(stopIntent)
            }

            AlarmConstants.ACTION_ALARM_SNOOZE -> {
                val snoozeIntent = Intent(context, AlarmForegroundService::class.java).apply {
                    this.action = AlarmConstants.ACTION_ALARM_SNOOZE
                    putExtra(AlarmConstants.EXTRA_ALARM_ID, alarmId)
                    putExtra(AlarmConstants.EXTRA_ALARM_LABEL, label)
                    putExtra(AlarmConstants.EXTRA_QUOTE_TEXT, quoteText)
                    putExtra(AlarmConstants.EXTRA_SOUND_URI, soundUri)
                    putExtra(AlarmConstants.EXTRA_VIBRATE, vibrate)
                    putExtra(AlarmConstants.EXTRA_SNOOZE_MINUTES, snoozeMinutes)
                }
                context.startService(snoozeIntent)
            }

            AlarmConstants.ACTION_ALARM_TRIGGER -> {
                val serviceIntent = Intent(context, AlarmForegroundService::class.java).apply {
                    this.action = AlarmConstants.ACTION_ALARM_TRIGGER
                    putExtra(AlarmConstants.EXTRA_ALARM_ID, alarmId)
                    putExtra(AlarmConstants.EXTRA_ALARM_LABEL, label)
                    putExtra(AlarmConstants.EXTRA_QUOTE_TEXT, quoteText)
                    putExtra(AlarmConstants.EXTRA_SOUND_URI, soundUri)
                    putExtra(AlarmConstants.EXTRA_VIBRATE, vibrate)
                    putExtra(AlarmConstants.EXTRA_SNOOZE_MINUTES, snoozeMinutes)
                }
                ContextCompat.startForegroundService(context, serviceIntent)

                if (!isSnooze && alarmId > 0L) {
                    val pendingResult = goAsync()
                    CoroutineScope(Dispatchers.IO).launch {
                        runCatching {
                            val app = context.applicationContext as RiseUpApplication
                            val alarm = app.repository.getAlarmById(alarmId)
                            if (alarm != null) {
                                if (alarm.repeatDaysBitmask == 0) {
                                    app.repository.setAlarmEnabled(alarm, false)
                                } else {
                                    val nextTrigger = AlarmScheduleCalculator.computeNextTriggerMillis(
                                        hour = alarm.hour,
                                        minute = alarm.minute,
                                        repeatDaysBitmask = alarm.repeatDaysBitmask,
                                        nowMillis = System.currentTimeMillis() + 1_000L,
                                        zoneId = ZoneId.systemDefault()
                                    )
                                    val updated = alarm.copy(nextTriggerMillis = nextTrigger)
                                    app.repository.updateAlarmNextTrigger(alarm.id, nextTrigger)
                                    AlarmScheduler(context).scheduleAlarm(updated, nextTrigger)
                                }
                            }
                        }
                        pendingResult.finish()
                    }
                }
            }
        }
    }
}
