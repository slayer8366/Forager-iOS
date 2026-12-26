package com.zynergylabs.forager.app.frame

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Step 6's frame seams (F-W) as drawn: with no installer the bar keeps its rows and its height (today's screenshots and size
 * tests stay as they are); the "+" is the bar's last row, after Layers, in portrait and in the landscape L, its bounds
 * reported; an empty overlay slot draws nothing, an installed one is given the scope.
 */
@OptIn(ExperimentalTestApi::class)
class FrameWaypointSeamsComposeTest {
    private class Seen {
        var bar = 0f
        var add = Rect.Zero
        var addTaps = 0
    }

    private fun inputs(landscape: Boolean, add: FrameClusterAdd?, layers: Boolean, seen: Seen, heightPx: Float) = ClusterInputs(
        boxHeightPx = heightPx,
        topLimitPx = 0f,
        tabBarTopPx = null,
        safeBottomPx = 0f,
        safeLeft = 0.dp,
        safeRight = 0.dp,
        landscape = landscape,
        onToggleFullscreen = {},
        onNorth = {},
        onLocate = {},
        layers = if (layers) ClusterLayers("Map type", {}) {} else null,
        add = add,
        onAddBoundsMeasured = { seen.add = it },
        onBarMeasured = { seen.bar = it },
    )

    /** The bar's height with [rows] rows: 4 at each end and 4 between rows in portrait; 48 apart, no spacing, in the L. */
    private fun barHeight(rows: Int, landscape: Boolean): Float = if (landscape) rows * 48f else 8f + rows * 48f + (rows - 1) * 4f

    private fun checkBar(landscape: Boolean, layers: Boolean) = runComposeUiTest {
        val state = MapScreenState(MemoryClusterPlacementStore(), { 0L }, 0L)
        val slots = MapFrameSlots()
        val seen = Seen()
        val heightPx = 800f * density.density
        setContent {
            Box(Modifier.size(400.dp, 800.dp)) { FrameCluster(state, slots, frameColors(), inputs(landscape, slots.clusterAdd, layers, seen, heightPx)) }
        }
        waitForIdle()
        val rows = 3 + if (layers) 1 else 0
        val where = if (landscape) "the L" else "portrait"
        onNodeWithTag("frame.cluster.add").assertDoesNotExist()
        assertEquals(barHeight(rows, landscape), seen.bar / density.density, 0.5f, "$where: the bar's height changed with no add row")
        assertEquals(Rect.Zero, seen.add, "$where: an add row's bounds were reported with none drawn")

        // Installed: the bar's last row, after Layers, with its label; a click reaches its installer.
        slots.clusterAdd = FrameClusterAdd(label = { "Drop a waypoint here" }, onClick = { seen.addTaps++ })
        waitForIdle()
        val add = onNodeWithTag("frame.cluster.add").fetchSemanticsNode()
        val last = onNodeWithTag(if (layers) "frame.cluster.layers" else "frame.cluster.locate").fetchSemanticsNode().boundsInRoot
        assertTrue(add.boundsInRoot.top >= last.bottom - 0.5f, "$where: the add row is not under the bar's last row")
        assertEquals(listOf("Drop a waypoint here"), add.config.getOrNull(SemanticsProperties.ContentDescription), "$where: the add row's label")
        assertEquals(48f, add.boundsInRoot.height / density.density, 0.5f, "$where: the add row is not 48 tall")
        val b = add.boundsInRoot
        for ((x, y) in listOf(b.left to seen.add.left, b.top to seen.add.top, b.right to seen.add.right, b.bottom to seen.add.bottom)) {
            assertEquals(x, y, 0.5f, "$where: the add row's reported bounds ${seen.add} are not its own $b")
        }
        assertEquals(barHeight(rows + 1, landscape), seen.bar / density.density, 0.5f, "$where: the add row did not add one row")
        onNodeWithTag("frame.cluster.add").performClick()
        waitForIdle()
        assertEquals(1, seen.addTaps, "$where: the add row's tap did not reach its installer")

        // Taken out: no row, the bar back to its height, the bounds gone.
        slots.clusterAdd = null
        waitForIdle()
        onNodeWithTag("frame.cluster.add").assertDoesNotExist()
        assertEquals(barHeight(rows, landscape), seen.bar / density.density, 0.5f, "$where: the bar did not go back")
        assertEquals(Rect.Zero, seen.add, "$where: the add row's bounds stayed after it went")
    }

    @Test
    fun anEmptyAddSlotDrawsNoRowAndAnInstalledOneIsTheLastRowInPortrait() = checkBar(landscape = false, layers = false)

    @Test
    fun anEmptyAddSlotDrawsNoRowAndAnInstalledOneIsTheLastRowAfterLayersInPortrait() = checkBar(landscape = false, layers = true)

    @Test
    fun anEmptyAddSlotDrawsNoRowAndAnInstalledOneIsTheLastRowInTheL() = checkBar(landscape = true, layers = false)

    @Test
    fun anEmptyAddSlotDrawsNoRowAndAnInstalledOneIsTheLastRowAfterLayersInTheL() = checkBar(landscape = true, layers = true)

    @Test
    fun anEmptyOverlaySlotDrawsNothingAndAnInstalledOneIsGivenTheScope() = runComposeUiTest {
        val slots = MapFrameSlots()
        var shown by mutableStateOf<FrameLatLng?>(null)
        val scope = object : FrameMapOverlayScope {
            override fun screenLocationOf(point: FrameLatLng): DpOffset? = DpOffset(point.lng.dp, point.lat.dp)
            override val cameraCentre = FrameLatLng(12.0, 34.0)
            override val safeArea = FrameInsets(1.dp, 2.dp, 3.dp, 4.dp)
            override val clearArea = FrameInsets(1.dp, 2.dp, 50.dp, 4.dp)
            override val stripBounds = null
            override val clusterBounds = null
            override val addRowBounds = null
            override val landscape = false
        }
        setContent { Box(Modifier.testTag("host")) { FrameMapOverlayHost(slots, scope) } }
        waitForIdle()
        val empty = onNodeWithTag("host").fetchSemanticsNode().boundsInRoot
        assertEquals(0f, empty.width, "an empty overlay slot took room")
        assertEquals(0f, empty.height, "an empty overlay slot took room")
        slots.mapOverlay = {
            shown = cameraCentre
            Box(Modifier.size(10.dp).testTag("overlay.content"))
        }
        waitForIdle()
        onNodeWithTag("overlay.content").fetchSemanticsNode()
        assertEquals(FrameLatLng(12.0, 34.0), shown, "the overlay was not given the scope")
        slots.mapOverlay = null
        waitForIdle()
        onNodeWithTag("overlay.content").assertDoesNotExist()
        assertNull(slots.mapOverlay)
    }
}
