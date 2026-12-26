package com.zynergylabs.forager.app.alert

import com.zynergylabs.forager.app.settings.IosSettings
import com.zynergylabs.forager.app.settings.SettingsStore

/**
 * Settings' "Off-track reminder" on iOS (step 2's screen; report `docs/audits/2026-12-07-step2-screen-ios.md`, 1.4): in the
 * app's settings file (step 5, RECORD -409 Q7; `settings/IosSettings.kt`) under Android's key, on by default (Android's),
 * read by the return watch at each decision ([enabledNow]), so a change mid-walk applies to the next stray. Off, the alert
 * is not delivered; the judge still runs.
 */
class IosOffTrackReminder(private val store: SettingsStore = IosSettings) {
    fun enabledNow(): Boolean = store.boolean(KEY) ?: true

    fun setEnabled(enabled: Boolean) = store.putBoolean(KEY, enabled)

    companion object {
        /** Android's key: `data/repository/DataStoreOffTrackReminderPreferenceRepository.kt:80` (pre-main 88cea1aa5). */
        const val KEY = "off_track_reminder.enabled"
    }
}
