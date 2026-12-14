package com.zynergylabs.forager.app.record

import com.zynergylabs.forager.app.domain.RouteLine
import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.record.ui.WayBackProbe
import com.zynergylabs.forager.app.record.ui.atReturnLayerId
import com.zynergylabs.forager.app.record.ui.atReturnPresent
import com.zynergylabs.forager.app.record.ui.uncoveredLengthDp
import com.zynergylabs.forager.app.record.ui.wayBackLines
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The UI tests' probe of the way back (app run 49023186694 attempt 2: the line at Return's grey counted 0 under the line ahead;
 * whether its layer was still in the style could not be seen). Its fields, the line at Return's presence by its current id,
 * and the length of the line at Return that no line ahead lies over.
 */
class WayBackProbeTest {
    // A straight line north, 25 m a step (the UI test's places), as the line at Return.
    private fun place(i: Double, east: Double = 0.0) = LatLng(0.0010 + i * 0.000225, 0.0010 + east)
    private val atReturn = listOf(place(4.0), place(3.0), place(2.0), place(1.0), place(0.0))
    private fun view(ahead: List<LatLng> = atReturn, current: Boolean = true, version: Long = 3) =
        WayBackView(RouteLine(atReturn = atReturn, ahead = ahead, aheadIsCurrent = current, atReturnGeneration = 0), ahead.first(), 100.0, version)

    @Test
    fun theProbeTextCarriesEveryField() {
        val probe = WayBackProbe(atReturn = 5, ahead = 3, current = true, version = 12, atReturnPresent = true, uncoveredDp = 41)
        assertEquals("atReturn=5;ahead=3;current=1;version=12;atReturnPresent=1;uncoveredDp=41", probe.text())
        assertEquals("atReturn=0;ahead=0;current=0;version=-1;atReturnPresent=0;uncoveredDp=0", WayBackProbe.NONE.text())
    }

    @Test
    fun theExpectedIdIsTheOneTheLineAtReturnIsDrawnUnder() {
        for (dark in listOf(false, true)) {
            val drawn = wayBackLines(view(), arrivedAt = null, dark = dark)[0].layers.single().id
            assertEquals(drawn, atReturnLayerId(view(), dark), "the probe looks for another id than the one drawn")
        }
        val onePoint = WayBackView(RouteLine(atReturn = atReturn.take(1), ahead = atReturn, aheadIsCurrent = true), atReturn[0], 100.0, 1)
        assertNull(atReturnLayerId(onePoint, dark = false), "a line at Return of one point is not drawn")
        assertNull(atReturnLayerId(null, dark = false))
    }

    @Test
    fun presentOnlyWhenTheStyleHoldsTheCurrentId() {
        val id = atReturnLayerId(view(), dark = false)!!
        val older = atReturnLayerId(WayBackView(RouteLine(atReturn = atReturn.take(3), ahead = atReturn, aheadIsCurrent = true), atReturn[0], 1.0, 1), dark = false)!!
        assertTrue(atReturnPresent(id, listOf("background", "record-way-back-ahead-3-light", id, "frame-position")))
        assertFalse(atReturnPresent(id, listOf("background", "record-way-back-ahead-3-light", "frame-position")), "absent read as present")
        assertFalse(atReturnPresent(id, listOf("background", older)), "another line at Return's layer read as this one")
        assertFalse(atReturnPresent(null, listOf("background", id)), "no line at Return expected, yet present")
    }

    // At zoom 17 near the equator a dp is about 1.19 m (the failure's screenshots: 25 m to 21 pt).
    private val metersPerDp = 1.19
    private val coverDp = 7.0

    @Test
    fun aLineAheadOverTheWholeLineAtReturnLeavesNothingUncovered() {
        assertEquals(0.0, uncoveredLengthDp(atReturn, atReturn, metersPerDp, coverDp))
        // The run's case: the line ahead from a stored point north of the walker, 2.2 m east, down to the start.
        val alongside = listOf(place(4.0, east = 0.00002), place(3.0, east = 0.00002), place(2.0), place(0.0))
        assertEquals(0.0, uncoveredLengthDp(atReturn, alongside, metersPerDp, coverDp), "a line 2.2 m beside it covers it")
    }

    @Test
    fun aLineAheadFromFurtherSouthLeavesTheNorthEndUncovered() {
        // From place 2.5 down: places 4 to 2.5 are 37.5 m of line, less the cover's 7 dp at the line ahead's end.
        val ahead = listOf(place(2.5), place(1.0), place(0.0))
        val uncovered = uncoveredLengthDp(atReturn, ahead, metersPerDp, coverDp)
        val expected = (1.5 * 25.0) / metersPerDp - coverDp
        assertTrue(abs(uncovered - expected) < 1.0, "uncovered $uncovered dp, expected about $expected")
    }

    @Test
    fun noLineAheadLeavesAllOfItUncovered() {
        val whole = 4 * 25.0 / metersPerDp
        assertTrue(abs(uncoveredLengthDp(atReturn, emptyList(), metersPerDp, coverDp) - whole) < 1.0)
        assertEquals(0.0, uncoveredLengthDp(atReturn.take(1), emptyList(), metersPerDp, coverDp), "a line of one point has no length")
    }
}
