// Night Mode on iOS (dispatch 2026-12-06-night-mode-ios; pre-build docs/audits/2026-12-06-night-mode-ios.md, section 6,
// tests 4 to 7; the owner, RECORD -336: "Tools > Settings", "Android's words, checkmarks"). Every touch is at screen
// coordinates. The simulator's appearance is set by app.yml with simctl: the light pass runs every test here but the dark
// one, the dark pass runs the dark one alone. Simulator-checked only.
import XCTest

final class NightModeUITests: FrameUITestCase {
    static let reset = "night-mode-reset"

    /// Android's page colours (FrameTheme.kt's `page`): light FAF8F3, dark 1B1B1B.
    static let lightPage: (Int, Int, Int) = (0xFA, 0xF8, 0xF3)
    static let darkPage: (Int, Int, Int) = (0x1B, 0x1B, 0x1B)

    override func setUp() {
        continueAfterFailure = false
        XCUIDevice.shared.orientation = .portrait
    }

    /// Leaves no stored choice behind for any later test: a launch that forgets it.
    override func tearDown() {
        let app = XCUIApplication()
        app.launchArguments = [FrameLaunch.frame, FrameLaunch.probe, Self.reset]
        app.launch()
        _ = element(app, "night.probe").waitForExistence(timeout: 30)
        app.terminate()
    }

    private func launch(reset: Bool) -> XCUIApplication {
        let app = launchFrame(reset ? [Self.reset] : [])
        XCTAssertTrue(element(app, "night.probe").waitForExistence(timeout: 30), "no night.probe")
        return app
    }

    private func night(_ app: XCUIApplication) -> [String: String] {
        var out: [String: String] = [:]
        for pair in element(app, "night.probe").label.split(separator: ";") {
            let kv = pair.split(separator: "=", maxSplits: 1).map(String.init)
            if kv.count == 2 { out[kv[0]] = kv[1] }
        }
        return out
    }

    /// Waits until the frame draws [dark] and every window's resolved style is UIKit's [dark] one.
    private func assertLook(_ app: XCUIApplication, dark: Bool, _ what: String, file: StaticString = #filePath, line: UInt = #line) {
        let style = dark ? "UIUserInterfaceStyleDark/" : "UIUserInterfaceStyleLight/"
        let ok = waitUntil(5) {
            let windows = (night(app)["window"] ?? "").split(separator: ",")
            return probe(app)["dark"] == (dark ? "1" : "0") && !windows.isEmpty && windows.allSatisfy { $0.hasPrefix(style) }
        }
        XCTAssertTrue(ok, "\(what): expected \(dark ? "dark" : "light"); frame dark=\(probe(app)["dark"] ?? "?"), night probe \(element(app, "night.probe").label)", file: file, line: line)
    }

    private func openSettings(_ app: XCUIApplication) {
        tapCentre(app, "frame.tab.tools")
        XCTAssertTrue(element(app, "frame.page.tools").waitForExistence(timeout: 5), "no Tools page")
        tapCentre(app, "tools.settings")
        XCTAssertTrue(element(app, "settings.page").waitForExistence(timeout: 5), "Settings did not open")
        // The push has settled when the probe's offset reads 0 (the review's S4; the accessibility frame is not relied on).
        XCTAssertTrue(waitUntil(3) { settingsOffset(app) < 0.002 }, "the Settings page did not settle in place: \(settingsOffset(app))")
    }

    /// Where the Settings push stands, from the night probe: 0 in place, 1 off to the right; 9 when not read.
    private func settingsOffset(_ app: XCUIApplication) -> Double { Double(night(app)["settingsOffset"] ?? "") ?? 9 }

    private func row(_ app: XCUIApplication, _ mode: String) -> XCUIElement { element(app, "settings.night.\(mode)") }

    private func assertSelected(_ app: XCUIApplication, _ mode: String, file: StaticString = #filePath, line: UInt = #line) {
        let ok = waitUntil(3) { ["light", "dark", "system_default"].allSatisfy { row(app, $0).isSelected == ($0 == mode) } }
        XCTAssertTrue(ok, "only \(mode) should be selected: " +
                      ["light", "dark", "system_default"].map { "\($0)=\(row(app, $0).isSelected)" }.joined(separator: " "),
                      file: file, line: line)
    }

    /// The colour drawn at a point of the page's empty area below its rows, read from a screenshot.
    private func pagePixel(_ app: XCUIApplication) -> (Int, Int, Int)? {
        let window = app.windows.firstMatch.frame
        let p = CGPoint(x: window.midX, y: window.minY + window.height * 0.68)
        let shot = XCUIScreen.main.screenshot()
        guard let cg = shot.image.cgImage else { return nil }
        let scale = CGFloat(cg.width) / shot.image.size.width
        var data = [UInt8](repeating: 0, count: 4)
        let drawn: Bool = data.withUnsafeMutableBytes { raw in
            guard let ctx = CGContext(data: raw.baseAddress, width: 1, height: 1, bitsPerComponent: 8, bytesPerRow: 4,
                                      space: CGColorSpaceCreateDeviceRGB(),
                                      bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue) else { return false }
            ctx.draw(cg, in: CGRect(x: -p.x * scale, y: -(CGFloat(cg.height) - p.y * scale - 1), width: CGFloat(cg.width), height: CGFloat(cg.height)))
            return true
        }
        return drawn ? (Int(data[0]), Int(data[1]), Int(data[2])) : nil
    }

    private func assertPage(_ app: XCUIApplication, _ want: (Int, Int, Int), _ what: String, file: StaticString = #filePath, line: UInt = #line) {
        var got: (Int, Int, Int)? = nil
        let ok = waitUntil(3) {
            got = pagePixel(app)
            guard let g = got else { return false }
            return abs(g.0 - want.0) <= 6 && abs(g.1 - want.1) <= 6 && abs(g.2 - want.2) <= 6
        }
        XCTAssertTrue(ok, "\(what): the page drew \(String(describing: got)), expected \(want)", file: file, line: line)
    }

    func testSystemDefaultIsTheDefaultAndFollowsTheLightAppearance() {
        let app = launch(reset: true)
        XCTAssertEqual(night(app)["mode"], "SYSTEM_DEFAULT")
        assertLook(app, dark: false, "System Default in a light appearance")
        openSettings(app)
        assertSelected(app, "system_default")
        assertPage(app, Self.lightPage, "System Default in a light appearance")
        keepScreenshot("night-settings-system-light")
    }

    func testDarkChosenInALightAppearanceIsShownAndKeptAcrossARelaunch() {
        var app = launch(reset: true)
        openSettings(app)
        tapCentre(app, "settings.night.dark")
        assertSelected(app, "dark")
        assertLook(app, dark: true, "Dark chosen")
        assertPage(app, Self.darkPage, "Dark chosen")
        keepScreenshot("night-settings-dark-in-light")
        tapCentre(app, "frame.tab.maps")
        assertLook(app, dark: true, "Dark on the map")
        keepScreenshot("night-map-dark-in-light")
        // The Journal page (its slot's content) follows the chosen look too: its median luminance, from one screenshot.
        tapCentre(app, "frame.tab.journal")
        XCTAssertTrue(element(app, "frame.page.journal").waitForExistence(timeout: 5), "no Journal page")
        _ = waitUntil(1) { false }
        keepScreenshot("night-journal-dark-in-light")
        let journalFrame: CGRect = element(app, "frame.page.journal").frame
        let journalPixels: [(Int, Int, Int)] = ShotPixels(XCUIScreen.main.screenshot())?.pixels(in: journalFrame) ?? []
        let journalMedian: Double = Self.medianLuminance(journalPixels)
        print("NIGHT-JOURNAL median luminance \(journalMedian)")
        XCTAssertTrue(journalMedian >= 0 && journalMedian < 0.3, "the Journal page is not dark: median luminance \(journalMedian)")
        tapCentre(app, "frame.tab.maps")
        app.terminate()
        app = launch(reset: false)
        XCTAssertEqual(night(app)["mode"], "DARK", "the choice was not kept across a relaunch")
        assertLook(app, dark: true, "Dark after a relaunch")
        openSettings(app)
        assertSelected(app, "dark")
        assertPage(app, Self.darkPage, "Dark after a relaunch")
    }

    func testEveryRowSelectsAtEachPointOfItsBounds() {
        let app = launch(reset: true)
        openSettings(app)
        let window = app.windows.firstMatch.frame
        // Each row from another, so every touch is a change.
        for (mode, from) in [("light", "dark"), ("dark", "light"), ("system_default", "light")] {
            for p in samplePoints(row(app, mode).frame, window: window) {
                tapCentre(app, "settings.night.\(from)")
                assertSelected(app, from)
                tap(app, at: p)
                assertSelected(app, mode)
            }
        }
    }

    func testTheBackButtonAndTheEdgeSwipeReturnToToolsAndATabChangeKeepsSettings() {
        let app = launch(reset: true)
        openSettings(app)
        tapCentre(app, "settings.back")
        XCTAssertTrue(waitUntil(3) { !element(app, "settings.page").exists }, "the back button left Settings up")
        // Positive control for the probe's offset: it reads 1 once Settings has gone.
        XCTAssertTrue(waitUntil(3) { settingsOffset(app) > 0.998 && settingsOffset(app) < 1.002 }, "after back the offset reads \(settingsOffset(app)), not 1")
        XCTAssertTrue(element(app, "tools.settings").waitForExistence(timeout: 3))

        // A swipe from the left edge goes back, from every start across the 24-point edge zone, a thumb's very edge included
        // (run 48227368824, attempt 1: a start at 2 points once left Settings up; post-build section 21).
        let window = app.windows.firstMatch.frame
        let y = window.minY + window.height * 0.6
        for x in [1.0, 2.0, 8.0, 16.0, 22.0] as [CGFloat] {
            openSettings(app)
            point(app, window.minX + x, y).press(forDuration: 0.05, thenDragTo: point(app, window.minX + window.width * 0.7, y))
            XCTAssertTrue(waitUntil(3) { !element(app, "settings.page").exists },
                          "a swipe from the left edge starting at x = \(x) pt left Settings up (offset \(settingsOffset(app)))")
        }

        // A short slow drag from the edge springs back.
        openSettings(app)
        point(app, window.minX + 2, y).press(forDuration: 0.05, thenDragTo: point(app, window.minX + 40, y), withVelocity: 40, thenHoldForDuration: 0.3)
        XCTAssertTrue(waitUntil(2) { settingsOffset(app) < 0.002 }, "a short slow drag did not spring back: \(settingsOffset(app))")
        XCTAssertTrue(element(app, "settings.page").exists, "a short slow drag closed Settings")

        tapCentre(app, "frame.tab.maps")
        tapCentre(app, "frame.tab.tools")
        XCTAssertTrue(element(app, "settings.page").waitForExistence(timeout: 3), "a tab change closed Settings")
    }

    /// The review's S2: a window made after launch (a test-only second window, 2 s in) takes the chosen style too.
    func testAWindowMadeAfterLaunchTakesTheChosenStyle() {
        var app = launch(reset: true)
        openSettings(app)
        tapCentre(app, "settings.night.dark")
        assertSelected(app, "dark")
        app.terminate()
        app = launchFrame(["night-late-window"])
        XCTAssertTrue(element(app, "night.probe").waitForExistence(timeout: 30), "no night.probe")
        XCTAssertTrue(waitUntil(10) { (night(app)["window"] ?? "").split(separator: ",").count >= 2 },
                      "the later window did not appear: \(element(app, "night.probe").label)")
        assertLook(app, dark: true, "Dark, with a window made after launch")
    }

    /// Step 2's panel as drawn under the chosen look: the median luminance of the open panel, and the darkest and lightest
    /// luminance of its switches' host fill (a pixel 1 pt inside each corner of each switch's frame, outside the switch's
    /// rounded shape), from one screenshot.
    /// The relative luminance of one pixel (sRGB weights on the 8-bit channels), 0 to 1.
    static func luminance(_ p: (Int, Int, Int)) -> Double {
        let r: Double = 0.2126 * Double(p.0)
        let g: Double = 0.7152 * Double(p.1)
        let b: Double = 0.0722 * Double(p.2)
        return (r + g + b) / 255.0
    }

    /// The median luminance of [pixels]; -1 when there are none.
    static func medianLuminance(_ pixels: [(Int, Int, Int)]) -> Double {
        let values: [Double] = pixels.map { (p: (Int, Int, Int)) -> Double in luminance(p) }.sorted()
        return values.isEmpty ? -1 : values[values.count / 2]
    }

    private func panelLook(_ app: XCUIApplication) -> (panel: Double, hostMin: Double, hostMax: Double) {
        tapCentre(app, "frame.strip.quickSettings")
        XCTAssertTrue(element(app, "frame.quickSettings.panel").waitForExistence(timeout: 5), "no panel")
        _ = waitUntil(1) { false } // the panel's own fade in, and the theme's
        guard let shot = ShotPixels(XCUIScreen.main.screenshot()) else { return (-1, -1, -1) }
        let panelFrame: CGRect = element(app, "frame.quickSettings.panel").frame
        let median: Double = Self.medianLuminance(shot.pixels(in: panelFrame))
        var host: [Double] = []
        for label in ["Sundown alerts", "Off-track reminder"] {
            let f = app.switches[label].frame
            for c in [CGPoint(x: f.minX + 1, y: f.minY + 1), CGPoint(x: f.maxX - 2, y: f.minY + 1),
                      CGPoint(x: f.minX + 1, y: f.maxY - 2), CGPoint(x: f.maxX - 2, y: f.maxY - 2)] {
                let corner: [(Int, Int, Int)] = shot.pixels(in: CGRect(x: c.x, y: c.y, width: 1, height: 1))
                host += corner.map { (p: (Int, Int, Int)) -> Double in Self.luminance(p) }
            }
        }
        print("NIGHT-PANEL panel median \(median), switch host fill \(host)")
        return (median, host.min() ?? -1, host.max() ?? -1)
    }

    /// Step 2's panel and its native switches' fill follow Night Mode against the phone: Dark chosen on a light phone.
    func testStep2sPanelFollowsDarkChosenOnALightPhone() {
        let app = launch(reset: true)
        openSettings(app)
        tapCentre(app, "settings.night.dark")
        assertSelected(app, "dark")
        tapCentre(app, "frame.tab.maps")
        assertLook(app, dark: true, "Dark on a light phone")
        let look = panelLook(app)
        keepScreenshot("night-panel-dark-in-light")
        XCTAssertLessThan(look.panel, 0.3, "the open panel is not dark: median luminance \(look.panel)")
        XCTAssertTrue(look.hostMin >= 0 && look.hostMax < 0.3, "a switch's host fill is not dark: \(look.hostMin) to \(look.hostMax)")
    }

    /// Run alone, after app.yml sets the simulator dark; skipped in the light pass.
    func testNightModeInADarkAppearance() {
        let app = launch(reset: true)
        assertLook(app, dark: true, "System Default in a dark appearance")
        openSettings(app)
        assertSelected(app, "system_default")
        assertPage(app, Self.darkPage, "System Default in a dark appearance")
        keepScreenshot("night-settings-system-dark")
        tapCentre(app, "settings.night.light")
        assertSelected(app, "light")
        assertLook(app, dark: false, "Light chosen in a dark appearance")
        assertPage(app, Self.lightPage, "Light chosen in a dark appearance")
        keepScreenshot("night-settings-light-in-dark")
        tapCentre(app, "frame.tab.maps")
        keepScreenshot("night-map-light-in-dark")
        // Step 2's panel and its switches' fill follow Light against the dark phone.
        let look = panelLook(app)
        keepScreenshot("night-panel-light-in-dark")
        XCTAssertGreaterThan(look.panel, 0.6, "the open panel is not light: median luminance \(look.panel)")
        XCTAssertTrue(look.hostMin > 0.6, "a switch's host fill is not light: \(look.hostMin) to \(look.hostMax)")
        // The open panel covers the tab bar's reach; a tap outside it closes it (FrameQuickSettingsView), on bare map at the left.
        let window = app.windows.firstMatch.frame
        tap(app, at: CGPoint(x: window.minX + 40, y: window.minY + window.height * 0.75))
        XCTAssertTrue(waitUntil(3) { !element(app, "frame.quickSettings.panel").exists }, "the panel did not close on a tap outside it")
        tapCentre(app, "frame.tab.tools")
        tapCentre(app, "settings.night.system_default")
        assertLook(app, dark: true, "System Default again in a dark appearance")
        assertPage(app, Self.darkPage, "System Default again")
    }
}
