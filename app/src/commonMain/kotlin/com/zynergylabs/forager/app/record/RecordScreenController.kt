package com.zynergylabs.forager.app.record

import com.zynergylabs.forager.app.domain.ReturnWatch
import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.domain.model.TrackRecordingMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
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
 * Nothing here starts a recording but [tapRecord]. [start] begins watching the holder, the watch and the positions, and
 * runs the abandoned-track sweep once (W5). [positions] is the frame's position source, the same fixes the dot is drawn
 * from; [readTrack] reads a track with its stored points.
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
    private val positions: Flow<TrackPoint>,
    private val readTrack: suspend (String) -> Track?,
    private val scope: CoroutineScope,
    private val arrivalHoldMillis: Long = ARRIVAL_HOLD_MILLIS,
) {

    // T (report section 11.3): a stub that compiles and does nothing; every behaviour test is predicted red.
    private val mutableState = MutableStateFlow(RecordScreenState())
    val state: StateFlow<RecordScreenState> = mutableState.asStateFlow()

    fun start() = Unit

    suspend fun tapRecord() = Unit

    suspend fun confirmStop() = Unit

    fun keepRecording() = Unit

    fun tapReturn() = Unit

    fun tapNavigationExit() = Unit

    fun confirmExit() = Unit

    fun keepNavigating() = Unit

    fun onMessageAction(action: MessageAction) = Unit

    companion object {
        /** The flag that W6 has been shown on this iPhone. */
        const val W6_SHOWN = "record.w6-shown"
    }
}
