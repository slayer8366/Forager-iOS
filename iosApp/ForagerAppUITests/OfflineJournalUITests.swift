// P5 end to end (RECORD -390; the planner, 2026-12-19): the picker inside the real Journal, not the harness. The frame in
// its UI-test mode with the Journal's test mode and `journal-offline-real`: the Journal's Offline maps part over the real
// repository (P4's processOfflineMapRepository, P3's adapter and store) on its own test database, P5's picker and its
// download, and P4's list; the map runtime's request interceptor sends the tile server's placeholder base to the loopback
// server (OFFLINE_TEST_BASE, from the runner's environment). Debug builds only: every argument here acts only when the frame's
// test arguments may (a debug binary). Run by app.yml's offline-store job in pass 3; the frame's passes skip this class.
#if DEBUG
import XCTest
import UIKit
import CoreLocation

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

    private func launchJournalOnTheRealStore(_ extra: [String] = [], openJournal: Bool = true) -> XCUIApplication {
        let app = XCUIApplication()
        app.launchArguments = [FrameLaunch.frame, FrameLaunch.probe, FrameLaunch.resetPlacement, "journal-test", "journal-offline-real"] + extra
        let base = ProcessInfo.processInfo.environment["OFFLINE_TEST_BASE"] ?? ""
        XCTAssertFalse(base.isEmpty, "no OFFLINE_TEST_BASE in the test runner's environment")
        app.launchEnvironment = ["OFFLINE_TEST_BASE": base]
        willLaunch(app)
        current = app
        reported = false
        app.launch()
        XCTAssertTrue(app.wait(for: .runningForeground, timeout: 30), "the app did not come to the front")
        XCTAssertTrue(element(app, "frame.probe").waitForExistence(timeout: 60), "no frame.probe: the frame is not shown")
        if !openJournal { return app }
        tapOn(app, "frame.tab.journal")
        XCTAssertTrue(element(app, "journal.probe").waitForExistence(timeout: 10), "no Journal page (probe: \(frameProbe(app)))")
        tapOn(app, "journal.part.offline_maps")
        // The list's first read done (offline.rows is "none" until it is; app run 50516714669 took "before" too early).
        XCTAssertTrue(waitUntil(30) { self.journal(app)["offline.budget"] != nil && self.journal(app)["offline.rows"] != "none" },
                      "the offline list was never read (journal: \(journal(app)))")
        return app
    }

    private func journal(_ app: XCUIApplication) -> [String: String] {
        pairs(labelOf(element(app, "journal.probe")) ?? "")
    }

    private func pairs(_ label: String) -> [String: String] {
        var out: [String: String] = [:]
        for pair in label.split(separator: ";") {
            let kv = pair.split(separator: "=", maxSplits: 1).map(String.init)
            if kv.count == 2 { out[kv[0]] = kv[1] }
        }
        return out
    }

    // Every read in this file goes through these (app 50927169882, P6c plant 2: a label read on a missing element, the credit's
    // at :282, ended the test though continueAfterFailure is on). The element may still go between the check and the read; the
    // window is a few ms, where an unguarded read on an element that was never there is certain to end the test.

    /// An element's label, or nil when it is not in the tree.
    private func labelOf(_ e: XCUIElement) -> String? { e.exists ? e.label : nil }

    /// An element's frame, or nil when it is not in the tree.
    private func frameOf(_ e: XCUIElement) -> CGRect? { e.exists ? e.frame : nil }

    /// The frame's probe as a dictionary; empty when frame.probe is not in the tree (a focusable popup hides it). The shared
    /// probe(_:) (FrameUITestSupport.swift) reads its label unguarded, so this file does not use it.
    private func frameProbe(_ app: XCUIApplication) -> [String: String] {
        pairs(labelOf(element(app, "frame.probe")) ?? "")
    }

    /// The centre of [id] tapped once it is in the tree; when it never is, a failure of its own and no tap (the shared
    /// tapCentre reads the frame after a failed wait, which would end the test).
    private func tapOn(_ app: XCUIApplication, _ id: String, timeout: TimeInterval = 10, file: StaticString = #filePath, line: UInt = #line) {
        let e = element(app, id)
        guard e.waitForExistence(timeout: timeout), let f = frameOf(e) else {
            XCTFail("no \(id) to tap", file: file, line: line)
            return
        }
        tap(app, at: CGPoint(x: f.midX, y: f.midY), file: file, line: line)
    }

    /// After the confirmation: gone from XCUITest's view and from the app's (the Journal's probe: presented=0).
    private func waitDismissed(_ app: XCUIApplication, _ alert: XCUIElement) {
        XCTAssertTrue(alert.waitForNonExistence(timeout: 5), "the \"Download this area?\" confirmation did not go away")
        XCTAssertTrue(waitUntil(5) { self.journal(app)["presented"] == "0" }, "the app still presents a view controller: \(probes(app))")
    }


    /// A radius from 5 to 8 km, whichever the slider gives (app run 50528190349: a search for exactly 5 km ended at 7 km,
    /// since XCUITest's adjust moves the thumb only approximately, and not at all for a small change, so a reading can be
    /// stale and the search turn the wrong way). A test that only needs a download long enough to act during it takes any
    /// of these: 164 to 288 tiles, every one inside the loopback server's box (±0.1°). Returns the kilometres read.
    @discardableResult
    private func radiusFiveToEight(_ app: XCUIApplication) -> Int {
        let slider = app.sliders["Radius"]
        XCTAssertTrue(slider.waitForExistence(timeout: 20), "no Radius slider")
        let radius = app.staticTexts.matching(NSPredicate(format: "label BEGINSWITH 'Radius: '")).firstMatch
        func km() -> Int? {
            let parts = (labelOf(radius) ?? "").replacingOccurrences(of: "Radius: ", with: "").split(separator: " ")
            guard parts.count == 2, let n = Int(parts[0]) else { return nil }
            return parts[1] == "mi" ? Int((Double(n) / 0.621371).rounded()) : n
        }
        for p in [0.22, 0.18, 0.26, 0.2, 0.24, 0.16, 0.28, 0.3, 0.14] {
            slider.adjust(toNormalizedSliderPosition: CGFloat(p))
            Thread.sleep(forTimeInterval: 0.3)
            if let k = km(), (5...8).contains(k) {
                print("OFFLINE-JOURNAL radius \(labelOf(radius) ?? "absent"), estimate \(labelOf(element(app, "offline.picker.estimate")) ?? "absent")")
                return k
            }
        }
        XCTFail("the radius never read 5 to 8 km: \(labelOf(radius) ?? "absent")")
        return -1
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
                tapOn(app, "journal.part.offline_maps")
                XCTAssertTrue(waitUntil(5) { self.journal(app)["part"] == "OFFLINE_MAPS" }, "the Offline maps part did not come back: \(probes(app))")
            }
            Thread.sleep(forTimeInterval: 1)
            tapOn(app, "offline.picker.download")
            let alert = app.alerts["Download this area?"]
            XCTAssertTrue(alert.waitForExistence(timeout: 10), "no \"Download this area?\" confirmation")
            alert.buttons["Cancel"].coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.5)).tap()
            XCTAssertTrue(alert.waitForNonExistence(timeout: 5), "the confirmation did not go away")
            Thread.sleep(forTimeInterval: delay)
            tapOn(app, "journal.part.tracks")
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
        radiusFiveToEight(app)
        tapOn(app, "offline.picker.download")
        let alert = app.alerts["Download this area?"]
        XCTAssertTrue(alert.waitForExistence(timeout: 10), "no \"Download this area?\" confirmation")
        alert.buttons["Download"].coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.5)).tap()
        waitDismissed(app, alert)
        let status = element(app, "offline.picker.status")
        XCTAssertTrue(status.exists && status.label.hasSuffix("%"), "no download running before leaving: \(status.exists ? status.label : "no status") | \(probes(app))")
        tapOn(app, "journal.part.tracks")
        XCTAssertTrue(waitUntil(5) { self.journal(app)["part"] == "TRACKS" }, "the Tracks part did not open: \(probes(app))")
        Thread.sleep(forTimeInterval: 3)
        tapOn(app, "journal.part.offline_maps")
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
        radiusFiveToEight(app)
        tapOn(app, "offline.picker.download")
        let alert = app.alerts["Download this area?"]
        XCTAssertTrue(alert.waitForExistence(timeout: 10), "no \"Download this area?\" confirmation")
        alert.buttons["Download"].coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.5)).tap()
        waitDismissed(app, alert)
        let status = element(app, "offline.picker.status")
        XCTAssertTrue(status.exists && status.label.hasSuffix("%"), "no download running at the tap: \(status.exists ? status.label : "no status") | \(probes(app))")
        tapOn(app, "journal.part.tracks")
        XCTAssertTrue(waitUntil(5) { self.journal(app)["part"] == "TRACKS" }, "the tap during a download did not reach the Journal: \(probes(app))")
        tapOn(app, "journal.part.offline_maps")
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
        XCTAssertTrue(waitUntil(10) { self.labelOf(self.element(app, "offline.picker.estimate"))?.hasPrefix("~") == true }, "no estimate line")
        tapOn(app, "offline.picker.download")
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
        guard map.exists, let part = frameOf(element(app, "journal.part.offline_maps")),
              let heading = frameOf(element(app, "journal.offline.heading")),
              let pinBefore = labelOf(element(app, "offline.picker.pinat")) else {
            XCTFail("before the drag: no picker map, part control, \"Downloaded Maps\" heading or \"Pin at\": \(probes(app))")
            return
        }
        let from = map.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.6))
        let to = map.coordinate(withNormalizedOffset: CGVector(dx: 0.3, dy: 0.2))
        from.press(forDuration: 0.1, thenDragTo: to)
        XCTAssertTrue(waitUntil(10) { self.labelOf(self.element(app, "offline.picker.pinat")).map { $0 != pinBefore } == true },
                      "\"Pin at\" did not move: \(pinBefore)")
        XCTAssertEqual(frameOf(element(app, "journal.part.offline_maps"))?.minY ?? -1000, part.minY, accuracy: 1, "the Journal's page moved under the drag")
        XCTAssertEqual(frameOf(element(app, "journal.offline.heading"))?.minY ?? -1000, heading.minY, accuracy: 1, "the list scrolled under the drag")
        print("OFFLINE-JOURNAL drag: \(pinBefore) -> \(labelOf(element(app, "offline.picker.pinat")) ?? "absent")")
    }

    /// Download Maps, the confirmation, Download (its tap opens the native alert: the touch watcher logs it "[tap unseen]").
    private func downloadThroughTheConfirmation(_ app: XCUIApplication) {
        let button = element(app, "offline.picker.download")
        XCTAssertTrue(button.waitForExistence(timeout: 10), "no Download Maps")
        guard let at = restingFrame(button) else { XCTFail("Download Maps did not come to rest"); return }
        tap(app, at: CGPoint(x: at.midX, y: at.midY))
        let alert = app.alerts["Download this area?"]
        XCTAssertTrue(alert.waitForExistence(timeout: 10), "no \"Download this area?\" confirmation")
        alert.buttons["Download"].coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.5)).tap()
        waitDismissed(app, alert)
    }

    /// [e]'s frame once the page has come to rest: two reads 0.3 s apart that agree (at most 4 s); nil if it is not there.
    private func restingFrame(_ e: XCUIElement) -> CGRect? {
        var last = frameOf(e)
        for _ in 0..<12 {
            Thread.sleep(forTimeInterval: 0.3)
            let now = frameOf(e)
            if let a = last, let b = now, abs(a.minY - b.minY) < 0.5, abs(a.minX - b.minX) < 0.5 { return b }
            last = now
        }
        return nil
    }

    /// Drags the Journal's page until [e] lies wholly between the part control and the frame's tab bar, and returns its
    /// frame read at rest, or nil. App run 50995618264: XCUITest called the trash "hittable" while it sat under the tab bar
    /// (frame {350, 852.3, 48 x 21.7}, the bar from y 776), so the old check never dragged and the tap landed on the bar's
    /// inset. Every drag starts off the picker's map (which takes its own drags) and inside the page.
    private func scrollIntoPage(_ app: XCUIApplication, _ e: XCUIElement) -> CGRect? {
        let window = frameOf(app.windows.firstMatch) ?? CGRect(x: 0, y: 0, width: 402, height: 874)
        let tabTop = frameOf(element(app, "frame.tabbar"))?.minY ?? (window.maxY - 98)
        let pageTop = frameOf(element(app, "journal.part.offline_maps"))?.maxY ?? (window.minY + 176)
        for _ in 0..<8 {
            guard let f = restingFrame(e) else { return nil }
            if f.minY >= pageTop + 4 && f.maxY <= tabTop - 4 { return f }
            let revealBelow = f.maxY > tabTop - 4
            let low = tabTop - 40
            var high = pageTop + 60
            if let map = frameOf(element(app, "offline.picker.map")), map.maxY > pageTop, map.minY < low {
                high = max(high, map.maxY + 12)
            }
            guard low - high > 60 else { return nil }
            let from = revealBelow ? low : high
            let to = revealBelow ? high : low
            point(app, window.midX, from).press(forDuration: 0.05, thenDragTo: point(app, window.midX, to))
        }
        guard let f = restingFrame(e), f.minY >= pageTop + 4, f.maxY <= tabTop - 4 else { return nil }
        return f
    }

    /// The owner, 2026-12-22 ("Show it so it can be deleted (Recommended)"): with a stand-in area of unknown size over the real
    /// store (`journal-offline-unreadable`), its row says the owner's words; Download is refused in the read words while it is
    /// there; its trash takes the row away with the bar, whose end writes the delete; then Download is allowed and the area
    /// downloaded reaches the list.
    func testAnUnreadableAreaIsARowAndBlocksDownloadsUntilItIsDeleted() {
        // Each step needs the one before it: the first failure ends the test (this test's own instance only).
        continueAfterFailure = false
        let app = launchJournalOnTheRealStore(["journal-offline-unreadable"])
        XCTAssertTrue(waitUntil(15) { self.journal(app)["offline.unreadable"] == "-7" }, "no unreadable row: \(probes(app))")
        XCTAssertEqual(journal(app)["offline.unreadable.-7"], "Unreadable area · Can't be read. Delete it to download maps again.")
        let before = rows(app)

        // While it is there: Download refused in Android's read-failure words, nothing added.
        let slider = app.sliders["Radius"]
        XCTAssertTrue(slider.waitForExistence(timeout: 20), "no Radius slider in the Journal's picker")
        slider.adjust(toNormalizedSliderPosition: 0.0)
        let estimate = element(app, "offline.picker.estimate")
        XCTAssertTrue(waitUntil(10) { self.labelOf(estimate)?.hasPrefix("~") == true }, "no estimate line")
        downloadThroughTheConfirmation(app)
        let status = element(app, "offline.picker.status")
        XCTAssertTrue(waitUntil(20) { self.labelOf(status) == "Couldn't read offline regions." },
                      "Download was not refused in the read words: \(labelOf(status) ?? "absent") | \(probes(app))")
        XCTAssertEqual(rows(app), before, "an area was added while the unreadable area was there")

        // Its trash: the row leaves with the bar; the bar's end writes the delete.
        let trash = element(app, "journal.offline.row.-7.delete")
        guard let at = scrollIntoPage(app, trash) else {
            XCTFail("the unreadable row's trash never came to rest inside the page: \(frameOf(trash).map { "\($0)" } ?? "absent") | \(probes(app))")
            return
        }
        XCTAssertEqual(labelOf(trash), "Delete Unreadable area")
        print("OFFLINE-JOURNAL trash at rest: \(at)")
        tap(app, at: CGPoint(x: at.midX, y: at.midY))
        XCTAssertTrue(waitUntil(5) { self.journal(app)["offline.unreadable"] == "none" }, "the row did not leave: \(probes(app))")
        let bar = element(app, "frame.message.text")
        XCTAssertTrue(waitUntil(5) { self.labelOf(bar) == "Offline map deleted" }, "no \"Offline map deleted\" bar: \(labelOf(bar) ?? "absent")")
        XCTAssertTrue(waitUntil(20) { !self.element(app, "frame.message").exists }, "the bar did not end: \(probes(app))")

        // Then Download is allowed: the area downloads into the list, and the row stays gone.
        XCTAssertNotNil(scrollIntoPage(app, element(app, "offline.picker.download")), "Download Maps never came back to rest inside the page: \(probes(app))")
        downloadThroughTheConfirmation(app)
        XCTAssertTrue(waitUntil(240) { self.rows(app).count == before.count + 1 },
                      "Download was not allowed after the delete: \(labelOf(status) ?? "absent") | \(probes(app))")
        XCTAssertEqual(journal(app)["offline.unreadable"], "none", "the unreadable row came back")
    }

    // P6a (RECORD -390; the plan Labs/notes/ios-prebuild/2026-12-20-offline-draw-plan.md): the frame's map with the tile
    // server's style (frame-server-style, through the loopback rewrite: green tiles, (0, 192, 0)); the walker at 0.004,
    // 0.0018, which the camera follows at zoom 16.

    /// A circle's fill (#0B0B0B at 0.2) over the server's green: about (2, 156, 2).
    private func isCircleOverGreen(_ p: (Int, Int, Int)) -> Bool { p.0 <= 14 && abs(p.1 - 156) <= 12 && p.2 <= 14 }
    private func isGreen(_ p: (Int, Int, Int)) -> Bool { p.0 <= 12 && abs(p.1 - 192) <= 12 && p.2 <= 12 }

    /// A 60 pt square of the map, left of the dot and below the strip, clear of the cluster and the credit: (60, 220) to
    /// (120, 280). About 150 pt from the dot, 360 m at zoom 16, so inside a 1 km area at 0,0 (the dot is 490 m from its centre).
    private func mapSample() -> (circle: Int, green: Int, all: Int) {
        let pixels = ShotPixels(XCUIScreen.main.screenshot())?.pixels(in: CGRect(x: 60, y: 220, width: 60, height: 60)) ?? []
        return (pixels.filter(isCircleOverGreen).count, pixels.filter(isGreen).count, pixels.count)
    }

    /// What the frame's probe says of the view, for a map sample's message: follow, the camera's centre, the dot on screen,
    /// whether the first zoom is still owed and the follow's trace (app db786fc's fields; the probe carries no zoom). Read only while frame.probe is in the tree (no focusable popup open).
    private func view(_ app: XCUIApplication) -> String {
        let p = frameProbe(app)
        return "follow=\(p["follow"] ?? "?") camera=\(p["cameraLat"] ?? "?"),\(p["cameraLng"] ?? "?") dot=\(p["dotX"] ?? "?"),\(p["dotY"] ?? "?")" +
            " zoomOwed=\(p["zoomOwed"] ?? "?") followTrace=\(p["followTrace"] ?? "?") (no zoom in the probe)"
    }

    /// The camera on the walker (0.0040, 0.0018): its centre within 0.0005° of the walker, follow on, the dot within 3 pt of the
    /// screen's centre. At world zoom the dot sits at the centre with the camera at 0,0 (plant run 5, app 50627764032), so the
    /// camera's own centre is checked, not only the dot's place.
    private func onTheWalker(_ app: XCUIApplication) -> Bool {
        let p = frameProbe(app)
        let window = app.windows.firstMatch.frame
        guard p["follow"] == "1", let lat = Double(p["cameraLat"] ?? ""), let lng = Double(p["cameraLng"] ?? ""),
              let x = Double(p["dotX"] ?? ""), let y = Double(p["dotY"] ?? "") else { return false }
        return abs(lat - 0.0040) < 0.0005 && abs(lng - 0.0018) < 0.0005 && abs(x - Double(window.midX)) < 3 && abs(y - Double(window.midY)) < 3
    }

    /// Locate, then the camera on the walker at its first zoom (Locate owes it until it lands: FrameMap.kt), as
    /// MapFramePositionUITests waits for the dot at the centre with follow on.
    private func locateTheWalker(_ app: XCUIApplication) {
        tapOn(app, "frame.cluster.locate")
        XCTAssertTrue(waitUntil(20) { self.onTheWalker(app) }, "the camera did not come to the walker after Locate: \(view(app))")
    }

    static let trailCredit = "Protomaps © OpenStreetMap"

    /// One showing of the credit as the frame's probe records it (`credit=`, FrameCredit.kt's CreditTrace): its words, when it
    /// was shown and when it faded (ms since the frame's state was made, at launch) and why (time, pan, never on Street).
    private struct CreditShowing {
        let n: Int
        let words: String
        let shownAt: Int
        let fadedAt: Int?
        let by: String
        var line: String {
            "showing \(n) \"\(words)\": shown at \(shownAt) ms, " +
                (fadedAt.map { "faded at \($0) ms by \(by), \($0 - shownAt) ms shown" } ?? "not faded (\(by))")
        }
    }

    /// The probe's credit record: its raw text and its showings ("absent" when frame.probe is not in the tree).
    private func creditShowings(_ app: XCUIApplication) -> (raw: String, showings: [CreditShowing]) {
        let raw = frameProbe(app)["credit"] ?? "absent"
        let showings = raw.split(separator: "^").compactMap { item -> CreditShowing? in
            let f = item.split(separator: "~", omittingEmptySubsequences: false).map(String.init)
            guard f.count == 5, let n = Int(f[0]), let at = Int(f[2]) else { return nil }
            return CreditShowing(n: n, words: f[1], shownAt: at, fadedAt: Int(f[3]), by: f[4])
        }
        return (raw, showings)
    }

    /// The showing after the first [after] (the one a launch or a return to the map made), once the probe has it.
    private func showing(_ app: XCUIApplication, after: Int, faded: Bool, within timeout: TimeInterval) -> CreditShowing? {
        _ = waitUntil(timeout) {
            guard let s = self.creditShowings(app).showings.first(where: { $0.n > after }) else { return false }
            return !faded || s.fadedAt != nil
        }
        return creditShowings(app).showings.first { $0.n > after }
    }

    /// A showing that the test saw only in the record (the pill had gone before the test could look): it was shown with
    /// Trail's words and faded by time, after about 5 s (MAP_CREDIT_SHOWN_MILLIS; 4.5 to 7 s, for a busy runner's late frame).
    private func assertShownForFiveSecondsAndFadedByTime(_ s: CreditShowing, _ what: String, file: StaticString = #filePath, line: UInt = #line) {
        XCTAssertEqual(s.words, Self.trailCredit, "\(what): the wrong words (\(s.line))", file: file, line: line)
        XCTAssertEqual(s.by, "time", "\(what): not faded by time (\(s.line))", file: file, line: line)
        if let faded = s.fadedAt {
            XCTAssertTrue((4500...7000).contains(faded - s.shownAt), "\(what): not shown for about 5 s (\(s.line))", file: file, line: line)
        }
    }

    /// The credit shows when the map is made and fades after 5 s, and again on a return to the map, then at once on a pan;
    /// a credit already gone when the test can look (a slow launch: app 50927169882, the probe found 13.5 to 17.2 s in) is
    /// checked from the probe's record instead, as shown with the right words for about 5 s and faded by time; one never
    /// shown fails with its own message either way. No circle with no area; a 1 km area downloaded at 0,0 through the Journal's picker, then its circle on the map.
    func testTheMapCreditFadesAndADownloadedAreaIsCircledOnTheMap() {
        XCUIDevice.shared.location = XCUILocation(location: CLLocation(latitude: 0.0040, longitude: 0.0018))
        // This test reads Trail's credit and green: it launches on Trail (the stored choice reset before the frame reads it), so
        // no other stored type's tiles are asked for at launch (app 50798723565), and nothing corrects the choice afterwards.
        let app = launchJournalOnTheRealStore(["frame-server-style", "frame-map-types-reset"], openJournal: false)
        XCTAssertTrue(waitUntil(10) { self.frameProbe(app)["mapChosen"] == "TRAIL" }, "the launch is not on Trail: \(frameProbe(app))")
        let credit = element(app, "frame.credit")
        // The first showing: the pill if it is still up, else the probe's record of it.
        if credit.waitForExistence(timeout: 3), let words = labelOf(credit) {
            XCTAssertEqual(words, Self.trailCredit, "the credit's words when the map was made")
            XCTAssertTrue(waitUntil(8) { !credit.exists }, "the credit was still shown 8 s after the map was made")
            if let first = showing(app, after: 0, faded: true, within: 2) {
                print("OFFLINE-JOURNAL credit when the map was made, seen up: \(first.line)")
                XCTAssertEqual(first.by, "time", "the credit when the map was made did not fade by time: \(first.line)")
            } else {
                XCTFail("the credit was seen up but the probe has no record of it: credit=\(creditShowings(app).raw)")
            }
        } else if let first = showing(app, after: 0, faded: true, within: 8) {
            print("OFFLINE-JOURNAL credit when the map was made, gone before the test could look: \(first.line)")
            XCTAssertNotNil(first.fadedAt, "the probe records the credit shown but the test did not find it, and it never faded: \(first.line)")
            assertShownForFiveSecondsAndFadedByTime(first, "the credit when the map was made")
        } else {
            XCTFail("no credit when the map was made: none shown (credit=\(creditShowings(app).raw); frame: \(frameProbe(app)))")
        }
        // The way back: the frame's own "i" once the pill has faded; a tap on it opens the credits list.
        let info = element(app, "frame.credit.info")
        XCTAssertTrue(info.waitForExistence(timeout: 2), "no \"i\" after the credit faded")
        XCTAssertEqual(labelOf(info), "Map credits")
        // The owner, 2026-12-20, "As Android, links too": the "i" opens the credits list; each link opens the phone's browser.
        let safari = XCUIApplication(bundleIdentifier: "com.apple.mobilesafari")
        for (tag, label) in [("frame.credits.link.osm", "OpenStreetMap copyright, opens in the browser"),
                             ("frame.credits.link.protomaps", "Protomaps basemaps, opens in the browser")] {
            tapOn(app, "frame.credit.info", timeout: 5)
            XCTAssertTrue(element(app, "frame.credits.list").waitForExistence(timeout: 3), "the \"i\" did not open the credits list")
            XCTAssertTrue(app.staticTexts["Heights: USGS 3DEP; NRCan MRDEM"].exists, "the heights line is not in the credits list")
            let link = element(app, tag)
            guard let f = frameOf(link) else {
                XCTFail("no link \(tag) in the credits list")
                continue
            }
            XCTAssertEqual(labelOf(link), label)
            tap(app, at: CGPoint(x: f.midX, y: f.midY))
            XCTAssertTrue(safari.wait(for: .runningForeground, timeout: 20), "the link \(tag) did not open the phone's browser")
            app.activate()
            XCTAssertTrue(app.wait(for: .runningForeground, timeout: 10), "the app did not come back")
            XCTAssertTrue(element(app, "frame.credit.info").waitForExistence(timeout: 5), "no \"i\" after coming back")
        }

        // No area yet (this launch's store is new): the server's green, no circle, at the walker's first zoom (plant run 5 sampled
        // a world view, where a 1 km circle is under a pixel).
        locateTheWalker(app)
        XCTAssertTrue(waitUntil(30) { self.mapSample().green * 2 > self.mapSample().all }, "the server's tiles are not drawn: \(mapSample()) \(view(app))")
        XCTAssertEqual(mapSample().circle, 0, "a circle drawn with no area: \(mapSample()) \(view(app))")

        // A return to the map is a new showing; a pan ends it at once. The pill if it is still up, else the probe's record; the
        // pan's fade from the record (by=pan), since a pill that timed out between the read and the pan would also be gone.
        let before = creditShowings(app).showings.last?.n ?? 0
        tapOn(app, "frame.tab.journal")
        XCTAssertTrue(element(app, "journal.probe").waitForExistence(timeout: 10), "no Journal page")
        tapOn(app, "frame.tab.maps")
        if credit.waitForExistence(timeout: 3), let words = labelOf(credit) {
            XCTAssertEqual(words, Self.trailCredit, "the credit's words on the return to the map")
            let window = app.windows.firstMatch.frame
            point(app, window.midX - 60, window.midY + 60).press(forDuration: 0.05, thenDragTo: point(app, window.midX + 40, window.midY - 40))
            XCTAssertTrue(waitUntil(2) { !credit.exists }, "the credit was still shown 2 s after a pan")
            if let back = showing(app, after: before, faded: true, within: 2) {
                print("OFFLINE-JOURNAL credit on the return to the map, seen up, then the pan: \(back.line)")
                XCTAssertEqual(back.words, Self.trailCredit, "the credit on the return to the map: \(back.line)")
                XCTAssertEqual(back.by, "pan", "the credit on the return to the map faded by \(back.by), not by the pan, so the pan's fade was not judged: \(back.line)")
            } else {
                XCTFail("the credit was seen up on the return to the map but the probe has no faded record of it: credit=\(creditShowings(app).raw)")
            }
        } else if let back = showing(app, after: before, faded: true, within: 8) {
            print("OFFLINE-JOURNAL credit on the return to the map, gone before the test could look: \(back.line)")
            XCTAssertNotNil(back.fadedAt, "the probe records the credit shown on the return but the test did not find it, and it never faded: \(back.line)")
            assertShownForFiveSecondsAndFadedByTime(back, "the credit on the return to the map")
            XCTFail("the pan's fade was not judged: the credit on the return to the map had faded by time before the test could look (\(back.line))")
        } else {
            XCTFail("no credit on the return to the map: none shown (credit=\(creditShowings(app).raw); frame: \(frameProbe(app)))")
        }

        // A 1 km area at 0,0, downloaded in the Journal, then the map again, following the walker.
        tapOn(app, "frame.tab.journal")
        XCTAssertTrue(element(app, "journal.probe").waitForExistence(timeout: 10), "no Journal page")
        tapOn(app, "journal.part.offline_maps")
        // As the launch's own wait (line 50): an empty list writes "offline.rows=" with nothing after it, which journal() drops.
        XCTAssertTrue(waitUntil(30) { self.journal(app)["offline.budget"] != nil && self.journal(app)["offline.rows"] != "none" },
                      "the offline list was never read (journal: \(journal(app)))")
        let rowsBefore = rows(app)
        let slider = app.sliders["Radius"]
        XCTAssertTrue(slider.waitForExistence(timeout: 20), "no Radius slider in the Journal's picker")
        slider.adjust(toNormalizedSliderPosition: 0.0)
        XCTAssertTrue(waitUntil(10) { self.labelOf(self.element(app, "offline.picker.estimate"))?.hasPrefix("~") == true }, "no estimate line")
        tapOn(app, "offline.picker.download")
        let alert = app.alerts["Download this area?"]
        XCTAssertTrue(alert.waitForExistence(timeout: 10), "no \"Download this area?\" confirmation")
        alert.buttons["Download"].coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.5)).tap()
        waitDismissed(app, alert)
        XCTAssertTrue(waitUntil(240) { self.rows(app).count == rowsBefore.count + 1 }, "the area did not reach the list (journal: \(journal(app)))")
        tapOn(app, "frame.tab.maps")
        // The pan above ended following: Locate brings the camera back to the walker.
        locateTheWalker(app)
        XCTAssertTrue(waitUntil(20) { self.mapSample().circle * 2 > self.mapSample().all },
                      "no circle drawn over the downloaded area: \(mapSample()) \(view(app))")
        print("OFFLINE-JOURNAL circle sample: \(mapSample())")
    }
}
#endif