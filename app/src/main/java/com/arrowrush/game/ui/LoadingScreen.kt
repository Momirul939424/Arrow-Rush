package com.arrowrush.game.ui

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import java.util.Random

/** Loading screen: game logo, spinner and a random tip. */
class LoadingScreen(context: Context) : FrameLayout(context) {

    companion object {
        private val TIPS = arrayOf(
            "Look ahead before you tap.",
            "Arrows near the edge usually leave first.",
            "Red means something is in the way.",
            "Zoom out to see the whole board.",
            "Stuck? A hint always shows a safe arrow.",
            "Plan two taps ahead for a big combo.",
            "Long arrows are patient, short ones are quick."
        )
    }

    init {
        val d = resources.displayMetrics.density
        setBackgroundColor(UiColors.CREAM)

        val col = LinearLayout(context)
        col.orientation = LinearLayout.VERTICAL
        col.gravity = Gravity.CENTER_HORIZONTAL
        col.addView(TitleLogoView(context), LinearLayout.LayoutParams((300 * d).toInt(), (170 * d).toInt()))

        val spinner = ProgressBar(context, null, android.R.attr.progressBarStyleSmall)
        spinner.isIndeterminate = true
        spinner.indeterminateTintList = ColorStateList.valueOf(UiColors.TITLE_BROWN)
        val sp = LinearLayout.LayoutParams((36 * d).toInt(), (36 * d).toInt())
        sp.topMargin = (20 * d).toInt()
        col.addView(spinner, sp)

        addView(col, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER))

        val tip = TextView(context)
        tip.text = TIPS[Random().nextInt(TIPS.size)]
        tip.textSize = 15f
        tip.typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
        tip.setTextColor(UiColors.MUTED)
        tip.gravity = Gravity.CENTER
        val tlp = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM)
        tlp.bottomMargin = (64 * d).toInt()
        tlp.leftMargin = (32 * d).toInt()
        tlp.rightMargin = (32 * d).toInt()
        addView(tip, tlp)
    }
}
