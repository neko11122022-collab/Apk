package com.riseup.smartalarm.domain

import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Pure scheduling math decoupled from Android framework APIs so it can be unit tested
 * with deterministic clocks and arbitrary time zones (including DST transitions).
 */
object AlarmScheduleCalculator {

    val MYANMAR_ZONE: ZoneId = ZoneId.of("Asia/Yangon")

    /**
     * Bitmask representation for repeating weekdays:
     * Monday = bit 0 (1), Tuesday = bit 1 (2), ... Sunday = bit 6 (64).
     */
    fun dayBit(dayOfWeek: DayOfWeek): Int = 1 shl (dayOfWeek.value - 1)

    fun isDaySelected(repeatDaysBitmask: Int, dayOfWeek: DayOfWeek): Boolean =
        (repeatDaysBitmask and dayBit(dayOfWeek)) != 0

    fun toggleDay(repeatDaysBitmask: Int, dayOfWeek: DayOfWeek): Int =
        repeatDaysBitmask xor dayBit(dayOfWeek)

    fun selectedDays(repeatDaysBitmask: Int): List<DayOfWeek> =
        DayOfWeek.entries.filter { isDaySelected(repeatDaysBitmask, it) }

    const val WEEKDAYS_MASK: Int = (1 shl 0) or (1 shl 1) or (1 shl 2) or (1 shl 3) or (1 shl 4)
    const val WEEKENDS_MASK: Int = (1 shl 5) or (1 shl 6)
    const val EVERY_DAY_MASK: Int = WEEKDAYS_MASK or WEEKENDS_MASK

    /**
     * Calculates the next trigger epoch millis strictly after [nowMillis].
     * Uses [ZoneId.of(timeZoneId)] fallback to [fallbackZone] so DST gaps/overlaps
     * are resolved cleanly by `ZonedDateTime.of(date, time, zone)`.
     */
    fun computeNextTriggerMillis(
        hour: Int,
        minute: Int,
        repeatDaysBitmask: Int,
        nowMillis: Long,
        zoneId: ZoneId
    ): Long {
        require(hour in 0..23) { "Hour must be 0..23, got $hour" }
        require(minute in 0..59) { "Minute must be 0..59, got $minute" }

        val nowZdt = Instant.ofEpochMilli(nowMillis).atZone(zoneId)
        val alarmTime = LocalTime.of(hour, minute)

        if (repeatDaysBitmask == 0) {
            val todayCandidate = ZonedDateTime.of(nowZdt.toLocalDate(), alarmTime, zoneId)
            val resolved = if (todayCandidate.toInstant().toEpochMilli() > nowMillis) {
                todayCandidate
            } else {
                ZonedDateTime.of(nowZdt.toLocalDate().plusDays(1), alarmTime, zoneId)
            }
            return resolved.toInstant().toEpochMilli()
        }

        // Search today + next 7 days to always match the earliest selected weekday.
        for (offset in 0..7) {
            val candidateDate: LocalDate = nowZdt.toLocalDate().plusDays(offset.toLong())
            if (isDaySelected(repeatDaysBitmask, candidateDate.dayOfWeek)) {
                val candidate = ZonedDateTime.of(candidateDate, alarmTime, zoneId)
                val millis = candidate.toInstant().toEpochMilli()
                if (millis > nowMillis) {
                    return millis
                }
            }
        }

        // Defensive fallback (unreachable for valid non-zero mask)
        return ZonedDateTime.of(nowZdt.toLocalDate().plusDays(1), alarmTime, zoneId)
            .toInstant()
            .toEpochMilli()
    }

    fun computeSnoozeTriggerMillis(nowMillis: Long, snoozeMinutes: Int): Long {
        val safeMinutes = snoozeMinutes.coerceIn(1, 60)
        return Instant.ofEpochMilli(nowMillis)
            .plus(Duration.ofMinutes(safeMinutes.toLong()))
            .toEpochMilli()
    }

    fun computeDurationUntil(triggerMillis: Long, nowMillis: Long): Duration {
        val delta = (triggerMillis - nowMillis).coerceAtLeast(0L)
        return Duration.ofMillis(delta)
    }

    fun computeNextRoutineReminderMillis(
        hour: Int,
        minute: Int,
        nowMillis: Long,
        zoneId: ZoneId
    ): Long = computeNextTriggerMillis(hour, minute, EVERY_DAY_MASK, nowMillis, zoneId)
}
