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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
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
    /** The highest the cluster's top may go: on the left, and in portrait on either side. */
    val topLimitPx: Float,
    /** On the right in landscape, where the corner strip is: the strip's bottom (the planner's Q3: on the left, the safe top). */
    val rightTopLimitPx: Float = topLimitPx,
    /** On the right in landscape with the navigation card at the bottom of the strip's column: the card's top. */
    val rightBottomLimitPx: Float? = null,
    /** The tab bar's top, or null with no tab bar (fullscreen, and landscape, where the rail is). */
    val tabBarTopPx: Float?,
    val safeBottomPx: Float,
    val safeLeft: Dp,
    /** The right inset, with the rail's width in landscape. */
    val safeRight: Dp,
    val landscape: Boolean,
    val onToggleFullscreen: () -> Unit,
    val onNorth: () -> Unit,
    val onLocate: () -> Unit,
    /** The container's bounds in the window, px, as laid out: the landscape card's limit and the UI tests' probe read them. */
    val onBoundsMeasured: (Rect) -> Unit = {},
    /**
     * Android's RECORD -955 (`AvailabilityMapIconCluster.kt:416`, `MapIconClusterState.kt:72`): in landscape while navigating
     * the cluster is fixed to the screen's left; a drag does not move it across and writes no side, so the saved side returns
     * when either condition ends.
     */
    val fixedLeft: Boolean = false,
    /** P6b: the Layers row (Android's 4th row, `MapIconBar.kt:202-210`), or null when it is not shown (the placeholder base). */
    val layers: ClusterLayers? = null,
    /** Step 6 (F-W 1): the "+" row, the bar's last ([MapFrameSlots.clusterAdd]), or null: no row. */
    val add: FrameClusterAdd? = null,
    /** Where the "+" row was laid out (window px); [Rect.Zero] once it is gone. */
    val onAddBoundsMeasured: (Rect) -> Unit = {},
    /** The bar's own height as laid out (px; its rows, not the pill): the UI tests' probe reads it. */
    val onBarMeasured: (Float) -> Unit = {},
)

/** P6b: the Layers row's VoiceOver label ([layersButtonDescription]), its tap, and where it was laid out (window px). */
internal class ClusterLayers(val label: String, val onClick: () -> Unit, val onBoundsMeasured: (Rect) -> Unit)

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

    val onLeft = inputs.fixedLeft || clusterScreenLeft(placement.onLeft)
    val currentFixedLeft by rememberUpdatedState(inputs.fixedLeft)
    val baseBottomLimitPx = clusterBottomLimitPx(inputs.boxHeightPx, inputs.tabBarTopPx, inputs.safeBottomPx)
    val onRightInLandscape = landscape && !onLeft
    val bottomLimitPx = if (onRightInLandscape && inputs.rightBottomLimitPx != null) minOf(baseBottomLimitPx, inputs.rightBottomLimitPx) else baseBottomLimitPx
    val topLimitPx = if (onRightInLandscape) inputs.rightTopLimitPx else inputs.topLimitPx
    val bounds = ClusterBounds(inputs.boxHeightPx, clusterHeightPx, topLimitPx, bottomLimitPx)
    val userOffsetPx = with(density) { placement.offsetDp.dp.toPx() }
    // Display only: the stored height is kept, so a cluster held up by the tab bar goes back down in fullscreen.
    val shownOffsetPx = if (clusterHeightPx > 0f) clampClusterOffset(userOffsetPx, bounds) else userOffsetPx

    val currentBounds by rememberUpdatedState(bounds)
    val currentShownPx by rememberUpdatedState(shownOffsetPx)
    val currentPlacement by rememberUpdatedState(placement)
    val snapPx = with(density) { CLUSTER_SIDE_SNAP_DP.dp.toPx() }
    val dragModifier = Modifier.pointerInput(landscape) {
        var draggedPx = 0f
        fun finish(commitSide: Boolean) {
            val p = currentPlacement
            val wasLeft = clusterScreenLeft(p.onLeft)
            // Fixed left (RECORD -955): the drag keeps its height only; the saved side is not written.
            val nowLeft = if (commitSide && !currentFixedLeft) clusterOnLeftAfterDrag(wasLeft, horizontalDragPx, snapPx) else wasLeft
            horizontalDragPx = 0f
            cluster.setPlacement(landscape, ClusterPlacement(nowLeft, draggedPx / density.density), keep = true)
        }
        detectDragGesturesAfterLongPress(
            onDragStart = { draggedPx = currentShownPx },
            onDragEnd = { finish(commitSide = true) },
            onDragCancel = { finish(commitSide = false) },
        ) { change, amount ->
            change.consume()
            if (!currentFixedLeft) horizontalDragPx += amount.x
            draggedPx = clampClusterOffset(draggedPx + amount.y, currentBounds)
            cluster.setPlacement(landscape, currentPlacement.copy(offsetDp = draggedPx / density.density), keep = false)
        }
    }

    val side = if (onLeft) Alignment.CenterStart else Alignment.CenterEnd
    Box(
        Modifier
            .align(side)
            .padding(start = if (onLeft) inputs.safeLeft else 0.dp, end = if (onLeft) 0.dp else inputs.safeRight)
            .offset { IntOffset(horizontalDragPx.roundToInt(), shownOffsetPx.roundToInt()) },
    ) {
        if (!cluster.isMinimised && landscape) {
            LandscapeL(state, slots, colors, inputs, onLeft, density.density,
                onMeasured = { height, bounds -> clusterHeightPx = height; inputs.onBoundsMeasured(bounds) },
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
                        inputs.onBoundsMeasured(b)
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
                                inputs.onBarMeasured(it.size.height.toFloat())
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

/**
 * The bar's rows, Android's words (`MapIconBar.kt`): three, Layers fourth once the map types are on (P6b), and the "+" last
 * while installed (step 6).
 */
@Composable
private fun ClusterRows(state: MapScreenState, colors: FrameColors, inputs: ClusterInputs) {
    val full = state.isFullscreen
    ClusterButton(
        "frame.cluster.fullscreen", if (full) "Exit fullscreen" else "Fullscreen",
        if (full) FrameIcon.FULLSCREEN_EXIT else FrameIcon.FULLSCREEN, colors, inputs.onToggleFullscreen,
    )
    ClusterButton("frame.cluster.north", "Reset orientation to north", FrameIcon.NORTH, colors, inputs.onNorth)
    ClusterButton("frame.cluster.locate", "Center on my location", FrameIcon.LOCATE, colors, inputs.onLocate)
    // P6b: Layers, Android's row after locate; shown only once the server's styles are on (the owner's "Wait with Trail").
    inputs.layers?.let { layers ->
        ClusterButton(
            "frame.cluster.layers", layers.label, FrameIcon.LAYERS, colors, layers.onClick,
            Modifier.onGloballyPositioned { layers.onBoundsMeasured(it.boundsInRoot()) },
        )
    }
    inputs.add?.let { ClusterAddButton(it, colors, inputs.onAddBoundsMeasured) }
}

/** Android's add accent (`MapIconBarAccent.ADD_LIGHT`, `ADD_DARK`): Lichen with ForestDeep by day, ForestGreen with NearWhite at night. */
private val ADD_FILL_LIGHT = Color(0xFFA8CBA0)
private val ADD_ON_FILL_LIGHT = Color(0xFF16301D)
private val ADD_FILL_DARK = Color(0xFF2E5339)
private val ADD_ON_FILL_DARK = Color(0xFFFAF8F3)

/** Android's filled badge on a bar row (`MAP_ICON_BAR_FILL_DIAMETER`). */
private val ADD_FILL_DIAMETER = 36.dp

/**
 * The "+" row (Android's `MapBarIconButton(filled = true)` with the add accent): a 48 square taking touches across it, the
 * 36 badge in the accent at its centre. Its bounds go back to the frame while it is drawn, and [Rect.Zero] when it goes.
 */
@Composable
private fun ClusterAddButton(add: FrameClusterAdd, colors: FrameColors, onBounds: (Rect) -> Unit) {
    val currentOnBounds by rememberUpdatedState(onBounds)
    DisposableEffect(Unit) { onDispose { currentOnBounds(Rect.Zero) } }
    Box(
        Modifier
            .size(MIN_TOUCH)
            .onGloballyPositioned { currentOnBounds(it.boundsInRoot()) }
            .clickable(role = Role.Button) { add.onClick() }
            .semantics { contentDescription = add.label() }
            .testTag("frame.cluster.add"),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(ADD_FILL_DIAMETER).background(if (colors.dark) ADD_FILL_DARK else ADD_FILL_LIGHT, CircleShape),
            contentAlignment = Alignment.Center,
        ) { FrameIconGlyph(FrameIcon.ADD, if (colors.dark) ADD_ON_FILL_DARK else ADD_ON_FILL_LIGHT) }
    }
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
    onMeasured: (height: Float, bounds: Rect) -> Unit,
    onBarCentreShift: (Float) -> Unit,
) {
    val shape = RoundedCornerShape(CORNER)
    var heightPx by remember { mutableFloatStateOf(0f) }
    Column(
        Modifier
            .padding(EDGE_INSET)
            .onGloballyPositioned {
                heightPx = it.size.height.toFloat()
                onMeasured(heightPx, it.boundsInRoot())
            }
            .semantics { isTraversalGroup = true }
            .testTag("frame.cluster"),
        horizontalAlignment = if (onLeft) Alignment.Start else Alignment.End,
        verticalArrangement = Arrangement.spacedBy(PILL_GAP),
    ) {
        Column(
            Modifier
                .onGloballyPositioned {
                    inputs.onBarMeasured(it.size.height.toFloat())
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

/**
 * Which screen side the cluster is on, from its stored side: the screen's own, in both orientations (RECORD -363, the owner:
 * "As Android today: same in both rotations"; part 2's "on the island side" rule is gone), so the two landscapes look alike.
 */
internal fun clusterScreenLeft(storedOnLeft: Boolean): Boolean = storedOnLeft

@Composable
private fun ClusterButton(tag: String, label: String, icon: FrameIcon, colors: FrameColors, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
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
