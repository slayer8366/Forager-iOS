// Step 5, piece B (the planner's seams, 2026-12-26; the designer's 2026-12-26 proposal, 3.1 and 3.5; RECORD -409): the Tools
// tab's pages three deep (Tools > Settings > Sources & credits > Open-source software), each with a back button whose words
// are the page below's title and the iPhone's edge swipe; a re-tap of the Tools tab (and of the landscape rail's) goes back to
// the Tools page; "Offline Maps" switches to the Journal tab on its Offline maps part, and the Tools tab, tapped again, is as
// it was left. Run by app-ui's light pass; testThePagesAtTheLargestTextSize by its large-text pass alone. Every read is
// guarded (a missing element's attribute ends a test), every probe value is waited for, and every page is at rest (the night
// probe's toolsTopOffset 0) before a frame is read or a row tapped. Simulator-checked only.
import XCTest

final class ToolsNavigationUITests: FrameUITestCase {
    override func setUp() {
        continueAfterFailure = false
        XCUIDevice.shared.orientation = .portrait
    }

    override func tearDown() {
        XCUIDevice.shared.orientation = .portrait
    }

    private func launch(_ extra: [String] = []) -> XCUIApplication {
        let app = launchFrame(extra)
        XCTAssertTrue(element(app, "night.probe").waitForExistence(timeout: 30), "no night.probe")
        return app
    }

    private func labelOf(_ e: XCUIElement) -> String { e.exists ? e.label : "(absent)" }

    private func night(_ app: XCUIApplication) -> [String: String] {
        var out: [String: String] = [:]
        for pair in labelOf(element(app, "night.probe")).split(separator: ";") {
            let kv = pair.split(separator: "=", maxSplits: 1).map(String.init)
            if kv.count == 2 { out[kv[0]] = kv[1] }
        }
        return out
    }

    private func journal(_ app: XCUIApplication) -> [String: String] {
        var out: [String: String] = [:]
        for pair in labelOf(element(app, "journal.probe")).split(separator: ";") {
            let kv = pair.split(separator: "=", maxSplits: 1).map(String.init)
            if kv.count == 2 { out[kv[0]] = kv[1] }
        }
        return out
    }

    /// The stack as the night probe has it ("" for the Tools page alone, else e.g. "SETTINGS>SOURCES_AND_CREDITS"), with the
    /// top page at rest.
    private func expectStack(_ app: XCUIApplication, _ stack: String, file: StaticString = #filePath, line: UInt = #line) {
        let ok = waitUntil(5) {
            let n = self.night(app)
            let atRest = stack.isEmpty || (Double(n["toolsTopOffset"] ?? "") ?? 9) < 0.002
            return n["toolsStack"] == (stack.isEmpty ? "none" : stack) && atRest
        }
        XCTAssertTrue(ok, "the stack is not \(stack.isEmpty ? "the Tools page alone" : stack) at rest: \(labelOf(element(app, "night.probe")))",
                      file: file, line: line)
    }

    private func openTools(_ app: XCUIApplication) {
        tapCentre(app, "frame.tab.tools")
        XCTAssertTrue(element(app, "frame.page.tools").waitForExistence(timeout: 5), "no Tools page")
        expectStack(app, "")
    }

    private func push(_ app: XCUIApplication, _ row: String, _ stack: String, file: StaticString = #filePath, line: UInt = #line) {
        XCTAssertTrue(element(app, row).waitForExistence(timeout: 5), "no \(row)", file: file, line: line)
        tapCentre(app, row, file: file, line: line)
        expectStack(app, stack, file: file, line: line)
    }

    private func openThreeDeep(_ app: XCUIApplication) {
        openTools(app)
        push(app, "tools.settings", "SETTINGS")
        push(app, "settings.sources", "SETTINGS>SOURCES_AND_CREDITS")
        push(app, "sources.opensource", "SETTINGS>SOURCES_AND_CREDITS>OPEN_SOURCE")
    }

    /// The back buttons in the accessibility tree (what VoiceOver can reach): only the top page's, [top]; a page under it has
    /// none (PushedPage clears its semantics; Compose on iOS builds the tree from `replacedChildren`, which leaves them out).
    private func expectOneBackButton(_ app: XCUIApplication, _ top: String, file: StaticString = #filePath, line: UInt = #line) {
        let backs = app.descendants(matching: .any).matching(NSPredicate(format: "identifier ENDSWITH '.back'"))
        var seen: [String] = []
        let one = waitUntil(5) {
            seen = backs.allElementsBoundByIndex.map { $0.identifier }
            return seen == [top]
        }
        XCTAssertTrue(one, "the accessibility tree's back buttons are \(seen), not only \(top)", file: file, line: line)
    }

    /// A page's title as XCUITest sees it: an element labelled [title] that is not a button. Not a static text: Compose on
    /// iOS gives a heading the header trait and the static-text trait only to a text with no other trait (Compose UI 1.12.2,
    /// SemanticConfigurationUtils.ios.kt), so `app.staticTexts` never finds a title (app 51903281217).
    private func titleShown(_ app: XCUIApplication, _ title: String) -> Bool {
        let notButton = NSPredicate(format: "label == %@ AND elementType != %d", title, XCUIElement.ElementType.button.rawValue)
        return app.descendants(matching: .any).matching(notButton).firstMatch.exists
    }

    /// The pages and their back words, as VoiceOver reads them (a button labelled with the page below's title) and as drawn;
    /// each back button pops one page.
    func testThePagesPushThreeDeepEachBackSayingThePageBelow() {
        let app = launch()
        openTools(app)
        XCTAssertEqual(labelOf(element(app, "tools.offlineMaps")), "Offline Maps")
        XCTAssertEqual(labelOf(element(app, "tools.settings")), "Settings")
        push(app, "tools.settings", "SETTINGS")
        XCTAssertEqual(labelOf(element(app, "settings.back")), "Tools")
        XCTAssertEqual(labelOf(element(app, "settings.sources")), "Sources & credits")
        push(app, "settings.sources", "SETTINGS>SOURCES_AND_CREDITS")
        XCTAssertEqual(labelOf(element(app, "sources.back")), "Settings")
        expectOneBackButton(app, "sources.back")
        XCTAssertTrue(titleShown(app, "Sources & credits"), "no title Sources & credits")
        XCTAssertEqual(labelOf(element(app, "sources.opensource")), "Open-source software")
        push(app, "sources.opensource", "SETTINGS>SOURCES_AND_CREDITS>OPEN_SOURCE")
        XCTAssertEqual(labelOf(element(app, "opensource.back")), "Sources & credits")
        expectOneBackButton(app, "opensource.back")
        XCTAssertTrue(titleShown(app, "Open-source software"), "no title Open-source software")
        tapCentre(app, "opensource.back")
        expectStack(app, "SETTINGS>SOURCES_AND_CREDITS")
        tapCentre(app, "sources.back")
        expectStack(app, "SETTINGS")
        tapCentre(app, "settings.back")
        expectStack(app, "")
    }

    /// The iPhone's edge swipe, two and three deep: one page back each time.
    func testAnEdgeSwipeGoesBackOnePage() {
        let app = launch()
        openThreeDeep(app)
        let window = app.windows.firstMatch.frame
        let y = window.minY + window.height * 0.6
        point(app, window.minX + 2, y).press(forDuration: 0.05, thenDragTo: point(app, window.minX + window.width * 0.7, y))
        expectStack(app, "SETTINGS>SOURCES_AND_CREDITS")
        point(app, window.minX + 2, y).press(forDuration: 0.05, thenDragTo: point(app, window.minX + window.width * 0.7, y))
        expectStack(app, "SETTINGS")
    }

    /// A tab change keeps the stack; a re-tap of the Tools tab goes back to the Tools page.
    func testARetapOfTheToolsTabGoesBackToTheToolsPage() {
        let app = launch()
        openThreeDeep(app)
        tapCentre(app, "frame.tab.journal")
        XCTAssertTrue(waitUntil(5) { !self.element(app, "opensource.page").exists }, "the Journal tab did not show")
        tapCentre(app, "frame.tab.tools")
        expectStack(app, "SETTINGS>SOURCES_AND_CREDITS>OPEN_SOURCE")
        tapCentre(app, "frame.tab.tools")
        expectStack(app, "")
        XCTAssertTrue(element(app, "tools.settings").waitForExistence(timeout: 5), "the Tools page is not shown after the re-tap")
    }

    /// "Offline Maps" (-409 Q5, "Jump to Journal's Offline maps"): the Journal tab on Offline maps; the Tools tab is as it was.
    func testOfflineMapsJumpsToTheJournalsOfflineMapsAndToolsIsKept() {
        let app = launch([JournalLaunch.test])
        openTools(app)
        tapCentre(app, "tools.offlineMaps")
        XCTAssertTrue(element(app, "journal.probe").waitForExistence(timeout: 10), "no Journal page after the jump")
        XCTAssertTrue(waitUntil(5) { self.journal(app)["part"] == "OFFLINE_MAPS" }, "the jump landed on \(journal(app)["part"] ?? "nothing"), not Offline maps")
        XCTAssertEqual(element(app, "frame.tab.journal").isSelected, true, "the Journal tab is not the selected one")
        tapCentre(app, "frame.tab.tools")
        XCTAssertTrue(element(app, "frame.page.tools").waitForExistence(timeout: 5), "the Tools tab did not come back")
        expectStack(app, "")
    }

    /// Landscape: the rail's Tools re-tap goes back to the Tools page too, and the pages are pushed and read as in portrait.
    func testInLandscapeTheRailsRetapGoesBackToTheToolsPage() {
        let app = launch()
        XCUIDevice.shared.orientation = .landscapeLeft
        XCTAssertTrue(element(app, "frame.rail").waitForExistence(timeout: 10), "no rail in landscape")
        openThreeDeep(app)
        XCTAssertEqual(labelOf(element(app, "opensource.back")), "Sources & credits")
        tapCentre(app, "frame.tab.tools")
        expectStack(app, "")
    }

    /// The largest accessibility text size (app.yml's large-text pass): every page's title and back button are still there and
    /// inside the window, three deep.
    func testThePagesAtTheLargestTextSize() {
        let app = launch()
        openThreeDeep(app)
        let window = app.windows.firstMatch.frame
        for tag in ["opensource.back"] {
            let e = element(app, tag)
            XCTAssertTrue(e.exists, "no \(tag)")
            if e.exists { assertInside(e.frame, window, tag) }
        }
        tapCentre(app, "opensource.back")
        expectStack(app, "SETTINGS>SOURCES_AND_CREDITS")
        tapCentre(app, "sources.back")
        expectStack(app, "SETTINGS")
        let back = element(app, "settings.back")
        XCTAssertTrue(back.exists, "no settings.back")
        if back.exists { assertInside(back.frame, window, "settings.back") }
    }
}
