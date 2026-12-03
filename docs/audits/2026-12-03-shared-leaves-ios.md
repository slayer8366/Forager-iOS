# Step 1's leaves on iOS: pre-build report (dispatch `2026-12-03-shared-leaves-ios.md`, step 1)

Linden Caliper, coder. Dispatch and RECORD -274, -275 read from `origin/records-after-236`. Forager's report
`docs/audits/2026-12-03-shared-leaves.md` read on Forager `shared-leaves`. Forager `pre-main` 3ee68aaa5 read.
Branch `app-shared-leaves` from `origin/app` 7dcbc9e. This report is pushed before any build, source or test change.
Every claim is marked (read), (run) or (inferred). No coordinates are quoted in this report.

**Two questions for the planner come first (section 0); T waits on the first.**

## 0. Questions before T

**Q1. Coordinates in the tests to be copied.**
- **What the rule is.** The rule carried from `2026-12-02-shared-third-piece-build-ios.md` allows coordinates in
  committed code only for "the copied public fixtures" (the owner's exception, RECORD -246: well-known public reference
  places, test code only).
- **What the copyable tests hold (read, Forager 3ee68aaa5).** Fixed coordinates that are not named public places:
  - a round origin used by `LocationSamplerTest`, `MovingPaceTest`, `NetworkProviderFixTest` and `TrackSelfJoinTest`
    (its `LAT0`/`LNG0`);
  - several specific points with five decimals in `GeoDistanceTest`: one used 8 times, three more sharing one longitude,
    and one more.
  - `GeoDistanceTest` also has London and Paris, and zero/one-degree grid points.
- **Why I stop.** I cannot tell whether any of these is one of the owner's places, so under the rule I stop before
  committing copies.
- **Options:**
  - (a) The owner extends the exception to these fixtures as Forager has them.
  - (b) The copies take other values: public places or the grid points already used. This changes pinned expected
    numbers in some cases, so those copies are no longer faithful.
  - (c) Copy only tests with no such coordinates: `RegionTest`, `AlertAudibilityWarningTest`, `LiveHeightTest`.
- **My recommendation: (a)**, because the copies are meant to be exact.

**Q2. The planted revert has no database.**
- **The problem.** Forager's `shared-leaves-revert` e77d2e683 was cut from the move commit 767dd6ee8, before the
  database merge (read: `git merge-base --is-ancestor e77d2e683 3ee68aaa5` is false; its `shared/` holds no `data/local`
  file). Pinned as it is, this repository's `ForagerDatabaseTest` and the app's builder (compiled into `iosTest`) do not
  compile. The whole test compile then fails, and there are no named reds.
- **What else is true (read).** e77d2e683's `domain/` differs from 3ee68aaa5's in the two planted lines only:
  - `git diff 767dd6ee8 3ee68aaa5 -- shared/src/commonMain/.../domain` is empty;
  - the plant is one commit on 767dd6ee8: `GeoDistance.kt:101` `* 1.001`, and `TrackSelfJoin.kt:148`
    `joinsOnRoute += 2`.
  - Its schemas tree is c16a3d47, the same as at the pin.
- **Options:**
  - (a) Forager cuts a revert from 3ee68aaa5 with the same two lines. That is Forager's hand; I write nothing there.
  - (b) Here, the throwaway control branch pins e77d2e683 and also removes the three database test files and `iosTest`'s
    source folder line, so the leaves' copies compile.
- **Recommendation: (a). I can do (b) without waiting.**

## 1. Which Android tests can be copied

**What counts as copyable.** A class qualifies only if every one of its tests calls moved code alone. S5
(`tools/android-test-names.py`) requires every `@Test` of a mapped Android class to be in the map, so a class is copied
whole or not at all. Method: the names each test file uses, intersected with the declarations left in `:app`'s
`domain/` at 3ee68aaa5 (run, a script), then read by hand.

| Android class (Forager 3ee68aaa5) | Tests | Names Kotlin/Native refuses | JVM-only uses |
|---|---|---|---|
| `domain.model.RegionTest` | 3 | 0 | none |
| `domain.AlertAudibilityWarningTest` | 6 | 0 | JUnit `assertNull` |
| `domain.GeoDistanceTest` | 27 | 7 | JUnit `assertThrows` (to `assertFailsWith`) |
| `domain.LocationSamplerTest` | 6 | 0 | JUnit `assertFalse`/`assertTrue` |
| `domain.NetworkProviderFixTest` | 9 | 2 | JUnit asserts |
| `domain.MovingPaceTest` | 11 | 7 | JUnit `assertNull` |
| `domain.LiveHeightTest` | 10 | 3 | none beyond JUnit |
| `domain.TrackSelfJoinTest` | 13 | 3 | `java.util.Random`, `java.util.PriorityQueue`, `System.nanoTime`, `Math.toRadians`, `String.format` |

That is 85 tests, 22 of them renamed. Each name has its refused characters removed and nothing else changed, and each
renamed test gets a row in `shared/test-map.tsv`. Every JUnit message-first assertion is reordered to kotlin.test's form,
with the same tolerance.

**Not copied:**
- `BarometricHeightTest` (14): it calls `:app`'s `trackHeights`, `smoothedGpsHeights` and
  `ComputeTrackStatisticsUseCase`, and S5 rules out copying only part of the class.
- `KeptLiveHeightTest`: it uses `:app`'s `KeptLiveHeight`.
- `RouteHomeTest` and `PathHomeTest`: `routeHome`/`pathHome` are `:app`'s.
- `ApproximateReadingNeverDecidesTest` and `LocationFixToTrackPointTest`: `LocationFix`/`toTrackPoint` are `:app`'s.

**`TrackSelfJoinTest`'s JVM uses, and what replaces each:**
- **`java.util.Random(seed)`**, in `confinedRandomWalk`: `nextDouble`, `nextGaussian`. Replaced by a line-for-line common
  port of the JDK's 48-bit generator, `JdkRandom`, in `commonTest`.
  - A `jvmTest` check runs it against `java.util.Random`: the same `nextDouble` and `nextGaussian` sequences for several
    seeds.
  - `nextGaussian` calls `StrictMath.log` and `StrictMath.sqrt`. The port uses `ln` and `sqrt`. `sqrt` is correctly
    rounded everywhere. `ln` on the simulator may differ from `StrictMath.log` in the last place, so the simulator's
    walk may differ in the last bits (inferred).
  - The one test that uses the walk compares the grid scan with the naive scan on that same walk, joins exactly and
    metres within 1e-6, so a walk differing in its last bits keeps the test's meaning.
- **`PriorityQueue`**, in the naive reference Dijkstra: replaced by a small binary heap. The reference returns only the
  shortest distance and the join count, which do not depend on tie order.
- **`System.nanoTime`**: replaced by `kotlin.time.TimeSource.Monotonic`. The timings are printed, never asserted.
- **`Math.toRadians`**: replaced by the JDK's own expression, `x * 0.017453292519943295` (JDK 21's
  `DEGREES_TO_RADIANS`; inferred from memory of the JDK source, to be checked on the JVM by the copy's own results).
- **`"%.1f".format`**: replaced by a small common formatter, for the printed line only.

**The tie-order test (`TrackSelfJoinTieOrderTest`, 1 test).**
- **What it does.** It compares the moved search with a verbatim copy of the old search on `java.util.PriorityQueue`.
  Common code and Kotlin/Native have no `PriorityQueue`.
- **The JVM half.** Copied as it is into `jvmTest`, where the real JDK `PriorityQueue` is the reference, and gated by a
  JVM step of its own. It gets no map row and is not in `SHARED_CLASSES`: S6 and the simulator gate require a mapped
  test to run on both sides.
- **The simulator half: what replaces the JDK queue.** The cross-platform comparison (section 3) runs the moved
  `joinedTrackRoute` on the same 3,000 seeded lattice walks (`kotlin.random.Random(seed)`, the same sequence on every
  platform). It compares `route`, `joinEdgeCount` and `joinsOnRoute` exactly between the JVM and the simulator.
  - Together: simulator = JVM (comparison) and JVM = JDK `PriorityQueue` (the `jvmTest` copy), so the simulator's tie
    order equals the JDK's on those walks.
  - A port of the JDK heap as a common reference would only compare `QueueEntryHeap` with itself.

## 2. What this repository's `:shared` build needs

- **What compiled (run).** With both pins moved to 3ee68aaa5 locally: `compileKotlinJvm`, `compileKotlinIosArm64`,
  `compileKotlinIosSimulatorArm64` and `:app:compileKotlinIosSimulatorArm64` compiled, and the existing 34 JVM tests
  passed. `kotlinx-coroutines-core` already reached `commonMain` transitively through Room's runtime (`api`).
- **What I will add.** It as a direct `commonMain` dependency at 1.11.0 (Forager's catalog), as Forager's own build file
  now declares it, so the leaves do not depend on Room's dependency list. New catalog entry `coroutines-core`. Nothing
  else changes in the build.
- **Recorded, not gating.** 64 `w:` lines in that local log, all in the fetched code.

## 3. The comparison (the owner's "Tolerance + decisions", RECORD -246)

**What it does.** A `commonTest` class `LeavesComparisonTest` prints `LEAVES|kind|key|field=value…` rows and a
`LEAVES-COUNT` on each target. Doubles are printed as raw bits, as `CrossPlatformComparisonTest` does. A new
`tools/leaves-compare.py` compares the JVM's rows with the simulator's in `shared-ios`. Its `--controls` (a metres value
moved past tolerance, a degrees value moved past tolerance, a route with two entries swapped, a `joinsOnRoute` changed,
one row dropped on both sides with the count to match) must each be refused, and the unplanted file against itself must
pass. The row count is pinned in the script, as SF-5 did.

**The rows:**
- `metersBetween` and `initialBearingDegrees` over a grid of pairs. Points are on whole degrees and fractions of them
  (the comparison writes no place of anyone's, as the CivilTwilight comparison did). Distances are kept under 1,000 km,
  and coincident pairs are left out for the bearing.
- `boundingBox`, `circlePolygonPoints` (32 points) and `metersPerDegree` at a set of latitudes, up to 89.9.
- `joinedTrackRoute` on the 3,000 lattice walks of the tie-order test: `meters`, `joinEdgeCount`, `joinsOnRoute` and
  `route`.

**Tolerances, from the arithmetic:**
- **The inputs are the same.** Both sides get identical doubles. `+ − × ÷` and `sqrt` are correctly rounded on both, so
  they give the same bits. Only `sin`, `cos`, `asin` and `atan2` may differ: the JVM's `Math` intrinsics against Apple's
  libm, each within about 1 ulp of the true value, so at most about 2 ulp apart (inferred from both libraries' stated
  accuracy).
- **`metersBetween`.** `h` is a sum of non-negative products: no cancellation, relative difference ≲ 10 ulp ≈ 2e-15.
  `sqrt` halves it. `asin(x)` for x ≲ 0.08 (distances under 1,000 km) has a relative condition number near 1. So the
  relative difference is ≲ 1e-14, which is under 1e-8 m at 1,000 km.
  - **Proposed: 1e-6 m absolute.** That is 100× margin over the bound.
  - Near-antipodal pairs are excluded: there the derivative of `asin` grows without bound, and 1 ulp in `h` is about
    0.1 m.
- **Degrees** (polygon points, box edges, bearings): `atan2` and `asin` results within a few ulp in radians, about 1e-15
  rad, are scaled by 57.3. **Proposed: 1e-9 degree** (about 0.1 mm on the ground). Bearings are compared on the circle
  (359.999… against 0.000…). Bearings of coincident points are excluded: `atan2(0, 0)` is the conditioning edge.
- **`metersPerDegree`.** One `cos`. **Proposed: 1e-6 m.**
- **`joinedTrackRoute`.** `meters` is a sum of at most 119 legs of `metersBetween`, so its difference is under 119 times a
  leg's. **Proposed: 1e-6 m.**
- **Decisions exactly:** `joinEdgeCount`, `joinsOnRoute` and the whole `route` list.
  - A join is decided by `meters <= epsilon`, and the route by strict `<` on sums. A last-bit difference exactly at a
    threshold would flip one of them, and that is a real platform difference the comparison must report, not absorb.
  - The CivilTwilight comparison found 768 of 768 altitudes bit-identical between the two sides (run 46982823978), so I
    expect the same here (inferred).

## 4. Step 2: T then C

**T.** The copies, `JdkRandom` with its `jvmTest` check, the `jvmTest` tie-order copy, the comparison and its script,
the map rows, `SHARED_CLASSES` and the workflow steps, and the coroutines dependency. Both pins are left at 57e6ae5a8.

**C.** Both pin files at 3ee68aaa50eba24c7935801ee3c526489d2abd43; `forager.pin`'s tree c5672c53d07a6cca44243ecef31b7f20ebc497f7;
the schemas tree c16a3d47, unchanged.

## 5. Predictions (inferred unless marked)

**T: red, in `shared` only** (the app does not read the tests):
- **shared-linux.** The JVM test compile fails with `e:` lines `Unresolved reference` for the moved declarations:
  `GeoDistance`, `LatLng`, `TrackPoint`, `Region`, `joinedTrackRoute`, `LiveHeight`, and the rest. There is no other
  kind of `e:` line.
- **The gate controls.** The S7 controls cannot be planted on a failed compile log: two FAIL lines, as at the database's
  T (5.1 of that report).
- **S5 is red at T.** The map names classes that do not exist at 57e6ae5a8 (`fetch-android-tests.sh`: "the android_class
  … has no file"). That is the pin, not the copies.
- **shared-ios.** The same compile failure on both targets.
- **app.** If it runs at all, it is green: `shared/**` triggers it, and the main code is unchanged.

**C: green on all three workflows:**
- **Tests.** The 85 copies pass on both sides: 34 + 85 + `JdkRandom`'s check on the JVM only (in `jvmTest`) + the
  comparison's 1, and the tie-order copy on the JVM. The new totals are fixed when the files are written.
- **Gates.** S5 and S6 pass with 85 more rows.
- **The comparison.** Every row equal within tolerance and every decision equal; 0 bit-differences expected; each
  control refused.
- **app.** The framework header grows by the moved public types. The one-SQLite gates are unchanged.
- **brouter.** Green.

**Planted revert (either Q2 option), red on the simulator as on Android.** Forager's E2 named 12 reds. **9 are in
classes copied here, and I predict exactly those 9 red on both sides, with Android's messages:**
- `GeoDistanceTest` "every circlePolygonPoints ring point sits the requested radius from the centre": expected 10000.0,
  was about 10010.0.
- `TrackSelfJoinTest`'s 8 cases at Android lines `:60`, `:74`, `:105`, `:130`, `:150`, `:339`, `:359` and `:374`, with the
  doubled `joinsOnRoute`: "expected 1 but was 2", "20 → 40", "272 → 544".

The other 3 (`PathHomeTest` ×2, `TrackRecordingViewModelTest` ×1) are `:app`'s and not copied.

**The comparison stays green on the revert.** Both sides run the same planted build, so their rows still agree with each
other, as the CivilTwilight comparison's did on its revert. The reds come from the copies; the comparison's own power to
fail is shown by its controls.

## 6. Disclosures

**Confirmed against inferred.**
- Read: the files, trees and diffs named above; the eight test files' imports and names (script).
- Run, locally on Linux: the main compiles at 3ee68aaa5, and the existing 34 JVM tests there.
- Inferred: every prediction, the tolerance bounds (from the libraries' stated accuracy, not measured), and that the two
  sides will agree bit for bit.

**Could not determine.** Whether any fixture coordinate is the owner's (Q1). Whether Forager can cut a revert on 3ee68aaa5
(Q2). The exact JDK constant for `Math.toRadians`, until the JVM check runs.

**Premises that were wrong.**
- The dispatch's planted revert e77d2e683 does not hold the database that this repository's pin and tests now need (Q2).
- The dispatch implies the tie-order test copies over. Its JDK half can run only on the JVM, so its simulator half is the
  comparison (section 1).

**Decided beyond the dispatch's words.**
- Copying whole classes only (S5).
- `JdkRandom` with its JVM check.
- The tie-order copy in `jvmTest`, ungated by S6 and with a JVM gate of its own.
- The comparison's rows and the 3,000 walks in it.
- The direct coroutines dependency.

## 7. The planner's answers, and results against sections 4 and 5

**The answers.** Q1: the owner chose "Extend the exception" (RECORD -276), so the fixtures are copied exactly as Forager has
them. Q2: option (a). Forager cut `shared-leaves-revert-pm` 5acc819da from 3ee68aaa5 with the same two lines.
- (read) `git rev-parse 5acc819da:shared` is 9472a2bc0b3d7290e576d6218e87410c6d409ced, and `git diff --stat 3ee68aaa5
  5acc819da` shows only `GeoDistance.kt` and `TrackSelfJoin.kt`, one line each.
- Its schema folder (`app/schemas/...ForagerDatabase`, the path the pin names) is c16a3d47, the same as at 3ee68aaa5. The
  planner's 1d84915c is the whole `app/schemas` tree, and it is the same at both commits too.

**Commits.** On `app-shared-leaves`:
- 3faadf7: the report.
- 7c3eb7c: T.
- 74e47b5: C, both pins at 3ee68aaa5.
- c3bb9f0: `app-shared-leaves` added to app.yml's branch list.

The revert is `app-shared-leaves-revert` 9eb8e67, from 74e47b5, both pins at 5acc819da. It is never merged. Every iOS
result below is simulator-checked.

### 7.1 T (7c3eb7c): red, for the predicted reason, with one prediction wrong

shared run 47198239492.
- **shared-linux 144582290179 failure.** 428 `e:` lines at `:shared:compileTestKotlinJvm`, every one an unresolved moved
  declaration or its knock-on: unresolved `LatLng`, `GeoDistance`, `TrackPoint`, `joinedTrackHome` and the rest;
  "Cannot infer type", argument mismatches, and parameters not found on the unresolved types. The fetch controls, the
  reach gate, S3 and the 24.json step passed. The compile gate and junit-ran (16 of 16 classes and 2 of 2 JVM-only
  classes not run) were red.
- **Wrong: I predicted S5 red at T.** It was **OK**: "the map's 111 Android names in 12 classes are exactly the @Test
  names … at 57e6ae5a8". The Android tests never moved: they are in Forager's `app/src/test` at 57e6ae5a8 too.
- **shared-ios 144582289638 failure:** 811 `e:` lines, at the JVM and simulator test compiles.
- I cancelled T's brouter run 47198239337 as uninformative. The app did not run at T: `app-shared-leaves` was not yet in
  its branch list (c3bb9f0 added it).

### 7.2 C (74e47b5, the app at c3bb9f0): green on all three workflows (brouter: see 7.4)

**`shared` run 47199052423 success.**
- shared-linux 144585235651: 0 `e:` lines; all 16 classes and the 2 JVM-only classes ran; JVM "TOTAL: tests 123, failures
  0"; S5 111 names in 12 classes; every gate control OK; S2's control OK; three `24.json` equal.
- shared-ios 144585235017:
  - Simulator "TOTAL: tests 120, failures 0": the 34 earlier tests, 85 copies and the comparison.
  - JVM 123: the same plus the tie-order copy and the 2 stand-in checks.
  - "OK on the iOS simulator: all 16 classes ran"; S6 "111 mapped tests … JVM: 111 passed; iOS simulator: 111 passed";
    the CivilTwilight comparison OK.
  - **The leaves' comparison: OK.** "rows: 3403; fields with different bits: 103; largest metres difference
    1.1641532182693481e-10 m; largest degrees difference 0.0 degree". Every decision and route equal. Every control
    refused, and the positive controls passed.
  - **Wrong: I predicted 0 bit-differences.** 103 fields differ in the last bits: the largest is 1.2e-10 m, 8,600 times
    inside the 1e-6 m tolerance. The box and polygon degrees were identical. Bearings differ in a few fields: the script
    does not report a largest bearing difference, but every one is within 1e-9 degree, since the step passed.
  - `DB iosSimulatorArm64 fresh … sqlite_version=3.50.1`, as before.

**`app` run 47199110260 (c3bb9f0) success.**
- app-framework 144585452148: `ForagerApp` 326,482,776 bytes (951,936 more than 1d16289's 325,530,840, which `app`
  carries unchanged), `ForagerApp.h` 618,668 bytes. "unresolved outside the named omissions: 0"; "OK: the framework
  carries ForagerDatabase, …, Room, and the bundled SQLite".
- app-bundle 144585452165: "SQLite source ids in the app's code: androidx 3.50.1 2, MapLibre Native's 3.45.3 0";
  "duplicate-symbol lines in the app's link: 0"; A1's colour check, "A2: style loaded", A2-2's pixel check and the rest OK.
- app-klibs and png-region success.

### 7.3 The planted revert (9eb8e67, pins at 5acc819da): red on the simulator as on Android

`shared` run 47199056409. shared-ios 144585249491 and shared-linux 144585249967 both failed. 0 `e:` lines; every class ran.
- **On the simulator: "120 tests completed, 9 failed"**, with Android's messages:
  - `GeoDistanceTest` "every circlePolygonPoints ring point sits the requested radius from the centre": "Expected
    <10000.0> with absolute tolerance <1.0>, actual <10010.000000000877>". This is Android's 10010.000000000877 to the
    last digit.
  - `TrackSelfJoinTest`: "the switchback closes at 10 m and not below …", "the loop reads its full retrace …", "on the
    return leg …", "the patch collapses …", "a patch 100 m from the car …" and "parallel legs join at 9 point 5 m …":
    "Expected <1>, actual <2>". "at 12 m the switchback reads the report's 228 m …": 20 against 40. "the distant
    walker's outbound track …": 272 against 544.
  - These are the 9 of Forager's 12 that are in copied classes, as predicted. The other 3 are `:app`'s.
- **On the JVM, in the same job: the same 9, and `TrackSelfJoinTieOrderTest` red too** ("123 tests completed, 10
  failed"), as Forager inferred and the planner asked to be predicted. The moved search doubles `joinsOnRoute`; the JDK
  copy does not.
- **The leaves' comparison: OK** ("agree within 1e-6 m and 1e-9 degree, every decision and route exactly"), as
  predicted: both sides ran the same planted build. Its controls: OK.
- S6 named each red as "JVM failed, iOS simulator failed; both must have passed".
- I cancelled the revert's brouter run 47199056614: brouter reads neither change. The app does not run on that branch.

### 7.4 brouter on C

brouter run 47199052413 on 74e47b5. Attempt 1: jvm 144585236164, jvm-production 144585236035 and ios-smoke 144585236214
success; ios-memory 144585235438 was cancelled before it started (not acquired). I reran the failed jobs once. Attempt 2:
ios-memory 144617500681 success (the rerun ran all four jobs, all success: ios-smoke 144617502676, jvm 144617503566,
jvm-production 144617561839). So all three workflows are green at C.

### 7.5 Disclosures

**Confirmed against inferred.**
- Confirmed from CI, by the runs and jobs above: T red, with its reason; C green on `shared` and `app`; the revert's named
  reds, matching Android's messages; the comparison and its controls; the sizes.
- Inferred: that the 103 differing fields come from `sin`, `cos`, `asin` and `atan2` differing in the last place between
  the JVM and Apple's libm (not traced field by field).

**Could not determine.** Anything on an iPhone. The `iosArm64` test compile is local only.

**Premises that were wrong.** Two of my predictions: S5 at T, and "0 bit-differences". The comparison's tolerances absorb
the latter, as designed.

**Decided beyond the dispatch's words.**
- The app.yml branch entry.
- Cancelling uninformative brouter runs (T, revert) and a duplicate shared run on c3bb9f0 (47199110064).

## 8. The review, and the owner's "Print all, tighten to 1e-8 m, merge" (RECORD -278)

The independent review (ebd8388, c63676b) found nothing blocking. The owner's choice, verbatim: **"Print all, tighten to
1e-8 m, merge (Recommended)"**. Commit 3513b46. Simulator-checked.

**What changed:**
- `tools/leaves-compare.py` now prints, for every field kind (metres, box degrees, bearings on the circle, ring lists,
  integers, routes): the number of fields, how many differ in bits or text, and the largest difference.
- The distance tolerance is **1e-8 m**, in the script (`METERS_TOLERANCE`), in `LeavesComparisonTest`'s KDoc and in
  shared.yml's comment.
- The metres control is now 2e-8 m. A new positive control, 5e-9 m, must pass.
- Two new controls, per the review's note: a field missing from one side's row, and a key present on one side only. Each
  must be refused.

**Why 1e-8 m holds, from the arithmetic and the observation:**
- The bound of section 3: `metersBetween`'s relative difference between the two libms is ≲ 1e-14.
- The largest distance in the case set is about 780 km ("five north, five east" at "the equator"), so the bound is
  ≲ 7.8e-9 m. The walks are under 1 km, so ≲ 1e-11 m.
- **Observed: at most 1.16e-10 m** (CI below), 86 times inside 1e-8 m.
- So 1e-8 m sits above the arithmetic bound for every case here, and two orders of magnitude above what CI shows. A case
  added later past 1,000 km would need the bound read again.

**CI on 3513b46: green on all three workflows** (brouter run 47219891822 success, all four jobs).
- `shared` run 47219891856: shared-ios 144659032105 and shared-linux 144659032795 success. The comparison printed:
  - metres: 3,236 fields, 11 with different bits, largest difference 1.1641532182693481e-10 m;
  - box degrees: 480 fields, 0 different, largest 0.0;
  - bearings on the circle: 210 fields, 15 different, largest 9.15179043659009e-12 degree;
  - ring lists: 120 fields, 77 different, largest 2.842170943040401e-14 degree;
  - integers: 6,060 fields, 0 different; routes: 3,000 fields, 0 different;
  - "OK: the JVM and the iOS simulator agree within 1e-8 m and 1e-9 degree, every decision and route exactly
    (simulator-checked)".
  - The 11 + 15 + 77 = 103 fields are the 103 of section 7.2, now placed by kind.
- Its controls: "metres moved by 2e-8 m" refused; "a metres value moved by 5e-9 m" passed; "a field missing from one
  side's row" refused; "a key on one side only" refused; and the earlier ones as before. "OK: every control of the
  leaves' comparison behaved".
- `app` run 47219892071: app-framework 144659034067, app-bundle 144659034556, app-klibs 144659034722 and png-region
  144659034704 success.

**Disclosures.**
- Confirmed from CI: the maxima and the controls above.
- Inferred: the bound (section 3). It was not measured on a case past 780 km.
- Could not determine: anything on an iPhone.
- Premises that were wrong: none this round.
- Decided beyond the words: the counts per kind beside the maxima, and the exact-kind counts (integers, routes) in the
  same printout.
