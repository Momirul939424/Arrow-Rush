package com.arrowrush.game.data

import android.content.Context
import java.io.File

/** Reads and writes the save file (app private storage, plain JSON). */
object Storage {
    private const val FILE = "arrowrush_save.json"

    fun load(context: Context) {
        try {
            val f = File(context.filesDir, FILE)
            if (!f.exists()) return
            val d = GameDataJson.fromJson(f.readText(Charsets.UTF_8)) ?: return
            GameData.apply(d)
        } catch (e: Exception) {
            // A broken save must never crash the app: start fresh instead.
        }
    }

    fun save(context: Context) {
        try {
            val json = GameDataJson.toJson(GameData.capture())
            val tmp = File(context.filesDir, "$FILE.tmp")
            tmp.writeText(json, Charsets.UTF_8)
            tmp.renameTo(File(context.filesDir, FILE))
        } catch (e: Exception) {
            // Saving is best effort.
        }
    }
}
