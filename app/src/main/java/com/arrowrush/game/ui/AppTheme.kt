package com.arrowrush.game.ui

import com.arrowrush.game.data.Settings

/** Colours of one board theme. */
class AppTheme(
    val name: String,
    val bg: Int,
    val arrow: Int,
    val dot: Int,
    /** Colour of icons and texts on the game screen. */
    val ink: Int,
    /** Colour of the "Level N" title. */
    val accent: Int
)

object Themes {
    val ALL = arrayOf(
        AppTheme("Cream", 0xFFF5EBDC.toInt(), 0xFF2B2118.toInt(), 0xFFCDBFAE.toInt(),
            0xFF2B2118.toInt(), 0xFFB8742E.toInt()),
        AppTheme("Dark", 0xFF1F1B17.toInt(), 0xFFEFE3CF.toInt(), 0xFF4A4036.toInt(),
            0xFFEFE3CF.toInt(), 0xFFF2A33A.toInt()),
        AppTheme("Mint", 0xFFDDF1E6.toInt(), 0xFF1F4D3A.toInt(), 0xFFA9D3BC.toInt(),
            0xFF1F4D3A.toInt(), 0xFF2E7D5B.toInt()),
        AppTheme("Sky", 0xFFDCEBF8.toInt(), 0xFF1D3F66.toInt(), 0xFFA8C7E3.toInt(),
            0xFF1D3F66.toInt(), 0xFF2F6DB5.toInt())
    )

    fun current(): AppTheme = ALL[Settings.themeIndex.coerceIn(0, ALL.size - 1)]
}
