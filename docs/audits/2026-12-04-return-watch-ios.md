# E on iOS: `ReturnWatch` at Forager `pre-main` d3149e27e, its tests copied, atomicfu's lock on the simulator: pre-build report

Plumb Ledger, coder. Dispatch `docs/dispatches/2026-12-04-return-watch-ios.md`, RECORD -292 to -294 and `CLAUDE.md` read from
`origin/records-after-236` (e54b741). Forager's report `docs/audits/2026-12-04-shared-return-watch.md` read from its
`shared-return-watch` branch; Forager read at `pre-main` d3149e27e (the merge of PR #526), never written. Branch
`app-return-watch` from `origin/app-repositories` (da9c381), in a separate worktree of this clone. Every claim is marked
(read) with its place, (run) with what was run, or (inferred). "Run locally" means Linux, Gradle as CI, never evidence.

## 1. Base

- `origin/app` is still be71542 (read): H (`app-repositories`) is not merged into `app` yet, so there is nothing to merge
  into this branch now. When H merges, `origin/app` is merged here (the dispatch's order).
- `app-repositories` pins Forager `pre-main` 163efcecd in all three pin files (read: `shared/forager*.pin`).

## 2. The pins at d3149e27e

| Pin file | Path | Tree at 163efcecd | Tree at d3149e27e |
|---|---|---|---|
| `forager.pin` | `shared` | eaed8b35 | **ff198e3c** (`ReturnWatch.kt`, `ReturnTrail.kt` added, `shared/build.gradle.kts` +2) |
| `forager-schemas.pin` | `app/schemas/...ForagerDatabase` | c16a3d47 | c16a3d47, unchanged |
| `forager-fixture.pin` | `app/src/test/resources/fixtures/android-made-database` | a12bf027 | a12bf027, unchanged; `forager-emulator.db` the same file |

(read: `git rev-parse <commit>:<path>` in Forager; `git diff --stat 163efcecd d3149e27e`: 8 files, none under the fixture
or schemas folders, and `AndroidMadeDatabase.kt` unchanged, so the byte-for-byte copy here stays Forager's.) All three move
to d3149e27e together, since the build refuses two commits.

## 3. atomicfu: which version, and the lock on Kotlin/Native

**What this repository pins (read):** `gradle/libs.versions.toml` pins `atomicfu = "0.33.0"`, for `:brouter`
(`brouter/build.gradle.kts:124`). `:shared` declares no atomicfu. Forager's catalog at d3149e27e: `0.28.0`, declared in its
`shared/build.gradle.kts` `commonMain`.

**What resolves today, before any change (run locally, `:shared:dependencies`, `:app:dependencies`):**
- `:shared` `iosSimulatorArm64CompileKlibraries`: atomicfu **0.32.1**, transitively (a `0.28.0` request among them raised).
- `:shared` `jvmRuntimeClasspath`: no atomicfu at all.
- `:app` `iosSimulatorArm64CompileKlibraries` (the framework): **0.33.0** (several `0.28.0` and `0.32.1` requests raised).

So declaring Forager's `0.28.0` in `:shared` would not be what the simulator tests run (0.32.1) or what the app ships
(0.33.0). **Planned:** `:shared` declares `implementation(libs.atomicfu)`, the catalog's one pin, 0.33.0, so `:shared`'s
simulator tests and `:app`'s framework run the same atomicfu. On the JVM that is 0.33.0 where Forager's Android app
runs 0.28.0; on the JVM both are Kotlin's own monitor (below), so the JVM tests here test the same lock bytecode.

**The native lock (read: `atomicfu-iossimulatorarm64-0.33.0-sources.jar`, `0.32.1` and `0.28.0` from Maven Central):**
- `nativeMain/kotlinx/atomicfu/locks/Synchronized.kt`: `SynchronizedObject` is an owner-thread lock. `lock()` takes the
  thread's id (`pthread_self()`, `appleMain/.../ThreadId.kt`, cached thread-locally); if this thread owns it already it
  counts one more entry; otherwise it bumps a waiting count, and when uncontended takes ownership by compare-and-set on an
  atomic owner id; contended, it waits on a pthread mutex and condition variable (`appleMain/.../NativeMutexNode.kt`:
  `PTHREAD_MUTEX_ERRORCHECK`, `pthread_cond_wait`, with QoS donation to the owner) taken from a pool, until the owner's
  `unlock()` clears the owner id and signals. `synchronized(lock) { }` is `lock()`, the block, `unlock()` in `finally`.
- **Re-entrant: yes**, by the entry count (`reEnterCount`), and `ReentrantLock` is a typealias of `SynchronizedObject`.
  Nothing in `ReturnWatch` re-enters its lock (Forager's report, section 4, read), so this does not matter to it today.
- **The same in 0.28.0, 0.32.1 and 0.33.0:** `nativeMain/.../Synchronized.kt` is byte-identical across the three (run:
  `diff`); `NativeMutexNode` differs only in its visibility (`public` in 0.28.0, `internal` after). So the version choice
  above does not change the lock iOS runs.
- **JVM (read: `atomicfu-jvm-0.33.0-sources.jar`):** `typealias SynchronizedObject = Any`, and `synchronized` is
  `kotlin.synchronized`, a JVM monitor, as Forager measured for 0.28.0 (its section 13.6).

## 4. The tests copied

Forager's `ReturnWatch*` tests at d3149e27e (read; scanned for names Kotlin/Native refuses, `, ( ) % & ? # * @ $ | ~ {`, and
JVM-only APIs):

| Android class | Tests | Names with a refused character | JVM-only | Tests only moved code |
|---|---|---|---|---|
| `ReturnWatchTest` | 25 | 13, all a comma | `CyclicBarrier`, `CountDownLatch`, `AtomicReference`, `thread`, `Collections.synchronizedList` | yes |
| `ReturnWatchArrivalTest` | 7 | 6, all a comma | none | yes |
| `ReturnWatchReminderTest` | 3 | 3, all a comma | none | yes |
| `ReturnWatchManyCallersTest` | 2 | 0 | `CyclicBarrier`, `thread`, `Collections.synchronizedList` | yes |
| `ReturnWatchDottedLineTest` | 8 | - | - | **no**: `WayHomeWatch`, `WayHomeLine` and `placeOnWayHome` stay in Forager's `:app` |
| `ReturnWatchWayHomeTest` | 7 | - | - | **no**: `ShownTrail`, `shownTrailOf` stay in `:app` |

The first four are copied to `shared/src/commonTest`, so they run on the JVM and on the iOS simulator: kotlin.test in place
of JUnit 4 (message last), the commas dropped from names and nothing else, the threads as in section 5; every other line
as Forager's. 37 rows in `shared/test-map.tsv` pair them with Forager's names, all four classes complete, as
`tools/android-test-names.py` requires. `kotlin.random.Random(20261003)` in the judge-comparison test is common Kotlin, the
same sequence on both platforms (inferred from it being Kotlin's own generator, not the JDK's).

## 5. Threads on the simulator

Neither `Worker` nor coroutines are needed by the code under test; only the tests need threads. **Used:
`kotlin.native.concurrent.Worker`** on iOS (each a pthread), behind one `expect fun onThreads(count, body)` in
`commonTest/.../ThreadStandIns.kt`, with `kotlin.concurrent.thread` as the JVM `actual`. Common code around it, with no
lock of its own, so the only lock in these tests is `ReturnWatch`'s:
- `runTogether(count, body)`: the `CyclicBarrier`: each thread increments an atomic count (`kotlin.concurrent.atomics`)
  and spins until all have arrived, then runs; whatever any thread throws is collected and returned.
- `ConcurrentList`: `Collections.synchronizedList`'s place for the delivered alerts: copy on write, swapped by
  compare-and-set.
`ReturnWatchTest`'s two thread tests call `runTogether(2)`; `ReturnWatchManyCallersTest`'s own `runTogether(body)` calls
`runTogether(THREADS, body)`. Not `newFixedThreadPoolContext`: a coroutine pool would add a scheduler between the threads
and the barrier.

## 6. Gates

- `shared.yml`: the four classes added to `SHARED_CLASSES` (each must run on the simulator and the JVM); the map's new rows
  under the existing S5 name gate and S6 pairing gate. Nothing else changes there.
- `app.yml`: `app-return-watch` in its branches; a step after the Room step, "ReturnWatch in the framework (E, gating)":
  the framework's header declares `ForagerAppReturnWatch`. The count of atomicfu `SynchronizedObject` symbols is printed,
  not gated, since `kotlinx.coroutines`' native code carries that class anyway (inferred from its use of atomicfu locks;
  the count will show it).

## 7. The plant: Forager's, on a branch from `app`

Forager has a plant: `shared-return-watch-revert` e52506ffc (read), the move 1f25c4c9c plus P1 (the dotted part always on
course) and P2 (the lock removed: `synchronized` replaced by a file-private `block()`). **It cannot be pinned on this
branch:** it was cut before H, so its `shared/` lacks the repositories (`RoomTrackRepository`, `WaypointRepository`,
`RunCatchingCancellable`; read: `git diff --stat d3149e27e e52506ffc -- shared`) and it has no fixture folder; pinned
here, `AndroidMadeDatabaseReadTest` would not compile and the fixture fetch would be refused, so the whole test task would
be red, not the lock tests. Its `shared/` is 30fb22c9a's plus `ReturnWatch`, `ReturnTrail` and the build line (read). So
the planted branch, `app-return-watch-revert`, is cut from `origin/app` be71542 (pinned at 30fb22c9a, before H), and one
commit adds this change's tests, stand-ins, map rows, classes and atomicfu line, with `forager.pin` and
`forager-schemas.pin` at e52506ffc (shared tree e166fbb3; schemas c16a3d47). Never merged. Its `ReturnWatch.kt` differs
from d3149e27e's by the two plants and the comment-only review S1 and S2 (read: `git diff`). P1 touches only the dotted
part, which no copied test reaches (its trail is the default `{ null }`); Forager saw P1 red only in
`ReturnWatchDottedLineTest` (its section 13.3).

**Run locally (JVM, not evidence):** the fetched `ReturnWatch.kt` at d3149e27e edited as P2 (build with the fetch tasks
excluded; the next normal build refused the changed folder and fetched it again, "REFUSED the folder ... tree 10f2ec7b,
pinned ff198e3c"): 3 runs, each "37 tests completed, 3 failed": the two `ReturnWatchManyCallersTest` cases and
`ReturnWatchTest`'s "two threads ... one alert not two". With the lock: 37 of 37 pass, and the whole `:shared:jvmTest`
162 tests, 0 failures. `:shared:compileTestKotlinIosSimulatorArm64` compiles (no link or run on Linux).

## 8. Commits and predictions (written before any of them runs)

**T** (pins unmoved at 163efcecd; no atomicfu line): the four test copies, the stand-ins, the map rows, the workflow lines.
- shared: **red.** shared-linux: S5 FAIL (no `ReturnWatchManyCallersTest.kt` in Forager at 163efcecd; the other three
  files are there with the same names); the build's test compile `e:` "Unresolved reference 'ReturnWatch'" (and
  `ComputeReturnToStartUseCase` resolves, it is already shared). shared-ios: the same `e:` lines in the JVM and simulator
  test compiles; no test runs.
- app: **red in app-framework only**, at the new step: "FAIL: the header declares no ReturnWatch class". app-klibs and
  app-bundle green; the existing gates and app tests as on da9c381.
- brouter: green (nothing it builds changes).

**C** (the three pins at d3149e27e, `implementation(libs.atomicfu)` in `:shared` `commonMain`):
- shared: **green.** All 21 classes ran on the simulator and the JVM; JVM 162 tests (as locally); the mapped 148 tests
  passed on both; fetch "tree ff198e3c"; fixture OK; every existing gate and control green.
- app: **green**, "OK: the framework's header declares ReturnWatch"; the SynchronizedObject count above 0.
- brouter: green.

**Plant** (`app-return-watch-revert`, section 7): shared **red**, both jobs, and only in `ReturnWatchManyCallersTest` and
`ReturnWatchTest`: "eight threads keeping points at once lose none of them" red on the JVM and on the simulator
(certain, by Forager's 20 of 20 and 3 of 3 here); "eight threads feeding the same stray ... exactly one alert" and
"two threads ... one alert not two" likely (3 of 3 locally on the JVM; not certain anywhere). On the simulator a lockless
`ArrayList` written by eight threads may throw (`IndexOutOfBoundsException`, collected, a test failure) or corrupt memory
and kill the test process (then the task fails with no XML for some classes); I cannot tell which before it runs. Every
other class green. app.yml does not run there.

## 9. Disclosures (pre-build)

**Confirmed against inferred.** Read: the dispatch, RECORD -292 to -294, CLAUDE.md, Forager's report; the trees and diffs
in sections 2 and 7; atomicfu's sources as quoted; the six Android test files. Run locally: the resolution in section 3,
the compiles, the JVM tests with and without the lock. Inferred: that `kotlinx.coroutines` carries `SynchronizedObject` in
the framework; that `kotlin.random` gives one sequence on both platforms.

**Could not determine.** How the simulator behaves without the lock (section 8); anything on an iPhone (a real race between
the location callback and the main thread is not shown by eight test threads).

**Premises that were wrong.**
- "This repository's `:shared` build ... pins atomicfu": `:shared` declares none; the pin is `:brouter`'s 0.33.0, and
  `:shared` resolves 0.32.1 on iOS and nothing on the JVM (section 3).
- "H merges first; then merge `origin/app`": H is not merged yet; nothing to merge (section 1).
- "a Forager plant if one exists": it exists but cannot be pinned on this branch (section 7), so it is pinned on a branch
  from `app` instead.

**Decided beyond the dispatch's words.** atomicfu 0.33.0 rather than Forager's 0.28.0 (section 3); the app.yml header gate
(section 6); the plant's branch from `app` (section 7); a spin barrier and a lock-free list in the stand-ins (section 5);
no `RECORD.md` edit, no pull request.

## 10. Evidence, against section 8's predictions

Commits on `app-return-watch`: 06b53e6 (this report), **9ebed18 (T)**, **c0a1690 (C)**. Planted branch
`app-return-watch-revert` **7c91851** (from `app` be71542, pinned at Forager e52506ffc; never to merge). Every iOS result is
simulator-checked. Read from the job logs through the REST API.

### T, 9ebed18 (predicted red where the change reaches)

- **shared 47391499202: failure. Held.** Attempt 1: shared-linux 145245776766 stopped at S5, "FAILED: the android_class
  ...ReturnWatchManyCallersTest has no file at app/src/test/java/... in ... at 163efcecd"; its build step's test compile gave
  `e:` "Unresolved reference 'ReturnWatch'". shared-ios 145245776137 was never acquired by a runner (no runner name, no
  steps, cancelled at the 45-minute limit). Failed jobs rerun once (attempt 2): shared-ios 145272759976 failure, `e:`
  "Unresolved reference 'ReturnWatch'" in all four copied files in the JVM and simulator test compiles, so no test ran
  ("21 of 21 classes did not run"); shared-linux 145272760418 failure as before.
- **app 47391499212: failure. Held.** Attempt 1: app-framework 145245775948 **"FAIL: the header declares no ReturnWatch
  class"**, every other framework gate OK ("the framework carries ForagerDatabase ...") and "OK on the iOS simulator: all 3
  classes ran"; app-klibs, png-region success; app-bundle 145245776485 never acquired (no runner, no steps). Failed jobs
  rerun once (attempt 2): app-bundle 145292825811 **success** (first frame, style loaded, MapLibre and SQLite gates OK);
  app-framework 145292826275 this time never acquired (cancelled, no runner). Not rerun again: the rule is once, and
  attempt 1 already read the red the prediction named.
- **brouter 47391499167: success** (jvm, jvm-production, ios-smoke, ios-memory). Held.

### C, c0a1690 (predicted green)

- **shared 47391591684: success. Held.** shared-linux 145246104881. shared-ios 145246105450: fetch at d3149e27e "tree
  ff198e3c ... read back from disk"; schemas and fixture pins "name one commit", fixture "SHA-256 f835ed4c...c463"; "0 lines
  match '^e: '" with both test compiles run; JVM "TOTAL: tests 162, failures 0"; simulator "TOTAL: tests 159, failures 0 in
  21 files", "OK on the iOS simulator: all 21 classes ran"; the four classes 25, 7, 3 and 2 tests, 0 failures on each
  platform; "OK: the 148 mapped tests ran and passed on the JVM and on the iOS simulator"; each KSP 24.json equals Forager's;
  both comparisons and their controls OK.
- **app 47391591701: success. Held.** app-framework 145246107660: `5814:@interface ForagerAppReturnWatch : ForagerAppBase`,
  `5910:@interface ForagerAppReturnWatchState`, **"OK: the framework's header declares ReturnWatch"**; recorded, not
  gating: 86 nm lines naming `kotlinx.atomicfu.locks.SynchronizedObject`; "OK on the iOS simulator: all 3 classes ran".
  app-klibs, app-bundle, png-region success.
- **brouter 47391592062: success** (all four jobs). Held.

### The plant, 7c91851 (Forager e52506ffc: the lock removed, and more besides, section 12; predicted red only in the lock tests)

shared 47391802866: **failure, both jobs, only in `ReturnWatchManyCallersTest` and `ReturnWatchTest`; every other class
passed.** brouter 47391802799 success. app.yml does not run there.

| Test | shared-linux JVM 145246842870 | shared-ios JVM 145246843568 | **shared-ios simulator 145246843568** |
|---|---|---|---|
| eight threads keeping points at once lose none of them | red | red, "round 0 ... expected:<16000> but was:<11894>" | **red, "a feeder threw: kotlin.ArrayIndexOutOfBoundsException"** |
| eight threads feeding the same stray ... exactly one alert | red | red, "round 0: deliveries expected:<1> but was:<3>" | **red, "round 19: deliveries. Expected <1>, actual <2>"** |
| two threads feeding the same walk away deliver one alert not two | green | red, "round 8 ... but was:<2>" | **red, "round 5: deliveries. Expected <1>, actual <2>"** |
| toggling the return from one thread while another feeds fixes never throws | green | green | **red, "Expected value to be null, but was: <kotlin.ConcurrentModificationException>"** |
| counts | 160 tests, 2 failed | 160 tests, 3 failed | **157 tests, 4 failed; all 20 classes ran** |

**On the simulator the missing lock fails cleanly, not by a crash:** the races surface as Kotlin exceptions caught by the
test's own threads (`ArrayIndexOutOfBoundsException`, `ConcurrentModificationException`) or as double deliveries; the test
process completed, every class wrote its XML, and the pairing gate read them ("JVM failed, iOS simulator failed").
With the lock (C, above) all four passed on the simulator and the JVM. So "red without the lock and green with it on the
simulator" is shown, one CI run each, simulator-checked; the kept-points test is the guaranteed red, as on Forager.

### Predictions scored

T and C: held. Plant: held for the certain red and for "only the lock tests". Missed in my favour of caution: the toggling
test, predicted not to bite (Forager: 0 of 9), was red on the simulator; the two-thread test, "likely", was red in two of
the three test runs. Not predicted: three macOS jobs never acquired a runner (rerun once each; one stayed unacquired).

## 11. Disclosures for section 10

**Confirmed against inferred.** Confirmed from CI logs: every run, job, count and message above. Inferred: that the 86
`SynchronizedObject` symbols include ReturnWatch's uses (the count is not gated, section 6); that one run of each is
representative of the simulator's rate.

**Could not determine.** The simulator's red rate over many runs (one run each here); a real race on an iPhone between the
location callback and the main thread; why the macOS runners were not acquired.

**Premises that were wrong.** Mine: the toggling test does bite on the simulator without the lock (predicted not, from
Forager's JVM runs); the plant's JVM showed the two-thread test green in one job and red in the other.

**Decided beyond the dispatch's words.** Rerunning T's app run once more than its red needed (to finish app-bundle), and
not rerunning the app-framework job that then went unacquired. No merge of `origin/app` (H not merged; the planner will say).

## 12. The review's S1 and S2 (the owner, RECORD -297: "Fix S1 and S2, merge after H (Recommended)")

Review: `docs/audits/2026-12-04-return-watch-ios-review.md` (a6f7465), nothing blocking.

### S2: what the plant changes besides the lock, and why the conclusion stands

Section 10 headed the plant "the lock removed", and section 7 said its `ReturnWatch.kt` differs from d3149e27e's "by the
two plants and the comment-only review S1 and S2". Both understate it. Forager e52506ffc against d3149e27e, `shared/`
(read: `git diff --stat d3149e27e e52506ffc -- shared`, 6 files, 7 insertions, 284 deletions):
- **P2**, the lock removed (`ReturnWatch.kt`: the `synchronized` import replaced by a file-private `block()`);
- **P1**, the dotted part always on course (`ReturnWatch.kt` `dottedPartNow`: `shown.isHeadingBackAlong(here)` replaced by
  `true`);
- comment-only edits in `ReturnWatch.kt` (the `wayHomeTrail` KDoc) and the deletion of `ReturnTrail.kt`'s six-line
  paragraph "Called with the watch's lock held", both from Forager's review of the move, made after the plant was cut;
- **no repositories**: `RoomTrackRepository`, `RoomWaypointRepository`, `RunCatchingCancellable` and `WaypointRepository`
  are absent (the plant was cut before H), so the plant branch is cut from `app` be71542, not from `app-return-watch`, and
  its `shared.yml` and classes are `app`'s (20 classes; no `AndroidMadeDatabaseReadTest`).
So the comparison "red on the plant, green on C" changes the lock, P1, comments and the base at once, not the lock alone.

**Why the conclusion stands** (read, run 47391802866, job 145246843568 and 145246842870): on the plant every class but the
two lock-bearing ones passed on the JVM and the simulator, and within those two only the four thread tests failed; the
other 23 `ReturnWatchTest` cases and every `ReturnWatchArrivalTest` and `ReturnWatchReminderTest` case passed. P1 is never
reached by the copied tests: each builds its watch with the default `wayHomeTrail = { null }`, so `dottedPartNow` returns
at `if (shown == null)` before the planted line (read: `ReturnWatch.kt` at e52506ffc). Comments change no behaviour; the
missing repositories only remove a class the plant branch does not compile. The four failures are each a race only a
missing lock produces: lost kept points (`ArrayIndexOutOfBoundsException`, 11,894 of 16,000), two or three deliveries
where one is decided, and `ConcurrentModificationException` while toggling. So the lock is what turned them red.

### S1: the thread stand-ins end their threads, and the barrier gives up

`ThreadStandIns.ios.kt`: every Worker started is terminated in a `finally`; each job catches what its body throws and
returns it, and `onThreads` rethrows the first only after the terminations. `ThreadStandIns.jvm.kt`: the threads are joined
in a `finally`, and the first thing a body threw is rethrown after the joins, as on iOS. `ThreadStandIns.kt`: `runTogether`'s
barrier reads a monotonic deadline while it spins (`BARRIER_TIMEOUT`, 30 s) and gives up with "runTogether: the barrier
gave up after ... with N of M threads arrived", an `AssertionError` in the failures the tests assert empty. The release is
still the atomic count alone, as before. A new common class, `ThreadStandInsTest` (not mapped; not a Forager copy; in
`SHARED_CLASSES`, so it must run on the simulator):
- "a body that throws is rethrown and leaves no thread running": four threads, one throws; `onThreads` rethrows it, and
  afterwards no thread named `onThreads-` is alive (JVM: `Thread.getAllStackTraces`; iOS: `Worker.activeWorkers`);
- "a barrier waiting for a thread that never arrives fails within its timeout": two threads wait for a third never started,
  timeout 1 s; both give up with the message, in under 10 s, and no thread is left;
- "a barrier every thread reaches releases them all and runs every body": eight threads, all eight bodies run.

**Run locally (JVM, not evidence):** the three pass, the barrier one in 1.003 s; `:shared:jvmTest` 165 tests, 0 failures.
**Control (local, JVM):** the deadline check disabled (`if (false && ...)`) in a scratch edit, restored from a saved copy
and compared byte for byte: the barrier test did not finish in 150 s and was killed, so the check is what ends it. The
"no thread running" check's control is on iOS, where a Worker not terminated stays in `Worker.activeWorkers`; it was not
planted (on the JVM a finished thread ends by itself, so the JVM half cannot tell a missing join). Not run on the
simulator locally (no Mac); CI below.

**Power to catch a missing lock:** the same stand-ins go onto the plant branch, so a run there shows whether the lock tests
still go red with them.

### S1 and S2 in CI, and the merge of `app` (simulator-checked)

- **d5ff906** (S1, S2): app 47416281320 success (all four jobs). brouter 47416281388 success. shared 47416281865: attempt 1
  failed outside this change (shared-linux, Maven Central "Received status code 429" for atomicfu 0.33.0's pom; shared-ios
  never acquired by a runner); failed jobs rerun once, **attempt 2 success** (shared-linux 145388173960, shared-ios
  145388174197).
- **Plant 6860b5a** (the same stand-ins on the plant; power to catch a missing lock): shared 47416256533 **red as before**:
  simulator (145332654851) "160 tests completed, 4 failed", the same four lock tests ("a feeder threw:
  kotlin.ArrayIndexOutOfBoundsException", "round 0" and "round 158 ... actual <2>", the `ConcurrentModificationException`),
  `ThreadStandInsTest` 3 of 3 passed there; JVM 3 failed in both jobs. brouter 47416256485 green at attempt 2 (ios-smoke
  never acquired at attempt 1).
- **Merge 45577b8** (`origin/app` d5ab5a4, H, into this branch; no conflict, git merged it unaided; it brings H's
  `ForagerRepositories` and its test, `DatabaseFileProtection.kt`, `shared/src/iosTest/kotlin/java/io/File.kt`, app.yml's
  lines and H's reports): shared 47427268203 **success**: JVM 165 tests, 0 failures; simulator 162 tests, 0 failures, "all
  22 classes ran", `ThreadStandInsTest` 3 of 3 and the four ReturnWatch classes on both; "the 148 mapped tests ran and passed
  on the JVM and on the iOS simulator". app 47427268315 **success**: "OK: the framework's header declares ReturnWatch";
  `ForagerRepositoriesTest` 9 of 9 on the simulator, 33 tests in 3 classes. brouter 47427268245: **it ran** (the merge
  touches `shared/src/iosTest/kotlin/java/io/File.kt`, which brouter.yml does not ignore); attempt 1 ios-memory never
  acquired, rerun once, **attempt 2 success** (all four jobs).
