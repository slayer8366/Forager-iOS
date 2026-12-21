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
    /// P6b, the guard: the harness's map asked for no outside host (its `offline.guard` element, read at the test's end).
    override func tearDownWithError() throws {
        try super.tearDownWithError()
        let app = XCUIApplication()
        guard app.state == .runningForeground else { return }
        let guardElement = app.descendants(matching: .any).matching(identifier: "offline.guard").firstMatch
        XCTAssertTrue(guardElement.exists, "MAP GUARD: the harness shows no offline.guard element")
        if guardElement.exists {
            XCTAssertEqual(guardElement.label, "outsideHostsRefused=0", "MAP GUARD: the harness's map asked for an outside host")
        }
    }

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

    /// An element's label, or "absent": reading a label of an element that does not exist ends the test whatever
    /// continueAfterFailure says (app run 50768258449's lessons), so every read here is guarded.
    private func labelOf(_ e: XCUIElement) -> String {
        e.exists ? e.label : "absent"
    }

    private func pickerProbe(_ app: XCUIApplication) -> [String: String] {
        var out: [String: String] = [:]
        for pair in labelOf(pickerElement(app, "offline.picker.probe")).split(separator: ";") {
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


    /// The repository's side of the probe, for a failure's message: the open, the listings (count, when the last began, how
    /// it ended, in ms since the harness started), whether refresh ran, the read-failure line, the database's files at launch.
    private func repositoryLine(_ app: XCUIApplication) -> String {
        let p = pickerProbe(app)
        return ["repoOpen", "listReads", "listResult", "refreshRan", "readError", "dbAtLaunch", "downloads", "status"]
            .map { "\($0)=\(p[$0] ?? "absent")" }.joined(separator: " ")
    }

    /// With the budget spent (three synthetic areas listed), the estimate line says so, and Download is refused in Android's
    /// words before anything is asked of the repository.
    func testOverTheBudgetIsRefusedBeforeAnyDownload() {
        let app = launch("budget")
        let estimate = pickerElement(app, "offline.picker.estimate")
        XCTAssertTrue(pickerWait(20) { self.labelOf(estimate).contains("exceeds your remaining budget of") },
                      "the estimate line does not say the budget is exceeded: \(labelOf(estimate)); \(repositoryLine(app))")
        downloadThroughTheConfirmation(app, expectBody: "around the pin · about")
        XCTAssertTrue(pickerWait(20) { self.pickerProbe(app)["status"] == "failed" }, "no refusal: \(repositoryLine(app))")
        let status = pickerElement(app, "offline.picker.status")
        let refused = { (s: String) in s.hasPrefix("This region needs about ") && s.hasSuffix("Delete a region or pick a smaller radius.") }
        XCTAssertTrue(pickerWait(10) { refused(self.labelOf(status)) }, "status: \(labelOf(status)); \(repositoryLine(app))")
        let p = pickerProbe(app)
        XCTAssertEqual(p["downloads"], "0", "a download was asked of the repository over the budget: \(repositoryLine(app))")
        XCTAssertEqual(p["ended"], "0")
    }

    /// The probe as one line, for a failure's message (every field: status, mainGapMaxMs, the interceptor's
    /// calls and times, the window probe).
    private func probeLine(_ app: XCUIApplication) -> String {
        let e = pickerElement(app, "offline.picker.probe")
        return e.exists ? e.label : "absent"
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
