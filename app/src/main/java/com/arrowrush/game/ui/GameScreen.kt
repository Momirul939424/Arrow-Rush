package com.arrowrush.game.ui

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.arrowrush.game.data.SessionState
import com.arrowrush.game.game.Level
import com.arrowrush.game.game.LevelGenerator
import com.arrowrush.game.game.LevelStats
import com.arrowrush.game.game.ResultCalculator

/**
 * The whole game screen: top bar, lives, hint button, board, effects and dialogs.
 * The host (an Activity) only handles navigation.
 */
class GameScreen(context: Context) : FrameLayout(context) {

    interface Host {
        fun onBack()
        fun onHome()
        fun onNextLevel(next: Int, stats: LevelStats)
        fun onPalette()
        fun onSettings()
    }

    companion object {
        private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
        private const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
        private const val FREE_HINTS = 3
    }

    var host: Host? = null

    private val d = resources.displayMetrics.density
    private val handler = Handler(Looper.getMainLooper())

    private val gameView = GameView(context)
    private val overlay = FxOverlayView(context)
    private val title = TextView(context)
    private val hardTag = TextView(context)
    private val livesView = LivesView(context)
    private val hintBtn = IconView(context, IconView.BULB)
    private var dialog: View? = null

    // Level state
    private var levelNo = 1
    private var token = 0
    private var hintsLeft = FREE_HINTS
    private var streak = 0
    private var correct = 0
    private var bestCombo = 0
    private var comboBonus = 0
    private var halfShown = false
    private var eagleShown = false
    private var levelStartMs = 0L
    private val tapTimes = LongArray(5)
    private var tapIdx = 0
    private var lastLightning = 0L

    private fun dp(v: Int): Int = (v * d).toInt()

    init {
        setBackgroundColor(UiColors.CREAM)

        val column = LinearLayout(context)
        column.orientation = LinearLayout.VERTICAL
        addView(column, FrameLayout.LayoutParams(MATCH, MATCH))

        // ---- top bar
        val bar = FrameLayout(context)
        column.addView(bar, LinearLayout.LayoutParams(MATCH, dp(56)))

        val back = IconView(context, IconView.BACK)
        back.setOnClickListener { host?.onBack() }
        bar.addView(back, FrameLayout.LayoutParams(dp(52), dp(52), Gravity.START or Gravity.CENTER_VERTICAL))

        val center = LinearLayout(context)
        center.orientation = LinearLayout.VERTICAL
        center.gravity = Gravity.CENTER_HORIZONTAL
        title.textSize = 20f
        title.typeface = Typeface.DEFAULT_BOLD
        title.setTextColor(UiColors.TITLE_BROWN)
        hardTag.text = "Hard"
        hardTag.textSize = 12f
        hardTag.typeface = Typeface.DEFAULT_BOLD
        hardTag.setTextColor(UiColors.PURPLE)
        hardTag.gravity = Gravity.CENTER
        center.addView(title, LinearLayout.LayoutParams(WRAP, WRAP))
        center.addView(hardTag, LinearLayout.LayoutParams(WRAP, WRAP))
        bar.addView(center, FrameLayout.LayoutParams(WRAP, WRAP, Gravity.CENTER))

        val right = LinearLayout(context)
        right.orientation = LinearLayout.HORIZONTAL
        val palette = IconView(context, IconView.PALETTE)
        palette.setOnClickListener { host?.onPalette() }
        val gear = IconView(context, IconView.GEAR)
        gear.setOnClickListener { host?.onSettings() }
        right.addView(palette, LinearLayout.LayoutParams(dp(48), dp(52)))
        right.addView(gear, LinearLayout.LayoutParams(dp(48), dp(52)))
        bar.addView(right, FrameLayout.LayoutParams(WRAP, WRAP, Gravity.END or Gravity.CENTER_VERTICAL))

        // ---- lives + hint row
        val row = FrameLayout(context)
        column.addView(row, LinearLayout.LayoutParams(MATCH, dp(44)))
        val livesLp = FrameLayout.LayoutParams(dp(100), dp(40), Gravity.START or Gravity.CENTER_VERTICAL)
        livesLp.leftMargin = dp(8)
        row.addView(livesView, livesLp)
        hintBtn.setOnClickListener { useHint() }
        row.addView(hintBtn, FrameLayout.LayoutParams(dp(52), dp(44), Gravity.END or Gravity.CENTER_VERTICAL))

        // ---- board
        column.addView(gameView, LinearLayout.LayoutParams(MATCH, 0, 1f))

        // ---- effects on top
        addView(overlay, FrameLayout.LayoutParams(MATCH, MATCH))

        gameView.listener = object : GameView.Listener {
            override fun onArrowExit(remaining: Int, total: Int) {
                handleCorrect(remaining, total)
            }

            override fun onBlocked(livesLeft: Int) {
                streak = 0
                overlay.setCombo(0)
                livesView.setLives(livesLeft, true)
            }

            override fun onLevelCleared() {
                handleCleared()
            }

            override fun onLevelFailed() {
                handleFailed()
            }
        }
    }

    // ------------------------------------------------------------ level flow

    /** Generates the level on a background thread, then shows it. */
    fun startLevel(n: Int) {
        levelNo = if (n < 1) 1 else n
        token++
        val my = token
        hideDialog()
        gameView.inputEnabled = false
        val wanted = levelNo
        Thread {
            val lv = LevelGenerator.generate(wanted)
            handler.post { if (my == token) applyLevel(lv) }
        }.start()
    }

    private fun applyLevel(lv: Level) {
        gameView.loadLevel(lv)
        gameView.inputEnabled = true
        title.text = "Level ${lv.number}"
        hardTag.visibility = if (lv.isHard) View.VISIBLE else View.INVISIBLE
        resetStats()
    }

    private fun resetStats() {
        hintsLeft = FREE_HINTS
        streak = 0
        correct = 0
        bestCombo = 0
        comboBonus = 0
        halfShown = false
        eagleShown = false
        lastLightning = 0L
        tapIdx = 0
        levelStartMs = SystemClock.uptimeMillis()
        livesView.setLives(3, false)
        overlay.reset()
        updateHintBadge()
    }

    private fun retry() {
        hideDialog()
        gameView.retry()
        gameView.inputEnabled = true
        resetStats()
    }

    // ---------------------------------------------------------------- events

    private fun handleCorrect(remaining: Int, total: Int) {
        val now = SystemClock.uptimeMillis()
        correct++
        streak++
        if (streak > bestCombo) bestCombo = streak
        comboBonus += minOf(streak - 1, 9) * 10
        overlay.setCombo(streak)

        val oldest = tapTimes[tapIdx]
        tapTimes[tapIdx] = now
        tapIdx = (tapIdx + 1) % tapTimes.size

        var praised = false
        if (correct >= 5 && now - oldest <= 4000L && now - lastLightning > 8000L) {
            overlay.showPraise("Lightning Fast!", UiColors.ORANGE)
            lastLightning = now
            praised = true
        }
        if (!praised) {
            when (streak) {
                3 -> overlay.showPraise("Good!", UiColors.GREEN)
                6 -> overlay.showPraise("Awesome!", UiColors.PURPLE)
                10 -> overlay.showPraise("Wonderful!", UiColors.RED)
                else -> {
                    if (!eagleShown && correct == 15 && gameView.mistakes == 0 && gameView.hintsUsed == 0) {
                        eagleShown = true
                        overlay.showPraise("Eagle Eye!", UiColors.DROP_BLUE)
                    }
                }
            }
        }
        if (!halfShown && total >= 6 && (total - remaining) * 2 >= total) {
            halfShown = true
            overlay.showBanner("50% Complete!")
        }
    }

    private fun handleCleared() {
        gameView.inputEnabled = false
        overlay.showPraise("WOW!", UiColors.ORANGE)
        overlay.startConfetti()
        val my = token
        handler.postDelayed({ if (my == token) showResult() }, 1600)
    }

    private fun handleFailed() {
        gameView.inputEnabled = false
        showDialog(
            "Level Failed", "You ran out of lives.",
            "Retry", { retry() },
            "Home", { host?.onHome() }
        )
    }

    private fun currentStats(): LevelStats {
        val secs = ((SystemClock.uptimeMillis() - levelStartMs) / 1000L).toInt()
        return LevelStats(levelNo, secs, gameView.mistakes, gameView.hintsUsed,
            correct, bestCombo, gameView.totalArrows, comboBonus)
    }

    // ------------------------------------------------------------------ hint

    private fun useHint() {
        if (hintsLeft <= 0) return
        if (gameView.hintArrowId >= 0) return
        if (gameView.gameState != GameView.G_PLAY) return
        if (gameView.showHint() >= 0) {
            hintsLeft--
            updateHintBadge()
        }
    }

    private fun updateHintBadge() {
        hintBtn.badge = if (hintsLeft > 0) hintsLeft.toString() else null
        hintBtn.dimmed = hintsLeft <= 0
    }

    // --------------------------------------------------------------- dialogs

    private fun showResult() {
        val st = currentStats()
        val res = ResultCalculator.compute(st)
        SessionState.levelsToday++
        SessionState.totalScore += res.score
        SessionState.currentLevel = maxOf(SessionState.currentLevel, st.level + 1)
        SessionState.coins += res.stars * 10
        hideDialog()
        val rs = ResultScreen(
            context, res, st, SessionState.levelsToday,
            { host?.onNextLevel(st.level + 1, st) },
            { host?.onHome() }
        )
        addView(rs, FrameLayout.LayoutParams(MATCH, MATCH))
        dialog = rs
    }

    private fun styledButton(label: String, filled: Boolean, action: () -> Unit): Button {
        val b = Button(context)
        b.text = label
        b.isAllCaps = false
        b.textSize = 17f
        b.typeface = Typeface.DEFAULT_BOLD
        b.setTextColor(if (filled) Color.WHITE else UiColors.BROWN)
        val bg = GradientDrawable()
        bg.cornerRadius = 26f * d
        bg.setColor(if (filled) UiColors.BTN_BROWN else UiColors.BTN_LIGHT)
        b.background = bg
        b.stateListAnimator = null
        b.setOnClickListener { action() }
        return b
    }

    private fun showDialog(
        titleText: String,
        bodyText: String,
        primary: String,
        onPrimary: () -> Unit,
        secondary: String,
        onSecondary: () -> Unit
    ) {
        hideDialog()
        val panel = FrameLayout(context)
        panel.setBackgroundColor(UiColors.DIM)
        panel.isClickable = true

        val card = LinearLayout(context)
        card.orientation = LinearLayout.VERTICAL
        card.setPadding(dp(24), dp(24), dp(24), dp(20))
        val bg = GradientDrawable()
        bg.setColor(UiColors.CARD)
        bg.cornerRadius = 24f * d
        card.background = bg

        val t = TextView(context)
        t.text = titleText
        t.textSize = 24f
        t.typeface = Typeface.DEFAULT_BOLD
        t.setTextColor(UiColors.BROWN)
        t.gravity = Gravity.CENTER
        card.addView(t, LinearLayout.LayoutParams(MATCH, WRAP))

        val b = TextView(context)
        b.text = bodyText
        b.textSize = 15f
        b.setTextColor(UiColors.BROWN)
        b.gravity = Gravity.CENTER
        val bLp = LinearLayout.LayoutParams(MATCH, WRAP)
        bLp.topMargin = dp(10)
        bLp.bottomMargin = dp(18)
        card.addView(b, bLp)

        val p1 = LinearLayout.LayoutParams(MATCH, dp(52))
        card.addView(styledButton(primary, true, onPrimary), p1)
        val p2 = LinearLayout.LayoutParams(MATCH, dp(52))
        p2.topMargin = dp(10)
        card.addView(styledButton(secondary, false, onSecondary), p2)

        panel.addView(card, FrameLayout.LayoutParams(dp(300), WRAP, Gravity.CENTER))
        addView(panel, FrameLayout.LayoutParams(MATCH, MATCH))
        dialog = panel
    }

    private fun hideDialog() {
        val dlg = dialog ?: return
        removeView(dlg)
        dialog = null
    }

    override fun onDetachedFromWindow() {
        token++
        handler.removeCallbacksAndMessages(null)
        super.onDetachedFromWindow()
    }
}
