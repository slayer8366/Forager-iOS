package com.zynergylabs.forager.app.offline

import com.zynergylabs.forager.app.domain.model.GeoBoundingBox
import com.zynergylabs.forager.app.map.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.CoroutineScope
import org.maplibre.compose.offline.DownloadProgress
import org.maplibre.compose.offline.DownloadStatus
import org.maplibre.compose.offline.OfflinePack
import org.maplibre.compose.offline.OfflinePackDefinition
import org.maplibre.compose.offline.OfflineStorage
import org.maplibre.compose.offline.OfflineStorageState
import org.maplibre.compose.resource.MapResourceError
import org.maplibre.spatialk.geojson.BoundingBox

/*
 * P3 (RECORD -390): the store of downloaded areas, as the iPhone adapter ([IosOfflineMapRepository]) sees it. One small
 * interface so the adapter's rules (Android's, `MapLibreOfflineMapRepository.kt`) are tested on a fake, and one
 * implementation over MapLibre Compose 0.20.0's `offlineStorage` (P0, RECORD -392). Every failure of the store comes out as
 * the shared IOException with a message and its cause (Forager RECORD -2328's rule); a URL is never in a message.
 */

/** One area's download as the store reports it: MapLibre Compose 0.20.0's DownloadProgress, every variant it has. */
sealed interface PackProgress {
    /** MapLibre has not said yet (each pack starts so, after creation and after a relaunch). */
    data object NotReported : PackProgress

    data class Healthy(
        val completedResources: Long,
        val requiredResources: Long,
        val completedTiles: Long,
        val completedBytes: Long,
        val complete: Boolean,
        val downloading: Boolean,
    ) : PackProgress

    /** [pausable]: a connection or server error, which MapLibre retries itself (Android's `downloadErrorKind`). */
    data class Error(val pausable: Boolean, val reason: String) : PackProgress

    data class TileLimit(val limit: Long) : PackProgress

    /** A variant this version does not name (a later library's `Deleted`, say): never taken for completion. */
    data class Other(val what: String) : PackProgress
}

/** One area in the store. */
interface StoredPack {
    /** MapLibre's region id ([regionIdOf] for the real store). */
    val id: Long
    val styleUrl: String
    val metadata: ByteArray?
    val progress: StateFlow<PackProgress>
}

/** The store of areas. Every member may throw the shared [IOException]; none returns a partial answer as a whole one. */
interface PackStore {
    /** Every area in the store, once the store is open. */
    suspend fun packs(): List<StoredPack>

    /** A new area, created paused (MapLibre Compose's `create`): nothing downloads until [resume]. */
    suspend fun create(styleUrl: String, bounds: GeoBoundingBox, minZoom: Double, maxZoom: Double, metadata: ByteArray): StoredPack

    fun resume(pack: StoredPack)

    fun pause(pack: StoredPack)

    suspend fun delete(pack: StoredPack)

    suspend fun setMetadata(pack: StoredPack, metadata: ByteArray)
}

/** The real store: MapLibre Compose 0.20.0's [OfflineStorage] (the runtime's cacheFile, under Application Support). */
internal class MapLibrePackStore(
    private val storage: () -> OfflineStorage,
    private val pixelRatio: Float,
    private val scope: CoroutineScope,
) : PackStore {
    private class Pack(val pack: OfflinePack, override val id: Long, override val progress: StateFlow<PackProgress>) : StoredPack {
        override val styleUrl: String get() = pack.definition.styleUrl
        override val metadata: ByteArray? get() = pack.metadata.value
    }

    private val known = mutableMapOf<Long, Pack>()

    private fun wrap(pack: OfflinePack): Pack {
        val id = regionIdOf(pack)
        return known.getOrPut(id) {
            Pack(pack, id, pack.downloadProgress.map(::progressOf).stateIn(scope, SharingStarted.Eagerly, progressOf(pack.downloadProgress.value)))
        }
    }

    private fun real(pack: StoredPack): OfflinePack =
        (pack as? Pack)?.pack ?: throw IOException("not an area of this store (id ${pack.id})")

    override suspend fun packs(): List<StoredPack> = storeCall("read the offline areas") {
        when (val state = storage().state.first { it !is OfflineStorageState.Loading }) {
            is OfflineStorageState.Ready -> state.packs.map(::wrap)
            is OfflineStorageState.Failed -> throw IOException("the offline store did not open", state.cause)
            else -> throw IOException("the offline store is in a state this version does not name")
        }
    }

    override suspend fun create(
        styleUrl: String,
        bounds: GeoBoundingBox,
        minZoom: Double,
        maxZoom: Double,
        metadata: ByteArray,
    ): StoredPack = storeCall("create an offline area") {
        val definition = OfflinePackDefinition.TilePyramid(
            styleUrl = styleUrl,
            bounds = BoundingBox(west = bounds.west, south = bounds.south, east = bounds.east, north = bounds.north),
            pixelRatio = pixelRatio,
            minZoom = minZoom,
            maxZoom = maxZoom,
        )
        wrap(storage().create(definition, metadata))
    }

    override fun resume(pack: StoredPack) = storeCallNow("resume an offline area") { storage().resume(real(pack)) }

    override fun pause(pack: StoredPack) = storeCallNow("pause an offline area") { storage().pause(real(pack)) }

    override suspend fun delete(pack: StoredPack) = storeCall("delete an offline area") {
        storage().delete(real(pack))
        known.remove(pack.id)
        Unit
    }

    override suspend fun setMetadata(pack: StoredPack, metadata: ByteArray) =
        storeCall("write an offline area's metadata") { real(pack).setMetadata(metadata) }
}

/** MapLibre Compose 0.20.0's progress as [PackProgress]; a variant it does not name is [PackProgress.Other]. */
internal fun progressOf(progress: DownloadProgress): PackProgress = when (progress) {
    DownloadProgress.NotReported -> PackProgress.NotReported
    is DownloadProgress.Healthy -> PackProgress.Healthy(
        completedResources = progress.completedResourceCount,
        requiredResources = progress.requiredResourceCount,
        completedTiles = progress.completedTileCount,
        completedBytes = progress.completedResourceBytes,
        complete = progress.status == DownloadStatus.Complete,
        downloading = progress.status == DownloadStatus.Downloading,
    )
    is DownloadProgress.Error -> PackProgress.Error(
        pausable = progress.reason == MapResourceError.Connection || progress.reason == MapResourceError.Server,
        reason = progress.reason.value,
    )
    is DownloadProgress.TileLimitExceeded -> PackProgress.TileLimit(progress.limit)
    else -> PackProgress.Other(progress::class.simpleName ?: "unnamed")
}

/** Runs one store call; any failure but cancellation comes out as the shared IOException, "Couldn't <what>", with its cause. */
internal suspend fun <T> storeCall(what: String, block: suspend () -> T): T = try {
    block()
} catch (e: CancellationException) {
    throw e
} catch (e: IOException) {
    throw e
} catch (e: Exception) {
    throw IOException("Couldn't $what.", e)
}

private fun storeCallNow(what: String, block: () -> Unit) = try {
    block()
} catch (e: IOException) {
    throw e
} catch (e: Exception) {
    throw IOException("Couldn't $what.", e)
}
