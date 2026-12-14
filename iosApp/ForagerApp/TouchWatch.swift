// Option A for the lost taps (docs/audits/2026-12-11-lost-tap-ios.md): a recogniser on the window that only listens, in a
// Debug build only, installed only when the Kotlin side asked for it (UiKitTouchWatch.requested, set by the UI tests' probe).
// It reports each touch's phases and, where a touch ends or is cancelled, the recognisers attached to it (class and state).
// It cannot change delivery: it cancels no touches in views, delays nothing, never begins or recognises (it goes from
// .possible to .failed when a sequence's last touch ends), and neither prevents nor can be prevented, so Compose's recogniser
// never sees it ongoing (InputViews.ios.kt:294 to :298).
//
// T3 (the audit's section 11): each touch's type and major radius at its down, and the system gesture gate's state over the
// touch. The gate is observed passively only: no target, delegate or KVO is added to it (KVO would swap the private object's
// class, which could change how it behaves). Instead the watcher keeps weak references to the gates attached to the touch at
// its down and reads their `state`: at each of the touch's own events (began, each move, ended or cancelled), and once per
// frame from a display link of its own that runs only while a touch is held, so a gate that changes while the finger is still
// (moves=0, as in the lost taps) is seen within a frame. Reading `state` changes nothing.
#if DEBUG
import UIKit
import UIKit.UIGestureRecognizerSubclass
import ForagerApp

final class PassiveTouchWatch: UIGestureRecognizer {
    private weak var window: UIWindow?
    /// The touches this sequence still holds: when the last ends or is cancelled the recogniser fails, so UIKit resets it
    /// as it resets any recogniser that reached a terminal state (the review's S1).
    private var held = Set<Int>()
    /// Per held touch: its down's event time, and the moves seen since (count, last move's event time), so a cancel can say
    /// whether anything came between the down and it, and when the cancel's own event was stamped against when it arrived.
    private var downAt = [Int: TimeInterval](), moves = [Int: Int](), lastMoveAt = [Int: TimeInterval]()
    /// Per held touch: its view's class at the down, so a cancel's `noView` tells "UIKit cleared it" from "never had one".
    private var viewAtDown = [Int: String]()
    /// Per held touch (T3): the system gesture gates attached to it at its down, held weakly, read and never touched.
    private var gates = [Int: [Weak]]()
    private final class Weak { weak var recognizer: UIGestureRecognizer?; init(_ r: UIGestureRecognizer) { recognizer = r } }
    /// T3's sampler while a touch is held; its target is a proxy holding this watcher weakly (a display link keeps its target).
    private var sampler: CADisplayLink?

    init(window: UIWindow) {
        self.window = window
        super.init(target: nil, action: nil)
        cancelsTouchesInView = false
        delaysTouchesBegan = false
        delaysTouchesEnded = false
    }

    private func millis(_ touch: UITouch) -> Int64 { Int64(touch.timestamp * 1000) }

    private static func isGate(_ r: UIGestureRecognizer) -> Bool { "\(type(of: r))".contains("SystemGestureGate") }

    private static func typeName(_ t: UITouch.TouchType) -> String {
        switch t {
        case .direct: return "direct"
        case .indirect: return "indirect"
        case .pencil: return "pencil"
        case .indirectPointer: return "pointer"
        @unknown default: return "type\(t.rawValue)"
        }
    }

    /// The gates' states for a held touch: "absent" if none was attached at the down, "gone" for one released since, several
    /// joined by "/".
    private func gateState(_ h: Int) -> String {
        let attached = gates[h] ?? []
        if attached.isEmpty { return "absent" }
        return attached.map { (w: Weak) -> String in
            guard let r = w.recognizer else { return "gone" }
            return PassiveTouchWatch.name(r.state)
        }.joined(separator: "/")
    }

    private func reportGate(_ h: Int, atMillis: Int64) {
        UiKitTouchWatch.shared.gate(id: Int64(h), state: gateState(h), atMillis: atMillis)
    }

    fileprivate func sample() {
        let now = Int64(ProcessInfo.processInfo.systemUptime * 1000)
        for h in held { reportGate(h, atMillis: now) }
    }

    private func startSampling() {
        guard sampler == nil else { return }
        let link = CADisplayLink(target: SamplerProxy(self), selector: #selector(SamplerProxy.tick(_:)))
        link.add(to: .main, forMode: .common)
        sampler = link
    }

    private func stopSampling() {
        sampler?.invalidate()
        sampler = nil
    }

    override func touchesBegan(_ touches: Set<UITouch>, with event: UIEvent) {
        super.touchesBegan(touches, with: event)
        guard let window = window else { return }
        let active = UIApplication.shared.applicationState == .active
        let inset = window.safeAreaInsets, size = window.bounds.size
        for touch in touches {
            let p = touch.location(in: window)
            let inInset = p.x < inset.left || p.y < inset.top || p.x > size.width - inset.right || p.y > size.height - inset.bottom
            held.insert(touch.hash)
            downAt[touch.hash] = touch.timestamp
            viewAtDown[touch.hash] = touch.view.map { "\(type(of: $0))" } ?? "noView"
            moves[touch.hash] = 0
            gates[touch.hash] = (touch.gestureRecognizers ?? []).filter { PassiveTouchWatch.isGate($0) }.map { Weak($0) }
            UiKitTouchWatch.shared.began(id: Int64(touch.hash), x: Double(p.x), y: Double(p.y), atMillis: millis(touch),
                                         active: active, inInset: inInset, touchType: Self.typeName(touch.type),
                                         majorRadius: Double(touch.majorRadius))
            reportGate(touch.hash, atMillis: millis(touch))
        }
        if !held.isEmpty { startSampling() }
    }

    override func touchesMoved(_ touches: Set<UITouch>, with event: UIEvent) {
        super.touchesMoved(touches, with: event)
        for touch in touches where held.contains(touch.hash) {
            moves[touch.hash, default: 0] += 1
            lastMoveAt[touch.hash] = touch.timestamp
            reportGate(touch.hash, atMillis: millis(touch))
        }
    }

    override func touchesEnded(_ touches: Set<UITouch>, with event: UIEvent) {
        super.touchesEnded(touches, with: event)
        end(touches, cancelled: false, event: event)
    }

    override func touchesCancelled(_ touches: Set<UITouch>, with event: UIEvent) {
        super.touchesCancelled(touches, with: event)
        end(touches, cancelled: true, event: event)
    }

    private func end(_ touches: Set<UITouch>, cancelled: Bool, event: UIEvent) {
        for touch in touches {
            // The gate's state at this end, written before the end closes the touch's entry (T3).
            if held.contains(touch.hash) { reportGate(touch.hash, atMillis: millis(touch)) }
            let names = (touch.gestureRecognizers ?? []).filter { $0 !== self }.map { "\(type(of: $0))=\(Self.name($0.state))" }
            // At a cancel (the next step from the third lost tap): the app's state; the touch's view's class at the down, and
            // now with whether it is still in a window; the tap count. (Its phase at a cancel is always "cancelled", so not
            // written; the moves stand for what came between.)
            var detail = ""
            if cancelled {
                let app: String
                switch UIApplication.shared.applicationState {
                case .active: app = "active"
                case .inactive: app = "inactive"
                case .background: app = "background"
                @unknown default: app = "state\(UIApplication.shared.applicationState.rawValue)"
                }
                let view = touch.view.map { "\(type(of: $0))/\($0.window == nil ? "noWindow" : "inWindow")" } ?? "noView"
                let h = touch.hash, down = downAt[h] ?? touch.timestamp
                detail = "app=\(app),viewDown=\(viewAtDown[h] ?? "unknown"),view=\(view),taps=\(touch.tapCount)"
                // Between the down and the cancel: the moves seen (0: the last phase seen was the down) and the last one's time
                // from the down; the cancel event's own stamp from the down (evMs); how long after its stamp the cancel
                // reached this recogniser (lagMs). A lift that reached the system and was turned into a cancel would carry
                // about the lift's time; a stuck touch cancelled later, the later time.
                let ms: (TimeInterval) -> Int = { Int(($0 * 1000).rounded()) }
                let last = lastMoveAt[h].map { "\(ms($0 - down))" } ?? "none"
                let lag = ms(ProcessInfo.processInfo.systemUptime - event.timestamp)
                detail += ",moves=\(moves[h] ?? 0),lastMoveMs=\(last),evMs=\(ms(event.timestamp - down)),lagMs=\(lag)"
            }
            UiKitTouchWatch.shared.ended(id: Int64(touch.hash), cancelled: cancelled, atMillis: millis(touch), recognizers: names,
                                         detail: detail)
            held.remove(touch.hash)
            downAt[touch.hash] = nil; moves[touch.hash] = nil; lastMoveAt[touch.hash] = nil; viewAtDown[touch.hash] = nil
            gates[touch.hash] = nil
        }
        if held.isEmpty { stopSampling() }
        // After logging: fail once the sequence's last touch is gone, a terminal state, so UIKit calls reset() and the next
        // sequence starts from .possible. .failed is not .began or .changed, so Compose's recogniser does not take it for
        // another recogniser that began (InputViews.ios.kt:294 to :298), and failing cancels no touches.
        if held.isEmpty { state = .failed }
    }

    override func reset() {
        super.reset()
        held.removeAll()
        downAt.removeAll(); moves.removeAll(); lastMoveAt.removeAll(); viewAtDown.removeAll()
        gates.removeAll()
        stopSampling()
    }

    override func canPrevent(_ preventedGestureRecognizer: UIGestureRecognizer) -> Bool { false }

    override func canBePrevented(by preventingGestureRecognizer: UIGestureRecognizer) -> Bool { false }

    private static func name(_ s: UIGestureRecognizer.State) -> String {
        switch s {
        case .possible: return "possible"
        case .began: return "began"
        case .changed: return "changed"
        case .ended: return "ended"
        case .cancelled: return "cancelled"
        case .failed: return "failed"
        @unknown default: return "state\(s.rawValue)"
        }
    }

    /// The app's and the scene's activation changes, at system uptime (the clock of each touch's down time, `UITouch.timestamp`),
    /// into the same log.
    private static var observing = false
    private static func observeActivation() {
        guard !observing else { return }
        observing = true
        let centre = NotificationCenter.default
        let names: [(Notification.Name, String)] = [
            (UIApplication.willResignActiveNotification, "app.willResignActive"),
            (UIApplication.didBecomeActiveNotification, "app.didBecomeActive"),
            (UIScene.willDeactivateNotification, "scene.willDeactivate"),
            (UIScene.didActivateNotification, "scene.didActivate"),
        ]
        for (name, label) in names {
            centre.addObserver(forName: name, object: nil, queue: .main) { _ in
                UiKitTouchWatch.shared.event(name: label, atMillis: Int64(ProcessInfo.processInfo.systemUptime * 1000))
            }
        }
    }

    /// Installs the watcher on [view]'s window once it has one, if the Kotlin side asked for it; tries for up to 10 s.
    static func installWhenAsked(from view: UIView, tries: Int = 40) {
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.25) {
            guard UiKitTouchWatch.shared.requested else {
                if tries > 0 { installWhenAsked(from: view, tries: tries - 1) }
                return
            }
            guard let window = view.window else {
                if tries > 0 { installWhenAsked(from: view, tries: tries - 1) }
                return
            }
            if !(window.gestureRecognizers ?? []).contains(where: { $0 is PassiveTouchWatch }) {
                window.addGestureRecognizer(PassiveTouchWatch(window: window))
                observeActivation()
            }
        }
    }
}
/// The display link's target (it keeps its target strongly): holds the watcher weakly, and stops the link if the watcher is gone.
private final class SamplerProxy: NSObject {
    private weak var watch: PassiveTouchWatch?
    init(_ watch: PassiveTouchWatch) { self.watch = watch }
    @objc func tick(_ link: CADisplayLink) {
        guard let watch = watch else { link.invalidate(); return }
        watch.sample()
    }
}
#endif
