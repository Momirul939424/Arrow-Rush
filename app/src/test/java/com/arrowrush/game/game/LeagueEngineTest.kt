package com.arrowrush.game.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LeagueEngineTest {

    @Test
    fun boardHasThirtySortedEntriesWithOnePlayer() {
        val b = LeagueEngine.buildBoard(2900, 0, 0.5, "Me", 2, 1500)
        assertEquals(LeagueEngine.BOARD_SIZE, b.size)
        assertEquals(1, b.count { it.isPlayer })
        for (i in 1 until b.size) assertTrue(b[i - 1].score >= b[i].score)
    }

    @Test
    fun boardIsDeterministic() {
        val a = LeagueEngine.buildBoard(2900, 1, 0.3, "Me", 0, 100)
        val b = LeagueEngine.buildBoard(2900, 1, 0.3, "Me", 0, 100)
        for (i in a.indices) {
            assertEquals(a[i].name, b[i].name)
            assertEquals(a[i].score, b[i].score)
        }
    }

    @Test
    fun namesAreUnique() {
        val b = LeagueEngine.buildBoard(2900, 2, 1.0, "Me", 0, 0)
        assertEquals(b.size, b.map { it.name }.toSet().size)
    }

    @Test
    fun huge_score_ranks_first_and_zero_ranks_last() {
        val top = LeagueEngine.buildBoard(2900, 0, 1.0, "Me", 0, 1_000_000)
        assertEquals(1, LeagueEngine.rankOf(top))
        val last = LeagueEngine.buildBoard(2900, 0, 1.0, "Me", 0, 0)
        assertEquals(LeagueEngine.BOARD_SIZE, LeagueEngine.rankOf(last))
    }

    @Test
    fun outcomeThresholds() {
        assertEquals(1, LeagueEngine.weekOutcome(1))
        assertEquals(1, LeagueEngine.weekOutcome(10))
        assertEquals(0, LeagueEngine.weekOutcome(11))
        assertEquals(0, LeagueEngine.weekOutcome(25))
        assertEquals(-1, LeagueEngine.weekOutcome(26))
        assertEquals(-1, LeagueEngine.weekOutcome(30))
    }

    @Test
    fun firstRunOnlyStartsTheWeek() {
        val s = LeagueState()
        LeagueEngine.rollover(s, 2900, "Me", 0)
        assertEquals(2900, s.weekId)
        assertNull(s.message)
    }

    @Test
    fun sameWeekChangesNothing() {
        val s = LeagueState()
        s.weekId = 2900
        s.weekScore = 500
        LeagueEngine.rollover(s, 2900, "Me", 0)
        assertEquals(500, s.weekScore)
        assertNull(s.message)
    }

    @Test
    fun goodWeekPromotes() {
        val s = LeagueState()
        s.weekId = 2900
        s.weekScore = 1_000_000
        LeagueEngine.rollover(s, 2901, "Me", 0)
        assertEquals(1, s.tier)
        assertEquals(0, s.weekScore)
        assertEquals(2901, s.weekId)
        assertNotNull(s.message)
    }

    @Test
    fun emptyWeekDemotes() {
        val s = LeagueState()
        s.tier = 1
        s.weekId = 2900
        s.weekScore = 0
        LeagueEngine.rollover(s, 2901, "Me", 0)
        assertEquals(0, s.tier)
        assertNotNull(s.message)
    }

    @Test
    fun tiersStayInRange() {
        val gold = LeagueState()
        gold.tier = 2
        gold.weekId = 2900
        gold.weekScore = 1_000_000
        LeagueEngine.rollover(gold, 2901, "Me", 0)
        assertEquals(2, gold.tier)

        val bronze = LeagueState()
        bronze.weekId = 2900
        LeagueEngine.rollover(bronze, 2901, "Me", 0)
        assertEquals(0, bronze.tier)
    }
}
