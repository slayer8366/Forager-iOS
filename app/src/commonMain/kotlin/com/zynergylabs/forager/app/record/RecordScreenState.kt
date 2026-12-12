package com.zynergylabs.forager.app.record

import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.domain.model.ReturnToStartInfo

/**
 * What the record screen shows (proposal 2.3's table, with RECORD -305 answers 2, 3 and 8 and Forager -2293).
 *
 * - [recordingTrackId]: the holder's recording, or `null`. Record shows the filled red badge while it is set.
 * - [stopSheetShown]: a tap on Stop raised the sheet ("Confirm from the bottom").
 * - [returning], [offTrack]: the shared `ReturnWatch`'s, for this recording only.
 * - [arrivedHeld]: the return ended by arrival and the display holds "Arrived" (Android's `ARRIVAL_HOLD_MILLIS`).
 * - [exitPromptShown]: "Exit navigation?" is up; only ever during a return, never while "Arrived" is held.
 * - [returnToStart]: bearing, distance and height to the start from the newest fix, for Return's label.
 * - [wayBack]: the line, dot and distance while returning.
 */
data class RecordScreenState(
    val recordingTrackId: String? = null,
    val stopSheetShown: Boolean = false,
    val returning: Boolean = false,
    val offTrack: Boolean = false,
    val arrivedHeld: Boolean = false,
    val exitPromptShown: Boolean = false,
    val returnToStart: ReturnToStartInfo? = null,
    val wayBack: WayBackView? = null,
    /** Where the arrival ring stands while "Arrived" is held: the start (Android's `arrivedAt`); else `null`. */
    val arrivedAt: LatLng? = null,
    /** A Record tap is starting a recording (permission prompts, the start's write): further taps wait (review S6). */
    val starting: Boolean = false,
    /** No read of the recording's track has worked and three in a row have failed (review S4, [TrackReadStatus]). */
    val trackNotRead: Boolean = false,
) {
    val isRecording: Boolean get() = recordingTrackId != null

    /** The navigation display is up: during a return, and while "Arrived" is held. */
    val navigationShown: Boolean get() = returning || arrivedHeld

    /** Return takes a tap only once there is a recording to return to. */
    val returnEnabled: Boolean get() = isRecording

    val recordLabel: String get() = recordControlLabel(isRecording)

    val returnLabel: String get() = returnControlLabel(isReturning = returning, isRecording = isRecording, info = returnToStart, trackNotRead = trackNotRead)
}
