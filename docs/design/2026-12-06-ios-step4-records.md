# Step 4 on iOS: Records in the Journal tab, with GPX sharing

A proposal from Yarrow Legend, the iOS designer, 2026-12-06. It answers dispatch
`docs/dispatches/2026-12-06-design-records-ios.md` (branch `records-after-236` at `30c7e5a`), under RECORD -244, -245,
-313, -333 and -335, for step 4 of the first release's order ("Records", -244: "Records with GPX sharing"). It is a
proposal. Nothing here is decided, and nothing here is code. The owner rules on every choice a person would see.

## How to read this

**Bases.** Forager `pre-main` at `5ab4ed49f`. Forager-iOS `app` at `52e3d2a`; the map frame on `app-map-frame` at
`440bec2` (not yet merged into `app`). A Forager path below is under `app/src/main/java/com/zynergylabs/forager/app/` at
`5ab4ed49f` unless it starts with `shared/`, which is under `shared/src/commonMain/kotlin/com/zynergylabs/forager/app/`.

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
- The release: "Safe outing set (Recommended)": "the map, recording and the way back, the end-of-day line and Back by,
  offline maps, Records with GPX sharing, settings and credits"; the order: "Designer's order (Recommended)" (-244).
- "GPX sharing is in the first release; photos come after it." (-245, settled by -244.)
- Going back: "iPhone habits (Recommended)"; the look: "Forager look, iPhone behaviour (Recommended)"; sheets and
  dialogs: "Android's, iPhone rules (Recommended)", which said of this very sheet: "The record sheet gets a grabber, two
  rest heights and swipe down to close", and "Undo bars stay as they are; they already match Apple's advice"
  (design-d1, section 2.3); toasts: "App's message bar (Recommended)"; Tools and the bar: "the first release's bar shows
  Maps, Journal and Tools" (-245).
- Backup across the apps: "Yes, both ways": "the backup format, the track byte layout and all 21 migrations become a
  contract between the two apps" (-245).
- W5: "Recording stopped when Forager was closed. Your track up to then is in Journal." (-306); "Keep W5 as approved
  (Recommended)", "true when Records lands; no build ships before" (-313).
- From Forager's `CLAUDE.md`: "All map chrome gets 80% opacity"; "Don't make me think."

Where a question in section 9 touches one of these, its first option is the ruling, and no option that departs from it
is marked Recommended.

## 1. Android as it is [read]

### 1.1 Where Records lives

- **The Journal tab is two pages behind a switch,** "Entries" and "Records", a segmented control at the top
  (`ui/log/JournalSwitch.kt:20` to `:47`). Entries is Cartography (written entries); Records is the logbook.
- **Records is five filter chips over one list:** All, Finds, Tracks, Waypoints, Offline maps
  (`ui/log/RecordsTab.kt:302` to `:314`, `:478`; labels `ui/log/RecordsFilterChips.kt:174` to `:177`). Finds is the
  default (`ui/log/JournalScreenState.kt:116`). Each chip shows its count. Back from any other chip goes to Finds, then
  out of Records (`RecordsTab.kt:288` to `:290`). A chip's list slides in over the default's (`:355` to `:359`).
- **All** groups the kinds under headers, "Tracks · 4", newest first inside (`ui/log/RecordsLogbookList.kt:269`;
  `ui/log/RecordsLogbook.kt:72`). Its empty line: "No records yet. Record a track, drop a waypoint or download a map, and
  it shows here." (`RecordsLogbookList.kt:144`).
- **The chip and switch state survive** leaving the tab and the activity being recreated (`RecordsTab.kt:179` to `:184`,
  `:258`).

Of those five kinds, the iPhone's first release has tracks (steps 1 and 4) and offline maps (step 3). Finds and entries
come after it (-244, -245); waypoints come at step 6 (-244's order).

### 1.2 The Tracks list

- **Order:** newest first (`ui/track/TrackRecordingLists.kt:94`).
- **The row** (`ui/track/TrackExportPanel.kt:149` to `:206`), at least 48 dp tall:
  - a 40 dp drawing of the track's shape, north up, from its own points; nothing drawn for fewer than two points
    (`:182` to `:186`; `ui/log/TrackThumbnail.kt:28` to `:39`, `:85` to `:103`);
  - title: the track's name if it has one, else its start time, "Oct 7, 2026, 2:14 PM", or 24-hour on a 24-hour phone
    (`TrackExportPanel.kt:243`, `:244`);
  - subtitle: **"N points"**, then "· recording" while it records (`:213` to `:226`); an imported track reads
    "Imported · <date> · N points" (`:224`); a track whose fixes were mostly set aside adds "N more not shown (network
    fixes)", or reads "No usable points — all N fixes were from the network provider" (`shared/.../domain/NetworkProviderFix.kt:117`
    to `:121`);
  - **a Share button on every row**, VoiceOver's counterpart "Share track recorded <date>" (`TrackExportPanel.kt:199`
    to `:204`);
  - a tap anywhere else opens the details sheet (`:168`).
- **Empty:** "No recorded tracks yet. Tap the record button on the map to record one." (`:105`).
- **Delete by swipe,** end to start, in two stages: a short swipe rests open on a Delete button, a full swipe deletes;
  one row open at a time; a tap elsewhere closes it; an accessibility action "Delete" does the same
  (`ui/log/TwoStageSwipe.kt:142` to `:170`; `ui/log/SwipeToDelete.kt:14`). **Never on a track still recording**
  (`TrackExportPanel.kt:132`, `:236`).
- **Undo, not a confirm.** The delete is pending: a snackbar "Track deleted" with **Undo**, about 10 seconds; it commits
  when the bar ends any other way (`ui/log/PendingDeleteSnackbar.kt:56` to `:60`, `:78` to `:88`, `:151` to `:179`). The
  row fades and the rows below close up. A failed delete brings the track back with "Couldn't delete track." above the
  list (`ui/track/TrackRecordingPendingDeletes.kt:167`).
- **Import GPX** sits above the list, with the system file picker (`RecordsTab.kt:411` to `:415`; plan T16).

### 1.3 The details sheet

- **A Material bottom sheet, opened fully expanded,** content scrolling; Back, a scrim tap or a drag down closes it
  (`ui/log/RecordDetailsSheet.kt:137`, `:145` to `:154`). At 80% only over a map (`:143`), which for a track is never in
  portrait (`RecordsTab.kt:459`). A record that leaves the list (a delete) closes it (`RecordDetailsSheet.kt:132` to
  `:135`). It survives rotation (`RecordsTab.kt:258`).
- **In order** (`ui/log/RecordDetailsContent.kt:81` to `:157`):
  1. Title, as the row's, with "Imported" beside it for an imported track (`:101`).
  2. **A 96 dp drawing** of the walk with start, end and dropped-waypoint dots (`:104` to `:108`;
     `ui/log/RecordDetailsFormat.kt:81`). It is a drawing, not a map: "Nothing else in the app draws a track except the
     live MapLibre map" (`TrackThumbnail.kt:31`).
  3. "Waypoints on this track", each a row that opens that waypoint in the sheet's place, Back returning to the walk;
     absent when there are none (`RecordDetailsContent.kt:110`, `:166` to `:194`).
  4. **Five tiles:** Distance, Time (first to last point), Climb, Descent, Moving speed; "Not recorded" for a climb with
     no heights, a dash for a speed too short to measure, "No times in file" for an imported file without times
     (`RecordDetailsFormat.kt:58` to `:71`).
  5. The height profile (`RecordDetailsContent.kt:120`).
  6. Started, Ended ("Still recording" while it records) (`:124`, `:125`).
  7. The set-aside note, as in the row (`:127` to `:129`).
  8. A "Details" fold, closed at first: Points; With height, "45 of 120 points" (`:131` to `:134`).
  9. **Share** and **Delete** as outlined buttons; no Delete while recording (`:135` to `:156`).

### 1.4 The track on the map

**Android has no way to show a recorded track on the map from Records.** The sheet's drawing is the only picture of a
past walk. The map draws only the live recording, and a Cartography entry's tracks when that entry is set "Show on map"
(`ui/log/CartographyShownOnMap.kt:24` to `:36`), which needs Entries, not in the iPhone's first release.

### 1.5 Rename

**Android has no rename for a track.** There is no rename action, use case or query for a track anywhere in
`app/src/main` or `shared/src/commonMain` (searched for "rename", "updateName", "UPDATE tracks SET name"). A recorded
walk has no name (`name` is `null`) and shows its start time; only an imported track carries a name, from its file
(`TrackExportPanel.kt:188` to `:191`; `shared/.../domain/model/Track.kt:47` to `:49`). The dispatch's "rename/delete"
assumed one.

### 1.6 Delete, underneath

Deleting a track first copies its path into any journal entry that keeps it, then unlinks the waypoints dropped on it
(they stay, as ordinary waypoints), then deletes the track and its points (`domain/DeleteTrackUseCase.kt:5` to `:54`).

### 1.7 GPX export and share

- **One function** for the row's button and the sheet's (`TrackExportPanel.kt:259` to `:270`).
- **The file:** GPX 1.1, `creator="Forager"` (`domain/GpxCodec.kt:68` to `:85`); a `<name>` only when the track has one
  (`:76`); the track's points as the app shows them in `<trkseg>`; **and every stored point with its kept-or-set-aside
  verdict, in a `forager:` extension block**, by the owner's ruling that "the export carries the full data set"
  (`:34` to `:46`, `:77`, `:103` to `:114`); the waypoints dropped on the walk as `<wpt>`.
- **Heights:** each `<ele>` converted from the phone's raw height (above the ellipsoid) to above sea level; where the
  phone cannot convert, no `<ele>` at all (`domain/GpxSeaLevel.kt:4` to `:24`; `shared/.../domain/SeaLevelHeight.kt:5` to
  `:9`). The extension keeps the raw height.
- **The name:** `forager-track-2026-10-07-141400.gpx`, from the start time, so the same track overwrites its own file
  (`export/TrackGpxExporter.kt:24` to `:27`, `:95` to `:104`).
- **Where:** the app's cache; files older than an hour are deleted before each export and at app start, because the
  chooser never says when the receiving app is done (`:73` to `:93`, `:110` to `:114`; `ForagerApplication.kt:110`).
- **The hand-off:** Android's chooser, titled "Share track", with `application/gpx+xml` (`TrackExportPanel.kt:293`,
  `:312` to `:318`).
- **Partial:** if the full record cannot be read, the file holds the shown track only, and a toast says so before the
  chooser opens: "Couldn't add the full GPS record. This file has the track only. Share again to retry."
  (`:286` to `:302`; the owner's words, Forager RECORD -660).
- **A track still recording** can be shared (no guard on Share, `RecordDetailsContent.kt:136`): its file holds the walk
  so far.

## 2. Prior art

What I looked for: how established iPhone trail and track apps list recorded tracks, show one, rename it, delete it and
share it as a file.

- **An open-source map app's iPhone manual** [source S1]: tracks in "My Places → Tracks", in folders or a list; each row
  the track's name and its folder; "Sort by" offers last modified, name, creation date, **distance and duration**. A
  single track's actions come from a **long press**: Share, Rename, Delete. Selection mode exports several "as GPX files
  (.gpx)" to "the chosen app or cloud service". No swipe gesture is described.
- **A leading trail-map app's help** [search S2, S3, S4]: export from the item's own page, "Share", then "Export File",
  as GPX and other formats, through AirDrop, mail, text or a cloud service; rename by "Edit" on the item's page on
  iPhone (a pencil beside the name on Android); delete (archive) from the list's three-dot menu or the item's page; an
  older version swiped a row for "Remove".
- **A large trail community app** [search S5]: its help describes exporting activities as files **from its website**;
  I found no in-app export of a recording on iPhone.
- **Small GPX exporter apps for iPhone** [search S6]: "share GPX files via AirDrop, Messages, email, or save to Files
  app"; one offers swipe to delete in its own route list.
- **Apple's own** [general]: in Voice Memos, recordings are a list, newest first, each row its name (by default a place
  or a number) with date and length; a swipe left shows Delete, and deleted recordings go to "Recently Deleted"; the name
  is edited by tapping it; Share is in the row's "more" menu. Mail and Messages delete by swiping a row left. A file
  shared through the share sheet offers "Save to Files" among the actions.
- **Apple's guidance:**
  - "Use the Share button to display an activity view. People are accustomed to accessing system-provided activities
    when they choose the Share button. Avoid confusing people by providing an alternative way to do the same thing."
    The system lists actions "such as Add to Files or AirPlay" itself [source S7].
  - "Avoid displaying alerts for common, undoable actions, even when they're destructive." [source S8]
  - For an app that exports files: "Let people select a destination when exporting and moving documents." [source S9]
  - "In iOS and iPadOS, people must enter an edit mode before they can select table items." [source S10]

**What this tells me.**
- **Share hands over a file through the system share sheet.** Every app checked does it, Files included. No convention
  says otherwise.
- **The row's second line carries figures** where the apps show any (distance, duration, date); none found shows a
  point count.
- **Two camps for a row's actions:** a long-press menu (the open-source app; Apple's context menus) and a swipe (Apple's
  Mail, Messages, Voice Memos). Several apps put Share and Edit on the item's page rather than the row.
- **Rename is ordinary on iPhone.** Every app checked that keeps tracks lets them be renamed. Android Forager does not
  (section 1.5).
- **A saved track shown on the main map** is how both trail apps present one [search S2, S4: "tapping on the item on the
  map"; general]. Android Forager has no such view (section 1.4).
- The sample is thin: one manual read in full, three help centres and a handful of store listings read through search
  summaries, and Apple's own apps from memory. See section 10.

## 3. The iPhone form of each element

### 3.1 The Journal page

| | Android [read] | On iPhone |
|---|---|---|
| Tab | Journal, in the bar | The same: the frame's Journal tab (`FrameTab.JOURNAL`, `app-map-frame`), today an empty page with the title "Journal" (`FrameTabBar.kt:104` to `:121` there) [read] |
| Entries / Records switch | At the top | Absent in the first release: Entries is not in it. A switch with one working side asks the walker to wonder about the other; "hidden, not disabled" (design-s2 Q12, Android's own rule). Q1 |
| Filter chips | All, Finds, Tracks, Waypoints, Offline maps | Only what the release has. Q1 |
| Page title | None in the switch's place | "Journal", a large title at the top as the frame draws it now, scrolling away as the list moves [general: iPhone's large-title list] |
| Landscape | Chips on the switch line in a short window | Waits for the landscape L (-335: "The landscape L waits for the frame") |
| State kept | Chip and open sheet survive | The same: what is selected and which sheet is open survive changing tab and back (rule 5) |

### 3.2 A track's row

| | Android [read] | On iPhone |
|---|---|---|
| Drawing | 40 dp, north up | The same, 40 points |
| Title | Name, or start time | The same; the date in the iPhone's own format and 12/24-hour setting |
| Second line | "N points" | Q2: "N points" as Android, or distance and walking time, "6.2 km · 2 h 10 min", in the units set |
| Recording | "· recording" | The same words; whether the row also carries the recording mark (-245 "Blue mark now") is the build's to match J, not a new mark |
| Set-aside note | As 1.2 | The same text if it can occur on iPhone; whether it can is open (section 6) |
| Share | A button on every row | Q3 |
| Tap | Opens the sheet | The same |
| Height | 48 dp minimum | 44 points minimum (Apple) [general]; the row is taller anyway with two lines and a drawing |

### 3.3 Deleting

- **Swipe left** on a finished track's row shows a red **Delete**; a full swipe deletes. That is both Android's gesture
  and iPhone's (Mail, Messages, Voice Memos) [general], so it carries over unchanged. Swipe actions must also be reachable
  without the gesture: VoiceOver's actions rotor offers "Delete" [general], as TalkBack's custom action does.
- **No confirm; the message bar says "Track deleted" with Undo,** about 10 seconds (the frame's `LONG`, 10 s;
  `FrameMessages.kt` on `app-map-frame`) [read]; it commits when the bar ends. That is Android's and the ruling's ("Undo
  bars stay as they are", -245), and Apple's: no alert for an undoable delete [source S8]. Q4 records it.
- On iPhone, `"used in N journal entries"` never appears: no entries exist in the first release.
- Never for a track still recording, as on Android.

### 3.4 The details

| | Android [read] | On iPhone |
|---|---|---|
| Form | Bottom sheet, opened full | The frame's sheet: grabber, swipe down to close (-245). -245 also said "two rest heights"; the frame's host today fits its content with one rest (`FrameSheetHostView.kt:54` to `:77` on `app-map-frame`) [read]. Q5 |
| Content | 1.3, items 1 to 9 | The same, in the same order |
| "Waypoints on this track" | Shown when there are any | Absent in practice: the iPhone's recording drops no waypoints yet (no origin waypoint is made; nothing in `app/src/iosMain/.../recording` on `app` names one) [read, by search]. The section stays, since it hides itself when empty |
| Tiles | Five, Distance to Moving speed | The same, in the units set |
| Share | Outlined button | A button with Apple's share symbol and "Share" (Apple: the Share button opens the activity view [source S7]) |
| Delete | Outlined button | A red text button, "Delete", at the foot; then the sheet closes and the Undo bar shows (the bar pauses while a sheet is up, `MapFrame.kt:122` on `app-map-frame` [read], so it starts on closing) |
| Rename | None | Q7 |
| Show on map | None | Q6 |

### 3.5 Sharing a track

- **The system share sheet,** opened by Share, holding the `.gpx` file: Messages, Mail, AirDrop, **Save to Files** and
  any app that opens GPX appear there by the system's own list [source S7; general]. No second "Export" button is needed
  for Files (Q8).
- **The file** is Android's, byte for byte in form: the same name pattern, the same extension block, the same `<ele>`
  rule (Q10). This matters beyond sharing: backup "both ways" makes the two apps one data contract (-245).
- **Where it is written:** a temporary file, removed when the share sheet reports it is done [general:
  `UIActivityViewController`'s completion handler], and on the next start for any left behind. This is the iPhone's
  better version of Android's one-hour rule, which exists only because Android's chooser reports nothing (section 1.7).
- **The wait.** Writing a long walk with its full record may take a moment; Share shows the system's small spinner in its
  place until the sheet opens [inferred: not measured on either phone].
- **Partial file:** Android's toast before the chooser would sit under the iPhone's share sheet, unseen. Q9.
- **Still recording:** Share stays offered, as on Android; the file is the walk so far.
- **Import:** Android's "Import GPX" is not part of "GPX sharing". Q11.

### 3.6 The track on the map (Q6)

Android has none, so any form here is new. If the owner wants one, the frame's `mapLayers` slot already carries a line
under the position dot (`MapFrameSlots.kt` on `app-map-frame`, section 5 of its audit) [read]. A tap on "Show on map"
would switch to the Maps tab, draw the walk in the track colour, frame the camera on it, and show a small strip line
"Showing <title>" with a close mark. The honest limit: with no tiles for that area (no signal, nothing downloaded), the
line draws on an empty map; the sheet's drawing never fails that way.

## 4. The field-instrument check

- *Which walk was that?* Date and time as the title, a drawing of the shape. A named walk reads by its name, but only
  imported tracks have names (Q7).
- *How far did I go?* Android's row cannot say; the walker opens the sheet. "N points" asks the walker to know what a
  point is and answers nothing they asked (rule 1). Q2 offers the figures; Distance and Time are already computed for the
  sheet, so the row would show nothing new or estimated.
- *Is this one finished?* "· recording" and no Delete while it records.
- *Did the delete happen?* "Track deleted", with Undo for about 10 seconds; after that, gone. Honest, and nothing to
  confirm.
- *Did the share work?* The share sheet is the system's own and says what it did; if the file is partial, the walker
  must be told before choosing where to send it (Q9).
- *Is the file complete?* Heights: on iPhone, Q10 and section 6 decide whether `<ele>` is true; a file with heights 20 m
  wrong would be a quiet falsehood carried into another app.
- *Glance.* Records is used at home or at the car, not while walking; the list's one-second question is "which walk",
  answered by the date and drawing.
- *Battery.* Nothing here keeps the screen, the GPS or a listener on. Writing a file is a moment's work.
- *Offline.* The list, sheet, drawing and file need no network. Only Q6's map view does, for its tiles.

## 5. Failures and what fills each gap

| Failure | What the person sees | What still works | Gap |
|---|---|---|---|
| No tracks yet | "No recorded tracks yet. Tap the record button on the map to record one." | Record | None |
| Forager closed during a recording (W5) | The track in the list, ended at its last kept fix, by the abandoned-track rule now in `:shared` (-313) | Share, delete | If the rule runs only at the next Record rather than at start, the list would show "· recording" for a walk that is not; the build must close it at start (section 6) |
| Delete fails | The row comes back; "Couldn't delete track." above the list | Everything else | As on Android |
| Full record unreadable | Q9's message; the shown track shared | Share | As on Android, if the message is seen |
| File cannot be written (disk full) | Nothing designed on Android: its share launches the write with no handler (`TrackExportPanel.kt:200`, `:282` to `:285`) [read; that it crashes is inferred] | List and sheet | Needs a line (N4) |
| Share sheet cancelled | Nothing; the file is removed | Share again | None |
| Height cannot be converted | No `<ele>` (Android's "Leave heights out") | The track | As on Android |
| A track with fewer than two kept points | No drawing; the note in words (1.2) | Share (the file holds the full record) | As on Android |

## 6. For the planner: seams, and one finding that is not about the screen

**Heights mean different things on the two phones.** Android stores the phone's raw height, above the WGS 84 ellipsoid,
and converts it to sea level only to show it and to write `<ele>` ("Keep raw, show sea level", `shared/.../domain/SeaLevelHeight.kt:5`
to `:9`) [read]. The iPhone's location adapter stores `CLLocation.altitude` (`app/src/iosMain/.../location/CoreLocationReading.kt:88`
on `app`) [read], which Apple defines as "The altitude above mean sea level"; the ellipsoid height is a separate
property, `ellipsoidalAltitude` [search S11]. So:
- an iPhone track's heights in the shared database are already above sea level, about 21 m higher in western Oregon than
  an Android track's for the same place [inferred from both definitions];
- an export that runs Android's conversion on them would raise them a second time;
- under backup "both ways" (-245), the same column would mean two things depending on the phone that recorded it.
Nothing in `app` or RECORD names the ellipsoid or the geoid (searched). The heights the sheet shows (the profile, and the
height line on the map in step 1) carry the same question. It is for the planner and research, not a screen choice; I
raise it here because step 4 is where a wrong height first leaves the phone. Climb and Descent are differences and are
unaffected.

**Seams the build will need** (none is a product choice):
- **The Journal page.** The frame draws an empty page for Journal (`FramePage`); step 4 needs a slot or a page content
  parameter for it, as `MapFrameSlots` has for the map.
- **The sheet's heights.** -245 ruled two rest heights for this sheet; the frame's host fits content with one. Either
  the host grows a second rest, or Q5 answers otherwise.
- **The share sheet.** `UIActivityViewController` presented from the app's root view controller, with the file's URL
  and its completion handler; iOS-only, behind an interface, as `CLAUDE.md` asks of platform integrations.
- **The exporter.** `GpxCodec.encode` is plain Kotlin string building in Android's `app` module (`domain/GpxCodec.kt:68`)
  [read]; `TrackGpxExporter` is Android files. The codec's encode half could move to `:shared`, as other pieces have
  (-246); decode, which needs an XML parser, is import's, and Q11 decides if it is needed.
- **The heights' converter.** `gpxHeightsAboveSeaLevel` needs a `SeaLevelConverter`; on iPhone that depends on the
  finding above.
- **The abandoned-track rule** must close a closed-during-recording track before the list first shows it (section 5).
- **The set-aside note.** Its words name "the network provider", an Android term. Whether an iPhone track can ever reach
  it depends on the shared fix rule (-248, -281); if it can, it needs iPhone words (N5).
- **The Undo bar across tabs.** The frame's messages show on every tab [read: `MapFrame.kt:122`], as Android's host
  outlives a tab change; nothing to add.

## 7. New wordings needed

None drafted here; the planner drafts them (Q12). Android's words are kept wherever Android has them.

- **N1. If Q7 adds rename:** the action's name, the prompt's title, the field's placeholder (the start time, as the
  title shows it), and its confirm button; "Cancel" is Apple's own.
- **N2. If Q9 picks an alert or a later line:** the partial-file message in that form; Android's text may serve as is.
- **N3. If Q6 adds a map view:** "Show on map", the strip line naming the shown walk, and its close mark's VoiceOver
  label.
- **N4. The file could not be written:** a message bar line (Android has none).
- **N5. The set-aside note on iPhone,** if it can occur (section 6).
- **N6. If Q2 picks figures:** none new: "Distance" and "Time" are the tiles' own; the row uses their values.
- **N7. VoiceOver:** the Share button's "Share track recorded <date>" is reused; if Q3 adds a long-press menu, its items
  are "Share" and "Delete", reused.

Unchanged and reused: "Journal", "Tracks", "No recorded tracks yet. Tap the record button on the map to record one.",
"· recording", "Imported", "Still recording", "Started", "Ended", the five tile names, "Not recorded", "Details", "Show
details", "Hide details", "Points", "With height", "Waypoints on this track", "Share", "Delete", "Track deleted", "Undo",
"Couldn't delete track.", "Couldn't add the full GPS record. This file has the track only. Share again to retry."

## 8. What the simulator cannot show

The owner's word is that device checks run on the simulator (RECORD -242). This does not ask that again; it lists what
step 4 ships unseen on any iPhone. What a simulator can show [general]: the list, rows, swipe, Undo bar, sheet and its
scrolling, at every Dynamic Type size and in dark and light; the share sheet opening with the file, Save to Files into the
simulator's own Files, the file's contents read back; a long fed track's export time on a Mac.

| What | Why not on a simulator | What that leaves unchecked |
|---|---|---|
| AirDrop, Messages to another phone, opening the file in another iPhone app | No second device; most receiving apps are not installed | That the file opens in the apps walkers use, and how they show its name and heights |
| Real heights | Simulated fixes carry the altitude they are given | The section 6 finding in practice: whether an iPhone track's `<ele>` agrees with an Android track of the same walk |
| A real recording killed by the iPhone | A Mac does not close apps for memory as an iPhone does | W5's track appearing ended in the list after the next start |
| A thumb on a swipe | A mouse is not a thumb | Whether the swipe is found and not set off by a scroll |
| Export time of a long walk on a phone | A Mac is faster | Whether Share needs its spinner at all |
| Sunlight | No glare on a Mac | Little: Records is read at rest |

**The plain consequence.** Step 4 is mostly a screen a simulator shows well. What it cannot show is where the file goes
after it leaves the phone, and whether its heights are true.

## 9. Questions for the owner

Where the owner has ruled, the ruling is the first option, quoted. I mark an option Recommended only where I am
confident and it does not depart from a ruling; where I am not, no option is marked.

**Q1. What the Journal tab holds in the first release.** It has tracks; offline maps arrive at step 3 and Android lists
them in Records too.
- Tracks only, as a plain list under the "Journal" title; offline maps stay where step 3 puts them.
- Tracks and Offline maps, as two chips (or a two-part control) under the title, Tracks first.
- Android's whole layout, with Finds, Waypoints and Entries shown and saying "not in this version".

No option is marked. The first is the simplest page; the second keeps Android's home for offline maps, which depends on
step 3's own proposal (not yet written). I would not pick the third: a control that leads nowhere asks the walker to
think (design-d1, section 3, item 13: "a missing button asks nothing").

**Q2. A track row's second line.**
- "N points", as Android.
- Distance and time, "6.2 km · 2 h 10 min", in the units set, on iPhone only.
- Distance and time on both apps (it goes to Forager as its own piece, as -305's answers 2 and 3 did).

No option is marked. The figures answer the walker's question without opening the sheet and are what other apps show
(section 2); "N points" is Android's ruled form, and changing only one app makes them differ.

**Q3. Share from the list.**
- A Share button on every row, as Android.
- No row button; a long press on a row opens a menu with Share and Delete (Apple's context menu); Share stays on the
  sheet.
- Both: the row button, and the long-press menu.

No option is marked. Android's button is one tap from the list; on iPhone a row's trailing button competes with the
tap that opens the row, and the apps checked put Share on the item's page or a menu (section 2).

**Q4. Deleting a track.**
- A swipe, then "Track deleted" with Undo for about 10 seconds; no confirm. The owner, -245: "Android's, iPhone rules
  (Recommended)", with "Undo bars stay as they are". (Recommended)
- A swipe, then an action sheet "Delete Track" / "Cancel".

**Q5. The details sheet's height.**
- Two rest heights, half and full, opening at half, as ruled for this sheet: "The record sheet gets a grabber, two rest
  heights and swipe down to close" (-245, "Android's, iPhone rules (Recommended)").
- One height, opening full as Android's does, so every field shows without a drag; the content scrolls.

No option is marked. The first is the ruling; the second is Android's behaviour, which -245's words did not mention.
At half height the walker sees the title, the drawing and part of the tiles, and drags for the rest.

**Q6. The track on the map.** Android has none.
- None, as Android: the sheet's drawing.
- "Show on map" in the sheet: the Maps tab draws the walk and frames it, with a line in the strip to close it. New on
  iPhone; if wanted on Android too, it goes to Forager as its own piece.
- A small map at the top of the sheet in place of the drawing.

No option is marked. The trail apps checked show a saved track on their map (section 2); Forager's map has no tiles
for a place never downloaded, so a map view can show a line on nothing where the drawing never fails.

**Q7. Renaming a track.** Android has none (section 1.5).
- None, as Android: a walk is known by its start time.
- Rename on iPhone: from the sheet's title (and Q3's menu, if chosen), a prompt with the name filled in. The name then
  goes into the GPX file's `<name>`, as an imported track's does.
- Rename on both apps (to Forager as its own piece).

No option is marked. Every track app checked renames (section 2); the dispatch assumed Android did. A name set on iPhone
only would travel to Android by backup and show there with no way to change it.

**Q8. How a track leaves the phone.**
- The system share sheet only; "Save to Files" is one of its actions. Apple: "Use the Share button to display an
  activity view ... Avoid confusing people by providing an alternative way to do the same thing." [source S7]
  (Recommended)
- The share sheet, plus a separate "Export to Files" that opens the Files location picker.

**Q9. When the file is partial** (the full record could not be read).
- The message bar first, then the share sheet, as Android's order; the sheet would cover the bar.
- An alert before the share sheet with the same words and "Share anyway" / "Cancel".
- The share sheet first; the message bar after it closes.

No option is marked. Android's order would leave the warning unseen on iPhone, which the honesty rule does not allow;
Apple keeps alerts for problems, and this is one, but it is rare and the file still holds the track.

**Q10. What the file holds.**
- Android's file exactly, the full-record extension included, so a track exported from either phone reads the same.
  (Recommended)
- The shown track and waypoints only, no extension, on iPhone.

The extension was ruled for testers' files on Android ("the export carries the full data set"); receiving apps ignore
it [general]. Its heights wait on section 6 either way.

**Q11. Importing GPX.** Android has "Import GPX" and opening a file in Forager (plan T16).
- After the first release: -244's scope says "GPX sharing". (Recommended)
- In the first release, as Android.

**Q12. The new words (section 7).**
- The planner drafts them and brings them for approval, as for W1 to W7 (-305 answer 9: "Planner drafts (your
  ruling)"). (Recommended)
- The owner writes them.

## 10. Disclosures

### Confirmed against inferred
- Every [read] line was opened today at the commit named under "Bases". Line numbers are from `cat -n`.
- That Android's export crashes on a failed write is inferred from the missing handler; I did not look for an app-wide
  coroutine handler.
- That the iPhone's recording makes no origin waypoint is from a search of `recording/` on `app` for "origin" and
  "waypoint"; J's build on `app-record-screen` was not read.
- The 21 m figure is Android's own report's, for western Oregon; elsewhere it differs.

### The prior-art sample
- One manual read in full through a fetch [source S1]. The trail-map app's help, the community app's help and the
  exporter listings were search summaries only [search S2 to S6]; one help page refused the fetch. Apple's own apps are
  from memory [general]. Four HIG pages were read [source S7 to S10]. Apple's altitude page was read through a search
  summary of Apple's own text [search S11].
- I found nothing on how these apps word a partial export, or show a track still recording in their lists.

### Could not determine
- Whether Compose Multiplatform's lists give VoiceOver's actions rotor a swipe action's "Delete" without work.
- Whether the share sheet's "Save to Files" keeps the file name as given [general: yes].
- The export time of a long walk on an iPhone.

### Premises that were wrong or have moved
- The dispatch's "rename/delete": Android has no rename (section 1.5).
- The dispatch's "the track on the map": Android shows no past track on the map from Records (section 1.4).
- Records on Android is mostly Finds (its default) and kinds the iPhone's first release does not have.

### Decided beyond scope
- Section 6's heights finding is outside a screen proposal; I report it because the file carries it out of the phone.
- I kept other makers' products unnamed.

## 11. Sources

Fetched 2026-12-06.

- **S1** An open-source map app's manual, "Manage Tracks" (iOS sections). https://osmand.net/docs/user/personal/tracks/manage-tracks
- **S2** A trail-map app's help, exporting saved data, search summary only. https://help.gaiagps.com/hc/en-us/sections/115001134627-Managing-Your-Data
- **S3** The same, "Rename Saved Data", search summary only (the page refused the fetch). https://help.gaiagps.com/hc/en-us/articles/115003524247-Rename-Saved-Data
- **S4** The same, "Deleting & Archiving Data", search summary only. https://gaiagpshelp.zendesk.com/hc/en-us/articles/215532698-Deleting-Archiving-Data
- **S5** A trail community app's help, "Downloading files", search summary only. https://support.alltrails.com/hc/en-gb/articles/37230403315476-Downloading-files-from-AllTrails
- **S6** App Store listings of GPX exporter apps, search summaries only. https://apps.apple.com/us/app/gpx-export/id1667613575 and https://apps.apple.com/app/id6761850094
- **S7** Apple, HIG, Activity views. https://developer.apple.com/design/human-interface-guidelines/activity-views
- **S8** Apple, HIG, Alerts. https://developer.apple.com/design/human-interface-guidelines/alerts
- **S9** Apple, HIG, File management. https://developer.apple.com/design/human-interface-guidelines/file-management
- **S10** Apple, HIG, Lists and tables. https://developer.apple.com/design/human-interface-guidelines/lists-and-tables
- **S11** Apple, `CLLocation.altitude`, search summary of Apple's page. https://developer.apple.com/documentation/corelocation/cllocation/altitude

From my earlier proposals, relied on and not fetched again: Apple's 44-point hit region (design-j1, its S3, S5); the
sheet and alert habits (design-d1, its S2 to S4).
