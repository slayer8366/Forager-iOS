package com.zynergylabs.forager.app.frame

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.zynergylabs.forager.app.domain.GeoDistance
import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.domain.model.Region
import org.maplibre.compose.expressions.dsl.const
import org.maplibre.compose.expressions.value.LineCap
import org.maplibre.compose.layers.FillLayer
import org.maplibre.compose.layers.LineLayer
import org.maplibre.compose.sources.GeoJsonData
import org.maplibre.compose.sources.rememberGeoJsonSource

/**
 * P6a (RECORD -390): every downloaded area on the frame's map, as Android draws its offline regions on the Maps tab whatever
 * map is drawn (`ui/map/layers/MapLayers.kt:149-153`, `:219-232`, `:415-443`; `OverlayLineSpecs.kt:119-156`;
 * `OverlayFeatures.kt:215-225`; `ui/theme/MapPalette.kt:98-141`, Forager pre-main 970abaac5): a 32-point circle of the area's
 * radius ([GeoDistance.circlePolygonPoints], shared), filled #0B0B0B at 0.2, with a dashed outline (white, 1.5 dp, 6 dp on and
 * 4 dp off, butt ends) over a solid border 1.5 dp wider on each side, which by day is fully transparent. Android's night
 * palette (a #202020 fill, black dashes, the white border at 0.85) follows its night map, which the iPhone does not have yet
 * (RECORD -336), so the day palette is drawn.
 *
 * Android draws the circles over every basemap, so they show on today's one-colour test map too (the owner, 2026-12-20).
 */
object OfflineAreasOnMap {
    /** The areas to draw, read while composing (state-backed, so the circles follow the list); none until something sets it. */
    var areas: () -> List<Region>? by mutableStateOf({ null })

    /** P6c: the areas as the list read them (each with whether its tiles are here), for "an area holds tiles"; none until set. */
    var regions: () -> List<com.zynergylabs.forager.app.domain.OfflineRegionSummary>? by mutableStateOf({ null })
}

const val OFFLINE_AREA_FILL_LAYER = "offline-region-circles-layer"
const val OFFLINE_AREA_BORDER_LAYER = "offline-region-circles-border-layer"
const val OFFLINE_AREA_OUTLINE_LAYER = "offline-region-circles-outline-layer"

/** `OFFLINE_REGION_FILL_OPACITY`, `MapLayers.kt:220`. */
const val OFFLINE_AREA_FILL_OPACITY = 0.2f
val OFFLINE_AREA_FILL = Color(0xFF0B0B0B)
private val OUTLINE_WIDTH = 1.5.dp
private const val DASH_DP = 6f
private const val GAP_DP = 4f
private val BORDER_DAY = Color(0x00FFFFFF)

/** The areas as one GeoJSON FeatureCollection of polygons, each a closed 33-point ring (`offlineRegionCirclesFeatureCollection`). */
fun offlineAreasGeoJson(areas: List<Region>): String = areas.joinToString(",", "{\"type\":\"FeatureCollection\",\"features\":[", "]}") { area ->
    val ring = GeoDistance.circlePolygonPoints(LatLng(area.lat, area.lng), area.radiusKm)
    ring.joinToString(",", "{\"type\":\"Feature\",\"properties\":{},\"geometry\":{\"type\":\"Polygon\",\"coordinates\":[[", "]]}}") { "[${it.lng},${it.lat}]" }
}

/** The areas a circle is drawn for: each area listed, and none when none is (`MapLayers.kt`: a circle per region). */
fun offlineAreasToDraw(areas: List<Region>?): List<Region> = areas.orEmpty()

/** The circles, in the frame's map style above the base style and under the slots' layers and the dot. None while no area. */
@Composable
fun OfflineAreaCircles() {
    val areas = offlineAreasToDraw(OfflineAreasOnMap.areas())
    if (areas.isEmpty()) return
    val json = remember(areas) { offlineAreasGeoJson(areas) }
    key(json) {
        val source = rememberGeoJsonSource(GeoJsonData.JsonString(json))
        FillLayer(id = OFFLINE_AREA_FILL_LAYER, source = source, color = const(OFFLINE_AREA_FILL), opacity = const(OFFLINE_AREA_FILL_OPACITY))
        LineLayer(
            id = OFFLINE_AREA_BORDER_LAYER,
            source = source,
            color = const(BORDER_DAY),
            width = const(OUTLINE_WIDTH * 3),
            cap = const(LineCap.Butt),
        )
        LineLayer(
            id = OFFLINE_AREA_OUTLINE_LAYER,
            source = source,
            color = const(Color.White),
            width = const(OUTLINE_WIDTH),
            cap = const(LineCap.Butt),
            dasharray = const(listOf(DASH_DP / OUTLINE_WIDTH.value, GAP_DP / OUTLINE_WIDTH.value)),
        )
    }
}
