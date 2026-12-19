// The owner's ruling of 2026-12-19 ("Re-tap once, logged"): only when the tap check names a UIKit cancel does the helper
// tap the same point once more; every re-tap is logged with its evidence and counted; a second cancel still fails. These
// fixtures hold the rule itself (TapRetap.decide, driven by TapRetap.drive as tap(app, at:) drives it), with no app launched.
// The touches are the lost taps' own entries (notes/ios-evidence: app 48958881115 #6, app 49023186694 #2) and an ended tap
// from the same capture (#4).
//
// Plants: app-retap-plant (a re-tap after any tap) is predicted red in testALiftTakesNoRetap and
// testAnOpenOrUnseenTouchTakesNoRetap; app-retap-plant-2 (run alone: more than one re-tap) in testTwoCancelsFailNamingBoth.
import XCTest

final class TapRetapTests: XCTestCase {
    static let cancelled6 = TouchWatchText.entries(#"#6 67,808/active/safe@1734928:cancelled@174ms{app=active,viewDown=ForagerAppandroidx.compose.ui.window.OverlayInputView11,view=ForagerAppandroidx.compose.ui.window.OverlayInputView11/inWindow,taps=1,moves=0,lastMoveMs=none,evMs=174,lagMs=15}[UIScrollViewPanGestureRecognizer=failed,ForagerApp_kobjc12=possible,_UIDragLiftGestureRecognizer=possible,_UIRelationshipGestureRecognizer=possible,_UIRelationshipGestureRecognizer=failed,_UISystemGestureGateGestureRecognizer=ended]"#)[0]
    static let cancelled2 = TouchWatchText.entries(#"#2 142,324/active/safe@1193071:cancelled@200ms{app=active,viewDown=ForagerAppandroidx.compose.ui.window.OverlayInputView11,view=ForagerAppandroidx.compose.ui.window.OverlayInputView11/inWindow,taps=1,moves=0,lastMoveMs=none,evMs=200,lagMs=25}[UIScrollViewPanGestureRecognizer=failed,ForagerApp_kobjc12=failed,_UIDragLiftGestureRecognizer=failed,_UIRelationshipGestureRecognizer=failed,_UIRelationshipGestureRecognizer=failed,_UISystemGestureGateGestureRecognizer=ended]"#)[0]
    static let lifted4 = TouchWatchText.entries(#"#4 67,808/active/safe@1731987:ended@66ms[UIScrollViewPanGestureRecognizer=failed,ForagerApp_kobjc12=possible,_UIDragLiftGestureRecognizer=possible,_UIRelationshipGestureRecognizer=possible,_UIRelationshipGestureRecognizer=failed,_UISystemGestureGateGestureRecognizer=possible]"#)[0]

    /// A tap whose touch lifted: no re-tap, nothing fails.
    func testALiftTakesNoRetap() {
        XCTAssertEqual(TapRetap.decide([.lifted(Self.lifted4)]), .pass)
        let run = TapRetap.simulate([.lifted(Self.lifted4), .lifted(Self.lifted4)])
        XCTAssertEqual(run.retaps, 0, "a re-tap after a lift")
        XCTAssertNil(run.failure)
        XCTAssertEqual(run.touches, 1, "a second touch was taken after a lift")
    }

    /// Open or not seen is not a named UIKit cancel: no re-tap (the test's own assertion follows, as before).
    func testAnOpenOrUnseenTouchTakesNoRetap() {
        XCTAssertEqual(TapRetap.decide([.unseen]), .pass)
        XCTAssertEqual(TapRetap.decide([.open(Self.lifted4)]), .pass)
        XCTAssertEqual(TapRetap.simulate([.unseen, .lifted(Self.lifted4)]).retaps, 0, "a re-tap after an unseen touch")
    }

    /// A UIKit cancel, then a lift: one re-tap, logged, and the test goes on.
    func testACancelThenALiftRetapsOnceAndPasses() {
        XCTAssertEqual(TapRetap.decide([.cancelled(Self.cancelled6)]), .retap(Self.cancelled6))
        XCTAssertEqual(TapRetap.decide([.cancelled(Self.cancelled6), .lifted(Self.lifted4)]), .pass)
        let run = TapRetap.simulate([.cancelled(Self.cancelled6), .lifted(Self.lifted4)])
        XCTAssertEqual(run.retaps, 1)
        XCTAssertNil(run.failure)
        XCTAssertEqual(run.touches, 2)
    }

    /// Two UIKit cancels: the test fails, naming both touches; never a second re-tap.
    func testTwoCancelsFailNamingBoth() {
        let both = TapRetap.bothCancelledMessage(Self.cancelled6, Self.cancelled2)
        XCTAssertEqual(TapRetap.decide([.cancelled(Self.cancelled6), .cancelled(Self.cancelled2)]), .fail(both))
        let run = TapRetap.simulate([.cancelled(Self.cancelled6), .cancelled(Self.cancelled2), .lifted(Self.lifted4)])
        XCTAssertEqual(run.retaps, 1, "more than one re-tap for one tap")
        XCTAssertEqual(run.failure, both)
        XCTAssertEqual(run.touches, 2, "a third touch was taken")
        XCTAssertEqual(both,
                       "touch #6 cancelled by UIKit at 174ms (gate=ended), re-tapped once, then touch #2 cancelled by UIKit " +
                       "at 200ms (gate=ended); the control was not reached: \(Self.cancelled6.raw) | \(Self.cancelled2.raw)")
    }

    /// The re-tap's log line: the test, the cancelled touch with its evidence, and the point tapped again.
    func testTheRetapLineCarriesTheEvidence() {
        XCTAssertEqual(TapRetap.retapLine(test: "-[A b]", touch: Self.cancelled6, at: CGPoint(x: 67.4, y: 808.6)),
                       "[re-tap] -[A b]: touch #6 cancelled by UIKit at 174ms (gate=ended): \(Self.cancelled6.raw); " +
                       "tapping (67,808) again")
    }
}
