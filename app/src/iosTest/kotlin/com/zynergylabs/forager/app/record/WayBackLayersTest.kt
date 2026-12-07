package com.zynergylabs.forager.app.record

import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.record.ui.lineGeoJson
import kotlin.test.Test
import kotlin.test.assertEquals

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
}
