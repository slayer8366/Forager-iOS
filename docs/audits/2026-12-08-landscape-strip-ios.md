# The landscape strip on iPhone, "Corner strip, as Android": pre-build report (no code)

For the frame's coder. The owner, 2026-12-08, shown that the landscape strip spans the whole top and leaves the map 209 of 402
pt: **"Corner strip, as Android"** (rejected: "Keep it across the top for now", "Lock the first release to portrait"). Branch
`app-landscape-strip` from `app` 2a9a840. Android read at Forager `pre-main` c38f2f5e2; paths are under
`app/src/main/java/com/zynergylabs/forager/app/ui/availability/` unless named.

Marks: **[read]** opened at that commit; **[inferred]**; **[ruling]** an owner's ruling, cited. This report stops before code:
section 3 lists every decision that is not a straight copy of Android, as questions for the owner.

## 1. Android's landscape arrangement [read]

**The whole top, as Android has it.** In a landscape window Android's bottom navigation becomes a **rail** down the side of
the phone's charging port ("port edge"), and the top of the map holds one bar in two parts that meet edge to edge: the
**search bar** in the punch-hole (camera) corner, and the **strip** in the rail-side corner (`CompactMapTopStrip.kt:109` to
`:118`: aligned `TopStart` or `TopEnd` by `railPortEdge`, inside the controls padding; `AvailabilityCompactScaffold.kt:699`,
`showRail = isLandscapeWindow`).

**Where the strip sits.** The top corner on the rail's side (the side away from the camera), inside the controls padding
(the cut-out and the rail's width), at the top below the status bar only (`CompactMapTopStrip.kt:111`; Landscape B2, S4).

**Its width** (`LandscapeChromeWidth.kt:80`, `landscapeStripFit`; RECORD -732 there): as wide as its readouts need whole
(heading, altitude and coordinates, its needle, padding and the three-dot button), and the search bar takes the rest of the
top, never narrower than the bar's own floor. Where both cannot fit, the strip narrows (never below the coordinates alone) and
its readouts drop by the rule "labels first, then values, the coordinates never" (`CompassStripMeasurement.kt:81` to `:91`,
RECORD -713). The search bar's height follows the strip's (RECORD -729).

**What it shows.**
- **One readout line**: heading, altitude and coordinates on one line with dots between ("315° NW · 9843 ft · grid ref"),
  14 sp (RECORD -728). In landscape a missing or unreliable compass shows as a crossed-out compass icon, not the words
  (`CompactMapTopStrip.kt:143`, `shortHeadingStatus`; RECORD -735). The coordinates are sized for both of their forms so the
  strip does not jump when the person switches them (`:167`, RECORD -987).
- **The evening lines** (sundown and Back by) under the readout line while not navigating, as in portrait (the same call).
- **The three-dot button** at the strip's own right end in both orientations (`:151`; RECORD -649), the readout centred on it
  (`:165`).
- **Its fill**: the pill's lighter shade at 0.8 in landscape (`:160`), rounded on its outer side and square where it meets
  the search bar (`:200`, `landscapeStripCorners`), the hairline round its open sides (RECORD -988).

**The navigation card (iOS's top card slot) in landscape**: not inside the strip, as in portrait. Since RECORD -953 (the
owner: "have the card peak from the bottom of the screen instead from the top ... Landscape only") it is anchored to the
**bottom** edge of the screen, at the strip's exact width and in the strip's column, a shade darker, sliding up from the
bottom when navigation starts (`CompactMapLandscapeNavigationCard.kt:100` to `:116`).

**The L and its side.** The L defaults to the **punch-hole side** (`MapIconClusterPositionState.kt:61`), so it sits under the
search bar, and the strip is in the other corner. In landscape the L's highest point is the **search bar's** bottom (not the
strip's), and that limit pushes the L down as well as up (`CompactMapIconCluster.kt:95`; ruling (a), -172 on Android).
While navigating in landscape the L is fixed to the screen's left (RECORD -955 on Android).

**Android's slide of the L under the navigation display** (`LandscapeLCluster.kt:82`, `navigationSlideApplies`; T11, RECORD
-766): built for a display hanging under the strip. Since the card moved to the bottom edge (-953) it is **no longer fed**:
"below a card on the bottom edge there is nowhere to slide" (`CompactMapLandscapeNavigationCard.kt:109`). So Android today does
not slide the L. **Not proposed here.**

**The quick-settings panel's anchor.** Android's is a dropdown menu from the button (`MapQuickSettings.kt`), so in landscape it
opens under the button at the strip's right end, whichever corner the strip is in; Material's menu keeps itself on screen.

**The message bar.** In landscape on the Maps tab it takes the map controls' padding (the cut-out and the rail's width) and
sits above the system bar's bottom inset, centred (`ScaffoldSnackbarHost.kt:81`).

## 2. What changes on iPhone, as a straight copy

- The strip leaves the full width and sits in a **top corner**, sized to its content as Android's (`landscapeStripFit`'s rule
  with no bar beside it: its readouts whole, capped by the room).
- **Which corner: the one away from the Dynamic Island**, which is Android's "away from the camera" [read, as above]. iOS says
  where the island is through the window scene's orientation (the frame's `islandOnLeft`, part 2).
- **Its content**: the readouts, the evening lines under them, the three-dot button at its right end; the hairline round it and
  its outer corners rounded (no search bar to meet, so every corner rounds, `landscapeStripCorners`' `ALL` case).
- **Safe areas**: inside the left and right insets on its side (62 pt each on an iPhone 17 in landscape) and below the
  top inset the frame reads there (18 pt) [read: the probe of app run 47812009914's landscape test,
  "874.0x402.0/18.0.dp/62.0.dp/20.0.dp/62.0.dp"], as Android's sits below its status bar.
- **The L** stays on the island's side by default (part 2), so it and the strip are in opposite corners, as on Android.
- **The quick-settings panel** hangs from the button as now; its right edge is today pinned to the button's right edge, so for a
  strip in the left corner it must also be kept on screen (Material's menu does this on Android) [inferred: a straight copy of
  "stays on screen"].
- **The L's slide** under the navigation display: not built (Android no longer does it).

Expected map room: with the strip in a corner the map's height in landscape runs from the window's top to the tab bar's top
(318 of 402 pt on an iPhone 17 in the part 2 probe) beside the strip, instead of 209 [inferred from those numbers; the strip's
own height and width are measured at build].

## 3. Not a straight copy: questions for the owner (not built until answered)

1. **The tab bar in landscape.** Android turns its bottom bar into a rail down the port side in landscape; iPhone's tab bar
   stays at the bottom (-245: "iPhone habits", the bar shows Maps, Journal, Tools). Keep the tab bar at the bottom in landscape
   (iPhone habit; the strip's corner then has no rail beside it), or a side rail as Android?
2. **The empty corner where Android has its search bar.** Search is not in the first release (-244), so the island-side top
   corner is map. Leave it empty (the map shows there), or something there?
3. **The L's top limit on the island side.** On Android it is the search bar's bottom; with no search bar here: the top of the
   safe area (the L may rise to the screen's top edge on the island side), or keep it below the strip's height on both sides
   (as if the bar were there)?
4. **The readout line.** Android's strip is one line with dots, dropping labels then values as room runs out (-713, -728); the
   iPhone strip today puts the heading and the position on two lines in both orientations (the frame's own choice, never
   ruled). In landscape, one line as Android? And should portrait follow (a change outside the owner's "corner strip" answer)?
5. **The compass in landscape.** Android shows a crossed-out compass icon in landscape for no or an unreliable compass (-735),
   words in portrait. The iPhone shows the words "Compass unavailable". The icon in landscape as Android?
6. **The navigation card in landscape (J's top card).** Android anchors it to the bottom edge at the strip's width in the
   strip's column (-953). On iPhone the bottom edge has the tab bar (question 1): above the tab bar in the strip's column, or
   inside the strip as in portrait?
7. **The strip's width cap.** Android's strip is limited by the search bar's floor; with no bar, the readouts' own need is the
   limit, up to the whole room. Cap it (for example at half the window, so the island side stays open), or not?
8. **The fill.** Android's landscape strip takes the pill's lighter shade (`:160`); the iPhone strip uses the chrome colour in
   both orientations. The lighter shade in landscape as Android? (Night mode's colours apply either way.)

## 4. Tests planned (once answered)

Landscape UI tests, both landscapes: the strip in the corner away from the island, inside the safe area, its width its
content's (and the cap, per question 7); the map's height beside it measured from the probe; the L in the opposite corner and
its top limit (question 3); the panel opening on screen from a strip in either corner; the evening line and the three-dot
button inside it; portrait unchanged. A plant: the strip in the island's corner. Screenshots in both landscapes.

## 5. Not checked

The Dynamic Island's side on a real phone in each landscape (the simulator reports it; part 2's test reads it); glare and a
thumb on the 36 pt button in the corner.

## 6. The owner's rulings and the planner's calls (2026-12-08), before code

**The owner, verbatim choices:** Q1 the tab bar in landscape: **"Side rail, as Android"** (rejected: "Keep the tab bar at the
bottom"). Q4, Q5, Q8 in landscape: **"All three, as Android"** (one readout line "heading · altitude · coordinates", labels
dropping before values; the crossed-out compass icon; the lighter pill shade). Q6 the navigation card in landscape: **"Bottom of
the strip's column, as Android"** (rejected: "Inside the strip, as iPhone portrait"). Portrait's readouts: **"One line in
portrait too, as Android"** (rejected: "Leave portrait as built for now").

**The planner's technical calls (not the owner's rulings):** Q2 the island-side top corner stays map. Q3 the L's top limit there
is the safe area's top plus the frame's usual margin. Q7 no cap beyond Android's rule (as wide as the readouts need whole), but
never wider than the space between the safe-area edges less the L's column and its gap. The rail on the side away from the
Dynamic Island.

**A correction to section 1, found while reading the rail [read, `ui/adaptive/PortEdge.kt:35` to `:46`, RECORD -956 on
Android].** Section 1 described the rail on the charging-port side and the strip away from the camera. That is Android's older
rule. Since -956 (the owner there: "There should be nothing fixed between the two landscape modes. One should look exactly line
the other") Android's main window puts its rail on the screen's **right** and its search bar on the **left** in both landscape
rotations (`mainWindowRailEdgeFor`, `mainWindowSearchEdgeFor`), whatever side the camera is on; the L's default "punch-hole"
side is that same left. So "as Android" today means the rail and the strip on the right, the L starting on the left, in both
landscapes; the planner's "away from the island" call came from this report's error. Sent to the planner; the side is one
function in the build, set by the planner's call until the answer comes.

**The rail, read [read, `AvailabilityNavigationUi.kt:236` to `:345`]:** a Material navigation rail (80 dp) running the window's
height on its side; at 0.8 over the map, opaque beside other tabs; its two inner corners rounded and outlined (RECORD -952,
-966, -990); its surface under the cut-out to the screen's edge, its items clear of it (2026-10-18-01); the items spread evenly
over its height (RECORD -976); top to bottom, the bottom bar's left-to-right order read from the bottom up (RECORD -1312:
"List is on the left/bottom always"), so here Tools, Journal, Maps; the same labels, icons, colours and selection as the bar.
On the Maps tab in fullscreen it slides away with the bar. The message bar takes the controls padding (the cut-out and the
rail) and sits above the bottom inset (`ScaffoldSnackbarHost.kt:81`). Android's sheets are Material modal sheets over the
whole window, rail included, at most 640 dp wide, centred: the sheet host here does the same in landscape.

**The readout rule mirrored:** Android's `readoutsFitBeside` (`CompassStripMeasurement.kt:91`) as a pure function in
commonMain, with Android's `ReadoutsFitBesideTest` (its six cases) copied into the iOS tests. The altitude readout: Android's
"Alt unavailable" until the app has a live height (the iOS frame has none; a seam, `MapScreenState.altitudeMeters`, takes one
when it comes); "Alt" its label when there is a value.

**The navigation card in landscape:** J's `topCard` slot, unchanged in contract: in landscape the frame draws it at the bottom
of the strip's column, at the strip's width, above the bottom inset; in portrait inside the strip as now.

**Planned controls (predictions written before they run):** the rail on the island's side (predicted red: the rail-side
test only); the readout rule dropping the coordinates (predicted red: the mirrored Kotlin tests); the message bar not padded
for the rail (predicted red: the landscape message test only).

## 7. The side, ruled (RECORD -363), and the tests as written, before code

**The owner, verbatim choice:** **"As Android today: same in both rotations"**. The rail on the screen's right, the strip in the
top-right corner beside it, the L starting on the screen's left and keeping a fixed screen side; the two landscapes look the
same. The planner's "away from the island" call is withdrawn. Part 2's island-side rule for the L goes: the stored landscape
side is now the screen's side, as portrait's is (`clusterScreenLeft`), and the L starts on the left. The probe keeps
reporting the island's side, as a fact about the turn, not as a rule. The standing rule with it (the owner, 2026-12-08): "The
Android version is the model version to go after"; so every remaining detail below is Android's today, cited where built.

**Tests (all before code; the Kotlin ones fail to compile until the code lands, predicted red):**

- Kotlin: `ReadoutsFitBesideTest` (Android's six cases, named as Android names them: `roomForEverythingKeepsTheLabelsAndBothReadouts`,
  `onePxShortDropsBothLabelsFirstAndBothValuesStayWhole`, `shortOfBothValuesWithoutLabelsDropsFacingAndAltitudeStays`,
  `shortOfAltitudeAloneDropsItTooAndTheCoordinatesStay`, `withNoCoordinatesASeparatorSitsOnlyBetweenReadouts`,
  `aReadoutWithNoLabelCostsNothingForIt`); `CornerStripWidthTest` (the planner's Q7 cap); `ClusterSideTest` rewritten for the
  screen side.
- UI, new `MapFrameRailUITests`: the rail on the right with Tools, Journal, Maps from the top, each at least 44 pt, Maps
  selected, a touch anywhere on Journal switching, the rail gone in fullscreen, in both landscapes; the strip top-right beside
  the rail, clear of the L's column, in the pill's shade; the navigation card (a test `topCard`) at the bottom of the strip's
  column at its width in both landscapes and inside the strip in portrait; the message bar clear of the rail; a turn keeping
  the panel, a sheet (and the sheet at most 640 pt, centred) and a minimised cluster; portrait's readouts on one line.
- UI, rewritten: `testTheLStartsOnTheIslandSideInBothLandscapes` becomes `testTheLStartsOnTheLeftAndBothLandscapesLookTheSame`
  (the L on the left, every control inside the safe area, so clear of the island, and the same frames in both rotations);
  `testEveryElementIsInsideTheSafeAreaInLandscape` now turns to both landscapes and checks the rail in place of the tab bar;
  new `testOnTheLeftTheLStopsAtTheSafeTopAndAtTheSafeBottom` (the planner's Q3).

**Planned controls, restated for the ruled side (predictions before they run):** the rail on the left (predicted red: the
rail-side test, the strip test, the both-landscapes L test and the landscape safe-area test, at their rail or strip side
asserts); the readout rule dropping the coordinates (predicted red: the six mirrored Kotlin cases where coordinates must stay,
and the portrait one-line test at "no coordinates"); the message bar not padded for the rail (predicted red: the landscape
message test at "over the rail" only).

## 8. The planted controls, exactly as planted, and their predictions (written before they run)

Each plant is one change on the built code (head dd86091), on its own branch, run once; the UI ones by a manual app.yml
dispatch (a feature push skips app-ui).

- **P1, the rail on the left** (`app-landscape-strip-plant-rail`): `FrameRail` aligned to the start, nothing else. Predicted
  red: `testTheRailIsOnTheRightWithToolsJournalMapsFromTheTopInBothLandscapes` at "the rail is not on the screen's right";
  `testTheStripSitsTopRightBesideTheRailAtTheWidthItsReadoutsNeed` at "the strip reaches under the rail";
  `testTheLStartsOnTheLeftAndBothLandscapesLookTheSame` at the first rail item outside the safe area;
  `testEveryElementIsInsideTheSafeAreaInLandscape` at `frame.rail.content` outside the safe area;
  `testTheMessageBarStaysClearOfTheRailInLandscape` at "over the rail". Possibly red, not predicted either way:
  `testTheMapTakesADragBesideTheBarAboveReturn` (its touch falls on the left rail's edge). Every other test green.
- **P2, the readout rule letting the coordinates go** (`app-landscape-strip-plant-readout`): `readoutsFitBeside` measures
  without the coordinates. Push run only (the Kotlin tests). Predicted red: `onePxShortDropsBothLabelsFirstAndBothValuesStayWhole`,
  `shortOfBothValuesWithoutLabelsDropsFacingAndAltitudeStays`, `shortOfAltitudeAloneDropsItTooAndTheCoordinatesStay`;
  predicted green: the other three of Android's six (room for everything, no coordinates, no label) and `CornerStripWidthTest`.
- **P3, the message bar not padded for the rail** (`app-landscape-strip-plant-message`): `MapFrame` gives the message bar the
  side inset alone. Predicted red: `testTheMessageBarStaysClearOfTheRailInLandscape` at "over the rail", and nothing else.
