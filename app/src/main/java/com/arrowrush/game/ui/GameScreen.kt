package com.arrowrush.game.ui

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.arrowrush.game.data.SessionState
import com.arrowrush.game.data.Settings
import com.arrowrush.game.game.DailyChallenge
import com.arrowrush.game.game.Level
import com.arrowrush.game.game.LevelGenerator
import com.arrowrush.game.game.LevelStats
import com.arrowrush.game.data.Storage
import com.arrowrush.game.game.ResultCalculator
import com.arrowrush.game.util.AdManager
import com.arrowrush.game.util.SoundManager
import com.arrowrush.game.util.TimeUtil

/**
 * The whole game screen: top bar, lives, hint button, board, effects and dialogs.
 * The host (an Activity) only handles navigation.
 */
class GameScreen(context: Context) : FrameLayout(context) {

    interface Host {
        fun onBack()
        fun onHome()
        fun onNextLevel(next: Int, stats: LevelStats)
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
    private val tutorial = TutorialOverlayView(context)
    private val locA = IntArray(2)
    private val locB = IntArray(2)
    private val tutPoint = FloatArray(2)
    private val title = TextView(context)
    private val hardTag = TextView(context)
    private val livesView = LivesView(context)
    private val backBtn = IconView(context, IconView.BACK)
    private val paletteBtn = IconView(context, IconView.PALETTE)
    private val gearBtn = IconView(context, IconView.GEAR)
    private val hintBtn = IconView(context, IconView.BULB)
    private var dialog: View? = null

    // Level state
    private var levelNo = 1
    private var isDaily = false
    private var dailyDayId = 0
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
        val column = LinearLayout(context)
        column.orientation = LinearLayout.VERTICAL
        addView(column, FrameLayout.LayoutParams(MATCH, MATCH))

        // ---- top bar
        val bar = FrameLayout(context)
        column.addView(bar, LinearLayout.LayoutParams(MATCH, dp(56)))

        backBtn.setOnClickListener { host?.onBack() }
        bar.addView(backBtn, FrameLayout.LayoutParams(dp(52), dp(52), Gravity.START or Gravity.CENTER_VERTICAL))

        val center = LinearLayout(context)
        center.orientation = LinearLayout.VERTICAL
        center.gravity = Gravity.CENTER_HORIZONTAL
        title.textSize = 20f
        title.typeface = Typeface.DEFAULT_BOLD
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
        paletteBtn.setOnClickListener { showThemePicker() }
        gearBtn.setOnClickListener { showQuickSettings() }
        right.addView(paletteBtn, LinearLayout.LayoutParams(dp(48), dp(52)))
        right.addView(gearBtn, LinearLayout.LayoutParams(dp(48), dp(52)))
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
        addView(tutorial, FrameLayout.LayoutParams(MATCH, MATCH))
        tutorial.targetProvider = { tutorialTarget() }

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

        applyTheme()
        applySettings()
    }

    /** Where the tutorial hand should tap (overlay coordinates), or null. */
    private fun tutorialTarget(): FloatArray? {
        if (!tutorial.active || dialog != null || gameView.gameState != GameView.G_PLAY) return null
        val p = gameView.exitablePoint() ?: return null
        gameView.getLocationOnScreen(locA)
        tutorial.getLocationOnScreen(locB)
        tutPoint[0] = p[0] + locA[0] - locB[0]
        tutPoint[1] = p[1] + locA[1] - locB[1]
        return tutPoint
    }

    /** Floating praise text with a ding and (if enabled) a spoken voice. */
    private fun praise(text: String, color: Int) {
        overlay.showPraise(text, color)
        SoundManager.play(SoundManager.DING)
        SoundManager.speak(text)
    }

    // ----------------------------------------------------------- theme/settings

    private fun applyTheme() {
        val t = Themes.current()
        setBackgroundColor(t.bg)
        title.setTextColor(t.accent)
        backBtn.iconColor = t.ink
        paletteBtn.iconColor = t.ink
        gearBtn.iconColor = t.ink
        hintBtn.iconColor = t.ink
        gameView.arrowColor = t.arrow
        gameView.dotColor = t.dot
    }

    private fun applySettings() {
        gameView.vibrationEnabled = Settings.vibrationOn
        gameView.showDots = Settings.guideline
    }

    // ------------------------------------------------------------ level flow

    /** Starts a normal level. */
    fun startLevel(n: Int) {
        isDaily = false
        load { LevelGenerator.generate(if (n < 1) 1 else n) }
    }

    /** Starts the Daily Challenge for [dayId] (see TimeUtil.dayId). */
    fun startDaily(dayId: Int) {
        isDaily = true
        dailyDayId = dayId
        load { DailyChallenge.generate(dayId) }
    }

    /** Generates the level on a background thread, then shows it. */
    private fun load(generate: () -> Level) {
        token++
        val my = token
        hideDialog()
        gameView.inputEnabled = false
        Thread {
            val lv = generate()
            handler.post { if (my == token) applyLevel(lv) }
        }.start()
    }

    private fun applyLevel(lv: Level) {
        gameView.loadLevel(lv)
        gameView.inputEnabled = true
        levelNo = lv.number
        tutorial.active = !isDaily && lv.number <= 2
        title.text = if (isDaily) "Daily Challenge" else "Level ${lv.number}"
        hardTag.visibility = if (lv.isHard) View.VISIBLE else View.INVISIBLE
        applyTheme()
        applySettings()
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
            praise("Lightning Fast!", UiColors.ORANGE)
            lastLightning = now
            praised = true
        }
        if (!praised) {
            when (streak) {
                3 -> praise("Good!", UiColors.GREEN)
                6 -> praise("Awesome!", UiColors.PURPLE)
                10 -> praise("Wonderful!", UiColors.RED)
                else -> {
                    if (!eagleShown && correct == 15 && gameView.mistakes == 0 && gameView.hintsUsed == 0) {
                        eagleShown = true
                        praise("Eagle Eye!", UiColors.DROP_BLUE)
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
        SoundManager.play(SoundManager.WIN)
        SoundManager.speak("Wow!")
        overlay.startConfetti()
        val my = token
        handler.postDelayed({ if (my == token) showResult() }, 1600)
    }

    private fun handleFailed() {
        gameView.inputEnabled = false
        SoundManager.play(SoundManager.FAIL)
        val act = context as? Activity
        if (act != null) {
            showDialog(
                "Level Failed", "You ran out of lives.",
                "Watch Ad: +1 Life", { reviveWithAd(act) },
                "Retry", { retry() },
                "Home", { host?.onHome() }
            )
            return
        }
        showDialog(
            "Level Failed", "You ran out of lives.",
            "Retry", { retry() },
            "Home", { host?.onHome() }
        )
    }

    private fun reviveWithAd(act: Activity) {
        AdManager.showRewarded(act,
            {
                hideDialog()
                gameView.revive()
                livesView.setLives(1, false)
            },
            { android.widget.Toast.makeText(context, "Ad not available", android.widget.Toast.LENGTH_SHORT).show() }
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

    // ---------------------------------------------------------------- result

    private fun showResult() {
        val st = currentStats()
        val res = ResultCalculator.compute(st)
        SessionState.touchDay(TimeUtil.dayId())
        SessionState.levelsToday++
        SessionState.totalScore += res.score
        SessionState.coins += res.stars * 10
        SessionState.league.weekScore += res.score
        if (isDaily) {
            SessionState.dailyDoneDay = dailyDayId
            SessionState.dailyStars = res.stars
        } else {
            SessionState.currentLevel = maxOf(SessionState.currentLevel, st.level + 1)
            SessionState.recordStars(st.level, res.stars)
        }
        hideDialog()
        val daily = isDaily
        val rs = ResultScreen(
            context, res, st, SessionState.levelsToday,
            { if (daily) host?.onHome() else host?.onNextLevel(st.level + 1, st) },
            { host?.onHome() },
            if (daily) "Home" else "Next Level",
            !daily
        )
        addView(rs, FrameLayout.LayoutParams(MATCH, MATCH))
        dialog = rs
        Storage.save(context.applicationContext)
    }

    // --------------------------------------------------------------- dialogs

    private fun cardPanel(): Pair<FrameLayout, LinearLayout> {
        val panel = FrameLayout(context)
        panel.setBackgroundColor(UiColors.DIM)
        panel.isClickable = true
        val card = LinearLayout(context)
        card.orientation = LinearLayout.VERTICAL
        card.setPadding(dp(24), dp(24), dp(24), dp(20))
        card.background = UiKit.roundBg(context, UiColors.CARD, 24f)
        panel.addView(card, FrameLayout.LayoutParams(dp(300), WRAP, Gravity.CENTER))
        return Pair(panel, card)
    }

    private fun titleText(text: String): TextView {
        val t = TextView(context)
        t.text = text
        t.textSize = 24f
        t.typeface = Typeface.DEFAULT_BOLD
        t.setTextColor(UiColors.BROWN)
        t.gravity = Gravity.CENTER
        return t
    }

    private fun attach(panel: View) {
        addView(panel, FrameLayout.LayoutParams(MATCH, MATCH))
        dialog = panel
    }

    private fun showDialog(
        titleStr: String,
        bodyText: String,
        primary: String,
        onPrimary: () -> Unit,
        secondary: String,
        onSecondary: () -> Unit,
        tertiary: String? = null,
        onTertiary: (() -> Unit)? = null
    ) {
        hideDialog()
        val (panel, card) = cardPanel()
        card.addView(titleText(titleStr), LinearLayout.LayoutParams(MATCH, WRAP))

        val b = TextView(context)
        b.text = bodyText
        b.textSize = 15f
        b.setTextColor(UiColors.BROWN)
        b.gravity = Gravity.CENTER
        val bLp = LinearLayout.LayoutParams(MATCH, WRAP)
        bLp.topMargin = dp(10)
        bLp.bottomMargin = dp(18)
        card.addView(b, bLp)

        card.addView(UiKit.button(context, primary, UiColors.BTN_BROWN, Color.WHITE, onPrimary),
            LinearLayout.LayoutParams(MATCH, dp(52)))
        val p2 = LinearLayout.LayoutParams(MATCH, dp(52))
        p2.topMargin = dp(10)
        card.addView(UiKit.button(context, secondary, UiColors.BTN_LIGHT, UiColors.BROWN, onSecondary), p2)
        if (tertiary != null && onTertiary != null) {
            val p3 = LinearLayout.LayoutParams(MATCH, dp(52))
            p3.topMargin = dp(10)
            card.addView(UiKit.button(context, tertiary, UiColors.BTN_LIGHT, UiColors.BROWN, onTertiary), p3)
        }
        attach(panel)
    }

    /** Palette button: pick one of the 4 board themes. */
    private fun showThemePicker() {
        if (dialog != null) return
        val (panel, card) = cardPanel()
        card.addView(titleText("Theme"), LinearLayout.LayoutParams(MATCH, WRAP))

        val rowView = LinearLayout(context)
        rowView.orientation = LinearLayout.HORIZONTAL
        rowView.gravity = Gravity.CENTER
        val swatches = ArrayList<ThemeSwatchView>()
        for (i in Themes.ALL.indices) {
            val t = Themes.ALL[i]
            val cell = LinearLayout(context)
            cell.orientation = LinearLayout.VERTICAL
            cell.gravity = Gravity.CENTER_HORIZONTAL
            val sw = ThemeSwatchView(context, t)
            sw.chosen = i == Settings.themeIndex
            sw.setOnClickListener {
                Settings.themeIndex = i
                applyTheme()
                for (k in swatches.indices) swatches[k].chosen = k == i
            }
            swatches.add(sw)
            cell.addView(sw, LinearLayout.LayoutParams(dp(56), dp(64)))
            val name = TextView(context)
            name.text = t.name
            name.textSize = 12f
            name.setTextColor(UiColors.BROWN)
            name.gravity = Gravity.CENTER
            cell.addView(name, LinearLayout.LayoutParams(WRAP, WRAP))
            rowView.addView(cell, LinearLayout.LayoutParams(0, WRAP, 1f))
        }
        val rLp = LinearLayout.LayoutParams(MATCH, WRAP)
        rLp.topMargin = dp(16)
        rLp.bottomMargin = dp(18)
        card.addView(rowView, rLp)
        card.addView(UiKit.button(context, "Close", UiColors.BTN_LIGHT, UiColors.BROWN) { hideDialog() },
            LinearLayout.LayoutParams(MATCH, dp(52)))
        attach(panel)
    }

    /** Gear button: quick switches without leaving the level. */
    private fun showQuickSettings() {
        if (dialog != null) return
        val (panel, card) = cardPanel()
        card.addView(titleText("Settings"), LinearLayout.LayoutParams(MATCH, WRAP))
        val sec = UiKit.section(context)
        sec.addView(UiKit.switchRow(context, "Sound", Settings.soundOn) { Settings.soundOn = it })
        sec.addView(UiKit.divider(context))
        sec.addView(UiKit.switchRow(context, "Vibration", Settings.vibrationOn) {
            Settings.vibrationOn = it
            applySettings()
        })
        sec.addView(UiKit.divider(context))
        sec.addView(UiKit.switchRow(context, "Music", Settings.musicOn) {
            Settings.musicOn = it
            SoundManager.refreshMusic()
        })
        sec.addView(UiKit.divider(context))
        sec.addView(UiKit.switchRow(context, "Voice", Settings.voiceOn) { Settings.voiceOn = it })
        sec.addView(UiKit.divider(context))
        sec.addView(UiKit.switchRow(context, "Guideline", Settings.guideline) {
            Settings.guideline = it
            applySettings()
        })
        val sLp = LinearLayout.LayoutParams(MATCH, WRAP)
        sLp.topMargin = dp(14)
        sLp.bottomMargin = dp(16)
        card.addView(sec, sLp)
        card.addView(UiKit.button(context, "Close", UiColors.BTN_BROWN, Color.WHITE) { hideDialog() },
            LinearLayout.LayoutParams(MATCH, dp(52)))
        attach(panel)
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
