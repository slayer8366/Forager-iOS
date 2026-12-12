// Controls for FrameUITestCase's failure path (the independent review of app-probe-on-failure, items 2 and 3), with a test
// double for the probe's read, so no app is launched. Each expects its failures (XCTExpectFailure, strict, matched on the
// original issue's description, which for XCTFail is "failed - <message>" (app-ui run 48916227336: a match on the bare
// message turned all three red)): if the original issue were lost, or an issue raised by the read leaked into the test, the
// test fails.
import XCTest

final class FrameUITestCaseControlTests: FrameUITestCase {
    private static let original = "the original assertion"

    private func expectOnlyTheOriginal() {
        let options = XCTExpectedFailure.Options()
        options.issueMatcher = { $0.compactDescription == "failed - " + Self.original }
        options.isStrict = true
        XCTExpectFailure("the original issue, unmodified", options: options)
    }

    /// The read itself fails (as a snapshot of a hung app would), with the class stopping at its first failure: the original
    /// is recorded, unmodified; the read's own failure is swallowed.
    func testTheOriginalSurvivesAReadThatFails() {
        continueAfterFailure = false
        readProbeAtFailure = { XCTFail("the probe's query failed"); return "never shown" }
        // Checked at teardown: the original's failure stops this test here (continueAfterFailure false).
        addTeardownBlock { [unowned self] in XCTAssertEqual(self.probeReads, 1, "the probe was not read once") }
        expectOnlyTheOriginal()
        XCTFail(Self.original)
    }

    /// A class that continues after failures: three failures, one read (the first).
    func testOnlyTheFirstFailureReadsTheProbe() {
        continueAfterFailure = true
        readProbeAtFailure = { "touches=downs=1" }
        expectOnlyTheOriginal()
        XCTFail(Self.original); XCTFail(Self.original); XCTFail(Self.original)
        XCTAssertEqual(probeReads, 1, "a snapshot for every failure")
    }

    /// A message that already carries the probe takes no read.
    func testAMessageWithTheProbeTakesNoRead() {
        continueAfterFailure = true
        readProbeAtFailure = { "touches=downs=1" }
        let options = XCTExpectedFailure.Options()
        options.issueMatcher = { $0.compactDescription.hasPrefix("failed - no card (probe:") }
        XCTExpectFailure("a message with the probe", options: options)
        XCTFail("no card (probe: [touches: downs=1])")
        XCTAssertEqual(probeReads, 0, "read although the message carries the probe")
    }

    /// An issue that is not a failure (a warning, as the CLLocationManager runtime warning in RecordScreenUITests) takes no
    /// read, so the test's first failure still gets it. The warning's type is .assertionFailure on purpose: a check keyed on
    /// the type alone would read here; only its severity says it is not a failure.
    func testAWarningBeforeAFailureLeavesTheReadForTheFailure() {
        continueAfterFailure = true
        readProbeAtFailure = { "touches=downs=1" }
        record(XCTIssue(type: .assertionFailure, compactDescription: "a warning", severity: .warning))
        XCTAssertEqual(probeReads, 0, "a warning took the read")
        expectOnlyTheOriginal()
        XCTFail(Self.original)
        XCTAssertEqual(probeReads, 1, "the failure after a warning was not read")
    }
}
