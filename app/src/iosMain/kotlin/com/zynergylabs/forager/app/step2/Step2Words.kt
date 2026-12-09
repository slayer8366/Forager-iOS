package com.zynergylabs.forager.app.step2

// The panel's and sheets' words. Android's exactly where Android has them (Forager pre-main 959cb67b3,
// `ui/availability/MapQuickSettings.kt:145` to `:154`, `AvailabilitySundownSettings.kt:21` to `:25`, `res/values/strings.xml:16`
// to `:18`); the new ones the owner's as approved (RECORD -306 W1; -323 W6 widened and N3).

const val QUICK_SETTINGS_LABEL = "Quick settings"
const val QUICK_SETTINGS_LABEL_BACK_BY_SET = "Quick settings, Back by set"
const val BACK_BY_TITLE = "Back by"
const val BACK_BY_PICK_LABEL = "Pick a time…"
const val BACK_BY_CLEAR_LABEL = "Clear"
const val BACK_BY_NOT_RECORDING_TEXT = "Start a recording to set a Back by time."
fun backByQuickLabel(hours: Int) = "+$hours h"
const val SUNDOWN_ALERTS_LABEL = "Sundown alerts"
const val DARK_UNDER_TREES_LABEL = "Dark under trees"

/** The owner's four margins, "30 min, 45 min, 1 h, 1 h 30 (Recommended)", in minutes with their labels. */
val DARKNESS_MARGIN_CHOICES: List<Pair<Int, String>> = listOf(30 to "30 min", 45 to "45 min", 60 to "1 h", 90 to "1 h 30")

const val OFF_TRACK_REMINDER_LABEL = "Off-track reminder"
const val SET_LABEL = "Set"
const val CANCEL_LABEL = "Cancel"

/** W6 widened (-323), the standing line at the quick settings' foot (-321 Q10). */
const val W6_STANDING_LINE = "If your iPhone is silenced or in a Focus, Forager's alerts may not be heard or felt."

/** N3 (-323), in Back by's section while a time is set and notifications are off (-321 Q11). */
const val N3_BACK_BY_NOTIFICATIONS_OFF = "Notifications are off for Forager, so your Back by alert won't reach you. Turn them on in Settings."

/** W1 (-306): the button beside N3. */
const val W1_SETTINGS = "Settings"

// Back by's alert title and its two answers, for the sheet a tap opens (-321 Q9), are the alert's own:
// `com.zynergylabs.forager.app.alert.backByTitle`, `BACK_BY_ACTION_IM_BACK_TITLE`, `BACK_BY_ACTION_LATER_TITLE`.

/** The panel's VoiceOver way out, the word the frame's own closers use. */
const val CLOSE_LABEL = "Close"
