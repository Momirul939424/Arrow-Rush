package com.arrowrush.game.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.view.View
import com.arrowrush.game.R
import kotlin.math.abs
import kotlin.math.min

/** Nova Pixel Studio logo: a pixel-art "nova" star in a rounded square (own design). */
class StudioLogoView(context: Context) : View(context) {

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()

    override fun onDraw(canvas: Canvas) {
        val s = min(width, height).toFloat()
        val left = (width - s) / 2f
        val top = (height - s) / 2f
        fill.style = Paint.Style.FILL
        fill.color = UiColors.BROWN
        rect.set(left, top, left + s, top + s)
        canvas.drawRoundRect(rect, s * 0.22f, s * 0.22f, fill)

        val cell = s * 0.13f
        val gap = s * 0.025f
        val step = cell + gap
        val startX = left + s / 2f - step * 2f - cell / 2f
        val startY = top + s / 2f - step * 2f - cell / 2f
        for (gy in 0..4) {
            for (gx in 0..4) {
                val dist = abs(gx - 2) + abs(gy - 2)
                if (dist > 2) continue
                fill.color = when (dist) {
                    0 -> UiColors.ORANGE
                    1 -> UiColors.CREAM
                    else -> UiColors.DOT_NORMAL
                }
                val x = startX + gx * step
                val y = startY + gy * step
                rect.set(x, y, x + cell, y + cell)
                canvas.drawRoundRect(rect, cell * 0.22f, cell * 0.22f, fill)
            }
        }
    }
}

/** Text logo of the game (name comes from strings.xml) with an arrow underline. */
class TitleLogoView(context: Context) : View(context) {

    private val d = resources.displayMetrics.density
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val headPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val headPath = Path()
    private val line1: String
    private val line2: String?

    init {
        val words = context.getString(R.string.app_name).trim().split(" ")
        line1 = words[0]
        line2 = if (words.size > 1) words.drop(1).joinToString(" ") else null
        textPaint.typeface = Typeface.DEFAULT_BOLD
        textPaint.textAlign = Paint.Align.CENTER
        linePaint.style = Paint.Style.STROKE
        linePaint.strokeCap = Paint.Cap.ROUND
        linePaint.color = UiColors.ORANGE
        linePaint.strokeWidth = 6f * d
        headPaint.style = Paint.Style.FILL
        headPaint.color = UiColors.ORANGE
    }

    override fun onDraw(canvas: Canvas) {
        val l2 = line2
        val cx = width / 2f
        var ts = 46f * d
        textPaint.textSize = ts
        var widest = textPaint.measureText(line1)
        if (l2 != null) widest = maxOf(widest, textPaint.measureText(l2))
        val maxW = width * 0.9f
        if (widest > maxW) {
            ts = ts * maxW / widest
            textPaint.textSize = ts
        }

        val lines = if (l2 != null) 2 else 1
        val lineH = ts * 1.05f
        val contentH = lines * lineH + 30f * d
        var y = (height - contentH) / 2f + ts * 0.85f
        textPaint.color = UiColors.BROWN
        canvas.drawText(line1, cx, y, textPaint)
        if (l2 != null) {
            y += lineH
            textPaint.color = UiColors.PURPLE
            canvas.drawText(l2, cx, y, textPaint)
        }

        val ay = y + 24f * d
        val half = 56f * d
        canvas.drawLine(cx - half, ay, cx + half - 4f * d, ay, linePaint)
        headPath.rewind()
        headPath.moveTo(cx + half + 12f * d, ay)
        headPath.lineTo(cx + half - 6f * d, ay - 11f * d)
        headPath.lineTo(cx + half - 6f * d, ay + 11f * d)
        headPath.close()
        canvas.drawPath(headPath, headPaint)
    }
}
