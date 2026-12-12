package com.zynergylabs.forager.app.record

import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.domain.model.TrackRecordingMode
import com.zynergylabs.forager.app.record.RecordScreenRig.Companion.platform
import com.zynergylabs.forager.app.record.RecordScreenRig.Companion.reading
import com.zynergylabs.forager.app.record.RecordScreenRig.Companion.waitFor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext

/**
 * The independent review of a7e190d (S1, S2's wordless parts, S4 to S7, S9), through the controller over the real holder,
 * database and watch. Prints RECORD-SCREEN lines (not gating).
 */
class RecordScreenReviewTest {

    /** S1: a start that fails says Android's "Couldn't start recording." and leaves Record as it was. */
    @Test
    fun aStartThatFailsSaysSoAndRecordsNothing() = runTest {
        val rig = RecordScreenRig("start-fails").apply { startFailure = IllegalStateException("the track could not be made (test)"); open() }
        try {
            rig.screen.tapRecord()
            waitFor("the start's message") { RecordWords.COULD_NOT_START in rig.texts() }
            assertFalse(rig.screen.state.value.isRecording)
            assertFalse(rig.screen.state.value.starting, "no start left hanging")
            assertNull(rig.holder.recordingTrackId.value)
            assertEquals(RecordWords.LABEL_START, rig.screen.state.value.recordLabel)
        } finally {
            rig.close()
        }
    }

    /** S1: a recording begun elsewhere while the prompt was up: the holder refuses, and the words are Android's. */
    @Test
    fun aStartRefusedBecauseAnotherRecordingRunsSaysAlreadyRecording() = runTest {
        val rig = RecordScreenRig("already-recording")
        rig.location.current = LocationState.NOT_DETERMINED
        rig.open()
        try {
            var other: String? = null
            rig.location.whileAsking = { other = rig.holder.start(TrackRecordingMode.HIGH_ACCURACY).getOrThrow().id }
            rig.screen.tapRecord()
            waitFor("the refusal's message") { RecordWords.ALREADY_RECORDING in rig.texts() }
            assertEquals(other, rig.holder.recordingTrackId.value, "the other recording runs on")
            assertFalse(RecordWords.COULD_NOT_START in rig.texts())
        } finally {
            rig.close()
        }
    }

    /** S6: a second Record while the permission prompt is up asks nothing more and starts nothing more. */
    @Test
    fun aSecondTapWhileStartingIsIgnored() = runTest {
        val rig = RecordScreenRig("double-tap")
        rig.location.current = LocationState.NOT_DETERMINED
        rig.open()
        try {
            val answer = CompletableDeferred<Unit>()
            rig.location.whileAsking = { answer.await() }
            val first = launch(Dispatchers.Default) { rig.screen.tapRecord() }
            waitFor("starting") { rig.screen.state.value.starting }
            rig.screen.tapRecord()
            assertFalse(rig.screen.state.value.stopSheetShown, "a tap while starting raises no sheet")
            rig.screen.confirmStop()
            assertTrue(rig.screen.state.value.starting, "Stop while starting stops nothing, and the start goes on")
            answer.complete(Unit)
            first.join()
            waitFor("recording") { rig.screen.state.value.isRecording }
            assertEquals(listOf("when-in-use"), rig.location.asked, "asked once")
            assertFalse(rig.screen.state.value.starting)
            assertEquals(emptyList(), rig.texts().filter { it == RecordWords.ALREADY_RECORDING || it == RecordWords.COULD_NOT_START })
            val id = rig.screen.state.value.recordingTrackId!!
            assertEquals(1, rig.repositories.tracks.getAll().getOrThrow().count { it.id.startsWith("double-tap-track") }, "one track, $id")
        } finally {
            rig.close()
        }
    }

    /** S2 (the wordless parts): a Stop whose end is not written still shows no recording; the end is tried again and written. */
    @Test
    fun aStopWhoseEndFailsShowsNoRecordingAndIsEndedOnTheNextTry() = runTest {
        val rig = RecordScreenRig("stop-fails").apply { stopFails = true; open() }
        try {
            rig.screen.tapRecord()
            waitFor("recording") { rig.screen.state.value.isRecording }
            val id = rig.screen.state.value.recordingTrackId!!
            (1..3).forEach { rig.send(it) }
            rig.screen.tapRecord()
            rig.screen.confirmStop()
            waitFor("not recording") { !rig.screen.state.value.isRecording }
            waitFor("tried again") { rig.endAgainCalls.value >= 1 }
            waitFor("ended") { rig.read(id).endedAtEpochMillis != null }
            assertFalse(rig.flags.isSet("record.end-failed.$id"), "forgotten once ended")
        } finally {
            rig.close()
        }
    }

    /** S2: the next launch's W5 is not told of a track whose end failed after a Stop (Forager was not closed on it). */
    @Test
    fun w5IsNotToldOfATrackWhoseEndFailedAfterAStop() = runTest {
        val rig = RecordScreenRig("stop-fails-w5").apply { stopFails = true; endAgainFails = 99; open() }
        try {
            rig.screen.tapRecord()
            waitFor("recording") { rig.screen.state.value.isRecording }
            val id = rig.screen.state.value.recordingTrackId!!
            rig.screen.tapRecord()
            rig.screen.confirmStop()
            waitFor("remembered") { rig.flags.isSet("record.end-failed.$id") }
            rig.abandonedEnded = listOf(id)
            rig.newScreen(rig.flags).start()
            settle()
            assertFalse(RecordWords.W5_CLOSED_DURING_RECORDING in rig.texts(), "W5 told of a track Forager was not closed on")
        } finally {
            rig.close()
        }
    }

    /** S4: a failed read keeps the last good track: the way back goes on drawing from it. */
    @Test
    fun aFailedReadKeepsTheLastTrack() = runTest {
        val rig = RecordScreenRig("read-fails").apply { open() }
        try {
            rig.screen.tapRecord()
            waitFor("recording") { rig.screen.state.value.isRecording }
            val id = rig.screen.state.value.recordingTrackId!!
            (1..20).forEach { rig.send(it) }
            waitFor("twenty points stored") { rig.read(id).points.size >= 20 }
            rig.screen.tapReturn()
            waitFor("returning") { rig.screen.state.value.returning }
            val last = reading(20)
            rig.sendAt(last.lat + 0.0001, last.lng, 21)
            waitFor("a way back") { rig.screen.state.value.wayBack?.distanceHomeMeters != null }
            rig.readFailures = 3
            val next = LatLng(last.lat + 0.0002, last.lng)
            rig.sendAt(next.lat, next.lng, 22)
            waitFor("the failed reads used") { rig.readFailures == 0 }
            waitFor("the way back from the next fix, on the last good track") {
                rig.screen.state.value.wayBack?.let { it.dot == next && it.distanceHomeMeters != null } == true
            }
            assertFalse(rig.screen.state.value.trackNotRead, "a track was read: carry on with it")
        } finally {
            rig.close()
        }
    }

    /**
     * S5 and "which fixes feed the line and which the dot": a coarse fix (500 m) moves Return's figures (every fix, as
     * Android's `returnToStart`) but not the way back's dot or route, which take only fixes that pass Android's gate.
     */
    @Test
    fun aCoarseFixMovesTheLabelButNotTheWayBack() = runTest {
        val rig = RecordScreenRig("coarse").apply { open() }
        try {
            rig.screen.tapRecord()
            waitFor("recording") { rig.screen.state.value.isRecording }
            val id = rig.screen.state.value.recordingTrackId!!
            (1..20).forEach { rig.send(it) }
            waitFor("twenty points stored") { rig.read(id).points.size >= 20 }
            rig.screen.tapReturn()
            waitFor("returning") { rig.screen.state.value.returning }
            val last = reading(20)
            val fine = LatLng(last.lat + 0.0001, last.lng)
            rig.sendAt(fine.lat, fine.lng, 21)
            waitFor("a way back from the fine fix") { rig.screen.state.value.wayBack?.dot == fine }
            val labelBefore = rig.screen.state.value.returnToStart
            rig.sendCoarse(last.lat + 0.004, last.lng, 22, accuracy = 500.0)
            waitFor("the label from the coarse fix") { rig.screen.state.value.returnToStart != labelBefore }
            settle()
            println("RECORD-SCREEN ${platform()} coarse fix: label ${labelBefore?.distanceMeters} -> ${rig.screen.state.value.returnToStart?.distanceMeters}, dot ${rig.screen.state.value.wayBack?.dot}")
            assertEquals(fine, rig.screen.state.value.wayBack?.dot, "the way back's dot stays at the last fix that passed the gate")
        } finally {
            rig.close()
        }
    }

    /** S7: a sweep that could not run is not "nothing left open": tried again at the next Record, which tells W5. */
    @Test
    fun aFailedSweepIsTriedAgainAtTheNextRecord() = runTest {
        val rig = RecordScreenRig("sweep-fails").apply { sweepFails = 1; abandonedEnded = listOf("left-open"); open() }
        try {
            settle()
            assertFalse(RecordWords.W5_CLOSED_DURING_RECORDING in rig.texts(), "no W5 from a sweep that did not run")
            rig.screen.tapRecord()
            waitFor("W5 from the second try") { RecordWords.W5_CLOSED_DURING_RECORDING in rig.texts() }
            rig.screen.tapRecord()
            rig.screen.keepRecording()
            assertEquals(1, rig.texts().count { it == RecordWords.W5_CLOSED_DURING_RECORDING }, "once")
        } finally {
            rig.close()
        }
    }

    /** S9: the permission lost during a Return: the recording stops, the return and its display end, the bar says why. */
    @Test
    fun aHaltDuringAReturnEndsTheReturnAndSaysWhy() = runTest {
        val rig = RecordScreenRig("halt-returning").apply { open() }
        try {
            rig.screen.tapRecord()
            waitFor("recording") { rig.screen.state.value.isRecording }
            (1..5).forEach { rig.send(it) }
            rig.screen.tapReturn()
            waitFor("returning") { rig.screen.state.value.returning }
            rig.deny()
            waitFor("stopped") { !rig.screen.state.value.isRecording }
            waitFor("told") { RecordWords.LOCATION_LOST in rig.texts() }
            val s = rig.screen.state.value
            assertFalse(s.returning)
            assertFalse(s.navigationShown, "no display left up")
            assertNull(s.wayBack)
            assertFalse(s.exitPromptShown)
            assertFalse(rig.returnWatch.state.value.isReturning)
        } finally {
            rig.close()
        }
    }

    /** S9: Return again after Exit draws the way back again, from the next fix. */
    @Test
    fun aSecondReturnAfterExitDrawsTheWayBackAgain() = runTest {
        val rig = RecordScreenRig("second-return").apply { open() }
        try {
            rig.screen.tapRecord()
            waitFor("recording") { rig.screen.state.value.isRecording }
            val id = rig.screen.state.value.recordingTrackId!!
            (1..20).forEach { rig.send(it) }
            waitFor("twenty points stored") { rig.read(id).points.size >= 20 }
            val last = reading(20)
            rig.screen.tapReturn()
            waitFor("returning") { rig.screen.state.value.returning }
            val a = LatLng(last.lat + 0.0001, last.lng)
            rig.sendAt(a.lat, a.lng, 21)
            waitFor("the first way back") { rig.screen.state.value.wayBack?.dot == a }
            rig.screen.tapReturn()
            rig.screen.confirmExit()
            waitFor("exited") { !rig.screen.state.value.returning && rig.screen.state.value.wayBack == null }

            rig.screen.tapReturn()
            waitFor("returning again") { rig.screen.state.value.returning }
            val b = LatLng(last.lat + 0.0002, last.lng)
            rig.sendAt(b.lat, b.lng, 22)
            waitFor("the second way back") { rig.screen.state.value.wayBack?.dot == b }
            val second = rig.screen.state.value.wayBack!!
            assertNotNull(second.distanceHomeMeters)
            assertNotEquals(0, assertNotNull(second.line).atReturn.size, "a new line at Return")
        } finally {
            rig.close()
        }
    }

    private suspend fun settle() = withContext(Dispatchers.Default) { delay(400L) }
}
