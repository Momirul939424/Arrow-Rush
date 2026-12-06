package com.arrowrush.game.ui

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.arrowrush.game.game.LevelGenerator

/**
 * Phase 2 TEMPORARY host: shows GameView plus debug controls
 * (Prev / Next level, Fit, Hint, Retry). The real UI arrives in later phases.
 */
class MainActivity : Activity() {

    private lateinit var gameView: GameView
    private lateinit var status: TextView
    private var levelNo = 1
    private val handler = Handler(Looper.getMainLooper())

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = FrameLayout(this)
        gameView = GameView(this)
        root.addView(gameView, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        status = TextView(this)
        status.textSize = 16f
        status.setTextColor(Color.parseColor("#2B2118"))
        status.setPadding(dp(12), dp(8), dp(12), dp(8))
        root.addView(status, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.TOP or Gravity.START))

        val bar = LinearLayout(this)
        bar.orientation = LinearLayout.HORIZONTAL
        bar.gravity = Gravity.CENTER
        bar.addView(makeButton("Prev") { loadLevel(levelNo - 1) })
        bar.addView(makeButton("Next") { loadLevel(levelNo + 1) })
        bar.addView(makeButton("Fit") { gameView.fitToScreen() })
        bar.addView(makeButton("Hint") { gameView.showHint() })
        bar.addView(makeButton("Retry") {
            gameView.retry()
            updateStatus()
        })
        root.addView(bar, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM))

        setContentView(root)

        gameView.listener = object : GameView.Listener {
            override fun onArrowExit(remaining: Int, total: Int) {
                updateStatus()
            }

            override fun onBlocked(livesLeft: Int) {
                updateStatus()
            }

            override fun onLevelCleared() {
                Toast.makeText(this@MainActivity, "Level cleared!", Toast.LENGTH_SHORT).show()
                handler.postDelayed({ loadLevel(levelNo + 1) }, 900)
            }

            override fun onLevelFailed() {
                Toast.makeText(this@MainActivity, "Level failed - retry", Toast.LENGTH_SHORT).show()
                handler.postDelayed({
                    gameView.retry()
                    updateStatus()
                }, 900)
            }
        }

        loadLevel(1)
    }

    private fun makeButton(label: String, action: () -> Unit): Button {
        val b = Button(this)
        b.text = label
        b.setOnClickListener { action() }
        b.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        return b
    }

    private fun loadLevel(n: Int) {
        levelNo = if (n < 1) 1 else n
        gameView.loadLevel(LevelGenerator.generate(levelNo))
        updateStatus()
    }

    private fun updateStatus() {
        val lives = gameView.lives
        val hearts = "\u2665".repeat(lives) + "\u2661".repeat(3 - lives)
        status.text = "Level $levelNo   $hearts   left: ${gameView.arrowsRemaining}/${gameView.totalArrows}"
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}
