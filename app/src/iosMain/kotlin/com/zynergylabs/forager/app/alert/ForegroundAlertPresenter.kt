package com.zynergylabs.forager.app.alert

import platform.UserNotifications.UNNotification
import platform.UserNotifications.UNNotificationPresentationOptionBanner
import platform.UserNotifications.UNNotificationPresentationOptionList
import platform.UserNotifications.UNNotificationPresentationOptionSound
import platform.UserNotifications.UNNotificationPresentationOptions
import platform.UserNotifications.UNUserNotificationCenter
import platform.UserNotifications.UNUserNotificationCenterDelegateProtocol
import platform.darwin.NSObject

/**
 * How a notification shows with Forager on screen (the owner, RECORD -317, O2: "Banner + sound (Recommended)"; report
 * `docs/audits/2026-12-05-off-track-alert-ios.md`, section 3): the off-track alert as a banner, with its sound, and kept in
 * the list. Any other identifier gets none, iOS's own default with no delegate.
 */
fun foregroundPresentationOptions(identifier: String): UNNotificationPresentationOptions =
    if (identifier == OFF_TRACK_NOTIFICATION_IDENTIFIER) {
        UNNotificationPresentationOptionBanner or UNNotificationPresentationOptionSound or UNNotificationPresentationOptionList
    } else {
        0uL
    }

/**
 * The notification centre's delegate: answers "will present" with [foregroundPresentationOptions]. Nothing else is
 * implemented, so a tap keeps iOS's default. Installed by [IosAlerts.installAtLaunch]; the centre holds it weakly, so
 * [IosAlerts] keeps it.
 */
class ForegroundAlertPresenter : NSObject(), UNUserNotificationCenterDelegateProtocol {
    override fun userNotificationCenter(
        center: UNUserNotificationCenter,
        willPresentNotification: UNNotification,
        withCompletionHandler: (UNNotificationPresentationOptions) -> Unit,
    ) = withCompletionHandler(foregroundPresentationOptions(willPresentNotification.request.identifier))
}
