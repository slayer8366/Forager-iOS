package com.zynergylabs.forager.app.frame

import androidx.compose.ui.window.ComposeUIViewController
import com.zynergylabs.forager.app.alert.IosAlerts
import com.zynergylabs.forager.app.journal.showJournalOfflineMaps
import com.zynergylabs.forager.app.map.TILE_SERVER_IS_PLACEHOLDER
import com.zynergylabs.forager.app.step2.installStep2Screen
import com.zynergylabs.forager.app.record.installRecordScreen
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.Foundation.NSDate
import platform.Foundation.timeIntervalSince1970
import platform.UIKit.UIApplication
import platform.UIKit.UIViewController
import androidx.compose.foundation.layout.Box
import com.zynergylabs.forager.app.night.NightModeRoot
import com.zynergylabs.forager.app.night.NightProbe
import com.zynergylabs.forager.app.night.applyNightModeToWindows
import com.zynergylabs.forager.app.night.nightProcess

/** The frame's launch argument (the map frame's F1); since part 2 the frame is also the default launch, and this does the same. */
const val MAP_FRAME_ARGUMENT = "map-frame"

/** The UI tests' arguments: the probe, and a clean cluster placement (the rest in `FrameTestMode.kt`). */
internal const val PROBE_ARGUMENT = "frame-ui-test"
private const val RESET_PLACEMENT_ARGUMENT = "frame-reset-placement"

/** P2 (RECORD -390): asks the frame for the tile server's styles ([MapFrameSlots.baseStyleFromServer]); a debug build only. */
internal const val SERVER_STYLE_ARGUMENT = "frame-server-style"

/**
 * The frame's process-level parts (the review's S1): the screen-state holder, its cluster store, the platform with its
 * one `CLLocationManager`, the share seam, and the process's slots ([mapFrameSlots]), made at the first [frameProcess]
 * call and handed back at every later one. SwiftUI may build the view controller again (`ForagerApp.swift`'s
 * `makeUIViewController`); each build gets these same ones, so the tab, the sheet, the messages and the minimised cluster
 * survive it and no second location manager is made. The launch's test arguments act only at the first call. Main thread
 * only.
 */
internal class FrameProcess(arguments: List<String>, processStartEpochMillis: Long) {
    val store = UserDefaultsClusterPlacementStore()
    val share = IosFrameShare()
    val state: MapScreenState
    val platform = IosFramePlatform()
    val slots = mapFrameSlots()
    val probe: (() -> String)?

    init {
        // The UI tests' arguments act in a debug build only (the review's S2): a Release build ignores them, so no launch
        // argument can put test words in the Journal or the panel, or clear a person's cluster placement.
        val testsAllowed = frameTestArgumentsAllowed()
        if (testsAllowed && RESET_PLACEMENT_ARGUMENT in arguments) store.clear()
        // P6b (the owner, 2026-12-20: "When the address comes (Recommended)"): one condition. The product's map turns to the
        // tile server's styles once the build carries the owner's address, with no other change; a debug launch may ask.
        val mapTypesTest = mapTypesTestRequested(arguments)
        slots.baseStyleFromServer = frameServerStyleOn(TILE_SERVER_IS_PLACEHOLDER, frameServerStyleRequested(arguments) || mapTypesTest)
        // P6b: the chosen map type, stored under Android's key; the frame draws it until P6c's switch feeds shownMapType.
        val mapTypeStore = UserDefaultsMapTypeKeyStore()
        // The UI tests' store arguments (reset, garbage) act in any debug launch under the probe, not only the map types' own
        // (app 50798723565: a choice another class left stored was drawn at P6a's launch).
        if (mapTypesTest || frameProbeRequested(arguments)) prepareMapTypesTestStore(arguments, mapTypeStore)
        val choice = StoredMapTypeChoice(mapTypeStore, slots::logMapTypes)
        slots.mapTypeChoice = choice
        wireNoSignalSwitch(arguments, choice, slots)
        state = MapScreenState(store, ::nowEpochMillis, processStartEpochMillis, share)
        val asked = PROBE_ARGUMENT in arguments
        val testing = frameProbeRequested(arguments)
        println(
            "FRAME: launched" + when {
                testing -> " with the UI test probe"
                asked -> " (a Release build: the UI test argument ignored)"
                else -> ""
            },
        )
        probe = if (testing) frameTestMode(arguments, state, slots) else null
        // Step 2's screen (RECORD -346, C): its slots, panel and sheets, added here by step 2's coder.
        installStep2Screen(state, slots, IosAlerts.shared, arguments)
    }
}

/** Whether the UI tests' probe, and with it test mode (and the UIKit touch watcher), is on: its argument, in a debug build. */
internal fun frameProbeRequested(arguments: List<String>): Boolean = PROBE_ARGUMENT in arguments && frameTestArgumentsAllowed()

/** Whether the launch asks for the tile server's style ([SERVER_STYLE_ARGUMENT]): in a debug binary only, as the test arguments. */
internal fun frameServerStyleRequested(arguments: List<String>): Boolean = SERVER_STYLE_ARGUMENT in arguments && frameTestArgumentsAllowed()

/** Whether the UI tests' launch arguments may act: in a debug binary only (Kotlin/Native's own flag for the link). */
@OptIn(kotlin.experimental.ExperimentalNativeApi::class)
internal fun frameTestArgumentsAllowed(): Boolean = kotlin.native.Platform.isDebugBinary

private var process: FrameProcess? = null

/** The process's [FrameProcess]: made at the first call, the same one after. Later calls' arguments are not read. */
internal fun frameProcess(arguments: List<String>, processStartEpochMillis: Long): FrameProcess =
    process ?: FrameProcess(arguments, processStartEpochMillis).also { process = it }

private val processSlots by lazy { MapFrameSlots() }

/**
 * The slots every build of the frame draws (part 2's pre-build 1.1): J, step 2, step 4 and night mode fill theirs here, at
 * launch or later, on the main thread.
 */
fun mapFrameSlots(): MapFrameSlots = processSlots

/**
 * The frame's view controller. Every call shares the one [FrameProcess]; [processStartEpochMillis] is the launch time
 * `MainViewController()` captured (RECORD -319), read at the first call.
 */
fun mapFrameViewController(arguments: List<String>, processStartEpochMillis: Long): UIViewController {
    val p = frameProcess(arguments, processStartEpochMillis)
    // J (RECORD -340): the record screen's pill, card and way back, installed once in the process's slots.
    installRecordScreen(p.state, p.slots)
    // Night Mode (RECORD -331, -336): its root around the frame, and Tools' page with Settings in part 2's toolsPage slot,
    // installed once per process (the same lambda each build, so the slot's one-installer rule keeps it).
    val n = nightProcess(arguments)
    // Step 5, piece B: the Tools tab's re-tap goes back to the Tools page; "Offline Maps" jumps to the Journal's Offline maps.
    p.state.onTabReselected = { if (it == FrameTab.TOOLS) n.tools.popToRoot() }
    n.offlineMapsJump = { p.state.jumpToJournal(::showJournalOfflineMaps) }
    p.slots.toolsPage = n.toolsPage
    // P6b: the map type panel only fades under reduced motion, as night mode reads it.
    p.slots.reduceMotion = { n.reduceMotion.value }
    return ComposeUIViewController {
        NightModeRoot(n.state, n.reduceMotion.value, ::applyNightModeToWindows) {
            Box {
                MapFrame(p.state, p.slots, p.platform, p.probe)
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
internal fun safeAreaText(): String {
    val window = UIApplication.sharedApplication.keyWindow ?: return "safeTop=-1;safeLeft=-1;safeBottom=-1;safeRight=-1"
    val style = window.traitCollection.userInterfaceStyle
    val insets = window.safeAreaInsets.useContents { "safeTop=$top;safeLeft=$left;safeBottom=$bottom;safeRight=$right" }
    return "$insets;uikitStyle=$style"
}
