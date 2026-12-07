package com.zynergylabs.forager.app.night

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled
import platform.UIKit.UIAccessibilityReduceMotionStatusDidChangeNotification
import platform.UIKit.UIApplication
import platform.UIKit.UIUserInterfaceStyle
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene

/** The UI tests' argument that forgets the stored Night Mode before anything reads it. */
const val NIGHT_MODE_RESET_ARGUMENT = "night-mode-reset"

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

    init {
        if (NIGHT_MODE_RESET_ARGUMENT in arguments) preferences.clear()
        state = NightModeState(preferences)
        println("NIGHT: launched in ${state.mode.name}")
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
 * leaves it to the phone. The status bar, the keyboard and system alerts then match the app (pre-build N2). `false` when
 * there is no window yet.
 */
@OptIn(ExperimentalForeignApi::class)
internal fun applyNightModeToWindows(mode: AppThemeMode): Boolean {
    val style = when (mode) {
        AppThemeMode.LIGHT -> UIUserInterfaceStyle.UIUserInterfaceStyleLight
        AppThemeMode.DARK -> UIUserInterfaceStyle.UIUserInterfaceStyleDark
        AppThemeMode.SYSTEM_DEFAULT -> UIUserInterfaceStyle.UIUserInterfaceStyleUnspecified
    }
    var any = false
    UIApplication.sharedApplication.connectedScenes.forEach { scene ->
        (scene as? UIWindowScene)?.windows?.forEach { window ->
            (window as? UIWindow)?.let {
                it.overrideUserInterfaceStyle = style
                any = true
            }
        }
    }
    return any
}
