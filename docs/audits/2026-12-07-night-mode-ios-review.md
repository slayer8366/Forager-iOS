# Review: Night Mode on iOS (`app-night-mode`, head 6f3f1e5; C adce1d9) against `app`

Reviewer: independent. Marks: **[read]** opened at the commit named; **[CI]** read from a run's logs; **[inferred]** my
reasoning, not run; **[unverified]** not checked. Read: the dispatch and the post-build report (sections 1-17) on the branch,
Android's `NightModeFadeTest`, `ColorSchemeFade.kt`, `MotionTokens.kt` at pre-main. RECORD -245, -331, -336 could not be
found in `RECORD.md` on `records-after-236` by their numbers (a grep for "RECORD -245" etc. matched nothing), so the owner's
rulings below are checked against the report's section 10 quotation of them, not against the record itself **[unverified]**.

Verdict: no blocking finding. The build follows the rulings and ports the fade faithfully. Three should-fix items, one of
which (the probe) is a probe bug I can name from the code, and the merge with `app-frame-part2` will conflict in two files
and will not compile unchanged.

## 1. Owner rulings

| Ruling | Evidence | Result |
|---|---|---|
| In Tools > Settings | `ToolsPage.kt:71-80` (a "Settings" row, `tools.settingsOpen = true`); `MapFrame.kt` `slots.toolsPage` branch; `SettingsPage.kt:171` | met [read] |
| Heading "Night Mode"; Light, Dark, System Default; checkmark list; whole row the target | heading `SettingsPage.kt:247-251`; rows from `AppThemeMode.entries` (`AppThemeMode.kt:9-13`, Android's words and order); checkmark `SettingsPage.kt:262`; `.selectable` on the row's modifier, with the padding applied after it (`SettingsListRow`, `:303-309`), so the padded row is the target; 48 pt minimum | met [read]. UI test `testEveryRowSelectsAtEachPointOfItsBounds` samples points of each row; passed in run 47744830377 [CI] |
| No Night Maps | no "Night Maps" in code outside comments (grep) | met [read] |
| System Default the default | `UserDefaultsAppThemePreferences.kt:17` (never written -> System Default); test `neverWrittenReadsSystemDefaultAndLogsNothing` | met [read] |

Scope note: Night Mode is wired only on the `map-frame` launch path (`MainViewController.kt` returns `mapFrameViewController`
only under that argument; the default launch is `App()`). That matches the frame's current state; `app-frame-part2` makes the
frame the default launch (N1).

## 2. Storage, first frame, the window

- Read before the first frame: `NightModeState` reads `preferences.read()` at construction (`NightModeState.kt:13`), made in
  `mapFrameViewController` before `ComposeUIViewController`, and `NightModeBlend` starts with `shownDark = darkTheme`, so the
  first composition is at the end with no fade [read]. A Dark user gets dark Compose chrome on the first frame. Android's
  light-first-frame problem is not reproduced. Good.
- Unknown and wrong-type values: read as System Default and logged (`:18-20`); tests for both [read, CI green at C]. The bad
  value is not overwritten, so it logs on every launch until the user chooses; harmless.
- **S3. The first frame is dark only inside Compose.** `iosApp/project.yml:32` has `UILaunchScreen: {}`, the default launch
  screen, which follows the phone, not the app's choice, so a Dark user on a light phone sees a light launch screen, and the
  window override is applied from a `LaunchedEffect` (`NightModeRoot.kt:25-27`), after the first composition, so the status
  bar and any UIKit background lag by at least a frame. The report's "no light flash for a Dark user" (pre-build section 3)
  is true of Compose's first frame only. Not seen on a device **[unverified]**. Fix options: a launch-screen colour that is
  neutral in both looks, or say so in the report; do not try to read the setting in the launch screen (it cannot).
- `overrideUserInterfaceStyle` on every window: `applyNightModeToWindows` (`NightModeLaunch.kt:57-72`) walks every
  `UIWindowScene`'s `windows` and sets each [read].
- Windows created later: the app has one scene (`UIApplicationSupportsMultipleScenes: false`, `project.yml:34`) and no code
  makes a `UIWindow`. System alerts, the share sheet and the keyboard are presented from the app's window and take its
  override, so they follow (UIKit behaviour **[general]**; the report also lists it as a device item). The one real gap is in
  the retry: **S2.** `NightModeRoot.kt:27` retries up to 60 frames until `applyToWindow` returns true, and it returns true
  as soon as *any* window takes the style (`any = true`, `:63-70`). If another window exists before the app's main window
  does, the loop stops and the main window never gets it; and if 60 frames pass with no window, the loop ends silently
  (no log) and nothing applies it again until the mode changes. It is also keyed on `mode` only, so a window created later
  is never covered. Likelihood low (the Compose view is in the window when it first composes, and the UI test asserts every
  window's resolved style, so the normal path works [CI]); the cost is a wrong status bar for the whole session with no
  trace. Fix: log on giving up, and re-apply when the app becomes active (or on each `LaunchedEffect` tick of the existing
  200 ms probe pattern, but outside tests) rather than trusting the first success.
- Tapering case, [inferred]: Dark chosen on a light phone, then System Default: the override clears and Compose's
  `isSystemInDarkTheme()` follows the trait change one step later, so the colours change after the override rather than with
  it. The dark-pass UI test covers Light-to-System in a dark phone and passed [CI]; Dark-to-System in a light phone has no
  test but is the same mechanism.

## 3. The fade against Android's

`NightModeBlend.kt:60-102` against `ColorSchemeFade.kt:41-89` at pre-main: line for line the same [read]: the held picture
(`rememberGraphicsLayer`, `drawWithContent`, `record` then `drawLayer`), the `withTimeoutOrNull(250)` capture, failure and
timeout both log and switch at once, `snapTo(1f)` then switch, two `withFrameNanos { }`, then `animateTo(0f, spec)`, the
`finally { outgoing = null }`, reduce motion as `drawDark = darkTheme` plus a `SideEffect`, first composition at the end.
Differences, all justified: `reduceMotion` is a parameter fed from UIKit (`NightModeLaunch.kt:41-49`, kept current by the
notification); the log is `println`; the info log of the picture's size is dropped.

- Spring: Android uses `MotionScheme.expressive().fastEffectsSpec()` (`Theme.kt:126`, `MotionTokens.kt:142`). iOS writes
  `spring(dampingRatio = 1f, stiffness = 3800f)` (`:44`). Those are Material's published expressive fast-effects values **[general]**; I did not read Material's source here, and
  the report says it did not either ("not read from Compose Material's own source here"). Rated N2.
- Composition count: the T-run log shows the stub composed once at the dark end; the plant run lists three compositions
  (`[light, dark, dark ...]`) and fails `turningNightModeOnRecomposesOnceNotOnEveryFrameOfTheFade`; C's run lists
  `[light, dark]`, two, as asserted [CI 47744830377, 47744872095]. The test is the same shape as Android's (at most two, only
  the ends).
- Drawn blend at C: 0.939 for four frames (the switch frame and the held frames), then 0.521, 0.181, 0.065, 0.029, 0.018,
  0.014, 0.011 [CI]: monotone, inside the ends, six frames part-way. Same as the report's table.
- Leak of the picture: `outgoing` is cleared in `finally` (`:89-91`), including on cancellation by a second change, so no
  reference is kept after the fade. `ImageBitmap` has no disposal call in common Compose; the native memory goes with the
  reference, as on Android. No test checks that the reference is cleared after the fade or after a cancelled one; the
  behaviour is by reading only (N3). A rapid second change mid-fade cancels, clears the picture, and captures only the new
  content (the old picture is not in the recording), so the second change pops from the half-faded look: same as Android's.
- Over the map: a UIKit view under Compose is not in the picture, so only the chrome fades (stated in the file header
  `:34-36`). The simulator map is currently a single background layer, so nothing is visible either way; device item.
- Tests that pin held frames: none beyond the four-frame run of 0.939s in the log; the assertions do not require the hold
  (Android's do not either).

## 4. The frame seam

`git diff origin/app...HEAD` on the frame files: `FrameTheme.kt` (+`LocalFrameDark`, `frameColors()` reads it, `frameColorsFor`),
`MapFrame.kt` (+2 lines), `MapFrameSlots.kt` (+1 slot `toolsPage`), `MapFrameLaunch.kt` (+18/-1: the root, the slot, the probe).
Small and additive, and the fallback to `isSystemInDarkTheme()` when no root is present keeps frame-only tests unchanged.

It will conflict with `app-frame-part2`: `git merge-tree` of the two heads reports content conflicts in `MapFrameSlots.kt`,
`MapFrameLaunch.kt`, `app.yml` and `brouter.yml` (the last two are branch lists and touch comments). `MapFrame.kt` and
`FrameTheme.kt` merge cleanly. Part 2 turns the slots into `var ... by mutableStateOf` properties, shown by its own comment
as the place "night mode fills theirs" (`mapFrameSlots()`), and moves the launch into one process-level slots object.
Consequences for the merge, **S1**: (a) `toolsPage` must become another `var toolsPage by mutableStateOf(...)`;
(b) `MapFrame.kt` here says `else if (state.tab == FrameTab.TOOLS && slots.toolsPage != null) { slots.toolsPage.invoke() }`:
once `toolsPage` is a delegated `var`, Kotlin cannot smart-cast it and `.invoke()` will not compile; it needs
`slots.toolsPage?.let { it() }` or a local; (c) `NightModeRoot` wraps the `ComposeUIViewController` content in
`MapFrameLaunch.kt`, which part 2 rewrites (the frame is the default launch there, so Night Mode would then reach the
default path). Whichever merges second should do this; it is mechanical and the conflict is small. It is not a reason to
hold either branch, but the second merger should not take "both sides" blindly.

## 5. The Settings push and the edge swipe

The coder's claim holds [read]: the two `settings.page` frame checks (`NightModeUITests.swift:61`, `:168`) pass whether or not
the page moves, and the probe read 1.0 in every case (6662b92, run 47791415944, which ended cancelled; its `app-ui` failed).

**The probe is wrong, not (on this evidence) the push.** `ToolsPage.kt:89-90`:

```
SideEffect { tools.settingsOffsetFraction = ... offset.value / widthPx ... }
if (open || offset.value < widthPx) { SettingsPage(...) }
```

`offset.value` is read in composition only through the `if`, and `open || ...` short-circuits: while `open` is true,
`offset.value` is never read in composition, so the composition does not observe it and does not recompose while the spring
runs. The `SideEffect` runs when `open` flips to true (offset still `widthPx`, so the fraction is 1.0) and never again.
That explains 1.0 in every test with Settings open, "after back" (open false, value is read, so it would update; the report
printed it, not gated) and after a short drag (no recomposition when `snapTo` runs from a pointer handler, only the layer
reads it). The push itself uses `graphicsLayer { translationX = offset.value }` (`:96`), read at draw time, which is the
right place. [inferred from Compose's snapshot rules; not run. A fix would read the value with
`snapshotFlow { offset.value }` in a `LaunchedEffect`, or `derivedStateOf`, and a one-line positive control: probe reads 0
once open settles.]

Independent evidence that the page does settle in place: `testEveryRowSelectsAtEachPointOfItsBounds` taps rows at points
computed from their accessibility frames, and `testDarkChosen...` reads a pixel of the page after choosing; both passed at C
[CI]. If the page sat off by a third of a screen those taps and pixel would have missed. Weak on one point: a pixel taken
from Tools' own background (the same colour) would also pass, and the tap tests would pass if the frame includes the layer
offset and the page were stuck partway, which the 6 pt-per-channel pixel cannot see.

Gap rating: **S4.** The springs-back case ("a short slow drag") asserts only the frame's `minX` (which the coder says does
not track the layer) and that the page `exists`, so it proves "still open" and nothing about the page having returned to 0.
The back swipe's closing path is covered (the page stops existing, `:155`, `:163`), and the decision rule has a unit test
(`backSwipeGoesBackPastAThirdOrOnAFlick`, covering the three branches and the zero case). What is not shown: a drag released
short leaves the page offset zero. Reading `SettingsPage.kt:216-220` I see the spring-back is `animateTo(0f)` on the page's
own scope, which looks right. So: a probe bug plus a test gap, no evidence of a product bug; fix the probe and gate on it
(or measure with a pixel at the left edge of the screen after the drop, which needs no probe). Not blocking because the
behaviour reads correct and every other gate passed.

Other reading of the swipe: starts only within 24 dp of the edge (`:197`); drag consumed only after touch slop, so a tap on
the back button (starts at 4 dp padding, inside the zone) still reaches `clickable`; velocity unit matches `FLICK_SPEED` in
px/s; a drag started during the push animation cancels it (`snapTo`). Fine.

## 6. Tests and runs

- Meaningful: the store (never written, round trip across a new store, unknown name and wrong type logged, clear), the rules
  (words and order, six resolve cases, choose/stored/next process, the swipe rule), the fade (positive control, count,
  drawn blend, reduce motion), five UI tests including a dark-appearance pass and screenshots. There is no Kotlin test of
  `applyNightModeToWindows` or the retry (S2); window style is covered by the UI probe only.
- T 6df51e3, app 47744760474 [CI]: failure; `147 tests completed, 7 failed`, all Night Mode's, matching the report; the UI job
  also failed.
- C adce1d9, app 47744830377 [CI]: success; all jobs green; UI log "OK: all 22 named tests ran and passed" with the five
  `NightModeUITests` cases passing (the dark one in the dark pass). I read the UI job's log, and the framework job's
  NIGHT-FADE lines; I did not recount 147 from a summary line.
- Plant 1766798, app 47744872095 [CI]: `147 tests completed, 1 failed`, the composition-count test, as predicted; `app-ui` green.
- The two commits after C changed the UI test and the probe (6662b92, e2ef768). Neither of their app runs completed
  (47791415944 cancelled with `app-ui` failed; 47832530213 cancelled), so **no completed app run exists between C and the
  final head**; the first completed verdict on the probe change and the restored frame checks is the final head's run
  below. N4.
- brouter at T (47744760487) and at 6662b92 (47791415889): `jvm` failed at `:brouter:msunReference`, `curl: (22) ... 503`
  [CI, second one read]. A fetch failure twice, not this change, but it is also two runs without the engine's tests; the final
  head is the third try.
- Final head 6f3f1e5, checked at the time of writing: app 47832670827, shared 47832670755, brouter 47832670926 all
  `queued` at the run level; app jobs: `png-region` success, `app-klibs` in progress, the rest queued; shared-linux and
  brouter `jvm`/`jvm-production` in progress. **Not finished.** I did not wait.

## Findings

Blocking: none.

Should-fix
- **S1.** Merge with `app-frame-part2` conflicts (`MapFrameSlots.kt`, `MapFrameLaunch.kt`) and `slots.toolsPage.invoke()`
  will not compile once the slot is a delegated `var`; plan the merge by hand and re-run all gates (section 4).
- **S2.** The window override: the retry stops on the first window that takes it, gives up silently after 60 frames, and
  is not reapplied for a later window (`NightModeRoot.kt:25-27`, `NightModeLaunch.kt:57-72`). Log the give-up, keep trying
  until the *app's* window has it, re-apply on becoming active. Low likelihood on a one-scene app.
- **S3.** "No light flash for a Dark user" holds for Compose's first frame only; the launch screen (`UILaunchScreen: {}`) and
  the status bar before the override are the phone's. Correct the claim or fix the launch screen; check on a device.
- **S4.** The push probe is broken (short-circuited `offset.value` read, section 5) and the push/spring-back checks cannot
  fail on a stuck page. Fix the probe, gate it, give the spring-back a real check.

Notes
- **N1.** Night Mode exists only under the `map-frame` launch argument until part 2 makes the frame the default.
- **N2.** The 3800/1 spring is from Material's published tokens, not read from source; a one-line read of the Compose
  Material source (or Android's own `MotionScheme` test) would close it.
- **N3.** No test that the picture reference is cleared after the fade or after a cancelled fade.
- **N4.** No completed app run between C and the final head; the final head's run is the first for the probe change.
- **N5.** Tools tab: a second tap on the active tab does not pop Settings (iPhone habit); the back label reads "Tools"
  (iPhone's pattern); the "Night Mode" heading is not upper-cased (the report's choice, section 15).
- **N6.** An unknown stored value is not rewritten, so it logs on every launch until the person chooses.

## For the owner

- Nothing blocks merging. Decide whether a light launch screen for a Dark user on a light phone is acceptable (S3); it is
  iOS's own limit, and the only remedy is a neutral launch screen.
- Device items, as the report lists, remain: how the fade looks on an iPhone, the edge swipe under a thumb, alerts and the
  keyboard following the override, Reduce Motion changed on hardware, and (added here) the launch and the status bar for a
  Dark user on a light phone.
