package com.zynergylabs.forager.app.journal

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zynergylabs.forager.app.frame.FrameColors

/**
 * The Journal's look in Forager's colours (-245 "Forager look, iPhone behaviour"): Android's Tracks role is `tertiary`
 * (`RecordTypeStyle.kt`), TrailBlue by day and TrailBlueLight by night (`ui/theme/Color.kt`); a destructive action takes
 * Android's `error`, SignalRed, under white text. Type sizes are Material's scale, as Android's rows use it.
 */
fun trackColour(colors: FrameColors): Color = if (colors.dark) Color(0xFFA8C4E4) else Color(0xFF3B6EA5)

val DELETE_RED = Color(0xFFB33B3B)

/** Android's `error` at night, SignalRedLight, for a failure line on the dark page. */
val DELETE_RED_ON_DARK = Color(0xFFE89A9A)

fun bodyLarge(colors: FrameColors) = TextStyle(color = colors.onPage, fontSize = 16.sp)
fun bodyMedium(colors: FrameColors) = TextStyle(color = colors.onPage, fontSize = 14.sp)
fun bodySmall(colors: FrameColors) = TextStyle(color = colors.onChromeVariant, fontSize = 12.sp)
fun labelLarge(colors: FrameColors) = TextStyle(color = colors.onChromeVariant, fontSize = 14.sp, fontWeight = FontWeight.Medium)
fun titleLarge(colors: FrameColors) = TextStyle(color = colors.onPage, fontSize = 22.sp)
fun titleSmall(colors: FrameColors) = TextStyle(color = colors.onPage, fontSize = 14.sp, fontWeight = FontWeight.Medium)

/** The share glyph: a box open at the top with an arrow rising out of it (Apple's share symbol's shape), on a 24-unit grid. */
@Composable
fun ShareGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(24.dp)) {
        val u = size.minDimension / 24f
        val stroke = Stroke(width = 1.8f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val box = Path().apply {
            moveTo(8f * u, 9f * u); lineTo(5f * u, 9f * u); lineTo(5f * u, 21f * u); lineTo(19f * u, 21f * u)
            lineTo(19f * u, 9f * u); lineTo(16f * u, 9f * u)
        }
        drawPath(box, color, style = stroke)
        drawLine(color, Offset(12f * u, 2.5f * u), Offset(12f * u, 14.5f * u), 1.8f * u, StrokeCap.Round)
        val head = Path().apply { moveTo(8.5f * u, 6f * u); lineTo(12f * u, 2.5f * u); lineTo(15.5f * u, 6f * u) }
        drawPath(head, color, style = stroke)
    }
}

/** A small turning arc in Share's place while the file is written; it adds no words (Share's own label stays on the button). */
@Composable
fun Spinner(color: Color, modifier: Modifier = Modifier) {
    val turn = rememberInfiniteTransition(label = "journal-spinner")
    val angle by turn.animateFloat(0f, 360f, infiniteRepeatable(tween(900, easing = LinearEasing)), label = "journal-spinner-angle")
    Canvas(modifier.size(20.dp)) {
        drawArc(color, startAngle = angle, sweepAngle = 270f, useCenter = false, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
    }
}
