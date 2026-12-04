# Independent review: `app-repositories` (be71542 to da9c381), step 1's H on iOS

Reviewer, adversarial, from git, the code and CI logs (`gh api`), not the builder's report. Dispatch:
`docs/dispatches/2026-12-04-repositories-ios-build.md` (on `records-after-236`); RECORD -288 to -294; report
`docs/audits/2026-12-04-repositories-ios.md` section 8. Runs: app 47299475609 (3dcd97f; app-framework job 144927114747),
shared 47296215372 (jobs 144916304455 ios, 144916304952 linux) and brouter 47296215384 (0d7fb4f), planted shared 47284933321
(app-repositories-revert 29ba54b; jobs 144879206419, 144879206799). Forager read at 163efcecd. Labels: **read** = in the
code or a CI log; **inferred** = reasoned, not observed.

## Verdict

The pin, fixture and read-back work is sound and I found nothing loosened. One blocking finding on the owner's privacy
feature: the backup exclusion and its gate cover three file names, and Room 3 on iOS very probably creates a fourth, the
`.lck` lock file, which nothing excludes and nothing gates. Two should-fix items on honesty and on how hard the gate bites.

## Blocking

**B1. The backup exclusion and its gate do not cover every file the database can create; Room 3's iOS `.lck` file is not in
the list.** `DatabaseFileProtection.kt:20` defines the set as `databasePath`, `-wal`, `-shm`; the holder
(`ForagerRepositories.kt` `protectDatabaseFiles`) and the gate (`ForagerRepositoriesTest.gate`, which loops over the same
`databaseFiles(path)`) use only that list, so the gate cannot see any other file by construction.
- **read:** `androidx.room3:room3-runtime-iossimulatorarm64:3.0.3` (the klib in the Gradle cache) contains
  `androidx/room3/concurrent/FileLock.native.kt` with `lockFilename = ".lck"` opened through `posix open` and locked with
  `fcntl`, and `ExclusiveLock(filename, useFileLock)` / `ExclusiveMutex` over it. So Room 3's native target has the lock-file
  mechanism the dispatch asked about for Android.
- **inferred (not run on iOS):** Room takes this lock around opening and migrating, so `forager.db.lck` appears beside the
  database on first open. I could not confirm from the klib's strings where `ExclusiveLock` is constructed with
  `useFileLock = true`. The report (section 8, whole) never mentions `.lck`; the `FILES` lines list only the three names, so
  the CI logs cannot say either way.
- Why it matters: the owner's rule (RECORD -289) is "a privacy feature to not include it in backups". An empty lock file
  holds no track data, but it is the app's file in Application Support, named for the database, and iCloud will back it up.
  The statement "the exclusion is applied to every file SQLite can create" is not what the code does.
- **Fix:** have the gate list the folder and require every entry whose name starts with `forager.db` (and any `-journal`) to
  be excluded and class-C-recorded; make the holder apply both to every such entry, not to a fixed list. Cheaper and
  stronger: put the database in its own subfolder (`Application Support/forager/forager.db`) and exclude the folder; Apple
  documents that the exclusion key on a directory covers its contents, so files created later are covered, which also removes
  the window below (S1). That changes the path the owner named in RECORD -288, so it is the planner's call.
- Control needed: a test that creates a stray `forager.db.lck` (or any `forager.db*` file) unexcluded and must be refused.

## Should-fix

**S1. "Applied whenever they are created" is "applied at open", and a window and one unprotected case remain (read, inferred).**
The attributes are set in Room's `onOpen` and once more after `open()`'s first use (`ForagerRepositories.kt`). CI shows the
re-application matters: `FILES ... holder after close: present [forager.db]` (app log, job 144927114747) means `-wal` and
`-shm` are deleted at close and recreated at the next open, and the reopened files read `excluded=true`, so the reopen path
works. Not covered: (a) the files exist unexcluded between creation and the `onOpen` call, and a process killed in that
window leaves the main file unexcluded until the next launch (small, but the folder approach in B1 removes it); (b) a
`-journal` file (SQLite creates one while converting a new file to WAL, and a hot one survives a crash) is not in
`databaseFiles`, and the KDoc says it "is not used in WAL mode", which is true only after the conversion; (c) nothing
re-applies while the process runs, so if SQLite ever recreated `-wal` or `-shm` with the database open (the report says
inferred, 8.6, that Room 3's pool never closes idle connections) the new file would be unexcluded. None was observed.

**S2. The holder's protection-class record is set by the holder itself, so control 1 proves the gate's bookkeeping, not the
holder's call.** `protectDatabaseFiles` does `setProtectionClassC(it); protectionSetOn += it`. Removing the first line and
keeping the second leaves the gate green. Control 1 (`controlTheGateRefusesFilesWhoseProtectionWasNotSet`) skips the call by
not adding to a fresh set, on a database built without the holder; it never runs the holder with a call removed. Likewise
control 2 plants an unexcluded database built without the holder (`writtenWithout`), not the holder with
`excludeFromBackup` deleted. The read-back for the exclusion is real (control 2 reads `excluded=false` from the file, log
lines in job 144927114747), and the gate would catch a holder that stopped excluding, but that mutation was never run. Move
the `+=` inside `setProtectionClassC`'s success path, or run the holder with each call patched out as a CI mutation.

**S3. `app.yml` says the protection class is read back; it is not.** The new step's comment (app.yml, the
"Recorded, not gating - the holder's FILES lines (H)" step) reads "what the holder's gate read back from the database file,
-wal and -shm (protection class and backup exclusion)". Only the exclusion is read back; the class is a record that a call
succeeded (and the URL value is constant on the simulator). Elsewhere the honesty is good and consistent: `DatabaseFileProtection.kt`
`setProtectionClassC` KDoc, `ForagerRepositories.protectionSetOn` KDoc, the test class KDoc, every `FILES` line
("constant on the simulator; not evidence"), and report 8.8 with the device list. Fix the workflow comment to match.
Related, read: the gate's name `no successful class-C call recorded` is accurate; the report's 8.8 sentence "the
protection-class gate having been the planner's design, not an owner ruling" is correct and should stay.

## Notes

**N1. Fixture pin refusals (read; CI 144916304952, 144916304455).** `fetchForagerFixture` refuses a commit different from
`forager.pin`'s before any fetch (control 1 plants `42bde72bae`, requires the REFUSED line and zero "at 42bde72" fetch lines),
then `fetch-shared.sh` refuses a wrong tree (the `tree=a12bf027...` line is enforced by the existing script, exercised by
its own controls, not re-planted for this pin), then the SHA-256 of `file=` is computed in `doLast` and compared with
`sha256=` (control 2 flips the last hex digit). Both controls print `OK` in the linux job. `outputs.upToDateWhen { false }`
means the hash is checked on every run, including with a cached folder. Gaps, minor: no control plants a wrong `tree=` or a
`file=` naming another file; `file=` is not checked for `..` (the hash still binds the content). `pinValue` requires exactly
one `commit=`/`file=`/`sha256=` line, good. The hash matches Forager's `AndroidMadeDatabaseTest.EMULATOR_SHA256`
(`f835ed4c...c463`, checked against 163efcecd).

**N2. The test reads through the shared repositories and compares Android's values (read).**
`AndroidMadeDatabase.kt` here has blob `d920b1c3...`, identical to Forager's `app/src/test/.../AndroidMadeDatabase.kt` at
163efcecd (I hashed both), and shared.yml compares it byte for byte at the pin with a planted-change control.
`assertReadsBack` repeats Forager's `AndroidMadeDatabaseTest.assertReadsBack` assertion for assertion (walk, open track,
`getFullRecord` with the millisecond point excluded by `TIMESTAMP_MILLIS_NON_ZERO_RULE`, waypoints, `endIfOpen` true then
false), using `RoomTrackRepository` and `RoomWaypointRepository` from the fetched `:shared`, not copies. Added here: the
header version assertion (3050006 = SQLite 3.50.6, the emulator's) and a written-here round trip. The fixture is copied
before opening. REPO lines on the simulator and the JVM are identical (`points=7 excluded=1 stored=8 kept=7`). The simulator's
bundled SQLite reads 3.50.1 against the file's 3.50.6 header; the read works across it. Limitation: the fixture is read by
`:shared`'s iOS tests, through the app's builder, but not through `ForagerRepositories.open`, so the holder never opens an
Android-made file.

**N3. The planted control is valid but stale (read).** Run 47284933321 (revert branch, 29ba54b) is red in shared-ios and
shared-linux for the predicted reason: `AndroidMadeDatabaseReadTest` fails on `walkAsRead` (line 72), and the linux log's
failure text shows `excluded=0`, `points=8`, the timestamp rule missing. It ran at the 28db252c5 layout, before the
merge-pin and the `jvmAndIos` move; it was not re-run on 163efcecd. The report says so (8.7).

**N4. Nothing gated was loosened (read).** Diffs of `app.yml` and `shared.yml` against `app` are additions only: a branch in
the trigger list, one class added to the `junit-ran` simulator gate, one to `SHARED_CLASSES`, new gating steps and
recorded-not-gating steps. `tools/` gains only `shared-fixture-pin-control.sh`; no existing tool changed; `test-map.tsv` is
untouched (the new class is unmapped by design, and shared 47296215372 passes its S6). `shared/build.gradle.kts` adds the
fixture task and a `jvmAndIos` source dir under `src/jvmTest`, which `checkOwnSources` accepts (the S3 control passes: "29
files, all under test source sets"). The re-pin moved `forager.pin`, `forager-schemas.pin` and the new pin to 163efcecd with
trees `eaed8b35`, `c16a3d47` (unchanged), `a12bf027`; the shared and schemas controls and the three mutation controls pass.
brouter 47296215384 and shared 47296215372 ran at 0d7fb4f, app 47299475609 at 3dcd97f; da9c381 changes only the report, so
all three are green on the code. One qualification: the three workflows are green on different commits (the app run did not
rerun at da9c381, nor shared/brouter at 3dcd97f). 3dcd97f touches only `app/src/**`, which those two do not list. Accepted.

**N5. The `java.io.File` stand-in can hide a failure (read).** `shared/src/iosTest/kotlin/java/io/File.kt` `length()` returns
0 when `attributesOfItemAtPath` returns null, so Forager's `check(!wal.exists() || wal.length() == 0L)` (the `-wal` empty
check) passes vacuously if the attributes call ever failed. `exists()` is real. Make `length()` throw when the attributes are
unreadable.

**N6. Holder lifecycle and threading (read).** Nothing in the app calls `ForagerRepositories` yet (grep: only its test and a
KDoc mention). It is not a singleton: two `open()` calls on one path build two Room instances over one file, so the caller
(the iOS app's container) must hold one. `protectionSetOn` is a plain `mutableSetOf` written from `onOpen` (Room's dispatcher)
and read after `open` returns; ordered by the suspension, so safe today, not by type. `catch (e: Throwable)` closes the
database and rethrows, which also covers cancellation; fine. `substringBeforeLast('/')` returns the whole string for a path
with no slash, so `setProtectionClassC(folder)` would be called on the file; only the default path is used. The holder calls
`setProtectionClassC` on `Application Support` itself (the system folder), not an app subfolder; harmless but broader than
the database. `theAppsDatabaseIsForagerDbInLibraryApplicationSupport` deletes files at the real default path; safe on a
simulator, would delete a user's database if the test were run on a device.

**N7. Merge with `app` (read).** `git merge-base origin/app origin/app-repositories` is be71542, `app`'s tip, so the merge is
a fast-forward; `git merge-tree` reports no conflicts. All ten commits are authored slayer8366.

**N8. What stays unproven, as the report says (read, agreed).** Data protection on a phone at all (the simulator reports no
protection key via `NSFileManager`, and the URL value reads class C whatever is set; probe lines in the app log), a locked
iPhone, a real iCloud or device backup, and whether a folder's class is inherited by files created later. These are on the
report's device list (8.8); B1's `.lck` question belongs on it until a gate settles it.

## Run summary

| Check | Result |
|---|---|
| app 47299475609 (3dcd97f): `ForagerRepositoriesTest` 5 of 5 on the simulator, "all 3 classes ran" | green, read |
| shared 47296215372 (0d7fb4f): fixture hash OK, both fixture controls refused, byte-for-byte OK, REPO lines equal on JVM and simulator | green, read |
| brouter 47296215384 (0d7fb4f) | success per `gh run view` |
| planted 47284933321: 2 of 2 read tests fail on JVM and simulator for the dropped timestamp rule | red as predicted, stale layout |
| exclusion read-back, control 2 | `excluded=false` on all three files, read |
| protection class gate | a call-succeeded record only, stated as such in code and tests; workflow comment overstates (S3) |
| `.lck` and other `forager.db*` files | not listed, not gated, not mentioned (B1) |
