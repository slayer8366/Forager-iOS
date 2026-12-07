package com.zynergylabs.forager.app.frame

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/**
 * A press held 0.8 s on the cluster's handle, then a drag, moves the cluster (RECORD -352; report
 * `docs/audits/2026-12-07-flaky-tests-ios.md`, section 3). The UI tests' long press now holds 3 s, so that a late main thread
 * on a slow runner cannot end the long press before Compose's 500 ms; this test keeps what their 0.8 s hold also caught, a
 * long press that needs longer than 0.8 s, on the test's own clock, where no runner's speed enters. A real touch at the
 * handle's coordinates, not a semantic action: the claim is that a finger's long press there starts the drag.
 */
@OptIn(ExperimentalTestApi::class)
class FrameClusterLongPressTest {

    @Test
    fun aPressHeldForPointEightSecondsThenADragMovesTheClusterDown() = runComposeUiTest {
        val state = MapScreenState(MemoryClusterPlacementStore(), { 0L }, 0L)
        setContent {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                FrameCluster(
                    state, MapFrameSlots(), frameColors(),
                    ClusterInputs(
                        boxHeightPx = constraints.maxHeight.toFloat(),
                        topLimitPx = 0f,
                        tabBarTopPx = null,
                        safeBottomPx = 0f,
                        safeLeft = 0.dp,
                        safeRight = 0.dp,
                        landscape = false,
                        onToggleFullscreen = {},
                        onNorth = {},
                        onLocate = {},
                    ),
                )
            }
        }
        waitForIdle()
        val before = state.cluster.placement(landscape = false)
        onNodeWithTag("frame.cluster.minimise").performTouchInput {
            down(center)
            advanceEventTime(HOLD_MILLIS)
            repeat(6) { moveBy(Offset(0f, 10.dp.toPx())) }
            up()
        }
        waitForIdle()
        val after = state.cluster.placement(landscape = false)
        println("CLUSTER long press ${HOLD_MILLIS} ms then 60 dp down: offset ${before.offsetDp} -> ${after.offsetDp} dp, minimised=${state.cluster.isMinimised}")
        assertEquals(60f, after.offsetDp - before.offsetDp, 1f, "a press held ${HOLD_MILLIS} ms then a 60 dp drag did not move the cluster 60 dp down")
        assertEquals(before.onLeft, after.onLeft, "a drag with no sideways move changed the side")
        assertFalse(state.cluster.isMinimised, "the long press was taken as a tap on Hide map controls")
    }

    private companion object {
        /** The UI tests' hold before RECORD -352: what a long press must not need more than. */
        const val HOLD_MILLIS = 800L
    }
}
