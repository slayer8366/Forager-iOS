// The judgement of the looks at the card after the X on "Arrived" (ArrivedExit), with no app launched. The times are app
// 50727466031's (688eb5a): the hold started at 3378950 for 10000 ms, the tap's down at 3383305; its ask, about 2.2 s before
// the down, is taken as 3381100 (inferred from the log). Cutoff: 3387950.
import XCTest

final class ArrivedExitTests: XCTestCase {
    let heldAt = 3_378_950, hold = 10_000, down = 3_383_305, asked = 3_381_100

    /// A look that ended before the cutoff and saw the card gone: the X ended Arrived.
    func testAGoneSeenBeforeTheCutoffIsTheX() {
        let looks = [CardLook(start: 3_384_000, end: 3_384_600, gone: false), CardLook(start: 3_384_700, end: 3_385_200, gone: true)]
        XCTAssertEqual(ArrivedExit.verdict(askedAt: asked, down: down, looks: looks, heldAt: heldAt, holdMs: hold), .ended(goneAt: 3_385_200))
    }

    /// The first look ended after the cutoff (as 50727466031's would have, at about 3390400): nothing can be judged, and the
    /// failure says so with the times, never that the X did nothing, whatever the look saw.
    func testAFirstLookEndingAfterTheCutoffCannotJudge() {
        for gone in [true, false] {
            let looks = [CardLook(start: 3_389_900, end: 3_390_400, gone: gone)]
            guard case .couldNotLook(let message) = ArrivedExit.verdict(askedAt: asked, down: down, looks: looks, heldAt: heldAt, holdMs: hold) else {
                return XCTFail("a first look after the cutoff was judged (gone: \(gone))")
            }
            XCTAssertTrue(message.hasPrefix("could not look before the hold's end: "), message)
            XCTAssertFalse(message.contains("did not end"), message)
            XCTAssertTrue(message.contains("first look 3389900 (+8800 ms)-3390400 (+9300 ms)"), message)
        }
        XCTAssertEqual(ArrivedExit.verdict(askedAt: asked, down: down, looks: [], heldAt: heldAt, holdMs: hold),
                       .couldNotLook("could not look before the hold's end: " + ArrivedExit.timeline(askedAt: asked, down: down, looks: [], heldAt: heldAt, holdMs: hold)))
    }

    /// Every look before the cutoff saw the card, and a later look saw it gone (the hold's own end): the X did nothing.
    func testShownAtEveryLookBeforeTheCutoffIsTheXDoingNothing() {
        let looks = [CardLook(start: 3_384_000, end: 3_384_600, gone: false), CardLook(start: 3_387_500, end: 3_387_900, gone: false),
                     CardLook(start: 3_388_000, end: 3_388_400, gone: true)]
        guard case .didNotEnd(let message) = ArrivedExit.verdict(askedAt: asked, down: down, looks: looks, heldAt: heldAt, holdMs: hold) else {
            return XCTFail("a card shown until the cutoff was not judged as the X doing nothing")
        }
        XCTAssertTrue(message.hasPrefix("the X did not end Arrived at once: "), message)
    }

    /// "Arrived" counts only with the hold's stamp in the same snapshot (app 51421696812 read it with heldAtMs -1).
    func testArrivedBeforeItsStampIsNotSeen() {
        XCTAssertFalse(ArrivedExit.seen(distance: "Arrived", heldAt: -1), "Arrived with heldAtMs -1 counted as seen")
        XCTAssertFalse(ArrivedExit.seen(distance: "Arrived", heldAt: nil), "Arrived with no heldAtMs counted as seen")
    }

    func testArrivedWithItsStampIsSeen() {
        XCTAssertTrue(ArrivedExit.seen(distance: "Arrived", heldAt: 3_378_950))
        XCTAssertTrue(ArrivedExit.seen(distance: "Arrived", heldAt: 0))
    }

    /// Without a stamp the line still gives the ask, the down and every look, so a red shows whether the card went.
    func testTheTimelineWithoutAStampKeepsTheLooks() {
        let looks = [CardLook(start: 3_384_000, end: 3_384_600, gone: true)]
        XCTAssertEqual(ArrivedExit.timeline(askedAt: asked, down: down, looks: looks, heldAt: -1, holdMs: hold),
                       "asked 3381100, down 3383305 (+2205 ms), first look 3384000 (+2900 ms)-3384600 (+3500 ms) gone, " +
                       "1 look(s), last 3384600 (+3500 ms) gone, hold started -1 (no stamp), hold 10000 ms")
    }

    func testAnyOtherTextIsNotSeen() {
        for text in ["396 ft by trail", "arrived", "", nil] as [String?] {
            XCTAssertFalse(ArrivedExit.seen(distance: text, heldAt: 3_378_950), "\(text ?? "nil") counted as Arrived")
        }
    }

    /// The line names every time, absolute and from the ask.
    func testTheTimelineNamesEveryTime() {
        let looks = [CardLook(start: 3_384_000, end: 3_384_600, gone: false), CardLook(start: 3_384_700, end: 3_385_200, gone: true)]
        XCTAssertEqual(ArrivedExit.timeline(askedAt: asked, down: down, looks: looks, heldAt: heldAt, holdMs: hold),
                       "asked 3381100, down 3383305 (+2205 ms), first look 3384000 (+2900 ms)-3384600 (+3500 ms) shown, " +
                       "2 look(s), last 3385200 (+4100 ms) gone, hold started 3378950 (-2150 ms), " +
                       "hold ends 3388950 (+7850 ms), cutoff 3387950 (+6850 ms)")
        XCTAssertEqual(ArrivedExit.timeline(askedAt: asked, down: nil, looks: [], heldAt: heldAt, holdMs: hold),
                       "asked 3381100, down none, no look, hold started 3378950 (-2150 ms), " +
                       "hold ends 3388950 (+7850 ms), cutoff 3387950 (+6850 ms)")
    }
}
