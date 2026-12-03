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
