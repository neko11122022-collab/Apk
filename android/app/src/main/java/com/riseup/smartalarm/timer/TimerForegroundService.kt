package com.riseup.smartalarm.timer

import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import com.riseup.smartalarm.RiseUpApplication
import com.riseup.smartalarm.alarm.AlarmAudioPlayer
import com.riseup.smartalarm.alarm.NotificationHelper
import com.riseup.smartalarm.domain.TimerLogic
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class TimerForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var audioPlayer: AlarmAudioPlayer
    private var tickJob: Job? = null
    private var autoStopJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onCreate() {
        super.onCreate()
        audioPlayer = AlarmAudioPlayer(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            TimerConstants.ACTION_TIMER_STOP -> {
                stopAndCleanUp()
                return START_NOT_STICKY
            }

            TimerConstants.ACTION_TIMER_DISMISS_BG -> {
                // Stop ongoing status notification without clearing AlarmManager wakeup
                tickJob?.cancel()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }

            TimerConstants.ACTION_TIMER_START_BG -> {
                val endEpoch = intent.getLongExtra(TimerConstants.EXTRA_TIMER_END_EPOCH, 0L)
                val label = intent.getStringExtra(TimerConstants.EXTRA_TIMER_LABEL).orEmpty()
                if (endEpoch <= System.currentTimeMillis()) {
                    stopAndCleanUp()
                    return START_NOT_STICKY
                }
                startForegroundCompat(
                    TimerConstants.TIMER_RUNNING_NOTIFICATION_ID,
                    NotificationHelper.buildTimerRunningNotification(
                        context = this,
                        label = label,
                        formattedRemaining = TimerLogic.formatCountdown(endEpoch - System.currentTimeMillis())
                    )
                )
                tickJob?.cancel()
                tickJob = serviceScope.launch {
                    val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    while (isActive) {
                        val rem = endEpoch - System.currentTimeMillis()
                        if (rem <= 0L) break
                        nm.notify(
                            TimerConstants.TIMER_RUNNING_NOTIFICATION_ID,
                            NotificationHelper.buildTimerRunningNotification(
                                context = this@TimerForegroundService,
                                label = label,
                                formattedRemaining = TimerLogic.formatCountdown(rem)
                            )
                        )
                        delay(1_000L)
                    }
                }
                return START_NOT_STICKY
            }

            TimerConstants.ACTION_TIMER_COMPLETE -> {
                tickJob?.cancel()
                val label = intent.getStringExtra(TimerConstants.EXTRA_TIMER_LABEL).orEmpty()
                val soundEnabled = intent.getBooleanExtra(TimerConstants.EXTRA_TIMER_SOUND_ENABLED, true)
                val soundUri = intent.getStringExtra(TimerConstants.EXTRA_TIMER_SOUND_URI).orEmpty()
                val vibrate = intent.getBooleanExtra(TimerConstants.EXTRA_TIMER_VIBRATE, true)

                acquireWakeLock()
                startForegroundCompat(
                    TimerConstants.TIMER_DONE_NOTIFICATION_ID,
                    NotificationHelper.buildTimerDoneNotification(this, label)
                )

                serviceScope.launch {
                    val app = application as RiseUpApplication
                    val settings = app.repository.settings.first()
                    app.repository.clearTimerState()

                    if (soundEnabled && soundUri.isNotBlank()) {
                        audioPlayer.play(soundUri = soundUri, volume = settings.alarmVolume, loop = true)
                    }
                    if (vibrate && settings.vibrationEnabled) {
                        audioPlayer.startVibration(loop = true)
                    }
                }

                autoStopJob?.cancel()
                autoStopJob = serviceScope.launch {
                    delay(5 * 60 * 1_000L)
                    stopAndCleanUp()
                }
                return START_NOT_STICKY
            }
        }
        return START_NOT_STICKY
    }

    private fun startForegroundCompat(id: Int, notification: android.app.Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(id, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(id, notification)
        }
    }

    private fun acquireWakeLock() {
        releaseWakeLock()
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "RISEUP:TimerWakeLock").apply {
            setReferenceCounted(false)
            acquire(6 * 60 * 1_000L)
        }
    }

    private fun releaseWakeLock() {
        wakeLock?.let { if (it.isHeld) runCatching { it.release() } }
        wakeLock = null
    }

    private fun stopAndCleanUp() {
        tickJob?.cancel()
        autoStopJob?.cancel()
        audioPlayer.stop()
        releaseWakeLock()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        tickJob?.cancel()
        autoStopJob?.cancel()
        audioPlayer.stop()
        releaseWakeLock()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
