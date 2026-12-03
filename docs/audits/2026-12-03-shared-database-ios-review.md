# Review: `app-shared-db` (app 76ca334 to 66db1ce): the shared database on iOS

Independent review, from git, the code, and CI logs by `gh api`, not from the builder's report. Base for the diff is `origin/app`
b2e4717 (already an ancestor of 66db1ce, so the merge into `app` is a fast-forward and a trial merge-tree shows no conflict).
Marks: (read) code or log line, (run) I ran it here, (inferred).

## Verdict

No blocking finding. The branch can merge into `app`. Two should-fix items (one test gap that matters for release, one gate
without a control) and several notes.

## Blocking

None found.

## Should-fix

**S1. The tests run a driver the app does not link; the driver the app would use has no test.**
- (read) `shared/build.gradle.kts` puts `sqlite-bundled` in `commonTest` only; `ForagerDatabaseTest.kt:builder` and both
  `DatabasePlatform.*.kt` call `BundledSQLiteDriver()`. The fetched code names no driver (`git grep setDriver` at Forager 57e6ae5a8
  finds only `app/src/main/.../ForagerDatabaseBuilders.kt`, which uses `AndroidSQLiteDriver`, and it is Android-only code).
- (read) app.yml's new step, job 144331259225: 349 undefined `_sqlite3_` symbols in the framework. These come from Room's
  `sqlite-framework` (`NativeSQLiteDriver`), so the only driver that can run in the shipped app is the one on the system
  `libsqlite3` through `-lsqlite3` (project.yml diff). The bundled driver is not in the app.
- So every green DB result (the four `DB iosSimulatorArm64` lines, 144331259610) is on the bundled SQLite, a different build and
  version from iOS's system SQLite, and the system one varies with the iOS version. Nothing runs Room on `NativeSQLiteDriver`
  or with `-lsqlite3` at runtime. app-bundle green (144331260920) shows the app links and launches, and nothing opens a database
  there (the report's 5.6 says this).
- Is it a release gap? Yes. Before the app calls the database, one test (or a second run of the same three) on
  `NativeSQLiteDriver` on the simulator is needed: it is the iOS analogue of Android's `AndroidSQLiteDriver` (platform SQLite). Also
  no revert control shows `-lsqlite3` is needed: the 349 symbols suggest it, but the link was never tried without it. Not
  blocking for this merge, since the dispatch only asked for the framework to carry Room and for the bundled-driver tests.
- If the bundled driver is chosen later, `-lsqlite3` would sit beside a klib that carries its own `sqlite3_*`. I have not checked
  how the linker resolves that (inferred risk of two copies).

**S2. The second pin file's consistency check has no control in CI, and it only runs when tests are built.**
- (read) `shared/build.gradle.kts`, `fetchForagerSchemas.doFirst`: reads the single `commit=` line from each pin file and throws
  `REFUSED` if they differ. By reading, it refuses a mismatch: `singleOrNull` throws on a missing or duplicated line, and
  `outputs.upToDateWhen { false }` stops it being skipped. The `tree=` of the schemas is separately checked by the shared fetch
  script (same code path as `forager.pin`).
- (run) I could not run Gradle here (no JDK), so I did not execute it. I could not find any workflow step that plants a
  mismatch (grep of shared.yml for `REFUSED`/`schemas` gives only the generic fetch-log line at 132 and 250 and the 24.json
  step). Every other pin and fetch refusal has a control in `tools/fetch-shared-controls.sh`; this one has none, so
  a later edit that breaks it would stay green. Add one control: copy the pins, change the schemas pin's commit, run
  `:shared:fetchForagerSchemas`, require exit 1 with the `REFUSED:` line.
- The task is on the graph only through `generateSchemaPaths` into the test compile. A build of `:shared` main or of `:app` does not
  run it, so a pin-only mismatch is caught by the `shared` workflow, not by `app`. Acceptable, since only tests read the schemas.

## Gates: loosened or not

- **reach gate (S1/SF2/SF-3)**: `tools/shared-reach.py` is unchanged (diff of the branch against `app` touches only the
  controls script). (run) On the real tree: exit 0, "brouter.yml push paths-ignore entries under shared/ or globs that may match it: none".
  (run) I rebuilt the control by hand: copied the real `.github` and build files, put back one ignore line (`shared/src/**`) after
  brouter.yml's `app.yml` line: the gate exits 1 with four `FAIL: app/build.gradle.kts:19/:31 names :shared while brouter.yml
  ignores ['shared/src/**']`. So the invariant (an ignored `shared/` path with a build file naming `:shared` is refused) still
  bites, and re-adding any of the removed lines to the real brouter.yml now fails the build.
- **the removed lines widen**: brouter.yml's `paths-ignore` lost `shared/src/**`, `shared/forager.pin`, `shared/test-map.tsv`
  (diff), nothing was added to it. A pin move now runs brouter. brouter ran on all three C/merge runs (47128462597,
  47142941161) and passed. Widening, not narrowing. The `shared.yml` ignore line stays; a change to shared.yml alone does not
  run the engine, as before.
- **controls**: `put_back_ignores` uses `plant`, which fails unless the anchor occurs exactly once (script, `plant`), so it
  cannot silently no-op. S1 (b) is tighter (`expect_at` demands the FAIL line name `brouter/build.gradle.kts`; before, any refusal
  counted, which now `app/build.gradle.kts` would satisfy). S1 (c) refuses `app/build.gradle.kts` on the real scripts.
  SF2 V1-V7 and SF-3 call `put_back_ignores` before planting and still require their planted file in the FAIL line
  (`sf2` uses `expect_at`). I judge each control still bites. Weak point: the SF-3 controls (`sf3`) pass with `expect_at` or a
  `want` string; since `app/build.gradle.kts` now always names `:shared`, a refusal on that file alone would satisfy a looser
  `want`. I did not trace each of R/Q/I/G; the CI run shows the 20 `OK: the control` lines (report 5.4). Not checked line by line: note.
- **no workflow condition weakened**: the only changed `if:`/trigger lines are additions (branch list entry `app-shared-db`,
  new steps with `!cancelled()`). The cache steps are not in the branch's diff against `app` (grep of the diff for "cache" finds
  only the report's text), so the save-only-on-green-app-push conditions are untouched.
- **new framework gate** (app.yml 233-254) can fail: at T it failed on the header and `ForagerDatabase_Impl: 0`
  (report 5.1, job 144318725405). The `androidx.room3` count (3,941 at T) cannot fail by itself, which the report concedes;
  the `\b` after `ForagerAppForagerDatabase` does not match the `...Constructor` interface, so the two header greps are
  independent. Fine.
- **new 24.json gate** (shared.yml 136-150, 261-275): it fails if a file is missing or `cmp` differs, and in T it failed for the
  missing export (report 5.1). No run ever fed it a differing file: the planted control leaves the entities unchanged, so the
  export stays equal by design. By reading, `cmp "$want" "$got"` exits non-zero on a difference. Note, not a defect.

## Tests: fetched classes, Android's schema

- (read) `git ls-files shared/src`: ten files, nine are tests; no copy of `ForagerDatabase` or any entity exists in this
  repository. `checkOwnSources` allows only `*Test` source sets. So the classes are Forager's at the pin.
- (read) The schemas come from `forager-schemas.pin` at Forager 57e6ae5a8; (run, Forager clone) `git rev-parse
  57e6ae5a8:app/schemas/com.zynergylabs.forager.app.data.local.ForagerDatabase` prints c16a3d47..., the pinned tree, and
  `57e6ae5a8:shared` prints a562112f..., the pinned shared tree. The commit is on Forager `origin/pre-main`
  (`git branch -r --contains`), so the pin no longer points at an unmerged commit.
- Real validation: `runMigrationsAndValidate(24, ALL_MIGRATIONS)` checks tables, columns, indexes and keys against 24.json;
  test 1 compares Room's generated identity hash with Android's constant; the CI step compares all three KSP exports
  byte for byte with Android's 24.json (43,099 bytes, job 144331260050). The planted control (709605e, jobs
  144323701474 and 144368643475) failed exactly the two migration tests with `Migration didn't properly handle:
  planned_trip_route_stops` and passed the fresh test, on the simulator and the JVM. Strong.
- Limits: only 4.json to 24.json endpoints are validated, not intermediate versions; the hash constants in
  `ForagerDatabaseTest.kt` are hand-copied (they would fail loudly if the pin moved and the hashes changed). No DAO query runs
  (report 5.6). The test that opens through Room (test 3) validates with the generated code's expectations only, not 24.json;
  test 2 does the 24.json check.

## Framework, -lsqlite3, merge-ability

- `export(project(":shared"))` and `api(project(":shared"))`: the framework grew from 319,169,688 to 324,721,488 bytes
  (+1.7 %) and the header from 8,584 to 384,027 bytes (report 5.2, job 144331259225). Measured, not reviewed.
- `iosArm64`: KSP and klib only; nothing links or runs for a device. Not a merge issue, state it in the record.
- Conflicts with `app`: none. (run) `git merge-base --is-ancestor origin/app HEAD` true; `git merge-tree --write-tree origin/app HEAD`
  returns a tree id with no conflict lines.
- CI at the head: shared 47142940904, app 47142941146 (success on attempt 2 after a job cancelled before running, outside the
  code), brouter 47142941161 all success; all three C runs success. T red for the predicted reason (47122694504).

## Notes

**N1. The "caches restored from app's entries" claim is not supported.** The merge commit 4a26e2b says the post-merge runs restored
from `app`'s entries. (run) `gh api .../actions/caches` shows the `aed98e3d...` deps keys for shared-linux, app-framework and the
others on `refs/heads/app-shared-db`, created 14:27 to 15:51, before the merge; they were saved by the branch under the old
save-everywhere rule. Only the `3191a797...` shared-ios key restored from `app`. So the post-merge runs prove restore and "no
`Cache saved` line" on them (the new rule held on the branch), not that app's entries serve this branch. Expect a cold first run
on `app` after the merge for the new Gradle hash keys (build files changed), saved by that green push.

**N2. Stale text in the gate.** `tools/shared-reach.py` docstring item 2 still says brouter.yml "ignores shared/src/**, shared/forager.pin
and shared/test-map.tsv", and its OK line says "brouter.yml ignores parts of shared/" (run output above) while there are none now.
Harmless; fix when next touched.

**N3. Branch list.** `app-shared-db` is added to app.yml's push branches (diff). `app` is already in the list, so nothing is lost
by merging; the entry is dead after the branch is deleted.

**N4. The 21 `w:` lines** (migrations' parameter `db` against Room's `connection`) were inferred harmless and not read in CI by
the builder; the gates passed.

**N5. T's predictions** were wrong in two places and the report says so (Room symbols present at T; S7 controls cannot plant on
a failed compile log): honest.

## What I did not check

Gradle itself (no JDK here): the `REFUSED` throw, KSP wiring and the fetch were judged from code and CI logs, not executed. I did
not read every line of the 144331259610 log. Nothing on a device.
