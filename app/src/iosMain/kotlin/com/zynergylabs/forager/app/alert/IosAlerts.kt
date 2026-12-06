package com.zynergylabs.forager.app.alert

import com.zynergylabs.forager.app.domain.ComputeReturnToStartUseCase
import com.zynergylabs.forager.app.domain.ReturnWatch
import com.zynergylabs.forager.app.recording.IosRecordingWatches
import platform.Foundation.NSLock

/**
 * K's holder, as Android's `AppContainer` holds the return watch (`AppContainer.kt:465` to `:474`): one [ReturnWatch] for
 * the app, shared by the recording holder ([watches], begun, fed and ended by it) and the screen (`startReturn`,
 * `stopReturn`, `setStartPoint`, `state`). Report `docs/audits/2026-12-05-off-track-alert-ios.md`, 1.3 and 1.6.
 *
 * `isReminderOn` and `wayHomeTrail` keep [ReturnWatch]'s defaults: on (Settings' "Off-track reminder" arrives with step
 * 2, proposal 5.3) and no way-home trail (no way-home watch on iOS; the way back is drawn along the path walked).
 */
class IosAlerts(
    private val center: NotificationCenterPort,
    private val log: (String) -> Unit = { println("IosAlerts: $it") },
) {
    val delivery = IosAlertDelivery(center)
    val returnWatch = ReturnWatch(ComputeReturnToStartUseCase(), delivery)
    val watches = IosRecordingWatches(returnWatch, delivery)

    /** Android cancels a recording's alerts at process start (`ForagerApplication.kt:61`): call once at the app's launch. */
    fun clearLeftAlerts() = delivery.removeRecordingAlerts()

    /** The centre's delegate, kept here because the centre holds it weakly (O2, RECORD -317). */
    val presenter = ForegroundAlertPresenter()

    private val installLock = NSLock()
    private var installed = false

    /**
     * Once per process, at the app's start: the delegate that shows the off-track alert with Forager on screen, and the
     * clear of an alert a closed recording left (report sections 3.2 and 4). Called from `MainViewController()`, which
     * SwiftUI may call again when it rebuilds the view controller; a later call does nothing, so it can neither set the
     * delegate twice nor take down a live off-track alert in the middle of a recording (the review's S1), and says so.
     */
    fun installAtLaunch() {
        installLock.lock()
        val first = try {
            !installed.also { installed = true }
        } finally {
            installLock.unlock()
        }
        if (!first) {
            log("installAtLaunch called again; the delegate and the launch clear were done at the first call, nothing done.")
            return
        }
        center.setDelegate(presenter)
        clearLeftAlerts()
    }

    /** The prompt and the facts for W7, for the screen (RECORD -313, U6). */
    val authorization: NotificationAuthorization = CenterNotificationAuthorization(center)

    companion object {
        /** The app's one instance, on the system's notification centre. */
        val shared: IosAlerts by lazy { IosAlerts(SystemNotificationCenter) }
    }
}
