package com.zynergylabs.forager.app.alert

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest
import platform.Foundation.NSUUID
import platform.Foundation.NSUserDefaults

/** The sundown settings on `NSUserDefaults` (report 1.3): Android's defaults when unset, and what was set read back. */
class IosSundownPreferencesTest {

    private fun fresh(): Pair<IosSundownPreferences, NSUserDefaults> {
        val suite = "forager.test.${NSUUID().UUIDString}"
        val defaults = checkNotNull(NSUserDefaults(suiteName = suite))
        return IosSundownPreferences(defaults) to defaults
    }

    @Test
    fun unsetTheAlertsAreOnAndTheMarginIsAnHour() = runTest {
        val (preferences, _) = fresh()
        assertEquals(true, preferences.getAlertsEnabled().getOrThrow(), "opt out, not opt in")
        assertEquals(60, preferences.getDarknessMarginMinutes().getOrThrow())
    }

    @Test
    fun whatIsSetIsReadBack() = runTest {
        val (preferences, _) = fresh()
        preferences.setAlertsEnabled(false).getOrThrow()
        preferences.setDarknessMarginMinutes(0).getOrThrow()
        assertEquals(false, preferences.getAlertsEnabled().getOrThrow())
        assertEquals(0, preferences.getDarknessMarginMinutes().getOrThrow(), "zero is a value, not unset")
    }
}
