// The record screen on the frame (dispatch 2026-12-05-record-screen-ios; RECORD -305, -306, -313, -340; report
// docs/audits/2026-12-05-record-screen-ios.md, section 13). Every tap on the app is at screen coordinates (Forager's rule),
// found by J's tags. Location is granted to the app by simctl before the run (app.yml, app-ui); the points are synthetic,
// near 0,0 (RECORD -331). The system's notification prompt at the first Record (RECORD -305 answer 4) is answered by a tap
// at its Allow button's place. Simulator-checked only.
import XCTest
import CoreLocation

final class RecordScreenUITests: FrameUITestCase {
    override func setUp() {
        continueAfterFailure = false
        XCUIDevice.shared.orientation = .portrait
    }

    /// Synthetic points near 0,0, walking north about 25 m apart (0.000225 degree).
    private func place(_ i: Int, east: Double = 0) -> CLLocation { place(Double(i), east: east) }

    private func place(_ i: Double, east: Double = 0) -> CLLocation {
        CLLocation(latitude: 0.0010 + i * 0.000225, longitude: 0.0010 + east)
    }

    private func inject(_ location: CLLocation) {
        XCUIDevice.shared.location = XCUILocation(location: location)
    }

    private func label(_ app: XCUIApplication, _ id: String) -> String { element(app, id).label }

    /// The system's notification prompt, if it comes (it comes once per install): Allow, by a tap at its place.
    private func allowNotificationsIfAsked() {
        let springboard = XCUIApplication(bundleIdentifier: "com.apple.springboard")
        let allow = springboard.alerts.buttons["Allow"]
        guard allow.waitForExistence(timeout: 5) else { return }
        let f = allow.frame
        springboard.coordinate(withNormalizedOffset: CGVector(dx: 0, dy: 0)).withOffset(CGVector(dx: f.midX, dy: f.midY)).tap()
        _ = waitUntil(5) { !allow.exists }
    }

    private func startRecording(_ app: XCUIApplication, file: StaticString = #filePath, line: UInt = #line) {
        tapCentre(app, "record.record")
        allowNotificationsIfAsked()
        XCTAssertTrue(waitUntil(10) { label(app, "record.record") == "Stop recording track" },
                      "Record did not start a recording (label \(label(app, "record.record")))", file: file, line: line)
    }

    private func stopRecording(_ app: XCUIApplication, file: StaticString = #filePath, line: UInt = #line) {
        tapCentre(app, "record.record")
        XCTAssertTrue(element(app, "record.sheet.stop").waitForExistence(timeout: 5), "no Stop sheet", file: file, line: line)
        tapCentre(app, "record.sheet.stop")
        XCTAssertTrue(waitUntil(10) { label(app, "record.record") == "Start recording track" }, "Stop recording did not stop",
                      file: file, line: line)
    }

    /// Keeps [shot] itself in the result bundle under [name]: the image a count was taken from.
    private func keep(_ shot: XCUIScreenshot, _ name: String) {
        let attachment = XCTAttachment(screenshot: shot)
        attachment.name = name
        attachment.lifetime = .keepAlways
        add(attachment)
    }

    /// Pixels of the way back's line ahead around [centre] (the dot, followed at the screen's centre): Android's 0288D1
    /// with room either side, so neither the map's pure blue (no green), the dot's 4A90E2 (red 74), its white ring, nor the
    /// passed grey. A looser rule counted 1800 of the dot's pixels, before Return. [grey]: the line at Return's 8A8A8A as drawn,
    /// at Android's 0.6 opacity over the map: 0.6 of the grey plus 0.4 of the region's commonest colour (the map there).
    private func lineLikePixels(in shot: XCUIScreenshot, around centre: CGPoint, halfSide: CGFloat, grey: Bool = false) -> Int {
        guard let cg = shot.image.cgImage else { return -1 }
        let scale = CGFloat(cg.width) / shot.image.size.width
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
        let x0 = max(0, Int((centre.x - halfSide) * scale)), y0 = max(0, Int((centre.y - halfSide) * scale))
        let x1 = min(w, Int((centre.x + halfSide) * scale)), y1 = min(h, Int((centre.y + halfSide) * scale))
        guard x1 > x0, y1 > y0 else { return 0 }
        var counts: [Int: Int] = [:]
        if grey {
            for y in y0..<y1 { for x in x0..<x1 {
                let o = (y * w + x) * 4
                counts[(Int(data[o]) << 16) | (Int(data[o + 1]) << 8) | Int(data[o + 2]), default: 0] += 1
            } }
        }
        let map = counts.max(by: { $0.value < $1.value })?.key ?? 0
        func over(_ shift: Int) -> Int { Int((0.6 * 138.0 + 0.4 * Double((map >> shift) & 0xFF)).rounded()) }
        let er = over(16), eg = over(8), eb = over(0)
        var count = 0
        for y in y0..<y1 {
            for x in x0..<x1 {
                let o = (y * w + x) * 4
                let r = Int(data[o]), g = Int(data[o + 1]), b = Int(data[o + 2])
                if grey {
                    if abs(r - er) <= 14 && abs(g - eg) <= 14 && abs(b - eb) <= 14 { count += 1 }
                } else if r <= 40 && g >= 100 && g <= 175 && b >= 175 && b <= 240 { count += 1 }
            }
        }
        return count
    }

    /// Record, then Stop: the sheet; Keep recording keeps it; Stop recording stops it. Return is dimmed and does nothing before.
    func testRecordStartsAndTheStopSheetStopsOrKeeps() {
        inject(place(0))
        let app = launchFrame()
        XCTAssertTrue(element(app, "record.record").waitForExistence(timeout: 30), "no Record in the cluster")
        XCTAssertEqual(label(app, "record.record"), "Start recording track")
        XCTAssertEqual(label(app, "record.return"), "Return to vehicle — start recording first")
        tapCentre(app, "record.return")
        XCTAssertFalse(element(app, "record.nav.card").waitForExistence(timeout: 2), "Return started something before a recording")

        startRecording(app)
        keepScreenshot("record-recording-light")
        tapCentre(app, "record.record")
        XCTAssertTrue(element(app, "record.sheet.keep").waitForExistence(timeout: 5), "a tap on Stop raised no sheet")
        // While the sheet is up the frame hides everything under it from accessibility (the frame's review S3), so the
        // recording is read again once the sheet has closed.
        keepScreenshot("record-stop-sheet-light")
        tapCentre(app, "record.sheet.keep")
        XCTAssertTrue(waitUntil(5) { !element(app, "record.sheet.keep").exists }, "Keep recording did not close the sheet")
        XCTAssertEqual(label(app, "record.record"), "Stop recording track", "Keep recording stopped the recording")
        stopRecording(app)
    }

    /// During a return, the lit Return and the display's X each ask "Exit navigation?"; Exit ends navigation, not the recording.
    func testDuringAReturnTheLitReturnAndTheXAskBeforeExiting() {
        inject(place(0))
        let app = launchFrame()
        XCTAssertTrue(element(app, "record.record").waitForExistence(timeout: 30))
        startRecording(app)
        XCTAssertFalse(element(app, "frame.topCard").exists, "a card box in the strip while nothing navigates")
        tapCentre(app, "record.return")
        XCTAssertTrue(element(app, "record.nav.card").waitForExistence(timeout: 5), "Return showed no navigation display")
        XCTAssertTrue(element(app, "frame.topCard").exists, "the card is not in the strip's card slot")
        XCTAssertTrue(waitUntil(5) { label(app, "record.return") == "Stop navigating" }, "Return is not the X while returning")

        tapCentre(app, "record.return")
        XCTAssertTrue(element(app, "record.exit.title").waitForExistence(timeout: 5), "the lit Return did not ask")
        XCTAssertEqual(label(app, "record.exit.title"), "Exit navigation?")
        tapCentre(app, "record.exit.keep")
        XCTAssertTrue(waitUntil(5) { !element(app, "record.exit.title").exists }, "Keep navigating did not close the prompt")
        XCTAssertTrue(element(app, "record.nav.card").exists, "Keep navigating ended navigation")

        tapCentre(app, "record.nav.exit")
        XCTAssertTrue(element(app, "record.exit.title").waitForExistence(timeout: 5), "the display's X did not ask")
        keepScreenshot("record-exit-prompt-light")
        tapCentre(app, "record.exit.confirm")
        XCTAssertTrue(waitUntil(5) { !element(app, "record.nav.card").exists }, "Exit did not end navigation")
        XCTAssertTrue(waitUntil(5) { !element(app, "frame.topCard").exists }, "the strip keeps a card box after navigation ended")
        XCTAssertEqual(label(app, "record.record"), "Stop recording track", "Exit ended the recording")
        stopRecording(app)
    }

    /// RECORD -348: during a return the evening lines leave the strip and stand in the navigation card, stacked, as Android's
    /// card shows them, from step 2's one model: the card's Back by piece is the strip's line's, and still after Back by changes.
    func testTheEveningLinesMoveIntoTheCardDuringAReturn() {
        inject(place(0))
        let app = launchFrame()
        XCTAssertTrue(element(app, "record.record").waitForExistence(timeout: 30))
        startRecording(app)
        // Away from the start before any Return: a Return within 15 m of the start ends Back by at the watch's next 15 s
        // tick (the shared rule, BackByWatch.kt:216-219, 245-261, as Android's), which took the Back by line away in app
        // run 48743786288 whenever a tick fell inside a return.
        inject(place(2))
        RunLoop.current.run(until: Date().addingTimeInterval(2))

        func setBackBy(_ tag: String) {
            tapCentre(app, "frame.strip.quickSettings")
            XCTAssertTrue(element(app, "frame.quickSettings.panel").waitForExistence(timeout: 5), "no panel")
            tapCentre(app, tag)
            XCTAssertTrue(element(app, "step2.qs.backBy.set").waitForExistence(timeout: 5), "Back by not set")
            let window = app.windows.firstMatch.frame
            tap(app, at: CGPoint(x: window.midX - 60, y: window.midY + 40))
            XCTAssertTrue(waitUntil(5) { !element(app, "frame.quickSettings.panel").exists }, "the panel did not close")
        }
        /// The strip's Back by line's first piece ("Back by 7:30 PM"), as the card stacks it.
        func stripBackBy() -> String {
            let line = element(app, "step2.line.backBy")
            XCTAssertTrue(line.waitForExistence(timeout: 5), "no Back by line in the strip")
            return String(line.label.components(separatedBy: " · ")[0]).trimmingCharacters(in: .whitespaces)
        }
        func cardBackBy() -> String {
            let pieces = app.staticTexts.matching(NSPredicate(format: "label BEGINSWITH 'Back by'"))
            _ = waitUntil(5) { pieces.count > 0 }
            return pieces.count > 0 ? pieces.element(boundBy: 0).label : "(none)"
        }
        func returnAndCompare(_ strip: String, _ shot: String?) {
            tapCentre(app, "record.return")
            XCTAssertTrue(element(app, "record.nav.card").waitForExistence(timeout: 5), "no navigation card")
            // Kept before the check: in run 48509184545 the second return found no evening lines, and no screenshot showed why.
            keepScreenshot("record-card-evening-check-\(strip)")
            XCTAssertTrue(element(app, "step2.card.evening").waitForExistence(timeout: 5), "no evening lines in the card (strip: \(strip); message: \(element(app, "frame.message.text").exists ? element(app, "frame.message.text").label : "none"); sheet up: \(probe(app)["sheetTop"] ?? "?"))")
            XCTAssertTrue(waitUntil(5) { !element(app, "step2.line.backBy").exists }, "the strip kept its Back by line during the return")
            XCTAssertEqual(cardBackBy(), strip, "the card's Back by is not the strip's")
            if let shot = shot { keepScreenshot(shot) }
            tapCentre(app, "record.nav.exit")
            XCTAssertTrue(element(app, "record.exit.confirm").waitForExistence(timeout: 5))
            tapCentre(app, "record.exit.confirm")
            XCTAssertTrue(waitUntil(5) { !element(app, "record.nav.card").exists }, "Exit did not end navigation")
        }

        setBackBy("step2.qs.backBy.1h")
        let first = stripBackBy()
        returnAndCompare(first, "record-card-evening-light")
        XCTAssertEqual(stripBackBy(), first, "the Back by line did not come back to the strip unchanged")

        // A change: +1 h again a minute later (the strip shows Back by only in its last hour, so +2 h would not show there).
        RunLoop.current.run(until: Date().addingTimeInterval(61))
        setBackBy("step2.qs.backBy.1h")
        let second = stripBackBy()
        XCTAssertNotEqual(second, first, "a minute later, +1 h did not change Back by's time")
        returnAndCompare(second, nil)
        stopRecording(app)
    }

    /// Landscape (the planner): the pill sideways in the L; Record starts a recording there, and Stop asks and stops.
    func testRecordStartsAndStopsInLandscape() {
        inject(place(0))
        let app = launchFrame()
        XCUIDevice.shared.orientation = .landscapeLeft
        defer { XCUIDevice.shared.orientation = .portrait }
        XCTAssertTrue(waitUntil(10) { app.windows.firstMatch.frame.width > app.windows.firstMatch.frame.height }, "not in landscape")
        XCTAssertTrue(element(app, "record.record").waitForExistence(timeout: 30), "no Record in the landscape L")
        RunLoop.current.run(until: Date().addingTimeInterval(1))
        startRecording(app)
        keepScreenshot("record-landscape-recording-light")
        stopRecording(app)
    }

    /// Landscape (RECORD -371): the navigation card at the foot of the strip's column, without and with the evening lines
    /// (Back by +1 h, set in portrait through step 2's panel). Screenshots for the hand-back; the card's presence is the check.
    func testTheNavigationCardInLandscape() {
        inject(place(0))
        let app = launchFrame()
        defer { XCUIDevice.shared.orientation = .portrait }
        XCTAssertTrue(element(app, "record.record").waitForExistence(timeout: 30))
        startRecording(app)
        // Away from the start before any Return: a Return within 15 m of the start ends Back by at the watch's next 15 s
        // tick (the shared rule, BackByWatch.kt:216-219, 245-261, as Android's), which took the Back by line away in app
        // run 48743786288 whenever a tick fell inside a return.
        inject(place(2))
        RunLoop.current.run(until: Date().addingTimeInterval(2))
        func turn(_ o: UIDeviceOrientation) {
            XCUIDevice.shared.orientation = o
            XCTAssertTrue(waitUntil(10) {
                let f = app.windows.firstMatch.frame
                return o == .portrait ? f.height > f.width : f.width > f.height
            }, "did not turn")
            RunLoop.current.run(until: Date().addingTimeInterval(1.5))
        }
        func returnAndShoot(_ shot: String, evening: Bool) {
            tapCentre(app, "record.return")
            XCTAssertTrue(element(app, "record.nav.card").waitForExistence(timeout: 5), "no navigation card in landscape")
            if evening { XCTAssertTrue(element(app, "step2.card.evening").waitForExistence(timeout: 5), "no evening lines in the card") }
            RunLoop.current.run(until: Date().addingTimeInterval(1))
            keepScreenshot(shot)
            tapCentre(app, "record.nav.exit")
            XCTAssertTrue(element(app, "record.exit.confirm").waitForExistence(timeout: 5))
            tapCentre(app, "record.exit.confirm")
            XCTAssertTrue(waitUntil(5) { !element(app, "record.nav.card").exists }, "Exit did not end navigation")
        }
        turn(.landscapeLeft)
        returnAndShoot("record-card-landscape-light", evening: false)
        turn(.portrait)
        tapCentre(app, "frame.strip.quickSettings")
        XCTAssertTrue(element(app, "frame.quickSettings.panel").waitForExistence(timeout: 5), "no panel")
        tapCentre(app, "step2.qs.backBy.1h")
        XCTAssertTrue(element(app, "step2.qs.backBy.set").waitForExistence(timeout: 5), "Back by not set")
        let window = app.windows.firstMatch.frame
        tap(app, at: CGPoint(x: window.midX - 60, y: window.midY + 40))
        XCTAssertTrue(waitUntil(5) { !element(app, "frame.quickSettings.panel").exists }, "the panel did not close")
        turn(.landscapeLeft)
        returnAndShoot("record-card-evening-landscape-light", evening: true)
        turn(.portrait)
        stopRecording(app)
    }

    /// A short walk out and Return: the way back's line drawn in its colour, the dot, and the distance by trail.
    func testTheWayBackLineAndTheDistanceAreDrawn() {
        inject(place(0))
        let app = launchFrame()
        XCTAssertTrue(element(app, "record.record").waitForExistence(timeout: 30))
        startRecording(app)
        // Five more points, 6 s apart (the recording keeps a point at most every 5 s), then past the 30 s write.
        for i in 1...5 {
            RunLoop.current.run(until: Date().addingTimeInterval(6))
            inject(place(i))
        }
        RunLoop.current.run(until: Date().addingTimeInterval(32))
        let window = app.windows.firstMatch.frame
        let centre = CGPoint(x: window.midX, y: window.midY)
        let walkOut = XCUIScreen.main.screenshot()
        let before = lineLikePixels(in: walkOut, around: centre, halfSide: 120)
        let greyBefore = lineLikePixels(in: walkOut, around: centre, halfSide: 120, grey: true)
        keepScreenshot("record-walk-out-light")
        tapCentre(app, "record.return")
        XCTAssertTrue(element(app, "record.nav.card").waitForExistence(timeout: 5))
        inject(place(5, east: 0.00002))
        XCTAssertTrue(waitUntil(30) { label(app, "record.nav.distance").hasSuffix("by trail") },
                      "no distance by trail on the display (\(label(app, "record.nav.distance")); status \(label(app, "record.nav.status")))")
        RunLoop.current.run(until: Date().addingTimeInterval(1.5))
        // The image counted is the image kept (run 48784050861 kept one with the grey and counted another, a moment later).
        let shot = XCUIScreen.main.screenshot()
        keep(shot, "record-way-back-light")
        let line = lineLikePixels(in: shot, around: centre, halfSide: 120)
        // At Return the whole line ahead lies over the line at Return, so its grey shows only once some of the way back is
        // walked and a route from a newer written point has moved the line ahead off it (run 48670452277 counted 0 at Return).
        let atReturnProbe = label(app, "record.probe")
        func status() -> String { element(app, "record.nav.status").exists ? label(app, "record.nav.status") : "(none)" }
        // The way back's probe (WayBackProbe): the points each line was given, current (the route not withheld), the route's
        // version, atReturnPresent (the map style holds the line at Return's layer under its current id) and uncoveredDp (how
        // much of the line at Return lies clear of the line ahead and its casing, at the map's scale).
        func probe() -> [String: Int] {
            var fields: [String: Int] = [:]
            for pair in label(app, "record.probe").split(separator: ";") {
                let kv = pair.split(separator: "=")
                if kv.count == 2, let v = Int(kv[1]) { fields[String(kv[0])] = v }
            }
            return fields
        }
        // Walked back at a walking pace, 5 m every 2 s (a jump of 50 m at once is a hop the shared route withholds, run
        // 48685127875), from place 5 to place 1.6: 85 m, 17 steps, still 40 m from the start (arrival is within 15 m,
        // ARRIVAL_MIN_RADIUS_METERS, with no accuracy given), and the line at Return's top (about place 4) within 60 m, inside
        // the counted square. The line ahead runs from the newest written point, which lags the walker: a point is kept at most
        // every 5 s and 5 m, written every 30 s (FLUSH_INTERVAL_MILLIS), read every 15 s (TRACK_POLL_MILLIS) and routed every 5 s
        // (ROUTE_TICK_MILLIS). Run 49023186694 attempt 2 stopped at place 3 and sampled while the newest written point was
        // still about place 4: once current, the route lay over the whole line at Return. Here the walker then stands still,
        // so the newest kept point is within about 15 m of place 1.6 and, within one write, one read and one route (50 s),
        // the route starts south of place 2.3 and joins the walked track there (10 m self-join): the line at Return north of
        // it is clear.
        for step in 1...17 {
            inject(place(5.0 - Double(step) * 0.2, east: 0.00002))
            RunLoop.current.run(until: Date().addingTimeInterval(2))
        }
        // The grey can be counted only where no line ahead lies over it: the gate is the probe's own reading, a current route
        // leaving at least 10 dp of the line at Return clear (about 30 rows of its 15 grey pixels in the 3x image), within
        // 60 s of standing still. Presence is not in the gate: it is asserted in every image below.
        let clearDp = 10
        XCTAssertTrue(waitUntil(60) { let p = probe(); return p["current"] == 1 && (p["uncoveredDp"] ?? -1) >= clearDp },
                      "no current route left the line at Return clear after walking back (at Return \(atReturnProbe), now \(label(app, "record.probe")); status \(status()))")
        RunLoop.current.run(until: Date().addingTimeInterval(1.5))
        // The line at Return sampled over time (the second review's F4): four images 3.5 s apart, across at least two 5 s route
        // updates, each kept. In each, the probe is read just before and just after the image:
        // - presence: atReturnPresent is 1 in both reads, always;
        // - the grey: counted above 50 only when both reads give the same route version and both leave at least 10 dp clear.
        //   Otherwise (a route update during the image, or a line ahead lying over the line at Return again) the image is
        //   not counted, and the line says why.
        var samples: [Int] = []
        var greyAsserted = 0
        for i in 0..<4 {
            if i > 0 { RunLoop.current.run(until: Date().addingTimeInterval(3.5)) }
            let before = probe()
            let image = XCUIScreen.main.screenshot()
            let after = probe()
            keep(image, i == 0 ? "record-way-back-walked-light" : "record-way-back-walked-\(i)-light")
            let grey = lineLikePixels(in: image, around: centre, halfSide: 120, grey: true)
            samples.append(grey)
            func fields(_ p: [String: Int]) -> String {
                ["current", "version", "ahead", "atReturn", "atReturnPresent", "uncoveredDp"].map { (name: String) -> String in
                    if let value = p[name] { return "\(name)=\(value)" } else { return "\(name)=?" }
                }.joined(separator: " ")
            }
            let sameRoute = before["version"] != nil && before["version"] == after["version"]
            let clear = (before["uncoveredDp"] ?? -1) >= clearDp && (after["uncoveredDp"] ?? -1) >= clearDp
            let counted = sameRoute && clear
            let why = counted ? "grey counted" : (!sameRoute ? "grey not counted: the route changed during the image" : "grey not counted: less than \(clearDp) dp of the line at Return clear of the line ahead")
            print("RECORD-SCREEN image \(i): before [\(fields(before))] after [\(fields(after))] grey=\(grey); \(why)")
            XCTAssertEqual(before["atReturnPresent"], 1, "the line at Return's layer not in the style before image \(i) (\(fields(before)))")
            XCTAssertEqual(after["atReturnPresent"], 1, "the line at Return's layer not in the style after image \(i) (\(fields(after)))")
            if counted {
                greyAsserted += 1
                XCTAssertGreaterThan(grey, 50, "the line at Return missing in image \(i) of \(samples), \(fields(before))")
            }
        }
        let passed = samples[0]
        print("RECORD-SCREEN grey over time after walking back: \(samples), counted in \(greyAsserted) of 4")
        let points = label(app, "record.probe")
        // Printed on a pass too (the review): the runner's label is app.yml's, handed in as TEST_RUNNER_FORAGER_RUNNER_IMAGE.
        let runner = ProcessInfo.processInfo.environment["FORAGER_RUNNER_IMAGE"] ?? "runner not named"
        print("RECORD-SCREEN pixels on \(runner) (\(UIDevice.current.systemName) \(UIDevice.current.systemVersion)): ahead blue \(line) (before Return \(before)), at-Return grey \(passed) in image 0 (before Return \(greyBefore)); layers given \(points); status after walking back \(status())")
        // Strict on any runner (the line drew on macos-15 and never on macos-26, cause unproven, report 13.2): both lines'
        // colours above a floor, neither there before Return.
        XCTAssertLessThan(before, 20, "line-like pixels before Return: the check cannot tell the line apart (\(before))")
        XCTAssertLessThan(greyBefore, 20, "grey pixels before Return: the check cannot tell the passed line apart (\(greyBefore))")
        XCTAssertGreaterThan(line, 100, "the line ahead is not drawn (\(line) pixels of its blue; layers given \(points))")
        // The grey counted in at least one image (each counted image needs its grey above): an image is left uncounted only
        // for the reasons printed with it, and a run that counted none has not shown the grey at all.
        XCTAssertGreaterThanOrEqual(greyAsserted, 1, "the grey counted in no image of \(samples) (layers given \(points)): see the RECORD-SCREEN image lines")
        // On to the start at the same pace, for the arrival ring's screenshot (Android's RouteHomeLayers.kt:222). Not a
        // gate: whether the shared watch calls it arrival on this walk is the watch's, tested in Kotlin.
        // "Arrived" is held for 10 s and then the card closes by itself, as on Android (ARRIVAL_HOLD_MILLIS,
        // TrackRecordingConstants.kt:23). Run 48946725841 walked on after an unseen arrival; run 49172315801 saw it up to
        // about 4.5 s after the hold began (a 2 s step, then a slow read), then spent 3 s on a pause, the screenshot and the
        // sundown read and 3.5 s on the X's lookups, and found the X gone. So the card is read during each step, not after
        // it, by one accessibility snapshot of the app, which gives at once the distance ("Arrived"), the X's frame, whether
        // the strip shows the sundown line, and the record probe's heldAtMs; on "Arrived" the screenshot follows at once
        // (0.3 s for the ring to render), then the tap at the X's frame from that same snapshot, with no lookup between.
        struct ArrivalRead {
            var distance: String?
            var exit: CGRect?
            var sundownInStrip = false
            var heldAt: Int?
            var holdMs: Int?
        }
        func arrivalRead() -> ArrivalRead? {
            guard let root = try? app.snapshot() else { return nil }
            var read = ArrivalRead()
            var stack: [XCUIElementSnapshot] = [root]
            while let node = stack.popLast() {
                switch node.identifier {
                case "record.nav.distance": read.distance = node.label
                case "record.nav.exit": read.exit = node.frame
                case "step2.line.sundown": read.sundownInStrip = true
                case "record.probe":
                    for pair in node.label.split(separator: ";") {
                        if pair.hasPrefix("heldAtMs=") { read.heldAt = Int(pair.dropFirst("heldAtMs=".count)) }
                        if pair.hasPrefix("holdMs=") { read.holdMs = Int(pair.dropFirst("holdMs=".count)) }
                    }
                default: break
                }
                stack.append(contentsOf: node.children)
            }
            return read
        }
        var seen: ArrivalRead?
        // "Arrived" counts only with the hold's stamp in the same snapshot (ArrivedExit.seen; app 51421696812 read "Arrived"
        // 0.2 s after the arriving fix with heldAtMs -1, the stamp still on its way to the probe). A snapshot without it is
        // said once and the same wait goes on polling.
        var readBeforeStamp = false
        func arrivedNow() -> Bool {
            guard let read = arrivalRead() else { return false }
            guard ArrivedExit.seen(distance: read.distance, heldAt: read.heldAt) else {
                if read.distance == "Arrived" && !readBeforeStamp {
                    readBeforeStamp = true
                    print("RECORD-SCREEN Arrived read before its stamp (heldAtMs \(read.heldAt.map { String($0) } ?? "none")) at \(FrameUITestCase.uptimeMillis()); polling on")
                }
                return false
            }
            seen = read
            return true
        }
        var seenStep: String? = arrivedNow() ? "0 (before walking)" : nil
        if seenStep == nil {
            for step in 1...8 {
                inject(place(1.6 - Double(step) * 0.2, east: 0.00002))
                if waitUntil(2, arrivedNow) {
                    seenStep = "\(step)"
                    break
                }
            }
        }
        if seenStep == nil, waitUntil(20, arrivedNow) {
            seenStep = "after the walk"
        }
        print("RECORD-SCREEN arrival on the walk back: \(seen != nil ? "Arrived" : "not reached")")
        if let seenStep, let read = seen {
            RunLoop.current.run(until: Date().addingTimeInterval(0.3))
            keepScreenshot("record-arrived-light")
            // Android's strip gives the evening lines to the card while "Arrived" is held too (isNavigating counts the hold,
            // AvailabilityScreen.kt:248; CompactMapTopStrip.kt:147-148): once, in the card (run 48701921610 showed it twice).
            // Read in the snapshot that saw "Arrived".
            XCTAssertFalse(read.sundownInStrip, "the sundown line is in the strip as well as the card while Arrived is held")
            guard let exitFrame = read.exit else {
                XCTFail("no record.nav.exit in the snapshot that read Arrived")
                return
            }
            let exitPoint = CGPoint(x: exitFrame.midX, y: exitFrame.midY)
            print("RECORD-SCREEN arrival seen at step \(seenStep); the X at \(Int(exitPoint.x)),\(Int(exitPoint.y)) from that snapshot")
            // The card is looked at first, straight after the synthesised tap and before the tap check's probe read (app
            // 50727466031 first looked 9.4 s after the ask, past the hold's end); the tap check's own touches text gives the
            // down, so no second probe read. A re-tap after a UIKit cancel looks again after its own tap.
            func lookAtCard() -> CardLook {
                let start = FrameUITestCase.uptimeMillis()
                let gone = !element(app, "record.nav.card").exists
                return CardLook(start: start, end: FrameUITestCase.uptimeMillis(), gone: gone)
            }
            var looks: [CardLook] = []
            var outcome = TapOutcome.unseen
            tapChecked(at: exitPoint, tapOnce: {
                point(app, exitPoint.x, exitPoint.y).tap()
                looks = [lookAtCard()]
            }, check: { since in
                outcome = checkTap(app, at: exitPoint, since: since)
                return outcome
            }, file: #filePath, line: #line)
            let askedAt = lastTapRequestedAt
            assertTheXEndsArrivedInsideTheHold(app, heldAt: read.heldAt, holdMs: read.holdMs, askedAt: askedAt, outcome: outcome, looks: looks)
        } else {
            tapCentre(app, "record.nav.exit")
            XCTAssertTrue(element(app, "record.exit.confirm").waitForExistence(timeout: 5))
            tapCentre(app, "record.exit.confirm")
        }
        stopRecording(app)
    }

    /// The Exit tap inside "Arrived"'s hold, and the X ending it (app runs 49172315801 and 50727466031). All on the runner's
    /// system uptime, the clock of the watcher's downs and of the record probe's heldAtMs: the hold's start ([heldAt]) and the
    /// length the app runs with ([holdMs], ARRIVAL_HOLD_MILLIS, 10 s as Android's); the tap's ask ([askedAt]) and its own down
    /// (the tap check's [outcome], the watcher's entry for the first touch at the point after the ask); [looks], the card
    /// looked at straight after the tap. Further looks follow every 0.1 s until the card is gone or the cutoff (the hold's
    /// end less 1 s) is past. The times are printed first, then: the margin (the hold's end less the down) at least 3000 ms;
    /// and ArrivedExit's verdict: gone before the cutoff, or "could not look before the hold's end" when the first look
    /// ended after it, or "the X did not end Arrived at once" when every look before it saw the card. Only reads.
    private func assertTheXEndsArrivedInsideTheHold(_ app: XCUIApplication, heldAt: Int?, holdMs: Int?, askedAt: Int,
                                                    outcome: TapOutcome, looks firstLooks: [CardLook]) {
        var down: Int?
        switch outcome {
        case .lifted(let t), .cancelled(let t), .open(let t): down = TouchWatchText.downMillis(t)
        case .unseen: down = nil
        }
        // The looks and the times are printed before anything can fail, so a red still shows whether the card went. With no
        // stamp there is no cutoff: the looks then go on to 5 s after the ask, as before the stamp existed.
        var looks = firstLooks
        let stamped = (heldAt ?? -1) >= 0 && holdMs != nil
        let cutoff = stamped ? ArrivedExit.cutoff(heldAt: heldAt!, holdMs: holdMs!) : askedAt + 5_000
        if let last = looks.last, !last.gone {
            while FrameUITestCase.uptimeMillis() < cutoff {
                let start = FrameUITestCase.uptimeMillis()
                let gone = !element(app, "record.nav.card").exists
                looks.append(CardLook(start: start, end: FrameUITestCase.uptimeMillis(), gone: gone))
                if gone { break }
                RunLoop.current.run(until: Date().addingTimeInterval(0.1))
            }
        }
        let marginText = stamped && down != nil ? "\(heldAt! + holdMs! - down!) ms" : "not measurable"
        print("RECORD-SCREEN the X: \(ArrivedExit.timeline(askedAt: askedAt, down: down, looks: looks, heldAt: heldAt, holdMs: holdMs)); margin \(marginText)")
        guard let h = heldAt, h >= 0, let hold = holdMs, let d = down else {
            XCTFail("the Exit tap's margin cannot be measured: heldAtMs \(heldAt.map { String($0) } ?? "none"), holdMs \(holdMs.map { String($0) } ?? "none"), tap down \(down.map { String($0) } ?? "none")")
            return
        }
        let margin = h + hold - d
        XCTAssertGreaterThanOrEqual(margin, 3_000, "the Exit tap came \(margin) ms before the hold's end (started \(h), tap down \(d)): less than 3000")
        switch ArrivedExit.verdict(askedAt: askedAt, down: d, looks: looks, heldAt: h, holdMs: hold) {
        case .ended(let goneAt):
            print("RECORD-SCREEN the X: card gone at \(goneAt) (+\(goneAt - askedAt) ms after the ask), before the cutoff")
        case .couldNotLook(let message), .didNotEnd(let message):
            XCTFail(message)
        }
    }

    /// Step 6 piece (a1): the recording's Start and End waypoints, as Android's (Forager pre-main 88cea1aa5,
    /// `TrackRecordingAutoWaypoints.kt:66-115`). Recorded with injected places; read through the waypoint probe beside the
    /// pill (test mode only), one label read whole each time, so every field compared comes from one snapshot, and the label
    /// read only when the element exists in that same poll (the Arrived test's lessons, RECORD -383 to -385). Start: made at
    /// the first gated fix, named "Start · <Mon d, yyyy>, <time>", the track row pointing at it (read back from the
    /// database by the screen's poll), and the way back worked out to it. End: made at the Stop, named "End · …", on the
    /// same track.
    func testTheStartAndEndWaypointsAreMadeAndTheWayBackGoesToTheStart() {
        inject(place(0))
        let app = launchFrame()
        XCTAssertTrue(element(app, "record.record").waitForExistence(timeout: 30))
        func probe() -> [String: String]? {
            let e = element(app, "record.waypoints")
            guard e.exists else { return nil }
            var fields: [String: String] = [:]
            for pair in e.label.split(separator: ";") {
                let kv = pair.split(separator: "=", maxSplits: 1)
                if kv.count == 2 { fields[String(kv[0])] = String(kv[1]) }
            }
            return fields.isEmpty ? nil : fields
        }
        // "<id>|<name>|<track>"
        func parts(_ value: String?) -> [String]? {
            guard let value, value != "none" else { return nil }
            let p = value.split(separator: "|", omittingEmptySubsequences: false).map(String.init)
            return p.count == 3 ? p : nil
        }
        let time = #"(\d{1,2}:\d{2} (AM|PM)|\d{2}:\d{2})"#
        let startName = try! NSRegularExpression(pattern: "^Start \u{00B7} [A-Z][a-z]{2} \\d{1,2}, \\d{4}, \(time)$")
        let endName = try! NSRegularExpression(pattern: "^End \u{00B7} [A-Z][a-z]{2} \\d{1,2}, \\d{4}, \(time)$")
        func matches(_ re: NSRegularExpression, _ s: String) -> Bool {
            re.firstMatch(in: s, range: NSRange(s.startIndex..., in: s)) != nil
        }
        startRecording(app)
        // A walk north, 6 s apart (a point kept at most every 5 s), then past the 30 s write and a 15 s poll.
        for i in 1...4 {
            RunLoop.current.run(until: Date().addingTimeInterval(6))
            inject(place(i))
        }
        var startSeen: [String]?
        XCTAssertTrue(waitUntil(20) { startSeen = parts(probe()?["start"]); return startSeen != nil },
                      "no Start after the walk's gated fixes (probe \(probe() ?? [:]))")
        guard let start = startSeen else { return }
        print("RECORD-SCREEN the Start: \(start)")
        XCTAssertTrue(matches(startName, start[1]), "the Start's name is not Android's form: \(start[1])")
        RunLoop.current.run(until: Date().addingTimeInterval(32))
        var seen: [String: String] = [:]
        XCTAssertTrue(waitUntil(30) { seen = probe() ?? [:]; return seen["pointer"] == start[0] },
                      "the track row does not point at the Start (probe \(seen))")
        tapCentre(app, "record.return")
        XCTAssertTrue(element(app, "record.nav.card").waitForExistence(timeout: 5))
        inject(place(4, east: 0.00002))
        XCTAssertTrue(waitUntil(30) { seen = probe() ?? [:]; return seen["wayBackOrigin"] == start[0] },
                      "the way back was not worked out to the Start (probe \(seen))")
        print("RECORD-SCREEN the way back's origin: \(seen["wayBackOrigin"] ?? "none")")
        tapCentre(app, "record.nav.exit")
        XCTAssertTrue(element(app, "record.exit.confirm").waitForExistence(timeout: 5))
        tapCentre(app, "record.exit.confirm")
        XCTAssertTrue(waitUntil(5) { !element(app, "record.nav.card").exists }, "Exit did not end navigation")
        stopRecording(app)
        var endSeen: [String]?
        XCTAssertTrue(waitUntil(10) { seen = probe() ?? [:]; endSeen = parts(seen["end"]); return endSeen != nil },
                      "no End after the Stop (probe \(seen))")
        guard let end = endSeen else { return }
        print("RECORD-SCREEN the End: \(end)")
        XCTAssertTrue(matches(endName, end[1]), "the End's name is not Android's form: \(end[1])")
        XCTAssertEqual(end[2], start[2], "the End is not on the Start's track")
        XCTAssertNotEqual(end[0], start[0])
        XCTAssertEqual(parts(seen["start"])?[0], start[0], "a second Start was made (probe \(seen))")
    }

    /// W5: Forager closed during a recording; at the next launch the bar says so (RECORD -306, -313).
    func testW5AfterForagerIsClosedDuringARecording() {
        inject(place(0))
        var app = launchFrame()
        XCTAssertTrue(element(app, "record.record").waitForExistence(timeout: 30))
        startRecording(app)
        app.terminate()
        app = launchFrame()
        let w5 = "Recording stopped when Forager was closed. Your track up to then is in Journal."
        XCTAssertTrue(waitUntil(20) { element(app, "frame.message.text").exists && label(app, "frame.message.text") == w5 },
                      "no W5 after the closed recording (bar: \(label(app, "frame.message.text")))")
        keepScreenshot("record-w5-light")
        XCTAssertEqual(label(app, "record.record"), "Start recording track", "a recording started by itself at launch")
        tapCentre(app, "frame.message.dismiss")
    }

    /// Run alone, after app.yml sets the simulator dark; skipped in the light run.
    func testRecordScreenshotsInDark() {
        inject(place(0))
        let app = launchFrame()
        XCTAssertTrue(element(app, "record.record").waitForExistence(timeout: 30))
        startRecording(app)
        keepScreenshot("record-recording-dark")
        XCUIDevice.shared.orientation = .landscapeLeft
        _ = waitUntil(10) { app.windows.firstMatch.frame.width > app.windows.firstMatch.frame.height }
        RunLoop.current.run(until: Date().addingTimeInterval(1.5))
        keepScreenshot("record-recording-landscape-dark")
        tapCentre(app, "record.return")
        XCTAssertTrue(element(app, "record.nav.card").waitForExistence(timeout: 5))
        keepScreenshot("record-card-landscape-dark")
        tapCentre(app, "record.nav.exit")
        XCTAssertTrue(element(app, "record.exit.confirm").waitForExistence(timeout: 5))
        tapCentre(app, "record.exit.confirm")
        XCUIDevice.shared.orientation = .portrait
        _ = waitUntil(10) { app.windows.firstMatch.frame.height > app.windows.firstMatch.frame.width }
        RunLoop.current.run(until: Date().addingTimeInterval(1.5))
        tapCentre(app, "record.return")
        XCTAssertTrue(element(app, "record.nav.card").waitForExistence(timeout: 5))
        keepScreenshot("record-returning-dark")
        tapCentre(app, "record.nav.exit")
        XCTAssertTrue(element(app, "record.exit.title").waitForExistence(timeout: 5))
        keepScreenshot("record-exit-prompt-dark")
        tapCentre(app, "record.exit.confirm")
        tapCentre(app, "record.record")
        XCTAssertTrue(element(app, "record.sheet.stop").waitForExistence(timeout: 5))
        keepScreenshot("record-stop-sheet-dark")
        tapCentre(app, "record.sheet.stop")
        XCTAssertTrue(waitUntil(10) { label(app, "record.record") == "Start recording track" })
    }

    /// The Stop sheet closed without a choice (review S9): a tap on the scrim at three places, a swipe down from the grabber,
    /// and a rotation with the sheet up (the sheet stays up, as Android's). None of them stops the recording; the closings
    /// are "Keep recording", as Android's
    /// sheet's `onDismissRequest = onKeep` (`StopRecordingSheet.kt:63-64`).
    func testTheStopSheetClosedWithoutAChoiceNeverStopsTheRecording() {
        inject(place(0))
        let app = launchFrame()
        defer { XCUIDevice.shared.orientation = .portrait }
        XCTAssertTrue(element(app, "record.record").waitForExistence(timeout: 30))
        startRecording(app)
        func openSheet() -> CGRect {
            tapCentre(app, "record.record")
            XCTAssertTrue(element(app, "record.sheet.keep").waitForExistence(timeout: 5), "a tap on Stop raised no sheet")
            RunLoop.current.run(until: Date().addingTimeInterval(0.8))
            return element(app, "frame.sheet").frame
        }
        func stillRecording(_ how: String) {
            XCTAssertTrue(waitUntil(5) { !element(app, "record.sheet.keep").exists }, "\(how) did not close the sheet")
            XCTAssertEqual(label(app, "record.record"), "Stop recording track", "\(how) stopped the recording")
        }
        let window = app.windows.firstMatch.frame
        _ = openSheet()
        tap(app, at: CGPoint(x: window.midX, y: window.minY + 120))
        stillRecording("a scrim tap high up")
        var sheet = openSheet()
        tap(app, at: CGPoint(x: window.minX + 30, y: sheet.minY / 2))
        stillRecording("a scrim tap at the left, halfway down")
        sheet = openSheet()
        tap(app, at: CGPoint(x: window.maxX - 30, y: sheet.minY - 12))
        stillRecording("a scrim tap just above the sheet's edge")

        _ = openSheet()
        let grabber = element(app, "frame.sheet.grabber").frame
        let from = point(app, grabber.midX, grabber.midY)
        from.press(forDuration: 0.05, thenDragTo: point(app, grabber.midX, min(window.maxY - 4, grabber.midY + 400)))
        stillRecording("a swipe down from the grabber")

        _ = openSheet()
        XCUIDevice.shared.orientation = .landscapeLeft
        XCTAssertTrue(waitUntil(10) { app.windows.firstMatch.frame.width > app.windows.firstMatch.frame.height }, "not in landscape")
        RunLoop.current.run(until: Date().addingTimeInterval(1.5))
        keepScreenshot("record-stop-sheet-rotated-light")
        // Android keeps the sheet up through a rotation (its activity is not recreated, RecordingStopConfirm.kt:19-20):
        // the same here. The sheet is up only while recording (the controller closes it when a recording ends), and the
        // frame hides what is under it from accessibility, so the recording is read once Keep has closed it.
        XCTAssertTrue(element(app, "record.sheet.keep").exists, "the rotation closed the Stop sheet; Android keeps it up")
        tapCentre(app, "record.sheet.keep")
        stillRecording("a rotation with the sheet up, then Keep recording")
        XCUIDevice.shared.orientation = .portrait
        XCTAssertTrue(waitUntil(10) { app.windows.firstMatch.frame.height > app.windows.firstMatch.frame.width }, "not back in portrait")
        RunLoop.current.run(until: Date().addingTimeInterval(1))
        XCTAssertEqual(label(app, "record.record"), "Stop recording track", "the turn back stopped the recording")
        stopRecording(app)
    }

    /// "A touch here reaches this control" at several places on each (review S9), not only the centre: Record, Return, and
    /// the navigation display's X, each at its centre and at four points 4 pt in from its corners.
    func testRecordReturnAndTheXTakeATouchAnywhereOnThem() {
        inject(place(0))
        let app = launchFrame()
        XCTAssertTrue(element(app, "record.record").waitForExistence(timeout: 30))
        startRecording(app)
        // The frame's own sampling rule (FrameUITestSupport's samplePoints): the centre and 4 pt in from each corner.
        let window = app.windows.firstMatch.frame
        func places(_ f: CGRect) -> [CGPoint] { samplePoints(f, window: window) }
        for p in places(element(app, "record.record").frame) {
            tap(app, at: p)
            XCTAssertTrue(element(app, "record.sheet.keep").waitForExistence(timeout: 5), "a touch at \(p) on Stop raised no sheet")
            tapCentre(app, "record.sheet.keep")
            XCTAssertTrue(waitUntil(5) { !element(app, "record.sheet.keep").exists })
        }
        for p in places(element(app, "record.return").frame) {
            tap(app, at: p)
            XCTAssertTrue(element(app, "record.nav.card").waitForExistence(timeout: 5), "a touch at \(p) on Return began no return")
            tapCentre(app, "record.nav.exit")
            XCTAssertTrue(element(app, "record.exit.confirm").waitForExistence(timeout: 5))
            tapCentre(app, "record.exit.confirm")
            XCTAssertTrue(waitUntil(5) { !element(app, "record.nav.card").exists }, "Exit did not end navigation")
        }
        tapCentre(app, "record.return")
        XCTAssertTrue(element(app, "record.nav.card").waitForExistence(timeout: 5))
        for p in places(element(app, "record.nav.exit").frame) {
            tap(app, at: p)
            XCTAssertTrue(element(app, "record.exit.keep").waitForExistence(timeout: 5), "a touch at \(p) on the X did not ask")
            tapCentre(app, "record.exit.keep")
            XCTAssertTrue(waitUntil(5) { !element(app, "record.exit.keep").exists })
        }
        tapCentre(app, "record.nav.exit")
        XCTAssertTrue(element(app, "record.exit.confirm").waitForExistence(timeout: 5))
        tapCentre(app, "record.exit.confirm")
        stopRecording(app)
    }

    /// Dynamic Type (the review): at the largest accessibility size, set by app.yml with simctl as for the Journal, the
    /// navigation card's figure, status and X stay inside the card and the card inside the window. Its screenshot is kept.
    func testTheNavigationCardAtTheLargestTextSize() {
        inject(place(0))
        let app = launchFrame()
        XCTAssertTrue(element(app, "record.record").waitForExistence(timeout: 30))
        startRecording(app)
        tapCentre(app, "record.return")
        XCTAssertTrue(element(app, "record.nav.card").waitForExistence(timeout: 5))
        RunLoop.current.run(until: Date().addingTimeInterval(1))
        keepScreenshot("record-card-largest-text-light")
        let card = element(app, "record.nav.card").frame
        assertInside(card, app.windows.firstMatch.frame, "the card")
        assertInside(element(app, "record.nav.distance").frame, card, "the figure")
        assertInside(element(app, "record.nav.exit").frame, card, "the X")
        if element(app, "record.nav.status").exists { assertInside(element(app, "record.nav.status").frame, card, "the status") }
        print("RECORD-SCREEN largest text: card \(card), figure \(element(app, "record.nav.distance").frame)")
        tapCentre(app, "record.nav.exit")
        XCTAssertTrue(element(app, "record.exit.confirm").waitForExistence(timeout: 5))
        tapCentre(app, "record.exit.confirm")
        stopRecording(app)
    }
}
