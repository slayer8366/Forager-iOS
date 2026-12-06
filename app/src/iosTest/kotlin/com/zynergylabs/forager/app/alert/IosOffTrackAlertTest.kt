package com.zynergylabs.forager.app.alert

import com.zynergylabs.forager.app.data.ForagerRepositories
import com.zynergylabs.forager.app.domain.ElapsedRealtimeClock
import com.zynergylabs.forager.app.domain.FixProvider
import com.zynergylabs.forager.app.domain.PressureProvider
import com.zynergylabs.forager.app.domain.PressureReading
import com.zynergylabs.forager.app.domain.RecordTrackPointsUseCase
import com.zynergylabs.forager.app.domain.RecordingFixListener
import com.zynergylabs.forager.app.domain.RecordingLog
import com.zynergylabs.forager.app.domain.RecordingSession
import com.zynergylabs.forager.app.domain.StartTrackUseCase
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.domain.model.TrackRecordingMode
import com.zynergylabs.forager.app.location.CoreLocationEvent
import com.zynergylabs.forager.app.location.CoreLocationReading
import com.zynergylabs.forager.app.location.IosLocationTracker
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import platform.Foundation.NSFileManager
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSTemporaryDirectory
import platform.UserNotifications.UNNotificationInterruptionLevel
import platform.UserNotifications.UNNotificationRequest

/**
 * K on the simulator (dispatch 2026-12-05-off-track-alert-ios; report `docs/audits/2026-12-05-off-track-alert-ios.md`,
 * 1.7): walks off the path through the real shared [com.zynergylabs.forager.app.domain.ReturnWatch] and
 * [com.zynergylabs.forager.app.domain.OffTrackJudge], [com.zynergylabs.forager.app.recording.IosRecordingWatches] and
 * [IosAlertDelivery], and reads back the notification requests made to the centre. The port records; the requests are
 * the real `UNNotificationRequest`s. Coordinates are a synthetic grid at 0, 0; 0.001 degree is about 111 m.
 * Prints ALERT lines (read from the XML by app.yml, not gating).
 */
@OptIn(ExperimentalForeignApi::class)
class IosOffTrackAlertTest {

    private class Rig {
        val center = RecordingNotificationCenter()
        val alerts = IosAlerts(center)
        val watches = alerts.watches

        /** The walk out: [OUT] points north along longitude 0, 10 s apart, each fed raw and kept, as the session does. */
        fun walkOutAndReturn(trackId: String = TRACK) {
            watches.begin(trackId, TrackRecordingMode.HIGH_ACCURACY)
            alerts.returnWatch.setStartPoint(trackId, point(0, lat = 0.0, lng = 0.0))
            for (i in 0..OUT) {
                val p = point(i, lat = i * 0.001, lng = 0.0)
                watches.returnOnFix(p, FixProvider.CORE_LOCATION)
                watches.returnOnKeptPoint(p)
            }
            assertTrue(alerts.returnWatch.startReturn(trackId), "Return accepted")
        }

        /** One raw fix at second-step [i], [east] degrees east of the path at the path's far end. */
        fun fix(i: Int, east: Double, accuracy: Float = 4f, provider: FixProvider = FixProvider.CORE_LOCATION) =
            watches.returnOnFix(point(i, lat = OUT * 0.001, lng = east, accuracy = accuracy), provider)
    }

    @Test
    fun aWalkOffThePathPostsOneOrdinaryOffTrackNotificationWithAndroidsWords() {
        val rig = Rig()
        rig.walkOutAndReturn()
        rig.fix(OUT + 1, east = 0.001)
        rig.fix(OUT + 2, east = 0.001)
        assertEquals(0, rig.center.added.size, "two off readings 10 s apart are not yet 15 s and three readings")
        rig.fix(OUT + 3, east = 0.001)
        println("ALERT ${platform()} off: requests after the third off reading=${rig.center.added.size}, isOffTrack=${rig.alerts.returnWatch.state.value.isOffTrack}")
        assertEquals(1, rig.center.added.size, "one request on the third off reading, 20 s after the first")
        assertOffTrackRequest(rig.center.added.single())
        assertTrue(rig.alerts.returnWatch.state.value.isOffTrack)
    }

    @Test
    fun aStrayThatLastsIsNotRemindedOf() {
        val rig = Rig()
        rig.walkOutAndReturn()
        for (i in 1..9) rig.fix(OUT + i, east = 0.001)
        assertEquals(1, rig.center.added.size, "once per stray: no second request over 80 s off the path")
    }

    @Test
    fun backOnThePathRearmsAndASecondStrayReplacesTheFirstButTheNotificationIsNotTakenDownOnReturning() {
        val rig = Rig()
        rig.walkOutAndReturn()
        for (i in 1..3) rig.fix(OUT + i, east = 0.001)
        assertEquals(1, rig.center.added.size)
        rig.fix(OUT + 4, east = 0.0)
        rig.fix(OUT + 5, east = 0.0)
        rig.fix(OUT + 6, east = 0.0)
        assertTrue(!rig.alerts.returnWatch.state.value.isOffTrack, "back on the path 10 s: re-armed")
        assertEquals(emptyList(), rig.center.removedDelivered, "back on the path takes nothing down (report 1.5, O5; as Android)")
        assertEquals(emptyList(), rig.center.removedPending)
        for (i in 7..9) rig.fix(OUT + i, east = -0.001)
        println("ALERT ${platform()} second stray: requests=${rig.center.added.map { it.identifier }}")
        assertEquals(2, rig.center.added.size, "a second stray after re-arming alerts again")
        assertEquals(rig.center.added[0].identifier, rig.center.added[1].identifier, "the same identifier, so the second replaces the first")
        assertOffTrackRequest(rig.center.added[1])
    }

    @Test
    fun theRecordingsEndTakesTheAlertDownAndALateEndForAnotherTrackDoesNothing() {
        val rig = Rig()
        rig.walkOutAndReturn()
        for (i in 1..3) rig.fix(OUT + i, east = 0.001)
        rig.watches.end("another-track")
        assertEquals(emptyList(), rig.center.removedDelivered, "a late end for another track removes nothing")
        assertEquals(TRACK, rig.alerts.returnWatch.state.value.trackId, "and does not end the watch")
        rig.watches.end(TRACK)
        println("ALERT ${platform()} end: removed delivered=${rig.center.removedDelivered}, pending=${rig.center.removedPending}")
        assertEquals(listOf(RECORDING_ALERTS_DELIVERED), rig.center.removedDelivered)
        assertEquals(listOf(RECORDING_ALERTS_PENDING), rig.center.removedPending)
        assertNull(rig.alerts.returnWatch.state.value.trackId, "the watch is ended")
        assertTrue(!rig.alerts.returnWatch.state.value.isBegun)
    }

    @Test
    fun offThePathWhileRecordingButNotReturningPostsNothing() {
        val rig = Rig()
        rig.watches.begin(TRACK, TrackRecordingMode.HIGH_ACCURACY)
        rig.alerts.returnWatch.setStartPoint(TRACK, point(0, lat = 0.0, lng = 0.0))
        for (i in 0..OUT) point(i, lat = i * 0.001, lng = 0.0).let { rig.watches.returnOnFix(it, FixProvider.CORE_LOCATION); rig.watches.returnOnKeptPoint(it) }
        for (i in 1..6) rig.fix(OUT + i, east = 0.002)
        assertEquals(0, rig.center.added.size, "the judge runs only while returning")
    }

    @Test
    fun coarseFixesMayNotActSoTheyNeverAlert() {
        val rig = Rig()
        rig.walkOutAndReturn()
        for (i in 1..6) rig.fix(OUT + i, east = 0.002, accuracy = 30f, provider = FixProvider.CORE_LOCATION_COARSE)
        assertEquals(0, rig.center.added.size, "CORE_LOCATION_COARSE fixes are skipped by the judge")
    }

    @Test
    fun theClearAtLaunchRemovesALeftAlert() {
        val rig = Rig()
        rig.alerts.clearLeftAlerts()
        assertEquals(listOf(RECORDING_ALERTS_DELIVERED), rig.center.removedDelivered)
        assertEquals(listOf(RECORDING_ALERTS_PENDING), rig.center.removedPending)
    }

    @Test
    fun theListenerForwardsFixesToTheSundownAndBackByWatches() {
        // Step 2 (RECORD -326): the shared watches answer. The sundown watch asks for an evaluation on a recording's first
        // fix (SundownWatch.onFix), the Back by watch only once a time set has come.
        val rig = Rig()
        rig.watches.begin(TRACK, TrackRecordingMode.HIGH_ACCURACY)
        val p = point(1, lat = 0.0, lng = 0.0)
        assertEquals(true, rig.watches.sundownOnFix(p, FixProvider.CORE_LOCATION), "the first fix evaluates at once")
        assertEquals(false, rig.watches.sundownOnFix(point(2, lat = 0.0, lng = 0.0), FixProvider.CORE_LOCATION))
        assertEquals(false, rig.watches.backByOnFix(p, FixProvider.CORE_LOCATION), "no Back by set")
    }

    /**
     * End to end through the shared [RecordingSession], the way the holder will run it after the swap: G's
     * [IosLocationTracker] fed Core Location readings, H's database at a test path, the listener the session calls.
     */
    @Test
    fun aWalkOffThePathThroughTheRecordingSessionPostsOneRequest() = runTest {
        val folder = freshFolder("session")
        val repositories = ForagerRepositories.open("$folder/forager.db")
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val events = Channel<CoreLocationEvent>(Channel.UNLIMITED)
        val center = RecordingNotificationCenter()
        val alerts = IosAlerts(center)
        val kept = MutableStateFlow(0)
        val raw = MutableStateFlow(0)
        try {
            val track = StartTrackUseCase(repositories.tracks, { T0 }, { "session-track" })("Walk").getOrThrow()
            val counting = object : RecordingFixListener by alerts.watches {
                override fun returnOnFix(point: TrackPoint, provider: FixProvider) {
                    alerts.watches.returnOnFix(point, provider)
                    raw.update { it + 1 }
                }
                override fun returnOnKeptPoint(point: TrackPoint) {
                    alerts.watches.returnOnKeptPoint(point)
                    kept.update { it + 1 }
                }
            }
            val session = RecordingSession(
                trackId = track.id,
                mode = TrackRecordingMode.HIGH_ACCURACY,
                locationTracker = IosLocationTracker(events.receiveAsFlow()),
                pressureProvider = object : PressureProvider { override val readings: Flow<PressureReading?> = flowOf(null) },
                elapsedRealtime = ElapsedRealtimeClock { (NSProcessInfo.processInfo.systemUptime * 1_000_000_000.0).toLong() },
                recordTrackPoints = RecordTrackPointsUseCase(repositories.tracks),
                listener = counting,
                log = object : RecordingLog {
                    override fun info(message: String) = Unit
                    override fun warn(message: String, error: Throwable?) = println("ALERT session warn: $message $error")
                },
                evaluateSundownNow = {},
                evaluateBackByNow = {},
                onPermissionDenied = {},
            )
            alerts.watches.begin(track.id, TrackRecordingMode.HIGH_ACCURACY)
            val job = scope.launch { session.launchFixes(this) }
            for (i in 0..OUT) events.trySend(CoreLocationEvent.Fix(reading(i, lat = i * 0.001, lng = 0.0)))
            waitFor("the walk out taken in and kept") { kept.value == OUT + 1 }
            // The screen's calls at Return (J's), with the first point as the start, as Android's screen gives it.
            alerts.returnWatch.setStartPoint(track.id, point(0, lat = 0.0, lng = 0.0))
            assertTrue(alerts.returnWatch.startReturn(track.id))
            for (i in 1..3) events.trySend(CoreLocationEvent.Fix(reading(OUT + i, lat = OUT * 0.001, lng = 0.001)))
            waitFor("the three off readings taken in") { raw.value == OUT + 4 }
            println("ALERT ${platform()} session: raw=${raw.value}, kept=${kept.value}, requests=${center.added.size}")
            assertEquals(1, center.added.size, "one request, through the session's calls")
            assertOffTrackRequest(center.added.single())
            job.cancel()
            job.join()
            session.flush()
            alerts.watches.end(track.id)
            assertEquals(listOf(RECORDING_ALERTS_DELIVERED), center.removedDelivered)
        } finally {
            scope.cancel()
            repositories.close()
        }
    }

    private fun assertOffTrackRequest(request: UNNotificationRequest) {
        val content = request.content
        println("ALERT ${platform()} request: id=${request.identifier}, title=${content.title}, body=${content.body}, level=${content.interruptionLevel}, sound=${content.sound != null}, trigger=${request.trigger}")
        assertEquals("forager.off-track", request.identifier)
        assertEquals("Off track", content.title, "Android's title (strings.xml:31)")
        assertEquals("You're far from the trail and your track. The line on the map shows the way back.", content.body, "Android's text (strings.xml:32)")
        assertEquals(UNNotificationInterruptionLevel.UNNotificationInterruptionLevelActive, content.interruptionLevel, "ordinary: the owner, RECORD -305 answer 6")
        assertNotNull(content.sound, "the default sound")
        assertNull(request.trigger, "delivered at once")
    }

    private suspend fun waitFor(what: String, condition: suspend () -> Boolean) = withContext(Dispatchers.Default) {
        withTimeout(20_000L) {
            while (!condition()) delay(20L)
        }
        println("ALERT ${platform()} waited for: $what")
    }

    private companion object {
        const val TRACK = "track-1"
        const val OUT = 10
        const val T0 = 1_790_000_000_000L

        fun point(i: Int, lat: Double, lng: Double, accuracy: Float = 4f) =
            TrackPoint(lat = lat, lng = lng, altitude = 100.0, accuracyMeters = accuracy, timestampEpochMillis = T0 + i * 10_000L)

        fun reading(i: Int, lat: Double, lng: Double) = CoreLocationReading(
            lat = lat,
            lng = lng,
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
            val folder = NSTemporaryDirectory().trimEnd('/') + "/ios-off-track-alert-test/" + name
            val fm = NSFileManager.defaultManager
            fm.removeItemAtPath(folder, null)
            check(fm.createDirectoryAtPath(folder, withIntermediateDirectories = true, attributes = null, error = null)) { "could not create $folder" }
            return folder
        }
    }
}
