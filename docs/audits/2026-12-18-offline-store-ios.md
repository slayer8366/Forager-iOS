# P3, the offline store on iOS: audit lines (branch app-offline-store)

Short lines for the record, from the planner's calls on 2026-12-18 (RECORD -390, -392).

- **The ambient cache moves with the store (accepted by the planner).** `configureMapStore()` gives the process's map
  runtime `cacheFile` = Application Support/MapStore/maplibre-offline.db, excluded from backup. MapLibre keeps its ambient
  cache (tiles seen while browsing) in the same database, so it moves there too, out of Caches; MapLibre caps it (50 MiB,
  MapLibre Compose 0.20.0's default `maximumCacheSizeBytes`), and resources a downloaded area needs are never counted in it.
- **App Transport Security: Debug only.** `NSAllowsLocalNetworking` (for the UI tests' loopback tile server) is added by a
  Debug-only post-build script in iosApp/project.yml, never in XcodeGen's info properties; app-release-device fails a
  Release device Info.plist with any App Transport Security key, with a control that a copy given the key is refused.
- **Area C's bound.** The harness gives the download against an unreachable style 60 s; with no error reported in that
  time it fails with "no error reported for an unreachable style in 60 s", well below the UI test's 600 s; no retry.
- **The region id** is read from `OfflinePack.toString()` with the `hashCode()` cross-check (the owner: "Read it carefully
  (Recommended)"); never logged.
- **The app's own printed output does not reach the CI job's log** (app run 50501539944: neither harness's "launched" line
  appeared, nor any line the app printed). The UI tests' log lines are the test runner's own `print`s; anything a test
  should read from the app goes in a probe's text (P3's harness lines already did; P5's harness now puts its phase, its base
  being present and its toggle taps, `toggles=N`, in its probe).
- **The lost taps in the picker harness (P5, app runs 50494989181 to 50524099243) were the harness's own layout.** Its
  Close/Open toggle sat at y 1 to 49 pt, under the status bar and the Dynamic Island (safe top 62 pt), where the system keeps
  touches; it took no tap in any run, before an alert or after. The harness's picker now sits inside the safe area and its
  toggle is gone; the tests that closed the picker moved to the real Journal.
- **The delay measurement (app run 50528190349), through the real Journal:** after the confirmation answered Cancel, the
  Journal's Tracks segment tapped 0.2, 0.5, 1, 2 and 3 s after XCUITest saw it gone: every tap landed; the window probe from
  each close showed one key window, nothing presented and interaction on. Not a product fault.

