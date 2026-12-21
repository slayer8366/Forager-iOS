// P6c, the silent switch to Trail with no signal (the owner, 2026-12-20: "All three, as Android (Recommended)": "Trail, Street
// and Topo, with Android's silent switch to Trail when there's no signal"; "Accept it (Recommended)": nw_path_monitor's
// satisfied counts as signal). Run only by app.yml's offline-store job, in pass 3 with the loopback server up; the frame's
// passes skip this class.
//
// The launch is P6b's map types launch (`frame-map-types-test`: the server's styles, every map request to the loopback server:
// Trail green #00C000, Street purple #8000C0) with the Journal's test mode (`journal-test`: two downloaded areas in its
// Offline maps list, or none with `journal-offline-empty`) and the debug signal seam (`fake-signal`): the app's signal is a
// fake the test flips with a tap on a test card in the strip (`frame.test.signal`), since the simulator's path cannot be
// cut. The rule's own times are used, 5 s and 30 s, nothing shortened: the product's numbers are not reachable from here.
// What the fake cannot show: that Trail's tiles then come from the store (the loopback server still answers); the probe's
// mapDrawn and drawsFromDownloads say what the frame asks the map to draw.
#if DEBUG
import XCTest
import UIKit

final class NoSignalSwitchUITests: FrameUITestCase {
    private static let trailGreen: (UInt8, UInt8, UInt8) = (0x00, 0xC0, 0x00)
    private static let streetPurple: (UInt8, UInt8, UInt8) = (0x80, 0x00, 0xC0)
    private static let trailCredit = "Protomaps © OpenStreetMap"
    private static let streetCredit = "© OpenStreetMap contributors"

    override func setUp() {
        continueAfterFailure = false
    }

    /// No fix (`frame-no-fix`): the camera stays at the library's default, 0,0 at zoom 0, where every colour is checked.
    private func launch(_ extra: [String]) -> XCUIApplication {
        let app = XCUIApplication()
        let base = ProcessInfo.processInfo.environment["OFFLINE_TEST_BASE"] ?? ""
        XCTAssertFalse(base.isEmpty, "no OFFLINE_TEST_BASE in the test runner's environment")
        app.launchEnvironment = ["OFFLINE_TEST_BASE": base]
        app.launchArguments = [FrameLaunch.frame, FrameLaunch.probe, FrameLaunch.resetPlacement, FrameLaunch.noFix,
                               "frame-map-types-test", "frame-map-types-reset", "journal-test", "fake-signal"] + extra
        willLaunch(app)
        app.launch()
        XCTAssertTrue(app.wait(for: .runningForeground, timeout: 30), "the app did not come to the front")
        XCTAssertTrue(element(app, "frame.probe").waitForExistence(timeout: 60), "no frame.probe: the frame is not shown")
        return app
    }

    /// An element's label, or "(absent)": reading an attribute of a missing element ends the test (P6a's runs).
    private func labelOf(_ e: XCUIElement) -> String { e.exists ? e.label : "(absent)" }

    private func probeText(_ app: XCUIApplication) -> String { labelOf(element(app, "frame.probe")) }

    /// The probe's switch fields, for every message.
    private func switchView(_ app: XCUIApplication) -> String {
        let p = probe(app)
        return ["signal", "noSignal", "hasArea", "drawsFromDownloads", "mapChosen", "mapShown", "mapDrawn", "mapStandsAside", "noSignalLog"]
            .map { "\($0)=\(p[$0] ?? "?")" }.joined(separator: " ")
    }

    private func waitProbe(_ app: XCUIApplication, _ key: String, _ value: String, timeout: TimeInterval = 20,
                           file: StaticString = #filePath, line: UInt = #line) {
        let ok = waitUntil(timeout) { self.probe(app)[key] == value }
        XCTAssertTrue(ok, "probe \(key) is not \(value): \(switchView(app))", file: file, line: line)
    }

    /// Pixels within 24 of [rgb] on each channel, in a 40-point square at the window's centre, in a fresh screenshot.
    private func centreHits(_ app: XCUIApplication, _ rgb: (UInt8, UInt8, UInt8)) -> (hits: Int, total: Int) {
        let f = app.windows.firstMatch.frame
        return pixels(near: rgb, around: CGPoint(x: f.midX, y: f.midY), halfSide: 20)
    }

    private func pixels(near rgb: (UInt8, UInt8, UInt8), around centre: CGPoint, halfSide: CGFloat) -> (hits: Int, total: Int) {
        let shot = XCUIScreen.main.screenshot()
        guard let cg = shot.image.cgImage else { return (-1, 0) }
        let scale = CGFloat(cg.width) / shot.image.size.width
        let x0 = max(0, Int((centre.x - halfSide) * scale)), y0 = max(0, Int((centre.y - halfSide) * scale))
        let x1 = min(cg.width, Int((centre.x + halfSide) * scale)), y1 = min(cg.height, Int((centre.y + halfSide) * scale))
        guard x1 > x0, y1 > y0 else { return (0, 0) }
        let w = cg.width, h = cg.height
        var data = [UInt8](repeating: 0, count: w * h * 4)
        let drawn: Bool = data.withUnsafeMutableBytes { raw in
            guard let ctx = CGContext(data: raw.baseAddress, width: w, height: h, bitsPerComponent: 8, bytesPerRow: w * 4,
                                      space: CGColorSpaceCreateDeviceRGB(),
                                      bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue) else { return false }
            ctx.draw(cg, in: CGRect(x: 0, y: 0, width: w, height: h))
            return true
        }
        guard drawn else { return (-1, 0) }
        func near(_ a: UInt8, _ b: UInt8) -> Bool { abs(Int(a) - Int(b)) <= 24 }
        var hits = 0
        for y in y0..<y1 {
            for x in x0..<x1 {
                let o = (y * w + x) * 4
                if near(data[o], rgb.0) && near(data[o + 1], rgb.1) && near(data[o + 2], rgb.2) { hits += 1 }
            }
        }
        return (hits, (x1 - x0) * (y1 - y0))
    }

    /// The camera at 0,0 first (no fix: nothing moves it), then 90% of the centre's square in [rgb].
    private func expectMapColour(_ app: XCUIApplication, _ rgb: (UInt8, UInt8, UInt8), _ what: String,
                                 file: StaticString = #filePath, line: UInt = #line) {
        let atZero = waitUntil(20) {
            guard let lat = self.probeDouble(app, "cameraLat"), let lng = self.probeDouble(app, "cameraLng") else { return false }
            return abs(lat) < 0.05 && abs(lng) < 0.05
        }
        XCTAssertTrue(atZero, "the camera is not at 0,0: \(probeText(app))", file: file, line: line)
        var last = (hits: 0, total: 0)
        let ok = waitUntil(45) {
            last = self.centreHits(app, rgb)
            return last.total > 0 && last.hits * 10 >= last.total * 9
        }
        XCTAssertTrue(ok, "the map's centre is not \(what): \(last.hits) of \(last.total); \(switchView(app))", file: file, line: line)
    }

    /// Street from the Layers row's panel (P6b's way). The Layers tap and the chip tap each open or close a popup: their touch
    /// lines are predicted "[tap unseen]".
    private func chooseStreet(_ app: XCUIApplication) {
        storedMapTypeChanged = true
        XCTAssertTrue(element(app, "frame.cluster.layers").waitForExistence(timeout: 20), "no Layers row: \(switchView(app))")
        tapCentre(app, "frame.cluster.layers")
        XCTAssertTrue(element(app, "frame.maptype.panel").waitForExistence(timeout: 10), "the Layers row's tap opened no panel")
        let chip = element(app, "frame.maptype.chip.STREET")
        XCTAssertTrue(chip.waitForExistence(timeout: 10), "no Street chip")
        _ = waitUntil(3) { chip.exists && chip.frame.width > 20 }
        tapCentre(app, "frame.maptype.chip.STREET")
        waitProbe(app, "mapTypePanel", "0")
        waitProbe(app, "mapChosen", "STREET")
    }

    /// The test card's signal, flipped by a tap; waits for the fake's own state in the probe.
    private func setSignal(_ app: XCUIApplication, _ on: Bool) -> Date {
        XCTAssertTrue(element(app, "frame.test.signal").waitForExistence(timeout: 10), "no test signal card: \(switchView(app))")
        let asked = Date()
        tapCentre(app, "frame.test.signal")
        waitProbe(app, "signal", on ? "1" : "0", timeout: 5)
        return asked
    }

    /// The credit's words, read once it exists (each new showing lasts 5 s): within [timeout].
    private func expectCredit(_ app: XCUIApplication, _ text: String, timeout: TimeInterval = 4,
                              file: StaticString = #filePath, line: UInt = #line) {
        let credit = element(app, "frame.credit")
        let ok = waitUntil(timeout) { credit.exists && credit.label == text }
        XCTAssertTrue(ok, "the credit is \(labelOf(credit)), not \(text): \(switchView(app))", file: file, line: line)
    }

    /// Street chosen, an area with tiles in the list, the signal off: Trail from the downloads after 5 s (not before 4.5 s), the
    /// Street chip grey, the credit Trail's; the signal on: Street again after 30 s (not before 29.5 s), the chip not grey.
    func testStreetWithNoSignalAndADownloadedAreaShowsTrailAndComesBack() {
        let app = launch([])
        waitProbe(app, "signal", "1")
        waitProbe(app, "noSignal", "0")
        waitProbe(app, "hasArea", "1", timeout: 30)
        chooseStreet(app)
        waitProbe(app, "mapDrawn", "STREET")
        waitProbe(app, "mapStandsAside", "0")
        expectMapColour(app, Self.streetPurple, "Street's raster")
        expectCredit(app, Self.streetCredit, timeout: 10)

        let off = setSignal(app, false)
        var seenAt: Date?
        let switched = waitUntil(20) {
            if self.probe(app)["mapShown"] == "TRAIL" { seenAt = Date(); return true }
            return false
        }
        XCTAssertTrue(switched, "no switch to Trail within 20 s of the signal going: \(switchView(app))")
        let after = seenAt!.timeIntervalSince(off)
        print("NO-SIGNAL switch to Trail seen \(String(format: "%.2f", after)) s after the tap was asked for: \(switchView(app))")
        XCTAssertGreaterThanOrEqual(after, 4.5, "the switch came before 4.5 s: \(switchView(app))")
        expectCredit(app, Self.trailCredit)
        waitProbe(app, "drawsFromDownloads", "1")
        waitProbe(app, "mapDrawn", "TRAIL")
        waitProbe(app, "mapStandsAside", "1")
        expectMapColour(app, Self.trailGreen, "Trail Map's green")
        // The Street chip, grey (`outlineVariant`, #D5CEBF by day, #444444 at night), inside its left end; the panel then closed
        // by a tap on the chosen chip, which keeps Street chosen.
        tapCentre(app, "frame.cluster.layers")
        XCTAssertTrue(element(app, "frame.maptype.chip.STREET").waitForExistence(timeout: 10), "no Street chip")
        expectChipGrey(app, "frame.maptype.chip.STREET")
        tapCentre(app, "frame.maptype.chip.STREET")
        waitProbe(app, "mapTypePanel", "0")

        let on = setSignal(app, true)
        var backAt: Date?
        let back = waitUntil(45) {
            if self.probe(app)["mapShown"] == "STREET" { backAt = Date(); return true }
            return false
        }
        XCTAssertTrue(back, "Street did not come back within 45 s of the signal: \(switchView(app))")
        let backAfter = backAt!.timeIntervalSince(on)
        print("NO-SIGNAL Street back \(String(format: "%.2f", backAfter)) s after the tap was asked for: \(switchView(app))")
        XCTAssertGreaterThanOrEqual(backAfter, 29.5, "Street came back before 29.5 s: \(switchView(app))")
        waitProbe(app, "drawsFromDownloads", "0")
        waitProbe(app, "mapStandsAside", "0")
        expectMapColour(app, Self.streetPurple, "Street's raster again")
    }

    /// Street chosen, no area in the list, the signal off: no switch after 5 s and more, the chip not grey, and Android's kept
    /// line logged.
    func testStreetWithNoSignalAndNoAreaStaysStreet() {
        let app = launch(["journal-offline-empty"])
        waitProbe(app, "signal", "1")
        waitProbe(app, "hasArea", "0")
        chooseStreet(app)
        waitProbe(app, "mapDrawn", "STREET")
        _ = setSignal(app, false)
        waitProbe(app, "noSignal", "1", timeout: 10)
        let kept = waitUntil(10) {
            (self.probe(app)["noSignalLog"] ?? "").hasPrefix("No validated network and no downloaded area: STREET stays as chosen")
        }
        XCTAssertTrue(kept, "no kept line: \(switchView(app))")
        RunLoop.current.run(until: Date().addingTimeInterval(3))
        let p = probe(app)
        XCTAssertEqual(p["mapShown"], "STREET", "switched with no area: \(switchView(app))")
        XCTAssertEqual(p["mapDrawn"], "STREET", "switched with no area: \(switchView(app))")
        XCTAssertEqual(p["mapStandsAside"], "0", "the chip greyed with no area: \(switchView(app))")
        XCTAssertEqual(p["drawsFromDownloads"], "0", "drawing from the downloads with no area: \(switchView(app))")
        expectMapColour(app, Self.streetPurple, "Street's raster, kept")
    }

    /// A chip's left end grey (`outlineVariant`: #D5CEBF by day, #444444 at night). The panel grows in on a spring when it opens
    /// (MapTypePanel.kt, `expandIn`): the chip's frame is read and sampled again every 0.25 s for up to 3 s, until 90% of the
    /// pixels are grey, as `choose()` waits for the panel to settle. The failure lists every sample with its time, count, place
    /// and width, so a slow open and a chip that is truly not grey can be told apart (app 50881062816: one sample, 0 of 144).
    private func expectChipGrey(_ app: XCUIApplication, _ id: String, file: StaticString = #filePath, line: UInt = #line) {
        let chip = element(app, id)
        let grey: (UInt8, UInt8, UInt8) = probe(app)["dark"] == "1" ? (0x44, 0x44, 0x44) : (0xD5, 0xCE, 0xBF)
        var samples: [String] = []
        let start = Date()
        let ok = waitUntil(3) {
            let at = String(format: "%.2fs", Date().timeIntervalSince(start))
            guard chip.exists else { samples.append("\(at) absent"); return false }
            let f = chip.frame
            let seen = self.pixels(near: grey, around: CGPoint(x: f.minX + 6, y: f.midY), halfSide: 2)
            samples.append("\(at) \(seen.hits)/\(seen.total) at \(Int(f.minX + 6)),\(Int(f.midY)) width \(Int(f.width))")
            return seen.total > 0 && seen.hits * 10 >= seen.total * 9
        }
        XCTAssertTrue(ok, "the \(id) chip is not grey: \(samples.joined(separator: "; "))", file: file, line: line)
    }
}
#endif
