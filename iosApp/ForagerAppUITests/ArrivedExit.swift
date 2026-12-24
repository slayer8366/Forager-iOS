// The X on "Arrived" (app 50727466031 on 688eb5a: the card was first looked at 9.4 s after the tap was asked for, past the
// test's own deadline and past the hold's end, and the failure said the X did nothing). The judgement of the looks at the
// card after the Exit tap, on the runner's system uptime (the clock of the watcher's downs and of the record probe's
// heldAtMs): a look counts only if it ended before the cutoff, 1 s before the hold's end; if the first look ended after it,
// nothing can be judged and the failure says so, never that the X did nothing. Only reads; nothing is tapped again.
import Foundation

/// One look at the card after the Exit tap: when its query began and ended (runner uptime, ms) and whether the card was gone.
struct CardLook: Equatable {
    let start: Int
    let end: Int
    let gone: Bool
}

enum ArrivedExitVerdict: Equatable {
    /// The card was seen gone by a look that ended before the cutoff, at [goneAt].
    case ended(goneAt: Int)
    /// The first look ended at or after the cutoff: whether the X or the hold closed the card cannot be told.
    case couldNotLook(String)
    /// Every look that ended before the cutoff saw the card.
    case didNotEnd(String)
}

enum ArrivedExit {
    /// The hold timer's lateness on the app's side, and a look's own time, are covered by ending the judgement this early.
    static let slackMillis = 1_000

    static func cutoff(heldAt: Int, holdMs: Int) -> Int { heldAt + holdMs - slackMillis }

    /// Whether a snapshot of the card counts as "Arrived" seen: its distance reads "Arrived" and the record probe in the same
    /// snapshot already carries the hold's stamp (app 51421696812: a snapshot 0.2 s after the arriving fix read "Arrived"
    /// with heldAtMs -1, the stamp still on its way to the probe, and the margin could not be measured).
    static func seen(distance: String?, heldAt: Int?) -> Bool {
        distance == "Arrived" && (heldAt ?? -1) >= 0
    }

    /// Every time the judgement uses, absolute and from the ask: the ask, the tap's down, the first look, the hold's start and
    /// end, the cutoff.
    static func timeline(askedAt: Int, down: Int?, looks: [CardLook], heldAt: Int?, holdMs: Int?) -> String {
        func at(_ t: Int) -> String { "\(t) (\(t - askedAt >= 0 ? "+" : "")\(t - askedAt) ms)" }
        func state(_ l: CardLook) -> String { l.gone ? "gone" : "shown" }
        var parts = ["asked \(askedAt)", "down \(down.map { at($0) } ?? "none")"]
        if let first = looks.first, let last = looks.last {
            parts.append("first look \(at(first.start))-\(at(first.end)) \(state(first))")
            parts.append("\(looks.count) look(s), last \(at(last.end)) \(state(last))")
        } else {
            parts.append("no look")
        }
        if let heldAt, heldAt >= 0, let holdMs {
            parts.append("hold started \(at(heldAt))")
            parts.append("hold ends \(at(heldAt + holdMs))")
            parts.append("cutoff \(at(cutoff(heldAt: heldAt, holdMs: holdMs)))")
        } else {
            parts.append("hold started \(heldAt.map { String($0) } ?? "none") (no stamp), hold \(holdMs.map { String($0) } ?? "none") ms")
        }
        return parts.joined(separator: ", ")
    }

    static func verdict(askedAt: Int, down: Int?, looks: [CardLook], heldAt: Int, holdMs: Int) -> ArrivedExitVerdict {
        let c = cutoff(heldAt: heldAt, holdMs: holdMs)
        let times = timeline(askedAt: askedAt, down: down, looks: looks, heldAt: heldAt, holdMs: holdMs)
        guard let first = looks.first, first.end < c else {
            return .couldNotLook("could not look before the hold's end: " + times)
        }
        if let gone = looks.first(where: { $0.gone && $0.end < c }) {
            return .ended(goneAt: gone.end)
        }
        return .didNotEnd("the X did not end Arrived at once: the card was shown at every look that ended before the cutoff; " + times)
    }
}
