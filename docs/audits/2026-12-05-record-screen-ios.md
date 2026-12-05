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
