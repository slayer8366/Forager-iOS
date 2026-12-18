package com.zynergylabs.forager.app.offline

import com.zynergylabs.forager.app.data.local.OfflineRegionDao
import com.zynergylabs.forager.app.data.local.OfflineRegionEntity
import com.zynergylabs.forager.app.data.repository.runCatchingCancellable
import com.zynergylabs.forager.app.data.routedata.RegionRouteFolders
import com.zynergylabs.forager.app.domain.DOWNLOAD_PAUSE_LIMIT_MS
import com.zynergylabs.forager.app.domain.DownloadErrorKind
import com.zynergylabs.forager.app.domain.DownloadPause
import com.zynergylabs.forager.app.domain.DownloadPauseDecision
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
import com.zynergylabs.forager.app.map.reconcileOfflineRegions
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
 * - the list comes from the store, reconciled with the rows (shared `reconcileOfflineRegions`), never deleting an area that
 *   is downloading in this process; delete removes the area, then the row.
 * The first release takes map tiles only (RECORD -390), so [routes] fetches nothing and no route step is reported.
 * Every failure is the shared IOException with a message and its cause; nothing here logs a URL.
 *
 * [styleUrl] is the style an area is downloaded against: the product passes P2's `tileServerUrl(TRAIL_STYLE_PATH)` (the
 * frame's style, branch app-offline-base) when P5 wires this in; the tests pass their loopback server's.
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
) : OfflineMapRepository {

    private fun stub(): Nothing = throw IOException("TEST-FIRST STUB")

    override suspend fun download(
        name: String,
        region: Region,
        onProgress: (downloaded: Int, total: Int) -> Unit,
    ): Result<OfflineRegionSummary> = runCatchingCancellable { stub() }

    override suspend fun listRegions(): Result<List<OfflineRegionSummary>> = runCatchingCancellable { stub() }

    override suspend fun deleteRegion(id: Long): Result<Unit> = runCatchingCancellable { stub() }

    /** The ids a download in this process is still downloading (for the tests). */
    internal fun inFlightIds(): Set<Long> = emptySet()
}

/** The first release's routes: none (RECORD -390, "Map tiles only"). Every area reads as not fetched. */
object NoRouteFolders : RegionRouteFolders {
    override suspend fun fetchFor(regionId: Long, region: Region): RegionRouteData = RegionRouteData.NotFetched

    override suspend fun status(regionId: Long): RegionRouteData = RegionRouteData.NotFetched

    override suspend fun delete(regionId: Long) = Unit

    override suspend fun cleanOrphans(keepIds: Set<Long>) = Unit
}
