# Review of `app-way-back` (app 3c4d7a6 to c3e4b1d): F on iOS, the way back and the replayed walk

Independent review, adversarial, from git, the files and the CI logs (`gh api`), not the builder's report. Dispatch
`2026-12-04-way-back-ios.md` (on `records-after-236`); RECORD -302, -303, -307. Forager read at `2664a2dcb` in
`madrone-forager`. Jobs read: T shared 47445992966 (145435465072, 145435465438); C shared 47446073333 (145435736456,
145435735979), app 47446073295, brouter 47446073308; plant shared 47446090390 (145435791077, 145435791511).

**Verdict: sound; merge after the should-fix text correction (S1) is made or accepted. No blocking finding.**

## What I checked and found to hold

- **Copies.** `WayBackReplayWalk.kt` and `ClimbWalks.kt`: `git show 2664a2dcb:<path> | cmp` against the branch's copies, both
  identical (read, run here). CI holds them equal (shared.yml new step; C log 145435736456 "byte for byte"; the control's
  `sed` plant of `SEED` fails loudly if it cannot plant, and is compared against Forager's file).
- **The ten test classes.** `diff` of each against Forager's at the pin: the only changes are the JUnit4 imports to
  `kotlin.test`, message-first to message-last (same text, same operands, same delta), `Math.toRadians` to the existing
  `jdkToRadians` stand-in (RouteHomeTest, RouteLineTest), `System.nanoTime` and `"%.1f".format` to the existing
  `monotonicNanos` and `formatFixed` (ClimbAllowanceCostTest), and comma/refused-character removal in names. No tolerance,
  expected value, count or `@Test` moved: `@Test` counts equal per class (14, 1, 5, 11, 11, 2, 12, 12, 5, 5). The multi-line
  `assertTrue` in ComputeTrackStatisticsUseCaseTest (lines 134-137) swaps argument order only. The 37 renames: recounted from
  the map (`$2!=$4`): 37, each a comma or similar removal.
- **Comparison.** `WayBackReplayComparisonTest.kt:26-79` calls Forager's own `WayBackReplayWalk.sameWithin` (copied
  byte for byte) on every index of `rows`, after asserting equal header lines (seed, points, both digests, columns) and equal
  row counts. `sameWithin` (generator :322-338) returns a refusal on any column-count mismatch, and walks all 20 columns:
  metres within 1 mm, speed relative, the two times within bounds, everything else (`case`, indices, bands, kind, booleans,
  reasons, route) by string equality. A missing or extra row fails the count; a missing or extra column fails the size
  check; an unparseable cell throws. The printed per-column loop skips rows of the wrong width but `sameWithin` has already
  refused those. Could a row or column pass unchecked: no.
- **Fixture hash.** `forager-replay.pin` sha256 `8fe21782…fe8c` equals the SHA-256 of Forager's blob at 2664a2dcb
  (`git show | sha256sum`, run here); the tree (412378c1) is checked by `fetch-shared.sh`; both logged in C
  ("way-back-replay.tsv is SHA-256 8fe21782…, as forager-replay.pin says", 145435736456 :799). The test reads the fetched
  path (`FORAGER_REPLAY_PATH`), and both test tasks `dependsOn(fetchForagerReplay)`.
- **Generalised control.** The script diff (`tools/shared-fixture-pin-control.sh`): defaults are the old pin and task; the
  planted commit, the wrong-hash construction and both refusal greps are the same text with `$pinname` / `$file` filled in
  (for the fixture: `forager-fixture.pin`, `forager-emulator.db`, the same strings); the only addition is that `file=` must be
  non-empty. The old call in shared.yml is untouched and C prints "OK: forager-fixture.pin's commit check and hash check each
  refuse their plant" (145435736456 :5742) beside the replay pin's (:5803). `registerPinnedFixture` keeps the old messages.
  Not loosened.
- **Other gates.** app.yml: the branch added only. shared.yml: additions only (11 class names in the run list, the two new
  steps, recorded steps). S5 "226 Android names" (148 + 78), S6 "226 mapped tests passed on JVM and simulator" (C logs).
- **Conflicts with app.** `git merge-tree --write-tree origin/app origin/app-way-back` is clean (merge base is app 3c4d7a6,
  app has not moved).
- **The simulator's rows** (C, 145435735979): `REPLAY iosSimulatorArm64 rows=51 identical-to-Android=12 refused=0`, largest
  differences 5.7e-14 m (trackMeters, routeMeters), 0 for the rest; the near-tie rows' route is Android's
  (`60,58,56,54,28,49,48,34,36,42,0`), margin 3.07e-4 m the same on both platforms. The JVM: identical 50, one row within 1e-15.

## Findings

### Blocking

None.

### Should-fix

**S1. The report's counts are off by one: "79 tests, 79 map rows" is 78.** The ten classes hold 78 `@Test` (14+1+5+11+11+2+
12+12+5+5); the map gained 78 rows plus one comment line (79 lines of diff, 229 lines against 150); S5's 226 = 148 + 78. The
79th new test is `WayBackReplayComparisonTest`, which is not mapped (it has no Android twin). The suite totals are right
(JVM 165 + 79 = 244; simulator 162 + 79 = 241). Fix: report lines 72, 75 and 154 should read 78 copied tests and 78 map rows,
plus the comparison test. Nothing in the code is wrong.

### Note

**N1. The plant shows the comparison bites on a row, not on the computed side.** `app-way-back-plant` f7a7250 changes only
`WayBackReplayComparisonTest.kt` (5 lines): the test's own copy of Android's first near-tie row has `,54,28,` rewritten to
`,54,8,` after the file is read. The pinned fixture, its hash and the generator are untouched, so the hash gate stays green
(correct: it is controlled separately). What it proves, run: that a differing exact column in one row is refused by
`sameWithin` on both platforms (145435791077: "1 failed"; 145435791511 JVM and simulator, "rows sameWithin refuses (1): row 50
(near-tie) route …", REPLAY `identical` falls 50 to 49 on the JVM and 12 to 11 on the simulator, only one class red). What it
does not: a numeric column (the 1 mm tolerance), a change in the code under test, or a missing row or column. The dispatch
allowed a planted row, so this meets it. A second plant would make the claim "the comparison guards the moved code" direct: one
numeric column moved by 2 mm (red) and one by 0.5 mm (green) would show the tolerance edge, and a code plant (a pin at a
Forager revert carrying a way-back change, as the dispatch also offered, or the generator's `METERS_TOLERANCE` read against a
perturbed `routeMeters` in the test) would show that real drift reaches red. I would ask for the numeric pair; the code plant
is optional because T already shows the pinned code's absence is red (1,075 `e:` lines, 145435465438), though T's shared-linux
red is the commit-mismatch refusal first, not a comparison failure.

**N2. `wayhome/Ground.kt` is a hand-trimmed copy with no gate on it.** It keeps `BASE`, `perDegree` and `at` as Forager's
lines (`WayHomeFakes.kt:22-26` at the pin: identical), and drops `east`, `north`, the regions and the `java.io.File` parts.
`grep Ground` over the copied tests shows only `ClimbWalks.kt:48` (`Ground.at`) uses it, so what the tests test is unchanged.
But, unlike the generator and `ClimbWalks`, nothing in CI would notice Forager changing `BASE` or `at`: the walks would shift
on both sides of nothing (the tests assert on iOS's own computation, not the fixture). Low risk; a three-line byte check of
those lines against Forager's file would close it.

**N3. The tip c3e4b1d has no run of its own.** It adds only the report; C ran at 444cf74 (all code and pins identical to the
tip: `git diff --stat 444cf74 c3e4b1d` is the report alone). Say "C at 444cf74" in the merge record, not the tip.

**N4. The simulator's 12 of 51 identical rows** (the rest differ in the last bits, at most 5.7e-14 m) is expected (Apple's
`libm`), is far inside 1 mm, and the near-tie margin (0.3 mm) is far above it; the route is compared exactly and agrees. The
tolerance is Forager's, not the builder's. No action.

**N5. T's red is by the pin-commit refusal, as the builder said.** The T failures to read are: shared-linux's build step
stopped at "REFUSED: forager-replay.pin names commit 2664a2dcb…, forager.pin d3149e27e…" (145435465072 :744), so the S7
controls that plant into the build log failed as a consequence (disclosed in report 8.2). The replay pin's own control 2 also
showed FAIL there for the same reason. Both are real consequences of T's design, not gate faults, and C shows both controls OK.

**N6. Plant brouter 47446090464's `ios-memory` was still running when the report was written** (report line 231): not
waited on. Irrelevant to the plant's purpose; mention only so the merge record does not claim it green.

## Not reviewed

The Forager side (its tests and the Android emulator run that wrote the fixture); the simulator beyond what the logs print;
`app.yml`'s other jobs beyond the green runs.
