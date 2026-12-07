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
    // A line's source and layer are made together, and made again when its points change: in run 47807919464 the layers
    // were given 6 and 5 points and drew nothing, the sources having changed under layers made with the first, empty ones.
    // The ids carry the points' hash so the new layer never meets the one it replaces.
    val atReturnJson = lineGeoJson(line?.atReturn.orEmpty())
    val aheadJson = lineGeoJson(line?.ahead.orEmpty())
    key(atReturnJson) {
        val source = rememberGeoJsonSource(GeoJsonData.JsonString(atReturnJson))
        LineLayer(
            id = "record-way-back-at-return-${atReturnJson.hashCode()}",
            source = source,
            color = const(wayBackPassed(dark)),
            width = const(WAY_BACK_PASSED_WIDTH),
        )
    }
    val aheadColour = if (line?.aheadIsCurrent == false) wayBackPassed(dark) else wayBackAhead(dark)
    key(aheadJson, aheadColour) {
        val source = rememberGeoJsonSource(GeoJsonData.JsonString(aheadJson))
        LineLayer(
            id = "record-way-back-ahead-${aheadJson.hashCode()}-${aheadColour.hashCode()}",
            source = source,
            color = const(aheadColour),
            width = const(WAY_BACK_AHEAD_WIDTH),
        )
    }
}

/** One LineString as GeoJSON text, or an empty collection when there are fewer than two points to join. */
fun lineGeoJson(points: List<LatLng>): String {
    if (points.size < 2) return """{"type":"FeatureCollection","features":[]}"""
    val coordinates = points.joinToString(",") { "[${it.lng},${it.lat}]" }
    return """{"type":"Feature","properties":{},"geometry":{"type":"LineString","coordinates":[$coordinates]}}"""
}
