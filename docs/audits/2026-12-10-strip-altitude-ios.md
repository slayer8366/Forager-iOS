# The strip's altitude on iPhone, and the coordinates' spacing: pre-build confirmation (2026-12-10)

Branch `app-strip-altitude` from app dd46ffd. The planner's call (2026-12-09, technical): the small version, Android's
no-barometer path; the barometer steadying is a later piece. Android read at pre-main 6e3ffd0b6.

## 1. What the app carries today [read]

- **Core Location's reading** (`location/CoreLocationReading.kt:39` to `:52`): `altitudeMeters` is `ellipsoidalAltitude`
  (`:101`), valid only with a positive vertical accuracy (`:97`); `CLLocation.altitude` (above mean sea level) is read
  nowhere on the way to a fix. It is read once more, for the G probe's log line only (`location/LocationRun.kt:97`).
- **The fix** (`:shared`'s `LocationFix.Update`, fetched, pinned): `altitude` is that ellipsoid height
  (`location/IosLocationTracker.kt:55`). The recording stores it as is (RECORD -337; Forager RECORD -1792 "Keep raw, show
  sea level"). **This piece does not change what is stored:** the fix's `altitude` stays the ellipsoid height.
- **`:shared`'s sea-level model** (`domain/SeaLevelHeight.kt`): `SeaLevelConverter` (raw height to `Known(meters,
  aboveRawMeters)`, `Unsupported`, `NoHeight`), and `liveHeightToShowMeters` (`domain/LiveHeight.kt:38`). The app's only
  converter today is `NoSeaLevelConverter` (GPX export, `journal/IosTrackActions.kt:85`).
- **The strip** reads `MapScreenState.altitudeMeters` (`frame/FrameStripReadouts.kt`), which nothing sets: "Alt unavailable".
- **Units:** the iPhone's unit system is the region's (RECORD -348, `journal/IosJournalTexts.kt:33`).

## 2. What Android shows [read]

- `liveAltitudeMeters` (`ui/availability/AvailabilityUiState.kt:467`): none with no fix; else
  `liveHeightToShowMeters(shownHeight, liveFix.altitude)`: the shown sea-level height when known, else the fix's own height.
- With no barometer, each fix's sea-level height as it comes, unsmoothed (`domain/LiveHeight.kt:73`, `:184`).
- Its converter is the platform's (`location/AndroidSeaLevelConverter.kt:20`, API 34); the iPhone's platform gives the same
  figure directly: `CLLocation.altitude` from the same location.
- Shown as `formatWholeLength(meters, unitSystem)` (`domain/model/UnitSystem.kt:82`): whole metres " m" or whole feet
  (metres / 0.3048, rounded) " ft"; label "Alt" when there is room (`NavigationHudText.kt:51`); "Alt unavailable" only when
  there is no height (`:61`; `LiveHeight.kt:22` to `:33`: never while the fix carries a height).

## 3. The build

- `CoreLocationReading` gains `seaLevelAltitudeMeters` (`CLLocation.altitude`, under the same vertical-accuracy rule).
- `IosSeaLevel`: each reading that becomes a fix records `altitude - ellipsoidalAltitude` (the geoid's depth there);
  `IosSeaLevelConverter` (a `:shared` `SeaLevelConverter`) answers `Known(raw + depth, depth)`, `NoHeight` with no raw
  height, `Unsupported` before any reading carried both (then Android's rule shows the fix's own height).
- The frame: on every fix it shows (the frame's own or J's), `altitudeMeters = liveHeightToShowMeters(shown, fix.altitude)`
  with `shown` from the converter, as Android's no-barometer path; the strip formats it by the region's unit.
- The coordinates' spacing: **as Android, unchanged.** The planner first asked the corner strip's width to add the readout's
  12 pt shift toward the dots; Android's width deliberately does not (`CompassStripMeasurement.kt:44` to `:58`: "A placement
  only: nothing is measured differently ... At most it overlaps the button's tap target"), and the planner withdrew the call
  in favour of Android's (2026-12-10). Tested instead: the need leaves the shift out; in landscape the coordinates stay
  inside the strip and whole. If on iPhone the text meets the dots' drawn glyph where Android's does not, the two
  screenshots go to the planner for the owner.

## 4. Tests and plant (predictions written before they run)

- Kotlin: the shown height per Android's rule (Known, NoHeight, Unsupported); the converter from readings; the corner need
  with the shift. UI: an injected location with an altitude shows that height in the strip (an injected location's ellipsoid
  height reads 0.0 on the simulator, so the shown figure is the sea-level one); in landscape the coordinates end before the
  three-dot button's square.
- **Plant P6, the raw height shown** (the converter ignored): predicted red the Kotlin Known case and the UI height test;
  green the rest. The UI half rests on the simulator: Core Location has no initializer that sets `ellipsoidalAltitude`
  (`CLLocation(coordinate:altitude:horizontalAccuracy:verticalAccuracy:...)` takes one altitude), so the injected location
  cannot state both heights; if the simulator reports the ellipsoid height equal to the given altitude, the plant's UI half
  passes and only the Kotlin case is red.

## 5. "No strip measures in the probe" on app dd46ffd (app 48508894325) [read in its log and the code]

`testThePortraitStripShowsItsReadoutsOnOneLine` found the probe at 8.3 s and the coordinates at 9.4 s, then waited 5 s for
`stripFit` and saw none (failed at 15.8 s). Cause: since the review's S4 the strip writes its measures only while
`state.readout.probing` is on, and `MapFrame` turns that on in a `SideEffect` after its first composition; `probing` and
`stripFit` were plain fields, so turning probing on recomposed nothing, and on a still map (fix steady, camera at rest)
nothing else recomposed the strip or the probe's label: the measures never appeared. On the branch's own checks other
recompositions (the camera settling, a fix arriving) came by chance. Not the test reading before layout. Fixed: `probing`
and `stripFit` are snapshot state, the strip reads `probing` in composition and writes its measures after it (the shade
the same way), so turning probing on recomposes the strip and then the probe. Test-first: `FrameStripReadoutTest`'s
probing-turns-on case (16f4890), red on the plain fields by reading.
