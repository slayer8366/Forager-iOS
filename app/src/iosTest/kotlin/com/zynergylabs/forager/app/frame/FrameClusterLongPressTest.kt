package com.zynergylabs.forager.app.frame

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/**
 * A press held 0.8 s on the cluster's handle, then a drag, moves the cluster; one held 0.3 s does not (RECORD -352; report
 * `docs/audits/2026-12-07-flaky-tests-ios.md`, section 3). The UI tests' long press now holds 3 s, so that a late main thread
 * on a slow runner cannot end the long press before Compose's 500 ms; these tests keep what their 0.8 s hold also caught, a
 * long press that needs longer than 0.8 s, on the test's own clock, where no runner's speed enters. Real touches at the
 * handle's coordinates, not a semantic action: the claim is that a finger's long press there starts the drag.
 *
 * The clock is driven by hand (`autoAdvance` off): the down, then the hold as one advance of the clock, then the moves. With
 * the hold given as event time inside one injection (run 47899274963), the long press's timeout ran only after some of the
 * moves had been handed in, and the cluster moved 30 dp of 60: a test-harness ordering, not a hold. The 0.3 s case shows the
 * hold is what starts the drag, so a long press that began at the down would fail it.
 */
@OptIn(ExperimentalTestApi::class)
class FrameClusterLongPressTest {

    @Test
    fun aPressHeldForPointEightSecondsThenADragMovesTheClusterDown() = runComposeUiTest {
        val (before, after, minimised) = pressHoldThenDrag(HOLD_MILLIS)
        assertEquals(60f, after.offsetDp - before.offsetDp, 1f, "a press held $HOLD_MILLIS ms then a 60 dp drag did not move the cluster 60 dp down")
        assertEquals(before.onLeft, after.onLeft, "a drag with no sideways move changed the side")
        assertFalse(minimised, "the long press was taken as a tap on Hide map controls")
    }

    @Test
    fun aPressHeldForPointThreeSecondsThenADragLeavesTheClusterWhereItWas() = runComposeUiTest {
        val (before, after, minimised) = pressHoldThenDrag(SHORT_HOLD_MILLIS)
        assertEquals(before, after, "a press held $SHORT_HOLD_MILLIS ms, under the 500 ms long press, moved the cluster")
        assertFalse(minimised, "a press that moved off the handle was taken as a tap on Hide map controls")
    }

    private data class Outcome(val before: ClusterPlacement, val after: ClusterPlacement, val minimised: Boolean)

    private fun ComposeUiTest.pressHoldThenDrag(holdMillis: Long): Outcome {
        val state = MapScreenState(MemoryClusterPlacementStore(), { 0L }, 0L)
        var composeDensity = 0f
        setContent {
            composeDensity = LocalDensity.current.density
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
        // The moves in the composition's own pixels (LocalDensity), which the cluster divides by: run 47912020938 moved the
        // cluster 30 dp of 60 on every one of its runs, the 0.3 s control 0, as a density twice the injection's would.
        val stepPx = 10f * composeDensity
        var injectionDensity = 0f
        mainClock.autoAdvance = false
        onNodeWithTag("frame.cluster.minimise").performTouchInput {
            injectionDensity = density
            down(center)
        }
        mainClock.advanceTimeBy(holdMillis, ignoreFrameDuration = true)
        // One move a frame, as a finger's touches come (RECORD -352): with all six moves in one injection and no frame
        // between them, the handle cannot follow the finger, and the cluster stopped at 30 dp, three moves in, the first
        // past the 48 dp handle's half height (runs 47899274963, 47912020938, 47975675793; densities 1.0 and 1.0). The
        // offset after each move is printed, so a run shows which moves the drag took.
        repeat(6) { i ->
            onNodeWithTag("frame.cluster.minimise", useUnmergedTree = true).performTouchInput { moveBy(Offset(0f, stepPx)) }
            mainClock.advanceTimeByFrame()
            println("CLUSTER hold $holdMillis ms, move ${i + 1}: offset ${state.cluster.placement(landscape = false).offsetDp} dp")
        }
        onNodeWithTag("frame.cluster.minimise", useUnmergedTree = true).performTouchInput { up() }
        mainClock.autoAdvance = true
        waitForIdle()
        val after = state.cluster.placement(landscape = false)
        println("CLUSTER densities: composition $composeDensity, touch injection $injectionDensity")
        println("CLUSTER press held $holdMillis ms then 60 dp down: offset ${before.offsetDp} -> ${after.offsetDp} dp, minimised=${state.cluster.isMinimised}")
        return Outcome(before, after, state.cluster.isMinimised)
    }

    private companion object {
        /** The UI tests' hold before RECORD -352: what a long press must not need more than. */
        const val HOLD_MILLIS = 800L

        /** Under Compose's 500 ms long press on iOS. */
        const val SHORT_HOLD_MILLIS = 300L
    }
}
