package com.riseup.smartalarm.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.riseup.smartalarm.MainActivity
import com.riseup.smartalarm.R

object NotificationHelper {

    const val CHANNEL_ALARM_ID = "riseup_alarm_channel_v1"
    const val CHANNEL_TIMER_ID = "riseup_timer_channel_v1"
    const val CHANNEL_ROUTINE_ID = "riseup_routine_channel_v1"
    const val ALARM_NOTIFICATION_ID = 4101

    fun createChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val alarmChannel = NotificationChannel(
            CHANNEL_ALARM_ID,
            context.getString(R.string.channel_alarm_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_alarm_desc)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setBypassDnd(true)
            enableVibration(false) // Handled explicitly by AlarmForegroundService for reliable loops
            setSound(null, null)   // Handled explicitly by AlarmAudioPlayer with USAGE_ALARM
        }

        val timerChannel = NotificationChannel(
            CHANNEL_TIMER_ID,
            context.getString(R.string.channel_timer_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_timer_desc)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            enableVibration(false)
            setSound(null, null)
        }

        val routineChannel = NotificationChannel(
            CHANNEL_ROUTINE_ID,
            context.getString(R.string.channel_routine_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.channel_routine_desc)
        }

        manager.createNotificationChannel(alarmChannel)
        manager.createNotificationChannel(timerChannel)
        manager.createNotificationChannel(routineChannel)
    }

    fun buildAlarmNotification(
        context: Context,
        alarmId: Long,
        label: String,
        quoteText: String,
        snoozeMinutes: Int,
        soundUri: String,
        vibrate: Boolean
    ): Notification {
        val fullScreenIntent = Intent(context, AlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_NO_USER_ACTION or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(AlarmConstants.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmConstants.EXTRA_ALARM_LABEL, label)
            putExtra(AlarmConstants.EXTRA_QUOTE_TEXT, quoteText)
            putExtra(AlarmConstants.EXTRA_SNOOZE_MINUTES, snoozeMinutes)
            putExtra(AlarmConstants.EXTRA_SOUND_URI, soundUri)
            putExtra(AlarmConstants.EXTRA_VIBRATE, vibrate)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            alarmId.toInt(),
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmConstants.ACTION_ALARM_DISMISS
            putExtra(AlarmConstants.EXTRA_ALARM_ID, alarmId)
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
            context,
            (alarmId * 10 + 1).toInt(),
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmConstants.ACTION_ALARM_SNOOZE
            putExtra(AlarmConstants.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmConstants.EXTRA_ALARM_LABEL, label)
            putExtra(AlarmConstants.EXTRA_QUOTE_TEXT, quoteText)
            putExtra(AlarmConstants.EXTRA_SNOOZE_MINUTES, snoozeMinutes)
            putExtra(AlarmConstants.EXTRA_SOUND_URI, soundUri)
            putExtra(AlarmConstants.EXTRA_VIBRATE, vibrate)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            (alarmId * 10 + 2).toInt(),
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = label.ifBlank { context.getString(R.string.app_name) }
        val body = quoteText.ifBlank { context.getString(R.string.app_tagline) }

        return NotificationCompat.Builder(context, CHANNEL_ALARM_ID)
            .setSmallIcon(R.drawable.ic_alarm_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(fullScreenPendingIntent)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .addAction(0, context.getString(R.string.snooze), snoozePendingIntent)
            .addAction(0, context.getString(R.string.dismiss), dismissPendingIntent)
            .build()
    }

    fun buildTimerRunningNotification(
        context: Context,
        label: String,
        formattedRemaining: String
    ): Notification {
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(AlarmConstants.EXTRA_OPEN_TAB, "timer")
        }
        val openPi = PendingIntent.getActivity(
            context,
            com.riseup.smartalarm.timer.TimerConstants.TIMER_REQUEST_CODE + 1,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = Intent(context, com.riseup.smartalarm.timer.TimerReceiver::class.java).apply {
            action = com.riseup.smartalarm.timer.TimerConstants.ACTION_TIMER_STOP
        }
        val stopPi = PendingIntent.getBroadcast(
            context,
            com.riseup.smartalarm.timer.TimerConstants.TIMER_REQUEST_CODE + 2,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val title = label.ifBlank { context.getString(R.string.timer_title) }
        return NotificationCompat.Builder(context, CHANNEL_TIMER_ID)
            .setSmallIcon(R.drawable.ic_alarm_notification)
            .setContentTitle(title)
            .setContentText(formattedRemaining)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setContentIntent(openPi)
            .addAction(0, context.getString(R.string.timer_stop), stopPi)
            .build()
    }

    fun buildTimerDoneNotification(context: Context, label: String): Notification {
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(AlarmConstants.EXTRA_OPEN_TAB, "timer")
        }
        val openPi = PendingIntent.getActivity(
            context,
            com.riseup.smartalarm.timer.TimerConstants.TIMER_REQUEST_CODE + 3,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = Intent(context, com.riseup.smartalarm.timer.TimerReceiver::class.java).apply {
            action = com.riseup.smartalarm.timer.TimerConstants.ACTION_TIMER_STOP
        }
        val stopPi = PendingIntent.getBroadcast(
            context,
            com.riseup.smartalarm.timer.TimerConstants.TIMER_REQUEST_CODE + 4,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val title = label.ifBlank { context.getString(R.string.timer_title) }
        return NotificationCompat.Builder(context, CHANNEL_TIMER_ID)
            .setSmallIcon(R.drawable.ic_alarm_notification)
            .setContentTitle(title)
            .setContentText(context.getString(R.string.timer_done))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(openPi)
            .addAction(0, context.getString(R.string.timer_stop), stopPi)
            .build()
    }

    fun showRoutineReminder(context: Context, taskId: Long, title: String) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (!PermissionHelper.getStatus(context).notificationsGranted) return

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(AlarmConstants.EXTRA_OPEN_TAB, "routine")
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            5000 + taskId.toInt(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ROUTINE_ID)
            .setSmallIcon(R.drawable.ic_alarm_notification)
            .setContentTitle(context.getString(R.string.routine_title))
            .setContentText(title)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        manager.notify(5000 + taskId.toInt(), notification)
    }
}
