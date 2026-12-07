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
