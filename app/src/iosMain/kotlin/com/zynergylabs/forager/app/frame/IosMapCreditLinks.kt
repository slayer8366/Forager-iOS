package com.zynergylabs.forager.app.frame

import platform.Foundation.NSURL
import platform.UIKit.UIApplication

/** The phone's browser takes the page: UIApplication's open, as the app opens Settings (IosSettingsOpener). */
actual fun openMapCreditLink(url: String) {
    val target = NSURL.URLWithString(url) ?: return
    UIApplication.sharedApplication.openURL(target, options = emptyMap<Any?, Any>(), completionHandler = null)
}
