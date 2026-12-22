package com.riseup.smartalarm.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class TimerLogicTest {

    @Test
    fun hmsToMillis_andFormatCountdown() {
        val millis = TimerLogic.hmsToMillis(1, 5, 30)
        assertEquals(3_930_000L, millis)
        assertEquals("01:05:30", TimerLogic.formatCountdown(millis))
        assertEquals("05:00", TimerLogic.formatCountdown(300_000L))
    }

    @Test
    fun computeProgress_clampsToUnitRange() {
        assertEquals(0.5f, TimerLogic.computeProgress(500L, 1_000L), 0.001f)
        assertEquals(0f, TimerLogic.computeProgress(100L, 0L), 0.001f)
        assertEquals(1f, TimerLogic.computeProgress(1_500L, 1_000L), 0.001f)
    }
}
