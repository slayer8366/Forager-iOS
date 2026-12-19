// Controls for FrameUITestCase's failure path (the independent review of app-probe-on-failure, items 2 and 3), with a test
// double for the probe's read, so no app is launched. Each control replaces the base class's seam `recordIntoXCTest` with a
// closure that captures the issues instead of handing them to XCTest, puts the default back, and only then checks, with
// ordinary assertions recorded for real: the captured issues are exactly the originals, in order, with their descriptions
// unchanged ("failed - <message>" for XCTFail); the probe is attached to the first failure only (its text from
// `probeAtFailure`, as XCTAttachment does not give it back); and how often the probe was read. So the controls end "Passed"
// (the gate admits only that; XCTExpectFailure left them "Expected Failure", app run 48958881115). The default is also put
// back in a teardown block, so an early stop cannot leave it replaced, and a later teardown block fails the control if its
// checks never ran.
import XCTest

final class FrameUITestCaseControlTests: FrameUITestCase {
    private static let original = "the original assertion"
    private var captured: [XCTIssue] = []
    private var restore: ((XCTIssue) -> Void)?
    private var checked = false

    /// From here until `stopCapturing()`, issues go to `captured`, not to XCTest.
    private func startCapturing() {
        // Teardown blocks run last-added first: the default is put back, then the checks are required to have run.
        addTeardownBlock { [unowned self] in XCTAssertTrue(self.checked, "the control stopped before its checks") }
        let saved = recordIntoXCTest
        restore = saved
        addTeardownBlock { [unowned self] in self.recordIntoXCTest = saved }
        recordIntoXCTest = { [unowned self] in self.captured.append($0) }
    }

    /// The default seam back, so the assertions after this are recorded into XCTest.
    private func stopCapturing() {
        if let saved = restore { recordIntoXCTest = saved }
    }

    /// The read itself fails (as a snapshot of a hung app would), with the class stopping at its first failure: the original
    /// is recorded, unmodified, with the read's failure noted on it; the read's own failure is swallowed. (Captured, the
    /// original does not stop the test: the stop is XCTest's, in the default seam.)
    func testTheOriginalSurvivesAReadThatFails() {
        continueAfterFailure = false
        appStateOf = { _ in .runningForeground }
        var duringRead: Bool?
        readProbeAtFailure = { [unowned self] in
            duringRead = self.continueAfterFailure
            XCTFail("the probe's query failed")
            return "never shown"
        }
        startCapturing()
        XCTFail(Self.original)
        stopCapturing()
        // S5 (review of 2026-12-14): true during the read, false again after it, as the class set it.
        XCTAssertEqual(duringRead, true, "continueAfterFailure was not true during the read at a failure")
        XCTAssertEqual(continueAfterFailure, false, "continueAfterFailure was not put back after the read at a failure")
        XCTAssertEqual(captured.map(\.compactDescription), ["failed - " + Self.original], "not exactly the original")
        XCTAssertEqual(captured.map(\.attachments.count), [1], "the probe not attached once")
        XCTAssertEqual(probeAtFailure, "probe: unavailable (query failed)")
        XCTAssertNotEqual(probeAtFailure, "never shown", "the failed read's text was attached")
        XCTAssertEqual(probeReads, 1, "the probe was not read once")
        checked = true
    }

    /// A class that continues after failures: three failures, one read (the first).
    func testOnlyTheFirstFailureReadsTheProbe() {
        continueAfterFailure = true
        readProbeAtFailure = { "touches=downs=1" }
        startCapturing()
        XCTFail(Self.original); XCTFail(Self.original); XCTFail(Self.original)
        stopCapturing()
        XCTAssertEqual(captured.map(\.compactDescription), Array(repeating: "failed - " + Self.original, count: 3),
                       "not exactly the originals")
        XCTAssertEqual(captured.map(\.attachments.count), [1, 0, 0], "the probe not on the first failure only")
        XCTAssertEqual(probeAtFailure, "touches=downs=1")
        XCTAssertEqual(probeReads, 1, "a snapshot for every failure")
        checked = true
    }

    /// A message that already carries the probe takes no read.
    func testAMessageWithTheProbeTakesNoRead() {
        continueAfterFailure = true
        readProbeAtFailure = { "touches=downs=1" }
        startCapturing()
        XCTFail("no card (probe: [touches: downs=1])")
        stopCapturing()
        XCTAssertEqual(captured.map(\.compactDescription), ["failed - no card (probe: [touches: downs=1])"],
                       "not exactly the original")
        XCTAssertEqual(captured.map(\.attachments.count), [0], "attached although the message carries the probe")
        XCTAssertNil(probeAtFailure, "a probe although the message carries it")
        XCTAssertEqual(probeReads, 0, "read although the message carries the probe")
        checked = true
    }

    /// An issue that is not a failure (a warning, as the CLLocationManager runtime warning in RecordScreenUITests) takes no
    /// read, so the test's first failure still gets it. The warning's type is .assertionFailure on purpose: a check keyed on
    /// the type alone would read here; only its severity says it is not a failure.
    func testAWarningBeforeAFailureLeavesTheReadForTheFailure() {
        continueAfterFailure = true
        readProbeAtFailure = { "touches=downs=1" }
        startCapturing()
        record(XCTIssue(type: .assertionFailure, compactDescription: "a warning", severity: .warning))
        let readsAfterWarning = probeReads, probeAfterWarning = probeAtFailure
        XCTFail(Self.original)
        stopCapturing()
        XCTAssertEqual(captured.map(\.compactDescription), ["a warning", "failed - " + Self.original],
                       "not exactly the warning and the original")
        XCTAssertEqual(captured.map(\.isFailure), [false, true], "the warning's severity changed")
        XCTAssertEqual(captured.map(\.attachments.count), [0, 1], "the probe not on the failure only")
        XCTAssertEqual(readsAfterWarning, 0, "a warning took the read")
        XCTAssertNil(probeAfterWarning, "a warning took the probe")
        XCTAssertEqual(probeReads, 1, "the failure after a warning was not read")
        XCTAssertEqual(probeAtFailure, "touches=downs=1")
        checked = true
    }

    // The review of 2026-12-14: S1 (an issue raised during a read is never silently lost), S3 (a test that taps fails when
    // the watcher never showed), S5 (continueAfterFailure is put back after the quiet read). No app is launched: the app's
    // state and the probe's label come from the class's seams.

    /// S1: the app stops during the read of the touch line (its state before the read was running, after it not): the
    /// failure raised then is recorded into the test once the read is over, as it was raised.
    func testAFailureDuringAQuietReadWhileTheAppStopsIsRecorded() {
        continueAfterFailure = true
        readProbeAtFailure = { "touches=downs=1" }
        var states: [XCUIApplication.State] = [.runningForeground, .notRunning]
        appStateOf = { _ in states.count > 1 ? states.removeFirst() : states[0] }
        readProbeLabel = { _ in XCTFail("the app crashed (test)"); return nil }
        startCapturing()
        let text = quietTouches(XCUIApplication())
        stopCapturing()
        XCTAssertNil(text, "a touch line from a read that failed")
        XCTAssertEqual(captured.map(\.compactDescription), ["failed - the app crashed (test)"],
                       "the failure raised while the app stopped was not recorded, or not as raised")
        XCTAssertEqual(issuesDuringReads.map(\.compactDescription), ["failed - the app crashed (test)"], "not kept as raised")
        checked = true
    }

    /// S1: the read's own query fails while the app goes on running: kept and printed, not recorded into the test.
    func testAQueryFailureDuringAQuietReadWhileTheAppRunsIsKeptNotRecorded() {
        continueAfterFailure = true
        readProbeAtFailure = { "touches=downs=1" }
        appStateOf = { _ in .runningForeground }
        readProbeLabel = { _ in XCTFail("the query failed (test)"); return nil }
        startCapturing()
        let text = quietTouches(XCUIApplication())
        stopCapturing()
        XCTAssertNil(text)
        XCTAssertEqual(captured.count, 0, "the read's own query failure was recorded into the test")
        XCTAssertEqual(issuesDuringReads.map(\.compactDescription), ["failed - the query failed (test)"], "not kept as raised")
        checked = true
    }

    /// S5: the quiet read sets continueAfterFailure true while it reads and puts the class's false back after.
    func testAQuietReadPutsContinueAfterFailureBack() {
        continueAfterFailure = false
        appStateOf = { _ in .runningForeground }
        var duringRead: Bool?
        readProbeLabel = { [unowned self] _ in
            duringRead = self.continueAfterFailure
            return "safeTop=0.0;touches=downs=0:uikit=^taps=0,ended=0,cancelled=0;sheetTouch=none"
        }
        let text = quietTouches(XCUIApplication())
        XCTAssertEqual(text, "downs=0:uikit=^taps=0,ended=0,cancelled=0")
        XCTAssertEqual(duringRead, true, "continueAfterFailure was not true during the quiet read")
        XCTAssertEqual(continueAfterFailure, false, "continueAfterFailure was not put back after the quiet read")
    }

    /// S3: a tap check that finds the probe but no watcher in it (no counts: "uikit=none"), and no read in the test that
    /// shows the watcher: the test fails at its end, saying so.
    func testATestThatTapsWhileTheProbeShowsNoWatcherFails() {
        continueAfterFailure = true
        readProbeAtFailure = { "touches=downs=1" }
        appStateOf = { _ in .runningForeground }
        readProbeLabel = { _ in "safeTop=0.0;touches=downs=1:ups=1:uikit=none;sheetTouch=none" }
        startCapturing()
        _ = checkTap(XCUIApplication(), at: CGPoint(x: 10, y: 10), since: 0)
        checkWatcherSeen()
        stopCapturing()
        resetTapChecksForControl()
        XCTAssertEqual(captured.map(\.compactDescription), ["failed - " + FrameUITestCase.noWatcherMessage(tapChecks: 1)],
                       "a test that tapped with no watcher did not fail, or not with its message")
        checked = true
    }

    /// S3: the same tap check where the probe carries the watcher's counts: no failure.
    func testATestThatTapsWithTheWatcherDoesNotFailForIt() {
        continueAfterFailure = true
        readProbeAtFailure = { "touches=downs=1" }
        appStateOf = { _ in .runningForeground }
        readProbeLabel = { _ in "safeTop=0.0;touches=downs=1:ups=1:uikit=#1 10,10/active/safe@5:ended@66ms[]^taps=1,ended=1,cancelled=0" }
        startCapturing()
        _ = checkTap(XCUIApplication(), at: CGPoint(x: 10, y: 10), since: 0)
        checkWatcherSeen()
        stopCapturing()
        resetTapChecksForControl()
        XCTAssertEqual(captured.count, 0, "a test with the watcher failed for it")
        checked = true
    }

    // The owner's ruling of 2026-12-19 ("Re-tap once, logged"): the tap helper's own path (tapChecked, which tap(app, at:)
    // runs with the real tap and the real check), driven here with a counting tap and a scripted check, no app launched.

    /// A lifted touch: one tap, no re-tap, no "[re-tap]" line, nothing fails.
    func testTheHelperTapsALiftedTouchOnce() {
        continueAfterFailure = true
        readProbeAtFailure = { "touches=downs=1" }
        var taps = 0
        startCapturing()
        tapChecked(at: CGPoint(x: 67, y: 808), tapOnce: { taps += 1 }, check: { _ in .lifted(TapRetapTests.lifted4) },
                   file: #filePath, line: #line)
        stopCapturing()
        let (retapsSeen, lines) = (retaps, retapLog)
        resetRetapsForControl()
        XCTAssertEqual(taps, 1, "a lifted touch was tapped again")
        XCTAssertEqual(retapsSeen, 0, "a re-tap counted after a lift")
        XCTAssertEqual(lines, [], "a [re-tap] line after a lift")
        XCTAssertEqual(captured.count, 0, "a failure after a lift")
        checked = true
    }

    /// A touch UIKit cancelled, then a lift: two taps, one re-tap, one "[re-tap]" line naming the first touch, no failure,
    /// and no third tap or check.
    func testTheHelperTapsACancelledTouchTwiceAndNoMore() {
        continueAfterFailure = true
        readProbeAtFailure = { "touches=downs=1" }
        var taps = 0, checks = 0
        var outcomes: [TapOutcome] = [.cancelled(TapRetapTests.cancelled6), .lifted(TapRetapTests.lifted4)]
        let p = CGPoint(x: 67, y: 808)
        startCapturing()
        tapChecked(at: p, tapOnce: { taps += 1 }, check: { _ in
            checks += 1
            return outcomes.isEmpty ? .lifted(TapRetapTests.lifted4) : outcomes.removeFirst()
        }, file: #filePath, line: #line)
        stopCapturing()
        let (retapsSeen, lines) = (retaps, retapLog)
        resetRetapsForControl()
        XCTAssertEqual(taps, 2, "not exactly one re-tap")
        XCTAssertEqual(checks, 2, "not exactly two checks")
        XCTAssertEqual(retapsSeen, 1)
        XCTAssertEqual(lines, [TapRetap.retapLine(test: name, touch: TapRetapTests.cancelled6, at: p)])
        XCTAssertEqual(captured.count, 0, "a failure after a cancel then a lift")
        checked = true
    }
}
