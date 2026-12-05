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
