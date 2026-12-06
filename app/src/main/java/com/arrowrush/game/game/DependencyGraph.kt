package com.arrowrush.game.game

/**
 * Dependency graph: deps[A] = ids of arrows standing in A's way.
 * "A -> B" means B must leave before A can. A cycle means the level is unsolvable.
 */
object DependencyGraph {

    fun build(level: Level): Array<IntArray> {
        val w = level.cols
        val h = level.rows
        val owner = IntArray(w * h) { -1 }
        for (a in level.arrows) {
            for (c in a.cells) owner[c] = a.id
        }
        return Array(level.arrows.size) { i ->
            val a = level.arrows[i]
            val list = ArrayList<Int>()
            var x = a.head % w + a.dir.dx
            var y = a.head / w + a.dir.dy
            while (x in 0 until w && y in 0 until h) {
                val o = owner[y * w + x]
                if (o != -1 && !list.contains(o)) list.add(o)
                x += a.dir.dx
                y += a.dir.dy
            }
            list.toIntArray()
        }
    }

    /** Kahn's algorithm. Returns a valid removal order, or null if there is a cycle. */
    fun topologicalOrder(deps: Array<IntArray>): IntArray? {
        val n = deps.size
        val indeg = IntArray(n) { deps[it].size }
        val dependents = Array(n) { ArrayList<Int>() }
        for (i in 0 until n) {
            for (b in deps[i]) dependents[b].add(i)
        }
        val queue = IntArray(n)
        var head = 0
        var tail = 0
        for (i in 0 until n) {
            if (indeg[i] == 0) {
                queue[tail] = i
                tail++
            }
        }
        while (head < tail) {
            val b = queue[head]
            head++
            for (a in dependents[b]) {
                indeg[a]--
                if (indeg[a] == 0) {
                    queue[tail] = a
                    tail++
                }
            }
        }
        return if (tail == n) queue else null
    }

    /** Length of the longest dependency chain (a rough difficulty measure). */
    fun longestChain(deps: Array<IntArray>, order: IntArray): Int {
        val depth = IntArray(deps.size)
        var best = 0
        for (id in order) {
            var m = 0
            for (d in deps[id]) {
                if (depth[d] > m) m = depth[d]
            }
            depth[id] = m + 1
            if (depth[id] > best) best = depth[id]
        }
        return best
    }
}
