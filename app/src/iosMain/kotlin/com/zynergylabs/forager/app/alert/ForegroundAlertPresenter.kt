package com.zynergylabs.forager.app.alert

import platform.UserNotifications.UNNotification
import platform.UserNotifications.UNNotificationPresentationOptionBanner
import platform.UserNotifications.UNNotificationPresentationOptionList
import platform.UserNotifications.UNNotificationPresentationOptionSound
import platform.UserNotifications.UNNotificationPresentationOptions
import platform.UserNotifications.UNNotificationResponse
import platform.UserNotifications.UNUserNotificationCenter
import platform.UserNotifications.UNUserNotificationCenterDelegateProtocol
import platform.darwin.NSObject

/**
 * How a notification shows with Forager on screen (the owner, RECORD -317, O2: "Banner + sound (Recommended)"; report
 * `docs/audits/2026-12-05-off-track-alert-ios.md`, section 3): the off-track alert as a banner, with its sound, and kept in
 * the list. Any other identifier gets none, iOS's own default with no delegate.
 */
fun foregroundPresentationOptions(identifier: String): UNNotificationPresentationOptions =
    if (identifier in SHOWN_IN_FRONT) {
        UNNotificationPresentationOptionBanner or UNNotificationPresentationOptionSound or UNNotificationPresentationOptionList
    } else {
        0uL
    }

/**
 * Step 2 (RECORD -326): the sundown and Back by alerts too, as the designer's proposal sets them beside off-track's ruled
 * banner and sound (`docs/design/2026-12-05-ios-step2-sundown-backby.md` on `design-s2`, 3.6: "Banner and sound, as ruled
 * for off-track (-317)").
 */
private val SHOWN_IN_FRONT = setOf(OFF_TRACK_NOTIFICATION_IDENTIFIER, SUNDOWN_NOTIFICATION_IDENTIFIER, BACK_BY_NOTIFICATION_IDENTIFIER)

/**
 * The notification centre's delegate: answers "will present" with [foregroundPresentationOptions], and hands every
 * response (a tap, or Back by's actions) to [onResponse] with the action's identifier, the request's, and what a Back by
 * request carries. Installed by [IosAlerts.installAtLaunch]; the centre holds it weakly, so [IosAlerts] keeps it.
 */
class ForegroundAlertPresenter(
    private val onResponse: (action: String, identifier: String, trackId: String?, atEpochMillis: Long?) -> Unit = { _, _, _, _ -> },
) : NSObject(), UNUserNotificationCenterDelegateProtocol {
    override fun userNotificationCenter(
        center: UNUserNotificationCenter,
        willPresentNotification: UNNotification,
        withCompletionHandler: (UNNotificationPresentationOptions) -> Unit,
    ) = withCompletionHandler(foregroundPresentationOptions(willPresentNotification.request.identifier))

    override fun userNotificationCenter(
        center: UNUserNotificationCenter,
        didReceiveNotificationResponse: UNNotificationResponse,
        withCompletionHandler: () -> Unit,
    ) {
        try {
            val request = didReceiveNotificationResponse.notification.request
            val info = request.content.userInfo
            onResponse(
                didReceiveNotificationResponse.actionIdentifier,
                request.identifier,
                info[BACK_BY_USER_INFO_TRACK_ID] as? String,
                (info[BACK_BY_USER_INFO_AT] as? String)?.toLongOrNull(),
            )
        } finally {
            withCompletionHandler()
        }
    }
}
