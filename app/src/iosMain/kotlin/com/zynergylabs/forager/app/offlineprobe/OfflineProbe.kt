package com.zynergylabs.forager.app.offlineprobe

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.ComposeUIViewController
import kotlin.concurrent.atomics.AtomicInt
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.concurrent.atomics.incrementAndFetch
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeout
import kotlinx.io.files.Path
import org.maplibre.compose.camera.CameraUpdate
import org.maplibre.compose.map.DefaultMapRuntime
import org.maplibre.compose.map.MapEvent
import org.maplibre.compose.map.MaplibreMap
import org.maplibre.compose.map.StyleLoadState
import org.maplibre.compose.map.rememberMapState
import org.maplibre.compose.offline.DownloadProgress
import org.maplibre.compose.offline.DownloadStatus
import org.maplibre.compose.offline.OfflinePack
import org.maplibre.compose.offline.OfflinePackDefinition
import org.maplibre.compose.offline.OfflineStorageState
import org.maplibre.compose.offline.offlineStorage
import org.maplibre.compose.resource.MapRequestInterceptor
import org.maplibre.compose.resource.MapResourceKind
import org.maplibre.compose.resource.MapResourceRequest
import org.maplibre.compose.style.BaseStyle
import org.maplibre.compose.util.ExperimentalMaplibreComposeApi
import org.maplibre.spatialk.geojson.BoundingBox
import org.maplibre.spatialk.geojson.Position
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileSize
import platform.Foundation.NSNumber
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask
import platform.UIKit.UIViewController

/*
 * P0, the offline maps probe (plan A3; the pre-build notes/ios-prebuild/2026-12-17-offline-maps.md, section 5). An evidence
 * branch, never merged: it acts only with the argument `offline-probe` in a debug binary (Kotlin/Native's own flag, as the
 * frame's test arguments), and nothing in the product path calls it.
 *
 * What it answers, on the simulator: whether a TilePyramid pack downloads; whether rewriteUrl reaches a pack's downloads;
 * whether OfflinePack exposes an id; where the store is with cacheFile under Application Support; the error with the server
 * down; whether the map draws a pack's tiles after a relaunch with the server stopped; list and delete, with the store's bytes
 * before and after.
 *
 * The loopback server's address comes only from the environment (OFFLINE_PROBE_BASE, set by the UI test from the CI step's
 * TEST_RUNNER_OFFLINE_PROBE_BASE); nothing here names it. Every line printed carries counts and states, never a URL.
 */

/** The launch argument that shows the probe instead of the frame. */
const val OFFLINE_PROBE_ARGUMENT = "offline-probe"

/** `offline-probe-phase=download|list|draw|delete`. */
const val OFFLINE_PROBE_PHASE_PREFIX = "offline-probe-phase="

/** `offline-probe-draw=placeholder|direct|wrong`: which style the draw phase loads. */
const val OFFLINE_PROBE_DRAW_PREFIX = "offline-probe-draw="

/** The environment variable carrying the loopback server's base (scheme, host and port), from the CI step. */
const val OFFLINE_PROBE_BASE_VARIABLE = "OFFLINE_PROBE_BASE"

/** Every line the probe prints starts with this; the UI test also reads the same text from [OFFLINE_PROBE_TAG]. */
const val OFFLINE_PROBE_LINE = "OFFLINE-PROBE"
const val OFFLINE_PROBE_TAG = "offline.probe"

/** The placeholder base the pre-build proposes (section 4.2): a reserved name that never resolves. */
const val PROBE_PLACEHOLDER_BASE = "https://tiles.invalid"

/** The store's place under Application Support (Q8's option a), and the library's default file in Caches. */
private const val PROBE_STORE_FOLDER = "OfflineProbe"
private const val PROBE_STORE_FILE = "maplibre-offline.db"
private const val LIBRARY_DEFAULT_FILE = "maplibre-cache.db"

/** The synthetic area: a small box around 0,0 (the owner's test point, RECORD -331), z10 to z12. */
private val PROBE_BOUNDS = BoundingBox(west = -0.02, south = -0.02, east = 0.02, north = 0.02)
private const val PROBE_MIN_ZOOM = 10.0
private const val PROBE_MAX_ZOOM = 12.0

/** An area the server never served, for the error with the server down. */
private val UNSERVED_BOUNDS = BoundingBox(west = 0.3, south = 0.3, east = 0.32, north = 0.32)

private const val DIRECT_STYLE_PATH = "/direct/style.json"
private const val PLACEHOLDER_STYLE_PATH = "/placeholder/style.json"
private const val WRONG_STYLE_PATH = "/direct/style-wrong.json"

/** Counts what the runtime's interceptor saw and rewrote, by resource kind. Counts only, never a URL. */
@OptIn(ExperimentalAtomicApi::class)
internal class ProbeInterceptor(private val base: String?) : MapRequestInterceptor {
    private val seen = AtomicInt(0)
    private val rewritten = AtomicInt(0)
    private val rewrittenStyle = AtomicInt(0)
    private val rewrittenSource = AtomicInt(0)
    private val rewrittenTile = AtomicInt(0)

    override fun rewriteUrl(request: MapResourceRequest): String? {
        seen.incrementAndFetch()
        if (base == null || !request.url.startsWith(PROBE_PLACEHOLDER_BASE)) return null
        rewritten.incrementAndFetch()
        when (request.kind) {
            MapResourceKind.Style -> rewrittenStyle.incrementAndFetch()
            MapResourceKind.Source -> rewrittenSource.incrementAndFetch()
            MapResourceKind.Tile -> rewrittenTile.incrementAndFetch()
            else -> {}
        }
        return base + request.url.removePrefix(PROBE_PLACEHOLDER_BASE)
    }

    fun line(): String =
        "seen=${seen.load()} rewritten=${rewritten.load()} style=${rewrittenStyle.load()} " +
            "source=${rewrittenSource.load()} tile=${rewrittenTile.load()}"
}

private class ProbeRun(val arguments: List<String>) {
    val base: String? = (NSProcessInfo.processInfo.environment[OFFLINE_PROBE_BASE_VARIABLE] as? String)?.takeIf { it.isNotBlank() }
    val phase: String = arguments.firstOrNull { it.startsWith(OFFLINE_PROBE_PHASE_PREFIX) }?.removePrefix(OFFLINE_PROBE_PHASE_PREFIX) ?: "none"
    val draw: String = arguments.firstOrNull { it.startsWith(OFFLINE_PROBE_DRAW_PREFIX) }?.removePrefix(OFFLINE_PROBE_DRAW_PREFIX) ?: "direct"
    val interceptor = ProbeInterceptor(base)
    val storePath: String = applicationSupport() + "/" + PROBE_STORE_FOLDER + "/" + PROBE_STORE_FILE
    val lines = mutableListOf<String>()

    fun say(line: String) {
        lines += line
        println("$OFFLINE_PROBE_LINE $line")
    }
}

/**
 * The probe's view controller when its argument is present in a debug binary, else null. Called first by
 * `MainViewController()`; configures the process's default map runtime before any map exists.
 */
@OptIn(kotlin.experimental.ExperimentalNativeApi::class, ExperimentalMaplibreComposeApi::class, ExperimentalForeignApi::class)
fun offlineProbeViewController(arguments: List<String>): UIViewController? {
    if (OFFLINE_PROBE_ARGUMENT !in arguments || !kotlin.native.Platform.isDebugBinary) return null
    val run = ProbeRun(arguments)
    NSFileManager.defaultManager.createDirectoryAtPath(
        run.storePath.substringBeforeLast('/'), withIntermediateDirectories = true, attributes = null, error = null,
    )
    DefaultMapRuntime.configure {
        cacheFile = Path(run.storePath)
        requestInterceptor = run.interceptor
    }
    run.say("launched phase=${run.phase} draw=${run.draw} base=${if (run.base == null) "absent" else "present"}")
    return ComposeUIViewController { ProbeScreen(run) }
}

@Composable
private fun ProbeScreen(run: ProbeRun) {
    var text by remember { mutableStateOf("running") }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        if (run.phase == "draw") ProbeMap(run) { text = run.lines.joinToString(";") }
        Box(Modifier.size(1.dp).semantics { contentDescription = text }.testTag(OFFLINE_PROBE_TAG))
        BasicText(if (run.phase == "draw") "" else text.take(200))
    }
    if (run.phase != "draw") {
        LaunchedEffect(Unit) {
            try {
                when (run.phase) {
                    "download" -> download(run)
                    "list" -> list(run)
                    "delete" -> delete(run)
                    else -> run.say("FAIL unknown phase")
                }
            } catch (e: Exception) {
                run.say("FAIL exception=${e::class.simpleName}")
            }
            run.say("done")
            text = run.lines.joinToString(";")
        }
    }
}

private suspend fun ready(run: ProbeRun): Set<OfflinePack> {
    val storage = DefaultMapRuntime.instance.offlineStorage
    val state = withTimeout(60_000) { storage.state.first { it !is OfflineStorageState.Loading } }
    return when (state) {
        is OfflineStorageState.Ready -> state.packs.also { run.say("store state=ready packs=${it.size}") }
        is OfflineStorageState.Failed -> emptySet<OfflinePack>().also { run.say("store state=failed cause=${state.cause::class.simpleName}") }
        else -> emptySet<OfflinePack>().also { run.say("store state=other") }
    }
}

/** Where the store is: the cacheFile under Application Support, and whether the library's Caches default was made too. */
private fun storeLine(run: ProbeRun, label: String) {
    val caches = cachesFolder() + "/" + LIBRARY_DEFAULT_FILE
    run.say(
        "store-file $label appsupport.exists=${exists(run.storePath)} appsupport.bytes=${bytes(run.storePath)} " +
            "wal.bytes=${bytes(run.storePath + "-wal")} caches-default.exists=${exists(caches)}",
    )
}

/** The pack's id: not a public member in 0.20.0 (`internal val regionId`); read from toString's `regionId=` only. */
private fun idOf(pack: OfflinePack): String =
    Regex("regionId=(-?[0-9]+)").find(pack.toString())?.groupValues?.get(1) ?: "none"

private fun nameOf(pack: OfflinePack): String = pack.metadata.value?.decodeToString() ?: "(no metadata)"

private fun progressLine(p: DownloadProgress): String = when (p) {
    is DownloadProgress.Healthy ->
        "healthy status=${statusName(p.status)} resources=${p.completedResourceCount}/${p.requiredResourceCount} " +
            "precise=${p.isRequiredResourceCountPrecise} tiles=${p.completedTileCount} resource.bytes=${p.completedResourceBytes} " +
            "tile.bytes=${p.completedTileBytes}"
    is DownloadProgress.Error -> "error reason=${p.reason} message.length=${p.message.length}"
    is DownloadProgress.TileLimitExceeded -> "tile-limit limit=${p.limit}"
    DownloadProgress.NotReported -> "not-reported"
    else -> "other"
}

private fun statusName(s: DownloadStatus): String = when (s) {
    DownloadStatus.Complete -> "complete"
    DownloadStatus.Downloading -> "downloading"
    DownloadStatus.Paused -> "paused"
    else -> "unrecognized"
}

private fun finished(p: DownloadProgress) =
    (p is DownloadProgress.Healthy && p.status == DownloadStatus.Complete) || p is DownloadProgress.Error ||
        p is DownloadProgress.TileLimitExceeded

/** Creates, resumes and waits for one pack: the first Complete, Error or tile-limit, or the timeout. */
private suspend fun downloadOne(run: ProbeRun, name: String, styleUrl: String, bounds: BoundingBox, timeoutMs: Long): OfflinePack {
    val storage = DefaultMapRuntime.instance.offlineStorage
    val pack = storage.create(
        OfflinePackDefinition.TilePyramid(styleUrl, bounds, pixelRatio = 2f, minZoom = PROBE_MIN_ZOOM, maxZoom = PROBE_MAX_ZOOM),
        name.encodeToByteArray(),
    )
    run.say("pack $name created id.public=no id.toString=${idOf(pack)} first=${progressLine(pack.downloadProgress.value)}")
    storage.resume(pack)
    val end = try {
        withTimeout(timeoutMs) { pack.downloadProgress.first { finished(it) } }
    } catch (e: TimeoutCancellationException) {
        null
    }
    run.say("pack $name ${if (end == null) "timeout after ${timeoutMs / 1000} s last=${progressLine(pack.downloadProgress.value)}" else "end ${progressLine(end)}"}")
    run.say("interceptor after $name ${run.interceptor.line()}")
    return pack
}

/** Phase 1, server up: the direct pack (loopback URLs), then the placeholder pack (only reachable through rewriteUrl). */
private suspend fun download(run: ProbeRun) {
    if (run.base == null) {
        run.say("FAIL no base in the environment")
        return
    }
    val before = ready(run)
    storeLine(run, "before")
    run.say("interceptor before ${run.interceptor.line()} packs.before=${before.size}")
    downloadOne(run, "probe-direct", run.base + DIRECT_STYLE_PATH, PROBE_BOUNDS, 180_000)
    downloadOne(run, "probe-placeholder", PROBE_PLACEHOLDER_BASE + PLACEHOLDER_STYLE_PATH, PROBE_BOUNDS, 180_000)
    listPacks(run)
    storeLine(run, "after-download")
}

private fun listPacks(run: ProbeRun) {
    val state = DefaultMapRuntime.instance.offlineStorage.state.value
    val packs = (state as? OfflineStorageState.Ready)?.packs.orEmpty()
    run.say("list packs=${packs.size}")
    packs.sortedBy { idOf(it) }.forEach { run.say("list pack ${nameOf(it)} id=${idOf(it)} ${progressLine(it.downloadProgress.value)}") }
}

/** Phase 2, server stopped, after a relaunch: what the store lists, then a new pack over an unserved area for the error. */
private suspend fun list(run: ProbeRun) {
    ready(run)
    storeLine(run, "after-relaunch")
    // Progress is reported by MapLibre after the store opens; give it a moment, then list.
    kotlinx.coroutines.delay(3_000)
    listPacks(run)
    if (run.base == null) {
        run.say("FAIL no base in the environment")
        return
    }
    val pack = downloadOne(run, "probe-unserved", run.base + DIRECT_STYLE_PATH, UNSERVED_BOUNDS, 90_000)
    DefaultMapRuntime.instance.offlineStorage.pause(pack)
}

/** Phase 4, server stopped: delete every pack, with the store's bytes and the pack count before and after. */
private suspend fun delete(run: ProbeRun) {
    val packs = ready(run)
    storeLine(run, "before-delete")
    var deleted = 0
    packs.forEach {
        DefaultMapRuntime.instance.offlineStorage.delete(it)
        deleted++
    }
    run.say("deleted=$deleted")
    kotlinx.coroutines.delay(2_000)
    listPacks(run)
    storeLine(run, "after-delete")
}

/** Phase 3, server stopped, after a relaunch: the map at 0,0 z11 on the chosen style; the UI test counts its pixels. */
@Composable
private fun ProbeMap(run: ProbeRun, onLine: () -> Unit) {
    val styleUrl = when (run.draw) {
        "placeholder" -> PROBE_PLACEHOLDER_BASE + PLACEHOLDER_STYLE_PATH
        "wrong" -> (run.base ?: PROBE_PLACEHOLDER_BASE) + WRONG_STYLE_PATH
        else -> (run.base ?: PROBE_PLACEHOLDER_BASE) + DIRECT_STYLE_PATH
    }
    val state = rememberMapState(baseStyle = BaseStyle.Uri(styleUrl))
    LaunchedEffect(state) {
        var said = false
        state.events.collect { event ->
            when (event) {
                is MapEvent.StyleLoadFailed -> { run.say("draw style=failed"); onLine() }
                MapEvent.StyleLoaded -> {
                    run.say("draw style=loaded")
                    state.animateCamera(CameraUpdate(center = Position(longitude = 0.0, latitude = 0.0), zoom = 11.0))
                    onLine()
                }
                MapEvent.Idle -> if (!said) {
                    said = true
                    run.say("draw idle ${run.interceptor.line()}")
                    run.say("done")
                    onLine()
                }
                else -> {}
            }
        }
    }
    LaunchedEffect(state) {
        // A style that never loads leaves no Idle: say so after a minute, so the test has a line to read.
        kotlinx.coroutines.delay(60_000)
        if (run.lines.none { it == "done" }) {
            val load = state.style.loadState
            run.say("draw no-idle load=${if (load is StyleLoadState.Ready) "ready" else if (load is StyleLoadState.Failed) "failed" else "other"}")
            run.say("done")
            onLine()
        }
    }
    MaplibreMap(modifier = Modifier.fillMaxSize(), state = state, overlay = {})
}

@OptIn(ExperimentalForeignApi::class)
private fun bytes(path: String): Long {
    val attributes = NSFileManager.defaultManager.attributesOfItemAtPath(path, error = null) ?: return -1
    return (attributes[NSFileSize] as? NSNumber)?.longLongValue ?: -1
}

private fun exists(path: String): Boolean = NSFileManager.defaultManager.fileExistsAtPath(path)

private fun applicationSupport(): String =
    NSSearchPathForDirectoriesInDomains(NSApplicationSupportDirectory, NSUserDomainMask, true).first() as String

private fun cachesFolder(): String =
    NSSearchPathForDirectoriesInDomains(NSCachesDirectory, NSUserDomainMask, true).first() as String
