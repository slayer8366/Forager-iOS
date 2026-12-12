package com.zynergylabs.forager.app.journal

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.zynergylabs.forager.app.A2_LOCAL_STYLE_JSON
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.frame.FrameColors
import org.maplibre.compose.camera.CameraAnimation
import org.maplibre.compose.camera.CameraFit
import org.maplibre.compose.expressions.dsl.const
import org.maplibre.compose.interaction.MapInteractions
import org.maplibre.compose.layers.CircleLayer
import org.maplibre.compose.layers.LineLayer
import org.maplibre.compose.map.MaplibreMap
import org.maplibre.compose.map.rememberMapState
import org.maplibre.compose.sources.GeoJsonData
import org.maplibre.compose.sources.rememberGeoJsonSource
import org.maplibre.compose.style.BaseStyle
import org.maplibre.compose.util.DpPadding
import org.maplibre.spatialk.geojson.BoundingBox
import kotlin.time.Duration

const val TRACK_SHEET_MAP_TAG = "journal.sheet.map"

/**
 * The small map at the top of the sheet (-338 Q6 "Small map in the sheet"; RECORD -348 "The map anyway"): the frame's own
 * base style, so it shows what the Maps tab shows for that place (today the style's background only: no tiles exist on iPhone
 * until step 3), the track's kept points as a line in the Tracks colour over a white casing, start and end marked, the camera
 * fitted to the track. Not interactive: the sheet's drag and scroll keep their meaning. Fewer than two points: no map, as
 * Android draws no drawing.
 */
@Composable
fun TrackSheetMap(points: List<TrackPoint>, colors: FrameColors, modifier: Modifier = Modifier) {
    if (points.size < 2) return
    val line = trackLineGeoJson(points)
    val ends = trackEndsGeoJson(points)
    val colour = trackColour(colors)
    val mapState = rememberMapState(baseStyle = BaseStyle.Json(A2_LOCAL_STYLE_JSON)) {
        val lineSource = rememberGeoJsonSource(GeoJsonData.JsonString(line))
        val endsSource = rememberGeoJsonSource(GeoJsonData.JsonString(ends))
        LineLayer(id = "journal-track-casing", source = lineSource, color = const(Color.White), width = const(6.dp))
        LineLayer(id = "journal-track-line", source = lineSource, color = const(colour), width = const(3.dp))
        CircleLayer(
            id = "journal-track-ends",
            source = endsSource,
            color = const(colour),
            radius = const(5.dp),
            strokeColor = const(Color.White),
            strokeWidth = const(2.dp),
        )
    }
    val box = trackBounds(points)
    LaunchedEffect(box) {
        mapState.animateCameraToBounds(
            BoundingBox(west = box[0], south = box[1], east = box[2], north = box[3]),
            CameraFit(fitPadding = DpPadding(24.dp, 24.dp, 24.dp, 24.dp)),
            CameraAnimation.Ease { duration = Duration.ZERO },
        )
    }
    // The tag sits on a Compose box around the map's own view, so a UI test finds the map's frame.
    Box(
        modifier
            .fillMaxWidth()
            .height(160.dp)
            .clip(RoundedCornerShape(12.dp))
            .semantics { isTraversalGroup = true }
            .testTag(TRACK_SHEET_MAP_TAG),
    ) {
        MaplibreMap(modifier = Modifier.fillMaxSize(), state = mapState, interactions = MapInteractions.None, overlay = {})
    }
}

/** West, south, east, north of [points]. */
fun trackBounds(points: List<TrackPoint>): List<Double> =
    listOf(points.minOf { it.lng }, points.minOf { it.lat }, points.maxOf { it.lng }, points.maxOf { it.lat })

fun trackLineGeoJson(points: List<TrackPoint>): String {
    val coordinates = points.joinToString(",") { "[${it.lng},${it.lat}]" }
    return """{"type":"Feature","properties":{},"geometry":{"type":"LineString","coordinates":[$coordinates]}}"""
}

fun trackEndsGeoJson(points: List<TrackPoint>): String {
    val first = points.first()
    val last = points.last()
    return """{"type":"Feature","properties":{},"geometry":{"type":"MultiPoint","coordinates":[[${first.lng},${first.lat}],[${last.lng},${last.lat}]]}}"""
}
