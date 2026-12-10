# Landscape strip: the independent review's fixes, as Android does today (2026-12-08)

Android read at pre-main 6e3ffd0b6. Each fix test-first; commits on app-landscape-strip after 0db4a33.

## Built

- **S1, no fix:** Android's strip with no fix is `NO_FIX_MESSAGE` alone, "one statement, not three fragments"
  (`ui/availability/AvailabilityMapControlsUi.kt:87` to `:90`, drawn at `:305`), and the landscape strip is sized for that
  statement alone (`CompassStripMeasurement.kt:143`). iOS: `StripReadoutLine` draws "Location services unavailable" alone,
  centred, ellipsised; `rememberCornerStripNeed` sizes it so (`cornerStripNeedPx`).
- **S2, follow:** see `docs/audits/2026-12-08-frame-follow-recentre.md` section 7.
- **S3, the L fixed left while navigating in landscape:** Android's RECORD -955 (`AvailabilityMapIconCluster.kt:416` to
  `:430`, `MapIconClusterState.kt:48` to `:78`): fixed to the screen's left while landscape and navigating; a side is never
  written while fixed, so the saved side returns. iOS: `ClusterInputs.fixedLeft` (navigating is J's top card being set),
  the sideways drag neither moves it nor writes a side. Android glides to the side; here it moves at once (Android's
  reduced-motion behaviour).
- **S3, the card's top limit:** Android's RECORD -955 C (`CompactMapLandscapeNavigationCard.kt:56` to `:81`): the card's top no
  higher than 12 dp below the walker's dot's centre and, where the L shares the card's columns, Reset north's bottom.
  iOS: `landscapeCardTopLimitPx`, the dot's screen point (the window's centre with no dot), the card's height capped.
- **The card on the bottom edge:** Android's RECORD -953 (`CompactMapLandscapeNavigationCard.kt:93` to `:110`): anchored to the
  screen's bottom edge, top corners rounded, bottom square, a shade darker than the strip. Was floating above the safe bottom
  with four rounded corners here; now as Android, its content above the home indicator.
- **S4, the readout centred on the dots:** Android's `stripReadoutShiftToMenu` (`CompassStripMeasurement.kt:54`, RECORD -983,
  -984; applied at `AvailabilityMapControlsUi.kt:235`): the readout moves half of (`Spacing.sm` + the dots' inset) toward the
  button, both orientations. The north arrow's fixed 18 dp slot (`:207`, pointing up with no heading, as Android's with
  none) and the line's 8 dp padding (`:190`) are now here too.
- **S4, windows and tabular figures:** Android's RECORD -987 and H7 (`AvailabilityMapControlsUi.kt:270`, `:336`, `:386` to
  `:410`): values in tabular figures, each centred in a window for the widest it holds, the dots' gaps squeezing from 8 to 4
  before anything drops, the coordinates ending in "…" past the room (`:286`). iOS windows: coordinates for
  "-00.00000, -000.00000", altitude for "-00000 ft" (the iPhone has one coordinate form, so "both forms" is that one).
- **The message bar over the card:** Android keeps the snackbar above the bottom inset and padded for the rail in the rail
  layout, and does not move it for the landscape card (`AvailabilityCompactScaffold.kt:817` to `:826`,
  `ScaffoldSnackbarHost.kt:81`); it lifts only above Return to Route, which the iPhone does not have yet. So the bar sits over
  the card, as there; a UI test shows both, the bar clear of the rail and its Dismiss on top.
- **J's card across a turn:** one `movableContentOf` placed by the portrait strip or the landscape card, so its remembered
  state survives a turn (UI test with a counting test card).
- **The landscape safe top:** Compose's safe drawing inset reports 18 pt at the top in landscape where UIKit reports 0 and
  iPhone shows no status bar (app 48128026825's probe). Android's controls sit "below the status bar only"
  (`CompactMapTopStrip.kt:108`). In landscape the frame now takes UIKit's top. Red first in app 48128026825
  (`testOnTheLeftTheLStopsAtTheSafeTopAndAtTheSafeBottom` 26 for 8; the strip test 26 not under 16).
- **Rotation:** UI tests that a turn keeps the selected tab, a two-height sheet's rest and the follow mode.
- **Portrait's one line:** the UI test now injects a fix and applies Android's fit rule to the probe's measures: heading and
  altitude must be present exactly when the rule keeps them.

## Altitude, reported, not wired

**Android** [read]: the strip's altitude is `AvailabilityUiState.liveAltitudeMeters` (`AvailabilityUiState.kt:467`): with no
fix, none ("Alt unavailable"); otherwise `liveHeightToShowMeters(shownHeight, liveFix.altitude)` (`domain/LiveHeight.kt:38`):
the live height above sea level steadied by the barometer when known (`shownHeight`, `AvailabilityUiState.kt:362` to `:367`,
RECORD -1792), else the fix's own GPS height (the ellipsoid's, RECORD -2022). The steadying (`LiveHeight.kt:45` to `:58`): the
barometer's standard-atmosphere height over a trailing window, anchored to the sea-level GPS height by a median over the
first minute, then drifting toward each fix; not shown until that minute is over. Refreshed on each fix and reading
(`AvailabilityLiveLocation.kt:157`). Units: the user's unit system, whole feet or metres (`formatWholeLength`), default
imperial.

**iPhone today:** fixes carry the height above the ellipsoid (the ellipsoid-height piece, merged in app 65ef2ab); the
barometer provider exists (`IosPressureProvider`); CMAltimeter gives relative and absolute altitude. Nothing converts to sea
level and nothing feeds `MapScreenState.altitudeMeters`, so the strip shows "Alt unavailable". A piece for the planner: port
Android's `LiveHeight` (geoid to sea level, barometer steadying) and feed the seam.

## Dismiss: the lost press, read

The recording (app 48227368824, read by the night-mode coder) shows the ✕ pressed for about 4.5 s, then released with no
click. **Correction to the brief:** the 11 s "stall" before the tap (7.07 s to 18.11 s) is the test's own deliberate wait
(`MapFrameLayoutUITests.swift`, "RunLoop.current.run(until: ... 11)", checking a sticky message stays), not the app.

By reading: the ✕ is a plain `clickable` (`FrameMessageBar.kt`), no custom pointer input; nothing in the bar changes its
composition position, key or modifier chain while a message shows (the bar is drawn whenever `current` is set and no sheet
is up; no slot posts or pauses in that launch; the 5 s test post is not in that test). A busy main thread delays touch
events in order; it does not drop an up. A `clickable` ends a press without a click when the up lands outside the element,
or when the touch is cancelled. Not established which. The new Kotlin test (`FrameMessageDismissPressTest`) holds a press
across the bar's recompositions (insets, tab, a queued message) and releases: it shows whether recomposition alone can lose
the click; the UI test's `dismissTaps` tells, on the next miss, whether the handler ran.

## After app 0f6a9e0 (step 2's screen) merged

- **The arrow slot:** Android points its north arrow up with no heading; the iPhone has no compass at all yet, so an arrow
  would always point up and read as north. That cannot honestly exist here (the planner): the slot shows the crossed-out
  compass in both orientations until a heading source exists; the compass piece replaces it. In landscape the heading
  readout is the same crossed-out compass, so it shows twice there while there is room for the heading; for the compass
  piece (or the planner) to settle.
- **Step 2's tests:** two measured "under the coordinates" (`frame.strip.position`); with no fix there are no coordinates now
  (Android's one statement), and the readout is one line beside the button, so the panel hangs below it. They now measure
  under `frame.strip.readout` (the readout line, with or without a fix), and the pixel test reads the Back by line, which the
  panel does cover, asserting that some of it lies under the panel.
- **With real evening lines and the keyed section:** the corner strip's width is the readout line's need alone, as Android's;
  the evening lines wrap within it. The button is always there now (step 2's section), so the need counts its 36 pt.

**P1 restated for the rebuilt plant (2b558e1), from what app 48243554710 showed:** predicted red the rail-side, strip,
both-landscapes L, landscape safe-area and message tests, and also `testALandscapeDragIsKeptAcrossARelaunchAndApartFromPortrait`
and `testATurnKeepsThePanelTheSheetAndTheMinimisedCluster` (the L's handle lies under a left rail); predicted green the rest.
P2 (9ee8aee), P3 (2d63a3c) unchanged; P4 (51ffac5) as the follow report's section 7.

## The planner's calls, 2026-12-09 (technical calls, not owner rulings)

1. **No crossed-out compass twice in landscape:** while there is no heading source the arrow slot shows the crossed-out
   compass and, in landscape, the heading readout is absent from the line: the fit rule sees the altitude alone (nothing
   reserved, nothing dropped for a heading), the corner strip's need counts no heading, and VoiceOver reads "Compass
   unavailable" once, from the slot. Portrait keeps Android's words in the line, the slot there decorative. Built test-first
   (f960542, then the code). No plant prediction changes: P2 drives the pure rule, P1 and P3 do not touch the line, P4 the
   follow.
2. **Altitude:** the small version first (Android's no-barometer path: each fix's sea-level height, `CLLocation.altitude` from
   the same location under the same vertical-accuracy rule, "Alt" in whole feet, "Alt unavailable" exactly where Android
   shows it); the barometer steadying later. Not on this branch: its own branch `app-strip-altitude` after this one merges,
   with its own pre-build confirmation, tests and plant. Nothing built for it.

## The sheet's scrim above a half sheet (the Journal coder's finding, 2026-12-09)

**Fault [read]:** `FrameSheetHostView` attaches the drag handler before the offset that moves a two-height sheet down to its
half rest, so the handler's box is the sheet's full height from the safe top + 16 pt: above a half sheet it covered the dimmed
map, where a tap did nothing and a drag moved the sheet (the Journal's dark test, app 48243002358, 48282334315, tap at y 120).
**Android:** Material's modal sheet closes on a scrim tap (`ui/log/RecordDetailsSheet.kt:38`, "Back and a scrim tap dismiss
it", `:146` to `:149`). **Fix (test-first 75ef5d5, then the code):** in that box, a tap above the drawn sheet closes it; a drag
that starts there moves nothing; the drag is the sheet itself. Tests sample nine points across the scrim and three across the
sheet's top edge, portrait and landscape (`MapFrameSheetScrimUITests`). The Journal's test can go back to a tap once this
merges.

**The three lost taps, checked for an invisible handler [read]:** none of the frame's overlays is composed at those moments.
The sheet host returns at once with no sheet (`FrameSheetView`, `state.sheet.shown ?: return`); the quick-settings outside box
exists only while the panel is open (`QuickSettingsPanel`), and no test opened it; the message bar only while a message is
current, and only the ✕ test had one (the ✕ is the bar's own). Of the rest, at (366, 740), (264, 836) and (370, 489) the topmost
element is the ✕, the Journal tab and Locate themselves (the probe's 1 pt box sits at the window's top left; the cluster, its
handles and the strip lie elsewhere). So no larger-than-drawn handler explains them; the touch log (3d74da3) is still the
evidence to wait for.

## The quick-settings panel and the cluster (2026-12-09): settled, Android's 0.8 kept

**Read:** the panel and its outside closer are already composed after the frame's chrome (`MapFrame`, `QuickSettingsPanel`
after the box holding the strip, the cluster, the message bar, the tab bar and the rail), so they are above the cluster, the
L, the rail and the card; only sheets are above them. In step 2's screenshot (app 48382835924, `0A97E3B2…png`) the
fullscreen icon inside the panel's corner is pale: the cluster seen through the panel's 0.8 fill, not drawn over it (the
strip's coordinates show through the panel's top band the same way). Android's menu is the same 0.8 fill
(`MapQuickSettings.kt:233` to `:236`, "At the map chrome's 80%"), so on Android a cluster under the popup would show through
it too.

**So the asked pixel test (no cluster pixels inside the panel) contradicts Android's 0.8 fill.** Options for the planner: keep
Android's 0.8 (the cluster faintly visible under the corner); hide the cluster while the panel is open; or make the panel
opaque where it overlaps chrome. Not decided here.

**Tested now (84fe9fb, expected green):** with step 2's real panel open, a coordinate tap on the cluster's fullscreen button
never presses it; outside the panel's bounds the tap closes the panel; inside them it is the panel's, as inside Android's menu.

**Settled (the planner, 2026-12-09):** the item "the cluster draws over the panel" is withdrawn as the planner's misreading;
the panel keeps Android's 0.8 fill (the owner's standing rule, and the owner merged step 2 as is when offered "Change the
see-through panel"). No pixel test against it. The tap test stays, with a landscape version (the L's fullscreen button with
the panel open).

## Plants for the check on the merged head (written before they run, 2026-12-09)

Each one change on the branch's head after app a2498d5 merged:
- **P1, the rail on the left:** as restated above (the rail-side, strip, both-landscapes L, landscape safe-area, message, the
  landscape drag kept across a relaunch, and the turn-keeps-panel tests red; with the L-limit test, whose left top limit now
  meets the rail; the rest green). New tests that touch the rail's side may also turn red: the landscape card tests (the card
  sits in the strip's column, which the rail no longer bounds) and the panel-and-L landscape tap; not predicted either way.
- **P2, the readout rule without the coordinates:** the three Kotlin cases as before; `FrameStripReadoutTest` green.
- **P3, the message bar not padded for the rail:** `testTheMessageBarStaysClearOfTheRailInLandscape` and
  `testTheMessageBarAndTheLandscapeCardTogether` red (both assert the bar clears the rail); the rest green.
- **P4, the follow re-centre removed:** as the follow report's section 7 (four of seven cases red).
- **P5, the scrim tap removed** (`FrameSheetHostView`'s tap detector deleted, the drag's scrim guard kept): predicted red
  `testATapOnTheScrimAboveAHalfSheetClosesItInPortrait` and `...InLandscape` (at the points above the sheet; the points beside
  the landscape sheet close it through the real scrim), and in the dark pass the Journal's dark test at its tap at y 120;
  predicted green the two drag tests and the rest.

## The second review (2026-12-10), after full 48440912231 on 456c77a

- **S1, the half sheet would not rise [verified in the source]:** Compose 1.12.2's `detectVerticalDragGestures`
  (`foundation/gestures/DragGestureDetector.kt:549` to `:565`) calls `onDragStart(drag.position)`, the position where touch
  slop was crossed, not the down. The host decided "on the scrim" there: a finger landing 12 pt below the edge and moving up
  past slop read as above the edge, and the drag was ignored (probe in all three failures: `downs=1:ups=1:lastPressMs=1616`,
  `sheetRest=HALF`). My first diagnosis (the tap detector consuming the down) was wrong; the Final-pass change did not touch
  the cause. Now the scrim's reader records at the DOWN whether the touch came down on the scrim, and the drag reads that.
  `FrameSheetTouchTest` predicted red on 456c77a for this reason (`aSlowDragUpFromTheHalfSheetsTopEdgeTakesItToFull`, and the
  new grabber drags), green after.
- **S2, the landscape scrim tap at (437, 30) [not explained yet]:** by reading, nothing is drawn above the sheet host there
  (the sheet host is composed after the strip, the rail and the card; the panel was closed); the point lies in the host's box
  (16 pt below the window's top, the sheet's column 117 to 757) and above its half rest (201). No code change for it; the
  probe now reports the host's last touch (`sheetTouch=down=x,y:edge=…:onScrim=…:up=closed|consumed-or-out`).
- **S3:** the gesture rule now has its own collector and `FollowWiring.onGesture`, so a pan during a suspended settle ends
  follow at once; the settle checks follow before every recentre and waits at most 3 s for the camera to be still.
- **S4:** `stripFit`, `stripShade`, `messageDismissTaps` and the sheet's touch log are made only while the probe exists.
- **S5:** UIKit's top is read again whenever Compose's insets or the size change; Compose takes its insets from UIKit's on
  the same change.
- **S6:** J's card is composed in landscape before the strip is measured (0 wide for that frame).
- **The stored cluster side:** the landscape side stored by app before this branch meant "on the island side"; it now means
  the screen's side. A device that stored a landscape side on app (a test device; the app is not released) may see its L on
  the other side once; nothing migrates it.
- **`JournalUITests.testASwipeRevealsDeleteAndUndoBringsTheRowBack`, line 29 (app 48440957059):** the test relaunches and taps
  the Journal tab at (201, 808); the app answered idle 0.4 s later and no Journal page came in 10 s. A fourth "tap delivered,
  nothing happened"; that assertion did not print the probe, so the touch log is not known. It prints it now.

## S2 read in Compose's source, the coordinates' window, the dark-pass light run (2026-12-10)

- **S2 [verified in the source]:** the scrim reader used `waitForUpOrCancellation(PointerEventPass.Final)`. In Compose 1.12.2
  (`foundation/gestures/TapGestureDetector.kt`, `waitForUpOrCancellation`), after any event that is not the up it awaits
  `awaitPointerEvent(PointerEventPass.Final)` as a consume check; called with the Final pass already, that await is the NEXT
  event, so when one event comes between the down and the up, the up is taken as the check and the loop waits for an event
  that never comes. The probe in app 48451898081 showed exactly that: `sheetTouch=down=…:onScrim=true` and nothing after,
  while the root's log saw the 66 ms lift. The reader now reads each event once in the Final pass and logs it
  (`type/pressed/consumed/position/time`). Why an event came between in landscape near the top edge and not in portrait is
  not established: Compose's iOS input (`ui/window/InputViews.ios.kt`, `TouchesGestureRecognizer`, `delaysTouchesBegan`,
  `touchesMoved` from `:182`) forwards any UIKit move; the log will show it. The landscape test now taps y 30, 60, 100, 150
  and beside the sheet, each asserted.
- **One mechanism for the lost ✕ press?** Not this one: the ✕ is a `clickable`, which waits in the Main pass and checks the
  same event's Final pass, so a move between down and up does not hang it. Compose's iOS input does turn a lift into a cancel
  in one case: `TouchesGestureRecognizer.touchesEnded` (`InputViews.ios.kt:216` to `:247`), when the recognizer is still
  "possible" (a tap with no consumed move) and the touch's UIKit hit test found an interop subview, calls
  `cancelAllTrackedTouches()`; a cancel reaches pointer input as a synthetic event whose lift is already consumed
  (`SuspendingPointerInputFilter.kt`, `onCancelPointerInput`), which ends a press with no click. The root's touch log now
  counts consumed lifts separately (`consumedUps`), so the next lost press says whether it was a cancel.
- **The coordinates' window:** Android's (RECORD -987; `CompassStripMeasurement.kt:160`, `AvailabilityMapControlsUi.kt:392`):
  the current position's own form(s) in tabular figures. The iPhone has one form, so the window is its own width; the
  widest-anywhere window is gone, with it the gap beside short coordinates. Tested: a changed last digit moves nothing beside.
- **`Step2ScreenUITests.testStep2ScreenshotsInDark` saw a light simulator (app 48451898081), not this branch's:** the dark
  pass set the appearance at 02:54:23; two dark tests passed at 02:55 and 02:56. `NightModeUITests.testNightModeInADarkAppearance`
  started at 02:56:41, chose Light (02:56:55), then, waiting for `frame.strip.quickSettings` (02:57:00), the runner restarted
  ("Restarting after unexpected exit, crash, or test timeout", 02:57:23) before the test set System Default back. Step 2's
  test launched at 02:57:24 without Night Mode's reset, under the stored Light: `uikitStyle=UIUserInterfaceStyleLight`. For
  the CI coder: the night test's crash, and that step 2's dark test depends on the stored choice.

**On the S2 change's timing (recorded at the planner's request):** the scrim reader's behaviour was changed (e9be2e9) before
its event log had been read, against the brief's "no behaviour change yet", because Compose's source settled the cause
(`waitForUpOrCancellation` called with the Final pass takes the next event as its consume check). On e9be2e9 all five
landscape points and both orientations passed. The event log is printed from f1a3add on, pass or fail, to show which event
came between the down and the lift.
