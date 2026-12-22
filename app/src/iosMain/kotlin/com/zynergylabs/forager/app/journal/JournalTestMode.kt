@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package com.zynergylabs.forager.app.journal

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.zynergylabs.forager.app.data.ForagerDatabaseHolder
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.frame.FrameMessages
import com.zynergylabs.forager.app.frame.FrameShare
import com.zynergylabs.forager.app.frame.FrameShareResult
import com.zynergylabs.forager.app.frame.IosFrameShare
import com.zynergylabs.forager.app.frame.MapScreenState
import kotlinx.coroutines.CoroutineScope
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zynergylabs.forager.app.domain.OfflineBudgetRead
import com.zynergylabs.forager.app.domain.OfflineMapRepository
import com.zynergylabs.forager.app.domain.OfflineRegionSummary
import com.zynergylabs.forager.app.domain.model.Region
import com.zynergylabs.forager.app.frame.nowEpochMillis
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.UIKit.UIApplication
import platform.UIKit.UIViewController
import platform.Foundation.NSStringFromClass

/**
 * The Journal under the UI tests (launch argument [JOURNAL_TEST_ARGUMENT]), test words and synthetic coordinates only:
 * - a database of its own in the temporary folder, emptied at launch unless `journal-keep-db` is given (so a test can
 *   relaunch and see what was written), seeded with [seedTracks];
 * - the process's abandoned-track sweep over it (the seeded track left open before this launch is ended by it);
 * - the app's own delete and GPX writer (the shared ones, Forager -2317); `journal-partial` makes the full record's read fail,
 *   so the file is partial; `journal-unwritable` makes the file fail to be written;
 * - the app's own rename (the shared `RenameTrackUseCase`); `journal-rename-fails` makes every rename fail.
 * None of these is reachable without the argument.
 */
internal fun journalTestState(arguments: List<String>, frame: MapScreenState, texts: JournalTexts, scope: CoroutineScope): JournalState {
    val folder = NSTemporaryDirectory().trimEnd('/') + "/journal-ui-test"
    val path = "$folder/forager.db"
    if ("journal-keep-db" !in arguments) NSFileManager.defaultManager.removeItemAtPath(folder, null)
    val holder = ForagerDatabaseHolder.of(frame.processStartEpochMillis, path)
    // The share sheet's own hook (its presentation's completion ran): the frame's test mode sets it only for its own share
    // argument, so it is chained here, not replaced.
    val earlier = IosFrameShare.onPresented
    IosFrameShare.onPresented = { earlier?.invoke(); sheetUp = true }
    probeMessages = frame.messages
    val seeded = Mutex()
    var seedDone = "journal-keep-db" in arguments
    val source = JournalTrackSource {
        seeded.withLock {
            if (!seedDone) {
                seedTracks(holder, frame.processStartEpochMillis, longName = "journal-long-name" in arguments)
                seedDone = true
            }
        }
        holderTrackSource(holder).tracks()
    }
    val actions = JournalActions(
        delete = sharedTrackDelete(holder),
        rename = if ("journal-rename-fails" in arguments) {
            TrackRename { _, _ -> Result.failure(IllegalStateException("UI test: a rename that cannot be written")) }
        } else {
            sharedTrackRename(holder)
        },
        gpx = if ("journal-unwritable" in arguments) {
            GpxFileWriter { GpxFile.NotWritten(IllegalStateException("UI test: an unwritable file")) }
        } else {
            IosGpxFileWriter(
                holder,
                fullRecord = if ("journal-partial" in arguments) { { Result.failure(IllegalStateException("UI test: no full record")) } } else null,
            )
        },
    )
    val guard = JournalShareGuard(frame.share, IosSharedFiles)
    return JournalState(
        source = source,
        actions = actions,
        messages = frame.messages,
        share = RecordingShare(guard, frame.messages),
        remover = guard.remover,
        prompt = IosRenamePrompt(),
        texts = texts,
        scope = scope,
        offline = if (com.zynergylabs.forager.app.offline.journalOfflineRealRequested(arguments)) {
            // P5 end to end (`journal-offline-real`): the real repository (P4's process one) on its own test database, and
            // P5's picker over it.
            val holder = com.zynergylabs.forager.app.data.ForagerDatabaseHolder(
                open = { com.zynergylabs.forager.app.data.ForagerRepositories.open(com.zynergylabs.forager.app.offline.journalOfflineRealDatabasePath()) },
                processStartedAtEpochMillis = frame.processStartEpochMillis,
                watchedTrackId = { null },
            )
            com.zynergylabs.forager.app.offline.WindowProbe.start()
            // `journal-offline-unreadable`: one stand-in area of unknown size over the real repository, until deleted.
            val standIn = if (com.zynergylabs.forager.app.offline.journalOfflineUnreadableRequested(arguments)) {
                com.zynergylabs.forager.app.offline.UnreadableStandIn()
            } else {
                null
            }
            val repository: suspend () -> OfflineMapRepository = { processOfflineMapRepository(holder).let { standIn?.over(it) ?: it } }
            JournalOffline(
                OfflineMapsState(
                    repository = repository,
                    messages = frame.messages,
                    texts = texts,
                    scope = scope,
                    now = ::nowEpochMillis,
                ),
                com.zynergylabs.forager.app.offline.journalOfflineRealSlots(repository),
            )
        } else {
            JournalOffline(
                OfflineMapsState(
                    repository = { TestOfflineMaps },
                    messages = frame.messages,
                    texts = texts,
                    scope = scope,
                    now = ::nowEpochMillis,
                ),
                TestOfflineMapsSlots,
            ).also { TestOfflineMaps.seed(arguments, frame.processStartEpochMillis) }
        },
    )
}

/**
 * The Offline maps list's areas in test mode (P4), from a stand-in repository with test names and synthetic places near 0,0:
 * "Ridge loop" (8 km, 18.8 MB, downloaded 11 hours before the launch) and "Old creek" (3 km, 2.45 MB, 61 days before: Stale).
 * `journal-offline-empty`: none; `journal-offline-read-fails`: every read fails; `journal-offline-delete-fails`: every delete
 * fails. What was deleted is in the probe (`offline.deleted`).
 */
private object TestOfflineMaps : OfflineMapRepository {
    private var areas: List<OfflineRegionSummary> = emptyList()
    private var readFails = false
    private var deleteFails = false
    var deleted: List<Long> by mutableStateOf(emptyList())
        private set

    fun seed(arguments: List<String>, launch: Long) {
        readFails = "journal-offline-read-fails" in arguments
        deleteFails = "journal-offline-delete-fails" in arguments
        areas = if ("journal-offline-empty" in arguments) emptyList() else listOf(
            area(1L, "Ridge loop", 8, 18_800_000L, launch - 11 * 3_600_000L),
            area(2L, "Old creek", 3, 2_450_000L, launch - 61 * 86_400_000L),
        )
    }

    private fun area(id: Long, name: String, radiusKm: Int, bytes: Long, at: Long) = OfflineRegionSummary(
        id = id,
        name = name,
        region = Region(lat = 0.01 * id, lng = 0.01 * id, radiusKm = radiusKm),
        minZoom = OfflineMapRepository.MIN_ZOOM,
        maxZoom = OfflineMapRepository.MAX_ZOOM,
        tileCount = 100,
        sizeBytes = bytes,
        createdAtEpochMillis = at,
    )

    override suspend fun download(name: String, region: Region, onProgress: (downloaded: Int, total: Int) -> Unit): Result<OfflineRegionSummary> =
        Result.failure(IllegalStateException("UI test: no downloads in the Journal's test mode"))

    override suspend fun download(name: String, region: Region, onProgress: (downloaded: Int, total: Int) -> Unit, onRouteStep: () -> Unit): Result<OfflineRegionSummary> =
        download(name, region, onProgress)

    override suspend fun download(
        name: String,
        region: Region,
        onProgress: (downloaded: Int, total: Int) -> Unit,
        onRouteStep: () -> Unit,
        onPauseChanged: (paused: Boolean) -> Unit,
    ): Result<OfflineRegionSummary> = download(name, region, onProgress)

    override suspend fun listRegions(): Result<List<OfflineRegionSummary>> =
        if (readFails) Result.failure(IllegalStateException("UI test: a read that fails")) else Result.success(areas)

    /** The same read; this stand-in keeps nothing on disk unlisted. */
    override suspend fun readForBudget(): Result<OfflineBudgetRead> = listRegions().map { OfflineBudgetRead(it, 0L) }

    override suspend fun deleteRegion(id: Long): Result<Unit> {
        if (deleteFails) return Result.failure(IllegalStateException("UI test: a delete that fails"))
        areas = areas.filter { it.id != id }
        deleted = deleted + id
        return Result.success(Unit)
    }
}

/** The picker's place in test mode: an empty box P5 fills in the app; no download ever ends. */
private object TestOfflineMapsSlots : OfflineMapsSlots {
    @Composable
    override fun Picker(modifier: Modifier) {
        Box(modifier.height(1.dp))
    }

    override val downloadsEnded: Flow<Unit> = emptyFlow()
}

private var lastShare: String by mutableStateOf("none")
private var lastSharePath: String = ""
private var barAtShare: String by mutableStateOf("none")
private var sheetUp: Boolean by mutableStateOf(false)
private var presentAt: String by mutableStateOf("none")
private var probeMessages: FrameMessages? = null

/**
 * The Journal's probe line in test mode: the last share's result, whether its file is still on disk, the bar's text when
 * the share sheet was asked for (the order the UI test checks without racing the bar's 10 s against a slow snapshot) and
 * now; whether the share sheet's presentation completed (sheetUp); and [presentAt], the presenter as the frame's
 * `presentFromTop` chooses it, read just before and just after the seam is called, so a sheet that never came up names why.
 */
internal fun journalTestProbe(): String =
    "shareResult=$lastShare;barAtShare=$barAtShare;shareFileLeft=${if (lastSharePath.isNotEmpty() && NSFileManager.defaultManager.fileExistsAtPath(lastSharePath)) 1 else 0}" +
        ";sheetUp=${if (sheetUp) 1 else 0};barNow=${probeMessages?.current?.message?.text ?: "no bar"};presentAt=$presentAt" +
        ";offline.deleted=${TestOfflineMaps.deleted.joinToString(",").ifEmpty { "none" }}" +
        // P5: whether a view controller is presented over the root (the confirmation), for the end-to-end tests' waits; with
        // `journal-offline-real`, the window probe's samples after each close (closes, afterClose) too.
        ";presented=${if (com.zynergylabs.forager.app.offline.presentedNow()) 1 else 0}" +
        ";${com.zynergylabs.forager.app.offline.WindowProbe.text().substringAfter(';')}"

/** The frame's share seam, with what it reported kept for the probe. */
private class RecordingShare(private val inner: FrameShare, private val messages: FrameMessages) : FrameShare {
    override fun shareFile(path: String, onFinished: (FrameShareResult) -> Unit) {
        lastSharePath = path
        barAtShare = messages.current?.message?.text ?: "no bar"
        sheetUp = false
        val before = presenterState()
        inner.shareFile(path) { result ->
            onFinished(result)
            lastShare = result.name
        }
        presentAt = "$before,after:${presenterState(afterOnly = true)}"
    }
}

/**
 * The presenter the frame's `presentFromTop` takes (the key window's root, then down its presented chain), read the same
 * way: its class; what it was presenting; whether it was being presented or dismissed; whether its view is in a window and
 * that window is key. After the seam, only what it is now presenting. Commas and colons only: the probe splits on ; and =.
 */
@Suppress("DEPRECATION")
private fun presenterState(afterOnly: Boolean = false): String {
    val window = UIApplication.sharedApplication.keyWindow
    val root = window?.rootViewController ?: return if (afterOnly) "nokeywindow" else "presenter:nokeywindow"
    var top: UIViewController = root
    var depth = 0
    while (true) { top = top.presentedViewController ?: break; depth++ }
    if (afterOnly) return root.chainEnd()
    val inWindow = top.viewIfLoaded?.window
    return "presenter:${top.className()},depth:$depth,presenting:${top.presentedViewController?.className() ?: "none"}" +
        ",beingPresented:${if (top.isBeingPresented()) 1 else 0},beingDismissed:${if (top.isBeingDismissed()) 1 else 0}" +
        ",inWindow:${if (inWindow != null) 1 else 0},windowKey:${if (inWindow?.isKeyWindow() == true) 1 else 0}"
}

private fun UIViewController.chainEnd(): String {
    var top: UIViewController = this
    while (true) top = top.presentedViewController ?: break
    return if (top === this) "none" else top.className()
}

private fun UIViewController.className(): String = `class`()?.let { NSStringFromClass(it) } ?: "?"

/** Test track ids, for the UI tests. */
internal const val TEST_LONG_WALK = "ui-long-walk"
internal const val TEST_SHORT_WALK = "ui-short-walk"
internal const val TEST_RECORDING = "ui-recording"
internal const val TEST_LEFT_OPEN = "ui-left-open"
internal const val TEST_COARSE = "ui-coarse"

/**
 * Five synthetic tracks near 0,0, all whole-second times but where said:
 * - [TEST_LONG_WALK]: finished, 31 points north along the meridian, about 5.6 km, 2 h 10 min, no heights;
 * - [TEST_SHORT_WALK]: finished, 21 points, about 850 m, 48 min, heights rising then falling (a drawn profile);
 * - [TEST_RECORDING]: started after this launch and still open (reads "recording");
 * - [TEST_LEFT_OPEN]: started before this launch and left open, which the sweep ends at its last point;
 * - [TEST_COARSE]: finished, 12 stored points of which 10 carry milliseconds (coarse fixes), so its note shows.
 *
 * With `journal-long-name` the short walk is given a long name (F5).
 */
private suspend fun seedTracks(holder: ForagerDatabaseHolder, processStart: Long, longName: Boolean = false) {
    val tracks = holder.repositories().tracks
    val day = (processStart / 86_400_000L - 1) * 86_400_000L + 9 * 3_600_000L
    suspend fun put(id: String, start: Long, end: Long?, points: List<TrackPoint>) {
        tracks.create(Track(id = id, name = null, startedAtEpochMillis = start, endedAtEpochMillis = null, points = emptyList())).getOrThrow()
        if (points.isNotEmpty()) tracks.appendPoints(id, points).getOrThrow()
        if (end != null) tracks.end(id, end).getOrThrow()
    }
    val longStart = day
    put(TEST_LONG_WALK, longStart, longStart + 130 * 60_000L, (0..30).map { i ->
        TrackPoint(lat = 0.001 + i * 0.0016, lng = 0.002, altitude = null, accuracyMeters = 5f, timestampEpochMillis = longStart + i * 260_000L)
    })
    val shortStart = day + 4 * 3_600_000L
    put(TEST_SHORT_WALK, shortStart, shortStart + 48 * 60_000L, (0..20).map { i ->
        TrackPoint(
            lat = 0.003, lng = 0.001 + i * 0.000382, altitude = 120.0 + (if (i <= 10) i else 20 - i) * 4.0,
            accuracyMeters = 4f, timestampEpochMillis = shortStart + i * 144_000L,
        )
    })
    val coarseStart = day + 6 * 3_600_000L
    put(TEST_COARSE, coarseStart, coarseStart + 30 * 60_000L, (0..11).map { i ->
        TrackPoint(
            lat = 0.004 + i * 0.0001, lng = 0.004, altitude = null, accuracyMeters = 40f,
            timestampEpochMillis = coarseStart + i * 150_000L + if (i < 10) 437L else 0L,
        )
    })
    val leftStart = processStart / 1_000L * 1_000L - 3_600_000L
    put(TEST_LEFT_OPEN, leftStart, null, (0..5).map { i ->
        TrackPoint(lat = 0.005, lng = 0.005 + i * 0.0002, altitude = null, accuracyMeters = 5f, timestampEpochMillis = leftStart + i * 60_000L)
    })
    put(TEST_RECORDING, processStart + 1_000L, null, emptyList())
    // F5 (journal-long-name): a name long enough that the short walk's sheet is taller than the full sheet, so the
    // full-height check has content to scroll.
    if (longName) tracks.rename(TEST_SHORT_WALK, LONG_TEST_NAME).getOrThrow()
}

/** About 390 characters: some twelve lines in the sheet's title at the default text size. */
private val LONG_TEST_NAME = List(12) { "Ridge loop past the old mill" }.joinToString(" and ")
