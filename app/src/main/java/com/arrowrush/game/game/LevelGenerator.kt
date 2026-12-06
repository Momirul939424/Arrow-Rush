package com.arrowrush.game.game

import java.util.Random

/**
 * Deterministic, always-solvable level generator.
 *
 * 1. Split the mask into snake-like paths (random walk).
 * 2. "Peel" the board from the outside in: any path with a clear way out in
 *    one of its possible head directions is removed and recorded. The removal
 *    order is the solution, so no dependency cycle can ever exist.
 * 3. If nothing can be peeled, cut a piece off a path (guaranteed progress).
 */
object LevelGenerator {

    private val DIRS = Dir.values()

    private class Option(val cells: IntArray, val dir: Dir)
    private class Cut(val opt: Option, val pieceIndex: Int, val rest: List<IntArray>)

    fun seedFor(level: Int): Long = level * 1_000_003L + 12_345L

    fun generate(level: Int): Level = generate(LevelSpec.forLevel(level), seedFor(level))

    fun generate(spec: LevelSpec, seed: Long): Level {
        val rnd = Random(seed)
        val mask = MaskFactory.create(spec.shape, spec.cols, spec.rows)
        val paths = buildPaths(spec, mask, rnd)
        val options = orient(spec.cols, spec.rows, paths, rnd)
        val arrows = ArrayList<Arrow>(options.size)
        for (i in options.indices) {
            arrows.add(Arrow(i, options[i].cells, options[i].dir))
        }
        val solution = IntArray(arrows.size) { it }
        return Level(spec.level, spec, spec.cols, spec.rows, mask, arrows, solution)
    }

    // ---------------------------------------------------------------- paths

    private fun shuffle(list: MutableList<Int>, rnd: Random) {
        for (i in list.size - 1 downTo 1) {
            val j = rnd.nextInt(i + 1)
            val t = list[i]
            list[i] = list[j]
            list[j] = t
        }
    }

    private fun buildPaths(spec: LevelSpec, mask: BooleanArray, rnd: Random): MutableList<MutableList<Int>> {
        val w = spec.cols
        val h = spec.rows
        var starts = ArrayList<Int>()
        for (i in 0 until w * h) {
            if (mask[i]) starts.add(i)
        }
        if (spec.margin > 0) {
            val m = spec.margin
            val inner = ArrayList<Int>()
            for (c in starts) {
                val x = c % w
                val y = c / w
                if (x >= m && x < w - m && y >= m && y < h - m) inner.add(c)
            }
            if (inner.isNotEmpty()) starts = inner
        }
        shuffle(starts, rnd)

        val assigned = BooleanArray(w * h)
        val paths = ArrayList<MutableList<Int>>()
        val cand = IntArray(4)
        val turns = IntArray(4)

        for (st in starts) {
            if (assigned[st]) continue
            if (spec.targetArrows > 0 && paths.size >= spec.targetArrows) break

            val target = spec.minLen + rnd.nextInt(spec.maxLen - spec.minLen + 1)
            val p = ArrayList<Int>()
            p.add(st)
            assigned[st] = true
            var cur = -1

            while (p.size < target) {
                val last = p[p.size - 1]
                val x = last % w
                val y = last / w
                var n = 0
                for (d in 0..3) {
                    val nx = x + DIRS[d].dx
                    val ny = y + DIRS[d].dy
                    if (nx in 0 until w && ny in 0 until h) {
                        val ni = ny * w + nx
                        if (mask[ni] && !assigned[ni]) {
                            cand[n] = d
                            n++
                        }
                    }
                }
                if (n == 0) break

                val pick: Int
                if (cur >= 0) {
                    var hasStraight = false
                    var nt = 0
                    for (k in 0 until n) {
                        if (cand[k] == cur) {
                            hasStraight = true
                        } else {
                            turns[nt] = cand[k]
                            nt++
                        }
                    }
                    pick = if (nt > 0 && (rnd.nextDouble() < spec.turnChance || !hasStraight)) {
                        turns[rnd.nextInt(nt)]
                    } else {
                        cur
                    }
                } else {
                    pick = cand[rnd.nextInt(n)]
                }

                val ni = (y + DIRS[pick].dy) * w + (x + DIRS[pick].dx)
                p.add(ni)
                assigned[ni] = true
                cur = pick
            }
            paths.add(p)
        }

        if (spec.targetArrows <= 0) attachSingletons(spec, paths, w, h)
        val result = ArrayList<MutableList<Int>>()
        for (p in paths) {
            if (p.isNotEmpty()) result.add(p)
        }
        return result
    }

    /** Glue lonely single cells onto the end of a neighbouring path when possible. */
    private fun attachSingletons(spec: LevelSpec, paths: MutableList<MutableList<Int>>, w: Int, h: Int) {
        val ownerOf = IntArray(w * h) { -1 }
        for (pi in paths.indices) {
            for (c in paths[pi]) ownerOf[c] = pi
        }
        for (pi in paths.indices) {
            val p = paths[pi]
            if (p.size != 1) continue
            val c = p[0]
            val x = c % w
            val y = c / w
            for (dir in DIRS) {
                val nx = x + dir.dx
                val ny = y + dir.dy
                if (nx < 0 || nx >= w || ny < 0 || ny >= h) continue
                val n = ny * w + nx
                val qi = ownerOf[n]
                if (qi < 0 || qi == pi) continue
                val q = paths[qi]
                if (q.size < 2 || q.size >= spec.maxLen + 3) continue
                if (q[q.size - 1] == n) {
                    q.add(c)
                } else if (q[0] == n) {
                    q.add(0, c)
                } else {
                    continue
                }
                ownerOf[c] = qi
                p.clear()
                break
            }
        }
    }

    // ------------------------------------------------------ orientation/peel

    private fun dirBetween(a: Int, b: Int, w: Int): Dir =
        Dir.fromDelta(b % w - a % w, b / w - a / w)
            ?: throw IllegalStateException("cells not adjacent: $a, $b")

    /** Possible (cells ordered tail->head, direction) choices for a piece. */
    private fun options(p: IntArray, w: Int): List<Option> {
        if (p.size == 1) {
            val list = ArrayList<Option>(4)
            for (d in DIRS) list.add(Option(p, d))
            return list
        }
        val fwd = Option(p, dirBetween(p[p.size - 2], p[p.size - 1], w))
        val rev = Option(p.reversedArray(), dirBetween(p[1], p[0], w))
        return listOf(fwd, rev)
    }

    private fun orient(w: Int, h: Int, paths: List<List<Int>>, rnd: Random): List<Option> {
        val occ = BooleanArray(w * h)
        var remaining = ArrayList<IntArray>()
        for (p in paths) {
            remaining.add(p.toIntArray())
            for (c in p) occ[c] = true
        }

        fun rayClear(head: Int, d: Dir): Boolean {
            var x = head % w + d.dx
            var y = head / w + d.dy
            while (x in 0 until w && y in 0 until h) {
                if (occ[y * w + x]) return false
                x += d.dx
                y += d.dy
            }
            return true
        }

        fun release(cells: IntArray) {
            for (c in cells) occ[c] = false
        }

        val out = ArrayList<Option>()

        while (remaining.isNotEmpty()) {
            var progress = false
            val next = ArrayList<IntArray>()
            for (p in remaining) {
                val ok = ArrayList<Option>()
                for (o in options(p, w)) {
                    if (rayClear(o.cells[o.cells.size - 1], o.dir)) ok.add(o)
                }
                if (ok.isNotEmpty()) {
                    val o = ok[rnd.nextInt(ok.size)]
                    release(o.cells)
                    out.add(o)
                    progress = true
                } else {
                    next.add(p)
                }
            }
            remaining = next
            if (progress || remaining.isEmpty()) continue

            // Stuck: cut the longest possible piece that has a clear way out.
            var best: Cut? = null
            for (pi in remaining.indices) {
                val p = remaining[pi]
                val m = p.size
                for (i in m - 2 downTo 0) {
                    val sub = p.copyOfRange(0, i + 1)
                    val rest = p.copyOfRange(i + 1, m)
                    var found: Option? = null
                    for (o in options(sub, w)) {
                        if (rayClear(o.cells[o.cells.size - 1], o.dir)) {
                            found = o
                            break
                        }
                    }
                    val b = best
                    if (found != null && (b == null || found.cells.size > b.opt.cells.size)) {
                        best = Cut(found, pi, listOf(rest))
                    }
                }
                for (i in 1 until m) {
                    val sub = p.copyOfRange(i, m)
                    val rest = p.copyOfRange(0, i)
                    var found: Option? = null
                    for (o in options(sub, w)) {
                        if (rayClear(o.cells[o.cells.size - 1], o.dir)) {
                            found = o
                            break
                        }
                    }
                    val b = best
                    if (found != null && (b == null || found.cells.size > b.opt.cells.size)) {
                        best = Cut(found, pi, listOf(rest))
                    }
                }
            }

            if (best == null) {
                // Last resort: the top-most cell can always leave upwards.
                var tc = -1
                var tpi = -1
                var ti = -1
                for (pi in remaining.indices) {
                    val p = remaining[pi]
                    for (i in p.indices) {
                        val c = p[i]
                        if (tc == -1 || c / w < tc / w) {
                            tc = c
                            tpi = pi
                            ti = i
                        }
                    }
                }
                val p = remaining[tpi]
                val rest = ArrayList<IntArray>()
                if (ti > 0) rest.add(p.copyOfRange(0, ti))
                if (ti < p.size - 1) rest.add(p.copyOfRange(ti + 1, p.size))
                best = Cut(Option(intArrayOf(tc), Dir.UP), tpi, rest)
            }

            val cut: Cut = best ?: throw IllegalStateException("no cut found")
            release(cut.opt.cells)
            out.add(cut.opt)
            remaining.removeAt(cut.pieceIndex)
            remaining.addAll(cut.rest)
        }
        return out
    }
}
