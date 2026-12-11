package com.zynergylabs.forager.app.record

import com.zynergylabs.forager.app.alert.NotificationAuthorization
import com.zynergylabs.forager.app.alert.NotificationFacts
import com.zynergylabs.forager.app.alert.NotificationPermission
import com.zynergylabs.forager.app.alert.NotificationSettingState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

/** The screen's reading of K's notification facts (RECORD -313 U6, -325): W7 only for "off", no prompt or W7 for unknown. */
class AlertsNotificationAccessTest {

    private fun facts(permission: NotificationPermission) = NotificationFacts(
        permission = permission,
        alerts = NotificationSettingState.ENABLED,
        sound = NotificationSettingState.ENABLED,
        lockScreen = NotificationSettingState.ENABLED,
    )

    @Test
    fun eachPermissionMapsToTheScreensState() {
        val expected = mapOf(
            NotificationPermission.NOT_ASKED to NotificationState.NOT_DETERMINED,
            NotificationPermission.DENIED to NotificationState.OFF,
            NotificationPermission.ALLOWED to NotificationState.ALLOWED,
            NotificationPermission.PROVISIONAL to NotificationState.ALLOWED,
            NotificationPermission.EPHEMERAL to NotificationState.ALLOWED,
            NotificationPermission.UNKNOWN to NotificationState.UNKNOWN,
        )
        assertEquals(NotificationPermission.entries.toSet(), expected.keys, "every permission K names is mapped")
        expected.forEach { (permission, state) -> assertEquals(state, AlertsNotificationAccess.stateOf(facts(permission)), "$permission") }
        assertEquals(NotificationState.UNKNOWN, AlertsNotificationAccess.stateOf(null), "no answer from the centre")
    }

    @Test
    fun theRequestGoesToKsReader() = runTest {
        var asked = 0
        val access = AlertsNotificationAccess(object : NotificationAuthorization {
            override suspend fun request(): Boolean {
                asked++
                return true
            }
            override suspend fun current(): NotificationFacts? = facts(NotificationPermission.DENIED)
        })
        access.request()
        assertEquals(1, asked)
        assertEquals(NotificationState.OFF, access.state())
    }
}
