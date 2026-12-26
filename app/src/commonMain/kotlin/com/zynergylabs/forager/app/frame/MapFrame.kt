package com.zynergylabs.forager.app.frame

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.dp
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
import androidx.compose.runtime.collectAsState
import com.zynergylabs.forager.app.map.MapRequestGuard
import org.maplibre.compose.map.CameraConstraints
import org.maplibre.compose.map.MaplibreMap

/** Android's controls padding margin: what keeps the strip, the L and the card off the safe area's edges. */
internal val CONTROLS_MARGIN = 8.dp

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
    val composeSafeTopPx = insets.getTop(density).toFloat()
    val safeBottomPx = insets.getBottom(density).toFloat()
    val composeSafeTop = with(density) { insets.getTop(density).toDp() }
    val safeBottom = with(density) { insets.getBottom(density).toDp() }
    val safeLeft = with(density) { insets.getLeft(density, direction).toDp() }
    val safeRight = with(density) { insets.getRight(density, direction).toDp() }
    val scope = rememberCoroutineScope()
    // P6b: the chosen, shown and drawn map types; the drawn one is the map's base style.
    val types = rememberFrameMapTypes(slots)
    val mapState = rememberFrameMapState(state, slots, types)
    FrameCameraEffects(state, mapState, platform)
    FrameMapTypeEffects(mapState, slots, types)
    val layersShown = layersRowShown(slots.baseStyleFromServer, slots.mapTypeChoice != null)
    // P6c: the switch's state, for the probe.
    val noSignal by slots.noSignal.collectAsState()
    val hasArea by slots.hasDownloadedArea.collectAsState()
    val fakeSignal = slots.fakeSignal?.collectAsState()?.value
    var mapTypePanelOpen by remember { mutableStateOf(false) }
    var layersRowBounds by remember { mutableStateOf(Rect.Zero) }
    // P6b, the guard: the outside hosts this process's map was refused, for the probe (always 0 outside its control).
    val outsideHostsRefused by MapRequestGuard.process.refusedHosts.collectAsState()
    // P6b's User-Agent diagnosis for the probe (counts only while a test launch turned it on).
    val agentDiag by com.zynergylabs.forager.app.map.MapAgentDiag.text.collectAsState()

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
                state.requestLocate()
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

    // The UI tests' record of what touches reached Compose (FrameTouchLog); none outside them.
    val touchLog = remember(probe != null) { if (probe != null) FrameTouchLog() else null }
    // The probe's readings are made only under the UI tests (the review's S4).
    val sheetTouchLog = remember(probe != null) { if (probe != null) mutableStateOf("none") else null }
    SideEffect {
        state.distanceUnit = platform.distanceUnit
        state.readout.probing = probe != null
        state.readout.sheetTouchLog = sheetTouchLog
    }
    BoxWithConstraints(Modifier.fillMaxSize().then(touchLog?.modifier(density.density) ?: Modifier)) {
        val boxHeightPx = constraints.maxHeight.toFloat()
        val landscape = maxWidth > maxHeight
        val windowWidth = maxWidth
        // The safe top: in landscape UIKit's, where Compose's insets keep 18 pt that iPhone does not use (no status bar);
        // never more than Compose's. Android's controls sit "below the status bar only" (CompactMapTopStrip.kt:108).
        // Read again whenever Compose's insets or the size change (a turn): Compose takes its insets from UIKit's on the same
        // change, so UIKit's are current then (the review's S5).
        val uikitTop = remember(landscape, composeSafeTop, maxWidth, maxHeight) { if (landscape) platform.safeTopPt()?.dp else null }
        val safeTop = if (uikitTop != null && uikitTop < composeSafeTop) uikitTop else composeSafeTop
        val safeTopPx = with(density) { safeTop.toPx() }
        var stripBounds by remember { mutableStateOf(Rect.Zero) }
        var cardTopPx by remember { mutableFloatStateOf(-1f) }
        var tabBarTopPx by remember { mutableFloatStateOf(0f) }
        var clusterBounds by remember { mutableStateOf(Rect.Zero) }
        // Step 6 (F-W): the "+" row's bounds and the bar's height, for the overlay's scope and the probe.
        var addRowBounds by remember { mutableStateOf(Rect.Zero) }
        var barHeightPx by remember { mutableFloatStateOf(0f) }
        val clusterTopPx = if (clusterBounds == Rect.Zero) -1f else clusterBounds.top
        val clusterBottomPx = if (clusterBounds == Rect.Zero) -1f else clusterBounds.bottom
        // J's card as one movable composition: the portrait strip and the landscape card place the same one, so a turn keeps
        // what it remembers (the review). J sets the slot only while navigating, so it is also "navigating" here.
        val slotCard = slots.topCard
        val topCard = remember(slotCard) { slotCard?.let { c -> movableContentOf { c() } } }
        val navigating = slotCard != null
        val onMaps = state.tab == FrameTab.MAPS
        // Android hides its bar and its rail alike in fullscreen on the map.
        val navigationShown = !(onMaps && state.isFullscreen)
        // Landscape (RECORD -362, -363): the rail on the screen's right in both rotations, no tab bar.
        val railShown = landscape && navigationShown
        val tabBarShown = !landscape && navigationShown
        // What the controls keep clear of on the right: the side inset and, with the rail, its width.
        val controlsRight = safeRight + if (railShown) RAIL_WIDTH else 0.dp
        val tabBarTop = if (tabBarShown && tabBarTopPx > 0f) tabBarTopPx else null
        val aboveBottomBar = if (tabBarTop != null) with(density) { (boxHeightPx - tabBarTop).toDp() } else safeBottom
        LaunchedEffect(landscape) { if (!landscape) cardTopPx = -1f }

        val sheetUp = state.sheet.shown != null
        // While a sheet is up, everything under it is hidden from VoiceOver, so the sheet is all it reaches (the review's S3).
        Box(Modifier.fillMaxSize().then(if (sheetUp) Modifier.clearAndSetSemantics {} else Modifier)) {
            Box(Modifier.fillMaxSize().semantics { contentDescription = "Map" }.testTag("frame.map")) {
                // P6b: each map type's zoom limit (Android's `operatingMaxZoom`), with the server's styles only.
                val mapConstraints = if (slots.baseStyleFromServer) CameraConstraints { maxZoom = types.drawn.maxZoom.toDouble() } else CameraConstraints.Standard
                // Step 6 (F-W 3): empty taps reach the slots' listeners; with none, the map's interactions are Standard, as before.
                val listening = slots.hasMapTapListeners
                val interactions = remember(slots, listening) { frameMapInteractions(slots, listening) }
                MaplibreMap(modifier = Modifier.fillMaxSize(), state = mapState, cameraConstraints = mapConstraints, interactions = interactions, overlay = {})
                // P6a: the credit, bottom-start above the tab bar, on the Maps tab, for what the map draws.
                if (onMaps) {
                    // P6b: for the type drawn (the stand-in and the downloads included), kept shown while Street's tiles are drawn.
                    FrameCredit(
                        mapCreditFor(slots.baseStyleFromServer, types.drawn),
                        neverFades = mapCreditNeverFades(slots.baseStyleFromServer, types.drawn),
                        mapState = mapState,
                        modifier = Modifier.align(Alignment.BottomStart).padding(start = safeLeft + 8.dp, bottom = aboveBottomBar + 8.dp),
                        lines = mapCreditLines(types.drawn),
                        trace = state.readout.creditTrace.takeIf { state.readout.probing },
                    )
                }
            }
            // Step 6 (F-W 2): the overlay's slot, over the map and under every piece of chrome drawn after it.
            if (onMaps) {
                FrameMapOverlayHost(
                    slots,
                    FrameMapOverlayScopeImpl(
                        mapState, density,
                        safeArea = FrameInsets(safeTop, safeLeft, safeBottom, safeRight),
                        clearArea = FrameInsets(safeTop, safeLeft, aboveBottomBar, controlsRight),
                        landscape = landscape,
                        strip = { stripBounds }, cluster = { clusterBounds }, addRow = { addRowBounds },
                    ),
                )
            }
            if (onMaps) {
                val stripMargin = CONTROLS_MARGIN
                if (landscape) {
                    val roomPx = with(density) { (windowWidth - safeLeft - controlsRight - stripMargin).roundToPx() }
                    val lColumnPx = with(density) { (CONTROLS_MARGIN + MIN_TOUCH).roundToPx() }
                    val gapPx = with(density) { CONTROLS_MARGIN.roundToPx() }
                    FrameCornerStrip(state, slots, colors, safeTop + stripMargin, controlsRight + stripMargin, roomPx, lColumnPx, gapPx) { stripBounds = it }
                    val stripWidth = with(density) { stripBounds.width.toDp() }
                    // Placed even before the strip is measured (0 wide for that frame), so J's card is never out of the
                    // composition for a frame and its remembered state is kept (the review's S6).
                    if (topCard != null) {
                        // RECORD -955 C: below the dot (the window's centre with no dot) and, sharing the L's columns, below Reset north.
                        val dotPx = state.position.value?.let { p -> mapState.cameraPosition.let { mapState.screenLocationFromPosition(p.mapPosition())?.y?.let { y -> with(density) { y.toPx() } } } } ?: (boxHeightPx / 2f)
                        val sharesColumns = clusterBounds != Rect.Zero && clusterBounds.left < stripBounds.right && stripBounds.left < clusterBounds.right
                        val limitPx = landscapeCardTopLimitPx(dotPx, with(density) { WALKER_DOT_CLEARANCE.toPx() }, clusterBounds.top.takeIf { clusterBounds != Rect.Zero }, sharesColumns, with(density) { MIN_TOUCH.toPx() })
                        val maxHeight = with(density) { (boxHeightPx - limitPx).coerceAtLeast(0f).toDp() }
                        FrameLandscapeCard(topCard, colors, controlsRight + stripMargin, safeBottom, stripWidth, maxHeight) { cardTopPx = it }
                    }
                } else {
                    FrameStrip(state, slots, colors, safeTop, safeLeft, safeRight, topCard) { stripBounds = it }
                }
                val safeTopMarginPx = safeTopPx + with(density) { CONTROLS_MARGIN.toPx() }
                FrameCluster(
                    state, slots, colors,
                    ClusterInputs(
                        boxHeightPx = boxHeightPx,
                        // The planner's Q3: on the left in landscape, with no strip above, the safe top and the usual margin.
                        topLimitPx = if (landscape) safeTopMarginPx else maxOf(stripBounds.bottom, safeTopPx),
                        rightTopLimitPx = maxOf(stripBounds.bottom, safeTopPx),
                        rightBottomLimitPx = if (landscape && navigating && cardTopPx > 0f) cardTopPx else null,
                        tabBarTopPx = tabBarTop,
                        safeBottomPx = safeBottomPx,
                        safeLeft = safeLeft,
                        safeRight = controlsRight,
                        landscape = landscape,
                        onToggleFullscreen = { state.isFullscreen = !state.isFullscreen },
                        onNorth = { scope.launch { mapState.animateCamera(CameraUpdate(bearing = 0.0)) } },
                        onLocate = { locate() },
                        onBoundsMeasured = { clusterBounds = it },
                        fixedLeft = landscape && navigating,
                        layers = if (layersShown) {
                            ClusterLayers(layersButtonDescription(types.chosen), { mapTypePanelOpen = true }) { layersRowBounds = it }
                        } else {
                            null
                        },
                        add = slots.clusterAdd,
                        onAddBoundsMeasured = { addRowBounds = it },
                        onBarMeasured = { barHeightPx = it },
                    ),
                )
            } else if (state.tab == FrameTab.TOOLS && slots.toolsPage != null) {
                // The page under the rail is the page's colour; its own content is kept clear of the rail.
                Box(Modifier.fillMaxSize().background(colors.page).padding(end = if (railShown) RAIL_WIDTH else 0.dp)) {
                    slots.toolsPage?.invoke()
                }
            } else {
                val content = if (state.tab == FrameTab.JOURNAL) slots.journal else null
                FramePage(state.tab, colors, safeTop, safeLeft, controlsRight, aboveBottomBar, content) { bottom ->
                    state.readout.journalContentBottomPx = bottom - with(density) { aboveBottomBar.toPx() }
                }
            }
            // Android's message bar takes the controls padding in landscape (`ScaffoldSnackbarHost.kt:81`): clear of the rail.
            FrameMessageBar(state, colors, aboveBottomBar, safeLeft, controlsRight, paused = sheetUp)
            if (tabBarShown) FrameTabBar(state, colors, safeBottom, safeLeft, safeRight) { tabBarTopPx = it }
            if (railShown) FrameRail(state, colors, safeTop, safeBottom, safeRight)
        }
        // The panel's open flag goes when its last section does (the review's S1), so a later section does not open it.
        QuickSettingsOpenReset(state, slots)
        // The three-dot button's panel (part 2's pre-build 1.2), over the frame and under any sheet.
        if (onMaps) QuickSettingsPanel(state, slots, colors, constraints.maxWidth.toFloat())
        // P6b: the map type panel the Layers row opens, over the frame and under any sheet; closed off the map or without the row.
        LaunchedEffect(onMaps, layersShown) { if (!onMaps || !layersShown) mapTypePanelOpen = false }
        val choice = slots.mapTypeChoice
        if (onMaps && layersShown && choice != null) {
            MapTypePanel(
                open = mapTypePanelOpen,
                types = types,
                colors = colors,
                rowBounds = layersRowBounds,
                onLeft = layersRowBounds.center.x < constraints.maxWidth / 2f,
                reduceMotion = slots.reduceMotion(),
                onChoose = { choice.choose(it) },
                onDismiss = { mapTypePanelOpen = false },
            )
        }
        // The sheet is at most 640 wide and centred, so its content keeps only the part of a side inset the sheet reaches.
        val sheetSideGap = ((windowWidth - 640.dp) / 2).coerceAtLeast(0.dp)
        FrameSheetView(state, colors, safeBottom, (safeLeft - sheetSideGap).coerceAtLeast(0.dp), (safeRight - sheetSideGap).coerceAtLeast(0.dp), boxHeightPx, safeTopPx)
        if (probe != null) {
            // The layout as Compose placed it, in points: the bounds tests read these. In the planted control's run
            // (47598030443, app-ui) the cluster's handle sat at y 756, its cluster under the tab bar, while the accessibility
            // frames still put the cluster above the tab bar's top.
            val d = density.density
            val tabTop = tabBarTop?.let { it / d } ?: -1f
            val r = state.readout
            val layout = "clusterTop=${clusterTopPx / d};clusterBottom=${clusterBottomPx / d};stripBottom=${stripBounds.bottom / d};tabTop=$tabTop" +
                ";sheetTop=${if (state.sheet.shown != null) r.sheetTopPx / d else -1f}" +
                ";quickSettingsWidth=${r.quickSettingsWidthPx / d};quickSettingsHeight=${r.quickSettingsHeightPx / d}" +
                ";quickSettingsHit=${r.quickSettingsHitWidthPx / d};quickSettingsOpen=${if (state.isQuickSettingsOpen) 1 else 0}" +
                ";journalContentBottom=${r.journalContentBottomPx / d}" +
                ";islandOnLeft=${if (landscape) platform.islandOnLeft() else null};stripShade=${r.stripShade}" +
                ";message=${state.messages.current?.message?.text?.replace(';', ',')?.replace('=', '-') ?: "none"}" +
                ";dismissTaps=${r.messageDismissTaps};stripFit=${r.stripFit};sheetRest=${state.sheet.rest}" +
                ";baseStyle=${if (slots.baseStyleFromServer) "server" else "local"};layersRow=${if (layersShown) 1 else 0}" +
                ";mapChosen=${types.chosen};mapShown=${types.shown};mapDrawn=${types.drawn};trailFellBack=${if (types.trailFellBack) 1 else 0}" +
                ";mapStandsAside=${if (types.chosenStandsAside) 1 else 0};mapTypePanel=${if (mapTypePanelOpen) 1 else 0}" +
                ";mapMaxZoom=${if (slots.baseStyleFromServer) types.drawn.maxZoom else -1}" +
                ";mapTypeLog=${slots.mapTypeLog.replace(';', ',').replace('=', '-')}" +
                ";noSignal=${if (noSignal) 1 else 0};hasArea=${if (hasArea) 1 else 0}" +
                ";noSignalLog=${slots.noSignalLog.replace(';', ',').replace('=', '-')}" +
                ";drawsFromDownloads=${if (types.fromDownloads) 1 else 0};signal=${fakeSignal?.let { if (it) 1 else 0 } ?: "real"}" +
                ";outsideHostsRefused=${outsideHostsRefused.size};$agentDiag" +
                ";clusterAdd=${if (addRowBounds == Rect.Zero) "none" else with(addRowBounds) { "${left / d},${top / d},${right / d},${bottom / d}" }}" +
                ";barHeight=${barHeightPx / d}" +
                ";touches=${touchLog?.text() ?: "none"}:uikit=${r.uikitTouches.ifEmpty { "none" }};sheetTouch=${sheetTouchLog?.value ?: "none"}"
            // Step 6 (F-W 4): the pieces' own keyed fields after the frame's.
            FrameProbe(state, mapState, colors, "${maxWidth.value}x${maxHeight.value}/$safeTop/$safeLeft/$safeBottom/$safeRight") {
                probe() + ";" + layout + slots.probeExtrasText().let { if (it.isEmpty()) "" else ";$it" }
            }
        }
    }
}
