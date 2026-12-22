package com.riseup.smartalarm.alarm

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import com.riseup.smartalarm.RiseUpApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AlarmForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var audioPlayer: AlarmAudioPlayer
    private var wakeLock: PowerManager.WakeLock? = null
    private var autoStopJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        audioPlayer = AlarmAudioPlayer(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: AlarmConstants.ACTION_ALARM_TRIGGER
        when (action) {
            AlarmConstants.ACTION_ALARM_DISMISS -> {
                stopAlarmAndSelf()
                return START_NOT_STICKY
            }
            AlarmConstants.ACTION_ALARM_SNOOZE -> {
                val alarmId = intent?.getLongExtra(AlarmConstants.EXTRA_ALARM_ID, -1L) ?: -1L
                val label = intent?.getStringExtra(AlarmConstants.EXTRA_ALARM_LABEL).orEmpty()
                val soundUri = intent?.getStringExtra(AlarmConstants.EXTRA_SOUND_URI) ?: "builtin://horizon_pulse"
                val vibrate = intent?.getBooleanExtra(AlarmConstants.EXTRA_VIBRATE, true) ?: true
                val snoozeMin = intent?.getIntExtra(AlarmConstants.EXTRA_SNOOZE_MINUTES, 9) ?: 9
                if (alarmId > 0L) {
                    AlarmScheduler(this).scheduleSnooze(alarmId, label, soundUri, vibrate, snoozeMin)
                }
                stopAlarmAndSelf()
                return START_NOT_STICKY
            }
        }

        val alarmId = intent?.getLongExtra(AlarmConstants.EXTRA_ALARM_ID, -1L) ?: -1L
        val label = intent?.getStringExtra(AlarmConstants.EXTRA_ALARM_LABEL).orEmpty()
        val initialQuote = intent?.getStringExtra(AlarmConstants.EXTRA_QUOTE_TEXT).orEmpty()
        val soundUri = intent?.getStringExtra(AlarmConstants.EXTRA_SOUND_URI) ?: "builtin://horizon_pulse"
        val alarmVibrate = intent?.getBooleanExtra(AlarmConstants.EXTRA_VIBRATE, true) ?: true
        val snoozeMinutes = intent?.getIntExtra(AlarmConstants.EXTRA_SNOOZE_MINUTES, 9) ?: 9

        acquireWakeLock()

        val initialNotification = NotificationHelper.buildAlarmNotification(
            context = this,
            alarmId = alarmId,
            label = label,
            quoteText = initialQuote,
            snoozeMinutes = snoozeMinutes,
            soundUri = soundUri,
            vibrate = alarmVibrate
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NotificationHelper.ALARM_NOTIFICATION_ID,
                initialNotification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NotificationHelper.ALARM_NOTIFICATION_ID, initialNotification)
        }

        serviceScope.launch {
            val app = application as RiseUpApplication
            val settings = app.repository.settings.first()
            val resolvedQuote = if (initialQuote.isNotBlank()) {
                initialQuote
            } else {
                val alarm = if (alarmId > 0L) app.repository.getAlarmById(alarmId) else null
                val linkedQuote = alarm?.motivationQuoteId?.let { app.repository.getQuoteById(it) }
                linkedQuote?.text ?: if (settings.language == "my") {
                    "မနက်ခင်းကို အနိုင်ယူနိုင်သူဟာ တစ်နေ့တာလုံးကို အနိုင်ယူနိုင်ပါတယ်။"
                } else {
                    "Win the first hour of the morning and you win the day."
                }
            }

            // Re-post notification with resolved motivational quote
            val updatedNotification = NotificationHelper.buildAlarmNotification(
                context = this@AlarmForegroundService,
                alarmId = alarmId,
                label = label,
                quoteText = resolvedQuote,
                snoozeMinutes = snoozeMinutes,
                soundUri = soundUri,
                vibrate = alarmVibrate && settings.vibrationEnabled
            )
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
            nm.notify(NotificationHelper.ALARM_NOTIFICATION_ID, updatedNotification)

            audioPlayer.play(soundUri = soundUri, volume = settings.alarmVolume, loop = true)
            if (alarmVibrate && settings.vibrationEnabled) {
                audioPlayer.startVibration(loop = true)
            }
        }

        // Launch full-screen activity directly as backup alongside fullScreenIntent
        runCatching {
            val activityIntent = Intent(this, AlarmActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                putExtra(AlarmConstants.EXTRA_ALARM_ID, alarmId)
                putExtra(AlarmConstants.EXTRA_ALARM_LABEL, label)
                putExtra(AlarmConstants.EXTRA_QUOTE_TEXT, initialQuote)
                putExtra(AlarmConstants.EXTRA_SNOOZE_MINUTES, snoozeMinutes)
                putExtra(AlarmConstants.EXTRA_SOUND_URI, soundUri)
                putExtra(AlarmConstants.EXTRA_VIBRATE, alarmVibrate)
            }
            startActivity(activityIntent)
        }

        // Safety auto-stop after 10 minutes to prevent battery drain if unattended
        autoStopJob?.cancel()
        autoStopJob = serviceScope.launch {
            delay(10 * 60 * 1000L)
            stopAlarmAndSelf()
        }

        return START_NOT_STICKY
    }

    private fun acquireWakeLock() {
        releaseWakeLock()
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "RISEUP:AlarmWakeLock"
        ).apply {
            setReferenceCounted(false)
            acquire(11 * 60 * 1000L)
        }
    }

    private fun releaseWakeLock() {
        wakeLock?.let {
            if (it.isHeld) runCatching { it.release() }
        }
        wakeLock = null
    }

    private fun stopAlarmAndSelf() {
        autoStopJob?.cancel()
        audioPlayer.stop()
        releaseWakeLock()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        audioPlayer.stop()
        releaseWakeLock()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
