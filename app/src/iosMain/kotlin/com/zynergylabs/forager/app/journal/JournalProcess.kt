@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package com.zynergylabs.forager.app.journal

import com.zynergylabs.forager.app.data.ForagerDatabaseHolder
import com.zynergylabs.forager.app.frame.MapFrameSlots
import com.zynergylabs.forager.app.frame.MapScreenState
import com.zynergylabs.forager.app.frame.PROBE_ARGUMENT
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import platform.UIKit.UIApplication
import platform.UIKit.UIBackgroundTaskInvalid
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
 * the shared `GpxEncoder` (Forager -2317, pinned at 8790d51). Rename waits for Forager's rows/rename merge (RECORD -348,
 * Q-J9), so it is offered nowhere outside test mode; its seam is [JournalActions.rename].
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
            // Rename waits for Forager's rows/rename merge (RECORD -348, Q-J9); delete and the file are the shared ones.
            actions = JournalActions(delete = sharedTrackDelete(holder), gpx = IosGpxFileWriter(holder)),
            messages = frame.messages,
            share = frame.share,
            remover = IosSharedFiles,
            prompt = IosRenamePrompt(),
            texts = texts,
            scope = scope,
        )
    }
    installed = state
    // The review's S6: pending deletes written when the app goes to the background, inside a background task so the
    // write can finish; the task ends when the writes have.
    JournalLeaveWatch.start {
        val app = UIApplication.sharedApplication
        var task = UIBackgroundTaskInvalid
        task = app.beginBackgroundTaskWithExpirationHandler { app.endBackgroundTask(task) }
        val writes = state.commitPendingDeletes()
        scope.launch {
            writes.joinAll()
            app.endBackgroundTask(task)
        }
    }
    slots.journal = journalSlot(state, frame, if (testing) ::journalTestProbe else null)
}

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
