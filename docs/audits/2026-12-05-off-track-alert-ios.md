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
