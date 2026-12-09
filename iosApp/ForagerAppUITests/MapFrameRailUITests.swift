// The landscape arrangement (dispatch 2026-12-08 landscape strip; pre-build docs/audits/2026-12-08-landscape-strip-ios.md,
// RECORD -362, -363): Android's today, the same in both landscapes. The side rail on the screen's right (Tools, Journal, Maps
// from the top), the strip in the top-right corner beside it at the width its readouts need, the navigation card at the
// bottom of the strip's column, the message bar clear of the rail, a turn keeping what was open, and the one readout line in
// portrait too. Every touch at screen coordinates. Simulator-checked only.
import XCTest
import CoreLocation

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
            // With a fix the coordinates, with none Android's one statement (AvailabilityMapControlsUi.kt:87).
            let readout = element(app, "frame.strip.position").exists ? "frame.strip.position" : "frame.strip.noFix"
            assertInside(element(app, readout).frame, strip, "\(name): the readout \(readout)")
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

    /// Portrait's one line (the owner: "One line in portrait too, as Android"): a fix injected, then the probe's measures run
    /// through Android's fit rule (readoutsFitBeside, mirrored here): whatever it keeps is on the coordinates' line, in
    /// Android's order, and whatever it drops is absent; heading and altitude are there whenever they fit.
    func testThePortraitStripShowsItsReadoutsOnOneLine() {
        XCUIDevice.shared.location = XCUILocation(location: CLLocation(latitude: 0.0040, longitude: 0.0018))
        let app = launchFrame()
        let position = element(app, "frame.strip.position")
        XCTAssertTrue(position.waitForExistence(timeout: 30), "no coordinates after a fix (probe: \(probe(app)))")
        XCTAssertTrue(waitUntil(5) { (probe(app)["stripFit"] ?? "").contains("available=") }, "no strip measures in the probe")
        var m: [String: Double] = [:]
        for part in (probe(app)["stripFit"] ?? "").split(separator: ":") {
            let kv = part.split(separator: "=").map(String.init)
            if kv.count == 2 { m[kv[0]] = Double(kv[1]) }
        }
        let avail = m["available"] ?? 0, coords = m["coordinates"] ?? 0, sep = m["separator"] ?? 0
        let heading = m["heading"] ?? 0, altitude = m["altitude"] ?? 0, label = m["label"] ?? 0
        func fits(_ labels: Bool, _ dropped: Int) -> Bool {
            let values = [heading, altitude], labelsPx = [0.0, label]
            var need = coords
            for i in dropped..<2 { need += sep + values[i] + (labels ? labelsPx[i] : 0) }
            return need <= avail + 0.5
        }
        let headingKept = fits(true, 0) || fits(false, 0)
        let altitudeKept = headingKept || fits(false, 1)
        XCTAssertEqual(element(app, "frame.strip.heading").exists, headingKept, "the heading's presence does not follow the rule (\(m))")
        XCTAssertEqual(element(app, "frame.strip.altitude").exists, altitudeKept, "the altitude's presence does not follow the rule (\(m))")
        XCTAssertFalse(element(app, "frame.strip.noFix").exists, "the no-fix statement beside a fix")
        let line = position.frame.midY
        for id in ["frame.strip.heading", "frame.strip.altitude"] where element(app, id).exists {
            XCTAssertEqual(element(app, id).frame.midY, line, accuracy: 1, "\(id) is not on the coordinates' line")
            XCTAssertLessThan(element(app, id).frame.maxX, position.frame.minX, "\(id) is not before the coordinates")
        }
        if headingKept && altitudeKept {
            XCTAssertLessThan(element(app, "frame.strip.heading").frame.maxX, element(app, "frame.strip.altitude").frame.minX, "the heading is not first")
        }
        assertInside(position.frame, element(app, "frame.strip.content").frame, "the coordinates")
        keepScreenshot("frame-portrait-one-line-light")
    }

    /// Android's no-fix strip (AvailabilityMapControlsUi.kt:87 to :90): one statement, not three fragments.
    func testWithNoFixTheStripSaysSoOnce() {
        let app = launchFrame([FrameLaunch.noFix])
        let noFix = element(app, "frame.strip.noFix")
        XCTAssertTrue(noFix.waitForExistence(timeout: 10), "no no-fix statement (probe: \(probe(app)))")
        XCTAssertEqual(noFix.label, "Location services unavailable")
        XCTAssertFalse(element(app, "frame.strip.heading").exists, "a heading fragment beside the no-fix statement")
        XCTAssertFalse(element(app, "frame.strip.altitude").exists, "an altitude fragment beside the no-fix statement")
        keepScreenshot("frame-portrait-no-fix-light")
    }
}
