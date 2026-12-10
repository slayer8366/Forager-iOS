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
class HolderRecordingControl(private val holder: IosRecording, private val tracks: TrackRepository) : RecordingControl {
    override val recordingTrackId: StateFlow<String?> get() = holder.recordingTrackId
    override val halts: StateFlow<List<String>> get() = holder.halts

    /** `IosRecording.fixes` (K's, RECORD -319, -325). */
    override val fixes: Flow<LocationFix.Update> get() = holder.fixes

    override suspend fun start(mode: TrackRecordingMode): Result<Track> = holder.start(mode)

    override suspend fun stop(): Result<Unit> = holder.stop()

    /**
     * The end written again after a Stop whose end failed (review S2), at the track's last stored point (its start with none),
     * as the shared abandoned-track sweep ends a track; `endIfOpen`, so an end already written stays.
     */
    override suspend fun endAgain(trackId: String, endedAtEpochMillis: Long): Result<Unit> = try {
        val track = tracks.getById(trackId).getOrThrow()
        if (track != null) {
            val lastPoint = tracks.getFullRecord(trackId).getOrThrow().maxOfOrNull { it.point.timestampEpochMillis }
            tracks.endIfOpen(trackId, maxOf(lastPoint ?: track.startedAtEpochMillis, track.startedAtEpochMillis)).getOrThrow()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        Result.failure(e)
    }
}
