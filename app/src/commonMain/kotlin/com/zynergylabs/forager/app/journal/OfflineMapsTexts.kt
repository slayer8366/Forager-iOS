package com.zynergylabs.forager.app.journal

import com.zynergylabs.forager.app.domain.OfflineMapRepository
import com.zynergylabs.forager.app.domain.OfflineRegionSummary
import com.zynergylabs.forager.app.domain.budgetTileCount
import com.zynergylabs.forager.app.domain.model.formatDistanceKm
import kotlin.math.abs
import kotlin.math.floor
import com.zynergylabs.forager.app.domain.model.DistanceUnit as SharedDistanceUnit

/**
 * The Journal's Offline maps words and figures (P4, RECORD -390; pre-build Labs/notes/ios-prebuild/2026-12-19-offline-list.md),
 * Android's at Forager pre-main: `ui/availability/OfflineRegionsList.kt`, `OfflineRegionDeleteButton.kt`,
 * `AvailabilityOfflineMaps.kt`, `AvailabilityOfflineRegionDeletes.kt`, `AvailabilityPureFunctions.kt`,
 * `ui/log/PendingDeleteSnackbar.kt`, `ui/log/RecordDetailsContent.kt`. Map tiles only (RECORD -390): no trail-routes line,
 * no "Older map style", no "Not downloaded"/"Download again".
 */

/** The list's heading (`OfflineRegionsList.kt:120`; the planner's Q1, as Android). */
const val DOWNLOADED_MAPS_HEADING = "Downloaded Maps"

/** "Stale", beside a downloaded area's name (`OfflineRegionsList.kt:225`). */
const val STALE_LABEL = "Stale"

/** The bar after a delete (`PendingDeleteSnackbar.kt:104`; no journal entry on iPhone refers to an area, so no warning). */
const val OFFLINE_MAP_DELETED = "Offline map deleted"

/** A delete that could not be written (`AvailabilityOfflineRegionDeletes.kt:119`). */
const val OFFLINE_DELETE_FAILED = "Couldn't delete that region."

/** An unreadable area's row title when no name can be read (the owner, 2026-12-22). */
const val UNREADABLE_AREA_NAME = "Unreadable area"

/** An unreadable area's row line (the owner's words, 2026-12-22). */
const val UNREADABLE_AREA_LINE = "Can't be read. Delete it to download maps again."

/** An unreadable area's row title: its name when one could be read, else [UNREADABLE_AREA_NAME]. */
fun unreadableAreaTitle(name: String?): String = name?.takeIf { it.isNotBlank() } ?: UNREADABLE_AREA_NAME

/** A list that could not be read (`AvailabilityOfflineMaps.kt:150`). */
const val OFFLINE_READ_FAILED = "Couldn't read offline regions."

/** "Tile budget: 120 / 6000" (`OfflineRegionsList.kt:124-127`): what every area costs by its estimate, of the 6000 allowed. */
fun tileBudgetLine(tilesUsed: Long): String = "Tile budget: $tilesUsed / ${OfflineMapRepository.TILE_COUNT_LIMIT}"

/** An area's size, "18.8 MB": bytes over 1,000,000 to one place, the phone's decimal separator (`OfflineRegionsList.kt:281`). */
fun offlineSizeLabel(sizeBytes: Long, separator: Char = '.'): String = "${oneDecimal(sizeBytes / 1_000_000.0, separator)} MB"

/**
 * How long ago, coarse (Android's `relativeTimeLabel`, `AvailabilityPureFunctions.kt:43-60`): "just now", "5 minutes ago",
 * "3 hours ago", "2 days ago"; one is singular; a time in the future reads "just now".
 */
fun relativeTimeLabel(thenEpochMillis: Long, nowEpochMillis: Long): String {
    val elapsed = nowEpochMillis - thenEpochMillis
    val minutes = elapsed / 60_000L
    val hours = elapsed / 3_600_000L
    val days = elapsed / 86_400_000L
    return when {
        minutes < 1 -> "just now"
        minutes < 60 -> "$minutes ${plural(minutes, "minute")} ago"
        hours < 24 -> "$hours ${plural(hours, "hour")} ago"
        else -> "$days ${plural(days, "day")} ago"
    }
}

private fun plural(count: Long, singular: String) = if (count == 1L) singular else "${singular}s"

/** The Journal's unit as the shared one, for [formatDistanceKm]. */
fun DistanceUnit.shared(): SharedDistanceUnit = when (this) {
    DistanceUnit.KILOMETERS -> SharedDistanceUnit.KILOMETERS
    DistanceUnit.MILES -> SharedDistanceUnit.MILES
}

/**
 * An area's one line, in parts (`offlineRegionRowParts`, `OfflineRegionsList.kt:262-269`): its name, "<radius> radius", its
 * size and "downloaded <how long ago>". Joined by a "·" the screen reader does not read.
 */
fun offlineRowParts(region: OfflineRegionSummary, texts: JournalTexts, nowEpochMillis: Long): List<String> = listOf(
    region.name,
    "${formatDistanceKm(region.region.radiusKm, texts.unit.shared())} radius",
    offlineSizeLabel(region.sizeBytes, texts.decimalSeparator),
    "downloaded ${relativeTimeLabel(region.createdAtEpochMillis, nowEpochMillis)}",
)

/** The trash button's VoiceOver label (`OfflineRegionDeleteButton.kt:64`). */
fun offlineDeleteLabel(name: String): String = "Delete $name"

/** What a tap on a row does, for VoiceOver (`RecordDetailsTarget.kt:105`). */
fun offlineDetailsLabel(name: String): String = "Details for $name"

/** The centre to four places, "45.3736, -121.6959" (`decimalDegreesLabel`, `AvailabilityTripsWaypointsUi.kt:336`). */
fun centreLabel(lat: Double, lng: Double, separator: Char = '.'): String = "${fourDecimals(lat, separator)}, ${fourDecimals(lng, separator)}"

/**
 * An area's details, in Android's order (`RecordDetailsContent.kt:248-264`): Radius, Centre, Tiles (the figure the budget
 * counts it by), Size, Downloaded "<date and time> (<how long ago>)". Android's zoom paragraph is left out: it describes
 * Protomaps' live zoom-15 fetch, which the iPhone's download does not make (map tiles only, from the one tile server).
 */
fun offlineDetailsFields(region: OfflineRegionSummary, texts: JournalTexts, nowEpochMillis: Long): List<Pair<String, String>> = listOf(
    "Radius" to formatDistanceKm(region.region.radiusKm, texts.unit.shared()),
    "Centre" to centreLabel(region.region.lat, region.region.lng, texts.decimalSeparator),
    "Tiles" to region.budgetTileCount().toString(),
    "Size" to offlineSizeLabel(region.sizeBytes, texts.decimalSeparator),
    "Downloaded" to "${texts.dateTime(region.createdAtEpochMillis)} (${relativeTimeLabel(region.createdAtEpochMillis, nowEpochMillis)})",
)

/** Four places, half up (Android's "%.4f"; a value exactly on a half may differ from Java's in the last place). */
private fun fourDecimals(value: Double, separator: Char): String {
    val scaled = floor(abs(value) * 10_000.0 + 0.5).toLong()
    val sign = if (value < 0.0 && scaled != 0L) "-" else ""
    return "$sign${scaled / 10_000}$separator${(scaled % 10_000).toString().padStart(4, '0')}"
}
