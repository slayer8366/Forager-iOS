package com.zynergylabs.forager.app.record

import com.zynergylabs.forager.app.domain.RouteHome
import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.domain.routeHome
import com.zynergylabs.forager.app.record.RecordScreenRig.Companion.platform
import com.zynergylabs.forager.app.record.RecordScreenRig.Companion.reading
import com.zynergylabs.forager.app.record.RecordScreenRig.Companion.waitFor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.test.runTest

/**
 * The record screen's controls through its controller, on the simulator (report section 11.3, tests 1, 2, 11 and 12): the
 * real recording holder over the database, the real shared `ReturnWatch`. Prints RECORD-SCREEN lines (not gating).
 */
class RecordScreenControllerTest {

    /** Test 1: Record, location allowed and precise, starts a recording through the holder. */
    @Test
    fun recordStartsARecordingThroughTheHolder() = runTest {
        val rig = RecordScreenRig("record-starts").apply { open() }
        try {
            rig.screen.tapRecord()
            waitFor("recording") { rig.screen.state.value.isRecording }
            val id = rig.screen.state.value.recordingTrackId
            assertEquals(rig.holder.recordingTrackId.value, id, "the screen's recording is the holder's")
            assertNull(rig.read(id!!).endedAtEpochMillis, "the track is open")
            assertEquals(RecordWords.LABEL_STOP, rig.screen.state.value.recordLabel)
            println("RECORD-SCREEN ${platform()} record: track=$id, asked=${rig.location.asked}")
        } finally {
            rig.close()
        }
    }

    /** Test 2: Stop raises the sheet; "Keep recording" keeps it; "Stop recording" ends the track in the database. */
    @Test
    fun stopRaisesTheSheetAndOnlyStopRecordingStops() = runTest {
        val rig = RecordScreenRig("stop-sheet").apply { open() }
        try {
            rig.screen.tapRecord()
            waitFor("recording") { rig.screen.state.value.isRecording }
            val id = rig.screen.state.value.recordingTrackId!!
            (1..3).forEach { rig.send(it) }

            rig.screen.tapRecord()
            assertTrue(rig.screen.state.value.stopSheetShown, "a tap on Stop raises the sheet")
            assertEquals(id, rig.holder.recordingTrackId.value, "the sheet alone stops nothing")

            rig.screen.keepRecording()
            assertFalse(rig.screen.state.value.stopSheetShown, "Keep recording closes the sheet")
            assertEquals(id, rig.holder.recordingTrackId.value, "Keep recording keeps the recording")
            assertNull(rig.read(id).endedAtEpochMillis)

            rig.screen.tapRecord()
            assertTrue(rig.screen.state.value.stopSheetShown)
            rig.screen.confirmStop()
            waitFor("not recording") { !rig.screen.state.value.isRecording }
            val read = rig.read(id)
            println("RECORD-SCREEN ${platform()} stop: ended=${read.endedAtEpochMillis != null}, points=${read.points.size}")
            assertNotNull(read.endedAtEpochMillis, "Stop recording ends the track (it is kept, for Journal)")
            assertEquals(3, read.points.size, "the walk's points are kept")
            assertNull(rig.holder.recordingTrackId.value)
            assertFalse(rig.screen.state.value.stopSheetShown)
        } finally {
            rig.close()
        }
    }

    /** Test 11: Return, then the X and the lit Return ask "Exit navigation?"; Exit ends navigation and not the recording. */
    @Test
    fun duringAReturnTheXAndTheLitReturnAskBeforeExiting() = runTest {
        val rig = RecordScreenRig("exit-prompt").apply { open() }
        try {
            rig.screen.tapReturn()
            assertFalse(rig.screen.state.value.returning, "Return does nothing before a recording")

            rig.screen.tapRecord()
            waitFor("recording") { rig.screen.state.value.isRecording }
            val id = rig.screen.state.value.recordingTrackId!!
            rig.screen.tapReturn()
            waitFor("returning") { rig.screen.state.value.returning }
            assertEquals(RecordWords.LABEL_STOP_NAVIGATING, rig.screen.state.value.returnLabel)

            rig.screen.tapReturn()
            assertTrue(rig.screen.state.value.exitPromptShown, "the lit Return asks")
            rig.screen.keepNavigating()
            assertFalse(rig.screen.state.value.exitPromptShown)
            assertTrue(rig.screen.state.value.returning, "Keep navigating keeps the return")

            rig.screen.tapNavigationExit()
            assertTrue(rig.screen.state.value.exitPromptShown, "the display's X asks")
            rig.screen.confirmExit()
            waitFor("not returning") { !rig.screen.state.value.returning }
            assertFalse(rig.screen.state.value.exitPromptShown)
            assertFalse(rig.returnWatch.state.value.isReturning, "the watch's return ended")
            assertEquals(id, rig.holder.recordingTrackId.value, "the recording goes on")
        } finally {
            rig.close()
        }
    }

    /**
     * Test 11, Forager -2293 Q-B: while "Arrived" is held the X ends at once, with no prompt. The watch is K's, begun and
     * fed by the holder (RECORD -325); every fix goes in through the holder's tracker.
     */
    @Test
    fun whileArrivedIsHeldTheXEndsAtOnceWithNoPrompt() = runTest {
        val rig = RecordScreenRig("arrived").apply { open(arrivalHoldMillis = 120_000L) }
        try {
            rig.screen.tapRecord()
            waitFor("recording") { rig.screen.state.value.isRecording }
            val id = rig.screen.state.value.recordingTrackId!!
            (1..20).forEach { rig.send(it) }
            waitFor("twenty points stored") { rig.read(id).points.size >= 20 }
            val start = rig.read(id).points.first()
            val last = reading(20)
            rig.sendAt(last.lat + 0.0001, last.lng, 21)
            waitFor("start known to the screen") { rig.screen.state.value.returnToStart != null }

            rig.screen.tapReturn()
            waitFor("returning") { rig.screen.state.value.returning }
            rig.sendAt(last.lat + 0.0002, last.lng, 22)
            rig.sendAt(start.lat, start.lng, 23)
            waitFor("Arrived held") { rig.screen.state.value.arrivedHeld }
            assertFalse(rig.screen.state.value.returning)
            assertTrue(rig.screen.state.value.navigationShown, "the display holds Arrived")

            rig.screen.tapNavigationExit()
            assertFalse(rig.screen.state.value.exitPromptShown, "no prompt while Arrived is held")
            assertFalse(rig.screen.state.value.arrivedHeld, "the X ends it at once")
            assertFalse(rig.screen.state.value.navigationShown)
            assertEquals(id, rig.holder.recordingTrackId.value)
        } finally {
            rig.close()
        }
    }

    /**
     * The record screen review of 2026-12-14, item 2: the UI tests' stamp of the hold's start is read where the state changes,
     * not later on the main thread. The stamp's clock is read before the change that shows "Arrived" (so it can only make the
     * Exit tap's margin smaller, never larger), and the stamp is handed over once, by the time the state shows the hold.
     */
    @Test
    fun theHoldsStampIsReadWhereArrivedBeginsToBeHeld() = runTest {
        // Written on the controller's threads, read here: state flows, not plain lists.
        val clockReads = MutableStateFlow<List<Pair<Long, Boolean>>>(emptyList())
        val stamps = MutableStateFlow<List<Pair<Long, Boolean>>>(emptyList())
        val clock = MutableStateFlow(1_000L)
        val rig = RecordScreenRig("arrived-stamp")
        rig.arrivalStamp = object : ArrivalStamp {
            override fun nowMillis(): Long {
                val at = clock.updateAndGet { it + 7 }
                clockReads.update { it + (at to rig.screen.state.value.arrivedHeld) }
                return at
            }

            override fun held(atMillis: Long) {
                stamps.update { it + (atMillis to rig.screen.state.value.arrivedHeld) }
            }
        }
        rig.apply { open(arrivalHoldMillis = 120_000L) }
        try {
            rig.screen.tapRecord()
            waitFor("recording") { rig.screen.state.value.isRecording }
            val id = rig.screen.state.value.recordingTrackId!!
            (1..20).forEach { rig.send(it) }
            waitFor("twenty points stored") { rig.read(id).points.size >= 20 }
            val start = rig.read(id).points.first()
            val last = reading(20)
            rig.sendAt(last.lat + 0.0001, last.lng, 21)
            waitFor("start known to the screen") { rig.screen.state.value.returnToStart != null }
            rig.screen.tapReturn()
            waitFor("returning") { rig.screen.state.value.returning }
            rig.sendAt(last.lat + 0.0002, last.lng, 22)
            rig.sendAt(start.lat, start.lng, 23)
            waitFor("Arrived held") { rig.screen.state.value.arrivedHeld }
            waitFor("the hold's stamp handed over") { stamps.value.isNotEmpty() }
            assertEquals(1, stamps.value.size, "one stamp for one hold: ${stamps.value}")
            val (stamp, heldAtHandover) = stamps.value.single()
            assertTrue(heldAtHandover, "the stamp was handed over before the state showed the hold")
            val read = clockReads.value.firstOrNull { it.first == stamp }
            assertNotNull(read, "the stamp is not a time the clock gave: $stamp, reads ${clockReads.value}")
            assertFalse(read.second, "the stamp's clock was read after the state showed the hold (later than the change)")
        } finally {
            rig.close()
        }
    }

    /**
     * Test 12: the way back's line, dot and distance during a return, from the recording's own fixes (`IosRecording.fixes`,
     * RECORD -319); a fix far off keeps the last line, faded.
     */
    @Test
    fun theWayBackDrawsTheLineToTheStartTheDotAndTheDistanceHome() = runTest {
        val rig = RecordScreenRig("way-back").apply { open() }
        try {
            rig.screen.tapRecord()
            waitFor("recording") { rig.screen.state.value.isRecording }
            val id = rig.screen.state.value.recordingTrackId!!
            (1..20).forEach { rig.send(it) }
            waitFor("twenty points stored") { rig.read(id).points.size >= 20 }
            rig.screen.tapReturn()
            waitFor("returning") { rig.screen.state.value.returning }

            val last = reading(20)
            val here = LatLng(last.lat + 0.0001, last.lng)
            rig.sendAt(here.lat, here.lng, 21)
            // The collector is conflated and may still be on an earlier fix of the walk out: wait for this one's.
            waitFor("a way back from the fix sent") { rig.screen.state.value.wayBack?.dot == here }
            val view = rig.screen.state.value.wayBack!!
            val track = rig.read(id)
            val expected = routeHome(track, view.dot, origin = null) as RouteHome.Ahead
            val start = track.points.first()
            val line = assertNotNull(view.line)
            println("RECORD-SCREEN ${platform()} way back: distance=${view.distanceHomeMeters}, stored=${track.points.size}, at return=${line.atReturn.size}, ahead=${line.ahead.size}")
            assertEquals(expected.routeMeters, view.distanceHomeMeters, "the distance home is the shared route's")
            assertTrue(line.aheadIsCurrent)
            assertEquals(LatLng(start.lat, start.lng), line.ahead.last(), "the line ahead ends at the start")
            assertEquals(LatLng(start.lat, start.lng), line.atReturn.last(), "the line at Return ends at the start")
            assertTrue(rig.screen.state.value.navigationShown)

            rig.sendAt(last.lat, last.lng + 0.02, 22)
            waitFor("the way back withheld") { rig.screen.state.value.wayBack?.isWithheld == true }
            val withheld = rig.screen.state.value.wayBack!!
            assertNull(withheld.distanceHomeMeters, "no distance while withheld")
            assertFalse(assertNotNull(withheld.line).aheadIsCurrent, "the last line stays, faded")
            assertEquals(line.ahead, withheld.line.ahead)

            rig.screen.tapReturn()
            rig.screen.confirmExit()
            waitFor("no way back once navigation ends") { rig.screen.state.value.wayBack == null }
        } finally {
            rig.close()
        }
    }

    /**
     * The planner's N3 question (RECORD -325): a screen that starts collecting in the middle of a recording (no replay on
     * `IosRecording.fixes`) shows the return at once and the way back from the next fix, and nothing older.
     */
    @Test
    fun aScreenJoiningMidRecordingDrawsTheWayBackFromTheNextFix() = runTest {
        val rig = RecordScreenRig("join-mid").apply { open() }
        try {
            rig.screen.tapRecord()
            waitFor("recording") { rig.screen.state.value.isRecording }
            (1..20).forEach { rig.send(it) }
            waitFor("twenty points stored") { rig.read(rig.screen.state.value.recordingTrackId!!).points.size >= 20 }
            rig.screen.tapReturn()
            waitFor("returning") { rig.screen.state.value.returning }

            // Every fix of the walk out handed on before the second screen joins: the first screen has drawn from fix 21.
            val last = reading(20)
            val first = LatLng(last.lat + 0.0001, last.lng)
            rig.sendAt(first.lat, first.lng, 21)
            waitFor("the first screen's way back from fix 21") { rig.screen.state.value.wayBack?.dot == first }

            val joined = rig.newScreen(rig.flags).also { it.start() }
            waitFor("the joined screen sees the recording and the return") { joined.state.value.isRecording && joined.state.value.returning }
            assertNull(joined.state.value.wayBack, "no old fix is handed to a late collector")

            val next = LatLng(last.lat + 0.0002, last.lng)
            rig.sendAt(next.lat, next.lng, 22)
            waitFor("the joined screen's way back from the next fix") { joined.state.value.wayBack?.dot == next }
            println("RECORD-SCREEN ${platform()} joined mid-recording: way back from the next fix, distance=${joined.state.value.wayBack!!.distanceHomeMeters}")
        } finally {
            rig.close()
        }
    }
}
