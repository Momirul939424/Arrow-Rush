package com.arrowrush.game.ui

import android.content.Context
import android.graphics.Typeface
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.arrowrush.game.data.SessionState
import com.arrowrush.game.game.DailyChallenge
import com.arrowrush.game.util.TimeUtil
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Daily Challenge: today's level is built from the date. */
class DailyScreen(
    context: Context,
    private val onBack: () -> Unit,
    private val onPlay: () -> Unit
) : FrameLayout(context) {

    private fun dp(v: Int): Int = UiKit.dp(context, v)

    init {
        setBackgroundColor(UiColors.CREAM)
        val dayId = TimeUtil.dayId()
        val spec = DailyChallenge.specFor(dayId)
        val done = SessionState.dailyDoneDay == dayId

        addView(UiKit.topBar(context, "Daily Challenge", onBack),
            FrameLayout.LayoutParams(UiKit.MATCH, dp(56), Gravity.TOP))

        val col = LinearLayout(context)
        col.orientation = LinearLayout.VERTICAL
        col.gravity = Gravity.CENTER_HORIZONTAL
        addView(col, FrameLayout.LayoutParams(UiKit.MATCH, UiKit.WRAP, Gravity.CENTER))

        val icon = IconView(context, IconView.CALENDAR)
        icon.isClickable = false
        col.addView(icon, LinearLayout.LayoutParams(dp(96), dp(96)))

        val date = TextView(context)
        date.text = SimpleDateFormat("d MMM yyyy", Locale.ENGLISH).format(Date())
        date.textSize = 26f
        date.typeface = Typeface.DEFAULT_BOLD
        date.setTextColor(UiColors.BROWN)
        val dLp = LinearLayout.LayoutParams(UiKit.WRAP, UiKit.WRAP)
        dLp.topMargin = dp(12)
        col.addView(date, dLp)

        val info = TextView(context)
        info.text = "Today's board: ${spec.cols} x ${spec.rows}, ${spec.shape.name.lowercase(Locale.ENGLISH)} shape"
        info.textSize = 15f
        info.setTextColor(UiColors.MUTED)
        val iLp = LinearLayout.LayoutParams(UiKit.WRAP, UiKit.WRAP)
        iLp.topMargin = dp(6)
        col.addView(info, iLp)

        val status = TextView(context)
        status.text = if (done) "Completed today \u2022 ${SessionState.dailyStars} star(s)"
        else "A new level every day. Can you clear it?"
        status.textSize = 15f
        status.typeface = Typeface.DEFAULT_BOLD
        status.setTextColor(if (done) UiColors.GREEN else UiColors.TITLE_BROWN)
        status.gravity = Gravity.CENTER
        val sLp = LinearLayout.LayoutParams(UiKit.WRAP, UiKit.WRAP)
        sLp.topMargin = dp(18)
        col.addView(status, sLp)

        val play = UiKit.button(context, if (done) "Play again" else "Play",
            UiColors.PURPLE, 0xFFFFFFFF.toInt()) { onPlay() }
        val pLp = LinearLayout.LayoutParams(dp(260), dp(60))
        pLp.topMargin = dp(28)
        col.addView(play, pLp)
    }
}
