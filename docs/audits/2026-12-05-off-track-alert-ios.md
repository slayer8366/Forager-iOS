# Step 1's K on iOS: the off-track alert, end to end

Dispatch `docs/dispatches/2026-12-05-off-track-alert-ios.md` (on `records-after-236`, 3fba3ca). Record: RECORD -305, -306,
-311, -312. Branch `app-off-track-alert` from `origin/app-recording-session` at 948bdbe. Android read at Forager `pre-main`
2e4199692, the commit all four pins name (shared tree 8b347835). The designer's proposal: `docs/design/2026-12-04-ios-record-screen.md`
on `design-j1` (309b5b3), section 5.

## 1. Pre-build, written before any code

### 1.1 A premise checked: what is in `:shared` and what is not

The dispatch says "`ReturnWatch` (and the sundown/Back-by evaluations) in `:shared`". At the pin, `shared/src/commonMain`
holds `ReturnWatch`, `OffTrackJudge`, `AlertDelivery` (the `Alert`, `AlertKind` and `AlertDelivery` seam),
`AlertAudibility`, `RecordingFixListener` and `RecordingSession`. It does **not** hold the sundown, Back-by or way-home
watches: `SundownWatch.kt`, `BackByWatch.kt`, `DecideSundownAlertUseCase.kt`, `wayhome/WayHomeWatch.kt` and
`wayhome/WayHomeOffTrail.kt` are all in Android's `app/src/main/java/.../domain/`. Only `AlertKind`'s values
(`HEADS_UP`, `LEAVE_BY`, `SUNSET`, `BACK_BY`) and the alert detail types are shared. So the premise is half wrong:
the off-track evaluation is shared; the other three are not, and an iOS listener has nothing in `:shared` to forward
`sundownOnFix`, `backByOnFix` or `wayHomeOnFix` to.

### 1.2 Android's alert path, line by line

Paths are Forager's at 2e4199692; `A` is `app/src/main/java/com/zynergylabs/forager/app`, `S` is
`shared/src/commonMain/kotlin/com/zynergylabs/forager/app/domain`.

**Who holds what.** `AppContainer` (`A/AppContainer.kt:465` to `:474`) builds one `ReturnWatch` with
`AndroidAlertDelivery`, `isReminderOn = offTrackReminderPreferences::enabledNow` (Settings' "Off-track reminder",
default on) and `wayHomeTrail = { id -> shownTrailOf(wayHomeWatch, id) }`.

**Begin.** `TrackRecordingService.startRecording` (`A/service/TrackRecordingService.kt:181` to `:183`) calls
`returnWatch.begin(trackId, mode)`, `sundownWatch.begin(trackId)`, `backByWatch.begin(trackId)`, then builds the
`RecordingSession` with `RecordingWatches` as its listener (`A/service/RecordingWatches.kt`), `evaluateSundownNow` and
`evaluateBackByNow` running one tick of each watch, and launches 15 s tick loops for sundown and Back by beside the
session's three jobs (`:228` to `:247`).

**Each fix.** The session calls, in its order (`S/RecordingSession.kt:102` to `:129`): `returnOnFix` (to
`ReturnWatch.onFix`), `sundownOnFix`, `backByOnFix`, `wayHomeOnFix`; on a kept point, `returnOnKeptPoint`,
`wayHomeOnKeptPoint`, `recordingLineOnKeptPoint` (to the shared `RecordingKeptTail`).

**Which watch fires what.**

| Watch | Alert | When | Silence | Android text | Vibration | Repeat | Cleared |
|---|---|---|---|---|---|---|---|
| `ReturnWatch` (`S/ReturnWatch.kt:273` to `:298`) through `OffTrackJudge` (`S/OffTrackJudge.kt`) | `OFF_TRACK` | Only while returning: further than 40 m plus the fix's accuracy from the path walked out (and from any way-home trail shown), for 15 s over at least 3 readings that may act | Respects it: `overridesSilence = false` (owner, 2026-09-11) | Title "Off track", body "You're far from the trail and your track. The line on the map shows the way back." (`app/src/main/res/values/strings.xml:31`, `:32`) | Two short buzzes, 250 ms, 150 ms gap, 250 ms (`A/alert/AndroidAlertDelivery.kt:194`), issued by the app with notification usage, so dropped on a silenced ringer | Once per stray; re-armed after 10 s back on the path; no repeat while off | Notification id 1002, auto-cancel on tap (`:219` to `:233`); a second stray replaces the first (same id); all recording alerts cancelled at stop, at service destroy, and at process start (`:286`; `TrackRecordingService.kt:156` to `:162`, `:324` to `:331`; `ForagerApplication.kt:61`). Not cleared when the walker is back on the path |
| `SundownWatch` (`A/domain/SundownWatch.kt`) | `HEADS_UP`, `LEAVE_BY`, `SUNSET` | 15 s ticks and on a fix's request | **Overrides it**: alarm-usage vibration | Sunset time title; walk-back text by estimate kind (`AndroidAlertDelivery.kt` `sundownNotificationText`) | Three 400 ms buzzes | One per kind | Id 1003; cancelled with the recording |
| `BackByWatch` (`A/domain/BackByWatch.kt`) | `BACK_BY` | 15 s ticks and on a fix's request, once a Back-by time is set | **Overrides it** | "You planned to be back by …", actions "I'm back" and "+30 min" addressed to the service | Three 400 ms buzzes | Once per time | Id 1004; cancelled with the recording or on either action |
| `WayHomeWatch` (`A/domain/wayhome/WayHomeWatch.kt`) | **None.** It has no `AlertDelivery`. Its stray judge (`WayHomeOffTrail`) is a quiet on-screen state and a re-route. Its one part in the alert is the `wayHomeTrail` it gives `ReturnWatch`: trail lines shown on the return count as on course | | | | | | |

The off-track channel is `IMPORTANCE_HIGH` with channel vibration off (`AndroidAlertDelivery.kt:196` to `:210`): the
default notification sound, a heads-up banner even with Forager in front, and the app's own buzz.

**Told at the start.** `TrackRecordingViewModel.kt:489` shows `alertAudibilityWarning` once per recording: silenced,
Do Not Disturb, notifications off (`S/AlertAudibility.kt`). On iOS this is replaced by the owner's W6 and W7 (-305
answer 7, -306); the lines are J's, the facts are K's (dispatch).

### 1.3 The iOS equivalent of each

| Android | iOS, as I will build it | Ruling that covers it |
|---|---|---|
| One `ReturnWatch` in the container | One `ReturnWatch` with an iOS `AlertDelivery`, built by a new `IosAlerts` holder, `isReminderOn` left at its default (on: the switch arrives with step 2, proposal 5.3) and `wayHomeTrail` at its default `{ null }` (no way-home watch on iOS; J's way back is drawn along the path walked, proposal 4.2) | -311 "No release until K"; the dispatch |
| `RecordingWatches` | `IosRecordingWatches`, a `RecordingFixListener`: `returnOnFix` and `returnOnKeptPoint` to the `ReturnWatch`; the other five do nothing (`false` where asked), as `NoWatches` does today | The listener's own contract (`S/RecordingFixListener.kt`: "an iOS holder implements the ones it has") |
| `begin` / `end` in the service | `IosRecordingWatches.begin(trackId, mode)` and `end(trackId)`, which call `ReturnWatch.begin` / `end` and, at `end`, take the off-track notification down | As Android (RECORD -800, -801) |
| `postOffTrackNotification` | A `UNNotificationRequest` with identifier `forager.off-track` (one identifier, so a second stray replaces the first as id 1002 does), title "Off track", body Android's text exactly, `UNNotificationSound.defaultSound`, `interruptionLevel = .active` | -305 answer 6, "Ordinary (your ruling)"; Android's words (proposal 5.3) |
| `cancelRecordingAlerts` | `removeDeliveredNotificationsWithIdentifiers` and `removePendingNotificationRequestsWithIdentifiers` for that identifier, at the recording's end; and a `clearLeftAlerts()` for the app's launch (Android's process-start cancel) | As Android |
| `areNotificationsEnabled` (W7's fact) | `UNUserNotificationCenter.getNotificationSettings`: the authorization status and the alert, sound and Lock Screen settings, exposed as plain values; "notifications off" is the status `denied`, the iOS state that matches Android's app-level switch | -305 answer 9 / -306 W7 |
| The notification prompt | `requestAuthorization(options: [.alert, .sound])`, exposed for J to call at the first Record | -305 answer 4, "First Record (your ruling)" |
| The app's own two buzzes | **Not built** (section 1.5, O3) | none |
| Heads-up with Forager in front | **Not built** (section 1.5, O2): with no notification-centre delegate, iOS presents nothing while the app is in front | none |
| Sundown, Back by | **Not built** (section 1.5, O1) | none |

The `UNUserNotificationCenter` calls sit behind a small port (`NotificationCenterPort`), because the centre cannot be
reached from Kotlin/Native's test executable on the simulator (it has no app bundle; `currentNotificationCenter()` needs
one). The tests build the real `UNNotificationRequest` objects and read them back; only the port's three calls into
the centre are untested on the simulator (section 1.7).

### 1.4 Background delivery while recording with the screen off

- The recording keeps running in the background under While Using with the `location` background mode and
  `allowsBackgroundLocationUpdates` (G, RECORD -281). Each fix wakes the app's code, so `ReturnWatch.onFix` runs on
  every fix with the screen off, as the recording's sampler does. The alert adds no timer and keeps nothing awake.
- A **local** notification added with `UNUserNotificationCenter.add` from a running background app is delivered at
  once (a request with no trigger is delivered immediately); no push, entitlement or extra background mode is needed.
  [general: Apple's `UNNotificationRequest` documentation, "nil trigger delivers the notification right away"; not
  re-fetched in this session]
- What the person gets in a pocket: the Lock Screen entry, the default sound unless the silent switch or a Focus holds
  it back, and the system's own vibration as their Sounds & Haptics settings say. Not Android's two buzzes: an app
  cannot make a vibration accompany a notification (proposal 5.2, source S4).
- If notifications are denied, an iPhone in a pocket gives nothing (proposal 5.3, "Honest limit"); W7 says so.
- If the app is terminated (swiped away, or killed by the system), nothing is judged and nothing is delivered:
  iOS does not relaunch a While Using app (proposal 3.3; W5). Android's service survives a swipe; iOS has no twin.

### 1.5 Paths no ruling clearly covers: stopped, not built

Per the dispatch ("if a ruling doesn't clearly cover a path, stop and report rather than choose"):

- **O1. Sundown and Back by on iOS.** (a) Their watches are Android `app/` code, not `:shared` (1.1); wiring them on iOS
  means either moving them into Forager's `shared/` (a Forager piece, as E, F and I were) or copying them here, which
  this repository has not done for any Forager logic. (b) On Android both **override silence** with alarm-usage
  vibration (owner, 2026-09-11). On an iPhone only a Critical alert passes the silent switch, and it needs an
  entitlement Apple issues; Time Sensitive passes a Focus, not the switch (proposal 5.2). The owner's "Ordinary" (-305
  answer 6) is the off-track alert's level only. (c) Back by needs a way to set the time and its two actions, which
  no iOS screen has; the proposal says "In step 1 the only notification is the off-track alert" (3.3). Way home has no
  alert of its own on Android (1.2), so nothing to wire there beyond `wayHomeTrail`, which has no iOS source yet.
- **O2. With Forager in front.** Android shows a heads-up banner and plays the sound and buzz in front. iOS presents
  nothing in front unless a `UNUserNotificationCenterDelegate` says to. The proposal (5.3) suggests no system banner,
  the same sound and one warning haptic; the owner was not asked. Installing the delegate also means a call at app
  launch outside the holder. Until ruled, in front the person sees only J's screen state (the Return colour from
  `ReturnWatchState.isOffTrack`, J's bar if J shows one) and hears and feels nothing.
- **O3. The app's own buzz.** The dispatch says "haptics/sound as Android's". Android's two buzzes are dropped on a
  silenced ringer (`overridesSilence = false`). An iPhone app's haptics (Core Haptics, `UIFeedbackGenerator`) only play
  with the app in front, and play whatever the silent switch says when System Haptics is on; the app cannot read the
  switch (proposal 5.2). So "as Android's" cannot be met as worded: a foreground buzz would override silence, which
  the owner's 2026-09-11 ruling refuses for off track. Depends on O2.
- **O4. Focus status as a fact for W6.** The dispatch lists "Focus status" among the facts to expose. The owner's W6
  ruling ("Once, then a standing line", -305 answer 7) is the form for a state the app cannot see, and the proposal
  says so (5.2, 5.4). Reading a Focus needs `INFocusStatusCenter`, a separate system permission prompt and the
  Communication Notifications capability [general; not verified here]: a new prompt and capability nobody ruled on.
  Not built; W6 needs no platform fact, only "shown once" memory, which is the screen's.
- **O5. "Clear on return".** The dispatch's test list says "clear on return". Android does not take the off-track
  notification down when the walker is back on the path; it is taken down at the recording's end (RECORD -801) and
  replaced by the next stray's. The proposal (5.3) keeps that ("a person who felt a buzz and finds nothing on the
  Lock Screen would read that as broken"). I read "clear on return" as Android's: re-armed on return to the path,
  removed at the recording's end; the tests assert both, and that the notification stays while the walker is back on
  the path. If "clear on return" meant removal on being back on the path, that is a change from Android and needs
  the owner.

### 1.6 The swap is not one line

`IosRecording.kt` needs, once Linden's fixes are in `app`: the watches passed in (one new constructor parameter, the
public constructor building `IosAlerts.shared.watches`), `listener = watches` in place of `NoWatches`, `watches.begin(
track.id, mode)` before the session's jobs launch (Android begins the watch before the session, `:181`), and
`watches.end(ending.trackId)` in `stopLocked` after the flush. About four lines; still mine per the dispatch, and still
waiting.

J's screen needs from K: `IosAlerts.shared.returnWatch` (for `startReturn`, `stopReturn`, `setStartPoint` and its
`state`), `requestNotificationPermission()` and `readNotificationFacts()`; and `clearLeftAlerts()` called once at
launch, which is app start-up code (J's or the planner's to place).

### 1.7 The tests, and which are red first

New files only: `app/src/iosMain/.../alert/IosAlertDelivery.kt`, `NotificationCenterPort.kt`, `IosNotificationFacts.kt`,
`app/src/iosMain/.../recording/IosRecordingWatches.kt`, `IosAlerts.kt`; tests in `app/src/iosTest/.../alert/`. `app.yml`
gets the branch in its push list and the two new test classes in its "ran on the simulator" gate.

**T (red first):** the tests committed with stubs that compile and do nothing (the listener forwards nothing, the
delivery posts nothing, the facts map to nothing). Predicted red on the simulator in every assertion that a request
was made or removed, and in the facts mapping; green in the "nothing while not returning" and "nothing for a kind not
built" cases, which a stub also passes (said here so their green is not read as evidence).

`IosOffTrackAlertTest` (simulator), all through the real `ReturnWatch`, the real `OffTrackJudge`, `IosRecordingWatches`
and `IosAlertDelivery` with a recording port:
1. A walk out, Return, then off the path: exactly one request, on the third off reading 20 s after the first; its
   identifier, title, body (Android's strings exactly), default sound, interruption level `.active`, no trigger.
2. Still off for another minute: no second request.
3. Back on the path 10 s, off again for 20 s: a second request, same identifier (replaces the first).
4. Back on the path and staying: nothing removed (O5).
5. The recording's `end`: the identifier removed from delivered and pending; a late `end` for another track removes
   nothing and does not end the watch.
6. Off the path while recording but not returning: no request.
7. Off by coarse fixes only (accuracy over 20 m, `CORE_LOCATION_COARSE`): no request (they may not act).
8. End to end through the shared `RecordingSession` with G's `IosLocationTracker` fed Core Location readings and H's
   database at a test path: one request, as the session calls the listener.

`IosNotificationFactsTest` (simulator): each `UNAuthorizationStatus` and `UNNotificationSetting` value maps to its
named fact; "notifications off" only for `denied`. And the delivery for a kind not built (`SUNSET`) posts nothing and
says so in its log.

**C (green):** the implementations; predicted green on all three workflows.

**Planted control:** a throwaway branch `app-off-track-alert-plant` with the interruption level set to
`.timeSensitive`; predicted red in test 1 on exactly the level assertion, every other assertion passing. Never merged.

### 1.8 What a simulator cannot show

Everything that makes K worth having (proposal section 7): delivery with the screen off on a real phone over hours;
the sound; the system vibration and whether it is felt through fabric; the silent switch; a Focus; whether Core
Location keeps delivering fixes to a pocketed iPhone so the judge runs at all; the real notification prompt; real fixes
under trees (every simulated fix is 5 m, RECORD -282). The simulator tests show the decision and the request made to
the centre, not that the centre showed it. The production port's three calls into `UNUserNotificationCenter` are not
run by any test (1.3).

### 1.9 Disclosures (pre-build)

- **Confirmed by reading at the pin:** every Android line cited in 1.2; that `SundownWatch`, `BackByWatch` and
  `WayHomeWatch` are not in `shared/`; that `WayHomeWatch` has no `AlertDelivery`; that `CORE_LOCATION` fixes may act
  in `OffTrackJudge`.
- **General, not verified in this session:** immediate delivery of a trigger-less local request from a background app;
  `INFocusStatusCenter`'s permission and capability; that `currentNotificationCenter()` fails without an app bundle
  (the reason for the port; if wrong, the port costs nothing).
- **Decided beyond the dispatch's words:** the identifier's text; `.sound = default` (Android's channel sound);
  "notifications off" = `denied` only; `isReminderOn` and `wayHomeTrail` left at their defaults; a port seam for tests;
  test coordinates are a synthetic grid at 0, 0, no real place.

## 2. Built, and the evidence (written after the build; section 1 left as written)

### 2.1 What was asked of K after section 1, and what changed

- **The planner, RECORD -313, U6:** the notification-authorization reader is K's file and a seam J can fake. Built as
  `NotificationAuthorization` (`alert/IosNotificationFacts.kt`):
  `suspend fun request(): Boolean` (the system prompt, alerts and sound) and `suspend fun current(): NotificationFacts?`
  (`permission`, `alerts`, `sound`, `lockScreen`, and `notificationsOff`, true for `DENIED` only). The app's instance
  is `IosAlerts.shared.authorization`; J fakes the interface. Nothing for W6 (1.5, O4): no Focus or silence fact.
- **The planner, RECORD -314:** I merged into `app` (2307dfa); merged here (8108ffe); the swap is K's. Done in 6748c2a.
  It is five lines, not one (1.6): the watches as a constructor parameter (`IosAlerts.shared.watches` in the public
  constructor), `listener = watches`, `watches.begin(track.id, mode)` before the jobs launch, and `watches.end(trackId)`
  after the job is joined. **One change from 1.6:** `end` runs before the flush, not after it, as Android's
  `stopRecording` ends its watches before launching the flush (`TrackRecordingService.kt:324` to `:337`).
  `evaluateSundownNow` and `evaluateBackByNow` stay empty (O1). `NoWatches` is now unused, left in
  `IosRecordingInputs.kt`, which is the barometer coder's file.
- `IosRecordingTest` (I's) gains one constructor argument, a recording centre, so it never reaches the system centre.

### 2.2 Commits on `app-off-track-alert`

| Commit | What |
|---|---|
| bfc446e | Section 1, before code |
| 544b08f | T: tests and stubs; `app.yml` runs the branch and gates the classes |
| 8108ffe | Merge of `app` at 2307dfa |
| 4ca5d5e | T again: 544b08f did not compile (2.3) |
| 6db8c44 | C: the listener, the delivery, the facts |
| 6748c2a | The swap in `IosRecording.kt`, `IosRecordingAlertTest`, the gate |
| d995d02 | The holder test's foreign-API opt-in (2.3) |
| 3f53603 | The holder test taps Return once (2.3) |

Plant: `app-off-track-alert-plant` at df50b5e (the plant 488989a, then d995d02's and 3f53603's test fixes picked onto
it). Never merged.

### 2.3 Runs, by commit

- **544b08f, T:** app 47484061553 **did not compile** (`Unresolved reference 'UNNotificationInterruptionLevelActive'`):
  Kotlin/Native imports `UNNotificationInterruptionLevel` as an enum class, so the value is
  `UNNotificationInterruptionLevel.UNNotificationInterruptionLevelActive`. Red, but not for the predicted reason, so not
  evidence; cancelled. shared 47484061515 success (shared-linux and shared-ios).
- **4ca5d5e, T:** app 47486796596, app-framework **red as predicted**: 50 simulator tests, 9 failed, every one on a
  request not made, a removal not made, or a mapping to `UNKNOWN` (`status 0. Expected <NOT_ASKED>, actual <UNKNOWN>`;
  `one request on the third off reading, 20 s after the first. Expected <1>, actual <0>`). The five predicted green
  with stubs passed (not returning; coarse fixes; the listener's two `false`s; the refusal of what is not built). One
  more failed than 1.7 listed by name: the prompt test, whose stub returns `false`. app-klibs, app-bundle, png-region
  success.
- **6748c2a:** app 47489747581 cancelled (superseded); its plant run 47489757632 showed the holder test did not compile
  (`This declaration needs opt-in`, `ExperimentalForeignApi`), fixed in d995d02. shared 47489747582 **success**
  (shared-linux, shared-ios); no shared file changed after it.
- **d995d02:** app 47491291838 app-framework red in `IosRecordingAlertTest` only: two requests where one was
  expected. The test's fault: it tapped Return in a loop while the walk out was still arriving, so the rest of the walk
  out was judged against part of the path. Fixed in 3f53603 (Return tapped once, after the watch has measured a point
  past the walk out, which the session hands it only after keeping every point before). Every other class green.
- **3f53603, the head:** app 47494720779 **success**, all four jobs (app-klibs, app-framework, app-bundle,
  png-region). On the simulator, 51 tests, 0 failed: CoreLocationWrapperTest 13, IosLocationTrackerTest 11,
  ForagerRepositoriesTest 9, IosRecordingTest 4, IosOffTrackAlertTest 9, IosNotificationFactsTest 4,
  IosRecordingAlertTest 1. The ALERT lines read: `id=forager.off-track, title=Off track, body=You're far from the trail
  and your track. The line on the map shows the way back., level=UNNotificationInterruptionLevelActive, sound=true,
  trigger=null`; second stray `[forager.off-track, forager.off-track]`; at the end `removed delivered=[[forager.off-track]],
  pending=[[forager.off-track]]`; the session `raw=14, kept=12, requests=1`; the holder `path at Return=12 points`.
  shared did not run on 3f53603 (no path it watches changed after 6748c2a).
- **brouter did not run on this branch at all.** Its trigger ignores `docs/**`, `app/src/**` and `.github/workflows/app.yml`,
  which are the only paths K changed, and it has no manual trigger; so "green on all three" holds for app and shared
  only. Nothing K changed is in brouter's build.
- **The plant, df50b5e** (the off-track request at `.timeSensitive`): app 47494722746, app-framework **red as
  predicted** in section 1.7, corrected for its count: 51 tests, 4 failed, each on the level assertion and nothing else
  (`Expected <UNNotificationInterruptionLevelActive>, actual <UNNotificationInterruptionLevelTimeSensitive>`): the three
  `IosOffTrackAlertTest` tests that check a request (1.7 said "test 1"; tests 3 and 8 check the same request) and
  `IosRecordingAlertTest`. Every other class green. app-klibs and png-region success.

### 2.4 What is still not built, and what a simulator cannot show

- O1 to O5 stand as written in 1.5: no sundown or Back-by alerts on iOS; nothing heard, seen or felt with Forager in
  front beyond J's screen; no app buzz; no Focus fact; the notification stays when the walker is back on the path and
  goes at the recording's end. Each needs a ruling or, for O1, a Forager piece.
- `IosAlerts.shared.clearLeftAlerts()` has no caller yet: it belongs at app start-up, which is not K's file.
- The production `SystemNotificationCenter` is not run by any test: the simulator tests run without an app bundle.
  Whether `UNUserNotificationCenter` accepts the request and shows it is unseen; so are the prompt, the sound, the
  system vibration, the silent switch, a Focus, delivery with the screen off over hours, and fixes under trees (1.8).
  Simulator-checked: the decision, the request's content and level, its identifier, its removal, and the holder's
  begin, feed and end.

## 3. The owner's rulings on O1 to O5, and O2 built (written before the code)

### 3.1 The rulings (RECORD -317, as the planner sent them)

- **O1:** "With step 2, ordinary (Recommended)": sundown and Back by are not K's; they come with step 2, posting as
  ordinary on iPhone. Nothing changes here: `IosAlertDelivery` keeps refusing those kinds, and `evaluateSundownNow` and
  `evaluateBackByNow` stay empty.
- **O2:** "Banner + sound (Recommended)": a `UNUserNotificationCenterDelegate` so that with Forager on screen the
  off-track alert shows as a banner with sound (`willPresent`: banner, sound, list). Built below.
- **O3:** "No app haptics (Recommended)". Nothing built.
- **O4:** "Don't ask (Recommended)": no Focus status. Nothing built.
- **O5:** the planner's, not a ruling: "clear on return" was the dispatch's wording; follow Android (the alert stays
  until the recording ends), as built in section 2.

### 3.2 O2, the plan

- `alert/ForegroundAlertPresenter.kt` (new): `foregroundPresentationOptions(identifier)` gives banner, sound and list
  for `forager.off-track`, and none for any other identifier (none exists; none is iOS's own default with no
  delegate, so nothing else changes). `ForegroundAlertPresenter`, an `NSObject` implementing
  `UNUserNotificationCenterDelegateProtocol`, answers `willPresentNotification` with those options for the request's
  identifier. It implements nothing else: a tap keeps iOS's default (it opens Forager).
- `NotificationCenterPort` gains `setDelegate`. The centre holds its delegate weakly, so `IosAlerts` keeps the
  presenter.
- `IosAlerts.installAtLaunch()` sets the delegate and calls `clearLeftAlerts()`. Apple asks for the delegate to be set
  before the app finishes launching [general; not re-fetched].
- **Where it is called: not my file.** The app's start is `MainViewController()` in
  `app/src/iosMain/kotlin/com/zynergylabs/forager/app/MainViewController.kt`, called once by
  `iosApp/ForagerApp/ForagerApp.swift` when the window is made. The map-frame coder's branch (`app-map-frame`) already
  edits `MainViewController.kt`, so the call is theirs to add, as the first line of `MainViewController()`:
  `IosAlerts.shared.installAtLaunch()` (import `com.zynergylabs.forager.app.alert.IosAlerts`). Until it is added, the
  alert shows nothing with Forager in front, and a left alert is not cleared at launch.
- **Tests, red first:** `IosForegroundAlertTest` (simulator): the off-track identifier's options are exactly banner,
  sound and list; another identifier's are none; `installAtLaunch()` hands the port the alerts' own presenter and takes
  the left alert down. T: stubs giving no options and installing nothing, predicted red in all three tests.
  C: predicted green. Plant: the options without sound, predicted red in the first test only.
- **Not testable on the simulator:** the presenter's `willPresent` method itself. It needs a `UNUserNotificationCenter`,
  which a test executable without an app bundle cannot get, and a `UNNotification`, which has no public constructor. The
  method is one line that hands the tested function's result to the completion handler.

### 3.3 O2 built, the barometer merged, and the recording's one position source (written after the build)

**O2, the banner with Forager on screen.**
- a219e17, T: the presenter, the options and the launch call as stubs; `IosForegroundAlertTest` gated. App 47501593411
  red, 54 simulator tests, 2 failed: `banner, sound and list, and nothing else. Expected <26>, actual <0>` and `the
  delegate set once. Expected <1>, actual <0>`. **A prediction error:** 3.2 and the commit said all three would fail. The
  third, "any other notification gets nothing", expects nothing, and the stub gives nothing, so it passed. A stub cannot
  make it red; it is held by the plant only in the sense that the plant leaves it green. Shared 47501593415 success.
- 7103550, C: banner, sound and list (26) for `forager.off-track`, none for anything else; `installAtLaunch()` sets the
  delegate and clears a left alert. Its own app run 47504865736 was cancelled when the merge below superseded it; C is
  green as part of 7e76cb0.
- Plant 8afbda6 (the options without sound; the earlier level plant taken back out): app 47504867812 red as predicted,
  54 tests, 1 failed, `Expected <26>, actual <24>`, in
  `theOffTrackAlertShowsAsABannerWithSoundAndStaysInTheListWithForagerOnScreen` only.

**The barometer merged.** 7e76cb0 merges `app` at 3df98a6 (RECORD -318). `IosRecording.kt` took their `IosBarometer`
without a conflict (their line and the swap's are apart). `app.yml` conflicted and was resolved as the union: both branch
lists, both sets of gated classes, both print steps. The merge commit's message carries git's "# Conflicts" lines above
its trailer; left, since amending needs a force push. Green on all three workflows: app 47505771845 (69 simulator tests,
0 failed: the 54 above and the barometer's IosPressureProviderTest 12 and IosPressureProviderGuardTest 3), shared
47505771846, brouter 47505771855 (it ran because the merge brought a `brouter.yml` change from `app`).

**The recording's one position source (the planner, RECORD -319).** "While a recording runs, the recording holder
publishes the fixes its session receives (a `SharedFlow<LocationFix.Update>` on `IosRecording`, fed from K's listener)."
- Built: `IosRecordingWatches.fixes`, exposed as `IosRecording.fixes`. `returnOnFix` publishes each raw fix as the
  `LocationFix.Update` it came from (the shared `toTrackPoint()` carries every field of an update, so the reverse is
  exact) with the provider the session passed, then hands it to `ReturnWatch`. Published only between `begin` and the
  `end` for the watch's own track.
- Decided beyond the ruling's words: no replay, so a collector that starts late or after a recording is never handed an
  old fix as current (the next comes within about a second); a buffer of 64 that drops the oldest, so a slow collector
  never holds up the session; published before `ReturnWatch`, so a watch that throws does not cost the dot its fix.
- b126996, T (publishing stubbed): app 47598000191 red as predicted, 71 tests, 2 failed, both
  `IosRecordingFixesTest` tests timing out waiting for fixes that never came. Shared 47598000165 success.
- a4492f2, C, and the plant f8e5978 (publishing outside `begin` and `end`; the O2 plant taken back out; predicted red
  only in the listener test, with fixes 1 and 5 also published, the holder test green because no fix reaches the
  listener once the session's job is cancelled): results in 3.4.

### 3.4 The position source's results

- a4492f2, C: app 47598437370 **success**, all four jobs. 71 simulator tests, 0 failed: the 69 of 3.3 and
  `IosRecordingFixesTest` 2. FIXES lines: the listener `[20000:CORE_LOCATION, 30000:CORE_LOCATION_COARSE,
  40000:CORE_LOCATION]` (fixes 2 to 4; none before `begin`, none after the `end`); the holder `[0.001,10000,CORE_LOCATION,4.0,
  0.002,20000,CORE_LOCATION,4.0, 0.003,30000,CORE_LOCATION,4.0]` and nothing after its stop.
- Shared on the head's code: 47598000165 on b126996, **success** (shared-linux, shared-ios). a4492f2 changes only
  `app/src/iosMain/.../recording/IosRecordingWatches.kt`, which no shared trigger path names, so shared did not run on it.
  brouter did not run on b126996 or a4492f2 (only `app/src/**`, `app.yml` and `docs/**` changed, all outside its
  paths); its last run on this branch is 47505771855 on 7e76cb0, success.
- The plant f8e5978: app 47598439661. Attempt 1's app-framework failed outside the code: `fatal: could not read Username
  for 'https://github.com'` while `:shared:fetchForagerShared` fetched Forager at the pin (GitHub's API was unreachable
  from here at the same time); failed jobs rerun once. Attempt 2 (job 145946999779) **red as predicted**: 71 tests, 1
  failed, `theListenerPublishesEachRawFixBetweenBeginAndEndAndNoneOutside`, with the listener's fixes
  `[10000, 20000, 30000, 40000, 50000]`: fixes 1 and 5, before `begin` and after the `end`, also published. The holder test
  green, as predicted.
- Not shown on the simulator: J's way back and the frame's dot reading this flow (J wires both, RECORD -319); a real
  iPhone's fix rate and whether a collector keeps up with it.

## 4. The review's S1 and S2 (written before the change)

The review: `docs/audits/2026-12-05-off-track-alert-ios-review.md` on `review-off-track-alert` (ca7f4f1), nothing
blocking. The owner (RECORD -324, verbatim): "Fix S1, S2, then merge (Recommended)". `app` has not moved since 3df98a6,
which this branch already holds, so there is nothing to merge first. N3 (no replay on `fixes`) stays as built unless J
reports a gap.

- **S1.** `installAtLaunch()` would clear a live off-track alert, and set the delegate again, every time SwiftUI rebuilds
  the view controller that calls it. Fix, the planner's guard: a once-per-process flag in `IosAlerts`. The first call sets
  the delegate and clears; any later call does neither and logs that it did nothing. `IosAlerts.shared` is the process's
  one instance, so once per instance is once per process; a test's own `IosAlerts` starts fresh.
  Test (`IosForegroundAlertTest`): install, post a live off-track alert, install again; the delegate is set once, the
  clear ran once, the live alert's request is not removed, and the second call's log line is there. Predicted red against
  the code as it is (a second delegate, a second clear). Plant: the flag removed, predicted red in that test only.
- **S2.** The drop in `IosAlertDelivery.deliver` becomes two cases with their own words: a kind not built on iOS
  (sundown's three and Back by, which come with step 2, -317 O1), and an off-track alert asking to override silence, which
  is built but posted only as ordinary (-305, -317), so it is refused, not called "not built". The mixed test
  (`IosNotificationFactsTest.kt:64-76`) is replaced by two: every unbuilt kind is logged as not built and posts nothing;
  the off-track alert with `overridesSilence = true` is logged as refused for overriding silence, not as "not built", and
  posts nothing. Predicted red against the code as it is in the second test (its line says "not built on iOS").
- **A correction to the prediction, written after pushing 8d8e6cf and before its run finished.** The new unbuilt-kinds
  test checks for "the SUNSET alert is not built on iOS"; the current line reads "the SUNSET alert (overridesSilence=true)
  is not built on iOS", so that test will be red too. Predicted red in all three new tests, then, not two.

### 4.1 Built, and the runs

- 8d8e6cf, T (the tests against the code as it was): app 47610519741 red, 73 tests, 3 failed, as corrected above:
  `the delegate set once. Expected <1>, actual <2>` (S1); the override test's line still read "the OFF_TRACK alert
  (overridesSilence=true) is not built on iOS" (S2); and the unbuilt-kinds test, whose wording the old line did not
  match.
- 6443042, C: `installAtLaunch()` acts at its first call only, under a lock, and a later call logs "installAtLaunch called
  again; the delegate and the launch clear were done at the first call, nothing done."; `IosAlertDelivery` refuses an
  unbuilt kind ("the X alert is not built on iOS") and an off-track alert asking to override silence ("an off-track alert
  asked to override silence; iOS posts it as ordinary only") in separate branches. App 47615027785 **success** on all four
  jobs, 73 simulator tests, 0 failed. ALERT line: `launch twice: delegates=1, removed delivered=[[forager.off-track]],
  added=1` and the second call's log line.
- Plant 119b475 (the once-flag's effect removed; the fixes plant taken back out): app 47615029061 **red as predicted**,
  73 tests, 1 failed, `aSecondLaunchCallSetsNothingAgainAndLeavesALiveOffTrackAlert`, `delegates=2, removed
  delivered=[[forager.off-track], [forager.off-track]]`, no log line.
- shared: no file under its trigger paths changed after b126996 (the only changes since are under `app/src/` and
  `docs/`), so it did not run; its last run, 47598000165 on b126996, is green. brouter likewise; its last run is
  47505771855 on 7e76cb0, green.
