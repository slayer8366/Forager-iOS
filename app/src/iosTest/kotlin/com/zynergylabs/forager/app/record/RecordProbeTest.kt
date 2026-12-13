package com.zynergylabs.forager.app.record

import com.zynergylabs.forager.app.record.ui.NOT_HELD
import com.zynergylabs.forager.app.record.ui.RecordProbe
import com.zynergylabs.forager.app.record.ui.WayBackProbe
import com.zynergylabs.forager.app.record.ui.heldStampAfter
import com.zynergylabs.forager.app.record.ui.recordProbeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The record probe's `heldAtMs` (app run 49172315801: the Exit tap came after the 10 s hold of "Arrived" had ended, and the
 * test's own "tap 3.0 s later" was measured from when it saw "Arrived" to a print before the tap). The stamp is the uptime at
 * which a hold begins, kept until the next one begins.
 */
class RecordProbeTest {
    @Test
    fun aStampOnlyWhenAHoldBegins() {
        assertEquals(5_000L, heldStampAfter(wasHeld = false, nowHeld = true, nowMs = 5_000, stamp = NOT_HELD), "a hold began")
        assertEquals(5_000L, heldStampAfter(wasHeld = true, nowHeld = true, nowMs = 6_000, stamp = 5_000), "a hold went on")
        assertEquals(5_000L, heldStampAfter(wasHeld = true, nowHeld = false, nowMs = 15_000, stamp = 5_000), "a hold ended")
        assertEquals(NOT_HELD, heldStampAfter(wasHeld = false, nowHeld = false, nowMs = 1_000, stamp = NOT_HELD))
        assertEquals(20_000L, heldStampAfter(wasHeld = false, nowHeld = true, nowMs = 20_000, stamp = 5_000), "a second hold")
    }

    @Test
    fun theTextEndsWithHeldAtMsAndTheHoldsLength() {
        val way = WayBackProbe(atReturn = 5, ahead = 3, current = true, version = 12, atReturnPresent = true, uncoveredDp = 41)
        assertEquals("${way.text()};heldAtMs=1234;holdMs=10000", recordProbeText(way, 1_234))
        assertEquals("${WayBackProbe.NONE.text()};heldAtMs=-1;holdMs=4000", recordProbeText(WayBackProbe.NONE, NOT_HELD, holdMs = 4_000))
        assertEquals(ARRIVAL_HOLD_MILLIS, 10_000L, "the hold the app runs with is Android's")
    }

    @Test
    fun theProbeCarriesTheWayBackAndTheHoldsStart() {
        val probe = RecordProbe()
        assertTrue(probe.text.value.endsWith(";heldAtMs=-1;holdMs=$ARRIVAL_HOLD_MILLIS"), probe.text.value)
        val way = WayBackProbe(atReturn = 5, ahead = 3, current = true, version = 2, atReturnPresent = true, uncoveredDp = 20)
        probe.wayBack(way)
        probe.hold(nowHeld = false, nowMs = 1_000)
        assertEquals(recordProbeText(way, NOT_HELD), probe.text.value)
        probe.hold(nowHeld = true, nowMs = 182_320)
        probe.hold(nowHeld = true, nowMs = 183_000)
        assertEquals(recordProbeText(way, 182_320), probe.text.value, "the stamp is the hold's start")
        probe.hold(nowHeld = false, nowMs = 192_320)
        assertEquals(182_320L, probe.heldAtMs, "kept after the hold ends")
    }
}
