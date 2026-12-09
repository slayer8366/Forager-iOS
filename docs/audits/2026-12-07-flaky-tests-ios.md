# Three flaky iOS tests: pre-build (dispatch `2026-12-07-flaky-tests-ios.md`, RECORD -352)

Branch `ci-flaky` from `origin/app` b347bb1. The owner's word (RECORD -352): "Fix each race, keep strictness (Recommended)".
Every iOS result here is simulator-checked. Each claim carries its file and line, or run and job, or is marked inferred or
unverified. "Read" means seen in a log, artifact or file; "inferred" means reasoned from what was read.

## 1. G's location gate: each manager's first fix is its own

**What fails.** `tools/g-location-check.py route` in app-bundle: "update 1's timestamp 1796468100000 is no raw fix's
timestamp rounded down" (run 47504948461 attempt 1, job 145627009765) and "update 1's timestamp 1796534017000 ..." (run
47604759714 attempt 1, job 145940748226). Both reruns passed (jobs 145919256641, 145974197371).

**Read, from the `g-location` artifacts of those runs** (route-stdout.txt; replayed here with the check as it is on `app`):

| run, attempt | wrapper fix 1 | tracker update 1 | wrapper fix 2 | check |
|---|---|---|---|---|
| 47504948461, 1 | 1796468099916 | 1796468100000 | 1796468109612 | red |
| 47604759714, 1 | 1796534016840 | 1796534017000 | 1796534024368 | red |
| 47504948461, 2 | 1796524451011 | 1796524450000 | 1796524457486 | green ("printed, not matched") |

In all three the two collections have the same count (228/228, 224/224, 220/220), and from the second on, update k is
exactly wrapper fix k rounded down to the second: replaying with fix k paired to update k, the only mismatch in each run is
k = 1. A survey of every app-bundle job among the last 60 app runs that reached the G check (13 jobs) shows the same:
update 1 unmatched in 9 of them, always "from before the wrapper's first fix", never an update after the first.

**Cause.** `LocationRun.start` (app/src/iosMain/.../location/LocationRun.kt:39-63) runs two collections, each with its own
`CLLocationManager`: the tracker's (`IosLocationTracker()`, which makes its own `CoreLocationWrapper`) and the wrapper's.
Each manager is handed its own first location when it starts; after that the simulator feeds both the same route. So the
tracker's update 1 comes from a fix the wrapper's manager was never handed, and whether that fix is older or newer than the
wrapper's first is chance. The check (tools/g-location-check.py:86-100) matches every update against the *wrapper's* fixes
and excuses only the older direction (run a150b42's case); the newer direction fails. This is J's diagnosis
(`docs/audits/2026-12-05-record-screen-ios.md` §12.8), confirmed here on three runs.

**Fix (removes the race; nothing excused).** Match each update against the fix its *own* manager was handed. The harness
prints, for each reading the tracker's manager delivers, a `G: traw <k> <timestamp ms>` line just before the tracker turns
it into an update (the tracker built as `IosLocationTracker(CoreLocationWrapper().events.onEach { ... })`, which is what
its public constructor does, with the print added). The check then requires the same number of `traw` lines as updates,
and update k's timestamp equal to `traw` k's rounded down. The "from before the wrapper's first fix" excuse is removed: it
is no longer needed, so the check is stricter than before, not looser. The comparison with the wrapper's fixes stays as a
printed line, not gating.

**Planted fault.** The tracker rounds the timestamp to the nearest second instead of down (a one-character kind of slip in
`IosLocationTracker.toUpdate`). Predicted red on the route check: "update k's timestamp ... is not traw k's rounded down"
for every fix whose millisecond part is 500 or more. Measured since (section 5): on the plant's own route output the
check as it was on `app` also goes red, but on 3 updates of 214 (a nearest second that happened to be no fix's floor); the
pairing names 114.

**Test-first.** The self-test gets the three runs' shapes (update 1 from a fix the wrapper never saw, both directions) as
cases that must pass, and a control in each where update 1 is not its own `traw` rounded down, which must fail. With the
check as on `app`, the "after the wrapper's first" case fails the self-test: predicted red, locally and in app-bundle's
self-test step.

## 2. `IosRecordingTest`: the barometer's line read before the barometer's job had run

**What fails.** `aRecordingDrivenByFakeFixesIsWrittenToTheDatabaseInBatchesAndEndedOnStop`, IosRecordingTest.kt:120: "the
barometer line, worded for iOS, once (RECORD -311). Expected <[No barometer readings on iOS ...]>, actual <[]>" (app-framework
jobs 146077696277, 146118345415, 146423558589 of runs 47648117459, 47661022118, 47757326214).

**Read, from the test's stdout in those jobs' XML:** in all three failing runs the order is

    RECORDING iosSimulatorArm64 waited for: all 25 fixes taken in and the batch of twenty stored
    IosPressureProvider: no pressure: no altimeter on this device
    RECORDING iosSimulatorArm64 batches: stored before the stop=20, after=25, ... infos=[]

and in the passing run 47757326214 attempt 4 (job 146760120168) the provider's line comes before "waited for". So the
provider did give its `null`, but after the test had finished waiting, and the line never reached the log.

**Cause.** The holder launches the session's three jobs as children of one job on `Dispatchers.Default`
(IosRecording.kt:129-137): the barometer's collector, then the fixes. Launch order is not run order on a multi-threaded
dispatcher. The test waits only for the fixes (IosRecordingTest.kt:109), then stops (line 111); the stop cancels the job
(IosRecording.kt:163). If the barometer's collector has not yet received the provider's `null` and logged
(RecordingSession.launchBarometer at the pin, line 84) when the stop cancels it, the line is never written. Nothing in the
test orders "barometer logged" before "stop"; on a slow runner the fixes win.

**Fix.** The test waits for the barometer's line before it sends the fixes (bounded, as every other wait, at 20 s), then
runs as before. Every assertion is unchanged, including the exact list (the line once, worded for iOS, nothing else) after
the stop. A barometer that never logs still fails, by the wait's timeout; one that logs twice or in Android's words still
fails the equality.

**Test-first.** The rig's pressure provider becomes `IosBarometer`'s readings started 3 s late, which makes the order every
failing run showed happen every run: predicted red with the test as on `app` (the stop comes well within 3 s; the slowest
failing run took 1.5 s for the whole test). Kept with the fix, so the test never again depends on which job starts first.

**Planted fault.** The holder no longer launches the barometer (`session.launchBarometer(this)` removed): a recording with
no barometer job, the very symptom of the race. Predicted red: the wait for the line times out.

## 3. `MapFrameClusterUITests.testALongPressDragMovesTheClusterDown...`: a long press the app saw as shorter than 0.5 s

**What fails.** MapFrameClusterUITests.swift:25, "the cluster did not follow the drag down" (0.0 against 60 ± 3), app-ui
job 146423558631 of run 47757326214 attempt 1. The other four cluster tests passed in that job, including two other
long-press drags.

**Read.**
- The synthesized event (attachment in the `frame-ui` artifact): down at the handle, held 0.80 s, moved 60 pt down by 0.92 s,
  up at 0.92 s. The gesture was sent as written.
- The screen recording of the failing test (frames sampled at 10 per second): the handle shows its pressed state for about
  1.9 s, the cluster never moves, then the pressed state ends. The app showed the press for about twice as long as the
  gesture lasted.
- The runner was slow: that test's launch took 17 s before "Wait for idle", against 4 to 5 s in the passing runs
  (jobs 145940748158, 146118345132, 145974198764), and the job's first test took 22 s to set up its automation session.
- Compose Multiplatform 1.12.2 (gradle/libs.versions.toml:17), foundation `DragGestureDetector.kt`:
  `detectDragGesturesAfterLongPress` starts a drag only if `awaitLongPressOrCancellation` returns a change; that function
  waits `longPressTimeoutMillis` and ends with no long press as soon as it handles a move that leaves the handle's bounds
  (`isOutOfBounds`). On iOS that timeout is 500 ms (ui, `PlatformContext.skiko.kt:276`; no iOS override). The handle is
  `HANDLE_TAP_WIDTH` by `HANDLE_TAP_HEIGHT` (FrameCluster.kt), so a 60 pt move leaves it.

**Cause (inferred from the above; the main thread's stall itself is not in any log).** The test holds 0.8 s, which leaves
0.3 s over Compose's 500 ms. When the app handles the touch late (the main thread busy, as the 17 s launch and the doubled
pressed state suggest), the move out of the handle is handled before the 500 ms timeout fires, so the long press ends
without a drag and the cluster stays where it was. Unverified: what kept the main thread busy.

**Fix.** The cluster tests' long press holds 3 s instead of 0.8 s (one constant for every long-press drag in
MapFrameClusterUITests: `dragHandle` and the two presses in `testADragStopsAtTheStripAndAtTheTabBar`, which have the same
race). Every assertion is unchanged.

**What the longer hold alone would accept, and how it is kept.** The 0.8 s hold also caught, incidentally, a long press
that needs more than 0.8 s (a real fault: a slower long press than iOS's 500 ms). A 3 s hold would no longer catch that. So
the 0.8 s strictness moves to a new Compose test on the simulator (`FrameClusterLongPressTest`, iosTest, `runComposeUiTest`
on the test's own clock, no app launch, no race): a press held 0.8 s on `frame.cluster.minimise`, then a 60 dp move down,
must move the cluster's placement 60 dp down. That test fails for a long press over 0.8 s, deterministically.

**Test-first.** Not possible for the race itself: no way to make the simulator's main thread lag on demand without
changing the app. The new Compose test is written first and is expected green on `app` as it is (it guards, it does not
reproduce).

**Planted fault.** The drag ignores vertical movement (`onDrag` adds only `amount.x`): the same symptom as the race, from
a real fault. Predicted red on the fixed UI test, "the cluster did not follow the drag down", and on the Compose test.

## 3a. A fourth, from the planner (same word, RECORD -352): `IosRecordingAlertTest`'s sundown heads-up on the wall clock

**What fails.** `theHolderBeginsFeedsAndEndsTheWatchSoAWalkOffThePathAlertsAndTheStopTakesItDown`, "Expected
<forager.off-track>, actual <forager.sundown>" (run 47848937554, `app-record-screen` e72d8bb, app-framework job 146732135762;
the test ran at 17:15 UTC).

**Read.**
- The test's stdout in that job: `ALERT holder: id=forager.sundown, ... title=Sunset at 5:55 PM`. The same line and message
  in job 146625286989 (run 47818088448).
- Every app-framework job of the last 100 app runs that ran this test (50 jobs, test start times from the XML): it failed in
  exactly four, at 16:33, 16:44, 17:15 and 17:42 UTC on 2026-12-07 (runs 47812009914, 47818088448, 47834624029,
  47848937554), and passed at every other time, including 16:10 and 18:43 the same day. The two failures with another
  message ("List has more than one element", and the 20 s wait for one request timing out) are what a second request beside
  the off-track one produces: inferred, their stdout does not name the requests.
- The test builds `IosAlerts(center)` (IosRecordingAlertTest.kt:53), whose clock defaults to the wall clock
  (IosAlerts.kt:35); the sundown watch reads it (IosAlerts.kt:63-73). The walk is at 0, 0 with fix times from T0
  (2026-09-21 14:13:20 UTC). Sunset at 0, 0 on 2026-12-07 is about 17:55 UTC (computed here; the alert's own title says
  5:55 PM). The shared rule (DecideSundownAlertUseCase at the pin) posts the heads-up from 30 minutes before the leave-by
  time, which with the walk back unknown (the test attaches no database: "Couldn't read track ... for the walk back") is
  sunset minus the 60-minute default margin (IosSundownPreferences.kt). So the heads-up is due from about 16:25 to 17:55
  UTC every day, which is the failures' window.

**Cause.** A time-of-day dependence, J's reading confirmed: the watches judge the sunset on the wall clock while the walk
is fixed in place and in time, so during 90 minutes each day the sundown watch's heads-up comes first.

**Fix.** The test gives `IosAlerts` the walk's own clock, `CurrentTimeProvider { T0 }`: at 14:13 UTC on T0's day the
heads-up's window at 0, 0 (about 16:26 to 17:56 UTC) is over two hours off, at any wall-clock time. Every assertion is
unchanged. Nothing in the app changes.

**Test-first.** d317f8d sets the clock to 17:00 UTC on T0's day, inside the window: predicted red with the run's message.
It runs on a throwaway branch `ci-flaky-t4` (bec1a8d) where only app-framework runs, to spare three macOS jobs.

**Planted fault.** `IosSundownPreferences` reads the default margin as 60 hours (`* 60`): the turnaround falls days before
the next sunset, so the sundown watch alerts at any time, the race's symptom from a real fault. Predicted red in this test
on the fixed clock (the sundown request where the off-track one is expected, or a second request), and in
IosSundownPreferencesTest.

**Repeated runs.** Added to the app-framework loop (20 fresh runs). They show no new flake; they cannot show the window,
since a run lands in it only if it starts between about 16:25 and 17:55 UTC. The fixed clock is what removes it.

## 3b. A fifth, from the planner: `testADragStopsAtTheStripAndAtTheTabBar`, "the cluster stopped short"

**What fails.** MapFrameClusterUITests.swift:61, 517 not greater than 772 (night mode's T run 47834530511, app-ui job
146681796460).

**Read.** The probe at the failure: clusterTop 357, clusterBottom 517, tabTop 776. The cluster's centre is 437, the
handle's own y in the synthesized press, so the cluster had not moved at all: the reset placement. The press was the test's
first gesture, 2.7 s after the frame's probe appeared, after a launch of 21 s ("Launch" at 4.62 s, idle at 26.00 s), against
4 to 5 s in calm runs; "Synthesize event" took 2.7 s for a 0.8 s hold and a 431 pt drag.

**Cause.** The same as section 3 (inferred from the same evidence, the recording not decoded for this run): the 0.8 s hold
with a late main thread, so the long press ended without a drag. **Fix:** already in C (b34ad6c): both presses in this
test use `clusterLongPressHold`, 3 s. **Plant:** the cluster plant (the drag ignores vertical movement) turns it red the
same way, the cluster left at 517.

## 3c. A sixth, from the planner: A2-2's colour check on `after-a2-local.png`

**What fails.** app-bundle job 146681796632 of run 47834530511: "0/2530188 pixels within 8 of 0000FF"; the most common
colour is FFFFFF on every pixel of the band.

**Read.**
- The screenshot (the `a1-3-simulator` artifact): a white screen with the status bar, nothing else.
- The app's stdout: "A2: style loaded", then "A2: map idle"; its stderr: "Rendered the first map frame with Metal ...
  physical=1206x2622" at 15:44:59.476. The screenshot was written at 15:45:15, 16 s later.
- The simulator log for that process: the scene became active and key, deactivation reasons fell to 0, then the first
  map frame; no termination, no second launch, no alert.
- Of the 16 app-bundle jobs in the last 60 app runs that reached this check, it failed once (this one); the other 15 were
  2530188/2530188.

**Cause: not found.** The logs show the map rendered and the app in front, and a white screen photographed 16 s later.
Whether the map's frame reached the screen late, or never, is not in any log. Per Forager's CLAUDE.md (more data, not a
third hypothesis) and the dispatch (no loosening): no fix, and no retry of the gate. **Instead (124977a), data:** when the
check fails, the step takes a second screenshot 10 s later and prints its colour, not gating; the job still fails on the
first. The next failure then tells a late frame from one never shown. **Plant:** none; there is nothing fixed to plant
against. Unverified: everything about the cause.

## 4. Runs, and what repeated runs can show

T (test-first, "predicted red"), C (the fixes), one plant commit on `ci-flaky-plant` with the three planted faults (their reds
are told apart by test name and message: the route check in app-bundle, IosRecordingTest in app-framework, the cluster UI
test in app-ui). The repeated runs go on a throwaway branch whose `app.yml` loops only the three: the route launch and check
several times in one app-bundle job, IosRecordingTest repeatedly in app-framework, and the cluster tests with
`-test-iterations` in app-ui; the counts are in section 5. A repeated green on a calm runner shows less than it seems for
races that need a slow runner (2 and 3): the 3 s barometer delay (2) makes the losing order happen every run, so that one is
shown under the failing condition; the cluster test (3) is not, and its repeated greens are evidence of no new flake, not
proof against a slower runner.

`app.yml` gets `ci-flaky` and `ci-flaky-plant` in its branch list, so pushes run it.

## 5. Runs (simulator-checked where a macOS job ran; read 2026-12-08)

Every macOS job here is "simulator-checked". From 2026-12-08 `app` runs its macOS jobs on macos-15 (RECORD -357); this
branch's earlier pushes asked for macos-26 and mostly never got a runner. Those runs, and runs a later commit made stale,
were cancelled by me, on my own branches only: 47895293682, 47895530638, 47895595130, 47895820387, 47899116580,
47899209257, 47899246371, 47912013123, 47912374771, 47912017229 (the last after some of its jobs had run; read below).

### 5.1 Read

| Run | Commit | Job | Result |
|---|---|---|---|
| 47899274963 (`ci-flaky-t4`) | bec1a8d, T for the fourth | app-framework | **IosRecordingAlertTest red as predicted**: "Expected <forager.off-track>, actual <forager.sundown>" with the clock at 17:00 UTC. Also FrameClusterLongPressTest red, 30 dp of 60: not predicted; section 5.2 |
| 47912017229 (`ci-flaky-plant`, macos-26) | 8f37580, the four plants on 706884e | app-bundle | **G plant red as predicted**, the route check the failing step: "update k's timestamp ... is not tracker reading k's ... rounded down" on 124 of 225 updates (e.g. update 100: 1796697819000 against 1796697818682) |
| same | same | app-framework | **IosRecordingTest red as predicted**: "Timed out waiting for 20000 ms" (the wait for the barometer's line, no barometer job). **IosRecordingAlertTest red as predicted**: "Expected <forager.off-track>, actual <forager.sundown>" on the fixed clock (the 60-hour margin). **FrameClusterLongPressTest's 0.8 s case red**, 0.0 dp (the drag ignores vertical movement). The plants' other reds, each its own: IosLocationTrackerTest (6 cases, timestamps a second late or rounded, the nearest-second plant), IosSundownPreferencesTest ("Expected <60>, actual <3600>") |
| same | same | app-ui | cancelled by me before it ran: the cluster plant's UI red is not read yet |
| 47975794014 (`ci-flaky-plant`, macos-15) | 39c7bf9, the four plants on 16d6ff3 | app-bundle | **G plant red again**, 114 of 214 updates; the other jobs still queued |
| 47912020938 (`ci-flaky-repeat`, macos-26) | 7e96344, repeats on 706884e | app-bundle | **G route 5 times, all green**: the new pairing, no race excuse, five launches |
| same | same | app-ui | the full UI suite green with the 3 s hold (16 tests, 0 failures, light; the dark one green). The repeat step itself did not run: '-retry-tests-on-failure NO' is not a valid flag ("Unknown build action 'NO'"); fixed in 2fa0f1b |
| same | same | app-framework | IosRecordingTest and IosRecordingAlertTest green in every one of the repeats; FrameClusterLongPressTest's 0.8 s case red in every one, 30.0 dp, its 0.3 s control green at 0.0 dp; section 5.2 |

The old check replayed on the macos-15 plant's route output (`g-location` artifact of 47975794014): red too, on 3 updates
of 214; the new check names 114.

### 5.2 FrameClusterLongPressTest: a fault in the new test, not in the app

- 47899274963: one injection with the hold as event time; 30 dp of 60.
- 706884e: the clock driven by hand, the hold as one clock advance; run 47912020938: still 30.0 dp, the same on every
  repeat, and the 0.3 s control exactly 0.0. A deterministic half is not a race: inferred, the touch injection's density
  is half the composition's (the cluster divides by `LocalDensity`). 16d6ff3 moves in the composition's own pixels and
  prints both densities. **Not yet run** (47975675793 queued): if it is still 30 dp, the cause is something else and the
  printed densities will say whether density was it.
- The UI tests do not depend on this: their 3 s hold is green in 47912020938.

### 5.3 Not yet read (queued for macOS 15 runners when this was written)

| Run | Commit | Waits to show |
|---|---|---|
| 47975675793 (`ci-flaky`) | 16d6ff3, C with origin/app | green on app-framework and app-bundle (app-ui and app-release-device run only in the full check now) |
| 47975697299 (`ci-flaky-t`) | 1bcb97f, bec3b96 on macOS 15 | T's reds: G self-test on four cases, IosRecordingTest's barometer line |
| 47975794014 (`ci-flaky-plant`) | 39c7bf9 | app-framework and app-ui: the plants' reds on 16d6ff3, the cluster UI tests red (testADragStops at 517 included) |
| 47991297655 (`ci-flaky-repeat`) | 2fa0f1b | the three classes 20 times, G 5 times, the cluster long-press UI tests 10 iterations each |

Then `full.yml` on `ci-flaky`'s final head, once 47975675793 is green.

## 6. `ci-flaky-proven`: what is in, what is out (planner, 2026-12-08)

From `app` 2a9a840, the fixes that held in their repeats, nothing else. None of the four files had changed on `app` since
this work began (b347bb1), so each is `ci-flaky`'s version as it stands.

**In:**
- G (section 1): `LocationRun.kt` (the tracker's own readings printed as `G: traw`) and `tools/g-location-check.py` (update k
  paired with tracker reading k, the race excuse removed, the self-test's race cases and controls). Evidence: T red on its
  four self-test cases (47975697299, app-bundle); the plant red on 114 of 214 updates (47975794014) and 124 of 225
  (47912017229); 5 of 5 route launches green in each repeat run (47912020938, 47991297655).
- The barometer line (section 2): `IosRecordingTest.kt`, the real barometer started 3 s late and the wait for its line.
  Evidence: T red with the line empty (47975697299); the plant (no barometer job) red by the wait's timeout (47912017229);
  IosRecordingTest passed 20 of 20 in the repeat step of 47991297655 (and every repeat of 47912020938), though that
  app-framework job failed overall, on FrameClusterLongPressTest, which is not on this branch.
- The sundown clock (section 3a): `IosRecordingAlertTest.kt`, the watches on the walk's own clock. Evidence: T red with the
  clock in the window (47899274963); the plant (60-hour margin) red on the fixed clock, "Expected <forager.off-track>,
  actual <forager.sundown>" (47912017229; again in 47975794014). IosRecordingAlertTest also passed 20 of 20 in the repeat
  step of 47991297655 (that job failed overall on FrameClusterLongPressTest, not on this branch), but those repeats ran at
  about 08:25 to 08:30 UTC, outside the 16:25 to 17:55 UTC sundown window, so they are no evidence for the sundown cause or
  its fix; the evidence is the T run and the plant above. (Corrected after review, RECORD -365.)
- This report.

**Out (they stay on `ci-flaky`):**
- `FrameClusterLongPressTest` (new) and its line in app.yml's class gate: its 0.8 s case is still red on `ci-flaky` from a
  fault in the test itself (section 7).
- The 3 s long-press hold (`clusterLongPressHold` in FrameUITestSupport.swift, its uses in MapFrameClusterUITests.swift and
  MapFrameLayoutUITests.swift): it held 10 of 10 iterations on each of the four tests in 47991297655 and in two full UI
  suites, but it goes with the Compose test, which keeps the 0.8 s strictness the longer hold gives up; one without the
  other would loosen. So the third and fifth tests (sections 3, 3b) are not fixed here.
- The A2-2 second screenshot (section 3c): data, not a fix.
- app.yml: no change here (`app`'s branch patterns already run this branch).

## 7. The two notifications in the alert test: a test race, not a duplicate alert

The reviewer's question: when `IosRecordingAlertTest` saw two notifications, did something in the test race, or can the
product post a duplicate off-track alert?

**Two different cases, neither a duplicate off-track alert from the product.**

1. **Dec 7 and 8, the sundown heads-up beside the off-track alert** (runs 47812009914 "List has more than one element" at
   IosRecordingAlertTest.kt:85 as it is on `app`, 47834624029 a 20 s timeout, `app`'s own 48117676526 at 2a9a840 a 20 s timeout at 17:30 UTC;
   and, with the sundown request first, 47818088448, 47848937554 and 48117992852 at 17:32 UTC). What raced: the run's wall
   clock against sunset at the test's 0, 0. The second request was the sundown watch's heads-up, a different notification
   (`SUNDOWN_NOTIFICATION_IDENTIFIER`, Step2Notifications.kt:12, posted by IosAlertDelivery.kt:61) posted correctly for the wall-clock time the test
   gave it (IosAlerts.kt:35, the default clock). The failures with "more than one element" and the timeout do not print the
   requests' identifiers; that the second was the sundown one there is inferred from every such failure falling between
   16:25 and 17:55 UTC and from the failures in the same window that do print it ("id=forager.sundown ... Sunset at
   5:55 PM"). The fix changed **only the test**: it gives `IosAlerts` the walk's own clock (IosRecordingAlertTest.kt:53 on `app`, :58 here).
2. **Dec 5, two off-track requests** (run 47491291838, `app-off-track-alert` d995d02: "Expected <1>, actual <2>" on the
   final count, both requests `forager.off-track`). What raced: the test tapped Return while the walk out was still being
   taken in, so the path at Return was only part of the walk; the later walk-out points were judged against that part, a
   stray, back on the path (which re-arms), then the planned stray: two strays, two posts. J fixed it in the test (3f53603:
   Return once, after the watch has measured the last point of the walk out; the comment at IosRecordingAlertTest.kt:74 on `app`).
   The product behaved as designed: one post per stray (IosOffTrackAlertTest.kt:93, "once per stray: no second request
   over 80 s off the path"), a second stray after re-arming posts again (:101-114), and every off-track post uses one
   identifier, so on an iPhone a second replaces the first rather than stacking (IosAlertDelivery.kt:11-12, :105).

So the product does not post a duplicate off-track alert for one stray; it posts again only for a second stray, replacing
the first. Neither fix touched the app's product paths: the alert fix is a test change, and the G fix's `LocationRun.kt` is
harness code in iosMain, reachable only by the `g-location` launch argument (MainViewController.kt:35), with the check in
tools/. (Corrected after review, RECORD -365: an earlier wording said "no product code".)

## 8. The cluster test on `ci-flaky`, run 48063000753 (51a9691, one move a frame)

Read before any fourth attempt. Densities 1.0 and 1.0. The 0.3 s control: 0.0 after every move. The 0.8 s case, offset
after each 10 dp move: 10, 10, 20, 20, 30, 30. The drag takes every other move. So the third guess (the handle left behind
between moves of one injection) is wrong too: with a frame between moves, half the moves still count. What it shows: after a
move that moved the cluster, the next move adds nothing; after one that did not, the next adds 10. Inferred, not verified:
the drag's `positionChange()` is in the handle's own coordinates, and the handle moves with the cluster (the drag modifier
sits inside the box that `shownOffsetPx` offsets, FrameCluster.kt:134 and :186 at `app` 2a9a840), so the move after the cluster has
moved by 10 reads as no change. Why real touches in the UI tests move it the full 60 pt (10 of 10) is not explained by this
and not known. Three wrong guesses on this test; no fourth fix until that is settled, and nothing of it is in
`ci-flaky-proven`.
