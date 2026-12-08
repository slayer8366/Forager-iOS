package com.zynergylabs.forager.app.location

import kotlinx.cinterop.ExperimentalForeignApi
import platform.CoreLocation.CLAuthorizationStatus
import platform.CoreLocation.CLLocation
import platform.CoreLocation.CLLocationCoordinate2DMake
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.kCLErrorDomain
import platform.Foundation.NSDate
import platform.Foundation.NSError
import platform.Foundation.dateWithTimeIntervalSince1970

// The wrapper's and the adapter's tests share these: a manager whose authorization is chosen and whose start, stop and
// background flag only record, and CLLocations built with chosen fields (a public place: the Great Lawn, Central Park).

internal class FakeManager(var status: CLAuthorizationStatus) : CLLocationManager() {
    var starts = 0
    var stops = 0

    // Recorded, never passed to Core Location: the test binary has no Info.plist with the location background mode,
    // and setting the real property true without it is fatal (Apple; the first CI run of this test, run 47239428350,
    // job app-framework, ended the test process at this test with "Unknown").
    private var background = false
    override fun allowsBackgroundLocationUpdates(): Boolean = background
    override fun setAllowsBackgroundLocationUpdates(allowsBackgroundLocationUpdates: Boolean) {
        background = allowsBackgroundLocationUpdates
    }

    override fun authorizationStatus(): CLAuthorizationStatus = status
    override fun startUpdatingLocation() { starts++ }
    override fun stopUpdatingLocation() { stops++ }
}

/**
 * A `CLLocation` whose `ellipsoidalAltitude` is chosen: no public initializer sets it (Apple's `CLLocation` page; the
 * ellipsoid-height pre-build, section 2), so the getter is overridden, as [FakeManager] overrides its manager's.
 */
@OptIn(ExperimentalForeignApi::class)
internal class EllipsoidLocation(
    private val ellipsoidal: Double,
    lat: Double,
    lng: Double,
    altitude: Double,
    horizontalAccuracy: Double,
    verticalAccuracy: Double,
    course: Double,
    courseAccuracy: Double,
    speed: Double,
    speedAccuracy: Double,
    timestampSeconds: Double,
) : CLLocation(
    coordinate = CLLocationCoordinate2DMake(lat, lng),
    altitude = altitude,
    horizontalAccuracy = horizontalAccuracy,
    verticalAccuracy = verticalAccuracy,
    course = course,
    courseAccuracy = courseAccuracy,
    speed = speed,
    speedAccuracy = speedAccuracy,
    timestamp = NSDate.dateWithTimeIntervalSince1970(timestampSeconds),
) {
    override fun ellipsoidalAltitude(): Double = ellipsoidal
}

/**
 * [altitude] is Core Location's height above mean sea level; [ellipsoidalAltitude], when given, the height above the
 * WGS 84 ellipsoid (an [EllipsoidLocation]); when not, the location is Apple's own, built by its initializer.
 */
@OptIn(ExperimentalForeignApi::class)
internal fun location(
    timestampSeconds: Double,
    horizontalAccuracy: Double = 5.0,
    verticalAccuracy: Double = -1.0,
    altitude: Double = 0.0,
    speed: Double = 1.4,
    speedAccuracy: Double = -1.0,
    course: Double = 90.0,
    courseAccuracy: Double = -1.0,
    ellipsoidalAltitude: Double? = null,
    lat: Double = 40.78,
    lng: Double = -73.968,
): CLLocation = if (ellipsoidalAltitude != null) {
    EllipsoidLocation(ellipsoidalAltitude, lat, lng, altitude, horizontalAccuracy, verticalAccuracy, course,
        courseAccuracy, speed, speedAccuracy, timestampSeconds)
} else CLLocation(
    coordinate = CLLocationCoordinate2DMake(lat, lng),
    altitude = altitude,
    horizontalAccuracy = horizontalAccuracy,
    verticalAccuracy = verticalAccuracy,
    course = course,
    courseAccuracy = courseAccuracy,
    speed = speed,
    speedAccuracy = speedAccuracy,
    timestamp = NSDate.dateWithTimeIntervalSince1970(timestampSeconds),
)

internal fun error(code: Long, domain: String? = kCLErrorDomain) = NSError.errorWithDomain(domain, code, null)

