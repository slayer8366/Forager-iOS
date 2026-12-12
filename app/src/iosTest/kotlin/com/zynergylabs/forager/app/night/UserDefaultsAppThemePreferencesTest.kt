package com.zynergylabs.forager.app.night

import kotlin.test.Test
import kotlin.test.assertEquals
import platform.Foundation.NSUUID
import platform.Foundation.NSUserDefaults

/**
 * Night Mode's store (pre-build section 6, test 1): never written reads System Default, Android's new-install default;
 * each mode is read back, by a second store over the same defaults too (a restart); a stored value that is no mode's name
 * reads System Default and is logged, asserted through a recording log.
 */
class UserDefaultsAppThemePreferencesTest {
    private val logged = mutableListOf<String>()

    private fun fresh(): Pair<UserDefaultsAppThemePreferences, NSUserDefaults> {
        val defaults = checkNotNull(NSUserDefaults(suiteName = "forager.test.${NSUUID().UUIDString}"))
        return UserDefaultsAppThemePreferences(defaults) { logged += it } to defaults
    }

    @Test
    fun neverWrittenReadsSystemDefaultAndLogsNothing() {
        val (store, _) = fresh()
        assertEquals(AppThemeMode.SYSTEM_DEFAULT, store.read())
        assertEquals(emptyList(), logged)
    }

    @Test
    fun eachModeIsReadBackAcrossARestart() {
        val (store, defaults) = fresh()
        AppThemeMode.entries.forEach { mode ->
            store.write(mode)
            assertEquals(mode, store.read(), "read back")
            assertEquals(mode, UserDefaultsAppThemePreferences(defaults) { logged += it }.read(), "read back by a new store")
        }
        assertEquals(emptyList(), logged)
    }

    @Test
    fun anUnknownNameReadsSystemDefaultAndIsLogged() {
        val (store, defaults) = fresh()
        defaults.setObject("SEPIA", UserDefaultsAppThemePreferences.KEY)
        assertEquals(AppThemeMode.SYSTEM_DEFAULT, store.read())
        assertEquals(listOf("Couldn't read the stored night mode (SEPIA); System Default used."), logged)
    }

    @Test
    fun aValueOfAnotherTypeReadsSystemDefaultAndIsLogged() {
        val (store, defaults) = fresh()
        defaults.setBool(true, UserDefaultsAppThemePreferences.KEY)
        assertEquals(AppThemeMode.SYSTEM_DEFAULT, store.read())
        assertEquals(1, logged.size, "logged: $logged")
    }

    @Test
    fun clearForgetsTheChoice() {
        val (store, _) = fresh()
        store.write(AppThemeMode.DARK)
        store.clear()
        assertEquals(AppThemeMode.SYSTEM_DEFAULT, store.read())
    }
}
