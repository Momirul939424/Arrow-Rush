package com.arrowrush.game.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.os.SystemClock
import android.view.View
import kotlin.math.PI
import kotlin.math.sin

/** Three water drops = lives. A lost drop turns grey with a small pop animation. */
class LivesView(context: Context) : View(context) {

    private val d = resources.displayMetrics.density
    private var lives = 3
    private var popIndex = -1
    private var popStart = 0L
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val oval = RectF()

    fun setLives(n: Int, animate: Boolean) {
        val old = lives
        lives = n.coerceIn(0, 3)
        if (animate && lives < old) {
            popIndex = lives
            popStart = SystemClock.uptimeMillis()
        } else {
            popIndex = -1
        }
        invalidate()
    }

    private fun buildDrop(cx: Float, cy: Float, r: Float) {
        val tipY = cy - r * 1.5f
        val ocy = cy + r * 0.3f
        oval.set(cx - r, ocy - r, cx + r, ocy + r)
        path.rewind()
        path.moveTo(cx, tipY)
        path.quadTo(cx + r * 0.9f, ocy - r, cx + r, ocy)
        path.arcTo(oval, 0f, 180f)
        path.quadTo(cx - r * 0.9f, ocy - r, cx, tipY)
        path.close()
    }

    override fun onDraw(canvas: Canvas) {
        val r = 8f * d
        val slot = 28f * d
        val cy = height / 2f
        val now = SystemClock.uptimeMillis()
        var animating = false
        for (i in 0 until 3) {
            val cx = 14f * d + slot * i
            var sc = 1f
            if (i == popIndex) {
                val p = (now - popStart) / 350f
                if (p < 1f) {
                    sc = 1f + 0.4f * sin(PI * p).toFloat()
                    animating = true
                }
            }
            paint.color = if (i < lives) UiColors.DROP_BLUE else UiColors.DROP_GRAY
            canvas.save()
            canvas.scale(sc, sc, cx, cy)
            buildDrop(cx, cy, r)
            canvas.drawPath(path, paint)
            canvas.restore()
        }
        if (animating) postInvalidateOnAnimation()
    }
}
