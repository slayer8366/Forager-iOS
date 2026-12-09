package com.zynergylabs.forager.app.location

import com.zynergylabs.forager.app.domain.LocationFix
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import platform.CoreLocation.CLLocation
import platform.CoreLocation.CLLocationManager
import platform.Foundation.NSDate
import platform.Foundation.timeIntervalSince1970
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationState

/** The launch argument that starts [LocationRun] (`simctl launch ... <bundle id> g-location`). */
const val G_LOCATION_ARGUMENT = "g-location"

/**
 * The simulator's evidence harness for the wrapper (dispatch 2026-12-03-location-adapter-ios; app.yml's G steps): with
 * [G_LOCATION_ARGUMENT], one [CoreLocationWrapper] collection for the life of the process, one stdout line per event.
 * Without the argument nothing here runs and no location manager exists. Tab-separated, so app.yml's checks read columns:
 *
 * `G: fix <n> <app state> <received ms> <timestamp ms> <lat> <lng> <h acc> <v acc> <altitude> <speed> <speed acc>
 * <course> <course acc> <simulated>`, `G: denied <authorization>`, `G: failed <domain> <code> <description>`,
 * `G: completed`, and every 15 s `G: alive <fixes so far> <app state>` (so a silence in fixes can be told from a dead
 * process), each followed by a [heightsLine]. Absent values print as `null`. The scope is deliberately not kept anywhere,
 * as a collector's might not be: the wrapper itself must keep a live collection from Kotlin/Native's garbage collector
 * (CoreLocationWrapper.held).
 *
 * Beside it, a second collection, of the shared `LocationTracker` ([IosLocationTracker], its own manager): `G: update <m>
 * <app state> <received ms> <timestamp ms> <lat> <lng> <accuracy> <altitude> <speed> <speed acc> <provider>`,
 * `G: tracker denied`, `G: tracker completed`; and, for each reading the tracker's own manager delivers, just before the
 * tracker turns it into an update, `G: traw <k> <timestamp ms>` (RECORD -352): each manager is handed its own first fix,
 * so the tracker's updates are matched against these, not against the wrapper's fixes. The tracker is built as its public
 * constructor builds it, `IosLocationTracker(CoreLocationWrapper().events)`, with the print added.
 */
object LocationRun {
    fun start() {
        println("G: launched with $G_LOCATION_ARGUMENT")
        var n = 0
        val latest = CLLocationManager()
        MainScope().launch {
            while (true) {
                delay(15_000)
                println("G: alive $n ${stateName(UIApplication.sharedApplication.applicationState)}")
                println(heightsLine(latest.location))
            }
        }
        var m = 0
        var k = 0
        val trackerReadings = CoreLocationWrapper().events.onEach { event ->
            if (event is CoreLocationEvent.Fix) println("G: traw\t${++k}\t${event.fix.timestampEpochMillis}")
        }
        MainScope().launch {
            IosLocationTracker(trackerReadings).fixes
                .onCompletion { cause -> println("G: tracker completed${if (cause != null) " ($cause)" else ""}") }
                .collect { fix ->
                    when (fix) {
                        is LocationFix.Update -> println(updateLine(++m, fix))
                        LocationFix.PermissionDenied -> println("G: tracker denied")
                    }
                }
        }
        MainScope().launch {
            CoreLocationWrapper().events
                .onCompletion { cause -> println("G: completed${if (cause != null) " ($cause)" else ""}") }
                .collect { event ->
                    when (event) {
                        is CoreLocationEvent.Fix -> println(fixLine(++n, event.fix))
                        is CoreLocationEvent.Denied -> println("G: denied ${event.authorization}")
                        is CoreLocationEvent.Failed -> println("G: failed ${event.domain} ${event.code} ${event.description}")
                    }
                }
        }
    }

    internal fun fixLine(n: Int, f: CoreLocationReading): String = listOf(
        "G: fix", n, stateName(UIApplication.sharedApplication.applicationState),
        (NSDate().timeIntervalSince1970 * 1000.0).toLong(), f.timestampEpochMillis, f.lat, f.lng,
        f.horizontalAccuracyMeters, f.verticalAccuracyMeters, f.altitudeMeters, f.speedMetersPerSecond,
        f.speedAccuracyMetersPerSecond, f.courseDegrees, f.courseAccuracyDegrees, f.isSimulatedBySoftware,
    ).joinToString("\t")

    private fun updateLine(m: Int, u: LocationFix.Update): String = listOf(
        "G: update", m, stateName(UIApplication.sharedApplication.applicationState),
        (NSDate().timeIntervalSince1970 * 1000.0).toLong(), u.timestampEpochMillis, u.lat, u.lng, u.accuracyMeters,
        u.altitude, u.speedMetersPerSecond, u.speedAccuracyMetersPerSecond, u.provider,
    ).joinToString("\t")

    /**
     * The process's latest fix as Core Location gives it, before any validity rule (the ellipsoid-height pre-build, section
     * 3): `G: heights <altitude> <ellipsoidalAltitude> <verticalAccuracy>`, or `G: heights none`. Printed, not gated.
     */
    internal fun heightsLine(location: CLLocation?): String =
        if (location == null) "G: heights none"
        else listOf("G: heights", location.altitude, location.ellipsoidalAltitude, location.verticalAccuracy).joinToString(" ")

    internal fun stateName(state: UIApplicationState): String = when (state) {
        UIApplicationState.UIApplicationStateActive -> "active"
        UIApplicationState.UIApplicationStateInactive -> "inactive"
        UIApplicationState.UIApplicationStateBackground -> "background"
    }
}
