package com.zynergylabs.forager.app.alert

import com.zynergylabs.forager.app.domain.CurrentTimeProvider
import com.zynergylabs.forager.app.domain.model.TrackRecordingMode
import kotlin.concurrent.Volatile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import platform.UserNotifications.UNNotificationDefaultActionIdentifier
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNTimeIntervalNotificationTrigger

/**
 * Answers to Back by (RECORD -321 Q9; -327 B; report 1.3, 1.10): the two actions and the tap, routed by the track the
 * running recording is for, through the real shared `BackByWatch` and [IosWakeUpAlarms]; the same calls are the sheet's
 * buttons. Prints STEP2 lines.
 */
class IosBackByResponseTest {

    private class Rig {
        val center = RecordingNotificationCenter()
        @Volatile var now = T0
        val alerts = IosAlerts(center, clock = CurrentTimeProvider { now }, clockText = ClockText { "t+${(it - T0) / MINUTE}m" })
        val responses get() = alerts.backByResponses
        fun record(track: String = TRACK) = alerts.watches.begin(track, TrackRecordingMode.HIGH_ACCURACY)
        val backByAdds: List<UNNotificationRequest> get() = center.added.filter { it.identifier == BACK_BY_NOTIFICATION_IDENTIFIER }
        val pendingRemovals: Int get() = center.removedPending.count { BACK_BY_NOTIFICATION_IDENTIFIER in it }
        val deliveredRemovals: Int get() = center.removedDelivered.count { it == listOf(BACK_BY_NOTIFICATION_IDENTIFIER) }
        fun answer(action: String, track: String = TRACK, at: Long = T0 + HOUR) =
            responses.onResponse(action, BACK_BY_NOTIFICATION_IDENTIFIER, track, at)
    }

    private fun interval(request: UNNotificationRequest) = (request.trigger as? UNTimeIntervalNotificationTrigger)?.timeInterval

    @Test
    fun imBackWhileRecordingEndsTheReminderCancelsTheScheduledOneAndTakesTheAlertDown() {
        val rig = Rig()
        rig.record()
        rig.alerts.backBy.set(TRACK, T0 + HOUR)
        rig.now = T0 + HOUR + MINUTE
        rig.answer(BACK_BY_ACTION_IM_BACK)
        assertNull(rig.alerts.backBy.shown.value, "the reminder ended; the recording goes on")
        assertEquals(1, rig.pendingRemovals)
        assertEquals(1, rig.deliveredRemovals)
    }

    @Test
    fun plusThirtyWhileRecordingMovesTheTimeAndSchedulesItAgain() {
        val rig = Rig()
        rig.record()
        rig.alerts.backBy.set(TRACK, T0 + HOUR)
        rig.now = T0 + HOUR + MINUTE
        rig.answer(BACK_BY_ACTION_LATER)
        assertEquals(rig.now + 30 * MINUTE, rig.alerts.backBy.shown.value?.backByAtEpochMillis)
        assertEquals(1_800.0, interval(rig.backByAdds.last()))
        assertEquals(1, rig.deliveredRemovals)
    }

    /** The K review's S1 (RECORD -329, "As Android (Recommended)"): an ended reminder is not switched back on. */
    @Test
    fun plusThirtyWhileRecordingWithNoReminderSetTakesTheAlertDownAndChangesNothing() {
        val rig = Rig()
        rig.record()
        rig.now = T0 + HOUR + MINUTE
        rig.answer(BACK_BY_ACTION_LATER)
        assertNull(rig.alerts.backBy.shown.value, "the reminder stays ended")
        assertEquals(0, rig.backByAdds.size, "nothing scheduled")
        assertEquals(0, rig.pendingRemovals, "nothing cancelled")
        assertEquals(1, rig.deliveredRemovals, "the notification taken down")
    }

    /** RECORD -327, B: "Reschedule 30 min (Recommended)". */
    @Test
    fun plusThirtyWithNoRecordingRunningSchedulesAnotherBackByInThirtyMinutes() {
        val rig = Rig()
        rig.now = T0 + HOUR + MINUTE
        rig.answer(BACK_BY_ACTION_LATER)
        val request = rig.backByAdds.single()
        println("STEP2 +30 min with no recording: in=${interval(request)}s, title=${request.content.title}, info=${request.content.userInfo}")
        assertEquals(1_800.0, interval(request))
        assertEquals("You planned to be back by t+91m", request.content.title, "the new time")
        assertEquals(TRACK, request.content.userInfo[BACK_BY_USER_INFO_TRACK_ID], "for the same track")
        assertEquals(1, rig.deliveredRemovals, "the answered one taken down")
    }

    /** RECORD -327, B: "I'm back" ends it, cancels and takes it down. */
    @Test
    fun imBackWithNoRecordingRunningCancelsThePendingOneAndTakesTheAlertDown() {
        val rig = Rig()
        rig.answer(BACK_BY_ACTION_IM_BACK)
        assertEquals(1, rig.pendingRemovals)
        assertEquals(1, rig.deliveredRemovals)
        assertEquals(0, rig.backByAdds.size)
    }

    @Test
    fun anAnswerForAnotherTrackWhileARecordingRunsChangesNothingButTakesTheAlertDown() {
        val rig = Rig()
        rig.record("track-2")
        rig.alerts.backBy.set("track-2", T0 + 2 * HOUR)
        rig.answer(BACK_BY_ACTION_LATER, track = "old-track")
        rig.answer(BACK_BY_ACTION_IM_BACK, track = "old-track")
        assertEquals(T0 + 2 * HOUR, rig.alerts.backBy.shown.value?.backByAtEpochMillis, "the running recording's Back by is untouched")
        assertEquals(1, rig.backByAdds.size, "only the running recording's own schedule")
        assertEquals(0, rig.pendingRemovals)
        assertEquals(2, rig.deliveredRemovals)
    }

    @Test
    fun aTapOnBackByIsPublishedForTheSheetAndReplayedUntilHandled() {
        val rig = Rig()
        rig.answer(UNNotificationDefaultActionIdentifier)
        assertEquals(listOf(BackByTap(TRACK, T0 + HOUR)), rig.alerts.backByTaps.replayCache, "the tap that launched Forager is kept for the screen")
        assertEquals(0, rig.deliveredRemovals, "a tap only opens; the sheet answers")
        rig.responses.tapHandled()
        assertTrue(rig.alerts.backByTaps.replayCache.isEmpty())
    }

    @Test
    fun aResponseToAnotherNotificationOrAnUnknownActionDoesNothing() {
        val rig = Rig()
        rig.responses.onResponse(UNNotificationDefaultActionIdentifier, SUNDOWN_NOTIFICATION_IDENTIFIER, null, null)
        rig.answer("something.else")
        assertTrue(rig.alerts.backByTaps.replayCache.isEmpty())
        assertEquals(0, rig.center.added.size)
        assertEquals(0, rig.deliveredRemovals)
    }

    private companion object {
        const val TRACK = "track-1"
        const val MINUTE = 60_000L
        const val HOUR = 60 * MINUTE
        const val T0 = 1_790_000_000_000L
    }
}
