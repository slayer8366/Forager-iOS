package com.zynergylabs.forager.app.alert

import kotlin.test.Test
import kotlin.test.assertEquals
import platform.UserNotifications.UNNotificationAction
import platform.UserNotifications.UNNotificationCategory
import platform.UserNotifications.UNNotificationPresentationOptionBanner
import platform.UserNotifications.UNNotificationPresentationOptionList
import platform.UserNotifications.UNNotificationPresentationOptionSound

/**
 * The launch, for step 2 (report 1.3, 1.10): Back by's category registered with its two actions; the alerts a closed
 * recording left taken down, but a pending Back by kept (RECORD -327, A: "Keep it (Recommended)"); and the sundown and
 * Back by alerts shown as a banner with sound with Forager in front. Prints STEP2 lines.
 */
class IosStep2LaunchTest {

    @Test
    fun theLaunchRegistersBackBysActionsAndKeepsAPendingBackBy() {
        val center = RecordingNotificationCenter()
        IosAlerts(center).installAtLaunch()
        val category = center.categories.single().single() as UNNotificationCategory
        val actions = category.actions.map { it as UNNotificationAction }
        println("STEP2 launch: category=${category.identifier}, actions=${actions.map { "${it.identifier}:${it.title}:${it.options}" }}, removed delivered=${center.removedDelivered}, pending=${center.removedPending}")
        assertEquals(BACK_BY_CATEGORY_IDENTIFIER, category.identifier)
        assertEquals(listOf(BACK_BY_ACTION_IM_BACK to "I'm back", BACK_BY_ACTION_LATER to "+30 min"), actions.map { it.identifier to it.title })
        assertEquals(listOf(0uL, 0uL), actions.map { it.options }, "neither opens Forager, as Android's")
        assertEquals(listOf(RECORDING_ALERTS_DELIVERED), center.removedDelivered, "every delivered alert of a closed recording")
        assertEquals(listOf(RECORDING_ALERTS_PENDING), center.removedPending, "never the pending Back by")
    }

    @Test
    fun theSundownAndBackByAlertsShowAsABannerWithSoundInFront() {
        val shown = UNNotificationPresentationOptionBanner or UNNotificationPresentationOptionSound or UNNotificationPresentationOptionList
        assertEquals(shown, foregroundPresentationOptions(SUNDOWN_NOTIFICATION_IDENTIFIER))
        assertEquals(shown, foregroundPresentationOptions(BACK_BY_NOTIFICATION_IDENTIFIER))
    }
}
