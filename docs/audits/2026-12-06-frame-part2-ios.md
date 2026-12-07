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

## 2. The landscape L (outline; its own section before code)

Android's `LandscapeLCluster` (the bar sideways along the top of the cluster's column, the pill under it), its ruling of
the cluster's side by the port and punch-hole edges, and its clamps, read before building; placed inside the safe area on
both sides; UI tests in landscape; screenshots.

## 3. The frame as the default launch (outline; its own section before code)

The app opens on the frame; A1's single-colour screen moves behind a launch argument (`a1`), and each A1 gate in `app.yml`
launches with it. Every gate is listed with its before and after; none is loosened.

## 4. What a simulator cannot show

The share sheet's targets on a real iPhone (AirDrop, Messages, Files with iCloud) and whether a GPX file opens in them; a
thumb on the 36 pt button; the two-height sheet's feel under a finger.
