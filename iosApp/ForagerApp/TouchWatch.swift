// Option A for the lost taps (docs/audits/2026-12-11-lost-tap-ios.md): a recogniser on the window that only listens, in a
// Debug build only, installed only when the Kotlin side asked for it (UiKitTouchWatch.requested, set by the UI tests' probe).
// It reports each touch's phases and, where a touch ends or is cancelled, the recognisers attached to it (class and state).
// It cannot change delivery: it cancels no touches in views, delays nothing, never begins or recognises (it goes from
// .possible to .failed when a sequence's last touch ends), and neither prevents nor can be prevented, so Compose's recogniser
// never sees it ongoing (InputViews.ios.kt:294 to :298).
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

    init(window: UIWindow) {
        self.window = window
        super.init(target: nil, action: nil)
        cancelsTouchesInView = false
        delaysTouchesBegan = false
        delaysTouchesEnded = false
    }

    private func millis(_ touch: UITouch) -> Int64 { Int64(touch.timestamp * 1000) }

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
            UiKitTouchWatch.shared.began(id: Int64(touch.hash), x: Double(p.x), y: Double(p.y), atMillis: millis(touch),
                                         active: active, inInset: inInset)
        }
    }

    override func touchesMoved(_ touches: Set<UITouch>, with event: UIEvent) {
        super.touchesMoved(touches, with: event)
        for touch in touches where held.contains(touch.hash) {
            moves[touch.hash, default: 0] += 1
            lastMoveAt[touch.hash] = touch.timestamp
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
        }
        // After logging: fail once the sequence's last touch is gone, a terminal state, so UIKit calls reset() and the next
        // sequence starts from .possible. .failed is not .began or .changed, so Compose's recogniser does not take it for
        // another recogniser that began (InputViews.ios.kt:294 to :298), and failing cancels no touches.
        if held.isEmpty { state = .failed }
    }

    override func reset() {
        super.reset()
        held.removeAll()
        downAt.removeAll(); moves.removeAll(); lastMoveAt.removeAll(); viewAtDown.removeAll()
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
#endif
