# The map screen's frame on iOS: pre-build (dispatch `2026-12-05-map-frame-ios.md`)

For an iOS coder. Record: RECORD -244, -245, -305, -313. Rules as in `docs/dispatches/2026-12-04-repositories-ios-build.md`.
Read from the remote: the dispatch on `records-after-236` (0db7fcf); RECORD -244, -245, -305, -313 there; the designer's
proposals `docs/design/2026-12-02-ios-habits-and-screen-order.md` (`design-d1`) and `docs/design/2026-12-04-ios-record-screen.md`
(`design-j1`); J's pre-build `docs/audits/2026-12-05-record-screen-ios.md` (`app-record-screen`, a1b0efc). In Forager,
`pre-main` 2e4199692: `CompactMapIconCluster.kt`, `AvailabilityMapIconCluster.kt`, `MapIconClusterPositionState.kt`,
`MapIconBar.kt`, `MapIconBarHandles.kt`, `MapChrome.kt`, `CompactMapTopStrip.kt`, `CompassElevationStrip.kt`,
`AvailabilityNavigationUi.kt` (the tabs), `MapChromeSnackbar.kt`, `ScaffoldSnackbarHost.kt`, `MapControlToasts.kt`,
`LiveLocationPuck.kt`, `MapPosition.kt`, `ShownPosition.kt`; `shared/` at this repository's pin. MapLibre Compose 0.20.0's
own source and docs (its `LocationIndicatorLayer`, camera and location pages). Branch `app-map-frame` from `origin/app`
2307dfa (I merged, as the planner asked).

Marks: **[read]** opened today at the commit named; **[inferred]** my reasoning; **[ruling]** an owner's ruling, cited.

## 1. What is built here, and what is not

Built: the frame of the map screen, behind a new launch argument (`map-frame`), over A2-2's test map: the cluster, the top
strip, the tab bar, the message bar, the sheet host and the position dot, with the slots and the screen-state holder J plugs
into. Not built: J's pill, its words, its permission flow, the way back's line, Journal's and Tools' contents, real tiles.

The default launch keeps A1's screen and `a2-local` keeps A2-2's, because both are gated in `app.yml` and a gate is not
loosened. When the frame becomes the default screen is the planner's to say (section 9, F1).

## 2. Each Android element and its iOS form

| Android [read] | iOS form here | Ruling |
|---|---|---|
| The cluster: one container at 0.6 holding the bar and the pill at 0.5 each, composite 0.8, 1 dp hairline (`MapChrome.kt:135`, `:158`, `:168`); five rows, 48 dp each: fullscreen, reset to north, centre on my location, map type, add (`MapIconBar.kt`) | The same container, fills and hairline. Rows this build can make true: **fullscreen, reset to north, centre on my location.** Map type and add are **absent**, not disabled: iOS has one map and no trip planning or find logging yet, and Android's own rule for a row with nothing behind it is "hidden, not disabled" (`MapIconBar.kt`, `mapModePickerEnabled`'s doc). They join in their own pieces. | -245 "Designer's picks": "the map's controls as on Android" |
| The pill (Record above Return) under the bar, inside the container (`AvailabilityMapIconCluster.kt`, `bar` then `pill(onLeftSide)`, 8 dp apart) | A slot in the same place: `clusterPill(onLeftSide)`. J fills it. Nothing is drawn there until J does. | -305 Q1 "In the cluster" |
| Drag: a long press on the minimise handle (or the restore handle) then drag; vertical offset from the vertically centred rest; a sideways drag past 96 dp commits the other side; clamped between the strip's bottom and the tab bar's top (the window's bottom in fullscreen), keeping one 48 dp target on screen (`AvailabilityMapIconCluster.kt`, `clampBelowChromeVerticalOffset`, `release`) | The same gesture, threshold and clamps, with the top and bottom bounds taken inside the safe area (section 3). | -245; design-j1 2.3's edge table |
| Minimise: the 20 x 72 dp handle at the bar's mid-height on its outer edge ("Hide map controls"); the 48 dp restore handle ("Show map controls") (`MapIconBarHandles.kt`) | The same sizes, words and places. | -245 |
| Side and height kept across restarts, per orientation; minimised kept only while the app runs (`MapIconClusterPositionState.kt`, RECORD -711 there) | The same: side and height in `NSUserDefaults`, portrait and landscape apart; minimised in the holder only. | Field rule 5 (user-set state persists) |
| Landscape: the L (`LandscapeLCluster`), bar sideways, pill beside it | **Not in this build.** In landscape the portrait column is used, inside the safe area on both sides. The L is its own piece (section 9, F2). | Departure from "as on Android", reported |
| The top strip: a full-width card below the search pill, heading, elevation and the position (MGRS by default, decimal by tap), Back by and sundown lines, three-dot quick settings; while navigating the navigation info inside the same card under a line (`CompactMapTopStrip.kt`, `CompassElevationStrip.kt`) | The card at the top, full width inside the safe area, 0.8 fill, hairline on its bottom and sides. Inside it: **a readouts slot** and **the top card slot** under a 1 dp line. This build fills the readouts with two things it can make true: **"Compass unavailable"** (Android's own words for no sensor, `AvailabilityMapControlsUi.kt:556`; iOS has no compass piece) and **the position in decimal degrees** from the dot's fix, or Android's **"Location services unavailable"** (`NavigationHudText.kt:38`) with none. No search pill (search is not in the first release, -244). No elevation, no MGRS, no quick settings yet (section 9, F3). | -245, -244 |
| Bottom tabs: List, Seasonal, Maps, Journal, Tools; Tools a drawer (`AvailabilityNavigationUi.kt:109`) | **Maps, Journal, Tools**, Tools a real page; at 0.8 over the map, opaque elsewhere; icon and label; off screen in fullscreen. Journal and Tools are empty pages with their titles. | -245 "Designer's picks" (Tools a real tab page; the bar shows Maps, Journal and Tools) |
| The message bar: Material's snackbar layout with the app's 0.8 fill and hairline over the map; message, optional action, optional "Dismiss"; above the bottom bar (`MapChromeSnackbar.kt`, `ScaffoldSnackbarHost.kt`) | The same layout and words, posted through the holder (section 5). Durations as Material's: short 4 s, long 10 s, or until dismissed. A message about something that failed or stopped is posted "until dismissed" by its caller. | -245 "App's message bar" |
| Sheets: Material bottom sheets | A host: the sheet rises from the bottom over a scrim, with a grabber; a swipe down or a tap on the scrim closes it and tells the caller. Fixed to its content's height (J's stop sheet is two buttons). | -245 "Android's, iPhone rules" |
| The position dot: MapLibre's puck with its accuracy circle; looks Precise, Approximate (a refused fix), Last known (grey) by `shownPosition`; stale (30 s to 5 min) dimmed; camera follows the dot from the first fix at zoom 16 until the person moves the map; locate brings the follow back (`LiveLocationPuck.kt`, `MapPosition.kt`, `ShownPosition.kt`) | MapLibre Compose's `LocationIndicatorLayer` (the native location indicator layer) with the accuracy circle. The same four looks by the same rule, ported as a pure function over fixes from `:shared`'s `fixFreshness` and `coreLocationFixTreatment`'s provider (a coarse fix is Android's "refused"). The same follow, zoom and break-on-pan. | -245; field rule 4 |
| Locate: asks for location permission when it has none, then centres; "Location permission denied. Can't center on your position." and "Couldn't determine your location." (`MainActivity.kt:562`, `MapControlToasts.kt`) | The same: when the status is not determined, the system's While Using prompt (the approved purpose string already in the plist); denied or restricted: the first words in the bar; no fix within the wait: the second. | Section 9, F4 |

Font: the frame uses the system font in this build. "Noto Sans on both" (-245) needs the font files in the bundle and is
its own piece (section 9, F5).

## 3. Placement against the safe area

The window is drawn edge to edge (the Swift host ignores the safe area, `ForagerApp.swift`); the frame reads the safe
area from Compose (`WindowInsets.safeDrawing`) and places:

- **Strip:** its card's top edge at the top of the window, its content below the top inset (status bar, Dynamic Island);
  its sides inside the left and right insets.
- **Tab bar:** its fill to the window's bottom; its items above the bottom inset (the home indicator); sides inside.
- **Cluster:** its sides inside the left and right insets with the 8 dp edge inset; its highest top the strip's bottom;
  its lowest bottom the tab bar's top, or the bottom inset in fullscreen.
- **Message bar:** above the tab bar (above the bottom inset in fullscreen), inside the side insets.
- **Sheet:** its content above the bottom inset; its fill to the window's bottom.

## 4. VoiceOver, light and dark

- Labels, Android's words: "Fullscreen" / "Exit fullscreen", "Reset orientation to north", "Center on my location", "Hide
  map controls", "Show map controls"; tabs "Maps", "Journal", "Tools" with the selected one marked selected; "Dismiss" on
  the message bar; the sheet's grabber "Close". Every control is a button to VoiceOver.
- Light and dark follow the system (Android's own night mode is not ported): Android's light and dark container colours,
  hairlines and content colours (`Color.kt`, `MapChrome.kt`, `Theme.kt`). Screenshots of both are kept.

## 5. The seams J builds against

All in `app/src/commonMain/kotlin/com/zynergylabs/forager/app/frame/`, package `com.zynergylabs.forager.app.frame`.

```kotlin
/** What later pieces plug into the frame; every slot defaults to nothing. */
class MapFrameSlots(
    /** Under the cluster's three buttons, inside its container: Record above Return. [onLeftSide] is the cluster's side. */
    val clusterPill: (@Composable (onLeftSide: Boolean) -> Unit)? = null,
    /** Inside the strip's card, under a 1 dp line (Android's portrait navigation info). */
    val topCard: (@Composable () -> Unit)? = null,
    /** Map layers above the base style and below the position dot (the way back's line). MapLibre Compose layer content. */
    val mapLayers: (@Composable () -> Unit)? = null,
)

/** The screen-state holder: one per process, made once and kept above the tabs. */
class MapScreenState {
    val messages: FrameMessages          // post(FrameMessage): FrameMessageHandle; handle.dismiss()
    val sheet: FrameSheetHost            // show(FrameSheet); dismiss()
    var tab: FrameTab                    // MAPS, JOURNAL, TOOLS
    var isFullscreen: Boolean
    val position: State<FramePosition?>  // the dot's fix and look, read-only
    fun usePositionFixes(fixes: Flow<LocationFix.Update>?)  // J's newest kept fix; null returns to the frame's own
}

data class FrameMessage(
    val text: String,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null,
    val withDismiss: Boolean = false,
    val duration: FrameMessageDuration = FrameMessageDuration.SHORT,   // SHORT 4 s, LONG 10 s, UNTIL_DISMISSED
)

class FrameSheet(
    val onDismissed: () -> Unit = {},    // a swipe down, the scrim or dismiss(): the caller is told once
    val content: @Composable FrameSheetScope.() -> Unit,   // FrameSheetScope.dismiss()
)
```

- Messages show one at a time in posting order, as Material's host does; `post` returns at once.
- The frame's own position comes from a foreground `IosLocationTracker` collection, only while the app is in front and
  location is allowed; it never asks for permission except on locate (F4). `usePositionFixes(flow)` replaces it with J's
  fixes so the dot and the way back's line come from the same fixes.
- The holder does not hold the recording: J's state holds `IosRecording` and plugs into these.
- J's UI tests use the target below and the frame's tags (`frame.*`, section 6).

## 6. How it is tested

The app has no UI test target. **I add one: an XCUITest target `ForagerAppUITests` in `iosApp/project.yml`, run by a new
macOS job `app-ui` in `app.yml`** (build for testing, a fresh iPhone 17 on iOS 26.2, run, screenshots exported from the
result bundle). J uses it. Compose's `testTag` is the iOS accessibility identifier (Compose Multiplatform 1.12.2,
`Accessibility.ios.kt:247` [read]), so a test finds an element by its tag and **taps it at screen coordinates**
(`XCUICoordinate`), never by a semantic tap (Forager's rule).

With the launch argument `frame-ui-test` the frame adds one element, `frame.probe`, whose label carries what a test cannot
read from the screen: the window's safe-area insets (from UIKit), the dot's fix and its screen point, and whether the camera
follows. Nothing else changes in that mode.

Tests, each red at T (no frame) for that reason:

1. Presence: strip, cluster (three buttons and both handles), tab bar (three tabs), map; each inside the safe area, in
   portrait and in landscape.
2. Tabs: Journal and Tools show their pages and hide the map's chrome; Maps brings it back.
3. Fullscreen hides the tab bar and the cluster may then go lower, never into the bottom inset; again restores it.
4. Drag: a long press then a drag on the handle moves the cluster down; a sideways drag past 96 dp moves it to the left;
   both survive a relaunch; a drag past the bounds stops at them.
5. Minimise and restore.
6. The message bar: a test-only post (in `frame-ui-test` mode the probe has a button that posts a "until dismissed" and a
   short message) shows above the tab bar, dismisses on "Dismiss", and the short one goes by itself.
7. The dot: location injected through `XCUIDevice.location` (location granted to the app by `simctl privacy` before the
   run); the probe's fix equals the injected one, the dot's point is at the screen's centre while following, and the
   screenshot has the dot's white ring there; after a pan, a new injected location moves the dot's point off centre and
   the ring is there.
8. The map keeps its touches (Forager's rule for anything over a map): a drag on bare map beside the cluster, under the
   strip and above the tab bar moves the camera (the probe's camera centre changes), and a touch is sampled at several
   points across each control's own bounds, not only its centre (Forager's "a finger is not a point").
9. Screenshots of each state in light and in dark (`XCUIDevice.appearance`).

Pure parts (the clamp, the shown-position rule, the message queue, the placement store) get Kotlin tests in `iosTest`,
added to `app-framework`'s gate list.

**The planted control:** on a throwaway branch `app-map-frame-plant`, the clamp's bottom bound taken without the tab bar
(the cluster may go under it); predicted red in test 4's bound check only.

The injected location is the public place `app.yml`'s G steps already use; no other place is committed.

## 7. Prior art

The designer's checks are taken as they stand (design-d1 2.2, 2.3, 2.4, 2.7; design-j1 2.2): an iPhone tab bar stays
visible and switches sections; a sheet has a grabber and closes on a swipe down; iOS has no toast; Apple's Maps keeps a
small stack of map buttons at the side. Added here [general]: moving something by long press then drag is iOS's own
(home screen icons, list reordering), so Android's gesture needs nothing learned on an iPhone. Nothing here departs from
these, except the landscape L (F2).

## 8. What a simulator cannot show

A thumb on the handle (its 20 dp width is Android's recorded exception); glare on the 0.8 fills; whether the home gesture
takes a drag that ends low on the cluster in fullscreen; real fixes (every simulated fix reports a fixed accuracy, RECORD
-282) and so the approximate and stale looks under trees; the battery cost of the foreground collection (it stops when
the app leaves the front).

## 9. For the planner (decisions beyond the dispatch, each to overrule)

- **F1.** The frame is shown with the launch argument `map-frame`; the default launch stays A1's.
- **F2.** No landscape L: the portrait column in landscape, inside the safe area. The L is its own piece.
- **F3.** The strip shows "Compass unavailable" and decimal degrees until the compass, elevation and MGRS pieces; no quick
  settings (step 2).
- **F4.** Locate asks for While Using when the status is not determined, as Android's locate asks. J's flow asks at Record;
  whichever comes first asks once.
- **F5.** The system font until Noto Sans is bundled.
- **F6.** Map type and add are absent until there is something behind them.
- New files only in `app/`, except one line in `MainViewController.kt` for the launch argument; `iosApp/project.yml` gains
  the test target; `app.yml` gains the branch, the job and the gate list's classes; `brouter.yml` gets this branch's touch.

---

# Post-build (RECORD -313, -319)

Every iOS result below is **simulator-checked** (iPhone 17, iOS 26.2, Xcode 26.2, GitHub's macOS runners), never "checked".

## 10. What landed

| Commit | What |
|---|---|
| 12441fd | This pre-build, before any code |
| fd0f61b | T: the XCUITest target `ForagerAppUITests` (15 tests), `app.yml`'s `app-ui` job and its gate (`tools/xcresult-tests.py`), four Kotlin test classes in the gate list, `brouter.yml`'s touch |
| b04f38c | C: the frame, new files under `app/src/commonMain/.../frame/` and `app/src/iosMain/.../frame/`, one line in `MainViewController.kt` |
| c38ce9e | The UI test target's floor at iOS 17 (`XCUIDevice.location` needs 16.4) |
| 9f1c8b6 | Fixes for five reds of run 47494244541 (section 12) |
| f079bcd | Merge of `app` 3df98a6 (the barometer) |
| 514890f | The launch seam (RECORD -319); the sheet's grabber a VoiceOver action only; the display-corner radius in the tests |
| 6622455 | Bounds tests read Compose's layout; test drags end on the screen; a short sheet closes on a third of its height |
| 07d05f4 | Merge of `app` 9be619d (K's off-track alert) |
| 9673eee | `IosAlerts.shared.installAtLaunch()` first in `MainViewController()`; the process start captured once per process |
| 6dd6703 | `IosAlerts.companion.shared.installAtLaunch()` in the Swift App's `init()` (RECORD -327), and its gate in app-bundle |
| 7813402, d92fd25 | Workflow comments only, so that all three workflows run on one head |

The planted control is on `app-map-frame-plant` (section 13), never to be merged.

## 11. Evidence

**The head d92fd25, all three workflows green:** app 47627738331 (app-klibs, app-framework, app-bundle, app-ui,
png-region), shared 47627738335, brouter 47627738442.

- **UI tests (app-ui, job 146012964525):** 15 of 15 passed, the light pass (14) and the dark pass (1); the gate
  (`tools/xcresult-tests.py`) named all 15.
- **Kotlin tests on the simulator (app-framework, job 146012964732):** the frame's 22 (`ClusterBoundsTest` 7,
  `ShownFramePositionTest` 7, `FrameMessagesTest` 5, `ClusterPlacementStoreTest` 3), and every earlier class as before;
  95 cases in the gate's list, none failed or skipped.
- **The launch gate (app-bundle, job 146012964573):** one "installAtLaunch called again" line in the A1 launch's stdout.
- **Red first:** T fd0f61b, app 47485408026: app-framework red on the frame's unresolved names (predicted); app-ui red
  on a test build error (not predicted, section 12). T' 96f0f28, app 47494252074: 15 of 15 UI tests red on "no
  frame.probe" (predicted).
- **An outside failure, rerun:** at 6622455 app-bundle went red on G's gate "update 1's timestamp ... is no raw fix's
  timestamp rounded down" (app 47604759714), which J's branch met too (RECORD -319) and this piece does not touch; the
  failed job's rerun was green (attempt 2), as was every app-bundle before and after it. Not diagnosed here.
- **Screenshots** (light and dark, simulator-checked): run 47627738331's artifact `frame-ui`, `screenshots/` (portrait,
  landscape, journal, tools, fullscreen, message, sheet, minimised, cluster on the left, dot following, dot after a pan)
  and `screenshots-dark/` (portrait with a message and a stale dot, journal, minimised). Read by eye on run 47604759714's
  copies: the frame in both appearances, the dot drawn where the probe puts it, a stale dot dimmed with its position.

## 12. What the runs found, and what changed

- **T's UI tests did not build** (run 47485408026, app-ui): `XCUIDevice.location` needs iOS 16.4 and the target took the
  app's 16.0 floor. Not the predicted reason. The floor went to 17.0 for the test target only (c38ce9e), and T was run
  again as T' on `app-map-frame-plant` (96f0f28 = fd0f61b plus that one change): run 47494252074, **15 of 15 red, each
  "no frame.probe: the frame is not shown"**, the predicted reason; app-framework red on the frame's unresolved names,
  as predicted.
- **The cluster's rounded clip took its buttons' corners** (run 47494244541): a touch 4 pt inside the fullscreen
  button's top-left corner reached nothing. The container and the bar are no longer clipped; their shape is drawn under
  rows that take touches across their whole 48 squares. This is Android's ruling (d) for its landscape bar, applied to
  the portrait column too; Android's portrait bar clips (a departure, to the planner).
- **The handle's frame** is reported 48 pt wide: Compose widens a small control's touch area to its 48 pt minimum. In
  landscape that reaches 14 pt past the safe edge, over the screen's edge. The test checks the handle's own 20 pt box
  against the safe area and says so.
- **A touch at a tab's outer corner** (398, 836), 4 pt from the screen's edge, never reached the app. The display's
  corners are rounded; the private corner-radius key reads 0 in the test runner, so the tests use 62 pt and leave out
  sample points outside that curve.
- **Dark:** `XCUIDevice.appearance` left the app light. app.yml now sets the appearance with `simctl ui` and runs the
  dark test alone in a second pass; the gate reads both result bundles.
- **The sheet's swipe** never closed it, under `draggable` and then under `detectVerticalDragGestures`. Two causes found:
  the grabber's own click took the swipe's start (it is now a VoiceOver action with no touch of its own), and the test
  dragged 300 pt down, past the screen's bottom, where iOS cancels the touch instead of ending it. Every test drag now
  ends 6 pt inside the screen. The sheet closes past 80 dp or a third of its own height, whichever is less.
- **The accessibility frames hid the plant.** At aabdf0b the planted control (the cluster allowed under the tab bar)
  was red in its Kotlin test but **green** in the two UI bounds tests: the cluster's handle sat at y 756, its cluster's
  bottom about 836, below the tab bar's top near 775, yet the accessibility frame of `frame.cluster` ended at or above
  the tab bar. The probe now reports the cluster's, the strip's and the tab bar's edges as Compose laid them out, and the
  bounds tests read those.

## 13. The planted control

`app-map-frame-plant`: `clusterBottomLimitPx` ignores the tab bar. Predicted red, and nothing else:
`ClusterBoundsTest.theBottomLimitIsTheTabBarsTopOutOfFullscreenAndTheHomeIndicatorsInIt`; the UI tests
`testADragStopsAtTheStripAndAtTheTabBar` and `testFullscreenHidesTheTabBarAndTheClusterStaysAboveTheHomeIndicator`.

**Red as predicted, and nothing else:** at 105e5ad (the plant on 6622455's code), app 47604767116: app-framework red in
`theBottomLimitIsTheTabBarsTopOutOfFullscreenAndTheHomeIndicatorsInIt` alone (expected 780, actual 866); app-ui 13 of
15, red in exactly the two bounds tests (the cluster's bottom at 840 against the tab bar's 776.5; out of fullscreen 825
against 776). shared 47604767122 green; brouter 47604767137 green on its rerun (attempt 1 failed fetching the msun
reference sources, a 503, outside). The plant at aabdf0b, before the probe, is what showed the accessibility frames
hiding it (section 12).

## 14. The launch seam (RECORD -319, -325, -327)

- `MainViewController()` calls `IosAlerts.shared.installAtLaunch()` first, then reads the process start time from
  `ProcessStart`, an object initialised once per process, so a SwiftUI rebuild of the view controller hands the frame
  the same value. J reads it as `MapScreenState.processStartEpochMillis`. Only the frame's launch (`map-frame`) hands
  it on; the other launches read it and use nothing.
- The Swift App's `init()` calls `IosAlerts.companion.shared.installAtLaunch()` (K's review N2), so the notification
  delegate is set before any view. `installAtLaunch` acts once per process; the second call, `MainViewController()`'s,
  prints that it did nothing, and app-bundle gates on that line in the A1 launch's stdout, which shows both calls ran.
  There is no control for that gate in this piece (a build without the Swift line, red on it, is not run).

## 15. Decisions beyond the dispatch (to overrule)

F1 to F6 as in section 9, and since:
- The minimise handle's tap box is 48 tall (Android's landscape figure), not 72: with three rows a 72 box would reach two
  buttons' outer edges.
- Full-square touches in the portrait column (section 12).
- A sheet closes on a third of its height when that is under 80 dp.
- The probe (`frame-ui-test` only) carries the layout edges and UIKit's own interface style besides the section 6 list.
- Light and dark are set from app.yml with `simctl`, not from the tests.

## 16. Conventions checked

As in section 7; nothing new departs, except full-square touches in portrait (Android clips there) and the sheet's
threshold.

## 17. What a simulator cannot show

As in section 8, and: whether a real finger at a tab's outer corner lands (the simulator dropped one); the touch area
Compose adds to the 20 pt handle, which reaches over the screen's edge in landscape; whether the dot's foreground-only
collection costs what it should behind the lock screen (reasoned from the code, not measured).

## 18. Not done here

The landscape L (F2); Noto Sans (F5); map type and add (F6); MGRS, elevation and the compass readouts (F3); a control
for the launch gate (section 14). The one-position-source wiring of RECORD -319 (the recording's fixes into
`usePositionFixes`) is J's.

---

# The review's fixes (RECORD -331): plan, before code

The review: `docs/audits/2026-12-06-map-frame-ios-review.md` on `review-map-frame` (c4c9ff6), nothing blocking. The owner
(RECORD -331, verbatim): "Fix S1–S5, then merge (Recommended)"; the test points: "Move it to 0,0". Not in this piece (the
owner, -331): MGRS, the landscape L, night mode.

## 19. What changes, and how each is shown

- **S1, one holder per process.** The screen-state holder, its cluster store and its platform (with its one
  `CLLocationManager`) move into a process-level object made on the first `mapFrameViewController()` call and handed
  back on every later call; the launch's test arguments (a clean placement, a message, a sheet) act only at that first
  call. A SwiftUI rebuild then keeps the tab, the sheet, the messages and the minimised cluster, and makes no second
  manager. Shown by a Kotlin simulator test that builds the view controller twice and reads the same holder and the same
  platform both times, the second build's arguments ignored.
- **S2, the tab corner rule stated, no fitted radius, no private key.** A tab's touch samples are its centre and four
  points 4 pt in from its corners, except that a sample within 16 pt of the screen's left or right edge and within 64 pt
  of its top or bottom (the display's corner region on any current iPhone) is taken 16 pt in from that side instead. Stated
  once in the support file; the radius read and its print go. A finger at a tab's outer bottom corner stays on the device
  list.
- **S3, the sheet.**
  - It closes on a downward flick (lifted at 700 dp per second or more downward) as well as past the distance (80 dp,
    or a third of a shorter sheet).
  - The grabber takes the touch drag (it has no touch of its own, so the drag is the sheet's) and keeps its VoiceOver
    action, "Close".
  - The scrim gets the VoiceOver label and action "Close", and while a sheet is up everything under it is hidden from
    VoiceOver, so the sheet is the only thing VoiceOver reaches (the probe stays, for the tests). Compose
    Multiplatform's iOS escape gesture (two-finger Z) is not checked here [unverified].
  - Tests: a Compose test on the simulator (`ui-test`, added to `:app`'s iOS tests) drives the grabber's and the
    scrim's Close actions by semantics, the one place a semantic action is the thing under test, and shows the nodes
    under the sheet hidden; a UI test flicks 20 pt fast (closes) and drags 20 pt slowly (stays).
- **S4, the launch gate's control.** A throwaway plant on `app-map-frame-plant` deletes the Swift `init()` call;
  predicted red only in app-bundle's launch gate step ("Both launch calls of IosAlerts.installAtLaunch ran").
- **S5, a message under a sheet.** It waits: the bar is not shown while a sheet is up, and its timer starts when it shows
  after the sheet closes. Why waiting, not above the sheet: the bar sits at the bottom, where a sheet's buttons are (J's
  stop sheet), so drawing it above would cover them; and a message that is never on screen should not use up its time.
  Shown by a UI test: a sheet and a short message at launch; no bar while the sheet is up; after the sheet is closed the
  bar shows and then goes by itself.
- **The test points to 0,0.** The three places in `MapFramePositionUITests.swift` become synthetic points at and near
  0,0 (0,0; 0.0025,0.0020; 0.0030,0.0008), so the dot still moves on screen; G's steps in `app.yml` are not changed.
- **For J (the review's N1, N2):** `usePositionFixes(flow)` collects only while the frame is composed (a no-replay
  `SharedFlow` loses what it emits outside that; the held fix keeps the dot); `FrameMessages` and `FrameSheetHost` are
  main-thread only; `processStartEpochMillis` is the first `MainViewController()` call's wall-clock time.

## 20. The review's fixes: what landed and the evidence (RECORD -331)

Simulator-checked. Tests and code landed together for S1, S2, S3 and S5, not red first; S4's evidence is its plant.

| Commit | What |
|---|---|
| e9051c7 | Section 19, the plan, before code |
| 7736758 | S1 `FrameProcess`; S2 the stated tab rule; S3 flick, scrim "Close", VoiceOver hidden under a sheet, `FrameSheetSemanticsTest` (Compose `ui-test` added to `:app`'s iOS tests), the flick UI test; S5 a message waits under a sheet, its UI test; the Swift test points to synthetic ones |
| 9977ae2 | `FrameProcessTest` makes no view controller (the test process crashed in a later class, IosRecordingFixesTest, at 7736758, app 47648390517; inferred: an unshown view controller freed off the main thread); the points moved just off 0,0, since a location injected at exactly 0,0 brought no fix in 30 s |
| 8fd9ad8 | The flick's speed the larger of the velocity tracker's and the drag's own average (a fast 20 pt flick read as none in app 47656489657; it had closed the sheet in 47648390517) |
| 440bec2 | Merge of `app` 52e3d2a (step 2's alerts, iOS's SQLite, the privacy manifest) |

**The head 440bec2, all three workflows green:** app 47733303110 (app-framework, app-klibs, app-ui, app-bundle,
app-release-device, png-region), shared 47733303128, brouter 47733303047.
- UI tests: 17 of 17 passed (the 15 before, plus `testTheSheetClosesOnAFastFlickAndNotOnASlowShortDrag` and
  `testAMessagePostedUnderASheetWaitsUntilItCloses`); the sheet test now also finds the tab bar and the cluster absent
  from the accessibility tree while the sheet is up.
- Kotlin on the simulator: 134 cases in 25 classes in the gate's list, none failed; the frame's 25: ClusterBounds 7,
  ShownFramePosition 7, FrameMessages 5, ClusterPlacementStore 3, FrameProcess 1, FrameSheetSemantics 2.

**S4's plant** (`app-map-frame-plant`, the Swift `init()` call removed, nothing else changed from 8fd9ad8): app
47661029993 red in app-bundle at exactly "Both launch calls of IosAlerts.installAtLaunch ran" ("no 'IosAlerts:
installAtLaunch called again' line"); every other app-bundle gate OK, and app-framework, app-ui, app-klibs and
png-region green; shared 47661029968 and brouter 47661029953 green. The gate shows both calls ran; as the review says, it
does not show the Swift call came first.

**Outside reds, not this piece's code:** 8fd9ad8's app-framework failed one assertion of `IosRecordingTest`, the
barometer's line (app 47661022118), which passed on the plant's identical Kotlin code minutes later (47661029993) and on
440bec2; not rerun (the merge's head followed), not diagnosed.

**What the fixes leave open:**
- S3: Compose Multiplatform's iOS escape gesture (two-finger Z) on the sheet is not checked; VoiceOver's reach while a
  sheet is up is shown through the accessibility tree XCUITest reads, not with VoiceOver itself.
- S2: a finger at a tab's outer bottom corner stays on the device list.
- N3 (the review): beyond the three plants (the cluster's bound, the launch call), no test here has been shown red for its
  own reason; the T and T' reds show only that each test needs the frame.
- Not in this piece (the owner, -331): MGRS, the landscape L, night mode.
