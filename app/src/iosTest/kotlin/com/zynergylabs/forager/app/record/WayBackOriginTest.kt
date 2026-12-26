package com.zynergylabs.forager.app.record

import com.zynergylabs.forager.app.data.ForagerRepositories
import com.zynergylabs.forager.app.domain.AlertDelivery
import com.zynergylabs.forager.app.domain.BackByWatch
import com.zynergylabs.forager.app.domain.CurrentTimeProvider
import com.zynergylabs.forager.app.domain.ErrorLog
import com.zynergylabs.forager.app.domain.FixProvider
import com.zynergylabs.forager.app.domain.GeoDistance
import com.zynergylabs.forager.app.domain.SundownLine
import com.zynergylabs.forager.app.domain.SundownPreferencesRepository
import com.zynergylabs.forager.app.domain.SundownWatch
import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.domain.model.Waypoint
import com.zynergylabs.forager.app.domain.model.WaypointDesignation
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory

/**
 * Step 6 piece (a1): where "home" is once a track has a Start waypoint, and for a track from before (no pointer, its first
 * point), as Android's. The way back ([WayBackTracker], the shared `routeHome` with its origin) and the shared watches the
 * iPhone builds over its own database (`IosAlerts`'s `SundownWatch` and `BackByWatch` read the track's origin pointer,
 * `SundownWatch.kt:287-300`, `BackByWatch.kt:252-258`): the pointer moves their home with it.
 */
@OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)
class WayBackOriginTest {
    // A walk north from A; the Start 1.1 km south of A, so every distance to it differs from one to A.
    private val walk = (0..5).map { i -> TrackPoint(0.010 + i * 0.002, 0.001, 100.0, 4f, NOW - (6 - i) * 60_000L) }
    private val start = Waypoint("start-id", 0.000, 0.001, 100.0, "Start · Sep 5, 2026, 11:00 AM", "", NOW - 7 * 60_000L, "t-start", WaypointDesignation.ORIGIN)

    @Test
    fun theWayBackGoesOnToTheStartAndToTheFirstPointWithout() {
        val track = Track("t", null, walk.first().timestampEpochMillis, null, walk)
        val here = LatLng(walk.last().lat, walk.last().lng)
        val without = WayBackTracker().next(track, here, origin = null)
        val with = WayBackTracker().next(track, here, origin = start)
        assertNull(without.originId, "a track with no Start: its first point")
        assertEquals(start.id, with.originId)
        val leg = GeoDistance.metersBetween(LatLng(walk.first().lat, walk.first().lng), LatLng(start.lat, start.lng))
        val added = with.distanceHomeMeters!! - without.distanceHomeMeters!!
        assertTrue(abs(added - leg) < 1.0, "the way back gains the leg to the Start: $added against $leg")
    }

    private suspend fun database(name: String): ForagerRepositories {
        val folder = NSTemporaryDirectory().trimEnd('/') + "/way-back-origin-test/" + name
        NSFileManager.defaultManager.removeItemAtPath(folder, null)
        return ForagerRepositories.open("$folder/forager.db").also { db ->
            db.waypoints.save(start).getOrThrow()
            db.tracks.createWithPoints(Track("t-start", null, walk.first().timestampEpochMillis, null, walk)).getOrThrow()
            db.tracks.setOriginWaypoint("t-start", start.id).getOrThrow()
            db.tracks.createWithPoints(Track("t-before", null, walk.first().timestampEpochMillis, null, walk)).getOrThrow()
        }
    }

    private val quiet = ErrorLog { _, _, _ -> }
    private val clock = CurrentTimeProvider { NOW }
    private fun fixAt(lat: Double, lng: Double) = TrackPoint(lat, lng, 100.0, 4f, NOW)

    private fun backBy(db: ForagerRepositories) = BackByWatch(
        alertDelivery = AlertDelivery { },
        clock = clock,
        readTrack = { db.tracks.getById(it) },
        readWaypoint = { db.waypoints.getById(it) },
        isReturning = { true },
        errorLog = quiet,
    )

    /** Back by ends on arrival (`BackByWatch.kt:216-219`): at the Start for a track pointing at one, at the first point otherwise. */
    @Test
    fun backByEndsOnArrivalAtTheStartWhenTheTrackPointsAtOne() = runTest {
        val db = database("back-by")
        try {
            val pointed = backBy(db).apply { begin("t-start"); assertTrue(set("t-start", NOW + 3_600_000L)) }
            pointed.onFix(fixAt(walk.first().lat, walk.first().lng), FixProvider.CORE_LOCATION)
            pointed.tick()
            assertNotNull(pointed.shown.value, "at the first point of a track with a Start, not yet home")
            pointed.onFix(fixAt(start.lat, start.lng), FixProvider.CORE_LOCATION)
            pointed.tick()
            assertNull(pointed.shown.value, "at the Start, home: Back by ends")

            val before = backBy(db).apply { begin("t-before"); assertTrue(set("t-before", NOW + 3_600_000L)) }
            before.onFix(fixAt(start.lat, start.lng), FixProvider.CORE_LOCATION)
            before.tick()
            assertNotNull(before.shown.value, "a track from before has no Start: that spot is not home")
            before.onFix(fixAt(walk.first().lat, walk.first().lng), FixProvider.CORE_LOCATION)
            before.tick()
            assertNull(before.shown.value, "at its first point, home")
        } finally {
            db.close()
        }
    }

    private object AlertsOn : SundownPreferencesRepository {
        override suspend fun getDarknessMarginMinutes() = Result.success(60)
        override suspend fun setDarknessMarginMinutes(minutes: Int) = Result.success(Unit)
        override suspend fun getAlertsEnabled() = Result.success(true)
        override suspend fun setAlertsEnabled(enabled: Boolean) = Result.success(Unit)
    }

    private suspend fun startBackAt(db: ForagerRepositories, trackId: String): Long {
        val watch = SundownWatch(
            alertDelivery = AlertDelivery { },
            clock = clock,
            preferences = AlertsOn,
            readTrack = { db.tracks.getById(it) },
            readWaypoint = { db.waypoints.getById(it) },
            isReturning = { false },
            errorLog = quiet,
        )
        watch.begin(trackId)
        watch.onFix(fixAt(walk.last().lat, walk.last().lng), FixProvider.CORE_LOCATION)
        watch.tick()
        val line = watch.shown.value?.line
        assertTrue(line is SundownLine.BeforeSunset, "the sun is up at $NOW: $line")
        return assertNotNull(line.startBackAtEpochMillis, "the walk back is known: $line")
    }

    /** The walk back the leave-by time is worked out from (`SundownWatch.kt:283-310`) goes on to the Start: start back earlier. */
    @Test
    fun theSundownWalkBackGoesOnToTheStartWhenTheTrackPointsAtOne() = runTest {
        val db = database("sundown")
        try {
            val toStart = startBackAt(db, "t-start")
            val toFirstPoint = startBackAt(db, "t-before")
            println("RECORD-SCREEN sundown start back: to the Start $toStart, to the first point $toFirstPoint")
            assertTrue(toStart < toFirstPoint, "the walk back to the Start is longer, so its leave-by time earlier: $toStart against $toFirstPoint")
        } finally {
            db.close()
        }
    }

    companion object {
        /** 2026-09-05T11:00:00Z: the sun is up near 0, 0 and sets about 18:00Z. */
        const val NOW = 1_788_606_000_000L
    }
}
