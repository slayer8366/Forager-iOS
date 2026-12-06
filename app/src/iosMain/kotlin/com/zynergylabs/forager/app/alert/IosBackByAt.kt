package com.zynergylabs.forager.app.alert

import com.zynergylabs.forager.app.domain.BackByChoice
import platform.Foundation.NSCalendar
import platform.Foundation.NSDate
import platform.Foundation.NSTimeZone
import platform.Foundation.dateWithTimeIntervalSince1970

/**
 * The moment a Back by choice names on iPhone, exactly as Android's `backByAtFor` names it (Forager 5ab4ed49f,
 * `app/src/main/java/.../domain/BackByAt.kt:13`; Forager RECORD -2302; the owner, RECORD -332: "Fix iPhone to Android's").
 * "+1 h" to "+3 h" count from now. A picked clock time:
 *
 * 1. today's date (in the phone's time zone) at that hour and minute, resolved as Java's `ZonedDateTime.of` resolves a local
 *    date-time: a time in a gap moves later by the length of the gap, a time that exists twice takes the earlier offset;
 * 2. if that is not later than now, the same local date-time one day later (`plusDays(1)`: a 2:30 moved to 3:30 by a gap
 *    stays 3:30), resolved preferring the offset it had.
 *
 * Done on the time zone's own offsets ([NSTimeZone.secondsFromGMTForDate]) and day arithmetic on local milliseconds, so no
 * calendar of the person's is involved (the K review's S2). [phoneCalendar] is read for its time zone only; its default
 * follows a zone change while Forager runs. Report `docs/audits/2026-12-05-step2-alerts-ios.md`, sections 3 and 4.
 */
fun iosBackByAtFor(
    choice: BackByChoice,
    nowEpochMillis: Long,
    phoneCalendar: NSCalendar = NSCalendar.autoupdatingCurrentCalendar,
): Long = when (choice) {
    is BackByChoice.HoursFromNow -> nowEpochMillis + choice.hours * HOUR_MILLIS
    is BackByChoice.AtTime -> {
        val zone = phoneCalendar.timeZone
        val todayLocal = (nowEpochMillis + offsetAt(zone, nowEpochMillis)).floorDiv(DAY_MILLIS) * DAY_MILLIS
        val today = resolveLocal(zone, todayLocal + choice.hour * HOUR_MILLIS + choice.minute * MINUTE_MILLIS, preferredOffset = null)
        if (today > nowEpochMillis) {
            today
        } else {
            val todayOffset = offsetAt(zone, today)
            resolveLocal(zone, today + todayOffset + DAY_MILLIS, preferredOffset = todayOffset)
        }
    }
}

/**
 * The instant of [localMillis] (a local date-time written as milliseconds, as if UTC) in [zone], as Java's
 * `ZonedDateTime.ofLocal` resolves it: one valid offset, that one; two (a repeated time), [preferredOffset] if it is one of
 * them, else the earlier (the offset before the change); none (a gap), the offset before the gap, which moves the time
 * later by the gap's length.
 */
private fun resolveLocal(zone: NSTimeZone, localMillis: Long, preferredOffset: Long?): Long {
    // Offset changes are hours apart at most; one well before and one well after this local time cover any change near it.
    val before = offsetAt(zone, localMillis - SPAN_MILLIS)
    val after = offsetAt(zone, localMillis + SPAN_MILLIS)
    val valid = listOf(before, after).distinct().filter { offsetAt(zone, localMillis - it) == it }
    val offset = when {
        valid.size == 1 -> valid.single()
        valid.size > 1 -> preferredOffset?.takeIf { it in valid } ?: before
        else -> before
    }
    return localMillis - offset
}

private fun offsetAt(zone: NSTimeZone, epochMillis: Long): Long =
    zone.secondsFromGMTForDate(NSDate.dateWithTimeIntervalSince1970(epochMillis / 1_000.0)) * 1_000L

private const val MINUTE_MILLIS = 60L * 1_000L
private const val HOUR_MILLIS = 60L * MINUTE_MILLIS
private const val DAY_MILLIS = 24L * HOUR_MILLIS
private const val SPAN_MILLIS = 26L * HOUR_MILLIS
