package com.arrowrush.game.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View
import com.arrowrush.game.util.SoundManager
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** A tappable icon drawn with Canvas (no image files, no copyrighted assets). */
class IconView(context: Context, private val kind: Int) : View(context) {

    companion object {
        const val BACK = 0
        const val GEAR = 1
        const val PALETTE = 2
        const val BULB = 3
        const val TROPHY = 4
        const val LOCK = 5
        const val COIN = 6
        const val CALENDAR = 7
    }

    /** Small round number badge in the top-right corner (e.g. hints left). */
    var badge: String? = null
        set(value) {
            field = value
            invalidate()
        }

    var dimmed: Boolean = false
        set(value) {
            field = value
            invalidate()
        }

    var iconColor: Int = UiColors.BROWN
        set(value) {
            field = value
            invalidate()
        }

    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG)
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val text = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val rect = RectF()

    init {
        stroke.style = Paint.Style.STROKE
        stroke.strokeCap = Paint.Cap.ROUND
        stroke.strokeJoin = Paint.Join.ROUND
        fill.style = Paint.Style.FILL
        text.textAlign = Paint.Align.CENTER
        text.isFakeBoldText = true
        text.color = Color.WHITE
        isClickable = true
    }

    override fun setPressed(pressed: Boolean) {
        super.setPressed(pressed)
        alpha = if (pressed) 0.55f else 1f
    }

    override fun performClick(): Boolean {
        SoundManager.play(SoundManager.CLICK)
        return super.performClick()
    }

    override fun onDraw(canvas: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val s = min(width, height) * 0.28f
        val c = if (dimmed) (iconColor and 0x00FFFFFF) or 0x66000000 else iconColor
        stroke.color = c
        fill.color = c
        stroke.strokeWidth = s * 0.16f

        when (kind) {
            BACK -> {
                canvas.drawLine(cx + s, cy, cx - s, cy, stroke)
                canvas.drawLine(cx - s, cy, cx - s * 0.2f, cy - s * 0.8f, stroke)
                canvas.drawLine(cx - s, cy, cx - s * 0.2f, cy + s * 0.8f, stroke)
            }
            GEAR -> {
                path.rewind()
                for (i in 0..5) {
                    val a = PI / 3.0 * i + PI / 6.0
                    val x = cx + s * 1.05f * cos(a).toFloat()
                    val y = cy + s * 1.05f * sin(a).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                canvas.drawPath(path, stroke)
                canvas.drawCircle(cx, cy, s * 0.42f, stroke)
            }
            PALETTE -> {
                canvas.drawCircle(cx, cy, s * 1.05f, stroke)
                for (k in 0..3) {
                    val a = (-150.0 + 40.0 * k) * PI / 180.0
                    val x = cx + s * 0.55f * cos(a).toFloat()
                    val y = cy + s * 0.55f * sin(a).toFloat()
                    canvas.drawCircle(x, y, s * 0.12f, fill)
                }
            }
            BULB -> {
                canvas.drawCircle(cx, cy - s * 0.25f, s * 0.7f, stroke)
                canvas.drawLine(cx - s * 0.3f, cy + s * 0.7f, cx + s * 0.3f, cy + s * 0.7f, stroke)
                canvas.drawLine(cx - s * 0.22f, cy + s * 1.0f, cx + s * 0.22f, cy + s * 1.0f, stroke)
            }
            TROPHY -> {
                // cup
                path.rewind()
                path.moveTo(cx - s * 0.8f, cy - s * 0.9f)
                path.quadTo(cx - s * 0.8f, cy + s * 0.3f, cx, cy + s * 0.3f)
                path.quadTo(cx + s * 0.8f, cy + s * 0.3f, cx + s * 0.8f, cy - s * 0.9f)
                path.close()
                fill.color = if (dimmed) c else UiColors.GOLD
                canvas.drawPath(path, fill)
                canvas.drawPath(path, stroke)
                // handles
                canvas.drawLine(cx - s * 0.8f, cy - s * 0.7f, cx - s * 1.25f, cy - s * 0.7f, stroke)
                canvas.drawLine(cx - s * 1.25f, cy - s * 0.7f, cx - s * 1.0f, cy - s * 0.1f, stroke)
                canvas.drawLine(cx + s * 0.8f, cy - s * 0.7f, cx + s * 1.25f, cy - s * 0.7f, stroke)
                canvas.drawLine(cx + s * 1.25f, cy - s * 0.7f, cx + s * 1.0f, cy - s * 0.1f, stroke)
                // stem and base
                canvas.drawLine(cx, cy + s * 0.3f, cx, cy + s * 0.75f, stroke)
                canvas.drawLine(cx - s * 0.5f, cy + s * 0.95f, cx + s * 0.5f, cy + s * 0.95f, stroke)
            }
            LOCK -> {
                rect.set(cx - s * 0.75f, cy - s * 0.05f, cx + s * 0.75f, cy + s * 0.95f)
                canvas.drawRoundRect(rect, s * 0.2f, s * 0.2f, fill)
                rect.set(cx - s * 0.45f, cy - s * 0.95f, cx + s * 0.45f, cy + s * 0.15f)
                canvas.drawArc(rect, 180f, 180f, false, stroke)
                canvas.drawLine(cx - s * 0.45f, cy - s * 0.4f, cx - s * 0.45f, cy + s * 0.0f, stroke)
                canvas.drawLine(cx + s * 0.45f, cy - s * 0.4f, cx + s * 0.45f, cy + s * 0.0f, stroke)
                fill.color = UiColors.CARD
                canvas.drawCircle(cx, cy + s * 0.4f, s * 0.13f, fill)
            }
            COIN -> {
                fill.color = UiColors.GOLD
                canvas.drawCircle(cx, cy, s * 1.0f, fill)
                stroke.color = UiColors.STAR_EDGE
                canvas.drawCircle(cx, cy, s * 1.0f, stroke)
                canvas.drawCircle(cx, cy, s * 0.55f, stroke)
            }
            CALENDAR -> {
                rect.set(cx - s * 0.95f, cy - s * 0.75f, cx + s * 0.95f, cy + s * 0.95f)
                canvas.drawRoundRect(rect, s * 0.2f, s * 0.2f, stroke)
                canvas.drawLine(cx - s * 0.95f, cy - s * 0.2f, cx + s * 0.95f, cy - s * 0.2f, stroke)
                canvas.drawLine(cx - s * 0.45f, cy - s * 1.0f, cx - s * 0.45f, cy - s * 0.55f, stroke)
                canvas.drawLine(cx + s * 0.45f, cy - s * 1.0f, cx + s * 0.45f, cy - s * 0.55f, stroke)
                canvas.drawCircle(cx - s * 0.4f, cy + s * 0.35f, s * 0.12f, fill)
                canvas.drawCircle(cx + s * 0.4f, cy + s * 0.35f, s * 0.12f, fill)
            }
        }

        val b = badge
        if (b != null) {
            val r = min(width, height) * 0.2f
            val bx = cx + s * 1.0f
            val by = cy - s * 1.0f
            fill.color = UiColors.PURPLE
            canvas.drawCircle(bx, by, r, fill)
            text.textSize = r * 1.3f
            canvas.drawText(b, bx, by + r * 0.45f, text)
        }
    }
}
