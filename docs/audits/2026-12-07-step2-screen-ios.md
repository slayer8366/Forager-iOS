# Step 2 on iOS, part 2: the screen (the evening lines, the quick-settings panel, Back by's sheet)

Dispatch `docs/dispatches/2026-12-07-step2-screen-ios.md` (on `records-after-236`; RECORD -345). Record: RECORD -321, -323,
-327, -329, -332, -341, -345. Branch `app-step2-screen` from `origin/app-frame-part2` (a4b4f36, which holds 78055a1's seams and
`app` b347bb1 with step 2 part 1). Android read at Forager `pre-main` 959cb67b3. The proposal: `docs/design/2026-12-05-ios-step2-sundown-backby.md`
on `design-s2` (cb93622). `A` is Forager's `app/src/main/java/com/zynergylabs/forager/app`.

## 1. Pre-build, written before any code

### 1.1 The owner's words this rests on

-321: Q4 **"A panel, as Android"**; Q5 **"36 pt, as Android"**; Q6 to Q8 **"iPhone controls (Recommended)"** (switches, a
segmented control, time wheels); Q9 **"Actions + tap opens sheet (Recommended)"**; Q10 **"Widen both (Recommended)"** (W6 and W7
to every alert, W6's standing line at the foot of the quick settings); Q11 **"Say so (Recommended)"**; Q12 **"Leave it out
(Recommended)"** (no battery saver). -323, the words exactly as approved:
- W6: "If your iPhone is silenced or in a Focus, Forager's alerts may not be heard or felt."
- W7: "Notifications are off for Forager, so its alerts won't reach you while Forager isn't on screen." (the recording's
  start; J's, not this piece)
- N3: "Notifications are off for Forager, so your Back by alert won't reach you. Turn them on in Settings." with W1
  "Settings".

### 1.2 Android's evening lines (`A/ui/availability/SundownLineText.kt`, `AvailabilityMapControlsUi.kt:491` to `:541`, `CompactMapTopStrip.kt:145` to `:148`)

- **The sundown line**, from the recording's `SundownWatch.shown` line, worded by `sundownLineText` (`:62` to `:86`):
  "Sunset 6:42 PM · start back by 5:32"; "… · start back was 5:32" once passed; "Sunset 6:42 PM · in 1 h 12 min · dark 7:13"
  with no start-back time (the "dark" part only when civil dusk is known); "Sun set 6:42 PM · dark in 21 min" after sunset;
  "Dark since 7:13 PM"; "Sun stays down today" (polar night); nothing before a position or in polar day, or outside its
  window (`SundownLine.isShown`). The first time in the phone's clock ("6:42 PM"), later ones short ("5:32": 24-hour as is,
  12-hour without AM/PM); countdowns round down ("less than 1 min", "21 min", "1 h", "1 h 12 min").
- **Back by's line** under it: "Back by 3:30 PM" from an hour before the time, and after it while set
  (`backByLineText`, `MapQuickSettings.kt:163`).
- **Only while recording** (the strip is handed the recording's line), and **not while navigating**: then both go to the
  navigation card (`CompactMapTopStrip.kt:147`, `:148`).
- **Motion:** each fades in and the strip grows down to hold it, the reverse when it closes; fade only under reduced
  motion; a change of words crossfades, a change of times alone does not.
- **TalkBack:** plain text.

### 1.3 Android's quick settings (`A/ui/availability/MapQuickSettings.kt`, `AvailabilitySundownSettings.kt`)

The three-dot button (36 dp, "Quick settings", ", Back by set" and a dot while set) opens a menu at 80% that stays open
after a choice and closes on a tap on the map. In order, with dividers:
1. **Back by.** Not recording: "Back by" and "Start a recording to set a Back by time." Recording, none set: "Back by";
   set: "Back by 3:30 PM" (the full clock) with **Clear**. Then "+1 h", "+2 h", "+3 h", "Pick a time…" as text buttons.
   "Pick a time…" opens Material's clock in a dialog titled "Back by", starting at the time set or an hour from now, with
   **Set** and **Cancel**; Set uses `backByAtFor` (a time not later than now is tomorrow's).
2. **Sundown:** a "Sundown alerts" checkbox (on by default); "Dark under trees" and four chips "30 min", "45 min", "1 h"
   (default), "1 h 30". A changed margin moves the line at once (`SundownWatch.onMarginChanged`).
3. **Off-track reminder:** a checkbox, on by default; off, the alert is not delivered (the judge still runs).
4. **Battery saver:** a checkbox and its line.

TalkBack: the checkboxes as checkboxes with their labels; the chips as selectable; the buttons with their words.

### 1.4 The iPhone form of each, under the rulings

| Android | iPhone, as I will build it |
|---|---|
| The two lines in the strip | `MapFrameSlots.eveningLines`: the same words (copied from `SundownLineText`, with the clock as the alerts', short form 24-hour as is, 12-hour "h:mm"), under the strip's first line, each fading and growing as Android's (fade only under Reduce Motion); shown only while a recording runs |
| Hidden while navigating | See question B (1.6) |
| The button | The frame's 36 pt three-dot button ("36 pt, as Android"): `FrameQuickSettings(label = "Quick settings" / "Quick settings, Back by set", marked = Back by set)` |
| The menu | The frame's panel ("A panel, as Android"), staying open after a choice, closing on a tap outside, the content in Android's order with dividers |
| Back by not recording / recording / set + Clear | The same words; "+1 h", "+2 h", "+3 h", "Pick a time…" and "Clear" as text buttons with 44 pt hit regions (the proposal, 3.4) |
| N3 | Under Back by's row while a time is set and notifications are off for Forager (`NotificationAuthorization.current()`, read when the panel opens and when Back by is set): N3's words and a **Settings** button opening Forager's notification settings (`UIApplicationOpenNotificationSettingsURLString`, iOS 16) |
| Material's clock dialog | A sheet in the frame's host ("time wheels", Q8): "Back by", the iPhone's time wheels (hour and minute, 12/24-hour from the iPhone's setting), **Set** and **Cancel**, starting at the time set or an hour from now. Set calls `IosAlerts.backBy.set` with `iosBackByAtFor` (Android's rule, -332) |
| Sundown alerts checkbox | A switch at the row's trailing end (Q6), on by default, writing `IosSundownPreferences` |
| Dark under trees chips | A segmented control of the same four (Q7), writing the margin and calling `SundownWatch.onMarginChanged` |
| Off-track reminder checkbox | A switch, on by default, persisted (`NSUserDefaults`, as the sundown settings) and read by the return watch's `isReminderOn` at each decision, as Android's DataStore value is |
| Battery saver | Absent (Q12) |
| (none) | W6 widened as a standing line at the panel's foot (Q10) |
| No sheet on Android | Back by's tap (`IosAlerts.backByTaps`) shows a fitted sheet: the title "You planned to be back by 3:30 PM", **I'm back** and **+30 min**, which call `backByResponses.imBack` / `later` and close it; `tapHandled()` when shown |
| TalkBack | VoiceOver: switches as switches with their labels and on/off value; the segmented control's segments as selectable buttons with "selected" on the chosen one; the buttons with their words; the lines as text |

**Wiring.** One new install function, `installStep2Screen(state, slots, alerts)`, fills `eveningLines` and `quickSettings`
and listens for Back by's taps to show the sheet. The recording state comes from a new `StateFlow` of the running track on
`IosRecordingWatches` (mine); the lines from `IosAlerts.sundown.shown` and `backBy.shown`. All in new files under
`app/src/commonMain/.../step2/` (the views) and `app/src/iosMain/.../step2/` (the install and the iOS pieces), except two
small changes in my own files (the flow on `IosRecordingWatches`; the reminder preference in `IosAlerts`).

### 1.5 Tests, red first

- **Kotlin (simulator):** the lines' words for each `SundownLine` form and Back by's window, in 12- and 24-hour clocks
  (Android's `SundownLineTextTest` and `backByLineText` cases as expectations); the panel's state (not recording; none set;
  set, with N3 when notifications are off and not when on); the off-track preference read by the return watch; the margin
  change reaching the watch; the Back by sheet's two answers.
- **XCUITest, coordinate taps** (as the frame's tests): the three dots open the panel; "+1 h" sets Back by (the dot, the
  label ", Back by set", "Back by …" with Clear); Clear; "Pick a time…" opens the wheels sheet and Set sets; the switches and
  the segmented control change; W6 at the foot; a tap outside closes; a launch argument that delivers a Back by tap shows
  the sheet and "I'm back" closes it. Screenshots light and dark. Driven by a test argument read by my install function
  under the frame's `frame-ui-test` probe, with a fake recording (no real fixes) and a fixed clock.
- **T:** the tests with the step-2 views as stubs drawing nothing; predicted red in each. **Plant:** the panel's Back by
  section showing "Start a recording…" while recording, predicted red in the set-Back-by tests.

### 1.6 Paths no ruling covers: asked, not built

- **A. Polar night.** -323 lists the polar-night line as still open. Android shows "Sun stays down today" (its coder's
  words, never ruled). Until ruled, the iPhone line shows nothing in polar night (`SunStaysDown` hidden), not Android's
  unruled words.
- **B. While navigating.** Android moves both lines out of the strip into the navigation card, in a shortened stacked
  form ("Sunset: 4:52 PM ▪︎ Dark: 5:23 PM", `NavigationCardEvening.kt`). The card is J's (`topCard`). Is the card's form
  this piece's (a composable J places) or J's, and should the strip hide the lines while J's return runs? Until answered,
  the strip shows them while navigating too.
- **C. Where the install call goes.** The sheet host is the frame's `MapScreenState`, made in `FrameProcess` (the frame
  coder's `MapFrameLaunch.kt`). The call `installStep2Screen(state, slots, IosAlerts.shared)` belongs in `FrameProcess`'s
  `init`, one line, in the frame coder's file. I will not edit it; until it is there, nothing of this piece shows in the
  app, and my UI tests need it to run. If the planner prefers, the frame could expose its sheet host instead.

### 1.7 The answers to A, B and C (RECORD -346, as the planner sent them), before the code that follows them

- **A:** the owner approved "Sun stays down today" for polar night, on both phones. The iPhone line shows it, as Android's.
- **B:** follow Android. While navigating the evening lines leave the strip and appear in the navigation card in Android's
  shortened stacked form (`NavigationCardEvening.kt`: before sunset with no start-back time "Sunset: 4:52 PM ▪︎ Dark: 5:23
  PM", the other forms in the strip's words; the lines split into stacked pieces at " · ", and at the "▪︎" where the one
  line does not fit). This piece supplies that composable and its width helpers (`cardEveningWidths`, `eveningBreaks`),
  exported for J, who places it in `topCard` and decides the break from its card's widths. The strip hides the lines while
  the recording's return runs, read from the shared `ReturnWatch`'s state (`isReturning` for the recording's track).
- **C:** I add the one line `installStep2Screen(state, slots, IosAlerts.shared, arguments)` to `FrameProcess`'s `init` on
  this branch (the frame coder's `MapFrameLaunch.kt`); the planner tells the frame coder, and whoever merges second keeps
  both. With it the UI tests run against the real install, under the frame's `frame-ui-test` probe.
- Tests added for each, red first: the polar-night words; Android's `NavigationCardEveningTextTest` cases on the iPhone's
  copies; the strip's lines hidden while returning (the model's `stripLinesShown`).

## 2. Built, and the evidence so far (written while the last runs wait for macOS runners)

### 2.1 What is on the branch

- `step2/EveningLineText.kt`: the sundown line's words (Android's, with polar night's "Sun stays down today", -346 A) and
  Back by's line; the iPhone's clock (`SystemEveningClock`: short time style; "h:mm" for the later times in 12-hour).
- `step2/NavigationCardEvening.kt`: the card's form for J (-346 B): `cardSundownLineText`, `eveningPieces`,
  `cardEveningWidths`, `eveningBreaks`, `nextTurnReservePx`, and the composable `NavigationCardEvening(model, clock, style,
  breakAtSquare)`.
- `step2/Step2ScreenModel.kt`: recording state, the watches' lines, `stripLinesShown` (recording and not returning), the
  three settings, N3's facts, Back by's choices, Clear and "Pick a time…"'s start.
- `step2/Step2Views.kt`, `step2/NativeControls.kt`: the lines, the panel in Android's order (Back by with N3 and
  **Settings**; Sundown alerts switch; Dark under trees segmented; Off-track reminder switch; W6 at the foot), the time
  wheels' sheet, and Back by's answer sheet; the switch, the segmented control and the wheels are UIKit's own, in
  VoiceOver as iOS's.
- `step2/Step2Install.kt`: `installStep2Screen`, and the UI tests' arguments (under the frame's probe only). It leaves the
  slots alone when the frame's own seam tests fill them (`frame-test-slots`).
- `alert/IosOffTrackReminder.kt` and `IosAlerts`: the "Off-track reminder" persisted and read by the return watch.
- `IosRecordingWatches.recordingTrack`: the running track as state.
- **The frame coder's file:** one line in `FrameProcess`'s `init` (`MapFrameLaunch.kt`), `installStep2Screen(state, slots,
  IosAlerts.shared, arguments)` (-346 C). Whoever merges second keeps both.
- Tests: `EveningLineTextTest` (12), `NavigationCardEveningTest` (5), `Step2ScreenModelTest` (7), and
  `Step2ScreenUITests` (8, one of them the dark screenshots, run in the dark pass).

### 2.2 Runs so far

- **T 5ad825b** (the words and the model stubbed): app 47792613343 app-framework, 165 tests, 12 failed as predicted (8
  line-word tests, 4 model tests). I cancelled that run's remaining jobs after reading this, against -344's "test-first
  runs never cancelled"; its framework job had already reported.
- **T2 f0463fc** (A, B and C's tests; their code stubbed; no install line): app 47798460871 app-framework, 171 tests, 21
  failed: the line words (9, polar night now among them), the card (5 of 5), and all 7 model tests. The model tests did
  **not** fail for the predicted reasons: `stripLinesShown`'s `stateIn` ran in the test's scope and every model test ended
  in `UncompletedCoroutinesError`, a fault in my test, fixed in 9089923 (the model's collectors in `backgroundScope`). Its
  UI job (app-ui) was cancelled while queued, not by me; so the UI tests were not seen red without the install line.
- **Plant 4e4b65a** (Back by's section as if not recording), app 47800324262 app-ui: the five predicted UI tests red
  ("no step2.qs.backBy.1h", "no step2.qs.backBy.pick"), and two more that were real faults: the native switch not found
  (Compose leaves an interop view out of accessibility unless asked; fixed in def2911) and the not-recording test reading
  the button's label while the panel's outside closer hid it (fixed in 905724c). The Back by tap's sheet passed.
- **Plant 1f43247**, app 47838013744 app-ui: the switch test now passed; the five predicted failures again, and the
  label read (fixed after).
- **Waiting, with the macOS queue at about 26 runs:** C at 905724c, app 47890759706; the plant at fa73b07, app
  47890760492 (predicted: exactly the five Back-by-from-the-panel UI tests red, every Kotlin test green). shared: the
  branch's app.yml change ran it on 5ad825b (47792613715) and f0463fc (47798460810).
- **Plant fa73b07, read:** app 47890760492 app-ui red in exactly the five predicted tests. app-framework red, which was
  **not** predicted: 92 tests completed, then the process ended in `NSInternalInconsistencyException`
  ("bundleProxyForCurrentProcess is nil") during `FrameSheetSemanticsTest.theGrabbersCloseActionClosesTheSheet`, the 31
  classes after it never run. The cause is mine: the frame's `FrameProcessTest` makes the frame's process in the test
  executable, so the install line ran, and the model's first read of the notification facts reached
  `UNUserNotificationCenter`, which ends a process with no app bundle; the crash lands on whichever test runs then. The
  same crash is in the plant's earlier framework jobs (47820269312, 47838013744). First fixed by a bundle-path guard
  (86d17ac), then replaced under the review's S8 (section 3).

## 3. The independent review's S2 to S5 and S8 (local commits, not pushed)

- **Tests first, at stubs (3482045):** `Step2ScreenModelTest` +3 (`theNotificationFactsAreNotReadUntilThePanelOpens`,
  `n3FollowsATripToSettings`, `aFailedWriteShowsTheStoredValueAgain`); `Step2RefreshesTest` (2:
  `backInFrontReadsTheNotificationFactsAgain`, `theClocksChangesRedraw`, posted on a centre of the test's own);
  `EveningLineTextTest.theClockFollowsAZoneSwitchedMidRun` (UTC then America/Denver on one clock); and
  `Step2PanelAccessibilityTest` (4: a hidden label, Back by's row at 3.2 times the text size in 296 pt, an evening line at
  that size in 200 pt, the panel's escape and Close actions). Predicted red at the stubs: all but
  `anEveningLineWrapsInTheStripAtTheLargestSize`, which is a guard (the line already wraps; the strip bounds its width
  and not its height). The fakes moved to `Step2TestRig.kt`. Not run: the iOS test link needs macOS, and no run is to be
  dispatched yet; they compile here (`compileTestKotlinIosSimulatorArm64`, the macOS-only strip step skipped).
- **The fixes (1495b62):**
  - S8: the install reads the settings only. The notification facts are read when the panel opens, when Back by is set,
    and, once read, on coming back to the front. A process with no app never reaches `UNUserNotificationCenter` through
    step 2, so the `.app` guard is gone. Whether that ends the framework crash is for the next framework run to show
    (`FrameSheetSemanticsTest` and the 31 classes after it running).
  - S2: `observeStep2Refreshes` hears `UIApplicationDidBecomeActiveNotification`, panel open or closed.
  - S3: `CalendarEveningClock` sets the formatter's zone from its calendar at each call; `SystemEveningClock` is it on
    the autoupdating calendar and locale, the calendar `iosBackByAtFor` reads. Zone, locale and significant time
    changes bump `clockRevision`, which the lines and Back by's section read.
  - S4: a failed write reads the stored value back and bumps `controlsResync`; the switch and the segmented control put
    the stored value back on the native control when it changes. The model half is tested. The control half (a
    `LaunchedEffect` on the native view) is not, since a UIKit view needs a window.
  - S5: the label beside each switch and above the segmented control is hidden from VoiceOver (the control carries it);
    Back by's buttons are a `FlowRow`; the panel's content takes `dismiss` (the escape gesture) and a "Close" custom
    action. Whether Compose 1.12.2 hands VoiceOver's escape gesture to `dismiss` is not shown by the Kotlin test, only that
    the actions are there and close the panel.
- **The gate (b7fe600):** the two new classes are in app.yml's simulator list.

### 3.1 The plant on the fixed head, predicted before it is built

The plant is unchanged: Back by's section as if not recording. Predicted, on a framework job and a UI job:

- app-framework: every test green except `Step2PanelAccessibilityTest.backBysRowWrapsInsideThePanelAtTheLargestSize`
  (it finds no `step2.qs.backBy.1h`); `FrameSheetSemanticsTest` and every class after it run (S8).
- app-ui: red in the same five tests as before, `testPlusOneHourSetsBackByWithTheDotAndClearClearsIt`,
  `testBackBysLineShowsInTheStripUnderThePosition`, `testPickATimeOpensTheWheelsAndSetSetsBackBy`,
  `testN3ShowsWhenBackByIsSetWithNotificationsOff` and `testStep2ScreenshotsInDark`; the other three green.

### 3.2 The zone-switch test's red (push run 48117992852) and its check (48126342504)

- **The red, on 96ce946:** `theClockFollowsAZoneSwitchedMidRun` wrote "6:42 PM" for Denver. That test made one
  `NSCalendar`, set it to UTC, let the clock read it (the UTC assertions passed), then set the same object's zone to
  America/Denver and read the clock again.
- **The check, on b5c8b05 (green):** the test printed "default GMT; a calendar's zone set after making it reads
  America/Denver; Denver set before the style 12:42 PM, after it 12:42 PM". So neither suspected Foundation step was at
  fault: a calendar's zone can be changed after it is made, and the formatter's zone works set before or after its style.
  The clock's `calendar()` call resolves to the calendar given to it (checked with the same shape compiled for the JVM).
- **The cause is therefore unknown.** The one difference left between the failing test and the passing one is that the
  failing test changed the zone of a calendar **whose zone had already been read**, and the passing test makes a new
  calendar per call. That a calendar keeps its first-read zone after a later change is not shown: the check changed a
  calendar's zone before anything read it. The simulator's default zone is GMT, so the UTC assertions could not tell a
  clock that follows its calendar from one on the default zone.
- **The clock change in b5c8b05 was not needed:** setting the zone after the style is equivalent (the check shows both
  orders give 12:42 PM), and reading the calendar before building the formatter is the same call. It is kept as is.
- **What production rests on:** `SystemEveningClock` reads `NSCalendar.autoupdatingCurrentCalendar` at each call, the
  calendar `iosBackByAtFor` reads. Whether it follows a zone change made in Settings while Forager runs is a device check,
  not shown here.

### 3.3 Full check 48192570161 on 06f3d1c, and the plant's run 48192574077

- **The full check failed on app run 48192803485's app-ui**, in two of the frame's own tests, not step 2's (all eight
  `Step2ScreenUITests` passed, the dark one in the dark pass; app-framework green):
  - `MapFrameLayoutUITests.testAStickyMessageShowsAboveTheTabBarAndGoesOnDismiss`: "Dismiss did not dismiss". Its own
    screenshot shows the message bar above the tab bar with its ✕; the log shows the tap landing at (366, 740), on the ✕,
    after finding the button took about 5 s, and the bar still there 7 s later.
  - `MapFramePositionUITests.testTheDotFollowsAnInjectedLocation`: "near-white on bare map", 7056 near-white pixels in the
    28 pt square 120 pt left of centre, which is every pixel of it (84 by 84): the screen was white there when the
    screenshot was taken, and the "dot drawn" check just before passed on the same white.
  - **Not step 2's tests, and no sign it is the screen:** neither test opens the panel or records; the plant, the same
    step-2 code but for Back by's section, ran both in its app-ui (48192574077) and both passed; app's own full check on
    ba173ce passed them. Read as timing on that runner, not a fault I can point to. Nothing changed for them.
- **The plant against 3.1's predictions, observed:** app-framework 194 tests, 1 failed,
  `Step2PanelAccessibilityTest.backBysRowWrapsInsideThePanelAtTheLargestSize` ("could not find any node ... TestTag =
  'step2.qs.backBy.1h'"), as predicted, and `FrameSheetSemanticsTest` and every class after it ran (S8's fix held);
  app-ui red in exactly the five predicted tests ("no step2.qs.backBy.1h", "no step2.qs.backBy.pick"), the other three
  green.

### 3.4 The panel as drawn: three faults the green tests did not see (full 48217727591's screenshots)

The screenshots of f281e42 (Back by set, N3, the wheels; light and dark) show: (1) each `UISwitch`, the
`UISegmentedControl` and the time wheels on a rectangle of bare map, Compose's interop leaving the native view's rectangle
unpainted, so what shows is the native map under the Compose layer; (2) both switches cut off at the right, about a third
of the knob gone; (3) the strip's text and the cluster seen through the panel.

**Android, the model (Forager origin/pre-main c38f2f5e2):** the panel is a `DropdownMenu` anchored in the three-dot
button's own box (`ui/availability/MapQuickSettings.kt:184` to `:216`, the menu at `:248` to `:257`), so it hangs from the
button's bottom at the strip's right, over the strip's lower lines as over the map. Its container is
`journalMenuContainerColor()`, the navigation bar's colour at `MAP_CHROME_OVER_MAP_ALPHA`
(`ui/map/JournalEntriesChip.kt:69`; `ui/map/MapChrome.kt:69`, 0.8), one fill whatever is under it, no shadow and the
map-chrome hairline over the map (`ui/map/MapChromeMenuEdge.kt:20`, `:25`). I found no later ruling for this menu over
the strip. The frame's panel (`FrameQuickSettingsView.kt`, `QuickSettingsPanel`) does the same: hung from the button's
bottom at the strip's right, one fill of the chrome at `CHROME_OVER_MAP_ALPHA` (0.8), the hairline. So fault 3 is Android's
own look: under one 0.8 layer the strip's text keeps a fifth of its contrast, and the cluster too. No frame change is
asked for; the test below holds the panel to that one layer.

**Tests first (this commit), `Step2PanelPixelsUITests`, read from the screenshot's pixels at the elements' real bounds,
and two pixel checks added to the dark pass's `testStep2ScreenshotsInDark`. Predicted on the current head:**

- `testNoBareMapInsideTheOpenPanel`: **red**, bare-map pixels (the test map's blue, unpainted) behind the switches and the
  segmented control.
- `testEachSwitchIsWholeInsideThePanel`: **red**, each switch's frame running past the panel's content on the right. This
  rests on `UISwitch` keeping its own size whatever frame it is given (so its accessibility frame is wider than the 51 pt
  host that clips it); if iOS 26.2 reports the clipped 51 pt instead, it is green here and fault 2 is not caught by it.
- `testNoBareMapBehindTheTimeWheels`: **red**, the wheels on bare map.
- `testTheStripsTextUnderThePanelIsAsUnderOneLayer`: **green**, a guard: the panel is already one 0.8 layer, as Android's.
- `testStep2ScreenshotsInDark`: **red**, bare map in the dark panel and behind the dark wheels.

**The fix to follow:** each native control in a host view filled with what Compose would have drawn there (the panel's
chrome at 0.8, which over the map composites as the panel's own fill; the sheet's page colour behind the wheels), kept in
Compose's order rather than `placedAsOverlay`, because an overlay would draw the switches above the "Pick a time…" sheet
and its scrim, which open over the still-open panel (the screenshot of the wheels shows the panel under the scrim); and
each switch's host at the switch's intrinsic size.

**Seen on the test-first head 02a1a16 (app 48235159856, app-ui), every prediction met:**

- `testNoBareMapInsideTheOpenPanel` red: 69534 bare-map pixels in the panel (66, 104, 320 by 330), 65050 of them in the
  segmented control's frame.
- `testEachSwitchIsWholeInsideThePanel` red: each switch 53 by 31 pt on iOS 26.2 in a 51 pt host, its right edge 2 pt
  past the panel's content.
- `testNoBareMapBehindTheTimeWheels` red: 611544 bare-map pixels in the wheels' 320 by 216 pt.
- `testStep2ScreenshotsInDark` red: 69556 in the dark panel (and 610373 behind the dark wheels, printed).
- `testTheStripsTextUnderThePanelIsAsUnderOneLayer` green, as predicted: the position line's luminance spread 29.3 under
  the panel against 146.8 beside it, a ratio of 0.20, one 0.8 layer's.

**The fix (e8e7cb1)** as described above. One known difference left: where the panel overlaps the map's cluster, the
Off-track switch's host is the chrome at 0.8 over the map, not over the cluster, so that small rectangle composites to 0.8
where the panel around it, over the cluster's own 0.8, composites to 0.96.

**On the fix's first full check (48241501941, app 48241528595, red in app-ui):** the wheels clean (0 bare-map pixels,
light and dark) and the segmented control clean (0). Two faults left, one in the test and one in the code:

- The panel's bare-map count was 262 (light) and 532 (dark), every one outside the rounding of the panel's two lower
  corners, where the map is meant to show: the test now counts the panel's rectangle less its 12 pt corners.
- Each switch was 63 by 28 pt in a 61 pt host (from `intrinsicContentSize`), still cut by 2 pt at the right (the
  screenshot shows the flattened cap). In the test-first run, given a 51 pt frame, it made itself 53 pt. The switch is now
  sized to fit and left at that frame, and its host made the switch's own frame size.
