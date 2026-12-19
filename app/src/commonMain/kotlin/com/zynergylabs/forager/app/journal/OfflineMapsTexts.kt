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
const val DOWNLOADED_MAPS_HEADING = ""

/** "Stale", beside a downloaded area's name (`OfflineRegionsList.kt:225`). */
const val STALE_LABEL = ""

/** The bar after a delete (`PendingDeleteSnackbar.kt:104`; no journal entry on iPhone refers to an area, so no warning). */
const val OFFLINE_MAP_DELETED = ""

/** A delete that could not be written (`AvailabilityOfflineRegionDeletes.kt:119`). */
const val OFFLINE_DELETE_FAILED = ""

/** A list that could not be read (`AvailabilityOfflineMaps.kt:150`). */
const val OFFLINE_READ_FAILED = ""

// T: stubs only; the code follows (C).
fun tileBudgetLine(tilesUsed: Long): String = ""
fun offlineSizeLabel(sizeBytes: Long, separator: Char = '.'): String = ""
fun relativeTimeLabel(thenEpochMillis: Long, nowEpochMillis: Long): String = ""
fun DistanceUnit.shared(): SharedDistanceUnit = SharedDistanceUnit.KILOMETERS
fun offlineRowParts(region: OfflineRegionSummary, texts: JournalTexts, nowEpochMillis: Long): List<String> = listOf("")
fun offlineDeleteLabel(name: String): String = ""
fun offlineDetailsLabel(name: String): String = ""
fun centreLabel(lat: Double, lng: Double, separator: Char = '.'): String = ""
fun offlineDetailsFields(region: OfflineRegionSummary, texts: JournalTexts, nowEpochMillis: Long): List<Pair<String, String>> = emptyList()
