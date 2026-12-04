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
