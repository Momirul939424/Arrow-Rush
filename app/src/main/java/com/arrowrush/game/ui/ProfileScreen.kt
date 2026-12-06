package com.arrowrush.game.ui

import android.app.AlertDialog
import android.content.Context
import android.graphics.Typeface
import android.text.InputFilter
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.arrowrush.game.data.Settings

/** Profile: nickname, one of 8 code-drawn avatars and a country (name only, no flags). */
class ProfileScreen(
    context: Context,
    private val onBack: () -> Unit
) : FrameLayout(context) {

    companion object {
        private val COUNTRIES = arrayOf(
            "Not set", "India", "Bangladesh", "Pakistan", "Nepal", "Sri Lanka",
            "United States", "United Kingdom", "Canada", "Australia", "Germany", "France",
            "Spain", "Italy", "Brazil", "Mexico", "Argentina", "Colombia", "Japan",
            "South Korea", "China", "Indonesia", "Malaysia", "Singapore", "Philippines",
            "Thailand", "Vietnam", "Turkey", "Saudi Arabia", "United Arab Emirates",
            "Egypt", "Nigeria", "South Africa", "Kenya", "Russia", "Ukraine", "Poland",
            "Netherlands", "Sweden", "Norway", "Other"
        )
    }

    private fun dp(v: Int): Int = UiKit.dp(context, v)

    private var avatar = Settings.avatarIndex
    private var country = Settings.country
    private val avatars = ArrayList<AvatarView>()
    private val nameInput = EditText(context)
    private val countryButton: Button

    init {
        setBackgroundColor(UiColors.CREAM)
        val col = LinearLayout(context)
        col.orientation = LinearLayout.VERTICAL
        addView(col, FrameLayout.LayoutParams(UiKit.MATCH, UiKit.MATCH))
        col.addView(UiKit.topBar(context, "Profile", onBack),
            LinearLayout.LayoutParams(UiKit.MATCH, dp(56)))

        val scroll = ScrollView(context)
        val body = LinearLayout(context)
        body.orientation = LinearLayout.VERTICAL
        body.setPadding(dp(20), dp(8), dp(20), dp(24))
        scroll.addView(body, FrameLayout.LayoutParams(UiKit.MATCH, UiKit.WRAP))
        col.addView(scroll, LinearLayout.LayoutParams(UiKit.MATCH, 0, 1f))

        // ---- name
        body.addView(label("Name"))
        nameInput.setText(Settings.playerName)
        nameInput.setSingleLine(true)
        nameInput.filters = arrayOf<InputFilter>(InputFilter.LengthFilter(16))
        nameInput.textSize = 18f
        nameInput.setTextColor(UiColors.BROWN)
        nameInput.setPadding(dp(14), dp(12), dp(14), dp(12))
        nameInput.background = UiKit.roundBg(context, UiColors.CARD, 16f, UiColors.LINE)
        body.addView(nameInput, LinearLayout.LayoutParams(UiKit.MATCH, UiKit.WRAP))

        // ---- avatars
        val aLabel = label("Avatar")
        (aLabel.layoutParams as LinearLayout.LayoutParams).topMargin = dp(20)
        body.addView(aLabel)
        val grid = GridLayout(context)
        grid.columnCount = 4
        for (i in 0 until AvatarView.COUNT) {
            val a = AvatarView(context, i)
            a.chosen = i == avatar
            a.setOnClickListener { select(i) }
            avatars.add(a)
            val lp = GridLayout.LayoutParams()
            lp.width = dp(72)
            lp.height = dp(72)
            lp.setMargins(dp(4), dp(4), dp(4), dp(4))
            grid.addView(a, lp)
        }
        val gridLp = LinearLayout.LayoutParams(UiKit.WRAP, UiKit.WRAP)
        gridLp.gravity = Gravity.CENTER_HORIZONTAL
        body.addView(grid, gridLp)

        // ---- country
        val cLabel = label("Country")
        (cLabel.layoutParams as LinearLayout.LayoutParams).topMargin = dp(20)
        body.addView(cLabel)
        countryButton = Button(context)
        countryButton.isAllCaps = false
        countryButton.textSize = 17f
        countryButton.setTextColor(UiColors.BROWN)
        countryButton.gravity = Gravity.CENTER_VERTICAL or Gravity.START
        countryButton.setPadding(dp(14), 0, dp(14), 0)
        countryButton.background = UiKit.roundBg(context, UiColors.CARD, 16f, UiColors.LINE)
        countryButton.stateListAnimator = null
        countryButton.text = country
        countryButton.setOnClickListener { pickCountry() }
        body.addView(countryButton, LinearLayout.LayoutParams(UiKit.MATCH, dp(52)))

        // ---- save
        val save = UiKit.button(context, "Save", UiColors.BTN_BROWN, 0xFFFFFFFF.toInt()) { save() }
        val sLp = LinearLayout.LayoutParams(UiKit.MATCH, dp(56))
        sLp.topMargin = dp(28)
        body.addView(save, sLp)
    }

    private fun label(text: String): TextView {
        val t = TextView(context)
        t.text = text
        t.textSize = 14f
        t.typeface = Typeface.DEFAULT_BOLD
        t.setTextColor(UiColors.MUTED)
        val lp = LinearLayout.LayoutParams(UiKit.WRAP, UiKit.WRAP)
        lp.bottomMargin = dp(8)
        t.layoutParams = lp
        return t
    }

    private fun select(i: Int) {
        avatar = i
        for (k in avatars.indices) avatars[k].chosen = k == i
    }

    private fun pickCountry() {
        AlertDialog.Builder(context)
            .setTitle("Country")
            .setItems(COUNTRIES) { _, which ->
                country = COUNTRIES[which]
                countryButton.text = country
            }
            .show()
    }

    private fun save() {
        val n = nameInput.text.toString().trim()
        Settings.playerName = if (n.isEmpty()) "Player" else n
        Settings.avatarIndex = avatar
        Settings.country = country
        onBack()
    }
}
