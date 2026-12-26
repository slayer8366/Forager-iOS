package com.zynergylabs.forager.app.frame

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import org.maplibre.compose.interaction.MapInteractions
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * Step 6's frame seams (F-W): the "+" row's slot and the map overlay's take one installer each; the map's content is drawn
 * in its fixed order; a tap on empty map reaches every listener; the probe's extras are keyed.
 */
class FrameWaypointSeamsTest {
    private val a: @Composable () -> Unit = { Box {} }
    private val b: @Composable () -> Unit = { Box {} }
    private val c: @Composable () -> Unit = { Box {} }

    @Test
    fun theAddRowAndTheOverlayTakeOneInstallerEach() {
        val slots = MapFrameSlots()
        assertNull(slots.clusterAdd, "the add row's slot starts empty")
        assertNull(slots.mapOverlay, "the overlay's slot starts empty")
        val add = FrameClusterAdd(label = { "one" }, onClick = {})
        val add2 = FrameClusterAdd(label = { "two" }, onClick = {})
        slots.clusterAdd = add
        slots.clusterAdd = add2
        assertSame(add, slots.clusterAdd, "a second add row replaced the first")
        val o: @Composable FrameMapOverlayScope.() -> Unit = { Box {} }
        val o2: @Composable FrameMapOverlayScope.() -> Unit = { Box {} }
        slots.mapOverlay = o
        slots.mapOverlay = o2
        assertSame(o, slots.mapOverlay, "a second overlay replaced the first")
        assertEquals(listOf("clusterAdd", "mapOverlay"), slots.refusals)
        slots.clusterAdd = add
        assertEquals(2, slots.refusals.size, "the same installer again is not a second install")
        slots.clusterAdd = null
        slots.clusterAdd = add2
        assertSame(add2, slots.clusterAdd, "an emptied slot takes a new installer")
    }

    @Test
    fun theMapsContentIsDrawnInItsFixedOrder() {
        // Above the downloaded areas' circles and below the dot (both the frame's own, FrameMap.kt): the walked track, the
        // way back's line, then waypoints, whatever order the pieces install in.
        assertTrue(MapContentBand.WALKED_TRACK.order < MapContentBand.WAY_BACK.order, "the way back is under the walked track")
        assertTrue(MapContentBand.WAY_BACK.order < MapContentBand.WAYPOINTS.order, "waypoints are under the way back")
        assertEquals(0, MapContentBand.WAY_BACK.order, "the record screen's order 0 (RecordFrameSlots.kt) is no longer the way back's band")
        val slots = MapFrameSlots()
        slots.addMapContent("waypoints", MapContentBand.WAYPOINTS, a)
        slots.addMapContent("wayBack", MapContentBand.WAY_BACK, b)
        slots.addMapContent("track", MapContentBand.WALKED_TRACK, c)
        assertEquals(listOf(c, b, a), slots.mapLayerSections, "not drawn track, way back, waypoints")
        val a2: @Composable () -> Unit = { Box {} }
        slots.addMapContent("waypoints", MapContentBand.WAYPOINTS, a2)
        assertEquals(listOf(c, b, a2), slots.mapLayerSections, "a key does not replace its own content in its place")
        slots.removeMapLayers("wayBack")
        assertEquals(listOf(c, a2), slots.mapLayerSections)
    }

    @Test
    fun anEmptyMapTapReachesEveryListenerAndIsTakenIfOneTakesIt() {
        val slots = MapFrameSlots()
        assertFalse(slots.hasMapTapListeners)
        assertSame(MapInteractions.Standard, frameMapInteractions(slots, listening = false), "with no listener the map's interactions change")
        val heard = mutableListOf<String>()
        slots.addMapTapListener("waypoints") { heard += "waypoints"; false }
        slots.addMapTapListener("bubble") { heard += "bubble"; true }
        assertTrue(slots.hasMapTapListeners)
        assertNotSame(MapInteractions.Standard, frameMapInteractions(slots, listening = true))
        val tap = FrameMapTap(10.dp, 20.dp, FrameLatLng(51.0, -1.0))
        assertTrue(slots.mapTapped(tap), "a listener took the tap and it was not taken")
        assertEquals(listOf("bubble", "waypoints"), heard, "not every listener heard the tap, in key order")
        slots.removeMapTapListener("bubble")
        heard.clear()
        assertFalse(slots.mapTapped(tap), "no listener took the tap and it was taken")
        assertEquals(listOf("waypoints"), heard)
        slots.addMapTapListener("waypoints") { heard += "waypoints again"; false }
        heard.clear()
        slots.mapTapped(tap)
        assertEquals(listOf("waypoints again"), heard, "a key does not replace its own listener")
        slots.removeMapTapListener("waypoints")
        assertFalse(slots.hasMapTapListeners)
    }

    @Test
    fun probeExtrasAreJoinedInKeyOrderAndAKeyReplacesItsOwn() {
        val slots = MapFrameSlots()
        assertEquals("", slots.probeExtrasText(), "no extra adds text")
        slots.addProbeExtra("waypoints") { "pins=3" }
        slots.addProbeExtra("bubble") { "bubble=none" }
        assertEquals("bubble=none;pins=3", slots.probeExtrasText())
        slots.addProbeExtra("waypoints") { "pins=4" }
        assertEquals("bubble=none;pins=4", slots.probeExtrasText())
        slots.removeProbeExtra("bubble")
        assertEquals("pins=4", slots.probeExtrasText())
    }
}
