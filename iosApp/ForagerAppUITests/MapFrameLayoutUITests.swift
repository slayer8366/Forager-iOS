// The map frame's presence, placement inside the safe area, tabs, fullscreen, message bar and sheet (dispatch
// 2026-12-05-map-frame-ios; pre-build section 6, tests 1 to 3, 6, 8 and 9). Simulator-checked only.
import XCTest

final class MapFrameLayoutUITests: FrameUITestCase {
    override func setUp() {
        continueAfterFailure = false
        XCUIDevice.shared.orientation = .portrait
    }

    override func tearDown() {
        XCUIDevice.shared.orientation = .portrait
    }

    private let chrome = ["frame.map", "frame.strip", "frame.cluster", "frame.cluster.fullscreen", "frame.cluster.north",
                          "frame.cluster.locate", "frame.cluster.minimise", "frame.tabbar", "frame.tab.maps",
                          "frame.tab.journal", "frame.tab.tools"]

    private func assertChromeInsideSafeArea(_ app: XCUIApplication, _ orientation: String) {
        let safe = safeRect(app)
        if orientation == "portrait" {
            XCTAssertGreaterThan(safeArea(app).top, 0, "portrait: the probe reports no top inset; an iPhone 17 has one")
        }
        for id in chrome where id != "frame.map" {
            let e = element(app, id)
            XCTAssertTrue(e.waitForExistence(timeout: 10), "\(orientation): no \(id)")
            // The strip's and the tab bar's fills reach the screen's edges by design; what must be inside is their content.
            if id == "frame.strip" || id == "frame.tabbar" { continue }
            // The handle is 20 pt wide; Compose reports its frame widened to its 48 pt minimum touch area (the first run:
            // 48 wide in landscape, reaching 14 pt past the safe edge). Its own 20 pt box is what must be inside.
            if id == "frame.cluster.minimise" {
                let f = e.frame
                assertInside(CGRect(x: f.midX - 10, y: f.minY, width: 20, height: f.height), safe, "\(orientation): \(id)'s own 20 pt box")
                continue
            }
            assertInside(e.frame, safe, "\(orientation): \(id)")
        }
        assertInside(element(app, "frame.strip.content").frame, safe, "\(orientation): the strip's content")
        assertInside(element(app, "frame.tabbar.content").frame, safe, "\(orientation): the tab bar's items")
        XCTAssertGreaterThanOrEqual(element(app, "frame.cluster").frame.minY, element(app, "frame.strip").frame.maxY - 0.5,
                                    "\(orientation): the cluster reaches into the strip")
        XCTAssertLessThanOrEqual(element(app, "frame.cluster").frame.maxY, element(app, "frame.tabbar").frame.minY + 0.5,
                                 "\(orientation): the cluster reaches into the tab bar")
    }

    func testEveryElementIsPresentAndInsideTheSafeAreaInPortrait() {
        let app = launchFrame()
        for id in chrome { XCTAssertTrue(element(app, id).waitForExistence(timeout: 10), "no \(id)") }
        assertChromeInsideSafeArea(app, "portrait")
        // Map type and add are absent, not disabled, until there is something behind them (pre-build F6).
        XCTAssertFalse(element(app, "frame.cluster.mapType").exists)
        XCTAssertFalse(element(app, "frame.cluster.add").exists)
        keepScreenshot("frame-portrait-light")
    }

    /// Landscape (RECORD -362, -363): the rail in place of the tab bar, every control inside the safe area in both rotations.
    func testEveryElementIsInsideTheSafeAreaInLandscape() {
        let app = launchFrame()
        for orientation in [UIDeviceOrientation.landscapeLeft, .landscapeRight] {
            let name = orientation == .landscapeLeft ? "landscape left" : "landscape right"
            XCUIDevice.shared.orientation = orientation
            XCTAssertTrue(waitUntil(10) { safeArea(app).left > 0 || safeArea(app).right > 0 }, "\(name): the probe reports no side inset")
            RunLoop.current.run(until: Date().addingTimeInterval(1.5))
            let safe = safeRect(app)
            XCTAssertFalse(element(app, "frame.tabbar").exists, "\(name): a tab bar in landscape")
            for id in ["frame.strip", "frame.strip.content", "frame.cluster", "frame.cluster.fullscreen", "frame.cluster.north",
                       "frame.cluster.locate", "frame.rail.content", "frame.tab.maps", "frame.tab.journal", "frame.tab.tools"] {
                let e = element(app, id)
                XCTAssertTrue(e.waitForExistence(timeout: 10), "\(name): no \(id)")
                assertInside(e.frame, safe, "\(name): \(id)")
            }
            let f = element(app, "frame.cluster.minimise").frame
            assertInside(CGRect(x: f.midX - 10, y: f.minY, width: 20, height: f.height), safe, "\(name): the handle's own 20 pt box")
            XCTAssertLessThanOrEqual(element(app, "frame.cluster").frame.maxX, element(app, "frame.rail").frame.minX + 0.5, "\(name): the L reaches under the rail")
            keepScreenshot(orientation == .landscapeLeft ? "frame-landscape-light" : "frame-landscape-right-light")
        }
    }

    func testTabsSwitchAtEveryPointOfEachTab() {
        let app = launchFrame()
        let journal = element(app, "frame.tab.journal").frame
        let tools = element(app, "frame.tab.tools").frame
        let maps = element(app, "frame.tab.maps").frame
        for p in samplePoints(journal, window: app.windows.firstMatch.frame) {
            tap(app, at: p)
            XCTAssertTrue(element(app, "frame.page.journal").waitForExistence(timeout: 5), "Journal not shown after a touch at \(p) (probe: \(probe(app)))")
            XCTAssertFalse(element(app, "frame.cluster").exists, "the map's cluster still shown on Journal")
            tap(app, at: CGPoint(x: maps.midX, y: maps.midY))
            XCTAssertTrue(element(app, "frame.cluster").waitForExistence(timeout: 5))
        }
        for p in samplePoints(tools, window: app.windows.firstMatch.frame) {
            tap(app, at: p)
            XCTAssertTrue(element(app, "frame.page.tools").waitForExistence(timeout: 5), "Tools not shown after a touch at \(p) (probe: \(probe(app)))")
            XCTAssertFalse(element(app, "frame.strip").exists, "the map's strip still shown on Tools")
            tap(app, at: CGPoint(x: maps.midX, y: maps.midY))
            XCTAssertTrue(element(app, "frame.strip").waitForExistence(timeout: 5))
        }
        tap(app, at: CGPoint(x: journal.midX, y: journal.midY))
        XCTAssertTrue(element(app, "frame.page.journal").waitForExistence(timeout: 5))
        keepScreenshot("frame-journal-light")
        tap(app, at: CGPoint(x: tools.midX, y: tools.midY))
        XCTAssertTrue(element(app, "frame.page.tools").waitForExistence(timeout: 5))
        keepScreenshot("frame-tools-light")
    }

    func testFullscreenHidesTheTabBarAndTheClusterStaysAboveTheHomeIndicator() {
        let app = launchFrame()
        let tabTop = element(app, "frame.tabbar").frame.minY
        for p in samplePoints(element(app, "frame.cluster.fullscreen").frame, window: app.windows.firstMatch.frame) {
            tap(app, at: p)
            XCTAssertTrue(waitUntil(5) { !element(app, "frame.tabbar").exists }, "the tab bar stayed after a touch at \(p)")
            tapCentre(app, "frame.cluster.fullscreen")
            XCTAssertTrue(element(app, "frame.tabbar").waitForExistence(timeout: 5), "the tab bar did not come back")
        }
        tapCentre(app, "frame.cluster.fullscreen")
        XCTAssertTrue(waitUntil(5) { !element(app, "frame.tabbar").exists })
        let handle = element(app, "frame.cluster.minimise").frame
        let window = app.windows.firstMatch.frame
        point(app, handle.midX, handle.midY).press(forDuration: 0.8, thenDragTo: point(app, handle.midX, window.maxY - 6))
        RunLoop.current.run(until: Date().addingTimeInterval(1))
        // Compose's own layout from the probe; see MapFrameClusterUITests.testADragStopsAtTheStripAndAtTheTabBar.
        let bottom = probeDouble(app, "clusterBottom") ?? 9999
        XCTAssertLessThanOrEqual(bottom, Double(window.maxY - safeArea(app).bottom) + 0.5, "the cluster went into the home indicator")
        XCTAssertGreaterThan(bottom, Double(tabTop), "in fullscreen the cluster could not go lower than the tab bar's top")
        keepScreenshot("frame-fullscreen-light")
        tapCentre(app, "frame.cluster.fullscreen")
        XCTAssertTrue(element(app, "frame.tabbar").waitForExistence(timeout: 5))
        XCTAssertTrue(waitUntil(5) {
            let t = probeDouble(app, "tabTop") ?? -1
            return t > 0 && (probeDouble(app, "clusterBottom") ?? 9999) <= t + 0.5
        }, "out of fullscreen the cluster was not brought back above the tab bar (probe: \(probe(app)))")
    }

    func testAStickyMessageShowsAboveTheTabBarAndGoesOnDismiss() {
        let app = launchFrame([FrameLaunch.postSticky])
        let bar = element(app, "frame.message")
        XCTAssertTrue(bar.waitForExistence(timeout: 10), "no message bar")
        XCTAssertLessThanOrEqual(bar.frame.maxY, element(app, "frame.tabbar").frame.minY + 0.5, "the message bar is on the tab bar")
        assertInside(bar.frame, safeRect(app), "the message bar")
        RunLoop.current.run(until: Date().addingTimeInterval(11))
        XCTAssertTrue(bar.exists, "a message posted until dismissed went by itself")
        keepScreenshot("frame-message-light")
        tapCentre(app, "frame.message.dismiss")
        // Runs 48192803485 and 48227368824 found the bar's element still there 5 s after a tap on the ✕'s centre. On a miss
        // the probe says which: dismissTaps 0 (the touch never reached the handler), or 1 with message=none (the queue
        // emptied; the accessibility tree kept the bar), or 1 with the message still current (dismiss did not end it).
        let gone = waitUntil(5) { !element(app, "frame.message").exists }
        if !gone { keepScreenshot("frame-message-dismiss-missed-light") }
        XCTAssertTrue(gone, "Dismiss did not dismiss (probe: \(probe(app)))")
    }

    func testAShortMessageGoesByItself() {
        let app = launchFrame([FrameLaunch.postShort])
        // The app posts it five seconds after launch (FrameTestMode.kt).
        XCTAssertTrue(element(app, "frame.message").waitForExistence(timeout: 20), "no message bar")
        XCTAssertTrue(waitUntil(8) { !element(app, "frame.message").exists }, "a short message was still shown after 8 s")
    }

    func testTheSheetClosesOnASwipeDownAndOnTheScrim() {
        let app = launchFrame([FrameLaunch.showSheet])
        let sheet = element(app, "frame.sheet")
        XCTAssertTrue(sheet.waitForExistence(timeout: 10), "no sheet")
        XCTAssertTrue(element(app, "frame.sheet.grabber").exists, "no grabber")
        // While the sheet is up the frame under it is hidden from VoiceOver, so from the accessibility tree too.
        XCTAssertFalse(element(app, "frame.tabbar").exists, "the tab bar under the sheet is still reachable")
        XCTAssertFalse(element(app, "frame.cluster").exists, "the cluster under the sheet is still reachable")
        assertInside(element(app, "frame.sheet.content").frame, safeRect(app), "the sheet's content")
        keepScreenshot("frame-sheet-light")
        let s = sheet.frame
        // Ends on the screen: the first runs dragged to 300 pt below the sheet's top, past the screen's bottom, where the
        // touch is cancelled, not ended.
        let window = app.windows.firstMatch.frame
        point(app, s.midX, s.minY + 12).press(forDuration: 0.05, thenDragTo: point(app, s.midX, window.maxY - 6))
        XCTAssertTrue(waitUntil(5) { !element(app, "frame.sheet").exists }, "a swipe down did not close the sheet")
        XCTAssertEqual(probe(app)["sheetDismissed"], "1", "the caller was not told once")
        app.terminate()
        let again = launchFrame([FrameLaunch.showSheet])
        XCTAssertTrue(element(again, "frame.sheet").waitForExistence(timeout: 10))
        tap(again, at: CGPoint(x: again.windows.firstMatch.frame.midX, y: safeRect(again).minY + 80))
        XCTAssertTrue(waitUntil(5) { !element(again, "frame.sheet").exists }, "a tap on the scrim did not close the sheet")
    }

    /// The review's S3: a short fast flick down closes the sheet; the same distance dragged slowly does not.
    func testTheSheetClosesOnAFastFlickAndNotOnASlowShortDrag() {
        let app = launchFrame([FrameLaunch.showSheet])
        let sheet = element(app, "frame.sheet")
        XCTAssertTrue(sheet.waitForExistence(timeout: 10), "no sheet")
        var s = sheet.frame
        point(app, s.midX, s.minY + 12).press(forDuration: 0.05, thenDragTo: point(app, s.midX, s.minY + 32),
                                              withVelocity: .slow, thenHoldForDuration: 0.3)
        RunLoop.current.run(until: Date().addingTimeInterval(1.5))
        XCTAssertTrue(element(app, "frame.sheet").exists, "a slow 20 pt drag closed the sheet")
        s = element(app, "frame.sheet").frame
        point(app, s.midX, s.minY + 12).press(forDuration: 0.05, thenDragTo: point(app, s.midX, s.minY + 32),
                                              withVelocity: .fast, thenHoldForDuration: 0)
        XCTAssertTrue(waitUntil(5) { !element(app, "frame.sheet").exists }, "a fast 20 pt flick did not close the sheet")
        XCTAssertEqual(probe(app)["sheetDismissed"], "1", "the caller was not told once")
    }

    /// The review's S5: a message posted while a sheet is up waits, and shows (then goes by itself) once the sheet closes.
    func testAMessagePostedUnderASheetWaitsUntilItCloses() {
        let app = launchFrame([FrameLaunch.showSheet, FrameLaunch.postShort])
        XCTAssertTrue(element(app, "frame.sheet").waitForExistence(timeout: 10), "no sheet")
        // The message is posted five seconds after launch (FrameTestMode.kt), while the sheet is up; then 6 s more.
        RunLoop.current.run(until: Date().addingTimeInterval(11))
        XCTAssertFalse(element(app, "frame.message").exists, "the message showed under the sheet")
        tap(app, at: CGPoint(x: app.windows.firstMatch.frame.midX, y: safeRect(app).minY + 80))
        XCTAssertTrue(waitUntil(5) { !element(app, "frame.sheet").exists }, "the scrim did not close the sheet")
        XCTAssertTrue(element(app, "frame.message").waitForExistence(timeout: 5),
                      "the message did not show after the sheet closed (its 4 s may have run under the sheet)")
        XCTAssertTrue(waitUntil(8) { !element(app, "frame.message").exists }, "the short message did not go by itself")
    }

    /// Part 2's pre-build section 3: the frame is the default launch; only the probe's argument here, no map-frame.
    func testALaunchWithNoFrameArgumentShowsTheFrame() {
        let app = XCUIApplication()
        app.launchArguments = [FrameLaunch.probe, FrameLaunch.resetPlacement]
        app.launch()
        XCTAssertTrue(element(app, "frame.probe").waitForExistence(timeout: 60), "a launch without map-frame did not show the frame")
        XCTAssertTrue(element(app, "frame.cluster").waitForExistence(timeout: 10), "no cluster on the default launch")
    }

    /// Run alone, after app.yml sets the simulator dark with simctl (the first run set it with XCUIDevice.appearance and the
    /// app stayed light); skipped in the light run.
    func testScreenshotsInDark() {
        let app = launchFrame([FrameLaunch.postSticky])
        XCTAssertTrue(element(app, "frame.message").waitForExistence(timeout: 10))
        keepScreenshot("frame-portrait-dark")
        XCTAssertEqual(probe(app)["dark"], "1", "the frame did not take the dark appearance (probe: \(probe(app)))")
        tapCentre(app, "frame.tab.journal")
        XCTAssertTrue(element(app, "frame.page.journal").waitForExistence(timeout: 5))
        keepScreenshot("frame-journal-dark")
        tapCentre(app, "frame.tab.maps")
        tapCentre(app, "frame.cluster.minimise")
        XCTAssertTrue(element(app, "frame.cluster.restore").waitForExistence(timeout: 5))
        keepScreenshot("frame-minimised-dark")
        // Landscape in dark (the rail, the corner strip, the L restored).
        tapCentre(app, "frame.cluster.restore")
        XCUIDevice.shared.orientation = .landscapeLeft
        XCTAssertTrue(waitUntil(10) { safeArea(app).left > 0 || safeArea(app).right > 0 }, "not in landscape")
        RunLoop.current.run(until: Date().addingTimeInterval(1.5))
        XCTAssertTrue(element(app, "frame.rail").waitForExistence(timeout: 5), "no rail in landscape")
        keepScreenshot("frame-landscape-dark")
        XCUIDevice.shared.orientation = .portrait
    }
}
