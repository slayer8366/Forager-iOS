package com.zynergylabs.forager.app.recording

import com.zynergylabs.forager.app.domain.ElapsedRealtimeClock
import com.zynergylabs.forager.app.domain.FixProvider
import com.zynergylabs.forager.app.domain.PressureProvider
import com.zynergylabs.forager.app.domain.RecordingFixListener
import com.zynergylabs.forager.app.domain.RecordingLog
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.sensor.IosPressureProvider
import platform.Foundation.NSProcessInfo

// The inputs the iOS holder gives a RecordingSession that are not the location adapter or the repositories (dispatch
// 2026-12-05-recording-session-ios; report docs/audits/2026-12-05-recording-session-ios.md, section 2).

/**
 * The system uptime in nanoseconds. `CMAltimeter`'s readings are stamped on it by an Apple engineer's informal word, not by
 * a documented contract (docs/audits/2026-12-05-barometer-ios.md, section 2); [IosPressureProvider] logs the first
 * reading's age on it so an iPhone shows whether that holds.
 */
internal val systemUptimeClock = ElapsedRealtimeClock { (NSProcessInfo.processInfo.systemUptime * 1_000_000_000.0).toLong() }

/**
 * The recording's barometer: [IosPressureProvider] over Core Motion (dispatch 2026-12-05-barometer-ios; RECORD -311). With
 * no altimeter, no `NSMotionUsageDescription` in the Info.plist, a denied or restricted motion permission, or a Core Motion
 * error it emits one `null`, Android's no-barometer path. The name is the stand-in's it replaces, kept only because
 * `IosRecording.kt`'s constructor names it and that file is K's while K's work runs (RECORD -314): a one-word rename there
 * for whoever next edits it. Declared after [systemUptimeClock], which the provider's constructor reads.
 */
internal val NoBarometer: PressureProvider = IosPressureProvider()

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
 * barometer on this phone" when the provider gives none, but almost every iPhone has one, and on iOS a `null` also means the
 * motion permission or its Info.plist key is missing, or Core Motion failed; [IosPressureProvider]'s own line says which.
 * Every other line passes through unchanged.
 */
internal class IosWordedRecordingLog(private val log: RecordingLog) : RecordingLog {
    override fun info(message: String) = log.info(
        if (message.startsWith(SHARED_NO_BAROMETER)) IOS_NO_BAROMETER + message.removePrefix(SHARED_NO_BAROMETER) else message,
    )

    override fun warn(message: String, error: Throwable?) = log.warn(message, error)

    companion object {
        /** The start of the shared session's line (RecordingSession.launchBarometer at Forager 2e4199692). */
        const val SHARED_NO_BAROMETER = "No barometer on this phone;"
        const val IOS_NO_BAROMETER = "No barometer readings on iOS (no altimeter, no motion permission or a Core Motion error; IosPressureProvider's line says which);"
    }
}
