package com.zynergylabs.forager.app.recording

import com.zynergylabs.forager.app.alert.IosAlerts
import com.zynergylabs.forager.app.alert.OFF_TRACK_NOTIFICATION_IDENTIFIER
import com.zynergylabs.forager.app.alert.RECORDING_ALERTS_DELIVERED
import com.zynergylabs.forager.app.alert.RECORDING_ALERTS_PENDING
import com.zynergylabs.forager.app.alert.RecordingNotificationCenter
import com.zynergylabs.forager.app.alert.SUNDOWN_NOTIFICATION_IDENTIFIER
import com.zynergylabs.forager.app.data.ForagerRepositories
import com.zynergylabs.forager.app.domain.CurrentTimeProvider
import com.zynergylabs.forager.app.domain.PressureProvider
import com.zynergylabs.forager.app.domain.PressureReading
import com.zynergylabs.forager.app.domain.RecordingLog
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.domain.model.TrackRecordingMode
import com.zynergylabs.forager.app.location.CoreLocationEvent
import com.zynergylabs.forager.app.location.CoreLocationReading
import com.zynergylabs.forager.app.location.IosLocationTracker
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import platform.Foundation.NSFileManager
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSTemporaryDirectory
import platform.UserNotifications.UNNotificationInterruptionLevel

/**
 * K through the iOS holder itself, after the swap of `NoWatches` (dispatch 2026-12-05-off-track-alert-ios; report
 * `docs/audits/2026-12-05-off-track-alert-ios.md`): [IosRecording.start] begins the watch, the session feeds it, a walk off
 * the path on the return posts one request, and [IosRecording.stop] ends the watch and takes the request down. The
 * screen's calls at Return are made here as J will make them. Synthetic coordinates at 0, 0. Prints ALERT lines.
 */
@OptIn(ExperimentalForeignApi::class)
class IosRecordingAlertTest {

    @Test
    fun theHolderBeginsFeedsAndEndsTheWatchSoAWalkOffThePathAlertsAndTheStopTakesItDown() = runTest {
        val folder = freshFolder("holder")
        val repositories = ForagerRepositories.open("$folder/forager.db")
        val events = Channel<CoreLocationEvent>(Channel.UNLIMITED)
        val center = RecordingNotificationCenter()
        // The watches' clock is the walk's own time, not the wall clock (RECORD -352): on the wall clock the sundown watch
        // posted its heads-up whenever the run fell in the 90 minutes before sunset at 0, 0 (runs 47812009914, 47818088448,
        // 47834624029 and 47848937554, 16:33 to 17:42 UTC). At T0 (14:13 UTC) sunset there is at about 17:56 UTC, so the
        // heads-up's window opens over two hours after the walk; an off-track alert is the only one due.
        val alerts = IosAlerts(center, clock = CurrentTimeProvider { T0 })
        val holder = IosRecording(
            repositories = repositories,
            locationTracker = IosLocationTracker(events.receiveAsFlow()),
            pressureProvider = object : PressureProvider { override val readings: Flow<PressureReading?> = flowOf(null) },
            elapsedRealtime = { (NSProcessInfo.processInfo.systemUptime * 1_000_000_000.0).toLong() },
            currentTime = { T0 },
            idGenerator = { "holder-track" },
            log = object : RecordingLog {
                override fun info(message: String) = Unit
                override fun warn(message: String, error: Throwable?) = println("ALERT holder warn: $message $error")
            },
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
            watches = alerts.watches,
        )
        try {
            val track = holder.start(TrackRecordingMode.HIGH_ACCURACY).getOrThrow()
            assertEquals(track.id, alerts.returnWatch.state.value.trackId, "start begins the watch for the track")
            alerts.returnWatch.setStartPoint(track.id, TrackPoint(0.0, 0.0, 100.0, 4f, T0))
            // The walk out, points 0 to OUT, and one more on the same line. The session hands a fix to the watch, then keeps
            // it, one fix at a time; so once the watch has measured the last one, every point before it is kept. Return is
            // tapped once, after that, as the screen would. (Tapping it while the walk out still arrived judged the rest of
            // the walk out against a part of the path: run 47491291838 alerted twice.)
            for (i in 0..OUT + 1) events.trySend(CoreLocationEvent.Fix(reading(i, lat = i * 0.001, lng = 0.0)))
            waitFor("the watch has measured the last point of the walk out") {
                (alerts.returnWatch.state.value.returnToStart?.distanceMeters ?: 0.0) > (OUT + 0.5) * 111.0
            }
            assertEquals(true, alerts.returnWatch.startReturn(track.id), "Return accepted")
            println("ALERT holder: path at Return=${alerts.returnWatch.pathPointCount} points")
            assertTrue(alerts.returnWatch.pathPointCount >= OUT + 1, "the walk out is the path")
            for (i in 2..4) events.trySend(CoreLocationEvent.Fix(reading(OUT + i, lat = (OUT + 1) * 0.001, lng = 0.001)))
            waitFor("one request") { center.added.size == 1 }
            val request = center.added.single()
            println("ALERT holder: id=${request.identifier}, level=${request.content.interruptionLevel}, title=${request.content.title}")
            assertEquals(OFF_TRACK_NOTIFICATION_IDENTIFIER, request.identifier)
            assertEquals(UNNotificationInterruptionLevel.UNNotificationInterruptionLevelActive, request.content.interruptionLevel)
            holder.stop().getOrThrow()
            println("ALERT holder stop: removed delivered=${center.removedDelivered}, pending=${center.removedPending}")
            assertEquals(listOf(RECORDING_ALERTS_DELIVERED), center.removedDelivered, "the stop takes the alert down")
            assertEquals(listOf(RECORDING_ALERTS_PENDING), center.removedPending)
            assertNull(alerts.returnWatch.state.value.trackId, "the stop ends the watch")
            assertEquals(1, center.added.size)
        } finally {
            holder.close()
            repositories.close()
        }
    }

    /**
     * The reviewer's follow-up (RECORD -365): with the watches' clock inside the sundown heads-up's window at 0, 0, the walk
     * and the stray of the test above post exactly one off-track request and exactly one sundown request, under their own
     * identifiers. Both alerts are due; neither is posted twice, and neither stands in for the other. The second sundown
     * tick (15 s after the start, IosRecording.kt's SUNDOWN_TICK_MILLIS) is waited past, so a repeat from it would show.
     */
    @Test
    fun insideTheSundownWindowAStrayPostsOneOffTrackAndOneSundownRequest() = runTest {
        val folder = freshFolder("together")
        val repositories = ForagerRepositories.open("$folder/forager.db")
        val events = Channel<CoreLocationEvent>(Channel.UNLIMITED)
        val center = RecordingNotificationCenter()
        val alerts = IosAlerts(center, clock = CurrentTimeProvider { IN_SUNDOWN_WINDOW })
        val holder = IosRecording(
            repositories = repositories,
            locationTracker = IosLocationTracker(events.receiveAsFlow()),
            pressureProvider = object : PressureProvider { override val readings: Flow<PressureReading?> = flowOf(null) },
            elapsedRealtime = { (NSProcessInfo.processInfo.systemUptime * 1_000_000_000.0).toLong() },
            currentTime = { IN_SUNDOWN_WINDOW },
            idGenerator = { "together-track" },
            log = object : RecordingLog {
                override fun info(message: String) = Unit
                override fun warn(message: String, error: Throwable?) = println("ALERT together warn: $message $error")
            },
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
            watches = alerts.watches,
        )
        val started = NSProcessInfo.processInfo.systemUptime
        try {
            val track = holder.start(TrackRecordingMode.HIGH_ACCURACY).getOrThrow()
            alerts.returnWatch.setStartPoint(track.id, TrackPoint(0.0, 0.0, 100.0, 4f, IN_SUNDOWN_WINDOW))
            for (i in 0..OUT + 1) events.trySend(CoreLocationEvent.Fix(reading(i, lat = i * 0.001, lng = 0.0)))
            waitFor("the watch has measured the last point of the walk out") {
                (alerts.returnWatch.state.value.returnToStart?.distanceMeters ?: 0.0) > (OUT + 0.5) * 111.0
            }
            assertEquals(true, alerts.returnWatch.startReturn(track.id), "Return accepted")
            for (i in 2..4) events.trySend(CoreLocationEvent.Fix(reading(OUT + i, lat = (OUT + 1) * 0.001, lng = 0.001)))
            waitFor("an off-track request") { center.added.any { it.identifier == OFF_TRACK_NOTIFICATION_IDENTIFIER } }
            waitFor("a sundown request") { center.added.any { it.identifier == SUNDOWN_NOTIFICATION_IDENTIFIER } }
            // Past the second sundown tick, and three more fixes off the path, so a second post of either would be here.
            for (i in 5..7) events.trySend(CoreLocationEvent.Fix(reading(OUT + i, lat = (OUT + 1) * 0.001, lng = 0.001)))
            waitFor("16 s since the start") { NSProcessInfo.processInfo.systemUptime - started > 16.0 }
            val ids = center.added.map { it.identifier }
            println("ALERT together: requests=$ids, titles=${center.added.map { it.content.title }}")
            assertEquals(1, ids.count { it == OFF_TRACK_NOTIFICATION_IDENTIFIER }, "exactly one off-track request: $ids")
            assertEquals(1, ids.count { it == SUNDOWN_NOTIFICATION_IDENTIFIER }, "exactly one sundown request: $ids")
            assertEquals(2, ids.size, "nothing else posted: $ids")
            holder.stop().getOrThrow()
            assertEquals(listOf(RECORDING_ALERTS_DELIVERED), center.removedDelivered, "the stop takes both down")
        } finally {
            holder.close()
            repositories.close()
        }
    }

    private suspend fun waitFor(what: String, condition: suspend () -> Boolean) = withContext(Dispatchers.Default) {
        withTimeout(20_000L) {
            while (!condition()) delay(20L)
        }
        println("ALERT holder waited for: $what")
    }

    private companion object {
        const val OUT = 10
        const val T0 = 1_790_000_000_000L

        /** 16:40 UTC on T0's day: sunset at 0, 0 about 17:56, the heads-up due from about 16:26 (60 + 30 minutes before). */
        const val IN_SUNDOWN_WINDOW = 1_790_008_800_000L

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

        fun freshFolder(name: String): String {
            val folder = NSTemporaryDirectory().trimEnd('/') + "/ios-recording-alert-test/" + name
            val fm = NSFileManager.defaultManager
            fm.removeItemAtPath(folder, null)
            check(fm.createDirectoryAtPath(folder, withIntermediateDirectories = true, attributes = null, error = null)) { "could not create $folder" }
            return folder
        }
    }
}
