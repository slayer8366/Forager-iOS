// The landscape arrangement (dispatch 2026-12-08 landscape strip; pre-build docs/audits/2026-12-08-landscape-strip-ios.md,
// RECORD -362, -363): Android's today, the same in both landscapes. The side rail on the screen's right (Tools, Journal, Maps
// from the top), the strip in the top-right corner beside it at the width its readouts need, the navigation card at the
// bottom of the strip's column, the message bar clear of the rail, a turn keeping what was open, and the one readout line in
// portrait too. Every touch at screen coordinates. Simulator-checked only.
import XCTest

final class MapFrameRailUITests: XCTestCase {
    override func setUp() {
        continueAfterFailure = false
        XCUIDevice.shared.orientation = .portrait
    }

    override func tearDown() {
        XCUIDevice.shared.orientation = .portrait
    }

    /// Turns to [orientation] and waits for the landscape layout (the rail) or the portrait one (the tab bar).
    private func turn(_ app: XCUIApplication, _ orientation: UIDeviceOrientation) {
        XCUIDevice.shared.orientation = orientation
        let landscape = orientation.isLandscape
        XCTAssertTrue(waitUntil(10) {
            let s = safeArea(app)
            return landscape ? (s.left > 0 || s.right > 0) : s.top > 0
        }, "the safe area did not turn to \(orientation.rawValue) (probe: \(probe(app)))")
        RunLoop.current.run(until: Date().addingTimeInterval(1.5))
    }

    private let landscapes: [(UIDeviceOrientation, String)] = [(.landscapeLeft, "landscape left"), (.landscapeRight, "landscape right")]

    func testTheRailIsOnTheRightWithToolsJournalMapsFromTheTopInBothLandscapes() {
        let app = launchFrame()
        for (orientation, name) in landscapes {
            turn(app, orientation)
            let window = app.windows.firstMatch.frame
            let rail = element(app, "frame.rail")
            XCTAssertTrue(rail.waitForExistence(timeout: 5), "\(name): no rail")
            XCTAssertFalse(element(app, "frame.tabbar").exists, "\(name): the tab bar is still shown")
            XCTAssertGreaterThan(rail.frame.minX, window.midX, "\(name): the rail is not on the screen's right")
            XCTAssertEqual(rail.frame.maxX, window.maxX, accuracy: 0.5, "\(name): the rail's surface does not reach the screen's edge")
            let tools = element(app, "frame.tab.tools").frame, journal = element(app, "frame.tab.journal").frame
            let maps = element(app, "frame.tab.maps").frame
            XCTAssertLessThan(tools.midY, journal.midY, "\(name): Tools is not above Journal")
            XCTAssertLessThan(journal.midY, maps.midY, "\(name): Journal is not above Maps")
            for (id, f) in [("Tools", tools), ("Journal", journal), ("Maps", maps)] {
                XCTAssertGreaterThanOrEqual(f.width, 44, "\(name): \(id) is narrower than 44 pt")
                XCTAssertGreaterThanOrEqual(f.height, 44, "\(name): \(id) is shorter than 44 pt")
                assertInside(f, safeRect(app), "\(name): \(id)")
            }
            XCTAssertTrue(element(app, "frame.tab.maps").isSelected, "\(name): Maps is not selected")
            XCTAssertFalse(element(app, "frame.tab.journal").isSelected, "\(name): Journal is selected on the map")
            for p in samplePoints(journal, window: window) {
                tap(app, at: p)
                XCTAssertTrue(element(app, "frame.page.journal").waitForExistence(timeout: 5), "\(name): Journal not shown after a touch at \(p)")
                XCTAssertTrue(element(app, "frame.tab.journal").isSelected, "\(name): Journal is not selected on its page")
                XCTAssertTrue(element(app, "frame.rail").exists, "\(name): the rail went on the Journal page")
                tap(app, at: CGPoint(x: maps.midX, y: maps.midY))
                XCTAssertTrue(element(app, "frame.cluster").waitForExistence(timeout: 5), "\(name): Maps did not come back")
            }
            keepScreenshot("frame-rail-\(orientation == .landscapeLeft ? "left" : "right")-light")
        }
        // Fullscreen on the map hides the rail, as it hides Android's.
        tapCentre(app, "frame.cluster.fullscreen")
        XCTAssertTrue(waitUntil(5) { !element(app, "frame.rail").exists }, "fullscreen left the rail")
        tapCentre(app, "frame.cluster.fullscreen")
        XCTAssertTrue(element(app, "frame.rail").waitForExistence(timeout: 5), "the rail did not come back out of fullscreen")
    }

    func testTheStripSitsTopRightBesideTheRailAtTheWidthItsReadoutsNeed() {
        let app = launchFrame([FrameLaunch.testSlots])
        for (orientation, name) in landscapes {
            turn(app, orientation)
            let safe = safeRect(app)
            let strip = element(app, "frame.strip").frame
            let rail = element(app, "frame.rail").frame
            let cluster = element(app, "frame.cluster").frame
            XCTAssertLessThanOrEqual(strip.maxX, rail.minX + 0.5, "\(name): the strip reaches under the rail")
            XCTAssertGreaterThan(strip.minX, safe.midX - strip.width, "\(name): the strip is not in the right-hand corner")
            XCTAssertLessThan(strip.minY, safe.minY + 16, "\(name): the strip is not at the top")
            assertInside(strip, safe, "\(name): the strip")
            XCTAssertGreaterThanOrEqual(strip.minX, cluster.maxX, "\(name): the strip reaches over the L's column")
            assertInside(element(app, "frame.strip.position").frame, strip, "\(name): the coordinates")
            assertInside(element(app, "frame.strip.quickSettings").frame.insetBy(dx: 4, dy: 4), strip, "\(name): the three-dot button")
            XCTAssertEqual(probe(app)["stripShade"], "pill", "\(name): the strip is not in the pill's lighter shade (probe: \(probe(app)))")
            keepScreenshot("frame-strip-\(orientation == .landscapeLeft ? "left" : "right")-light")
        }
    }

    func testTheNavigationCardSitsAtTheBottomOfTheStripsColumnInLandscapeAndInTheStripInPortrait() {
        let app = launchFrame([FrameLaunch.topCard])
        let card = element(app, "frame.topCard")
        XCTAssertTrue(card.waitForExistence(timeout: 10), "no top card")
        assertInside(card.frame, element(app, "frame.strip").frame, "portrait: the card")
        for (orientation, name) in landscapes {
            turn(app, orientation)
            let window = app.windows.firstMatch.frame
            let strip = element(app, "frame.strip").frame
            let c = element(app, "frame.topCard").frame
            XCTAssertEqual(c.minX, strip.minX, accuracy: 0.5, "\(name): the card is not in the strip's column")
            XCTAssertEqual(c.width, strip.width, accuracy: 0.5, "\(name): the card is not the strip's width")
            XCTAssertGreaterThan(c.minY, strip.maxY, "\(name): the card is not below the strip")
            XCTAssertLessThanOrEqual(c.maxY, window.maxY - safeArea(app).bottom + 0.5, "\(name): the card reaches into the home indicator")
            XCTAssertGreaterThan(c.maxY, window.maxY - safeArea(app).bottom - 24, "\(name): the card is not at the bottom")
            keepScreenshot("frame-nav-card-\(orientation == .landscapeLeft ? "left" : "right")-light")
        }
    }

    func testTheMessageBarStaysClearOfTheRailInLandscape() {
        let app = launchFrame([FrameLaunch.postSticky])
        XCTAssertTrue(element(app, "frame.message").waitForExistence(timeout: 10), "no message bar")
        for (orientation, name) in landscapes {
            turn(app, orientation)
            let bar = element(app, "frame.message").frame
            XCTAssertLessThanOrEqual(bar.maxX, element(app, "frame.rail").frame.minX + 0.5, "\(name): the message bar is over the rail")
            assertInside(bar, safeRect(app), "\(name): the message bar")
        }
    }

    func testATurnKeepsThePanelTheSheetAndTheMinimisedCluster() {
        let app = launchFrame([FrameLaunch.testSlots])
        tapCentre(app, "frame.strip.quickSettings")
        XCTAssertTrue(element(app, "frame.quickSettings.panel").waitForExistence(timeout: 5), "no panel")
        turn(app, .landscapeLeft)
        XCTAssertTrue(element(app, "frame.quickSettings.panel").exists, "the turn closed the panel")
        tapCentre(app, "frame.test.panelClose")
        XCTAssertTrue(waitUntil(5) { !element(app, "frame.quickSettings.panel").exists })
        tapCentre(app, "frame.cluster.minimise")
        XCTAssertTrue(element(app, "frame.cluster.restore").waitForExistence(timeout: 5), "no restore handle")
        turn(app, .portrait)
        XCTAssertTrue(element(app, "frame.cluster.restore").exists, "the turn brought the minimised cluster back")
        app.terminate()
        let again = launchFrame([FrameLaunch.showSheet])
        XCTAssertTrue(element(again, "frame.sheet").waitForExistence(timeout: 10), "no sheet")
        turn(again, .landscapeRight)
        XCTAssertTrue(element(again, "frame.sheet").exists, "the turn closed the sheet")
        XCTAssertLessThanOrEqual(element(again, "frame.sheet").frame.width, 640.5, "the landscape sheet is wider than 640 pt")
        XCTAssertEqual(element(again, "frame.sheet").frame.midX, again.windows.firstMatch.frame.midX, accuracy: 1, "the landscape sheet is not centred")
        XCTAssertEqual(probe(again)["sheetDismissed"], "0", "the turn told the caller the sheet closed")
    }

    func testThePortraitStripShowsItsReadoutsOnOneLine() {
        let app = launchFrame()
        let position = element(app, "frame.strip.position")
        XCTAssertTrue(position.waitForExistence(timeout: 10), "no coordinates")
        let line = position.frame.midY
        var shown = [position.frame]
        for id in ["frame.strip.heading", "frame.strip.altitude"] where element(app, id).exists {
            let f = element(app, id).frame
            XCTAssertEqual(f.midY, line, accuracy: 1, "\(id) is not on the coordinates' line")
            shown.append(f)
        }
        // What drops at this width is the rule's (ReadoutsFitBesideTest); what shows is in Android's order, the coordinates last.
        for id in ["frame.strip.heading", "frame.strip.altitude"] where element(app, id).exists {
            XCTAssertLessThan(element(app, id).frame.maxX, position.frame.minX, "\(id) is not before the coordinates")
        }
        if element(app, "frame.strip.heading").exists && element(app, "frame.strip.altitude").exists {
            XCTAssertLessThan(element(app, "frame.strip.heading").frame.maxX, element(app, "frame.strip.altitude").frame.minX, "the heading is not first")
        }
        assertInside(shown.reduce(shown[0]) { $0.union($1) }, element(app, "frame.strip.content").frame, "the readout line")
        keepScreenshot("frame-portrait-one-line-light")
    }
}
