# Review: `app-shared-leaves` (app 7dcbc9e to 259b31e), step 1's leaves on iOS

Independent review, from git, the code and CI logs read with `gh api`; not from the builder's report. Android read at
Forager `3ee68aaa5`. Branch fetched; `git merge-tree origin/app HEAD` merges clean, and `origin/app` is an ancestor of the branch
(nothing on `app` since 7dcbc9e).

## Verdict

No blocking finding. Fit to merge into `app`. Two should-fix items and several notes, none changing the verdict.

## Blocking

None.

## Should-fix

1. **The comparison's "largest difference" line leaves out bearings and rings.** `tools/leaves-compare.py` `compare()` tracks
   `worst_m` over `m_` fields and `worst_d` over `d_` fields only (tools/leaves-compare.py:109, :123-125). `b_` (bearings) and `dl_`
   (ring lists) are compared against 1e-9 degree but their observed slack is never printed. C's line (ios job 144585235017,
   "rows: 3403; fields with different bits: 103; largest metres difference 1.1641532182693481e-10 m; largest degrees difference
   0.0 degree") therefore says nothing about how close the bearings and rings came to the tolerance, which is where
   `atan2`/`sin`/`cos` last-place differences land (the 103 differing fields are in `m_`, `b_` and `dl_`, counted at
   `different_bits`). Not a gating defect (they passed), but the tolerance's justification for bearings and rings rests on an
   unprinted number. Add them to the maxima.
2. **Metres tolerance sits about 4 orders above what was seen.** Observed worst 1.16e-10 m against 1e-6 m. The audit's section 3
   justifies 1e-6 m from the arithmetic and the owner's ruling (RECORD -246) carries it, so I do not call it wrong, but a
   regression of up to 1e-6 m in `metersBetween` on one platform would pass. The controls prove 2e-6 is refused and nothing
   closer. If the owner wants it tighter, 1e-8 m is still 100 times the observation. Raise with the planner; no change needed to merge.

## Notes

- **Copies are faithful.** I diffed each of the eight copies against Android at 3ee68aaa5 (`git show 3ee68aaa5:app/src/test/java/.../X.kt`).
  The only differences are: imports to `kotlin.test`; `assertTrue`/`assertEquals` message moved to the last argument (value
  arguments unchanged: e.g. `LiveHeightTest` `assertEquals(72.0, shown.last(), 3.0, msg)` keeps 3.0); `assertThrows(...class.java)` to
  `assertFailsWith<...>`; commas removed from backticked names (22 renamed, counted in the map diff: 22 rows differ, every one
  differing only by commas, none by anything else); `Random`/`PriorityQueue`/`System.nanoTime`/`Math.toRadians`/`"%.1f".format` to the stand-ins in
  `TrackSelfJoinTest` only. No tolerance, bound, fixture or expected value changed. @Test counts match per class: Region 3, Alert 6,
  GeoDistance 27, LocationSampler 6, NetworkProviderFix 9, MovingPace 11, LiveHeight 10, TrackSelfJoin 13 = 85 (map: 85 new rows).
  `TrackSelfJoinTieOrderTest` (JVM-only) differs from Android only in imports and argument order.
- **JdkRandom is JDK 21's generator.** Seeding `(seed xor 0x5DEECE66D) and (2^48-1)`; `next(bits)` = LCG then `seed ushr (48-bits)` to Int
  (sign taken as Java does); `nextDouble` = `((next(26) shl 27) + next(27)) * 2^-53`; `nextGaussian` = polar method with the cached
  second value and `sqrt(-2*log(s)/s)`. The tests use only `nextDouble` and `nextGaussian` (`TrackSelfJoinTest.kt:525-527`), so `nextInt`'s
  bound logic is not needed and not ported. `JvmTestStandInsJvmTest` compares 6 seeds x 5,000 draws, mixed, by raw bits, and ran on
  both JVM jobs (lin.log:5143-5144; ios job `JVM-only` step "all 2 classes ran"). Caveat, stated by the builder: on iOS `strictLog` is
  `ln` (Apple libm), so the simulator's walks can differ from the JVM's in the last place; TrackSelfJoinTest passes on it (13/13), and
  its only random-walk assertions are grid-against-naive equalities inside one platform. `jdkToRadians` is the JDK 21 form
  (`degrees * 0.017453292519943295`); an older JDK computes `degrees / 180.0 * PI`, so Android's JDK is the one to name if its
  toolchain is below 19. Immaterial at the tolerances used.
- **ReferenceMinHeap is enough.** It stands in for `PriorityQueue<Pair<Double,Int>>(compareBy { it.first })` in the naive Dijkstra
  (`TrackSelfJoinTest.kt:595-607`) which returns only `distance[0]` and `joins`. The shortest distance does not depend on the order
  ties are polled; `joins` is computed before the queue. Correct sift-up/down.
- **Tie order on iOS.** The dispatch asked what replaces `PriorityQueue` on Kotlin/Native. The answer taken: the tie-order test
  stays JVM-only, and `LeavesComparisonTest` runs the same 3,000 lattice walks (same `kotlin.random.Random(seed)`, same step 0.00005,
  same generator code as the tie-order test, checked by reading both) on both targets, with routes, `joinsOnRoute` and joins compared
  exactly. So iOS route = JVM moved route (compared) = JDK queue route (tie-order test). 3,403 rows = 6x5x13 + 13 + 3,000 matches
  `EXPECTED_LINES` in the Kotlin and `EXPECTED_ROWS` in the script; both are pinned and the shrunk-list control refuses 3,402.
- **The comparison can fail.** Controls in C's log (ios job 144585235017, lines 9677-9685): metres +2e-6 refused; degrees +2e-9 refused;
  bearing 2e-9 across 0/360 refused; 5e-10 across 0/360 accepted; two route entries swapped refused; `joinsOnRoute` +1 refused; self
  comparison passes; shrunk list refused on the count. Each negative control demands exactly one FAIL line holding the field name.
  Decisions and routes (`i_`, `r_`) are string-equal. There is no control for a missing field or key set mismatch (the code path
  exists, `compare()` "has fields"); low value, noted.
- **The comparison's power against a shared bug is nil, as designed.** On the planted revert both sides carry the same plant, so
  the comparison stays green (run 47199056409); the reds come from the copies. Not a defect, but the comparison is not a second
  copy of Android's assertions.
- **JVM-only gate bites.** `JVM_ONLY_CLASSES` (TrackSelfJoinTieOrderTest, JvmTestStandInsJvmTest) is checked by `junit-ran.py` on the
  JVM results in both jobs (shared.yml:155-158 and :338-339): the XML must exist with a non-skipped case. A missing or skipped class
  turns it red; failures are caught by Gradle itself. It is not in `SHARED_CLASSES`, so the simulator is not asked for it. On the
  planted revert the tie-order test went red on the JVM ("123 tests completed, 10 failed", `TrackSelfJoinTieOrderTest.kt:47`), which
  shows it does run and does fail.
- **Test map, S5, S6.** `shared/test-map.tsv` +85 rows, 111 mapped tests in total; C's S6 step: "the 111 mapped tests ran and passed on
  the JVM and on the iOS simulator". S5 (`android-test-names.py`) checks the new rows against Forager's file at the moved pin and
  passed. The gate controls (S1, SF2, S5, S6, S7) are unchanged and passed on C (lin.log:6229). On T they were red because the
  test compile failed with the pins unmoved (S7 controls need a clean compile; lin T log 2265, 2294), consistent with the predicted red.
  The tie-order and stand-in classes are not in the map by design (no Android twin on the simulator).
- **No existing gate loosened.** Diff of `.github/workflows/shared.yml`: additions only (class list, `JVM_ONLY_CLASSES`, one path,
  four steps). `app.yml`: one branch added to the push list. `tools/`: one new file; no existing tool touched. `shared/build.gradle.kts`: one
  `implementation(libs.coroutines.core)` in commonMain, as Forager's own file names it at 3ee68aaa5 (Kotlin 2.4.21 both sides).
  The two pins agree (`forager.pin` and `forager-schemas.pin` both 3ee68aaa5; tree c5672c53 read back from disk, ios log line 511).
- **CI.** T 47198239492 red at 7c3eb7c for the stated reason (test compile against the old pin). C: shared 47199052423 green on both
  jobs at 74e47b5; app 47199110260 green (four jobs) at c3bb9f0; brouter 47199052413 green on attempt 2, attempt 1's `ios-memory` was
  cancelled with no steps run (runner not acquired, 144585235438) and the other three jobs passed on attempt 1; an infrastructure
  cancel, not a reading of the code. Revert 47199056409 (pins at 5acc819da, which adds only `* 1.001` to the ring radius and
  `joinsOnRoute += 2`): 9 reds on the simulator (GeoDistance ring 1, TrackSelfJoin 8) matching Android's 9 in copied classes, 10 on the JVM.
- **Coverage not claimed.** Only GeoDistance (pairs, bearings, boxes, rings, metres per degree) and `joinedTrackRoute` are compared across
  platforms. LiveHeight, MovingPace, LocationSampler, NetworkProviderFix, AlertAudibility and Region run on the simulator only as
  the copied tests; none compare numbers with the JVM. That matches the dispatch's scope.
- **Later commits.** Heads after 74e47b5 (c3bb9f0, 1b52252, 259b31e) change `app.yml`'s branch list and the report only, so the green
  shared run on 74e47b5 stands for the code; the app run is on c3bb9f0.

## Conflicts with app

None. `app` has no commit the branch lacks (`git log HEAD..origin/app` empty); merge-tree writes a tree without conflict.

## What I did not check

Nothing on a device. I did not rebuild; all behaviour claims are from the CI logs above. The iosArm64 test compile is local to the
builder's own account and not read here.
