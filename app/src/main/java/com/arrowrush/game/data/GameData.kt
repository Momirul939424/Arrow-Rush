package com.arrowrush.game.data

/**
 * A plain snapshot of everything that is saved: progress, settings, profile, league, daily.
 * [capture] reads the live objects, [apply] writes a snapshot back into them.
 */
class GameData {
    var currentLevel = 1
    var coins = 0
    var totalScore = 0L
    var levelsToday = 0
    var levelsDay = 0
    val stars = HashMap<Int, Int>()

    var soundOn = true
    var vibrationOn = true
    var musicOn = true
    var voiceOn = true
    var guideline = true
    var themeIndex = 0
    var playerName = "Player"
    var avatarIndex = 0
    var country = "Not set"

    var leagueTier = 0
    var leagueWeekId = 0
    var leagueWeekScore = 0
    var leagueMessage: String? = null

    var dailyDoneDay = 0
    var dailyStars = 0

    companion object {
        fun capture(): GameData {
            val d = GameData()
            d.currentLevel = SessionState.currentLevel
            d.coins = SessionState.coins
            d.totalScore = SessionState.totalScore
            d.levelsToday = SessionState.levelsToday
            d.levelsDay = SessionState.levelsDay
            d.stars.putAll(SessionState.levelStars)
            d.soundOn = Settings.soundOn
            d.vibrationOn = Settings.vibrationOn
            d.musicOn = Settings.musicOn
            d.voiceOn = Settings.voiceOn
            d.guideline = Settings.guideline
            d.themeIndex = Settings.themeIndex
            d.playerName = Settings.playerName
            d.avatarIndex = Settings.avatarIndex
            d.country = Settings.country
            d.leagueTier = SessionState.league.tier
            d.leagueWeekId = SessionState.league.weekId
            d.leagueWeekScore = SessionState.league.weekScore
            d.leagueMessage = SessionState.league.message
            d.dailyDoneDay = SessionState.dailyDoneDay
            d.dailyStars = SessionState.dailyStars
            return d
        }

        fun apply(d: GameData) {
            SessionState.currentLevel = d.currentLevel
            SessionState.coins = d.coins
            SessionState.totalScore = d.totalScore
            SessionState.levelsToday = d.levelsToday
            SessionState.levelsDay = d.levelsDay
            SessionState.levelStars.clear()
            SessionState.levelStars.putAll(d.stars)
            Settings.soundOn = d.soundOn
            Settings.vibrationOn = d.vibrationOn
            Settings.musicOn = d.musicOn
            Settings.voiceOn = d.voiceOn
            Settings.guideline = d.guideline
            Settings.themeIndex = d.themeIndex
            Settings.playerName = d.playerName
            Settings.avatarIndex = d.avatarIndex
            Settings.country = d.country
            SessionState.league.tier = d.leagueTier
            SessionState.league.weekId = d.leagueWeekId
            SessionState.league.weekScore = d.leagueWeekScore
            SessionState.league.message = d.leagueMessage
            SessionState.dailyDoneDay = d.dailyDoneDay
            SessionState.dailyStars = d.dailyStars
        }
    }
}
