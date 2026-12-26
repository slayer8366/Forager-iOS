package com.zynergylabs.forager.app.record

import com.zynergylabs.forager.app.alert.IosAlerts
import com.zynergylabs.forager.app.alert.RecordingNotificationCenter
import com.zynergylabs.forager.app.data.ForagerRepositories
import com.zynergylabs.forager.app.domain.PressureProvider
import com.zynergylabs.forager.app.domain.PressureReading
import com.zynergylabs.forager.app.domain.RecordingLog
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.location.CoreLocationEvent
import com.zynergylabs.forager.app.location.CoreLocationReading
import com.zynergylabs.forager.app.location.IosLocationTracker
import com.zynergylabs.forager.app.location.LocationAuthorization
import com.zynergylabs.forager.app.recording.IosRecording
import com.zynergylabs.forager.app.recording.systemUptimeClock
import com.zynergylabs.forager.app.domain.CurrentTimeProvider
import com.zynergylabs.forager.app.waypoint.autoWaypointName
import com.zynergylabs.forager.app.waypoint.newWaypointId
import platform.Foundation.NSTimeZone
import platform.Foundation.timeZoneWithName
import androidx.room3.useWriterConnection
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import platform.Foundation.NSFileManager
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSTemporaryDirectory

/**
 * The record screen's controller over the real pieces (report section 11.3): H's database at a test path, G's tracker fed
 * fake Core Location readings, the real recording holder and the real shared [ReturnWatch]; doubles for what the frame and
 * the frame will supply. K's alerts holder on a recording centre gives the holder its watches and the screen its
 * [returnWatch], as in the app; [send] and [sendAt] feed the holder's tracker, whose fixes reach the screen through
 * `IosRecording.fixes` (RECORD -319, -325).
 */
@OptIn(ExperimentalForeignApi::class)
class RecordScreenRig(private val name: String) {
    val location = FakeLocationAccess()
    val notifications = FakeNotificationAccess()
    /** The ids the sweep ended, for W5; a failure while [sweepFails] is above zero (each call takes one). */
    var abandonedEnded: List<String> = emptyList()
    var sweepFails = 0

    /** Failures injected into the holder's start, stop and second end (review S1, S2). */
    var startFailure: Throwable? = null
    var stopFails = false
    var endAgainFails = 0
    val endAgainCalls = MutableStateFlow(0)

    /** The UI tests' stamp of the hold's start (test mode only, review 2026-12-14 item 2); none unless a test sets it. */
    var arrivalStamp: ArrivalStamp? = null

    /** The automatic waypoints' clock (step 6 piece (a1)): their created time and their names' time. */
    var waypointNow = WAYPOINT_NOW

    /** What the automatic waypoints did, as the UI tests' probe hears it. */
    val waypointsSeen = com.zynergylabs.forager.app.record.ui.RecordWaypointsProbe()

    /** Track reads that fail before the real one is read (review S4). */
    var readFailures = 0

    /** A permission halt whose end is not written: [deny] makes the holder's end write fail for the recording track. */
    var haltEndFails = false

    /** Track reads that find no track, before [readFailures] are used (the second review's F7). */
    var readMissing = 0

    /** Every read of a track the screen asked for. */
    val reads = MutableStateFlow(0)

    /** How long the W5 sweep takes (the second review's F3). */
    var sweepDelayMillis = 0L

    /** The screen's clock, for the Stop's time (F4); `null` is the real time. */
    var screenNow: Long? = null

    /** When set, the screen's messages go here (the frame's real bar) instead of [posted] (set before [open]). */
    var messagePort: MessagePost? = null

    /** How long a start waits for a permission answer after Forager is active again (the app's is 1.5 s). */
    var promptGraceMillis = 100L

    /** The screen's log lines. */
    val logLines = MutableStateFlow<List<String>>(emptyList())

    /** The indexes in [posted] of the bars withdrawn (F1). */
    val withdrawn = MutableStateFlow<List<Int>>(emptyList())

    /** When set, W5's sweep is this one (the shared sweep's adapter) instead of [abandonedEnded]. */
    var abandonedPort: AbandonedTracks? = null
    val posted = MutableStateFlow<List<MessageItem>>(emptyList())
    val flags = MemoryOnceFlags()
    val settings = RecordingSettingsOpener()
    val alerts = IosAlerts(RecordingNotificationCenter())
    val returnWatch = alerts.returnWatch

    private val path = freshFolder(name) + "/forager.db"
    private val events = Channel<CoreLocationEvent>(Channel.UNLIMITED)
    private val holderScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val screenScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var nextId = 0
    lateinit var repositories: ForagerRepositories
    lateinit var holder: IosRecording
    lateinit var screen: RecordScreenController

    /** Opens the database only; [open] after it builds the holder and the screen over the same file. */
    suspend fun openDatabase() {
        if (!::repositories.isInitialized) repositories = ForagerRepositories.open(path)
    }

    suspend fun open(arrivalHoldMillis: Long = ARRIVAL_HOLD_MILLIS, sharedFlags: OnceFlags = flags) {
        openDatabase()
        holder = IosRecording(
            repositories = repositories,
            locationTracker = IosLocationTracker(events.receiveAsFlow()),
            pressureProvider = NoReadings,
            elapsedRealtime = systemUptimeClock,
            currentTime = { T0 + 1_000_000L },
            idGenerator = { "$name-track-${++nextId}" },
            log = object : RecordingLog {
                override fun info(message: String) = Unit
                override fun warn(message: String, error: Throwable?) = println("RECORD-SCREEN warn: $message")
            },
            scope = holderScope,
            watches = alerts.watches,
        )
        screen = newScreen(sharedFlags, arrivalHoldMillis)
        screen.start()
    }

    /** A second screen over the same holder and watch (a relaunch's controller, for the "once" flags). */
    fun newScreen(
        sharedFlags: OnceFlags,
        arrivalHoldMillis: Long = ARRIVAL_HOLD_MILLIS,
        /** The recording's id as this screen hears it, when a test orders its arrival (the joined screen's race). */
        recordingIdHeard: StateFlow<String?>? = null,
        /** The screen's own scope, so a test can close a second screen; the rig's otherwise. */
        scope: CoroutineScope = screenScope,
    ) = RecordScreenController(
        recording = InjectedFailures(HolderRecordingControl(holder, repositories.tracks, alerts.watches::reportEnded), recordingIdHeard),
        location = location,
        notifications = notifications,
        abandoned = abandonedPort ?: AbandonedTracks {
            if (sweepDelayMillis > 0) delay(sweepDelayMillis)
            if (sweepFails > 0) {
                sweepFails--
                Result.failure(IllegalStateException("the sweep could not read the tracks (test)"))
            } else {
                Result.success(abandonedEnded)
            }
        },
        messages = messagePort ?: MessagePost { item ->
            var index = -1
            posted.update { index = it.size; it + item }
            PostedMessage { withdrawn.update { it + index } }
        },
        flags = sharedFlags,
        settings = settings,
        returnWatch = returnWatch,
        readTrack = { id ->
            reads.update { it + 1 }
            if (readMissing > 0) {
                readMissing--
                Result.success(null)
            } else if (readFailures > 0) {
                readFailures--
                Result.failure(IllegalStateException("the track could not be read (test)"))
            } else {
                repositories.tracks.getById(id)
            }
        },
        scope = scope,
        arrivalHoldMillis = arrivalHoldMillis,
        arrivalStamp = arrivalStamp,
        // As the app's (RecordScreenProcess): the database's repositories, Android's lowercase ids; the names in UTC, 12-hour.
        waypointStore = RepositoryAutoWaypointStore(
            tracks = repositories.tracks,
            waypoints = repositories.waypoints,
            clock = CurrentTimeProvider { waypointNow },
            idGenerator = ::newWaypointId,
            names = { designation, at -> autoWaypointName(designation, at, checkNotNull(NSTimeZone.timeZoneWithName("UTC")), is24HourClock = false) },
        ),
        waypointsSeen = waypointsSeen,
        pollMillis = TEST_POLL_MILLIS,
        tickMillis = TEST_TICK_MILLIS,
        promptGraceMillis = promptGraceMillis,
        now = { screenNow ?: epochMillisNow() },
        log = { line -> println("RecordScreen: $line"); logLines.update { it + line } },
    )

    /** The holder's control with this rig's injected failures (review S1, S2). */
    private inner class InjectedFailures(
        private val real: RecordingControl,
        private val idHeard: StateFlow<String?>? = null,
    ) : RecordingControl by real {
        override val recordingTrackId: StateFlow<String?> get() = idHeard ?: real.recordingTrackId

        override suspend fun start(mode: com.zynergylabs.forager.app.domain.model.TrackRecordingMode) =
            startFailure?.let { Result.failure(it) } ?: real.start(mode)

        /**
         * With [stopFails], the holder's own end write fails (a database trigger refuses it): the recording stops, the track
         * stays open, nothing is reported to the watches, and the holder's failure is returned.
         */
        override suspend fun stop(): Result<Unit> {
            val ending = real.recordingTrackId.value
            if (!stopFails || ending == null) return real.stop()
            refuseEndOf(ending)
            try {
                return real.stop()
            } finally {
                allowEnds()
            }
        }

        override suspend fun endAgain(trackId: String, endedAtEpochMillis: Long): Result<Unit> {
            endAgainCalls.update { it + 1 }
            if (endAgainFails > 0) {
                endAgainFails--
                return Result.failure(IllegalStateException("the end could not be written again (test)"))
            }
            return real.endAgain(trackId, endedAtEpochMillis)
        }
    }

    fun texts(): List<String> = posted.value.map { it.text }

    /** The bars posted and not withdrawn. */
    fun showing(): List<String> = posted.value.filterIndexed { i, _ -> i !in withdrawn.value }.map { it.text }

    /** A fix at [lat], [lng] with [accuracy] metres, stamped as fix [i] would be: a coarse one for the gate (review S5). */
    fun sendCoarse(lat: Double, lng: Double, i: Int, accuracy: Double) =
        check(events.trySend(CoreLocationEvent.Fix(reading(i).copy(lat = lat, lng = lng, horizontalAccuracyMeters = accuracy))).isSuccess)

    /** Real time for the fixes sent to be taken in by the session (not written: it writes every 20 points or 30 s). */
    suspend fun takeInFixes() = withContext(Dispatchers.Default) { delay(300L) }

    fun send(i: Int) = check(events.trySend(CoreLocationEvent.Fix(reading(i))).isSuccess)

    /** A fix at [lat], [lng], stamped as fix [i] would be (so after every earlier one). */
    fun sendAt(lat: Double, lng: Double, i: Int) =
        check(events.trySend(CoreLocationEvent.Fix(reading(i).copy(lat = lat, lng = lng))).isSuccess)

    suspend fun deny() {
        val halting = holder.recordingTrackId.value
        if (haltEndFails && halting != null) {
            refuseEndOf(halting)
            holderScope.launch {
                holder.recordingTrackId.first { it != halting }
                allowEnds()
            }
        }
        check(events.trySend(CoreLocationEvent.Denied(LocationAuthorization.DENIED)).isSuccess)
    }

    /** From now until [allowEnds], the database refuses to write [trackId]'s end, as a failed end write. */
    suspend fun refuseEndOf(trackId: String) = execute(
        "CREATE TRIGGER IF NOT EXISTS record_test_end_refused BEFORE UPDATE OF endedAtEpochMillis ON tracks " +
            "WHEN OLD.id = '$trackId' AND NEW.endedAtEpochMillis IS NOT NULL " +
            "BEGIN SELECT RAISE(ABORT, 'the end could not be written (test)'); END",
    )

    suspend fun allowEnds() = execute("DROP TRIGGER IF EXISTS record_test_end_refused")

    /** From now until [allowWaypointSaves], the database refuses every waypoint write, as a failed save. */
    suspend fun refuseWaypointSaves() = execute(
        "CREATE TRIGGER IF NOT EXISTS record_test_waypoint_refused BEFORE INSERT ON waypoints " +
            "BEGIN SELECT RAISE(ABORT, 'the waypoint could not be saved (test)'); END",
    )

    suspend fun allowWaypointSaves() = execute("DROP TRIGGER IF EXISTS record_test_waypoint_refused")

    private suspend fun execute(sql: String) {
        repositories.database.useWriterConnection { connection ->
            connection.usePrepared(sql) { statement -> statement.step() }
        }
    }

    suspend fun read(trackId: String): Track = checkNotNull(repositories.tracks.getById(trackId).getOrThrow()) { "no track $trackId" }

    /**
     * Ends the screen's work before the database closes: run 48509184545 failed stopRaisesTheSheet... with "statement is
     * closed", a way-back read still running on the screen's scope when the database was closed under it.
     */
    suspend fun close() {
        screenScope.coroutineContext[Job]?.cancelAndJoin()
        holder.close()
        repositories.close()
    }

    companion object {
        const val T0 = 1_790_000_000_000L

        /** 2026-09-05T09:41:00Z, Android's own name test's time (`AutoWaypointNameTest.kt:17`): "Start · Sep 5, 2026, 9:41 AM". */
        const val WAYPOINT_NOW = 1_788_601_260_000L

        /** The way back's cadence in the tests: Android's 15 s poll and 5 s tick, scaled down (the same order of events). */
        const val TEST_POLL_MILLIS = 150L
        const val TEST_TICK_MILLIS = 50L

        /** Fix [i]: 10 s and 0.001 degree north (about 111 m), near 0,0 (synthetic, RECORD -331) after fix i - 1, 4 m accuracy: every mode keeps it. */
        fun reading(i: Int) = CoreLocationReading(
            lat = 0.001 + i * 0.001,
            lng = 0.001,
            altitudeMeters = 100.0,
            horizontalAccuracyMeters = 4.0,
            verticalAccuracyMeters = 3.0,
            speedMetersPerSecond = 1.4,
            speedAccuracyMetersPerSecond = 0.5,
            courseDegrees = null,
            courseAccuracyDegrees = null,
            timestampEpochMillis = T0 + i * 10_000L,
            isSimulatedBySoftware = false,
        )

        fun point(lat: Double, lng: Double, at: Long = T0 + 900_000L) =
            TrackPoint(lat = lat, lng = lng, altitude = 100.0, accuracyMeters = 4f, timestampEpochMillis = at)

        fun platform(): String =
            if (NSProcessInfo.processInfo.environment["SIMULATOR_UDID"] != null) "iosSimulatorArm64" else "ios (no SIMULATOR_UDID)"

        suspend fun waitFor(what: String, condition: suspend () -> Boolean) = withContext(Dispatchers.Default) {
            withTimeout(20_000L) {
                while (!condition()) delay(20L)
            }
            println("RECORD-SCREEN ${platform()} waited for: $what")
        }

        private fun freshFolder(name: String): String {
            val folder = NSTemporaryDirectory().trimEnd('/') + "/record-screen-test/" + name
            val fm = NSFileManager.defaultManager
            fm.removeItemAtPath(folder, null)
            check(fm.createDirectoryAtPath(folder, withIntermediateDirectories = true, attributes = null, error = null)) { "could not create $folder" }
            return folder
        }
    }
}

/** No barometer readings: the screen's tests are not about heights (the holder's own tests read the real altimeter). */
object NoReadings : PressureProvider {
    override val readings = flowOf<PressureReading?>(null)
}

class FakeLocationAccess : LocationAccess {
    var current = LocationState.ALLOWED_PRECISE
    var answerToWhenInUse = LocationState.ALLOWED_PRECISE
    var grantsPrecise = true
    val asked = mutableListOf<String>()

    override fun state() = current

    /** Runs while the when-in-use prompt is up, before its answer (review S6: a second tap, another recording). */
    var whileAsking: suspend () -> Unit = {}

    override suspend fun requestWhenInUse(): LocationState {
        asked += "when-in-use"
        whileAsking()
        current = answerToWhenInUse
        return current
    }

    override suspend fun requestPreciseOnce(purposeKey: String): Boolean {
        asked += "precise:$purposeKey"
        if (grantsPrecise) current = LocationState.ALLOWED_PRECISE
        return grantsPrecise
    }
}

class FakeNotificationAccess : NotificationAccess {
    var current = NotificationState.ALLOWED
    var answer = NotificationState.ALLOWED
    var requests = 0

    /** Called as the prompt is asked for, before the answer: what the test reads at that moment. */
    var onAsked: () -> Unit = {}

    /** When set, the person has not answered until it completes (the system prompt stays up). */
    var answered: CompletableDeferred<Unit>? = null

    override suspend fun state() = current

    override suspend fun request() {
        requests++
        onAsked()
        answered?.await()
        current = answer
    }
}

class MemoryOnceFlags : OnceFlags {
    private val set = mutableSetOf<String>()

    override fun isSet(name: String) = name in set

    override fun set(name: String) {
        set += name
    }

    override fun clear(name: String) {
        set -= name
    }
}

class RecordingSettingsOpener : SettingsOpener {
    val opened = mutableListOf<String>()

    override fun openAppSettings() {
        opened += "app"
    }

    override fun openNotificationSettings() {
        opened += "notifications"
    }
}
