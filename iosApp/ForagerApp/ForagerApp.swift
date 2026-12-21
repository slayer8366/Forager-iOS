// The iOS entry (A1-2; pre-build T10): a SwiftUI app whose one window hosts the Compose view controller from the Kotlin
// framework (app/src/iosMain/.../MainViewController.kt), ignoring the safe areas so the colour fills the screen.
import SwiftUI
import UIKit
import ForagerApp

@main
struct ForagerAppMain: App {
    // RECORD -327 (K's review N2): the notification delegate set while the app is launching, before any view, so a tap on
    // an alert that cold-launches Forager reaches it. installAtLaunch acts once per process; MainViewController() calls it
    // too, and that second call does nothing (app.yml's app-bundle gates on the line it prints).
    init() {
        // P6b (the owner, 2026-12-21: "Set it under the library (Recommended)"): the app's User-Agent handed to the map
        // library's network layer before the first map, which reads it once as its HTTP source is built (MapNetworkAgent.swift).
        MapNetworkAgent.installBeforeTheFirstMap()
        IosAlerts.companion.shared.installAtLaunch()
    }

    var body: some Scene {
        WindowGroup {
            ComposeView()
                .ignoresSafeArea()
        }
    }
}

struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        let controller = MainViewControllerKt.MainViewController()
        #if DEBUG
        // The UI tests' touch watcher (TouchWatch.swift): installed only if the Kotlin side asked (the probe, debug only).
        PassiveTouchWatch.installWhenAsked(from: controller.view)
        #endif
        return controller
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}
