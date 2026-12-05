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
