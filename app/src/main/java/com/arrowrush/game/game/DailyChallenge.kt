package com.arrowrush.game.game

/** One new level per day, built from the date so every day is the same for every player. */
object DailyChallenge {
    const val UNLOCK_LEVEL = 20

    /** Which difficulty/shape to use for a day (always a Hard level, 20..59). */
    fun levelFor(dayId: Int): Int = UNLOCK_LEVEL + Math.floorMod(dayId, 40)

    fun specFor(dayId: Int): LevelSpec = LevelSpec.forLevel(levelFor(dayId))

    fun seedFor(dayId: Int): Long = dayId * 7_919L + 104_729L

    fun generate(dayId: Int): Level = LevelGenerator.generate(specFor(dayId), seedFor(dayId))
}
