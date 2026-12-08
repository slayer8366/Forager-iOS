package com.zynergylabs.forager.app.frame

import platform.Foundation.NSFileManager
import platform.Foundation.NSURL
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIViewController
import platform.UIKit.popoverPresentationController

/**
 * The share seam on iOS (part 2's pre-build 1.5): iOS's share sheet (`UIActivityViewController`) for one file, its one
 * item the file's URL. [present] shows it and reports back; it is injected so a test can check the items and the answers
 * without showing anything. [onPresented] is the UI tests' hook (the share sheet is on screen).
 */
class IosFrameShare internal constructor(
    private val fileExists: (String) -> Boolean,
    private val present: (items: List<Any?>, done: (completed: Boolean, error: Boolean) -> Unit) -> Boolean,
) : FrameShare {
    constructor() : this({ NSFileManager.defaultManager.fileExistsAtPath(it) }, ::presentFromTop)

    override fun shareFile(path: String, onFinished: (FrameShareResult) -> Unit) {
        if (!fileExists(path)) {
            onFinished(FrameShareResult.FAILED)
            return
        }
        var told = false
        fun tell(result: FrameShareResult) {
            if (told) return
            told = true
            onFinished(result)
        }
        val shown = present(listOf(NSURL.fileURLWithPath(path))) { completed, error ->
            tell(
                when {
                    error -> FrameShareResult.FAILED
                    completed -> FrameShareResult.SHARED
                    else -> FrameShareResult.CANCELLED
                },
            )
        }
        if (!shown) tell(FrameShareResult.FAILED)
    }

    internal companion object {
        /** The UI tests' hook: called once the share sheet is on screen. */
        var onPresented: (() -> Unit)? = null

        /** From the key window's top view controller; false when there is none to present from. */
        @Suppress("DEPRECATION")
        fun presentFromTop(items: List<Any?>, done: (Boolean, Boolean) -> Unit): Boolean {
            var top: UIViewController = UIApplication.sharedApplication.keyWindow?.rootViewController ?: return false
            while (true) top = top.presentedViewController ?: break
            val sheet = UIActivityViewController(items, null)
            sheet.completionWithItemsHandler = { _, completed, _, error -> done(completed, error != null) }
            // An iPad presents it as a popover and fails without a source; an iPhone ignores this.
            sheet.popoverPresentationController?.sourceView = top.view
            top.presentViewController(sheet, animated = true) { onPresented?.invoke() }
            return true
        }
    }
}
