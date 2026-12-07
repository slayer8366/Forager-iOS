package com.zynergylabs.forager.app.step2

import com.zynergylabs.forager.app.domain.BackByShown
import com.zynergylabs.forager.app.domain.SundownLine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSLocale
import platform.Foundation.NSTimeZone
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.localeWithLocaleIdentifier
import platform.Foundation.timeZoneWithName

/**
 * The evening lines' words (report `docs/audits/2026-12-07-step2-screen-ios.md`, 1.2, 1.5): Android's `SundownLineTextTest`
 * cases and literals (Forager pre-main 959cb67b3), on the same fixed 12-hour UTC clock, and Back by's line. Polar night is
 * the one difference, held until ruled (1.6, A). On the simulator.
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

    /** Android words it "Sun stays down today"; -323 lists the polar-night line as open, so the iPhone shows nothing yet. */
    @Test
    fun polarNightShowsNothingUntilItsWordsAreRuled() {
        assertNull(text(SundownLine.SunStaysDown))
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
}
