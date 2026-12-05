# Review: step 1's I on iOS, the shared RecordingSession and its iOS holder (branch `app-recording-session`)

Reviewed: head 81a161a (code head 5a5e136) against `app` ab82aa6, and the plant `app-recording-session-revert` c0b489e. Read: the
dispatch (`records-after-236`), the report on the branch, Forager `pre-main` 2e4199692 (`RecordingSession.kt`,
`PressureProvider.kt`, `AndroidPressureProvider.kt`, `TrackRecordingService.kt` `startRecording`/`stopRecording`/`halt`), its design
and as-built report (section 14) and its review (a9a7d5c05), the three iOS files, `IosLocationTracker.kt`, the diff of the pins,
workflows and `test-map.tsv`, and the CI jobs of runs 47472846847, 47472846817, 47472846813, 47472844269, 47472844228 and
47472944699 (job logs through the API, grepped). **Not run:** Gradle, the simulator, any iPhone. Marked **[unverified]** where a
point rests on reading alone.

**Verdict: no blocking findings.** The shared loop is pinned and tested faithfully, and the holder drives it in Android's order.
The holder has three small defects in its stop and halt paths, and its simulator test has two races that can fail it
(never falsely pass it). Two product choices belong to the owner.

## 1. Pins: held

- All four pin files name 2e4199692f520a23297b46e58b539eb7c0cb7ed5 (`shared/forager.pin`, `forager-schemas.pin`,
  `forager-fixture.pin`, `forager-replay.pin`).
- Trees, checked against Forager's repository at that commit: `shared` 8b3478350b2b3b47051fbdf6ec152c0fa7838d93 (the pin's
  `tree=`); schemas c16a3d47, fixture a12bf027, replay 412378c1, all equal the pins'. Only `forager.pin`'s tree moved, as the report
  says (the three others move their commit only).
- Forager's own diff of `shared/` between the old pin 2664a2dcb and 2e4199692 is the four added files (`RecordingSession`,
  `RecordingLog`, `RecordingFixListener`, `ElapsedRealtimeClock`), matching the report's section 1.
- Nothing else moved: the diff against `app` is the 15 files the report lists. No Gradle, tool or script file changed.
  CI confirms the pins: the shared-linux job's "byte for byte" lines name 2e4199692, and the KSP `24.json` gate is green in
  all three targets.

## 2. Test copies and gates: held

- Diffed against Forager's files at 2e4199692: `RecordingSessionRig.kt` is **identical** (empty diff; and the new gate printed
  "shared/src/commonTest/.../RecordingSessionRig.kt is Forager's at 2e4199692..., byte for byte", job 145525279522). The three
  test classes differ only in the two imports (`org.junit` to `kotlin.test`), the message-first `assertEquals(msg, ...)` to
  message-last, and commas dropped from 11 test names. No assertion, value or order changed. 13 `@Test`s (2+6+5), as Forager's.
- `test-map.tsv`: 13 new rows, 239 rows in 29 classes (226 before). Each row's Android name is Forager's with commas; the iOS
  name is the renamed one; the 11 renamed names match the diff. The map gate reported "the 239 mapped tests ran and passed on
  the JVM and on the iOS simulator" (shared-ios, run 47472846847).
- Workflows: additive only. `app.yml` gains the branch and `IosRecordingTest` in the simulator gate list and a recorded,
  non-gating RECORDING step; `shared.yml` gains three classes in `SHARED_CLASSES` and `RecordingSessionRig` in the byte-for-byte
  loop (and its map line). The only removed lines are the lines rewritten to add these. Nothing loosened; the byte-for-byte
  control (a planted change refused) still covers the loop.

## 3. The iOS holder against Forager's service

### What matches
- **Start order.** The three launches are in the service's order (`IosRecording.kt:100-104`: barometer, fixes, timer), inside one
  job. Android has two service-only warm-up `launch`es and the sundown/back-by timers between them; they are watch features and
  correctly absent.
- **Stop order.** Cancel the job, then flush from outside it, then end the track (`:110-117`). This is stricter than Android,
  which cancels and launches the flush without waiting; here `join()` ensures the collector and timer are gone before `flush()`,
  so the flush cannot race a last fix. Good.
- **A session per recording** (`:80`), so a late flush cannot write under the next track: Forager's accepted per-session buffer.
- **Second start refused** (`:78`), under a mutex. The mutex also makes the denial's stop wait for `start` to finish. The test
  asserts the refusal (`IosRecordingTest.kt:80`).
- **Denial** leaves the collector before stopping: `scope.launch { ... stop() }` (`:93-96`) is a sibling job, not a child of the
  recording job, so `join()` inside `stop` cannot wait on itself. This is the right shape on Kotlin/Native too.
- **Barometer.** `NoBarometer` emits `null` once and completes (`IosRecordingInputs.kt:142-144`): the same path as
  `AndroidPressureProvider` on a phone with no barometer (emits `null`, closes). The session logs the same line once and every
  point is written with no pressure. Equivalent, and the simulator output shows it.
- **K/N threading** is otherwise sound: one `SupervisorJob() + Dispatchers.Default` scope, no frozen-object workarounds needed on
  the new memory model, Room writes through H's repositories.

### Findings
- **S1 (should-fix): `stop()` is not cancellation-safe.** `stop` runs in the caller's coroutine (`:110-117`), where Android's
  flush and end run in the service's own scope. If J calls it from a screen scope that is cancelled (view leaving, scope torn
  down) between `running = null` and `endTrack`, the `join`/`flush`/`endTrack` throw `CancellationException`: the job is
  cancelled, `running` is null, the buffered points are not written (up to 19 points or 30 s) and the track is left open, with
  nothing to retry. Fix: run the body in `withContext(NonCancellable)` or launch it in the holder's scope and await it. Nothing
  tests it. **[unverified]**: no caller exists yet; the risk arrives with J.
- **S2 (should-fix): the denial's stop is not keyed to its recording.** The lambda (`:91-97`) calls `stop()`, which ends
  whatever is `running` when it gets the lock. If the user stopped and started a new recording between the lambda's launch and
  the lock (the window is small, but the mutex only orders them), the denial ends the new recording and `halts` lists the old
  track. This is the same shape as Forager's S1 (a late stop ending the next recording), which the dispatch pointed at as
  Android-only; the holder reproduces it for the denial path, though not for a user stop. Fix: `stop(onlyTrackId)`, doing nothing
  if `running?.trackId` differs. **[unverified]** by test; by reading.
- **S3 (should-fix): `halts` and `recordingTrackId` are read with no lock or volatile** (`:71`, `:74`; written under the lock at
  `:94`, `:105`, `:112`). The test thread reads them while a `Dispatchers.Default` thread writes. `haltedTracks.toList()` over an
  `ArrayList` being appended to is a data race, and on Kotlin/Native a torn read is possible. J will want these as observable
  state anyway: a `StateFlow` for the running track and the halts would fix both, and is what a SwiftUI screen would collect.
  **[unverified]**: no failure seen.
- **N1:** `close()` (`:120`) cancels the scope but leaves `running` set: a later `start` is refused as "already recording" and
  the open track is neither flushed nor ended. The KDoc says "call stop first", which is enough while nothing else calls it.
- **N2:** the halt is recorded but nothing tells a screen the track ended (Android reports `trackEnds` once the end is stored,
  `TrackRecordingService.kt` in `stopRecording`). Fine now (no screen); J must be given a signal. The report records the halt
  decision; it does not say the end signal is also absent.
- **N3:** whether Room's insert completes once the job is cancelled mid-write is still Forager's [I]. If it cannot, a stop
  during the twentieth point's write loses 20 points (Forager's test (c) asserts exactly that for a cancellable write, "today's
  behaviour, asserted and not changed"). The holder inherits it unchanged; no iOS test shows which way Room goes. A test with a
  stop issued while a real batch is in flight would settle it on the simulator.
- **N4:** Forager added a service replay fixture (`recording-replay.tsv`) and replay tests; not copied here (Android-service
  only; the pin's fixture gate doesn't cover it). A whole-walk replay through the holder would be a stronger iOS test; not asked.

### Choices beyond the dispatch, and what the owner should rule on
1. **No barometer: owner should rule (O1).** It is a sound way to ship the loop, and it is Android's no-barometer path. But
   almost every iPhone has a barometer, so (a) the logged line "No barometer on this phone" is false on those phones, and (b)
   every walk recorded on iOS until the `CMAltimeter` piece reads heights from smoothed GPS, not pressure, and carries no
   pressure on its points, so such tracks differ in quality from Android's (they feed the shared height and way-back code).
   Acceptable if iOS recording stays behind testers until the barometer piece; the owner should say whether that piece comes
   before any real walk is recorded on iOS, and whether the line should read differently. Claude's recommendation is only to
   put the question to the planner; it is not for the coder to decide.
2. **Do-nothing watches: owner should rule (O2).** `NoWatches` (`IosRecordingInputs.kt:153-161`) means an iOS recording raises
   no return, sundown, back-by or way-home alert and keeps no recording line. These are the safety features. Harmless while no
   screen can start a recording; the owner should say that J must not ship a user-visible Record button before K, or must show
   that alerts are off. This is a product line, not a code defect.
3. **Uptime clock: no ruling needed.** `NSProcessInfo.systemUptime` ns is a monotonic clock, adequate while it stamps nothing
   (the barometer gives no readings). Whether it is `CMLogItem.timestamp`'s clock is Apple documentation, inferred, and is
   unverified; the report says it is to be checked with the barometer. Doubles hold the nanosecond product exactly enough
   (uptime under about 100 days). Leave it as a note for the barometer piece.
4. `halts` as a recorded list, a refusing second start, and a stop that joins: all reasonable; none needs a ruling.

## 4. `IosRecordingTest`

It drives the real holder, `IosLocationTracker`, the shared session and H's database end to end on the simulator, and reads
the track back. Strengths: it asserts 20 stored before the stop and 25 after (a stop that dropped the flush would read 20, a
stop that forgot `endTrack` fails on `endedAtEpochMillis`), the exact order and values of the 25 points, no pressure, the
no-barometer line once, no warnings, the second-start refusal, and the denial path. It would catch a broken flush or end.

Findings:
- **S4 (should-fix): two races make it flaky, not wrong.**
  (a) `waitFor { storedPoints >= 20 }` then `stop()` (`:83-85`): fixes 21 to 25 are in an unlimited channel and the collector
  handles them only after the twentieth write returns. A stop that arrives before it has consumed them cancels the collector and
  the final count is 20 to 24, failing `assertEquals(25 ...)` (`:90`). The 20 ms poll usually hides this. Fix: wait until the
  channel is drained (send a sentinel fix and wait for it, or assert on a stored count only after sending the fixes through a
  gate).
  (b) the denial test waits for `recordingTrackId == null && halts.isNotEmpty()` (`:108`). `stop` sets `running = null`
  (`IosRecording.kt:112`) before the join, flush and end, and `halts` is appended before `stop`, so the condition can hold while
  the flush and the end are still unwritten; the test then reads three points and `ended` (`:109-113`). Wait for the track to be
  ended (poll the database), or have `stop` clear `running` last.
- **S5 (should-fix): no planted control on the holder.** The plant (section 5) reddens only the shared copies; `app.yml` does not
  run on that branch (confirmed: only shared and brouter ran), so nothing shows `IosRecordingTest` goes red if the holder's flush
  or end is removed. One more throwaway commit (delete the `flush()` at `:115`, or the `endTrack` at `:116`) and an app.yml run
  would show it. Predicted reds: the first test at `beforeStop` vs `read.points.size` (20, not 25), or `ended`.
- **N5:** not covered: stop then start of a second track (the per-session buffer on the real holder), the 30 s timer on the
  real database, and a stop during a real batch write (N3). The first is cheap and is the case Forager's S1 is about.
- **N6:** `runTest` with real `Dispatchers.Default` and real waits (20 s bound each): fine, and the report says so. The way-back
  cost does not arise.

## 5. The plant c0b489e: held

Diff against the branch head: the four pins only (plus the report, which the plant predates). All four pin files read commit
55cba6ee2af540a77f2d50b6d7e5be2544b0bb37; trees: `shared` 542cb7116004a74d95511d64aff125728cf5fbf5 (Forager's `shared` at
that commit), schemas, fixture and replay equal to the C pins'. Forager's diff between 2e4199692 and 55cba6ee2, under `shared`
and `app/src/test`, is `RecordingSession.kt` alone (7 additions, 12 deletions). CI run 47472944699, jobs 145525603269
(shared-linux) and 145525603462 (shared-ios): exactly three tests failed, by name, on the JVM and on the simulator:
`RecordingSessionFixOrderTest` "a cancellation thrown by a watch is not swallowed by the guard..." and "a kept point reaches
the three watches before it is in the buffer", and `RecordingSessionFlushTest` "a stop during a batch write in flight
cancels that write...". The other ten session tests and the rest of the suite passed. The fourth red the report discloses
(the "mapped tests ran and passed" gate, three `FAIL ... JVM failed, iOS simulator failed` lines) is real and follows from the
plant. The "FAILED" fetch tasks in those logs are the workflow's own negative controls, not new reds.

## 6. The report against CI: held

- T a2e3c02: shared 47472844269 failure (shared-linux 145525271001, shared-ios 145525271271): `Unresolved reference
  'RecordingLog'`, `'RecordingSession'`, `'RecordingFixListener'` in `RecordingSessionRig.kt` (lines 96, 88, 72), and a "Cannot
  infer type" in `RecordingSessionFixOrderTest.kt:102` that follows from them; `compileTestKotlinJvm` and
  `compileTestKotlinIosSimulatorArm64` failed. app 47472844228 failure: app-klibs 145525271148 `Unresolved reference
  'ElapsedRealtimeClock'`, `'RecordingSession'`, `'RecordingLog'`, `'RecordingFixListener'` in `IosRecording.kt` and
  `IosRecordingInputs.kt`; png-region success; app-bundle and app-framework failure. All as written. (I did not open the T
  brouter run 47472844222 or its rerun; unverified, and it is outside this change.)
- C 5a5e136: runs 47472846847 (shared-linux, shared-ios), 47472846817 (png-region, app-bundle, app-framework, app-klibs) and
  47472846813 (ios-smoke, jvm-production, ios-memory, jvm) are `success`, on head 5a5e136. JVM "TOTAL: tests 258, failures 0"
  and simulator "tests 255, failures 0 in 36 files", "OK on the iOS simulator: all 36 classes ran", "239 mapped tests ran and
  passed on the JVM and on the iOS simulator (JVM: 239 passed; iOS simulator: 239 passed)". The app job: `IosRecordingTest` "tests 2,
  failures 0", "OK on the iOS simulator: all 4 classes ran". The two RECORDING lines read as quoted in the report ("stored before
  the stop=20, after=25, ended=true, with pressure=0 ... denied: stored=3, ended=true, halts=[track-1]").
- Plant: section 5. The `RecordingSession` Kotlin/Native compile is in shared-ios (the simulator test run and iosArm64 compile);
  I read no `e:` line in the job.

## Findings, graded

**Blocking:** none.

**Should-fix:**
- S1: `stop()` is not cancellation-safe; run its body non-cancellably or in the holder's scope (`IosRecording.kt:110-117`).
- S2: the denial's stop must be keyed to its own recording (`:91-97`, `:110`).
- S3: `halts` and `recordingTrackId` are unsynchronized reads across threads (`:71`, `:74`); make them observable state.
- S4: `IosRecordingTest` has two timing races (`:83-85`/`:90`; `:108`/`IosRecording.kt:112`) that can fail it.
- S5: no planted control on the holder; one app.yml plant (drop `flush()` or `endTrack`) would show the test can fail.

**Notes:** N1 `close()` leaves `running` set; N2 no end signal for a screen; N3 an in-flight batch lost on stop is unmeasured on
Room (iOS); N4 Forager's replay fixture not used; N5 no stop-then-start or timer test on the holder; N6 real-time waits are bounded.

**For the owner to rule on:** O1 no barometer (false "No barometer on this phone" line on iPhones that have one, and
pressure-less tracks until the `CMAltimeter` piece); O2 do-nothing watches (no safety alerts on an iOS recording, and J's
Record button).

## Disclosures

Confirmed from CI job logs and the repositories: sections 1, 2, 5 and 6, and the holder code as read. Inferred, not run: S1, S2,
S3 and S4(a) and (b) are from reading and the scheduler's rules, not from a failing run (the CI runs show the test passing once
each). Unverified: that the barometer-less line is wrong on a given iPhone (it follows from iPhones having barometers, not
from a device here); `systemUptime` as `CMAltimeter`'s clock; Room's cancellation behaviour on iOS; the T brouter run.
