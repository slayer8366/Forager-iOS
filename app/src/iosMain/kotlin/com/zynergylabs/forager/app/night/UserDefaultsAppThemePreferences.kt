package com.zynergylabs.forager.app.night

import com.zynergylabs.forager.app.settings.IosSettings
import com.zynergylabs.forager.app.settings.SettingsStore

/**
 * Night Mode's store on iOS: the mode's name under Android's key [KEY], in the app's settings file (step 5, RECORD -409 Q7;
 * `settings/IosSettings.kt`; the class keeps its name from before, when it was on `NSUserDefaults`). Never written: System
 * Default, Android's new-install default. A stored name that is no mode's (a later build's mode) reads as System Default and
 * is logged here, as Android's `decodeStoredName` does; a value of another type is logged by the store and reads the same.
 */
class UserDefaultsAppThemePreferences(
    private val store: SettingsStore = IosSettings,
    private val log: (String) -> Unit = { println("NIGHT: $it") },
) : AppThemePreferences {

    override fun read(): AppThemeMode {
        val stored = store.string(KEY) ?: return AppThemeMode.SYSTEM_DEFAULT
        val mode = AppThemeMode.entries.firstOrNull { it.name == stored }
        if (mode == null) log("Couldn't read the stored night mode ($stored); System Default used.")
        return mode ?: AppThemeMode.SYSTEM_DEFAULT
    }

    override fun write(mode: AppThemeMode) = store.putString(KEY, mode.name)

    /** Forgets the choice: the UI tests' clean start (`night-mode-reset`). */
    fun clear() = store.putString(KEY, null)

    companion object {
        /** Android's key: `data/repository/DataStoreAppThemePreferenceRepository.kt:58` (pre-main 88cea1aa5). */
        const val KEY = "app_theme.mode"
    }
}
