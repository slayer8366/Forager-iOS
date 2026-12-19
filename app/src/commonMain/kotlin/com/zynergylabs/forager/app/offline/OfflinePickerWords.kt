package com.zynergylabs.forager.app.offline

import com.zynergylabs.forager.app.domain.OfflineMapRepository
import com.zynergylabs.forager.app.domain.model.DistanceUnit
import com.zynergylabs.forager.app.domain.model.formatDistanceKm
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round

/*
 * P5 (RECORD -390): the picker's words, Android's word for word (Forager pre-main, `ui/availability/
 * AvailabilityOfflineMapsUi.kt`, `OfflineMapsSideBySide.kt`, `AvailabilitySearchStates.kt`, `AvailabilityOfflineMaps.kt`,
 * `ui/map/CentrePinLocationPicker.kt`; the pre-build notes/ios-prebuild/2026-12-19-offline-picker.md, section 1).
 */

const val NAME_LABEL = "Name (optional)"
const val DOWNLOAD_MAPS = "Download Maps"
const val CONFIRM_TITLE = "Download this area?"
const val CONFIRM_DOWNLOAD = "Download"
const val CONFIRM_CANCEL = "Cancel"
const val STARTING_DOWNLOAD = "Starting download…"
const val DOWNLOAD_PAUSED = "Paused · no signal · continues by itself"
const val DOWNLOAD_FAILED = "Couldn't download offline maps."
const val OFFLINE_US_CONTINENTAL_NOTE = "Offline downloads cover the continental United States with vector map data."

/** "Radius: 10 km" / "Radius: 5 mi" (`AvailabilityOfflineMapsUi.kt:223`). */
fun radiusLine(radiusKm: Int, unit: DistanceUnit): String = "Radius: ${formatDistanceKm(radiusKm, unit)}"

/** "~N tiles", or "~N tiles — exceeds your remaining budget of M" (`:239-251`). */
fun estimateLine(estimatedTiles: Int, remainingBudget: Long): String =
    if (estimatedTiles > remainingBudget) "~$estimatedTiles tiles — exceeds your remaining budget of $remainingBudget" else "~$estimatedTiles tiles"

/** The confirmation's body (`:394-401`): "<name> · <radius> around the pin · about <N> tiles", the name left out when blank. */
fun confirmBody(name: String, radiusKm: Int, unit: DistanceUnit, estimatedTiles: Int): String {
    val area = "${formatDistanceKm(radiusKm, unit)} around the pin · about $estimatedTiles tiles"
    val trimmed = name.trim()
    return if (trimmed.isEmpty()) area else "$trimmed · $area"
}

/** The refusal before any network (`AvailabilitySearchStates.kt:94-99`). */
fun budgetRefusal(estimatedTiles: Int, remainingBudget: Long): String =
    "This region needs about $estimatedTiles tiles, but only $remainingBudget remain in your " +
        "${OfflineMapRepository.TILE_COUNT_LIMIT}-tile budget. Delete a region or pick a smaller radius."

/** A blank name's default (`AvailabilityViewModelOfflineMaps.kt:145`): "Region N", N the areas listed plus one. */
fun areaName(typed: String, listed: Int): String = typed.trim().ifBlank { "Region ${listed + 1}" }

/** The whole percent reached (`OfflineMapsSideBySide.kt:187`). */
fun progressPercent(downloaded: Int, total: Int): String = "${downloaded.toLong() * 100 / total}%"

/**
 * "Pin at: <lat>, <lng>" to four decimals, as Android's `"%.4f".format` (`CentrePinLocationPicker.kt:249`): half away from
 * zero on the decimal value, a minus sign kept ("-0.0000" for a small negative, as Java prints it).
 */
fun pinAtText(lat: Double, lng: Double): String = "Pin at: ${fourDecimals(lat)}, ${fourDecimals(lng)}"

internal fun fourDecimals(value: Double): String {
    val negative = value < 0 || (value == 0.0 && 1.0 / value < 0)
    val scaled = round(abs(value) * 10_000.0 + 1e-9).toLong()
    val whole = scaled / 10_000
    val frac = (scaled % 10_000).toString().padStart(4, '0')
    return (if (negative) "-" else "") + "$whole.$frac"
}

/**
 * The camera zoom at which an area of [radiusKm] around [latitude] fills about [widthDp] of map, with a margin: the
 * picker's zoom follows the radius as Android's does (`zoomForRadiusKm`, `CentrePinLocationPicker.kt:263-269`). Web
 * Mercator at 512-pt tiles (MapLibre's), clamped to 0..18.
 */
fun zoomForRadiusKm(radiusKm: Int, latitude: Double, widthDp: Double): Double {
    val metresAcross = radiusKm * 1_000.0 * 2.0 * 1.3
    val metresPerPointAtZoom0 = 40_075_016.686 * cos(latitude * kotlin.math.PI / 180.0) / 512.0
    val zoom = ln(metresPerPointAtZoom0 * max(widthDp, 1.0) / metresAcross) / ln(2.0)
    return min(18.0, max(0.0, floor(zoom * 100.0) / 100.0))
}
