package com.arrowrush.game.game

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LevelGeneratorTest {

    private fun manualLevel(arrows: List<Arrow>, cols: Int, rows: Int): Level {
        val spec = LevelSpec.forLevel(1)
        return Level(1, spec, cols, rows, BooleanArray(cols * rows) { true }, arrows,
            IntArray(arrows.size) { it })
    }

    @Test
    fun levels1to300AreValidAndSolvable() {
        for (n in 1..300) {
            val level = LevelGenerator.generate(n)
            val err = LevelValidator.validate(level)
            assertNull("Level $n: $err", err)
        }
    }

    @Test
    fun generationIsDeterministic() {
        for (n in intArrayOf(1, 5, 10, 57, 300)) {
            val a = LevelGenerator.generate(n)
            val b = LevelGenerator.generate(n)
            assertEquals(a.arrows.size, b.arrows.size)
            for (i in a.arrows.indices) {
                assertArrayEquals(a.arrows[i].cells, b.arrows[i].cells)
                assertEquals(a.arrows[i].dir, b.arrows[i].dir)
            }
        }
    }

    @Test
    fun easyLevelsHaveFewArrows() {
        for (n in 1..4) {
            val c = LevelGenerator.generate(n).arrowCount
            assertTrue("Level $n has $c arrows", c in 2..6)
        }
    }

    @Test
    fun hardTagStartsAtLevel5() {
        assertFalse(LevelGenerator.generate(4).isHard)
        assertTrue(LevelGenerator.generate(5).isHard)
    }

    @Test
    fun difficultyGrowsWithLevel() {
        fun chain(n: Int): Int {
            val lv = LevelGenerator.generate(n)
            val deps = DependencyGraph.build(lv)
            val order = DependencyGraph.topologicalOrder(deps)
            assertNotNull(order)
            return DependencyGraph.longestChain(deps, order!!)
        }
        assertTrue(chain(1) < chain(50))
    }

    @Test
    fun blockedCheckWorks() {
        // A: cells (0,1)->(1,1) pointing RIGHT; B: cells (3,0)->(3,1) pointing DOWN
        val a = Arrow(0, intArrayOf(5, 6), Dir.RIGHT)
        val b = Arrow(1, intArrayOf(3, 8), Dir.DOWN)
        val board = Board(manualLevel(listOf(a, b), 5, 3))
        assertEquals(1, board.blockerOf(0))
        assertFalse(board.canExit(0))
        assertTrue(board.canExit(1))
        board.remove(1)
        assertTrue(board.canExit(0))
        board.remove(0)
        assertEquals(0, board.aliveCount)
    }

    @Test
    fun dependencyCycleIsDetected() {
        // Two arrows facing each other on one row -> unsolvable
        val a = Arrow(0, intArrayOf(0, 1), Dir.RIGHT)
        val b = Arrow(1, intArrayOf(3, 2), Dir.LEFT)
        val deps = DependencyGraph.build(manualLevel(listOf(a, b), 5, 1))
        assertNull(DependencyGraph.topologicalOrder(deps))
    }
}
