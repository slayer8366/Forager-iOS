package com.zynergylabs.forager.app.step2

import com.zynergylabs.forager.app.alert.NotificationPermission
import com.zynergylabs.forager.app.alert.OFF_TRACK_NOTIFICATION_IDENTIFIER
import com.zynergylabs.forager.app.domain.BackByChoice
import com.zynergylabs.forager.app.domain.FixProvider
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.domain.model.TrackRecordingMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

/**
 * Step 2's screen apart from its drawing (report `docs/audits/2026-12-07-step2-screen-ios.md`, 1.4, 1.5): Back by's
 * section by recording state, N3 by the notification facts, and the three settings reaching what reads them, through the
 * real `IosAlerts` and shared watches. The model's collectors run in the test's `backgroundScope`, ended with the test.
 * On the simulator.
 */
class Step2ScreenModelTest {

    private fun Rig(scope: TestScope, permission: NotificationPermission = NotificationPermission.ALLOWED) = Step2Rig(scope.backgroundScope, permission)

    @Test
    fun notRecordingBackByIsNotSet() = runTest {
        val rig = Rig(this)
        assertNull(rig.model.recording.value)
        rig.model.chooseBackBy(BackByChoice.HoursFromNow(1))
        runCurrent()
        assertNull(rig.model.backBy.value, "Back by only while recording, as Android's")
    }

    @Test
    fun recordingPlusOneHourSetsBackByAndClearClearsIt() = runTest {
        val rig = Rig(this)
        rig.record()
        assertEquals(TRACK, rig.model.recording.value)
        rig.model.chooseBackBy(BackByChoice.HoursFromNow(1))
        runCurrent()
        assertEquals(NOW + HOUR, rig.model.backBy.value?.backByAtEpochMillis)
        rig.model.clearBackBy()
        assertNull(rig.model.backBy.value)
    }

    @Test
    fun aPickedTimeIsSetByThePickATimeRule() = runTest {
        val rig = Rig(this)
        rig.record()
        rig.model.chooseBackBy(BackByChoice.AtTime(15, 30))
        runCurrent()
        assertEquals(PICKED, rig.model.backBy.value?.backByAtEpochMillis)
    }

    @Test
    fun n3IsShownWithNotificationsOffAndNotWithThemOn() = runTest {
        val off = Rig(this, NotificationPermission.DENIED)
        off.record()
        off.model.chooseBackBy(BackByChoice.HoursFromNow(1))
        runCurrent()
        assertEquals(true, off.model.notificationsOff.value)
        val on = Rig(this, NotificationPermission.ALLOWED)
        on.record()
        on.model.chooseBackBy(BackByChoice.HoursFromNow(1))
        runCurrent()
        assertEquals(false, on.model.notificationsOff.value)
    }

    @Test
    fun theSundownSettingsAreReadAndWritten() = runTest {
        val rig = Rig(this)
        rig.preferences.enabled = false
        rig.preferences.margin = 45
        rig.model.refresh()
        runCurrent()
        assertEquals(false, rig.model.alertsEnabled.value)
        assertEquals(45, rig.model.darknessMarginMinutes.value)
        rig.model.setAlertsEnabled(true)
        rig.model.setDarknessMargin(90)
        runCurrent()
        assertEquals(true, rig.preferences.enabled)
        assertEquals(90, rig.preferences.margin)
        assertEquals(90, rig.model.darknessMarginMinutes.value)
    }

    /** RECORD -346, B: the strip's lines while recording, and not while the recording's return runs. */
    @Test
    fun theStripHidesTheLinesWhileTheReturnRuns() = runTest {
        val rig = Rig(this)
        runCurrent()
        assertEquals(false, rig.model.stripLinesShown.value, "not recording")
        rig.record()
        runCurrent()
        assertEquals(true, rig.model.stripLinesShown.value, "recording")
        rig.alerts.returnWatch.startReturn(TRACK)
        runCurrent()
        assertEquals(false, rig.model.stripLinesShown.value, "returning: the card has them")
        rig.alerts.returnWatch.stopReturn(TRACK)
        runCurrent()
        assertEquals(true, rig.model.stripLinesShown.value, "back in the strip")
    }

    /**
     * While "Arrived" is held after a return, the strip still gives the lines to the card: Android's strip hides them while
     * `isNavigating` (`CompactMapTopStrip.kt:147-148`), which counts the arrival hold (`AvailabilityScreen.kt:248`); the
     * return watch itself has ended its return by then.
     */
    @Test
    fun theStripKeepsTheLinesOutWhileArrivedIsHeld() = runTest {
        val rig = Rig(this)
        rig.record()
        rig.alerts.returnWatch.startReturn(RIG_TRACK)
        rig.navigationShown.value = true
        runCurrent()
        assertEquals(false, rig.model.stripLinesShown.value, "returning")
        rig.alerts.returnWatch.stopReturn(RIG_TRACK)
        runCurrent()
        assertEquals(false, rig.model.stripLinesShown.value, "the return over, Arrived held: the card has them, the strip not")
        rig.navigationShown.value = false
        runCurrent()
        assertEquals(true, rig.model.stripLinesShown.value, "the hold over: back in the strip")
    }

    /** Off, the return watch delivers no off-track alert (Android's "Off-track reminder"); on, it does. */
    @Test
    fun theOffTrackReminderReachesTheReturnWatch() = runTest {
        for (on in listOf(false, true)) {
            val rig = Rig(this)
            rig.model.setOffTrackReminder(on)
            assertEquals(on, rig.model.offTrackReminder.value)
            rig.walkOff()
            val posted = rig.center.added.count { it.identifier == OFF_TRACK_NOTIFICATION_IDENTIFIER }
            println("STEP2SCREEN off-track reminder $on: off-track requests $posted")
            assertEquals(if (on) 1 else 0, posted)
        }
    }

    /** The review's S8: the notification facts are not read until the panel opens (nor in a process with no app). */
    @Test
    fun theNotificationFactsAreNotReadUntilThePanelOpens() = runTest {
        val rig = Rig(this)
        rig.record()
        rig.model.refresh()
        runCurrent()
        assertEquals(0, rig.facts.reads, "read before the panel opened")
        rig.model.panelOpened()
        runCurrent()
        assertEquals(1, rig.facts.reads)
    }

    /** The review's S2: back from Settings, N3 follows what was changed there, the panel open or not. */
    @Test
    fun n3FollowsATripToSettings() = runTest {
        val rig = Rig(this, NotificationPermission.DENIED)
        rig.record()
        rig.model.chooseBackBy(BackByChoice.HoursFromNow(1))
        runCurrent()
        assertEquals(true, rig.model.notificationsOff.value)
        rig.facts.permission = NotificationPermission.ALLOWED
        rig.model.appBecameActive()
        runCurrent()
        assertEquals(false, rig.model.notificationsOff.value, "N3 stale after Settings turned notifications on")
    }

    /** The review's S4: a write that fails leaves the stored value shown and tells the controls to show it again. */
    @Test
    fun aFailedWriteShowsTheStoredValueAgain() = runTest {
        val rig = Rig(this)
        rig.model.refresh()
        runCurrent()
        rig.preferences.failWrites = true
        rig.model.setAlertsEnabled(false)
        runCurrent()
        assertEquals(true, rig.model.alertsEnabled.value)
        assertEquals(1, rig.model.controlsResync.value, "the switch was not told to show the stored value")
        rig.model.setDarknessMargin(30)
        runCurrent()
        assertEquals(60, rig.model.darknessMarginMinutes.value)
        assertEquals(2, rig.model.controlsResync.value, "the margin was not told to show the stored value")
    }

    private fun Step2Rig.walkOff() {
        alerts.watches.begin(TRACK, TrackRecordingMode.HIGH_ACCURACY)
        alerts.returnWatch.setStartPoint(TRACK, point(0, 0.0, 0.0))
        for (i in 0..10) point(i, i * 0.001, 0.0).let { alerts.watches.returnOnFix(it, FixProvider.CORE_LOCATION); alerts.watches.returnOnKeptPoint(it) }
        alerts.returnWatch.startReturn(TRACK)
        for (i in 11..13) alerts.watches.returnOnFix(point(i, 0.010, 0.001), FixProvider.CORE_LOCATION)
    }

    private companion object {
        const val TRACK = RIG_TRACK
        const val NOW = RIG_NOW
        const val HOUR = RIG_HOUR
        const val PICKED = RIG_PICKED

        fun point(i: Int, lat: Double, lng: Double) =
            TrackPoint(lat = lat, lng = lng, altitude = 100.0, accuracyMeters = 4f, timestampEpochMillis = NOW + i * 10_000L)
    }
}
