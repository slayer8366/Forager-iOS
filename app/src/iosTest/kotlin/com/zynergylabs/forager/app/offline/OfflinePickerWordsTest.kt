package com.zynergylabs.forager.app.offline

import com.zynergylabs.forager.app.domain.model.DistanceUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** P5: the picker's words, Android's word for word (the pre-build's section 1), and its two calculations. */
class OfflinePickerWordsTest {
    @Test
    fun theEstimateLineAndItsOverBudgetForm() {
        assertEquals("~120 tiles", estimateLine(120, 6000))
        assertEquals("~120 tiles", estimateLine(120, 120))
        assertEquals("~121 tiles — exceeds your remaining budget of 120", estimateLine(121, 120))
        assertEquals("~5 tiles — exceeds your remaining budget of -300", estimateLine(5, -300))
    }

    @Test
    fun theConfirmationBodyWithAndWithoutAName() {
        assertEquals("10 km around the pin · about 812 tiles", confirmBody("  ", 10, DistanceUnit.KILOMETERS, 812))
        assertEquals("Ridge · 8 km around the pin · about 600 tiles", confirmBody(" Ridge ", 8, DistanceUnit.KILOMETERS, 600))
        assertEquals("5 mi around the pin · about 600 tiles", confirmBody("", 8, DistanceUnit.MILES, 600))
    }

    @Test
    fun theRefusalBeforeAnyNetwork() {
        assertEquals(
            "This region needs about 700 tiles, but only 512 remain in your 6000-tile budget. Delete a region or pick a smaller radius.",
            budgetRefusal(700, 512),
        )
    }

    @Test
    fun aBlankNameIsTheNextRegionNumber() {
        assertEquals("Region 1", areaName("", 0))
        assertEquals("Region 4", areaName("   ", 3))
        assertEquals("Ridge", areaName(" Ridge ", 3))
    }

    @Test
    fun theStatusWords() {
        assertEquals("0%", progressPercent(0, 14))
        assertEquals("50%", progressPercent(7, 14))
        assertEquals("92%", progressPercent(13, 14))
        assertEquals("99%", progressPercent(139, 140))
        assertEquals("100%", progressPercent(14, 14))
        assertEquals("Paused · no signal · continues by itself", DOWNLOAD_PAUSED)
        assertEquals("Starting download…", STARTING_DOWNLOAD)
        assertEquals("Couldn't download offline maps.", DOWNLOAD_FAILED)
        assertEquals("Radius: 10 km", radiusLine(10, DistanceUnit.KILOMETERS))
        assertEquals("Radius: 15 mi", radiusLine(24, DistanceUnit.MILES))
    }

    @Test
    fun pinAtIsFourDecimalsAsJavaPrintsThem() {
        assertEquals("Pin at: 0.0000, 0.0000", pinAtText(0.0, 0.0))
        assertEquals("Pin at: 45.1235, -122.6800", pinAtText(45.12345, -122.68))
        assertEquals("Pin at: 1.0001, -0.0000", pinAtText(1.00005, -0.00004))
        assertEquals("Pin at: 12.3457, 179.9999", pinAtText(12.34565, 179.99994))
        assertEquals("Pin at: -90.0000, 180.0000", pinAtText(-90.0, 180.0))
    }

    @Test
    fun theZoomFollowsTheRadius() {
        var last = 99.0
        for (km in 1..24) {
            val z = zoomForRadiusKm(km, 0.0, 390.0)
            assertTrue(z in 0.0..18.0, "zoom $z for $km km")
            assertTrue(z < last, "the zoom did not fall as the radius rose ($km km)")
            last = z
        }
        assertTrue(zoomForRadiusKm(10, 60.0, 390.0) < zoomForRadiusKm(10, 0.0, 390.0) + 1.0)
    }
}
