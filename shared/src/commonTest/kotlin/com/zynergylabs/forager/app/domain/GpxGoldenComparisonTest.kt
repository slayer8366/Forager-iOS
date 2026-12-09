package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.data.local.FORAGER_GPX_GOLDEN_DIR
import com.zynergylabs.forager.app.data.local.platformName
import com.zynergylabs.forager.app.domain.model.GpxDocument
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.domain.model.TrackPointRecord
import com.zynergylabs.forager.app.domain.model.Waypoint
import com.zynergylabs.forager.app.domain.model.WaypointDesignation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.fail

/**
 * The Journal's GPX file (RECORD -348, the owner: "Shared writer + own printer (Recommended)"; Forager RECORD -2315,
 * -2317): Forager's shared writer, run here on the JVM and on the iOS simulator, against the files Android's writer wrote
 * for the same synthetic inputs, byte for byte. Android's files are Forager's app/src/test/resources/fixtures/gpx-golden at
 * the pin, fetched by :shared:fetchForagerGpx with its tree and a SHA-256 checked (forager-gpx.pin); Forager's
 * GpxGoldenDocumentsTest and GpxGoldenVectorsTest write them from Android's code and check them against the JDK.
 *
 * - Every number vector: [JavaNumberText] for the double or float read from its IEEE-754 bits.
 * - Every time vector: [IsoInstantText.ofEpochMilli].
 * - Every file-name vector: [gpxExportFileName] with the row's UTC offset.
 * - Every whole document: [GpxEncoder.encode] of the input read back (the form of Forager's `GpxGoldenDocuments`), against
 *   documents/<name>.xml, byte for byte.
 * Each count must be Android's, so a short read cannot pass. Prints GPX lines (recorded by shared.yml; this test gates):
 * the counts and every differing row, with the first differing byte of a document.
 */
class GpxGoldenComparisonTest {
    private val platform = platformName()

    private fun rows(file: String, header: String): List<List<String>> {
        val lines = readTextFile("$FORAGER_GPX_GOLDEN_DIR/$file").split('\n').filter { it.isNotEmpty() && !it.startsWith("#") }
        assertEquals(header, lines.first(), "the column line of $file")
        return lines.drop(1).map { it.split('\t') }
    }

    private fun report(kind: String, total: Int, mismatches: List<String>) {
        println("GPX $platform $kind rows=$total identical=${total - mismatches.size} mismatches=${mismatches.size}")
        mismatches.take(200).forEach { println("GPX $platform $kind mismatch $it") }
        if (mismatches.isNotEmpty()) fail("${mismatches.size} of $total $kind rows differ from Android's on $platform: ${mismatches.take(30)}")
    }

    @Test
    fun everyNumberVectorPrintsAsAndroidPrintsIt() {
        val rows = rows("gpx-number-vectors.tsv", "kind\tfamily\tbits\ttext")
        assertEquals(NUMBER_FAMILIES, rows.groupingBy { "${it[0]}/${it[1]}" }.eachCount(), "rows per kind and family")
        val mismatches = rows.mapIndexedNotNull { i, r ->
            val here = when (r[0]) {
                "double" -> JavaNumberText.ofDouble(Double.fromBits(r[2].toULong(16).toLong()))
                "float" -> JavaNumberText.ofFloat(Float.fromBits(r[2].toUInt(16).toInt()))
                else -> "unknown kind ${r[0]}"
            }
            if (here == r[3]) null else "row ${i + 1}: ${r.joinToString("\t")} here=$here"
        }
        report("number", rows.size, mismatches)
    }

    @Test
    fun everyTimeVectorPrintsAsAndroidPrintsIt() {
        val rows = rows("gpx-time-vectors.tsv", "family\tepoch_millis\ttext")
        assertEquals(TIME_ROWS, rows.size, "time rows")
        val mismatches = rows.mapIndexedNotNull { i, r ->
            val here = IsoInstantText.ofEpochMilli(r[1].toLong())
            if (here == r[2]) null else "row ${i + 1}: ${r.joinToString("\t")} here=$here"
        }
        report("time", rows.size, mismatches)
    }

    @Test
    fun everyFileNameVectorIsAndroidsName() {
        val rows = rows("gpx-file-name-vectors.tsv", "started_epoch_millis\toffset_seconds\tname")
        assertEquals(FILE_NAME_ROWS, rows.size, "file-name rows")
        val mismatches = rows.mapIndexedNotNull { i, r ->
            val here = gpxExportFileName(r[0].toLong()) { r[1].toInt() }
            if (here == r[2]) null else "row ${i + 1}: ${r.joinToString("\t")} here=$here"
        }
        report("file-name", rows.size, mismatches)
    }

    @Test
    fun everyDocumentIsAndroidsFileByteForByte() {
        val documents = parseDocuments(readTextFile("$FORAGER_GPX_GOLDEN_DIR/gpx-golden-documents.tsv"))
        assertEquals(DOCUMENTS, documents.map { it.first }, "the documents, in order")
        val mismatches = documents.mapNotNull { (name, document) ->
            val android = readTextFile("$FORAGER_GPX_GOLDEN_DIR/documents/$name.xml").encodeToByteArray()
            val here = GpxEncoder.encode(document).encodeToByteArray()
            if (here.contentEquals(android)) {
                null
            } else {
                val at = (0 until minOf(here.size, android.size)).firstOrNull { here[it] != android[it] } ?: minOf(here.size, android.size)
                val line = android.copyOfRange(0, minOf(at, android.size)).count { it == '\n'.code.toByte() } + 1
                "$name: ${here.size} bytes here, ${android.size} Android's; first difference at byte $at, line $line: " +
                    "android=${android.decodeToString().split('\n').getOrNull(line - 1)} here=${here.decodeToString().split('\n').getOrNull(line - 1)}"
            }
        }
        report("document", documents.size, mismatches)
    }

    private companion object {
        val DOCUMENTS = listOf("recorded-walk", "waypoints-only", "empty", "imported-no-full-record", "extremes", "phone-floats", "provenance")
        const val TIME_ROWS = 1516
        const val FILE_NAME_ROWS = 1256
        val NUMBER_FAMILIES = mapOf(
            "double/height" to 1000, "double/latitude" to 2000, "double/longitude" to 2000, "double/older-android-large" to 2000,
            "double/power-of-ten" to 1896, "double/power-of-two" to 6294, "double/random-bits" to 3000,
            "double/rounded-coordinate" to 1000, "double/rounded-height" to 1000, "double/special" to 11,
            "float/kotlin-native-tie" to 5, "float/older-android-large" to 2000, "float/older-android-tiny" to 500,
            "float/phone-float" to 3000, "float/power-of-ten" to 252, "float/power-of-two" to 831, "float/random-bits" to 3000,
            "float/special" to 11,
        )

        const val NULL = "\\N"

        /** Forager's `GpxGoldenDocuments.parseInput`, the same form read the same way (its KDoc names the fields). */
        fun parseDocuments(input: String): List<Pair<String, GpxDocument>> {
            val out = mutableListOf<Pair<String, GpxDocument>>()
            var name = ""
            var rules = emptyList<String>()
            var trackName: String? = null
            var hasTrack = false
            val points = mutableListOf<TrackPoint>()
            val records = mutableListOf<TrackPointRecord>()
            val marks = mutableListOf<Waypoint>()
            for (raw in input.split('\n')) {
                if (raw.isEmpty() || raw.startsWith("#")) continue
                val f = raw.split('\t')
                when (f[0]) {
                    "doc" -> { name = untext(f[1]); rules = emptyList(); trackName = null; hasTrack = false; points.clear(); records.clear(); marks.clear() }
                    "rules" -> rules = f.drop(1).map(::untext)
                    "track" -> { hasTrack = true; trackName = f[1].nullable()?.let(::untext) }
                    "trkpt" -> points += TrackPoint(double(f[1]), double(f[2]), f[3].nullable()?.let(::double), null, f[4].toLong())
                    "record" -> records += TrackPointRecord(
                        TrackPoint(
                            double(f[1]), double(f[2]), f[4].nullable()?.let(::double), f[5].nullable()?.let(::float), f[3].toLong(),
                            f[6].nullable()?.let(::float), f[7].nullable()?.let(::float),
                        ),
                        kept = f[8].toBooleanStrict(),
                        excludedByRule = f[9].nullable()?.let(::untext),
                    )
                    "wpt" -> marks += Waypoint(
                        id = untext(f[7]), lat = double(f[1]), lng = double(f[2]), altitude = f[3].nullable()?.let(::double),
                        name = untext(f[5]), note = untext(f[6]), createdAtEpochMillis = f[4].toLong(),
                        trackId = f[8].nullable()?.let(::untext), designation = f[9].nullable()?.let { WaypointDesignation.valueOf(it) },
                    )
                    "end" -> out += name to GpxDocument(
                        track = if (hasTrack) Track("golden-track", trackName, 1_798_761_600_000L, 1_798_761_600_001L, points.toList()) else null,
                        waypoints = marks.toList(),
                        fullRecord = records.toList(),
                        exclusionRules = rules,
                    )
                    else -> throw IllegalArgumentException("unknown line: ${f[0]}")
                }
            }
            return out
        }

        fun double(hex: String) = Double.fromBits(hex.toULong(16).toLong())
        fun float(hex: String) = Float.fromBits(hex.toUInt(16).toInt())
        fun String.nullable() = takeUnless { it == NULL }

        fun untext(s: String): String = buildString {
            var i = 0
            while (i < s.length) {
                val c = s[i]
                if (c == '\\' && i + 1 < s.length) {
                    append(when (s[i + 1]) { 't' -> '\t'; 'n' -> '\n'; 'r' -> '\r'; else -> s[i + 1] }); i += 2
                } else {
                    append(c); i++
                }
            }
        }
    }
}
