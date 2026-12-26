package com.zynergylabs.forager.app.record

import com.zynergylabs.forager.app.domain.CurrentTimeProvider
import com.zynergylabs.forager.app.domain.TrackRepository
import com.zynergylabs.forager.app.domain.WaypointRepository
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.domain.model.Waypoint
import com.zynergylabs.forager.app.domain.model.WaypointDesignation
import com.zynergylabs.forager.app.waypoint.CreateWaypointUseCase
import com.zynergylabs.forager.app.waypoint.GetTrackOriginWaypointUseCase
import kotlin.concurrent.Volatile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * What the record screen needs to save a recording's automatic waypoints (step 6 piece (a1)): Android's
 * `TrackRecordingAutoWaypoints` reads them through `CreateWaypointUseCase`, `TrackRepository.setOriginWaypoint` and
 * `GetTrackOriginWaypointUseCase`, with the name from `autoWaypointName` (Forager pre-main 88cea1aa5,
 * `ui/track/TrackRecordingAutoWaypoints.kt:28-43`).
 */
interface AutoWaypointStore {
    /** Saves a waypoint of [designation] linked to [trackId]: note "", created now, a new id (`CreateWaypointUseCase`). */
    suspend fun create(lat: Double, lng: Double, altitude: Double?, name: String, trackId: String, designation: WaypointDesignation): Result<Waypoint>

    /** Points the track at its origin (`TrackRepository.setOriginWaypoint`). */
    suspend fun setOrigin(trackId: String, waypointId: String): Result<Unit>

    /** The origin the track already points at, or none (`GetTrackOriginWaypointUseCase`). */
    suspend fun originOf(trackId: String): Result<Waypoint?>

    /** The default name, "Start · Oct 7, 2026, 9:41 AM" (`autoWaypointName`), for a time. */
    fun name(designation: WaypointDesignation, epochMillis: Long): String

    /** The time now, the name's time (Android's `currentTime.nowEpochMillis()`, `TrackRecordingViewModel.kt:828`, `:108`). */
    fun now(): Long
}

/** The app's store: the database's repositories, through the copies of Android's use cases. */
class RepositoryAutoWaypointStore(
    private val tracks: TrackRepository,
    waypoints: WaypointRepository,
    private val clock: CurrentTimeProvider,
    idGenerator: () -> String,
    private val names: (WaypointDesignation, Long) -> String,
) : AutoWaypointStore {
    private val createWaypoint = CreateWaypointUseCase(waypoints, clock, idGenerator)
    private val getTrackOrigin = GetTrackOriginWaypointUseCase(tracks, waypoints)

    override suspend fun create(lat: Double, lng: Double, altitude: Double?, name: String, trackId: String, designation: WaypointDesignation) =
        createWaypoint(lat = lat, lng = lng, altitude = altitude, name = name, trackId = trackId, designation = designation)

    override suspend fun setOrigin(trackId: String, waypointId: String) = tracks.setOriginWaypoint(trackId, waypointId)

    override suspend fun originOf(trackId: String) = getTrackOrigin(trackId)

    override fun name(designation: WaypointDesignation, epochMillis: Long) = names(designation, epochMillis)

    override fun now() = clock.nowEpochMillis()
}

/** Test mode only (the UI tests' waypoint probe): what the automatic waypoints did. None in the product. */
interface AutoWaypointsSeen {
    /** A Start or an End was saved. */
    fun saved(waypoint: Waypoint)

    /** A poll read the recording's track: the origin its row points at, or none. */
    fun pointer(trackId: String, originWaypointId: String?)

    /** A way back was worked out for the track, to this origin, or to the track's first point with none. */
    fun wayBackOrigin(trackId: String, originId: String?)
}

/**
 * The recording's automatic waypoints, as Android's (Forager pre-main 88cea1aa5): **Start** at the first fix that passes
 * the mode's accuracy gate and is a GPS fix (`ui/track/TrackRecordingLocationFixes.kt:109-121`), saved with the track's id
 * and designation ORIGIN, the track then pointed at it (`ui/track/TrackRecordingAutoWaypoints.kt:66-96`); a failed save is
 * tried again at the next gated fix (`:89-94`); a failed pointer write is logged and the start still used (`:78-82`).
 * **End** at Stop from the last gated fix, none when no fix passed, saved after the stop so the stop is never held up
 * (`ui/track/TrackRecordingViewModel.kt:663-675`; `TrackRecordingAutoWaypoints.kt:102-115`). Failures are logged only, as
 * Android's `errorLog.w` (`:82`, `:90`, `:113`): nothing is shown, and the recording goes on.
 *
 * One difference, the iPhone's: before its first save for a track it reads the track's own origin pointer (Android's
 * `settleTakenUpOrigin` read, `ui/track/TrackRecordingTakeUp.kt:94-110`), so a second screen over a running recording (the
 * joined screen of RECORD -377) takes the Start already made instead of making another. The app has one screen per process,
 * which sees every recording from its start ([RecordScreenProcess]).
 *
 * [onOrigin] is told the origin once it is known (saved, or found), for the start point the screen and the watch measure
 * to (Android's `handStartPointToWatch`, `:85`). Called from the screen's fix collector; saves run in [scope].
 */
internal class RecordAutoWaypoints(
    private val store: AutoWaypointStore,
    private val scope: CoroutineScope,
    private val log: (String) -> Unit,
    private val seen: AutoWaypointsSeen?,
    private val onOrigin: (trackId: String, origin: Waypoint) -> Unit,
) {
    @Volatile private var trackId: String? = null
    @Volatile private var origin: Waypoint? = null
    @Volatile private var originInFlight = false
    @Volatile private var pointerRead = false

    /** The Start of [id], once saved or found; `null` before, and for any other track. */
    fun originFor(id: String): Waypoint? = origin?.takeIf { trackId == id }

    /**
     * A fix of recording [id] that passed the gate ([WayBackTicks.onFix]): the Start is made from it if the recording has
     * none and none is being saved (Android's `uiState().originWaypoint == null && !originCreationInFlight()`,
     * `TrackRecordingLocationFixes.kt:119`).
     */
    fun onGatedFix(id: String, fix: TrackPoint) {
        if (trackId != id) {
            trackId = id
            origin = null
            originInFlight = false
            pointerRead = false
        }
        if (origin != null || originInFlight) return
        originInFlight = true
        scope.launch { settleOrigin(id, fix) }
    }

    private suspend fun settleOrigin(id: String, fix: TrackPoint) {
        try {
            if (!pointerRead) {
                val found = store.originOf(id).getOrElse { error ->
                    log("Couldn't read the start marker of track '$id'; none is made until it can be read. ($error)")
                    originInFlight = false
                    return
                }
                pointerRead = true
                if (found != null) {
                    if (trackId == id) {
                        origin = found
                        onOrigin(id, found)
                    }
                    return
                }
            }
            val name = store.name(WaypointDesignation.ORIGIN, store.now())
            store.create(fix.lat, fix.lng, fix.altitude, name, id, WaypointDesignation.ORIGIN)
                .onSuccess { waypoint ->
                    seen?.saved(waypoint)
                    // The pointer is what survives the process; a failed write is logged and the recording still measures
                    // to its Start (Android's `TrackRecordingAutoWaypoints.kt:78-82`).
                    store.setOrigin(id, waypoint.id).onFailure { error ->
                        log("Couldn't point track '$id' at its origin waypoint. ($error)")
                    }
                    if (trackId == id) {
                        origin = waypoint
                        onOrigin(id, waypoint)
                    }
                }
                .onFailure { error ->
                    log("Couldn't save the track's origin waypoint. ($error)")
                    // Cleared so the next gated fix tries again (`:89-94`).
                    originInFlight = false
                }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            log("Couldn't save the track's origin waypoint. ($e)")
            originInFlight = false
        }
    }

    /**
     * Stop was confirmed for [id]; [lastGatedFix] is the recording's last gated fix, read before the stop. The End is saved
     * from it, in [scope], so the stop is not held up; none when no fix passed (`TrackRecordingViewModel.kt:663-675`).
     */
    fun onStopped(id: String, lastGatedFix: TrackPoint?) {
        val endFix = lastGatedFix ?: return
        scope.launch {
            try {
                val name = store.name(WaypointDesignation.END, store.now())
                store.create(endFix.lat, endFix.lng, endFix.altitude, name, id, WaypointDesignation.END)
                    .onSuccess { seen?.saved(it) }
                    .onFailure { error -> log("Couldn't save the track's end waypoint. ($error)") }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                log("Couldn't save the track's end waypoint. ($e)")
            }
        }
    }
}

/** Android's `Waypoint.asStartPoint` (`ui/track/TrackRecordingAutoWaypoints.kt:140-146`), word for word. */
internal fun Waypoint.asStartPoint() = TrackPoint(
    lat = lat,
    lng = lng,
    altitude = altitude,
    accuracyMeters = null,
    timestampEpochMillis = createdAtEpochMillis,
)
