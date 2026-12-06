package com.arrowrush.game.ui

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.TextView
import com.arrowrush.game.R

/** Phase 0: empty Activity to verify the build works. */
class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val tv = TextView(this).apply {
            text = getString(R.string.phase0_hello)
            textSize = 20f
            setTextColor(Color.parseColor("#2B2118"))
            gravity = Gravity.CENTER
        }
        setContentView(tv)
    }
}
