package com.arrowrush.game.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.view.View

/** Row of level circles: the current level first, then the next ones (Hard = purple). */
class LevelDotsView(context: Context) : View(context) {

    private val d = resources.displayMetrics.density
    private var labels: Array<String> = emptyArray()
    private var hard: BooleanArray = BooleanArray(0)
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
        text.color = Color.WHITE
        text.textSize = 14f * d
    }

    fun setLevel(current: Int, count: Int) {
        labels = Array(count) { (current + it).toString() }
        hard = BooleanArray(count) { current + it >= 5 }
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
            fill.color = if (hard[i]) UiColors.PURPLE else UiColors.DOT_NORMAL
            if (i == 0) {
                fill.color = UiColors.TITLE_BROWN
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
