package com.arrowrush.game.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameDataJsonTest {

    @Test
    fun roundTripKeepsEverything() {
        val d = GameData()
        d.currentLevel = 17
        d.coins = 230
        d.totalScore = 98_765L
        d.levelsToday = 4
        d.levelsDay = 2026340
        d.stars[1] = 3
        d.stars[2] = 2
        d.stars[16] = 1
        d.soundOn = false
        d.musicOn = false
        d.guideline = false
        d.themeIndex = 2
        d.playerName = "Momi"
        d.avatarIndex = 5
        d.country = "India"
        d.leagueTier = 1
        d.leagueWeekId = 2900
        d.leagueWeekScore = 777
        d.leagueMessage = "Moved up!"
        d.dailyDoneDay = 2026339
        d.dailyStars = 2

        val back = GameDataJson.fromJson(GameDataJson.toJson(d))
        assertNotNull(back)
        back!!
        assertEquals(17, back.currentLevel)
        assertEquals(230, back.coins)
        assertEquals(98_765L, back.totalScore)
        assertEquals(4, back.levelsToday)
        assertEquals(2026340, back.levelsDay)
        assertEquals(3, back.stars[1])
        assertEquals(2, back.stars[2])
        assertEquals(1, back.stars[16])
        assertFalse(back.soundOn)
        assertTrue(back.vibrationOn)
        assertFalse(back.musicOn)
        assertFalse(back.guideline)
        assertEquals(2, back.themeIndex)
        assertEquals("Momi", back.playerName)
        assertEquals(5, back.avatarIndex)
        assertEquals("India", back.country)
        assertEquals(1, back.leagueTier)
        assertEquals(2900, back.leagueWeekId)
        assertEquals(777, back.leagueWeekScore)
        assertEquals("Moved up!", back.leagueMessage)
        assertEquals(2026339, back.dailyDoneDay)
        assertEquals(2, back.dailyStars)
    }

    @Test
    fun nullMessageStaysNull() {
        val d = GameData()
        val back = GameDataJson.fromJson(GameDataJson.toJson(d))
        assertNull(back!!.leagueMessage)
    }

    @Test
    fun garbageIsRejected() {
        assertNull(GameDataJson.fromJson("not json at all"))
        assertNull(GameDataJson.fromJson("{\"hello\": 1}"))
        assertNull(GameDataJson.fromJson(""))
    }

    @Test
    fun badValuesAreClamped() {
        val text = "{\"currentLevel\": -5, \"coins\": -10, \"settings\": {\"theme\": 99}, " +
            "\"profile\": {\"name\": \"   \", \"avatar\": 50}, \"league\": {\"tier\": 9}, " +
            "\"stars\": {\"3\": 9, \"x\": 1}}"
        val d = GameDataJson.fromJson(text)!!
        assertEquals(1, d.currentLevel)
        assertEquals(0, d.coins)
        assertEquals(3, d.themeIndex)
        assertEquals("Player", d.playerName)
        assertEquals(7, d.avatarIndex)
        assertEquals(2, d.leagueTier)
        assertEquals(3, d.stars[3])
        assertEquals(1, d.stars.size)
    }

    @Test
    fun captureAndApplyWorkOnLiveState() {
        SessionState.currentLevel = 9
        SessionState.coins = 50
        SessionState.levelStars[4] = 3
        Settings.playerName = "Tester"
        Settings.themeIndex = 1
        val snap = GameData.capture()

        SessionState.currentLevel = 1
        SessionState.coins = 0
        SessionState.levelStars.clear()
        Settings.playerName = "Player"
        Settings.themeIndex = 0

        GameData.apply(snap)
        assertEquals(9, SessionState.currentLevel)
        assertEquals(50, SessionState.coins)
        assertEquals(3, SessionState.levelStars[4])
        assertEquals("Tester", Settings.playerName)
        assertEquals(1, Settings.themeIndex)
    }

    @Test
    fun touchDayResetsCounterOnNewDay() {
        SessionState.levelsDay = 100
        SessionState.levelsToday = 5
        SessionState.touchDay(100)
        assertEquals(5, SessionState.levelsToday)
        SessionState.touchDay(101)
        assertEquals(0, SessionState.levelsToday)
        assertEquals(101, SessionState.levelsDay)
    }

    @Test
    fun bestStarsOnlyGoUp() {
        SessionState.levelStars.clear()
        SessionState.recordStars(7, 2)
        SessionState.recordStars(7, 1)
        assertEquals(2, SessionState.levelStars[7])
        SessionState.recordStars(7, 3)
        assertEquals(3, SessionState.levelStars[7])
    }
}
