package com.zynergylabs.forager.app.night

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The independent review of 0dc3129 (RECORD -350 round): S3, the back button as VoiceOver reads it (the page behind's title as
 * its label, "Back" as its hint, a button, no visible word added); S4, the Night Mode rows as radio buttons in one group,
 * as Android's `SettingsRadioRow`; S5, a touch cancelled after a long drag springs back rather than going back, and under
 * Reduce Motion a release short of going back snaps home in one frame.
 */
@OptIn(ExperimentalTestApi::class)
class SettingsPageReviewTest {
    private class Memory : AppThemePreferences {
        override fun read() = AppThemeMode.SYSTEM_DEFAULT
        override fun write(mode: AppThemeMode) {}
    }

    @Test
    fun theBackButtonIsLabelledWithTheToolsTitleAndHintedBack() = runComposeUiTest {
        val tools = ToolsState().apply { settingsOpen = true }
        setContent { ToolsPage(tools, NightModeState(Memory()), reduceMotion = true) }
        val config = onNodeWithTag("settings.back").fetchSemanticsNode().config
        assertEquals(listOf("Tools"), config.getOrNull(SemanticsProperties.ContentDescription))
        assertEquals(Role.Button, config.getOrNull(SemanticsProperties.Role))
        assertEquals("Back", config.getOrNull(SemanticsActions.OnClick)?.label, "the hint VoiceOver reads after the label")
    }

    @Test
    fun theNightModeRowsAreRadioButtonsInOneGroup() = runComposeUiTest {
        val tools = ToolsState().apply { settingsOpen = true }
        setContent { ToolsPage(tools, NightModeState(Memory()), reduceMotion = true) }
        AppThemeMode.entries.forEach { mode ->
            val config = onNodeWithTag(nightModeRowTag(mode)).fetchSemanticsNode().config
            assertEquals(Role.RadioButton, config.getOrNull(SemanticsProperties.Role), "${mode.name}'s role")
            assertEquals(mode == AppThemeMode.SYSTEM_DEFAULT, config.getOrNull(SemanticsProperties.Selected), "${mode.name} selected")
        }
        val group = onNodeWithTag("settings.night.group").fetchSemanticsNode().config
        assertTrue(group.contains(SemanticsProperties.SelectableGroup), "the rows' container is one selectable group")
    }

    @Test
    fun aTouchCancelledAfterALongDragSpringsBackAndKeepsSettingsOpen() = runComposeUiTest {
        val tools = ToolsState()
        setContent { ToolsPage(tools, NightModeState(Memory()), reduceMotion = false) }
        runOnUiThread { tools.settingsOpen = true }
        waitUntil(timeoutMillis = 3_000) { tools.settingsOffsetFraction < 0.002f }
        var widthPx = 0f
        onNodeWithTag("settings.page").performTouchInput { widthPx = width.toFloat() }
        onNodeWithTag("frame.page.tools").performTouchInput {
            down(Offset(2f, height / 2f))
            repeat(12) {
                advanceEventTime(50)
                moveBy(Offset(widthPx / 20f, 0f))
            }
        }
        waitForIdle()
        val during = tools.settingsOffsetFraction
        onNodeWithTag("frame.page.tools").performTouchInput { cancel() }
        assertTrue(during > 0.5f, "positive control: the drag took the page past half its width before the cancel ($during)")
        waitUntil(timeoutMillis = 3_000) { tools.settingsOffsetFraction < 0.002f }
        assertEquals(true, tools.settingsOpen, "a cancelled touch went back")
    }

    @Test
    fun underReduceMotionAShortReleaseSnapsHomeInOneFrame() = runComposeUiTest {
        val tools = ToolsState().apply { settingsOpen = true }
        setContent { ToolsPage(tools, NightModeState(Memory()), reduceMotion = true) }
        waitForIdle()
        onNodeWithTag("frame.page.tools").performTouchInput {
            down(Offset(2f, height / 2f))
            repeat(12) {
                advanceEventTime(50)
                moveBy(Offset(5f, 0f))
            }
            advanceEventTime(300)
            move()
        }
        waitForIdle()
        val during = tools.settingsOffsetFraction
        mainClock.autoAdvance = false
        onNodeWithTag("frame.page.tools").performTouchInput { up() }
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeByFrame()
        assertTrue(during > 0.01f, "positive control: the page followed the finger ($during)")
        assertTrue(tools.settingsOffsetFraction < 0.002f, "home within two frames of the release: ${tools.settingsOffsetFraction}")
        assertEquals(true, tools.settingsOpen)
    }
}
