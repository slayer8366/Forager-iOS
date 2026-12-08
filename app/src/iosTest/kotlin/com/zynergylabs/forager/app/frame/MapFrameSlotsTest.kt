package com.zynergylabs.forager.app.frame

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * The review's S1: a single slot keeps its first installer and refuses a second, loudly; the quick settings and the map
 * layers hold keyed sections in a stable order; an emptied panel slot closes an open panel.
 */
@OptIn(ExperimentalTestApi::class)
class MapFrameSlotsTest {
    private val a: @Composable () -> Unit = { Box {} }
    private val b: @Composable () -> Unit = { Box {} }

    @Test
    fun aSecondInstallOfASingleSlotIsRefusedAndTheFirstKept() {
        val slots = MapFrameSlots()
        slots.eveningLines = a
        slots.eveningLines = b
        assertSame(a, slots.eveningLines)
        assertEquals(listOf("eveningLines"), slots.refusals)
        slots.eveningLines = a
        assertEquals(1, slots.refusals.size, "the same installer again is not a second install")
        slots.eveningLines = null
        slots.eveningLines = b
        assertSame(b, slots.eveningLines, "an emptied slot takes a new installer")
    }

    @Test
    fun everySingleSlotRefusesASecondInstall() {
        val slots = MapFrameSlots()
        val pill: @Composable (Boolean) -> Unit = { Box {} }
        val pill2: @Composable (Boolean) -> Unit = { Box {} }
        slots.clusterPill = pill; slots.clusterPill = pill2
        slots.landscapeClusterPill = pill; slots.landscapeClusterPill = pill2
        slots.topCard = a; slots.topCard = b
        slots.toolsPage = a; slots.toolsPage = b
        val j: @Composable (androidx.compose.foundation.layout.PaddingValues) -> Unit = { Box {} }
        val j2: @Composable (androidx.compose.foundation.layout.PaddingValues) -> Unit = { Box {} }
        slots.journal = j; slots.journal = j2
        val q = FrameQuickSettings { Box {} }
        slots.quickSettings = q; slots.quickSettings = FrameQuickSettings { Box {} }
        slots.mapLayers = a; slots.mapLayers = b
        assertEquals(listOf("clusterPill", "landscapeClusterPill", "topCard", "toolsPage", "journal", "quickSettings", "mapLayers"), slots.refusals)
        assertSame(pill, slots.clusterPill); assertSame(a, slots.topCard); assertSame(j, slots.journal); assertSame(q, slots.quickSettings)
    }

    @Test
    fun quickSettingsSectionsStandSideBySideInOrder() {
        val slots = MapFrameSlots()
        val s2 = FrameQuickSettings(label = { "two" }) { Box {} }
        val s1 = FrameQuickSettings(label = { "one" }) { Box {} }
        slots.addQuickSettings("step2", 20, s2)
        slots.addQuickSettings("offTrack", 10, s1)
        assertEquals(listOf("one", "two"), slots.quickSettingsSections.map { it.label() })
        val s2b = FrameQuickSettings(label = { "two again" }) { Box {} }
        slots.addQuickSettings("step2", 20, s2b)
        assertEquals(listOf("one", "two again"), slots.quickSettingsSections.map { it.label() }, "a key replaces its own")
        slots.removeQuickSettings("offTrack")
        assertEquals(listOf("two again"), slots.quickSettingsSections.map { it.label() })
        assertTrue(slots.refusals.isEmpty())
    }

    @Test
    fun mapLayersStandSideBySideInOrder() {
        val slots = MapFrameSlots()
        slots.addMapLayers("wayBack", 10, a)
        slots.addMapLayers("records", 5, b)
        assertEquals(listOf(b, a), slots.mapLayerSections)
        slots.removeMapLayers("records")
        assertEquals(listOf(a), slots.mapLayerSections)
    }

    @Test
    fun anEmptiedPanelSlotClosesTheOpenPanel() = runComposeUiTest {
        val slots = MapFrameSlots()
        val state = MapScreenState(MemoryClusterPlacementStore(), { 0L }, 0L)
        slots.addQuickSettings("one", 0, FrameQuickSettings { Box {} })
        state.isQuickSettingsOpen = true
        setContent { QuickSettingsOpenReset(state, slots) }
        waitForIdle()
        assertTrue(state.isQuickSettingsOpen, "closed with a section still there")
        slots.removeQuickSettings("one")
        waitForIdle()
        assertFalse(state.isQuickSettingsOpen, "still open with no section left")
        slots.addQuickSettings("two", 0, FrameQuickSettings { Box {} })
        waitForIdle()
        assertFalse(state.isQuickSettingsOpen, "a new section opened the panel")
        assertNull(slots.quickSettings)
    }
}
