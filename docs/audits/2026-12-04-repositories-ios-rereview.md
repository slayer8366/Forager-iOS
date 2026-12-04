# Re-review of repositories-ios, the privacy fix (6aeaf4e to cc751af)

Reviewer: independent session, from git, the code and CI logs (`gh api`), not the builder's report. Scope: B1, S2, S3, N5 of
`2026-12-04-repositories-ios-review.md`; the owner's choice RECORD -295 ("Excluded subfolder (Recommended)"); commits e144aa1
(T), 18b444e (C), cb5c4ea and cc751af (report 8.9). Records -295 and -298 read from `origin/records-after-236`.

## Verdict

Nothing blocking a fast-forward merge into `app`. B1 is closed as far as a simulator can show; one thing the simulator cannot
show is stated below as a note, not hidden. Two should-fix items, neither a merge blocker.

## B1: closed

- Folder before first open: `ForagerRepositories.kt:68-70` creates `Database/`, sets class C (`:69`) and the backup exclusion
  (`:70`) on it, and only then builds Room (`:71`). SQLite and Room create nothing before that. The only database path is
  `defaultDatabasePath()` (`:59`); nothing else in the repo opens a database (grep for `forager.db`, `DATABASE_NAME`).
- Every file in the folder, not a name list: `DatabaseFileProtection.kt:24-28` lists the folder; `protectDatabaseFiles`
  (`:86-91`) sets both on each entry, in `onOpen` (`ForagerRepositories.kt:74-76`) and after the first use (`:83`).
  A `.lck`, `-journal` or stray file is covered by the folder's key from creation even if it appears after the last pass.
- The gate lists the folder (`ForagerRepositoriesTest.kt:218-242`) and requires the folder excluded (read back through a new
  NSURL), the folder's class-C call recorded, `forager.db` present, and for each file an exclusion (own or via the folder).
- Run evidence, app run 47395036711, job 145309903782 (all 8 tests of the class, 0 failures, log line 1655): the folder
  `Database` `excluded=true protection-set=true`, holds `forager.db, -shm, -wal, forager.db.lck` (lines 1679-1683); the `.lck`
  is `own=true via-folder=true`. The default path is `.../Library/Application Support/Database/forager.db` (line 1678).
- The controls bite for the right reason. The T run on e144aa1 (run 47394876837, job 145303011543, log line 1675) is red:
  `tests="8" failures="6"`, the first failure message "folder excluded from backup is false, not true"; the old code at
  `Application Support/forager.db` (line 1732). Each control then asserts the exact problem list, not "any failure":
  protection call patched out gives the folder line plus one "no successful class-C call" line per file
  (`ForagerRepositoriesTest.kt:117-133`); folder exclusion skipped plus a planted stray gives exactly the folder and the
  stray (`:139-157`; run lines 1700-1705, the stray `own=false via-folder=false`); both skipped gives the folder and every file
  (`:160-176`; lines 1706-1710). Each runs the holder (`ForagerRepositories.open(path, DatabaseFileCalls(...))`), not a copy
  of its logic. The positive stray control (folder excluded, stray unkeyed, accepted through the folder, `:89-100`; line 1689)
  and the per-file-exclusion-patched-out case (`:103-114`; lines 1691-1694) show the folder alone carries the files.

## S2: closed

`setProtectionClassC` adds to the record only after `setAttributes` returned true (`DatabaseFileProtection.kt:46-52`), and
throws otherwise. The caller cannot write it. `DatabaseFileCalls` (`:76-80`) lets the tests replace a call, and the control
with `protect = { _, _ -> }` is refused on the record alone (run line 1695-1699, `protection-set=false` everywhere). A test
double could still write the set, but only test code can; production passes the real setter.

## S3: closed

The `app.yml` comment (`.github/workflows/app.yml:321-324`) now says the class is only a record that the call succeeded and
the URL value is constant on the simulator. The only workflow change since 6aeaf4e is that comment (diff of `.github`: 4
lines added, 2 removed, all `#` lines).

## N5: closed

`shared/src/iosTest/kotlin/java/io/File.kt:16-20`: `length()` now throws when Foundation returns no attributes or no size,
so a failed read cannot pass a "-wal is empty" check as 0.

## Does moving the path break anything

No. The old path was `Library/Application Support/forager.db` (T run line 1732). No build has shipped (RECORD -288 to -298:
branch work only; nothing in the repo opens the database outside `ForagerRepositories`), so no device holds a database at the
old path and no migration is needed. If a development build had put one there it would be orphaned and unexcluded in the
Application Support root; it is not read by anything now. If an earlier build is ever shipped before this merges, a one-time
move would be required: say so before that happens.

## No gate loosened

Compared 6aeaf4e..HEAD: the workflow diff is the comment only; the test file's gate is stricter (folder plus every listed
file, exact-list controls); the `File.length()` stand-in got stricter; no test removed (8 tests, the earlier file-name
controls were replaced by folder controls of the same kind). The simulator cannot read the protection class back, and the
gate says so instead of claiming it.

## Findings

Blocking: none.

Should-fix

- SF1. `filesInDatabaseFolder` (`DatabaseFileProtection.kt:26`) turns a failed `contentsOfDirectoryAtPath` (null) into an
  empty list, silently. In production the folder is already protected and excluded (`ForagerRepositories.kt:69-70`) so the
  files stay covered, but the per-file pass then does nothing without a word, the "never a silent fallback" the rest of the
  file promises. The test's `entries` (`ForagerRepositoriesTest.kt:211`) does the same, though there the missing `forager.db`
  still fails the gate. Make the production one throw on null.
- SF2. Brouter at e144aa1 (run 47394876836, attempt 3): `jvm`, `jvm-production`, `ios-smoke` success, `ios-memory` still
  queued (no runner) at review time; no brouter run exists for 18b444e or later. report 8.9 and RECORD -298 say the planner
  reran it. Nothing in the diff touches what ios-memory measures (the database path changes, but the memory test is
  independent of it as far as I can read), so this is not a code finding, but do not merge on a brouter that never finished.
  Get ios-memory to a result on the tip, or the owner accepts the gap in writing.

Notes

- N1. Not shown by the simulator, and said so in -298: that a real backup leaves out a file with no key of its own because its
  folder is excluded, and that new files take the folder's class. Both rest on Apple's documentation. The gate's "via-folder"
  acceptance is that assumption; the per-file exclusion (`protectDatabaseFiles`) is the belt on every file that exists at an
  open, so only a file created after the last open and never opened again relies on it. Worth one device check
  (back up and restore, or inspect with a backup tool) when a phone is available, not before merge.
- N2. The CI tip: cc751af and cb5c4ea are docs-only; the code at 18b444e has app 47395036711 success (attempt 2; the first
  attempt of that run is the retried one, not inspected) and no shared or brouter run of its own. Both are path-filtered or
  unrun; I read only the app run.
- N3. `protect` is recorded for the folder separately from the files, and the gate accepts a file's record or the folder's.
  So the control with only `protect` patched out proves both record paths are needed, but no control patches only the
  folder's protect while the files' stay; a mismatch there would be accepted via the files. Low value.

## Merge

Nothing here blocks the fast-forward into `app` (`app-repositories` is at cc751af, branched from `app` history per the
earlier review's trial). Fix SF1 or accept it, and settle SF2 first.
