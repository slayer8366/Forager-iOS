package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.data.local.FORAGER_REPLAY_PATH
import com.zynergylabs.forager.app.data.local.platformName
import com.zynergylabs.forager.app.domain.model.LatLng
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Step 1's F on iOS (dispatch 2026-12-04-way-back-ios; RECORD -302, -303): the replayed walk computed here, on the JVM and on
 * the iOS simulator, compared with Android's rows. [WayBackReplayWalk] is Forager's generator, copied byte for byte at the
 * pin (shared.yml holds it equal to Forager's); Android's rows are Forager's fixture at the same pin, fetched by
 * :shared:fetchForagerReplay with its tree and SHA-256 checked (forager-replay.pin). Every row is compared by the
 * generator's own [WayBackReplayWalk.sameWithin], so both sides use one rule: metres within 1 mm, the speed within one part
 * in a million, the two times within their bounds, every index, count, band, kind, boolean and reason exactly.
 *
 * Prints REPLAY lines (read from the JUnit XML by shared.yml, recorded, not gating): per column, the largest difference from
 * Android's (numbers) or how many rows differ (the exact columns); and the near-tie's rows, route and margin as computed here.
 */
class WayBackReplayComparisonTest {

    @Test
    fun theReplayedWalksRowsAreAndroidsWithinSameWithin() {
        val platform = platformName()
        val android = readTextFile(FORAGER_REPLAY_PATH).lines()
        val androidHeader = android.filter { it.startsWith("#") }
        val androidRows = android.filter { it.isNotEmpty() && !it.startsWith("#") }

        // The same walks first: the header holds the seed, the point count, both walks' digests and the columns.
        val header = WayBackReplayWalk.fileText().lines().filter { it.startsWith("#") }
        assertEquals(androidHeader, header, "the header as Android's (seed, points, walkDigest, nearTieDigest, columns)")

        val rows = WayBackReplayWalk.rows()
        assertEquals(androidRows.size, rows.size, "the number of rows")

        val columns = WayBackReplayWalk.COLUMNS
        val numeric = WayBackReplayWalk.METERS_COLUMNS + setOf("speedMetersPerSecond", "walkingMillis", "climbAllowanceMillis")
        val largest = columns.filter { it in numeric }.associateWith { 0.0 }.toMutableMap()
        val differing = columns.filter { it !in numeric }.associateWith { 0 }.toMutableMap()
        val refused = mutableListOf<String>()
        var identical = 0
        for (i in rows.indices) {
            val expected = androidRows[i]
            val actual = rows[i]
            if (expected == actual) identical++
            WayBackReplayWalk.sameWithin(expected, actual)?.let { refused += "row ${i + 1} (${expected.substringBefore('\t')}): $it" }
            val e = expected.split("\t")
            val a = actual.split("\t")
            if (e.size != columns.size || a.size != columns.size) continue
            for ((c, name) in columns.withIndex()) {
                if (name in numeric) {
                    val d = abs(e[c].toDouble() - a[c].toDouble())
                    if (d > largest.getValue(name)) largest[name] = d
                } else if (e[c] != a[c]) {
                    differing[name] = differing.getValue(name) + 1
                }
            }
        }

        println("REPLAY $platform rows=${rows.size} identical-to-Android=$identical refused-by-sameWithin=${refused.size}")
        for (name in columns) {
            if (name in numeric) println("REPLAY $platform largest-difference $name=${largest.getValue(name)}")
            else println("REPLAY $platform rows-differing $name=${differing.getValue(name)}")
        }

        // The near-tie: which way home this platform took, against Android's, and the two sides' margin as computed here.
        val route = columns.indexOf("route")
        val routeMeters = columns.indexOf("routeMeters")
        for (i in rows.indices) {
            val a = rows[i].split("\t")
            if (a[0] != "near-tie") continue
            val e = androidRows[i].split("\t")
            println(
                "REPLAY $platform near-tie row ${i + 1}: route=${a[route]} android=${e[route]} same-route=${a[route] == e[route]} " +
                    "routeMeters=${a[routeMeters]} android=${e[routeMeters]}",
            )
        }
        val t = WayBackReplayWalk.nearTieWalk()
        fun along(indices: IntProgression) = indices.zipWithNext { p, q -> GeoDistance.metersBetween(LatLng(t[p].lat, t[p].lng), LatLng(t[q].lat, t[q].lng)) }.sum()
        println("REPLAY $platform near-tie margin (lower way minus upper way, metres)=${along(20 downTo 0) - along(60 downTo 40)}")

        assertTrue(refused.isEmpty(), "rows sameWithin refuses (${refused.size}): ${refused.take(5)}")
    }

    /**
     * The review's N1 (RECORD -308): the comparison's tolerance edge on a numeric column, in memory as the near-tie plant was.
     * Android's first row whose seven metres cells all hold a measurement: each metres cell alone moved by +2 mm must be
     * refused against the row computed here, naming that column; moved by +0.5 mm, accepted.
     */
    @Test
    fun aMetresCellMovedBy2MmIsRefusedAndBy05MmIsAccepted() {
        val platform = platformName()
        val androidRows = readTextFile(FORAGER_REPLAY_PATH).lines().filter { it.isNotEmpty() && !it.startsWith("#") }
        val rows = WayBackReplayWalk.rows()
        val columns = WayBackReplayWalk.COLUMNS
        val metres = columns.filter { it in WayBackReplayWalk.METERS_COLUMNS }
        val at = androidRows.indexOfFirst { row -> row.split("\t").let { cells -> metres.all { cells[columns.indexOf(it)] != "-1.0" } } }
        assertTrue(at >= 0, "a row with every metres cell measured")
        assertEquals(null, WayBackReplayWalk.sameWithin(androidRows[at], rows[at]), "the unplanted row is accepted")
        fun moved(name: String, by: Double): String {
            val cells = androidRows[at].split("\t").toMutableList()
            val c = columns.indexOf(name)
            cells[c] = (cells[c].toDouble() + by).toString()
            return cells.joinToString("\t")
        }
        val refused = mutableListOf<String>()
        val accepted = mutableListOf<String>()
        for (name in metres) {
            val far = WayBackReplayWalk.sameWithin(moved(name, 0.002), rows[at])
            assertTrue(far != null && far.startsWith("$name:"), "$name moved by 2 mm must be refused naming it: $far")
            refused += name
            val near = WayBackReplayWalk.sameWithin(moved(name, 0.0005), rows[at])
            assertEquals(null, near, "$name moved by 0.5 mm must be accepted")
            accepted += name
        }
        println("REPLAY $platform control row ${at + 1}: refused at 2 mm ${refused.joinToString(",")}; accepted at 0.5 mm ${accepted.joinToString(",")}")
    }
}
