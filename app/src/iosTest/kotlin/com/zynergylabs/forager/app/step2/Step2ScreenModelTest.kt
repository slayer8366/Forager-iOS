package com.zynergylabs.forager.app.step2

import com.zynergylabs.forager.app.alert.IosAlerts
import com.zynergylabs.forager.app.alert.IosOffTrackReminder
import com.zynergylabs.forager.app.alert.NotificationAuthorization
import com.zynergylabs.forager.app.alert.NotificationFacts
import com.zynergylabs.forager.app.alert.NotificationPermission
import com.zynergylabs.forager.app.alert.NotificationSettingState
import com.zynergylabs.forager.app.alert.OFF_TRACK_NOTIFICATION_IDENTIFIER
import com.zynergylabs.forager.app.alert.RecordingNotificationCenter
import com.zynergylabs.forager.app.domain.BackByChoice
import com.zynergylabs.forager.app.domain.CurrentTimeProvider
import com.zynergylabs.forager.app.domain.FixProvider
import com.zynergylabs.forager.app.domain.SundownPreferencesRepository
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.domain.model.TrackRecordingMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import platform.Foundation.NSUUID
import platform.Foundation.NSUserDefaults

/**
 * Step 2's screen apart from its drawing (report `docs/audits/2026-12-07-step2-screen-ios.md`, 1.4, 1.5): Back by's
 * section by recording state, N3 by the notification facts, and the three settings reaching what reads them, through the
 * real `IosAlerts` and shared watches. The model's collectors run in the test's `backgroundScope`, ended with the test.
 * On the simulator.
 */
class Step2ScreenModelTest {

    private class MemoryPreferences : SundownPreferencesRepository {
        var enabled = true
        var margin = 60
        override suspend fun getDarknessMarginMinutes() = Result.success(margin)
        override suspend fun setDarknessMarginMinutes(minutes: Int) = Result.success(Unit).also { margin = minutes }
        override suspend fun getAlertsEnabled() = Result.success(enabled)
        override suspend fun setAlertsEnabled(enabled: Boolean) = Result.success(Unit).also { this.enabled = enabled }
    }

    private class Facts(var permission: NotificationPermission) : NotificationAuthorization {
        override suspend fun request() = true
        override suspend fun current() = NotificationFacts(permission, NotificationSettingState.ENABLED, NotificationSettingState.ENABLED, NotificationSettingState.ENABLED)
    }

    private class Rig(scope: TestScope, permission: NotificationPermission = NotificationPermission.ALLOWED) {
        val center = RecordingNotificationCenter()
        val preferences = MemoryPreferences()
        val reminder = IosOffTrackReminder(checkNotNull(NSUserDefaults(suiteName = "forager.test.${NSUUID().UUIDString}")))
        val alerts = IosAlerts(center, clock = CurrentTimeProvider { NOW }, preferences = preferences, offTrackReminder = reminder)
        val facts = Facts(permission)
        val model = Step2ScreenModel(alerts, preferences, facts, CurrentTimeProvider { NOW }, scope.backgroundScope, backByAt = { choice, now ->
            when (choice) {
                is BackByChoice.HoursFromNow -> now + choice.hours * HOUR
                is BackByChoice.AtTime -> PICKED
            }
        })
        fun record() = alerts.watches.begin(TRACK, TrackRecordingMode.HIGH_ACCURACY)
    }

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

    private fun Rig.walkOff() {
        alerts.watches.begin(TRACK, TrackRecordingMode.HIGH_ACCURACY)
        alerts.returnWatch.setStartPoint(TRACK, point(0, 0.0, 0.0))
        for (i in 0..10) point(i, i * 0.001, 0.0).let { alerts.watches.returnOnFix(it, FixProvider.CORE_LOCATION); alerts.watches.returnOnKeptPoint(it) }
        alerts.returnWatch.startReturn(TRACK)
        for (i in 11..13) alerts.watches.returnOnFix(point(i, 0.010, 0.001), FixProvider.CORE_LOCATION)
    }

    private companion object {
        const val TRACK = "track-1"
        const val NOW = 1_790_000_000_000L
        const val HOUR = 60L * 60L * 1_000L
        const val PICKED = NOW + 5 * HOUR

        fun point(i: Int, lat: Double, lng: Double) =
            TrackPoint(lat = lat, lng = lng, altitude = 100.0, accuracyMeters = 4f, timestampEpochMillis = NOW + i * 10_000L)
    }
}
