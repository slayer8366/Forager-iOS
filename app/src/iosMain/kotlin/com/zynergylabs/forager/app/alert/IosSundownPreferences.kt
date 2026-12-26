package com.zynergylabs.forager.app.alert

import com.zynergylabs.forager.app.domain.DEFAULT_DARKNESS_MARGIN_MINUTES
import com.zynergylabs.forager.app.domain.SundownPreferencesRepository
import com.zynergylabs.forager.app.settings.IosSettings
import com.zynergylabs.forager.app.settings.SettingsStore

/**
 * The sundown watch's two settings on iOS (step-2 dispatch; report 1.3), in the app's settings file (step 5, RECORD -409 Q7;
 * `settings/IosSettings.kt`) under Android's keys, with Android's defaults, alerts on (the owner: opt out, not opt in) and a
 * 60-minute margin ([DEFAULT_DARKNESS_MARGIN_MINUTES]). A key never written reads as its default. The quick settings that
 * change them are the step-2 screen's.
 */
class IosSundownPreferences(
    private val store: SettingsStore = IosSettings,
) : SundownPreferencesRepository {

    override suspend fun getDarknessMarginMinutes(): Result<Int> = runCatching {
        store.long(MARGIN_KEY)?.toInt() ?: DEFAULT_DARKNESS_MARGIN_MINUTES
    }

    override suspend fun setDarknessMarginMinutes(minutes: Int): Result<Unit> = runCatching { store.putLong(MARGIN_KEY, minutes.toLong()) }

    override suspend fun getAlertsEnabled(): Result<Boolean> = runCatching { store.boolean(ENABLED_KEY) ?: true }

    override suspend fun setAlertsEnabled(enabled: Boolean): Result<Unit> = runCatching { store.putBoolean(ENABLED_KEY, enabled) }

    companion object {
        /** Android's keys: `data/repository/DataStoreSundownPreferencesRepository.kt:65`, `:66` (pre-main 88cea1aa5). */
        const val MARGIN_KEY = "sundown.darkness_margin_minutes"
        const val ENABLED_KEY = "sundown.alerts_enabled"
    }
}
