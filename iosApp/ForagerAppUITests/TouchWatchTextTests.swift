// T1's controls (docs/audits/2026-12-11-lost-tap-ios.md, section 11): the classifier of the UIKit watcher's text, on the lost
// taps as they were captured, so no app is launched. Each capture's cancelled touch must classify as a UIKit cancel, and the
// touches before it, which ended as taps do (ended@66ms or 67ms), as lifted. The plant (branch app-lost-tap-2-plant: the
// classifier ignores "cancelled") is predicted red on exactly the three capture tests.
//
// Sources: the two probes are the `touches=` values of /home/brandon/Zynergy/Labs/notes/ios-evidence/lost-tap-48958881115-a1.txt
// and lost-tap-49023186694-a1.txt (app runs 48958881115 and 49023186694, attempt 1); -379's cancelled entry is RECORD -379's
// as written there (the older watcher: no number, no down time); the older watcher's ended entries are from the same run's
// result bundle (app 48865739780, attempt 2), at the same Return point, in a test that passed.
import XCTest

final class TouchWatchTextTests: XCTestCase {
    static let tabTap48958881115 = #"downs=6:ups=5:consumedUps=1:lastPressMs=66:lastDown=67,808:uikit=#1 201,808/active/safe@1726970:ended@66ms[UIScrollViewPanGestureRecognizer=failed,ForagerApp_kobjc12=possible,_UIDragLiftGestureRecognizer=possible,_UIRelationshipGestureRecognizer=possible,_UIRelationshipGestureRecognizer=failed,_UISystemGestureGateGestureRecognizer=possible]|#2 67,808/active/safe@1728687:ended@66ms[UIScrollViewPanGestureRecognizer=failed,ForagerApp_kobjc12=possible,_UIDragLiftGestureRecognizer=possible,_UIRelationshipGestureRecognizer=possible,_UIRelationshipGestureRecognizer=failed,_UISystemGestureGateGestureRecognizer=possible]|#3 138,780/active/safe@1730281:ended@67ms[UIScrollViewPanGestureRecognizer=failed,ForagerApp_kobjc12=possible,_UIDragLiftGestureRecognizer=possible,_UIRelationshipGestureRecognizer=possible,_UIRelationshipGestureRecognizer=failed,_UISystemGestureGateGestureRecognizer=possible]|#4 67,808/active/safe@1731987:ended@66ms[UIScrollViewPanGestureRecognizer=failed,ForagerApp_kobjc12=possible,_UIDragLiftGestureRecognizer=possible,_UIRelationshipGestureRecognizer=possible,_UIRelationshipGestureRecognizer=failed,_UISystemGestureGateGestureRecognizer=possible]|#5 264,780/active/safe@1733413:ended@66ms[UIScrollViewPanGestureRecognizer=failed,ForagerApp_kobjc12=possible,_UIDragLiftGestureRecognizer=possible,_UIRelationshipGestureRecognizer=possible,_UIRelationshipGestureRecognizer=failed,_UISystemGestureGateGestureRecognizer=possible]|#6 67,808/active/safe@1734928:cancelled@174ms{app=active,viewDown=ForagerAppandroidx.compose.ui.window.OverlayInputView11,view=ForagerAppandroidx.compose.ui.window.OverlayInputView11/inWindow,taps=1,moves=0,lastMoveMs=none,evMs=174,lagMs=15}[UIScrollViewPanGestureRecognizer=failed,ForagerApp_kobjc12=possible,_UIDragLiftGestureRecognizer=possible,_UIRelationshipGestureRecognizer=possible,_UIRelationshipGestureRecognizer=failed,_UISystemGestureGateGestureRecognizer=ended]~scene.didActivate@1721953,app.didBecomeActive@1721956"#
    static let landscapeTap49023186694 = #"downs=2:ups=1:consumedUps=1:lastPressMs=67:lastDown=142,324:uikit=#1 201,808/active/safe@1178369:ended@67ms[UIScrollViewPanGestureRecognizer=failed,ForagerApp_kobjc12=ended,_UIDragLiftGestureRecognizer=failed,_UIRelationshipGestureRecognizer=failed,_UIRelationshipGestureRecognizer=failed,_UISystemGestureGateGestureRecognizer=possible]|#2 142,324/active/safe@1193071:cancelled@200ms{app=active,viewDown=ForagerAppandroidx.compose.ui.window.OverlayInputView11,view=ForagerAppandroidx.compose.ui.window.OverlayInputView11/inWindow,taps=1,moves=0,lastMoveMs=none,evMs=200,lagMs=25}[UIScrollViewPanGestureRecognizer=failed,ForagerApp_kobjc12=failed,_UIDragLiftGestureRecognizer=failed,_UIRelationshipGestureRecognizer=failed,_UIRelationshipGestureRecognizer=failed,_UISystemGestureGateGestureRecognizer=ended]~scene.didActivate@1174505,app.didBecomeActive@1174509"#
    static let returnTap379 = #"370,547/active/safe:cancelled@186ms[UIScrollViewPanGestureRecognizer=possible,ForagerApp_kobjc12=failed,_UIDragLiftGestureRecognizer=failed,_UIRelationshipGestureRecognizer=possible,_UIRelationshipGestureRecognizer=possible]"#
    static let returnTapsEnded379Era = #"370,495/active/safe:ended@66ms[UIScrollViewPanGestureRecognizer=failed,ForagerApp_kobjc12=ended,_UIDragLiftGestureRecognizer=possible,_UIRelationshipGestureRecognizer=possible,_UIRelationshipGestureRecognizer=possible,_UISystemGestureGateGestureRecognizer=possible]|370,547/active/safe:ended@67ms[UIScrollViewPanGestureRecognizer=failed,ForagerApp_kobjc12=ended,_UIDragLiftGestureRecognizer=possible,_UIRelationshipGestureRecognizer=possible,_UIRelationshipGestureRecognizer=possible,_UISystemGestureGateGestureRecognizer=possible]"#

    // The down time (app run 49172315801: the Exit tap's margin inside "Arrived"'s hold is measured from it).

    func testTheDownTimeIsReadAndTheOlderWatcherHasNone() {
        guard case .lifted(let t) = TouchWatchText.classify(Self.tabTap48958881115, since: 1726900, at: CGPoint(x: 201, y: 808)) else {
            return XCTFail("not classified as lifted")
        }
        XCTAssertEqual(TouchWatchText.downMillis(t), 1726970)
        guard case .cancelled(let c) = TouchWatchText.classify(Self.tabTap48958881115, since: 1734900, at: CGPoint(x: 67, y: 808)) else {
            return XCTFail("not classified as a UIKit cancel")
        }
        XCTAssertEqual(TouchWatchText.downMillis(c), 1734928)
        guard case .cancelled(let old) = TouchWatchText.classify(Self.returnTap379, since: 0, at: CGPoint(x: 370, y: 547)) else {
            return XCTFail("the older watcher's entry not classified")
        }
        XCTAssertNil(TouchWatchText.downMillis(old), "the older watcher wrote no down time")
    }

    // The three captures: a UIKit cancel each, with its number, time and gate, and the failure's own words.

    func testTheTabTapOf48958881115IsAUIKitCancel() {
        guard case .cancelled(let t) = TouchWatchText.classify(Self.tabTap48958881115, since: 1734900, at: CGPoint(x: 67, y: 808)) else {
            return XCTFail("not classified as a UIKit cancel")
        }
        XCTAssertEqual(t.seq, 6)
        XCTAssertEqual(t.ms, 174)
        XCTAssertEqual(t.gate, "ended")
        XCTAssertEqual(TouchWatchText.failureMessage(t),
                       "touch #6 cancelled by UIKit at 174ms (gate=ended); the control was not reached: #6 67,808/active/safe@1734928:cancelled@174ms{app=active,viewDown=ForagerAppandroidx.compose.ui.window.OverlayInputView11,view=ForagerAppandroidx.compose.ui.window.OverlayInputView11/inWindow,taps=1,moves=0,lastMoveMs=none,evMs=174,lagMs=15}[UIScrollViewPanGestureRecognizer=failed,ForagerApp_kobjc12=possible,_UIDragLiftGestureRecognizer=possible,_UIRelationshipGestureRecognizer=possible,_UIRelationshipGestureRecognizer=failed,_UISystemGestureGateGestureRecognizer=ended]")
    }

    func testTheLandscapeTapOf49023186694IsAUIKitCancel() {
        guard case .cancelled(let t) = TouchWatchText.classify(Self.landscapeTap49023186694, since: 1193000,
                                                               at: CGPoint(x: 142.0, y: 324.33)) else {
            return XCTFail("not classified as a UIKit cancel")
        }
        XCTAssertEqual(t.seq, 2)
        XCTAssertEqual(t.ms, 200)
        XCTAssertEqual(t.gate, "ended")
        XCTAssertEqual(TouchWatchText.failureMessage(t),
                       "touch #2 cancelled by UIKit at 200ms (gate=ended); the control was not reached: #2 142,324/active/safe@1193071:cancelled@200ms{app=active,viewDown=ForagerAppandroidx.compose.ui.window.OverlayInputView11,view=ForagerAppandroidx.compose.ui.window.OverlayInputView11/inWindow,taps=1,moves=0,lastMoveMs=none,evMs=200,lagMs=25}[UIScrollViewPanGestureRecognizer=failed,ForagerApp_kobjc12=failed,_UIDragLiftGestureRecognizer=failed,_UIRelationshipGestureRecognizer=failed,_UIRelationshipGestureRecognizer=failed,_UISystemGestureGateGestureRecognizer=ended]")
    }

    func testTheReturnTapOf379IsAUIKitCancel() {
        guard case .cancelled(let t) = TouchWatchText.classify(Self.returnTap379, since: 0, at: CGPoint(x: 370, y: 547)) else {
            return XCTFail("not classified as a UIKit cancel")
        }
        XCTAssertNil(t.seq)
        XCTAssertEqual(t.ms, 186)
        XCTAssertEqual(t.gate, "absent", "the older watcher's entry names no gate")
        XCTAssertEqual(TouchWatchText.failureMessage(t),
                       "touch #? cancelled by UIKit at 186ms (gate=absent); the control was not reached: 370,547/active/safe:cancelled@186ms[UIScrollViewPanGestureRecognizer=possible,ForagerApp_kobjc12=failed,_UIDragLiftGestureRecognizer=failed,_UIRelationshipGestureRecognizer=possible,_UIRelationshipGestureRecognizer=possible]")
    }

    // The touches that ended as taps do: lifted, each found as the first at its point with its down after the tap was asked for.

    func testTheEndedTapsOf48958881115AreLifted() {
        // Each tap asked for shortly before its touch's down (the downs are the capture's own).
        let taps: [(since: Int, at: CGPoint, seq: Int)] = [(1_726_900, CGPoint(x: 201, y: 808), 1),
                                                           (1_728_600, CGPoint(x: 67, y: 808), 2),
                                                           (1_730_200, CGPoint(x: 138, y: 780), 3),
                                                           (1_731_900, CGPoint(x: 67, y: 808), 4),
                                                           (1_733_400, CGPoint(x: 264, y: 780), 5)]
        for tap in taps {
            guard case .lifted(let t) = TouchWatchText.classify(Self.tabTap48958881115, since: tap.since, at: tap.at) else {
                XCTFail("touch #\(tap.seq) not lifted"); continue
            }
            XCTAssertEqual(t.seq, tap.seq)
        }
    }

    func testTheEndedTapOf49023186694IsLifted() {
        guard case .lifted(let t) = TouchWatchText.classify(Self.landscapeTap49023186694, since: 1178300, at: CGPoint(x: 201, y: 808)) else {
            return XCTFail("touch #1 not lifted")
        }
        XCTAssertEqual(t.seq, 1)
        XCTAssertEqual(t.ms, 67)
    }

    func testTheOlderWatchersEndedTapsAreLifted() {
        for p in [CGPoint(x: 370, y: 495), CGPoint(x: 370, y: 547)] {
            guard case .lifted = TouchWatchText.classify(Self.returnTapsEnded379Era, since: 0, at: p) else {
                XCTFail("the tap at \(p) not lifted"); continue
            }
        }
    }

    // The rest of the classifier's reading.

    func testATouchNotInTheTextIsUnseenAndAnOpenOneIsOpen() {
        XCTAssertEqual(TouchWatchText.classify(Self.tabTap48958881115, since: 1735000, at: CGPoint(x: 67, y: 808)), .unseen,
                       "a touch whose down came before the tap was asked for is not this tap's")
        XCTAssertEqual(TouchWatchText.classify(Self.tabTap48958881115, since: 1726900, at: CGPoint(x: 10, y: 10)), .unseen)
        guard case .open(let t) = TouchWatchText.classify("#1 1,2/active/safe@100:open(type=direct,r=21.0,gate=possible@0)",
                                                          since: 50, at: CGPoint(x: 1, y: 2)) else {
            return XCTFail("not open")
        }
        XCTAssertEqual(t.seq, 1)
    }

    func testTheGateIsTheGroupsLastStateElseTheRecognisersElseAbsent() {
        let grouped = TouchWatchText.entries("#1 1,2/active/safe@0:ended@66ms[_UISystemGestureGateGestureRecognizer=possible]" +
                                             "(type=direct,r=21.0,gate=possible@0>ended@168)")
        XCTAssertEqual(grouped.map(\.gate), ["ended"])
        XCTAssertEqual(grouped.map(\.touchType), ["direct"])
        XCTAssertEqual(TouchWatchText.entries(Self.tabTap48958881115).map(\.gate),
                       ["possible", "possible", "possible", "possible", "possible", "ended"])
        XCTAssertEqual(TouchWatchText.entries(Self.returnTap379).map(\.gate), ["absent"])
    }

    func testTheCountsAreReadAfterTheCaret() {
        let c = TouchWatchText.counts("downs=1:ups=1:uikit=#1 1,2/active/safe@0:ended@66ms[]~app.didBecomeActive@5^taps=7,ended=5,cancelled=1")
        XCTAssertEqual(c?.taps, 7)
        XCTAssertEqual(c?.ended, 5)
        XCTAssertEqual(c?.cancelled, 1)
        XCTAssertNil(TouchWatchText.counts(Self.tabTap48958881115), "the captures' watcher had no counts")
        XCTAssertEqual(TouchWatchText.entries("downs=0:uikit=^taps=0,ended=0,cancelled=0").count, 0)
    }

    // The review of 2026-12-14, S2: a tap's own touch is the first at its point whose down came at or after the tap was asked
    // for (the runner's system uptime, the clock of the watcher's downs), not the first numbered after the last touch a check
    // took, which an unseen tap or a drag at the same point could shift.

    static let unseenThenSamePoint = "#1 100,200/active/safe@5000:ended@66ms[]|#2 100,200/active/safe@9000:ended@66ms[]"

    /// The first tap's check saw no entry (it was written late); the second tap, at the same point, was asked for at 8950.
    func testAnUnseenTapThenATapAtTheSamePointTakesTheLaterTouch() {
        guard case .lifted(let t) = TouchWatchText.classify(Self.unseenThenSamePoint, since: 8_950, at: CGPoint(x: 100, y: 200)) else {
            return XCTFail("not lifted")
        }
        XCTAssertEqual(t.seq, 2, "the earlier, unseen tap's touch was taken for this one")
        XCTAssertEqual(TouchWatchText.classify("#1 100,200/active/safe@5000:ended@66ms[]", since: 8_950, at: CGPoint(x: 100, y: 200)),
                       .unseen, "a touch from before the tap was taken while the tap's own was not yet written")
    }

    static let dragBetween = "#1 100,200/active/safe@5000:ended@66ms[]|" +
        "#2 100,200/active/safe@7000:cancelled@900ms{app=active,moves=14}[_UISystemGestureGateGestureRecognizer=ended]" +
        "(type=direct,r=20.0,gate=possible@0>ended@880)|" +
        "#3 100,200/active/safe@9000:ended@66ms[]"

    /// A tap checked (#1), then a drag from the same point that UIKit cancelled (#2, not through tap()), then a tap there.
    func testADragAtThePointBetweenTwoTapsIsNotTheSecondTap() {
        guard case .lifted(let t) = TouchWatchText.classify(Self.dragBetween, since: 8_950, at: CGPoint(x: 100, y: 200)) else {
            return XCTFail("the drag's cancel was taken for the tap's touch")
        }
        XCTAssertEqual(t.seq, 3, "another touch at the point was taken for the tap's")
    }
}
