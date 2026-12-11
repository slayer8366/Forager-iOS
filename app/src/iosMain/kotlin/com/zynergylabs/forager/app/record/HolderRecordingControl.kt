package com.zynergylabs.forager.app.record

import com.zynergylabs.forager.app.domain.LocationFix
import com.zynergylabs.forager.app.domain.TrackRepository
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackRecordingMode
import com.zynergylabs.forager.app.recording.IosRecording
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/** The record screen's [RecordingControl] over the recording holder, through its public members only, and the track store. */
class HolderRecordingControl(
    private val holder: IosRecording,
    private val tracks: TrackRepository,
    /**
     * Told when [endAgain] has stored an end: the process's watches' `reportEnded`, which the Journal follows, as Android
     * reports an end stored later (`TrackRecordingEndFailures.kt:59`, `TrackEnds.reportEndedLater`).
     */
    private val reportEnded: (String) -> Unit,
) : RecordingControl {
    override val recordingTrackId: StateFlow<String?> get() = holder.recordingTrackId
    override val halts: StateFlow<List<String>> get() = holder.halts

    /** `IosRecording.fixes` (K's, RECORD -319, -325). */
    override val fixes: Flow<LocationFix.Update> get() = holder.fixes

    override suspend fun start(mode: TrackRecordingMode): Result<Track> = holder.start(mode)

    override suspend fun stop(): Result<Unit> = holder.stop()

    /**
     * The end written again after a Stop whose end failed (review S2), at the time of the Stop, as Android's retry
     * (`TrackRecordingEndFailures.kt:57`, the second review's F4); `endIfOpen`, so an end already written stays, and a track
     * that is gone has nothing to end. An end stored here is reported, so an open Journal turns the row to its figures.
     */
    override suspend fun endAgain(trackId: String, endedAtEpochMillis: Long): Result<Unit> = try {
        if (tracks.endIfOpen(trackId, endedAtEpochMillis).getOrThrow()) reportEnded(trackId)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        Result.failure(e)
    }
}
