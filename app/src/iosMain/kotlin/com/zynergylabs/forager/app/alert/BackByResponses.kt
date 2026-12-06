package com.zynergylabs.forager.app.alert

import com.zynergylabs.forager.app.domain.BACK_BY_LATER_MILLIS
import com.zynergylabs.forager.app.domain.BackByWatch
import com.zynergylabs.forager.app.domain.CurrentTimeProvider
import com.zynergylabs.forager.app.domain.WakeUpAlarm
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import platform.UserNotifications.UNNotificationDefaultActionIdentifier

/** A tap on Back by's notification: the screen raises its sheet with this time and the two buttons (RECORD -321 Q9). */
data class BackByTap(val trackId: String, val backByAtEpochMillis: Long)

/**
 * What an answer to Back by does (step-2 dispatch; report 1.3, 1.10): the notification's two actions, the tap, and the
 * screen's sheet, whose buttons call [imBack] and [later] as the actions do.
 *
 * - **With the recording running for that track:** as Android's `onBackByAction`, "I'm back" ends the reminder
 *   (`BackByWatch.imBack`, which cancels the scheduled one) and "+30 min" moves it to now plus 30 minutes (`later`, which
 *   schedules again); with no reminder set for it, neither changes anything (-329: "As Android (Recommended)").
 * - **With no recording running** (Forager was closed and the scheduled notification arrived; RECORD -327, B: "Reschedule
 *   30 min (Recommended)"): "+30 min" schedules another Back by in 30 minutes for the same track; "I'm back" cancels the
 *   pending one.
 * - **While another recording runs:** nothing changes, as Android ignores an answer for another track.
 * - Every answer takes the delivered notification down, as Android's does.
 * - A tap on Back by's notification is published on [taps], replayed once so the tap that launched Forager is still there
 *   when the screen begins to listen. A tap on any other notification only opens Forager.
 */
class BackByResponses(
    private val watch: BackByWatch,
    private val wakeUps: IosWakeUpAlarms,
    private val center: NotificationCenterPort,
    private val clock: CurrentTimeProvider,
    /** The track the running recording is for, or null when none runs. */
    private val recordingTrackId: () -> String?,
    private val log: (String) -> Unit = { println("BackByResponses: $it") },
) {
    private val tapped = MutableSharedFlow<BackByTap>(replay = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    /** Taps on Back by's notification, newest replayed once. */
    val taps: SharedFlow<BackByTap> = tapped.asSharedFlow()

    /** The screen has shown the tap's sheet: the replayed tap is spent. */
    fun tapHandled() = tapped.resetReplayCache()

    /**
     * The notification centre's response: [action] is the action's identifier or the default (a tap); [identifier] the
     * request's; [trackId] and [atEpochMillis] what a Back by request carries (null for any other).
     */
    fun onResponse(action: String, identifier: String, trackId: String?, atEpochMillis: Long?) {
        if (identifier != BACK_BY_NOTIFICATION_IDENTIFIER) return
        if (trackId == null || atEpochMillis == null) {
            log("WARN a Back by response with no track or time; nothing to act on.")
            return
        }
        when (action) {
            BACK_BY_ACTION_IM_BACK -> imBack(trackId)
            BACK_BY_ACTION_LATER -> later(trackId)
            UNNotificationDefaultActionIdentifier -> tapped.tryEmit(BackByTap(trackId, atEpochMillis))
            else -> log("WARN an unknown Back by action '$action'; nothing done.")
        }
    }

    /** "I'm back", from the notification or the sheet. */
    fun imBack(trackId: String) {
        when (val running = recordingTrackId()) {
            // As Android: the watch ends a reminder set for this track, and does nothing when none is (BackByWatch.endBy).
            trackId -> watch.imBack(trackId)
            null -> wakeUps.cancel(WakeUpAlarm.BACK_BY)
            else -> log("\"I'm back\" for '$trackId' while '$running' is recording; nothing changed.")
        }
        takeDown()
    }

    /** "+30 min", from the notification or the sheet. */
    fun later(trackId: String) {
        when (val running = recordingTrackId()) {
            // As Android (the K review's S1; RECORD -329, "As Android (Recommended)"): the watch moves a reminder set for this
            // track, and changes nothing when none is (BackByWatch.later), so an ended reminder is not switched back on.
            trackId -> if (watch.shown.value?.trackId == trackId) watch.later(trackId) else watch.set(trackId, clock.nowEpochMillis() + BACK_BY_LATER_MILLIS) // PLANT S1: never merged
            null -> wakeUps.scheduleBackBy(trackId, clock.nowEpochMillis() + BACK_BY_LATER_MILLIS)
            else -> log("\"+30 min\" for '$trackId' while '$running' is recording; nothing changed.")
        }
        takeDown()
    }

    private fun takeDown() = center.removeDelivered(listOf(BACK_BY_NOTIFICATION_IDENTIFIER))
}
