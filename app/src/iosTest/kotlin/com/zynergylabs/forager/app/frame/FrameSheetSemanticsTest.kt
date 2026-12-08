package com.zynergylabs.forager.app.frame

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * The review's S3: VoiceOver's "Close" on the grabber and on the scrim closes the sheet and tells its caller once. The
 * one place a semantic action, not a coordinate touch, is the thing under test: it is what VoiceOver sends.
 */
@OptIn(ExperimentalTestApi::class)
class FrameSheetSemanticsTest {
    private fun state() = MapScreenState(MemoryClusterPlacementStore(), { 0L }, 0L)

    private fun closesBy(tag: String) = runComposeUiTest {
        val state = state()
        var told = 0
        state.sheet.show(FrameSheet(onDismissed = { told++ }) { BasicText("a sheet") })
        setContent {
            Box(Modifier.fillMaxSize()) {
                FrameSheetView(state, frameColors(), 0.dp, 0.dp, 0.dp)
            }
        }
        onNodeWithTag(tag).performSemanticsAction(SemanticsActions.OnClick)
        waitForIdle()
        assertNull(state.sheet.shown, "$tag's Close left the sheet up")
        assertEquals(1, told, "$tag's Close told the caller $told times")
        onAllNodesWithTag("frame.sheet").assertCountEquals(0)
        println("SHEET $tag's Close action closed the sheet, caller told once")
    }

    @Test
    fun theGrabbersCloseActionClosesTheSheet() = closesBy("frame.sheet.grabber")

    @Test
    fun theScrimsCloseActionClosesTheSheet() = closesBy("frame.sheet.scrim")

    /** The review's S5: a two-height sheet's grabber offers "Expand" and "Collapse" to VoiceOver and Switch Control. */
    @Test
    fun theGrabbersExpandAndCollapseActionsMoveATwoHeightSheet() = runComposeUiTest {
        val state = state()
        state.sheet.show(FrameSheet(heights = FrameSheetHeights.HALF_AND_FULL) { BasicText("a tall sheet") })
        setContent { Box(Modifier.fillMaxSize()) { FrameSheetView(state, frameColors(), 0.dp, 0.dp, 0.dp, 800f, 40f) } }
        fun act(label: String) {
            val actions = onNodeWithTag("frame.sheet.grabber").fetchSemanticsNode().config[SemanticsActions.CustomActions]
            actions.first { it.label == label }.action()
            waitForIdle()
        }
        assertEquals(FrameSheetRest.HALF, state.sheet.rest)
        act("Expand")
        assertEquals(FrameSheetRest.FULL, state.sheet.rest, "Expand")
        act("Collapse")
        assertEquals(FrameSheetRest.HALF, state.sheet.rest, "Collapse")
        println("SHEET Expand and Collapse moved the two-height sheet")
    }

    @Test
    fun aOneHeightSheetsGrabberOffersNoRests() = runComposeUiTest {
        val state = state()
        state.sheet.show(FrameSheet { BasicText("a sheet") })
        setContent { Box(Modifier.fillMaxSize()) { FrameSheetView(state, frameColors(), 0.dp, 0.dp, 0.dp) } }
        val config = onNodeWithTag("frame.sheet.grabber").fetchSemanticsNode().config
        assertNull(config.getOrElseNullable(SemanticsActions.CustomActions) { null })
    }
}
