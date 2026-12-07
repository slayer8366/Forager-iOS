package com.zynergylabs.forager.app.night

import platform.Foundation.NSUserDefaults

/**
 * Night Mode's store on iOS: `NSUserDefaults`, as the sundown settings (`IosSundownPreferences`), the mode's name under
 * [KEY]. Never written: System Default, Android's new-install default. A stored value that is not one of the modes' names
 * (a later build's mode, or a value of another type) reads as System Default and is logged, as Android's `decodeStoredName`
 * does, so a reset choice leaves a trace.
 */
class UserDefaultsAppThemePreferences(
    private val defaults: NSUserDefaults = NSUserDefaults.standardUserDefaults,
    private val log: (String) -> Unit = { println("NIGHT: $it") },
) : AppThemePreferences {

    override fun read(): AppThemeMode = AppThemeMode.SYSTEM_DEFAULT // T: not built

    override fun write(mode: AppThemeMode) {} // T: not built

    /** Forgets the choice: the UI tests' clean start (`night-mode-reset`). */
    fun clear() = defaults.removeObjectForKey(KEY)

    companion object {
        const val KEY = "forager.theme.mode"
    }
}
