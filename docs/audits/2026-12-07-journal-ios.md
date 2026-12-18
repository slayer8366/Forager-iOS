# Step 4 on iOS, the Journal tab: pre-build (dispatch `2026-12-07-journal-ios.md`)

For the Journal's coder. Record: RECORD -245, -338, -339, -341, -345; Forager RECORD -2307 to -2309. Read from the remote: the
dispatch and those records on `records-after-236`; the designer's proposal `docs/design/2026-12-06-ios-step4-records.md` on
`design-s4` (b509498); the frame's seams, `docs/audits/2026-12-06-frame-part2-ios.md` on `app-frame-part2`; the rules dispatch
`docs/dispatches/2026-12-04-repositories-ios-build.md`; this repository's `CLAUDE.md` and Forager's (`pre-main`). Branch
`app-journal` from `origin/app-frame-part2` a4b4f36 (`origin/app` b347bb1 already in it).

Android read at Forager `pre-main` 959cb67b3 and, for the matching Android change (rows show distance and time; rename),
`records-track-rows-rename` 0d9eeff5f (built on `pre-main` 5ab4ed49f; not merged). An Android path below is under
`app/src/main/java/com/zynergylabs/forager/app/` unless it starts with `shared/`, which is under
`shared/src/commonMain/kotlin/com/zynergylabs/forager/app/`.

Marks: **[read]** opened at the commit named; **[inferred]** my reasoning; **[ruling]** an owner's ruling, cited;
**[general]** general knowledge, not checked today.

Nothing here is built yet. Section 9 lists the paths no ruling covers; the build waits on the planner's answers.

## 1. Android, line by line [read, `records-track-rows-rename` 0d9eeff5f]

The designer's section 1 (at 5ab4ed49f) stands; what the rename branch changed, and what it confirms:

| Element | Android | Where |
|---|---|---|
| Tracks list order | newest first | `ui/track/TrackRecordingLists.kt` |
| Empty list | "No recorded tracks yet. Tap the record button on the map to record one." | `ui/track/TrackExportPanel.kt:107` |
| Row | 40 dp drawing, title, second line, a Share button; at least 48 dp tall; a tap elsewhere opens the details sheet | `TrackExportPanel.kt:150`-`:211` |
| Title | the name, else the start time "Oct 7, 2026, 2:14 PM" (24-hour "14:14" on a 24-hour phone) | `TrackExportPanel.kt:228`; `ui/format/DisplayDates.kt:32`, patterns `MMM d, yyyy`, `h:mm a`, `HH:mm` |
| Second line | a recording track: **"recording"** alone; finished: "1.0 km · 2 h 10 min", the network-fix note after it if large, or the note alone if no point is left; imported: "Imported · <date> · " first | `ui/track/TrackRowFigures.kt:32`-`:46` |
| Distance, Time | one function for the row and the sheet's tiles: `formatDistanceMeters` ("850 m", "6.2 km"; "1200 ft", "3.9 mi") and `formatTimeSpan` ("Under 1 min", "48 min", "2 h", "2 h 10 min"); "No times in file" for an import without times | `TrackRowFigures.kt:17`; `domain/model/DistanceUnit.kt:72`; `domain/model/TimeSpanFormat.kt:13` |
| Share's VoiceOver label | "Share track recorded <start time>" | `TrackExportPanel.kt:208` |
| Delete | a swipe on a finished track's row (short: rests on Delete; full: deletes), one open at a time, an accessibility action "Delete"; never while recording | `TrackExportPanel.kt:221`; `ui/log/TwoStageSwipe.kt` |
| After a delete | the row leaves at once; "Track deleted" with Undo, Material's long time (10 s); the delete commits when the bar ends any other way; a failed commit brings the row back with "Couldn't delete track." above the list | `ui/log/PendingDeleteSnackbar.kt:78`-`:88`; `ui/track/TrackRecordingPendingDeletes.kt:160`-`:167` |
| Delete underneath | the track's path copied into any journal entry keeping it, the waypoints dropped on it detached, then the track and its points deleted | `domain/DeleteTrackUseCase.kt` (in `:app`; `KeptTrackPathRepository` in `:app` too) |
| Details sheet | title ("Imported" beside an import), a 96 dp drawing with start, end and waypoint dots, "Waypoints on this track", five tiles (Distance, Time, Climb, Descent, Moving speed), the height profile, Started, Ended ("Still recording"), the note, a closed "Details" fold (Points; With height "45 of 120 points"), then **Rename**, Share, Delete (no Delete while recording; Rename also while recording) | `ui/log/RecordDetailsContent.kt:400`-`:500` (rename branch numbering); `ui/log/RecordDetailsFormat.kt` |
| Rename | "Rename track", one field holding the current name, all selected, showing the start time until something is typed; "Cancel", "Save"; Save always offered; an empty or blank name saves as no name (the start time again); trimmed; no length limit; a failed write: "Couldn't rename track." above the list | `ui/track/TrackRenameDialog.kt`; `domain/RenameTrackUseCase.kt`; `ui/track/TrackRecordingRenames.kt` |
| Rename underneath | `TrackRepository.rename(trackId, name?)` and `TrackDao.updateName`, **in `shared/`**, on the rename branch only | `shared/domain/TrackRepository.kt`, `shared/data/local/TrackDao.kt` (diff against 5ab4ed49f) |
| Share | one function for the row and the sheet: full record read (its failure logged, not fatal); heights converted to sea level for `<trkpt>`/`<wpt>` (`gpxHeightsAboveSeaLevel`); the file written; if the full record failed, the toast "Couldn't add the full GPS record. This file has the track only. Share again to retry." **before** the chooser | `TrackExportPanel.kt:247`-`:278`, `:286` |
| The file | `domain/GpxCodec.kt` `encode` (pure Kotlin but for `java.time.Instant`); name `forager-track-yyyy-MM-dd-HHmmss.gpx` from the start time in the phone's zone; written to the cache, older than an hour deleted | `domain/GpxCodec.kt:62`-`:189`; `export/TrackGpxExporter.kt` |
| A recording track | shareable (the walk so far); renameable; not deletable | as above |

## 2. The iPhone form, under the rulings

| Element | On iPhone | Ruling or reason |
|---|---|---|
| Journal page | The frame's page title "Journal"; under it a two-part control **Tracks / Offline maps**, Tracks first, then the chosen list. Which form the two parts take is Q-J1 below | -338 Q1 "Tracks + offline maps" |
| Offline maps part | Its empty state only, in words still owed (Q-J1); nothing pretends a download exists | the dispatch: "show the section's empty state only, honestly" |
| Row | Android's: 40 pt drawing, title, second line, a Share button with Apple's share symbol; a tap elsewhere opens the sheet; at least 48 pt tall (above Apple's 44) | -338 Q2, Q3 |
| Second line | "6.2 km · 2 h 10 min" in the units set (Q-J5); a recording track "recording" alone | -338 Q2; Forager -2309 "Just 'recording'" |
| Long press on a row | A menu with **"Share"**, **"Rename"**, **"Delete"** (no Delete on a recording track); the same three as VoiceOver custom actions on the row | -338 Q3 "Both"; -339 |
| Delete | A swipe left on a finished track's row reveals a red "Delete"; a full swipe deletes; one row open at a time; "Track deleted" with "Undo" in the message bar for its long time (10 s), no confirm; commits when the bar ends any other way (needs a frame seam, Q-J3) | -245; -338 Q4 |
| Details sheet | The frame's sheet at `FrameSheetHeights.HALF_AND_FULL`, opening at half; Android's content in Android's order, with the small map in place of the 96 dp drawing (section 4); Rename, Share, Delete at the foot | -338 Q5, Q6, Q7 |
| Rename | Apple's alert with one text field (`UIAlertController`, iPhone's own rename prompt): title "Rename track", the field holding the current name, its placeholder the start time as the title shows it, "Cancel" and "Save"; trimming and blank-to-no-name as Android's use case; a failed write "Couldn't rename track." above the list | -339; Forager -2309 "All tracks"; -245 "Android's, iPhone rules" |
| Share | The frame's `MapScreenState.share` (`UIActivityViewController`); the file written first; Share shows a small spinner in its place while the file is written | -338 Q8 "the share sheet only" |
| Partial file | "Couldn't add the full GPS record. This file has the track only. Share again to retry." in the message bar, then the share sheet over it | -338 Q9 "Bar before (as Android)" |
| File not written | "Couldn't create the GPX file to share. Check that your iPhone has free space, then try again." in the message bar, until dismissed | -339 |
| Share sheet failed to open | `FrameShareResult.FAILED` (no view controller, or the file vanished): no approved words (Q-J7) | none |
| Temporary file | `NSTemporaryDirectory()/tracks/<Android's name>`, removed when the share sheet reports it is done (any result), and the folder emptied at the Journal's first load for any left behind | designer 3.5; Android's hour exists only because its chooser reports nothing |
| State kept | Which part (Tracks / Offline maps) and the open sheet survive changing tab and back, within the process | Forager `CLAUDE.md`, UX defaults; field rule 5 |
| Landscape | Waits for the landscape L's page work, as the frame's other pages | -335 |

Prior art, checked and followed (the designer's section 2, not repeated): the share sheet for a file; swipe left to Delete with
no confirm for an undoable delete (Mail, Messages, Voice Memos; Apple: "Avoid displaying alerts for common, undoable actions");
rename through an alert with a text field (Apple's own: Notes' folder rename, Files' "Rename" in its context menu edits in
place [general]). **One departure, recorded here:** iPhone's long-press convention is the system context menu (the row lifts,
the menu under it). Compose Multiplatform draws its own views; a `UIContextMenuInteraction` cannot be attached to one row of a
Compose list [inferred from how Compose on iOS draws into one view]. The menu will be drawn by the Journal: the row
highlighted, a menu of the three items beside it at the map chrome's look, closed by a tap outside. No lifted preview.

## 3. The GPX file, byte for byte

**What makes Android's file what it is** [read, `GpxCodec.kt`, `TrackGpxExporter.kt`, `GpxSeaLevel.kt`]:
- string building: `lat`/`lon`/`ele` written with Kotlin's `Double.toString()`; `accuracyMeters`, the two speeds with
  `Float.toString()`; times with `java.time.Instant.toString()` (ISO, seconds always, milliseconds only when not zero);
- `escapeXml` on names, notes, ids and the rule list;
- `exclusionRules` = `NETWORK_FIX_EXCLUSION_RULES` (`shared/domain/NetworkProviderFix.kt`), already in `:shared`;
- heights: `gpxHeightsAboveSeaLevel(track, waypoints, converter)` before encoding; with no converter every `<ele>` in `<trkpt>`
  and `<wpt>` is left out, the raw height kept in `forager:point ele=`;
- the file name from the start time in the phone's zone.

**What differs on iPhone, and what is not known:**
1. **Number to text.** Android's file on a phone is written by ART's `Double.toString`/`Float.toString`; a JVM test of the same
   code uses the JDK's; Kotlin/Native has its own implementation. Whether all three print every value the same is **not known**
   [unverified]; the shortest-representation rules changed in JDK 19, and ART's libcore is its own. A latitude printed
   "45.123450000000005" on one and "45.12345" on the other is a different file.
   **Measured since (2026-12-07, a local program, not committed):** Kotlin/Native 2.4.21 (linux x86-64; its number printing is
   the runtime's own, assumed the same on iOS [inferred]) against OpenJDK 21.0.13, the same bit patterns: 300,014 `Double`s
   (latitudes, heights, edge values) printed identically; of 250,007 `Float`s (0 to 100, and hundredths to 50), **13 differ**,
   each a last-digit tie: JDK "56.976562", Kotlin/Native "56.976563" (also 47.132812/3, 40.070312/3 and ten more). So an
   accuracy or a speed can make the two files differ by one digit, whichever way the writer is shared. ART was not measured.
2. **`java.time.Instant`** does not exist on Kotlin/Native; its format must be reproduced exactly (UTC, `Z`, seconds always,
   `.SSS` only when milliseconds are not zero).
3. **Sea level.** iOS has no `SeaLevelConverter` (searched `app/src` here and `app-ellipsoid-height`: only a test double). With
   `NoSeaLevelConverter` the file is exactly Android's file from a phone that cannot convert (below Android 14): no `<ele>` in
   `<trkpt>` or `<wpt>`, raw heights in the full record. Honest, and byte-equal to that Android case, but an Android 14+ phone
   writes `<ele>`; see Q-J2(c).

**The two ways the dispatch names, priced:**
- **(a) A shared writer.** `GpxCodec.encode`, `GpxDocument`, `gpxHeightsAboveSeaLevel` and the file-name rule move into Forager's
  `:shared` (a Forager piece, `java.time.Instant` replaced by a common formatter that prints what `Instant.toString` prints),
  and iOS pins it. One writer: a later change to Android's file reaches iOS at the next pin, never silently diverges.
  Equal *code* does not prove equal *bytes* (point 1), so this still needs the golden vectors below.
- **(b) A port with a golden-file test.** The encoder copied into this repository's `:app`; Forager commits a synthetic track and
  the file Android's encoder writes for it (as the Android-made database is, a fixture fetched at a pin and hash-checked); the
  simulator encodes the same track and compares bytes. Two copies: Android's next change to its file is caught only if the
  fixture is regenerated.

**The golden vectors, in either way:** a synthetic track chosen to stress point 1 (latitudes and longitudes with long and short
expansions, negative and near-zero values, heights with and without fractions, `Float` accuracies like 3.9 and 0.1, speeds,
`null`s, a kept and a set-aside point, a millisecond and a whole-second time, a name and note needing every escape, a waypoint
with a designation), its expected file written **on an Android emulator** (ART, as the database fixture was, Forager -2268)
and on the JVM, both committed; the simulator compares its bytes to the emulator's file. If the emulator's and the JVM's files
differ, that is itself a finding for Forager.

**My recommendation: (a), with the emulator-written golden file**, because the dispatch asks for "Android's exact GPX file" and
only one writer stays exact. It is a Forager piece, and so a stop (Q-J2).

## 4. The small map in the sheet, with no tiles yet

- The owner chose "Small map in the sheet" (-338 Q6), shown to them as "a small map at the top of the sheet in place of the
  drawing", with the designer's note that without tiles it "can show a line on nothing" (proposal section 3.6).
- Today the frame's own map draws A2's local style: one background layer, no tiles (`frame/FrameMap.kt`, `A2_LOCAL_STYLE_JSON`)
  [read]. Step 3 brings tiles to both.
- **The plan:** a second MapLibre map in the sheet, 160 pt tall, at the top under the title, using the frame's base style (so it
  shows what the Maps tab shows for that place: today the background only), the track's kept points as a line in the track
  colour with start and end dots, the camera fitted to the track's bounds with a margin. **Not interactive** (no pan or zoom),
  so the sheet's drag and scroll keep their meaning [prior art: the workout map in Apple's Fitness app is a small framed map,
  a tap opening a larger one; general]. Fewer than two kept points: no map, as Android draws no drawing.
- **Honesty with no tiles:** the line on a blank background says nothing false, but a person may read the blank as broken. A
  line of words under it ("No map downloaded here" or similar) would need words; none are drafted. Q-J4.
- **Cost:** a second GL view while the sheet is open; none while it is closed (field rule 7) [inferred; measured only by the
  simulator's frame time, not a phone's battery].

## 5. The repositories, and who opens the database

The database is opened once, by J's `RecordScreenProcess` (`app-record-screen`, `record/RecordScreenProcess.kt`:
`ForagerRepositories.open()`) [read]; that branch is not merged. The Journal needs the same `TrackRepository` and
`WaypointRepository`: two Room instances on one file in one process is the thing not to do [general]. Nothing in `app` or
`app-frame-part2` hands the repositories to anyone else. This is a seam between J's files and mine (Q-J6).

The abandoned-track sweep (W5) runs in J's controller at its `start()`. Until it has run, a track left open by a killed process
reads "recording". The Journal's first read must follow the sweep (Q-J6).

## 6. The set-aside note on iPhone (N5)

It **can occur**. The shared iOS rule keeps a coarse fix's milliseconds (accuracy over 20 m, `FixProvider.CORE_LOCATION_COARSE`,
`shared/domain/CoreLocationFix.kt:38`) so that the stored-point rule leaves it out, as Android's network fixes are; a recording
under heavy cover, or with Precise Location off, can store mostly such points. The row and the sheet would then read Android's
words, "N more not shown (network fixes)" or "No usable points — all N fixes were from the network provider"
(`shared/domain/NetworkProviderFix.kt`, `networkFixExclusionNote`), which name an Android provider an iPhone does not have. -339
left N5 open "only if it can occur on iPhone". Q-J8.

## 7. Files and tests (after the answers)

All under `app/src/commonMain/.../journal/` (Compose, testable) and `app/src/iosMain/.../journal/` (files, the rename prompt, the
process wiring), each file under 400 lines (Forager's modular-code rule):

- `JournalPage.kt` (the two parts and the state kept), `TrackList.kt`, `TrackRow.kt`, `TrackRowSwipe.kt`, `TrackRowMenu.kt`,
  `TrackDetailsSheet.kt`, `TrackDetailsTiles.kt`, `TrackHeightProfile.kt`, `TrackSheetMap.kt`, `TrackThumbnail.kt`;
- `TrackTexts.kt` (Android's words and formats: `trackTitle`, `trackSubtitle`, `formatDistanceMeters`, `formatTimeSpan`,
  `formatSpeed`, `formatWholeLength`, the date pattern by the phone's 12/24-hour setting), `JournalState.kt` (list, pending
  delete, rename, errors; plain Kotlin), `TrackShare.kt` (read, convert, write, message, share, remove);
- iOS: `IosTrackFiles.kt` (the temporary folder), `IosRenamePrompt.kt` (`UIAlertController`), `JournalProcess.kt` (the slot
  filled, the repositories from Q-J6).

**Tests, red first** (predicted red at T for want of the names, and in UI for want of `journal.*` tags):
- Kotlin on the simulator: the row's second line for each case Android's `TrackExportSubtitleTest` pins (recording, finished in
  km and miles, the note, imported), expected strings copied from Android's test; the title's 12- and 24-hour forms; the tiles
  as Android's `trackSheetTiles` cases; rename's trim and blank-to-null; pending delete (hidden at once, Undo restores,
  bar-ended commits, failed commit restores with the line); share (partial file posts the bar line before `shareFile`, a write
  failure posts the approved line and calls no share, the file is removed after every result); the file name in a fixed zone;
  the GPX bytes against the golden file (section 3).
- UI (Swift, synthetic tracks seeded through a test-mode argument, coordinates near 0,0): the empty state; rows newest first
  with their lines; a tap opens the sheet at half, dragged to full; swipe reveals Delete, full swipe deletes, Undo restores,
  the bar's end commits (row gone after relaunch); the long-press menu's three items, Share opening the system share sheet,
  cancelled; Rename's alert, typed name saved and shown, a blank one showing the start time; a recording row has no Delete in
  the menu or swipe; the state kept across a tab change.
- A planted control: the pending delete committing at once (no Undo), predicted red at the Undo tests only.
- Screenshots light and dark: the list, the sheet at half and full, the menu, the rename alert, the empty Offline maps part.
- CI green on app, shared and brouter.

## 8. What a simulator cannot show

The share sheet's targets on a real iPhone (AirDrop, Messages to another phone, Files in iCloud) and how they show the file's
name and heights; a thumb on the swipe (found, and not set off by a vertical scroll); the long press's timing under a finger;
export time of a long walk on a phone (whether the spinner is ever seen); real coarse fixes under cover (section 6's note in
practice); a real recording killed by iOS (W5's track ended before the list shows it); the mini-map's GPU cost on a phone.

## 9. Paths no ruling covers (asked of the planner before any code)

- **Q-J1. The two parts of the Journal page.** Form: (a) Apple's segmented control "Tracks | Offline maps" under the title
  (Recommended: iPhone's two-way switch; Android's chips are a filter row for five kinds), or (b) Android's chips, two of them,
  or (c) one list with two headed sections ("Tracks · 4", "Offline maps"), as Android's All. And the Offline maps part's empty
  words: Android has none (its panel is the download screen, `ui/availability/AvailabilityOfflineMapsUi.kt`); new words owed.
- **Q-J2. The GPX file (section 3).** (a) a shared writer moved by a Forager piece, the pin moved, with an emulator-written golden
  file (Recommended); or (b) a port here with the golden file only. And (c): until iOS has a sea-level converter, the file has no
  `<ele>` (Android's "Leave heights out"): accepted for the first release, or a converter wanted first.
- **Q-J3. The Undo bar's end (frame seam).** `FrameMessages` says when its action runs but not when a message ends any other
  way (timed out, dismissed, replaced). Android commits the pending delete then. A Journal-side timer would run on while the bar
  waits under a sheet (the frame's S5 pause) and commit while "Undo" is still to be shown. The frame needs `FrameMessage` to
  carry an `onEnded` (called once, for any end but the action). Through the frame's coder.
- **Q-J4. The small map with no tiles (section 4).** The plan above as is (the frame's base style, the line, not interactive),
  or with a line of words under it while no tiles exist (words owed), or Android's drawing in its place until step 3.
- **Q-J5. "In the units set."** iOS has no units setting (searched `app/src`; nothing on the frame, night mode or J's branches).
  Until Tools > Settings has one: (a) metric; or (b) the iPhone's region (`Locale.measurementSystem`). Android's default unit was not
  found in a search today [unverified].
- **Q-J6. One database for J and the Journal (section 5).** A process-wide holder of `ForagerRepositories` (opened once, in
  `data/`), J's `RecordScreenProcess` changed to use it, and a "swept" signal the Journal waits for before its first read. J's
  file changes, so through J's coder or the planner's order.
- **Q-J7. The share sheet that could not open** (`FrameShareResult.FAILED`): no approved words. A new line, or the file line?
  The file line would be untrue (the file was made).
- **Q-J8. N5 (section 6):** iPhone words for the set-aside note.
- **Q-J9. Rename needs `TrackRepository.rename` in `:shared`.** It is on Forager `records-track-rows-rename` (unmerged, built on
  5ab4ed49f, without MGRS's 959cb67b3). Pin that unmerged commit now (as H pinned 28db252c5 before its merge, -290), or wait for
  its merge into `pre-main`. MGRS on iOS (`app-mgrs`) moves the pin too; the two pins must meet.
- **Q-J10. Delete underneath.** Android's `DeleteTrackUseCase` and `KeptTrackPathRepository` are in `:app`. The iPhone has no
  journal entries in the first release, so the copy step has nothing to copy; but backup "both ways" (-245) makes a restored
  database with entries possible later. (a) Port the detach-then-delete here now and leave the copy to when entries come; or
  (b) a Forager piece moving the use case and its repository into `:shared` first.

## 10. After the answers (RECORD -348): what is built now, what waits, the tests and the plant

**The answers applied.** The segmented control "Tracks | Offline maps"; the Offline maps part's empty line "No offline maps
yet. Download an area from the map to use it without signal."; the small map anyway, on the frame's base style; units by the
iPhone's region ("Metric" kilometres, "U.S." and "U.K." miles, the two systems Android has); "Couldn't open sharing. Try
again." for a share sheet that could not open; the coarse-fix note "N more not shown (coarse fixes)" and "No usable points —
all N fixes were too coarse to keep."; `FrameMessage.onEnded` (frame f19d174, merged here) ends a pending delete; one
process-wide holder for the database and the sweep (`data/ForagerDatabaseHolder.kt`), which J moves onto.

**Built now** (`app/src/commonMain/.../journal/`, `app/src/iosMain/.../journal/`, the holder): the page and its two parts;
the rows (drawing, title, second line, Share where offered); the swipe with Delete and the Undo bar; the long-press menu; the
sheet at two heights with the small map, the tiles, the profile, the fields, the fold; the rename prompt; the share's order and
the file's removal; the holder. `MainViewController()` fills the Journal slot after the frame is made (one call).

**Waiting on Forager's pins, behind `JournalActions`:** delete (Forager -2314 moves delete-track into `:shared`), rename
(`TrackRepository.rename`, Forager's rows/rename branch), the GPX writer (Forager -2314). Until each lands, the app offers that
action nowhere: no Share button, no menu, no swipe (field rule: an action that cannot work is not shown). Test mode
(`journal-test`) gives each a stand-in so the screens and their order are tested now: delete by the repository's `delete`
alone, rename by one SQL update, a file of test text.

**Two things the code does that no ruling names, recorded:** until a read of the list has succeeded nothing is listed, and no
empty line shows (Android starts from an empty list and would show "No recorded tracks yet." over a failed read; a failed read
is logged here, as Android logs it); "Waypoints on this track" is not drawn (the iPhone's recording drops none).

**Tests, red first.** T commits the Kotlin tests (`JournalTextsTest`, `JournalStateTest`, `TrackDrawingTest`,
`ForagerDatabaseHolderTest`), the UI tests (`JournalUITests`, eleven, one of them the dark pass's) and their gate lines in
`app.yml`, with no Journal code. Predicted red at T: app-framework's simulator tests fail to compile (unresolved `journal`
names and `ForagerDatabaseHolder`); app-ui's Journal tests fail, finding no `journal.probe`; every other gate as before.

**The plant** (`app-journal-plant`, from C): the pending delete written at once, the bar's Undo doing nothing. Predicted red:
`JournalStateTest.aDeleteHidesTheRowAndPostsTrackDeletedWithUndoForTheLongTime`, `undoBringsTheRowBackAndWritesNothing`,
`aSecondDeleteEndsTheFirstsBarWhichWritesTheFirst`, and the UI test `testASwipeRevealsDeleteAndUndoBringsTheRowBack`;
nothing else (`theBarsEndWritesTheDelete`, `aFailedWriteBringsTheRowBackWithTheLine` and the full-swipe UI test stay green:
a delete written early still ends written, and a failure still restores the row).

**Local evidence before CI** (not a gate): `:app:compileKotlinIosSimulatorArm64`, `:app:compileKotlinIosArm64` and
`:app:compileTestKotlinIosSimulatorArm64` compile on Linux (Kotlin/Native's cross-compilation of klibs; the test task's
MapLibre strip step skipped there, since Linux's `ranlib` cannot write the Apple archive). `oneDecimal` matched Java's
`String.format(Locale.US, "%.1f", x)` on 400,015 values, ties included, Kotlin/Native on Linux against OpenJDK 21.

## 11. The pins at Forager 8790d51 (RECORD -348; Forager -2317): the shared writer and delete, before the code

**What moves in each pin** (Forager pre-main 8790d51581, the merge of `shared-gpx-delete`, PR #534, which holds MGRS's
959cb67b3):
- `forager.pin`: `shared/` tree e0cb1086 to 925c866b: MGRS's three files and the GPX writer's and delete's eleven
  (`GpxEncoder`, `JavaNumberText`, `IsoInstantText`, `ExactNatural`, `GpxExportFileName`, `GpxSeaLevel`, `GpxDocument`,
  `DeleteTrackUseCase`, `KeptTrackPathRepository`, `RoomKeptTrackPathRepository`, `TrackPathCodec`); nothing removed.
- `forager-schemas.pin`, `forager-fixture.pin`, `forager-replay.pin`: the commit only; their trees are unchanged at 8790d51
  (c16a3d47, a12bf027, 412378c1; read with `git rev-parse` at both commits).
- New, `forager-gpx.pin`: Forager's `app/src/test/resources/fixtures/gpx-golden` (tree 20199cd3, twelve files; the tree id
  names every file's blob, and `gpx-golden-documents.tsv`'s SHA-256 is checked as well), fetched and refused as the other
  fixture pins are, with the same two controls in `shared.yml`.

**The gates.** `GpxGoldenComparisonTest` in `shared/src/commonTest`, run on the JVM and the iOS simulator: every number
vector (29,800) through `JavaNumberText`, every time vector (1,516) through `IsoInstantText`, every file-name vector (1,256)
through `gpxExportFileName`, and the seven whole documents through `GpxEncoder.encode`, byte for byte against Android's
files; counts fixed, every differing row printed. Measured before CI: JVM, all equal (local `:shared:jvmTest`); Kotlin/Native
on Linux, numbers, times and names all equal (the shared printer's files compiled alone; documents not run there). The
simulator is CI's. If any byte differs there the build stops and the rows go to the planner.

**The wiring.** `IosGpxFileWriter`: the track as listed, its dropped waypoints, its full record (a failed read logged and the
file marked partial), heights through `gpxHeightsAboveSeaLevel` with `NoSeaLevelConverter` ("No heights for now"), the rules,
`GpxEncoder.encode`, UTF-8, the name `gpxExportFileName` gives in the phone's zone. Delete: the shared `DeleteTrackUseCase`
with `RoomKeptTrackPathRepository`. Both are now offered in the app (Share on rows, the menu and the sheet; the swipe and
Delete); rename still waits for Forager's rows/rename merge.

**Tests, red first.** T: the pins, the golden comparison, `IosTrackActionsTest` (the file is the shared writer's text with
no `<ele>` under Android's name in a given zone; a failed full record makes a partial file; delete detaches and removes).
Predicted at T: app-framework red, the simulator tests not compiling (no `IosGpxFileWriter`, no `sharedTrackDelete`); the
golden comparison green on the JVM and, if the printer is exact on Kotlin/Native, on the simulator. **Plant** (on
`app-journal-plant`): the writer skips `gpxHeightsAboveSeaLevel`, so raw heights reach `<ele>`; predicted red at
`IosTrackActionsTest.theFileIsTheSharedWritersTextWithNoHeightsUnderAndroidsName` only.

## 12. The independent review's fixes (S4 to S7, S9 to S11, S13), S3's facts, and the words on screen

**Fixed, test first** (T-a 5c36d90, T-b 5c13fc0, C 96301f1; not yet run in CI):
- S4: the GPX file is made and written in `writeContext` (`Dispatchers.Default`); the share sheet stays on the main scope.
- S5: a pending delete hides its row only while its own "Track deleted" bar is the one shown; a delete asked behind another
  bar waits with its row in place; a second delete ends only a pending delete whose bar is shown.
- S6: Android writes its pending delete in `TrackRecordingPendingDeletes.commitOnCleared`, called from the ViewModel's
  `onCleared` (its screen gone for good), on `pendingDeleteCommitScope` since `viewModelScope` is cancelled then; it does
  nothing on backgrounding, and a process killed in the background loses the pending delete (the track stays saved). The
  iPhone has no "screen cleared" short of termination, which comes without notice after backgrounding, so the Journal writes
  its pending deletes on `UIApplicationDidEnterBackground`, inside a background task. Not on resign-active: a banner,
  Control Centre or a call resigns the app while it stays on screen, with Undo in reach.
- S7: app-ui 60 minutes, its light step 30.
- S9: a generation number drops a read that began before a later read or write.
- S10: class C (`NSFileProtectionCompleteUntilFirstUserAuthentication`, the database folder's) on the tracks folder and on
  each file, set explicitly and by the write's own option; a file whose class cannot be set is removed and not shared.
- S11: with `--binary`, a GPX namespace allowance not seen in the binaries fails the tripwire; a control checks it.
- S13: the two-part control's height follows its words; the sheet's tiles go two to a row at font scale 1.3 and above; the
  row's VoiceOver (one element, title and second line; custom actions Share, Rename, Delete, none Delete while recording)
  checked by semantics on the simulator and the label by a UI test; a UI test at the largest accessibility text size.

**S3, held for the owner: what Android's file carries** [read, Forager 8790d51 `shared/.../GpxSeaLevel.kt`, `GpxEncoder.kt`;
`TrackExportPanel.exportAndShareTrack` at pre-main]:
- `<trkpt><ele>` and `<wpt><ele>`: the stored height converted to above sea level (`gpxHeightsAboveSeaLevel` with
  `AndroidSeaLevelConverter`); on a phone that cannot convert (below Android 14, or the model fails to load) no `<ele>` at all;
  an imported track's heights as its file gave them.
- `forager:point ele="…"` in the full record: always the stored raw height, above the WGS 84 ellipsoid on Android, unconverted
  (the owner, Forager -1793: "Keep it raw (Recommended)"; `GpxSeaLevel.kt`'s KDoc).
- The iPhone's file today: no `<ele>` (RECORD -348, "No heights for now"), and `forager:point ele` the stored height. Until the
  ellipsoid fix (`app-ellipsoid-height`, -345) is in `app`, the iPhone stores `CLLocation.altitude`, above mean sea level, so
  that attribute holds a sea-level height where Android's holds an ellipsoid one (read: `CoreLocationReading.kt:88` here).

**The owner's rulings on the review, 2026-12-08** (local commits after 6f6c6f4):
- S6: **"As Android: keep it pending"**. The write on going to the background (`JournalLeaveWatch`, `commitPendingDeletes`) is
  removed. A pending delete stays pending through resigning active and the background, its Undo bar still there on return;
  if iOS ends the app meanwhile the delete is lost and the track stays saved, as on Android. `JournalLifecycleTest` posts
  the system's notifications and checks nothing is written and Undo still works on return.
- S3: **"Same as Android, height fix first (Recommended)"**. The file stays as built: no `<ele>` in `<trkpt>` or `<wpt>`,
  the stored height in `forager:point ele`; `app-ellipsoid-height` merges before the Journal, so that attribute holds the
  ellipsoid height, as Android's does. No code change here.

## 13. The share guard's check, after app 49213380874 (F3, RECORD -374; the owner's choice, RECORD -385)

- **Observed (app 49204440183, `app` a3eec59, no guard):** the seam was called (the file written, the bar read) and no share sheet ever came up; the seam never answered, so the file stayed and the one-share flag stayed set.
- **Observed (app 49213380874, cdfac08d, the guard checking at once):** right after `presentViewController` returned, the presenter (the SwiftUI hosting root; depth 0, in the key window, not being presented or dismissed) was presenting nothing; the sheet's completion ran later (`sheetUp=1` at the first read, 5.8 s after the tap). The guard had already answered FAILED: the file was removed under a working sheet, "Couldn't open sharing. Try again." was posted, and the sheet's own answer was dropped. Both share UI tests red as "sheet up, no cancel".
- **The owner, 2026-12-13, verbatim:** "Wait 10 s, then check (Recommended)" (rejected: "As Android: no check"). Android has no such check (Forager `TrackExportPanel.kt:282`, `TrackGpxExporter.kt:74-79`).
- **Built:** one check on the main queue `SHARE_SHEET_CHECK_MILLIS` (10 000 ms) after the seam returns; FAILED only when no answer has come and no sheet is up by then; an answer before the check passes through; after FAILED a late answer is dropped. A seam that throws is FAILED at once. The UI tests wait 15 s for the sheet, past the check.
- **The independent review of ea341ce (2026-12-14, `notes/ios-reviews/2026-12-14-journal-share-alerts.md`):** nothing blocking; S1 a presentation later than the check still lost its file and answer; S2 only a `UIActivityViewController` counted as up; N2 after a false FAILED a second Share could overwrite the first sheet's file (-369's note); N3 the app's wiring of the guard untested.
- **The owner, 2026-12-14, verbatim:** "Keep it, as Android (Recommended)" (rejected: "Remove at once, as now"). After the check's FAILED the file is kept; the sheet's late answer removes it as an ordinary answer would (and is not passed on); otherwise the hourly sweep before the next write does, as Android's `deleteStaleExports` (`TrackGpxExporter.kt:73-93`), or the launch's sweep. The message and Share working again are unchanged.
- **Built after it:** each share is written in a folder of its own under `tracks/`, keeping Android's file name (`gpxExportFileName`; Android writes one name per track and overwrites, `TrackGpxExporter.fileNameFor`), so a second Share never overwrites a kept file; the remover takes the share's folder with its file. The check's rule (S2): the presenter is taken just before the seam (the top of the key window's presented chain, as `presentFromTop` takes it), and a sheet is up at the check when that presenter presents any view controller, of any class; the key window is not read again at the check (N1). `productJournalState` is installJournal's product branch, and `JournalShareWiringTest` fails if the guard or its remover leaves it (N3).
- **For the phone check (an observation, not a fault):** on the iOS 26.2 simulator (app 50311004398), a UI-test tap on the share sheet's dismiss region (`PopoverDismissRegion`, label "dismiss popup") closed the sheet and also reached the app's view beneath: touch #3 at (5, 437), with `_UIPassthroughScrollGestureRecognizer` among its recognisers, opened the long walk's track sheet. Whether a real finger above the share sheet on an iPhone does the same is not known. What Android's chooser does with a tap outside it was not found in Android's code or docs read here: unknown. The share UI tests now close the sheet by a tap on the page's title, a point the app ignores.
