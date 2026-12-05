# I on iOS, the shared RecordingSession at Forager `pre-main` 2e4199692 and an iOS holder: pre-build (dispatch `2026-12-05-recording-session-ios.md`)

For Linden Caliper. Record: RECORD -309 (F merged, `app` ab82aa6), -310 (the owner, verbatim: **"I on iOS
(Recommended)"**). Read from the remote: the dispatch on `records-after-236` (04c0ca3), RECORD -308 to -310, and in Forager
at 2e4199692: `shared/.../domain/RecordingSession.kt`, `RecordingLog.kt`, `RecordingFixListener.kt`,
`ElapsedRealtimeClock.kt`, `PressureProvider.kt`, `TrackRecordingService.kt` (`startRecording`, `stopRecording`), the
three session test classes and `RecordingSessionRig.kt`, and its report `docs/audits/2026-12-04-shared-recording-session.md`
(section 14). Branch `app-recording-session` from `origin/app` ab82aa6, in its own worktree. Marked read, run locally
(Linux, not evidence) or inferred.

## 1. The pin

2e4199692 is `pre-main` (read: `git rev-parse origin/pre-main`), "Merge pull request #528 … step 1's I", `shared` tree
**8b3478350b2b3b47051fbdf6ec152c0fa7838d93** (read). Outside `docs/`, against `app`'s pin 2664a2dcb (read, `git diff
--name-status`): four files added to `shared/.../domain` (`RecordingSession`, `RecordingLog`, `RecordingFixListener`,
`ElapsedRealtimeClock`); the service and `RecordingWatches.kt` changed in `:app`; the three session tests and their rig, and
the service's replay and stop-then-start tests and a fixture, added to `:app`'s tests. No test already copied here changed,
and the schemas (c16a3d47), the Android-made fixture (a12bf027) and the replay fixture (412378c1) folders are the same
trees. So `forager.pin` moves its commit and tree (445fcf37 to 8b347835); the other three pin files move their commit only.

## 2. What the iOS holder supplies (`RecordingSession`'s constructor)

| Input | Android (read: `TrackRecordingService.startRecording`) | iOS holder, this piece |
|---|---|---|
| `LocationTracker` | the container's tracker | G's `IosLocationTracker` (Core Location through the shared fix rule), already built and simulator-checked |
| `PressureProvider` | `AndroidPressureProvider`; with no barometer it emits `null` once and completes, the session logs "No barometer on this phone; track … reads its heights from smoothed GPS." and points carry no pressure (read: `PressureProvider.kt`, `RecordingSession.launchBarometer`) | **none in this piece**: a provider that emits `null` once, so the iOS walk takes Android's no-barometer path. `CMAltimeter` is a piece of its own (below) |
| `ElapsedRealtimeClock` | `SystemClock.elapsedRealtimeNanos()`, the sensor's clock | the system uptime in nanoseconds (`NSProcessInfo.systemUptime`), the clock `CMAltimeter`'s `CMLogItem.timestamp` is on (inferred from Apple's documentation, to be checked when the barometer comes); with no barometer it only stamps nothing |
| `RecordTrackPointsUseCase` | the container's, over `RoomTrackRepository` | the same shared use case over H's `ForagerRepositories.tracks` |
| `RecordingFixListener` | the service's `RecordingWatches` (seven calls onto the watches) | a listener that does nothing and answers `false` (the interface's own advice for a holder without the watches); the watches are wired by J and K |
| `RecordingLog` | the service's tag | a `println` log with the holder's name, as G's adapter logs |
| `evaluateSundownNow`, `evaluateBackByNow` | the service's ticks | nothing (the listener never asks) |
| `onPermissionDenied` | report the halt, `stopRecording()` | the holder stops the recording (ends the track) and records the halt for the screen to read |

**Why no barometer yet (mine, not the owner's):** the simulator has no barometer (inferred), so nothing about `CMAltimeter`
can be shown here: not its pressure's units (kPa), not its timestamps' clock, not their pairing with the clock above, which
`ElapsedRealtimeClock`'s KDoc says must be one clock or every pressure is dropped as stale. Building it unseen would ship an
untested height rule; Android's no-barometer path is tested and shared. It is put to the planner as a later piece.

## 3. Scope, cancellation, termination and background

- **Scope:** the holder owns one `CoroutineScope(SupervisorJob() + Dispatchers.Default)`, as the service does; each recording
  is one job in it with a session of its own, launching the barometer, fixes and timer in the service's order. **Stop:**
  cancel the recording's job, then from outside it `flush()` the ending session, then end the track through the shared
  `EndTrackUseCase`, as `stopRecording` does. A start while one runs is refused (one recording at a time, as Android).
- **No service on iOS.** The recording lives as long as the process. With the `location` background mode (in the plist
  since G) and `allowsBackgroundLocationUpdates` on (G's wrapper), Core Location keeps delivering while the app is in the
  background during a recording; the process is not suspended while updates run (Apple, R-1 section 4.1; inferred, not
  shown on a simulator).
- **Termination:** if the system or the user ends the process, up to 19 kept points or 30 s in the buffer are lost and the
  track is left open, as on Android when the service is killed. Reopening an unfinished track is the screen's (J's) and a
  later decision; nothing here handles it.
- No UI: J builds the screen that starts and stops it.

## 4. The tests, and which are red first

- **Copied to commonTest** (JVM and simulator, virtual time, `runTest`): `RecordingSessionBarometerTest` (2),
  `RecordingSessionFixOrderTest` (6), `RecordingSessionFlushTest` (5), and the rig `RecordingSessionRig.kt` byte for byte if it
  compiles unchanged (it uses only shared types and `kotlinx.coroutines.test`). kotlin.test, names with commas renamed, 13
  rows in `test-map.tsv`. `runBlocking` in one fix-order test is in kotlinx.coroutines' JVM and native code, which commonTest
  here (JVM and iOS only) can see (to be confirmed by the compile).
- **The holder's simulator test** (`app/src/iosTest`): a database opened by H's holder at a test path; the holder started with
  an `IosLocationTracker` fed fake Core Location readings; 25 readings sent (the twentieth writes a batch); stopped; the
  track read back from the database: 25 points, in order, ended, none with a pressure; and a denial ends the recording.
- **Red first (T, the pins at 2664a2dcb):** the copies and the holder do not compile (`RecordingSession`, `RecordingLog`,
  `RecordingFixListener`, `ElapsedRealtimeClock` not in the fetched `shared/`): shared's two jobs and app's three Kotlin jobs
  red on `e:` lines. brouter green.
- **The planted control:** Forager's `shared-recording-session-s2-revert` 55cba6ee2 (P3, P4, P5 on the tests' commit
  f7f670fd2, an ancestor of 2e4199692) differs from 2e4199692 under `shared/` and `app/src/test` in `RecordingSession.kt`
  alone (read: `git diff --stat`), its `shared` tree 542cb711. All four pins there, on a throwaway branch from C: predicted
  red in exactly the three copies of Forager's (a), (b) and (c) on the JVM and on the simulator, with Forager's messages
  ("the fix collector ends cancelled", "nothing buffered yet during any of the three", "no second write begun …").

The way back is not run by anything here (the listener does nothing), so its simulator cost does not arise.

## 5. Disclosures (pre-build)

**Confirmed against inferred.** Read: the files and trees above. Inferred: the background behaviour, the barometer's clock,
`runBlocking`'s reach in commonTest. **Could not determine:** anything on an iPhone. **Premises that were wrong:** none
found. **Decided beyond the dispatch's words:** no barometer in this piece; a do-nothing listener; the holder refuses a
second start; the denial ends the recording without a halt channel to a screen that does not exist yet (recorded in the
holder for J).

## 6. Built, and the evidence

### 6.1 Commits

| Commit | What |
|---|---|
| f27d996 | sections 1 to 5, alone |
| a2e3c02 | T: the three session test classes as kotlin.test in commonTest (13 tests, 11 renamed, 13 map rows; `test-map.tsv` 239 names in 29 classes), `RecordingSessionRig.kt` byte for byte (added to the shared-linux byte-for-byte step); `IosRecording.kt` and `IosRecordingInputs.kt` (`NoBarometer`, `systemUptimeClock`, `NoWatches`, `PrintedRecordingLog`) in `app/src/iosMain/.../recording`; `IosRecordingTest` in `app/src/iosTest`; `app-recording-session` in app.yml, `IosRecordingTest` in its simulator gate, RECORDING lines recorded; the three classes in shared.yml's `SHARED_CLASSES`. Pins at 2664a2dcb |
| 5a5e136 | C: `forager.pin` 445fcf37 to 8b347835; `forager-schemas.pin` (c16a3d47), `forager-fixture.pin` (a12bf027), `forager-replay.pin` (412378c1) the commit only; all at 2e4199692 |
| c0b489e, branch `app-recording-session-revert` | planted control, never to merge: the four pins at Forager 55cba6ee2 (`shared` tree 542cb711) |

The copies: the rig compiled unchanged for the JVM and `iosSimulatorArm64`, `runBlocking` included (run locally, then in CI).
The holder (read: the files): one `CoroutineScope(SupervisorJob() + Dispatchers.Default)`; `start` refuses while one runs,
makes the track with `StartTrackUseCase`, builds a `RecordingSession` with G's `IosLocationTracker`, `NoBarometer`, the
uptime clock, `RecordTrackPointsUseCase` over H's `tracks`, `NoWatches`, and launches its three jobs in one job in the
service's order; `stop` cancels and joins that job, then flushes the ending session and ends the track with
`EndTrackUseCase`; the permission's end records the track in `halts` and runs `stop` outside the collector.

### 6.2 Runs and jobs, against section 4

**T, a2e3c02** (predicted red on shared and app, green on brouter):
- shared 47472844269 **failure**: shared-linux 145525271001 8 `e:` lines, shared-ios 145525271271 16, each "Unresolved
  reference" to `RecordingSession`, `RecordingLog`, `RecordingFixListener` (and `ElapsedRealtimeClock`) in the copies.
- app 47472844228 **failure**: app-klibs 145525271148 (15 `e:` lines) and app-framework 145525271154 (30), in
  `IosRecording.kt` and `IosRecordingInputs.kt`; app-bundle 145525271147 the same as Xcode's `error:` lines ("Unresolved
  reference 'ElapsedRealtimeClock'", "'RecordingLog'", "'RecordingSession'", …); png-region success.
- brouter 47472844222: attempt 1, jvm-production 145525271010 failed in `:brouter:msunReference` on "curl: (22) The requested
  URL returned error: 503", an outside download before any test (as in H); rerun once: **success on attempt 2**, all four
  jobs (jvm-production 145542514297).
- **Held**, after one rerun of an outside failure.

**C, 5a5e136** (predicted green on all three):
- shared 47472846847 **success**: shared-linux 145525279522 (JVM 258 tests, 0 failures; `RecordingSessionRig.kt` "Forager's
  at 2e4199692…, byte for byte"); shared-ios 145525279321 (JVM 258 and **simulator 255**, 0 failures; "OK on the iOS
  simulator: all 36 classes ran"; "the 239 mapped tests ran and passed on the JVM and on the iOS simulator"; the
  iosArm64 and iosSimulatorArm64 compiles of the fetched `shared/`, so `RecordingSession` on Kotlin/Native, with 0 `e:` lines).
- app 47472846817 **success**: app-klibs 145525279225, app-framework 145525279167 (the framework linked with the holder;
  "OK on the iOS simulator: all 4 classes ran", 35 tests; `IosRecordingTest` 2 of 2), app-bundle 145525279141, png-region.
- brouter 47472846813 **success**, attempt 1, all four jobs.
- **Held**, counts as predicted.

**The holder on the simulator (simulator-checked)**, from app-framework 145525279167:
- "RECORDING iosSimulatorArm64 batches: stored before the stop=20, after=25, ended=true, with pressure=0, infos=[No barometer
  on this phone; track 'track-1' reads its heights from smoothed GPS.]": 25 fake readings through `IosLocationTracker` and
  the shared session into H's database, the batch of twenty written at the twentieth, the five by the stop's flush, all 25
  in order, the track ended, no pressure on any point, the no-barometer line once; a second start while recording refused.
- "RECORDING iosSimulatorArm64 denied: stored=3, ended=true, halts=[track-1]": a denial after three readings stops the
  recording, flushes the three and ends the track.

**Planted, c0b489e** (predicted: the three copies of Forager's (a), (b), (c) red on both platforms, nothing else):
- shared 47472944699 **failure**. shared-linux 145525603269: "258 tests completed, 3 failed", exactly
  `RecordingSessionFixOrderTest` "a cancellation thrown by a watch is not swallowed by the guard the collector ends and
  nothing is logged", "a kept point reaches the three watches before it is in the buffer" and `RecordingSessionFlushTest`
  "a stop during a batch write in flight cancels that write and the stop's flush does not write the batch again".
  shared-ios 145525603462: the same three on the JVM ("258 tests completed, 3 failed") and on the simulator ("255 tests
  completed, 3 failed"), with Forager's messages: "the fix collector ends cancelled", "nothing buffered yet during any of the
  three expected … {returnOnKeptPoint=0, …}", "no second write begun: the stop's flush found the buffer empty … [20] …
  [20, 20]".
- **Held, with one red not written in my prediction:** shared-ios's "the mapped tests ran and passed on the JVM and on the
  iOS simulator" gate also failed, because the three failing tests are mapped and that gate requires every mapped test to
  pass. It follows from the plant; the build steps and that gate are the only failed steps. brouter 47472944588 success.
  app.yml does not run on the plant branch.

### 6.3 What the simulator cannot show

Real GPS (the readings here are fakes through G's adapter); background location over a long walk with the screen off, and
whether iOS keeps the process running for it; termination mid-recording (the buffer's up to 19 points lost, the track left
open, section 3); any barometer (none on the simulator, none used here). The way back is not run here (`NoWatches`), so its
simulator cost (about 36 times the JVM's, F's report 8.3) does not arise.

### 6.4 Disclosures

**Confirmed against inferred.** Confirmed from CI logs and XML: every run, job, count and line above. Run locally (Linux,
not evidence): the JVM suite (258), the iOS test compiles of `:shared` and `:app`, the map's name gate, the byte-for-byte
step, and the plant on the JVM (the same three reds) before pushing. Inferred: the background behaviour, the uptime clock as
`CMAltimeter`'s, Room's insert not being cancelled once begun (Forager's [I]).

**Could not determine.** Anything on an iPhone.

**Premises that were wrong.** None in the dispatch. Mine: the plant's S6 gate red (6.2), not predicted.

**Decided beyond the dispatch's words.** No barometer in this piece and the uptime clock; `NoWatches`; the holder refuses a
second start; the permission's end recorded in `halts` (no screen to tell yet); the rig copied byte for byte and gated; the
plant as a pin at Forager's own revert (all three of its plants at once, as Forager's CI ran them).

## 7. The review's S1 to S5 and the barometer line (RECORD -311), written before the change

The review: `docs/audits/2026-12-05-recording-session-ios-review.md` on `review-recording-session-ios` (535c228), nothing
blocking. The owner, RECORD -311, verbatim: **"Fix S1–S5, then merge (Recommended)"**; the barometer **"Before the release
(Recommended)"**, a separate piece, with the false "No barometer on this phone" line fixed now; **"No release until K
(Recommended)"**.

- **S1, `stop()` cancellation-safe:** its body (cancel, join, flush, end) runs as one `async` in the holder's own scope and the
  caller awaits it, so a cancelled caller stops waiting but the stop still completes, as Android's flush and end run in the
  service's scope. Test: a caller coroutine calls `stop()` and is cancelled from inside the end's clock read (the shared
  `EndTrackUseCase` reads the holder's `currentTime` just before it writes the end); the track must still be ended with every
  point written. On the code before this fix the end is cancelled and the track stays open (predicted red there).
- **S2, the denial stops its own track only:** the permission's end calls an internal `haltFor(trackId)`, which, under the
  lock, records the halt and stops only if that track is the one running; otherwise it does nothing. Test: start A, stop A,
  start B, then `haltFor(A)`: B is still recording and not ended, and no halt is recorded.
- **S3, observable state:** `recordingTrackId: StateFlow<String?>` and `halts: StateFlow<List<String>>`, set under the lock;
  the track id is cleared only after the stop has flushed and ended the track, so "not recording" means "ended".
- **S4, the test's races:** (a) the batch test counts the session's clock reads (one per fix it takes in) and stops only
  after all 25; (b) the denial test waits for the track's end in the database, not for the holder's state.
- **S5, a planted control on the holder, run by app.yml:** a throwaway branch `app-recording-session-holder-revert` from the
  fixed head, one commit: `stop()`'s `flush()` deleted, and the branch added to app.yml's list so app.yml runs. Predicted red
  in `IosRecordingTest` only, on the simulator: the batch test "every fix kept, in order" (20 stored, not 25), the denial test
  "the three fixes before the denial are flushed by the stop" (0, not 3), and the cancelled-caller test's point count (0, not
  its 3); the other tests and app.yml's other gates green except the gate that every listed class ran and passed? No: that
  gate (`junit-ran --simulator`) checks only that each class ran, so it stays green; the test step itself is red.
- **The barometer line:** the shared session writes "No barometer on this phone; …" when the provider says none. The holder
  wraps the log it gives the session and rewrites that one line on iOS to "Barometer not read yet on iOS (CMAltimeter is a
  later piece); track '…' reads its heights from smoothed GPS.", true on every iPhone. Nothing in `shared/` changes. The test
  asserts the iOS wording once.

**Prediction:** on the head, app green with `IosRecordingTest` 5 of 5 on the simulator. The change is under `app/src/**` and
`docs/**` only, which shared.yml does not list and brouter.yml ignores, so neither runs on it; their runs at C (5a5e136,
shared 47472846847 and brouter 47472846813, both green) are on the same inputs (to be shown by `git diff --stat 5a5e136` at
the head). The plant red as above.

## 8. S1 to S5 and the barometer line as built, and the runs

**Commits:** bba101f (section 7, alone), 948bdbe (the holder and its test; `git diff --cached --stat`: `IosRecording.kt`,
`IosRecordingInputs.kt`, `IosRecordingTest.kt` only), and on `app-recording-session-holder-revert` cc295ec (the plant, never
to merge: the stop's `flush()` removed and the branch added to app.yml's list).

**Corrections to section 7, as written there:** it says `IosRecordingTest` "5 of 5"; it holds 4 tests (the two before and
the two new), as 948bdbe's message says. Its S5 bullet ends in a half-finished sentence about the class-ran gate; what was
meant is that `junit-ran --simulator` checks only that each class ran, so it stays green and the test step is the red one.
cc295ec's message says brouter runs on the plant: it does not (brouter.yml ignores `app/src/**` and app.yml); shared ran.

**The head 948bdbe:** app 47482766717 **success**, attempt 1 (app-klibs 145557332451, app-framework 145557332389,
app-bundle 145557332132, png-region 145557332430). On the simulator (simulator-checked), app-framework: `IosRecordingTest`
4 of 4, "all 4 classes ran", 37 tests in the app's simulator suite, and:
- "batches: stored before the stop=20, after=25, ended=true, with pressure=0, infos=[Barometer not read yet on iOS
  (CMAltimeter is a later piece); track 'track-1' reads its heights from smoothed GPS.]", after "waited for: all 25 fixes
  taken in and the batch of twenty stored" (S4a; the reworded line, once);
- "denied: stored=3, ended=true, halts=[track-1]", after "waited for: the track is ended" (S4b);
- "cancelled caller: stored=3, ended=true" (S1: the caller was cancelled inside the end's clock read, asserted
  `isCancelled`, and the three points and the end were still written);
- "late halt: recording=track-2, second ended=false, halts=[]" (S2).
shared.yml and brouter.yml did not run on 948bdbe: `git diff --stat 5a5e136 948bdbe` outside `app/src` and `docs` is empty,
so their inputs are C's, whose runs are green (shared 47472846847, brouter 47472846813). So all three workflows are green on
the code at the head.

**The plant cc295ec:** app 47482780361 **failure** in app-framework 145557377756 only (app-klibs, app-bundle, png-region
success): "37 tests completed, 3 failed", exactly the three predicted `IosRecordingTest` cases, each for its predicted reason:
"every fix kept, in order" (the RECORDING line: "after=20"), "the three fixes before the denial are flushed by the stop.
Expected <3>, actual <0>", "the three fixes are flushed though the caller was cancelled. Expected <3>, actual <0>"; the
late-halt test passed. The failed step is the simulator test step alone. shared 47482780385 success. **Held exactly.**

**Not shown:** S1's test on the code before the fix (section 7 predicted it red there, inferred: the end's write would run in
the cancelled caller and throw); the review's N1 (`close()` leaves state set), N3 (Room and a cancelled in-flight batch on iOS),
N4 and N5 beyond the late-halt case, not asked. N2: `recordingTrackId` turning `null` only after the end is stored is the
signal a screen can reload on.
