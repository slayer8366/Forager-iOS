package com.zynergylabs.forager.app.offline

import com.zynergylabs.forager.app.domain.OfflineMapRepository
import com.zynergylabs.forager.app.domain.OfflineRegionSummary
import com.zynergylabs.forager.app.domain.budgetTilesUsed
import com.zynergylabs.forager.app.domain.estimateServedOfflineTileCount
import com.zynergylabs.forager.app.domain.model.Region
import com.zynergylabs.forager.app.journal.OFFLINE_READ_FAILED
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** How the picker's last download went (Android's `OfflineMapStatus`, `ui/availability/OfflineMapStatus.kt:11-30`). */
sealed interface PickerStatus {
    data object Idle : PickerStatus

    /** [paused]: the signal went and the download waits for it (the counts stay those of the last progress). */
    data class Downloading(val downloaded: Int, val total: Int, val paused: Boolean = false) : PickerStatus

    data object Succeeded : PickerStatus

    data class Failed(val message: String) : PickerStatus
}

/** The last area picked, kept on the phone so the picker opens there again (Android's `setLastPickedRegion`). */
interface LastPickStore {
    fun load(): Region?

    fun save(region: Region)
}

/**
 * P5 (RECORD -390): the process's one offline download, owned here and not by the picker, so closing the picker never stops
 * it (Android's download is its ViewModel's, `AvailabilityViewModel.kt:278-280`) and reopening shows its status. One at a
 * time: [start] refuses while one runs (Android disables Download Maps then). The tile budget is checked against the areas
 * read at Download, before anything is asked of the network (`AvailabilityViewModelOfflineMaps.kt:147-158`); a read that
 * fails then refuses the download (the owner, 2026-12-21, stricter than Android, which checks the list last held). [ended] emits once when a
 * download ends, completed or failed, so the Journal's list reads again (the planner's seam, `OfflineMapsSlots`).
 */
class OfflineDownloads(
    private val repository: suspend () -> OfflineMapRepository,
    private val scope: CoroutineScope,
    private val lastPick: LastPickStore,
    private val log: (String) -> Unit = { println("OFFLINE: $it") },
) {
    private val statusFlow = MutableStateFlow<PickerStatus>(PickerStatus.Idle)
    val status: StateFlow<PickerStatus> = statusFlow.asStateFlow()

    private val areasFlow = MutableStateFlow<List<OfflineRegionSummary>>(emptyList())

    /** The areas listed at the last read: the picker's budget line and a blank name's number read them. */
    val areas: StateFlow<List<OfflineRegionSummary>> = areasFlow.asStateFlow()

    private val readErrorFlow = MutableStateFlow<String?>(null)

    /** Android's neutral read failure, "Couldn't read offline regions.", while the last read of the areas failed; else null. */
    val readError: StateFlow<String?> = readErrorFlow.asStateFlow()

    private val endedFlow = MutableSharedFlow<Unit>(extraBufferCapacity = 16)
    val ended: SharedFlow<Unit> = endedFlow.asSharedFlow()

    /** The area to open the picker on: the last one picked, if any. */
    fun lastPicked(): Region? = lastPick.load()

    /** Bumped by every read asked for: only the latest one's answer is kept, so a slow read never puts an older list back. */
    private var reads = 0

    /** How many times [refresh] ran (the picker harness's probe). */
    internal var refreshes = 0
        private set

    /** Reads the areas again (opening the picker; after every download). A failed read is logged and said; the list is kept. */
    suspend fun refresh() {
        refreshes++
        // PLANT (ii), not for merging: a failed read at the opening is swallowed silently again (no log, no line).
        val asked = ++reads
        val listed = try {
            repository().listRegions().getOrNull()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            null
        }
        if (asked == reads && listed != null) {
            areasFlow.value = listed
            readErrorFlow.value = null
        }
    }

    /**
     * One read of the areas: the repository and its list, or null when the open or the listing failed. A failure is logged
     * in Android's words and said ([readError], Android's neutral line), and the list last read is kept
     * (`AvailabilityOfflineMaps.kt:148-151`); a good read sets the list and clears the line. No retry: the next read is the
     * next opening or Download.
     */
    private suspend fun read(): Pair<OfflineMapRepository, List<OfflineRegionSummary>>? {
        val asked = ++reads
        val answer = try {
            val repo = repository()
            repo.listRegions().map { repo to it }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(e)
        }
        answer.exceptionOrNull()?.let { log("$OFFLINE_READ_FAILED ($it)") }
        if (asked == reads) {
            answer.onSuccess { (_, listed) ->
                areasFlow.value = listed
                readErrorFlow.value = null
            }
            answer.onFailure { readErrorFlow.value = OFFLINE_READ_FAILED }
        }
        return answer.getOrNull()
    }

    val running: Boolean get() = status.value is PickerStatus.Downloading

    /**
     * Starts downloading [region] under [typedName] (blank: "Region N") in this holder's own scope, after the budget
     * check; false, starting nothing, while another download runs.
     */
    fun start(typedName: String, region: Region): Boolean {
        if (running) return false
        statusFlow.value = PickerStatus.Downloading(0, 0)
        scope.launch { run(typedName, region) }
        return true
    }

    /**
     * The download itself; [start] runs it in the holder's scope. The areas are read at this moment and the budget checked
     * against that read alone. A read that fails, the store's open or its listing, refuses the download in Android's
     * read-failure words and asks nothing of the repository (the owner, 2026-12-21: "It should never be passed by any
     * means"); like the budget's refusal it is not a download's end.
     */
    suspend fun run(typedName: String, region: Region) {
        statusFlow.value = PickerStatus.Downloading(0, 0)
        val read = read()
        if (read == null) {
            statusFlow.value = PickerStatus.Failed(OFFLINE_READ_FAILED)
            return
        }
        val (repo, listed) = read
        val estimate = estimateServedOfflineTileCount(region)
        val remaining = OfflineMapRepository.TILE_COUNT_LIMIT - listed.budgetTilesUsed()
        if (estimate > remaining) {
            statusFlow.value = PickerStatus.Failed(budgetRefusal(estimate, remaining))
            return
        }
        val name = areaName(typedName, listed.size)
        val result = repo.download(
            name,
            region,
            onProgress = { done, total ->
                val paused = (statusFlow.value as? PickerStatus.Downloading)?.paused == true
                statusFlow.value = PickerStatus.Downloading(done, total, paused)
            },
            onRouteStep = {},
            onPauseChanged = { paused ->
                val now = statusFlow.value as? PickerStatus.Downloading ?: PickerStatus.Downloading(0, 0)
                statusFlow.value = now.copy(paused = paused)
            },
        )
        if (result.isSuccess) {
            lastPick.save(region)
            statusFlow.value = PickerStatus.Succeeded
        } else {
            statusFlow.value = PickerStatus.Failed(DOWNLOAD_FAILED)
        }
        refresh()
        endedFlow.emit(Unit)
    }

    /** The status line under the button, Android's (`OfflineMapsSideBySide.kt:147-177`); null for none. */
    fun statusLine(): String? = when (val s = status.value) {
        PickerStatus.Idle, PickerStatus.Succeeded -> null
        is PickerStatus.Downloading -> when {
            s.paused -> DOWNLOAD_PAUSED
            s.total > 0 -> progressPercent(s.downloaded, s.total)
            else -> STARTING_DOWNLOAD
        }
        is PickerStatus.Failed -> s.message
    }
}
