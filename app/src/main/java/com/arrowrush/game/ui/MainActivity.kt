package com.arrowrush.game.ui

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.Toast
import com.arrowrush.game.game.LevelStats

/**
 * Single-activity navigation: Splash -> Loading -> Home -> Game.
 * League, Daily Challenge, Settings and themes arrive in Phase 6.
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
        val home = HomeScreen(this)
        home.host = this
        show(home, "home")
    }

    private fun showGame(level: Int) {
        val g = GameScreen(this)
        g.host = this
        game = g
        show(g, "game")
        g.startLevel(level)
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (screenName == "game") showHome() else super.onBackPressed()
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
        Toast.makeText(this, "League arrives in Phase 6", Toast.LENGTH_SHORT).show()
    }

    override fun onDaily() {
        Toast.makeText(this, "Daily Challenge unlocks at Lv.20 (Phase 6)", Toast.LENGTH_SHORT).show()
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

    override fun onPalette() {
        Toast.makeText(this, "Themes arrive in Phase 6", Toast.LENGTH_SHORT).show()
    }

    // Shared by both hosts (Home gear and Game gear)
    override fun onSettings() {
        Toast.makeText(this, "Settings arrive in Phase 6", Toast.LENGTH_SHORT).show()
    }
}
