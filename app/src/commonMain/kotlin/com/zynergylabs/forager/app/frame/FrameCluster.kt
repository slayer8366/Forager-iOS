package com.zynergylabs.forager.app.frame

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** Android's sizes (`MapIconBarSizes.kt`, `MapIconBarHandles.kt`, `LandscapeLCluster.kt`). */
private val EDGE_INSET = 8.dp
private val CORNER = MIN_TOUCH / 2
private val ROW_SPACING = 4.dp
private val PILL_GAP = 8.dp
private val HANDLE_TAP_WIDTH = 20.dp
private val HANDLE_MARK_WIDTH = 10.dp
private val HANDLE_MARK_EDGE_PADDING = EDGE_INSET - HANDLE_MARK_WIDTH / 2

/**
 * The minimise handle's height: 48, Android's landscape height, not its portrait 72 (`HANDLE_DEFAULT_TAP_HEIGHT`). With
 * three rows here, not five, a 72 box centred on the bar would reach the outer edges of the first and the third rows, two
 * buttons; at 48 it shares only the middle row's outer 12, as Android's shares its locate row's (its recorded exception).
 */
private val HANDLE_TAP_HEIGHT = MIN_TOUCH

/** What the cluster needs from the frame: where it may go and what its buttons do. */
internal class ClusterInputs(
    val boxHeightPx: Float,
    val topLimitPx: Float,
    /** The tab bar's top, or null with no tab bar (fullscreen). */
    val tabBarTopPx: Float?,
    val safeBottomPx: Float,
    val safeLeft: Dp,
    val safeRight: Dp,
    val landscape: Boolean,
    /**
     * In landscape, whether the Dynamic Island is on the screen's left (null: not known, taken as left). The landscape side is
     * kept as "on the island side" (Android's punch-hole side), so turning from one landscape to the other keeps the cluster
     * on the same edge of the phone.
     */
    val islandOnLeft: Boolean? = null,
    val onToggleFullscreen: () -> Unit,
    val onNorth: () -> Unit,
    val onLocate: () -> Unit,
    /** The container's top and bottom in the window, px, as laid out: what the UI tests' probe reports. */
    val onBoundsMeasured: (top: Float, bottom: Float) -> Unit = { _, _ -> },
)

/**
 * The map's controls (Android's `MapIconCluster` with `MapIconBar`): one container at 0.6 holding the bar and the pill
 * slot at 0.5 each, a hairline, on the right by default; a long press then a drag on a handle moves it up and down within
 * the strip and the tab bar, and past 96 dp sideways to the other side; side and height kept across restarts.
 */
@Composable
internal fun BoxScope.FrameCluster(state: MapScreenState, slots: MapFrameSlots, colors: FrameColors, inputs: ClusterInputs) {
    val density = LocalDensity.current
    val cluster = state.cluster
    val landscape = inputs.landscape
    val placement = cluster.placement(landscape)
    var clusterHeightPx by remember { mutableFloatStateOf(0f) }
    var barCentreShiftPx by remember { mutableFloatStateOf(0f) }
    var horizontalDragPx by remember { mutableFloatStateOf(0f) }

    val bottomLimitPx = clusterBottomLimitPx(inputs.boxHeightPx, inputs.tabBarTopPx, inputs.safeBottomPx)
    val bounds = ClusterBounds(inputs.boxHeightPx, clusterHeightPx, inputs.topLimitPx, bottomLimitPx)
    val userOffsetPx = with(density) { placement.offsetDp.dp.toPx() }
    // Display only: the stored height is kept, so a cluster held up by the tab bar goes back down in fullscreen.
    val shownOffsetPx = if (clusterHeightPx > 0f) clampClusterOffset(userOffsetPx, bounds) else userOffsetPx

    val currentBounds by rememberUpdatedState(bounds)
    val currentShownPx by rememberUpdatedState(shownOffsetPx)
    val currentPlacement by rememberUpdatedState(placement)
    val currentIslandOnLeft by rememberUpdatedState(inputs.islandOnLeft)
    val snapPx = with(density) { CLUSTER_SIDE_SNAP_DP.dp.toPx() }
    val dragModifier = Modifier.pointerInput(landscape) {
        var draggedPx = 0f
        fun finish(commitSide: Boolean) {
            val p = currentPlacement
            val islandLeft = currentIslandOnLeft
            val wasLeft = clusterScreenLeft(landscape, p.onLeft, islandLeft)
            val nowLeft = if (commitSide) clusterOnLeftAfterDrag(wasLeft, horizontalDragPx, snapPx) else wasLeft
            horizontalDragPx = 0f
            cluster.setPlacement(landscape, ClusterPlacement(clusterStoredSide(landscape, nowLeft, islandLeft), draggedPx / density.density), keep = true)
        }
        detectDragGesturesAfterLongPress(
            onDragStart = { draggedPx = currentShownPx },
            onDragEnd = { finish(commitSide = true) },
            onDragCancel = { finish(commitSide = false) },
        ) { change, amount ->
            change.consume()
            horizontalDragPx += amount.x
            draggedPx = clampClusterOffset(draggedPx + amount.y, currentBounds)
            cluster.setPlacement(landscape, currentPlacement.copy(offsetDp = draggedPx / density.density), keep = false)
        }
    }

    val onLeft = clusterScreenLeft(landscape, placement.onLeft, inputs.islandOnLeft)
    val side = if (onLeft) Alignment.CenterStart else Alignment.CenterEnd
    Box(
        Modifier
            .align(side)
            .padding(start = if (onLeft) inputs.safeLeft else 0.dp, end = if (onLeft) 0.dp else inputs.safeRight)
            .offset { IntOffset(horizontalDragPx.roundToInt(), shownOffsetPx.roundToInt()) },
    ) {
        if (!cluster.isMinimised && landscape) {
            LandscapeL(state, slots, colors, inputs, onLeft, density.density,
                onMeasured = { height, top, bottom -> clusterHeightPx = height; inputs.onBoundsMeasured(top, bottom) },
                onBarCentreShift = { barCentreShiftPx = it })
            MinimiseHandle(
                onLeft, colors,
                Modifier.align(side).offset { IntOffset(0, barCentreShiftPx.roundToInt()) }.then(dragModifier),
            ) { cluster.isMinimised = true }
        } else if (!cluster.isMinimised) {
            val shape = RoundedCornerShape(CORNER)
            Box(
                Modifier
                    .padding(EDGE_INSET)
                    .onGloballyPositioned {
                        clusterHeightPx = it.size.height.toFloat()
                        val b = it.boundsInRoot()
                        inputs.onBoundsMeasured(b.top, b.bottom)
                    }
                    .semantics { isTraversalGroup = true }
                    .testTag("frame.cluster")
                    // Not clipped: a clip would take the touches at a button's rounded-off corners from it, and every row
                    // takes touches across its whole 48 square (Android's ruling (d) for its landscape bar, applied here).
                    .background(colors.chrome.copy(alpha = CLUSTER_CONTAINER_ALPHA), shape)
                    .border(1.dp, colors.hairline, shape)
                    .keepsTouches(),
            ) {
                Column(
                    horizontalAlignment = if (onLeft) Alignment.Start else Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(PILL_GAP),
                ) {
                    Column(
                        Modifier
                            .onGloballyPositioned {
                                val rootHeight = clusterHeightPx + 2 * EDGE_INSET.value * density.density
                                val centre = EDGE_INSET.value * density.density + it.positionInParent().y + it.size.height / 2f
                                barCentreShiftPx = centre - rootHeight / 2f
                            }
                            .background(colors.chrome.copy(alpha = CLUSTER_CHILD_ALPHA), shape)
                            .padding(vertical = ROW_SPACING),
                        verticalArrangement = Arrangement.spacedBy(ROW_SPACING),
                    ) {
                        ClusterRows(state, colors, inputs)
                    }
                    slots.clusterPill?.let { pill ->
                        Box(Modifier.semantics { isTraversalGroup = true }.testTag("frame.cluster.pill")) { pill(onLeft) }
                    }
                }
            }
            MinimiseHandle(
                onLeft, colors,
                Modifier.align(side).offset { IntOffset(0, barCentreShiftPx.roundToInt()) }.then(dragModifier),
            ) { cluster.isMinimised = true }
        } else {
            RestoreHandle(
                onLeft, colors,
                Modifier.align(side).offset { IntOffset(0, barCentreShiftPx.roundToInt()) }.then(dragModifier),
            ) { cluster.isMinimised = false }
        }
    }
}

/** The bar's three rows, Android's words (`MapIconBar.kt`). */
@Composable
private fun ClusterRows(state: MapScreenState, colors: FrameColors, inputs: ClusterInputs) {
    val full = state.isFullscreen
    ClusterButton(
        "frame.cluster.fullscreen", if (full) "Exit fullscreen" else "Fullscreen",
        if (full) FrameIcon.FULLSCREEN_EXIT else FrameIcon.FULLSCREEN, colors, inputs.onToggleFullscreen,
    )
    ClusterButton("frame.cluster.north", "Reset orientation to north", FrameIcon.NORTH, colors, inputs.onNorth)
    ClusterButton("frame.cluster.locate", "Center on my location", FrameIcon.LOCATE, colors, inputs.onLocate)
}

/**
 * The landscape L (part 2's pre-build 2; Android's `LandscapeLCluster`): the bar on top, its rows 48 apart with no spacing,
 * one layer at the standing 0.8 with the hairline, each row taking touches across its 48 square; an 8 pt gap; the pill
 * turned sideways under it ([MapFrameSlots.landscapeClusterPill]), its outer end flush with the bar's outer edge. Nothing
 * is drawn around the two shapes and nothing takes touches between them: the gap and the room beside the bar are the map's.
 */
@Composable
private fun LandscapeL(
    state: MapScreenState,
    slots: MapFrameSlots,
    colors: FrameColors,
    inputs: ClusterInputs,
    onLeft: Boolean,
    density: Float,
    onMeasured: (height: Float, top: Float, bottom: Float) -> Unit,
    onBarCentreShift: (Float) -> Unit,
) {
    val shape = RoundedCornerShape(CORNER)
    var heightPx by remember { mutableFloatStateOf(0f) }
    Column(
        Modifier
            .padding(EDGE_INSET)
            .onGloballyPositioned {
                heightPx = it.size.height.toFloat()
                val b = it.boundsInRoot()
                onMeasured(heightPx, b.top, b.bottom)
            }
            .semantics { isTraversalGroup = true }
            .testTag("frame.cluster"),
        horizontalAlignment = if (onLeft) Alignment.Start else Alignment.End,
        verticalArrangement = Arrangement.spacedBy(PILL_GAP),
    ) {
        Column(
            Modifier
                .onGloballyPositioned {
                    val rootHeight = heightPx + 2 * EDGE_INSET.value * density
                    val centre = EDGE_INSET.value * density + it.positionInParent().y + it.size.height / 2f
                    onBarCentreShift(centre - rootHeight / 2f)
                }
                .background(colors.chrome.copy(alpha = CHROME_OVER_MAP_ALPHA), shape)
                .border(1.dp, colors.hairline, shape)
                .keepsTouches(),
        ) { ClusterRows(state, colors, inputs) }
        slots.landscapeClusterPill?.let { pill ->
            Box(Modifier.semantics { isTraversalGroup = true }.testTag("frame.cluster.pill")) { pill(onLeft) }
        }
    }
}

/** Which screen side the cluster is on, from its stored side: in landscape the stored side is "on the island side". */
internal fun clusterScreenLeft(landscape: Boolean, storedOnLeft: Boolean, islandOnLeft: Boolean?): Boolean =
    storedOnLeft // PLANTED CONTROL 2 (app-frame-part2-plant only): the side kept as screen-left, the island ignored.

/** The side to store for a cluster on the screen's left ([screenLeft]): the inverse of [clusterScreenLeft]. */
internal fun clusterStoredSide(landscape: Boolean, screenLeft: Boolean, islandOnLeft: Boolean?): Boolean =
    screenLeft // PLANTED CONTROL 2 (app-frame-part2-plant only).

@Composable
private fun ClusterButton(tag: String, label: String, icon: FrameIcon, colors: FrameColors, onClick: () -> Unit) {
    Box(
        Modifier
            .size(MIN_TOUCH)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label }
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) { FrameIconGlyph(icon, colors.onChrome) }
}

/** Android's minimise handle: a narrow tap box on the bar's outer edge at its mid-height, its mark straddling that edge. */
@Composable
private fun MinimiseHandle(onLeft: Boolean, colors: FrameColors, modifier: Modifier, onMinimise: () -> Unit) {
    val shape = if (onLeft) RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp) else RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp)
    Box(
        modifier
            .size(width = HANDLE_TAP_WIDTH, height = HANDLE_TAP_HEIGHT)
            .clickable(role = Role.Button, onClick = onMinimise)
            .semantics { contentDescription = "Hide map controls" }
            .testTag("frame.cluster.minimise"),
    ) {
        Box(
            Modifier
                .align(if (onLeft) Alignment.CenterStart else Alignment.CenterEnd)
                .padding(start = if (onLeft) HANDLE_MARK_EDGE_PADDING else 0.dp, end = if (onLeft) 0.dp else HANDLE_MARK_EDGE_PADDING)
                .height(HANDLE_TAP_HEIGHT - 24.dp)
                .width(HANDLE_MARK_WIDTH)
                .clip(shape)
                .background(colors.chrome.copy(alpha = CHROME_OVER_MAP_ALPHA))
                .border(1.dp, colors.hairline, shape),
        )
    }
}

/** Android's restore handle: a 48 dp tap box at the screen's edge, its outline peeking where the bar's edge was. */
@Composable
private fun RestoreHandle(onLeft: Boolean, colors: FrameColors, modifier: Modifier, onRestore: () -> Unit) {
    val shape = if (onLeft) RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp) else RoundedCornerShape(topStart = 3.dp, bottomStart = 3.dp)
    Box(
        modifier
            .size(MIN_TOUCH)
            .clickable(role = Role.Button, onClick = onRestore)
            .semantics { contentDescription = "Show map controls" }
            .testTag("frame.cluster.restore"),
    ) {
        Box(
            Modifier
                .align(if (onLeft) Alignment.CenterStart else Alignment.CenterEnd)
                .padding(start = if (onLeft) HANDLE_MARK_EDGE_PADDING else 0.dp, end = if (onLeft) 0.dp else HANDLE_MARK_EDGE_PADDING)
                .padding(vertical = 12.dp)
                .height(MIN_TOUCH - 24.dp)
                .width(HANDLE_MARK_WIDTH)
                .clip(shape)
                .background(colors.chrome.copy(alpha = CHROME_OVER_MAP_ALPHA))
                .border(1.5.dp, colors.onChrome.copy(alpha = 0.7f), shape),
        )
    }
}
