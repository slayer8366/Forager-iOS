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
