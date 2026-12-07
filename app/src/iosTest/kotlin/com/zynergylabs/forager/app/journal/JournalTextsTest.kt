package com.zynergylabs.forager.app.journal

import com.zynergylabs.forager.app.domain.ComputeTrackStatisticsUseCase
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackPoint
import platform.Foundation.NSLocale
import platform.Foundation.NSTimeZone
import platform.Foundation.timeZoneWithName
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * The Journal's words and figures, against Android's own expected strings (`TrackExportSubtitleTest` on Forager
 * `records-track-rows-rename` 0d9eeff5f, every case kept), with the iPhone's note words (RECORD -348). Synthetic
 * coordinates on the equator: 0.009 degrees of latitude is about 1 000 m. On the simulator.
 */
class JournalTextsTest {
    private fun point(lat: Double, minute: Long) =
        TrackPoint(lat = lat, lng = 0.0, altitude = null, accuracyMeters = null, timestampEpochMillis = minute * 60_000L)

    private val walk = listOf(point(0.0, 0L), point(0.009, 130L))

    private fun track(points: List<TrackPoint> = walk, excluded: Int = 0, ended: Boolean = true) = Track(
        id = "t",
        name = null,
        startedAtEpochMillis = 0L,
        endedAtEpochMillis = if (ended) 130L * 60_000L else null,
        points = points,
        excludedPointCount = excluded,
    )

    private class Fixed(override val unit: DistanceUnit, override val decimalSeparator: Char = '.') : JournalTexts {
        override fun dateTime(epochMillis: Long) = "DATE($epochMillis)"
    }

    private fun line(track: Track, unit: DistanceUnit = DistanceUnit.KILOMETERS) = trackSubtitle(track, Fixed(unit))

    @Test
    fun aFinishedTrackReadsItsDistanceAndTimeInTheUnitsSet() {
        assertEquals("1.0 km · 2 h 10 min", line(track()))
        assertEquals("0.6 mi · 2 h 10 min", line(track(), DistanceUnit.MILES))
    }

    @Test
    fun aShortWalkReadsTheTilesOwnSmallFigures() {
        assertEquals("100 m · Under 1 min", line(track(points = listOf(point(0.0, 0L), point(0.0009, 0L)))))
        assertEquals("0 m · Under 1 min", line(track(points = listOf(point(0.0, 0L)))))
    }

    @Test
    fun anOrdinaryTrackTheRuleQuietlyCleanedReadsNoNote() {
        assertEquals("1.0 km · 2 h 10 min", line(track(excluded = 1)))
    }

    @Test
    fun aLargeExclusionAppendsTheIphoneNoteAfterTheFigures() {
        assertEquals("1.0 km · 2 h 10 min · 19 more not shown (coarse fixes)", line(track(excluded = 19)))
    }

    @Test
    fun anEmptiedTrackSaysSoInTheIphoneWords() {
        assertEquals("No usable points — all 12 fixes were too coarse to keep.", line(track(points = emptyList(), excluded = 12)))
    }

    @Test
    fun aTrackStillRecordingReadsRecordingAlone() {
        assertEquals("recording", line(track(ended = false)))
        assertEquals("recording", line(track(points = emptyList(), ended = false)))
        assertEquals("recording", line(track(excluded = 19, ended = false)))
    }

    @Test
    fun anImportedTrackSaysSoAndItsDateBeforeTheFigures() {
        assertEquals("Imported · DATE(0) · 1.0 km · 2 h 10 min", line(track().copy(importedAtEpochMillis = 5_000L)))
        assertEquals(
            "Imported · DATE(0) · 1.0 km · No times in file",
            line(track().copy(importedAtEpochMillis = 5_000L, importedWithoutTimes = true)),
        )
    }

    @Test
    fun theRowsFiguresAreTheTilesOwn() {
        val t = track()
        val tiles = trackSheetTiles(t, ComputeTrackStatisticsUseCase()(t.points), Fixed(DistanceUnit.MILES)).toMap()
        assertEquals("${tiles.getValue("Distance")} · ${tiles.getValue("Time")}", line(t, DistanceUnit.MILES))
        assertEquals(listOf("Distance", "Time", "Climb", "Descent", "Moving speed"), trackSheetTiles(t, ComputeTrackStatisticsUseCase()(t.points), Fixed(DistanceUnit.KILOMETERS)).map { it.first })
    }

    @Test
    fun aTrackWithNoHeightsSaysNotRecordedForClimbAndDescent() {
        val tiles = trackSheetTiles(track(), ComputeTrackStatisticsUseCase()(walk), Fixed(DistanceUnit.KILOMETERS)).toMap()
        assertEquals("Not recorded", tiles["Climb"])
        assertEquals("Not recorded", tiles["Descent"])
    }

    @Test
    fun theTitleIsTheNameOrTheStartTime() {
        assertEquals("DATE(0)", trackTitle(track(), Fixed(DistanceUnit.KILOMETERS)))
        assertEquals("Ridge loop", trackTitle(track().copy(name = "Ridge loop"), Fixed(DistanceUnit.KILOMETERS)))
        assertNull(setAsideNote(track()))
    }

    @Test
    fun formatsMatchAndroidsIncludingJavasHalfUpOnShortestDigits() {
        // Java's String.format(Locale.US, "%.1f", x), checked against the JDK for 400,015 values (pre-build's method).
        assertEquals("0.2", oneDecimal(0.15))
        assertEquals("0.1", oneDecimal(0.05))
        assertEquals("1.5", oneDecimal(1.45))
        assertEquals("10.0", oneDecimal(9.96))
        assertEquals("-0.0", oneDecimal(-0.04))
        assertEquals("10000000.0", oneDecimal(1e7))
        assertEquals("6,2 km", formatDistanceMeters(6_200.0, DistanceUnit.KILOMETERS, ','))
        assertEquals("850 m", formatDistanceMeters(850.0, DistanceUnit.KILOMETERS))
        assertEquals("1312 ft", formatDistanceMeters(400.0, DistanceUnit.MILES))
        assertEquals("3.9 mi", formatDistanceMeters(6_276.0, DistanceUnit.MILES))
        assertEquals("Under 1 min", formatTimeSpan(59_999L))
        assertEquals("48 min", formatTimeSpan(48 * 60_000L))
        assertEquals("2 h", formatTimeSpan(120 * 60_000L))
        assertEquals("2 h 10 min", formatTimeSpan(130 * 60_000L))
        assertEquals("4.3 km/h", formatSpeed(1.2, DistanceUnit.KILOMETERS))
        assertEquals("2.7 mph", formatSpeed(1.2, DistanceUnit.MILES))
        assertEquals("312 m", formatWholeLength(312.4, DistanceUnit.KILOMETERS))
        assertEquals("1025 ft", formatWholeLength(312.4, DistanceUnit.MILES))
    }

    @Test
    fun thePhonesDateIsAndroidsPatternIn12And24HourForms() {
        val utc = checkNotNull(NSTimeZone.timeZoneWithName("UTC"))
        // 2026-10-07T14:14:00Z, a synthetic moment.
        val millis = 1_791_382_440_000L
        val twelve = IosJournalTexts(locale = { NSLocale(localeIdentifier = "en_US") }, zone = { utc })
        val twentyFour = IosJournalTexts(locale = { NSLocale(localeIdentifier = "en_GB") }, zone = { utc })
        assertEquals("Oct 7, 2026, 2:14 PM", twelve.dateTime(millis))
        assertEquals("Oct 7, 2026, 14:14", twentyFour.dateTime(millis))
        assertEquals(DistanceUnit.MILES, twelve.unit)
        assertEquals(DistanceUnit.KILOMETERS, IosJournalTexts(locale = { NSLocale(localeIdentifier = "fr_FR") }).unit)
        assertEquals(',', IosJournalTexts(locale = { NSLocale(localeIdentifier = "fr_FR") }).decimalSeparator)
    }

    @Test
    fun aRenamedNameIsTrimmedAndABlankOneIsNoName() {
        assertEquals("Ridge loop", renamedTo("  Ridge loop "))
        assertNull(renamedTo("   "))
        assertNull(renamedTo(""))
        assertNull(renamedTo(null))
    }
}
