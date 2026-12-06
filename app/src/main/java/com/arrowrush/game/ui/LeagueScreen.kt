package com.arrowrush.game.ui

import android.content.Context
import android.graphics.Typeface
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.arrowrush.game.data.Settings
import com.arrowrush.game.data.SessionState
import com.arrowrush.game.game.LeagueEngine
import com.arrowrush.game.game.LeagueEntry
import com.arrowrush.game.util.TimeUtil

/** League board: invented players, ranks and scores; your row is highlighted. */
class LeagueScreen(
    context: Context,
    private val onBack: () -> Unit,
    private val onPlay: () -> Unit
) : FrameLayout(context) {

    private fun dp(v: Int): Int = UiKit.dp(context, v)

    init {
        setBackgroundColor(UiColors.CREAM)
        val st = SessionState.league
        val now = System.currentTimeMillis()
        val tierName = LeagueEngine.TIER_NAMES[st.tier]
        val until = TimeUtil.millisUntilWeekEnd(now)
        val fraction = (1.0 - until.toDouble() / LeagueEngine.WEEK_MS).coerceIn(0.0, 1.0)
        val board = LeagueEngine.buildBoard(
            TimeUtil.weekId(now), st.tier, fraction,
            Settings.playerName, Settings.avatarIndex, st.weekScore
        )
        val myRank = LeagueEngine.rankOf(board)

        val column = LinearLayout(context)
        column.orientation = LinearLayout.VERTICAL
        addView(column, FrameLayout.LayoutParams(UiKit.MATCH, UiKit.MATCH))

        column.addView(UiKit.topBar(context, "$tierName League", onBack),
            LinearLayout.LayoutParams(UiKit.MATCH, dp(56)))

        val info = TextView(context)
        val down = LeagueEngine.BOARD_SIZE - LeagueEngine.DEMOTE_FROM_RANK + 1
        info.text = "Ends in ${TimeUtil.formatCountdown(until)}   \u00B7   " +
            "Top ${LeagueEngine.PROMOTE_RANK} move up   \u00B7   Bottom $down move down"
        info.textSize = 12f
        info.setTextColor(UiColors.MUTED)
        info.gravity = Gravity.CENTER
        val infoLp = LinearLayout.LayoutParams(UiKit.MATCH, UiKit.WRAP)
        infoLp.bottomMargin = dp(8)
        column.addView(info, infoLp)

        // Promotion / demotion message from last week (shown once)
        val msg = st.message
        if (msg != null) {
            val banner = TextView(context)
            banner.text = msg
            banner.textSize = 14f
            banner.typeface = Typeface.DEFAULT_BOLD
            banner.setTextColor(UiColors.BROWN)
            banner.gravity = Gravity.CENTER
            banner.setPadding(dp(14), dp(10), dp(14), dp(10))
            banner.background = UiKit.roundBg(context, 0x55F2A33A, 16f)
            val bLp = LinearLayout.LayoutParams(UiKit.MATCH, UiKit.WRAP)
            bLp.leftMargin = dp(12)
            bLp.rightMargin = dp(12)
            bLp.bottomMargin = dp(8)
            column.addView(banner, bLp)
            st.message = null
        }

        // Board
        val scroll = ScrollView(context)
        val list = LinearLayout(context)
        list.orientation = LinearLayout.VERTICAL
        list.setPadding(dp(12), 0, dp(12), dp(8))
        for (i in board.indices) {
            list.addView(row(i + 1, board[i]), LinearLayout.LayoutParams(UiKit.MATCH, dp(56)))
        }
        scroll.addView(list, FrameLayout.LayoutParams(UiKit.MATCH, UiKit.WRAP))
        column.addView(scroll, LinearLayout.LayoutParams(UiKit.MATCH, 0, 1f))

        // Your row + Let's play
        val bottom = LinearLayout(context)
        bottom.orientation = LinearLayout.VERTICAL
        bottom.setPadding(dp(12), dp(8), dp(12), dp(16))
        bottom.addView(row(myRank, board[myRank - 1]), LinearLayout.LayoutParams(UiKit.MATCH, dp(56)))
        val play = UiKit.button(context, "Let's play", UiColors.PURPLE, 0xFFFFFFFF.toInt()) { onPlay() }
        val playLp = LinearLayout.LayoutParams(UiKit.MATCH, dp(56))
        playLp.topMargin = dp(10)
        bottom.addView(play, playLp)
        column.addView(bottom, LinearLayout.LayoutParams(UiKit.MATCH, UiKit.WRAP))
    }

    private fun rankColor(rank: Int): Int = when {
        rank == 1 -> UiColors.GOLD
        rank == 2 -> 0xFF9AA3AD.toInt()
        rank == 3 -> 0xFFC9824A.toInt()
        rank <= LeagueEngine.PROMOTE_RANK -> UiColors.GREEN
        rank >= LeagueEngine.DEMOTE_FROM_RANK -> UiColors.RED
        else -> UiColors.BROWN
    }

    private fun row(rank: Int, e: LeagueEntry): LinearLayout {
        val r = LinearLayout(context)
        r.orientation = LinearLayout.HORIZONTAL
        r.gravity = Gravity.CENTER_VERTICAL
        r.setPadding(dp(8), 0, dp(14), 0)
        if (e.isPlayer) r.background = UiKit.roundBg(context, 0x44F2A33A, 16f)

        val rk = TextView(context)
        rk.text = rank.toString()
        rk.textSize = 17f
        rk.typeface = Typeface.DEFAULT_BOLD
        rk.gravity = Gravity.CENTER
        rk.setTextColor(rankColor(rank))
        r.addView(rk, LinearLayout.LayoutParams(dp(40), UiKit.WRAP))

        val avatar = AvatarView(context, e.avatar)
        r.addView(avatar, LinearLayout.LayoutParams(dp(40), dp(40)))

        val name = TextView(context)
        name.text = if (e.isPlayer) e.name + " (You)" else e.name
        name.textSize = 16f
        name.typeface = if (e.isPlayer) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        name.setTextColor(UiColors.BROWN)
        name.setSingleLine(true)
        val nLp = LinearLayout.LayoutParams(0, UiKit.WRAP, 1f)
        nLp.leftMargin = dp(10)
        r.addView(name, nLp)

        val score = TextView(context)
        score.text = e.score.toString()
        score.textSize = 16f
        score.typeface = Typeface.DEFAULT_BOLD
        score.setTextColor(UiColors.BROWN)
        r.addView(score, LinearLayout.LayoutParams(UiKit.WRAP, UiKit.WRAP))
        return r
    }
}
