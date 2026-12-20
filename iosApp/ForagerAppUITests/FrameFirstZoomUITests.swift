// The frame's first zoom with the tile server's style (Labs/notes/ios-prebuild/2026-12-20-first-zoom.md). Launched as the
// offline-store pass launches the real Journal (journal-offline-real: the map runtime's request interceptor sends the tile
// server's placeholder base to the loopback server, OFFLINE_TEST_BASE), with frame-server-style and the walker's place set.
// Debug builds only. Run by app.yml's offline-store job in pass 3, with the server up and location granted.
#if DEBUG
import XCTest
import CoreLocation

final class FrameFirstZoomUITests: FrameUITestCase {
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
        // The frame coder's reading (2026-12-20): whether the first zoom is still owed, the follow keeper's last steps (each
        // recentre landed or cancelled, and which exit ended each settle), and the style's load events, each at ms since the
        // frame's map was made.
        return "follow=\(p["follow"] ?? "?") camera=\(p["cameraLat"] ?? "?"),\(p["cameraLng"] ?? "?") dot=\(p["dotX"] ?? "?"),\(p["dotY"] ?? "?")" +
            " zoomOwed=\(p["zoomOwed"] ?? "?") style=\(p["style"] ?? "?") followTrace=\(p["followTrace"] ?? "?")"
    }

    /// At launch with the tile server's style and the walker's place set, untouched, the camera comes to the walker by itself
    /// within 20 s, as it does on the test map (MapFramePositionUITests). Plant run 1 of P6a (app 50615642710) read, about 3 s
    /// after such a launch, follow=1, the dot at the centre and the camera at 0,0; it stayed there until Locate.
    func testTheFirstZoomComesToTheWalkerByItselfWithTheServerStyle() {
        XCUIDevice.shared.location = XCUILocation(location: CLLocation(latitude: 0.0040, longitude: 0.0018))
        let app = XCUIApplication()
        app.launchArguments = [FrameLaunch.frame, FrameLaunch.probe, FrameLaunch.resetPlacement, "journal-test", "journal-offline-real", "frame-server-style"]
        let base = ProcessInfo.processInfo.environment["OFFLINE_TEST_BASE"] ?? ""
        XCTAssertFalse(base.isEmpty, "no OFFLINE_TEST_BASE in the test runner's environment")
        app.launchEnvironment = ["OFFLINE_TEST_BASE": base]
        willLaunch(app)
        app.launch()
        XCTAssertTrue(app.wait(for: .runningForeground, timeout: 30), "the app did not come to the front")
        XCTAssertTrue(element(app, "frame.probe").waitForExistence(timeout: 60), "no frame.probe: the frame is not shown")
        XCTAssertTrue(waitUntil(20) { self.onTheWalker(app) }, "the camera did not come to the walker by itself in 20 s: \(view(app))")
        // A pass is evidence too: the view and the follow keeper's steps, printed.
        print("FIRST-ZOOM view: \(view(app))")
    }
}
#endif
