package com.zynergylabs.forager.app.alert

import com.zynergylabs.forager.app.domain.Alert
import com.zynergylabs.forager.app.domain.AlertKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNAuthorizationStatusAuthorized
import platform.UserNotifications.UNAuthorizationStatusDenied
import platform.UserNotifications.UNAuthorizationStatusEphemeral
import platform.UserNotifications.UNAuthorizationStatusNotDetermined
import platform.UserNotifications.UNAuthorizationStatusProvisional
import platform.UserNotifications.UNNotificationSettingDisabled
import platform.UserNotifications.UNNotificationSettingEnabled
import platform.UserNotifications.UNNotificationSettingNotSupported

/**
 * The facts for W7 and the prompt (report `docs/audits/2026-12-05-off-track-alert-ios.md`, 1.7; RECORD -313, U6), and the
 * delivery's refusal of what is not built (1.5, O1). On the simulator.
 */
class IosNotificationFactsTest {

    @Test
    fun eachAuthorizationStatusMapsToItsPermissionAndOnlyDeniedIsNotificationsOff() {
        val cases = mapOf(
            UNAuthorizationStatusNotDetermined to NotificationPermission.NOT_ASKED,
            UNAuthorizationStatusDenied to NotificationPermission.DENIED,
            UNAuthorizationStatusAuthorized to NotificationPermission.ALLOWED,
            UNAuthorizationStatusProvisional to NotificationPermission.PROVISIONAL,
            UNAuthorizationStatusEphemeral to NotificationPermission.EPHEMERAL,
            99L to NotificationPermission.UNKNOWN,
        )
        for ((status, expected) in cases) {
            val permission = notificationPermissionOf(status)
            assertEquals(expected, permission, "status $status")
            val facts = NotificationFacts(permission, NotificationSettingState.ENABLED, NotificationSettingState.ENABLED, NotificationSettingState.ENABLED)
            assertEquals(expected == NotificationPermission.DENIED, facts.notificationsOff, "notificationsOff for $expected")
        }
        println("ALERT facts: ${cases.mapValues { notificationPermissionOf(it.key) }}")
    }

    @Test
    fun eachNotificationSettingMapsToItsState() {
        assertEquals(NotificationSettingState.ENABLED, notificationSettingOf(UNNotificationSettingEnabled))
        assertEquals(NotificationSettingState.DISABLED, notificationSettingOf(UNNotificationSettingDisabled))
        assertEquals(NotificationSettingState.NOT_SUPPORTED, notificationSettingOf(UNNotificationSettingNotSupported))
        assertEquals(NotificationSettingState.UNKNOWN, notificationSettingOf(99L))
    }

    @Test
    fun thePromptAsksForAlertsAndSoundOnlyAndNoSettingsReadsAsNull() = runTest {
        val center = RecordingNotificationCenter()
        val authorization: NotificationAuthorization = CenterNotificationAuthorization(center)
        assertTrue(authorization.request())
        assertEquals(UNAuthorizationOptionAlert or UNAuthorizationOptionSound, center.authorizationOptionsAsked)
        assertNull(authorization.current(), "no settings from the centre: said as null, not guessed")
    }

    @Test
    fun eachKindNotBuiltOnIosPostsNothingAndIsLoggedAsNotBuilt() {
        val center = RecordingNotificationCenter()
        val logged = mutableListOf<String>()
        val delivery = IosAlertDelivery(center) { logged += it }
        val unbuilt = listOf(AlertKind.HEADS_UP, AlertKind.LEAVE_BY, AlertKind.SUNSET, AlertKind.BACK_BY)
        unbuilt.forEach { delivery.deliver(Alert(kind = it, overridesSilence = true)) }
        println("ALERT not built: $logged")
        assertEquals(0, center.added.size)
        assertEquals(unbuilt.size, logged.size)
        unbuilt.zip(logged).forEach { (kind, line) ->
            assertTrue(line.contains("the $kind alert is not built on iOS"), "logged as not built: $line")
        }
    }

    @Test
    fun anOffTrackAlertAskingToOverrideSilenceIsRefusedAsSuchAndNotCalledNotBuilt() {
        val center = RecordingNotificationCenter()
        val logged = mutableListOf<String>()
        val delivery = IosAlertDelivery(center) { logged += it }
        delivery.deliver(Alert(kind = AlertKind.OFF_TRACK, overridesSilence = true))
        println("ALERT off-track overriding silence: $logged")
        assertEquals(0, center.added.size, "nothing posted")
        assertEquals(1, logged.size)
        assertTrue(logged.single().contains("off-track alert asked to override silence"), "its own words: ${logged.single()}")
        assertTrue(!logged.single().contains("not built"), "the off-track kind is built; only the override is refused")
    }
}
