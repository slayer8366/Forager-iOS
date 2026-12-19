// P5, picking and downloading an area (RECORD -390): the product picker (OfflinePicker, OfflineDownloads, P3's repository and
// store, the native confirmation) in its harness (`offline-picker-test`), against the loopback tile server through the map
// runtime's request interceptor, the only test-only part. Run by app.yml's offline-store job, in its third pass (the server
// started again after P3's tests); the frame's passes skip this class.
//
// The server's base comes only from the runner's environment (TEST_RUNNER_OFFLINE_TEST_BASE). Taps are at screen
// coordinates. The helpers are named apart from FrameUITestSupport's XCTestCase extension (element, probe, waitUntil,
// tapCentre), which a same-named method here would override (app run 50490527252). The harness's probe carries the status, counts and the number of areas, never a URL.
#if DEBUG
import XCTest
import UIKit

final class OfflinePickerUITests: XCTestCase {
    private var current: XCUIApplication?
    private var reported = false

    override func setUp() {
        continueAfterFailure = false
        current = nil
        reported = false
    }

    /// On a test's first failure: the harness probe printed, and the app's element hierarchy printed and attached (text only,
    /// no picture: RECORD -212, "World view only").
    override func record(_ issue: XCTIssue) {
        if !reported, let app = current {
            reported = true
            let probe = app.descendants(matching: .any).matching(identifier: "offline.picker.probe").firstMatch
            print("OFFLINE-PICKER failure probe: \(probe.exists ? probe.label : "absent")")
            let hierarchy = app.debugDescription
            print("OFFLINE-PICKER failure hierarchy:\n\(hierarchy)")
            let attachment = XCTAttachment(string: hierarchy)
            attachment.name = "hierarchy at the first failure"
            attachment.lifetime = .keepAlways
            add(attachment)
        }
        super.record(issue)
    }

    private func launch(_ phase: String) -> XCUIApplication {
        let app = XCUIApplication()
        app.launchArguments = ["offline-picker-test", "offline-picker-phase=\(phase)"]
        let base = ProcessInfo.processInfo.environment["OFFLINE_TEST_BASE"] ?? ""
        XCTAssertFalse(base.isEmpty, "no OFFLINE_TEST_BASE in the test runner's environment")
        app.launchEnvironment = ["OFFLINE_TEST_BASE": base]
        current = app
        app.launch()
        XCTAssertTrue(app.wait(for: .runningForeground, timeout: 30), "the app did not come to the front")
        XCTAssertTrue(pickerElement(app, "offline.picker.probe").waitForExistence(timeout: 60), "no harness probe")
        return app
    }

    private func pickerElement(_ app: XCUIApplication, _ id: String) -> XCUIElement {
        app.descendants(matching: .any).matching(identifier: id).firstMatch
    }

    private func pickerProbe(_ app: XCUIApplication) -> [String: String] {
        var out: [String: String] = [:]
        for pair in pickerElement(app, "offline.picker.probe").label.split(separator: ";") {
            let kv = pair.split(separator: "=", maxSplits: 1)
            if kv.count == 2 { out[String(kv[0])] = String(kv[1]) }
        }
        return out
    }

    private func pickerWait(_ timeout: TimeInterval, _ condition: () -> Bool) -> Bool {
        let deadline = Date().addingTimeInterval(timeout)
        while Date() < deadline {
            if condition() { return true }
            Thread.sleep(forTimeInterval: 0.5)
        }
        return condition()
    }

    private func pickerTap(_ e: XCUIElement) {
        e.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.5)).tap()
    }

    /// The radius slider to 1 km (iPhone's own slider, labelled "Radius").
    private func radiusToOne(_ app: XCUIApplication) {
        let slider = app.sliders["Radius"]
        XCTAssertTrue(slider.waitForExistence(timeout: 20), "no Radius slider")
        slider.adjust(toNormalizedSliderPosition: 0.0)
        XCTAssertTrue(pickerWait(10) { self.pickerElement(app, "offline.picker.estimate").label.hasPrefix("~") }, "no estimate line")
    }

    /// The radius set exactly (app run 50516714669: one adjust can land a kilometre or two off): adjust to the place [km]
    /// should be, then step a quarter-kilometre's width either way until "Radius:" reads it, in km or in mi.
    private func setRadius(_ app: XCUIApplication, km: Int, labels: [String]) {
        let slider = app.sliders["Radius"]
        XCTAssertTrue(slider.waitForExistence(timeout: 20), "no Radius slider")
        let radius = app.staticTexts.matching(NSPredicate(format: "label BEGINSWITH 'Radius: '")).firstMatch
        let base = Double(km - 1) / 23.0
        for k in [0, 1, -1, 2, -2, 3, -3, 4, -4] {
            slider.adjust(toNormalizedSliderPosition: CGFloat(min(1.0, max(0.0, base + Double(k) * 0.25 / 23.0))))
            if pickerWait(2, { labels.contains(radius.label) }) { return }
        }
        XCTFail("the radius never read \(labels): \(radius.label)")
    }

    /// After the confirmation: gone from XCUITest's view and from the app's (no view controller presented over the root).
    private func waitDismissed(_ app: XCUIApplication, _ alert: XCUIElement) {
        XCTAssertTrue(alert.waitForNonExistence(timeout: 5), "the \"Download this area?\" confirmation did not go away")
        XCTAssertTrue(pickerWait(5) { self.pickerProbe(app)["presented"] == "0" }, "the app still presents a view controller: \(probeLine(app))")
    }

    /// Download Maps, the confirmation, Download.
    private func downloadThroughTheConfirmation(_ app: XCUIApplication, expectBody: String) {
        pickerTap(pickerElement(app, "offline.picker.download"))
        let alert = app.alerts["Download this area?"]
        XCTAssertTrue(alert.waitForExistence(timeout: 10), "no \"Download this area?\" confirmation")
        let body = alert.staticTexts.allElementsBoundByIndex.map { $0.label }.joined(separator: " | ")
        print("OFFLINE-PICKER confirmation: \(body)")
        XCTAssertTrue(body.contains(expectBody), "the confirmation's body: \(body)")
        pickerTap(alert.buttons["Download"])
        // The next tap waits for the dismissal as the app sees it too (runs 50494989181 to 50516714669).
        waitDismissed(app, alert)
    }

    /// Opened on the whole world, 1 km at the world's centre, Download Maps, the confirmation, the download to its end:
    /// one area more, the end said once, the tile server reached only through the rewrite.
    func testPickConfirmAndDownloadAnArea() {
        let app = launch("picker")
        XCTAssertTrue(pickerWait(20) { self.pickerProbe(app)["status"] == "idle" })
        let before = Int(pickerProbe(app)["areas"] ?? "") ?? -1
        radiusToOne(app)
        print("OFFLINE-PICKER \(pickerElement(app, "offline.picker.pinat").label) \(pickerElement(app, "offline.picker.estimate").label)")
        downloadThroughTheConfirmation(app, expectBody: "1 km around the pin · about")
        XCTAssertTrue(pickerWait(240) { self.pickerProbe(app)["status"] == "succeeded" }, "the download did not succeed: \(pickerProbe(app))")
        let p = pickerProbe(app)
        print("OFFLINE-PICKER after: \(p)")
        XCTAssertEqual(p["ended"], "1")
        XCTAssertEqual(Int(p["areas"] ?? "") ?? -1, before + 1, "the area is not listed")
        XCTAssertGreaterThan(Int(p["rewritten"] ?? "") ?? 0, 0, "nothing reached the loopback server through the rewrite")
    }

    /// The picker closed while its download runs and opened again: the download goes on to its end (it is the process's).
    /// 5 km at 0,0 (164 tiles from zoom 10 to 15, every one inside the loopback server's box, each held 1 s by pass 3's
    /// server), so the download lasts long enough to be closed during it (run 50501539944: 1 km ended before it was seen).
    func testTheDownloadOutlivesThePicker() {
        let app = launch("picker")
        XCTAssertTrue(pickerWait(20) { self.pickerProbe(app)["status"] == "idle" })
        let before = Int(pickerProbe(app)["areas"] ?? "") ?? -1
        radiusToFive(app)
        downloadThroughTheConfirmation(app, expectBody: "around the pin · about")
        XCTAssertTrue(pickerWait(20) { self.pickerProbe(app)["status"] == "downloading" }, "no download started: \(pickerProbe(app))")
        pickerTap(pickerElement(app, "offline.picker.toggle"))
        XCTAssertTrue(pickerWait(5) { self.pickerProbe(app)["shown"] == "false" }, "the picker did not close: \(probeLine(app))")
        Thread.sleep(forTimeInterval: 3)
        pickerTap(pickerElement(app, "offline.picker.toggle"))
        XCTAssertTrue(pickerWait(5) { self.pickerProbe(app)["shown"] == "true" }, "the picker did not open again")
        XCTAssertTrue(pickerWait(240) { self.pickerProbe(app)["status"] == "succeeded" }, "the download did not outlive the picker: \(probeLine(app))")
        let p = pickerProbe(app)
        print("OFFLINE-PICKER outlives after: \(p)")
        XCTAssertEqual(p["toggles"], "2", "the toggle's taps that reached the harness")
        XCTAssertEqual(p["ended"], "1")
        XCTAssertEqual(Int(p["areas"] ?? "") ?? -1, before + 1)
    }

    /// With the budget spent (three synthetic areas listed), the estimate line says so, and Download is refused in Android's
    /// words before anything is asked of the repository.
    func testOverTheBudgetIsRefusedBeforeAnyDownload() {
        let app = launch("budget")
        XCTAssertTrue(pickerWait(20) { self.pickerElement(app, "offline.picker.estimate").label.contains("exceeds your remaining budget of") },
                      "the estimate line does not say the budget is exceeded: \(pickerElement(app, "offline.picker.estimate").label)")
        downloadThroughTheConfirmation(app, expectBody: "around the pin · about")
        XCTAssertTrue(pickerWait(20) { self.pickerProbe(app)["status"] == "failed" }, "no refusal: \(pickerProbe(app))")
        let status = pickerElement(app, "offline.picker.status").label
        XCTAssertTrue(status.hasPrefix("This region needs about ") && status.hasSuffix("Delete a region or pick a smaller radius."), "status: \(status)")
        let p = pickerProbe(app)
        XCTAssertEqual(p["downloads"], "0", "a download was asked of the repository over the budget")
        XCTAssertEqual(p["ended"], "0")
    }

    /// The probe as one line, for a failure's message (every field: status, toggles, mainGapMaxMs, the interceptor's
    /// calls and times, what UIKit saw of each touch).
    private func probeLine(_ app: XCUIApplication) -> String {
        let e = pickerElement(app, "offline.picker.probe")
        return e.exists ? e.label : "absent"
    }

    /// 5 km (the slider's thumb lands on 5 or 6 km; either is 164 tiles, all inside the loopback server's box).
    private func radiusToFive(_ app: XCUIApplication) {
        setRadius(app, km: 5, labels: ["Radius: 5 km", "Radius: 3 mi"])
        XCTAssertEqual(pickerElement(app, "offline.picker.estimate").label, "~164 tiles")
    }

    /// Separating test 1 (app run 50508171648): a tap after a confirmation answered Cancel, with no download at all, reaches
    /// the harness's toggle. Red here (toggles=0) points at the alert's dismissal, not at a download.
    func testATapAfterACancelledConfirmationReachesThePicker() {
        let app = launch("picker")
        XCTAssertTrue(pickerWait(20) { self.pickerProbe(app)["status"] == "idle" })
        radiusToOne(app)
        pickerTap(pickerElement(app, "offline.picker.download"))
        let alert = app.alerts["Download this area?"]
        XCTAssertTrue(alert.waitForExistence(timeout: 10), "no \"Download this area?\" confirmation")
        pickerTap(alert.buttons["Cancel"])
        waitDismissed(app, alert)
        XCTAssertEqual(pickerProbe(app)["status"], "idle", "Cancel started something: \(probeLine(app))")
        pickerTap(pickerElement(app, "offline.picker.toggle"))
        XCTAssertTrue(pickerWait(5) { self.pickerProbe(app)["toggles"] == "1" && self.pickerProbe(app)["shown"] == "false" },
                      "the tap after a cancelled confirmation did not reach the toggle: \(probeLine(app))")
    }

    /// Separating test 2: a tap once the confirmation is gone as the app sees it, while a 5 km download (a store of its own,
    /// so no tile is already there) runs, reaches the harness's toggle.
    /// Red here (toggles=0, status=downloading) points at the running download (the main thread: mainGapMaxMs, and whether the
    /// test's own rewrite took it: interceptMsTotal, interceptMsMax), not at the alert.
    func testATapWhileADownloadRunsReachesThePicker() {
        let app = launch("picker")
        XCTAssertTrue(pickerWait(20) { self.pickerProbe(app)["status"] == "idle" })
        radiusToFive(app)
        downloadThroughTheConfirmation(app, expectBody: "around the pin · about 164 tiles")
        XCTAssertEqual(pickerProbe(app)["status"], "downloading", "the download ended before the tap could be made: \(probeLine(app))")
        pickerTap(pickerElement(app, "offline.picker.toggle"))
        XCTAssertTrue(pickerWait(5) { self.pickerProbe(app)["toggles"] == "1" },
                      "the tap during a running download did not reach the toggle: \(probeLine(app))")
        print("OFFLINE-PICKER tap during a download: \(probeLine(app))")
    }

    /// The product question (the planner, after app run 50516714669): taps on the toggle 0.2, 0.5, 1, 2 and 3 s after the
    /// confirmation closes (answered Cancel, nothing downloading; each from the picker shown), which land, and the app's windows
    /// from the close every 100 ms for 2 s. A tap at 2 or 3 s lost, or a view controller still presented or interaction still
    /// ignored from 1 s on, is a product fault; earlier taps are recorded, not gated (the dismissal animation).
    func testTapsAfterTheConfirmationClosesLandFromTheEndOfItsDismissal() {
        let app = launch("picker")
        XCTAssertTrue(pickerWait(20) { self.pickerProbe(app)["status"] == "idle" })
        radiusToOne(app)
        var report: [String] = []
        for delay in [0.2, 0.5, 1.0, 2.0, 3.0] {
            if pickerProbe(app)["shown"] != "true" {
                pickerTap(pickerElement(app, "offline.picker.toggle"))
                XCTAssertTrue(pickerWait(5) { self.pickerProbe(app)["shown"] == "true" }, "the picker did not open again: \(probeLine(app))")
            }
            Thread.sleep(forTimeInterval: 1)
            let before = Int(pickerProbe(app)["toggles"] ?? "") ?? -1
            pickerTap(pickerElement(app, "offline.picker.download"))
            let alert = app.alerts["Download this area?"]
            XCTAssertTrue(alert.waitForExistence(timeout: 10), "no \"Download this area?\" confirmation")
            pickerTap(alert.buttons["Cancel"])
            XCTAssertTrue(alert.waitForNonExistence(timeout: 5), "the confirmation did not go away")
            Thread.sleep(forTimeInterval: delay)
            pickerTap(pickerElement(app, "offline.picker.toggle"))
            Thread.sleep(forTimeInterval: 2)
            let p = pickerProbe(app)
            let landed = (Int(p["toggles"] ?? "") ?? -1) > before
            report.append("\(delay)s=\(landed ? "landed" : "lost")")
            print("OFFLINE-PICKER tap \(delay) s after the close: \(landed ? "landed" : "lost"); afterClose: \(p["afterClose"] ?? "none")")
            if delay >= 2.0 { XCTAssertTrue(landed, "a tap \(delay) s after the confirmation closed was lost: \(probeLine(app))") }
            let late = (p["afterClose"] ?? "").split(separator: "|").filter { s in
                let ms = Int(s.split(separator: ":").first?.dropLast(2) ?? "") ?? 0
                return ms >= 1000
            }
            XCTAssertFalse(late.isEmpty, "no window samples from 1 s after the close: \(probeLine(app))")
            XCTAssertTrue(late.allSatisfy { $0.contains("presented=0") && $0.contains("ignoring=0") },
                          "a view controller still presented, or interaction ignored, 1 s or more after the close: \(late)")
        }
        print("OFFLINE-PICKER taps after the close: \(report.joined(separator: ", "))")
    }

    /// A drag on the map moves the map under the pin ("Pin at" changes): the map owns its drags inside a scrolling page.
    func testADragOnTheMapMovesThePin() {
        let app = launch("picker")
        radiusToOne(app)
        let map = pickerElement(app, "offline.picker.map")
        XCTAssertTrue(map.waitForExistence(timeout: 10))
        let pin = pickerElement(app, "offline.picker.pinat")
        Thread.sleep(forTimeInterval: 2)
        let before = pin.label
        let start = map.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.5))
        let end = map.coordinate(withNormalizedOffset: CGVector(dx: 0.2, dy: 0.2))
        start.press(forDuration: 0.1, thenDragTo: end)
        XCTAssertTrue(pickerWait(10) { pin.label != before }, "\"Pin at\" did not move: \(before)")
        print("OFFLINE-PICKER drag: \(before) -> \(pin.label)")
    }
}
#endif
