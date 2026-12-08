package com.zynergylabs.forager.app.frame

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.maplibre.compose.camera.CameraUpdate
import org.maplibre.compose.map.MaplibreMap

/** How long locate waits for a first fix before Android's "Couldn't determine your location." */
private const val LOCATE_WAIT_MILLIS = 15_000L

/**
 * The map screen's frame (dispatch 2026-12-05-map-frame-ios; pre-build `docs/audits/2026-12-05-map-frame-ios.md`): the map,
 * the strip, the cluster, the message bar, the tab bar and the sheet host, placed against the safe area, with [slots] for
 * what J and later pieces plug in. [probe] is the UI tests' extra (pre-build section 6); null outside them.
 */
@Composable
fun MapFrame(state: MapScreenState, slots: MapFrameSlots, platform: FramePlatform, probe: (() -> String)? = null) {
    val colors = frameColors()
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val insets = WindowInsets.safeDrawing
    val safeTopPx = insets.getTop(density).toFloat()
    val safeBottomPx = insets.getBottom(density).toFloat()
    val safeTop = with(density) { insets.getTop(density).toDp() }
    val safeBottom = with(density) { insets.getBottom(density).toDp() }
    val safeLeft = with(density) { insets.getLeft(density, direction).toDp() }
    val safeRight = with(density) { insets.getRight(density, direction).toDp() }
    val scope = rememberCoroutineScope()
    val mapState = rememberFrameMapState(state, slots)
    FrameCameraEffects(state, mapState, platform)

    // Locate (Android's onLocateMe and MapControlToasts): ask when not determined, then act on the answer.
    var locatePending by remember { mutableStateOf(false) }
    fun locate() {
        when (platform.locationStatus.value) {
            FrameLocationStatus.NOT_DETERMINED -> {
                locatePending = true
                platform.requestLocation()
            }
            FrameLocationStatus.DENIED, FrameLocationStatus.RESTRICTED -> state.messages.post(FrameMessage(LOCATE_DENIED_TEXT))
            FrameLocationStatus.ALLOWED -> {
                state.isFollowing = true
                if (state.position.value == null) {
                    scope.launch {
                        val found = withTimeoutOrNull(LOCATE_WAIT_MILLIS) { snapshotFlow { state.position.value }.filterNotNull().first() }
                        if (found == null) state.messages.post(FrameMessage(LOCATE_UNAVAILABLE_TEXT))
                    }
                }
            }
        }
    }
    LaunchedEffect(platform) {
        platform.locationStatus.collect { status ->
            if (locatePending && status != FrameLocationStatus.NOT_DETERMINED) {
                locatePending = false
                locate()
            }
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val boxHeightPx = constraints.maxHeight.toFloat()
        val landscape = maxWidth > maxHeight
        var stripBottomPx by remember { mutableFloatStateOf(0f) }
        var tabBarTopPx by remember { mutableFloatStateOf(0f) }
        var clusterTopPx by remember { mutableFloatStateOf(-1f) }
        var clusterBottomPx by remember { mutableFloatStateOf(-1f) }
        val onMaps = state.tab == FrameTab.MAPS
        val tabBarShown = !(onMaps && state.isFullscreen)

        val sheetUp = state.sheet.shown != null
        // While a sheet is up, everything under it is hidden from VoiceOver, so the sheet is all it reaches (the review's S3).
        Box(Modifier.fillMaxSize().then(if (sheetUp) Modifier.clearAndSetSemantics {} else Modifier)) {
            Box(Modifier.fillMaxSize().semantics { contentDescription = "Map" }.testTag("frame.map")) {
                MaplibreMap(modifier = Modifier.fillMaxSize(), state = mapState, overlay = {})
            }
            if (onMaps) {
                FrameStrip(state, slots, colors, safeTop, safeLeft, safeRight) { stripBottomPx = it }
                FrameCluster(
                    state, slots, colors,
                    ClusterInputs(
                        boxHeightPx = boxHeightPx,
                        topLimitPx = maxOf(stripBottomPx, safeTopPx),
                        tabBarTopPx = if (tabBarShown && tabBarTopPx > 0f) tabBarTopPx else null,
                        safeBottomPx = safeBottomPx,
                        safeLeft = safeLeft,
                        safeRight = safeRight,
                        landscape = landscape,
                        islandOnLeft = if (landscape) platform.islandOnLeft() else null,
                        onToggleFullscreen = { state.isFullscreen = !state.isFullscreen },
                        onNorth = { scope.launch { mapState.animateCamera(CameraUpdate(bearing = 0.0)) } },
                        onLocate = { locate() },
                        onBoundsMeasured = if (probe != null) { top, bottom -> clusterTopPx = top; clusterBottomPx = bottom } else { _, _ -> },
                    ),
                )
            } else if (state.tab == FrameTab.TOOLS && slots.toolsPage != null) {
                slots.toolsPage?.invoke()
            } else {
                val aboveTabBar = if (tabBarShown && tabBarTopPx > 0f) with(density) { (boxHeightPx - tabBarTopPx).toDp() } else safeBottom
                val content = if (state.tab == FrameTab.JOURNAL) slots.journal else null
                FramePage(state.tab, colors, safeTop, safeLeft, safeRight, aboveTabBar, content) { bottom ->
                    state.readout.journalContentBottomPx = bottom - with(density) { aboveTabBar.toPx() }
                }
            }
            val messageBottom = if (tabBarShown && tabBarTopPx > 0f) with(density) { (boxHeightPx - tabBarTopPx).toDp() } else safeBottom
            FrameMessageBar(state, colors, messageBottom, safeLeft, safeRight, paused = sheetUp)
            if (tabBarShown) FrameTabBar(state, colors, safeBottom, safeLeft, safeRight) { tabBarTopPx = it }
        }
        // The panel's open flag goes when its last section does (the review's S1), so a later section does not open it.
        QuickSettingsOpenReset(state, slots)
        // The three-dot button's panel (part 2's pre-build 1.2), over the frame and under any sheet.
        if (onMaps) QuickSettingsPanel(state, slots, colors, constraints.maxWidth.toFloat())
        FrameSheetView(state, colors, safeBottom, safeLeft, safeRight, boxHeightPx, safeTopPx)
        if (probe != null) {
            // The layout as Compose placed it, in points: the bounds tests read these. In the planted control's run
            // (47598030443, app-ui) the cluster's handle sat at y 756, its cluster under the tab bar, while the accessibility
            // frames still put the cluster above the tab bar's top.
            val d = density.density
            val tabTop = if (tabBarShown && tabBarTopPx > 0f) tabBarTopPx / d else -1f
            val r = state.readout
            val layout = "clusterTop=${clusterTopPx / d};clusterBottom=${clusterBottomPx / d};stripBottom=${stripBottomPx / d};tabTop=$tabTop" +
                ";sheetTop=${if (state.sheet.shown != null) r.sheetTopPx / d else -1f}" +
                ";quickSettingsWidth=${r.quickSettingsWidthPx / d};quickSettingsHeight=${r.quickSettingsHeightPx / d}" +
                ";quickSettingsHit=${r.quickSettingsHitWidthPx / d};quickSettingsOpen=${if (state.isQuickSettingsOpen) 1 else 0}" +
                ";journalContentBottom=${r.journalContentBottomPx / d}" +
                ";islandOnLeft=${if (landscape) platform.islandOnLeft() else null}"
            FrameProbe(state, mapState, colors, "${maxWidth.value}x${maxHeight.value}/$safeTop/$safeLeft/$safeBottom/$safeRight") { probe() + ";" + layout }
        }
    }
}
