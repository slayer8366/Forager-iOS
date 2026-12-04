package com.zynergylabs.forager.app

import androidx.compose.ui.window.ComposeUIViewController
import com.zynergylabs.forager.app.location.G_CANCEL_ARGUMENT
import com.zynergylabs.forager.app.location.G_LOCATION_ARGUMENT
import com.zynergylabs.forager.app.location.LocationCancelRun
import com.zynergylabs.forager.app.location.LocationRun
import platform.Foundation.NSProcessInfo
import platform.UIKit.UIViewController

/** The launch argument that shows A2-2's map instead of A1's screen (`simctl launch ... <bundle id> a2-local`). */
const val A2_LOCAL_ARGUMENT = "a2-local"

/**
 * The iOS entry: the Xcode side (A1-2) hosts this view controller. With no argument it shows A1's screen exactly as
 * before; with `a2-local` it shows A2-2's map (A2LocalMap.kt). The process arguments include the executable's path
 * first, which never equals the argument. With `g-location` (dispatch 2026-12-03-location-adapter-ios) it shows A1's screen
 * and starts [LocationRun], the Core Location wrapper's simulator harness; with `g-cancel`, [LocationCancelRun] (the review's
 * S2); without either no location manager is created.
 */
fun MainViewController(): UIViewController {
    val arguments = NSProcessInfo.processInfo.arguments
    if (arguments.any { it == G_LOCATION_ARGUMENT }) LocationRun.start()
    if (arguments.any { it == G_CANCEL_ARGUMENT }) LocationCancelRun.start()
    val local = arguments.any { it == A2_LOCAL_ARGUMENT }
    if (!local) return ComposeUIViewController { App() }
    println("A2: launched with $A2_LOCAL_ARGUMENT")
    configureA2LocalRuntime()
    return ComposeUIViewController { A2LocalMap() }
}
