package com.arrowrush.game.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.os.SystemClock
import android.view.View
import com.arrowrush.game.util.SoundManager
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Three stars (middle one bigger) that pop in one after another. */
class StarsView(context: Context) : View(context) {

    private val d = resources.displayMetrics.density
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val edge = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()

    private var earned = 3
    private var startTime = 0L
    private var playing = false
    private val played = BooleanArray(3)

    private val offsets = floatArrayOf(-1f, 0f, 1f)
    private val rotations = floatArrayOf(-14f, 0f, 14f)
    private val delays = longArrayOf(0L, 220L, 440L)

    init {
        fill.style = Paint.Style.FILL
        edge.style = Paint.Style.STROKE
        edge.strokeJoin = Paint.Join.ROUND
        edge.strokeWidth = 3f * d
    }

    fun play(earnedStars: Int) {
        earned = earnedStars
        for (i in 0..2) played[i] = false
        startTime = SystemClock.uptimeMillis()
        playing = true
        invalidate()
    }

    private fun buildStar(r: Float) {
        path.rewind()
        for (i in 0 until 10) {
            val rad = if (i % 2 == 0) r else r * 0.48f
            val a = -PI / 2.0 + i * PI / 5.0
            val x = rad * cos(a).toFloat()
            val y = rad * sin(a).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
    }

    override fun onDraw(canvas: Canvas) {
        if (!playing) return
        val now = SystemClock.uptimeMillis()
        var animating = false
        val cx = width / 2f
        for (i in 0..2) {
            val p = (now - startTime - delays[i]) / 380f
            if (p < 0f) {
                animating = true
                continue
            }
            if (!played[i]) {
                played[i] = true
                if (i < earned) SoundManager.play(SoundManager.POP)
            }
            val pp = if (p > 1f) 1f else p
            if (p < 1f) animating = true
            val q = pp - 1f
            val sc = 1f + 2.70158f * q * q * q + 1.70158f * q * q

            val big = i == 1
            val r = (if (big) 40f else 29f) * d
            val x = cx + offsets[i] * 62f * d
            val y = height * (if (big) 0.46f else 0.62f)
            val on = i < earned
            fill.color = if (on) UiColors.STAR_GOLD else UiColors.STAR_OFF
            edge.color = if (on) UiColors.STAR_EDGE else UiColors.STAR_OFF_EDGE

            buildStar(r)
            canvas.save()
            canvas.translate(x, y)
            canvas.rotate(rotations[i])
            canvas.scale(sc, sc)
            canvas.drawPath(path, fill)
            canvas.drawPath(path, edge)
            canvas.restore()
        }
        if (animating) postInvalidateOnAnimation()
    }
}
