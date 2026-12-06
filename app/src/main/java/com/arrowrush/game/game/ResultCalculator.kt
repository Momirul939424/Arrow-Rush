package com.arrowrush.game.game

/** What the result screen shows. */
data class LevelResult(
    val stars: Int,
    val title: String,
    val score: Int,
    val accuracy: Int,
    val difficulty: String,
    val isHard: Boolean,
    val isMaster: Boolean,
    val isFast: Boolean,
    val timeText: String
)

/** Pure scoring / star / title rules (unit-tested). */
object ResultCalculator {
    const val BASE_POINTS = 100
    const val MISTAKE_PENALTY = 150
    const val HINT_PENALTY = 100

    /** "Very fast" time limit in seconds for a level with this many arrows. */
    fun parSeconds(arrows: Int): Int = 5 + (arrows * 12) / 10

    /** 3 stars = no mistakes and no hints; 2 stars = 1-2 mistakes/hints in total; otherwise 1. */
    fun stars(mistakes: Int, hints: Int): Int {
        val bad = mistakes + hints
        return if (bad == 0) 3 else if (bad <= 2) 2 else 1
    }

    fun formatTime(seconds: Int): String {
        val mm = seconds / 60
        val ss = seconds % 60
        return (if (mm < 10) "0$mm" else "$mm") + ":" + (if (ss < 10) "0$ss" else "$ss")
    }

    fun compute(s: LevelStats): LevelResult {
        val par = parSeconds(s.totalArrows)
        val fast = s.seconds <= par
        val timeBonus = maxOf(0, par - s.seconds) * 10
        val raw = s.correct * BASE_POINTS + s.comboBonus + timeBonus -
            s.mistakes * MISTAKE_PENALTY - s.hints * HINT_PENALTY
        val score = maxOf(0, raw)
        val stars = stars(s.mistakes, s.hints)
        val taps = s.correct + s.mistakes
        val accuracy = if (taps == 0) 100 else (s.correct * 100 + taps / 2) / taps
        val master = s.level % 5 == 0
        val hard = s.level >= 5
        val title = when {
            master -> "Arrow Master!"
            stars == 3 && fast -> "Lightning Fast!"
            stars == 3 -> "Flawless!"
            stars == 2 && s.mistakes == 0 -> "Perfect!"
            stars == 2 -> "Great Job!"
            else -> "Level Complete!"
        }
        return LevelResult(
            stars, title, score, accuracy,
            if (hard) "Hard" else "Normal", hard, master, fast, formatTime(s.seconds)
        )
    }
}
