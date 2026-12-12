package com.zynergylabs.forager.app.record

import com.zynergylabs.forager.app.location.LocationAuthorization
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import platform.CoreLocation.CLAccuracyAuthorization
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.darwin.NSObject

/**
 * Core Location's answer to "may Forager record?", in [LocationState]'s terms (report section 3), and the two prompts the
 * record screen may raise: While Using at the first Record, and the one-time precise prompt (RECORD -305 answer 5) whose
 * reason line is the Info.plist's value for the purpose key. Everything runs on the main thread, where the manager was
 * made, as Core Location wants. The app never asks for Always ("Nothing extra", RECORD -245).
 */
class CoreLocationAccess internal constructor(private val manager: CLLocationManager) : LocationAccess {
    constructor() : this(CLLocationManager())

    override fun state(): LocationState {
        if (!CLLocationManager.locationServicesEnabled()) return LocationState.SERVICES_OFF
        return when (LocationAuthorization.of(manager.authorizationStatus)) {
            LocationAuthorization.NOT_DETERMINED -> LocationState.NOT_DETERMINED
            LocationAuthorization.RESTRICTED -> LocationState.RESTRICTED
            LocationAuthorization.DENIED, LocationAuthorization.UNRECOGNISED -> LocationState.DENIED
            LocationAuthorization.WHEN_IN_USE, LocationAuthorization.ALWAYS ->
                if (manager.accuracyAuthorization == CLAccuracyAuthorization.CLAccuracyAuthorizationReducedAccuracy) LocationState.ALLOWED_REDUCED
                else LocationState.ALLOWED_PRECISE
        }
    }

    override suspend fun requestWhenInUse(): LocationState = withContext(Dispatchers.Main) {
        if (state() != LocationState.NOT_DETERMINED) return@withContext state()
        suspendCancellableCoroutine { continuation ->
            val waiter = AnswerWaiter { answered ->
                if (continuation.isActive) continuation.resume(answered)
            }
            waiting = waiter
            manager.delegate = waiter
            continuation.invokeOnCancellation { waiting = null }
            manager.requestWhenInUseAuthorization()
        }.also {
            manager.delegate = null
            waiting = null
        }
        state()
    }

    override suspend fun requestPreciseOnce(purposeKey: String): Boolean = withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { continuation ->
            manager.requestTemporaryFullAccuracyAuthorizationWithPurposeKey(purposeKey) { error ->
                if (error != null) println("CoreLocationAccess: the precise prompt failed: ${error.localizedDescription}")
                if (continuation.isActive) continuation.resume(Unit)
            }
        }
        manager.accuracyAuthorization != CLAccuracyAuthorization.CLAccuracyAuthorizationReducedAccuracy
    }

    /** Held while a prompt is up: Core Location holds its delegate weakly. */
    private var waiting: AnswerWaiter? = null

    /** Called by Core Location when the delegate is set and on every change; answers on the first status that is not "not determined". */
    private class AnswerWaiter(private val onAnswer: (Boolean) -> Unit) : NSObject(), CLLocationManagerDelegateProtocol {
        override fun locationManagerDidChangeAuthorization(manager: CLLocationManager) {
            if (LocationAuthorization.of(manager.authorizationStatus) != LocationAuthorization.NOT_DETERMINED) onAnswer(true)
        }
    }
}
