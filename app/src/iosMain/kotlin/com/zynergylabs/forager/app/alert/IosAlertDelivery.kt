package com.zynergylabs.forager.app.alert

import com.zynergylabs.forager.app.domain.Alert
import com.zynergylabs.forager.app.domain.AlertDelivery
import com.zynergylabs.forager.app.domain.AlertKind
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationInterruptionLevel
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound

/** One identifier for every off-track alert, so a second stray replaces the first, as Android's id 1002 does. */
const val OFF_TRACK_NOTIFICATION_IDENTIFIER = "forager.off-track"

/** Android's words exactly (`app/src/main/res/values/strings.xml:31`, `:32`, Forager 2e4199692); proposal 5.3. */
const val OFF_TRACK_NOTIFICATION_TITLE = "Off track"
const val OFF_TRACK_NOTIFICATION_BODY = "You're far from the trail and your track. The line on the map shows the way back."

/**
 * The iOS [AlertDelivery] (dispatch 2026-12-05-off-track-alert-ios; report section 1.3). The off-track alert, and only it,
 * is a local notification: Android's title and body, the default sound (Android's channel sound), interruption level
 * active, "Ordinary" (the owner, RECORD -305 answer 6), and no trigger, so it is delivered at once, with the screen off
 * too, while the recording keeps the app running.
 *
 * Not built, each logged when it arrives and posting nothing (report 1.5): an alert overriding silence (on Android the
 * sundown and Back-by alerts; on an iPhone only a Critical alert passes the silent switch, O1), and the sundown and
 * Back-by kinds, which have no iOS watch. No haptic and nothing with Forager in front (O2, O3). Delivery is
 * fire-and-forget, as `AlertDelivery.deliver`; a refusal from the centre is logged.
 */
class IosAlertDelivery(
    private val center: NotificationCenterPort,
    private val log: (String) -> Unit = { println("IosAlertDelivery: $it") },
) : AlertDelivery {

    override fun deliver(alert: Alert) {
        if (alert.kind != AlertKind.OFF_TRACK || alert.overridesSilence) {
            log("WARN the ${alert.kind} alert (overridesSilence=${alert.overridesSilence}) is not built on iOS; nothing posted.")
            return
        }
        center.add(offTrackNotificationRequest()) { error ->
            if (error != null) log("WARN the off-track notification was not added: ${error.domain} ${error.code} ${error.localizedDescription}")
        }
    }

    /** Takes the recording's alerts down, delivered and pending: at the recording's end and at the app's launch (RECORD -800, -801). */
    fun removeRecordingAlerts() {
        val ids = listOf(OFF_TRACK_NOTIFICATION_IDENTIFIER)
        center.removeDelivered(ids)
        center.removePending(ids)
    }
}

/** The off-track request. */
fun offTrackNotificationRequest(): UNNotificationRequest {
    val content = UNMutableNotificationContent().apply {
        setTitle(OFF_TRACK_NOTIFICATION_TITLE)
        setBody(OFF_TRACK_NOTIFICATION_BODY)
        setSound(UNNotificationSound.defaultSound)
        setInterruptionLevel(UNNotificationInterruptionLevel.UNNotificationInterruptionLevelTimeSensitive) // PLANT: never merged
    }
    return UNNotificationRequest.requestWithIdentifier(OFF_TRACK_NOTIFICATION_IDENTIFIER, content, null)
}
