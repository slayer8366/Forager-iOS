package com.zynergylabs.forager.app.step2

import platform.Foundation.NSCurrentLocaleDidChangeNotification
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSSystemTimeZoneDidChangeNotification
import platform.UIKit.UIApplicationDidBecomeActiveNotification
import platform.UIKit.UIApplicationSignificantTimeChangeNotification

/**
 * What step 2's screen hears from the iPhone (the review's S2, S3): Forager back in front reads the notification facts
 * again (N3 after a trip to Settings, the panel open or closed), and a time zone, locale or significant time change redraws
 * the lines and the panel. The blocks run on the posting thread, the main one for these. Returns what stops listening.
 */
fun observeStep2Refreshes(model: Step2ScreenModel, center: NSNotificationCenter = NSNotificationCenter.defaultCenter): () -> Unit {
    fun listen(name: String?, block: () -> Unit) = center.addObserverForName(name, `object` = null, queue = null) { _ -> block() }
    val observers = listOf(
        listen(UIApplicationDidBecomeActiveNotification) { model.appBecameActive() },
        listen(NSSystemTimeZoneDidChangeNotification) { model.clockChanged() },
        listen(NSCurrentLocaleDidChangeNotification) { model.clockChanged() },
        listen(UIApplicationSignificantTimeChangeNotification) { model.clockChanged() },
    )
    return { observers.forEach { center.removeObserver(it) } }
}
