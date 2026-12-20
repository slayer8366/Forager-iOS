package com.zynergylabs.forager.app.frame

import com.zynergylabs.forager.app.map.TILE_SERVER_IS_PLACEHOLDER
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

/**
 * The review's S1: every build of the frame's view controller (as SwiftUI may rebuild it) reads [frameProcess], which hands
 * back the same holder and the same platform, so the person's state survives and no second location manager is made; a later call's arguments are not read.
 */
class FrameProcessTest {
    @Test
    fun aSecondBuildSharesTheHolderAndThePlatform() {
        val first = frameProcess(listOf(MAP_FRAME_ARGUMENT), 1_000L)
        first.state.tab = FrameTab.JOURNAL
        first.state.cluster.isMinimised = true
        // Not mapFrameViewController() here: a view controller made in the test and never shown is freed later by the
        // collector, off the main thread, and the test process crashed in a later class in run 47648390517 (inferred).
        frameProcess(listOf(MAP_FRAME_ARGUMENT), 1_000L)
        val second = frameProcess(listOf(MAP_FRAME_ARGUMENT, "frame-ui-test", "frame-post-short"), 2_000L)
        assertSame(first, second)
        assertSame(first.state, second.state)
        assertSame(first.platform, second.platform)
        assertEquals(FrameTab.JOURNAL, second.state.tab)
        assertEquals(true, second.state.cluster.isMinimised)
        assertEquals(1_000L, second.state.processStartEpochMillis)
        assertNull(second.state.messages.current, "a later build's arguments posted a message")
        assertNull(second.probe, "a later build's arguments turned the probe on")
        // P6b: the product's launch (no debug argument) turns the server's style on exactly when the build has an address.
        assertEquals(!TILE_SERVER_IS_PLACEHOLDER, first.slots.baseStyleFromServer)
        assertSame(first.slots.mapTypeChoice?.chosen, first.slots.shownMapType)
        println("FRAMEPROCESS one holder and one platform across three calls")
    }
}
