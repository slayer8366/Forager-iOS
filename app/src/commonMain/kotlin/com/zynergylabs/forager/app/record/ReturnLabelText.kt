package com.zynergylabs.forager.app.record

import com.zynergylabs.forager.app.domain.model.ReturnToStartInfo
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong

// The Return control's VoiceOver label and the navigation display's distance, in Android's forms: copied from Android's
// `ui/availability/ReturnControlText.kt`, `domain/model/DistanceUnit.kt` (`formatDistanceMeters`), `UnitSystem.kt`
// (`formatElevationChange`) and `AvailabilityPureFunctions.kt` (`cardinalDirection`), which are in Android's `app` module, not
// in `:shared`. In Android's default units, miles and feet ("the app's users are US foragers",
// `UnitSystemPreferenceRepository.kt`): iOS has no units setting yet (settings are fifth in the ruled order). Kotlin/Native
// has no String.format, so "%.1f" is written out; it rounds half up, as Java's does for these positive values.

private const val METERS_PER_MILE = 1_609.344
private const val FEET_PER_METER = 3.28084
private const val METERS_PER_FOOT = 0.3048

/** Android's `returnControlDescription`, with the units fixed to miles. */
fun returnControlLabel(isReturning: Boolean, isRecording: Boolean, info: ReturnToStartInfo?, trackNotRead: Boolean = false): String =
    if (isReturning) {
        RecordWords.LABEL_STOP_NAVIGATING
    } else if (isRecording && info == null && trackNotRead) {
        // The owner's S4 ruling: while the track cannot be read, not the waiting words (the card's words, the same).
        RecordWords.ROUTE_UNAVAILABLE
    } else {
        returnToStartText(isRecording, info).ifBlank { RecordWords.LABEL_RETURN_NOT_RECORDING }
    }

/** Android's `returnToStartStripText`: blank while not recording, waiting before a start, then bearing, distance, height. */
fun returnToStartText(isRecording: Boolean, info: ReturnToStartInfo?): String {
    if (!isRecording) return ""
    if (info == null) return RecordWords.LABEL_RETURN_WAITING
    val elevation = info.elevationDifferenceMeters?.let { formatElevationChangeFeet(it) } ?: RecordWords.ELEVATION_UNAVAILABLE
    val bearing = info.bearingDegrees.roundToInt()
    return "Return: $bearing° ${cardinalDirection(info.bearingDegrees.toFloat())} · ${formatDistanceMiles(info.distanceMeters)} · $elevation"
}

/** Record's VoiceOver label. */
fun recordControlLabel(isRecording: Boolean): String = if (isRecording) RecordWords.LABEL_STOP else RecordWords.LABEL_START

/** Android's `formatDistanceMeters` in miles: feet below a quarter mile, tenths of a mile at or above. */
fun formatDistanceMiles(distanceMeters: Double): String {
    val miles = distanceMeters / METERS_PER_MILE
    return if (miles < 0.25) "${(distanceMeters * FEET_PER_METER).roundToInt()} ft" else "${oneDecimal(miles)} mi"
}

/** Android's `formatElevationChange` in feet. */
fun formatElevationChangeFeet(meters: Double): String = "${if (meters >= 0) "+" else ""}${(meters / METERS_PER_FOOT).roundToInt()} ft"

/** Android's `cardinalDirection`: the nearest of eight 45° points. */
fun cardinalDirection(headingDegrees: Float): String {
    val points = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
    val index = (((headingDegrees % 360f) + 360f) % 360f / 45f).roundToInt() % points.size
    return points[index]
}

private fun oneDecimal(value: Double): String {
    val tenths = (abs(value) * 10.0).roundToLong()
    val sign = if (value < 0 && tenths != 0L) "-" else ""
    return "$sign${tenths / 10}.${tenths % 10}"
}
