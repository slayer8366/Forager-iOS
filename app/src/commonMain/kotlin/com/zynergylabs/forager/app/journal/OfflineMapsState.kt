package com.zynergylabs.forager.app.journal

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.zynergylabs.forager.app.domain.DEFAULT_STALE_THRESHOLD_DAYS
import com.zynergylabs.forager.app.domain.OfflineMapRepository
import com.zynergylabs.forager.app.domain.OfflineRegionSummary
import com.zynergylabs.forager.app.domain.budgetTilesUsed
import com.zynergylabs.forager.app.domain.isOfflineRegionStale
import com.zynergylabs.forager.app.frame.FrameMessage
import com.zynergylabs.forager.app.frame.FrameMessageDuration
import com.zynergylabs.forager.app.frame.FrameMessageHandle
import com.zynergylabs.forager.app.frame.FrameMessages
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/**
 * The Journal's Offline maps list (P4, RECORD -390), Android's rules (pre-build Labs/notes/ios-prebuild/2026-12-19-offline-list.md):
 * - **The list** is read on [load] (the part calls it when shown and on each download's end, [follow]); until a read has
 *   succeeded nothing is listed. A failed read keeps what was last read and says "Couldn't read offline regions."
 *   (`AvailabilityOfflineMaps.kt:148-151`). The listing returns complete areas only (shared `reconcileOfflineRegions`), so a
 *   download in progress is never a row; its progress is the picker's (the planner's Q3, as Android).
 * - **Delete** (`AvailabilityOfflineRegionDeletes.kt`): one area pending at a time; its row leaves at once and the bar says
 *   "Offline map deleted" with "Undo" for its long time; the area's tiles stay, and still count in the budget, until the bar
 *   ends any other way, which writes the delete (MapLibre's area, then its row: the repository's). A second delete ends the
 *   first's bar, which writes the first. A delete being written leaves the list and the budget at once; a failed one comes
 *   back where it was with "Couldn't delete that region.". As the Journal's tracks, nothing is written when the process ends
 *   with a delete pending: the area stays, the safe way.
 * - **Stale** past [staleThresholdDays] (Android's default, 60; Android has no screen to change it).
 * Main thread only: [scope] is the main thread's, as the frame's messages require.
 */
class OfflineMapsState(
    /** The process's repository (opened on first use). */
    private val repository: suspend () -> OfflineMapRepository,
    private val messages: FrameMessages,
    val texts: JournalTexts,
    private val scope: CoroutineScope,
    private val now: () -> Long,
    private val staleThresholdDays: Int = DEFAULT_STALE_THRESHOLD_DAYS,
    private val log: (String) -> Unit = { println("JOURNAL: $it") },
) {
    // T: stubs only; the code follows (C).
    val regions: List<OfflineRegionSummary>? = null
    val errorMessage: String? = null
    val shown: List<OfflineRegionSummary>? = null
    val tilesUsed: Long = 0L
    fun isStale(region: OfflineRegionSummary): Boolean = false
    fun nowForRows(): Long = now()
    fun region(id: Long): OfflineRegionSummary? = null
    fun load(): Job = Job()
    suspend fun follow(downloadsEnded: Flow<Unit>) = Unit
    fun delete(id: Long) = Unit
}
