package com.zynergylabs.forager.app.location

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.autoreleasepool
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import platform.CoreLocation.CLAuthorizationStatus
import platform.CoreLocation.CLLocation
import platform.CoreLocation.CLLocationCoordinate2DMake
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedWhenInUse
import platform.CoreLocation.kCLAuthorizationStatusDenied
import platform.CoreLocation.kCLAuthorizationStatusNotDetermined
import platform.CoreLocation.kCLAuthorizationStatusRestricted
import platform.CoreLocation.kCLErrorDenied
import platform.CoreLocation.kCLErrorDomain
import platform.CoreLocation.kCLErrorLocationUnknown
import platform.CoreLocation.kCLErrorNetwork
import platform.Foundation.NSDate
import platform.Foundation.NSError
import platform.Foundation.dateWithTimeIntervalSince1970
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.ref.WeakReference
import kotlin.native.runtime.GC
import kotlin.native.runtime.NativeRuntimeApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The wrapper through its real entry points (dispatch 2026-12-03-location-adapter-ios): the flow is collected, and Core
 * Location's calls are made on the delegate the wrapper set on its manager. The manager is a subclass whose
 * authorization is chosen and whose start and stop only count, so no real location service is involved; the
 * simulator's own fixes are app.yml's G steps. Simulator-checked.
 */
@OptIn(ExperimentalCoroutinesApi::class, ExperimentalForeignApi::class, ExperimentalNativeApi::class, NativeRuntimeApi::class)
class CoreLocationWrapperTest {

    // ---- the mapping

    @Test
    fun mappingKeepsMillisecondsAndEveryReportedField() {
        val fix = location(1_796_256_008.987, verticalAccuracy = 3.0, altitude = 63.1, ellipsoidalAltitude = 41.5, speedAccuracy = 0.5,
            courseAccuracy = 10.0).toCoreLocationReading()!!
        assertEquals(1_796_256_008_987L, fix.timestampEpochMillis)
        assertEquals(40.78, fix.lat)
        assertEquals(-73.968, fix.lng)
        assertEquals(5.0, fix.horizontalAccuracyMeters)
        assertEquals(3.0, fix.verticalAccuracyMeters)
        assertEquals(41.5, fix.altitudeMeters)
        assertEquals(1.4, fix.speedMetersPerSecond)
        assertEquals(0.5, fix.speedAccuracyMetersPerSecond)
        assertEquals(90.0, fix.courseDegrees)
        assertEquals(10.0, fix.courseAccuracyDegrees)
    }

    @Test
    fun appleInvalidMarkersBecomeNull() {
        val fix = location(1_000.5, verticalAccuracy = 0.0, altitude = 12.0, speed = -1.0, speedAccuracy = -1.0,
            course = -1.0, courseAccuracy = -1.0).toCoreLocationReading()!!
        assertEquals(null, fix.altitudeMeters)
        assertEquals(null, fix.verticalAccuracyMeters)
        assertEquals(null, fix.speedMetersPerSecond)
        assertEquals(null, fix.speedAccuracyMetersPerSecond)
        assertEquals(null, fix.courseDegrees)
        assertEquals(null, fix.courseAccuracyDegrees)
        assertEquals(1_000_500L, fix.timestampEpochMillis)
    }

    @Test
    fun negativeHorizontalAccuracyIsDropped() {
        assertEquals(null, location(1_000.0, horizontalAccuracy = -1.0).toCoreLocationReading())
    }

    @Test
    fun authorizationMapping() {
        assertEquals(LocationAuthorization.NOT_DETERMINED, LocationAuthorization.of(kCLAuthorizationStatusNotDetermined))
        assertEquals(LocationAuthorization.RESTRICTED, LocationAuthorization.of(kCLAuthorizationStatusRestricted))
        assertEquals(LocationAuthorization.DENIED, LocationAuthorization.of(kCLAuthorizationStatusDenied))
        assertEquals(LocationAuthorization.WHEN_IN_USE, LocationAuthorization.of(kCLAuthorizationStatusAuthorizedWhenInUse))
        assertTrue(LocationAuthorization.WHEN_IN_USE.allowsUpdates)
        assertTrue(LocationAuthorization.ALWAYS.allowsUpdates)
        assertFalse(LocationAuthorization.NOT_DETERMINED.allowsUpdates)
    }

    // ---- the flow

    @Test
    fun grantedCollectionConfiguresStartsDeliversInOrderAndStops() = runTest {
        val manager = FakeManager(kCLAuthorizationStatusAuthorizedWhenInUse)
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val seen = mutableListOf<CoreLocationEvent>()
        val job = launch(dispatcher) { CoreLocationWrapper({ manager }, dispatcher).events.collect { seen += it } }
        assertEquals(1, manager.starts)
        assertTrue(manager.allowsBackgroundLocationUpdates)
        assertFalse(manager.pausesLocationUpdatesAutomatically)
        val delegate = manager.delegate as CLLocationManagerDelegateProtocol
        delegate.locationManagerDidChangeAuthorization(manager) // Core Location's first call: still granted, ignored
        delegate.locationManager(manager, didFailWithError = error(kCLErrorLocationUnknown)) // transient, ignored
        delegate.locationManager(manager, didUpdateLocations = listOf(location(10.001), location(11.002)))
        delegate.locationManager(manager, didUpdateLocations = listOf(location(12.0, horizontalAccuracy = -1.0)))
        delegate.locationManager(manager, didUpdateLocations = listOf(location(13.003)))
        assertEquals(
            listOf(10_001L, 11_002L, 13_003L),
            seen.map { (it as CoreLocationEvent.Fix).fix.timestampEpochMillis },
        )
        job.cancel()
        assertEquals(1, manager.stops)
        assertEquals(null, manager.delegate)
    }

    @Test
    fun notDeterminedAtStartIsOneDenialThenCompletion() = runTest {
        val manager = FakeManager(kCLAuthorizationStatusNotDetermined)
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val events = CoreLocationWrapper({ manager }, dispatcher).events.toList()
        assertEquals(listOf<CoreLocationEvent>(CoreLocationEvent.Denied(LocationAuthorization.NOT_DETERMINED)), events)
        assertEquals(0, manager.starts)
    }

    @Test
    fun deniedAtStartIsOneDenialThenCompletion() = runTest {
        val manager = FakeManager(kCLAuthorizationStatusDenied)
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val events = CoreLocationWrapper({ manager }, dispatcher).events.toList()
        assertEquals(listOf<CoreLocationEvent>(CoreLocationEvent.Denied(LocationAuthorization.DENIED)), events)
        assertEquals(0, manager.starts)
    }

    @Test
    fun withdrawnMidCollectionIsOneDenialThenCompletion() = runTest {
        val manager = FakeManager(kCLAuthorizationStatusAuthorizedWhenInUse)
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val seen = mutableListOf<CoreLocationEvent>()
        var completed = false
        launch(dispatcher) {
            CoreLocationWrapper({ manager }, dispatcher).events.collect { seen += it }
            completed = true
        }
        val delegate = manager.delegate as CLLocationManagerDelegateProtocol
        delegate.locationManager(manager, didUpdateLocations = listOf(location(10.5)))
        manager.status = kCLAuthorizationStatusDenied
        delegate.locationManagerDidChangeAuthorization(manager)
        delegate.locationManager(manager, didFailWithError = error(kCLErrorDenied)) // after the end: ignored
        delegate.locationManager(manager, didUpdateLocations = listOf(location(11.5))) // after the end: ignored
        assertTrue(completed)
        assertEquals(2, seen.size)
        assertEquals(10_500L, (seen[0] as CoreLocationEvent.Fix).fix.timestampEpochMillis)
        assertEquals(CoreLocationEvent.Denied(LocationAuthorization.DENIED), seen[1])
        assertEquals(1, manager.stops)
    }

    @Test
    fun deniedErrorEndsTheCollection() = runTest {
        val manager = FakeManager(kCLAuthorizationStatusAuthorizedWhenInUse)
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val seen = mutableListOf<CoreLocationEvent>()
        var completed = false
        launch(dispatcher) {
            CoreLocationWrapper({ manager }, dispatcher).events.collect { seen += it }
            completed = true
        }
        val delegate = manager.delegate as CLLocationManagerDelegateProtocol
        delegate.locationManager(manager, didFailWithError = error(kCLErrorDenied))
        assertTrue(completed)
        assertEquals(listOf<CoreLocationEvent>(CoreLocationEvent.Denied(LocationAuthorization.WHEN_IN_USE)), seen)
    }

    @Test
    fun otherErrorIsReportedAndTheCollectionStaysOpen() = runTest {
        val manager = FakeManager(kCLAuthorizationStatusAuthorizedWhenInUse)
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val seen = mutableListOf<CoreLocationEvent>()
        var completed = false
        val job = launch(dispatcher) {
            CoreLocationWrapper({ manager }, dispatcher).events.collect { seen += it }
            completed = true
        }
        val delegate = manager.delegate as CLLocationManagerDelegateProtocol
        delegate.locationManager(manager, didFailWithError = error(kCLErrorNetwork))
        delegate.locationManager(manager, didUpdateLocations = listOf(location(20.25)))
        assertFalse(completed)
        assertEquals(2, seen.size)
        val failed = seen[0] as CoreLocationEvent.Failed
        assertEquals(kCLErrorDomain, failed.domain)
        assertEquals(kCLErrorNetwork, failed.code)
        assertEquals(20_250L, (seen[1] as CoreLocationEvent.Fix).fix.timestampEpochMillis)
        job.cancel()
    }

    // ---- a collection nobody holds (the first CI run's app-bundle: four fixes, then silence)

    /**
     * Starts a collection in a scope nobody keeps, as LocationRun does, and returns only a weak reference to its manager:
     * after this returns, nothing in the test holds the manager, the delegate, the flow or the collector.
     */
    private fun startUnheld(dispatcher: CoroutineDispatcher, hold: Boolean, seen: MutableList<CoreLocationEvent>): WeakReference<FakeManager> {
        var ref: WeakReference<FakeManager>? = null
        val factory = { FakeManager(kCLAuthorizationStatusAuthorizedWhenInUse).also { ref = WeakReference(it) } }
        CoroutineScope(dispatcher).launch { CoreLocationWrapper(factory, dispatcher, hold).events.collect { seen += it } }
        return ref!!
    }

    /**
     * With the manager reached only through [ref] and only inside this function: checks the collection is alive, feeds one
     * fix, ends the collection with a denial, and returns a weak reference to the delegate it had.
     */
    private fun feedAndEnd(ref: WeakReference<FakeManager>): WeakReference<CoreLocationDelegate> = autoreleasepool {
        // In a pool of its own: the `delegate` getter returns an autoreleased object, and the test thread's own pool is
        // not drained between here and GC.collect() (run a150b42: without this the manager "outlived" its collection).
        val manager = ref.value
        assertTrue(manager != null, "the held collection's manager was collected")
        assertEquals(1, manager.starts)
        val delegate = manager.delegate as CoreLocationDelegate
        delegate.locationManager(manager, didUpdateLocations = listOf(location(30.125)))
        delegate.locationManager(manager, didFailWithError = error(kCLErrorDenied)) // ends the collection
        assertEquals(1, manager.stops)
        assertEquals(null, manager.delegate)
        WeakReference(delegate)
    }

    @Test
    fun anUnheldCollectionSurvivesGarbageCollectionAndIsReleasedAtItsEnd() = runTest {
        val seen = mutableListOf<CoreLocationEvent>()
        val ref = startUnheld(UnconfinedTestDispatcher(testScheduler), hold = true, seen)
        GC.collect()
        val delegateRef = feedAndEnd(ref)
        assertEquals(30_125L, (seen.first() as CoreLocationEvent.Fix).fix.timestampEpochMillis)
        assertEquals(CoreLocationEvent.Denied(LocationAuthorization.WHEN_IN_USE), seen.last())
        // The review's S2: once ended, nothing may keep the manager or the delegate, the hold included.
        GC.collect()
        val delegateGone = delegateRef.value == null
        val managerGone = ref.value == null
        val held = CoreLocationWrapper.held.size
        assertTrue(delegateGone && managerGone && held == 0,
            "after the end: delegate collected $delegateGone, manager collected $managerGone, entries in the hold $held")
    }

    /** Puts the ended collection's delegate back in the hold, as a leak through it would leave it. */
    private fun keepInHold(delegateRef: WeakReference<CoreLocationDelegate>) {
        CoreLocationWrapper.held += delegateRef.value ?: error("the delegate was already collected")
    }

    private fun releaseFromHold(delegateRef: WeakReference<CoreLocationDelegate>) {
        delegateRef.value?.let { CoreLocationWrapper.held -= it }
    }

    /** The control for the release: with the entry left in the hold, the manager survives, so the assertion above can fail. */
    @Test
    fun controlAnEntryLeftInTheHoldKeepsTheManager() = runTest {
        val seen = mutableListOf<CoreLocationEvent>()
        val ref = startUnheld(UnconfinedTestDispatcher(testScheduler), hold = true, seen)
        val delegateRef = feedAndEnd(ref)
        keepInHold(delegateRef)
        GC.collect()
        val survived = ref.value != null
        releaseFromHold(delegateRef)
        assertTrue(survived, "the manager was collected although its delegate stayed in the hold")
    }

    /** The control: the same collection without the wrapper's hold is collected, so the test above can fail. */
    @Test
    fun controlWithoutTheHoldTheManagerIsCollected() = runTest {
        val seen = mutableListOf<CoreLocationEvent>()
        val ref = startUnheld(UnconfinedTestDispatcher(testScheduler), hold = false, seen)
        GC.collect()
        assertEquals(null, ref.value, "without the hold the manager survived, so the hold's test shows nothing")
    }
}
