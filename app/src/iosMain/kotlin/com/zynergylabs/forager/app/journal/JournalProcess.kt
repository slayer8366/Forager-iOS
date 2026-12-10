@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package com.zynergylabs.forager.app.journal

import com.zynergylabs.forager.app.alert.IosAlerts
import com.zynergylabs.forager.app.data.ForagerDatabaseHolder
import com.zynergylabs.forager.app.frame.MapFrameSlots
import com.zynergylabs.forager.app.frame.MapScreenState
import com.zynergylabs.forager.app.frame.PROBE_ARGUMENT
import com.zynergylabs.forager.app.recording.IosRecordingWatches
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory

/** The launch argument that puts the Journal in test mode (synthetic tracks in a database of its own; see `JournalTestMode.kt`). */
const val JOURNAL_TEST_ARGUMENT = "journal-test"

/** Where shared GPX files are written: the app's temporary folder, `tracks/` (pre-build section 2). */
fun sharedTracksFolder(): String = NSTemporaryDirectory().trimEnd('/') + "/tracks"

/**
 * Removes a shared file once the share sheet is done with it, and at the Journal's first load empties the folder of any
 * left behind (a share interrupted by the app's end). A file that cannot be removed is logged and left for the next pass.
 */
object IosSharedFiles : SharedFileRemover {
    override fun remove(path: String) {
        if (NSFileManager.defaultManager.fileExistsAtPath(path) && !NSFileManager.defaultManager.removeItemAtPath(path, null)) {
            println("JOURNAL: couldn't remove the shared file '$path'; it is left for the next pass")
        }
    }

    fun sweep() {
        val folder = sharedTracksFolder()
        NSFileManager.defaultManager.contentsOfDirectoryAtPath(folder, null)?.forEach { remove("$folder/$it") }
    }
}

private var installed: JournalState? = null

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
        val holder = ForagerDatabaseHolder.of(frame.processStartEpochMillis)
        JournalState(
            source = holderTrackSource(holder),
            // Delete, rename and the file, Forager's shared code at the pin (c38f2f5e2).
            actions = JournalActions(delete = sharedTrackDelete(holder), rename = sharedTrackRename(holder), gpx = IosGpxFileWriter(holder)),
            messages = frame.messages,
            // F3: answered FAILED when the seam throws or no sheet comes up, so Share is never left dead.
            share = JournalShareGuard(frame.share),
            remover = IosSharedFiles,
            prompt = IosRenamePrompt(),
            texts = texts,
            scope = scope,
            recordingChanges = journalRecordingChanges(IosAlerts.shared.watches),
        )
    }
    installed = state
    slots.journal = journalSlot(state, frame, if (testing) ::journalTestProbe else null)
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
    // PLANT 6: the watch's own end (before the flush and the write), not the stored end.
    merge(watches.recordingTrack.map { it ?: "ended" })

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
