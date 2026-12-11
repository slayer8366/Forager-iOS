# The lost tap beside the landscape sheet (app 48713770369, a3db60ee): evidence and options (2026-12-11)

## 1. What happened to the third touch

**Observed** (app-ui log; the Synthesized Event attachment): the test tapped (58.5, 100) for 0.05 s at t 26.84 s; the app
answered idle 0.45 s later; for 5 s the sheet stayed. The probe: `sheetTouch=none` (the touch was beside the 640 pt sheet, so
the scrim's own box had it, not the sheet host's reader) and `touches=downs=3:ups=2:consumedUps=1:lastPressMs=67:lastDown=58,100`:
three downs in the test (the Journal tab, the row, this one), two plain lifts, one lift already consumed. `lastPressMs` is
the previous tap's (it is set on plain lifts only).

**Read** (Compose 1.12.2): the root's log reads every event in the Initial pass, before any child, and counts a lift that is
already consumed there separately. A cancel reaches pointer input as a synthetic event whose lift is consumed from the start
(`ui/input/pointer/SuspendingPointerInputFilter.kt`, `onCancelPointerInput`: `pressed = false`, `isInitiallyConsumed =
old.pressed`). Nothing in the app consumes in the Initial pass above the root.

**Inferred:** the third touch ended in a **cancel**, not in nothing: Compose's iOS input cancelled it.

**Which path cancelled it (read, then inferred):** Compose's iOS recogniser cancels a still-"possible" touch in five places
(`ui/window/InputViews.ios.kt`): (a) the lift on a touch whose UIKit hit test found a native subview (`:216` to `:247`);
(b) a touch that began on a cooperative interop view, after its delay (`:401` to `:411`); (c) Compose's own back-swipe
recogniser (`:275`); (d) any other recogniser beginning while Compose's is "possible" (`:294` to `:298`); (e) UIKit's own
`touchesCancelled` (`:249`). (a) and (b): the only interactive native views in the app are step 2's controls
(`step2/NativeControls.kt:53`), not on screen here; the Journal sheet's map is non-interactive (`map/IosMapView.kt:45` to
`:51` in maplibre-compose). (c): the back recognisers are enabled only while a navigation-event handler is
(`navigationevent/UIKitNavigationEventInput.ios.kt:111` to `:121`), and the app registers none (no `BackHandler` or
`NavigationEventHandler` in `app/src`). That leaves (d) or (e): a recogniser outside Compose (the system's edge-gesture gate,
for instance) or the system cancelling the touch. Not told apart by this run. One fact stands out: x 58.5 is inside the left
safe-area inset (62 pt in landscape), the only one of the five lost taps so far that was.

## 2. A cancel counted as a tap? Not safe; options instead of a build

- **UIKit:** a `UIControl` ends tracking on `touchesCancelled` and sends `.touchCancel`, never its action. **Android:** a
  view's `ACTION_CANCEL` clears the press and never clicks; Compose's `clickable` emits `PressInteraction.Cancel`. Both
  platforms: a cancel is never a tap.
- Compose does not say why it cancelled, so a rule "a cancel within the tap window without movement is a tap" would also fire
  on a real system cancel the person did not mean as a tap: Notification Centre or Control Centre pulled from an edge, an
  incoming call's banner, the app leaving the front mid-tap. The safe rule is not clear; nothing built.
- **Options:** (A) evidence first, test mode only: a passive recogniser on the window (`cancelsTouchesInView = false`, no
  delays) that logs each touch's phases and, at a cancel, the recognisers attached to it (`UITouch.gestureRecognizers`, class
  and state), so the next loss names what cancelled it. (B) If it is the system's edge gate in the inset: the frame's own
  rule already keeps controls inside the safe area; the Journal's test taps the scrim inside the inset, where a finger meets
  the system's edge gestures; tapping beside the sheet inside the safe area (x at least the inset plus 16) is the test-side
  change, the product unchanged. (C) A product rule counting cancels as taps: rejected above.

## 3. Also on this branch (the two owed small items)

The probe's strip text is built only while probing; the altitude window per unit as Android's (`CompassStripWindows.kt:34`
to `:52`), and the landscape need measuring the altitude as drawn (`CompassStripMeasurement.kt:150`).
