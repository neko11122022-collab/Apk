package com.riseup.smartalarm.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StopwatchLogicTest {

    @Test
    fun formatMillis_handlesMinutesAndHours() {
        assertEquals("00:00.00", StopwatchLogic.formatMillis(0L))
        assertEquals("01:05.42", StopwatchLogic.formatMillis(65_420L))
        assertEquals("01:02:03.75", StopwatchLogic.formatMillis(3_723_750L))
    }

    @Test
    fun findBestAndSlowestLapNumbers_requiresTwoDistinctLaps() {
        val single = listOf(StopwatchLap(1, 5_000L, 5_000L))
        assertNull(StopwatchLogic.findBestAndSlowestLapNumbers(single).first)

        val multiple = listOf(
            StopwatchLap(1, 12_000L, 12_000L),
            StopwatchLap(2, 9_500L, 21_500L),
            StopwatchLap(3, 15_200L, 36_700L)
        )
        assertEquals(2 to 3, StopwatchLogic.findBestAndSlowestLapNumbers(multiple))
    }
}
