package com.zynergylabs.forager.app.step2

import com.zynergylabs.forager.app.alert.IosAlerts
import com.zynergylabs.forager.app.alert.IosOffTrackReminder
import com.zynergylabs.forager.app.alert.NotificationAuthorization
import com.zynergylabs.forager.app.alert.NotificationFacts
import com.zynergylabs.forager.app.alert.NotificationPermission
import com.zynergylabs.forager.app.alert.NotificationSettingState
import com.zynergylabs.forager.app.alert.RecordingNotificationCenter
import com.zynergylabs.forager.app.domain.BackByChoice
import com.zynergylabs.forager.app.domain.CurrentTimeProvider
import com.zynergylabs.forager.app.domain.SundownPreferencesRepository
import com.zynergylabs.forager.app.domain.model.TrackRecordingMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow

/** Step 2's screen model on the real `IosAlerts` and shared watches, with its stores and notification facts in memory. */
internal class MemoryPreferences : SundownPreferencesRepository {
    var enabled = true
    var margin = 60
    var failWrites = false
    private fun <T> write(apply: () -> T): Result<Unit> =
        if (failWrites) Result.failure(IllegalStateException("a test's failed write")) else Result.success(Unit).also { apply() }
    override suspend fun getDarknessMarginMinutes() = Result.success(margin)
    override suspend fun setDarknessMarginMinutes(minutes: Int) = write { margin = minutes }
    override suspend fun getAlertsEnabled() = Result.success(enabled)
    override suspend fun setAlertsEnabled(enabled: Boolean) = write { this.enabled = enabled }
}

/** The notification facts, [permission] changed as a trip to Settings would; [reads] counts the reads. */
internal class Facts(var permission: NotificationPermission) : NotificationAuthorization {
    var reads = 0
    override suspend fun request() = true
    override suspend fun current(): NotificationFacts {
        reads++
        return NotificationFacts(permission, NotificationSettingState.ENABLED, NotificationSettingState.ENABLED, NotificationSettingState.ENABLED)
    }
}

internal class Step2Rig(scope: CoroutineScope, permission: NotificationPermission = NotificationPermission.ALLOWED) {
    val center = RecordingNotificationCenter()
    val preferences = MemoryPreferences()
    /** The off-track reminder on a settings file of its own, in a temporary folder (step 5). */
    val settingsRig = com.zynergylabs.forager.app.settings.SettingsRig()
    val reminder = IosOffTrackReminder(settingsRig.open())
    val alerts = IosAlerts(center, clock = CurrentTimeProvider { RIG_NOW }, preferences = preferences, offTrackReminder = reminder)
    val facts = Facts(permission)
    /** The record screen's navigation display, as J reports it (the return and the arrival hold). */
    val navigationShown = MutableStateFlow(false)
    val model = Step2ScreenModel(alerts, preferences, facts, CurrentTimeProvider { RIG_NOW }, scope, backByAt = { choice, now ->
        when (choice) {
            is BackByChoice.HoursFromNow -> now + choice.hours * RIG_HOUR
            is BackByChoice.AtTime -> RIG_PICKED
        }
    }, navigationShown = navigationShown)
    fun record() = alerts.watches.begin(RIG_TRACK, TrackRecordingMode.HIGH_ACCURACY)
}

internal const val RIG_TRACK = "track-1"
internal const val RIG_NOW = 1_790_000_000_000L
internal const val RIG_HOUR = 60L * 60L * 1_000L
internal const val RIG_PICKED = RIG_NOW + 5 * RIG_HOUR
