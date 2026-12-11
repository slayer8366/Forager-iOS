package com.zynergylabs.forager.app.frame

import androidx.compose.foundation.Canvas
import com.zynergylabs.forager.app.journal.DistanceUnit
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToLong

/** Android's readout line style (`CompassStripMeasurement.kt`, RECORD -728 there): 14 sp on a 20 sp line. */
private val READOUT_FONT = 14.sp
private val READOUT_LINE = 20.sp

/** Android's gaps either side of a dot: `Spacing.sm`, squeezing to `Spacing.xs` (H7 there). */
private val SEPARATOR_GAP = 8.dp
private val SEPARATOR_MIN_GAP = 4.dp

/** Android's north arrow's fixed slot (`STRIP_NEEDLE_SIZE`, `CompassStripMeasurement.kt:199`). */
val STRIP_NEEDLE_SIZE = 18.dp

/** The strip's line padding, Android's `Spacing.sm` (`AvailabilityMapControlsUi.kt:190`). */
val STRIP_LINE_PADDING = 8.dp

/**
 * Android's `stripReadoutShiftToMenu` (`CompassStripMeasurement.kt:54`, RECORD -983, -984): the readout moves toward the
 * three-dot button by half of `Spacing.sm` plus the dots' inset in the 36 pt button, so it is centred between the arrow and
 * the dots. Not navigating (the arrow is drawn).
 */
val STRIP_READOUT_SHIFT_TO_MENU: Dp = (8.dp + ((36.dp - 20.dp) / 2 + 20.dp * (10f / 24f))) / 2

/** Android's words (`NavigationHudText.kt:51`, `:61`). */
const val STRIP_ALTITUDE_LABEL = "Alt"
const val STRIP_ALTITUDE_UNAVAILABLE_TEXT = "Alt unavailable"


/**
 * Android's `widestStripHeights` (`CompassStripWindows.kt:34`): the widest heights the strip writes in [unit], in tabular
 * figures: five digits of feet (the highest summit is 29 032 ft) or four of metres, one fewer with the minus sign.
 */
fun widestStripHeights(unit: DistanceUnit): List<String> = when (unit) {
    DistanceUnit.MILES -> listOf("88888 ft", "-8888 ft")
    DistanceUnit.KILOMETERS -> listOf("8888 m", "-888 m")
}

/**
 * Android's `stripAltitudeWindow` (`CompassStripWindows.kt:47` to `:52`): the widest height with its label ([labelPx], 0
 * without), or "Alt unavailable" (a status that names itself), whichever is wider.
 */
fun stripAltitudeWindowPx(unit: DistanceUnit, widthOf: (String) -> Int, labelPx: Int): Int =
    maxOf(labelPx + widestStripHeights(unit).maxOf(widthOf), widthOf(STRIP_ALTITUDE_UNAVAILABLE_TEXT))

/** For tests: called each time the probe's strip text is built. */
internal var stripFitTextBuilt: () -> Unit = {}

/**
 * The coordinates' window, Android's (RECORD -987; `CompassStripMeasurement.kt:160`, `coordinatesBothFormsWidthPx`, used at
 * `AvailabilityMapControlsUi.kt:392` and in the landscape need at `:150`): the current position's own form(s) measured in
 * tabular figures, the wider when there are two. The iPhone shows one form, so the window is its width: a changing digit
 * moves nothing (tabular figures), and the window follows the position's width class (a sign or an integer digit).
 */
fun stripCoordinatesWindowPx(coordinatesPx: Int): Int = coordinatesPx

internal fun readoutStyle(colors: FrameColors) = TextStyle(color = colors.onChrome, fontSize = READOUT_FONT, lineHeight = READOUT_LINE, fontWeight = FontWeight.Medium)

/** Values in tabular figures, so a changing digit never moves the line (Android's `fontFeatureSettings = "tnum"`, RECORD -987). */
private fun valueStyle(colors: FrameColors) = readoutStyle(colors).copy(fontFeatureSettings = "tnum")

/** What [squeezeStripWindows] gives: the gap either side of each dot, and each value's window. */
data class StripSqueeze(val gapPx: Int, val windowsPx: List<Int>)

/**
 * Android's squeeze (H7, `AvailabilityMapControlsUi.kt:386`): each value sits in a window sized for the widest it can hold;
 * where the line is short the gaps either side of the dots tighten from [gapPx] to [minGapPx]; past that the windows shrink
 * to what they show ([valuesPx]).
 */
fun squeezeStripWindows(availablePx: Int, windowsPx: List<Int>, valuesPx: List<Int>, dotPx: Int, gapPx: Int, minGapPx: Int): StripSqueeze {
    val dots = (windowsPx.size - 1).coerceAtLeast(0)
    if (dots == 0) return StripSqueeze(gapPx, windowsPx)
    val room = availablePx - windowsPx.sum() - dots * dotPx
    val gap = (room / (2 * dots)).coerceAtMost(gapPx)
    if (gap >= minGapPx) return StripSqueeze(gap, windowsPx)
    return StripSqueeze(minGapPx, valuesPx)
}

/**
 * The landscape corner strip's need, Android's `rememberLandscapeStripNeed` (`CompassStripMeasurement.kt:131`): the line's
 * padding, the arrow, the button and the readouts each after a separator; the coordinates alone as the least. With no fix,
 * the no-fix statement alone (:143).
 */
fun cornerStripNeedPx(chromePx: Int, noFixPx: Int, coordinatesWindowPx: Int, separatorPx: Int, headingPx: Int, altitudeWindowPx: Int, hasFix: Boolean, withHeading: Boolean = true): Pair<Int, Int> =
    if (!hasFix) (chromePx + noFixPx).let { it to it }
    else (chromePx + coordinatesWindowPx + (if (withHeading) 2 else 1) * separatorPx + (if (withHeading) headingPx else 0) + altitudeWindowPx) to (chromePx + coordinatesWindowPx)

/**
 * The strip's one readout line, in both orientations (the owner, 2026-12-08: "All three, as Android", "One line in portrait
 * too, as Android"), Android's `CompassElevationStrip` readout: with no fix, "Location services unavailable" alone (one
 * statement, `AvailabilityMapControlsUi.kt:87`); with one, heading · altitude · coordinates, [readoutsFitBeside] deciding
 * what shows, each value centred in its window ([squeezeStripWindows]). The heading is "Compass unavailable" (no compass on
 * iPhone yet), as the crossed-out compass in landscape (RECORD -735). The coordinates never drop; past the room they end in
 * "…", Android's last resort.
 */
@Composable
internal fun StripReadoutLine(state: MapScreenState, colors: FrameColors, landscape: Boolean, modifier: Modifier = Modifier) {
    val labelStyle = readoutStyle(colors)
    val valueStyle = valueStyle(colors)
    val shown = state.position.value
    if (shown == null) {
        Box(modifier.testTag("frame.strip.readout")) {
            BasicText(
                STRIP_NO_FIX_TEXT,
                Modifier.fillMaxWidth().testTag("frame.strip.noFix"),
                style = labelStyle.copy(textAlign = TextAlign.Center),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
        return
    }
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val coordinates = positionText(shown)
    val dim = shown.look == FramePositionLook.STALE || shown.look == FramePositionLook.LAST_KNOWN
    val altitude = state.altitudeMeters?.let { altitudeText(it, state.distanceUnit) } ?: STRIP_ALTITUDE_UNAVAILABLE_TEXT
    val altitudeLabel = if (state.altitudeMeters != null) STRIP_ALTITUDE_LABEL else null
    BoxWithConstraints(modifier.testTag("frame.strip.readout"), contentAlignment = Alignment.Center) {
        fun w(text: String, style: TextStyle) = measurer.measure(text, style, maxLines = 1, softWrap = false).size.width
        val iconPx = with(density) { READOUT_LINE.toPx() }.toInt()
        val gapPx = with(density) { SEPARATOR_GAP.roundToPx() }
        val minGapPx = with(density) { SEPARATOR_MIN_GAP.roundToPx() }
        val labelGapPx = with(density) { 4.dp.roundToPx() }
        val dotPx = w("·", labelStyle)
        val headingPx = if (landscape) iconPx else w(STRIP_NO_COMPASS_TEXT, labelStyle)
        val altitudePx = w(altitude, valueStyle)
        val coordinatesPx = w(coordinates, valueStyle)
        val coordinatesWindowPx = stripCoordinatesWindowPx(coordinatesPx)
        val labelPx = altitudeLabel?.let { w(it, labelStyle) + labelGapPx } ?: 0
        val available = constraints.maxWidth
        // Android measures the dots' gaps at their squeezed least (H7) and the coordinates first, whole.
        // The planner's call (2026-12-09, technical): with no heading source the landscape line has no heading readout (the
        // crossed-out compass is in the arrow slot); the rule then sees the altitude alone, nothing reserved for a heading.
        val fit = if (headingInLine(landscape)) {
            readoutsFitBeside(available, coordinatesPx, listOf(0, labelPx), listOf(headingPx, altitudePx), dotPx + 2 * minGapPx)
        } else {
            readoutsFitBeside(available, coordinatesPx, listOf(labelPx), listOf(altitudePx), dotPx + 2 * minGapPx)
                .let { ReadoutsFit(it.labels, listOf(false) + it.shown) }
        }
        val windows = buildList {
            if (fit.shown[0]) add(headingPx to headingPx)
            if (fit.shown[1]) (if (fit.labels) labelPx else 0).let { label ->
                val window = stripAltitudeWindowPx(state.distanceUnit, { t -> w(t, valueStyle) }, label)
                add(maxOf(window, altitudePx + label) to altitudePx + label)
            }
            add(coordinatesWindowPx to coordinatesPx)
        }
        val squeeze = squeezeStripWindows(available, windows.map { it.first }, windows.map { it.second }, dotPx, gapPx, minGapPx)
        // Built and written only while probing (read here, so turning it on recomposes this line), after composition.
        if (state.readout.probing) {
            stripFitTextBuilt()
            val fitText = "available=${available / density.density}:coordinates=${coordinatesPx / density.density}" +
                ":heading=${headingPx / density.density}:altitude=${altitudePx / density.density}:label=${labelPx / density.density}" +
                ":separator=${(dotPx + 2 * minGapPx) / density.density}"
            SideEffect { state.readout.stripFit = fitText }
        }
        val gap = with(density) { squeeze.gapPx.toDp() }
        val windowDp = with(density) { squeeze.windowsPx.map { it.toDp() } }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally)) {
            var i = 0
            if (fit.shown[0]) {
                Box(Modifier.width(windowDp[i++]), contentAlignment = Alignment.Center) {
                    if (landscape) CompassUnavailableIcon(colors.onChrome) else BasicText(STRIP_NO_COMPASS_TEXT, Modifier.testTag("frame.strip.heading"), style = labelStyle, maxLines = 1, softWrap = false)
                }
                BasicText("·", style = labelStyle)
            }
            if (fit.shown[1]) {
                Box(Modifier.width(windowDp[i++]), contentAlignment = Alignment.Center) {
                    val text = if (fit.labels && altitudeLabel != null) "$altitudeLabel $altitude" else altitude
                    BasicText(text, Modifier.testTag("frame.strip.altitude"), style = valueStyle, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                }
                BasicText("·", style = labelStyle)
            }
            Box(Modifier.width(windowDp[i]), contentAlignment = Alignment.Center) {
                BasicText(
                    coordinates,
                    Modifier.testTag("frame.strip.position"),
                    style = valueStyle.copy(color = if (dim) colors.onChrome.copy(alpha = 0.5f) else colors.onChrome),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * The strip's arrow slot (Android's north arrow, `AvailabilityMapControlsUi.kt:207`, 18 dp). Android points it up with no
 * heading; the iPhone has no compass at all yet, so an arrow would always point up and read as north. That cannot honestly
 * exist here (the planner, 2026-12-09): the slot shows the crossed-out compass in both orientations until a heading source
 * exists; the compass piece replaces it. Decorative: the heading readout says "Compass unavailable".
 */
@Composable
internal fun StripNeedle(color: Color, describes: Boolean) {
    Canvas(
        Modifier
            .size(STRIP_NEEDLE_SIZE)
            .then(if (describes) Modifier.semantics { contentDescription = STRIP_NO_COMPASS_TEXT } else Modifier)
            .testTag("frame.strip.needle"),
    ) { drawCompassUnavailable(color) }
}

/**
 * Whether the line carries a heading readout. With no heading source (the iPhone today): in portrait Android's words,
 * "Compass unavailable"; in landscape none, the crossed-out compass in the arrow slot saying it once (the planner's call,
 * 2026-12-09, technical: not twice in landscape). The compass piece changes this.
 */
internal fun headingInLine(landscape: Boolean): Boolean = !landscape

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCompassUnavailable(color: Color) {
    val c = Offset(size.width / 2, size.height / 2)
    val r = size.minDimension / 2 - 1.5.dp.toPx()
    drawCircle(color, r, c, style = Stroke(1.6.dp.toPx()))
    drawLine(color, Offset(c.x, c.y - r * 0.6f), Offset(c.x, c.y + r * 0.6f), 1.6.dp.toPx(), StrokeCap.Round)
    drawLine(color, Offset(size.width * 0.1f, size.height * 0.1f), Offset(size.width * 0.9f, size.height * 0.9f), 1.8.dp.toPx(), StrokeCap.Round)
}

/**
 * What the landscape corner strip needs, in px (Android's `rememberLandscapeStripNeed`, `CompassStripMeasurement.kt:131`):
 * the line's padding, the arrow, the three-dot button's square when there is one, and the readouts without labels, each in its
 * widest window, after its separator; the coordinates alone as the least; with no fix, the statement alone.
 */
@Composable
internal fun rememberCornerStripNeed(state: MapScreenState, colors: FrameColors, hasQuickSettings: Boolean): Pair<Int, Int> {
    val labelStyle = readoutStyle(colors)
    val valueStyle = valueStyle(colors)
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val hasFix = state.position.value != null
    val coordinates = positionText(state.position.value)
    val altitude = state.altitudeMeters?.let { altitudeText(it, state.distanceUnit) } ?: STRIP_ALTITUDE_UNAVAILABLE_TEXT
    return remember(hasFix, coordinates, altitude, hasQuickSettings, density) {
        fun w(text: String, style: TextStyle) = measurer.measure(text, style, maxLines = 1, softWrap = false).size.width
        with(density) {
            val chrome = 2 * STRIP_LINE_PADDING.roundToPx() + STRIP_NEEDLE_SIZE.roundToPx() + (if (hasQuickSettings) 36.dp.roundToPx() else 0)
            cornerStripNeedPx(
                chromePx = chrome,
                noFixPx = w(STRIP_NO_FIX_TEXT, labelStyle),
                coordinatesWindowPx = stripCoordinatesWindowPx(w(coordinates, valueStyle)),
                separatorPx = w("·", labelStyle) + 2 * SEPARATOR_GAP.roundToPx(),
                headingPx = READOUT_LINE.roundToPx(),
                // Android's need measures the altitude as drawn (CompassStripMeasurement.kt:150), not its window.
                altitudeWindowPx = w(altitude, valueStyle),
                hasFix = hasFix,
                withHeading = headingInLine(landscape = true),
                // No room for the readout's shift toward the dots: Android measures without it (CompassStripMeasurement.kt:44
                // to :58, "a placement only ... At most it overlaps the button's tap target"). The planner's call to add it
                // (2026-12-10) was withdrawn in favour of Android's.
            )
        }
    }
}

/** Android's crossed-out compass (`Icons.Filled.ExploreOff`, RECORD -735 there), drawn: a compass with a slash through it. */
@Composable
internal fun CompassUnavailableIcon(color: Color) {
    Canvas(Modifier.size(20.dp).semantics { contentDescription = STRIP_NO_COMPASS_TEXT }.testTag("frame.strip.heading")) { drawCompassUnavailable(color) }
}
