package com.zynergylabs.forager.app.record

import com.zynergylabs.forager.app.domain.ComputeReturnToStartUseCase
import com.zynergylabs.forager.app.domain.LocationFix
import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.domain.ReturnWatch
import com.zynergylabs.forager.app.domain.ReturnWatchState
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.domain.model.TrackRecordingMode
import com.zynergylabs.forager.app.domain.model.Waypoint
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.concurrent.Volatile
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** How long a start waits for a permission answer after Forager is active again (the second review's F2). */
const val PROMPT_GRACE_MILLIS = 1_500L

@OptIn(kotlin.time.ExperimentalTime::class)
internal fun epochMillisNow(): Long = kotlin.time.Clock.System.now().toEpochMilliseconds()

/** Android's hold of "Arrived" before the display closes by itself (`TrackRecordingConstants.kt`, RECORD -845). */
const val ARRIVAL_HOLD_MILLIS = 10_000L

/**
 * Test mode only (the UI tests' record probe, review of 2026-12-14 item 2): the hold of "Arrived" is stamped where the
 * controller makes it, not when the main thread later sees it. [nowMillis] is read before each change of the return's
 * state; [held] is given that time when the change began a hold. Called on the controller's own threads.
 */
interface ArrivalStamp {
    fun nowMillis(): Long
    fun held(atMillis: Long)
}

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
    /** Reads a track with its stored points; a failure is kept, not turned into "no track" (review S4). */
    private val readTrack: suspend (String) -> Result<Track?>,
    private val scope: CoroutineScope,
    private val arrivalHoldMillis: Long = ARRIVAL_HOLD_MILLIS,
    /** Test mode only (the UI tests' record probe): the hold's start, stamped where it begins. None in the product. */
    private val arrivalStamp: ArrivalStamp? = null,
    /** Where the recording's Start and End waypoints are saved (step 6 piece (a1)); none, and none are made. */
    waypointStore: AutoWaypointStore? = null,
    /** Test mode only (the UI tests' waypoint probe): what the automatic waypoints did. None in the product. */
    private val waypointsSeen: AutoWaypointsSeen? = null,
    pollMillis: Long = TRACK_POLL_MILLIS,
    tickMillis: Long = ROUTE_TICK_MILLIS,
    /** How long a start waits, after Forager becomes active again, for a permission answer before it is dropped (F2). */
    private val promptGraceMillis: Long = PROMPT_GRACE_MILLIS,
    /** The time now, for the Stop's time (F4). */
    private val now: () -> Long = ::epochMillisNow,
    private val log: (String) -> Unit = { println("RecordScreen: $it") },
) {
    private val mutableState = MutableStateFlow(RecordScreenState())
    val state: StateFlow<RecordScreenState> = mutableState.asStateFlow()

    private val computeReturnToStart = ComputeReturnToStartUseCase()
    private val autoWaypoints = waypointStore?.let { RecordAutoWaypoints(it, scope, log, waypointsSeen, ::originKnown) }
    private val ticks = WayBackTicks(
        readTrack = readTrack,
        scope = scope,
        pollMillis = pollMillis,
        tickMillis = tickMillis,
        onTrack = { track ->
            waypointsSeen?.pointer(track.id, track.originWaypointId)
            startOf(track.id, track)
        },
        onRoute = { view ->
            mutableState.update { if (it.returning) it.copy(wayBack = view) else it }
            state.value.recordingTrackId?.let { waypointsSeen?.wayBackOrigin(it, view.originId) }
        },
        origin = { id -> autoWaypoints?.originFor(id) },
        onReads = { reads -> mutableState.update { it.copy(trackNotRead = reads.routeUnavailable) } },
        log = log,
    )
    private val endRetries = EndRetries(recording::endAgain, flags, scope, tell = { messages.post(it) }, log = log)
    // Read and written from the main thread (taps) and the scope's threads (fixes, polls): volatile, the second review's note.
    @Volatile private var startPoint: Pair<String, TrackPoint>? = null

    /** The newest fix of the recording, any accuracy: Return's label is worked out from it when the start becomes known. */
    @Volatile private var lastFix: Pair<String, LocationFix.Update>? = null
    @Volatile private var arrivalHold: Job? = null
    @Volatile private var started = false

    /** The sweep for W5 has not run yet (it failed, review S7): tried again at the next Record. */
    @Volatile private var sweepPending = true

    /** One sweep at a time (the second review's F3): a Record tap's sweep waits for the launch's and then finds it done. */
    private val sweepLock = Mutex()

    /** The permission prompt a start is waiting on, if any (the second review's F2). */
    @Volatile private var permissionWait: Deferred<*>? = null

    /** Whether the navigation display is up, changing only when that does (the frame's top card follows it). */
    fun navigationShownFlow(): Flow<Boolean> = state.map { it.navigationShown }.distinctUntilChanged()

    /** Begins watching; runs the abandoned-track sweep once and tells W5 if it ended a track. Call once. */
    fun start() {
        if (started) return
        started = true
        scope.launch { sweepForW5() }
        scope.launch { watchRecording() }
        scope.launch { watchHalts() }
        scope.launch { watchReturn() }
        scope.launch { recording.fixes.conflate().collect { onFix(it) } }
    }

    /**
     * W5 from the process's one sweep (review S7). Cancellation is passed on. A sweep that could not run is logged and tried
     * again at the next Record, never taken as "nothing was left open"; Android says nothing either way
     * (`AbandonedTrackSweepOnce.kt`, a failed sweep tried again by the next screen). A track whose end failed after a Stop in an
     * earlier process ([EndRetries]) is not counted: Forager was not closed on it.
     */
    private suspend fun sweepForW5() = sweepLock.withLock {
        if (!sweepPending) return@withLock
        val ended = try {
            abandoned.endLeftOpen()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(e)
        }
        ended.onSuccess { ids ->
            sweepPending = false
            val closed = ids.filterNot { endRetries.endFailedEarlier(it) }
            if (closed.isNotEmpty()) say(MessageItem(RecordWords.W5_CLOSED_DURING_RECORDING, staysUntilDismissed = true))
        }.onFailure { log("the abandoned-track sweep could not run; W5 waits for the next try: $it") }
    }

    /** Record's tap: the sheet while recording; otherwise the permission flow, then the recording. */
    suspend fun tapRecord() {
        if (state.value.isRecording) {
            mutableState.update { it.copy(stopSheetShown = true) }
            return
        }
        // One start at a time (review S6): a second tap while the permission prompts are up or the start is being written is
        // ignored, so the first start's prompt keeps its delegate and its answer. Android has no starting state to show;
        // its Record waits for the start the same way (`TrackRecordingViewModel.kt:469-530`), so nothing new is drawn.
        while (true) {
            val now = mutableState.value
            if (now.starting || now.isRecording) return
            if (mutableState.compareAndSet(now, now.copy(starting = true))) break
        }
        val asking = try {
            startRecording()
        } finally {
            // As soon as the start is written (or refused), not after the notification prompt's answer (the second review's
            // F2): an unanswered prompt must not leave Record dead.
            mutableState.update { it.copy(starting = false) }
        }
        if (asking != NOT_STARTED) afterStart(asking)
    }

    /**
     * Waits for a permission prompt's answer, which Forager becoming active again can drop ([appBecameActive]): `null` when it
     * was dropped, so the start ends quietly and Record takes the next tap.
     */
    private suspend fun <T> answerOf(ask: suspend () -> T): T? {
        val waiting = scope.async { ask() }
        permissionWait = waiting
        return try {
            waiting.await()
        } catch (e: CancellationException) {
            if (waiting.isCancelled && currentCoroutineContext().isActive) {
                log("a permission prompt was given up after Forager became active again with no answer")
                null
            } else {
                throw e
            }
        } finally {
            if (permissionWait === waiting) permissionWait = null
        }
    }

    /**
     * The permission flow and the start's write. Returns the notification prompt's job for [afterStart] (`null` when it is not
     * asked), or [NOT_STARTED].
     */
    private suspend fun startRecording(): Job? {
        if (sweepPending) scope.launch { sweepForW5() }
        var access = location.state()
        if (access == LocationState.NOT_DETERMINED) access = answerOf { location.requestWhenInUse() } ?: return NOT_STARTED
        when (access) {
            LocationState.NOT_DETERMINED -> return NOT_STARTED
            LocationState.DENIED -> return refused(MessageItem(RecordWords.NEEDS_LOCATION, MessageAction.OPEN_SETTINGS))
            LocationState.RESTRICTED -> return refused(MessageItem(RecordWords.W3_RESTRICTED))
            LocationState.SERVICES_OFF -> return refused(MessageItem(RecordWords.W2_SERVICES_OFF))
            LocationState.ALLOWED_REDUCED -> {
                val precise = answerOf { location.requestPreciseOnce(RecordWords.PRECISE_PURPOSE_KEY) } ?: return NOT_STARTED
                if (!precise) return refused(MessageItem(RecordWords.W4_PRECISE_DECLINED, MessageAction.OPEN_SETTINGS))
            }
            LocationState.ALLOWED_PRECISE -> Unit
        }
        val notAskedYet = notifications.state() == NotificationState.NOT_DETERMINED
        val track = recording.start(RECORDING_MODE).getOrElse {
            // Android's words (review S1): the holder refuses a second recording, as Android's watch guard does
            // (`TrackRecordingViewModel.kt:477-490`); any other failure is "Couldn't start recording." (`:527`).
            log("the recording did not start: $it")
            val running = recording.recordingTrackId.value != null
            return refused(MessageItem(if (running) RecordWords.ALREADY_RECORDING else RecordWords.COULD_NOT_START))
        }
        // The notification prompt at the first Record, after the recording has started (-305 answer 4, the owner's word):
        // requested in the same turn as the start completing, not awaited, so the recording does not wait for the answer. The
        // system's alert is modal, so step 2's panel (Back by) cannot be reached under it.
        val asking = if (notAskedYet) scope.launch(start = CoroutineStart.UNDISPATCHED) { notifications.request() } else null
        mutableState.update { it.copy(recordingTrackId = track.id) }
        return asking
    }

    /** A start refused with [item] in the bar. */
    private fun refused(item: MessageItem): Job {
        say(item)
        return NOT_STARTED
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

    /**
     * Forager became active again (the app's notification): an end that failed after a Stop is tried again (review S2); and a
     * start still waiting on a permission prompt after [promptGraceMillis] is given up, since the prompt is no longer up
     * (the system's alert makes Forager inactive while it shows), so Record takes the next tap (the second review's F2).
     */
    fun appBecameActive() {
        endRetries.appBecameActive()
        val waiting = permissionWait ?: return
        scope.launch {
            delay(promptGraceMillis)
            if (permissionWait === waiting && waiting.isActive) waiting.cancel()
        }
    }

    /** A bar the screen never withdraws. */
    private fun say(item: MessageItem) {
        messages.post(item)
    }

    /** "Stop recording" on the sheet. */
    suspend fun confirmStop() {
        mutableState.update { it.copy(stopSheetShown = false) }
        val ending = state.value.recordingTrackId ?: recording.recordingTrackId.value ?: return
        endReturnOf(ending)
        // Step 6 piece (a1): the End's fix, the last gated one, read before the stop clears it (WayBackTicks.endRecording).
        val endFix = ticks.lastGatedFix
        // The recording stops whatever the end write does; an end not written is tried again and kept from W5 (review S2).
        val stoppedAt = now()
        recording.stop().onFailure { endRetries.endFailed(ending, stoppedAt, it) }
        // After the stop, as Android's (`TrackRecordingViewModel.kt:668-675`): the stop is never held up by the save.
        autoWaypoints?.onStopped(ending, endFix)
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
                mutableState.update { it.copy(wayBack = null) }
                // Android's order (`TrackRecordingViewModel.kt:738-760`): the watch's return, then (in [watchReturn], as the
                // watch says so) the track read again now and the tick.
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
                ticks.endRecording()
                startPoint = null
                mutableState.update { it.copy(stopSheetShown = false, returnToStart = null, trackNotRead = false) }
            }
            if (id != null && id != previous) ticks.beginPolling(id)
            previous = id
            mutableState.update { it.copy(recordingTrackId = id) }
        }
    }

    private suspend fun watchHalts() {
        val seen = recording.halts.value.toMutableSet()
        recording.halts.collect { halts ->
            halts.filter { it !in seen }.forEach {
                seen += it
                say(MessageItem(RecordWords.LOCATION_LOST, MessageAction.OPEN_SETTINGS, staysUntilDismissed = true))
                val haltedAt = now()
                scope.launch { checkHaltEnded(it, haltedAt) }
            }
        }
    }

    /**
     * After a halt has finished (the holder no longer records [trackId]), a track left open goes on [EndRetries]'s silent
     * retry, so its end is written when Forager is next active and the next launch's W5 is not told of it. A track that is
     * gone has nothing to end.
     */
    private suspend fun checkHaltEnded(trackId: String, haltedAt: Long) {
        recording.recordingTrackId.first { it != trackId }
        val read = try {
            readTrack(trackId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(e)
        }
        val open = read.fold(onSuccess = { it != null && it.endedAtEpochMillis == null }, onFailure = { true })
        if (open) endRetries.haltEndFailed(trackId, haltedAt)
    }

    /**
     * The return as the shared watch has it, for this screen's recording. The watch's state and the recording's id are
     * heard together: a screen that starts while a return runs may hear the watch first, and the watch does not change
     * again, so judging the watch alone against the id heard so far would miss that return (app run 48726565840).
     */
    private suspend fun watchReturn() {
        combine(returnWatch.state, recording.recordingTrackId) { watch, id -> watch to id }.collect { (watch, id) ->
            val wasReturning = state.value.returning
            // Test mode only: the clock read before the change, so a hold's stamp is never later than the hold's start.
            val stampAt = arrivalStamp?.nowMillis()
            val startAt = startPoint?.second?.let { LatLng(it.lat, it.lng) }
            var change: ReturnChange? = null
            mutableState.update { now -> returnChangeAfter(now, watch, id, startAt).also { change = it }.state }
            val made = change ?: return@collect
            // The route's tick follows the watch's return, so a screen that joins during a return (N3) draws it too.
            if (made.state.returning && !wasReturning) ticks.beginReturn(watch.trackId!!)
            if (!made.state.returning) ticks.endReturn()
            if (made.arrived) {
                holdArrived()
                if (stampAt != null) arrivalStamp?.held(stampAt)
            }
        }
    }

    /** "Arrived", already shown by [watchReturn]'s change, held for [arrivalHoldMillis]. */
    private fun holdArrived() {
        arrivalHold?.cancel()
        arrivalHold = scope.launch {
            delay(arrivalHoldMillis)
            mutableState.update { it.copy(arrivedHeld = false, arrivedAt = null) }
        }
    }

    private fun clearArrived() {
        arrivalHold?.cancel()
        arrivalHold = null
        mutableState.update { it.copy(arrivedHeld = false, arrivedAt = null) }
    }

    private fun endReturnOf(trackId: String) {
        clearArrived()
        returnWatch.stopReturn(trackId)
        ticks.endReturn()
        mutableState.update { it.copy(returning = false, offTrack = false, exitPromptShown = false, wayBack = null) }
    }

    /**
     * A fix from the recording: the label's bearing and distance to the start from every fix, as Android's `returnToStart`
     * (`TrackRecordingLocationFixes.kt:117`); the route's fix only from those that pass Android's gate ([WayBackTicks]).
     */
    private fun onFix(fix: LocationFix.Update) {
        val trackId = state.value.recordingTrackId ?: return
        lastFix = trackId to fix
        // Step 6 piece (a1): the first gated fix is the Start's (Android's `TrackRecordingLocationFixes.kt:109-121`).
        if (ticks.onFix(fix, RECORDING_MODE)) autoWaypoints?.onGatedFix(trackId, fix.toTrackPoint())
        labelFrom(trackId, fix)
    }

    /** Return's bearing, distance and height from [fix] to the start, once the start is known. */
    private fun labelFrom(trackId: String, fix: LocationFix.Update) {
        val start = startPoint?.takeIf { it.first == trackId }?.second ?: return
        val info = computeReturnToStart(fix.toTrackPoint(), start)
        mutableState.update { if (it.recordingTrackId != trackId) it else it.copy(returnToStart = info) }
    }

    /**
     * The track's start (its Start waypoint, or its first stored point), given to the watch, as Android's ViewModel gives its
     * start point. When it first becomes known (the 15 s poll, S8), Return's label is worked out at once from the newest fix,
     * not left for the next one.
     */
    private fun startOf(trackId: String, track: Track): TrackPoint? {
        startPoint?.takeIf { it.first == trackId }?.let { return it.second }
        // Step 6 piece (a1): the Start waypoint once it exists, the first breadcrumb before that, as Android's `startPoint`
        // (`TrackRecordingAutoWaypoints.kt:45-47`).
        val first = autoWaypoints?.originFor(trackId)?.asStartPoint() ?: track.points.firstOrNull() ?: return null
        handStart(trackId, first)
        return first
    }

    /**
     * The recording's Start is known (saved, or found on the track): it becomes the start the label, the watch and "Arrived"
     * measure to, in place of the first point, as Android hands its start point to the watch after the save
     * (`TrackRecordingAutoWaypoints.kt:83-86`, `handStartPointToWatch`, `:54-58`).
     */
    private fun originKnown(trackId: String, origin: Waypoint) {
        if (state.value.recordingTrackId != trackId) return
        handStart(trackId, origin.asStartPoint())
    }

    private fun handStart(trackId: String, start: TrackPoint) {
        startPoint = trackId to start
        returnWatch.setStartPoint(trackId, start)
        lastFix?.takeIf { it.first == trackId }?.let { labelFrom(trackId, it.second) }
    }

    companion object {
        /** Android's Record (`MainActivity.kt:692`, `startRecording(TrackRecordingMode.HIGH_ACCURACY)`). */
        val RECORDING_MODE = TrackRecordingMode.HIGH_ACCURACY

        /** [startRecording]'s "no recording was started" (refused, or a prompt given up). */
        private val NOT_STARTED: Job = Job().apply { complete() }

        /** The flag that W6 has been shown on this iPhone. */
        const val W6_SHOWN = "record.w6-shown"
    }
}

/** What one state of the return watch does to the screen: the new state, and whether it is the arrival. */
internal data class ReturnChange(val state: RecordScreenState, val arrived: Boolean)

/**
 * The screen's state after the shared watch's [watch], for the recording [id]: the return as the watch has it, and, when
 * the return ends by arrival, "Arrived" in the same change ([startAt] for the ring), so the display is never "not shown"
 * between the return and "Arrived" (the strip would take the evening lines back for that moment).
 */
internal fun returnChangeAfter(now: RecordScreenState, watch: ReturnWatchState, id: String?, startAt: LatLng?): ReturnChange {
    val mine = watch.trackId != null && watch.trackId == id
    val returning = mine && watch.isReturning
    val arrivedNow = mine && now.returning && !watch.isReturning && watch.arrivedAfterReturn
    return ReturnChange(
        state = now.copy(
            returning = returning,
            offTrack = returning && watch.isOffTrack,
            exitPromptShown = now.exitPromptShown && returning,
            wayBack = if (returning) now.wayBack else null,
            arrivedHeld = now.arrivedHeld || arrivedNow,
            arrivedAt = if (arrivedNow) startAt else now.arrivedAt,
        ),
        arrived = arrivedNow,
    )
}
