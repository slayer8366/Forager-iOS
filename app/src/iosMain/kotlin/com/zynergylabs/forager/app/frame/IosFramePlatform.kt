package com.zynergylabs.forager.app.frame

import com.zynergylabs.forager.app.domain.LocationFix
import com.zynergylabs.forager.app.location.IosLocationTracker
import kotlinx.cinterop.useContents
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import platform.CoreLocation.CLAuthorizationStatus
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedAlways
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedWhenInUse
import platform.CoreLocation.kCLAuthorizationStatusDenied
import platform.CoreLocation.kCLAuthorizationStatusNotDetermined
import platform.CoreLocation.kCLAuthorizationStatusRestricted
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationDidEnterBackgroundNotification
import platform.UIKit.UIApplicationState
import platform.UIKit.UIApplicationWillEnterForegroundNotification
import platform.UIKit.UIInterfaceOrientationLandscapeLeft
import platform.UIKit.UIInterfaceOrientationLandscapeRight
import platform.UIKit.UIWindowScene
import platform.darwin.NSObject

/**
 * The frame's platform on iOS: location authorization from one `CLLocationManager` kept for the process (its delegate
 * tells of every change, so the dot starts as soon as location is allowed), and the frame's own fixes from
 * [IosLocationTracker], collected only while the app is in front and location is allowed. The tracker keeps fixes coming
 * in the background (for recording), so stopping it when the app leaves the front is this class's job: the map's dot
 * costs no battery behind the lock screen (field rule 7). Main thread only.
 */
class IosFramePlatform : FramePlatform {
    private val manager = CLLocationManager()
    private val status = MutableStateFlow(statusOf(manager.authorizationStatus))
    private val delegate = AuthorizationDelegate { status.value = statusOf(it) }

    init {
        manager.delegate = delegate
    }

    override val locationStatus: StateFlow<FrameLocationStatus> = status.asStateFlow()

    override fun requestLocation() {
        if (status.value == FrameLocationStatus.NOT_DETERMINED) manager.requestWhenInUseAuthorization()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun foregroundFixes(): Flow<LocationFix> =
        combine(inFront(), status) { front, s -> front && s == FrameLocationStatus.ALLOWED }
            .distinctUntilChanged()
            .flatMapLatest { collect -> if (collect) IosLocationTracker().fixes else emptyFlow() }

    /**
     * The window scene's interface orientation: in landscape right the phone's top, and its Dynamic Island, is on the
     * screen's left; in landscape left, on the right; null otherwise.
     */
    override fun islandOnLeft(): Boolean? {
        val scene = UIApplication.sharedApplication.connectedScenes.firstOrNull { it is UIWindowScene } as? UIWindowScene
            ?: return null
        return when (scene.interfaceOrientation) {
            UIInterfaceOrientationLandscapeRight -> true
            UIInterfaceOrientationLandscapeLeft -> false
            else -> null
        }
    }

    override val seaLevel: com.zynergylabs.forager.app.domain.SeaLevelConverter
        get() = com.zynergylabs.forager.app.location.IosSeaLevelConverter

    override val distanceUnit: com.zynergylabs.forager.app.journal.DistanceUnit
        get() = com.zynergylabs.forager.app.journal.IosJournalTexts().unit

    @OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)
    override fun safeTopPt(): Float? =
        UIApplication.sharedApplication.keyWindow?.safeAreaInsets?.useContents { top.toFloat() }

    /** Whether the app is in front: from its state now, then the background and foreground notifications. */
    private fun inFront(): Flow<Boolean> = callbackFlow {
        trySend(UIApplication.sharedApplication.applicationState != UIApplicationState.UIApplicationStateBackground)
        val center = NSNotificationCenter.defaultCenter
        val back = center.addObserverForName(UIApplicationDidEnterBackgroundNotification, null, NSOperationQueue.mainQueue) { _ -> trySend(false) }
        val front = center.addObserverForName(UIApplicationWillEnterForegroundNotification, null, NSOperationQueue.mainQueue) { _ -> trySend(true) }
        awaitClose {
            center.removeObserver(back)
            center.removeObserver(front)
        }
    }

    private class AuthorizationDelegate(val onChange: (CLAuthorizationStatus) -> Unit) : NSObject(), CLLocationManagerDelegateProtocol {
        override fun locationManagerDidChangeAuthorization(manager: CLLocationManager) = onChange(manager.authorizationStatus)
    }

    private companion object {
        fun statusOf(s: CLAuthorizationStatus): FrameLocationStatus = when (s) {
            kCLAuthorizationStatusAuthorizedWhenInUse, kCLAuthorizationStatusAuthorizedAlways -> FrameLocationStatus.ALLOWED
            kCLAuthorizationStatusDenied -> FrameLocationStatus.DENIED
            kCLAuthorizationStatusRestricted -> FrameLocationStatus.RESTRICTED
            kCLAuthorizationStatusNotDetermined -> FrameLocationStatus.NOT_DETERMINED
            else -> FrameLocationStatus.DENIED
        }
    }
}
