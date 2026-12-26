// Step 6's frame seams (F-W; pre-build Labs/notes/ios-prebuild/2026-12-26-step6-waypoints.md, section 3.0): with nothing
// installed the bar keeps its rows and their bounds, so today's screenshots and size tests stay as they are; the "+" row is the
// bar's last row, after Layers, in portrait and in the landscape L, its bounds reported to the probe and to the map overlay;
// the overlay is under the chrome; a tap on empty map reaches the listeners and a tap on the bar does not. The test slots are
// filled under frame-test-waypoint-seams only (FrameTestMode.kt). Every touch at screen coordinates. Simulator-checked only.
import XCTest

final class MapFrameWaypointSeamsUITests: FrameUITestCase {
    private let seams = "frame-test-waypoint-seams"

    override func setUp() {
        continueAfterFailure = false
        XCUIDevice.shared.orientation = .portrait
    }

    override func tearDown() {
        XCUIDevice.shared.orientation = .portrait
    }

    private func turnToLandscape(_ app: XCUIApplication) {
        XCUIDevice.shared.orientation = .landscapeLeft
        XCTAssertTrue(waitUntil(10) { probe(app)["islandOnLeft"] == "true" || probe(app)["islandOnLeft"] == "false" },
                      "no island side in landscape (probe: \(probe(app)))")
        waitForAStillBar(app)
    }

    /// Waits until the bar's height in the probe and the locate row's frame stop changing: the bar at rest.
    private func waitForAStillBar(_ app: XCUIApplication) {
        var last = (probeDouble(app, "barHeight") ?? -1, element(app, "frame.cluster.locate").frame)
        let settled = waitUntil(10) {
            RunLoop.current.run(until: Date().addingTimeInterval(0.5))
            let now = (probeDouble(app, "barHeight") ?? -1, element(app, "frame.cluster.locate").frame)
            defer { last = now }
            return now.0 > 0 && now.0 == last.0 && now.1 == last.1 && now.1.height > 0
        }
        XCTAssertTrue(settled, "the bar did not come to rest (probe: \(probe(app)))")
    }

    /// The bar's rows with nothing installed: three, and Layers fourth while the probe says the row is shown.
    private func rowsWithoutAdd(_ app: XCUIApplication) -> Int { 3 + (probe(app)["layersRow"] == "1" ? 1 : 0) }

    /// The bar's height with [rows] rows: 4 at each end and 4 between in portrait; 48 apart with no spacing in the L.
    private func barHeight(_ rows: Int, landscape: Bool) -> Double {
        landscape ? Double(rows) * 48 : 8 + Double(rows) * 48 + Double(rows - 1) * 4
    }

    /// A probe value of four numbers, "left,top,right,bottom" in points, as a rectangle; nil for "none" or a bad value.
    private func probeRect(_ app: XCUIApplication, _ key: String) -> CGRect? {
        guard let v = probe(app)[key], v != "none" else { return nil }
        let n = v.split(separator: ",").compactMap { Double($0) }
        guard n.count == 4 else { return nil }
        return CGRect(x: n[0], y: n[1], width: n[2] - n[0], height: n[3] - n[1])
    }

    private func assertSameRect(_ a: CGRect?, _ b: CGRect, _ what: String, file: StaticString = #filePath, line: UInt = #line) {
        guard let a = a else { return XCTFail("\(what): no rectangle", file: file, line: line) }
        for (x, y) in [(a.minX, b.minX), (a.minY, b.minY), (a.maxX, b.maxX), (a.maxY, b.maxY)] {
            XCTAssertEqual(Double(x), Double(y), accuracy: 1, "\(what): \(a) is not \(b)", file: file, line: line)
        }
    }

    /// With nothing installed (the product's launch today): no add row, the rows 48 tall at their pitch (48 square away from
    /// the handle), the bar's height.
    private func checkTheBarWithNothingInstalled(_ app: XCUIApplication, landscape: Bool) {
        waitForAStillBar(app)
        let where_ = landscape ? "the L" : "portrait"
        XCTAssertFalse(element(app, "frame.cluster.add").exists, "\(where_): an add row is drawn with no installer")
        XCTAssertEqual(probe(app)["clusterAdd"], "none", "\(where_): the probe reports an add row (probe: \(probe(app)))")
        let rows = rowsWithoutAdd(app)
        XCTAssertEqual(probeDouble(app, "barHeight") ?? -1, barHeight(rows, landscape: landscape), accuracy: 0.5,
                       "\(where_): the bar's height is not \(rows) rows' (probe: \(probe(app)))")
        let fs = element(app, "frame.cluster.fullscreen").frame
        let north = element(app, "frame.cluster.north").frame
        let locate = element(app, "frame.cluster.locate").frame
        let pitch: CGFloat = landscape ? 48 : 52
        // A row beside the minimise handle reads narrower to XCUITest, on `app` too (app 51902617075: north 22 wide): Compose
        // on iOS gives each accessibility element the part of its bounds no later node covers, and takes the handle's bounds
        // widened to the minimum touch target (Compose UI 1.12.2, SemanticsOwner.getAllUncoveredSemanticsNodesToIntObjectMap,
        // touchBoundsInRoot). Such a row is measured on its inboard edge and its height; every other row is 48 square.
        let handle = element(app, "frame.cluster.minimise").frame
        let onRight = fs.midX > app.windows.firstMatch.frame.midX
        for (name, f) in [("fullscreen", fs), ("north", north), ("locate", locate)] {
            XCTAssertEqual(f.height, 48, accuracy: 0.5, "\(where_): the \(name) row is not 48 tall")
            if f.minY < handle.maxY - 0.5 && handle.minY < f.maxY - 0.5 {
                XCTAssertEqual(onRight ? f.minX : f.maxX, onRight ? fs.minX : fs.maxX, accuracy: 0.5,
                               "\(where_): the \(name) row's inboard edge is not the bar's (\(f), handle \(handle))")
                XCTAssertLessThanOrEqual(f.width, 48.5, "\(where_): the \(name) row is wider than 48")
            } else {
                XCTAssertEqual(f.width, 48, accuracy: 0.5, "\(where_): the \(name) row is not 48 wide (\(f), handle \(handle))")
            }
        }
        XCTAssertEqual(north.minY - fs.minY, pitch, accuracy: 0.5, "\(where_): the rows are not \(pitch) apart")
        XCTAssertEqual(locate.minY - north.minY, pitch, accuracy: 0.5, "\(where_): the rows are not \(pitch) apart")
    }

    func testWithNothingInstalledTheBarKeepsItsRowsAndHeightInPortrait() {
        let app = launchFrame()
        checkTheBarWithNothingInstalled(app, landscape: false)
    }

    func testWithNothingInstalledTheLKeepsItsRowsAndHeight() {
        let app = launchFrame()
        turnToLandscape(app)
        checkTheBarWithNothingInstalled(app, landscape: true)
    }

    /// Installed: the add row is the last row, 48 square, under locate (or Layers); its bounds in the probe and in the overlay's
    /// scope are its own frame; the overlay's mark over it is under the chrome, so a tap on the row reaches the row only.
    private func checkTheAddRow(_ app: XCUIApplication, landscape: Bool) {
        let where_ = landscape ? "the L" : "portrait"
        let add = element(app, "frame.cluster.add")
        XCTAssertTrue(add.waitForExistence(timeout: 10), "\(where_): no add row")
        waitForAStillBar(app)
        XCTAssertTrue(waitUntil(5) { probeRect(app, "testOverlayAdd") != nil }, "\(where_): the overlay has no add row's bounds (probe: \(probe(app)))")
        let rows = rowsWithoutAdd(app)
        let last = element(app, rows == 4 ? "frame.cluster.layers" : "frame.cluster.locate").frame
        let f = add.frame
        XCTAssertEqual(add.label, "UI test: add", "\(where_): the add row's label is not its installer's")
        XCTAssertEqual(f.width, 48, accuracy: 0.5, "\(where_): the add row is not 48 wide")
        XCTAssertEqual(f.height, 48, accuracy: 0.5, "\(where_): the add row is not 48 tall")
        XCTAssertEqual(f.minY - last.minY, landscape ? 48 : 52, accuracy: 0.5, "\(where_): the add row is not the row after the last")
        XCTAssertEqual(f.midX, last.midX, accuracy: 0.5, "\(where_): the add row is not in the bar's column")
        XCTAssertEqual(probeDouble(app, "barHeight") ?? -1, barHeight(rows + 1, landscape: landscape), accuracy: 0.5,
                       "\(where_): the add row did not add one row (probe: \(probe(app)))")
        assertSameRect(probeRect(app, "clusterAdd"), f, "\(where_): the probe's add row")
        assertSameRect(probeRect(app, "testOverlayAdd"), f, "\(where_): the overlay's add row")
        assertInside(f, safeRect(app), "\(where_): the add row")
        tap(app, at: CGPoint(x: f.midX, y: f.midY))
        XCTAssertTrue(waitUntil(5) { probe(app)["testAddTaps"] == "1" }, "\(where_): the add row's tap did not reach its installer (probe: \(probe(app)))")
        XCTAssertEqual(probe(app)["testOverlayTaps"], "0", "\(where_): the overlay's mark under the row took the tap: the overlay is over the chrome")
        XCTAssertEqual(probe(app)["testMapTaps"], "0", "\(where_): the add row's tap reached the map")
    }

    func testTheAddRowIsTheBarsLastRowAndItsBoundsReachTheProbeAndTheOverlay() {
        let app = launchFrame([seams])
        checkTheAddRow(app, landscape: false)
        keepScreenshot("frame-add-row-light")
    }

    func testInTheLTheAddRowIsTheLastRowAndItsBoundsReachTheProbeAndTheOverlay() {
        let app = launchFrame([seams])
        turnToLandscape(app)
        checkTheAddRow(app, landscape: true)
        keepScreenshot("frame-add-row-landscape-light")
    }

    /// A tap on the map with no layer under it reaches the listener (after the map's double-tap wait); a tap on the bar does
    /// not. The overlay's scope gives the camera's centre and its screen point, the window's centre.
    func testAnEmptyMapTapReachesTheListenerAndATapOnTheBarDoesNot() {
        let app = launchFrame([seams])
        let window = app.windows.firstMatch.frame
        XCTAssertTrue(waitUntil(10) { probe(app)["testCentre"] != nil && probe(app)["testCentrePoint"] != nil },
                      "the overlay gave no camera centre (probe: \(probe(app)))")
        // One read of the probe for both, so a moving camera cannot part them.
        XCTAssertTrue(waitUntil(10) {
            let d = probe(app)
            let c = (d["testCentre"] ?? "").split(separator: ",").compactMap { Double($0) }
            guard c.count == 2, let lat = Double(d["cameraLat"] ?? ""), let lng = Double(d["cameraLng"] ?? "") else { return false }
            return abs(c[0] - lat) < 1e-6 && abs(c[1] - lng) < 1e-6
        }, "the overlay's camera centre is not the camera's (probe: \(probe(app)))")
        let p = (probe(app)["testCentrePoint"] ?? "").split(separator: ",").compactMap { Double($0) }
        XCTAssertEqual(p.count, 2, "no screen point for the camera's centre (probe: \(probe(app)))")
        if p.count == 2 {
            XCTAssertEqual(p[0], Double(window.midX), accuracy: 1, "the centre's screen point is not the window's centre")
            XCTAssertEqual(p[1], Double(window.midY), accuracy: 1, "the centre's screen point is not the window's centre")
        }
        tap(app, at: CGPoint(x: window.midX - 60, y: window.midY + 40))
        XCTAssertTrue(waitUntil(5) { probe(app)["testMapTaps"] == "1" }, "an empty map tap did not reach the listener (probe: \(probe(app)))")
        tapCentre(app, "frame.cluster.north")
        RunLoop.current.run(until: Date().addingTimeInterval(1.5))
        XCTAssertEqual(probe(app)["testMapTaps"], "1", "a tap on the bar reached the map's listener")
    }
}
