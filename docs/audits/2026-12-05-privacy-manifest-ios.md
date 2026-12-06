# The app's privacy manifest (`PrivacyInfo.xcprivacy`): pre-build (dispatch `2026-12-05-privacy-manifest-ios.md`)

Record: RECORD -315 and -318 (the release item: "a `PrivacyInfo.xcprivacy` with a reason for `systemUptime`"), -320 (this
dispatch), -289 (the database kept out of iCloud backup as a privacy feature). Read from the remote: the dispatch and those
entries on `records-after-236` (b41ad8c); the rules dispatch `2026-12-04-repositories-ios-build.md` and the rules it points
to. Branch `app-privacy-manifest` from `origin/app` 3df98a6, in its own worktree. Each claim is marked **read** (a document
or source file), **observed** (a CI artifact's contents) or **inferred**.

## 1. Apple's rules, from Apple's documentation (read 2026-12-05)

Read on developer.apple.com through the pages' JSON form:

- "Privacy manifest files" (`/documentation/bundleresources/privacy-manifest-files`): the file is named
  `PrivacyInfo.xcprivacy` ("the required file name for bundled privacy manifests"), a property list with four top-level
  keys: `NSPrivacyTracking` (Boolean), `NSPrivacyTrackingDomains` (array of strings; needed when tracking is true),
  `NSPrivacyCollectedDataTypes` (array of dictionaries), `NSPrivacyAccessedAPITypes` (array of dictionaries). It must be in
  the target's resources.
- "Placing content in a bundle" (`/documentation/bundleresources/placing-content-in-a-bundle`): on iOS a privacy manifest
  goes at the bundle's root (`/`).
- "Describing use of required reason API" (`/documentation/bundleresources/describing-use-of-required-reason-api`): each
  category used gets one dictionary with `NSPrivacyAccessedAPIType` and `NSPrivacyAccessedAPITypeReasons`; "If you use the
  API in your app's code, then you need to report the API in your app's privacy manifest file"; "For each executable or
  dynamic library in an app that uses a required reason API, the bundle that includes the executable or dynamic library
  needs to include a privacy manifest file that reports the API"; reasons "must ... accurately reflect your use of each of
  these APIs"; since 1 May 2024 App Store Connect does not accept apps that use them undescribed; for a use not listed,
  "submit a request for a new approved reason" (`https://developer.apple.com/contact/request/privacy-manifest-reason/`).
- `NSPrivacyAccessedAPIType` (`/documentation/bundleresources/app-privacy-configuration/nsprivacyaccessedapitypes/nsprivacyaccessedapitype`):
  the five categories, their APIs and reasons. The ones that matter here, verbatim in substance:
  - **File timestamp** (`NSPrivacyAccessedAPICategoryFileTimestamp`): `creationDate`, `modificationDate`,
    `fileModificationDate`, `contentModificationDateKey`, `creationDateKey`, `getattrlist`, `getattrlistbulk`,
    `fgetattrlist`, `stat`, `fstat`, `fstatat`, `lstat`, `getattrlistat`. Reasons: DDA9.1 (display timestamps to the
    person), **C617.1** ("access the timestamps, size, or other metadata of files inside the app container, app group
    container, or the app's CloudKit container"), 3B52.1 (files the user granted, e.g. a document picker), 0A2A.1 (SDK
    wrappers only).
  - **System boot time** (`NSPrivacyAccessedAPICategorySystemBootTime`): `systemUptime`, `mach_absolute_time()`. Reasons:
    **35F9.1** ("measure the amount of time that has elapsed between events that occurred within the app or to perform
    calculations to enable timers"; not sent off-device, except elapsed times between in-app events), 8FFB.1 (absolute
    timestamps of in-app events, e.g. UIKit's), 3D61.1 (an optional bug report).
  - **Disk space** (`NSPrivacyAccessedAPICategoryDiskSpace`): `volumeAvailableCapacityKey` and its two variants,
    `volumeTotalCapacityKey`, `systemFreeSize`, `systemSize`, `statfs`, `statvfs`, `fstatfs`, `fstatvfs`, `getattrlist`,
    `fgetattrlist`, `getattrlistat`. Reasons: 85F4.1 (display disk space), E174.1 ("check whether there is sufficient disk
    space to write files, or to check whether the disk space is low so that the app can delete files when the disk space
    is low. The app must behave differently based on disk space in a way that is observable to users"), 7D9E.1 (an optional
    bug report), B728.1 (health research apps).
  - **Active keyboards** (`activeInputModes`): 3EC4.1, 54BD.1.
  - **User defaults** (`NSPrivacyAccessedAPICategoryUserDefaults`): `UserDefaults`. Reasons: **CA92.1** ("read and write
    information that is only accessible to the app itself"; not information written by other apps or the system),
    1C8F.1 (App Groups), C56D.1 (SDK wrappers), AC6B.1 (MDM keys).
- "Describing data use in privacy manifests" and "App privacy details on the App Store"
  (`https://developer.apple.com/app-store/app-privacy-details/`): "'Collect' refers to transmitting data off the device in
  a way that allows you and/or your third-party partners to access it for a period longer than what is necessary to
  service the transmitted request in real time."

## 2. Where the required-reason APIs are, found in the built binary (observed) and the code (read)

**The binary.** The `a1-3-simulator` artifact of app run 47504877522 (the merge 3df98a6 on `app`, success) holds `nm` of the
built app's code (`ForagerApp.debug.dylib`, a Debug simulator build; all the Kotlin framework, MapLibre Native, Skia and the
bundled SQLite are in it; the `ForagerApp` executable is Xcode's debug stub) and `strings` of it. Searched for every API of
section 1 (C functions as undefined symbols; Objective-C selectors and Foundation constants as strings and symbols):

| API | In the binary | Category |
| --- | --- | --- |
| `_stat`, `_fstat`, `_lstat` | undefined (called) | file timestamp |
| `_statfs`, `_fstatfs` | undefined (called) | disk space |
| `systemUptime` | selector string, twice | system boot time |
| `NSUserDefaults` (`_OBJC_CLASS_$_NSUserDefaults`), `standardUserDefaults` | undefined class, selector string | user defaults |
| `mach_absolute_time`, `fstatat`, `getattrlist*`, `statvfs`, `fstatvfs` | absent | none |
| the date and capacity keys, `systemFreeSize`, `systemSize`, `activeInputModes` | absent | none |

Also undefined and **not** on Apple's list: `_sysctlbyname`, `_gettimeofday`.

**Which code calls them.** The `.a` libraries inside the dependency klibs (from the Gradle cache, the versions this branch
pins) were searched member by member for the same names (observed), and the call sites read in their sources:

- **The bundled SQLite** (`androidx.sqlite:sqlite-bundled` 2.7.1, `libandroidXBundledSqlite.a`, member `sqlite3.o`; SQLite
  3.50.1): `_stat`, `_fstat`, `_lstat`, `_statfs`, `_fstatfs`, `_sysctlbyname`. In SQLite 3.50.1's `src/os_unix.c` (read):
  `stat`/`fstat`/`lstat` read the database files' identity, size and mode; `statfs` (line 5714, `autolockIoFinderImpl`;
  line 7885, the proxy-lock path) and `fstatfs` (line 6463, `unixOpen`) read the **file system's type name and its
  read-only and local flags** (`f_fstypename`, `MNT_RDONLY`, `MNT_LOCAL`) to choose a locking method. Never free or total
  space. These are compiled in because `SQLITE_ENABLE_LOCKING_STYLE` defaults to 1 on Apple (os_unix.c lines 62 to 70).
  The files are Forager's database and its `-wal`/`-shm` (Application Support, inside the app container).
- **MapLibre Native** (FFI 0.202610.0, `libmaplibre-native-c.a`): `local_glyph_rasterizer.mm.o` takes `NSUserDefaults`
  (read in `platform/darwin/core/local_glyph_rasterizer.mm` line 90: `[[NSUserDefaults standardUserDefaults]
  stringArrayForKey:@"MLNIdeographicFontFamilyName"]`, a font-name setting in the app's own defaults, never written by
  Forager); `mbtiles_file_source.cpp.o` calls `stat` (source line 315: whether an `mbtiles://` file exists; Forager's
  style has no sources); `mtl.cpp.o` carries the `systemUptime` selector (metal-cpp's `NS::ProcessInfo` selector table;
  whether called is not determined). Its `sqlite3.c.o` also names these, but RECORD -273's strip removes it from the
  framework (app.yml gates that MapLibre's SQLite is not in the app). MapLibre's own iOS SDK manifest
  (`platform/ios/PrivacyInfo.xcprivacy`, read) declares exactly C617.1, 35F9.1 and CA92.1; that file is not in the FFI
  library this app links, so the app's manifest declares them.
- **Skia and ICU, through Compose Multiplatform** (skiko 0.150.2): `libskia.a` names `_stat`, `_fstat` and
  `_mach_absolute_time`; `libicu.a` and `libskunicode_icu.a` name `_stat`; `libdng_sdk.a` names `_mach_absolute_time`. The
  linked app has no `mach_absolute_time` (the linker dropped those members, observed); `stat`/`fstat` there read file size
  and existence (inferred from Skia's `SkOSFile`; not read line by line), of files in the app's bundle or container.
- **MapLibre Compose** 0.20.0 (read, its `iosMain`/`appleMain` at the tag): `AppleMapPresentation.kt` line 220 sends frame
  times as `NSProcessInfo.processInfo.systemUptime` in nanoseconds to Compose's frame clock; `AppleMlnFfiSurfaceController`
  line 228 `uptimeSeconds()`.
- **This app's code** (read): `IosRecordingInputs.kt` line 20, `systemUptimeClock`, the recording's elapsed-realtime clock;
  `RecordingSession` (Forager `shared/` at the pin 2e4199692, read) uses it only to age the latest barometer reading
  (`pressureForPoint`: `now - reading.elapsedRealtimeNanos` within 2 s) and `LiveHeight` uses differences between readings;
  neither value is stored or sent. No other required-reason API in `app/src`, `iosApp` or the pinned `shared/` (which is
  `commonMain` only). Tests (`ForagerRepositoriesTest`, `IosPressureProviderTest`, `shared/src/iosTest`) call
  `attributesOfItemAtPath` and `systemUptime` but are not in the app.
- Not present: okio is not in the app's iOS link (no `okio` symbol, observed); no Kotlin klib in the dependency set
  names `NSUserDefaults` (observed), so the class reference is MapLibre's.

**Limits (stated).** The binary searched is a Debug simulator build; App Store Connect scans the Release device archive,
which is not built here. Inferred: the Release link only drops more code, so it can reference no API the Debug one does not,
but an API reached only in Release (none known) would be missed; the gate in section 5 runs on every build so a newly
linked API fails it. Selector strings show an API can be called, not that it is.

## 3. The reasons (proposed)

| Category | Reason | Why |
| --- | --- | --- |
| File timestamp | **C617.1** | `stat`/`fstat`/`lstat` read the size, mode and identity of files in the app's container: the database and its companions (SQLite), Skia's and ICU's files, MapLibre's mbtiles existence check. Nothing is displayed (not DDA9.1), nothing is user-picked (not 3B52.1). MapLibre's own SDK declares C617.1 for the same code. |
| System boot time | **35F9.1** | the recording's clock ages a barometer reading against now; MapLibre Compose times frames; both are elapsed time between in-app events or timers. Nothing derived leaves the phone. Not 8FFB.1: no absolute timestamp is made from it. |
| User defaults | **CA92.1** | MapLibre reads one key of the app's own defaults; Forager writes none; no App Group. |
| Disk space | **unclear: the owner's question below** | see section 4. |
| Active keyboards | none | not referenced. |

**Tracking:** `NSPrivacyTracking` false, `NSPrivacyTrackingDomains` empty: the app has no advertising or analytics code, no
App Tracking Transparency prompt, and connects to no tracking domain (inferred from the dependency list in
`gradle/libs.versions.toml` and `app/build.gradle.kts`, read: Compose, MapLibre Compose, Room and SQLite, coroutines,
atomicfu; none collects).

**Collected data:** `NSPrivacyCollectedDataTypes` empty. What that rests on: Apple's "collect" means sent off the device and
kept (section 1). Tracks, points, waypoints and barometer readings are written only to the on-phone database, which is
excluded from iCloud backup as a privacy feature (RECORD -289, gated in app.yml); the app's code has no URL (searched
`app/src`, `iosApp`: no `http`), the current map style is inline with no sources, and no export or upload exists on iOS.
**Not yet true for the future:** when a tile server is set (A2-3's variable, waiting on the owner per -320), the phone will
request tiles, which shows the server the area being viewed and the IP address. If the server only serves and does not keep
those, Apple's definition says nothing is collected; if it logs them, location may be "collected". That is the owner's call
when A2-3 lands, not now.

## 4. The question for the owner: SQLite's `statfs`/`fstatfs`

The bundled SQLite (the owner's "Bundled SQLite (Recommended)", RECORD -272) calls `statfs` and `fstatfs`, which Apple lists
under disk space. SQLite uses them to learn the file system's type and flags to pick a locking method, not to read space.
None of the four disk-space reasons says that. An Apple DTS engineer said exactly this about the same SQLite functions
(Apple Developer Forums thread 861564, "Required Reason API guidance for SQLite filesystem identification and locking on
iOS", read 2026-12-05): "None of the approved disk space reasons describes identifying a file system or choosing a locking
method", and pointed to the request form for a new approved reason. Others who ship SQLite declare E174.1 anyway: SQLCipher
(`sqlcipher-resources/PrivacyInfo.xcprivacy`, commit 46306ecf54, "for file timestamp + disk space usages") and Realm
(`Realm/PrivacyInfo.xcprivacy`) both list `NSPrivacyAccessedAPICategoryDiskSpace` with E174.1 (read). Without a disk-space
entry, an upload is expected to be refused (Apple: apps "that don't describe their use of required reason API ... aren't
accepted").

Options for the owner:

1. **Declare E174.1, as SQLCipher and Realm do**, and send Apple the new-reason request for SQLite's locking use, swapping
   when Apple approves one. The App Store accepts the upload; the declaration does not literally describe the use (Apple's
   DTS says no disk-space reason does), which Apple's article says reasons must.
2. **Send the request only, declare nothing for disk space until Apple answers.** Accurate, but the release upload is
   expected to be refused until Apple approves a reason, with no date.
3. **Use the iOS system SQLite instead of the bundled one.** Apple's DTS reply says the article does not describe
   declarations for calls inside iOS's own libraries, so no disk-space entry would be needed. This reverses RECORD -272
   (the owner's bundled-SQLite choice) and its gates, and is a larger change than this dispatch.

The manifest is not built until the owner answers; sections 5 and 6 are the plan either way.

## 5. The build, once answered (plan)

- `iosApp/ForagerApp/PrivacyInfo.xcprivacy`, an XML property list with the four top-level keys of section 1 and one
  `NSPrivacyAccessedAPITypes` entry per category of section 3 (plus disk space as the owner rules).
- `iosApp/project.yml`: the file in the app target's **resources** build phase, so it lands at `ForagerApp.app/` (the
  bundle's root). The target's `sources: path: ForagerApp` already holds the generated Info.plist; the manifest gets an
  explicit `buildPhase: resources` (the existing source entry excludes it, so it is listed once).
- `app.yml`, one gating step after the build, on the generated project and the built `.app`:
  - `ForagerApp.app/PrivacyInfo.xcprivacy` exists, `plutil -lint` passes; `NSPrivacyTracking` is false;
    `NSPrivacyTrackingDomains` and `NSPrivacyCollectedDataTypes` are empty arrays; `NSPrivacyAccessedAPITypes` maps
    exactly the expected categories to exactly the expected reason codes (no more, no fewer).
  - The binary side: the APIs of section 1 searched in the built app's code (undefined C symbols by `nm -u`, selectors
    and Foundation constants by `strings`/`nm`), each mapped to its category; every category found must be declared, so
    a newly linked required-reason API fails the build until a reason is chosen.
  - Controls, each a copy that must be refused by the same check: the manifest with a top-level key removed; with a
    category removed; with a reason changed; and the binary check run against a manifest missing the disk-space (or the
    boot-time) entry.
- `brouter.yml`: one comment line, if needed, so a push runs all three workflows, as the barometer did (e8d1513);
  `app.yml`'s branch list gains `app-privacy-manifest`.
- Simulator-checked. What a simulator build cannot show: the Release device archive App Store Connect scans; Xcode's
  privacy report; App Store Connect's acceptance.

## 6. Disclosures

- Model: this pre-build and the planned build are by one coder session; nothing here is reviewed.
- The binary evidence is from a CI artifact of `app` 3df98a6, not from a build of this branch; the branch's own run will
  print the same search.
- Not determined: whether metal-cpp's `systemUptime` selector is ever sent; Skia's and ICU's `stat` call sites were not
  read line by line.
- Nothing was built or run locally beyond reading files and `strings` on static libraries (Linux, not evidence for iOS).

## 7. The owner's answer, and the switch to iOS's SQLite: pre-build (RECORD -322)

The owner, 2026-12-05, verbatim choice: **"Switch to iOS's SQLite"** (RECORD -322, superseding the SQLite choice of -272 and
the one-SQLite choice of -273). Sections 4 and 5 stand as written; where this section differs, this section holds. Read for
it: RECORD -272, -273, -289, -291, -322 on `records-after-236`; `app/build.gradle.kts`, `shared/build.gradle.kts`,
`iosApp/project.yml`, `tools/strip-maplibre-sqlite.sh`, `app/src/iosDatabase/.../ForagerDatabaseIos.kt`, the database tests
and their platform files, `app.yml`'s framework and bundle gates, all at `origin/app` 3df98a6 (merged, unchanged). `app` has
not moved since this branch was cut.

### 7.1 The change

- **Room's driver.** `foragerDatabaseBuilder` (the one file the app and `:shared`'s iOS tests compile) sets
  `NativeSQLiteDriver()` (`androidx.sqlite.driver`, artifact `androidx.sqlite:sqlite-framework` 2.7.1) instead of
  `BundledSQLiteDriver()`. Its signature, and `ForagerRepositories` (the holder J uses), do not change. `sqlite-framework` is
  already in the app's graph (read: `room3-runtime-iossimulatorarm64` 3.0.3's module names `sqlite-framework` 2.7.0, which
  resolves to 2.7.1); it is named in the catalog and in `:app`'s `iosMain` as the bundled one was. `sqlite-bundled` leaves
  `:app` entirely.
- **The link.** `sqlite-framework`'s cinterop klib carries linker options for `linux` and `osx` only, none for `ios` (read:
  its manifest), so an iOS consumer names the system library itself: `-lsqlite3` in `iosApp/project.yml`'s
  `OTHER_LDFLAGS` (the app), and as a linker option on `:app`'s and `:shared`'s iOS test executables (Gradle), so the
  simulator tests run the library the app links. The framework is static and links nothing itself.
- **The tests' own SQLite.** `:shared`'s `commonTest` names `sqlite-bundled` today, so the iOS test binary carries a SQLite
  of its own, and with it statically linked every `sqlite3_*` call, the native driver's too, would bind to it, not to iOS's.
  So `sqlite-bundled` moves to `jvmTest` (the JVM has no system driver; the JVM is not the app), and the iOS
  `MigrationTestHelper` takes `NativeSQLiteDriver()`. Then every iOS database test, the 21-migration validation and the
  Android-made fixture's read among them, runs on iOS's SQLite.
- **MapLibre's SQLite stays stripped** (-273's step, `tools/strip-maplibre-sqlite.sh`, run after every framework link). Its
  refusals change only where they named androidx's copy: it now refuses unless the framework has **no** `sqlite3.o`
  member and no androidx source id (no bundled SQLite at all), as well as exactly one `sqlite3.c.o` carrying MapLibre's id;
  after the removal it also refuses unless `nm` shows no member defining any `_sqlite3_` symbol (new). So the app holds one
  SQLite: the system's.

### 7.2 How MapLibre resolves its `sqlite3_*` names then

MapLibre Native's wrapper (member `sqlite3.cpp.o` of `libmaplibre-native-c.a`, read with `strings` per member) names 31
SQLite symbols: `sqlite3_open_v2`, `_close`, `_exec`, `_prepare_v2`, `_step`, `_reset`, `_finalize`, `_clear_bindings`,
`_bind_{blob,double,int,int64,null,text}`, `_column_{blob,bytes,double,int,int64,type}`, `_changes`, `_last_insert_rowid`,
`_errmsg`, `_extended_result_codes`, `_busy_timeout`, `_db_handle`, `_db_filename`, `_libversion_number`, `_mprintf`,
`_free`, and the variable `sqlite3_temp_directory`. Today androidx's `sqlite3.o` defines them inside the framework. After the
switch nothing in the framework defines them, so they stay undefined in the static framework, and the app's link resolves
them, with Room's driver's, from `-lsqlite3`: the iOS SDK's `libsqlite3.tbd`, which names `/usr/lib/libsqlite3.dylib`. The
linker records each as a two-level-namespace import from that library, and dyld binds them to iOS's SQLite at launch
(inferred from how ld64 and dyld work; the gates below show it). The proof, gated in CI:

- on the framework: `nm -A` lists `sqlite3.cpp.o`'s undefined `_sqlite3_` names (one or more, and none defined anywhere in
  the archive);
- on the SDK: every undefined `_sqlite3_` name in the framework is exported by the simulator SDK's `libsqlite3.tbd` (else
  the link would fail, but the gate names any missing one);
- on the built app's code: `nm -m` prints each undefined `_sqlite3_` name as `(undefined) external _sqlite3_… (from
  libsqlite3)`; every one of MapLibre's names is among them; `otool -L` lists `/usr/lib/libsqlite3.dylib`; and the app's code
  defines no `_sqlite3_` symbol.

### 7.3 Every gate, test and comment that names the bundled engine or 3.50.1, revisited

None is removed without a check at least as strict in its place.

| Where | Checks today | Checks after |
| --- | --- | --- |
| `app.yml` env `ANDROIDX_SQLITE_ID`, `MAPLIBRE_SQLITE_ID` | androidx's id present, MapLibre's absent | both kept; **both must be absent** from the framework and the app |
| `app.yml` env `SQLITE_OMITTED_BY_ANDROIDX` (18 names) | those names may stay unresolved in the framework | **removed with its exemption**: no name is excused; every undefined `_sqlite3_` name must be exported by the SDK's `libsqlite3.tbd` |
| `app.yml` "The shared database and Room in the framework (RECORD -269)" | header, `ForagerDatabase_Impl`, Room symbols (unchanged); defines `_sqlite3_open_v2`; androidx id present; MapLibre id absent; strip's OK line; nothing unresolved outside the 18 | the first three unchanged; **defines no `_sqlite3_` symbol** (T, D, S, B or C); both ids absent; strip's OK line; every undefined `_sqlite3_` name in `libsqlite3.tbd`; `sqlite3.cpp.o` names undefined `_sqlite3_` symbols; the framework names `NativeSQLiteDriver` and not `BundledSQLiteDriver` |
| `app.yml` "The bundled SQLite in the app's code, no system SQLite (RECORD -272)" | defines `_sqlite3_open_v2`; none undefined; no `libsqlite3` load; androidx id present, MapLibre's absent; strip's OK line in the xcodebuild log; no duplicate symbol | renamed "One SQLite in the app's code, iOS's (RECORD -322)": **defines no `_sqlite3_` symbol**; at least one undefined, and every one bound `(from libsqlite3)` by `nm -m`; MapLibre's names among them; `otool -L` loads `/usr/lib/libsqlite3.dylib`; both ids absent; strip's OK line; no duplicate symbol |
| `tools/strip-maplibre-sqlite.sh` | removes `sqlite3.c.o`; refuses unless androidx's `sqlite3.o` is there | removes `sqlite3.c.o`; refuses if any `sqlite3.o` or androidx id is there; after removal refuses unless no member defines a `_sqlite3_` symbol and neither id is left |
| `ForagerDatabaseTest.freshDatabase…`, `BUNDLED_SQLITE_VERSION` "3.50.1" | Room's `sqlite_version()` is 3.50.1 everywhere | **JVM**: unchanged, 3.50.1 and androidx's source id (`sqlite_source_id()`, new). **iOS**: `sqlite_version()` and `sqlite_source_id()` through the app's builder equal `sqlite3_libversion()` and `sqlite3_sourceid()` read from `/usr/lib/libsqlite3.dylib` itself (`dlopen`, its own symbols), and the id is neither androidx's nor MapLibre's |
| new `app` simulator test `SystemSqliteTest` | none | the same comparison inside the app's own test binary (the app's dependencies, `-lsqlite3`), through `foragerDatabaseBuilder`; added to app.yml's ran-on-the-simulator list |
| `AndroidMadeDatabaseReadTest` (the Android-made fixture) | read back on the simulator through the app's builder on 3.50.1 | unchanged; now reads through the same builder on iOS's SQLite; it prints `sqlite_version` |
| `ForagerRepositoriesTest` (the -289 exclusion and the -291/-292 protection call, on the database and its `-wal`/`-shm`) | unchanged | unchanged and must still pass; the files are now written by iOS's SQLite |
| `iosApp/project.yml` comment "No -lsqlite3 (RECORD -272)" | – | `-lsqlite3` added, comment rewritten (RECORD -322) |
| `app/build.gradle.kts`, `shared/build.gradle.kts`, `ForagerDatabaseIos.kt`, `DatabasePlatform.*.kt` comments | name the bundled SQLite as the app's | rewritten to the system SQLite; the JVM's bundled driver stays and says why |
| Earlier audit reports and the record | describe the bundled SQLite | left as written: they are history; -322 supersedes them |

### 7.4 The required-reason scan, redone

On this branch's C build: the same search as section 2, on the built app's code. Prediction: `_statfs` and `_fstatfs` no
longer appear (their only callers in the app were the two SQLite copies, androidx's and MapLibre's stripped one; Skia, ICU
and the rest name neither, observed in section 2's member search). They then live in iOS's own `libsqlite3.dylib`, a system
library, which Apple's DTS reply says the article does not cover. `stat`, `fstat` and `lstat` remain (Skia, ICU, MapLibre's
mbtiles check), so C617.1 stays. The manifest then has three entries: file timestamp C617.1, system boot time 35F9.1, user
defaults CA92.1; **no disk-space entry**. The binary-scan step of section 5 gates this on every build.

### 7.5 Order, test-first, and the planted control

1. This section, committed alone.
2. **T**: the tests of 7.3 (`ForagerDatabaseTest`'s iOS comparison, `SystemSqliteTest`) and the revised app.yml gates and
   strip script, with the driver still bundled. Predicted red, each for its reason: `shared-ios` red in
   `ForagerDatabaseTest.freshDatabase…` on iOS (Room reports androidx's 3.50.1 source id, not the system's); app.yml red in
   `app-framework` (the framework defines `_sqlite3_` symbols; the new test fails on the simulator) and `app-bundle` (the
   link's strip refuses: `sqlite3.o` is still there, so xcodebuild fails). The JVM tests green.
3. **C**: the driver, dependencies and `-lsqlite3`. Predicted green on all three workflows.
4. **Plant** `app-privacy-manifest-plant` from C: only the driver put back to `BundledSQLiteDriver` with its dependency.
   Predicted red: the iOS comparison tests and the framework and bundle gates, not merely a compile error.
5. The manifest per section 5, without a disk-space entry, with the binary scan and its controls.

Simulator-checked. What a simulator cannot show here: that a device's iOS ships the same SQLite as the simulator runtime's
(it does not need to: the tests compare against whatever iOS's library reports); file protection on a locked device (as
-292 already lists).

## 8. Report: the switch in CI, and the app's test binary (RECORD -322, -328)

**Commits:** 0b31e90 (T), 24feb23 (C), 2427c0b (C fix), plant `app-privacy-manifest-plant` 9450ade (never to merge).

**Observed, by run:**
- T, app 47599598265: red as predicted: the framework defined `_sqlite3_` symbols and carried androidx's source id; the
  app's code defined 272 and loaded no libsqlite3; `SystemSqliteTest` red. Not predicted: the framework also named two
  symbols iOS's libsqlite3 does not export (below). T, shared 47599598357: red as predicted in
  `ForagerDatabaseTest.freshDatabase…` on iOS ("sqlite_version=3.50.1 … expected_version=3.51.0"). brouter 47599598322 green.
- C, shared 47599713033: green; on the simulator Room reports `sqlite_version=3.51.0`, source id
  `2025-06-12 13:14:41 f0ca7bba…aapl` (Apple's build), equal to iOS's library; the Android-made fixture read back on it
  ("walk points=7 excluded=1 stored=8 kept=7"). C, app 47599712960: red, the strip refused 285 `_sqlite3_…_wrapperN`
  symbols as "still defined": sqlite-framework's Kotlin cinterop bridges, which call SQLite and are not SQLite. A wrong
  premise of section 7 (it counted every defined `_sqlite3_` name as SQLite). brouter 47599712995 green.
- C fix 2427c0b: the bridges counted apart (285 printed), every other definition still fails. The framework's undefined
  names not exported by the SDK's `libsqlite3.tbd` are exactly `_sqlite3_enable_load_extension` and
  `_sqlite3_load_extension` (iOS has no extension loading); only the bridges name them, Room never calls them, and the
  bundle gate fails if either reaches the app's code. This is a named exception where section 7.3 said "no name excused";
  disclosed to the planner and accepted (RECORD -328). shared 47610345264 green. app 47610345280: the framework gate green
  (0 SQLite definitions, 289 undefined, all exported but the two); the app's code defines 0 `_sqlite3_` symbols and binds
  all 41 undefined ones "(from libsqlite3)"; neither source id; no duplicate symbol; the holder's FILES lines all
  `excluded=true protection-set=true`. Two reds: (1) my gate: MapLibre's `sqlite3_mprintf` and `sqlite3_temp_directory` are
  absent from the app's code (dead-stripped), not bound elsewhere; the gate must check only the names present. (2)
  `SystemSqliteTest`: "SQLITE app-builder version=3.45.3 source_id=2024-04-15 13:34:05 8653b758…" in the app's **test
  binary**. brouter 47610345289: jvm-production failed on an HTTP 503 fetching its oracle (outside); failed job rerun.
- Plant 9450ade: app 47599726986 red: "REFUSED: strip-maplibre-sqlite: … has 1 members named sqlite3.o (androidx's
  bundled SQLite)", `SystemSqliteTest` red; shared 47599726969 red in `ForagerDatabaseTest.freshDatabase…` on 3.50.1;
  brouter 47599727018 green. As predicted. The plant predates the C fix; its refusal comes before the fix's change.

**Finding: the app's simulator tests never ran on the app's SQLite.** The strip (RECORD -273) acts only on the
framework. The app's test executable is linked by Kotlin from the klibs, MapLibre's unstripped `libmaplibre-native-c.a`
among them, ahead of `-lsqlite3`, so its `sqlite3.c.o` (3.45.3) is the SQLite there. T's run, with the bundled driver
still in place, shows the same 3.45.3, so since -273 every app simulator test, the holder's -289/-291 gates included, ran
on MapLibre's copy, not on the SQLite the app shipped. My section 7 assumed the test binary links what the app links.

**The owner's answer (RECORD -328, verbatim):** "Strip it from tests too (Recommended)".

**The plan:** the test compilations' dependency files get, in place of MapLibre's runtime cinterop klib
(`maplibre-native-ffi-runtime-metal`, file `…Cinterop-maplibreNativeRuntimeMain.klib`), a copy whose
`libmaplibre-native-c.a` has been through `tools/strip-maplibre-sqlite.sh`, made by a Gradle task per iOS target.
Why this way: Kotlin's native link task takes its libraries from the compilation's `compileDependencyFiles` (read from
KGP 2.4.21's `KotlinNativeLink`: `libraries` is that collection less excluded dependencies), so replacing one file there
changes the test link and nothing else (not the app's framework, which keeps its own strip); the same script and its
refusals act on the copy; no artifact-transform registration across every configuration. Then a gate on the test
executable (`nm`: no `_sqlite3_` defined but the bridges, every undefined one bound from libsqlite3), the dead-stripping
gate fixed, and a plant that takes the substitution out (predicted: `SystemSqliteTest` red on 3.45.3).

## 9. Report: the tests on iOS's SQLite, and the manifest (RECORD -328, -329)

**Commits:** ce85925 (section 8, alone); 9430883 (merge of `origin/app` 9be619d, K; app.yml's branch list and recorded
steps kept from both sides); 0229673 (the test links' stripped klib, the test-executable gate, the MapLibre-names gate
fixed); 7953434 (the manifest, its project.yml entry, `tools/privacy-manifest-check.py`, the app.yml step). Plant
`app-privacy-manifest-plant` 93c0128 (on 0229673, the substitution taken out; never to merge).

**How the test links are stripped, and why:** a Gradle task per iOS target (`stripMapLibreSqliteKlib<Target>Test`,
`app/build.gradle.kts`) copies MapLibre Native's runtime cinterop klib (`…Cinterop-maplibreNativeRuntimeMain.klib`),
runs `tools/strip-maplibre-sqlite.sh` on its `libmaplibre-native-c.a` (the same refusals as for the framework) and
re-zips it; the test compilation's `compileDependencyFiles` takes the copy in place of the original. KGP 2.4.21's
`KotlinNativeLink.libraries` is that collection less excluded dependencies (read from the plugin's classes), so only the
test compile and link change; the framework keeps its own strip. Chosen over an artifact transform because it touches one
file in one compilation per target and leaves every other configuration as it was.

**Observed:**
- 0229673: app 47618452330 green, shared 47618452224 green, brouter 47618452266 green after one failed-job rerun
  (ios-memory's artifact upload failed; outside). In the app's test run: "OK: stripMapLibreSqliteKlib:
  metal-iosSimulatorArm64Cinterop-maplibreNativeRuntimeMain.klib copied … with MapLibre Native's SQLite stripped" and the
  script's own OK line (member `sqlite3.c.o`, sha256 508507d9…); "SQLITE app-builder version=3.51.0 source_id=2025-06-12
  13:14:41 f0ca7bba…aapl; iOS libsqlite3 version=3.51.0" (equal); on the test executable "test.kexe: _sqlite3_ defined 0
  (cinterop bridges apart: 0); undefined 29, of which bound from libsqlite3 29", neither source id, `otool -L` names
  `/usr/lib/libsqlite3.dylib`. The holder's gates now on iOS's SQLite: every FILES line for `forager.db`, `-wal`, `-shm`
  and `.lck` "excluded own=true via-folder=true protection-set own=true" (-289, -291). The app: "ForagerApp.debug.dylib:
  _sqlite3_ defined 0; undefined 41, of which bound from libsqlite3 41"; "MapLibre Native's sqlite3.cpp.o names: 31; in the
  app's code: 29; absent (dead-stripped): 2; present and not bound from libsqlite3: 0" (absent: `sqlite3_mprintf`,
  `sqlite3_temp_directory`).
- Plant 93c0128: app 47618469768 red as predicted: "SQLITE app-builder version=3.45.3 source_id=2024-04-15 13:34:05 …"
  (`SystemSqliteTest` failed, 1 of 74), "test.kexe: _sqlite3_ defined 66 …; undefined 0", no stripped-klib line; app-bundle
  green (the app itself unchanged). shared 47618469789 and brouter 47618469790 green.
- 7953434: app 47626448284, shared 47626448257, brouter 47626448182 all green. The manifest step: the built app carries
  `PrivacyInfo.xcprivacy` at its root, `plutil -lint` OK; the scan: "binary references FileTimestamp: _fstat, _stat;
  SystemBootTime: systemUptime; UserDefaults: _OBJC_CLASS_$_NSUserDefaults, standardUserDefaults"; "undefined statfs,
  fstatfs, statvfs, fstatvfs in the app's code: 0" (and `lstat` is gone too: it was SQLite's); all six controls failed the
  check (key removed, tracking true, category removed, reason changed, disk space added, an undefined `_statfs` added to
  the binary's list).
- Recorded, not gating, and not what was meant: the step's search for the simulator runtime's `libsqlite3.dylib` found a
  **tvOS** 26.2 runtime's copy (2 undefined `statfs`/`fstatfs`), not iOS's; iOS's runtime keeps its libraries in its shared
  cache. It shows Apple's SQLite calls them in a system library; it is not iOS evidence.

**RECORD -329 (review N8):** step 2's `IosSundownPreferences` (on `app-step2-alerts`, 833bc45, read) reads and writes its
own keys in `NSUserDefaults.standardUserDefaults`, no suite and no App Group (its test's suite is test code): CA92.1
("information that is only accessible to the app itself") covers it. The scan already maps `_OBJC_CLASS_$_NSUserDefaults`
and `standardUserDefaults` to user defaults, so after `origin/app` takes step 2 and is merged here the step reports the
app's use beside MapLibre's; `origin/app` was still 9be619d at this section, so that merge is not done here.

**Not shown here:** the Release device archive App Store Connect scans; Xcode's privacy report; App Store Connect's
acceptance. Simulator-checked.

## 10. The review's S1 and S2 (RECORD -330): plan

The review (`docs/audits/2026-12-06-privacy-manifest-ios-review.md` on `review-privacy-manifest`, 31ff8f1) found nothing
blocking. The owner, verbatim (RECORD -330): **"Fix S1, S2, then merge (Recommended)"**.

**Is MapLibre's HTTP stack already in the binary? Yes** (observed, the `privacy-manifest` artifact of app run 47626448284):
`mln::HTTPFileSource` is defined in the app's code; it imports `NSURLSession`, `NSURLSessionConfiguration`, `NSURL`,
`NSURLComponents`, `NSURLQueryItem` and Network.framework's `nw_path_monitor_*` (reachability). The URL-shaped strings in the
app's code are 13 library constants: `https://demotiles.maplibre.org` (MapLibre Native's `tile_server_options` and MapLibre
Compose's default), `maplibre://maps/style` (MapLibre Native's style-URL template), `pmtiles://` (MapLibre's pmtiles source), `http://www.unicode.org/copyright.html`, the W3C, IEC, Adobe XMP
and SIL OFL namespaces, and two `youtrack.jetbrains.com` issue links in Kotlin's runtime. None is a request the app makes: the
style is inline JSON with no sources. So a tripwire on "any HTTP in the binary" would always fire; it is made precise instead.

**S1, the tripwire** (`tools/network-tripwire.py`, run in the manifest step), fails if:
1. **The app's own sources** (`app/src/commonMain`, `app/src/iosMain`, `app/src/iosDatabase`, `iosApp/`, and the fetched
   Forager `shared/src/commonMain` at the pin), outside comment lines, contain a URL scheme (`[a-z][a-z0-9+.-]*://`), an IPv4
   literal, or a networking API name: `NSURLSession`, `URLSession`, `NSURLConnection`, `NSURLRequest`, `CFNetwork`, `CFStream`,
   `platform.Network`, `nw_connection`, `nw_endpoint`, `NSStream`, `ktor`, `HttpClient`, `java.net`, `okhttp`, `WebSocket`,
   `BaseStyle.Uri`, `getaddrinfo`, `socket(`.
2. **The app's binary** carries a URL-shaped string (`scheme://…`) outside the recorded list above, or imports a networking
   symbol (`_OBJC_CLASS_$_NS(URL|Stream|Net|Host)…`, `_nw_…`, `_CF(Network|HTTP|Stream|Socket|Host)…`, `getaddrinfo`,
   `socket`, `connect`, `gethostbyname`, `send`/`recv`/`sendto`/`recvfrom`/`bind`/`listen`/`accept`) outside the recorded list.
Controls: a source copy with a tile URL added, a strings copy with a new URL, an nm copy with `_nw_connection_create`, each
refused. When A2-3 sets a tile server, this fails by design, and the collected-data judgement comes back to the owner then.

**S2, the Release device build:** a new `app-release-device` job builds the app with `-configuration Release -sdk iphoneos
-destination generic/platform=iOS`, unsigned (`CODE_SIGNING_ALLOWED=NO`), so the Kotlin framework is linked in release mode
for `iosArm64` and stripped by the same script; the checker, the disk-space count, the tripwire and the SQLite binding check
(every undefined `_sqlite3_` name bound `(from libsqlite3)`, none defined) run on its executable; the tbd gate is run against
the device SDK's `libsqlite3.tbd` (`xcrun --sdk iphoneos`). Not an archive and not signed: App Store Connect's own scan is
still unseen.

**Also:** the "reason changed" control now replaces the whole reasons array (`plutil -replace … -json '["8FFB.1"]'`), so it
tests a swapped reason, not an extra one (the review's N10); the manifest comment's "stat, fstat and lstat" becomes "stat and
fstat" (N7; `lstat` was SQLite's).

**Fallback (the owner, RECORD -330):** if App Store Connect ever rejects the manifest for a missing disk-space entry, the
fallback is E174.1 plus Apple's new-reason request form (section 4, option 1).

## 11. Report: S1 and S2 in CI (RECORD -330)

**Commits:** d775f7a (section 10, alone); 5369c3b (the tripwire `tools/network-tripwire.py` and its three controls in the
manifest step; the `app-release-device` job; the reason control replacing the array; the manifest's `lstat` comment; and
section 10's count of library URLs corrected from 12 to 13, `maplibre://maps/style` being found on the first local run of
the tripwire against run 47626448284's artifact); aff8e57 (the Release job's framework list: macOS awk stopped on
`$(NF-1)` of nm's blank lines, run 47634930885, the only red there).

**Runs:** 5369c3b: app 47634930885 red only in `app-release-device`'s scan step (the awk error above; every other line of
that step passed), shared 47634930904 green, brouter 47634930879 green. aff8e57 (app.yml only, which brouter ignores): app
47640560058 green, shared 47640560011 green.

**Observed:**
- The tripwire on the Debug simulator app (47634930885, app-bundle): "sources: 104 files under app/src/commonMain,
  app/src/iosMain, app/src/iosDatabase, iosApp, shared/build/fetched/shared/src/commonMain; findings: 0"; the binary's 11
  networking imports and its URL strings only the recorded ones; the three controls refused ("MainViewController.kt:31: URL
  scheme 'https://'", a new URL in the strings, `_nw_connection_create` in nm).
- The reason control now shows `0 => "8FFB.1"` alone and is refused with "SystemBootTime has reasons ['8FFB.1'], expected
  ['35F9.1']": a swapped reason, not an extra one.
- The Release device app (47640560058, `app-release-device`): `:app:linkReleaseFrameworkIosArm64` ran inside xcodebuild and
  the strip removed MapLibre's `sqlite3.c.o` from the release framework; `PrivacyInfo.xcprivacy` at the root, lint OK; the
  checker: file timestamp (`_fstat`, `_stat`), boot time (`systemUptime`), user defaults (the class and
  `standardUserDefaults`), all declared, nothing else; 0 disk-space imports; the tripwire green with 11 imports and 9 URL
  strings (a subset of the Debug build's); "_sqlite3_ defined 0; undefined 41, of which bound from libsqlite3 41", `otool -L`
  names `/usr/lib/libsqlite3.dylib`, neither bundled source id; the release framework's 43 undefined `_sqlite3_` names all
  exported by the **device** SDK's `libsqlite3.tbd` (none outside it: the two extension-loading names are gone in the release
  link); the device and simulator tbds export the same `_sqlite3_` names. Executable 53,607,880 bytes.
- So section 2's inference, "the Release link only drops code", holds for this build (observed, not inferred): the Release
  device executable references no required-reason category the Debug one does not.

**Still not shown:** an archive, a signed build, App Store Connect's own scan. Fallback if App Store Connect objects to the
missing disk-space entry: E174.1 plus Apple's request form (the owner, RECORD -330).

**Next:** merge `origin/app` once step 2's alerts are in it, rerun all three workflows on the merged head.
