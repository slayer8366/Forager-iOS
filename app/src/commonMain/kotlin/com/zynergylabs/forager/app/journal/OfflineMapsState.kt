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
import com.zynergylabs.forager.app.offline.OfflineAreasReader
import com.zynergylabs.forager.app.offline.UnreadableArea
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/**
 * The Journal's Offline maps list (P4, RECORD -390), Android's rules (pre-build Labs/notes/ios-prebuild/2026-12-19-offline-list.md):
 * - **The list** is read on [load], through the budget's read (`readForBudget`, RECORD -404: the areas kept on disk
 *   unlisted count in the budget line too), and through the listing alone when only the budget's read fails (the part calls it when shown and on each download's end, [follow]); until a read has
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
    /** What the last successful read returned, less the areas whose delete is being written; null before any. */
    var regions: List<OfflineRegionSummary>? by mutableStateOf(null)
        private set

    var errorMessage: String? by mutableStateOf(null)
        private set

    /** The area whose delete waits on its bar, and the bar. */
    private var pending: Pair<Long, FrameMessageHandle>? by mutableStateOf(null)

    /** Areas whose delete is being written: out of the list and the budget until the write answers. */
    private var committing: Set<Long> by mutableStateOf(emptySet())

    /**
     * The areas whose size cannot be read (the owner, 2026-12-22, "Show it so it can be deleted (Recommended)"), as the last
     * good read named them: rows of their own, never among [regions] (so never circled on the map, never "an area holds
     * tiles" for P6c, never in the budget line), each deletable as any row. Only a repository that names them
     * ([OfflineAreasReader], the iPhone's) has any.
     */
    var unreadable: List<UnreadableArea> by mutableStateOf(emptyList())
        private set

    /** The unreadable rows shown: less the pending one and those whose delete is being written. */
    val shownUnreadable: List<UnreadableArea>
        get() = unreadable.filter { it.id != pending?.first && it.id !in committing }

    /** The rows: the list less the pending area. */
    val shown: List<OfflineRegionSummary>?
        get() = regions?.filter { it.id != pending?.first && it.id !in committing }

    /** The tiles of the areas the store keeps on disk unlisted, at the last good read (RECORD -404). */
    var keptUnlistedTiles: Long by mutableStateOf(0L)
        private set

    /**
     * The budget's used side: every area on disk by its estimate, the pending one included (its tiles are still there), and
     * the areas kept on disk unlisted (Android's `budgetTilesUsed() + offlineKeptUnlistedTiles`).
     */
    val tilesUsed: Long
        get() = regions.orEmpty().filter { it.id !in committing }.budgetTilesUsed() + keptUnlistedTiles

    fun isStale(region: OfflineRegionSummary): Boolean =
        region.isDownloaded && isOfflineRegionStale(region.createdAtEpochMillis, now(), staleThresholdDays)

    /** The clock the rows' "downloaded … ago" and Stale read. */
    fun nowForRows(): Long = now()

    fun region(id: Long): OfflineRegionSummary? = regions?.firstOrNull { it.id == id }

    /** Bumped by every read asked for: only the latest one's answer is kept. */
    private var reads = 0

    fun load(): Job {
        val asked = ++reads
        return scope.launch {
            val answer = attempt { readList(repository()) }
            if (asked != reads) return@launch
            answer
                .onSuccess { read ->
                    // PLANT 7, not for merging: the unreadable areas counted as downloaded areas (in the list's regions).
                    regions = read.regions + read.unreadable.orEmpty().map {
                        com.zynergylabs.forager.app.domain.OfflineRegionSummary(
                            id = it.id, name = unreadableAreaTitle(it.name), region = com.zynergylabs.forager.app.domain.model.Region(0.0, 0.0, 1),
                            minZoom = 10.0, maxZoom = 15.0, tileCount = 0, sizeBytes = 0, createdAtEpochMillis = 0,
                        )
                    }
                    read.keptUnlistedTiles?.let { keptUnlistedTiles = it }
                    read.unreadable?.let { unreadable = it }
                    if (errorMessage == OFFLINE_READ_FAILED) errorMessage = null
                }
                .onFailure { error ->
                    log("Couldn't read offline regions: $error")
                    errorMessage = OFFLINE_READ_FAILED
                }
        }
    }

    /** What one load read: the list, and the kept tiles and unreadable areas when that read gave them (null: keep the last). */
    private class ListRead(val regions: List<OfflineRegionSummary>, val keptUnlistedTiles: Long?, val unreadable: List<UnreadableArea>?)

    /**
     * The iPhone's repository ([OfflineAreasReader]): one read for the list, the kept tiles and the unreadable areas. Another:
     * the budget's read; if only it fails, the listing alone, the kept tiles staying the last good read's (1baac1e's rule).
     */
    private suspend fun readList(repo: OfflineMapRepository): Result<ListRead> {
        if (repo is OfflineAreasReader) return repo.readAreas().map { ListRead(it.regions, it.keptUnlistedTiles, it.unreadable) }
        val budget = repo.readForBudget()
        if (budget.isSuccess) return budget.map { ListRead(it.regions, it.keptUnlistedTiles, null) }
        return repo.listRegions().map { ListRead(it, null, null) }
    }

    private suspend fun <T> attempt(read: suspend () -> Result<T>): Result<T> = try {
        read()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        Result.failure(e)
    }

    /** Reads the list again on each of [downloadsEnded] (P5's), while the part is shown. Returns only when cancelled. */
    suspend fun follow(downloadsEnded: Flow<Unit>) {
        downloadsEnded.collect {
            log("An offline map download ended; reading again")
            load()
        }
    }

    fun delete(id: Long) {
        if ((region(id) == null && unreadable.none { it.id == id }) || id == pending?.first || id in committing) return
        // One pending at a time, as Android: the one already waiting is written now (its bar ended), shown or not.
        pending?.second?.dismiss()
        errorMessage = null
        lateinit var handle: FrameMessageHandle
        handle = messages.post(
            FrameMessage(
                text = OFFLINE_MAP_DELETED,
                actionLabel = UNDO,
                onAction = { undo(id) },
                duration = FrameMessageDuration.LONG,
                onEnded = { commit(id) },
            ),
        )
        pending = id to handle
    }

    private fun undo(id: Long) {
        if (pending?.first == id) pending = null
    }

    private fun commit(id: Long) {
        if (pending?.first != id) return
        pending = null
        committing = committing + id
        scope.launch {
            val written = try {
                repository().deleteRegion(id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Result.failure(e)
            }
            written
                .onSuccess {
                    regions = regions?.filter { it.id != id }
                    unreadable = unreadable.filter { it.id != id }
                    committing = committing - id
                    load()
                }
                .onFailure { error ->
                    log("Couldn't delete offline region $id: $error")
                    committing = committing - id
                    errorMessage = OFFLINE_DELETE_FAILED
                }
        }
    }
}
