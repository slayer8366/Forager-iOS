package com.zynergylabs.forager.app.domain

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A throwaway probe (dispatch 2026-12-02-shared-third-piece-ios, Part B; branch app-shared-3-probe, never merged).
 * It prints [CivilTwilight.sunAltitudeDegrees] for a fixed set of instants and places, on whichever target runs it, so
 * the JVM's and the iOS simulator's figures can be compared bit for bit. It asserts nothing about the values.
 *
 * CivilTwilight.kt beside this file is Forager's file at d4475197b, byte for byte (git blob 0f48838), copied here
 * because no Forager pin yet holds it in shared/.
 *
 * Places are given in words and built from a right angle, never as a coordinate. Instants are built by plain epoch
 * arithmetic (days from the civil date), with no java.time, so the same code runs on both targets.
 */
class CivilTwilightProbeTest {

    private val rightAngle = 90.0

    private val places = listOf(
        "the equator on the prime meridian" to (0.0 to 0.0),
        "the equator a quarter turn east" to (0.0 to rightAngle),
        "a third of the way to the north pole, on the prime meridian" to (rightAngle / 3 to 0.0),
        "halfway to the north pole, a quarter turn west" to (rightAngle / 2 to -rightAngle),
        "two thirds of the way to the north pole, a third of a quarter turn east" to (rightAngle * 2 / 3 to rightAngle / 3),
        "halfway to the south pole, a half turn west" to (-rightAngle / 2 to -2 * rightAngle),
        "the north pole" to (rightAngle to 0.0),
        "the south pole" to (-rightAngle to 0.0),
    )

    private val dates = listOf(
        Triple(2026, 3, 20), Triple(2026, 6, 21), Triple(2026, 9, 22), Triple(2026, 12, 21),
        Triple(1969, 6, 21), Triple(2000, 1, 1),
    )

    /** Days from 1970-01-01 to a proleptic Gregorian date (H. Hinnant's days_from_civil). */
    private fun daysFromCivil(year: Int, month: Int, day: Int): Long {
        val y = (if (month <= 2) year - 1 else year).toLong()
        val era = (if (y >= 0) y else y - 399) / 400
        val yoe = y - era * 400
        val mp = (month + 9) % 12
        val doy = (153 * mp + 2) / 5 + day - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era * 146097 + doe - 719468
    }

    @Test
    fun printsTheAltitudeForEachInstantAndPlace() {
        // The arithmetic's own check, the same on both targets: 2000-01-01 is day 10957, 1969-12-31 is day -1.
        assertEquals(10957L, daysFromCivil(2000, 1, 1))
        assertEquals(-1L, daysFromCivil(1969, 12, 31))
        var lines = 0
        for ((year, month, day) in dates) {
            val midnight = daysFromCivil(year, month, day) * 86_400_000L
            for (step in 0 until 16) {
                val minute = step * 90
                val at = midnight + minute * 60_000L
                for ((name, place) in places) {
                    val altitude = CivilTwilight.sunAltitudeDegrees(at, place.first, place.second)
                    val night = CivilTwilight.isNight(at, place.first, place.second)
                    println("PROBE|$year-$month-$day|minute $minute|$name|${altitude.toRawBits().toULong().toString(16)}|$altitude|night=$night")
                    lines++
                }
            }
        }
        println("PROBE-COUNT|$lines")
        assertEquals(dates.size * 16 * places.size, lines)
    }
}
