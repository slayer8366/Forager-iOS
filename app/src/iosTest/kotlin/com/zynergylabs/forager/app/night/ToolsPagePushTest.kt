package com.zynergylabs.forager.app.night

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail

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
        var maxDuringDrag = -1f
        setContent {
            ToolsPage(tools, NightModeState(Memory()), reduceMotion = false)
            // The largest offset seen once the push has settled: the positive control that the page followed the finger.
            LaunchedEffect(Unit) {
                snapshotFlow { tools.settingsOffsetFraction }.collect { if (maxDuringDrag >= 0f) maxDuringDrag = maxOf(maxDuringDrag, it) }
            }
        }
        runOnUiThread { tools.settingsOpen = true }
        waitUntil(timeoutMillis = 3_000) { tools.settingsOffsetFraction < 0.002f }
        maxDuringDrag = 0f
        // One gesture, as a finger: down at the left edge, about 60 px to the right over 600 ms (past touch slop, short of a
        // third, far slower than a flick), held still for 300 ms, then up.
        onNodeWithTag("settings.page").performTouchInput {
            val y = height / 2f
            down(Offset(2f, y))
            repeat(12) {
                advanceEventTime(50)
                moveBy(Offset(5f, 0f))
            }
            advanceEventTime(300)
            move()
            advanceEventTime(50)
            up()
        }
        try {
            waitUntil(timeoutMillis = 3_000) { tools.settingsOffsetFraction < 0.002f }
        } catch (e: Throwable) {
            fail("did not spring back: offset ${tools.settingsOffsetFraction}, open ${tools.settingsOpen}, largest during the drag $maxDuringDrag ($e)")
        }
        assertTrue(maxDuringDrag > 0.01f, "positive control: the page followed the finger ($maxDuringDrag)")
        assertEquals(true, tools.settingsOpen, "a short slow drag closed Settings")
    }

    /**
     * Run 48227368824 (attempt 1): a long edge swipe left Settings up. The recording shows the page following the finger
     * unevenly (20, 31, 41, 83, 94, then 62 points of 2-point frames) and springing back while the finger was still past a
     * third. The page moved under the finger while its own touch handler measured the finger inside the moving page. This
     * drags half the page's width slowly and checks, during the drag, that the page is where the finger is (within 2% of
     * the width), then that a release past a third goes back.
     */
    @Test
    fun theSwipedPageFollowsTheFingerAndAReleasePastAThirdGoesBack() = runComposeUiTest {
        val tools = ToolsState()
        setContent { ToolsPage(tools, NightModeState(Memory()), reduceMotion = false) }
        runOnUiThread { tools.settingsOpen = true }
        waitUntil(timeoutMillis = 3_000) { tools.settingsOffsetFraction < 0.002f }
        val readings = mutableListOf<Pair<Float, Float>>()
        var widthPx = 0f
        onNodeWithTag("settings.page").performTouchInput { widthPx = width.toFloat() }
        val step = widthPx / 40f
        onNodeWithTag("settings.page").performTouchInput {
            down(Offset(2f, height / 2f))
            advanceEventTime(50)
            moveBy(Offset(step, 0f))
        }
        // Twenty slow steps to half the width, reading the page after each, the finger held down.
        repeat(19) { i ->
            onNodeWithTag("frame.page.tools").performTouchInput {
                advanceEventTime(50)
                moveBy(Offset(step, 0f))
            }
            waitForIdle()
            readings += (step * (i + 2) / widthPx) to tools.settingsOffsetFraction
        }
        val worst = readings.drop(2).maxOf { (finger, page) -> kotlin.math.abs(finger - (page)) }
        println("NIGHT-SWIPE finger vs page (fractions of the width): $readings")
        onNodeWithTag("frame.page.tools").performTouchInput {
            advanceEventTime(300)
            move()
            up()
        }
        assertTrue(worst < 0.02f, "the page did not follow the finger; worst gap $worst of the width: $readings")
        waitUntil(timeoutMillis = 3_000) { !tools.settingsOpen }
    }
}
