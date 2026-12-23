package com.arrowrush.game.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.Toast
import com.arrowrush.game.data.CloudSync
import com.arrowrush.game.data.GameData
import com.arrowrush.game.data.GameDataJson
import com.arrowrush.game.data.SessionState
import com.arrowrush.game.data.Settings
import com.arrowrush.game.data.Storage
import com.arrowrush.game.game.DailyChallenge
import com.arrowrush.game.game.LeagueEngine
import com.arrowrush.game.game.LevelStats
import com.arrowrush.game.util.AdManager
import com.arrowrush.game.util.SoundManager
import com.arrowrush.game.util.TimeUtil

/**
 * Single-activity navigation:
 * Splash -> Loading -> Home -> Game / League / Daily / Settings -> Profile / Privacy / Terms.
 * Also loads/saves progress and handles backup export / import.
 */
class MainActivity : Activity(), GameScreen.Host, HomeScreen.Host {

    companion object {
        private const val RC_EXPORT = 101
        private const val RC_IMPORT = 102
    }

    private lateinit var root: FrameLayout
    private val handler = Handler(Looper.getMainLooper())
    private var current: View? = null
    private var screenName = ""
    private var game: GameScreen? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Storage.load(applicationContext)
        CloudSync.canApply = { screenName != "game" }
        CloudSync.onChanged = {
            if (screenName == "home") showHome() else if (screenName == "settings") showSettings()
        }
        CloudSync.sync(this)
        SoundManager.init(applicationContext)
        root = FrameLayout(this)
        root.setBackgroundColor(UiColors.CREAM)
        setContentView(root)
        AdManager.init(this)
        AdManager.attachBanner(this, root)
        showSplash()
    }

    override fun onResume() {
        super.onResume()
        SoundManager.onForeground()
    }

    override fun onPause() {
        SoundManager.onBackground()
        Storage.save(applicationContext)
        CloudSync.push()
        super.onPause()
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
        AdManager.updateBanner(name == "home")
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
        CloudSync.push()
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
            { showText("terms", "Terms of Service", LegalTexts.TERMS) },
            { exportBackup() },
            { importBackup() }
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
        CloudSync.onChanged = null
        Storage.save(applicationContext)
        SoundManager.release()
        super.onDestroy()
    }

    // -------------------------------------------------------- backup (JSON)

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }

    @Suppress("DEPRECATION")
    private fun exportBackup() {
        val i = Intent(Intent.ACTION_CREATE_DOCUMENT)
        i.addCategory(Intent.CATEGORY_OPENABLE)
        i.type = "application/json"
        i.putExtra(Intent.EXTRA_TITLE, "arrowrush_backup.json")
        try {
            startActivityForResult(i, RC_EXPORT)
        } catch (e: ActivityNotFoundException) {
            toast("No file manager found")
        }
    }

    @Suppress("DEPRECATION")
    private fun importBackup() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT)
        i.addCategory(Intent.CATEGORY_OPENABLE)
        i.type = "*/*"
        try {
            startActivityForResult(i, RC_IMPORT)
        } catch (e: ActivityNotFoundException) {
            toast("No file manager found")
        }
    }

    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        try {
            if (requestCode == RC_EXPORT) {
                val json = GameDataJson.toJson(GameData.capture())
                contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                toast("Backup saved")
            } else if (requestCode == RC_IMPORT) {
                val text = contentResolver.openInputStream(uri)?.use {
                    it.readBytes().toString(Charsets.UTF_8)
                }
                val d = if (text == null) null else GameDataJson.fromJson(text)
                if (d == null) {
                    toast("This is not a valid backup file")
                } else {
                    GameData.apply(d)
                    Storage.save(applicationContext)
                    SoundManager.refreshMusic()
                    toast("Progress restored")
                    showSettings()
                }
            }
        } catch (e: Exception) {
            toast("Something went wrong")
        }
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
            toast("Reach Level ${DailyChallenge.UNLOCK_LEVEL} to unlock the Daily Challenge")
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
        AdManager.onLevelCompleted(this) { game?.startLevel(next) }
    }
}
