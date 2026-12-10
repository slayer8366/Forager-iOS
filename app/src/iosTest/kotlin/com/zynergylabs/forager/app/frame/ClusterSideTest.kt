package com.zynergylabs.forager.app.frame

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The cluster's side is the screen's in both orientations (RECORD -363, the owner: "As Android today: same in both
 * rotations", replacing part 2's "on the island side"): the landscape L starts on the screen's left, portrait's cluster on
 * its right, and a stored side reads back as the same screen side whichever landscape the phone is in.
 */
class ClusterSideTest {
    @Test
    fun theLandscapeLStartsOnTheLeftAndPortraitOnTheRight() {
        val cluster = ClusterState(MemoryClusterPlacementStore())
        assertTrue(cluster.placement(landscape = true).onLeft)
        assertFalse(cluster.placement(landscape = false).onLeft)
    }

    @Test
    fun aStoredSideIsTheScreensSide() {
        for (left in listOf(true, false)) {
            assertEquals(left, clusterScreenLeft(storedOnLeft = left))
        }
    }

    @Test
    fun aLandscapeSideMovedByADragIsKeptAsThatScreenSide() {
        val store = MemoryClusterPlacementStore()
        ClusterState(store).setPlacement(landscape = true, ClusterPlacement(onLeft = false, offsetDp = 0f), keep = true)
        assertFalse(clusterScreenLeft(ClusterState(store).placement(landscape = true).onLeft))
    }
}
