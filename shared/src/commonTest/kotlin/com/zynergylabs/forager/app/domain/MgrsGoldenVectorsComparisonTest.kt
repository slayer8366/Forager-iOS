package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.data.local.FORAGER_MGRS_GOLDEN_PATH
import com.zynergylabs.forager.app.data.local.platformName
import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.domain.model.MgrsCoordinate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.fail

/**
 * MGRS on iOS (dispatch 2026-12-07-mgrs-ios; RECORD -342): the port of NGA's conversion in Forager's shared/, run here on the
 * JVM and on the iOS simulator, against Android's strings for 5,737 synthetic points, byte for byte (Forager RECORD -2311, the
 * owner: "Keep NGA's code, test on iPhone (Recommended)"). Android's file is Forager's
 * app/src/test/resources/fixtures/mgrs-golden/mgrs-golden-vectors.tsv at the pin, fetched by :shared:fetchForagerMgrs with its
 * tree and SHA-256 checked (forager-mgrs.pin); Forager's MgrsGoldenVectorsTest writes it from Android's code and checks every
 * row against NGA's own library.
 *
 * Each point is read from its IEEE-754 bits, never from the decimal text, so the inputs are Android's exactly. Per row, four
 * strings must equal Android's: [MgrsConverter.convert] (UNSUPPORTED for [MgrsCoordinate.Unsupported]) and
 * [MgrsReference.coordinate] at 5, 4 and 3 digits. The row count and each family's count must be Android's, so a short read
 * cannot pass.
 *
 * Prints MGRS lines (read from the JUnit XML by shared.yml, recorded; this test gates): the counts, and every mismatching row
 * with Android's strings and the ones computed here.
 */
class MgrsGoldenVectorsComparisonTest {

    @Test
    fun everyGoldenRowIsAndroidsStringByteForByte() {
        val platform = platformName()
        val lines = readTextFile(FORAGER_MGRS_GOLDEN_PATH).lines().filter { it.isNotEmpty() && !it.startsWith("#") }
        assertEquals("family\tlat_bits\tlng_bits\tlat\tlng\tconverter\tm1\tm10\tm100", lines.first(), "the column line")
        // PLANTED CONTROL (app-mgrs-plant, never merged): Android's first norway-edge row with the last digit of its m1 changed.
        val read = lines.drop(1).map { it.split('\t') }
        val planted = read.indexOfFirst { it[0] == "norway-edge" }
        check(read[planted][6] == "31VEC0000006079") { "the plant's row is not the expected one: ${read[planted]}" }
        val rows = read.mapIndexed { i, r -> if (i == planted) r.toMutableList().also { it[6] = "31VEC0000006078" } else r }

        val counts = rows.groupingBy { it[0] }.eachCount()
        assertEquals(EXPECTED_FAMILIES, counts, "rows per family, as Forager's MgrsGoldenVectorsTest requires")
        assertEquals(EXPECTED_ROWS, rows.size, "rows read")

        var identical = 0
        var decimalsAsBits = 0
        val mismatches = mutableListOf<String>()
        for ((i, row) in rows.withIndex()) {
            assertEquals(9, row.size, "columns in row ${i + 1}")
            val lat = Double.fromBits(row[1].toULong(16).toLong())
            val lng = Double.fromBits(row[2].toULong(16).toLong())
            if (row[3].toDouble().toRawBits() == lat.toRawBits() && row[4].toDouble().toRawBits() == lng.toRawBits()) decimalsAsBits++
            val converter = when (val c = MgrsConverter.convert(LatLng(lat, lng))) {
                is MgrsCoordinate.Grid -> c.value
                is MgrsCoordinate.Unsupported -> "UNSUPPORTED"
            }
            val ref = MgrsGrid.from(lng, lat)
            val here = listOf(converter, ref.coordinate(5), ref.coordinate(4), ref.coordinate(3))
            val android = row.subList(5, 9)
            if (here == android) {
                identical++
            } else {
                mismatches += "row ${i + 1}: ${row.subList(0, 5).joinToString("\t")}: android=${android.joinToString("|")} here=${here.joinToString("|")}"
            }
        }

        println("MGRS $platform rows=${rows.size} identical=$identical mismatches=${mismatches.size} decimals-parse-to-the-bits=$decimalsAsBits")
        mismatches.forEach { println("MGRS $platform mismatch $it") }
        if (mismatches.isNotEmpty()) {
            fail("${mismatches.size} of ${rows.size} rows differ from Android's strings on $platform: ${mismatches.take(50)}")
        }
    }

    private companion object {
        const val EXPECTED_ROWS = 5737
        val EXPECTED_FAMILIES = mapOf(
            "lattice" to 1050, "offset" to 600, "zone-edge" to 1220, "band-edge" to 880, "norway" to 713, "norway-edge" to 54,
            "svalbard" to 434, "svalbard-edge" to 117, "limit" to 78, "past-limit" to 91, "random" to 500,
        )
    }
}
