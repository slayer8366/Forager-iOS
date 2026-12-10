package com.zynergylabs.forager.app.record

import com.zynergylabs.forager.app.domain.ComputeReturnToStartUseCase
import com.zynergylabs.forager.app.domain.ReturnWatch
import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.domain.model.TrackRecordingMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Android's hold of "Arrived" before the display closes by itself (`TrackRecordingConstants.kt`, RECORD -845). */
const val ARRIVAL_HOLD_MILLIS = 10_000L

/**
 * The record screen's logic (dispatch 2026-12-05-record-screen-ios; report `docs/audits/2026-12-05-record-screen-ios.md`):
 * Record, the Stop sheet, Return and "Exit navigation?", the permission flow (section 3), W5 to W7 and the notification
 * prompt (section 4), and the way back (section 5). The frame's slots draw [state]; every tap comes here.
 *
 * Nothing here starts a recording but [tapRecord]. [start] begins watching the holder, the watch and the recording's fixes, and
 * runs the abandoned-track sweep once (W5). The way back reads the recording's own fixes ([RecordingControl.fixes],
 * RECORD -319), the source the dot reads during a recording; [readTrack] reads a track with its stored points.
 */
class RecordScreenController(
    private val recording: RecordingControl,
    private val location: LocationAccess,
    private val notifications: NotificationAccess,
    private val abandoned: AbandonedTracks,
    private val messages: MessagePost,
    private val flags: OnceFlags,
    private val settings: SettingsOpener,
    private val returnWatch: ReturnWatch,
    private val readTrack: suspend (String) -> Track?,
    private val scope: CoroutineScope,
    private val arrivalHoldMillis: Long = ARRIVAL_HOLD_MILLIS,
) {
    private val mutableState = MutableStateFlow(RecordScreenState())
    val state: StateFlow<RecordScreenState> = mutableState.asStateFlow()

    private val computeReturnToStart = ComputeReturnToStartUseCase()
    private val wayBack = WayBackTracker()
    private var startPoint: Pair<String, TrackPoint>? = null
    private var arrivalHold: Job? = null
    private var started = false

    /** Whether the navigation display is up, changing only when that does (the frame's top card follows it). */
    fun navigationShownFlow(): Flow<Boolean> = state.map { it.navigationShown }.distinctUntilChanged()

    /** Begins watching; runs the abandoned-track sweep once and tells W5 if it ended a track. Call once. */
    fun start() {
        if (started) return
        started = true
        scope.launch {
            val ended = runCatching { abandoned.endLeftOpen() }.getOrDefault(0)
            if (ended > 0) messages.post(MessageItem(RecordWords.W5_CLOSED_DURING_RECORDING, staysUntilDismissed = true))
        }
        scope.launch { watchRecording() }
        scope.launch { watchHalts() }
        scope.launch { watchReturn() }
        scope.launch { recording.fixes.conflate().collect { onPosition(it) } }
    }

    /** Record's tap: the sheet while recording; otherwise the permission flow, then the recording. */
    suspend fun tapRecord() {
        if (state.value.isRecording) {
            mutableState.update { it.copy(stopSheetShown = true) }
            return
        }
        var access = location.state()
        if (access == LocationState.NOT_DETERMINED) access = location.requestWhenInUse()
        when (access) {
            LocationState.NOT_DETERMINED -> return
            LocationState.DENIED -> return messages.post(MessageItem(RecordWords.NEEDS_LOCATION, MessageAction.OPEN_SETTINGS))
            LocationState.RESTRICTED -> return messages.post(MessageItem(RecordWords.W3_RESTRICTED))
            LocationState.SERVICES_OFF -> return messages.post(MessageItem(RecordWords.W2_SERVICES_OFF))
            LocationState.ALLOWED_REDUCED -> if (!location.requestPreciseOnce(RecordWords.PRECISE_PURPOSE_KEY)) {
                return messages.post(MessageItem(RecordWords.W4_PRECISE_DECLINED, MessageAction.OPEN_SETTINGS))
            }
            LocationState.ALLOWED_PRECISE -> Unit
        }
        val notAskedYet = notifications.state() == NotificationState.NOT_DETERMINED
        val track = recording.start(TrackRecordingMode.HIGH_ACCURACY).getOrElse {
            println("RecordScreen: the recording did not start: $it")
            return
        }
        // The notification prompt at the first Record, after the recording has started (-305 answer 4, the owner's word):
        // requested in the same turn as the start completing, not awaited, so the recording does not wait for the answer. The
        // system's alert is modal, so step 2's panel (Back by) cannot be reached under it.
        val asking = if (notAskedYet) scope.launch(start = CoroutineStart.UNDISPATCHED) { notifications.request() } else null
        mutableState.update { it.copy(recordingTrackId = track.id) }
        afterStart(asking)
    }

    /** After the notification prompt's answer (asked in [tapRecord]): W6 once (-313), W7 while notifications are off. */
    private suspend fun afterStart(asking: Job?) {
        asking?.join()
        val told = notifications.state()
        if (!flags.isSet(W6_SHOWN)) {
            flags.set(W6_SHOWN)
            messages.post(MessageItem(RecordWords.W6_SILENCED_OR_FOCUS))
        }
        if (told == NotificationState.OFF) {
            messages.post(MessageItem(RecordWords.W7_NOTIFICATIONS_OFF, MessageAction.OPEN_NOTIFICATION_SETTINGS))
        }
    }

    /** "Stop recording" on the sheet. */
    suspend fun confirmStop() {
        mutableState.update { it.copy(stopSheetShown = false) }
        val ending = state.value.recordingTrackId ?: return
        recording.stop()
        endReturnOf(ending)
    }

    /** "Keep recording", or the sheet swiped away. */
    fun keepRecording() = mutableState.update { it.copy(stopSheetShown = false) }

    /** Return's tap: nothing before a recording; a return; "Exit navigation?" during one; a new return while "Arrived" holds. */
    fun tapReturn() {
        val now = state.value
        val trackId = now.recordingTrackId ?: return
        when {
            now.returning -> mutableState.update { it.copy(exitPromptShown = true) }
            else -> {
                clearArrived()
                wayBack.clear()
                mutableState.update { it.copy(wayBack = null) }
                returnWatch.startReturn(trackId)
            }
        }
    }

    /** The navigation display's X: asks during the return; ends at once while "Arrived" is held (Forager -2293). */
    fun tapNavigationExit() {
        val now = state.value
        when {
            now.returning -> mutableState.update { it.copy(exitPromptShown = true) }
            now.arrivedHeld -> clearArrived()
        }
    }

    /** "Exit": navigation ends, the recording goes on. */
    fun confirmExit() {
        mutableState.update { it.copy(exitPromptShown = false) }
        state.value.recordingTrackId?.let { endReturnOf(it) }
    }

    /** "Keep navigating". */
    fun keepNavigating() = mutableState.update { it.copy(exitPromptShown = false) }

    /** A message bar item's button. */
    fun onMessageAction(action: MessageAction) = when (action) {
        MessageAction.OPEN_SETTINGS -> settings.openAppSettings()
        MessageAction.OPEN_NOTIFICATION_SETTINGS -> settings.openNotificationSettings()
    }

    private suspend fun watchRecording() {
        var previous: String? = null
        recording.recordingTrackId.collect { id ->
            if (previous != null && previous != id) {
                endReturnOf(previous!!)
                startPoint = null
                mutableState.update { it.copy(stopSheetShown = false, returnToStart = null) }
            }
            previous = id
            mutableState.update { it.copy(recordingTrackId = id) }
        }
    }

    private suspend fun watchHalts() {
        val seen = recording.halts.value.toMutableSet()
        recording.halts.collect { halts ->
            halts.filter { it !in seen }.forEach {
                seen += it
                messages.post(MessageItem(RecordWords.LOCATION_LOST, MessageAction.OPEN_SETTINGS, staysUntilDismissed = true))
            }
        }
    }

    private suspend fun watchReturn() {
        returnWatch.state.collect { watch ->
            val mine = watch.trackId != null && watch.trackId == state.value.recordingTrackId
            val wasReturning = state.value.returning
            val returning = mine && watch.isReturning
            val arrivedNow = mine && wasReturning && !watch.isReturning && watch.arrivedAfterReturn
            mutableState.update {
                it.copy(
                    returning = returning,
                    offTrack = returning && watch.isOffTrack,
                    exitPromptShown = it.exitPromptShown && returning,
                    wayBack = if (returning) it.wayBack else null,
                )
            }
            if (!returning) wayBack.clear()
            if (arrivedNow) holdArrived()
        }
    }

    private fun holdArrived() {
        arrivalHold?.cancel()
        mutableState.update { it.copy(arrivedHeld = true) }
        arrivalHold = scope.launch {
            delay(arrivalHoldMillis)
            mutableState.update { it.copy(arrivedHeld = false) }
        }
    }

    private fun clearArrived() {
        arrivalHold?.cancel()
        arrivalHold = null
        mutableState.update { it.copy(arrivedHeld = false) }
    }

    private fun endReturnOf(trackId: String) {
        clearArrived()
        returnWatch.stopReturn(trackId)
        wayBack.clear()
        mutableState.update { it.copy(returning = false, offTrack = false, exitPromptShown = false, wayBack = null) }
    }

    private suspend fun onPosition(current: TrackPoint) {
        val trackId = state.value.recordingTrackId ?: return
        // A failed read is said and this fix skipped; the next fix reads again (the collector must not end on it).
        val track = try {
            readTrack(trackId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            println("RecordScreen: the track could not be read for the way back: $e")
            null
        } ?: return
        val start = startOf(trackId, track) ?: return
        val info = computeReturnToStart(current, start)
        val view = if (state.value.returning) wayBack.next(track, LatLng(current.lat, current.lng)) else null
        mutableState.update {
            if (it.recordingTrackId != trackId) it else it.copy(returnToStart = info, wayBack = if (it.returning) view else null)
        }
    }

    /** The track's first stored point, given to the watch once, as Android's ViewModel gives its start point. */
    private fun startOf(trackId: String, track: Track): TrackPoint? {
        startPoint?.takeIf { it.first == trackId }?.let { return it.second }
        val first = track.points.firstOrNull() ?: return null
        startPoint = trackId to first
        returnWatch.setStartPoint(trackId, first)
        return first
    }

    companion object {
        /** The flag that W6 has been shown on this iPhone. */
        const val W6_SHOWN = "record.w6-shown"
    }
}
