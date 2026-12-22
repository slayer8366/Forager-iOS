// P3, the offline store (RECORD -390): the real adapter over MapLibre's store in Application Support, against a loopback tile
// server, as P0 (RECORD -392) did. Run only by app.yml's offline-store job, in order: test1 and test2 with the server up (tiles
// delayed 300 ms each), then the job stops the server, then test3; the frame's passes skip this class.
//
// The bases come only from the runner's environment: the job sets TEST_RUNNER_OFFLINE_TEST_BASE and
// TEST_RUNNER_OFFLINE_TEST_DEAD_BASE, which the test runner sees without the prefix and hands to the app. Nothing here names
// them. The app's lines carry ids, counts and states only; each is printed with the prefix "OFFLINE-STORE".
#if DEBUG
import XCTest
import UIKit

final class OfflineStoreUITests: XCTestCase {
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

    override func setUp() {
        continueAfterFailure = true
    }

    private func launch(_ phase: String) -> (XCUIApplication, XCUIElement) {
        let app = XCUIApplication()
        app.launchArguments = ["offline-store-test", "offline-store-phase=\(phase)"]
        let env = ProcessInfo.processInfo.environment
        var launchEnv: [String: String] = [:]
        for key in ["OFFLINE_TEST_BASE", "OFFLINE_TEST_DEAD_BASE"] {
            let value = env[key] ?? ""
            XCTAssertFalse(value.isEmpty, "no \(key) in the test runner's environment")
            launchEnv[key] = value
        }
        app.launchEnvironment = launchEnv
        app.launch()
        XCTAssertTrue(app.wait(for: .runningForeground, timeout: 30), "the app did not come to the front")
        let probe = app.descendants(matching: .any).matching(identifier: "offline.store").firstMatch
        XCTAssertTrue(probe.waitForExistence(timeout: 60), "no offline.store: the harness is not shown")
        return (app, probe)
    }

    private func lines(_ probe: XCUIElement) -> [String] {
        probe.exists ? probe.label.split(separator: ";").map(String.init) : []
    }

    /// Waits until the harness says [word] (or the timeout), then prints every line.
    private func wait(_ probe: XCUIElement, for word: String, _ timeout: TimeInterval, phase: String) -> [String] {
        let deadline = Date().addingTimeInterval(timeout)
        var seen: [String] = []
        while Date() < deadline {
            seen = lines(probe)
            if seen.contains(where: { $0 == word || $0.hasPrefix(word) }) { break }
            Thread.sleep(forTimeInterval: 1)
        }
        return seen
    }

    private func report(_ seen: [String], _ phase: String) {
        for line in seen { print("OFFLINE-STORE \(phase): \(line)") }
        XCTAssertTrue(seen.contains("done"), "the harness did not finish its \(phase) phase")
        XCTAssertFalse(seen.contains { $0.hasPrefix("FAIL") }, "the harness reported a failure")
    }

    private func line(_ seen: [String], _ prefix: String) -> String? { seen.first { $0.hasPrefix(prefix) } }

    /// Server up: A completes with its row; B survives listings made while it downloads; C (on a port nothing listens on)
    /// fails after the 5 s pause limit and leaves no area and no row; every pack's id, read from its text with the hash
    /// checked, is its row's.
    func test1DownloadsInFlightAndHalfDone() {
        let (_, probe) = launch("download")
        let seen = wait(probe, for: "done", 600, phase: "download")
        report(seen, "download")
        let a = line(seen, "download A ") ?? ""
        XCTAssertTrue(a.hasPrefix("download A ok") && a.contains("row=true") && !a.contains("tiles=0 ") && !a.contains("tiles=-1"), "A: \(a)")
        let b = line(seen, "in-flight ") ?? ""
        XCTAssertTrue(b.contains("inflight.seen=true") && b.contains("download B ok") && !b.contains("lists.during=0 "), "B: \(b)")
        let c = line(seen, "half-done C ") ?? ""
        XCTAssertTrue(c.hasPrefix("half-done C failed ioexception=true cause=true") && c.contains("new.left=0") && c.hasSuffix("rows=2"), "C: \(c)")
        let ids = line(seen, "ids after-download ") ?? ""
        XCTAssertTrue(ids.hasSuffix("same=true") && !ids.contains("packs= "), "ids: \(ids)")
    }

    /// The value of [key]=… in a harness line, or nil.
    private func field(_ line: String, _ key: String) -> Int? {
        line.split(separator: " ").first { $0.hasPrefix(key + "=") }.flatMap { Int($0.dropFirst(key.count + 1)) }
    }

    /// What must still be left of D when the app leaves, counted against D's real size read at "D finished" (MapLibre's total
    /// while D downloads grows as it lays out the area, so the total at the leaving can be short of it). 15 still leaves several
    /// seconds of download at about 4 a second (app 50926523503: 29 left at the leaving, D finished 7.2 s after the return).
    private static let dLeftAtLeavingFloor = 15
    /// D's real size is about 94 resources; a final total below this is not D's.
    private static let dRealSizeAtLeast = 50
    /// Tiles in before Home is pressed.
    private static let dTilesInBeforeHome = 5
    /// While away the paused count must stand still: at most this many over the leaving's done, for requests already in flight
    /// (app 50926523503: 0; "away.max=65" at "left D done=65").
    private static let dInFlightAllowance = 8

    /// Server up, D alone on the slow route (1.5 s a tile): D starts; once tiles come in, the app goes to the home screen for 4 s
    /// and comes back; the store was paused once and resumed twice (at the start and on return), D's count stood still while
    /// the app was away, and D completes. The pause is judged only on a run where the leaving and the return both fell inside
    /// D's download with room to spare, each read from the harness's times; every other case fails with its own words, never as
    /// a pause fault:
    /// - no "left D" line, or D done when it was written: "D finished before the app left" (app 50634389809);
    /// - fewer than [dLeftAtLeavingFloor] left at the leaving: "too little of D was left when the app left" (app 50831495785);
    /// - "D finished" before "back D": "D finished while the app was away, before it came back".
    /// On the return MapLibre counts D again from 0 ("D after back done=0 total=1", app 50926523503): the earlier "back D
    /// done=50" after "left D done=84" was that recount read at the return, not D going backwards. So stillness is judged on
    /// the reports made while away only (away.max), not on the count after the return.
    func test2LeavingPausesAndComingBackResumes() {
        let began = Date()
        func at() -> String { String(format: "%.2f s", Date().timeIntervalSince(began)) }
        let (app, probe) = launch("away")
        let started = wait(probe, for: "D started", 120, phase: "away")
        XCTAssertTrue(started.contains { $0.hasPrefix("D started") }, "D never reported progress")
        // Home once tiles are coming in: past the style and its TileJSON (a total above 2; app 50881092699 left at
        // "done=1 total=2") with some tiles in, so the pause stops a download with tiles in flight. Not on a total of 50:
        // app 50926523503 waited 11 s for it, MapLibre's total growing as it lays the area out (the harness now logs each change).
        let deadline = Date().addingTimeInterval(60)
        var now = ""
        while Date() < deadline {
            now = lines(probe).last { $0.hasPrefix("D now ") } ?? ""
            if let d = field(now, "done"), let t = field(now, "total"), t > 2, d >= Self.dTilesInBeforeHome, d < t { break }
            Thread.sleep(forTimeInterval: 0.25)
        }
        guard let nowDone = field(now, "done"), let nowTotal = field(now, "total"), nowTotal > 2,
              nowDone >= Self.dTilesInBeforeHome, nowDone < nowTotal else {
            XCTFail("D was never under way before Home (\(Self.dTilesInBeforeHome) tiles in) in 60 s: \(now.isEmpty ? "no progress line" : now)")
            return
        }
        print("OFFLINE-STORE away (test): under way seen at \(at()) (\(now)); Home asked at \(at())")
        XCUIDevice.shared.press(.home)
        print("OFFLINE-STORE away (test): Home returned at \(at())")
        Thread.sleep(forTimeInterval: 4)
        app.activate()
        XCTAssertTrue(app.wait(for: .runningForeground, timeout: 30), "the app did not come back")
        print("OFFLINE-STORE away (test): back in front at \(at())")
        let seen = wait(probe, for: "done", 600, phase: "away")
        report(seen, "away")
        let finished = line(seen, "D finished ") ?? "no \"D finished\" line"
        let finishedAt = field(finished, "t") ?? Int.max
        guard let left = line(seen, "left D "), let done = field(left, "done"), let total = field(left, "total"), total > 0, done < total,
              (field(left, "t") ?? Int.max) < finishedAt else {
            XCTFail("D finished before the app left: \(line(seen, "left D ") ?? "no \"left\" line while D downloaded"); \(finished); \(line(seen, "D started") ?? "")")
            return
        }
        let size = field(finished, "total") ?? 0
        guard size >= Self.dRealSizeAtLeast, size - done >= Self.dLeftAtLeavingFloor else {
            XCTFail("too little of D was left when the app left: \(size - done) of \(size), at least \(Self.dLeftAtLeavingFloor) needed (\(left); \(finished); \(line(seen, "D started") ?? ""))")
            return
        }
        guard let back = line(seen, "back D "), (field(back, "t") ?? Int.max) < finishedAt else {
            XCTFail("D finished while the app was away, before it came back: \(finished); \(line(seen, "back D ") ?? "no \"back\" line while D downloaded"); \(left)")
            return
        }
        let d = line(seen, "away D ") ?? ""
        XCTAssertTrue(d.hasPrefix("away D ok") && d.contains("pauses=1 resumes=2"), "D: \(d) (the app left at \(left); came back at \(back))")
        if let awayMax = field(back, "away.max") {
            XCTAssertLessThanOrEqual(awayMax, done + Self.dInFlightAllowance,
                                     "D's count went on while the app was away: \(back) (the app left at \(left); allowance \(Self.dInFlightAllowance))")
        }
    }

    /// Server stopped, relaunched: the three areas listed with the ids saved before; one deleted, its pack then its row.
    func test3AfterARelaunchWithTheServerStopped() {
        let (_, probe) = launch("relaunch")
        let seen = wait(probe, for: "done", 180, phase: "relaunch")
        report(seen, "relaunch")
        let listed = line(seen, "relaunch ") ?? ""
        XCTAssertTrue(listed.hasPrefix("relaunch listed=3 ") && listed.hasSuffix("same=true"), "relaunch: \(listed)")
        let ids = line(seen, "ids after-relaunch ") ?? ""
        XCTAssertTrue(ids.hasSuffix("same=true"), "ids: \(ids)")
        let deleted = line(seen, "delete id=") ?? ""
        XCTAssertTrue(deleted.contains(" ok pack.gone=true row.gone=true listed.after=2 "), "delete: \(deleted)")
    }
}
#endif
