package com.zynergylabs.forager.app.record

import com.zynergylabs.forager.app.alert.NotificationAuthorization
import com.zynergylabs.forager.app.alert.NotificationFacts
import com.zynergylabs.forager.app.alert.NotificationPermission

/**
 * The record screen's [NotificationAccess] over K's reader (the planner, RECORD -313 U6; `IosAlerts.shared.authorization`,
 * RECORD -325). OFF is K's `notificationsOff` (the person turned notifications off for Forager), the one state in which
 * W7's "won't reach you" is true; provisional and ephemeral authorization still deliver, so they count as allowed; a
 * centre that gives no answer, or a value K does not know, is UNKNOWN: no prompt, no W7.
 */
class AlertsNotificationAccess(private val authorization: NotificationAuthorization) : NotificationAccess {
    override suspend fun state(): NotificationState = stateOf(authorization.current())

    override suspend fun request() {
        authorization.request()
    }

    companion object {
        fun stateOf(facts: NotificationFacts?): NotificationState = when (facts?.permission) {
            null, NotificationPermission.UNKNOWN -> NotificationState.UNKNOWN
            NotificationPermission.NOT_ASKED -> NotificationState.NOT_DETERMINED
            NotificationPermission.DENIED -> NotificationState.OFF
            NotificationPermission.ALLOWED, NotificationPermission.PROVISIONAL, NotificationPermission.EPHEMERAL -> NotificationState.ALLOWED
        }
    }
}
