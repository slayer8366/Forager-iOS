// What the map frame's UI tests share (dispatch 2026-12-05-map-frame-ios; pre-build docs/audits/2026-12-05-map-frame-ios.md,
// section 6). Every tap and drag here is at screen coordinates, never a semantic tap (Forager's CLAUDE.md: a semantic tap
// asserts wiring, not what a finger gets). Elements are found by the frame's tags, which Compose gives iOS as accessibility
// identifiers.
import XCTest
import UIKit

/// The launch arguments: the frame, its test probe, and a clean cluster placement unless a test keeps it.
enum FrameLaunch {
    static let frame = "map-frame"
    static let probe = "frame-ui-test"
    static let resetPlacement = "frame-reset-placement"
    static let postSticky = "frame-post-sticky"
    static let postShort = "frame-post-short"
    static let showSheet = "frame-show-sheet"
    static let testSlots = "frame-test-slots"
    static let showTallSheet = "frame-show-tall-sheet"
    static let shareFile = "frame-share-file"
    static let topCard = "frame-test-top-card"
    static let noFix = "frame-no-fix"
    static let tallTopCard = "frame-test-tall-top-card"
}

extension XCTestCase {
    /// Launches the app on the frame. [extra] adds arguments; [resetPlacement] false keeps a stored cluster placement.
    func launchFrame(_ extra: [String] = [], resetPlacement: Bool = true) -> XCUIApplication {
        let app = XCUIApplication()
        var args = [FrameLaunch.frame, FrameLaunch.probe]
        if resetPlacement { args.append(FrameLaunch.resetPlacement) }
        app.launchArguments = args + extra
        (self as? FrameUITestCase)?.willLaunch(app)
        app.launch()
        XCTAssertTrue(app.wait(for: .runningForeground, timeout: 30), "the app did not come to the front")
        XCTAssertTrue(element(app, "frame.probe").waitForExistence(timeout: 60), "no frame.probe: the frame is not shown")
        return app
    }

    func element(_ app: XCUIApplication, _ id: String) -> XCUIElement {
        app.descendants(matching: .any).matching(identifier: id).firstMatch
    }

    /// The probe's label as a dictionary: safe-area insets, the dot, the camera (see FrameProbe.kt).
    func probe(_ app: XCUIApplication) -> [String: String] {
        let label = element(app, "frame.probe").label
        var out: [String: String] = [:]
        for pair in label.split(separator: ";") {
            let kv = pair.split(separator: "=", maxSplits: 1).map(String.init)
            if kv.count == 2 { out[kv[0]] = kv[1] }
        }
        return out
    }

    func probeDouble(_ app: XCUIApplication, _ key: String) -> Double? {
        guard let v = probe(app)[key] else { return nil }
        return Double(v)
    }

    /// The window's safe area, in points, as UIKit reports it to the app.
    func safeArea(_ app: XCUIApplication) -> (top: CGFloat, left: CGFloat, bottom: CGFloat, right: CGFloat) {
        let p = probe(app)
        func v(_ k: String) -> CGFloat { CGFloat(Double(p[k] ?? "") ?? -1) }
        return (v("safeTop"), v("safeLeft"), v("safeBottom"), v("safeRight"))
    }

    /// The window's rectangle inside the safe area, in points.
    func safeRect(_ app: XCUIApplication) -> CGRect {
        let window = app.windows.firstMatch.frame
        let s = safeArea(app)
        return CGRect(x: window.minX + s.left, y: window.minY + s.top,
                      width: window.width - s.left - s.right, height: window.height - s.top - s.bottom)
    }

    /// A point on the screen, in points from the window's top left.
    func point(_ app: XCUIApplication, _ x: CGFloat, _ y: CGFloat) -> XCUICoordinate {
        app.coordinate(withNormalizedOffset: CGVector(dx: 0, dy: 0)).withOffset(CGVector(dx: x, dy: y))
    }

    /// Several real touch points across an element's own bounds: its centre and four points 4 pt in from its corners.
    ///
    /// The rule for the display's corners (the review's S2), stated: a sample within 16 pt of the screen's left or right
    /// edge and within 64 pt of its top or bottom lies in the display's rounded corner region on current iPhones, where
    /// no finger lands (the first runs touched (398, 836) on a 402 by 874 screen and it reached nothing); such a sample
    /// is taken 16 pt in from that side instead. Nothing is fitted to a device's radius and no private API is read. A
    /// finger at a tab's outer bottom corner stays on the device check list.
    func samplePoints(_ frame: CGRect, window: CGRect) -> [CGPoint] {
        let i: CGFloat = 4
        let all = [CGPoint(x: frame.midX, y: frame.midY),
                   CGPoint(x: frame.minX + i, y: frame.minY + i), CGPoint(x: frame.maxX - i, y: frame.minY + i),
                   CGPoint(x: frame.minX + i, y: frame.maxY - i), CGPoint(x: frame.maxX - i, y: frame.maxY - i)]
        return all.map { inCornerRegion($0, window) ? movedInFromSide($0, window) : $0 }
    }

    func inCornerRegion(_ p: CGPoint, _ window: CGRect) -> Bool {
        let nearSide = p.x < window.minX + 16 || p.x > window.maxX - 16
        let nearEnd = p.y < window.minY + 64 || p.y > window.maxY - 64
        return nearSide && nearEnd
    }

    func movedInFromSide(_ p: CGPoint, _ window: CGRect) -> CGPoint {
        CGPoint(x: p.x < window.midX ? window.minX + 16 : window.maxX - 16, y: p.y)
    }

    /// A tap at [p]; then, in a FrameUITestCase, the tap's own touch is looked up in the UIKit watcher's text (T1,
    /// FrameUITestCase.checkTap; the tap's own touch is the first at [p] whose down came after the tap was asked for, the
    /// review of 2026-12-14, S2). If UIKit cancelled it, the point is tapped once more, logged ("[re-tap]") and counted
    /// (the owner's ruling of 2026-12-19, "Re-tap once, logged"); if UIKit cancels that touch too, the test fails there,
    /// naming both. Never more than one re-tap (TapRetap); a lift, an open touch or an unseen one is never tapped again.
    func tap(_ app: XCUIApplication, at p: CGPoint, file: StaticString = #filePath, line: UInt = #line) {
        guard let me = self as? FrameUITestCase else {
            point(app, p.x, p.y).tap()
            return
        }
        me.tapChecked(at: p, tapOnce: { point(app, p.x, p.y).tap() }, check: { since in me.checkTap(app, at: p, since: since) },
                      file: file, line: line)
    }

    func tapCentre(_ app: XCUIApplication, _ id: String, file: StaticString = #filePath, line: UInt = #line) {
        let e = element(app, id)
        XCTAssertTrue(e.waitForExistence(timeout: 10), "no \(id)", file: file, line: line)
        tap(app, at: CGPoint(x: e.frame.midX, y: e.frame.midY), file: file, line: line)
    }

    /// Waits until [condition] holds, polling; false on timeout.
    func waitUntil(_ timeout: TimeInterval, _ condition: () -> Bool) -> Bool {
        let end = Date().addingTimeInterval(timeout)
        while Date() < end {
            if condition() { return true }
            RunLoop.current.run(until: Date().addingTimeInterval(0.25))
        }
        return condition()
    }

    func assertInside(_ inner: CGRect, _ outer: CGRect, _ what: String, file: StaticString = #filePath, line: UInt = #line) {
        let tolerance: CGFloat = 0.5
        XCTAssertTrue(inner.minX >= outer.minX - tolerance && inner.minY >= outer.minY - tolerance &&
                      inner.maxX <= outer.maxX + tolerance && inner.maxY <= outer.maxY + tolerance,
                      "\(what) \(inner) is not inside \(outer)", file: file, line: line)
    }

    /// Keeps a screenshot in the result bundle under [name].
    func keepScreenshot(_ name: String) {
        let attachment = XCTAttachment(screenshot: XCUIScreen.main.screenshot())
        attachment.name = name
        attachment.lifetime = .keepAlways
        add(attachment)
    }

    /// Counts near-white pixels (each channel 230 or more) in a square of [halfSide] points around [centre], in a
    /// screenshot. The test map is one blue layer, so near-white there is the dot's ring and nothing else.
    func whitePixels(in shot: XCUIScreenshot, around centre: CGPoint, halfSide: CGFloat) -> Int {
        guard let cg = shot.image.cgImage else { return -1 }
        let scale = CGFloat(cg.width) / shot.image.size.width
        let x0 = max(0, Int((centre.x - halfSide) * scale)), y0 = max(0, Int((centre.y - halfSide) * scale))
        let x1 = min(cg.width, Int((centre.x + halfSide) * scale)), y1 = min(cg.height, Int((centre.y + halfSide) * scale))
        guard x1 > x0, y1 > y0 else { return 0 }
        let w = cg.width, h = cg.height
        var data = [UInt8](repeating: 0, count: w * h * 4)
        let drawn: Bool = data.withUnsafeMutableBytes { raw in
            guard let ctx = CGContext(data: raw.baseAddress, width: w, height: h, bitsPerComponent: 8, bytesPerRow: w * 4,
                                      space: CGColorSpaceCreateDeviceRGB(),
                                      bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue) else { return false }
            ctx.draw(cg, in: CGRect(x: 0, y: 0, width: w, height: h))
            return true
        }
        guard drawn else { return -1 }
        var count = 0
        for y in y0..<y1 {
            for x in x0..<x1 {
                let o = (y * w + x) * 4
                if data[o] >= 230 && data[o + 1] >= 230 && data[o + 2] >= 230 { count += 1 }
            }
        }
        return count
    }
}

/// The UI tests' base class (the review, 2026-12-11; the independent review's items 2 and 3): a test's first failure is
/// followed by the frame's probe as it stood then (its Compose touch line and the UIKit watcher's `:uikit=` entries), without
/// each assertion asking for it.
///
/// The original issue is always recorded, unmodified (its description and location as the assertion gave them). The probe is
/// read first, but in a way that cannot record into the test or interrupt it: `continueAfterFailure` is true for the read, and
/// any issue raised while reading comes back here and is swallowed (noted as "probe: unavailable (query failed)"). The probe
/// then goes out as a log line and as an attachment on the original issue, never as an issue of its own. Read once per test
/// (in a class that continues after failures the later ones take no snapshot), and not where the message already carries the
/// probe.
///
/// Only an issue that is a failure (`issue.isFailure`, its severity) takes the read: an issue that is not (the CLLocationManager
/// runtime warning in RecordScreenUITests took the once-per-test read in 11 passing tests) goes to XCTest unchanged, with no
/// read and `continueAfterFailure` untouched, and leaves one line, `[issue not a failure] <test>: type= severity= <text>`.
class FrameUITestCase: XCTestCase {
    /// The read; a control replaces it (FrameUITestCaseControlTests).
    var readProbeAtFailure: () -> String = { FrameUITestCase.liveProbe() }
    /// How often the read ran in this test (for the control).
    private(set) var probeReads = 0
    /// The probe text attached to this test's first failure, if any (for the control; XCTAttachment does not give it back).
    private(set) var probeAtFailure: String?
    /// Where record(_:) hands an issue to XCTest; a control replaces it (FrameUITestCaseControlTests).
    lazy var recordIntoXCTest: (XCTIssue) -> Void = { [unowned self] in self.recordInXCTest($0) }
    private func recordInXCTest(_ issue: XCTIssue) { super.record(issue) }
    private var reading = false
    private var nestedIssues = 0

    override func record(_ issue: XCTIssue) {
        // An issue raised while the probe or the touch line is read: kept and printed in full, never silently lost (the
        // review of 2026-12-14, S1). Once the read is over, a failure raised while the app's state changed (it stopped or
        // crashed during the read) is recorded into the test as raised; one raised while the app's state stayed as it was
        // is the read's own query failing, and stays printed only.
        if reading {
            nestedIssues += 1
            readIssues.append(issue)
            issuesDuringReads.append(issue)
            print("[issue during read] \(name): type=\(issue.type.rawValue) severity=\(issue.severity.rawValue) " +
                  "\(issue.compactDescription)\(issue.detailedDescription.map { " | \($0)" } ?? "")" +
                  "\(issue.sourceCodeContext.location.map { " at \($0.fileURL.lastPathComponent):\($0.lineNumber)" } ?? "")")
            return
        }
        // Not a failure (a warning): no read, passed on unchanged; one line saying what it carries.
        if !issue.isFailure {
            print("[issue not a failure] \(name): type=\(issue.type.rawValue) severity=\(issue.severity.rawValue) \(issue.compactDescription)")
            recordIntoXCTest(issue)
            return
        }
        var original = issue
        var raisedInRead: [XCTIssue] = []
        if probeReads == 0 && !issue.compactDescription.contains("probe:") {
            let (probe, toRecord) = guardedRead()
            raisedInRead = toRecord
            print("[probe at failure] \(name): \(probe)")
            probeAtFailure = probe
            original.add(XCTAttachment(string: probe))
        }
        recordIntoXCTest(original)
        for raised in raisedInRead { record(raised) }
    }

    /// The probe, or why not, without recording or interrupting: issues raised meanwhile are kept by [record] above; those
    /// raised while the app's state changed are handed back, to be recorded after the original.
    private func guardedRead() -> (String, [XCTIssue]) {
        probeReads += 1
        let app = XCUIApplication()
        let (text, toRecord, failed) = whileReading(app, from: appStateOf(app)) { readProbeAtFailure() }
        return (failed ? "probe: unavailable (query failed)" : text, toRecord)
    }

    /// Runs [read] with continueAfterFailure true and issues kept (S1, S5): returns its result, the failures raised while
    /// [app]'s state changed during it (from [before], its state as the read began; for the caller to record once the read
    /// is over), and whether any issue was raised.
    private func whileReading<T>(_ app: XCUIApplication, from before: XCUIApplication.State, _ read: () -> T) -> (T, [XCTIssue], Bool) {
        let keep = continueAfterFailure
        continueAfterFailure = true
        reading = true
        nestedIssues = 0
        readIssues = []
        let value = read()
        let after = appStateOf(app)
        reading = false
        continueAfterFailure = keep
        let raised = readIssues
        readIssues = []
        let toRecord = before == after ? [] : raised.filter { $0.isFailure }
        return (value, toRecord, !raised.isEmpty)
    }

    // T1 and T3 (docs/audits/2026-12-11-lost-tap-ios.md, section 11): the tap check and the per-test count of touches.

    /// The app's state; a control replaces it (FrameUITestCaseControlTests).
    var appStateOf: (XCUIApplication) -> XCUIApplication.State = { $0.state }
    /// The frame probe's label, or nil if it is not there; a control replaces it.
    var readProbeLabel: (XCUIApplication) -> String? = { app in
        let probe = app.descendants(matching: .any).matching(identifier: "frame.probe").firstMatch
        return probe.exists ? probe.label : nil
    }
    /// Every issue raised during a read in this test, as raised (for the control; each is also printed).
    private(set) var issuesDuringReads: [XCTIssue] = []
    private var readIssues: [XCTIssue] = []

    /// The runner's system uptime in ms: the clock of the watcher's downs (UITouch.timestamp), on the same machine.
    static func uptimeMillis() -> Int { Int(ProcessInfo.processInfo.systemUptime * 1000) }

    /// The tap helper's path (tap(app, at:) gives it the real tap and the real check; a control gives it fakes): each touch
    /// is asked for, its time noted, tapped once by [tapOnce] and checked by [check] (given that time), as TapRetap decides;
    /// before a re-tap, the "[re-tap]" line is printed and kept, and the re-tap counted; a second cancel fails here.
    func tapChecked(at p: CGPoint, tapOnce: () -> Void, check: (Int) -> TapOutcome, file: StaticString, line: UInt) {
        let run = TapRetap.drive({
            let since = FrameUITestCase.uptimeMillis()
            lastTapRequestedAt = since
            tapOnce()
            return check(since)
        }, onRetap: { touch in
            retaps += 1
            let logLine = TapRetap.retapLine(test: name, touch: touch, at: p)
            retapLog.append(logLine)
            print(logLine)
        })
        if let failure = run.failure { XCTFail(failure, file: file, line: line) }
    }

    /// The "[re-tap]" lines printed in this test (for the controls).
    private(set) var retapLog: [String] = []

    /// For the controls only: forget their re-taps, so they count in no test's line and in no run's sum.
    func resetRetapsForControl() {
        retaps = 0
        retapLog = []
    }

    /// When the last tap() (or its re-tap) was asked for (uptimeMillis), so a test can find that tap's touch itself.
    var lastTapRequestedAt = 0
    /// Re-taps after a UIKit cancel in this test, and in this run of the bundle so far, added at each test's end (the
    /// owner's ruling of 2026-12-19).
    private(set) var retaps = 0
    private(set) static var runRetaps = 0
    private static var testsWithRetaps = 0
    private static var summaryObserver: RetapRunSummary?

    /// The run's sum of re-taps, printed once when the bundle finishes (each xcodebuild pass is its own run).
    override class func setUp() {
        super.setUp()
        if summaryObserver == nil {
            let observer = RetapRunSummary()
            summaryObserver = observer
            XCTestObservationCenter.shared.addTestObserver(observer)
        }
    }

    fileprivate static func runSummaryLine() -> String {
        "[re-taps] run: retaps=\(runRetaps) in \(testsWithRetaps) test(s)"
    }
    private var launches = 0
    private var lastCounts: (taps: Int, ended: Int, cancelled: Int)?
    private var priorCounts = (taps: 0, ended: 0, cancelled: 0)
    /// An earlier launch's counts were taken from the last read before it, not read at its end.
    private var countsPartial = false
    /// S3: tap checks in this test; whether a read ever showed the watcher (its counts); whether one showed the probe without.
    private var tapChecks = 0
    private var watcherSeen = false
    private var probeWithoutWatcher = false

    /// The probe's `touches` value, read without stopping the test (as the read at a failure is), or nil if the app or the
    /// probe is not there. Issues raised meanwhile are printed; a failure raised while the app's state changed is recorded
    /// once the read is over (S1).
    func quietTouches(_ app: XCUIApplication) -> String? {
        let before = appStateOf(app)
        guard before == .runningForeground || before == .runningBackground else { return nil }
        let (text, toRecord, failed) = whileReading(app, from: before) { () -> String? in
            guard let label = readProbeLabel(app) else { return nil }
            for pair in label.split(separator: ";") where pair.hasPrefix("touches=") {
                return String(pair.dropFirst("touches=".count))
            }
            return nil
        }
        for raised in toRecord { record(raised) }
        guard !failed, let text else { return nil }
        if let c = TouchWatchText.counts(text) {
            lastCounts = c
            watcherSeen = true
        } else {
            probeWithoutWatcher = true
        }
        return text
    }

    /// T1: after a tap at [p], its own touch in the watcher's text (the first at [p] whose down came at or after [since],
    /// when the tap was asked for), polled for up to 2 s while it is not yet written or still open, and returned; the tap
    /// helper decides (TapRetap). Open or not seen (a touch on another window, or no watcher): a line here.
    @discardableResult
    func checkTap(_ app: XCUIApplication, at p: CGPoint, since: Int) -> TapOutcome {
        tapChecks += 1
        var outcome = TapOutcome.unseen
        let end = Date().addingTimeInterval(2)
        poll: while true {
            if let text = quietTouches(app) {
                outcome = TouchWatchText.classify(text, since: since, at: p)
                switch outcome {
                case .lifted, .cancelled: break poll
                case .open, .unseen: break
                }
            }
            if Date() >= end { break poll }
            RunLoop.current.run(until: Date().addingTimeInterval(0.1))
        }
        switch outcome {
        case .lifted, .cancelled:
            break
        case .open(let t):
            print("[tap open] \(name): after 2 s \(t.raw)")
        case .unseen:
            print("[tap unseen] \(name): no watcher entry at \(Int(p.x)),\(Int(p.y)) with its down after \(since)")
        }
        return outcome
    }

    /// S3's message: a test that tapped, whose probe was read but never showed the watcher.
    static func noWatcherMessage(tapChecks: Int) -> String {
        "the UIKit touch watcher never showed in the probe (no counts in its touch line) after \(tapChecks) tap check(s): " +
            "no tap in this test could be checked"
    }

    /// S3, at the test's end: it fails if it checked taps and found the probe, but never the watcher in it. A test whose
    /// probe was never readable (another window over it, or no frame) is not failed for it.
    func checkWatcherSeen(file: StaticString = #filePath, line: UInt = #line) {
        guard tapChecks > 0, !watcherSeen, probeWithoutWatcher else { return }
        XCTFail(Self.noWatcherMessage(tapChecks: tapChecks), file: file, line: line)
    }

    /// For the controls only: forget their tap checks, so the test's own end does not judge them.
    func resetTapChecksForControl() {
        tapChecks = 0
        watcherSeen = false
        probeWithoutWatcher = false
    }

    /// Before a launch by launchFrame: an earlier launch's counts are kept (read now if the app still runs, else as last
    /// read).
    func willLaunch(_ app: XCUIApplication) {
        if launches > 0 {
            if quietTouches(app).flatMap({ TouchWatchText.counts($0) }) == nil { countsPartial = true }
            if let c = lastCounts {
                priorCounts = (taps: priorCounts.taps + c.taps, ended: priorCounts.ended + c.ended,
                               cancelled: priorCounts.cancelled + c.cancelled)
            }
        }
        launches += 1
        lastCounts = nil
    }

    /// P6b, the guard: how many outside hosts the running app's map may have refused by the test's end (0 but in its control).
    var outsideHostsExpected = 0

    /// P6b, the guard (the planner, 2026-12-20): at every test's end, the running app's probe must count no outside host its map
    /// asked for (`outsideHostsRefused`, the frame's probe, or the harnesses' `offline.guard`). A test that launched nothing
    /// and finds no app running reads nothing.
    func checkNoOutsideHost(file: StaticString = #filePath, line: UInt = #line) {
        let app = XCUIApplication()
        guard app.state == .runningForeground else { return }
        let frameProbe = app.descendants(matching: .any).matching(identifier: "frame.probe").firstMatch
        let harness = app.descendants(matching: .any).matching(identifier: "offline.guard").firstMatch
        let label = frameProbe.exists ? frameProbe.label : (harness.exists ? harness.label : nil)
        guard let label = label else { return }
        let pair = label.split(separator: ";").first { $0.hasPrefix("outsideHostsRefused=") }
        XCTAssertEqual(pair.map(String.init), "outsideHostsRefused=\(outsideHostsExpected)",
                       "MAP GUARD: the map asked for an outside host in this test", file: file, line: line)
    }

    /// Set by a test that stores a map type other than Trail (a chip chosen, an unknown key stored): after its own checks, the
    /// test's end launches the app once with `frame-map-types-reset` and quits it, so the next test, in any class and any
    /// order, starts on Trail (app 50798723565: NoSignalSwitchUITests left Street stored, and P6a's map test then asked for
    /// Street's tiles at launch).
    var storedMapTypeChanged = false

    func restoreTrailIfTheStoredMapTypeChanged(file: StaticString = #filePath, line: UInt = #line) {
        guard storedMapTypeChanged else { return }
        storedMapTypeChanged = false
        let app = XCUIApplication()
        let base = ProcessInfo.processInfo.environment["OFFLINE_TEST_BASE"] ?? ""
        if !base.isEmpty { app.launchEnvironment = ["OFFLINE_TEST_BASE": base] }
        app.launchArguments = [FrameLaunch.frame, FrameLaunch.probe, FrameLaunch.noFix, "frame-map-types-reset"]
        app.launch()
        let probe = element(app, "frame.probe")
        let restored = probe.waitForExistence(timeout: 60) && waitUntil(20) {
            probe.exists && probe.label.split(separator: ";").contains("mapChosen=TRAIL")
        }
        print("[map type] \(name): the stored map type \(restored ? "reset to Trail" : "NOT reset") after the test")
        app.terminate()
        XCTAssertTrue(restored, "the stored map type was not reset to Trail after the test", file: file, line: line)
    }

    /// T3: one line per test, green or red: every touch the watcher saw in the test's launches, how many ended and how many
    /// UIKit cancelled. Then S3's check. P6b: then the guard's check.
    override func tearDownWithError() throws {
        try super.tearDownWithError()
        defer { checkWatcherSeen(); checkNoOutsideHost(); restoreTrailIfTheStoredMapTypeChanged() }
        if retaps > 0 {
            Self.testsWithRetaps += 1
            Self.runRetaps += retaps
        }
        let retapText = "retaps=\(retaps) runRetaps=\(Self.runRetaps)"
        guard launches > 0 else { print("[taps] \(name): no app launched \(retapText)"); return }
        if quietTouches(XCUIApplication()).flatMap({ TouchWatchText.counts($0) }) == nil { countsPartial = true }
        let c: (taps: Int, ended: Int, cancelled: Int)
        if let last = lastCounts {
            c = last
        } else if launches > 1 {
            c = (taps: 0, ended: 0, cancelled: 0)
            countsPartial = true
        } else {
            print("[taps] \(name): unavailable (no watcher counts read) launches=\(launches) \(retapText)")
            return
        }
        print("[taps] \(name): taps=\(priorCounts.taps + c.taps) ended=\(priorCounts.ended + c.ended) " +
              "cancelled=\(priorCounts.cancelled + c.cancelled) \(retapText) launches=\(launches)\(countsPartial ? " partial" : "")")
    }

    static func liveProbe() -> String {
        let app = XCUIApplication()
        guard app.state == .runningForeground || app.state == .runningBackground else {
            return "probe: unavailable (app state \(app.state.rawValue))"
        }
        let probe = app.descendants(matching: .any).matching(identifier: "frame.probe").firstMatch
        guard probe.waitForExistence(timeout: 2) else { return "probe: unavailable" }
        return probe.label
    }
}

/// Prints the run's sum of re-taps when the test bundle finishes (FrameUITestCase.setUp registers it once).
private final class RetapRunSummary: NSObject, XCTestObservation {
    func testBundleDidFinish(_ testBundle: Bundle) {
        print(FrameUITestCase.runSummaryLine())
    }
}
