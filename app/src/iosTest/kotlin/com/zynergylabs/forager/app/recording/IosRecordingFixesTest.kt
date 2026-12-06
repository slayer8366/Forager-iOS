package com.zynergylabs.forager.app.recording

import com.zynergylabs.forager.app.alert.IosAlerts
import com.zynergylabs.forager.app.alert.RecordingNotificationCenter
import com.zynergylabs.forager.app.data.ForagerRepositories
import com.zynergylabs.forager.app.domain.FixProvider
import com.zynergylabs.forager.app.domain.LocationFix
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
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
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

/**
 * The recording's one position source (the planner, RECORD -319; report `docs/audits/2026-12-05-off-track-alert-ios.md`,
 * section 3.3): the fixes the session hands K's listener appear on [IosRecording.fixes] while the recording runs, and
 * none before it begins or after it ends. On the simulator. Synthetic coordinates at 0, 0. Prints FIXES lines.
 */
@OptIn(ExperimentalForeignApi::class)
class IosRecordingFixesTest {

    @Test
    fun theListenerPublishesEachRawFixBetweenBeginAndEndAndNoneOutside() = runTest {
        val watches = IosAlerts(RecordingNotificationCenter()).watches
        val received = MutableStateFlow<List<LocationFix.Update>>(emptyList())
        val collector = launch(Dispatchers.Default, start = CoroutineStart.UNDISPATCHED) {
            watches.fixes.collect { fix -> received.update { it + fix } }
        }
        try {
            watches.returnOnFix(point(1), FixProvider.CORE_LOCATION)
            watches.begin(TRACK, TrackRecordingMode.HIGH_ACCURACY)
            watches.returnOnFix(point(2), FixProvider.CORE_LOCATION)
            watches.returnOnFix(point(3, accuracy = 30f), FixProvider.CORE_LOCATION_COARSE)
            waitFor("two fixes published") { received.value.size >= 2 }
            watches.end("another-track")
            watches.returnOnFix(point(4), FixProvider.CORE_LOCATION)
            waitFor("the fix after a late end for another track published") { received.value.size >= 3 }
            watches.end(TRACK)
            watches.returnOnFix(point(5), FixProvider.CORE_LOCATION)
            withContext(Dispatchers.Default) { delay(300L) } // real time: a fix wrongly published would arrive in it
            println("FIXES listener: ${received.value.map { "${it.timestampEpochMillis - T0}:${it.provider}" }}")
            assertEquals(
                listOf(update(2, FixProvider.CORE_LOCATION), update(3, FixProvider.CORE_LOCATION_COARSE, accuracy = 30f), update(4, FixProvider.CORE_LOCATION)),
                received.value,
                "each fix between begin and end, every field and the provider as the session gave them; none before begin, none after the end",
            )
        } finally {
            collector.cancel()
        }
    }

    @Test
    fun aFixFedToTheHoldersSessionAppearsOnItsFlowAndNoneAfterTheStop() = runTest {
        val folder = freshFolder("fixes")
        val repositories = ForagerRepositories.open("$folder/forager.db")
        val events = Channel<CoreLocationEvent>(Channel.UNLIMITED)
        val holder = IosRecording(
            repositories = repositories,
            locationTracker = IosLocationTracker(events.receiveAsFlow()),
            pressureProvider = object : PressureProvider { override val readings: Flow<PressureReading?> = flowOf(null) },
            elapsedRealtime = { (NSProcessInfo.processInfo.systemUptime * 1_000_000_000.0).toLong() },
            currentTime = { T0 },
            idGenerator = { "fixes-track" },
            log = object : RecordingLog {
                override fun info(message: String) = Unit
                override fun warn(message: String, error: Throwable?) = println("FIXES holder warn: $message $error")
            },
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
            watches = IosAlerts(RecordingNotificationCenter()).watches,
        )
        val received = MutableStateFlow<List<LocationFix.Update>>(emptyList())
        val collector = launch(Dispatchers.Default, start = CoroutineStart.UNDISPATCHED) {
            holder.fixes.collect { fix -> received.update { it + fix } }
        }
        try {
            holder.start(TrackRecordingMode.HIGH_ACCURACY).getOrThrow()
            for (i in 1..3) events.trySend(CoreLocationEvent.Fix(reading(i)))
            waitFor("three fixes on the holder's flow") { received.value.size >= 3 }
            holder.stop().getOrThrow()
            events.trySend(CoreLocationEvent.Fix(reading(4)))
            withContext(Dispatchers.Default) { delay(300L) } // real time: a fix wrongly published would arrive in it
            println("FIXES holder: ${received.value.map { "${it.lat},${it.timestampEpochMillis - T0},${it.provider},${it.accuracyMeters}" }}")
            assertEquals(listOf(1, 2, 3).map { it * 0.001 }, received.value.map { it.lat }, "the session's fixes, in order, and none after the stop")
            assertEquals(listOf(1, 2, 3).map { T0 + it * 10_000L }, received.value.map { it.timestampEpochMillis })
            assertEquals(List(3) { FixProvider.CORE_LOCATION }, received.value.map { it.provider })
            assertEquals(List(3) { 4f }, received.value.map { it.accuracyMeters })
        } finally {
            collector.cancel()
            holder.close()
            repositories.close()
        }
    }

    private suspend fun waitFor(what: String, condition: suspend () -> Boolean) = withContext(Dispatchers.Default) {
        withTimeout(20_000L) {
            while (!condition()) delay(20L)
        }
        println("FIXES waited for: $what")
    }

    private companion object {
        const val TRACK = "track-1"
        const val T0 = 1_790_000_000_000L

        fun point(i: Int, accuracy: Float = 4f) = TrackPoint(
            lat = i * 0.001, lng = 0.0, altitude = 100.0, accuracyMeters = accuracy, timestampEpochMillis = T0 + i * 10_000L,
            speedMetersPerSecond = 1.4f, speedAccuracyMetersPerSecond = 0.5f,
        )

        fun update(i: Int, provider: FixProvider, accuracy: Float = 4f) = LocationFix.Update(
            lat = i * 0.001, lng = 0.0, altitude = 100.0, accuracyMeters = accuracy, timestampEpochMillis = T0 + i * 10_000L,
            provider = provider, speedMetersPerSecond = 1.4f, speedAccuracyMetersPerSecond = 0.5f,
        )

        fun reading(i: Int) = CoreLocationReading(
            lat = i * 0.001,
            lng = 0.0,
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
            val folder = NSTemporaryDirectory().trimEnd('/') + "/ios-recording-fixes-test/" + name
            val fm = NSFileManager.defaultManager
            fm.removeItemAtPath(folder, null)
            check(fm.createDirectoryAtPath(folder, withIntermediateDirectories = true, attributes = null, error = null)) { "could not create $folder" }
            return folder
        }
    }
}
