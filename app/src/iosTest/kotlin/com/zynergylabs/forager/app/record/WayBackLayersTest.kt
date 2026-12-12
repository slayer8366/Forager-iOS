package com.zynergylabs.forager.app.record

import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.record.ui.lineGeoJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import com.zynergylabs.forager.app.domain.RouteLine
import com.zynergylabs.forager.app.record.ui.wayBackLayerKeys
import com.zynergylabs.forager.app.record.ui.wayBackLines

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

    private val points = listOf(LatLng(0.001, 0.001), LatLng(0.002, 0.001), LatLng(0.003, 0.001))
    private fun view(atReturn: List<LatLng> = points, generation: Long = 0, version: Long = 1) =
        WayBackView(RouteLine(atReturn = atReturn, ahead = atReturn, aheadIsCurrent = true, atReturnGeneration = generation), atReturn.last(), 300.0, version)

    /** F3: what the composable draws under is the specs' keys; the line at Return's is the same across routes. */
    @Test
    fun theDrawnLineAtReturnKeepsItsKeyAndIdAcrossRoutes() {
        val a = wayBackLines(view(version = 1), arrivedAt = null, dark = false)
        val b = wayBackLines(view(version = 2), arrivedAt = null, dark = false)
        assertEquals(a[0].key, b[0].key, "the line at Return made again for a new route")
        assertEquals(a[0].layers.map { it.id }, b[0].layers.map { it.id })
        assertNotEquals(a[1].key, b[1].key, "the line ahead follows the route")
    }

    /** F5: dark is in each line's key, so a change of theme makes the lines again in the other colours. */
    @Test
    fun darkIsInEachLinesKey() {
        val light = wayBackLines(view(), arrivedAt = null, dark = false)
        val dark = wayBackLines(view(), arrivedAt = null, dark = true)
        assertNotEquals(light[0].key, dark[0].key, "the line at Return not made again for dark")
        assertNotEquals(light[1].key, dark[1].key, "the line ahead not made again for dark")
        assertNotEquals(light[0].layers[0].id, dark[0].layers[0].id)
    }

    /** F6: two lines at Return of the same generation (0 for every return along the walker's track) never share an id. */
    @Test
    fun twoLinesAtReturnOfOneGenerationNeverShareAnId() {
        val one = wayBackLines(view(atReturn = points), arrivedAt = null, dark = false)[0]
        val other = wayBackLines(view(atReturn = points.take(2)), arrivedAt = null, dark = false)[0]
        assertNotEquals(one.key, other.key)
        assertNotEquals(one.layers[0].id, other.layers[0].id, "two lines at Return under one id")
    }
}
