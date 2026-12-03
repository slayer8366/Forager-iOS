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
