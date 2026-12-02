package com.zynergylabs.forager.app

import androidx.compose.ui.window.ComposeUIViewController
import platform.Foundation.NSProcessInfo
import platform.UIKit.UIViewController

/** The launch argument that shows A2-2's map instead of A1's screen (`simctl launch ... <bundle id> a2-local`). */
const val A2_LOCAL_ARGUMENT = "a2-local"

/**
 * The iOS entry: the Xcode side (A1-2) hosts this view controller. With no argument it shows A1's screen exactly as
 * before; with `a2-local` it shows A2-2's map (A2LocalMap.kt). The process arguments include the executable's path
 * first, which never equals the argument.
 */
fun MainViewController(): UIViewController {
    val local = NSProcessInfo.processInfo.arguments.any { it == A2_LOCAL_ARGUMENT }
    if (!local) return ComposeUIViewController { App() }
    println("A2: launched with $A2_LOCAL_ARGUMENT")
    configureA2LocalRuntime()
    return ComposeUIViewController { A2LocalMap() }
}
