package com.zynergylabs.forager.app

import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController

/** The iOS entry: the Xcode side (A1-2) hosts this view controller. */
fun MainViewController(): UIViewController {
    // A2-1: one call into MapLibre Native, so its library reaches the app's link (MapEngineLink.kt).
    println(mapEngineLinkLine())
    return ComposeUIViewController { App() }
}
