package com.zynergylabs.forager.app.recording

import com.zynergylabs.forager.app.alert.IosAlertDelivery
import com.zynergylabs.forager.app.domain.FixProvider
import com.zynergylabs.forager.app.domain.RecordingFixListener
import com.zynergylabs.forager.app.domain.ReturnWatch
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.domain.model.TrackRecordingMode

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
 * holder calls [begin] before the session's jobs launch and [end] after its stop has flushed.
 */
class IosRecordingWatches(
    val returnWatch: ReturnWatch,
    private val delivery: IosAlertDelivery,
) : RecordingFixListener {

    fun begin(trackId: String, mode: TrackRecordingMode) = returnWatch.begin(trackId, mode)

    /**
     * Ends the watch for [trackId] and takes its off-track alert down (RECORD -801: a recording that has ended has no
     * track to be off). A late end for a track the watch is not for changes nothing, as [ReturnWatch.end].
     */
    fun end(trackId: String) {
        val wasFor = returnWatch.state.value.trackId == trackId
        returnWatch.end(trackId)
        if (wasFor) delivery.removeRecordingAlerts()
    }

    override fun returnOnFix(point: TrackPoint, provider: FixProvider) = returnWatch.onFix(point, provider)

    override fun returnOnKeptPoint(point: TrackPoint) = returnWatch.onKeptPoint(point)

    override fun sundownOnFix(point: TrackPoint, provider: FixProvider): Boolean = false

    override fun backByOnFix(point: TrackPoint, provider: FixProvider): Boolean = false

    override fun wayHomeOnFix(point: TrackPoint, provider: FixProvider) = Unit

    override fun wayHomeOnKeptPoint(trackId: String, point: TrackPoint) = Unit

    override fun recordingLineOnKeptPoint(trackId: String, point: TrackPoint) = Unit
}
