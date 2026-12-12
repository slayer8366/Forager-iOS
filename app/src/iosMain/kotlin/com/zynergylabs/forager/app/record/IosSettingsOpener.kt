package com.zynergylabs.forager.app.record

import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenNotificationSettingsURLString
import platform.UIKit.UIApplicationOpenSettingsURLString

/** Forager's own page in Settings (W1), and its notification page (W7's button; iOS 16, the deployment floor). */
object IosSettingsOpener : SettingsOpener {
    override fun openAppSettings() = open(UIApplicationOpenSettingsURLString)

    override fun openNotificationSettings() = open(UIApplicationOpenNotificationSettingsURLString)

    private fun open(url: String) {
        val target = NSURL.URLWithString(url) ?: return
        UIApplication.sharedApplication.openURL(target, options = emptyMap<Any?, Any>(), completionHandler = null)
    }
}
