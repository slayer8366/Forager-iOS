// Step 2's screen (dispatch 2026-12-07-step2-screen-ios; report docs/audits/2026-12-07-step2-screen-ios.md): the quick-settings
// panel, Back by's section and sheets, the settings, W6 and N3, and the evening line in the strip. Driven by step 2's own
// test arguments under the frame's probe: a recording's state with no fixes (step2-test-recording), notifications reported
// off (step2-test-notifications-off), a Back by tap (step2-test-backby-tap). Every touch at screen coordinates.
// Simulator-checked only.
import XCTest

enum Step2Launch {
    static let recording = "step2-test-recording"
    static let notificationsOff = "step2-test-notifications-off"
    static let backByTap = "step2-test-backby-tap"
}

final class Step2ScreenUITests: FrameUITestCase {
    override func setUp() {
        continueAfterFailure = false
        XCUIDevice.shared.orientation = .portrait
    }

    private func openPanel(_ app: XCUIApplication) {
        tapCentre(app, "frame.strip.quickSettings")
        XCTAssertTrue(element(app, "frame.quickSettings.panel").waitForExistence(timeout: 5), "no panel")
    }

    private func setOneHour(_ app: XCUIApplication) {
        tapCentre(app, "step2.qs.backBy.1h")
        XCTAssertTrue(element(app, "step2.qs.backBy.set").waitForExistence(timeout: 5), "no \"Back by …\" after +1 h")
    }

    func testNotRecordingBackBySaysToStartARecordingAndW6StandsAtTheFoot() {
        let app = launchFrame()
        // Read before the panel opens: while it is open the panel's outside closer hides the strip from accessibility.
        XCTAssertEqual(element(app, "frame.strip.quickSettings").label, "Quick settings")
        openPanel(app)
        let notRecording = element(app, "step2.qs.backBy.notRecording")
        XCTAssertTrue(notRecording.waitForExistence(timeout: 5))
        XCTAssertEqual(notRecording.label, "Start a recording to set a Back by time.")
        XCTAssertFalse(element(app, "step2.qs.backBy.1h").exists, "no Back by choices without a recording")
        let w6 = element(app, "step2.qs.w6")
        XCTAssertEqual(w6.label, "If your iPhone is silenced or in a Focus, Forager's alerts may not be heard or felt.")
        XCTAssertGreaterThanOrEqual(w6.frame.minY, app.switches["Off-track reminder"].frame.maxY - 0.5, "W6 is not at the foot")
        keepScreenshot("step2-panel-not-recording-light")
    }

    func testPlusOneHourSetsBackByWithTheDotAndClearClearsIt() {
        let app = launchFrame([Step2Launch.recording])
        openPanel(app)
        setOneHour(app)
        XCTAssertTrue(element(app, "step2.qs.backBy.set").label.hasPrefix("Back by "), "the set time's words")
        XCTAssertTrue(element(app, "frame.quickSettings.panel").exists, "the panel stays open after a choice, as Android's")
        XCTAssertFalse(element(app, "step2.qs.n3").exists, "no N3 with notifications on")
        keepScreenshot("step2-panel-back-by-set-light")
        // The button's label is read with the panel closed: while open, its outside closer hides the strip from accessibility.
        closePanel(app)
        XCTAssertEqual(element(app, "frame.strip.quickSettings").label, "Quick settings, Back by set")
        openPanel(app)
        tapCentre(app, "step2.qs.backBy.clear")
        XCTAssertTrue(waitUntil(5) { !element(app, "step2.qs.backBy.set").exists }, "Clear did not clear")
        closePanel(app)
        XCTAssertEqual(element(app, "frame.strip.quickSettings").label, "Quick settings")
    }

    private func closePanel(_ app: XCUIApplication) {
        let window = app.windows.firstMatch.frame
        tap(app, at: CGPoint(x: window.midX - 60, y: window.midY + 40))
        XCTAssertTrue(waitUntil(5) { !element(app, "frame.quickSettings.panel").exists }, "a tap on the map did not close the panel")
    }

    func testBackBysLineShowsInTheStripUnderThePosition() {
        let app = launchFrame([Step2Launch.recording])
        openPanel(app)
        setOneHour(app)
        let window = app.windows.firstMatch.frame
        tap(app, at: CGPoint(x: window.midX - 60, y: window.midY + 40))
        let line = element(app, "step2.line.backBy")
        XCTAssertTrue(line.waitForExistence(timeout: 5), "no Back by line in the strip (its last hour)")
        XCTAssertTrue(line.label.hasPrefix("Back by "))
        // Under the strip's readout line (with no fix, Android's one statement, so not the coordinates).
        XCTAssertGreaterThanOrEqual(line.frame.minY, element(app, "frame.strip.readout").frame.maxY - 0.5, "not under the readout line")
        assertInside(line.frame, element(app, "frame.strip.content").frame, "the Back by line")
        keepScreenshot("step2-strip-back-by-line-light")
    }

    func testPickATimeOpensTheWheelsAndSetSetsBackBy() {
        let app = launchFrame([Step2Launch.recording])
        openPanel(app)
        tapCentre(app, "step2.qs.backBy.pick")
        XCTAssertTrue(element(app, "step2.pick.set").waitForExistence(timeout: 5), "no Set: the wheels' sheet did not open")
        XCTAssertTrue(app.datePickers.firstMatch.exists, "no time wheels")
        keepScreenshot("step2-pick-a-time-light")
        tapCentre(app, "step2.pick.set")
        XCTAssertTrue(waitUntil(5) { !element(app, "step2.pick.set").exists }, "Set did not close the sheet")
        XCTAssertTrue(element(app, "step2.qs.backBy.set").waitForExistence(timeout: 5), "Set did not set Back by")
    }

    /// After each tap on a native control (a UISwitch or the segmented control), a failure carries the frame's probe: its
    /// Compose touch line and, with the UIKit touch watcher, each touch's recognisers and their states (report
    /// docs/audits/2026-12-11-step2-native-taps-ios.md).
    func testTheSwitchesAndTheMarginChange() {
        let app = launchFrame()
        openPanel(app)
        for label in ["Sundown alerts", "Off-track reminder"] {
            let toggle = app.switches[label]
            XCTAssertTrue(toggle.waitForExistence(timeout: 5), "no \(label) switch")
            let before = toggle.value as? String
            tap(app, at: CGPoint(x: toggle.frame.midX, y: toggle.frame.midY))
            XCTAssertTrue(waitUntil(5) { (toggle.value as? String) != before }, "\(label) did not change from \(before ?? "nil") (probe: \(probe(app)))")
            tap(app, at: CGPoint(x: toggle.frame.midX, y: toggle.frame.midY))
            XCTAssertTrue(waitUntil(5) { (toggle.value as? String) == before }, "\(label) did not change back (probe: \(probe(app)))")
        }
        let thirty = app.buttons["30 min"]
        XCTAssertTrue(thirty.waitForExistence(timeout: 5), "no \"30 min\" segment")
        tap(app, at: CGPoint(x: thirty.frame.midX, y: thirty.frame.midY))
        XCTAssertTrue(waitUntil(5) { thirty.isSelected }, "\"30 min\" not selected (probe: \(probe(app)))")
        let hour = app.buttons["1 h"]
        tap(app, at: CGPoint(x: hour.frame.midX, y: hour.frame.midY))
        XCTAssertTrue(waitUntil(5) { hour.isSelected }, "\"1 h\" not selected again (probe: \(probe(app)))")
    }

    func testN3ShowsWhenBackByIsSetWithNotificationsOff() {
        let app = launchFrame([Step2Launch.recording, Step2Launch.notificationsOff])
        openPanel(app)
        setOneHour(app)
        let n3 = element(app, "step2.qs.n3")
        XCTAssertTrue(n3.waitForExistence(timeout: 5), "no N3")
        XCTAssertEqual(n3.label, "Notifications are off for Forager, so your Back by alert won't reach you. Turn them on in Settings.")
        XCTAssertTrue(element(app, "step2.qs.n3.settings").exists, "no Settings button")
        keepScreenshot("step2-n3-light")
    }

    func testBackBysTapOpensTheSheetAndImBackClosesIt() {
        let app = launchFrame([Step2Launch.recording, Step2Launch.backByTap])
        let title = element(app, "step2.answer.title")
        XCTAssertTrue(title.waitForExistence(timeout: 10), "no answer sheet")
        XCTAssertTrue(title.label.hasPrefix("You planned to be back by "))
        XCTAssertTrue(element(app, "step2.answer.later").exists, "no +30 min")
        keepScreenshot("step2-answer-sheet-light")
        tapCentre(app, "step2.answer.imBack")
        XCTAssertTrue(waitUntil(5) { !element(app, "step2.answer.title").exists }, "I'm back did not close the sheet")
    }

    /// Run alone in the dark pass (app.yml), with the simulator set dark by simctl.
    func testStep2ScreenshotsInDark() {
        let app = launchFrame([Step2Launch.recording, Step2Launch.notificationsOff])
        XCTAssertEqual(probe(app)["dark"], "1", "not dark (probe: \(probe(app)))")
        openPanel(app)
        setOneHour(app)
        keepScreenshot("step2-panel-back-by-set-dark")
        // Report 3.4: no bare map inside the open panel, nor behind the wheels, in the dark either.
        let panel = element(app, "frame.quickSettings.panel").frame
        let inPanel = ShotPixels(XCUIScreen.main.screenshot())?.bareMap(inRounded: panel, radius: 12) ?? -1
        print("STEP2PIXELS dark panel \(panel): bare-map pixels \(inPanel)")
        tapCentre(app, "step2.qs.backBy.pick")
        XCTAssertTrue(element(app, "step2.pick.set").waitForExistence(timeout: 5))
        keepScreenshot("step2-pick-a-time-dark")
        let wheels = app.datePickers.firstMatch.frame
        let behindWheels = ShotPixels(XCUIScreen.main.screenshot())?.bareMap(in: wheels) ?? -1
        print("STEP2PIXELS dark wheels \(wheels): bare-map pixels \(behindWheels)")
        XCTAssertEqual(inPanel, 0, "bare map inside the open panel in the dark")
        XCTAssertEqual(behindWheels, 0, "bare map behind the time wheels in the dark")
    }
}
