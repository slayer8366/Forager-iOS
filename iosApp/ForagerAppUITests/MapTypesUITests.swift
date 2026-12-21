// P6b, the map types (the owner, 2026-12-20: "All three, as Android (Recommended)"; "When the address comes (Recommended)";
// "Wait with Trail (Recommended)"): the Layers row, its panel of Trail · Topo · Street, the stored choice, Topo's and Street's
// rasters, and Street standing in for a failed Trail Map style (Android's -1513). Run only by app.yml's offline-store job, in
// pass 3 with the loopback server up; the frame's passes skip this class.
//
// The app is launched with `frame-map-types-test`: the product frame with the server's styles on and the map runtime's request
// interceptor sending every map request to the loopback server (TEST_RUNNER_OFFLINE_TEST_BASE, seen here without the prefix
// and handed to the app; nothing here names it): Trail's style and tiles (green #00C000), Topo's raster (#C06000) and Street's
// (#8000C0). No real host is reached. The map's colour is counted in a screenshot held in memory, never kept.
#if DEBUG
import XCTest
import UIKit

final class MapTypesUITests: FrameUITestCase {
    private static let test = "frame-map-types-test"
    private static let reset = "frame-map-types-reset"
    private static let garbage = "frame-map-types-garbage"
    private static let trailFails = "frame-map-types-trail-fails"
    private static let guardControl = "frame-map-types-guard-control"

    private static let trailGreen: (UInt8, UInt8, UInt8) = (0x00, 0xC0, 0x00)
    private static let topoOrange: (UInt8, UInt8, UInt8) = (0xC0, 0x60, 0x00)
    private static let streetPurple: (UInt8, UInt8, UInt8) = (0x80, 0x00, 0xC0)

    override func setUp() {
        continueAfterFailure = false
    }

    /// The map types' launch: no fix (the camera stays on the library's default, 0,0 at zoom 0), the loopback base handed on.
    private func launchMapTypes(_ extra: [String]) -> XCUIApplication {
        let app = XCUIApplication()
        let base = ProcessInfo.processInfo.environment["OFFLINE_TEST_BASE"] ?? ""
        XCTAssertFalse(base.isEmpty, "no OFFLINE_TEST_BASE in the test runner's environment")
        app.launchEnvironment = ["OFFLINE_TEST_BASE": base]
        app.launchArguments = [FrameLaunch.frame, FrameLaunch.probe, FrameLaunch.resetPlacement, FrameLaunch.noFix, Self.test] + extra
        willLaunch(app)
        app.launch()
        XCTAssertTrue(app.wait(for: .runningForeground, timeout: 30), "the app did not come to the front")
        XCTAssertTrue(element(app, "frame.probe").waitForExistence(timeout: 60), "no frame.probe: the frame is not shown")
        return app
    }

    /// Pixels within 24 of [rgb] on each channel, in a square of [halfSide] points around [centre] of a fresh screenshot.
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

    /// The window's centre, where no chrome is and the map is drawn.
    private func mapCentre(_ app: XCUIApplication) -> CGPoint {
        let f = app.windows.firstMatch.frame
        return CGPoint(x: f.midX, y: f.midY)
    }

    /// An element's label, or "(absent)": reading an attribute of an element that does not exist ends an XCUITest (P6a's runs).
    private func labelOf(_ e: XCUIElement) -> String { e.exists ? e.label : "(absent)" }

    /// The frame's probe as text, read only when it exists.
    private func probeText(_ app: XCUIApplication) -> String { labelOf(element(app, "frame.probe")) }

    /// Where every colour check assumes the camera is (P6a's runs: a map check must first make sure of the camera): these
    /// launches have no fix (`frame-no-fix`), so nothing moves the camera off the library's default, the world view at 0,0,
    /// whose centre lies in the test server's green box and in every raster tile. Waits for the probe's camera there.
    private func expectCameraAtZeroZero(_ app: XCUIApplication, file: StaticString = #filePath, line: UInt = #line) {
        let ok = waitUntil(20) {
            guard let lat = self.probeDouble(app, "cameraLat"), let lng = self.probeDouble(app, "cameraLng") else { return false }
            return abs(lat) < 0.05 && abs(lng) < 0.05
        }
        XCTAssertTrue(ok, "the camera is not at 0,0: \(probeText(app))", file: file, line: line)
    }

    /// Waits up to [timeout] for at least 90% of a 40-point square at the map's centre to be [rgb]; fails with what it saw.
    /// The camera is checked first.
    private func expectMapColour(_ app: XCUIApplication, _ rgb: (UInt8, UInt8, UInt8), _ what: String, timeout: TimeInterval = 45,
                                 file: StaticString = #filePath, line: UInt = #line) {
        expectCameraAtZeroZero(app, file: file, line: line)
        var last = (hits: 0, total: 0)
        let ok = waitUntil(timeout) {
            last = pixels(near: rgb, around: mapCentre(app), halfSide: 20)
            return last.total > 0 && last.hits * 10 >= last.total * 9
        }
        XCTAssertTrue(ok, "the map's centre is not \(what): \(last.hits) of \(last.total) pixels; probe: \(probeText(app))",
                      file: file, line: line)
    }

    private func waitProbe(_ app: XCUIApplication, _ key: String, _ value: String, timeout: TimeInterval = 20,
                           file: StaticString = #filePath, line: UInt = #line) {
        let ok = waitUntil(timeout) { probe(app)[key] == value }
        XCTAssertTrue(ok, "probe \(key) is \(probe(app)[key] ?? "absent"), not \(value)", file: file, line: line)
    }

    private func openPanel(_ app: XCUIApplication, file: StaticString = #filePath, line: UInt = #line) {
        let layers = element(app, "frame.cluster.layers")
        XCTAssertTrue(layers.waitForExistence(timeout: 20), "no Layers row", file: file, line: line)
        tapCentre(app, "frame.cluster.layers", file: file, line: line)
        XCTAssertTrue(element(app, "frame.maptype.panel").waitForExistence(timeout: 10), "the Layers row's tap opened no panel", file: file, line: line)
        waitProbe(app, "mapTypePanel", "1", file: file, line: line)
    }

    private func choose(_ app: XCUIApplication, _ chip: String, file: StaticString = #filePath, line: UInt = #line) {
        storedMapTypeChanged = true
        let id = "frame.maptype.chip.\(chip)"
        XCTAssertTrue(element(app, id).waitForExistence(timeout: 10), "no chip \(chip)", file: file, line: line)
        // The panel grows for a moment; tap once it has settled.
        _ = waitUntil(3) { element(app, id).frame.width > 20 }
        tapCentre(app, id, file: file, line: line)
        waitProbe(app, "mapTypePanel", "0", file: file, line: line)
    }

    /// Predicted to pass while the build carries the placeholder (every CI build today); red on the plant that inverts the
    /// condition. The product's launch: today's local style, no Layers row.
    func testTheProductLaunchHasNoLayersRowWhileThePlaceholderHolds() {
        let app = launchFrame([FrameLaunch.noFix])
        waitProbe(app, "baseStyle", "local")
        waitProbe(app, "layersRow", "0")
        waitProbe(app, "mapMaxZoom", "-1")
        XCTAssertFalse(element(app, "frame.cluster.layers").exists, "the Layers row is shown while the placeholder holds")
    }

    func testTrailIsDrawnFromTheServerAndTheLayersRowSaysSo() {
        let app = launchMapTypes([Self.reset])
        waitProbe(app, "baseStyle", "server")
        waitProbe(app, "mapChosen", "TRAIL")
        waitProbe(app, "mapDrawn", "TRAIL")
        waitProbe(app, "mapMaxZoom", "18")
        let layers = element(app, "frame.cluster.layers")
        XCTAssertTrue(layers.waitForExistence(timeout: 20), "no Layers row")
        XCTAssertEqual(labelOf(layers), "Layers: Trail map. Choose the map type.")
        expectMapColour(app, Self.trailGreen, "Trail Map's green")
    }

    func testTopoFromThePanelDrawsTopoAndClosesThePanel() {
        let app = launchMapTypes([Self.reset])
        expectMapColour(app, Self.trailGreen, "Trail Map's green")
        openPanel(app)
        for chip in ["TRAIL", "TOPO", "STREET"] {
            XCTAssertTrue(element(app, "frame.maptype.chip.\(chip)").exists, "no \(chip) chip")
        }
        XCTAssertEqual(labelOf(element(app, "frame.maptype.chip.TRAIL")), "Trail")
        XCTAssertEqual(labelOf(element(app, "frame.maptype.chip.TOPO")), "Topo")
        XCTAssertEqual(labelOf(element(app, "frame.maptype.chip.STREET")), "Street")
        choose(app, "TOPO")
        XCTAssertTrue(waitUntil(5) { !element(app, "frame.maptype.panel").exists }, "the panel stayed after a chip tap")
        waitProbe(app, "mapChosen", "TOPO")
        waitProbe(app, "mapDrawn", "TOPO")
        waitProbe(app, "mapMaxZoom", "17")
        XCTAssertTrue(waitUntil(10) { self.labelOf(self.element(app, "frame.cluster.layers")) == "Layers: Topo map. Choose the map type." },
                      "the Layers row reads \(labelOf(element(app, "frame.cluster.layers")))")
        expectMapColour(app, Self.topoOrange, "Topo's raster")
    }

    func testTheChoiceIsKeptAcrossARelaunch() {
        let first = launchMapTypes([Self.reset])
        openPanel(first)
        choose(first, "STREET")
        waitProbe(first, "mapChosen", "STREET")
        expectMapColour(first, Self.streetPurple, "Street's raster")
        first.terminate()
        let app = launchMapTypes([])
        waitProbe(app, "mapChosen", "STREET")
        waitProbe(app, "mapDrawn", "STREET")
        waitProbe(app, "mapMaxZoom", "19")
        expectMapColour(app, Self.streetPurple, "Street's raster after a relaunch")
    }

    func testAScrimTapClosesThePanelWithNothingChanged() {
        let app = launchMapTypes([Self.reset])
        openPanel(app)
        let f = app.windows.firstMatch.frame
        tap(app, at: CGPoint(x: f.minX + f.width * 0.2, y: f.midY))
        waitProbe(app, "mapTypePanel", "0")
        XCTAssertTrue(waitUntil(5) { !element(app, "frame.maptype.panel").exists }, "the panel stayed after a scrim tap")
        waitProbe(app, "mapChosen", "TRAIL")
        expectMapColour(app, Self.trailGreen, "Trail Map's green")
    }

    func testAnUnknownStoredKeyOpensOnTopo() {
        storedMapTypeChanged = true // the unknown key is replaced by Topo, stored
        let app = launchMapTypes([Self.garbage])
        waitProbe(app, "mapChosen", "TOPO")
        waitProbe(app, "mapTypeLog", "The stored basemap \"satellite\" names no map type, opening on OpenTopoMap and storing that.")
        expectMapColour(app, Self.topoOrange, "Topo's raster")
    }

    /// OpenStreetMap's tile policy (apps identify themselves; the owner, 2026-12-20: "Same as Android (Recommended)"): Trail's
    /// style and tiles, Topo's raster and Street's raster fetched from the loopback server, which tallies each request's
    /// User-Agent by route. app.yml then requires every one of them to carry exactly the app's User-Agent in Android's form,
    /// "Forager/<version> (iOS <version>; <app id>; <contact>)", and nothing else. The runner reads nothing from the server
    /// itself (no networking API here).
    func testTheUserAgentEachMapRequestCarries() {
        let app = launchMapTypes([Self.reset])
        expectMapColour(app, Self.trailGreen, "Trail Map's green")
        openPanel(app)
        choose(app, "TOPO")
        expectMapColour(app, Self.topoOrange, "Topo's raster")
        openPanel(app)
        choose(app, "STREET")
        expectMapColour(app, Self.streetPurple, "Street's raster")
        waitProbe(app, "mapDrawn", "STREET")
    }

    /// The guard's control (the planner, 2026-12-20): with `frame-map-types-guard-control`, Topo's tiles are sent to the
    /// loopback server under another name for it (an outside host to the guard, its route `/guard-control`). The guard must
    /// refuse that one host (outsideHostsRefused=1) and nothing may reach the server: app.yml fails pass 3 if the server's
    /// tally holds any `guard-control` request. The app is stopped at the end, so the next test reads its own.
    func testTheGuardRefusesAnOutsideHost() {
        outsideHostsExpected = 1
        let app = launchMapTypes([Self.reset, Self.guardControl])
        openPanel(app)
        choose(app, "TOPO")
        waitProbe(app, "mapDrawn", "TOPO")
        waitProbe(app, "outsideHostsRefused", "1", timeout: 30)
        // Topo's tiles were refused, so its orange never shows (the camera checked first, as for every map check).
        expectCameraAtZeroZero(app)
        let seen = pixels(near: Self.topoOrange, around: mapCentre(app), halfSide: 20)
        XCTAssertEqual(seen.hits, 0, "Topo's tiles were drawn although their host was refused")
        checkNoOutsideHost()
        app.terminate()
    }

    /// The credit follows the drawn type in Android's words (`ui/map/BasemapStyles.kt:335-340`, `ui/map/Basemap.kt:167`,
    /// `ui/map/street/StreetMap.kt:25`), and never fades while Street's tiles are drawn (`ui/map/MapCreditStrip.kt:33-35`):
    /// still shown 8 s after it showed and after a pan.
    func testEachTypesCreditAndStreetsNeverFades() {
        let app = launchMapTypes([Self.reset])
        let credit = element(app, "frame.credit")
        XCTAssertTrue(credit.waitForExistence(timeout: 10), "no credit on Trail")
        XCTAssertEqual(labelOf(credit), "Protomaps © OpenStreetMap")
        openPanel(app)
        choose(app, "TOPO")
        XCTAssertTrue(waitUntil(5) { self.labelOf(credit) == "© OpenStreetMap, SRTM, OpenTopoMap (CC-BY-SA)" },
                      "Topo's credit is not shown in Android's words: \(labelOf(credit))")
        openPanel(app)
        choose(app, "STREET")
        XCTAssertTrue(waitUntil(5) { self.labelOf(credit) == "© OpenStreetMap contributors" },
                      "Street's credit is not shown in Android's words: \(labelOf(credit))")
        Thread.sleep(forTimeInterval: 8)
        XCTAssertTrue(credit.exists, "Street's credit faded within 8 s")
        let window = app.windows.firstMatch.frame
        point(app, window.midX - 60, window.midY + 60).press(forDuration: 0.05, thenDragTo: point(app, window.midX + 40, window.midY - 40))
        Thread.sleep(forTimeInterval: 2)
        XCTAssertTrue(credit.exists, "Street's credit faded after a pan")
        XCTAssertEqual(labelOf(credit), "© OpenStreetMap contributors")
    }

    /// The User-Agent diagnosis (the planner, 2026-12-21; app 50688639117): after Trail's tiles and Street's raster have been
    /// fetched, one line, "MAP-TYPES agent diag: ...", with how often our header hook and the URL rewrite ran, the header names
    /// the hook returned last, what became of the hook at registration, and maplibre-compose's lines about it. It reads, it
    /// does not judge: no assertion on those fields (the map checks before it are the usual ones).
    func testTheAgentDiagnosis() {
        let app = launchMapTypes([Self.reset])
        expectMapColour(app, Self.trailGreen, "Trail Map's green")
        openPanel(app)
        choose(app, "STREET")
        expectMapColour(app, Self.streetPurple, "Street's raster")
        _ = waitUntil(10) { (Int(self.probe(app)["rewriteCalls"] ?? "") ?? 0) > 0 }
        let p = probe(app)
        let fields = ["agentManager", "agentCalls", "agentLast", "agentHook", "agentLog", "rewriteCalls"].map { "\($0)=\(p[$0] ?? "absent")" }
        print("MAP-TYPES agent diag: " + fields.joined(separator: "; "))
    }

    func testAFailedTrailStyleDrawsStreetAndGreysTheTrailChip() {
        let app = launchMapTypes([Self.reset, Self.trailFails])
        waitProbe(app, "trailFellBack", "1", timeout: 45)
        waitProbe(app, "mapChosen", "TRAIL")
        waitProbe(app, "mapDrawn", "STREET")
        let logged = waitUntil(20) {
            let log = self.probe(app)["mapTypeLog"] ?? ""
            return log.hasPrefix("Trail Map style failed to load (")
                && log.hasSuffix("drawing OpenStreetMap's raster until the connection returns or the app restarts.")
        }
        XCTAssertTrue(logged, "the fallback's line: \(probe(app)["mapTypeLog"] ?? "absent")")
        expectMapColour(app, Self.streetPurple, "Street's raster standing in")
        openPanel(app)
        waitProbe(app, "mapStandsAside", "1")
        // The Trail chip: selected, filled grey, inside its left end, once the panel has settled.
        expectChipGrey(app, "frame.maptype.chip.TRAIL")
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
