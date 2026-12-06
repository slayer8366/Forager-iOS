package com.zynergylabs.forager.app.alert

import platform.Foundation.NSError
import platform.Foundation.NSLock
import platform.UserNotifications.UNAuthorizationOptions
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSettings
import platform.UserNotifications.UNUserNotificationCenterDelegateProtocol

/** A [NotificationCenterPort] that records what it is asked, for the tests; every add succeeds. */
class RecordingNotificationCenter : NotificationCenterPort {
    private val lock = NSLock()

    private fun <T> synchronized(lock: NSLock, block: () -> T): T {
        lock.lock()
        try {
            return block()
        } finally {
            lock.unlock()
        }
    }

    private val _added = mutableListOf<UNNotificationRequest>()
    private val _removedDelivered = mutableListOf<List<String>>()
    private val _removedPending = mutableListOf<List<String>>()
    private val _delegates = mutableListOf<UNUserNotificationCenterDelegateProtocol>()
    @kotlin.concurrent.Volatile var authorizationOptionsAsked: UNAuthorizationOptions? = null

    val added: List<UNNotificationRequest> get() = synchronized(lock) { _added.toList() }
    val removedDelivered: List<List<String>> get() = synchronized(lock) { _removedDelivered.toList() }
    val removedPending: List<List<String>> get() = synchronized(lock) { _removedPending.toList() }
    val delegates: List<UNUserNotificationCenterDelegateProtocol> get() = synchronized(lock) { _delegates.toList() }

    override fun add(request: UNNotificationRequest, completion: (NSError?) -> Unit) {
        synchronized(lock) { _added += request }
        completion(null)
    }

    override fun removeDelivered(identifiers: List<String>) = synchronized(lock) { _removedDelivered += identifiers; Unit }

    override fun removePending(identifiers: List<String>) = synchronized(lock) { _removedPending += identifiers; Unit }

    override fun settings(completion: (UNNotificationSettings?) -> Unit) = completion(null)

    override fun requestAuthorization(options: UNAuthorizationOptions, completion: (Boolean, NSError?) -> Unit) {
        authorizationOptionsAsked = options
        completion(true, null)
    }

    override fun setDelegate(delegate: UNUserNotificationCenterDelegateProtocol) = synchronized(lock) { _delegates += delegate; Unit }
}
