package com.riseup.smartalarm.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.riseup.smartalarm.RiseUpApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class RoutineReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != AlarmConstants.ACTION_ROUTINE_REMINDER) return
        val taskId = intent.getLongExtra(AlarmConstants.EXTRA_ROUTINE_TASK_ID, -1L)
        val title = intent.getStringExtra(AlarmConstants.EXTRA_ROUTINE_TASK_TITLE).orEmpty()
        if (taskId <= 0L || title.isBlank()) return

        NotificationHelper.showRoutineReminder(context, taskId, title)

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                val app = context.applicationContext as RiseUpApplication
                val task = app.repository.getTaskById(taskId)
                if (task != null && task.reminderEnabled) {
                    AlarmScheduler(context).scheduleRoutineReminder(task)
                }
            }
            pendingResult.finish()
        }
    }
}
