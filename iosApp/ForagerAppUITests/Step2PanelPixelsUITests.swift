// Step 2's panel and sheet as drawn (report docs/audits/2026-12-07-step2-screen-ios.md, 3.4), read from the screenshot's
// pixels at the elements' real bounds: no bare map inside the open panel or behind the time wheels (Compose's interop leaves
// a native control's rectangle unpainted unless the control's host fills it), each switch whole at its own size inside the
// panel's padding, and the strip's text under the panel no more legible than one 0.8 layer leaves it (Android's menu, one
// fill at the map chrome's 0.8 over whatever is under it). The test map is one blue layer; a pixel of it is "bare map".
// Simulator-checked only.
import XCTest

/// The screenshot's pixels, read once, in points.
struct ShotPixels {
    let data: [UInt8]
    let width: Int
    let height: Int
    let scale: CGFloat

    init?(_ shot: XCUIScreenshot) {
        guard let cg = shot.image.cgImage else { return nil }
        width = cg.width
        height = cg.height
        scale = CGFloat(cg.width) / shot.image.size.width
        var bytes = [UInt8](repeating: 0, count: cg.width * cg.height * 4)
        let w = cg.width, h = cg.height
        let drawn: Bool = bytes.withUnsafeMutableBytes { raw in
            guard let ctx = CGContext(data: raw.baseAddress, width: w, height: h, bitsPerComponent: 8, bytesPerRow: w * 4,
                                      space: CGColorSpaceCreateDeviceRGB(),
                                      bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue) else { return false }
            ctx.draw(cg, in: CGRect(x: 0, y: 0, width: w, height: h))
            return true
        }
        guard drawn else { return nil }
        data = bytes
    }

    /// Every pixel inside [rect] (points), as (r, g, b).
    func pixels(in rect: CGRect) -> [(Int, Int, Int)] {
        let x0 = max(0, Int((rect.minX * scale).rounded(.up))), y0 = max(0, Int((rect.minY * scale).rounded(.up)))
        let x1 = min(width, Int((rect.maxX * scale).rounded(.down))), y1 = min(height, Int((rect.maxY * scale).rounded(.down)))
        guard x1 > x0, y1 > y0 else { return [] }
        var out: [(Int, Int, Int)] = []
        out.reserveCapacity((x1 - x0) * (y1 - y0))
        for y in y0..<y1 {
            for x in x0..<x1 {
                let o = (y * width + x) * 4
                out.append((Int(data[o]), Int(data[o + 1]), Int(data[o + 2])))
            }
        }
        return out
    }

    /// Pixels of the test map's blue, unpainted over.
    func bareMap(in rect: CGRect) -> Int { pixels(in: rect).filter { $0.2 >= 200 && $0.0 <= 40 && $0.1 <= 40 }.count }

    /// Bare-map pixels in a rounded rectangle, its [radius] corners left out: outside the rounding the map is meant to show
    /// (run 48241528595: 262 and 532 such pixels at the panel's two lower corners, over the map).
    func bareMap(inRounded rect: CGRect, radius: CGFloat) -> Int {
        let wide = rect.insetBy(dx: 0, dy: radius), tall = rect.insetBy(dx: radius, dy: 0)
        return bareMap(in: wide) + bareMap(in: tall) - bareMap(in: wide.intersection(tall))
    }

    /// The spread of luminance inside [rect]: the 95th less the 5th percentile, 0 to 255. Text on a fill gives a wide
    /// spread; text seen through a fill, a narrower one.
    func spread(in rect: CGRect) -> Double {
        let l = pixels(in: rect).map { 0.2126 * Double($0.0) + 0.7152 * Double($0.1) + 0.0722 * Double($0.2) }.sorted()
        guard l.count > 20 else { return -1 }
        return l[l.count * 95 / 100] - l[l.count * 5 / 100]
    }
}

final class Step2PanelPixelsUITests: FrameUITestCase {
    override func setUp() {
        continueAfterFailure = true
        XCUIDevice.shared.orientation = .portrait
    }

    private func openPanelWithBackBySet(_ app: XCUIApplication) -> CGRect {
        tapCentre(app, "frame.strip.quickSettings")
        let panel = element(app, "frame.quickSettings.panel")
        XCTAssertTrue(panel.waitForExistence(timeout: 5), "no panel")
        tapCentre(app, "step2.qs.backBy.1h")
        XCTAssertTrue(element(app, "step2.qs.backBy.set").waitForExistence(timeout: 5), "no \"Back by …\" after +1 h")
        return panel.frame
    }

    /// Fault 1 of the screenshots' review: the switches and the segmented control sat on the bare map.
    func testNoBareMapInsideTheOpenPanel() {
        let app = launchFrame([Step2Launch.recording])
        let panel = openPanelWithBackBySet(app)
        XCTAssertTrue(app.switches["Sundown alerts"].waitForExistence(timeout: 5))
        guard let shot = ShotPixels(XCUIScreen.main.screenshot()) else { return XCTFail("no screenshot pixels") }
        let inPanel = shot.bareMap(inRounded: panel, radius: 12)
        let segmented = app.segmentedControls.firstMatch.frame
        print("STEP2PIXELS panel \(panel): bare-map pixels \(inPanel); segmented \(segmented): \(shot.bareMap(in: segmented))")
        XCTAssertEqual(inPanel, 0, "bare map inside the open panel \(panel)")
        keepScreenshot("step2-panel-pixels-light")
    }

    /// Fault 2: both switches cut off at the right. Each is whole: its host is its own size, and it lies inside the panel's
    /// 12 by 8 pt padding.
    func testEachSwitchIsWholeInsideThePanel() {
        let app = launchFrame([Step2Launch.recording])
        let panel = openPanelWithBackBySet(app)
        let content = panel.insetBy(dx: 12, dy: 8)
        for (label, tag) in [("Sundown alerts", "step2.qs.sundownAlerts"), ("Off-track reminder", "step2.qs.offTrack")] {
            let toggle = app.switches[label]
            XCTAssertTrue(toggle.waitForExistence(timeout: 5), "no \(label) switch")
            // A UISwitch keeps its own size whatever frame it is given, so its frame is its intrinsic size; inside the
            // panel's content, nothing of it is clipped by a host narrower than it.
            let host = element(app, tag)
            print("STEP2PIXELS \(label): switch \(toggle.frame), host \(host.exists ? "\(host.frame)" : "not exposed"), panel content \(content)")
            assertInside(toggle.frame, content, "\(label)'s switch")
            if host.exists {
                XCTAssertEqual(toggle.frame.width, host.frame.width, accuracy: 0.5, "\(label): the switch is not its host's width")
                XCTAssertEqual(toggle.frame.height, host.frame.height, accuracy: 0.5, "\(label): the switch is not its host's height")
            }
        }
    }

    /// The wheels' sheet: no bare map behind the wheels (the screenshots showed them on it too).
    func testNoBareMapBehindTheTimeWheels() {
        let app = launchFrame([Step2Launch.recording])
        tapCentre(app, "frame.strip.quickSettings")
        XCTAssertTrue(element(app, "frame.quickSettings.panel").waitForExistence(timeout: 5), "no panel")
        tapCentre(app, "step2.qs.backBy.pick")
        let wheels = app.datePickers.firstMatch
        XCTAssertTrue(wheels.waitForExistence(timeout: 5), "no time wheels")
        guard let shot = ShotPixels(XCUIScreen.main.screenshot()) else { return XCTFail("no screenshot pixels") }
        let bare = shot.bareMap(in: wheels.frame)
        print("STEP2PIXELS wheels \(wheels.frame): bare-map pixels \(bare)")
        XCTAssertEqual(bare, 0, "bare map behind the time wheels \(wheels.frame)")
    }

    /// Fault 3, by Android's rule (MapQuickSettings.kt's menu: one fill at the map chrome's 0.8, anchored under the button,
    /// over the strip as over the map): the strip's position line under the panel keeps at most about a fifth of its
    /// contrast. Measured as the luminance spread of the line's band inside the panel against the same band left of it.
    func testTheStripsTextUnderThePanelIsAsUnderOneLayer() {
        let app = launchFrame([Step2Launch.recording])
        // The strip's readout is one line beside the button since the landscape-strip piece (RECORD -362), so the panel
        // hangs below it; the line under the panel is the Back by line. It is read with the panel closed (while open, the
        // outside closer hides the strip from accessibility), then the panel is opened again.
        _ = openPanelWithBackBySet(app)
        let window = app.windows.firstMatch.frame
        tap(app, at: CGPoint(x: window.midX - 60, y: window.midY + 40))
        let lineElement = element(app, "step2.line.backBy")
        XCTAssertTrue(lineElement.waitForExistence(timeout: 5), "no Back by line in the strip")
        let line = lineElement.frame
        tapCentre(app, "frame.strip.quickSettings")
        let panelElement = element(app, "frame.quickSettings.panel")
        XCTAssertTrue(panelElement.waitForExistence(timeout: 5), "no panel")
        let panel = panelElement.frame
        guard let shot = ShotPixels(XCUIScreen.main.screenshot()) else { return XCTFail("no screenshot pixels") }
        let band = CGRect(x: line.minX, y: line.minY + 2, width: line.width, height: max(0, line.height - 4))
        let under = band.intersection(panel).insetBy(dx: 2, dy: 0)
        let beside = CGRect(x: band.minX, y: band.minY, width: max(0, panel.minX - band.minX - 2), height: band.height)
        XCTAssertGreaterThan(under.width, 20, "nothing of the line lies under the panel (line \(line), panel \(panel))")
        let a = shot.spread(in: under), b = shot.spread(in: beside)
        print("STEP2PIXELS strip line \(line), panel \(panel): spread under \(a), beside \(b)")
        XCTAssertGreaterThan(b, 40, "the line beside the panel shows no text to compare with")
        XCTAssertLessThanOrEqual(a, b * 0.35, "the strip's text under the panel reads more than one 0.8 layer allows")
    }
}
