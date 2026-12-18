package com.zynergylabs.forager.app.record

import com.zynergylabs.forager.app.record.ui.NOT_HELD
import com.zynergylabs.forager.app.record.ui.RecordProbe
import com.zynergylabs.forager.app.record.ui.WayBackProbe
import com.zynergylabs.forager.app.record.ui.recordProbeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The record probe's `heldAtMs` (app run 49172315801: the Exit tap came after the 10 s hold of "Arrived" had ended, and the
 * test's own "tap 3.0 s later" was measured from when it saw "Arrived" to a print before the tap). The stamp is the uptime at
 * which a hold begins, kept until the next one begins; since the review of 2026-12-14 it is read in the controller where the
 * hold begins (RecordScreenControllerTest.theHoldsStampIsReadWhereArrivedBeginsToBeHeld).
 */
class RecordProbeTest {
    @Test
    fun theTextEndsWithHeldAtMsAndTheHoldsLength() {
        val way = WayBackProbe(atReturn = 5, ahead = 3, current = true, version = 12, atReturnPresent = true, uncoveredDp = 41)
        assertEquals("${way.text()};heldAtMs=1234;holdMs=10000", recordProbeText(way, 1_234))
        assertEquals("${WayBackProbe.NONE.text()};heldAtMs=-1;holdMs=4000", recordProbeText(WayBackProbe.NONE, NOT_HELD, holdMs = 4_000))
        assertEquals(ARRIVAL_HOLD_MILLIS, 10_000L, "the hold the app runs with is Android's")
    }

    /** The stamp comes from where the hold begins (RecordScreenController's [ArrivalStamp]); the probe only shows it. */
    @Test
    fun theProbeCarriesTheWayBackAndTheHoldsStart() {
        val probe = RecordProbe()
        assertTrue(probe.text.value.endsWith(";heldAtMs=-1;holdMs=$ARRIVAL_HOLD_MILLIS"), probe.text.value)
        val way = WayBackProbe(atReturn = 5, ahead = 3, current = true, version = 2, atReturnPresent = true, uncoveredDp = 20)
        probe.wayBack(way)
        assertEquals(recordProbeText(way, NOT_HELD), probe.text.value)
        probe.heldAt(182_320)
        assertEquals(recordProbeText(way, 182_320), probe.text.value, "the stamp is the hold's start")
        probe.heldAt(201_000)
        assertEquals(201_000L, probe.heldAtMs, "a second hold's start replaces the first")
    }
}
