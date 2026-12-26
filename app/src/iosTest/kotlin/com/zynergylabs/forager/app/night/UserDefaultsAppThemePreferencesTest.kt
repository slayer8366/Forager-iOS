package com.zynergylabs.forager.app.night

import kotlin.test.Test
import kotlin.test.assertEquals
import com.zynergylabs.forager.app.settings.SettingsRig
import kotlin.test.AfterTest

/**
 * Night Mode's store (pre-build section 6, test 1): never written reads System Default, Android's new-install default;
 * each mode is read back, by a second store over the same defaults too (a restart); a stored value that is no mode's name
 * reads System Default and is logged, asserted through a recording log. Since step 5 on the settings file (RECORD -409 Q7).
 */
class UserDefaultsAppThemePreferencesTest {
    private val logged = mutableListOf<String>()
    private val rig = SettingsRig()

    @AfterTest
    fun dispose() = rig.dispose()

    private fun fresh(): Pair<UserDefaultsAppThemePreferences, com.zynergylabs.forager.app.settings.SettingsStore> {
        val store = rig.open()
        return UserDefaultsAppThemePreferences(store) { logged += it } to store
    }

    @Test
    fun neverWrittenReadsSystemDefaultAndLogsNothing() {
        val (store, _) = fresh()
        assertEquals(AppThemeMode.SYSTEM_DEFAULT, store.read())
        assertEquals(emptyList(), logged)
    }

    @Test
    fun eachModeIsReadBackAcrossARestart() {
        val (store, _) = fresh()
        AppThemeMode.entries.forEach { mode ->
            store.write(mode)
            assertEquals(mode, store.read(), "read back")
            assertEquals(mode, UserDefaultsAppThemePreferences(rig.open()) { logged += it }.read(), "read back by a new store on the file")
        }
        assertEquals(emptyList(), logged)
    }

    @Test
    fun anUnknownNameReadsSystemDefaultAndIsLogged() {
        val (store, settings) = fresh()
        settings.putString(UserDefaultsAppThemePreferences.KEY, "SEPIA")
        assertEquals(AppThemeMode.SYSTEM_DEFAULT, store.read())
        assertEquals(listOf("Couldn't read the stored night mode (SEPIA); System Default used."), logged)
    }

    @Test
    fun aValueOfAnotherTypeReadsSystemDefaultAndIsLoggedByTheStore() {
        val (store, settings) = fresh()
        settings.putBoolean(UserDefaultsAppThemePreferences.KEY, true)
        assertEquals(AppThemeMode.SYSTEM_DEFAULT, store.read())
        assertEquals(1, rig.logged.count { it.contains("'app_theme.mode' is not text") }, "logged: ${rig.logged}")
    }

    @Test
    fun clearForgetsTheChoice() {
        val (store, _) = fresh()
        store.write(AppThemeMode.DARK)
        store.clear()
        assertEquals(AppThemeMode.SYSTEM_DEFAULT, store.read())
    }
}
