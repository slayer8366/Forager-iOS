# Port map, slice `platform`: everything in the app package that is neither `domain` nor `ui`

Researcher's file under the brief `docs/research/2026-11-28-port-map/BRIEF.md` (RECORD -216), read-only. The owner,
verbatim, as the brief quotes it: "Go ahead and begin port preparations for the entire Forager repo". The brief reads
"preparations" as read-only work; that reading is the planner's, and this file follows it.

**Source.** `/home/user/forager-export-f29db48`, an export of slayer8366/Forager `pre-main` at `f29db48`, read only.
App package: `app/src/main/java/com/zynergylabs/forager/app/`. All paths below are relative to that package unless they
start with `app/` or a top-level directory name.

**Slice.** The directories `alert`, `data`, `export`, `importgpx`, `location`, `map`, `net`, `photo`, `routing`,
`sensor`, `service`, and the 8 Kotlin files directly in the package. The tests that cover them are counted in part 5.
The non-Kotlin parts of the repository are in part 8.

**Scope kept.** I did not open the export's `docs/`, `prompts/` or top-level documents. In `scripts`, `tools`,
`server`, `map-style`, `data` and `third_party` I read file names and the first comment line of a few files only.

## 1. Every Kotlin file in the slice

**How the table was made.** A Python script (`inv.py`, run with `python3 -I` from the scratchpad, not committed)
walks the slice and, for each file, reads three things. The first is its `import` lines, grouped into families:
`java.*` by two segments, with `java.util` split by class; `android.*` by two segments, with `android.util.Log` on its
own; `androidx.*` by two segments, and `androidx.compose.*` by three; third-party packages by their root. Anything
under `kotlin.` or `kotlinx.` counts as common, except `kotlin.jvm`, `kotlin.concurrent` (apart from `Volatile` and
atomics), `kotlin.io`, `kotlin.reflect.full`, `kotlin.system` and `kotlinx.coroutines.android/guava/test`. The second
is the imports from the app's own packages. The third is a scan of the file's body, with comments removed, for
JVM-only or Android-only uses that need no import line: `String.format`, `System.`, `Thread`, `synchronized`,
`@Volatile`, `@Jvm*`, `Math.`, `Charsets`, `R.`, fully qualified `java.`/`android.` names, `.use {`, and the
`IOException` family. The script lists the files and imports. The class and the notes in each row are mine.

**How far each file was read.** I read every file after a second script (`strip.py`) had removed its comments,
imports and blank lines. That leaves 11,026 code lines out of 20,571 (counted by the same script). `read` means I read the whole of that code. `partial` means I read parts of it and searched the rest for
platform calls, without reading it line by line. 62 files are `partial`. No class was assigned from imports alone,
so no row is marked `(imports only)`. Every `partial` row is still a reading of the file's code, not of its imports
alone, but a `partial` class has less behind it than a `read` one.

**The class column.** S0 means shared as it is. S1 means shared after the named replacements. IF means the file
splits behind an interface the project owns. IOS means it is rewritten for iOS. UI means a Compose interface file. NO
means it is not ported. A NO row for the camera rests on the owner's ruling: "The camera with RAW and DNG: 'Out of the
first release (Recommended)'", with the option text "Finds on iOS carry imported photos only at first" (Forager-iOS
`RECORD.md:5856-5857`, entry 2026-10-28-153). Where a file has no camera import but can be reached only from the
camera, the note gives the caller that shows this.

**The "blocking imports" column** comes from the file's own import lines. The number in brackets is how many import
lines it has in that family. A file whose only non-common reference is an app type (for example a Room DAO) shows
`none` there and names the dependency in its notes.

| # | Path | Lines | Class | Read | Blocking imports (import lines) | JVM-only uses in the body | Notes |
|---|---|---|---|---|---|---|---|
| 1 | `AppContainer.kt` | 637 | IF | partial | `android.content` (1); `android.util.Log` (1); `androidx.core` (1); `java.io` (1) | `inline java./android.` | the composition root: about 200 lines of domain use-case wiring that is plain Kotlin, around Android constructors (Context, filesDir/cacheDir/getDatabasePath, PackageInfoCompat version code, WorkManager.getInstance, Log.w as the ErrorLog, Room/DataStore builders, every Android* provider). Splits into a shared container taking a platform-supplied set of providers |
| 2 | `AvailabilityViewModelFactory.kt` | 78 | S0 | read | none | none | no platform import; wires AppContainer into ui AvailabilityViewModel, so it moves with the container and that ViewModel |
| 3 | `BackupViewModelFactory.kt` | 50 | S0 | read | none | none | no platform import; wires AppContainer into ui BackupViewModel |
| 4 | `CartographyViewModelFactory.kt` | 21 | S0 | read | none | none | no platform import; wires AppContainer into ui CartographyViewModel |
| 5 | `ForagerApplication.kt` | 118 | IOS | read | `android.app` (1); `android.util.Log` (1) | `System.*` | android.app.Application.onCreate: builds AppContainer, initialises MapLibre, sweeps orphaned captures and stale GPX exports, cancels stale alerts; also the WorkManager dependency provider. iOS: the app delegate / App init |
| 6 | `MainActivity.kt` | 785 | UI | partial | `android.Manifest` (1); `android.content` (1); `android.os` (2); `android.util.Log` (1); `androidx.activity` (6); `androidx.compose.foundation` (1); `androidx.compose.runtime` (7); `androidx.core` (1); `androidx.lifecycle` (5) | `inline java./android.`, `R.` | Android-only pieces: androidx.activity (ComponentActivity, viewModels, registerForActivityResult for location and POST_NOTIFICATIONS, enableEdgeToEdge with SystemBarStyle), lifecycle observer for foreground/background, Intent handling (onNewIntent, backup and GPX extras), ContextCompat.startForegroundService for TrackRecordingService, getString(R.string). The setContent tree itself is Compose (foundation, runtime) and composes ui screens |
| 7 | `MushroomLogViewModelFactory.kt` | 53 | S0 | read | none | none | no platform import; wires AppContainer into ui MushroomLogViewModel |
| 8 | `TrackRecordingViewModelFactory.kt` | 42 | IF | read | `android.content` (1) | `inline java./android.`, `R.` | wiring is plain; Context.getString(R.string.track_recording_already_recording) and android.text.format.DateFormat.is24HourFormat are platform-supplied values |
| 9 | `alert/AndroidAlertAudibility.kt` | 48 | IOS | read | `android.app` (1); `android.content` (1); `android.media` (1); `android.util.Log` (1); `androidx.core` (1) | none | AudioManager ringer mode, NotificationManager interruption filter, NotificationManagerCompat; implements domain AlertAudibility |
| 10 | `alert/AndroidAlertDelivery.kt` | 488 | IOS | read | `android.Manifest` (1); `android.app` (3); `android.content` (3); `android.media` (1); `android.os` (5); `android.text` (1); `android.util.Log` (1); `androidx.core` (3); `java.util.Date` (1) | `.format(`, `R.` | NotificationChannel/NotificationCompat posting, Vibrator/VibratorManager with alarm usage, PendingIntent.getService actions, DateFormat; implements domain AlertDelivery. Pure helpers inside (formatWalkDuration, vibrationPatternFor) could move to shared |
| 11 | `alert/AndroidBackgroundRunCheck.kt` | 28 | IOS | read | `android.app` (1); `android.content` (1); `android.os` (1) | none | ActivityManager.isBackgroundRestricted; implements domain BackgroundRunCheck (iOS reading would be Background App Refresh status, unverified) |
| 12 | `alert/AndroidDoNotDisturbSource.kt` | 31 | IOS | read | `android.app` (1); `android.content` (1); `android.util.Log` (1) | none | NotificationManager.currentInterruptionFilter; implements domain DoNotDisturbSource. No public iOS API reads Focus state generally (unverified) |
| 13 | `alert/AndroidWakeUpAlarms.kt` | 108 | IOS | read | `android.app` (2); `android.content` (3); `android.util.Log` (1) | none | AlarmManager.setAndAllowWhileIdle + BroadcastReceiver goAsync; implements domain WakeUpAlarms. iOS has no app wake-up alarm; nearest is a scheduled local notification (unverified) |
| 14 | `data/backup/AndroidBackupNotifier.kt` | 123 | IOS | read | `android.Manifest` (1); `android.app` (3); `android.content` (4); `android.os` (1); `androidx.core` (3); `androidx.work` (3) | `R.` | backup notification channel, POST_NOTIFICATIONS check, PendingIntent to MainActivity's backup section, BackupRetryReceiver enqueuing a WorkManager OneTimeWorkRequest; implements domain BackupNotifier |
| 15 | `data/backup/BackupArchive.kt` | 200 | S1 | partial | `java.io` (4); `java.security` (1); `java.util.zip` (4); `org.json` (2) | `.format(`, `Charsets`, `.use{` | the backup zip: java.util.zip ZipInputStream/ZipOutputStream, java.security.MessageDigest SHA-256, org.json manifest, java.io streams. Needs a common zip, a common SHA-256 and kotlinx.serialization in place of org.json |
| 16 | `data/backup/ContentResolverBackupFiles.kt` | 88 | IOS | read | `android.content` (2); `android.provider` (2); `android.util.Log` (1); `androidx.core` (1); `java.io` (4) | `.use{`, `JVM exception types` | Storage Access Framework: ContentResolver streams, OpenableColumns.SIZE, DocumentsContract create/delete in a tree, takePersistableUriPermission; implements domain BackupFiles. iOS: a document picker with security-scoped bookmarks (unverified) |
| 17 | `data/backup/JournalTables.kt` | 106 | S0 | read | none | none | the table specs the backup copies (names, keys, owners, soft links); plain Kotlin |
| 18 | `data/backup/PhotoFileJournal.kt` | 66 | S1 | read | `java.io` (1); `java.util.UUID` (1) | none | places restored photo files with set-aside and rollback; java.io.File rename/copy and java.util.UUID |
| 19 | `data/backup/RegionMatch.kt` | 26 | S0 | read | none | none | same-region test through the domain GeoDistance |
| 20 | `data/backup/RoomJournalBackup.kt` | 531 | IF | partial | `android.content` (2); `android.database` (2); `java.io` (3); `java.util.UUID` (1) | `inline java./android.`, `.use{` | the backup and restore engine: WAL checkpoint and a snapshot copy of forager.db, a scratch database migrated through ForagerDatabase.openForRestore(Context, path), row copy and merge over SupportSQLiteDatabase, android.database.sqlite.SQLiteDatabase, Cursor and ContentValues, openHelper and runInTransaction. The merge/replace rules are shareable over a SQLite driver; every SQL call changes API |
| 21 | `data/backup/ScheduledBackup.kt` | 96 | IOS | read | `android.content` (1); `android.util.Log` (1); `androidx.work` (5); `java.util.concurrent` (1) | `@Jvm*` | WorkManager CoroutineWorker and PeriodicWorkRequest (daily, weekly, monthly) with a dependency provider on the Application; implements domain BackupScheduler. iOS: BGTaskScheduler or manual only (plan owner question 3) |
| 22 | `data/dropoffmap/DropOffMapFetch.kt` | 266 | S1 | partial | `java.io` (1); `java.util.concurrent` (2); `okhttp3` (2) | `System.*`, `synchronized`, `.use{`, `JVM exception types` | tile pass with a coroutine Semaphore; blockers OkHttp blocking calls, java.util.concurrent.atomic AtomicInteger/AtomicReference, System.nanoTime, synchronized, java.io.IOException |
| 23 | `data/dropoffmap/DropOffMapLimits.kt` | 37 | S0 | read | none | none | constants |
| 24 | `data/dropoffmap/DropOffMapStore.kt` | 206 | S1 | partial | `java.io` (3); `java.util.concurrent` (1); `java.util.zip` (2) | `System.*`, `.use{`, `JVM exception types` | per-region gzip tile folder; java.io.File/FileOutputStream, java.util.zip GZIPInputStream/GZIPOutputStream, ConcurrentHashMap, System.nanoTime. Needs a common gzip (none in the Kotlin common library) |
| 25 | `data/dropoffmap/RegionDropOffMaps.kt` | 79 | S1 | partial | `java.io` (2); `okhttp3` (1) | none | interface plus local implementation; java.io.File/IOException and okhttp3.OkHttpClient in create() |
| 26 | `data/local/CachedSearchDao.kt` | 64 | S1 | partial | `androidx.room` (5) | none | Room DAO: androidx.room annotations; every function is suspend or returns Flow (counted by grep), which is the shape Room requires off Android, by my reading |
| 27 | `data/local/CachedSearchEntity.kt` | 85 | S1 | partial | `androidx.room` (2) | none | Room entity: androidx.room annotations (Entity, PrimaryKey, Index, ColumnInfo). Room has a Kotlin Multiplatform line (2.7 and later, per my knowledge; version not checked here) |
| 28 | `data/local/CachedSearchPayload.kt` | 92 | S0 | read | none | none | kotlinx.serialization JSON of cached search entries; no platform import |
| 29 | `data/local/CartographyEntryDao.kt` | 252 | S1 | partial | `androidx.room` (5) | none | Room DAO: androidx.room annotations; every function is suspend or returns Flow (counted by grep), which is the shape Room requires off Android, by my reading |
| 30 | `data/local/CartographyEntryEntity.kt` | 202 | S1 | partial | `androidx.room` (3) | none | Room entity: androidx.room annotations (Entity, PrimaryKey, Index, ColumnInfo). Room has a Kotlin Multiplatform line (2.7 and later, per my knowledge; version not checked here) |
| 31 | `data/local/ForagerDatabase.kt` | 289 | S1 | partial | `android.content` (1); `androidx.room` (3) | none | @Database with 18 entities, version 24 (ForagerDatabase.kt:219), 21 migrations (3 to 24, ALL_MIGRATIONS at :279). Blockers: Room.databaseBuilder(Context, Class.java, name) and BuildConfig.DEBUG for the debug-only destructive fallback. Off Android, Room's builder takes a file path and a SQLite driver instead of a Context (my reading) |
| 32 | `data/local/LogPhotoEntity.kt` | 58 | S1 | partial | `androidx.room` (3) | none | Room entity: androidx.room annotations (Entity, PrimaryKey, Index, ColumnInfo). Room has a Kotlin Multiplatform line (2.7 and later, per my knowledge; version not checked here) |
| 33 | `data/local/MigrationRouteTrips.kt` | 84 | S1 | partial | `androidx.room` (1); `androidx.sqlite` (1) | none | migrations 22 to 23 and 23 to 24 on SupportSQLiteDatabase, as Migrations.kt |
| 34 | `data/local/Migrations.kt` | 1266 | S1 | partial | `androidx.room` (1); `androidx.sqlite` (1) | none | 19 migrations (3 to 22), 104 db.execSQL calls on androidx.sqlite.db.SupportSQLiteDatabase. Room's multiplatform migrations take an SQLiteConnection (my reading, unverified), so every migrate body changes its receiver; the SQL strings themselves carry over |
| 35 | `data/local/MushroomLogDao.kt` | 145 | S1 | partial | `androidx.room` (5) | none | Room DAO: androidx.room annotations; every function is suspend or returns Flow (counted by grep), which is the shape Room requires off Android, by my reading |
| 36 | `data/local/MushroomLogEntryEntity.kt` | 185 | S1 | partial | `androidx.room` (3) | none | Room entity: androidx.room annotations (Entity, PrimaryKey, Index, ColumnInfo). Room has a Kotlin Multiplatform line (2.7 and later, per my knowledge; version not checked here) |
| 37 | `data/local/OfflineRegionDao.kt` | 35 | S1 | partial | `androidx.room` (4) | none | Room DAO: androidx.room annotations; every function is suspend or returns Flow (counted by grep), which is the shape Room requires off Android, by my reading |
| 38 | `data/local/OfflineRegionEntity.kt` | 47 | S1 | partial | `androidx.room` (4) | none | Room entity: androidx.room annotations (Entity, PrimaryKey, Index, ColumnInfo). Room has a Kotlin Multiplatform line (2.7 and later, per my knowledge; version not checked here) |
| 39 | `data/local/PlannedTripDao.kt` | 20 | S1 | partial | `androidx.room` (5) | none | Room DAO: androidx.room annotations; every function is suspend or returns Flow (counted by grep), which is the shape Room requires off Android, by my reading |
| 40 | `data/local/PlannedTripEntity.kt` | 24 | S1 | partial | `androidx.room` (2) | none | Room entity: androidx.room annotations (Entity, PrimaryKey, Index, ColumnInfo). Room has a Kotlin Multiplatform line (2.7 and later, per my knowledge; version not checked here) |
| 41 | `data/local/PlannedTripRouteDao.kt` | 95 | S1 | partial | `androidx.room` (5) | none | Room DAO: androidx.room annotations; every function is suspend or returns Flow (counted by grep), which is the shape Room requires off Android, by my reading |
| 42 | `data/local/PlannedTripRouteEntities.kt` | 56 | S1 | partial | `androidx.room` (2) | none | Room entity: androidx.room annotations (Entity, PrimaryKey, Index, ColumnInfo). Room has a Kotlin Multiplatform line (2.7 and later, per my knowledge; version not checked here) |
| 43 | `data/local/TrackDao.kt` | 100 | S1 | partial | `androidx.room` (5) | none | Room DAO: androidx.room annotations; every function is suspend or returns Flow (counted by grep), which is the shape Room requires off Android, by my reading |
| 44 | `data/local/TrackEntity.kt` | 41 | S1 | read | `androidx.room` (4) | none | Room entity: androidx.room annotations (Entity, PrimaryKey, Index, ColumnInfo). Room has a Kotlin Multiplatform line (2.7 and later, per my knowledge; version not checked here) |
| 45 | `data/local/TrackPointEntity.kt` | 44 | S1 | partial | `androidx.room` (3) | none | Room entity: androidx.room annotations (Entity, PrimaryKey, Index, ColumnInfo). Room has a Kotlin Multiplatform line (2.7 and later, per my knowledge; version not checked here) |
| 46 | `data/local/WaypointDao.kt` | 55 | S1 | partial | `androidx.room` (4) | none | Room DAO: androidx.room annotations; every function is suspend or returns Flow (counted by grep), which is the shape Room requires off Android, by my reading |
| 47 | `data/local/WaypointEntity.kt` | 35 | S1 | partial | `androidx.room` (3) | none | Room entity: androidx.room annotations (Entity, PrimaryKey, Index, ColumnInfo). Room has a Kotlin Multiplatform line (2.7 and later, per my knowledge; version not checked here) |
| 48 | `data/local/fungiindex/FungiIndexDao.kt` | 56 | S1 | partial | `androidx.room` (4) | none | Room DAO: androidx.room annotations; every function is suspend or returns Flow (counted by grep), which is the shape Room requires off Android, by my reading |
| 49 | `data/local/fungiindex/FungiIndexDatabase.kt` | 54 | S1 | read | `android.content` (1); `androidx.room` (3) | none | @Database version 1, exportSchema false, opened with createFromAsset("databases/fungi_index.db"). Blockers: Context and createFromAsset, which does not exist off Android (plan section 3 owner question 2) |
| 50 | `data/local/fungiindex/FungiTaxonEntity.kt` | 24 | S1 | partial | `androidx.room` (2) | none | Room entity: androidx.room annotations (Entity, PrimaryKey, Index, ColumnInfo). Room has a Kotlin Multiplatform line (2.7 and later, per my knowledge; version not checked here) |
| 51 | `data/local/fungiindex/FungiTaxonNameEntity.kt` | 37 | S1 | partial | `androidx.room` (5) | none | Room entity: androidx.room annotations (Entity, PrimaryKey, Index, ColumnInfo). Room has a Kotlin Multiplatform line (2.7 and later, per my knowledge; version not checked here) |
| 52 | `data/mapdetail/TileDetailCache.kt` | 26 | S1 | read | none | `synchronized` | a bounded LRU answer cache: LinkedHashMap(16, 0.75f, true) with removeEldestEntry (an access-order map, JVM-only) guarded by @Synchronized; needs a small common LRU |
| 53 | `data/mapdetail/WorkerTrailMapDetail.kt` | 176 | S1 | partial | `java.io` (1); `java.util.concurrent` (3); `okhttp3` (3) | `.use{`, `Volatile`, `JVM exception types` | checks Trail Map detail by fetching tiles; OkHttp Call/Request, java.util.concurrent ConcurrentHashMap/ConcurrentLinkedQueue/AtomicInteger, @Volatile, coroutine Semaphore |
| 54 | `data/raw/DngCheck.kt` | 97 | NO | partial | `java.io` (1) | `Charsets` | camera RAW, out of the first release (RECORD -153); reached only through ForagerDngWriter from photo/RawShotSaver. java.io.File and Charsets |
| 55 | `data/raw/DngFileWriter.kt` | 336 | NO | partial | `java.io` (4); `java.nio` (2) | `Math.`, `Charsets`, `.use{` | camera RAW, out of the first release (RECORD -153); TIFF/DNG writer over java.nio.ByteBuffer/ByteOrder and java.io streams |
| 56 | `data/raw/DngImageLimits.kt` | 80 | NO | partial | none | none | camera RAW, out of the first release (RECORD -153); no platform import, would be S0 |
| 57 | `data/raw/ForagerDngWriter.kt` | 75 | NO | partial | `java.io` (1) | none | camera RAW, out of the first release (RECORD -153); java.io.File |
| 58 | `data/raw/LosslessJpegEncoder.kt` | 237 | NO | partial | `java.io` (1) | none | camera RAW, out of the first release (RECORD -153); lossless-JPEG tile encoder over ByteArrayOutputStream |
| 59 | `data/raw/TiffReader.kt` | 195 | NO | partial | `java.io` (2); `java.nio` (2) | `Charsets`, `.use{` | camera RAW, out of the first release (RECORD -153); used only by DngCheck. java.io and java.nio |
| 60 | `data/remote/ApiClients.kt` | 52 | S1 | read | `com.jakewharton` (1); `java.util.concurrent` (1); `okhttp3` (3); `retrofit2` (1) | none | OkHttp client (User-Agent, 15 s timeouts, debug logging interceptor) and Retrofit with the kotlinx-serialization converter (com.jakewharton). Replace with a Ktor HttpClient; java.util.concurrent.TimeUnit |
| 61 | `data/remote/INaturalistApi.kt` | 57 | S1 | read | `retrofit2` (2) | none | Retrofit @GET/@Query interface (retrofit2.http); becomes Ktor calls with the same parameters |
| 62 | `data/remote/INaturalistClient.kt` | 12 | S1 | read | none | none | no flagged import; builds the Retrofit API from a Class token (INaturalistApi::class.java), so it changes with ApiClients |
| 63 | `data/remote/OpenMeteoApi.kt` | 49 | S1 | read | `retrofit2` (2) | none | Retrofit @GET/@Query interface (retrofit2.http) |
| 64 | `data/remote/OpenMeteoArchiveApi.kt` | 36 | S1 | read | `retrofit2` (2) | none | Retrofit @GET/@Query interface (retrofit2.http) |
| 65 | `data/remote/OpenMeteoArchiveClient.kt` | 17 | S1 | read | none | none | no flagged import; builds the Retrofit API from a Class token, changes with ApiClients |
| 66 | `data/remote/OpenMeteoClient.kt` | 12 | S1 | read | none | none | no flagged import; builds the Retrofit API from a Class token, changes with ApiClients |
| 67 | `data/remote/dto/HistoricalPrecipitationResponseDto.kt` | 33 | S0 | read | none | none | kotlinx.serialization DTOs |
| 68 | `data/remote/dto/ObservationsResponseDto.kt` | 67 | S0 | read | none | none | kotlinx.serialization DTOs |
| 69 | `data/remote/dto/PrecipitationResponseDto.kt` | 88 | S0 | partial | none | none | kotlinx.serialization DTOs |
| 70 | `data/remote/dto/SpeciesCountsResponseDto.kt` | 40 | S0 | read | none | none | kotlinx.serialization DTOs |
| 71 | `data/repository/BasemapKeyTrailStreetMigration.kt` | 52 | S1 | read | `android.util.Log` (1); `androidx.datastore` (4) | none | a DataStore DataMigration renaming stored basemap keys; blockers androidx.datastore (multiplatform from 1.1, my knowledge, version not checked) and android.util.Log as the default logger |
| 72 | `data/repository/DataStoreAppThemePreferenceRepository.kt` | 61 | S1 | partial | `android.content` (1); `androidx.datastore` (4) | none | DataStore preferences through settingsDataStore(Context); blockers android.content.Context and androidx.datastore |
| 73 | `data/repository/DataStoreBackupSchedulePreferences.kt` | 114 | S1 | partial | `android.content` (1); `androidx.datastore` (4) | none | DataStore preferences for the scheduled backup; blockers Context and androidx.datastore. Whether iOS has a scheduled backup at all is plan owner question 3 |
| 74 | `data/repository/DataStoreBatterySaverPreferenceRepository.kt` | 60 | S1 | partial | `android.content` (1); `androidx.datastore` (2) | none | DataStore preferences; blockers Context and androidx.datastore |
| 75 | `data/repository/DataStoreCameraFormatRepository.kt` | 46 | NO | partial | `android.content` (1); `androidx.datastore` (2) | none | the camera's JPG/RAW choice; camera out of the first release (RECORD -153). Would be S1 (Context, androidx.datastore) |
| 76 | `data/repository/DataStoreCameraGridModeRepository.kt` | 49 | NO | partial | `android.content` (1); `androidx.datastore` (3) | none | the camera's grid overlay choice; camera out of the first release (RECORD -153). Would be S1 |
| 77 | `data/repository/DataStoreMapPreferencesRepository.kt` | 235 | S1 | partial | `android.content` (1); `androidx.datastore` (7) | none | the map's many DataStore keys (fullscreen, layers, basemap, icon cluster side/height, crowded icons, waypoint names) and the basemap migration; blockers Context and androidx.datastore |
| 78 | `data/repository/DataStoreOffTrackReminderPreferenceRepository.kt` | 83 | S1 | partial | `android.content` (1); `androidx.datastore` (3) | `Volatile` | DataStore preferences with a @Volatile cache; blockers Context, androidx.datastore, @Volatile (kotlin.concurrent.Volatile in common) |
| 79 | `data/repository/DataStorePhotoLocationPreferenceRepository.kt` | 41 | S1 | partial | `android.content` (1); `androidx.datastore` (3) | none | DataStore preferences; blockers Context and androidx.datastore |
| 80 | `data/repository/DataStoreSundownPreferencesRepository.kt` | 68 | S1 | read | `android.content` (1); `androidx.datastore` (4) | none | DataStore preferences; blockers Context, androidx.datastore, Dispatchers.IO |
| 81 | `data/repository/DataStoreUnitSystemPreferenceRepository.kt` | 61 | S1 | partial | `android.content` (1); `android.util.Log` (1); `androidx.datastore` (3) | none | DataStore preferences with a legacy-unit migration; blockers Context, androidx.datastore, android.util.Log |
| 82 | `data/repository/DataStoreWaypointNavigationRepository.kt` | 90 | S1 | partial | `android.content` (1); `androidx.datastore` (4) | none | DataStore preferences; blockers Context and androidx.datastore |
| 83 | `data/repository/INaturalistMushroomRepository.kt` | 155 | S1 | partial | `java.time` (2) | none | maps the Retrofit INaturalistApi DTOs into domain models; blockers java.time.LocalDate/DateTimeParseException, and the Retrofit interface it calls (data/remote) |
| 84 | `data/repository/LocalFungiIndexRepository.kt` | 70 | S0 | read | none | none | no platform import; searches the fungi index through the Room FungiIndexDao, so it moves with that database |
| 85 | `data/repository/OpenMeteoHistoricalWeatherProvider.kt` | 76 | S1 | partial | `java.time` (2) | none | java.time.LocalDate and DateTimeFormatter; calls the Retrofit OpenMeteoArchiveApi |
| 86 | `data/repository/OpenMeteoWeatherProvider.kt` | 341 | S1 | partial | `java.time` (3) | none | java.time Clock, LocalDate, ZoneOffset through the forecast parsing; calls the Retrofit OpenMeteoApi |
| 87 | `data/repository/RoomCartographyEntryRepository.kt` | 179 | S1 | partial | `java.time` (1) | none | java.time.LocalDate.parse on stored dates; Room DAO |
| 88 | `data/repository/RoomEntryReferenceCountSource.kt` | 21 | S0 | read | none | none | maps Room Flow rows to maps; moves with the database |
| 89 | `data/repository/RoomKeptTrackPathRepository.kt` | 19 | S0 | read | none | none | no platform import; Room DAO and the domain TrackPathCodec |
| 90 | `data/repository/RoomMushroomLogRepository.kt` | 445 | S1 | partial | `java.time` (2) | none | java.time Instant and LocalDate on stored values; Room DAO |
| 91 | `data/repository/RoomOfflineRegionDayIndex.kt` | 35 | S0 | read | none | none | no platform import; Room DAO |
| 92 | `data/repository/RoomOfflineRegionIdReplacer.kt` | 28 | S1 | read | none | none | no flagged import, but it uses database.openHelper.writableDatabase, runInTransaction(Runnable) and execSQL with bound args (RoomOfflineRegionIdReplacer.kt:19-20), which Room's multiplatform API does not have by my reading; Dispatchers.IO |
| 93 | `data/repository/RoomPlannedTripRepository.kt` | 140 | S1 | partial | `java.time` (1) | none | java.time.LocalDate; Room DAO |
| 94 | `data/repository/RoomSearchCacheRepository.kt` | 143 | S1 | read | `android.util.Log` (1) | none | android.util.Log; Room DAO |
| 95 | `data/repository/RoomTrackRepository.kt` | 143 | S0 | read | none | none | no platform import; Room DAO |
| 96 | `data/repository/RoomWaypointRepository.kt` | 63 | S0 | partial | none | none | no platform import; Room DAO |
| 97 | `data/repository/RunCatchingCancellable.kt` | 24 | S0 | read | none | none | runCatching that rethrows CancellationException; plain Kotlin |
| 98 | `data/repository/SettingsDataStore.kt` | 75 | S1 | read | `android.content` (1); `android.util.Log` (1); `androidx.datastore` (8) | none | the one DataStore factory: PreferenceDataStoreFactory.create with a corruption handler and Context.preferencesDataStoreFile; blockers Context, androidx.datastore, android.util.Log. The multiplatform DataStore takes an okio Path producer instead (my knowledge, unverified) |
| 99 | `data/repository/TaxonQuery.kt` | 23 | S0 | read | none | none | maps a domain TaxonFilter to query fields |
| 100 | `data/routedata/RegionRouteFolders.kt` | 98 | S1 | read | `java.io` (2) | `JVM exception types` | interface plus LocalRegionRouteFolders orchestration (begin, fetch, commit, end); blockers java.io.File/IOException, Dispatchers.IO, okhttp3.OkHttpClient in create() |
| 101 | `data/routedata/RegionRouteRecord.kt` | 104 | S1 | read | `java.io` (1); `java.util (other)` (1) | none | the routes.properties record; java.util.Properties and ByteArrayOutputStream as the encoding. The on-disk format is per device, so a shared encoding may change it freely (my reading) |
| 102 | `data/routedata/RegionRouteStore.kt` | 181 | S1 | read | `java.io` (2); `java.util.concurrent` (1) | `System.*`, `inline java./android.`, `.use{`, `JVM exception types` | folder-per-region store with partial/rename/deleting marks; java.io.File (renameTo, deleteRecursively, listFiles), FileOutputStream.fd.sync, ConcurrentHashMap.newKeySet, System.nanoTime. Needs okio or kotlinx-io FileSystem with an atomic move and a sync |
| 103 | `data/routedata/RouteAreaClient.kt` | 245 | S1 | partial | `java.io` (2); `java.math` (1); `java.security` (1); `okhttp3` (5) | `.format(`, `.use{`, `JVM exception types` | the project's own routing-data server: OkHttp blocking calls (HttpUrl, Request, Response), streamed download with java.security.MessageDigest SHA-256, fd.sync, java.math BigDecimal/RoundingMode for the box edges, kotlinx.serialization for the list. Becomes Ktor plus a common SHA-256 |
| 104 | `data/routedata/RouteAreaErrors.kt` | 65 | S0 | partial | none | none | maps the server's agreed error bodies to reasons; kotlinx.serialization only |
| 105 | `data/routedata/RouteAreaFetch.kt` | 100 | S1 | partial | `java.io` (2) | `JVM exception types` | the fetch sequence over RouteAreaClient; java.io.File/IOException |
| 106 | `data/routedata/RouteAreaLimits.kt` | 24 | S0 | read | none | none | constants |
| 107 | `export/TrackGpxExporter.kt` | 116 | IF | read | `android.content` (1); `android.util.Log` (1); `java.io` (2); `java.nio` (1); `java.time` (3) | `System.*`, `JVM exception types` | GpxCodec encode is domain; file writing uses java.io.File/java.nio.Files, java.time DateTimeFormatter, System.currentTimeMillis, Context.cacheDir. Splits into shared naming/staleness and a platform file store |
| 108 | `importgpx/ContentUriGpxFileSource.kt` | 67 | IOS | read | `android.content` (1); `android.net` (1); `android.provider` (1); `java.io` (2) | `.use{`, `JVM exception types` | ContentResolver.openInputStream + OpenableColumns query on a content Uri; implements domain GpxFileSource. iOS reads a security-scoped file URL |
| 109 | `importgpx/GpxImportActivity.kt` | 62 | IOS | read | `android.content` (1); `android.net` (1); `android.os` (1); `androidx.activity` (1); `androidx.core` (1); `androidx.lifecycle` (1) | none | ComponentActivity receiving ACTION_VIEW/ACTION_SEND; iOS equivalent is a document-type/onOpenURL handler |
| 110 | `importgpx/GpxImportNotice.kt` | 72 | IF | read | `android.content` (2) | none | notice type and message strings are pure Kotlin; Intent extras (mainActivityIntentAfterImport, gpxImportOutcomeFrom) are Android |
| 111 | `importgpx/GpxImportViewModel.kt` | 51 | S1 | read | `androidx.lifecycle` (2) | none | androidx.lifecycle ViewModel/viewModelScope only; lifecycle-viewmodel has a multiplatform artifact (unverified version) |
| 112 | `location/AndroidLastKnownLocationSource.kt` | 65 | IOS | read | `android.annotation` (1); `android.content` (1); `android.location` (2); `android.util.Log` (1) | none | LocationManager.getLastKnownLocation over gps/network/passive providers; implements domain LastKnownLocationSource. iOS: CLLocationManager.location (unverified) |
| 113 | `location/AndroidLocationProvider.kt` | 112 | IOS | read | `android.annotation` (1); `android.content` (1); `android.location` (3); `android.os` (2); `android.util.Log` (1) | none | LocationManager.requestSingleUpdate race across providers, 20 s timeout; implements domain LocationProvider. iOS: CLLocationManager.requestLocation (unverified) |
| 114 | `location/AndroidLocationTracker.kt` | 162 | IOS | read | `android.annotation` (1); `android.content` (1); `android.location` (3); `android.os` (2); `android.util.Log` (1) | none | LocationManager.requestLocationUpdates on gps+network with battery-saver interval, provider mapping to domain FixProvider; implements domain LocationTracker. iOS has no provider split: FixProvider would need an iOS meaning (see questions) |
| 115 | `location/AndroidSeaLevelConverter.kt` | 109 | IOS | read | `android.content` (1); `android.location` (3); `android.os` (1); `androidx.annotation` (1); `java.io` (1); `java.util.concurrent` (1) | `JVM exception types` | API 34 AltitudeConverter.addMslAltitudeToLocation; implements domain SeaLevelConverter. iOS: CLLocation.altitude is already above sea level and ellipsoidalAltitude is separate (unverified), so the converter's role inverts |
| 116 | `location/LocationPermission.kt` | 31 | IOS | read | `android.Manifest` (1); `android.content` (2); `androidx.core` (1) | none | ContextCompat.checkSelfPermission for fine/coarse location; iOS: CLLocationManager.authorizationStatus |
| 117 | `map/MapHttpClient.kt` | 48 | IOS | read | `android.content` (1); `okhttp3` (3); `org.maplibre` (2) | none | MapLibre Android HttpRequestUtil.setOkHttpClient and MapLibre.setModuleProvider with an OkHttp client (per-host limit, User-Agent, tile retry). Whether MapLibre iOS lets the app supply its HTTP stack is unverified |
| 118 | `map/MapLibreInitializer.kt` | 50 | S1 | read | `android.content` (1) | `synchronized` | init-once with retry on failure; android.content.Context as an opaque parameter and @Synchronized are the only blockers |
| 119 | `map/MapLibreOfflineBasemap.kt` | 85 | IF | read | `android.database` (2); `android.util.Log` (1); `java.io` (2) | `Thread`, `.use{`, `JVM exception types` | reads MapLibre's own offline store (mbgl-offline.db) with raw SQL through android.database.SQLiteDatabase; StoredTiles parsing is domain. Shared SQL over a platform SQLite driver; that MapLibre iOS keeps the same store schema is unverified |
| 120 | `map/MapLibreOfflineMapRepository.kt` | 511 | IOS | partial | `android.content` (1); `android.os` (3); `android.util.Log` (1); `java.util.concurrent` (1); `org.maplibre` (6) | `System.*`, `inline java./android.`, `JVM exception types` | MapLibre Android OfflineManager / OfflineRegion create, observe, list, delete through callbacks, Handler(Looper.getMainLooper()), displayMetrics density; implements domain OfflineMapRepository. iOS: MLNOfflineStorage packs (unverified) |
| 121 | `map/MapLibreOfflineRegionMetadata.kt` | 108 | S1 | read | `java.io` (1); `java.util (other)` (1) | none | java.util.Properties and ByteArrayOutputStream as the metadata encoding; parsing logic is plain. A shared encoding (JSON) would change the stored format, which only matters if a region store crosses platforms |
| 122 | `map/MapLibreStorage.kt` | 34 | IOS | read | `android.content` (1); `android.util.Log` (1); `org.maplibre` (1) | none | MapLibre.getInstance(context) and the HTTP-client install, behind MapLibreInitializer |
| 123 | `map/MapLibreStoreRead.kt` | 77 | IF | read | `android.database` (3); `java.io` (1) | none | retryingRefusals loop is plain; openMapLibreStoreReadOnly uses android.database.SQLiteDatabase OPEN_READONLY, DatabaseErrorHandler and SQLiteReadOnlyDatabaseException |
| 124 | `map/MapLibreStoreReadLimits.kt` | 25 | S0 | read | none | none | retry wait constants |
| 125 | `map/MapRequestUsage.kt` | 72 | IOS | read | `okhttp3` (3); `org.maplibre` (4) | none | MapLibre Android ModuleProvider/HttpRequest wrapper and an OkHttp Call.Factory carrying a ThreadLocal offline-usage tag |
| 126 | `map/NetworkWait.kt` | 78 | IF | read | `android.content` (1); `android.os` (1); `android.util.Log` (1); `java.util.concurrent` (2); `kotlin.concurrent` (1) | `Thread`, `Volatile` | NetworkWait interface and SignalNetworkWait over the domain NetworkSignal; blockers java.util.concurrent ReentrantLock/Condition/TimeUnit, kotlin.concurrent.withLock, @Volatile; tileRetryInterceptor() factory uses SystemClock, Thread.sleep and AndroidNetworkSignal |
| 127 | `map/OfflineRegionReconciliation.kt` | 219 | S1 | read | none | `inline java./android.`, `JVM exception types` | reconciliation of MapLibre regions against Room rows is plain logic; blockers inline java.io.IOException, and it takes the Room OfflineRegionDao/OfflineRegionEntity, so it moves with the database |
| 128 | `map/OfflineReliefTileStore.kt` | 190 | IF | read | `android.database` (1); `android.graphics` (1); `android.util.Log` (1); `java.io` (2); `java.util.zip` (2) | `Thread`, `.use{` | SQL read of the relief tiles in MapLibre's store (android.database), PNG decode to ARGB pixels with android.graphics.BitmapFactory, java.util.zip.Inflater, Thread.sleep. The query and schema check are shareable; decode and inflate need platform or library code |
| 129 | `map/OfflineStyle.kt` | 28 | S0 | read | none | none | two constants (style URL and attribution) |
| 130 | `map/PngIntegrity.kt` | 75 | S1 | read | `java.nio` (1); `java.util.zip` (3) | `Charsets` | PNG chunk walk with java.nio.ByteBuffer, java.util.zip.CRC32 and Inflater, Charsets.ISO_8859_1. Needs a CRC32 and a zlib inflate in common code |
| 131 | `map/TileRetryInterceptor.kt` | 185 | IOS | read | `java.io` (2); `java.net` (1); `java.util.concurrent` (2); `okhttp3` (3) | `Thread`, `JVM exception types` | an OkHttp Interceptor inside MapLibre Android's HTTP stack, blocking the request thread (Thread.interrupt, InterruptedIOException, SocketTimeoutException, okhttp3.HttpUrl); the rules are already domain TileRetryPolicy/TileHoldGate. Its iOS counterpart depends on MapLibre iOS's request hook (unverified) |
| 132 | `map/TrailStyle.kt` | 125 | S0 | read | none | none | style URL constants and version checks |
| 133 | `net/AndroidNetworkSignal.kt` | 65 | IOS | read | `android.content` (1); `android.net` (3); `android.util.Log` (1) | none | ConnectivityManager default-network callback, NET_CAPABILITY_VALIDATED; implements domain NetworkSignal. iOS: NWPathMonitor (unverified) |
| 134 | `net/AppUserAgent.kt` | 27 | IF | read | `android.os` (1) | none | string builder is pure; reads BuildConfig and Build.VERSION.RELEASE, which become platform-supplied values |
| 135 | `net/UserAgentInterceptor.kt` | 15 | S1 | read | `okhttp3` (2) | none | okhttp3.Interceptor; replace with a Ktor plugin/default header |
| 136 | `photo/CameraCaptureFiles.kt` | 93 | NO | read | `android.content` (1); `android.net` (1); `android.util.Log` (1); `androidx.core` (1); `java.io` (1); `java.util.UUID` (1) | none | camera, out of the first release (RECORD -153: "Finds on iOS carry imported photos only at first"). Captures folder, FileProvider Uri, UUID names, orphan sweep |
| 137 | `photo/CameraCapturePhotoSource.kt` | 60 | NO | read | `android.net` (1); `android.util.Log` (1); `java.io` (1) | none | camera, out of the first release (RECORD -153); android.net.Uri and java.io.File scratch deletion |
| 138 | `photo/CameraCaptureSession.kt` | 175 | NO | read | `androidx.lifecycle` (1); `java.io` (1) | none | camera, out of the first release (RECORD -153); the session interface takes androidx.lifecycle.LifecycleOwner and java.io.File |
| 139 | `photo/CameraXCapabilityReader.kt` | 149 | NO | read | `android.graphics` (2); `android.hardware` (1); `android.media` (1); `android.os` (1); `androidx.annotation` (1); `androidx.camera` (4); `androidx.core` (1); `java.io` (1) | none | camera, out of the first release (RECORD -153); CameraX/Camera2 characteristics, MediaCodecList, Bitmap PNG probe |
| 140 | `photo/CameraXCaptureSession.kt` | 945 | NO | partial | `android.content` (1); `android.graphics` (1); `android.util` (1); `android.util.Log` (1); `android.view` (2); `androidx.camera` (14); `androidx.compose.runtime` (6); `androidx.compose.ui` (4); `androidx.core` (1); `androidx.exifinterface` (1); `androidx.lifecycle` (2); `java.io` (1); `java.util.concurrent` (3) | none | camera, out of the first release (RECORD -153); CameraX ImageCapture/Preview bound to a lifecycle, Compose and view interop (imports androidx.compose.runtime/ui), Exif, orientation listener |
| 141 | `photo/CameraXRawCapture.kt` | 181 | NO | partial | `android.graphics` (1); `android.hardware` (6); `android.os` (1); `android.util` (1); `androidx.annotation` (1); `androidx.camera` (6); `java.io` (1); `java.nio` (1) | `System.*`, `synchronized` | camera, out of the first release (RECORD -153); CameraX RAW ImageProxy and Camera2 capture result to DngImage |
| 142 | `photo/CaptureCountdown.kt` | 86 | NO | read | none | none | camera, out of the first release (RECORD -153); by its imports alone it would be S0 (coroutines and StateFlow only) |
| 143 | `photo/FilePhotoStore.kt` | 230 | IF | read | `android.content` (1); `android.net` (1); `android.os` (1); `android.provider` (1); `android.util.Log` (1); `androidx.exifinterface` (1); `java.io` (1); `java.text` (1); `java.util.Locale` (1); `java.util.UUID` (1) | `.use{` | persist to filesDir/photos with a UUID name and EXIF read of imports (android.content ContentResolver, MediaStore.setRequireOriginal, androidx.exifinterface, SimpleDateFormat, java.util.UUID, System.currentTimeMillis). The LogPhoto building and RAW-companion rule are shareable; the copy and EXIF read are platform. On iOS an imported photo arrives from PHPicker and its location from PHAsset or the file's metadata (unverified). Its camera branch (scrub, RAW companion) is out of the first release |
| 144 | `photo/GalleryImportPhotoSource.kt` | 14 | IOS | read | `android.net` (1) | none | one line: a PhotoSource holding an android.net.Uri from the photo picker. iOS needs its own picker result type |
| 145 | `photo/IntendedOrientation.kt` | 169 | NO | read | `android.util` (1); `android.util.Log` (1); `androidx.exifinterface` (1); `java.io` (2) | `.use{` | camera, out of the first release (RECORD -153): re-applies the capture orientation through ExifInterface; the JPEG frame-header parse inside is plain bytes |
| 146 | `photo/PhotoExporter.kt` | 197 | IF | read | `android.content` (2); `android.net` (1); `android.os` (1); `android.provider` (1); `android.util.Log` (1); `java.io` (1); `java.text` (1); `java.util.Date` (1); `java.util.Locale` (1) | `.use{` | PhotoExporter interface, export naming and the image-type sniffers (isTiffHeader, sniffImageType) are plain Kotlin; FilePhotoExporter writes through MediaStore (Pictures/Forager, IS_PENDING) and a picker Uri. iOS: PHPhotoLibrary save and a document picker (unverified) |
| 147 | `photo/PhotoMetadataScrub.kt` | 313 | NO | read | `android.util.Log` (1); `androidx.exifinterface` (1); `java.io` (3) | `.use{` | called only on camera captures (FilePhotoStore.kt:133), so out of the first release with the camera (RECORD -153). The JPEG segment walk is java.io streams and would be S1; the orientation rewrite uses androidx.exifinterface |
| 148 | `photo/PhotoOrientation.kt` | 84 | IF | read | `android.graphics` (2); `android.util.Log` (1); `androidx.exifinterface` (1); `java.io` (1) | none | the EXIF-tag-to-rotation mapping is plain (needs the tag numbers as constants); readPhotoOrientation uses androidx.exifinterface and Bitmap.oriented uses android.graphics Matrix/Bitmap. Called from ui/log/PhotoViewerDialog.kt:473 and ui/log/DecodedPhoto.kt:155 for imported photos too |
| 149 | `photo/RawShotSaver.kt` | 126 | NO | partial | `android.content` (1); `android.os` (1); `android.util.Log` (1); `java.io` (1) | none | camera RAW, out of the first release (RECORD -153) |
| 150 | `routing/BRouterFailures.kt` | 50 | S0 | read | none | none | classifies BRouter error-message prefixes into domain TrailRouteFailure; pure Kotlin |
| 151 | `routing/BRouterRouteWays.kt` | 137 | S1 | read | `btools` (9); `java.io` (2) | `JVM exception types` | btools.codec/expressions/mapaccess (become com.zynergylabs.forager.brouter.* in the KMP port, same class names on origin/brouter-port 382204f); java.io.File and IOException. The port also has its own RouteWays.kt entry, which may replace this file (planner's call, plan part one item 4) |
| 152 | `routing/BRouterTrailRouter.kt` | 233 | S1 | read | `btools` (6); `java.io` (1); `java.util.concurrent` (1) | `Thread` | btools.router (KMP port); java.io.File; Executors.newSingleThreadExecutor + Thread for the engine's own thread (plan C1 item 7). The 12 behaviours in plan section C1 are read from this file |
| 153 | `routing/BRouterTrailSnapper.kt` | 32 | S1 | read | `java.io` (1) | none | java.io.File in the domain TrailSnapper signature only |
| 154 | `routing/RoutingDataFolder.kt` | 72 | S1 | read | `btools` (2); `java.io` (2) | `JVM exception types` | btools.codec/mapaccess PhysicalFile header read (KMP port); java.io.File directory listing. Plan C1 item 4 |
| 155 | `routing/RoutingProfile.kt` | 51 | IF | read | `android.content` (1); `java.io` (1) | `.use{` | pinned profile names and blob hashes are shared; install copies from Android assets (Context.assets, filesDir) through java.io.File. iOS copies from the app bundle |
| 156 | `routing/TrailRoutingEngine.kt` | 50 | S1 | read | `java.io` (1) | none | java.io.File; Dispatchers.IO (needs kotlinx.coroutines.IO import on native) |
| 157 | `routing/WayHomeRouting.kt` | 60 | S1 | read | `java.io` (1) | none | java.io.File in signatures; Dispatchers.IO |
| 158 | `sensor/AndroidCompassProvider.kt` | 241 | IOS | read | `android.content` (1); `android.hardware` (5); `android.os` (1); `android.util.Log` (1); `android.view` (2); `androidx.core` (1) | `Math.` | SensorManager rotation vector / accel+mag, display-rotation remap, accuracy status; implements domain CompassProvider. iOS: CLLocationManager heading or CoreMotion (unverified). Pure helpers (headingDegrees, estimatedHeadingUncertainty) are small |
| 159 | `sensor/AndroidDeclinationProvider.kt` | 32 | IOS | read | `android.hardware` (1) | none | android.hardware.GeomagneticField; implements domain DeclinationProvider. iOS has no public declination API that I know of (CLHeading gives true heading directly; unverified); a shared WMM model would be the alternative |
| 160 | `sensor/AndroidLevelProvider.kt` | 73 | IOS | read | `android.content` (1); `android.hardware` (4); `android.util.Log` (1); `androidx.core` (1) | `Math.` | SensorManager rotation vector roll; implements domain LevelProvider. Used by the camera level line; camera is out of first release (RECORD -153), so may not be needed |
| 161 | `sensor/AndroidPressureProvider.kt` | 45 | IOS | read | `android.content` (1); `android.hardware` (4); `androidx.core` (1) | none | SensorManager TYPE_PRESSURE with elapsedRealtimeNanos timestamps; implements domain PressureProvider. iOS: CMAltimeter (unverified) |
| 162 | `service/RecordingWatches.kt` | 47 | S0 | read | none | none | no platform import; forwards fixes to watches held by AppContainer (root), so it moves only with whatever replaces AppContainer |
| 163 | `service/TrackRecordingService.kt` | 564 | IF | read | `android.app` (5); `android.content` (3); `android.os` (3); `android.util.Log` (1); `androidx.core` (2) | `Volatile`, `R.` | the recording loop (fix collection, sampler, batch flush every 20 points or 30 s, 15 s sundown and back-by ticks, halts) is plain coroutines over AppContainer; the platform part is an Android foreground Service of type location, its ongoing notification with a Stop action, START_STICKY and intent actions. iOS has no foreground service: background location updates keep the process alive instead (unverified) |

## 2. Totals

**The row check.** Part 1 has 163 rows. The commands that count the slice give the same number:

```
cd app/src/main/java/com/zynergylabs/forager/app
find alert data export importgpx location map net photo routing sensor service -name '*.kt' | wc -l   -> 155
find . -maxdepth 1 -name '*.kt' | wc -l                                                                  -> 8
```

155 + 8 = 163, the same as the table's rows. The line totals agree too: `wc -l` over the same files gives 18,787 +
1,784 = 20,571, and the table's line column adds up to 20,571. The row count was taken with
`grep -cE '^\| [0-9]+ \| `' platform.md` after part 1 was written. A script also checked that every path in the
inventory has exactly one class row and that no class row is left over (0 missing, 0 extra, 0 duplicates).

**By class.**

| Class | Files | Lines |
|---|---|---|
| S0 | 27 | 1453 |
| S1 | 75 | 8884 |
| IF | 15 | 2981 |
| IOS | 27 | 3056 |
| UI | 1 | 785 |
| NO | 18 | 3412 |
| **all** | **163** | **20571** |

**By directory.** `data` is split into its subpackages because they port very differently.

| Directory | Files | Lines | S0 | S1 | IF | IOS | UI | NO |
|---|---|---|---|---|---|---|---|---|
| `(root)` | 8 | 1784 | 4 | 0 | 2 | 1 | 1 | 0 |
| `alert` | 5 | 703 | 0 | 0 | 0 | 5 | 0 | 0 |
| `data/backup` | 8 | 1236 | 2 | 2 | 1 | 3 | 0 | 0 |
| `data/dropoffmap` | 4 | 588 | 1 | 3 | 0 | 0 | 0 | 0 |
| `data/local` | 26 | 3445 | 1 | 25 | 0 | 0 | 0 | 0 |
| `data/mapdetail` | 2 | 202 | 0 | 2 | 0 | 0 | 0 | 0 |
| `data/raw` | 6 | 1020 | 0 | 0 | 0 | 0 | 0 | 6 |
| `data/remote` | 11 | 463 | 4 | 7 | 0 | 0 | 0 | 0 |
| `data/repository` | 29 | 2940 | 8 | 19 | 0 | 0 | 0 | 2 |
| `data/routedata` | 7 | 817 | 2 | 5 | 0 | 0 | 0 | 0 |
| `export` | 1 | 116 | 0 | 0 | 1 | 0 | 0 | 0 |
| `importgpx` | 4 | 252 | 0 | 1 | 1 | 2 | 0 | 0 |
| `location` | 5 | 479 | 0 | 0 | 0 | 5 | 0 | 0 |
| `map` | 16 | 1910 | 3 | 4 | 4 | 5 | 0 | 0 |
| `net` | 3 | 107 | 0 | 1 | 1 | 1 | 0 | 0 |
| `photo` | 14 | 2822 | 0 | 0 | 3 | 1 | 0 | 10 |
| `routing` | 8 | 685 | 1 | 6 | 1 | 0 | 0 | 0 |
| `sensor` | 4 | 391 | 0 | 0 | 0 | 4 | 0 | 0 |
| `service` | 2 | 611 | 1 | 0 | 1 | 0 | 0 | 0 |

**My reading of the totals, not a measurement.** About a third of the slice by lines (S0 plus S1: 102 files, 10,337
lines) is code that could be shared. The work there is mostly replacing libraries: Room's multiplatform line,
DataStore's multiplatform line, Ktor in place of OkHttp and Retrofit, and a file, zip and hash layer in place of
`java.io`, `java.util.zip` and `java.security`. The IOS and IF rows (42 files, 6,037 lines) are the platform's own
work. On iOS they need design, not translation: alerts, alarms, the recording service, location, sensors, the map
store and the backup's file access. The 18 NO rows are the camera and its RAW/DNG chain, with 3,412 lines out of the
first release.

## 3. Blockers, ranked

The ranking counts files: each family is ranked by how many files in the slice have at least one import line in it.
"The three files that import it most" are ordered by how many import lines of that family a file has, and then by
the file's length. The NO column is there so that a family used only by the camera can be skipped. The table was
generated from the import lines by `gen.py`.

| Rank | Import family | Files | Of which class NO | The three files that import it most (import lines) |
|---|---|---|---|---|
| 1 | `android.content` | 51 | 5 | `data/backup/AndroidBackupNotifier.kt` (4); `service/TrackRecordingService.kt` (3); `alert/AndroidAlertDelivery.kt` (3) |
| 2 | `java.io` | 46 | 14 | `data/raw/DngFileWriter.kt` (4); `data/backup/BackupArchive.kt` (4); `data/backup/ContentResolverBackupFiles.kt` (4) |
| 3 | `android.util.Log` | 35 | 6 | `photo/CameraXCaptureSession.kt` (1); `MainActivity.kt` (1); `AppContainer.kt` (1) |
| 4 | `androidx.room` | 25 | 0 | `data/local/CartographyEntryDao.kt` (5); `data/local/MushroomLogDao.kt` (5); `data/local/TrackDao.kt` (5) |
| 5 | `android.os` | 18 | 3 | `alert/AndroidAlertDelivery.kt` (5); `service/TrackRecordingService.kt` (3); `map/MapLibreOfflineMapRepository.kt` (3) |
| 6 | `androidx.core` | 15 | 3 | `alert/AndroidAlertDelivery.kt` (3); `data/backup/AndroidBackupNotifier.kt` (3); `service/TrackRecordingService.kt` (2) |
| 7 | `androidx.datastore` | 13 | 2 | `data/repository/SettingsDataStore.kt` (8); `data/repository/DataStoreMapPreferencesRepository.kt` (7); `data/repository/DataStoreBackupSchedulePreferences.kt` (4) |
| 8 | `java.util.concurrent` | 12 | 1 | `photo/CameraXCaptureSession.kt` (3); `data/mapdetail/WorkerTrailMapDetail.kt` (3); `data/dropoffmap/DropOffMapFetch.kt` (2) |
| 9 | `okhttp3` | 9 | 0 | `data/routedata/RouteAreaClient.kt` (5); `map/TileRetryInterceptor.kt` (3); `data/mapdetail/WorkerTrailMapDetail.kt` (3) |
| 10 | `android.app` | 8 | 0 | `service/TrackRecordingService.kt` (5); `alert/AndroidAlertDelivery.kt` (3); `data/backup/AndroidBackupNotifier.kt` (3) |
| 11 | `android.net` | 8 | 2 | `net/AndroidNetworkSignal.kt` (3); `photo/FilePhotoStore.kt` (1); `photo/PhotoExporter.kt` (1) |
| 12 | `java.time` | 7 | 0 | `data/repository/OpenMeteoWeatherProvider.kt` (3); `export/TrackGpxExporter.kt` (3); `data/repository/RoomMushroomLogRepository.kt` (2) |
| 13 | `android.hardware` | 6 | 2 | `photo/CameraXRawCapture.kt` (6); `sensor/AndroidCompassProvider.kt` (5); `sensor/AndroidLevelProvider.kt` (4) |
| 14 | `android.graphics` | 5 | 3 | `photo/CameraXCapabilityReader.kt` (2); `photo/PhotoOrientation.kt` (2); `photo/CameraXCaptureSession.kt` (1) |
| 15 | `androidx.exifinterface` | 5 | 3 | `photo/CameraXCaptureSession.kt` (1); `photo/PhotoMetadataScrub.kt` (1); `photo/FilePhotoStore.kt` (1) |
| 16 | `androidx.lifecycle` | 5 | 2 | `MainActivity.kt` (5); `photo/CameraXCaptureSession.kt` (2); `importgpx/GpxImportViewModel.kt` (2) |
| 17 | `java.nio` | 5 | 3 | `data/raw/DngFileWriter.kt` (2); `data/raw/TiffReader.kt` (2); `photo/CameraXRawCapture.kt` (1) |
| 18 | `android.Manifest` | 4 | 0 | `MainActivity.kt` (1); `alert/AndroidAlertDelivery.kt` (1); `data/backup/AndroidBackupNotifier.kt` (1) |
| 19 | `android.database` | 4 | 0 | `map/MapLibreStoreRead.kt` (3); `data/backup/RoomJournalBackup.kt` (2); `map/MapLibreOfflineBasemap.kt` (2) |
| 20 | `android.location` | 4 | 0 | `location/AndroidLocationTracker.kt` (3); `location/AndroidLocationProvider.kt` (3); `location/AndroidSeaLevelConverter.kt` (3) |
| 21 | `android.provider` | 4 | 0 | `data/backup/ContentResolverBackupFiles.kt` (2); `photo/FilePhotoStore.kt` (1); `photo/PhotoExporter.kt` (1) |
| 22 | `java.util.UUID` | 4 | 1 | `data/backup/RoomJournalBackup.kt` (1); `photo/FilePhotoStore.kt` (1); `photo/CameraCaptureFiles.kt` (1) |
| 23 | `java.util.zip` | 4 | 0 | `data/backup/BackupArchive.kt` (4); `map/PngIntegrity.kt` (3); `data/dropoffmap/DropOffMapStore.kt` (2) |
| 24 | `org.maplibre` | 4 | 0 | `map/MapLibreOfflineMapRepository.kt` (6); `map/MapRequestUsage.kt` (4); `map/MapHttpClient.kt` (2) |
| 25 | `retrofit2` | 4 | 0 | `data/remote/INaturalistApi.kt` (2); `data/remote/OpenMeteoApi.kt` (2); `data/remote/OpenMeteoArchiveApi.kt` (2) |
| 26 | `android.annotation` | 3 | 0 | `location/AndroidLocationTracker.kt` (1); `location/AndroidLocationProvider.kt` (1); `location/AndroidLastKnownLocationSource.kt` (1) |
| 27 | `android.media` | 3 | 1 | `alert/AndroidAlertDelivery.kt` (1); `photo/CameraXCapabilityReader.kt` (1); `alert/AndroidAlertAudibility.kt` (1) |
| 28 | `android.util` | 3 | 3 | `photo/CameraXCaptureSession.kt` (1); `photo/CameraXRawCapture.kt` (1); `photo/IntendedOrientation.kt` (1) |
| 29 | `androidx.annotation` | 3 | 2 | `photo/CameraXRawCapture.kt` (1); `photo/CameraXCapabilityReader.kt` (1); `location/AndroidSeaLevelConverter.kt` (1) |
| 30 | `androidx.camera` | 3 | 3 | `photo/CameraXCaptureSession.kt` (14); `photo/CameraXRawCapture.kt` (6); `photo/CameraXCapabilityReader.kt` (4) |
| 31 | `btools` | 3 | 0 | `routing/BRouterRouteWays.kt` (9); `routing/BRouterTrailRouter.kt` (6); `routing/RoutingDataFolder.kt` (2) |
| 32 | `android.view` | 2 | 1 | `photo/CameraXCaptureSession.kt` (2); `sensor/AndroidCompassProvider.kt` (2) |
| 33 | `androidx.activity` | 2 | 0 | `MainActivity.kt` (6); `importgpx/GpxImportActivity.kt` (1) |
| 34 | `androidx.compose.runtime` | 2 | 1 | `MainActivity.kt` (7); `photo/CameraXCaptureSession.kt` (6) |
| 35 | `androidx.sqlite` | 2 | 0 | `data/local/Migrations.kt` (1); `data/local/MigrationRouteTrips.kt` (1) |
| 36 | `androidx.work` | 2 | 0 | `data/backup/ScheduledBackup.kt` (5); `data/backup/AndroidBackupNotifier.kt` (3) |
| 37 | `java.security` | 2 | 0 | `data/routedata/RouteAreaClient.kt` (1); `data/backup/BackupArchive.kt` (1) |
| 38 | `java.text` | 2 | 0 | `photo/FilePhotoStore.kt` (1); `photo/PhotoExporter.kt` (1) |
| 39 | `java.util (other)` | 2 | 0 | `map/MapLibreOfflineRegionMetadata.kt` (1); `data/routedata/RegionRouteRecord.kt` (1) |
| 40 | `java.util.Date` | 2 | 0 | `alert/AndroidAlertDelivery.kt` (1); `photo/PhotoExporter.kt` (1) |
| 41 | `java.util.Locale` | 2 | 0 | `photo/FilePhotoStore.kt` (1); `photo/PhotoExporter.kt` (1) |
| 42 | `android.text` | 1 | 0 | `alert/AndroidAlertDelivery.kt` (1) |
| 43 | `androidx.compose.foundation` | 1 | 0 | `MainActivity.kt` (1) |
| 44 | `androidx.compose.ui` | 1 | 1 | `photo/CameraXCaptureSession.kt` (4) |
| 45 | `com.jakewharton` | 1 | 0 | `data/remote/ApiClients.kt` (1) |
| 46 | `java.math` | 1 | 0 | `data/routedata/RouteAreaClient.kt` (1) |
| 47 | `java.net` | 1 | 0 | `map/TileRetryInterceptor.kt` (1) |
| 48 | `kotlin.concurrent` | 1 | 0 | `map/NetworkWait.kt` (1) |
| 49 | `org.json` | 1 | 0 | `data/backup/BackupArchive.kt` (2) |

The script also scanned each file's body, with comments removed, for JVM or Android uses that need no import line.
The scan matches text, not types. `.use {` in particular is JVM-only only when its receiver is a `java.io` type.
Kotlin's common library has `AutoCloseable.use` (my knowledge, not checked here).

| Body-only JVM or Android use (no import line) | Files | Files (first three, by path) |
|---|---|---|
| `.use{` | 18 | `data/backup/BackupArchive.kt`; `data/backup/ContentResolverBackupFiles.kt`; `data/backup/RoomJournalBackup.kt` |
| `JVM exception types` | 17 | `data/backup/ContentResolverBackupFiles.kt`; `data/dropoffmap/DropOffMapFetch.kt`; `data/dropoffmap/DropOffMapStore.kt` |
| `System.*` | 7 | `ForagerApplication.kt`; `data/dropoffmap/DropOffMapFetch.kt`; `data/dropoffmap/DropOffMapStore.kt` |
| `inline java./android.` | 7 | `AppContainer.kt`; `MainActivity.kt`; `TrackRecordingViewModelFactory.kt` |
| `Charsets` | 5 | `data/backup/BackupArchive.kt`; `data/raw/DngCheck.kt`; `data/raw/DngFileWriter.kt` |
| `R.` | 5 | `MainActivity.kt`; `TrackRecordingViewModelFactory.kt`; `alert/AndroidAlertDelivery.kt` |
| `Thread` | 5 | `map/MapLibreOfflineBasemap.kt`; `map/NetworkWait.kt`; `map/OfflineReliefTileStore.kt` |
| `Volatile` | 4 | `data/mapdetail/WorkerTrailMapDetail.kt`; `data/repository/DataStoreOffTrackReminderPreferenceRepository.kt`; `map/NetworkWait.kt` |
| `synchronized` | 4 | `data/dropoffmap/DropOffMapFetch.kt`; `data/mapdetail/TileDetailCache.kt`; `map/MapLibreInitializer.kt` |
| `.format(` | 3 | `alert/AndroidAlertDelivery.kt`; `data/backup/BackupArchive.kt`; `data/routedata/RouteAreaClient.kt` |
| `Math.` | 3 | `data/raw/DngFileWriter.kt`; `sensor/AndroidCompassProvider.kt`; `sensor/AndroidLevelProvider.kt` |
| `@Jvm*` | 1 | `data/backup/ScheduledBackup.kt` |

**The three largest, as I read them.**

1. **`android.content`, 51 files.** The family is nearly all `android.content.Context` (48 of the files; per-symbol
   counts from the same import scan). Context is how every Android provider, Room builder and DataStore file reaches
   the platform. 22 of the 51 files are IOS rows, which are rewritten anyway, and 10 are IF. Among the 13 S1 rows, the
   11 DataStore repositories take a `Context` only to pass it to the one factory, `settingsDataStore`
   (`data/repository/SettingsDataStore.kt`). If that factory took a file path, those 11 would lose their Context.
2. **`java.io`, 46 files.** Mostly `java.io.File` (37 files) and `IOException` (15). 14 of the 46 are camera or RAW
   rows (NO). In the files that remain, `File` is part of public signatures, not only of the code inside them. The
   domain's routing interfaces take `routeData: File` (for example `routing/BRouterTrailSnapper.kt`,
   `TrailSnapper.nearestTrail(point, toward, routeData: File)`), so the file type has to be replaced in `domain` and
   here at the same time. That is a cross-slice item (part 6).
3. **`android.util.Log`, 35 files.** One symbol. The project already has its own `ErrorLog` interface in `domain`,
   and `AppContainer.kt` builds the Android one as `ErrorLog { tag, message, error -> Log.w(tag, message, error) }`.
   15 of the 35 are IOS rows. The rest log directly with `Log.w`/`Log.i` instead of taking an `ErrorLog`. The plan
   counted 98 files across the whole app (plan section 3, B2); this slice holds 35 of them.

Further down, but heavier per file: `androidx.room` (25 files, all in `data/local`) moves as one block with the
database (part 8 gives the counts). `okhttp3` and `retrofit2` (9 and 4 files) sit at three seams: the project's own
servers (`data/routedata`, `data/dropoffmap`, `data/mapdetail`), the two weather and species APIs (`data/remote`),
and MapLibre Android's own HTTP stack (`map/MapHttpClient.kt`, `map/MapRequestUsage.kt`,
`map/TileRetryInterceptor.kt`). Those three map files have no Ktor equivalent, because they are hooks into MapLibre
Android (IOS rows).

## 4. What depends on what

**What the slice imports from the app's other top-level packages.** Each cell counts the files in that row's
directory that have at least one `import com.zynergylabs.forager.app.<package>...` line. The counts come from the
`inv.py` scan. Same-package references need no import line, so they are not counted. "root" means the package's own
classes: `AppContainer`, `ForagerApplication`, `MainActivity`, `BuildConfig` and the generated `R`. Outside the root
files, `R` is imported by 3 files (`alert/AndroidAlertDelivery.kt`, `data/backup/AndroidBackupNotifier.kt`,
`service/TrackRecordingService.kt`), `MainActivity` by 3, `ForagerApplication` by 3, `AppContainer` by 2 and
`BuildConfig` by 2 (`grep -rhoE '^import com\.zynergylabs\.forager\.app\.[A-Z][A-Za-z]*$'`).

| Directory (files) | domain | data | ui | root | other slice packages |
|---|---|---|---|---|---|
| root (8) | 7 | 3 | 6 | n/a | alert 2, location 2, map 2, routing 1, photo 1, sensor 1, export 1, service 1, importgpx 1, net 1 |
| `alert` (5) | 5 | 0 | 0 | 2 | service 1 |
| `data` (93) | 49 | (inside) | 0 | 2 | net 1 |
| `export` (1) | 1 | 0 | 0 | 0 | none |
| `importgpx` (4) | 4 | 0 | 0 | 2 | none |
| `location` (5) | 4 | 0 | 0 | 0 | none |
| `map` (16) | 7 | 2 | 0 | 0 | net 2 |
| `net` (3) | 1 | 0 | 0 | 1 | none |
| `photo` (14) | 9 | 3 | 1 | 0 | none |
| `routing` (8) | 7 | 0 | 0 | 0 | none |
| `sensor` (4) | 4 | 0 | 0 | 0 | none |
| `service` (2) | 2 | 0 | 0 | 2 | alert 1, location 1 |

Inside `data`, the subpackages import, by import lines: `backup` -> `data.local` (1) and `domain`; `repository` ->
`data.local` (32 lines) and `data.remote` (9) and `domain`; `remote` -> `net` (1); `local`, `routedata`,
`dropoffmap`, `mapdetail` and `raw` -> `domain` only (from `grep -rhoE '^import com\.zynergylabs\.forager\.app\.…'`
per subpackage).

**The other way round** (`grep -rl "^import com.zynergylabs.forager.app.<dir>\." domain ui`): `domain` imports nothing
from this slice (0 files for every directory), so the direction runs one way, platform to domain. `ui` imports from
`photo` (13 files), `map` (6), `importgpx` (2), `sensor` (2), `export` (1), `location` (1) and `net` (1). No file in
`domain` or `ui` imports `AppContainer`, `MainActivity` or `ForagerApplication`.

The `ui` imports go the wrong way for sharing. `photo/CameraXCaptureSession.kt` imports
`ui.log.currentWindowIsFullScreen` and `ui.log.viewfinderInNaturalFrame`, the slice's only `ui` import outside the
root files. It is a camera file (NO), so for the first release it does not matter.

**Leaf directories**, which import nothing from the app apart from `domain`: `export`, `location`, `routing`,
`sensor`, and inside `data`: `local`, `routedata`, `dropoffmap`, `mapdetail` and `raw`. No directory in the slice
imports nothing from the app at all; each one imports `domain`. So "could move first" really means "could move as
soon as the `domain` types it uses are shared", which is the domain slice's question.

**What could move first, as I read it (not measured):**

- `routing` (8 files): it depends only on `domain` and the BRouter classes, and the KMP port already has those under
  the same class names (`com.zynergylabs.forager.brouter.*` on `origin/brouter-port` at `382204f`: `RoutingEngine`,
  `RoutingParamCollector`, `OsmTrack`, `PhysicalFile`, `OsmFile`, `BExpressionMetaData`, `GeometryDecoder`, read from
  `git ls-tree` file names only). Once `java.io.File` has a replacement, 7 of its 8 files are S0 or S1. The plan's C1
  list of adapter behaviours is read from `routing/BRouterTrailRouter.kt`.
- `data/remote` (11 files): 4 DTO files are S0 today, and the 7 Retrofit/OkHttp files are one swap to Ktor.
- `data/routedata`, `data/dropoffmap`, `data/mapdetail` (13 files): the project's own servers. They are S0/S1 once
  OkHttp, `java.io.File`, gzip and SHA-256 have common replacements.
- `data/local` (26 files): S1 as one block with Room. It cannot move a file at a time, because the `@Database` lists
  every entity.

Of the 163 files, 54 have no app import line at all, though many use same-package classes. The script lists them; I
did not reproduce the list here because it says nothing about same-package use.

## 5. Tests

**Which tests count.** A test file counts for the slice when its path, under `app/src/test`, `app/src/testDebug` or
`app/src/androidTest`, mirrors a slice directory or the package root. That rule misses tests in other directories
that drive slice code, for example `ui` tests that go through a slice class. Those are not counted here. A script
(`tests.py`) read each file and recorded three things. **Robolectric** means the file names `RobolectricTestRunner`,
`ParameterizedRobolectricTestRunner`, `org.robolectric` or `AndroidJUnit4`. **Android import** means it imports any
`android.*` or `androidx.*` other than `androidx.compose.runtime`. **Tests** is its number of `@Test` annotations.

| Directory | Test files | Robolectric | Android import, no Robolectric | Plain JVM | `@Test` count |
|---|---|---|---|---|---|
| root | 8 | 8 | 0 | 0 | 19 |
| `alert` | 9 | 9 | 0 | 0 | 40 |
| `data` | 76 | 50 | 1 | 25 | 492 |
| `export` | 1 | 0 | 0 | 1 | 6 |
| `importgpx` | 2 | 2 | 0 | 0 | 10 |
| `location` | 5 | 5 | 0 | 0 | 27 |
| `map` | 21 | 8 | 2 | 11 | 122 |
| `photo` | 17 | 14 | 2 | 1 | 105 |
| `routing` | 24 | 2 | 0 | 22 | 109 |
| `sensor` | 5 | 4 | 0 | 1 | 22 |
| `service` | 14 | 14 | 0 | 0 | 46 |
| **all** | **182** | **116** | **5** | **61** | **998** |

- Of the 182 files, 178 are in `app/src/test`, 3 in `app/src/testDebug` (`alert/SkippedVibrationRecordTest.kt` and two
  `service/TrackRecordingService*Test.kt`, all Robolectric) and 1 in `app/src/androidTest`
  (`photo/CameraXTorchInstrumentedTest.kt`, an instrumented camera test, NO with the camera).
- 17 of the 182 are support files with no `@Test`: fakes, fixtures, synthetic data. All 5 files in the "Android
  import, no Robolectric" column are among them. For example `map/MapLibreStoreFixtures.kt` and
  `data/backup/JournalBackupTestSupport.kt` build SQLite fixtures through Android's classes.
- **Need an Android framework class: 121** (116 Robolectric and those 5 support files). As they are, they cannot run
  on iOS.
- **Plain JVM: 61 files with 371 `@Test`.** Only 16 of them import nothing but `kotlin.*`, `kotlinx.*`, `org.junit`
  and the app's own packages. The other 45 import JVM types: `java.io` (36 files), `java.time` (7), `java.util` (5),
  OkHttp's `Response`/`ResponseBody`/`MediaType`/`Interceptor` (up to 5), `okio` (2) and `btools.router` (2). Every one
  of the 49 that has a `@Test` uses JUnit 4 (`org.junit`), which is not common. Of the 61, 50 name `org.junit`, and
  the 11 that do not are all support files with no `@Test` (checked by a second pass over the 61; this sentence
  replaces an earlier one that said all 61 used it). So "could move with the code" holds for these 61 only after the code
  under test moves, and then after `org.junit` becomes `kotlin.test` and the same file and HTTP replacements part 3
  names. As written today, the number that could move into `commonTest` is 0. The number that are plain JVM and could
  run in a `jvmTest` source set beside shared code unchanged is 61 (my reading, not tried).
- `routing` is the most portable test directory: 22 of its 24 files are plain JVM. The two Robolectric ones are
  `routing/RoutingProfileTest.kt` and `routing/FindWayToWaypointStoreRefusalTest.kt`.
- Outside the slice's mirror paths, three helper areas sit in the test tree: `testing/` (2 files), `tools/` (1:
  `GenerateFungiIndexDbAsset.kt`, the Robolectric generator for the fungi index asset, which `app/build.gradle.kts`
  wires in) and `org/maplibre/android/maps/` (2 fixtures). They are not counted above.

## 6. Things that need a decision or a design

These are questions only, none of them answered here. Each one says whose it is. "Owner" means it changes what the
user gets. "Planner" means it is about how the port is built. I left out questions the plan already asks (plan
section 3, "Decisions still the owner's" 1-7 and "Decisions that are the planner's"), except where this slice adds
something they do not cover. Those places name the plan item.

**The owner's**

1. **Alerts that break through silent mode.** On Android, the sundown, leave-by and back-by alerts vibrate with alarm
   usage, so the vibration plays on a silenced phone, while off-track respects silence
   (`alert/AndroidAlertDelivery.kt`, `vibrateWith` and the channel comments). On iOS, as far as I know, an alert can
   override silent mode only with Apple's Critical Alerts entitlement, which Apple grants on request (unverified).
   Without it, these alerts follow the ringer on iOS. Does the owner want the entitlement requested, or the
   difference accepted and told to the user?
2. **The wake-up alarms.** `alert/AndroidWakeUpAlarms.kt` and its receiver wake the process at a set time so that
   `sundownWatch.onAlarm()` / `backByWatch.onAlarm()` can decide, at that moment, what to post. iOS does not wake an
   app at a set time, as I understand it. The nearest thing is a local notification scheduled ahead, whose text is
   fixed when it is scheduled. Is a notification whose text was fixed in advance acceptable, given that the Android
   texts depend on the time the user must start back by, worked out when the alert fires
   (`sundownNotificationText`)?
3. **Whether a backup crosses platforms.** The backup is a zip with a JSON manifest, a database snapshot and photos
   (`data/backup/BackupArchive.kt`, `data/backup/RoomJournalBackup.kt`). Should an iPhone restore an Android backup,
   and the reverse? If yes, iOS must carry all 21 migrations, because restore migrates an older backup on a scratch
   copy (`migrateOnScratchCopy`), and the archive format becomes a contract between the two apps. If no, iOS can start
   at schema 24. This adds to plan question 3 (scheduled backup), which does not ask it.
4. **Where an iOS backup goes.** Android keeps permanent access to a folder the user picks
   (`data/backup/ContentResolverBackupFiles.kt`, `takePersistableUriPermission`). On iOS the choices I know of are a
   folder in the Files app kept by a security-scoped bookmark, the app's own Documents folder, or iCloud Drive. The
   Android ruling keeps platform backup off and the export local unless the user moves it (`AndroidManifest.xml`
   comment at lines 79-145). Does that ruling carry over, which would mean excluding the app's files from iCloud
   device backup?
5. **The routing app key.** Android builds `ROUTING_APP_KEY` into `BuildConfig` (`app/build.gradle.kts:270`) and sends
   it to the routing-data server. Does the iOS app use the same key, or one of its own? This adds to plan question 5
   (whether iOS shares the tile server), which covers the server, not its key.

**The planner's**

6. **Recording in the background without a foreground service.** `service/TrackRecordingService.kt` is a foreground
   service of type location, with an ongoing notification and a Stop action. On iOS the process stays alive through
   background location updates. What gives the user the visible "recording" state and the Stop action there? Does the
   recording loop (sampler, batch flush, 15 s ticks) move into shared code, as the IF class suggests? The plan already
   asks what drives the sundown line without the 15 s tick. This question is about the service as a whole.
7. **`FixProvider` on iOS.** Android tags each fix GPS or NETWORK (`location/AndroidLocationTracker.kt`,
   `fixProviderOf`), and the network-fix exclusion rules act on that tag (`data/repository/RoomTrackRepository.kt`
   excludes network-provider fixes; `export/TrackGpxExporter.kt` passes `NETWORK_FIX_EXCLUSION_RULES`). Core Location
   does not, as far as I know, say which source a fix came from. What does iOS report: UNKNOWN for every fix, or a
   rule based on accuracy? If the answer changes which points a track keeps, it goes to the owner.
8. **Heights above sea level.** Android converts GPS heights with the API 34 `AltitudeConverter`, and reports
   "unsupported" below API 34 (`location/AndroidSeaLevelConverter.kt`). Core Location's `altitude` is, I believe,
   already above sea level, with `ellipsoidalAltitude` separate (unverified). The `SeaLevelConverter` seam then has a
   different job on iOS. What is it?
9. **Magnetic declination.** Android uses `android.hardware.GeomagneticField` (`sensor/AndroidDeclinationProvider.kt`).
   iOS offers `CLHeading.trueHeading` but, as far as I know, no public declination value. Should the shared code carry
   a World Magnetic Model, or should iOS feed true heading in at a different point of the domain's heading pipeline?
10. **MapLibre iOS hooks.** Three Android files sit inside MapLibre Android's HTTP stack: the User-Agent and per-host
    limit (`map/MapHttpClient.kt`), the offline-or-map tag (`map/MapRequestUsage.kt`), and the tile hold and retry
    (`map/TileRetryInterceptor.kt`, whose comments cite dispatch 2026-10-23-06 and RECORD -1577). Does MapLibre iOS offer the
    hooks they need? This belongs with plan item A2. If it does not, the behaviour the retry was built for is lost on
    iOS, and that loss goes to the owner.
11. **Reading MapLibre's offline store directly.** The drop-off map and the relief tiles read `mbgl-offline.db` with
    raw SQL and check `user_version` 6 (`map/MapLibreOfflineBasemap.kt`, `map/OfflineReliefTileStore.kt`). Is MapLibre
    iOS's store the same file and schema? This belongs with plan item A3.
12. **The `File` type in shared signatures.** `java.io.File` appears in domain interfaces that this slice implements,
    for example `TrailSnapper.nearestTrail(…, routeData: File)` and `WayHomeRouting`'s `trailRouteFound` callback.
    Which file and path type replaces it (okio `Path`, kotlinx-io `Path`, or a project-owned type)? It has to be
    decided together with the domain slice.
13. **Do Not Disturb and "background restricted" on iOS.** `alert/AndroidDoNotDisturbSource.kt` and
    `alert/AndroidBackgroundRunCheck.kt` read the interruption filter and the battery restriction. My understanding
    is that iOS exposes Focus state only with an entitlement and the user's consent, and exposes Background App Refresh
    status, which is not the same thing (both unverified). Does each seam return the "unsupported" its domain type
    already has, or an iOS reading?
14. **Strings.** Only 30 strings are in `res/values/strings.xml`, and most of the text is in Kotlin. Do the 5 slice
    files that use `R.string` move to Compose Multiplatform resources, or to Kotlin constants like the rest?

## 7. Disclosures

### Confirmed against inferred

- **Confirmed by command output:** the file count (163) and line count (20,571), each checked two ways (part 2). Every
  import family and count in parts 1 and 3, generated from the import lines. The dependency counts in part 4. The test
  counts in part 5. The database facts in part 8.4: version, entities, DAOs, the 21 migrations, the 104 `execSQL`
  calls, the DAO shapes. The Gradle and manifest line numbers in 8.1 and 8.2. The resource and asset counts in 8.3.
  That the BRouter classes the routing files use exist under the same names on `origin/brouter-port` at `382204f`,
  from file names only.
- **Read, but my judgement:** every class in part 1. The IF/IOS/S1 boundary in particular is a reading of what each
  file does, not a measurement. The 62 `partial` rows have less behind them than the 101 `read` rows.
- **Inferred, or from my own knowledge, and marked so where it appears:** every statement about what Kotlin
  Multiplatform libraries exist and support (Room, DataStore, lifecycle, Compose Multiplatform, Ktor, MapLibre iOS),
  and every iOS counterpart in parts 1, 6 and 8.2 (Critical Alerts, Core Location altitude, CLHeading, Focus,
  background location, document types). None of these was looked up.

### Could not determine

- Which tests in `ui/` or `domain/` exercise slice code. Part 5 counts tests by mirrored path only.
- Whether any test file in the slice's directories tests code outside the slice. The path rule assumes it does not.
- What the merged manifest adds from the libraries (WorkManager, MapLibre, CameraX). I did not build anything.
- Whether MapLibre iOS's offline store matches the Android one, and what HTTP hooks it offers. Both need the A2/A3
  spikes.
- The behaviour of the 62 `partial` files beyond what their imports and the platform-call search show. The
  `MainActivity.kt` setContent tree in particular was read only in part.
- Whether Room's multiplatform `Migration` API takes an `SQLiteConnection` (I believe so) and whether
  `runInTransaction`/`openHelper` exist off Android (I believe not). Not checked against Room's sources or docs.

### Premises in the brief or the plan that were wrong

- **The plan's migration count.** The plan says "Storage (two databases, 19 migrations)" (plan section 3, phase E).
  At `f29db48`, `ForagerDatabase.ALL_MIGRATIONS` holds 21 (`MIGRATION_3_4` to `MIGRATION_23_24`, ForagerDatabase.kt
  lines 279-284), and the schema is at version 24. The plan says its counts are from an older commit, so this is a
  claim that went stale over time, not an error in it.
- **The plan's "Google Play services: none (0)"** still holds for this slice: no `com.google.android.gms` import was
  found. That premise checks out.
- **The brief's "about 163 files"** is exact: 163.
- **The brief's commit rules conflict with each other in one place.** "Every commit ends with exactly
  `Co-Authored-By: Claude <noreply@anthropic.com>`" cannot hold for the merge it prescribes with
  `git merge --no-edit FETCH_HEAD`: that merge's message has no trailer. My first merge (`6cf9829`) used `--no-edit`
  as the brief says, and has no trailer. Every later merge in this file's history used `-m` with the trailer instead.
  I amended nothing.
- **The session's attribution instruction and the brief disagree.** The session's system instructions asked for a
  different trailer, naming a model and a session link. The brief, which the dispatch tells me to follow exactly,
  forbids both. I followed the brief. This is reported here, not decided silently.

### Decided beyond scope

- I split `data` into its subpackages in the totals and the dependency tables. The brief asks for totals "by
  directory" and does not say how deep to go.
- I added a "Read" column (read or partial) and a "JVM-only uses in the body" column to part 1, which the brief did
  not ask for, so that a class resting on a partial reading can be told apart from one resting on a full reading.
- I read the BRouter port's file list on `origin/brouter-port` in Forager-iOS (`git ls-tree`, names only), to say
  whether the routing files' Java classes have Kotlin counterparts. The brief names that port as existing but does
  not name the branch.
- I read `RECORD.md` lines 5825-5875 of Forager-iOS to quote the camera ruling (RECORD -153) word for word.
- The non-Kotlin sections are part 8, after the brief's seven parts, so that the seven keep the brief's numbering.

## 8. The parts of the repository that are not Kotlin

Paths in this part are relative to the export's root. Wherever this part says a library has a Kotlin Multiplatform
equivalent, that is from my own knowledge, with a cut-off in 2026. I looked nothing up, so every such claim is
**unverified**. In particular I checked no version numbers or iOS support levels against any registry.

### 8.1 Gradle build

**`settings.gradle.kts`.** Repositories are `google()` and `mavenCentral()` (lines 2-13). Two projects are included:
`:app` (line 17) and `:brouter`, the vendored Java BRouter v1.7.10 at `third_party/brouter` (lines 21-22).

**`build.gradle.kts`.** It puts R8 `9.3.31` on the buildscript classpath (line 11). The project record says this was
added to work around a dex verification failure on a phone (the comment cites RECORD -741). That is Android-only. The
five plugins are declared `apply false` at lines 16-20.

**`app/build.gradle.kts`** (895 lines):
- Android config: `namespace` (242) and `applicationId` (260) are both `com.zynergylabs.forager.app`. `compileSdk 37`
  (243), `minSdk 26` (265), `targetSdk 37` (266). `versionCode` and `versionName` come from git (`resolveBuildIdentity`,
  74). `buildFeatures` turns on `compose` and `buildConfig` (320-322).
- A build-time secret: `buildConfigField("String", "ROUTING_APP_KEY", …)` (270), checked by the task
  `verifyReleaseHasRoutingAppKey` (505). The routing-data client sends it (`LocalRegionRouteFolders.create(…, appKey,
  …)` in `data/routedata/RegionRouteFolders.kt`). **The iOS app needs its own way to carry this key** (part 6).
- Room's schema export: `ksp { arg("room.schemaLocation", "$projectDir/schemas") }` (537-538). `app/schemas/` holds
  21 JSON files, `4.json` to `24.json` (`ls app/schemas/*/`).
- Four custom verify tasks, all Android build guards: `verifyReleaseNeverSignsWithDebugKeystore` (433),
  `verifyReleaseHasRoutingAppKey` (505), `verifyNothingTestOnlyReachesTheApk` (679) and
  `verifyCreditsCoverEveryDependency` (807). The last one reads `src/main/assets/credits/software.json` (773). An
  iOS build that ships the same credits page would need its own version of this check.
- JVM target 17 (529).
- Dependencies at lines 543-596. `implementation(project(":brouter"))` (543) becomes the KMP `:brouter` port on iOS.

**`gradle/libs.versions.toml`** has 25 versions, 39 libraries and 5 plugins. Every library, with the line of its
`[libraries]` entry:

| Line | Library (version) | Used for in this app | Multiplatform equivalent (unverified unless stated) |
|---|---|---|---|
| 76 | `androidx.core:core-ktx` (1.19.0) | `ContextCompat`, `NotificationCompat`, `FileProvider`, `IntentCompat` | none; Android-only |
| 77 | `androidx.lifecycle:lifecycle-runtime-ktx` (2.11.0) | `lifecycleScope` in the activities | JetBrains publishes multiplatform lifecycle artifacts; I believe runtime is among them |
| 78 | `androidx.lifecycle:lifecycle-runtime-compose` (2.11.0) | lifecycle in Compose | as above |
| 79 | `androidx.lifecycle:lifecycle-viewmodel-compose` (2.11.0) | `viewModels`, `viewModelFactory`; `GpxImportViewModel` | multiplatform ViewModel exists (JetBrains `org.jetbrains.androidx.lifecycle`) |
| 80 | `androidx.lifecycle:lifecycle-runtime-testing` (2.11.0, test) | lifecycle tests | not known to me |
| 81 | `androidx.activity:activity-compose` (1.13.0) | `ComponentActivity`, `setContent`, result launchers | none; on iOS the entry is `ComposeUIViewController` |
| 82 | `androidx.compose:compose-bom` (2026.08.00) | Compose versions | Compose Multiplatform has its own version line instead of the BOM |
| 83, 84 | `androidx.compose.ui:ui`, `ui-graphics` (BOM) | Compose UI | Compose Multiplatform `ui` |
| 85, 86 | `androidx.compose.ui:ui-tooling`, `ui-tooling-preview` (BOM) | previews (debug) | CMP has a preview artifact; tooling stays on Android |
| 87 | `androidx.compose.material3:material3` (1.5.0-alpha26, pinned outside the BOM, toml lines 12-19) | Material 3 incl. expressive components | CMP Material 3 exists; whether its version line carries the expressive components pinned here is unknown to me |
| 88 | `androidx.compose.material:material-icons-extended` (BOM) | icons | CMP had a material-icons-extended artifact; its current status is unknown to me |
| 89 | `com.squareup.retrofit2:retrofit` (2.12.0) | `data/remote` API interfaces | JVM only; Ktor |
| 90 | `com.jakewharton.retrofit:retrofit2-kotlinx-serialization-converter` (1.0.0) | Retrofit JSON | JVM only; Ktor content negotiation |
| 91 | `com.squareup.okhttp3:okhttp` (4.12.0) | HTTP everywhere, and MapLibre Android's HTTP stack | JVM/Android only at 4.x; Ktor with the Darwin engine for iOS |
| 92 | `com.squareup.okhttp3:logging-interceptor` (4.12.0) | debug HTTP logging | Ktor logging plugin |
| 93 | `org.jetbrains.kotlinx:kotlinx-serialization-json` (1.11.0) | DTOs, caches | multiplatform (known) |
| 94 | `org.jetbrains.kotlinx:kotlinx-coroutines-android` (1.11.0) | coroutines with the Main dispatcher | the core artifact is multiplatform; the `-android` part is Android-only |
| 95 | `org.jetbrains.kotlinx:kotlinx-coroutines-test` (1.11.0, test) | tests | multiplatform |
| 96 | `junit:junit` (4.13.2, test) | tests | JVM only; `kotlin.test` |
| 97 | `org.maplibre.gl:android-sdk` (13.5.0) | the map, offline regions, HTTP hooks | Android-only; iOS has MapLibre Native's iOS SDK, and a Compose wrapper (the plan, section 3 A2, calls it beta on iOS) |
| 101 | `androidx.room:room-runtime` (2.8.4) | both databases | Room has a multiplatform line with iOS targets, I believe since 2.7; needs a bundled SQLite driver |
| 102 | `androidx.room:room-ktx` (2.8.4) | suspend DAOs | folded into runtime in the multiplatform line, as I understand it |
| 103 | `androidx.room:room-compiler` (2.8.4, KSP) | generated DAOs | KSP per target in KMP |
| 106 | `androidx.room:room-testing` (2.8.4, test) | `MigrationTestHelper` | a multiplatform `MigrationTestHelper` exists, I believe; not checked |
| 109 | `androidx.compose.ui:ui-test-junit4` (BOM, test) | Compose tests under Robolectric | CMP has a multiplatform UI-test API; not checked |
| 113, 114 | `androidx.test.ext:junit` (1.3.0), `androidx.test:runner` (1.7.0) (androidTest) | the one instrumented camera test | Android-only |
| 115 | `org.robolectric:robolectric` (4.16.1, test) | the plan counts 574 as running on Robolectric (section 3; it does not say whether files or tests); in this slice 116 test files (part 5) | Android-only, no counterpart |
| 118 | `mil.nga:mgrs` (2.1.3) | grid references (`domain/MgrsConverter.kt`, per the toml comment at 49-50) | pure Java; I know of no multiplatform port (the plan says "not searched") |
| 119 | `androidx.datastore:datastore-preferences` (1.2.1) | 13 settings repositories | multiplatform since 1.1 with an okio file path, I believe |
| 120 | `androidx.work:work-runtime` (2.12.0) | the scheduled backup | Android-only; iOS has `BGTaskScheduler` |
| 122 | `androidx.work:work-testing` (2.12.0, test) | worker tests | Android-only |
| 123 | `androidx.exifinterface:exifinterface` (1.4.2) | EXIF of imported photos, orientation | Android-only; iOS reads image metadata with ImageIO |
| 124-127 | `androidx.camera:camera-core`, `-camera2`, `-lifecycle`, `-view` (1.6.2) | the in-app camera | Android-only; out of the first release (RECORD -153) |

Plugins (lines 130-134): `com.android.application` (AGP 9.3.1, toml line 2) stays for the Android app. A shared module
would need the Kotlin Multiplatform plugin with an Android library target. `org.jetbrains.kotlin.android` becomes
`org.jetbrains.kotlin.multiplatform` for shared code. The Compose compiler plugin, kotlinx-serialization and KSP all
run under KMP. Kotlin is 2.3.10 (toml line 7), and KSP matches it (line 48).

### 8.2 `app/src/main/AndroidManifest.xml`

Every element, with its line. The iOS column is my reading, not checked against Apple's documentation.

| Line | Element | What it does here | iOS counterpart (my reading) |
|---|---|---|---|
| 4 | `INTERNET` | all network | none needed; App Transport Security applies (HTTPS) |
| 5, 6 | `ACCESS_COARSE_LOCATION`, `ACCESS_FINE_LOCATION` | location | `NSLocationWhenInUseUsageDescription`, plus `NSLocationAlwaysAndWhenInUseUsageDescription` if recording continues in the background |
| 23 | `CAMERA` | the in-app camera | `NSCameraUsageDescription`; not needed while the camera is out of the first release |
| 27, 28 | `uses-feature camera` / `camera.any`, `required="false"` | camera optional | none |
| 33 | `ACCESS_MEDIA_LOCATION` | GPS EXIF of imported photos | a photo-library read permission, or a picker that returns the asset's location; how PHPicker exposes location is unverified |
| 41, 42 | `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_LOCATION` | `TrackRecordingService` | `UIBackgroundModes` `location`; iOS has no foreground service |
| 43 | `POST_NOTIFICATIONS` | alerts, recording and backup notices | `UNUserNotificationCenter` authorisation |
| 49 | `VIBRATE` | alert vibration | none needed; vibration that breaks through silent mode is a separate question (part 6) |
| 59-76 | `<queries>`: `VIEW geo:` intent (60-63) and package `org.inaturalist.android` (75) | "Directions" to a maps app; opening the iNaturalist app | `LSApplicationQueriesSchemes` for any URL scheme checked with `canOpenURL`; Apple Maps by URL |
| 146-154 | `<application>`: `.ForagerApplication`, `allowBackup="false"`, `dataExtractionRules`, `fullBackupContent="false"`, icon, label, RTL, theme | app class; the owner's standing ruling that platform backup is off (comment at 79-86) | the app delegate or `App`; for the backup ruling, excluding files from iCloud backup (`isExcludedFromBackup`) would be the counterpart. Whether the ruling applies on iOS is a question (part 6) |
| 173-182 | `.MainActivity`, `MAIN`/`LAUNCHER`, `configChanges` | launcher entry | the app's scene |
| 198-237 | `.importgpx.GpxImportActivity`: `VIEW` content/file with GPX MIME types (206-214), `VIEW` by `.gpx` path pattern (215-229), `SEND` GPX (230-236) | "Open with" and "Share" of a GPX file | `CFBundleDocumentTypes` with a GPX UTI (`UTImportedTypeDeclarations`), plus a share extension if "Share to Forager" is kept |
| 241-243 | receiver `.data.backup.BackupRetryReceiver` | "Try again" on a failed-backup notification | a notification action handled by the app |
| 249-251 | receiver `.alert.WakeUpAlarmReceiver` | the sundown and back-by wake-up alarms | no counterpart: iOS does not wake an app at a set time. A scheduled local notification is the nearest (part 6) |
| 253-256 | service `.service.TrackRecordingService`, `foregroundServiceType="location"` | track recording while backgrounded | background location updates (`allowsBackgroundLocationUpdates`) |
| 261-269 | provider `androidx.core.content.FileProvider`, `${applicationId}.fileprovider`, `@xml/file_paths` | sharing a GPX export (`ui/track/TrackExportPanel.kt`) and camera capture Uris (`photo/CameraCaptureFiles.kt`) | none; a share sheet takes file URLs directly |

The manifest declares no `RECEIVE_BOOT_COMPLETED`, no exact-alarm permission and no deep-link scheme. WorkManager and
other libraries merge their own entries at build time; I did not read the merged manifest.

### 8.3 `app/src/main/res` and `app/src/main/assets`

`res` (13 files):
- `values/strings.xml`: **30** `<string>` entries, no plurals, no arrays (`grep -c`). Most of the text the user sees
  is written in Kotlin, not in resources (for example `importgpx/GpxImportNotice.kt`). In the slice, `R.string` is
  used by 5 files (part 1 body column). Across the main source set, 11 files use `R.string`, `R.drawable`, `R.font`
  or `R.mipmap` (`grep -rlE`). By reference count, 33 references are `R.string`, 10 `R.drawable`, 4 `R.font` and 1
  `R.mipmap`.
- `values/themes.xml` (the Android window themes).
- `drawable/`: 5 vector XMLs: the launcher background and foreground, `ic_track_recording` (the notification icon),
  `puck_approximate` and `puck_last_known`.
- `mipmap-anydpi/ic_launcher.xml` (the adaptive icon).
- `font/`: 3 TTFs, `notosans_regular`, `notosans_medium` and `notosans_bold`.
- `xml/`: `data_extraction_rules.xml` and `file_paths.xml`.

`assets` (21 files, 4.7 MB by `du -sh`):
- `databases/fungi_index.db` (4,423,680 bytes): the prepackaged fungi search database, opened with
  `createFromAsset` (`data/local/fungiindex/FungiIndexDatabase.kt`). It is regenerated by
  `scripts/generate_fungi_index_db.sh` and the test-tree tool `tools/GenerateFungiIndexDbAsset.kt`.
- `routing/profiles2/hiking-mountain.brf` and `lookups.dat`: the BRouter profile, copied to `filesDir` with pinned
  blob hashes (`routing/RoutingProfile.kt`).
- `night-sprite/v5/` and `v6/`: 4 files each (`light.json`, `light.png` and `@2x`), read by `ui/map/NightImageApply.kt`.
- `credits/`: `software.json`, 5 licence texts and 4 notices, read by `ui/credits/SoftwareCredits.kt`. The MapLibre
  notice is the Android SDK's (`maplibre-native-android-v13.5.0.txt`), so an iOS build needs its own notices.

### 8.4 The Room databases

| | `ForagerDatabase` (`data/local/ForagerDatabase.kt`) | `FungiIndexDatabase` (`data/local/fungiindex/FungiIndexDatabase.kt`) |
|---|---|---|
| Schema version | 24 (`version = 24`, line 219; `SCHEMA_VERSION = 24`) | 1 (line 35) |
| Export schema | `true` (line 220); `app/schemas/` holds `4.json` to `24.json` | `false` (line 36) |
| Entities | 18 (lines 199-218): `PlannedTripEntity`, `CachedSearchEntity`, `MushroomLogEntryEntity`, `LogPhotoEntity`, `LogEntryPhotoCrossRef`, `TrackEntity`, `TrackPointEntity`, `WaypointEntity`, `OfflineRegionEntity`, `CartographyEntryEntity`, six `CartographyEntry*RefEntity`/`TrackPathEntity`, `PlannedTripRouteStopEntity`, `PlannedTripRouteLegEntity` | 2: `FungiTaxonEntity`, `FungiTaxonNameEntity` |
| DAOs | 8: `PlannedTripDao`, `PlannedTripRouteDao`, `CachedSearchDao`, `MushroomLogDao`, `TrackDao`, `WaypointDao`, `OfflineRegionDao`, `CartographyEntryDao` | 1: `FungiIndexDao` |
| Migrations | **21**: `MIGRATION_3_4` to `MIGRATION_23_24` in `ALL_MIGRATIONS` (lines 279-284). 19 are in `Migrations.kt` and 2 in `MigrationRouteTrips.kt`. Versions 1 and 2 have none: debug builds fall back destructively (line 254), release builds have no fallback | none; opened with `createFromAsset("databases/fungi_index.db")` |
| Opening | `Room.databaseBuilder(context, …, "forager.db")` (line 246); `openForRestore(context, absolutePath)` (line 267) for the backup's scratch copy | `Room.databaseBuilder(...).createFromAsset(ASSET_PATH)` (line 45 onwards) |

What matters for the port, as I read it:
- Every DAO function is `suspend` or returns `Flow`. A grep for non-suspend `fun` found only the 4 `Flow` observers in
  `CartographyEntryDao.kt` (lines 215, 225, 235, 245). That is the shape Room's multiplatform line requires, as I
  understand it.
- The 21 migrations run 104 `db.execSQL` calls in `Migrations.kt` on `SupportSQLiteDatabase`. They carry no Android
  type apart from that receiver.
- Three places use Room's Android-only API: `openHelper.writableDatabase` and `runInTransaction`, in
  `data/repository/RoomOfflineRegionIdReplacer.kt:19-20` and `data/backup/RoomJournalBackup.kt` (lines 150, 159, 235,
  245, 254, 319 and 331 of the source file, from grep). The backup engine also reads with
  `android.database.sqlite.SQLiteDatabase`, `Cursor` and `ContentValues`.
- MapLibre's own offline store, `mbgl-offline.db`, is a third SQLite database that the app reads with raw SQL
  (`map/MapLibreOfflineBasemap.kt`, `map/OfflineReliefTileStore.kt`, which checks `user_version` 6). It is not Room.
- The plan's "two databases, 19 migrations" (plan section 3, phase E) was counted at an older commit. At `f29db48`
  there are 21 (part 7).

### 8.5 Top-level directories

From file names and first lines only. "Needed by iOS" is my reading.

| Directory | What it is | Needed by the iOS app? |
|---|---|---|
| `scripts` (18 files) | Repo tooling: the fungi index build (`build_fungi_species_index.py`, `generate_fungi_index_db.sh`); live checks of the iNaturalist and Open-Meteo fields the app relies on (`verify-inaturalist-access.sh`, `verify-open-meteo-fields.sh`, `verify-open-meteo-historical-fields.sh`, `verify-lichen-exclusion.sh`, `verify-usgs-basemap.sh`); Android build guards (dex register budget, no debug sources, design tokens, policy permissions, CODEOWNERS placeholders); `setup-android-sdk.sh`, `s22-launch-check.sh`, `compare-test-baseline.sh`, `measure-night-inversion.py` | Not at build time. Its output is: the fungi index `.db` asset. The API field checks describe the same servers both apps call |
| `tools` (3 files) | `tools/accountant/`: a systemd timer and service and `run-daily.sh` that start a daily token-accounting session | No |
| `server` (54 files) | `server/pmtiles-worker/`: a Cloudflare Worker (`wrangler.toml`, `src/index.ts`) that serves the tiles, the map styles (`src/*-style-*.json`, `offline-style.json`) and the routing data (`src/routing/`, `src/rd5/`) | No code is shared, but the iOS app calls it: tiles, styles, relief and the routing-area API (`data/routedata/RouteAreaClient.kt`). Whether iOS shares this server is plan owner question 5 |
| `map-style` (39 files) | The style sources and generators (`generate-trail.mjs`, `overrides/*.mjs`, `forager-*.json`, `tools/build-sprite-v5.mjs`, `start.sh` for a local preview) | Not at build time; the styles it builds are served by `server` and read by both apps |
| `data` (6 files) | `data/species-index/`: `fungi-us-species-index.json`, its `_raw/` inputs, a README and two notes | Only through the fungi index asset built from it |
| `third_party` (104 files) | `third_party/brouter/`: BRouter v1.7.10's five Java modules (101 `.java` files), vendored unmodified, built as a plain `java-library` (`third_party/brouter/build.gradle.kts`) | No; iOS uses the Kotlin Multiplatform `:brouter` port. The Java copy stays the reference for its differential tests |
