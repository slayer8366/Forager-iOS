package com.zynergylabs.forager.app.record

import com.zynergylabs.forager.app.domain.FixProvider
import com.zynergylabs.forager.app.domain.LocationFix
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackRecordingMode
import com.zynergylabs.forager.app.record.RecordScreenRig.Companion.T0
import com.zynergylabs.forager.app.record.RecordScreenRig.Companion.platform
import com.zynergylabs.forager.app.record.RecordScreenRig.Companion.point
import com.zynergylabs.forager.app.record.RecordScreenRig.Companion.waitFor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext

/**
 * The second independent review (of daad35a, by reading): F1 to F4 and F7, and the tests it found missing. Through the
 * controller over the real holder, database and watch, except the read cadence, which runs [WayBackTicks] on virtual time.
 */
class RecordSecondReviewTest {

    /** F1: the S2 bar is taken down when the end is saved later (Android withdraws its notice, `TrackRecordingEndFailures.kt:59-61`). */
    @Test
    fun theEndNotSavedBarIsWithdrawnWhenTheEndIsSavedLater() = runTest {
        val rig = RecordScreenRig("bar-withdrawn").apply { stopFails = true; endAgainFails = 1; open() }
        try {
            rig.screen.tapRecord()
            waitFor("recording") { rig.screen.state.value.isRecording }
            val id = rig.screen.state.value.recordingTrackId!!
            rig.screen.tapRecord()
            rig.screen.confirmStop()
            waitFor("the bar showing") { RecordWords.END_NOT_SAVED in rig.showing() }
            rig.screen.appBecameActive()
            waitFor("ended") { rig.read(id).endedAtEpochMillis != null }
            waitFor("the bar gone") { RecordWords.END_NOT_SAVED !in rig.showing() }
        } finally {
            rig.close()
        }
    }

    /** F2: a when-in-use prompt that never answers does not leave Record dead once Forager is active again. */
    @Test
    fun aPromptThatNeverAnswersDoesNotLeaveRecordDead() = runTest {
        val rig = RecordScreenRig("prompt-never-answers")
        rig.location.current = LocationState.NOT_DETERMINED
        rig.open()
        try {
            rig.location.whileAsking = { awaitCancellation() }
            val first = launch(Dispatchers.Default) { rig.screen.tapRecord() }
            waitFor("starting") { rig.screen.state.value.starting }
            rig.screen.appBecameActive()
            waitFor("no longer starting") { !rig.screen.state.value.starting }
            first.join()
            assertFalse(rig.screen.state.value.isRecording)

            rig.location.whileAsking = {}
            rig.screen.tapRecord()
            waitFor("Record works again") { rig.screen.state.value.isRecording }
        } finally {
            rig.close()
        }
    }

    /** F2: an answer that comes just after Forager is active again still starts the recording, and a tap meanwhile does nothing. */
    @Test
    fun anAnswerAfterBecomingActiveStillStartsAndTapsMeanwhileAreIgnored() = runTest {
        val rig = RecordScreenRig("prompt-answers-late")
        rig.location.current = LocationState.NOT_DETERMINED
        rig.open()
        try {
            val answer = CompletableDeferred<Unit>()
            rig.location.whileAsking = { answer.await() }
            val first = launch(Dispatchers.Default) { rig.screen.tapRecord() }
            waitFor("starting") { rig.screen.state.value.starting }
            rig.screen.appBecameActive()
            rig.screen.tapRecord()
            answer.complete(Unit)
            first.join()
            waitFor("recording") { rig.screen.state.value.isRecording }
            assertEquals(listOf("when-in-use"), rig.location.asked, "asked once")
        } finally {
            rig.close()
        }
    }

    /** F2: `starting` ends as soon as the start is written, not after the notification prompt's answer. */
    @Test
    fun startingEndsWhenTheStartIsWrittenNotAfterTheNotificationPrompt() = runTest {
        val rig = RecordScreenRig("starting-ends")
        rig.notifications.current = NotificationState.NOT_DETERMINED
        rig.notifications.answered = CompletableDeferred()
        rig.open()
        try {
            val first = launch(Dispatchers.Default) { rig.screen.tapRecord() }
            waitFor("recording") { rig.screen.state.value.isRecording }
            waitFor("not starting, with the notification prompt still up") { !rig.screen.state.value.starting }
            assertEquals(1, rig.notifications.requests)
            rig.screen.tapRecord()
            assertTrue(rig.screen.state.value.stopSheetShown, "Stop works while the prompt is unanswered")
            rig.screen.keepRecording()
            rig.notifications.answered!!.complete(Unit)
            first.join()
        } finally {
            rig.close()
        }
    }

    /** F3: the Record tap's sweep while the launch's is in flight: one sweep, W5 once. */
    @Test
    fun aSecondSweepWhileTheFirstRunsTellsW5Once() = runTest {
        val rig = RecordScreenRig("two-sweeps").apply { sweepDelayMillis = 400L; abandonedEnded = listOf("left-open"); open() }
        try {
            rig.screen.tapRecord()
            settle(1_200L)
            assertEquals(1, rig.texts().count { it == RecordWords.W5_CLOSED_DURING_RECORDING }, "W5 once")
        } finally {
            rig.close()
        }
    }

    /** F3: the same, for a track whose end failed after a Stop: neither sweep tells W5 of it. */
    @Test
    fun aSecondSweepNeverTellsW5OfATrackWhoseEndFailedAfterAStop() = runTest {
        val rig = RecordScreenRig("two-sweeps-end-failed")
        rig.sweepDelayMillis = 400L
        rig.abandonedEnded = listOf("stopped-earlier")
        rig.flags.set("record.end-failed.stopped-earlier")
        rig.open()
        try {
            rig.screen.tapRecord()
            settle(1_200L)
            assertFalse(RecordWords.W5_CLOSED_DURING_RECORDING in rig.texts(), "W5 told of a track Forager was not closed on")
        } finally {
            rig.close()
        }
    }

    /** F4: the retry ends the track at the Stop's time, not at its last stored point (Android: `TrackRecordingEndFailures.kt:57`). */
    @Test
    fun theRetryEndsTheTrackAtTheTimeOfTheStop() = runTest {
        val rig = RecordScreenRig("end-at-stop").apply { stopFails = true; open() }
        try {
            rig.screen.tapRecord()
            waitFor("recording") { rig.screen.state.value.isRecording }
            val id = rig.screen.state.value.recordingTrackId!!
            (1..3).forEach { rig.send(it) }
            rig.takeInFixes() // three points are written only at the Stop or the halt (the 20-point or 30 s flush)
            val stop = T0 + 3_600_000L
            rig.screenNow = stop
            rig.screen.tapRecord()
            rig.screen.confirmStop()
            waitFor("ended") { rig.read(id).endedAtEpochMillis != null }
            val track = rig.read(id)
            println("RECORD-SCREEN ${platform()} end at the Stop: last point ${track.points.last().timestampEpochMillis}, ended ${track.endedAtEpochMillis}")
            assertEquals(stop, track.endedAtEpochMillis, "ended at the Stop, an hour after the last point")
        } finally {
            rig.close()
        }
    }

    /** The real `HolderRecordingControl.endAgain` on a real database: writes the given end, once; a missing track is no failure. */
    @Test
    fun theHoldersEndAgainWritesTheGivenEndOnlyIfOpen() = runTest {
        val rig = RecordScreenRig("end-again-real").apply { open() }
        try {
            val tracks = rig.repositories.tracks
            tracks.create(Track("open-track", null, T0, null, emptyList())).getOrThrow()
            tracks.appendPoints("open-track", listOf(point(0.001, 0.001, at = T0 + 10_000L))).getOrThrow()
            val control = HolderRecordingControl(rig.holder, tracks, rig.alerts.watches::reportEnded)
            assertTrue(control.endAgain("open-track", T0 + 60_000L).isSuccess)
            assertEquals(T0 + 60_000L, rig.read("open-track").endedAtEpochMillis)
            assertTrue(control.endAgain("open-track", T0 + 90_000L).isSuccess)
            assertEquals(T0 + 60_000L, rig.read("open-track").endedAtEpochMillis, "an end already written stays")
            assertTrue(control.endAgain("no-such-track", T0).isSuccess, "a track that is gone has nothing to end")
        } finally {
            rig.close()
        }
    }

    /** F7: a read that finds no track is not a success (Android's poller, `TrackRecordingPoller.kt:121-131`). */
    @Test
    fun aReadThatFindsNoTrackIsNotASuccess() = runTest {
        val rig = RecordScreenRig("missing-track").apply { readMissing = 5; readFailures = 1_000; open() }
        try {
            rig.screen.tapRecord()
            waitFor("recording") { rig.screen.state.value.isRecording }
            waitFor("Unable to calculate route after the missing reads and three failures") { rig.screen.state.value.trackNotRead }
        } finally {
            rig.close()
        }
    }

    /** F7: failed reads are logged as Android logs them: the first, the third, every 20th; and the recovery once. */
    @Test
    fun failedReadsAreLoggedTheFirstTheThirdAndEveryTwentiethThenTheRecovery() = runTest {
        val rig = RecordScreenRig("read-log").apply { readFailures = 25; open() }
        try {
            rig.screen.tapRecord()
            waitFor("recording") { rig.screen.state.value.isRecording }
            val id = rig.screen.state.value.recordingTrackId!!
            waitFor("the failures used and a read worked") { rig.readFailures == 0 && rig.reads.value >= 27 }
            val failed = rig.logLines.value.filter { it.startsWith("the track could not be read") }
            val recovered = rig.logLines.value.filter { it.startsWith("track '$id' read again") }
            println("RECORD-SCREEN ${platform()} read log: ${failed.size} failure lines, ${recovered.size} recovery lines")
            assertEquals((1..25).count { shouldLogFailedRead(it) }, failed.size, "the first, the third and the twentieth")
            assertEquals(1, recovered.size, "the recovery once")
        } finally {
            rig.close()
        }
    }

    /** No bar about a track's end after a permission halt: the halt's own bar says why (Android: `TrackRecordingService.kt:206-210`). */
    @Test
    fun aPermissionHaltTellsOnlyWhyItStopped() = runTest {
        val rig = RecordScreenRig("halt-no-end-bar").apply { open() }
        try {
            rig.screen.tapRecord()
            waitFor("recording") { rig.screen.state.value.isRecording }
            rig.deny()
            waitFor("told") { RecordWords.LOCATION_LOST in rig.texts() }
            settle(400L)
            assertFalse(RecordWords.END_NOT_SAVED in rig.texts())
        } finally {
            rig.close()
        }
    }

    /**
     * The read cadence over an hour (virtual time): one read every 15 s however many fixes come (240, not 3,600), and while
     * returning one route every 5 s (720).
     */
    @Test
    fun anHourIs240ReadsAndAnHourReturning720Routes() = runTest {
        var reads = 0
        var routes = 0
        val track = Track("hour", null, 0L, null, (0 until 20).map { point(0.001 + it * 0.001, 0.001, at = it * 10_000L) })
        val ticks = WayBackTicks(
            readTrack = { reads++; Result.success(track) },
            scope = backgroundScope,
            pollMillis = TRACK_POLL_MILLIS,
            tickMillis = ROUTE_TICK_MILLIS,
            onTrack = {},
            onRoute = { routes++ },
            log = {},
        )
        backgroundScope.launch {
            var i = 0
            while (true) {
                ticks.onFix(LocationFix.Update(0.0205, 0.001, 100.0, 4f, 300_000L + i * 1_000L, FixProvider.CORE_LOCATION), TrackRecordingMode.HIGH_ACCURACY)
                i++
                delay(1_000L)
            }
        }
        ticks.beginPolling("hour")
        testScheduler.advanceTimeBy(3_600_000L)
        assertEquals(240, reads, "one read every 15 s for an hour")
        assertEquals(0, routes, "no route while not returning")
        reads = 0
        ticks.beginReturn("hour")
        testScheduler.advanceTimeBy(3_600_000L)
        println("RECORD-SCREEN ${platform()} an hour returning: reads=$reads routes=$routes")
        assertEquals(240, reads, "returning: still one read every 15 s")
        assertEquals(720, routes, "returning: one route every 5 s")
    }

    private suspend fun settle(millis: Long) = withContext(Dispatchers.Default) { delay(millis) }
}
