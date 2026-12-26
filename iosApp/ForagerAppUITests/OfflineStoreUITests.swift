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
    /// Where it comes from: a guess from one run (app 50926523503, about 4 tiles a second), not from the product.
    private static let dLeftAtLeavingFloor = 15
    /// D's real size is about 94 resources; a final total below this is not D's.
    /// Where it comes from: a guess, well below D's real size (94 in every run so far); not from the product.
    private static let dRealSizeAtLeast = 50
    /// Tiles in before Home is pressed: now the server's arrivals on D's slow route (see the Home wait below).
    /// Where it comes from: a choice after app 50881092699 left at done=1, so that tiles are in flight at the leaving; not from
    /// the product.
    private static let dTilesInBeforeHome = 5
    // The firm evidence (the planner, after app 51902414166): the test server's own count of requests ARRIVED on D's slow route
    // (tools/offline-test-server.py, /slowcount and the file <counts>-slowarrivals, which this test reads: the tripwire keeps
    // networking APIs out of iosApp's sources), read once the leave has settled and again just before the return.
    // - Already issued at the leaving: at most 20 requests (MapLibre's limit, below), of which 8 on the wire (the session's
    //   connections, below) have already arrived; the other 12 wait in the session and arrive only as a connection frees, and
    //   each connection is held 1.5 s a tile (SLOW_TILE_DELAY_S). So the first 8 of them arrive within 1.5 s and the last 4
    //   within 2 x 1.5 = 3.0 s of the leaving: the longest an already-issued request can take to arrive. The first read is
    //   that plus a margin of 0.5 s after Home has landed.
    // - Paused: MapLibre drops its requests (offline_download.cpp:423-428, deactivateDownload), and a dropped request cancels its
    //   session task (platform/darwin/core/http_file_source.mm:58-61, `[task cancel]`), so after the settle nothing new
    //   arrives: 0 between the reads, in every run. Not paused: MapLibre keeps 20 asked for and the session 8 on the wire, so
    //   about 8 arrive every 1.5 s.
    // - Home therefore goes once [dTilesInBeforeHome] tiles have ARRIVED, early in D: D's done moves only at flushes (1, then 65
    //   in every run with "D now"), so "done >= 5" was in fact done=65, with every remaining request already issued, and an
    //   unpaused download would have had nothing left to send once the settle was over (the 0 would then prove nothing).
    /// The settle after Home has landed: 3.0 s for already-issued requests to arrive, plus 0.5 s.
    private static let arrivalSettleSeconds: TimeInterval = 3.5
    /// From the first read to the second, just before the return: about 8 / 1.5 x 3.5 = 19 arrivals if D is not paused.
    private static let arrivalWindowSeconds: TimeInterval = 3.5
    /// Arrivals allowed between the two reads: none (the pause drops its requests).
    private static let arrivalsWhileAwayAtMost = 0
    // While away (app 51902414166: "left D done=65", then two away reports at 75, 4 ms apart, 14 ms after the leaving). The
    // figures are MapLibre's, read at maplibre-native 43e1060 (the commit the FFI pins; MapNetworkAgent.swift), and the pass's:
    // - The count moves only when MapLibre flushes its buffer of downloaded resources to the database: every 64 resources, or
    //   on each response once nothing is left to ask for (platform/default/src/mln/storage/offline_download.cpp:26
    //   kResourcesBatchSize = 64, :548, :430-441). So the jump to 75 was ten results already in, written by one flush as the
    //   app left, not ten requests landing after it; and a flush carries at most a batch: the tail's bound.
    /// The in-flight tail: the first away report over the leaving's done, at most one flush (kResourcesBatchSize).
    private static let dTailAtMost = 64
    /// For the printout beside the tail: MapLibre's requests in flight at once (include/mln/util/constants.hpp:70
    /// DEFAULT_MAXIMUM_CONCURRENT_REQUESTS = 20, read by offline_download.cpp:411-418), and the session's connections to the
    /// loopback host (MapNetworkAgent.swift:58, httpMaximumConnectionsPerHost = 8, MapLibre's own fallback's figure).
    private static let mapLibreRequestsInFlight = 20
    private static let connectionsPerHost = 8

    /// Server up, D alone on the slow route (1.5 s a tile): D starts; once tiles arrive at the server, the app goes to the home
    /// screen for 7 s (the settle and the window) and comes back; the store was paused once and resumed twice (at the start and
    /// on return), no request arrived at the server between the two reads while away, and D completes. The rest of the pause
    /// is judged only on a run where the leaving and the return both fell inside D's download with room to spare, each read
    /// from the harness's times; every other case fails with its own words, never as a pause fault:
    /// - no "left D" line, or D done when it was written: "D finished before the app left" (app 50634389809);
    /// - fewer than [dLeftAtLeavingFloor] left at the leaving: "too little of D was left when the app left" (app 50831495785);
    /// - "D finished" before "back D": "D finished while the app was away, before it came back".
    /// On the return MapLibre counts D again from 0 ("D after back done=0 total=1", app 50926523503): the earlier "back D
    /// done=50" after "left D done=84" was that recount read at the return, not D going backwards. The away reports are kept
    /// for the tail (the first away report over the leaving's done, within one flush) and printed; the stand-still is judged
    /// on the server's arrivals, in every run.
    func test2LeavingPausesAndComingBackResumes() {
        let began = Date()
        func at() -> String { String(format: "%.2f s", Date().timeIntervalSince(began)) }
        let (app, probe) = launch("away")
        let started = wait(probe, for: "D started", 120, phase: "away")
        XCTAssertTrue(started.contains { $0.hasPrefix("D started") }, "D never reported progress")
        // Home once [dTilesInBeforeHome] of D's tiles have arrived at the server (the comment above the settle says why not
        // on D's done), so the pause stops a download with most of D still to ask for.
        guard let arrivalsPath = ProcessInfo.processInfo.environment["OFFLINE_TEST_ARRIVALS"], !arrivalsPath.isEmpty else {
            XCTFail("no OFFLINE_TEST_ARRIVALS in the test runner's environment: the server's arrivals cannot be read")
            return
        }
        func arrivals() -> Int? {
            (try? String(contentsOfFile: arrivalsPath, encoding: .utf8)).flatMap { Int($0.trimmingCharacters(in: .whitespacesAndNewlines)) }
        }
        let deadline = Date().addingTimeInterval(60)
        while Date() < deadline, (arrivals() ?? 0) < Self.dTilesInBeforeHome { Thread.sleep(forTimeInterval: 0.1) }
        guard let atHome = arrivals(), atHome >= Self.dTilesInBeforeHome else {
            XCTFail("D was never under way before Home (\(Self.dTilesInBeforeHome) tiles arrived at the server) in 60 s: arrivals=\(arrivals().map(String.init) ?? "unreadable"); \(lines(probe).last { $0.hasPrefix("D now ") } ?? "no progress line")")
            return
        }
        let now = lines(probe).last { $0.hasPrefix("D now ") } ?? "no progress line"
        print("OFFLINE-STORE away (test): under way seen at \(at()) (arrivals=\(atHome); \(now)); Home asked at \(at())")
        XCUIDevice.shared.press(.home)
        let landed = Date()
        print("OFFLINE-STORE away (test): Home returned at \(at())")
        Thread.sleep(until: landed.addingTimeInterval(Self.arrivalSettleSeconds))
        let first = arrivals()
        let firstAt = at()
        Thread.sleep(until: landed.addingTimeInterval(Self.arrivalSettleSeconds + Self.arrivalWindowSeconds))
        let second = arrivals()
        let secondAt = at()
        print("OFFLINE-STORE away (test): server arrivals \(atHome) at Home, \(first.map(String.init) ?? "unreadable") at \(firstAt) (settled), \(second.map(String.init) ?? "unreadable") at \(secondAt) (before the return)")
        app.activate()
        XCTAssertTrue(app.wait(for: .runningForeground, timeout: 30), "the app did not come back")
        print("OFFLINE-STORE away (test): back in front at \(at())")
        let seen = wait(probe, for: "done", 600, phase: "away")
        report(seen, "away")
        // Judged in every run: no request arrived at the server between the two reads while the app was away.
        let awayReports = line(seen, "back D ") ?? "no \"back D\" line"
        if let first, let second {
            XCTAssertLessThanOrEqual(second - first, Self.arrivalsWhileAwayAtMost,
                                     "requests went on arriving at the server while the app was away: \(first) at \(firstAt), \(second) at \(secondAt), \(second - first) new (\(atHome) at Home; at most \(Self.arrivalsWhileAwayAtMost)); away reports: \(awayReports); \(line(seen, "left D ") ?? "no \"left D\" line")")
        } else {
            XCTFail("the server's arrivals could not be read while the app was away: \(first.map(String.init) ?? "unreadable") at \(firstAt), \(second.map(String.init) ?? "unreadable") at \(secondAt) (\(arrivalsPath))")
        }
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
        guard let reports = field(back, "away.reports"), reports > 0, let awayMin = field(back, "away.min"),
              let awayMax = field(back, "away.max"), let firstMs = field(back, "away.first"), let lastMs = field(back, "away.last"),
              let firstDone = field(back, "away.firstDone"), let lastDone = field(back, "away.lastDone") else {
            print("OFFLINE-STORE away (test): no report from D while the app was away (\(back)); the tail is not judged")
            return
        }
        let tail = firstDone - done
        let span = lastMs - firstMs
        print("OFFLINE-STORE away (test): tail \(tail) (left done=\(done), first away report done=\(firstDone)), at most \(Self.dTailAtMost) " +
              "(one flush); MapLibre's requests in flight at most \(Self.mapLibreRequestsInFlight), connections \(Self.connectionsPerHost); " +
              "away reports \(reports) over \(span) ms, min=\(awayMin) max=\(awayMax) first=\(firstDone) last=\(lastDone)")
        XCTAssertLessThanOrEqual(tail, Self.dTailAtMost,
                                 "D's tail after the leaving was more than one flush: \(tail) over \(done) (\(back); the app left at \(left))")
        // Printed only, not judged (the server's arrivals judge the stand-still): whether the away reports rose.
        print("OFFLINE-STORE away (test): away reports, printed only: \(reports) over \(span) ms, \(firstDone) to \(lastDone) (min \(awayMin), max \(awayMax))")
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
