package com.arrowrush.game.game

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyChallengeTest {

    @Test
    fun levelRangeIs20To59() {
        for (day in 2026001..2026365) {
            val l = DailyChallenge.levelFor(day)
            assertTrue(l in 20..59)
        }
    }

    @Test
    fun sameDaySameLevel() {
        val a = DailyChallenge.generate(2026340)
        val b = DailyChallenge.generate(2026340)
        assertEquals(a.arrows.size, b.arrows.size)
        for (i in a.arrows.indices) assertArrayEquals(a.arrows[i].cells, b.arrows[i].cells)
    }

    @Test
    fun differentDaysDiffer() {
        val a = DailyChallenge.generate(2026340)
        val b = DailyChallenge.generate(2026341)
        val same = a.arrows.size == b.arrows.size &&
            a.arrows.indices.all { a.arrows[it].cells.contentEquals(b.arrows[it].cells) }
        assertTrue(!same)
    }

    @Test
    fun dailyLevelsAreSolvable() {
        for (day in 2026340..2026349) {
            assertNull("Day $day", LevelValidator.validate(DailyChallenge.generate(day)))
        }
    }
}
