package com.arrowrush.game.ui

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.arrowrush.game.data.SessionState
import com.arrowrush.game.game.LeagueEngine
import com.arrowrush.game.util.SoundManager
import com.arrowrush.game.util.TimeUtil

/** Home: coins, settings, game logo, level dots, Play, League and Daily Challenge cards. */
class HomeScreen(context: Context) : FrameLayout(context) {

    interface Host {
        fun onPlay(level: Int)
        fun onLeague()
        fun onDaily()
        fun onSettings()
    }

    companion object {
        private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
        private const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
        const val DAILY_UNLOCK_LEVEL = 20
    }

    var host: Host? = null

    private val d = resources.displayMetrics.density
    private val handler = Handler(Looper.getMainLooper())
    private val leagueSub = TextView(context)
    private val ticker = object : Runnable {
        override fun run() {
            updateCountdown()
            handler.postDelayed(this, 30_000L)
        }
    }

    private fun dp(v: Int): Int = (v * d).toInt()

    private fun spacer(weight: Float): View {
        val v = View(context)
        v.layoutParams = LinearLayout.LayoutParams(MATCH, 0, weight)
        return v
    }

    init {
        setBackgroundColor(UiColors.CREAM)
        val cur = SessionState.currentLevel

        val column = LinearLayout(context)
        column.orientation = LinearLayout.VERTICAL
        column.setPadding(dp(16), dp(8), dp(16), dp(24))
        addView(column, FrameLayout.LayoutParams(MATCH, MATCH))

        // ---- top row: coins (left), settings (right)
        val top = FrameLayout(context)
        column.addView(top, LinearLayout.LayoutParams(MATCH, dp(52)))

        val chip = LinearLayout(context)
        chip.orientation = LinearLayout.HORIZONTAL
        chip.gravity = Gravity.CENTER_VERTICAL
        chip.setPadding(dp(8), 0, dp(16), 0)
        val chipBg = GradientDrawable()
        chipBg.setColor(UiColors.CARD)
        chipBg.cornerRadius = 22f * d
        chipBg.setStroke(dp(1), UiColors.LINE)
        chip.background = chipBg
        val coin = IconView(context, IconView.COIN)
        coin.isClickable = false
        chip.addView(coin, LinearLayout.LayoutParams(dp(32), dp(32)))
        val coinText = TextView(context)
        coinText.text = SessionState.coins.toString()
        coinText.textSize = 16f
        coinText.typeface = Typeface.DEFAULT_BOLD
        coinText.setTextColor(UiColors.BROWN)
        chip.addView(coinText, LinearLayout.LayoutParams(WRAP, WRAP))
        top.addView(chip, FrameLayout.LayoutParams(WRAP, dp(40), Gravity.START or Gravity.CENTER_VERTICAL))

        val gear = IconView(context, IconView.GEAR)
        gear.setOnClickListener { host?.onSettings() }
        top.addView(gear, FrameLayout.LayoutParams(dp(52), dp(52), Gravity.END or Gravity.CENTER_VERTICAL))

        // ---- logo and level progress dots
        column.addView(spacer(1f))
        column.addView(TitleLogoView(context), LinearLayout.LayoutParams(MATCH, dp(170)))
        val dots = LevelDotsView(context)
        dots.setWindow(maxOf(1, cur - 2), 5, cur)
        val dotsLp = LinearLayout.LayoutParams(MATCH, dp(48))
        dotsLp.topMargin = dp(16)
        column.addView(dots, dotsLp)
        column.addView(spacer(1f))

        // ---- play button
        val play = Button(context)
        play.text = if (cur >= 5) "Hard \u00B7 Level $cur" else "Level $cur"
        play.isAllCaps = false
        play.textSize = 22f
        play.typeface = Typeface.DEFAULT_BOLD
        play.setTextColor(0xFFFFFFFF.toInt())
        val playBg = GradientDrawable()
        playBg.setColor(UiColors.PURPLE)
        playBg.cornerRadius = 36f * d
        play.background = playBg
        play.stateListAnimator = null
        play.setOnClickListener {
            SoundManager.play(SoundManager.CLICK)
            host?.onPlay(cur)
        }
        val playLp = LinearLayout.LayoutParams(dp(280), dp(72))
        playLp.gravity = Gravity.CENTER_HORIZONTAL
        column.addView(play, playLp)
        column.addView(spacer(1.2f))

        // ---- cards: League (left), Daily Challenge (right)
        val cards = LinearLayout(context)
        cards.orientation = LinearLayout.HORIZONTAL
        column.addView(cards, LinearLayout.LayoutParams(MATCH, dp(124)))

        leagueSub.text = ""
        val league = makeCard(IconView.TROPHY, LeagueEngine.TIER_NAMES[SessionState.league.tier] + " League", leagueSub, false) { host?.onLeague() }
        val leagueLp = LinearLayout.LayoutParams(0, MATCH, 1f)
        leagueLp.rightMargin = dp(8)
        cards.addView(league, leagueLp)

        val dailySub = TextView(context)
        val locked = cur < DAILY_UNLOCK_LEVEL
        dailySub.text = if (locked) "Unlocks at Lv.$DAILY_UNLOCK_LEVEL"
        else if (SessionState.dailyDoneDay == TimeUtil.dayId()) "Completed today"
        else "Play today's level"
        val daily = makeCard(if (locked) IconView.LOCK else IconView.CALENDAR,
            "Daily Challenge", dailySub, locked) {
            host?.onDaily()
        }
        val dailyLp = LinearLayout.LayoutParams(0, MATCH, 1f)
        dailyLp.leftMargin = dp(8)
        cards.addView(daily, dailyLp)
    }

    private fun makeCard(
        iconKind: Int,
        title: String,
        sub: TextView,
        dim: Boolean,
        onClick: () -> Unit
    ): LinearLayout {
        val card = LinearLayout(context)
        card.orientation = LinearLayout.VERTICAL
        card.gravity = Gravity.CENTER
        card.setPadding(dp(10), dp(10), dp(10), dp(10))
        val bg = GradientDrawable()
        bg.setColor(UiColors.CARD)
        bg.cornerRadius = 22f * d
        bg.setStroke(dp(1), UiColors.LINE)
        card.background = bg
        card.isClickable = true
        card.alpha = if (dim) 0.75f else 1f
        card.setOnClickListener { onClick() }

        val icon = IconView(context, iconKind)
        icon.isClickable = false
        card.addView(icon, LinearLayout.LayoutParams(dp(44), dp(44)))

        val t = TextView(context)
        t.text = title
        t.textSize = 15f
        t.typeface = Typeface.DEFAULT_BOLD
        t.setTextColor(UiColors.BROWN)
        t.gravity = Gravity.CENTER
        card.addView(t, LinearLayout.LayoutParams(WRAP, WRAP))

        sub.textSize = 12f
        sub.setTextColor(UiColors.MUTED)
        sub.gravity = Gravity.CENTER
        val subLp = LinearLayout.LayoutParams(WRAP, WRAP)
        subLp.topMargin = dp(2)
        card.addView(sub, subLp)
        return card
    }

    private fun updateCountdown() {
        leagueSub.text = "Ends in " + TimeUtil.formatCountdown(TimeUtil.millisUntilWeekEnd())
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        ticker.run()
    }

    override fun onDetachedFromWindow() {
        handler.removeCallbacks(ticker)
        super.onDetachedFromWindow()
    }
}
