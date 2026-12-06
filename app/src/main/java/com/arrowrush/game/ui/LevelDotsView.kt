package com.arrowrush.game.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.view.View

/**
 * Row of level circles. The current level is highlighted, earlier levels are faded,
 * Hard levels (5+) are purple.
 */
class LevelDotsView(context: Context) : View(context) {

    private val d = resources.displayMetrics.density
    private var labels: Array<String> = emptyArray()
    private var first = 1
    private var current = 1
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG)
    private val text = Paint(Paint.ANTI_ALIAS_FLAG)

    init {
        fill.style = Paint.Style.FILL
        ring.style = Paint.Style.STROKE
        ring.strokeWidth = 3f * d
        ring.color = Color.WHITE
        text.textAlign = Paint.Align.CENTER
        text.typeface = Typeface.DEFAULT_BOLD
        text.textSize = 14f * d
    }

    /** Shows [count] levels starting at [current] (used by the result screen). */
    fun setLevel(current: Int, count: Int) {
        setWindow(current, count, current)
    }

    /** Shows [count] levels starting at [first]; [current] is highlighted. */
    fun setWindow(first: Int, count: Int, current: Int) {
        this.first = first
        this.current = current
        labels = Array(count) { (first + it).toString() }
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val n = labels.size
        if (n == 0) return
        val r = 17f * d
        val gap = 10f * d
        val total = n * 2f * r + (n - 1) * gap
        var cx = (width - total) / 2f + r
        val cy = height / 2f
        for (i in 0 until n) {
            val level = first + i
            val isCurrent = level == current
            val past = level < current
            fill.color = if (isCurrent) UiColors.TITLE_BROWN
            else if (level >= 5) UiColors.PURPLE
            else UiColors.DOT_NORMAL
            fill.alpha = if (past) 150 else 255
            text.color = Color.WHITE
            text.alpha = if (past) 200 else 255
            if (isCurrent) {
                canvas.drawCircle(cx, cy, r + 2f * d, fill)
                canvas.drawCircle(cx, cy, r + 2f * d, ring)
            } else {
                canvas.drawCircle(cx, cy, r, fill)
            }
            canvas.drawText(labels[i], cx, cy + 5f * d, text)
            cx += 2f * r + gap
        }
    }
}
