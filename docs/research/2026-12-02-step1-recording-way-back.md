# Step 1 on iOS: recording and the way back along the walked track (research R-1)

Madrone Gauge, 2026-12-02. Dispatch `docs/dispatches/2026-12-02-research-step1.md` (RECORD -244, -245). Read-only: no
code was written anywhere. Method and predictions were committed first (`b01fdd2`,
`2026-12-02-step1-evidence/00-method-and-predictions.md`).

**Bases, checked against the remotes before reading:** Forager `pre-main` d4475197b; Forager-iOS `app` c991a11; this
branch from `main` b9ef87e. All three match the dispatch.

**Marks.** [R] read, with file and line or URL. [C] computed by a script in the evidence folder. [I] inferred.
[U] could not determine or not verified. Forager paths are relative to
`app/src/main/java/com/zynergylabs/forager/app/` at d4475197b unless they start with `app/` or `shared/`.
Web pages were read on 2026-12-02 by two helper sessions; where a helper read the page and I did not, the mark is
[R-h]. Apple's pages are under `https://developer.apple.com/documentation/corelocation/` (written `CL/` below).

## The five answers in short

1. **The pieces.** The ViewModel is 860 lines [R] and already split into itself plus 12 helper files. Nothing in the
   recording path uses Hilt. The domain set for recording and the walked-track way back is 44 files, about 4,300 lines
   [C]; 37 of them have no JVM-only construct by pattern, and the blockers in the rest are small and named below.
   **Two things the port map's classes do not show:** `ReturnWatch` cannot move without a split, because it reaches the
   trail way home and through it `java.io.File`; and five `internal` names in the move set are used by files that
   would stay behind.
2. **The database.** Version 24, 21 migrations (3 to 24), 18 tables, schema files 4 to 24 [R]. All 114 migration
   statements are plain `execSQL` with no query, no branch and no string template [C], so they can be carried as SQL
   text. Room has had Kotlin Multiplatform support since 2.7.0 and Forager's pinned 2.8.4 has it; Room 3.0 is stable
   under a new package and the documentation has moved to it [R-h]. The backup is a zip of a manifest, the whole
   database file and the photos [R]. The "track byte layout" is not the recorded track: it is `TrackPathCodec`, 16 bytes
   a point, used for kept track paths and planned-trip legs [R].
3. **The fix rule.** There are two rules, not one: a provider rule for live fixes (`FixProvider.mayAct`, GPS only) and a
   timestamp rule for stored points (milliseconds not zero means a network fix) [R]. Core Location reports no source
   per fix [R-h]. **The timestamp rule is the larger problem for iOS:** if an iPhone's fixes carry milliseconds, every
   stored point is read as a network fix, the path a return is measured against is empty, and the off-track alert never
   fires, without any error [I from R; the premise about iPhone timestamps is U].
4. **Background recording.** The `location` background mode, `allowsBackgroundLocationUpdates = true`, updates started
   in the foreground, and `pausesLocationUpdatesAutomatically = false`; "While Using the App" is enough and the blue
   mark is automatic [R-h]. Apple says the app is kept running; it does not mention timers [R-h]. Step 1's own alert,
   off track, is already driven by fixes and not by a timer [R]; the 15-second watches belong to step 2.
5. **The order.** Two throwaway probes first (what a simulated fix looks like; whether Room builds the same schema on
   iOS), then four decisions for the owner, then moves leaves first. Section 5.

## Predictions, scored

| | Prediction | Result |
|---|---|---|
| P1 | ViewModel over 800 lines, lifecycle and Hilt, little else | 860 lines; `androidx.lifecycle` and `java.time.ZoneId`. **Wrong on Hilt:** none. |
| P2 | The three domain pieces import nothing Android-only beyond `javax.inject` | No `javax.inject`. **Wrong on what blocks:** `synchronized` and the way-home dependency. |
| P3 | A provider check, populations overlapping in accuracy | Right, and incomplete: I did not predict the timestamp rule on stored points. |
| P4 | Version 22, 21 migrations | **Wrong:** version 24; 21 migrations from 3 to 24. |
| P5 | Room multiplatform at the pin, KSP per target, DAO edits | Right on the first two. **Wrong on DAOs:** all 100 functions are already `suspend` or `Flow`. Room 3 not predicted. |
| P6 | Points are rows; "byte layout" is a blob elsewhere or the backup | Right: `TrackPathCodec`. |
| P7 | Background mode, foreground start, When In Use, drive watches by fixes | Confirmed from Apple's pages, except that Apple is silent on timers. |
| P8 | Simulator feeds positions, not realistic accuracy | Could not determine what accuracy a simulated fix reports. |

---

## 1. The pieces

### 1.1 What was measured, and how

`closure.py` follows project imports and same-package names from a seed file; `jvmscan.py` lists non-portable imports and
import-free JVM-only calls by pattern; `order.py` sorts a set leaves first and lists `internal` names. Their outputs are
in the evidence folder. Limits, stated in each script: same-package matching is by word and over-matches (one known
case: `domain/CameraGridModeRepository.kt` is reached through the word `next` and is not part of the set); the pattern
scan is a list of lines to read, not a compiler. **Nothing was compiled for any target.**

Since the port map's base (f29db48) the only change under `app/src/main` is that `NavigationWords.kt` and
`SoilMoistureScale.kt` left for `shared/` [C: `git diff --stat f29db48 d4475197b`]. So the port map's rows still name
the same files.

### 1.2 The production files, with the port map's class re-checked

| File | Lines | Port map | Re-check | Android-only or JVM-only in it |
|---|---|---|---|---|
| `ui/track/TrackRecordingViewModel.kt` | 860 | S1 | agrees | `androidx.lifecycle.ViewModel`, `viewModelScope` (`:3-4`, 22 uses); `java.time.ZoneId` (`:45`, `:136`) |
| `ui/track/TrackRecordingAutoWaypoints.kt` | 147 | S1 | agrees | `java.time.ZoneId` (`:15`) |
| `ui/track/TrackRecordingWatchCopies.kt` | 113 | S1 | agrees | `java.time.ZoneId` (`:11`) |
| `ui/track/TrackRecording{Constants,Lists,LocationFixes,PendingDeletes,Poller,ReturnLeg,RouteTicks,RowReads,TakeUp,UiState}.kt` | 16 to 243 | S0 | agrees for the file; see 1.4 for what they pull in | none by pattern [C] |
| `service/TrackRecordingService.kt` | 564 | IF | agrees | `android.app` (5), `android.content` (3), `android.os` (3: `Build`, `IBinder`, `SystemClock`), `android.util.Log`, `androidx.core` (2); `@Volatile` (`:100`, `:103`); `Dispatchers.Default` (`:91`) |
| `service/RecordingWatches.kt` | 47 | S0 | agrees, bound to `AppContainer` | none |
| `domain/ReturnWatch.kt` | 398 | S1 (`synchronized`) | **incomplete**, see 1.3 | `synchronized(lock)` 8 times, `Any()` as the lock (`:136`) |
| `domain/ComputeReturnToStartUseCase.kt` | 25 | S0 | agrees | none; needs `GeoDistance` (S1) |
| `domain/ReturnWalkingTime.kt` | 152 | S0 | agrees for the file | none; reaches `TrackSelfJoin` (`java.util.PriorityQueue`) and `GeoDistance` |
| `domain/OffTrackJudge.kt` | 139 | S0 | agrees | none; `internal fun metersToPolyline` (see 1.3) |
| `domain/GeoDistance.kt` | 193 | S1 | agrees | `Math.toRadians` 13, `Math.toDegrees` 4, `Math.PI` 1 [C]; 19 in all with one more I did not class |
| `domain/AlertDelivery.kt` | 243 | S1 | agrees | `Math.floorDiv` (`:88`) |
| `domain/TrackSelfJoin.kt` | 200 | S1 | agrees | `java.util.PriorityQueue` |
| `domain/StartTrackUseCase.kt`, `CreateWaypointUseCase.kt` | 30, 44 | S1 | agrees | `java.util.UUID` |
| `domain/CurrentTimeProvider.kt` | 29 | S1 | agrees | `System.currentTimeMillis` |
| `domain/AutoWaypointName.kt` | 32 | (not in my row pull) | S1 by my read of the scan | `java.time` (3), `java.util.Locale`, `.format(` |
| `domain/FixProvider.kt`, `NetworkProviderFix.kt`, `LiveFixGate.kt`, `LocationSampler.kt`, `LocationTracker.kt`, `NavigationReadout.kt`, `RecordTrackPointsUseCase.kt`, `TrackRepository.kt`, `RecordingKeptTail.kt`, `RecordingHalts.kt`, the models | 10 to 133 | S0 | agrees | none by pattern [C] |
| `data/local/TrackDao.kt`, `WaypointDao.kt` | 100, 55 | S1 | agrees | `androidx.room` annotations; every function `suspend` or `Flow` |
| `data/local/TrackEntity.kt`, `TrackPointEntity.kt`, `WaypointEntity.kt` | 41, 44, 35 | S1 | agrees | `androidx.room` annotations |
| `data/local/ForagerDatabase.kt` | 289 | S1 | agrees | `android.content.Context`, `Room.databaseBuilder(Context, …)` (`:245-250`, `:267`), `BuildConfig.DEBUG` (`:245`) |
| `data/local/Migrations.kt`, `MigrationRouteTrips.kt` | 1,266, 84 | S1 | agrees | `androidx.sqlite.db.SupportSQLiteDatabase` (`:4` in each) |
| `data/repository/RoomTrackRepository.kt` | 143 | S0 | agrees for the file; moves only with the DAOs | none |
| `location/AndroidLocationTracker.kt` | 162 | IOS | agrees | `android.location.LocationManager` and the rest; rewritten for Core Location |
| `TrackRecordingViewModelFactory.kt` | 42 | IF | agrees | `android.content.Context` |

**The fix filter is three things** [R]: `LocationSampler` (`domain/LocationSampler.kt:35-48`, the recording's accuracy
ceiling, interval and distance), `FixProvider.mayAct` (`domain/FixProvider.kt:27`, live fixes) and the timestamp rule
(`domain/NetworkProviderFix.kt:48,54`, stored points). Section 3.

### 1.3 Two findings the classes do not carry

**F-A. `ReturnWatch` reaches the trail way home.** Its constructor takes `wayHomeTrail: (trackId: String) -> ShownTrail?`
(`domain/ReturnWatch.kt:131`) and it calls `isHeadingBackAlong` (`:377`). Both are in `domain/WayHomeOnCourse.kt`
(`:24`, `:119`), which imports ten names from `domain/wayhome/` (`:4-12`), `WayHomeWatch` among them. `WayHomeWatch`
leads to `wayhome/WayHome.kt`, whose `WayHomeResult.AlongTrails` holds a `java.io.File` (`:4`, `:122`), and on to
`nextturn/` and `routing/` [C: `closure-ReturnWatch.txt`, 54 files, eight of them importing `java.io.File`].
The owner ruled "Walked track first", with trails later. So either `WayHomeOnCourse.kt` is split (the data class
`ShownTrail` and the test `isHeadingBackAlong` need `WayHomeLine` and `WayHomePlace` from `wayhome/WayHomeProgress.kt`,
which itself imports nothing JVM-only, `:3-11`), or about 30 trail files move first. **This is a choice for the
planner; I did not pick.** `order.py` was run with `WayHomeOnCourse` cut to show the first option's set.

**F-B. `internal` names used from files that would stay in `:app`** (the sharing proposal's F2) [C: `git grep`]:
`metersToPolyline` (`OffTrackJudge.kt:123`) is used by `wayhome/WayHomeOffTrail.kt`, `wayhome/WayHomeProgress.kt`,
`nextturn/WayBranches.kt` and `RouteLookahead.kt`; `EARTH_MEAN_RADIUS_METERS` and `metersPerDegree` (`GeoDistance.kt`)
by `dropoff/AccessWayMouths.kt`, `dropoff/LegGeometry.kt`, `mapdata/NearbyMapData.kt` and `routing/BRouterRouteWays.kt`.
Each becomes public when its file moves, or its users move with it. `ReturnWatch.pathPointCount` is `internal` for
tests only (`:171`).

### 1.4 The order with the fewest edits

[C: `order-domain-walked-track.txt`; 44 files once the over-match and the cut file are set aside.] Layers, leaves first.
"Edits" counts only what the patterns found.

| Layer | Files | Edits needed |
|---|---|---|
| 0 | `model/LatLng`, `TrackPoint`, `TrackRecordingMode`, `GeoBoundingBox`, `Region`, `TrackStatistics`, `WaypointDesignation`; `AlertAudibility`, `PressureProvider`, `RecordingHalts`, `SeaLevelHeight`, `CurrentTimeProvider` | one: the system clock in `CurrentTimeProvider` |
| 1 | `model/Track`, `TrackPointRecord`, `Waypoint`; `GeoDistance`; `AlertDelivery`; `BarometricHeight` | `GeoDistance`: 18 `Math` calls to `kotlin.math`, two `internal` to public. `AlertDelivery`: `Math.floorDiv` |
| 2 | `LocationSampler`, `NetworkProviderFix`, `TrackRepository`, `MovingPace`, `LiveHeight`, `TrackSelfJoin` | `TrackSelfJoin`: a priority queue |
| 3 | `FixProvider`, `RecordTrackPointsUseCase`, `EndTrackUseCase`, `StartTrackUseCase`, `RecordingKeptTail`, `RouteLookahead`, `model/ReturnToStartInfo` | `StartTrackUseCase`: `UUID` |
| 4 | `ComputeReturnToStartUseCase`, `LocationTracker`, `OffTrackJudge` | one `internal` to public |
| 5 | `LiveFixGate`, `NavigationReadout` | none found |
| 6 | `ReturnWatch` | 8 `synchronized`, the lock object, and the split of F-A |
| 7 | `ClimbAllowance`, `ComputeTrackStatisticsUseCase`, `PathHome`, `RouteLine`, `TrackHeights` (a reference cycle; they move together) | none found |
| 8 | `ReturnWalkingTime`, `RouteHome` | none found |

Then, outside `domain`: the recording loop inside `TrackRecordingService` (`:192-292`: collect, hand each fix to the
watches, sample, buffer, flush every 20 points or 30 s, `:554-555`) is plain coroutines around five Android calls; it
would be a new shared class the Android service and an iOS holder both drive, which is a design the planner would have
to dispatch, not a move. Last, the ViewModel and its 12 files: they reach 124 production files [C:
`closure-TrackRecordingViewModel.txt`], 31 with a hit, including Back by, sundown, the journal's models
(`java.time.LocalDate`) and the trail way home. The ViewModel takes `WayHomeWatch?`, `BackByControl` and
`sundownShown` as parameters with defaults (`:131-213`), so the screen can run with them absent, but the file still
imports their types. **The ViewModel is the piece with the most to cut before it moves**; the dispatch's "needs
splitting first" is right at 860 lines (Forager's rule: split a file over about 800 before a feature goes into it), and
the split that matters for moving is by dependency, not by size.

**Tests** [R: file names]: 18 test files in `app/src/test/.../domain/` match the move set by name (`ReturnWatch*` 5,
`ReturnWalkingTime*` 2, `OffTrackJudgeTest`, `GeoDistanceTest`, `LocationSamplerTest`, `NetworkProviderFixTest`,
`LiveFixGateTest`, `PathHomeTest`, `RouteHomeTest`, `TrackSelfJoinTest`, `MovingPaceTest`, `RecordingKeptTailTest`,
`ComputeReturnToStartUseCaseTest`). I did not read them, so the sharing proposal's F1 (test names Kotlin/Native
refuses) and their JVM-only APIs are [U] for this set.

---

## 2. The database

### 2.1 What exists on Android [R]

- `@Database` with 18 entities, `version = 24`, `exportSchema = true` (`data/local/ForagerDatabase.kt:199-220`); eight
  DAOs (`:223-237`).
- `ALL_MIGRATIONS`, 21 objects, 3 to 4 through 23 to 24 (`:279-284`); 19 in `Migrations.kt`, two in
  `MigrationRouteTrips.kt`. Schema files `app/schemas/com.zynergylabs.forager.app.data.local.ForagerDatabase/4.json`
  to `24.json`, 21 files; versions 1 to 3 were never exported (`ForagerDatabase.kt:36-41`).
- Identity hash of version 24: `e8c001f1a8a70ffbc9b34c7818d045c5` [C from `24.json`].
- **The migrations are SQL text and nothing else** [C]: 104 and 10 `execSQL` calls, no other call on `db`, no `if`,
  loop, `when` or query in either file, and no `$` template in any statement.
- A debug-only destructive fallback (`:251-253`) and a restore path with none (`openForRestore`, `:266-269`).
- No `@ForeignKey` in this database, by rule (Forager's `CLAUDE.md`, "Room for data that relates").

The three tables step 1 writes, from `24.json` [C]:

- `tracks`: `id` TEXT key, `name` TEXT, `startedAtEpochMillis` INTEGER NOT NULL, `endedAtEpochMillis` INTEGER,
  `originWaypointId` TEXT, `importedAtEpochMillis` INTEGER, `importedWithoutTimes` INTEGER NOT NULL DEFAULT 0; indices
  on the two time columns.
- `track_points`: `id` INTEGER PRIMARY KEY AUTOINCREMENT, `trackId` TEXT NOT NULL, `lat` REAL NOT NULL, `lng` REAL NOT
  NULL, `altitude` REAL, `accuracyMeters` REAL, `timestampEpochMillis` INTEGER NOT NULL, `speedMetersPerSecond` REAL,
  `speedAccuracyMetersPerSecond` REAL, `pressureHpa` REAL; index on `trackId`.
- `waypoints`: `id` TEXT key, `lat`, `lng` REAL NOT NULL, `altitude` REAL, `name`, `note` TEXT NOT NULL,
  `createdAtEpochMillis` INTEGER NOT NULL, `trackId` TEXT, `designation` TEXT; indices on `createdAtEpochMillis` and
  `trackId`.

### 2.2 The backup format, version 1 [R]

`data/backup/BackupArchive.kt:16-22`: a zip whose **first** entry is `manifest.json`, then `forager.db`, then
`photos/<name>` per photo. The manifest (`:23-44`) carries `formatVersion` (1, `:44`), `appVersionCode`,
`schemaVersion` (the snapshot's `PRAGMA user_version`), `createdAtEpochMillis`, and for every other entry `path`,
`sha256` and `bytes`. Settings are not in it. Entry names are restricted (`isSafeEntryName`, `:88-94`). Photos are
stored without compression (`:121-122`).

`data/backup/RoomJournalBackup.kt`: the snapshot is the database file with its WAL folded in and switched to a rollback
journal, so it is one file (`:45-49`, `:167-169`). A restore checks the manifest's schema against the file's
(`:205-206`), refuses a schema newer than the app's (`:223-225`), opens a scratch copy through Room so the registered
migrations run (`:233`), then Replaces or Merges row by row. `data/backup/JournalTables.kt:42-97` is the table list a
Merge follows: records by id, owned rows with their owner, soft links set to NULL; `track_points` is inserted without
its auto id (`:20`, `:60`); `cached_searches` is left out (`:103-105`).

So the contract for "both ways" has four parts: the zip layout and manifest fields; the database file at a schema
version from 4 to 24 with Room's `room_master_table`; the `JournalTables` merge rules; and the photo names. The backup
code itself uses `java.util.zip`, `java.security.MessageDigest`, `org.json`, `android.database.sqlite.SQLiteDatabase`
and Room's `openHelper` (`BackupArchive.kt:3-14`, `RoomJournalBackup.kt:6`, `:150`, `:235`); none of that is common
code. Backup is not in the first release (RECORD -245, the planner's reading), so this is the contract to write down,
not work for step 1.

### 2.3 The track byte layout [R]

`domain/TrackPathCodec.kt:6-9`: for each point its latitude then its longitude, each a big-endian IEEE 754 double; 16
bytes a point, no header, no count; an empty path is zero bytes; a length that is not a multiple of 16 is refused
(`:37-40`). Written with `java.nio.ByteBuffer` (`:4`, `:24`). **It is not the recorded track.** Its callers are
`RoomKeptTrackPathRepository.kt:13,17` (the line a journal entry keeps after its track is deleted) and
`RoomPlannedTripRepository.kt:119-125` (a planned trip's legs). Recorded points are rows in `track_points`. Step 1 does
not write this blob; the contract still has to name it, because a backup carries those tables.

### 2.4 Room's Kotlin Multiplatform support, at the pins

Pins [R]: Forager `gradle/libs.versions.toml` has `room = "2.8.4"` (`:47`), `ksp = "2.3.12"` (`:55`),
`kotlin = "2.4.21"` (`:9`), `kotlinxCoroutines = "1.11.0"` (`:26`), `agp = "9.3.1"` (`:2`). Forager-iOS `app`
`gradle/libs.versions.toml` has `kotlin = "2.4.21"`, `atomicfu = "0.33.0"`, `okio = "3.18.2"`, Compose Multiplatform
1.12.2, and **no Room, no KSP and no kotlinx-coroutines entry**. Both `shared/build.gradle.kts` files declare `jvm`,
`iosArm64` and `iosSimulatorArm64` and no dependency.

From the maintainers [R-h]:

- Room 2.7.0 (2025-04-09): "Room has been refactored to become a Kotlin Multiplatform (KMP) library. Current supported
  platforms are Android, iOS, JVM (Desktop), native Mac and native Linux."
  `https://developer.android.com/jetpack/androidx/releases/room`. 2.8.4 is dated 2025-11-19; the newest 2.x is 2.8.5
  (2026-09-09), a one-fix release; there is no 2.9.
- **Room 3.0** (`androidx.room3`) is stable since 2026-07-01, newest 3.0.3: "New package, `androidx.room3`. SupportSQLite
  APIs are no longer supported, unless you are using the `androidx.room3:room3-sqlite-wrapper`. All database operations
  are now Coroutine APIs based. Kotlin code generation only. Kotlin Symbol Processing (KSP) is required."
  `https://developer.android.com/jetpack/androidx/releases/room3`. The multiplatform guide
  (`https://developer.android.com/kotlin/multiplatform/room`) and the migrations guide are now written for Room 3.
- Setup, same shape on 2.8.x with `androidx.room` names: the Room Gradle plugin with a schema directory; KSP added per
  target ("You need to add all the targets your app uses"); `@ConstructedBy` with an `expect object … :
  RoomDatabaseConstructor<…>` whose `actual` the compiler generates; on iOS
  `Room.databaseBuilder<AppDatabase>(name = dbFilePath)`; then `setDriver(BundledSQLiteDriver())` and
  `setQueryCoroutineContext(…)`.
- DAOs: "all DAO functions compiled for non-Android platforms need to be `suspend` functions", with `Flow` allowed.
  Forager's already are [C: no DAO function is neither].
- Migrations: `Migration.migrate(connection: SQLiteConnection)` is the common form; `migrate(db: SupportSQLiteDatabase)`
  is Android-only and "is only called when Room is configured without a driver".
  `https://developer.android.com/reference/kotlin/androidx/room/migration/Migration`. `SQLiteConnection.execSQL(sql)`
  exists in `androidx.sqlite` for Android, JVM and native. So each of the 21 bodies changes its parameter and nothing
  else, because each is only `execSQL` (2.1).
- With a driver set on Android, `openHelper` throws ("If a SQLiteDriver is configured with this database"). Forager's
  backup uses `openHelper` at `RoomJournalBackup.kt:150`, `:235`, `:245`, `:319`. Room 2.8.0 added
  `androidx.room:room-sqlite-wrapper` and `RoomDatabase.getSupportWrapper()` for this, Android only.
- Testing: `MigrationTestHelper` in `room-testing` has common, Android and native forms; the native constructor takes a
  schema directory path. How that path is supplied on an iOS simulator is not documented [U].
- The open and validate code is one common class (`RoomConnectionManager.kt` at Room's 2.8.4 commit): it reads and
  writes `PRAGMA user_version` and checks `room_master_table` against the generated identity hash. That a file made on
  Android opens on iOS follows from that [I]; no maintainer page states it [U].
- The bundled SQLite: the driver's build file at Room 2.8.4's commit sets SQLite 3.50.1 with
  `SQLITE_DEFAULT_AUTOVACUUM=1`; the release notes do not state a version [R-h for the source line, I for the artifact].
- KSP 2.3.10's notes deprecate the bare `ksp(...)` configuration in multiplatform projects for per-target ones.
  Nothing specific to Kotlin 2.4 was found in Room's notes (a bounded search, not an absence proof).

### 2.5 What it would take, and the choices

**What "the same schema and the same 21 migrations" requires, whichever library:** (1) the 18 entities compiled so that
the generated identity hash for version 24 is `e8c001f1…`; (2) the 114 statements, unchanged, run in the same order;
(3) `user_version` and `room_master_table` left as Room writes them.

Where it is not obvious, and why I do not pick:

- **Where the entities and migrations live.** This repository's `:shared` compiles only Forager's fetched `shared/`
  (`shared/build.gradle.kts` here, `checkOwnSources`; RECORD -234). One source for both apps means they live in
  Forager's `shared/`. That module has a `jvm` target, not an Android one, and the Android app consumes the `jvm`
  variant (sharing proposal, section 2). **Whether a Room `@Database` generated for a `jvm` target can serve the Android
  app is [U]**: Room's Android and JVM runtimes differ (the Android one carries the SupportSQLite side), and I found no
  page that says. Three shapes, none tried:
  - (a) entities, DAOs, `@Database` and migrations all in Forager's `shared/`, which then needs Room, KSP and probably
    an Android target;
  - (b) only the migration SQL (as plain strings by version) and the exported schema files shared, each app keeping its
    own Room classes, with a gate that this repository's exported `24.json` equals Forager's. The Android side barely
    changes; the entity classes exist twice and the gate is what keeps them the same;
  - (c) SQLDelight on iOS (2.4.1, 2026-10-06, `https://api.github.com/repos/sqldelight/sqldelight/releases`): every
    table, every migration step as a `.sqm` file, the queries, and Room's identity hash copied by hand into
    `room_master_table` on every schema change, or Android refuses the file. Nothing keeps the two in step but people
    [I]. Its stated Kotlin support for 2.4.21 was not found [U].
- **Room 2.8.x or 3.0.x.** Forager is on 2.8.4. iOS could use 2.8.4 too (same generated hash is then most likely [I]).
  Room 3 changes the package and makes `migrate` a `suspend` function; whether Room 3 generates the same identity hash
  from the same entities is [U]. Moving Forager to Room 3 is Forager's decision and its backup code depends on
  SupportSQLite.
- **Bundled or system SQLite on iOS.** Bundled is the documented recommendation and adds a C library to the app; the
  system one needs `-lsqlite3` and has a linking fix that is in androidx.sqlite 2.7, not the 2.6 line that pairs with
  Room 2.8 [R-h].

**Licences, quoted at source** [R-h]: AndroidX (Room, androidx.sqlite) "Apache License / Version 2.0, January 2004"
(`https://raw.githubusercontent.com/androidx/androidx/androidx-main/LICENSE.txt`, the repository's licence; the
artifacts' own POM files were not read). SQLite: "All of the code and documentation in SQLite has been dedicated to the
public domain by the authors." (`https://www.sqlite.org/copyright.html`). SQLDelight: "Apache License / Version 2.0,
January 2004" (`https://raw.githubusercontent.com/sqldelight/sqldelight/master/LICENSE.txt`). KSP: the same
(`https://raw.githubusercontent.com/google/ksp/main/LICENSE`). atomicfu: "Licensed under the Apache License, Version
2.0" (`https://raw.githubusercontent.com/Kotlin/kotlinx-atomicfu/master/LICENSE.txt`). Readings of what these mean for
Forager: inferred, not legal advice.

---

## 3. The fix rule

### 3.1 Where it lives [R]

**Rule 1, live fixes, by provider.** `domain/FixProvider.kt:20-27`: `GPS`, `NETWORK`, `UNKNOWN`; "Only [GPS] may act on
position"; `mayAct` is true for `GPS` alone. `LocationFix.Update.provider` has no default, by the owner's "Must always
say" (`domain/LocationTracker.kt:45-48`, Forager RECORD -558). Android fills it from the platform's provider name
(`location/AndroidLocationTracker.kt:144-148`). Callers of `mayAct` [C: `git grep`]: `LiveFixGate.kt:82`,
`ReturnWatch.kt:314` (arrival), `OffTrackJudge.kt:85`, `BackByWatch.kt:129`, `SundownWatch.kt:230`,
`wayhome/WayHomeOffTrail.kt:67`, `wayhome/WayHomeWatch.kt:165`, `ui/track/TrackRecordingLocationFixes.kt:115` (the
origin waypoint and the way back's starting fix).

**Rule 2, stored points, by timestamp.** `domain/NetworkProviderFix.kt:54`: a point is a network fix when
`timestampEpochMillis % 1000 != 0`. A stored point has no provider column. Applied at
`data/repository/RoomTrackRepository.kt:51` and `:98` (every read of a track), `OffTrackJudge.kt:71` (the path a
return is measured against) and `:85` (a reading with no provider), `RecordingKeptTail.kt:74`,
`wayhome/WayHomeKeptPoints.kt:60`. The file's own comment states the limit: "Second-aligned GPS time is a property of a
device's GNSS stack, not a guarantee" (`:34-38`).

**Accuracy gates beside them.** The recording's ceiling by mode: 30 m, 50 m, 100 m
(`domain/model/TrackRecordingMode.kt:27-29`), a fix with no accuracy passing (`LocationSampler.kt:36-37`). The live
gate: 50 m (`LiveFixGate.kt:78`). Arrival: within the larger of 15 m and twice the fix's accuracy
(`NavigationReadout.kt:69-70`). Off track: further than 40 m plus the fix's accuracy from the path, held 15 s over at
least 3 readings, re-armed after 10 s back on (`OffTrackJudge.kt:8-17`, `:92-99`); "Every figure is provisional".

### 3.2 Its figures, and the tracks it was built from

All from one phone, a Galaxy S22 [R]:

- **The timestamp rule:** four tracks exported on one day, one of them an airplane-mode control
  (`NetworkProviderFix.kt:10-16`; `docs/audits/2026-09-06-starburst-gpx-findings.md` and
  `2026-09-06-timestamp-discriminator-findings.md`, named there, not opened by me). Excluded shares 47, 31, 25 and 0
  per cent (`:91-93`).
- **The provider rule:** Forager RECORD -519 (the owner: "removing reliance on network data, but not total removal of
  collection at all"), -526, -527, -558, on `records-after-173`. The counts are in
  `docs/navigation/2026-10-05-fix-provider-report.md`, item 5, as distinct fixes:

| Capture | GPS fixes | GPS accuracy | Network fixes | Network accuracy | Network at 50 m or better |
|---|---|---|---|---|---|
| Desk, indoors, 2026-10-04 | 1,514 | 18.7 to 267.7 m (222 at 50 m or better) | 252 | 15.2 to 100 m | 5 |
| Walk 1, 2026-10-03 | 648 (607 at 3.79 m) | 3.79 to 9.9 m | 81 | 12.5 to 600 m | 11 |
| Walk 2, 2026-10-03 | 387 (369 at 3.79 m) | 3.79 to 20.1 m | 60 | 16.7 to 500 m | 5 |
| Walk 3, 2026-10-03 | 700 (639 at 3.79 m) | 3.79 to 12.7 m | 93 | 11.6 to 500 m | 83 |

  Walk totals: 1,735 GPS fixes, 1,615 at 3.79 m; 234 network fixes. The timestamp rule disagreed with the provider 4
  times in 1,969 walk fixes: three GPS fixes with milliseconds (reported 8.8, 11.8 and 9.9 m) and one network fix on a
  whole second. The report's own limit: "one phone, one desk session, three walks."

The raw logs are named as `~/Zynergy/device-evidence/`; that folder is not on this machine [R: `ls`], so no
distribution finer than the table could be computed.

### 3.3 What Core Location reports per fix [R-h, Apple]

`CLLocation` (`CL/cllocation`): `coordinate`; `altitude` (above mean sea level) and `ellipsoidalAltitude` (iOS 15);
`horizontalAccuracy`; `verticalAccuracy`; `speed` and `speedAccuracy` (iOS 10); `course` and `courseAccuracy`
(iOS 13.4); `timestamp`; `floor`; `sourceInformation` (iOS 15).

- `horizontalAccuracy`: "The radius of uncertainty for the location, measured in meters. … A negative value indicates
  that the latitude and longitude are invalid." **No confidence level is stated** for it; the "approximately 68
  percent" wording is on `verticalAccuracy` only.
- **No source per fix.** `CLLocationSourceInformation` has two properties, `isSimulatedBySoftware` and
  `isProducedByAccessory`. Apple says only that Core Location uses "Wi-Fi, cellular, and GPS radios" and "selectively
  enables radios". So `FixProvider.GPS` and `NETWORK` have nothing to be filled from.
- `timestamp`: a `Date`, "The time at which this location was determined." Nothing on its resolution.
- Invalid markers: negative `speed`, `course`, `speedAccuracy`, `courseAccuracy`; zero or negative `verticalAccuracy`.
  Android's "not reported" is `null` (`LocationTracker.kt:36-41`), so an iOS tracker maps negative to `null`, and must
  drop a fix whose `horizontalAccuracy` is negative, which has no Android counterpart [I].
- With Precise Location off, fixes are "usually within 1–20 kilometers of the actual location" and arrive "at most a
  few times per hour" (`CL/kcllocationaccuracyreduced`); `accuracyAuthorization` tells the app. Any metre-scale
  threshold refuses all of them, so the app has to say so [I].

### 3.4 How a threshold could be derived from the Android figures

The owner's ruling: "Accuracy threshold (Recommended)" (act on fixes whose reported accuracy is good enough, a threshold
set from the Android rule's own figures).

What the figures give, as arithmetic on the table [C by hand from 3.2; no finer distribution exists here]:

- **At 11.5 m or better:** no network fix in any of the four captures would pass (the best were 11.6 m outdoors and
  15.2 m at the desk; 486 network fixes). At least 1,615 of the 1,735 outdoor GPS fixes pass; how many of the other
  120 (between 3.79 and 20.1 m) pass is not in the report. No desk GPS fix passes (best 18.7 m).
- **At 20.1 m or better:** every outdoor GPS fix passes; some network fixes pass (those between 11.6 and 20.1 m; the
  count is not in the report).
- **At 50 m, the existing live gate:** every outdoor GPS fix passes and 99 of 234 outdoor network fixes pass. That is
  the case RECORD -527 was written to stop.

So the Android populations separate cleanly only below about 11.6 m, and overlap from there to 20.1 m.

**What the figures cannot give** [I, and Forager's `CLAUDE.md` names the failure: "A derived figure carried across a
boundary keeps its authority and loses its provenance"]. They are one Android phone's reported accuracy. Whether an
iPhone reports the same scale is [U]: Apple states no confidence level, the S22's floor of 3.79 m is that phone's own,
and I have no iPhone figure from any source I could cite. A number taken from the table is a starting value for an
iPhone, not a derived one, until iPhone fixes exist to check it against. The simulator cannot supply them (3.5). I
state this as a finding for the owner beside the ruling, which stands as given.

Two places the ruling touches code, both needing a decision, neither made here:

- **How an iOS fix says it may act.** `provider` has no default and `UNKNOWN` "is never a guess". An iOS tracker could
  (a) label a fix `GPS` when its accuracy clears the threshold, with no shared file changed and a label that is not
  true; (b) add a value to `FixProvider` that means "accurate enough, source not reported", which changes
  `FixProvider.kt` and its two `when` sites; or (c) something else. The rule on the owner's "Must always say" is theirs.
- **The stored-point rule on iOS.** If iPhone fixes carry milliseconds [U], then under rule 2 every stored iOS point is
  a "network fix": `RoomTrackRepository` returns an empty track with a large excluded count, `OffTrackJudge`'s path is
  empty and `next` returns "not off track" for ever (`OffTrackJudge.kt:71`, `:86`), and an iOS track restored on Android
  shows "No usable points". Nothing would log it. This is reachable in step 1 (the judge is constructed at
  `ReturnWatch.kt:281` from the kept points). Ways out exist (store only fixes that passed and mark the track's rule;
  a column; a per-platform rule) and each touches the contract of section 2, so it is a stop-and-ask before the
  database is built.

### 3.5 What a simulator can feed, and what that cannot show

[R-h unless marked]

- Xcode's debugger and schemes take a GPX file: "A GPX file may have a series of waypoints using the GPX waypoint (wpt)
  tag but the route (rte) and track (trk) tags are not supported."
  (`https://help.apple.com/xcode/mac/current/en.lproj/dev1b4074150.html`). Android's exports would need converting.
- Test plans replay a GPX "updating the simulated location, elevation, and velocity"
  (`https://developer.apple.com/documentation/xcode/simulating-location-in-tests`); a UI test can set
  `XCUIDevice.shared.location` from a `CLLocation`.
- `simctl` "now supports controlling simulated location, including running scenarios and interpolating between a list
  of waypoints" (Xcode 14 release notes). Its exact flags are in the tool's own help, not on a page [U]; a CI step
  printing `xcrun simctl help location` settles it.
- Whether a GPX file's `<time>` paces the replay: sources conflict (an Apple staff forum reply says one point per
  update; blog posts say times are honoured) [U].
- **What a simulated fix reports for `horizontalAccuracy`, `altitude`, `speed`, the fractional part of `timestamp`, and
  `isSimulatedBySoftware`: found on no page** [U]. This is the first thing a probe would print (section 5, step A).

**Cannot be shown on a simulator, for the fix rule:** what accuracy a real iPhone reports under trees, indoors or at a
cold start; whether its Wi-Fi or cell fixes ever report an accuracy under the threshold; whether its timestamps are
whole seconds; how often fixes arrive when standing still; anything about Precise Location being off in practice. A
simulator shows that the threshold code refuses and accepts the numbers it is fed. It cannot show the threshold is
the right number.

---

## 4. Background recording on iOS

### 4.1 What keeps a recording running with the screen off [R-h, Apple]

- **The background mode.** Enable "Location updates" (the `location` value of `UIBackgroundModes`)
  (`CL/handling-location-updates-in-the-background`).
- **`allowsBackgroundLocationUpdates`** (iOS 9, default false, `CL/cllocationmanager/allowsbackgroundlocationupdates`):
  "When the value of this property is true and you start location updates while the app is in the foreground, Core
  Location configures the system to keep the app running to receive continuous background location updates, and arranges
  to show the background location indicator (blue bar or pill) if needed. Updates continue even if the app subsequently
  enters the background." And: "Setting the value to true but omitting the UIBackgroundModes key and location value in
  your app's Info.plist file is a fatal error that terminates the app."
- **"While Using the App" without "Always".** "If you enable background location updates, an app with When in Use
  authorization continues to run in the background when location services are active"
  (`CL/requesting-authorization-to-use-location-services`). This matches the owner's "Nothing extra (Recommended)".
- **The blue mark is automatic** for When In Use: "For apps with When In Use authorization, the system changes the
  appearance of the status bar when the app uses location services in the background"
  (`CL/cllocationmanager/showsbackgroundlocationindicator`); that property affects only apps with Always. This matches
  "Blue mark now".
- **Automatic pausing must be off.** `pausesLocationUpdatesAutomatically` defaults to true, and "For apps that have
  in-use authorization, a pause to location updates ends access to location changes until the app launches again".
  Left at its default, a walker who stops for lunch could end their own recording with nothing said [I from R-h].
- **If the app is terminated**, "the delivery of new location events stops altogether", and with When In Use the system
  does not relaunch it: "No. The user must launch the app." What a force-quit does is on no current Apple page [U].
  Android's service is `START_STICKY` (`service/TrackRecordingService.kt:155`); iOS has no counterpart under this
  authorisation, so an open track left by a dead process is the case Android's "abandoned track sweep" already handles
  (`ui/track/TrackRecordingLists.kt:49`) [I].
- **The newer route:** `CLBackgroundActivitySession` (iOS 17) "allows a when-in-use authorized app to receive location
  updates", with `CLLocationUpdate.liveUpdates` (17) and `CLServiceSession` (18). Apple does not say the older property
  is deprecated. The app's deployment target is iOS 16.0, marked provisional (`iosApp/project.yml` on `app`), so only
  the `CLLocationManager` route works at that target [R for the target; I for the consequence].
- "Screen off" is not named on any page read; Apple speaks of "background". That a locked screen behaves as background
  is [U] on paper.

### 4.2 What Compose Multiplatform and Kotlin/Native need

- **Info.plist.** No Gradle setting for iOS: "For iOS, you can edit the file directly in your KMP project or register
  schemes using the Xcode GUI" (`https://kotlinlang.org/docs/multiplatform/compose-navigation-deep-links.html`) [R-h].
  Here the file is generated from `iosApp/project.yml`, `info.properties` [R], which today has neither
  `UIBackgroundModes` nor `NSLocationWhenInUseUsageDescription`. The prompt's words are the planner's to draft
  (RECORD -245). Because a missing key is a fatal error, a CI check that the generated plist holds both keys is cheap
  evidence [I].
- **Calling Core Location from Kotlin.** System frameworks are imported as `platform.*`; "Protocols are imported as
  interfaces with a `Protocol` name suffix"; an Objective-C class "can be subclassed with a Kotlin `final` class";
  clashing delegate signatures need `@ObjCSignatureOverride`
  (`https://kotlinlang.org/docs/native-objc-interop.html`) [R-h]. A `CLLocationManager` delegate written in Kotlin
  follows from those rules; the page gives no Core Location example [I]. This repository has not yet called an Apple
  framework's delegate from Kotlin as far as I read (`app/src/iosMain` holds one file) [R].
- **Coroutines.** Not yet a dependency here (2.4). `Dispatchers.Main` on iOS is "backed by Darwin's main queue" [R-h].
  Forager pins 1.11.0.
- **`synchronized`.** `kotlinx.atomicfu.locks` gives `SynchronizedObject` and `synchronized(instance) { }` in common code,
  with the caveat "not recommended to use in libraries that other projects depend on" (atomicfu README) [R-h]. This
  repository already pins atomicfu 0.33.0 for `:brouter` (RECORD -91); Forager's `shared/` has no dependency at all, so
  `ReturnWatch`'s move adds one there. `kotlinx.coroutines.sync.Mutex` is not a drop-in: it suspends, and
  `ReturnWatch`'s functions are not `suspend` [R-h, R].
- **`ViewModel`.** The port map says a multiplatform lifecycle artifact exists; its version and fit with Compose
  Multiplatform 1.12.2 were not checked [U].
- **Compose Multiplatform itself** needs nothing for background location that I found; it is not where the session
  lives [I].

### 4.3 How the timers map

What runs on a timer on Android [R]:

| Timer | Period | Where | Step |
|---|---|---|---|
| Flush kept points to the database | every 20 points or 30 s | `TrackRecordingService.kt:267-272`, `:554-555` | 1 |
| The screen's poll of the stored track | 15 s | `ui/track/TrackRecordingPoller.kt:104`; `TrackRecordingViewModel.kt:854` | 1, screen only |
| The way back's route tick, while returning | 5 s | `TrackRecordingRouteTicks.kt:64`; `TrackRecordingViewModel.kt:857` | 1, screen only |
| Sundown evaluation | 15 s | `TrackRecordingService.kt:273-281`, `:559` | 2 |
| Back by evaluation | 15 s | `TrackRecordingService.kt:282-291`, `:562` | 2 |

**Step 1's alert is not on a timer.** Off track is judged inside `ReturnWatch.onFix` on every raw fix
(`TrackRecordingService.kt:224`, `ReturnWatch.kt:269-295`), and the judge counts time from the readings' own timestamps,
"not a clock" (`OffTrackJudge.kt:66-67`). On iOS it runs whenever a fix is delivered.

**The 15-second watches** are step 2's, but the mapping is already half written on Android: Back by is evaluated on a
fix when its time has come, "not only on the timer, which stalls while the processor sleeps"
(`TrackRecordingService.kt:234-238`, Forager RECORD -797), and sundown once at the first fix (`:228-230`). iOS offers
no time interval for updates, only `distanceFilter` and `desiredAccuracy` [R-h]; about one fix a second is an Apple
staff forum statement, not documentation [R-h, secondary:
`https://developer.apple.com/forums/thread/760242`]. Apple says the app is "kept running" during the session, from
which a 15-second `delay` loop would keep firing [I]; Apple does not say so, and how often fixes arrive for a phone
lying still is [U]. So the careful mapping is: evaluate on each delivered fix when 15 s have passed since the last
evaluation, and keep the timer as a second caller. Whether both are needed cannot be settled on a simulator.

**Battery saver** asks Android for a slower interval (`AndroidLocationTracker.kt:36-40`). iOS has no interval to ask
for, so that switch needs its own iOS meaning [I]; it is a question, not step 1 work.

**Alerts.** Off track is delivered with `overridesSilence = false` (`ReturnWatch.kt:290-293`), so the owner's "Accept
and tell" costs step 1's alert nothing. Only critical alerts pass the silent switch and they "require a special
entitlement issued by Apple" [R-h]. Posting a local notification from a running background session is well supported
by Apple's pages but stated on none [I].

---

## 5. A proposed order of dispatches for step 1

Mine, not a ruling. Smallest safe steps first. Every iOS check below is a simulator check. "Forager half" means a
request to Forager's planner, as the first three shared pieces went; nothing here writes to slayer8366/Forager.

**Before anything is built: four questions only the owner can answer** (3.4, 2.5, 4.1).
Q-a, how an iOS fix says it may act. Q-b, what the stored-point timestamp rule means for iOS points. Q-c, where the
database's classes and migrations live and on which Room line. Q-d, the threshold's starting number, and that it
cannot be checked against an iPhone. Steps A and B below produce facts those answers need, and build nothing kept.

| Step | What it moves or builds | Evidence on the simulator | What the simulator cannot show |
|---|---|---|---|
| **A. Fix probe** (throwaway branch, never merged) | An iOS-only screen that starts Core Location and prints, per fix: accuracy, the timestamp's milliseconds, speed, altitude, both source flags, seconds since the last fix; fed by `simctl` and by a GPX file; foreground, then background. Also prints `xcrun simctl help location`. | The printed lines in CI's log; a count of fixes against the route's points. | Any real value: an iPhone's accuracy, timestamps or rate. It shows only what the simulator invents. |
| **B. Schema probe** (throwaway) | Forager's 18 entities and DAOs fetched at a pinned commit, compiled by Room for the simulator target; schema exported; the 114 statements run from schema 4 to 24. | The exported identity hash equals `e8c001f1…`; `MigrationTestHelper` validates each step; Kotlin 2.4.21 with KSP builds for iOS at all. | Opening a database file written by a real Android phone (needs a file supplied without positions); the file's protection while an iPhone is locked [U]. |
| **C. Leaves** (Forager half, then the pin here) | Layers 0 to 2 of 1.4: the models, `GeoDistance` (18 `Math` calls), `LocationSampler`, `NetworkProviderFix`, `TrackRepository`. | The moved tests green on the JVM and the simulator, by the sharing proposal's standard; `GeoDistance`'s results compared between the two, as CivilTwilight's are being. | Whether trigonometry on a real iPhone's processor equals the simulator's. |
| **D. The fix rule and the judge** (after Q-a, Q-b) | `FixProvider`, `LocationTracker`, `LiveFixGate`, `NavigationReadout`, `OffTrackJudge`, `ComputeReturnToStartUseCase`, with whatever Q-a and Q-b decide. | Their tests on both; a test that an iOS-shaped fix (accuracy only, milliseconds present) is judged as Q-a and Q-b say. | That the threshold suits a real iPhone. |
| **E. `ReturnWatch`** | The split of F-A; `synchronized` replaced; its five test files. | The tests on both, the two-caller ones included. | A real race between the main thread and a location callback on a phone. |
| **F. The way back** | Layers 7 and 8: `PathHome`, `TrackSelfJoin` (priority queue), `RouteHome`, `ReturnWalkingTime` and the rest. | Tests on both; one stored walk replayed (a fixture without positions in the repository's text) giving the same route on both. | Nothing new; it is pure. |
| **G. The iOS location adapter** (iOS only) | A Core Location `LocationTracker`; the two plist keys; `pausesLocationUpdatesAutomatically` off; a CI check of the generated plist. | A `simctl` route produces `LocationFix.Update`s in order; denied permission produces `PermissionDenied` once and completes; the app sent to the background keeps receiving for some minutes, by timestamps in the log. | A locked iPhone for hours; the system ending the app under memory pressure; heat; battery; the real prompt; whether the blue mark shows as documented; a force-quit. |
| **H. The iOS database** (after Q-c) | The database on iOS; `RoomTrackRepository` and the waypoint repository over it. | The exported schema equals Android's file; points written and read back; an Android-made database fixture opens. | Writes while a real phone is locked; storage running out. |
| **I. The recording session** | The loop taken out of `TrackRecordingService` as a shared class (a Forager half that also changes Android's service), and its iOS holder. | A simulated walk of known length stores the points the sampler should keep (a count computed beforehand); stop writes the end; a second start is refused. | Recording across a real lock; the abandoned-track case after a real kill. |
| **J. The screen** (with the designer) | The ViewModel's step 1 parts and the Record, Stop and Return controls on the map. | Screenshots; a touch test at screen positions on each control (Forager's rule on semantic clicks); the line reaching the dot. | One-handed use, glare, gloves; the cut-out and home bar on a real phone. |
| **K. Off track, end to end** | The alert delivered on iOS ("Accept and tell"). | A GPX route that leaves the walked path by more than the limit for more than the hold raises one alert and no second; back on the path re-arms; arrival ends the return. | Whether the alert is heard or felt in a pocket; delivery with the phone silenced or in a Focus; a real stray under trees. |

C to F do not depend on G and H and could run beside them. The designer's warning carried in RECORD -244 applies to
this whole list: the simulator checks least exactly what G, I and K exist for.

---

## What could not be determined

1. What an iPhone reports: accuracy outdoors, under trees and indoors; whether its timestamps are whole seconds;
   how often fixes come when still. No iPhone, and no citable figures found.
2. What the simulator reports for accuracy, altitude, speed, timestamp milliseconds and `isSimulatedBySoftware`; the
   exact `simctl location` flags; whether GPX `<time>` is honoured. Step A answers these.
3. Whether Room 2.8.4 or 3.0.x with KSP 2.3.12 and Kotlin 2.4.21 builds for the iOS targets, and gives the same
   identity hash from the same entities. Step B answers this. Nothing was compiled.
4. Whether a Room database declared in a `jvm`-target module can serve the Android app.
5. Whether a database file made by Android's SQLite opens unchanged under the bundled SQLite on iOS and the reverse.
   Inferred yes from the shared open code and SQLite's file format; no page states it.
6. The distribution of the S22's GPS accuracies between 3.79 and 20.1 m, and of network accuracies under 20.1 m: the
   device logs are not on this machine.
7. What iOS does to the session on a force-quit; whether a locked screen is "background" in Apple's sense; whether
   timers fire through a long background session.
8. The tests of the move set: their JVM-only APIs and the names Kotlin/Native refuses. Not read.
9. The lifecycle `ViewModel` artifact's version for Compose Multiplatform 1.12.2.
10. The oldest schema version a real backup can carry (the migrations start at 3; which version first shipped backup
    was not traced).

## Disclosures

- **Premises in the dispatch, checked.** "Said to be 860 lines and to need splitting first": 860 is right; it has
  already been split once into 12 helper files (commit 7629d5874 and the "UI split Phase 2.7" comments), so "needs
  splitting" now means by dependency. "The 21 migrations": right. "The track byte layout" as part of recording: it is
  not; see 2.3. "Forager's 15-second watches" under step 1: they are step 2's; step 1's alert is fix-driven.
- **Helper sessions.** The Apple, Room, SQLDelight, Kotlin and licence pages were read by two helper sessions I briefed,
  not by me; their quotes are marked [R-h] and I did not re-open the pages. Their own unverified items are carried as
  [U] here.
- **Slips.** Fifteen line citations in the report as first pushed (`8938927`) were wrong against a `grep` of the files:
  most by one to eight lines, and the service's four constants by far more, because I had cited offsets into an excerpt.
  They are corrected in the commit after it; that first push went out uncorrected because the correcting script failed
  on one pattern and the commit ran anyway. Citations I did not re-check should be read as "near". My first branch-and-commit command failed on an unrelated `git rev-parse` line and wrote nothing; it was
  rerun as written.  The `Math` count in `GeoDistance.kt`
  is 19 by one pattern and 18 by name (13, 4 and 1); one hit is unclassed and I did not chase it.
- **Decided beyond scope:** nothing. Where a choice appeared (F-A, 2.5, 3.4) it is listed for the planner or the owner.
- **Not done:** no compile, no simulator run, no test read, no page of Android's `Location.getAccuracy` documentation
  (so what confidence the S22's figure claims is also [U]).

## Evidence folder

`docs/research/2026-12-02-step1-evidence/`: `00-method-and-predictions.md`; `closure.py` with `closure-*.txt` (eight
seeds); `jvmscan.py` with `jvmscan-domain-seeds.txt` and `jvmscan-viewmodel.txt`; `order.py` with
`order-domain-walked-track.txt`. The scripts read a Forager checkout given as an argument and hold no positions.
