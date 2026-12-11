package com.zynergylabs.forager.app.record.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.Painter

/**
 * Android's arrival ring (`RouteHomeLayers.kt:336-361`, Forager pre-main b9f839ca4): a white disc ringed in the line ahead's
 * colour, with a check in that colour; the stroke 3 of 36 units, the check's three points at Android's proportions.
 */
internal class ArrivedRingPainter(private val colour: Color) : Painter() {
    override val intrinsicSize: Size get() = Size.Unspecified

    override fun DrawScope.onDraw() {
        val side = size.minDimension
        val stroke = side * 3f / 36f
        val centre = Offset(size.width / 2f, size.height / 2f)
        val radius = side / 2f - stroke
        drawCircle(Color.White, radius = radius, center = centre)
        drawCircle(colour, radius = radius, center = centre, style = Stroke(width = stroke))
        val check = Path().apply {
            moveTo(side * 0.30f, side * 0.52f)
            lineTo(side * 0.45f, side * 0.66f)
            lineTo(side * 0.71f, side * 0.38f)
        }
        drawPath(check, colour, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
