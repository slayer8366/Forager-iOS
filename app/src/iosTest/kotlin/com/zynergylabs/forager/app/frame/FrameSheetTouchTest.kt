package com.zynergylabs.forager.app.frame

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.clickable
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

    /**
     * The review's S1, verified in Compose 1.12.2's `DragGestureDetector.kt:549` to `:565`: `onDragStart` is given the position
     * where touch slop was crossed, not the down, so a drag up that starts just below the sheet's edge read as "on the scrim".
     * The side is decided at the down now. Slow drags up from the top, the middle and the bottom of the grabber.
     */
    @Test
    fun aSlowDragUpFromAnywhereOnTheGrabberTakesTheHalfSheetToFull() = runComposeUiTest {
        val state = state()
        halfSheetIn(this, state)
        for (at in listOf(0.1f, 0.5f, 0.9f)) {
            if (state.sheet.shown == null) {
                state.sheet.show(FrameSheet(heights = FrameSheetHeights.HALF_AND_FULL) { BasicText("a tall sheet") })
                waitForIdle()
            }
            assertEquals(FrameSheetRest.HALF, state.sheet.rest)
            onNodeWithTag("frame.sheet.grabber").performTouchInput {
                down(Offset(centerX, height * at))
                repeat(30) { moveBy(Offset(0f, -10f), delayMillis = 16) }
                advanceEventTime(300)
                up()
            }
            waitForIdle()
            assertEquals(FrameSheetRest.FULL, state.sheet.rest, "a slow drag up from ${(at * 100).toInt()}% down the grabber did not take the sheet to full")
            state.sheet.dismiss()
            waitForIdle()
        }
    }

    @Test
    fun aDragOnAScrollingChildAtFullHeightDoesNotMoveTheSheet() = runComposeUiTest {
        val state = state()
        state.sheet.show(FrameSheet(heights = FrameSheetHeights.HALF_AND_FULL) {
            androidx.compose.foundation.layout.Column(
                Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState()).testTag("test.scroller"),
            ) { repeat(80) { BasicText("line $it") } }
        })
        state.sheet.expand()
        setContent { Box(Modifier.fillMaxSize()) { FrameSheetView(state, frameColors(), 0.dp, 0.dp, 0.dp, 800f, 40f) } }
        waitForIdle()
        val top = state.readout.sheetTopPx
        onNodeWithTag("test.scroller").performTouchInput {
            down(center)
            repeat(20) { moveBy(Offset(0f, -10f), delayMillis = 16) }
            up()
        }
        waitForIdle()
        assertEquals(FrameSheetRest.FULL, state.sheet.rest)
        assertEquals(top, state.readout.sheetTopPx, "a scroll in the sheet's content moved the sheet")
        assertTrue(state.sheet.shown != null)
    }

    @Test
    fun aTapAChildTookDoesNotCloseTheSheet() = runComposeUiTest {
        val state = state()
        var clicks = 0
        state.sheet.show(FrameSheet(heights = FrameSheetHeights.HALF_AND_FULL) {
            BasicText("a button", Modifier.clickable { clicks++ }.testTag("test.button"))
        })
        setContent { Box(Modifier.fillMaxSize()) { FrameSheetView(state, frameColors(), 0.dp, 0.dp, 0.dp, 800f, 40f) } }
        waitForIdle()
        onNodeWithTag("test.button").performTouchInput { click(center) }
        waitForIdle()
        assertEquals(1, clicks, "the child did not get its tap")
        assertTrue(state.sheet.shown != null, "a tap the child took closed the sheet")
    }

    /** Landscape: the sheet is 640 wide and centred; a tap on the dimmed map beside it closes it (the scrim's own box). */
    @Test
    fun aTapBesideThe640PtSheetClosesIt() = runComposeUiTest {
        val state = state()
        state.sheet.show(FrameSheet(heights = FrameSheetHeights.HALF_AND_FULL) { BasicText("a tall sheet") })
        setContent { Box(Modifier.size(900.dp, 400.dp)) { FrameSheetView(state, frameColors(), 0.dp, 0.dp, 0.dp, 400f, 0f) } }
        waitForIdle()
        onNodeWithTag("frame.sheet.scrim").performTouchInput { click(Offset(20f, height - 20f)) }
        waitForIdle()
        assertNull(state.sheet.shown, "a tap beside the 640 pt sheet did not close it")
    }

    private fun halfSheetIn(test: androidx.compose.ui.test.ComposeUiTest, state: MapScreenState) = with(test) {
        state.sheet.show(FrameSheet(heights = FrameSheetHeights.HALF_AND_FULL) { BasicText("a tall sheet") })
        setContent { Box(Modifier.fillMaxSize()) { FrameSheetView(state, frameColors(), 0.dp, 0.dp, 0.dp, 800f, 40f) } }
        waitForIdle()
    }
}
