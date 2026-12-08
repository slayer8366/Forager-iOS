package com.zynergylabs.forager.app.frame

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Android's `ReadoutsFitBesideTest` (Forager pre-main c38f2f5e2, `app/src/test/.../ui/availability/ReadoutsFitBesideTest.kt`),
 * its six cases copied with their numbers, against the iOS copy of `readoutsFitBeside` (StripReadouts.kt). RECORD -713 there:
 * coordinates whole first; then every readout with its label, else every readout without labels, else facing dropped, then
 * altitude; whatever is shown is whole. Widths in px: coordinates 200, each separator 20, labels 40 (facing) and 30 (altitude),
 * values 60 and 50.
 */
class ReadoutsFitBesideTest {
    private fun fit(available: Int, withCoordinates: Boolean = true) = readoutsFitBeside(
        availablePx = available,
        coordinatesPx = if (withCoordinates) 200 else 0,
        labelsPx = listOf(40, 30),
        valuesPx = listOf(60, 50),
        separatorPx = 20,
        withCoordinates = withCoordinates,
    )

    private val all = 200 + 2 * 20 + 40 + 60 + 30 + 50 // 420

    @Test
    fun roomForEverythingKeepsTheLabelsAndBothReadouts() =
        assertEquals(ReadoutsFit(labels = true, shown = listOf(true, true)), fit(all))

    @Test
    fun onePxShortDropsBothLabelsFirstAndBothValuesStayWhole() =
        assertEquals(ReadoutsFit(labels = false, shown = listOf(true, true)), fit(all - 1))

    @Test
    fun shortOfBothValuesWithoutLabelsDropsFacingAndAltitudeStays() {
        val bothValues = 200 + 2 * 20 + 60 + 50 // 350
        assertEquals(ReadoutsFit(labels = false, shown = listOf(true, true)), fit(bothValues))
        assertEquals(ReadoutsFit(labels = false, shown = listOf(false, true)), fit(bothValues - 1))
    }

    @Test
    fun shortOfAltitudeAloneDropsItTooAndTheCoordinatesStay() {
        val altitudeOnly = 200 + 20 + 50 // 270
        assertEquals(ReadoutsFit(labels = false, shown = listOf(false, true)), fit(altitudeOnly))
        assertEquals(ReadoutsFit(labels = false, shown = listOf(false, false)), fit(altitudeOnly - 1))
    }

    @Test
    fun withNoCoordinatesASeparatorSitsOnlyBetweenReadouts() {
        assertEquals(ReadoutsFit(labels = true, shown = listOf(true, true)), fit(20 + 40 + 60 + 30 + 50, withCoordinates = false))
        assertEquals(ReadoutsFit(labels = false, shown = listOf(true, true)), fit(20 + 40 + 60 + 30 + 50 - 1, withCoordinates = false))
    }

    @Test
    fun aReadoutWithNoLabelCostsNothingForIt() {
        val noLabels = readoutsFitBeside(availablePx = 200 + 40 + 60 + 50, coordinatesPx = 200, labelsPx = listOf(0, 0), valuesPx = listOf(60, 50), separatorPx = 20)
        assertEquals(ReadoutsFit(labels = true, shown = listOf(true, true)), noLabels)
    }
}
