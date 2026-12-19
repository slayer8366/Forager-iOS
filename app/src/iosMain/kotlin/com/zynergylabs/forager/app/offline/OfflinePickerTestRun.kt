package com.zynergylabs.forager.app.offline

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import com.zynergylabs.forager.app.domain.OfflineMapRepository
import com.zynergylabs.forager.app.domain.OfflineRegionSummary
import com.zynergylabs.forager.app.domain.model.DistanceUnit
import com.zynergylabs.forager.app.domain.model.Region
import com.zynergylabs.forager.app.frame.frameColors
import com.zynergylabs.forager.app.map.TILE_SERVER_BASE
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.MainScope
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
 * repository and store, IosDownloadConfirm), unchanged, on its own test database, in a debug binary with the argument
 * `offline-picker-test` only. The one test-only part is the map runtime's request interceptor: it sends what the product asks
 * of the tile server's placeholder base (P2) to the UI tests' loopback server (OFFLINE_TEST_BASE, from the environment; no
 * file names it), as P0 showed works for maps and pack downloads (RECORD -392). Phase `budget` lists three extra synthetic
 * areas at 0,0 so the budget is spent, and counts the downloads asked of the repository. A "Close picker"/"Open picker"
 * button takes the picker out of the composition and back. The probe carries the status, counts and the area total, never a
 * URL.
 */

const val OFFLINE_PICKER_TEST_ARGUMENT = "offline-picker-test"
const val OFFLINE_PICKER_PHASE_PREFIX = "offline-picker-phase="
const val OFFLINE_PICKER_PROBE_TAG = "offline.picker.probe"
const val OFFLINE_PICKER_TOGGLE_TAG = "offline.picker.toggle"

/** The UI tests' interceptor: the placeholder base to the loopback server, nothing else touched; counts what it rewrote. */
internal class LoopbackRewrite(private val base: String?) : MapRequestInterceptor {
    var rewritten = 0

    override fun rewriteUrl(request: MapResourceRequest): String? {
        if (base == null || !request.url.startsWith(TILE_SERVER_BASE)) return null
        rewritten++
        return base + request.url.removePrefix(TILE_SERVER_BASE)
    }
}

/** The repository with [extra] areas added to every listing and its downloads counted (phase `budget`). */
private class BudgetSpent(private val inner: OfflineMapRepository, private val extra: List<OfflineRegionSummary>) : OfflineMapRepository by inner {
    var downloads = 0

    override suspend fun listRegions(): Result<List<OfflineRegionSummary>> = inner.listRegions().map { it + extra }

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
    configureMapStore(rewrite)
    var counted: BudgetSpent? = null
    val downloads = OfflineDownloads(
        repository = onceRepository {
            val repo = iosOfflineMapRepository(ForagerRepositories.open(testFolder() + "/forager-test.db").database.offlineRegionDao())
            if (phase == "budget") BudgetSpent(repo, (1L..3L).map(::syntheticArea)).also { counted = it } else repo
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
    val launched = "phase=$phase;base=${if (base == null) "absent" else "present"}"
    return ComposeUIViewController { Harness(slots, downloads, { counted?.downloads ?: -1 }, { rewrite.rewritten }, launched) }
}

@Composable
private fun Harness(slots: IosOfflineMapsSlots, downloads: OfflineDownloads, downloadCalls: () -> Int, rewritten: () -> Int, launched: String) {
    val colors = frameColors()
    var shown by remember { mutableStateOf(true) }
    var toggles by remember { mutableIntStateOf(0) }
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
    val probe = "status=$statusName;areas=${areas.size};ended=$ended;downloads=${downloadCalls()};rewritten=${rewritten()};shown=$shown" +
        ";toggles=$toggles;$launched"
    Column(Modifier.fillMaxSize().background(colors.page)) {
        Box(Modifier.size(1.dp).semantics { contentDescription = probe }.testTag(OFFLINE_PICKER_PROBE_TAG))
        BasicText(
            if (shown) "Close picker" else "Open picker",
            Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable {
                // Each tap the toggle receives, counted in the probe (`toggles`): a lost tap reads 0, one that arrived 1.
                toggles++
                shown = !shown
            }.padding(12.dp)
                .semantics { contentDescription = if (shown) "Close picker" else "Open picker" }.testTag(OFFLINE_PICKER_TOGGLE_TAG),
        )
        if (shown) Column(Modifier.verticalScroll(rememberScrollState())) { slots.Picker(Modifier) }
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun testFolder(): String {
    val folder = (NSSearchPathForDirectoriesInDomains(NSApplicationSupportDirectory, NSUserDomainMask, true).first() as String) + "/OfflinePickerTest"
    NSFileManager.defaultManager.createDirectoryAtPath(folder, withIntermediateDirectories = true, attributes = null, error = null)
    return folder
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
