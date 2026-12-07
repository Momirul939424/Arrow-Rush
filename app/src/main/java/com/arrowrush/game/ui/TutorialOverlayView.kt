package com.arrowrush.game.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.SystemClock
import android.view.View

/**
 * Tutorial for the first levels: a hand icon taps an arrow that can leave,
 * with the text "Tap the arrow to slide it out". Never consumes touches.
 */
class TutorialOverlayView(context: Context) : View(context) {

    var active: Boolean = false
        set(value) {
            field = value
            invalidate()
        }

    /** Returns the tap point in this view's coordinates, or null to hide the hand. */
    var targetProvider: (() -> FloatArray?)? = null

    private val d = resources.displayMetrics.density
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG)
    private val text = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()

    init {
        stroke.style = Paint.Style.STROKE
        stroke.strokeJoin = Paint.Join.ROUND
        text.typeface = Typeface.DEFAULT_BOLD
        text.textAlign = Paint.Align.CENTER
        text.textSize = 15f * d
        text.color = UiColors.BROWN
    }

    override fun onDraw(canvas: Canvas) {
        if (!active) return
        val target = targetProvider?.invoke()
        if (target == null) {
            postInvalidateOnAnimation()
            return
        }
        val now = SystemClock.uptimeMillis()
        val p = (now % 1400L) / 1400f

        // ---- instruction pill
        val msg = "Tap the arrow to slide it out"
        val tw = text.measureText(msg)
        val cx = width / 2f
        val cy = height * 0.16f
        rect.set(cx - tw / 2f - 18f * d, cy - 22f * d, cx + tw / 2f + 18f * d, cy + 22f * d)
        fill.style = Paint.Style.FILL
        fill.color = UiColors.CARD
        canvas.drawRoundRect(rect, 22f * d, 22f * d, fill)
        stroke.color = UiColors.LINE
        stroke.strokeWidth = 1.5f * d
        canvas.drawRoundRect(rect, 22f * d, 22f * d, stroke)
        canvas.drawText(msg, cx, cy + 5.5f * d, text)

        // ---- tap ripple
        val x = target[0]
        val y = target[1]
        if (p in 0.35f..0.8f) {
            val k = (p - 0.35f) / 0.45f
            stroke.color = UiColors.ORANGE
            stroke.alpha = ((1f - k) * 255f).toInt().coerceIn(0, 255)
            stroke.strokeWidth = 3f * d
            canvas.drawCircle(x, y, (8f + 26f * k) * d, stroke)
        }

        // ---- hand (fingertip at the tap point)
        val offset = if (p < 0.35f) 22f * d * (1f - p / 0.35f)
        else if (p < 0.55f) 0f
        else 22f * d * ((p - 0.55f) / 0.45f)
        val scale = if (p in 0.35f..0.55f) 0.92f else 1f
        canvas.save()
        canvas.translate(x, y + offset)
        canvas.scale(scale, scale)
        fill.color = UiColors.CARD
        stroke.color = UiColors.BROWN
        stroke.alpha = 255
        stroke.strokeWidth = 2.5f * d
        // palm
        rect.set(-19f * d, 26f * d, 19f * d, 62f * d)
        canvas.drawRoundRect(rect, 12f * d, 12f * d, fill)
        canvas.drawRoundRect(rect, 12f * d, 12f * d, stroke)
        // thumb
        rect.set(-28f * d, 32f * d, -12f * d, 50f * d)
        canvas.drawRoundRect(rect, 8f * d, 8f * d, fill)
        canvas.drawRoundRect(rect, 8f * d, 8f * d, stroke)
        // finger
        rect.set(-7f * d, 0f, 7f * d, 40f * d)
        canvas.drawRoundRect(rect, 7f * d, 7f * d, fill)
        canvas.drawRoundRect(rect, 7f * d, 7f * d, stroke)
        canvas.restore()

        postInvalidateOnAnimation()
    }
}
