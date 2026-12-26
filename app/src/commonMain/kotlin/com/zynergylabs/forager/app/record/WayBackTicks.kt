package com.zynergylabs.forager.app.record

import com.zynergylabs.forager.app.domain.LocationFix
import com.zynergylabs.forager.app.domain.LocationSampler
import com.zynergylabs.forager.app.domain.mayAct
import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.domain.model.Waypoint
import com.zynergylabs.forager.app.domain.model.TrackRecordingMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.concurrent.atomics.AtomicInt
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.concurrent.atomics.incrementAndFetch
import kotlin.concurrent.Volatile

/** Android's track poll while recording (`TrackRecordingViewModel.POLL_INTERVAL_MILLIS`, `TrackRecordingPoller.kt:85-110`). */
const val TRACK_POLL_MILLIS = 15_000L

/** Android's route tick while returning (`TrackRecordingViewModel.ROUTE_TICK_MILLIS`, `TrackRecordingRouteTicks.kt:52-66`). */
const val ROUTE_TICK_MILLIS = 5_000L

/**
 * The way back's inputs and cadence, as Android's ViewModel has them (review S4, S5, S8):
 *
 * - **The track**, polled every [TRACK_POLL_MILLIS] while recording, and at once when a return begins (Android restarts its
 *   poll in `startReturn`, `TrackRecordingViewModel.kt:738-760`). Only a read that succeeds replaces the last track; a failed
 *   one is logged and the last good track kept, as Android's `onSuccess` does. [reads] counts them ([TrackReadStatus]).
 * - **The fix**, the last one that passes Android's gate (`TrackRecordingLocationFixes.kt:109-116`): the recording mode's
 *   accuracy ceiling (`LocationSampler.shouldAccept` with no last point) and a provider that may act. Every other fix moves
 *   the dot only.
 * - **The route**, worked out at once and then every [ROUTE_TICK_MILLIS] while returning, from those two, never per fix.
 *
 * Cost for an 8-hour walk at HIGH_ACCURACY (a point kept at most every 5 s: up to 5,760 stored points). Before: the whole
 * track read from the database on every fix (about 1 a second: 28,800 reads of up to 5,760 rows, and a route search on each
 * fix while returning). After: one read every 15 s (1,920 reads), and while returning one route search every 5 s.
 */
internal class WayBackTicks(
    private val readTrack: suspend (String) -> Result<Track?>,
    private val scope: CoroutineScope,
    private val pollMillis: Long,
    private val tickMillis: Long,
    /** A track was read: the controller hands its start point to the watch, as Android's poll does. */
    private val onTrack: (Track) -> Unit,
    /** A route was worked out while returning. */
    private val onRoute: (WayBackView) -> Unit,
    /** The track's Start waypoint, once known (step 6 piece (a1)); `null` measures to the track's first point. */
    private val origin: (trackId: String) -> Waypoint? = { null },
    /** The reads of this recording's track so far (review S4). */
    private val onReads: (TrackReadStatus) -> Unit = {},
    private val log: (String) -> Unit = { println("RecordScreen: $it") },
) {
    private val tracker = WayBackTracker()
    // Written by the poll, the tick and the fix collector, on the scope's threads, and by taps on the main one: volatile.
    @Volatile private var pollJob: Job? = null
    @Volatile private var tickJob: Job? = null
    @Volatile private var lastReadError: Throwable? = null

    @Volatile var lastPolledTrack: Track? = null
        private set
    @Volatile var lastGatedFix: TrackPoint? = null
        private set
    @Volatile var reads = TrackReadStatus.START
        private set

    /**
     * Which poll is current: a read's result counts only for the poll that began it (item 2 of the follow-up). A poll that
     * was replaced (a Return begins it again) or ended may still have a read under way that its cancel cannot stop (the
     * database's own call); its result is dropped, not counted into the new poll's reads. Results are applied one at a time.
     */
    @OptIn(ExperimentalAtomicApi::class)
    private val pollGeneration = AtomicInt(0)
    private val resultLock = Mutex()

    /** The recording [trackId] began, or a return began on it: read now, then every [pollMillis]. */
    @OptIn(ExperimentalAtomicApi::class)
    fun beginPolling(trackId: String) {
        val mine = pollGeneration.incrementAndFetch()
        pollJob?.cancel()
        pollJob = scope.launch {
            while (true) {
                poll(trackId, mine)
                delay(pollMillis)
            }
        }
    }

    @OptIn(ExperimentalAtomicApi::class)
    private suspend fun poll(trackId: String, generation: Int) {
        val read = try {
            readTrack(trackId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(e)
        }
        resultLock.withLock {
            if (pollGeneration.load() != generation) return
            apply(trackId, read)
        }
    }

    private fun apply(trackId: String, read: Result<Track?>) {
        // Android's poller (`TrackRecordingPoller.kt:109-131`): only a read that finds the track is a success; a read that
        // finds none is neither. Failures are logged the first, the third, then every 20th time; the recovery once.
        read.onSuccess { track ->
            if (track != null && track.id == trackId) {
                val failedBefore = reads.failuresInARow
                reads = reads.afterRead()
                lastReadError?.takeIf { failedBefore > 0 }?.let { last ->
                    log("track '$trackId' read again after $failedBefore failed reads in a row; the last failure: $last")
                }
                lastReadError = null
                lastPolledTrack = track
                onTrack(track)
            }
        }.onFailure {
            reads = reads.afterFailedRead()
            lastReadError = it
            val n = reads.failuresInARow
            if (shouldLogFailedRead(n)) log("the track could not be read for the way back ($n in a row): $it")
        }
        onReads(reads)
    }

    /** A fix from the recording: kept as the route's fix only if it passes Android's gate for [mode]. */
    /** Keeps [fix] as the newest gated fix when it passes Android's gate; true when it did (the Start's fix, step 6 (a1)). */
    fun onFix(fix: LocationFix.Update, mode: TrackRecordingMode): Boolean {
        val point = fix.toTrackPoint()
        val gated = fix.provider.mayAct && LocationSampler(mode).shouldAccept(lastAccepted = null, candidate = point)
        if (gated) lastGatedFix = point
        return gated
    }

    /** A return began: the route at once and then every [tickMillis]; the track read again now. */
    fun beginReturn(trackId: String) {
        tracker.clear()
        beginPolling(trackId)
        tickJob?.cancel()
        tickJob = scope.launch {
            while (true) {
                tick()
                delay(tickMillis)
            }
        }
    }

    private fun tick() {
        val track = lastPolledTrack ?: return
        val fix = lastGatedFix ?: return
        onRoute(tracker.next(track, LatLng(fix.lat, fix.lng), origin(track.id)))
    }

    fun endReturn() {
        tickJob?.cancel()
        tickJob = null
        tracker.clear()
    }

    /**
     * The recording ended: everything stops and is forgotten; a read still under way counts for nothing. The reset is made
     * under the same lock results are applied under, so a result that passed its check just before cannot be written after
     * the reset into the next recording's state (the third review's item 3).
     */
    @OptIn(ExperimentalAtomicApi::class)
    suspend fun endRecording() {
        pollGeneration.incrementAndFetch()
        endReturn()
        pollJob?.cancel()
        pollJob = null
        resultLock.withLock {
            lastPolledTrack = null
            lastGatedFix = null
            reads = TrackReadStatus.START
            lastReadError = null
        }
    }
}

internal fun LocationFix.Update.toTrackPoint() = TrackPoint(
    lat = lat,
    lng = lng,
    altitude = altitude,
    accuracyMeters = accuracyMeters,
    timestampEpochMillis = timestampEpochMillis,
    speedMetersPerSecond = speedMetersPerSecond,
    speedAccuracyMetersPerSecond = speedAccuracyMetersPerSecond,
)
