package com.zynergylabs.forager.app.record

import com.zynergylabs.forager.app.domain.GeoDistance
import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.domain.model.Waypoint
import com.zynergylabs.forager.app.domain.model.WaypointDesignation
import com.zynergylabs.forager.app.record.RecordScreenRig.Companion.WAYPOINT_NOW
import com.zynergylabs.forager.app.record.RecordScreenRig.Companion.platform
import com.zynergylabs.forager.app.record.RecordScreenRig.Companion.reading
import com.zynergylabs.forager.app.record.RecordScreenRig.Companion.waitFor
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext

/**
 * Step 6 piece (a1): the recording's automatic waypoints through the record screen's controller, on the real recording
 * holder and the real database (the rig), as Android's (Forager pre-main 88cea1aa5): Start at the first fix that passes the
 * gate and is a GPS fix (`ui/track/TrackRecordingLocationFixes.kt:109-121`, `ui/track/TrackRecordingAutoWaypoints.kt:66-96`);
 * End at Stop from the last gated fix, none with no gated fix (`ui/track/TrackRecordingViewModel.kt:663-675`); the track
 * pointed at its Start; failures logged and the recording kept; the way back, Return's label and the watch measuring to the
 * Start. A fix of 25 m accuracy is recorded (the session keeps fixes to 30 m) but is not gated (Core Location over 20 m may
 * not act), so a first point can lie away from the Start.
 */
class RecordAutoWaypointsTest {
    private val uuid = Regex("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$")

    private suspend fun RecordScreenRig.waypointsOf(trackId: String): List<Waypoint> = repositories.waypoints.getForTrack(trackId).getOrThrow()

    private suspend fun RecordScreenRig.record(): String {
        screen.tapRecord()
        waitFor("recording") { screen.state.value.isRecording }
        return screen.state.value.recordingTrackId!!
    }

    private suspend fun RecordScreenRig.stop() {
        screen.tapRecord()
        screen.confirmStop()
        waitFor("not recording") { !screen.state.value.isRecording }
    }

    private suspend fun settle() = withContext(Dispatchers.Default) { delay(500L) }

    @Test
    fun theStartIsMadeAtTheFirstGatedFixWithAndroidsFieldsAndTheTrackPointsAtIt() = runTest {
        val rig = RecordScreenRig("auto-start").apply { open() }
        try {
            val id = rig.record()
            // A coarse fix first: recorded, but not a GPS fix that may act, so no Start from it.
            rig.sendCoarse(reading(1).lat, reading(1).lng, 1, accuracy = 25.0)
            settle()
            assertTrue(rig.waypointsOf(id).isEmpty(), "a Start from a fix that may not act: ${rig.waypointsOf(id)}")
            rig.send(2)
            waitFor("the Start saved") { rig.waypointsOf(id).any { it.designation == WaypointDesignation.ORIGIN } }
            (3..5).forEach { rig.send(it) }
            settle()
            val start = rig.waypointsOf(id).single()
            println("RECORD-SCREEN ${platform()} the Start: $start")
            assertEquals(WaypointDesignation.ORIGIN, start.designation)
            assertEquals("Start · Sep 5, 2026, 9:41 AM", start.name, "Android's name (AutoWaypointNameTest.kt:21)")
            assertEquals(reading(2).lat, start.lat, "at the first gated fix")
            assertEquals(reading(2).lng, start.lng)
            assertEquals(reading(2).altitudeMeters, start.altitude, "the fix's altitude")
            assertEquals("", start.note)
            assertEquals(WAYPOINT_NOW, start.createdAtEpochMillis, "created at the save time")
            assertEquals(id, start.trackId)
            assertTrue(uuid.matches(start.id), "an id in Android's form, a lowercase UUID: ${start.id}")
            waitFor("the track pointed at its Start") { rig.read(id).originWaypointId == start.id }
            waitFor("the probe told of the Start") { rig.waypointsSeen.text.value.contains("start=${start.id}|") }
        } finally {
            rig.close()
        }
    }

    @Test
    fun theEndIsMadeAtStopFromTheLastGatedFixAndTheStopIsKept() = runTest {
        val rig = RecordScreenRig("auto-end").apply { open() }
        try {
            val id = rig.record()
            (1..3).forEach { rig.send(it) }
            // A later coarse fix is recorded but is not gated: the End stays at fix 3.
            rig.sendCoarse(reading(4).lat, reading(4).lng, 4, accuracy = 25.0)
            settle()
            rig.waypointNow = WAYPOINT_NOW + 81L * 60L * 1_000L
            rig.stop()
            waitFor("the End saved") { rig.waypointsOf(id).any { it.designation == WaypointDesignation.END } }
            val end = rig.waypointsOf(id).single { it.designation == WaypointDesignation.END }
            println("RECORD-SCREEN ${platform()} the End: $end")
            assertEquals("End · Sep 5, 2026, 11:02 AM", end.name, "Android's name (AutoWaypointNameTest.kt:26)")
            assertEquals(reading(3).lat, end.lat, "from the last gated fix, not the first and not the coarse one")
            assertEquals(reading(3).lng, end.lng)
            assertEquals(reading(3).altitudeMeters, end.altitude)
            assertEquals("", end.note)
            assertEquals(WAYPOINT_NOW + 81L * 60L * 1_000L, end.createdAtEpochMillis)
            assertEquals(id, end.trackId)
            assertTrue(uuid.matches(end.id))
            assertNotNull(rig.read(id).endedAtEpochMillis, "the track ended")
            assertEquals(1, rig.waypointsOf(id).count { it.designation == WaypointDesignation.ORIGIN }, "one Start")
        } finally {
            rig.close()
        }
    }

    /** Android: "None if no fix ever passed — the same "validly absent" rule the origin follows" (`TrackRecordingViewModel.kt:663-675`). */
    @Test
    fun aRecordingWithNoGatedFixMakesNoStartAndNoEnd() = runTest {
        val rig = RecordScreenRig("auto-none").apply { open() }
        try {
            val id = rig.record()
            (1..3).forEach { rig.sendCoarse(reading(it).lat, reading(it).lng, it, accuracy = 25.0) }
            settle()
            rig.stop()
            settle()
            assertTrue(rig.waypointsOf(id).isEmpty(), "waypoints with no gated fix: ${rig.waypointsOf(id)}")
            assertNull(rig.read(id).originWaypointId)
            assertNotNull(rig.read(id).endedAtEpochMillis, "the track ended")
        } finally {
            rig.close()
        }
    }

    /**
     * Android logs a failed save and shows nothing (`TrackRecordingAutoWaypoints.kt:89-94`, `:113`): the Start is tried again
     * at the next gated fix; the End is not; the recording and its Stop go on.
     */
    @Test
    fun aFailedSaveIsLoggedTheStartIsTriedAgainAndTheRecordingIsKept() = runTest {
        val rig = RecordScreenRig("auto-fails").apply { open() }
        try {
            val id = rig.record()
            rig.refuseWaypointSaves()
            rig.send(1)
            waitFor("the Start's failure logged") { rig.logLines.value.any { it.startsWith("Couldn't save the track's origin waypoint.") } }
            assertTrue(rig.waypointsOf(id).isEmpty())
            assertEquals(id, rig.holder.recordingTrackId.value, "the recording goes on")
            rig.allowWaypointSaves()
            rig.send(2)
            waitFor("the Start saved at the next gated fix") { rig.waypointsOf(id).any { it.designation == WaypointDesignation.ORIGIN } }
            assertEquals(reading(2).lat, rig.waypointsOf(id).single().lat)
            rig.send(3)
            settle()
            rig.refuseWaypointSaves()
            rig.stop()
            waitFor("the End's failure logged") { rig.logLines.value.any { it.startsWith("Couldn't save the track's end waypoint.") } }
            assertNotNull(rig.read(id).endedAtEpochMillis, "the Stop is kept")
            assertTrue(rig.waypointsOf(id).none { it.designation == WaypointDesignation.END })
            assertTrue(rig.texts().none { it.contains("waypoint", ignoreCase = true) }, "nothing shown, as Android: ${rig.texts()}")
        } finally {
            rig.allowWaypointSaves()
            rig.close()
        }
    }

    @Test
    fun theWayBackTheLabelAndTheWatchMeasureToTheStart() = runTest {
        val rig = RecordScreenRig("auto-way-back").apply { open() }
        try {
            val id = rig.record()
            // The first point, coarse, lies a fix south of the Start.
            rig.sendCoarse(reading(1).lat, reading(1).lng, 1, accuracy = 25.0)
            (2..5).forEach { rig.send(it) }
            waitFor("the Start saved") { rig.waypointsOf(id).any { it.designation == WaypointDesignation.ORIGIN } }
            val start = rig.waypointsOf(id).single()
            rig.send(6)
            waitFor("Return's label to the Start") {
                val info = rig.screen.state.value.returnToStart ?: return@waitFor false
                abs(info.distanceMeters - GeoDistance.metersBetween(LatLng(reading(6).lat, reading(6).lng), LatLng(start.lat, start.lng))) < 1.0
            }
            rig.screen.tapReturn()
            waitFor("a way back") { rig.screen.state.value.wayBack != null }
            assertEquals(start.id, rig.screen.state.value.wayBack?.originId, "the way back worked out to the Start")
            waitFor("the probe told of the way back's origin") { rig.waypointsSeen.text.value.contains("wayBackOrigin=${start.id}") }
            waitFor("the probe read the pointer back") { rig.waypointsSeen.text.value.contains("pointer=${start.id}") }
            // Arrival is the watch's, at its start: at the Start, not at the first point a fix south of it. The watch ends a
            // return on arrival only once a GPS fix has put the walker outside the arrival circle since Return ("Must leave
            // first", `ReturnWatch.kt:311-325`, RECORD -844, -845): fix 7, about 556 m north of the Start, first (app 51902414166
            // timed out here, with no fix after Return before the one at the Start).
            rig.send(7)
            rig.sendAt(start.lat, start.lng, 8)
            waitFor("Arrived at the Start") { rig.screen.state.value.arrivedHeld }
            assertEquals(LatLng(start.lat, start.lng), rig.screen.state.value.arrivedAt, "the ring at the Start")
        } finally {
            rig.close()
        }
    }
}
