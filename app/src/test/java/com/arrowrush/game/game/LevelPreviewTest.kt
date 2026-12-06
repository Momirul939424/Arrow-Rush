package com.arrowrush.game.game

import org.junit.Test
import java.io.File

/** Writes ASCII previews of some levels to app/build/levels_preview.txt */
class LevelPreviewTest {

    private fun render(level: Level): String {
        val w = level.cols
        val h = level.rows
        val grid = CharArray(w * h) { i -> if (level.mask[i]) '.' else ' ' }
        for (a in level.arrows) {
            val letter = 'a' + (a.id % 26)
            for (c in a.cells) grid[c] = letter
            grid[a.head] = when (a.dir) {
                Dir.UP -> '^'
                Dir.DOWN -> 'v'
                Dir.LEFT -> '<'
                Dir.RIGHT -> '>'
            }
        }
        val sb = StringBuilder()
        for (y in 0 until h) {
            for (x in 0 until w) {
                sb.append(grid[y * w + x]).append(' ')
            }
            sb.append('\n')
        }
        return sb.toString()
    }

    private fun header(level: Level): String {
        val deps = DependencyGraph.build(level)
        val order = DependencyGraph.topologicalOrder(deps)
        val chain = if (order != null) DependencyGraph.longestChain(deps, order) else -1
        val board = Board(level)
        var direct = 0
        for (a in level.arrows) {
            if (board.canExit(a.id)) direct++
        }
        val status = LevelValidator.validate(level) ?: "OK"
        return "=== Level ${level.number}  ${level.cols}x${level.rows}  shape=${level.spec.shape}" +
            "  hard=${level.isHard}\n" +
            "    arrows=${level.arrowCount}  exitable now=$direct  longest chain=$chain  valid=$status\n\n"
    }

    @Test
    fun writePreview() {
        val sb = StringBuilder()
        sb.append("Legend: . empty | letter = arrow body | ^ v < > = arrow head (direction)\n\n")
        for (n in intArrayOf(1, 2, 4, 5, 6, 10)) {
            val level = LevelGenerator.generate(n)
            sb.append(header(level))
            sb.append(render(level))
            sb.append('\n')
        }
        File("build/levels_preview.txt").writeText(sb.toString())
    }
}
