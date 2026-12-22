package com.riseup.smartalarm.timer

object TimerConstants {
    const val ACTION_TIMER_START_BG = "com.riseup.smartalarm.ACTION_TIMER_START_BG"
    const val ACTION_TIMER_COMPLETE = "com.riseup.smartalarm.ACTION_TIMER_COMPLETE"
    const val ACTION_TIMER_STOP = "com.riseup.smartalarm.ACTION_TIMER_STOP"
    const val ACTION_TIMER_DISMISS_BG = "com.riseup.smartalarm.ACTION_TIMER_DISMISS_BG"

    const val EXTRA_TIMER_END_EPOCH = "extra_timer_end_epoch"
    const val EXTRA_TIMER_LABEL = "extra_timer_label"
    const val EXTRA_TIMER_SOUND_ENABLED = "extra_timer_sound_enabled"
    const val EXTRA_TIMER_SOUND_URI = "extra_timer_sound_uri"
    const val EXTRA_TIMER_VIBRATE = "extra_timer_vibrate"

    const val TIMER_RUNNING_NOTIFICATION_ID = 4201
    const val TIMER_DONE_NOTIFICATION_ID = 4202
    const val TIMER_REQUEST_CODE = 420_000
}
