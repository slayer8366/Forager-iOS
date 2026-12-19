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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The Journal's two parts (RECORD -348, "Segmented control"): Tracks first. */
enum class JournalPart { TRACKS, OFFLINE_MAPS }

/**
 * The Journal's state, one per process (kept above the tabs, so the part chosen and the list survive a tab change; field
 * rule 5). Main thread only: [scope] is the main thread's, as the frame's messages and share seam require.
 *
 * - **The list** is read on [load] (the page calls it each time it is shown, and again on each recording change while it is
 *   shown: [followRecording]); until a read has succeeded nothing is listed
 *   and no empty line shown, so a failed read never reads as "No recorded tracks yet" (it is logged, as Android logs it).
 * - **Delete** (-245, -338 Q4): the row leaves at once and the message bar says "Track deleted" with "Undo" for its long
 *   time; the delete is written when the bar ends any other way ([FrameMessage.onEnded], RECORD -346). A second delete
 *   ends the first's bar, which writes the first. A failed write brings the row back with "Couldn't delete track." above
 *   the list. Never for a track still recording.
 * - **Rename** (-339; Forager -2309): the prompt, then the typed text to Forager's shared `RenameTrackUseCase` (trimmed; blank is
 *   no name); a failed write asks again with the typed text kept and "Couldn't rename track." in the prompt (2026-12-08).
 * - **Share** (-338 Q8, Q9): the file written; the partial-file line in the bar before the share sheet; the file removed
 *   whatever the sheet reports; a file that could not be written, or a sheet that could not open, says so in the bar.
 */
class JournalState(
    private val source: JournalTrackSource,
    val actions: JournalActions,
    private val messages: FrameMessages,
    /** Internal for the wiring test (N3 of the 2026-12-14 review): the app's share seam must be the Journal's guard. */
    internal val share: FrameShare,
    internal val remover: SharedFileRemover,
    private val prompt: RenamePrompt?,
    val texts: JournalTexts,
    private val scope: CoroutineScope,
    private val log: (String) -> Unit = { println("JOURNAL: $it") },
    /** Where a GPX file is made and written (the review's S4): off the main thread; the share sheet stays on [scope]'s. */
    private val writeContext: CoroutineContext = Dispatchers.Default,
    /**
     * A value each time a recording starts or a recording's end is stored, anywhere in the process (Android's `TrackEnds`
     * report; the follow-up's recording item). Read by [followRecording] while the page is shown.
     */
    private val recordingChanges: Flow<Any?> = emptyFlow(),
    /** The Offline maps part's list and P5's slots (P4); none: the part shows its empty line only. */
    val offline: JournalOffline? = null,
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

    /** The line above the list after a failed delete (a failed rename says so in its prompt). */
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

    /** The generation of the latest read asked for; a dropped read reads again only when it was that latest one. */
    private var latestRead = 0

    /**
     * Reads the list. A read that a later write overtook is dropped and, when no newer read was asked for, followed by exactly
     * one fresh read (the follow-up's S1), so the list catches up: last read wins, and no read repeats itself without a write
     * in between.
     */
    fun load(): Job {
        val asked = ++generation
        latestRead = asked
        return scope.launch {
            source.tracks()
                .onSuccess { all ->
                    if (asked == generation) {
                        tracks = all.sortedByDescending { it.startedAtEpochMillis }
                    } else if (asked == latestRead) {
                        log("A read overtaken by a write was dropped; reading again")
                        load()
                    } else {
                        log("A read older than a later read was dropped")
                    }
                }
                .onFailure { log("Couldn't load tracks: $it") }
        }
    }

    /**
     * Follows the recording while the page is shown (the follow-up's recording item): each value from [recordingChanges] reads
     * the list again through [load], so a recording that ends elsewhere (the holder's halt) turns its row from "recording"
     * to its figures and one that starts adds its row, without leaving the tab. Android reloads Records the same way, on the
     * service's report that it stored a track's end (TrackRecordingViewModel.kt:376-379, :424-425 at c38f2f5e2). Through
     * [load], last read wins: an older read answering late is dropped. Returns only when cancelled.
     */
    suspend fun followRecording() {
        recordingChanges.collect {
            log("A recording started or its end was stored; reading again")
            load()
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
                    // The follow-up's S1: the list read again after a written delete, so anything else changed meanwhile shows.
                    load()
                }
                .onFailure { error ->
                    log("Couldn't delete track '$trackId': $error")
                    errorMessage = DELETE_FAILED
                }
            committing = committing - trackId
        }
        return job
    }

    /** Bumped by every rename asked for: only the latest one's prompt may come back after a failure. */
    private var renameSession = 0

    fun rename(trackId: String) {
        val writer = actions.rename ?: return
        val ask = prompt ?: return
        val track = track(trackId) ?: return
        val placeholder = texts.dateTime(track.startedAtEpochMillis)
        val session = ++renameSession
        // The owner, 2026-12-08: "Keep the prompt open, error inside (Recommended)". Apple's alert closes on Save, so a failed
        // write asks again at once, the typed text kept and "Couldn't rename track." as the alert's message, unless (the
        // follow-up's S2) the track is gone (deleted under the prompt: nothing to rename, its row already gone, the list read
        // again), it has left the list, or another track's rename was asked for since (its prompt is the one open).
        fun attempt(typed: String) {
            scope.launch {
                writer.rename(trackId, typed)
                    .onSuccess { load() }
                    .onFailure { error ->
                        log("Couldn't rename track '$trackId': $error")
                        when {
                            error is TrackGone -> load()
                            track(trackId) == null || trackId in hidden -> log("Not asked again: the track has left the list")
                            session != renameSession -> log("Not asked again: another rename's prompt is open")
                            else -> ask.ask(typed, placeholder, RENAME_FAILED, ::attempt)
                        }
                    }
            }
        }
        ask.ask(track.name.orEmpty(), placeholder, null, ::attempt)
    }

    /** True from Share until the share sheet answers (or the file fails): a second Share meanwhile starts nothing. */
    private var shareOpen = false

    fun share(trackId: String) {
        val writer = actions.gpx ?: return
        val track = track(trackId) ?: return
        if (sharing != null || shareOpen) return
        shareOpen = true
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
                    shareOpen = false
                    log("Couldn't write the GPX file for track '$trackId': ${file.error}")
                    messages.post(FrameMessage(GPX_NOT_WRITTEN, withDismiss = true, duration = FrameMessageDuration.UNTIL_DISMISSED))
                }
                is GpxFile.Written -> {
                    if (file.fullRecordMissing) {
                        messages.post(FrameMessage(PARTIAL_GPX_MESSAGE, withDismiss = true, duration = FrameMessageDuration.LONG))
                    }
                    // Answered once, whichever comes first: the sheet's own answer, or a seam that threw (F3, RECORD -374), so
                    // Share is never left dead for the process and the file never left until the next sweep.
                    var answered = false
                    val finish = { result: FrameShareResult ->
                        if (!answered) {
                            answered = true
                            shareOpen = false
                            remover.remove(file.path)
                            if (result == FrameShareResult.FAILED) {
                                log("The share sheet could not open for '${file.path}'.")
                                messages.post(FrameMessage(SHARING_FAILED, withDismiss = true, duration = FrameMessageDuration.LONG))
                            }
                        }
                    }
                    try {
                        share.shareFile(file.path, finish)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Throwable) {
                        log("The share seam threw for '${file.path}': $e")
                        finish(FrameShareResult.FAILED)
                    }
                }
            }
        }
    }
}
