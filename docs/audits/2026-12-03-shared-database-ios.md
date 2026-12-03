# The shared database on iOS: pre-build report (dispatch `2026-12-03-shared-database-ios.md`, step 1)

Linden Caliper, coder. Dispatch read from `origin/records-after-236` (`docs/dispatches/2026-12-03-shared-database-ios.md`);
RECORD -268, -269 read there. Forager's report `docs/audits/2026-12-03-shared-database.md` read on Forager
`shared-database` (2f266ae1b). Branch `app-shared-db` from `origin/app` 76ca334. This section is pushed before any build,
source or test change. Every claim is marked (read) with its place, (run) with the command or run, or (inferred).

The planner's message during step 1 (Forager's independent review, 427aac862, items N1 and S1) is answered in 1.6.

## 1. What the build needs

### 1.1 The fetched code at the pin (read)

- Forager 7f5e50e50: `git rev-parse 7f5e50e50:shared` prints c0d9f2cdc15df0e0c5895a0089aacbf5e6d67d87, the tree RECORD -268
  names. Its `shared/src/commonMain/.../data/local/` holds 21 files: `ForagerDatabase.kt`, the entity files, 8 DAOs,
  `Migrations.kt`, `MigrationRouteTrips.kt`. Imports across `shared/src`: only `androidx.room3.*`, `androidx.sqlite.SQLiteConnection`,
  `androidx.sqlite.execSQL`, `kotlinx.coroutines.flow.Flow` and `kotlin.math.*`. No driver is named in the fetched code.
- `ForagerDatabase` carries `@ConstructedBy(ForagerDatabaseConstructor::class)` and `expect object ForagerDatabaseConstructor`;
  `ALL_MIGRATIONS` is now in the companion (`ForagerDatabase.ALL_MIGRATIONS`, public), not top level as in probe B2's copy.
- The planted control a71e42e7d: one line, `MigrationRouteTrips.kt` `MIGRATION_23_24` adds `linkedTripId` as `INTEGER`
  instead of `TEXT`; its `shared` tree is 5e77c3784c7e4a52dafc42d7600d68114c14e892.
- Forager's exported schemas (`app/schemas/com.zynergylabs.forager.app.data.local.ForagerDatabase/`, 4.json to 24.json, 21
  files) are outside `shared/`, so the existing fetch does not bring them. Their tree is c16a3d471adc417daeb6fcdfcc9db1510ecf8697
  at 42bde72 (the current pin), at 7f5e50e50 and at a71e42e7d alike.

### 1.2 This repository's `:shared` (the planner's N1: it does not inherit Forager's build file)

`shared/build.gradle.kts` is this repository's own over the fetched sources (read, its header). To compile the fetched
database it needs, as Forager's own file at 7f5e50e50 has them:
1. the KSP plugin, `com.google.devtools.ksp` 2.3.12 (Forager's catalog), declared `apply false` in the root
   `build.gradle.kts` beside the Kotlin plugin and applied in `:shared`;
2. `androidx.room3:room3-runtime` 3.0.3 in `commonMain` (as `api`: the database's public types extend Room's);
3. `room3-compiler` 3.0.3 on `kspJvm`, `kspIosArm64` and `kspIosSimulatorArm64`;
4. `-Xexpect-actual-classes`;
5. a schema location for Room's export (1.6).

For the tests (`commonTest`): `room3-testing` 3.0.3 (MigrationTestHelper), `androidx.sqlite:sqlite-bundled` 2.7.1 (the
bundled SQLite driver: the same SQLite compiled in on the JVM and iOS, probe B2's driver; 2.7.1 is what room3-runtime 3.0.3
requires) and `kotlinx-coroutines-test` 1.11.0 (Forager's coroutines version). All five as exact versions in
`gradle/libs.versions.toml`. The driver is a test dependency only: nothing in the fetched code or the app opens a database
yet.

**The schemas.** A second pin file, `shared/forager-schemas.pin`, names Forager's schema folder and its tree, fetched by the
same `tools/fetch-shared.sh` (so the tree check, the stamp and the `.git` refusal apply unchanged) into
`build/fetched/schemas/<database's qualified name>/`, the layout MigrationTestHelper reads. A new task refuses the fetch
unless the two pin files name one commit. The tests find the folder through a constant generated into
`build/generated/schema-paths` (the simulator's test process reads the host's files; probe B2's way).

**The own-sources gate** (`checkOwnSources`, S3): it allows only folders of source sets whose names end in `Test`. The
new files are `commonTest/.../ForagerDatabaseTest.kt`, `jvmTest/.../DatabasePlatform.jvm.kt` and
`iosTest/.../DatabasePlatform.ios.kt` (`iosTest`, so both iOS targets have the `actual`s). The generated constant and
KSP's output are under `build/`, outside `src/`. Nothing to change in the gate. (run, locally: "OK: shared/src holds 10 files")

### 1.3 The reach gate (S1, SF2), and why `brouter.yml` changes

To link Room into the app's framework, `:app` must depend on `:shared` (`api(project(":shared"))` and
`export(project(":shared"))` in `app/build.gradle.kts`). `tools/shared-reach.py` refuses any build file naming `:shared`
while `brouter.yml` ignores a path under `shared/` (its docstring, item 2: "The day a build file names :shared, this fails,
and brouter.yml's ignore lines must go"). (run, locally: four FAIL lines on `app/build.gradle.kts:19` and `:31`.)

So `brouter.yml`'s three ignore lines `shared/src/**`, `shared/forager.pin`, `shared/test-map.tsv` go (its own comment
says the same). Its `.github/workflows/shared.yml` line stays. Effect: a pin move now runs the engine's workflow too.

The gate is not changed. Its controls in `tools/shared-gate-controls.sh` read copies of the real tree, and the S1 (b),
SF2 V1 to V7 and SF-3 controls need a `brouter.yml` that ignores `shared/` to show a refusal. Without those lines they
would pass for no reason, so each copy puts the three lines back first (`put_back_ignores`). Two changes in the same
direction: S1 (b) now must name the planted `brouter/build.gradle.kts` (before, any refusal counted, and the real
`app/build.gradle.kts` would now give one). And a new control, S1 (c), takes the real build scripts with the three lines
put back, which must be refused on `app/build.gradle.kts`. (run, locally: every control OK, the positive control OK.)

### 1.4 The framework link

- `app/build.gradle.kts`: `api(project(":shared"))` and `export(project(":shared"))` in the framework. Export keeps
  `:shared`'s public declarations in the framework and its header, so the database, its DAOs and the generated
  `ForagerDatabaseConstructor`, with the Room runtime they reach, are linked before any app code calls them. No app source
  changes.
- `iosApp/project.yml`: `-lsqlite3` added to `OTHER_LDFLAGS`. room3-runtime's iOS klib depends on androidx.sqlite's
  `sqlite-framework` and its `sqlite3` cinterop (read: the klib manifest's `depends=` line, and its linkdata names
  `androidx.sqlite.driver.NativeSQLiteDriver`). A static framework carries no linker options, so if any `sqlite3_`
  symbol is reached, the app's link must name the system SQLite itself. Whether one is reached I cannot tell without
  linking (inferred); app.yml records the framework's undefined `_sqlite3_` symbols.
- `app.yml`: `app-shared-db` in the branch list; a new gating step after the MapLibre step: the header must declare
  `ForagerAppForagerDatabase` and `ForagerAppForagerDatabaseConstructor`, and `nm` of the binary must show symbols naming
  `ForagerDatabase_Impl` and `androidx.room3`. It also records the undefined `_sqlite3_` symbols and the binary's size.
- Baseline for size: `app` 76ca334, run 47110035527, job app-framework 144266028822: `ForagerApp` binary 319,169,688 bytes,
  `ForagerApp.h` 8,584 bytes (read, its `ls -laR` lines).

### 1.5 The tests (run on `jvm` and `iosSimulatorArm64`, from the fetched classes, not copies)

`ForagerDatabaseTest`, probe B2's three tests (`SchemaProbeTest`, e7e83eb) moved onto the fetched `ForagerDatabase`,
`ForagerDatabaseConstructor` and `ForagerDatabase.ALL_MIGRATIONS`:
1. `freshDatabaseHasVersion24AndAndroidsIdentityHash`: Room creates a new database; `user_version` 24 and identity hash
   e8c001f1a8a70ffbc9b34c7818d045c5 read back from `room_master_table`.
2. `version4MigratesThroughAll21MigrationsAndValidatesAgainst24Json`: MigrationTestHelper creates version 4 from 4.json
   (its hash b72e6fa12fdcbd79e9526e3ca760683d checked), adds a row, runs the 21 migrations and validates against 24.json;
   the row survives. Also asserts `ALL_MIGRATIONS.size == 21`.
3. `generatedDatabaseOpensAVersion4FileThroughAll21Migrations`: Room's own open path, a version-4 file opened by the
   generated database with the 21 migrations registered.
Each prints a `DB <platform> ...` line. On iOS the platform name is `iosSimulatorArm64` only when `SIMULATOR_UDID` is set.
The class goes into `SHARED_CLASSES`, so `junit-ran.py` gates that it ran on both sides (strict mode on the simulator). It
gets no rows in `test-map.tsv`: it copies no Android test. A new gating step in both jobs: each KSP task's exported
`24.json` equals Forager's at the pin byte for byte. Another, recorded: the `DB` lines from the XML.

### 1.6 The planner's message: Forager's review N1 and S1

- **N1** is 1.2: this repository adds Room, KSP (`kspJvm` too), `-Xexpect-actual-classes` and a schema location itself.
- **S1** (the three KSP targets racing to write one schema file): here each KSP task gets its own location,
  `shared/build/room-schemas/<task name>/`, set per task through `KspAATask.kspConfig.processorOptions` (read: the KSP
  2.3.12 Gradle plugin's `KspGradleConfig.getProcessorOptions()`). No two tasks write one file, and all three exports can
  be compared with Android's 24.json. (run, locally, a clean `shared/build`: all three tasks wrote `24.json`, each `cmp`
  equal to the fetched 24.json.)
- **What I need from Forager:** nothing. This build never reads Forager's `shared/build.gradle.kts`. If Forager moves its
  export to `kspJvm` only, that changes its `shared/` tree. A pin taking it would need the new commit and tree, and this
  build would stay as it is.

## 2. Step 2: T then C

- **T**: everything above except the pin: the tests, the build changes, the second pin file (commit 42bde72, tree
  c16a3d47, the schemas being the same tree there), the workflows, the controls, `-lsqlite3`. `forager.pin` unmoved. So
  T's only cause of red is the missing database classes. I chose this over putting the build changes in C, so that C is
  only the pin move.
- **C**: `forager.pin` to 7f5e50e507303be1b719af4f780e5f2da28183f7 / c0d9f2cdc15df0e0c5895a0089aacbf5e6d67d87 and
  `forager-schemas.pin`'s commit to the same. Nothing else.
- **Planted control**: throwaway branch `app-shared-db-revert` from C, both pins at a71e42e7dc0775195538683ad0ba5b9e51af59b2
  (tree 5e77c3784c...), never merged.

## 3. Predictions (inferred, except where marked run)

**T, `shared` workflow**
- `shared-linux`: the fetch controls, mutations, reach gate (OK, with no shared/ ignores) and S5 green. The build step
  fails at `:shared:compileTestKotlinJvm` with `e:` lines `Unresolved reference 'ForagerDatabase'` in
  `ForagerDatabaseTest.kt` and `DatabasePlatform.jvm.kt`, and nothing else unresolved from Room (run, locally: exactly
  this; the main compiles and the three KSP tasks pass, KSP finding no `@Database`). Compile gate red; junit-ran red
  (no XML); the 24.json step red (no export); S3 control and the gate controls green.
- `shared-ios`: the same compile failure (`--continue`, so `compileTestKotlinIosSimulatorArm64` fails too); every test
  gate red.
- `app`: klibs green; framework linked, but the new database step red: no `ForagerDatabase` in the header, 0 Room
  symbols (nothing reaches Room at the old pin). app-bundle green.
- `brouter`: runs (`brouter.yml` changed); green, counts as `app`'s.

**C**
- `shared-linux` green: no `e:` line; the existing 6 classes as before plus `ForagerDatabaseTest` 3 of 3 (run, locally:
  jvmTest 34 tests, 0 failures; `DB jvm` lines with user_version 24 and hash e8c001f1...). Three `24.json` byte-equal
  (run, locally). Expect 21 `w:` lines per compile on the migrations' parameter name (`db` against Room's `connection`),
  harmless (run, locally).
- `shared-ios` green: the same on the JVM, and 3 of 3 on the simulator, with `DB iosSimulatorArm64 fresh:
  user_version=24 identity_hash=e8c001f1a8a70ffbc9b34c7818d045c5`, `helper created ... b72e6fa1...` and two lines
  `migrated ... e8c001f1...` (inferred from probe B2's green on copies). S6 and the comparison unchanged.
- `app`: the framework gains the database classes in its header and Room in its binary; the database step green; the
  binary larger than 319,169,688 bytes by Room, its dependencies and the exported classes (a few MB, inferred, not
  measured). app-bundle green with `-lsqlite3`. Undefined `_sqlite3_` symbols: 0 or a few, unknown.
- `brouter`: runs (pin moved, ignore lines gone); green.

**Planted control (a71e42e7d)**
- Fresh-database test green (no entity changed, so the generated hash is the same). Tests 2 and 3 red on both sides with
  `IllegalStateException: Migration didn't properly handle: planned_trip_route_stops`, expected `linkedTripId` TEXT,
  found INTEGER: Room's validation after the 23-to-24 step. Test 2 fails in MigrationTestHelper's validation against
  24.json, test 3 in Room's open (`RoomConnectionManager`). (run, locally on the JVM: exactly these two, that message, at
  `RoomConnectionManager.kt:231`.) The 24.json exports stay equal (the plant touches no entity). `shared-ios`: the same two
  red on the simulator. Every other gate as at C.

## 4. Disclosures

**Confirmed against inferred.**
- Read: the dispatch, RECORD -268 and -269, Forager's report, the fetched files at 7f5e50e50 and the control's diff,
  the trees above, room3-runtime 3.0.3's iOS klib manifest, the baseline framework size.
- Run locally on Linux, not evidence: the T compile failure; the C build (all three main compiles, iOS test compile for
  the simulator, the three KSP exports equal, `jvmTest` 34 of 34); the control on the JVM (two red, as above); the reach
  gate and every gate control; `:app`'s two klibs with `:shared` as a dependency.
- Inferred: everything on macOS. The framework header names, the `nm` symbol forms (`ForagerDatabase_Impl`,
  `androidx.room3` in Kotlin/Native's symbol names), whether `-lsqlite3` is needed, the size increase.

**Could not determine.**
- Whether Room's iOS runtime reaches `sqlite3_*` symbols in the framework (so whether `-lsqlite3` is needed).
- Whether the gate's `nm` patterns match Kotlin/Native's symbol names in a static debug framework. If they do not, that
  is the gate's mistake, to be fixed and stated, not loosened.
- Anything on an iPhone; `iosArm64` beyond its klib and KSP.

**Premises that were wrong.**
- The dispatch's step 1 implies `:shared` alone needs changes. Linking Room into the app also needs `:app` to depend on
  `:shared`, and that requires `brouter.yml`'s shared/ ignore lines to go (1.3).
- The dispatch names "the bundled SQLite driver" under what `:shared` needs to compile the fetched code. The fetched code
  names no driver. It is needed only by the tests.

**Decided beyond the dispatch's words.**
- The schemas come in by a second pin file and the existing fetch script, held to `forager.pin`'s commit.
- Per-task schema locations (1.6), and the gating step comparing all three exports with Android's 24.json.
- Export of `:shared` from the framework rather than app code calling the database.
- `-lsqlite3` in the Xcode project.
- T carries all build changes, and C is the pin alone (section 2).
- The gate controls put the removed ignore lines back in their copies; S1 (b) is tightened and S1 (c) added (1.3).

## 5. Results against sections 2 and 3

Commits on `app-shared-db`: 3d7b271 (this report, sections 1 to 4), 67fba29 (T), 581cd62 (C at 7f5e50e50),
5dd99dd (C at 57e6ae5a8), 4a26e2b (merge of `app` b2e4717). Control: `app-shared-db-revert` 709605e, cut from 581cd62,
never merged. Every iOS result below is simulator-checked.

**The planner's two messages during the build.** (1) The pin changed after C was pushed: Forager fixed its review's S1
and S2, and the planner sent 57e6ae5a881fa9bb25c3ea56e388d32fa691887c, `shared` tree a562112f17b7217d0236a30d7b08b23ef7b4acbb
(Forager CI 47122542771). I checked it (run): `git rev-parse 57e6ae5a8:shared` prints that tree; the only change under
`shared/` since 7f5e50e50 is Forager's `shared/build.gradle.kts`, which this build does not read; the schemas' tree is
still c16a3d47. 5dd99dd moves both pin files to it. C's runs at 7f5e50e50 were superseded: I cancelled them
(shared 47126325909, app 47126325707, brouter 47126325819) after shared-linux 144323608976 had passed. The shared code at
both pins is the same, so the control (a71e42e7d) stays as the dispatch named it. Section 1.6's design already exported
each KSP target to its own folder, so my build file did not change. (2) `app` moved to b2e4717 (RECORD -270): 4a26e2b
merges it, with one conflict in app.yml's branch list, resolved by keeping both entries. The revert branch was not pushed
again, so it is not merged.

### 5.1 T, 67fba29: red, as predicted, for the predicted reason

- `shared` run 47122694504: **shared-linux 144310614646 failure.** The fetch controls, mutations, reach gate (OK, no
  shared/ ignores), S5 and S3 passed. The build failed at `:shared:compileTestKotlinJvm` with 47 `e:` lines. Every one is
  in `ForagerDatabaseTest.kt` or `DatabasePlatform.jvm.kt` and traces to `ForagerDatabase`, `ForagerDatabaseConstructor`
  or `ALL_MIGRATIONS` being unresolved; nothing from Room is unresolved. The main compiles and all three KSP tasks ran.
  The compile gate, junit-ran (7 of 7 classes not run) and the 24.json step were red (no export).
  **shared-ios 144310614876 failure:** 75 `e:` lines, the same kinds in the JVM and iOS test files, and every test gate red.
- `app` run 47122694134. Attempt 1: app-klibs 144310612949 failed on `Plugin [id: 'com.google.devtools.ksp', version:
  '2.3.12'] was not found` (outside: a plugin download, like RECORD -263's). Failed jobs were rerun once. Attempt 2:
  **app-klibs 144318726028 success; app-framework 144318725405 failure, only on the new database step**: "the header
  declares no ForagerDatabase class", "no ForagerDatabaseConstructor", "naming ForagerDatabase_Impl: 0". The framework
  linked (`ForagerApp` 322,039,560 bytes). **app-bundle 144318729405 success.** Attempt 1's framework 144310613424 failed
  the same way.
- `brouter` run 47122694216. Attempt 1: jvm 144310613990 and jvm-production 144310614604 failed on the same KSP plugin
  download (outside). ios-smoke 144310614663 was cancelled after 21 minutes with no log (never acquired). ios-memory
  144310614349 passed. Failed jobs rerun once. Attempt 2: jvm 144353726812, ios-smoke 144353727287, jvm-production
  144353727566 success.

**Against 3 (T).** Met: the compile failure and its cause, every test gate red on both jobs, klibs and bundle green,
the framework step red on the header and `ForagerDatabase_Impl`, brouter green.

Wrong, two predictions:
- **"0 Room symbols"** at T. nm counted 3,941 lines naming `androidx.room3`, so that part of the gate does not tell T
  from C. The header and `ForagerDatabase_Impl` checks do. I leave the Room check in: it is a floor, not a test of the
  change.
- **"the gate controls green"** at T. `shared-gate-controls.sh`'s S7 controls could not be planted because the T log
  shows `compileTestKotlinJvm FAILED`, not a header they can rewrite. Two FAIL lines. Every other control behaved.

### 5.2 C, 5dd99dd (pin 57e6ae5a8): green

- `shared` run 47128462346 success.
  - **shared-linux 144331260050:** 0 `e:` lines, every compile task ran; all 7 classes ran; each of the 3 KSP exports'
    `24.json` equals Forager's (43,099 bytes, sha256 cc77e081...); S3's control, every gate control and the mutations OK.
  - **shared-ios 144331259610:** the same; on the JVM and the simulator each, 34 tests, 0 failures, 0 skipped
    (`ForagerDatabaseTest` 3, `CivilTwilightTest` 8, `CrossPlatformComparisonTest` 1, `EpochMillisTest` 4,
    `NavigationWordsTest` 8, `SoilMoistureScaleTest` 3, `SunCrossingTest` 7); "OK on the iOS simulator: all 7 classes ran";
    S6 26 of 26 on both; the comparison and its controls OK. Its `DB` lines, from the simulator:
    `DB iosSimulatorArm64 fresh: user_version=24 identity_hash=e8c001f1a8a70ffbc9b34c7818d045c5`;
    `helper created: user_version=4 identity_hash=b72e6fa12fdcbd79e9526e3ca760683d`;
    `helper migrated: user_version=24 identity_hash=e8c001f1... trip=A made-up trip|2026-12-03`;
    `room-open migrated: user_version=24 identity_hash=e8c001f1...`. The JVM printed the same four.
- `app` run 47128462317.
  - **app-klibs 144331258936 success.**
  - **app-framework 144331259225 success.** The database step printed `@interface ForagerAppForagerDatabase :
    ForagerAppRoom3_runtimeRoomDatabase` and `@interface ForagerAppForagerDatabaseConstructor`, "naming
    ForagerDatabase_Impl: 136; naming androidx.room3: 4115", and "OK: the framework carries ForagerDatabase...". Undefined
    `_sqlite3_` symbols: 349.
  - **app-bundle 144331260920 success:** the app linked with `-lsqlite3` and launched on the simulator, its gates as on `app`.
- `brouter` run 47128462597: jvm 144331257564, jvm-production 144331257596, ios-smoke 144331260559 success; ios-memory
  144331258155: see 5.5.
- C at 7f5e50e50 (581cd62), before the pin changed: shared-linux 144323608976 success (the same OK lines, the three
  `24.json` equal, the JVM's four `DB` lines). Its other jobs were cancelled (above).

**The framework's size.**

| | `ForagerApp` binary | `ForagerApp.h` |
|---|---|---|
| `app` 76ca334 (job 144266028822) | 319,169,688 bytes | 8,584 bytes |
| T (job 144318725405) | 322,039,560 bytes | 37,911 bytes |
| C (job 144331259225) | 324,721,488 bytes | 384,027 bytes |

C is 5,551,800 bytes (about 1.7 %) over `app`. The header grows because exported `:shared` brings ObjC declarations for
the domain classes (from T on) and for the database, its DAOs and the Room types they name (from C).

**Against 3 (C).** Met: everything listed for `shared`, the app's framework and bundle. "A few MB" larger: 5.6 MB.
The `_sqlite3_` question is answered: 349 undefined symbols, so `-lsqlite3` is needed (or another way of linking SQLite).

### 5.3 The planted control, 709605e (pins at a71e42e7d): red on the simulator for the predicted reason

`shared` run 47126351751.
- **Attempt 1, shared-linux 144323701474 failure:** 0 `e:` lines; the three exports' `24.json` still equal; jvmTest "34
  tests completed, 2 failed": `version4MigratesThroughAll21MigrationsAndValidatesAgainst24Json` and
  `generatedDatabaseOpensAVersion4FileThroughAll21Migrations`, each `IllegalStateException: Migration didn't properly
  handle: planned_trip_route_stops`. The fresh test passed (`DB jvm fresh ... e8c001f1...`). Every gate control OK.
- shared-ios 144323700866 was cancelled before it started (never acquired), so the run's failed jobs were rerun once.
- **Attempt 2, shared-ios 144368643475 failure:** on the simulator, `ForagerDatabaseTest` 3 tests, 2 failures. The same
  two tests failed with `kotlin.IllegalStateException: Migration didn't properly handle: planned_trip_route_stops`,
  expected `linkedTripId` type `TEXT` affinity 2, found type `INTEGER` affinity 3. `DB iosSimulatorArm64 fresh:
  user_version=24 identity_hash=e8c001f1...` passed. The JVM in the same job failed the same two; every other class ran
  and passed; the exports were equal.
- Attempt 2's shared-linux 144368643937: failure again, the same two (rerun with the failed jobs).

**Against 3 (control).** Met in every part, on both sides.

### 5.4 Every existing gate

At C (5dd99dd), as at `app`: fetch controls and mutations; S1/SF2/SF-3 reach gate and all their controls (20 `OK: the
control '...'` lines and the positive control, the new S1 (c) among them); S3 and its control; S5; S6 (26 of 26 on both);
S7 and its controls; the cross-platform comparison and its four controls; junit-ran on both sides; the app's
framework, MapLibre, bundle and launch gates; brouter's gates on its green jobs.

### 5.5 brouter at C, and the merge (4a26e2b)

- brouter at C, run 47128462597: ios-memory 144331258155 success too, so all four jobs passed. The run at 709605e (the
  control), 47126351747, also passed on all four jobs: brouter does not read the database. I did not compare its counts
  with `app`'s; its own gates passed.
- After the merge: `shared` 47142940904 success. shared-linux 144383092099 and shared-ios 144383092559 gave the same OK
  lines as C (0 `e:` lines, 7 classes on both sides, three `24.json` equal, S6 26 of 26, `DB iosSimulatorArm64 fresh ...
  e8c001f1...`). Both restored caches ("Cache restored from key: deps-v1-...", "konan-v1-...") and printed no "Cache
  saved" line.
- `app` 47142941146: attempt 1's app-bundle 144383093352 was cancelled before it ran (outside), so the failed jobs were
  rerun once. Attempt 2: app-klibs 144419802445, app-framework 144419803083, app-bundle 144419799466 and png-region
  144419913887 success.
- `brouter` 47142941161: jvm 144383092917, jvm-production 144383093547, ios-smoke 144383093544 and ios-memory
  144383093592 success.

### 5.6 What this does not show

- Anything on an iPhone, and `iosArm64` beyond its KSP export and klib compile.
- The DAOs' queries. The tests open, create and migrate the database; no DAO function is called.
- The app opening the database. The framework carries it, but no app code calls it, and there is no driver in the
  framework yet (the bundled driver is a test dependency).
- The framework header's growth (8,584 to 384,027 bytes): measured, not reviewed.

### 5.7 Disclosures

**Confirmed against inferred.**
- Confirmed from CI, by the run and job named in 5.1 to 5.5: T red for the missing classes alone; C green on both
  `shared` jobs, the app's framework and bundle, and brouter; the four `DB` values on the simulator; three `24.json`
  exports equal to Android's; the control red on the simulator and the JVM, in exactly the two migration tests and for
  `linkedTripId` TEXT against INTEGER; the framework's sizes; 349 undefined `_sqlite3_` symbols.
- Inferred: that the 21 `w:` lines (the migrations' `db` against Room's `connection`) are harmless. They do not fail
  any gate, and I did not read them in CI.

**Could not determine.** Anything on an iPhone. Why T's KSP plugin download failed in four jobs while it worked in
others in the same run (no HTTP status in the log, and it resolved on rerun); I counted it as outside, as RECORD -263's
plugin failures were.

**Premises that were wrong.** Those in section 4. Also two of my own predictions (5.1): Room symbols are in the
framework already at T, so the `androidx.room3` count does not tell T from C; and the S7 controls cannot be planted on a
log whose test compile failed.

**Decided beyond the dispatch's words.**
- Section 4's list.
- Cancelling the superseded runs at 7f5e50e50 once the planner sent 57e6ae5a8.
- Leaving the control on 709605e, cut from the C at 7f5e50e50. Its pins replace both, and the shared sources are the same
  at both commits.
- Not merging `app` into the revert branch, since it was not pushed again.
- No `RECORD.md` or `CLAUDE.md` edit, no pull request, no merge into `app`, no force push.


## 6. The review's S1, S2 and N2 (RECORD -272): stopped on a finding for the owner

The owner chose "Bundled SQLite (Recommended)" and "Fix S1 and S2 first (Recommended)". Commits: 948e881 (S1 T: gates),
145c000 (S1 C: androidx's bundled SQLite in the app, `-lsqlite3` dropped, the tests opening the database through the app's
own builder), 2cd38dc (S2's control and N2's text). Link control `app-shared-db-link-control` f7936e1 (from 145c000,
the bundled driver removed from `:app`), never merged. Every iOS result here is simulator-checked.

### 6.1 The finding: MapLibre Native already links its own SQLite, under the same names

- (read) MapLibre Native FFI 0.202610.0's `libmaplibre-native-c.a` (the app's MapLibre, A2-1) has a member `sqlite3.c.o`
  defining 267 `_sqlite3_*` functions, source id `2024-04-15 13:34:05 8653b758...`: SQLite 3.45.3. androidx.sqlite
  2.7.1's `libandroidXBundledSqlite.a` has a member `sqlite3.o` with the same names, source id `2025-06-06 14:52:32
  b77dc5e0...`: SQLite 3.50.1. Neither renames its symbols.
- (CI) So the app already carried a SQLite before this round. At 948e881 (with `-lsqlite3`, no androidx driver),
  app-bundle 144452549686 printed "ForagerApp.debug.dylib: _sqlite3_ defined 267, undefined 0": MapLibre's. Room's
  `sqlite-framework` references went to MapLibre's 3.45.3, not to iOS's system SQLite. The framework step 144469863628
  counted 22 `_sqlite3_` names that MapLibre's 3.45.3 does not define (newer APIs). Section 1.4's reading of the 349
  undefined symbols as "the system SQLite" was wrong.
- (CI) At 145c000, with androidx's driver in the app: app-bundle 144471272538 **failure**. The app linked, but ld printed
  **260 `warning: duplicate symbol '_sqlite3_...'`**, each in `ForagerApp[4537](sqlite3.c.o)` (MapLibre's) and
  `ForagerApp[4579](sqlite3.o)` (androidx's). The new gate found both SQLite source ids in the debug dylib ("androidx
  3.50.1 1, MapLibre Native's 3.45.3 1") and failed: "the app's code carries MapLibre Native's SQLite, so Room may not run
  androidx's". When ld meets two definitions it warns and keeps one, so for those 260 functions the app runs one build of
  SQLite and the other build for the rest (279 defined). Which copy wins for each name I have not established. That is
  the mixed state the gate exists to refuse.
- (CI) The simulator tests are on androidx's SQLite, through the app's own builder. shared 47167452276, shared-ios
  144471342542: `DB iosSimulatorArm64 fresh: user_version=24 identity_hash=e8c001f1... sqlite_version=3.50.1`, all 7
  classes, S6 26 of 26. But the test executable has no MapLibre, so it cannot show the app's link.

**Why I stopped.** The owner's choice assumed the app could ship androidx's SQLite as the one SQLite. With MapLibre's copy
under the same names, the choices I can see each need the owner or the planner:
(a) androidx's SQLite for both Room and MapLibre: take `sqlite3.c.o` out of MapLibre's library at build time, or ask
MapLibre for a build without it;
(b) MapLibre's SQLite for Room too: no androidx driver, `NativeSQLiteDriver` resolving to MapLibre's 3.45.3, and the
tests would then need a SQLite of that build;
(c) renaming one copy's symbols.
None is a fix I should choose alone.

### 6.2 S2 and N2: done, green

- shared 47167452276, shared-linux 144471341770: "OK: the control: a schemas pin naming another commit was refused (Gradle
  exit 1) and nothing was fetched for it", with the build's line "REFUSED: forager-schemas.pin names commit 42bde72bae...,
  forager.pin 57e6ae5a8...". Then "OK: the mutation: with the check removed, the mismatched schemas pin was accepted and
  fetched (exit 0), so the check is what refuses it". The planted commit's schemas are the same tree, so only the check
  can refuse it.
- N2: `tools/shared-reach.py`'s docstring item 2 and its OK line, text only. The new line reads "OK: a push changing only
  shared/** runs app.yml, and no build file outside shared/ names :shared while brouter.yml ignores a path under shared/".
  Every gate control OK (same job).

### 6.3 Runs still open when this was written

- 145c000: shared-ios 144471271675 and app-framework 144471271999 queued. The framework's size after is not measured yet.
- f7936e1 (link control): app-framework 144471463330 and app-bundle 144471463341 queued. Prediction (inferred): the link
  succeeds, because MapLibre's SQLite defines the names, so removing the driver neither fails the link nor leaves
  symbols undefined. The source-id gates go red: androidx's id absent, MapLibre's present.
- brouter 47167452349 (2cd38dc) in progress. brouter runs on 145c000 (47167433583) and f7936e1 (47167486805) were
  cancelled by me as redundant: brouter reads neither change.

### 6.4 Disclosures

**Confirmed against inferred.** Confirmed: the two SQLite builds and their source ids (read from the klibs); the 260
duplicate-symbol warnings and both ids in the app at 145c000; MapLibre's SQLite as the app's only one at 948e881; the
simulator tests on 3.50.1; S2's control and mutation. Inferred: the link control's outcome; that a mix of two SQLite
builds in one process is unsafe (not demonstrated: the app opens no database).

**Could not determine.** Which copy each duplicated name resolved to; whether MapLibre's runtime would work on SQLite
3.50.1; anything on an iPhone.

**Premises that were wrong.** The review's and my section 1.4 reading that the 349 undefined symbols meant the system
SQLite: MapLibre's static SQLite answered them before `libsqlite3` in every app link. The owner's choice's premise that
androidx's SQLite could be shipped as the app's SQLite without touching MapLibre's.

**Decided beyond the words.** The source-id gates (framework and app), because a defined `sqlite3_open_v2` alone was
satisfied by MapLibre's copy. The test's assertion `sqlite_version() == 3.50.1`. The builder file compiled into both
`:app` and `:shared`'s iOS tests. The S2 mutation half of the control. Cancelling two redundant brouter runs. Stopping
here rather than choosing (a), (b) or (c).

## 7. One SQLite: androidx's (RECORD -273)

The owner chose "One SQLite: androidx's (Recommended)": MapLibre Native's SQLite is taken out at build time, so Room and
MapLibre both run androidx's 3.50.1. Commits:
- 8e5f907: T, the gates.
- 2effff4: C, `tools/strip-maplibre-sqlite.sh` and its hook in `app/build.gradle.kts`.
- 1d16289: the framework gate corrected; the script added to app.yml's paths.

Strip control: `app-shared-db-strip-control` 731dac8, from 2effff4 with the hook removed, never merged. Every iOS
result here is simulator-checked.

### 7.1 The step

- (read, both libraries) MapLibre's SQLite is the member `sqlite3.c.o` of `libmaplibre-native-c.a`. MapLibre's other
  members call 31 SQLite functions, plus the data symbol `sqlite3_temp_directory`; androidx's `sqlite3.o` defines every
  one. Ten functions defined only by MapLibre's copy (deprecated APIs) are called by none of them.
- `tools/strip-maplibre-sqlite.sh` runs after every framework link task (`KotlinNativeLink` with a `Framework` binary)
  on the framework's binary, a static archive.
  - It refuses unless there is exactly one `sqlite3.c.o` carrying MapLibre's source id and one `sqlite3.o` carrying
    androidx's.
  - It runs `ar d` and then `ranlib`.
  - It then checks that the member list is the old one less that single entry, that MapLibre's id is gone and that
    androidx's is still there.
  - It prints the removed member's checksum and the archive's checksum before and after.
  - Its lines go through Gradle's output, so they reach both the link log and the xcodebuild log.
- Tried locally (run, not evidence) on an archive built from both libraries with llvm-ar: 514 members to 513, and a
  second run was refused ("0 members named sqlite3.c.o").
- CI, at 2effff4, app-framework 144488765056: "removed MapLibre Native's SQLite 3.45.3 (member sqlite3.c.o, sha256
  508507d9...); members 4898 to 4897, every other member kept; archive sha256 79d943c5... before, 7cd84828... after".

### 7.2 T (8e5f907): red, as predicted

app run 47172323539.
- **app-framework 144488745433 failure:** no strip line; MapLibre's id 1 and androidx's 2 in the framework.
- **app-bundle 144488746138 failure:** no strip line, "duplicate-symbol lines in the app's link: 260", and both SQLite ids
  in the debug dylib. MapLibre's gates still passed there.

### 7.3 C (2effff4, then 1d16289): green, with one gate corrected

**At 2effff4** (app run 47172329346):
- **app-bundle 144488764864 success:**
  - The strip line printed inside xcodebuild.
  - "ForagerApp.debug.dylib: _sqlite3_ defined 269, undefined 0".
  - "SQLite source ids in the app's code: androidx 3.50.1 2, MapLibre Native's 3.45.3 0".
  - "duplicate-symbol lines in the app's link: 0".
  - No libsqlite3 loaded.
  - MapLibre's gates on 3.50.1: A1's first frame and colour check, MapLibre in the app's code, "A2: style loaded", the
    A2-2 blue pixel check and its control, and no "map failed" line. "A2: map idle" was printed; app.yml records it and
    does not gate on it.
- **app-framework 144488765056 failure,** on my own gate from 948e881. It counted only code symbols (T) as defined, so
  androidx's data symbols `sqlite3_temp_directory` and `sqlite3_data_directory` (S) read as unresolved. It also failed on
  18 functions that androidx's build omits:
  - (read: the undefined names of sqlite-framework's `cstubs.bc`; none defined in `libandroidXBundledSqlite.a`) the 18 are
    named only by sqlite-framework's cinterop bridges;
  - (CI) the app's link leaves no `_sqlite3_` name undefined.
- **1d16289** counts code and data as defined and names those 18 functions in `SQLITE_OMITTED_BY_ANDROIDX`. Any other
  unresolved name still fails, and the app-bundle gate (no `_sqlite3_` undefined in the linked code) is unchanged. This
  narrows a gate I added in this round; it is not a pre-existing gate.
- shared 47172329126 success. shared-ios 144488765150 on the simulator, through the app's builder:
  - `DB iosSimulatorArm64 fresh: user_version=24 identity_hash=e8c001f1... sqlite_version=3.50.1`;
  - the helper and room-open paths migrated to 24 with that hash;
  - `ForagerDatabaseTest` 3 of 3 on both sides, all 7 classes, S6 26 of 26.

**At 1d16289:**
- app run 47175997494 success:
  - app-framework 144501882454: "undefined and defined by no member: 18", "unresolved outside the named omissions: 0",
    MapLibre's id 0, androidx's 2.
  - app-bundle 144501882958: the same lines as 2effff4's.
  - app-klibs and png-region success.
- shared 47175997365 success. On the simulator, `sqlite_version=3.50.1`. On Linux, S2's control is OK and every gate
  control is OK.

**brouter** 47172329114 (2effff4): jvm, jvm-production and ios-smoke success; ios-memory 144488766282 still running when
this was written.

**The framework's size:**

| Commit | `ForagerApp` binary |
|---|---|
| 5dd99dd (before S1) | 324,721,488 bytes |
| 8e5f907 (both SQLites) | 327,141,048 bytes |
| 2effff4 / 1d16289 (MapLibre's SQLite stripped) | 325,530,840 bytes |

That is 809,352 bytes over 5dd99dd: androidx's driver and SQLite, less MapLibre's.

### 7.4 The controls

- **Strip control, 731dac8,** app run 47172357476:
  - app-bundle 144488873454 failure: "duplicate-symbol lines in the app's link: 260", "androidx 3.50.1 1, MapLibre
    Native's 3.45.3 1", no strip line, and the one-SQLite gate failed ("the app's code carries MapLibre Native's SQLite").
  - app-framework 144488874079 failure: no strip line; MapLibre's SQLite is still in the framework.
  - As predicted. I cancelled its shared and brouter runs (47172357203, 47172357297), which read nothing it changes.
- **Link control, f7936e1** (bundled driver removed, before the strip existed), app run 47167487036. Attempt 1's
  app-bundle was cancelled before it ran; I reran the failed jobs once.
  - app-framework 144502039769 failure: androidx's id 0, MapLibre's 1, 22 unresolved.
  - app-bundle 144502039051 failure: **the link succeeded**, with "ForagerApp.debug.dylib: _sqlite3_ defined 267,
    undefined 0" and "androidx 3.50.1 0, MapLibre Native's 3.45.3 1". It failed only on the source-id gates. So removing
    the driver neither fails the link nor leaves symbols undefined, because MapLibre's SQLite answers them; only the
    source-id gates catch it.

### 7.5 Disclosures

**Confirmed against inferred.**
- Confirmed from CI: the strip and its checksums; no duplicate symbol; one SQLite id, androidx's, in the app; MapLibre's
  gates passing with it; the simulator tests on 3.50.1; both controls red for the predicted reason; the sizes.
- Read: that MapLibre's calls are all defined by androidx's build.
- Inferred: that MapLibre behaves the same on 3.50.1 beyond what its gates check (style loaded, pixels, map idle printed).
  The app still opens no database of its own.

**Could not determine.** Anything on an iPhone. The `iosArm64` framework: the hook runs on its link task too, but nothing
links it in CI.

**Premises that were wrong.**
- My gate from 948e881 counted only code symbols as defined (7.3).
- The dispatch's expectation for the link control (7.4).

**Decided beyond the words.**
- The step runs on the framework's binary after Kotlin/Native's link, not on MapLibre's library in Gradle's cache.
- The 18 named omissions.
- Cancelling the redundant runs: shared on 8e5f907 (47172323570); app 145c000 (47167433458); brouter 2cd38dc
  (47167452349); the strip control's shared and brouter.
- `tools/strip-maplibre-sqlite.sh` added to app.yml's paths.
