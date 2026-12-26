package com.zynergylabs.forager.app.alert

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest
import com.zynergylabs.forager.app.settings.SettingsRig
import kotlin.test.AfterTest

/** The sundown settings on the settings file (report 1.3; step 5): Android's defaults when unset, and what was set read back. */
class IosSundownPreferencesTest {
    private val rig = SettingsRig()

    @AfterTest
    fun dispose() = rig.dispose()

    private fun fresh(): Pair<IosSundownPreferences, Unit> = IosSundownPreferences(rig.open()) to Unit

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
        val again = IosSundownPreferences(rig.open())
        assertEquals(false, again.getAlertsEnabled().getOrThrow(), "across a restart")
        assertEquals(0, again.getDarknessMarginMinutes().getOrThrow(), "across a restart")
    }
}
