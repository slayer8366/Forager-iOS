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
import androidx.compose.foundation.layout.Box
import com.zynergylabs.forager.app.night.NightModeRoot
import com.zynergylabs.forager.app.night.NightProbe
import com.zynergylabs.forager.app.night.ToolsPage
import com.zynergylabs.forager.app.night.applyNightModeToWindows
import com.zynergylabs.forager.app.night.nightProcess

/** The launch argument that shows the frame (pre-build F1); the default launch keeps A1's screen. */
const val MAP_FRAME_ARGUMENT = "map-frame"

/** The UI tests' arguments (pre-build section 6): the probe, a clean placement, a message or a sheet at launch. */
private const val PROBE_ARGUMENT = "frame-ui-test"
private const val RESET_PLACEMENT_ARGUMENT = "frame-reset-placement"
private const val POST_STICKY_ARGUMENT = "frame-post-sticky"
private const val POST_SHORT_ARGUMENT = "frame-post-short"
private const val SHOW_SHEET_ARGUMENT = "frame-show-sheet"

/**
 * The frame's process-level parts (the review's S1): the screen-state holder, its cluster store and the platform with
 * its one `CLLocationManager`, made at the first [frameProcess] call and handed back at every later one. SwiftUI may build
 * the view controller again (`ForagerApp.swift`'s `makeUIViewController`); each build gets this same holder, so the tab,
 * the sheet, the messages and the minimised cluster survive it and no second location manager is made. The launch's test
 * arguments act only at the first call. Main thread only.
 */
internal class FrameProcess(arguments: List<String>, processStartEpochMillis: Long) {
    val store = UserDefaultsClusterPlacementStore()
    val state: MapScreenState
    val platform = IosFramePlatform()
    val probe: (() -> String)?
    private var sheetDismissals by mutableIntStateOf(0)

    init {
        if (RESET_PLACEMENT_ARGUMENT in arguments) store.clear()
        state = MapScreenState(store, ::nowEpochMillis, processStartEpochMillis)
        val testing = PROBE_ARGUMENT in arguments
        if (testing) {
            // Test words only, shown only under the UI tests' arguments.
            if (POST_STICKY_ARGUMENT in arguments) {
                state.messages.post(FrameMessage("UI test: a message until dismissed", withDismiss = true, duration = FrameMessageDuration.UNTIL_DISMISSED))
            }
            if (SHOW_SHEET_ARGUMENT in arguments) {
                state.sheet.show(FrameSheet(onDismissed = { sheetDismissals++ }) { BasicText("UI test: a sheet") })
            }
            if (POST_SHORT_ARGUMENT in arguments) state.messages.post(FrameMessage("UI test: a short message"))
        }
        println("FRAME: launched${if (testing) " with the UI test probe" else ""}")
        probe = if (testing) {
            { safeAreaText() + ";sheetDismissed=$sheetDismissals" }
        } else {
            null
        }
    }
}

private var process: FrameProcess? = null

/** The process's [FrameProcess]: made at the first call, the same one after. Later calls' arguments are not read. */
internal fun frameProcess(arguments: List<String>, processStartEpochMillis: Long): FrameProcess =
    process ?: FrameProcess(arguments, processStartEpochMillis).also { process = it }

/**
 * The frame's view controller. Every call shares the one [FrameProcess]; [processStartEpochMillis] is the launch time
 * `MainViewController()` captured (RECORD -319), read at the first call.
 */
fun mapFrameViewController(arguments: List<String>, processStartEpochMillis: Long): UIViewController {
    val p = frameProcess(arguments, processStartEpochMillis)
    // Night Mode (RECORD -331, -336): its root around the frame, and Tools' page with Settings in the frame's slot.
    val n = nightProcess(arguments)
    val slots = MapFrameSlots(toolsPage = { ToolsPage(n.tools, n.state, n.reduceMotion.value) })
    return ComposeUIViewController {
        NightModeRoot(n.state, n.reduceMotion.value, ::applyNightModeToWindows) {
            Box {
                MapFrame(p.state, slots, p.platform, p.probe)
                if (p.probe != null) NightProbe(n.state.mode, n.tools, n.lateWindow)
            }
        }
    }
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
