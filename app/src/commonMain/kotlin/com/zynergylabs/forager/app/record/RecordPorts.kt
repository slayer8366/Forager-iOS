package com.zynergylabs.forager.app.record

import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.LocationFix
import com.zynergylabs.forager.app.domain.model.TrackRecordingMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

// The record screen's narrow interfaces (docs/audits/2026-12-05-record-screen-ios.md, section 11.1). Each is met by a small
// adapter over the thing that owns it: the recording holder, Core Location, K's notification reader, the shared
// abandoned-track sweep, the frame's message bar. The screen's logic depends on these only.

/** The recording holder, as the screen uses it (met by an adapter over `IosRecording`). */
interface RecordingControl {
    val recordingTrackId: StateFlow<String?>

    /** Tracks whose recording ended because location was lost, oldest first. */
    val halts: StateFlow<List<String>>

    /**
     * The running recording's raw fixes, nothing between recordings (RECORD -319: `IosRecording.fixes`, no replay). The dot
     * reads these; the way back takes the ones that pass Android's gate (review S5).
     */
    val fixes: Flow<LocationFix.Update>

    suspend fun start(mode: TrackRecordingMode): Result<Track>

    /** Ends the recording; a failure means the track's end was not written (the recording itself has stopped). */
    suspend fun stop(): Result<Unit>

    /**
     * Writes [trackId]'s end again, at [endedAtEpochMillis] (the time of the Stop, as Android's retry,
     * `TrackRecordingEndFailures.kt:57`), after a [stop] whose end failed (review S2): `endIfOpen`, so an end already there stays.
     */
    suspend fun endAgain(trackId: String, endedAtEpochMillis: Long): Result<Unit>
}

/** What Core Location says about location for Forager, in the screen's terms (section 3's table). */
enum class LocationState {
    NOT_DETERMINED,
    DENIED,
    RESTRICTED,

    /** Location Services is off for the whole iPhone. */
    SERVICES_OFF,
    ALLOWED_PRECISE,

    /** Allowed, with Precise Location off for Forager. */
    ALLOWED_REDUCED,
}

interface LocationAccess {
    fun state(): LocationState

    /** Shows the system's While Using prompt and returns the state once the person has answered. */
    suspend fun requestWhenInUse(): LocationState

    /** The one-time full-accuracy prompt whose reason line is the Info.plist's value for [purposeKey]; true if granted. */
    suspend fun requestPreciseOnce(purposeKey: String): Boolean
}

/**
 * Forager's notifications as the screen needs them: asked yet, off (W7), or allowed. [UNKNOWN] when the system gives no
 * answer: neither prompted for nor told as off, since W7 would then say more than is known.
 */
enum class NotificationState { NOT_DETERMINED, ALLOWED, OFF, UNKNOWN }

/** Forager's notification authorization (RECORD -313, U6: K's reader, met by an adapter). */
interface NotificationAccess {
    suspend fun state(): NotificationState

    /** The system's notification prompt; the recording never waits on it for anything but ordering. */
    suspend fun request()
}

/**
 * Ends the tracks an earlier process left open (the process's one sweep, RECORD -346, -348). The ids of the tracks it ended,
 * never one started in this process; a failure when the sweep could not run (review S7: never shown as "none ended").
 */
fun interface AbandonedTracks {
    suspend fun endLeftOpen(): Result<List<String>>
}

/** A button on a message bar item and what it does. */
enum class MessageAction { OPEN_SETTINGS, OPEN_NOTIFICATION_SETTINGS }

/**
 * One message bar item. [staysUntilDismissed] for something that stopped while the person may not have been looking;
 * otherwise the bar's ordinary timing.
 */
data class MessageItem(
    val text: String,
    val action: MessageAction? = null,
    val staysUntilDismissed: Boolean = false,
) {
    val buttonLabel: String? get() = action?.let { RecordWords.W1_SETTINGS }
}

/** A bar that was posted: [withdraw] takes it down, showing or still waiting; nothing once it has gone. */
fun interface PostedMessage {
    fun withdraw()
}

/** The frame's message bar post call (section 11.2, seam 3); the bar posted, to withdraw it later (the second review's F1). */
fun interface MessagePost {
    fun post(item: MessageItem): PostedMessage
}

/** Flags kept across launches. */
interface OnceFlags {
    fun isSet(name: String): Boolean

    fun set(name: String)

    fun clear(name: String)
}

/** Opens Forager's pages in the iPhone's Settings. */
interface SettingsOpener {
    fun openAppSettings()

    fun openNotificationSettings()
}
