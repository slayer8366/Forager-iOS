package com.zynergylabs.forager.app.offline

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.ComposeUIViewController
import com.zynergylabs.forager.app.data.ForagerRepositories
import com.zynergylabs.forager.app.domain.OfflineBudgetRead
import com.zynergylabs.forager.app.domain.OfflineMapRepository
import com.zynergylabs.forager.app.domain.OfflineRegionSummary
import com.zynergylabs.forager.app.domain.model.DistanceUnit
import com.zynergylabs.forager.app.domain.model.Region
import com.zynergylabs.forager.app.frame.frameColors
import com.zynergylabs.forager.app.map.TILE_SERVER_BASE
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import androidx.compose.runtime.mutableLongStateOf
import kotlin.concurrent.atomics.AtomicInt
import kotlin.concurrent.atomics.AtomicLong
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.concurrent.atomics.incrementAndFetch
import kotlin.time.TimeSource
import platform.Foundation.NSThread
import platform.Foundation.NSUUID
import platform.UIKit.UIApplication
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import org.maplibre.compose.resource.MapRequestInterceptor
import org.maplibre.compose.resource.MapResourceRequest
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask
import platform.UIKit.UIViewController

/*
 * P5's simulator harness (RECORD -390): the product picker ([IosOfflineMapsSlots]: OfflinePicker, OfflineDownloads, P3's
 * repository and store, IosDownloadConfirm), unchanged, on a test database of its own for each launch, in a debug binary with the argument
 * `offline-picker-test` only. The one test-only part is the map runtime's request interceptor: it sends what the product asks
 * of the tile server's placeholder base (P2) to the UI tests' loopback server (OFFLINE_TEST_BASE, from the environment; no
 * file names it), as P0 showed works for maps and pack downloads (RECORD -392). Phase `budget` lists three extra synthetic
 * areas at 0,0 so the budget is spent, and counts the downloads asked of the repository. A "Close picker"/"Open picker"
 * button takes the picker out of the composition and back. The probe carries the status, counts and the area total, the
 * repository's open and listings ([RepositoryTrace]) and the database's files at launch, never a URL or a path.
 */

const val OFFLINE_PICKER_TEST_ARGUMENT = "offline-picker-test"
const val OFFLINE_PICKER_PHASE_PREFIX = "offline-picker-phase="
const val OFFLINE_PICKER_PROBE_TAG = "offline.picker.probe"

/**
 * The UI tests' interceptor: the placeholder base to the loopback server, nothing else touched; counts what it rewrote, and
 * how many calls ran, how many on the main thread, and the total and longest time spent in them (app run 50508171648: a tap
 * lost while a download ran; if the main thread is the cause, this separates the test's own rewrite from the product's work).
 */
@OptIn(ExperimentalAtomicApi::class)
internal class LoopbackRewrite(private val base: String?) : MapRequestInterceptor {
    private val rewrittenCount = AtomicInt(0)
    private val calls = AtomicInt(0)
    private val onMain = AtomicInt(0)
    private val nanosTotal = AtomicLong(0L)
    private val nanosMax = AtomicLong(0L)
    val rewritten: Int get() = rewrittenCount.load()

    override fun rewriteUrl(request: MapResourceRequest): String? {
        val mark = TimeSource.Monotonic.markNow()
        try {
            if (base == null || !request.url.startsWith(TILE_SERVER_BASE)) return null
            rewrittenCount.incrementAndFetch()
            return base + request.url.removePrefix(TILE_SERVER_BASE)
        } finally {
            val nanos = mark.elapsedNow().inWholeNanoseconds
            calls.incrementAndFetch()
            if (NSThread.isMainThread) onMain.incrementAndFetch()
            nanosTotal.fetchAndAdd(nanos)
            while (true) {
                val max = nanosMax.load()
                if (nanos <= max || nanosMax.compareAndSet(max, nanos)) break
            }
        }
    }

    /** interceptCalls, interceptOnMain, interceptMsTotal, interceptMsMax, for the probe. */
    fun probeText(): String =
        "interceptCalls=${calls.load()};interceptOnMain=${onMain.load()};interceptMsTotal=${ms(nanosTotal.load())};interceptMsMax=${ms(nanosMax.load())}"

    private fun ms(nanos: Long): String = (nanos / 1_000L).let { "${it / 1000}.${(it % 1000).toString().padStart(3, '0')}" }
}

/** The repository with [extra] areas added to every listing and its downloads counted (phase `budget`). */
private class BudgetSpent(private val inner: OfflineMapRepository, private val extra: List<OfflineRegionSummary>) : OfflineMapRepository by inner {
    var downloads = 0

    override suspend fun listRegions(): Result<List<OfflineRegionSummary>> = inner.listRegions().map { it + extra }

    override suspend fun readForBudget(): Result<OfflineBudgetRead> = inner.readForBudget().map { it.copy(regions = it.regions + extra) }

    override suspend fun download(
        name: String,
        region: Region,
        onProgress: (downloaded: Int, total: Int) -> Unit,
        onRouteStep: () -> Unit,
        onPauseChanged: (paused: Boolean) -> Unit,
    ): Result<OfflineRegionSummary> {
        downloads++
        return inner.download(name, region, onProgress, onRouteStep, onPauseChanged)
    }
}

/**
 * What the probe says of the harness's repository (app run 50768258449: "downloads=-1" in phase budget, the wrapper never
 * made, the open's fate unknown): the open ([repoOpen]: notStarted, opening, opened, or failed with the exception's class and
 * message, any path in it replaced), and the listings ([listReads]: how many, and when the last began; [listResult]: how the
 * last ended), each at its ms since the harness started. Never a path or a URL.
 */
private class RepositoryTrace(private val started: TimeSource.Monotonic.ValueTimeMark) {
    var repoOpen = "notStarted"
    var listReads = 0
    var listAskedAtMs = -1L
    var listResult = "none"

    fun ms(): Long = started.elapsedNow().inWholeMilliseconds

    fun probeText(): String =
        "repoOpen=$repoOpen;listReads=$listReads@${listAskedAtMs}ms;listResult=$listResult"
}

/** A failure as the probe shows it: its class and message, any path replaced, no ';' (the probe's separator). */
private fun traced(e: Throwable): String =
    "${e::class.simpleName}:${(e.message ?: "").replace(Regex("/\\S*"), "<path>").replace(';', ',')}"

/** The repository with every listing counted and its result recorded ([RepositoryTrace]); nothing else changed. */
private class TracedListings(private val inner: OfflineMapRepository, private val trace: RepositoryTrace) : OfflineMapRepository by inner {
    override suspend fun listRegions(): Result<List<OfflineRegionSummary>> = tracedRead({ "ok:${it.size}" }) { inner.listRegions() }

    /** The budget's read (the picker's), traced as a listing: its regions counted, its kept tiles in the result. */
    override suspend fun readForBudget(): Result<OfflineBudgetRead> = tracedRead({ "ok:${it.regions.size}+kept${it.keptUnlistedTiles}" }) { inner.readForBudget() }

    private suspend fun <T> tracedRead(ok: (T) -> String, read: suspend () -> Result<T>): Result<T> {
        trace.listReads++
        trace.listAskedAtMs = trace.ms()
        val result = try {
            read()
        } catch (e: kotlinx.coroutines.CancellationException) {
            trace.listResult = "cancelled@${trace.ms()}ms"
            throw e
        } catch (e: Throwable) {
            trace.listResult = "threw:${traced(e)}@${trace.ms()}ms"
            throw e
        }
        trace.listResult = result.fold({ "${ok(it)}@${trace.ms()}ms" }, { "failed:${traced(it)}@${trace.ms()}ms" })
        return result
    }
}

/** Whether the database file and its two companions are on disk: "file:0,wal:0,shm:0" (1 where present). */
private fun databaseFilesText(path: String): String {
    val files = NSFileManager.defaultManager
    fun present(p: String) = if (files.fileExistsAtPath(p)) 1 else 0
    return "file:${present(path)},wal:${present("$path-wal")},shm:${present("$path-shm")}"
}

private fun syntheticArea(id: Long) = OfflineRegionSummary(
    id = -id, name = "Budget $id", region = Region(0.0, 0.0, OfflineMapRepository.MAX_RADIUS_KM), minZoom = 10.0, maxZoom = 15.0,
    tileCount = 0, sizeBytes = 0, createdAtEpochMillis = 0,
)

/** The harness's view controller when its argument is present in a debug binary, else null. */
@OptIn(kotlin.experimental.ExperimentalNativeApi::class)
fun offlinePickerTestViewController(arguments: List<String>): UIViewController? {
    if (OFFLINE_PICKER_TEST_ARGUMENT !in arguments || !kotlin.native.Platform.isDebugBinary) return null
    val phase = arguments.firstOrNull { it.startsWith(OFFLINE_PICKER_PHASE_PREFIX) }?.removePrefix(OFFLINE_PICKER_PHASE_PREFIX) ?: "picker"
    val base = (NSProcessInfo.processInfo.environment["OFFLINE_TEST_BASE"] as? String)?.takeIf { it.isNotBlank() }
    val rewrite = LoopbackRewrite(base)
    val trace = RepositoryTrace(TimeSource.Monotonic.markNow())
    // Each launch its own store file, so no tile a previous test stored makes a download instant (app run 50516714669).
    configureMapStore(rewrite, freshTestStorePath("OfflinePickerTest"))
    // And its own database (app run 50768258449: the one shared file, the previous test's app killed as this one began, was
    // the suspect when this launch's open never finished); its files' state before the open, for the probe.
    val databasePath = freshTestStorePath("OfflinePickerTest", "forager-test")
    val databaseAtLaunch = databaseFilesText(databasePath)
    var counted: BudgetSpent? = null
    val downloads = OfflineDownloads(
        repository = onceRepository {
            trace.repoOpen = "opening@${trace.ms()}ms"
            val repo = try {
                iosOfflineMapRepository(ForagerRepositories.open(databasePath).database.offlineRegionDao())
            } catch (e: kotlinx.coroutines.CancellationException) {
                trace.repoOpen = "cancelled@${trace.ms()}ms"
                throw e
            } catch (e: Throwable) {
                trace.repoOpen = "failed:${traced(e)}@${trace.ms()}ms"
                throw e
            }
            trace.repoOpen = "opened@${trace.ms()}ms"
            TracedListings(if (phase == "budget") BudgetSpent(repo, (1L..3L).map(::syntheticArea)).also { counted = it } else repo, trace)
        },
        scope = MainScope(),
        lastPick = object : LastPickStore {
            // The harness never opens on a stored pick: the owner's whole-world opening, then the test's own radius.
            override fun load(): Region? = null
            override fun save(region: Region) = Unit
        },
    )
    val slots = IosOfflineMapsSlots(downloads, position = { null }, unit = { DistanceUnit.KILOMETERS })
    // The app's own printed output never reaches the CI job's log (app run 50501539944): what a test should read goes in the probe.
    val launched = "phase=$phase;base=${if (base == null) "absent" else "present"};dbAtLaunch=$databaseAtLaunch"
    val repositoryText = { "${trace.probeText()};refreshRan=${downloads.refreshes};readError=${if (downloads.readError.value == null) 0 else 1}" }
    return ComposeUIViewController { Harness(slots, downloads, { counted?.downloads ?: -1 }, rewrite, launched, repositoryText) }
}

/**
 * The app's windows as UIKit has them, and whether the key window's root has a view controller presented and whether the app
 * ignores interaction: what decides where a touch goes after the confirmation closes (app run 50516714669). One entry per
 * window: class, key or not, hidden or not, level.
 */
@Suppress("DEPRECATION")
internal fun windowsText(): String {
    val app = UIApplication.sharedApplication
    val windows = app.connectedScenes.mapNotNull { it as? UIWindowScene }.flatMap { scene -> scene.windows.mapNotNull { it as? UIWindow } }
    val list = windows.joinToString(",") { w ->
        val cls = w.description?.substringBefore(':')?.removePrefix("<") ?: "?"
        "$cls/${if (w.isKeyWindow()) "key" else "-"}/${if (w.hidden) "hidden" else "shown"}/${w.windowLevel.toInt()}"
    }
    return "windows=[$list];presented=${if (presentedNow()) 1 else 0};ignoring=${if (app.isIgnoringInteractionEvents()) 1 else 0}"
}

/**
 * The window probe for the UI tests (debug only; started by the picker harness and by `journal-offline-real`): watches, every
 * 100 ms on the main thread, whether a view controller is presented over the root; at each close (presented 1 -> 0) it
 * records the windows every 100 ms for 2 s. [text] is its probe fields: presented, closes, afterClose (the last close's
 * samples, ';' written as '&').
 */
object WindowProbe {
    private var started = false
    private var presented = false
    private var closes = 0
    private var afterClose = "none"

    fun start() {
        if (started) return
        started = true
        MainScope().launch {
            var samples = mutableListOf<String>()
            var sampling = -1
            while (true) {
                delay(100)
                val now = presentedNow()
                if (presented && !now) {
                    closes++
                    samples = mutableListOf()
                    sampling = 0
                }
                presented = now
                if (sampling in 0..20) {
                    samples += "${sampling * 100}ms:${windowsText().replace(';', '&')}"
                    sampling++
                    afterClose = samples.joinToString("|")
                }
            }
        }
    }

    fun text(): String = "presented=${if (presented) 1 else 0};closes=$closes;afterClose=$afterClose"
}

/** Whether the key window's root view controller has a view controller presented (the confirmation, while it is up). */
@Suppress("DEPRECATION")
internal fun presentedNow(): Boolean = UIApplication.sharedApplication.keyWindow?.rootViewController?.presentedViewController != null

/** A file of its own for this launch, [prefix]-<UUID>.db under Application Support/[folder] (the UI tests only). */
@OptIn(ExperimentalForeignApi::class)
internal fun freshTestStorePath(folder: String, prefix: String = "store"): String {
    val dir = (NSSearchPathForDirectoriesInDomains(NSApplicationSupportDirectory, NSUserDomainMask, true).first() as String) + "/" + folder
    NSFileManager.defaultManager.createDirectoryAtPath(dir, withIntermediateDirectories = true, attributes = null, error = null)
    return "$dir/$prefix-${NSUUID().UUIDString}.db"
}

@Composable
private fun Harness(
    slots: IosOfflineMapsSlots,
    downloads: OfflineDownloads,
    downloadCalls: () -> Int,
    rewrite: LoopbackRewrite,
    launched: String,
    repositoryText: () -> String,
) {
    val colors = frameColors()
    // The main thread's heartbeat: a tick every 100 ms on it; the longest gap beyond the 100 ms is how long it was held.
    var mainGapMaxMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        var last = TimeSource.Monotonic.markNow()
        while (true) {
            delay(100)
            val gap = last.elapsedNow().inWholeMilliseconds - 100
            last = TimeSource.Monotonic.markNow()
            if (gap > mainGapMaxMs) mainGapMaxMs = gap
        }
    }
    // The window probe (WindowProbe), read on every recomposition; the heartbeat above recomposes nothing, so a tick does.
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        WindowProbe.start()
        while (true) {
            delay(250)
            tick++
        }
    }
    var ended by remember { mutableIntStateOf(0) }
    val status by downloads.status.collectAsState()
    val areas by downloads.areas.collectAsState()
    LaunchedEffect(Unit) { downloads.ended.collect { ended++ } }
    val statusName = when (val s = status) {
        PickerStatus.Idle -> "idle"
        PickerStatus.Succeeded -> "succeeded"
        is PickerStatus.Downloading -> "downloading"
        is PickerStatus.Failed -> "failed"
    }
    val probe = "status=$statusName;areas=${areas.size};ended=$ended;downloads=${downloadCalls()};rewritten=${rewrite.rewritten}" +
        ";$launched;${repositoryText()};mainGapMaxMs=$mainGapMaxMs;${rewrite.probeText()};${WindowProbe.text()};tick=$tick"
    Column(Modifier.fillMaxSize().background(colors.page)) {
        Box(Modifier.size(1.dp).semantics { contentDescription = probe }.testTag(OFFLINE_PICKER_PROBE_TAG))
        com.zynergylabs.forager.app.map.MapGuardProbe()
        // Below the safe area's top (app run 50524099243: the old Close/Open toggle sat at y 1 to 49 pt, under the status bar and
        // the Dynamic Island, safe top 62 pt, where the system keeps touches; it never took one in any run). The tests that
        // closed the picker moved to the real Journal (OfflineJournalUITests); the harness keeps the picker alone.
        Column(Modifier.windowInsetsPadding(WindowInsets.safeDrawing).verticalScroll(rememberScrollState())) { slots.Picker(Modifier) }
    }
}

/**
 * `journal-offline-real` (P5 end to end; with the frame's UI-test probe and the Journal's test mode, so a debug binary only):
 * the Journal's Offline maps part over the real repository on its own test database, with P5's picker.
 */
const val JOURNAL_OFFLINE_REAL_ARGUMENT = "journal-offline-real"

/** Whether this launch is the end-to-end test's: the argument, the frame's UI-test probe, a debug binary. */
@OptIn(kotlin.experimental.ExperimentalNativeApi::class)
fun journalOfflineRealRequested(arguments: List<String>): Boolean =
    JOURNAL_OFFLINE_REAL_ARGUMENT in arguments && "frame-ui-test" in arguments && kotlin.native.Platform.isDebugBinary

/** The interceptor for that launch, to the loopback server named by OFFLINE_TEST_BASE. */
fun journalOfflineRealRewrite(): MapRequestInterceptor =
    LoopbackRewrite((NSProcessInfo.processInfo.environment["OFFLINE_TEST_BASE"] as? String)?.takeIf { it.isNotBlank() })

/** That launch's own store file (no tile from an earlier test in it). */
fun journalOfflineRealStorePath(): String = freshTestStorePath("JournalOfflineTest")

/** The test database of that launch: Application Support/JournalOfflineTest/forager-test.db. */
@OptIn(ExperimentalForeignApi::class)
fun journalOfflineRealDatabasePath(): String {
    val folder = (NSSearchPathForDirectoriesInDomains(NSApplicationSupportDirectory, NSUserDomainMask, true).first() as String) + "/JournalOfflineTest"
    NSFileManager.defaultManager.createDirectoryAtPath(folder, withIntermediateDirectories = true, attributes = null, error = null)
    return "$folder/forager-test.db"
}

/**
 * P5's picker for that launch, over [repository] (the process's one, P4's): the product's IosOfflineMapsSlots and
 * OfflineDownloads, with no stored pick and no position, so it opens on the whole world as the owner ruled.
 */
fun journalOfflineRealSlots(repository: suspend () -> OfflineMapRepository): com.zynergylabs.forager.app.journal.OfflineMapsSlots =
    IosOfflineMapsSlots(
        downloads = OfflineDownloads(
            repository = repository,
            scope = MainScope(),
            lastPick = object : LastPickStore {
                override fun load(): Region? = null
                override fun save(region: Region) = Unit
            },
        ),
        position = { null },
        unit = { DistanceUnit.KILOMETERS },
    )

/**
 * `journal-offline-unreadable` (with `journal-offline-real`; the owner, 2026-12-22, "Show it so it can be deleted"): the
 * process repository with one stand-in area of unknown size, named by nothing, until it is deleted. Its read names it as
 * the real repository names a silent pack; the budget's read fails while it is there, as the real one does; its delete
 * (through the Journal's written delete) takes it away. Everything else is the real repository's. Debug builds only.
 */
const val JOURNAL_OFFLINE_UNREADABLE_ARGUMENT = "journal-offline-unreadable"

/** The stand-in's id: negative, never a store's. */
const val UNREADABLE_STAND_IN_ID = -7L

/** Whether this launch asks for the stand-in. */
fun journalOfflineUnreadableRequested(arguments: List<String>): Boolean =
    JOURNAL_OFFLINE_UNREADABLE_ARGUMENT in arguments && journalOfflineRealRequested(arguments)

/** The stand-in, one per launch: [over] wraps the process repository once and returns that wrapper every time. */
class UnreadableStandIn {
    private var deleted = false
    private var wrapped: OfflineMapRepository? = null

    fun over(inner: OfflineMapRepository): OfflineMapRepository = wrapped ?: Wrapper(inner).also { wrapped = it }

    private inner class Wrapper(private val inner: OfflineMapRepository) : OfflineMapRepository by inner, OfflineAreasReader {
        override suspend fun readAreas(): Result<OfflineAreasRead> {
            val read = (inner as? OfflineAreasReader)?.readAreas() ?: inner.readForBudget().map { OfflineAreasRead(it.regions, it.keptUnlistedTiles, emptyList()) }
            return read.map { if (deleted) it else it.copy(unreadable = listOf(UnreadableArea(UNREADABLE_STAND_IN_ID, null, silent = true)) + it.unreadable) }
        }

        override suspend fun readForBudget(): Result<OfflineBudgetRead> =
            if (deleted) inner.readForBudget() else Result.failure(com.zynergylabs.forager.app.map.IOException("UI test: a stand-in area of unknown size"))

        override suspend fun deleteRegion(id: Long): Result<Unit> =
            if (id == UNREADABLE_STAND_IN_ID) Result.success(Unit).also { deleted = true } else inner.deleteRegion(id)
    }
}
