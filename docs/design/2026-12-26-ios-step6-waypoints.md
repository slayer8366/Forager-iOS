# Step 6 on iOS: waypoints, and navigating to a waypoint

A proposal from Yarrow Legend, the iOS designer, 2026-12-26. It answers the planner's dispatch for step 6 of the order
ruled in RECORD -244 ("navigating to a waypoint"), lane W of -410. It is a proposal. Nothing here is decided, and nothing
here is code. The owner rules on every choice a person would see.

## How to read this

**Bases.** Forager `pre-main` at `88cea1aa5`. Forager-iOS `app` at `9873677`; the record on `records-after-236` at
`32cfc484`; the gap survey `Labs/notes/ios-prebuild/2026-12-26-port-gap.md` and its parts. An Android path is under
`app/src/main/java/com/zynergylabs/forager/app/` unless it starts with `shared/` (then
`shared/src/commonMain/kotlin/com/zynergylabs/forager/app/`). An iPhone path starting `cm/` is under
`app/src/commonMain/kotlin/com/zynergylabs/forager/app/`, `im/` under `app/src/iosMain/kotlin/com/zynergylabs/forager/app/`.

**Marks.** **[read]** I opened the file at that line today. **[inferred]** my reasoning, not seen running. **[general]**
general knowledge of iPhones, not checked against a source today. **[survey]** taken from the gap survey, not re-read.

**What I did not do.** I ran nothing and saw no render of either app. I fetched no web page.

**The rulings this proposal stands on, quoted, not re-asked.**
- "Everything except the camera" (-408); -244's order: settings and credits, then navigating to a waypoint, then the way
  back along trails.
- "Yes, as Android on all four (Recommended)": five tabs, "the Journal as ... Entries | Records", Battery saver, GPX
  import (-410). The Live Activity, with Stop, "In the first release (Recommended)" (-410). Standing: "Nothing extra" for
  the background prompt; "Accept and tell" for silent mode; Tools as a page (-410).
- Going back: "iPhone habits (Recommended)"; the look: "Forager look, iPhone behaviour (Recommended)"; sheets and
  dialogs: "Android's, iPhone rules (Recommended)"; toasts: "App's message bar (Recommended)" (-245).
- The iPhone follows Android by default (-363). Device checks are simulator checks (-242; carried, not re-asked).
- Step 5's answers (-409): units follow the region until chosen; settings in a file kept out of device backups; no row
  shown disabled.

Where a question in section 6 touches one of these, its first option is the ruling.

## 1. What Android has [read]

### 1.1 How a waypoint comes to exist

Three paths, and only three: the recording's two automatic waypoints, the map's "+", and GPX import.

- **The origin waypoint ("Start").** At the first fix of a recording that passes the mode's accuracy gate and is a GPS
  fix, the app saves a waypoint there, linked to the track, designation ORIGIN (`ui/track/TrackRecordingLocationFixes.kt:110`
  to `:120`; `ui/track/TrackRecordingAutoWaypoints.kt:66` to `:96`). The track is pointed at it
  (`TrackRecordingAutoWaypoints.kt:79` to `:82`). From then on it is the start the screen and the return watch measure to;
  before it exists, the track's first point is (`:45` to `:58`). A failed save is retried at the next gated fix (`:88` to
  `:93`).
- **The end waypoint ("End").** At Stop, from the last fix that passed the gate; none if no fix ever did; saved after the
  stop, so the stop is never held up (`ui/track/TrackRecordingViewModel.kt:663` to `:674`;
  `TrackRecordingAutoWaypoints.kt:102` to `:115`).
- **Their names** (`domain/AutoWaypointName.kt:21` to `:32`): "Start · Oct 7, 2026, 9:41 AM" or "End · …", the time in the
  phone's 12- or 24-hour form ("Oct 7, 2026, 09:41"), always US month names (the name is stored text, `:15` to `:19`).
- **"Drop waypoint" from the map's "+".** The cluster's "+" (VoiceOver "Plan a trip or log a find here",
  `ui/map/MapIconBar.kt:159`) opens a small tile with three chips, "Trip", "Find", "Waypoint"
  (`ui/availability/AddActionTile.kt:161` to `:163`). "Waypoint" starts the centre-pin picker: a pin fixed at the map's
  centre, the line "Pin at: 45.3736, -121.6959" and "OK" and "Cancel" (`ui/map/CentrePinLocationPicker.kt:249`, `:504` to
  `:510`; the stacked layout's instruction "Pan the map to position the pin, then confirm.", `:197`). "OK" opens the name
  dialog (`ui/availability/AvailabilityMapOverlaysUi.kt:207` to `:252`): "Name this waypoint", a field labelled "Waypoint
  name" filled with "Waypoint N" (`ui/availability/AvailabilityPureFunctions.kt:139`, N the waypoints shown plus one,
  `ui/availability/AvailabilityCompactMapUi.kt:771` to `:779`), "Cancel" and "Drop waypoint" (off while the name is blank).
  Dropped while a recording runs, it is linked to that track; otherwise it stands alone
  (`ui/track/TrackRecordingLists.kt:100` to `:119`). The comment there calls this "the one place a user adds a waypoint"
  (`:101`). A failed save says "Couldn't save waypoint." (`:116`).
- **GPX import:** "the file's waypoints all go with the first" track (`domain/ImportGpxUseCase.kt:19`), with their notes
  (`:98`).

The waypoint itself (`shared/domain/model/Waypoint.kt:23` to `:32`): id, lat, lng, altitude, name, note, created time,
track id, designation (ORIGIN, END or none).

### 1.2 Where waypoints show

- **The map.** A pin glyph (`ui/map/MarkerGlyphs.kt:58`, `:292`), in the Waypoints layer, switchable in Tools > Map Layers
  ("Waypoints", `ui/availability/MapLayersToolsSection.kt:92`). **Names on the map** as small bitmaps in Noto Sans Medium,
  crowded names hidden until zoomed in, a route's stops always named (`ui/map/WaypointNameLayers.kt`, its head comment),
  under the setting "Waypoint names", on by default (`ui/availability/MapSettingsSection.kt:17` to `:24`).
- **A tap on a pin opens its bubble** (`ui/map/MapFeatureBubble.kt:91` to `:110`): the name; the MGRS line; "Elevation
  1352 ft" when the ground's height is known (`ui/map/MapBubbles.kt:394` to `:397`); then "Navigate", "Plot route",
  "Details" (`MapFeatureBubble.kt:100`, `:101`, `:108`). "Directions" only for a waypoint known only from a journal
  entry's copy (`:102` to `:106`).
- **Stacked pins** follow "Crowded icons": "Zoom in, then fan" (the default) or "List", which opens the list at once
  (`ui/availability/MapSettingsSection.kt:29` to `:34`). The list's heading: "N records at this spot" ("1 record at this
  spot") (`ui/map/CrowdedStackBubble.kt:43`); rows "Icon, name, date" (`ui/map/CrowdedListRows.kt:12`).
- **Records.** The Journal's Records has five chips, All, Finds, Tracks, Waypoints, Offline maps
  (`ui/log/RecordsFilterChips.kt:176`). A waypoint row (`ui/availability/AvailabilityTripsWaypointsUi.kt:295` to `:325`):
  its name, its MGRS line (none where MGRS cannot say), "45.3736, -121.6959", and a Navigate icon button (VoiceOver
  "Navigate to <name>", `:321`). Empty: "No waypoints dropped yet. Tap the add button on the map to drop one." (`:250`).
  In All, the type word is "Waypoint" (`ui/log/RecordsLogbookList.kt:332`).
- **The waypoint's details** (`ui/log/RecordDetailsContent.kt:64` to `:88`): the name; "MGRS"; "Coordinates"; "Created";
  "Track" (for one linked to a track; "Not loaded" if that track is not in the list); "Used in" ("no journal entries",
  "1 journal entry", "N journal entries", `ui/log/RecordDetailsFormat.kt:23` to `:27`); then "Navigate" and "Directions"
  side by side, centred (`ui/log/RecordDetailsNavigateRow.kt:38` to `:54`).
- **A track's details:** "Waypoints on this track" (`ui/log/RecordDetailsFormat.kt:88`), oldest first, each its name and
  when it was dropped; a tap opens that waypoint's details in the sheet's place, and Back returns to the track
  (`ui/log/RecordDetailsContent.kt:210` to `:248`). It lists only dropped waypoints: Start and End are left out
  (`ui/log/TrackThumbnail.kt:181`, `designation == null`). A track with none shows no section.
- **The track's GPX** carries its waypoints (the iPhone's export reads `getForTrack`, `im/journal/IosTrackActions.kt:104`).

### 1.3 Names, rename, delete with Undo

- **No rename for a waypoint.** I found none: the repository has no update but `detachFromTrack`
  (`shared/domain/WaypointRepository.kt:12` to `:42`), and nothing in `app/src/main` renames one (searched "rename",
  "updateWaypoint"). Tracks have Rename; waypoints do not.
- **Delete is a swipe on a Records row** (two-stage: it rests open with its action, a full swipe deletes,
  `ui/log/SwipeToDelete.kt:4` to `:11`). The waypoint hides at once and "Waypoint deleted" shows with "Undo"
  (`ui/log/PendingDeleteSnackbar.kt:56` to `:76`, `:179`), with "· used in 1 journal entry" or "· used in N journal entries"
  when entries keep it, for about 10 seconds (`SnackbarDuration.Long`, `:151`, `:176`). The real delete runs when the bar
  ends without Undo, or when another waypoint is swiped (`ui/track/TrackRecordingPendingDeletes.kt:40` to `:75`). "Couldn't
  delete waypoint." on failure (`ui/track/TrackRecordingLists.kt:126`). **The details sheet has no Delete** for a
  waypoint (a track's has one, `ui/log/RecordDetailsSheet.kt:76` to `:77`).
- **Deleting the target ends its navigation:** "Stopped navigating: that waypoint was deleted."
  (`ui/availability/AvailabilityScreenDeclarations.kt:38`). A waypoint pending Undo counts as gone
  (`ui/availability/AvailabilityWaypointLine.kt`, head comment).

### 1.4 Navigating to a waypoint: the owner's step path

Written at the top of `domain/WaypointNavigation.kt:4` to `:22`, word for word:

> 1. Tap a waypoint, then "Navigate" in its bubble, its details sheet, or Records; with or without a recording.
> 2. The navigation view starts as for a return; the HUD points at the waypoint with its straight-line distance; the
>    navigation control shows the X in a circle, "Stop navigating".
> 3. A straight dashed line from the walker to the waypoint. … inside a downloaded area with trail routes, about a second
>    later it is swapped for the way along trails: a thin dashed leg to the nearest trail, the trail, a thin dashed leg to
>    the waypoint, "by trail" in the HUD, re-routed quietly once per stray of more than 50 m. Outside an area, or with no
>    route, the straight line stays, with a note in the HUD saying why. Foreground only; arrival is still the straight
>    distance's.
> 4. Arrival as at the start: the ring with a check and "Arrived"; navigation stays on until ended.
> 5. Back or the X-circle ends it. Back goes back to where Navigate was tapped.
> 6. A return under way is overruled while this is active, and picks up again when it ends.
> 7. The off-track alert and the walked-path line belong to the return; neither runs meanwhile. The way along trails to
>    the waypoint … has no alert of its own: its re-route makes no sound and no vibration.
> "Pick navigation back up": the chosen waypoint survives the app being closed by the phone.

**Where Navigate starts, and where Back returns** (`ui/map/WaypointNavigationOrigin.kt:16` to `:58`): the map bubble (the
bubble opens again on its pin), the waypoint's card on the map, a Records row, the Records details sheet, a journal
entry's map, a route card (`ui/availability/NavigationReopen.kt:25` to `:48`).

**Starting and ending** (`ui/availability/AvailabilityViewModelWaypointNavigation.kt:33` to `:60`): a running return is
paused and marked to resume; the navigation is kept (`waypoint_navigation.target_id`, `.resumes_return`, `.target_kind`,
`data/repository/DataStoreWaypointNavigationRepository.kt:84` to `:87`). Ending (Back, the X, the card's X, or the waypoint
deleted) clears it and resumes the paused return, which "captures its line afresh" (`ui/track/TrackRecordingReturnLeg.kt:5`
to `:16`). The X on a waypoint navigation ends it at once; only a return's X asks "Exit navigation?"
(`ui/availability/NavigationHud.kt:80` to `:83`).

### 1.5 The straight-line stage (no routing)

- **The line** (`ui/availability/NavigationArrival.kt:41` to `:96`): from the walker's fix to the waypoint, dashed. A
  fresh fix (under 30 s) draws it current; a stale fix (30 s to 5 min) draws it faded; with no fix or a lost one the last
  line is kept, grey ("Grey once location is lost"); none after a cold start until the first fix; none once arrived.
  Thresholds: `shared/domain/NavigationReadout.kt:110` to `:111`.
- **Arrival** (`NavigationArrival.kt:13` to `:16`; `shared/domain/NavigationReadout.kt:60` to `:73`): within twice the
  fix's accuracy, at least 15 m, straight line, on a fix that is not lost. "Arrived" and the ring; the navigation stays on.
- **The card's figure:** the distance and its kind, "0.3 mi straight" (`ui/availability/NavigationHudReadout.kt:37` to
  `:38`); "within 16 ft" (short "≤ 16 ft") inside the fix's error circle; "≈ 10 m" beyond it
  (`ui/availability/NavigationHud.kt:112` to `:113`); "—" with a lost fix (`ui/availability/NavigationReadout.kt:121`).
- **Status words** (`ui/availability/NavigationReadout.kt:178` to `:211`, `:255` to `:258`): "Approaching" within 100 m;
  "Last fix 45 s ago"; "Approaching · last fix 45 s ago"; "No fix for 6 min"; short forms "45 s old", "No fix 6 min"
  (`ui/availability/NavigationHudFit.kt:34` to `:37`). With no fix at all: "Location services unavailable"
  (`ui/availability/NavigationHudText.kt:38`).
- **The turn line** (needs the compass): "Slight left · 10°" bands (`shared/domain/NavigationWords.kt:35` to `:94`; the
  card shows the degrees, `turnText`); "Target" in the degrees' place after 5 minutes without a fix, "No target" with no
  target (`ui/availability/RoundedMapCardFit.kt:86` to `:87`).
- **No compass:** the heading reads "Compass unavailable" (`ui/availability/NavigationReadout.kt:45`) or "Compass
  unreliable" (`:49`); the card's status space says "No compass" (`ui/availability/NavigationCardStatusPlace.kt:66` to
  `:67`).

### 1.6 The trail-route stage (needs routing)

`ui/availability/AvailabilityWaypointRoute.kt:66` to `:102`; `domain/wayto/*`. At the first fix the way along trails is
asked for; until it comes, the straight line. Then the line along trails, "by trail" and the needle along it; a stray of
more than 50 m re-routes once, quietly; off the line for 15 s the trail part dims and the card reads "Off trail", back on
for 10 s "Back on trail" for 5 s (`ui/availability/NavigationHudText.kt:94` to `:98`; `NavigationReadout.kt:200` to
`:202`); foreground only (-1652 Q5 on Android). No trail route: the straight line with a note
(`domain/wayto/WayToWaypoint.kt:41` to `:94`, thirteen notes, e.g. "No trail routes here · straight line", "Trail routes
not downloaded · straight line"); the card shows only two, "Trail routes not downloaded" and "Trail routes need an app
update" (`NavigationHudText.kt:100` to `:107`). A street drop-off and pick-up for a pin at a building
(`domain/wayto/WayToEnds.kt`). "Plot route" in the bubble and navigating to a planned trip belong here too.

### 1.7 The compass, the needle and the tilted view

`ui/map/NavigationView.kt:4` to `:83`, the owner's step path: "Tap Return > the map tilts about 45°, turns so the way you
face is up, and places you a little below the centre; it follows you. Drag the map > it stops following; "Return to
Route" appears; a tap brings the view back. The compass gets stuck > "Compass calibrating…"; about 15 s of retrying; if it
recovers the view carries on, if not the map turns north-up and says so; facing-up comes back by itself. Stop navigating
> flat and north-up, as it was." The pill is now "Re-center" (`ui/availability/ReturnToRoutePill.kt:39` to `:45`). The
same view serves a waypoint navigation (step 2 of 1.4). True heading: `ui/map/TrueHeading.kt`,
`sensor/AndroidCompassProvider.kt`, `domain/CompassTrustJudge.kt`, `domain/HeadingSmoother.kt` [survey: A6].

### 1.8 Alerts and sounds

None of its own. Step 7 above; "Nothing here alerts, sounds or vibrates" (`AvailabilityWaypointRoute.kt:95`). The
return's off-track alert and walked-path line are paused while a waypoint is navigated to. No arrival sound or vibration
(no haptic or sound call in `ui/availability`; searched).

### 1.9 The settings that touch it

"Waypoint names" (on) and "Crowded icons" ("Zoom in, then fan" or "List") under Settings > Map; their keys
`map.waypoint_names`, `map.crowded_icons` (step 5's table, -409). Tools > Map Layers > "Waypoints".

## 2. What the iPhone has that this builds on [read]

| What | Where |
|---|---|
| The waypoint table, model and repository, Forager's own (`getAll`, `getById`, `getForTrack`, `save`, `delete`, `detachFromTrack`) | `im/data/ForagerRepositories.kt:50`; `shared/domain/WaypointRepository.kt` |
| The way back along the walked track, measuring to the track's first point: "no origin waypoint on iOS yet" | `cm/record/WayBack.kt:27` to `:38` (`origin = null`) |
| The record screen's navigation card: the distance and its kind, the evening lines, the status words, the X; "No arrow and no turn line: there is no compass in step 1" | `cm/record/ui/NavigationCard.kt:46` to `:70` |
| "Arrived", its hold and the ring | `cm/record/RecordScreenController.kt:387` to `:407`; `cm/record/ui/ArrivedRingPainter.kt`; `cm/record/RecordWords.kt:84` |
| "Exit navigation?", "Your track will keep recording.", "Exit", "Keep navigating"; "Stop navigating" | `cm/record/RecordWords.kt:71` to `:81` |
| The Journal's tracks and the track's sheet, which leaves out "Waypoints on this track" because "the iPhone's recording drops no waypoint" | `cm/journal/TrackDetailsContent.kt:48` to `:54` |
| GPX export with the track's waypoints | `im/journal/IosTrackActions.kt:104` to `:109` |
| A centre pin, with "Pin at: …" in Android's form | the offline picker, `cm/offline/OfflinePickerWords.kt:56` to `:59` [survey: `im/offline/OfflinePicker.kt:136`] |
| The strip's heading: always "Compass unavailable" | `cm/frame/FramePlatform.kt:41` |
| The cluster's buttons: no "+" | `cm/frame/FrameIcons.kt:21` (FULLSCREEN, FULLSCREEN_EXIT, NORTH, LOCATE, LAYERS, MAP, JOURNAL, TOOLS) |
| Map taps: none found | no tap handler in `cm/frame/FrameMap.kt` (searched `onMapClick`, `onTap`, `clickable`) [inferred: no bubble yet, survey A4] |
| Shared rules already in the build: `hasArrived`, fix freshness, turn bands, `routeHome` with an origin parameter, `GeoDistance` | `shared/domain/NavigationReadout.kt`, `NavigationWords.kt`, `RouteHome.kt` |

## 3. The proposal

Android's behaviour throughout, in four pieces that can ship one by one.

### Piece (a): waypoints made and shown

1. **Start and End**, as Android (1.1): saved by the recording on the iPhone, with Android's names, in the phone's 12- or
   24-hour form. The way back then measures to Start, as Android's does (`WayBack.kt:38` gets the origin). Nothing new on
   screen; the waypoints table starts to fill.
2. **The "+" in the cluster**, at Android's place (first in the cluster, `MapIconBar.kt:150` to `:210` order), opening the
   tile. Which chips it shows before Trip and Find exist is Q3.
3. **The centre pin**, the offline picker's, with "Pin at: …", "OK", "Cancel".
4. **The name dialog** as an iPhone alert with a text field (-245, "Android's, iPhone rules"): the title "Name this
   waypoint", the field's placeholder "Waypoint name", filled with "Waypoint N" and selected so typing replaces it
   [general: an iPhone text alert's habit], "Cancel" and "Drop waypoint" (off while blank). Linked to a running recording,
   as Android.
5. **Pins on the map** (the Waypoints layer alone, of Android's records layers) and **their names**, with Settings >
   Map > "Waypoint names" arriving now (step 5 left it waiting for this, -409). Tools > Map Layers > "Waypoints" arrives
   with Map Layers.
6. **A tap on a pin opens its bubble:** the name, the MGRS line, then the actions of the pieces that are built: "Details"
   with piece (b), "Navigate" with piece (c), "Plot route" with piece (d). "Elevation …" arrives with the relief heights
   (Android draws no line when not known, so none is drawn) [survey A-36].
7. **Stacked pins:** Q2. Start and End of a loop walk land on almost the same spot, so a stack is the usual case, not a
   rare one [inferred].

Waits for: nothing outside lane W, except the map bubble's frame (survey A4) and the "Waypoint names" bitmaps' font
(Noto Sans, lane S's D11; drawn in the system font until it lands [inferred]).

### Piece (b): waypoints in Records

Android's Waypoints chip (1.2), rows with name, MGRS, coordinates and the Navigate button (the button with piece (c));
the empty line; the details sheet with MGRS, Coordinates, Created, Track, Used in; the swipe to delete with "Waypoint
deleted" and "Undo" in the app's message bar (-245); "Waypoints on this track" in a track's sheet, which already exists
on the iPhone. A details sheet over the map from the bubble's "Details" uses the same content. Where it lives before the
Journal's Entries | Records shell exists is Q1.

### Piece (c): navigating to a waypoint in a straight line

1.4 and 1.5 as Android, no routing needed:
- "Navigate" in the bubble, on a Records row and on the details sheet, with or without a recording.
- The Maps tab opens on the walker; the dashed line, faded on a stale fix, grey when lost; the card: "0.3 mi straight",
  "Approaching", the fix-age words, "Arrived" and the ring, the X "Stop navigating" (ends at once, no prompt).
- A running return is paused and resumes after, "captures its line afresh"; the off-track alert pauses with it.
- Kept across the app being closed, in the settings file step 5 moved out of backups (-409 Q7).
- "Stopped navigating: that waypoint was deleted." in the message bar.
- Units from step 5.
- **Without the compass** the card says "No compass" in its status space and draws no needle and no degrees, as
  Android's does with no sensor (1.5). The **compass, the needle, "Slight left · 10°", the north arrow and the tilted,
  facing-up view** come as a later part of (c) once the iPhone has true heading (survey A6, C9); they are Android's,
  with nothing new to rule, but nothing about them can be seen on a simulator (section 9).
- Where the walker lands after the X: Q4.
- "Directions" beside "Navigate" on the details sheet opens another app: Q5.

### Piece (d): what waits for routing

The way along trails to the waypoint (1.6): the first-fix search, "by trail", the needle along the line, the stray
re-route, "Off trail" and "Back on trail", the two notes the card shows, the drop-off and pick-up; "Plot route"; navigating
to a planned trip; and, beside it, the way back along trails, next turn and route plotting. All need `:brouter` wired
into the app and the route data per area, which need the routing lane on Android first (-410's lane R) and the routing
server and key (owed to the owner, -410). Until then the straight line is all there is, and it carries no note: on
Android only two notes reach the card, and neither applies to a phone with no route data at all [inferred from
`NavigationHudText.kt:100` to `:107`].

### What moves because of iPhone habits

- **No system Back.** Android's Back ends the navigation and returns to where Navigate was tapped (1.4 step 5). An
  iPhone tab root has no back gesture [general]. Q4.
- **The name dialog** is an iPhone alert with a field; **the Undo bar** is the app's message bar; **the swipe** is the
  iPhone's trailing swipe with "Delete" (-245; the Journal's track rows already swipe).
- **The Live Activity** is the recording's (-410), as Android's notification is ("Recording a track",
  `service/TrackRecordingService.kt:422` to `:450` [survey]); navigating to a waypoint adds nothing to it, as on Android.

## 4. What cannot be the same on an iPhone

| Android | On the iPhone | Proposed |
|---|---|---|
| Back ends navigation and goes back to where Navigate was tapped | no back gesture on a tab root | Q4 |
| True heading from Android's sensors with its own trust judge and smoother | Core Location's heading, which reports true heading and an accuracy [general]; the iPhone can also offer its own calibration screen [general] | Android's words and states ("Compass calibrating…", north-up after 15 s, "No compass"); iOS's own calibration screen off — Q6 |
| The 45° tilt, facing-up, follow | MapLibre Compose's camera pitch and bearing on iOS: not known [survey C9] | Android's; if the library cannot tilt, it comes back as a stop |
| Foreground only for the waypoint's route; the straight line is the screen's | without a recording the iPhone gives a backgrounded app no fixes [general]; Android's screen stops too [inferred] | follows Android: the card catches up when the app is back in front; no background alert |
| Directions by a `geo:` link to "whatever navigation app is installed" (`AvailabilityPureFunctions.kt:144` to `:147`) | no `geo:` on an iPhone [general]; every link is a tripwire allowance | Q5 |

## 5. New or changed words

Android's words are kept wherever Android has them. Reused unchanged: "Start · <date>, <time>", "End · <date>, <time>",
"Waypoint", "Name this waypoint", "Waypoint name", "Waypoint N", "Cancel", "Drop waypoint", "Pin at: …", "OK", "Couldn't
save waypoint.", "Navigate", "Plot route", "Details", "Directions", "Elevation <n> ft", "Waypoints", "No waypoints dropped
yet. Tap the add button on the map to drop one.", "Navigate to <name>", "MGRS", "Coordinates", "Created", "Track", "Not
loaded", "Used in", "no journal entries", "Waypoints on this track", "Waypoint deleted", "· used in N journal entries",
"Undo", "Couldn't delete waypoint.", "N records at this spot", "Stop navigating", "Stopped navigating: that waypoint was
deleted.", "straight", "within", "≈", "Approaching", "Last fix … ago", "No fix for …", "Location services unavailable",
"Arrived", "No compass", "Compass calibrating…", "Re-center", "Target", "No target", "No maps app is installed to show
directions."

- **N1. The "+" button's VoiceOver label while "Waypoint" is its only choice** (if Q3 picks the one-chip tile or the
  straight-to-pin form). Android: "Plan a trip or log a find here" (`MapIconBar.kt:159`), which names neither a waypoint
  nor what the iPhone offers yet. Draft: **"Drop a waypoint here"**, from the chip "Waypoint" and the button "Drop
  waypoint"; Android's label returns when "Trip" and "Find" do.
- **N2. VoiceOver for a pin** on the map. I found no TalkBack label for a map pin on Android (not searched
  exhaustively). Draft: **"<name>, waypoint"**, the bubble's title and the All list's type word.
- **N3. If Q5 picks Apple Maps:** none; "Directions" and the no-app line are Android's.

## 6. Questions for the owner

I mark an option Recommended only where I am confident and it does not depart from a ruling.

**Q1. Waypoints in Records before the Journal's new shell.** -410 ruled the Journal "Entries | Records" with Android's
five chips; that shell is lane J's (survey B1). The iPhone's Journal today is "Tracks | Offline maps".
- **Wait for the shell; the Waypoints chip arrives in it (Recommended):** nothing is built twice. Until then a waypoint
  is reached from its pin's bubble (piece (a)), and its details from the bubble's "Details" (piece (b)'s sheet over the
  map).
- **A third part now, "Tracks | Waypoints | Offline maps", replaced by the shell:** waypoints listed sooner; one layout
  built and then taken away.

**Q2. Stacked pins before the fan.** Android's crowded handling is large (survey A2, about 2,990 lines); Start and End
of a loop stack nearly always.
- **A tap on a stack opens Android's crowded list ("N records at this spot", icon, name, date) until the fan is built;
  the "Crowded icons" row arrives with the fan (Recommended):** the "List" choice is Android's own behaviour, so nothing
  new; the walker always reaches every pin.
- **Build Android's zoom and fan with piece (a):** Android's default from the start; piece (a) waits for it.
- **Only the top pin answers a tap:** the smallest; the pin under it cannot be reached until the fan.

**Q3. The "+" while "Waypoint" is its only choice.** Android's tile has "Trip", "Find", "Waypoint"; Trip needs route
plotting (lane R), Find needs finds (lane J).
- **Android's tile with the one chip "Waypoint"; the others join it as they are built (Recommended):** the shape stays
  Android's and never changes under the walker's thumb, only grows; one extra tap now. N1 for its label.
- **"+" goes straight to the centre pin until a second choice exists:** one tap fewer now; the button's behaviour changes
  later.
- **A tile with all three, two of them saying "not in this version":** I would not pick it (a missing button asks nothing;
  -409: no row shown disabled).

**Q4. Where the walker lands after ending a navigation.** Android: the X ends it and stays on the map; Back ends it and
goes back to where Navigate was tapped (the bubble open again on its pin, the Records row, the details sheet)
(`NavigationReopen.kt:25` to `:48`). The iPhone has the X only.
- **As Android's X: ends, stays on the map (Recommended):** "Stop navigating" does what it says and nothing else; the
  Journal is one tap away on the bar, as it was left (iPhone tabs keep their place).
- **As Android's Back: ends and goes back to where Navigate was tapped:** one tap back to the list; an X on the map can
  take the walker off the map.
- **Both: the X ends and stays; a "‹ <where it started>" button on the card goes back:** Android's two outcomes; one more
  control on the card.

**Q5. "Directions" on a waypoint's details.** Android hands the point to "whatever navigation app is installed"
(`AvailabilityPureFunctions.kt:144` to `:147`); the port map's question "which app opens directions" is still the owner's
(-410: owed). Every link is a tripwire allowance (-399).
- **Apple Maps, the iPhone's own, walking directions to the point; one allowance for its link form (Recommended):**
  always on an iPhone [general]; "No maps app is installed to show directions." if it was removed.
- **A choice of the maps apps installed:** closest to Android's; one allowance per app, and the app must list each one
  it may ask about [general].
- **Leave "Directions" out for now:** "Navigate" alone, centred; differs from Android's sheet.

**Q6. iOS's own compass calibration screen.** Android shows only its words, "Compass calibrating…", then turns north-up
after 15 s. The iPhone can show its own full-screen calibration when the compass asks for it [general].
- **Android's words only; the iPhone's screen never shown (Recommended):** nothing covers the map in the middle of a
  walk; the card and strip say what Android's say.
- **Let the iPhone show its screen when it asks:** the system's own help to recalibrate; it covers the map until
  dismissed.

## 7. Surprises

Reported, not fixed.

**On Android.**
1. **The "+" label names no waypoint:** "Plan a trip or log a find here" (`ui/map/MapIconBar.kt:159`), on the button
   whose tile's third chip is "Waypoint".
2. **"Waypoint N" counts Start and End:** N is the shown waypoints plus one (`AvailabilityCompactMapUi.kt:774`), from
   `visibleWaypoints` (`MainActivity.kt:736`), which holds the automatic ones too [inferred from the names]. After one
   recording, the first dropped waypoint is "Waypoint 3".
3. **A waypoint's note is kept and never shown:** stored (`shared/domain/model/Waypoint.kt:28`), set only by GPX import
   (`domain/ImportGpxUseCase.kt:98`; the name dialog has no note field, `MainActivity.kt:739`), and absent from the
   details sheet and the bubble (`RecordDetailsContent.kt:64` to `:88`, `MapFeatureBubble.kt:91` to `:110`).
4. **No rename and no Delete on the sheet** for a waypoint, where a track has both (1.3). Not wrong; asked about, so
   reported.
5. **The GPX carries Start and End; "Waypoints on this track" hides them** (`TrackThumbnail.kt:181`). Two views of one
   walk's waypoints differ.
6. **A long notice that the card no longer shows:** "Off trail · Head back to the line"
   (`NavigationHudText.kt:94`) is kept, but the card reads its short form "Off trail" whole and short alike
   (`NavigationReadout.kt:200` to `:202`) [inferred: no other reader found].

**On the iPhone.**
7. **The way back measures to the track's first point,** not to a Start waypoint (`cm/record/WayBack.kt:38`). Piece (a)
   changes where "home" is, by the distance between the first point and the first gated fix [inferred].
8. **The `:brouter` README still says "scaffold only"** though the engine is ported [survey].

## 8. For the coders

Notes on the seams, not a plan.

- **Already in `:shared`:** `Waypoint`, `WaypointDesignation`, `WaypointRepository` and `RoomWaypointRepository`;
  `hasArrived`, `fixFreshness` and its thresholds, `isApproaching` (`shared/domain/NavigationReadout.kt`); turn bands
  (`NavigationWords.kt`); `routeHome` with its `origin` parameter; `GeoDistance`; MGRS; the GPX writer with waypoints.
- **In Android's `:app`, to move first (small, piece (a)):** `domain/AutoWaypointName.kt` (`java.time`),
  `domain/CreateWaypointUseCase.kt` (`UUID`), `domain/GetTrackOriginWaypointUseCase.kt`, the origin and end rules in
  `ui/track/TrackRecordingAutoWaypoints.kt` and `TrackRecordingLocationFixes.kt:110` to `:120` (the gate is the shared
  `LocationSampler`'s), `defaultWaypointName`.
- **In `:app`, for piece (c):** `domain/WaypointNavigation.kt` (imports only the model, so it can move as is),
  `nextStraightLine`, `straightLineToTarget`, `arrivedAtStart`, `millisUntilFreshnessChanges`
  (`ui/availability/NavigationArrival.kt`, pure), `navigationReadout` and its words (`ui/availability/NavigationReadout.kt`,
  `NavigationHudText.kt`, `RoundedMapCardFit.kt`), `WaypointNavigationOrigin` and its saved string form,
  `NavigationFacingJudge` (`ui/map/NavigationView.kt`, pure), and the heading rules (`CompassTrustJudge`,
  `HeadingSmoother`, `ComputeTrueHeadingUseCase`) [survey A6].
- **For piece (d):** `domain/wayto/*`, `domain/dropoff/*`, `AvailabilityWaypointRoute.kt`, with lane R.
- **The return's pause and resume:** Android pauses with the return's own Stop and resumes with its own Return
  (`TrackRecordingReturnLeg.kt`); the iPhone's are `RecordScreenController.tapReturn` and the watch's start and end
  (`cm/record/RecordScreenController.kt:286` to `:298`), today reached only through the Return control and its prompt.
- **The kept navigation's three values** go in step 5's settings file (-409 Q7), not `NSUserDefaults`.
- **Hot files:** the map frame (pins, bubble, "+", the line), the Journal page (piece (b)) and the record screen's card
  are single-owner files (-410); pieces (a) and (c) both touch the frame.
- **Pin and name images:** Android draws both as bitmaps (`MarkerGlyphs.kt`, `WaypointNameLayers.kt`); how MapLibre
  Compose on iOS takes images into a style is not known [survey].

## 9. What the simulator cannot show

| What | Why not | What that leaves unseen |
|---|---|---|
| The compass, the needle, facing-up, "Compass calibrating…" | a simulator has no heading [general] | whether the needle points true, settles, or swings under trees |
| The 45° tilt and follow | a mouse is not a walk; no heading | whether the view helps on the trail or only spins |
| Start's first gated fix | simulated fixes carry the accuracy they are given | where Start really lands at a trailhead |
| Arrival at 15 m or twice the accuracy | the same | whether "Arrived" comes at the pin or 30 m short |
| A stack of Start and End at a loop's trailhead under a thumb | no thumb | whether the list opens when a single pin was meant |
| The app backgrounded mid-navigation without a recording | a simulator does not suspend as a phone does | how the card catches up |
| Directions in Apple Maps (Q5) | the simulator has Apple Maps, but no walk | the hand-off on a real phone |

The plain consequence: pieces (a) and (b) are mostly screens a simulator shows well. Piece (c)'s straight line and card
show well too; its compass and tilt ship unseen on any iPhone under -242.

## 10. Disclosures

**Confirmed against inferred.** Every Android string and file and line above is [read] at `88cea1aa5` unless marked.
Inferred, and marked where used: the stack at a loop's trailhead; "Waypoint 3"; the long off-trail notice unused; the
iPhone drawing names in the system font before Noto Sans; what a backgrounded iPhone gets.

**Could not determine.**
- Whether MapLibre Compose on iOS can tilt and turn the camera, take bitmap images into a style, and report taps on a
  layer's features (pieces (a) and (c)).
- Whether Android has any TalkBack label for a map pin (N2).
- Whether deleting a track's Start waypoint changes that track's way back on Android; not traced.
- The iPhone's heading accuracy under trees, and whether Android's 15 s retry suits it.
- The exact form of an Apple Maps link the tripwire would allow (Q5); not drafted, since it is a URL the owner rules.

**Decided beyond scope.** None. Planned trips, finds and route plotting are named only where the waypoint touches them.

## Addendum, 2026-12-26: Directions, the maps apps

Follows the owner's answer to Q5, **"A choice of installed maps apps"** (rejected: "Apple Maps (Recommended)", "Leave
Directions out for now"), and his words: **"Avoid using Apple Maps as much as possible. A lot of people prefer to not
use them"** (RECORD -412). Read as standing for the port: Apple Maps is never the default or the first choice for
directions or any outbound map link. No web page was fetched for this addendum; no file on this rig documents any of
these apps' links (searched `Labs` for each scheme name; the only hits are the port map's and the survey's notes that
`LSApplicationQueriesSchemes` is absent, `docs/research/2026-11-28-port-map/platform.md:705`,
`port-gap-parts/part-D-tabs-settings-platform.md:141`). **Every link form below is from memory, to be checked on a device
or against the maker's documentation.** Positions are placeholders only: `<lat>`, `<lng>`, `<name>` (URL-encoded).

### D1. What Android does when "Directions" is tapped [read]

- **The intent:** `Intent(ACTION_VIEW, "geo:0,0?q=<lat>,<lng>(<name>)")`, the name URL-encoded
  (`ui/availability/AvailabilityPureFunctions.kt:152` to `:156`). It is a place, not a route: `geo:` with a query names
  the point and its label, and the receiving app decides what to show; no travel mode is sent. The comment's reason:
  it "resolves to whatever navigation app is installed rather than assuming a mainstream maps app" (`:145` to `:147`).
- **The launch** (`:172` to `:186`): resolved first; with nothing to resolve it, the toast "No maps app is installed to
  show directions." (`:142`) and a log line; the launch's own failure gives the same toast.
- **What the person sees** [general, Android's system behaviour, not Forager's code]: one app that handles `geo:` opens
  at once; several, and no default set, bring Android's own chooser, which lists the apps and offers "Just once" and
  "Always". Forager draws none of it.
- **Visibility:** the manifest declares `geo:` in `<queries>` so the resolve can see the apps
  (`app/src/main/AndroidManifest.xml:59` to `:63`).
- **The name leaves Forager** in the link, to whichever app opens it.
- **Where Directions appears:** the waypoint's details beside Navigate (`ui/log/RecordDetailsNavigateRow.kt:38` to
  `:54`); a journal entry's copy-only waypoint in its bubble (`ui/map/MapFeatureBubble.kt:102` to `:106`); a planned
  trip's row, its VoiceOver "Directions to <trip name>" (`ui/availability/AvailabilityTripsWaypointsUi.kt:185`).

### D2. The proposed list

**The rule, following Android's:** the iPhone asks each listed app's scheme with `canOpenURL` [general: this needs the
scheme listed under `LSApplicationQueriesSchemes` in Info.plist, and answers only for listed schemes]. One app installed:
it opens at once, as Android's single handler does. Several: the sheet (D4). Apple Maps by D3. **No travel mode is
forced, as Android's `geo:` forces none:** each form below leaves the mode to the app where the form allows it; the
walking and driving values are given where the app takes one, for the owner's information. **Order: alphabetical by
the name shown**, so no app is ranked above another; Apple Maps never first (D3).

| # | Name as shown | Scheme to ask (Info.plist entry) | Link to the point, placeholders only | Mode values | Maker documents it? | How sure |
|---|---|---|---|---|---|---|
| 1 | Google Maps | `comgooglemaps` | `comgooglemaps://?daddr=<lat>,<lng>` | `&directionsmode=walking` or `=driving` | Yes, Google's "Google Maps URL Scheme" for iOS, as I recall it | From memory; fairly sure of the scheme and `daddr`; to be checked |
| 2 | MAPS.ME | `mapsme` | `mapsme://route?dll=<lat>,<lng>&daddr=<name>&type=pedestrian` | `type=pedestrian` or `vehicle` | Yes, the MAPS.ME API, as I recall it; whether today's app still honours it, I do not know | From memory; unsure whether a start (`sll`, `saddr`) is required |
| 3 | Organic Maps | `om` | `om://route?dll=<lat>,<lng>&daddr=<name>&type=pedestrian` | `type=pedestrian` or `vehicle` | Yes, Organic Maps' API (inherited from MAPS.ME), as I recall it | From memory; the same doubt about the start; `om://map?ll=<lat>,<lng>&n=<name>` would show the point without a route |
| 4 | Waze | `waze` | `waze://?ll=<lat>,<lng>&navigate=yes` | driving only | Yes, Waze's deep links, as I recall them | From memory; fairly sure |

**Considered and not listed:**
- **OsmAnd** (scheme `osmandmaps`, as I recall): I recall a link that shows a point (`osmandmaps://?lat=<lat>&lon=<lng>&name=<name>`);
  a directions form for its iPhone app I do not recall. **Not known, not "none":** listed for a device check before
  it is either added or dropped.
- **Gaia GPS, onX, CalTopo:** no directions link that I know of; left out.
- **`geo:`** on an iPhone: the system registers no handler for it [general]. Whether any maps app on the iPhone registers
  it I do not know; where two apps register one scheme, iOS does not say which opens [general], so it cannot stand in
  for Android's chooser. Left out.
- **Google Maps' web form** (`https://www.google.com/maps/dir/?api=1&destination=<lat>,<lng>`) opens the app when
  installed and a web page otherwise [from memory]; the web page is a request out of Forager by way of the browser, so
  it is not proposed.

### D3. Apple Maps, given his preference

Apple Maps comes on a new iPhone and can be removed [general]. Its form, for the owner's information: scheme `maps`
(Info.plist `maps`), `maps://?daddr=<lat>,<lng>&dirflg=w` (`w` walking, `d` driving); Apple documents it in its Map
Links reference, as I recall.

- **(a) Not in the list at all;** with no other maps app installed, Android's words "No maps app is installed to show
  directions." A person with a fresh iPhone taps "Directions" and gets that line, which is not true of their phone:
  Apple Maps is installed. The words would need changing (N8 below).
- **(b) Last in the list, shown whenever it is installed.** A fresh iPhone: the sheet holds Apple Maps alone. With one
  other app installed, the sheet holds that app and Apple Maps; the one-app rule never opens Apple Maps by itself, so it
  is never chosen for the person.
- **(c) Last in the list, and only when nothing else is installed (Recommended).** With any other maps app installed,
  Apple Maps is not offered. A fresh iPhone: a one-row sheet, "Apple Maps", which the person taps; it never opens
  without that tap. This is "avoid as much as possible": it appears only where the only other answer is nothing.

### D4. The sheet and its words

An iPhone action sheet (-245, "Android's, iPhone rules"; Android's chooser is the system's own and has no Forager words).
Its title names where it goes; one button per installed app in D2's order, Apple Maps last by D3; "Cancel" apart at the
bottom, as an action sheet's is [general]. No "Always": Android's chooser offers one, but a remembered choice needs a
Settings row to undo it; not proposed unless the owner asks.

- **N4. The sheet's title: "Directions to <name>",** Android's own VoiceOver words for a trip's Directions button
  (`AvailabilityTripsWaypointsUi.kt:185`). VoiceOver reads it as the sheet's title.
- **N5. Each button: the app's own name,** as in D2: "Google Maps", "MAPS.ME", "Organic Maps", "Waze", and "Apple Maps".
  VoiceOver reads the name; the button's role says it is a button [general].
- **N6. "Cancel",** the iPhone's own.
- **N7. When the chosen app does not open** (removed between the check and the tap): step 5's approved "Nothing installed
  can open this link." in the message bar (-409).
- **N8. Nothing to offer:** Android's "No maps app is installed to show directions." in the message bar, under (b) or (c)
  only where no maps app at all is installed. **If D3 (a) is chosen**, a draft from Android's: **"No other maps app is
  installed to show directions."**

### D5. The tripwire and Info.plist, for the owner's word

Each line is an allowance (-399: every link is the owner's). The source file is the coder's to name; the proposed name is
`cm/journal/DirectionsApps.kt`. The exact whole lines the tripwire would allow, one per app chosen:

1. `internal const val GOOGLE_MAPS_DIRECTIONS = "comgooglemaps://?daddr={lat},{lng}"`
2. `internal const val MAPS_ME_DIRECTIONS = "mapsme://route?dll={lat},{lng}&daddr={name}&type=pedestrian"`
3. `internal const val ORGANIC_MAPS_DIRECTIONS = "om://route?dll={lat},{lng}&daddr={name}&type=pedestrian"`
4. `internal const val WAZE_DIRECTIONS = "waze://?ll={lat},{lng}&navigate=yes"`
5. Under D3 (b) or (c): `internal const val APPLE_MAPS_DIRECTIONS = "maps://?daddr={lat},{lng}"`

and in `iosApp/project.yml`, under the app's Info.plist properties, one line per chosen app:

```
LSApplicationQueriesSchemes:
  - comgooglemaps
  - mapsme
  - om
  - waze
  - maps
```

The `--binary` scan would also have to allow each link's fixed part as the binary keeps it (the form `CREDIT_LINK_URLS`
takes, `tools/network-tripwire.py:121`). The forms 2 and 3 carry `type=pedestrian`; if the owner wants no mode forced,
those two lose it, and so become `…&daddr={name}`. Each is from memory; a line that a device check changes comes back to
him before it is allowed.

### D6. All the new words in one place, for one question

- **N1.** The "+" button's VoiceOver label while "Waypoint" is its only chip: **"Drop a waypoint here"** (Android's is
  "Plan a trip or log a find here", `ui/map/MapIconBar.kt:159`; Android's returns when "Trip" and "Find" do).
- **N2.** A map pin's VoiceOver label: **"<name>, waypoint"**.
- **N4.** The Directions sheet's title: **"Directions to <name>"**.
- **N5.** Its buttons: each app's own name.
- **N6.** **"Cancel"**.
- **N7.** The chosen app did not open: **"Nothing installed can open this link."** (approved at -409).
- **N8.** No maps app at all: **"No maps app is installed to show directions."** (Android's); under D3 (a) only,
  **"No other maps app is installed to show directions."**

### D7. Could not determine

- Every link form in D2 and D3: from memory, none checked today.
- Whether MAPS.ME's and Organic Maps' route links need a start point, and whether MAPS.ME's current app still takes them.
- Whether OsmAnd's iPhone app takes a directions link.
- Whether any iPhone maps app registers `geo:`.
- Whether `canOpenURL` on a scheme listed but not installed is reliable on every iOS version Forager supports [general:
  it answers false].
