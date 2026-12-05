# Review: the iPhone barometer on `app-barometer` (head 30d4996, code head e068ddb) against `app` (2307dfa)

Independent review. Read: the dispatch and RECORD -311, -312, -314 (`records-after-236`), the report
`docs/audits/2026-12-05-barometer-ios.md`, every changed file, Forager `pre-main` at the pin 2e4199692
(`AndroidPressureProvider.kt`, `PressureProvider.kt`, `RecordingSession.kt`), the five CI runs (job logs by `gh api .../jobs/<id>/logs`
with grep). Not run: anything on a Mac or an iPhone. "Read" means read in source or log; "unverified" is marked.

## Verdict
No blocking findings. Three should-fix, six notes. The provider matches Android's in units, clock and the no-barometer path, and
the session is untouched. Nothing here was shown on a real iPhone, and until the permission words are approved every iPhone takes the
no-barometer path by design.

## Findings

### Blocking
None.

### Should-fix
**S1. `NoBarometer` names a real provider (item 4; rating: misleading, should-fix).**
`IosRecordingInputs.kt:29` is `internal val NoBarometer: PressureProvider = IosPressureProvider()`. A reader of `IosRecording.kt`
(`pressureProvider = NoBarometer`) sees "no barometer" and the log line they will meet says the opposite. The KDoc at lines 22-28
apologises, which is honest but is a comment standing in for a rename. The reason given (K owns `IosRecording.kt`) makes a one-word
edit in another coder's file the cost; the better trade is to add the right name now (`IosBarometer`) and rename the single use when K
next touches that file, or make the rename part of the merge into `app`. It will also mislead the next code search (`NoBarometer` hits
the real path). Track it as a dated item, not a "whoever next edits it".

**S2. The Info.plist guard is untested where it matters (item 3).**
`CoreMotionAltimeter.usageDescribed` (`CoreMotionAltimeter.kt:41-42`) is the only thing between a missing string and a crash on
every iPhone. The provider's use of it is tested with a fake (`IosPressureProviderTest.kt:91-98`), and the simulator test prints the real
value (false) at line 190 but does not assert it. Nothing checks that the key name string at `CoreMotionAltimeter.kt:69` is spelled
as Apple's key, or that the real read returns non-null once `project.yml` has the key. The guard was also added with C, not test-first
(disclosed, report 8.3), and no plant covers it. Fix: assert `usageDescribed == false` on the simulator test binary, and when the words
land add the app.yml check of the built Info.plist (report section 4 already promises it for exactly this key). Also decide whether an
empty-string value should count as described (`!= null` accepts it; unverified whether Core Motion crashes on an empty string).

**S3. `held`'s `try`/`finally` does not cover a failed start (item 2).**
`IosPressureProvider.kt:58-59`: `hold(source)` runs before `source.start(...)`; if `start` throws, the exception leaves the
`callbackFlow` block before `awaitClose`, so `release` never runs and the source stays in the companion's set for the process's life.
Small, but the set exists to prevent leaks. Move `hold` after `start`, or wrap start in try/catch that releases. Related: the hold is
probably unneeded at all (N3).

### Notes
**N1. Behaviour matches Android (item 1; read).** Units: Apple's `CMAltitudeData.pressure` is kilopascals, so `kPa * 10` gives Android's
hPa (`IosPressureProvider.kt:103-104`); Android's value is hPa `Float` (`AndroidPressureProvider.kt:37`) and so is this. Timestamps:
`timestamp * 1e9` as Long, the same arithmetic as the holder's clock (`IosRecordingInputs.kt:20`), so the pair agrees to the read order
(the pairing test; report 8.2 recorded 0.5 ms). No-barometer path: one `null` then `close()` (`IosPressureProvider.kt:51-55`), as
Android's lines 30-34; `.conflate()` kept (83). The session is unchanged: `shared/` has no diff against `app` or against b119d23
(`git diff b119d23 HEAD --stat -- shared tools brouter gradle .github` shows only the `.github` edits made at b119d23 itself, none later),
`forager.pin` still 2e4199692, and `launchBarometer` (`RecordingSession.kt:82-86`) logs on `null` and stores the latest reading either way.
Two differences from Android, both disclosed or harmless: Android requests 1 s sampling and batching (`PRESSURE_*` constants), iOS cannot
set a rate (rate on an iPhone unverified; if slower than 2 s, points lose pressure silently, `PRESSURE_MAX_AGE_NANOS`); and iOS can emit
`null` after readings (an error), which Android never does, which the session handles (it sets `latestPressure = null`, logs once more).
Whether Core Motion's timestamp is the uptime clock is Apple's informal word only (N7).

**N2. Core Motion use (item 2).**
- Availability checked before anything starts (`IosPressureProvider.kt:44`), as Apple's `CMAltimeter` page says (I read: "always call
  `isRelativeAltitudeAvailable()` before starting relative altitude updates"). Authorization read only after availability and the key.
- States: Denied and Restricted take the null path; NotDetermined and Authorized start (47-49). The `when` in
  `CoreMotionAltimeter.kt:45-50` has an `else -> error(...)` that would throw inside the flow for a future status value (Apple adds
  cases rarely); a null path would be gentler for a recording. Minor.
- Stop on error: `onError` calls `source.stop()`, `trySend(null)`, `close()` (72-77); `awaitClose` then stops again. Double stop is
  harmless. The Apple page I fetched does not say "stop on error" (it says call stop when no longer needed); the report's quote comes from
  the handler pages, which I did not re-read: unverified here.
- Stop on cancel: `awaitClose { stop(); release }` (79-82); tested with `first()` (`IosPressureProviderTest.kt:139-149`, `stops == 1`).
  Late handler calls after close are safe: `trySend` on a closed channel returns failure, and `close()` is idempotent.
- Threading: the handler runs on the altimeter's own `NSOperationQueue` with `maxConcurrentOperationCount = 1` (`CoreMotionAltimeter.kt:37`),
  so `first` (a captured `var`, line 57) is touched by one thread at a time; `trySend` is thread-safe. Under Kotlin/Native's current memory
  model the lambda runs on a foreign thread without ceremony. The queue is never cancelled on stop (the altimeter is dropped with it): fine.
  Unverified on device.
- `NSLock` (94-95): correct (lock, try, finally unlock), cheap, held for a set add only; never held across a callback.
- `data == null && error == null` is mapped to an error (-1) and ends updates (`CoreMotionAltimeter.kt:58`): defensible and unreachable by
  Apple's contract, but it is a hard stop on a case nobody has seen.
- A denial after the prompt arrives as an error (inferred in the report; not shown on a device).

**N3. The `held` set is probably dead weight.** Kotlin/Native keeps a stable reference to a Kotlin lambda passed as an Objective-C block, and
`onError` already captures `source`. The report says as much ("may be unneeded"). It costs a lock and a leak path (S3). Drop it unless a
device shows a need.

**N4. The reworded log line is a prefix match** (`IosRecordingInputs.kt:56`, `SHARED_NO_BAROMETER = "No barometer on this phone;"`). If the
shared string changes at the next pin move the iOS wording silently reverts to the false "on this phone" line. `IosRecordingTest` covers it
(asserts the new text), so a pin move that edits the string turns it red; good, but say so near the constant. The new text is also long and
lists causes it cannot choose among; the provider's own line (`log("no pressure: ...")`) is the one that tells the cause, and it goes to a
different sink (`println`, not the session's log). Acceptable.

**N5. Tests (item 5).** Meaningful: 12 in `IosPressureProviderTest` (the report says 11 at C, the 12th is the wiring test). They assert
unit and nanoseconds, order, each no-barometer branch with no start and no authorization read, not-determined starts, error then stop, null
and completion, collector cancel, the clock check once and its warning, and the pairing through the shared `pressureForPoint`. Weaker spots:
the cancel test uses `first()` (the collector finishing itself) rather than cancelling a long collector; the not-determined test cannot show
a prompt (simulator); the "no start without the key" test is the only crash guard and it runs on a fake (S2). Runs, all re-read from logs:
- Plant 2f6d7b1, run 47484976266, job 145564420280: "48 tests completed, 4 failed"; the four are the units test (Expected 1013.25,
  actual 101.325), not-determined (1000.0 vs 100.0), the error test, and the pairing (Expected 1010.0, actual 101.0). The branch diff
  against 1996df8 is the one line `kPa.toFloat()` without `* 10`. Confirmed; the plant does show the units test can fail. It does not show
  the key guard or the clock can fail.
- Wiring T 41e205c, run 47485086441: "49 tests completed, 2 failed", exactly the default-provider test and the `IosRecordingTest` batches test.
  Confirmed.
- T b119d23, run 47483959773, job 145561165891: 17 `e:` lines, `Unresolved reference 'MotionAuthorization'` / `'AltimeterSource'`
  and the inference errors that follow, all in the test file. Confirmed. shared and brouter ran green on b119d23 (job conclusions
  not re-read for them, only the run list; unverified beyond the report's ids).
- C 1996df8 (47484969041) and wiring C e068ddb (47485088968): both success, all four jobs. Confirmed from run metadata; counts (48, then 49,
  0 failures) are the report's, read for the failed runs but not re-greped for the green ones.
- "shared/brouter not re-run after b119d23, no inputs changed": verified by `git diff b119d23 HEAD --stat` over `shared`, `tools`, `brouter`,
  gradle and workflow paths, which shows no change to any of them after b119d23 (only `app/src`, `docs`).

**N6. Docs read (item 6, fetched 2026-12-04 from developer.apple.com's documentation JSON).**
- `CMAltimeter`: abstract "An object that initiates the delivery of altitude-related changes"; "always call `isRelativeAltitudeAvailable()` before
  starting relative altitude updates"; "call `stopRelativeAltitudeUpdates()` ... when you no longer need the event data"; "To use this API, you
  must include the `NSMotionUsageDescription` key ... If you don't include a usage description string, your app crashes when you call this API."
  Confirms the guard's reason. Nothing on that page about stopping on error.
- `CMAltitudeData.pressure`: "The recorded pressure, in kilopascals." Confirms kPa.
- `CMLogItem.timestamp`: "The time when the logged item is valid"; "The timestamp is the amount of time in seconds since the device booted."
  Does not say it equals `ProcessInfo.systemUptime`; the report's reliance is the Apple DTS engineer's informal forum answer, which I did not re-read.
- The `NSMotionUsageDescription` key page returned only a title to the fetch tool; the crash statement above comes from the `CMAltimeter` page.
- `CMAltitudeData.relativeAltitude`, `authorizationStatus()` return values and `systemUptime`'s privacy-manifest listing: not re-read.

**N7. Release item: privacy manifest.** `systemUptime` is on Apple's required-reason API list (system boot time category). The app has no
`PrivacyInfo.xcprivacy` (report section 2, my reading of `iosApp/` agrees by the report's word; I did not list `iosApp/`). The holder's clock already uses
`NSProcessInfo.processInfo.systemUptime` (`IosRecordingInputs.kt:20`), the provider reads it too, and the test binary does. Needed before
App Store submission, with a declared reason; track it as a release gate, not a code change here.

## For the owner
1. Approve (or change) the Motion & Fitness permission words (report section 4 draft). Until they are in `iosApp/project.yml`, every iPhone
   records without pressure, by design. App.yml should then check the built Info.plist carries exactly them.
2. The first walk on an iPhone is the only evidence for: pressures arriving at all, their rate against the 2 s freshness, the clock check line
   ("first reading's age" and its WARN), background delivery with the screen off, the prompt and "Don't Allow".
3. Privacy manifest with a `systemUptime` reason: a release item (N7).
4. Decide the rename of `NoBarometer` now or at K's merge (S1).
