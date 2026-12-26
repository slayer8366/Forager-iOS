package com.zynergylabs.forager.app.waypoint

import com.zynergylabs.forager.app.domain.model.WaypointDesignation
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSLocale
import platform.Foundation.NSTimeZone
import platform.Foundation.currentLocale
import platform.Foundation.dateWithTimeIntervalSince1970

/**
 * The default name of a recording's automatic waypoint, as Android's `autoWaypointName` (Forager pre-main 88cea1aa5,
 * `app/src/main/java/com/zynergylabs/forager/app/domain/AutoWaypointName.kt:21-32`): "Start · Sep 5, 2026, 9:41 AM", or
 * "Start · Sep 5, 2026, 09:41" when [is24HourClock]; "End · …" for an end. Android's patterns, "MMM d, yyyy, h:mm a" and
 * "MMM d, yyyy, HH:mm" with `Locale.US` (`:31-32`), here with `en_US_POSIX`, so the month and AM/PM are always US English (the
 * name is stored text, `:17-19`), in [zone]. The label and the time are joined by " · " (U+0020 U+00B7 U+0020), as `:28`.
 * Rewritten, not copied: Android's uses `java.time`. An owed move into `:shared`.
 */
fun autoWaypointName(designation: WaypointDesignation, epochMillis: Long, zone: NSTimeZone, is24HourClock: Boolean): String {
    val label = when (designation) {
        WaypointDesignation.ORIGIN -> "Start"
        WaypointDesignation.END -> "End"
    }
    val formatter = NSDateFormatter()
    formatter.locale = NSLocale(localeIdentifier = "en_US_POSIX")
    formatter.timeZone = zone
    formatter.dateFormat = if (is24HourClock) AUTO_WAYPOINT_TIME_FORMAT_24 else AUTO_WAYPOINT_TIME_FORMAT_12
    val time = formatter.stringFromDate(NSDate.dateWithTimeIntervalSince1970(epochMillis / 1_000.0))
    return "$label · $time"
}

private const val AUTO_WAYPOINT_TIME_FORMAT_12 = "MMM d, yyyy, h:mm a"
private const val AUTO_WAYPOINT_TIME_FORMAT_24 = "MMM d, yyyy, HH:mm"

/**
 * Whether the phone shows 24-hour time: the hour symbol the locale's "j" template gives, as the Journal's
 * (`im/journal/IosJournalTexts.kt:39-42`), copied rather than reached into the Journal's file.
 */
fun phoneUses24HourClock(locale: NSLocale = NSLocale.currentLocale): Boolean {
    val pattern = NSDateFormatter.dateFormatFromTemplate("j", 0u, locale) ?: return false
    return 'a' !in pattern && 'b' !in pattern && 'B' !in pattern
}
