package com.zynergylabs.forager.app.offline

import com.zynergylabs.forager.app.data.local.OfflineRegionDao
import com.zynergylabs.forager.app.data.local.OfflineRegionEntity
import com.zynergylabs.forager.app.data.repository.runCatchingCancellable
import com.zynergylabs.forager.app.data.routedata.RegionRouteFolders
import com.zynergylabs.forager.app.domain.DOWNLOAD_PAUSE_LIMIT_MS
import com.zynergylabs.forager.app.domain.DownloadErrorKind
import com.zynergylabs.forager.app.domain.DownloadPause
import com.zynergylabs.forager.app.domain.DownloadPauseDecision
import com.zynergylabs.forager.app.domain.OfflineBudgetRead
import com.zynergylabs.forager.app.domain.OfflineMapRepository
import com.zynergylabs.forager.app.domain.OfflineRegionSummary
import com.zynergylabs.forager.app.domain.model.Region
import com.zynergylabs.forager.app.domain.routedata.RegionRouteData
import com.zynergylabs.forager.app.domain.routedata.routeAreaFor
import com.zynergylabs.forager.app.map.IOException
import com.zynergylabs.forager.app.map.LiveRegion
import com.zynergylabs.forager.app.map.RegionMetadata
import com.zynergylabs.forager.app.map.encodeRegionMetadata
import com.zynergylabs.forager.app.map.notDownloadedRegions
import com.zynergylabs.forager.app.map.IncompleteRegionDecision
import com.zynergylabs.forager.app.map.incompleteRegionDecision
import com.zynergylabs.forager.app.map.reconcileOfflineRegionsForBudget
import com.zynergylabs.forager.app.map.toRegionMetadata
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * P3 (RECORD -390): the iPhone's [OfflineMapRepository], over the store of areas ([PackStore]; MapLibre Compose 0.20.0's
 * offline storage in Application Support, RECORD -392) and the shared `offline_regions` table ([OfflineRegionDao]), with
 * Android's rules (`map/MapLibreOfflineMapRepository.kt` at Forager pre-main):
 * - a download creates its area paused with placeholder metadata (downloaded-at 0), marks its id in flight, resumes it and
 *   waits for Complete; any failure deletes the half-done area and throws; at completion the real metadata is written and
 *   the row upserted;
 * - a connection or server error pauses the download, which MapLibre retries itself; it fails only after [pauseLimitMs]
 *   with no progress ([DownloadPause], shared);
 * - leaving the app pauses the area, coming back resumes it (the owner: "Pause and resume (Recommended)", RECORD -390), and
 *   the give-up clock does not run while the app is away;
 * - the list comes from the store, reconciled with the rows (shared `reconcileOfflineRegionsForBudget`), never deleting an area that
 *   is downloading in this process; delete removes the area, then the row.
 * The first release takes map tiles only (RECORD -390), so [routes] fetches nothing and no route step is reported.
 * Every failure is the shared IOException with a message and its cause; nothing here logs a URL.
 *
 * [styleUrl] is the style an area is downloaded against: the product's is P2's `tileServerUrl(TRAIL_STYLE_PATH)`
 * ([productStyleUrl], the default of [iosOfflineMapRepository]); the tests pass their loopback server's.
 */
class IosOfflineMapRepository(
    private val store: PackStore,
    private val dao: OfflineRegionDao,
    private val styleUrl: () -> String,
    private val foreground: StateFlow<Boolean>,
    private val nowMs: () -> Long,
    private val warn: (String) -> Unit,
    private val routes: RegionRouteFolders = NoRouteFolders,
    private val pauseLimitMs: Long = DOWNLOAD_PAUSE_LIMIT_MS,
    /** How long a listing waits for MapLibre to report an area it has just opened before leaving it out, kept. */
    private val reportWaitMs: Long = 10_000L,
) : OfflineMapRepository, OfflineAreasReader {

    /**
     * Ids of areas a [download] in this process has created and not yet finished (Android's in-flight set, its picker-fixes
     * F4): a listing never deletes these. Marked under [createLock] together with the create, and a listing reads the
     * store's areas and this set under the same lock, so no listing sees a new area unmarked.
     */
    private val inFlight = mutableSetOf<Long>()
    private val createLock = Mutex()

    override suspend fun download(
        name: String,
        region: Region,
        onProgress: (downloaded: Int, total: Int) -> Unit,
    ): Result<OfflineRegionSummary> = download(name, region, onProgress, onRouteStep = {})

    override suspend fun download(
        name: String,
        region: Region,
        onProgress: (downloaded: Int, total: Int) -> Unit,
        onRouteStep: () -> Unit,
    ): Result<OfflineRegionSummary> = download(name, region, onProgress, onRouteStep, onPauseChanged = {})

    override suspend fun download(
        name: String,
        region: Region,
        onProgress: (downloaded: Int, total: Int) -> Unit,
        onRouteStep: () -> Unit,
        onPauseChanged: (paused: Boolean) -> Unit,
    ): Result<OfflineRegionSummary> = runCatchingCancellable {
        val min = OfflineMapRepository.MIN_ZOOM
        val max = OfflineMapRepository.MAX_ZOOM
        val placeholder = RegionMetadata(name, region, min, max, downloadedAtEpochMillis = 0L).encodeRegionMetadata()
        val pack = createLock.withLock {
            store.create(styleUrl(), routeAreaFor(region), min, max, placeholder).also { inFlight += it.id }
        }
        val finished = try {
            try {
                awaitComplete(pack, onProgress, onPauseChanged)
            } catch (e: Throwable) {
                // Never leave a half-done area looking like a complete one, even when the caller stopped waiting.
                withContext(NonCancellable) {
                    try {
                        store.delete(pack)
                    } catch (d: IOException) {
                        warn("Couldn't delete the half-done offline area ${pack.id}; the next listing removes it: ${d.message}")
                    }
                }
                throw e
            }
        } finally {
            inFlight -= pack.id
        }
        val downloadedAt = nowMs()
        store.setMetadata(pack, RegionMetadata(name, region, min, max, downloadedAt).encodeRegionMetadata())
        storeCall("write the offline area's row") {
            dao.upsert(
                OfflineRegionEntity(
                    id = pack.id,
                    name = name,
                    lat = region.lat,
                    lng = region.lng,
                    radiusKm = region.radiusKm,
                    minZoom = min,
                    maxZoom = max,
                    createdAtEpochMillis = downloadedAt,
                ),
            )
        }
        OfflineRegionSummary(
            id = pack.id,
            name = name,
            region = region,
            minZoom = min,
            maxZoom = max,
            tileCount = finished.completedTiles.toInt(),
            sizeBytes = finished.completedBytes,
            createdAtEpochMillis = downloadedAt,
            styleUrl = pack.styleUrl,
            routeData = RegionRouteData.NotFetched,
        )
    }

    private sealed interface Event {
        data class Progress(val progress: PackProgress) : Event
        data class Foreground(val inFront: Boolean) : Event
        data object GiveUp : Event
    }

    /** Resumes [pack] (while the app is in front) and waits for it to complete; throws [IOException] for every failure. */
    private suspend fun awaitComplete(
        pack: StoredPack,
        onProgress: (downloaded: Int, total: Int) -> Unit,
        onPauseChanged: (paused: Boolean) -> Unit,
    ): PackProgress.Healthy = coroutineScope {
        val events = Channel<Event>(Channel.UNLIMITED)
        val watchers = listOf(
            launch { foreground.collect { events.send(Event.Foreground(it)) } },
            launch { pack.progress.collect { events.send(Event.Progress(it)) } },
        )
        val pause = DownloadPause(pauseLimitMs)
        var completed = 0L
        var away = true // until the first foreground event says otherwise
        var resumed = false
        var giveUpAtMs: Long? = null
        var lastError = ""
        try {
            while (true) {
                val due = giveUpAtMs?.takeIf { !away }
                val event = if (due == null) {
                    events.receive()
                } else {
                    withTimeoutOrNull((due - nowMs()).coerceAtLeast(0L)) { events.receive() } ?: Event.GiveUp
                }
                when (event) {
                    is Event.Foreground -> {
                        if (event.inFront && (away || !resumed)) {
                            away = false
                            resumed = true
                            store.resume(pack)
                            // The give-up clock starts again on return: the time away is not "no progress".
                            if (giveUpAtMs != null) giveUpAtMs = nowMs() + pauseLimitMs
                        } else if (!event.inFront && !away) {
                            away = true
                            store.pause(pack)
                        }
                    }
                    Event.GiveUp -> throw IOException(
                        "Offline map download failed: paused ${pauseLimitMs / 1000} s without progress ($lastError).",
                    )
                    is Event.Progress -> when (val p = event.progress) {
                        PackProgress.NotReported, is PackProgress.Other -> Unit
                        is PackProgress.Healthy -> {
                            completed = p.completedResources
                            onProgress(p.completedResources.toInt(), p.requiredResources.toInt())
                            if (pause.onProgress(completed)) {
                                giveUpAtMs = null
                                onPauseChanged(false)
                            }
                            if (p.complete) return@coroutineScope p
                        }
                        is PackProgress.Error -> {
                            val kind = if (p.pausable) DownloadErrorKind.Pausable else DownloadErrorKind.Final
                            when (val decision = pause.onError(kind, completed, nowMs())) {
                                is DownloadPauseDecision.Paused -> {
                                    lastError = p.reason
                                    giveUpAtMs = decision.giveUpAtMs
                                    onPauseChanged(true)
                                }
                                DownloadPauseDecision.StillPaused -> lastError = p.reason
                                DownloadPauseDecision.Fail -> throw IOException("Offline map download failed (${p.reason}).")
                            }
                        }
                        is PackProgress.TileLimit -> throw IOException("Offline tile count limit exceeded (${p.limit}).")
                    }
                }
            }
            @Suppress("UNREACHABLE_CODE")
            throw IllegalStateException("unreachable")
        } finally {
            watchers.forEach { it.cancel() }
        }
    }

    override suspend fun listRegions(): Result<List<OfflineRegionSummary>> = readAreas().map { it.regions }

    /**
     * [listRegions]'s read, with the tiles of the areas the shared reconciliation keeps on disk unlisted (RECORD -404, as
     * Android's `MapLibreOfflineMapRepository.readForBudget`). It fails while an area's size is unknown ([readAreas]'s
     * unreadable areas): the planner's ruling on the pre-build note's point 3, option (a), under the owner's "It should
     * never be passed by any means."; the gate then answers ListUnreadable. Once such an area is deleted it succeeds again.
     */
    override suspend fun readForBudget(): Result<OfflineBudgetRead> = readAreas().mapCatching { read ->
        // PLANT 4, not for merging: an area of unknown size is ignored and the budget read succeeds (before the ruling).
        if (false && read.unreadable.isNotEmpty()) {
            val silent = read.unreadable.count { it.silent }
            throw IOException(
                "Couldn't read the offline areas' sizes for the tile budget: $silent did not report in ${reportWaitMs / 1000} s, " +
                    "${read.unreadable.size - silent} reported an error first.",
            )
        }
        OfflineBudgetRead(read.regions, read.keptUnlistedTiles)
    }

    /**
     * One store read (the owner, 2026-12-22, "Show it so it can be deleted (Recommended)"): the shared reconciliation's list
     * and kept tiles, and the areas whose size cannot be read, each named by its Room row, else its metadata, else not:
     * - one that reported nothing within [reportWaitMs] (it never reaches the reconciliation);
     * - one whose first report is not a healthy one (an error, a tile limit, or a variant this library version does not
     *   name), unless the reconciliation deletes it in this read as never finished (the shared `incompleteRegionDecision`).
     * This process's own download in flight is never one (the shared rule does not count it; the gate refuses while it runs).
     */
    override suspend fun readAreas(): Result<OfflineAreasRead> = runCatchingCancellable {
        val (packs, protectedIds) = createLock.withLock { store.packs() to inFlight.toSet() }
        val unreadable = mutableListOf<UnreadableArea>()
        val live = packs.mapNotNull { pack ->
            val reported = withTimeoutOrNull(reportWaitMs) { pack.progress.first { it !is PackProgress.NotReported } }
            val p = reported as? PackProgress.Healthy
            when {
                reported == null -> {
                    warn("Offline area ${pack.id}: no progress reported in ${reportWaitMs / 1000} s; kept, not shown.")
                    if (pack.id !in protectedIds) unreadable += UnreadableArea(pack.id, nameOf(pack), silent = true)
                    null
                }
                p == null -> {
                    val region = LiveRegion(pack.id, isComplete = false, metadata = pack.metadata, tileCount = 0, sizeBytes = 0, styleUrl = pack.styleUrl)
                    val deletedHere = incompleteRegionDecision(region, hasRoomRow = dao.getById(pack.id) != null, protectedIds) ==
                        IncompleteRegionDecision.Delete
                    if (pack.id !in protectedIds && !deletedHere) unreadable += UnreadableArea(pack.id, nameOf(pack), silent = false)
                    region
                }
                else -> LiveRegion(pack.id, p.complete, pack.metadata, p.completedTiles, p.completedBytes, pack.styleUrl)
            }
        }
        val byId = packs.associateBy { it.id }
        val read = reconcileOfflineRegionsForBudget(
            live = live,
            dao = dao,
            inFlightIds = protectedIds,
            deleteRegion = { id -> store.delete(byId.getValue(id)) },
            warn = warn,
            routes = routes,
        )
        OfflineAreasRead(read.regions, read.keptUnlistedTiles, unreadable)
    }

    /** An area's name for its unreadable row: its Room row's, else its stored metadata's, else none. */
    private suspend fun nameOf(pack: StoredPack): String? =
        dao.getById(pack.id)?.name?.takeIf { it.isNotBlank() } ?: pack.metadata?.toRegionMetadata()?.name?.takeIf { it.isNotBlank() }

    override suspend fun listNotDownloadedRegions(): Result<List<OfflineRegionSummary>> = runCatchingCancellable {
        notDownloadedRegions(storeCall("read the offline areas' rows") { dao.getAll() }, store.packs().map { it.id }.toSet())
    }

    override suspend fun deleteRegion(id: Long): Result<Unit> = runCatchingCancellable {
        store.packs().firstOrNull { it.id == id }?.let { store.delete(it) }
        storeCall("delete the offline area's row") { dao.deleteById(id) }
    }

    /** The ids a download in this process is still downloading (for the tests). */
    internal fun inFlightIds(): Set<Long> = inFlight.toSet()
}

/** The first release's routes: none (RECORD -390, "Map tiles only"). Every area reads as not fetched. */
object NoRouteFolders : RegionRouteFolders {
    override suspend fun fetchFor(regionId: Long, region: Region): RegionRouteData = RegionRouteData.NotFetched

    override suspend fun status(regionId: Long): RegionRouteData = RegionRouteData.NotFetched

    override suspend fun delete(regionId: Long) = Unit

    override suspend fun cleanOrphans(keepIds: Set<Long>) = Unit
}
