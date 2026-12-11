package com.zynergylabs.forager.app.record

import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.record.ui.lineGeoJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import com.zynergylabs.forager.app.domain.RouteLine
import com.zynergylabs.forager.app.record.ui.wayBackLayerKeys

/** The way back's map source text: GeoJSON's longitude-first order, and nothing to draw for fewer than two points. */
class WayBackLayersTest {
    @Test
    fun aLineIsLongitudeFirstAndOnePointDrawsNothing() {
        assertEquals("""{"type":"FeatureCollection","features":[]}""", lineGeoJson(emptyList()))
        assertEquals("""{"type":"FeatureCollection","features":[]}""", lineGeoJson(listOf(LatLng(0.001, 0.002))))
        assertEquals(
            """{"type":"Feature","properties":{},"geometry":{"type":"LineString","coordinates":[[0.002,0.001],[0.004,0.003]]}}""",
            lineGeoJson(listOf(LatLng(0.001, 0.002), LatLng(0.003, 0.004))),
        )
    }

    /**
     * The line at Return keeps its layer across route updates: it is the same line all through a return, and making its layer
     * again at each route (every 5 s) leaves a frame without it (app run 48784050861: the screenshot kept a moment before
     * counted 1524 grey pixels, the one counted 0).
     */
    @Test
    fun theLineAtReturnKeepsItsLayerAcrossRoutes() {
        val atReturn = listOf(LatLng(0.001, 0.001), LatLng(0.002, 0.001), LatLng(0.003, 0.001))
        val first = WayBackView(line = RouteLine(atReturn = atReturn, ahead = atReturn, aheadIsCurrent = true, atReturnGeneration = 7), dot = atReturn.last(), distanceHomeMeters = 200.0, version = 1)
        val next = first.copy(line = first.line!!.copy(ahead = atReturn.take(2)), version = 2)
        val a = wayBackLayerKeys(first)
        val b = wayBackLayerKeys(next)
        assertEquals(a.atReturn, b.atReturn, "the line at Return's layer made again for a new route")
        assertNotEquals(a.ahead, b.ahead, "the line ahead's layer follows the route")
    }
}
