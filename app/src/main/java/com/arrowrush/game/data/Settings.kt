package com.arrowrush.game.data

/** User settings and profile. In memory for now; Phase 7 saves them to a JSON file. */
object Settings {
    /** Change this to your own address: Settings > Feedback opens an email to it. */
    const val FEEDBACK_EMAIL = "your-email@example.com"

    var soundOn: Boolean = true
    var vibrationOn: Boolean = true
    var musicOn: Boolean = true
    var voiceOn: Boolean = true
    /** Shows the dotted grid on the board. */
    var guideline: Boolean = true

    var themeIndex: Int = 0

    var playerName: String = "Player"
    var avatarIndex: Int = 0
    var country: String = "Not set"
}
