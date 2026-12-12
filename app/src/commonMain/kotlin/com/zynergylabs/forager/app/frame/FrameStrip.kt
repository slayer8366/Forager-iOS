package com.zynergylabs.forager.app.frame

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.round

/** Android's lighter pill shade (`MapPillColorLight`, `MapPillColorDark`), the landscape strip's fill (RECORD -946, -951 there). */
internal fun pillShade(colors: FrameColors): Color =
    if (colors.dark) Color(0xFF373737).copy(alpha = CHROME_OVER_MAP_ALPHA) else Color.White.copy(alpha = CHROME_OVER_MAP_ALPHA)

/** The strip's padding around its line, both orientations: Android's line padding, `Spacing.sm`. */
private val STRIP_SIDE_PADDING = STRIP_LINE_PADDING

/**
 * The top strip (Android's `CompactMapTopStrip`, portrait): a full-width card at 0.8 under the status bar, its one readout
 * line inside the safe area ([StripReadoutLine]; the owner: "One line in portrait too, as Android") with the three-dot
 * button at its right end, the evening lines under it, and the top card slot under a 1 dp line.
 */
@Composable
internal fun BoxScope.FrameStrip(
    state: MapScreenState,
    slots: MapFrameSlots,
    colors: FrameColors,
    safeTop: Dp,
    safeLeft: Dp,
    safeRight: Dp,
    /** J's top card as one movable composition (`MapFrame`), so a turn keeps its remembered state. */
    topCard: (@Composable () -> Unit)?,
    onBounds: (Rect) -> Unit,
) {
    val shape = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp)
    val probing = state.readout.probing
    SideEffect { if (probing) state.readout.stripShade = "chrome" }
    Box(
        Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .onGloballyPositioned { onBounds(it.boundsInRoot()) }
            .semantics { isTraversalGroup = true }
            .testTag("frame.strip")
            .clip(shape)
            .background(colors.chrome.copy(alpha = CHROME_OVER_MAP_ALPHA))
            .border(1.dp, colors.hairline, shape)
            .keepsTouches(),
    ) {
        Column(
            Modifier
                .padding(top = safeTop + 6.dp, start = safeLeft + STRIP_SIDE_PADDING, end = safeRight + STRIP_SIDE_PADDING, bottom = 10.dp)
                .semantics { isTraversalGroup = true }
                .testTag("frame.strip.content")
                .fillMaxWidth(),
        ) {
            StripLineAndButton(state, slots, colors, landscape = false)
            slots.eveningLines?.let { lines -> Box(Modifier.padding(top = 2.dp)) { lines() } }
            topCard?.let { card ->
                Box(Modifier.padding(vertical = 6.dp).fillMaxWidth().height(1.dp).background(colors.hairline))
                Box(Modifier.semantics { isTraversalGroup = true }.testTag("frame.topCard")) { card() }
            }
        }
    }
}

/**
 * The line as Android lays it out (`AvailabilityMapControlsUi.kt:178` to `:240`): the north arrow in its fixed slot, the readout
 * taking the rest and centred in it, moved halfway toward the three-dot button's dots when there is one
 * ([STRIP_READOUT_SHIFT_TO_MENU], RECORD -983, -984), and the button at the right end.
 */
@Composable
private fun StripLineAndButton(state: MapScreenState, slots: MapFrameSlots, colors: FrameColors, landscape: Boolean) {
    val sections = slots.quickSettingsSections
    Row(Modifier.fillMaxWidth().heightIn(min = 36.dp), verticalAlignment = Alignment.CenterVertically) {
        // In landscape the slot says "Compass unavailable" for the line, which then has no heading readout.
        StripNeedle(colors.onChrome, describes = !headingInLine(landscape))
        StripReadoutLine(
            state, colors, landscape,
            Modifier.weight(1f).then(if (sections.isNotEmpty()) Modifier.offset(x = STRIP_READOUT_SHIFT_TO_MENU) else Modifier),
        )
        if (sections.isNotEmpty()) QuickSettingsButton(state, sections, colors)
    }
}

/**
 * The landscape corner strip (the owner: "Corner strip, as Android"; RECORD -363: top-right in both rotations; Android's
 * `CompactMapTopStrip` with a rail edge, `CompactMapTopStrip.kt:109`): a card in the top corner beside the rail, inside the
 * controls padding, all its corners rounded (no search bar joins it here), in the pill's lighter shade with the hairline; as
 * wide as its one readout line needs whole ([cornerStripWidthPx], Android's `landscapeStripFit` with the planner's cap), the
 * three-dot button at its right end, the evening lines under the line. The top card is not here: it hangs at the bottom of
 * this strip's column ([FrameLandscapeCard]).
 */
@Composable
internal fun BoxScope.FrameCornerStrip(
    state: MapScreenState,
    slots: MapFrameSlots,
    colors: FrameColors,
    top: Dp,
    end: Dp,
    roomPx: Int,
    lColumnPx: Int,
    gapPx: Int,
    onBounds: (Rect) -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    val density = LocalDensity.current
    val (fullNeed, coordinatesOnly) = rememberCornerStripNeed(state, colors, slots.quickSettingsSections.isNotEmpty())
    val widthPx = cornerStripWidthPx(fullNeed, coordinatesOnly, roomPx, lColumnPx, gapPx)
    val probing = state.readout.probing
    SideEffect { if (probing) state.readout.stripShade = "pill" }
    Box(
        Modifier
            .align(Alignment.TopEnd)
            .padding(top = top, end = end)
            .width(with(density) { widthPx.toDp() })
            .onGloballyPositioned { onBounds(it.boundsInRoot()) }
            .semantics { isTraversalGroup = true }
            .testTag("frame.strip")
            .clip(shape)
            .background(pillShade(colors))
            .border(1.dp, colors.hairline, shape)
            .keepsTouches(),
    ) {
        Column(
            Modifier
                .padding(horizontal = STRIP_SIDE_PADDING, vertical = 6.dp)
                .semantics { isTraversalGroup = true }
                .testTag("frame.strip.content")
                .fillMaxWidth(),
        ) {
            StripLineAndButton(state, slots, colors, landscape = true)
            slots.eveningLines?.let { lines -> Box(Modifier.padding(top = 2.dp)) { lines() } }
        }
    }
}

/**
 * The navigation card in landscape (the owner, Q6: "Bottom of the strip's column, as Android"; Android's
 * `CompactMapLandscapeNavigationCard.kt:93`, RECORD -953): J's top card anchored to the screen's bottom edge, its top two
 * corners rounded and its bottom square on the edge, its content above the home indicator, at the strip's width in the
 * strip's column, map chrome at 0.8 with the hairline (a shade darker than the strip). Its top never reaches above
 * [maxHeight] from the bottom (RECORD -955 C there, [landscapeCardTopLimitPx]).
 */
@Composable
internal fun BoxScope.FrameLandscapeCard(
    card: @Composable () -> Unit,
    colors: FrameColors,
    end: Dp,
    safeBottom: Dp,
    width: Dp,
    maxHeight: Dp,
    onTop: (Float) -> Unit,
) {
    val shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
    Box(
        Modifier
            .align(Alignment.BottomEnd)
            .padding(end = end)
            .width(width)
            .heightIn(max = maxHeight)
            .onGloballyPositioned { onTop(it.boundsInRoot().top) }
            .semantics { isTraversalGroup = true }
            .testTag("frame.topCard")
            .clip(shape)
            .background(colors.chrome.copy(alpha = CHROME_OVER_MAP_ALPHA))
            .border(1.dp, colors.hairline, shape)
            .keepsTouches()
            .padding(start = STRIP_SIDE_PADDING, end = STRIP_SIDE_PADDING, top = 10.dp, bottom = safeBottom + 10.dp),
    ) { card() }
}

/**
 * Android's `cardTopLimitInRootPx` (`CompactMapLandscapeNavigationCard.kt:59`, RECORD -955 C): the highest the landscape card's
 * top may reach, px from the window's top: 12 pt below the dot's centre ([WALKER_DOT_CLEARANCE]) and, where the L shares the
 * card's columns, below Reset north (the L's second row).
 */
fun landscapeCardTopLimitPx(dotCentrePx: Float, clearancePx: Float, lTopPx: Float?, lSharesColumns: Boolean, rowPx: Float): Float {
    val dotBottom = dotCentrePx + clearancePx
    val resetBottom = if (lSharesColumns && lTopPx != null) lTopPx + 2 * rowPx else null
    return maxOf(dotBottom, resetBottom ?: dotBottom)
}

/** Android's clearance below the walker's dot (`WALKER_DOT_CLEARANCE`, 12 dp). */
val WALKER_DOT_CLEARANCE = 12.dp

/**
 * The position as decimal degrees: five places for a fix that may act, three for a coarse one, so the figure claims no
 * more precision than the fix has; Android's no-fix words with none.
 */
internal fun positionText(shown: FramePosition?): String {
    shown ?: return STRIP_NO_FIX_TEXT
    val places = if (shown.look == FramePositionLook.APPROXIMATE) 3 else 5
    return "${decimal(shown.fix.lat, places)}, ${decimal(shown.fix.lng, places)}"
}

internal fun decimal(value: Double, places: Int): String {
    var scale = 1L
    repeat(places) { scale *= 10 }
    val scaled = round(abs(value) * scale).toLong()
    val sign = if (value < 0 && scaled != 0L) "-" else ""
    return "$sign${scaled / scale}.${(scaled % scale).toString().padStart(places, '0')}"
}
