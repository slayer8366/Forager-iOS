package com.zynergylabs.forager.app.record.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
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
 * The line ahead's source and layers are made with its points and made again only when the route changes
 * ([WayBackView.version], every 5 s at most: review S8); the line at Return's only when it changes, which is not during a
 * return ([wayBackLayerKeys]). The GeoJSON text is built once for each. A line is composed only with two points. [onGiven] is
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
    // Every line is drawn from its spec alone, under its spec's key: what is made again, and when, is [wayBackLines]'s.
    wayBackLines(view, arrivedAt, dark).forEach { spec ->
        key(spec.key) {
            val json = remember { lineGeoJson(spec.points) }
            val source = rememberGeoJsonSource(GeoJsonData.JsonString(json))
            spec.layers.forEach { layer ->
                LineLayer(
                    id = layer.id,
                    source = source,
                    color = const(layer.color),
                    width = const(layer.width),
                    opacity = const(layer.opacity),
                    cap = const(LineCap.Round),
                    join = const(LineJoin.Round),
                )
            }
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

/** One map layer of a way-back line. */
data class WayBackLayerSpec(val id: String, val color: Color, val width: Dp, val opacity: Float)

/** One way-back line: its points, the key its source and layers are made under, and its layers in drawing order. */
data class WayBackLineSpec(val key: String, val points: List<LatLng>, val layers: List<WayBackLayerSpec>)

/**
 * The way back's lines as [WayBackLayers] draws them, bottom first: the line at Return (grey, 0.6), then the line ahead
 * over its casing (faded to 0.4 while withheld), as Android's `RouteHomeLayers` (`:200-300`). A line with fewer than two
 * points is not drawn; the line ahead goes while "Arrived" is held ([arrivedAt]).
 */
fun wayBackLines(view: WayBackView?, arrivedAt: LatLng?, dark: Boolean): List<WayBackLineSpec> {
    val line = view?.line ?: return emptyList()
    val keys = wayBackLayerKeys(view)
    val out = mutableListOf<WayBackLineSpec>()
    // The theme is in every key: whether maplibre-compose sets a layer's colour in place is not shown here, so a change
    // of theme makes the lines again in the other colours (the second review's F5).
    val theme = if (dark) "dark" else "light"
    if (line.atReturn.size >= 2) {
        // The generation and the points: the generation alone is 0 for every return along the walker's track (F6).
        val tag = "${keys.atReturn}-${line.atReturn.hashCode().toUInt().toString(16)}-$theme"
        out += WayBackLineSpec(
            key = "at-return:$tag",
            points = line.atReturn,
            layers = listOf(WayBackLayerSpec("record-way-back-at-return-$tag", wayBackPassed(dark), WAY_BACK_PASSED_WIDTH, ROUTE_PASSED_OPACITY)),
        )
    }
    val ahead = if (arrivedAt == null) line.ahead else emptyList()
    if (ahead.size >= 2) {
        val opacity = if (!line.aheadIsCurrent) ROUTE_AHEAD_FADED_OPACITY else 1f
        val version = "${keys.ahead}-$theme"
        out += WayBackLineSpec(
            key = "ahead:$version:$opacity",
            points = ahead,
            layers = listOf(
                WayBackLayerSpec("record-way-back-ahead-casing-$version", casingColour(dark), WAY_BACK_AHEAD_WIDTH + CASING_WIDTH * 2, opacity),
                WayBackLayerSpec("record-way-back-ahead-$version", wayBackAhead(dark), WAY_BACK_AHEAD_WIDTH, opacity),
            ),
        )
    }
    return out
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
    // The line at Return: the route it was taken from (`RouteLine.atReturnGeneration`, shared), the same all through a return.
    val atReturn = view?.line?.atReturnGeneration ?: -1L
    return WayBackLayerKeys(atReturn = atReturn, ahead = version)
}
