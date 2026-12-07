package com.arrowrush.game.data

import com.arrowrush.game.game.LeagueState

/** Live game progress. Loaded from / saved to a JSON file by [Storage]. */
object SessionState {
    /** Highest level the player can play next (Home "Play" starts here). */
    var currentLevel: Int = 1
    var coins: Int = 0
    var totalScore: Long = 0L

    /** Levels finished on [levelsDay]; reset when the day changes. */
    var levelsToday: Int = 0
    var levelsDay: Int = 0

    /** Best stars per level number. */
    val levelStars = HashMap<Int, Int>()

    val league = LeagueState()

    /** Day id (year * 1000 + day of year) of the last finished Daily Challenge, 0 = never. */
    var dailyDoneDay: Int = 0
    var dailyStars: Int = 0

    /** Call with today's day id before counting a finished level. */
    fun touchDay(dayId: Int) {
        if (levelsDay != dayId) {
            levelsDay = dayId
            levelsToday = 0
        }
    }

    fun recordStars(level: Int, stars: Int) {
        val old = levelStars[level] ?: 0
        if (stars > old) levelStars[level] = stars
    }
}
