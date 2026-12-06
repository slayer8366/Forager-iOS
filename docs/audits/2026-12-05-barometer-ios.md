# The iPhone barometer (`CMAltimeter`) as the recording's pressure provider: pre-build (dispatch `2026-12-05-barometer-ios.md`)

Record: RECORD -311 (the owner, verbatim, on the barometer: **"Before the release (Recommended)"**, a separate small piece,
not blocking J or K), -312 (**"To get done faster"**: it starts now). Read from the remote: the dispatch and RECORD -311,
-312 on `records-after-236` (3fba3ca); the rules dispatch `2026-12-04-repositories-ios-build.md` and the rules it points to;
in Forager `pre-main` 2e4199692 (this branch's pin): `app/.../sensor/AndroidPressureProvider.kt`, `AppContainer.kt` (its
use), `shared/.../domain/PressureProvider.kt`, `RecordingSession.kt` (`launchBarometer`, the fix collector's
`pressureForPoint`). Here: `IosRecording.kt` and `IosRecordingInputs.kt` at `origin/app-recording-session` 948bdbe, and the
I report's sections 2 and 6. Branch `app-barometer` from `origin/app-recording-session` 948bdbe, in its own worktree. Each
claim is marked read, run locally (Linux, not evidence) or inferred.

## 1. Android's provider, line by line (read)

`AndroidPressureProvider.kt` at 2e4199692, 45 lines:

- **Lines 27 to 34, the no-barometer path:** inside a `callbackFlow`, if there is no `SensorManager` or no default
  `Sensor.TYPE_PRESSURE`, it sends one `null`, closes the channel and returns: the flow emits `null` once and completes.
  This is the interface's contract (`PressureProvider.kt` lines 12 to 16: "an explicit 'unsupported' … never a stream that
  silently never emits").
- **Line 37, units and timestamps:** each `SensorEvent` becomes `PressureReading(hPa = event.values[0],
  elapsedRealtimeNanos = event.timestamp)`. Android's pressure sensor reports **hPa** as a `Float`; the timestamp is the
  event's own, in nanoseconds on the elapsed-realtime clock, which is the clock the service gives the session
  (`SystemClock.elapsedRealtimeNanos()`; the I report, section 2).
- **Line 42, the rate:** registered at `PRESSURE_SAMPLING_PERIOD_MICROS` (one sample a second) with up to
  `PRESSURE_MAX_REPORT_LATENCY_MICROS` (5 s) of batching. Both are shared constants (`PressureProvider.kt` lines 39 to 43).
- **Line 43:** the listener is unregistered when the collector goes (`awaitClose`).
- **Line 44:** `.conflate()`: a slow collector sees the latest reading, never a backlog.
- **No permission path:** Android's barometer needs none, so there is no "denied" on Android.

How the session uses it (read, `RecordingSession.kt`): `launchBarometer` collects the flow, logs "No barometer on this
phone; …" on a `null`, and keeps the latest reading; each fix's point gets `pressureForPoint(latest, clock.nowNanos())`,
which keeps the pressure only if `now - reading.elapsedRealtimeNanos` is in `0..PRESSURE_MAX_AGE_NANOS` (2 s). So the
reading's timestamp **must be on the same clock** the holder gives the session, or every pressure is dropped as stale (or
as from the future), silently: the walk then reads its heights from GPS with no log line saying why.

## 2. `CMAltimeter`, from Apple's documentation (read 2026-12-04)

Read on developer.apple.com (the documentation pages, through their JSON form): `CMAltimeter`; `isRelativeAltitudeAvailable()`;
`authorizationStatus()`; `CMAuthorizationStatus`; `startRelativeAltitudeUpdates(to:withHandler:)`;
`stopRelativeAltitudeUpdates()`; `CMAltitudeHandler`; `CMAltitudeData` with `pressure` and `relativeAltitude`; `CMLogItem`
and `CMLogItem.timestamp`; `CMAbsoluteAltitudeData` and its `altitude`;
`startAbsoluteAltitudeUpdates(to:withHandler:)`; `CMError`, `CMErrorDomain`; `ProcessInfo.systemUptime`; the Info.plist key
`NSMotionUsageDescription`. And one Apple Developer Forums thread (September 2026, "CMLogItem.timestamp: which clock is it
on …", answered by an Apple DTS engineer).

- **Relative against absolute altitude.** Relative updates (iOS 8) deliver `CMAltitudeData`: `relativeAltitude`, "the
  change in altitude (in meters) since the first reported event" (0 on the first), and `pressure`, "the recorded pressure,
  **in kilopascals**". Absolute updates (iOS 15, "only available on iPhone 12 and later") deliver `CMAbsoluteAltitudeData`:
  an `altitude` in metres above sea level, with accuracy and precision, and **no pressure**. The shared session stores a
  pressure on each point (`pressureHpa`) and computes heights from it itself, so this piece uses **relative updates, for
  their `pressure`**; `relativeAltitude` and absolute altitude are not used.
- **Units:** kPa, an `NSNumber`. Android's are hPa: **hPa = kPa × 10** (one standard atmosphere is 101.325 kPa, 1013.25 hPa).
- **The timestamp's clock.** `CMLogItem.timestamp`: "The time when the logged item is valid. The timestamp is the amount
  of time in seconds since the device booted." `ProcessInfo.systemUptime` (the holder's clock, `systemUptimeClock`): "The
  amount of time the system has been awake since the last time it was restarted." **The documentation alone does not say
  these are one clock:** "since the device booted" could be read as counting sleep, and `systemUptime` does not. The DTS
  engineer on the forum: "The official contract is what the timestamp documentation says … which … isn't all that strong.
  Informally, I believe it's actually mach_absolute_time, converted to a double of seconds", and of `systemUptime`: "Both
  of those derive from mach_absolute_time", "I believe all of the clocks above will behave identically" (across sleep
  too), "they're implementation details that could theoretically change at any time … the implementation hasn't changed
  since iOS 4". So: **the same clock, on an Apple engineer's informal word, not on a documented contract.** Section 5 says
  what follows from that.
- **The rate:** not settable and not documented: "Core Motion generates events at regular intervals (regardless of whether
  the data has changed)". Android's one-a-second request has no iOS equivalent. If an iPhone delivers less often than every
  2 s, some points get no pressure (`PRESSURE_MAX_AGE_NANOS`); unknown until a device is seen.
- **Availability:** "always call the `isRelativeAltitudeAvailable()` method before starting relative altitude updates";
  "If altitude data isn't available on the current device, this method [start] does nothing" (so without the check the
  stream would silently never emit, which the shared contract forbids).
- **Delivery and stopping:** the handler runs on an `OperationQueue` the app gives; the altimeter keeps a strong reference
  to the queue and a copy of the block; "When you no longer need the altitude data, **or when an error occurs**, call the
  `stopRelativeAltitudeUpdates()` method". The handler gets either data or an error (`CMErrorDomain`).
- **Permission:** `authorizationStatus()` (iOS 11) answers `notDetermined`, `restricted`, `denied` or `authorized`. "To use
  this API, you must include the `NSMotionUsageDescription` key … The usage description appears in the prompt that the user
  must accept the first time the system asks … **If you don't include a usage description string, your app crashes when
  you call this API.**" There is no separate request call for the altimeter: the prompt comes from starting updates
  (inferred from the sentence above; Core Motion's request-style APIs are for other classes).
- **A note for the planner, not this piece's:** `systemUptime`'s page lists it among the APIs that need a declared reason in
  the app's privacy manifest ("fingerprinting"). The holder already uses it (I); the app has no `PrivacyInfo.xcprivacy`
  (read: `iosApp/`). Needed before App Store submission, not for simulator builds (inferred).

## 3. The design

**Files (new, none of Linden's):** `app/src/iosMain/.../sensor/IosPressureProvider.kt` and
`app/src/iosMain/.../sensor/CoreMotionAltimeter.kt`; tests in `app/src/iosTest/.../sensor/`.

**The seam:** `AltimeterSource`, an interface this project owns: `available`, `authorization` (an enum of the four
states), `start(onReading(kPa, timestampSeconds), onError(code))`, `stop()`. `CoreMotionAltimeter` is the real one, the only
file that names `platform.CoreMotion`; tests pass a fake that feeds chosen readings. `IosPressureProvider(sourceFactory)`
implements the shared `PressureProvider` as a `callbackFlow`, Android's shape:

1. **Unavailable** (`isRelativeAltitudeAvailable()` false; the simulator; an iPad without one): one `null`, complete,
   nothing started. Android's lines 30 to 33.
2. **Denied or restricted** at start: the same `null` and complete, nothing started (the dispatch: "a denied permission →
   the same"). Authorization is read only after availability, so a phone without the hardware never touches permission.
3. **Not determined or authorized:** start relative updates on an `OperationQueue` of its own. Not determined is started
   because starting is what shows the prompt (section 2); without that the barometer could never be asked for.
4. **Each reading:** `PressureReading(hPa = (kPa × 10).toFloat(), elapsedRealtimeNanos = (timestamp × 10⁹).toLong())`:
   Android's unit, and the sensor's own timestamp in nanoseconds on the uptime clock, as Android uses the event's own.
5. **An error in the handler** (for example the prompt answered "Don't Allow": the error, not a status change, is what the
   running stream sees; inferred): stop updates (Apple's advice above), send one `null`, complete. The session then drops
   its latest reading and logs its no-barometer line once more; the walk goes on from GPS. The error's code is printed.
6. **Collector gone:** `stopRelativeAltitudeUpdates()` in `awaitClose`. `.conflate()` as Android.
7. **Held while collecting:** the live altimeter is kept in a set, as G's wrapper keeps its delegate (`CoreLocationWrapper`,
   `held`), so Kotlin/Native's collector cannot take a collection nobody outside holds. Core Motion holds the block
   strongly, unlike Core Location's weak delegate, so this may be unneeded; it costs nothing (inferred either way).

**A clock check, printed, not a rule:** on the first reading of each collection the provider prints the reading's age on the
holder's clock (`systemUptimeClock.nowNanos() - elapsedRealtimeNanos`), and a warning if it is outside 0 to 2 s. It changes
nothing the session does. It is the DTS engineer's "correlate the times" turned into one line, so the first walk on an
iPhone shows whether section 2's informal answer holds, instead of pressures vanishing silently.

**The wiring:** one line in `IosRecording.kt` (`pressureProvider = NoBarometer` to the new provider) and the reworded log
line in `IosRecordingInputs.kt` (`IosWordedRecordingLog`, whose wording assumes no barometer is read), after Linden's fixes
merge into `app` (the dispatch). **It also needs the `NSMotionUsageDescription` key in `iosApp/project.yml` with the
owner's approved words first, or the app crashes at the first start of updates (section 2).** The key is not added in this
piece: the words are not approved (section 4), and nothing calls the provider until the wiring.

## 4. The permission string: a draft for the owner, not approved

The Info.plist key `NSMotionUsageDescription`, shown in the Motion & Fitness prompt the first time a recording starts. The
draft, in the location prompt's form (its words: RECORD -282):

> **"Forager reads your iPhone's barometer while you record a track, to measure the heights of your walk more precisely than GPS alone."**

Not approved. It goes into `project.yml` only with the owner's words, and app.yml then checks the built Info.plist
carries exactly them, as it does for the location string (G).

## 5. The tests, red first, and the planted control

**In `app/src/iosTest/.../sensor/IosPressureProviderTest` on the simulator**, against a fake `AltimeterSource`:

- a reading of 101.325 kPa at 1234.5 s becomes 1013.25 hPa at 1 234 500 000 000 ns, and more readings follow in order;
- unavailable: exactly one `null`, then complete; nothing started, authorization not read;
- denied: one `null`, complete, nothing started; restricted: the same;
- not determined: updates started (so the prompt can show);
- an error after a reading: the reading, then `null`, then complete; stopped;
- the collector cancelled: updates stopped;
- the pairing: a reading stamped with the uptime now (`NSProcessInfo.systemUptime`) is kept by the shared
  `pressureForPoint` at the holder's clock half a second later, and one stamped 3 s earlier is not. This shows the
  conversion and the holder's clock agree; it cannot show Core Motion's clock is that clock (section 2);
- the real `CoreMotionAltimeter` on the simulator: `available` is false, and the provider over it emits one `null` and
  completes (predicted: the simulator has no barometer; if this is wrong the test says so first, before anything starts).

**T** (the tests and app.yml's gate list, no provider): predicted red in app's simulator compile, "Unresolved reference" to
the provider, `AltimeterSource` and `CoreMotionAltimeter`; shared unaffected. **C** (the two files): green on all three
workflows. **The planted control**, branch `app-barometer-plant`, never to merge: the conversion without the × 10 (a kPa
value passed as hPa, the likeliest mistake), predicted red in exactly the units test (and the pairing test's values, if
it asserts them), "expected 1013.25, actual 101.325".

**CI reach:** app.yml lists branches, so `app-barometer` and `app-barometer-plant` are added to it. brouter.yml ignores
`app/src/**`, `docs/**` and `app.yml`, so a push of only these never runs it; as on earlier branches, one comment line in
brouter.yml is this branch's touch, so it runs too.

## 6. What a simulator cannot show

That any iPhone delivers pressures through this code; their real units on a device; Core Motion's timestamps against
`systemUptime` on a device, and across sleep with the screen off (section 2; the clock check line is for this); the rate an
iPhone delivers at, and whether it is fast enough for the 2 s freshness; delivery in the background during a recording;
the Motion & Fitness prompt and what "Don't Allow" sends the running stream; the app's crash without the key. The simulator
shows only the no-barometer path through the real `CMAltimeter`, and everything else through the fake.

## 7. Disclosures (pre-build)

**Confirmed against inferred.** Read: the files and pages above. Inferred: the prompt coming from the start of updates; the
error a denial sends; the clock pairing (an Apple engineer's informal word); the hold's need; the privacy manifest's timing.
**Could not determine:** anything on an iPhone. **Premises that were wrong:** none in the dispatch; the holder's KDoc
("the clock `CMAltimeter`'s readings are stamped on, inferred from Apple's documentation") is right in practice but the
documentation alone does not establish it (section 2). **Decided beyond the dispatch's words:** relative updates for the
pressure; not-determined starts updates; an error ends the stream with `null`; the hold; the printed clock check; the
permission key left out of `project.yml` until approved; a brouter.yml touch line; the plant's choice.

## 8. Built, and the evidence

The planner, after section 7 was pushed: I on iOS merged into `app` (2307dfa, RECORD -314); merge `app` in and do the
wiring in `IosRecordingInputs.kt`; K owns `IosRecording.kt`, which is not edited here.

### 8.1 Commits (`app-barometer`)

| Commit | What |
|---|---|
| 052501c | sections 1 to 7, alone |
| b119d23 | T: `IosPressureProviderTest` (10 tests), app.yml's branches, gate list and BAROMETER step, brouter.yml's touch line; no provider |
| fcef0f8 | merge of `origin/app` 2307dfa (docs only against b119d23) |
| 1996df8 | C: `sensor/IosPressureProvider.kt`, `sensor/CoreMotionAltimeter.kt`; and an 11th test, for a step added after T (8.3) |
| 41e205c | wiring T: a 12th test (the holder's default provider is this one) and `IosRecordingTest`'s barometer line in its new words |
| e068ddb | wiring C: `IosRecordingInputs.kt` gives the holder the provider and rewords the line |
| 2f6d7b1, branch `app-barometer-plant` | planted control from 1996df8, never to merge: the conversion without the × 10 |

### 8.2 Runs and jobs (all attempt 1)

- **T, b119d23:** app 47483959773 **failure**, app-framework 145561165891: `:app:compileTestKotlinIosSimulatorArm64 FAILED`,
  17 `e:` lines, all in `IosPressureProviderTest.kt`, unresolved `MotionAuthorization`, `AltimeterSource`,
  `IosPressureProvider`, `CoreMotionAltimeter` (and the inference errors that follow from them), as predicted; app-klibs,
  png-region, app-bundle success. shared 47483959725 **success** (shared-linux, shared-ios); brouter 47483959796
  **success** (jvm, jvm-production, ios-smoke, ios-memory), as predicted.
- **C, 1996df8:** app 47484969041 **success**, all four jobs. app-framework 145564395358: 48 simulator tests, 0 failures
  (`IosPressureProviderTest` 11, `IosRecordingTest` 4, `ForagerRepositoriesTest` 9, `CoreLocationWrapperTest` 13,
  `IosLocationTrackerTest` 11).
- **Planted, 2f6d7b1:** app 47484976266 **failure**, app-framework 145564420280: "48 tests completed, 4 failed", exactly the
  four tests that assert a pressure value: the units test ("Expected 1013.25 … actual 101.325"), not-determined (1000.0
  against 100.0), the error test (the same), the pairing ("Expected 1010.0, actual 101.0"). Nothing else red. Section 5
  named the units test and the pairing; the other two assert values too and were added to the prediction before the run.
- **Wiring T, 41e205c:** app 47485086441 **failure**, app-framework 145564764355: "49 tests completed, 2 failed", exactly
  `theRecordingHoldersDefaultBarometerIsThisProvider` and `IosRecordingTest`'s batches test (the old line against the new
  words), as predicted.
- **Wiring C, e068ddb:** app 47485088968 **success**, all four jobs; app-framework 145564771754: 49 tests, 0 failures.
- shared and brouter did not run after T: every later push changed only `app/src/**` and `docs/**`, which both ignore.
  Nothing either reads changed after b119d23 (read: `git diff --stat b119d23 e068ddb` over `shared`, `tools`, `brouter`,
  the Gradle files and `.github` is empty). So their green is b119d23's.

**Simulator-checked, recorded lines (145564771754):** "BAROMETER simulator: isRelativeAltitudeAvailable=false,
NSMotionUsageDescription in the test binary's Info.plist=false": the simulator has no altimeter, as predicted. "RECORDING
… batches: … with pressure=0, infos=[No barometer readings on iOS (…); track 'track-1' reads its heights from smoothed
GPS.]": the holder, now on the real provider, takes the no-barometer path through Core Motion on the simulator. "BAROMETER
pairing: reading at 642224384083 ns, the holder's clock at 642224862000 ns": a reading stamped with the uptime now and the
holder's clock agree (under half a millisecond apart, the read order). The fake's readings: 1013.25, 990.0 and 985.0 hPa
at the expected nanoseconds.

### 8.3 Beyond section 3

- **The Info.plist key is read before anything starts.** With the planner's word to wire now and the permission words not
  approved, the app would crash on any iPhone at a recording's start (Apple, section 2). So `AltimeterSource` gained
  `usageDescribed` (the main bundle's `NSMotionUsageDescription`), read after availability and before authorization; without
  it the provider emits `null`, logs why and starts nothing. Adding the approved words to `project.yml` is then all that
  turns the barometer on. Its test (the 11th) went in with C, not in T: disclosed, not test-first.
- **The wiring keeps the name `NoBarometer`.** `IosRecording.kt`'s constructor names it and that file is K's, so the
  declaration in `IosRecordingInputs.kt` became `internal val NoBarometer: PressureProvider = IosPressureProvider()`, with
  a KDoc saying the name is the stand-in's; a one-word rename in `IosRecording.kt` for whoever next edits it. It is
  declared after `systemUptimeClock`, which the provider's constructor reads (file-level initialisation order).
- **The reworded line:** "No barometer readings on iOS (no altimeter, no motion permission or a Core Motion error;
  IosPressureProvider's line says which);" followed by the shared line's rest.

### 8.4 What a simulator cannot show

As section 6: every real reading, its units, rate and clock on an iPhone (the clock check line is there for the first
walk), background delivery, the prompt and a denial's error, and the crash the key guard prevents. Until the owner approves
the words and they are in `project.yml`, every iPhone also takes the no-barometer path, by design.

### 8.5 Disclosures

**Confirmed against inferred.** Confirmed from CI logs and XML: every run, job, count and line above. Run locally (Linux,
not evidence): `:app:compileTestKotlinIosSimulatorArm64` at T (the same unresolved references), at C and at both wiring
commits. Inferred: everything section 7 names, and that Core Motion's handler is not called with neither data nor an
error (handled anyway, as an error). **Could not determine:** anything on an iPhone. **Premises that were wrong:** none in
the dispatch. **Decided beyond the dispatch's words:** section 7's list, and 8.3.

## 9. The review's S1 to S3 and the approved line (RECORD -315, -316), written before the change

The review: `docs/audits/2026-12-05-barometer-ios-review.md` on `review-barometer-ios` (a50647e), nothing blocking. The
owner, RECORD -315, the reason line, verbatim: **"Forager uses your iPhone's barometer while recording to measure the heights
of your walk more precisely."**; RECORD -316: **"Fix S1–S3, add line, merge (Recommended)"**. `origin/app` is still 2307dfa,
already merged here (fcef0f8), so the merge the planner asked for is a no-op.

- **S1, the name:** `NoBarometer` becomes `IosBarometer` in `IosRecordingInputs.kt`, the one reference in `IosRecording.kt`
  (line 60, one word, nothing else in that file; K's coder is told by the planner) and the two tests that name it.
- **S2, the guard on the simulator:** the guard becomes one function, `motionUsageDescribed(infoValue)`, which asks the Info
  dictionary for exactly `NSMotionUsageDescription` and counts it as described only if it is a string that is not blank;
  `CoreMotionAltimeter.usageDescribed` is that function over the main bundle. Tests on the simulator: the key asked is
  spelled as Apple's; the approved line counts, a missing key, an empty string, spaces only and a non-string do not; the
  provider over a source whose guard is that function, with the approved line present, **starts**, and with the key
  missing emits one `null` and starts nothing; the real `CoreMotionAltimeter` in the test binary (no such key) is asserted
  **not described** (C's run printed false; now it gates).
  **The empty string:** what Core Motion does with an empty value cannot be determined here (no altimeter and no motion
  prompt on a simulator; Apple's page says only that a missing string crashes). So an empty or blank value is treated as
  missing: the no-barometer path, never a start that might crash or show an empty prompt.
  **app.yml:** a gating step in app-bundle, beside the location keys' step: the generated and the built Info.plist carry
  `NSMotionUsageDescription` equal to the approved line exactly; two controls on copies of the built plist, the key removed
  and the line changed by one character (final full stop removed), must each fail the same check.
- **S3, the hold:** `hold` moves after `start`, so a start that throws leaves nothing held. Kept rather than dropped: the
  review's reasoning that Kotlin/Native keeps the block's lambda reachable is likely right, but only a device would show it,
  and G's wrapper had exactly this failure on a simulator before its hold (run 47239428350). Test: a source whose start throws;
  collecting fails with that exception and the held count is what it was before; and an ordinary collection holds one while
  it runs and none after.
- **The line:** `NSMotionUsageDescription` with the approved words in `iosApp/project.yml`, beside the location string. From
  then on an iPhone with an altimeter starts updates (and shows the prompt) at a recording's start.
- **N4 (a note):** one sentence by `SHARED_NO_BAROMETER` that a pin move changing the shared line turns `IosRecordingTest` red.

**T** (tests and app.yml only): predicted red: app-framework's simulator test compile, unresolved `IosBarometer`,
`motionUsageDescribed` and `heldCount`; app-bundle's new step, the key absent from both plists (the controls still fail,
as they must). **C:** green on app; shared and brouter as before (section 8.2; the brouter.yml touch line is not needed again
unless a watched file changes). **The plant** (`app-barometer-plant`, rebuilt from C): the units plant kept, and the guard
planted as always described; predicted red: the four pressure-value tests as before, the guard's function test, the
provider-with-the-key-missing test and the real-altimeter-not-described test. Nothing else.

## 10. The review's S1 to S3 and the approved line: built, and the evidence

### 10.1 Commits

| Commit | What |
|---|---|
| 7a2aea3 | section 9, alone |
| 2656c68 | T: `IosPressureProviderGuardTest` (3 tests: the guard function, the provider over it, the hold), `IosBarometer` named in the two tests that named `NoBarometer`, the real guard asserted false in the simulator test, app.yml's motion line step with two controls and the new class in the gate list |
| 3bcb739 | C: `IosBarometer` in `IosRecordingInputs.kt` and the one word at `IosRecording.kt` line 60 (nothing else there); `motionUsageDescribed` in `CoreMotionAltimeter.kt`; `hold` after `start` and `heldCount()` in `IosPressureProvider.kt`; the N4 sentence; `NSMotionUsageDescription` with the owner's line in `iosApp/project.yml` |
| e8d1513 | brouter.yml's touch line, so shared and brouter run on the code head |
| f1310c3, c58555c, branch `app-barometer-plant` | planted control, never to merge: 3bcb739 merged in with the units plant kept, then the guard planted as always described |

### 10.2 Runs and jobs (all attempt 1)

- **T, 2656c68:** app 47496731815 **failure**, as predicted. app-framework 145601433899: the test compile, 18 `e:` lines,
  all unresolved `IosBarometer` (3), `motionUsageDescribed` (6), `heldCount` (4) and the errors that follow from them.
  app-bundle 145601433844: the new step failed on both plists ("NSMotionUsageDescription is '', not the owner's words"),
  and both controls failed the check as they must; the location step and its three controls unchanged. shared
  47496731823 success.
- **C, 3bcb739:** app 47496770806 **success**, all four jobs. app-framework 145601561611: 52 simulator tests, 0 failures
  (`IosPressureProviderTest` 12, `IosPressureProviderGuardTest` 3, `IosRecordingTest` 4, `ForagerRepositoriesTest` 9,
  `CoreLocationWrapperTest` 13, `IosLocationTrackerTest` 11). app-bundle 145601561388: "OK: iosApp/ForagerApp/Info.plist
  carries the owner's motion line", the same for the built `ForagerApp.app/Info.plist`, "OK: the control without the key
  failed the check", "OK: the control with the line changed (final full stop removed) failed the check".
- **e8d1513 (brouter.yml only):** shared 47496784491 success (shared-linux, shared-ios); brouter 47496784586 success (jvm,
  jvm-production, ios-smoke, ios-memory). app did not run (it ignores brouter.yml); nothing it reads changed after 3bcb739.
- **Plant, c58555c:** app 47496863754 **failure**, app-framework 145601837757: "52 tests completed, 7 failed", exactly the
  predicted seven: the four pressure-value tests (as in 8.2) and the three guard tests. The guard function's test fails on
  its first assertion ("the key is spelled as Apple's, asked once. Expected [NSMotionUsageDescription], actual []": the
  planted guard asks nothing); the real-guard assertion fails ("the test binary's Info.plist has no
  NSMotionUsageDescription …"); the provider test with the key missing fails as `UncompletedCoroutinesError` after 1 minute:
  the planted provider starts and never emits `null`, so the collection never completes. Red for the predicted reason (it
  started), by a timeout, not an assertion. Nothing else red; app-bundle success.

**Simulator-checked (145601561611):** "BAROMETER simulator: isRelativeAltitudeAvailable=false, NSMotionUsageDescription in
the test binary's Info.plist=false", now asserted. The built app carries the owner's line (145601561388).

### 10.3 Disclosures

**Confirmed against inferred.** Confirmed from CI logs and XML: every run, job, count and line above. Run locally (Linux, not
evidence): the test compile at T (the same unresolved references), at C and on the plant. **Could not determine:** what Core
Motion does with an empty `NSMotionUsageDescription` (no altimeter and no motion prompt on a simulator); it is treated as
missing. Anything on an iPhone, as section 8.4; with the line now in `project.yml`, an iPhone with an altimeter will start
updates and show the prompt at a recording's start. **Premises that were wrong:** none. **Decided beyond the planner's words:**
blank or non-string values read as missing; the hold kept and moved, not dropped (section 9); the guard tests in a new file
of their own; the brouter.yml touch; the plant extended by merging C into the existing branch (no force push) rather than
rebuilt; the provider's missing-key plant test reds by a 1-minute timeout.
