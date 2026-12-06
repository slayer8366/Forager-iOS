# Review: K on iOS, the off-track alert (`app-off-track-alert`)

Independent review of `app-off-track-alert` (head 452b240; code head a4492f2) against `app` (3df98a6). Read: the dispatch
`2026-12-05-off-track-alert-ios`; RECORD -305, -306, -311, -313, -317, -319, -321, -323 (on `records-after-236`); the report
`docs/audits/2026-12-05-off-track-alert-ios.md`, sections 1 to 3.4; K's eight source files and five test files; Android's
alert path at Forager `origin/pre-main` (`TrackRecordingService.kt`, `AndroidAlertDelivery.kt`, `ReturnWatch.kt`,
`AlertDelivery.kt`, `strings.xml`). CI logs read for the runs named in 5. Marked **(unverified)** where I could not see it.

**Verdict: nothing blocking.** Two should-fix items (S1 is a real bug in waiting; S2 is small), seven notes, and the
merge-order item the dispatch asked about (M1).

## Graded findings

### Blocking

None.

### Should-fix

**S1. `installAtLaunch()` clears the off-track alert every time it runs, and it is not guarded to run once.**
`IosAlerts.kt:30-33` sets the delegate and calls `clearLeftAlerts()`, which removes the delivered and pending
`forager.off-track` (`IosAlertDelivery.kt:45-49`). RECORD -319 puts the call at the top of `MainViewController()`
(`MainViewController.kt:21`). That function is called from `makeUIViewController` (`ForagerApp.swift:19`), which SwiftUI
runs again whenever it rebuilds the representable (a new scene or window, a scene reconnect). Each rebuild would delete a
live off-track alert in the middle of a recording, and re-set the delegate. The report's and the doc comment's premise is
"once, at the app's start" (`IosAlerts.kt:27`), but nothing enforces it. The test (`IosForegroundAlertTest.kt:34-43`)
calls it once, so it cannot see this. Fix: a once-per-process flag inside `installAtLaunch()` (the clear only the first
time), or clear only when `IosRecording` reports no recording. Add a test that calls it twice and expects one clear.
Related, for the planner (see N2): SwiftUI is past `didFinishLaunching` when that code runs.

**S2. The drop is one condition for two cases, and its log line and its test say the wrong thing for one of them.**
`IosAlertDelivery.kt:35-38` drops `kind != OFF_TRACK || overridesSilence`, with one message, "the X alert ... is not built
on iOS". For OFF_TRACK with `overridesSilence = true` the kind *is* built; only the flag is refused. Android's own off-track
alert is `overridesSilence = false` (`ReturnWatch.kt`, the `Alert(kind = OFF_TRACK, overridesSilence = false)` call), so it
cannot happen today, but `IosNotificationFactsTest.kt:64-76` pins it as "posts nothing and says not built". That test is
what step 2 must rewrite (4 below). Fix now, cheaply: split the two branches, give each its own words, and keep the test's
off-track case separate from the two unbuilt kinds, so step 2's change is one test, not an edit to a mixed one.

### Notes

**N1. Strings are copied, not pinned.** The title and body are equal to Android's character for character: Android
`strings.xml:31` "Off track"; `:32` "You\'re far from the trail and your track. The line on the map shows the way back."
(the backslash is Android's XML escape) against `IosAlertDelivery.kt:15-16`. The test (`IosOffTrackAlertTest.kt:239-240`)
repeats the literals. Nothing in CI holds either to Android's file, so an Android edit would not turn iOS red. The strings
are in Android's `app/`, not `:shared`, so this is as pinned as the dispatch allowed; say so in the pin notes.

**N2. Delegate set after launch.** Apple asks for the delegate to be set before `didFinishLaunching` returns, so a
notification response that launched the app reaches it. Here it is set from the SwiftUI view-controller factory
(`ForagerApp.swift:19`), later than that. For K's willPresent it makes no difference (nothing is delivered before a
recording). Step 2's taps and Back by's actions (RECORD -321) need the response of a cold start; set the delegate in the
`App`'s `init()` or an app-delegate adaptor then. **(unverified on a device)**

**N3. `fixes` has no replay.** `IosRecordingWatches.kt:36-48`: `extraBufferCapacity = 64`, `DROP_OLDEST`, replay 0.
Suited to the dot and the way back, which want the newest fix and never a stale one; a slow collector loses the oldest
and never blocks the session. The cost: a collector that (re)joins mid-recording (a tab or composition change, the app
returning to the front) sees nothing until the next fix. G sets `distanceFilter = kCLDistanceFilterNone`, best accuracy,
no auto-pause (`CoreLocationWrapper.kt:59-63`), so about a second **(unverified; a phone, not the simulator)**. If J finds
a visible gap, `replay = 1` with a `resetReplayCache()` in `end` fixes it, and `LocationFix.Update` carries its timestamp
for a staleness test. `tryEmit` with no collector returns at once and drops, so a recording nobody watches costs one
object per fix.

**N4. `close()` does not end the watch.** `IosRecording.close()` (`IosRecording.kt`, "call [stop] first") leaves the
global `IosAlerts.shared.watches` begun and `publishing = true`. Only a process that builds a second holder sees it; a stop
before close is the stated rule. Cheap to make `close()` call `watches.end(running.trackId)` if a recording is running.

**N5. No way-home trail on iOS.** `IosAlerts.kt:12-14` keeps `wayHomeTrail = { null }` and `isReminderOn = { true }`.
`isReminderOn` true is the safe default (the alert is on, as Android's setting's own default; `ReturnWatch.kt`, the
"Defaults to on" comment). `wayHomeTrail` null means a line the app shows that leaves the walked path is not counted as on
course; today iOS draws the way back along the path walked, so no false alert is expected, but when J or a later step
draws a shortcut or a dotted way back, wire a `wayHomeTrail` or the walker following the app's own line will be alerted
(Android's `ReturnWatch.kt` 100-130 comment explains the case).

**N6. The tests cannot reach the production centre or the delegate.** `SystemNotificationCenter` and
`ForegroundAlertPresenter.userNotificationCenter` (`ForegroundAlertPresenter.kt:30-34`) are untested, as the report says
(1.8): the test executable has no app bundle and `UNNotification` cannot be made. What is tested is the pure
`foregroundPresentationOptions` (`:17-22`) and that the launch call hands the centre the alerts' own presenter
(`IosForegroundAlertTest.kt:40`). The one line of glue (the identifier read from `request.identifier`) is read, not run.
Also unrun: that adding a request with the same identifier replaces a delivered one in the list and sounds again. Both need
the first iPhone walk **(unverified)**.

**N7. Report and commit hygiene.** The merge commit 7e76cb0 carries git's "# Conflicts" lines above its trailer (report 3.3
says so). The first attempt of the plant run failed on `fetchForagerShared` ("could not read Username"), rerun once; the
same fetch of the Forager pin by CI is a standing dependency, not K's. T run 47598000191's own log shows the same
`fetchForagerShared` line failing once before its test step ran; the tests then ran and the run ended red for the right
reason (5).

### Merge-order

**M1. The launch call is still open.** Nothing on this branch calls `IosAlerts.shared.installAtLaunch()` (a search of
`app/src` and `iosApp` finds it only in `IosAlerts.kt`, the presenter's comment and the test). Without it the delegate is
never set, iOS shows nothing with Forager on screen, and a left alert is never cleared at launch. RECORD -319 gives the
call to `MainViewController()`, the frame coder's file. The off-track notification itself still posts and shows with the
app in the background, so recording is not broken; the O2 banner is missing. Merge `app-map-frame` (or add the line) with
or before this branch, and fix S1 before the line is added.

## Per question

### 1. The owner's rulings, exactly

- **Ordinary interruption (-305 Q6, -317).** `IosAlertDelivery.kt:58` sets `UNNotificationInterruptionLevelActive`. No
  Time Sensitive or Critical anywhere in `app/src/iosMain`, `iosApp` (searched; no entitlement). The simulator tests read
  `level=...Active` back from the real request (CI log, 5).
- **Banner and sound on screen (-317 O2).** `ForegroundAlertPresenter.kt:17-22`: Banner or Sound or List (26) for
  `forager.off-track`, `0uL` for anything else. The request carries the default sound (`IosAlertDelivery.kt:57`), asserted
  at `IosOffTrackAlertTest.kt:242`. Delegate set only through `installAtLaunch` (M1).
- **No app haptics.** None in `app/src/iosMain` (searched). The system plays the default sound's own vibration by the
  person's settings; that is the system's, not the app's.
- **No Focus prompt.** No Focus API used (searched). The only prompt is `requestNotificationPermission`
  (`IosNotificationFacts.kt:79-87`): alert and sound, nothing provisional or critical, for J to call at the first Record
  (-305 Q4).
- **Follow Android on clearing.** Back on the path takes nothing down (`IosOffTrackAlertTest.kt:110-111` asserts empty
  removals); the end of the recording removes delivered and pending (`IosRecordingWatches.kt:63`, the end for the watch's
  own track only), as Android's `cancelRecordingAlerts` (`AndroidAlertDelivery.kt:286-293`, `stopRecording` 388-395).
  Clearing at launch matches Android's `ForagerApplication` (`clearStaleRecordingAlerts`), with S1's caveat.
- **Replaced, not stacked.** One identifier (`IosAlertDelivery.kt:12`), as Android's single id 1002
  (`AndroidAlertDelivery.kt:191`). The request is made twice with the same identifier (log line, 5); that iOS then
  replaces the shown one is Apple's documented behaviour, not run here (N6).
- **Title and body**: equal to Android's (N1).

### 2. Listener order and `ReturnWatch`

Android's service: `returnWatch.begin` before the job launches (`TrackRecordingService.kt:185`), fixes into the watches,
and in `stopRecording` cancel the job, `returnWatch.end`, `cancelRecordingAlerts`, then the flush (381-401). iOS: `begin`
before the session's jobs (`IosRecording.kt`, the new call before `scope.launch`), the listener the session calls
(`listener = watches`), and `stopLocked`: cancel, **join**, `watches.end`, `flush`, end the track. Same order; the join is
stricter than Android's, which never joins, and means no fix can reach the watch after `end` or re-post the alert after it
is removed. `returnOnFix` and `returnOnKeptPoint` forward unchanged to `ReturnWatch.onFix` and `onKeptPoint`; guarding a
throwing watch is the shared session's, covered by the shared `RecordingSessionFixOrderTest` (`throwing = setOf("returnOnFix",
...)`). `ReturnWatch.end(trackId)` ignores another track's id, and the wrapper's `wasFor` check (`:60`) keeps the removal
and `publishing` in line with it (tested, `IosOffTrackAlertTest.kt:124-126`). The halt path (permission lost) goes through
`haltFor` to the same `stopLocked`. Defaults: N5; `isReminderOn` on is safe. Android also calls `returnWatch.end(null)` in
`onDestroy`; iOS has no equivalent, and a process that dies leaves its alert, which the launch clear takes down (S1).

### 3. Threading and memory

- The delegate: `ForegroundAlertPresenter` is an `NSObject` subclass held by `IosAlerts.presenter`
  (`IosAlerts.kt:24`), which is held by `IosAlerts.shared`, a `by lazy` in the companion (`:40`), so a strong Kotlin
  reference outlives the centre's weak one for the process. `UNUserNotificationCenter.delegate` is weak (`setDelegate`
  doc, `NotificationCenterPort.kt:23`). The test asserts the centre receives the alerts' own presenter. No leak found.
- `IosAlerts.shared` is built lazily on first use; `IosRecording`'s secondary constructor touches it
  (`IosRecording.kt:71`), but building does not touch the centre (`SystemNotificationCenter.center` is a getter, `:29`), so
  it is safe off the main thread. `by lazy` is synchronised by default.
- Callbacks: the centre's completion blocks (`add`, `settings`, `requestAuthorization`) arrive on its own queue; the add
  callback only logs; the two suspend functions resume a continuation once (`IosNotificationFacts.kt:60-73, 82-86`), safe on
  any thread. `IosAlertDelivery` holds no state. The `ReturnWatch` is internally synchronised.
- `publishing` is `@Volatile` (`IosRecordingWatches.kt:41`), written by `begin`/`end` (the holder's lock, one thread at a
  time) and read on the fix thread. `end` clears it before `ReturnWatch.end`; and the join means no fix is in flight.
  No race found.
- Flow semantics: N3.

### 4. The drop, and what step 2 needs

`IosAlertDelivery.kt:34-38` drops, with a `WARN ... not built on iOS; nothing posted.` line through `log` (default
`println`), any alert that is not OFF_TRACK or has `overridesSilence = true`. It is logged (`IosNotificationFactsTest.kt:64-76`
asserts three lines; the CI log shows them: SUNSET, BACK_BY and OFF_TRACK, each "overridesSilence=true ... not built"). RECORD
-321 wants the flag mapped to an ordinary notification, never a drop. Step 2 needs:
1. Remove `|| alert.overridesSilence` from the guard (S2), and map the flag to nothing: an ordinary request (Active).
2. A request builder per kind, with Android's words (the sundown alerts' and Back by's strings, in Forager `strings.xml`),
   a distinct identifier each (Android's 1003 and 1004), the default sound.
3. `foregroundPresentationOptions` (`ForegroundAlertPresenter.kt:17-22`) answers `0uL` for any identifier but
   off-track: the new identifiers must be added, or the on-screen banner (O2) will not show for them. The same-named test
   (`IosForegroundAlertTest.kt:29`) uses a made-up identifier, so it will stay green.
4. `removeRecordingAlerts` (`:45-49`) lists only the off-track id; add the sundown and Back by ids (Android's
   `cancelRecordingAlerts` clears all three).
5. Back by is scheduled ahead (-321 Q2): `UNTimeIntervalNotificationTrigger` or calendar trigger requests, removed pending
   when cancelled; the "no trigger" assertion (`IosOffTrackAlertTest.kt:243`) stays true for off-track only.
6. A `didReceive` response handler for taps and Back by's actions on the same delegate (N2), and the tests for
   `IosNotificationFactsTest.kt:64-76` rewritten (S2).
7. Keep the level Active: -321 Q3 "Ordinary" and -317 reject Time Sensitive and Critical.

### 5. Tests and runs

All read from the CI logs (job logs for the run ids). Suite: 71 simulator tests on the head.
- **a4492f2, app 47598437370 (attempt 1): success**, all four jobs. ALERT lines: one request, `level=...Active, sound=true,
  trigger=null`, title and body as Android's; second stray `[forager.off-track, forager.off-track]`; end and stop `removed
  delivered=[[forager.off-track]], pending=[[forager.off-track]]`; `session: raw=14, kept=12, requests=1`; FIXES listener
  `[20000:CORE_LOCATION, 30000:CORE_LOCATION_COARSE, 40000:CORE_LOCATION]`; holder `[0.001,10000,...,0.003,30000,...]`.
- **shared 47598000165 on b126996: success** (shared-ios, shared-linux). a4492f2 touches only `app/src/iosMain`, outside
  shared's paths, so shared not rerunning on it is expected.
- **T, app 47598000191 on b126996: red**, 71 tests, 2 failed, both `IosRecordingFixesTest` (the listener test and the
  holder test), as the report predicts. The other 69 green. This is the failing-first for the flow.
- **Plant, app 47598439661, attempt 2 (f8e5978, publish outside begin/end): red**, 71 tests, 1 failed:
  `theListenerPublishesEachRawFixBetweenBeginAndEndAndNoneOutside`; the plant is a one-line diff in
  `IosRecordingWatches.kt` (`if (publishing)` removed; verified by `git diff` against the branch). It shows the guard is
  tested. The holder test stays green by design, because no fix reaches the listener once the job is cancelled; that
  means the *holder-level* "none after stop" assertion is held only by the join, not by a plant of its own.
- **Time Sensitive plant, app 47494722746 (df50b5e): red**, 51 tests, 4 failed, every one a level assertion
  (`IosOffTrackAlertTest` x3, `IosRecordingAlertTest`), as the report says.
- **Sound-dropped plant, app 47504867812 (8afbda6): red**, 54 tests, 1 failed:
  `theOffTrackAlertShowsAsABannerWithSoundAndStaysInTheListWithForagerOnScreen`, `Expected <26>, actual <24>`. Note what it
  plants: the *foreground options* lose sound. A request *without* its sound would be caught by
  `IosOffTrackAlertTest.kt:242`, but no plant shows that.
- **Earlier green, app 47505771845 (7e76cb0)**, 69 tests, 0 failed, with shared 47505771846 and brouter 47505771855
  (`success` by the run summaries; I read the app job's log, not the other two).
- **Tests are meaningful**: the offtrack tests drive the real shared `ReturnWatch` and `OffTrackJudge` through the real
  `RecordingSession` and `IosLocationTracker`, and read the real `UNNotificationRequest` fields; the T run's reds were
  "request not made", not a compile error. Weak spots: N6 and one more: no test shows `end` precedes the flush (the
  order is read from the code, `IosRecording.kt`, not asserted).

### 6. The launch call

M1. Not called; `-319` assigns it to `MainViewController()`. Until it is, no banner or sound on screen and no clear at launch.

## For the owner

Nothing needs a ruling. For the planner: S1's fix is a choice between a once-flag and a "no recording running" test
(either keeps -319's "call it first in `MainViewController()`"); N2 (delegate before launch finishes) belongs with step 2's
taps; N3 (replay) is for J to ask for if its dot shows a gap.
