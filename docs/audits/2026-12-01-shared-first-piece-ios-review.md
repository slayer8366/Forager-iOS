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

## 4. Is the fetch on the path of every build?

**Task wiring.** The fetched source folder is a file collection `builtBy(fetchForagerShared)`
(`shared/build.gradle.kts`, the `commonMain` block), and the task has `outputs.upToDateWhen { false }`.

- Read, CI: `> Task :shared:fetchForagerShared` is printed with no outcome after it, and before the first compile
  task, in all four shared jobs. C macOS 142342914534: line 244, first compile at 250. C Linux 142342914163: line
  226, first compile at 232. Revert macOS 142342962437: line 244, first compile at 250. Revert Linux 142342962132:
  the fetch's OK line at 225, first compile at 230. Sample: the four jobs of the two shared runs, which are all
  the shared runs there are.
- Ran, `--dry-run` for eleven tasks of `:shared` (the three main compiles, `jvmTest`, `compileKotlinMetadata`,
  `compileCommonMainKotlinMetadata`, `jvmJar`, `jvmSourcesJar`, `allMetadataJar`, `assemble`, `build`): every graph
  holds `:shared:fetchForagerShared`. Sample: these eleven, on Linux, where the simulator test task is disabled; I
  did not list every task of the module.
- Ran, up-to-date check: a second `:shared:compileKotlinJvm` ran the fetch again ("present, not fetched again"
  path) while the compile was UP-TO-DATE.
- Ran, configuration cache: two builds with `--configuration-cache`; the second printed "Configuration cache entry
  reused" and still ran the fetch task. The repository does not turn the cache on (`gradle.properties` has two
  lines, neither about it), and CI's log says so (job 142342914534, line 299).

**Can `:shared` compile without the fetch having run in that build?** Only by asking for it: `-x
:shared:fetchForagerShared` compiled an edited folder with no check (ran; N2 above). No workflow passes `-x`. The
other way is S3 above: sources in this repository's own `shared/src/commonMain` are compiled whatever the fetch
says. I did not try Gradle's build cache (no workflow turns it on; the compile gate would refuse a FROM-CACHE
outcome by its header test, `tools/compile-gate.sh`, the comparison with `"> Task $task"`).

**Is anything fetched committed, on either branch?** No. `git ls-tree -r` over `shared/` gives the same four
files on `app-shared-1` and on `app-shared-1-revert`: `build.gradle.kts`, `forager.pin`, the test copy and
`test-map.tsv`. No file named `SoilMoistureScale.kt` is in either tree, and `git grep` for the constant's
declaration outside `docs/` finds nothing on either. The fetched folder and its stamp are under `shared/build/`,
which `.gitignore` line 3 (`build/`) ignores (`git check-ignore -v` names that line for both).

**The engine and the app do not fetch.** Read: no line containing `fetchForagerShared` in any of the eight engine
and app job logs of C (count 0 in each). So the fetch is on the path of every build of `:shared` and of no other.

## 5. The tests

**The copy against Forager's file at fafdc9d.** I fetched Forager's commit into a scratch repository and diffed
the two files from the `class` line down. The only differences are two lines, the two test names that lose a
comma. Assertion by assertion (eight assertions in three tests, in both files):

| Test | Assertions | Dropped or loosened |
|---|---|---|
| below the dry threshold | three `assertEquals` on the level, at zero, one thousandth under the constant, and the constant | none |
| below the wet threshold | three, one thousandth under the constant, the constant, and one half | none |
| the proposed thresholds | two, each constant against its literal with tolerance zero | none |

The imports change from JUnit's `assertEquals` to `kotlin.test`'s. For the enum comparisons both are equality.
For the two tolerance-zero comparisons the argument order (expected, actual, tolerance) is the same, and the
revert shows the kotlin.test one bites on both platforms (question 7). The Android file is unchanged at Forager's
current branch head efbe5bf (its diff from fafdc9d touches two files under `docs/audits/` only).

**Is `shared/test-map.tsv` checked by anything in CI, and against what?** By one step only: the last gate of the
macOS job (`shared.yml`, the step running `tools/shared-tests.py`), against the two result folders of that job.
The Linux job does not read it. Its first two columns, the Android class and test name, are checked against
nothing in CI: the script's `--android-source` option exists and CI does not pass it. Ran: with the two Android
columns replaced by nonsense, the script printed its OK line and exited 0; with `--android-source` and Forager's
file at the pin it printed "the map's 3 Android names are exactly the @Test names", and with the nonsense map it
failed. So the pairing is checkable by hand today and unchecked in CI, as RECORD -234 already says ("nothing yet
fails when Forager changes a test and this side does not"). The option compares names only, never bodies.

- **S5 (should-fix, cheap).** CI could fetch the one Android test file at the pinned commit (it is in the same
  commit, outside `shared/`) and pass it as `--android-source`, which would make a renamed, added or removed
  Android test fail here when the pin moves. Bodies would still be unchecked.

**Could the comparison line print OK when a mapped test did not run on one side?** Ran, on synthetic result files
(sample: nine cases I wrote):

| Case | `shared-tests.py` | The other gates |
|---|---|---|
| a mapped test missing on the simulator | FAIL, "iOS simulator missing" | |
| passes on the JVM, fails on the simulator | FAIL | |
| **one test skipped on both sides** | **OK**, "2 passed, 1 skipped" each | `junit-ran.py --simulator` FAILS; the JVM mode says OK |
| **all three skipped on both sides** | **OK**, "3 skipped" each | both `junit-ran.py` modes FAIL |
| **the same test fails on both sides** | **OK** (seen in CI: revert job 142342962437, line 508) | the Gradle step fails the job |
| a whole extra test class in the results, not in the map | OK | nothing sees it unless it is added to `SHARED_CLASSES` |
| a duplicated row | OK, "the 4 mapped tests" | |

So: not when a test is missing on one side, but yes when it did not run on both. The line means "same outcome on
both sides", not "ran and passed". In the macOS job the simulator gate before it (`junit-ran.py --simulator`,
which fails on any skipped case, `tools/junit-ran.py`, the `if skipped:` branch) covers the skipped cases, so the
job as a whole would be red. The Linux job has no such cover for a single skipped test: its JVM gate only needs
one case that was not skipped.

- **S6 (should-fix).** The comparison prints `OK: ... ran ... with the same results` on a red build (revert, line
  508) and would print it for tests skipped on both sides. Its tally shows the truth, but an `OK` line that a
  reader or a later parser takes as a pass is the kind of line this project has been caught by before. Either
  require "passed" on both sides for OK, or word the line as agreement only. Likewise `junit-ran.py` printed
  "OK on the iOS simulator: all 1 classes ran" with one failed (revert, line 484); that script is older and its
  header says failures are not its business, so I note it and do not count it against this branch.
- **N6 (note).** A test class added under `shared/src/commonTest` and not added to both `SHARED_CLASSES` and the
  map is gated by nothing but Gradle's own pass or fail.

## 6. The compile gate (`tools/compile-gate.sh`)

**Would the Linux gate see a compile error in the test sources?** Yes. Ran, in the scratch export, the Linux
job's exact Gradle command and gate arguments (Kotlin/Native compiles the two iOS targets on Linux):

| Run | Gradle | Gate |
|---|---|---|
| clean, unchanged | exit 0, `compileTestKotlinJvm` and `jvmTest` ran | OK, exit 0 |
| an unresolved reference planted in the test copy | exit 1, `> Task :shared:compileTestKotlinJvm FAILED`, one line beginning `e: file://` | "lines matching '^e: ': 1", FAIL, exit 1 |
| warm copy, main compile UP-TO-DATE | exit 0 | FAIL, "did not run here" |

So the error is seen three ways on Linux: Gradle's exit status under `pipefail` (`shared.yml`, the Linux build
step), the error-line count, which runs over the whole log and not per task, and the JVM class gate (no result
file is written). What the Linux gate does not do is require the test compile task's header, as the planner
observed (job 142342914163, line 265). That matters only for the "ran here" half: a test compile that was
UP-TO-DATE or FROM-CACHE would pass the Linux gate, where the macOS gate names it (`shared.yml`, the macOS gate
step's fifth and sixth arguments). On a fresh runner with no cache it cannot be either.

- **S7 (should-fix, one line).** Add `:shared:compileTestKotlinJvm` to the Linux gate's task list, so the two
  jobs' gates say the same thing.

On Linux the test sources are compiled for the JVM only. A test compile error that only Kotlin/Native reports
would be seen on the macOS job alone.

**Would either gate see an error whose line does not begin as the pattern expects?** No. Ran: a log holding an
indented `e:` line, an `error: linker command failed` line, an `ld:` line and a `FAILED` task header for a task
not in the list passed the gate with exit 0. The pattern is `^e: ` and nothing else. In CI this is covered by
Gradle's exit status on the build step, which is fatal in both jobs; the gate step runs after it and cannot turn
a red job green. The gate is therefore a second witness for Kotlin compiler errors only, not for linker errors.
The dispatch asked for exactly that ("no `e:` line"), so this is a note (N7), not a defect.

## 7. The revert

Read, run 46559485114 at 566d2d2, which is one commit above b875956 and changes `shared/forager.pin` only
(`git diff b875956 566d2d2`: the commit and tree lines and two comment lines).

- **The planted value.** Forager a82598b has fafdc9d as its only parent and differs from it in one line, the wet
  threshold's literal, three tenths to one quarter (ran: `git diff fafdc9d a82598b` in the scratch repository).
  Its `shared/` tree is 745a047, the id in the revert's pin.
- **A build that compiled.** macOS job 142342962437: the fetch names a82598b and that tree (line 245); the five
  compile tasks ran (250, 261, 262, 272, 277); the compile gate says 0 error lines and names all five (349).
  Linux job 142342962132: fetch at 225, the three main compiles and the test compile ran (230 to 240).
- **Only the test the value causes.** JVM, macOS: one failure, "the proposed thresholds are the ones the report
  names", at `SoilMoistureScaleTest.kt:35` (lines 284 to 287, "3 tests completed, 1 failed"). Simulator: the same
  test (lines 302 to 307). Linux JVM: the same test, same line (246 to 249). Line 35 of the test copy is the wet
  threshold's assertion; line 34, the dry one, is not named.
- **A message specific to this edit.** "Expected <0.3> with absolute tolerance <0.0>, actual <0.25>" on the JVM
  (macOS line 373, Linux line 301) and on the simulator (macOS line 440). No other edit yields a quarter there.
- **The other two pass on each side** (the result files at lines 371, 427, 437 and 438; the comparison at 505 to
  508). That is what the test file predicts: they read the constants.
- **Could this be a stale result?** No: the fetch line in the same job names the planted commit, the result
  files' timestamps are inside the job, and the runner is fresh. The failure is one only this pin could produce.
- **The real branch's pin afterwards.** `shared/forager.pin` is the same blob (e8f4689) at b875956 and at 4da0f2f;
  the three commits between change only the coder's report. The revert branch has exactly one run, and it did not
  run the engine or the app (the run list for the branch has one entry).

One thing the revert does not show: the two boundary tests cannot fail for a moved threshold, by design, so the
only test here that pins a value is the third. That is Forager's choice of tests, copied faithfully.

## 8. Baseline against change, with my own code

My parser (a scratch Python script, not committed) reads each job's log as served, strips the timestamp, and
collects every `<testcase>` line (class, name, and whether the element is closed on the line, which is how a pass
is printed), every `<testsuite>` header with its four counts, every `TOTAL:` line and every line beginning OK,
FAIL, REFUSED or FAILED. **Could it have failed?** Yes: run on the shared macOS job of C against the revert's, it
reports the case lists as different (two open test cases and two failure lines on the revert, none on C).

**The engine's four jobs.** Sample: the printed result files in the eight job logs of runs 46558869546 (B) and
46559471547 (C); every count below is over those printed files, which the `TOTAL:` lines say are all of them.

| Job (B, C) | Test cases B / C | Classes B / C | `TOTAL:` lines | Case lists identical | Failure, error or skipped lines |
|---|---|---|---|---|---|
| jvm (142340842935, 142342914253) | 262 / 262 | 116 / 116 | 262 in 116 files, both | yes | 0 / 0 |
| jvm-production (142340843307, 142342914297) | 3 / 3 | 2 / 2 | 3 in 2 files, both | yes | 0 / 0 |
| ios-smoke (142340843399, 142342914395) | 68 / 68 | 32 / 32 | 61 in 30 files and 7 in 2 files, both | yes | 0 / 0 |
| ios-memory (142340843258, 142342913890) | 5 / 5 | 5 / 5 | 3 in 3, 1 in 1 and 1 in 1, both | yes | 0 / 0 |

"Identical" is equality of the multiset of (class, name, closed) triples, and of the suite headers' four counts.
The OK lines are identical in text in the three jobs that print any (one in jvm-production, two in ios-smoke,
two in ios-memory). These are the dispatch's figures (262 in 116; 3; 61 and 7 in 32; 3, 1 and 1). The two iOS
jobs are simulator-checked.

**The app's gate lines.** Sample: every line in the eight job logs of runs 46558869549 (B) and 46559472182 (C)
that begins `OK`, `FAIL`, `FAILED`, `REFUSED`, `PASS` or `TOTAL`, and separately every line holding `OK:`, `FAIL:`
or `PASS:` anywhere. `app-framework`: three OK lines, identical. `app-bundle`: eleven lines beginning OK,
identical in text, and fifteen lines holding one of the three words anywhere (the eleven and four `png-region:`
verdict lines), identical in text. `png-region`: twenty-one lines, identical. `app-klibs` prints none. No line
beginning `e: ` in any of the eight. The set of `> Task` header lines is the same in B and C for all four app
jobs. Simulator-checked where a simulator is involved.

**Dependency resolution** (carried, unverified, in RECORD -235). Ran here on Linux: `./gradlew -q
:brouter:dependencies :app:dependencies` on an export of b5f326d and of 4da0f2f (whose build files are b875956's):
14696 lines each, byte-identical. This is a Linux resolution; I did not run it on macOS.

**The new Kotlin plugin task.** Its header is `> Task :shared:serializeSwiftPMDependenciesMetadataForLockFiles`:
once in ios-smoke C (line 507) and three times in ios-memory C (lines 448, 536, 600, the last two UP-TO-DATE). B
already runs the tasks of the same name for `:app` and `:brouter` (ios-smoke B lines 504 and 505). It is the only
`:shared` task header in any engine or app log of C, and it appears in no app job. What it does, read from the
plugin's class file, since I have no source for it (the Kotlin Gradle plugin 2.4.21 jar in Gradle's cache, class
`org.jetbrains.kotlin.gradle.plugin.mpp.apple.swiftimport.SerializeSwiftPMDependenciesMetadataForLockFiles`,
through `javap`): a plain task whose one action, `serialize`, writes a JSON file under the project's build
folder (the path holds `kotlin/swiftPMDependenciesMetadataForLockFiles`) from these inputs: the project's
imported Swift package modules, its native targets, the four platform deployment versions, a flag for implicit
module discovery, and the same metadata of the projects it depends on. So it records, per project, what the
plugin's Swift Package Manager import would need for a lock file. `:shared` declares no Swift package, so its
file describes none. It reads no source file and does not run the fetch. **Not determined:** why a test run of
one project runs it for every project of the build (the registering code was not read in source), and the exact
content of the file (not opened; no artifact holds it).

## 9. What merging this commits the project to

**The facts, as of this review** (ran: a history-only fetch of Forager's branch heads into a scratch repository;
sample: all 141 branch heads on the remote, and the 516 pull request head ids for exact matches only):

- The pinned commit fafdc9d is contained in two branch heads only: `shared-soil-moisture` (head efbe5bf, seven
  commits above the pin, changing two files under `docs/audits/` only) and `shared-soil-moisture-revert` (the planted branch, never to
  merge). It is not in `pre-main` and not in `main`. No pull request head is efbe5bf, fafdc9d or a82598b.
- `shared-soil-moisture` is 23 commits above `pre-main` and 0 behind. Those 23 include Forager's Kotlin 2.4.21
  move and its KSP move (read from the commit subjects), so the branch is itself stacked on unmerged work there.
- The controls' second commit, f407ab0 (`tools/fetch-shared-controls.sh`, the `other_commit` line), is in the
  same position: those two branches only.

**What breaks, and how loudly.**

- *Forager's branch is merged into `pre-main` with its commits kept* (a merge commit or a fast-forward): nothing
  breaks. The commit id and the tree stay valid, the pin can stay as it is.
- *It is squashed or rebased on the way in*, or *rewritten by a forced push*: the code may be byte-identical on
  `pre-main`, but fafdc9d is no longer on it. Nothing breaks while the old branches exist. A rewritten commit has
  a new id and is never accepted in place of the pinned one (`fetch-shared.sh:94`).
- *The branches that hold fafdc9d are deleted without such a merge*: the commit becomes unreachable in Forager.
  **Not determined:** whether, and for how long, GitHub still serves an unreachable commit by its full id; I had
  no such commit to try. When it stops, every cold build of `:shared` fails at the fetch with `FAILED: git could
  not fetch commit` (ran, with an id GitHub does not have: exit 1, no folder left), and in CI the controls step
  fails before that in both jobs, since controls 2 and 3 first fetch the real pin and control 2 needs f407ab0. That
  is loud. It is also late: `shared.yml` runs only on a push that touches its paths, so the failure shows at the
  next such push, not when the branch is deleted. A machine that already holds a fetched folder and its stamp
  keeps building without any network call (`fetch-shared.sh:73-75`), so a developer's copy and CI can disagree.
- *The engine and the app*: unaffected in every case today. Neither depends on `:shared` and neither runs the
  fetch (question 4). The day the app depends on `:shared`, each of the cases above breaks the app's build too.
- *Forager is made private or renamed*: the fetch fails the same loud way; no credential is configured.

**What the owner should know about the order of the merges.**

1. Merging `app-shared-1` into `app` works today whatever Forager does next, because the pin names a commit, not
   a branch. But from that merge on, `app` builds a module from a commit that exists in Forager only on two
   unmerged branches, one of them a throwaway.
2. So Forager's `shared-soil-moisture` (and the unmerged work under it) should reach `pre-main` **with its commits
   kept**, before or together with this merge. If it goes in any other way, or is not going in at all, the pin
   here must be moved first, to a commit on `pre-main` whose `shared/` is the wanted tree, with `shared.yml` seen
   green on the new pin. If `shared/` is unchanged the tree id stays fa9f807 and only the commit line moves.
   The controls' f407ab0 needs the same care.
3. Until the pin names a commit on `pre-main`, neither `shared-soil-moisture` nor `shared-soil-moisture-revert`
   should be deleted in Forager. The second is exactly the kind of branch that gets tidied away.
4. Each later piece repeats this: a pin that names an unmerged Forager commit ties a branch here to a branch
   there. A rule such as "the pin on `app` names only commits on Forager's `pre-main`" would remove the tie; that
   is the owner's call and I only raise it.

**What else the merge commits to:** a second copy of each shared test, kept by hand, with the Android side
unchecked in CI (S5); a network read of github.com inside every cold build of `:shared`; a third workflow whose
macOS job runs on any branch that touches its paths, the root build files among them (`shared.yml`, the `paths`
list); and Xcode 26.0.1 for that job where `app.yml` uses 26.2 (the coder's call, stated in the coder's report).

## 10. The coder's report: claims against the logs and the tree

I checked the report (`docs/audits/2026-12-01-shared-first-piece-ios.md` at 4da0f2f) after writing sections 1 to 9.

**Supported, checked by me:**

- Every run, job, attempt and conclusion in its table (the six runs' job lists, read from the API).
- Every log line number I looked up, 66 in all (29 in the shared jobs, 23 in the engine's, 14 in `app-bundle`): the shared jobs' lines in its sections 6 and 7 (C macOS 202, 203,
  208, 213, 245, 315, 364, 365, 375, 376, 389; C Linux 177, 182, 187, 227, 265, 293; revert macOS 245, 284, 302,
  305, 349, 373, 440, 508; revert Linux 225, 246, 278, 301), the engine's lines for B and C that it cites for
  jvm-production, ios-smoke and ios-memory, and the fourteen `app-bundle` lines of C. Each holds the text the
  report gives. Sample: those 66; I did not look up the `jvm` job's line 1715 separately from my parser, which
  found the same TOTAL line there in both runs.
- The engine's counts and case lists identical B against C, and the app's gate lines identical (question 8).
- Dependency resolution of `:brouter` and `:app` identical, 14696 lines (ran here, question 8).
- The one new task header and where it appears (question 8).
- The moved file's 34 lines and the thresholds at lines 26 and 27; Forager's build file lines 19, 26, 29 and 30.
- The stamp fix it describes under "Premises that were wrong": the same-tree case is refused (ran, question 2).
- Its statement that the credential claim on the runners is inferred, not proved. I agree and could not do better.

**Not supported, or stronger than the evidence:**

- **R1.** Section 2, step 5: "Any failure (network, a missing commit, a wrong tree, a usage error) exits non-zero
  with a line starting `REFUSED` or `FAILED`". A relative destination exits 128 with git's own message and neither
  word (N3). The script's header repeats the claim (`tools/fetch-shared.sh:17`).
- **R2.** Section 2: the module "has no main sources of its own: its `commonMain` source directory is" the fetched
  folder. True of the tree today; not true of the build, which also compiles this repository's own
  `shared/src/commonMain/kotlin` if anything is put there (S3, ran).
- **R3.** Section 2, "What it does not cover", and the final "What this does not show" name the empty folder and
  SHA-1. They do not name the `.git` folder case (S2), which is the same kind of gap and a larger one, since it
  hides files, not just folders.
- **R4.** Section 2 names control 3 "stale folder, failed fetch"; the fetch in it succeeds and the tree is refused
  (question 3). The property it shows is real; the name is not.
- **R5.** The comparison line is reported as a gate that the tests "ran ... with the same results". The report
  does say, of the revert, that it prints OK with one failed on each side, so nothing is hidden; but nowhere does it
  say that the line would also print OK for tests skipped on both sides (S6).
- **R6.** "Could not determine ... why the Kotlin plugin runs a SwiftPM metadata task for every project". Fair, and
  I could not determine the why either; what the task does is in question 8.
- **R7 (small).** "Predictions scored: all the predicted lines appeared, with these differences" lists three
  differences. A fourth is not listed: the comparison line was predicted as "(3 passed on each)" and prints
  "(JVM: 3 passed; iOS simulator: 3 passed)". Wording only.
- **R8 (small).** The local credential test is described as run with `GIT_CONFIG_COUNT=0`. That variable set to
  zero adds no configuration; it does not remove the user's global configuration, which the script still reads
  (question 2, case b). The report does not claim otherwise in so many words, but a reader could take it so.

I found no claim in the report that a log or the tree contradicts outright. R1 to R5 are claims that are true of
the cases tried and stated more widely than that.

## What I could not determine

- Anything on macOS, a simulator or an iPhone at first hand. Every iOS line here is read from the coder's CI runs
  and is simulator-checked. `iosArm64` was compiled, never linked or run.
- Whether any request from the runners to Forager carried a credential (inferred not, question 2).
- Whether GitHub serves an unreachable commit by id, and for how long (question 9).
- Whether a file under a `.git` folder is also skipped by the Kotlin/Native compile tasks (tried on the JVM
  compile only, S2).
- Whether a pull request ref in Forager contains the pin as an ancestor (I compared head ids only).
- The build cache's effect on `:shared` (not turned on anywhere; not tried).
- An unreadable file inside the fetched folder (the container runs as root).
- Why the plugin runs its Swift package metadata task for every project, and that file's content.
- Whether `kotlin.test`'s tolerance comparison and JUnit's differ for values that are not finite. The tests here
  compare two ordinary literals, so it does not arise.

## The mechanism prediction, scored

| | Prediction | Outcome |
|---|---|---|
| P1 | diff is only what is allowed; gates untouched; ignore lines safe today | **Right.** I did not predict S1, the same gap in `app.yml`'s path list. |
| P2 | tree from disk; forty-hex test; (a) `.git` folder invisible to the tree and skipped by Gradle; (b) cleared `set -e` fails closed; (c) late file and local sources not covered; no credential; temp writes only; some failures carry no FAILED line | **Mostly right.** (a), (b), (c) and the temp writes as predicted. The failure without a FAILED line exists, but by a cause I did not predict (a relative destination). **Wrong in part** on credentials: I predicted none is sent and gave the local-configuration reason; a header in the global configuration is sent. |
| P3 | each control fails where it names; control 3's fetch does not fail; the commit, stamp, staged, final, format and network refusals have no control | **Right**, and the mutation runs show the commit and stamp checks could be removed with CI green. |
| P4 | the fetch task before the first compile in every job; nothing fetched committed | **Right.** |
| P5 | nothing dropped or loosened; "nine assertions"; the map checked only on macOS and never against Forager; OK when skipped or failed on both sides; an unmapped class unseen | **Right except the count:** there are eight assertions, not nine. I also did not predict that the simulator class gate covers the skipped case in the macOS job. |
| P6 | Linux sees a test compile error by exit status and by the pattern; other error prefixes unseen | **Right.** |
| P7 | one test, expected three tenths, actual one quarter, both sides, on a build that compiled; pin unchanged | **Right.** |
| P8 | identical counts; the new task is one "the multiplatform plugin registers at the root" for a second project | **Counts right. Task wrong:** it is a per-project task of the plugin's Swift package import, already run for the other two projects in B. |
| P9 | a merge commit breaks nothing; squash or delete breaks `shared.yml` only, loudly, later | **Right as far as it could be checked;** the "later" rests on GitHub behaviour I could not test. I did not predict that the controls' second commit shares the pin's fate, or that a warm machine keeps building. |
| P10 | at least one claim stronger than its evidence, on credentials or "every failure" | **Half right:** "every failure" yes (R1); the credential claim was hedged correctly by the coder. |

Two outright misses (the assertion count, the task's nature) and one partial (credentials). None changed a
finding, but the credential one is a reminder that my own prediction named a mechanism before I had tried it.

## Verdict

**Blocking: none.** The branch does what the dispatch asked. The module builds from the pinned commit's `shared/`
and from nothing else that is fetched; the tree is read from disk on every build of `:shared`; the tests are a
faithful copy and ran with the same results on the JVM and on the iOS simulator (simulator-checked); the planted
value turned exactly the one test red on both, on a build that compiled; and the engine's and the app's results
are identical baseline against change by my own parser. Every weakness I found either fails closed, or needs a
committed file that review would see, or is closed today by a property of Gradle.

**Should-fix** (none needs to hold the merge; S1 must be done before anything depends on `:shared`):

| | Finding | Evidence |
|---|---|---|
| S1 | When `:app` or the engine comes to depend on `:shared`, a pin move runs neither `app.yml` nor `brouter.yml` | `app.yml` `paths` list; `brouter.yml` `paths-ignore`; question 1 |
| S2 | Files under a folder named `.git` inside the fetched folder are accepted by the tree check; only Gradle's default excludes keep them out of the compile; the file count printed can contradict the pin | ran, question 2 |
| S3 | `:shared` also compiles this repository's own `shared/src/commonMain/kotlin`, unchecked by the pin | ran, question 2 |
| S4 | No control exercises the stamp check or the commit check; either can be removed with all three controls green | ran, eight mutations, question 3 |
| S5 | The map's Android columns are checked against nothing in CI | ran, question 5; `shared.yml`, the last gate step |
| S6 | The comparison prints `OK` on a red build and for tests skipped on both sides | revert job 142342962437 line 508; ran, question 5 |
| S7 | The Linux compile gate does not name the test compile task | job 142342914163 line 265; ran, question 6 |

**Notes:** N1 (`shared.yml` does not run on the other modules' build scripts). N2 (no recheck between the fetch
task and the compile; `-x` skips it). N3 (a relative destination fails with no FAILED line). N4 (`set -e` is
cleared inside `disk_tree`; fails closed in the case tried). N5 (`path=.` refused by accident). N6 (a new test
class is gated only if added to both lists). N7 (the compile gate sees only lines beginning `e: `; Gradle's exit
status covers the rest). Global git configuration is not neutralised by the script (question 2, case b). The
pin's and the controls' Forager commits live only on two unmerged branches there (question 9).

**What this review does not show:** nothing ran on an iPhone; the app's screens do not use the shared code; one
file of comparisons says nothing about trigonometry or number formatting across platforms; the reviewer ran
nothing on macOS.

**Closing line.** Yes: the evidence supports merging `app-shared-1` into `app` after `app-a2-2`, on the owner's
word, with these caveats stated to the owner: every iOS result is simulator-checked and nothing ran on an iPhone;
the app does not use the shared code yet; `:shared` builds from Forager commit fafdc9d, which today exists only on
Forager's unmerged `shared-soil-moisture` and its throwaway revert branch, so that branch must reach Forager's
`pre-main` with its commits kept, or the pin must be moved first, and neither branch deleted before then; the
Android tests and their copies here can drift with nothing failing; and seven should-fix items are open, of which
S1 must be closed before the app depends on `:shared`.
