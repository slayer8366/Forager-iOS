package com.zynergylabs.forager.app.alert

import com.zynergylabs.forager.app.domain.BACK_BY_QUICK_HOURS
import com.zynergylabs.forager.app.domain.BackByChoice
import kotlin.test.Test
import kotlin.test.assertEquals
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarIdentifierBuddhist
import platform.Foundation.NSCalendarIdentifierGregorian
import platform.Foundation.NSCalendarIdentifierHebrew
import platform.Foundation.NSCalendarIdentifierIslamic
import platform.Foundation.NSCalendarIdentifierJapanese
import platform.Foundation.NSTimeZone
import platform.Foundation.timeZoneWithName

/**
 * The iPhone's "Pick a time" rule (Forager RECORD -2302; report 1.3) against Android's `BackByTest` cases for `backByAtFor`
 * (Forager 5ab4ed49f, `app/src/test/.../domain/BackByTest.kt`), the same zone and moments; and two daylight-saving edges
 * Android's tests do not cover, expected as Java's `ZonedDateTime.of` resolves them (a time in the spring-forward gap moves
 * later by the gap; a repeated time takes the earlier offset). On the simulator, Foundation's calendar. Prints STEP2 lines.
 */
class IosPickATimeTest {

    private val calendar = NSCalendar(calendarIdentifier = NSCalendarIdentifierGregorian).apply {
        timeZone = checkNotNull(NSTimeZone.timeZoneWithName("America/Los_Angeles"))
    }

    // Pacific: daylight time is UTC-7, standard time UTC-8. 2026: daylight from 8 March, standard from 1 November.
    private val now = utc(2026, 10, 7, 21, 10) + 25_000L // 2:10:25 PM PDT on 7 October

    @Test
    fun plusOneTwoAndThreeHoursCountFromNow() {
        assertEquals(now + HOUR, iosBackByAtFor(BackByChoice.HoursFromNow(1), now, calendar))
        assertEquals(now + 2 * HOUR, iosBackByAtFor(BackByChoice.HoursFromNow(2), now, calendar))
        assertEquals(now + 3 * HOUR, iosBackByAtFor(BackByChoice.HoursFromNow(3), now, calendar))
        assertEquals(listOf(1, 2, 3), BACK_BY_QUICK_HOURS, "the menu's three, in order")
    }

    @Test
    fun aPickedTimeLaterTodayIsTodays() {
        assertEquals(utc(2026, 10, 7, 22, 30), iosBackByAtFor(BackByChoice.AtTime(15, 30), now, calendar))
    }

    @Test
    fun aPickedTimeEarlierThanNowIsTomorrows() {
        assertEquals(utc(2026, 10, 8, 16, 0), iosBackByAtFor(BackByChoice.AtTime(9, 0), now, calendar))
    }

    @Test
    fun aPickedTimeInTheCurrentMinuteAlreadyBegunIsTomorrows() {
        assertEquals(utc(2026, 10, 8, 21, 10), iosBackByAtFor(BackByChoice.AtTime(14, 10), now, calendar))
    }

    @Test
    fun aPickedTimeAcrossTheFallBackIsThatClockTimeTomorrow() {
        val lateOnSaturday = utc(2026, 11, 1, 6, 0) // 11:00 PM PDT, 31 October
        val picked = iosBackByAtFor(BackByChoice.AtTime(9, 0), lateOnSaturday, calendar)
        assertEquals(utc(2026, 11, 1, 17, 0), picked, "9:00 AM PST, 1 November")
        assertEquals(11 * HOUR, picked - lateOnSaturday, "ten clock hours, eleven elapsed: the hour is repeated")
    }

    @Test
    fun aPickedTimeInTheSpringForwardGapMovesLaterByTheGapAsJavas() {
        val saturdayEvening = utc(2026, 3, 8, 4, 0) // 8:00 PM PST, 7 March
        val picked = iosBackByAtFor(BackByChoice.AtTime(2, 30), saturdayEvening, calendar)
        println("STEP2 gap: 2:30 on 8 March 2026 resolves to ${picked} (Java: ${utc(2026, 3, 8, 10, 30)}, 3:30 AM PDT)")
        assertEquals(utc(2026, 3, 8, 10, 30), picked, "Java: 3:30 AM PDT")
    }

    @Test
    fun aPickedTimeInTheRepeatedFallBackHourTakesTheEarlierOffsetAsJavas() {
        val saturdayEvening = utc(2026, 11, 1, 3, 0) // 8:00 PM PDT, 31 October
        val picked = iosBackByAtFor(BackByChoice.AtTime(1, 30), saturdayEvening, calendar)
        println("STEP2 overlap: 1:30 on 1 November 2026 resolves to ${picked} (Java: ${utc(2026, 11, 1, 8, 30)}, the first 1:30, PDT)")
        assertEquals(utc(2026, 11, 1, 8, 30), picked, "Java: the earlier offset, 1:30 AM PDT")
    }

    private fun phoneCalendar(identifier: String) = checkNotNull(NSCalendar(calendarIdentifier = identifier)).apply {
        timeZone = checkNotNull(NSTimeZone.timeZoneWithName("America/Los_Angeles"))
    }

    private val notGregorian = listOf(NSCalendarIdentifierJapanese, NSCalendarIdentifierBuddhist, NSCalendarIdentifierHebrew, NSCalendarIdentifierIslamic)

    /** The K review's S2 (RECORD -329): the rule computes on Gregorian in the phone's zone, whatever the phone's calendar. */
    @Test
    fun theRuleComputesOnAGregorianCalendarInThePhonesZoneWhateverThePhonesCalendar() {
        for (identifier in notGregorian.map { checkNotNull(it) }) {
            val used = backByCalendarFor(phoneCalendar(identifier))
            println("STEP2 S2: a ${identifier} phone calendar computes on ${used.calendarIdentifier} in ${used.timeZone.name}")
            assertEquals(NSCalendarIdentifierGregorian, used.calendarIdentifier, "for a $identifier phone")
            assertEquals("America/Los_Angeles", used.timeZone.name, "the phone's zone, for a $identifier phone")
        }
    }

    @Test
    fun aNonGregorianPhoneGetsAndroidsAnswers() {
        for (identifier in notGregorian.map { checkNotNull(it) }) {
            val phone = phoneCalendar(identifier)
            val answers = listOf(
                iosBackByAtFor(BackByChoice.AtTime(15, 30), now, phone),
                iosBackByAtFor(BackByChoice.AtTime(9, 0), now, phone),
                iosBackByAtFor(BackByChoice.AtTime(14, 10), now, phone),
                iosBackByAtFor(BackByChoice.AtTime(9, 0), utc(2026, 11, 1, 6, 0), phone),
            )
            println("STEP2 S2: a $identifier phone: $answers")
            assertEquals(
                listOf(utc(2026, 10, 7, 22, 30), utc(2026, 10, 8, 16, 0), utc(2026, 10, 8, 21, 10), utc(2026, 11, 1, 17, 0)),
                answers,
                "a $identifier phone gets the Gregorian answers",
            )
        }
    }

    /**
     * The K review's N6, recorded and not asserted (report section 3): Android's `backByAtFor`, run on the JVM, gives 9
     * March 3:30 PDT for a picked 2:30 at 10:00 PDT on the spring-forward day, 8 March 3:30 for 3:15 PDT, and 8 March
     * 3:30 for 8:00 PM PST the evening before. What the iPhone rule gives is printed here, for the planner; nothing is
     * chosen.
     */
    @Test
    fun n6TheSpringForwardDayAfterTheGapIsRecordedNotChosen() {
        val inputs = listOf(utc(2026, 3, 8, 17, 0), utc(2026, 3, 8, 10, 15), utc(2026, 3, 8, 4, 0))
        val java = listOf(1_773_052_200_000L, 1_772_965_800_000L, 1_772_965_800_000L)
        for ((i, input) in inputs.withIndex()) {
            val iphone = iosBackByAtFor(BackByChoice.AtTime(2, 30), input, calendar)
            println("STEP2 N6: now=$input pick 2:30: iPhone=$iphone Java=${java[i]} ${if (iphone == java[i]) "same" else "differ by ${(java[i] - iphone) / 60_000L} min"}")
        }
    }

    private companion object {
        const val HOUR = 60L * 60L * 1_000L

        /** Epoch milliseconds of a UTC date and time (days from the civil date, proleptic Gregorian). */
        fun utc(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long {
            val y = if (month <= 2) year - 1 else year
            val era = (if (y >= 0) y else y - 399) / 400
            val yoe = y - era * 400
            val doy = (153 * (month + (if (month > 2) -3 else 9)) + 2) / 5 + day - 1
            val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
            val days = era * 146_097L + doe - 719_468L
            return ((days * 24 + hour) * 60 + minute) * 60_000L
        }
    }
}
