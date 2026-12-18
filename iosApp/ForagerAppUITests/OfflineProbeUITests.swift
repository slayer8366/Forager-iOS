// P0, the offline maps probe (evidence branch app-offline-probe, never merged; the pre-build
// notes/ios-prebuild/2026-12-17-offline-maps.md, section 5). Run only by app.yml's offline-probe job, in order, around a
// loopback tile server that job starts and stops (tools/offline-probe-server.py); the frame's passes skip this class.
//
// The server's base comes only from the runner's environment: the job sets TEST_RUNNER_OFFLINE_PROBE_BASE, which the test
// runner sees as OFFLINE_PROBE_BASE and hands to the app. Nothing here names it. Lines are printed with the prefix
// "OFFLINE-PROBE" for the job's log; they carry counts and states only.
#if DEBUG
import XCTest
import UIKit

final class OfflineProbeUITests: XCTestCase {
    override func setUp() {
        continueAfterFailure = true
    }

    /// Launches the app on the probe's [phase] and returns its lines once it says "done" (or what it said by [timeout]).
    private func runProbe(_ phase: String, draw: String? = nil, timeout: TimeInterval) -> (XCUIApplication, [String]) {
        let app = XCUIApplication()
        var args = ["offline-probe", "offline-probe-phase=\(phase)"]
        if let draw { args.append("offline-probe-draw=\(draw)") }
        app.launchArguments = args
        let base = ProcessInfo.processInfo.environment["OFFLINE_PROBE_BASE"] ?? ""
        XCTAssertFalse(base.isEmpty, "no OFFLINE_PROBE_BASE in the test runner's environment")
        app.launchEnvironment = ["OFFLINE_PROBE_BASE": base]
        app.launch()
        XCTAssertTrue(app.wait(for: .runningForeground, timeout: 30), "the app did not come to the front")
        let probe = app.descendants(matching: .any).matching(identifier: "offline.probe").firstMatch
        XCTAssertTrue(probe.waitForExistence(timeout: 60), "no offline.probe: the probe is not shown")
        let deadline = Date().addingTimeInterval(timeout)
        var lines: [String] = []
        while Date() < deadline {
            lines = probe.exists ? probe.label.split(separator: ";").map(String.init) : []
            if lines.contains("done") { break }
            Thread.sleep(forTimeInterval: 2)
        }
        for line in lines { print("OFFLINE-PROBE \(phase)\(draw.map { "/" + $0 } ?? ""): \(line)") }
        XCTAssertTrue(lines.contains("done"), "the probe did not finish its \(phase) phase in \(Int(timeout)) s")
        return (app, lines)
    }

    /// Counts pixels near #00C000 (the server's tile colour) in a square of [halfSide] points around the screen's centre.
    private func greenFraction(halfSide: CGFloat) -> Double {
        let shot = XCUIScreen.main.screenshot()
        guard let cg = shot.image.cgImage else { return -1 }
        let scale = CGFloat(cg.width) / shot.image.size.width
        let centre = CGPoint(x: shot.image.size.width / 2, y: shot.image.size.height / 2)
        let x0 = Int((centre.x - halfSide) * scale), y0 = Int((centre.y - halfSide) * scale)
        let x1 = Int((centre.x + halfSide) * scale), y1 = Int((centre.y + halfSide) * scale)
        let w = cg.width, h = cg.height
        var data = [UInt8](repeating: 0, count: w * h * 4)
        let drawn: Bool = data.withUnsafeMutableBytes { raw in
            guard let ctx = CGContext(data: raw.baseAddress, width: w, height: h, bitsPerComponent: 8, bytesPerRow: w * 4,
                                      space: CGColorSpaceCreateDeviceRGB(),
                                      bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue) else { return false }
            ctx.draw(cg, in: CGRect(x: 0, y: 0, width: w, height: h))
            return true
        }
        guard drawn, x1 > x0, y1 > y0 else { return -1 }
        var green = 0
        for y in y0..<y1 {
            for x in x0..<x1 {
                let o = (y * w + x) * 4
                if data[o] <= 60 && data[o + 1] >= 150 && data[o + 2] <= 60 { green += 1 }
            }
        }
        return Double(green) / Double((x1 - x0) * (y1 - y0))
    }

    /// Server up: the direct pack must complete (gating); the placeholder pack's outcome answers whether rewriteUrl reaches
    /// a pack's downloads (recorded).
    func test1DownloadWithTheServerUp() {
        let (_, lines) = runProbe("download", timeout: 420)
        XCTAssertTrue(lines.contains { $0.hasPrefix("pack probe-direct end healthy status=complete") },
                      "the direct pack did not complete")
    }

    /// Server stopped, relaunched: the store lists what it holds; a pack over an unserved area reports its error (recorded).
    func test2ListAfterARelaunchWithTheServerStopped() {
        let (_, lines) = runProbe("list", timeout: 180)
        XCTAssertTrue(lines.contains { $0.hasPrefix("store state=ready") }, "the store did not open after the relaunch")
    }

    /// Server stopped: the map loads the direct pack's style URL at 0,0 z11; its tiles must be drawn from the store (gating).
    func test3DrawTheDirectPackFromTheStore() {
        _ = runProbe("draw", draw: "direct", timeout: 90)
        Thread.sleep(forTimeInterval: 3)
        let fraction = greenFraction(halfSide: 60)
        print("OFFLINE-PROBE draw/direct: green fraction \(String(format: "%.3f", fraction))")
        XCTAssertGreaterThanOrEqual(fraction, 0.5, "the direct pack's tiles were not drawn from the store")
    }

    /// Server stopped: the same with the placeholder style URL (recorded, not gating): drawn only if the store answers for
    /// the URL before the rewrite.
    func test4DrawThePlaceholderPackFromTheStore() {
        _ = runProbe("draw", draw: "placeholder", timeout: 90)
        Thread.sleep(forTimeInterval: 3)
        let fraction = greenFraction(halfSide: 60)
        print("OFFLINE-PROBE draw/placeholder: green fraction \(String(format: "%.3f", fraction))")
    }

    /// Server stopped: every pack deleted; the store lists none after (gating); the file's bytes before and after (recorded).
    func test5DeleteEveryPack() {
        let (_, lines) = runProbe("delete", timeout: 120)
        XCTAssertTrue(lines.contains("list packs=0"), "packs remain after the delete")
    }
}
#endif
