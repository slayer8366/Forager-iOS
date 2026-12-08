# The iPhone stores the height above the ellipsoid, as Forager does: pre-build (dispatch `2026-12-06-ellipsoid-height-ios.md`)

Record: RECORD -337 (the planner's ruling: the iPhone keeps Forager's contract and stores `ellipsoidalAltitude`), -245
(backup both ways: the database is a contract between the two apps); Forager RECORD -1792 (the owner: **"Keep raw, show
sea level (Recommended)"**). Read from the remote: the dispatch and RECORD -245, -337 on `records-after-236`; the rules
dispatch `2026-12-04-repositories-ios-build.md` and the rules it points to. In Forager: `shared/.../domain/SeaLevelHeight.kt`
and `LiveHeight.kt` at this repository's pin 5ab4ed49f; `app/.../domain/GpxSeaLevel.kt` at `pre-main`;
`docs/audits/2026-10-28-altitude-report.md` and RECORD -1792, -1793 on `records-after-173`. Branch `app-ellipsoid-height`
from `origin/app` 52e3d2a. Each claim is marked **read**, **run** or **inferred**.

## 1. Every place an iOS height enters (read, at 52e3d2a and the pin)

`git grep -n -i altitude` over `app/src/iosMain`, `iosApp` and the fetched `shared/src/commonMain`, then each hit traced.

| # | Where | What it does with the height |
|---|---|---|
| 1 | **The adapter**: `CoreLocationReading.kt:88` at 52e3d2a (`:95` after the merge 7fdf570, `:101` after the review's fixes), `altitudeMeters = if (verticalValid) altitude else null` | **The only place a height enters the app.** `CLLocation.altitude` is above mean sea level (Apple, section 2). The only `CLLocation` read in the app (`CoreLocationWrapper.kt:119`); no other `CLLocation`, last-known source or map location reads a height (`IosAlerts.kt:28`: no `lastKnownLocation` on iOS yet). |
| 2 | `IosLocationTracker.kt:55` | `LocationFix.Update.altitude = altitudeMeters`, unchanged. |
| 3 | **The recording session** (shared `RecordingSession.kt:98`) | `fix.toTrackPoint()` (`LocationTracker.kt:70`, field for field) with the barometer's pressure beside it, then the shared repositories (`RoomTrackRepository.kt:125`, `:137`) into `track_points.altitude`. The origin and end waypoints the same way (`RoomWaypointRepository.kt:42`, `:57`). |
| 4 | `IosRecordingWatches.kt:126`-`:135` | The kept point back to an update for the map's dot: the height carried as stored. |
| 5 | **The barometer's pairing** | `pressureForPoint` (`PressureProvider.kt:30`) adds a pressure; it never reads the height. `barometricHeights` (`BarometricHeight.kt:89`-`:103`) takes the **level** from the GPS height ("the ellipsoid's", its own KDoc, lines 10 to 14) and the shape from pressure. |
| 6 | **The way back's climbs** | `ClimbAllowance` reads `barometricHeights` and counts climbs and descents: changes only. The Return control's difference (`ComputeReturnToStartUseCase.kt:13`-`:16`): start minus here, a change. |
| 7 | **Height for show** (shared, no iOS reader yet) | `LiveHeight.onFix(SeaLevelHeight, at)` and `ShownHeight.Known.seaLevelOf(raw) = raw + aboveRawMeters`; `ReturnToStartInfo.withLiveHeight` (`ReturnToStartInfo.kt:40`-`:52`: "**The rule this rests on: [startAltitudeMeters] is a raw GPS height**"). No `SeaLevelConverter` on iOS yet; no iOS screen shows a height. |
| 8 | **GPX `<ele>`** | `gpxHeightsAboveSeaLevel` is in Forager's `app/` (`GpxSeaLevel.kt`), **not** in `shared/`; iOS has no GPX writer yet. It is `converter.seaLevel(lat, lng, raw).meters` per point and waypoint, imported tracks untouched. |
| 9 | **The G harness** (`LocationRun.kt:66`-`:69`) | Prints `altitudeMeters` in each `G: fix` line; `tools/g-location-check.py` prints the distinct values, not gating. |
| 10 | **Tests and fixtures** | `CoreLocationWrapperTest.kt:50`-`:57` and `IosLocationTrackerTest.kt:64`-`:71` build a `CLLocation` with `altitude = 41.5` and assert 41.5 comes out: they pin the old meaning and change with this. `:66`-`:68` and `:131`-`:132`: an invalid vertical accuracy gives `null`, unchanged. Elsewhere (`IosOffTrackAlertTest`, `IosRecording*Test`, `ForagerRepositoriesTest`) heights are constants on hand-made points (100.0, 100.5), meaning-neutral. The Android-made fixture database and the replay rows are Android's: already ellipsoid. |

**Stored data to migrate: none (inferred).** The owner has no iPhone (CLAUDE.md); every iOS database so far was made on
a CI simulator and thrown away, and the simulator's fixes carry no valid height (section 3). So no stored iOS height has
the old meaning, and nothing is migrated.

## 2. `CLLocation.ellipsoidalAltitude` and its validity (read, Apple's documentation in its JSON form, 2026-12-06)

- `ellipsoidalAltitude`: "The altitude as a height above the World Geodetic System 1984 (WGS84) ellipsoid, measured in
  meters." iOS 15.0 and later; the app's floor is 16 (the dispatch). "The `ellipsoidalAltitude` value is valid if
  `verticalAccuracy` is greater than 0, and invalid if `verticalAccuracy` is 0 or below. If `verticalAccuracy` is 0 or
  below, `ellipsoidalAltitude` is invalid and contains the value 0.0."
- `verticalAccuracy`: "A positive `verticalAccuracy` value represents the estimated uncertainty associated with `altitude`
  and `ellipsoidalAltitude`." So **one validity rule covers both**, and the adapter's existing rule (`verticalAccuracy >
  0.0`, else `null`) carries over unchanged. Without it an invalid fix would store 0.0, a fabricated height.
- `altitude`: "an orthometric height, which is the height above the approximate mean sea level … In most cases, Core
  Location approximates mean sea level using the Earth Gravitational Model 2008 (EGM 2008) geoid".
- **No public initializer sets `ellipsoidalAltitude`** (the `CLLocation` page's initializers: none takes it). So a test
  cannot build a `CLLocation` with chosen, distinct heights; the tests use a Kotlin subclass overriding its getter, as
  `FakeManager` already overrides `CLLocationManager`'s (`CoreLocationTestDoubles.kt:16`-`:31`). What an initializer-built
  `CLLocation` itself reports is printed on the simulator (section 3).

## 3. What the simulator gives (to be read in CI, not assumed)

What is known (read, `docs/audits/2026-12-03-location-adapter-ios.md:127`-`:128`, `:202`): `simctl location` fixes carry
vertical accuracy -1, so `altitude` is invalid and the adapter stores `null`. By Apple's rule (section 2) the ellipsoidal
height is then invalid too, and **the prediction is that the simulator cannot give a valid ellipsoidal altitude**: 0.0 with
vertical accuracy -1. Two checks, both printed, not gating:

- **The route (G):** `LocationRun` prints, on each 15 s `alive` line, the raw `altitude`, `ellipsoidalAltitude` and
  `verticalAccuracy` of a bare `CLLocationManager`'s `location` (the process's latest fix), before any validity rule.
- **The unit test:** what a `CLLocation` built with Apple's initializer reports for `ellipsoidalAltitude`, with a valid and
  an invalid vertical accuracy.

If the prediction holds, what that leaves unshown: a valid ellipsoidal height from Core Location itself (its value, its
geoid offset against `altitude`, how often it is valid when `altitude` is); the stored value through a real recording.
Those need an iPhone; the tests show only the adapter's handling of values given to it.

## 4. Did any shared rule depend on the old meaning? (read)

Yes, in the direction of the fix: every shared rule that reads an absolute height assumes it is raw, above the ellipsoid.
`ShownHeight.seaLevelOf` and `withLiveHeight` add the geoid offset to a stored height (row 7); `LiveHeight` is fed a
`SeaLevelHeight` converted from the raw height; Android's GPX path converts each stored height (row 8); `BarometricHeight`
says its level is the ellipsoid's. With `altitude` stored, each of these would raise an iPhone height a second time (about
21 m in western Oregon, the altitude report section 2), and a restored database would mix the two (-245). The rules that
read only changes (climbs, descents, the Return difference, the off-track and sundown watches, which read no height) do not
care. **No shared rule needs to change**; only the adapter does.

## 5. The build, test-first

- **T** (the adapter unchanged, predicted red): a new `EllipsoidHeightTest` in `app/src/iosTest/.../location`, at the
  synthetic coordinate 0, 0:
  1. a reading with `altitude` 120.0 and `ellipsoidalAltitude` 98.4 (valid vertical accuracy) stores 98.4: in the
     reading, in the tracker's update, and in the shared `toTrackPoint()`;
  2. an invalid vertical accuracy (0 and -1) still gives `null`, whatever `ellipsoidalAltitude` holds;
  3. **the same as Android for the same raw input:** Android's phone reports raw 98.4 where the geoid lies 21.6 m below
     the ellipsoid; a converter adding that known offset (Android's `AndroidSeaLevelConverter` contract,
     `SeaLevelHeight.Known(raw + offset, offset)`) gives the shown height through the shared `LiveHeight` (no barometer:
     each fix shown as converted) and, per point, the value Android's `gpxHeightsAboveSeaLevel` writes as `<ele>`. Both must
     be 120.0, Android's, from the iPhone's reading of the same place (`altitude` 120.0, `ellipsoidalAltitude` 98.4).
     **Prediction for T:** stored 120.0 not 98.4 (1); shown and `<ele>` 141.6 not 120.0 (3), the double raise.
  4. the printed simulator check of section 3.
  The two existing assertions of row 10 get distinct heights (`altitude` 63.1, `ellipsoidalAltitude` 41.5, still asserting
  41.5): a stronger test, red in T for the same reason.
- **C:** `CoreLocationReading.kt:88` (52e3d2a's numbering; see row 1) reads `ellipsoidalAltitude`; the KDoc says which height and why. `LocationRun`'s
  printed line of section 3.
- **The planted control:** a throwaway branch `app-ellipsoid-height-plant` at C with the `altitudeMeters` line back to `altitude`: red on the
  tests above, for the predicted reason, and nothing else red.
- **CI:** app.yml's branch list gains both branches and `EllipsoidHeightTest` joins the simulator's ran-classes gate;
  app, shared and brouter all run on the push (app.yml and `tools/g-location-check.py` change).

**The one reading of mine, labelled:** the dispatch's "GPX `<ele>`" has no iOS code to test yet (row 8), so test 3 checks
the per-point conversion Android's GPX path makes, through the shared `SeaLevelConverter` contract, against Android's value.
When an iOS GPX writer is built it should call the same conversion and inherit this test's guarantee.

## 6. Results (simulator-checked; runs on `app-ellipsoid-height` and its plant)

| Commit | What | app | shared | brouter |
|---|---|---|---|---|
| 3ee91d4 | this pre-build | (docs only: no run) | | |
| c90a3f3 | **T**, adapter unchanged | 47736028683 **failure**, as predicted | 47736028818 success | 47736028740 success |
| da78c36 | **C**, the adapter reads `ellipsoidalAltitude` | 47744132772 success | (app code only: not triggered) | (not triggered) |
| 7fdf570 | origin/app b347bb1 (the map frame) merged in | 47744170112 success | 47744170186 success | 47744170238 success |
| bf4ebf1 | **planted control** on `app-ellipsoid-height-plant`: the `altitudeMeters` line (`:95` on that tree) back to `altitude` | 47744183419 **failure**, as predicted | (not triggered) | (not triggered) |

- **T** (job app-framework, the G tests step): 113 tests, **4 failed, exactly the four predicted** (section 5):
  `EllipsoidHeightTest.theEllipsoidalHeightIsStoredNotTheSeaLevelOne` ("the reading. Expected 98.4, actual 120.0"),
  `EllipsoidHeightTest.theShownHeightAndGpxEleEqualAndroidsForTheSameRawInput` ("the shown height. Expected 120.0 …,
  actual 141.6": the double raise), `CoreLocationWrapperTest.mappingKeepsMillisecondsAndEveryReportedField` and
  `IosLocationTrackerTest.aPassingFixIsCoreLocationRoundedDownWithEveryField` (both "Expected 41.5, actual 63.1"). The
  invalid-accuracy test and the printing test passed, as predicted. Every other job green.
- **C**: all jobs green; 113 tests, 0 failures, all 20 gated classes ran. **The merge**: all jobs of all three workflows
  green; 138 tests, 0 failures, all 26 gated classes ran.
- **The planted control** (on the merge): 138 tests, **the same 4 failed with the same messages** as T, nothing else; it
  compiled and ran (the test count is the full suite's, and each failure is one this revert produces).

### What the simulator gives for `ellipsoidalAltitude` (read from the runs' logs)

- **An initializer-built `CLLocation`** (`altitude` 120.0): `ellipsoidalAltitude` = **0.0 with a valid vertical accuracy
  (3.0) as well as with an invalid one (-1.0)** (every run above, the step "Recorded, not gating - the simulator's
  ellipsoidalAltitude …"). Apple's initializers do not set it, so a hand-built location reads 0.0 even when its
  `altitude` is valid. Only the subclass in the tests can give it a value.
- **The route's real fixes** (`simctl location`, job app-bundle, runs 47736028683, 47744132772, 47744170112): every
  `G: heights` line is `0.0 0.0 -1.0` (`altitude`, `ellipsoidalAltitude`, `verticalAccuracy`; 15 lines a run, one
  distinct value). **The prediction held: the simulator gives no valid ellipsoidal altitude**, and the adapter stores
  `null`, as it did for `altitude`.

**What that leaves unshown:** Core Location's own ellipsoidal heights (their values, their offset from `altitude`, whether
they are valid whenever `altitude` is); a stored iPhone height through a real recording; and the shown height and GPX on a
real iPhone, which do not exist yet. The tests show that the adapter stores whatever `ellipsoidalAltitude` holds, under
Apple's validity rule, and that a stored value then converts as Android's does. One consequence to keep in mind: if a later
iOS piece ever builds a `CLLocation` itself (a last-known cache, a test fixture, a replay), its `ellipsoidalAltitude` will
read 0.0 with a valid vertical accuracy, and this adapter would store 0.0 as a height. No such path exists today (section
1, row 1).

## 7. The review's fixes (RECORD -345, the owner: "Fix S1, S2, then merge (Recommended)"; review on `review-ellipsoid-height` 704e49f)

Commit 59ae658 (code), on the tree of 7fdf570; `origin/app` was still b347bb1, so nothing to merge.

- **S1:** test 3 of section 5 is renamed `aStoredHeightConvertedOnceIsCoreLocationsSeaLevelHeight` and described for what
  it shows: a stored iPhone height, converted once with a known offset by a stand-in converter with Android's contract,
  equals Core Location's own sea-level height (`altitude`), through `LiveHeight` and as the converted value. The
  duplicate leg (a second `LiveHeight` fed the same input) is gone. Its KDoc says what it does not show (Android's own code;
  a GPX writer's output) and keeps the follow-up: when iOS has a GPX writer, test its `<ele>` through that writer's
  conversion.
- **S2:** `tools/clocation-guard.py` fails if `app/src/iosMain` builds a `CLLocation` (the initializer, a subclass's
  supertype call, or `alloc`; comments skipped). Gating in app.yml's png-region job, with its self-test (one clean case,
  four planted shapes and an empty folder, each refused) and a control on the real tree: `app/src/iosMain` copied, one
  `CLLocation(...)` appended to the copy's `CoreLocationReading.kt`, and the guard refused it. The rule is stated in
  `CoreLocationReading.kt`'s KDoc beside the height paragraph.
- **N1:** the line citations in sections 1, 5 and 6 now name the numbering they belong to; at 59ae658 the line is
  `CoreLocationReading.kt:101`.
- **N5:** the `ELLIPSOID` step's name and its grep are unchanged; the printing test keeps its name.

Runs on 59ae658:
- shared 47791276280: success.
- brouter 47791276365: success.
- app 47791276298, attempt 1: app-klibs, app-release-device, app-bundle and app-ui succeeded; png-region succeeded,
  including the guard, its self-test and the planted control ("OK: the control (a CLLocation planted in a copy of the
  tree) was refused"). app-framework was cancelled with "The job was not acquired by Runner of type hosted even after
  multiple attempts" (an outside failure, macOS capacity). It was rerun once with `rerun-failed-jobs` (attempt 2). That
  rerun had not started when this was written, so app-framework, the job that runs the simulator tests, is **unverified**
  at 59ae658.
