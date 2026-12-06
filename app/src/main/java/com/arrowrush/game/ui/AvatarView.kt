package com.arrowrush.game.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.view.View
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** One of 8 geometric avatars, drawn in code (own design). */
class AvatarView(context: Context, private val index: Int) : View(context) {

    companion object {
        const val COUNT = 8
        private val COLORS = intArrayOf(
            0xFFF2A33A.toInt(), 0xFF7B4BB7.toInt(), 0xFF2F8BEA.toInt(), 0xFF4CAF50.toInt(),
            0xFFD9372B.toInt(), 0xFFF6B93B.toInt(), 0xFFB8742E.toInt(), 0xFF3FA7A0.toInt()
        )
    }

    var chosen: Boolean = false
        set(value) {
            field = value
            invalidate()
        }

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()

    init {
        fill.style = Paint.Style.FILL
        stroke.style = Paint.Style.STROKE
        stroke.strokeJoin = Paint.Join.ROUND
    }

    private fun poly(cx: Float, cy: Float, rad: Float, n: Int, startDeg: Double) {
        path.rewind()
        for (i in 0 until n) {
            val a = (startDeg + 360.0 * i / n) * PI / 180.0
            val x = cx + rad * cos(a).toFloat()
            val y = cy + rad * sin(a).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        fill.color = Color.WHITE
        // drawn by caller
    }

    override fun onDraw(canvas: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val r = min(width, height) / 2f * 0.8f
        val s = r * 0.5f

        fill.color = COLORS[index % COLORS.size]
        canvas.drawCircle(cx, cy, r, fill)

        fill.color = Color.WHITE
        stroke.color = Color.WHITE
        stroke.strokeWidth = r * 0.12f

        when (index % COUNT) {
            0 -> canvas.drawCircle(cx, cy, s * 0.9f, stroke)
            1 -> {
                poly(cx, cy, s * 1.15f, 3, -90.0)
                canvas.drawPath(path, fill)
            }
            2 -> canvas.drawRect(cx - s * 0.8f, cy - s * 0.8f, cx + s * 0.8f, cy + s * 0.8f, fill)
            3 -> {
                poly(cx, cy, s * 1.15f, 4, -90.0)
                canvas.drawPath(path, fill)
            }
            4 -> {
                path.rewind()
                for (i in 0 until 10) {
                    val rad = if (i % 2 == 0) s * 1.2f else s * 0.55f
                    val a = -PI / 2.0 + i * PI / 5.0
                    val x = cx + rad * cos(a).toFloat()
                    val y = cy + rad * sin(a).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                canvas.drawPath(path, fill)
            }
            5 -> {
                poly(cx, cy, s * 1.1f, 6, 0.0)
                canvas.drawPath(path, fill)
            }
            6 -> {
                canvas.drawRect(cx - s * 0.3f, cy - s * 1.0f, cx + s * 0.3f, cy + s * 1.0f, fill)
                canvas.drawRect(cx - s * 1.0f, cy - s * 0.3f, cx + s * 1.0f, cy + s * 0.3f, fill)
            }
            else -> {
                path.rewind()
                path.moveTo(cx - s, cy - s * 0.25f)
                path.lineTo(cx, cy - s * 0.25f)
                path.lineTo(cx, cy - s * 0.8f)
                path.lineTo(cx + s * 0.95f, cy)
                path.lineTo(cx, cy + s * 0.8f)
                path.lineTo(cx, cy + s * 0.25f)
                path.lineTo(cx - s, cy + s * 0.25f)
                path.close()
                canvas.drawPath(path, fill)
            }
        }

        if (chosen) {
            stroke.color = UiColors.TITLE_BROWN
            stroke.strokeWidth = r * 0.14f
            canvas.drawCircle(cx, cy, r * 1.1f, stroke)
        }
    }
}
