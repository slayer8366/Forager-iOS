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

    /**
     * S5, the decision: a cancelled touch never goes back, however far or fast it went; a lift goes by the usual rule. The
     * touch itself cannot be cancelled in this harness: Compose's skiko test input drops a cancel ("desktop don't have
     * cancel events as Android does", `InputDispatcher.skiko.kt`), so an earlier test of a cancelled drag waited forever
     * (full 48350446823, app run 48350512682). Whether iOS hands a cancel over as an already-consumed lift is a phone check.
     */
    @Test
    fun aCancelledSwipeNeverGoesBackAndALiftGoesByTheRule() {
        val width = 400f
        val flick = 500f
        for ((dx, speed) in listOf(300f to 0f, 50f to 2_000f, 390f to 3_000f)) {
            assertEquals(false, backSwipeEndGoesBack(cancelled = true, dx = dx, speed = speed, widthPx = width, flickPx = flick), "cancelled at $dx, $speed")
            assertEquals(true, backSwipeEndGoesBack(cancelled = false, dx = dx, speed = speed, widthPx = width, flickPx = flick), "lifted at $dx, $speed")
        }
        assertEquals(false, backSwipeEndGoesBack(cancelled = false, dx = 100f, speed = 100f, widthPx = width, flickPx = flick), "a short slow lift")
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
