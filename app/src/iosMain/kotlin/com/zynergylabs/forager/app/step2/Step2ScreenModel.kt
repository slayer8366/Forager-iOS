package com.zynergylabs.forager.app.step2

import com.zynergylabs.forager.app.alert.IosAlerts
import com.zynergylabs.forager.app.alert.NotificationAuthorization
import com.zynergylabs.forager.app.alert.iosBackByAtFor
import com.zynergylabs.forager.app.domain.BackByChoice
import com.zynergylabs.forager.app.domain.BackByShown
import com.zynergylabs.forager.app.domain.CurrentTimeProvider
import com.zynergylabs.forager.app.domain.DEFAULT_DARKNESS_MARGIN_MINUTES
import com.zynergylabs.forager.app.domain.SundownPreferencesRepository
import com.zynergylabs.forager.app.domain.SundownShown
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * What step 2's screen shows and does (report `docs/audits/2026-12-07-step2-screen-ios.md`, 1.4), apart from how it is
 * drawn, so it can be tested without a screen:
 *
 * - **While recording:** [recording] is the track; the sundown line and Back by's line come from the watches' own `shown`
 *   for that track; Back by's section offers the choices.
 * - **The settings:** "Sundown alerts" and "Dark under trees" through [preferences] (the margin also told to the sundown
 *   watch, so the line moves at once, as Android's), "Off-track reminder" through the alerts' own store.
 * - **N3:** [notificationsOff], read when the panel opens and when Back by is set.
 *
 * Every write that fails is logged and the shown value left as it was; nothing is guessed.
 */
class Step2ScreenModel(
    private val alerts: IosAlerts,
    private val preferences: SundownPreferencesRepository,
    private val authorization: NotificationAuthorization,
    private val clock: CurrentTimeProvider,
    private val scope: CoroutineScope,
    /** The Pick-a-time rule; the iPhone's, Android's answers (RECORD -332). */
    private val backByAt: (BackByChoice, Long) -> Long = { choice, now -> iosBackByAtFor(choice, now) },
    private val log: (String) -> Unit = { println("Step2ScreenModel: $it") },
) {
    val recording: StateFlow<String?> = alerts.watches.recordingTrack
    val backBy: StateFlow<BackByShown?> = alerts.backBy.shown
    val sundown: StateFlow<SundownShown?> = alerts.sundown.shown

    /**
     * Whether the strip shows the evening lines: while recording, and not while that recording's return runs, when they go
     * to the navigation card instead ([NavigationCardEvening]; RECORD -346, B), read from the shared return watch.
     */
    val stripLinesShown: StateFlow<Boolean> = combine(recording, alerts.returnWatch.state) { track, watch ->
        track != null && !(watch.trackId == track && watch.isReturning)
    }.stateIn(scope, SharingStarted.Eagerly, recording.value != null)

    private val alertsEnabledFlow = MutableStateFlow(true)
    private val marginFlow = MutableStateFlow(DEFAULT_DARKNESS_MARGIN_MINUTES)
    private val reminderFlow = MutableStateFlow(alerts.offTrackReminder.enabledNow())
    private val notificationsOffFlow = MutableStateFlow(false)

    val alertsEnabled: StateFlow<Boolean> = alertsEnabledFlow.asStateFlow()
    val darknessMarginMinutes: StateFlow<Int> = marginFlow.asStateFlow()
    val offTrackReminder: StateFlow<Boolean> = reminderFlow.asStateFlow()
    val notificationsOff: StateFlow<Boolean> = notificationsOffFlow.asStateFlow()

    private val clockRevisionFlow = MutableStateFlow(0)
    private val controlsResyncFlow = MutableStateFlow(0)

    /** Counts the iPhone's clock changes (time zone, locale, a significant time change): the lines and panel redraw on it. */
    val clockRevision: StateFlow<Int> = clockRevisionFlow.asStateFlow()

    /** Counts the writes that failed: a native control redraws on it and shows the stored value again, not the one it was moved to. */
    val controlsResync: StateFlow<Int> = controlsResyncFlow.asStateFlow()

    /** The panel opened: the settings and the notification facts read again. */
    fun panelOpened() = refresh()

    /** Forager came back to the front (perhaps from Settings): the notification facts read again. */
    fun appBecameActive() {}

    /** The iPhone's time zone, locale or clock changed. */
    fun clockChanged() {}

    /** Reads the stored settings and the notification facts: at install, and each time the panel opens. */
    fun refresh() {
        scope.launch {
            preferences.getAlertsEnabled().onSuccess { alertsEnabledFlow.value = it }.onFailure { log("WARN the sundown alerts setting could not be read: $it") }
            preferences.getDarknessMarginMinutes().onSuccess { marginFlow.value = it }.onFailure { log("WARN the darkness margin could not be read: $it") }
            reminderFlow.value = alerts.offTrackReminder.enabledNow()
            refreshNotifications()
        }
    }

    private suspend fun refreshNotifications() {
        val facts = authorization.current()
        if (facts == null) log("WARN the notification settings could not be read; N3 is not shown on a guess.")
        notificationsOffFlow.value = facts?.notificationsOff == true
    }

    /** "+1 h" to "+3 h", or a picked time from "Pick a time…": sets Back by for the recording. */
    fun chooseBackBy(choice: BackByChoice) {
        val track = recording.value ?: run {
            log("WARN a Back by choice with no recording; nothing set.")
            return
        }
        if (!alerts.backBy.set(track, backByAt(choice, clock.nowEpochMillis()))) log("WARN Back by refused for '$track'.")
        scope.launch { refreshNotifications() }
    }

    /** "Clear". */
    fun clearBackBy() {
        recording.value?.let { alerts.backBy.clear(it) }
    }

    fun setAlertsEnabled(enabled: Boolean) {
        scope.launch {
            preferences.setAlertsEnabled(enabled)
                .onSuccess { alertsEnabledFlow.value = enabled }
                .onFailure { log("WARN the sundown alerts setting could not be written: $it") }
        }
    }

    fun setDarknessMargin(minutes: Int) {
        scope.launch {
            preferences.setDarknessMarginMinutes(minutes)
                .onSuccess {
                    marginFlow.value = minutes
                    // As Android's: the line's start-back time moves at once (SundownWatch.onMarginChanged).
                    alerts.sundown.onMarginChanged(minutes)
                }
                .onFailure { log("WARN the darkness margin could not be written: $it") }
        }
    }

    fun setOffTrackReminder(enabled: Boolean) {
        alerts.offTrackReminder.setEnabled(enabled)
        reminderFlow.value = alerts.offTrackReminder.enabledNow()
    }

    /** Where "Pick a time…" starts: the time set, or an hour from now, as Android's dialog. */
    fun pickStartEpochMillis(): Long = backBy.value?.backByAtEpochMillis ?: (clock.nowEpochMillis() + 60L * 60L * 1_000L)
}
