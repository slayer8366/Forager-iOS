package com.zynergylabs.forager.app.step2

import com.zynergylabs.forager.app.domain.BackByShown
import com.zynergylabs.forager.app.domain.SundownLine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarIdentifierGregorian
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSLocale
import platform.Foundation.defaultTimeZone
import platform.Foundation.NSDateFormatterShortStyle
import platform.Foundation.NSTimeZone
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.localeWithLocaleIdentifier
import platform.Foundation.timeZoneWithName

/**
 * The evening lines' words (report `docs/audits/2026-12-07-step2-screen-ios.md`, 1.2, 1.5): Android's `SundownLineTextTest`
 * cases and literals (Forager pre-main 959cb67b3), on the same fixed 12-hour UTC clock, and Back by's line. On the simulator.
 */
class EveningLineTextTest {

    private val minute = 60_000L

    /** 2026-10-03 18:42 UTC, Android's own fixture. */
    private val sunset = 1_791_052_920_000L

    private fun formatter(pattern: String) = NSDateFormatter().apply {
        dateFormat = pattern
        locale = NSLocale.localeWithLocaleIdentifier("en_US_POSIX")
        timeZone = checkNotNull(NSTimeZone.timeZoneWithName("UTC"))
    }

    private val clock = object : EveningClock {
        private val full = formatter("h:mm a")
        private val short = formatter("h:mm")
        override fun full(epochMillis: Long) = full.stringFromDate(NSDate.dateWithTimeIntervalSince1970(epochMillis / 1_000.0))
        override fun short(epochMillis: Long) = short.stringFromDate(NSDate.dateWithTimeIntervalSince1970(epochMillis / 1_000.0))
    }

    private fun text(line: SundownLine) = sundownLineText(line, clock)

    @Test
    fun startBackByWhileTheStartBackTimeIsAhead() {
        val startBack = sunset - 70 * minute
        assertEquals("Sunset 6:42 PM · start back by 5:32", text(SundownLine.BeforeSunset(startBack - 20 * minute, sunset, sunset + 31 * minute, startBack)))
    }

    @Test
    fun startBackWasOnceItHasPassedAndAtTheMomentItself() {
        val startBack = sunset - 70 * minute
        assertEquals("Sunset 6:42 PM · start back was 5:32", text(SundownLine.BeforeSunset(startBack + 5 * minute, sunset, sunset + 31 * minute, startBack)))
        assertEquals("Sunset 6:42 PM · start back was 5:32", text(SundownLine.BeforeSunset(startBack, sunset, sunset + 31 * minute, startBack)))
    }

    @Test
    fun withNoWalkBackKnownTheCountdownAndDark() {
        assertEquals("Sunset 6:42 PM · in 1 h 12 min · dark 7:13", text(SundownLine.BeforeSunset(sunset - 72 * minute, sunset, sunset + 31 * minute, null)))
    }

    @Test
    fun afterSunsetDarkIn() {
        assertEquals("Sun set 6:42 PM · dark in 21 min", text(SundownLine.AfterSunset(sunset + 10 * minute, sunset, sunset + 31 * minute)))
    }

    @Test
    fun afterDarkDarkSince() {
        assertEquals("Dark since 7:13 PM", text(SundownLine.DarkSince(sunset + 31 * minute)))
    }

    @Test
    fun whereItDoesNotGetDarkTonightTheSunsetAlone() {
        assertEquals("Sun set 6:42 PM", text(SundownLine.AfterSunset(sunset + 10 * minute, sunset, null)))
        assertEquals("Sunset 6:42 PM · in 1 h", text(SundownLine.BeforeSunset(sunset - 60 * minute, sunset, null, null)))
    }

    /** The owner approved Android's words for polar night, both phones (RECORD -346, A). */
    @Test
    fun polarNightIsWorded() {
        assertEquals("Sun stays down today", text(SundownLine.SunStaysDown))
    }

    @Test
    fun noPositionHasNoLine() {
        assertNull(text(SundownLine.FindingPosition))
        assertNull(text(SundownLine.SunDoesNotSet))
    }

    @Test
    fun hiddenOutsideBothWindowsWrittenOnceEitherOpens() {
        assertNull(text(SundownLine.BeforeSunset(sunset - 151 * minute, sunset, null, null)))
        assertEquals("Sunset 6:42 PM · in 2 h 29 min", text(SundownLine.BeforeSunset(sunset - 149 * minute, sunset, null, null)))
        val startBack = sunset - 4 * 60 * minute
        assertNull(text(SundownLine.BeforeSunset(startBack - 61 * minute, sunset, null, startBack)))
        assertEquals("Sunset 6:42 PM · start back by 2:42", text(SundownLine.BeforeSunset(startBack - 59 * minute, sunset, null, startBack)))
    }

    @Test
    fun durationsRoundDownToTheMinute() {
        assertEquals("21 min", formatSundownDuration(21 * minute + 59_999L))
        assertEquals("1 h 12 min", formatSundownDuration(72 * minute))
        assertEquals("2 h", formatSundownDuration(120 * minute + 30_000L))
        assertEquals("less than 1 min", formatSundownDuration(59_000L))
        assertEquals("less than 1 min", formatSundownDuration(-5_000L))
    }

    @Test
    fun backBysLineShowsFromAnHourBeforeAndAfterWhileSet() {
        val at = sunset
        assertNull(backByLineText(BackByShown("t", at, at - 61 * minute), clock))
        assertEquals("Back by 6:42 PM", backByLineText(BackByShown("t", at, at - 60 * minute), clock))
        assertEquals("Back by 6:42 PM", backByLineText(BackByShown("t", at, at + 10 * minute), clock))
        assertNull(backByLineText(null, clock))
    }

    @Test
    fun theIphonesOwnClockGivesATimeAndAShortFormWithoutTheMarkerIn12Hour() {
        val full = SystemEveningClock.full(sunset)
        val short = SystemEveningClock.short(sunset)
        println("STEP2SCREEN the simulator's clock: full=$full short=$short")
        assertTrue(full.any { it.isDigit() } && short.any { it.isDigit() })
        assertTrue(!short.contains("AM") && !short.contains("PM"), "no AM/PM in the short form: $short")
    }

    /**
     * The review's S3: the clock writes on its calendar's time zone, read at each call, so a zone switched mid-run (as the
     * iPhone's autoupdating calendar does on a trip) moves the times at once, as Back by's rule (`iosBackByAtFor`) does.
     */
    @Test
    fun theClockFollowsAZoneSwitchedMidRun() {
        fun zone(name: String) = checkNotNull(NSTimeZone.timeZoneWithName(name))
        fun calendarIn(name: String) = checkNotNull(NSCalendar(calendarIdentifier = NSCalendarIdentifierGregorian)).apply { timeZone = zone(name) }
        fun spaced(s: String) = s.replace('\u202F', ' ')
        val enUS = NSLocale.localeWithLocaleIdentifier("en_US")

        // What the simulator does, printed before anything is asserted (run 48117992852's red): a calendar's zone changed
        // after it was made, and a formatter's zone set before and after its style.
        val mutated = calendarIn("UTC").also { it.timeZone = zone("America/Denver") }
        val before = NSDateFormatter().apply { locale = enUS; timeZone = zone("America/Denver"); timeStyle = NSDateFormatterShortStyle }
        val after = NSDateFormatter().apply { locale = enUS; timeStyle = NSDateFormatterShortStyle; timeZone = zone("America/Denver") }
        val at = NSDate.dateWithTimeIntervalSince1970(sunset / 1_000.0)
        println(
            "STEP2SCREEN zone check: default ${NSTimeZone.defaultTimeZone.name}; a calendar's zone set after making it reads " +
                "${mutated.timeZone.name}; Denver set before the style ${spaced(before.stringFromDate(at))}, after it " +
                spaced(after.stringFromDate(at)),
        )

        var zoneName = "UTC"
        val clock = CalendarEveningClock({ calendarIn(zoneName) }, { enUS })
        assertEquals("6:42 PM", spaced(clock.full(sunset)))
        assertEquals("6:42", clock.short(sunset))
        zoneName = "America/Denver"
        val denver = spaced(clock.full(sunset))
        println("STEP2SCREEN zone switch: UTC 6:42 PM, Denver $denver")
        assertEquals("12:42 PM", denver, "the zone switched mid-run was not followed")
        assertEquals("12:42", clock.short(sunset))
    }
}
