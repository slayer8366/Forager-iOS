@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package com.zynergylabs.forager.app.journal

import com.zynergylabs.forager.app.alert.IosAlerts
import com.zynergylabs.forager.app.data.ForagerDatabaseHolder
import com.zynergylabs.forager.app.frame.MapFrameSlots
import com.zynergylabs.forager.app.frame.MapScreenState
import com.zynergylabs.forager.app.frame.PROBE_ARGUMENT
import com.zynergylabs.forager.app.recording.IosRecordingWatches
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import com.zynergylabs.forager.app.frame.nowEpochMillis
import com.zynergylabs.forager.app.offline.IosOfflineMapRepository
import com.zynergylabs.forager.app.offline.iosOfflineMapRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.merge
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory

/** The launch argument that puts the Journal in test mode (synthetic tracks in a database of its own; see `JournalTestMode.kt`). */
const val JOURNAL_TEST_ARGUMENT = "journal-test"

/** Where shared GPX files are written: the app's temporary folder, `tracks/` (pre-build section 2). */
fun sharedTracksFolder(): String = NSTemporaryDirectory().trimEnd('/') + "/tracks"

/**
 * Removes a shared file once the share sheet is done with it (or, after the guard's check answered FAILED, once the sheet's
 * late answer comes), and at the Journal's first load empties the folder of any left behind (a share interrupted by the
 * app's end). A file that cannot be removed is logged and left for the next pass.
 */
object IosSharedFiles : SharedFileRemover {
    /** Removes the file and, when it sits in a share's own folder under [sharedTracksFolder], that folder with it. */
    override fun remove(path: String) {
        val shareDir = path.substringBeforeLast('/')
        val target = if (shareDir.substringBeforeLast('/') == sharedTracksFolder()) shareDir else path
        if (NSFileManager.defaultManager.fileExistsAtPath(target) && !NSFileManager.defaultManager.removeItemAtPath(target, null)) {
            println("JOURNAL: couldn't remove the shared file '$target'; it is left for the next pass")
        }
    }

    fun sweep() {
        val folder = sharedTracksFolder()
        NSFileManager.defaultManager.contentsOfDirectoryAtPath(folder, null)?.forEach { remove("$folder/$it") }
    }
}

private var installed: JournalState? = null

/**
 * Step 5, piece B (-409 Q5, "Jump to Journal's Offline maps"): puts the process's Journal on its Offline maps part, for Tools'
 * "Offline Maps" row; false, logged, when no Journal is installed. The Journal's one entry point for the frame's navigation.
 */
fun showJournalOfflineMaps(): Boolean {
    val state = installed ?: run {
        println("JOURNAL: no Journal installed; Offline maps cannot be shown")
        return false
    }
    state.part = JournalPart.OFFLINE_MAPS
    return true
}

/**
 * Fills the frame's Journal slot, once per process (RECORD -345, -348): the list from the process's database after its
 * abandoned-track sweep ([ForagerDatabaseHolder]); delete through the shared `DeleteTrackUseCase` and the GPX file through
 * the shared `GpxEncoder` (Forager -2317), and rename through the shared `RenameTrackUseCase` (Forager's rows/rename, pinned
 * at c38f2f5e2).
 */
fun installJournal(arguments: List<String>, frame: MapScreenState, slots: MapFrameSlots) {
    // Only into an empty slot: the frame's own seam tests fill it with test content (frame-test-slots) and keep it.
    if (installed != null || slots.journal != null) return
    // Test mode only under the frame's UI-test probe too, as the frame's own test arguments are.
    val testing = JOURNAL_TEST_ARGUMENT in arguments && PROBE_ARGUMENT in arguments
    val scope = MainScope()
    val texts = IosJournalTexts()
    IosSharedFiles.sweep()
    val state = if (testing) {
        journalTestState(arguments, frame, texts, scope)
    } else {
        productJournalState(
            frame,
            ForagerDatabaseHolder.of(frame.processStartEpochMillis),
            texts,
            scope,
            journalRecordingChanges(IosAlerts.shared.watches),
        )
    }
    installed = state
    // P6a: the frame's map draws the Journal's downloaded areas (its list, read now and kept current by the Offline maps part).
    state.offline?.state?.let { list ->
        com.zynergylabs.forager.app.frame.OfflineAreasOnMap.areas = { list.shown?.map { it.region } }
        // P6c: "an area holds tiles" from what the list read (a region waiting out its delete's undo still has its tiles).
        com.zynergylabs.forager.app.frame.OfflineAreasOnMap.regions = { list.regions }
        list.load()
    }
    slots.journal = journalSlot(state, frame, if (testing) ::journalTestProbe else null)
}

/**
 * The app's Journal outside test mode (installJournal), apart so a test can check its wiring (N3 of the 2026-12-14 review):
 * the share goes through [JournalShareGuard] around the frame's seam, and the files are removed through the guard's own
 * remover, which keeps a file the guard's check answered FAILED for until the sheet's late answer.
 */
internal fun productJournalState(
    frame: MapScreenState,
    holder: ForagerDatabaseHolder,
    texts: JournalTexts,
    scope: CoroutineScope,
    recordingChanges: Flow<Any?>,
): JournalState {
    val guard = JournalShareGuard(frame.share, IosSharedFiles)
    return JournalState(
        source = holderTrackSource(holder),
        // Delete, rename and the file, Forager's shared code at the pin (c38f2f5e2).
        actions = JournalActions(delete = sharedTrackDelete(holder), rename = sharedTrackRename(holder), gpx = IosGpxFileWriter(holder)),
        messages = frame.messages,
        // F3: answered FAILED when the seam throws or no sheet is up at the check, so Share is never left dead.
        share = guard,
        remover = guard.remover,
        prompt = IosRenamePrompt(),
        texts = texts,
        scope = scope,
        recordingChanges = recordingChanges,
        // P4: the Offline maps list over the process's one repository; P5's picker and its downloads in its slots, over that
        // same repository (its in-flight set keeps a listing from deleting an area still downloading).
        offline = JournalOffline(
            OfflineMapsState(
                repository = { processOfflineMapRepository(holder) },
                messages = frame.messages,
                texts = texts,
                scope = scope,
                now = ::nowEpochMillis,
            ),
            com.zynergylabs.forager.app.offline.journalOfflineMapsSlots(frame) { processOfflineMapRepository(holder) },
        ),
    )
}

private var offlineRepository: IosOfflineMapRepository? = null
private val offlineRepositoryLock = Mutex()

/**
 * The process's one offline-map repository (P3's adapter over the store and the database's `offline_regions`), made on first
 * use. P5's download must go through this same instance: its in-flight set is what keeps a listing from deleting an area
 * still downloading. Main thread.
 */
suspend fun processOfflineMapRepository(holder: ForagerDatabaseHolder): IosOfflineMapRepository = offlineRepositoryLock.withLock {
    offlineRepository ?: iosOfflineMapRepository(holder.repositories().database.offlineRegionDao()).also { offlineRepository = it }
}

/**
 * What the Journal follows while it is shown: a value each time a recording starts or a recording's end is stored
 * (the follow-up's recording item). The start is the watches' [IosRecordingWatches.recordingTrack] turning to a track,
 * which the holder does after making the row; the end is [IosRecordingWatches.trackEnds], reported only after the end is
 * written (Android's `TrackEnds`), not the watch's own end, which comes before the flush and the write. Each flow's
 * current value is not skipped: `merge` subscribes to them after the call returns, so a start or an end in between would
 * be lost with it. The cost is at most one read more as the page is shown, which last-read-wins absorbs.
 */
fun journalRecordingChanges(watches: IosRecordingWatches): Flow<String> =
    merge(watches.recordingTrack.filterNotNull(), watches.trackEnds.filterNotNull())

/** Tracks from [holder]'s database, after its sweep; a failed sweep is logged (by the holder) and the read goes on. */
fun holderTrackSource(holder: ForagerDatabaseHolder) = JournalTrackSource {
    try {
        holder.sweptOnce()
        holder.repositories().tracks.getAll()
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Throwable) {
        Result.failure(e)
    }
}
