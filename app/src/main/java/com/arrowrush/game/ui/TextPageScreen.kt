package com.arrowrush.game.ui

import android.content.Context
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** A simple scrolling text page (Privacy Policy, Terms of Service). */
class TextPageScreen(
    context: Context,
    title: String,
    body: String,
    onBack: () -> Unit
) : FrameLayout(context) {

    init {
        setBackgroundColor(UiColors.CREAM)
        val col = LinearLayout(context)
        col.orientation = LinearLayout.VERTICAL
        addView(col, FrameLayout.LayoutParams(UiKit.MATCH, UiKit.MATCH))
        col.addView(UiKit.topBar(context, title, onBack),
            LinearLayout.LayoutParams(UiKit.MATCH, UiKit.dp(context, 56)))

        val scroll = ScrollView(context)
        val text = TextView(context)
        text.text = body
        text.textSize = 15f
        text.setLineSpacing(0f, 1.2f)
        text.setTextColor(UiColors.BROWN)
        val p = UiKit.dp(context, 20)
        text.setPadding(p, p / 2, p, p * 2)
        scroll.addView(text, FrameLayout.LayoutParams(UiKit.MATCH, UiKit.WRAP))
        col.addView(scroll, LinearLayout.LayoutParams(UiKit.MATCH, 0, 1f))
    }
}
