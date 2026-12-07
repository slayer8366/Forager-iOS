package com.zynergylabs.forager.app.record.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.key
import androidx.compose.ui.unit.dp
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
    // Runs 47807919464 and 47848937554: the layers were given 6 and 5 points (the probe) and drew nothing, first with one
    // source per line whose data changed, then with source and layer made again on each change. Now a line is composed only
    // when it has two points, and the line ahead is handed over as a geometry (`GeoJsonData.Features`) while the line at
    // Return stays text (`GeoJsonData.JsonString`), so the next run shows which form the iOS runtime draws.
    val atReturn = line?.atReturn.orEmpty()
    val ahead = line?.ahead.orEmpty()
    if (atReturn.size >= 2) {
        val json = lineGeoJson(atReturn)
        key(json) {
            val id = "record-way-back-at-return-${json.hashCode()}"
            TrackLayerId(id)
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
            TrackLayerId(id)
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

/**
 * The planner's second diagnosis (under the UI test's [RecordMapDiagnostics.DIAG_LINE_ARGUMENT] only): one fixed, thick,
 * magenta line from launch, through the synthetic walk's ground near 0,0, so a screenshot shows whether any GeoJSON line in
 * this slot is drawn at all.
 */
@Composable
fun DiagnosisLine() {
    val json = lineGeoJson(listOf(LatLng(0.0000, 0.0010), LatLng(0.0050, 0.0010)))
    TrackLayerId(RecordMapDiagnostics.DIAG_LINE_ID)
    LineLayer(
        id = RecordMapDiagnostics.DIAG_LINE_ID,
        source = rememberGeoJsonSource(GeoJsonData.JsonString(json)),
        color = const(androidx.compose.ui.graphics.Color(0xFFFF00FF)),
        width = const(12.dp),
    )
    // The researcher's third check: the same kind of line, yellow, its source tiled synchronously.
    val syncJson = lineGeoJson(listOf(LatLng(0.0000, 0.0013), LatLng(0.0050, 0.0013)))
    TrackLayerId(RecordMapDiagnostics.DIAG_LINE_SYNC_ID)
    LineLayer(
        id = RecordMapDiagnostics.DIAG_LINE_SYNC_ID,
        source = rememberGeoJsonSource(GeoJsonData.JsonString(syncJson)) { synchronousTiling = true },
        color = const(androidx.compose.ui.graphics.Color(0xFFFFFF00)),
        width = const(12.dp),
    )
}
