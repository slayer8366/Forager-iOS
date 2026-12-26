package com.zynergylabs.forager.app.waypoint

import com.zynergylabs.forager.app.data.ForagerRepositories
import com.zynergylabs.forager.app.domain.CurrentTimeProvider
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.Waypoint
import com.zynergylabs.forager.app.domain.model.WaypointDesignation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory

/**
 * The copies of Android's `CreateWaypointUseCase` and `GetTrackOriginWaypointUseCase` (step 6 piece (a1)) over the iPhone's
 * database, on the cases of Android's `GetTrackOriginWaypointUseCaseTest.kt:18-50` (Forager pre-main 88cea1aa5), and the row
 * a create writes: Android's columns, the designation stored by its name.
 */
@OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)
class WaypointUseCaseCopiesTest {
    private suspend fun database(name: String): ForagerRepositories {
        val folder = NSTemporaryDirectory().trimEnd('/') + "/waypoint-test/" + name
        NSFileManager.defaultManager.removeItemAtPath(folder, null)
        return ForagerRepositories.open("$folder/forager.db")
    }

    @Test
    fun aCreateWritesAndroidsRow() = runTest {
        val db = database("create")
        try {
            val create = CreateWaypointUseCase(db.waypoints, CurrentTimeProvider { 1_788_601_260_000L }, idGenerator = { "0f8e4d2c-1b3a-4c5d-8e9f-a0b1c2d3e4f5" })
            val made = create(lat = 0.002, lng = 0.001, altitude = 100.0, name = "Start · Sep 5, 2026, 9:41 AM", trackId = "t1", designation = WaypointDesignation.ORIGIN).getOrThrow()
            assertEquals(
                Waypoint("0f8e4d2c-1b3a-4c5d-8e9f-a0b1c2d3e4f5", 0.002, 0.001, 100.0, "Start · Sep 5, 2026, 9:41 AM", "", 1_788_601_260_000L, "t1", WaypointDesignation.ORIGIN),
                made,
            )
            assertEquals(made, db.waypoints.getById(made.id).getOrThrow(), "read back as written")
        } finally {
            db.close()
        }
    }

    @Test
    fun aTracksOriginResolvesAsAndroidsUseCase() = runTest {
        val db = database("origin")
        try {
            val trailhead = Waypoint("w1", 0.002, 0.001, null, "Trailhead", "", 1L, "t1", WaypointDesignation.ORIGIN)
            db.waypoints.save(trailhead).getOrThrow()
            db.tracks.create(Track("t1", null, 1L, null, emptyList())).getOrThrow()
            db.tracks.create(Track("t2", null, 1L, null, emptyList())).getOrThrow()
            val get = GetTrackOriginWaypointUseCase(db.tracks, db.waypoints)
            assertNull(get("t1").getOrThrow(), "a track with no origin pointer resolves to null, not to its first point")
            db.tracks.setOriginWaypoint("t1", "w1").getOrThrow()
            assertEquals(trailhead, get("t1").getOrThrow(), "resolves the waypoint a track's origin pointer names")
            assertNull(get("no-such-track").getOrThrow(), "an unknown track resolves to null")
            db.tracks.setOriginWaypoint("t2", "gone").getOrThrow()
            assertNull(get("t2").getOrThrow(), "a pointer to a waypoint since deleted resolves to null")
        } finally {
            db.close()
        }
    }
}
