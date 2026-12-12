package com.zynergylabs.forager.app.step2

import com.zynergylabs.forager.app.domain.SundownLine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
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
 * The navigation card's evening lines (RECORD -346, B): Android's `NavigationCardEveningTextTest` cases and literals (Forager
 * pre-main 959cb67b3) on the iPhone's copies, the same UTC clocks and round widths. On the simulator.
 */
class NavigationCardEveningTest {

    private fun clockOf(full: String, short: String) = object : EveningClock {
        private fun f(p: String) = NSDateFormatter().apply {
            dateFormat = p
            locale = NSLocale.localeWithLocaleIdentifier("en_US_POSIX")
            timeZone = checkNotNull(NSTimeZone.timeZoneWithName("UTC"))
        }
        private val fullF = f(full)
        private val shortF = f(short)
        override fun full(epochMillis: Long) = fullF.stringFromDate(NSDate.dateWithTimeIntervalSince1970(epochMillis / 1_000.0))
        override fun short(epochMillis: Long) = shortF.stringFromDate(NSDate.dateWithTimeIntervalSince1970(epochMillis / 1_000.0))
    }
    private val twelve = clockOf("h:mm a", "h:mm")
    private val twentyFour = clockOf("H:mm", "H:mm")

    /** 2026-10-03T16:52:00Z: the owner's "4:52 PM" on the UTC clock. */
    private val sunset = 1_791_046_320_000L
    private val dusk = sunset + 31 * 60_000L
    private val now = sunset - 148 * 60_000L

    @Test
    fun beforeSunsetTheCardsLineIsTheOwnersWithNoCountdown() {
        assertEquals("Sunset: 4:52 PM ▪︎ Dark: 5:23 PM", cardSundownLineText(SundownLine.BeforeSunset(now, sunset, dusk, null), twelve))
        assertEquals("Sunset 4:52 PM · in 2 h 28 min · dark 5:23", sundownLineText(SundownLine.BeforeSunset(now, sunset, dusk, null), twelve))
    }

    @Test
    fun noDuskA24HourClockAndTheOtherFormsUnchanged() {
        assertEquals("Sunset: 4:52 PM", cardSundownLineText(SundownLine.BeforeSunset(now, sunset, null, null), twelve), "no dusk: sunset alone")
        assertEquals("Sunset: 16:52 ▪︎ Dark: 17:23", cardSundownLineText(SundownLine.BeforeSunset(now, sunset, dusk, null), twentyFour))
        val startBack = SundownLine.BeforeSunset(now, sunset, dusk, now + 60 * 60_000L)
        assertEquals(sundownLineText(startBack, twelve), cardSundownLineText(startBack, twelve), "the start-back time keeps its words")
        val after = SundownLine.AfterSunset(sunset + 600_000L, sunset, dusk)
        assertEquals(sundownLineText(after, twelve), cardSundownLineText(after, twelve), "after sunset keeps its words")
        assertEquals("Dark since 5:23 PM", cardSundownLineText(SundownLine.DarkSince(dusk), twelve))
        assertNull(cardSundownLineText(SundownLine.FindingPosition, twelve), "hidden before its window opens, as the strip's")
    }

    @Test
    fun thePiecesBreakAtTheSquareOnlyWhereAskedAndAtTheJoinsAsBefore() {
        val line = "Sunset: 4:52 PM ▪︎ Dark: 5:23 PM"
        assertEquals(listOf("Sunset: 4:52 PM", "Dark: 5:23 PM"), eveningPieces(line, null, breakAtSquare = true))
        assertEquals(listOf(line), eveningPieces(line, null, breakAtSquare = false))
        assertEquals(listOf("Sunset: 4:52 PM", "Dark: 5:23 PM", "Back by 6:00 PM"), eveningPieces(line, "Back by 6:00 PM"))
        assertEquals(listOf("Sun set 4:52 PM", "dark in 21 min"), eveningPieces("Sun set 4:52 PM · dark in 21 min", null, breakAtSquare = false))
    }

    @Test
    fun theWidestTimeOnTheClockDecidesTheWidths() {
        val widthOf = { s: String -> s.sumOf { if (it.isDigit()) 10 else 5 } }
        assertEquals(widthOf("10:58 PM"), widthOf(widestClockTime(twelve, widthOf)))
        assertEquals(widthOf("10:58"), widthOf(widestClockTime(twentyFour, widthOf)))
        val w = cardEveningWidths(twelve, widthOf)
        assertEquals(widthOf("Sunset: 10:58 PM ▪︎ Dark: 10:58 PM"), w.oneLinePx)
        assertEquals(widthOf("Sunset: 10:58 PM"), w.brokenPx, "the broken form's wider line")
    }

    @Test
    fun theLineBreaksUnlessItFitsWholeBesideTheLeftPart() {
        val w = CardEveningWidths(oneLinePx = 200, brokenPx = 100)
        assertFalse(eveningBreaks(partsPx = 342, dividerPx = 13, leftNeedPx = 129, evening = w), "fits: 129 + 13 + 200 = 342")
        assertTrue(eveningBreaks(partsPx = 341, dividerPx = 13, leftNeedPx = 129, evening = w), "one short")
        assertEquals(4 + 22 + 4 + 45, nextTurnReservePx(gapPx = 4, arrowPx = 22, turnDistancePx = 45))
    }
}
