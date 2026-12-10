# The strip's altitude on iPhone: pre-build note (docs only, no code)

Android read at pre-main 6e3ffd0b6; iOS at app-landscape-strip 015c10f (app 0f6a9e0 merged).

## 1. What Android's strip shows [read]

- **The value:** `AvailabilityUiState.liveAltitudeMeters` (`ui/availability/AvailabilityUiState.kt:467`): nothing with no fix;
  otherwise `liveHeightToShowMeters(shownHeight, liveFix.altitude)` (`domain/LiveHeight.kt:38`): the shown height above sea
  level when there is one, else the fix's own GPS height.
- **The shown height** (`LiveHeight.kt:140` to `:185`): each fix's sea-level height from the platform's converter
  (`location/AndroidSeaLevelConverter.kt:20`, `android.location.altitude.AltitudeConverter`, API 34). With a barometer, the
  barometer's height anchored to it (a median over the first minute, then drifting toward each fix, `:45` to `:58`); with
  none, "each fix's sea-level height is shown as it comes, unsmoothed" (`:73`).
- **A phone that cannot convert** (below Android 14): the converter logs once and answers Unsupported
  (`AndroidSeaLevelConverter.kt:46` to `:53`), so the shown height is Unavailable, and the strip falls back to **the fix's
  own GPS height (the height above the ellipsoid), labelled "Alt" like any value**: RECORD -2022, the owner: "Today's GPS
  height"; "Never 'Alt unavailable' while the fix carries a height" (`LiveHeight.kt:22` to `:33`, RECORD -1885). "Alt
  unavailable" only when the fix carries no height. (A GPX export on such a phone leaves `<ele>` out rather than write the
  raw height as sea level, `domain/GpxSeaLevel.kt`; that is the file, not the strip.)
- **Units and form:** the user's unit system, whole feet or metres (`formatWholeLength`), default imperial; refreshed on
  each fix and reading (`AvailabilityLiveLocation.kt:157`).

## 2. What the iPhone has [read]

- **A sea-level height without a geoid table of our own:** Core Location's `CLLocation.altitude` is already above mean
  sea level (Apple's conversion); `ellipsoidalAltitude` is the raw height. So the iPhone is not the "cannot convert"
  phone: the platform converts, as Android 14's does.
- **What the app keeps:** the frame's fixes carry `ellipsoidalAltitude` only, by design (RECORD -1792 "Keep raw, show sea
  level"; `location/CoreLocationReading.kt:25` to `:30`, valid only with a positive vertical accuracy, `:97` to `:101`).
  `CLLocation.altitude` is read nowhere on the way to the strip.
- **A barometer:** `IosPressureProvider` exists (barometer piece, merged); CMAltimeter also gives absolute altitude on
  newer phones. Nothing yet feeds `MapScreenState.altitudeMeters`, so the strip says "Alt unavailable".

## 3. The smallest honest version (proposed)

Carry Core Location's own sea-level `altitude` beside the stored ellipsoid height, from the same `CLLocation`, valid under
the same vertical-accuracy rule, and feed the strip that per fix: Android's "no barometer" behaviour (each fix's sea-level
height, unsmoothed), labelled "Alt" in whole feet. Nothing stored changes (the raw height stays raw). This is Android's
path for a phone that can convert; the iPhone never needs the cannot-convert fallback, and so never shows the ellipsoid
height as if it were sea level. The barometer steadying (Android's `LiveHeight` anchor) is the next layer, a separate
piece, with Android's constants.

## 4. Questions for the planner (not decided here)

1. The smallest version as above, or straight to Android's barometer-steadied height?
2. A fix with no valid vertical accuracy: "Alt unavailable" (Android's rule with no height in the fix), proposed.
3. Simulator limits: an injected location's sea-level altitude is whatever the test sets; the ellipsoid piece found an
   app-built `CLLocation` reads 0.0 for `ellipsoidalAltitude` (its report, section 6), so the tests need the fix seam, not
   injected locations, for the height. Device check for the true figure.
