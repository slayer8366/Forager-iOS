package com.zynergylabs.forager.app.recording

import com.zynergylabs.forager.app.alert.IosAlerts
import com.zynergylabs.forager.app.data.ForagerRepositories
import com.zynergylabs.forager.app.domain.CurrentTimeProvider
import com.zynergylabs.forager.app.domain.ElapsedRealtimeClock
import com.zynergylabs.forager.app.domain.EndTrackUseCase
import com.zynergylabs.forager.app.domain.LocationFix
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
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
 *   shared [EndTrackUseCase], as `stopRecording` does, so the last points are written and not cancelled with the job. The
 *   stop runs in the holder's own scope, so a caller cancelled mid-stop does not leave the buffer unwritten or the track open
 *   (the review's S1, RECORD -311).
 * - The location permission's end stops that recording only, the same way, and is recorded in [halts] for the screen (J)
 *   (S2). [recordingTrackId] and [halts] are state a screen can collect (S3).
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
    /** K (dispatch 2026-12-05-off-track-alert-ios): the off-track alert's watch, begun, fed and ended with each recording. */
    private val watches: IosRecordingWatches,
) {
    constructor(repositories: ForagerRepositories) : this(
        repositories = repositories,
        locationTracker = IosLocationTracker(),
        pressureProvider = IosBarometer,
        elapsedRealtime = systemUptimeClock,
        currentTime = { (NSDate().timeIntervalSince1970 * 1_000.0).toLong() },
        idGenerator = { NSUUID().UUIDString },
        log = PrintedRecordingLog,
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
        watches = IosAlerts.shared.also { it.attach(repositories) }.watches,
    )

    private class Running(val trackId: String, val session: RecordingSession, val job: Job)

    private val lock = Mutex()
    private var running: Running? = null
    private val startTrack = StartTrackUseCase(repositories.tracks, currentTime, idGenerator)
    private val endTrack = EndTrackUseCase(repositories.tracks, currentTime)

    private val haltedTracks = MutableStateFlow<List<String>>(emptyList())
    private val recordingTrack = MutableStateFlow<String?>(null)

    /** The tracks whose recording ended because the location permission was gone, oldest first. */
    val halts: StateFlow<List<String>> = haltedTracks.asStateFlow()

    /**
     * The track being recorded, or `null`. It turns `null` only once a stop has flushed the session and ended the track, so
     * a screen reading `null` after a stop may reload the ended track.
     */
    val recordingTrackId: StateFlow<String?> = recordingTrack.asStateFlow()

    /**
     * The raw fixes the running recording's session receives, and nothing between recordings (the planner, RECORD -319):
     * the one position source the frame's dot and the way back read while recording. See [IosRecordingWatches.fixes].
     */
    val fixes: SharedFlow<LocationFix.Update> = watches.fixes

    /** The session's log, with the one line that is not true on iOS reworded (RECORD -311). */
    private val sessionLog = IosWordedRecordingLog(log)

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
            listener = watches,
            log = sessionLog,
            // Step 2 (RECORD -326): a fix that says the time has come evaluates at once, as the service's tickSundown and
            // tickBackBy; each logs and drops anything but a cancellation.
            evaluateSundownNow = { watches.tickSundown() },
            evaluateBackByNow = { watches.tickBackBy() },
            onPermissionDenied = {
                // Called inside the fix collector; the stop runs outside it, as the service's stopRecording does, and
                // stops this recording only (S2).
                scope.launch { haltFor(track.id) }
            },
        )
        // The watch is begun before the session's jobs, as the service begins it (TrackRecordingService.kt:181).
        watches.begin(track.id, mode)
        // The service's order: the barometer, the fixes, the flush timer (launch order is behaviour).
        val job = scope.launch {
            // PLANT (RECORD -365): no barometer job.
            session.launchFixes(this)
            session.launchFlushTimer(this)
            // The two 15 s loops, once at the start too, as the service's (TrackRecordingService.kt:228 to :247): a recording
            // keeps Forager running, so these and the fixes evaluate the sundown alerts and Back by (report 1.3).
            launch { tickEvery(SUNDOWN_TICK_MILLIS) { watches.tickSundown() } }
            launch { tickEvery(BACK_BY_TICK_MILLIS) { watches.tickBackBy() } }
        }
        running = Running(track.id, session, job)
        recordingTrack.value = track.id
        Result.success(track)
    }

    /**
     * Ends the running recording: cancel, then flush from outside the cancelled job, then end the track. The work runs in
     * the holder's scope and is awaited, so cancelling the caller stops the wait, not the stop (S1).
     */
    suspend fun stop(): Result<Unit> = scope.async { lock.withLock { stopLocked() } }.await()

    /**
     * The permission's end for [trackId]: records the halt and stops, only if [trackId] is still the one recording, so a
     * late halt cannot end a recording started after it (S2). Done in the holder's scope, as [stop].
     */
    internal suspend fun haltFor(trackId: String) = scope.async {
        lock.withLock {
            if (running?.trackId != trackId) return@withLock
            haltedTracks.value = haltedTracks.value + trackId
            stopLocked()
        }
    }.await()

    private suspend fun stopLocked(): Result<Unit> {
        val ending = running ?: return Result.success(Unit)
        ending.job.cancel()
        ending.job.join()
        // The watch ends and the off-track alert is taken down before the flush, as the service's stopRecording does (K).
        watches.end(ending.trackId)
        ending.session.flush()
        val ended = endTrack(ending.trackId)
            // Reported after the write, as the service reports TrackEnds: the Journal reloads on it (its follow-up).
            .onSuccess { watches.reportEnded(ending.trackId) }
            .onFailure { log.warn("Couldn't mark track '${ending.trackId}' ended.", it) }
        running = null
        recordingTrack.value = null
        return ended
    }

    /** Cancels the holder's scope; a running recording is not flushed or ended (call [stop] first). */
    fun close() = scope.cancel()
}

private suspend fun tickEvery(periodMillis: Long, tick: suspend () -> Unit) {
    while (true) {
        tick()
        delay(periodMillis)
    }
}

/** The service's two periods (TrackRecordingService.kt:511, :514). */
private const val SUNDOWN_TICK_MILLIS = 15_000L
private const val BACK_BY_TICK_MILLIS = 15_000L

