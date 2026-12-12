package com.zynergylabs.forager.app.step2

import com.zynergylabs.forager.app.alert.NotificationPermission
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import platform.Foundation.NSCurrentLocaleDidChangeNotification
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSSystemTimeZoneDidChangeNotification
import platform.UIKit.UIApplicationDidBecomeActiveNotification
import platform.UIKit.UIApplicationSignificantTimeChangeNotification

/**
 * The review's S2 and S3: what step 2's screen hears from the iPhone, posted on a centre of the test's own. Back in front,
 * the notification facts are read again; a time zone, locale or significant time change redraws the lines and panel.
 */
class Step2RefreshesTest {

    @Test
    fun backInFrontReadsTheNotificationFactsAgain() = runTest {
        val rig = Step2Rig(backgroundScope, NotificationPermission.DENIED)
        val center = NSNotificationCenter()
        val stop = observeStep2Refreshes(rig.model, center)
        rig.model.panelOpened()
        runCurrent()
        assertEquals(true, rig.model.notificationsOff.value)
        rig.facts.permission = NotificationPermission.ALLOWED
        center.postNotificationName(UIApplicationDidBecomeActiveNotification, null)
        runCurrent()
        assertEquals(false, rig.model.notificationsOff.value, "not read again on coming back to the front")
        stop()
    }

    @Test
    fun theClocksChangesRedraw() = runTest {
        val rig = Step2Rig(backgroundScope)
        val center = NSNotificationCenter()
        val stop = observeStep2Refreshes(rig.model, center)
        val names = listOf(NSSystemTimeZoneDidChangeNotification, NSCurrentLocaleDidChangeNotification, UIApplicationSignificantTimeChangeNotification)
        names.forEachIndexed { i, name ->
            center.postNotificationName(name, null)
            assertEquals(i + 1, rig.model.clockRevision.value, "$name did not redraw")
        }
        stop()
        center.postNotificationName(NSSystemTimeZoneDidChangeNotification, null)
        assertEquals(names.size, rig.model.clockRevision.value, "still listening after stop")
    }
}
