# Step 2 on iOS, part 1: the sundown and Back-by alerts, scheduled Back by, and taps

Dispatch `docs/dispatches/2026-12-05-step2-alerts-ios.md` (on `records-after-236`; RECORD -326). Record: RECORD -317, -321,
-323, -324, -325, -326; Forager RECORD -2302, -2304. Branch `app-step2-alerts` from `origin/app` at 9be619d. Android read
at Forager `pre-main` 5ab4ed49f (PR #532), the commit the pins move to. The designer's proposal: `docs/design/2026-12-05-ios-step2-sundown-backby.md`
on `design-s2` (cb93622). K's report: `docs/audits/2026-12-05-off-track-alert-ios.md` (merged in 9be619d).

## 1. Pre-build, written before any code

### 1.1 The owner's words this rests on

- -317: sundown's three and Back by "With step 2, ordinary (Recommended)".
- -321: Q2 **"Schedule Back by ahead (Recommended)"** (Back by handed to iOS when set; sundown alerts live while
  recording); Q3 **"Ordinary (your ruling)"**; Q9 **"Actions + tap opens sheet (Recommended)"**; Q11 **"Say so
  (Recommended)"** (N3's words, -323).
- -323: W6, W7 widened and N3 "Notifications are off for Forager, so your Back by alert won't reach you. Turn them on in
  Settings." (the screen's to show; the fact it needs, notifications off, is K's `NotificationAuthorization`, unchanged).
- Forager -2302: "Pick a time" stays in Android; the iPhone needs its own rule.

### 1.2 Android's paths, line by line (Forager 5ab4ed49f)

`S` is `shared/src/commonMain/kotlin/com/zynergylabs/forager/app/domain`, `A` is `app/src/main/java/com/zynergylabs/forager/app`.

**Who drives the watches.** `AppContainer` (`A/AppContainer.kt:573` to `:599`) holds one `SundownWatch` and one
`BackByWatch`, each with the shared `AlertDelivery`, the clock, the track and waypoint reads, `isReturning =
returnWatch::arrivalJudgedFor`, an `ErrorLog` and the `WakeUpAlarms`; the sundown watch also the
`SundownPreferencesRepository`, the last known location and the way home. `TrackRecordingService` begins both at a
recording's start, hands them every raw fix (`sundownOnFix`, `backByOnFix`, which answer "evaluate now"), runs each on its
own 15 s loop (`SUNDOWN_TICK_MILLIS`, `BACK_BY_TICK_MILLIS`, `:511`, `:514`), and ends both at the stop and in `onDestroy`.

**The sundown alerts** (`S/SundownWatch.kt`, `S/DecideSundownAlertUseCase.kt`):
- Kinds `HEADS_UP` (30 min before leave-by), `LEAVE_BY`, `SUNSET`; each once per recording; if several are due, only the
  latest. Built with `overridesSilence = true` (`SundownWatch.kt:347`).
- Words (`app/src/main/res/values/strings.xml:20` to `:29`; `A/alert/AndroidAlertDelivery.kt:369` to `:409`): heads-up and
  leave-by titled "Sunset at %1$s"; text by the walk back: about ("The walk back the way you came is about %1$s. To finish
  it before dark, start by %2$s."), at least ("The walk back is at least %1$s. To finish it before dark, start by %2$s at the
  latest."), their "now" forms when the start-by minute is already gone ("… Start back now to finish before dark."), and
  unknown ("The walk back is unknown."). Sunset: "The sun has set" / "Light is going now.". Clock times in the phone's
  12/24-hour setting; walking times rounded up to the minute ("45 min", "1 h", "1 h 30").
- One id for all three (`SUNDOWN_NOTIFICATION_ID = 1003`, `:302`), so each replaces the last. Auto-cancel on tap; no tap
  action. Three long buzzes, alarm usage.
- Gated by "Sundown alerts" (`getAlertsEnabled`, default on); the line is not gated. Nothing more after the walker, having
  tapped Return, reaches the start.
- Wake-up: `alarms.schedule(WakeUpAlarm.SUNDOWN, nextDue)` and `cancel` (`SundownWatch.kt:378`, `:396`).

**Back by** (`S/BackByWatch.kt`, `S/BackBy.kt`):
- Set while recording only (the screen calls `set`/`clear` through `BackByControl`); `+1 h`, `+2 h`, `+3 h` from now, or
  a picked clock time, not later than now meaning tomorrow (`A/domain/BackByAt.kt:13`, `backByAtFor`, Android's own, -2302).
- One alert when the time passes, kind `BACK_BY`, `overridesSilence = true` (`BackByWatch.kt:227`): title only, "You
  planned to be back by %1$s" (`strings.xml:16`), actions "I'm back" and "+30 min" (`:17`, `:18`), id 1004 (`:417`).
- "I'm back": the reminder ends, the recording goes on (`imBack`). "+30 min": the time becomes now + 30 min and alerts
  again then (`later`, `BACK_BY_LATER_MILLIS`). Both reach the service (`TrackRecordingService.onBackByAction`, `:272`),
  which takes the notification down either way and acts only for the recording it runs, by track id; with none running it
  changes nothing.
- Ends by "I'm back", Clear, Stop, or arrival after Return. Each of `set` and `later` calls `alarms.schedule(BACK_BY, at)`;
  `clear`, `imBack`, arrival and `end` call `alarms.cancel(BACK_BY)`.
- At a recording's end, at the service's destroy, and at a new process, `cancelRecordingAlerts` takes down the sundown,
  Back-by and off-track notifications (`AndroidAlertDelivery.kt:286`).

### 1.3 The iOS form of each

| Android | iOS, as I will build it |
|---|---|
| `AndroidAlertDelivery` for the sundown kinds | `IosAlertDelivery` posts them, identifier `forager.sundown` (one, each replaces the last), Android's words, default sound, interruption level Active. `overridesSilence = true` is posted as ordinary (-317, -321's note), no longer refused; an off-track alert asking to override silence stays refused (K's S2, the off-track ruling). |
| Their words | A Kotlin copy of `sundownNotificationText` and `formatWalkDuration` in `app/src/iosMain`, the clock formatted by `NSDateFormatter` with the short time style in the current locale (the phone's 12/24-hour setting) |
| `BACK_BY` from the live watch | See "Scheduled Back by" below |
| Back by's actions | A `UNNotificationCategory` `forager.back-by` with two actions, `forager.back-by.im-back` "I'm back" and `forager.back-by.later` "+30 min", neither opening Forager (as Android; Apple: "Avoid providing an action that merely opens your app"). The category is registered with the centre at launch |
| `onBackByAction` | The delegate's `didReceiveNotificationResponse`: the action's identifier and the track id carried in the request's `userInfo`, handed to the running `BackByWatch` (`imBack` / `later`) when it watches that track; the notification taken down either way |
| A tap (no Android counterpart) | The default action on any of K's identifiers opens Forager; on Back by's, the tap is published on a seam the screen reads to raise its sheet (Q9): `IosAlerts.backByTaps: SharedFlow<BackByTap>` with the track id and the time, replayed once so a tap that launched the app is not lost before the screen collects |
| `WakeUpAlarms` | `IosWakeUpAlarms`: `BACK_BY` becomes the scheduled notification (below); `SUNDOWN` schedules nothing and says so (`false`, logged once): the sundown alerts are live only (Q2), and a recording keeps Forager running, so the 15 s loop and the fixes evaluate them |
| `SundownPreferencesRepository` (DataStore) | `IosSundownPreferences` on `NSUserDefaults`, Android's defaults (alerts on, margin 60 min), its own two keys; the quick-settings panel that sets them is the screen's (step 2's screen) |
| `LastKnownLocationSource` | `NoLastKnownLocation` for now: the shared watch reads it only with no live fix, and a recording has live fixes; an iOS source is the frame's (its foreground fixes), not this piece |
| `ErrorLog` | Printed, as the holder's log |
| `cancelRecordingAlerts` | K's `removeRecordingAlerts` extended to `forager.sundown` and `forager.back-by` (delivered), at a recording's end and at launch; the pending Back by at launch is question A below |

**Scheduled Back by (Q2).** `BackByWatch` already says when a Back by time is set, moved, or ended: `alarms.schedule(BACK_BY,
at)` on `set` and `later`, `alarms.cancel(BACK_BY)` on `clear`, `imBack`, arrival after Return and the recording's `end`.
On iOS that wake-up *is* the notification: `IosWakeUpAlarms.schedule(BACK_BY, at)` adds a request `forager.back-by` with a
`UNTimeIntervalNotificationTrigger` for `at - now` (a calendar trigger would re-read the clock time across a zone change;
the moment is what was set), titled "You planned to be back by" and `at` in the phone's clock, category `forager.back-by`,
the track id in `userInfo`. Scheduling again under the same identifier replaces the pending one, so a change of time and
"+30 min" move it; `cancel` removes the pending one. An `at` already passed (no positive interval) is posted at once.
- **Changed:** replaced. **Cleared, "I'm back", arrival after Return, Stop:** removed (and the delivered one with it at the
  stop, as Android's stop takes it down). **Forager closed during the recording:** nothing runs, the request stays, and
  it arrives at its time: Q2's point.
- **Reached while recording** (my reading of Q2, flagged for the planner): the system posts the scheduled notification at the time, and the live watch decides to
  alert within 15 s. On iOS the live delivery of `BACK_BY` posts nothing when the request for that same time was
  accepted by the centre, so the walker gets one alert, not two (a second request under the same identifier would
  present again). If scheduling failed, the live delivery posts it, so a refused schedule still alerts while Forager runs.

**The iPhone "Pick a time" rule** (-2302): `iosBackByAtFor(choice, now, calendar)` in `app/src/iosMain`, Android's
algorithm on Foundation's calendar: hours from now add 3,600,000 ms each; a picked time is today's date at that hour and
minute (`NSCalendar.dateFromComponents` in the calendar's time zone), and the next day's if not later than now. Cases,
each Android's `BackByTest` expectation: later today; earlier than now is tomorrow; the current minute, already begun, is
tomorrow; across the US fall-back (1 Nov 2026, Los Angeles) a picked 9:00 the evening before is 9:00 the next morning, 11
elapsed hours. Two cases Android's tests do not cover, written down as Android's `ZonedDateTime.of` behaves and checked on
the simulator: a picked time inside the spring-forward gap (2:30 on 8 Mar 2026 does not exist; Java moves it later by the
gap, 3:30) and one in the repeated fall-back hour (1:30 on 1 Nov 2026 exists twice; Java takes the earlier offset). If
Foundation differs in either, the test says so and I stop and report, not choose.

**Where the delegate is installed.** A tap or an action that launches Forager from closed is handed to the delegate only
if it is set before the app finishes launching (Apple; the review's N2). `MainViewController()` is later than that. The
earliest place the Kotlin side can be reached from the app is the SwiftUI `App`'s `init()` in
`iosApp/ForagerApp/ForagerApp.swift`. That file is not mine (the frame coder owns the app's start, -319). The call to
move there: `init() { IosAlerts.companion.shared.installAtLaunch() }` (Swift's name for the Kotlin companion), in place of
the call at the top of `MainViewController()`. I will not edit either file; the coordinator routes it. `installAtLaunch`
is once per process (K's S1), so a call left in both places is harmless.

**The sheet seam for the screen.** `IosAlerts.backByTaps` (above) and `IosAlerts.backBy: BackByWatch` (its `shown` for the
title, and `imBack` / `later` for the sheet's two buttons, the same calls the actions make).

### 1.4 The holder

`IosRecording` (my file since K) builds the two watches from `IosAlerts.shared` and its repositories, begins them with
the return watch, wires `evaluateSundownNow` and `evaluateBackByNow` to one tick each (exceptions other than cancellation
logged and dropped, as `tickSundown` / `tickBackBy`), launches the two 15 s loops in the recording's job after the
session's three, and ends both at the stop. `IosRecordingWatches.sundownOnFix` and `backByOnFix` forward to the watches
(they answer `false` today). The watches live in `IosAlerts` (as Android's container), since the screen and the
notification handler reach them too.

### 1.5 The pins

All four pin files move to Forager `pre-main` 5ab4ed49f (as I moved them together, RECORD -310):
- `shared/forager.pin`: tree 8b347835 to e0cb1086: the thirteen files of PR #532 (`AbandonedTrackSweepOnce`, `BackBy`,
  `BackByWatch`, `ComputeSundownCountdownUseCase`, `DecideSundownAlertUseCase`, `EndAbandonedTracksUseCase`, `ErrorLog`,
  `LastKnownLocationSource`, `SundownLine`, `SundownPreferencesRepository`, `SundownWatch`, `WakeUpAlarms`,
  `model/SundownCountdown`), nothing else changed under `shared/`.
- `forager-schemas.pin` (c16a3d47), `forager-fixture.pin` (a12bf027, the file's sha256 unchanged), `forager-replay.pin`
  (412378c1, unchanged): the commit only; their trees are the same at both commits.

### 1.6 The shared watches' tests, copied

From Forager's `app/src/test/.../domain` at 5ab4ed49f, kotlin.test copies in `shared/src/commonTest`, one map row each,
as before (names with commas renamed with the comma removed, each in its row):
`BackByWatchTest` 26, `ComputeSundownCountdownUseCaseTest` 10, `DecideSundownAlertUseCaseTest` 9, `SundownLineTest` 17,
`SundownWatchAlertMomentsTest` 9, `SundownWatchLineTest` 12, `SundownWatchTest` 20, `SundownWatchWakeUpTest` 5,
`SundownWatchWayHomeTest` 3, `AbandonedTrackSweepOnceTest` 2, `EndAbandonedTracksUseCaseTest` 13: 126 tests.
Not copied, and why:
- `BackByTest` (6): five of its six test `backByAtFor`, which is Android's `app/` code (-2302); the map gate takes a
  class whole. Its cases are the iOS rule's tests instead (1.3).
- `SundownWatchClimbAllowanceTest` (4): it builds the way home through `FindWayHomeUseCase` and the `wayhome` fakes,
  Android `app/` code.
`ComputeSundownCountdownUseCaseTest` uses `java.time`; its uses are replaced with K's existing epoch helper, as for
`CivilTwilightTest`. Counts are of `@Test` annotations; each is checked against the file when copied.

### 1.7 Tests, red first

**T (pins unmoved, iOS files as stubs):** the copies (red: the shared classes are not in the fetched `shared/` at
2e4199692, so `commonTest` does not compile, as at every pin move); and in `app/src/iosTest`:
- `IosStep2AlertTest`: each sundown kind posts ordinary with Android's words and the one identifier (measured, at least,
  the two "now" forms, unknown, sunset), `overridesSilence = true` posted, not dropped; walking times round up.
- `IosBackByScheduleTest`: `set` schedules `forager.back-by` with the time's title, category and track id, interval
  `at - now`; a new time replaces it; `later` moves it 30 min from now; `clear`, `imBack` and `end` remove it; the live
  watch's alert at the time posts nothing more when scheduled, and posts when the schedule was refused.
- `IosBackByResponseTest`: each action's identifier does what Android's does to the running watch, by track id, and takes
  the notification down; an action for another track changes nothing; the tap publishes a `BackByTap`.
- `IosPickATimeTest`: the four Android cases and the two daylight-saving edges.
- The holder: a recording ticks both watches and ends them; a Back by set during it is removed at the stop.
Predicted red: all of these but the ones a stub also passes, named when T is pushed.

**C:** the pins moved, the implementations; predicted green on all three workflows. **Plant:** the scheduled Back by's
interval taken from the moment it is set rather than `at - now` (a wrong arrival time), predicted red in the schedule
test's interval assertions only.

### 1.8 What a simulator cannot show

A scheduled notification arriving with Forager closed; the actions from the Lock Screen; a tap launching Forager from
closed (the delegate's timing, N2); sound, vibration, silent mode and Focus; the iPhone's clock setting changing between
scheduling and delivery; delivery hours later. The tests show the requests made and the handler's routing.

### 1.9 Paths no ruling covers: asked, not built

- **A. A pending Back by when Forager is opened again after it was closed mid-recording.** The recording has ended (W5);
  the scheduled Back by is still due. Removing it at launch makes reopening Forager silently cancel the reminder; keeping
  it alerts later about a recording that has ended. Android has no pending alert to compare. Not built until ruled:
  the launch clear is extended to delivered alerts only, and nothing at launch touches a pending Back by.
- **B. "+30 min" or the sheet's buttons with no recording running** (Forager closed, the scheduled Back by arrived, the
  person answers it). Android changes nothing then and takes the notification down. On iOS "+30 min" could schedule
  another alert in 30 minutes without a recording, or do nothing. Not built until ruled: an answer with no
  watch for its track is not given a behaviour.

### 1.10 The rulings on A and B (RECORD -327, as the planner sent them), before the code

- **A:** "Keep it (Recommended)": a pending Back by survives reopening Forager after a closed recording and fires at its
  time. So the launch clear removes delivered alerts (sundown, Back by, off-track) and the pending off-track only;
  never a pending Back by.
- **B:** "Reschedule 30 min (Recommended)": with no recording running, "+30 min" schedules another Back by in 30 minutes
  (the same title form, the new time, the same track id); "I'm back" ends it: the pending one cancelled and the delivered
  one taken down. The sheet's two buttons do the same through the same calls.
- My reading of Q2 (one alert, the scheduled one; the live delivery posts only if scheduling was refused) is accepted.
- The delegate's install moves to `ForagerApp.swift`'s `init()` through the frame coder; I edit neither file.
- Tests for A and B, red first, each with a plant: A, a launch clear that also removes the pending Back by (red in the
  launch test); B, "+30 min" with no watch doing nothing (red in the no-recording test).

## 2. Built, and the evidence (written after the build; section 1 left as written)

### 2.1 Commits on `app-step2-alerts`

| Commit | What |
|---|---|
| f4fc42b, dc87203 | Section 1, before code; dc87203 left A and B unbuilt rather than given a default |
| 526462e | 1.10, the rulings on A and B (-327), before code |
| 235cb69 | T: the 126 copies and their map rows; the iOS alerts and their tests; pins unmoved |
| 69fe2c1 | C: the four pins at Forager 5ab4ed49f |
| b461d5a | The copies' four trailing-comma asserts and one non-literal message; a wrong `currentCalendar` import |
| 2499922 | Two of K's tests name `log =` (a trailing lambda now reached a later parameter) |
| c8d9222, 316ab1e | `SundownWatchWayHomeTest`'s `Math.toRadians` (not on Kotlin/Native) as Java computes it, `x * (PI / 180)` |

Plant: `app-step2-alerts-plant` at 87a3886 (7ecd608, the three plants, and 2499922's test fix picked onto it). Never merged.

### 2.2 Runs

- **T, 235cb69:** red as predicted, at compile: app 47618362134 app-klibs, `Unresolved reference 'SundownWatch'`,
  `'BackByWatch'` and their calls in `IosRecordingWatches.kt` and `IosAlerts.kt`; shared 47618362060 shared-linux,
  `Unresolved reference 'WakeUpAlarms'` in the `BackByWatchTest` copy. Its macOS jobs cancelled once that was read.
  Unlike K's T, the iOS-only tests were not each seen red against a stub: nothing in the app compiles until the pin
  moves, as at I's pin move (RECORD -311). The plants (below) are their red controls.
- **69fe2c1 and b461d5a:** did not compile, my errors (listed in 2.1), fixed; runs cancelled.
- **2499922:** app 47623297118 **success** on all four jobs: 98 simulator tests, 0 failed (IosStep2AlertTest 8,
  IosBackByScheduleTest 6, IosBackByResponseTest 8, IosStep2LaunchTest 2, IosPickATimeTest 7, IosSundownPreferencesTest 2,
  IosRecordingStep2Test 1, and the 64 before them, K's updated). shared 47619997832 (on b461d5a): shared-linux success,
  shared-ios failed on `SundownWatchWayHomeTest` (`Unresolved reference 'Math'`), fixed in c8d9222 and 316ab1e.
- **316ab1e, the head:** shared 47625845815 **success** (shared-linux, shared-ios): "the 365 mapped tests ran and passed
  on the JVM and on the iOS simulator" (239 before, 126 new). app 47625845877: app-klibs, app-framework success (the same
  98), app-bundle, png-region success: **success**. brouter 47625845821 **success** (jvm, jvm-production,
  ios-smoke, ios-memory). Green on all three workflows.
- **Plant 87a3886:** app 47623298855 **red as predicted**, 106 completed, 8 failed, each its own plant and nothing else:
  A, the three launch tests (`Expected <[[forager.off-track, forager.sundown]]>, actual <[[…], [forager.back-by]]>`); B,
  `plusThirtyWithNoRecordingRunningSchedulesAnotherBackByInThirtyMinutes` (`List is empty`); the interval, the four
  interval assertions (`Expected <3600.0>, actual <3660.0>`, `<1800.0>` against `<1860.0>`).

### 2.3 What the STEP2 lines show (simulator-checked)

- The sundown kinds: `id=forager.sundown`, `level=UNNotificationInterruptionLevelActive`, Android's titles and texts
  for measured, at least, both "now" forms, unknown, sunset and no detail.
- Back by: `id=forager.back-by, title=You planned to be back by t+60m, in=3600.0s, category=forager.back-by,
  info={trackId=track-1, backByAtEpochMillis=…}`; at the time with iOS holding it, `adds=1`; with the schedule refused,
  `adds=2, trigger=null`.
- B: `+30 min with no recording: in=1800.0s, title=You planned to be back by t+91m, info={trackId=track-1, …}`.
- A: the launch's `removed pending=[[forager.off-track, forager.sundown]]`; the holder's stop
  `removed pending=[[forager.back-by], [forager.off-track, forager.sundown]]`.
- **Foundation equals Java at both daylight-saving edges:** the gap, "2:30 on 8 March 2026 resolves to 1772965800000
  (Java: 1772965800000, 3:30 AM PDT)"; the repeated hour, "1:30 on 1 November 2026 resolves to 1793521800000 (Java:
  1793521800000, the first 1:30, PDT)". Nothing to stop on.
- The simulator's own short time style: "2:13 PM" (a UTC simulator; the person's setting on a phone).

### 2.4 Still open

- **The install move:** `IosAlerts.companion.shared.installAtLaunch()` in `ForagerApp.swift`'s `init()`, the frame
  coder's (-327). Until then a tap or an action that launches Forager from closed is not handed to the delegate.
- **The screen's part:** the Back by sheet reads `IosAlerts.backByTaps` (replayed once; `backByResponses.tapHandled()`
  when shown) and answers with `backByResponses.imBack` / `later`; setting Back by uses `IosAlerts.backBy.set` with
  `iosBackByAtFor`; N3's line reads `NotificationAuthorization`; the quick settings write `IosSundownPreferences`.
- **Not shown on a simulator** (1.8): a scheduled Back by arriving with Forager closed; the actions from the Lock
  Screen; a cold-launch tap; sound, vibration, silent mode, Focus.

## 3. The review's S1 and S2, N1 and N6 (written before the change)

The review: `docs/audits/2026-12-06-step2-alerts-ios-review.md` on `review-step2-alerts` (1976ac4), nothing blocking. The
owner (RECORD -329, verbatim as the planner sent them): O1 **"Yes, all alerts (Recommended)"** (the banner and sound in front
stay for sundown and Back by, as built); O2 / S1 **"As Android (Recommended)"**; the merge **"Fix S2, then merge
(Recommended)"**. `app` has not moved from 9be619d, so nothing to merge first.

- **S1.** "+30 min" (or the sheet's) while the same recording runs and no reminder is set takes the notification down and
  changes nothing, as Android's `later` (no time set: returns) and the service's take-down. `BackByResponses.later`'s
  branch for the running track calls `later` only when a time is set for it; otherwise nothing but the take-down. The
  test that pinned the `set` (`plusThirtyWhileRecordingAfterTheReminderEndedSetsItAgainSoTheWatchKnows`) is replaced by
  one that the reminder stays ended, nothing is scheduled, and the notification comes down. Predicted red against the
  code as it is. Plant: the `set` put back, red in that test only.
- **S2.** "Pick a time" computes on an explicit Gregorian calendar, never the person's own: `iosBackByAtFor(choice, now,
  phoneCalendar)` takes the phone's calendar (default `NSCalendar.autoupdatingCurrentCalendar`, which follows a zone change
  while Forager runs) only for its time zone, and builds the dates on `backByCalendarFor(phoneCalendar)`, a Gregorian
  calendar in that zone. Tests: `backByCalendarFor` of a Japanese, Buddhist, Hebrew and Islamic phone calendar in Los
  Angeles is Gregorian in Los Angeles; and with each of those as the phone's calendar, the four Android cases give
  Android's answers. Predicted red against the code as it is in the first (it returns no such function: a compile error
  in T, as the pin move's T was) — so T here is the tests with `backByCalendarFor` as a stub returning the phone's
  calendar unchanged, predicted red in the calendar test and, if Foundation's round trip of a non-Gregorian date without
  its era is wrong, in the non-Gregorian cases too (unknown; the review did not run it, and neither have I). Plant: the
  stub's behaviour, red in the calendar test at least.
- **N1.** 2.2's count is wrong: the head ran **106** simulator tests, 34 new (8 + 6 + 8 + 2 + 7 + 2 + 1) and 72 before
  them (K's 73, less the one "not built" test this branch replaced). Corrected here; 2.2 stays as written.
- **N6, run on the JVM.** Android's `backByAtFor` (its `AtTime` branch, the same `java.time` calls in the same order, in a
  Java file) on Temurin 21.0.13 (this repository's pinned JDK, `tools/fetch-temurin.sh`; tzdb 2026e), Los Angeles, a
  picked 2:30:
  - now 8 March 2026, 10:00 PDT (after the gap): **9 March 3:30 PDT** (1773052200000). Today's 2:30 does not exist and
    Java moves it to 3:30; that is not after now, and `plusDays(1)` keeps 3:30.
  - now 8 March, 3:15 PDT: 8 March 3:30 PDT (1772965800000). now 7 March, 20:00 PST: 8 March 3:30 PDT, the case 2.3 ran.

  The iPhone rule rebuilds 2:30 on the next day, so on the first input it gives **9 March 2:30 PDT** (1773048600000),
  an hour earlier than Android, the time the person asked for. **They differ. Per the planner, I stop on this and report
  it rather than choose;** the code is not changed for it. A simulator test records what the iPhone gives on these three
  inputs (printed, not asserted), so the difference is seen on Foundation and not only reasoned.

### 3.1 Built, and the runs

- **T 67b1708** (the tests; `backByCalendarFor` a stub returning the phone's calendar): app 47632098181, 109 tests, **2
  failed as predicted**: the S1 test (`the reminder stays ended. Expected value to be null, but was: <BackByShown(…)>`)
  and the S2 calendar test (`for a japanese phone. Expected <gregorian>, actual <japanese>`). The non-Gregorian answers
  test passed with the stub: Foundation's round trip gave the Gregorian answers on a Japanese, Buddhist, Hebrew and
  Islamic phone calendar alike, so the hazard the review named is not seen for these four; the fix stands on the ruling.
- **C 51f2579:** `backByCalendarFor` is a new Gregorian calendar in the phone calendar's zone; `iosBackByAtFor`'s default
  phone calendar is `NSCalendar.autoupdatingCurrentCalendar`. `BackByResponses`: for the running track, "+30 min" calls
  `BackByWatch.later` and "I'm back" `imBack`, each of which changes nothing when no time is set; the take-down follows
  either way. "I'm back" there also stopped cancelling a pending Back by when no time is set: Android's `endBy` does
  not, and with the recording running none can be pending (the watch cancels its own). App 47633901482 **success** on
  all four jobs, 109 simulator tests, 0 failed (IosPickATimeTest now 10).
- **Plant 516e40b** (the `set` put back; the phone's own calendar): app 47633920369 **red as predicted**, 109 tests, 2
  failed, the same two, each for its own plant. The plant branch now carries only these two plants (its app/ taken
  whole from the branch before them).
- **shared and brouter:** since 316ab1e (shared 47625845815, brouter 47625845821, both green) this branch changed only
  `app/src/` and `docs/`, which neither workflow watches, so neither ran on 51f2579.
- **N6 on the simulator** (printed): "now=1772989200000 pick 2:30: iPhone=1773048600000 Java=1773052200000 differ by 60
  min"; the other two inputs "same". Java gives 9 March 3:30 PDT; the iPhone rule gives 9 March 2:30 PDT. Not chosen;
  for the planner (section 3).

## 4. N6 ruled: the iPhone gives Android's answer (written before the change)

The owner (RECORD -332, as the planner sent it): **"Fix iPhone to Android's"**: the iPhone's "Pick a time" must give exactly
what Android's `backByAtFor` gives, including 9 March 3:30 PDT for a picked 2:30 at 8 March 10:00 PDT. Java's rule, read and
run (Temurin 21.0.13, tzdb 2026e; the edges below are Java's own output): today's date at the picked time, resolved as
`ZonedDateTime.of` resolves it (a time in a gap moves later by the gap; a repeated time takes the earlier offset); if that
is not after now, the same local date-time one day later (`plusDays(1)`, so a 2:30 moved to 3:30 stays 3:30), resolved
preferring the offset it had. Fourteen cases, each with Java's result as the expected value, go into `IosPickATimeTest`:
the three N6 inputs; a 2:30 picked before the gap on the gap day; a passed 3:30 on the gap day; the current minute the day
before the gap; the fall-back day from the evening before, and from inside each of the two repeated hours before and after
1:30; and London's gap from the evening before, London's gap day after the gap (a picked 1:30 gives 30 March 2:30 BST), and
London's repeated hour. Predicted red against the code as it is in exactly two: N6's first input and London's gap day
after the gap (both carry a gap-moved time into the next day). Then `iosBackByAtFor` resolves on the time zone's own
offsets, as Java does; the plant puts back today's rule, predicted red in those two again.

### 4.1 Built, and the runs

- **T 564a72a** (the fourteen cases, the code as it was): app 47648117459, 109 tests, the edge test **red as predicted** on
  exactly "N6 after the gap" (iPhone 9 March 2:30, Java 3:30) and "London gap day after the gap" (iPhone 30 March 1:30,
  Java 2:30 BST); the other twelve "same". The same run also failed `IosRecordingTest`'s barometer-line assertion
  (`actual <[]>`: the line not yet logged when the test read it). That test is not this branch's and passed on every run
  before and after (51f2579, c145e1b); I take it for a timing race in that test and note it for its owner, not fixed here.
- **C c145e1b:** `iosBackByAtFor` resolves as Java does, on the zone's own offsets (`secondsFromGMTForDate`) and day
  arithmetic on local milliseconds; no calendar is used, so S2's `backByCalendarFor` and its calendar-identity test are
  gone (a calendar the rule no longer reads cannot be wrong), and the non-Gregorian phones' answers test stays. App
  47648845997 **success** on all four jobs, 108 simulator tests, 0 failed (one fewer: the identity test).
- **Plant 8f2be65** (the rule as it was before -332; the S1 and S2 plants out; a merge commit of the branch carrying the
  plant): app 47648847912 **red as predicted**, 108 tests, 1 failed, the edge test, on the same two cases.
- shared and brouter: unchanged since 316ab1e's green runs (only `app/src/` and `docs/` changed).
