package com.zynergylabs.forager.app.location

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.CoreLocation.CLAuthorizationStatus
import platform.CoreLocation.CLLocation
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedAlways
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedWhenInUse
import platform.CoreLocation.kCLAuthorizationStatusDenied
import platform.CoreLocation.kCLAuthorizationStatusNotDetermined
import platform.CoreLocation.kCLAuthorizationStatusRestricted
import platform.Foundation.timeIntervalSince1970
import kotlin.math.roundToLong

/**
 * One Core Location fix as the platform reported it (dispatch 2026-12-03-location-adapter-ios; RECORD -281), before any
 * fix rule: nothing rounded, nothing gated. The shared `LocationTracker`'s adapter (on D's pin) turns these into
 * `LocationFix.Update`s through the shared iOS rule (RECORD -249); until then nothing here depends on `:shared`.
 *
 * "Not reported" is `null`, never a zero standing in for it, by Apple's invalid markers (research R-1 section 3.3): a
 * negative speed, speed accuracy, course or course accuracy, and a vertical accuracy at or under zero (which also makes
 * the altitude meaningless). [timestampEpochMillis] keeps the platform's milliseconds: rounding to whole seconds is the
 * shared rule's, for passing fixes only.
 *
 * [altitudeMeters] is the height above the WGS 84 ellipsoid, `ellipsoidalAltitude`, never `altitude` (above mean sea
 * level): the height Forager stores, converting to sea level only to show it and to write GPX (RECORD -337; Forager
 * RECORD -1792, the owner: "Keep raw, show sea level (Recommended)"; `SeaLevelHeight.kt`). Storing `altitude` would be
 * raised to sea level a second time by the shared conversion, and a database restored across phones (-245) would mix
 * the two. Apple's one validity rule covers both heights: a vertical accuracy at or under zero makes it `null` (an
 * invalid ellipsoidal altitude reads 0.0, which is no height).
 *
 * **The rule this rests on: only Core Location's own fixes reach [toCoreLocationReading]; the app never builds a
 * `CLLocation`.** No Apple initializer sets `ellipsoidalAltitude`, so a location the app built reads 0.0 there even with a
 * valid vertical accuracy (shown on the simulator, docs/audits/2026-12-06-ellipsoid-height-ios.md, section 6), and this
 * mapping would store 0.0 as a real height. `tools/clocation-guard.py` (app.yml, gating) fails if `app/src/iosMain` builds
 * one; a need to (a last-known cache, a replay) goes to the planner first (RECORD -345, the review's S2).
 */
data class CoreLocationReading(
    val lat: Double,
    val lng: Double,
    val altitudeMeters: Double?,
    val horizontalAccuracyMeters: Double,
    val verticalAccuracyMeters: Double?,
    val speedMetersPerSecond: Double?,
    val speedAccuracyMetersPerSecond: Double?,
    val courseDegrees: Double?,
    val courseAccuracyDegrees: Double?,
    val timestampEpochMillis: Long,
    /** `CLLocationSourceInformation.isSimulatedBySoftware`; `null` when the fix carries no source information. */
    val isSimulatedBySoftware: Boolean?,
    /**
     * `CLLocation.altitude`, above mean sea level, under the same vertical-accuracy rule as [altitudeMeters]: for showing
     * only (the strip's altitude), never stored; Core Location's own sea-level conversion (`IosSeaLevel`).
     */
    val seaLevelAltitudeMeters: Double? = null,
)

/** What the wrapper's flow carries. */
sealed interface CoreLocationEvent {
    data class Fix(val fix: CoreLocationReading) : CoreLocationEvent

    /** Location is not authorized: emitted once, and the flow then completes (Android's `PermissionDenied` contract). */
    data class Denied(val authorization: LocationAuthorization) : CoreLocationEvent

    /** A Core Location error other than "location unknown" (transient) and "denied" (above); the flow stays open. */
    data class Failed(val domain: String, val code: Long, val description: String) : CoreLocationEvent
}

/** `CLAuthorizationStatus` as this app names it. [UNRECOGNISED] is a value Apple adds later, never a guess. */
enum class LocationAuthorization {
    NOT_DETERMINED,
    RESTRICTED,
    DENIED,
    WHEN_IN_USE,
    ALWAYS,
    UNRECOGNISED,
    ;

    /** Only While Using and Always let updates start. */
    val allowsUpdates: Boolean get() = this == WHEN_IN_USE || this == ALWAYS

    companion object {
        fun of(status: CLAuthorizationStatus): LocationAuthorization = when (status) {
            kCLAuthorizationStatusNotDetermined -> NOT_DETERMINED
            kCLAuthorizationStatusRestricted -> RESTRICTED
            kCLAuthorizationStatusDenied -> DENIED
            kCLAuthorizationStatusAuthorizedWhenInUse -> WHEN_IN_USE
            kCLAuthorizationStatusAuthorizedAlways -> ALWAYS
            else -> UNRECOGNISED
        }
    }
}

/**
 * The fix, or `null` when Apple marks its coordinate invalid (a negative horizontal accuracy: "the latitude and longitude
 * are invalid", R-1 section 3.3). Android has no counterpart; the wrapper counts and logs every such drop.
 */
@OptIn(ExperimentalForeignApi::class)
fun CLLocation.toCoreLocationReading(): CoreLocationReading? {
    if (horizontalAccuracy < 0.0) return null
    val (lat, lng) = coordinate.useContents { latitude to longitude }
    val verticalValid = verticalAccuracy > 0.0
    return CoreLocationReading(
        lat = lat,
        lng = lng,
        altitudeMeters = if (verticalValid) ellipsoidalAltitude else null,
        horizontalAccuracyMeters = horizontalAccuracy,
        verticalAccuracyMeters = if (verticalValid) verticalAccuracy else null,
        speedMetersPerSecond = speed.takeIf { it >= 0.0 },
        speedAccuracyMetersPerSecond = speedAccuracy.takeIf { it >= 0.0 },
        courseDegrees = course.takeIf { it >= 0.0 },
        courseAccuracyDegrees = courseAccuracy.takeIf { it >= 0.0 },
        timestampEpochMillis = (timestamp.timeIntervalSince1970 * 1000.0).roundToLong(),
        isSimulatedBySoftware = sourceInformation?.isSimulatedBySoftware,
        seaLevelAltitudeMeters = if (verticalValid) altitude else null,
    )
}
