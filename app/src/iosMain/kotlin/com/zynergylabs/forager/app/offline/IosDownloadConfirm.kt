package com.zynergylabs.forager.app.offline

import platform.UIKit.UIAlertAction
import platform.UIKit.UIAlertActionStyleCancel
import platform.UIKit.UIAlertActionStyleDefault
import platform.UIKit.UIAlertController
import platform.UIKit.UIAlertControllerStyleAlert
import platform.UIKit.UIApplication
import platform.UIKit.UIViewController

/** Asks before a download starts (Android's "Download this area?", `AvailabilityOfflineMapsUi.kt:276-294`). */
fun interface DownloadConfirm {
    fun ask(title: String, body: String, onDownload: () -> Unit)
}

/**
 * The confirmation as iPhone's own alert (-245 "Android's, iPhone rules"; the rename prompt's pattern): [title], [body],
 * "Cancel" and "Download" (the preferred action), from the key window's top view controller.
 */
object IosDownloadConfirm : DownloadConfirm {
    @Suppress("DEPRECATION")
    override fun ask(title: String, body: String, onDownload: () -> Unit) {
        var top: UIViewController = UIApplication.sharedApplication.keyWindow?.rootViewController ?: run {
            println("OFFLINE MAPS: no view controller to present the download confirmation from")
            return
        }
        while (true) top = top.presentedViewController ?: break
        val alert = UIAlertController.alertControllerWithTitle(title, body, UIAlertControllerStyleAlert)
        alert.addAction(UIAlertAction.actionWithTitle(CONFIRM_CANCEL, UIAlertActionStyleCancel, null))
        val download = UIAlertAction.actionWithTitle(CONFIRM_DOWNLOAD, UIAlertActionStyleDefault) { _ -> onDownload() }
        alert.addAction(download)
        alert.preferredAction = download
        top.presentViewController(alert, animated = true, completion = null)
    }
}
