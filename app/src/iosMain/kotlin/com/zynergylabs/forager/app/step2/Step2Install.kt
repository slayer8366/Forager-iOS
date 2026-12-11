package com.zynergylabs.forager.app.step2

import com.zynergylabs.forager.app.record.RecordNavigation

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.zynergylabs.forager.app.alert.BACK_BY_NOTIFICATION_IDENTIFIER
import com.zynergylabs.forager.app.alert.IosAlerts
import com.zynergylabs.forager.app.alert.IosSundownPreferences
import com.zynergylabs.forager.app.alert.NotificationAuthorization
import com.zynergylabs.forager.app.alert.NotificationFacts
import com.zynergylabs.forager.app.alert.NotificationPermission
import com.zynergylabs.forager.app.alert.NotificationSettingState
import com.zynergylabs.forager.app.domain.CurrentTimeProvider
import com.zynergylabs.forager.app.domain.model.TrackRecordingMode
import com.zynergylabs.forager.app.frame.FrameQuickSettings
import com.zynergylabs.forager.app.frame.FrameSheet
import com.zynergylabs.forager.app.frame.MapFrameSlots
import com.zynergylabs.forager.app.frame.MapScreenState
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarUnitHour
import platform.Foundation.NSCalendarUnitMinute
import platform.Foundation.NSDate
import platform.Foundation.NSURL
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.timeIntervalSince1970
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenNotificationSettingsURLString
import platform.UserNotifications.UNNotificationDefaultActionIdentifier

/** The UI tests' arguments for step 2's screen, read only under the frame's `frame-ui-test` probe. Test words only. */
private const val FRAME_PROBE_ARGUMENT = "frame-ui-test"
private const val FRAME_TEST_SLOTS_ARGUMENT = "frame-test-slots"
private const val TEST_RECORDING_ARGUMENT = "step2-test-recording"
private const val TEST_BACK_BY_TAP_ARGUMENT = "step2-test-backby-tap"
private const val TEST_NOTIFICATIONS_OFF_ARGUMENT = "step2-test-notifications-off"
internal const val TEST_TRACK_ID = "step2-ui-test-track"

/**
 * Fills the frame's step-2 slots (report `docs/audits/2026-12-07-step2-screen-ios.md`, 1.4): the evening lines, the
 * three-dot button and its panel, and the sheets ("Pick a time…", and Back by's answer sheet on a tap). Called once, on the
 * main thread, with the frame's state and slots (report 1.6, C: from the frame's `FrameProcess`).
 */
fun installStep2Screen(state: MapScreenState, slots: MapFrameSlots, alerts: IosAlerts, arguments: List<String> = emptyList()) {
    // The frame's own seam tests fill these slots with test content; they keep them.
    if (FRAME_TEST_SLOTS_ARGUMENT in arguments) return
    val testing = FRAME_PROBE_ARGUMENT in arguments
    val clock = CurrentTimeProvider { (NSDate().timeIntervalSince1970 * 1_000.0).toLong() }
    val authorization = if (testing && TEST_NOTIFICATIONS_OFF_ARGUMENT in arguments) NotificationsOffForTests else alerts.authorization
    val scope = MainScope()
    val model = step2ModelOnRecordNavigation(alerts, IosSundownPreferences(), authorization, clock, scope)
    installedModel = model
    // The settings only: the notification facts wait for the panel (the review's S8), so a process with no app, as the
    // frame's FrameProcessTest makes, never reaches UNUserNotificationCenter, which ends such a process.
    model.refresh()
    observeStep2Refreshes(model)

    // The button's label and dot follow Back by, as Compose state the frame's composition reads.
    var backBySet by mutableStateOf(false)
    scope.launch { model.backBy.collect { backBySet = it != null && it.trackId == model.recording.value } }
    scope.launch { model.recording.collect { track -> backBySet = model.backBy.value?.trackId?.let { it == track } == true } }

    val eveningClock = SystemEveningClock
    slots.eveningLines = { EveningLines(model, eveningClock) }
    slots.addQuickSettings("step2", 0, FrameQuickSettings(
        label = { if (backBySet) QUICK_SETTINGS_LABEL_BACK_BY_SET else QUICK_SETTINGS_LABEL },
        marked = { backBySet },
    ) {
        LaunchedEffect(Unit) { model.panelOpened() }
        QuickSettingsContent(
            model = model,
            clock = eveningClock,
            panel = this,
            onPickTime = { state.sheet.show(FrameSheet { PickTimeSheet(model, this) }) },
            onOpenNotificationSettings = ::openNotificationSettings,
        )
    })

    // Back by's tap (-321 Q9): the sheet with the title and both answers; the replayed tap of a cold launch included.
    val answers = object : BackByAnswers {
        override fun imBack(trackId: String) = alerts.backByResponses.imBack(trackId)
        override fun later(trackId: String) = alerts.backByResponses.later(trackId)
    }
    scope.launch {
        alerts.backByTaps.collect { tap ->
            alerts.backByResponses.tapHandled()
            state.sheet.show(FrameSheet { BackByAnswerSheet(tap.trackId, tap.backByAtEpochMillis, eveningClock, answers, this) })
        }
    }

    if (testing && TEST_RECORDING_ARGUMENT in arguments) {
        // A recording's state for the panel and the lines, with no fixes and no database: the watches begun for a test track.
        alerts.watches.begin(TEST_TRACK_ID, TrackRecordingMode.HIGH_ACCURACY)
    }
    if (testing && TEST_BACK_BY_TAP_ARGUMENT in arguments) {
        alerts.backByResponses.onResponse(
            UNNotificationDefaultActionIdentifier,
            BACK_BY_NOTIFICATION_IDENTIFIER,
            TEST_TRACK_ID,
            clock.nowEpochMillis() + 60L * 60L * 1_000L,
        )
    }
}

/**
 * The one step-2 model [installStep2Screen] made, or null before it (or under the frame's own test slots): J's navigation
 * card reads its evening lines from it, so the strip's and the card's lines have one source (RECORD -348). Main thread.
 */
fun step2ScreenModel(): Step2ScreenModel? = installedModel

private var installedModel: Step2ScreenModel? = null

/** Forager's page in the iPhone's notification settings (iOS 16's `UIApplicationOpenNotificationSettingsURLString`), for W1. */
private fun openNotificationSettings() {
    val url = NSURL.URLWithString(UIApplicationOpenNotificationSettingsURLString) ?: return
    UIApplication.sharedApplication.openURL(url, options = emptyMap<Any?, Any?>(), completionHandler = null)
}

/** The hour and minute of [epochMillis] on the iPhone's clock, as the wheels showed them. */
internal fun localHourMinute(epochMillis: Long): Pair<Int, Int> {
    val c = NSCalendar.autoupdatingCurrentCalendar.components(
        NSCalendarUnitHour or NSCalendarUnitMinute,
        fromDate = NSDate.dateWithTimeIntervalSince1970(epochMillis / 1_000.0),
    )
    return c.hour.toInt() to c.minute.toInt()
}

/** Notifications off, for the UI tests' N3 case only. */
private object NotificationsOffForTests : NotificationAuthorization {
    override suspend fun request(): Boolean = false
    override suspend fun current(): NotificationFacts = NotificationFacts(
        NotificationPermission.DENIED,
        NotificationSettingState.DISABLED,
        NotificationSettingState.DISABLED,
        NotificationSettingState.DISABLED,
    )
}

/** Step 2's model as the app makes it: the strip's evening lines follow the record screen's display (RecordNavigation). */
internal fun step2ModelOnRecordNavigation(
    alerts: IosAlerts,
    preferences: com.zynergylabs.forager.app.domain.SundownPreferencesRepository,
    authorization: com.zynergylabs.forager.app.alert.NotificationAuthorization,
    clock: CurrentTimeProvider,
    scope: kotlinx.coroutines.CoroutineScope,
) = Step2ScreenModel(alerts, preferences, authorization, clock, scope, navigationShown = RecordNavigation.shown)
