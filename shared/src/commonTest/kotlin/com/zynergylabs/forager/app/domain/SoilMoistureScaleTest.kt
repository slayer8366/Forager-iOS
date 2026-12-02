package com.zynergylabs.forager.app.domain

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A kotlin.test copy of Forager's Android test of the same name
 * (app/src/test/java/com/zynergylabs/forager/app/domain/SoilMoistureScaleTest.kt at fafdc9de2), run here on the JVM and
 * on the iOS simulator against the fetched shared code (dispatch 2026-12-01-shared-first-piece-ios). The bodies are the
 * Android ones with JUnit's assertEquals replaced by kotlin.test's. Two names lose their comma, a character
 * Kotlin/Native refuses in a name (the sharing proposal's finding F1); nothing else in any name changes.
 * shared/test-map.tsv pairs each name here with its Android name.
 */
class SoilMoistureScaleTest {

    @Test
    fun `below the dry threshold is Dry and the threshold itself is Moist`() {
        assertEquals(SoilMoistureLevel.DRY, SoilMoistureScale.levelOf(0.0))
        assertEquals(SoilMoistureLevel.DRY, SoilMoistureScale.levelOf(SoilMoistureScale.DRY_BELOW_M3M3 - 0.001))
        assertEquals(SoilMoistureLevel.MOIST, SoilMoistureScale.levelOf(SoilMoistureScale.DRY_BELOW_M3M3))
    }

    @Test
    fun `below the wet threshold is Moist and the threshold itself and above is Wet`() {
        assertEquals(SoilMoistureLevel.MOIST, SoilMoistureScale.levelOf(SoilMoistureScale.WET_FROM_M3M3 - 0.001))
        assertEquals(SoilMoistureLevel.WET, SoilMoistureScale.levelOf(SoilMoistureScale.WET_FROM_M3M3))
        assertEquals(SoilMoistureLevel.WET, SoilMoistureScale.levelOf(0.5))
    }

    @Test
    fun `the proposed thresholds are the ones the report names`() {
        // Pinned so a change to either is a deliberate edit to this line as well, and so the
        // figures the owner is asked about are the figures the code carries.
        assertEquals(0.15, SoilMoistureScale.DRY_BELOW_M3M3, 0.0)
        assertEquals(0.30, SoilMoistureScale.WET_FROM_M3M3, 0.0)
    }
}
