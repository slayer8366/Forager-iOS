package com.zynergylabs.forager.app.night

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled
import platform.UIKit.UIAccessibilityReduceMotionStatusDidChangeNotification
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationDidBecomeActiveNotification
import platform.UIKit.UIWindowDidBecomeVisibleNotification
import platform.UIKit.UIUserInterfaceStyle
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene

/** The UI tests' argument that forgets the stored Night Mode before anything reads it. */
const val NIGHT_MODE_RESET_ARGUMENT = "night-mode-reset"

/** The UI tests' argument that makes a second window two seconds after launch (the review's S2: a window made later). */
const val NIGHT_LATE_WINDOW_ARGUMENT = "night-late-window"

/**
 * Night Mode's process-level parts, made at the first [nightProcess] call and handed back after, as the frame's
 * `FrameProcess`: the stored choice read once (before the first frame), whether Settings is open, and the phone's reduce
 * motion. Main thread only.
 */
internal class NightProcess(arguments: List<String>) {
    val preferences = UserDefaultsAppThemePreferences()
    val state: NightModeState
    val tools = ToolsState()
    val reduceMotion: State<Boolean> = reduceMotionState()
    val lateWindow = NIGHT_LATE_WINDOW_ARGUMENT in arguments

    /** The Settings page's slots (S5), Night Mode's section and the Sources & credits row in; the pieces install the rest. */
    val settings: SettingsSlots

    /** Tools' "Offline Maps" (-409 Q5), set by the frame's launch; no row without it. */
    var offlineMapsJump: (() -> Unit)? = null

    /** Tools' page with its pages, one lambda for the process, so every build installs the same one in the frame's slot. */
    val toolsPage: @Composable () -> Unit = { ToolsPage(tools, state, reduceMotion.value, settings, offlineMapsJump) }

    init {
        if (NIGHT_MODE_RESET_ARGUMENT in arguments) preferences.clear()
        state = NightModeState(preferences)
        settings = standardSettingsSlots(state, tools)
        println("NIGHT: launched in ${state.mode.name}")
        observeWindows { state.mode }
    }
}

private var process: NightProcess? = null

internal fun nightProcess(arguments: List<String>): NightProcess = process ?: NightProcess(arguments).also { process = it }

/** The phone's Reduce Motion, kept current by UIKit's notification. */
private fun reduceMotionState(): State<Boolean> {
    val state = mutableStateOf(UIAccessibilityIsReduceMotionEnabled())
    NSNotificationCenter.defaultCenter.addObserverForName(
        UIAccessibilityReduceMotionStatusDidChangeNotification,
        null,
        NSOperationQueue.mainQueue,
    ) { _ -> state.value = UIAccessibilityIsReduceMotionEnabled() }
    return state
}

/**
 * Puts [mode] on every window of the app's scenes as `overrideUserInterfaceStyle`: Light and Dark force it, System Default
 * leaves it to the phone. The status bar, the keyboard and system alerts then match the app (pre-build N2). Returns how
 * many windows took it, 0 when there is none yet.
 */
@OptIn(ExperimentalForeignApi::class)
internal fun applyNightModeToWindows(mode: AppThemeMode): Int {
    val style = styleFor(mode)
    var count = 0
    UIApplication.sharedApplication.connectedScenes.forEach { scene ->
        (scene as? UIWindowScene)?.windows?.forEach { window ->
            (window as? UIWindow)?.let {
                it.overrideUserInterfaceStyle = style
                count++
            }
        }
    }
    return count
}

/** UIKit's style for [mode]: Light and Dark forced, System Default left to the phone. */
internal fun styleFor(mode: AppThemeMode): UIUserInterfaceStyle = when (mode) {
    AppThemeMode.LIGHT -> UIUserInterfaceStyle.UIUserInterfaceStyleLight
    AppThemeMode.DARK -> UIUserInterfaceStyle.UIUserInterfaceStyleDark
    AppThemeMode.SYSTEM_DEFAULT -> UIUserInterfaceStyle.UIUserInterfaceStyleUnspecified
}

/**
 * The review's S2: every window takes the chosen style, including one made after launch. A window that becomes visible takes
 * it then (UIKit's `UIWindowDidBecomeVisibleNotification`), and every window again whenever the app becomes active, so the
 * first window that took it is not the only one trusted. [mode] is read at each notification. Observers live as long as the
 * process, as `NightProcess` does.
 */
private fun observeWindows(mode: () -> AppThemeMode) {
    val center = NSNotificationCenter.defaultCenter
    center.addObserverForName(UIWindowDidBecomeVisibleNotification, null, NSOperationQueue.mainQueue) { note ->
        (note?.`object` as? UIWindow)?.overrideUserInterfaceStyle = styleFor(mode())
    }
    center.addObserverForName(UIApplicationDidBecomeActiveNotification, null, NSOperationQueue.mainQueue) { _ ->
        applyNightModeToWindows(mode())
    }
}
