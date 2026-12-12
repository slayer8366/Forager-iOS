// The position dot following an injected location, and the map keeping its touches beside the chrome (dispatch
// 2026-12-05-map-frame-ios; pre-build section 6, tests 7 and 8). Location is granted to the app by simctl before the run
// (app.yml, app-ui). The points are synthetic, near 0,0 (RECORD -331). Simulator-checked only: every simulated fix
// reports a fixed accuracy.
import XCTest
import CoreLocation

final class MapFramePositionUITests: FrameUITestCase {
    override func setUp() {
        continueAfterFailure = false
        XCUIDevice.shared.orientation = .portrait
    }

    // Synthetic points near 0,0 (the owner, RECORD -331: "Move it to 0,0"); no real place. Not 0,0 itself: a location
    // injected at exactly 0,0 brought no fix in 30 s (run 47648390517). The dot stays on screen at zoom 16: the third
    // is about 60 m north and 130 m west of the second.
    private let first = CLLocation(latitude: 0.0010, longitude: 0.0010)
    private let second = CLLocation(latitude: 0.0035, longitude: 0.0030)
    private let third = CLLocation(latitude: 0.0040, longitude: 0.0018)

    private func inject(_ location: CLLocation) {
        XCUIDevice.shared.location = XCUILocation(location: location)
    }

    private func waitForDot(_ app: XCUIApplication, at location: CLLocation, _ what: String) {
        let found = waitUntil(30) {
            guard let lat = probeDouble(app, "dotLat"), let lng = probeDouble(app, "dotLng") else { return false }
            return abs(lat - location.coordinate.latitude) < 1e-4 && abs(lng - location.coordinate.longitude) < 1e-4
        }
        XCTAssertTrue(found, "\(what): the dot is not at the injected place (probe: \(probe(app)))")
    }

    private func dotPoint(_ app: XCUIApplication) -> CGPoint {
        CGPoint(x: probeDouble(app, "dotX") ?? -1, y: probeDouble(app, "dotY") ?? -1)
    }

    func testTheDotFollowsAnInjectedLocation() {
        inject(first)
        let app = launchFrame()
        waitForDot(app, at: first, "first fix")
        let window = app.windows.firstMatch.frame
        let centre = CGPoint(x: window.midX, y: window.midY)
        XCTAssertTrue(waitUntil(10) {
            let p = dotPoint(app)
            return abs(p.x - centre.x) < 3 && abs(p.y - centre.y) < 3 && probe(app)["follow"] == "1"
        }, "following, the dot is not at the screen's centre (probe: \(probe(app)))")
        // The map draws the dot a moment after the probe has it; on the macOS 15 runners that moment was longer than one
        // screenshot's wait (full check app 48014720360), so the ring is looked for for up to 10 s.
        // The ring and the bare map are read from the same screenshot, and the ring counts only once the bare map is drawn
        // (no near-white there): the step-2 run's final check (48192803485) took a screenshot white across the window right
        // after launch, map not yet drawn, where a ring check alone passes on nothing.
        let bare = CGPoint(x: centre.x - 120, y: centre.y)
        var lastBare = -1, lastRing = -1
        let drawn = waitUntil(10) {
            let shot = XCUIScreen.main.screenshot()
            lastBare = whitePixels(in: shot, around: bare, halfSide: 14)
            lastRing = whitePixels(in: shot, around: dotPoint(app), halfSide: 14)
            return lastBare == 0 && lastRing > 20
        }
        if !drawn { keepScreenshot("frame-dot-not-drawn-light") }
        XCTAssertTrue(drawn, "no dot drawn on a drawn map: near-white on bare map \(lastBare), around the dot \(lastRing) (probe: \(probe(app)))")
        keepScreenshot("frame-dot-following-light")

        inject(second)
        waitForDot(app, at: second, "second fix")
        XCTAssertTrue(waitUntil(10) {
            let p = dotPoint(app)
            return abs(p.x - centre.x) < 3 && abs(p.y - centre.y) < 3
        }, "the camera did not follow the second fix")

        // A pan on bare map stops the follow; the next fix moves the dot, not the camera.
        point(app, centre.x - 100, centre.y + 60).press(forDuration: 0.05, thenDragTo: point(app, centre.x - 100, centre.y + 200))
        XCTAssertTrue(waitUntil(5) { probe(app)["follow"] == "0" }, "a pan did not stop the follow")
        inject(third)
        waitForDot(app, at: third, "third fix")
        RunLoop.current.run(until: Date().addingTimeInterval(1.5))
        let moved = dotPoint(app)
        XCTAssertGreaterThan(hypot(moved.x - centre.x, moved.y - centre.y), 20, "after the pan the dot stayed at the centre")
        XCTAssertTrue(waitUntil(10) { whitePixels(in: XCUIScreen.main.screenshot(), around: dotPoint(app), halfSide: 14) > 20 },
                      "no dot drawn where the probe puts it after the pan")
        keepScreenshot("frame-dot-panned-light")

        // Center on my location brings the follow back. Polled for up to 10 s, well past the camera's ease (run 48118892518
        // polled 10.5 s and never saw it); on a miss the probe and a screenshot say which part failed: the follow flag, the
        // camera, or the dot's screen point.
        tapCentre(app, "frame.cluster.locate")
        let recentred = waitUntil(10) {
            let p = dotPoint(app)
            return probe(app)["follow"] == "1" && abs(p.x - centre.x) < 3 && abs(p.y - centre.y) < 3
        }
        if !recentred { keepScreenshot("frame-dot-locate-missed-light") }
        XCTAssertTrue(recentred, "Center on my location did not bring the dot back to the centre \(centre) (probe: \(probe(app)))")
        XCTAssertTrue(element(app, "frame.strip.position").label.contains("0.00400"), "the strip does not show the dot's position")
    }

    func testTheMapTakesDragsBesideTheChrome() {
        let app = launchFrame()
        let cluster = element(app, "frame.cluster").frame
        let strip = element(app, "frame.strip").frame
        let tabs = element(app, "frame.tabbar").frame
        let window = app.windows.firstMatch.frame
        let places = [CGPoint(x: cluster.minX - 30, y: cluster.midY),
                      CGPoint(x: window.midX - 60, y: strip.maxY + 20),
                      CGPoint(x: window.midX - 60, y: tabs.minY - 20)]
        for p in places {
            let before = (probe(app)["cameraLat"] ?? "", probe(app)["cameraLng"] ?? "")
            point(app, p.x, p.y).press(forDuration: 0.05, thenDragTo: point(app, p.x - 80, p.y - 0.5))
            XCTAssertTrue(waitUntil(5) { (probe(app)["cameraLat"] ?? "", probe(app)["cameraLng"] ?? "") != before },
                          "a drag on bare map at \(p) did not move the camera")
        }
    }
}
