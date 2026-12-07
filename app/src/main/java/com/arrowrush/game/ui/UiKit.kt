package com.arrowrush.game.ui

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import com.arrowrush.game.util.SoundManager

/** Small helpers shared by the Phase 6 screens. */
object UiKit {
    const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
    const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

    fun dp(ctx: Context, v: Int): Int = (v * ctx.resources.displayMetrics.density).toInt()

    fun roundBg(ctx: Context, color: Int, radiusDp: Float, strokeColor: Int? = null): GradientDrawable {
        val g = GradientDrawable()
        g.setColor(color)
        g.cornerRadius = radiusDp * ctx.resources.displayMetrics.density
        if (strokeColor != null) g.setStroke(dp(ctx, 1), strokeColor)
        return g
    }

    fun button(ctx: Context, label: String, bg: Int, textColor: Int, action: () -> Unit): Button {
        val b = Button(ctx)
        b.text = label
        b.isAllCaps = false
        b.textSize = 18f
        b.typeface = Typeface.DEFAULT_BOLD
        b.setTextColor(textColor)
        b.background = roundBg(ctx, bg, 28f)
        b.stateListAnimator = null
        b.setOnClickListener {
            SoundManager.play(SoundManager.CLICK)
            action()
        }
        return b
    }

    /** Back arrow on the left, centred title. */
    fun topBar(ctx: Context, title: String, onBack: () -> Unit): FrameLayout {
        val bar = FrameLayout(ctx)
        val back = IconView(ctx, IconView.BACK)
        back.setOnClickListener { onBack() }
        bar.addView(back, FrameLayout.LayoutParams(dp(ctx, 52), dp(ctx, 52),
            Gravity.START or Gravity.CENTER_VERTICAL))
        val t = TextView(ctx)
        t.text = title
        t.textSize = 20f
        t.typeface = Typeface.DEFAULT_BOLD
        t.setTextColor(UiColors.TITLE_BROWN)
        bar.addView(t, FrameLayout.LayoutParams(WRAP, WRAP, Gravity.CENTER))
        return bar
    }

    fun divider(ctx: Context): View {
        val v = View(ctx)
        v.setBackgroundColor(UiColors.LINE)
        v.layoutParams = LinearLayout.LayoutParams(MATCH, dp(ctx, 1))
        return v
    }

    fun switchRow(ctx: Context, label: String, checked: Boolean, onChange: (Boolean) -> Unit): LinearLayout {
        val row = LinearLayout(ctx)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(dp(ctx, 16), 0, dp(ctx, 12), 0)
        row.layoutParams = LinearLayout.LayoutParams(MATCH, dp(ctx, 52))
        val l = TextView(ctx)
        l.text = label
        l.textSize = 16f
        l.setTextColor(UiColors.BROWN)
        row.addView(l, LinearLayout.LayoutParams(0, WRAP, 1f))
        val sw = Switch(ctx)
        val states = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf())
        sw.thumbTintList = ColorStateList(states, intArrayOf(Color.WHITE, Color.WHITE))
        sw.trackTintList = ColorStateList(states, intArrayOf(UiColors.BTN_BROWN, 0xFFC9C0B4.toInt()))
        sw.isChecked = checked
        sw.setOnCheckedChangeListener { _, isChecked -> onChange(isChecked) }
        row.addView(sw, LinearLayout.LayoutParams(WRAP, WRAP))
        return row
    }

    fun chevronRow(ctx: Context, label: String, onClick: () -> Unit): LinearLayout {
        val row = LinearLayout(ctx)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(dp(ctx, 16), 0, dp(ctx, 16), 0)
        row.layoutParams = LinearLayout.LayoutParams(MATCH, dp(ctx, 52))
        row.isClickable = true
        row.setOnClickListener { onClick() }
        val l = TextView(ctx)
        l.text = label
        l.textSize = 16f
        l.setTextColor(UiColors.BROWN)
        row.addView(l, LinearLayout.LayoutParams(0, WRAP, 1f))
        val c = TextView(ctx)
        c.text = "\u203A"
        c.textSize = 26f
        c.setTextColor(UiColors.MUTED)
        row.addView(c, LinearLayout.LayoutParams(WRAP, WRAP))
        return row
    }

    /** White rounded container for a group of rows. */
    fun section(ctx: Context): LinearLayout {
        val s = LinearLayout(ctx)
        s.orientation = LinearLayout.VERTICAL
        s.background = roundBg(ctx, UiColors.CARD, 20f, UiColors.LINE)
        return s
    }
}
