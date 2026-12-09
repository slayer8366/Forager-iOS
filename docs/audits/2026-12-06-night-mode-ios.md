# Night mode on iOS: pre-build (dispatch `2026-12-06-night-mode-ios.md`)

For an iOS coder. Record: RECORD -245, -331, -335. Rules as in `docs/dispatches/2026-12-04-repositories-ios-build.md`.
Read from the remote: the dispatch, RECORD -245, -331 and -335 on `records-after-236` (30c7e5a). In Forager, `pre-main`
5ab4ed49f: `AvailabilityViewModelNightModeTest.kt`, `NightModeFadeTest.kt`, `ui/theme/Theme.kt`, `ui/theme/ColorSchemeFade.kt`,
`ui/motion/MotionTokens.kt`, `ui/motion/ReduceMotion.kt`, `domain/AppThemePreferenceRepository.kt`, `domain/model/AppThemeMode.kt`,
`data/repository/DataStoreAppThemePreferenceRepository.kt`, `DataStoreMapPreferencesRepository.kt`, `domain/MapPreferencesRepository.kt`,
`ui/availability/AvailabilitySettingsRows.kt`, `AvailabilitySettingsPages.kt`, `AvailabilitySettingsPrefs.kt`,
`AvailabilityUiState.kt`, `MainActivity.kt` (the theme's resolution and the system bars), `ui/map/BasemapStyles.kt`,
`ui/map/NightColour.kt`, `ui/theme/MapPalette.kt`, `ui/map/MapCreditStrip.kt`. Here: `app-map-frame` 440bec2 (`FrameTheme.kt`,
`FrameMap.kt`, `MapFrame.kt`, `MapScreenState.kt`, `MainViewController.kt`, `ForagerApp.swift`) and its pre-build
`docs/audits/2026-12-05-map-frame-ios.md` section 5; `IosSundownPreferences.kt` (the iOS settings precedent). Branch
`app-night-mode` from `origin/app` 52e3d2a. No code built.

Marks: **[read]** opened today at the commit named; **[inferred]** my reasoning, not run; **[general]** platform knowledge or
a web source, not checked against a device; **[ruling]** an owner's ruling, cited.

## 1. What Android calls night mode: two settings, not one [read]

Android has two independent settings, side by side in **Tools > Settings**, between Units and the Map section
(`AvailabilitySettingsPages.kt` `SettingsContent`, `ThemeModeSection` then `NightModeMapsSection`):

| | **Night Mode** (the app's theme) | **Night Maps** (the map's ground) |
|---|---|---|
| Control | A radio group headed "Night Mode": "Light", "Dark", "System Default", in that order; the whole row selects (`AvailabilitySettingsRows.kt` `ThemeModeSection`, `SettingsRadioRow`) | One checkbox row "Night Maps", directly under it (`NightModeMapsSection`) |
| What it changes | Every Material colour role (`Theme.kt` `LightColors`/`DarkColors`); the map chrome's own colours through `LocalForagerDarkTheme` (21 files read it: the cluster, strip, cards, chips, sheets); the status and navigation bar icon style (`MainActivity.kt`, `enableEdgeToEdge` keyed on the resolved value) | The basemap: the V1 raster paint (`BasemapStyles.kt` `NIGHT_RASTER_PAINT`: brightness range swapped, hue rotated 180, so lightness inverts and hue stays); the offline vector style recoloured layer by layer with the same formula (`NightColour.kt` `nightColorOf`) and its sprite inverted; topographic at night switches to Street below zoom 9.5 with a fade to 9.7, and the credits follow (`nightLowZoomBasemap`, `mapCreditsFor`, `drawsNeverFadingCredit`); the marker palette (`MapPalette.forMode`); the offline-region picker's map |
| What it does not change | The basemap or the markers (independence is the owner's instruction on Android: "have it only apply to the theme, not the maps", quoted in `AppThemePreferenceRepository.kt`) | The app's colours |
| Relation to the system | Only "System Default" follows the phone (`isSystemInDarkTheme()`, resolved in `MainActivity`, live: a system change while System Default is chosen re-themes without restarting); Light and Dark ignore the phone | None: a direct choice, never time of day (it replaced an earlier civil-twilight automatic switch and long-press hold, on the owner's request) |
| Stored | DataStore `app_theme_preferences`, key `app_theme.mode` (the enum's name); an older boolean key `app_theme.dark` read as a fallback; an unknown stored name falls back and is logged (`decodeStoredName`). A new install defaults to **System Default** (owner's choice) | DataStore map preferences, key `night_mode.maps`, boolean, default off |
| Before the read lands | The screen state holds **Light** (`AvailabilityUiState.themeMode` default) until the asynchronous read returns. **[inferred]** A user who chose Dark therefore gets one light first composition and then the fade at cold launch; not seen, not checked on the S22 | The map loads **no style at all** until the read returns (`nightModeMapsLoaded`, the cold-launch gate), so a night user never gets a day map first. A failed read opens the gate with night off and logs "Couldn't read the night-maps preference." (`AvailabilityViewModelNightModeTest`, both cases) |
| Write | Shown at once, then stored; a failed write logged, not shown | The same |

Neither setting is in the journal backup (no theme or night key in `data/backup`).

### The fade (Night Mode only) [read]

`ColorSchemeFade.kt` `NightModeBlend`, under `ForagerTheme` (the app's one theme root), from the owner's "Fade the colours"
and "fast and smooth, and not ceremonial and boring" (Forager RECORD -651, -652), rebuilt after the S22 showed one muddy
middle frame (-752):

1. Every frame the content is recorded into a graphics layer.
2. When the resolved dark value changes, the last drawn frame is kept as a picture (timeout 250 ms; failure or timeout
   changes at once and logs under `ForagerNightBlend`, never silently).
3. The scheme switches **once** underneath the picture (one recomposition, not one per frame).
4. The full picture is held for two frames (the heavy recomposition frame is spent under it), then its alpha goes 1 to 0
   on Material's expressive **fast effects** spring (`MotionTokens.nightModeFadeSpec`), about a tenth of a second.
5. Under reduced motion (Android's animator or transition scale at 0, `ReduceMotion.kt`) there is no picture and no fade.
6. The first composition opens at the end already: no fade at launch from the blend itself.
7. The map is a SurfaceView the picture cannot hold, so over the map only the chrome fades.

`NightModeFadeTest` pins: composed at most twice over 30 frames, only at the two ends; drawn luminance monotone, never
outside the two ends, at least three frames part-way, settled on dark within 30 frames; reduced motion: dark on the first
frame, no frame between.

## 2. What iOS has now [read]

`app-map-frame`'s `FrameTheme.kt` holds Android's light and dark chrome colours as `FrameColors` (no Material on iOS) and
picks with `isSystemInDarkTheme()`: the frame follows only the phone (its pre-build section 4: "Android's own night mode is
not ported"). There is no Settings page (the Tools tab is an empty page with its title), no stored appearance, no
override of the window's style (`ForagerApp.swift` hosts the Compose view and nothing else). The map is A2-2's test style:
one background layer, no tiles; real tiles (A2-3) still wait (RECORD, J's pre-build row). The position dot has no night
look on either app (Android's puck code has no night branch [read, by search]).

## 3. The iOS form (proposed)

The owner's words: "Port night mode" (-331; rejected "System only for now"); "Forager look, iPhone behaviour" (-245);
"iPhone habits" for going back (-245).

**Night Mode.**
- One state, the chosen mode (Light, Dark, System Default), in a small holder made once per process beside
  `MapScreenState`, read **synchronously** from `NSUserDefaults` (key `forager.theme.mode`, the mode's name) before the first
  frame, as `IosSundownPreferences` does. A key never written reads as System Default (Android's new-install default); an
  unknown name reads as System Default and is logged. A synchronous read means no cold-launch gate and no light first
  frame for a Dark user (Android's inferred launch blink, section 1, is not reproduced).
- The window's `overrideUserInterfaceStyle` set from it: `.light`, `.dark`, or `.unspecified` for System Default, before
  the window shows and on every change. This is iOS's own mechanism for an app-chosen appearance: the status bar, the
  keyboard, and system alerts and sheets (permission prompts, the share sheet) then match the app, which is what Android's
  `enableEdgeToEdge` fix does for the bars **[general]**. With `.unspecified`, Compose's `isSystemInDarkTheme()` is the
  phone's, live, so System Default follows the phone as on Android.
- A composition local with the resolved value (Android's `LocalForagerDarkTheme`), provided at the frame's root;
  `frameColors()` reads it instead of `isSystemInDarkTheme()` directly, the bug Android's local was made to fix.
- The fade: Android's `NightModeBlend` ported into `:app` `commonMain` (it is Compose UI: `rememberGraphicsLayer`,
  `drawWithContent`, `Animatable`, all in Compose Multiplatform's common API **[inferred; confirm at 1.12.2 at build]**).
  Android's spring is Material's; iOS has no Material, so the spec is written out with Material's expressive fast-effects
  values, read from the library's source at build and cited. Reduced motion from `UIAccessibility.isReduceMotionEnabled`
  and its change notification. The 250 ms timeout and the logged fallback as Android's. The map is a UIKit view under
  Compose, which a Compose picture cannot hold either **[inferred]**: the same consequence as Android, chrome only.
- The control: section 5, Q1 and Q2.

**Night Maps.** Section 5, Q3. With no tiles there is nothing for it to change on iOS yet.

**Going back** from Settings: an iPhone push from the right, a back button top left and the edge swipe (-245 "iPhone
habits"), not Android's slide from the left.

## 4. What can move to `:shared`, and what stays platform UI

| Piece | Where | Why |
|---|---|---|
| `AppThemeMode` (names and labels) and a pure `resolveDark(mode, systemDark)` | `:shared` | Pure; one set of words on both apps. A Forager change (its record, a pin bump here), as the sundown pieces were |
| `AppThemePreferenceRepository` (the get/set interface) | `:shared` | The same contract; Android's DataStore implementation stays in Android's `:app`, iOS's `NSUserDefaults` one in iOS's `:app` |
| Night Maps' rules: `nightColorOf`, `MapPalette`, the style gate `requestedMapStyle`, the credits | `:shared`, **with Night Maps** | Pure Kotlin already (one `.format(` call in `NightColour.kt` flagged by an earlier scan); moved when iOS has tiles to apply them to |
| `NightModeBlend` | iOS `:app` `commonMain` (a port, not a move) | Android's uses `android.util.Log` and Material's motion scheme; Android's `:app` is not shared |
| The colours (`FrameColors`), the Settings page, the window override, reduce motion | iOS platform UI | No Material on iOS; UIKit traits |

If the planner prefers not to touch Forager for five lines, the enum and the rule can be copied into iOS's `:app` with the
labels pinned by a test against Android's words; the move is my recommendation (N5).

## 5. Questions where iPhone habits differ (for the owner)

A departure recorded, not asked: Apple's guidelines advise against an app-only appearance setting
([HIG, Dark Mode](https://developer-mdn.apple.com/design/human-interface-guidelines/foundations/dark-mode)) **[general]**.
The owner has ruled to port it (-331), and field apps do offer one ([ForeFlight's System option](https://foreflight.com/enhancements/ios-system-theme-support);
Gmail's Light, Dark, System default per [MacRumors](https://www.macrumors.com/how-to/enable-dark-mode-gmail-ios)); System
Default stays the default, which is the HIG's behaviour for anyone who never opens it.

**Q1. Where the control lives.**
- **Tools > Settings, as on Android (Recommended).** A Settings row on the Tools page opens a Settings page holding Night
  Mode (and Night Maps when it comes); later settings join it.
- iOS's Settings app (a settings bundle under Forager's entry there). Some iPhone apps do this; it is out of the app, so
  a person at night in the field has to leave Forager to change it.
- Both.

**Q2. Its form and words.** iPhone has no radio buttons; a one-of-several choice is a list with a checkmark on the
chosen row (the Settings app's own form) **[general]**.
- **Android's words, iPhone's list (Recommended):** heading "Night Mode"; rows "Light", "Dark", "System Default"; a
  checkmark on the chosen one; the whole row is the target.
- iPhone's words: heading "Appearance"; rows "System", "Light", "Dark" (system first, as many iPhone apps order it).
- Android's radio buttons drawn as on Android.

**Q3. Night Maps on iPhone.** iOS has no tiles yet (A2-3 waits), so a Night Maps switch would change nothing visible today.
- **With the real tiles (Recommended):** no switch until it changes the ground; then Android's V1 night, its palette and
  its cold-launch gate, as an iOS switch row under Night Mode.
- Now: the switch shown and stored, doing nothing until tiles. A control that does nothing is against the field rules'
  honesty rule; listed only for completeness.
- One setting on iPhone: Night Mode's Dark also darkens the map. Departs from Android's independence, which the owner asked
  for on Android.

## 6. How it is tested (test-first; build only after the frame merges and these are ruled)

Kotlin tests on the simulator (`iosTest`, added to the gate list):
1. The store: never written reads System Default; each mode round-trips; an unknown name reads System Default and is
   logged (asserted through a recording log, as Android's VM test does).
2. `resolveDark`: the six cases.
3. The fade, a port of `NightModeFadeTest` with Compose's multiplatform UI test on the simulator: composed at most twice
   and only at the ends; drawn luminance monotone, inside the ends, at least three frames part-way, settled within 30
   frames; reduced motion one jump. **[inferred]** that `captureToImage` works in Compose's iOS UI test at 1.12.2; if not,
   the drawn half is measured from the picture's alpha per frame instead, and said so.

UI tests (`ForagerAppUITests`, tapping by coordinates):
4. Tools > Settings > Night Mode: Dark with the simulator in light (`XCUIDevice.appearance`): the strip's pixel is the dark
   chrome colour, the probe reports the window's override as dark, and it survives a relaunch.
5. System Default: switching the simulator's appearance re-themes without a relaunch.
6. Light with the simulator in dark: light chrome, light status bar style in the probe.
7. Screenshots of each, portrait and landscape.

Planted control on a throwaway `app-night-mode-plant`: the fade switches the colours every frame (the pre--752 form);
predicted red in test 3's composition count only.

## 7. Field rules

- Glanceable and honest: the choice shows its state by the checkmark; nothing stands in for a map night that does not
  exist (Q3).
- Battery: dark chrome costs no more; the fade is about a tenth of a second of drawing, once per change.
- User-set state persists: stored across restarts, read before the first frame.

## 8. What a simulator cannot show

How dark chrome reads at night outdoors and in glare; whether the fade is smooth on an iPhone (a 120 Hz screen gives the
spring more frames); whether system alerts follow the override on a device as on the simulator; reduce motion's live
notification on hardware.

## 9. For the planner (decisions beyond the dispatch, each to overrule)

- **N1.** `NSUserDefaults`, read synchronously before the first frame; no cold-launch gate for Night Mode.
- **N2.** The window's `overrideUserInterfaceStyle` carries the choice, so system UI matches the app.
- **N3.** The fade ported in `commonMain` with Material's fast-effects values written out; reduce motion from UIKit.
- **N4.** `frameColors()` reads the resolved local, not the phone.
- **N5.** `AppThemeMode`, `resolveDark` and the repository interface move to Forager's `:shared` first (a Forager dispatch).
- **N6.** Built on `app-night-mode` after `app-map-frame` merges into `app` (the Tools page and the frame's colours are
  there); new files in `app/`, one line in `ForagerApp.swift` or `MainViewController.kt` for the window override.

## 10. Rulings (RECORD -336)

The owner's words, verbatim choices, relayed by the planner:
- Q1: **"Tools > Settings (Recommended)"**: a Settings row on the Tools page opens a Settings page holding Night Mode.
- Q2: **"Android's words, checkmarks (Recommended)"**: heading "Night Mode"; rows "Light", "Dark", "System Default" as an
  iPhone checkmark list, the whole row the target.
- Q3: Night Maps **"With the real tiles (Recommended)"**: not in this piece; no switch until it changes the ground.

The planner: N1 to N6 stand, with N5 changed: nothing is copied or moved to Forager's `:shared` now. `AppThemeMode` and
`resolveDark` live in iOS's `:app`, the store behind an interface (`AppThemePreferences`, get and set, with the
`NSUserDefaults` implementation beside it), so a later move to `:shared` is a package change. Section 4's `:shared` column
is therefore a later option, not this build's plan; the planner dispatches a Forager move if it is worth it. The build
waits for the planner's word that `app-map-frame` is merged.

---

# Post-build (RECORD -336, -340)

## 11. What landed (`app-night-mode`)

- 69c788e: `origin/app` b347bb1 (the merged frame) merged in.
- 6df51e3 **T**: the tests, with stubs so they compile and fail (nothing stored, `resolveDark` follows the phone, no fade, no
  Settings, no root); `app.yml` names the branches, the three Kotlin classes and the five UI tests.
- adce1d9 **C**: the build.
  - `night/AppThemeMode.kt`: `AppThemeMode` (Android's words and order), `resolveDark`, `AppThemePreferences`; in `:app`
    (-336, N5).
  - `night/UserDefaultsAppThemePreferences.kt`: `NSUserDefaults`, key `forager.theme.mode`, read before the first frame;
    never written reads System Default; a stored value that is no mode's name, or not a string, reads System Default and
    is logged.
  - `night/NightModeState.kt`: shown at once, then stored; `ToolsState` keeps Settings open across a tab change.
  - `night/NightModeBlend.kt`: Android's fade ported (picture of the last frame, one switch under it, two frames held, then
    a spring of damping 1 and stiffness 3800); instant under Reduce Motion (UIKit's, kept current by its notification);
    a failed or slow picture changes at once and is logged.
  - `night/NightModeRoot.kt`: resolves the mode against the phone, fades, provides `LocalFrameDark`; puts the mode on
    every window as `overrideUserInterfaceStyle` (System Default leaves it unspecified).
  - `night/ToolsPage.kt`, `night/SettingsPage.kt`: Tools with a Settings row; Settings pushed from the right, back by
    the "Tools" button or a swipe from the left edge (past a third, or a flick); Night Mode as a checkmark list, each
    row the target, at least 48 pt high.
  - Frame seam (the planner's word on its shape): `FrameTheme.kt` `LocalFrameDark` (null follows the phone) read by
    `frameColors()`, and `frameColorsFor`; `MapFrameSlots.toolsPage`; two lines in `MapFrame.kt`; the root, the slot and
    the probe in `MapFrameLaunch.kt`.
  - `night/NightProbe.kt`: under the UI test argument, the mode, each window's resolved and override style, and where
    the Settings push stands; `night-mode-reset` forgets the stored choice.
- 6662b92: the probe's push offset in place of two position checks (section 13), `brouter.yml`'s touch, this report.
  Its app run 47791415944 went red: in all five Night Mode UI tests the probe read the offset as 1.0 with Settings
  shown. The next commit puts C's two frame checks back (gating, as green at C) and keeps the probe's offset as a
  printed reading, not a gate, until it is understood.
- Planted control, branch `app-night-mode-plant` 1766798, never merged: the fade's content composed again on every frame
  (`key(outgoingAlpha.value)`), as the blend before Forager's -752.

## 12. Evidence (simulator-checked)

| Run | Head | Result |
|---|---|---|
| app 47744760474 | T 6df51e3 | Red, for the stubs only. Kotlin: 147 tests, 7 failed, all Night Mode's: the store's three (round trip, unknown name logged, other type logged), the rules' three (resolve, stored, back swipe), the fade's drawn blend. The fade's composition count and reduce-motion tests passed at T, as expected of a stub that changes at once. UI: the frame's 17 passed; all five Night Mode tests failed at "no night.probe" |
| app 47744830377 | C adce1d9 | Green: Kotlin 147 tests in 28 files, 0 failures (the three Night Mode classes 13 of 13); UI "all 22 named tests ran and passed, and nothing else failed" (the frame's 17 and Night Mode's 5, the dark one in the dark pass) |
| app 47744872095 | plant 1766798 | Red only where predicted: Kotlin 147 tests, 1 failed, `NightModeBlendTest.turningNightModeOnRecomposesOnceNotOnEveryFrameOfTheFade` ("at most two compositions over the fade's 30 frames, not one a frame: 9"); the drawn-blend test still passed. UI: all 22 passed (no prediction was made; the map being rebuilt on each fade frame broke none of them) |
| shared 47744760467, brouter 47744760487 | T | shared green; brouter's `jvm` red at `:brouter:msunReference`, a download answered HTTP 503, so no engine test ran (a fetch failure, not this change's; the final head runs it again) |

The fade as drawn on the simulator at C (luminance of the page per 16 ms frame after the change): 0.939 for the switch's
frame and the two held after it, then 0.521, 0.181, 0.065, 0.029, 0.018, 0.014, and the dark end, 0.011, from the
tenth frame: six frames part-way, never past either end, about 100 ms of fade after 50 ms held. Compositions over the 30
frames: two, the light end and the dark end.

## 13. The pre-build's four unknowns, answered

1. **`selectable` reaches XCUITest as `isSelected`:** yes. Every check that exactly one row is selected passed, at five
   points of each row's bounds.
2. **The push's `graphicsLayer` offset in the accessibility frames:** still not shown. The two checks that read
   `settings.page`'s frame (settled, sprung back) pass whether or not the frame moves, so they prove only that Settings is
   up (and, after the short drag, still up). An attempt to read the push from the probe (`settingsOffset`, written by a
   `SideEffect` in the Tools page) read 1.0 with Settings shown in every test (run 47791415944): either the write or the
   label's refresh does not happen as I assumed, not diagnosed. It is printed (`NIGHT-PUSH`) and not gated. Whether the
   push settles in place, and springs back after a short drag, is unshown on the simulator; a device item.
3. **The page pixel's tolerance (6 per channel) under the screenshot's colours:** held: the light page (FAF8F3) and the
   dark page (1B1B1B) were each read within it, in both passes.
4. **Picture and capture in Compose's iOS test harness:** both work: `GraphicsLayer.toImageBitmap` made the fade's picture
   and `captureToImage` read it back frame by frame (section 12's figures).

## 14. Conventions checked

The pre-build's checks stand (section 5): field apps offer an appearance choice with a system option (ForeFlight, Gmail);
Apple's guidance against an app-only setting is the departure the owner ruled (-331). iPhone's one-of-several list with a
checkmark, its push from the right with a back button named for the page behind and the left-edge swipe, and a tab that
keeps its own stack are followed as iPhone's own [general, not checked on a device]. Android's words and order kept
(-336).

## 15. Decisions beyond the dispatch (to overrule)

- The push settles in about a third of a second (spring stiffness 400); the back swipe starts within 24 pt of the left
  edge and goes back past a third of the width or on a flick of 500 pt/s.
- The Settings section heading is "Night Mode" as written, not upper-cased as iPhone's grouped lists often draw headers.
- The probe polls the window's style every 200 ms, under the UI test argument only.

## 16. What a simulator cannot show

How dark and light chrome read outdoors, at night and in glare; whether the fade is smooth on an iPhone (a 120 Hz screen
gives the spring twice the frames); a thumb on the left-edge swipe near a case's edge; whether system alerts and the
keyboard follow the override on a device as the window's style does here; Reduce Motion changed on hardware while the app
runs.

## 17. Not done here

Night Maps (with the real tiles, -336); the move of `AppThemeMode` to `:shared` (the planner's, if wanted); any merge.

---

# The review's fixes (RECORD -350): S2, S4, and S3 recorded

The review: `docs/audits/2026-12-07-night-mode-ios-review.md` on `review-night-mode` (f0b127f); nothing blocking. The owner,
verbatim: "Fix them, then merge (Recommended)" for S1, S2 and S4; the launch screen, "Follow the phone". S1, the merge
with the frame's part 2, waits for part 2 to merge into `app`.

## 18. What changed

- **S4, the push probe.** The review read it right: the offset was written by a `SideEffect` in the Tools page, and
  `open || offset.value < widthPx` never read the offset in composition while Settings was open, so the effect ran once,
  at 1.0, and never while the spring or a drag moved the page. It is now collected live from the `Animatable`
  (`snapshotFlow`, `ToolsPage.kt`). The UI tests gate on it again: Settings settles at 0, a short slow edge drag returns to
  0 with Settings still open, and after the back button it reads 1 (the positive control). New `ToolsPagePushTest`
  (Kotlin, coordinate touches): 0 once open and 1 once closed; a short slow drag springs back to 0, with a positive
  control that the page followed the finger.
- **S2, every window.** `applyToWindowsWithin` (`NightWindows.kt`) tries the style each frame until a window takes it,
  and logs once, naming the mode, if none has within 60 frames. On iOS a window takes the style as it becomes visible
  (`UIWindowDidBecomeVisibleNotification`), and every window takes it again whenever the app becomes active
  (`NightModeLaunch.kt`), so the first window that took it is not the only one trusted. New `NightWindowsTest` (a window
  there at once; one after 5 frames; none within 60, logged once). New UI test: with Dark chosen, a launch with
  `night-late-window` makes a 1 by 1 point window that takes no touch 2 s after launch; every window, that one included,
  must resolve to Dark.
- **S3, the launch screen: "Follow the phone", no change.** The launch screen (`UILaunchScreen: {}`) follows the phone,
  not the app's choice, so a Dark user on a light phone sees a light launch screen, and the status bar is the phone's until
  the override is applied after the first composition. Pre-build section 3's "no light first frame for a Dark user" holds
  for Compose's first frame only; this corrects it. A device item.

## 19. Evidence (simulator-checked)

| Run | Head | Result |
|---|---|---|
| app 47834530511 | T 95489f4 (test-first) | Red as predicted: Kotlin 152 tests, 4 failed, all predicted (`NightWindowsTest`'s retry and log cases, both `ToolsPagePushTest` cases); all six Night Mode UI tests at "did not settle in place: 1.0" (so the later-window test stopped before its own check at T). Also red, not this work and green at C: `MapFrameClusterUITests.testADragStopsAtTheStripAndAtTheTabBar` (517 vs 772) and app-bundle's A2-2 colour check; not investigated |
| app 47834624029 | C 1c20adf | UI green: "all 23 named tests ran and passed", the six Night Mode tests among them (settled at 0, 1 after back, sprung back to 0, the later window Dark). Kotlin 152, 2 failed: `ToolsPagePushTest.aShortSlowDragFromTheEdgeSpringsBackToZero` (the test's fault, below) and `IosRecordingAlertTest.theHolderBegins…` (a time-of-day flake from the sundown watch, the planner's, fixed on `ci-flaky`) |
| app 47834634569 | S4 plant a8f5cf7 | UI red only where predicted: "a short slow drag did not spring back: 0.05804312"; every other UI test passed. Its Kotlin job was cancelled, not shown |
| app 47911989813 | d51c3bd | Green, every job: Kotlin 152 tests in 30 files, 0 failures (`NightWindowsTest` 3 of 3, `ToolsPagePushTest` 2 of 2); UI "all 23 named tests ran and passed" |

**The failing Kotlin case at C was the test, not the product:** the UI test of the same drag passed at C (the probe back
at 0 on the simulator) and the plant's went red at 0.058. The Kotlin test split its gesture over two touch inputs with an
idle wait between; which step broke it is not established (it reported nothing on failure). d51c3bd makes it one gesture,
as a finger's, and a failure now reports the offset, whether Settings is open and how far the page followed.

The S4 plant with the test fix and the CI trim merged in (`app-night-mode-plant-s4` 24d0b12, app run 47975476510) is the
run that shows the plant's Kotlin half; its result is reported when read.

## 20. Still open

S1 (the merge with the frame's part 2: the slot read with `?.` once it is a delegated `var`, `NightModeRoot` moved into
part 2's launch, every gate run again); the final check with `full.yml` before the merge; the device items of sections 16
and 18 (the launch screen and status bar for a Dark user on a light phone added).

## 21. The edge swipe that left Settings up (full 48227345528, app 48227368824 attempt 1)

**What happened, from the failed attempt's own log and recording** (`frame-ui` artifact: `test.log`, the screen recording
`28E5AD28-….mp4` of `testTheBackButtonAndTheEdgeSwipe…`, read frame by frame at 10 per second; no new Mac run):

- XCUITest delivered the drag: "Press … (2.0, 524.4) for 0.1 seconds, then drag to … (281.4, 524.4) with velocity of 500.00
  pixels per second", synthesized from 21.54 s to 22.46 s into the test.
- The app received it, and iOS did not take it as a system gesture: the Settings page moved. Its title's left edge, in
  points from the screen's edge, frame by frame: 18 (in place) until 21.4 s; then 38, 38, 38, 44, 62, 82, 166, 188; then
  124, 44, 22, 20, 18 (sprung back) from 22.3 s, while the finger was still moving to 281.
- Nothing of the frame's intercepted it: the Tools tab's page is the only thing under the touch, and the drag reached the
  Settings page's own handler (the page moved by it).
- Timing was not the cause: the probe read the push settled at 0 before the drag (one read at 21.46 s), and the page was
  in place in the recording from 20.7 s.
- **The cause is mine:** the swipe's touch handler sat inside the page it moves (`pointerInput` after the page's
  `graphicsLayer { translationX }`), so it measured the finger in the page's own coordinates while moving the page under
  it: each new offset was the finger's travel minus the page's last offset. The page jumped about under the finger
  (the uneven steps above) and the release read a distance short of the finger's; when that fell under a third, with the
  speed it measured, the page sprang back. Whether it did depended on how the touch events fell against the frames, which
  is why the same drag passed on C, on d51c3bd, in the plant's run and on the rerun. On a phone the page would also have
  stuttered under a thumb.
- **The edge zone:** a touch that goes down within 24 pt of the left edge of the screen (the Tools page's left edge; the
  page fills the window) starts the swipe; the zone runs from x = 0 to x = 24 pt, in portrait and landscape alike.

**Android and iPhone.** Android goes back from Settings by the system back (`BackHandler(enabled = showSettings)` in
`AvailabilitySettingsUi.kt`: the back gesture from either screen edge or the back button; the page does not follow the
finger, it goes back when the gesture completes). iPhone's own back from a pushed page is the interactive pop from the left
edge: the page follows the thumb and goes back past a point or on a flick, else springs back [general; UIKit's edge
recogniser's region was not measured here]. This build does iPhone's, by the owner's "iPhone habits" for going back (-245),
which rules here over the default of doing what Android does; Android's back button has no iPhone counterpart, and the
on-screen "Tools" button stands for it.

**What changed.** The swipe is read on an outer box that does not move; the page's translation is on an inner box
(`SettingsPage.kt`). The finger is measured against the screen.

**The tests, hardened.** `ToolsPagePushTest.theSwipedPageFollowsTheFingerAndAReleasePastAThirdGoesBack`: a slow drag from
x = 2 px to half the width, the page read after each of twenty steps against the finger (within 2% of the width), then a
release past a third goes back. The UI test drags from x = 1, 2, 8, 16 and 22 pt, each a real drag to 70% of the width,
and fails if any leaves Settings up, saying where it started. This round's T (08143c5) and C were pushed together, so
the new tests' red at T is not shown on CI; what shows the fault is the failed attempt's recording above.

**The frame's message test in the same attempt** (`MapFrameLayoutUITests.testAStickyMessageShowsAboveTheTabBarAndGoesOnDismiss`,
the frame coder's): sent to the planner. From its log, the test stalled 11 s between reading the probe (7.07 s) and
the next query (18.11 s), then tapped Dismiss at (366.0, 740.0) at 19.73 s; in its recording (`A1A345CF-….mp4`) the
Dismiss button shows pressed for about 4.5 s and then unpressed, the message still up. Screenshot `frame-message-light`.

## 22. The independent review of 0dc3129: fix-first items

- **S2 withdrawn (the planner, on the owner's Android ruling).** An unknown stored theme value logs and falls back to System
  Default, with no message, as Android does: Forager pre-main 5ab4ed49f `data/repository/SettingsDataStore.kt:62-73`
  (`decodeStoredName`, "Unknown stored $setting '$stored'; using ${default.name}, the default."), the owner's "Fall back
  and log (Recommended)" (Forager RECORD -660 item 3, cited at `:55-56`); the standing rule that the iPhone does what
  Android does. Android's one-time message ("Some settings couldn't be read and were reset. Check Settings.",
  `domain/SettingsResetNotice.kt:43`, RECORD -660 item 2, -661) is for a settings file that cannot be read at all
  (`SettingsDataStore.kt:41-44`); `NSUserDefaults` has no such path for one key (an unreadable store is absent to the app,
  which reads as never written), so it has no iPhone counterpart. Kept: `UserDefaultsAppThemePreferencesTest`'s unknown
  name and other-type cases (System Default, logged).
- **S3, the back button to VoiceOver.** Labelled with the page behind's title, "Tools", a button, with "Back" as its hint
  (Compose's click label is the hint VoiceOver reads after the label and traits: `accessibilityHint()` in Compose
  Multiplatform's `SemanticConfigurationUtils.ios.kt`, read on its main branch, not at the 1.12.2 tag, which was not
  found). No visible word added. UIKit's own back button's exact reading was not compared on a device [unverified].
  **The escape gesture (two-finger scrub) is not added:** Compose turns it into an Escape key press, which reaches the
  app's back navigation (`ComposeSceneMediator.ios.kt`: `performEscape` sends Escape down and up; the key goes to
  `navigationEventInput`); the same input carries Compose's own iOS back gesture (`isBackGestureTrackingTouches`), so a
  back handler for Settings could put a second edge gesture beside this page's. The planner's call: left out, a phone-check
  item (VoiceOver on, a two-finger scrub on Settings: what it does today).
- **S4, the rows.** Role radio button, the three in one selectable group (`settings.night.group`), as Android's
  `SettingsRadioRow`. On iOS this does not make VoiceOver speak a position ("1 of 3"): Compose's iOS role mapping has no
  case for a radio button (the same file's traits: Button, DropdownList, Image, Switch, Tab), and no collection position
  is passed; VoiceOver reads the label and "Selected" on the chosen row, from the selection state. Stated, not worked
  around.
- **S5, cancel and Reduce Motion.** A touch the system cancels is no longer read as a release: Compose hands a cancel
  over as a lift already consumed (`SuspendingPointerInputFilter.onCancelPointerInput`), and the swipe now springs back
  on it whatever the distance. Under Reduce Motion a release short of going back snaps home, as the push does.
  `SettingsPageReviewTest` covers S3, S4 and S5 (a Reduce Motion release home within two frames). **Correction (full
  48350446823, app run 48350512682):** its first S5 case, a drag past half the width then a cancel, could not work here:
  Compose's skiko test input drops a touch cancel ("desktop don't have cancel events as Android does",
  `compose/ui/ui-test/src/skikoMain/kotlin/androidx/compose/ui/test/InputDispatcher.skiko.kt:123-125`, an empty
  `enqueueCancel()`; read on Compose Multiplatform's `jb-main` branch on 2026-12-09, not at the 1.12.2 tag this app pins,
  which was not found), so the touch stayed down and the test waited
  out. It is replaced by a test of the decision (`backSwipeEndGoesBack`: cancelled never goes back; a lift by the usual
  rule). That iOS hands a system cancel to the page as an already-consumed lift is not shown on the simulator: a phone
  check (a swipe from the edge interrupted by pulling down Notification Centre, or by an incoming call, springs back).
- **Noted, no change:** the write cannot report failure (`NSUserDefaults`' set returns nothing). Untested here, for the
  phone check: the keyboard, the share sheet and system alerts following the override; the phone's appearance changing
  while the app runs under System Default; rotation with Settings open. Light `onChromeVariant` text over a dark map
  through the 80% chrome measures about 4.1:1 (the review's figure; Android's own colour).
