package com.riseup.smartalarm.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime

class AlarmScheduleCalculatorTest {

    @Test
    fun oneTimeAlarmLaterToday_schedulesSameDay() {
        val zone = ZoneId.of("Asia/Yangon")
        val now = ZonedDateTime.of(LocalDateTime.of(2026, 12, 22, 6, 0), zone)
        val trigger = AlarmScheduleCalculator.computeNextTriggerMillis(
            hour = 7,
            minute = 30,
            repeatDaysBitmask = 0,
            nowMillis = now.toInstant().toEpochMilli(),
            zoneId = zone
        )
        val result = ZonedDateTime.ofInstant(java.time.Instant.ofEpochMilli(trigger), zone)
        assertEquals(2026, result.year)
        assertEquals(12, result.monthValue)
        assertEquals(22, result.dayOfMonth)
        assertEquals(7, result.hour)
        assertEquals(30, result.minute)
    }

    @Test
    fun oneTimeAlarmAlreadyPassed_schedulesNextDay() {
        val zone = ZoneId.of("Asia/Yangon")
        val now = ZonedDateTime.of(LocalDateTime.of(2026, 12, 22, 9, 0), zone)
        val trigger = AlarmScheduleCalculator.computeNextTriggerMillis(
            hour = 7,
            minute = 30,
            repeatDaysBitmask = 0,
            nowMillis = now.toInstant().toEpochMilli(),
            zoneId = zone
        )
        val result = ZonedDateTime.ofInstant(java.time.Instant.ofEpochMilli(trigger), zone)
        assertEquals(23, result.dayOfMonth)
        assertEquals(7, result.hour)
        assertEquals(30, result.minute)
    }

    @Test
    fun repeatingWeekdaysAlarmOnSaturday_jumpsToMonday() {
        val zone = ZoneId.of("Asia/Yangon")
        // 2026-12-26 is Saturday
        val now = ZonedDateTime.of(LocalDateTime.of(2026, 12, 26, 8, 0), zone)
        assertEquals(DayOfWeek.SATURDAY, now.dayOfWeek)
        val trigger = AlarmScheduleCalculator.computeNextTriggerMillis(
            hour = 6,
            minute = 15,
            repeatDaysBitmask = AlarmScheduleCalculator.WEEKDAYS_MASK,
            nowMillis = now.toInstant().toEpochMilli(),
            zoneId = zone
        )
        val result = ZonedDateTime.ofInstant(java.time.Instant.ofEpochMilli(trigger), zone)
        assertEquals(DayOfWeek.MONDAY, result.dayOfWeek)
        assertEquals(28, result.dayOfMonth)
        assertEquals(6, result.hour)
        assertEquals(15, result.minute)
    }

    @Test
    fun dstSpringForward_staysStrictlyInFuture() {
        val zone = ZoneId.of("America/New_York")
        // 2026-03-08 clocks jump 02:00 -> 03:00
        val now = ZonedDateTime.of(LocalDateTime.of(2026, 3, 8, 1, 30), zone)
        val trigger = AlarmScheduleCalculator.computeNextTriggerMillis(
            hour = 2,
            minute = 30,
            repeatDaysBitmask = 0,
            nowMillis = now.toInstant().toEpochMilli(),
            zoneId = zone
        )
        assertTrue(trigger > now.toInstant().toEpochMilli())
    }

    @Test
    fun snoozeAddsRequestedMinutes() {
        val now = 1_700_000_000_000L
        val snoozed = AlarmScheduleCalculator.computeSnoozeTriggerMillis(now, 9)
        assertEquals(now + 9 * 60_000L, snoozed)
    }
}
