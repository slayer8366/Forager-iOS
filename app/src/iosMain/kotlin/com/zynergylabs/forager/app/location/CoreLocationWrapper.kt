package com.zynergylabs.forager.app.location

import kotlinx.cinterop.ObjCSignatureOverride
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import platform.CoreLocation.CLActivityTypeFitness
import platform.CoreLocation.CLLocation
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.CoreLocation.kCLDistanceFilterNone
import platform.CoreLocation.kCLErrorDenied
import platform.CoreLocation.kCLErrorDomain
import platform.CoreLocation.kCLErrorLocationUnknown
import platform.CoreLocation.kCLLocationAccuracyBest
import platform.Foundation.NSError
import platform.darwin.NSObject

/**
 * Core Location as a flow of raw fixes (dispatch 2026-12-03-location-adapter-ios; RECORD -281; design in
 * `docs/audits/2026-12-03-location-adapter-ios.md`, section 2). The shared `LocationTracker`'s adapter builds on this
 * once D's pin arrives.
 *
 * **Each collection** creates one `CLLocationManager` on [mainDispatcher] (the main queue in the app), reads the
 * authorization once, and either emits one [CoreLocationEvent.Denied] and completes, or starts updates with background
 * delivery on and automatic pausing off (R-1 section 4.1). Core Location calls the delegate on the run loop of the thread
 * that made the manager, so every callback is on the main thread too. Cancelling the collection stops updates there.
 * The wrapper never asks for permission (Android's tracker does not either): [requestWhenInUseAuthorization] is for the
 * screen that will.
 *
 * Starting updates with `allowsBackgroundLocationUpdates = true` is fatal without the `location` background mode in the
 * Info.plist (Apple, R-1 section 4.1); `iosApp/project.yml` carries it and app.yml checks the built plist.
 */
class CoreLocationWrapper internal constructor(
    private val managerFactory: () -> CLLocationManager,
    private val mainDispatcher: CoroutineDispatcher,
    /** Off only in the test's control, to show what the hold prevents. */
    private val holdWhileCollecting: Boolean = true,
) {
    constructor() : this({ CLLocationManager() }, Dispatchers.Main)

    val events: Flow<CoreLocationEvent> = callbackFlow {
        val manager = managerFactory()
        val delegate = CoreLocationDelegate(this, manager)
        val atStart = LocationAuthorization.of(manager.authorizationStatus)
        log("collection start: authorization $atStart")
        if (!atStart.allowsUpdates) {
            delegate.deny(atStart)
            awaitClose { log("collection end (denied at start)") }
            return@callbackFlow
        }
        manager.delegate = delegate
        manager.desiredAccuracy = kCLLocationAccuracyBest
        manager.distanceFilter = kCLDistanceFilterNone
        manager.activityType = CLActivityTypeFitness
        manager.allowsBackgroundLocationUpdates = true
        manager.pausesLocationUpdatesAutomatically = false
        if (holdWhileCollecting) held += delegate
        manager.startUpdatingLocation()
        awaitClose {
            manager.stopUpdatingLocation()
            manager.delegate = null
            held -= delegate
            log("collection end: ${delegate.counts()}")
        }
    }.buffer(Channel.UNLIMITED).flowOn(mainDispatcher)

    companion object {
        /**
         * Every live collection's delegate, and through it its manager, flow and collector: a root for Kotlin/Native's
         * garbage collector. Without it a collection whose collector nobody holds (a coroutine suspended on the flow, in a
         * scope nobody keeps) is a cycle with no root once every party is suspended: Core Location holds its delegate
         * weakly and nothing outside Kotlin holds the manager. The first CI run (47239428350, app-bundle) showed exactly
         * that: four fixes, then nothing, with no error, no crash and no end line. Main thread only. Internal so the
         * release test's control can leave an entry in it (the review's S2).
         */
        internal val held = mutableSetOf<CoreLocationDelegate>()

        /** Shows the system's While Using prompt when the status is not determined; the screen's call, not the flow's. */
        fun requestWhenInUseAuthorization(manager: CLLocationManager) = manager.requestWhenInUseAuthorization()

        internal fun log(line: String) = println("CoreLocationWrapper: $line")
    }
}

/**
 * The delegate: turns Core Location's calls into [CoreLocationEvent]s on [scope]. Each `locationManager` overload carries
 * `@ObjCSignatureOverride`, as Kotlin requires where a protocol's methods clash in Kotlin (R-1 section 4.2).
 */
internal class CoreLocationDelegate(
    private val scope: ProducerScope<CoreLocationEvent>,
    /** Held here so the companion's hold on this delegate holds the manager too. */
    @Suppress("unused") private val manager: CLLocationManager,
) : NSObject(), CLLocationManagerDelegateProtocol {
    private var ended = false
    private var fixes = 0
    private var droppedInvalid = 0
    private var locationUnknown = 0

    fun counts() = "fixes $fixes, dropped (negative horizontal accuracy) $droppedInvalid, location-unknown errors $locationUnknown"

    fun deny(authorization: LocationAuthorization) {
        if (ended) return
        ended = true
        scope.trySend(CoreLocationEvent.Denied(authorization))
        scope.channel.close()
    }

    @ObjCSignatureOverride
    override fun locationManager(manager: CLLocationManager, didUpdateLocations: List<*>) {
        if (ended) return
        for (location in didUpdateLocations) {
            val fix = (location as CLLocation).toCoreLocationReading()
            if (fix == null) {
                droppedInvalid++
                CoreLocationWrapper.log("dropped a fix with negative horizontal accuracy (${location.horizontalAccuracy})")
                continue
            }
            fixes++
            scope.trySend(CoreLocationEvent.Fix(fix))
        }
    }

    @ObjCSignatureOverride
    override fun locationManager(manager: CLLocationManager, didFailWithError: NSError) {
        if (ended) return
        val isCoreLocation = didFailWithError.domain == kCLErrorDomain
        when {
            // Transient by Apple's description: Core Location keeps trying. Probe A saw it at start (run 46998655224).
            isCoreLocation && didFailWithError.code == kCLErrorLocationUnknown -> {
                locationUnknown++
                CoreLocationWrapper.log("location unknown (transient), ignored; ${didFailWithError.localizedDescription}")
            }
            isCoreLocation && didFailWithError.code == kCLErrorDenied -> {
                CoreLocationWrapper.log("denied by error: ${didFailWithError.localizedDescription}")
                deny(LocationAuthorization.of(manager.authorizationStatus))
            }
            else -> {
                CoreLocationWrapper.log("failed: ${didFailWithError.domain} ${didFailWithError.code}")
                scope.trySend(
                    CoreLocationEvent.Failed(
                        didFailWithError.domain ?: "",
                        didFailWithError.code,
                        didFailWithError.localizedDescription,
                    ),
                )
            }
        }
    }

    /** Called once when the delegate is set and on every change; only a withdrawal ends the collection. */
    override fun locationManagerDidChangeAuthorization(manager: CLLocationManager) {
        val now = LocationAuthorization.of(manager.authorizationStatus)
        CoreLocationWrapper.log("authorization now $now")
        if (now == LocationAuthorization.DENIED || now == LocationAuthorization.RESTRICTED) deny(now)
    }
}
