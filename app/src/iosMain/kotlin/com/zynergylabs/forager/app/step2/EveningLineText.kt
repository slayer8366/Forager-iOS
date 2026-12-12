package com.zynergylabs.forager.app.step2

import com.zynergylabs.forager.app.domain.BackByShown
import com.zynergylabs.forager.app.domain.SundownLine
import com.zynergylabs.forager.app.domain.isShown
import platform.Foundation.NSCalendar
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSDateFormatterNoStyle
import platform.Foundation.NSDateFormatterShortStyle
import platform.Foundation.NSLocale
import platform.Foundation.autoupdatingCurrentLocale
import platform.Foundation.dateWithTimeIntervalSince1970

/**
 * How the evening lines write a clock time, as Android's `SundownClock` (`ui/availability/SundownLineText.kt:22` to `:45`):
 * [full] is the first time on a line, "6:42 PM"; [short] a later one, "5:32". Both follow the iPhone's 12/24-hour setting.
 */
interface EveningClock {
    fun full(epochMillis: Long): String
    fun short(epochMillis: Long): String
}

/**
 * A clock on [calendar]'s time zone and [locale]: its short time style for [full]; for [short] the same in 24-hour, and
 * "h:mm" in 12-hour. Both read at each call.
 */
class CalendarEveningClock(private val calendar: () -> NSCalendar, private val locale: () -> NSLocale) : EveningClock {
    private fun formatter(pattern: String?): NSDateFormatter {
        val zone = calendar().timeZone
        return NSDateFormatter().apply {
            locale = this@CalendarEveningClock.locale()
            if (pattern == null) {
                dateStyle = NSDateFormatterNoStyle
                timeStyle = NSDateFormatterShortStyle
            } else {
                dateFormat = pattern
            }
            // The review's S3: the zone Back by's rule reads (`iosBackByAtFor`, the autoupdating calendar), not the
            // formatter's own; set last, after the locale and the style.
            timeZone = zone
        }
    }

    private fun date(epochMillis: Long) = NSDate.dateWithTimeIntervalSince1970(epochMillis / 1_000.0)

    /** 12-hour when the locale's short time style carries a day-period marker ("a"). */
    private fun twelveHour(): Boolean = NSDateFormatter.dateFormatFromTemplate("j", 0u, locale())?.contains('a') == true

    override fun full(epochMillis: Long): String = formatter(null).stringFromDate(date(epochMillis))

    override fun short(epochMillis: Long): String =
        if (twelveHour()) formatter("h:mm").stringFromDate(date(epochMillis)) else full(epochMillis)
}

/** The iPhone's own: its calendar and locale, following their changes. */
val SystemEveningClock: EveningClock = CalendarEveningClock({ NSCalendar.autoupdatingCurrentCalendar }, { NSLocale.autoupdatingCurrentLocale })

/**
 * The sundown line's words, Android's exactly (`SundownLineText.kt:62` to `:86`, the owner's, RECORD -592, -593), or `null`
 * when it is hidden. Polar night's "Sun stays down today", approved by the owner for both phones (RECORD -346, A).
 */
fun sundownLineText(line: SundownLine, clock: EveningClock): String? = if (!line.isShown()) null else when (line) {
    SundownLine.FindingPosition, SundownLine.SunDoesNotSet -> null
    is SundownLine.BeforeSunset -> {
        val sunset = "Sunset ${clock.full(line.sunsetAtEpochMillis)}"
        val startBack = line.startBackAtEpochMillis
        when {
            startBack == null -> buildString {
                append(sunset)
                append(" · in ")
                append(formatSundownDuration(line.sunsetAtEpochMillis - line.nowEpochMillis))
                line.civilDuskAtEpochMillis?.let { append(" · dark ").append(clock.short(it)) }
            }
            line.nowEpochMillis < startBack -> "$sunset · start back by ${clock.short(startBack)}"
            else -> "$sunset · start back was ${clock.short(startBack)}"
        }
    }
    is SundownLine.AfterSunset -> buildString {
        append("Sun set ").append(clock.full(line.sunsetAtEpochMillis))
        line.civilDuskAtEpochMillis?.let { append(" · dark in ").append(formatSundownDuration(it - line.nowEpochMillis)) }
    }
    is SundownLine.DarkSince -> "Dark since ${clock.full(line.civilDuskAtEpochMillis)}"
    SundownLine.SunStaysDown -> "Sun stays down today"
}

/** Android's `formatSundownDuration` (`:94` to `:105`): rounded **down**, so a countdown never claims more time than there is. */
fun formatSundownDuration(millis: Long): String {
    val minutes = millis.coerceAtLeast(0L) / 60_000L
    val hours = minutes / 60
    val rest = minutes % 60
    return when {
        minutes == 0L -> "less than 1 min"
        hours == 0L -> "$minutes min"
        rest == 0L -> "$hours h"
        else -> "$hours h $rest min"
    }
}

/** "Back by 3:30 PM" in the full clock, Android's `backBySetText` (`MapQuickSettings.kt:157`). */
fun backBySetText(backByAtEpochMillis: Long, clock: EveningClock): String = "$BACK_BY_TITLE ${clock.full(backByAtEpochMillis)}"

/** The strip's Back by line, Android's `backByLineText`: from an hour before the time, and after it while set. */
fun backByLineText(backBy: BackByShown?, clock: EveningClock): String? =
    backBy?.takeIf { it.lineShown }?.let { backBySetText(it.backByAtEpochMillis, clock) }
