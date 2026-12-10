package com.zynergylabs.forager.app.record

import com.zynergylabs.forager.app.alert.IosAlerts
import com.zynergylabs.forager.app.alert.RecordingNotificationCenter
import com.zynergylabs.forager.app.data.ForagerDatabaseHolder
import com.zynergylabs.forager.app.data.ForagerRepositories
import com.zynergylabs.forager.app.domain.RecordingLog
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackRecordingMode
import com.zynergylabs.forager.app.journal.holderTrackSource
import com.zynergylabs.forager.app.location.CoreLocationEvent
import com.zynergylabs.forager.app.location.IosLocationTracker
import com.zynergylabs.forager.app.record.RecordScreenRig.Companion.platform
import com.zynergylabs.forager.app.record.RecordScreenRig.Companion.point
import com.zynergylabs.forager.app.recording.IosRecording
import com.zynergylabs.forager.app.recording.systemUptimeClock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.test.runTest
import platform.Foundation.NSDate
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.timeIntervalSince1970

/**
 * The record screen on the process's one database and one sweep (RECORD -346, -348; [ForagerDatabaseHolder]), as the
 * Journal is: one open, one sweep whose result W5 and the Journal's list both take, a track a killed earlier process left
 * open ended by it, and the recording live in this process never ended by it. On the simulator, synthetic coordinates.
 */
@OptIn(ExperimentalForeignApi::class)
class RecordScreenDatabaseTest {

    @Test
    fun theRecordScreenAndTheJournalShareOneDatabaseAndOneSweepThatLeavesTheLiveRecordingAlone() = runTest {
        val folder = NSTemporaryDirectory().trimEnd('/') + "/record-screen-test/one-database"
        NSFileManager.defaultManager.removeItemAtPath(folder, null)
        val now = (NSDate().timeIntervalSince1970 * 1_000.0).toLong()
        val processStart = now - 60_000L
        var opens = 0
        val alerts = IosAlerts(RecordingNotificationCenter())
        val database = ForagerDatabaseHolder(
            open = { opens++; ForagerRepositories.open("$folder/forager.db") },
            processStartedAtEpochMillis = processStart,
            watchedTrackId = { alerts.returnWatch.state.value.trackId },
        )
        val repositories = database.repositories()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val events = Channel<CoreLocationEvent>(Channel.UNLIMITED)
        val recording = IosRecording(
            repositories = repositories,
            locationTracker = IosLocationTracker(events.receiveAsFlow()),
            pressureProvider = NoReadings,
            elapsedRealtime = systemUptimeClock,
            currentTime = { (NSDate().timeIntervalSince1970 * 1_000.0).toLong() },
            idGenerator = { "live-recording" },
            log = object : RecordingLog {
                override fun info(message: String) = Unit
                override fun warn(message: String, error: Throwable?) = Unit
            },
            scope = scope,
            watches = alerts.watches,
        )
        try {
            val tracks = repositories.tracks
            tracks.create(Track("left-by-a-killed-process", null, processStart - 3_600_000L, null, emptyList())).getOrThrow()
            tracks.appendPoints("left-by-a-killed-process", listOf(point(0.001, 0.001, at = processStart - 3_000_000L))).getOrThrow()

            // J starts a recording in this process; then the Journal's tab is opened first (its read runs the one sweep), and
            // only after it J's W5 asks: J still learns which track the sweep ended (review S9: W5 with the Journal first).
            val live = recording.start(TrackRecordingMode.HIGH_ACCURACY).getOrThrow()
            val journal = holderTrackSource(database).tracks().getOrThrow()
            val endedForW5 = HolderAbandonedTracks(database).endLeftOpen().getOrThrow()
            println("RECORD-SCREEN ${platform()} one database: opens=$opens, ended for W5=$endedForW5, journal=${journal.map { it.id to it.endedAtEpochMillis }}")

            assertEquals(1, opens, "one open database for the record screen and the Journal")
            assertSame(repositories, database.repositories(), "the same repositories")
            assertEquals(listOf("left-by-a-killed-process"), endedForW5, "W5 told of the track the killed process left, the Journal having swept first")
            assertSame(database.sweptOnce().getOrThrow(), database.sweptOnce().getOrThrow(), "one sweep, the same result for every caller")
            assertEquals(processStart - 3_000_000L, journal.single { it.id == "left-by-a-killed-process" }.endedAtEpochMillis)
            assertNull(journal.single { it.id == live.id }.endedAtEpochMillis, "the Journal lists the live recording as recording")
            assertEquals(live.id, recording.recordingTrackId.value, "the sweep left the live recording running")
            assertNull(tracks.getById(live.id).getOrThrow()?.endedAtEpochMillis, "the sweep never ended the live recording")
            recording.stop().getOrThrow()
            val after = holderTrackSource(database).tracks().getOrThrow().single { it.id == live.id }
            assertEquals(true, after.endedAtEpochMillis != null, "after Stop the Journal reads it as finished")
        } finally {
            recording.close()
            scope.cancel()
            repositories.close()
        }
    }
}
