package com.arrowrush.game.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TimeUtilTest {

    @Test
    fun formatsDaysHours() {
        val ms = 2 * 86_400_000L + 14 * 3_600_000L + 5 * 60_000L
        assertEquals("2d 14h", TimeUtil.formatCountdown(ms))
    }

    @Test
    fun formatsHoursMinutes() {
        assertEquals("3h 7m", TimeUtil.formatCountdown(3 * 3_600_000L + 7 * 60_000L))
    }

    @Test
    fun formatsMinutesOnly() {
        assertEquals("5m", TimeUtil.formatCountdown(5 * 60_000L))
    }

    @Test
    fun negativeIsZero() {
        assertEquals("0m", TimeUtil.formatCountdown(-5L))
    }

    @Test
    fun weekEndIsWithinSevenDays() {
        val ms = TimeUtil.millisUntilWeekEnd()
        assertTrue(ms > 0L)
        assertTrue(ms <= 7 * 86_400_000L + 3_600_000L)
    }
}
