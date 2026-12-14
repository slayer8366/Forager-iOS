# J on iOS, the record screen: pre-build (dispatch `2026-12-05-record-screen-ios.md`)

For an iOS coder. Record: RECORD -304 to -306, -311, -312; Forager RECORD -2293. Read from the remote: the dispatch on
`records-after-236` (3fba3ca); the rules dispatch `2026-12-04-repositories-ios-build.md`; K's dispatch
`2026-12-05-off-track-alert-ios.md` (for the line between J and K); Yarrow Legend's proposal
`docs/design/2026-12-04-ios-record-screen.md` on `design-j1` (309b5b3); research R-1's section 5 on
`research/step1-recording`; this repository's `CLAUDE.md`. In Forager: `RECORD.md` -2288 and -2293 on `records-after-173`;
`strings.xml` on `record-stop-confirm` (the sheet's and the prompt's words); `EndAbandonedTracksUseCase.kt` and
`AbandonedTrackSweepOnce.kt` on `pre-main`; the file list of `shared/` at 2e4199692 (this repository's pin). Branch
`app-record-screen` from `origin/app-recording-session` 948bdbe, in its own worktree.

Marks: **[read]** opened today at the commit named; **[inferred]** my reasoning; **[ruling]** an owner's ruling, cited.

**Outcome of this section: stopped before code.** Section 1 finds that the screen J is to be built on does not exist on
iOS, and section 8 lists six paths that no ruling clearly covers. Per the dispatch ("if J needs a change there, stop and
say what") and the instruction to stop rather than choose, nothing below is built until the owner or the planner rules on
section 8. Sections 2 to 7 are the mapping the dispatch asks for, written so that building can start the moment those
answers arrive.

## 1. What exists on iOS today [read, `app-recording-session` 948bdbe]

| What J's rulings presume | On iOS today |
|---|---|
| A map screen ("controls on the map", R-1's J) | None. The app has two screens: A1's single colour (`App.kt`, the default launch) and A2-2's test map (`A2LocalMap.kt`, launch argument `a2-local`): one blue background layer, no source, no tiles, no camera. |
| The cluster of five map buttons the pill sits under ("In the cluster", -305 Q1; "the map's controls as on Android", -245) | None. No map button of any kind, no drag, no stored position. |
| The top strip and search bar (the navigation display sits "inside the strip's card at the top", proposal 4.2) | None. |
| The tab bar, "Maps, Journal and Tools" (-245) | None. |
| Journal (W5: "Your track up to then is in Journal"; the dispatch: "the track is in Journal") | None. A track is in the database only (`ForagerRepositories.kt`). |
| The app's message bar ("App's message bar", -245) | None. |
| The quick settings and the "Off-track reminder" switch (W6's standing line sits under it, -305 Q7) | None; the proposal places them in step 2. |
| A position dot | None. |
| A screen-state holder (Android's `TrackRecordingViewModel`) | None. The holder `IosRecording` (start, stop, `recordingTrackId`, `halts`) has no caller but its test. |
| The abandoned-track sweep W5 rests on (Android's `EndAbandonedTracksUseCase`, `AbandonedTrackSweepOnce`) | Not on iOS and not in `:shared` at the pin: both are in Android's `app` module. `IosRecording` leaves the track open when the process ends (its `close()` comment). |
| A UI test harness that taps at screen positions | None. `iosApp/project.yml` has one application target and no UI test target; CI's simulator checks are `simctl launch` with an argument, printed lines and PNG colour regions (`app.yml`). |

In `:shared` at the pin, the pieces J would call exist [read, file list]: `ReturnWatch`, `RouteHome`, `RouteLine`,
`ComputeReturnToStartUseCase`, `NavigationReadout`, `NavigationWords`, `OffTrackJudge`, `AlertAudibility`,
`ReturnWalkingTime`. Android's screen-side text (`ReturnControlText.kt`, `NavigationHudText.kt`, `NavigationHudReadout.kt`)
is in Android's `app` module, not in `:shared`.

So J as dispatched is the record screen's controls placed into a screen whose frame (map with tiles, cluster, strip, tab
bar, message bar, Journal) has not been built or dispatched. The rulings were made on the proposal's description of
Android, where that frame exists.

## 2. The nine answers (-305), mapped

| # | Answer, verbatim | What it makes on screen | Strings | Covered here? |
|---|---|---|---|---|
| 1 | "In the cluster (your ruling)" | The pill (Record above Return) at the bottom of the draggable map-controls cluster, inside the safe area (proposal 2.3's edge table) | none | **No: there is no cluster (U1)** |
| 2 | "Confirm from the bottom" | Tap on Stop raises a bottom sheet with two actions; "Stop recording" calls `IosRecording.stop()`; "Keep recording" and a swipe down close it and change nothing | "Stop recording", "Keep recording" (Android's, `record-stop-confirm`) | Yes |
| 3 | "Option 1, but apply to Android also", narrowed by Forager -2293 Q-A "Return only (Recommended)" and Q-B "No prompt (Recommended)" | During a return (not while "Arrived" is held), the X on the navigation display and the lit Return ask; "Exit" ends navigation, the recording goes on; "Keep navigating" closes the prompt. While "Arrived" is held, the X ends at once | "Exit navigation?", "Your track will keep recording.", "Exit", "Keep navigating" | Yes, once the display exists (U4) |
| 4 | "First Record (your ruling)" | After the first Record has started a recording, the system's notification prompt; the recording does not wait for its answer | system text | Yes, with the J/K line in U6 |
| 5 | "Ask for precise once" | Allowed with reduced accuracy: the one-time full-accuracy prompt with P; declined: nothing starts, W4 with W1 | P, W4, W1 | Yes |
| 6 | "Ordinary (your ruling)" | K's; nothing on J's screen | none | K's |
| 7 | "Once, then a standing line (Recommended)" | W6 in the message bar at the first recording on this iPhone, once; then a standing line | W6 | **Half: the standing line has no home (U5)** |
| 8 | "Line, dot, distance (your ruling)" | During a return: the way back drawn along the walked track, the dot on it, the distance home as the one large figure; "Compass unavailable", no arrow, no turn text | Android's display words | Yes, once the display exists (U4) and on a map (U2) |
| 9 | "Planner drafts (your ruling)", then "Approved as written" (-306) | W1 to W7 and P used exactly as approved | -306 | Yes |

## 3. The permission flow (proposal 3.3 with -305 Q5 and -306)

When-in-use only: the proposal asks for no Always and the owner ruled "Nothing extra (Recommended)" (-245). The screen
asks at the tap on Record, never by itself, and nothing starts a recording but that tap.

| What Core Location reports at the tap | What the tap does | What the person sees |
|---|---|---|
| Not determined | The system's when-in-use prompt (the approved purpose string already in `project.yml`) | The prompt; Record keeps the red dot |
| Then allowed (While Using or Once), full accuracy | The recording starts, no second tap | Filled red badge |
| Then allowed, reduced accuracy | Next row | |
| Allowed, reduced accuracy | `requestTemporaryFullAccuracyAuthorization` with a purpose key whose string is P; granted: the recording starts; declined: nothing starts | P in the system prompt; on decline the bar: W4, button W1 |
| Then "Don't Allow", or denied earlier | Nothing starts | The bar: "Track recording needs location access." (Android's), button W1 |
| Location Services off for the iPhone | Nothing starts | The bar: W2, no button (Forager's page in Settings cannot fix it) |
| Restricted | Nothing starts | The bar: W3, no button |
| Lost during a recording (`halts` gains the track) | The holder has stopped and saved it | The bar, until dismissed: Android's "Recording stopped because Forager can't use your location. Allow location for Forager in your phone's Settings, then tap Record again." with W1 |

- W1 opens Forager's page in Settings (`UIApplicationOpenSettingsURLString`). Coming back starts nothing.
- P needs `NSLocationTemporaryUsageDescriptionDictionary` in the Info.plist (`iosApp/project.yml`), one key; `app.yml`
  would check the built plist carries P exactly, as it does for the when-in-use string.
- The proposal's W1 draft was "Open Settings"; -306 approved "Settings". "Settings" is used.

## 4. W5, W6, W7 and the notification prompt

- **W5, on the next launch after a recording the process did not end.** Needs a track left open by an earlier process to be
  found and ended, as Android's abandoned-track sweep does (ended at its last stored point; never a track started in this
  process). Then W5 once in the bar. **Where that rule lives is U3, and whether W5 may say "Journal" before Journal exists
  is U2b.**
- **W6:** at the first recording on this iPhone, once, in the bar; a stored flag so it is never shown again by the bar.
  The standing line: U5.
- **W7:** at the start of each recording, once, in the bar, only when Forager's notifications are not authorized, with a
  button that opens Forager's notification settings (proposal 5.4; `UIApplicationOpenNotificationSettingsURLString`, iOS
  16, which is the deployment floor). The button's word is not among -306's: W1 "Settings" is the only approved button
  word, so W1 is used [inferred from -306; flagged in section 9].
- **The notification prompt** (-305 Q4): `requestAuthorization` at the first Record, after `IosRecording.start` succeeds,
  only while the status is "not determined". The fact read (authorized or not) is the same one K exposes; see U6.

## 5. The way back: line, dot, distance

- The way back from `:shared` (`ComputeReturnToStartUseCase` / `RouteHome` along the walked track), recomputed off the main
  thread and no more often than a fix arrives; R-1/F measured the whole walk-back estimate at 3.7 s for 2,880 points on a
  simulator debug build (-307), so a computation still running when the next fix comes is not started again
  [inferred design].
- Drawn as a GeoJSON line layer above the walked line; the passed part dimmed, the part ahead bright; on a failed
  computation the last line stays, faded (proposal 4.2).
- The dot: the newest kept fix, from the same fixes as the line, so the line reaches the dot.
- The distance home along the walked route as the one large figure; "Compass unavailable", no needle, no turn text; the
  map north-up following the dot. Arrival: "Arrived" held about 10 s, the start marker a ring with a check.

## 6. VoiceOver labels (Android's, proposal 2.3)

| Control, state | Label |
|---|---|
| Record, not recording | "Start recording track" |
| Record, recording | "Stop recording track" |
| Return, not recording | "Return to vehicle — start recording first" |
| Return, recording, no fix | "Recording — waiting for a fix to compute the way back" |
| Return, recording | "Return: 123° SE · 0.4 mi · +120 ft" (Android's form, values live) |
| Return (X), returning | "Stop navigating" |
| The display's X | "Stop navigating" (Android's) |

Off track is shown on the X by colour only; the proposal reports it and does not change it; reported again here.

## 7. Tests, red first (planned, not written)

A UI test target (XCUITest) added to `iosApp/project.yml` and run in `app.yml`'s simulator job, every tap at screen
coordinates (`XCUICoordinate`), never a semantic tap, per Forager's rule; location states through an injected adapter
(a launch argument selecting a test double for authorization and fixes), since the simulator's privacy settings cannot
give "restricted" or "Location Services off" reliably [inferred]. Each red on T because the screen does not exist:

1. Record at its position starts a recording: `recordingTrackId` set, the badge filled.
2. Stop raises the sheet; "Stop recording" ends the track (end time written, read back through the repositories);
   "Keep recording" leaves it running.
3. During a return, the X and the lit Return each raise "Exit navigation?"; "Exit" ends navigation, the recording goes
   on; while "Arrived" is held the X ends at once with no prompt.
4. W2, W3, W4 (and P's request made), the denied bar, W5 on relaunch, W6 once then not again, W7 when notifications are
   off, each shown in its state with the exact string.
5. The notification request made at the first Record only.
6. A fed walk: the way back's line drawn, the dot on its end, the distance figure shown; checked by PNG regions and printed
   lines, light and dark screenshots kept as artifacts.
7. A planted control: Stop's sheet bypassed (one tap stops), predicted red in test 2 only.

## 8. Paths no ruling clearly covers: stopped here

**U1. Where the pill goes when there is no cluster.** "In the cluster (your ruling)" and "the map's controls as on
Android" presume Android's cluster of five map buttons, which iOS does not have and which no dispatch builds. Options I
can see, none chosen:
- (a) Build the cluster now holding only the pill (drag to a side and a height, kept across restarts as on Android,
  minimisable), the five map buttons joining it in their own pieces.
- (b) The map screen's frame (map with tiles, cluster, strip, tab bar, message bar) dispatched first, J after it.
- (c) The pill fixed where Android's cluster starts, not draggable, until the cluster is built.

**U2. Which map, and what W5 may say.**
- (a) No tiles exist on iOS (offline maps are third in the ruled order; A2-2's style is one blue background). Line, dot and
  distance over an empty background is honest but is not the screen the owner ruled on. Options: the empty local style; a
  pinned tile fixture for the screenshots only; wait for the map piece.
- (b) W5 says "Your track up to then is in Journal", and the dispatch's test says "the track is in Journal". There is no
  Journal on iOS, so W5 shown in this build claims more than the code does (the field-instrument honesty rule). No
  release goes out before K (-311), but Journal is fourth in the order. Options: show W5 as approved and test the track
  through the repositories, noting the gap; hold W5 until Journal exists.

**U3. Where the abandoned-track rule lives.** W5 needs Android's sweep (end an open track left by an earlier process at its
last stored point). It is in Android's `app` module, not in `:shared`. Options: a Forager half moving
`EndAbandonedTracksUseCase` (and the once-holder) into `:shared`, then a pin move here; a copy in this repository's iOS
code; or a method on `IosRecording`, which is Linden's file (dispatch: stop and say).

**U4. The navigation display's place.** The proposal puts it "inside the strip's card at the top". There is no strip.
A card of its own at the top inside the safe area is my reading of "Android's card, in the same place"; it is a placement
choice, so it is listed.

**U5. W6's standing line.** "Once, then a standing line" puts the line "under the 'Off-track reminder' switch", in the
quick settings, which are step 2 and do not exist. Options: the bar once now and the line when the quick settings come;
a standing line somewhere on the record screen now (where is a choice).

**U6. The notification facts, J or K.** K's dispatch gives K the facts ("authorization, Focus status are yours to
expose") and gives J W6/W7's lines; J's dispatch gives J the prompt at first Record. Both coders would otherwise write a
`UNUserNotificationCenter` reader. A planner's line: K's file exposes the authorization and J calls it (J then waits on
K's file), or J owns the request and the read and K reads J's.

## 9. Decisions I would make inside the rulings (stated so they can be overruled before code)

- The message bar built as Android's: over the map at 80%, one optional button, dismissed by a swipe or time; a bar about
  something that stopped stays until dismissed (proposal 3.3).
- The sheet as an iOS bottom sheet with two buttons, in Forager's look ("Android's, iPhone rules").
- W1 "Settings" as W7's button word, since no other button word is approved.
- New files only; `IosRecording.kt`, `IosRecordingInputs.kt` and K's files untouched. The shared CI workflows gain
  `app-record-screen` in their branch lists, as every piece has.
- The way back not recomputed while a computation runs (section 5).

## 10. Conventions checked (prior art)

The proposal's prior-art check (sections 2.2, 3.2, 5.2) is taken as it stands, not repeated: a two-step finish in the
outdoor apps it could read; Apple's ask-at-use and one-time precise prompt; a 44-point hit region, cleared by Android's
48. Nothing here departs from it.

## 11. The answers to section 8 (RECORD -313), and the build that follows

**The owner's words, 2026-12-05, verbatim choices (-313):** U1/U4: **"Map frame now, J alongside (Recommended)"**; W5:
**"Keep W5 as approved (Recommended)"**; the abandoned-track rule: **"Move it to :shared (Recommended)"** (Forager RECORD
-2295); W6: **"Once now, line in step 2 (Recommended)"**. **The planner's ruling, U6:** the notification-authorization reader
is K's file; J calls it at the first Record and reads its state for W7. **The planner, U2a:** draw over the current test
map; tiles come later. The planner also confirmed section 9's decisions, the message bar coming from the frame
(dispatch `2026-12-05-map-frame-ios.md`, branch `app-map-frame`), not from J.

### 11.1 What J builds now, and against what

J's parts depend only on narrow interfaces J owns, each to be met by a small adapter when the frame, K's file and the
`:shared` sweep land. Nothing in J reaches into the frame's, K's or Linden's files.

| J's interface | Met now by | Met later by |
|---|---|---|
| `RecordingControl`: start, stop, the recording track, the halts | An adapter over `IosRecording` (its public members only) | The same |
| `LocationAccess`: the state of section 3's table; ask for while-using; ask for precise once with P's key | A Core Location adapter (new file) | The same |
| `NotificationAccess`: the authorization (not asked / allowed / off); ask | Nothing in the app yet: tests use a double | K's reader (`requestNotificationPermission`, `readNotificationFacts` in K's pre-build 1.6), by an adapter |
| `AbandonedTracks`: end the tracks an earlier process left open, and say whether any was | Tests use a double; the app's adapter calls nothing until the pin | The shared sweep after the pin move (-313) |
| `MessagePost`: post one bar item (text, an optional button, stays until dismissed or not) | Tests record the posts | The frame's message bar post call |
| `OnceFlags`: "W6 shown" kept across launches | `NSUserDefaults` (new file) | The same |
| `SettingsOpener`: Forager's page in Settings; its notification page | `UIApplication` (new file) | The same |
| The way back's inputs: the newest fix, the track's points | Tests feed them | The frame's location source; the repositories |
| `ReturnWatch` (`:shared`): start and stop a return, its state | The shared class, driven in tests as the recording service drives it | K's `IosAlerts` instance once K's swap is in |

### 11.2 The seams J asks of the frame (for the frame coder; agreed through this file and theirs)

1. **The pill slot** in the cluster: a composable slot of two 48 by 48 point buttons stacked (sideways in landscape),
   which J fills with Record and Return.
2. **The top card slot:** a composable slot at the top inside the safe area, empty unless J puts the navigation card
   there.
3. **The message bar's post call:** `post(text, button label or none, button action, stays until dismissed: yes/no)`,
   and a way to dismiss an item J posted.
4. **The sheet host:** show a bottom sheet with J's content; and an alert host for "Exit navigation?" (two buttons).
5. **A map-layer slot:** J's line layers (the way back at Return, dimmed; the line ahead, bright) inside the map, under
   the frame's position dot.
6. **The position source:** the newest fix as a flow, the same one the dot is drawn from, so the line reaches the dot.
7. **The UI test target:** J's coordinate taps and screenshots run in the frame's target; J adds none of its own
   (the planner, -313). Until it lands, J's tests are Kotlin tests on the simulator (`:app:iosSimulatorArm64Test`), and the
   coordinate-tap tests and the light and dark screenshots are listed as owed.

### 11.3 The tests, red first

`RecordScreenControllerTest` (simulator, `iosTest`), all through J's controller with the real `IosRecording` over H's
database at a test path and G's tracker fed fake readings (as `IosRecordingTest` does), the real shared `ReturnWatch`, and
doubles for location access, notifications, the sweep, the bar and the flags:

1. Record, location allowed and precise: a recording starts through the holder; the state shows recording.
2. Stop: the sheet is asked for; "Keep recording" leaves it running; "Stop recording" ends the track, its end read back
   from the database.
3. Not asked: the while-using request is made, then the recording starts with no second tap.
4. Denied: nothing starts; Android's denied line with W1. Services off: W2, no button. Restricted: W3, no button.
5. Reduced accuracy: the precise request made with P's key; granted starts; declined: W4 with W1, nothing starts.
6. The permission lost mid-recording (a `Denied` event to the tracker): Android's halt line with W1, staying.
7. W5 on launch when the sweep ended a track; nothing when it ended none.
8. W6 at the first recording only: a second recording (and a second controller over the same flags) shows none.
9. W7 at each recording's start when notifications are off; none when allowed.
10. The notification request at the first Record only while not asked; not when already answered.
11. Return during a recording starts a return; the X and the lit Return during it raise "Exit navigation?"; "Keep
    navigating" keeps it; "Exit" ends navigation and the recording goes on; while "Arrived" is held (the watch's
    arrival), the X ends at once with no prompt.
12. The way back: a fed walk out and a fix on the way back give a line at Return, a line ahead ending at the start, and
    the distance home equal to the shared `routeHome`'s figure; a fix far off the walked line keeps the last line faded.
13. The labels: Record's and Return's VoiceOver labels in each state.

**T:** the controller and its interfaces committed as stubs that compile and do nothing; predicted red in every test
above. **C:** the implementation, predicted green on all three workflows. **Planted control:** a throwaway branch
`app-record-screen-plant` where Stop's tap stops at once with no sheet; predicted red in test 2 only (and in no other).

## 12. Built, and the evidence (simulator-checked)

### 12.1 Commits on `app-record-screen`

| Commit | What |
|---|---|
| a1b0efc | Pre-build, sections 1 to 10; stopped on U1 to U6 |
| a4f4f9e | Section 11: the answers (-313), the seams asked of the frame, the tests planned |
| 5342b15 | `origin/app` merged (2307dfa, I on iOS, RECORD -314) |
| 092fe96 | T: the interfaces, words, adapters, P in the plist and its gate; the controller, the way back and the two labels as stubs; 16 tests |
| 918c4e4 | C: the controller, the way back and the labels |
| 06dd0fb | The four pins at Forager `pre-main` 0e04af825 (RECORD -313, Forager -2299); the shared sweep wired to W5 |
| a700c77 | `origin/app` merged (3df98a6, the barometer): conflicts kept both sides (app.yml's lists, steps and plist gates; brouter.yml's touch; project.yml's motion line beside P); the screen's rig given its own no-readings pressure provider, `NoBarometer` being gone |
| 1698e4a | WIP: this section drafted, before the reboot |
| f599178 | W6 and W7 in the owner's widened words (RECORD -323), with a test holding them letter for letter |

Plant: `app-record-screen-plant` bf1fc5b (from 918c4e4), never merged: Stop's tap stops at once with no sheet.

### 12.2 CI, read from the runs

| Run | Commit | Result |
|---|---|---|
| app 47484743940 | 092fe96 (T) | **failure**, as predicted: `53 tests completed, 15 failed`, the 15 all in `app.record`; `theReturnTakesATapOnlyWhileRecording` passed, as a stub also passes it. The T commit's message says "fifteen tests, fourteen red": a miscount; it is 16 tests, 15 red |
| shared 47484743839, brouter 47484743922 | 092fe96 | success |
| app 47492513036 | 918c4e4 (C) | success, attempt 1: 53 simulator tests, 0 failures, "all 7 classes ran"; the P gate OK on the generated and the built plist, its control refused |
| app 47492529696 | bf1fc5b (plant) | **failure**, as predicted: `53 tests completed, 1 failed`, `stopRaisesTheSheetAndOnlyStopRecordingStops` ("a tap on Stop raises the sheet"), no other |
| shared 47496425432, app 47496425371, brouter 47496425403 | 06dd0fb (pins) | success, attempt 1, all three |
| shared 47504948569, brouter 47504948557 | a700c77 (merge) | success, attempt 1 |
| app 47504948461 | a700c77 (merge) | attempt 1 **failure** in app-bundle's G route check, "update 1's timestamp 1796468100000 is no raw fix's timestamp rounded down"; attempt 2 (failed jobs rerun) **success**. Diagnosis in 12.8 |

On 06dd0fb: `app`'s simulator tests 54 of 54 (`SharedAbandonedTracksTest` added), "all 8 classes ran"; `shared`: "the 254 mapped tests ran and passed on the JVM and on the iOS simulator", the map's 254 Android names exactly the `@Test` names at 0e04af825, 273 JVM tests on Linux.

### 12.3 The pin move (06dd0fb)

- `forager.pin`: commit 2e4199692 to 0e04af825; `shared/` tree 8b347835 to 5dd0cda4. The difference is three new files,
  `EndAbandonedTracksUseCase.kt`, `AbandonedTrackSweepOnce.kt`, `ErrorLog.kt`; nothing else in `shared/` changed.
- `forager-schemas.pin`, `forager-fixture.pin`, `forager-replay.pin`: commit only; their trees are unchanged at 0e04af825
  (c16a3d47, a12bf027, 412378c1), checked against Forager's objects before the push, and by the fetch in CI.
- **The three files' first Kotlin/Native compile and link:** they compiled for `iosSimulatorArm64` and `iosArm64`
  (shared-linux's compile tasks) and linked into the app's framework and the test binaries on the macOS runners (app and
  shared-ios). The two Android tests (`EndAbandonedTracksUseCaseTest`, 13; `AbandonedTrackSweepOnceTest`, 2) were copied as
  `kotlin.test` (JUnit's message-first asserts turned message-last, commas dropped from the names as the map's other rows
  do), 15 rows added to `test-map.tsv`; all 15 passed on the JVM and on the simulator.
- `SharedAbandonedTracks` is W5's sweep over the shared rule: the watch's track left alone, the cut-off given by its caller.
  `SharedAbandonedTracksTest` (simulator, through the database and the controller): a track left open by an earlier process
  was ended at its last stored point (3000), one started after the cut-off left open, W5 told once, a second sweep ended
  nothing. That test was not red first; it was written with its adapter (section 12.5).

### 12.4 What the tests show, and what they do not

Shown, on the simulator, through the controller with the real holder, database and `ReturnWatch`: Record starts a recording
through the holder; Stop raises the sheet, "Keep recording" keeps, "Stop recording" ends the track (end written, 3 points
kept); the X and the lit Return ask "Exit navigation?" during the return, "Exit" ends navigation and not the recording, and
while "Arrived" is held the X ends at once with no prompt; each of W2 to W7, P's key, Android's two location lines, with
their buttons; the notification request at the first Record only; the way back: the line at Return and the line ahead both
ending at the start, the dot on the newest fix, the distance equal to the shared `routeHome`'s (2112.7 m on the fed walk),
and a fix 1.6 km off the line keeping the last line, faded, with no distance.

Not shown: **nothing is drawn yet.** J's composables (the pill, the sheet, the prompt, the navigation card, the line layers)
wait for the frame's slots (section 11.2) and are not in these commits; so there are **no coordinate-tap tests and no light
or dark screenshots** yet, which the dispatch asks for. They come with the plug-in into `app-map-frame`'s
`ForagerAppUITests` target (the frame's pre-build, 12441fd, section 6), not a second target (the planner, -313).
Location states come from a double, not the simulator's privacy settings. The real Core Location adapter
(`CoreLocationAccess`, the While Using and precise prompts) compiles and is not exercised by any test.

### 12.5 Decisions beyond the dispatch's words

1. The tests drive J's controller, not a screen, until the frame lands (above).
2. Units: Return's label and the distance are in miles and feet, Android's default; the three small formatting functions
   are copied from Android's `app` module (not in `:shared`); iOS has no units setting yet.
3. The recording mode is `HIGH_ACCURACY`, as Android's Record passes.
4. W5 and the location-lost line stay until dismissed; W6 and W7 take the bar's ordinary timing.
5. A failed `start` (the holder refusing) is logged and nothing is posted: no approved words exist for it, and the red dot
   stays, which is true.
6. The way back is worked out on each position from the frame's source, conflated (a busy computation is not queued), with
   the track read from the database; Android ticks every 5 s.
7. The screen ends the return on the watch (`stopReturn`) when its recording ends; the watch's `begin`, `onFix`,
   `onKeptPoint` and `end` stay the recording side's (K's swap in `IosRecording.kt`); the arrival test calls them as that
   side will.
8. The sweep's tests copied into `shared/` and mapped, as earlier pieces' tests were; `SharedAbandonedTracksTest` not split
   into T and C.
9. A few fields in the controller (the start point, the arrival timer) are written from more than one coroutine on the
   default dispatcher without a lock; a race costs at most one recomputation. Not tested.

### 12.6 For the frame coder and K

- The frame's `FrameMessage` meets `MessagePost` (`staysUntilDismissed` = `UNTIL_DISMISSED` with dismiss); its sheet host
  meets the sheet; `mapLayers` meets the line.
- **Ruled since (RECORD -319):** during a recording the dot and J's way back both read one `SharedFlow<LocationFix.Update>`
  on `IosRecording` (K adds it in K's file); with no recording the frame's own fixes feed the dot. J wires both consumers
  once K's flow and the frame land. The process start time for the sweep's cut-off is captured in `MainViewController()`
  by the frame coder and exposed on the frame's screen-state holder; `SharedAbandonedTracks` takes it from there.
- K: J calls `NotificationAccess`; K's `requestNotificationPermission()` and `readNotificationFacts()` meet it by an adapter
  (`denied` is OFF, `notDetermined` is NOT_DETERMINED, anything else ALLOWED). J passes the shared `ReturnWatch` it is given;
  in the app it is K's `IosAlerts` instance.

### 12.7 What a simulator cannot show

Proposal section 7's table stands. For J in particular: the system prompts as a person meets them (While Using, then
precise, then notifications, possibly three in a row at a first Record); a real force-quit and relaunch giving W5; the bar
read in sunlight; a thumb on Stop and on the sheet; Location Services or a restriction set on a real iPhone; real fixes
under trees for the way back's line.

### 12.8 The a700c77 app-bundle failure: the G check's two-manager race, neither the barometer nor J

- **What failed:** `tools/g-location-check.py route` on the G harness's stdout (`a2-local` and A1 untouched). The tracker's
  update 1 is stamped 1796468100000; the wrapper's fix 1 is 1796468099916 and its fix 2 1796468109612. So the tracker's own
  manager was handed a fix (100.0xx s) that the wrapper's manager never was, after the wrapper's first. The check already
  allows the other direction ("an update from before the wrapper's first fix", run a150b42's case), not this one.
- **Not caused by the merge or by J:** between 918c4e4 (green) and a700c77 nothing changed in `LocationRun.kt`,
  `IosLocationTracker.kt`, `CoreLocationWrapper.kt` or `tools/g-location-check.py`; `shared/`'s only change at the pin is
  the three sweep files; the barometer touches the recording holder's pressure provider, which the G harness does not use.
- **Flaky, shown by a rerun:** attempt 2 of the same run, same commit, passed, its update 1 again from a fix the wrapper
  never saw, this time before the wrapper's first ("printed, not matched").
- **For the G check's owner, not changed here:** the check could treat an update from a fix the wrapper never saw as
  printed, not matched, in both directions (for example, any update whose floor lies between two consecutive wrapper
  fixes more than a second apart). The file is G's; J does not edit it.

### 12.9 Words since -306

W6 and W7 are now the owner's widened words (RECORD -323): W6 "If your iPhone is silenced or in a Focus, Forager's alerts
may not be heard or felt."; W7 "Notifications are off for Forager, so its alerts won't reach you while Forager isn't on
screen." The bar's tests compare with the constants; `w6AndW7AreTheOwnersWidenedWords` holds the constants to the
letter. Its run is the one this push starts (see the hand-back).

### 12.10 K merged, the -319 consumers wired (RECORD -325)

- **3262968:** `origin/app` merged (9be619d, K). app.yml's conflicts kept both sides; the holder now takes its watches, so the
  rig passes K's on a recording centre (needed for the merge to compile).
- **4bebcc3:** `RecordingControl.fixes`, met by `IosRecording.fixes`; the controller's separate position source is gone, so
  the way back reads the recording's own fixes. `AlertsNotificationAccess` reads K's `NotificationAuthorization`: OFF only
  for DENIED (K's `notificationsOff`), provisional and ephemeral as allowed, no answer or an unknown value as UNKNOWN (no
  prompt, no W7; `NotificationState.UNKNOWN` added for it). The rig runs K's `IosAlerts` end to end: the holder begins and
  feeds the watch the screen reads, and the arrival and way-back tests send every fix through the holder. New:
  `AlertsNotificationAccessTest` (2) and `aScreenJoiningMidRecordingDrawsTheWayBackFromTheNextFix`. app 47617471832:
  **failure**, one test: the way back was drawn from fix 20 (the conflated collector was still on the walk out when Return
  was tapped) and the test read that as fix 21's. A test race; the screen drew the newest fix it had. shared 47617471886
  success.
- **43aa0b0:** the two tests wait for the way back from the fix they sent; the joining test lets every earlier fix through
  first. app 47619177169 success, attempt 1: 94 simulator tests, 0 failures, "all 16 classes ran".
- **N3, a collector joining mid-recording:** a screen started in the middle of a recording sees the recording and the
  return at once (both are state), and has no way back until the recording's next fix, about a second; it is never handed
  an older fix. No gap beyond that one fix was seen on the simulator. K's flow unchanged.
- **The dot** is not wired: it waits for the frame's `usePositionFixes`.
- The two commits were not split into red and green: 4bebcc3 rewires existing tests and adds two.

## 13. Drawn on the frame (RECORD -340), before the code

The frame is in `app` (b347bb1), merged here (84f885e; `shared/` taken from `app`, whose pin at Forager 5ab4ed49f already
carries the sweep's copied tests). The planner's instruction (-340): the pill in `clusterPill`, the navigation card in
`topCard`, the way back in `mapLayers`, the dot through `usePositionFixes(IosRecording.fixes)` during a recording, J's
messages through `FrameMessages`, the Stop sheet and "Exit navigation?" through the sheet host, W5's sweep from
`processStartEpochMillis`; the frame behind its `map-frame` argument.

**What is drawn, in Android's forms** (`TrailheadControls.kt`, `RouteHomeLayers.kt`, `MapIconBarAccent`, at Forager
`pre-main`): Record a round badge (red dot; filled red with a stop square while recording), Return a directions mark,
dimmed and taking no tap before a recording, an X in a circle while returning (primary colour, red off track); each a full
48 by 48 square; the vertical pill only (the landscape L comes with the frame's, -331). The card: the distance home as the
one figure with the shared `DistanceKind.BY_TRAIL` words ("0.4 mi by trail"), a status line (Android's waiting words, "Unable
to calculate route", or "Arrived"), and the X; no compass words (the strip says "Compass unavailable"). The way back: the
line at Return in the passed grey (5 dp), the line ahead in Android's blue (6 dp), faded to grey while withheld. The sheet
and the prompt: Android's words and buttons in the frame's host; a swipe or the scrim counts as Keep. The top card is only in
the slot while the display is up, so the strip shows no empty card otherwise. The binding (`RecordScreenProcess`) is made
once per process over the frame's holder; `MapFrameLaunch.kt` (the frame's file) passes J's slots, a one-line change.

**Not drawn, decided here:** the walked line while recording (proposal 4.1) is not among -340's items; not built.

**Tests, red first.** T: the five UI tests in `ForagerAppUITests/RecordScreenUITests.swift` (coordinate taps; the system's
notification prompt answered at its Allow button's place) and the frame not yet passing J's slots, so each is predicted red
at "no Record in the cluster"; the Kotlin tests green (`WayBackLayersTest` new). The rig's and the sweep test's points move
to synthetic ones near 0,0 (RECORD -331; the dispatch's "no coordinates"). C: the slots passed; predicted green on all
three workflows. Plant (`app-record-screen-plant`, reset): Stop stops at once with no sheet; predicted red in
`stopRaisesTheSheetAndOnlyStopRecordingStops` (Kotlin) and in the four UI tests that stop through the sheet
(`testRecordStartsAndTheStopSheetStopsOrKeeps`, `testDuringAReturnTheLitReturnAndTheXAskBeforeExiting`,
`testTheWayBackLineAndTheDistanceAreDrawn`, `testRecordScreenshotsInDark`), not in `testW5AfterForagerIsClosedDuringARecording`.

### 13.1 Built so far, and the one open item (simulator-checked)

| Commit | What | app run | Result |
|---|---|---|---|
| 564e41e | T: UI tests, composables, binding; slots not passed | 47744525405 | red as predicted: the five record UI tests at "no Record in the cluster"; also the frame's `testADragStopsAtTheStripAndAtTheTabBar` (517 vs 772), with J not on the frame, passing on every later head. brouter 47744525448: `jvm-production` a 503 download, failed job rerun, success; shared 47744525419 success |
| 4386fa4 | C: `MapFrameLaunch.kt` passes J's slots | 47758641218 | 20 of 22 UI tests: J's Record/sheet test read Record under the open sheet (hidden from accessibility by the frame), the way-back test found no line |
| c386ab2 | those two tests fixed | 47784663821 | 21 of 22: the line test's rule counted the dot's blue (1800 before Return) |
| 791fd70 | layers in the map from its first frame; a probe; the rule to Android's blue | 47807919464 | 21 of 22: "0 line-like pixels; layers given atReturn=6;ahead=5" |
| e72d8bb | source and layer made together on each change | 47848937554 | the same; and K's `IosRecordingAlertTest` once "Expected forager.off-track, actual forager.sundown" (run at about 19:00 UTC) |
| fb0f234 | lines only with two points; ahead as `GeoJsonData.Features`, at Return as `JsonString` | 47897837228 | the same: 0 blue, 0 grey, 6 and 5 points given |

Passing on every head from c386ab2: Record and the Stop sheet (Keep keeps, Stop stops), "Exit navigation?" from the lit Return
and from the X (Keep and Exit), W5 after a force-quit and relaunch, the dark screenshots, and the system's notification prompt
at the first Record answered; the frame's own 17 UI tests; the Kotlin simulator tests.

**Open: the way back's line is not drawn on iOS.** The display shows the distance ("410 ft by trail", the shared route's
figure), the layers' composable is composed with 6 and 5 points, and nothing of either line's colour is on screen, in either
GeoJSON form. Not explained; ruled out: the slot being composed late, a source changing under its layer, the data's form,
the anchor (MapLibre Compose's default is `Top`). MapLibre Compose 0.20.0's iOS runtime does implement GeoJSON sources
(`MlnFfiStyleBinding.addGeoJsonSource`). Next steps, not taken: read the rendered features back through the frame's
`MapState` (`queryRenderedFeatures`), or draw one fixed line at launch under the test argument, to tell "not added" from
"added and not drawn". Each try waits hours for a macOS runner.

Not done yet: the planted control on a green head (its run on c386ab2 was cancelled before it ran).

### 13.2 The way back's line: drawn on macos-15, never on macos-26; cause not proven

**What was tried, each after a run with no line** (every one of these ran its UI tests on a `macos-26` runner):

| Head | Change | app run | Line |
|---|---|---|---|
| 4386fa4 / c386ab2 | first build; test fixes | 47758641218, 47784663821 | none |
| 791fd70 | the slots' lambdas in place from the frame's first frame (the map composed with J's layers from its start) | 47807919464 | none; the probe: layers given 6 and 5 points |
| e72d8bb | each line's source and layer made together, again when its points change | 47848937554 | none |
| fb0f234 | lines composed only with two points; the line ahead as a geometry (`GeoJsonData.Features`), the line at Return as text | 47897837228 | none, in either form |

**The diagnosis run** (the planner's, with the researcher's reading of MapLibre Compose 0.20.0's FFI runtime: GeoJSON data
installed asynchronously, a failed install leaving an empty source): head 673f608, `full.yml` 47973184102, app 47974137663,
its `app-ui` job 147167253042 on a **`macos-15`** runner (RECORD -355). 22 of 22 UI tests passed. The line ahead's blue
4,284 pixels, the passed grey 408; two fixed diagnosis lines (one with synchronous tiling) drawn from launch;
`queryRenderedFeatures` found features in every J layer (`qAll=7`); the style `Ready`; no `SourceDataFailed` or
`StyleLoadFailed`; no MapLibre line in the simulator's log filtered for "Could not" or "GeoJSON" (only `apsd` noise).

**What it shows, and what it does not.** The drawing code did not change between fb0f234 (no line) and 673f608 (line); the
difference is the runner: every failing `app-ui` ran on `macos-26` (e.g. job 146905104570), the passing one on `macos-15`.
The diagnostics never ran on `macos-26`, so the runner image (its GPU or Metal stack) is the likely cause and is **not
proven**; a race that this run happened to win is not ruled out by one run. **A real iPhone must show the line at the phone
check** (walk out, Return: the bright line ahead to the start over the grey line at Return).

**Afterwards (889b884):** the diagnostics removed (RecordMapDiagnostics.kt; the fixed lines; the rendered-features text; the
line in `MapFrame.kt`, the frame's file, which is now as in `app`; app.yml's log step; the test's diagnosis argument, colour
counts and prints); the probe's points readout kept under the test argument. The line test is strict on every runner: after
Return more than 100 pixels of the line ahead's blue and more than 50 of the passed grey around the dot, fewer than 20 of
either before.

**The plant, rebuilt locally on 889b884** (`app-record-screen-plant` 33cdf66, not pushed): Stop stops at once with no sheet.
Predicted red: Kotlin `stopRaisesTheSheetAndOnlyStopRecordingStops`; UI `testRecordStartsAndTheStopSheetStopsOrKeeps`,
`testDuringAReturnTheLitReturnAndTheXAskBeforeExiting`, `testTheWayBackLineAndTheDistanceAreDrawn` and
`testRecordScreenshotsInDark`, each where it stops through the sheet. Predicted green: everything else,
`testW5AfterForagerIsClosedDuringARecording` among them.

**Waiting:** the full check on the cleaned head and the plant's run (the planner dispatches, one piece at a time); moving the
binding onto the Journal's database holder (-346) and the evening lines in the card (-348), when those pieces merge.

### 13.3 On the frame's part 2 (151bf34, not yet in `app`), locally

Merged locally (5decc62: app.yml's two test lists, both sides kept; `MapFrameLaunch.kt` taken from part 2). J then installs
once at launch in the process's slots (cf6324e): `clusterPill` the pill, `topCard` the card (drawing nothing while the
display is not up; the slot is not swapped), `addMapLayers("record", 0, …)` the way back; `MapFrameLaunch.kt` gains one call,
`installRecordScreen(p.state, p.slots)`. No `MapFrameSlots` is made per composition any more, so step 2's and the Journal's
slots are kept. New: `RecordFrameSlotsTest` (J beside another piece's map layers, nothing refused). The plant rebuilt on
cf6324e (9d9efe4), its predictions unchanged.

**Seen, not changed:** the strip draws its 1 dp line and the card's box whenever `topCard` is set, so with the card always
installed a divider shows under the position even when no navigation runs. Either the frame hides the divider when the card
draws nothing, or J sets `topCard` to null outside navigation and back (the same instance, which the slot allows); the
planner's instruction was "no slot swapping", so neither is done here.

**Not done, proposed:** part 2 adds `landscapeClusterPill` (the landscape L). J's pill can lay itself sideways
(`RecordPill(horizontal = true)`); not installed, since the instruction named three installs and the frame's own landscape
tests install test content there.

### 13.4 The planner's two decisions after part 2 (5f5861e), locally

- **The divider:** J puts its one card instance in `topCard` only while the display is up and takes it out otherwise
  (`syncTopCard`, on the main thread), so the strip draws no divider or empty box when nothing navigates; the frame's branch
  is untouched. Tests: `RecordFrameSlotsTest` (no card outside navigation; the same card put back three times, never
  refused); the exit UI test asserts no `frame.topCard` before Return and after Exit.
- **Landscape:** `landscapeClusterPill` holds the pill sideways (`RecordPill(horizontal = true)`: Record outer, Return
  inboard, as Android's `landscapePill`). Under the frame's own test-slots argument the frame's test content is installed
  first and J's is refused, so the frame's landscape tests are not changed. New UI test:
  `testRecordStartsAndStopsInLandscape`.
- **The plant** rebuilt on 5f5861e (24f9e6d): predicted red now also in `testRecordStartsAndStopsInLandscape` (it stops
  through the sheet); the rest of the predictions as before.

### 13.5 Step 2 merged (2defe66), the evening lines in the card and the prompt's order (a9b7ad1), locally

- **The card, as Android's today** (Forager pre-main c38f2f5e2: `ui/availability/NavigationCardParts.kt:65-100`, the left
  part, a divider the parts' height, the right part; `NavigationCardRightPart.kt:35-70`, the right part: the evening stack,
  and under it the status words, the owner's H2; `NavigationInfo.kt:356-420`, whether the evening line breaks at the
  "▪︎"): the figure on the left; a 1 dp divider between 8 dp gaps; on the right, centred, step 2's `NavigationCardEvening`
  (`eveningBreaks` over `cardEveningWidths` with the card's own widths: the parts, the divider, the widest figure) and
  the status words under it; the X. Departures, each because iOS step 1 has no compass: no turn line, no next-turn reserve,
  and the daytime line Android holds empty in the right part when no evening line shows is not held.
- The lines come from a read-only `Step2ScreenModel` J makes over the same `IosAlerts` (recording, sundown, Back by);
  nothing is written or refreshed through it. Cleaner, proposed: `installStep2Screen` hands its own model to J.
- **The prompt before Back by** (the planner): Back by needs a recording (step 2's panel reads K's watches' track). The first
  Record's notification prompt is now asked at the tap, once location allows the start and before the holder begins, not
  awaited, so the recording does not wait for the answer; W6 and W7 follow the answer. This reads -305 answer 4's "after the
  recording has started" as "at the start, before Back by can be set"; said here so it can be ruled otherwise.
- Tests: `theFirstRecordsPromptIsAskedBeforeTheRecordingBeginsAndTheRecordingDoesNotWaitForTheAnswer` (Kotlin: asked with
  no recording track; the recording runs while unanswered; W7 after the answer); `testTheEveningLinesMoveIntoTheCardDuringAReturn`
  (UI: Back by +1 h, the strip's line leaves for the card during the return and comes back after Exit).
- The plant rebuilt on a9b7ad1 (dcda36c); the evening test added to its predicted reds (it stops through the sheet).

### 13.6 The planner's two answers (a885e31), locally

- **The prompt's order, the owner's:** -305 answer 4 stands ("First Record", "after the recording has started"). The prompt
  is requested right after the start, in the same turn, not awaited; W6 and W7 after the answer. 13.5's reordering is
  withdrawn. Test `theFirstRecordsPromptIsRequestedRightAfterTheRecordingStartsAndIsNotAwaited`: when it is asked, K's
  watches and the holder already carry the track; the recording runs while it is unanswered; W7 after the answer.
- **What protects Back by, as step 2's panel is today** (`Step2ScreenModel.chooseBackBy`): it sets Back by whenever there
  is a recording, whatever the notification status; N3 shows only for DENIED (`notificationsOff`), so with the status
  still not determined a Back by is set and nothing is said. What keeps that from happening is the system alert being
  modal: requested in the start's turn, it covers the panel until answered. No real user path past it was found: a
  recording starts only through Record, which requests the prompt; the remaining cases are step 2's own test hook
  (`step2-test-recording`, which begins the watches with no Record) and a request the system does not present (an
  error), after which the panel would set Back by silently with the status not determined. Not fixed, as instructed.
- **One model:** `installStep2Screen` keeps its one `Step2ScreenModel` reachable (`step2ScreenModel()`, a 9-line change
  in step 2's file, by the planner's leave); `RecordCardEvening` reads it; J's second model is deleted. The UI test
  compares the card's Back by piece with the strip's line, then again after Back by changes (+1 h a minute later: the
  strip shows Back by only in its last hour, so +2 h would not show there).
- **The plant** rebuilt on a885e31 (c43033b), predictions as in 13.5 with the renamed prompt test among the greens.

### 13.7 The Journal merged (d584f15); the record screen on the one database (3165b33), locally

- `RecordScreenProcess` opens through `ForagerDatabaseHolder.of(frame.processStartEpochMillis)` and W5 reads its
  `sweptOnce()` (`HolderAbandonedTracks`); J's own sweep (`SharedAbandonedTracks` and its test) is removed. One database,
  the sweep before the first read, whoever reads first (-346, -348).
- `RecordScreenDatabaseTest` (simulator): the record screen and the Journal's `holderTrackSource` over one holder open once
  and share one sweep; W5 is told of the track a killed earlier process left; the recording started in this process is
  never ended by the sweep and the Journal lists it with no end ("recording"); after Stop the Journal's next read has it
  finished.
- **The Journal's list against a recording, as the code is today** (`JournalPage.kt:67`, `LaunchedEffect(Unit) { state.load() }`;
  `JournalState.load`; a row reads "recording" while the track has no end, `TrackTexts.kt:34`, `:79`): the list is read
  once each time the Journal page is composed, which in the frame is each time the Journal tab is entered. Record and Stop are
  on the Maps tab, so the usual path (record, open Journal: "recording"; back to Maps, Stop, open Journal: finished) works by
  re-entering the tab. What does not update in place: anything that changes the recording while the Journal tab is open, the
  recording stopped by a lost location permission (the holder's halt) or by a stop from elsewhere; the row keeps reading
  "recording" until the tab is entered again. That is the reload-on-change the Journal's coder is fixing on
  `app-journal-followup`; nothing changed here.
- **The plant** rebuilt on 3165b33 (a51339f), predictions as before with `RecordScreenDatabaseTest` among the greens.

### 13.8 The independent review of a7e190d, and the owner's S2 and S4 rulings (fd7bddc, f38d50e, c1dc017), locally

Not run yet: no push in this round, so every test below is compiled (the app and its iOS tests compile for the simulator)
and none has run. Android citations are to Forager pre-main b9f839ca4 as read in earlier rounds, or, where marked, to the
MGRS worktree's a428fa292 read today (its line numbers differ by about ten in `TrackRecordingViewModel.kt`).

| Item | What Android does today | Built here | Tests |
|---|---|---|---|
| S1 failed start | "Couldn't start recording." (`TrackRecordingViewModel.kt:527`; a428fa292 `:516-517`); a second recording refused with `track_recording_already_recording` (`strings.xml:10`; the guard `:477-490`) | the same two strings, the second when the holder has a recording, the first otherwise | `aStartThatFailsSaysSoAndRecordsNothing`, `aStartRefusedBecauseAnotherRecordingRunsSaysAlreadyRecording` |
| S2 failed end | logs and says nothing (`TrackRecordingService.kt:356-360`) | the owner's ruling, "Tell me, on both phones": the screen shows no recording; one more try at once; if it fails, "Couldn't save the end of your track. It will be saved the next time Forager opens." once for that track (never twice, however often the failure is reported), in a bar that stays until dismissed (the planner, 2026-12-10); tried again, silently, each time Forager becomes active; kept from W5 (`EndRetries`) | `aStopWhoseEndFailsShowsNoRecordingAndIsEndedOnTheNextTry`, `w5IsNotToldOfATrackWhoseEndFailedAfterAStop`, `aStopWhoseEndCannotBeSavedSaysSoOnceAndIsEndedWhenForagerIsActiveAgain` (the Journal's line then shows its figures), `anEndSavedOnTheTryAtOnceSaysNothing`, `theEndNotSavedBarIsToldExactlyOnceAndStays` |
| S3 another owner's card | (none: Android has one card) | `syncTopCard` sets the slot only when it is empty and clears it only when it holds J's card; the dot's source is put back after a recording; the install gate kept only for the Journal's own test launch (`journal-test`) | `anotherOwnersCardIsLeftAlone` |
| S4 failed track read | keeps the last track (`TrackRecordingPoller.kt:85-110`, `onSuccess` only) | the same; and the owner's ruling, "Unable to calculate route", on both phones: three failed reads in a row with none ever worked put Android's existing words in the card in place of the dash (no waiting words under them) and in Return's VoiceOver label in place of the waiting words; a read that works clears it (`TrackReadStatus`, a stand-in for :shared's coming rule) | `aFailedReadKeepsTheLastTrack`, `aTrackNeverReadSaysUnableToCalculateRouteUntilARead`, `theTrackReadRule` |
| S5 fix accuracy | the route's fix passes the mode's accuracy ceiling and a provider that may act (`TrackRecordingLocationFixes.kt:109-116`; `RouteHome.kt:147`, `PathHome.kt:41`); Return's figures from every fix (`:117`) | the same (`WayBackTicks.onFix`, HIGH_ACCURACY as Android's Record, `MainActivity.kt:692`) | `aCoarseFixMovesTheLabelButNotTheWayBack` (500 m fix) |
| S6 starting | Record waits for the start (`TrackRecordingViewModel.kt:469-530`), nothing drawn | a `starting` state: further taps ignored; Stop while starting stops nothing | `aSecondTapWhileStartingIsIgnored` |
| S7 sweep failure | a failed sweep tried again by the next screen (`AbandonedTrackSweepOnce.kt`) | cancellation passed on; a failure tried again at the next Record, never "none" | `aFailedSweepIsTriedAgainAtTheNextRecord` |
| S8 per-fix cost | poll every 15 s (`POLL_INTERVAL_MILLIS`), route every 5 s while returning (`ROUTE_TICK_MILLIS`; a428fa292 `:854`, `:857`; `TrackRecordingRouteTicks.kt:52-66`) | the same (`WayBackTicks`); the GeoJSON and layers made once per route | an 8-hour walk: before, the whole track read on every fix (about 28,800 reads of up to 5,760 rows, and a route search per fix while returning); after, 1,920 reads, and one route search per 5 s while returning |
| Arrival ring | a ring with a check at the start while "Arrived" holds, the line ahead gone (`RouteHomeLayers.kt:137-150`, `:222`, `:336-361`) | the same (`ArrivedRingPainter`, `WayBackLayers`) | through the arrival test (state); not yet seen in a screenshot |
| VoiceOver, Stop | Stop in the error colour and a spoken pane title, "Stop recording?", nothing else spoken (`StopRecordingSheet.kt:84-101`, RECORD -2296) | the same: the pane title on the sheet's content, Stop in red; no new spoken words | (none new) |
| Dynamic Type | (n/a) | the card at the largest accessibility size, its parts inside it | UI `testTheNavigationCardAtTheLargestTextSize` (in the large-text step) |

UI tests added (S9): `testTheStopSheetClosedWithoutAChoiceNeverStopsTheRecording` (scrim taps high up, at the left halfway
down and just above the sheet's edge; a swipe down from the grabber; a rotation with the sheet up: none stops the recording,
as Android's `onDismissRequest = onKeep`, `StopRecordingSheet.kt:63-64`); `testRecordReturnAndTheXTakeATouchAnywhereOnThem`
(each control at its centre and 4 pt in from each corner, the frame's `samplePoints`). The way-back test prints `RECORD-SCREEN pixels on <runner>` on a
pass too; app.yml hands the runner's label in (`TEST_RUNNER_FORAGER_RUNNER_IMAGE`) and prints the lines. Kotlin tests added
for a halt during a Return (`aHaltDuringAReturnEndsTheReturnAndSaysWhy`) and a second Return after Exit
(`aSecondReturnAfterExitDrawsTheWayBackAgain`); W5 with the Journal reading first is in `RecordScreenDatabaseTest`. A
reduced-accuracy start was already covered (`reducedAccuracyAsksForPreciseOnceThenStartsOrSaysW4`).

The route's tick now follows the watch's return (`watchReturn`), not Return's tap, so a screen joining during a return
(N3's test) draws it too.

**What happens, as read, not tested:**

- *Precise Location turned off during a recording.* Android's code has no path for a drop from fine to coarse: its
  permission check passes with either (`LocationPermission.kt:27-31`, a428fa292), the tracker checks it only when it
  registers (`AndroidLocationTracker.kt:65-68`), and the recording stops for the permission only on `PermissionDenied`
  (`TrackRecordingService.kt:203`). So Android's app says nothing. (Android's system ends an app's process when a
  permission is revoked in Settings, which would end that recording; that is platform behaviour, not in Forager's code,
  and not observed here.) On iPhone the authorization stays allowed, so there is no halt and, as on Android, nothing is
  said: Core Location's fixes become coarse; the session's sampler drops them for the track (its accuracy ceiling); the way
  back's dot and route stay at the last fix that passed the gate; Return's figures and the map's dot move with the coarse
  fixes; the Journal later counts the dropped ones ("N more not shown (coarse fixes)"). Inferred from the code, not run.
  **For the owner's list:** whether the walker should be told on either phone (no words exist for it; none added).
- *Location lost before J subscribed.* The screen seeds what it has seen with the holder's halts when it starts, so a halt
  older than the screen is not told. In the app the screen is made with the holder, at the frame's first build, before any
  recording can start, so no halt can predate it; halts are held in memory only, so a halt in an earlier process is not
  told at the next launch either (that track was ended by the holder, so W5 does not count it).

**S2's bar and the Journal's Undo** (the frame's queue, `FrameMessages.kt:40-50`; the Journal's `JournalState.kt:64-70`,
`:111-127`). A bar that stays until dismissed holds the queue. A delete made while S2's bar shows waits behind it: its row
stays in the list (only a pending delete whose own bar is showing is hidden) and nothing is deleted until S2's bar is
dismissed, after which "Track deleted" with Undo shows for its own long time and the delete is written when it ends. If
Forager is closed first, the waiting delete is never written and the track is still there at the next launch (the queue's
stated rule, settled by its owner). Nothing is lost and the person always sees the Undo before a delete is written; what
they see is a delete that does not happen until they dismiss the S2 bar. The same is already true behind W5 and the
location-lost bar. S2's bar posted while an Undo bar shows waits for that bar's time.

**For the shared rule's arrival (S4):** no `when` over `RouteWithheldReason` on this branch's app code; `WayBack.kt:41`
matches `is RouteHome.Withheld` and reads only its hop band. `TrackReadStatus` is the one place to replace.

**The plant** rebuilt on 62d519f (f9dffe2): predicted red, Kotlin `stopRaisesTheSheetAndOnlyStopRecordingStops`; UI, every
test that opens the Stop sheet (the three new ones among them). Predicted green: everything else, the new Kotlin review and
ruling tests among them.

### 13.9 The second independent review (of daad35a), locally: e83bb81 (tests first), 7e38fba

Not run yet: compiled only (the app and its iOS tests), as in 13.8. Android citations are to Forager `stop-end-route`
c5d4fb5c3 (the Android side of the owner's S2 and S4 rulings) unless marked.

| Item | Android | Built here | Tests (`RecordSecondReviewTest` unless named) |
|---|---|---|---|
| F1 the S2 bar after a later save | withdraws its notice (`TrackRecordingEndFailures.kt:59-61`) | the bar's handle kept per track and withdrawn when the end is saved; nothing is said | `theEndNotSavedBarIsWithdrawnWhenTheEndIsSavedLater` |
| F2 `starting` held too long | (no starting state) | cleared as soon as the start is written, before the notification prompt's answer; a when-in-use or precise prompt still unanswered 1.5 s after Forager becomes active again is given up (the system's alert makes Forager inactive while it shows), so Record takes the next tap | `aPromptThatNeverAnswersDoesNotLeaveRecordDead`, `anAnswerAfterBecomingActiveStillStartsAndTapsMeanwhileAreIgnored`, `startingEndsWhenTheStartIsWrittenNotAfterTheNotificationPrompt` |
| F3 two sweeps at once | one sweep (`AbandonedTrackSweepOnce.kt`) | one at a time behind a lock; the second finds it done | `aSecondSweepWhileTheFirstRunsTellsW5Once`, `aSecondSweepNeverTellsW5OfATrackWhoseEndFailedAfterAStop` |
| F4 the retry's end time | the Stop's time (`TrackRecordingEndFailures.kt:57`; taken at `TrackRecordingService.kt:364-365`) | the Stop's time taken in `confirmStop` and written by `endAgain` (`endIfOpen`) | `theRetryEndsTheTrackAtTheTimeOfTheStop`, `theHoldersEndAgainWritesTheGivenEndOnlyIfOpen` (the real control on a real database) |
| F7 read logging and a missing track | logs the first, the third, every 20th failure and the recovery (`TrackRecordingPoller.kt:116-131`, `:165-173`); only a read that finds the track counts (`:121`) | the same; `TrackReadStatus` now has Android's names and shape | `failedReadsAreLoggedTheFirstTheThirdAndEveryTwentiethThenTheRecovery`, `aReadThatFindsNoTrackIsNotASuccess` |

- **F1's seam** needed no frame change. J's own port changed: `MessagePost.post` returns a `PostedMessage` with `withdraw()`.
  `RecordScreenProcess` posts on the main thread and withdraws there through the frame's existing `FrameMessageHandle.dismiss()`,
  which does nothing for a bar already gone. A bar still waiting behind another is taken out of the queue.
- **F7, a missing track:** on Android a read that finds no track changes nothing, neither success nor failure. So a track
  that is missing, with no failed read, never reaches "Unable to calculate route" there, and the same is true here. The test
  shows a missing track does not count as read, so failures after it still reach the words.
- **Missing tests added:**
  - `aPermissionHaltTellsOnlyWhyItStopped`: no end bar after a halt.
  - `anHourIs240ReadsAndAnHourReturning720Routes`: `WayBackTicks` on virtual time, a fix every second; 240 reads an hour, and while returning 240 reads and 720 routes.
  - The UI test's rotation step is now strict. Android keeps the Stop sheet up through a rotation, because its activity is not
    recreated (`RecordingStopConfirm.kt:19-20`), so the test asserts the sheet is still up. It then taps Keep and checks the
    recording runs (the frame hides what is under a sheet from accessibility).
- The fields shared between the main thread and the scope's threads (`startPoint`, the sweep flag, the waiting prompt,
  the ticks' last track, fix, read status and jobs) are `@Volatile`.

**For the owner's list (no change, as the planner said):** a permission halt whose end cannot be written. On iPhone the
holder logs it, there is no retry and nothing is said; the next launch's sweep ends the track, and W5 then says
"Recording stopped when Forager was closed", which is not what happened. Android pre-main logs it only
(`TrackRecordingService.kt:305-308`, a428fa292). The Android S2 branch keeps it for its silent foreground retry
(`TrackRecordingService.kt:310-315`, c5d4fb5c3), and iPhone could do the same through `EndRetries` with no message.

### 13.10 The Journal follow-up merged (e838737): ends stored later reported; a halt's failed end retried (dec3d7c, 47e4f88)

- **The Journal reviewer's F1 for J.** An end written by J's retry (`HolderRecordingControl.endAgain`, `endIfOpen`) is now
  reported through the process's watches (`IosRecordingWatches.reportEnded`, handed to the control), so an open Journal
  turns the row from "recording" to its figures without leaving the tab. Android reports an end stored later the same way
  (`TrackRecordingService.kt:311`, `:375`; `TrackEnds.reportEndedLater` from `TrackRecordingEndFailures.kt:59`, Forager
  `stop-end-route` c5d4fb5c3). Only an end this call wrote is reported (`endIfOpen` returned true).
- **A halt whose end is not written** (taken from the owner's list in 13.9: Android now does it, `TrackRecordingService.kt:310-315`
  there). When the holder has finished a halt, J reads the track; if it is still open (or cannot be read) it goes on
  `EndRetries` at the time J saw the halt, with no try at once and no message, is kept from the next launch's W5, and is
  written, silently, and reported, when Forager is next active.
- **The test rig's failed end** is now real: a database trigger refuses the holder's own end write for that track, so
  nothing is reported for it, as in a real failure (before, the rig let the end be written and took it out again, which
  reported an end that then did not exist).
- Tests (`RecordEndsReportedTest`, simulator): `anEndStoredLaterTurnsTheOpenJournalsRowToItsFigures` (a real `JournalState`
  following the watches as the app wires it), `aHaltWhoseEndIsNotWrittenIsEndedSilentlyWhenForagerIsActiveAgain`,
  `aHaltedTracksEndIsWrittenOnBecomingActive`; dec3d7c predicted them red.

### 13.11 At the Macs (2026-12-10/11), simulator-checked: full green on df8249e

- **Verdict** (full.yml run 48701893831 on df8249ed, macos-15 runner image macos15 20261207.0585.1): "OK: all 3 runs on
  df8249ed32e90af4577ecdd337da3dedc321cc0e concluded success, every job success" and "OK:
  df8249ed32e90af4577ecdd337da3dedc321cc0e contains app's head e83873786c3ae9bd132870e3eb2c999c46d2edbc". Two earlier
  dispatches failed and each found a fault, fixed before the next:
  - 47e4f88 (run 48670424193): four new Kotlin tests waited for three points to be written, which happens only at a Stop
    (the session writes every 20 points or 30 s); and Return's label waited for the next fix when the start became known
    by the 15 s poll (`whileArrivedIsHeld...` timed out). Fixed in 7d07956. The light UI pass also ran out of its
    40 minutes with the new tests, and the dark pass then could not launch the app: 60 minutes since 702d4fd.
  - 702d4fd (run 48685124273): the line at Return counted 0 grey. At Return the line ahead lies over it, and it is drawn
    at 0.6 opacity. The test now walks back at walking pace, waits for the route to move on, and counts the blended grey
    (df8249e).
- **Pixel line** (run 48701921610): "RECORD-SCREEN pixels on macos-15 macos15 20261207.0585.1 (iOS 26.2): ahead blue 5254
  (before Return 0), at-Return grey 660 (before Return 0); layers given atReturn=6;ahead=6; status after walking back
  (none)". The plant run on macos15 20261130.0572.1 counted grey 1524.
- **The plant**, rebuilt on each head:
  - Kotlin on 702d4fd and df8249e: exactly the two predicted, `stopRaisesTheSheetAndOnlyStopRecordingStops` and
    `startingEndsWhenTheStartIsWrittenNotAfterTheNotificationPrompt`, 378 tests. On 47e4f88 there were five more, the
    faults above.
  - UI on df8249e: exactly the ten predicted.
  - On 702d4fd one unpredicted red: `Step2ScreenUITests/testTheSwitchesAndTheMarginChange` ("Sundown alerts did not
    change from 1"). It was green on the main head and in the next plant run; cause not proven (the plant leaves
    recordings running when its tests cannot stop them).
- **Seen in the screenshots:**
  - While "Arrived" is held, the evening line shows twice, in the strip and in the card (`record-arrived-light`). The
    strip gives it up only during the return itself. This is a fault, not fixed here; step 2's strip and J's card need
    one rule for the arrival hold.
  - The arrival ring stands at the start under the dot, as Android draws it; its check is hidden by the dot.
  - Walking back 50 m at 2.5 m/s, the route was withheld ("Unable to calculate route", the line faded). This is the
    shared hop rule: beyond 50 m of the newest stored point, which lags up to 30 s plus a 15 s poll. Android has the same
    rule; on a phone, at walking pace, it may show briefly. For the device list.
  - The Stop sheet stays up through a rotation, as Android's does.
  - The largest-text card keeps its parts inside it.

### 13.12 After the merge (a3db60e): `app-record-small`, locally (0ddc46f tests first, 6175ec7)

- **The doubled evening line while "Arrived" is held.** Android's strip hides the evening lines while `isNavigating`
  (`CompactMapTopStrip.kt:147-148`, Forager pre-main ac0f1843c, "not while navigating, when the navigation info shows the
  evening lines once (RECORD -950: 'Nothing repeats')"). `isNavigating` is `isReturning || isArrivalHeld ||
  navigatingToWaypoint != null` (`AvailabilityScreen.kt:248`), so the arrival hold counts. Its card keeps the lines in
  that time, decided only by fit (`NavigationInfo.kt:176-192`). Built the same here: the record screen reports its
  display for the process (`RecordNavigation`), and step 2's strip gives up the lines while it is up, the return and
  the arrival hold after it. That is one line in step 2's install and a parameter on its model.
- **Overlapping polls.** A poll's read now counts only for the poll that began it. A poll replaced by a Return, or ended
  with the recording, may still have a read under way that its cancel cannot stop; its result is dropped. Results are
  applied one at a time.
- **Tests added:**
  - The notification prompt answered after the 1.5 s give-up (the app's own grace, real time): the recording runs, and
    W6 and W7 are told.
  - F1 through the frame's own bar (`FrameMessagePost` over `FrameMessages`): the end-not-saved bar is taken down when
    showing, and taken out of the queue when waiting behind another bar.
- **The joined screen's flaky test** (app run 48726565840, `aScreenJoiningMidRecordingDrawsTheWayBackFromTheNextFix`, 21.7 s).
  - *Observed:* the run's log printed "waited for: the first screen's way back from fix 21" and then nothing more. The test
    timed out at the next wait, "the joined screen sees the recording and the return". That is before any read or fix
    matters, so the 15 s poll is not the cause. The test passed in app's two runs on the same code.
  - *Read:* the controller's `watchReturn` collected only the return watch's state and compared it with the recording id
    held in the screen's own state, which a separate collector (`watchRecording`) sets. Both start together on the
    screen's scope, on the default dispatcher's threads.
  - *Inferred:* when `watchReturn` handles the watch's current state before `watchRecording` has set the id, the return
    is judged "not this recording's". The watch's state does not change again while the return runs, so the screen never
    takes up the return. It is a product race, not a test problem. A screen that starts during a return can miss it until
    the watch next changes. In the app it is not reachable today, because the one screen is made with the holder, before
    any recording can run.
  - *Fixed:* the screen hears the watch's state and the recording id together (`combine`). A test forces the bad order,
    handing the id to a joined screen only after it has heard the watch (predicted red at 4658449 before the fix; not run).

### 13.13 `app-record-small` at the Macs (b0cb81f): two UI flakes, read, observed, inferred (41238208, 82658af4, local)

- **The grey line at Return counted 0** (app run 48726565840, attempt 1).
  - *Observed:* "ahead blue 2501 ... at-Return grey 0; layers given atReturn=5;ahead=6". The green runs gave 6 and
    4 or 6.
  - *Read:* the line at Return is the route as it was at Return. The line ahead runs from the newest stored point
    (`RouteHome.kt`, "at the most recent stored point, never projected"). The recording writes every 30 s; the screen
    reads every 15 s.
  - *Inferred:* the line at Return was given to its layer (atReturn=5) and drawn, but the line ahead, starting from a
    stored point at or beyond the walker, still covered all of it. Not a product fault: on Android the passed line is
    under the line ahead in the same way until a write takes in the walk back. The count was taken at a moment when
    there was nothing grey to see. The 5 rather than 6 points suggests the first fix at the start was not taken in
    after Record (the simulator's location had not changed); that is not proven.
  - *Fixed in the test:* it counts once the probe shows a line ahead shorter than the line at Return, the state the
    count needs, within one write and one read.
- **Back by gone from the evening tests** (run 48743786288, `testTheEveningLinesMoveIntoTheCardDuringAReturn`: "no
  Back by line in the strip" after Exit; `testTheNavigationCardInLandscape`: "no evening lines in the card").
  - *Observed:* Back by was in the card during the first return. After Exit the strip had no evening line and the
    hierarchy showed no Back by anywhere. The plant run passed the same steps.
  - *Read:* the shared Back by watch ends Back by when, during a return, the walker's fix is within 15 m of the start
    (`BackByWatch.kt:216-219`, `:245-261`; `ARRIVAL_MIN_RADIUS_METERS`), at its 15 s tick. Both tests returned from the
    start itself.
  - *Inferred:* the line went whenever a tick fell inside a return. That is Android's rule, not a fault, and not this
    branch's change (the card's evening lines do not read the strip's rule).
  - *Fixed in the test:* they walk 50 m out before any Return.
- **The arrival screenshot cannot show the line once in the morning:** both runs were at about 09:00 to 10:00 UTC, when
  the sundown line is outside its window, and Back by ends on arrival. So the strip-free check in the way-back test held
  with no line at all. The rule is held by step 2's model test; on screen it needs an evening run.

### 13.14 The second review of `app-record-small` and the planner's questions (c6d708e tests first, 6002292), locally

- **Back by ended by arrival during a return: what each phone shows.**
  - *iPhone:* step 2's strip line, the card's Back by piece, and the panel's set state and dot all read the shared
    watch's `shown`. When the watch ends the reminder, all of them lose Back by with nothing said.
  - *Android:* the same. The watch ends it silently (shared `BackByWatch.kt:216-219`). The strip's and the card's lines
    are `backByLineText(quickSettings?.backBy, …)` (`CompactMapTopStrip.kt:148`, `CompactMapPortraitNavigationCard.kt:59`,
    `MapQuickSettings.kt:163`, Forager pre-main ac0f1843c). No message exists for it.
  - The phones match; nothing to build.
- **"The first fix at the start not taken in" (5 points instead of 6): disproved.** In attempt 1 of run 48726565840 the
  line ahead at Return ends at the same screen row as in a green run (y = 1633 of 2622 in both,
  `record-way-back-light`), so the track's first point is the start in both. The difference is at the walker's end:
  the line reaches only about 60 m out (from y = 1491, against y = 1338 in the green run). The newest points were not
  yet written at Return; the recording writes every 30 s.
- **The evening line once at Arrived: unverified on screen.** The UI check passes with no line in a morning run.
  - No fixed evening clock reaches the UI tests: step 2's install reads the system clock (`Step2Install.kt:52`), and the
    sundown watch reads the alerts holder's. A positive control there needs a product test seam, so I stopped.
  - The rule is held in Kotlin by step 2's model test and the wiring test (`theDisplayReachesTheStripsModelThroughRecordNavigation`).
  - **Phone-check list:** in the evening, with a sundown line showing, Return, walk back to the start, and see the line
    in the card and not in the strip while "Arrived" is held.
- **Strip flicker at arrival.**
  - Two orders could show it: the controller set "not returning" and "Arrived" in two changes; and the strip heard the
    display through a second collector on another thread.
  - Both are fixed: the arrival is one change, and the card's slot collector now also reports RecordNavigation, so the
    strip and the card follow one value in one turn.
  - Android derives one `isNavigating` and hands it to both (`AvailabilityScreen.kt:248`; `CompactMapTopStrip.kt:147-148`).
- **The poll's reset** (`endRecording`) is now made under the lock its results are applied under. The bad order cannot
  be forced from a test without a hook inside the result's write: the write has no suspension point, so a test on one
  thread cannot interleave there. The fix holds by construction.
- **The notification-after-give-up test has never been shown red.** It would go red if the give-up cancelled the start
  itself rather than only the permission prompt's waiter (for example, `appBecameActive` cancelling the job that runs
  `tapRecord`): then W6 and W7 would never be told. It is compile-checked only, so unproven.
- **The frame-bar withdraw tests:** the queued case now asserts the post reached the bar and waits behind the other bar.
  A positive control shows the bar next in the queue when nothing withdraws it. The plant (7095627) adds a withdraw that
  does nothing, with the two withdraw tests predicted red, as the revert check, to run in CI.

### 13.15 The grey count at 0 with the line ahead already shorter (app run 48784050861), locally (694f65d tests first, 51407b9)

- **Observed:**
  - The test printed "at-Return grey 0 … layers given atReturn=6;ahead=4; status … Unable to calculate route" on the app
    code of eca2f567.
  - The screenshot it kept a moment before counting, `record-way-back-walked-light`, counted offline by the test's own
    rule (the region's commonest colour as the map, 0.6 of 8A8A8A over it) holds 1524 grey pixels. That is the same
    figure as the green plant run, from an identical-looking screen.
  - The same run's app-framework failure is `aScreenJoiningMidRecordingDrawsTheWayBackFromTheNextFix`, the join race
    fixed on this branch at 00e8d1a.
- **Read:**
  - `WayBackLayers` keyed every line's source and layers on the route's version, so all of them were made again at each
    route, every 5 s. That included the line at Return, which does not change during a return.
  - Android adds its route layers once and only sets their data (`RouteHomeLayers.kt:210-291`, `:322-324`, pre-main
    ac0f1843c).
- **Inferred:**
  - The counted image was taken in a frame where the line at Return had been taken away and not yet put back. The kept
    one, a moment earlier, had it. So my earlier explanation (13.13, the line ahead still covering) does not fit this run.
  - On a phone the line at Return can blink out for a frame at a route update. That is a product fault, small but real.
  - The line ahead is still made again at each route (unlike Android) and may blink the same way. Left open: it needs
    either maplibre-compose's source data update or a check on a phone. The first full on this branch shows whether
    the line at Return's fix holds.
- **Fixed:**
  - The line at Return is keyed on the route it was taken from (`RouteLine.atReturnGeneration`) and its points, so it
    keeps its layer through a return. `WayBackLayersTest.theLineAtReturnKeepsItsLayerAcrossRoutes` was predicted red at
    694f65d.
  - The UI test now counts the very image it keeps.

### 13.16 The second review of bdc51094: `app-record-small-2`, locally (b3089f5 tests first, abb6e5c; plant 56d3633)

- **F1:** the arrival's change is a pure function (`returnChangeAfter`), tested deterministically; the collector test it
  replaces could miss a value (a StateFlow conflates). Revert check in the plant: the return ends without "Arrived" in
  the same change.
- **F2:** `installRecordScreen` calls `installRecordScreenSlots`, which installs the slots and follows the display. The
  test goes through it: the card in its slot and the report to the strip's model. Revert check in the plant: the
  install no longer follows the display.
- **F3:** the way back's lines are specs (`wayBackLines`) that the composable only loops over, each under its spec's key
  and ids. The tests hold the specs, so they hold what is drawn.
- **F4:** the UI test samples the line at Return four times over 10 s after walking back (two 5 s route updates at
  least), keeping each image, and each must hold its grey.
  - The opacity in the line ahead's key, which changes when the route is withheld, re-makes the line ahead only. The
    line at Return is its own keyed group and is not touched by it. Before 51407b9 every line was keyed on the route's
    version, so every route update re-made the line at Return too.
  - Whether MapLibre's removal of the line ahead's layers can disturb another layer for a frame is not shown here.
- **F5:** the theme is in every line's key. Whether maplibre-compose sets a layer's colour in place is not shown, so a
  change of theme makes the lines again. The same holds for the line ahead.
- **F6:** the line at Return's key and id carry its points as well as its generation, which is 0 for every return along
  the walker's track.
- **F7:** a failure in the card's slot is logged and no longer stops the display reaching the strip.
- **F10:** `bar.current` is read on the bar's own thread; the joined test's body is indented.
- **The plant:** `app-record-small-2-plant`, now 56d3633 (8f00d08's four plants with the branch merged in, the plants
  unchanged). ffef945 was an earlier copy of the plant, never on the branch.
- **The flake after Arrived (app 48946725841 attempt 1, `testTheWayBackLineAndTheDistanceAreDrawn`):** the walk to the
  start ended at t=137.0 s and the first read gave "Arrived" (t=137.6 s); after the screenshot and the sundown check the
  X existed at t=140.8 s and was not found at its tap from t=141.3 s to 144.5 s. "Arrived" is held 10 s and then the card
  closes by itself, as on Android (`ARRIVAL_HOLD_MILLIS`, `TrackRecordingConstants.kt:23`); inferred from the times, the
  arrival came during the walk, about 10 s before the tap. A test race, not a product fault. The walk now reads the card
  after each step (and before the first) and stops once it reads "Arrived", and the test logs the margin from seeing it
  to the tap (f534a31).
- **The line at Return "missing" (app run 49023186694 attempt 2, job 150811065777, on 9bfc5d1):**
  `testTheWayBackLineAndTheDistanceAreDrawn` counted the grey `[579, 579, 0, 0]`, the first failure F4's sampling caught.
  Observed in the kept images (Labs/notes/ios-evidence/line-return-49023186694-a2/named/, 2-walked-0 to 5-walked-3):
  images 0 and 1 are the same file, "Unable to calculate route", probe "atReturn=5;ahead=4", the line ahead faded, the grey
  showing north of the dot and, by its colour, under the faded line too; images 2 and 3 are the same file, "396 ft by
  trail", "atReturn=5;ahead=6", the line ahead current and opaque from just north of the dot to the start, over the whole
  grey line and wider than it. Nothing else on the screen changed (dot, camera, theme). The test's gate had passed on the
  withheld, faded line ahead; the next current route ran from a written point still north of the walker (inferred: a point
  is kept every 5 s and 5 m, written every 30 s, read every 15 s). Verdict: a test fault, inferred, about 85 %; whether the
  layer was still in the style under the line ahead could not be seen. `app-return-cover` settles it from the app's side:
  the probe reads `atReturnPresent` (the style's layers hold the line at Return's current id), `current`, `version` and
  `uncoveredDp` (how much of the line at Return lies clear of the line ahead and its casing); the test walks on to place
  1.6 and stands, gates on a current route leaving 10 dp clear, asserts presence in all four images (read before and after
  each) and the grey only in an image whose two reads share a route version and leave 10 dp clear. Plants on
  `app-return-cover-plant`: the line at Return left out while the route is current (red at presence in image 0), and its
  key and id on the route's version as before 51407b9 (red in Kotlin; in the UI test presence is read every 3.5 s and a
  remade layer is missing for milliseconds, so it is not relied on there).
- **The Exit tap after the hold (app run 49172315801, on 608fddd):** "Arrived" was read up to about 4.5 s after its 10 s
  hold began and the tap followed about 6.5 s of pauses and lookups later, after the card had closed (the log, the kept
  images: Labs/notes/ios-evidence/exit-hold-49172315801/); the walk now reads the card during each step by one
  accessibility snapshot that also gives the X's frame, the sundown line and the record probe's `heldAtMs`, taps straight
  from it, and asserts the margin (the hold's start plus 10 s, less the tap's own down time from the UIKit watcher, both on
  system uptime) at 3 s or more.
