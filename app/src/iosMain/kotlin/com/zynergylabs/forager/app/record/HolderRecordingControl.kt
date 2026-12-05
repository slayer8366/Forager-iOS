package com.zynergylabs.forager.app.record

import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackRecordingMode
import com.zynergylabs.forager.app.recording.IosRecording
import kotlinx.coroutines.flow.StateFlow

/** The record screen's [RecordingControl] over the recording holder, through its public members only. */
class HolderRecordingControl(private val holder: IosRecording) : RecordingControl {
    override val recordingTrackId: StateFlow<String?> get() = holder.recordingTrackId
    override val halts: StateFlow<List<String>> get() = holder.halts

    override suspend fun start(mode: TrackRecordingMode): Result<Track> = holder.start(mode)

    override suspend fun stop(): Result<Unit> = holder.stop()
}
