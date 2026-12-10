package com.zynergylabs.forager.app.frame

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The two-height sheet's touches with the scrim's tap above a half sheet in place (app 48423279527: with a tap detector on
 * the host the half sheet no longer rose to full on a slow drag up): a slow drag up from the sheet's top edge still takes it
 * to full, and a tap above it, on the dimmed map in the host's box, still closes it. Touches, not semantic actions.
 */
@OptIn(ExperimentalTestApi::class)
class FrameSheetTouchTest {
    private fun state() = MapScreenState(MemoryClusterPlacementStore(), { 0L }, 0L)

    @Test
    fun aSlowDragUpFromTheHalfSheetsTopEdgeTakesItToFull() = runComposeUiTest {
        val state = state()
        state.sheet.show(FrameSheet(heights = FrameSheetHeights.HALF_AND_FULL) { BasicText("a tall sheet") })
        setContent { Box(Modifier.fillMaxSize()) { FrameSheetView(state, frameColors(), 0.dp, 0.dp, 0.dp, 800f, 40f) } }
        waitForIdle()
        assertEquals(FrameSheetRest.HALF, state.sheet.rest)
        // The tag sits after the sheet's offset, so this node's bounds are the drawn sheet: y 12 is its top edge.
        onNodeWithTag("frame.sheet").performTouchInput {
            val start = Offset(centerX, 12f)
            down(start)
            repeat(30) { moveBy(Offset(0f, -10f), delayMillis = 16) }
            advanceEventTime(300)
            up()
        }
        waitForIdle()
        assertEquals(FrameSheetRest.FULL, state.sheet.rest, "a slow drag up from the half sheet's top edge did not take it to full")
    }

    @Test
    fun aTapAboveTheHalfSheetClosesIt() = runComposeUiTest {
        val state = state()
        var told = 0
        state.sheet.show(FrameSheet(onDismissed = { told++ }, heights = FrameSheetHeights.HALF_AND_FULL) { BasicText("a tall sheet") })
        setContent { Box(Modifier.fillMaxSize()) { FrameSheetView(state, frameColors(), 0.dp, 0.dp, 0.dp, 800f, 40f) } }
        waitForIdle()
        // 100 px above the drawn sheet: inside the host's box, on the dimmed map.
        onNodeWithTag("frame.sheet").performTouchInput { click(Offset(centerX, -100f)) }
        waitForIdle()
        assertNull(state.sheet.shown, "a tap above the half sheet did not close it")
        assertTrue(told == 1, "the caller was told $told times")
    }

    private fun androidx.compose.ui.test.ComposeUiTest.halfSheet(state: MapScreenState) {
        state.sheet.show(FrameSheet(heights = FrameSheetHeights.HALF_AND_FULL) { BasicText("a tall sheet") })
        setContent { Box(Modifier.fillMaxSize()) { FrameSheetView(state, frameColors(), 0.dp, 0.dp, 0.dp, 800f, 40f) } }
        waitForIdle()
    }

    /** The rule from half (`sheetRestAfterDrag`): a slow drag down past the close distance closes the sheet. */
    @Test
    fun aSlowDragDownFromTheHalfSheetsTopEdgeClosesIt() = runComposeUiTest {
        val state = state()
        halfSheet(state)
        onNodeWithTag("frame.sheet").performTouchInput {
            down(Offset(centerX, 12f))
            repeat(30) { moveBy(Offset(0f, 10f), delayMillis = 16) }
            advanceEventTime(300)
            up()
        }
        waitForIdle()
        assertNull(state.sheet.shown, "a slow drag down of 300 px from half did not close the sheet")
    }

    @Test
    fun aDragThatStartsOnTheScrimMovesNothing() = runComposeUiTest {
        val state = state()
        halfSheet(state)
        val top = state.readout.sheetTopPx
        onNodeWithTag("frame.sheet").performTouchInput {
            down(Offset(centerX, -100f))
            repeat(20) { moveBy(Offset(0f, -10f), delayMillis = 16) }
            up()
        }
        waitForIdle()
        assertTrue(state.sheet.shown != null, "a drag that started on the scrim closed the sheet")
        assertEquals(FrameSheetRest.HALF, state.sheet.rest, "a drag on the scrim changed the sheet's rest")
        assertEquals(top, state.readout.sheetTopPx, "a drag on the scrim moved the sheet")
    }

    @Test
    fun aTapOnTheSheetsOwnContentDoesNotCloseIt() = runComposeUiTest {
        val state = state()
        halfSheet(state)
        onNodeWithTag("frame.sheet").performTouchInput { click(Offset(centerX, 80f)) }
        waitForIdle()
        assertTrue(state.sheet.shown != null, "a tap on the sheet's content closed it")
        assertEquals(FrameSheetRest.HALF, state.sheet.rest)
    }
}
