package com.arrowrush.game.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View

/** Small preview tile of a board theme (background, arrow and dots). */
class ThemeSwatchView(context: Context, private val theme: AppTheme) : View(context) {

    var chosen: Boolean = false
        set(value) {
            field = value
            invalidate()
        }

    private val d = resources.displayMetrics.density
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private val head = Path()

    init {
        fill.style = Paint.Style.FILL
        stroke.style = Paint.Style.STROKE
        stroke.strokeCap = Paint.Cap.ROUND
    }

    override fun onDraw(canvas: Canvas) {
        val pad = 4f * d
        rect.set(pad, pad, width - pad, height - pad)
        fill.color = theme.bg
        canvas.drawRoundRect(rect, 14f * d, 14f * d, fill)
        stroke.color = if (chosen) UiColors.BTN_BROWN else 0xFFCDBFAE.toInt()
        stroke.strokeWidth = if (chosen) 3f * d else 1.5f * d
        canvas.drawRoundRect(rect, 14f * d, 14f * d, stroke)

        // dots
        fill.color = theme.dot
        val w = width.toFloat()
        val h = height.toFloat()
        for (i in 0..2) {
            canvas.drawCircle(w * (0.3f + 0.2f * i), h * 0.78f, 2.5f * d, fill)
        }
        // arrow
        stroke.color = theme.arrow
        stroke.strokeWidth = 4f * d
        canvas.drawLine(w * 0.25f, h * 0.45f, w * 0.65f, h * 0.45f, stroke)
        fill.color = theme.arrow
        head.rewind()
        head.moveTo(w * 0.78f, h * 0.45f)
        head.lineTo(w * 0.62f, h * 0.45f - 7f * d)
        head.lineTo(w * 0.62f, h * 0.45f + 7f * d)
        head.close()
        canvas.drawPath(head, fill)
    }
}
