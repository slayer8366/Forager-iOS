package com.zynergylabs.forager.app.record.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.record.WayBackView
import org.maplibre.compose.expressions.dsl.const
import org.maplibre.compose.expressions.dsl.image
import org.maplibre.compose.expressions.value.LineCap
import org.maplibre.compose.expressions.value.LineJoin
import org.maplibre.compose.layers.LineLayer
import org.maplibre.compose.layers.SymbolLayer
import org.maplibre.compose.sources.GeoJsonData
import org.maplibre.compose.sources.rememberGeoJsonSource

/** Android's opacities (`RouteHomeLayers.kt`, Forager pre-main b9f839ca4): the line at Return dimmed; the line ahead faded while withheld. */
const val ROUTE_PASSED_OPACITY = 0.6f
const val ROUTE_AHEAD_FADED_OPACITY = 0.4f

/** Android's casing round the line ahead (`MapPalette.kt:104`, `:136`; `CASING_WIDTH_DP` 1.5 each side). */
private fun casingColour(dark: Boolean) = if (dark) Color.Black else Color.White
private val CASING_WIDTH = 1.5.dp

/** Android's arrival ring (`RouteHomeLayers.kt:336-361`, `ARRIVED_RING_DP`). */
private val ARRIVED_RING = 36.dp

/**
 * The way back on the map, in the frame's map-layer slot (above the base style, under the dot), as Android's
 * `RouteHomeLayers` today (Forager pre-main b9f839ca4, `:200-300`): the whole way back as it was at Return, grey at 0.6 (what
 * the walker has passed shows that way); the line ahead in its own colour over a casing, faded to 0.4 while the route is
 * withheld ("having your tracks disappear is a scary thing"); round caps and joins. On arrival (`routeHomeFeatureCollections`,
 * `:137-150`) the line ahead goes and a ring with a check stands at the start while "Arrived" is held.
 *
 * Each line's source and layers are made with its points and made again only when the route changes ([WayBackView.version],
 * every 5 s at most: review S8), the GeoJSON text built once per route. A line is composed only with two points. [onGiven] is
 * told the points each line was last given (the UI tests' probe).
 */
@Composable
fun WayBackLayers(
    view: WayBackView?,
    arrivedAt: LatLng?,
    dark: Boolean,
    onGiven: (atReturn: Int, ahead: Int) -> Unit = { _, _ -> },
) {
    val line = view?.line
    SideEffect { onGiven(line?.atReturn?.size ?: 0, line?.ahead?.size ?: 0) }
    val version = view?.version ?: -1L
    val atReturn = line?.atReturn.orEmpty()
    val ahead = if (arrivedAt == null) line?.ahead.orEmpty() else emptyList()
    if (atReturn.size >= 2) {
        key(version, "at-return") {
            val json = remember { lineGeoJson(atReturn) }
            LineLayer(
                id = "record-way-back-at-return-$version",
                source = rememberGeoJsonSource(GeoJsonData.JsonString(json)),
                color = const(wayBackPassed(dark)),
                width = const(WAY_BACK_PASSED_WIDTH),
                opacity = const(ROUTE_PASSED_OPACITY),
                cap = const(LineCap.Round),
                join = const(LineJoin.Round),
            )
        }
    }
    if (ahead.size >= 2) {
        val opacity = if (line?.aheadIsCurrent == false) ROUTE_AHEAD_FADED_OPACITY else 1f
        key(version, "ahead", opacity) {
            val json = remember { lineGeoJson(ahead) }
            val source = rememberGeoJsonSource(GeoJsonData.JsonString(json))
            LineLayer(
                id = "record-way-back-ahead-casing-$version",
                source = source,
                color = const(casingColour(dark)),
                width = const(WAY_BACK_AHEAD_WIDTH + CASING_WIDTH * 2),
                opacity = const(opacity),
                cap = const(LineCap.Round),
                join = const(LineJoin.Round),
            )
            LineLayer(
                id = "record-way-back-ahead-$version",
                source = source,
                color = const(wayBackAhead(dark)),
                width = const(WAY_BACK_AHEAD_WIDTH),
                opacity = const(opacity),
                cap = const(LineCap.Round),
                join = const(LineJoin.Round),
            )
        }
    }
    if (arrivedAt != null) {
        key(arrivedAt, dark) {
            val json = remember { pointGeoJson(arrivedAt) }
            val ring = remember(dark) { ArrivedRingPainter(wayBackAhead(dark)) }
            SymbolLayer(
                id = "record-way-back-arrived",
                source = rememberGeoJsonSource(GeoJsonData.JsonString(json)),
                iconImage = image(ring, DpSize(ARRIVED_RING, ARRIVED_RING)),
                iconAllowOverlap = const(true),
                iconIgnorePlacement = const(true),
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

/** One Point as GeoJSON text. */
fun pointGeoJson(point: LatLng): String =
    """{"type":"Feature","properties":{},"geometry":{"type":"Point","coordinates":[${point.lng},${point.lat}]}}"""

/**
 * The keys the way back's two lines are made under: a line's source and layers are made again only when its key changes.
 * The line ahead changes with each route ([WayBackView.version]); the line at Return does not change during a return.
 */
data class WayBackLayerKeys(val atReturn: Long, val ahead: Long)

fun wayBackLayerKeys(view: WayBackView?): WayBackLayerKeys {
    val version = view?.version ?: -1L
    return WayBackLayerKeys(atReturn = version, ahead = version)
}
