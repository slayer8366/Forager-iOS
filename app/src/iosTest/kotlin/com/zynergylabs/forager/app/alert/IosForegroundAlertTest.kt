package com.zynergylabs.forager.app.alert

import com.zynergylabs.forager.app.domain.Alert
import com.zynergylabs.forager.app.domain.AlertKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import platform.UserNotifications.UNNotificationPresentationOptionBanner
import platform.UserNotifications.UNNotificationPresentationOptionList
import platform.UserNotifications.UNNotificationPresentationOptionSound

/**
 * O2 on the simulator (the owner, RECORD -317: "Banner + sound (Recommended)"; report section 3.2): what the centre's
 * delegate answers with Forager on screen, and that the launch call installs it and clears a left alert. The delegate's
 * own `willPresent` cannot be called here (no centre without an app bundle, no public `UNNotification`).
 */
class IosForegroundAlertTest {

    @Test
    fun theOffTrackAlertShowsAsABannerWithSoundAndStaysInTheListWithForagerOnScreen() {
        val options = foregroundPresentationOptions("forager.off-track")
        println("ALERT foreground: off-track options=$options")
        assertEquals(
            UNNotificationPresentationOptionBanner or UNNotificationPresentationOptionSound or UNNotificationPresentationOptionList,
            options,
            "banner, sound and list, and nothing else",
        )
    }

    @Test
    fun anyOtherNotificationKeepsIosDefaultOfNothing() {
        assertEquals(0uL, foregroundPresentationOptions("something.else"))
    }

    @Test
    fun theLaunchCallInstallsTheAlertsOwnPresenterAndClearsALeftAlert() {
        val center = RecordingNotificationCenter()
        val alerts = IosAlerts(center)
        alerts.installAtLaunch()
        println("ALERT foreground: delegate set=${center.delegates.size}, removed delivered=${center.removedDelivered}")
        assertEquals(1, center.delegates.size, "the delegate set once")
        assertSame(alerts.presenter, center.delegates.single(), "the alerts' own presenter, which they keep")
        assertEquals(listOf(listOf(OFF_TRACK_NOTIFICATION_IDENTIFIER)), center.removedDelivered)
        assertEquals(listOf(listOf(OFF_TRACK_NOTIFICATION_IDENTIFIER)), center.removedPending)
    }

    @Test
    fun aSecondLaunchCallSetsNothingAgainAndLeavesALiveOffTrackAlert() {
        val center = RecordingNotificationCenter()
        val logged = mutableListOf<String>()
        val alerts = IosAlerts(center) { logged += it }
        alerts.installAtLaunch()
        // A recording's live alert, posted after the launch (the walker strayed).
        alerts.delivery.deliver(Alert(kind = AlertKind.OFF_TRACK, overridesSilence = false))
        // SwiftUI rebuilds the view controller, and MainViewController() calls this again (the review's S1).
        alerts.installAtLaunch()
        println("ALERT launch twice: delegates=${center.delegates.size}, removed delivered=${center.removedDelivered}, added=${center.added.size}, log=$logged")
        assertEquals(1, center.delegates.size, "the delegate set once")
        assertEquals(listOf(listOf(OFF_TRACK_NOTIFICATION_IDENTIFIER)), center.removedDelivered, "cleared once, at the first call only")
        assertEquals(listOf(listOf(OFF_TRACK_NOTIFICATION_IDENTIFIER)), center.removedPending)
        assertEquals(1, center.added.size, "the live alert's request stands")
        assertEquals(1, logged.count { it.contains("installAtLaunch called again") }, "the second call says it did nothing: $logged")
    }
}

