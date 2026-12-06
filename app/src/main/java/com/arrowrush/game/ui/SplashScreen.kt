package com.arrowrush.game.ui

import android.content.Context
import android.graphics.Typeface
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.arrowrush.game.R

/** Studio splash: logo + studio name, fades in. */
class SplashScreen(context: Context) : FrameLayout(context) {

    private val d = resources.displayMetrics.density
    private val content = LinearLayout(context)

    init {
        setBackgroundColor(UiColors.CREAM)
        content.orientation = LinearLayout.VERTICAL
        content.gravity = Gravity.CENTER_HORIZONTAL

        content.addView(StudioLogoView(context), LinearLayout.LayoutParams((120 * d).toInt(), (120 * d).toInt()))

        val name = TextView(context)
        name.text = context.getString(R.string.studio_name)
        name.textSize = 18f
        name.typeface = Typeface.DEFAULT_BOLD
        name.letterSpacing = 0.12f
        name.setTextColor(UiColors.BROWN)
        name.gravity = Gravity.CENTER
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.topMargin = (18 * d).toInt()
        content.addView(name, lp)

        addView(content, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER))
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        content.alpha = 0f
        content.scaleX = 0.9f
        content.scaleY = 0.9f
        content.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(650).start()
    }
}
