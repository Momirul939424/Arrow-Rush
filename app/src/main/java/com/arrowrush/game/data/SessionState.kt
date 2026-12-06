package com.arrowrush.game.data

import com.arrowrush.game.game.LeagueState

/** In-memory counters for this app run. Phase 7 replaces this with saved JSON data. */
object SessionState {
    /** Highest level the player can play next (Home "Play" starts here). */
    var currentLevel: Int = 1
    var coins: Int = 0
    var levelsToday: Int = 0
    var totalScore: Long = 0L

    val league = LeagueState()

    /** Day id (year * 1000 + day of year) of the last finished Daily Challenge, 0 = never. */
    var dailyDoneDay: Int = 0
    var dailyStars: Int = 0
}
