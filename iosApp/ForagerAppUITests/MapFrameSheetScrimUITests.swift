// The scrim above a two-height sheet resting at half (the Journal coder's finding, app 48243002358, 48282334315): a tap on
// the dimmed map above the sheet closes it, as Android's Material sheet does (RecordDetailsSheet.kt:38, "Back and a scrim tap
// dismiss it"), and the sheet's drag is the sheet itself: a drag from its top edge moves it. Several points across the
// scrim and across the sheet's top edge, in portrait and in landscape; every touch at screen coordinates. Simulator-checked.
import XCTest

final class MapFrameSheetScrimUITests: FrameUITestCase {
    override func setUp() {
        continueAfterFailure = false
        XCUIDevice.shared.orientation = .portrait
    }

    override func tearDown() {
        XCUIDevice.shared.orientation = .portrait
    }

    /// Launches with a two-height sheet at half, in [orientation]; returns the app and the sheet's top (pt).
    private func halfSheet(_ orientation: UIDeviceOrientation) -> (XCUIApplication, CGFloat) {
        XCUIDevice.shared.orientation = orientation
        let app = launchFrame([FrameLaunch.showTallSheet])
        XCTAssertTrue(element(app, "frame.sheet").waitForExistence(timeout: 10), "no sheet")
        if orientation.isLandscape {
            XCTAssertTrue(waitUntil(10) { safeArea(app).left > 0 || safeArea(app).right > 0 }, "not in landscape")
        }
        XCTAssertTrue(waitUntil(5) { probe(app)["sheetRest"] == "HALF" }, "the sheet is not at half (probe: \(probe(app)))")
        RunLoop.current.run(until: Date().addingTimeInterval(1))
        return (app, CGFloat(probeDouble(app, "sheetTop") ?? -1))
    }

    private func scrimPoints(_ app: XCUIApplication, sheetTop: CGFloat) -> [CGPoint] {
        let window = app.windows.firstMatch.frame
        let safe = safeRect(app)
        // Three points down the scrim: near its top at the left, its middle, just above the sheet at the right.
        return [CGPoint(x: safe.minX + 40, y: safe.minY + 30), CGPoint(x: window.midX, y: (safe.minY + sheetTop) / 2),
                CGPoint(x: safe.maxX - 40, y: sheetTop - 20)].filter { $0.y > safe.minY + 16 }
    }

    private func tapsOnTheScrimAboveAHalfSheetClose(_ orientation: UIDeviceOrientation, _ name: String) {
        let (first, top) = halfSheet(orientation)
        keepScreenshot(orientation.isLandscape ? "frame-sheet-half-landscape-light" : "frame-sheet-half-scrim-light")
        // The content keeps 16 pt from the sheet's side plus only the part of a side inset the sheet reaches (none for a
        // 640 pt sheet centred in landscape).
        let sheet = element(first, "frame.sheet").frame, content = element(first, "frame.sheet.content").frame
        let reached = max(0, safeArea(first).left - sheet.minX)
        XCTAssertEqual(content.minX - sheet.minX, 16 + reached, accuracy: 1, "\(name): the sheet's content is inset by a side inset it does not reach")
        let points = scrimPoints(first, sheetTop: top)
        XCTAssertEqual(points.count, 3, "\(name): too few scrim points (sheet top \(top))")
        first.terminate()
        for p in points {
            let (app, _) = halfSheet(orientation)
            tap(app, at: p)
            XCTAssertTrue(waitUntil(5) { !element(app, "frame.sheet").exists }, "\(name): a tap on the scrim at \(p) did not close the half sheet (probe: \(probe(app)))")
            XCTAssertEqual(probe(app)["sheetDismissed"], "1", "\(name): the caller was not told once")
            app.terminate()
        }
    }

    private func dragsFromTheTopEdgeMoveTheSheet(_ orientation: UIDeviceOrientation, _ name: String) {
        let (first, _) = halfSheet(orientation)
        let s = element(first, "frame.sheet").frame
        let xs = [s.minX + 40, s.maxX - 40]
        first.terminate()
        for x in xs {
            let (app, top) = halfSheet(orientation)
            let window = app.windows.firstMatch.frame
            point(app, x, top + 8).press(forDuration: 0.05, thenDragTo: point(app, x, window.maxY - 6))
            XCTAssertTrue(waitUntil(5) { !element(app, "frame.sheet").exists }, "\(name): a drag down from the sheet's top edge at x \(x) did not close it")
            app.terminate()
        }
    }

    func testATapOnTheScrimAboveAHalfSheetClosesItInPortrait() { tapsOnTheScrimAboveAHalfSheetClose(.portrait, "portrait") }

    // The landscape grid is covered point by point below (each its own assertion); the grid was dropped to keep the light pass
    // inside its 30 minutes (app 48483736128's light pass timed out).

    /// S2 (app 48451898081: a landscape tap at (437, 30) reached Compose, the sheet stayed): points down the scrim's middle at
    /// y 30, 60, 100 and 150 and one beside the 640 pt sheet, each its own launch and its own assertion, so a run shows
    /// whether a miss is "near the top edge" or "landscape"; on a miss the probe's sheetTouch log says what the reader saw.
    private func oneLandscapeScrimTap(_ p: CGPoint) {
        let (app, top) = halfSheet(.landscapeLeft)
        XCTAssertLessThan(p.y, top, "the point \(p) is not above the sheet (top \(top))")
        if p.x < 100 {
            // Once in landscape: the sheet's screenshot, and its content keeping no side inset the 640 pt sheet does not reach.
            keepScreenshot("frame-sheet-half-landscape-light")
            let sheet = element(app, "frame.sheet").frame, content = element(app, "frame.sheet.content").frame
            let reached = max(0, safeArea(app).left - sheet.minX)
            XCTAssertEqual(content.minX - sheet.minX, 16 + reached, accuracy: 1, "landscape: the sheet's content is inset by a side inset it does not reach")
        }
        tap(app, at: p)
        XCTAssertTrue(waitUntil(5) { !element(app, "frame.sheet").exists }, "landscape: a tap on the scrim at \(p) did not close the half sheet (probe: \(probe(app)))")
        // Pass or fail, what the sheet host's reader saw (S2: which events came between the down and the up).
        print("SCRIMTAP \(p): sheetTouch=\(probe(app)["sheetTouch"] ?? "none") touches=\(probe(app)["touches"] ?? "none")")
        app.terminate()
    }

    func testALandscapeScrimTapAtY30() { oneLandscapeScrimTap(CGPoint(x: 437, y: 30)) }
    func testALandscapeScrimTapAtY60() { oneLandscapeScrimTap(CGPoint(x: 437, y: 60)) }
    func testALandscapeScrimTapAtY100() { oneLandscapeScrimTap(CGPoint(x: 437, y: 100)) }
    func testALandscapeScrimTapAtY150() { oneLandscapeScrimTap(CGPoint(x: 437, y: 150)) }
    func testALandscapeScrimTapBesideTheSheet() { oneLandscapeScrimTap(CGPoint(x: 90, y: 100)) }

    func testADragFromAHalfSheetsTopEdgeMovesItInPortrait() { dragsFromTheTopEdgeMoveTheSheet(.portrait, "portrait") }

    func testADragFromAHalfSheetsTopEdgeMovesItInLandscape() { dragsFromTheTopEdgeMoveTheSheet(.landscapeLeft, "landscape") }
}
