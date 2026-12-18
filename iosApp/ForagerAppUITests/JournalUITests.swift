// The Journal tab (dispatch 2026-12-07-journal-ios; pre-build docs/audits/2026-12-07-journal-ios.md, section 7; RECORD -338,
// -339, -348). Launched with journal-test: a database of its own holding five synthetic tracks near 0,0 (JournalTestMode.kt),
// and test stand-ins for the three actions that wait on Forager's pins. Every touch at screen coordinates, as the frame's
// tests. Simulator-checked only.
import XCTest

enum JournalLaunch {
    static let test = "journal-test"
    static let keepDb = "journal-keep-db"
    static let partial = "journal-partial"
    static let unwritable = "journal-unwritable"
    static let renameFails = "journal-rename-fails"
    static let longName = "journal-long-name"
    static let longWalk = "ui-long-walk"
    static let shortWalk = "ui-short-walk"
    static let recording = "ui-recording"
    static let leftOpen = "ui-left-open"
    static let coarse = "ui-coarse"
}

final class JournalUITests: FrameUITestCase {
    override func setUp() {
        continueAfterFailure = false
        XCUIDevice.shared.orientation = .portrait
    }

    override func tearDown() {
        XCUIDevice.shared.orientation = .portrait
    }

    private func openJournal(_ extra: [String] = []) -> XCUIApplication {
        let app = launchFrame([JournalLaunch.test] + extra)
        tapCentre(app, "frame.tab.journal")
        // On a miss the frame's probe says whether the tab's touch reached Compose (touches=) (app 48440957059 lost one here).
        XCTAssertTrue(element(app, "journal.probe").waitForExistence(timeout: 10), "no Journal page (probe: \(probe(app)))")
        XCTAssertTrue(waitUntil(20) { (journal(app)["rows"] ?? "-1") != "-1" }, "the list was never read (journal: \(journal(app)))")
        return app
    }

    /// The Journal's probe (test mode only) as a dictionary.
    private func journal(_ app: XCUIApplication) -> [String: String] {
        var out: [String: String] = [:]
        for pair in element(app, "journal.probe").label.split(separator: ";") {
            let kv = pair.split(separator: "=", maxSplits: 1).map(String.init)
            if kv.count == 2 { out[kv[0]] = kv[1] }
        }
        return out
    }

    private func row(_ app: XCUIApplication, _ id: String) -> XCUIElement { element(app, "journal.track.\(id)") }

    private func swipeLeft(_ app: XCUIApplication, _ id: String, by distance: CGFloat) {
        let f = row(app, id).frame
        point(app, f.maxX - 20, f.midY).press(forDuration: 0.05, thenDragTo: point(app, f.maxX - 20 - distance, f.midY),
                                              withVelocity: .slow, thenHoldForDuration: 0.2)
    }

    private func longPress(_ app: XCUIApplication, _ id: String) {
        let f = row(app, id).frame
        point(app, f.minX + 80, f.midY).press(forDuration: 1.0)
    }

    /// A tap on the page's title area, outside every row and the menu. From the window's frame, not the probe: while the
    /// menu (a focusable popup) is open, the frame's probe is not in the accessibility tree.
    private func tapAbovePage(_ app: XCUIApplication) {
        let window = app.windows.firstMatch.frame
        tap(app, at: CGPoint(x: window.minX + 40, y: window.minY + 100))
    }

    /// DIAGNOSTIC ONLY (app-share-sheet-probe): the share tests' sheet probe.
    private var sheetProbe: SheetProbe?

    /// DIAGNOSTIC ONLY: a journal.probe poll of the share waits, timed, giving the sheet probe its turn.
    private func sheetPoll<T>(_ read: () -> T) -> T { sheetProbe?.poll(read) ?? read() }

    /// The Journal's probe, or nil while it is not in the accessibility tree (read without failing the test).
    private func journalIfThere(_ app: XCUIApplication) -> [String: String]? {
        element(app, "journal.probe").exists ? journal(app) : nil
    }

    /// Waits up to 15 s (past the guard's 10 s check, so a sheet that never came up shows FAILED) for the share sheet's presentation to complete (sheetUp=1: the frame's present completion ran), then
    /// closes it by a drag down; Apple's "Close" was never found in any run read (app 49204440183 and three green runs), so it
    /// is not waited for. When no sheet came up the test fails here, saying whether the seam was called at all and, if it
    /// was, what the Journal did with no sheet (F3: FAILED, the file removed, "Couldn't open sharing.") and why the
    /// presentation did not happen (presentAt). Returns whether a sheet was up and closed.
    @discardableResult
    private func closeShareSheet(_ app: XCUIApplication, file: StaticString = #filePath, line: UInt = #line) -> Bool {
        let probe = sheetProbe ?? SheetProbe(self, app)
        sheetProbe = probe
        guard waitUntil(15, { probe.poll({ journalIfThere(app) })?["sheetUp"] == "1" }) else {
            RunLoop.current.run(until: Date().addingTimeInterval(1))
            guard let j = journalIfThere(app) else {
                XCTFail("no sheet seen in 15 s, and the journal probe is not readable", file: file, line: line)
                return false
            }
            let said = "shareResult=\(j["shareResult"] ?? "?") shareFileLeft=\(j["shareFileLeft"] ?? "?") barNow=\(j["barNow"] ?? "?") presentAt=\(j["presentAt"] ?? "?")"
            if (j["barAtShare"] ?? "none") == "none" {
                XCTFail("no sheet: the share seam was never called (\(said))", file: file, line: line)
            } else {
                XCTFail("seam called, no sheet in 15 s (\(said))", file: file, line: line)
            }
            return false
        }
        probe.sheetIsUp() // DIAGNOSTIC: the first sheet read, before the drag
        let w = app.windows.firstMatch.frame
        point(app, w.midX, w.midY + 40).press(forDuration: 0.05, thenDragTo: point(app, w.midX, w.maxY - 6))
        return true
    }

    func testTheListIsNewestFirstWithItsLinesAndTheTrackLeftOpenIsEnded() {
        let app = openJournal()
        let j = journal(app)
        XCTAssertEqual(j["order"], [JournalLaunch.recording, JournalLaunch.leftOpen, JournalLaunch.coarse, JournalLaunch.shortWalk,
                                    JournalLaunch.longWalk].joined(separator: ","), "not newest first (journal: \(j))")
        XCTAssertEqual(j["line.\(JournalLaunch.recording)"], "recording")
        // The units follow the simulator's region (RECORD -348, "Follow the iPhone's region"): about 5.34 km either way.
        XCTAssertEqual(j["line.\(JournalLaunch.longWalk)"], j["unit"] == "KILOMETERS" ? "5.3 km · 2 h 10 min" : "3.3 mi · 2 h 10 min",
                       "long walk (journal: \(j))")
        XCTAssertTrue(j["line.\(JournalLaunch.shortWalk)"]?.hasSuffix(" · 48 min") == true, "short walk: \(j)")
        XCTAssertTrue(j["line.\(JournalLaunch.coarse)"]?.hasSuffix(" · 10 more not shown (coarse fixes)") == true, "coarse: \(j)")
        XCTAssertNotEqual(j["line.\(JournalLaunch.leftOpen)"], "recording", "the sweep did not end the track left open (journal: \(j))")
        var lastY: CGFloat = -1
        for id in (j["order"] ?? "").split(separator: ",").map(String.init) {
            let r = row(app, id)
            XCTAssertTrue(r.waitForExistence(timeout: 5), "no row for \(id)")
            XCTAssertGreaterThan(r.frame.minY, lastY, "rows out of order on screen")
            XCTAssertGreaterThanOrEqual(r.frame.height, 47.5, "a row under 48 pt")
            assertInside(r.frame, safeRect(app), "row \(id)")
            lastY = r.frame.minY
        }
        XCTAssertLessThanOrEqual(row(app, JournalLaunch.longWalk).frame.maxY, CGFloat(probeDouble(app, "tabTop") ?? 0) + 0.5,
                                 "the last row is under the tab bar")
        keepScreenshot("journal-list-light")
    }

    func testATapOpensTheSheetAtHalfWithItsMapAndTilesAndItRisesToFull() {
        let app = openJournal()
        let f = row(app, JournalLaunch.shortWalk).frame
        tap(app, at: CGPoint(x: f.minX + 80, y: f.midY))
        XCTAssertTrue(element(app, "frame.sheet").waitForExistence(timeout: 5), "no sheet")
        let window = app.windows.firstMatch.frame
        XCTAssertTrue(waitUntil(5) { abs((probeDouble(app, "sheetTop") ?? -1) - Double(window.height / 2)) < 2 }, "not at half (probe: \(probe(app)))")
        XCTAssertTrue(element(app, "journal.sheet.map").waitForExistence(timeout: 5), "no map in the sheet")
        XCTAssertEqual(element(app, "journal.sheet.map").frame.height, 160, accuracy: 1)
        for label in ["Distance", "Time", "Climb", "Descent", "Moving speed"] {
            XCTAssertTrue(element(app, "journal.sheet.tile.\(label)").exists, "no \(label) tile")
        }
        RunLoop.current.run(until: Date().addingTimeInterval(2))
        keepScreenshot("journal-sheet-half-light")
        let top = CGFloat(probeDouble(app, "sheetTop") ?? 0)
        point(app, window.midX, top + 12).press(forDuration: 0.05, thenDragTo: point(app, window.midX, top - 300),
                                                withVelocity: .slow, thenHoldForDuration: 0.3)
        let full = Double(safeArea(app).top) + 16
        XCTAssertTrue(waitUntil(5) { abs((probeDouble(app, "sheetTop") ?? -1) - full) < 2 }, "not at full (probe: \(probe(app)))")
        RunLoop.current.run(until: Date().addingTimeInterval(1))
        keepScreenshot("journal-sheet-full-light")
    }

    /// F5 (RECORD -374): at full height a drag on the sheet's content scrolls the content and never moves the sheet (the
    /// frame's sheet-touch change, app ad94b90). The short walk is seeded with a long name (journal-long-name), so the
    /// content is taller than the full sheet and has somewhere to scroll; the check fails when it fits (as before F5).
    /// Upward only: a downward drag on content at its top may close the sheet, as Android's.
    func testAtFullHeightADragOnTheContentScrollsItAndTheSheetStays() {
        let app = openJournal([JournalLaunch.longName])
        let f = row(app, JournalLaunch.shortWalk).frame
        tap(app, at: CGPoint(x: f.minX + 80, y: f.midY))
        XCTAssertTrue(element(app, "frame.sheet").waitForExistence(timeout: 5), "no sheet")
        let window = app.windows.firstMatch.frame
        XCTAssertTrue(waitUntil(5) { abs((probeDouble(app, "sheetTop") ?? -1) - Double(window.height / 2)) < 2 }, "not at half (probe: \(probe(app)))")
        let top = CGFloat(probeDouble(app, "sheetTop") ?? 0)
        point(app, window.midX, top + 12).press(forDuration: 0.05, thenDragTo: point(app, window.midX, top - 300),
                                                withVelocity: .slow, thenHoldForDuration: 0.3)
        let full = Double(safeArea(app).top) + 16
        XCTAssertTrue(waitUntil(5) { abs((probeDouble(app, "sheetTop") ?? -1) - full) < 2 }, "not at full (probe: \(probe(app)))")
        RunLoop.current.run(until: Date().addingTimeInterval(1))
        keepScreenshot("journal-sheet-full-long-light")
        let content = element(app, "frame.sheet.content").frame
        let tile = element(app, "journal.sheet.tile.Distance").frame
        XCTAssertLessThan(tile.midY, content.maxY - 40, "the Distance tile is not on screen to drag (tile \(tile), content \(content))")
        point(app, window.midX, tile.midY).press(forDuration: 0.05, thenDragTo: point(app, window.midX, tile.midY - 250),
                                                 withVelocity: .slow, thenHoldForDuration: 0.3)
        RunLoop.current.run(until: Date().addingTimeInterval(1))
        XCTAssertEqual(probeDouble(app, "sheetTop") ?? -1, full, accuracy: 2,
                       "a drag on the content at full moved the sheet (sheetTouch=\(probe(app)["sheetTouch"] ?? "none"))")
        let moved = tile.minY - element(app, "journal.sheet.tile.Distance").frame.minY
        XCTAssertGreaterThan(moved, 50, "the content did not scroll: the tile moved \(moved) pt (sheetTouch=\(probe(app)["sheetTouch"] ?? "none"))")
        keepScreenshot("journal-sheet-full-scrolled-light")
    }

    /// The Journal beside the landscape rail (app ad94b90): every row on screen inside the safe area and clear of the rail;
    /// a row's sheet opens at half beside it and a tap beside the sheet closes it.
    func testTheJournalBesideTheLandscapeRail() {
        let app = openJournal()
        XCUIDevice.shared.orientation = .landscapeLeft
        XCTAssertTrue(waitUntil(10) {
            let w = app.windows.firstMatch.frame
            return w.width > w.height && element(app, "frame.rail").exists
        }, "no landscape rail (probe: \(probe(app)))")
        RunLoop.current.run(until: Date().addingTimeInterval(1.5))
        let window = app.windows.firstMatch.frame
        let rail = element(app, "frame.rail").frame
        var seen = 0
        for id in (journal(app)["order"] ?? "").split(separator: ",").map(String.init) {
            let r = row(app, id)
            guard r.exists, r.frame.minY < window.maxY - 48 else { continue }
            assertInside(r.frame, safeRect(app), "row \(id) in landscape")
            XCTAssertFalse(r.frame.intersects(rail), "row \(id) \(r.frame) runs under the rail \(rail)")
            seen += 1
        }
        XCTAssertGreaterThan(seen, 0, "no row on screen in landscape (journal: \(journal(app)))")
        let segments = element(app, "journal.part.tracks").frame.union(element(app, "journal.part.offline_maps").frame)
        XCTAssertFalse(segments.intersects(rail), "the segmented control runs under the rail")
        keepScreenshot("journal-list-landscape-light")
        let f = row(app, JournalLaunch.shortWalk).frame
        tap(app, at: CGPoint(x: f.minX + 80, y: f.midY))
        XCTAssertTrue(element(app, "frame.sheet").waitForExistence(timeout: 5), "no sheet in landscape")
        XCTAssertTrue(element(app, "journal.sheet.map").waitForExistence(timeout: 5), "no map in the landscape sheet")
        RunLoop.current.run(until: Date().addingTimeInterval(2))
        keepScreenshot("journal-sheet-half-landscape-light")
        let sheet = element(app, "frame.sheet").frame
        let beside = CGPoint(x: (window.minX + sheet.minX) / 2, y: window.minY + 100)
        XCTAssertLessThan(beside.x, sheet.minX, "no room beside the sheet (sheet \(sheet))")
        tap(app, at: beside)
        XCTAssertTrue(waitUntil(5) { !element(app, "frame.sheet").exists },
                      "a tap beside the landscape sheet at \(beside) did not close it (sheetTouch=\(probe(app)["sheetTouch"] ?? "none") touches=\(probe(app)["touches"] ?? "none"))")
    }

    func testASwipeRevealsDeleteAndUndoBringsTheRowBack() {
        let app = openJournal()
        swipeLeft(app, JournalLaunch.longWalk, by: 70)
        let delete = element(app, "journal.track.\(JournalLaunch.longWalk).delete")
        XCTAssertTrue(delete.waitForExistence(timeout: 5), "the short swipe did not reveal Delete")
        keepScreenshot("journal-swipe-light")
        tapCentre(app, "journal.track.\(JournalLaunch.longWalk).delete")
        XCTAssertTrue(waitUntil(5) { journal(app)["rows"] == "4" }, "the row did not leave (journal: \(journal(app)))")
        XCTAssertEqual(element(app, "frame.message.text").label, "Track deleted")
        tapCentre(app, "frame.message.action")
        XCTAssertTrue(waitUntil(5) { journal(app)["rows"] == "5" }, "Undo did not bring the row back (journal: \(journal(app)))")
        app.terminate()
        let again = openJournal([JournalLaunch.keepDb])
        XCTAssertTrue(waitUntil(10) { journal(again)["order"]?.contains(JournalLaunch.longWalk) == true }, "Undo still deleted it")
    }

    func testAFullSwipeDeletesAndTheBarsEndWritesIt() {
        let app = openJournal()
        swipeLeft(app, JournalLaunch.shortWalk, by: 300)
        XCTAssertTrue(waitUntil(5) { journal(app)["rows"] == "4" }, "the full swipe did not delete (journal: \(journal(app)))")
        XCTAssertTrue(element(app, "frame.message").exists, "no Undo bar")
        XCTAssertTrue(waitUntil(15) { !element(app, "frame.message").exists }, "the bar did not end by itself")
        RunLoop.current.run(until: Date().addingTimeInterval(1))
        app.terminate()
        let again = openJournal([JournalLaunch.keepDb])
        XCTAssertTrue(waitUntil(10) { journal(again)["rows"] == "4" }, "the delete was not written (journal: \(journal(again)))")
        XCTAssertFalse(journal(again)["order"]?.contains(JournalLaunch.shortWalk) ?? true)
    }

    func testTheLongPressMenuHasShareRenameDeleteAndNoDeleteWhileRecording() {
        let app = openJournal()
        longPress(app, JournalLaunch.longWalk)
        XCTAssertTrue(element(app, "journal.menu").waitForExistence(timeout: 5), "no menu")
        for item in ["share", "rename", "delete"] { XCTAssertTrue(element(app, "journal.menu.\(item)").exists, "no \(item)") }
        keepScreenshot("journal-menu-light")
        tapAbovePage(app)
        XCTAssertTrue(waitUntil(5) { !element(app, "journal.menu").exists }, "a tap outside did not close the menu")
        longPress(app, JournalLaunch.recording)
        XCTAssertTrue(element(app, "journal.menu").waitForExistence(timeout: 5), "no menu on the recording row")
        XCTAssertTrue(element(app, "journal.menu.share").exists)
        XCTAssertTrue(element(app, "journal.menu.rename").exists)
        XCTAssertFalse(element(app, "journal.menu.delete").exists, "Delete offered on a track still recording")
        tapAbovePage(app)
        XCTAssertTrue(waitUntil(5) { !element(app, "journal.menu").exists })
        swipeLeft(app, JournalLaunch.recording, by: 300)
        RunLoop.current.run(until: Date().addingTimeInterval(1))
        XCTAssertEqual(journal(app)["rows"], "5", "a recording track was deleted by a swipe")
    }

    func testRenameThroughThePromptAndABlankNameShowsTheStartTime() {
        let app = openJournal()
        let start = journal(app)["title.\(JournalLaunch.longWalk)"] ?? ""
        longPress(app, JournalLaunch.longWalk)
        tapCentre(app, "journal.menu.rename")
        let alert = app.alerts["Rename track"]
        XCTAssertTrue(alert.waitForExistence(timeout: 5), "no Rename track prompt")
        let field = alert.textFields.firstMatch
        XCTAssertEqual(field.placeholderValue, start, "the placeholder is not the start time")
        XCTAssertTrue(alert.buttons["Cancel"].exists)
        field.typeText("  Ridge loop ")
        keepScreenshot("journal-rename-light")
        alert.buttons["Save"].tap()
        XCTAssertTrue(waitUntil(5) { journal(app)["title.\(JournalLaunch.longWalk)"] == "Ridge loop" }, "not renamed (journal: \(journal(app)))")
        longPress(app, JournalLaunch.longWalk)
        tapCentre(app, "journal.menu.rename")
        XCTAssertTrue(alert.waitForExistence(timeout: 5))
        let again = alert.textFields.firstMatch
        XCTAssertEqual(again.value as? String, "Ridge loop", "the field does not hold the current name")
        again.tap()
        let clear = again.buttons["Clear text"]
        if clear.waitForExistence(timeout: 2) {
            clear.tap()
        } else {
            again.typeText(String(repeating: XCUIKeyboardKey.delete.rawValue, count: 20))
        }
        alert.buttons["Save"].tap()
        XCTAssertTrue(waitUntil(5) { journal(app)["title.\(JournalLaunch.longWalk)"] == start }, "a blank name did not show the start time (journal: \(journal(app)))")
    }

    /// The owner, 2026-12-08: "Keep the prompt open, error inside (Recommended)". Apple's alert closes on Save, so a failed
    /// rename brings "Rename track" back at once, the typed name kept, "Couldn't rename track." as its message.
    func testAFailedRenameAsksAgainWithTheTypedNameAndTheLine() {
        let app = openJournal([JournalLaunch.renameFails])
        longPress(app, JournalLaunch.longWalk)
        tapCentre(app, "journal.menu.rename")
        let alert = app.alerts["Rename track"]
        XCTAssertTrue(alert.waitForExistence(timeout: 5), "no Rename track prompt")
        alert.textFields.firstMatch.typeText("Ridge")
        alert.buttons["Save"].tap()
        XCTAssertTrue(waitUntil(5) { app.alerts["Rename track"].staticTexts["Couldn't rename track."].exists },
                      "the prompt did not come back with the line")
        XCTAssertEqual(app.alerts["Rename track"].textFields.firstMatch.value as? String, "Ridge", "the typed name was not kept")
        keepScreenshot("journal-rename-failed-light")
        app.alerts["Rename track"].buttons["Cancel"].tap()
        XCTAssertNotEqual(journal(app)["title.\(JournalLaunch.longWalk)"], "Ridge")
    }

    func testShareFromTheRowOpensTheShareSheetAndTheFileIsRemovedAfter() {
        let app = openJournal()
        tapCentre(app, "journal.track.\(JournalLaunch.longWalk).share")
        RunLoop.current.run(until: Date().addingTimeInterval(3))
        keepScreenshot("journal-share-sheet-light")
        guard closeShareSheet(app) else { return }
        XCTAssertTrue(waitUntil(10) { sheetPoll({ journal(app) })["shareResult"] == "CANCELLED" }, "sheet up, no cancel (journal: \(journal(app)))")
        XCTAssertEqual(journal(app)["shareFileLeft"], "0", "the shared file was not removed")
    }

    func testAPartialFileSaysSoInTheBarAroundTheShareSheet() {
        let app = openJournal([JournalLaunch.partial])
        let partial = "Couldn't add the full GPS record. This file has the track only. Share again to retry."
        tapCentre(app, "journal.track.\(JournalLaunch.longWalk).share")
        // The line is posted before the share sheet opens: the probe keeps the bar's text at the moment the sheet was asked for.
        // Not read off the screen: while the sheet opens one accessibility snapshot took 20 s (app 48580475833), past the
        // bar's 10 s, and the label read then threw.
        // Read once the sheet is closed: under a presented sheet the page's probe may be out of the accessibility tree.
        RunLoop.current.run(until: Date().addingTimeInterval(2))
        keepScreenshot("journal-share-partial-light")
        guard closeShareSheet(app) else { return }
        XCTAssertTrue(waitUntil(30) { sheetPoll({ journal(app) })["shareResult"] == "CANCELLED" }, "sheet up, no cancel (journal: \(journal(app)))")
        XCTAssertEqual(journal(app)["barAtShare"], partial, "the partial-file line was not in the bar when the share sheet opened")
    }

    func testAFileThatCannotBeWrittenSaysSoAndNoShareSheetOpens() {
        let app = openJournal([JournalLaunch.unwritable])
        tapCentre(app, "journal.track.\(JournalLaunch.longWalk).share")
        XCTAssertTrue(element(app, "frame.message").waitForExistence(timeout: 5))
        XCTAssertEqual(element(app, "frame.message.text").label,
                       "Couldn't create the GPX file to share. Check that your iPhone has free space, then try again.")
        XCTAssertEqual(journal(app)["shareResult"], "none")
    }

    func testOfflineMapsShowsItsEmptyLineAndThePartIsKeptAcrossATabChange() {
        let app = openJournal()
        tapCentre(app, "journal.part.offline_maps")
        XCTAssertTrue(waitUntil(5) { element(app, "journal.empty").label ==
            "No offline maps yet. Download an area from the map to use it without signal." }, "no empty line")
        keepScreenshot("journal-offline-maps-light")
        tapCentre(app, "frame.tab.maps")
        tapCentre(app, "frame.tab.journal")
        XCTAssertTrue(waitUntil(5) { journal(app)["part"] == "OFFLINE_MAPS" }, "the part was not kept (journal: \(journal(app)))")
    }

    /// The review's S13: VoiceOver reads a row as one element, its title and its second line. Its custom actions (Share,
    /// Rename, Delete) are not readable from XCUITest; TrackRowSemanticsTest checks them by semantics.
    func testARowReadsItsTitleAndItsLineToVoiceOver() {
        let app = openJournal()
        let j = journal(app)
        let label = row(app, JournalLaunch.longWalk).label
        XCTAssertTrue(label.contains(j["title.\(JournalLaunch.longWalk)"] ?? "?"), "the row's label '\(label)' lacks its title (journal: \(j))")
        XCTAssertTrue(label.contains(j["line.\(JournalLaunch.longWalk)"] ?? "?"), "the row's label '\(label)' lacks its second line (journal: \(j))")
    }

    /// The review's S13: at the largest accessibility text size the two-part control grows with its words and the sheet's
    /// tiles stay inside the screen. Simulator-checked; whether Compose takes the launch's size is shown by the screenshot.
    func testLargestTextKeepsTheControlAndTheTilesWhole() {
        // Run alone after app.yml sets the simulator's text size with simctl (a launch argument left Compose at its default).
        let app = openJournal()
        let window = app.windows.firstMatch.frame
        keepScreenshot("journal-list-largest-text-light")
        // Compose maps the largest accessibility size to a font scale of 1.8 (plant run 48282334315).
        XCTAssertGreaterThan(Double(journal(app)["fontScale"] ?? "") ?? 0, 1.5, "Compose did not take the largest text size (journal: \(journal(app)))")
        for part in ["tracks", "offline_maps"] {
            let f = element(app, "journal.part.\(part)").frame
            // At scale 1.8 the words fit the 48 pt minimum on one line (screenshot journal-list-largest-text-light); the control
            // keeps that minimum and stays on screen. Whether its words are whole is read from the screenshot.
            XCTAssertGreaterThanOrEqual(f.height, 47.5, "the \(part) segment is under 48 pt (\(f.height) pt)")
            assertInside(f, window, "the \(part) segment")
        }
        let r = row(app, JournalLaunch.shortWalk).frame
        tap(app, at: CGPoint(x: r.minX + 80, y: r.midY))
        XCTAssertTrue(element(app, "journal.sheet.map").waitForExistence(timeout: 5), "no sheet")
        let top = CGFloat(probeDouble(app, "sheetTop") ?? Double(window.height / 2))
        point(app, window.midX, top + 12).press(forDuration: 0.05, thenDragTo: point(app, window.midX, top - 300),
                                                withVelocity: .slow, thenHoldForDuration: 0.3)
        RunLoop.current.run(until: Date().addingTimeInterval(1))
        for label in ["Distance", "Time", "Climb", "Descent", "Moving speed"] {
            let t = element(app, "journal.sheet.tile.\(label)")
            XCTAssertTrue(t.exists, "no \(label) tile")
            XCTAssertLessThanOrEqual(t.frame.maxX, window.maxX + 0.5, "the \(label) tile runs off the screen")
            XCTAssertGreaterThanOrEqual(t.frame.minX, window.minX - 0.5, "the \(label) tile runs off the screen")
        }
        keepScreenshot("journal-sheet-largest-text-light")
    }

    /// Run alone in the dark pass (app.yml), as the frame's own dark test.
    func testJournalScreenshotsInDark() {
        let app = openJournal()
        XCTAssertEqual(probe(app)["dark"], "1", "the frame did not take the dark appearance")
        keepScreenshot("journal-list-dark")
        longPress(app, JournalLaunch.longWalk)
        XCTAssertTrue(element(app, "journal.menu").waitForExistence(timeout: 5))
        keepScreenshot("journal-menu-dark")
        tapAbovePage(app)
        XCTAssertTrue(waitUntil(5) { !element(app, "journal.menu").exists })
        let f = row(app, JournalLaunch.shortWalk).frame
        tap(app, at: CGPoint(x: f.minX + 80, y: f.midY))
        XCTAssertTrue(element(app, "journal.sheet.map").waitForExistence(timeout: 5))
        RunLoop.current.run(until: Date().addingTimeInterval(2))
        keepScreenshot("journal-sheet-half-dark")
        // From the window's frame: under a sheet the frame's probe is hidden from the accessibility tree (S3).
        let window = app.windows.firstMatch.frame
        // Closed by a tap on the scrim above the half sheet (the frame's sheet host takes a tap there as the scrim's since the
        // landscape-strip piece, as Android's Material sheet does).
        tap(app, at: CGPoint(x: window.midX, y: 120))
        XCTAssertTrue(waitUntil(5) { !element(app, "frame.sheet").exists }, "a tap on the scrim did not close the half sheet")
        tapCentre(app, "journal.part.offline_maps")
        keepScreenshot("journal-offline-maps-dark")
    }
}

/// DIAGNOSTIC ONLY (branch app-share-sheet-probe, never merged): what of the share sheet the UI test can see, and how long
/// reads take, from the moment sheetUp turns 1 (app 50236824111: a blank sheet for about 14 s ignored the drag).
/// At sheetUp=1 and then each 5 s up to 30 s, whenever the test's own waits give it a turn: the app's hierarchy
/// (app.debugDescription) into an attachment kept even on success, and one line:
///   [sheet probe] <test>: read=<n> t=<s since sheetUp> copy=<0|1> saveToFiles=<0|1> fileRow=<0|1> took=<s>
/// Every journal.probe poll of the share waits, one line:
///   [sheet poll] <test>: t=<s since sheetUp, or na before it> took=<s>
final class SheetProbe {
    private let test: XCTestCase
    private let app: XCUIApplication
    private var sheetUpAt: Date?
    private var reads = 0

    init(_ test: XCTestCase, _ app: XCUIApplication) { self.test = test; self.app = app }

    private func since(_ d: Date) -> String {
        guard let up = sheetUpAt else { return "na" }
        return String(format: "%.2f", d.timeIntervalSince(up))
    }

    /// Times one journal.probe poll and gives the sheet reads their turn.
    func poll<T>(_ read: () -> T) -> T {
        let start = Date()
        let value = read()
        let end = Date()
        print("[sheet poll] \(test.name): t=\(since(start)) took=\(String(format: "%.2f", end.timeIntervalSince(start)))")
        tick()
        return value
    }

    func sheetIsUp() {
        if sheetUpAt == nil { sheetUpAt = Date(); tick() }
    }

    /// The read at sheetUp=1 and each 5 s after, up to 30 s.
    func tick() {
        guard let up = sheetUpAt, reads <= 6, Date().timeIntervalSince(up) >= Double(reads) * 5 else { return }
        let start = Date()
        let tree = app.debugDescription
        let copy = app.buttons["Copy"].exists
        let save = app.buttons["Save to Files"].exists
        let row = app.staticTexts.matching(NSPredicate(format: "label CONTAINS %@", "forager-track-")).count > 0
        let end = Date()
        let attachment = XCTAttachment(string: tree)
        attachment.name = "sheet-tree-\(reads)-t\(since(start))"
        attachment.lifetime = .keepAlways
        test.add(attachment)
        print("[sheet probe] \(test.name): read=\(reads) t=\(since(start)) copy=\(copy ? 1 : 0) saveToFiles=\(save ? 1 : 0) " +
              "fileRow=\(row ? 1 : 0) took=\(String(format: "%.2f", end.timeIntervalSince(start)))")
        reads += 1
    }
}
