# Where the iOS app follows iPhone habits and where it matches Android, and the order of the screens

A proposal from the iOS designer, in its first session, 2026-12-02. It answers dispatch
`docs/dispatches/2026-12-02-design-phase-d.md` (branch `records-after-236` at `27b630b`), under RECORD -243, with -12
and -13 for the role. It is a proposal. Nothing here is decided, and nothing here is code. The owner rules on every
choice a person would see.

## How to read this

**Bases.** Forager-iOS `main` at `b9ef87e`. Forager `pre-main` at `d4475197b`. Every file and line below is in
Forager's `app/src/main/java/com/zynergylabs/forager/app/` at that commit unless it says otherwise.

**Marks.**
- **[read]** I opened the file at that line today.
- **[port map]** taken from `docs/research/2026-11-28-port-map/` (Forager at `f29db48`), not opened again by me.
- **[source Sn]** an iPhone convention, from the numbered source in section 7, fetched today.
- **[general]** from general knowledge of iPhone apps, not checked against a source today. Treat as unverified.
- **[inferred]** my reasoning from the things above.

**What I did not do.** I saw no render of either app. I ran nothing. I did not open Forager's record
(`records-after-173`); rulings from it are quoted only where Forager's code or `CLAUDE.md` quotes them, and say so.
Other makers' apps are described without their names, as Forager's designer profile asks. Apple's own apps and
documents are named, because they are the platform.

**The rulings this proposal stands on, quoted, not re-asked.**
- The approach: "Option B stands", Kotlin Multiplatform with Compose Multiplatform (RECORD -2). So the screens are
  drawn by the same Compose code as Android, and an iPhone system control is an extra piece built for iOS only.
- Alerts on iOS: "be back by a certain time, and display when the sundown time is", then "1 acceptable, 2 full sundown
  line" (RECORD -2). The three sundown alerts are not promised on iOS.
- The camera: "Out of the first release (Recommended)" (RECORD -153).
- Speed: "Keep porting the app in progress, we should get this done as soon as possible for an iOS release. Device
  check will have to be ran by simulator" (RECORD -242).
- The screen order: "Ask the designer first" (RECORD -243).
- "My idea is that nothing should fully obstruct the map view. All map chrome gets 80% opacity as a result."
  (Forager `CLAUDE.md`, UX defaults.)
- "Don't make me think." (Forager `CLAUDE.md`, UX defaults.)
- "Info that changes and shares a line with other text should get its own window so it doesn't shift all text on the
  same line." (Forager `CLAUDE.md`, UX defaults.)

No option below departs from these. Where an option would strain one, it says so and is not recommended.

## 1. The name

The other roles pair a plant with a measuring or wayfinding word. Three proposals; the owner chooses.

1. **Yarrow Legend.** A map's legend is what lets a stranger read the map without asking anyone. Yarrow is a plant a
   forager learns early.
2. **Juniper Fairlead.** A fairlead guides a rope so it runs true and does not snag. The role guides a hand to the
   right control the same way. Juniper is foraged for its berries.
3. **Sorrel Keyline.** A keyline is the line a layout hangs from, and the line a hillside's water follows. Sorrel is a
   common foraged leaf.

None repeats a word another role already holds (Datum, Caliper, Ledger, Gauge, Witness, Wayfinder, Waymark, Meridian,
Cairnwright, Ford).

## 2. Surface by surface

The short version of every recommendation: **iPhone behaviour, Forager's look.** What a finger does follows iPhone
habits (how you go back, how a sheet closes, when a prompt appears). What the eye sees stays Forager's own design
(colours, shapes, type, the map's controls), because it is already designed for the field, it is one design to audit,
and it is the fastest road to a release.

### 2.1 Going back (port map question 7)

**Android today.**
- The main screen answers the system Back button in a fixed ladder: close the Tools drawer, leave fullscreen, return
  from a Tools page, go from another tab to Maps, and on the bare map, a second Back within 2 seconds exits the app
  after the message "Tap Back Button Again to Exit" (`ui/availability/AvailabilityScreenBackHandlers.kt:62`, `:65`,
  `:75`, `:88`, `:152` to `:158`; the 2 seconds are `ui/availability/AvailabilityScreenDeclarations.kt:16`). [read]
- While navigating home, Back opens the prompt "Exit navigation?" with "Exit" and "Keep navigating"
  (`AvailabilityScreenBackHandlers.kt:126`; `ui/availability/AvailabilityNavigationUi.kt:455` to `:461`). While
  navigating to a waypoint, Back stops navigating with no prompt (`AvailabilityScreenBackHandlers.kt:134`). [read]
- Back also closes a map bubble, a fan of markers, the crowded list, the map type panel and a sliding page
  (`ui/map/MapBubbleLayer.kt`, `ui/map/MapTypePanel.kt`, `ui/map/fanout/`, `ui/motion/PageSlide.kt`). [port map]
- The word `BackHandler` is in 35 files of the app (my search today). The port map counted 25 files that react to
  Back. I did not reconcile the two counts; mine includes comments.

**iPhone habit.** An iPhone has no Back button. People expect a back arrow at the top left of a pushed page, and a
swipe from the left edge as a shortcut for it: "people expect to find a Back button in a top toolbar that lets them
return to the previous view with a single tap", with the swipe as a shortcut that supplements it [source S6]. Apple
asks for the standard Back and Close symbols, with no text label [source S7]. A sheet closes by swiping it down
[source S2]. Compose Multiplatform's navigation library turns the iPhone edge swipe into "back" by default
[source S14]; whether Forager's own sliding pages get that swipe without work is not known [could not determine].
An iPhone app does not close itself; people leave by the home gesture [general].

**Options.**
1. **iPhone habits throughout (Recommended).** Every pushed page (a find's report, an entry, a settings page, the
   credits) shows a back arrow at the top left and also goes back on a swipe from the left edge. Things that float
   over the map (a bubble, the fan, the crowded list, the map type panel) close on a tap outside them or on their own
   close mark. A sheet closes on a swipe down. Fullscreen is left by the same fullscreen button that entered it.
   Navigation is ended by the exit control already on the navigation display, which opens the same "Exit
   navigation?" prompt. On the map itself the edge swipe does nothing, so a pan that starts at the edge stays a pan.
   Going to Maps from another tab is a tap on the Maps tab. The double-Back exit and its message are dropped.
2. **The edge swipe walks Android's ladder.** As option 1, and the edge swipe also closes overlays, leaves fullscreen
   and returns to Maps, step by step, as Back does on Android. It keeps Android's memory, but nothing on screen shows
   it, and on the map it competes with panning.
3. **Arrows only.** Back arrows and close marks, no edge swipe anywhere. Simplest to build; pages feel stiff to an
   iPhone user who swipes without thinking.

**Why 1.** It asks the person to learn nothing. Every way out is either visible or the system-wide habit.
**Depends on a check:** that every state Back closes on Android has a visible way out. The exit control on the
navigation display is from the port map's description, and that fullscreen keeps its button on screen is inferred
from `ui/map/MapIconBar.kt:60` to `:66`; a coder should confirm both before building.

### 2.2 Tabs

**Android today.** Five entries in the bottom bar, in this order: List, Seasonal, Maps, Journal, Tools
(`ui/availability/AvailabilityNavigationUi.kt:109` to `:115`). The app opens on Maps
(`ui/availability/ScreenTabSelections.kt:76`). Tools is not a place: tapping it opens a drawer over the current tab
(`ui/availability/AvailabilityCompactScaffold.kt:632`; the drawer is `ui/availability/AvailabilityScreenDrawerHost.kt:78`).
The drawer holds per-trip tools, the Offline maps shortcut and Settings (`AvailabilityNavigationUi.kt:95` to `:108`;
`ui/availability/AvailabilitySettingsUi.kt:212`). The bar is off screen in fullscreen (Forager `CLAUDE.md`). [read]

**iPhone habit.** A tab bar sits at the bottom and is for moving between sections: "Use a tab bar to support
navigation, not to provide actions" [source S1]. It stays visible as people move around; tabs are not hidden or
disabled from one moment to the next; five or fewer is the aim [source S1]. A drawer that slides in from the side is
not an iPhone phone habit [general].

**Options.**
1. **Same five, Tools becomes a real tab (Recommended).** The same names, icons and order. On iPhone, tapping Tools
   shows a full page with the same rows the drawer has. The Offline maps row and the Settings row open their pages
   with a back arrow.
2. **Same five, Tools opens a sheet.** Tapping Tools slides a sheet up from the bottom over the current tab, at half
   height with a grabber. It keeps the Android meaning (tools over whatever you were looking at), but it makes a tab
   do an action, which is the one thing Apple's guidance says a tab bar is not for.
3. **Four tabs, Tools at the top.** List, Seasonal, Maps, Journal in the bar; Tools is a button at the top of each
   screen. Closest to Apple's wording; furthest from the Android app, and it puts a button over the map's top strip.

**Why 1.** A tab that switches the page is what every iPhone user expects from a tab, so nothing has to be learned.
**What it costs:** the tools no longer sit over the map while they are open. Whether any tool needs the map in view
behind it is not something I checked row by row [could not determine]; if one does, that row opens the map itself.

**In a first release with fewer screens,** the bar shows only the tabs that work. A tab that opens to "not available
yet" reads as broken, which is the worst case under "Don't make me think". See section 3.

**The bar over the map** keeps the 80% fill, as on Android.

### 2.3 Sheets and dialogs

**Android today.**
- One bottom sheet: a record's details and actions (`ui/log/RecordDetailsSheet.kt:148`). [read]
- About fourteen confirm or choose dialogs, for example in backup (`ui/backup/BackupSection.kt:165`, `:181`, `:192`,
  `:202`), entry editing (`ui/log/CartographyEntryEditScreen.kt:326`, `:338`, `:369`, `:390`), deleting an offline
  region (`ui/availability/AvailabilityOfflineMapsUi.kt:281`) and saving a route (`ui/route/RouteDialogs.kt:160`). [read]
- Date and time pickers in dialogs (`ui/route/RouteDialogs.kt:140`, `ui/availability/AvailabilityMapOverlaysUi.kt:153`,
  `ui/availability/MapQuickSettings.kt:374` to `:377`). [read]
- Deletes that can be undone show an undo bar instead of a confirm (`ui/log/PendingDeleteSnackbar.kt:158`). [read]

**iPhone habit.** A sheet that can change height shows a grabber, rests at half and full height, and closes on a
swipe down [source S2]. Alerts are used sparingly, never only to inform, and not for common actions that can be
undone [source S3]. Choices that follow something the person chose to do are offered in an action sheet, with the
destructive choice first and Cancel last; the cancel button is always titled "Cancel" [source S3, S4].

**Options.**
1. **The Android components unchanged.** Same sheet, same dialogs, same button places. Fastest; a dialog's buttons sit
   where Android puts them.
2. **The same components, with iPhone rules (Recommended).** The words stay exactly as approved on Android. The
   record sheet gets a grabber, two rest heights and swipe down to close. A dialog that offers choices after an action
   the person chose (delete this region, discard this draft) shows the choices as a short list rising from the bottom,
   destructive first, "Cancel" last. A dialog that reports a problem stays a centred dialog. Undo bars stay as they
   are; they already match Apple's advice.
3. **The iPhone system's own alerts, sheets and pickers.** They look exactly like the rest of the phone. Each one is
   a separate piece built for iOS only, and a system sheet over the map cannot be held to the 80% rule.

**Why 2.** It gets the habits (where Cancel is, how a sheet closes) without a second set of components, and it keeps
every sheet over a map at 80%.

### 2.4 Toasts (port map question 8)

**Android today.** 18 toast calls in 9 files (my search today). They are of four kinds [read]:
- something could not be done: "Couldn't determine your location." and "Location permission denied. Can't center on
  your position." (`ui/availability/MapControlToasts.kt:21`, `:23`; `ui/log/CartographyEntryReportScreen.kt:341`,
  `:355`), a recording that could not start (`MapControlToasts.kt:32`);
- no app to open: no maps app, no browser (`ui/availability/AvailabilityPureFunctions.kt:178`, `:185`, `:230`, `:237`;
  `ui/credits/OpenMeteoCredit.kt:76`, `:83`);
- a result, sometimes partial: GPX import and export (`ui/availability/AvailabilityScreen.kt:398`;
  `ui/track/TrackExportPanel.kt:291`), saving a photo (`ui/log/PhotoViewerDialog.kt:242`);
- the exit hint (`AvailabilityScreenBackHandlers.kt:157`).

The app also has its own message bar, drawn by the app, at 80% over the map
(`ui/availability/MapChromeSnackbar.kt:70`; `ui/availability/ScaffoldSnackbarHost.kt`). [read]

**iPhone habit.** iOS has no toast [general; none of the Apple pages read today describes one]. Apple's advice is to
put status near the thing it describes, to keep alerts for what is critical, and to tell people mainly when something
did not work [source S5].

**Options.**
1. **The app's own message bar for every one (Recommended).** One component the app already has. Same words. A message
   about a failure or a partial result stays up long enough to read and can be dismissed; it is never shown as a
   success. The exit hint goes away with the double-Back exit.
2. **Beside the control, plus the bar.** A failure shows next to the control that failed (under the locate button, on
   the export row), and everything else uses the bar. Closest to Apple's advice; each message needs its own place
   designed, which is slower.
3. **A system alert for failures.** Cannot be missed, but it stops the person for news that needs no answer, which
   Apple's guidance advises against.

**Why 1.** One place to look, already built, already at 80%. Option 2 can follow screen by screen.

### 2.5 Permission prompts, and what the background prompt asks (port map question 12)

**Android today.**
- Location is asked when the person first uses something that needs it, not at launch (`MainActivity.kt:495` to
  `:502`). [read]
- Notifications are asked at the first Record (`MainActivity.kt:683`). Record refuses to start without location and
  says why (`MainActivity.kt:670` to `:680`). [read]
- Android keeps recording in the pocket through a foreground service with a standing notification
  (`app/src/main/AndroidManifest.xml:41` to `:43`, at the repository root). [read]
- The background-run prompt is a message bar; tapping it opens the phone's App info page, where the battery setting
  is (`ui/availability/BackgroundRunPrompt.kt:12` to `:41`). It belongs to the off-track reminder. [read]

**iPhone habit.**
- Ask when the feature is used, not at launch; a request at launch "might" be misread and denied [source S8, S9].
- "While Using the App" is the preferred level. With background location turned on for the app, a "While Using" app
  keeps running in the background while location is active, and the system shows a blue mark in the status bar that
  returns to the app when tapped [source S9, S10, S11]. "Always" can be asked for later, once only [source S9].
- If the app explains before a system prompt, that screen has one button, which opens the prompt, and no way to skip
  [source S8].
- The barometer on iPhone has its own prompt (Motion) [source S13].

**Options, for what the background prompt asks on iPhone.**
1. **Nothing extra (Recommended).** Location "While Using the App" is asked at the first locate or the first Record,
   whichever comes first. Notifications are asked the first time they are needed: the first Back by time set, or the
   first Record. Motion is asked at the first Record, if the barometer is used. There is no trip to Settings and no
   battery prompt, because the iPhone has no twin of Android's battery restriction to send the person to [general].
   If location was denied, the message that says why Record cannot start carries one button that opens Forager's page
   in Settings.
2. **Also ask for "Always".** After the first recording, a second system prompt asks to allow location always. It
   would let the system restart the app after it was closed. It is one more decision for the person, and Apple asks
   for it only when necessary.
3. **Explain first.** Before each system prompt, a Forager screen says what is about to be asked and why. More to read
   at the moment the person wants to start walking.

**Why 1.** Fewest decisions. The words inside each system prompt (the purpose line) do the explaining, and they need
the owner's approval as words on screen; they are not drafted here.
**Not shown by any source or simulator:** that a recording under "While Using" survives hours in a pocket. Apple's
document says it should; only a phone shows it. See section 4.

### 2.6 What shows a recording is running when the app is not on screen

Android shows a standing notification with a Stop action (`service/TrackRecordingService.kt`). [port map]

**Options.**
1. **The system's blue mark only (Recommended for the first release).** It appears by itself, and a tap returns to
   Forager. Nothing to build. There is no Stop outside the app.
2. **A Live Activity.** The recording shows on the Lock Screen with its time and distance, as several hiking apps on
   iPhone do [source S16]. It is the nearest thing to Android's notification. It is built outside Compose, for iOS
   only [general], so it is slower.
3. **A plain notification at start.** "Recording" posted once. It can be swiped away and then says nothing, which can
   read as "stopped".

**Why 1 first, 2 next.** Option 1 costs nothing and cannot mislead. Option 2 is the right end state.

### 2.7 The map's controls

**Android today.**
- One cluster of five, top to bottom: fullscreen, reset to north, centre on my location, map type, add
  (`ui/map/MapIconBar.kt:60` to `:66`, `:159`, `:188`, `:193`). [read]
- The person can drag the cluster to either side and to a height, and it stays there across restarts (Forager
  `CLAUDE.md`, the owner: "so left handed users don't need to change it every time they open the app").
- Record and Return sit together on the strip at the top (`ui/availability/TrailheadControls.kt:135`). The owner
  removed a second Return from the cluster after trying both on a phone (`MapIconBar.kt:67` to `:71`). [read]
- A three-dot button on the strip opens the quick settings: back-by time, sundown, off-track reminder, battery saver
  (`ui/availability/MapQuickSettings.kt:182`). [read; the menu's contents are from the port map]
- All of it is at 80% over the map (`ui/map/MapChrome.kt:69`). [read]

**iPhone habit.** Apple's guidance for maps is about behaviour more than placement: keep the map interactive, do not
let fixed elements get in the way of it, give custom controls enough contrast against the map with "a thin stroke or
light drop shadow", and keep the map's credit visible [source S12]. Apple's own Maps keeps a small stack of buttons at
the top right and shows a compass only when the map is turned [general].

**Options.**
1. **Android's cluster as it is (Recommended).** Same five, same order, same drag to either side, same 80%, same strip
   with Record and Return. Two additions for iPhone: the cluster and the strip keep clear of the camera cut-out at the
   top and the home bar at the bottom, and the map's credit stays visible above the tab bar.
2. **Apple Maps' arrangement.** A fixed stack at the top right; the north button appears only when the map is turned;
   the locate button cycles between "centre" and "follow my heading". Familiar from one app, but it undoes placements
   the owner settled on a real phone, and a fixed right-hand stack is worse for a left hand.
3. **The cluster, with the north button hidden until the map is turned.** One iPhone touch on the Android design. A
   control that comes and goes moves the ones below it, which works against "changing info gets its own window".

**Why 1.** The cluster is a field instrument the owner has already tuned by hand. iPhone has no rule it breaks. The
map's gestures (drag, pinch, turn) are the same on both phones [inferred].

### 2.8 Type and font (port map question 10)

**Android today.** Noto Sans, bundled, in three weights, for every text (`ui/theme/Typography.kt:20` to `:23`, `:51`);
the system's monospace for coordinates (`Typography.kt:69`); the same Noto Sans for waypoint names on the map
(`ui/map/WaypointNameLayers.kt`) [first two read; the last from the port map]. A note for the planner: the design
system document names Roboto Flex (`docs/plans/understory-design-system.md:243`), but the code ships Noto Sans. I went
by the code.

**iPhone habit.** The system font is San Francisco. A custom font is fine if it is legible and if it follows the
phone's text size setting and Bold Text, as the system font does by itself; and an app should use few typefaces
[source S15].

**Options.**
1. **Noto Sans on both (Recommended).** The same letters at the same widths. Every fixed "window" for a changing
   number (the navigation card, the compass strip) keeps the size it was designed at. Screenshots of the two apps can
   be compared side by side. The font files ship in the app.
2. **San Francisco for the interface, Noto Sans on the map.** Feels most like an iPhone. Every fixed window has to be
   measured again for the new widths, and there are two looks to audit.
3. **San Francisco everywhere, the map included.** One face per phone, but the map's names would differ between the
   two apps.

**Why 1.** The widths matter more than the face here, because of the fixed windows. With 1, the app should still
follow the iPhone's text size setting as far as the Android app follows Android's. Whether Compose Multiplatform does
that on iOS by itself is not known [could not determine].

### 2.9 Material Expressive or iPhone conventions (port map question 9)

**Android today.** The app's theme is Material 3 Expressive (`ui/theme/Theme.kt:153`), with its own night mode
(`Theme.kt:129` to `:131`), under the Understory design system (`docs/plans/understory-design-system.md`). [read]

**iPhone habit.** Since iOS 26 the system's bars and controls are drawn in Liquid Glass, a see-through layer that
floats over the content; system components get it by themselves, and Apple asks that custom controls use it sparingly
[source S17]. Compose cannot draw the system's glass; the framework's own advice for an app that wants it is to build
the bars natively and keep Compose for the content inside [source S14]. Whether Material 3 Expressive is available in
Compose Multiplatform at the version the app uses has not been checked by anyone; the port map compiled nothing
[could not determine].

**Options.**
1. **Forager's look, iPhone behaviour (Recommended).** The same colours, shapes, motion and components as Android.
   What changes is behaviour, as sections 2.1 to 2.7 say. One design system, one audit.
2. **Forager's screens inside the iPhone's own bars.** The system's tab bar and top bar, in glass, with the Compose
   screens inside. It looks at home on a new iPhone. It needs the bars built twice, and the system's glass cannot be
   set to the owner's 80% over the map, so this option would need the owner to rule on that first.
3. **An iPhone look throughout.** Every component redrawn to look like the system's. It is a second design system to
   design, build and audit.

**Why 1.** It is the only one that fits "as soon as possible", and it keeps the 80% rule whole. Option 2 can be looked
at again after a first release, with screenshots of both.

### 2.10 Port map question 11, not folded in

Which app opens directions and iNaturalist links was not in this job's list. It stays open with the planner.

## 3. The order of the screens after the map

### What a first release needs at the least

My reading, for the owner to rule on (question 12): a first release must let a person go out and come back safely
with the iPhone app alone. That means the map; recording a track; the way back; the end-of-day line and the Back by
reminder the owner ruled for iOS ("be back by a certain time, and display when the sundown time is"); a map that
works with no signal; a way to see and get out what was recorded; settings those need; and the credits the map data
and open-source licences require. Searching for species, the List and Seasonal tabs, finds with photos, Cartography,
trips and route plotting, and backup come after.

### The order, with what each needs

"Shared" is code that moves into the shared module; "iOS only" is written for iPhone behind an interface the project
owns. The dependencies are from the port map and the port plan, not re-checked by me, except where a line is given.

| # | Screen | What a person can do | Needs in shared code | Needs iOS only | Waits on |
|---|---|---|---|---|---|
| 0 | **The map** (in progress, A2) | See the map, the location dot, the five controls, the credit | The map slot (`ui/map/MapSlot.kt`), the styles | MapLibre on iOS; the location fix | The tile server's address (owner: "Later") |
| 1 | **Record and the way back** | Start and stop a track; tap Return and be shown the way to the start along the walked track, with distance and time | The recording logic (`ui/track/TrackRecordingViewModel.kt`, 860 lines, to be split first); tracks and waypoints in the database; `domain/ReturnWatch.kt`, `ComputeReturnToStartUseCase.kt`, `ReturnWalkingTime.kt` | Location in the background; the recording's lifetime; the prompts of 2.5 | Port map owner questions 1 (how an iPhone fix is treated) and 2 (whether a backup crosses phones, which sets how many database steps iOS carries) |
| 2 | **The end-of-day line and Back by** | See "start back by" and sunset on the strip while recording; set a Back by time from the three-dot menu and be alerted at it | `domain/CivilTwilight.kt` (the third shared piece, RECORD -241), `SundownWatch.kt`, `SundownLine.kt`, `BackBy.kt`, `BackByWatch.kt`, the date and clock replacement for `java.time` | A notification at the set time | Port map owner questions 4 (silent mode) and 5 (an alert whose text is fixed when it is set) |
| 3 | **Offline maps** | Pick an area, download it, see its size, delete it | `OfflineMapRepository`, the region rows in the database | MapLibre's offline store on iOS, not yet tried (plan A3) | A3's result |
| 4 | **Journal, Records** | See tracks, waypoints and offline maps in a list; open one; share a track as a GPX file | `ui/log/RecordsTab.kt`, `RecordsLogbookList.kt`, `RecordDetailsSheet.kt`; the GPX exporter | The system share sheet | Question 16 below |
| 5 | **Tools: settings and credits** | Units, night mode, the sundown margin, alerts on or off; the sources and licences pages | The settings store; `ui/credits/SourcesAndCreditsPages.kt` | Opening a web link | Nothing known |
| 6 | **Waypoints and navigating to one** | Drop and name a point; be guided to it by the navigation display | `ui/availability/NavigationHud.kt`, `WaypointNavigationRepository` | The compass heading | The compass exists on no simulator (section 4) |
| 7 | **The way back along trails** | Return follows trails where there is trail data, as on Android | `domain/wayhome/`; the routing adapter (plan C1); routing data downloads (C3) | Files on disk | Phase C |
| | *First release here (recommended), or after 6 if 7 is not ready: question 14* | | | | |
| 8 | Search, List, Seasonal | Find what is fruiting near a place; weather and rain charts | The search and weather use cases; web calls on Ktor | Nothing new | After release |
| 9 | Trips and route plotting | Plan a trip, plot a route | `ui/route/`, routing | Nothing new | After 7 |
| 10 | Finds, photos, Cartography | Log a find with photos from the library; write an entry | `ui/log/` finds and entries; images | The photo picker; saving and sharing a photo | Question 15 below |
| 11 | Backup and restore | Save and restore everything | `ui/backup/`, the archive | Where the file goes | Port map owner questions 2, 3 and 6 |

### Why this order

- **1 and 2 come first and together** because a recording with no way back and no end-of-day line is the unsafe half
  of the app. Android's own code treats them as one thing: the sundown line reads the walk back from the same watch
  that Return uses (`domain/SundownWatch.kt:20` to `:44`, read today). They are also the screens with the most that
  only a phone can show, so starting them first leaves the most time to find a way to check them.
- **The way back along the walked track comes before the way back along trails.** The walked track needs no routing
  and no downloaded trail data. It is also what Android itself falls back to
  (`domain/wayhome/FindWayHomeUseCase.kt:28` to `:30`: "The way home along trails, or why it is the walker's track").
  Trails are added at step 7 when the routing adapter exists.
- **Offline maps is third** because a map that needs signal is no map in the woods. Its building block on iOS is the
  least known thing in the whole list, so the planner may want plan step A3 tried now, beside step 1, to learn early
  whether it works.
- **Records before settings** because without it the person cannot see or get out what they recorded. Sharing a GPX
  file is, until backup exists, the only way a track leaves the phone.
- **Credits must be in any release** because the map data and the open-source code require their notices.
- **Search, List and Seasonal are after the release line** by my reading of "as soon as possible", not by their
  worth. They are what makes the app Forager and not a track recorder. If the owner wants them in the first release,
  they slot in after step 5, they need the web calls moved to shared code, and the tab bar shows five tabs from the
  first day. That is question 12.

### The tabs in a first release

With the recommended set: three tabs, Maps, Journal, Tools, opening on Maps. List and Seasonal appear when they work.

### Port map questions 13 and 14

- **13, photos without the camera.** They come at step 10, after the first release. When they come: picking from the
  photo library, the viewer with save and share, and the album all ship. The Camera button is left out of the find
  form until the camera exists. A button that says "not available" asks the person to read and remember; a missing
  button asks nothing.
- **14, sharing a track as GPX.** In the first release, at step 4, through the iPhone's own share sheet
  (`ui/log/RecordDetailsContent.kt:137` is where Android shares it [port map]).

## 4. What only a phone can show

The owner's word is that device checks are run on the simulator. This section does not ask that again. It lists what
that leaves unchecked at a release, so the choice is made knowing it. Apple's own line: simulators "don't replicate
the performance or features of a physical device. To verify that your app runs exactly as intended, run it on one or
more physical devices" [source S18].

**What the simulator can show** [general, except where sourced]: every screen's layout and words; taps, sheets and
back gestures driven by a mouse; a position fed to it, fixed or moving along a stored path; the system prompts
appearing; a local notification appearing; light and dark.

**What it cannot show, by safety weight.**

| What | Why the simulator cannot show it | What it leaves unchecked in Forager |
|---|---|---|
| **Recording with the phone locked in a pocket for hours** | A simulator runs on a Mac that is awake and powered. It does not suspend or close an app the way a phone under battery and memory pressure does [source S10 says phones suspend apps; that a simulator does not reproduce it is general] | Whether a track has gaps; whether the recording survives a long walk; whether the watches behind Return, Back by and the end-of-day line keep running |
| **Real location fixes** | Positions are fed in by software; a fix can even say it is simulated [source S19] | Accuracy under trees, drift when standing still, the first fix after a long gap; the rule on which fixes the safety figures may use (port map owner question 1) cannot be tested at all |
| **The compass** | "Heading information is available only on devices with a built-in magnetometer; it's not available in iOS Simulator" [source S20] | The navigation display's arrows, the map turning to face the way the phone points, reset to north against a real heading |
| **The barometer** | Listed by Apple as not simulated, in a retired document from 2018 [source S21]; no newer statement found | Height gained, and the climbing allowance in the walk-back time, which Android leaves out when there is no barometer (`domain/SundownWatch.kt:65` to `:69`) |
| **Motion sensors** | Same retired list [source S21] | The level, if it is ported |
| **How an alert reaches a person** | No speaker in a pocket, no vibration, no ring switch, no Lock Screen in a hand | Whether Back by is heard or felt; what happens on silent or in a Focus; whether it arrives on time when the app is in the background |
| **Speed, memory, battery, heat** | "the simulator is not an accurate test of an app's performance, memory usage, and networking speed" [source S21, retired]; and S18 | Map smoothness, battery over a day's recording, the routing engine's time and memory on a phone |
| **A real hand outdoors** | A mouse is not a thumb | One-handed reach, wet or gloved fingers, the edge swipe against a map pan, reading the screen in sun |
| **Losing signal** | The Mac's network is on or off, not weak or fading [general] | Tile loading at the edge of coverage, downloads that stall and resume |
| **Installing a signed build** | Simulator builds are not signed for a phone | TestFlight, and Apple's review, which will run the app on real phones |

**The plain consequence.** Steps 1 and 2 of the order, the two safety screens, are the ones the simulator checks
least. Their logic is shared code and is tested as on Android. What is not checked is whether an iPhone keeps that
logic running and delivers its alert. A release on simulator checks alone ships those two things unseen on any
iPhone. The port plan already holds the decision on device evidence (its open decision 4); nothing here changes it.

## 5. Questions for the owner

Each has two or three options and a recommendation. Where the owner has already ruled, the ruling is quoted above and
is not asked again.

1. **The designer's name.**
   - Yarrow Legend
   - Juniper Fairlead
   - Sorrel Keyline

2. **Going back on iPhone** (port map question 7).
   - iPhone habits throughout: a back arrow and the edge swipe on pages, tap outside or a close mark on things over
     the map, swipe down on sheets, no edge swipe on the map, and the double-Back exit dropped (Recommended)
   - As above, and the edge swipe also walks Android's Back ladder
   - Back arrows and close marks only, no edge swipe

3. **The Tools tab on iPhone.**
   - The same five tabs; Tools is a real tab showing a page with the drawer's rows (Recommended)
   - The same five tabs; Tools opens a sheet from the bottom over the current tab
   - Four tabs; Tools is a button at the top of each screen

4. **Sheets and dialogs.**
   - The Android components with iPhone rules: grabber and swipe down on the sheet, choices after an action as a list
     from the bottom with "Cancel" last, same words throughout (Recommended)
   - The Android components unchanged
   - The iPhone system's own alerts, sheets and pickers

5. **What replaces toasts** (port map question 8).
   - The app's own message bar for every message (Recommended)
   - Beside the control that failed, with the bar for the rest
   - A system alert for failures

6. **What the background prompt asks on iPhone** (port map question 12).
   - Nothing extra: location "While Using the App" at first use, notifications and motion when first needed, no trip
     to Settings unless location was denied (Recommended)
   - Also ask for location "Always" after the first recording
   - A Forager screen that explains before each system prompt

7. **What shows a recording is running when Forager is not on screen.**
   - The system's blue mark only, for the first release; a Live Activity on the Lock Screen after (Recommended)
   - A Live Activity in the first release
   - A plain notification when recording starts

8. **The map's controls.**
   - Android's cluster and strip as they are, kept clear of the iPhone's cut-out and home bar (Recommended)
   - Apple Maps' arrangement: a fixed stack at the top right
   - Android's cluster, with the north button hidden until the map is turned

9. **The font** (port map question 10).
   - Noto Sans on both phones (Recommended)
   - San Francisco for the interface, Noto Sans on the map
   - San Francisco everywhere

10. **The look** (port map question 9).
    - Forager's look with iPhone behaviour (Recommended)
    - Forager's screens inside the iPhone's own glass bars, which needs a ruling on the 80% rule first
    - An iPhone look throughout

11. **The purpose lines inside the system prompts** (location, notifications, motion). These are words on screen.
    - The planner drafts them from Android's existing words and brings them for approval (Recommended)
    - The owner writes them

12. **What the first release holds.**
    - The safe outing set: map, Record and the way back, the end-of-day line and Back by, offline maps, Records with
      GPX sharing, settings and credits (Recommended)
    - The safe outing set, plus Search, List and Seasonal
    - Everything Android has except the camera

13. **The order of the screens after the map.**
    - Record and the way back; the end-of-day line and Back by; offline maps; Records; settings and credits;
      waypoints and navigating to one; the way back along trails (Recommended)
    - Android's tab order: List, Seasonal, Maps, Journal, Tools
    - Offline maps first, then the rest of the recommended order

14. **The way back in the first release.**
    - Along the walked track from the start; along trails as soon as the routing adapter is ready, and the release
      does not wait for it (Recommended)
    - The release waits until the way back follows trails, as on Android

15. **Photos without the camera** (port map question 13).
    - After the first release; then the library picker, the viewer and the album ship, and the Camera button is left
      out until the camera exists (Recommended)
    - After the first release; the Camera button shows and says it is not available yet
    - In the first release

16. **Sharing a track as GPX** (port map question 14).
    - In the first release, through the iPhone's share sheet (Recommended)
    - After the first release

## 6. Disclosures

### Confirmed against inferred
- Every [read] line was opened at `d4475197b` today. Lines marked [port map] were not.
- The two search counts (35 files naming `BackHandler`, 18 toast calls in 9 files) are plain text searches of `main`
  source. They include a comment where one matched; the toast count excludes the one comment I saw
  (`ui/log/MushroomLogGallery.kt:126`).
- That fullscreen keeps a visible way out, that the map's gestures are the same on both phones, and that no tool in
  the drawer needs the map behind it are inferred, not checked.
- Everything marked [general] is unverified.

### Could not determine
- Whether Compose Multiplatform gives Forager's own sliding pages the iPhone edge swipe without extra work.
- Whether Material 3 Expressive and the app's motion scheme exist in Compose Multiplatform at the app's version.
- Whether Compose Multiplatform follows the iPhone's text size and Bold Text settings.
- A current Apple list of what the simulator leaves out. The only list found is from a document Apple retired in 2018.
- What comparable outdoor apps on iPhone do for tabs and map controls, beyond one store listing. I found no source I
  could cite without leaning on memory, so those conventions rest on Apple's guidance and are otherwise marked
  [general].
- Anything in Forager's record. I did not open it.

### Premises that were wrong or have moved
- The dispatch and the port map give no count for toasts beyond "seven files" and "two files"; the count today is 18
  calls in 9 files, which agrees with their nine files.
- The port map's 25 files that react to Back and my 35 files naming it are different measures, not a disagreement I
  can settle from here.
- Forager's designer profile says its designer writes no files and commits nothing. This dispatch asks for a committed
  file on `design-d1`. I followed the dispatch, and took the profile's other working rules as they stand.
- `docs/plans/understory-design-system.md:243` names Roboto Flex; the code ships Noto Sans (`ui/theme/Typography.kt:20`).

### Decided beyond scope
- Added section 2.6 (what shows a recording is running), which the dispatch's list of surfaces does not name. It is
  something a person sees, and the port map leaves it with the planner.
- Added question 11 (the purpose lines) and question 14 (the way back in a first release).
- Left other makers' products unnamed, including in the source list, where one store listing is given by its address
  only.
- Drew a line for the first release (section 3). It is a recommendation for question 12, not a decision.

## 7. Sources

Apple's Human Interface Guidelines pages were read today through the site's own data files for each page; the
addresses below are the pages themselves.

- **S1** Apple, Human Interface Guidelines, Tab bars. https://developer.apple.com/design/human-interface-guidelines/tab-bars
- **S2** Apple, HIG, Sheets. https://developer.apple.com/design/human-interface-guidelines/sheets
- **S3** Apple, HIG, Alerts. https://developer.apple.com/design/human-interface-guidelines/alerts
- **S4** Apple, HIG, Action sheets. https://developer.apple.com/design/human-interface-guidelines/action-sheets
- **S5** Apple, HIG, Feedback. https://developer.apple.com/design/human-interface-guidelines/feedback
- **S6** Apple, HIG, Gestures. https://developer.apple.com/design/human-interface-guidelines/gestures
- **S7** Apple, HIG, Toolbars. https://developer.apple.com/design/human-interface-guidelines/toolbars
- **S8** Apple, HIG, Privacy (Requesting permission; Pre-alert screens). https://developer.apple.com/design/human-interface-guidelines/privacy
- **S9** Apple, Core Location, Requesting authorization to use location services. https://developer.apple.com/documentation/corelocation/requesting-authorization-to-use-location-services
- **S10** Apple, Core Location, Handling location updates in the background. https://developer.apple.com/documentation/corelocation/handling-location-updates-in-the-background
- **S11** Apple, Core Location, `showsBackgroundLocationIndicator`. https://developer.apple.com/documentation/corelocation/cllocationmanager/showsbackgroundlocationindicator
- **S12** Apple, HIG, Maps. https://developer.apple.com/design/human-interface-guidelines/maps
- **S13** Apple, Core Motion, `CMAltimeter`. https://developer.apple.com/documentation/coremotion/cmaltimeter
- **S14** JetBrains, Kotlin Multiplatform documentation, Navigation in Compose. https://kotlinlang.org/docs/multiplatform/compose-navigation.html
- **S15** Apple, HIG, Typography. https://developer.apple.com/design/human-interface-guidelines/typography
- **S16** The App Store listing of one hiking app, which says "A Live Activity shows your recording on the Lock Screen." https://apps.apple.com/app/id6748606035
- **S17** Apple, HIG, Materials. https://developer.apple.com/design/human-interface-guidelines/materials
- **S18** Apple, Xcode, Running your app on simulated or physical devices. https://developer.apple.com/documentation/xcode/running-your-app-on-simulated-or-physical-devices
- **S19** Apple, Core Location, `CLLocationSourceInformation`. https://developer.apple.com/documentation/corelocation/cllocationsourceinformation
- **S20** Apple, Core Location, Getting heading and course information. https://developer.apple.com/documentation/corelocation/getting-heading-and-course-information
- **S21** Apple, Simulator guide, Testing and Debugging in Simulator. Retired; updated 2018-02-15; its list is "as of iOS 8.2". https://developer.apple.com/library/archive/documentation/IDEs/Conceptual/iOS_Simulator_Guide/TestingontheiOSSimulator/TestingontheiOSSimulator.html

Also read today, used for background and not cited above: Apple's HIG pages on Notifications, Managing notifications,
Live Activities, Going full screen and Designing for iOS.
