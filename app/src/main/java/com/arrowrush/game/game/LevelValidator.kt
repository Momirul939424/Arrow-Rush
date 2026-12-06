package com.arrowrush.game.game

import kotlin.math.abs

/** Checks a level for structural errors and solvability. Returns null if OK. */
object LevelValidator {

    fun validate(level: Level): String? {
        val w = level.cols
        val h = level.rows
        if (level.mask.size != w * h) return "mask size mismatch"
        if (level.arrows.isEmpty()) return "no arrows"
        if (level.solution.size != level.arrows.size) return "solution length mismatch"

        val seen = BooleanArray(w * h)
        for ((idx, a) in level.arrows.withIndex()) {
            if (a.id != idx) return "arrow id mismatch at $idx"
            if (a.cells.isEmpty()) return "arrow $idx is empty"
            for (k in a.cells.indices) {
                val c = a.cells[k]
                if (c < 0 || c >= w * h) return "arrow $idx cell out of range"
                if (!level.mask[c]) return "arrow $idx outside mask"
                if (seen[c]) return "cell $c used twice"
                seen[c] = true
                if (k > 0) {
                    val p = a.cells[k - 1]
                    val dist = abs(c % w - p % w) + abs(c / w - p / w)
                    if (dist != 1) return "arrow $idx is not contiguous"
                }
            }
            if (a.cells.size >= 2) {
                val n = a.cells.size
                val d = Dir.fromDelta(
                    a.cells[n - 1] % w - a.cells[n - 2] % w,
                    a.cells[n - 1] / w - a.cells[n - 2] / w
                )
                if (d != a.dir) return "arrow $idx head direction mismatch"
            }
        }

        val deps = DependencyGraph.build(level)
        if (DependencyGraph.topologicalOrder(deps) == null) return "dependency cycle (unsolvable)"

        val b1 = Board(level)
        for (id in level.solution) {
            if (!b1.canExit(id)) return "solution order invalid at arrow $id"
            b1.remove(id)
        }
        if (b1.aliveCount != 0) return "solution does not clear the board"

        val b2 = Board(level)
        while (true) {
            val id = b2.findExitable()
            if (id == -1) break
            b2.remove(id)
        }
        if (b2.aliveCount != 0) return "greedy solve got stuck"
        return null
    }
}
