# Review: step 2 on iOS, part 1 (sundown and Back-by alerts, scheduled Back by, taps)

Reviewer: an independent model, 2026-12-06. Branch `app-step2-alerts`, head 833bc45 (code head 316ab1e), against `app` 9be619d.
Read: the dispatch `docs/dispatches/2026-12-05-step2-alerts-ios.md` and RECORD -317, -321, -323, -324, -326, -327 (branch
`records-after-236`); the designer's proposal `docs/design/2026-12-05-ios-step2-sundown-backby.md` (branch `design-s2`); the
coder's report `docs/audits/2026-12-05-step2-alerts-ios.md`; Forager `pre-main` 5ab4ed49f for Android. Paths below are
under `app/src/iosMain/kotlin/com/zynergylabs/forager/app/` unless they start otherwise. "Read" means I opened the line;
"CI" means I read the run's log; "unverified" means neither (nothing was run on a device or simulator by me, and no JVM was
available here).

## Verdict

**Blocking: none.** Should-fix: 2. Notes: 9. Items for the owner: 2 (plus one integration item that is not this branch's).

## 1. Owner rulings

| Ruling | Met? | Evidence |
|---|---|---|
| Ordinary (Active) level for sundown and Back by (-317, -321 Q3) | Yes | `alert/Step2Notifications.kt:44` `ordinaryContent` sets default sound and `UNNotificationInterruptionLevelActive`; used by sundown (`alert/IosAlertDelivery.kt` `deliverSundown`) and Back by (`backByRequest`, `Step2Notifications.kt:55`). CI app 47625845877 STEP2 lines: `level=UNNotificationInterruptionLevelActive` for every sundown kind. `overridesSilence = true` is posted, not dropped; off-track's refusal is unchanged (K's S2). |
| Back by scheduled ahead, sundown live (-321 Q2) | Yes | `alert/IosWakeUpAlarms.kt:64` `scheduleBackBy` adds a `UNTimeIntervalNotificationTrigger` request; the `SUNDOWN` branch (`:45`) schedules nothing, answers `false` and logs once. The shared watches call `alarms.schedule` on set and `later`, and `cancel` on clear, "I'm back", arrival, `end` (BackByWatch.kt in Forager at 5ab4ed49f), so the hook is the watch's own. |
| The two actions plus tap (-321 Q9) | Yes in code, not yet reachable | `Step2Notifications.kt:30` category `forager.back-by` with `forager.back-by.im-back` "I'm back" and `forager.back-by.later` "+30 min", options 0 (neither opens Forager; test `IosStep2LaunchTest` asserts `0uL`). The default action publishes `BackByTap` on `BackByResponses.taps` (replay 1). Nothing calls `installAtLaunch()` on this branch (see M1). |
| A: "Keep it": launch never removes a pending Back by (-327) | Yes | `alert/IosAlertDelivery.kt:91-93` `removeRecordingAlerts` removes delivered off-track/sundown/back-by and pending off-track/sundown only. CI: `STEP2 launch: ... pending=[[forager.off-track, forager.sundown]]`. Plant red in the launch test (below). |
| B: "Reschedule 30 min": no recording, +30 min schedules another in 30 min; I'm back cancels and takes it down (-327) | Yes | `alert/BackByResponses.kt:77-86` `later`: `null -> wakeUps.scheduleBackBy(trackId, now + BACK_BY_LATER_MILLIS)`; `imBack` (`:67`) `null -> wakeUps.cancel`, then `takeDown()`. CI: `STEP2 +30 min with no recording: in=1800.0s ... info={trackId=track-1,...}`; test `imBackWithNoRecordingRunning...`. |
| One alert at Back by's time while recording; live watch posts only if scheduling was refused | Yes | `alert/IosAlertDelivery.kt:72` skips the post when `backByScheduled(trackId, at)`; `IosWakeUpAlarms.accepted` is set only in the add's success completion (`:66-72`). Tests `atTheTimeTheLiveWatchPostsNothingMore...` (adds=1) and `...WhenIosRefusedTheSchedule` (adds=2, trigger=null), both green in CI. |

## 2. Words, ids, clock

Compared line by line with `strings.xml:16-29` and `AndroidAlertDelivery.kt:369-409` at 5ab4ed49f: Back by title "You planned to be back by %s",
actions "I'm back" and "+30 min", sundown title "Sunset at %s", the measured, at-least and both "now" texts, "The walk back is
unknown.", "The sun has set" / "Light is going now.", the no-detail title "Sundown alert", and `formatWalkDuration` (round up;
"1 h 30", "2 h 05") are equal character for character (`alert/AlertTexts.kt:32-77`). CI prints each sundown kind's real title and body (STEP2 lines).
Back by has no body, as Android. Identifiers: one per alert (`forager.sundown`, `forager.back-by`) in place of Android's 1003 and
1004; same replace-the-last behaviour. Clock: `NSDateFormatter` short time style in `NSLocale.currentLocale`
(`AlertTexts.kt:22-28`) is the right counterpart of `DateFormat.getTimeFormat`. Whether it follows the Settings 24-hour toggle is
unverified (the simulator printed "2:13 PM" in a UTC locale only; see N5).

## 3. The pin move and the copied tests

- All four pin files move from 2e4199692 to 5ab4ed49f. I recomputed the trees in Forager at that commit: `shared` e0cb1086
  (was 8b347835), schemas c16a3d47, fixture a12bf027, replay 412378c1: the three folder trees are identical at both commits, as the
  pins say; the fixture's sha256 line is untouched. Forager's diff between the two commits under `shared/` is exactly the thirteen
  files the pin comment names (1605 added lines, no other change). The branch touches nothing else outside `app/`, `docs/`,
  `shared/` pins, tests and the map, and `.github/workflows/app.yml` (new classes in the gating list, two plant branches, a
  recorded STEP2 step). Nothing under `shared/` apart from tests, the map and the pins is committed, and CI's S5 gate prints
  "the map's 365 Android names in 40 classes are exactly the @Test names ... at 5ab4ed49f" (shared 47625845815).
- **The `Math.toRadians` change was made in a copied test, not under `shared/` main.** The one line is in
  `shared/src/commonTest/.../domain/SundownWatchWayHomeTest.kt` (`Math.toRadians(last.lat)` became `last.lat * (kotlin.math.PI / 180.0)`).
  A token-multiset comparison of every copy with Forager's file shows that, apart from that line and the `ComputeSundownCountdownUseCaseTest`
  `java.time` helper (replaced by the existing `utcEpochMillis`), every file differs only by imports, header comments, assert
  message order and commas in names. **No Blocking.** Whether the replacement is bit-equal to the JVM's `Math.toRadians`: on JDK 9 and later
  it is `x * 0.017453292519943295`, and `PI / 180.0` is that constant; on JDK 8 it was `x / 180.0 * PI`. Unverified here; CI's JVM job uses
  a current JDK and the test is green on both targets. The `ClimbAllowanceCostTest`-style copy changes are older pins, not this branch's.
- 126 tests: per-class `@Test` counts equal Forager's (26, 10, 9, 17, 9, 12, 20, 5, 3, 2, 13). I checked all 126 map rows by script:
  column 2 is a real name in Forager's file, column 4 a real name in the copy, column 4 equals column 2 with commas removed,
  class names equal. 0 bad rows. Not copied, with reasons that hold: `BackByTest` (five of six test Android's `backByAtFor`, `app/` code)
  and `SundownWatchClimbAllowanceTest` (needs `FindWayHomeUseCase`).
- Unverified: whether every swapped assert keeps expected/actual in the right order. The token check cannot see that; a swap would only
  change a failure message.

## 4. `iosBackByAtFor`

`alert/IosBackByAt.kt:22-61` follows Android's `backByAtFor` (Forager `BackByAt.kt:13`): hours add 3,600,000 ms; a picked time is today's
date at hh:mm in the calendar's zone, strictly after now else the next calendar day (found from noon, so no midnight shift). The four Android
cases (`BackByTest` expectations: later today, earlier is tomorrow, current minute begun is tomorrow, fall-back across 1 Nov 2026) are tests in
`IosPickATimeTest`, and the two edges Android's tests do not cover are tested too. CI printed
`gap: 2:30 on 8 March 2026 resolves to 1772965800000 (Java: 1772965800000, 3:30 AM PDT)` and
`overlap: 1:30 on 1 November 2026 resolves to 1793521800000 (Java: 1793521800000, the first 1:30, PDT)`. I checked both numbers: they are
2026-03-08T10:30Z and 2026-11-01T08:30Z.

Is "Foundation equals Java" shown? **Partly.** The simulator shows Foundation's answer. The "Java" side is a constant the coder wrote from `ZonedDateTime.of`'s
documented rule (a gap moves later by the gap; an overlap takes the earlier offset); no JVM executes `backByAtFor` anywhere in CI (it is `app/` code, not in `:shared`),
and I had no JVM to run it. See N6 for one day where my reading of Java's code differs from iOS's. See S2 for the calendar choice.

## 5. Decisions beyond the dispatch

- **Banner and sound in front for sundown and Back by.** `alert/ForegroundAlertPresenter.kt:30` adds both identifiers to the in-front set, with the list as well.
  -317 O2 was ruled for off-track; K's review recorded "banner/sound/list for off-track only" (-324). The designer proposed the extension (3.6 of the proposal) and -321 did not ask it as a question.
  It looks required rather than optional: with Q2, the system is the only poster of Back by while Forager is on screen (the live watch posts nothing when scheduling was accepted), so with no presentation option the walker, phone in hand during a recording, would get no Back by alert at all. **For the owner** (item O1).
- **Time-interval trigger rather than calendar** (`Step2Notifications.kt:61`): a moment, as Android's epoch alarm. A change of the phone's clock or time zone after scheduling cannot re-read a clock time. What the system does when the clock is set by hand after scheduling is unverified (see N4). The title's clock text is formatted when scheduled, not when shown (N4).
- **Neither action opens Forager**: yes (options 0), as Android's service actions. Matches Q9.
- **Taps replayed once on cold launch**: `BackByResponses.tapped` is `replay = 1`, `tapHandled()` resets it. Only reachable once the delegate is installed at launch (M1); the delegate's own `didReceive` parsing is not exercised by any test (N3).
- **No `LastKnownLocation` on iOS**: `NoLastKnownLocation` default (`SundownWatch.kt:122` in Forager). Effect: before the first live fix the sundown line and alerts have no position; a recording gets fixes within seconds. Acceptable; flagged in the report (1.3).
- **The sundown wake-up schedules nothing**: matches Q2. The shared watch ignores the `Boolean` (it only wraps the call in try/catch), so it logs nothing repeatedly; `IosWakeUpAlarms` logs once.
- **"+30 min" with the recording running but no reminder set**: not in the dispatch or in any ruling; see S1.

## 6. Threading and lifecycle

- The two 15 s loops (`recording/IosRecording.kt:135-136`, `tickEvery` at `:178`) are children of the recording's job, launched after the session's three, ticking first and then `delay`. `stopLocked` cancels and joins the job before `watches.end` (the service's order), so no tick runs after `end`. A tick's exception other than cancellation is logged and dropped (`IosRecordingWatches.guardTick`), as the service's `tickSundown`. No leak found: the loops die with the job; `IosAlerts.shared` is process-long by design (as Android's container); the delegate is held by `IosAlerts` because the centre holds it weakly; `BackByResponses.tapped` is DROP_OLDEST with replay 1.
- `begin`: return, sundown, Back by, in the service's order; `end`: return, sundown, Back by (cancels the pending one only if a time was set), then the delivered alerts taken down.
- Fields touched from the system's callback thread are `@Volatile` or under a lock (`accepted`, `running`, the `NSLock` in `installAtLaunch`); the watches have their own atomicfu lock. `lateinit backByWatch` is read only at schedule time, after construction.
- `IosSundownPreferences` on `NSUserDefaults` (`alert/IosSundownPreferences.kt`): `objectForKey == null` gives Android's defaults (alerts on, 60 min), so a key never written is not "false" or 0. Reads are wrapped in `runCatching`. No range check, which the shared interface says is deliberate. Tested by `IosSundownPreferencesTest` (2). The app's own use of `NSUserDefaults` is a required-reason API; see N8.
- Unverified (device only): that the 15 s `delay` loops and the fixes keep evaluating with the screen off and Forager in the background on location. The one alert that matters most, Back by, does not depend on them (it is scheduled).

## 7. Runs (read from the logs)

- app 47625845877, shared 47625845815, brouter 47625845821 on 316ab1e: all jobs success (png-region, app-klibs, app-framework, app-bundle; shared-linux, shared-ios; jvm, jvm-production, ios-smoke, ios-memory). The head's simulator XML sums to **106 tests, 0 failures** across 18 suites (the report says 98; N1).
- Plant 87a3886, app 47623298855: app-framework failed, Gradle says "106 tests completed, 8 failed": IosBackByResponseTest 3, IosBackByScheduleTest 2 (interval `Expected <3600.0>, actual <3660.0>`, `<1800.0>` against `<1860.0>`), IosForegroundAlertTest 2 and IosStep2LaunchTest 1 (pending list gained `[forager.back-by]`), plus B's `List is empty`. Each is its plant; nothing else red.
- T 235cb69, app 47618362134 and shared 47618362060: app-klibs and shared-linux failed; app-bundle, app-framework and shared-ios cancelled afterwards; run conclusion "cancelled". Red at compile as the report says. As the report admits, the iOS-only tests were not each seen red against a stub (N2).

## Findings

### Blocking
None.

### Should-fix

**S1. "+30 min" while the recording runs with no reminder set re-creates the reminder (an unruled path, and a departure from Android).**
`alert/BackByResponses.kt:79`: `trackId -> if (watch.shown.value?.trackId == trackId) watch.later(trackId) else watch.set(trackId, now + 30 min)`.
Android's `later` does nothing when no time is set (BackByWatch.kt `later`: `backByAt == null` returns) and the service takes the notification down
(`TrackRecordingService.onBackByAction`). The report justifies the `set` as "so the watch and its line know the new time", and a test pins it
(`IosBackByResponseTest.plusThirtyWhileRecordingAfterTheReminderEndedSetsItAgainSoTheWatchKnows`). The only way to reach that branch with the same track
recording and no time shown is after the reminder was ended by Clear, "I'm back", or arrival after Return, with a lingering notification: a cleared
or arrived reminder is switched back on at a tap on an old notification. -327 B rules only "with no recording running". The dispatch says: if a
ruling does not cover a path, stop and ask. Fix: take the notification down and cancel any pending one, no `set` (Android's behaviour), or put the
question to the planner. The `null` branch (B) is correct as it is.

**S2. "Pick a time" is built on `NSCalendar.currentCalendar`, the person's own calendar, and its test only uses a Gregorian one.**
`alert/IosBackByAt.kt:22` default parameter; the code reads year, month and day components out of that calendar and builds the picked time back in it.
Android uses the ISO calendar and the zone (`ZonedDateTime`). On an iPhone set to a non-Gregorian calendar (Japanese, Buddhist, Hebrew, Islamic and so on) the round trip
of year, month and day through `dateFromComponents` without an era may not give today's date. I have not run that, so it is unverified, but a wrong
Back by time is a safety defect and the fix is cheap: use an explicit Gregorian calendar with the system zone (`NSCalendarIdentifierGregorian`, `timeZone = NSTimeZone.systemTimeZone`,
or the autoupdating zone), keep the parameter for the tests, and add one test with a non-Gregorian locale calendar. `currentCalendar` also does not follow a zone change made
while the app runs; the autoupdating form would.

### Notes

- **N1. Count mismatch in the report.** 2.2 says the head ran "98 simulator tests" and "the 64 before them"; the head's XML shows 106, and the plant's own Gradle line says 106. -325 says 73 before this branch (73 + 34 new = 107, one short of 106; I did not chase the one). The head is green either way; the report's figure should be corrected, not the code.
- **N2. Red evidence is thin for the words, the level, the one-alert rule and the foreground set.** The plant moves only A, B and the interval. The tests for Android's words, level Active, `adds=1`, the refused-schedule path and the in-front options have been seen green only, and the T run could not show them red (compile failure). Not harmful; per the failing-test-first rule, one more plant (for instance the live watch posting a second Back by, or the level set to Time Sensitive) would close it.
- **N3. The delegate's `didReceive` extraction is untested.** `alert/ForegroundAlertPresenter.kt` `didReceiveNotificationResponse` (action identifier, `userInfo["trackId"] as? String`, `userInfo[...at] as? String`) cannot be built in a simulator test; every response test calls `BackByResponses.onResponse` directly. Device item. Also unverified: that iOS keeps the category registered for a notification that arrives while Forager is closed (categories are set at each launch).
- **N4. The Back by title's clock text is fixed when scheduled.** A change of 12/24-hour setting or time zone between scheduling and delivery leaves the old text (Android formats at post time). The moment is right. Also unverified: how a pending time-interval request behaves after a manual clock change or a reboot.
- **N5. Clock text.** `NSDateFormatter` styles honour the system's 12/24-hour setting as far as I know; the simulator cannot show it. On recent iOS the short style puts a narrow no-break space before AM/PM, so the text equals Android's visually, not byte for byte.
- **N6. Daylight-saving day, one hour.** Reading Java: for "now" after the gap on the spring-forward day and a picked 2:30, `ZonedDateTime.of` moves today's value to 3:30, it is not after now, and `plusDays(1)` keeps 3:30, so Android gives 3:30 next day; iOS rebuilds 2:30 for the next day and gives 2:30 (a time that exists). Unverified (no JVM here), and iOS's answer is the one the person asked for. Not tested either way; the report's "Foundation equals Java at both edges" holds for the two cases it ran.
- **N7. `IosAlerts.attach(repositories)` is never detached.** `IosRecording`'s constructor attaches its repositories to the process-wide `IosAlerts`; `close()` does not detach, and a second `IosRecording` replaces the first's. Harmless while there is one holder.
- **N8. Privacy manifest.** `IosSundownPreferences` uses `NSUserDefaults` itself. -322 lists `NSUserDefaults` (CA92.1) as coming from MapLibre; the manifest branch should declare it for the app's own use as well (the reason covers it). Check when that branch lands.
- **N9. Small.** The pin comment's "eleven files beside them" is right (13 in PR #532: the two watches and eleven others). A stale `accepted` could in theory outlive a faster second `set` if two add completions arrive out of order, giving one extra alert; the centre normally completes in order. `IosSundownPreferences.setDarknessMarginMinutes` has no caller yet (the screen's).

## For the owner

- **O1. Banner, sound and list in front for the sundown and Back-by alerts, which -317 O2 ruled for off-track only.** Recommended: yes. Without it Back by (the system is now its only poster) and the sundown alerts show nothing while Forager is on screen. The proposal already assumed it and -321 did not ask. Alternative: ordinary iOS default (nothing while Forager is on screen) for these two.
- **O2. "+30 min" with a recording running and no reminder set (S1).** Recommended: change nothing and take the notification down, as Android; the alternative is to set a new reminder, which switches back on one the walker ended.

## Not on this branch, still owed (integration)

**M1.** Nothing on this branch calls `IosAlerts.shared.installAtLaunch()` (searched Swift and Kotlin, tests excluded). Until the frame's `ForagerApp.init()` call
lands (the frame branch already carries it), the category and the delegate are never installed: no action buttons, no in-front banner, and no tap or action from a cold start.
That makes Back by's in-front gap (O1) real in any build of `app` that has this branch and not the frame. Merge order matters; the report says so (2.4).

## Not shown by any test or run (device or simulator-impossible)

A scheduled Back by arriving with Forager closed; the actions from the Lock Screen; a tap or action launching Forager from closed; sound, vibration, silent switch and Focus;
the person's 12/24-hour setting; the 15 s loops with the screen off; what a pending interval request does across a manual clock change or reboot; a non-Gregorian calendar (S2).
