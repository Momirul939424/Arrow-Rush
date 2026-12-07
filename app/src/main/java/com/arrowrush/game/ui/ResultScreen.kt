package com.arrowrush.game.ui

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.arrowrush.game.game.LevelResult
import com.arrowrush.game.game.LevelStats
import com.arrowrush.game.util.SoundManager

/** Result card shown after a level is cleared. */
class ResultScreen(
    context: Context,
    private val result: LevelResult,
    private val stats: LevelStats,
    private val todayCount: Int,
    private val onNext: () -> Unit,
    private val onHome: () -> Unit,
    private val nextLabel: String = "Next Level",
    private val showDots: Boolean = true
) : FrameLayout(context) {

    companion object {
        private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
        private const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
    }

    private val d = resources.displayMetrics.density
    private val stars = StarsView(context)
    private val card = LinearLayout(context)
    private val scoreText = TextView(context)
    private var scoreAnimator: ValueAnimator? = null

    private fun dp(v: Int): Int = (v * d).toInt()

    init {
        val master = result.isMaster
        background = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            if (master) intArrayOf(UiColors.MASTER_TOP, UiColors.MASTER_BOTTOM)
            else intArrayOf(UiColors.RESULT_TOP, UiColors.RESULT_BOTTOM)
        )
        isClickable = true

        val scroll = ScrollView(context)
        scroll.isFillViewport = true
        addView(scroll, FrameLayout.LayoutParams(MATCH, MATCH))

        val col = LinearLayout(context)
        col.orientation = LinearLayout.VERTICAL
        col.gravity = Gravity.CENTER
        col.setPadding(0, dp(24), 0, dp(24))
        scroll.addView(col, FrameLayout.LayoutParams(MATCH, WRAP))

        // ---- card with stars on top
        val cardWrap = FrameLayout(context)
        col.addView(cardWrap, LinearLayout.LayoutParams(dp(320), WRAP))

        card.orientation = LinearLayout.VERTICAL
        card.setPadding(dp(20), dp(58), dp(20), dp(18))
        val cardBg = GradientDrawable()
        cardBg.setColor(Color.WHITE)
        cardBg.cornerRadius = 28f * d
        card.background = cardBg
        val cardLp = FrameLayout.LayoutParams(MATCH, WRAP)
        cardLp.topMargin = dp(44)
        cardWrap.addView(card, cardLp)
        cardWrap.addView(stars, FrameLayout.LayoutParams(MATCH, dp(100), Gravity.TOP or Gravity.CENTER_HORIZONTAL))

        val title = TextView(context)
        title.text = result.title
        title.textSize = 26f
        title.typeface = Typeface.DEFAULT_BOLD
        title.gravity = Gravity.CENTER
        title.setTextColor(if (master) UiColors.PURPLE else UiColors.BROWN)
        val titleLp = LinearLayout.LayoutParams(MATCH, WRAP)
        titleLp.bottomMargin = dp(10)
        card.addView(title, titleLp)

        card.addView(row("Difficulty", valueText(result.difficulty,
            if (result.isHard) UiColors.PURPLE else UiColors.BROWN)))
        card.addView(divider())
        card.addView(row("Time", valueText(result.timeText, UiColors.BROWN)))
        card.addView(divider())
        scoreText.text = "0"
        scoreText.textSize = 16f
        scoreText.typeface = Typeface.DEFAULT_BOLD
        scoreText.setTextColor(UiColors.BROWN)
        card.addView(row("Score", scoreText))
        card.addView(divider())
        card.addView(row("Today's Levels", valueText(todayCount.toString(), UiColors.BROWN)))

        // ---- accuracy / mistakes / hints strip
        val strip = LinearLayout(context)
        strip.orientation = LinearLayout.HORIZONTAL
        strip.setPadding(dp(8), dp(10), dp(8), dp(10))
        val stripBg = GradientDrawable()
        stripBg.setColor(UiColors.STRIP)
        stripBg.cornerRadius = 18f * d
        strip.background = stripBg
        strip.addView(stat("Accuracy", "${result.accuracy}%"), LinearLayout.LayoutParams(0, WRAP, 1f))
        strip.addView(stat("Mistakes", stats.mistakes.toString()), LinearLayout.LayoutParams(0, WRAP, 1f))
        strip.addView(stat("Hints", stats.hints.toString()), LinearLayout.LayoutParams(0, WRAP, 1f))
        val stripLp = LinearLayout.LayoutParams(MATCH, WRAP)
        stripLp.topMargin = dp(14)
        card.addView(strip, stripLp)

        // ---- level dots
        val dots = LevelDotsView(context)
        dots.setLevel(stats.level, 5)
        val dotsLp = LinearLayout.LayoutParams(dp(300), dp(44))
        dotsLp.topMargin = dp(20)
        if (showDots) col.addView(dots, dotsLp)

        // ---- buttons
        val nextLp = LinearLayout.LayoutParams(dp(300), dp(56))
        nextLp.topMargin = dp(18)
        col.addView(button(nextLabel, if (master) UiColors.PURPLE else UiColors.BTN_BROWN,
            Color.WHITE) { onNext() }, nextLp)
        val homeLp = LinearLayout.LayoutParams(dp(300), dp(52))
        homeLp.topMargin = dp(10)
        col.addView(button("Home", UiColors.BTN_LIGHT, UiColors.BROWN) { onHome() }, homeLp)
    }

    // ---------------------------------------------------------------- helpers

    private fun valueText(text: String, color: Int): TextView {
        val t = TextView(context)
        t.text = text
        t.textSize = 16f
        t.typeface = Typeface.DEFAULT_BOLD
        t.setTextColor(color)
        return t
    }

    private fun row(label: String, value: View): LinearLayout {
        val r = LinearLayout(context)
        r.orientation = LinearLayout.HORIZONTAL
        r.gravity = Gravity.CENTER_VERTICAL
        val l = TextView(context)
        l.text = label
        l.textSize = 15f
        l.setTextColor(UiColors.MUTED)
        r.addView(l, LinearLayout.LayoutParams(0, WRAP, 1f))
        r.addView(value, LinearLayout.LayoutParams(WRAP, WRAP))
        r.layoutParams = LinearLayout.LayoutParams(MATCH, dp(40))
        return r
    }

    private fun divider(): View {
        val v = View(context)
        v.setBackgroundColor(UiColors.LINE)
        v.layoutParams = LinearLayout.LayoutParams(MATCH, dp(1))
        return v
    }

    private fun stat(label: String, value: String): LinearLayout {
        val c = LinearLayout(context)
        c.orientation = LinearLayout.VERTICAL
        c.gravity = Gravity.CENTER
        val v = TextView(context)
        v.text = value
        v.textSize = 18f
        v.typeface = Typeface.DEFAULT_BOLD
        v.setTextColor(UiColors.BROWN)
        v.gravity = Gravity.CENTER
        val l = TextView(context)
        l.text = label
        l.textSize = 11f
        l.setTextColor(UiColors.MUTED)
        l.gravity = Gravity.CENTER
        c.addView(v, LinearLayout.LayoutParams(WRAP, WRAP))
        c.addView(l, LinearLayout.LayoutParams(WRAP, WRAP))
        return c
    }

    private fun button(label: String, bgColor: Int, textColor: Int, action: () -> Unit): Button {
        val b = Button(context)
        b.text = label
        b.isAllCaps = false
        b.textSize = 18f
        b.typeface = Typeface.DEFAULT_BOLD
        b.setTextColor(textColor)
        val bg = GradientDrawable()
        bg.cornerRadius = 28f * d
        bg.setColor(bgColor)
        b.background = bg
        b.stateListAnimator = null
        b.setOnClickListener {
            SoundManager.play(SoundManager.CLICK)
            action()
        }
        return b
    }

    // -------------------------------------------------------------- animation

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        card.alpha = 0f
        card.translationY = dp(60).toFloat()
        card.animate().alpha(1f).translationY(0f).setDuration(380)
            .setInterpolator(DecelerateInterpolator()).start()
        stars.play(result.stars)

        val anim = ValueAnimator.ofInt(0, result.score)
        anim.duration = 900
        anim.startDelay = 400
        anim.addUpdateListener { scoreText.text = (it.animatedValue as Int).toString() }
        anim.start()
        scoreAnimator = anim
    }

    override fun onDetachedFromWindow() {
        scoreAnimator?.cancel()
        scoreAnimator = null
        super.onDetachedFromWindow()
    }
}
