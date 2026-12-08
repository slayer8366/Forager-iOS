package com.zynergylabs.forager.app.journal

import platform.Foundation.NSNotificationCenter
import platform.UIKit.UIApplicationDidEnterBackgroundNotification
import platform.UIKit.UIApplicationWillResignActiveNotification
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The review's S6 on the simulator: the Journal writes its pending deletes when the app goes to the background (Android
 * writes its pending one when its screen is cleared), and not when it only resigns active (a notification banner, Control
 * Centre, an incoming call), when Undo is still within reach. Driven by posting the system's own notifications.
 */
class JournalLifecycleTest {
    @Test
    fun goingToTheBackgroundLeavesOnceAndResigningActiveDoesNot() {
        var left = 0
        val watch = JournalLeaveWatch.start { left++ }
        try {
            NSNotificationCenter.defaultCenter.postNotificationName(UIApplicationWillResignActiveNotification, null)
            assertEquals(0, left, "resigning active wrote the pending deletes")
            NSNotificationCenter.defaultCenter.postNotificationName(UIApplicationDidEnterBackgroundNotification, null)
            assertEquals(1, left)
        } finally {
            watch.stop()
        }
        NSNotificationCenter.defaultCenter.postNotificationName(UIApplicationDidEnterBackgroundNotification, null)
        assertEquals(1, left, "a stopped watch still acted")
    }
}
