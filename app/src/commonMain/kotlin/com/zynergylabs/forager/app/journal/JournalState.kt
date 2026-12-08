package com.zynergylabs.forager.app.journal

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.frame.FrameMessage
import com.zynergylabs.forager.app.frame.FrameMessageDuration
import com.zynergylabs.forager.app.frame.FrameMessageHandle
import com.zynergylabs.forager.app.frame.FrameMessages
import com.zynergylabs.forager.app.frame.FrameShare
import com.zynergylabs.forager.app.frame.FrameShareResult
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The Journal's two parts (RECORD -348, "Segmented control"): Tracks first. */
enum class JournalPart { TRACKS, OFFLINE_MAPS }

/**
 * The Journal's state, one per process (kept above the tabs, so the part chosen and the list survive a tab change; field
 * rule 5). Main thread only: [scope] is the main thread's, as the frame's messages and share seam require.
 *
 * - **The list** is read on [load] (the page calls it each time it is shown); until a read has succeeded nothing is listed
 *   and no empty line shown, so a failed read never reads as "No recorded tracks yet" (it is logged, as Android logs it).
 * - **Delete** (-245, -338 Q4): the row leaves at once and the message bar says "Track deleted" with "Undo" for its long
 *   time; the delete is written when the bar ends any other way ([FrameMessage.onEnded], RECORD -346). A second delete
 *   ends the first's bar, which writes the first. A failed write brings the row back with "Couldn't delete track." above
 *   the list. Never for a track still recording.
 * - **Rename** (-339; Forager -2309): the prompt, then the trimmed name or none; a failed write shows "Couldn't rename track.".
 * - **Share** (-338 Q8, Q9): the file written; the partial-file line in the bar before the share sheet; the file removed
 *   whatever the sheet reports; a file that could not be written, or a sheet that could not open, says so in the bar.
 */
class JournalState(
    private val source: JournalTrackSource,
    val actions: JournalActions,
    private val messages: FrameMessages,
    private val share: FrameShare,
    private val remover: SharedFileRemover,
    private val prompt: RenamePrompt?,
    val texts: JournalTexts,
    private val scope: CoroutineScope,
    private val log: (String) -> Unit = { println("JOURNAL: $it") },
    /** Where a GPX file is made and written (the review's S4): off the main thread; the share sheet stays on [scope]'s. */
    private val writeContext: CoroutineContext = Dispatchers.Default,
) {
    var part by mutableStateOf(JournalPart.TRACKS)

    /** Every track, newest first; `null` until a read has succeeded. */
    var tracks: List<Track>? by mutableStateOf(null)
        private set

    /** Deletes waiting on their "Track deleted" bar, in the order asked, each with its bar. */
    private var pending: Map<String, FrameMessageHandle> by mutableStateOf(emptyMap())

    /** Deletes being written. */
    private var committing: Set<String> by mutableStateOf(emptySet())

    /**
     * Rows hidden: a delete being written, and a pending one whose own bar is the one shown (the review's S5). A pending
     * delete queued behind another bar keeps its row until its Undo can be seen.
     */
    val hidden: Set<String>
        get() {
            val shown = messages.current?.handle
            return committing + pending.filterValues { it === shown }.keys
        }

    /** Bumped by every read and every written change, so a read that began before a write cannot undo it (the review's S9). */
    private var generation = 0

    /** The line above the list after a failed delete or rename. */
    var errorMessage: String? by mutableStateOf(null)
        private set

    /** The track whose file is being written for Share (its button shows a spinner meanwhile). */
    var sharing: String? by mutableStateOf(null)
        private set

    /** Whether the sheet's "Details" fold is open: one flag for every track sheet in the process (Android's `LocalTrackDetailsFold`). */
    var detailsOpen by mutableStateOf(false)

    /** The tracks the list shows. */
    val shown: List<Track>? get() = tracks?.filter { it.id !in hidden }

    fun track(id: String): Track? = tracks?.firstOrNull { it.id == id }

    fun canDelete(track: Track): Boolean = actions.delete != null && track.endedAtEpochMillis != null
    fun canRename(): Boolean = actions.rename != null && prompt != null
    fun canShare(): Boolean = actions.gpx != null

    fun load(): Job {
        val asked = ++generation
        return scope.launch {
            source.tracks()
                .onSuccess { all ->
                    if (asked == generation) tracks = all.sortedByDescending { it.startedAtEpochMillis }
                    else log("A read older than a later read or write was dropped")
                }
                .onFailure { log("Couldn't load tracks: $it") }
        }
    }

    fun delete(trackId: String) {
        val writer = actions.delete ?: return
        val track = track(trackId) ?: return
        if (track.endedAtEpochMillis == null || trackId in pending || trackId in committing) return
        // One delete at a time under its Undo, as Android: a pending delete whose bar is the one shown is ended (written).
        // One still waiting behind another bar is left to wait: its Undo has not been seen yet (the review's S5).
        val shown = messages.current?.handle
        pending.values.firstOrNull { it === shown }?.dismiss()
        errorMessage = null
        lateinit var handle: FrameMessageHandle
        handle = messages.post(
            FrameMessage(
                text = TRACK_DELETED,
                actionLabel = UNDO,
                onAction = { undo(trackId) },
                duration = FrameMessageDuration.LONG,
                onEnded = { commit(trackId, writer) },
            ),
        )
        pending = pending + (trackId to handle)
    }

    private fun undo(trackId: String) {
        pending = pending - trackId
    }

    private val writes = mutableListOf<Job>()

    private fun commit(trackId: String, writer: TrackDelete): Job? {
        if (trackId !in pending) return null
        pending = pending - trackId
        committing = committing + trackId
        generation++
        val job = scope.launch {
            writer.delete(trackId)
                .onSuccess {
                    generation++
                    tracks = tracks?.filter { it.id != trackId }
                }
                .onFailure { error ->
                    log("Couldn't delete track '$trackId': $error")
                    errorMessage = DELETE_FAILED
                }
            committing = committing - trackId
        }
        writes += job
        job.invokeOnCompletion { writes.remove(job) }
        return job
    }

    /**
     * Writes every pending delete now (the review's S6), for when the app leaves the screen: Android writes its pending
     * delete when its screen is cleared (`TrackRecordingPendingDeletes.commitOnCleared`). Each one's bar is ended. Returns
     * the writes, to be waited on while the system still lets the app run.
     */
    fun commitPendingDeletes(): List<Job> {
        pending.values.toList().forEach { it.dismiss() }
        return writes.toList()
    }

    fun rename(trackId: String) {
        val writer = actions.rename ?: return
        val ask = prompt ?: return
        val track = track(trackId) ?: return
        ask.ask(track.name, texts.dateTime(track.startedAtEpochMillis)) { typed ->
            scope.launch {
                writer.rename(trackId, renamedTo(typed))
                    .onSuccess {
                        errorMessage = null
                        load()
                    }
                    .onFailure { error ->
                        log("Couldn't rename track '$trackId': $error")
                        errorMessage = RENAME_FAILED
                    }
            }
        }
    }

    fun share(trackId: String) {
        val writer = actions.gpx ?: return
        val track = track(trackId) ?: return
        if (sharing != null) return
        sharing = trackId
        scope.launch {
            val file = try {
                withContext(writeContext) { writer.write(track) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                GpxFile.NotWritten(e)
            } finally {
                sharing = null
            }
            when (file) {
                is GpxFile.NotWritten -> {
                    log("Couldn't write the GPX file for track '$trackId': ${file.error}")
                    messages.post(FrameMessage(GPX_NOT_WRITTEN, withDismiss = true, duration = FrameMessageDuration.UNTIL_DISMISSED))
                }
                is GpxFile.Written -> {
                    if (file.fullRecordMissing) {
                        messages.post(FrameMessage(PARTIAL_GPX_MESSAGE, withDismiss = true, duration = FrameMessageDuration.LONG))
                    }
                    share.shareFile(file.path) { result ->
                        remover.remove(file.path)
                        if (result == FrameShareResult.FAILED) {
                            log("The share sheet could not open for '${file.path}'.")
                            messages.post(FrameMessage(SHARING_FAILED, withDismiss = true, duration = FrameMessageDuration.LONG))
                        }
                    }
                }
            }
        }
    }
}
