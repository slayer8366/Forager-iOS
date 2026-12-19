package com.zynergylabs.forager.app.journal

import com.zynergylabs.forager.app.domain.ComputeTrackStatisticsUseCase
import com.zynergylabs.forager.app.domain.PaceSource
import com.zynergylabs.forager.app.domain.hasNoUsablePoints
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackStatistics
import com.zynergylabs.forager.app.domain.movingPace
import com.zynergylabs.forager.app.domain.networkFixExclusionIsLarge
import kotlin.math.roundToInt

/**
 * The Journal's words and figures, ported from Android's (Forager `records-track-rows-rename` 0d9eeff5f; pre-build
 * `docs/audits/2026-12-07-journal-ios.md`, section 1): the same strings, the same rounding. What the phone supplies (its
 * date format, its 12- or 24-hour setting, its region's units, its decimal separator) comes through [JournalTexts].
 */

/** Android's two unit systems (`DistanceUnit`, `UnitSystem`); on iPhone chosen by the region (RECORD -348, Q-J5). */
enum class DistanceUnit { KILOMETERS, MILES }

/** What the phone says about how to write a date and a number. */
interface JournalTexts {
    /** "Oct 7, 2026, 2:14 PM", or "Oct 7, 2026, 14:14" on a phone set to 24-hour time (Android's `displayDateTime`). */
    fun dateTime(epochMillis: Long): String

    val unit: DistanceUnit

    /** The region's decimal separator, which Android's `"%.1f".format(...)` takes from the default locale for distances. */
    val decimalSeparator: Char
}

const val EMPTY_TRACKS_LINE = "No recorded tracks yet. Tap the record button on the map to record one."
/** Android's empty list (`OfflineRegionsList.kt:135`; the owner, 2026-12-19: "Android's words (Recommended)"). */
const val EMPTY_OFFLINE_MAPS_LINE = "No offline maps yet. Download an area from the map to use it without signal."
const val RECORDING_ROW_LINE = "recording"
const val IMPORTED_LABEL = "Imported"
const val NO_TIMES_IN_FILE = "No times in file"
const val TRACK_DELETED = "Track deleted"
const val UNDO = "Undo"
const val DELETE_FAILED = "Couldn't delete track."
const val RENAME_FAILED = "Couldn't rename track."
const val PARTIAL_GPX_MESSAGE = "Couldn't add the full GPS record. This file has the track only. Share again to retry."
const val GPX_NOT_WRITTEN = "Couldn't create the GPX file to share. Check that your iPhone has free space, then try again."
const val SHARING_FAILED = "Couldn't open sharing. Try again."
const val SHARE_LABEL = "Share"
const val RENAME_LABEL = "Rename"
const val DELETE_LABEL = "Delete"
const val RENAME_TITLE = "Rename track"
const val CANCEL_LABEL = "Cancel"
const val SAVE_LABEL = "Save"
const val TRACKS_PART = "Tracks"
const val OFFLINE_MAPS_PART = "Offline maps"
const val CLIMB_NOT_RECORDED = "Not recorded"
const val MISSING_FIGURE = "—"
const val STILL_RECORDING = "Still recording"

/** A track's name, or its start time when it has none (Android's `trackTitle`). */
fun trackTitle(track: Track, texts: JournalTexts): String = track.name ?: texts.dateTime(track.startedAtEpochMillis)

/** Share's VoiceOver label (Android's, `TrackExportPanel.kt:208`). */
fun shareTrackLabel(track: Track, texts: JournalTexts): String = "Share track recorded ${texts.dateTime(track.startedAtEpochMillis)}"

/**
 * The set-aside note in the iPhone's words (RECORD -348, "Approved as written"): Android's rule (`networkFixExclusionNote`,
 * shared), with "coarse fixes" where Android names the network provider, since an iPhone's left-out points are Core
 * Location's coarse fixes (`CoreLocationFix.kt`). `null` in the ordinary case.
 */
fun setAsideNote(track: Track): String? = when {
    track.points.isEmpty() && track.hasNoUsablePoints() -> "No usable points — all ${track.excludedPointCount} fixes were too coarse to keep."
    track.networkFixExclusionIsLarge() -> "${track.excludedPointCount} more not shown (coarse fixes)"
    else -> null
}

/** Distance and Time as the row and the sheet's tiles print them (Android's `trackDistanceAndTime`). */
fun trackDistanceAndTime(track: Track, stats: TrackStatistics, texts: JournalTexts): Pair<String, String> =
    formatDistanceMeters(stats.distanceMeters, texts.unit, texts.decimalSeparator) to
        if (track.importedWithoutTimes) NO_TIMES_IN_FILE else formatTimeSpan(stats.durationMillis)

/**
 * The row's second line (Android's `trackSubtitle`; the owner: "Distance + time, both", "Just 'recording'"): a recording
 * track reads "recording" alone; a finished one its distance and time, the note after them, or the note alone when no
 * point is left; an imported one "Imported · <date> · " first.
 */
fun trackSubtitle(track: Track, texts: JournalTexts): String {
    val imported = track.importedAtEpochMillis != null
    if (!imported && track.endedAtEpochMillis == null) return RECORDING_ROW_LINE
    val note = setAsideNote(track)
    val body = if (note != null && track.points.isEmpty()) {
        note
    } else {
        val (distance, time) = trackDistanceAndTime(track, ComputeTrackStatisticsUseCase()(track.points), texts)
        listOfNotNull(distance, time, note).joinToString(" · ")
    }
    return if (imported) "$IMPORTED_LABEL · ${texts.dateTime(track.startedAtEpochMillis)} · $body" else body
}

/** The sheet's five tiles, label and value, in order (Android's `trackSheetTiles`). */
fun trackSheetTiles(track: Track, stats: TrackStatistics, texts: JournalTexts): List<Pair<String, String>> {
    val (distance, time) = trackDistanceAndTime(track, stats, texts)
    val speed = when {
        track.importedWithoutTimes -> NO_TIMES_IN_FILE
        else -> movingSpeedMetersPerSecond(track)?.let { formatSpeed(it, texts.unit) } ?: MISSING_FIGURE
    }
    return listOf(
        "Distance" to distance,
        "Time" to time,
        "Climb" to (stats.elevationGainMeters?.let { formatWholeLength(it, texts.unit) } ?: CLIMB_NOT_RECORDED),
        "Descent" to (stats.elevationLossMeters?.let { formatWholeLength(it, texts.unit) } ?: CLIMB_NOT_RECORDED),
        "Moving speed" to speed,
    )
}

/** Android's `trackMovingSpeedMetersPerSecond`: the moving pace, or none when too little moving time to measure. */
fun movingSpeedMetersPerSecond(track: Track): Double? {
    val pace = movingPace(track.points)
    return if (pace.source == PaceSource.DEFAULT) null else pace.speedMetersPerSecond
}

/** "45 of 120 points" (Android's `heightsRecordedLabel`). */
fun heightsRecordedLabel(pointsWithHeight: Int, totalPoints: Int): String = "$pointsWithHeight of $totalPoints points"

private const val METERS_PER_MILE = 1_609.344
private const val FEET_PER_METER = 3.28084
private const val METERS_PER_FOOT = 0.3048

/** Android's `formatDistanceMeters`: "850 m", "6.2 km"; "1200 ft", "3.9 mi". */
fun formatDistanceMeters(meters: Double, unit: DistanceUnit, separator: Char = '.'): String = when (unit) {
    DistanceUnit.KILOMETERS -> if (meters < 1_000.0) "${meters.roundToInt()} m" else "${oneDecimal(meters / 1_000.0, separator)} km"
    DistanceUnit.MILES -> {
        val miles = meters / METERS_PER_MILE
        if (miles < 0.25) "${(meters * FEET_PER_METER).roundToInt()} ft" else "${oneDecimal(miles, separator)} mi"
    }
}

/** Android's `formatTimeSpan`: "Under 1 min", "48 min", "2 h", "2 h 10 min". */
fun formatTimeSpan(millis: Long): String {
    val minutes = millis.coerceAtLeast(0L) / 60_000L
    val hours = minutes / 60
    val rest = minutes % 60
    return when {
        minutes == 0L -> "Under 1 min"
        hours == 0L -> "$minutes min"
        rest == 0L -> "$hours h"
        else -> "$hours h $rest min"
    }
}

/** Android's `formatSpeed`, `Locale.US`: "4.3 km/h", "2.7 mph". */
fun formatSpeed(metersPerSecond: Double, unit: DistanceUnit): String = when (unit) {
    DistanceUnit.KILOMETERS -> "${oneDecimal(metersPerSecond * 3_600.0 / 1_000.0, '.')} km/h"
    DistanceUnit.MILES -> "${oneDecimal(metersPerSecond * 3_600.0 / METERS_PER_MILE, '.')} mph"
}

/** Android's `formatWholeLength`: "312 m", "1024 ft". */
fun formatWholeLength(meters: Double, unit: DistanceUnit): String = when (unit) {
    DistanceUnit.KILOMETERS -> "${meters.roundToInt()} m"
    DistanceUnit.MILES -> "${(meters / METERS_PER_FOOT).roundToInt()} ft"
}

/**
 * [value] to one decimal place as Java's `%.1f` writes it: Java's formatter rounds half up on the shortest decimal digits
 * of the double (the digits `Double.toString` prints), not on its exact binary value, so 0.15 prints "0.2" there. Those
 * digits come from Kotlin's `Double.toString`, which printed 300,014 doubles exactly as the JDK did (pre-build section 3).
 */
fun oneDecimal(value: Double, separator: Char = '.'): String {
    if (value.isNaN() || value.isInfinite()) return value.toString()
    val negative = value < 0.0 || (value == 0.0 && 1.0 / value < 0.0)
    val (digits, pointAt) = decimalDigits(if (negative) -value else value)
    // digits × 10^(pointAt - digits.length); keep one place after the point, rounding half up on the next digit.
    val keep = pointAt + 1
    val padded = if (digits.length < keep) digits.padEnd(keep, '0') else digits
    var kept = if (keep <= 0) "0" else padded.substring(0, keep)
    val next = if (keep < 0) '0' else padded.getOrElse(keep) { '0' }
    if (next >= '5') kept = incrementDecimalString(kept)
    val whole = if (kept.length > 1) kept.dropLast(1).trimStart('0').ifEmpty { "0" } else "0"
    val text = "$whole$separator${kept.last()}"
    // Java keeps the sign of a negative value that rounds to zero ("-0.0").
    return if (negative) "-$text" else text
}

/** The shortest digits of [positive] and where its decimal point falls among them ("12.5" → "125", 2). */
private fun decimalDigits(positive: Double): Pair<String, Int> {
    val text = positive.toString()
    val mantissa = text.substringBefore('E')
    val exponent = if ('E' in text) text.substringAfter('E').toInt() else 0
    val intPart = mantissa.substringBefore('.')
    val fracPart = mantissa.substringAfter('.', "")
    val all = intPart + fracPart
    val leadingZeros = all.length - all.trimStart('0').length
    val digits = all.trimStart('0').ifEmpty { "0" }
    val pointAt = intPart.length + exponent - leadingZeros
    return digits to pointAt
}

private fun incrementDecimalString(digits: String): String {
    val chars = digits.toCharArray()
    var i = chars.size - 1
    while (i >= 0) {
        if (chars[i] == '9') {
            chars[i] = '0'
            i--
        } else {
            chars[i] = chars[i] + 1
            return chars.concatToString()
        }
    }
    return "1" + chars.concatToString()
}
