package com.arrowrush.game.game

import java.util.Random

/** The player's league progress. */
class LeagueState {
    var tier: Int = 0
    /** Week the score belongs to (0 = not started yet). */
    var weekId: Int = 0
    var weekScore: Int = 0
    /** Promotion / demotion message waiting to be shown. */
    var message: String? = null
}

class LeagueEntry(val name: String, val avatar: Int, val score: Int, val isPlayer: Boolean)

/**
 * Local, fake league. The other 29 players are invented characters whose scores grow
 * through the week (deterministic for a given week and tier).
 */
object LeagueEngine {
    val TIER_NAMES = arrayOf("Bronze", "Silver", "Gold")
    const val BOARD_SIZE = 30
    const val PROMOTE_RANK = 10
    const val DEMOTE_FROM_RANK = 26
    const val WEEK_MS = 7L * 24L * 3600L * 1000L

    private val TIER_MIN = intArrayOf(800, 3000, 6000)
    private val TIER_RANGE = intArrayOf(3700, 6000, 8000)

    private val NAMES = arrayOf(
        "Nova", "PixelFox", "Mira", "Zed", "Luma", "BoltRider", "Kiko", "Arrowhead",
        "Sora", "Echo7", "Jinx", "Tano", "Velo", "Ember", "Quill", "Rhea", "Blip",
        "Onyx", "Fable", "Dash", "Nimbus", "Taro", "Wren", "Cobalt", "Pika", "Rune",
        "Sable", "Yuki", "Zephyr", "Atlas", "Bree", "Cinder", "Dune", "Ember_X",
        "Flux", "Gale", "Halo", "Iris", "Jade", "Kite", "Lynx", "Moss", "Nix",
        "Orbit", "Pebble", "Quartz"
    )

    private fun pickNames(weekId: Int, tier: Int): List<String> {
        val rnd = Random(weekId * 31L + tier)
        val list = ArrayList<String>()
        for (n in NAMES) list.add(n)
        for (i in list.size - 1 downTo 1) {
            val j = rnd.nextInt(i + 1)
            val t = list[i]
            list[i] = list[j]
            list[j] = t
        }
        return list.subList(0, BOARD_SIZE - 1)
    }

    /**
     * Builds the sorted board (best first).
     * [fraction] = how much of the week has passed (0..1).
     */
    fun buildBoard(
        weekId: Int,
        tier: Int,
        fraction: Double,
        playerName: String,
        playerAvatar: Int,
        playerScore: Int
    ): List<LeagueEntry> {
        val t = tier.coerceIn(0, TIER_NAMES.size - 1)
        val names = pickNames(weekId, t)
        val list = ArrayList<LeagueEntry>()
        for (i in 0 until BOARD_SIZE - 1) {
            val rnd = Random(weekId * 1009L + t * 101L + i)
            val target = TIER_MIN[t] + rnd.nextInt(TIER_RANGE[t])
            val pace = 0.75 + rnd.nextDouble() * 0.5
            val f = minOf(1.0, maxOf(0.0, fraction) * pace)
            list.add(LeagueEntry(names[i], rnd.nextInt(8), (target * f).toInt(), false))
        }
        list.add(LeagueEntry(playerName, playerAvatar, playerScore, true))
        list.sortWith(
            compareByDescending<LeagueEntry> { it.score }
                .thenBy { it.isPlayer }
                .thenBy { it.name }
        )
        return list
    }

    /** 1-based rank of the player on a board. */
    fun rankOf(board: List<LeagueEntry>): Int {
        for (i in board.indices) {
            if (board[i].isPlayer) return i + 1
        }
        return board.size
    }

    /** +1 = move up, -1 = move down, 0 = stay. */
    fun weekOutcome(rank: Int): Int =
        if (rank <= PROMOTE_RANK) 1 else if (rank >= DEMOTE_FROM_RANK) -1 else 0

    /**
     * Call when the app opens. If a new week started, the old week is judged:
     * the tier changes and a message is stored in [LeagueState.message].
     */
    fun rollover(state: LeagueState, currentWeekId: Int, name: String, avatar: Int) {
        if (state.weekId == 0) {
            state.weekId = currentWeekId
            return
        }
        if (state.weekId == currentWeekId) return

        val board = buildBoard(state.weekId, state.tier, 1.0, name, avatar, state.weekScore)
        val rank = rankOf(board)
        val outcome = weekOutcome(rank)
        var newTier = state.tier
        val msg: String
        if (outcome > 0 && state.tier < TIER_NAMES.size - 1) {
            newTier = state.tier + 1
            msg = "You finished #$rank and moved up to ${TIER_NAMES[newTier]} League!"
        } else if (outcome > 0) {
            msg = "You finished #$rank in ${TIER_NAMES[state.tier]} League. Great work, stay on top!"
        } else if (outcome < 0 && state.tier > 0) {
            newTier = state.tier - 1
            msg = "You finished #$rank and dropped to ${TIER_NAMES[newTier]} League. Climb back this week!"
        } else if (outcome < 0) {
            msg = "You finished #$rank. Keep playing to climb out of the bottom!"
        } else {
            msg = "You finished #$rank and stay in ${TIER_NAMES[state.tier]} League."
        }
        state.tier = newTier
        state.weekId = currentWeekId
        state.weekScore = 0
        state.message = msg
    }
}
