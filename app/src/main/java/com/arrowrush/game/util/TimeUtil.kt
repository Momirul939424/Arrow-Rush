package com.arrowrush.game.util

import java.util.Calendar

object TimeUtil {

    /** Milliseconds until the next Monday 00:00 (local time): the end of the league week. */
    fun millisUntilWeekEnd(nowMs: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = nowMs
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        var days = (Calendar.MONDAY - dow + 7) % 7
        if (days == 0) days = 7
        cal.add(Calendar.DAY_OF_YEAR, days)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis - nowMs
    }

    /** Monday 00:00 (local time) of the week that contains [nowMs]. */
    fun weekStartMs(nowMs: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance()
        cal.firstDayOfWeek = Calendar.MONDAY
        cal.timeInMillis = nowMs
        cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    /** Number that changes every Monday (stable for the whole week). */
    fun weekId(nowMs: Long = System.currentTimeMillis()): Int =
        (weekStartMs(nowMs) / 86_400_000L / 7L).toInt()

    /** year * 1000 + day of year, e.g. 2026340 for 6 Dec 2026. */
    fun dayId(nowMs: Long = System.currentTimeMillis()): Int {
        val cal = Calendar.getInstance()
        cal.timeInMillis = nowMs
        return cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
    }

    /** "2d 14h", "3h 7m" or "5m". */
    fun formatCountdown(ms: Long): String {
        if (ms <= 0L) return "0m"
        val totalMin = ms / 60000L
        val days = totalMin / 1440L
        val hours = (totalMin % 1440L) / 60L
        val mins = totalMin % 60L
        return if (days > 0L) "${days}d ${hours}h"
        else if (hours > 0L) "${hours}h ${mins}m"
        else "${mins}m"
    }
}
