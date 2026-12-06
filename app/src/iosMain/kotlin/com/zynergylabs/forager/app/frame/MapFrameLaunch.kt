package com.zynergylabs.forager.app.frame

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.window.ComposeUIViewController
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.Foundation.NSDate
import platform.Foundation.timeIntervalSince1970
import platform.UIKit.UIApplication
import platform.UIKit.UIViewController

/** The launch argument that shows the frame (pre-build F1); the default launch keeps A1's screen. */
const val MAP_FRAME_ARGUMENT = "map-frame"

/** The UI tests' arguments (pre-build section 6): the probe, a clean placement, a message or a sheet at launch. */
private const val PROBE_ARGUMENT = "frame-ui-test"
private const val RESET_PLACEMENT_ARGUMENT = "frame-reset-placement"
private const val POST_STICKY_ARGUMENT = "frame-post-sticky"
private const val POST_SHORT_ARGUMENT = "frame-post-short"
private const val SHOW_SHEET_ARGUMENT = "frame-show-sheet"

/**
 * The frame's view controller, its holder made once here and kept for the process. [processStartEpochMillis] is the
 * launch time `MainViewController()` captured (RECORD -319).
 */
fun mapFrameViewController(arguments: List<String>, processStartEpochMillis: Long): UIViewController {
    val store = UserDefaultsClusterPlacementStore()
    if (RESET_PLACEMENT_ARGUMENT in arguments) store.clear()
    val state = MapScreenState(store, ::nowEpochMillis, processStartEpochMillis)
    val platform = IosFramePlatform()
    val testing = PROBE_ARGUMENT in arguments
    var sheetDismissals by mutableIntStateOf(0)
    if (testing) {
        // Test words only, shown only under the UI tests' arguments.
        if (POST_STICKY_ARGUMENT in arguments) {
            state.messages.post(FrameMessage("UI test: a message until dismissed", withDismiss = true, duration = FrameMessageDuration.UNTIL_DISMISSED))
        }
        if (POST_SHORT_ARGUMENT in arguments) state.messages.post(FrameMessage("UI test: a short message"))
        if (SHOW_SHEET_ARGUMENT in arguments) {
            state.sheet.show(FrameSheet(onDismissed = { sheetDismissals++ }) { BasicText("UI test: a sheet") })
        }
    }
    println("FRAME: launched${if (testing) " with the UI test probe" else ""}")
    val probe: (() -> String)? = if (testing) {
        { safeAreaText() + ";sheetDismissed=$sheetDismissals" }
    } else {
        null
    }
    return ComposeUIViewController { MapFrame(state, MapFrameSlots(), platform, probe) }
}

/** Wall-clock milliseconds now. */
fun nowEpochMillis(): Long = (NSDate().timeIntervalSince1970 * 1000.0).toLong()

/** The key window's safe-area insets in points, as UIKit reports them: what the UI tests check the frame against. */
@OptIn(ExperimentalForeignApi::class)
@Suppress("DEPRECATION")
private fun safeAreaText(): String {
    val window = UIApplication.sharedApplication.keyWindow ?: return "safeTop=-1;safeLeft=-1;safeBottom=-1;safeRight=-1"
    val style = window.traitCollection.userInterfaceStyle
    val insets = window.safeAreaInsets.useContents { "safeTop=$top;safeLeft=$left;safeBottom=$bottom;safeRight=$right" }
    return "$insets;uikitStyle=$style"
}
