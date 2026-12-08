package com.zynergylabs.forager.app.record

import com.zynergylabs.forager.app.frame.MapFrameSlots
import com.zynergylabs.forager.app.record.ui.installRecordSlots
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * J in the frame's part-2 slots: one install of the pill and the card, the way back as one keyed map-layer section beside
 * another piece's, and nothing refused (a second piece's sections are kept, not dropped).
 */
class RecordFrameSlotsTest {
    @Test
    fun jInstallsOnceAndKeepsAnotherPiecesMapLayers() {
        val slots = MapFrameSlots()
        slots.addMapLayers("another piece", 1) {}
        installRecordSlots(slots, MutableStateFlow(null), MainScope(), probe = null)
        assertNotNull(slots.clusterPill, "the pill installed")
        assertNotNull(slots.topCard, "the card installed")
        assertEquals(2, slots.mapLayerSections.size, "J's way back beside the other piece's layers")
        assertEquals(emptyList(), slots.refusals, "nothing refused")
    }
}
