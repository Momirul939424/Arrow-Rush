package com.arrowrush.game.ui

import android.app.Activity
import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.net.Uri
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.arrowrush.game.data.CloudSync
import com.arrowrush.game.data.Settings
import com.arrowrush.game.util.SoundManager

/** Settings: profile, switches, backup, rate, feedback and legal pages. */
class SettingsScreen(
    context: Context,
    private val onBack: () -> Unit,
    private val onProfile: () -> Unit,
    private val onPrivacy: () -> Unit,
    private val onTerms: () -> Unit,
    private val onExport: () -> Unit,
    private val onImport: () -> Unit
) : FrameLayout(context) {

    private fun dp(v: Int): Int = UiKit.dp(context, v)

    init {
        setBackgroundColor(UiColors.CREAM)
        val col = LinearLayout(context)
        col.orientation = LinearLayout.VERTICAL
        addView(col, FrameLayout.LayoutParams(UiKit.MATCH, UiKit.MATCH))
        col.addView(UiKit.topBar(context, "Settings", onBack),
            LinearLayout.LayoutParams(UiKit.MATCH, dp(56)))

        val scroll = ScrollView(context)
        val list = LinearLayout(context)
        list.orientation = LinearLayout.VERTICAL
        list.setPadding(dp(16), dp(4), dp(16), dp(24))
        scroll.addView(list, FrameLayout.LayoutParams(UiKit.MATCH, UiKit.WRAP))
        col.addView(scroll, LinearLayout.LayoutParams(UiKit.MATCH, 0, 1f))

        // ---- profile card
        val profile = LinearLayout(context)
        profile.orientation = LinearLayout.HORIZONTAL
        profile.gravity = Gravity.CENTER_VERTICAL
        profile.setPadding(dp(14), dp(12), dp(14), dp(12))
        profile.background = UiKit.roundBg(context, UiColors.CARD, 20f, UiColors.LINE)
        profile.isClickable = true
        profile.setOnClickListener { onProfile() }
        val avatar = AvatarView(context, Settings.avatarIndex)
        profile.addView(avatar, LinearLayout.LayoutParams(dp(52), dp(52)))
        val names = LinearLayout(context)
        names.orientation = LinearLayout.VERTICAL
        val nm = TextView(context)
        nm.text = Settings.playerName
        nm.textSize = 18f
        nm.typeface = Typeface.DEFAULT_BOLD
        nm.setTextColor(UiColors.BROWN)
        val ct = TextView(context)
        ct.text = Settings.country
        ct.textSize = 13f
        ct.setTextColor(UiColors.MUTED)
        names.addView(nm, LinearLayout.LayoutParams(UiKit.WRAP, UiKit.WRAP))
        names.addView(ct, LinearLayout.LayoutParams(UiKit.WRAP, UiKit.WRAP))
        val nlp = LinearLayout.LayoutParams(0, UiKit.WRAP, 1f)
        nlp.leftMargin = dp(14)
        profile.addView(names, nlp)
        val chev = TextView(context)
        chev.text = "\u203A"
        chev.textSize = 26f
        chev.setTextColor(UiColors.MUTED)
        profile.addView(chev, LinearLayout.LayoutParams(UiKit.WRAP, UiKit.WRAP))
        list.addView(profile, LinearLayout.LayoutParams(UiKit.MATCH, UiKit.WRAP))

        // ---- switches
        val switches = UiKit.section(context)
        switches.addView(UiKit.switchRow(context, "Sound", Settings.soundOn) { Settings.soundOn = it })
        switches.addView(UiKit.divider(context))
        switches.addView(UiKit.switchRow(context, "Vibration", Settings.vibrationOn) { Settings.vibrationOn = it })
        switches.addView(UiKit.divider(context))
        switches.addView(UiKit.switchRow(context, "Music", Settings.musicOn) {
            Settings.musicOn = it
            SoundManager.refreshMusic()
        })
        switches.addView(UiKit.divider(context))
        switches.addView(UiKit.switchRow(context, "Voice", Settings.voiceOn) { Settings.voiceOn = it })
        switches.addView(UiKit.divider(context))
        switches.addView(UiKit.switchRow(context, "Guideline", Settings.guideline) { Settings.guideline = it })
        addSection(list, switches)

        // ---- backup, rate, feedback
        val actions = UiKit.section(context)
        actions.addView(UiKit.chevronRow(context, CloudSync.label()) { CloudSync.toggle(context as Activity) })
        actions.addView(UiKit.divider(context))
        actions.addView(UiKit.chevronRow(context, "Save Your Progress") { backupDialog() })
        actions.addView(UiKit.divider(context))
        actions.addView(UiKit.chevronRow(context, "Rate Us") { rateUs() })
        actions.addView(UiKit.divider(context))
        actions.addView(UiKit.chevronRow(context, "Feedback") { sendFeedback() })
        addSection(list, actions)

        // ---- legal
        val legal = UiKit.section(context)
        legal.addView(UiKit.chevronRow(context, "Privacy Policy") { onPrivacy() })
        legal.addView(UiKit.divider(context))
        legal.addView(UiKit.chevronRow(context, "Terms of Service") { onTerms() })
        addSection(list, legal)
    }

    private fun addSection(parent: LinearLayout, section: LinearLayout) {
        val lp = LinearLayout.LayoutParams(UiKit.MATCH, UiKit.WRAP)
        lp.topMargin = dp(14)
        parent.addView(section, lp)
    }

    private fun backupDialog() {
        AlertDialog.Builder(context)
            .setTitle("Save Your Progress")
            .setItems(arrayOf("Export a backup file", "Restore from a backup file")) { _, which ->
                if (which == 0) onExport() else onImport()
            }
            .show()
    }

    private fun toast(msg: String) {
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }

    private fun rateUs() {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW,
                Uri.parse("market://details?id=" + context.packageName)))
        } catch (e: ActivityNotFoundException) {
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://play.google.com/store/apps/details?id=" + context.packageName)))
            } catch (e2: ActivityNotFoundException) {
                toast("No store app found")
            }
        }
    }

    private fun sendFeedback() {
        val i = Intent(Intent.ACTION_SENDTO)
        i.data = Uri.parse("mailto:")
        i.putExtra(Intent.EXTRA_EMAIL, arrayOf(Settings.FEEDBACK_EMAIL))
        i.putExtra(Intent.EXTRA_SUBJECT, "Arrow Rush feedback")
        try {
            context.startActivity(i)
        } catch (e: ActivityNotFoundException) {
            toast("No email app found")
        }
    }
}
