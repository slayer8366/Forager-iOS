package com.zynergylabs.forager.app

import androidx.compose.ui.window.ComposeUIViewController
import com.zynergylabs.forager.app.alert.IosAlerts
import com.zynergylabs.forager.app.frame.mapFrameViewController
import com.zynergylabs.forager.app.frame.nowEpochMillis
import com.zynergylabs.forager.app.location.G_CANCEL_ARGUMENT
import com.zynergylabs.forager.app.location.G_LOCATION_ARGUMENT
import com.zynergylabs.forager.app.location.LocationCancelRun
import com.zynergylabs.forager.app.location.LocationRun
import com.zynergylabs.forager.app.frame.frameProcess
import com.zynergylabs.forager.app.frame.mapTypesTestRequested
import com.zynergylabs.forager.app.frame.mapTypesTestRewrite
import com.zynergylabs.forager.app.offline.freshTestStorePath
import com.zynergylabs.forager.app.journal.installJournal
import com.zynergylabs.forager.app.offline.configureMapStore
import com.zynergylabs.forager.app.offline.journalOfflineRealRequested
import com.zynergylabs.forager.app.offline.journalOfflineRealRewrite
import com.zynergylabs.forager.app.offline.journalOfflineRealStorePath
import com.zynergylabs.forager.app.offline.offlinePickerTestViewController
import com.zynergylabs.forager.app.offline.offlineStoreTestViewController
import platform.Foundation.NSProcessInfo
import platform.UIKit.UIViewController

/** The launch argument that shows A2-2's map instead of A1's screen (`simctl launch ... <bundle id> a2-local`). */
const val A2_LOCAL_ARGUMENT = "a2-local"

/** The launch argument that shows A1's single-colour screen, which A1's gates in app.yml launch (RECORD -340, -341). */
const val A1_ARGUMENT = "a1"

/**
 * The iOS entry: the Xcode side (A1-2) hosts this view controller. With no argument it shows the map screen's frame
 * (RECORD -340, -341: the frame is the default launch; `map-frame` is still accepted and does the same). With `a1` it shows
 * A1's single-colour screen, which A1's gates launch; with `a2-local`, A2-2's map (A2LocalMap.kt). With `g-location`
 * (dispatch 2026-12-03-location-adapter-ios) it shows A1's screen and starts [LocationRun], the Core Location wrapper's
 * simulator harness; with `g-cancel`, [LocationCancelRun] (the review's S2): A1's screen, so the frame's own location
 * collection never runs beside the harness. The process arguments include the executable's path first, which never equals
 * an argument.
 */
fun MainViewController(): UIViewController {
    // RECORD -319 (the planner's launch ruling): the alerts installed first (K's; it acts once per process), then the
    // process start time, captured once per process and handed to the frame's holder for J's abandoned-track sweep.
    IosAlerts.shared.installAtLaunch()
    val processStartEpochMillis = ProcessStart.epochMillis
    val arguments = NSProcessInfo.processInfo.arguments
    // P3 (RECORD -390): the offline store's simulator harness, `offline-store-test` in a debug binary only.
    offlineStoreTestViewController(arguments.map { it.toString() })?.let { return it }
    // P5 (RECORD -390): the picker's simulator harness, `offline-picker-test` in a debug binary only.
    offlinePickerTestViewController(arguments.map { it.toString() })?.let { return it }
    if (arguments.any { it == G_LOCATION_ARGUMENT }) LocationRun.start()
    if (arguments.any { it == G_CANCEL_ARGUMENT }) LocationCancelRun.start()
    val local = arguments.any { it == A2_LOCAL_ARGUMENT }
    val a1Screen = arguments.any { it == A1_ARGUMENT || it == G_LOCATION_ARGUMENT || it == G_CANCEL_ARGUMENT }
    if (!local && a1Screen) return ComposeUIViewController { App() }
    // The map screen's frame, the default launch (part 2's pre-build section 3); `map-frame` names it as before.
    if (!local) {
        // P3 (RECORD -390, -392): the map runtime's store under Application Support, before the frame's first map.
        // P5 end to end (`journal-offline-real`, a debug binary only): the store with the UI tests' loopback rewrite; else the product's.
        // P6b (`frame-map-types-test`, a debug binary only): the store with the map types' loopback rewrite, a fresh file.
        val launchArgs = arguments.map { it.toString() }
        // P6b's User-Agent diagnosis, under the frame's UI-test probe in a debug build only, before the map runtime exists.
        if (com.zynergylabs.forager.app.frame.frameProbeRequested(launchArgs)) com.zynergylabs.forager.app.map.installMapAgentDiag()
        when {
            journalOfflineRealRequested(launchArgs) -> configureMapStore(journalOfflineRealRewrite(), journalOfflineRealStorePath())
            mapTypesTestRequested(launchArgs) -> configureMapStore(mapTypesTestRewrite(launchArgs), freshTestStorePath("MapTypesTest"))
            else -> configureMapStore()
        }
        val args = arguments.map { it.toString() }
        val controller = mapFrameViewController(args, processStartEpochMillis)
        // Step 4's Journal in the frame's Journal slot (RECORD -345, -348), over the process's one frame holder.
        val frame = frameProcess(args, processStartEpochMillis)
        installJournal(args, frame.state, frame.slots)
        // Step 5, piece A: the UI tests' settings probe (`settings-test-probe`, a debug binary only).
        com.zynergylabs.forager.app.settings.installSettingsProbeIfAsked(args)
        return controller
    }
    println("A2: launched with $A2_LOCAL_ARGUMENT")
    configureA2LocalRuntime()
    return ComposeUIViewController { A2LocalMap() }
}

/**
 * When this process started (RECORD -319): read first by `MainViewController()` at launch, and the same value however
 * often SwiftUI builds the view controller again.
 */
private object ProcessStart {
    val epochMillis: Long = nowEpochMillis()
}
