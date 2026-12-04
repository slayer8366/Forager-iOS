# The record screen on iOS: Record, Stop and Return, the permission flow, what the map shows, and the off-track alert

A proposal from Yarrow Legend, the iOS designer, 2026-12-04. It answers dispatch
`docs/dispatches/2026-12-04-design-record-screen.md` (branch `records-after-236` at `d7da328`), under RECORD -302 and
-304, for steps J (the screen) and K (the alert) of research R-1's order. It is a proposal. Nothing here is decided,
and nothing here is code. The owner rules on every choice a person would see.

## How to read this

**Bases.** Forager-iOS `main` at `b9ef87e`, `app` at `3c4d7a6`. Forager `pre-main` at `2664a2dcb`. A Forager path
below is under `app/src/main/java/com/zynergylabs/forager/app/` at that commit unless it starts with `shared/` (then
it is under `shared/src/commonMain/kotlin/com/zynergylabs/forager/app/`) or with `app/`.

**Marks.**
- **[read]** I opened the file at that line today.
- **[R-1]** taken from research R-1 (`docs/research/2026-12-02-step1-recording-way-back.md` on
  `research/step1-recording`), not opened again by me.
- **[source Sn]** from the numbered source in section 10, fetched today. Apple's pages were read through the site's
  own data file for each page.
- **[helper Sn]** the page was read by a small helper model that answered my questions about it; I did not read the
  page's own text. Treat as a summary.
- **[general]** from general knowledge of iPhones, not checked against a source today. Treat as unverified.
- **[inferred]** my reasoning from the things above.

**What I did not do.** I saw no render of either app. I ran nothing, on a phone or a simulator. Other makers' apps
are described without their names, as in my first proposal; Apple's own apps and documents are named.

**The rulings this proposal stands on, quoted, not re-asked** (RECORD -244, -245, -282, -284 unless marked).
- The look: "Forager look, iPhone behaviour (Recommended)".
- Going back: "iPhone habits (Recommended)".
- Sheets and dialogs: "Android's, iPhone rules (Recommended)".
- Toasts: "App's message bar (Recommended)".
- Permissions when recording: "Nothing extra (Recommended)".
- The recording mark: "Blue mark now, Live Activity later (Recommended)".
- Silent mode: "Accept and tell (Recommended)".
- The map's controls: "Designer's picks (Recommended)", recorded as "the map's controls as on Android, clear of the
  cut-out and home bar".
- The location prompt's words: "Record and find the way back": "Forager uses your location to record your track and
  show you the way back, including while the screen is off during a recording."
- The permission request: "Fix 2 and 3; prompt with the screen (Recommended)": it is built with the record screen.
- The order: "Designer's order (Recommended)"; the way back: "Walked track first (Recommended)".
- Simulator checks: "Device check will have to be ran by simulator" (RECORD -242).
- From Forager's `CLAUDE.md`: "My idea is that nothing should fully obstruct the map view. All map chrome gets 80%
  opacity as a result."; "Don't make me think."; "Info that changes and shares a line with other text should get its
  own window so it doesn't shift all text on the same line."
- From Forager's QA philosophy: "Partial or failed results are reported as such, never presented as success."; "My
  goal is that for each failure, there is another method available that can help fill the gaps".

Where a question in section 8 touches one of these, its first option is the ruling, and no option that departs from
it is marked Recommended.

## 1. Two corrections to my first proposal

Both were found today by reading the Android code again. The owner ruled on my first proposal's wording, so both are
brought back as questions (Q1 and Q3) with the ruling first.

**1.1 Where Record and Return are on Android.** My first proposal said "Record and Return sit together on the strip
at the top (`ui/availability/TrailheadControls.kt:135`)". That was wrong. They are a small pill of two buttons that
sits **under the five map buttons, inside the same cluster**: "The vertical control pill at the bottom right, below
[MapIconBar]" (`ui/availability/TrailheadControls.kt:124`), placed by the cluster
(`ui/availability/CompactMapIconCluster.kt:105` to `:121`). [read] The cluster is what the person drags to either
side and to a height, and it stays there. So "as on Android" means the pill travels with the cluster. This is better
for a thumb than the top strip would have been.

**1.2 How navigation is ended on Android.** My first proposal said navigation "is ended by the exit control already
on the navigation display, which opens the same 'Exit navigation?' prompt". On Android the exit control does not open
the prompt. The X on the display and the lit Return button both end navigation at once; only the system Back button
raises "Exit navigation?" (`ui/availability/NavigationHud.kt`, the opening comment's part "The exit": "two direct
exits, kept deliberately", "System back is not an exit"; the prompt is
`ui/availability/AvailabilityNavigationUi.kt:455` to `:461`). [read] An iPhone has no Back button, so the question
is what the X does there. Q3.

## 2. The controls

### 2.1 Android today [read]

- **The pill.** Two buttons, Record above Return, in the cluster under the five map buttons
  (`TrailheadControls.kt:161` to `:187`, `:204` to `:211`). In landscape the pill turns sideways, Record under the
  buttons' column and Return beside it (`CompactMapIconCluster.kt:124` to `:138`). Each button takes touches across
  a full 48 by 48 square (`TrailheadControls.kt:215`). The pill is map chrome at 80%.
- **Record.** A red dot in a round badge. While recording it is a filled red badge with a stop square. The shape
  stays round in both states, "the shape must not flip under the finger" (`TrailheadControls.kt:163` to `:170`). Its
  spoken labels are "Start recording track" and "Stop recording track" (`:164`).
- **One tap starts, one tap stops.** There is no confirm on Stop (`MainActivity.kt:670` to `:693`;
  `ui/track/TrackRecordingViewModel.kt:644` to `:651`). Stopping saves the track and drops an end marker. A stopped
  track cannot be taken up again; the next Record starts a new track (`TrackRecordingViewModel.kt:459` to `:519`).
- **Return.** A directions icon. It is dimmed and takes no tap until a recording is running
  (`TrailheadControls.kt:180`). Its spoken label is "Return to vehicle — start recording first", then "Recording —
  waiting for a fix to compute the way back", then the bearing, distance and height to the start
  (`ui/availability/ReturnControlText.kt:28` to `:52`). A tap starts the return
  (`TrackRecordingViewModel.kt:728` to `:751`).
- **While returning,** Return is an X in a circle in the app's main colour, labelled "Stop navigating"
  (`ReturnControlText.kt:25`, `:30`; the owner: "The navigation icon should turn into an X circle to let the user
  know it's used to exit navigation"). While off track its colour is the error colour (`TrailheadControls.kt:181`
  to `:185`).
- **The cluster** can be minimised to a handle; side and height are kept across restarts and the minimised state is
  not (`ui/availability/MapIconClusterPositionState.kt:54` to `:61`).

### 2.2 iPhone habit

- A control needs a hit region of at least 44 by 44 points [source S3, S5]. Android's 48 already clears it.
- Controls and content stay inside the safe area, so the Dynamic Island, the status bar and the home indicator do
  not cover them: "Respecting the safe area is essential to make sure system UI and hardware features like the
  Dynamic Island don't obstruct content and controls" [source S1]. Apple's layout page says nothing about thumb
  reach [source S1; I searched it for reach, thumb and one hand].
- Apple's Maps keeps its own map buttons in a short stack at the side and its route card at the bottom [general].
- Outdoor apps on iPhone put Record either in the bottom bar or in a bar at the top of the map; I found one of each
  [helper S20; S21 by a search summary only, see section 9]. So there are two camps and no single habit to break.
- Ending a recording takes two steps in both of the outdoor apps I could find help pages for: one opens a menu from
  the running timer with pause, finish and delete; the other pauses first and then offers Finish, which leads to a
  save screen [S21 by search summary; helper S20]. Apple's guidance pulls the other way for an action that loses
  nothing: "Avoid displaying alerts for common, undoable actions" and "don't warn people when data loss is the
  expected result of their action" [source S6, S7].

### 2.3 The proposal

**Placement: the pill, in the cluster, as on Android.** The same two buttons, the same order, the same drag to
either side and to a height, the same 80%. What iPhone adds is only where the cluster may not go:

| Edge | Android's limit [read, `CompactMapIconCluster.kt:92` to `:98`] | On iPhone |
|---|---|---|
| Top, portrait | Below the search bar and the strip | The same, and never above the bottom of the safe area's top inset (the status bar and the Dynamic Island) |
| Bottom, portrait | Above the bottom bar | Above the tab bar. In fullscreen, where the tab bar is off screen, above the safe area's bottom inset (the home indicator), with the cluster's usual gap |
| Sides, portrait | The screen edge with the cluster's padding | The same. The left-edge swipe does nothing on the map (the owner's "iPhone habits"), so a button at the left edge competes with nothing |
| Landscape | The sideways cluster, defaulting to the camera's side (`MapIconClusterPositionState.kt:61`) | Inside the safe area on both sides, so it clears the Dynamic Island at one end and the home indicator along the bottom |

**One-handed reach.** The pill is the lowest part of the cluster, so wherever the person parks the cluster, Record
and Return are its nearest buttons to the thumb. A right-handed and a left-handed person each set it once. The first
time the app opens, the cluster starts where Android's does [inferred; I did not read Android's first position].

**States, labels and taps.** Unchanged from Android, in one table. "Label" is what VoiceOver reads; the buttons show
icons only, as on Android.

| State | Record shows | Record's label | A tap on Record | Return shows | Return's label | A tap on Return |
|---|---|---|---|---|---|---|
| Not recording | Red dot, round badge | "Start recording track" | Section 3's permission check, then the recording starts | Directions icon, dimmed | "Return to vehicle — start recording first" | Nothing |
| Recording, no fix yet | Stop square, filled red badge | "Stop recording track" | The recording stops and is saved (Q2) | Directions icon | "Recording — waiting for a fix to compute the way back" | The return starts; the display says it has no position yet |
| Recording | The same | The same | The same | Directions icon | "Return: 123° SE · 0.4 mi · +120 ft" (Android's form) | The return starts: the way back is drawn and the navigation display opens |
| Returning | The same | The same | The same; the return ends with the recording | X in a circle, main colour | "Stop navigating" | Navigation ends (Q3); the recording goes on |
| Returning, off track | The same | The same | The same | X in a circle, error colour | "Stop navigating" | The same |
| Arrived | The same | The same | The same | Directions icon again | As "Recording" | A new return |

**What I am not changing, and one thing I found.** Stop on one tap is Android's behaviour and the ruling is "as on
Android", so the table keeps it. The finding for the owner: the outdoor apps I could check all make ending a
recording a two-step act, and a stray tap on Stop costs more here than in most apps, because the way back is measured
to the start of the running track. A new Record after an accidental Stop starts a new track from where the person
stands, and Return then leads there, not to the car. The same is true on Android today. Q2.

**Field-instrument check.**
- *Is it recording?* The filled red badge, without reading. With the cluster minimised there is no badge on screen,
  and while Forager is in front the system's blue mark is not shown either, so the growing line is then the only
  sign [inferred from `MapIconClusterPositionState.kt:54`; not seen]. The same holds on Android. I report it; I do
  not propose a change to the cluster here.
- *Can I get back?* Return is dimmed until there is something to return to, and its label says why.
- *Colour alone.* Off track is shown on the Return button by colour only. Apple asks to "Convey information with
  more than color alone" [source S5]. The message bar and the notification carry the words (section 5), so the
  button is not the only sign, but the standing sign is colour. Reported, not changed.
- *Battery.* Nothing in this section keeps the screen or a sensor on longer than Android's does.

## 3. The permission flow on first use

### 3.1 Android today [read]

Location is asked the first time something needs it (`MainActivity.kt:495` to `:502`). Record refuses to start
without it and says "Track recording needs location access." in a toast (`MainActivity.kt:673` to `:680`;
`app/src/main/res/values/strings.xml:9`). Notifications are asked at the first Record (`MainActivity.kt:682` to
`:684`). If the permission is lost during a walk the recording stops and says "Recording stopped because Forager
can't use your location. Allow location for Forager in your phone's Settings, then tap Record again."
(`ui/track/TrackRecordingConstants.kt:12`; the owner: "Use it as written").

### 3.2 iPhone habit

- Ask when the feature is used: "wait to request permission until people actually use an app feature that requires
  access" [source S2].
- The system prompt offers three answers: "Allow While Using App", "Allow Once" and "Don't Allow". After "Don't
  Allow", "no further authorization requests are allowed". "Allow Once" is a "Temporary When In Use authorization
  that expires when the app is no longer in use", after which the app is asked again [source S9].
- "Your app must be in the foreground to show a location authorization prompt", and "Attempts to start location
  updates while your app runs in the background will fail" [source S9].
- When location is refused, Apple's advice is to tell which switch is off: "If the result is true, provide
  instructions for enabling services for your app; otherwise, provide instructions for enabling the Location
  Services switch in Settings > Privacy" [source S10].
- An app can open its own page in Settings [source S11]. I know of no supported link to the phone-wide Location
  Services page [general].
- A person can turn Precise Location off for an app. Fixes are then "usually within 1–20 kilometers of the actual
  location" and arrive "at most a few times per hour" [R-1, section 3.3]. The app can ask once for full accuracy for
  the session, with its own line of words [source S12].
- If the app explains before a system prompt, that screen has one button and no way to skip [source S2]. The owner's
  ruling rejected an explaining screen ("Nothing extra"), so there is none below.

### 3.3 The proposal

The adapter never asks by itself (RECORD -284). The screen asks, at the tap, and only then.

**The tap on Record, by what the iPhone says about location.**

| What the iPhone reports | What the tap does | What the person sees |
|---|---|---|
| Not asked yet | The system prompt, at once, with the owner's words | The prompt. Behind it, Record still shows the red dot |
| Then "Allow While Using App" or "Allow Once" | The recording starts with no second tap | The filled red badge; the line begins at the first good fix |
| Then "Don't Allow" | Nothing starts | The message bar: "Track recording needs location access." with one button, **Open Settings** |
| Refused earlier | No prompt is possible. Nothing starts | The same bar and button, on every tap |
| Location Services off for the whole iPhone | Nothing starts | The bar, with words that name that switch and **no button**, because Forager's own page in Settings cannot fix it (draft W2, section 3.4) |
| Restricted (a parent's or an organisation's setting) | Nothing starts | The bar, saying the person cannot change it here, no button (draft W3) |
| Allowed, Precise Location off | Nothing starts (Q5) | The bar: Forager needs Precise Location to record, with **Open Settings** (draft W4) |
| Allowed, precise | The recording starts | The filled red badge |

- **Open Settings** opens Forager's page in the iPhone's Settings. When the person comes back, nothing starts by
  itself; Record shows the red dot and one tap starts the recording. A recording that began while the person was
  away from the screen would be a surprise, and a start must happen with the app in front.
- **The bar** is the app's message bar ("App's message bar"), at 80% over the map. A message about something that
  did not happen stays up long enough to read and can be dismissed, as ruled for toasts.
- **The locate button** follows the same table with Android's own words ("Location permission denied. Can't center
  on your position.", `ui/availability/MapControlToasts.kt:21`) and the same button. Whichever of locate and Record
  is tapped first raises the system prompt, as ruled.
- **The start is always in front.** Record is the only thing that starts a recording in the first release. Nothing
  else (a shortcut, a notification's button, a return from Settings) starts one. That answers the review's note that
  "nothing enforces a foreground start" by leaving no other door [inferred].

**Notifications.** The ruling: asked "the first time they are needed: the first Back by time set, or the first
Record". In step 1 the only notification is the off-track alert. So at the first Record, once the recording has
started, the system's notification prompt appears. The recording does not wait for the answer. On a first outing
that is two system prompts in a row, location and then notifications. The other moment that fits Apple's "in
context" advice [source S13] is the first tap on Return, which is when an off-track alert first becomes possible.
Q4.

**If location is lost during a recording** (the person turns it off in Settings, or an "Allow Once" runs out): the
recording stops and is saved, Record shows the red dot, and the bar shows Android's words as written, with **Open
Settings**. This bar stays until dismissed, because the person may not be looking when it happens.

**If the recording runs but no usable fix arrives.** The review noted that "a persistent Core Location error would
leave a recording silently empty". The screen must not look healthy while nothing is being recorded. While
recording, when no fix has been accepted for 30 seconds the screen says so in the navigation display's existing
words ("Last fix 45 s ago", then "No fix for 6 min", `ui/availability/NavigationHudReadout.kt:74`) [read], and the
dot takes its old-fix look as on Android. Where that line sits when no return is running depends on whether the
compass strip is part of step 1; that is the planner's to say. It needs no new words.

**If Forager is closed during a recording.** Under "While Using the App" the iPhone does not start the app again:
"No. The user must launch the app." [source S8] Android restarts its recording service; iPhone has no twin [R-1,
section 4.1]. The track up to that moment is saved. The next time Forager opens, the bar says the recording stopped
when Forager was closed, and that the track is in Journal (draft W5). Without it the person finds a red dot where
they left a recording and has to work out what happened.

**The gap I cannot close in the first release.** When a recording stops by itself while the phone is in a pocket,
nothing tells the person until they open Forager. Android's standing notification would vanish; the iPhone's blue
mark vanishes too, and nobody watches for a mark that went away. A Live Activity, ruled for later, is what closes
it. Listed as a gap under "Every failure has a fallback".

### 3.4 New words, drafts only

None of these is approved. Android's words are kept wherever Android has them. Q9 asks how they are settled.

- **W1, the button:** "Open Settings".
- **W2, Location Services off for the iPhone:** "Location Services is off on this iPhone. Turn it on in Settings,
  under Privacy & Security, then tap Record again."
- **W3, restricted:** "Location is restricted on this iPhone, so Forager can't record a track."
- **W4, Precise Location off:** "Forager needs Precise Location to record a track. Turn it on for Forager in
  Settings, then tap Record again."
- **W5, closed during a recording:** "Recording stopped when Forager was closed. Your track up to then is in
  Journal."
- **W6, silent mode told** (section 5.4): "If your iPhone is silenced or in a Focus, you may not hear or feel the
  off-track alert."
- **W7, notifications off** (section 5.4): "Notifications are off for Forager, so you won't be alerted if you go
  off track while Forager isn't on screen."

## 4. What the screen shows while recording and while returning

The rulings say Forager's look and Android's map controls. So this section is Android's screen, with what the
iPhone cannot yet do said plainly.

### 4.1 While recording

| Element | Android today | On iPhone |
|---|---|---|
| The walked line | A dashed line with an outline under it, drawn from the stored track plus the points not yet written, so "the line reaches the walker's newest kept point" (`ui/track/TrackRecordingUiState.kt:224` to `:229`; the owner: "(b) Reach the dot (Recommended)"; `ui/map/OverlayLineSpecs.kt:216`, `:241`) [read] | The same line, the same colours, reaching the dot. It is map content, not chrome, so the 80% rule does not apply to it |
| The dot | MapLibre's position dot with Forager's looks for a precise and a poor fix (`ui/map/LiveLocationPuck.kt:48`) [read in part; I did not read every look] | The same looks. The dot and the line must come from the same fixes, or the line will stop short of the dot |
| The start | A marker dropped at the first good fix; an end marker at Stop (`TrackRecordingViewModel.kt:639` to `:650`) [read] | The same |
| Record | Filled red badge with the stop square | The same |
| Outside the app | A standing notification with Stop | The system's blue mark, by itself, which returns to Forager when tapped ("Blue mark now"). No Stop outside the app |

Android shows no running time or distance on the map while recording, as far as I read; the pill once carried a
distance and it was removed (`TrailheadControls.kt:62` to `:67`). I add none.

### 4.2 While returning

The step path the owner confirmed for Android (`ui/map/RouteHomeLayers.kt:24` to `:39`) [read], kept whole:

1. Tap Return: the whole way back is drawn along the path walked, in its own colour, above the walked line.
2. As the walker goes, the part already passed stays drawn, dimmed and greyed; the part ahead stays bright.
3. If the route cannot be worked out, the last line stays, faded ("having your tracks disappear is a scary thing").
4. On arrival the start marker becomes a ring with a check, the line ends, and the display holds "Arrived" for
   about 10 seconds and closes by itself (`ui/track/TrackRecordingConstants.kt:23`;
   `ui/availability/NavigationHudText.kt:64`).
5. Ending navigation takes the line away. The recording goes on.

**The navigation display.** Android's card, in the same place (in portrait, inside the strip's card at the top,
below the safe area's top inset on iPhone): the distance home along the walked route as the one large figure, with
what it measures beside it; the status line; the X. Every changing figure keeps its own fixed window, as on Android.

**What the iPhone cannot show in step 1: which way to turn.** The display's arrows and its turn line ("Slight left ·
10°") need the compass. The compass is step 6 of the ruled order, and no simulator has one. Android already has an
honest state for a phone with no compass: the display says "Compass unavailable", shows no needle and no turn text,
and never falls back to a bearing the person cannot orient to (`NavigationHud.kt`, opening comment, "No sensor")
[read]. In step 1 the iPhone shows that state: the line on the map, the dot on the line, the distance, and the map
north-up following the dot. A walker follows the line. Q8 asks whether that is enough for step 1 or the compass
comes forward.

**Field-instrument check.** *Which way?* The line, by eye, until the compass arrives; the arrow is withheld, not
guessed. *How far?* One figure. *Am I on it?* The dot on the line; off track is section 5. *Battery:* following the
dot keeps the map redrawing while the screen is on, as on Android; nothing is added.

## 5. The off-track alert on iPhone (K)

### 5.1 Android today [read]

- **When.** Only while returning. Further than about 40 m plus the fix's own accuracy from the path walked out, for
  about 15 seconds over at least three readings; once per stray; re-armed after about 10 seconds back on the path
  (`shared/.../domain/OffTrackJudge.kt:7` to `:17`; every figure marked provisional there).
- **Seen.** A notification titled "Off track": "You're far from the trail and your track. The line on the map shows
  the way back." (`app/src/main/res/values/strings.xml:31`, `:32`), on a high-importance channel
  (`alert/AndroidAlertDelivery.kt:196` to `:204`). The Return button in the error colour.
- **Felt.** Two short buzzes, issued by the app itself and apart from the notification: "more likely to be felt
  through fabric than a single pulse" (`AndroidAlertDelivery.kt:193`, `:194`).
- **Silence.** The alert does not override a silenced phone. The owner, 2026-09-11: "straying is often deliberate",
  so off track is something a person may want to hear only if their notifications are audible
  (`shared/.../domain/AlertDelivery.kt:92` to `:103`).
- **Told.** At the start of a recording, once, in the message bar, only when it is true: "Your phone is silenced. If
  you go off track, the alert may not be felt.", "Do Not Disturb is on. If you go off track, the alert may not be
  felt.", "Notifications are off for Forager, so an off-track alert won't show on screen."
  (`shared/.../domain/AlertAudibility.kt:40` to `:52`; `TrackRecordingViewModel.kt:486` to `:498`).
- **A switch.** "Off-track reminder", on by default (`ui/availability/MapQuickSettings.kt:150`).

### 5.2 What an iPhone allows

- **With Forager not on screen, a notification is the only way to reach the person.** The system shows it on the
  Lock Screen and plays its sound. The vibration is the system's, not the app's: "Although people might also want a
  vibration to accompany alert sounds, you can't provide such a vibration programmatically" [source S4]. So
  Android's own two-buzz pattern cannot be promised in a pocket. That an app's own haptics do not play while it is
  in the background is [general]; I found no Apple page that says so today.
- **Silent mode.** The sound does not play. Whether the phone still vibrates is the person's own setting: Settings,
  Sounds & Haptics, Haptics, "Play in Silent Mode" [source S19]. Only a Critical alert passes the switch, and
  "Critical alerts ingore the mute switch and Do Not Disturb. They require a special entitlement issued by Apple"
  [source S17, Apple's spelling]. The owner ruled "Accept and tell", so Critical is not proposed.
- **A Focus.** An ordinary ("Active") notification does not break through a Focus. A "Time Sensitive" one does, and
  still does not pass the silent switch; Apple asks that it be used "only for notifications that are relevant in the
  moment", and the system offers the person a way to turn it off [source S14, S15].
- **The app cannot see either state.** I know of no supported way for an app to read the silent switch, or to read a
  Focus without a separate permission [general]. It can read whether its own notifications and their sound are
  allowed [source S13]. So Android's "told only when it is true" cannot be copied for silence; it can for
  notifications being off.
- **With Forager on screen,** the system shows no notification unless the app asks for one; Apple's advice is to
  show the news inside the app, "discoverable but not distracting" [source S4]. A warning haptic exists for exactly
  this meaning [source S18].
- **What others do.** One iPhone hiking app sends a notification, which "still arrives when your phone is locked",
  shows a card over its map, and repeats every 2 minutes while the person stays off; its page says nothing of
  silent mode [helper S22]. Another shows its alert on the recording screen and on the Lock Screen through a Live
  Activity; its page mentions no sound or vibration [helper S20]. Apple: "Avoid sending multiple notifications for
  the same thing" [source S4].

### 5.3 The proposal: heard, felt, seen

| | Forager not on screen (pocket, locked) | Forager on screen |
|---|---|---|
| **Seen** | A notification on the Lock Screen: "Off track" / "You're far from the trail and your track. The line on the map shows the way back." Android's words | The message bar with the same words; the Return button in the error colour; the way back on the map. No system banner over the app's own bar |
| **Heard** | The iPhone's default notification sound, when the phone is not silenced and no Focus holds it back | The same sound |
| **Felt** | The iPhone's own vibration for a notification, as the person has it set. Not Forager's two buzzes | One warning haptic from the app |
| **Once or again** | Once per stray, re-armed after the walker is back on the path, as on Android. No repeat while still off | The same |
| **A tap** | Opens Forager on the map, following the dot, with the way back showing | The bar is dismissed by a swipe or by time |

- **The level is ordinary ("Active").** It respects the silent switch and a Focus. That matches the owner's reason
  on Android: a person who silenced the phone on purpose is not overridden for a stray. Q6 offers Time Sensitive.
- **The notification stays until the person clears it or taps it,** as on Android. The system shows its age. I
  considered taking it away once the walker is back on the path, and did not propose it: a person who felt a buzz
  and finds nothing on the Lock Screen would read that as broken.
- **Honest limit.** If notifications are off for Forager, an iPhone in a pocket gives **nothing**: no sound, no
  vibration, no banner. On Android the app's own buzz still plays in that case. So Android's words for it, "won't
  show on screen", would say too little on iPhone. Draft W7 says it plainly.
- **The switch.** "Off-track reminder" keeps its meaning and its default, on. It lives in the quick settings, which
  arrive with step 2; until then the alert is on [inferred from the ruled order].
- **Battery.** The alert is judged on each fix the recording already receives [R-1, section 4.3]. It adds no timer
  and keeps nothing awake.

### 5.4 Silent mode told

The ruling: "Accept and tell (Recommended)". The telling has two parts, because the iPhone lets the app see one
state and not the other.

- **Notifications off for Forager: told when it is true,** at the start of each recording, once, in the message bar,
  with a button that opens Forager's notification page in Settings [source S16] (draft W7). This is Android's
  pattern unchanged.
- **Silent mode or a Focus: the app cannot know, so it cannot tell only when true.** Three ways to tell, in Q7.
  Mine: the first recording on this iPhone shows draft W6 once in the message bar, and the same sentence then stands
  as a line under the "Off-track reminder" switch, where a person who wonders will look. Telling it at every
  recording would be true and would be read once and then swiped away for ever.
- The sentence says "may not", as Android's does. With silent mode on, the phone may still vibrate; the app cannot
  know that either.

## 6. Failures and what fills each gap

| Failure | What the person sees | What still works | Gap |
|---|---|---|---|
| Location refused | The bar, why, **Open Settings** | The map, panning, everything not needing position | None |
| Location Services off for the phone | The bar, naming the switch | The same | No button can take the person there |
| Precise Location off | The bar, why, **Open Settings** | The map | None |
| No usable fix while recording | "Last fix … ago", then "No fix for …"; the old-fix dot; the line stops growing | The track so far; Return keeps its last line, faded | Where the words sit outside navigation (planner) |
| Location lost mid-recording | The bar, until dismissed; red dot | The saved track | Nothing is said while the phone is in a pocket |
| Forager closed mid-recording | The bar on the next opening | The saved track | The same; and Return to that start is gone |
| Notifications off | Told at each recording's start, with a button | The alert on screen | In a pocket, no alert at all |
| Silenced or in a Focus | Told once, and standing in settings | The Lock Screen entry; vibration if the person's setting allows | The app cannot know it is silenced |
| No compass (step 1) | "Compass unavailable"; no arrow | The line, the dot, the distance | Direction by eye only (Q8) |

## 7. What the simulator cannot show

The owner's word is that device checks run on the simulator (RECORD -242). This does not ask that again. It lists
what steps J and K ship unseen on any iPhone.

**What a simulator can show** [general, except where marked]: the layout against the safe-area insets of the chosen
iPhone model, in portrait and landscape; every state in section 2's table; the message bars and their words; taps at
screen positions on each control (Forager's rule against semantic clicks); a fed walk drawing the line to the dot; a
fed walk that leaves the path raising one alert and no second (R-1's step K); a local notification appearing. RECORD
-283 lists "the real prompt and the blue mark" as not shown by a simulator; I ran nothing and take that as it stands.

| What | Why not on a simulator | What that leaves unchecked here |
|---|---|---|
| A thumb | A mouse is not a thumb | Whether Record and Return are reached one-handed where the cluster starts; wet or gloved fingers; a stray tap on Stop (Q2) |
| The real edges | The simulator draws the cut-out and the home indicator but nothing is behind them | Whether a tap low on the cluster in fullscreen is taken by the home gesture; glare on the 80% pill |
| The system prompts as a person meets them | RECORD -283 | The two prompts in a row at the first Record (Q4); "Allow Once" running out mid-walk; coming back from Settings |
| Hours in a pocket | A Mac does not suspend or close an app as an iPhone does | Whether a recording survives; whether an alert is judged at all with the screen off |
| Sound and vibration | No speaker in a pocket, no vibration motor, no silent switch | Everything in section 5.3's "Heard" and "Felt" rows; whether the system's vibration is felt through fabric; silent mode; a Focus |
| The warning haptic on screen | No haptics | Whether it is felt, and whether it reads as a warning |
| Real fixes | Every simulated fix reports 5 m (RECORD -282) | Whether 40 m plus accuracy for 15 seconds alerts falsely under trees on an iPhone; the "no fix" words; Precise Location off in practice |
| The compass | None on any simulator | The whole of Q8's second option |

**The plain consequence.** Step K exists to reach a person whose phone is in a pocket. Not one part of that
(delivery with the screen off, the sound, the vibration, silent mode, a Focus) can be seen on a simulator. Its logic
is shared and tested; whether an iPhone delivers it is unseen until a phone is used.

## 8. Questions for the owner

Where the owner has ruled, the ruling is the first option, quoted. I mark an option Recommended only where it does
not depart from a ruling.

**Q1. Where Record, Stop and Return sit.** My first proposal placed them wrongly on Android (section 1.1).
- As on Android: the pill of two buttons under the five map buttons, in the cluster the person drags to either side,
  kept clear of the cut-out and home bar. The owner: "Designer's picks (Recommended)", recorded as "the map's
  controls as on Android, clear of the cut-out and home bar". (Recommended)
- A fixed Record button at the bottom centre, above the tab bar, with Return beside it.
- Record and Return on the strip at the top, as my first proposal wrongly described.

**Q2. What a tap on Stop does.**
- As on Android: one tap stops and saves. The owner's ruling as it stands ("as on Android").
- A tap raises two choices from the bottom of the screen, "Stop recording" and "Keep recording", in the form ruled
  for sheets ("Android's, iPhone rules").
- Press and hold to stop; a short tap does nothing but show a hint.

No option is marked. The finding: the outdoor apps I could check end a recording in two steps, and a stray Stop here
loses the way back to the start (section 2.3). Whatever is chosen should hold on both phones, since the control is
one piece of shared code; that part is for Forager's planner.

**Q3. What the X does while navigating.** My first proposal described Android wrongly (section 1.2).
- As ruled from my first proposal ("iPhone habits (Recommended)"): the X on the display, and the lit Return button,
  open "Exit navigation?" with "Your track will keep recording.", "Exit" and "Keep navigating".
- As Android's X in fact does: navigation ends at once, with no prompt. The prompt then never appears on iPhone,
  which has no Back button.

No option is marked. Android keeps the prompt for the one control that is easy to press by accident (Back); its
on-screen X is deliberate and ends at once.

**Q4. When the notification prompt appears.**
- At the first Record, after the recording has started. The owner's ruling: "the first Back by time set, or the
  first Record". (Recommended)
- At the first tap on Return, when an off-track alert first becomes possible; the first Record then shows one
  system prompt, not two.

**Q5. Precise Location turned off for Forager.**
- Record does not start; the message bar says why, with Open Settings. No further system prompt, as in "Nothing
  extra (Recommended)". (Recommended)
- The iPhone's own one-time prompt for precise location for this session, which needs one more line of approved
  words.

**Q6. How strongly the off-track alert interrupts.**
- An ordinary notification: the silent switch and a Focus hold it back. The owner: "Accept and tell (Recommended)";
  and for Android, 2026-09-11, that off track does not override a phone silenced on purpose. (Recommended)
- Time Sensitive: it breaks through a Focus, still not the silent switch; the iPhone asks the person whether to keep
  allowing it.

**Q7. How silent mode is told.** The owner: "Accept and tell (Recommended)". The app cannot see the silent switch
or a Focus (section 5.2), so this asks only how.
- Once, at the first recording on this iPhone, and then as a standing line under the "Off-track reminder" switch.
  (Recommended)
- At the start of every recording, in the message bar.
- Only as the standing line under the switch.

**Q8. The way back in step 1, before the compass.**
- As ordered ("Designer's order (Recommended)"): the line, the dot and the distance; the display says "Compass
  unavailable" and shows no arrow, as Android does on a phone without one; the arrows come with step 6.
  (Recommended)
- The compass comes forward into step 1, so the arrows and the turn line ship with the first way back. It cannot be
  checked on any simulator.

**Q9. The new words (section 3.4, W1 to W7).**
- The planner drafts them from these and brings them for approval. The owner, for the prompt's words: "Planner
  drafts (Recommended)". (Recommended)
- Approve the drafts as written.
- The owner writes them.

## 9. Disclosures

### Confirmed against inferred
- Every [read] line was opened at Forager `2664a2dcb` today. Line numbers are from `cat -n` of the file at that
  commit.
- I did not read: Android's first position for the cluster; every look of the position dot; the colours of the
  walked line and the way back; what the navigation display's status line reads during a walked-track stray
  (`RouteWithheldReason.OFF_ROUTE` exists, `NavigationHudReadout.kt:155`); where the "last fix" words appear when no
  navigation is running.
- That the minimised cluster leaves no sign of recording but the line is inferred from the code's structure, not
  seen.
- Everything marked [general] is unverified: Apple Maps' arrangement; that an app's own haptics do not play in the
  background; that an app cannot read the silent switch or a Focus; that there is no link to the phone-wide Location
  Services page; what a simulator shows.
- The outdoor apps: one help page was read through a helper [helper S20], one through a helper [helper S22], and one
  refused the fetch, so I have only a search engine's summary of it [S21]. A fourth app's page on wrong-turn alerts
  also refused the fetch and is not used. Two or three apps is a thin sample; the two-step finish is what I found,
  not a survey.

### Could not determine
- Whether a recording started under "Allow Once" keeps its permission through hours in the background. Apple's page
  says the permission "expires when the app is no longer in use" and that an app with background location "continues
  to run in the background when location services are active" [source S8, S9]; whether the second makes the first
  hold is not stated.
- Whether changing Forager's location permission in Settings restarts the app.
- Whether a Time Sensitive notification needs anything from Apple beyond a project setting. Apple's page for the
  entitlement did not load today.
- How Apple's Maps ends walking directions today; the user guide page I fetched did not say [helper S23].

### Premises that were wrong or have moved
- The dispatch names "the Record, Stop and Return controls". Stop is not a third control: Record becomes Stop.
- The dispatch says "matching Android's where the rulings say". Two of the rulings were made on descriptions of
  Android that I got wrong (section 1). I carried the rulings as given and brought both back as Q1 and Q3.
- `shared/.../domain/AlertAudibility.kt:32` still says the off-track vibration "is issued with alarm usage"; since
  the owner's 2026-09-11 ruling it is not (`AlertDelivery.kt:96`). A note for Forager's planner; nothing here rests
  on it.
- Forager's designer profile says its designer writes no files. This dispatch asks for a committed file. I followed
  the dispatch, as before.

### Decided beyond scope
- Section 3.3's states for Location Services off, restricted, Precise Location off, a closed app and no fix are not
  named in the dispatch. Each is a state a person can reach on the record screen, so each is designed.
- The drafts W1 to W7 are mine and approved by nobody.
- I kept other makers' products unnamed.

## 10. Sources

Apple's pages, fetched 2026-12-04 through each page's own data file.

- **S1** Apple, Human Interface Guidelines, Layout. https://developer.apple.com/design/human-interface-guidelines/layout
- **S2** Apple, HIG, Privacy. https://developer.apple.com/design/human-interface-guidelines/privacy
- **S3** Apple, HIG, Buttons. https://developer.apple.com/design/human-interface-guidelines/buttons
- **S4** Apple, HIG, Notifications. https://developer.apple.com/design/human-interface-guidelines/notifications
- **S5** Apple, HIG, Accessibility. https://developer.apple.com/design/human-interface-guidelines/accessibility
- **S6** Apple, HIG, Alerts. https://developer.apple.com/design/human-interface-guidelines/alerts
- **S7** Apple, HIG, Feedback. https://developer.apple.com/design/human-interface-guidelines/feedback
- **S8** Apple, Core Location, Requesting authorization to use location services. https://developer.apple.com/documentation/corelocation/requesting-authorization-to-use-location-services
- **S9** Apple, Core Location, `requestWhenInUseAuthorization()`. https://developer.apple.com/documentation/corelocation/cllocationmanager/requestwheninuseauthorization()
- **S10** Apple, Core Location, `locationServicesEnabled()`. https://developer.apple.com/documentation/corelocation/cllocationmanager/locationservicesenabled()
- **S11** Apple, UIKit, `openSettingsURLString`. https://developer.apple.com/documentation/uikit/uiapplication/opensettingsurlstring
- **S12** Apple, Core Location, `requestTemporaryFullAccuracyAuthorization(withPurposeKey:)`. https://developer.apple.com/documentation/corelocation/cllocationmanager/requesttemporaryfullaccuracyauthorization(withpurposekey:)
- **S13** Apple, User Notifications, Asking permission to use notifications. https://developer.apple.com/documentation/usernotifications/asking-permission-to-use-notifications
- **S14** Apple, HIG, Managing notifications. https://developer.apple.com/design/human-interface-guidelines/managing-notifications
- **S15** Apple, User Notifications, `UNNotificationInterruptionLevel.timeSensitive`. https://developer.apple.com/documentation/usernotifications/unnotificationinterruptionlevel/timesensitive
- **S16** Apple, UIKit, `openNotificationSettingsURLString` (iOS 16.0). https://developer.apple.com/documentation/uikit/uiapplication/opennotificationsettingsurlstring
- **S17** Apple, User Notifications, `UNNotificationSound.defaultCritical`. https://developer.apple.com/documentation/usernotifications/unnotificationsound/defaultcritical
- **S18** Apple, UIKit, `UINotificationFeedbackGenerator`; and HIG, Playing haptics. https://developer.apple.com/documentation/uikit/uinotificationfeedbackgenerator and https://developer.apple.com/design/human-interface-guidelines/playing-haptics
- **S19** Apple Support, "If your iPhone doesn't vibrate in Silent Mode", read through a helper. https://support.apple.com/en-gb/127222
- **S20** The help page of one activity-recording app, read through a helper. https://support.strava.com/en-us/articles/15402137-recording-an-activity
- **S21** The help page of one outdoor map app; the fetch was refused, so only a search engine's summary was read. https://help.gaiagps.com/hc/en-us/articles/115003524847
- **S22** The help page of one hiking app, read through a helper. https://support.hiiker.app/article/how-to-use-hiikers-off-route-warnings-feature
- **S23** Apple, iPhone User Guide, Get walking directions, read through a helper. https://support.apple.com/guide/iphone/get-walking-directions-iph8eae299d1/ios

Also read today and not cited: Apple's HIG pages on Maps, Action sheets and Live Activities; Apple's pages for
`UNNotificationSound`, `UNNotificationSettings`, `UIFeedbackGenerator` and
`userNotificationCenter(_:willPresent:withCompletionHandler:)`.
