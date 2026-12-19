// T1 (docs/audits/2026-12-11-lost-tap-ios.md, section 11): reading the UIKit touch watcher's text from the probe, so a tap
// helper can say which touch was its own and how it ended. The text is UiKitTouchLog's (app/src/iosMain/.../UiKitTouchWatch.kt):
// entries "#n x,y/active/safe@down:phase@ms{detail}[recognisers](group)" joined by "|", then "~events", then "^counts".
// The older watcher (RECORD -379) wrote no "#n " and no "@down"; both are read. Nothing here retries anything.
import Foundation
import CoreGraphics

/// One touch as the watcher wrote it.
struct WatchedTouch: Equatable {
    let seq: Int?
    let x: Int, y: Int
    /// "ended", "cancelled" or "open".
    let phase: String
    /// The time from the down to the end, if it ended.
    let ms: Int?
    let recognizers: [String]
    /// The group after the recognisers (T3): "type=..,r=..,gate=state@ms>..", empty when the watcher wrote none.
    let group: String
    /// The entry as written.
    let raw: String

    /// The system gesture gate's last state: from the group's timeline if written, else from the recognisers attached at the
    /// end (several joined by "/"), else "absent".
    var gate: String {
        if let timeline = groupField("gate"), let last = timeline.split(separator: ">").last {
            return String(last.split(separator: "@").first ?? last)
        }
        let states = recognizers.compactMap { r -> String? in
            let kv = r.split(separator: "=", maxSplits: 1).map(String.init)
            return kv.count == 2 && kv[0].contains("SystemGestureGate") ? kv[1] : nil
        }
        return states.isEmpty ? "absent" : states.joined(separator: "/")
    }

    var touchType: String? { groupField("type") }

    private func groupField(_ key: String) -> String? {
        for part in group.split(separator: ",") {
            let kv = part.split(separator: "=", maxSplits: 1).map(String.init)
            if kv.count == 2 && kv[0] == key { return kv[1] }
        }
        return nil
    }
}

/// How a tap's own touch ended, as the watcher saw it.
enum TapOutcome: Equatable {
    case lifted(WatchedTouch)
    case cancelled(WatchedTouch)
    case open(WatchedTouch)
    case unseen
}

enum TouchWatchText {
    /// The watcher's part of a probe's `touches` value (after ":uikit="), or the text itself if it is the watcher's alone.
    static func uikit(_ text: String) -> String {
        if let r = text.range(of: ":uikit=") { return String(text[r.upperBound...]) }
        if text.hasPrefix("uikit=") { return String(text.dropFirst("uikit=".count)) }
        return text
    }

    private static let entryPattern = try! NSRegularExpression(pattern:
        #"^(?:#(\d+) )?(-?\d+),(-?\d+)/[a-z]+/[a-z]+(?:@\d+)?:(open|ended|cancelled)(?:@(-?\d+)ms)?(?:\{[^}]*\})?(?:\[([^\]]*)\])?(?:\(([^)]*)\))?$"#)

    /// The entries, in the order written (oldest first).
    static func entries(_ text: String) -> [WatchedTouch] {
        var body = uikit(text)
        if let caret = body.lastIndex(of: "^") { body = String(body[..<caret]) }
        if let tilde = body.firstIndex(of: "~") { body = String(body[..<tilde]) }
        return body.split(separator: "|").compactMap { part in
            let raw = String(part)
            let ns = raw as NSString
            guard let m = entryPattern.firstMatch(in: raw, range: NSRange(location: 0, length: ns.length)) else { return nil }
            func group(_ i: Int) -> String? {
                let r = m.range(at: i)
                return r.location == NSNotFound ? nil : ns.substring(with: r)
            }
            guard let x = group(2).flatMap({ Int($0) }), let y = group(3).flatMap({ Int($0) }), let phase = group(4) else { return nil }
            let recognizers = (group(6) ?? "").split(separator: ",").map(String.init)
            return WatchedTouch(seq: group(1).flatMap { Int($0) }, x: x, y: y, phase: phase, ms: group(5).flatMap { Int($0) },
                                recognizers: recognizers, group: group(7) ?? "", raw: raw)
        }
    }

    /// The counts after "^" (T3), or nil where the watcher wrote none.
    static func counts(_ text: String) -> (taps: Int, ended: Int, cancelled: Int)? {
        let body = uikit(text)
        guard let caret = body.lastIndex(of: "^") else { return nil }
        var values: [String: Int] = [:]
        for part in body[body.index(after: caret)...].split(separator: ",") {
            let kv = part.split(separator: "=", maxSplits: 1).map(String.init)
            if kv.count == 2, let v = Int(kv[1]) { values[kv[0]] = v }
        }
        guard let t = values["taps"], let e = values["ended"], let c = values["cancelled"] else { return nil }
        return (t, e, c)
    }

    /// The tap's own touch (the review of 2026-12-14, S2): the first entry at [p] (the watcher writes whole points,
    /// truncated; one point either way is taken) whose down came at or after [since], the runner's system uptime in ms just
    /// before the tap was asked for. The watcher's downs are UITouch.timestamp, system uptime too; the runner and the app
    /// run on the same machine, so their uptimes are one clock (inferred, not documented by Apple). A touch from before the
    /// tap (an unseen tap's, a drag's) can never be taken for it. An entry from the older watcher has no down and counts.
    static func classify(_ text: String, since: Int, at p: CGPoint) -> TapOutcome {
        let px = Int(p.x), py = Int(p.y)
        let mine = entries(text).first { t in
            (downMillis(t).map { $0 >= since } ?? true) && abs(t.x - px) <= 1 && abs(t.y - py) <= 1
        }
        guard let t = mine else { return .unseen }
        switch t.phase {
        case "cancelled": return .cancelled(t)
        case "ended": return .lifted(t)
        default: return .open(t)
        }
    }

    private static let downPattern = try! NSRegularExpression(pattern: #"^(?:#\d+ )?-?\d+,-?\d+/[a-z]+/[a-z]+@(\d+):"#)

    /// The touch's down time as the watcher wrote it ("@down", UITouch.timestamp in ms: system uptime), or nil where the
    /// older watcher wrote none.
    static func downMillis(_ t: WatchedTouch) -> Int? {
        let ns = t.raw as NSString
        guard let m = downPattern.firstMatch(in: t.raw, range: NSRange(location: 0, length: ns.length)),
              m.range(at: 1).location != NSNotFound else { return nil }
        return Int(ns.substring(with: m.range(at: 1)))
    }

    /// The failure for a tap whose touch UIKit cancelled: what happened, and the entry as written.
    static func failureMessage(_ t: WatchedTouch) -> String {
        "touch #\(t.seq.map(String.init) ?? "?") cancelled by UIKit at \(t.ms.map(String.init) ?? "?")ms (gate=\(t.gate)); " +
            "the control was not reached: \(t.raw)"
    }
}

/// What the tap helper does after a tap's touch has been checked (the owner's ruling of 2026-12-19, "Re-tap once, logged").
enum TapDecision: Equatable {
    /// The test goes on (a lift; or open or unseen, where the test's own assertion follows).
    case pass
    /// UIKit cancelled the first touch: tap the same point once more.
    case retap(WatchedTouch)
    /// UIKit cancelled the touch of the re-tap too: the test fails, naming both.
    case fail(String)
}

/// The re-tap rule: only a touch UIKit cancelled, and only the first, is tapped again; a second cancel fails. A real
/// failure is never retried: only a cancel the watcher names leads here, and the test's own assertions are untouched.
enum TapRetap {
    /// [outcomes]: the tap's touch, then the re-tap's if there was one, in order.
    static func decide(_ outcomes: [TapOutcome]) -> TapDecision {
        // PLANT B (app-retap-plant-b): the first touch is tapped again whatever it was, not only after a named cancel.
        if outcomes.count == 1 {
            switch outcomes[0] {
            case .lifted(let t), .cancelled(let t), .open(let t): return .retap(t)
            case .unseen: return .retap(WatchedTouch(seq: nil, x: 0, y: 0, phase: "unseen", ms: nil, recognizers: [], group: "", raw: "unseen"))
            }
        }
        guard case .cancelled(let last)? = outcomes.last else { return .pass }
        guard case .cancelled(let first) = outcomes[0] else { return .pass }
        return .fail(bothCancelledMessage(first, last))
    }

    /// Takes touches from [next] (a tap and its check each) until [decide] passes or fails; [onRetap] before each re-tap.
    static func drive(_ next: () -> TapOutcome, onRetap: (WatchedTouch) -> Void) -> (retaps: Int, failure: String?, touches: Int) {
        var seen: [TapOutcome] = []
        var retaps = 0
        while true {
            seen.append(next())
            switch decide(seen) {
            case .pass: return (retaps, nil, seen.count)
            case .fail(let message): return (retaps, message, seen.count)
            case .retap(let touch):
                retaps += 1
                onRetap(touch)
            }
        }
    }

    /// [drive] over given outcomes (for the fixtures); past the last one, the touch is unseen.
    static func simulate(_ outcomes: [TapOutcome]) -> (retaps: Int, failure: String?, touches: Int) {
        var rest = outcomes[...]
        return drive({ rest.popFirst() ?? .unseen }, onRetap: { _ in })
    }

    private static func cancelText(_ t: WatchedTouch) -> String {
        "touch #\(t.seq.map(String.init) ?? "?") cancelled by UIKit at \(t.ms.map(String.init) ?? "?")ms (gate=\(t.gate))"
    }

    /// The failure when the re-tap's touch was cancelled too.
    static func bothCancelledMessage(_ first: WatchedTouch, _ second: WatchedTouch) -> String {
        "\(cancelText(first)), re-tapped once, then \(cancelText(second)); the control was not reached: \(first.raw) | \(second.raw)"
    }

    /// The log line before a re-tap.
    static func retapLine(test: String, touch: WatchedTouch, at p: CGPoint) -> String {
        "[re-tap] \(test): \(cancelText(touch)): \(touch.raw); tapping (\(Int(p.x)),\(Int(p.y))) again"
    }
}
