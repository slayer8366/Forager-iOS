# H, the track and waypoint repositories on iOS: pre-build report (dispatch `2026-12-04-repositories-ios.md`, step 1)

Linden Caliper, coder. Dispatch and RECORD -285 to -287 read from `origin/records-after-236` (095ebb7). Research R-1 read
from `origin/research/step1-recording`. Forager read at `pre-main` 30fb22c9a (the pin on `app` be71542). Branch
`app-repositories` from `origin/app` be71542. This report changes no build, source or test file. Every claim is marked
(read) with its place, (run) with what was run, (web) with the page, or (inferred). Forager paths below are relative to
`app/src/main/java/com/zynergylabs/forager/app/` unless they start with `shared/`.

## 1. What step 1 needs from the repositories

The recording path and the walked-track way back (R-1 sections 1.4 and 3) call, at 30fb22c9a (read):

| Need | Call | Caller | Where the caller lives |
|---|---|---|---|
| start | `TrackRepository.create` | `StartTrackUseCase.kt:27` | `shared/` |
| append points | `TrackRepository.appendPoints` (batches of 20 or every 30 s) | `RecordTrackPointsUseCase.kt:15`; `TrackRecordingService.kt:419` | `shared/`; Android |
| end | `TrackRepository.end` | `EndTrackUseCase.kt:9` | `shared/` |
| end a recording the app lost | `TrackRepository.endIfOpen` | `domain/EndAbandonedTracksUseCase.kt:114` | Android |
| read a track (the path a return is measured against, the live row) | `TrackRepository.getById` | `ui/track/TrackRecordingPoller.kt:90`, `TrackRecordingRowReads.kt:30`, `:63` | Android |
| the origin waypoint | `WaypointRepository.save`, then `TrackRepository.setOriginWaypoint` | `domain/CreateWaypointUseCase.kt:42`; `ui/track/TrackRecordingAutoWaypoints.kt:81` | Android |
| a track's waypoints | `WaypointRepository.getForTrack`, `getById` | the HUD and `GetTrackOriginWaypointUseCase` | Android |

Not step 1: `getAll`, `getForDay`, `getFullRecord` (GPX export), `createWithPoints` (GPX import), `delete`,
`detachFromTrack`. They come with the same classes whichever option is chosen.

One rule rides on the read: `RoomTrackRepository` is "the one place the network-provider-fix rule runs"
(`data/repository/RoomTrackRepository.kt:14-20`, `:95-110`): every read of `track_points` drops points whose timestamp has
non-zero milliseconds (`shared/.../domain/NetworkProviderFix.kt:54`, `:84`) and counts them in `excludedPointCount`. R-1
(answer 3) names this as the larger fix-rule problem for iOS. Whatever H builds, this read seam is where it runs.

## 2. Android's implementations, and what in them is JVM-only or Android-only

| File (30fb22c9a) | Lines | Imports | JVM-only or Android-only |
|---|---|---|---|
| `shared/.../domain/TrackRepository.kt` (interface) | 81 | domain models only | none; already in `shared/` |
| `domain/WaypointRepository.kt` (interface) | 43 | `domain.model.Waypoint` | none; **in `:app`, not `shared/`** |
| `data/repository/RoomTrackRepository.kt` | 143 | `data.local.TrackDao`, entities, `NetworkProviderFix` names, domain models | none |
| `data/repository/RoomWaypointRepository.kt` | 63 | `data.local.WaypointDao`, entity, domain models | none |
| `data/repository/RunCatchingCancellable.kt` | 24 | `kotlinx.coroutines.CancellationException` | none; but `internal`, and named in 27 other files in `:app` (read: `git grep -l`, 28 with its own) |
| `shared/.../data/local/TrackDao.kt`, `WaypointDao.kt` | 100, 55 | `androidx.room3` | none; already in `shared/`, every function `suspend` |

Wiring: `AppContainer.kt:434` (`RoomTrackRepository(database.trackDao())`) and `:490` (`RoomWaypointRepository(...)`).
The database is built in `data/local/ForagerDatabaseBuilders.kt:21-33` with `AndroidSQLiteDriver` (Android's) and on iOS
in `app/src/iosDatabase/kotlin/.../ForagerDatabaseIos.kt:18-22` here with `BundledSQLiteDriver` and `Dispatchers.IO`.

**The Android-only part is the tests, not the code.** `RoomTrackRepositoryTest` (263 lines, 13 tests),
`RoomTrackRepositoryEndIfOpenTest` (95, 4) and `RoomWaypointRepositoryTest` (120, 6) run under
`@RunWith(RobolectricTestRunner::class)` with `ApplicationProvider` and `Room.inMemoryDatabaseBuilder(context, ...)` and
JUnit 4's `Assert` (read, their imports). None of them can run on iOS as written.

**Measured (run, locally on Linux, not evidence; never committed):** the three Android files and the waypoint interface,
copied byte for byte from 30fb22c9a (sha256 `7b6e32a7...`, `83873326...`, `8e37b303...`, `5c145128...`) into a scratch
folder under this repository's `shared/src/commonTest`, compiled with the fetched shared code at 30fb22c9a (tree
1c701b23) for `jvm`, `iosArm64` and `iosSimulatorArm64` with no edit and no `e:` line. A scratch common test through the
existing `roomBuilder` (the JVM half of `ForagerDatabaseTest`'s platform file; the iOS half is the app's
`foragerDatabaseBuilder`) wrote a track, three batches of 20 points and one point with non-zero milliseconds, an
`ORIGIN` waypoint, the origin pointer and two `endIfOpen` calls; it closed the database, opened it again and read back:
`REPO jvm points kept=60 excluded=1 full=61 ended=99000 endIfOpen=true,false origin=w1 waypoints=[w1:ORIGIN]
journal_mode=wal`. 1 test, 0 failures. The scratch files were deleted; `git status` was clean after.

So Android's repositories are already common Kotlin. Nothing in them has to change for iOS; the questions are where
they live and what proves them on iOS.

## 3. The options

### (a) Forager moves its Room repositories into `shared/`, both apps run the same code (Forager half first)

**Forager's half** (a Forager dispatch, the owner's choice):
- move `data/repository/RoomTrackRepository.kt`, `RoomWaypointRepository.kt`, `domain/WaypointRepository.kt` into
  `shared/src/commonMain`, packages unchanged, so `AppContainer.kt` and every caller compile unchanged (inferred: same
  fully qualified names);
- `RunCatchingCancellable.kt` into `shared/` as well, its `internal` made public (a module boundary stops `internal`);
  the 27 `:app` users keep resolving it by the same package. The other way, a second `internal` copy in `shared/`, is two
  copies of one rule. This is the one visibility change;
- the three Robolectric tests stay in `:app` by name, as Forager's `shared/build.gradle.kts:14-15` already rules ("No
  tests live here", finding F3), and keep testing the moved classes;
- Forager's CI already compiles `shared/` against the common standard library (`.github/workflows/ci.yml:179-183`), which
  would refuse a JVM-only call in the moved files.
About 250 lines moved, one word changed. Forager's Android behaviour: unchanged, by construction (same code, same DAOs,
same driver), shown by its existing 23 tests.

**This repository's half** (after the pin moves to Forager's merge):
- no new main source: `:shared` compiles the fetched folder, which then holds the repositories; `checkOwnSources` and the
  reach gate as now;
- `app/src/iosMain`: a small holder that opens the database at the path in section 4 through `foragerDatabaseBuilder` and
  builds `RoomTrackRepository(db.trackDao())`, `RoomWaypointRepository(db.waypointDao())`, as `AppContainer` does;
- tests in `shared/src/commonTest` (allowed by the own-sources gate), run on the JVM and the simulator from the fetched
  classes: the recording path round trip above, made a real test; `excludedPointCount` against the timestamp rule; the
  database closed and reopened between write and read; `endIfOpen` once and twice; the origin waypoint; and a database
  made by Android (section 5) read back through the same repository;
- in `SHARED_CLASSES` for `junit-ran.py`, as `ForagerDatabaseTest` is.

**Evidence it would carry:** the very class Android runs writes points and reads them back on the simulator; a database
Android made is read on iOS through it; Forager's 23 Android tests still pass on the moved classes.

**Risk:** small in code (the measurement above). The cost is sequence: a Forager dispatch, PR and merge before H's code
can start here, as with D. One visibility change to a helper 27 files use. One small coupling: `shared/` then carries
the read seam's rule and its exclusion count for both apps, which is where the rule already lives (`NetworkProviderFix.kt`).

### (b) iOS writes its own implementations over the shared DAOs

**Forager:** nothing.

**This repository:**
- `app/src/iosMain/.../data/repository/`: an iOS `TrackRepository` and an iOS waypoint repository over `TrackDao` and
  `WaypointDao`, with their mappers (about 200 lines if written as Android's, which section 2 shows compiles as is);
- **its own `WaypointRepository` interface**, because Android's is in `:app`, not `shared/` (section 2). A second
  interface for one concept; any shared code that later needs a waypoint repository (R-1's `CreateWaypointUseCase`,
  `BackByWatch`, `SundownWatch`) would need Forager to move the interface anyway;
- its own `runCatchingCancellable`, or a different error rule;
- tests: as in (a), but in `app/src/iosTest`, so on the simulator only (`:app` has no JVM target, `app/build.gradle.kts:10`),
  or the implementations put in a shared place that the own-sources gate forbids;
- a gate that keeps the two implementations equal. Without one, nothing does: `Track` has four fields with defaults
  (`shared/.../domain/model/Track.kt`: `originWaypointId`, `excludedPointCount`, `importedAtEpochMillis`,
  `importedWithoutTimes`), so when Android adds a mapped field with a default, iOS's mapper still compiles and silently
  drops it. A test of iOS's copy alone cannot see that it disagrees with Android's (inferred).

**Evidence it would carry:** the same round trip on the simulator and the Android-made database read on iOS, but through
iOS's copy, so it shows iOS's copy works, not that both apps read a track the same way.

**Risk:** the read seam's rule then runs in two places that can drift, against Android's own comment that it is applied
"here and nowhere else" (`RoomTrackRepository.kt:97`). The timestamp rule is the one R-1 says can silently empty the way
back on iOS (answer 3); a second implementation of the place it runs is the wrong place to save a Forager round.

### (c) Copy Android's files byte for byte into this repository, held to Forager's by a gate

Named because the measurement makes it possible: fetch the three files from the pin (a second fetch, as the schemas are)
and compile them into `:app`'s iOS source set, with a check that they equal Forager's at the pin. No Forager change, one
implementation in content. But it is the fetch mechanism stretched to `:app` files Forager never meant to share, and the
waypoint interface and `runCatchingCancellable` come along by the same route. I list it, I do not recommend it: it is (a)
without Forager knowing the files are shared, so a Forager refactor of `:app` breaks this repository's build with no
warning on Forager's side.

## 4. Where the database file lives on iOS, and its file protection

- **Place (web, Apple's File System Programming Guide, "File System Basics", Table 1-3):** `Library/Application Support/`
  is for "all app data files except those associated with the user's documents", "files that the app uses to run but
  that should remain hidden from the user"; `Documents/` "can be made available to the user through file sharing";
  `Caches/` and `tmp/` may be purged. So `Library/Application Support/forager.db` (`ForagerDatabase.DATABASE_NAME`,
  `shared/.../ForagerDatabase.kt:241`), found with `NSFileManager.URLForDirectory(NSApplicationSupportDirectory, ...,
  create = true)` because that folder does not exist on first launch (inferred from `create`'s purpose; not run). It is
  backed up to iCloud by default ("files in Documents/ and Application Support/ are backed up by default"). Whether to
  exclude it is a backup question for the owner, not H's; Android's backup is not in the first release (RECORD -245).
- **Protection (web, Apple Platform Security, "Data Protection classes"):** class C,
  `NSFileProtectionCompleteUntilFirstUserAuthentication`, "is the default class for all third-party app data not
  otherwise assigned". Class C keeps its key in memory while the phone is locked after the first unlock, so a recording
  can write and create files with the screen locked. Class A (`Complete`) makes files "inaccessible until the user
  enters the passcode again", so a recording would stop writing when the phone locks. SQLite in WAL mode (measured
  `journal_mode=wal` above on the JVM, the same common Room open code as iOS; inferred for iOS) creates `-wal` and `-shm`
  files after open, which get the default class.
- **So:** this repository sets no Data Protection entitlement (read: `iosApp/project.yml` has none), and the database
  stays at the default, class C. H should state it and gate it: set `NSFileProtectionCompleteUntilFirstUserAuthentication`
  explicitly on the folder when the holder creates it, and a simulator test that reads the attribute back from the file
  and its `-wal` file. **What the simulator cannot show:** a locked phone. The simulator does not enforce data protection
  (inferred; not checked), so "recording keeps writing while locked" stays a device check, as G's background flag did
  (RECORD -285).

## 5. A database made by Android, read on iOS

Either option needs a file Android's code wrote. The only way that is Android's SQLite, not a stand-in, is a Forager
test on its `AndroidSQLiteDriver` path that writes a known track, points (one with non-zero milliseconds) and waypoints,
checkpoints the WAL into the main file, and is committed as a fixture in Forager (or produced by Forager's CI as an
artifact). That is a Forager change in both options; under (a) it sits naturally in the Forager half. This repository
then fetches it at the pin (like the schemas) and reads it through the repositories on the JVM and the simulator. Under
(b) without it, there is no cross-check of the two implementations at all. Robolectric's SQLite is not Android's
(inferred), so the fixture should come from an instrumented test or be marked as Robolectric-made.

## 6. Recommendation

**(a), the Forager half first.** The measurement shows the move costs Forager about 250 lines moved and one `internal`
made public, with Android's behaviour proved unchanged by its existing tests, while (b) buys nothing but avoiding that
round, and pays for it with a second read seam for the rule R-1 flags as the silent failure on iOS, a second waypoint
interface that shared code will need anyway, and a gate that cannot be written well. Put the Android-made fixture
(section 5) in the same Forager dispatch. Here, H is then a holder, the file at `Library/Application Support/` at class
C with its gate, and the tests. If the owner wants H to start before Forager's round, (b) can be written now as
Android's exact text (section 2) and deleted when (a) lands, but that is two rounds for one result.

## 7. Disclosures

**Confirmed against inferred.**
- Read: the dispatch, RECORD -285 to -287, CLAUDE.md, my report `2026-12-03-shared-database-ios.md`, R-1; Forager's
  files and lines named above at 30fb22c9a; `app/build.gradle.kts`, `shared/build.gradle.kts`, `iosApp/project.yml`,
  the iOS builder here at be71542.
- Run locally on Linux, not evidence: Android's three files and the waypoint interface compiling unchanged for `jvm`,
  `iosArm64` and `iosSimulatorArm64`; the JVM round trip and its `REPO` line; `journal_mode=wal` on the JVM.
- Web, read through a fetch tool's extract, not the pages' full text: Apple's File System Programming Guide and Apple
  Platform Security's Data Protection classes, as quoted. The first attempt at Apple's "Encrypting your app's files"
  page failed (connection reset) and was not retried.
- Inferred: nothing runs on the simulator yet; WAL on iOS; that the simulator does not enforce data protection; that
  the moved files keep `AppContainer` compiling unchanged; that Robolectric's SQLite is not Android's.

**Could not determine.** Anything on an iPhone, a locked phone above all. Whether the simulator reports
`NSFileProtectionKey` for a file. The simulator link of the round trip (no Mac). Whether Forager's own gates object to a
public `runCatchingCancellable` in `shared/`.

**Premises that were wrong.**
- The dispatch's "Android's implementations ... and their JVM-only or Android-only uses": the implementations have none.
  Only their tests are Android-only (Robolectric).
- The dispatch's "the waypoint repository" alongside `TrackRepository` as if both interfaces were shared: only
  `TrackRepository` is in `shared/`; `WaypointRepository` is in Forager's `:app`.

**Decided beyond the dispatch's words.**
- Option (c), named and not recommended.
- The scratch compile and JVM test, deleted before this commit.
- Section 5's fixture as a Forager change in both options.
- The explicit class C attribute and its gate, proposed for H's build.
- No `RECORD.md` edit, no pull request, no build change.

## 8. H built on the pin (dispatch `2026-12-04-repositories-ios-build.md`; RECORD -288 to -291)

Dispatch, RECORD -288 to -291 and Forager's report `docs/audits/2026-12-04-shared-repositories.md` (its `shared-repositories`
branch, 22c90b6eb) read from the remote. `origin/app` (be71542) was already in `app-repositories`; the merge was a no-op.
**Outcome: stopped on one wrong premise (8.4).** The shared repositories, the fixture read and the backup exclusion are
simulator-checked and green; the protection-class half of the attribute gate cannot be made on the simulator, its gate is
red as committed, and how to gate it is not mine to change.

### 8.1 Commits

| Commit | What |
|---|---|
| 23a1067 | T: the holder, its gate and controls, the fixture's pin, fetch and read, the copy of Forager's values; pins unmoved (predicted red) |
| a2ce57b | C: `forager.pin` and `forager-schemas.pin` at Forager 28db252c5 (shared tree eaed8b35; schemas tree c16a3d47 unchanged) |
| f9c37a0 | data: the gate's lines also print the URL resource value and every attribute key |
| ff8e458 | data: a recorded probe of other protection classes on the simulator |
| 0d7fb4f | re-pin, per the planner: the three pins at Forager `pre-main` 163efcecd, the merge of `shared-repositories` (8.7) |
| 29ba54b, branch `app-repositories-revert` | planted control, never to merge: the three pins at Forager `shared-repositories-revert` 6abada680 |

What T added (read: the files):
- `app/src/iosMain/.../data/ForagerRepositories.kt`: `open()` finds `Library/Application Support` (created on first launch),
  sets class C on it, builds the database with the app's `foragerDatabaseBuilder` and a Room `onOpen` callback, opens it at
  once, and sets class C and the backup exclusion on `forager.db`, `-wal` and `-shm` (in the callback and again after the
  first use); it then builds Forager's `RoomTrackRepository` and `RoomWaypointRepository`. A failed set throws.
  `DatabaseFileProtection.kt` holds the two setters.
- `app/src/iosTest/.../data/ForagerRepositoriesTest.kt`: a write through the holder, the gate (every file present, class C,
  excluded), again after closing and reopening; the default path; two controls, each with one attribute left off.
- `shared/forager-fixture.pin` (a third pin file; decided beyond the dispatch's "both pin files", 8.6): Forager's
  `app/src/test/resources/fixtures/android-made-database` at 28db252c5, tree a6f8d60b, `file=forager-emulator.db`,
  `sha256=f835ed4c...c463`. `:shared:fetchForagerFixture` (in `shared/build.gradle.kts`) refuses a commit other than
  `forager.pin`'s and a file whose SHA-256 is not the pin's; only the test tasks depend on it.
  `tools/shared-fixture-pin-control.sh` plants each.
- `shared/src/commonTest/.../data/repository/AndroidMadeDatabase.kt`: Forager's file at 28db252c5, byte for byte (blob
  1899d1fc). shared.yml compares it with Forager's at the pin and refuses a copy with `WALK_ENDED_AT` moved by 1 ms.
- `AndroidMadeDatabaseReadTest` (commonTest, JVM and simulator): the emulator file copied, opened through `roomBuilder` (on iOS
  the app's builder) and read back exactly as Forager's `assertReadsBack`; the same values written here by
  `AndroidMadeDatabase.write`, the database closed, reopened and read back the same way. Header bytes 96 to 99 of the copied
  fixture are asserted to be 3050006.
- Workflows: `app-repositories` in app.yml's branches, `ForagerRepositoriesTest` in its gate, FILES and REPO lines recorded,
  the class in `SHARED_CLASSES`, the fixture controls and the copy comparison in shared-linux.

### 8.2 Runs and jobs, against the predictions in the commit messages

**T, 23a1067** (predicted red):
- shared 47284811328: shared-linux 144878810991 failure: the build step stopped on "REFUSED: forager-fixture.pin names
  commit 28db252c5..., forager.pin 30fb22c9a..." (no `e:` line: Gradle stopped first; the prediction allowed either);
  fixture control 1 OK, control 2 FAIL (the commit refusal came first), copy comparison FAILED (no `AndroidMadeDatabase.kt`
  at 30fb22c9a). shared-ios 144878810587 failure: the `e:` lines "Unresolved reference 'RoomTrackRepository'" and
  "'RoomWaypointRepository'" in both test files (JVM and simulator compiles) and the refusal. **Held.**
- app 47284811373: app-klibs 144878810976, app-framework 144878810605, app-bundle 144878811143 failure, each on
  `ForagerRepositories.kt`: unresolved `repository`, `RoomTrackRepository`, `RoomWaypointRepository`, `WaypointRepository`.
  **Held.**
- brouter 47284811397: jvm 144878811772 and jvm-production 144878811567 failed in `:brouter:msunReference` on "curl: (22)
  The requested URL returned error: 503", an outside download failure before any test (predicted green; not caused by this
  change, which touches nothing brouter builds); ios-smoke success; ios-memory see 8.5.

**C, a2ce57b** (predicted green):
- shared 47284889025: **success.** shared-linux 144879058251: "OK: forager-emulator.db is SHA-256 f835ed4c...c463 (249856
  bytes)"; both fixture controls refused; the copy "is Forager's at 28db252c5..., byte for byte" and its control differs;
  JVM 125 tests, 0 failures. shared-ios 144879058685: all 17 classes ran on the simulator and the JVM, 0 failures; every
  existing gate (mapped tests, both comparisons and their controls, KSP 24.json, own sources, schemas pin control) green.
  REPO lines, identical on both platforms (simulator-checked):
  `REPO iosSimulatorArm64 fixture (written by SQLite 3050006): sqlite_version=3.50.1 walk points=7 excluded=1 stored=8 kept=7 origin=android-made-origin`
  and the same for "written here" and for `jvm`. **Held.**
- app 47284889062: app-klibs 144879059155 and app-bundle 144879059140 **success** (the launch, colour, MapLibre, bundled
  SQLite, G's location gates as before); app-framework 144879059192 **failure**: the link, MapLibre and "the framework
  carries ForagerDatabase ... Room, and the bundled SQLite" gates OK; `CoreLocationWrapperTest` 13 and
  `IosLocationTrackerTest` 11 pass; `ForagerRepositoriesTest` 4 run, 3 fail (8.4). **Missed** for the protection class,
  as the commit message allowed ("if it reports none ... a finding, not a gate to loosen").
- brouter 47284888904: jvm, jvm-production and ios-smoke success; ios-memory see 8.5.

**Planted, 29ba54b** (`app-repositories-revert`; app.yml does not run there):
- shared 47284933321: shared-linux 144879206799 and shared-ios 144879206419 **failure**, and only
  `AndroidMadeDatabaseReadTest`'s two tests fail, on the JVM ("125 tests completed, 2 failed") and on the simulator ("122
  tests completed, 2 failed"), each at `assertEquals(walkAsRead, walk)`. REPO lines on both: `walk points=8 excluded=0
  stored=8 kept=7`. Every other class passes; the fixture checks, their controls and the copy comparison green. **Held,
  with one miss in my own pre-registered text:** the commit message said `kept=8`; `kept` counts `getFullRecord`'s verdicts,
  which P1 does not touch (read: `RoomTrackRepository.kt` at 6abada680, `getFullRecord` calls `isNetworkProviderFix`
  itself), so 7 was right and my prediction line was wrong.
- brouter 47284933356: jvm, jvm-production, ios-smoke success; ios-memory see 8.5.

### 8.3 What the attribute gate read on the simulator

From app-framework 144879059192 (a2ce57b), 144890884347 (f9c37a0) and 144894797948 (the probe), simulator-checked:
- **Backup exclusion works and its control bites.** `excluded=true` on `forager.db`, `-wal` and `-shm` after the holder's
  write, after reopening, and at the default path; `excluded=false` on all three in the control that skipped it.
- **Default path:** `.../data/Library/Application Support/forager.db` in the simulator device's container; the test passes
  that assertion.
- **The protection class cannot be read back.** `NSFileManager.attributesOfItemAtPath` reports no `NSFileProtectionKey` for
  any file (its keys: `NSFileAppendOnly ... NSFileType`, no protection key), after `setAttributes` returned success. The URL
  resource value `NSURLFileProtectionKey` reads `NSURLFileProtectionCompleteUntilFirstUserAuthentication` for every file:
  the holder's, the control's on which no class was set, and the probe's on which class A (`Complete`) or `None` was set,
  by attributes or as a URL resource value (each set returned true). So on the simulator one reading is absent and the
  other is the same whatever is set.

### 8.4 The wrong premise, and where this stops

The dispatch: "a simulator gate reading both attributes back from the files after a write, with a control that turns each
off and is refused". For the protection class, no such gate exists on the simulator (8.3): it can neither pass on the
holder's files through `NSFileManager` nor be refused on a control through the URL value. The tests are committed as
written and red (`theHoldersFiles...` and `theAppsDatabase...` refuse "protection is null, not class C";
`controlTheGateRefusesFilesNotExcludedFromBackup` expects only the exclusion refusals and also sees the protection ones;
`controlTheGateRefusesFilesWithoutTheProtectionClass` passes, but only because the reading is always absent, so it proves
nothing). I have not changed the gate. Options for the planner, none taken:
- (a) The exclusion read back and gated with its control as now; the protection class gated only as "the holder's set call
  returned success on every file" (what the simulator can show), its read-back moved to the device list.
- (b) As (a), with the URL value printed as recorded, not gating, labelled "constant on the simulator".
- (c) Keep a read-back gate for the class and run it somewhere that enforces data protection (no such runner here).

### 8.5 brouter

brouter 47284888904 (C) and 47284933356 (planted): every job success. brouter 47284811397 (T): attempt 1 jvm and
jvm-production failed on the 503 above, ios-smoke and ios-memory success; failed jobs rerun once (attempt 2: jvm-production
144909827546 and jvm 144909827972 success; the run is green at attempt 2).

### 8.7 The re-pin to Forager's merge (the planner's message: "pin both pin files to the merge 163efcecd")

Read in Forager: 163efcecd is on `pre-main`; `shared` tree eaed8b35 and the schemas tree c16a3d47 as at 28db252c5; the
fixture folder tree a12bf027 (a README added), `forager-emulator.db` the same blob (59a461c0). **Not as relayed:** Forager's
`AndroidMadeDatabase.kt` changed at the merge (blob 1899d1fc to d920b1c3; Forager's review S2): `write` now takes a
`java.io.File` and checks the `-wal` is empty. Common code cannot name `java.io.File`, so the byte-for-byte copy and the
read test moved from commonTest to `shared/src/jvmTest/jvmAndIos/kotlin`, compiled into jvmTest and iosTest as platform
code, with a stand-in `java.io.File` (path, `exists`, `length` over NSFileManager) in iosTest only. All three pin files
name 163efcecd (`forager-fixture.pin` with tree a12bf027).

Run on 0d7fb4f, against its commit message's prediction: shared 47296215372 **success** (shared-linux 144916304952: the
copy "is Forager's at 163efcecd..., byte for byte", its control differs, both fixture controls refused, the hash OK;
shared-ios 144916304455: 17 classes on the simulator and the JVM, 0 failures, REPO lines as on a2ce57b on both). app
47296215552: app-klibs, app-bundle success; app-framework 144916305033 failure on the same three `ForagerRepositoriesTest`
cases (8.4), "29 tests completed, 3 failed". **Held.** The planted branch stays at Forager's `shared-repositories-revert`
6abada680 (cut from 28db252c5, whose `AndroidMadeDatabase.kt` it carries); it was not re-run on the merge.

### 8.6 Disclosures

**Confirmed against inferred.** Confirmed from CI logs and XML: every run, job, count and line above. Run locally on Linux,
not evidence: the JVM tests (125, 0 failures) and the iOS test compiles at 28db252c5; the fixture controls. Inferred: that
SQLite creates `-wal` and `-shm` at the first use in WAL mode and deletes them at the last close (the tests saw all three
present after a write); that Room 3's pool does not close idle connections, so the files are not recreated while open.

**What the simulator cannot show.** A phone's data protection at all (8.3: the class is not readable, so not even that it
is set); a locked iPhone, and whether a recording keeps writing under class C while locked; a real iCloud or device backup
leaving the files out (only the key is shown set); Apple's documented inheritance of a folder's class by new files.

**Premises that were wrong.** The simulator gate for the protection class (8.4). The relay's "the fixture is unchanged"
held for the file, but the values file beside the test changed and needed a JVM-only type (8.7). Mine: the planted run's
`kept=8` (8.2).

**Decided beyond the dispatch's words.** A third pin file for the fixture, with the same one-commit rule as the schemas'
pin, and its hash checked in Gradle rather than in the test; Forager's `AndroidMadeDatabase.kt` copied byte for byte and
held to Forager's by a CI comparison, rather than values retyped; the test unmapped in `test-map.tsv` (its Android class
has three Robolectric-only tests, and the map requires every one); the holder throws when an attribute cannot be set; the
attributes set in Room's `onOpen` and again after the first use; the two data commits after C; the `jvmAndIos` folder and the iosTest `java.io.File` stand-in (8.7); brouter predicted green
on T, where "T red on all three workflows" was read as red where the change can reach.

### 8.8 The planner's option (b), and CI green on all three workflows

The planner's message, verbatim in part: "option (b). Keep the backup-exclusion read-back gated with its control (the
owner's privacy feature, RECORD -289). For the protection class: gate only that the set call returned success on every
file ... print NSURLFileProtectionKey's value as recorded, labelled \"constant on the simulator; not evidence\", and move
the read-back to the device list". Recorded there as a technical call, the protection-class gate having been the planner's
design, not an owner ruling.

**3dcd97f** (read: the diff):
- `ForagerRepositories.protectionSetOn`: each path (the folder, `forager.db`, `-wal`, `-shm`) whose class-C call succeeded
  during `open`. A failed call still throws, so the holder never runs with the class unset.
- The gate, per file: present; "no successful class-C call recorded"; "excluded from backup is ..., not true" (read back
  from the file, unchanged). The URL value is printed after every reading as
  `url-protection=... (constant on the simulator; not evidence)`, never gated.
- Control 1, `controlTheGateRefusesFilesWhoseProtectionWasNotSet`: exclusion set, protection call skipped. Expected and got
  refusals by the record check alone, on all three files.
- Control 2, `controlTheGateRefusesFilesNotExcludedFromBackup`: the protection call made and recorded, exclusion skipped.
  Expected and got refusals by "excluded from backup is false, not true" alone (before, it also saw the always-absent class).
- The folder: its class-C call recorded, instead of a class read back.

**Runs, against 3dcd97f's prediction:** app 47299475609 **success**: app-framework 144927114747 (`ForagerRepositoriesTest`
5 of 5 on the simulator, `CoreLocationWrapperTest` and `IosLocationTrackerTest` as before, "OK on the iOS simulator: all 3
classes ran"), app-klibs 144927115092, app-bundle 144927115290, png-region. FILES lines: `protection-set=true
excluded=true` on the holder's three files after a write, after reopening and at the default path, and on the folder;
`protection-set=false excluded=true` on control 1; `protection-set=true excluded=false` on control 2. **Held.** 3dcd97f
changes only `app/src/**`, which shared.yml does not list and brouter.yml ignores, so neither ran on it; at the re-pin
0d7fb4f, shared 47296215372 and brouter 47296215384 (jvm, jvm-production, ios-smoke, ios-memory) are **success**. So all
three workflows are green on the code at 3dcd97f.

**Device list (moved here from the simulator gate).** On an iPhone: `forager.db`, `-wal`, `-shm` and their folder read back
`NSFileProtectionCompleteUntilFirstUserAuthentication` (by `attributesOfItemAtPath` and by `NSURLFileProtectionKey`), and
a control file set to another class reads that class; with the phone locked after its first unlock a recording keeps
writing; an iCloud backup leaves the three files out. None of these is shown here.

### 8.9 The review's B1, S2, S3 and N5, and the owner's excluded folder (RECORD -295)

The review: `docs/audits/2026-12-04-repositories-ios-review.md` (6aeaf4e). The owner, RECORD -295, verbatim choice:
**"Excluded subfolder (Recommended)"**: the database in its own folder with the folder itself excluded from backup, so every
file SQLite or Room creates in it is excluded from the moment it exists; the gate lists the folder and requires the folder
and every file inside excluded, with a planted stray-file control.

**Commits.**
- **e144aa1, T** (holder not yet moved). S2: `setProtectionClassC(path, record)` adds to the record itself, only after
  Foundation's call succeeded; the holder takes its calls from `DatabaseFileCalls` (`protect`, `excludeFolder`,
  `excludeFile`, the real ones by default) and never writes the record. The gate lists the folder: the folder excluded
  (read back) and class-C-recorded; `forager.db` present; every file printed by name, excluded by its own key or the
  folder's, and class-C-recorded on it or the folder. It runs after a write, after closing and after reopening. A stray
  file planted with NSFileManager must pass through the folder; so must the holder with its per-file exclusion patched out.
  Controls, all through the holder: the protection call patched out; the folder exclusion skipped plus a stray file; both
  exclusions skipped. S3: app.yml's comment now says what is read back and what is only recorded. N5: the iOS
  `java.io.File.length()` stand-in throws when Foundation reports no attributes or size.
- **18b444e, C.** `ForagerRepositories.open` creates the folder if it is missing, then protects and excludes it before the
  database is built or opened; the default path is `Library/Application Support/Database/forager.db`; at each open (Room's
  `onOpen` and after the first use) both are set on **every file in the folder** (`filesInDatabaseFolder`), not on a fixed
  list of names.

**Runs** (macOS arm64 capacity was short: jobs queued about an hour, several "not acquired by Runner"):
- **T, e144aa1:** app 47394876837, app-framework 145257630477 **failure**, "32 tests completed, 6 failed". Predicted 5 of 8;
  **a sixth failed too**, `controlTheHolderWithTheFolderExclusionSkippedIsRefused`, because the unchanged holder did not
  exclude a file I did not predict would be listed: **`forager.db.lck`** (`excluded own=false via-folder=false`). That
  confirms the review's inferred B1 on the simulator: Room 3 creates the lock file beside the database at the first open.
  app-klibs success; app-bundle not acquired by a runner twice (145257631103, then 145303012327 after one rerun); I stopped
  waiting on it. shared 47394876846 success (both jobs; the N5 stand-in compiles and the fixture still reads back).
  brouter 47394876836: jvm-production success; jvm failed on the same outside "curl: (22) … 503" in `:brouter:msunReference`,
  rerun once (attempt 2, 145304542871: success); ios-smoke success on attempt 2; ios-memory not acquired by a runner on attempt 2
  (145304543541).
- **C, 18b444e:** app 47395036711 **success** (app-bundle needed one rerun after "not acquired"): app-framework
  145258191037 `ForagerRepositoriesTest` 8 of 8; app-bundle 145309845175, app-klibs, png-region success. shared and
  brouter did not run (only `app/src/**` changed); their last runs are T's above. FILES lines (simulator-checked):
  - holder, after a write, after closing and after reopening: folder `excluded=true protection-set=true`; files
    `forager.db`, `forager.db-shm`, `forager.db-wal`, **`forager.db.lck`** (after closing: `forager.db` and
    `forager.db.lck` only), each `excluded own=true via-folder=true`;
  - default path `…/Library/Application Support/Database/forager.db`: the same four files, all excluded both ways;
  - stray file: `forager.db.stray excluded own=false via-folder=true`, the gate passes; per-file exclusion patched out:
    every file `own=false via-folder=true`, the gate passes;
  - control, protection patched out: folder `protection-set=false`, every file `protection-set own=false via-folder=false`,
    refused by the record checks only;
  - control, folder exclusion skipped with a stray file: folder `excluded=false`, the four database files `own=true`, the
    stray `own=false via-folder=false`; refused on the folder and the stray only;
  - control, both exclusions skipped: folder and every file `false`; refused on the folder and on all four files.
  **Held.**

**What the simulator cannot show, added to the device list:** that iCloud or a device backup leaves out a file whose own
key is unset when its folder's key is set (Apple documents a directory's key as covering its contents; the gate counts
`via-folder` on that documentation, read, not observed); that files created in the folder take its protection class.

**Disclosures.** Confirmed from CI: every line above, and the `.lck` file. Inferred: that no other file than these five
names appears in normal use (the gate would list it). Premises that were wrong: mine, T's prediction of 5 failures, not 6
(the `.lck`). Decided beyond the message: the folder name `Database` (the owner's example); the holder applies the per-file
calls to every file in the folder; the gate counts a file excluded or class-C-recorded through its folder; the positive
check with the per-file exclusion patched out (the review's S2 mutation run through the holder: covered by the folder, so
it passes, and the folder-skipped control is what refuses).

### 8.10 The re-review's SF1, and brouter's ios-memory (RECORD -299)

The re-review: `docs/audits/2026-12-04-repositories-ios-rereview.md` (25a3b35), B1 closed, nothing blocking. The owner,
RECORD -299, verbatim choice: **"Fix SF1, merge when ios-memory is green (Recommended)"**.

- **931e891, T:** the folder listing becomes a `DatabaseFileCalls` call (`listFolder`, default `namesInFolder`, which returns
  Foundation's listing or null); `controlTheHolderFailsToOpenWhenTheFolderCannotBeListed` opens the holder with
  `listFolder = { null }` and requires `open` to fail with "could not list the database folder <folder>". app 47418327447,
  app-framework 145339876665 **failure**, "33 tests completed, 1 failed", that test only, "the holder opened although the
  folder could not be listed" (FILES line "open succeeded"). **Held.** Its app-bundle was still queued for a runner when I
  stopped watching it; it is not needed for the result.
- **40e5602, C:** `filesInDatabaseFolder` throws "could not list the database folder …" on a null listing. app 47418372339
  **success**: app-framework 145340033172 `ForagerRepositoriesTest` 9 of 9 (FILES line "open failed: could not list the
  database folder …"), app-bundle 145340033573, app-klibs, png-region. **Held.**
- **brouter:** `brouter.yml` has no `workflow_dispatch` (its triggers are `push`, outside its ignored paths, and
  `pull_request`), so I could not start a run on the head and pushed nothing extra. Every commit after e144aa1 changes
  only `app/src/**` and `docs/**` (`git diff e144aa1 HEAD` outside those paths is empty), which brouter.yml ignores, so its
  inputs at the head are e144aa1's. Its run there, 47394876836, finished **success** on attempt 3: **ios-memory
  145337636814 success**, ios-smoke, jvm and jvm-production success.
