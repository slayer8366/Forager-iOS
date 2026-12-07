// The landscape L (dispatch 2026-12-06-frame-part2-ios; pre-build section 2; Android's LandscapeLCluster): its shape, its
// side kept on the Dynamic Island's side across a turn, a drag kept apart from portrait, and the map's touches in the L's
// open corner. The pill slot is filled in test mode (frame-test-slots). Every touch at screen coordinates.
// Simulator-checked only.
import XCTest

final class MapFrameLandscapeUITests: XCTestCase {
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

    func testTheLStartsOnTheIslandSideInBothLandscapes() {
        let app = launchFrame([FrameLaunch.testSlots])
        turn(app, .landscapeLeft)
        XCTAssertEqual(clusterOnLeft(app), probe(app)["islandOnLeft"] == "true", "landscape left: not on the island side (probe: \(probe(app)))")
        turn(app, .landscapeRight)
        XCTAssertEqual(clusterOnLeft(app), probe(app)["islandOnLeft"] == "true", "landscape right: not on the island side (probe: \(probe(app)))")
        keepScreenshot("frame-landscape-l-other-light")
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
