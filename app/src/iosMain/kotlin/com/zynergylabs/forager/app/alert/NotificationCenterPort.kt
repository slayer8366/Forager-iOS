package com.zynergylabs.forager.app.alert

import platform.Foundation.NSError
import platform.UserNotifications.UNAuthorizationOptions
import platform.UserNotifications.UNNotificationCategory
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSettings
import platform.UserNotifications.UNUserNotificationCenter
import platform.UserNotifications.UNUserNotificationCenterDelegateProtocol

/**
 * The seven calls K makes to `UNUserNotificationCenter` (dispatch 2026-12-05-off-track-alert-ios; report
 * `docs/audits/2026-12-05-off-track-alert-ios.md`, 1.3). An owned seam, as Forager wraps every platform integration: the
 * centre cannot be reached from Kotlin/Native's test executable on the simulator, which has no app bundle, so the tests
 * hand [IosAlertDelivery] a recording port and read back the real requests it builds.
 */
interface NotificationCenterPort {
    fun add(request: UNNotificationRequest, completion: (NSError?) -> Unit)
    fun removeDelivered(identifiers: List<String>)
    fun removePending(identifiers: List<String>)
    fun settings(completion: (UNNotificationSettings?) -> Unit)
    fun requestAuthorization(options: UNAuthorizationOptions, completion: (Boolean, NSError?) -> Unit)

    /** The centre's delegate (O2, RECORD -317). The centre holds it weakly; the caller keeps it. */
    fun setDelegate(delegate: UNUserNotificationCenterDelegateProtocol)

    /** The categories, with their actions, that requests may name (step 2: Back by's, RECORD -321 Q9). */
    fun setCategories(categories: Set<UNNotificationCategory>)
}

/** The app's centre. Not run by any test (report, 1.8): only an app bundle has one. */
object SystemNotificationCenter : NotificationCenterPort {
    private val center: UNUserNotificationCenter get() = UNUserNotificationCenter.currentNotificationCenter()

    override fun add(request: UNNotificationRequest, completion: (NSError?) -> Unit) =
        center.addNotificationRequest(request) { error -> completion(error) }

    override fun removeDelivered(identifiers: List<String>) = center.removeDeliveredNotificationsWithIdentifiers(identifiers)

    override fun removePending(identifiers: List<String>) = center.removePendingNotificationRequestsWithIdentifiers(identifiers)

    override fun settings(completion: (UNNotificationSettings?) -> Unit) =
        center.getNotificationSettingsWithCompletionHandler { settings -> completion(settings) }

    override fun requestAuthorization(options: UNAuthorizationOptions, completion: (Boolean, NSError?) -> Unit) =
        center.requestAuthorizationWithOptions(options) { granted, error -> completion(granted, error) }

    override fun setDelegate(delegate: UNUserNotificationCenterDelegateProtocol) {
        center.delegate = delegate
    }

    override fun setCategories(categories: Set<UNNotificationCategory>) = center.setNotificationCategories(categories)
}
