package com.arrowrush.game.game

/** Four movement directions. Ordinal order: UP, DOWN, LEFT, RIGHT. */
enum class Dir(val dx: Int, val dy: Int) {
    UP(0, -1),
    DOWN(0, 1),
    LEFT(-1, 0),
    RIGHT(1, 0);

    val opposite: Dir
        get() = when (this) {
            UP -> DOWN
            DOWN -> UP
            LEFT -> RIGHT
            RIGHT -> LEFT
        }

    companion object {
        fun fromDelta(dx: Int, dy: Int): Dir? = values().firstOrNull { it.dx == dx && it.dy == dy }
    }
}
