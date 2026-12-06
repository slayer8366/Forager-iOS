# Step 2 on iOS: the end-of-day line, the sundown alerts, Back by and the quick settings

A proposal from Yarrow Legend, the iOS designer, 2026-12-05. It answers dispatch
`docs/dispatches/2026-12-05-design-step2-ios.md` (branch `records-after-236` at `b41ad8c`), under RECORD -244, -245,
-305, -313, -317 and -320, for step 2 of the first release's order ("the end-of-day line and Back by", -244). It is a
proposal. Nothing here is decided, and nothing here is code. The owner rules on every choice a person would see.

## How to read this

**Bases.** Forager `pre-main` at `5afcc07f8`. Forager-iOS `app` at `3df98a6`; the map frame on `app-map-frame` at
`514890f`; K's off-track alert on `app-off-track-alert` at `b126996`. A Forager path below is under
`app/src/main/java/com/zynergylabs/forager/app/` at `5afcc07f8` unless it starts with `app/` or `docs/`.

**Marks.**
- **[read]** I opened the file at that line today.
- **[source Sn]** from the numbered source in section 11, fetched today. Apple's HIG pages were read through the site's
  own data file for each page.
- **[search Sn]** only a search engine's summary of the page was read, not the page. Treat as a summary.
- **[general]** from general knowledge of iPhones, not checked against a source today. Treat as unverified.
- **[inferred]** my reasoning from the things above.

**What I did not do.** I saw no render of either app. I ran nothing, on a phone or a simulator. Other makers' apps are
described without their names, as in my earlier proposals; Apple's own apps, documents and frameworks are named.

**The rulings this proposal stands on, quoted, not re-asked.**
- The release and order: "Safe outing set (Recommended)", "Designer's order (Recommended)" (-244).
- The look: "Forager look, iPhone behaviour (Recommended)"; sheets and dialogs: "Android's, iPhone rules
  (Recommended)"; toasts: "App's message bar (Recommended)"; the map's controls: "Designer's picks (Recommended)"
  (-245).
- Alerts on iOS: "be back by a certain time, and display when the sundown time is", then "1 acceptable, 2 full sundown
  line": "Back by alerts at the set time, and a late alert (after the walker is home) is accepted. The full sundown
  line is shown. The three sundown alerts are not promised." (-2).
- Sundown and Back by: "With step 2, ordinary (Recommended)": "their watches to `:shared` with step 2, posting as
  ordinary notifications on iPhone; the release still waits for both" (-317). With Forager on screen: "Banner + sound
  (Recommended)"; haptics: "No app haptics (Recommended)"; Focus status: "Don't ask (Recommended)" (-317).
- Silence told: "Once, then a standing line (Recommended)" (-305 answer 7); W6: "Once now, line in step 2
  (Recommended)" (-313). W6 and W7 as approved (-306).
- The notification prompt: "First Record (your ruling)" (-305 answer 4).
- From Forager's `CLAUDE.md`: "All map chrome gets 80% opacity"; "Don't make me think."; "Info that changes and shares
  a line with other text should get its own window".

Where a question in section 9 touches one of these, its first option is the ruling, and no option that departs from it
is marked Recommended.

## 1. Android as it is [read]

### 1.1 The end-of-day line

- **What it says.** One line, worked out in `domain/SundownLine.kt` and worded in `ui/availability/SundownLineText.kt:62`
  to `:86`:
  - "Sunset 6:42 PM · start back by 5:32" when the walk back is known (`:76`);
  - "Sunset 6:42 PM · start back was 5:32" once that time has passed (`:77`);
  - "Sunset 6:42 PM · in 1 h 12 min · dark 7:13" when the walk back is unknown (`:70` to `:75`);
  - "Sun set 6:42 PM · dark in 21 min" after sunset (`:80` to `:83`);
  - "Dark since 7:13 PM" after civil dusk; it never counts down to tomorrow (`:84`);
  - "Sun stays down today" in polar night (`:85`), worded by the coder and, by the line report, still waiting on the
    owner (`docs/navigation/2026-10-06-sundown-line-report.md:394`).
- **"Start back by" is the leave-by alert's own time**, never a second computation: sunset, minus the darkness margin,
  minus the walk back (`domain/SundownLine.kt:66`, `:67`; `domain/SundownWatch.kt:30` to `:46`).
- **Clock.** The first time in the phone's format, "6:42 PM"; later times without AM/PM in 12-hour, "5:32"
  (`SundownLineText.kt:22` to `:45`). Countdowns round **down**, so the line never claims more time than there is
  (`:88` to `:102`).
- **When it shows.** Only while recording (`ui/availability/CompactMapTopStrip.kt:147`), and only from 2 h 30 min before
  sunset, or once the start-back time is less than an hour away, whichever comes first; always after sunset; never
  without a position; never in polar day (`domain/SundownLine.kt:136` to `:168`; RECORD -595, -596 there).
- **Where.** In the top strip, a second line under the compass readout; it fades in and the strip grows down to hold it
  (`ui/availability/AvailabilityMapControlsUi.kt:491` to `:520`). Back by's line sits under it, with the same grow
  (`:521` to `:541`). While navigating, both leave the strip and appear once in the navigation card
  (`CompactMapTopStrip.kt:145` to `:148`), the before-sunset form shortened to "Sunset: 4:52 PM ▪︎ Dark: 5:23 PM" and
  broken into stacked pieces where it does not fit (`ui/availability/NavigationCardEvening.kt:6` to `:48`).
- **Its sources.** Sunset from the newest fix of any kind, or the phone's last known position before the first fix; the
  walk back from GPS fixes only, along the walked track or the way home shown, with the climbing allowance only when the
  heights are the barometer's (`domain/SundownWatch.kt:48` to `:76`).

### 1.2 The sundown alerts

- **Three moments**, each once per recording: a heads-up 30 minutes before the leave-by time, the leave-by time, and
  sunset (`domain/DecideSundownAlertUseCase.kt:5` to `:15`). If several are already due, only the latest sounds
  (`:50` to `:53`, `:82` to `:87`). The 30 minutes is fixed, not a setting (`:12`, `:13`).
- **The words** (`app/src/main/res/values/strings.xml:20` to `:29`; `alert/AndroidAlertDelivery.kt:353` to `:394`):
  - title "Sunset at 7:12 PM"; text "The walk back the way you came is about 1 h 30. To finish it before dark, start by
    4:42 PM." The heads-up and the leave-by share their text; the clock time tells them apart, and a clock time stays
    true if the notification is read late (`:354` to `:358`).
  - "at least" when the estimate is thin, "Start back now to finish before dark." once the time has passed, "The walk
    back is unknown." when it is withheld.
  - sunset: "The sun has set" / "Light is going now."
  - Walking times round **up** (`:396` to `:409`).
- **One notification at a time.** All three share one id, so each replaces the one before (`:330`, `:331`).
- **Felt.** Three long buzzes, not off-track's two, so the two are told apart through a pocket (`:304` to `:309`). They
  override a silenced phone (`domain/SundownWatch.kt:343`, `overridesSilence = true`; `AndroidAlertDelivery.kt:296` to
  `:300`).
- **When nothing more fires.** With "Sundown alerts" off (the line stays: "gates the notifications only",
  `SundownWatch.kt:39`); after the recording ends; or once the walker, having tapped Return, reaches the start
  (`:84` to `:91`). Without Return, only Stop silences them.
- **Taken down at the end.** A recording that ends any way removes the sundown, Back by and off-track notifications, and
  so does a new process (`alert/AndroidAlertDelivery.kt:277` to `:293`).
- **Woken on time.** A 15 s timer, every fix, and an inexact wake-up alarm at the next due time, because the timer alone
  left Back by unposted on a walk with the screen off (`SundownWatch.kt:23` to `:28`).

### 1.3 Back by

- **The path.** Record, then the strip's three dots, then Back by: "+1 h", "+2 h", "+3 h" or "Pick a time…"
  (`domain/BackBy.kt:8` to `:24`). Only while recording; off unless set; no Settings switch (`:12`, `:13`). A picked time
  not later than now is tomorrow's (`:19`, `:26` to `:39`).
- **Not recording,** the section reads "Back by" and "Start a recording to set a Back by time."
  (`ui/availability/MapQuickSettings.kt:149`, `:295` to `:299`).
- **Set,** the section's title becomes "Back by 3:30 PM" with **Clear** (`:302` to `:313`); the three-dot button carries a
  small dot in the main colour and VoiceOver's counterpart "Quick settings, Back by set" (`:199`, `:203` to `:212`).
- **The strip's line** "Back by 3:30 PM" shows in the last hour and stays after the time while still set
  (`domain/BackBy.kt:47` to `:56`; `MapQuickSettings.kt:159` to `:164`).
- **The alert.** Title only, "You planned to be back by 3:30 PM", with two actions, **I'm back** and **+30 min**
  (`strings.xml:16` to `:18`; `AndroidAlertDelivery.kt:432` to `:469`). "I'm back" ends the reminder and the recording
  goes on; "+30 min" moves the time to now plus 30 minutes and alerts again then (`domain/BackByWatch.kt:177` to `:201`).
  Three long buzzes, overriding silence (`BackByWatch.kt:227`; `AndroidAlertDelivery.kt:182` to `:185`, `:411` to
  `:414`).
- **How it ends.** I'm back, Clear, Stop, or arriving at the start after Return; never by an inferred "back at the car"
  (`BackByWatch.kt:35` to `:44`). Unlike the sundown alerts, its arrival check runs whether or not the sundown alerts are
  on (`:43`, `:44`).
- **The picker.** Material's clock picker in a dialog, starting an hour from now, with **Set** and **Cancel**
  (`MapQuickSettings.kt:362` to `:385`).

### 1.4 The quick settings

- **The button.** Three dots at the strip's own right end, in every orientation; a 36 dp square, below Material's 48 by
  the owner's choice, "for a thinner strip" (`MapQuickSettings.kt:67` to `:77`, `:109` to `:116`).
- **The menu.** A drop-down over the map at 80% that stays open after a choice, so the time just set shows at its top;
  a tap on the map closes it (`:232` to `:237`). In order:
  1. **Back by** (section 1.3).
  2. **Sundown:** a "Sundown alerts" checkbox, on by default; "Dark under trees" with four chips, "30 min", "45 min",
     "1 h" (default), "1 h 30" (`:325` to `:345`; `ui/availability/AvailabilitySundownSettings.kt:21` to `:25`;
     `domain/SundownPreferencesRepository.kt:62`). The explanation line under it was dropped by the owner ("Drop it",
     `AvailabilitySundownSettings.kt:10` to `:12`). A changed margin moves the line's start-back time at once
     (`SundownWatch.kt:177` to `:189`).
  3. **Off-track reminder:** a checkbox, on by default (`MapQuickSettings.kt:272` to `:277`). Off, the off-track alert
     does not fire and Return's off-track colour is unchanged (`domain/OffTrackReminder.kt:13` to `:16`).
  4. **Battery saver:** a checkbox with "Checks your position every 5 seconds instead of every second. Alerts can come a
     few seconds later." (`MapQuickSettings.kt:151` to `:153`, `:279` to `:287`).
- **Rows are checkboxes, not switches.** The line report lists "checkbox not switch" as still needing the owner's word
  (`docs/navigation/2026-10-06-sundown-line-report.md:394`).

### 1.5 W6's standing line

Not on Android. On iOS the owner ruled W6, "If your iPhone is silenced or in a Focus, the off-track alert may not be heard
or felt.", told once at the first recording and then standing as a line "in step 2" (-305 answer 7, -306, -313). The
dispatch places it with the quick settings.

## 2. Prior art

What I looked for: how established outdoor apps on iPhone, and the outdoor devices people carry with them, show the
daylight left and remind someone to turn around or to be back.

- **A dedicated GPS watch maker** offers a sunset alert as a clock alert, set a chosen number of minutes or hours before
  sunset: "Select Til Sunset > Status > On", "Select Time, and enter the time" [source S1]. Its devices also have a
  "Sunset" data field, "the time of sunset based on your GPS position" [search S2], and newer watches add a clock-and-sun
  screen to hiking activities [search S3]. Both are a **clock time**, not a countdown, and the alert is tied to sunset,
  not to the walk back.
- **Two leading iPhone trail map apps** show sunrise and sunset among weather details; I found no countdown, no
  turn-around time and no sunset alert in either [search S4, S5].
- **Single-purpose sunset apps on iPhone** offer an alert a chosen number of minutes before sunset, a live countdown, and
  Lock Screen widgets for daylight left [search S6].
- **A trail-safety app on iPhone** keeps an expected return time; when the walker is overdue it alerts chosen contacts,
  and the walker can check in or extend [search S7]. That is Back by's shape ("I'm back", "+30 min"), aimed at others
  rather than at the walker.
- **iPhone's own form for a reminder at a set time.** The Clock app's alarm; and since iOS 26, AlarmKit, which lets an
  app schedule "a prominent alert for things that occur at a fixed, pre-determined time"; "When it fires, the alert
  breaks through the silent mode and the current focus"; it asks the person's consent with its own line of words, and
  may carry a stop button and a second button that snoozes or runs the app's own action [source S8, S9]. Apple: alarms
  "are not a replacement for other prominent notifications, like critical alerts or time-sensitive notifications"
  [source S9].

**What this tells me.**
- Sunset as a **clock time**, and an alert set **before** sunset, are conventions; Forager already follows both.
- A **start-back time from the measured walk back** is something I found in none of the apps or devices checked. It is
  Forager's own, and Android's words already hedge it ("about", "at least", "the way you came"). No convention is
  broken by it; there is simply none to follow.
- Back by's two answers match the check-in and extend of the safety app, and a stop and snooze pair of an alarm.
- The sample is thin: one watch maker's manuals, two map apps and a handful of store listings, most read only through a
  search summary. See section 10.

## 3. The iPhone form of each element

### 3.1 The end-of-day line and Back by's line in the strip

| | Android [read] | On iPhone |
|---|---|---|
| Place | Under the compass readout, in the strip; the strip grows | The same, under the frame's readouts ("Compass unavailable" and the position until those pieces land, frame F3). The frame has no slot there yet (section 6) |
| Words | Section 1.1 | The same words. Clock times in the iPhone's own 12/24-hour setting; the short form drops AM/PM in 12-hour, as on Android |
| When | Recording only; the 2 h 30 min and 1 h windows; never without a position | The same |
| Motion | Fade and grow; fade only under reduced motion | The same, reading iOS's Reduce Motion [general: Compose Multiplatform exposes it; not checked] |
| Back by's line | Under it, last hour and after | The same |
| Navigating | Both lines once, in the navigation card | The same, in J's navigation display (the frame's `topCard`), as Android's stacked pieces |
| Width | Its own centred window; the strip grows to fit | The same. At large Dynamic Type sizes the line may not fit one row on a small iPhone; it wraps to a second row rather than truncating a time (section 4) |

### 3.2 The quick settings button

Three dots at the strip's own right end, as on Android, with the Back by dot and VoiceOver's "Quick settings" / "Quick
settings, Back by set". An ellipsis button at the top right is also where iPhone apps put "more" [general], so the place
is familiar on both phones. Two things differ:
- **Size.** Apple asks for at least 44 by 44 points (design-j1, source S3 there); Android's 36 is the owner's deliberate
  exception. Q5.
- **Reach.** The top right is the farthest place on a tall iPhone from a right thumb [general]. The menu is used rarely
  (set Back by once; margins seldom), so I do not propose moving the button; the form of what opens is Q4.

### 3.3 What the button opens

Android's drop-down holds a time button row, chips, checkboxes and a line of explanation. An iPhone's native pull-down
menu holds commands and checkmarks, not chips or a time picker [general], so it cannot carry this content. Two forms
remain, in Q4:
- **A panel dropping from the three dots,** at 80%, as on Android: the same look and the same place. It closes on a tap
  outside it. iPhone apps do show small panels from a button, but on iPhone the system's own popover becomes a sheet
  [general].
- **A sheet from the bottom,** in the frame's sheet host, fitted to its content, with a grabber, closing on a swipe
  down: the form ruled for sheets ("Android's, iPhone rules"), and within thumb reach.

Either way the content is the same, in Android's order, and it stays open after a choice, as on Android, so the time just
set shows at its top.

### 3.4 Inside it

| Row | Android [read] | On iPhone |
|---|---|---|
| Back by, not recording | "Back by" / "Start a recording to set a Back by time." | The same |
| Back by, recording | "+1 h", "+2 h", "+3 h", "Pick a time…" as text buttons; "Back by 3:30 PM" with **Clear** once set | The same buttons, each with a 44-point hit region |
| Pick a time… | Material's clock dial in a dialog, Set / Cancel | iPhone's time wheels in a sheet with Set / Cancel, starting an hour from now; 12/24-hour from the iPhone's setting. The wheel is how the Clock app sets an alarm [general]; Apple's date picker offers wheels, compact and inline styles [source S10]. Q8 |
| Sundown alerts | Checkbox, on | A switch at the row's trailing end, on. Apple: "Use the switch toggle style only in a list row" and gives no checkbox for iOS [source S11]. Q6 |
| Dark under trees | Four chips, 1 h selected | A segmented control of the same four, "30 min", "45 min", "1 h", "1 h 30". Apple: segmented controls are for "closely related choices that affect an object, state, or view", "no more than about five segments on iPhone" [source S12]. Q7 |
| Off-track reminder | Checkbox, on | A switch, on; and under it, W6's standing line (section 3.5) |
| Battery saver | Checkbox and its line | Absent (Q12): the iPhone's recording has no five-second mode, and Android's own rule for a control with nothing behind it is "hidden, not disabled" (map frame audit, row "The cluster") |

### 3.5 The standing line, and what it must now cover

W6 speaks of "the off-track alert". With step 2, Back by and the sundown alerts are ordinary notifications too (-317),
so silent mode and a Focus hold all of them back. On Android, Back by and the sundown alerts break through silence; on
iPhone they will not. A walker who knows Android's behaviour, or who reads W6 as it stands, would believe Back by still
gets through. So W6 as approved is now too narrow, and so is W7 ("an off-track alert won't reach you"). Q10 asks how to
widen them; the new words are the planner's to draft.

Placement: under the Off-track reminder switch, as ruled in -305. If W6 is widened to cover every alert, a better place
is at the foot of the quick settings, under all three, because it is no longer about one switch [inferred]. Q10.

### 3.6 The sundown alerts on iPhone

| | Android [read] | On iPhone |
|---|---|---|
| Moments | Heads-up, leave-by, sunset; once each; only the latest if several are due | The same; the logic is shared code (-317's move to `:shared`) |
| Words | Section 1.2 | The same words, clock in the iPhone's setting |
| One at a time | One id, each replaces the last | One identifier, each replaces the last (K already does this for off-track, `IosAlertDelivery.kt:11`, `:12` on `app-off-track-alert`) [read] |
| Level | Breaks through silence | Ordinary ("Active"): the silent switch and a Focus hold it back (-317) |
| Felt | Three long buzzes from the app | The iPhone's own notification vibration, as the person has it set; no app haptics (-317) |
| On screen | Heads-up notification | Banner and sound, as ruled for off-track (-317). K's presenter shows only the off-track identifier today (`ForegroundAlertPresenter.kt:17` to `:22` on `app-off-track-alert`) [read]; step 2 adds these |
| Tap | Nothing: none of Android's three alert notifications sets a tap action (`setContentIntent` appears only in the backup notifier and the recording service) [read, by search of `app/src/main`] | Opens Forager on the map. Apple: "When people tap a notification or its preview, they expect your app to display related content" [source S13] |
| Taken down | When the recording ends, and at a new process | The same (K's `removeRecordingAlerts`, extended to these identifiers) |
| Switch off | Notifications stop; the line stays | The same |

Which of the three ship on iPhone is Q1, because RECORD -2 said they were "not promised" and -317 then ruled them in.

### 3.7 Back by's alert on iPhone

| | Android [read] | On iPhone |
|---|---|---|
| Title | "You planned to be back by 3:30 PM" | The same |
| Actions | **I'm back**, **+30 min**, as buttons under the notification | The same two, as notification actions. On iPhone they appear when the person presses on the notification or opens it from the Lock Screen, not on the banner itself [general]. Apple: up to four buttons, short labels, and "Avoid providing an action that merely opens your app" [source S13] |
| Tap | Nothing | Opens Forager on the map with a sheet carrying the title and the same two buttons (Q9), so the answer does not depend on finding the hidden actions |
| Level | Breaks through silence | Ordinary (-317), or an AlarmKit alarm on iOS 26 and later (Q3) |
| When Forager is not running | Not possible: the recording, and so the watch, ends with the process (`BackByWatch.kt:52` to `:57`) | Q2: posted by the running watch, as on Android; or scheduled with the system at the moment it is set, so it arrives even if Forager has been closed (RECORD -2's "a late alert is accepted") |

### 3.8 How an alert reaches the person when Forager is not in front

This is the port map's open question 5 ("iOS cannot wake the app at a set time; a notification scheduled ahead has its
text fixed when scheduled", `docs/research/2026-11-28-port-map/SUMMARY.md:79`, `:80` on `records-after-236`) [read], and
it decides more than wiring, because a person can see the difference.

- **While the recording runs,** Forager keeps running in the background: the recording asks for background updates and
  turns off automatic pausing (`location/CoreLocationWrapper.kt:61` to `:63` on `app`) [read], so a watch can post at the
  moment [inferred; not seen on a phone].
- **If the iPhone closes Forager** (memory, or the person swipes it away), the recording ends (W5) and nothing runs to
  post. A notification scheduled with the system ahead of time still arrives [general].
- **Back by's time is fixed when it is set,** so a scheduled notification's words stay true. The cost is the one RECORD
  -2 accepted: it may arrive after the person is home if Forager was closed and never opened again (opening Forager
  removes it, as Android removes stale alerts at a new process).
- **The sundown alerts' times move** with the walk back. A scheduled one would carry the last walk back worked out; it can
  be replaced at every evaluation while Forager runs, so it is stale only if Forager has been closed, and then only by
  what changed since. Q2.

## 4. The field-instrument check

- *How long until dark?* One line, a clock time first, "Sunset 6:42 PM". No figure to combine.
- *When must I turn?* "start back by 5:32", a clock time that stays true when read late. It is shown only when the walk
  back is known; otherwise the line says when it gets dark and how long until sunset, and says nothing about turning.
- *Is the walk back an estimate?* The line does not say "about"; the alert does ("about", "at least", "the way you
  came"). This is Android's ruled form and I keep it; I note it as a place where the line is less hedged than the alert.
- *Is Back by set?* The dot on the three dots, and the line in the last hour.
- *Will I be told?* On iPhone, not if the phone is silenced or in a Focus, for any alert (section 3.5), and not at all if
  notifications are off. That must be said in words, not left to be discovered (Q10, Q11).
- *Glance.* The line is a second row of small type in a strip at 80% over a map; whether it reads in sunlight is a
  device question (section 8).
- *Dynamic Type.* A long line ("Sunset 12:42 PM · start back was 11:32") at large text sizes may not fit one row on a
  small iPhone. Wrapping keeps every time whole; truncation would hide the one time that matters. Android's rule that
  changing info gets its own window holds: the line has its own row.
- *Battery.* The line and the alerts are worked out on fixes the recording already receives and on the watch's tick;
  nothing here keeps the screen or a sensor on longer. A scheduled notification costs nothing while it waits [general].

## 5. Failures and what fills each gap

| Failure | What the person sees | What still works | Gap |
|---|---|---|---|
| No position yet | No line (Android's rule) | The alerts, once a position comes | None new |
| No GPS fix (canopy) | "in 1 h 12 min · dark 7:13", no start-back time | Sunset from any fix; leave-by falls back to sunset minus the margin | As on Android |
| Silenced or in a Focus | W6, widened (Q10) | The Lock Screen entry; the line on screen | No sound; vibration only if the person's own setting allows; on Android these alerts break through |
| Notifications off | W7, widened, at each recording's start; and at Back by's set (Q11) | The line and Back by's line on screen | In a pocket, no alert of any kind |
| Forager closed during a recording | W5 at the next opening | A scheduled Back by, if Q2 so rules | The sundown alerts stop with the recording, as on Android |
| AlarmKit refused (if Q3 picks it) | A line saying Back by will come as an ordinary notification (new words) | The ordinary notification | Silence and Focus hold it back |
| Polar night | "Sun stays down today" (unruled on Android) | Back by | Words not yet ruled |

## 6. For the planner: what the frame and K do not yet offer

Each is a seam, not a product choice; listed so the build does not discover them.
- **Two slots in the strip.** `MapFrameSlots` has `clusterPill`, `topCard` and `mapLayers` only (map frame audit,
  section 5, on `app-map-frame`) [read]. Step 2 needs one for the evening lines under the readouts, and one for the
  three-dot button at the strip's end.
- **`overridesSilence`.** Android's watches build their alerts with `overridesSilence = true` (`SundownWatch.kt:343`,
  `BackByWatch.kt:227`) [read], and K's iOS delivery posts **nothing** for an alert with that flag
  (`IosAlertDelivery.kt:35` to `:38` on `app-off-track-alert`) [read]. If the watches move to `:shared` unchanged, every
  sundown and Back by alert on iPhone is logged and dropped. -317's "ordinary" needs the flag mapped on iOS, not obeyed.
- **The tap and the actions.** K's notification delegate implements only "will present" (`ForegroundAlertPresenter.kt:24`
  to `:28` on `app-off-track-alert`) [read]; Back by's actions and every tap need the response handler too.
- **The notification prompt** is asked at the first Record (-305 answer 4). Back by can be set only while recording, so
  Record always comes first; no second moment is needed [inferred].

## 7. New wordings needed

None drafted here; the planner drafts them (Q13). Android's words are kept wherever Android has them.

- **N1. W6 widened:** silent mode and a Focus may hold back every Forager alert, not only off-track (Q10).
- **N2. W7 widened:** notifications off means no off-track, sundown or Back by alert while Forager is not on screen
  (Q10).
- **N3. Back by set with notifications off:** a line in the Back by section, said at the moment it is set (Q11).
- **N4. If Q3 picks AlarmKit:** the reason line in the system's consent prompt (`NSAlarmKitUsageDescription`), and the
  line shown when it is refused.
- **N5. Polar night:** "Sun stays down today" is Android's coder's words, not yet ruled (section 1.1); the planner may
  carry it to Forager's planner or to the owner.
- **N6. If Q4 picks the sheet:** none; the sheet has no title on Android's menu and needs none. Its grabber's VoiceOver
  label "Close" already exists in the frame.

Unchanged and reused: every line in section 1.1, the alert words in 1.2, "Back by", "Pick a time…", "Clear", "Start a
recording to set a Back by time.", "Back by 3:30 PM", "You planned to be back by 3:30 PM", "I'm back", "+30 min", "Sundown
alerts", "Dark under trees", the four margins, "Off-track reminder", "Quick settings", "Set", "Cancel".

## 8. What the simulator cannot show

The owner's word is that device checks run on the simulator (RECORD -242). This does not ask that again; it lists what
step 2 ships unseen on any iPhone. What a simulator can show [general]: the strip with the line in every state, against
the safe area, in both orientations and at every Dynamic Type size; the quick settings and every row; the time wheels;
12- and 24-hour clocks and time zones; a scheduled local notification appearing at its time, its actions, its tap; the
line moving when the margin changes; a fed walk and a set clock driving the three alerts in order.

| What | Why not on a simulator | What that leaves unchecked |
|---|---|---|
| A real sunset on a walk | The clock and fixes are fed | The line's windows opening on time across a real evening; the start-back time against a real walk back |
| Real fixes under trees | Every simulated fix reports a fixed accuracy (RECORD -282) | The "unknown walk back" form in practice; leave-by falling back to sunset minus the margin |
| Hours in a pocket | A Mac does not suspend or close an app as an iPhone does | Whether the watch is still running at the leave-by time; whether the iPhone closes Forager, and so whether Q2's scheduled Back by is what reaches the person |
| Sound and vibration | No speaker in a pocket, no motor, no silent switch | Whether any of the four alerts is heard or felt; silent mode; a Focus; whether the system's single vibration is noticed where Android gives three long buzzes |
| AlarmKit (Q3) | Whether it breaks through silence can only be checked with a silent switch [inferred] | All of Q3's second option |
| The Lock Screen in a hand | No glove, no glare | Whether a person finds "I'm back" and "+30 min" by pressing the notification, outdoors |
| A thumb | A mouse is not a thumb | Reaching the three dots at the top right one-handed; the 36 or 44 point target (Q5) |
| Sunlight | No glare on a Mac screen | Whether the second line of small type on an 80% strip reads in sun |

**The plain consequence.** Step 2's purpose is to reach a walker before dark with the phone in a pocket. As with K, the
logic is shared and testable; whether an iPhone delivers it, and whether it is felt, is unseen until a phone is used.

## 9. Questions for the owner

Where the owner has ruled, the ruling is the first option, quoted. I mark an option Recommended only where I am
confident and it does not depart from a ruling; where I am not, no option is marked.

**Q1. Which sundown alerts ship on iPhone.** RECORD -2: "The three sundown alerts are not promised." RECORD -317 then
ruled them in as ordinary notifications. I read -317 as superseding -2, and ask so the record says so.
- All three (heads-up, leave-by, sunset), as ordinary notifications. The owner, -317: "With step 2, ordinary
  (Recommended)". (Recommended)
- The leave-by alert only; the line carries the rest.
- None; the line only, as -2 promised.

**Q2. How Back by and the sundown alerts reach a person when Forager is not running** (the port map's question 5).
- Back by scheduled with the system when it is set, so it arrives even if Forager was closed; a late alert after the
  walker is home is accepted. The owner, -2: "Back by alerts at the set time, and a late alert (after the walker is home)
  is accepted." The sundown alerts posted by the running watch, as on Android. (Recommended)
- As on Android: both posted only by the running watch; if Forager is closed, nothing arrives.
- Both scheduled ahead: Back by when set; each sundown alert rescheduled at every evaluation, so a closed Forager still
  sends the last one worked out, with its walk back as last measured.

**Q3. How strongly Back by interrupts.**
- An ordinary notification: the silent switch and a Focus hold it back. The owner, -317: "With step 2, ordinary
  (Recommended)".
- On iOS 26 and later, an AlarmKit alarm: it breaks through silent mode and a Focus, shows "I'm back" and "+30 min" as its
  stop and second button, and asks the person's consent with its own prompt (new words, N4). Older iPhones (the app
  supports iOS 16, `iosApp/project.yml:9`) get the ordinary notification. Not offered in -317; I found it today.

No option is marked. The first is the ruling; the second is new information. Apple describes alarms as for "things that
occur at a fixed, pre-determined time", which Back by is, and says they are "not a replacement for ... time-sensitive
notifications" [source S9]. It would bring back, for Back by alone, what Android does (break through silence).

**Q4. What the three dots open.**
- A panel dropping from the three dots at 80%, as on Android.
- A sheet from the bottom, fitted to its content, with a grabber, as ruled for sheets ("Android's, iPhone rules").

No option is marked. The panel keeps Android's look and place; the sheet puts the controls within thumb reach and is the
iPhone form for a short set of settings [general].

**Q5. The three-dot button's size.**
- 36 points, the owner's choice for Android: "Let's start with 36dp on the gear tap" (`MapQuickSettings.kt:110` to
  `:114`).
- 44 by 44 points, Apple's minimum; the strip is 8 points taller.
- 44 points wide, 36 tall: the strip stays as thin as Android's; the target is below Apple's minimum in height only.

No option is marked. The owner chose a thin strip knowingly on Android; on iPhone the 44-point minimum is Apple's.

**Q6. On and off rows** (Sundown alerts, Off-track reminder).
- Switches at the row's trailing end. Apple: "Use the switch toggle style only in a list row"; it gives no checkbox for
  iOS [source S11]. (Recommended)
- Checkboxes, as on Android.

**Q7. The darkness margin.**
- A segmented control of the four choices, Apple's control for "closely related choices", up to about five on iPhone
  [source S12]. (Recommended)
- Four chips, as on Android.

**Q8. "Pick a time…".**
- The iPhone's time wheels in a sheet, with Set and Cancel, as the Clock app sets an alarm. (Recommended)
- Material's clock dial in a dialog, as on Android.

**Q9. Back by's alert: its answers on iPhone.**
- "I'm back" and "+30 min" as notification actions; a tap opens Forager on the map with a sheet holding the same title
  and both buttons. (Recommended)
- The two actions only; a tap opens Forager on the map and nothing more.
- No actions; a tap opens the sheet.

Android's tap does nothing; on iPhone, Apple says a tap should show related content [source S13], and the actions are
hidden until the notification is pressed [general], so the sheet is the dependable path.

**Q10. W6 and W7 now that every alert is ordinary.** As approved they speak of the off-track alert only.
- Widen both to every Forager alert (N1, N2); W6 stands once at the foot of the quick settings. (Recommended)
- Widen both; W6 stays under the Off-track reminder switch, as ruled in -305.
- Keep W6 and W7 as approved, and add a second standing line for Back by and the sundown alerts.

**Q11. Setting Back by while notifications are off for Forager.**
- Say so in the Back by section at the moment it is set (N3), besides W7 at the recording's start. (Recommended)
- W7 at the recording's start only.

**Q12. Battery saver on iPhone.**
- Absent until the iPhone's recording has a mode behind it ("hidden, not disabled"). (Recommended)
- Shown, with Android's words, once a piece builds it in step 2.

**Q13. The new words (section 7).**
- The planner drafts them and brings them for approval, as for W1 to W7 (-305 answer 9: "Planner drafts (your
  ruling)"). (Recommended)
- The owner writes them.

## 10. Disclosures

### Confirmed against inferred
- Every [read] line was opened today at the commit named under "Bases". Line numbers are from `cat -n`.
- That Forager keeps running in the background during a recording is inferred from the location settings at
  `CoreLocationWrapper.kt:61` to `:63`; not seen on a phone.
- That notification actions on iPhone are hidden until the notification is pressed, that the system's popover becomes a
  sheet on iPhone, and that the Clock app uses wheels are [general], not checked against a source today.
- I did not read Android's landscape strip with the line, the navigation card's layout code beyond
  `NavigationCardEvening.kt` and `CompactMapPortraitNavigationCard.kt:45` to `:60`, or the recording service's wiring of
  the actions.

### The prior-art sample
- One watch maker's manual page was read [source S1]; its data field and forum results were search summaries only
  [search S2, S3]. The two map apps, the sunset apps and the safety app are search summaries of store listings or the
  makers' own pages [search S4 to S7]. No outdoor app's own help page on a turn-around time was found. Apple's AlarmKit
  documentation and session were read [source S8, S9]; a forum thread reporting late alarms on a locked iPhone under
  iOS 26 was seen in a search summary and not verified.

### Could not determine
- Whether AlarmKit alarms can be scheduled while the app runs in the background during a recording (Back by can only be
  set with Forager in front, so this may not matter).
- Whether Compose Multiplatform on iOS reads the system's Reduce Motion setting.
- Whether the iPhone's 12/24-hour setting is what `NSDateFormatter`'s short time style follows in every region [general:
  yes].

### Premises that were wrong or have moved
- The dispatch's "the quick settings with the Off-track reminder switch": on Android it is a checkbox, and the row's form
  is itself open on Android (section 1.4).
- RECORD -2's "The three sundown alerts are not promised" and -317's ruling them in sit side by side in the record; Q1.
- The watches move to `:shared` with Android's `overridesSilence = true`, which K's iOS delivery refuses (section 6).

### Decided beyond scope
- Section 3.6's tap opening the map, and Q9's sheet, add a behaviour Android does not have.
- Q3's AlarmKit option was not in the dispatch or in -317.
- I kept other makers' products unnamed.

## 11. Sources

Fetched 2026-12-05.

- **S1** A GPS watch maker's manual, "Setting Sunrise and Sunset Alerts". https://www8.garmin.com/manuals/webhelp/fenix3/EN-US/GUID-E3FEFEA4-EDF3-4257-8D38-DF3C15AEEB8F.html
- **S2** The same maker's "Data Fields" page, search summary only. https://www8.garmin.com/manuals/webhelp/gpsmap66i/EN-US/GUID-37A0AE2A-98CD-4463-ADB9-13749D79B09F.html
- **S3** The same maker's forum, a clock-and-sun data screen in hiking activities, search summary only. https://forums.garmin.com/outdoor-recreation/outdoor-recreation/f/enduro-3/413436/can-not-remove-data-screen-clock-with-sun-is-it-just-me/1941840
- **S4** A trail map app's features page, search summary only. https://onxmaps.com/backcountry/app/features
- **S5** Another trail map app's App Store listing and reviews, search summary only. https://apps.apple.com/app/gaia-gps-mobile-trail-maps/id1201979492
- **S6** App Store listings of sunset apps, search summaries only. https://apps.apple.com/au/app/id1455218195 and https://apps.apple.com/us/app/id6740467728
- **S7** A trail-safety app's App Store listing, search summary only. https://apps.apple.com/us/app/cairn-the-trail-safety-app/id964300002
- **S8** Apple, AlarmKit. https://developer.apple.com/documentation/alarmkit
- **S9** Apple, WWDC25 session 230, "Wake up to the AlarmKit API". https://developer.apple.com/videos/play/wwdc2025/230/
- **S10** Apple, HIG, Pickers. https://developer.apple.com/design/human-interface-guidelines/pickers
- **S11** Apple, HIG, Toggles. https://developer.apple.com/design/human-interface-guidelines/toggles
- **S12** Apple, HIG, Segmented controls. https://developer.apple.com/design/human-interface-guidelines/segmented-controls
- **S13** Apple, HIG, Notifications. https://developer.apple.com/design/human-interface-guidelines/notifications

From my earlier proposal (`docs/design/2026-12-04-ios-record-screen.md` on `design-j1`), relied on and not fetched again:
Apple's 44-point hit region (its S3, S5) and its notification and Focus sources (S4, S13 to S17).
