package com.zynergylabs.forager.app.night

import com.zynergylabs.forager.app.frame.FrameTab
import com.zynergylabs.forager.app.frame.MapScreenState
import com.zynergylabs.forager.app.frame.MemoryClusterPlacementStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * Step 5, piece B (the planner's seams, 2026-12-26; the designer's 3.1 and 3.5; RECORD -409): the Tools tab's pages as a
 * stack three deep (Tools > Settings > Sources & credits > Open-source software), each page pushed only from its parent;
 * the back words are the page below's title; a re-tap of the Tools tab goes back to Tools; a tab change keeps the stack;
 * openSettingsAtTop (S4) opens Settings at its top.
 */
class ToolsStackTest {
    @Test
    fun pagesPushThreeDeepEachFromItsParentAndPopOneAtATime() {
        val tools = ToolsState()
        assertEquals(emptyList(), tools.stack, "the Tools page alone at first")
        assertFalse(tools.push(ToolsPageId.SOURCES_AND_CREDITS), "Sources & credits pushed from Tools")
        assertTrue(tools.push(ToolsPageId.SETTINGS))
        assertFalse(tools.push(ToolsPageId.OPEN_SOURCE), "Open-source software pushed from Settings")
        assertTrue(tools.push(ToolsPageId.SOURCES_AND_CREDITS))
        assertTrue(tools.push(ToolsPageId.OPEN_SOURCE))
        assertFalse(tools.push(ToolsPageId.SETTINGS), "a fourth page")
        assertEquals(listOf(ToolsPageId.SETTINGS, ToolsPageId.SOURCES_AND_CREDITS, ToolsPageId.OPEN_SOURCE), tools.stack)
        tools.pop()
        assertEquals(listOf(ToolsPageId.SETTINGS, ToolsPageId.SOURCES_AND_CREDITS), tools.stack, "back pops one page, not two")
        tools.pop()
        tools.pop()
        assertEquals(emptyList(), tools.stack)
        tools.pop()
        assertEquals(emptyList(), tools.stack, "back at Tools does nothing")
    }

    @Test
    fun theBackWordsAreThePageBelowsTitle() {
        assertEquals("Tools", backTitleOf(ToolsPageId.SETTINGS))
        assertEquals("Settings", backTitleOf(ToolsPageId.SOURCES_AND_CREDITS))
        assertEquals("Sources & credits", backTitleOf(ToolsPageId.OPEN_SOURCE))
        assertEquals(listOf("Settings", "Sources & credits", "Open-source software"), ToolsPageId.entries.map { it.title })
    }

    @Test
    fun theOldSettingsFlagIsTheFirstPage() {
        val tools = ToolsState()
        tools.settingsOpen = true
        assertEquals(listOf(ToolsPageId.SETTINGS), tools.stack)
        tools.push(ToolsPageId.SOURCES_AND_CREDITS)
        assertTrue(tools.settingsOpen)
        tools.settingsOpen = false
        assertEquals(emptyList(), tools.stack)
    }

    @Test
    fun aReTapOfTheToolsTabGoesBackToToolsAndOtherTapsDoNot() {
        val tools = ToolsState()
        val frame = MapScreenState(MemoryClusterPlacementStore(), { 0L }, 0L)
        frame.onTabReselected = { if (it == FrameTab.TOOLS) tools.popToRoot() }
        frame.tapTab(FrameTab.TOOLS)
        assertEquals(FrameTab.TOOLS, frame.tab)
        tools.push(ToolsPageId.SETTINGS)
        tools.push(ToolsPageId.SOURCES_AND_CREDITS)
        tools.push(ToolsPageId.OPEN_SOURCE)
        // A tab change and a return keep the stack (the tab's own stack, as iPhone's tabs).
        frame.tapTab(FrameTab.JOURNAL)
        frame.tapTab(FrameTab.TOOLS)
        assertEquals(3, tools.stack.size, "leaving the tab and coming back lost the stack")
        // The re-tap: the selected tab tapped again.
        frame.tapTab(FrameTab.TOOLS)
        assertEquals(FrameTab.TOOLS, frame.tab)
        assertEquals(emptyList(), tools.stack, "a re-tap of Tools did not go back to the Tools page")
        // Maps' and Journal's re-taps: no ruling, left as before (select only).
        tools.push(ToolsPageId.SETTINGS)
        frame.tapTab(FrameTab.MAPS)
        frame.tapTab(FrameTab.MAPS)
        assertEquals(listOf(ToolsPageId.SETTINGS), tools.stack)
    }

    @Test
    fun aTapClosesFullscreenAndTheQuickSettingsAsBefore() {
        val frame = MapScreenState(MemoryClusterPlacementStore(), { 0L }, 0L)
        frame.isFullscreen = true
        frame.isQuickSettingsOpen = true
        frame.tapTab(FrameTab.MAPS)
        assertFalse(frame.isFullscreen)
        assertFalse(frame.isQuickSettingsOpen)
    }

    /** S4: the settings-reset notice's "Settings" opens Settings at its top, whatever was pushed and wherever it was scrolled. */
    @Test
    fun openSettingsAtTopLeavesSettingsAloneOnTheStackAtItsTop() {
        val tools = ToolsState()
        tools.push(ToolsPageId.SETTINGS)
        val before = tools.scrollOf(ToolsPageId.SETTINGS)
        assertSame(before, tools.scrollOf(ToolsPageId.SETTINGS), "a page's scroll is kept while it is on the stack")
        tools.push(ToolsPageId.SOURCES_AND_CREDITS)
        tools.openSettingsAtTop()
        assertEquals(listOf(ToolsPageId.SETTINGS), tools.stack)
        val after = tools.scrollOf(ToolsPageId.SETTINGS)
        assertNotSame(before, after, "Settings kept its old scroll")
        assertEquals(0, after.value)
    }

    /** -409 Q5: "Offline Maps" switches to the Journal tab on its Offline maps part; Tools is left as it was. */
    @Test
    fun theOfflineMapsRowJumpsToTheJournalAndLeavesToolsAsItWas() {
        val tools = ToolsState()
        val frame = MapScreenState(MemoryClusterPlacementStore(), { 0L }, 0L)
        frame.tab = FrameTab.TOOLS
        var shown = 0
        frame.jumpToJournal { shown++; true }
        assertEquals(FrameTab.JOURNAL, frame.tab)
        assertEquals(1, shown)
        assertEquals(emptyList(), tools.stack)
    }
}
