# Review 2026-12-01: the first shared piece on iOS (branch `app-shared-1`)

Independent review under `docs/dispatches/2026-12-01-shared-first-piece-ios-review.md` (branch `ccr-8ee6e614-32enzt`).
The reviewer is a fresh session that did not write the code. Every iOS result below is "simulator-checked".

Heads confirmed before any work, by `git fetch origin <branch>` and `git rev-parse`: `app-shared-1` 4da0f2f,
`app-a2-2` 2497a2f, `app-shared-1-revert` 566d2d2. They match the dispatch.

## 0. Mechanism prediction (committed and pushed before any CI log or artifact was downloaded)

Written after reading only the tree at 4da0f2f (the workflows, `shared/build.gradle.kts`, the three scripts under
`tools/`, `tools/shared-tests.py`, the test copy and the map), the two dispatches and RECORD -234 and -235. No CI
log, job list or artifact had been read, and the coder's report had not been read beyond its file name. Each item is
a prediction of what the later sections will find, to be scored at the end.

P1. **Diff.** The diff against `app-a2-2` holds only what the dispatch allows. `app.yml` changes in its branch list
only. `brouter.yml` changes in `paths-ignore` only, and every gate step is still there. The new ignore lines are safe
today, because the engine's tasks read none of the four ignored paths, with one thing to state: the engine's Gradle
build does configure `:shared` (it is in `settings.gradle.kts`), so the claim rests on configuration reading no file
under `shared/src`, the pin or the map.

P2. **Fetch script.** The tree id is recomputed from files on disk (a throwaway index and `git add -A -f`), not read
from the object store. I expect it to refuse a short id, a branch name and an uppercase id (the forty lowercase hex
test, `tools/fetch-shared.sh:41`). I expect three weaknesses when I try it:
 (a) anything on disk under a folder named `.git` inside the fetched folder is invisible to `git add`, so it would
     not change the tree id; I predict Gradle also skips it by its default excludes, so it is not compiled, but this
     needs trying;
 (b) inside `$(disk_tree ...)` bash clears `set -e`, so a failing `git add` does not stop the function; I predict
     this still fails closed (the tree printed is not the pinned one);
 (c) a file added after the check and before the compile is not seen (nothing rechecks after the fetch task), and a
     source file committed in this repository under `shared/src/commonMain/kotlin` would be compiled beside the
     fetched ones without being part of the checked tree.
I predict no credential is sent (the fetch runs in a new repository of its own, so the checkout's local
configuration does not apply) and that the only writes outside `<dest>`'s parent are short-lived `mktemp` folders.
Some failures (a failing checkout, for one) will exit non-zero with git's message but with no `FAILED` or `REFUSED`
line, against the script's header.

P3. **Controls.** Each of the three controls fails at the line it names. Control 3 is named "failed fetch" but its
fetch does not fail; it is refused on the tree, the same refusal as control 1. Refusals no control exercises: the
commit mismatch (`fetch-shared.sh:94`), the stamp mismatch with a matching tree (`:80`, the very case the coder says
a local test found), the staged and final tree checks (`:102`, `:107`), the pin format failures and a real network
failure (`:91`).

P4. **Fetch on every build.** The CI logs will show `> Task :shared:fetchForagerShared` with no outcome suffix
before the first compile task in every job, because the source folder is declared `builtBy` the task and the task is
never up to date. Nothing fetched is committed on either branch.

P5. **Tests.** The copy drops and loosens nothing: same nine assertions in three tests, with two names losing a
comma. `shared/test-map.tsv` is checked in CI only by `tools/shared-tests.py`, only in the macOS job, and only
against the two result folders, never against Forager's Android file. The comparison line can print OK when a mapped
test is skipped on both sides, or fails on both sides, since it compares outcomes for equality; it cannot print OK
when a mapped test is missing on one side. A whole test class added here with no row in the map is not seen by it.

P6. **Compile gate.** On Linux a compile error in the test sources would be seen twice over (the Gradle step itself
exits non-zero under `pipefail`, and the `^e: ` count runs over the whole log), though the gate does not require the
test compile task's header there. An error whose line does not begin `e: ` (a linker error, an `error:` line) is not
seen by the pattern on either job; only Gradle's exit status catches it.

P7. **Revert.** One test fails on the JVM and on the simulator, the thresholds test, with expected 0.3 and actual
0.25, on a build whose compile tasks all ran. The other two tests pass because they are written relative to the
constants. The real branch's pin is unchanged.

P8. **Baseline against change.** The engine's four jobs give identical case lists and counts (262 in 116; 3; 61 and
7 in 32; 3, 1 and 1). The new Kotlin plugin task is one the multiplatform plugin registers at the root when a second
multiplatform project joins the build; I do not know its name yet.

P9. **Merging.** If Forager's branch is merged with a merge commit, nothing breaks. If it is squashed or rebased and
the branch deleted, the pinned commit becomes unreachable and the fetch fails loudly some time later, breaking
`shared.yml` only (the app and the engine do not depend on `:shared`).

P10. **The coder's report.** At least one claim will be stronger than its evidence, most likely about credentials or
about "every failure" printing a named line.

## How to read the evidence below

- **Read** means read in the tree at 4da0f2f or in a CI log fetched with `gh api repos/slayer8366/Forager-iOS/actions/jobs/<id>/logs`.
  Log line numbers are line numbers of that file as served (one line per log line), the same numbering RECORD -235 uses.
- **Ran** means run by the reviewer on a Linux container (git 2.43.0, the repository's own Gradle wrapper, Gradle
  9.0.0), in scratch copies outside the clone: the two fetch scripts and the pin copied to a scratch folder, and the
  tree at 4da0f2f exported with `git archive` to another scratch folder for Gradle. Nothing was run on macOS or a
  simulator by the reviewer; every iOS result is from the coder's CI runs and is simulator-checked.
- Runs and jobs, read from `gh api .../actions/runs/<id>` and `.../jobs`; all attempt 1, all `push` events:
  B (b5f326d): app 46558869549, brouter 46558869546, eight jobs, all success. C (b875956): app 46559472182, brouter
  46559471547, shared 46559471643, ten jobs, all success. Revert (566d2d2): shared 46559485114, two jobs, both
  failure. The reviewer's own pushes to `app-shared-1` change one file under `docs/` and started no run (the run
  list's newest entry stayed 46559485114 after the first push).

## 1. The diff against `app-a2-2`

**What changed** (`git diff --name-status origin/app-a2-2 4da0f2f`): two workflows modified, `settings.gradle.kts`
modified, and ten files added: `shared.yml`, the coder's report, `shared/build.gradle.kts`, `shared/forager.pin`,
the test copy, `shared/test-map.tsv`, and four files under `tools/`. Twelve files outside `docs/`, 576 lines added
and one removed. No file under `app/`, `brouter/`, `iosApp/` or `gradle/` changed, so no version moved and the
catalog is untouched. `kotlin("test")` in `shared/build.gradle.kts` (the `commonTest.dependencies` block) carries
no version of its own; the engine already declares the same dependency (`brouter/build.gradle.kts:127`).

**Is it what the dispatch allows and nothing more?** Yes, with the four calls beyond it that RECORD -235 already
lists (the `paths-ignore` lines, `shared.yml` with no branch list, the controls in both jobs, two reads of Forager).
I found no fifth.

**The existing gates.** `app.yml` changes in three lines, all inside `on.push.branches` (a comment, and
`app-shared-1` added to the list). `brouter.yml` gains eight lines, all inside `on.push.paths-ignore` (four
comment lines and four paths). No line under `jobs:` changed in either file, so every gate step is present, fatal
and in the same order by construction. This check could have failed: any edit to a step would have shown in the diff.

**Can a change the engine's build reads now skip the engine's CI?** Not today. The four new ignored paths are
`shared/src/**`, `shared/forager.pin`, `shared/test-map.tsv` and `.github/workflows/shared.yml`. The engine's
Gradle build does configure `:shared` (`settings.gradle.kts`, the `include(":shared")` line), but configuring it
reads none of them: the pin and the script are only declared as inputs of `fetchForagerShared`
(`shared/build.gradle.kts`, the `inputs.file` lines), and that task is in the graph only of `:shared`'s own
tasks. Nothing outside `shared/` names the project: `grep` for `":shared"` and `projects.shared` over every
`*.kts` finds only the `include` line. `shared/build.gradle.kts` itself is not ignored, which is right.

Two things for the owner to know, neither a defect today:

- **S1 (should-fix, before the app or the engine depends on `:shared`).** The ignore lines are safe only while
  nothing the engine builds depends on `:shared`. The same holds for `app.yml`, whose `paths` list has no
  `shared/**` entry: the day `:app` depends on `:shared`, moving the pin changes the code the app compiles and
  runs neither `app.yml` (no matching path) nor `brouter.yml` (ignored). That change must add `shared/**` to
  `app.yml` and revisit these four lines.
- **N1 (note).** `shared.yml` does not run on a change to `app/build.gradle.kts` or `brouter/build.gradle.kts`,
  though both are scripts of the same Gradle build, the reasoning RECORD -210 applied to `brouter.yml`. A
  configuration failure there is still caught by `brouter.yml`.

## 2. The fetch script (`tools/fetch-shared.sh`)

**Is the tree id recomputed from the files Gradle will compile, or from the object store?** Both, and the disk
one is real. `disk_tree` (`fetch-shared.sh:56-63`) builds a throwaway repository and index and runs `git add -A -f`
with the folder as work tree, then `write-tree`. It is called on a folder already present (`:71`), on the staged
files (`:101`) and on the moved files (`:104`). The object-store reading is a separate, earlier check (`:95-96`).
Ran: with line 61 replaced so that `disk_tree` prints the pinned tree without reading the disk, controls 2 and 3
turn red; so the controls do depend on the disk reading.

**What I ran**, each in a scratch folder, with the real pin unless stated. Each refusal below could have failed to
appear, and the last column is what would have shown it.

| Case | Result |
|---|---|
| fresh fetch | OK, two files, stamp written beside the folder |
| run again | "present, not fetched again" |
| a file added inside the folder | REFUSED on the tree, removed, fetched again, two files |
| a pinned file edited | REFUSED on the tree, fetched again |
| the executable bit set on a pinned file | REFUSED on the tree, fetched again |
| a `.gitignore` added inside the folder | REFUSED on the tree, fetched again (the `-f` flag) |
| the stamp deleted | REFUSED "fetched for 'none'", fetched again |
| **same tree, different commit**: pin moved to Forager efbe5bf (the current head of `shared-soil-moisture`, whose `shared/` is the same tree) over a folder fetched for fafdc9d | REFUSED "its files are the pinned tree, but it was fetched for ...", fetched again, stamp names efbe5bf |
| commit given as a short id, as a branch name, in upper case, with a trailing space | FAILED "is not 40 lowercase hex characters", no folder, each of the four |
| two `commit=` lines | FAILED "more than one" |
| a forty-character id GitHub does not have, over a present folder | the folder REFUSED and removed, then FAILED "git could not fetch commit", no folder left |
| a nested git repository inside the folder | `git add` fails, the tree printed is git's empty tree, REFUSED, fetched again |
| an empty folder added inside | **accepted** ("present, not fetched again") |
| a file under a folder named `.git` inside the fetched sources | **accepted**; the line even says "3 files" while the pinned tree has two |
| `<dest>` given as a relative path | exit 128 with git's `fatal: Invalid path`, no FAILED or REFUSED line, no folder |

Findings from these:

- **S2 (should-fix).** Git never adds a path with a `.git` component, so anything under a folder named `.git`
  inside `<dest>` is outside the tree id and is accepted. I then checked whether it is compiled (ran, Gradle,
  `:shared:compileKotlinJvm`): a broken `.kt` file placed under `.../commonMain/kotlin/.git/` left the compile task
  UP-TO-DATE and the build green, and a valid one produced no class. The positive control: the same broken file in
  a folder Gradle does read failed the compile with five `e:` lines. So today Gradle's default excludes close the
  hole, and the script's claim that `<dest>` "ends up holding exactly that folder's files" (`:9`) is not true but
  is harmless. It is a property of Gradle, not of the script, and the script prints a count (three) that
  contradicts its own pinned tree (two) without failing. A cheap fix is to refuse when the file count on disk
  differs from the count of blobs in the pinned tree, or when any path under `<dest>` has a `.git` component.
  JVM compile only; I did not try the native compile tasks for this case.
- **S3 (should-fix).** The module compiles more than the checked folder. `shared/build.gradle.kts` adds the
  fetched folder with `kotlin.srcDir(...)`, which adds to, and does not replace, the source set's default folder
  `shared/src/commonMain/kotlin` in this repository. Ran: a valid `.kt` file placed there was compiled into
  `shared/build/classes/kotlin/jvm/main/` beside the fetched code, with the fetch line printing OK. Such a file
  would be committed and so visible in review, but nothing fails, and `brouter.yml` now ignores `shared/src/**`.
  If the intent is that `:shared`'s main code is Forager's and nothing else (RECORD -234: "its own Gradle module
  over the fetched sources"), a gate that `shared/src/commonMain` does not exist here, or `setSrcDirs`, would
  say so.
- **N2 (note).** A file added after the fetch task's check and before the compile is not seen; nothing rechecks.
  Within one CI build nothing else writes there. Ran: with `-x :shared:fetchForagerShared` an edited fetched file
  compiled with no check, and the next normal build refused the folder and fetched again.
- **N3 (note).** The header says "Every failure exits non-zero with a REFUSED or FAILED line" (`:17`). Not every
  one: a relative `<dest>` dies in `git checkout` at `:100` with git's own message (the `--work-tree` is resolved
  after `-C` changes folder). It fails closed. Gradle passes an absolute path (`shared/build.gradle.kts`, the
  `commandLine` block) and CI's controls pass `$RUNNER_TEMP`, so CI never meets it. The usage line does not say
  the path must be absolute.
- **N4 (note).** Inside `$(disk_tree ...)` bash clears `set -e`, so a failing `git add` does not stop the
  function. In the one case I could produce (a nested repository) the result is git's empty tree, which cannot
  equal a real pin, so it fails closed. I could not produce an unreadable file (the container runs as root).
- **N5 (note).** `path=.` is refused only by accident (the tree comparison at `:96`), not by the path test at `:43`.

**Does the script send a credential?** Ran, with `GIT_TRACE_CURL`: (a) inside an outer repository whose local
configuration carries an `http.https://github.com/.extraheader`, the script's six requests carried no such header
(count 0); (b) with the same header in the global configuration (HOME pointed at a scratch folder), all six
requests carried it. So check (a) could have failed, and the script does not protect against a header or
credential in the user's global or system git configuration: `g()` (`:46-49`) clears `credential.helper` only.
On the runners: the checkout step keeps its token in a file included from the workspace repository's local
configuration (job 142342914534, lines 432 to 450, the `includeIf.gitdir` entries and the credentials file under
`_temp`), and the script fetches from a new repository of its own (`:89-90`), which case (a) models. **Inferred,
not observed:** that nothing reached GitHub from the runners. No log line shows the request headers. The coder's
report says the same and RECORD -235 lists it as unverified; I agree with that wording.

**Does it write outside its own folder?** Yes, briefly: `disk_tree` uses `mktemp -d` with no folder argument
(`:58`), so each tree reading makes and removes a folder under the system temp folder. Ran: no `tmp.*` folder of
mine was left after about forty runs. Everything else is under `<dest>`'s parent: the work folder
`.fetch-shared.XXXXXX` (`:88`, removed by the `trap`), `<dest>` and `<dest>.fetched-pin`.

## 3. The controls (`tools/fetch-shared-controls.sh`)

**Does each fail for the reason it names?** Read in job 142342914534 (macOS, lines 201 to 213) and job
142342914163 (Linux, lines 175 to 187), and ran here with the same three OK lines.

- Control 1, "wrong hash": the refusal printed is the object-store check, `fetch-shared.sh:96` ("shared/ at ... is
  tree fa9f807..., pinned e3bb1fb..."). That is the reason it names.
- Control 2, "stale folder, new pin": the refusal is the disk tree of the old folder (`:78`), then a fetch of the
  other pin and a third call that must say "present, not fetched again". That is the reason it names.
- Control 3, "stale folder, failed fetch": the name is loose. The fetch does not fail; the commit is fetched and
  then refused on its tree, the same refusal as control 1 (line 212 of the macOS log is the same text as line
  202). What it does show is the thing that matters: the old folder is removed before the new pin is tried, and
  nothing is left. A fetch that fails on the network (`:91`) is exercised by no control; I ran that case by hand
  (the table above) and the old folder was removed first.

**Can the controls fail?** Ran: eight one-line mutations of a scratch copy of the fetch script, the controls run
against each. Sample: these eight, chosen by me, not exhaustive.

| Mutation of `fetch-shared.sh` | Controls |
|---|---|
| line 82 made a no-op (the stale folder is not removed) | 2 and 3 FAIL |
| line 73 accepts any folder present | 2 and 3 FAIL |
| `disk_tree` prints the pinned tree without reading the disk | 2 and 3 FAIL |
| lines 96 and 102 removed and the final check at 105 switched off | 1 and 3 FAIL |
| line 96 removed (object-store tree check) | all three OK (line 102 refuses instead) |
| lines 96 and 102 removed | all three OK (line 105 refuses instead) |
| **line 94 removed (the fetched commit is the pinned commit)** | all three OK |
| **the stamp test removed from line 73** | all three OK |

- **S4 (should-fix).** Two refusals have no control: the commit check (`:94`) and the stamp check (`:73`, `:80`).
  The stamp check is the fix for the defect the coder's own local test found (a folder kept for a different
  commit when the tree matched), and CI would stay green if it were removed. A fourth control is cheap and needs
  no new commit in Forager: a pin naming Forager efbe5bf with the real tree, over a folder fetched for the real
  pin, must print the "fetched for" refusal. I ran exactly that by hand and it does. Until a control exists, the
  claim "a stale folder is not accepted for a new pin" is CI-shown only for a pin whose tree differs.
- Other refusals no control exercises: the pin format failures (`:28` to `:43`), a destination that is not a
  folder (`:70`), a network failure (`:91`), and the staged and final tree checks on their own (`:102`, `:107`).
  I ran the format and network cases by hand; the last two I reached only by removing the checks before them.
