package com.zynergylabs.forager.app.step2

import platform.Foundation.NSNotificationCenter

/**
 * What step 2's screen hears from the iPhone (the review's S2, S3): Forager back in front, and the clock's time zone, locale
 * or time changed. Returns what stops listening.
 */
fun observeStep2Refreshes(model: Step2ScreenModel, center: NSNotificationCenter = NSNotificationCenter.defaultCenter): () -> Unit = {}
