# F on iOS, the way back at Forager `pre-main` 2664a2dcb and the replayed walk compared: pre-build notes (dispatch `2026-12-04-way-back-ios.md`)

For Linden Caliper. Record: RECORD -301 (E merged; `app` at 3c4d7a6 pins Forager d3149e27e), -302 (the owner, verbatim:
**"F on iOS (Recommended)"**), -303 (the intent). Read from the remote: the dispatch on `records-after-236`, `RECORD.md`
-297 to -304, `CLAUDE.md`, the rules dispatches it names (`2026-12-04-repositories-ios-build.md`,
`2026-12-03-shared-database-ios.md`, `2026-12-02-shared-third-piece-build-ios.md`), my report
`docs/audits/2026-12-04-repositories-ios.md` (sections 8.1 and 8.7: how the fixture and `AndroidMadeDatabase.kt` were
pinned and copied), and Forager's `docs/audits/2026-12-04-shared-way-back.md` at 2664a2dcb, sections 1 to 21.

Branch `app-way-back` from `origin/app` 3c4d7a6, in its own worktree (the main checkout is on `app-repositories`). These notes
are committed before anything else is staged. Every claim is marked read, run locally (Linux, not evidence) or inferred.

## 1. The premises, checked

| Dispatch's premise | Checked at Forager 2664a2dcb | |
|---|---|---|
| 2664a2dcb is `pre-main`, Forager RECORD -2284 | `git rev-parse origin/pre-main` = 2664a2dcb8cf…, "Merge pull request #527 from slayer8366/shared-way-back" (read) | holds |
| the generator `app/src/test/java/.../domain/WayBackReplayWalk.kt`, blob 1b0db8eb…, common Kotlin | blob 1b0db8eb5ee7…; imports only `domain.model` types and `kotlin.math` (read); compiles for the JVM and `iosSimulatorArm64` here (run locally) | holds |
| the fixture `.../way-back-replay/way-back-replay.tsv`, blob d5eeefe4…, 51 rows, no positions, a `case` column | blob d5eeefe4fc8b…; 6 `#` lines and 51 rows (counted): `aims-at-end` 2, `walk` 42, `no-barometer` 3, `no-usable-points` 1, `one-usable-point` 1, `near-tie` 2; first column `case`, 20 columns (read) | holds |
| `sameWithin` in the generator's file | `WayBackReplayWalk.sameWithin(expected, actual)`: metres within 1 mm, the speed within one part in a million, `walkingMillis` within `walkingMillisTolerance(speed)`, `climbAllowanceMillis` within 6 ms, all else exactly; returns the first differing column or null (read) | holds |

What moved in Forager between `app`'s pin d3149e27e and 2664a2dcb, outside `docs/` (read, `git diff --name-status -M`): the
seven way-back files renamed into `shared/src/commonMain` (`ClimbAllowance`, `ComputeTrackStatisticsUseCase`, `PathHome`,
`ReturnWalkingTime`, `RouteHome`, `RouteLine`, `TrackHeights`), `app/compose-stability-shared.conf`, and the two replay test
files and the fixture added. No Android test of the seven changed (`git diff --stat` over `app/src/test/.../domain/` shows
only the two replay files).

## 2. The pins, and what moves in each

| Pin file | From (d3149e27e) | To (2664a2dcb) |
|---|---|---|
| `shared/forager.pin` | `shared` tree ff198e3c | tree **445fcf37** (the seven files added; Forager's section 21) |
| `shared/forager-schemas.pin` | schemas tree c16a3d47 | the same tree, commit only |
| `shared/forager-fixture.pin` | fixture folder tree a12bf027, `forager-emulator.db` sha256 f835ed4c…c463 | the same tree and file, commit only |
| `shared/forager-replay.pin` (new) | none | `app/src/test/resources/fixtures/way-back-replay`, tree **412378c1**, `file=way-back-replay.tsv`, `sha256=8fe21782…fe8c` (computed here from blob d5eeefe4) |

## 3. The build

- **The fixture.** `:shared:fetchForagerReplay` does what `:shared:fetchForagerFixture` does, through one Gradle function
  for both (`registerPinnedFixture` in `shared/build.gradle.kts`; the existing task's messages unchanged): the pin must name
  `forager.pin`'s commit, the folder is fetched by `tools/fetch-shared.sh` and refused unless it is the pinned tree, and the
  file is refused unless its SHA-256 is the pin's. The JVM and simulator test tasks depend on it; `generateSchemaPaths`
  writes `FORAGER_REPLAY_PATH` beside the fixture's path. `tools/shared-fixture-pin-control.sh` takes the pin and task as
  optional arguments, so the same two controls (another commit; a wrong SHA-256) run on the replay pin in shared-linux.
- **The generator**, `shared/src/commonTest/.../domain/WayBackReplayWalk.kt`, byte for byte Forager's at the pin. A new
  shared-linux step fetches Forager's file at `forager.pin`'s commit with `tools/fetch-android-tests.sh` and compares it with
  `cmp`, as `AndroidMadeDatabase.kt` is held; its control, the copy with `SEED` moved by one, must differ.
- **`WayBackReplayComparisonTest`** (commonTest, so on the JVM and the simulator): reads Android's file through
  `readTextFile` (a small `expect`/`actual`: `java.io.File` on the JVM, `NSData` on iOS); requires the computed header (seed,
  point count, `walkDigest`, `nearTieDigest`, columns) to equal Android's, the same row count, and every row accepted by
  `sameWithin`. It prints `REPLAY` lines: per column the largest difference (the numeric columns) or how many rows differ
  (the exact ones); each near-tie row's route and `routeMeters` beside Android's; the near-tie's two sides' margin as
  computed on that platform. shared.yml records the lines in both jobs (not gating; the test gates).

## 4. The way back's own tests copied

Scanned at 2664a2dcb for names Kotlin/Native refuses (`, ( ) % & ? # * @ $ | ~ {`) and for JVM-only uses (read):

| Android class | Tests | Renamed | JVM-only, and its stand-in | Tests only moved code |
|---|---|---|---|---|
| `ClimbAllowanceTest` | 5 | 3 | none; its helper `ClimbWalks` uses `wayhome.Ground` | yes, with the helpers below |
| `ClimbAllowanceCostTest` | 1 | 1 | `System.nanoTime` (`monotonicNanos`), `"%.1f".format` (`formatFixed`), the existing stand-ins | yes; measures, asserts no time |
| `ComputeTrackStatisticsUseCaseTest` | 11 | 5 | none | yes |
| `PathHomeTest` | 11 | 5 | none | yes |
| `RouteLineTest` | 5 | 5 | `Math.toRadians` (`jdkToRadians`) | yes |
| `TrackHeightsTest` | 5 | 3 | none | yes |
| `ReturnWalkingTimeTest` | 12 | 3 | none | yes |
| `ReturnWalkingTimeAlongTest` | 2 | 1 | none | yes |
| `RouteHomeTest` | 12 | 9 | `Math.toRadians` (`jdkToRadians`) | yes |
| `BarometricHeightTest` | 14 | 2 | none | yes now: the leaves left it uncopied because it called `:app`'s `trackHeights`, `smoothedGpsHeights` and `ComputeTrackStatisticsUseCase` (their report, section 2), all in `shared/` at the pin |

78 tests (plus the unmapped `WayBackReplayComparisonTest`, the 79th new test), 37 renamed: each name has its refused characters removed and nothing else changed; JUnit 4's message-first
assertions reordered to kotlin.test's message-last form with the same tolerances (by a script that refused any call it
could not decide; one flagged, `assertEquals(30.0, …, ElevationHysteresis.THRESHOLD_METERS)`, is expected-actual-delta and
kept); `Math.toRadians` and the two timing calls replaced as above; every other line as Forager's. 78 rows in
`shared/test-map.tsv`, all ten classes complete. The helpers: `ClimbWalks.kt` copied byte for byte (held by the same CI
step as the generator), and `domain/wayhome/Ground.kt` holding only the lines of Forager's `Ground` it uses (`BASE`,
`perDegree`, `at`), since the rest of `WayHomeFakes.kt` names `:app` types and `java.io.File`.

Not copied: Forager's `WayBackReplayTest` (it reads the fixture through the JVM class loader and writes `app/build/`;
its checks are of Android's file and of `sameWithin` itself, the same code here byte for byte, already run on Android).
`SundownWatch*`, `WayHome*` and other tests that reach the seven through `:app` code.

Run locally (Linux, not evidence), with the pins at 2664a2dcb: `:shared:jvmTest` 244 tests, 0 failures (165 before plus 79);
the replay on the JVM 51 rows, all 51 identical to Android's text, every largest difference 0, the near-tie's route
`60,58,56,54,28,49,48,34,36,42,0` as Android's; `:shared:compileTestKotlinIosSimulatorArm64` compiles; the map's name gate
(226 names in 26 classes at 2664a2dcb) and the new byte-for-byte step and its control OK; both pin controls refuse.

## 5. The planted control

**Not a pin at Forager's revert.** Forager's `shared-way-back-revert` e9e501623 (P1 the hop band's hysteresis, P2 the
lookahead's start; read) is cut from the move 46807420d, before section 20's change: its generator is the old one (blob
941f6ff3, no `case` column, no `nearTieWalk`) and its fixture the old 19-column file (blob 0926f52b). Pinned here, the
comparison test would not compile against it, or every row would be refused on its column count, not on P1 or P2; and the
build refuses a replay pin at another commit than `forager.pin`. No revert exists from 2664a2dcb, and nothing is written to
Forager.

**A planted row here**, on `app-way-back-plant` from C, one commit, never merged: in `WayBackReplayComparisonTest`, Android's
first near-tie row (row 50) taken with one route index changed, `…,54,28,…` to `…,54,8,…`. It stands for the near-tie
resolving another way: `sameWithin` tolerates the two sides' sub-millimetre metres but compares the route exactly.

## 6. Predictions (before T is committed)

**T** (everything above, `forager.pin`, `forager-schemas.pin` and `forager-fixture.pin` still at d3149e27e, `forager-replay.pin`
at 2664a2dcb), predicted red where the change reaches:
- shared, **shared-linux failure**: the build step stops on "REFUSED: forager-replay.pin names commit 2664a2dcb…, forager.pin
  d3149e27e…" or on `e:` lines (unresolved `pathHome`, `routeHome`, `returnWalkingTime`, `WayBackClimb`, … in the copies and
  the generator), whichever Gradle reaches first; the byte-for-byte step FAILED (no `WayBackReplayWalk.kt` at d3149e27e);
  the replay pin's control 2 FAIL (the commit refusal comes first), control 1 OK; S5's name gate OK (the Android test files
  are the same at d3149e27e). **shared-ios failure**: `e:` lines in both test compiles, the new classes not run.
- app: **success** (no `:app` code changes and `:shared`'s main code is unchanged at d3149e27e). brouter: **success**.
- So T is red on shared only; I read "T red on all three workflows" as red where the change can reach, as in H (8.6).

**C** (the three pins moved to 2664a2dcb), predicted green on all three:
- shared-linux: both pin controls OK, the generator and `ClimbWalks` "byte for byte", JVM 244 tests 0 failures, REPLAY jvm
  "identical-to-Android=51", every largest difference 0.
- shared-ios: on the simulator 241 tests (162 plus 79), 0 failures; every class ran on both; the mapped tests (226) passed
  on both. **The simulator's rows:** every row accepted by `sameWithin`; every exact column 0 rows differing; the metres
  columns' largest differences 0 or under 1e-6 m (Apple's `libm` against the JVM's in `GeoDistance` and the barometer's
  `pow`; the leaves' comparison saw metres within 1e-8 m); the near-tie's route on the simulator the same as Android's,
  `60,58,56,54,28,49,48,34,36,42,0`, in both near-tie rows (inferred: the two ways differ by about 0.3 mm on the JVM,
  far above a last bit, and the coincident second pass's equal alternatives are broken by the same heap code).
  `ClimbAllowanceCostTest` prints its two figures on the simulator.
- app and brouter: success. A macOS "not acquired by Runner" or a 429 is rerun once.

**The plant**: shared-linux and shared-ios **failure**, in `WayBackReplayComparisonTest` alone, on the JVM and on the
simulator, with "rows sameWithin refuses (1): [row 50 (near-tie): route: 60,58,56,54,8,49,48,34,36,42,0 and
60,58,56,54,28,49,48,34,36,42,0]" and REPLAY "rows-differing route=1"; every other test, gate and control green.

## 7. Disclosures (pre-build)

**Confirmed against inferred.** Read: the files, blobs and trees named above; the fixture's rows by case. Run locally, not
evidence: the JVM suite and replay, the iOS test compile, the gates of section 4. Inferred: everything about the simulator.

**Could not determine.** The simulator's rows, until CI; whether Kotlin/Native's `Double.toString` prints the REPLAY figures
as the JVM does (display only).

**Premises that were wrong.** None found in the dispatch. Forager's report calls the near-tie margin "about 0.2 mm"; its own
measure on the JVM here is about 0.3 mm (still under the 1 mm tolerance, still above a last bit).

**Decided beyond the dispatch's words.** A fourth pin file for the replay, with the same one-commit rule and a SHA-256 I
computed (Forager publishes the blob id, not a SHA-256); one Gradle function for both fixture fetches; the trimmed `Ground`;
`BarometricHeightTest` and `ClimbAllowanceCostTest` copied; `WayBackReplayTest` not copied; the plant as a planted row
(section 5); the REPLAY lines recorded rather than compared JVM against simulator by a script (each side is compared with
Android's by `sameWithin` in the test itself).

## 8. Built, and the evidence

### 8.1 Commits

| Commit | What |
|---|---|
| 157abfe | sections 1 to 7 of this report, alone (`git diff --cached --stat`: this file only) |
| 86fed21 | T: the generator and `ClimbWalks` copies, the comparison test, `readTextFile`, the ten copied classes (78 tests, 37 renamed, 78 map rows; the comparison test unmapped), `Ground.kt`, `forager-replay.pin`, `registerPinnedFixture` and `:shared:fetchForagerReplay`, the control script's arguments, shared.yml's steps and classes, `app-way-back` in app.yml; the three code pins unmoved |
| 444cf74 | C: `forager.pin` (shared tree ff198e3c to 445fcf37), `forager-schemas.pin` and `forager-fixture.pin` (commit only) at 2664a2dcb |
| f7a7250, branch `app-way-back-plant` | the planted row (section 5), from C, never to merge |

### 8.2 Runs and jobs, against section 6

**T, 86fed21** (predicted red on shared, green elsewhere):
- shared 47445992966 **failure**. shared-linux 145435465072: the build step stopped on "REFUSED: forager-replay.pin names
  commit 2664a2dcb…, forager.pin d3149e27e…; they must be one commit" (no `e:` line: Gradle stopped first, as allowed);
  "FAILED: the android_class com.zynergylabs.forager.app.domain.WayBackReplayWalk has no file …" in the byte-for-byte step;
  the replay pin's control 1 OK and control 2 "FAIL: control 2 was not refused as it must be" (the commit refusal first);
  S5 "the map's 226 Android names in 26 classes are exactly the @Test names … at d3149e27e"; the fixture pin's controls and
  `AndroidMadeDatabase.kt`'s comparison OK. **Not predicted:** the S7 controls in "the controls of the S1, SF2, S5, S6 and S7
  gates" step also failed, "the control could not be planted in …/s7a.log" and s7b: they plant into the build log, which
  held no compile task's header because Gradle stopped before compiling. A consequence of the refusal, not a gate fault.
  shared-ios 145435465438: 1,075 `e:` lines in `:shared:compileTestKotlinJvm` and `:shared:compileTestKotlinIosSimulatorArm64`
  (most: unresolved `HopBand`, `RouteHome`, `pathHome`, `DegradeReason`, `routeHome`, `ReturnWalkingTime`, `trackHeights`),
  the same refusal, no class ran. **Held.**
- app 47445992979 **success** (app-klibs, app-framework, app-bundle, png-region). brouter 47445993007 **success** (jvm,
  jvm-production, ios-smoke, ios-memory). **Held.**

**C, 444cf74** (predicted green on all three):
- shared 47446073333 **success**. shared-linux 145435736456: both pin controls "commit check and hash check each refuse
  their plant" for forager-fixture.pin and forager-replay.pin; `WayBackReplayWalk.kt`, `ClimbWalks.kt` and
  `AndroidMadeDatabase.kt` "Forager's at 2664a2dcb…, byte for byte", and "a generator with its seed moved by one differs";
  the map's 226 names at 2664a2dcb; all 33 classes and the 2 JVM-only ran. shared-ios 145435735979: "way-back-replay.tsv is
  SHA-256 8fe21782… (15570 bytes), as forager-replay.pin says"; JVM 244 tests and simulator 241 tests, 0 failures; "OK on
  the iOS simulator: all 33 classes ran"; "the 226 mapped tests ran and passed on the JVM and on the iOS simulator"; 0 `e:`
  lines with every compile task run; the earlier comparisons and their controls as before. **Held**, counts as predicted.
- app 47446073295 **success** (app-klibs, app-framework, app-bundle, png-region). brouter 47446073308: section 8.5.

**Planted, f7a7250** (predicted: the comparison test alone red on both platforms):
- shared 47446090390 **failure**: in each job only the build step failed. shared-linux 145435791077 "244 tests completed, 1
  failed"; shared-ios 145435791511 "244 tests completed, 1 failed" (JVM) and "241 tests completed, 1 failed" (simulator),
  each `WayBackReplayComparisonTest`, with "rows sameWithin refuses (1): [row 50 (near-tie): route:
  60,58,56,54,8,49,48,34,36,42,0 and 60,58,56,54,28,49,48,34,36,42,0]" (`java.lang.AssertionError` on the JVM,
  `kotlin.AssertionError` on the simulator) and REPLAY "rows-differing route=1", "identical-to-Android=50" on the JVM;
  all 33 classes ran on both, the 226 mapped tests passed on both, every control green. **Held exactly.**
  brouter 47446090464: section 8.5. app.yml does not run on this branch.

### 8.3 The replayed walk on the simulator (simulator-checked) and on the JVM

From the REPLAY lines in shared-ios 145435735979 (C), against Android's 51 rows by `sameWithin`:

| Column | JVM (shared-linux and shared-ios) | iOS simulator |
|---|---|---|
| `trackMeters` | 0 | 5.7e-14 m |
| `hopMeters` | 0 (shared-linux); 8.9e-16 m on shared-ios's arm64 JVM (section 10) | 0 |
| `originLegMeters` | 0 | 0 |
| `climbMeters` | 0 | 3.6e-15 m |
| `descentMeters` | 0 | 7.4e-13 m |
| `routeMeters` | 0 | 5.7e-14 m |
| `lookaheadAlongMeters` | 0 | 3.6e-15 m |
| `walkingMillis`, `climbAllowanceMillis` | 0 | 0 |
| `speedMetersPerSecond` | 0 | 0 |
| `case`, `points`, `route`, `joinsOnRoute`, `hopBand`, `routeKind`, `lookaheadIndex`, `aimsAtRouteEnd`, `routeHopBand`, `degradeReasons` | 0 rows differ | 0 rows differ |

- JVM: all 51 rows identical to Android's text on shared-linux; 50 of 51 on shared-ios's arm64 macOS JVM (corrected in section 10). Simulator: 12 of 51 rows identical as text, 0 refused; the largest metres
  difference is 7.4e-13 m (`descentMeters`, the barometer's `pow` through the heights), about nine orders of magnitude
  inside the 1 mm tolerance. Every index, count, band, kind, boolean and reason equal.
- **The near-tie on the simulator:** both near-tie rows took Android's way home, `60,58,56,54,28,49,48,34,36,42,0`
  ("same-route=true"), with `routeMeters` printed exactly as Android's; the margin between the
  two sides computed on the simulator is the JVM's to the last digit (about 0.3 mm). So the sub-millimetre tie and the
  coincident second pass's equal alternatives resolved as on Android.
- `ClimbAllowanceCostTest`'s figures (measured, not asserted; medians of 9): shared-linux JVM about 9 and 32 ms for 1,135
  and 2,880 points (whole estimate); shared-ios JVM about 21 and 103 ms; **the simulator about 526 ms and 3.7 s**. Not a
  phone's figure (an Apple-silicon runner's simulator, a debug test binary), but a factor of about 36 over the JVM on the
  same machine is worth J's attention before the way back runs every tick on iOS.

### 8.4 Against the predictions

All held, with one unpredicted red at T (the S7 controls, 8.2) that follows from the refusal. Section 6's metres bound
(0 or under 1e-6 m) held with a wide margin; the near-tie's route held.

### 8.5 brouter

T 47445993007 and C 47446073308: **success**, all four jobs (jvm, jvm-production, ios-smoke, ios-memory), attempt 1. The
plant 47446090464: jvm, jvm-production and ios-smoke success; ios-memory 145435791891 still running at 00:44Z, not waited on
(it is not part of the plant's result). No rerun was needed anywhere.

So **T red on shared (where the change reaches), C green on all three workflows** (shared 47446073333, app 47446073295,
brouter 47446073308), the planted row red for the predicted reason on the JVM and on the simulator.

### 8.6 Disclosures

**Confirmed against inferred.** Confirmed from CI logs and XML: every run, job, count, REPLAY line and message above.
Run locally (Linux, not evidence): the JVM suite, the iOS test compile, the controls, the plant before pushing. Inferred:
that the simulator's last-bit differences come from Apple's `libm` (`GeoDistance`'s trigonometry, the barometer's `pow`),
not from the generator, whose walk digests matched (the header check passed); that an iPhone's `libm` matches the
simulator's on Apple silicon.

**What the simulator cannot show.** Anything on an iPhone: its arithmetic, and the way back's cost per tick there (8.3's
simulator figures are a debug binary on a CI runner). The way back has no caller on iOS yet (Forager's report, section 2):
nothing here shows it on a screen; that is J.

**Premises that were wrong.** None in the dispatch. Mine: T's S7 controls (8.2), not predicted. Forager's "about 0.2 mm"
near-tie margin is about 0.3 mm on both platforms here (section 7).

**Decided beyond the dispatch's words.** As section 7; and the plant as a planted row because Forager's revert predates
the replay's final generator and fixture (section 5); the `ClimbAllowanceCostTest` figures reported though not gated.

## 9. The review's S1, N1 and N2 (RECORD -308), written before the change

The review: `docs/audits/2026-12-04-way-back-ios-review.md` (0311b76), nothing blocking. The owner, RECORD -308, verbatim:
**"Fix S1, add N1 and N2, merge (Recommended)"**, relayed by the planner.

- **S1.** The counts at lines 72, 75 and 154 above corrected in place, as the planner asked: the ten classes hold 78 tests
  (14+1+5+11+11+2+12+12+5+5) and the map gained 78 rows; the 79th new test is `WayBackReplayComparisonTest`, unmapped. The
  suite totals (165 plus 79 is 244; 162 plus 79 is 241) were and are right.
- **N1, a committed control test, not a throwaway branch**, so it runs on the JVM and the simulator on every run:
  `WayBackReplayComparisonTest.aMetresCellMovedBy2MmIsRefusedAndBy05MmIsAccepted`. In memory, as the near-tie plant: it
  takes Android's first row whose seven metres cells all hold a measurement (none `-1.0`), and for each metres column moves
  that one cell of Android's row by +2 mm and by +0.5 mm, then compares it with the row computed on the platform by
  `sameWithin`: each +2 mm must be refused naming that column, each +0.5 mm accepted. It prints a REPLAY control line.
- **N2, a shared-linux step:** Forager's `app/src/test/.../domain/wayhome/WayHomeFakes.kt` fetched at `forager.pin`'s commit;
  every import of `Ground.kt` must be a line of it, and `Ground.kt`'s code from its KDoc line through `fun at(…)` must occur in
  it as one contiguous block. The control: the same check on a copy with `BASE` moved (`45.02` to `45.03`) must fail.

**Prediction:** on the head, shared green (JVM 245 tests, simulator 242: one more each, the new control test; it passes on
both, with refusals naming each of the seven metres columns at 2 mm and none at 0.5 mm; the Ground step "OK" and its control
refused), app and brouter green. A runner not acquired or a 429 rerun once.

## 10. S1, N1 and N2 as built, and the runs

**Commits:** 80e370d (S1's three counts corrected; section 9, alone), c1d91d9 (N1's control test and N2's shared-linux step;
`git diff --cached --stat`: `shared.yml` and `WayBackReplayComparisonTest.kt` only), and this section with the 8.3
correction below (docs only, so no workflow runs on it: the code head is c1d91d9).

**Runs on c1d91d9, attempt 1, all success:** shared 47459691520 (shared-linux 145481880101, shared-ios 145481879789), app
47459691442 (app-klibs 145481880143, app-framework 145481879890, app-bundle 145481880028, png-region 145481879589), brouter
47459691519 (jvm 145481880386, jvm-production 145481879906, ios-smoke 145481880090, ios-memory 145481880164).
- **N1** (simulator-checked): "REPLAY iosSimulatorArm64 control row 1: refused at 2 mm trackMeters, hopMeters,
  originLegMeters, climbMeters, descentMeters, routeMeters, lookaheadAlongMeters; accepted at 0.5 mm" the same seven, and
  the same line from the JVM in both jobs. The row is the first `aims-at-end` row, the first with all seven measured.
- **N2:** "Ground.kt: 2 imports and its 6-line block are Forager's lines" and "OK: the control: a Ground with BASE moved
  is refused" (shared-linux 145481880101).
- Counts: JVM 245 tests (shared-linux and shared-ios), simulator 242, 0 failures; all 33 classes ran on both; the 226
  mapped tests passed on both. **Held as predicted in section 9.**

**A correction to 8.3, found reading these logs:** the JVM in shared-ios (arm64 macOS) is not identical to Android's in
every row: "identical-to-Android=50" and `hopMeters` largest difference 8.9e-16 m, at C (145435735979) and again here. I
had filtered that job's JVM lines out when reading 8.3. shared-linux's JVM (x86-64 Linux) is identical in all 51. Both are
far inside 1 mm and every exact column agrees; the table and the JVM line of 8.3 are corrected above.
