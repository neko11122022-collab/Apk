package com.riseup.smartalarm.domain

import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object TimeFormatting {

    private val FORMAT_24H = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
    private val FORMAT_24H_SEC = DateTimeFormatter.ofPattern("HH:mm:ss", Locale.US)
    private val FORMAT_12H = DateTimeFormatter.ofPattern("h:mm", Locale.US)
    private val FORMAT_12H_SEC = DateTimeFormatter.ofPattern("h:mm:ss", Locale.US)
    private val FORMAT_AMPM = DateTimeFormatter.ofPattern("a", Locale.US)
    private val DATE_EN = DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.US)
    private val DATE_MM = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US)

    fun formatClock(zdt: ZonedDateTime, is24Hour: Boolean, includeSeconds: Boolean = false): String {
        val formatter = when {
            is24Hour && includeSeconds -> FORMAT_24H_SEC
            is24Hour -> FORMAT_24H
            includeSeconds -> FORMAT_12H_SEC
            else -> FORMAT_12H
        }
        return zdt.format(formatter)
    }

    fun formatAmPm(zdt: ZonedDateTime, language: String): String {
        val raw = zdt.format(FORMAT_AMPM).uppercase(Locale.US)
        return if (language == "my") {
            if (raw == "AM") "နံနက်" else "ညနေ"
        } else raw
    }

    fun formatHourMinute(hour: Int, minute: Int, is24Hour: Boolean): Pair<String, String> {
        return if (is24Hour) {
            String.format(Locale.US, "%02d:%02d", hour, minute) to ""
        } else {
            val suffix = if (hour < 12) "AM" else "PM"
            val h12 = when {
                hour == 0 -> 12
                hour > 12 -> hour - 12
                else -> hour
            }
            String.format(Locale.US, "%d:%02d", h12, minute) to suffix
        }
    }

    fun formatDateHeading(zdt: ZonedDateTime, language: String): String {
        if (language != "my") return zdt.format(DATE_EN)
        val weekday = when (zdt.dayOfWeek) {
            DayOfWeek.MONDAY -> "တနင်္လာနေ့"
            DayOfWeek.TUESDAY -> "အင်္ဂါနေ့"
            DayOfWeek.WEDNESDAY -> "ဗုဒ္ဓဟူးနေ့"
            DayOfWeek.THURSDAY -> "ကြာသပတေးနေ့"
            DayOfWeek.FRIDAY -> "သောကြာနေ့"
            DayOfWeek.SATURDAY -> "စနေနေ့"
            DayOfWeek.SUNDAY -> "တနင်္ဂနွေနေ့"
        }
        return "$weekday · ${zdt.format(DATE_MM)}"
    }

    fun formatShortDay(dayOfWeek: DayOfWeek, language: String): String {
        return if (language == "my") {
            when (dayOfWeek) {
                DayOfWeek.MONDAY -> "လာ"
                DayOfWeek.TUESDAY -> "ဂါ"
                DayOfWeek.WEDNESDAY -> "ဟူး"
                DayOfWeek.THURSDAY -> "တေး"
                DayOfWeek.FRIDAY -> "ကြာ"
                DayOfWeek.SATURDAY -> "နေ"
                DayOfWeek.SUNDAY -> "နွေ"
            }
        } else {
            when (dayOfWeek) {
                DayOfWeek.MONDAY -> "M"
                DayOfWeek.TUESDAY -> "T"
                DayOfWeek.WEDNESDAY -> "W"
                DayOfWeek.THURSDAY -> "T"
                DayOfWeek.FRIDAY -> "F"
                DayOfWeek.SATURDAY -> "S"
                DayOfWeek.SUNDAY -> "S"
            }
        }
    }

    fun formatRepeatSummary(mask: Int, language: String): String {
        return when (mask) {
            0 -> if (language == "my") "တစ်ကြိမ်သာ" else "Once"
            AlarmScheduleCalculator.EVERY_DAY_MASK -> if (language == "my") "နေ့တိုင်း" else "Every day"
            AlarmScheduleCalculator.WEEKDAYS_MASK -> if (language == "my") "ရုံးဖွင့်ရက်များ" else "Weekdays"
            AlarmScheduleCalculator.WEEKENDS_MASK -> if (language == "my") "ရုံးပိတ်ရက်များ" else "Weekends"
            else -> AlarmScheduleCalculator.selectedDays(mask)
                .joinToString(" · ") { day ->
                    if (language == "my") formatShortDay(day, "my")
                    else day.name.take(3).lowercase(Locale.US).replaceFirstChar { it.uppercase() }
                }
        }
    }

    fun formatCountdown(duration: Duration, language: String): String {
        val totalMinutes = duration.toMinutes().coerceAtLeast(0L)
        val days = totalMinutes / (24 * 60)
        val hours = (totalMinutes % (24 * 60)) / 60
        val minutes = totalMinutes % 60

        return if (language == "my") {
            when {
                days > 0 -> "${days} ရက် ${hours} နာရီ အကြာ"
                hours > 0 -> "${hours} နာရီ ${minutes} မိနစ် အကြာ"
                minutes > 0 -> "${minutes} မိနစ် အကြာ"
                else -> "၁ မိနစ်အတွင်း"
            }
        } else {
            when {
                days > 0 -> "In ${days}d ${hours}h"
                hours > 0 -> "In ${hours}h ${minutes}m"
                minutes > 0 -> "In ${minutes}m"
                else -> "Less than 1m"
            }
        }
    }

    fun formatOffsetLabel(zoneId: ZoneId, instant: Instant = Instant.now()): String {
        val offset = zoneId.rules.getOffset(instant)
        val totalSeconds = offset.totalSeconds
        if (totalSeconds == 0) return "UTC+0"
        val sign = if (totalSeconds > 0) "+" else "-"
        val absSeconds = kotlin.math.abs(totalSeconds)
        val hours = absSeconds / 3600
        val minutes = (absSeconds % 3600) / 60
        return if (minutes == 0) "UTC$sign$hours" else "UTC$sign$hours:${String.format(Locale.US, "%02d", minutes)}"
    }

    fun formatZoneDiffFromDevice(targetZone: ZoneId, deviceZone: ZoneId, instant: Instant = Instant.now()): String {
        val targetOffset = targetZone.rules.getOffset(instant).totalSeconds
        val deviceOffset = deviceZone.rules.getOffset(instant).totalSeconds
        val diffMinutes = (targetOffset - deviceOffset) / 60
        if (diffMinutes == 0) return "Same time"
        val sign = if (diffMinutes > 0) "+" else "-"
        val absMin = kotlin.math.abs(diffMinutes)
        val hours = absMin / 60
        val mins = absMin % 60
        return if (mins == 0) "${sign}${hours}h" else "${sign}${hours}h ${mins}m"
    }
}
