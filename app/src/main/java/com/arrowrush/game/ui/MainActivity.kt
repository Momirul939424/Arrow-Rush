package com.arrowrush.game.ui

import android.app.Activity
import android.os.Bundle
import android.widget.Toast
import com.arrowrush.game.game.LevelStats

/**
 * Phase 4: hosts the GameScreen (which now shows the result card itself).
 * Navigation (Splash / Home) arrives in Phase 5, so Back and Home close the app for now.
 */
class MainActivity : Activity(), GameScreen.Host {

    private lateinit var screen: GameScreen

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        screen = GameScreen(this)
        screen.host = this
        setContentView(screen)
        screen.startLevel(1)
    }

    override fun onBack() {
        finish()
    }

    override fun onHome() {
        finish()
    }

    override fun onNextLevel(next: Int, stats: LevelStats) {
        screen.startLevel(next)
    }

    override fun onPalette() {
        Toast.makeText(this, "Themes arrive in Phase 6", Toast.LENGTH_SHORT).show()
    }

    override fun onSettings() {
        Toast.makeText(this, "Settings arrive in Phase 6", Toast.LENGTH_SHORT).show()
    }
}
