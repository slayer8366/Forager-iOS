# Step 1's G on iOS: the Core Location adapter, pre-build report (dispatch `2026-12-03-location-adapter-ios.md`, step 1)

Plumb Ledger, coder. Dispatch and RECORD -245, -249, -256, -280, -281 read from `origin/records-after-236` (25d3067).
Research R-1 sections 3.3, 3.5 and 4 read from `origin/research/step1-recording`. Forager `pre-main` 3ee68aaa5 read through
the REST API: `domain/LocationTracker.kt`, `domain/FixProvider.kt`, `location/AndroidLocationTracker.kt`,
`shared/.../NetworkProviderFix.kt`. D's dispatch read on Forager `records-after-173`
(`prompts/preserved/2026-12-03-05-shared-fix-rule.md`, Forager RECORD -2257). Branch `app-location` from `origin/app`
a879e0f. This report is pushed before any build, source or test change. Claims are marked (read), (run) or (inferred).
No coordinate is quoted in prose; the simulated walk is a made-up loop round the Great Lawn in Central Park, New York, as in
probe A.

## 1. What the interface expects (read, Forager `pre-main` 3ee68aaa5; D not yet written)

- `LocationTracker.fixes: Flow<LocationFix>` (`domain/LocationTracker.kt`). Raw fixes "as the platform reports them,
  unfiltered and unsampled". A missing permission at collection start: **one `PermissionDenied`, then the flow completes**;
  permission is checked at each collection start and never again; a caller wanting fixes after a grant starts a new
  collection.
- `LocationFix.Update(lat, lng, altitude: Double?, accuracyMeters: Float?, timestampEpochMillis: Long, provider: FixProvider,
  speedMetersPerSecond: Float? = null, speedAccuracyMetersPerSecond: Float? = null)`. "Not reported" is `null`, never a zero.
  `provider` has no default ("Must always say", Forager RECORD -558).
- `FixProvider { GPS, NETWORK, UNKNOWN }`, "only GPS may act". D adds the new value (RECORD -249, "New provider value") and
  "one shared function for an iOS fix's treatment": accuracy at or under 20 m gives the new value and a timestamp rounded to
  whole seconds; over it, not allowed to act, milliseconds kept (D's dispatch, Scope).
- **D's state when this was written (read):** Forager `shared-fix-rule` is at 3ee68aaa5, 0 commits ahead of `pre-main`; D's
  report does not exist yet. So the new value's name, which value a failing fix carries, the rule function's signature and
  whether it rounds or floors are all unknown here; nothing below depends on them.
- Android's tracker (read, `AndroidLocationTracker.kt`) does **not** ask for permission itself: the screen asks; the tracker
  only checks. Its fixes are delivered on the main looper into a `callbackFlow`, and the registration is removed in
  `awaitClose`.

## 2. The wrapper's design (before the pin)

Three files in `app/src/iosMain/kotlin/com/zynergylabs/forager/app/location/`, none over about 200 lines (the
`modular-code` skill):

1. **`CoreLocationFix.kt`: the raw types and the one mapping.** Nothing from `:shared`.
   - `CoreLocationFix(lat, lng, altitudeMeters: Double?, horizontalAccuracyMeters: Double, verticalAccuracyMeters: Double?,
     speedMetersPerSecond: Double?, speedAccuracyMetersPerSecond: Double?, courseDegrees: Double?,
     courseAccuracyDegrees: Double?, timestampEpochMillis: Long, isSimulatedBySoftware: Boolean?)`.
   - `CoreLocationEvent`: `Fix(fix)`, `Denied(state)`, `Failed(domain, code, description)`.
   - `LocationAuthorization { NOT_DETERMINED, RESTRICTED, DENIED, WHEN_IN_USE, ALWAYS, UNRECOGNISED }` from
     `CLAuthorizationStatus`.
   - `CLLocation.toCoreLocationFix(): CoreLocationFix?`, Apple's invalid markers (R-1 3.3) as `null`: negative speed, speed
     accuracy, course, course accuracy; vertical accuracy at or under zero makes altitude and vertical accuracy `null`.
     **A negative horizontal accuracy returns `null`** (Apple: the coordinate is invalid), so that fix is dropped and
     counted, not emitted. Accuracy is kept as `Double`, as Core Location gives it; the adapter converts to Android's
     `Float` later.
   - The timestamp: `timestamp.timeIntervalSince1970 * 1000`, rounded to the nearest millisecond (as probe A printed it).
     **No rounding to whole seconds here**: that is the shared rule's job on D's pin (RECORD -249), and doing it here too
     would hide what the rule must see.
2. **`CoreLocationWrapper.kt`: the delegate and the flow.**
   - `class CoreLocationWrapper(private val desiredAccuracy: Double = kCLLocationAccuracyBest)` with
     `val events: Flow<CoreLocationEvent>`: a `callbackFlow`, **`flowOn(Dispatchers.Main)`**, buffered without limit, so no
     fix is ever dropped by a slow collector.
   - **Threading:** the `CLLocationManager` is created, configured, started and stopped on the main thread (Kotlin's
     `Dispatchers.Main` on iOS is the main queue). Core Location calls a delegate on the run loop of the thread that created
     the manager, so every delegate call is on the main thread too; it only `trySend`s into the channel. The manager holds
     its delegate weakly, so the flow's scope holds both strongly until `awaitClose`.
   - **The delegate:** a Kotlin `final class` over `NSObject` implementing `CLLocationManagerDelegateProtocol`, with
     `locationManager(_:didUpdateLocations:)`, `locationManager(_:didFailWithError:)` and
     `locationManagerDidChangeAuthorization(_:)`; the two `locationManager` overloads clash in Kotlin, so each carries
     `@ObjCSignatureOverride`.
   - **Configuration (R-1 4.1):** `desiredAccuracy` best, `distanceFilter` none, `activityType` fitness,
     `allowsBackgroundLocationUpdates = true`, `pausesLocationUpdatesAutomatically = false`. Updates are started on the
     main thread at collection start, which in the app means in the foreground (Apple's condition for background updates).
     `showsBackgroundLocationIndicator` is not set: it affects only apps with Always (R-1 4.1), and When In Use shows the
     blue mark by itself ("Blue mark now").
   - **Authorization, at collection start:** read `manager.authorizationStatus` (iOS 14, the target is 16).
     `WHEN_IN_USE` or `ALWAYS`: start updates. Anything else, `NOT_DETERMINED` included: **one `Denied(state)` and the flow
     completes**, Android's contract. The wrapper never asks for permission (Android's tracker does not either); a separate
     one-line `requestWhenInUseAuthorization()` is offered for the screen that will ask, unused for now.
   - **Authorization withdrawn mid-collection** (`locationManagerDidChangeAuthorization` to denied or restricted): one
     `Denied(state)` and completion. Android's interface says nothing about this case; on iOS updates stop anyway, so a
     silent open stream would be the worse answer. Marked as my decision (section 6).
   - **Errors:** `kCLErrorLocationUnknown` (code 0) is transient by Apple's description and probe A saw it twice at start
     (log of run 46998655224, two lines "kCLErrorDomain Code=0"): ignored, counted. `kCLErrorDenied` (code 1): one `Denied`
     and completion. Any other error: one `Failed(domain, code, description)`, and the flow stays open.
   - **Stop:** cancelling the collection runs `awaitClose`: `stopUpdatingLocation()`, delegate cleared, on the main thread.
3. **`LocationRun.kt`: the simulator's evidence harness, behind a launch argument.** `MainViewController` gains one
   branch: with the launch argument `g-location` it starts collecting the wrapper's events on the main scope and prints one
   line per event (`G: fix` with the application state, receive time, timestamp with milliseconds and each field;
   `G: denied <state>`; `G: failed ...`; `G: completed`). Without the argument nothing changes: no location manager is
   created, so A1's and A2's launches are untouched.

`:app`'s `iosMain` names `kotlinx-coroutines-core` (the catalog's 1.11.0, already `:shared`'s) instead of reaching it
through Compose; `iosTest` gains `kotlin("test")` and `kotlinx-coroutines-test`.

**The plist (`iosApp/project.yml`, `info.properties`):** `UIBackgroundModes: [location]` and
`NSLocationWhenInUseUsageDescription`. The words inside system prompts are the planner's to draft (RECORD -245, "Planner
drafts"), so the value is a marked placeholder until the planner sends them. No Always key ("Nothing extra").

## 3. What CI can show (simulator-checked only)

**Commands (read, probe A's log of run 46998655224, `xcrun simctl help location`):** `set`, `clear`, `list`, `run
<scenario>`, and `start [--speed=] [--distance=|--interval=] <lat,lon> ...` (or `-` for waypoints on stdin). **There is no
accuracy flag**, and probe A saw horizontal accuracy 5 m on every fix (RECORD -256). So a `simctl` route cannot carry a
failing fix; the rule's failing path is shown later by tests that build `CLLocation`s with chosen accuracies and feed them
through the wrapper's mapping.

**Steps added to `app.yml`, job `app-bundle`, after every existing step, on the bundle that job already builds:**
- **The plist (gating):** the generated `iosApp/ForagerApp/Info.plist` and the built bundle's both hold
  `UIBackgroundModes` with `location` and a non-empty `NSLocationWhenInUseUsageDescription`. **Control:** the same check on
  a copy with `UIBackgroundModes` removed by `plutil -remove` must exit 1.
- **The route through the wrapper (gating):** `simctl privacy grant location` (While Using) for the bundle, `simctl location
  set` to the start, `simctl launch --stdout` with `g-location`, then `simctl location start --speed=1.4 --interval=1` with
  probe A's six waypoints. About 30 s in the foreground; then `simctl launch` of Settings over the app; then 180 s in the
  background; then `simctl location clear`. Gates: fixes in the foreground and in the background; every fix's timestamp
  later than the one before (in order); fixes in the background spanning at least 150 s of their own timestamps, with no gap
  over 10 s; no `G: denied`, no `G: failed`.
- **Denial (gating):** `simctl privacy revoke location` for the bundle, relaunch with `g-location`: exactly one
  `G: denied` line, then `G: completed`, and no `G: fix`.
- **Unit tests (gating), job `app-framework`:** `./gradlew :app:iosSimulatorArm64Test`: the mapping on built `CLLocation`s
  (each invalid marker to `null`, the negative horizontal accuracy dropped, milliseconds kept), the authorization mapping,
  and the delegate's calls in order through the flow (fixes in order; denied once then complete; location-unknown ignored;
  another error as `Failed` with the flow open).
- Every existing gate in `app.yml`, `shared.yml` and `brouter.yml` as before. `app-location` is added to `app.yml`'s branch
  list.

**On D's pin (later):** the adapter implementing the shared `LocationTracker` through the shared rule; tests of passing fixes
(rounded, the new value) and failing ones (milliseconds kept, not allowed to act) on built `CLLocation`s, and the `simctl`
route through the adapter (every simulated fix passes at 5 m).

## 4. Predictions (inferred unless marked)

1. Both plists carry the two keys; the control exits 1.
2. With While Using granted, the status the wrapper reads is `WHEN_IN_USE`; fixes arrive about one a second, timestamps
   strictly increasing, each with a non-zero millisecond part (as probe A, RECORD -256), horizontal accuracy 5, altitude
   `null` (vertical accuracy -1), `isSimulatedBySoftware` true.
3. One or two `kCLErrorLocationUnknown` at start, ignored and counted, not emitted.
4. After Settings opens, the application state reads background and fixes keep arriving for the whole 180 s with no gap over
   10 s. Probe A showed 47 background fixes in 45 s under Always; I expect the same under While Using with the background
   mode, since Apple says When In Use continues in the background while location services are active (R-1 4.1).
5. After `privacy revoke location`, the status is `DENIED` (not `NOT_DETERMINED`): one `G: denied DENIED`, `G: completed`,
   no fix. Less sure of this one (60 %): `revoke` may instead reset to not determined, which the wrapper also reports as one
   denial, so the gate holds either way and the printed state says which.
6. The test binary `:app` links on the simulator with MapLibre Native and both SQLites in it (65 %): the framework's link
   printed duplicate-symbol warnings, not errors, before the strip (RECORD -273); the strip does not run on test binaries.
   If it fails, I report it and move the wrapper's tests, not the SQLite arrangement.
7. Every existing gate green as before; `app-bundle` takes about 5 minutes longer.

## 5. What a simulator cannot show (for the report, unchanged by any run)

A locked iPhone for hours; a real iPhone's accuracy, cold start, canopy or indoors; how often fixes come when still; the real
permission prompt and its words; the blue mark itself; a force-quit (with When In Use the system does not relaunch the app);
Precise Location off; Low Power Mode. The simulator's background is "Settings in front", not a locked screen.

## 6. Disclosures

**Confirmed against inferred.** Read: the files and logs named above. Run: nothing yet (pre-build). Inferred: every
prediction; that a delegate written in Kotlin receives Core Location's calls (R-1 4.2 says the same, from the interop rules,
with no Core Location example).

**Could not determine.** D's new provider value, its rule's signature, and which value a failing fix carries (D has no
commits). Whether `simctl privacy revoke` gives denied or not determined (prediction 5). Whether the test binary links
(prediction 6).

**Premises that were wrong.** None found. One note: the dispatch's "using a route whose accuracy can be varied if `simctl`
allows it, else say so": `simctl` does not (section 3), so the failing path is shown by built `CLLocation`s.

**Decided beyond the dispatch's words.**
- Not-determined authorization reported as one denial, the wrapper never asking (Android's split); a separate request
  function for the screen.
- Authorization withdrawn mid-collection ends the flow with one denial.
- Negative horizontal accuracy dropped in the wrapper; location-unknown ignored; other errors emitted without ending.
- The placeholder words for `NSLocationWhenInUseUsageDescription`, until the planner drafts them.
- The evidence harness behind a `g-location` launch argument, in the shipped app's code, as A2's `a2-local`.
- 180 s in the background as "some minutes".

## 7. Results: the plist, the wrapper and its simulator tests (simulator-checked); waiting on D's pin

Commits on `app-location`: 605b888 (this report), 332210d (the build), 8d23fca (the fix below). Every result below is
simulator-checked, from GitHub's macOS runners (Xcode 26.2, iPhone 17, iOS 26.2), never checked on an iPhone.

**Run 47239428350 (332210d), app: failure, two findings.**
- `app-framework` (job 144726833562): the test binary linked (prediction 6 held) and ran, but the test process ended at
  `grantedCollectionConfiguresStartsDeliversInOrderAndStops` ("Unknown", 5 tests completed, no JUnit XML, so the class gate
  failed too). Cause, inferred from Apple's rule: the test's manager passed `allowsBackgroundLocationUpdates = true` to
  Core Location in a test binary with no location background mode, which is fatal. Fixed in the test only: its manager
  records the flag (8d23fca).
- `app-bundle` (job 144726833519): every A1 and A2 gate green; the plist check and both controls green; the checker's
  self-test green; **the route gave 4 fixes in the first 4 s, then nothing for 210 s**, with no error, crash report or
  `collection end` line (the system log shows Core Location's last delegate call at the same second). The denial run
  passed: `G: denied DENIED`, `G: completed`, no fix (prediction 5 held: `revoke` gives DENIED).
- **Diagnosis (inferred, then shown by a control):** Core Location holds its delegate weakly and nothing outside Kotlin
  holds the manager; with the harness's scope kept nowhere and every party suspended, the collection is a cycle with no
  root, and Kotlin/Native's collector frees it. Fix (8d23fca): the wrapper's companion holds each live collection's
  delegate (and through it the manager) from start to `awaitClose`. Two tests: an unheld collection survives
  `GC.collect()`, still delivers a fix and stops at its end; **the control, the same collection without the hold, is
  collected** (so the first test can fail). The harness keeps its scope nowhere on purpose, so the route run tests the
  wrapper's own hold.

**Run 47243803635 (8d23fca), app: success.**
- `app-framework` (job 144741443338): `CoreLocationWrapperTest`, 12 tests, 0 failures, 0 skipped, on the simulator; the
  class gate green; every framework gate as before.
- `app-bundle` (job 144741443091): every A1 and A2 gate as before; the generated and the built Info.plist both carry
  `UIBackgroundModes` with `location` and the While Using key, and each control (one key removed) fails the check; the
  checker's self-test (11 verdicts) as expected.
- **The route, While Using:** 223 fixes, numbered 1 to 223 with strictly increasing timestamps: 37 active, 8 inactive,
  178 background. Settings opened at the BACKGROUND mark; the END mark came 190 s later. **The background fixes span
  178.306 s of their own timestamps, largest gap 1.023 s.** (**not evidence for the background flag: the simulator does not suspend a backgrounded app**; the review's S3, RECORD -284) The alive line read `background` from 45 s on, every 15 s.
  Every timestamp has a non-zero millisecond part (223 of 223, as probe A); horizontal accuracy 5.0 on every fix;
  altitude and vertical accuracy `null` (Apple's -1); speed 1.4 (one `null`, the first fix, before the route moved);
  `isSimulatedBySoftware` true on every fix. Location-unknown twice, ignored: at start and after `location clear`.
- **Denial:** `collection start: authorization DENIED`, one `G: denied DENIED`, `G: completed`, no fix.

**Other workflows.** `shared` 47239428348 (332210d): success. `brouter` 47239428467 (332210d): jvm, jvm-production and
ios-smoke success; ios-memory still running when this was written. The 8d23fca push changed only `app/`, so only `app` ran.

**Against the predictions (section 4).** 1 held. 2 held (WHEN_IN_USE, about one a second, in order, milliseconds,
5 m, altitude `null`, simulated true). 3 held. 4 held only after the fix: the first run fell silent in the foreground,
which I had not predicted at all. 5 held (DENIED). 6 held. 7: `app-bundle` took 31.6 min in the first run and 14.8 min in the
second (the check runs' start and end times), against its 45 min limit; the G steps themselves take about 4.5 min.

**What the simulator cannot show:** as section 5, unchanged. Also: the background here is Settings in front, not a locked
screen; 3 minutes, not hours; and the collector's GC finding is shown for a Kotlin/Native simulator build, and is not about
any iPhone behaviour.

**What remains, on D's pin:** the adapter implementing the shared `LocationTracker` over this wrapper through the shared
rule (passing fixes: the new provider value, rounded to whole seconds; failing: milliseconds kept, not allowed to act),
mapping `Denied` to `PermissionDenied`, deciding what `Failed` becomes (the interface has no error type), and its tests:
built `CLLocation`s on both sides of 20 m (a `simctl` route cannot vary accuracy) and the `simctl` route through the
adapter. Also the planner's words for `NSLocationWhenInUseUsageDescription` (a marked placeholder now).

**Disclosures for this part.**
- Confirmed against inferred: the results above are read from the job logs named. The cause of the test-process end and the
  GC mechanism are inferred; the second is backed by its control test, the first only by Apple's rule and the fix's effect.
- Could not determine: whether a real recording collector would be rooted anyway (a service would usually hold its scope);
  the hold makes it not matter.
- Premises that were wrong: mine, that a `callbackFlow` over Core Location stays alive while collected, as Android's does
  (Android's `LocationManager` holds its listener; Core Location does not hold its delegate).
- Decided beyond the dispatch's words: the companion's hold, an internal switch on it for the control test, and the 15 s
  alive line in the harness.

## 8. The owner's prompt words placed; the app-side type renamed (RECORD -282, Forager RECORD -2258)

- **The words.** RECORD -282, the owner's verbatim choice **"Record and find the way back"**: "Forager uses your location to
  record your track and show you the way back, including while the screen is off during a recording." Placed in
  `iosApp/project.yml` in place of the placeholder. app.yml's plist step now requires that exact string in the generated
  and the built Info.plist, with a third control (the words without their final full stop must fail).
- **The rename.** D names its shared rule's file `CoreLocationFix.kt` (Forager RECORD -2258). To avoid two files of that
  name in one framework, the app-side raw type and file are now `CoreLocationReading` (`CoreLocationReading.kt`,
  `CLLocation.toCoreLocationReading()`); nothing else changed. Sections 2 and 7 above keep the old name as written then.
- **D's decisions, read for the adapter (Forager RECORD -2258):** `CORE_LOCATION` at or under 20 m, `CORE_LOCATION_COARSE`
  over it (may not act), timestamps rounded down to the whole second, a negative or NaN accuracy gives no fix. The wrapper
  already drops a negative horizontal accuracy; a NaN reaches the rule, which refuses it. Still waiting on D's pin.

## 9. The adapter on D's pin (Forager RECORD -2259): T, then C (simulator-checked)

**The pin.** Forager `shared-fix-rule` 7e0ec11ec5a6faa49183bf57e41c9287adf2aa7c, not yet merged into `pre-main`, as the
planner sent it: `forager.pin` commit and tree 1c701b232488d7a0ae7ad4efacef69f5f607805b (read back from the API: the
commit's `shared` tree); `forager-schemas.pin` the same commit, its schemas tree c16a3d47 unchanged at that commit.

**The adapter, `IosLocationTracker`** (`app/src/iosMain/.../location/IosLocationTracker.kt`), the shared `LocationTracker`
over the wrapper:
- Each reading's horizontal accuracy is converted to `Float` once; that `Float` goes to `coreLocationFixTreatment` and
  onto the update, and nothing compares the `Double` (Forager's review of D, S3). Provider and timestamp are the rule's.
- The rule's `null` (NaN accuracy here; the wrapper already drops a negative one) gives no update and a log line.
- `Denied` becomes one `LocationFix.PermissionDenied`, and the flow completes with the wrapper.
- **`Failed` (my choice):** logged, nothing emitted, the flow stays open. The interface has no error value; Android's
  tracker ignores its providers' status callbacks the same way; Core Location keeps delivering after such errors, so ending
  the flow would end a recording on a transient error, and emitting a fix or a denial would fabricate one.
- The app-side raw type is `CoreLocationReading` (section 8). The harness now runs the adapter beside the wrapper, each on
  its own manager (`G: update` lines), still in a scope kept nowhere.

**T, 4ad8233 (pins unmoved): app run 47250252985, failure, for the reason expected.** `app-klibs` (job 144763854344),
`app-framework` (144763854360) and `app-bundle` (144763853841) fail compiling `:app` with "Unresolved reference
'LocationFix'", "'LocationTracker'" and "'coreLocationFixTreatment'" in `IosLocationTracker.kt` and `LocationRun.kt` (and
the type errors that follow from them), and nothing else. `shared` 47250252934 success.

**C, e92116c (both pins moved): app run 47250269860, success; shared 47250269846, success.**
- `app-framework` (job 144763911763): `CoreLocationWrapperTest` 12 tests and `IosLocationTrackerTest` 11 tests, 0 failures,
  0 skipped, both classes gated as run on the simulator. The adapter's tests, on built `CLLocation`s through the real
  delegate: 5 m passes as `CORE_LOCATION`, may act, timestamp rounded down (…008.987 s to …008.000) with every field;
  exactly 20 m passes; **a Double of 20.000000001 (above 20) whose Float is 20f passes, and the adapter's provider and
  timestamp equal the rule's on that same Float**; 20.5 m is `CORE_LOCATION_COARSE`, may not act, milliseconds kept;
  +Infinity is `CORE_LOCATION_COARSE` with milliseconds kept (a `CLLocation` accepts it; whether Core Location ever reports
  it is not known); negative and NaN give no update while their neighbours pass; invalid markers stay `null`; order kept;
  denied at start and mid-collection give one `PermissionDenied` and completion; another error emits nothing and the
  collection stays open.
- `app-bundle` (job 144763911280): every A1, A2 and plist gate as before (the owner's words exact, three controls failing).
  **The route:** 225 raw fixes (36 active, 11 inactive, 178 background; background span 180.2 s, largest gap 2.96 s) and,
  from the shared tracker beside it, **225 updates, every one `CORE_LOCATION`, every timestamp on a whole second and equal
  to a raw fix's timestamp rounded down**, never decreasing, none on the same second as the one before; background updates
  span 181 s (**not evidence for the background flag: the simulator does not suspend a backgrounded app**; the review's S3, RECORD -284). 224 of the 225 raw timestamps had milliseconds: one simulated fix landed on a whole second (probe A and the
  earlier runs saw none). **Denial:** `G: tracker denied`, `G: tracker completed`, `G: denied DENIED`, `G: completed`, no
  fix and no update. The checker's self-test: 19 verdicts as expected, including controls for a millisecond update, a
  coarse update, an update no fix rounds to, a tracker that completes, and a missing tracker denial.
- `brouter` 47250269935 (and 47250253061 for T): ios-smoke success; jvm, jvm-production and ios-memory still running when
  this was written. `brouter` 47239428467 on 332210d: success.

**What the simulator cannot show, for the adapter:** every simulated fix is 5 m, so the coarse path, the 20 m edge and NaN
or Infinity are shown only on built `CLLocation`s, never from Core Location; whether 20 m is the right figure for an iPhone
(the owner's starting value); and everything in section 5.

**Disclosures for this part.**
- Confirmed against inferred: the results above are read from the jobs named. Inferred: that Core Location's other errors
  are transient (Apple's descriptions; not exercised on a device).
- Could not determine: whether Core Location can report an infinite or NaN horizontal accuracy at all; the brouter runs'
  remaining jobs.
- Premises that were wrong: none found in the planner's message. The T red was only a compile red (the shared names do not
  exist at the old pin), so no test of the adapter could run red before C; the rule's own reds are in D's run.
- Decided beyond the words: `Failed` logged and not emitted (above); the shared test doubles moved to
  `CoreLocationTestDoubles.kt`; the adapter run beside the wrapper in one harness process; the pin's comment naming the
  unmerged commit.

## 10. The review's S2 and S3 (RECORD -284, the owner: "Fix 2 and 3; prompt with the screen (Recommended)"); the re-pin

No permission request is added (it comes with the record screen, per the owner's choice).

**S3.** The route step in app.yml, the checker's background line, and the background lines in sections 7 and 9 now say:
**not evidence for the background flag: the simulator does not suspend a backgrounded app.** The flag's effect stays a
device check.

**S2, the unit test.** `anUnheldCollectionSurvivesGarbageCollectionAndIsReleasedAtItsEnd` now also asserts, after the end
and `GC.collect()`, that the manager and the delegate are collected and the hold is empty. Its control,
`controlAnEntryLeftInTheHoldKeepsTheManager`, leaves the ended collection's delegate in the hold and sees the manager
survive (so the assertion can fail).
- First run, a150b42 (app 47255456390, `app-framework` job 144781465656): the new assertion **failed**, "the manager outlived
  its collection". I read this as an autorelease-pool artifact of the test, not a leak: the `delegate` getter returns an
  autoreleased object, the delegate holds the manager, and the test thread's pool is not drained before `GC.collect()`.
  (The commit message of bd1bcca says "Run 47255xxx"; it means 47255456390.)
- Second run, bd1bcca (app 47258075931, `app-framework` job 144790357878): the test's feeding and ending run inside their own
  `autoreleasepool`; `CoreLocationWrapperTest` 13 tests and `IosLocationTrackerTest` 11 tests, 0 failures. The release
  assertion and its control both pass.

**S2, the real manager on the simulator** (`g-cancel`, `LocationCancelRun.kt`): one wrapper collection over a real
`CLLocationManager`, cancelled after 10 fixes mid-route, then `GC.collect()` every 2 s for 30 s.
- a150b42 (`app-bundle` job 144781465926), failed on two gates:
  - **Cancel:** no fix after the cancel line; the wrapper's `collection end` line; **Core Location's own log shows the
    manager's delegate called 10 times before the cancel and 0 times after it.** But "manager released" stayed false for
    30 s.
  - **Route:** the shared tracker's first update (a fix 1.4 s older than the wrapper's first) matched no wrapper fix. Each
    collection has its own manager, and one was handed an earlier fix the other never saw. So my checker's premise ("every
    update equals some wrapper fix rounded down") was wrong for that first fix. Updates from before the wrapper's first fix
    are now printed, not matched.
- bd1bcca (app 47258075931, `app-bundle` job 144790358398), success:
  - **Route:** 222 fixes and 222 updates, all `CORE_LOCATION`, update 1 printed as earlier than the wrapper's first fix.
  - **Cancel, all gated:** 10 fixes before the cancel and none after it; the end line; **the delegate released and the hold
    empty from the first check, 0.26 s after the cancel**; Core Location's log: 10 delegate calls before the cancel, 0 within
    1 s, 0 later.
  - **The real manager was not released in 30 s (printed, not gated).** The two platform controls in the same process tell
    why: a bare `CLLocationManager` with no wrapper, started, stopped and dropped, was not released either, with or without
    background updates. So something outside the wrapper keeps a manager that has run. Whether that is Core Location or
    Kotlin/Native's handling of Objective-C objects I could not determine. The wrapper's own references are gone: the
    delegate is collected and the hold is empty. The gate is written so that the manager's release becomes gating if Core
    Location ever releases the bare control run the same way.

**The re-pin.** Forager's D merged into `pre-main` as 30fb22c9aa2a55f4bcca7f661b8473c7978edabd (PR #524, Forager RECORD
-2261). Both pin files are moved to it in 77e739e. Its `shared` tree is 1c701b23 and its schemas tree c16a3d47 (read
through the API), the same as at 7e0ec11ec. `pre-main` was identical to it when read.
All three workflows ran on 77e739e and succeeded: app 47261182504 (`app-klibs`, `app-framework` 144800724726 with 13 and
11 tests and 0 failures, `app-bundle` 144800725175 with the route at 218 fixes and 218 `CORE_LOCATION` updates, the cancel
gates, the denial, and the owner's words exact); shared 47261182538 (the fetch verified at 30fb22c9a, tree 1c701b23);
brouter 47261182599 (jvm, jvm-production, ios-smoke, ios-memory). brouter also succeeded on bd1bcca (47258075918) and on T
and C (47250253061, 47250269935).

**Disclosures for this part.**
- Confirmed against inferred: the results are read from the jobs named. The autorelease reading of the test's first failure
  is inferred; only the fix's effect backs it. Who keeps the real manager is not determined.
- Could not determine: whether an iPhone releases a stopped `CLLocationManager`, and when.
- Premises that were wrong: mine, in the route checker (above), and the review's expectation that the real manager would be
  released (the platform control says it does not happen here even without the wrapper).
- Decided beyond the words: `held` made internal for the control test; the cancel run's platform controls and the
  conditional gate on the manager's release; the route checker's early-update exemption.
