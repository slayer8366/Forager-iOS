package com.zynergylabs.forager.app.record

import com.zynergylabs.forager.app.journal.IosJournalTexts
import com.zynergylabs.forager.app.journal.RECORDING_ROW_LINE
import com.zynergylabs.forager.app.journal.trackSubtitle
import com.zynergylabs.forager.app.record.RecordScreenRig.Companion.platform
import com.zynergylabs.forager.app.record.RecordScreenRig.Companion.reading
import com.zynergylabs.forager.app.record.RecordScreenRig.Companion.waitFor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext

/**
 * The owner's rulings of 2026-12-10 on S2 and S4, with the Android coder's pre-build details so the phones match. Built
 * test-first: predicted red against fd7bddc's stubs.
 */
class RecordOwnerRulingsTest {

    /**
     * S2: a Stop whose end is not written, nor on the try at once: the bar says the ruled words once; the track is ended when
     * Forager next becomes active in the same process, silently, and the Journal then shows its figures.
     */
    @Test
    fun aStopWhoseEndCannotBeSavedSaysSoOnceAndIsEndedWhenForagerIsActiveAgain() = runTest {
        val rig = RecordScreenRig("end-not-saved").apply { stopFails = true; endAgainFails = 1; open() }
        try {
            rig.screen.tapRecord()
            waitFor("recording") { rig.screen.state.value.isRecording }
            val id = rig.screen.state.value.recordingTrackId!!
            (1..3).forEach { rig.send(it) }
            rig.takeInFixes() // three points are written only at the Stop or the halt (the 20-point or 30 s flush)
            rig.screen.tapRecord()
            rig.screen.confirmStop()
            waitFor("not recording") { !rig.screen.state.value.isRecording }
            waitFor("the try at once") { rig.endAgainCalls.value >= 1 }
            waitFor("the ruled words") { RecordWords.END_NOT_SAVED in rig.texts() }
            assertTrue(rig.posted.value.single { it.text == RecordWords.END_NOT_SAVED }.staysUntilDismissed, "the bar stays until dismissed")
            assertNull(rig.read(id).endedAtEpochMillis, "still open after the failed tries")
            val texts = IosJournalTexts()
            assertEquals(RECORDING_ROW_LINE, trackSubtitle(rig.read(id), texts), "the Journal reads it as recording")

            rig.screen.appBecameActive()
            waitFor("ended on becoming active") { rig.read(id).endedAtEpochMillis != null }
            val line = trackSubtitle(rig.read(id), texts)
            println("RECORD-SCREEN ${platform()} end not saved, then saved on becoming active: Journal line '$line'")
            assertNotEquals(RECORDING_ROW_LINE, line, "the Journal shows its figures")
            assertFalse(rig.flags.isSet("record.end-failed.$id"), "forgotten once ended")
            rig.screen.appBecameActive()
            settle()
            assertEquals(1, rig.texts().count { it == RecordWords.END_NOT_SAVED }, "once; the later success says nothing")
        } finally {
            rig.close()
        }
    }

    /**
     * S2, "exactly once": however often the same track's end is reported failed, and Forager becomes active between, the bar
     * is told once, and that bar stays until dismissed (the planner, 2026-12-10).
     */
    @Test
    fun theEndNotSavedBarIsToldExactlyOnceAndStays() = runTest {
        val told = MutableStateFlow<List<MessageItem>>(emptyList())
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val retries = EndRetries(
                endAgain = { _, _ -> Result.failure(IllegalStateException("the end could not be written (test)")) },
                flags = MemoryOnceFlags(),
                scope = scope,
                tell = { item -> told.update { it + item }; PostedMessage {} },
                log = {},
            )
            repeat(3) {
                retries.endFailed("one-track", 5_000L, null)
                retries.appBecameActive()
            }
            settle()
            assertEquals(listOf(MessageItem(RecordWords.END_NOT_SAVED, staysUntilDismissed = true)), told.value)
        } finally {
            scope.cancel()
        }
    }

    /** S2: an end written on the try at once says nothing. */
    @Test
    fun anEndSavedOnTheTryAtOnceSaysNothing() = runTest {
        val rig = RecordScreenRig("end-saved-at-once").apply { stopFails = true; open() }
        try {
            rig.screen.tapRecord()
            waitFor("recording") { rig.screen.state.value.isRecording }
            val id = rig.screen.state.value.recordingTrackId!!
            rig.screen.tapRecord()
            rig.screen.confirmStop()
            waitFor("ended on the try at once") { rig.read(id).endedAtEpochMillis != null }
            settle()
            assertFalse(RecordWords.END_NOT_SAVED in rig.texts())
        } finally {
            rig.close()
        }
    }

    /**
     * S4: during a Return with no read of the track ever working, three failed reads in a row put "Unable to calculate
     * route" in the card in place of the dash, and in Return's VoiceOver label in place of the waiting words; the next read
     * that works clears it.
     */
    @Test
    fun aTrackNeverReadSaysUnableToCalculateRouteUntilARead() = runTest {
        val rig = RecordScreenRig("never-read").apply { readFailures = 1_000; open() }
        try {
            rig.screen.tapRecord()
            waitFor("recording") { rig.screen.state.value.isRecording }
            waitFor("three failed reads") { rig.screen.state.value.trackNotRead }
            assertEquals(RecordWords.ROUTE_UNAVAILABLE, rig.screen.state.value.returnLabel, "Return's label, not the waiting words")
            rig.screen.tapReturn()
            waitFor("returning") { rig.screen.state.value.returning }
            (1..3).forEach { rig.send(it) }
            assertTrue(rig.screen.state.value.trackNotRead)
            assertNull(rig.screen.state.value.wayBack)

            rig.readFailures = 0
            waitFor("a read works") { !rig.screen.state.value.trackNotRead }
            rig.sendAt(reading(3).lat + 0.0001, reading(3).lng, 4)
            waitFor("the way back drawn") { rig.screen.state.value.wayBack != null }
        } finally {
            rig.close()
        }
    }

    /** S4's rule alone (the stand-in for :shared's `TrackReadStatus`): three failed reads with none worked; one read clears. */
    @Test
    fun theTrackReadRule() {
        var s = TrackReadStatus.START
        repeat(2) { s = s.afterFailedRead() }
        assertFalse(s.routeUnavailable, "two failed reads")
        s = s.afterFailedRead()
        assertTrue(s.routeUnavailable, "three failed reads, none worked")
        s = s.afterRead()
        assertFalse(s.routeUnavailable)
        repeat(10) { s = s.afterFailedRead() }
        assertFalse(s.routeUnavailable, "after a read has worked, the last track is kept: no words")
        assertEquals(TRACK_READ_FAILURES_BEFORE_UNAVAILABLE, 3)
    }

    private suspend fun settle() = withContext(Dispatchers.Default) { delay(400L) }
}
