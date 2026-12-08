package com.zynergylabs.forager.app.frame

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToLong

/** Android's readout line style (`CompassStripMeasurement.kt`, RECORD -728 there): 14 sp on a 20 sp line. */
private val READOUT_FONT = 14.sp
private val READOUT_LINE = 20.sp

/** Android's separator: a dot with 8 dp each side (`Spacing.sm`). */
private val SEPARATOR_GAP = 8.dp

/** Android's words (`NavigationHudText.kt:51`, `:61`). */
const val STRIP_ALTITUDE_LABEL = "Alt"
const val STRIP_ALTITUDE_UNAVAILABLE_TEXT = "Alt unavailable"

/** Android's altitude form in its default units (imperial, `AvailabilityUiState.kt:413`): whole feet. */
internal fun altitudeText(meters: Double): String = "${(meters * 10_000 / 3_048).roundToLong()} ft"

internal fun readoutStyle(colors: FrameColors) = TextStyle(color = colors.onChrome, fontSize = READOUT_FONT, lineHeight = READOUT_LINE, fontWeight = FontWeight.Medium)

/**
 * The strip's one readout line, in both orientations (the owner, 2026-12-08: "All three, as Android", "One line in portrait
 * too, as Android"): heading · altitude · coordinates, with [readoutsFitBeside] deciding at this width what shows. The heading
 * here is "Compass unavailable" (no compass on iPhone yet; it names itself, no label), as the crossed-out compass in landscape
 * (Android's RECORD -735). The altitude is [MapScreenState.altitudeMeters] with its label "Alt", or "Alt unavailable". The
 * coordinates never drop.
 */
@Composable
internal fun StripReadoutLine(state: MapScreenState, colors: FrameColors, landscape: Boolean, modifier: Modifier = Modifier) {
    val style = readoutStyle(colors)
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val shown = state.position.value
    val coordinates = positionText(shown)
    val dim = shown?.look == FramePositionLook.STALE || shown?.look == FramePositionLook.LAST_KNOWN
    val altitude = state.altitudeMeters?.let { altitudeText(it) } ?: STRIP_ALTITUDE_UNAVAILABLE_TEXT
    val altitudeLabel = if (state.altitudeMeters != null) STRIP_ALTITUDE_LABEL else null
    BoxWithConstraints(modifier) {
        fun w(text: String) = measurer.measure(text, style, maxLines = 1, softWrap = false).size.width
        val iconPx = with(density) { READOUT_LINE.toPx() }.toInt()
        val gapPx = with(density) { SEPARATOR_GAP.roundToPx() }
        val labelGapPx = with(density) { 4.dp.roundToPx() }
        val headingPx = if (landscape) iconPx else w(STRIP_NO_COMPASS_TEXT)
        val fit = readoutsFitBeside(
            availablePx = constraints.maxWidth,
            coordinatesPx = w(coordinates),
            labelsPx = listOf(0, altitudeLabel?.let { w(it) + labelGapPx } ?: 0),
            valuesPx = listOf(headingPx, w(altitude)),
            separatorPx = w("·") + 2 * gapPx,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            @Composable
            fun separator() = BasicText("·", Modifier.padding(horizontal = SEPARATOR_GAP), style = style)
            if (fit.shown[0]) {
                if (landscape) CompassUnavailableIcon(colors.onChrome) else BasicText(STRIP_NO_COMPASS_TEXT, Modifier.testTag("frame.strip.heading"), style = style)
                separator()
            }
            if (fit.shown[1]) {
                val text = if (fit.labels && altitudeLabel != null) "$altitudeLabel $altitude" else altitude
                BasicText(text, Modifier.testTag("frame.strip.altitude"), style = style)
                separator()
            }
            BasicText(
                coordinates,
                Modifier.testTag("frame.strip.position"),
                style = style.copy(color = if (dim) colors.onChrome.copy(alpha = 0.5f) else colors.onChrome),
                maxLines = 1,
            )
        }
    }
}

/**
 * What the landscape corner strip needs, in px (Android's `rememberLandscapeStripNeed`): its padding, the three-dot button's
 * square when there is one, and the readouts without labels, each after its separator; the coordinates alone as the least.
 */
@Composable
internal fun rememberCornerStripNeed(state: MapScreenState, colors: FrameColors, hasQuickSettings: Boolean): Pair<Int, Int> {
    val style = readoutStyle(colors)
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val coordinates = positionText(state.position.value)
    val altitude = state.altitudeMeters?.let { altitudeText(it) } ?: STRIP_ALTITUDE_UNAVAILABLE_TEXT
    return remember(coordinates, altitude, hasQuickSettings, density) {
        fun w(text: String) = measurer.measure(text, style, maxLines = 1, softWrap = false).size.width
        with(density) {
            val chrome = 2 * 16.dp.roundToPx() + (if (hasQuickSettings) 36.dp.roundToPx() else 0)
            val separator = w("·") + 2 * SEPARATOR_GAP.roundToPx()
            val coordinatesPx = w(coordinates)
            val full = chrome + coordinatesPx + 2 * separator + READOUT_LINE.roundToPx() + w(altitude)
            full to (chrome + coordinatesPx)
        }
    }
}

/** Android's crossed-out compass (`Icons.Filled.ExploreOff`, RECORD -735 there), drawn: a compass with a slash through it. */
@Composable
internal fun CompassUnavailableIcon(color: Color) {
    Canvas(Modifier.size(20.dp).semantics { contentDescription = STRIP_NO_COMPASS_TEXT }.testTag("frame.strip.heading")) {
        val c = Offset(size.width / 2, size.height / 2)
        val r = size.minDimension / 2 - 1.5.dp.toPx()
        drawCircle(color, r, c, style = Stroke(1.6.dp.toPx()))
        drawLine(color, Offset(c.x, c.y - r * 0.6f), Offset(c.x, c.y + r * 0.6f), 1.6.dp.toPx(), StrokeCap.Round)
        drawLine(color, Offset(size.width * 0.1f, size.height * 0.1f), Offset(size.width * 0.9f, size.height * 0.9f), 1.8.dp.toPx(), StrokeCap.Round)
    }
}
