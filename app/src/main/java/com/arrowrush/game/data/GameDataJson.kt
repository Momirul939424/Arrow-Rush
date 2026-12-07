package com.arrowrush.game.data

import org.json.JSONException
import org.json.JSONObject

/** Converts [GameData] to and from JSON text (used for the save file and backups). */
object GameDataJson {
    private const val VERSION = 1

    fun toJson(d: GameData): String {
        val o = JSONObject()
        o.put("version", VERSION)
        o.put("currentLevel", d.currentLevel)
        o.put("coins", d.coins)
        o.put("totalScore", d.totalScore)
        o.put("levelsToday", d.levelsToday)
        o.put("levelsDay", d.levelsDay)

        val st = JSONObject()
        for ((level, stars) in d.stars) st.put(level.toString(), stars)
        o.put("stars", st)

        val s = JSONObject()
        s.put("sound", d.soundOn)
        s.put("vibration", d.vibrationOn)
        s.put("music", d.musicOn)
        s.put("voice", d.voiceOn)
        s.put("guideline", d.guideline)
        s.put("theme", d.themeIndex)
        o.put("settings", s)

        val p = JSONObject()
        p.put("name", d.playerName)
        p.put("avatar", d.avatarIndex)
        p.put("country", d.country)
        o.put("profile", p)

        val l = JSONObject()
        l.put("tier", d.leagueTier)
        l.put("weekId", d.leagueWeekId)
        l.put("weekScore", d.leagueWeekScore)
        l.put("message", d.leagueMessage ?: JSONObject.NULL)
        o.put("league", l)

        val dl = JSONObject()
        dl.put("doneDay", d.dailyDoneDay)
        dl.put("stars", d.dailyStars)
        o.put("daily", dl)
        return o.toString(2)
    }

    /** Returns null if the text is not a valid save. Values are clamped to sane ranges. */
    fun fromJson(text: String): GameData? {
        try {
            val o = JSONObject(text)
            if (!o.has("currentLevel")) return null
            val d = GameData()
            d.currentLevel = maxOf(1, o.optInt("currentLevel", 1))
            d.coins = maxOf(0, o.optInt("coins", 0))
            d.totalScore = maxOf(0L, o.optLong("totalScore", 0L))
            d.levelsToday = maxOf(0, o.optInt("levelsToday", 0))
            d.levelsDay = maxOf(0, o.optInt("levelsDay", 0))

            val st = o.optJSONObject("stars")
            if (st != null) {
                val keys = st.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val level = k.toIntOrNull() ?: continue
                    d.stars[level] = st.optInt(k, 0).coerceIn(0, 3)
                }
            }

            val s = o.optJSONObject("settings")
            if (s != null) {
                d.soundOn = s.optBoolean("sound", true)
                d.vibrationOn = s.optBoolean("vibration", true)
                d.musicOn = s.optBoolean("music", true)
                d.voiceOn = s.optBoolean("voice", true)
                d.guideline = s.optBoolean("guideline", true)
                d.themeIndex = s.optInt("theme", 0).coerceIn(0, 3)
            }

            val p = o.optJSONObject("profile")
            if (p != null) {
                val name = p.optString("name", "Player").trim()
                d.playerName = if (name.isEmpty()) "Player" else name.take(16)
                d.avatarIndex = p.optInt("avatar", 0).coerceIn(0, 7)
                d.country = p.optString("country", "Not set")
            }

            val l = o.optJSONObject("league")
            if (l != null) {
                d.leagueTier = l.optInt("tier", 0).coerceIn(0, 2)
                d.leagueWeekId = maxOf(0, l.optInt("weekId", 0))
                d.leagueWeekScore = maxOf(0, l.optInt("weekScore", 0))
                d.leagueMessage = if (l.isNull("message")) null else l.optString("message")
            }

            val dl = o.optJSONObject("daily")
            if (dl != null) {
                d.dailyDoneDay = maxOf(0, dl.optInt("doneDay", 0))
                d.dailyStars = dl.optInt("stars", 0).coerceIn(0, 3)
            }
            return d
        } catch (e: JSONException) {
            return null
        }
    }
}
