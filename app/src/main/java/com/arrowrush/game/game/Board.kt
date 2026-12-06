package com.arrowrush.game.game

/** Runtime state of a level: which arrows are still on the board. */
class Board(val level: Level) {
    val cols: Int = level.cols
    val rows: Int = level.rows

    private val owner = IntArray(cols * rows)
    private val alive = BooleanArray(level.arrows.size)

    var aliveCount: Int = 0
        private set

    init {
        reset()
    }

    fun reset() {
        owner.fill(-1)
        for (a in level.arrows) {
            alive[a.id] = true
            for (c in a.cells) owner[c] = a.id
        }
        aliveCount = level.arrows.size
    }

    fun isAlive(id: Int): Boolean = alive[id]

    /** Arrow id at grid position, or -1 if empty / outside. */
    fun ownerAt(x: Int, y: Int): Int =
        if (x in 0 until cols && y in 0 until rows) owner[y * cols + x] else -1

    /**
     * Walks from the cell in front of the head to the board edge.
     * Returns the id of the first arrow found (can be the arrow itself),
     * or -1 if the way out is free.
     */
    fun blockerOf(id: Int): Int {
        val a = level.arrows[id]
        var x = a.head % cols + a.dir.dx
        var y = a.head / cols + a.dir.dy
        while (x in 0 until cols && y in 0 until rows) {
            val o = owner[y * cols + x]
            if (o != -1) return o
            x += a.dir.dx
            y += a.dir.dy
        }
        return -1
    }

    fun canExit(id: Int): Boolean = alive[id] && blockerOf(id) == -1

    /** Removes an arrow from the board. Returns false if it was already gone. */
    fun remove(id: Int): Boolean {
        if (!alive[id]) return false
        for (c in level.arrows[id].cells) owner[c] = -1
        alive[id] = false
        aliveCount--
        return true
    }

    /** First arrow that can leave right now (solution order preferred), or -1. */
    fun findExitable(): Int {
        for (id in level.solution) {
            if (canExit(id)) return id
        }
        return -1
    }
}
