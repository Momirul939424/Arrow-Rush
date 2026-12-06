package com.arrowrush.game.util

import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TimeUtilTest {

    private fun ms(y: Int, m: Int, d: Int, h: Int): Long {
        val c = Calendar.getInstance()
        c.set(y, m, d, h, 0, 0)
        return c.timeInMillis
    }

    @Test
    fun formatsDaysHours() {
        val v = 2 * 86_400_000L + 14 * 3_600_000L + 5 * 60_000L
        assertEquals("2d 14h", TimeUtil.formatCountdown(v))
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
        val v = TimeUtil.millisUntilWeekEnd()
        assertTrue(v > 0L)
        assertTrue(v <= 7 * 86_400_000L + 3_600_000L)
    }

    @Test
    fun dayIdFormat() {
        assertEquals(2026340, TimeUtil.dayId(ms(2026, Calendar.DECEMBER, 6, 12)))
    }

    @Test
    fun weekIdChangesOnMonday() {
        val monday = TimeUtil.weekId(ms(2026, Calendar.DECEMBER, 7, 1))
        val sunday = TimeUtil.weekId(ms(2026, Calendar.DECEMBER, 13, 23))
        val nextMonday = TimeUtil.weekId(ms(2026, Calendar.DECEMBER, 14, 1))
        assertEquals(monday, sunday)
        assertEquals(sunday + 1, nextMonday)
    }

    @Test
    fun weekStartIsNotInTheFuture() {
        val now = System.currentTimeMillis()
        val start = TimeUtil.weekStartMs(now)
        assertTrue(start <= now)
        assertTrue(now - start < 7 * 86_400_000L + 3_600_000L)
    }
}
