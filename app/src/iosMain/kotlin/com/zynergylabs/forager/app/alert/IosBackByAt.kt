package com.zynergylabs.forager.app.alert

import com.zynergylabs.forager.app.domain.BackByChoice
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarIdentifierGregorian
import platform.Foundation.NSCalendarUnitDay
import platform.Foundation.NSCalendarUnitMonth
import platform.Foundation.NSCalendarUnitYear
import platform.Foundation.NSDate
import platform.Foundation.NSDateComponents
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.timeIntervalSince1970

/**
 * The moment a Back by choice names on iPhone (Forager RECORD -2302: "Pick a time" stays in Android; the iPhone has its
 * own rule; report 1.3). Android's algorithm (`BackByAt.kt:13`, `backByAtFor`) on Foundation's calendar: "+1 h" to "+3 h"
 * count from now; a picked clock time is today's date at that hour and minute in [calendar]'s time zone, or the next day's
 * if that is not later than now, the way an alarm clock sets the next occurrence. The date is built from the calendar's
 * own components, so a picked 9:00 is 9:00 on the clock across a daylight-saving change. What Foundation does with a time
 * that does not exist (the spring-forward gap) or exists twice (the fall-back hour) is checked against Java's on the
 * simulator (`IosPickATimeTest`), not assumed.
 *
 * The K review's S2 (RECORD -329, "Fix S2, then merge (Recommended)"): the dates are built on [backByCalendarFor], a
 * Gregorian calendar in the phone's time zone, never on the person's own calendar, which may be Japanese, Buddhist,
 * Hebrew or another. [phoneCalendar] is read for its time zone only; its default follows a zone change while Forager
 * runs.
 */
// PLANT N6: never merged, the rule before RECORD -332 (a picked time rebuilt on the next day).
fun iosBackByAtFor(
    choice: BackByChoice,
    nowEpochMillis: Long,
    phoneCalendar: NSCalendar = NSCalendar.autoupdatingCurrentCalendar,
): Long = when (choice) {
    is BackByChoice.HoursFromNow -> nowEpochMillis + choice.hours * HOUR_MILLIS
    is BackByChoice.AtTime -> {
        val calendar = backByCalendarFor(phoneCalendar)
        val now = NSDate.dateWithTimeIntervalSince1970(nowEpochMillis / 1_000.0)
        val today = calendar.components(NSCalendarUnitYear or NSCalendarUnitMonth or NSCalendarUnitDay, fromDate = now)
        val todayAt = clockTimeOn(calendar, today, choice)
        if (todayAt > nowEpochMillis) {
            todayAt
        } else {
            // The next calendar day, found from today's date at noon so no daylight-saving midnight can move it.
            val noon = NSDateComponents().apply {
                year = today.year; month = today.month; day = today.day; hour = 12L
            }
            val tomorrowNoon = calendar.dateByAddingUnit(NSCalendarUnitDay, value = 1, toDate = checkNotNull(calendar.dateFromComponents(noon)), options = 0uL)
            val tomorrow = calendar.components(NSCalendarUnitYear or NSCalendarUnitMonth or NSCalendarUnitDay, fromDate = checkNotNull(tomorrowNoon))
            clockTimeOn(calendar, tomorrow, choice)
        }
    }
}

/** The calendar "Pick a time" computes on: Gregorian, in [phoneCalendar]'s time zone. */
fun backByCalendarFor(phoneCalendar: NSCalendar): NSCalendar =
    checkNotNull(NSCalendar(calendarIdentifier = checkNotNull(NSCalendarIdentifierGregorian))).apply { timeZone = phoneCalendar.timeZone }

private fun clockTimeOn(calendar: NSCalendar, date: NSDateComponents, choice: BackByChoice.AtTime): Long {
    val at = NSDateComponents().apply {
        year = date.year; month = date.month; day = date.day
        hour = choice.hour.toLong(); minute = choice.minute.toLong(); second = 0L
    }
    val resolved = checkNotNull(calendar.dateFromComponents(at)) { "the calendar could not build $choice" }
    return kotlin.math.round(resolved.timeIntervalSince1970 * 1_000.0).toLong()
}

private const val HOUR_MILLIS = 60L * 60L * 1_000L
