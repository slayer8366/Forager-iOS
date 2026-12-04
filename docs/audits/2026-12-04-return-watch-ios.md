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
