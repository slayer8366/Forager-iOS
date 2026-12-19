// The seams step 2 and step 4 build on (dispatch 2026-12-06-frame-part2-ios; pre-build 1.6): the strip's three-dot button
// and its panel, the evening lines, the Journal's content, the two-height sheet and the share sheet. The slots are filled
// in test mode only (launch argument frame-test-slots). Every touch at screen coordinates. Simulator-checked only.
import XCTest

final class MapFrameSeamsUITests: FrameUITestCase {
    override func setUp() {
        continueAfterFailure = false
        XCUIDevice.shared.orientation = .portrait
    }

    /// The button's own 36 pt square, centred where Compose reports it (Compose widens a small control's frame to 48).
    private func quickSettingsSquare(_ app: XCUIApplication) -> CGRect {
        let f = element(app, "frame.strip.quickSettings").frame
        return CGRect(x: f.midX - 18, y: f.midY - 18, width: 36, height: 36)
    }

    func testTheThreeDotButtonIs36PointsInTheStripAndOpensItsPanelAtEveryPoint() {
        let app = launchFrame([FrameLaunch.testSlots])
        XCTAssertTrue(element(app, "frame.strip.quickSettings").waitForExistence(timeout: 10), "no three-dot button")
        XCTAssertEqual(probeDouble(app, "quickSettingsWidth") ?? -1, 36, accuracy: 0.5, "the button is not 36 pt wide")
        XCTAssertEqual(probeDouble(app, "quickSettingsHeight") ?? -1, 36, accuracy: 0.5, "the button is not 36 pt tall")
        let square = quickSettingsSquare(app)
        assertInside(square, element(app, "frame.strip").frame, "the button's square in the strip")
        assertInside(square, safeRect(app), "the button's square")
        let window = app.windows.firstMatch.frame
        for p in samplePoints(square, window: window) {
            tap(app, at: p)
            XCTAssertTrue(element(app, "frame.quickSettings.panel").waitForExistence(timeout: 5), "no panel after a touch at \(p)")
            tap(app, at: CGPoint(x: window.midX - 60, y: window.midY + 40))
            XCTAssertTrue(waitUntil(5) { !element(app, "frame.quickSettings.panel").exists }, "a tap on the map did not close the panel")
        }
        // The review's S7: the button takes touches across a 44 pt square around the 36 pt one it draws; a touch 20 pt from
        // its centre on each side (inside 44, outside 36) opens the panel.
        XCTAssertEqual(probeDouble(app, "quickSettingsHit") ?? -1, 44, accuracy: 0.5, "the hit square is not 44 pt")
        for (dx, dy) in [(20.0, 0.0), (-20.0, 0.0), (0.0, 20.0), (0.0, -20.0)] {
            let p = CGPoint(x: square.midX + CGFloat(dx), y: square.midY + CGFloat(dy))
            tap(app, at: p)
            XCTAssertTrue(element(app, "frame.quickSettings.panel").waitForExistence(timeout: 5), "no panel after a touch at \(p), at the 44 pt square's edge")
            tap(app, at: CGPoint(x: window.midX - 60, y: window.midY + 40))
            XCTAssertTrue(waitUntil(5) { !element(app, "frame.quickSettings.panel").exists }, "a tap on the map did not close the panel")
        }
        tap(app, at: CGPoint(x: square.midX, y: square.midY))
        let panel = element(app, "frame.quickSettings.panel")
        XCTAssertTrue(panel.waitForExistence(timeout: 5))
        XCTAssertGreaterThanOrEqual(panel.frame.minY, square.maxY - 0.5, "the panel does not hang below the button")
        assertInside(panel.frame, safeRect(app), "the panel")
        XCTAssertLessThanOrEqual(panel.frame.width, 320.5, "the panel is wider than 320 pt")
        keepScreenshot("frame-quick-settings-light")
        tapCentre(app, "frame.test.panelClose")
        XCTAssertTrue(waitUntil(5) { !element(app, "frame.quickSettings.panel").exists }, "the panel's own close did not close it")
    }

    func testAnEveningLineSitsUnderThePositionInTheStrip() {
        let app = launchFrame([FrameLaunch.testSlots])
        let line = element(app, "frame.test.evening")
        XCTAssertTrue(line.waitForExistence(timeout: 10), "no evening line")
        XCTAssertGreaterThanOrEqual(line.frame.minY, element(app, "frame.strip.readout").frame.maxY - 0.5, "the evening line is not under the readout line")
        assertInside(line.frame, element(app, "frame.strip.content").frame, "the evening line")
    }

    func testTheJournalsContentSitsUnderItsTitleAndAboveTheTabBar() {
        let app = launchFrame([FrameLaunch.testSlots])
        tapCentre(app, "frame.tab.journal")
        let content = element(app, "frame.test.journal")
        XCTAssertTrue(content.waitForExistence(timeout: 5), "no Journal content")
        XCTAssertGreaterThanOrEqual(content.frame.minY, element(app, "frame.page.journal.title").frame.maxY - 0.5, "the content is over the title")
        XCTAssertLessThanOrEqual(probeDouble(app, "journalContentBottom") ?? 9999, probeDouble(app, "tabTop") ?? -1,
                                 "the content's room reaches under the tab bar (probe: \(probe(app)))")
        keepScreenshot("frame-journal-content-light")
    }

    func testTheTwoHeightSheetOpensAtHalfGoesToFullAndBackAndCloses() {
        let app = launchFrame([FrameLaunch.showTallSheet])
        XCTAssertTrue(element(app, "frame.sheet").waitForExistence(timeout: 10), "no sheet")
        let window = app.windows.firstMatch.frame
        XCTAssertTrue(waitUntil(5) { abs((probeDouble(app, "sheetTop") ?? -1) - Double(window.height / 2)) < 2 },
                      "the sheet did not open at half (probe: \(probe(app)))")
        keepScreenshot("frame-sheet-half-light")
        let full = Double(safeArea(app).top) + 16
        var top = CGFloat(probeDouble(app, "sheetTop") ?? 0)
        point(app, window.midX, top + 12).press(forDuration: 0.05, thenDragTo: point(app, window.midX, top - 300),
                                                withVelocity: .slow, thenHoldForDuration: 0.3)
        XCTAssertTrue(waitUntil(5) { abs((probeDouble(app, "sheetTop") ?? -1) - full) < 2 }, "the sheet did not rest at full (probe: \(probe(app)))")
        keepScreenshot("frame-sheet-full-light")
        top = CGFloat(probeDouble(app, "sheetTop") ?? 0)
        point(app, window.midX, top + 12).press(forDuration: 0.05, thenDragTo: point(app, window.midX, top + 300),
                                                withVelocity: .slow, thenHoldForDuration: 0.3)
        XCTAssertTrue(waitUntil(5) { abs((probeDouble(app, "sheetTop") ?? -1) - Double(window.height / 2)) < 2 },
                      "the sheet did not come back to half (probe: \(probe(app)))")
        top = CGFloat(probeDouble(app, "sheetTop") ?? 0)
        point(app, window.midX, top + 12).press(forDuration: 0.05, thenDragTo: point(app, window.midX, window.maxY - 6),
                                                withVelocity: .slow, thenHoldForDuration: 0.3)
        XCTAssertTrue(waitUntil(5) { !element(app, "frame.sheet").exists }, "a drag down from half did not close the sheet")
    }

    /// The share sheet comes up with its content, and one tap outside it cancels it (app 50477166012: the old drag began 21 pt
    /// above the card, on the sheet's dismiss region, and UIKit cancelled the touch, so nothing closed). The tap is at
    /// (100, 300): only the map holds that point in the kept hierarchy (the strip ends at y 116, the cluster starts at x 346,
    /// the card's top is at y 498), and a single tap on the map does nothing in the frame (MapFrame.kt:140, no map-click
    /// handler; follow ends only on a camera moved by a gesture, FrameMap.kt:101-104). On this iOS a tap on the dismiss
    /// region also reaches the view beneath (seen in the Journal, app 50311004398), so the point must be one the app ignores.
    /// Through the tap helper, one tap, no retry of the test's own.
    func testTheShareSheetIsShownForAFileAndItsCancelIsReported() {
        let app = launchFrame([FrameLaunch.shareFile])
        XCTAssertTrue(waitUntil(20) { probe(app)["shareShown"] == "1" }, "the share sheet was not presented (probe: \(probe(app)))")
        // A guard, as the Journal's share tests: the sheet's own content (its Copy cell, or its caption naming the file), up to
        // 30 s, one look a second (app 50236824111 saw a sheet blank for about 14 s).
        let deadline = Date().addingTimeInterval(30)
        var shown = shareSheetContentShows(app)
        while !shown && Date() < deadline {
            RunLoop.current.run(until: Date().addingTimeInterval(1))
            shown = shareSheetContentShows(app)
        }
        guard shown else {
            XCTFail("sheet presented, content never showed in 30 s (probe: \(probe(app)))")
            return
        }
        keepScreenshot("frame-share-sheet-light")
        // PLANT F1 (the Journal coder's 19ece80): the dismissal tap removed; the sheet stays up.
        _ = Self.shareDismissPoint
        XCTAssertTrue(waitUntil(10) { probe(app)["shareResult"] == "CANCELLED" },
                      "the cancel was not reported after one tap at (100, 300) (probe: \(probe(app)))")
    }

    /// Outside the share sheet's card, on the map alone.
    private static let shareDismissPoint = CGPoint(x: 100, y: 300)

    private func shareSheetContentShows(_ app: XCUIApplication) -> Bool {
        if app.cells["Copy"].exists { return true }
        let caption = app.otherElements["LP.CaptionBar.TopCaption"]
        return caption.exists && caption.label.contains("frame-share-test")
    }

    /// The panel above the cluster (Android's DropdownMenu is a popup over all map chrome, MapQuickSettings.kt:248), with
    /// step 2's real panel (the default launch), whose corner meets the cluster's top button in portrait: a coordinate tap on
    /// that button never presses it while the panel is open (the tab bar stays: no fullscreen). Where the tap is outside the
    /// panel it closes the panel; inside the panel's bounds it is the panel's, as inside Android's menu.
    func testATapOnTheClusterUnderTheOpenPanelClosesThePanelOnly() { tapOnTheClusterWithThePanelOpen(.portrait) }

    /// The same in landscape, with the L on the left and the panel at the top right: the tap on the L's fullscreen button
    /// closes the panel and presses nothing (the rail stays: no fullscreen).
    func testATapOnTheLWithThePanelOpenClosesThePanelOnlyInLandscape() { tapOnTheClusterWithThePanelOpen(.landscapeLeft) }

    private func tapOnTheClusterWithThePanelOpen(_ orientation: UIDeviceOrientation) {
        XCUIDevice.shared.orientation = orientation
        let app = launchFrame()
        if orientation.isLandscape {
            XCTAssertTrue(waitUntil(10) { safeArea(app).left > 0 || safeArea(app).right > 0 }, "not in landscape")
            RunLoop.current.run(until: Date().addingTimeInterval(1.5))
        }
        let bar = orientation.isLandscape ? "frame.rail" : "frame.tabbar"
        let fs = element(app, "frame.cluster.fullscreen").frame
        tapCentre(app, "frame.strip.quickSettings")
        let panel = element(app, "frame.quickSettings.panel")
        XCTAssertTrue(panel.waitForExistence(timeout: 5), "no panel")
        let p = CGPoint(x: fs.midX, y: fs.midY)
        let insidePanel = panel.frame.contains(p)
        print("PANEL panel \(panel.frame), fullscreen \(fs), tap \(p) inside the panel: \(insidePanel)")
        tap(app, at: p)
        RunLoop.current.run(until: Date().addingTimeInterval(1))
        XCTAssertTrue(element(app, bar).exists || element(app, "frame.quickSettings.panel").exists,
                      "the tap pressed fullscreen through the open panel")
        if !insidePanel {
            XCTAssertTrue(waitUntil(5) { !element(app, "frame.quickSettings.panel").exists }, "the tap on the cluster did not close the panel")
            XCTAssertTrue(element(app, bar).exists, "the tap pressed fullscreen under the panel's closer")
        }
        keepScreenshot(orientation.isLandscape ? "frame-panel-and-l-landscape-light" : "frame-panel-over-cluster-light")
        XCUIDevice.shared.orientation = .portrait
    }
}
