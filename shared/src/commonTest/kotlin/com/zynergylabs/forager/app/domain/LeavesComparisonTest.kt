package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.domain.model.TrackPoint
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The cross-platform comparison of step 1's leaves (dispatch 2026-12-03-shared-leaves-ios; the owner's "Tolerance +
 * decisions", RECORD -246, as the planner carries it). Prints, on each target, one LEAVES line per case with every
 * double as its raw bits, and a LEAVES-COUNT line; tools/leaves-compare.py compares the JVM's lines with the simulator's:
 * metres within 1e-8 m (the owner, RECORD -278), degrees within 1e-9 degree (bearings on the circle), and every decision exactly (joins found,
 * joins on the route, the route's order). Tolerances: docs/audits/2026-12-03-shared-leaves-ios.md, section 3.
 *
 * The points are fractions of a right angle and of half a turn, as CrossPlatformComparisonTest's places are: no place of
 * anyone's. Distances stay under 1,000 km and no pair is near-antipodal, where asin's slope makes the last place of h worth
 * a tenth of a metre; bearings leave out coincident points. The walks are TrackSelfJoinTieOrderTest's: 3,000 lattice walks
 * from kotlin.random.Random(seed), the same sequence on every platform, so the simulator's routes are compared with the
 * JVM's, whose routes that test compares with java.util.PriorityQueue's.
 */
class LeavesComparisonTest {
    @Test
    fun leavesPrintTheirResultsForTheCrossPlatformComparison() {
        var lines = 0
        fun emit(kind: String, key: String, vararg fields: String) {
            println("LEAVES|$kind|$key|${fields.joinToString("|")}")
            lines++
        }
        fun bits(x: Double) = x.toRawBits().toULong().toString(16)

        for ((latName, lat) in LATS) for ((lngName, lng) in LNGS) {
            val a = LatLng(lat, lng)
            val place = "$latName, $lngName"
            for ((offsetName, offset) in OFFSETS) {
                val b = LatLng(lat + offset.first, lng + offset.second)
                emit(
                    "pair", "$place + $offsetName",
                    "m_meters=${bits(GeoDistance.metersBetween(a, b))}",
                    "b_bearing=${bits(GeoDistance.initialBearingDegrees(a, b))}",
                )
            }
            for (radiusKm in listOf(0, 1, 25, 500)) {
                val box = GeoDistance.boundingBox(a, radiusKm)
                emit(
                    "box", "$place r$radiusKm",
                    "d_north=${bits(box.north)}", "d_south=${bits(box.south)}", "d_east=${bits(box.east)}", "d_west=${bits(box.west)}",
                )
            }
            for (radiusKm in listOf(1, 50)) {
                val ring = GeoDistance.circlePolygonPoints(a, radiusKm)
                emit(
                    "ring", "$place r$radiusKm",
                    "i_size=${ring.size}",
                    "dl_lat=${ring.joinToString(",") { bits(it.lat) }}",
                    "dl_lng=${ring.joinToString(",") { bits(it.lng) }}",
                )
            }
        }
        for ((latName, lat) in LATS + EXTRA_LATS) {
            val m = GeoDistance.metersPerDegree(lat)
            emit("perdegree", latName, "m_lat=${bits(m.lat)}", "m_lng=${bits(m.lng)}")
        }
        repeat(WALKS) { seed ->
            val random = Random(seed)
            var x = 0
            var y = 0
            val points = (0 until random.nextInt(2, 120)).map { t ->
                when (random.nextInt(5)) {
                    0 -> x++
                    1 -> x--
                    2 -> y++
                    3 -> y--
                    else -> Unit
                }
                TrackPoint(lat = y * STEP_DEGREES, lng = x * STEP_DEGREES, altitude = null, accuracyMeters = null, timestampEpochMillis = t * 1_000L)
            }
            val r = joinedTrackRoute(points)
            emit(
                "walk", "seed $seed",
                "m_meters=${bits(r.meters)}", "i_joins=${r.joinEdgeCount}", "i_joinsOnRoute=${r.joinsOnRoute}",
                "r_route=${r.route.joinToString(",")}",
            )
        }
        println("LEAVES-COUNT|$lines")
        assertEquals(EXPECTED_LINES, lines, "the comparison's own count of its cases")
    }

    private companion object {
        /** Latitudes as fractions of a right angle (north positive). */
        val LATS = listOf(
            "two thirds south" to 90.0 * -2.0 / 3.0,
            "a seventh south" to 90.0 * -1.0 / 7.0,
            "the equator" to 0.0,
            "three eighths north" to 90.0 * 3.0 / 8.0,
            "two thirds north" to 90.0 * 2.0 / 3.0,
            "eight ninths north" to 90.0 * 8.0 / 9.0,
        )

        /** Longitudes as fractions of half a turn (east positive). */
        val LNGS = listOf(
            "just short of half a turn west" to 180.0 * -0.995,
            "a quarter west" to 180.0 * -0.25,
            "the prime meridian" to 0.0,
            "five ninths east" to 180.0 * 5.0 / 9.0,
            "just short of half a turn east" to 180.0 * 0.99,
        )

        /** Offsets in degrees (north, east), all well under 1,000 km. */
        val OFFSETS = listOf(
            "a ten-thousandth north" to (1e-4 to 0.0),
            "a ten-thousandth east" to (0.0 to 1e-4),
            "a hundredth north, a fiftieth east" to (0.01 to 0.02),
            "a half north, three tenths west" to (0.5 to -0.3),
            "one north, one east" to (1.0 to 1.0),
            "three south, two east" to (-3.0 to 2.0),
            "five north, five east" to (5.0 to 5.0),
        )

        val EXTRA_LATS = listOf(
            "a tenth of a degree short of the north pole" to 89.9,
            "the north pole" to 90.0,
            "the south pole" to -90.0,
            "a thousandth north" to 90.0 / 1000.0,
            "a third north" to 90.0 / 3.0,
            "a half south" to -45.0,
            "nine tenths north" to 81.0,
        )

        const val WALKS = 3_000

        /** About 5.6 m: TrackSelfJoinTieOrderTest's step, half ε, so steps join and equal legs tie. */
        const val STEP_DEGREES = 0.00005

        /** 6 x 5 places x (7 pairs + 4 boxes + 2 rings), 13 latitudes, 3,000 walks. Also pinned in tools/leaves-compare.py. */
        const val EXPECTED_LINES = 6 * 5 * (7 + 4 + 2) + 13 + WALKS
    }
}
