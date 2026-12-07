# Review: the iPhone stores the ellipsoidal height (branch `app-ellipsoid-height`, head 0e0f816, against `app` b347bb1)

Reviewer: an independent session. Inputs read: dispatch `2026-12-06-ellipsoid-height-ios.md` and the -337 entry on
`records-after-236`; the branch's report `docs/audits/2026-12-06-ellipsoid-height-ios.md`; the diff (code da78c36, merge
7fdf570); Forager `SeaLevelHeight.kt`, `GpxSeaLevel.kt` (`pre-main`) and RECORD -1792/-1793 (`records-after-173`); Apple's
documentation (its JSON form); the CI logs. **read** = seen in a file or log; **inferred** = reasoned; **unverified** = not checked.

## Verdict

Correct and ready to merge into `app`. No Blocking finding. Two Should-fix items are about test honesty and a cheap
structural guard, not about the shipped behavior.

## 1. The adapter (read)

`CoreLocationReading.kt:91,95` (at head): `verticalValid = verticalAccuracy > 0.0`; `altitudeMeters = if (verticalValid)
ellipsoidalAltitude else null`. Correct against Apple, read on developer.apple.com (documentation JSON, 2026-12-07):

- `ellipsoidalAltitude`: "The altitude as a height above the World Geodetic System 1984 (WGS84) ellipsoid, measured in
  meters." Discussion: "The ellipsoidalAltitude value is valid if verticalAccuracy is greater than 0, and invalid if
  verticalAccuracy is 0 or below. If verticalAccuracy is 0 or below, ellipsoidalAltitude is invalid and contains the value
  0.0." Valid values can be negative (below the ellipsoid); the code keeps them (no sign test).
- `verticalAccuracy`: "A positive verticalAccuracy value represents the estimated uncertainty associated with altitude and
  ellipsoidalAltitude ... If verticalAccuracy is 0 or a negative number, altitude and ellipsoidalAltitude values are invalid.
  If verticalAccuracy is a positive number, altitude and ellipsoidalAltitude values are valid."
  So **yes, ellipsoidalAltitude shares verticalAccuracy's validity**, and the existing `> 0.0` rule (0 counts invalid) matches.
- Availability: the page's platform data says `ellipsoidalAltitude` is introduced at iOS 15.0. The project's floor is 16
  (`iosApp/project.yml:8`; the target setting at `:108` says 17.0): available.
- Direction matches Forager: `SeaLevelHeight.kt` (Forager) says the stored raw height is the ellipsoid height and sea level
  is derived only for display; `GpxSeaLevel.kt` converts each stored point for `<ele>`. Storing `altitude` would be
  converted twice. The KDoc added at `CoreLocationReading.kt` says this.

## 2. Other places a height enters (read)

`grep -rn -i altitude app/src/iosMain iosApp`: the only `CLLocation` height read in the app is the adapter. Other hits:
`IosLocationTracker.kt:55` (`altitude = altitudeMeters`, the reading's), `IosRecordingWatches.kt:130` (the stored point
passed back, not Core Location), `LocationRun.kt` (the G printing; the new `heightsLine` reads `altitude`,
`ellipsoidalAltitude`, `verticalAccuracy` deliberately, for the printout only), Core Motion files (relative altitude,
pressure only). No `CLLocation(` initializer anywhere in `iosMain`; no `lastLocation` read; the map frame work merged from
`app` (`IosFramePlatform.kt`, `MapFrameLaunch.kt`) uses `CLLocationManager` for authorization only. Recording session,
barometer pairing and the way back's climbs live in shared code that take the adapter's value (the report's table rows 3 to 6,
which I spot-checked against the shared sources it cites: unverified at the line level, consistent with the above). Tests:
the two adapter tests that built `altitude = 41.5` now build 63.1/41.5 (`CoreLocationWrapperTest.kt:50`,
`IosLocationTrackerTest.kt:64`); the two invalid-accuracy tests (`:66`, `:131`) still pass `altitude = 12.0` with no
ellipsoidal value and assert `null`, which is right. No other iOS test passes a valid vertical accuracy through a plain
`CLLocation` (grep of `location(` with `verticalAccuracy`/`altitude`), so none silently reads 0.0 now. **Nothing still reads
`altitude` for storage.**

## 3. Tests and runs

- `EllipsoidHeightTest` (read): test 1 asserts the reading, the tracker's update and `toTrackPoint().altitude` each equal
  98.4 while `altitude` is 120.0. Test 2 asserts null for vertical accuracy 0 and -1, including with `ellipsoidal = 0.0`
  and via the tracker. Test 3, see N2. Test 4 prints, does not assert.
- **The `EllipsoidLocation` double is sound on Kotlin/Native, shown not argued:** `override fun ellipsoidalAltitude()` on a
  `CLLocation` subclass built with the designated initializer. Evidence: the build compiles; in T the adapter read 120.0
  (`altitude`) where the test expected the override's 98.4; in C the same test passes, so the adapter's read of the property
  reaches the override through the ObjC getter. Both directions are in the logs below.
- **T red, run 47736028683** (job app-framework, commit c90a3f3): `113 tests completed, 4 failed`; failures: "the reading.
  Expected 98.4, actual 120.0"; "the shown height. Expected 120.0 ... actual 141.6"; two "Expected 41.5, actual 63.1". Other
  jobs success. The four test names are as the report says (I read the failure messages and test names in the run's job log,
  not the whole list of 113).
- **Plant, run 47744183419** (bf4ebf1, branch `app-ellipsoid-height-plant`): `138 tests completed, 4 failed`, the same four
  messages; app-framework failure, other jobs success. Red for the predicted reason, on the merged tree.
- **C, run 47744132772** (da78c36): all five app jobs success. **Merge runs 47744170112 (app), 47744170186 (shared),
  47744170238 (brouter)**: success on 7fdf570 (conclusion and head SHA read via `gh run view`; I did not re-read the
  ran-classes count lines of the merge run, the report says 26 classes, 138 tests: unverified by me).
- Simulator facts, read from the logs: `ELLIPSOID initializer-built: verticalAccuracy=3.0 altitude=120.0
  ellipsoidalAltitude=0.0` and the same at -1.0; the route's `G: heights 0.0 0.0 -1.0` on every line (T run, job app-bundle).
  The report's section 6 matches.

## 4. The coder's decisions

- **GPX `<ele>` framed through the shared converter:** reasonable, the dispatch asked for a test with no iOS GPX writer to
  call, and `gpxHeightsAboveSeaLevel` is in Forager's `app/`, not `shared/` (read, `GpxSeaLevel.kt`). The coder said so in
  the report. But see N2: the assertion is weaker than its label.
- **No migration:** accepted. The owner has no iPhone and every iOS database so far is a thrown-away CI simulator database
  whose fixes carry no valid height (read in the report; the CI route above agrees). Inferred, not checkable from the repo.
- **The flagged risk (an app-built `CLLocation` reads `ellipsoidalAltitude` 0.0 with a valid vertical accuracy):** confirmed
  real by the simulator output above, matching Apple's initializers not taking it. **Rating: low today** (no `CLLocation(`
  in `iosMain`, so no path), **medium if it ever happens** (a silent 0.0 height stored with a valid-looking accuracy, which
  the 21 m geoid conversion then shifts and the barometer then anchors on). A value-based guard (for example null when
  `ellipsoidalAltitude == 0.0` and `altitude != 0.0`) is not recommended: it rejects only a hypothetical, and 0.0 is a legal
  height. A structural guard is better, see S2.

## 5. The `G: heights` line (read)

`tools/g-location-check.py:149-150` collects `(kind, line)` pairs of kind `heights` from `other` and prints them. The gating
logic is the loop at `:138-140` (fails only for `denied`, `failed`, `malformed`, `tracker denied`, `tracker completed`) and
the fix/update checks; `heights` is none of those. `parse` already puts any `G: ` line into `other`, so the new line cannot
raise a failure or alter counts, and `check_denied`/`check_cancel` only look at specific kinds or line prefixes (the cancel
check's fix counting is by `FIX` tab prefix, unaffected). **It does not change what the G gate asserts.** The emitting side
(`LocationRun.kt`, every 15 s after `alive`) adds a third `CLLocationManager()` held by the route's loop for the process's
life; it is never started and has no delegate, and the three G jobs are green. Two small points: the helper has no
`--self-test` case (N3), and `latest.location` on a never-started manager is Core Location's cached fix, so the line says
what the system last knew, not what the wrapper's manager delivered (the label in the KDoc, "the process's latest fix", is fair).

## Findings

**Blocking:** none.

**Should-fix**

- **S1. The "GPX `<ele>`" assertion is not a GPX test and the shown-height assertions are largely tautological**
  (`EllipsoidHeightTest.kt` `assertSameAsAndroid`). The converter is a lambda with a fixed offset (21.6) chosen so that
  98.4 + 21.6 = 120.0, and "Android's" values are computed by the same lambda from the same constant. The `<ele>` assertion
  compares `seaLevel.meters` with `androidSeaLevel` (the same expression on the same input), and the `LiveHeight` assertion
  compares two runs of the same code. What the test really pins is "the stored height is the ellipsoidal one", which test 1
  already pins. It is not wrong and it did go red in T (141.6), but its name and the report promise more than it shows.
  Fix: rename and re-describe it as "a stored iPhone height converted once equals Core Location's sea-level height for a
  known offset", drop the duplicate `android` `LiveHeight` leg or give it a differing raw input, and keep a visible
  follow-up for when an iOS GPX writer exists (call the real `gpxHeightsAboveSeaLevel` equivalent).
- **S2. No guard against the 0.0 trap for a future app-built `CLLocation`.** Add a cheap structural check: an app.yml
  step or a unit test that fails if `iosMain` contains `CLLocation(` (the initializer) outside the wrapper's allowed files,
  with a comment pointing to the report's last paragraph; or document the rule in `CoreLocationReading.kt` beside the KDoc
  (it is in the report only). A planted control for it is one line.

**Notes**

- **N1.** Stale line numbers: the report and the KDoc-adjacent text cite `CoreLocationReading.kt:88` for the changed line;
  at head it is `:95` (the merge moved it). The plant description says "line 88". Cosmetic.
- **N2.** The printing test `printsWhatTheSimulatorsOwnCLLocationReports` asserts nothing, by design; its output is in the
  logs. Fine, but a future reader may count it among the gating tests.
- **N3.** `g-location-check.py --self-test` has no case for a `G: heights` line (positive or negative), so the new printing
  code path is exercised only by the real route. Non-gating, so low value.
- **N4.** The CI-simulator can never show a valid ellipsoidal altitude (`0.0 0.0 -1.0` on every line): the real
  `CLLocation` value, its offset from `altitude` and its validity on a phone are unshown. The report says so; see the owner's items.
- **N5.** The step "Recorded, not gating - ellipsoidalAltitude" greps the test result XML for `ELLIPSOID`; if the test
  is renamed the step prints "no ELLIPSOID line" and stays green. Acceptable for a recorded step.

## For the owner

1. Nothing to decide for this merge. The planner's ruling (-337) applied the owner's earlier choice (Forager -1792, "Keep raw,
   show sea level (Recommended)") to the iPhone; no new product choice is needed.
2. When an iPhone is available: one walk with the recording on, to see `G: heights` give a valid `ellipsoidalAltitude`
   (expected about 21 m below `altitude` in western Oregon) and the stored value match. Until then the iPhone height path is
   verified only up to the adapter.
