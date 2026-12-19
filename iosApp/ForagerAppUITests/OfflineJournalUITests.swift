// P5 end to end (RECORD -390; the planner, 2026-12-19): the picker inside the real Journal, not the harness. The frame in
// its UI-test mode with the Journal's test mode and `journal-offline-real`: the Journal's Offline maps part over the real
// repository (P4's processOfflineMapRepository, P3's adapter and store) on its own test database, P5's picker and its
// download, and P4's list; the map runtime's request interceptor sends the tile server's placeholder base to the loopback
// server (OFFLINE_TEST_BASE, from the runner's environment). Debug builds only: every argument here acts only when the frame's
// test arguments may (a debug binary). Run by app.yml's offline-store job in pass 3; the frame's passes skip this class.
#if DEBUG
import XCTest
import UIKit

final class OfflineJournalUITests: FrameUITestCase {
    private var current: XCUIApplication?
    private var reported = false

    /// On the first failure: the Journal's probe printed, and the app's element hierarchy printed and attached (text only, no
    /// picture), before the frame's own record (FrameUITestCase) takes the issue.
    override func record(_ issue: XCTIssue) {
        if !reported, let app = current {
            reported = true
            let probe = app.descendants(matching: .any).matching(identifier: "journal.probe").firstMatch
            print("OFFLINE-JOURNAL failure probe: \(probe.exists ? probe.label : "absent")")
            let hierarchy = app.debugDescription
            print("OFFLINE-JOURNAL failure hierarchy:\n\(hierarchy)")
            let attachment = XCTAttachment(string: hierarchy)
            attachment.name = "hierarchy at the first failure"
            attachment.lifetime = .keepAlways
            add(attachment)
        }
        super.record(issue)
    }

    private func launchJournalOnTheRealStore() -> XCUIApplication {
        let app = XCUIApplication()
        app.launchArguments = [FrameLaunch.frame, FrameLaunch.probe, FrameLaunch.resetPlacement, "journal-test", "journal-offline-real"]
        let base = ProcessInfo.processInfo.environment["OFFLINE_TEST_BASE"] ?? ""
        XCTAssertFalse(base.isEmpty, "no OFFLINE_TEST_BASE in the test runner's environment")
        app.launchEnvironment = ["OFFLINE_TEST_BASE": base]
        willLaunch(app)
        current = app
        reported = false
        app.launch()
        XCTAssertTrue(app.wait(for: .runningForeground, timeout: 30), "the app did not come to the front")
        XCTAssertTrue(element(app, "frame.probe").waitForExistence(timeout: 60), "no frame.probe: the frame is not shown")
        tapCentre(app, "frame.tab.journal")
        XCTAssertTrue(element(app, "journal.probe").waitForExistence(timeout: 10), "no Journal page (probe: \(probe(app)))")
        tapCentre(app, "journal.part.offline_maps")
        // The list's first read done (offline.rows is "none" until it is; app run 50516714669 took "before" too early).
        XCTAssertTrue(waitUntil(30) { self.journal(app)["offline.budget"] != nil && self.journal(app)["offline.rows"] != "none" },
                      "the offline list was never read (journal: \(journal(app)))")
        return app
    }

    private func journal(_ app: XCUIApplication) -> [String: String] {
        var out: [String: String] = [:]
        for pair in element(app, "journal.probe").label.split(separator: ";") {
            let kv = pair.split(separator: "=", maxSplits: 1).map(String.init)
            if kv.count == 2 { out[kv[0]] = kv[1] }
        }
        return out
    }

    /// After the confirmation: gone from XCUITest's view and from the app's (the Journal's probe: presented=0).
    private func waitDismissed(_ app: XCUIApplication, _ alert: XCUIElement) {
        XCTAssertTrue(alert.waitForNonExistence(timeout: 5), "the \"Download this area?\" confirmation did not go away")
        XCTAssertTrue(waitUntil(5) { self.journal(app)["presented"] == "0" }, "the app still presents a view controller: \(probes(app))")
    }


    /// The radius set exactly (app run 50524099243: adjust lands off by one or two kilometres, and stepping it by a quarter of a
    /// kilometre's width moved nothing or jumped): a search on the slider's position, by halves, reading "Radius:" each time,
    /// to [km] in kilometres or its whole miles (as the picker prints them). It needs only that a further position never gives
    /// a smaller radius.
    private func setRadius(_ app: XCUIApplication, km: Int) {
        let slider = app.sliders["Radius"]
        XCTAssertTrue(slider.waitForExistence(timeout: 20), "no Radius slider")
        let radius = app.staticTexts.matching(NSPredicate(format: "label BEGINSWITH 'Radius: '")).firstMatch
        func reading() -> (Int, Bool)? {
            let parts = radius.label.replacingOccurrences(of: "Radius: ", with: "").split(separator: " ")
            guard parts.count == 2, let n = Int(parts[0]) else { return nil }
            return (n, parts[1] == "mi")
        }
        var lo = 0.0, hi = 1.0
        for _ in 0..<12 {
            let p = (lo + hi) / 2
            slider.adjust(toNormalizedSliderPosition: CGFloat(p))
            Thread.sleep(forTimeInterval: 0.3)
            guard let (n, miles) = reading() else { continue }
            let want = miles ? Int((Double(km) * 0.621371).rounded()) : km
            if n == want { return }
            if n < want { lo = p } else { hi = p }
        }
        XCTFail("the radius never read \(km) km: \(radius.label)")
    }

    private func rows(_ app: XCUIApplication) -> [String] {
        (journal(app)["offline.rows"] ?? "").split(separator: ",").map(String.init).filter { $0 != "none" }
    }

    /// The Journal's probe and the frame's (its touch line with what UIKit saw), for a failure's message.
    private func probes(_ app: XCUIApplication) -> String {
        let j = element(app, "journal.probe")
        let f = element(app, "frame.probe")
        return "journal: \(j.exists ? j.label : "absent") | frame: \(f.exists ? f.label : "absent")"
    }

    /// The product question (the planner, after app run 50524099243), through the real Journal: the confirmation opened and
    /// answered Cancel (nothing downloads), then the Journal's Tracks segment tapped 0.2, 0.5, 1, 2 and 3 s after XCUITest sees
    /// it gone (each round from the Offline maps part), each landed (the part changed) or lost, with the window probe's samples
    /// from the close. Gated as the harness's was: the taps at 2 and 3 s land; from 1 s on, presented=0 and ignoring=0.
    func testTapsOnTheJournalAfterTheConfirmationClosesLand() {
        let app = launchJournalOnTheRealStore()
        var report: [String] = []
        for delay in [0.2, 0.5, 1.0, 2.0, 3.0] {
            if journal(app)["part"] != "OFFLINE_MAPS" {
                tapCentre(app, "journal.part.offline_maps")
                XCTAssertTrue(waitUntil(5) { self.journal(app)["part"] == "OFFLINE_MAPS" }, "the Offline maps part did not come back: \(probes(app))")
            }
            Thread.sleep(forTimeInterval: 1)
            let button = element(app, "offline.picker.download").frame
            tap(app, at: CGPoint(x: button.midX, y: button.midY))
            let alert = app.alerts["Download this area?"]
            XCTAssertTrue(alert.waitForExistence(timeout: 10), "no \"Download this area?\" confirmation")
            alert.buttons["Cancel"].coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.5)).tap()
            XCTAssertTrue(alert.waitForNonExistence(timeout: 5), "the confirmation did not go away")
            Thread.sleep(forTimeInterval: delay)
            tapCentre(app, "journal.part.tracks")
            let landed = waitUntil(2) { self.journal(app)["part"] == "TRACKS" }
            let j = journal(app)
            report.append("\(delay)s=\(landed ? "landed" : "lost")")
            print("OFFLINE-JOURNAL tap \(delay) s after the close: \(landed ? "landed" : "lost"); afterClose: \(j["afterClose"] ?? "none")")
            if delay >= 2.0 { XCTAssertTrue(landed, "a tap \(delay) s after the confirmation closed was lost: \(probes(app))") }
            let late = (j["afterClose"] ?? "").split(separator: "|").filter { s in
                (Int(s.split(separator: ":").first?.dropLast(2) ?? "") ?? 0) >= 1000
            }
            XCTAssertFalse(late.isEmpty, "no window samples from 1 s after the close: \(probes(app))")
            XCTAssertTrue(late.allSatisfy { $0.contains("presented=0") && $0.contains("ignoring=0") },
                          "a view controller still presented, or interaction ignored, 1 s or more after the close: \(late)")
        }
        print("OFFLINE-JOURNAL taps after the close: \(report.joined(separator: ", "))")
    }

    /// The download outlives the picker (moved here from the harness, app run 50524099243): a 5 km download (a store of its
    /// own) started, the Journal switched to Tracks (the picker leaves the composition) for 3 s and back; the download goes on
    /// to its end and the area reaches the list.
    func testTheDownloadOutlivesThePickerLeavingTheJournalPart() {
        let app = launchJournalOnTheRealStore()
        let before = rows(app)
        setRadius(app, km: 5)
        let button = element(app, "offline.picker.download").frame
        tap(app, at: CGPoint(x: button.midX, y: button.midY))
        let alert = app.alerts["Download this area?"]
        XCTAssertTrue(alert.waitForExistence(timeout: 10), "no \"Download this area?\" confirmation")
        alert.buttons["Download"].coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.5)).tap()
        waitDismissed(app, alert)
        let status = element(app, "offline.picker.status")
        XCTAssertTrue(status.exists && status.label.hasSuffix("%"), "no download running before leaving: \(status.exists ? status.label : "no status") | \(probes(app))")
        tapCentre(app, "journal.part.tracks")
        XCTAssertTrue(waitUntil(5) { self.journal(app)["part"] == "TRACKS" }, "the Tracks part did not open: \(probes(app))")
        Thread.sleep(forTimeInterval: 3)
        tapCentre(app, "journal.part.offline_maps")
        XCTAssertTrue(waitUntil(5) { self.journal(app)["part"] == "OFFLINE_MAPS" }, "the Offline maps part did not come back: \(probes(app))")
        XCTAssertTrue(waitUntil(240) { self.rows(app).count == before.count + 1 },
                      "the download did not outlive the picker: \(probes(app))")
    }

    /// The product path (app run 50508171648's lost tap): while a 5 km download runs in the real Journal, a tap on the
    /// Journal's own control (the Tracks part, then Offline maps again) takes, through the frame's tap check (FrameUITestCase:
    /// what UIKit and Compose each saw of it).
    func testAJournalControlTakesATapWhileADownloadRuns() {
        let app = launchJournalOnTheRealStore()
        let slider = app.sliders["Radius"]
        XCTAssertTrue(slider.waitForExistence(timeout: 20), "no Radius slider in the Journal's picker")
        setRadius(app, km: 5)
        let button = element(app, "offline.picker.download").frame
        tap(app, at: CGPoint(x: button.midX, y: button.midY))
        let alert = app.alerts["Download this area?"]
        XCTAssertTrue(alert.waitForExistence(timeout: 10), "no \"Download this area?\" confirmation")
        alert.buttons["Download"].coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.5)).tap()
        waitDismissed(app, alert)
        let status = element(app, "offline.picker.status")
        XCTAssertTrue(status.exists && status.label.hasSuffix("%"), "no download running at the tap: \(status.exists ? status.label : "no status") | \(probes(app))")
        tapCentre(app, "journal.part.tracks")
        XCTAssertTrue(waitUntil(5) { self.journal(app)["part"] == "TRACKS" }, "the tap during a download did not reach the Journal: \(probes(app))")
        tapCentre(app, "journal.part.offline_maps")
        XCTAssertTrue(waitUntil(5) { self.journal(app)["part"] == "OFFLINE_MAPS" }, "the second tap did not reach the Journal: \(probes(app))")
        print("OFFLINE-JOURNAL taps during a download: \(probes(app))")
    }

    /// In the real Journal: a small area downloaded through the picker against the loopback server appears in P4's
    /// "Downloaded Maps" with its row line, after the download's end; then a drag on the picker's map moves "Pin at" while
    /// the Journal's page stays where it was (its part control and its "Downloaded Maps" heading do not move).
    func testThePickerInTheJournalDownloadsAnAreaIntoItsListAndItsMapTakesItsDrags() {
        let app = launchJournalOnTheRealStore()
        let before = rows(app)
        print("OFFLINE-JOURNAL rows before: \(before)")

        // The download: 1 km at the world's centre (the owner's whole-world opening; no position, no last pick here).
        let slider = app.sliders["Radius"]
        XCTAssertTrue(slider.waitForExistence(timeout: 20), "no Radius slider in the Journal's picker")
        slider.adjust(toNormalizedSliderPosition: 0.0)
        XCTAssertTrue(waitUntil(10) { self.element(app, "offline.picker.estimate").label.hasPrefix("~") }, "no estimate line")
        let button = element(app, "offline.picker.download").frame
        tap(app, at: CGPoint(x: button.midX, y: button.midY))
        let alert = app.alerts["Download this area?"]
        XCTAssertTrue(alert.waitForExistence(timeout: 10), "no \"Download this area?\" confirmation")
        alert.buttons["Download"].coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.5)).tap()
        waitDismissed(app, alert)
        XCTAssertTrue(waitUntil(240) { self.rows(app).count == before.count + 1 },
                      "the area did not reach the list after the download's end (journal: \(journal(app)))")
        let added = rows(app).first { !before.contains($0) } ?? "?"
        let line = journal(app)["offline.line.\(added)"] ?? ""
        print("OFFLINE-JOURNAL new row \(added): \(line)")
        XCTAssertTrue(line.hasPrefix("Region ") && line.contains(" radius · ") && line.contains(" · downloaded "), "row line: \(line)")

        // The drag: the map moves under the pin; the page around it does not scroll.
        let map = element(app, "offline.picker.map")
        let part = element(app, "journal.part.offline_maps").frame
        let heading = element(app, "journal.offline.heading").frame
        let pinBefore = element(app, "offline.picker.pinat").label
        let from = map.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.6))
        let to = map.coordinate(withNormalizedOffset: CGVector(dx: 0.3, dy: 0.2))
        from.press(forDuration: 0.1, thenDragTo: to)
        XCTAssertTrue(waitUntil(10) { self.element(app, "offline.picker.pinat").label != pinBefore }, "\"Pin at\" did not move: \(pinBefore)")
        XCTAssertEqual(element(app, "journal.part.offline_maps").frame.minY, part.minY, accuracy: 1, "the Journal's page moved under the drag")
        XCTAssertEqual(element(app, "journal.offline.heading").frame.minY, heading.minY, accuracy: 1, "the list scrolled under the drag")
        print("OFFLINE-JOURNAL drag: \(pinBefore) -> \(element(app, "offline.picker.pinat").label)")
    }
}
#endif
