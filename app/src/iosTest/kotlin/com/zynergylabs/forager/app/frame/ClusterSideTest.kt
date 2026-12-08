package com.zynergylabs.forager.app.frame

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The landscape side kept as "on the island side" (part 2's pre-build 2; Android's port or punch-hole side): turning from
 * one landscape to the other keeps the cluster on the same edge of the phone; portrait's side is the screen's.
 */
class ClusterSideTest {
    @Test
    fun portraitIsTheScreensSide() {
        assertEquals(true, clusterScreenLeft(landscape = false, storedOnLeft = true, islandOnLeft = false))
        assertEquals(false, clusterStoredSide(landscape = false, screenLeft = false, islandOnLeft = true))
    }

    @Test
    fun onTheIslandSideFollowsTheIslandAcrossATurn() {
        assertEquals(true, clusterScreenLeft(landscape = true, storedOnLeft = true, islandOnLeft = true))
        assertEquals(false, clusterScreenLeft(landscape = true, storedOnLeft = true, islandOnLeft = false))
    }

    @Test
    fun storingAndReadingBackAgree() {
        for (island in listOf(true, false, null)) for (left in listOf(true, false)) {
            val stored = clusterStoredSide(landscape = true, screenLeft = left, islandOnLeft = island)
            assertEquals(left, clusterScreenLeft(landscape = true, storedOnLeft = stored, islandOnLeft = island), "island $island, left $left")
        }
    }

    @Test
    fun anUnknownIslandIsTakenAsLeft() {
        assertTrue(clusterScreenLeft(landscape = true, storedOnLeft = true, islandOnLeft = null))
    }
}
