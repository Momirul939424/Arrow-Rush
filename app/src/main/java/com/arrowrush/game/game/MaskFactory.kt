package com.arrowrush.game.game

import kotlin.math.abs

/** Builds the playable-cell mask for each board shape. */
object MaskFactory {
    fun create(shape: Shape, w: Int, h: Int): BooleanArray {
        val m = BooleanArray(w * h)
        val hw = w / 2.0
        val hh = h / 2.0
        for (y in 0 until h) {
            for (x in 0 until w) {
                val nx = (x + 0.5 - hw) / hw
                val ny = (y + 0.5 - hh) / hh
                m[y * w + x] = when (shape) {
                    Shape.RECT -> true
                    Shape.CIRCLE -> nx * nx + ny * ny <= 1.0
                    Shape.DIAMOND -> abs(nx) + abs(ny) <= 1.0
                    Shape.HEART -> {
                        val u = nx * 1.2
                        val v = -ny * 1.2 + 0.1
                        val a = u * u + v * v - 1.0
                        a * a * a - u * u * v * v * v <= 0.0
                    }
                    Shape.DROP -> {
                        val cy = 0.62 * h
                        val r = minOf(hw, 0.38 * h)
                        val px = x + 0.5 - hw
                        val py = y + 0.5
                        (px * px + (py - cy) * (py - cy) <= r * r) ||
                            (py < cy && abs(px) <= (py / cy) * r)
                    }
                }
            }
        }
        return m
    }
}
