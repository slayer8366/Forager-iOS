package com.zynergylabs.forager.app.record

import com.zynergylabs.forager.app.frame.MapFrameSlots
import com.zynergylabs.forager.app.record.ui.installRecordSlots
import com.zynergylabs.forager.app.record.ui.syncTopCard
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * J in the frame's part-2 slots: one install each of the pill and the landscape pill, the way back as one keyed map-layer
 * section beside another piece's, the card in `topCard` only while navigating (so the strip draws no divider or empty box
 * otherwise) and the same instance put back every time without a refusal.
 */
class RecordFrameSlotsTest {
    @Test
    fun jInstallsOnceAndKeepsAnotherPiecesMapLayers() {
        val slots = MapFrameSlots()
        slots.addMapLayers("another piece", 1) {}
        installRecordSlots(slots, MutableStateFlow(null), MainScope(), probe = null)
        assertNotNull(slots.clusterPill, "the pill installed")
        assertNotNull(slots.landscapeClusterPill, "the landscape pill installed")
        assertNull(slots.topCard, "no card while nothing navigates")
        assertEquals(2, slots.mapLayerSections.size, "J's way back beside the other piece's layers")
        assertEquals(emptyList(), slots.refusals, "nothing refused")
    }

    @Test
    fun theCardIsInTheSlotOnlyWhileNavigatingAndPuttingItBackIsNeverRefused() {
        val slots = MapFrameSlots()
        val card = installRecordSlots(slots, MutableStateFlow(null), MainScope(), probe = null)
        syncTopCard(slots, card, navigationShown = false)
        assertNull(slots.topCard, "not navigating: no card, so the strip draws no divider")
        repeat(3) {
            syncTopCard(slots, card, navigationShown = true)
            assertSame(card, slots.topCard, "navigating: the card")
            syncTopCard(slots, card, navigationShown = true)
            assertSame(card, slots.topCard, "set again while in: unchanged")
            syncTopCard(slots, card, navigationShown = false)
            assertNull(slots.topCard, "navigation over: out again")
        }
        assertEquals(emptyList(), slots.refusals, "the same card put back is never refused")
    }

    /** Review S3: another owner's card in the slot is never taken out by J, shown or hidden; J's goes in only when it is free. */
    @Test
    fun anotherOwnersCardIsLeftAlone() {
        val slots = MapFrameSlots()
        val card = installRecordSlots(slots, MutableStateFlow(null), MainScope(), probe = null)
        val foreign: @androidx.compose.runtime.Composable () -> Unit = {}
        slots.topCard = foreign
        syncTopCard(slots, card, navigationShown = false)
        assertSame(foreign, slots.topCard, "J not navigating takes out no one else's card")
        syncTopCard(slots, card, navigationShown = true)
        assertSame(foreign, slots.topCard, "J navigating does not replace another owner's card")
        syncTopCard(slots, card, navigationShown = false)
        assertSame(foreign, slots.topCard, "and leaves it when navigation ends")
        slots.topCard = null
        syncTopCard(slots, card, navigationShown = true)
        assertSame(card, slots.topCard, "the slot free: J's card")
        println("RECORD-SCREEN foreign top card: refusals=${slots.refusals}")
    }
}
