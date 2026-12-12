package com.zynergylabs.forager.app.journal

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.runComposeUiTest
import com.zynergylabs.forager.app.alert.IosAlerts
import com.zynergylabs.forager.app.alert.RecordingNotificationCenter
import com.zynergylabs.forager.app.data.ForagerRepositories
import com.zynergylabs.forager.app.domain.PressureProvider
import com.zynergylabs.forager.app.domain.PressureReading
import com.zynergylabs.forager.app.domain.RecordingLog
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackRecordingMode
import com.zynergylabs.forager.app.frame.FrameMessages
import com.zynergylabs.forager.app.frame.FrameShare
import com.zynergylabs.forager.app.frame.FrameShareResult
import com.zynergylabs.forager.app.frame.frameColors
import com.zynergylabs.forager.app.location.CoreLocationEvent
import com.zynergylabs.forager.app.location.CoreLocationReading
import com.zynergylabs.forager.app.location.IosLocationTracker
import com.zynergylabs.forager.app.location.LocationAuthorization
import com.zynergylabs.forager.app.recording.IosRecording
import com.zynergylabs.forager.app.recording.IosRecordingWatches
import kotlin.concurrent.Volatile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import kotlin.test.fail
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import platform.Foundation.NSFileManager
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSTemporaryDirectory
import platform.posix.usleep

/**
 * The follow-up's recording item: the Journal list was read only when its page was composed, so a recording that ended while
 * the tab was open (the location permission lost and the holder halting it; any end but Maps' Stop) kept reading
 * "recording" until the tab was entered again. Android's Records list reloads on the recording service's report that it
 * stored a track's end (`TrackEnds`; TrackRecordingViewModel.kt:376-379 and :424-425 at c38f2f5e2).
 *
 * End to end on the simulator: the iOS recording holder ([IosRecording]) on a database at a test path, fed fake Core
 * Location events, and a [JournalState] reading the same database and following the process's watches as the app wires it
 * ([journalRecordingChanges]). The end's write is made slow on purpose, so a reload started before the end is stored (on the
 * watch's end, which comes before the flush) would read the track still open. Real dispatchers; every wait is bounded.
 */
@OptIn(ExperimentalForeignApi::class, ExperimentalTestApi::class)
class JournalRecordingTest {
    private object Texts : JournalTexts {
        override fun dateTime(epochMillis: Long) = "DATE($epochMillis)"
        override val unit = DistanceUnit.KILOMETERS
        override val decimalSeparator = '.'
    }

    private class Rig(val repositories: ForagerRepositories) {
        val events = Channel<CoreLocationEvent>(Channel.UNLIMITED)
        val watches: IosRecordingWatches = IosAlerts(RecordingNotificationCenter()).watches

        /** Once set, each clock read sleeps first: the end's read, just before its write, made slow. */
        @Volatile var slowClock = false
        private var nextId = 0
        val holder = IosRecording(
            repositories = repositories,
            locationTracker = IosLocationTracker(events.receiveAsFlow()),
            pressureProvider = object : PressureProvider { override val readings: Flow<PressureReading?> = flowOf(null) },
            elapsedRealtime = { (NSProcessInfo.processInfo.systemUptime * 1_000_000_000.0).toLong() },
            currentTime = {
                if (slowClock) usleep(SLOW_END_MICROS)
                T0
            },
            idGenerator = { "journal-recording-${++nextId}" },
            log = object : RecordingLog {
                override fun info(message: String) = Unit
                override fun warn(message: String, error: Throwable?) = println("JOURNAL-RECORDING holder warn: $message $error")
            },
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
            watches = watches,
        )
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val state = JournalState(
            source = JournalTrackSource { repositories.tracks.getAll() },
            // A delete is offered so canDelete says whether the row is still taken for a recording (app run 48556052756: with
            // no delete action canDelete is false for every track, which the test misread as the end not shown).
            actions = JournalActions(delete = TrackDelete { Result.success(Unit) }),
            messages = FrameMessages(),
            share = object : FrameShare {
                override fun shareFile(path: String, onFinished: (FrameShareResult) -> Unit) = onFinished(FrameShareResult.CANCELLED)
            },
            remover = SharedFileRemover { },
            prompt = null,
            texts = Texts,
            scope = scope,
            log = { println("JOURNAL-RECORDING state: $it") },
            recordingChanges = journalRecordingChanges(watches),
        )

        fun line(id: String) = state.track(id)?.let { trackSubtitle(it, Texts) }

        fun close() {
            scope.cancel()
            holder.close()
            repositories.close()
        }
    }

    /** The page shown, as [JournalPage] does it: its read, then following the recording until the page leaves. */
    private suspend fun show(rig: Rig) {
        rig.state.load()
        waitFor("the first read") { rig.state.tracks != null }
        rig.scope.launch(start = CoroutineStart.UNDISPATCHED) { rig.state.followRecording() }
    }

    @Test
    fun withTheJournalShownAStartAddsTheRecordingRowAndAHaltElsewhereTurnsItToDistanceAndTime() = runTest {
        val rig = Rig(ForagerRepositories.open(freshFolder("halt") + "/forager.db"))
        try {
            show(rig)
            val track = rig.holder.start(TrackRecordingMode.HIGH_ACCURACY).getOrThrow()
            waitFor("the started recording's row, reading 'recording'") { rig.line(track.id) == RECORDING_ROW_LINE }
            for (i in 1..3) check(rig.events.trySend(CoreLocationEvent.Fix(reading(i))).isSuccess)
            withContext(Dispatchers.Default) { delay(300L) } // real time: the fixes taken in
            rig.slowClock = true
            // The location permission lost: the holder halts the recording itself; nothing on the Journal is touched.
            check(rig.events.trySend(CoreLocationEvent.Denied(LocationAuthorization.DENIED)).isSuccess)
            waitFor("the halted recording's row turned to its figures") { rig.state.track(track.id)?.endedAtEpochMillis != null }
            val stored = checkNotNull(rig.repositories.tracks.getById(track.id).getOrThrow())
            println("JOURNAL-RECORDING halt: line='${rig.line(track.id)}' stored='${trackSubtitle(stored, Texts)}'")
            assertNotEquals(RECORDING_ROW_LINE, rig.line(track.id))
            assertEquals(trackSubtitle(stored, Texts), rig.line(track.id), "the row is not the stored track's distance and time")
            assertTrue(rig.state.canDelete(rig.state.track(track.id)!!), "the ended track cannot be deleted from the list")
        } finally {
            rig.close()
        }
    }

    @Test
    fun withTheJournalShownAStopFromAnywhereTurnsTheRowAndASecondStartAddsItsRow() = runTest {
        val rig = Rig(ForagerRepositories.open(freshFolder("stop") + "/forager.db"))
        try {
            show(rig)
            val first = rig.holder.start(TrackRecordingMode.BALANCED).getOrThrow()
            waitFor("the first recording's row") { rig.line(first.id) == RECORDING_ROW_LINE }
            rig.slowClock = true
            rig.holder.stop().getOrThrow()
            waitFor("the stopped recording's row turned to its figures") { rig.state.track(first.id)?.endedAtEpochMillis != null }
            rig.slowClock = false
            val second = rig.holder.start(TrackRecordingMode.BALANCED).getOrThrow()
            waitFor("the second recording's row") { rig.line(second.id) == RECORDING_ROW_LINE }
            assertEquals(setOf(first.id, second.id), rig.state.shown?.map { it.id }?.toSet())
            assertNotEquals(RECORDING_ROW_LINE, rig.line(first.id))
            println("JOURNAL-RECORDING stop: first='${rig.line(first.id)}' second='${rig.line(second.id)}'")
            rig.holder.stop().getOrThrow()
        } finally {
            rig.close()
        }
    }

    /** The page itself follows: composed, it turns a row when the recording's end is reported, without being composed again. */
    @Test
    fun theComposedPageFollowsTheRecording() = runComposeUiTest {
        var stored = listOf(Track("a", null, 1L, null, emptyList()))
        val changes = MutableStateFlow<String?>(null)
        val state = JournalState(
            source = JournalTrackSource { Result.success(stored) },
            actions = JournalActions(),
            messages = FrameMessages(),
            share = object : FrameShare {
                override fun shareFile(path: String, onFinished: (FrameShareResult) -> Unit) = onFinished(FrameShareResult.CANCELLED)
            },
            remover = SharedFileRemover { },
            prompt = null,
            texts = Texts,
            scope = CoroutineScope(Dispatchers.Unconfined),
            log = {},
            recordingChanges = changes,
        )
        setContent { JournalPage(state, frameColors(), PaddingValues(), null) {} }
        waitForIdle()
        fun rowText() = onNodeWithTag(trackRowTag("a")).fetchSemanticsNode().config
            .getOrNull(SemanticsProperties.Text).orEmpty().joinToString(" | ") { it.text }
        assertTrue(RECORDING_ROW_LINE in rowText(), "the row reads '${rowText()}'")
        stored = listOf(Track("a", null, 1L, 2L, emptyList()))
        changes.value = "a"
        waitForIdle()
        println("JOURNAL-RECORDING page: '${rowText()}'")
        assertTrue(RECORDING_ROW_LINE !in rowText(), "the composed page still reads 'recording': '${rowText()}'")
    }

    private suspend fun waitFor(what: String, condition: suspend () -> Boolean) = withContext(Dispatchers.Default) {
        try {
            withTimeout(10_000L) { while (!condition()) delay(20L) }
        } catch (e: TimeoutCancellationException) {
            fail("not within 10 s: $what")
        }
        println("JOURNAL-RECORDING waited for: $what")
    }

    private companion object {
        const val T0 = 1_790_000_000_000L

        /** How long the end's clock read sleeps: well past a reload's read of the open row. */
        const val SLOW_END_MICROS = 500_000u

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
            val folder = NSTemporaryDirectory().trimEnd('/') + "/journal-recording-test/" + name
            val fm = NSFileManager.defaultManager
            fm.removeItemAtPath(folder, null)
            check(fm.createDirectoryAtPath(folder, withIntermediateDirectories = true, attributes = null, error = null)) { "could not create $folder" }
            return folder
        }
    }
}
