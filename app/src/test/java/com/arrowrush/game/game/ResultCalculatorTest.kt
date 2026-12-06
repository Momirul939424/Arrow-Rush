package com.arrowrush.game.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ResultCalculatorTest {

    private fun stats(
        level: Int = 1,
        seconds: Int = 10,
        mistakes: Int = 0,
        hints: Int = 0,
        correct: Int = 10,
        total: Int = 10,
        bonus: Int = 0
    ) = LevelStats(level, seconds, mistakes, hints, correct, correct, total, bonus)

    @Test
    fun starRules() {
        assertEquals(3, ResultCalculator.stars(0, 0))
        assertEquals(2, ResultCalculator.stars(1, 0))
        assertEquals(2, ResultCalculator.stars(0, 2))
        assertEquals(2, ResultCalculator.stars(1, 1))
        assertEquals(1, ResultCalculator.stars(2, 1))
        assertEquals(1, ResultCalculator.stars(0, 3))
    }

    @Test
    fun masterEveryFifthLevel() {
        assertEquals("Arrow Master!", ResultCalculator.compute(stats(level = 5)).title)
        assertEquals("Arrow Master!", ResultCalculator.compute(stats(level = 10)).title)
        assertFalse(ResultCalculator.compute(stats(level = 6)).isMaster)
    }

    @Test
    fun lightningFastWhenQuickAndClean() {
        val r = ResultCalculator.compute(stats(seconds = 3))
        assertEquals(3, r.stars)
        assertEquals("Lightning Fast!", r.title)
    }

    @Test
    fun flawlessWhenSlowButClean() {
        assertEquals("Flawless!", ResultCalculator.compute(stats(seconds = 500)).title)
    }

    @Test
    fun perfectWhenOnlyHintsUsed() {
        val r = ResultCalculator.compute(stats(seconds = 500, hints = 1))
        assertEquals(2, r.stars)
        assertEquals("Perfect!", r.title)
    }

    @Test
    fun accuracyIsRounded() {
        assertEquals(97, ResultCalculator.compute(stats(correct = 29, mistakes = 1)).accuracy)
        assertEquals(100, ResultCalculator.compute(stats(correct = 10)).accuracy)
    }

    @Test
    fun scoreNeverNegative() {
        val r = ResultCalculator.compute(stats(mistakes = 2, hints = 3, correct = 1, total = 1, seconds = 999))
        assertTrue(r.score >= 0)
    }

    @Test
    fun fasterRunScoresHigher() {
        val fast = ResultCalculator.compute(stats(seconds = 3)).score
        val slow = ResultCalculator.compute(stats(seconds = 300)).score
        assertTrue(fast > slow)
    }

    @Test
    fun timeIsFormatted() {
        assertEquals("01:15", ResultCalculator.formatTime(75))
        assertEquals("00:07", ResultCalculator.formatTime(7))
    }
}
