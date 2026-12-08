package com.zynergylabs.forager.app.record.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.key
import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.record.WayBackView
import org.maplibre.compose.expressions.dsl.const
import org.maplibre.compose.layers.LineLayer
import org.maplibre.compose.sources.GeoJsonData
import org.maplibre.compose.sources.rememberGeoJsonSource
import org.maplibre.spatialk.geojson.LineString
import org.maplibre.spatialk.geojson.Position

/**
 * The way back on the map, in the frame's map-layer slot (above the base style, under the dot), as Android's
 * `RouteHomeLayers`: the whole way back as it was at Return, dimmed and grey (what the walker has passed shows that way),
 * and the line ahead bright over it; when the route is withheld the last line ahead stays, faded to the passed colour ("having
 * your tracks disappear is a scary thing"). Nothing is drawn while there is no way back. [onGiven] is told the points
 * each line was last given (the UI tests' probe).
 */
@Composable
fun WayBackLayers(view: WayBackView?, dark: Boolean, onGiven: (atReturn: Int, ahead: Int) -> Unit = { _, _ -> }) {
    val line = view?.line
    SideEffect { onGiven(line?.atReturn?.size ?: 0, line?.ahead?.size ?: 0) }
    // A line is composed only when it has two points; each line's source and layer are made together, and again when its
    // points change (the line ahead as a geometry, the line at Return as text). On the macos-26 runners nothing of either
    // line was drawn (runs 47807919464 to 47897837228); on macos-15 both were (47974137663). The cause is not proven
    // (report section 13.2): the phone check must show the line on an iPhone.
    val atReturn = line?.atReturn.orEmpty()
    val ahead = line?.ahead.orEmpty()
    if (atReturn.size >= 2) {
        val json = lineGeoJson(atReturn)
        key(json) {
            val id = "record-way-back-at-return-${json.hashCode()}"
            LineLayer(
                id = id,
                source = rememberGeoJsonSource(GeoJsonData.JsonString(json)),
                color = const(wayBackPassed(dark)),
                width = const(WAY_BACK_PASSED_WIDTH),
            )
        }
    }
    if (ahead.size >= 2) {
        val colour = if (line?.aheadIsCurrent == false) wayBackPassed(dark) else wayBackAhead(dark)
        key(ahead, colour) {
            val id = "record-way-back-ahead-${ahead.hashCode()}-${colour.hashCode()}"
            LineLayer(
                id = id,
                source = rememberGeoJsonSource(GeoJsonData.Features(LineString(ahead.map { Position(longitude = it.lng, latitude = it.lat) }))),
                color = const(colour),
                width = const(WAY_BACK_AHEAD_WIDTH),
            )
        }
    }
}

/** One LineString as GeoJSON text, or an empty collection when there are fewer than two points to join. */
fun lineGeoJson(points: List<LatLng>): String {
    if (points.size < 2) return """{"type":"FeatureCollection","features":[]}"""
    val coordinates = points.joinToString(",") { "[${it.lng},${it.lat}]" }
    return """{"type":"Feature","properties":{},"geometry":{"type":"LineString","coordinates":[$coordinates]}}"""
}

