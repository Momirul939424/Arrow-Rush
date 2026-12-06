package com.arrowrush.game.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.SystemClock
import android.view.View
import java.util.Random

/**
 * Transparent layer on top of the board: praise text, banner, combo badge, confetti.
 * It never consumes touches, so the board underneath stays usable.
 */
class FxOverlayView(context: Context) : View(context) {

    companion object {
        private const val CONFETTI_COUNT = 110
        private val CONFETTI_COLORS = intArrayOf(
            0xFFF2A33A.toInt(), 0xFFD9372B.toInt(), 0xFF2F8BEA.toInt(),
            0xFF4CAF50.toInt(), 0xFF7B4BB7.toInt(), 0xFFF6B93B.toInt()
        )
    }

    private val d = resources.displayMetrics.density
    private val rnd = Random()
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()

    private var praiseText: String? = null
    private var praiseColor = 0
    private var praiseStart = 0L

    private var bannerText: String? = null
    private var bannerStart = 0L

    private var combo = 0
    private var comboLabel = ""
    private var comboStart = 0L

    private val pX = FloatArray(CONFETTI_COUNT)
    private val pY = FloatArray(CONFETTI_COUNT)
    private val pVx = FloatArray(CONFETTI_COUNT)
    private val pVy = FloatArray(CONFETTI_COUNT)
    private val pRot = FloatArray(CONFETTI_COUNT)
    private val pVr = FloatArray(CONFETTI_COUNT)
    private val pSize = FloatArray(CONFETTI_COUNT)
    private val pCol = IntArray(CONFETTI_COUNT)
    private var confettiActive = false
    private var confettiStart = 0L
    private var lastFrame = 0L

    init {
        fillPaint.typeface = Typeface.DEFAULT_BOLD
        fillPaint.textAlign = Paint.Align.CENTER
        outlinePaint.typeface = Typeface.DEFAULT_BOLD
        outlinePaint.textAlign = Paint.Align.CENTER
        outlinePaint.style = Paint.Style.STROKE
        outlinePaint.strokeJoin = Paint.Join.ROUND
        boxPaint.style = Paint.Style.FILL
    }

    // ------------------------------------------------------------ public API

    fun reset() {
        praiseText = null
        bannerText = null
        combo = 0
        confettiActive = false
        invalidate()
    }

    fun showPraise(text: String, color: Int) {
        praiseText = text
        praiseColor = color
        praiseStart = SystemClock.uptimeMillis()
        invalidate()
    }

    fun showBanner(text: String) {
        bannerText = text
        bannerStart = SystemClock.uptimeMillis()
        invalidate()
    }

    /** Combo badge shows from x2 upwards; 0 or 1 hides it. */
    fun setCombo(value: Int) {
        if (value != combo) {
            combo = value
            if (value >= 2) {
                comboLabel = "x$value"
                comboStart = SystemClock.uptimeMillis()
            }
        }
        invalidate()
    }

    fun startConfetti() {
        val w = width.toFloat()
        val h = height.toFloat()
        for (i in 0 until CONFETTI_COUNT) {
            pX[i] = rnd.nextFloat() * w
            pY[i] = -rnd.nextFloat() * h * 0.35f
            pVx[i] = (rnd.nextFloat() - 0.5f) * 140f * d
            pVy[i] = (140f + rnd.nextFloat() * 260f) * d
            pRot[i] = rnd.nextFloat() * 360f
            pVr[i] = (rnd.nextFloat() - 0.5f) * 720f
            pSize[i] = (5f + rnd.nextFloat() * 6f) * d
            pCol[i] = CONFETTI_COLORS[rnd.nextInt(CONFETTI_COLORS.size)]
        }
        confettiStart = SystemClock.uptimeMillis()
        lastFrame = confettiStart
        confettiActive = true
        invalidate()
    }

    // --------------------------------------------------------------- drawing

    override fun onDraw(canvas: Canvas) {
        val now = SystemClock.uptimeMillis()
        var animating = false
        if (drawConfetti(canvas, now)) animating = true
        if (drawBanner(canvas, now)) animating = true
        if (drawPraise(canvas, now)) animating = true
        if (drawCombo(canvas, now)) animating = true
        if (animating) postInvalidateOnAnimation()
    }

    private fun drawConfetti(canvas: Canvas, now: Long): Boolean {
        if (!confettiActive) return false
        val dt = ((now - lastFrame) / 1000f).coerceIn(0f, 0.05f)
        lastFrame = now
        for (i in 0 until CONFETTI_COUNT) {
            pVy[i] += 300f * d * dt
            pX[i] += pVx[i] * dt
            pY[i] += pVy[i] * dt
            pRot[i] += pVr[i] * dt
            val s = pSize[i]
            boxPaint.color = pCol[i]
            canvas.save()
            canvas.rotate(pRot[i], pX[i], pY[i])
            canvas.drawRect(pX[i] - s, pY[i] - s * 0.5f, pX[i] + s, pY[i] + s * 0.5f, boxPaint)
            canvas.restore()
        }
        if (now - confettiStart > 2800) confettiActive = false
        return confettiActive
    }

    private fun fade(p: Float): Float =
        if (p < 0.15f) p / 0.15f else if (p > 0.7f) (1f - p) / 0.3f else 1f

    private fun drawPraise(canvas: Canvas, now: Long): Boolean {
        val t = praiseText ?: return false
        val p = (now - praiseStart) / 1100f
        if (p >= 1f) {
            praiseText = null
            return false
        }
        val alpha = (fade(p) * 255f).toInt().coerceIn(0, 255)
        val sc = if (p < 0.2f) 0.6f + 2.0f * p else 1.0f
        val x = width / 2f
        val y = height * 0.14f - p * 40f * d
        fillPaint.textSize = 36f * d
        outlinePaint.textSize = 36f * d
        outlinePaint.strokeWidth = 8f * d
        outlinePaint.color = Color.WHITE
        outlinePaint.alpha = alpha
        fillPaint.color = praiseColor
        fillPaint.alpha = alpha
        canvas.save()
        canvas.scale(sc, sc, x, y)
        canvas.drawText(t, x, y, outlinePaint)
        canvas.drawText(t, x, y, fillPaint)
        canvas.restore()
        return true
    }

    private fun drawBanner(canvas: Canvas, now: Long): Boolean {
        val t = bannerText ?: return false
        val p = (now - bannerStart) / 1500f
        if (p >= 1f) {
            bannerText = null
            return false
        }
        val alpha = (fade(p) * 255f).toInt().coerceIn(0, 255)
        val sc = if (p < 0.2f) 0.7f + 1.5f * p else 1.0f
        val cx = width / 2f
        val cy = height * 0.24f
        fillPaint.textSize = 24f * d
        val tw = fillPaint.measureText(t)
        rect.set(cx - tw / 2f - 20f * d, cy - 26f * d, cx + tw / 2f + 20f * d, cy + 26f * d)
        boxPaint.color = UiColors.CARD
        boxPaint.alpha = alpha
        fillPaint.color = UiColors.TITLE_BROWN
        fillPaint.alpha = alpha
        canvas.save()
        canvas.scale(sc, sc, cx, cy)
        canvas.drawRoundRect(rect, 26f * d, 26f * d, boxPaint)
        canvas.drawText(t, cx, cy + 8.5f * d, fillPaint)
        canvas.restore()
        return true
    }

    private fun drawCombo(canvas: Canvas, now: Long): Boolean {
        if (combo < 2) return false
        val p = (now - comboStart) / 220f
        val sc = if (p < 1f) 1f + 0.35f * (1f - p) else 1f
        val left = 12f * d
        val top = height * 0.30f
        val w = 56f * d
        val h = 34f * d
        rect.set(left, top, left + w, top + h)
        boxPaint.color = UiColors.ORANGE
        boxPaint.alpha = 255
        fillPaint.textSize = 18f * d
        fillPaint.color = Color.WHITE
        fillPaint.alpha = 255
        canvas.save()
        canvas.scale(sc, sc, left + w / 2f, top + h / 2f)
        canvas.drawRoundRect(rect, h / 2f, h / 2f, boxPaint)
        canvas.drawText(comboLabel, left + w / 2f, top + h / 2f + 6.5f * d, fillPaint)
        canvas.restore()
        return p < 1f
    }
}
