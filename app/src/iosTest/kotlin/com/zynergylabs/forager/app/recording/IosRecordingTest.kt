package com.zynergylabs.forager.app.recording

import com.zynergylabs.forager.app.alert.IosAlerts
import com.zynergylabs.forager.app.alert.RecordingNotificationCenter
import com.zynergylabs.forager.app.data.ForagerRepositories
import com.zynergylabs.forager.app.domain.PressureProvider
import com.zynergylabs.forager.app.domain.PressureReading
import com.zynergylabs.forager.app.domain.RecordingLog
import com.zynergylabs.forager.app.domain.model.TrackRecordingMode
import com.zynergylabs.forager.app.location.CoreLocationEvent
import com.zynergylabs.forager.app.location.CoreLocationReading
import com.zynergylabs.forager.app.location.IosLocationTracker
import com.zynergylabs.forager.app.location.LocationAuthorization
import kotlin.test.Test
import kotlinx.cinterop.ExperimentalForeignApi
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.concurrent.Volatile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import platform.Foundation.NSFileManager
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSTemporaryDirectory

/**
 * The iOS holder end to end on the simulator (dispatch 2026-12-05-recording-session-ios; report
 * `docs/audits/2026-12-05-recording-session-ios.md`, section 4): H's database at a test path, G's [IosLocationTracker] fed
 * fake Core Location readings, the shared [com.zynergylabs.forager.app.domain.RecordingSession] in between, and the track
 * read back from the database. Real dispatchers and real time (the session's own timing is the copied tests', on virtual
 * time); each wait is bounded. Prints RECORDING lines (read from the XML by app.yml, not gating).
 */
@OptIn(ExperimentalForeignApi::class)
class IosRecordingTest {

    /**
     * The real [IosBarometer]'s readings, started [BAROMETER_DELAY_MILLIS] late (RECORD -352; report
     * `docs/audits/2026-12-07-flaky-tests-ios.md`, section 2). The holder launches the barometer's job and the fixes' job on
     * `Dispatchers.Default`, where launch order is not run order; in runs 47648117459, 47661022118 and 47757326214 the fixes
     * won and the stop came before the barometer's line. Starting it late makes that order happen in every run, so no test
     * here depends on which job runs first.
     */
    private object LateBarometer : PressureProvider {
        override val readings: Flow<PressureReading?> = flow {
            delay(BAROMETER_DELAY_MILLIS)
            emitAll(IosBarometer.readings)
        }
    }

    private class Rig(name: String, private val barometer: PressureProvider = LateBarometer) {
        val path = freshFolder(name) + "/forager.db"
        val events = Channel<CoreLocationEvent>(Channel.UNLIMITED)
        val infos = MutableStateFlow<List<String>>(emptyList())
        val warnings = MutableStateFlow<List<String>>(emptyList())

        /** The session reads its clock once for each fix it takes in: the count of fixes consumed (the review's S4a). */
        val fixesTaken = MutableStateFlow(0)

        /** Run when the shared EndTrackUseCase reads the time, just before it writes the end: the S1 test's cancel. */
        @Volatile var onEndClock: () -> Unit = {}
        @Volatile private var ending = false
        lateinit var repositories: ForagerRepositories
        lateinit var holder: IosRecording
        private var nextId = 0

        suspend fun open() {
            repositories = ForagerRepositories.open(path)
            holder = IosRecording(
                repositories = repositories,
                locationTracker = IosLocationTracker(events.receiveAsFlow()),
                pressureProvider = barometer,
                elapsedRealtime = {
                    fixesTaken.update { it + 1 }
                    systemUptimeClock.nowNanos()
                },
                currentTime = {
                    if (ending) onEndClock()
                    T0 + 1_000_000L
                },
                idGenerator = { "track-${++nextId}" },
                log = object : RecordingLog {
                    override fun info(message: String) = infos.update { it + message }
                    override fun warn(message: String, error: Throwable?) = warnings.update { it + message }
                },
                scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
                // K: the alert's watch on a recording centre, so no test reaches the system's (it has no app bundle here).
                watches = IosAlerts(RecordingNotificationCenter()).watches,
            )
        }

        /** From now on the clock read is the end's (every start's read is done). */
        fun armEndClock() { ending = true }

        fun send(i: Int) = check(events.trySend(CoreLocationEvent.Fix(reading(i))).isSuccess)

        suspend fun read(trackId: String) = checkNotNull(repositories.tracks.getById(trackId).getOrThrow()) { "no track $trackId" }

        fun close() {
            holder.close()
            repositories.close()
        }
    }

    @Test
    fun aRecordingDrivenByFakeFixesIsWrittenToTheDatabaseInBatchesAndEndedOnStop() = runTest {
        val rig = Rig("batches").apply { open() }
        try {
            val track = rig.holder.start(TrackRecordingMode.HIGH_ACCURACY, name = "Walk").getOrThrow()
            assertEquals(track.id, rig.holder.recordingTrackId.value)
            assertTrue(rig.holder.start(TrackRecordingMode.HIGH_ACCURACY).isFailure, "a second start while recording is refused")
            // The barometer's line before anything else (RECORD -352): its job runs beside the fixes', so a stop could come
            // before it logs. What the line says, and that it comes once, is asserted after the stop as before.
            waitFor("the barometer's line") { rig.infos.value.isNotEmpty() }
            (1..25).forEach { rig.send(it) }
            // Every fix taken in by the session (S4a), and the twentieth's batch stored; the five after it wait.
            waitFor("all 25 fixes taken in and the batch of twenty stored") { rig.fixesTaken.value == 25 && rig.read(track.id).points.size >= 20 }
            val beforeStop = rig.read(track.id).points.size
            rig.holder.stop().getOrThrow()
            assertNull(rig.holder.recordingTrackId.value, "not recording once the stop has returned")
            val read = rig.read(track.id)
            println("RECORDING ${platform()} batches: stored before the stop=$beforeStop, after=${read.points.size}, ended=${read.endedAtEpochMillis != null}, with pressure=${read.points.count { it.pressureHpa != null }}, infos=${rig.infos.value}")
            assertEquals(20, beforeStop, "the batch of twenty, and not the five after it, before the stop")
            assertEquals((1..25).map { reading(it).timestampEpochMillis }, read.points.map { it.timestampEpochMillis }, "every fix kept, in order")
            assertEquals((1..25).map { reading(it).lat }, read.points.map { it.lat })
            assertEquals(T0 + 1_000_000L, read.endedAtEpochMillis, "the stop ends the track")
            assertTrue(read.points.all { it.pressureHpa == null }, "no altimeter on the simulator: no point carries a pressure")
            assertEquals(
                listOf("No barometer readings on iOS (no altimeter, no motion permission or a Core Motion error; IosPressureProvider's line says which); track '${track.id}' reads its heights from smoothed GPS."),
                rig.infos.value,
                "the barometer line, worded for iOS, once (RECORD -311)",
            )
            assertEquals(emptyList(), rig.warnings.value)
        } finally {
            rig.close()
        }
    }

    /**
     * The reviewer's follow-up (RECORD -365): the fixes come before the barometer's first reading. What the product
     * guarantees in that order, read from the code: a point kept before the first reading carries no pressure (the session
     * pairs each fix with `latestPressure`, `null` until the barometer's collector sets it: RecordingSession.kt:98 and :85
     * at the pin); the line is written once, when the collector receives the provider's `null` (:84), whenever that comes
     * while the recording runs. It is not guaranteed if the recording stops first: the barometer's collector is a child of
     * the recording's job (IosRecording.kt:129-130) and the stop cancels that job (IosRecording.kt:163), so a stop before the
     * collector has its first value loses the line. That loss is stated here, not asserted; this test holds the order
     * "fixes first, then the barometer, then the stop".
     */
    @Test
    fun fixesBeforeTheBarometersFirstReadingCarryNoPressureAndTheLineFollowsOnce() = runTest {
        val release = CompletableDeferred<Unit>()
        val gated = object : PressureProvider {
            override val readings: Flow<PressureReading?> = flow {
                release.await()
                emitAll(IosBarometer.readings)
            }
        }
        val rig = Rig("fixes-first", gated).apply { open() }
        try {
            val track = rig.holder.start(TrackRecordingMode.HIGH_ACCURACY).getOrThrow()
            (1..25).forEach { rig.send(it) }
            waitFor("all 25 fixes taken in and the batch of twenty stored, the barometer held back") {
                rig.fixesTaken.value == 25 && rig.read(track.id).points.size >= 20
            }
            assertEquals(emptyList(), rig.infos.value, "no barometer line before the barometer's first reading")
            assertTrue(rig.read(track.id).points.all { it.pressureHpa == null }, "the points before the first reading carry no pressure")
            release.complete(Unit)
            waitFor("the barometer's line after the fixes") { rig.infos.value.isNotEmpty() }
            rig.holder.stop().getOrThrow()
            val read = rig.read(track.id)
            println("RECORDING ${platform()} fixes first: stored=${read.points.size}, with pressure=${read.points.count { it.pressureHpa != null }}, infos=${rig.infos.value}")
            assertEquals(25, read.points.size, "every fix kept")
            assertTrue(read.points.all { it.pressureHpa == null }, "no point carries a pressure")
            assertEquals(
                listOf("No barometer readings on iOS (no altimeter, no motion permission or a Core Motion error; IosPressureProvider's line says which); track '${track.id}' reads its heights from smoothed GPS."),
                rig.infos.value,
                "the barometer line, once, after the fixes",
            )
            assertEquals(emptyList(), rig.warnings.value)
        } finally {
            rig.close()
        }
    }

    @Test
    fun theLocationPermissionsEndStopsTheRecordingFlushesItsPointsAndEndsTheTrack() = runTest {
        val rig = Rig("denied").apply { open() }
        try {
            val track = rig.holder.start(TrackRecordingMode.HIGH_ACCURACY).getOrThrow()
            (1..3).forEach { rig.send(it) }
            check(rig.events.trySend(CoreLocationEvent.Denied(LocationAuthorization.DENIED)).isSuccess)
            // The track's end in the database, not the holder's state (S4b).
            waitFor("the track is ended") { rig.read(track.id).endedAtEpochMillis != null }
            val read = rig.read(track.id)
            println("RECORDING ${platform()} denied: stored=${read.points.size}, ended=${read.endedAtEpochMillis != null}, halts=${rig.holder.halts.value}")
            assertEquals(3, read.points.size, "the three fixes before the denial are flushed by the stop")
            assertEquals(T0 + 1_000_000L, read.endedAtEpochMillis)
            assertEquals(listOf(track.id), rig.holder.halts.value)
            assertNull(rig.holder.recordingTrackId.value)
        } finally {
            rig.close()
        }
    }

    /** S1: the caller of stop() is cancelled mid-stop, inside the end's clock read; the stop still writes and ends. */
    @Test
    fun aStopWhoseCallerIsCancelledMidStopStillFlushesAndEndsTheTrack() = runTest {
        val rig = Rig("cancelled-caller").apply { open() }
        try {
            val track = rig.holder.start(TrackRecordingMode.HIGH_ACCURACY).getOrThrow()
            (1..3).forEach { rig.send(it) }
            waitFor("all 3 fixes taken in") { rig.fixesTaken.value == 3 }
            val caller = CoroutineScope(SupervisorJob() + Dispatchers.Default).launch(start = CoroutineStart.LAZY) { rig.holder.stop() }
            rig.onEndClock = { caller.cancel() }
            rig.armEndClock()
            caller.start()
            caller.join()
            assertTrue(caller.isCancelled, "the caller was cancelled mid-stop")
            waitFor("the track is ended") { rig.read(track.id).endedAtEpochMillis != null }
            val read = rig.read(track.id)
            println("RECORDING ${platform()} cancelled caller: stored=${read.points.size}, ended=${read.endedAtEpochMillis != null}")
            assertEquals(3, read.points.size, "the three fixes are flushed though the caller was cancelled")
            assertEquals(T0 + 1_000_000L, read.endedAtEpochMillis)
            waitFor("not recording") { rig.holder.recordingTrackId.value == null }
        } finally {
            rig.close()
        }
    }

    /** S2: a halt for a track that is no longer recording leaves the recording started after it alone. */
    @Test
    fun aLateHaltForAnEndedTrackDoesNotStopTheNextRecording() = runTest {
        val rig = Rig("late-halt").apply { open() }
        try {
            val first = rig.holder.start(TrackRecordingMode.HIGH_ACCURACY).getOrThrow()
            rig.holder.stop().getOrThrow()
            val second = rig.holder.start(TrackRecordingMode.HIGH_ACCURACY).getOrThrow()
            rig.holder.haltFor(first.id)
            println("RECORDING ${platform()} late halt: recording=${rig.holder.recordingTrackId.value}, second ended=${rig.read(second.id).endedAtEpochMillis != null}, halts=${rig.holder.halts.value}")
            assertEquals(second.id, rig.holder.recordingTrackId.value, "the second recording still runs")
            assertNull(rig.read(second.id).endedAtEpochMillis, "the second track is not ended")
            assertEquals(emptyList(), rig.holder.halts.value, "no halt recorded for a track already ended")
            rig.holder.stop().getOrThrow()
        } finally {
            rig.close()
        }
    }

    private suspend fun waitFor(what: String, condition: suspend () -> Boolean) = withContext(Dispatchers.Default) {
        withTimeout(20_000L) {
            while (!condition()) delay(20L)
        }
        println("RECORDING ${platform()} waited for: $what")
    }

    private companion object {
        const val T0 = 1_790_000_000_000L

        /** Longer than the slowest failing run took for the whole test (1.5 s, job 146118345415). */
        const val BAROMETER_DELAY_MILLIS = 3_000L

        /** Fix [i]: 10 s and 0.001 degree (about 111 m) after fix i - 1, 4 m accuracy, on a whole second: every mode keeps it. */
        fun reading(i: Int) = CoreLocationReading(
            lat = 45.0 + i * 0.001,
            lng = -122.0,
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

        fun platform(): String =
            if (NSProcessInfo.processInfo.environment["SIMULATOR_UDID"] != null) "iosSimulatorArm64" else "ios (no SIMULATOR_UDID)"

        fun freshFolder(name: String): String {
            val folder = NSTemporaryDirectory().trimEnd('/') + "/ios-recording-test/" + name
            val fm = NSFileManager.defaultManager
            fm.removeItemAtPath(folder, null)
            check(fm.createDirectoryAtPath(folder, withIntermediateDirectories = true, attributes = null, error = null)) { "could not create $folder" }
            return folder
        }
    }
}
