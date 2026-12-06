package com.arrowrush.game.game

/** Numbers collected while a level is played; input for the result screen. */
data class LevelStats(
    val level: Int,
    val seconds: Int,
    val mistakes: Int,
    val hints: Int,
    val correct: Int,
    val bestCombo: Int,
    val totalArrows: Int,
    val comboBonus: Int
)
