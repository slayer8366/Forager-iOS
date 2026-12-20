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
  ends or is cancelled, the time from its down and the recognisers attached to the touch (class and state); the last twelve
  touches, each numbered in the run (`#n`), join the probe's touch line as `:uikit=…`; since `app-probe-on-failure` every UI
  test failure carries the probe (`FrameUITestCase.record`; read only for an issue that `isFailure`, so a runtime warning before
  the failure, as CLLocationManager's in RecordScreenUITests, no longer takes the read; such an issue logs `[issue not a
  failure]`; checked by `FrameUITestCaseControlTests`, which capture the issues through the base class's seam
  `recordIntoXCTest` and assert on them, so they end "Passed"). The probe's copy lags UIKit by one main-queue turn (S3: the
  watcher publishes on the next turn), so a probe read in the same turn as a touch's end may not show that end yet (review F1).
- **It cannot change delivery:** `cancelsTouchesInView`, `delaysTouchesBegan`, `delaysTouchesEnded` are false; it goes from
  `.possible` to `.failed` when a sequence's last touch is gone (section 6, S1), so it never begins or recognises;
  `canPrevent` and `canBePrevented` are false (review F5: this line said it never sets a state). Compose's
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

## 7. The third lost tap, read through the watcher (app 48865739780, attempt 2, job 150295335154)

`RecordScreenUITests.testTheWayBackLineAndTheDistanceAreDrawn`, line 299: after `tapCentre(app, "record.return")`, no
`record.nav.card` in 5 s; the assertion has no message, so the failure carried no probe.
- **Observed:** the log shows the tap synthesised at (370, 547) at t 79.85 s, the app idle at 80.38 s, the card absent at every
  check to 85.49 s. The failure's own "App UI hierarchy" attachment (taken at the failure) holds the probe element's label,
  so the watcher's line survived there: `touches=downs=2:ups=1:consumedUps=1:lastPressMs=66:lastDown=370,547:uikit=
  370,495/active/safe:ended@66ms[…,ForagerApp_kobjc12=ended,…,_UISystemGestureGateGestureRecognizer=possible]|
  370,547/active/safe:cancelled@186ms[UIScrollViewPanGestureRecognizer=possible,ForagerApp_kobjc12=failed,
  _UIDragLiftGestureRecognizer=failed,_UIRelationshipGestureRecognizer=possible,_UIRelationshipGestureRecognizer=possible]`.
  SpringBoard's hierarchy at the failure shows no alert.
- **Read:** the watcher's `touchesCancelled` is UIKit's own cancel of the touch, delivered to every recogniser on it.
- **Inferred:** the Return tap was cancelled by UIKit itself (path (e)), 186 ms after its down, although the synthesised tap
  lifts after about 50 ms: no lift was delivered; a cancel came instead, with the app active and the point inside the safe
  area. The system edge gate was no longer attached to the touch then. What made UIKit cancel it (a view leaving the window, a
  scene change, a system gesture) is not in this evidence; the next step is to log, at a cancel, the app's state again and
  whether the touch's view is still in a window.

## 8. Review F2: the probe gate on FrameProcess's real path

Not tested through `FrameProcess` itself: constructing one makes the process-wide platform (a `CLLocationManager`) and installs
step 2's screen on the process's slots, which is what app 48784050861's record-screen test timed out after. The gate is the
one function `FrameProcess` calls (`frameProbeRequested`, `MapFrameLaunch.kt`), tested both ways, and `frameTestMode` is tested
to ask for the watcher. Holding the real path would need `FrameProcess` to take its platform and its screen installers as
parameters (a seam), a product change I did not make here.

## 9. The watcher's next fields, and what changes under the finger at Return (2026-12-11)

**Built** (test mode only, listening only, as before; revised after the independent review): each touch's head carries its
down time in milliseconds of system uptime (`#n x,y/active/safe@<down>`), the clock the activation events after `~` carry
(`UITouch.timestamp` and `systemUptime`), so a cancel at `@<down>:cancelled@<ms>` lines up against `scene.willDeactivate@<t>`
from the text alone. At a cancel the entry carries `{app=active|inactive|background,viewDown=<class>,view=<class>/inWindow|
noWindow|noView,taps=<n>,moves=<n>,lastMoveMs=<ms>|none,evMs=<ms>,lagMs=<ms>}`: the touch's view at its down and now (so
`noView` tells "UIKit cleared it" from "never had one"); the moves between the down and the cancel (0: the last phase seen
was the down; the phase at a cancel is always "cancelled", so it is not written); the cancel event's own time from the down
and how long after that it reached the watcher. The app's `willResignActive`/`didBecomeActive` and the scene's
`willDeactivate`/`didActivate` are logged (`iosApp/ForagerApp/TouchWatch.swift`, `frame/UiKitTouchWatch.kt`).

**Was the Return touch's lift delivered? (read, from section 7's evidence)** The synthesised event asks for a down at 0 and a
lift at 0.05 s at the same point (its attachment). The app's touch ended as a cancel, not an end: a lift UIKit delivered
would have ended it (`touchesEnded`), so no lift reached the app as a lift for that touch. Its time, 186 ms from the down, is
read from `UITouch.timestamp` at the cancel (inferred to be the cancel's stamp), after the requested lift. That leaves two readings, not told apart by that run: the lift was dropped
on its way (the simulator or the test runner) and the stuck touch was cancelled later by the system, a test-rig fault no
finger would meet; or the system took the touch (a cancel stamped when it was taken). The new fields tell them apart: a
dropped lift shows `moves=0`, `app=active`, the view in its window and no activation event between the down and the cancel,
with `evMs` well after the lift's 50 ms; a lift turned into a cancel shows `evMs` near 50 ms and a large `lagMs`; a scene
change shows its event inside the touch's span.

**What sits at the Return button, and what a press of it changes (read):**
- Return is a Compose `Box` with `clickable(enabled = returnEnabled)` in J's pill (`record/ui/RecordPill.kt:94` to `:103`),
  in the cluster's pill slot (`record/ui/RecordFrameSlots.kt:61` to `:70`). `clickable` runs `onClick` on the lift; the down
  only starts a press interaction (its indication is drawn, no layout). The swap to the X (`RecordPill.kt:102`) and the
  navigation card (`RecordFrameSlots.kt:71` to `:82`) follow `tapReturn()`, i.e. only after a lift that never came.
- The touch's UIKit view is not the button: it is Compose's `OverlayInputView`, a `UIScrollView` (Compose 1.12.2
  `ui/window/InputViews.ios.kt:345`, `:550`); its pan recogniser is the `UIScrollViewPanGestureRecognizer` in both touches'
  lists in section 7. That view lives as long as the one Compose controller, made once (`iosApp/ForagerApp/ForagerApp.swift:24`
  to `:34`, `updateUIViewController` empty). A recomposition that replaces Compose nodes under the finger cancels inside
  Compose; it removes no UIKit view, so it cannot produce UIKit's `touchesCancelled`, which is what the watcher saw.
- The map's native view (maplibre-compose `map/IosMapView.kt:43` to `:54`) is a non-interactive sibling, not the touch's view;
  it is added once, when the surface can present frames, and its removal would not take the overlay out of the window.
- **Inferred:** nothing the press starts removes or re-parents the touch's view. Compose's recogniser reading `failed` at the
  cancel fits UIKit's cancel reaching it first (`cancelAllTrackedTouches` sets cancelled while still possible,
  `InputViews.ios.kt:249` to `:256`); it does not show which came first. The one difference from the Record tap before it is
  that the system gesture gate was no longer on the touch. Not shown by this evidence: an activation change at that moment
  (the recording turns on background location updates, `location/CoreLocationWrapper.kt:62`); the new fields will show it.

**The other lost taps:** the message X (`frame/FrameMessageBar.kt:101`), the tabs (`frame/FrameTabBar.kt:75`,
`frame/FrameRail.kt:82`), "+1 h" (`step2/Step2Views.kt:173`) and the scrim (`frame/FrameSheetHostView.kt:126` onwards) all act
on the lift; their downs change no view (the scrim's down writes the test probe's text only). Step 2's switch differs: its
touch's view is a native `UISwitch` in a cooperative interop host (`step2/NativeControls.kt:53`, `:110`), so cancel paths (a)
and (b) apply there and not to the others. So "the control or something above it is replaced while the finger is down" is
not a common factor by the code; what the cancelled ones share is a cancel from outside Compose's own logic.

## 10. Two more lost taps through the watcher's new fields (2026-12-12)

The captures: app 48958881115 attempt 1, `MapFrameLayoutUITests.testTabsSwitchAtEveryPointOfEachTab` (`:89`), touch #6 at
(67, 808); app 49023186694 attempt 1, `JournalUITests.testTheJournalBesideTheLandscapeRail` (`:163`, "no sheet in
landscape"), touch #2 at (142, 324). Full probe lines: `notes/ios-evidence/lost-tap-48958881115-a1.txt` and
`lost-tap-49023186694-a1.txt` in the owner's notes; both are fixtures in `TouchWatchTextTests`.

**Observed (the probe lines, the job logs, the result bundles' attachments):**
- Both: `cancelled` at 174 and 200 ms from the down (-379: 186 ms), `app=active`, `moves=0`, the touch's view Compose's
  `OverlayInputView` at the down and at the cancel, still `inWindow`; `evMs` 174 and 200, `lagMs` 15 and 25. No activation
  event inside either touch (the last, `scene.didActivate`, about 13 s and 18.6 s before the down).
- `_UISystemGestureGateGestureRecognizer=ended` at both cancels; `possible` at the end of every touch that ended normally in
  both runs. At -379's cancel the gate was not attached to the touch.
- Position is not the factor: (67, 808) was tapped as #2 and #4 in the same test and both ended at 66 ms; (142, 324) is in
  the landscape safe area, far from every edge.
- The synthesised event (49023186694's "Synthesized Event" attachment): down at offset 0, lift at 0.05 s, same point (in the
  device's portrait coordinates, 77.67, 142). XCTest's "Check for interrupting elements" passed about 0.1 s before each tap;
  the hierarchy at the failure holds the app only, no alert. Before 49023186694's tap the test took a screenshot (0.16 s
  earlier); the rotation was 12 s earlier. The screen recordings were not read (no video decoder where this was written).

**Read (Compose 1.12.2, `ui/window/InputViews.ios.kt`, the published sources jar):** Compose's own cancels (the early lift
`:216` to `:247`, `canBePreventedByGestureRecognizer` `:274` to `:308`, the interop delay `:401` to `:411`, the non-cooperative
mode `:172`) set its recogniser's state and cancel its pointers; none puts the UITouch itself into the cancelled phase, which
is what a passive recogniser on the window receives. So the cancel the watcher saw is UIKit's.

**Inferred:** the lift never reached the app (the watcher would have had `touchesEnded`); 120 to 150 ms after the lift was
due, the system claimed the still touch through its gesture gate and UIKit cancelled it in the app. The three cancels at
174 to 200 ms look like a fixed timer on the system's side, not a lift lost at random. Whether a finger on a phone can meet
this, or only the simulator's synthesised taps, is not settled by this evidence; what would settle it: the same tests on a
real iPhone with the watcher (counts of taps against cancels), the system's own log for backboardd and SpringBoard around
a loss, and the gate's state over the touch with times (section 11).

**Not done, and why:** a re-tap after a classified cancel is a retry; the owner chose "Fix each race, keep strictness"
over "Auto-retry once" (RECORD, 2026-12-07), so none is built. A cancel counted as a tap stays rejected (section 2). No
product change: no view is removed, no activation changes, and Compose's own paths cannot produce this cancel.

## 11. T3 and T1 built (branch app-lost-tap-2, the planner's go, 2026-12-12), test mode only

- **T3, the watcher (`TouchWatch.swift`, `UiKitTouchWatch.kt`):** each entry ends with a group
  `(type=direct,r=20.9,gate=possible@0>ended@170)`: the touch's `UITouch.type` and `majorRadius` at its down, and the system
  gesture gate's state each time it changed, with its time from the down. The gate is observed passively: the gates attached
  to the touch at its down are held weakly and their `state` read, at the touch's own began, moves and end, and once a frame
  from a display link of the watcher's own that runs only while a touch is held (so a gate that ends while the touch is still
  is timed within a frame). No target, delegate or KVO on the private gate: KVO swaps an object's class, which could change
  how it behaves. "absent": no gate was attached at the down; "gone": one was released. The probe's text ends with the run's
  counts, `^taps=,ended=,cancelled=`.
- **T3, the per-test line:** every FrameUITestCase test prints `[taps] <test>: taps=<n> ended=<n> cancelled=<n>
  launches=<k>` in `tearDownWithError`, green or red; over a relaunch the earlier launch's counts are those read last
  before it (`partial` when they could not be read at its end). A test that launched no app prints "no app launched".
- **T1, the tap check (`FrameUITestCase.checkTap`, `TouchWatchText.swift`):** after each `tap(app, at:)` and `tapCentre`, the
  tap's own touch is the first watcher entry numbered after the last one taken, at the tap's point (one point either way),
  polled up to 2 s. Cancelled: the test fails there with "touch #n cancelled by UIKit at Xms (gate=<state>); the control was
  not reached: <entry>". Lifted: nothing. Open or not seen (a touch on another window, or no watcher): one line
  (`[tap open]`, `[tap unseen]`), no failure. No retry. Limits: a drag that began at the same point after the last checked
  tap could be taken for the tap (it would read as lifted, never as a false cancel); each check adds one probe read (about
  0.1 s) after a tap, up to 2 s where the tap's touch is never written.
- **Controls:** `TouchWatchTextTests` (no app launched) on the three captures (must classify as UIKit cancels) and their
  ended taps (must be lifted); the plant `app-lost-tap-2-plant` (the classifier ignores "cancelled") is predicted red on
  exactly the three capture tests. `UiKitTouchWatchTest` for the group and the counts.

## 12. The independent review of 2026-12-14 (S1 to S5), built on app-review-tests, test mode only

- **S1, issues during a read:** every issue raised while the probe or the touch line is read is printed in full
  (`[issue during read]`: type, severity, description, detail, place) and kept. Once the read is over, a failure raised
  while the app's state changed during the read (running before, stopped or crashed after) is recorded into the test as
  raised; one raised while the state stayed the same is taken as the read's own query failing and stays printed only.
  The rule is the app's state, not the issue's type: XCTest does not document which type a failed query raises.
- **S2, the tap's own touch:** the first watcher entry at the tap's point whose down came at or after the moment the tap
  was asked for (the runner's system uptime, taken in `tap()` just before XCUICoordinate.tap). The watcher's down is
  `UITouch.timestamp`, system uptime too; the runner and the app are processes on the same Mac, so this is one clock
  (inferred, not documented). An unseen tap's touch, or a drag's, began before the tap was asked for and is never taken.
  `lastTouchSeq` is gone. If the two clocks ever differed, every tap would read as unseen, not as a false cancel.
- **S3, no watcher:** at a test's end, a test that checked taps, read the probe, and never saw the watcher's counts in it
  fails with "the UIKit touch watcher never showed in the probe ... no tap in this test could be checked". A test whose
  probe was never readable is not failed for it. The end, not the first tap: the watcher installs up to 10 s after the
  view appears, and any later tap the watcher saw clears it.
- **S4:** the gate's list names FrameUITestCaseControlTests' tests and every TouchWatchTextTests test.
- **S5:** controls that continueAfterFailure is true during, and back to the class's false after, both reads.
- **The X in "Arrived" (the record review, item 1):** the card must be seen gone no later than 1 s before the hold could
  close it by itself (margin less 1000 ms from just before the tap was asked for, at most 5 s); a "gone" from a query
  that finished after that does not count. The hold's stamp is read in the controller just before the change that begins
  the hold (item 2), so the margin can only be measured small, never large.

## 13. Re-tap once, logged (the owner's ruling of 2026-12-19), on app-retap

The owner, 2026-12-19, verbatim choice: "Re-tap once, logged (Recommended)" (rejected: "Keep it strict", "Find the cause
first"). It replaces the 2026-12-07 "no retries" (RECORD line 10093) for named lost taps only.
- `tap(app, at:)` (and `tapCentre`, which calls it) drives `TapRetap`: after the tap's check, a touch UIKit cancelled is
  logged as `[re-tap] <test>: touch #n cancelled by UIKit at Xms (gate=...): <entry>; tapping (x,y) again`, and the same
  point is tapped once more and checked the same way. Lifted: the test goes on. Cancelled again: the test fails there,
  naming both touches. A lift, an open touch or an unseen one is never tapped again, and no tap is re-tapped twice.
- Counted: each test's `[taps]` line carries `retaps=<n> runRetaps=<so far>`, and each xcodebuild pass prints
  `[re-taps] run: retaps=<n> in <k> test(s)` when it finishes; app.yml prints every such line (not gating).
- Not covered: drags, long presses and any tap not made through `tap(app, at:)`.
- Fixtures: `TapRetapTests`, on the lost taps' own entries. Plants: `app-retap-plant` (a re-tap after any tap) and
  `app-retap-plant-2` (more than one re-tap), the latter run alone.
