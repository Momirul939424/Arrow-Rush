package com.arrowrush.game.ui

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.Toast
import com.arrowrush.game.data.SessionState
import com.arrowrush.game.data.Settings
import com.arrowrush.game.game.DailyChallenge
import com.arrowrush.game.game.LeagueEngine
import com.arrowrush.game.game.LevelStats
import com.arrowrush.game.util.TimeUtil

/**
 * Single-activity navigation:
 * Splash -> Loading -> Home -> Game / League / Daily / Settings -> Profile / Privacy / Terms.
 */
class MainActivity : Activity(), GameScreen.Host, HomeScreen.Host {

    private lateinit var root: FrameLayout
    private val handler = Handler(Looper.getMainLooper())
    private var current: View? = null
    private var screenName = ""
    private var game: GameScreen? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        root = FrameLayout(this)
        root.setBackgroundColor(UiColors.CREAM)
        setContentView(root)
        showSplash()
    }

    // ------------------------------------------------------------ navigation

    private fun show(view: View, name: String) {
        handler.removeCallbacksAndMessages(null)
        val old = current
        screenName = name
        root.addView(view, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        view.alpha = 0f
        view.animate().alpha(1f).setDuration(250).start()
        if (old != null) root.removeView(old)
        current = view
    }

    private fun showSplash() {
        show(SplashScreen(this), "splash")
        handler.postDelayed({ showLoading() }, 1500)
    }

    private fun showLoading() {
        show(LoadingScreen(this), "loading")
        handler.postDelayed({ showHome() }, 1500)
    }

    private fun showHome() {
        game = null
        // A new league week may have started: judge the old one.
        LeagueEngine.rollover(SessionState.league, TimeUtil.weekId(),
            Settings.playerName, Settings.avatarIndex)
        val home = HomeScreen(this)
        home.host = this
        show(home, "home")
    }

    private fun newGameScreen(): GameScreen {
        val g = GameScreen(this)
        g.host = this
        game = g
        show(g, "game")
        return g
    }

    private fun showGame(level: Int) {
        newGameScreen().startLevel(level)
    }

    private fun showDailyGame() {
        newGameScreen().startDaily(TimeUtil.dayId())
    }

    private fun showLeague() {
        show(LeagueScreen(this, { showHome() }, { showGame(SessionState.currentLevel) }), "league")
    }

    private fun showDaily() {
        show(DailyScreen(this, { showHome() }, { showDailyGame() }), "daily")
    }

    private fun showSettings() {
        show(SettingsScreen(this,
            { showHome() },
            { showProfile() },
            { showText("privacy", "Privacy Policy", LegalTexts.PRIVACY) },
            { showText("terms", "Terms of Service", LegalTexts.TERMS) }
        ), "settings")
    }

    private fun showProfile() {
        show(ProfileScreen(this) { showSettings() }, "profile")
    }

    private fun showText(name: String, title: String, body: String) {
        show(TextPageScreen(this, title, body) { showSettings() }, name)
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        when (screenName) {
            "game", "league", "daily", "settings" -> showHome()
            "profile", "privacy", "terms" -> showSettings()
            else -> super.onBackPressed()
        }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    // ------------------------------------------------------- HomeScreen.Host

    override fun onPlay(level: Int) {
        showGame(level)
    }

    override fun onLeague() {
        showLeague()
    }

    override fun onDaily() {
        if (SessionState.currentLevel >= DailyChallenge.UNLOCK_LEVEL) {
            showDaily()
        } else {
            Toast.makeText(this,
                "Reach Level ${DailyChallenge.UNLOCK_LEVEL} to unlock the Daily Challenge",
                Toast.LENGTH_SHORT).show()
        }
    }

    override fun onSettings() {
        showSettings()
    }

    // ------------------------------------------------------- GameScreen.Host

    override fun onBack() {
        showHome()
    }

    override fun onHome() {
        showHome()
    }

    override fun onNextLevel(next: Int, stats: LevelStats) {
        game?.startLevel(next)
    }
}
