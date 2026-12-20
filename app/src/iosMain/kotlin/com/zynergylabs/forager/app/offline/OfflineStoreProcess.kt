package com.zynergylabs.forager.app.offline

import com.zynergylabs.forager.app.data.excludeFromBackup
import com.zynergylabs.forager.app.data.local.OfflineRegionDao
import com.zynergylabs.forager.app.frame.nowEpochMillis
import com.zynergylabs.forager.app.map.TRAIL_STYLE_PATH
import com.zynergylabs.forager.app.map.guardedMapRequests
import com.zynergylabs.forager.app.map.iosAppUserAgent
import com.zynergylabs.forager.app.map.mapGuardBases
import com.zynergylabs.forager.app.map.mapRequestsWithUserAgent
import com.zynergylabs.forager.app.map.tileServerUrl
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.io.files.Path
import org.maplibre.compose.map.DefaultMapRuntime
import org.maplibre.compose.offline.offlineStorage
import org.maplibre.compose.resource.MapRequestInterceptor
import org.maplibre.compose.util.ExperimentalMaplibreComposeApi
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationDidBecomeActiveNotification
import platform.UIKit.UIApplicationDidEnterBackgroundNotification
import platform.UIKit.UIApplicationState
import platform.UIKit.UIScreen

/*
 * P3 (RECORD -390, -392): the process's map store and what the adapter needs from iOS. The store is MapLibre's own
 * database, in Application Support (the planner's Q8: Caches can be purged by iOS), excluded from backup as Android's is
 * from every backup; the map runtime is configured once, before the first map, so the frame's map and the offline areas share
 * one store (an area draws because its resources are in the store the map reads, RECORD -392).
 */

/** The store's folder under Application Support, and its file. */
const val MAP_STORE_FOLDER = "MapStore"
const val MAP_STORE_FILE = "maplibre-offline.db"

private var configured = false

/** The launches the guard watches (P6b): the frame's UI-test probe and the two harnesses. */
internal val MAP_GUARD_TEST_ARGUMENTS = setOf("frame-ui-test", OFFLINE_STORE_TEST_ARGUMENT, OFFLINE_PICKER_TEST_ARGUMENT)

/** Application Support/MapStore/maplibre-offline.db. */
fun mapStorePath(): String = applicationSupportFolder() + "/" + MAP_STORE_FOLDER + "/" + MAP_STORE_FILE

/**
 * Configures the process's default map runtime with the store under Application Support, once, before any map exists.
 * [interceptor] and a [storePath] of their own are the UI tests' only (the product passes neither); every request carries the
 * app's User-Agent either way (P6b). A second call does nothing.
 */
@OptIn(ExperimentalMaplibreComposeApi::class, ExperimentalForeignApi::class)
fun configureMapStore(interceptor: MapRequestInterceptor? = null, storePath: String = mapStorePath()) {
    if (configured) return
    configured = true
    val folder = storePath.substringBeforeLast('/')
    NSFileManager.defaultManager.createDirectoryAtPath(folder, withIntermediateDirectories = true, attributes = null, error = null)
    try {
        excludeFromBackup(folder)
    } catch (e: IllegalStateException) {
        println("MAP STORE: could not exclude its folder from backup: ${e.message}")
    }
    DefaultMapRuntime.configure {
        cacheFile = Path(storePath)
        // P6b (the owner, 2026-12-20: "Same as Android (Recommended)"): every map request carries the app's User-Agent; a
        // UI test's [interceptor] keeps its rewrite under it.
        requestInterceptor = guardedMapRequests(
            mapRequestsWithUserAgent(interceptor, iosAppUserAgent()),
            // P6b, the guard: under a test launch, no map request reaches an outside host.
            mapGuardBases(NSProcessInfo.processInfo.arguments.map { it.toString() }, MAP_GUARD_TEST_ARGUMENTS),
        )
    }
}

/** Whether the app is in front, from UIKit's notifications; the download pauses while it is not (-390). Main thread. */
object IosForeground {
    private val state = MutableStateFlow(UIApplication.sharedApplication.applicationState != UIApplicationState.UIApplicationStateBackground)
    val inFront: StateFlow<Boolean> = state.asStateFlow()

    init {
        val center = NSNotificationCenter.defaultCenter
        center.addObserverForName(UIApplicationDidEnterBackgroundNotification, null, NSOperationQueue.mainQueue) { _ -> state.value = false }
        center.addObserverForName(UIApplicationDidBecomeActiveNotification, null, NSOperationQueue.mainQueue) { _ -> state.value = true }
    }
}

/**
 * The style every product download is built against (P3 meets P2, RECORD -394): Trail Map v4 on the tile server, its
 * address joined at run time from P2's generated base (map/TileServer.kt), so the binary gains no URL-shaped string: the
 * base and the path are its strings already. The same URL P6's frame loads ([frameBaseStyle]'s server style), as Android
 * downloads and draws its offline areas in one style URL (`TrailStyle.kt` `offlineDownloadStyleUrl`).
 */
internal val productStyleUrl: () -> String = { tileServerUrl(TRAIL_STYLE_PATH) }

/** The adapter over the process's store and [dao]; [styleUrl] as [IosOfflineMapRepository] says (the product's by default). Main thread. */
fun iosOfflineMapRepository(dao: OfflineRegionDao, styleUrl: () -> String = productStyleUrl): IosOfflineMapRepository =
    IosOfflineMapRepository(
        store = MapLibrePackStore({ DefaultMapRuntime.instance.offlineStorage }, UIScreen.mainScreen.scale.toFloat(), MainScope()),
        dao = dao,
        styleUrl = styleUrl,
        foreground = IosForeground.inFront,
        nowMs = ::nowEpochMillis,
        warn = { println("OFFLINE MAPS: $it") },
    )

@OptIn(ExperimentalForeignApi::class)
private fun applicationSupportFolder(): String =
    NSSearchPathForDirectoriesInDomains(NSApplicationSupportDirectory, NSUserDomainMask, true).first() as String
