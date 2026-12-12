package com.zynergylabs.forager.app.night

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Night Mode's rules (pre-build section 6, test 2): Android's words and order (RECORD -336, "Android's words"); Light and
 * Dark ignore the phone, System Default follows it; the state shows a choice at once, stores it, and a new state reads it.
 */
class NightModeRulesTest {
    @Test
    fun theWordsAndOrderAreAndroids() {
        assertEquals(listOf("Light", "Dark", "System Default"), AppThemeMode.entries.map { it.label })
    }

    @Test
    fun onlySystemDefaultFollowsThePhone() {
        assertEquals(false, resolveDark(AppThemeMode.LIGHT, systemDark = false))
        assertEquals(false, resolveDark(AppThemeMode.LIGHT, systemDark = true))
        assertEquals(true, resolveDark(AppThemeMode.DARK, systemDark = false))
        assertEquals(true, resolveDark(AppThemeMode.DARK, systemDark = true))
        assertEquals(false, resolveDark(AppThemeMode.SYSTEM_DEFAULT, systemDark = false))
        assertEquals(true, resolveDark(AppThemeMode.SYSTEM_DEFAULT, systemDark = true))
    }

    private class Memory(var stored: AppThemeMode = AppThemeMode.SYSTEM_DEFAULT) : AppThemePreferences {
        var writes = 0
        override fun read() = stored
        override fun write(mode: AppThemeMode) { stored = mode; writes++ }
    }

    @Test
    fun aChoiceShowsAtOnceIsStoredAndIsReadByTheNextProcess() {
        val memory = Memory()
        val state = NightModeState(memory)
        assertEquals(AppThemeMode.SYSTEM_DEFAULT, state.mode)
        state.choose(AppThemeMode.DARK)
        assertEquals(AppThemeMode.DARK, state.mode)
        assertEquals(AppThemeMode.DARK, memory.stored)
        state.choose(AppThemeMode.DARK)
        assertEquals(1, memory.writes, "choosing the chosen mode again writes nothing")
        assertEquals(AppThemeMode.DARK, NightModeState(memory).mode)
    }

    @Test
    fun aBackSwipeGoesBackPastAThirdOrOnAFlick() {
        assertEquals(true, backSwipeGoesBack(dx = 140f, speed = 0f, widthPx = 400f, flickPx = 500f))
        assertEquals(false, backSwipeGoesBack(dx = 120f, speed = 100f, widthPx = 400f, flickPx = 500f))
        assertEquals(true, backSwipeGoesBack(dx = 40f, speed = 900f, widthPx = 400f, flickPx = 500f))
        assertEquals(false, backSwipeGoesBack(dx = 0f, speed = 900f, widthPx = 400f, flickPx = 500f))
    }
}
