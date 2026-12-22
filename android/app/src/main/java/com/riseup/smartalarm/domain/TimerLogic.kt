package com.riseup.smartalarm.domain

import java.util.Locale

object TimerLogic {

    fun hmsToMillis(hours: Int, minutes: Int, seconds: Int): Long {
        val h = hours.coerceIn(0, 23).toLong()
        val m = minutes.coerceIn(0, 59).toLong()
        val s = seconds.coerceIn(0, 59).toLong()
        return (h * 3600L + m * 60L + s) * 1000L
    }

    fun formatCountdown(millis: Long): String {
        val totalSeconds = ((millis.coerceAtLeast(0L) + 999L) / 1000L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0) {
            String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun computeProgress(remainingMillis: Long, totalMillis: Long): Float {
        if (totalMillis <= 0L) return 0f
        return (remainingMillis.toFloat() / totalMillis.toFloat()).coerceIn(0f, 1f)
    }
}
