package com.zynergylabs.forager.app.night

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.delay
import platform.CoreGraphics.CGRectMake
import platform.UIKit.UIApplication
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene

/**
 * Only under the frame's UI test argument: `night.probe`, whose label carries what a UI test cannot read from the screen:
 * the chosen mode, and the window's style as UIKit resolves it with the override (what the status bar follows). Read every
 * 200 ms while shown, so the label is never older than the window; and where the Settings push stands (0 in place, 1 off
 * to the right), which the accessibility frames do not show reliably. It takes no touch and draws nothing.
 */
@Composable
internal fun NightProbe(mode: AppThemeMode, tools: ToolsState, lateWindow: Boolean) {
    var window by remember { mutableStateOf("") }
    if (lateWindow) {
        LaunchedEffect(Unit) {
            delay(2000)
            makeLateWindow()
        }
    }
    LaunchedEffect(Unit) {
        while (true) {
            window = windowStyles()
            delay(200)
        }
    }
    // Read in composition, so a change to any of them rebuilds the label.
    // Step 5, piece B: the Tools tab's stack ("none" at the Tools page) and where its top page stands (0 at rest).
    val stack = tools.stack.joinToString(">") { it.name }.ifEmpty { "none" }
    val label = "mode=${mode.name};window=$window;settingsOffset=${tools.settingsOffsetFraction}" +
        ";toolsStack=$stack;toolsTopOffset=${tools.topOffsetFraction}"
    Box(Modifier.size(1.dp).semantics { contentDescription = label }.testTag("night.probe"))
}

/** Each window's resolved style and its override, e.g. `UIUserInterfaceStyleDark/UIUserInterfaceStyleDark`. */
private fun windowStyles(): String = buildList {
    UIApplication.sharedApplication.connectedScenes.forEach { scene ->
        (scene as? UIWindowScene)?.windows?.forEach { w ->
            (w as? UIWindow)?.let { add("${it.traitCollection.userInterfaceStyle}/${it.overrideUserInterfaceStyle}") }
        }
    }
}.joinToString(",")

/** The UI tests' later window, kept so it stays on screen. */
private var lateWindowKept: UIWindow? = null

/**
 * A second window on the app's scene, 1 by 1 point at the top left, taking no touch: what a window made after launch looks
 * like to Night Mode (a test-only stand-in; the app makes none of its own).
 */
@OptIn(ExperimentalForeignApi::class)
private fun makeLateWindow() {
    val scene = UIApplication.sharedApplication.connectedScenes.firstOrNull { it is UIWindowScene } as? UIWindowScene ?: return
    val window = UIWindow(windowScene = scene)
    window.setFrame(CGRectMake(0.0, 0.0, 1.0, 1.0))
    window.userInteractionEnabled = false
    window.setHidden(false)
    lateWindowKept = window
    println("NIGHT: the UI tests' later window made")
}
