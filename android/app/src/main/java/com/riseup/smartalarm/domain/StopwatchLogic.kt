package com.riseup.smartalarm.domain

import java.util.Locale

data class StopwatchLap(
    val number: Int,
    val splitMillis: Long,
    val totalMillis: Long
)

object StopwatchLogic {

    fun formatMillis(millis: Long): String {
        val safe = millis.coerceAtLeast(0L)
        val totalSeconds = safe / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        val centiseconds = (safe % 1000L) / 10L
        return if (hours > 0) {
            String.format(Locale.US, "%02d:%02d:%02d.%02d", hours, minutes, seconds, centiseconds)
        } else {
            String.format(Locale.US, "%02d:%02d.%02d", minutes, seconds, centiseconds)
        }
    }

    /**
     * Returns pair of (bestLapNumber, slowestLapNumber) when there are at least 2 laps.
     */
    fun findBestAndSlowestLapNumbers(laps: List<StopwatchLap>): Pair<Int?, Int?> {
        if (laps.size < 2) return null to null
        val best = laps.minByOrNull { it.splitMillis }?.number
        val slowest = laps.maxByOrNull { it.splitMillis }?.number
        if (best == slowest) return null to null
        return best to slowest
    }
}
