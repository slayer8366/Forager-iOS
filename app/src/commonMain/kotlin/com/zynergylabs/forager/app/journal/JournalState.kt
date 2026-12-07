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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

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
) {
    var part by mutableStateOf(JournalPart.TRACKS)

    /** Every track, newest first; `null` until a read has succeeded. */
    var tracks: List<Track>? by mutableStateOf(null)
        private set

    /** Rows hidden while their delete is pending or being written. */
    var hidden: Set<String> by mutableStateOf(emptySet())
        private set

    /** The line above the list after a failed delete or rename. */
    var errorMessage: String? by mutableStateOf(null)
        private set

    /** The track whose file is being written for Share (its button shows a spinner meanwhile). */
    var sharing: String? by mutableStateOf(null)
        private set

    /** Whether the sheet's "Details" fold is open: one flag for every track sheet in the process (Android's `LocalTrackDetailsFold`). */
    var detailsOpen by mutableStateOf(false)

    private var pending: Pair<String, FrameMessageHandle>? = null

    /** The tracks the list shows. */
    val shown: List<Track>? get() = tracks?.filter { it.id !in hidden }

    fun track(id: String): Track? = tracks?.firstOrNull { it.id == id }

    fun canDelete(track: Track): Boolean = actions.delete != null && track.endedAtEpochMillis != null
    fun canRename(): Boolean = actions.rename != null && prompt != null
    fun canShare(): Boolean = actions.gpx != null

    fun load(): Job = scope.launch {
        source.tracks()
            .onSuccess { all -> tracks = all.sortedByDescending { it.startedAtEpochMillis } }
            .onFailure { log("Couldn't load tracks: $it") }
    }

    fun delete(trackId: String) {
        val writer = actions.delete ?: return
        val track = track(trackId) ?: return
        if (track.endedAtEpochMillis == null || trackId in hidden) return
        pending?.second?.dismiss()
        hidden = hidden + trackId
        errorMessage = null
        val handle = messages.post(
            FrameMessage(
                text = TRACK_DELETED,
                actionLabel = UNDO,
                onAction = { undo(trackId) },
                duration = FrameMessageDuration.LONG,
                onEnded = { commit(trackId, writer) },
            ),
        )
        pending = trackId to handle
    }

    private fun undo(trackId: String) {
        if (pending?.first == trackId) pending = null
        hidden = hidden - trackId
    }

    private fun commit(trackId: String, writer: TrackDelete) {
        if (pending?.first == trackId) pending = null
        scope.launch {
            writer.delete(trackId)
                .onSuccess {
                    tracks = tracks?.filter { it.id != trackId }
                    hidden = hidden - trackId
                }
                .onFailure { error ->
                    log("Couldn't delete track '$trackId': $error")
                    hidden = hidden - trackId
                    errorMessage = DELETE_FAILED
                }
        }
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
                writer.write(track)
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
