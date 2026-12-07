package com.zynergylabs.forager.app.night

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The review's S4: where the Settings push stands ([ToolsState.settingsOffsetFraction], what the UI tests' probe reports)
 * follows the push live: 0 once Settings has slid in; back to 0 after a short, slow drag from the left edge, with Settings
 * still open; 1 once it has gone. The drag is a touch at coordinates, as a finger's.
 */
@OptIn(ExperimentalTestApi::class)
class ToolsPagePushTest {
    private class Memory : AppThemePreferences {
        override fun read() = AppThemeMode.SYSTEM_DEFAULT
        override fun write(mode: AppThemeMode) {}
    }

    @Test
    fun theOffsetReadsZeroOnceOpenAndOneOnceClosed() = runComposeUiTest {
        val tools = ToolsState()
        setContent { ToolsPage(tools, NightModeState(Memory()), reduceMotion = false) }
        waitForIdle()
        assertEquals(1f, tools.settingsOffsetFraction, "closed before anything is pushed")
        runOnUiThread { tools.settingsOpen = true }
        waitUntil(timeoutMillis = 3_000) { tools.settingsOffsetFraction < 0.002f }
        runOnUiThread { tools.settingsOpen = false }
        waitUntil(timeoutMillis = 3_000) { tools.settingsOffsetFraction > 0.998f }
    }

    @Test
    fun aShortSlowDragFromTheEdgeSpringsBackToZero() = runComposeUiTest {
        val tools = ToolsState()
        setContent { ToolsPage(tools, NightModeState(Memory()), reduceMotion = false) }
        runOnUiThread { tools.settingsOpen = true }
        waitUntil(timeoutMillis = 3_000) { tools.settingsOffsetFraction < 0.002f }
        var during = 0f
        onNodeWithTag("settings.page").performTouchInput {
            val y = height / 2f
            down(Offset(2f, y))
            // About 60 px over 600 ms: past touch slop, short of a third, far slower than a flick.
            repeat(12) {
                advanceEventTime(50)
                moveBy(Offset(5f, 0f))
            }
            advanceEventTime(300)
            move()
        }
        waitForIdle()
        during = tools.settingsOffsetFraction
        onNodeWithTag("settings.page").performTouchInput { up() }
        assertTrue(during > 0.01f, "positive control: the page followed the finger before release ($during)")
        waitUntil(timeoutMillis = 3_000) { tools.settingsOffsetFraction < 0.002f }
        assertEquals(true, tools.settingsOpen, "a short slow drag closed Settings")
    }
}
