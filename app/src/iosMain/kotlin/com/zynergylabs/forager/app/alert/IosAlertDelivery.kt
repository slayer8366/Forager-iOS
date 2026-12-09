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
 * Step 2 (RECORD -326): the three sundown alerts post under one identifier, [SUNDOWN_NOTIFICATION_IDENTIFIER], with
 * Android's words ([sundownNotificationText]); Back by's under [BACK_BY_NOTIFICATION_IDENTIFIER] with its two actions. Both
 * are built with `overridesSilence = true` on Android and are posted here as ordinary, not refused (RECORD -317: "With step
 * 2, ordinary (Recommended)"). Back by is handed to iOS when it is set ([IosWakeUpAlarms]); the live watch's alert at the
 * time posts nothing more when iOS accepted that schedule, and posts it when iOS did not ([backByScheduled]).
 *
 * Still refused, in its own logged words (K's review, S2): an off-track alert asking to override silence, since the
 * off-track alert is ruled ordinary (-305, -317) and nothing here may decide otherwise for it. No app haptic (O3). With
 * Forager on screen the banner and sound are [ForegroundAlertPresenter]'s. Delivery is fire-and-forget, as
 * `AlertDelivery.deliver`; a refusal from the centre is logged.
 */
class IosAlertDelivery(
    private val center: NotificationCenterPort,
    private val log: (String) -> Unit = { println("IosAlertDelivery: $it") },
    private val clockText: ClockText = SystemClockText,
    /** Whether iOS already holds Back by's scheduled notification for this track and time ([IosWakeUpAlarms.isScheduled]). */
    private val backByScheduled: (trackId: String, atEpochMillis: Long) -> Boolean = { _, _ -> false },
) : AlertDelivery {

    override fun deliver(alert: Alert) {
        when (alert.kind) {
            AlertKind.OFF_TRACK -> deliverOffTrack(alert)
            AlertKind.HEADS_UP, AlertKind.LEAVE_BY, AlertKind.SUNSET -> deliverSundown(alert)
            AlertKind.BACK_BY -> deliverBackBy(alert)
        }
    }

    private fun deliverOffTrack(alert: Alert) {
        if (alert.overridesSilence) {
            // The off-track alert is built, as ordinary only (RECORD -305, -317); overriding silence would need a Critical
            // alert, which nobody ruled for. The review's S2: refused in its own words, not called "not built".
            log("WARN an off-track alert asked to override silence; iOS posts it as ordinary only, so nothing posted.")
            return
        }
        add(offTrackNotificationRequest(), "off-track")
    }

    private fun deliverSundown(alert: Alert) {
        val (title, body) = sundownNotificationText(alert, clockText)
        // PLANT (RECORD -365): the sundown alert posted under the off-track identifier.
        add(UNNotificationRequest.requestWithIdentifier(OFF_TRACK_NOTIFICATION_IDENTIFIER, ordinaryContent(title, body), null), "${alert.kind}")
    }

    private fun deliverBackBy(alert: Alert) {
        val detail = alert.backBy ?: run {
            // As Android's postBackByNotification: an alert with no time is not posted.
            log("WARN a Back by alert with no time was not posted.")
            return
        }
        if (backByScheduled(detail.trackId, detail.backByAtEpochMillis)) {
            log("Back by for '${detail.trackId}' at ${detail.backByAtEpochMillis} is iOS's scheduled notification; not posted again.")
            return
        }
        add(backByRequest(detail.trackId, detail.backByAtEpochMillis, 0L, clockText), "Back by")
    }

    private fun add(request: UNNotificationRequest, what: String) {
        center.add(request) { error ->
            if (error != null) log("WARN the $what notification was not added: ${error.domain} ${error.code} ${error.localizedDescription}")
        }
    }

    /**
     * Takes the recording's alerts down: the delivered off-track, sundown and Back by notifications, and the pending
     * off-track and sundown ones (none is ever pending; removed as before). Never a pending Back by: at a recording's end
     * the Back by watch cancels its own, and at launch a pending Back by is kept (RECORD -327, A: "Keep it (Recommended)").
     * At a recording's end and at the app's launch (RECORD -800, -801).
     */
    fun removeRecordingAlerts() {
        center.removeDelivered(listOf(OFF_TRACK_NOTIFICATION_IDENTIFIER, SUNDOWN_NOTIFICATION_IDENTIFIER, BACK_BY_NOTIFICATION_IDENTIFIER))
        center.removePending(listOf(OFF_TRACK_NOTIFICATION_IDENTIFIER, SUNDOWN_NOTIFICATION_IDENTIFIER))
    }
}

/** The off-track request. */
fun offTrackNotificationRequest(): UNNotificationRequest {
    val content = UNMutableNotificationContent().apply {
        setTitle(OFF_TRACK_NOTIFICATION_TITLE)
        setBody(OFF_TRACK_NOTIFICATION_BODY)
        setSound(UNNotificationSound.defaultSound)
        setInterruptionLevel(UNNotificationInterruptionLevel.UNNotificationInterruptionLevelActive)
    }
    return UNNotificationRequest.requestWithIdentifier(OFF_TRACK_NOTIFICATION_IDENTIFIER, content, null)
}
