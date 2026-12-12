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

**Which path cancelled it (read, then inferred):** by my reading of Compose 1.12.2's source (not a list Compose documents;
the narrowing below to (d) or (e) holds only if this list is complete), Compose's iOS recogniser cancels a still-"possible"
touch in five places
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

## 4. Option A built (the planner's go, 2026-12-11)

- **The watcher:** `iosApp/ForagerApp/TouchWatch.swift` (`#if DEBUG` only), a `UIGestureRecognizer` on the window, installed
  only when `UiKitTouchWatch.requested` is true, which only `frameTestMode` sets (under the probe, in a debug build, as the
  probe already asserts). Swift, because Kotlin/Native does not expose UIKit's recogniser-subclass methods (the first build
  in Kotlin did not compile: `touchesBegan` "overrides nothing").
- **It logs** each touch's down (point, the app's active state, whether the point lies in a safe-area inset), and where it
  ends or is cancelled, the time from its down and the recognisers attached to the touch (class and state); the last three
  touches join the probe's touch line as `:uikit=…`, so every failure message that prints `touches` carries it.
- **It cannot change delivery:** `cancelsTouchesInView`, `delaysTouchesBegan`, `delaysTouchesEnded` are false; it never sets
  a state, so it stays `.possible`: it never begins or recognises; `canPrevent` and `canBePrevented` are false. Compose's
  recogniser cancels its touches for another recogniser only when that one is ongoing, began or changed
  (`InputViews.ios.kt:294` to `:298`); this one never is, so it cannot itself become cancel path (d).
- **Reading the next loss (inference about UIKit, not documented behaviour):** Compose's root saw a consumed lift (`consumedUps`) and UIKit's line says `ended` with a
  recogniser in `began`/`ended` (a system one, by class): path (d), and its name. UIKit's line says `cancelled`: path (e),
  UIKit cancelled the touch itself. `inactive` at the down: the app was not in front. An empty recogniser list is not proof
that none was involved: a recogniser that already finished may no longer be attached to the touch when it ends.
- **Tests:** `UiKitTouchWatchTest`: the log's text, the last touches kept, an open touch, and that only the probe asks for
  the watcher (a launch without the probe leaves `requested` false).

## 5. A second lost tap (app 48771075973, app-record-small cd4012f5), for the record

`Step2PanelPixelsUITests.testTheStripsTextUnderThePanelIsAsUnderOneLayer`, "no 'Back by …' after +1 h"; probe
`touches=downs=2:ups=1:consumedUps=1:lastDown=109,158`: the second touch, the +1 h tap in step 2's panel, ended as a cancel,
the same shape as the first. **Read:** "+1 h" is a Compose `TextButton` (`step2/Step2Views.kt:173`), not one of step 2's
native controls (those are the switches and the segmented control, `step2/NativeControls.kt:110`, `:135`, `:165`, lower in
the panel). **Inferred** from the panel's layout in step 2's screenshots: no native control lies at (109, 158), so cancel
path (a) is not in play there; (109, 158) is inside the portrait safe area (top inset 62, side insets 0), not in an inset.
So the inset is not the common factor; (d) or (e) remain, and the watcher is to name which.

## 6. The second review's items (2026-12-11), before the second full check

- **S1:** the watcher now fails (`.failed`) once a sequence's last touch has ended or been cancelled, after logging, so its
  lifecycle is a normal recogniser's: UIKit calls `reset()` after a terminal state and the next sequence starts from
  `.possible`. I did not find Apple documenting that a recogniser left in `.possible` is reset when its touches end, so I
  did not rely on it. `.failed` is not `.began` or `.changed`, so Compose's recogniser does not take it for another
  recogniser that began (`InputViews.ios.kt:294` to `:298`), and failing cancels no touches (`cancelsTouchesInView` is false,
  and cancelling belongs to recognising, not failing).
- **S3:** inside UIKit's touch dispatch the watcher writes only its plain log; the probe's Compose state is written on the
  main queue's next turn (`dispatch_async`).
- **M1:** `UiKitTouchWatchTest` resets the watcher before each test too. **M2:** the altitude-window test uses distinct
  widths (77 + 80 = 157 against "Alt unavailable" 150), so a wrong sum goes red.
- **The visible release change the reviewer noticed:** the altitude's window is now the widest of the unit's widest heights
  with its label and "Alt unavailable" (it was "-00000 ft"), so in a narrow strip the windows reach the squeeze sooner. That
  is Android's window (`ui/availability/CompassStripWindows.kt:47` to `:52`, `widestPx = maxOf(value, widthOf(ELEVATION_UNAVAILABLE_TEXT))`).
  The landscape strip is sized from the altitude as drawn (`FrameStripReadouts.kt`, the need at `rememberCornerStripNeed`), as
  Android's need is (`CompassStripMeasurement.kt:150`), while the row asks for the altitude's window (`StripReadoutLine`), so
  yes, the row can ask for more than the strip was sized for; then the squeeze tightens the dots' gaps from 8 to 4 and, past
  that, shrinks each window to what it shows (`squeezeStripWindows`), which by construction fits what the strip was sized
  for. Android's line does the same (its H7 squeeze, `CompassStripWindows.kt`, `squeezeStripWindows`).
