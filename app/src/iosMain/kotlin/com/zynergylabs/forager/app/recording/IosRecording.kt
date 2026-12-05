package com.zynergylabs.forager.app.recording

import com.zynergylabs.forager.app.data.ForagerRepositories
import com.zynergylabs.forager.app.domain.CurrentTimeProvider
import com.zynergylabs.forager.app.domain.ElapsedRealtimeClock
import com.zynergylabs.forager.app.domain.EndTrackUseCase
import com.zynergylabs.forager.app.domain.LocationTracker
import com.zynergylabs.forager.app.domain.PressureProvider
import com.zynergylabs.forager.app.domain.RecordTrackPointsUseCase
import com.zynergylabs.forager.app.domain.RecordingLog
import com.zynergylabs.forager.app.domain.RecordingSession
import com.zynergylabs.forager.app.domain.StartTrackUseCase
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackRecordingMode
import com.zynergylabs.forager.app.location.IosLocationTracker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import platform.Foundation.NSDate
import platform.Foundation.NSUUID
import platform.Foundation.timeIntervalSince1970

/**
 * The iOS holder of the shared [RecordingSession] (dispatch 2026-12-05-recording-session-ios; RECORD -310), as Android's
 * `TrackRecordingService` holds it: one recording at a time, each with a session of its own, its three jobs launched in the
 * service's order into one job in the holder's scope. Report: `docs/audits/2026-12-05-recording-session-ios.md`.
 *
 * - [start] makes the track through the shared [StartTrackUseCase] and starts the session. A start while one runs is refused.
 * - [stop] cancels the recording's job, then, from outside it, flushes the ending session and ends the track through the
 *   shared [EndTrackUseCase], as `stopRecording` does, so the last points are written and not cancelled with the job.
 * - The location permission's end stops the recording the same way and is recorded in [halts] for the screen (J).
 *
 * No service on iOS: the recording lives as long as the process (report, section 3). No UI here; J starts and stops it.
 */
class IosRecording internal constructor(
    private val repositories: ForagerRepositories,
    private val locationTracker: LocationTracker,
    private val pressureProvider: PressureProvider,
    private val elapsedRealtime: ElapsedRealtimeClock,
    private val currentTime: CurrentTimeProvider,
    private val idGenerator: () -> String,
    private val log: RecordingLog,
    private val scope: CoroutineScope,
) {
    constructor(repositories: ForagerRepositories) : this(
        repositories = repositories,
        locationTracker = IosLocationTracker(),
        pressureProvider = NoBarometer,
        elapsedRealtime = systemUptimeClock,
        currentTime = { (NSDate().timeIntervalSince1970 * 1_000.0).toLong() },
        idGenerator = { NSUUID().UUIDString },
        log = PrintedRecordingLog,
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
    )

    private class Running(val trackId: String, val session: RecordingSession, val job: Job)

    private val lock = Mutex()
    private var running: Running? = null
    private val startTrack = StartTrackUseCase(repositories.tracks, currentTime, idGenerator)
    private val endTrack = EndTrackUseCase(repositories.tracks, currentTime)

    private val haltedTracks = mutableListOf<String>()

    /** The tracks whose recording ended because the location permission was gone, oldest first. */
    val halts: List<String> get() = haltedTracks.toList()

    /** The track being recorded, or `null`. */
    val recordingTrackId: String? get() = running?.trackId

    /** Makes a track and records into it; fails without starting when a recording is already running. */
    suspend fun start(mode: TrackRecordingMode, name: String? = null): Result<Track> = lock.withLock {
        running?.let { return@withLock Result.failure(IllegalStateException("already recording track '${it.trackId}'")) }
        val track = startTrack(name).getOrElse { return@withLock Result.failure(it) }
        val session = RecordingSession(
            trackId = track.id,
            mode = mode,
            locationTracker = locationTracker,
            pressureProvider = pressureProvider,
            elapsedRealtime = elapsedRealtime,
            recordTrackPoints = RecordTrackPointsUseCase(repositories.tracks),
            listener = NoWatches,
            log = log,
            evaluateSundownNow = {},
            evaluateBackByNow = {},
            onPermissionDenied = {
                // Called inside the fix collector; the stop runs outside it, as the service's stopRecording does.
                scope.launch {
                    lock.withLock { haltedTracks += track.id }
                    stop()
                }
            },
        )
        // The service's order: the barometer, the fixes, the flush timer (launch order is behaviour).
        val job = scope.launch {
            session.launchBarometer(this)
            session.launchFixes(this)
            session.launchFlushTimer(this)
        }
        running = Running(track.id, session, job)
        Result.success(track)
    }

    /** Ends the running recording: cancel, then flush from outside the cancelled job, then end the track. */
    suspend fun stop(): Result<Unit> = lock.withLock {
        val ending = running ?: return@withLock Result.success(Unit)
        running = null
        ending.job.cancel()
        ending.job.join()
        ending.session.flush()
        endTrack(ending.trackId).onFailure { log.warn("Couldn't mark track '${ending.trackId}' ended.", it) }
    }

    /** Cancels the holder's scope; a running recording is not flushed or ended (call [stop] first). */
    fun close() = scope.cancel()
}
