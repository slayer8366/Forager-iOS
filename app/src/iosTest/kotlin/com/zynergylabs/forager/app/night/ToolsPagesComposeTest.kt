package com.zynergylabs.forager.app.night

import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Step 5, piece B, drawn: the pages three deep with their back words as VoiceOver reads them (the page below's title), the
 * Settings page's slots (an empty one draws nothing; nightMode filled with the Night Mode rows; the footer pinned outside
 * the scrolling list), and the Tools page's two rows, "Offline Maps" and "Settings", in Android's order.
 */
@OptIn(ExperimentalTestApi::class)
class ToolsPagesComposeTest {
    private class Memory : AppThemePreferences {
        override fun read() = AppThemeMode.SYSTEM_DEFAULT
        override fun write(mode: AppThemeMode) {}
    }

    @Test
    fun threePagesDeepEachBackLabelledWithThePageBelow() = runComposeUiTest {
        val tools = ToolsState()
        setContent { ToolsPage(tools, NightModeState(Memory()), reduceMotion = true) }
        // Each page's back button read while its page is on top (a page under the top one is out of VoiceOver's reach).
        // The label VoiceOver reads is the merged node's descriptions and texts together (Compose UI 1.12.2,
        // Accessibility.ios.kt makeAccessibilityAttributedLabel): the button's own description only, its drawn words not
        // merged in again (app 51888321610, app-ui: "Tools, Tools").
        fun backLabel(tag: String): List<String>? {
            val merged = onNodeWithTag(tag).fetchSemanticsNode().config
            assertEquals(null, merged.getOrNull(SemanticsProperties.Text), "$tag: the drawn words are merged into the label")
            return merged.getOrNull(SemanticsProperties.ContentDescription)
        }
        // The top page's title is in the merged tree once, as a heading (VoiceOver's header); a lower page's is not.
        fun titles(title: String, count: Int) = onAllNodes(hasText(title) and isHeading()).assertCountEquals(count)
        onNodeWithTag("tools.settings").performClick()
        waitForIdle()
        assertEquals(listOf("Tools"), backLabel("settings.back"))
        titles("Settings", 1)
        onNodeWithTag("settings.sources").performClick()
        waitForIdle()
        assertEquals(listOf("Settings"), backLabel("sources.back"))
        titles("Sources & credits", 1)
        titles("Settings", 0)
        // A page under the top one is out of VoiceOver's reach: its back button is gone from the merged tree, the one
        // accessibility reads (Compose on iOS walks `replacedChildren`, which stops at a `clearAndSetSemantics` node). The
        // unmerged tree keeps a cleared node's children by design (`SemanticsNode.getChildren`, `includeReplacedSemantics =
        // !mergingEnabled`), so it is not the one to ask (app 51888321610).
        onNodeWithTag("settings.back").assertDoesNotExist()
        onNodeWithTag("sources.opensource").performClick()
        waitForIdle()
        assertEquals(listOf("Sources & credits"), backLabel("opensource.back"))
        titles("Open-source software", 1)
        titles("Sources & credits", 0)
        onNodeWithTag("settings.back").assertDoesNotExist()
        onNodeWithTag("sources.back").assertDoesNotExist()
        assertEquals(listOf(ToolsPageId.SETTINGS, ToolsPageId.SOURCES_AND_CREDITS, ToolsPageId.OPEN_SOURCE), tools.stack)
        onNodeWithTag("opensource.back").performClick()
        waitForIdle()
        assertEquals(listOf(ToolsPageId.SETTINGS, ToolsPageId.SOURCES_AND_CREDITS), tools.stack, "the back button popped more than one page")
    }

    @Test
    fun anEmptySlotDrawsNothingAndTheFooterIsOutsideTheList() = runComposeUiTest {
        val tools = ToolsState().apply { settingsOpen = true }
        val night = NightModeState(Memory())
        val slots = standardSettingsSlots(night, tools).apply {
            footer = { BasicText("Build 1 · 0.0.1", Modifier.testTag("test.footer")) }
        }
        setContent { ToolsPage(tools, night, reduceMotion = true, settings = slots) }
        onNodeWithTag("settings.section.nightMode").assertExists()
        onNodeWithTag("settings.section.sourcesAndCredits").assertExists()
        for (empty in listOf("units", "nightMaps", "map", "backup")) onNodeWithTag("settings.section.$empty").assertDoesNotExist()
        onNodeWithTag("settings.list").assertExists()
        onNodeWithTag("settings.footer").assertExists()
        onNodeWithTag("test.footer").assertExists()
    }

    @Test
    fun theToolsPageHasOfflineMapsThenSettings() = runComposeUiTest {
        val tools = ToolsState()
        var jumps = 0
        setContent { ToolsPage(tools, NightModeState(Memory()), reduceMotion = true, onOfflineMaps = { jumps++ }) }
        val offline = onNodeWithTag("tools.offlineMaps").fetchSemanticsNode()
        val settings = onNodeWithTag("tools.settings").fetchSemanticsNode()
        assertEquals(true, offline.boundsInRoot.top < settings.boundsInRoot.top, "Offline Maps is not above Settings")
        onNodeWithTag("tools.offlineMaps").performClick()
        waitForIdle()
        assertEquals(1, jumps)
        assertEquals(emptyList(), tools.stack, "the jump pushed a page on Tools")
    }

    @Test
    fun withNoJumpTheOfflineMapsRowIsNotShown() = runComposeUiTest {
        setContent { ToolsPage(ToolsState(), NightModeState(Memory()), reduceMotion = true) }
        onNodeWithTag("tools.offlineMaps").assertDoesNotExist()
        onNodeWithTag("tools.settings").assertExists()
    }
}
