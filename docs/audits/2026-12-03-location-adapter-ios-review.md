# Review: the iOS location adapter (`app-location`, a879e0f to 9801051)

Independent review for Plumb Ledger. Read from git, the code and the CI job logs (`gh api`), not from the builder's report.
Dispatch `docs/dispatches/2026-12-03-location-adapter-ios.md`; RECORD -280 to -283. Forager side read at `shared-fix-rule`.

## Verdict

No blocking finding. Mergeable as it stands; three should-fix items, below, are best done before a recording screen is
built on top of it. `git merge-tree origin/app origin/app-location` is clean: `origin/app` is still a879e0f, the merge base.

## What I checked, and how

- **CI.** 47239428350 (first build, `332210d`): app-bundle and app-framework failed; the cause is in the builder's report and
  its fix is `8d23fca`. 47243803635 (`8d23fca`, wrapper): green on all four jobs. T 47250252985 (`4ad8233`): app-bundle,
  app-klibs, app-framework red, with `Unresolved reference 'LocationFix'/'LocationTracker'/'coreLocationFixTreatment'` at
  `IosLocationTracker.kt:3-5` (job 144763853841 log, `:app:compileKotlinIosSimulatorArm64 FAILED`), i.e. red for the right
  reason (the pin had not moved). C 47250269860 (`e92116c`, app) and 47250269846 (shared): green, every job. `9801051`
  changes only `docs/audits/`, so C is the run for the head's code.
- **C, app-bundle log (job 144763911280).** Plist step: both the generated `iosApp/ForagerApp/Info.plist` and the built
  `.app/Info.plist` carry `location` and the words (log lines 2992, 3002); the three controls fail the check (3023, 3025,
  3027). Route: 225 fixes (36 active, 11 inactive, 178 background), background span 180.212 s, largest gap 2.964 s; 225
  tracker updates, all `CORE_LOCATION`, the same counts. Denied launch: `G: tracker denied`, `G: tracker completed`,
  `G: denied DENIED`, `G: completed`, no fix. Wrapper tests 12 of 12 and tracker tests 11 of 11 ran on the simulator
  (app-framework job 144763911763, `junit-ran.py --simulator`).
- **The checker's controls bite.** I ran `tools/g-location-check.py --self-test` (19 verdicts as expected) and ran three of its
  controls by hand (too-short background, out-of-order, no background update): each fails with the intended message
  (`the background fixes span 54.540 s, under 150.0 s`, `fix 5 follows fix 3`, `no update in the background`), not by
  accident of another defect.
- **Prompt words.** The `project.yml` string, the `G_PROMPT_WORDS` env in `app.yml` and the words in `RECORD.md` (RECORD -282,
  `records-after-236`) are the same bytes (grep of the one string in each file: 1, 1, 1).
- **No gate loosened.** `git diff origin/app...origin/app-location` on `.github` and `tools`: `app.yml` is additions plus the
  branch list and one path (`tools/g-location-check.py`); no line removed other than the branch list line it replaces;
  `shared.yml` untouched; no existing tool changed; `tools/g-location-check.py` is new. The new steps use `!cancelled()`, so
  they run after an earlier failure rather than hiding behind it.
- **Float conversion.** One place: `IosLocationTracker.kt:51` (`horizontalAccuracyMeters.toFloat()`), and that `Float` is both
  passed to `coreLocationFixTreatment` (`:52`) and stored as `accuracyMeters` (`:61`). D's S3 case (20.000000001) is a test
  (`IosLocationTrackerTest.aDoubleJustAboveTwentyWhoseFloatIsTwentyPassesAndTheAdapterAgreesWithTheRule`) and passed in C.
  Against `shared-fix-rule`'s `CoreLocationFix.kt:35-41`: NaN and negative refused, `<= 20f` passes, floor to the second only when
  passing. Agrees.
- **Threading.** `callbackFlow{}.buffer(UNLIMITED).flowOn(Dispatchers.Main)` (`CoreLocationWrapper.kt:56-77`): the manager is
  made, configured, started and (in `awaitClose`) stopped on the main queue, so delegate calls come on the main thread, and
  the `held` set is only touched there. The buffer fuses into the producer's channel, so `trySend` cannot drop (unlimited);
  `deny()` closes the channel after the denial is queued, so the denial is delivered before completion. Correct.
- **Background configuration, iOS 16+.** `allowsBackgroundLocationUpdates = true` is set only after the status check, with
  `UIBackgroundModes: [location]` in `project.yml` and the built plist checked; `pausesLocationUpdatesAutomatically = false`;
  deployment target 16.0 (`project.yml:9`); `authorizationStatus` (iOS 14) and `sourceInformation` (iOS 15) are both under it.
  `showsBackgroundLocationIndicator` is not set: with When In Use the system shows the blue mark by itself, and the property
  matters only for Always, which the app does not request. Agreed (report section 2).
- **Harness gating.** `MainViewController.kt` starts `LocationRun` only on an exact `g-location` argument; without it no
  manager is created (a second `CoreLocationWrapper` is built only inside `LocationRun.start()` and `IosLocationTracker()`).

## Findings

### Blocking

None.

### Should-fix

**S1. The prompt is never requested, and "not determined" is reported as a denial.** `requestWhenInUseAuthorization` exists
only as an unused companion function (`CoreLocationWrapper.kt:85`); nothing in the app calls it, and a first-launch
`NOT_DETERMINED` becomes `Denied(NOT_DETERMINED)` then `PermissionDenied` (`:50-52`; test
`notDeterminedAtStartIsOneDenialThenCompletion`). That matches Android's tracker and the interface's wording, so it is not a
bug in this branch, but until a screen on iOS asks and then starts a new collection, an iPhone can never record, and the
shared type cannot tell "not asked yet" from "refused" (the wrapper's own event can; the tracker drops the distinction at
`IosLocationTracker.kt:39`). Needs a named owner in the next dispatch (the permission screen), and the first-launch
`LocationTracker.fixes` doc comment ("start a new collection once the grant arrives") applies to it. Not exercised in CI: the
prompt cannot be shown there.

**S2. The real manager's teardown and release are never exercised.** The harness collects forever, and the unit tests use
`FakeManager`, whose `startUpdatingLocation` / `stopUpdatingLocation` only count (`CoreLocationTestDoubles.kt:21-31`). So
nothing runs a real `CLLocationManager` through cancel (`stopUpdatingLocation`, `delegate = null`, removal from `held`). The
test named `anUnheldCollectionSurvivesGarbageCollectionAndIsReleasedAtItsEnd` asserts survival and `stops == 1` but never
checks the manager is collectable after the end (no `GC.collect()` and `ref.value == null` afterwards), so a leak through
`held` (`CoreLocationWrapper.kt:64,72`) would pass. Add that assertion (the control test already shows the pattern), and one
harness run that cancels a real collection and then sees no further `didUpdateLocations` lines.

**S3. The background evidence has no positive control.** The simulator does not suspend a backgrounded app, so 178 background
fixes over 180 s (route step, log lines near 3236-3571) would also appear with `allowsBackgroundLocationUpdates = false` or
without the plist mode. The plist is checked separately and the flag is read from Apple's rules, so the configuration is
probably right, but nothing in CI shows the flag changes behaviour. The report says the simulator cannot show a locked
iPhone; it should also say this run could not have failed on the flag. Either run once with the flag off and show the
same output (so the claim is withdrawn honestly), or leave it to the device check and mark the CI line "not evidence for the
flag".

### Notes

**N1. The harness is compiled into every build.** `LocationRun` and the argument check are in `iosMain`, with no debug guard
(`MainViewController.kt:19`). A release build would run it given the argument; only a launch argument (simctl, a scheme)
can pass one, so not by accident, but "cannot run in a release build" is not true, and CI builds only Debug
(`Debug-iphonesimulator`). It prints coordinates to stdout. Cheap fix: compile it out of release (a `Platform.isDebugBinary`
check, or a Gradle source-set split) when the harness is next touched.

**N2. `Failed` is swallowed by the tracker** (`IosLocationTracker.kt:40-41`): logged, nothing emitted, flow open. I agree
with the choice for transient errors (Android ignores provider status the same way), but a persistent error (for example
`kCLErrorNetwork`, heading errors are irrelevant) leaves a recording silently empty with only a `println`. The interface has no
error value; record that as a gap for the screen, not for this branch.

**N3. Starting in the foreground is not enforced.** The wrapper starts whenever collected. With When In Use, updates started
from the background do not start. Nothing here checks the application state; it holds only because the app's recording
screen will start collection from a button. Worth one line in the recording dispatch.

**N4. Reduced accuracy.** If the user turns off Precise Location, status stays While Using and fixes arrive with kilometre
accuracy; the shared rule then marks them `CORE_LOCATION_COARSE` (may not act), which is the right outcome by accident. No
`accuracyAuthorization` handling, no `NSLocationTemporaryUsageDescriptionDictionary`. Not in the dispatch.

**N5. Not covered end to end:** every simulated fix is 5 m, so the coarse path, the 20 m edge and NaN are unit-tested only
(report says so). `isSimulatedBySoftware` is read by the wrapper but dropped by the tracker (no field in `LocationFix.Update`).
Mid-collection withdrawal is unit-tested only; on a device the system ends the app when the permission changes in Settings.
Two managers run at once in the harness, which shows multiple collectors work (each gets its own manager and its own hold);
no test collects the same `events` flow twice.

**N6. The pin points at an unmerged Forager commit** (`shared/forager.pin`: `7e0ec11e`, `shared-fix-rule`, not in `pre-main`). It
is disclosed in the pin comment; the fetch script verifies the tree (log line 1147). If that Forager branch is rewritten the pin
dies; repin after D merges.

**N7. Skipped gating.** The route and denied steps are conditioned on `env.UDID != ''`; a missing simulator would skip them
rather than fail. Earlier gating steps (simulator boot) fail first, so I found no way to a green run with the G steps absent,
but the condition is the kind that hides one. `app-location` also stays in `app.yml`'s branch list after merge (existing pattern).

## What the test-only manager stand-in hides

It hides: the real `allowsBackgroundLocationUpdates` setter (fatal without the plist mode; recorded only, deliberately, after
run 47239428350), real `stopUpdatingLocation`, and the real manager's asynchronous `locationManagerDidChangeAuthorization`
on assigning the delegate (the tests call it by hand). The harness, with a real manager, shows the second to work (log lines
3121 and 3123, `authorization now WHEN_IN_USE`) and the first by not crashing. The third (teardown) is S2.

## Not checked

No device. I did not rebuild or rerun anything; results are from the job logs named. Section 9 of the builder's report was
not re-derived beyond the numbers above.
