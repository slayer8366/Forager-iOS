# Step 5 on iOS: Settings and credits under Tools

A proposal from Yarrow Legend, the iOS designer, 2026-12-26. It answers the planner's dispatch for step 5 of the order
ruled in RECORD -244 ("settings and credits"), under -408: the first release is "a finished port", **"Everything except
the camera"**. So this step ports all of Android's Settings and its credits pages, less what exists only for the camera.
It is a proposal. Nothing here is decided, and nothing here is code. The owner rules on every choice a person would see.

## How to read this

**Bases.** Forager `pre-main` at `88cea1aa5`. Forager-iOS `app` at `9873677`; the record on `records-after-236` at
`dae62c95`. An Android path below is under `app/src/main/java/com/zynergylabs/forager/app/` at `88cea1aa5` unless it
starts with `app/src/main/assets/`, `app/src/main/AndroidManifest.xml`, `map-style/` or `shared/` (then it is from the
repository root, `shared/` meaning `shared/src/commonMain/kotlin/com/zynergylabs/forager/app/`). An iPhone path is under
`app/src/` at `9873677` unless it starts with `tools/`, `iosApp/` or `gradle/`.

**Marks.**
- **[read]** I opened the file at that line today.
- **[inferred]** my reasoning from what I read; not seen running.
- **[general]** from general knowledge of iPhones, not checked against a source today. Treat as unverified.

**What I did not do.** I ran nothing, on a phone or a simulator, and saw no render of either app. I fetched no web page.

**The rulings this proposal stands on, quoted, not re-asked.**
- The first release: "First release will be a finished port, so let's keep on with the features"; **"Everything except
  the camera"**; "What stands: the camera out (-153); -244's order for what it named (settings and credits next ...);
  every other ruling" (-408).
- Going back: "iPhone habits (Recommended)"; the look: "Forager look, iPhone behaviour (Recommended)"; sheets and
  dialogs: "Android's, iPhone rules (Recommended)"; the font: "Noto Sans on both (Recommended)"; toasts: "App's message
  bar (Recommended)"; Tools a real tab page, the bar showing Maps, Journal and Tools (-245).
- The iPhone follows Android by default (-363).
- Night Mode: **"Tools > Settings (Recommended)"** (rejected: "iOS Settings app", "Both"); **"Android's words,
  checkmarks (Recommended)"**; Night Maps: **"With the real tiles (Recommended)"** (rejected: "Show it now", "Fold into
  Night Mode") (-336).
- Units: **"Follow the iPhone's region (Recommended)"** (rejected: "Metric") (-348).
- The quick settings: "iPhone controls (Recommended)"; Q12 **"Leave it out (Recommended)"**: no battery saver on iPhone
  (-321).
- The map's "i": **"As Android, links too (Recommended)"**; the tripwire allows exactly the two link strings; "a third
  link fails" (-399).
- Backup across the apps: "Yes, both ways": "the backup format, the track byte layout and all 21 migrations become a
  contract between the two apps" (-245). The database excluded from iCloud backup as a privacy feature (-288, -289).
- NGA's credits are owed "with step 5" (-361).

Where a question in section 6 touches one of these, its first option is the ruling, and no option that departs from it
is marked Recommended.

## 1. What Android has [read]

### 1.1 Where Settings is reached from

- **Tools is the bottom bar's fifth destination** (`ui/availability/AvailabilityNavigationUi.kt:111` to `:117`: "List",
  "Seasonal", "Maps", "Journal", "Tools"). It opens a drawer over the map, not a page
  (`ui/availability/AvailabilitySettingsUi.kt:186` to `:210`).
- **The drawer holds, top to bottom** (`AvailabilitySettingsUi.kt:286` to `:301`): an unlabelled close bar
  (`DrawerHeader`, `:120` to `:128`, VoiceOver "Close search options"); "Trip Planner" and "Map Layers", two folds
  (`SearchControls`, `ui/availability/SearchControls.kt:71`; `ui/availability/MapLayersToolsSection.kt`, "Map Layers");
  then two fixed rows at the foot: **"Offline Maps"** with the map icon (`:166` to `:181`, the word at `:179`) and
  **"Settings"** with the gear icon (`:141` to `:155`, the word at `:153`).
- **"Offline Maps" leaves the drawer:** the drawer closes and Journal > Records opens on the Offline maps chip; Back
  reopens Tools, then returns to where the person was (`:157` to `:164`).
- **"Settings" drills in inside the drawer:** Settings pushes in from the drawer's left edge while the Tools list slides
  out to the right; Back reverses it (`:256` to `:269`, RECORD -682 on Android).
- **Two other ways in:** a backup notification's tap opens Settings (at the Backup section,
  `ui/availability/AvailabilitySettingsPages.kt:84`; `AvailabilitySettingsPages.kt:185` to `:194` scrolls to it); the
  settings-reset message's "Settings" opens Settings at its top (`ui/availability/ScreenToolsDrawer.kt:92` to `:93`;
  `domain/SettingsResetNotice.kt:43`, "Some settings couldn't be read and were reset. Check Settings.", and `:46`,
  "Settings").

### 1.2 The Settings page, row by row

No page title (`AvailabilitySettingsPages.kt:41` to `:50`: "No header for the main Settings state"). One scrolling
column (`AvailabilitySettingsPages.kt:195` to `:215`), in this order:

| # | Section and row | Control | Stored key (DataStore file) | Default | Effect |
|---|---|---|---|---|---|
| 1 | **"Units"** (`ui/availability/AvailabilitySettingsRows.kt:115`): "Metric", "Imperial (US)" (`domain/model/UnitSystem.kt:27` to `:28`) | radio rows (`AvailabilitySettingsRows.kt:113` to `:124`) | `unit_system.selected`; legacy `distance_unit.selected` read once (`data/repository/DataStoreUnitSystemPreferenceRepository.kt:58` to `:59`; file `distance_unit_preferences`, `:57`) | Imperial (US) (`:38`, `:45`) | every distance, height, speed and rainfall a person reads; display only (`AvailabilitySettingsRows.kt:101` to `:111`) |
| — | divider | | | | |
| 2 | **"Night Mode"** (`AvailabilitySettingsRows.kt:41`): "Light", "Dark", "System Default" (`domain/model/AppThemeMode.kt:14` to `:16`) | radio rows (`:39` to `:46`) | `app_theme.mode`; legacy `app_theme.dark` (`data/repository/DataStoreAppThemePreferenceRepository.kt:58` to `:59`; file `app_theme_preferences`, `:57`) | System Default on a new install; the legacy choice where one is stored (`:45` to `:49`) | the app's light or dark look |
| 3 | **"Night Maps"** (`AvailabilitySettingsRows.kt:57`) | checkbox row | `night_mode.maps` (`data/repository/DataStoreMapPreferencesRepository.kt:218`; file `map_preferences`, `:213`) | off (`:82`) | the basemap's night styling only, independent of row 2 (`AvailabilitySettingsRows.kt:24` to `:37`, `:48` to `:54`); night styles in `ui/map/BasemapStyles.kt:165`, `:227`, `:357` and `ui/map/OfflineNightRecolourApply.kt` |
| — | divider | | | | |
| 4 | **"Map"** heading, then **"Crowded icons"**: "Zoom in, then fan", "List" (`ui/availability/MapSettingsSection.kt:23`, `:26`; `domain/CrowdedIconsPreferenceRepository.kt:10`, `:13`) | radio rows (`MapSettingsSection.kt:36` to `:47`) | `map.crowded_icons`, stored `zoom_then_fan` or `list` (`DataStoreMapPreferencesRepository.kt:221`) | Zoom in, then fan (`CrowdedIconsPreferenceRepository.kt:17`) | how a stack of map icons opens: zoom then fan, or the list at once (`MapSettingsSection.kt:29` to `:34`) |
| 5 | **"Waypoint names"** (`MapSettingsSection.kt:24`) | checkbox row (`:49`) | `map.waypoint_names` (`DataStoreMapPreferencesRepository.kt:222`) | on (`MapSettingsSection.kt:17` to `:20`; `ui/availability/AvailabilityUiState.kt:274`) | waypoint names on the map |
| — | divider | | | | |
| 6 | **"Backup"** (`ui/backup/BackupSection.kt:88`) | see 1.3 | file `backup_schedule_preferences` (`data/repository/DataStoreBackupSchedulePreferences.kt:103` to `:109`) | automatic off, Weekly (`domain/BackupSchedule.kt:19` to `:20`) | see 1.3 |
| — | divider | | | | |
| 7 | **"Sources & credits"** (`ui/credits/SourcesAndCreditsPages.kt:32`) | a row with "›" (`:122` to `:135`) | none | | pushes the Sources & credits page (1.4) |
| foot | **"Build N · <version name>"** (`AvailabilitySettingsUi.kt:86`) | text | none | | which build is running; the version name carries the commit (`:72` to `:81`) |

Back from Sources returns to Settings scrolled where it was left (`AvailabilitySettingsPages.kt:86` to `:88`).

**Not in Settings any more, and where each went** (`AvailabilitySettingsPages.kt:137` to `:158`): Sundown and the
Off-track reminder are in the map's ⋮ quick settings only (`ui/availability/MapQuickSettings.kt:79` to `:80`); Battery
saver is in the quick settings only (`MapQuickSettings.kt:91`, `:152` to `:153`); "Automatically Save Location to
Photos" and "Lock camera to portrait" went to the camera, and then the lock was removed and photo location is set from
the camera strip's Location chip alone (`:142` to `:147`). Offline Maps and Recorded Tracks went to Journal > Records
(`:156` to `:158`). The camera's two remaining stores are `camera.format` and `camera.grid_mode`
(`data/repository/DataStoreCameraFormatRepository.kt:38`, `data/repository/DataStoreCameraGridModeRepository.kt:35`).

**Settings are not in Forager's own backups** ("Settings (DataStore) are not in it", `data/backup/BackupArchive.kt:8`),
and Android's own system backup and device transfer are off for the whole app, a standing ruling
(`app/src/main/AndroidManifest.xml:79` to `:86`, `:148` to `:150`).

### 1.3 The Backup section

All in `ui/backup/BackupSection.kt`, the owner's copy (`:46` to `:53`):
- **"Back up now"** (`:90` to `:93`): the system's Save picker, a zip named by `backupFileName`.
- **"Automatic backup"** with a switch (`:95` to `:106`); **"How often"**: "Daily", "Weekly", "Monthly" (`:108` to
  `:130`, labels `:227` to `:232`).
- **"Backup folder"** (`:132`), the chosen folder's own name under it (`:133` to `:140`), **"Choose folder"** (`:141`).
- **"Restore from backup"** (`:143` to `:146`).
- Turning automatic on with a folder chosen asks for the notification permission once (`:77` to `:85`).
- Messages (`ui/backup/BackupViewModel.kt:32` to `:42`): "Backup saved.", "Couldn't save the backup.", "Automatic
  backup is off until you choose a folder.", "Restore complete.", "Couldn't restore that backup.", "Stop recording before
  restoring a backup.", "Backup saved, but 1 photo couldn't be found and was left out." / "Backup saved, but N photos
  couldn't be found and were left out."
- Prompts: "Restore this backup?" with its three lines and Replace, Merge, Cancel (`BackupSection.kt:200` to `:220`);
  "Replace the existing backup file?" (`BackupViewModel.kt:56`); "Couldn't finish the backup. The incomplete file was
  removed." (`:62`); the unreadable-photos prompt with "Try again", "Continue without file(s)", "Cancel"
  (`BackupSection.kt:162` to `:176`).
- A scheduled run's notices: "Scheduled backup didn't finish", "Scheduled backup saved. N photos couldn't be backed up."
  (`domain/ScheduledBackupNotice.kt:13`, `:18` to `:19`).
- The file: a zip, `manifest.json` first, then `forager.db`, then `photos/<name>` (`data/backup/BackupArchive.kt:4` to
  `:9`).

### 1.4 Sources & credits

`ui/credits/SourcesAndCreditsPages.kt:52` to `:82`, data in `ui/credits/DataSourceCredits.kt:34` to `:126`. A title,
"Sources & credits" (`:63`); four sections; each credit a full-width row, its link label at the end as "<label> ›"
(`:96` to `:101`), the whole row opening the link in the browser (`:85` to `:103`), VoiceOver action "Open <label>"
(`:91`). A source with no link is a plain row (`:105` to `:118`). A detail line, where there is one, sits under the row
in small grey text (`:74` to `:76`). Then a divider and the row "Open-source software" with "›" (`:79` to `:80`).

Every entry, exactly:

| Section | Credit text | Link label | URL | Detail line | DataSourceCredits.kt |
|---|---|---|---|---|---|
| Maps | "© OpenStreetMap contributors" | "licence" | `https://www.openstreetmap.org/copyright` | | `:39` |
| Maps | "Trail routes: © OpenStreetMap contributors" (`:129`) | "ODbL" | `https://opendatacommons.org/licenses/odbl/1-0/` | | `:43` |
| Maps | "Map data: © OpenStreetMap contributors, SRTM; map style: © OpenTopoMap (CC-BY-SA)" | "licence" | `https://opentopomap.org/about` | | `:46` to `:51` |
| Maps | "Protomaps (Forager Trail Map and offline maps)" (`:136`) | "licence" | `https://github.com/protomaps/basemaps` | | `:54` |
| Maps | "Trails: National Forest System Trails, USDA Forest Service, CC BY 4.0" | "CC BY 4.0" | `https://creativecommons.org/licenses/by/4.0/` | "Trail lines in Forager are simplified from this data." | `:58` to `:64` |
| Maps | "Trails: Bureau of Land Management, public domain" | none | none | | `:66` |
| Heights | "Heights in Canada: Natural Resources Canada. Contains information licensed under the Open Government Licence – Canada." | "licence" | `https://open.canada.ca/en/open-government-licence-canada` | "Route heights, the map's hill shading and waypoint elevations in Forager come from this data." | `:80` to `:86` |
| Heights | "Heights in Canada: produced using Copernicus WorldDEM-30 © DLR e.V. 2010-2014 and © Airbus Defence and Space GmbH 2014-2018 provided under COPERNICUS by the European Union and ESA; all rights reserved." | none | none | "The organisations in charge of the Copernicus programme by law or by delegation do not incur any liability for any use of the Copernicus WorldDEM-30." | `:87` to `:95` |
| Heights | "Heights in the United States: 3DEP elevation data courtesy of the U.S. Geological Survey, public domain" | none | none | "Route heights, the map's hill shading and waypoint elevations in Forager come from this data." | `:97` to `:103` |
| Weather | "Weather data by Open-Meteo.com" (`ui/credits/OpenMeteoCredit.kt:24`) | "CC BY 4.0" | `https://open-meteo.com/en/licence` | "Rain and soil figures in Forager are summaries calculated from this data." | `:109` to `:121` |
| Sightings and species names | "iNaturalist and its observers" | "site" | `https://www.inaturalist.org/` | | `:122` to `:125` |

**One more credit link outside the page:** "Weather data by Open-Meteo.com", underlined, at the foot of each card that
draws Open-Meteo figures, linking `https://open-meteo.com/` (`ui/credits/OpenMeteoCredit.kt:24`, `:27`, `:40` to
`:56`; used at `ui/availability/AvailabilityTripWindowsUi.kt:66` and `ui/availability/AvailabilitySeasonalUi.kt:140`).

**When nothing can open a link** the person is told, "Nothing installed can open this link." (`OpenMeteoCredit.kt:62`,
`:72` to `:85`).

**Android's own rule for this page:** "Anything later used from another person's work is credited here, in the same
change that starts using it" (`DataSourceCredits.kt:10` to `:12`).

### 1.5 Open-source software

`ui/credits/SourcesAndCreditsPages.kt:137` to `:201`. A title, "Open-source software" (`:33`, `:154`); grouped by
licence; each group: the licence's name, its libraries (name, copyright lines, a note where there is one), the licence's
full text once in a monospaced face (`:203` to `:210`), then any NOTICE those libraries ship. If the list cannot be read:
"Couldn't read the open-source software list. Reinstalling the app restores it." (`:163`). Kept by hand in
`app/src/main/assets/credits/software.json`, with the five licence texts and four notices beside it; a build check,
`verifyCreditsCoverEveryDependency`, fails the build when the list and the shipped modules differ (`software.json`,
its `about`; `ui/credits/SoftwareCredits.kt:7` to `:16`).

Licences, in order: Apache License 2.0, BSD 2-Clause License, MIT License, Mozilla Public License 2.0, SIL Open Font
License 1.1. The 31 libraries are Android's own build (AndroidX, Retrofit, OkHttp, MapLibre Native Android 13.5.0 and so
on). Those that concern the iPhone as well:
- **"NGA MGRS (mgrs-java)"**, MIT, "Copyright (c) 2022 National Geospatial-Intelligence Agency", note: "Ported into
  Forager's own code: the MGRS conversion (MgrsGrid.kt) copies its arithmetic (MGRS.from, UTM.from and the grid-zone
  rules, from version 2.1.3). The library itself no longer ships." (`software.json:283`).
- **"NGA Grid (grid-java)"**, MIT, the same copyright line, note: "Ported into Forager's own code: the MGRS conversion
  (MgrsGrid.kt) copies its arithmetic (the hemisphere rule and the longitude bounds, from version 1.1.2). The library
  itself no longer ships." (`:291`).
- **"NGA Simple Features (simple-features-java)"**, MIT, "Copyright (c) 2015 Bit Systems", note: "Ported into Forager's
  own code: the MGRS conversion (MgrsGrid.kt) copies its arithmetic (the longitude normalisation, from version 2.2.2).
  The library itself no longer ships." (`:299`).
- "BRouter, the trail router (v1.7.10)", MIT (`:317`); "53 of Forager Trail Map's 61 icons, from Mapzen's tangrams icon
  set", MIT (`:325`); "Noto Sans, the app's typeface" and "Noto Sans, Forager Trail Map's labels", OFL 1.1 (`:351`,
  `:358`); Kotlin standard library, kotlinx.coroutines, Okio, under Apache 2.0.

`MgrsGrid.kt` is in Forager's `shared/` (`shared/domain/MgrsGrid.kt`), which the iPhone builds from its pin
(`shared/forager-mgrs.pin` in Forager-iOS) [read]. So the three NGA notes are true of the iPhone word for word
[inferred].

## 2. What the iPhone already has [read]

| What | Where | How its value is kept |
|---|---|---|
| **The Tools page**: the title "Tools" and one grouped row, "Settings", with a forward chevron | `commonMain/.../night/ToolsPage.kt:40` to `:102` (words `:66`, `:76`); in the frame's `toolsPage` slot, `commonMain/.../frame/MapFrame.kt:221` to `:224`, filled at `iosMain/.../frame/MapFrameLaunch.kt:111` to `:114` | whether Settings is open: `ToolsState.settingsOpen`, one flag (`commonMain/.../night/NightModeState.kt:24` to `:29`), so a tab change leaves it as it was |
| **The Settings page**: a back button "‹ Tools", the large title "Settings", the heading "Night Mode", the rows "Light", "Dark", "System Default" as a checkmark list; the iPhone's edge swipe back | `commonMain/.../night/SettingsPage.kt:60` to `:188` (back `:144` to `:157`, title `:160`, heading `:165`, rows `:170` to `:183`); the swipe `:91` to `:132` | `NSUserDefaults`, key `forager.theme.mode`, the mode's name; nothing written until chosen, read as System Default (`iosMain/.../night/UserDefaultsAppThemePreferences.kt:5` to `:30`) |
| **Night Maps** | absent, by -336 ("With the real tiles") (`SettingsPage.kt:64`) | — |
| **The quick settings** (step 2): Back by, "Sundown alerts", "Dark under trees" with "30 min", "45 min", "1 h", "1 h 30", "Off-track reminder", the W6 line at the foot; no battery saver | `iosMain/.../step2/Step2Views.kt:97` to `:99`; `iosMain/.../step2/Step2Words.kt:7` to `:25` | `NSUserDefaults`: `forager.sundown.darknessMarginMinutes` (default 60), `forager.sundown.alertsEnabled` (default on) (`iosMain/.../alert/IosSundownPreferences.kt:7` to `:12`, `:30` to `:31`); `forager.offTrack.reminderEnabled`, on by default (`iosMain/.../alert/IosOffTrackReminder.kt:7`, `:16`) |
| **Units**: no setting. Journal, the strip's height and the offline picker follow the iPhone's region; the Return control's VoiceOver label and the navigation card's distance are fixed to miles | region: `iosMain/.../journal/IosJournalTexts.kt:33` to `:34`, `iosMain/.../frame/IosFramePlatform.kt:81` to `:82`, `iosMain/.../offline/OfflinePickerProcess.kt:59` to `:62`; miles: `commonMain/.../record/ReturnLabelText.kt:8` to `:13`, `:19`, `commonMain/.../record/ui/NavigationCard.kt:63` | not stored |
| **Map type** | `commonMain/.../frame/MapTypes.kt:54` | `NSUserDefaults`, Android's key `map.basemap` |
| **The cluster's placement** | `iosMain/.../frame/UserDefaultsClusterPlacementStore.kt:9` to `:10` | `NSUserDefaults`, `frame.cluster.<orientation>.onLeft` and `.offsetDp` |
| **The last offline area picked** | `iosMain/.../offline/OfflinePickerProcess.kt:19` to `:37` | `NSUserDefaults`, `offlinePicker.lastLat`, `.lastLng`, `.lastRadiusKm`: a place the person chose |
| **The map's credits list** (the "i"): Trail Map's "Protomaps © OpenStreetMap" with two links and "Heights: USGS 3DEP; NRCan MRDEM"; Topo's and Street's lines without links | `commonMain/.../frame/MapCreditLinks.kt:3` to `:39`; `commonMain/.../frame/FrameCredit.kt:58` to `:81`; links open through `UIApplication`, `iosMain/.../frame/IosMapCreditLinks.kt:7` to `:10` | — |
| **The two allowed links** | `tools/network-tripwire.py:121`, `:146` to `:147`: `https://github.com/protomaps/basemaps`, `https://osm.org/copyright` | — |
| **NGA's credits** | none in the app; owed "with step 5" (-361) | — |
| **Offline maps in the Journal** | `commonMain/.../journal/JournalState.kt:24` (`TRACKS`, `OFFLINE_MAPS`); words "Tracks", "Offline maps" (`commonMain/.../journal/TrackTexts.kt:51` to `:52`) | — |
| **The version** | `iosApp/project.yml:29` to `:30`: `CFBundleShortVersionString` "0.0.1", `CFBundleVersion` "1", fixed | — |

Not on the iPhone at `9873677`: map icons for finds or waypoints (no "crowded" or waypoint drawing in `commonMain` or
`iosMain`), Backup, Trip Planner, Map Layers, weather figures, sightings, trail routes, and a Noto Sans font file (no
file named `*noto*` anywhere in the tree) [read: a search, so an absence].

## 3. The proposal

### 3.1 The Tools page

Android's order, as one scrolling grouped list (an iPhone page has no fixed foot; -245 made Tools a real tab page):

1. **"Trip Planner"** and **"Map Layers"**: each arrives with its own feature, above the rest, in Android's order. Not
   built in step 5.
2. **"Offline Maps"**, a row with the map glyph and no chevron: it switches to the Journal tab on its "Offline maps"
   part. How it goes back is Q5.
3. **"Settings"**, the row that is there now, with its forward chevron.

The Tools tab keeps its own stack across tab changes, as now. **New, from iPhone habits (-245):** tapping the Tools tab
while a page is pushed on it returns to the Tools page; tapping it again at the Tools page scrolls it to the top
[general: the tab bar's standard behaviour]. Android has no such tap: its drawer covers the bar
(`ScreenToolsDrawer.kt:141` to `:155`) [inferred]. `FrameTabBar.kt:74` to `:78` today only selects the tab.

### 3.2 The Settings page

Pushed from Tools, as now: the back button "‹ Tools", the large title "Settings", then iPhone grouped sections with
Android's headings and order (1.2). Choices are checkmark lists, as Night Mode's is (-336 "Android's words,
checkmarks"); a checkbox row is an iPhone switch (-321's "iPhone controls" for the quick settings, carried over here
because a checkbox is not an iPhone control [general]).

| # | Section (heading) | Rows | Control | In step 5? |
|---|---|---|---|---|
| 1 | "Units" | "Metric", "Imperial (US)" | checkmark list | yes; what shows checked before any choice is Q1 |
| 2 | "Night Mode" | "Light", "Dark", "System Default" | checkmark list (built) | built |
| 2b | (same section) | "Night Maps" | switch | waits for the real tiles (-336) |
| 3 | "Map" | "Crowded icons": "Zoom in, then fan", "List"; then "Waypoint names" | a sub-heading and a checkmark list; a switch | waits for the map's icons and waypoints (section 4) |
| 4 | "Backup" | Android's rows, 1.3 | iPhone forms, own proposal | Q6 |
| 5 | (no heading) | "Sources & credits" | a row with a forward chevron | yes |
| foot | | "Build <build> · <version>" | small grey text under the last section | yes |

Rows that wait leave no gap and no heading; a section with nothing to show today is not drawn. When it returns, Back
from Sources & credits lands on Settings where it was left (Android's `AvailabilitySettingsPages.kt:86` to `:88`; the
iPhone keeps a pushed page's parent as it was [general]).

The unit choice changes every figure at once, where it is shown, as Android's does: Journal, the strip's height, the
offline picker, the navigation card and the Return control's label (section 2's list; the last two are fixed to miles
today, section 7).

### 3.3 Sources & credits

Pushed from Settings: the back button "‹ Settings", the large title "Sources & credits", then one grouped section per
Android section with Android's headings: "Maps", "Heights", "Weather", "Sightings and species names".

- **A credit with a link** is a row: the credit's words wrapping as needed, and at the right the link label with a mark
  (Q4); the whole row opens the link in the phone's browser, through the system, as the map's "i" does (-399). VoiceOver
  reads the credit, then the link (N2).
- **A credit without a link** is a row with no mark and no tap.
- **A detail line** is the row's second line, smaller and grey, as Android's (`SourcesAndCreditsPages.kt:74` to `:76`).
- **Which rows show:** Android's own rule, "credited here, in the same change that starts using it"
  (`DataSourceCredits.kt:10` to `:12`), follows Android. At step 5 the iPhone draws Topo (OpenStreetMap, OpenTopoMap)
  and Street (OpenStreetMap), and Trail Map when its style is drawn, with its OpenStreetMap, Protomaps, trails and
  heights data [inferred from `MapCreditLinks.kt:3` to `:8` and `DataSourceCredits.kt:52` to `:76`]. So at step 5:
  Maps without "Trail routes"; Heights, all three. "Trail routes" arrives with the trail router; Weather with weather
  figures; "Sightings and species names" with sightings or species search. By the first release all are there (-408).
  The Heights detail lines name "route heights" and "waypoint elevations", which the iPhone shows only later; I keep
  Android's words, since by release they hold [inferred].
- Then a group with one row, **"Open-source software"**, with a forward chevron.
- **When nothing opens a link:** Android's "Nothing installed can open this link." in the app's message bar (-245
  "App's message bar"). The map's "i" should do the same (section 7).
- **Not ported:** the drawer's 80% see-through fill (`SourcesAndCreditsPages.kt:49` to `:50`); these are full pages on
  iPhone, on the page colour, as Settings is now.

### 3.4 Open-source software

Pushed from Sources & credits: "‹ Sources & credits" (the system shortens a long back title to "Back" on a narrow
screen [general]; the frame draws its own back button, so the coder decides the shortening), the large title
"Open-source software", then Android's layout: by licence, the licence's name as a heading, its libraries with their
copyright lines and notes, the licence's full text once in a monospaced face, then the notices. Android's failure line
when the list cannot be read.

**The list is the iPhone's own,** not Android's: the iPhone ships other software (Compose Multiplatform, MapLibre
Compose and MapLibre Native for iOS, Room 3 and androidx.sqlite, atomicfu, coroutines, Okio; `gradle/libs.versions.toml:31`
to `:49`) and none of AndroidX's Android parts, Retrofit or OkHttp. It carries **NGA's three entries exactly as Android's**
(1.5), discharging -361's owed credits. Noto Sans's entry comes with the font; BRouter's with the router. What else the
iPhone's binary carries, and under which licences, I could not determine (section 10).

### 3.5 What changes because of iPhone habits, and why

- **Back:** each page pushes from the right and goes back by its "‹" button or the edge swipe, three deep (Settings,
  Sources & credits, Open-source software), as Settings does now (-245 "iPhone habits"). Android pushes from the left
  inside a drawer (RECORD -682 on Android).
- **Tools re-tap** returns to the Tools page (3.1).
- **No sheets or dialogs** on these pages at step 5. Backup's prompts come with Backup.
- **No deep link into the iPhone's Settings app** from these pages, and no permission rows: Android shows none in
  Settings, and -336 kept settings in the app. Step 2's own "Settings" button beside N3 (`Step2Words.kt:27` to `:31`)
  stays where it is.
- **Controls:** checkmark lists for choices, switches for on and off (3.2).
- **The version footer** follows Android's form; its numbers must come from the build, as Android's do (section 8).

## 4. Settings that cannot work as on Android

| Android row | Why not yet, or not at all | Proposed |
|---|---|---|
| "Night Maps" | the real tiles wait on the owner's tile address (-336, -407) | waits, as ruled |
| "Map" > "Crowded icons" | the iPhone draws no stacks of map icons yet | waits for map icons; drawn with them, at Android's place [follows -336's precedent: a row arrives with what it changes] |
| "Map" > "Waypoint names" | the iPhone draws no waypoints on the map yet | waits for waypoints on the map (step 6, -244's order) |
| "Backup" | not built on the iPhone; folders, file pickers and scheduled runs work differently there | Q6 |
| Battery saver (quick settings only on Android) | ruled out (-321 Q12, stands by -408) | left out |
| "Automatically Save Location to Photos", camera format and grid (camera only) | the camera is out (-153, -408) | left out |
| The settings-reset message | Android raises it when a DataStore file will not parse (`data/repository/SettingsDataStore.kt:22` to `:28`); an unknown stored name is logged only, with no message (`:54` to `:73`). The iPhone's stores read single values and log an unreadable one, as Night Mode's does (`UserDefaultsAppThemePreferences.kt:151` to `:156`) [read]; whether a whole-file failure can happen to the iPhone's store, I could not determine | left out unless the store chosen in Q7 can fail as a whole file; then Android's message and its "Settings" action |

No disabled rows anywhere: a row that does nothing asks the walker to think (design-d1, section 3, item 13: "a missing
button asks nothing").

## 5. New or changed words

Android's words are kept wherever Android has them. Reused unchanged: "Tools", "Settings", "Offline Maps", "Units",
"Metric", "Imperial (US)", "Night Mode", "Light", "Dark", "System Default", "Night Maps", "Map", "Crowded icons",
"Zoom in, then fan", "List", "Waypoint names", "Sources & credits", "Open-source software", every credit, heading, link
label and detail line in 1.4, "Weather data by Open-Meteo.com", "Nothing installed can open this link.", "Couldn't read
the open-source software list. Reinstalling the app restores it.", and "Build <n> · <name>".

- **N1. The back buttons' words:** "Settings" on Sources & credits, "Sources & credits" on Open-source software. These
  are the pages' own titles, as the iPhone's back button shows them (Settings' back already says "Tools",
  `SettingsPage.kt:156`). No new words; listed so the owner sees them.
- **N2. VoiceOver for a source's link.** Android: the row's action "Open <label>" (`SourcesAndCreditsPages.kt:91`), e.g.
  "Open licence". The iPhone's map credits use "<name>, opens in the browser" (`MapCreditLinks.kt:22`, `:24`). Draft:
  the row reads its credit text, then **"<label>, opens in the browser"**, e.g. "© OpenStreetMap contributors. licence,
  opens in the browser"; "ODbL, opens in the browser"; "site, opens in the browser".
- **N3. If Q4 picks the outward mark:** no words; the mark is drawn, and VoiceOver says N2.
- **N4. If Q5 picks a way back:** the Journal's back button, **"‹ Tools"**, the word Settings' own back button uses.
- **N5. If Q1 picks three rows:** **"System Default"** as the Units section's first row, Night Mode's own word for
  "follow the phone".
- **N6. Backup's words,** with its own proposal (Q6): Android's, 1.3, with "folder" and the notification line to check
  against the iPhone's Files and notification forms.

## 6. Questions for the owner

Where the owner has ruled, the ruling is the first option, quoted. I mark an option Recommended only where I am
confident and it does not depart from a ruling.

**Q1. Units: what is checked before anyone chooses.** Android checks "Imperial (US)" on a new install
(`DataStoreUnitSystemPreferenceRepository.kt:45`). The owner ruled for the iPhone "Follow the iPhone's region
(Recommended)" (-348), and the Journal, the strip and the offline picker do so today.
- **Follow the region until chosen (Recommended):** two rows, as Android; nothing stored, the region's system is checked
  and used; a tap stores a choice and from then on the region no longer matters. A walker in a metric region sees metric
  everywhere at once, the navigation card included.
- **Imperial (US) until chosen, as Android:** every iPhone starts in miles and feet, the Journal included. Departs from
  -348.
- **Three rows: "System Default" (N5), "Metric", "Imperial (US)":** the region choice stays choosable after a tap. One
  more row than Android.

**Q2. The links on Sources & credits.** The tripwire refuses any URL beyond the owner's allowances (-399: "a third link
fails"). Android's page and the Open-Meteo credit carry these, each exact (file `ui/credits/DataSourceCredits.kt` unless
named):

| # | URL | Row | Line | On the iPhone at step 5? |
|---|---|---|---|---|
| L1 | `https://www.openstreetmap.org/copyright` | © OpenStreetMap contributors | `:39` | yes |
| L2 | `https://opendatacommons.org/licenses/odbl/1-0/` | Trail routes | `:43` | with the trail router |
| L3 | `https://opentopomap.org/about` | OpenTopoMap | `:50` | yes |
| L4 | `https://github.com/protomaps/basemaps` | Protomaps | `:54` | yes; already allowed (-399) |
| L5 | `https://creativecommons.org/licenses/by/4.0/` | USDA Forest Service trails | `:62` | yes |
| L6 | `https://open.canada.ca/en/open-government-licence-canada` | Natural Resources Canada | `:84` | yes |
| L7 | `https://open-meteo.com/en/licence` | Open-Meteo | `:116` | with weather figures |
| L8 | `https://www.inaturalist.org/` | iNaturalist | `:124` | with sightings or species search |
| L9 | `https://open-meteo.com/` | the credit under weather figures | `ui/credits/OpenMeteoCredit.kt:27` | with weather figures |

L1 differs from the iPhone's allowed `https://osm.org/copyright`, which comes from Trail Map's style
(`map-style/forager-street-v4.json:289`); both open OpenStreetMap's copyright page [inferred from the addresses].
- **All nine, as Android, each allowed by its exact line when its row arrives (Recommended):** the page links as
  Android's does; L4 needs nothing new; the others enter the tripwire one by one with their rows, so an allowance is
  never on the list before the code that needs it (the `--binary` "must be seen" rule, `tools/network-tripwire.py:48`
  to `:49`).
- **The five step 5 needs now (L1, L3, L4, L5, L6); the rest asked again as their rows arrive.**
- **No links on this page:** the words only. OpenStreetMap's guidelines ask for a route to the licence, which the
  map's "i" already gives through the allowed `https://osm.org/copyright` [inferred]; the CC BY 4.0 rows would name their
  licence without a link to it.
- **As the first, but L1 replaced by the already allowed `https://osm.org/copyright`:** one fewer allowance; differs from
  Android's string.

**Q3. Web addresses printed inside the licence texts and copyright lines.** Not links: text the page shows. The Apache
licence's text holds `http://www.apache.org/licenses/` and `http://www.apache.org/licenses/LICENSE-2.0`
(`app/src/main/assets/credits/licenses/apache-2.0.txt:3`, `:195`); the MPL's `https://mozilla.org/MPL/2.0/`
(`licenses/mpl-2.0.txt:360`); the OFL's `https://scripts.sil.org/OFL` (`licenses/ofl-1.1.txt:3`); the Noto copyright
lines `https://github.com/notofonts/latin-greek-cyrillic` and `https://github.com/notofonts` (`software.json`, the
entries at `:351` and `:358`); MapLibre Native's notices hold about 150 more
(`app/src/main/assets/credits/notices/maplibre-native-android-v13.5.0.txt`; the iPhone's MapLibre notices would be its
own). The tripwire reads `.json` and `.kt` sources and the code's strings (`tools/network-tripwire.py:7` to `:10`,
`:142`); whether a bundled `.txt` resource is read by it, I could not determine.
- **Show the texts whole, as Android; the tripwire lists the printed addresses in the licence and notice files as text
  that nothing fetches (Recommended):** the licences are reproduced word for word, as Apache 2.0 and MIT ask of a
  redistributor [general]. Nothing is fetched; nothing is tappable.
- **Show the texts with the addresses removed:** the tripwire stays as it is; the texts are no longer the licences'
  own words.

**Q4. The mark at the end of a link row.** Android: "licence ›" (`SourcesAndCreditsPages.kt:97`). On the iPhone the "›"
chevron means a page inside the app, as on the Tools and Settings rows; a row that leaves the app usually shows an
arrow pointing up and out [general].
- **The link label with the outward arrow ("licence ↗"); the chevron kept for pages inside the app (Recommended):** a
  walker can tell before tapping that the row leaves Forager.
- **"licence ›", as Android:** the same mark for leaving the app and for going one page deeper.

**Q5. "Offline Maps" on Tools: the way back.** Android closes Tools, opens Journal > Records on Offline maps, and Back
reopens Tools (`AvailabilitySettingsUi.kt:157` to `:164`). On the iPhone the row changes tab; an iPhone tab change is not
undone by a back button [general].
- **The row switches to Journal on "Offline maps"; no way back but the Tools tab, which is as it was left
  (Recommended):** the iPhone's tab habit (-245, "iPhone habits"); one tap back on the bar.
- **As Android, with a back button:** the Journal shows "‹ Tools" (N4) until the person leaves it; a back button on a
  tab's root page, which the iPhone's own apps do not show [general].
- **Leave the row out on the iPhone:** Offline maps is one tap away on the Journal tab already. Departs from Android.

**Q6. Backup: in this step or its own.** -408 puts "backup both ways" in the first release; on Android it is a section of
Settings (1.3). On the iPhone, saving a file, choosing a folder and running on a schedule are different system
services, and the scheduled backup is still the owner's, not asked (RECORD -153: "Still the owner's, not asked yet: ...
scheduled backup"). The backup file is a contract between the two apps (-245).
- **Its own step with its own proposal; its section arrives in Settings at Android's place, between Map and Sources &
  credits (Recommended):** step 5 ships sooner; Backup gets the questions it needs (the folder, the schedule, the
  two-app file) in one place.
- **Designed inside step 5:** one proposal covers all of Settings; step 5 waits for it, and for its answers.

**Q7. Settings and the iPhone's own backups (privacy).** Android keeps every setting out of the phone's own backup and
transfer, a standing ruling (`AndroidManifest.xml:79` to `:86`); the owner excluded the iPhone's database from iCloud
backup as "a privacy feature" (-289). The iPhone keeps its settings in `NSUserDefaults` (section 2), among them the last
offline area's centre (`OfflinePickerProcess.kt:21` to `:23`). `NSUserDefaults` is saved in iCloud and computer
backups and cannot be marked out of them [general, unverified today].
- **As Android: no settings in the iPhone's backups (Recommended):** the settings move to a small file excluded from
  backup, as the database is; a new or restored iPhone starts with defaults, as an Android phone does.
- **Only what holds a place is kept out of backups** (the last offline area); plain choices (units, night mode, alerts,
  map type) stay in `NSUserDefaults` and come back on a restored iPhone. Differs from Android.
- **All stay in `NSUserDefaults`, as now:** settings come back on a restored iPhone, the last offline area's place with
  them. Differs from Android, and puts a place the person chose into iCloud.

## 7. Surprises

Reported, not fixed.

**On Android.**
1. **A comment that no longer matches its code** [read; the behaviour inferred]. `ui/availability/ScreenToolsDrawer.kt:119`
   to `:121` says each close resets the drawer "rather than leaving Settings showing the next time the drawer opens"; the
   code under it only clears focus and hides the keyboard (`:122` to `:128`). `showSettings` is set back only by Back
   (`AvailabilitySettingsUi.kt:249`, `:256` to `:258`), and the drawer's content stays composed while closed (`:244` to
   `:246`). So Tools may reopen on Settings after a scrim tap. Not run.
2. **Two addresses for OpenStreetMap's copyright page:** `https://www.openstreetmap.org/copyright` on Sources & credits
   (`DataSourceCredits.kt:39`) and `https://osm.org/copyright` in Trail Map's style, which the map's "i" shows
   (`map-style/forager-street-v4.json:289`).
3. **A stored setting no screen writes:** `offline_map.stale_threshold_days` has a setter
   (`domain/MapPreferencesRepository.kt:31`, `data/repository/DataStoreMapPreferencesRepository.kt:77` to `:78`) and no
   caller in `app/src/main`; it is only read, at its default.
4. **The map's "i" names two height sources; Sources & credits names three.** Trail Map's style says "Heights: USGS
   3DEP; NRCan MRDEM" (`map-style/forager-street-v4.json:308`); Sources & credits adds the Copernicus WorldDEM-30 notice
   for the same Canadian heights (`DataSourceCredits.kt:87` to `:95`). Whether the shorter line is enough where the data
   is drawn is not mine to judge; noted as a difference.
5. **The theme before it loads is Light,** documented (`ui/availability/AvailabilityUiState.kt:323` to `:330`), while
   the stored default is System Default (`DataStoreAppThemePreferenceRepository.kt:45` to `:49`). On a phone set to dark,
   a cold start may show light first [inferred]. The iPhone reads before its first frame and does not have this
   (`commonMain/.../night/AppThemeMode.kt:22` to `:25`).

**On the iPhone.**
6. **Units disagree today:** a walker in a metric region sees kilometres in the Journal and metres on the strip, but
   miles on the navigation card and in the Return control's VoiceOver label (section 2's rows). Step 5's Units row must
   reach all of them.
7. **The map's credit links fail silently** when nothing can open them (`iosMain/.../frame/IosMapCreditLinks.kt:7` to
   `:10`, no completion handler); Android tells the person (`OpenMeteoCredit.kt:62`).
8. **No Noto Sans in the iPhone's tree,** though -245 ruled "Noto Sans on both" [read: a search]. The OFL credit waits on
   it.
9. **Two `DistanceUnit` types on the iPhone:** the Journal's (`commonMain/.../journal/TrackTexts.kt:19`) and the shared
   one, translated between at `commonMain/.../journal/OfflineMapsTexts.kt:70` to `:71`. A Units setting needs one.
10. **Stored names follow two schemes:** Android's (`map.basemap`, `MapTypes.kt:54`) and the iPhone's own
    (`forager.theme.mode`, `forager.sundown.*`, `forager.offTrack.reminderEnabled`, `frame.cluster.*`,
    `offlinePicker.*`). Settings are not in Forager's backup file (`BackupArchive.kt:8`), so nothing crosses phones by
    these names [inferred]; noted for consistency.
11. **The version is fixed** at "0.0.1" and "1" (`iosApp/project.yml:29` to `:30`). Android's footer exists because two
    builds both reported "1.0" (`AvailabilitySettingsUi.kt:75` to `:76`); ported as it stands, the iPhone's footer would
    say "Build 1 · 0.0.1" for every build.

## 8. For the coders

Notes on the seams, not a plan.

- **Where settings are stored on the iPhone:** `NSUserDefaults` today, one small class per setting (section 2). Q7 may
  move them to one file excluded from backup, with the database's exclusion and its gate as the model (-288). A store
  read before the first frame, as Night Mode's is, keeps the iPhone free of Android's light flash (surprise 5).
- **Already in Forager's `:shared`** (pinned on the iPhone): `shared/domain/model/DistanceUnit.kt`,
  `shared/domain/SundownPreferencesRepository.kt`, `shared/domain/MgrsGrid.kt`.
- **Still in Android's `:app`, to move to `:shared` first** (a Forager piece, as the earlier moves were):
  `domain/model/UnitSystem.kt` with its formatters (it uses `String.format(Locale.US, ...)` at `:57`, JVM only; the
  iPhone has hand-written copies in `TrackTexts.kt`, `FrameAltitude.kt` and `ReturnLabelText.kt`);
  `domain/UnitSystemPreferenceRepository.kt`; `domain/model/AppThemeMode.kt` (the iPhone's copy waits in `:app` for the
  planner's move, -336 N5); `ui/credits/DataSourceCredits.kt`, which has no imports and so could move as is, so that
  both phones show the same words (its URLs would then sit in a pinned file the tripwire reads, `MapCreditLinks.kt:10`
  to `:11` being the precedent of allowing by file name). With their features: `domain/CrowdedIconsPreferenceRepository.kt`,
  `domain/WaypointNamesPreferenceRepository.kt`, and Backup's `domain/BackupSchedule.kt`, `domain/JournalBackup.kt`,
  `data/backup/BackupArchive.kt` (which uses `org.json`, Android's).
- **The software list:** `ui/credits/SoftwareCredits.kt`'s `parse` and `groups` are plain Kotlin and
  kotlinx.serialization (`:61` to `:95`); only `load` reads Android's assets (`:97` to `:100`). The iPhone has no
  kotlinx.serialization in `gradle/libs.versions.toml`. The catalogue's content is per phone; the five licence texts can
  be copied as they are. Android's build check against the shipped modules is the model; on the iPhone it would read
  the Kotlin dependencies and also what the frameworks carry (MapLibre Native for iOS, Compose's drawing library), which
  Gradle's list alone does not show [inferred].
- **The back stack:** `ToolsState` is one flag (`NightModeState.kt:24` to `:29`); three pages deep needs a stack, the
  edge swipe at each level (`SettingsPage.kt:91` to `:132`), and the Tools tab's re-tap (`FrameTabBar.kt:74` to `:78`).
- **Links:** `openMapCreditLink` (`MapCreditLinks.kt:45`, `IosMapCreditLinks.kt:7`) is the one opener; Sources &
  credits would use it, with its completion reporting failure to the message bar.
- **Units must feed every reader:** `IosFramePlatform.distanceUnit`, `IosJournalTexts.unit`, the offline picker
  (`OfflinePickerProcess.kt:59`), `ReturnLabelText.kt`, `NavigationCard.kt:63`; and one `DistanceUnit` (surprise 9).
- **Night Maps,** when the tiles come: Android's night styling is in `:app` (`ui/map/BasemapStyles.kt`,
  `ui/map/OfflineNightRecolourApply.kt`, `app/src/main/assets/night-sprite/`).
- **The version footer** needs the build's identity from git, as Android's `resolveBuildIdentity` in
  `app/build.gradle.kts` gives it (surprise 11).

## 9. What the simulator cannot show

Little on these pages: lists, pushes, swipes, checkmarks and the footer show on a simulator [general]. Not shown: a
link opening in the browser of an iPhone that has had Safari removed (surprise 7); the units on a real walk; whether a
real iCloud backup leaves the settings out (Q7), which -289's own check also leaves to a device.

## 10. Disclosures

### Confirmed against inferred

Every Android string, key, default and URL above is **[read]** at the line given, at `88cea1aa5`. Inferred, and marked
where used: which data sources the iPhone draws at step 5; that the NGA notes hold for the iPhone; Android's drawer
reopening on Settings (surprise 1); the light flash (surprise 5); that Gradle's list misses what the frameworks carry.

### Could not determine

- The iPhone's full shipped software list and the licence of each piece (MapLibre Compose's, MapLibre Native for iOS's
  version and notices, what Compose Multiplatform's drawing library bundles), and so which licences the iPhone's page
  needs beyond Android's five. A build-side reading is needed.
- Whether the tripwire reads bundled `.txt` resources (Q3).
- Whether `NSUserDefaults` can be kept out of a device backup (Q7 rests on [general]).
- Whether the iPhone's store can fail as a whole file, which decides the settings-reset message (section 4).
- Whether OpenStreetMap's guidelines are met by the map's "i" alone (Q2's third option); I read no licence page today.

### Decided beyond scope

None. Trip Planner, Map Layers and Backup are named only for their place on the pages.
