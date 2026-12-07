package com.zynergylabs.forager.app.location

import com.zynergylabs.forager.app.domain.LiveHeight
import com.zynergylabs.forager.app.domain.LocationFix
import com.zynergylabs.forager.app.domain.SeaLevelConverter
import com.zynergylabs.forager.app.domain.SeaLevelHeight
import com.zynergylabs.forager.app.domain.ShownHeight
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.domain.toTrackPoint
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import platform.CoreLocation.CLLocation
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedWhenInUse
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The iPhone stores the height Forager stores: above the WGS 84 ellipsoid, `CLLocation.ellipsoidalAltitude`, not
 * `altitude`, which is above mean sea level (dispatch 2026-12-06-ellipsoid-height-ios; RECORD -337; Forager RECORD -1792,
 * the owner: "Keep raw, show sea level (Recommended)"). Fixes go through the real entry point, the delegate the wrapper set
 * on its manager, then the shared `LocationTracker` and `toTrackPoint()`. Synthetic place 0, 0. Simulator-checked.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class EllipsoidHeightTest {

    /** The iPhone at one place: Core Location's sea-level height there, and its height above the ellipsoid. */
    private val seaLevelMeters = 120.0
    private val ellipsoidMeters = 98.4

    /** Where the geoid lies below the ellipsoid, as Android's converter would find it here: sea level = raw + this. */
    private val geoidDepthMeters = 21.6

    private fun fixAt(seconds: Double, verticalAccuracy: Double = 3.0, ellipsoidal: Double = ellipsoidMeters): CLLocation =
        location(seconds, verticalAccuracy = verticalAccuracy, altitude = seaLevelMeters, ellipsoidalAltitude = ellipsoidal,
            lat = 0.0, lng = 0.0)

    private fun updatesFor(vararg locations: CLLocation): List<LocationFix.Update> {
        val out = mutableListOf<LocationFix.Update>()
        runTest {
            val manager = FakeManager(kCLAuthorizationStatusAuthorizedWhenInUse)
            val dispatcher = UnconfinedTestDispatcher(testScheduler)
            val job = launch(dispatcher) {
                IosLocationTracker(CoreLocationWrapper({ manager }, dispatcher).events).fixes.collect { out += it as LocationFix.Update }
            }
            (manager.delegate as CLLocationManagerDelegateProtocol).locationManager(manager, didUpdateLocations = locations.toList())
            job.cancel()
        }
        return out
    }

    /** Android's converter's contract (`AndroidSeaLevelConverter`): sea level is the raw height plus the geoid's depth. */
    private val androidConverter = SeaLevelConverter { _, _, raw ->
        if (raw == null) SeaLevelHeight.NoHeight else SeaLevelHeight.Known(raw + geoidDepthMeters, geoidDepthMeters)
    }

    @Test
    fun theEllipsoidalHeightIsStoredNotTheSeaLevelOne() {
        val reading = fixAt(1_000.0).toCoreLocationReading()!!
        assertEquals(ellipsoidMeters, reading.altitudeMeters, "the reading")
        val update = updatesFor(fixAt(1_000.0)).single()
        assertEquals(ellipsoidMeters, update.altitude, "the tracker's update")
        assertEquals(ellipsoidMeters, update.toTrackPoint().altitude, "the point the recording stores")
    }

    @Test
    fun anInvalidVerticalAccuracyStoresNoHeightWhateverTheEllipsoidalValue() {
        for (vertical in listOf(0.0, -1.0)) {
            assertEquals(null, fixAt(1_000.0, verticalAccuracy = vertical).toCoreLocationReading()!!.altitudeMeters, "v acc $vertical")
            // Apple: an invalid ellipsoidal altitude "contains the value 0.0"; that must not be stored as a height either.
            assertEquals(null, fixAt(1_000.0, verticalAccuracy = vertical, ellipsoidal = 0.0).toCoreLocationReading()!!.altitudeMeters)
            assertEquals(null, updatesFor(fixAt(1_000.0, verticalAccuracy = vertical)).single().altitude, "update, v acc $vertical")
        }
    }

    /**
     * Android at the same place reports the raw height [ellipsoidMeters]; its shown height and its GPX `<ele>` are that
     * height converted once. The iPhone's stored height must give the same two. The shown height goes through the shared
     * [LiveHeight] (no barometer: each fix shown as converted); `<ele>` is what Android's `gpxHeightsAboveSeaLevel`
     * (Forager `app/.../domain/GpxSeaLevel.kt`, not in `shared/`; iOS has no GPX writer yet) writes for a recorded point:
     * the converter's `Known.meters` for the stored height.
     */
    @Test
    fun theShownHeightAndGpxEleEqualAndroidsForTheSameRawInput() {
        val stored = updatesFor(fixAt(1_000.0)).single().toTrackPoint()
        runTest { assertSameAsAndroid(stored) }
    }

    private suspend fun assertSameAsAndroid(stored: TrackPoint) {
        val androidRaw = ellipsoidMeters
        val androidSeaLevel = (androidConverter.seaLevel(0.0, 0.0, androidRaw) as SeaLevelHeight.Known).meters
        val android = LiveHeight().apply { onNoBarometer() }.onFix(androidConverter.seaLevel(0.0, 0.0, androidRaw), 1_000_000L)

        val seaLevel = androidConverter.seaLevel(stored.lat, stored.lng, stored.altitude)
        val shown = LiveHeight().apply { onNoBarometer() }.onFix(seaLevel, stored.timestampEpochMillis)

        assertEquals(androidSeaLevel, (shown as ShownHeight.Known).meters, 1e-9, "the shown height")
        assertEquals((android as ShownHeight.Known).meters, shown.meters, 1e-9, "the shown height, Android's LiveHeight")
        assertEquals(androidSeaLevel, (seaLevel as SeaLevelHeight.Known).meters, 1e-9, "GPX <ele>")
        assertEquals(seaLevelMeters, shown.meters, 1e-9, "and that is Core Location's own sea-level height here")
    }

    /**
     * Printed, not gating (the dispatch: "check, do not assume"): what a `CLLocation` built with Apple's initializer
     * reports for `ellipsoidalAltitude` on the simulator, with a valid and an invalid vertical accuracy. The route's real
     * fixes are app.yml's G steps (`G: heights` lines).
     */
    @Test
    fun printsWhatTheSimulatorsOwnCLLocationReports() {
        for (vertical in listOf(3.0, -1.0)) {
            val plain = location(1_000.0, verticalAccuracy = vertical, altitude = seaLevelMeters, lat = 0.0, lng = 0.0)
            println("ELLIPSOID initializer-built: verticalAccuracy=${plain.verticalAccuracy} altitude=${plain.altitude} " +
                "ellipsoidalAltitude=${plain.ellipsoidalAltitude}")
        }
    }
}
