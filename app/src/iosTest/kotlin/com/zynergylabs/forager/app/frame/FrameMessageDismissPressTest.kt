package com.zynergylabs.forager.app.frame

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * "Dismiss did not dismiss" (app 48227368824: the ✕ held its pressed look for about 4.5 s after a tap, then let go with the
 * message still up): does a recomposition of the bar while the ✕ is held cancel the press? The bar is recomposed mid-press
 * the ways the frame recomposes it (its insets, the map tab, another message queued behind it); the release must still
 * dismiss, once. A touch, not a semantic click: the press is what is under test.
 */
@OptIn(ExperimentalTestApi::class)
class FrameMessageDismissPressTest {
    @Test
    fun aPressHeldWhileTheBarRecomposesStillDismissesOnRelease() = runComposeUiTest {
        val state = MapScreenState(MemoryClusterPlacementStore(), { 0L }, 0L)
        // The tap count is the probe's reading, made only while probing (the review's S4).
        state.readout.probing = true
        state.messages.post(FrameMessage("held", withDismiss = true, duration = FrameMessageDuration.UNTIL_DISMISSED))
        var bottom by mutableStateOf(0.dp)
        setContent {
            Box(Modifier.fillMaxSize()) { FrameMessageBar(state, frameColors(), bottom, 0.dp, 0.dp) }
        }
        waitForIdle()
        onNodeWithTag("frame.message.dismiss").performTouchInput { down(center) }
        waitForIdle()
        bottom = 2.dp
        waitForIdle()
        state.tab = FrameTab.JOURNAL
        waitForIdle()
        state.tab = FrameTab.MAPS
        waitForIdle()
        state.messages.post(FrameMessage("behind"))
        waitForIdle()
        bottom = 0.dp
        waitForIdle()
        onNodeWithTag("frame.message.dismiss").performTouchInput { up() }
        waitForIdle()
        assertEquals(1, state.readout.messageDismissTaps, "the release after the recompositions was not a click")
        assertEquals("behind", state.messages.current?.message?.text, "the held message was not dismissed")
    }
}
