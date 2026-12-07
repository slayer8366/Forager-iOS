package com.zynergylabs.forager.app.frame

import platform.Foundation.NSUserDefaults
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The cluster's side and height kept across restarts, portrait and landscape apart (Android's RECORD -711 rule). */
class ClusterPlacementStoreTest {
    private val suite = "frame-placement-test"
    private val defaults = NSUserDefaults(suiteName = suite)

    @AfterTest
    fun clear() = NSUserDefaults.standardUserDefaults.removePersistentDomainForName(suite)

    @Test
    fun nothingStoredReadsAsNothing() {
        val store = UserDefaultsClusterPlacementStore(defaults)
        store.clear()
        assertNull(store.read(landscape = false))
        assertNull(store.read(landscape = true))
    }

    @Test
    fun aPlacementReadsBackAndTheOrientationsAreApart() {
        val store = UserDefaultsClusterPlacementStore(defaults)
        store.clear()
        store.write(landscape = false, ClusterPlacement(onLeft = true, offsetDp = 81.5f))
        assertEquals(ClusterPlacement(onLeft = true, offsetDp = 81.5f), UserDefaultsClusterPlacementStore(defaults).read(landscape = false))
        assertNull(store.read(landscape = true))
        store.write(landscape = true, ClusterPlacement(onLeft = false, offsetDp = -20f))
        assertEquals(ClusterPlacement(onLeft = false, offsetDp = -20f), store.read(landscape = true))
        assertEquals(ClusterPlacement(onLeft = true, offsetDp = 81.5f), store.read(landscape = false))
    }

    @Test
    fun clearForgetsBoth() {
        val store = UserDefaultsClusterPlacementStore(defaults)
        store.write(landscape = false, ClusterPlacement(onLeft = true, offsetDp = 1f))
        store.write(landscape = true, ClusterPlacement(onLeft = true, offsetDp = 1f))
        store.clear()
        assertNull(store.read(landscape = false))
        assertNull(store.read(landscape = true))
    }
}
