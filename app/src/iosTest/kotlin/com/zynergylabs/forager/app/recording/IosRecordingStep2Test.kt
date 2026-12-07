package com.zynergylabs.forager.app.recording

import com.zynergylabs.forager.app.alert.BACK_BY_NOTIFICATION_IDENTIFIER
import com.zynergylabs.forager.app.alert.IosAlerts
import com.zynergylabs.forager.app.alert.RecordingNotificationCenter
import com.zynergylabs.forager.app.data.ForagerRepositories
import com.zynergylabs.forager.app.domain.CurrentTimeProvider
import com.zynergylabs.forager.app.domain.PressureProvider
import com.zynergylabs.forager.app.domain.PressureReading
import com.zynergylabs.forager.app.domain.RecordingLog
import com.zynergylabs.forager.app.domain.model.TrackRecordingMode
import com.zynergylabs.forager.app.location.CoreLocationEvent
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.test.runTest
import platform.Foundation.NSFileManager
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSTemporaryDirectory

/**
 * Step 2 through the holder (report 1.4): a recording begins the sundown and Back by watches with the return watch, a
 * Back by set during it is handed to iOS, and the stop ends both watches and removes the pending Back by. Prints STEP2.
 */
@OptIn(ExperimentalForeignApi::class)
class IosRecordingStep2Test {

    @Test
    fun theHolderBeginsBothWatchesAndItsStopRemovesAPendingBackBy() = runTest {
        val folder = NSTemporaryDirectory().trimEnd('/') + "/ios-recording-step2-test"
        NSFileManager.defaultManager.removeItemAtPath(folder, null)
        check(NSFileManager.defaultManager.createDirectoryAtPath(folder, withIntermediateDirectories = true, attributes = null, error = null))
        val repositories = ForagerRepositories.open("$folder/forager.db")
        val center = RecordingNotificationCenter()
        val alerts = IosAlerts(center, clock = CurrentTimeProvider { T0 }).also { it.attach(repositories) }
        val holder = IosRecording(
            repositories = repositories,
            locationTracker = IosLocationTracker(Channel<CoreLocationEvent>(Channel.UNLIMITED).receiveAsFlow()),
            pressureProvider = object : PressureProvider { override val readings: Flow<PressureReading?> = flowOf(null) },
            elapsedRealtime = { (NSProcessInfo.processInfo.systemUptime * 1_000_000_000.0).toLong() },
            currentTime = { T0 },
            idGenerator = { "step2-track" },
            log = object : RecordingLog {
                override fun info(message: String) = Unit
                override fun warn(message: String, error: Throwable?) = println("STEP2 holder warn: $message $error")
            },
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
            watches = alerts.watches,
        )
        try {
            val track = holder.start(TrackRecordingMode.HIGH_ACCURACY).getOrThrow()
            assertEquals(track.id, alerts.watches.recordingTrackId, "the recording's track, which answers are routed by")
            assertTrue(alerts.backBy.set(track.id, T0 + HOUR), "Back by accepted for the recording begun")
            assertEquals(1, center.added.count { it.identifier == BACK_BY_NOTIFICATION_IDENTIFIER }, "handed to iOS")
            holder.stop().getOrThrow()
            println("STEP2 holder stop: removed pending=${center.removedPending}, delivered=${center.removedDelivered}")
            assertTrue(center.removedPending.any { BACK_BY_NOTIFICATION_IDENTIFIER in it }, "the stop removes the pending Back by")
            assertNull(alerts.backBy.shown.value)
            assertNull(alerts.watches.recordingTrackId)
        } finally {
            holder.close()
            repositories.close()
        }
    }

    private companion object {
        const val T0 = 1_790_000_000_000L
        const val HOUR = 60L * 60L * 1_000L
    }
}
