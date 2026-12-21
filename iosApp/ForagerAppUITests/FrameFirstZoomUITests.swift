// The frame's first zoom with the tile server's style (Labs/notes/ios-prebuild/2026-12-20-first-zoom.md). Launched as the
// offline-store pass launches the real Journal (journal-offline-real: the map runtime's request interceptor sends the tile
// server's placeholder base to the loopback server, OFFLINE_TEST_BASE), with frame-server-style and the walker's place set.
// Debug builds only. Run by app.yml's offline-store job in pass 3, with the server up and location granted.
//
// The race (app 50648100588: "fix@913,exit:noMeasure@913" and nothing after) is made certain by two debug-only launch
// arguments the frame reads under the probe: frame-hold-measure (the follow cannot measure the dot for 3 s after the first
// fix) and frame-cancel-first-recentres (the first two recentres are cancelled, as the map can cancel them, so the keeper's
// attempts are spent with follow on).
#if DEBUG
import XCTest
import CoreLocation

final class FrameFirstZoomUITests: FrameUITestCase {
    private static let holdMeasure = "frame-hold-measure"
    private static let cancelFirstRecentres = "frame-cancel-first-recentres"

    /// The camera on the walker (0.0040, 0.0018): follow on, the camera's centre within 0.0005° of the walker, the dot within
    /// 3 pt of the screen's centre. At world zoom the dot sits at the centre too, with the camera at 0,0, so the camera's own
    /// centre is what is checked.
    private func onTheWalker(_ app: XCUIApplication) -> Bool {
        let p = probe(app)
        let window = app.windows.firstMatch.frame
        guard p["follow"] == "1", let lat = Double(p["cameraLat"] ?? ""), let lng = Double(p["cameraLng"] ?? ""),
              let x = Double(p["dotX"] ?? ""), let y = Double(p["dotY"] ?? "") else { return false }
        return abs(lat - 0.0040) < 0.0005 && abs(lng - 0.0018) < 0.0005 && abs(x - Double(window.midX)) < 3 && abs(y - Double(window.midY)) < 3
    }

    private func view(_ app: XCUIApplication) -> String {
        let p = probe(app)
        // The frame coder's reading (2026-12-20): whether the first zoom is still owed, the follow keeper's steps (each
        // recentre landed or cancelled, and which exit ended each settle), and the style's load events, each at ms since the
        // frame's map was made.
        return "follow=\(p["follow"] ?? "?") camera=\(p["cameraLat"] ?? "?"),\(p["cameraLng"] ?? "?") dot=\(p["dotX"] ?? "?"),\(p["dotY"] ?? "?")" +
            " zoomOwed=\(p["zoomOwed"] ?? "?") measureHeld=\(p["measureHeld"] ?? "?") style=\(p["style"] ?? "?") followTrace=\(p["followTrace"] ?? "?")"
    }

    private func launchOnTheServerStyle(_ extra: [String] = []) -> XCUIApplication {
        XCUIDevice.shared.location = XCUILocation(location: CLLocation(latitude: 0.0040, longitude: 0.0018))
        let app = XCUIApplication()
        app.launchArguments = [FrameLaunch.frame, FrameLaunch.probe, FrameLaunch.resetPlacement, "journal-test", "journal-offline-real", "frame-server-style"] + extra
        let base = ProcessInfo.processInfo.environment["OFFLINE_TEST_BASE"] ?? ""
        XCTAssertFalse(base.isEmpty, "no OFFLINE_TEST_BASE in the test runner's environment")
        app.launchEnvironment = ["OFFLINE_TEST_BASE": base]
        willLaunch(app)
        app.launch()
        XCTAssertTrue(app.wait(for: .runningForeground, timeout: 30), "the app did not come to the front")
        XCTAssertTrue(element(app, "frame.probe").waitForExistence(timeout: 60), "no frame.probe: the frame is not shown")
        return app
    }

    /// At launch with the tile server's style and the walker's place set, untouched, the camera comes to the walker by itself
    /// within 20 s, as it does on the test map (MapFramePositionUITests). Plant run 1 of P6a (app 50615642710) read, about 3 s
    /// after such a launch, follow=1, the dot at the centre and the camera at 0,0; it stayed there until Locate.
    func testTheFirstZoomComesToTheWalkerByItselfWithTheServerStyle() {
        let app = launchOnTheServerStyle()
        XCTAssertTrue(waitUntil(20) { self.onTheWalker(app) }, "the camera did not come to the walker by itself in 20 s: \(view(app))")
        // A pass is evidence too: the view and the follow keeper's steps, printed.
        print("FIRST-ZOOM view: \(view(app))")
    }

    /// The race made certain: the map cannot measure the dot for 3 s after the first fix. The fix stays owed and is settled
    /// once the map can measure, with no new fix (the walker stands still): the camera comes to the walker by itself.
    func testTheFirstZoomComesWhenTheMapCanMeasureOnlyAfterTheFix() {
        let app = launchOnTheServerStyle([Self.holdMeasure])
        XCTAssertTrue(waitUntil(20) { self.onTheWalker(app) }, "the camera did not come to the walker by itself in 20 s once the map could measure: \(view(app))")
        // Its own probe field (app 50652682886: the trace's window had dropped the "measureHeld" step).
        XCTAssertEqual(probe(app)["measureHeld"], "1", "the hold did not take effect (the race was not made): \(view(app))")
        // The camera can be on the walker a moment before the keeper writes "landed" (app 50669110331: read too early, while the
        // message's later read held "recentre1:landed"), so the trace is waited for, up to 5 s.
        XCTAssertTrue(waitUntil(5) { (self.probe(app)["followTrace"] ?? "").contains("recentre1:landed") },
                      "no landed recentre in the trace: \(view(app))")
        print("FIRST-ZOOM held view: \(view(app))")
    }

    /// Follow on, the keeper's attempts spent (the first two recentres cancelled), the camera off the walker: Locate brings it,
    /// as Android's Locate sets TRACKING again whether or not it was on (MapLocationDot.kt:90).
    func testLocateBringsTheCameraToTheWalkerWithFollowAlreadyOn() {
        let app = launchOnTheServerStyle([Self.cancelFirstRecentres])
        XCTAssertTrue(waitUntil(20) { (self.probe(app)["followTrace"] ?? "").contains("exit:attempts") },
                      "the keeper's attempts were never spent: \(view(app))")
        XCTAssertEqual(probe(app)["follow"], "1", "follow is off before Locate: \(view(app))")
        XCTAssertFalse(onTheWalker(app), "the camera is on the walker before Locate: \(view(app))")
        tapCentre(app, "frame.cluster.locate")
        XCTAssertTrue(waitUntil(10) { self.onTheWalker(app) }, "Locate with follow on did not bring the camera to the walker: \(view(app))")
        print("FIRST-ZOOM locate view: \(view(app))")
    }
}
#endif
