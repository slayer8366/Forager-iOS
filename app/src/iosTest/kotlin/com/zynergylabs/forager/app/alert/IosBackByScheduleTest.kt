package com.zynergylabs.forager.app.alert

import com.zynergylabs.forager.app.domain.CurrentTimeProvider
import com.zynergylabs.forager.app.domain.model.TrackRecordingMode
import kotlin.concurrent.Volatile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import platform.Foundation.NSError
import platform.UserNotifications.UNNotificationInterruptionLevel
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNTimeIntervalNotificationTrigger

/**
 * Back by handed to iOS when it is set (RECORD -321 Q2; report 1.3), through the real shared `BackByWatch` and
 * [IosWakeUpAlarms]: scheduled, replaced, moved by "+30 min", removed when it ends; and the live watch's alert at the time
 * posting nothing more when iOS holds it, and posting it when iOS refused (the reading the planner accepted, -327). Prints
 * STEP2 lines.
 */
class IosBackByScheduleTest {

    private class Rig {
        val center = RecordingNotificationCenter()
        @Volatile var now = T0
        val alerts = IosAlerts(center, clock = CurrentTimeProvider { now }, clockText = ClockText { "t+${(it - T0) / MINUTE}m" })
        fun record() = alerts.watches.begin(TRACK, TrackRecordingMode.HIGH_ACCURACY)
        val backByAdds: List<UNNotificationRequest> get() = center.added.filter { it.identifier == BACK_BY_NOTIFICATION_IDENTIFIER }
        val pendingRemovals: Int get() = center.removedPending.count { BACK_BY_NOTIFICATION_IDENTIFIER in it }
    }

    private fun assertScheduled(request: UNNotificationRequest, at: Long, inSeconds: Double) {
        val trigger = request.trigger as? UNTimeIntervalNotificationTrigger
        println("STEP2 back-by scheduled: id=${request.identifier}, title=${request.content.title}, in=${trigger?.timeInterval}s, category=${request.content.categoryIdentifier}, info=${request.content.userInfo}")
        assertEquals(BACK_BY_NOTIFICATION_IDENTIFIER, request.identifier)
        assertEquals("You planned to be back by t+${(at - T0) / MINUTE}m", request.content.title, "Android's title, the time set")
        assertEquals(inSeconds, trigger?.timeInterval, "delivered after the moment set less now")
        assertEquals(false, trigger?.repeats)
        assertEquals(BACK_BY_CATEGORY_IDENTIFIER, request.content.categoryIdentifier, "the category with the two actions")
        assertEquals(TRACK, request.content.userInfo[BACK_BY_USER_INFO_TRACK_ID])
        assertEquals(at.toString(), request.content.userInfo[BACK_BY_USER_INFO_AT])
        assertEquals(UNNotificationInterruptionLevel.UNNotificationInterruptionLevelActive, request.content.interruptionLevel, "ordinary (RECORD -317)")
    }

    @Test
    fun settingBackByHandsItToIosAndANewTimeReplacesIt() {
        val rig = Rig()
        rig.record()
        assertTrue(rig.alerts.backBy.set(TRACK, T0 + HOUR))
        assertScheduled(rig.backByAdds.single(), T0 + HOUR, 3_600.0)
        assertTrue(rig.alerts.wakeUps.isScheduled(TRACK, T0 + HOUR), "iOS accepted it")
        rig.now = T0 + 10 * MINUTE
        assertTrue(rig.alerts.backBy.set(TRACK, T0 + 2 * HOUR))
        assertEquals(2, rig.backByAdds.size, "scheduled again under the one identifier, which replaces the pending one")
        assertScheduled(rig.backByAdds.last(), T0 + 2 * HOUR, 6_600.0)
    }

    @Test
    fun plusThirtyMinutesMovesTheScheduledOneToThirtyMinutesFromNow() {
        val rig = Rig()
        rig.record()
        rig.alerts.backBy.set(TRACK, T0 + HOUR)
        rig.now = T0 + HOUR + 5 * MINUTE
        rig.alerts.backBy.later(TRACK)
        assertScheduled(rig.backByAdds.last(), rig.now + 30 * MINUTE, 1_800.0)
    }

    @Test
    fun clearImBackAndTheRecordingsEndEachRemoveThePendingOne() {
        val rig = Rig()
        rig.record()
        rig.alerts.backBy.set(TRACK, T0 + HOUR)
        rig.alerts.backBy.clear(TRACK)
        assertEquals(1, rig.pendingRemovals, "Clear")
        rig.alerts.backBy.set(TRACK, T0 + HOUR)
        rig.alerts.backBy.imBack(TRACK)
        assertEquals(2, rig.pendingRemovals, "I'm back")
        rig.alerts.backBy.set(TRACK, T0 + HOUR)
        rig.alerts.watches.end(TRACK)
        assertEquals(3, rig.pendingRemovals, "the recording's end")
        assertNull(rig.alerts.backBy.shown.value)
    }

    @Test
    fun atTheTimeTheLiveWatchPostsNothingMoreWhenIosHoldsTheScheduledOne() = runTest {
        val rig = Rig()
        rig.record()
        rig.alerts.backBy.set(TRACK, T0 + HOUR)
        rig.now = T0 + HOUR + 1_000L
        rig.alerts.watches.tickBackBy()
        println("STEP2 back-by at the time, scheduled: adds=${rig.backByAdds.size}")
        assertEquals(1, rig.backByAdds.size, "one alert, the scheduled one")
    }

    @Test
    fun atTheTimeTheLiveWatchPostsItWhenIosRefusedTheSchedule() = runTest {
        val rig = Rig()
        rig.record()
        rig.center.refuseAdds = NSError.errorWithDomain("test", code = 1, userInfo = null)
        rig.alerts.backBy.set(TRACK, T0 + HOUR)
        assertEquals(false, rig.alerts.wakeUps.isScheduled(TRACK, T0 + HOUR))
        rig.center.refuseAdds = null
        rig.now = T0 + HOUR + 1_000L
        rig.alerts.watches.tickBackBy()
        val posted = rig.backByAdds.last()
        println("STEP2 back-by at the time, refused schedule: adds=${rig.backByAdds.size}, trigger=${posted.trigger}")
        assertEquals(2, rig.backByAdds.size, "the refused schedule, then the live one")
        assertNull(posted.trigger, "posted at once")
        assertEquals("You planned to be back by t+60m", posted.content.title)
    }

    @Test
    fun theSundownWakeUpSchedulesNothingAndSaysSo() {
        val rig = Rig()
        assertEquals(false, rig.alerts.wakeUps.schedule(com.zynergylabs.forager.app.domain.WakeUpAlarm.SUNDOWN, T0 + HOUR))
        assertEquals(0, rig.center.added.size)
    }

    private companion object {
        const val TRACK = "track-1"
        const val MINUTE = 60_000L
        const val HOUR = 60 * MINUTE
        const val T0 = 1_790_000_000_000L
    }
}
