package com.zynergylabs.forager.app.domain

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The cross-platform comparison (dispatch 2026-12-02-shared-third-piece-build-ios; the owner's "Tolerance + decisions
 * (Recommended)", RECORD -246). It writes, for a fixed set of instants and places, the sun's altitude, [CivilTwilight.isNight]
 * and the next and previous descending crossings at [SunCrossing.SUNSET_ALTITUDE_DEGREES] and
 * [CivilTwilight.NIGHT_ALTITUDE_DEGREES] within a day, one line per instant and place, on whichever target runs it.
 * tools/shared-compare.py reads the lines from the JVM's and the iOS simulator's JUnit XML and compares them: altitudes
 * within 1e-6 degree, crossing instants within 1000 ms, every boolean and every null-or-not exactly. This test asserts
 * only that it wrote every line; the comparison is the script's.
 *
 * The altitude is written as its raw bits in hex, because Double.toString's text is not guaranteed to be the same on
 * Kotlin/JVM and Kotlin/Native. Places are the probe's (section 8 of docs/audits/2026-12-02-shared-third-piece-ios.md):
 * given in words and built from a right angle, never as a coordinate; the owner's exception for public places covers the
 * copied Android tests only. Instants come from utcEpochMillis (EpochMillis.kt).
 */
class CrossPlatformComparisonTest {

    private val rightAngle = 90.0

    private val places = listOf(
        "the equator on the prime meridian" to (0.0 to 0.0),
        "the equator a quarter turn east" to (0.0 to rightAngle),
        "a third of the way to the north pole on the prime meridian" to (rightAngle / 3 to 0.0),
        "halfway to the north pole a quarter turn west" to (rightAngle / 2 to -rightAngle),
        "two thirds of the way to the north pole a third of a quarter turn east" to (rightAngle * 2 / 3 to rightAngle / 3),
        "halfway to the south pole a half turn west" to (-rightAngle / 2 to -2 * rightAngle),
        "the north pole" to (rightAngle to 0.0),
        "the south pole" to (-rightAngle to 0.0),
    )

    private val dates = listOf(
        Triple(2026, 3, 20), Triple(2026, 6, 21), Triple(2026, 9, 22), Triple(2026, 12, 21),
        Triple(1969, 6, 21), Triple(2000, 1, 1),
    )

    private val thresholds = listOf(
        "sunset" to SunCrossing.SUNSET_ALTITUDE_DEGREES,
        "civil" to CivilTwilight.NIGHT_ALTITUDE_DEGREES,
    )

    @Test
    fun `writes the altitude the night decision and the crossings for each instant and place`() {
        var lines = 0
        for ((year, month, day) in dates) {
            for (step in 0 until 16) {
                val minute = step * 90
                val at = utcEpochMillis(year, month, day) + minute * 60_000L
                for ((name, place) in places) {
                    val (latitude, longitude) = place
                    val altitude = CivilTwilight.sunAltitudeDegrees(at, latitude, longitude)
                    val fields = mutableListOf(
                        "altitude=${altitude.toRawBits().toULong().toString(16)}",
                        "night=${CivilTwilight.isNight(at, latitude, longitude)}",
                    )
                    for ((label, threshold) in thresholds) {
                        val next = SunCrossing.nextDescendingCrossing(at, DAY_MILLIS, latitude, longitude, threshold)
                        val previous = SunCrossing.previousDescendingCrossing(at, DAY_MILLIS, latitude, longitude, threshold)
                        fields += "next_$label=${next ?: "null"}"
                        fields += "previous_$label=${previous ?: "null"}"
                    }
                    println("COMPARE|$year-$month-$day minute $minute|$name|${fields.joinToString("|")}")
                    lines++
                }
            }
        }
        println("COMPARE-COUNT|$lines")
        assertEquals(dates.size * 16 * places.size, lines)
    }

    private companion object {
        const val DAY_MILLIS = 24 * 60 * 60 * 1000L
    }
}
