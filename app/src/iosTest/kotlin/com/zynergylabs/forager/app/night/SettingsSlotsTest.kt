package com.zynergylabs.forager.app.night

import androidx.compose.runtime.Composable
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

/**
 * S5 (the planner's seams, 2026-12-26): the Settings page as an ordered list of section slots, each installed once:
 * units, nightMode, nightMaps, map, backup, sourcesAndCredits, and the footer pinned below the list. An empty slot draws
 * nothing (-409: no row is shown disabled).
 */
class SettingsSlotsTest {
    private val a: @Composable () -> Unit = {}
    private val b: @Composable () -> Unit = {}

    @Test
    fun theSectionsAreInAndroidsOrderAndAnEmptyOneIsLeftOut() {
        val slots = SettingsSlots()
        assertEquals(emptyList(), slots.filledInOrder())
        slots.sourcesAndCredits = a
        slots.units = b
        assertEquals(listOf(SettingsSection.UNITS, SettingsSection.SOURCES_AND_CREDITS), slots.filledInOrder().map { it.first })
        assertEquals(
            listOf("units", "nightMode", "nightMaps", "map", "backup", "sourcesAndCredits"),
            SettingsSection.entries.map { it.slotName },
        )
    }

    @Test
    fun aSecondDifferentInstallIsRefusedAndTheFirstKept() {
        val slots = SettingsSlots()
        slots.units = a
        slots.units = a
        slots.units = b
        assertSame(a, slots.units)
        assertEquals(listOf("units"), slots.refusals)
        slots.footer = a
        slots.footer = b
        assertSame(a, slots.footer)
        assertEquals(listOf("units", "footer"), slots.refusals)
        slots.units = null
        assertNull(slots.units, "its installer can take it back out")
    }
}
