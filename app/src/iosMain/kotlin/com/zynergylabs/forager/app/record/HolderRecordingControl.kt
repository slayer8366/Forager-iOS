package com.zynergylabs.forager.app.record

import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.domain.model.TrackRecordingMode
import com.zynergylabs.forager.app.recording.IosRecording
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map

/** The record screen's [RecordingControl] over the recording holder, through its public members only. */
class HolderRecordingControl(private val holder: IosRecording) : RecordingControl {
    override val recordingTrackId: StateFlow<String?> get() = holder.recordingTrackId
    override val halts: StateFlow<List<String>> get() = holder.halts

    /** `IosRecording.fixes` (K's, RECORD -319, -325) as the points the way back is worked out from. */
    override val fixes: Flow<TrackPoint> = holder.fixes.map {
        TrackPoint(
            lat = it.lat,
            lng = it.lng,
            altitude = it.altitude,
            accuracyMeters = it.accuracyMeters,
            timestampEpochMillis = it.timestampEpochMillis,
            speedMetersPerSecond = it.speedMetersPerSecond,
            speedAccuracyMetersPerSecond = it.speedAccuracyMetersPerSecond,
        )
    }

    override suspend fun start(mode: TrackRecordingMode): Result<Track> = holder.start(mode)

    override suspend fun stop(): Result<Unit> = holder.stop()
}
