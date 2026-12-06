package com.zynergylabs.forager.app.recording

import com.zynergylabs.forager.app.alert.IosAlertDelivery
import com.zynergylabs.forager.app.domain.FixProvider
import com.zynergylabs.forager.app.domain.LocationFix
import com.zynergylabs.forager.app.domain.RecordingFixListener
import com.zynergylabs.forager.app.domain.ReturnWatch
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.domain.model.TrackRecordingMode
import kotlin.concurrent.Volatile
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * The iOS recording's [RecordingFixListener], as Android's `RecordingWatches` (dispatch 2026-12-05-off-track-alert-ios;
 * report `docs/audits/2026-12-05-off-track-alert-ios.md`, 1.3): every raw fix and every kept point to the shared
 * [ReturnWatch], which decides the off-track alert and hands it to [IosAlertDelivery].
 *
 * The other five calls do nothing, answering `false` where asked, as the listener's contract allows an iOS holder: the
 * sundown, Back-by and way-home watches are Android `app/` code, not shared (report 1.1, 1.5 O1), and the recording line
 * ([recordingLineOnKeptPoint]) is the screen's, not the alert's.
 *
 * [begin] and [end] are the service's calls around a recording (`TrackRecordingService.kt:181`, `:324` to `:331`): the
 * holder calls [begin] before the session's jobs launch and [end] once the job is joined, before the flush.
 *
 * [fixes] (the planner, RECORD -319): every raw fix the session hands this listener, between [begin] and [end], as the
 * [LocationFix.Update] it came from, so the frame's dot and the way back read one source during a recording.
 */
class IosRecordingWatches(
    val returnWatch: ReturnWatch,
    private val delivery: IosAlertDelivery,
) : RecordingFixListener {

    private val publishedFixes = MutableSharedFlow<LocationFix.Update>(
        extraBufferCapacity = FIX_BUFFER,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    @Volatile private var publishing = false

    /**
     * The recording's raw fixes, as the session receives them, while a recording runs (RECORD -319). No replay: a
     * collector that starts late, or after the recording, is never handed an old fix as if it were now; the next one
     * comes within about a second. A slow collector loses the oldest, never blocks the session.
     */
    val fixes: SharedFlow<LocationFix.Update> = publishedFixes.asSharedFlow()

    fun begin(trackId: String, mode: TrackRecordingMode) {
        returnWatch.begin(trackId, mode)
        publishing = true
    }

    /**
     * Ends the watch for [trackId] and takes its off-track alert down (RECORD -801: a recording that has ended has no
     * track to be off). A late end for a track the watch is not for changes nothing, as [ReturnWatch.end].
     */
    fun end(trackId: String) {
        val wasFor = returnWatch.state.value.trackId == trackId
        if (wasFor) publishing = false
        returnWatch.end(trackId)
        if (wasFor) delivery.removeRecordingAlerts()
    }

    /** Published first, so a return watch that throws (the session logs and drops it) does not cost the dot its fix. */
    override fun returnOnFix(point: TrackPoint, provider: FixProvider) {
        publishedFixes.tryEmit(point.toUpdate(provider)) // PLANT: never merged, published outside begin and end
        returnWatch.onFix(point, provider)
    }

    override fun returnOnKeptPoint(point: TrackPoint) = returnWatch.onKeptPoint(point)

    override fun sundownOnFix(point: TrackPoint, provider: FixProvider): Boolean = false

    override fun backByOnFix(point: TrackPoint, provider: FixProvider): Boolean = false

    override fun wayHomeOnFix(point: TrackPoint, provider: FixProvider) = Unit

    override fun wayHomeOnKeptPoint(trackId: String, point: TrackPoint) = Unit

    override fun recordingLineOnKeptPoint(trackId: String, point: TrackPoint) = Unit
}

/** Room for a collector to fall behind by, in fixes (about a second each), before the oldest is dropped. */
private const val FIX_BUFFER = 64

/** The inverse of the shared `LocationFix.Update.toTrackPoint()`, which carries every field of the update across. */
private fun TrackPoint.toUpdate(provider: FixProvider) = LocationFix.Update(
    lat = lat,
    lng = lng,
    altitude = altitude,
    accuracyMeters = accuracyMeters,
    timestampEpochMillis = timestampEpochMillis,
    provider = provider,
    speedMetersPerSecond = speedMetersPerSecond,
    speedAccuracyMetersPerSecond = speedAccuracyMetersPerSecond,
)
