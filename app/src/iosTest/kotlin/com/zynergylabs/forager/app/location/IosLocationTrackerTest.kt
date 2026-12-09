package com.zynergylabs.forager.app.location

import com.zynergylabs.forager.app.domain.CORE_LOCATION_MAX_ACCURACY_METERS
import com.zynergylabs.forager.app.domain.FixProvider
import com.zynergylabs.forager.app.domain.LocationFix
import com.zynergylabs.forager.app.domain.coreLocationFixTreatment
import com.zynergylabs.forager.app.domain.isNetworkProviderTimestamp
import com.zynergylabs.forager.app.domain.mayAct
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import platform.CoreLocation.CLAuthorizationStatus
import platform.CoreLocation.CLLocation
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedWhenInUse
import platform.CoreLocation.kCLAuthorizationStatusDenied
import platform.CoreLocation.kCLErrorDenied
import platform.CoreLocation.kCLErrorNetwork
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The adapter through its real entry points (dispatch 2026-12-03-location-adapter-ios; RECORD -282): built `CLLocation`s are
 * handed to the delegate the wrapper set on its manager, and the shared `LocationTracker.fixes` is collected. The provider
 * and the timestamp come from Forager's shared rule (`coreLocationFixTreatment`, Forager RECORD -2258). Simulator-checked.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class IosLocationTrackerTest {

    /** Collects the adapter over a granted wrapper; [feed] gets the delegate and the manager. */
    private fun TestScope.collect(
        status: CLAuthorizationStatus = kCLAuthorizationStatusAuthorizedWhenInUse,
        feed: (CLLocationManagerDelegateProtocol, FakeManager) -> Unit,
    ): Pair<List<LocationFix>, Boolean> {
        val manager = FakeManager(status)
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val seen = mutableListOf<LocationFix>()
        var completed = false
        val job = launch(dispatcher) {
            IosLocationTracker(CoreLocationWrapper({ manager }, dispatcher).events).fixes.collect { seen += it }
            completed = true
        }
        (manager.delegate as? CLLocationManagerDelegateProtocol)?.let { feed(it, manager) }
        val done = completed
        job.cancel()
        return seen to done
    }

    private fun updatesFor(vararg locations: CLLocation): List<LocationFix.Update> =
        mutableListOf<LocationFix.Update>().also { out ->
            runTest {
                val (seen, _) = collect { d, m -> d.locationManager(m, didUpdateLocations = locations.toList()) }
                out += seen.map { it as LocationFix.Update }
            }
        }

    @Test
    fun aPassingFixIsCoreLocationRoundedDownWithEveryField() {
        val u = updatesFor(location(1_796_256_008.987, horizontalAccuracy = 5.0, verticalAccuracy = 3.0, altitude = 63.1,
            ellipsoidalAltitude = 41.5, speedAccuracy = 0.5)).single()
        assertEquals(FixProvider.CORE_LOCATION, u.provider)
        assertTrue(u.provider.mayAct)
        assertEquals(1_796_256_008_000L, u.timestampEpochMillis)
        assertFalse(isNetworkProviderTimestamp(u.timestampEpochMillis))
        assertEquals(5.0f, u.accuracyMeters)
        assertEquals(41.5, u.altitude)
        assertEquals(1.4f, u.speedMetersPerSecond)
        assertEquals(0.5f, u.speedAccuracyMetersPerSecond)
        assertEquals(40.78, u.lat)
        assertEquals(-73.968, u.lng)
    }

    @Test
    fun exactlyTwentyMetresPasses() {
        val u = updatesFor(location(100.25, horizontalAccuracy = 20.0)).single()
        assertEquals(FixProvider.CORE_LOCATION, u.provider)
        assertEquals(100_000L, u.timestampEpochMillis)
    }

    /** Forager's review of D, S3: a Double just above 20 whose Float is 20f passes, and the adapter carries that Float. */
    @Test
    fun aDoubleJustAboveTwentyWhoseFloatIsTwentyPassesAndTheAdapterAgreesWithTheRule() {
        val reported = 20.000000001
        assertTrue(reported > 20.0)
        assertEquals(CORE_LOCATION_MAX_ACCURACY_METERS, reported.toFloat())
        val u = updatesFor(location(200.5, horizontalAccuracy = reported)).single()
        val rule = coreLocationFixTreatment(reported.toFloat(), 200_500L)!!
        assertEquals(rule.provider, u.provider)
        assertEquals(FixProvider.CORE_LOCATION, u.provider)
        assertEquals(rule.timestampEpochMillis, u.timestampEpochMillis)
        assertEquals(20f, u.accuracyMeters)
    }

    @Test
    fun overTwentyMetresIsCoarseWithMillisecondsKeptAndMayNotAct() {
        val u = updatesFor(location(300.125, horizontalAccuracy = 20.5)).single()
        assertEquals(FixProvider.CORE_LOCATION_COARSE, u.provider)
        assertFalse(u.provider.mayAct)
        assertEquals(300_125L, u.timestampEpochMillis)
        assertTrue(isNetworkProviderTimestamp(u.timestampEpochMillis))
        assertEquals(20.5f, u.accuracyMeters)
    }

    @Test
    fun infiniteAccuracyIsCoarse() {
        val u = updatesFor(location(400.75, horizontalAccuracy = Double.POSITIVE_INFINITY)).single()
        assertEquals(FixProvider.CORE_LOCATION_COARSE, u.provider)
        assertEquals(400_750L, u.timestampEpochMillis)
        assertEquals(Float.POSITIVE_INFINITY, u.accuracyMeters)
    }

    @Test
    fun negativeAndNaNAccuracyGiveNoFixWhileTheirNeighboursPass() {
        val updates = updatesFor(
            location(500.5, horizontalAccuracy = 5.0),
            location(501.5, horizontalAccuracy = -1.0),
            location(502.5, horizontalAccuracy = Double.NaN),
            location(503.5, horizontalAccuracy = 65.0),
        )
        assertEquals(listOf(500_000L, 503_500L), updates.map { it.timestampEpochMillis })
        assertEquals(listOf(FixProvider.CORE_LOCATION, FixProvider.CORE_LOCATION_COARSE), updates.map { it.provider })
    }

    @Test
    fun invalidMarkersStayNull() {
        val u = updatesFor(location(600.0, verticalAccuracy = -1.0, altitude = 12.0, speed = -1.0, speedAccuracy = -1.0)).single()
        assertEquals(null, u.altitude)
        assertEquals(null, u.speedMetersPerSecond)
        assertEquals(null, u.speedAccuracyMetersPerSecond)
    }

    @Test
    fun fixesKeepTheirOrder() {
        val updates = updatesFor(location(700.9), location(701.95), location(702.99, horizontalAccuracy = 30.0), location(703.01))
        assertEquals(listOf(700_000L, 701_000L, 702_990L, 703_000L), updates.map { it.timestampEpochMillis })
    }

    @Test
    fun deniedAtStartIsOnePermissionDeniedThenCompletion() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val manager = FakeManager(kCLAuthorizationStatusDenied)
        val all = IosLocationTracker(CoreLocationWrapper({ manager }, dispatcher).events).fixes.toList()
        assertEquals(listOf<LocationFix>(LocationFix.PermissionDenied), all)
    }

    @Test
    fun deniedMidCollectionIsOnePermissionDeniedThenCompletion() = runTest {
        val (seen, completed) = collect { d, m ->
            d.locationManager(m, didUpdateLocations = listOf(location(800.5)))
            d.locationManager(m, didFailWithError = error(kCLErrorDenied))
        }
        assertTrue(completed)
        assertEquals(2, seen.size)
        assertEquals(FixProvider.CORE_LOCATION, (seen[0] as LocationFix.Update).provider)
        assertEquals(LocationFix.PermissionDenied, seen[1])
    }

    @Test
    fun anotherErrorEmitsNothingAndTheCollectionStaysOpen() = runTest {
        val (seen, completed) = collect { d, m ->
            d.locationManager(m, didFailWithError = error(kCLErrorNetwork))
            d.locationManager(m, didUpdateLocations = listOf(location(900.5)))
        }
        assertFalse(completed)
        assertEquals(listOf(900_000L), seen.map { (it as LocationFix.Update).timestampEpochMillis })
    }
}
