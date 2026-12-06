package com.zynergylabs.forager.app.alert

import com.zynergylabs.forager.app.domain.Alert
import com.zynergylabs.forager.app.domain.AlertKind
import com.zynergylabs.forager.app.domain.WalkBack
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSDateFormatterNoStyle
import platform.Foundation.NSDateFormatterShortStyle
import platform.Foundation.NSLocale
import platform.Foundation.currentLocale
import platform.Foundation.dateWithTimeIntervalSince1970

/**
 * A clock time as the person reads it. In the app, the iPhone's own setting ([SystemClockText]); in tests, a fixed one.
 */
fun interface ClockText {
    fun format(epochMillis: Long): String
}

/** The iPhone's short time style in its current locale: "3:30 PM" or "15:30", as the person has it set. */
object SystemClockText : ClockText {
    override fun format(epochMillis: Long): String = NSDateFormatter().apply {
        dateStyle = NSDateFormatterNoStyle
        timeStyle = NSDateFormatterShortStyle
        locale = NSLocale.currentLocale
    }.stringFromDate(NSDate.dateWithTimeIntervalSince1970(epochMillis / 1_000.0))
}

// Android's words exactly (Forager 5ab4ed49f, app/src/main/res/values/strings.xml:16, :20 to :29), the placeholders as
// Kotlin parameters. The step-2 dispatch (RECORD -326): each kind posts with Android's words.
fun backByTitle(time: String) = "You planned to be back by $time"
const val BACK_BY_ACTION_IM_BACK_TITLE = "I'm back"
const val BACK_BY_ACTION_LATER_TITLE = "+30 min"
fun sundownTitle(sunset: String) = "Sunset at $sunset"
fun sundownMeasured(walk: String, startBy: String) = "The walk back the way you came is about $walk. To finish it before dark, start by $startBy."
fun sundownAtLeast(walk: String, startBy: String) = "The walk back is at least $walk. To finish it before dark, start by $startBy at the latest."
fun sundownMeasuredNow(walk: String) = "The walk back the way you came is about $walk. Start back now to finish before dark."
fun sundownAtLeastNow(walk: String) = "The walk back is at least $walk. Start back now to finish before dark."
const val SUNDOWN_WALK_BACK_UNKNOWN = "The walk back is unknown."
const val SUNSET_TITLE = "The sun has set"
const val SUNSET_TEXT = "Light is going now."

/** Android's channel name (`strings.xml:11`), its title when a sundown alert carries no detail (`AndroidAlertDelivery.kt:373`). */
const val SUNDOWN_NO_DETAIL_TITLE = "Sundown alert"

/**
 * A sundown alert's title and text, as Android's `sundownNotificationText` (`AndroidAlertDelivery.kt:369` to `:394`): the
 * sunset alert's fixed words; the heads-up and leave-by titled with the sunset time, the text by the walk back (about, at
 * least, their "now" forms once the start-by minute is gone, or unknown); an alert with no detail says the walk back is
 * unknown rather than inventing a time.
 */
fun sundownNotificationText(alert: Alert, clock: ClockText): Pair<String, String> {
    if (alert.kind == AlertKind.SUNSET) return SUNSET_TITLE to SUNSET_TEXT
    val detail = alert.sundown ?: return SUNDOWN_NO_DETAIL_TITLE to SUNDOWN_WALK_BACK_UNKNOWN
    val title = sundownTitle(clock.format(detail.sunsetAtEpochMillis))
    val startBy = clock.format(detail.leaveByAtEpochMillis)
    val gone = detail.leaveByHasPassed
    val text = when (val walkBack = detail.walkBack) {
        is WalkBack.About -> if (gone) sundownMeasuredNow(formatWalkDuration(walkBack.millis)) else sundownMeasured(formatWalkDuration(walkBack.millis), startBy)
        is WalkBack.AtLeast -> if (gone) sundownAtLeastNow(formatWalkDuration(walkBack.millis)) else sundownAtLeast(formatWalkDuration(walkBack.millis), startBy)
        WalkBack.Unknown -> SUNDOWN_WALK_BACK_UNKNOWN
    }
    return title to text
}

/** Android's `formatWalkDuration` (`AndroidAlertDelivery.kt:400`): rounded up to the minute; "45 min", "1 h", "1 h 30", "2 h 05". */
fun formatWalkDuration(millis: Long): String {
    val minutes = (millis + 59_999L) / 60_000L
    val hours = minutes / 60
    val rest = minutes % 60
    return when {
        hours == 0L -> "$minutes min"
        rest == 0L -> "$hours h"
        else -> "$hours h ${rest.toString().padStart(2, '0')}"
    }
}
