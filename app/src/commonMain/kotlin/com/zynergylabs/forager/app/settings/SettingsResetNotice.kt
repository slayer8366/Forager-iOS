package com.zynergylabs.forager.app.settings

/**
 * Android's words for a settings file that could not be read and was reset (Android `domain/SettingsResetNotice.kt:43`, the
 * owner there, RECORD -660 item 2: "Reset it and say so once (Recommended)"), shown in the message bar until dismissed
 * (RECORD -661 there). Raised by the iOS store's `settingsReset` (seam S4); posted by the frame's side (piece B).
 */
const val SETTINGS_RESET_MESSAGE = "Some settings couldn't be read and were reset. Check Settings."

/** The message's action, which opens Settings at its top (Android `domain/SettingsResetNotice.kt:46`; RECORD -661 there). */
const val SETTINGS_RESET_ACTION_LABEL = "Settings"
