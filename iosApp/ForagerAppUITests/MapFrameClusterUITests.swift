// The cluster's drag, bounds, kept placement, minimise and north (dispatch 2026-12-05-map-frame-ios; pre-build section 6,
// tests 4 and 5). Every drag is a long press then a drag on the handle, at screen coordinates. Simulator-checked only.
import XCTest

final class MapFrameClusterUITests: FrameUITestCase {
    override func setUp() {
        continueAfterFailure = false
        XCUIDevice.shared.orientation = .portrait
    }

    /// A long press on the handle, then a drag by (dx, dy) points.
    private func dragHandle(_ app: XCUIApplication, dx: CGFloat, dy: CGFloat) {
        let h = element(app, "frame.cluster.minimise").frame
        point(app, h.midX, h.midY).press(forDuration: 0.8, thenDragTo: point(app, h.midX + dx, h.midY + dy))
        RunLoop.current.run(until: Date().addingTimeInterval(1))
    }

    func testALongPressDragMovesTheClusterDownAndPastNinetySixPointsToTheLeft() {
        let app = launchFrame()
        let window = app.windows.firstMatch.frame
        waitForAStillCluster(app)
        let before = element(app, "frame.cluster").frame
        XCTAssertGreaterThan(before.midX, window.midX, "the cluster does not start on the right, as on Android")
        dragHandle(app, dx: 0, dy: 60)
        let lower = element(app, "frame.cluster").frame
        XCTAssertEqual(lower.midY - before.midY, 60, accuracy: 3, "the cluster did not follow the drag down")
        XCTAssertGreaterThan(lower.midX, window.midX, "a drag with no sideways move changed the side")
        dragHandle(app, dx: -80, dy: 0)
        XCTAssertGreaterThan(element(app, "frame.cluster").frame.midX, window.midX, "a sideways drag under 96 points changed the side")
        dragHandle(app, dx: -150, dy: 0)
        let left = element(app, "frame.cluster").frame
        XCTAssertLessThan(left.midX, window.midX, "a sideways drag past 96 points did not move the cluster to the left")
        assertInside(left, safeRect(app), "the cluster on the left")
        keepScreenshot("frame-cluster-left-light")
    }

    func testTheSideAndHeightAreKeptAcrossARelaunch() {
        let app = launchFrame()
        dragHandle(app, dx: -150, dy: 80)
        let placed = element(app, "frame.cluster").frame
        app.terminate()
        let again = launchFrame(resetPlacement: false)
        XCTAssertTrue(element(again, "frame.cluster").waitForExistence(timeout: 10))
        let restored = element(again, "frame.cluster").frame
        XCTAssertEqual(restored.midX, placed.midX, accuracy: 2, "the side was not kept")
        XCTAssertEqual(restored.midY, placed.midY, accuracy: 2, "the height was not kept")
    }

    /// The bounds are read from the probe (Compose's own layout): in the planted control's run (47598030443) the
    /// accessibility frames kept the cluster above the tab bar while it was under it. The drags end on the screen, 6 pt
    /// from its edge: a finger that leaves the screen cancels the touch.
    func testADragStopsAtTheStripAndAtTheTabBar() {
        let app = launchFrame()
        let window = app.windows.firstMatch.frame
        let h = element(app, "frame.cluster.minimise").frame
        point(app, h.midX, h.midY).press(forDuration: 0.8, thenDragTo: point(app, h.midX, window.maxY - 6))
        RunLoop.current.run(until: Date().addingTimeInterval(1))
        let tabTop = probeDouble(app, "tabTop") ?? -1
        let low = probeDouble(app, "clusterBottom") ?? 9999
        XCTAssertGreaterThan(tabTop, 0, "the probe reports no tab bar")
        XCTAssertLessThanOrEqual(low, tabTop + 0.5, "the cluster went under the tab bar (probe: \(probe(app)))")
        XCTAssertGreaterThan(low, tabTop - 4, "the cluster stopped short of the tab bar (probe: \(probe(app)))")
        let h2 = element(app, "frame.cluster.minimise").frame
        point(app, h2.midX, h2.midY).press(forDuration: 0.8, thenDragTo: point(app, h2.midX, window.minY + 6))
        RunLoop.current.run(until: Date().addingTimeInterval(1))
        let stripBottom = probeDouble(app, "stripBottom") ?? 9999
        let high = probeDouble(app, "clusterTop") ?? -1
        XCTAssertGreaterThanOrEqual(high, stripBottom - 0.5, "the cluster went into the strip (probe: \(probe(app)))")
        XCTAssertLessThan(high, stripBottom + 4, "the cluster stopped short of the strip (probe: \(probe(app)))")
    }

    func testMinimiseAndRestore() {
        let app = launchFrame()
        tapCentre(app, "frame.cluster.minimise")
        XCTAssertTrue(waitUntil(5) { !element(app, "frame.cluster").exists }, "the cluster stayed after Hide map controls")
        let restore = element(app, "frame.cluster.restore")
        XCTAssertTrue(restore.waitForExistence(timeout: 5), "no Show map controls handle")
        assertInside(restore.frame, safeRect(app), "the restore handle")
        keepScreenshot("frame-minimised-light")
        tapCentre(app, "frame.cluster.restore")
        XCTAssertTrue(element(app, "frame.cluster").waitForExistence(timeout: 5), "Show map controls did not bring it back")
    }

    func testResetToNorthTurnsTheMapBackToNorth() {
        let app = launchFrame()
        // The synthesized two-finger turn sometimes turns the map by a degree or so on a loaded runner (app 47812071020:
        // 1.1 degrees); it is tried up to three times. The check that matters, north restored, is unchanged.
        for _ in 0..<3 where abs(probeDouble(app, "bearing") ?? 0) <= 5 {
            element(app, "frame.map").rotate(CGFloat.pi / 3, withVelocity: 1)
            _ = waitUntil(3) { abs(probeDouble(app, "bearing") ?? 0) > 5 }
        }
        XCTAssertTrue(abs(probeDouble(app, "bearing") ?? 0) > 5, "the map did not turn (bearing \(probe(app)["bearing"] ?? "none"))")
        tapCentre(app, "frame.cluster.north")
        XCTAssertTrue(waitUntil(5) {
            let b = probeDouble(app, "bearing") ?? 99
            return b < 0.5 || b > 359.5
        }, "Reset orientation to north left the bearing at \(probe(app)["bearing"] ?? "none")")
    }

    /// The review's S8.1: as the first test of a run (plant run 47812009914) the drag read a 0.0 shift, the cluster's frame
    /// read before its first layout settled. Waits until two reads half a second apart agree, up to 10 s.
    private func waitForAStillCluster(_ app: XCUIApplication) {
        var last = element(app, "frame.cluster").frame
        let settled = waitUntil(10) {
            RunLoop.current.run(until: Date().addingTimeInterval(0.5))
            let now = element(app, "frame.cluster").frame
            defer { last = now }
            return now == last && now.height > 0
        }
        XCTAssertTrue(settled, "the cluster's frame did not settle (last \(last))")
    }
}
