package com.zynergylabs.forager.app.frame

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/**
 * The frame's icons, drawn on a 24-unit grid after the Material icons Android uses (`Fullscreen`, `FullscreenExit`,
 * `Navigation`, `MyLocation`, `Layers`, `Map`, `MenuBook`, `Settings`, `Add`). The app has no icon library (no Material on iOS), so each is
 * a few strokes; the shapes are close, not exact copies.
 */
enum class FrameIcon { FULLSCREEN, FULLSCREEN_EXIT, NORTH, LOCATE, LAYERS, MAP, JOURNAL, TOOLS, ADD }

@Composable
fun FrameIconGlyph(icon: FrameIcon, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(24.dp)) {
        val u = size.minDimension / 24f
        val stroke = Stroke(width = 2f * u, cap = StrokeCap.Round)
        fun p(x: Float, y: Float) = Offset(x * u, y * u)
        fun line(vararg pts: Pair<Float, Float>) {
            val path = Path()
            pts.forEachIndexed { i, (x, y) -> if (i == 0) path.moveTo(x * u, y * u) else path.lineTo(x * u, y * u) }
            drawPath(path, color, style = stroke)
        }
        when (icon) {
            FrameIcon.FULLSCREEN -> {
                line(4f to 9f, 4f to 4f, 9f to 4f); line(15f to 4f, 20f to 4f, 20f to 9f)
                line(20f to 15f, 20f to 20f, 15f to 20f); line(9f to 20f, 4f to 20f, 4f to 15f)
            }
            FrameIcon.FULLSCREEN_EXIT -> {
                line(4f to 9f, 9f to 9f, 9f to 4f); line(15f to 4f, 15f to 9f, 20f to 9f)
                line(20f to 15f, 15f to 15f, 15f to 20f); line(9f to 20f, 9f to 15f, 4f to 15f)
            }
            FrameIcon.NORTH -> {
                val path = Path().apply { moveTo(12f * u, 3f * u); lineTo(19f * u, 20f * u); lineTo(12f * u, 16f * u); lineTo(5f * u, 20f * u); close() }
                drawPath(path, color, style = Fill)
            }
            FrameIcon.LOCATE -> {
                drawCircle(color, radius = 7f * u, center = p(12f, 12f), style = stroke)
                drawCircle(color, radius = 3f * u, center = p(12f, 12f))
                line(12f to 1.5f, 12f to 5f); line(12f to 19f, 12f to 22.5f); line(1.5f to 12f, 5f to 12f); line(19f to 12f, 22.5f to 12f)
            }
            FrameIcon.LAYERS -> {
                // Material's Layers (P6b's row): a filled sheet, and the edge of the one under it.
                val top = Path().apply { moveTo(12f * u, 2.5f * u); lineTo(21f * u, 9.5f * u); lineTo(12f * u, 16.5f * u); lineTo(3f * u, 9.5f * u); close() }
                drawPath(top, color, style = Fill)
                line(3f to 14f, 12f to 21f, 21f to 14f)
            }
            FrameIcon.MAP -> line(3f to 6f, 9f to 4f, 15f to 6f, 21f to 4f, 21f to 18f, 15f to 20f, 9f to 18f, 3f to 20f, 3f to 6f).also {
                line(9f to 4f, 9f to 18f); line(15f to 6f, 15f to 20f)
            }
            FrameIcon.JOURNAL -> {
                line(12f to 6f, 12f to 20f)
                line(12f to 6f, 7f to 4.5f, 3f to 5f, 3f to 19f, 7f to 18.5f, 12f to 20f)
                line(12f to 6f, 17f to 4.5f, 21f to 5f, 21f to 19f, 17f to 18.5f, 12f to 20f)
            }
            FrameIcon.TOOLS -> gear(u, color, stroke)
            // Material's Add (step 6's "+" row): two strokes crossing at the centre.
            FrameIcon.ADD -> {
                line(12f to 5f, 12f to 19f); line(5f to 12f, 19f to 12f)
            }
        }
    }
}

private fun DrawScope.gear(u: Float, color: Color, stroke: Stroke) {
    drawCircle(color, radius = 3.2f * u, center = Offset(12f * u, 12f * u), style = stroke)
    drawCircle(color, radius = 7f * u, center = Offset(12f * u, 12f * u), style = stroke)
    for (i in 0 until 8) {
        val a = i * kotlin.math.PI / 4
        val c = kotlin.math.cos(a).toFloat()
        val s = kotlin.math.sin(a).toFloat()
        drawLine(color, Offset((12f + 7f * c) * u, (12f + 7f * s) * u), Offset((12f + 10f * c) * u, (12f + 10f * s) * u), 2.6f * u, StrokeCap.Round)
    }
}
