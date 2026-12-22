package com.riseup.smartalarm.timer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.riseup.smartalarm.RiseUpApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class TimerReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            TimerConstants.ACTION_TIMER_COMPLETE -> {
                val label = intent.getStringExtra(TimerConstants.EXTRA_TIMER_LABEL).orEmpty()
                val soundEnabled = intent.getBooleanExtra(TimerConstants.EXTRA_TIMER_SOUND_ENABLED, true)
                val soundUri = intent.getStringExtra(TimerConstants.EXTRA_TIMER_SOUND_URI).orEmpty()
                val vibrate = intent.getBooleanExtra(TimerConstants.EXTRA_TIMER_VIBRATE, true)

                val serviceIntent = Intent(context, TimerForegroundService::class.java).apply {
                    action = TimerConstants.ACTION_TIMER_COMPLETE
                    putExtra(TimerConstants.EXTRA_TIMER_LABEL, label)
                    putExtra(TimerConstants.EXTRA_TIMER_SOUND_ENABLED, soundEnabled)
                    putExtra(TimerConstants.EXTRA_TIMER_SOUND_URI, soundUri)
                    putExtra(TimerConstants.EXTRA_TIMER_VIBRATE, vibrate)
                }
                ContextCompat.startForegroundService(context, serviceIntent)
            }

            TimerConstants.ACTION_TIMER_STOP -> {
                val pendingResult = goAsync()
                val stopIntent = Intent(context, TimerForegroundService::class.java).apply {
                    action = TimerConstants.ACTION_TIMER_STOP
                }
                runCatching { context.startService(stopIntent) }
                CoroutineScope(Dispatchers.IO).launch {
                    runCatching {
                        val app = context.applicationContext as RiseUpApplication
                        app.repository.clearTimerState()
                    }
                    pendingResult.finish()
                }
            }
        }
    }
}
