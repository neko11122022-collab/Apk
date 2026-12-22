package com.riseup.smartalarm.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

class TimeFormattingTest {

    @Test
    fun myanmarOffsetLabel_isUtcPlus630() {
        val offset = TimeFormatting.formatOffsetLabel(
            ZoneId.of("Asia/Yangon"),
            Instant.parse("2026-12-22T00:00:00Z")
        )
        assertEquals("UTC+6:30", offset)
    }

    @Test
    fun formatHourMinute_handles12And24Hour() {
        assertEquals("00:05" to "", TimeFormatting.formatHourMinute(0, 5, is24Hour = true))
        assertEquals("12:05" to "AM", TimeFormatting.formatHourMinute(0, 5, is24Hour = false))
        assertEquals("1:30" to "PM", TimeFormatting.formatHourMinute(13, 30, is24Hour = false))
    }

    @Test
    fun formatCountdown_formatsEnglishAndMyanmar() {
        val duration = Duration.ofHours(2).plusMinutes(15)
        assertEquals("In 2h 15m", TimeFormatting.formatCountdown(duration, "en"))
        assertEquals("2 နာရီ 15 မိနစ် အကြာ", TimeFormatting.formatCountdown(duration, "my"))
    }
}
