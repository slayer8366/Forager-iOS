package com.zynergylabs.forager.app.frame

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import platform.Foundation.NSString
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.writeToFile

/** The UI tests' launch arguments beyond the probe (the map frame's pre-build section 6; part 2's 1.6). Test mode only. */
private const val POST_STICKY_ARGUMENT = "frame-post-sticky"
private const val HOLD_MEASURE_ARGUMENT = "frame-hold-measure"
private const val CANCEL_FIRST_RECENTRES_ARGUMENT = "frame-cancel-first-recentres"
private const val POST_SHORT_ARGUMENT = "frame-post-short"
private const val SHOW_SHEET_ARGUMENT = "frame-show-sheet"
private const val TEST_SLOTS_ARGUMENT = "frame-test-slots"
private const val SHOW_TALL_SHEET_ARGUMENT = "frame-show-tall-sheet"
private const val SHARE_FILE_ARGUMENT = "frame-share-file"
private const val TOP_CARD_ARGUMENT = "frame-test-top-card"
private const val NO_FIX_ARGUMENT = "frame-no-fix"
private const val TALL_TOP_CARD_ARGUMENT = "frame-test-tall-top-card"
private const val WAYPOINT_SEAMS_ARGUMENT = "frame-test-waypoint-seams"

/**
 * Under `frame-ui-test` only: what the tests' arguments ask for (messages, sheets, test content in the slots, a share of a
 * small file), with test words only, and the probe's extra from UIKit and from these. Returns that extra.
 */
@OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)
internal fun frameTestMode(arguments: List<String>, state: MapScreenState, slots: MapFrameSlots): () -> String {
    var sheetDismissals by mutableIntStateOf(0)
    var shareShown by mutableStateOf(false)
    var shareResult: FrameShareResult? by mutableStateOf(null)
    // The first-zoom race made certain (FrameFirstZoomUITests): no measure of the dot for 3 s after the first fix, or the first
    // two recentres cancelled as the map can cancel them. Test mode only (the probe, a debug build).
    if (HOLD_MEASURE_ARGUMENT in arguments) state.followTestHoldMeasureMillis = 3_000L
    if (CANCEL_FIRST_RECENTRES_ARGUMENT in arguments) state.followTestCancelRecentres = FOLLOW_RECENTRE_ATTEMPTS
    if (POST_STICKY_ARGUMENT in arguments) {
        state.messages.post(FrameMessage("UI test: a message until dismissed", withDismiss = true, duration = FrameMessageDuration.UNTIL_DISMISSED))
    }
    if (SHOW_SHEET_ARGUMENT in arguments) {
        state.sheet.show(FrameSheet(onDismissed = { sheetDismissals++ }) { BasicText("UI test: a sheet") })
    }
    if (SHOW_TALL_SHEET_ARGUMENT in arguments) {
        state.sheet.show(FrameSheet(onDismissed = { sheetDismissals++ }, heights = FrameSheetHeights.HALF_AND_FULL) { BasicText("UI test: a tall sheet") })
    }
    // Five seconds after launch, not at it: on a slow runner the app's first frames can take longer than a short message's
    // four seconds, and the full check's app-ui (47970072403) found no bar (the message had come and gone).
    if (POST_SHORT_ARGUMENT in arguments) {
        MainScope().launch {
            delay(5_000)
            state.messages.post(FrameMessage("UI test: a short message"))
        }
    }
    if (TEST_SLOTS_ARGUMENT in arguments) {
        slots.eveningLines = { BasicText("UI test: an evening line", Modifier.testTag("frame.test.evening")) }
        slots.quickSettings = FrameQuickSettings {
            Column {
                BasicText("UI test: a panel")
                BasicText(
                    "UI test: close",
                    Modifier.padding(top = 8.dp).clickable(role = Role.Button) { close() }.padding(12.dp).testTag("frame.test.panelClose"),
                )
            }
        }
        // The landscape pill's test content: two 48 squares, Record outer (under the bar's column), Return inboard.
        slots.landscapeClusterPill = { onLeft ->
            Row {
                val record = @Composable { Box(Modifier.size(48.dp).background(Color(0xFFB33B3B)).semantics { contentDescription = "UI test: record" }.testTag("frame.test.lpill.record")) }
                val back = @Composable { Box(Modifier.size(48.dp).background(Color(0xFF3B6EA5)).semantics { contentDescription = "UI test: return" }.testTag("frame.test.lpill.return")) }
                if (onLeft) { record(); back() } else { back(); record() }
            }
        }
        slots.journal = { padding -> BasicText("UI test: Journal content", Modifier.padding(padding).testTag("frame.test.journal")) }
    }
    // A test top card (J's navigation card's slot): in the strip in portrait, at the bottom of its column in landscape.
    // Its remembered count shows whether a turn kept the card's composition; the tall one tests the card's top limit.
    if (TOP_CARD_ARGUMENT in arguments || TALL_TOP_CARD_ARGUMENT in arguments) {
        val tall = TALL_TOP_CARD_ARGUMENT in arguments
        slots.topCard = {
            var taps by remember { mutableIntStateOf(0) }
            Column {
                BasicText(
                    "UI test: a top card, taps $taps",
                    Modifier.clickable(role = Role.Button) { taps++ }.padding(vertical = 8.dp).testTag("frame.test.topCard"),
                )
                if (tall) repeat(30) { BasicText("UI test: a tall card's line $it") }
            }
        }
    }
    if (WAYPOINT_SEAMS_ARGUMENT in arguments) installWaypointSeamsTest(slots)
    // No fix at all: the frame's fixes come from a flow that never gives one (the strip's no-fix statement).
    if (NO_FIX_ARGUMENT in arguments) {
        state.usePositionFixes(kotlinx.coroutines.flow.emptyFlow())
    }
    if (SHARE_FILE_ARGUMENT in arguments) {
        val path = NSTemporaryDirectory() + "frame-share-test.gpx"
        (NSString.create(string = "<gpx version=\"1.1\" creator=\"UI test\"/>\n") as NSString)
            .writeToFile(path, atomically = true, encoding = NSUTF8StringEncoding, error = null)
        IosFrameShare.onPresented = { shareShown = true }
        MainScope().launch {
            delay(2_000)
            state.share.shareFile(path) { shareResult = it }
        }
    }
    // Option A for the lost taps: the UIKit touch watcher, test mode only (UiKitTouchWatch); its text joins the probe's touch line.
    UiKitTouchWatch.request { state.readout.uikitTouches = it }
    return {
        safeAreaText() + ";sheetDismissed=$sheetDismissals" +
            ";shareShown=${if (shareShown) 1 else 0};shareResult=${shareResult ?: "none"}"
    }
}

/**
 * Step 6's frame seams under test (MapFrameWaypointSeamsUITests), test words only: a "+" row counting its taps, an empty-map
 * tap listener counting its taps, and an overlay that marks the "+" row's bounds with a mark of its own that counts taps (it
 * is under the chrome, so a tap on the row must not reach it) and reports the scope's add row, camera centre and that
 * centre's screen point; all through the probe's extras.
 */
private fun installWaypointSeamsTest(slots: MapFrameSlots) {
    var addTaps by mutableIntStateOf(0)
    var mapTaps by mutableIntStateOf(0)
    var overlayTaps by mutableIntStateOf(0)
    var overlayText by mutableStateOf("testOverlayAdd=none")
    slots.clusterAdd = FrameClusterAdd(label = { "UI test: add" }, onClick = { addTaps++ })
    slots.addMapTapListener("ui-test") { mapTaps++; true }
    slots.mapOverlay = {
        val add = addRowBounds
        if (add != null) {
            Box(
                Modifier.offset(add.left, add.top).size(add.right - add.left, add.bottom - add.top)
                    .clickable(role = Role.Button) { overlayTaps++ }
                    .testTag("frame.test.overlayMark"),
            )
        }
        val centre = cameraCentre
        val point = screenLocationOf(centre)
        val text = "testOverlayAdd=" + (add?.let { "${it.left.value},${it.top.value},${it.right.value},${it.bottom.value}" } ?: "none") +
            ";testCentre=${centre.lat},${centre.lng}" + (point?.let { ";testCentrePoint=${it.x.value},${it.y.value}" } ?: "")
        SideEffect { overlayText = text }
    }
    slots.addProbeExtra("ui-test") { "testAddTaps=$addTaps;testMapTaps=$mapTaps;testOverlayTaps=$overlayTaps;$overlayText" }
}
