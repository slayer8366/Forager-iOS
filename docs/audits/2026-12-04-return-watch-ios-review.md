# Independent review of `app-return-watch` (da9c381 to 2f8962a): ReturnWatch on iOS

Reviewer, not the builder. Read from git (`origin/app-return-watch` 2f8962a, `origin/app-repositories` 18b444e,
`origin/app-return-watch-revert` 7c91851), Forager `d3149e27e` and `e52506ffc` (clone `madrone-forager`), the atomicfu
sources jars from Maven Central (diffed here), and the CI job logs through `gh api`. Marks: (read), (run), (inferred).
Verdict: **no blocking finding.** Two should-fix items, both in test scaffolding, and notes.

## Blocking

None found. The four copies are faithful, the lock tests are red without the lock and green with it on the simulator, the
header gate can fail, and no gate is loosened.

## Should-fix

**S1. `onThreads` on iOS can leak Workers and has no way out of a stuck barrier.**
`shared/src/iosTest/.../ThreadStandIns.ios.kt:13-15`: `futures.forEach { it.result }` runs before
`workers.forEach { it.requestTermination().result }`, with no `try/finally`. A job that throws makes `result` rethrow and
the Workers (pthreads) are never terminated. Today `runTogether` catches `Throwable` inside every body
(`ThreadStandIns.kt:28-33`), so this is not reachable from the four tests; it is reachable from any future caller of
`onThreads`. Separately, `runTogether`'s spin (`ThreadStandIns.kt:24-26`) has no timeout: if one Worker never starts, the
others spin until the job's 45-minute limit (the T run's never-acquired jobs show what that looks like). That is a hang,
not a false pass, so it is a should-fix, not a blocker. Fix: `try { ... } finally { terminate }`, and a deadline in the
spin that records a failure.

**S2. The report's section 7 claim "the lock removed, nothing else" does not hold for the plant branch.**
Branch `app-return-watch-revert` is pinned at Forager `e52506ffc`. `git diff d3149e27e e52506ffc -- shared` (run) shows more
than the lock: **P1** (`ReturnWatch.kt` `dottedPartNow`: `shown.isHeadingBackAlong(here)` replaced by `true`), two
comment-only edits, the deletion of the `ReturnTrail` lock paragraph, and, because the plant was cut before H, the absence of
`RoomTrackRepository`, `RoomWaypointRepository`, `RunCatchingCancellable` and `WaypointRepository` (284 deleted lines). It
is also on a different base (be71542, the pin at 30fb22c9a). The red-with-plant versus green-with-C comparison therefore
changes three things, not one. The conclusion survives, for a reason the report does not give: in the plant run every
non-thread test passed (`shared-ios` JVM and simulator: the red tests are the four lock tests only; 160 tests / 3 failed JVM,
157 / 4 failed simulator, job 145246843568), so P1 is never reached by the copied tests (their `ReturnTrail` is the default
`{ null }`). Recommend the report say that, rather than "nothing else". The report's section 7 does list P1 and P2 and the
base; the wording in the summary lines is what overstates.

## Notes

**N1. Copies are faithful (run: a script over the four pairs).** Forager `d3149e27e` test files against
`shared/src/commonTest/.../`: `@Test` counts 25/7/3/2 on both sides; assertion-line counts 71/35/7/7 on both sides; every
changed assertion line has the same tokens with the message moved last (a sorted-token comparison found no exception);
every changed `fun` line differs only by commas; the 37 `test-map.tsv` rows pair them (`shared/test-map.tsv`, +37). The only
other changes are the imports, the header comment, `delivered` (`ConcurrentList`), and the two thread tests: the one
`runTogether(2)` in `ReturnWatchTest.kt:~443` and the feeder/screen pair at `:~469`, and `ManyCallersTest.kt:52-53`. The
retimed values (300 rounds, 50 fixes, 20 000 toggles, `THREADS`) are unchanged. No assertion is weakened. One difference
worth knowing: the originals kept the first failure (`compareAndSet(null, t)`) and `ManyCallers` collected all; now all
tests report `failures.firstOrNull()`. Same strength.
`ReturnWatchDottedLineTest` (8) and `ReturnWatchWayHomeTest` (7) are not copied; they import `wayhome.*`, which stays in
`:app`, so that is right. The consequence is that `ReturnTrail.isHeadingBackAlong` and the dotted-part branch have no iOS
test at all (see S2: P1 is undetectable here).

**N2. The thread helpers do not hide a race, on the evidence.**
- Barrier (read, `ThreadStandIns.kt:21-27`): each thread `incrementAndFetch`es an atomic count, then spins on `load()` until
  it equals `count`. No thread runs `body` before all have incremented. `kotlin.concurrent.atomics.AtomicInt` is a volatile
  atomic on Kotlin/Native, so the loop is not hoisted. It releases within one poll of the last arrival, as a
  `CyclicBarrier` does, not at one instant; with 8 threads on a 3-4 core runner that is oversubscribed, which is a
  property of the original too.
- Sequential-run test: the plant is the proof. Without the lock, round 0 of the 8-thread kept-points test lost points on
  the simulator (`ArrayIndexOutOfBoundsException`, "a feeder threw", job 145246843568) and on the JVM
  ("expected:<16000> but was:<11894>"). Threads that had run one after another could not do that.
- Workers are terminated on the normal path (`ThreadStandIns.ios.kt:15`); not on a throwing one (S1).
- `ConcurrentList` is lock-free (copy on write, `compareAndSet`), so the only lock in the tests is ReturnWatch's. It is
  O(n) per add (16 000 adds by eight threads): C's JVM time for `ReturnWatchManyCallersTest` is 8.4 s (log line 4932), the
  simulator passes inside the same job; no timeout.
- The two-thread `ReturnWatchTest` is the weak one: red in 2 of 3 plant runs (JVM linux green, JVM ios red, simulator red).
  The 8-thread kept-points test is the guaranteed red, as in Forager. One CI sample each; the rate is unknown.
- Memory model (inferred): `TransferMode.SAFE` with a `Job` holding a lambda that captures test state compiles and runs
  on the new memory manager; C passed 25/7/3/2 on the simulator.

**N3. The plant's evidence, read from the logs.** shared 47391802866: shared-ios 145246843568 simulator "157 tests
completed, 4 failed" (`ManyCallers` both, `ReturnWatchTest` two-threads and toggling; log lines 473-487); JVM "160 tests
completed, 3 failed" (lines 495-504). The toggling test, red on the simulator
(`ConcurrentModificationException`), was predicted not to bite; the report says so. C run 47391591684 (shared-ios
145246105450): 162 JVM tests, 0 failures; simulator `ReturnWatch*` 7, 2, 3, 25, all 0 failures; "OK: all 21 classes ran"
(log 9589); "OK: the 148 mapped tests ran and passed on the JVM and on the iOS simulator" (9835).

**N4. atomicfu 0.33.0 against Forager's 0.28.0: no behavioural difference for `SynchronizedObject` (run: `diff -r` of
the Maven Central `-sources.jar`s for `atomicfu-iossimulatorarm64` and `atomicfu-jvm`, 0.28.0 against 0.33.0).**
- Native: `nativeMain/.../locks/Synchronized.kt` identical. `NativeMutexNode` differs only in visibility (`public` to
  `internal`, in both `nativeMain` and `appleMain`). 0.33.0 adds `SynchronousMutex.kt`, which `SynchronizedObject` does not
  reference (grep: only itself). The other change is `AtomicFU.common.kt`: `@Deprecated` on the atomic array types; no lock.
- JVM: `jvmMain/.../locks/Synchronized.kt` identical (`typealias SynchronizedObject = Any`, `synchronized` is
  `kotlin.synchronized`), so the JVM tests here run the same lock as Forager's Android build at 0.28.0.
- Resolution: the report (section 3) says `:app`'s framework resolves 0.33.0 whatever `:shared` says. I did not rerun
  Gradle; the C app run printed 86 `SynchronizedObject` symbols (job 145246107660), consistent with it. Declaring
  `libs.atomicfu` (`shared/build.gradle.kts`, `implementation` in the common source set, as Forager's `:shared`) is the
  right call over a second pin: the build file would otherwise ask for 0.28.0, which Gradle raises anyway.

**N5. The header gate can fail and is not loosened (`.github/workflows/app.yml`, the new step).** T attempt 1,
app-framework job 145245775948: log line 1540 "FAIL: the header declares no ReturnWatch class". C, job 145246107660:
`5814:@interface ForagerAppReturnWatch : ForagerAppBase`, then "OK: the framework's header declares ReturnWatch". The `\b`
works in the macOS runner's `grep -E` (the C match proves it), and `ForagerAppReturnWatchState` does not satisfy it alone.
What it proves is that the exported class is in the header, not that its lock is linked; the `SynchronizedObject` count
(86) is printed, not gated, and includes kotlinx.coroutines' own. The report says so. The step has `if: ${{ !cancelled() }}`
like its neighbours. The diff of `app.yml` and `shared.yml` against app-repositories is additions only: one branch name,
the new step, four class names; no `||` added to an existing gate, no list shortened, no count changed (read).

**N6. What changes when this merges after app-repositories' privacy fix (18b444e).**
`git merge-tree --write-tree origin/app-repositories origin/app-return-watch` (run): exit 0, no conflicts. The fix touches
`app.yml` (6 lines), `DatabaseFileProtection.kt`, `ForagerRepositories.kt`, `ForagerRepositoriesTest.kt`,
`shared/src/iosTest/kotlin/java/io/File.kt` and a new `docs/audits/...-repositories-ios-review.md`; return-watch touches
none of those but `app.yml` (branches line and a new step, other hunks) and `shared.yml`. The merge result is then:
all three pins at `d3149e27e` (the fix leaves them at 163efcecd; Forager `163efcecd` to `d3149e27e` changed only the two
ReturnWatch files and one build line, per the report's section 2), the 37 map rows, the atomicfu line, the gate. Two things
are **not** shown: no CI has run on the merged tree, and the fix's `File.kt` stand-in and the new thread stand-ins share a
source set (`iosTest`, `commonTest`) with no overlapping file name. Run all three workflows once on the merge before it
goes to `app`. Also: `origin/app` is still be71542; the dispatch's "merge `origin/app` after H" step has not happened
(the report's section 1 says so), and the report's "this branch is cut from da9c381", so the branch carries H as it was
before the fix; the PR/merge order matters, H and its fix first.

**N7. Smaller.** (a) T attempt 1's shared-ios and app-bundle jobs were never acquired by a runner; the report discloses the
reruns. (b) `ThreadStandIns.ios.kt` uses `ObsoleteWorkersApi`; it will warn or break on a later Kotlin. (c) The
`expect fun onThreads` is declared in `commonTest` with actuals in `iosTest` and `jvmTest`; compiled in C, so the
source-set wiring is right. (d) No `RECORD.md` change and no PR, as the report says.

## Evidence index
Runs: T shared 47391499202, app 47391499212 (failure, as predicted); C shared 47391591684, app 47391591701, brouter
47391592062 (success); plant shared 47391802866 (failure, lock tests only). Jobs read: 145245775948, 145246105450,
145246104881, 145246107660, 145246843568. Commits: 06b53e6, 9ebed18, c0a1690, 2f8962a; plant 7c91851.
