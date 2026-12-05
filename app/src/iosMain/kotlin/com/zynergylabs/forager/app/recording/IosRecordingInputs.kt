package com.zynergylabs.forager.app.recording

import com.zynergylabs.forager.app.domain.ElapsedRealtimeClock
import com.zynergylabs.forager.app.domain.FixProvider
import com.zynergylabs.forager.app.domain.PressureProvider
import com.zynergylabs.forager.app.domain.PressureReading
import com.zynergylabs.forager.app.domain.RecordingFixListener
import com.zynergylabs.forager.app.domain.RecordingLog
import com.zynergylabs.forager.app.domain.model.TrackPoint
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import platform.Foundation.NSProcessInfo

// The inputs the iOS holder gives a RecordingSession that are not the location adapter or the repositories (dispatch
// 2026-12-05-recording-session-ios; report docs/audits/2026-12-05-recording-session-ios.md, section 2).

/**
 * No barometer in this piece: one `null`, then complete, as Android's provider does on a phone without one, so the session
 * logs it once and the walk's heights are read from smoothed GPS. `CMAltimeter` is a later piece (report, section 2).
 */
internal object NoBarometer : PressureProvider {
    override val readings: Flow<PressureReading?> = flowOf(null)
}

/**
 * The system uptime in nanoseconds, the clock `CMAltimeter`'s readings are stamped on (inferred from Apple's documentation;
 * to be checked when the barometer comes). With [NoBarometer] it stamps nothing.
 */
internal val systemUptimeClock = ElapsedRealtimeClock { (NSProcessInfo.processInfo.systemUptime * 1_000_000_000.0).toLong() }

/** The watches are J's and K's: until then every call does nothing and asks for no evaluation. */
internal object NoWatches : RecordingFixListener {
    override fun returnOnFix(point: TrackPoint, provider: FixProvider) = Unit
    override fun sundownOnFix(point: TrackPoint, provider: FixProvider): Boolean = false
    override fun backByOnFix(point: TrackPoint, provider: FixProvider): Boolean = false
    override fun wayHomeOnFix(point: TrackPoint, provider: FixProvider) = Unit
    override fun returnOnKeptPoint(point: TrackPoint) = Unit
    override fun wayHomeOnKeptPoint(trackId: String, point: TrackPoint) = Unit
    override fun recordingLineOnKeptPoint(trackId: String, point: TrackPoint) = Unit
}

/** The session's two log lines, printed under the holder's name, as the location adapter prints its own. */
internal object PrintedRecordingLog : RecordingLog {
    override fun info(message: String) = println("IosRecording: $message")
    override fun warn(message: String, error: Throwable?) = println("IosRecording: WARN $message${error?.let { " ($it)" } ?: ""}")
}

/**
 * The session's log on iOS, with its one line that is not true here reworded (RECORD -311): the shared session says "No
 * barometer on this phone" when the provider gives none, but almost every iPhone has one and [NoBarometer] only means it is
 * not read yet (`CMAltimeter` is a later piece, before the release). Every other line passes through unchanged.
 */
internal class IosWordedRecordingLog(private val log: RecordingLog) : RecordingLog {
    override fun info(message: String) = log.info(
        if (message.startsWith(SHARED_NO_BAROMETER)) IOS_NO_BAROMETER + message.removePrefix(SHARED_NO_BAROMETER) else message,
    )

    override fun warn(message: String, error: Throwable?) = log.warn(message, error)

    companion object {
        /** The start of the shared session's line (RecordingSession.launchBarometer at Forager 2e4199692). */
        const val SHARED_NO_BAROMETER = "No barometer on this phone;"
        const val IOS_NO_BAROMETER = "Barometer not read yet on iOS (CMAltimeter is a later piece);"
    }
}
