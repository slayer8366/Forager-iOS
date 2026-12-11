package com.zynergylabs.forager.app.frame

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.zynergylabs.forager.app.domain.FixProvider
import com.zynergylabs.forager.app.domain.LocationFix
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The strip's readout line against Android's (`AvailabilityMapControlsUi.kt`): with no fix, NO_FIX_MESSAGE alone, "one
 * statement, not three fragments" (:87 to :90, :305); with a fix, heading, altitude and coordinates, each value centred in a
 * window sized for the widest it can hold, the gaps squeezing from 8 to 4 before anything drops (RECORD -713, H7); the
 * readout centred between the arrow and the dots (RECORD -983, -984).
 */
@OptIn(ExperimentalTestApi::class)
class FrameStripReadoutTest {
    private val now = 10_000_000L

    private fun state(withFix: Boolean) = MapScreenState(MemoryClusterPlacementStore(), { now }, 0L).also {
        if (withFix) it.accept(LocationFix.Update(lat = 0.004, lng = 0.0018, altitude = null, accuracyMeters = 5f, timestampEpochMillis = now, provider = FixProvider.CORE_LOCATION))
    }

    @Test
    fun withNoFixTheLineIsOneStatement() = runComposeUiTest {
        val state = state(withFix = false)
        setContent { Box(Modifier.width(400.dp)) { StripReadoutLine(state, frameColors(), landscape = false) } }
        onNodeWithTag("frame.strip.noFix").assertExists()
        onAllNodesWithTag("frame.strip.heading").assertCountEquals(0)
        onAllNodesWithTag("frame.strip.altitude").assertCountEquals(0)
        onAllNodesWithTag("frame.strip.position").assertCountEquals(0)
    }

    @Test
    fun withAFixAndRoomTheLineHoldsAllThree() = runComposeUiTest {
        val state = state(withFix = true)
        setContent { Box(Modifier.width(600.dp)) { StripReadoutLine(state, frameColors(), landscape = false) } }
        onNodeWithTag("frame.strip.heading").assertExists()
        onNodeWithTag("frame.strip.altitude").assertExists()
        onNodeWithTag("frame.strip.position").assertExists()
        onAllNodesWithTag("frame.strip.noFix").assertCountEquals(0)
    }

    /**
     * The planner's call (2026-12-09, technical): with no heading source the crossed-out compass is in the arrow slot, and in
     * landscape the heading readout is absent from the line (not reserved, not dropped); VoiceOver reads "Compass
     * unavailable" once, from the slot.
     */
    @Test
    fun inLandscapeWithNoHeadingSourceTheLineHasNoHeadingAndTheSlotSaysItOnce() = runComposeUiTest {
        val state = state(withFix = true)
        setContent { Box(Modifier.width(600.dp)) { androidx.compose.foundation.layout.Row { StripNeedle(frameColors().onChrome, describes = true); StripReadoutLine(state, frameColors(), landscape = true) } } }
        onAllNodesWithTag("frame.strip.heading").assertCountEquals(0)
        onNodeWithTag("frame.strip.altitude").assertExists()
        onNodeWithTag("frame.strip.position").assertExists()
        onAllNodesWithContentDescription("Compass unavailable").assertCountEquals(1)
    }

    @Test
    fun theLandscapeNeedWithoutAHeadingReservesNothingForIt() {
        val need = cornerStripNeedPx(chromePx = 70, noFixPx = 200, coordinatesWindowPx = 150, separatorPx = 16, headingPx = 0, altitudeWindowPx = 90, hasFix = true, withHeading = false)
        assertEquals(70 + 150 + 16 + 90 to 70 + 150, need)
    }

    @Test
    fun theLandscapeNeedWithNoFixIsTheStatementAlone() {
        val withFix = cornerStripNeedPx(chromePx = 70, noFixPx = 200, coordinatesWindowPx = 150, separatorPx = 16, headingPx = 20, altitudeWindowPx = 90, hasFix = true)
        val noFix = cornerStripNeedPx(chromePx = 70, noFixPx = 200, coordinatesWindowPx = 150, separatorPx = 16, headingPx = 20, altitudeWindowPx = 90, hasFix = false)
        assertEquals(70 + 150 + 2 * 16 + 20 + 90 to 70 + 150, withFix)
        assertEquals(270 to 270, noFix, "with no fix the strip is not sized for three fragments")
    }

    @Test
    fun theGapsSqueezeFromEightToFourBeforeAWindowGivesWay() {
        // Windows 100 + 60 + 150, two dots of 4: at 8 pt gaps the line needs 310 + 8 + 32 = 350.
        assertEquals(StripSqueeze(gapPx = 8, windowsPx = listOf(100, 60, 150)), squeezeStripWindows(360, listOf(100, 60, 150), listOf(90, 50, 140), dotPx = 4, gapPx = 8, minGapPx = 4))
        assertEquals(StripSqueeze(gapPx = 6, windowsPx = listOf(100, 60, 150)), squeezeStripWindows(342, listOf(100, 60, 150), listOf(90, 50, 140), dotPx = 4, gapPx = 8, minGapPx = 4))
        val tight = squeezeStripWindows(300, listOf(100, 60, 150), listOf(90, 50, 140), dotPx = 4, gapPx = 8, minGapPx = 4)
        assertEquals(4, tight.gapPx)
        assertEquals(listOf(90, 50, 140), tight.windowsPx, "past the least gaps the windows shrink to what they show")
    }

    @Test
    fun theReadoutMovesHalfwayTowardTheDots() {
        // Android's stripReadoutShiftToMenu: (Spacing.sm + the dots' inset in the 36 pt button) / 2, not navigating.
        assertTrue(kotlin.math.abs(STRIP_READOUT_SHIFT_TO_MENU.value - (8f + 8f + 20f * 10f / 24f) / 2f) < 0.01f)
    }

    private fun fixAt(lat: Double, lng: Double) =
        LocationFix.Update(lat = lat, lng = lng, altitude = null, accuracyMeters = 5f, timestampEpochMillis = now, provider = FixProvider.CORE_LOCATION)

    /**
     * Android's coordinates window (RECORD -987; `CompassStripMeasurement.kt:160`, used at `AvailabilityMapControlsUi.kt:392`):
     * sized from the current position's own form(s) in tabular figures, so a changing digit moves nothing beside it, and the
     * window follows the position's width class (a sign or another integer digit widens it). Was sized for the widest pair
     * anywhere, which left a wide gap beside short coordinates (app 48451898081's screenshot).
     */
    @Test
    fun aChangingLastDigitMovesNothingBesideTheCoordinates() = runComposeUiTest {
        val state = MapScreenState(MemoryClusterPlacementStore(), { now }, 0L).also { it.accept(fixAt(0.004, 0.0018)) }
        setContent { Box(Modifier.width(400.dp)) { StripReadoutLine(state, frameColors(), landscape = false) } }
        waitForIdle()
        val altitudeBefore = onNodeWithTag("frame.strip.altitude").fetchSemanticsNode().boundsInRoot
        val coordinatesBefore = onNodeWithTag("frame.strip.position").fetchSemanticsNode().boundsInRoot
        state.accept(fixAt(0.00401, 0.00189))
        waitForIdle()
        assertEquals(altitudeBefore, onNodeWithTag("frame.strip.altitude").fetchSemanticsNode().boundsInRoot, "a changed last digit moved the altitude")
        assertEquals(coordinatesBefore.width, onNodeWithTag("frame.strip.position").fetchSemanticsNode().boundsInRoot.width, "a changed last digit changed the coordinates' width")
    }

    @Test
    fun theCoordinatesWindowFollowsThePositionsWidthClassNotTheWidestAnywhere() {
        // The window is the current text's own width: no wider class is reserved.
        assertEquals(125, stripCoordinatesWindowPx(coordinatesPx = 125))
    }

    /**
     * Android's rule (`CompassStripMeasurement.kt:44` to `:58`): the readout's shift toward the dots is a placement only; the
     * corner strip's width is the readouts' need without it (the planner's call to add it, 2026-12-10, withdrawn).
     */
    @Test
    fun theCornerStripsWidthLeavesTheShiftOutAsAndroidDoes() {
        val need = cornerStripNeedPx(chromePx = 70, noFixPx = 200, coordinatesWindowPx = 150, separatorPx = 16, headingPx = 20, altitudeWindowPx = 90, hasFix = true, withHeading = false)
        assertEquals(70 + 150 + 16 + 90 to 70 + 150, need)
    }

    /**
     * The probe's strip measures (app 48508894325: "no strip measures in the probe" for 5 s on a still map): the frame turns
     * probing on after its first composition, and the strip must then write its measures without waiting for some other
     * change to recompose it. Probing turned on after the content is set, as `MapFrame`'s SideEffect does; nothing else moves.
     */
    @Test
    fun theStripWritesItsMeasuresOnceProbingTurnsOnWithNothingElseChanging() = runComposeUiTest {
        val state = MapScreenState(MemoryClusterPlacementStore(), { now }, 0L).also { it.accept(fixAt(0.004, 0.0018)) }
        setContent { Box(Modifier.width(400.dp)) { StripReadoutLine(state, frameColors(), landscape = false) } }
        waitForIdle()
        assertEquals("", state.readout.stripFit, "measures written before probing was on")
        state.readout.probing = true
        waitForIdle()
        assertTrue(state.readout.stripFit.startsWith("available="), "no strip measures after probing turned on: '${state.readout.stripFit}'")
    }

    /**
     * Android's altitude window (`CompassStripWindows.kt:34` to `:52`): the widest heights the strip writes in the unit, five
     * digits of feet or four of metres and one fewer with a minus sign, in tabular figures; the window holds the widest of those
     * with its label, and "Alt unavailable".
     */
    @Test
    fun theAltitudeWindowHoldsTheWidestHeightsOfItsUnitAsAndroidDoes() {
        assertEquals(listOf("88888 ft", "-8888 ft"), widestStripHeights(com.zynergylabs.forager.app.journal.DistanceUnit.MILES))
        assertEquals(listOf("8888 m", "-888 m"), widestStripHeights(com.zynergylabs.forager.app.journal.DistanceUnit.KILOMETERS))
        val widthOf = { text: String -> text.length * 10 }
        assertEquals(150, stripAltitudeWindowPx(com.zynergylabs.forager.app.journal.DistanceUnit.KILOMETERS, widthOf, labelPx = 0), "\"Alt unavailable\" is the widest")
        // Distinct widths (the review's M2): label 77 plus the widest height 80 is 157, wider than "Alt unavailable" (150); a
        // wrong sum (the label with "Alt unavailable", 227, or the height alone, 80) does not land on it.
        assertEquals(77 + 80, stripAltitudeWindowPx(com.zynergylabs.forager.app.journal.DistanceUnit.MILES, widthOf, labelPx = 77), "label and the widest height")
    }

    /** The review's small item: the probe's text is built only while probing (release builds never make it). */
    @Test
    fun noStripMeasuresAreBuiltWithoutTheProbe() = runComposeUiTest {
        val state = MapScreenState(MemoryClusterPlacementStore(), { now }, 0L).also { it.accept(fixAt(0.004, 0.0018)) }
        var built = 0
        stripFitTextBuilt = { built++ }
        try {
            setContent { Box(Modifier.width(400.dp)) { StripReadoutLine(state, frameColors(), landscape = false) } }
            waitForIdle()
            assertEquals(0, built, "the probe's text was built without the probe")
        } finally {
            stripFitTextBuilt = {}
        }
    }
}
