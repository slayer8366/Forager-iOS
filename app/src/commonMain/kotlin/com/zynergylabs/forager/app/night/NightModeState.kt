package com.zynergylabs.forager.app.night

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * The chosen Night Mode: read once from [preferences] when made (one per process), shown at once when chosen, then stored,
 * as Android's `onThemeModeChanged` does. Main thread only.
 */
class NightModeState(private val preferences: AppThemePreferences) {
    var mode by mutableStateOf(preferences.read())
        private set

    fun choose(chosen: AppThemeMode) {
        if (chosen == mode) return
        mode = chosen
        preferences.write(chosen)
    }
}

/** What the Tools tab shows (field rule 5: a tab change or a rebuild keeps it): whether Settings is pushed. */
class ToolsState {
    var settingsOpen by mutableStateOf(false)

    /** Where the Settings page stands while Tools is shown: 0 in place, 1 off to the right (read by the UI tests' probe). */
    var settingsOffsetFraction by mutableFloatStateOf(1f)
}
