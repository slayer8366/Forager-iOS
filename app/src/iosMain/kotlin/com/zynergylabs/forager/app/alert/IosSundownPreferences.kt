package com.zynergylabs.forager.app.alert

import com.zynergylabs.forager.app.domain.DEFAULT_DARKNESS_MARGIN_MINUTES
import com.zynergylabs.forager.app.domain.SundownPreferencesRepository
import platform.Foundation.NSUserDefaults

/**
 * The sundown watch's two settings on iOS (step-2 dispatch; report 1.3), where Android keeps them in DataStore: on
 * `NSUserDefaults`, with Android's defaults, alerts on (the owner: opt out, not opt in) and a 60-minute margin
 * ([DEFAULT_DARKNESS_MARGIN_MINUTES]). A key never written reads as its default. The quick settings that change them are
 * the step-2 screen's.
 */
class IosSundownPreferences(
    private val defaults: NSUserDefaults = NSUserDefaults.standardUserDefaults,
) : SundownPreferencesRepository {

    override suspend fun getDarknessMarginMinutes(): Result<Int> = runCatching {
        // PLANT (RECORD -352): the default margin taken as hours, counted in minutes.
        if (defaults.objectForKey(MARGIN_KEY) == null) DEFAULT_DARKNESS_MARGIN_MINUTES * 60 else defaults.integerForKey(MARGIN_KEY).toInt()
    }

    override suspend fun setDarknessMarginMinutes(minutes: Int): Result<Unit> = runCatching { defaults.setInteger(minutes.toLong(), MARGIN_KEY) }

    override suspend fun getAlertsEnabled(): Result<Boolean> = runCatching {
        if (defaults.objectForKey(ENABLED_KEY) == null) true else defaults.boolForKey(ENABLED_KEY)
    }

    override suspend fun setAlertsEnabled(enabled: Boolean): Result<Unit> = runCatching { defaults.setBool(enabled, ENABLED_KEY) }

    companion object {
        const val MARGIN_KEY = "forager.sundown.darknessMarginMinutes"
        const val ENABLED_KEY = "forager.sundown.alertsEnabled"
    }
}
