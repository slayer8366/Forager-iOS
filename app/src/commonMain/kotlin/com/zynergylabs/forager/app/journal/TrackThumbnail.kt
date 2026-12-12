package com.zynergylabs.forager.app.journal

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.zynergylabs.forager.app.domain.model.TrackPoint
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min

/**
 * A track's shape as a small drawing, north up (Android's `TrackThumbnail`, `ui/log/TrackThumbnail.kt`): fewer than two
 * points draws nothing, since an empty box would read as a track that failed to draw.
 */
@Composable
fun TrackThumbnail(points: List<TrackPoint>, color: Color, modifier: Modifier = Modifier) {
    if (points.size < 2) return
    Canvas(modifier) {
        val stroke = 2.dp.toPx()
        val projected = projectTrackToBox(points, size.width, size.height, inset = stroke)
        val path = Path()
        projected.forEachIndexed { i, (x, y) -> if (i == 0) path.moveTo(x, y) else path.lineTo(x, y) }
        drawPath(path, color, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/**
 * Android's `projectTrackToBox`, its arithmetic unchanged: one scale for both axes, longitude scaled by the cosine of the
 * middle latitude, centred, [inset] in from each edge (capped at half the shorter side); fewer than two points, nothing.
 */
fun projectTrackToBox(points: List<TrackPoint>, width: Float, height: Float, inset: Float = 0f): List<Pair<Float, Float>> {
    if (points.size < 2) return emptyList()
    val minLat = points.minOf { it.lat }
    val maxLat = points.maxOf { it.lat }
    val minLng = points.minOf { it.lng }
    val maxLng = points.maxOf { it.lng }
    val lngScale = cos((minLat + maxLat) / 2.0 * (PI / 180.0))
    val spanX = (maxLng - minLng) * lngScale
    val spanY = maxLat - minLat
    val margin = min(inset.toDouble(), min(width, height) / 2.0).coerceAtLeast(0.0)
    val availW = max(0.0, width - 2.0 * margin)
    val availH = max(0.0, height - 2.0 * margin)
    val scale = when {
        spanX == 0.0 && spanY == 0.0 -> 0.0
        spanX == 0.0 -> availH / spanY
        spanY == 0.0 -> availW / spanX
        else -> min(availW / spanX, availH / spanY)
    }
    val left = margin + (availW - spanX * scale) / 2.0
    val top = margin + (availH - spanY * scale) / 2.0
    return points.map { p -> (left + (p.lng - minLng) * lngScale * scale).toFloat() to (top + (maxLat - p.lat) * scale).toFloat() }
}
