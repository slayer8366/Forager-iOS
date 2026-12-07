package com.zynergylabs.forager.app.frame

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The cluster's clamp and side snap (pre-build section 2, Android's `clampBelowChromeVerticalOffset` and `release`): the
 * cluster rests centred and moves by an offset; its top never above the strip's bottom, its bottom never below the tab
 * bar's top, or the home indicator's top in fullscreen.
 */
class ClusterBoundsTest {
    // A window 900 high, a cluster 200 high: centred, its top is at 350 and its bottom at 550.
    private val bounds = ClusterBounds(boxHeightPx = 900f, clusterHeightPx = 200f, topLimitPx = 150f, bottomLimitPx = 800f)

    @Test
    fun anOffsetInsideTheBoundsIsKept() {
        assertEquals(60f, clampClusterOffset(60f, bounds))
        assertEquals(-120f, clampClusterOffset(-120f, bounds))
    }

    @Test
    fun theBottomStopsAtTheBottomLimit() {
        // Bottom = 550 + offset <= 800, so the offset is at most 250.
        assertEquals(250f, clampClusterOffset(10_000f, bounds))
    }

    @Test
    fun theTopStopsAtTheTopLimit() {
        // Top = 350 + offset >= 150, so the offset is at least -200.
        assertEquals(-200f, clampClusterOffset(-10_000f, bounds))
    }

    @Test
    fun aClusterTallerThanTheRoomKeepsItsTopAtTheTopLimit() {
        val tight = bounds.copy(topLimitPx = 400f, bottomLimitPx = 500f)
        assertEquals(50f, clampClusterOffset(0f, tight))
    }

    @Test
    fun theBottomLimitIsTheTabBarsTopOutOfFullscreenAndTheHomeIndicatorsInIt() {
        assertEquals(780f, clusterBottomLimitPx(boxHeightPx = 900f, tabBarTopPx = 780f, bottomInsetPx = 34f))
        assertEquals(866f, clusterBottomLimitPx(boxHeightPx = 900f, tabBarTopPx = null, bottomInsetPx = 34f))
    }

    @Test
    fun aTabBarNotYetMeasuredStillKeepsTheClusterOutOfTheHomeIndicator() {
        assertEquals(866f, clusterBottomLimitPx(boxHeightPx = 900f, tabBarTopPx = 880f, bottomInsetPx = 34f))
    }

    @Test
    fun theSideChangesOnlyPastTheThreshold() {
        assertFalse(clusterOnLeftAfterDrag(onLeft = false, horizontalDragPx = -95f, thresholdPx = 96f))
        assertTrue(clusterOnLeftAfterDrag(onLeft = false, horizontalDragPx = -96f, thresholdPx = 96f))
        assertTrue(clusterOnLeftAfterDrag(onLeft = true, horizontalDragPx = 95f, thresholdPx = 96f))
        assertFalse(clusterOnLeftAfterDrag(onLeft = true, horizontalDragPx = 96f, thresholdPx = 96f))
        assertTrue(clusterOnLeftAfterDrag(onLeft = true, horizontalDragPx = -300f, thresholdPx = 96f))
    }
}
