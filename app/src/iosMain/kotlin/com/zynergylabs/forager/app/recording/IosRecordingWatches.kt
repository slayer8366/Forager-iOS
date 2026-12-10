package com.zynergylabs.forager.app.recording

import com.zynergylabs.forager.app.alert.IosAlertDelivery
import com.zynergylabs.forager.app.domain.BackByWatch
import com.zynergylabs.forager.app.domain.FixProvider
import com.zynergylabs.forager.app.domain.LocationFix
import com.zynergylabs.forager.app.domain.RecordingFixListener
import com.zynergylabs.forager.app.domain.ReturnWatch
import com.zynergylabs.forager.app.domain.SundownWatch
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.domain.model.TrackRecordingMode
import kotlin.concurrent.Volatile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * The iOS recording's [RecordingFixListener], as Android's `RecordingWatches` (dispatch 2026-12-05-off-track-alert-ios;
 * report `docs/audits/2026-12-05-off-track-alert-ios.md`, 1.3): every raw fix and every kept point to the shared
 * [ReturnWatch], which decides the off-track alert and hands it to [IosAlertDelivery].
 *
 * Step 2 (RECORD -326): `sundownOnFix` and `backByOnFix` to the shared watches, now in `:shared`. The way-home calls and
 * the recording line ([recordingLineOnKeptPoint]) still do nothing: no way-home watch on iOS, and the line is the screen's.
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
    /** Step 2 (RECORD -326): the shared sundown and Back by watches, begun, fed, ticked and ended with each recording. */
    val sundown: SundownWatch,
    val backBy: BackByWatch,
    private val log: (String) -> Unit = { println("IosRecordingWatches: $it") },
) : RecordingFixListener {

    @Volatile private var running: String? = null

    /** The track being recorded, or null: what an answer to Back by is routed by ([com.zynergylabs.forager.app.alert.BackByResponses]). */
    val recordingTrackId: String? get() = running

    private val recordingTrackFlow = MutableStateFlow<String?>(null)

    /** The same, as state a screen collects (step 2's screen: the evening lines and Back by's section show while recording). */
    val recordingTrack: StateFlow<String?> = recordingTrackFlow.asStateFlow()

    private val storedEnds = MutableStateFlow<String?>(null)

    /**
     * The last track whose end the holder stored, as Android's `TrackEnds` (dispatch 2026-10-21-02): reported only after the
     * end's write succeeded, so a reload it starts never finds the track still open (the Journal's follow-up). A failed write
     * reports nothing; the holder logs it.
     */
    val trackEnds: StateFlow<String?> = storedEnds.asStateFlow()

    /** The holder stored the end of [trackId]. Call only after the write has succeeded. */
    fun reportEnded(trackId: String) {
        storedEnds.value = trackId
    }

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
        // The service's order: the return watch, then sundown, then Back by (TrackRecordingService.kt:181 to :183).
        sundown.begin(trackId)
        backBy.begin(trackId)
        running = trackId
        recordingTrackFlow.value = trackId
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
        // The service's stopRecording order: return, sundown, Back by (whose end cancels a pending Back by), then the
        // delivered alerts taken down.
        sundown.end(trackId)
        backBy.end(trackId)
        if (wasFor) {
            running = null
            recordingTrackFlow.value = null
            delivery.removeRecordingAlerts()
        }
    }

    /** One sundown evaluation; anything but a cancellation is logged and dropped, as the service's `tickSundown`. */
    suspend fun tickSundown() = guardTick("A sundown evaluation") { sundown.tick() }

    /** One Back by evaluation, as the service's `tickBackBy`. */
    suspend fun tickBackBy() = guardTick("A back-by evaluation") { backBy.tick() }

    private suspend fun guardTick(what: String, tick: suspend () -> Unit) {
        try {
            tick()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log("WARN $what failed; the next tick tries again. ($e)")
        }
    }

    /** Published first, so a return watch that throws (the session logs and drops it) does not cost the dot its fix. */
    override fun returnOnFix(point: TrackPoint, provider: FixProvider) {
        if (publishing) publishedFixes.tryEmit(point.toUpdate(provider))
        returnWatch.onFix(point, provider)
    }

    override fun returnOnKeptPoint(point: TrackPoint) = returnWatch.onKeptPoint(point)

    override fun sundownOnFix(point: TrackPoint, provider: FixProvider): Boolean = sundown.onFix(point, provider)

    override fun backByOnFix(point: TrackPoint, provider: FixProvider): Boolean = backBy.onFix(point, provider)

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
