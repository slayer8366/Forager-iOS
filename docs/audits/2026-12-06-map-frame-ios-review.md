# Review: the map screen's frame on iOS (`app-map-frame`, head 6159310, code head d92fd25, against `app` 9be619d)

Reviewer: independent. Read: the dispatch and RECORD -244, -245, -305, -313, -319, -325, -327 (branch `records-after-236`); the
designer's proposals (`design-d1`, `design-j1`) only as the pre-build cites them [not re-read in full]; the pre-build and report
sections 1 to 18; all 22 new Kotlin files and the four Swift test files; `app.yml`'s diff; Android's `AvailabilityMapIconCluster.kt`,
`CompactMapIconCluster.kt`, `TrailheadControls.kt` at `pre-main` 5ab4ed49f; the logs of the runs below; the 14 screenshots of run
47627738331's `frame-ui` (portrait, landscape, sheet and dark portrait looked at by eye).

Marks: **[read]** opened at this head; **[log]** read in a CI log; **[eye]** seen in a screenshot; **[inferred]**; **[unverified]**.

## Verdict

No blocking finding. The frame does what its pre-build says on the simulator, the evidence in the report matches the runs, and the
seams J needs exist. Five should-fix items, mainly one seam claim that is not true as written (S1), a test constant fitted to one
observed point (S2), and the sheet's accessibility and flick behaviour (S3). Items for the owner and planner are at the end.

## 1. Runs [log]

| Run | Head | Result as read |
|---|---|---|
| app 47627738331 / shared 47627738335 / brouter 47627738442 | d92fd25 | success; app jobs png-region, app-ui, app-bundle, app-klibs, app-framework all success; shared and brouter success |
| app-ui job 146012964525 | d92fd25 | light pass "Executed 14 tests, with 0 failures", dark pass 2 lines of 0 failures (the dark pass runs one test and the log shows its suites), gate "OK: all 15 named tests ran and passed" |
| app-bundle job 146012964573 | d92fd25 | the A1 launch's stdout has one `installAtLaunch called again` line; the new gate printed OK |
| app 47485408026 | T fd0f61b | failure: app-framework and app-ui red; app-ui red on a build error, as the report says (not predicted) |
| app 47494252074 | T' 96f0f28 (plant branch) | failure: UI tests 5 plus 7 red on "no frame.probe: the frame is not shown" (job logs; the dark pass's one adds the 15th) |
| app 47604767116 | plant 105e5ad | failure: app-ui light pass 14 tests, 2 failures: `testADragStopsAtTheStripAndAtTheTabBar` (MapFrameClusterUITests.swift:60) and `testFullscreenHidesTheTabBar...` (MapFrameLayoutUITests); gate lines name exactly those two; the Kotlin red is in `ClusterBoundsTest` |

The numbers in report sections 11 and 13 agree with these. I did not reread the Kotlin test count (95) from the log.

## 2. Findings

### Blocking

None.

### Should-fix

**S1. "One per process" is not true of the holder, and the report itself assumes a rebuild can happen.**
`MapScreenState.kt:38` says the holder is "one per process, made once". It is made in `mapFrameViewController()`
(`MapFrameLaunch.kt:32-33`), together with an `IosFramePlatform` (its own `CLLocationManager` and delegate), on every call of
`MainViewController()`. The Swift host calls that from `makeUIViewController` (`ForagerApp.swift`), and report section 14 and
`MainViewController.kt:46` justify `ProcessStart` precisely because SwiftUI "builds the view controller again". After a rebuild
the new holder starts at Maps, no sheet, no messages, cluster not minimised, a second location manager exists, and the old Compose
controller's collection runs until it is disposed [inferred; no test builds the controller twice]. `ProcessStart` fixes one value, not the
holder. Fix: make the holder and the platform process-level (a lazy top-level object read from `mapFrameViewController`), or
weaken the KDoc and tell J that holder state does not survive a rebuild. J's plan to keep recording state outside the holder
(report 5) limits the harm today.

**S2. The 62 pt display-corner radius is fitted to one point, and the real key reads 0.**
`FrameUITestSupport.swift:85-92`. All 15 logged reads of `_displayCornerRadius` say `read 0.0, used 62.0` [log, job 146012964525], so
the constant carries every exclusion. The failing sample was (398, 836) on a 402 x 874 screen; its distance from a 62 circle's
corner centre is about 62.8 against 62, a margin under 1 pt [read, computed]. A 55 pt circle kept the point, so 62 was raised until it fell
out. Does it hide a real defect? From the code, no: each tab is a full `weight(1f)` by 64 dp column
(`FrameTabBar.kt`, `.selectable` on the whole column), so its corner is covered; the sample sits inside the bezel curve, where no
finger lands [inferred; hardware unverified]. But the test now silently drops the outer bottom sample of Journal and Tools on any other
device size or radius, and it uses a private API. Fix: replace the circle by an explicit rule (drop only the two outer bottom samples,
or take samples 16 pt in), drop the per-call `print` (15 lines in the log), and put "a finger at the tab's outer bottom corner"
on the device list (section 17 already says it).

**S3. The sheet: a swipe only counts by distance; VoiceOver has no escape and the Close action is never exercised.**
- `FrameSheetHostView.kt:43`, `:64`, `:74`: close needs a drag past min(80 dp, a third of the height); there is no velocity test, so a
  short flick does nothing. iOS sheets close on a flick; -245 chose "iPhone rules". [read]
- The grabber is now a VoiceOver action only (`:93-98`, `onClick` semantic, no touch of its own). That is a fair fix for the swipe
  (the click took the drag's start), but: the scrim has no label or action for VoiceOver (`:55-61`); no `accessibilityPerformEscape`
  (two-finger Z) path is set [unverified that Compose iOS offers one]; the sheet is a traversal group, not a modal, so the tab bar and
  cluster beneath may stay reachable to VoiceOver [unverified; Compose iOS's treatment of covered nodes not checked];
  and `testTheSheetClosesOnASwipeDownAndOnTheScrim` (`MapFrameLayoutUITests.swift`) only checks the grabber `exists`. A regression
  of "Close" would stay green. The swipe test drags from `minY + 12` to 6 pt above the bottom, which is the right place for a finger.
- Ask: a flick rule (distance or speed), the scrim labelled, a check that the Close action closes the sheet (the one place a
  semantic action, not a coordinate, is the thing under test), and a statement of what VoiceOver reaches while a sheet is up.

**S4. The "called again" gate has no plant (as the report admits), and it is weaker than its comment says.**
`app.yml` step "Both launch calls of IosAlerts.installAtLaunch ran". It is red if the Swift `init()` call or `MainViewController`'s call is
removed (then no second call exists), which is its purpose [reasoned from `IosAlerts.kt:39-47`: the second call logs the line, the first does not].
But any two calls pass it, it does not show the Swift call comes first (the property -327 wants: delegate set before any view), and its
grep is anchored to K's exact log text. It has never been seen red. A throwaway branch that deletes the three lines in `ForagerApp.swift`
should turn only that step red; that is one run. Rated should-fix, not blocking: the risk of a false green is low, and K's own
test covers the once-per-process rule.

**S5. A message posted while a sheet is up is drawn under it.**
`MapFrame.kt:118-120` draws the message bar, then the tab bar, then the sheet. J's stop sheet is two buttons at the bottom; a SHORT
message posted meanwhile (4 s) expires unseen [inferred]. Material's snackbar is also under a modal sheet, so this is parity, but J
should know; "until dismissed" messages survive. Say so in section 5, or lift the bar above the scrim.

### Notes

**N1. The pre-build's seams are sound for J.** `MapFrameSlots` (`MapFrameSlots.kt`), `MapScreenState` (`position`, `usePositionFixes`,
`processStartEpochMillis`, `messages`, `sheet`, `tab`, `isFullscreen`), `MapFrame` and the probe match section 5. Points for J:
`usePositionFixes(flow)` is picked up by `FrameCameraEffects` through a keyed `LaunchedEffect` (`FrameMap.kt:75-82`), so the frame's own
collection stops when J's flow is given and resumes on null; the held fixes are kept. The flow is collected only while `MapFrame` is
composed, so a no-replay `SharedFlow` loses fixes emitted outside it; the held fix keeps the dot. No test covers `usePositionFixes` or
`processStartEpochMillis` (only Kotlin pure parts and UI tests exist) [read: grep finds no test use]. A filled pill slot has no UI test: the
cluster's height is measured after composition (`FrameCluster.kt:235-239`), so a taller cluster should clamp correctly [inferred].
`FrameMessages` and `FrameSheetHost` are "main thread only" (KDoc) with an unsynchronised `ArrayDeque`; J's recording code on a
background dispatcher must hop first. A `check` on the thread would turn a silent race into a failure.

**N2. `ProcessStart` is the time of the first `MainViewController()` call, not the process start.** `MainViewController.kt:46`; a Kotlin/Native
object initialises on first access, after the Swift `init()`. For J's sweep that is safe in direction (no recording can start before it)
and costs milliseconds to a second or so. It is wall-clock, so a clock set back between launches would misjudge a track [inferred]; J's
rule should say so. The launch seam order itself is right: `installAtLaunch()` first (`:28`), once-only by K's lock, with the Swift call
earlier still.

**N3. The T and T' reds say little per test.** T' is red because `frame.probe` does not exist, so all 15 fail at the first assertion
(`FrameUITestSupport.swift:27`); that shows each test needs the frame, not that each assertion tests its claim. Only the plant (two tests,
and a Kotlin test) shows an assertion able to turn red. Tests with no red-for-the-right-reason evidence beyond that: the corner-touch sampling,
the message bar, the position dot, minimise, north, side snap and persistence, the dark test. Not asked for by the dispatch; say so in section 13.

**N4. Bounds via the probe are the right correction.** At aabdf0b the accessibility frames hid the plant (report 12). Reading Compose's own
layout (`MapFrame.kt:121-129`, `FrameCluster.kt:236-238`) is better evidence. The cluster's container sits exactly on the tab bar's top
(0 gap, `clusterBottomLimitPx`), whereas Android's clamp uses the nav's top edge likewise (`AvailabilityMapIconCluster.kt:274-285` [read]); parity.

**N5. Compose and iOS correctness [read unless marked].**
- Safe areas: `WindowInsets.safeDrawing` (`MapFrame.kt:46`) is read in px and dp; strip content, tab items, message bar, sheet content, cluster
  sides use them; the landscape test checks them against UIKit's own insets via the probe. In [eye] screenshots the strip's text clears the
  status bar and the tab items clear the home indicator. `safeDrawing` includes the keyboard, harmless now, relevant when J adds a text field.
- Rotation: `landscape = maxWidth > maxHeight`; the drag's `pointerInput(landscape)` restarts; placement is kept per orientation; the cluster is
  clamped for display only (the stored height survives). The landscape screenshot is an unrotated capture, so read the layout from the probe
  tests, not the image [eye].
- Dark: `isSystemInDarkTheme()` follows the system; the dark pass proves portrait, Journal and minimised only (not sheet, dot, message
  in dark beyond the portrait with a message). [eye] the dark portrait: chrome, hairline, tab indicator, stale dimmed position text all as
  coded.
- Dot: `IosFramePlatform.foregroundFixes()` collects only while in front and While Using or Always (`IosFramePlatform.kt`, `inFront()`
  with observers removed in `awaitClose`); the tracker's `awaitClose` stops updates (`CoreLocationWrapper.kt:66-67`). The wrapper sets
  `allowsBackgroundLocationUpdates = true` (`:62`), so the stop on backgrounding depends on the frame's own flow: correct as written, and
  the report says its battery effect is reasoned, not measured. No main-thread problem seen: the manager and delegate are made on main.
  Leak: a process-lifetime manager is deliberate; S1 is the only duplication.
- Message timers: a SHORT message has a 4 s timer even with an action (Android's accessibility timeout has no iOS counterpart here); for
  VoiceOver users a 4 s message with an action is short.
- Android differences worth knowing: Android's portrait upper bound never lowers a centred cluster (`coerceIn(..., 0f)`); here the clamp may.
  This only matters on a screen too short for the cluster below the strip; better, not worse.

**N6. Committed coordinates (item 5).** The Swift tests carry three points (`MapFramePositionUITests.swift`): the first two equal the public
place already in `app.yml` (lines 882 and 889, the G steps) and `tools/g-location-check.py`; the third is a new point about three hundred
metres of longitude-offset from the first, near the same place. All three are the one public landmark's neighbourhood [read: I did
not identify the place from outside the repository, I only matched the repository's own existing numbers]. The Kotlin tests use
0.0, 0.0. Nothing else in the diff has a coordinate (grep of added lines), nor any file outside `app/`, `iosApp/`, `.github/`, `docs/`,
`tools/`. The CI artifact's dark screenshot shows the first point's decimal degrees on the strip; it is a CI artifact, not committed.
Confirm with the owner only that the place is not theirs; the rule's exception for "well-known public reference places in test code"
(-246) names test code copied from Forager, so a new third point written here is a small stretch of that wording [reading].

## 3. The owner's rulings

| Ruling | Met? |
|---|---|
| -245 "Forager look, iPhone behaviour" | Look: Android's container colours, 0.6/0.5 layers, hairlines, tab indicator [read `FrameTheme.kt`; Android's values not re-diffed]. Behaviour: tabs, sheet, message bar, long-press drag, VoiceOver labels in Android's words. Met, except S3's flick |
| -245 "Android's, iPhone rules" (sheets) | Partly: scrim, grabber, swipe, tap-out; no flick, no VoiceOver escape (S3) |
| -245 "Noto Sans on both" | Not met in this build (F5, system font). A deferral, not a no |
| -245 "App's message bar" | Met (layout, words, durations, above the tab bar, `Dismiss`) |
| -245 "Designer's picks": controls as on Android, clear of the cut-out and home bar | Met for what exists: three of five rows, same container, handles, gesture, side and height kept; inside the insets in both orientations by test. Not met: map type, add (F6), landscape L (F2), MGRS and elevation (F3) |
| -245 Tools a real tab page; bar Maps, Journal, Tools | Met; the pages are empty |
| -305 Q1 "In the cluster" | Met structurally: the `clusterPill(onLeftSide)` slot, inside the container, under the bar. The slot is empty until J |
| -313 frame now, J alongside; -319 launch and one position source; -325/-327 install at launch | Seams present: S1, S4, N2 above |

## 4. The frame's own decisions: which need the owner

- **F1 (frame only behind `map-frame`).** The default launch is A1's single-colour screen, and `app.yml` gates that screen (the E0218A colour
  check and the A1 launch gates). For J: its record controls live in the cluster slot, so unless J also runs behind `map-frame`, a normal
  launch shows no map and no Record. For a release: a build launched without arguments shows a coloured screen, so no build can ship
  until the frame becomes the default. Making it the default means moving A1's gates to an argument, which is a planner act under the
  "a gate is not loosened" rule, not an owner choice. Planner. The owner needs it only as a sequencing fact (-311's "no release until K" now
  also means "until the frame is the default").
- **F2 (no landscape L), F6 (map type and add absent), F3 (decimal degrees, "Compass unavailable", no MGRS or quick settings).** These
  depart from -245's "as on Android". F6 follows Android's own hidden-not-disabled rule and F3's words are Android's, so the planner can
  hold them; F2 and the missing MGRS default change what the owner will see on the first real device. Owner (one line each, as scope,
  not design): confirm the first release may go without the L, with three rows, and with decimal degrees in place of MGRS.
- **F4 (locate asks for While Using).** Matches Android's locate; but -245 "Nothing extra" and J's flow asks at Record. Planner.
- **F5 (system font).** A ruled item scheduled later; planner, owner informed.
- **48 pt minimise handle, full-square touch rows in portrait (Android clips in portrait), sheet closes at a third of its height, light and
  dark by `simctl`.** The first three are small departures from Android or Material; planner. The `simctl` choice is a CI detail. One owner
  item hides here: the frame follows the system's light or dark; Android's own night mode is "not ported". If Android has an in-app theme
  setting, iOS has none. Owner or planner to say whether that is acceptable.

## 5. For the owner (collected)

1. Release scope: first release without the landscape L, without map type and add, with decimal degrees instead of MGRS (item 4 above).
2. Whether the system-only light and dark is enough.
3. The same place for the UI tests' third point, and that it is not one of their own.
4. Hardware checks the simulator cannot give: a thumb on the 20 pt handle; a finger at a tab's outer bottom corner; a drag that ends low in
   fullscreen against the home gesture; a flick on the sheet; VoiceOver on the sheet and the cluster.

## 6. Not verified

The designer's two proposals were not read in full; Android's colour values not re-diffed; Compose iOS's VoiceOver treatment of nodes
under a scrim; the 95-case Kotlin count; any behaviour on hardware or on a device with a different corner radius.
