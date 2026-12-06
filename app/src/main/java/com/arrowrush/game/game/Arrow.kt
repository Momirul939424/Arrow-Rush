package com.arrowrush.game.game

/**
 * One arrow = a snake-like path of grid cells.
 * [cells] are cell indices (y * cols + x) ordered tail -> head.
 * [dir] is the direction the head points to (last segment direction).
 * For a single-cell arrow the direction is chosen by the generator.
 */
class Arrow(val id: Int, val cells: IntArray, val dir: Dir) {
    val head: Int get() = cells[cells.size - 1]
    val tail: Int get() = cells[0]
    val length: Int get() = cells.size
}
