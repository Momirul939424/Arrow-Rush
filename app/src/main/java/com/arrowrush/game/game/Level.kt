package com.arrowrush.game.game

enum class Shape { RECT, CIRCLE, DIAMOND, HEART, DROP }

/** Parameters that describe how a level is generated. */
data class LevelSpec(
    val level: Int,
    val cols: Int,
    val rows: Int,
    val shape: Shape,
    val minLen: Int,
    val maxLen: Int,
    /** Number of arrows for tiny levels; -1 = fill the whole mask. */
    val targetArrows: Int,
    /** Chance to turn when a turn is possible (0..1). */
    val turnChance: Double,
    /** Start cells stay this far from the border (tiny levels only). */
    val margin: Int
) {
    companion object {
        private val EASY = arrayOf(
            intArrayOf(4, 5, 2),
            intArrayOf(5, 5, 3),
            intArrayOf(5, 6, 4),
            intArrayOf(6, 6, 6)
        )
        private val MEDIUM = arrayOf(
            intArrayOf(8, 12),
            intArrayOf(9, 14),
            intArrayOf(10, 15),
            intArrayOf(12, 17),
            intArrayOf(14, 20)
        )
        private val SHAPES = arrayOf(Shape.DROP, Shape.CIRCLE, Shape.HEART, Shape.DIAMOND, Shape.RECT)

        fun forLevel(level: Int): LevelSpec {
            val n = if (level < 1) 1 else level
            if (n <= 4) {
                val t = EASY[n - 1]
                return LevelSpec(n, t[0], t[1], Shape.RECT, 2, 5, t[2], 0.35, 1)
            }
            if (n <= 9) {
                val t = MEDIUM[n - 5]
                return LevelSpec(n, t[0], t[1], Shape.RECT, 3, 18, -1, 0.40, 0)
            }
            val k = minOf(n - 10, 90)
            val cols = 20 + (15 * k) / 90
            val rows = 30 + (20 * k) / 90
            val shape = if ((n - 10) % 3 == 0) SHAPES[((n - 10) / 3) % 5] else Shape.RECT
            return LevelSpec(n, cols, rows, shape, 3, 24, -1, 0.45, 0)
        }
    }
}

/**
 * A generated level.
 * [solution] is a valid removal order (arrow ids). Arrow ids equal list indices.
 */
class Level(
    val number: Int,
    val spec: LevelSpec,
    val cols: Int,
    val rows: Int,
    val mask: BooleanArray,
    val arrows: List<Arrow>,
    val solution: IntArray
) {
    val isHard: Boolean get() = number >= 5
    val arrowCount: Int get() = arrows.size
}
