// The landscape L (dispatch 2026-12-06-frame-part2-ios; pre-build section 2; Android's LandscapeLCluster): its shape, its
// side on the screen's left in both landscapes (RECORD -363, replacing part 2's island side), its limits, a drag kept apart
// from portrait, and the map's touches in the L's open corner. The pill slot is filled in test mode (frame-test-slots). Every touch at screen coordinates.
// Simulator-checked only.
import XCTest

final class MapFrameLandscapeUITests: FrameUITestCase {
    override func setUp() {
        continueAfterFailure = false
        XCUIDevice.shared.orientation = .portrait
    }

    override func tearDown() {
        XCUIDevice.shared.orientation = .portrait
    }

    private func turn(_ app: XCUIApplication, _ orientation: UIDeviceOrientation) {
        XCUIDevice.shared.orientation = orientation
        XCTAssertTrue(waitUntil(10) { probe(app)["islandOnLeft"] == "true" || probe(app)["islandOnLeft"] == "false" },
                      "no island side in landscape (probe: \(probe(app)))")
        RunLoop.current.run(until: Date().addingTimeInterval(1.5))
    }

    private func clusterOnLeft(_ app: XCUIApplication) -> Bool {
        element(app, "frame.cluster.fullscreen").frame.midX < app.windows.firstMatch.frame.midX
    }

    func testTheLShapeBarAboveThePillItsOuterEndFlush() {
        let app = launchFrame([FrameLaunch.testSlots])
        turn(app, .landscapeLeft)
        let fs = element(app, "frame.cluster.fullscreen").frame
        let north = element(app, "frame.cluster.north").frame
        let locate = element(app, "frame.cluster.locate").frame
        let record = element(app, "frame.test.lpill.record").frame
        let back = element(app, "frame.test.lpill.return").frame
        XCTAssertEqual(fs.width, 48, accuracy: 0.5)
        XCTAssertEqual(north.minY, fs.maxY, accuracy: 0.5, "the bar's rows are not 48 apart with no spacing")
        XCTAssertEqual(locate.minY, north.maxY, accuracy: 0.5, "the bar's rows are not 48 apart with no spacing")
        XCTAssertEqual(record.minY - locate.maxY, 8, accuracy: 0.5, "the pill is not 8 pt under the bar")
        XCTAssertEqual(record.midX, fs.midX, accuracy: 0.5, "Record is not under the bar's column")
        if clusterOnLeft(app) {
            XCTAssertGreaterThan(back.minX, record.minX, "Return is not inboard")
        } else {
            XCTAssertLessThan(back.maxX, record.maxX, "Return is not inboard")
        }
        assertInside(record.union(fs), safeRect(app), "the L")
        keepScreenshot("frame-landscape-l-light")
    }

    /// RECORD -363 (the owner: "As Android today: same in both rotations"): the L starts on the screen's left and keeps a
    /// fixed screen side, the rail on the right and the strip top-right; the two landscapes look the same, every control
    /// inside the safe area (clear of the island) in each.
    func testTheLStartsOnTheLeftAndBothLandscapesLookTheSame() {
        let app = launchFrame([FrameLaunch.testSlots])
        let ids = ["frame.cluster.fullscreen", "frame.cluster.locate", "frame.test.lpill.record", "frame.strip", "frame.rail",
                   "frame.tab.tools", "frame.tab.journal", "frame.tab.maps"]
        var seen: [[String: CGRect]] = []
        for orientation in [UIDeviceOrientation.landscapeLeft, .landscapeRight] {
            turn(app, orientation)
            let name = orientation == .landscapeLeft ? "landscape left" : "landscape right"
            XCTAssertTrue(clusterOnLeft(app), "\(name): the L is not on the screen's left (probe: \(probe(app)))")
            let safe = safeRect(app)
            var frames: [String: CGRect] = [:]
            for id in ids {
                let e = element(app, id)
                XCTAssertTrue(e.waitForExistence(timeout: 5), "\(name): no \(id)")
                frames[id] = e.frame
                if id != "frame.rail" { assertInside(e.frame, safe, "\(name): \(id)") }
            }
            seen.append(frames)
        }
        for id in ids {
            let a = seen[0][id]!, b = seen[1][id]!
            XCTAssertEqual(a.minX, b.minX, accuracy: 0.5, "\(id) moved sideways between the two landscapes: \(a) and \(b)")
            XCTAssertEqual(a.width, b.width, accuracy: 0.5, "\(id) changed width between the two landscapes: \(a) and \(b)")
        }
        keepScreenshot("frame-landscape-l-other-light")
    }

    /// The planner's Q3 call: on the left, with no strip above it, the L goes up to the safe top and the usual 8 pt; down to
    /// the safe bottom (no tab bar in landscape). Compose's own layout from the probe.
    func testOnTheLeftTheLStopsAtTheSafeTopAndAtTheSafeBottom() {
        let app = launchFrame([FrameLaunch.testSlots])
        turn(app, .landscapeLeft)
        let window = app.windows.firstMatch.frame
        var h = element(app, "frame.cluster.minimise").frame
        point(app, h.midX, h.midY).press(forDuration: 0.8, thenDragTo: point(app, h.midX, window.minY + 4))
        RunLoop.current.run(until: Date().addingTimeInterval(1))
        let top = probeDouble(app, "clusterTop") ?? -1
        XCTAssertEqual(top, Double(safeArea(app).top) + 8, accuracy: 1, "the L's top did not stop at the safe top and 8 pt (probe: \(probe(app)))")
        h = element(app, "frame.cluster.minimise").frame
        point(app, h.midX, h.midY).press(forDuration: 0.8, thenDragTo: point(app, h.midX, window.maxY - 6))
        RunLoop.current.run(until: Date().addingTimeInterval(1))
        let bottom = probeDouble(app, "clusterBottom") ?? 9999
        XCTAssertLessThanOrEqual(bottom, Double(window.maxY - safeArea(app).bottom) + 0.5, "the L went into the home indicator (probe: \(probe(app)))")
        XCTAssertGreaterThan(bottom, Double(window.maxY - safeArea(app).bottom) - 4, "the L stopped short of the safe bottom (probe: \(probe(app)))")
    }

    func testALandscapeDragIsKeptAcrossARelaunchAndApartFromPortrait() {
        let app = launchFrame([FrameLaunch.testSlots])
        turn(app, .landscapeLeft)
        let wasLeft = clusterOnLeft(app)
        let h = element(app, "frame.cluster.minimise").frame
        point(app, h.midX, h.midY).press(forDuration: 0.8, thenDragTo: point(app, h.midX + (wasLeft ? 200 : -200), h.midY))
        RunLoop.current.run(until: Date().addingTimeInterval(1))
        XCTAssertNotEqual(clusterOnLeft(app), wasLeft, "the drag did not move the L to the other side")
        app.terminate()
        let again = launchFrame([FrameLaunch.testSlots], resetPlacement: false)
        turn(again, .landscapeLeft)
        XCTAssertNotEqual(clusterOnLeft(again), wasLeft, "the landscape side was not kept")
        XCUIDevice.shared.orientation = .portrait
        RunLoop.current.run(until: Date().addingTimeInterval(1.5))
        XCTAssertFalse(clusterOnLeft(again), "portrait took the landscape drag; it starts on the right")
    }

    func testTheMapTakesADragBesideTheBarAboveReturn() {
        let app = launchFrame([FrameLaunch.testSlots])
        turn(app, .landscapeLeft)
        let back = element(app, "frame.test.lpill.return").frame
        let fs = element(app, "frame.cluster.fullscreen").frame
        let p = CGPoint(x: back.midX, y: fs.midY)
        let before = (probe(app)["cameraLat"] ?? "", probe(app)["cameraLng"] ?? "")
        point(app, p.x, p.y).press(forDuration: 0.05, thenDragTo: point(app, p.x, p.y + 60))
        XCTAssertTrue(waitUntil(5) { (probe(app)["cameraLat"] ?? "", probe(app)["cameraLng"] ?? "") != before },
                      "a drag in the L's open corner at \(p) did not move the map")
    }
}
