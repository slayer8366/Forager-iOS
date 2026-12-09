package com.zynergylabs.forager.app.journal

import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSLocale
import platform.Foundation.NSLocaleMeasurementSystem
import platform.Foundation.NSTimeZone
import platform.Foundation.currentLocale
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.decimalSeparator
import platform.Foundation.localTimeZone

/**
 * The phone's date, clock and units for the Journal:
 * - the date and time in Android's patterns (`DisplayDates.kt`: "MMM d, yyyy", then "h:mm a" or "HH:mm"), month and
 *   day-period names in the phone's language, the phone's time zone;
 * - 12- or 24-hour from the phone's setting (the hour symbol its locale's "j" template gives, as Apple documents for this);
 * - the units by the region (RECORD -348, "Follow the iPhone's region"): "Metric" is kilometres; "U.S." and "U.K." are
 *   miles, since both regions give walking distances in miles; Android has only these two systems;
 * - the region's decimal separator, which Android's distance takes from its default locale.
 * Each read when asked, so a change in Settings shows at the next list read.
 */
class IosJournalTexts(
    private val locale: () -> NSLocale = { NSLocale.currentLocale },
    private val zone: () -> NSTimeZone = { NSTimeZone.localTimeZone },
) : JournalTexts {
    override fun dateTime(epochMillis: Long): String {
        val date = NSDate.dateWithTimeIntervalSince1970(epochMillis / 1_000.0)
        val time = if (is24Hour()) "HH:mm" else "h:mm a"
        return "${format(date, "MMM d, yyyy")}, ${format(date, time)}"
    }

    override val unit: DistanceUnit
        get() = if (locale().objectForKey(NSLocaleMeasurementSystem) as? String == "Metric") DistanceUnit.KILOMETERS else DistanceUnit.MILES

    override val decimalSeparator: Char
        get() = locale().decimalSeparator.firstOrNull() ?: '.'

    fun is24Hour(): Boolean {
        val pattern = NSDateFormatter.dateFormatFromTemplate("j", 0u, locale()) ?: return false
        return 'a' !in pattern && 'b' !in pattern && 'B' !in pattern
    }

    private fun format(date: NSDate, pattern: String): String {
        val formatter = NSDateFormatter()
        formatter.locale = locale()
        formatter.timeZone = zone()
        formatter.dateFormat = pattern
        return formatter.stringFromDate(date)
    }
}
