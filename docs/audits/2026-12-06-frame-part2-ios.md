# The map frame, part 2: pre-build (dispatch `2026-12-06-frame-part2-ios.md`)

For the frame's coder. Record: RECORD -321, -331, -338, -340, -341. Read from the remote: the dispatch and those records on
`records-after-236`; the frame as merged in `app` (b347bb1); Android's `MapQuickSettings.kt` at Forager `pre-main` (the
three-dot button and its panel). Branch `app-frame-part2` from `origin/app` b347bb1.

Marks: **[read]** opened at the commit named; **[inferred]**; **[ruling]** an owner's ruling, cited.

The order is the dispatch's: the seams first, pushed as soon as they are green; then the landscape L; then the frame as the
default launch. Sections 2 and 3 are outlines here; each gets its own pre-build section, committed before its code.

## 1. The seams (pushed first)

All in package `com.zynergylabs.forager.app.frame`. Nothing in them is step 2's or step 4's own: no words, no settings, no
Journal rows. Each slot draws nothing until it is filled.

### 1.1 Where the slots are set

`MapFrameSlots` keeps its constructor (J's branch builds one) and its three slots become settable state, so a piece can
fill a slot after launch. The process has one: `mapFrameSlots()` (iOS, next to `mapFrameViewController`) returns the
`MapFrameSlots` every build of the frame draws, made once with the holder (`FrameProcess`, S1 of the review).

### 1.2 The strip: the evening lines and the three-dot button (-321 Q4, Q5)

```kotlin
// in MapFrameSlots
var eveningLines: (@Composable () -> Unit)?        // under the position line, inside the strip's card
var quickSettings: FrameQuickSettings?             // the three-dot button and its panel, when set

class FrameQuickSettings(
    /** The button's VoiceOver label; Android's is "Quick settings", ", Back by set" added while one is. */
    val label: () -> String = { "Quick settings" },
    /** A dot at the button's corner (Android's, while a Back by time is set). */
    val marked: () -> Boolean = { false },
    val content: @Composable FrameQuickSettingsScope.() -> Unit,
)
interface FrameQuickSettingsScope { fun close() }
```

- **The button** [read, `MapQuickSettings.kt:116`, `:182`]: a 36 pt square at the right end of the strip's first line, the
  "36 pt, as Android" ruling; it takes touches across its whole square (no clip), as Android's does after its own finding.
  The icon is a vertical three-dot drawn like the frame's other icons. The frame owns it; step 2 owns what it opens.
- **The panel host** ("A panel, as Android"): the panel hangs from the button's bottom edge at the strip's right, at the
  map chrome's 0.8 with the hairline, at most 320 pt wide, inside the safe area. It stays open after a choice (Android: so
  the time just set shows); a tap anywhere outside it, or `close()`, closes it. Its content is the slot's. Tags
  `frame.strip.quickSettings` (the button) and `frame.quickSettings.panel`.
- **The evening lines** sit under the position line; the slot gives the frame its lines (Android's sundown and Back by).

### 1.3 The Journal page's content (-338 Q1)

```kotlin
var journal: (@Composable (contentPadding: PaddingValues) -> Unit)?
```

The frame draws the page's title "Journal" and gives the content the room under it: `contentPadding` holds the safe area's
sides and the room above the tab bar, so a list can scroll under the bar's edge and still end above it. Empty page, as now,
while unset.

### 1.4 The sheet's two rest heights (-338 Q5, "Two heights, iPhone rule")

```kotlin
enum class FrameSheetHeights { FIT, HALF_AND_FULL }
class FrameSheet(onDismissed, heights: FrameSheetHeights = FrameSheetHeights.FIT, content)
```

- `FIT` is today's sheet, unchanged: its content's height; closes past 80 dp (or a third of a shorter sheet) or on a flick.
- `HALF_AND_FULL`: the sheet is as tall as the window under the safe area's top and a 16 pt gap, and rests at half the
  window or full. It opens at half. A drag ends at the nearer rest, or the next rest in the flick's direction (700 dp/s, as
  the close); a drag down from half past the close rule closes it. The grabber's VoiceOver action is "Close", as now;
  `FrameSheetScope` gains `expand()` and `collapse()` so content can move between the rests (and VoiceOver users can, from
  content).
- The rule for where a drag ends is a pure function (`sheetRestAfterDrag`), tested in Kotlin.

### 1.5 The share seam (-338: "sharing through the system share sheet")

```kotlin
interface FrameShare {
    /** Shows iOS's share sheet for the file at [path]; [onFinished] once, with what happened. */
    fun shareFile(path: String, onFinished: (FrameShareResult) -> Unit)
}
enum class FrameShareResult { SHARED, CANCELLED, FAILED }
```

`MapScreenState.share` holds it. On iOS (`IosFrameShare`) it presents a `UIActivityViewController` whose one item is the
file's `NSURL` (`fileURLWithPath`), from the key window's top view controller, with a popover source set (an iPad would
otherwise crash on present [general]). The completion maps to the result (completed, cancelled, an error). `FAILED` when
the file does not exist or no view controller can present it, never a silent nothing. The test seam: the presenter is
injected, so a Kotlin test checks the items and the result mapping without showing anything; and a UI test (launch argument
`frame-share-file`, test mode only) shares a small file the app writes to its temporary folder, finds the system's share
sheet, closes it, and reads `shareResult=CANCELLED` from the probe.

### 1.6 Tests, red first

T: the Kotlin tests (`FrameSheetRestTest`, `FrameShareTest`) and UI tests that fill the slots in test mode (launch
argument `frame-test-slots`: a quick-settings panel with a line and a close button, an evening line, Journal content, and
a two-height sheet): the button's presence and placement in the strip at 36 pt, inside the safe area; touches at five points
of its square open the panel; a tap outside closes it, the close button closes it; the evening line under the position;
the Journal content under the title and above the tab bar; the two-height sheet opening at half, dragged to full, back to
half, then closed; the share sheet shown and cancelled. Predicted red at T for want of the slots (unresolved names in
Kotlin; no `frame.strip.quickSettings` in UI). A plant: the panel not closing on an outside tap.

## 2. The landscape L (before its code)

Read [read, Forager `pre-main`]: `LandscapeLCluster.kt` (the L's layout), `CompactMapIconCluster.kt` (the landscape bar and
pill), `MapIconClusterPositionState.kt` (the landscape side kept as the port or punch-hole side), `AvailabilityMapIconCluster.kt`
(clamps, handles, the landscape top limit).

**Android's L.** In a landscape window the cluster is an L, the owner's: "on either side it looks like an L. On the right
side it just looks like an inverse L". The bar on top, its rows 48 apart with no spacing, each row taking touches across its
whole 48 square, one layer at the standing 0.8 fill with the hairline; an 8 dp gap; the pill turned sideways (96 by 48) under
it, its outer end flush with the bar's outer edge, so Record sits under the bar's column and Return reaches inboard. Nothing is
drawn around the two shapes, and the gap is the map's. The minimise handle is 48 tall in landscape. The side is kept as the
port side or the punch-hole side, not left or right, so turning the phone from one landscape to the other keeps the cluster on
the same edge of the device; it starts on the punch-hole side. Side and height persist per orientation (portrait apart).

**On iPhone, here:**
- The same L, with this frame's three rows (144 pt), the same 8 pt gap and the pill slot turned sideways: a new slot,
  `landscapeClusterPill(onLeftSide)`, defaulted, next to `clusterPill`; J fills both (Android has `pill` and
  `landscapePill`). With the slot empty the L is the bar alone.
- The punch-hole side is the Dynamic Island's side: the frame asks the window scene for its interface orientation (island
  on the left in landscape right, on the right in landscape left [general; checked by a UI test reading the probe]). The
  landscape placement's side is stored as "on the island side", starting there.
- Placed inside the safe area on both sides and clamped as in portrait (below the strip, above the tab bar or the home
  indicator), the clamp using the L's whole height.
- Not in this piece: Android's slide of the L under the navigation display and its fixed-left side while navigating
  (RECORD -766, -955 on Android): they follow J's navigation display.

**Tests, red first** (landscape, the slot filled in test mode with two 48 squares): the L's shape (bar 48 wide with three
48 rows, the pill 8 pt under it, its outer end flush with the bar's outer edge); the cluster on the island's side by default
in both landscapes, after a turn from one to the other; a drag to the other side kept across a relaunch and apart from
portrait; a drag on the map in the L's gap moves the camera; inside the safe area. Screenshots in both landscapes. A plant:
the side stored as screen-left, so the turn moves the cluster off the island side.

## 3. The frame as the default launch (before its code)

**Now** [read, `MainViewController.kt` and `app.yml` at this branch]: a launch with no argument shows A1's single colour;
`map-frame` shows the frame; `a2-local` A2-2's map; `g-location` and `g-cancel` A1's screen with the Core Location harness.

**After:**
- A launch with no argument shows the frame. A1's screen is shown for `a1`, and for `g-location` and `g-cancel` as now: the
  G harness keeps A1's screen, so the frame's own location collection never runs beside the harness and its
  `CoreLocationWrapper` lines never mix into G's parsed stdout. `a2-local` is unchanged. `map-frame` stays accepted (the frame,
  as with no argument), so the UI tests' launches do not change.
- `IosAlerts`' install and the start time stay first in `MainViewController()` for every launch.

**Each gate, before and after** (all in `app.yml`'s app-bundle; nothing loosened, each still reads the same evidence):

| Gate | Before | After |
|---|---|---|
| A1's launch: "A1: first frame drawn" within 120 s | launched with no argument | launched with `a1` |
| A1's colour check on `after.png` (E0218A, tolerance 8, 0.98) | the no-argument launch's screenshot | the `a1` launch's screenshot (same step, same thresholds) |
| The control: the colour check fails on `before.png` | unchanged | unchanged |
| The launch calls of `IosAlerts.installAtLaunch` (one "called again" line) | the A1 launch's stdout | the `a1` launch's stdout (both calls run on every launch) |
| A2-2's gates (`a2-local`) | unchanged | unchanged |
| G's route, cancel and denied gates (`g-location`, `g-cancel`) | A1's screen | A1's screen (unchanged) |
| **New:** a launch with no argument shows the frame | none | a no-argument launch prints "FRAME: launched" within 120 s, and its screenshot fails the E0218A check (A1's colour is not the screen) |

**Tests, red first:** the new app-bundle gate; a UI test that launches with no frame argument (only the probe's) and finds the
frame. Predicted red at T: the no-argument launch still shows A1's screen. A plant: the A1 launch step's `a1` removed, so A1's
gates see the frame: predicted red at "A1: first frame drawn".

## 4. What a simulator cannot show

The share sheet's targets on a real iPhone (AirDrop, Messages, Files with iCloud) and whether a GPX file opens in them; a
thumb on the 36 pt button; the two-height sheet's feel under a finger.

---

# Post-build (RECORD -341, -346)

Every iOS result is **simulator-checked**.

## 5. What landed

| Commit | What |
|---|---|
| b8fe8a2, 55c6340, 9d89068 | This pre-build: section 1 (the seams), then 2 (the L) and 3 (the default launch), each before its code |
| 93fb972 | Seams, T: `FrameSheetRestTest`, `FrameShareTest`, five UI tests in `MapFrameSeamsUITests` |
| 78055a1 | Seams, C: the settable `MapFrameSlots` (old three kept by name and order) with `eveningLines`, `quickSettings`, `journal`; `mapFrameSlots()`; the 36 pt three-dot button and its panel host; the Journal content slot; `FrameSheetHeights`, `sheetRestAfterDrag`, `expand()`/`collapse()`; `FrameShare`/`IosFrameShare`, `MapScreenState.share`; `FrameTestMode.kt` |
| 1d38890 | The L, T: `ClusterSideTest`, four UI tests in `MapFrameLandscapeUITests` |
| 806b33b | The L, C: `LandscapeL` in `FrameCluster.kt`, the `landscapeClusterPill` slot, the side kept as "on the island side", `FramePlatform.islandOnLeft` |
| 2d12218 | The default launch, T: A1's launch with `a1`; a gate and a UI test that a no-argument launch shows the frame |
| a4b4f36 | The default launch, C: `MainViewController()` |
| f19d174 | `FrameMessage.onEnded` (RECORD -346), with two `FrameMessagesTest` cases, code and tests together |
| 88ab03b, a9d52a4, 2a10b51 | Workflow comments, and the north test's turn tried up to three times |
| f36bbaf, 47f5e06, aad01c5 | Merges of `origin/app` (the CI trim, docs, MGRS and ci-trim-2); the brouter.yml touch lines dropped (RECORD -357) |
| c8ccea7, 691e832 | Two UI test timing fixes (section 6) |

## 6. Evidence

The merge-time check (`full.yml`) on the head with `origin/app` merged in: FULL-CHECK. Earlier full checks found two
timing failures in the UI tests on the macOS 15 runners, each fixed in the test, not in what it checks: a short message's
four seconds outlasted by a slow launch (full 47970048734, app 47970072403; c8ccea7 posts it five seconds after launch),
and the dot's ring looked for in one screenshot before the map drew it (full 48014702029, app 48014720360; 691e832 looks
for up to 10 s). On the macOS 26 runners before the trim, the north test's synthesized turn once moved the map a degree
(app 47812071020; 2a10b51 tries the turn up to three times).

**Red first.**
- Seams, T 93fb972, app 47744001711: the five new UI tests red ("no three-dot button", "no evening line", "no Journal
  content", "no sheet", "the share sheet was not presented"), 17 others passed; Kotlin red on the missing names. As predicted.
- The L, T 1d38890, app 47772969572: its first attempt was cancelled in the queue (not by this coder); its rerun
  (attempt 2) was red in exactly the four new landscape UI tests ("no island side in landscape") and in Kotlin on
  `clusterScreenLeft`/`clusterStoredSide` (unresolved), as predicted.
- The default launch, T 2d12218, app 47773105636: red in exactly `testALaunchWithNoFrameArgumentShowsTheFrame` ("a launch
  without map-frame did not show the frame"; 26 others passed, the L's four among them) and app-bundle's new gate ("no
  'FRAME: launched' line", and the screenshot passed A1's colour check); A1's gates green with `a1`. As predicted.

**The plants** (`app-frame-part2-plant`, never to be merged).
- 1, a5d50f0 (a4b4f36 plus: a tap outside the quick-settings panel does not close it), app 47773197865: app-ui 26 of 27,
  red in exactly the predicted test at "a tap on the map did not close the panel"; every other job green.
- 2 and 3 in one run, f2952fd (a4b4f36 plus: the landscape side kept as screen-left; app.yml's A1 launch without `a1`), app
  47812009914:
  - 3: app-bundle red at exactly the A1 launch step ("no line 'A1: first frame drawn'"); its one error. The privacy
    manifest's FAIL lines in that log are its controls' expected ones.
  - 2: app-framework red in `ClusterSideTest.onTheIslandSideFollowsTheIslandAcrossATurn` and app-ui in
    `testTheLStartsOnTheIslandSideInBothLandscapes` ("landscape right: not on the island side"), as predicted.
  - **Not predicted, in the same run:** app-ui's `testALongPressDragMovesTheClusterDownAndPastNinetySixPointsToTheLeft`
    (the portrait cluster did not follow a drag: 0 against 60) and app-framework's
    `IosRecordingAlertTest.theHolderBeginsFeedsAndEndsTheWatch...` (K's). Neither touches the planted code (the plant
    changes the side only in landscape); both passed on every other run here. Not diagnosed; reported as unexplained.

**Screenshots** (the run's `frame-ui` artifact): the quick-settings panel, the Journal's content, the two-height sheet at half
and full, the share sheet, the L in both landscapes (captures are unrotated: read the layout from the tests).

## 7. Notes for the planner

- **The landscape strip.** In landscape the strip still spans the window's top, three lines tall with an evening line, which
  leaves the map little height on an iPhone in landscape (seen in the L's screenshot). Android's landscape strip sits in a
  top corner beside the search pill; that layout was not in this dispatch.
- **Compose's 48 pt touch minimum** widens the 36 pt three-dot button's touch area beyond its square, as it did the 20 pt
  handle; the tests check the 36 pt square from the probe's layout. Android's button meets the same rule (Compose there too).
- **The L's pill slot is J's**: `landscapeClusterPill(onLeftSide)`, Record outer, Return inboard.
- **The share seam** presents from the key window's top view controller; on an iPad (not a target) it sets a popover source.
- **Not done here:** Android's slide of the L under the navigation display and its fixed-left side while navigating (they
  follow J's display); the landscape strip's corner layout.

## 8. What a simulator cannot show

As section 4, and: the L under a thumb in both landscapes; the share sheet's real targets (AirDrop, Messages, Files).

## 9. The independent review's fixes (S1 to S8.1)

Tests and code in one commit, pushed once with the full check after; not run red first in CI, except S2's gate, which has
its own plant.

- **S1, one installer per slot.** What the four dependents install (read on their branches): step 2's screen
  (`app-step2-screen`) sets `eveningLines` and `quickSettings`; the Journal (`app-journal`) sets `journal`; night mode
  (`app-night-mode`) builds its own `MapFrameSlots(toolsPage = ...)`; J (`app-record-screen`) builds its own
  `MapFrameSlots(clusterPill, topCard, mapLayers)` on each composition and passes it to `MapFrame`, not the process's.
  Two slots now hold keyed sections in a stable order, because more than one piece will fill them: the quick-settings panel
  (step 2's sections now; Android's panel also holds the off-track reminder and the battery saver, other pieces' settings)
  and the map layers (J's way back now; Records and offline areas later). `addQuickSettings(key, order, section)`,
  `removeQuickSettings(key)`, `addMapLayers(key, order, layers)`, `removeMapLayers(key)`. Every other slot
  (`clusterPill`, `landscapeClusterPill`, `topCard`, `eveningLines`, `journal`, `toolsPage`) takes one installer: a second,
  different install is refused, logged ("FRAME SLOT: ...") and kept in `refusals`, the first kept; null empties it. The old
  `quickSettings` and `mapLayers` setters still compile, as one installer's section under their own key. `toolsPage` is
  added here (night mode's slot) so the two branches meet on one shape. An emptied panel slot resets the open flag.
  `MapFrameSlotsTest` (five cases).
- **S2, test arguments in a Release build.** `frame-ui-test` (and with it every test argument, `IosFrameShare.onPresented`,
  and `frame-reset-placement`) acts only in a debug binary (`kotlin.native.Platform.isDebugBinary`); a Release launch prints
  "FRAME: launched (a Release build: the UI test argument ignored)". The UI tests run on Debug, as before. app-release-device
  gains a Release build for the simulator and a gate that launches it with `frame-ui-test frame-test-slots`. Not changed, as
  asked: `a1`, `g-location`, `g-cancel` and `a2-local` are live in a Release build (`MainViewController()` reads them
  whatever the build); `map-frame` too, which only names the default.
- **S3, documented** in `FrameMessages`' comment: `onEnded` is called for a waiting message dismissed before it was shown;
  an `UNTIL_DISMISSED` message holds the queue; the bar waits under a sheet, its time not running; nothing is called on
  process death.
- **S5.** A two-height sheet's grabber carries "Expand" and "Collapse" custom actions for VoiceOver and Switch Control; a
  one-height sheet's carries none. `FrameSheetSemanticsTest` drives both.
- **S6, reported.** Across a turn: an open quick-settings panel stays open (its flag is the holder's) and hangs from the
  button's new place, laid out again; a two-height sheet keeps its rest (half or full; the host's), its height worked out
  again from the new window. Neither is tested. A turn from landscape left to landscape right flips `islandOnLeft` and the L
  moves to the island's side: tested (`testTheLStartsOnTheIslandSideInBothLandscapes`). **For the owner, the landscape
  strip:** on an iPhone 17 in landscape (402 by 874 points, as an iPhone 17 Pro [inferred, same logical size]), with one
  evening line the strip ends at 108.7 pt and the tab bar starts at 318 pt, so the map shows in 209 pt of the window's 402
  (the probe of app run 47812009914's landscape test). The screenshot: app run 47773197865's `frame-ui` artifact,
  `frame-landscape-l-light`.
- **S7.** The three-dot button draws and lays out its 36 pt square as before, and takes touches across a 44 pt square over
  it (a `requiredSize(44)` box centred on it, nothing drawn). The UI test taps 20 pt from its centre on each side and reads
  the hit square's 44 from the probe. Compose's own widening of small controls would also reach those points; the 44 is now
  the frame's, not left to it.
- **S8.1.** The long-press drag test waits for the cluster's frame to settle before it drags. Its hold is left as it is
  here; `ci-flaky`'s 3 s hold touches other lines of the same file.
