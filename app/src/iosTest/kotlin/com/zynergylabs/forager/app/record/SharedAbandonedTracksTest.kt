package com.zynergylabs.forager.app.record

import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.record.RecordScreenRig.Companion.platform
import com.zynergylabs.forager.app.record.RecordScreenRig.Companion.point
import com.zynergylabs.forager.app.record.RecordScreenRig.Companion.waitFor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest

/**
 * W5 over the shared abandoned-track sweep (Forager pre-main 0e04af825; RECORD -313), on the simulator with the database:
 * a track an earlier process left open is ended at its last stored point and W5 is told once; a track started after the
 * cut-off (this process) is left open; a second sweep in the same process does nothing.
 */
class SharedAbandonedTracksTest {

    @Test
    fun aTrackLeftOpenByAnEarlierProcessIsEndedAtItsLastPointAndW5IsTold() = runTest {
        val rig = RecordScreenRig("abandoned")
        rig.openDatabase()
        try {
            val tracks = rig.repositories.tracks
            tracks.create(Track(id = "left-open", name = null, startedAtEpochMillis = 1_000L, endedAtEpochMillis = null, points = emptyList())).getOrThrow()
            tracks.appendPoints("left-open", listOf(point(45.0, -122.0, at = 2_000L), point(45.001, -122.0, at = 3_000L))).getOrThrow()
            tracks.create(Track(id = "this-process", name = null, startedAtEpochMillis = 9_000L, endedAtEpochMillis = null, points = emptyList())).getOrThrow()

            val sweep = SharedAbandonedTracks(tracks, rig.returnWatch, processStartedAtEpochMillis = 5_000L)
            rig.abandonedPort = sweep
            rig.open()
            waitFor("W5") { rig.posted.value.isNotEmpty() }
            println("RECORD-SCREEN ${platform()} abandoned: left-open ended=${rig.read("left-open").endedAtEpochMillis}, this-process ended=${rig.read("this-process").endedAtEpochMillis}")
            assertEquals(listOf(MessageItem(RecordWords.W5_CLOSED_DURING_RECORDING, staysUntilDismissed = true)), rig.posted.value)
            assertEquals(3_000L, rig.read("left-open").endedAtEpochMillis, "ended at its last stored point")
            assertNull(rig.read("this-process").endedAtEpochMillis, "a track started in this process is left open")
            assertEquals(0, sweep.endLeftOpen(), "a second sweep in the same process ends nothing")
        } finally {
            rig.close()
        }
    }
}
