# Step 2's native controls: a lost switch tap, the evidence so far (2026-12-11)

`Step2ScreenUITests.testTheSwitchesAndTheMarginChange` failed twice on heads that did not change step 2's switches:
"Sundown alerts did not change from 1" (app run 48810788822 attempt 1, app-record-small bdc5109; once before on a
record-screen plant head). Decision so far: evidence first (the UIKit touch watcher, branch `app-lost-tap`); no change
to the controls' touch handling and no press-loop test yet. This branch adds only the frame's probe to the failure messages
of the test's assertions after a tap on a native control.

## 1. What the failing run shows (read and observed)

- The activity log (`test.log`, the test's lines): the panel exists at t=11.37 s, the switch at t=12.50 s, the tap at its
  centre (350.5, 189.0) at t=12.68 s, then the value read about 19 times until t=18.23 s, still "1".
- The Synthesized Event attachment is one tap: down at (350.5, 189.0), up 0.05 s later at the same point.
- The screen recording (10 frames a second): the panel drawn and still from about 10.4 s of the recording; the switch ON
  and unchanged in every frame from 12.6 to 13.8 s, the tap point on it. The panel has no opening animation.
- The failure message carried no probe, so nothing says whether Compose saw a down, an up or a cancel. Hence this branch.

## 2. Compose 1.12.2's touch handling over a native view (read, from `ui-iossimulatorarm64-1.12.2-sources.jar`)

- **The default mode is cooperative, 150 ms.** `viewinterop/UIKitInteropProperties.ios.kt:65`:
  `interactionMode: UIKitInteropInteractionMode? = UIKitInteropInteractionMode.Cooperative()`;
  `viewinterop/UIKitInteropInteractionMode.ios.kt:49-50`: `class Cooperative(val delayMillis: Int = DefaultDelayMillis)`;
  `:74`: `const val DefaultDelayMillis = 150`. Step 2's controls pass only `isNativeAccessibilityEnabled`, so they run it.
- **Compose's recogniser holds the touch back from the native view.** `window/InputViews.ios.kt:135`:
  `cancelsTouchesInView = true`; `:139`: `delaysTouchesBegan = true`.
- **A down over a cooperative interop view** (`:166-170`): Compose gets the down (`startTouchesEvent`, state possible) and
  the delay is scheduled.
- **The delay running out** (`:401-411`, `scheduleTouchesFailureIfNeeded`): `cancelAllTrackedTouches()`, after which the
  touch is the native view's.
- **A lift before the delay** (`:216-262`): with the recogniser still possible and the touch over the interop view
  (`hasHitTestResult`), `touchesEnded` takes the same `cancelAllTrackedTouches()` (`:255-262`: the recogniser's state set
  to cancelled, Compose told the touches were cancelled, the delay's job cancelled). Compose sees a cancel, not an up.
- **What reaches the switch then is not in this source.** Whether UIKit hands the held begin and end to the `UISwitch`
  rests on UIKit and on `CMPGestureRecognizer` (Objective-C, not in the jar).
- **So the delay alone does not explain the loss.** The test's taps are 0.05 s, inside the delay, and the same test passed
  in every earlier run (for example app 48248471263 on d52d322 and app 48217754201 on f281e42), toggling both switches
  twice each: a lift before the delay is normally delivered. (Inferred that those runs' taps were also 0.05 s: the same
  XCUITest call; their event attachments were not decoded.)
- **The open guess, not shown:** `InputViews.ios.kt:227-235`, where another recogniser is tracking touches at the time
  (`isHigherPriorityGestureTrackingTouches`) and the touches were untracked or their moves suppressed: all tracked
  touches are cancelled there too.

## 3. What the UIKit touch watcher would see (inferred from UIKit's rules and `app-lost-tap`'s watcher)

- **It sees the touch.** `delaysTouchesBegan` delays delivery to the hit-tested view only; every gesture recogniser on that
  view and its ancestors still gets the touches as they happen. The watcher is a recogniser on the window, an ancestor of
  everything, so its `touchesBegan` and `touchesEnded` run for this tap whatever Compose's recogniser holds back.
- **Its line** (`UiKitTouchLog`, after `:uikit=` in the probe's `touches` entry): `x,y/active|inactive/inset|safe:phase@ms[Class=state,…]`, the
  recognisers being `touch.gestureRecognizers` as the touch ended, the watcher left out. For this tap it would read
  `350,189/active/safe:ended@50ms[…]` (or `cancelled@…`), and the list is the evidence:
  - Compose's touches recogniser (`TouchesGestureRecognizer`, a `CMPGestureRecognizer`) and its state: `cancelled` is the
    early-lift path above; a `began` or `changed` beside it from another recogniser would point at `:227-235`.
  - The switch's own recognisers, if UIKit attached the touch to the switch at all: their absence would say the touch
    never got as far as the switch; their presence with `failed` or `cancelled` would say it did and was refused there.
  - A passing tap's line, from the same test, is the comparison: the two should differ in exactly one of these.
- **What it cannot show:** whether UIKit called the switch's own `touchesBegan`/`touchesEnded` (a view, not a recogniser),
  so the switch's value staying unchanged remains the only direct evidence of a lost tap.
