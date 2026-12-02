# The first shared piece built and tested on iOS: report

Dispatch: `docs/dispatches/2026-12-01-shared-first-piece-ios.md` on `ccr-8ee6e614-32enzt` (read at 555a452), under
RECORD -234. Branch `app-shared-1`, cut from `origin/app-a2-2` at 2497a2f. Coder session, 2026-12-01. Every iOS result
in this file is "simulator-checked", never "checked".

This is step 1, the first report, committed and pushed before any build file changes. Sections 1 to 5 are written
before building. Step 3 completes the report below them; nothing in sections 1 to 5 is rewritten after building,
only corrected by an appended note.

## The owner's word, as the dispatch quotes it

Asked how Forager-iOS takes in Forager's shared code, with the options "Pin file plus fetch script (Recommended)",
"Git submodule" and "Published artifact": "Pin file plus fetch script (Recommended)". Earlier, in force: the module
lives "In Forager (Recommended)"; the first piece is "SoilMoistureScale (Recommended)"; "Start it now, stacked";
"Keep going on the port and cascade the branches so we can cleanly merge".

## 1. Premises checked

- **The base.** `git rev-parse origin/app-a2-2` printed 2497a2fce90f37b8976ca5a05aedaeaffa30355a after
  `git fetch origin app app-kotlin app-a2-1 app-a2-2 ccr-8ee6e614-32enzt`, the head the dispatch names. No branch
  `app-shared-1` or `app-shared-1-revert` existed on the remote (`git ls-remote` printed nothing for either).
- **The pinned commit.** In Forager, `git cat-file -t fafdc9de221cc5fde409597ed53e96b9b34dbdc6` is `commit`; it is on
  `origin/shared-soil-moisture` (and on `origin/shared-soil-moisture-revert`, whose head is one commit above it). Its
  message: "Move SoilMoistureScale.kt into :shared's commonMain, unchanged". Its `shared/` folder holds exactly two
  files (`git ls-tree -r`): `shared/build.gradle.kts` (blob 5683f76d) and
  `shared/src/commonMain/kotlin/com/zynergylabs/forager/app/domain/SoilMoistureScale.kt` (blob c52b5e55). The tree of
  `shared/` at that commit is fa9f807a739a10e87a3393d764fea3f2ea340a48 (`git rev-parse <commit>:shared`).
- **Forager's CI on that commit.** `gh api repos/slayer8366/Forager/actions/runs/46505100149` (a read) gives
  `head_sha` fafdc9de221cc5fde409597ed53e96b9b34dbdc6, branch `shared-soil-moisture`, workflow "CI", conclusion
  `success`. Confirmed.
- **Both repositories public.** `gh api repos/slayer8366/Forager --jq .private` and the same for Forager-iOS both
  print `false` (read 2026-12-01). So no credential is needed to read the pinned commit.
- **The moved file.** 34 lines, no import, no `internal`; the two thresholds at lines 26 and 27,
  `const val DRY_BELOW_M3M3 = 0.15` and `const val WET_FROM_M3M3 = 0.30`; `levelOf` compares only. Matches proposal
  part 4, candidate 1.
- **Forager's `shared/build.gradle.kts`.** Applies `org.jetbrains.kotlin.multiplatform` with no version (line 19),
  on the strength of Forager's root build putting the Kotlin plugin on the classpath (its own comment, lines 10 to
  12); targets `jvm` with JVM target 17 (lines 24 to 26), `iosArm64` and `iosSimulatorArm64` (lines 29, 30). So it
  cannot be used here as it is: it depends on Forager's root build, as the dispatch's first planner's call says.
- **The Android tests.** `app/src/test/java/com/zynergylabs/forager/app/domain/SoilMoistureScaleTest.kt` at the pin:
  three `@Test` methods (lines 13 to 14, 20 to 21, 27 to 28), JUnit 4 imports only (lines 3 and 4). The first two
  names hold a comma, a character Kotlin/Native refuses (proposal F1); the third holds none.
- **Finding F1** (proposal lines 332 to 349): commas are refused, the space is accepted, on Kotlin 2.4.21. Taken as a
  premise from the proposal's probe, not re-probed here before building; the build is the check.
- **Finding F2** does not bite this file (no `internal`). **Finding F3** concerns Forager's CI and is outside this
  repository.
- **Proposal part 6, items 7 to 10** (lines 486 to 492): the two iOS compiles with no `e:` line; the `commonTest`
  copies on the simulator with a `brouter.yml`-style gate and the same copies on the JVM with the same results; a
  mapping file; the planted change turning the named test red on the simulator.
- **`tools/fetch-pinned.sh`.** Fetches one file by URL and refuses it unless its size and SHA-256 match the pins; a
  file already present that matches is kept, one that does not is replaced (lines 1 to 60). It does not fit a folder
  at a git commit, so the new script follows its pattern (pins checked, refuse loudly, nothing reaches the
  destination unchecked) rather than calling it.
- **How `brouter.yml` gates its simulator tests.** A named class list in the job's env (`SIMULATOR_CLASSES`), and a
  step `python3 tools/junit-ran.py --simulator <results> $SIMULATOR_CLASSES` run `if: always()`, which fails unless
  every named class left XML with at least one test case, none skipped and none returning early, and prints
  `OK on the iOS simulator: all N classes ran (<dir>)` (`tools/junit-ran.py` lines 25 to 55). That script is reused
  unchanged.
- **Where the engine and the app workflows run.** `brouter.yml` runs on every push unless every changed file matches
  its `paths-ignore` (lines 16 to 20: `docs/**`, `app/src/**`, `iosApp/**`, `.github/workflows/app.yml`); `app.yml`
  runs only on its branch list (line 18: `app, app-kotlin, app-a2-1, app-a2-2`) and its paths (lines 19 to 30).
- **`kotlin("test")`** is already a `commonTest` dependency of `:brouter` (`brouter/build.gradle.kts` lines 126 to
  128), so the new module's test dependency is the same artifact at the same Kotlin version, not a new one.

## 2. The design

### The module

- `settings.gradle.kts` gains `include(":shared")`. A new `shared/build.gradle.kts` in this repository applies the
  catalog's Kotlin Multiplatform plugin (`alias(libs.plugins.kotlin.multiplatform)`, as `:brouter`), targets `jvm`
  (JVM target 17), `iosArm64` and `iosSimulatorArm64`, and has no main sources of its own: its `commonMain` source
  directory is `shared/build/fetched/shared/src/commonMain/kotlin`, the fetched copy of Forager's `shared/src`.
  `commonTest` depends on `kotlin("test")` and holds this repository's own test file. No other dependency. No version
  is added or moved in `gradle/libs.versions.toml`.
- Nothing depends on `:shared`: not `:app`, not `:brouter`. The app does not use the shared code in this step.

### The pin file

`shared/forager.pin`, plain `key=value` lines, `#` comments:

```
repository=https://github.com/slayer8366/Forager.git
commit=fafdc9de221cc5fde409597ed53e96b9b34dbdc6
path=shared
tree=fa9f807a739a10e87a3393d764fea3f2ea340a48
```

`commit` and `tree` must each be 40 lowercase hex characters, or the script refuses the pin file. `tree` is git's
object id for the `path` folder at that commit, pinned beside the commit.

### The script

`tools/fetch-shared.sh <pin-file> <dest>`, bash, no GNU-only flags, git only (present on both runner images):

1. If `<dest>` exists, it computes the git tree id of what is on disk there (a throwaway git directory and index,
   `git add -A -f` over `<dest>` as work tree, then `git write-tree`, with `core.autocrlf=false` and file modes
   kept). Equal to the pinned `tree`: it prints an OK line and stops. Anything else (a folder fetched for another
   pin, or one changed since): it prints `REFUSED`, the tree it found and the one pinned, and **removes `<dest>`
   before fetching**, so a stale folder can never remain if the new fetch fails.
2. In a temporary directory beside `<dest>`: `git init`, then
   `git fetch --depth 1 --filter=blob:none --no-tags <repository> <commit>`. That brings the commit and its trees
   and no file contents. It refuses unless `FETCH_HEAD` resolves to exactly `<commit>`, and unless
   `FETCH_HEAD:<path>` resolves to exactly `<tree>`.
3. `git checkout FETCH_HEAD -- <path>` into a staging work tree; only the blobs under `<path>` are downloaded.
4. It computes the tree id of the staged folder **from the files on disk**, as in 1, and refuses unless it equals
   `<tree>`. Then it moves the folder to `<dest>`, computes the tree id once more from `<dest>`, and prints
   `OK: <dest> holds <path>/ of <repository> at <commit>, tree <tree>, read back from disk (N files)`.
5. Any failure (network, a missing commit, a wrong tree, a usage error) exits non-zero with a line starting
   `REFUSED` or `FAILED`, removes the temporary directory, and leaves no `<dest>`. There is no fallback to any copy.

**Why a tree id and not the commit alone:** the commit id names its tree, but checking the tree id from the files on
disk is what shows the bytes the compiler reads are that tree's, whatever happened between the fetch and the build.
A moved branch cannot matter, since nothing names a branch. A rewritten commit has a different id and is refused at
step 2. A folder edited after fetching is refused at step 1. **What it does not cover:** an empty directory under
`<dest>` is invisible to a git tree id (it holds no file); git's object ids are SHA-1, so the proof is as strong as
SHA-1 against a deliberate collision, and no SHA-256 is pinned beside it.

### In the build

A Gradle `Exec` task `:shared:fetchForagerShared` runs the script with `shared/forager.pin` and
`shared/build/fetched/shared`. It declares the pin file and the script as inputs and is never up to date
(`outputs.upToDateWhen { false }`), so **the on-disk check runs on every build that compiles `:shared`**, not only
when Gradle thinks something changed. The `commonMain` source directory is a file collection built by that task, so
every compile of `:shared` depends on it. It does not run for `:brouter` or `:app` tasks. Its declared output is
`shared/build/fetched` (the parent), so Gradle's own creation of output directories never makes an empty `<dest>`.

The fetched folder is under `shared/build/`, which the root `.gitignore`'s `build/` line ignores; nothing fetched is
committed.

### The tests and the mapping

- `shared/src/commonTest/kotlin/com/zynergylabs/forager/app/domain/SoilMoistureScaleTest.kt`: a `kotlin.test` copy
  of the three Android tests, same package and class name, same bodies with `org.junit.Assert.assertEquals` replaced
  by `kotlin.test.assertEquals` (the three-argument form with an absolute tolerance for the third test). The two
  names holding a comma lose the comma and nothing else; the third name is unchanged.
- `shared/test-map.tsv`: one row per test, `android_class`, `android_test`, `class_here`, `test_here`, tab-separated.
- `tools/shared-tests.py <map> <jvm-results> <ios-results> [--android-source <file>]`: for every row, the test here
  must appear in both folders' XML; its outcome (passed, failed, skipped) must be the same on both; no test case
  outside the map may appear in the mapped classes' XML; there must be at least one row. With `--android-source`, the
  set of backticked `@Test` names in that file must equal the map's `android_test` column. Prints one line per row
  and then `OK: the N mapped tests ran on the JVM and on the iOS simulator with the same results (...)`, or `FAIL:`
  and exits 1.

### Which workflow jobs build and test it

A new workflow, `.github/workflows/shared.yml`, on push to any branch when `shared/**`, the new tools, the root
build files or the workflow change (no branch list, as `brouter.yml`), with two jobs:

- `shared-linux` (ubuntu-24.04): the script's controls; `:shared:compileKotlinJvm`,
  `:shared:compileKotlinIosArm64`, `:shared:compileKotlinIosSimulatorArm64` and `:shared:jvmTest`, logged; a gate on
  the log (no line matching `^e: ` and each compile task header present and run, not `UP-TO-DATE`, `SKIPPED`,
  `NO-SOURCE` or `FROM-CACHE`); `junit-ran.py` on the JVM XML.
- `shared-ios` (macos-26, Xcode 26.0.1 as `brouter.yml`'s simulator jobs): the same controls; the same compiles plus
  `:shared:jvmTest` and `:shared:iosSimulatorArm64Test`, logged and gated the same way; `junit-ran.py --simulator` on
  the simulator XML; `junit-ran.py` on the JVM XML; `shared-tests.py` comparing the two. JVM and simulator run in one
  job so the comparison needs no artifact download (and so no new action is pinned).

The controls, `tools/fetch-shared-controls.sh <pin-file> <workdir>`, in each job before the build:
- **wrong hash:** the pin with its `tree` replaced by another tree id, into an empty folder: must exit non-zero,
  print `REFUSED`, and leave no folder;
- **stale folder, new pin:** a folder fetched for the real pin, then the script run with another real pin (Forager
  commit f407ab05974ec189b81dad66b5fd00d920dbe945, where `:shared` was added with no sources; its `shared/` tree is
  e3bb1fb03b626296bb543e577f3063d63d29dac5): the folder must be refused and end holding the new pin's tree;
- **stale folder, failed fetch:** a folder fetched for the real pin, then the script run with the wrong-hash pin:
  must exit non-zero and leave no folder, so the old copy is not used.

Each prints an `OK: the control: ...` line; any other outcome prints `FAIL: the control: ...` and fails the job.

### The planted change (step 2's revert)

On `app-shared-1-revert`, one commit changes `shared/forager.pin` to Forager commit
a82598b7c70ce649d22e9dcaafb8465c219e6d0c on `shared-soil-moisture-revert`, whose only change from the pin is
`WET_FROM_M3M3 = 0.30` to `0.25` in the moved file (`git diff fafdc9de2 a82598b7c` in Forager: one file, one line),
and its `shared/` tree 745a047d07b3708f981898deefc7be16ff13fe95. So the build uses the moved file with one threshold
changed, fetched through the same script and proved by the same tree check; nothing is committed here but the pin.
The real branch is not touched by that commit.

To keep the revert off the engine workflow, the change adds `shared/src/**`, `shared/forager.pin`,
`shared/test-map.tsv` and `.github/workflows/shared.yml` to `brouter.yml`'s `paths-ignore` (not
`shared/build.gradle.kts`, which is a script of the engine's own Gradle build, by the reasoning RECORD -210 applied to
`app/build.gradle.kts`). `app.yml` has a branch list without the revert branch, so it does not run there either.

### Baseline and change

- **Baseline B:** `app-shared-1` added to `app.yml`'s branch list, and one comment line in `brouter.yml` (as A2-2's
  baseline did), so both existing workflows run on this branch with nothing the build reads changed.
- **Change C:** the module, the pin, the scripts, the tests, the mapping, the workflow, the `paths-ignore` lines.
  `settings.gradle.kts` changes, so both `brouter.yml` and `app.yml` run on C as well, and their lines and counts are
  compared B against C.

## 3. Predictions, written before building

- **Fetch, both jobs:** `OK: <workspace>/shared/build/fetched/shared holds shared/ of
  https://github.com/slayer8366/Forager.git at fafdc9de221cc5fde409597ed53e96b9b34dbdc6, tree
  fa9f807a739a10e87a3393d764fea3f2ea340a48, read back from disk (2 files)`.
- **Controls, both jobs:** three `OK: the control: ...` lines; the wrong-hash control's own output contains
  `REFUSED` naming tree fa9f807a… found against the wrong one pinned.
- **Compile gate, both jobs:** `OK: 0 lines match '^e: ', and these tasks ran: ...` naming the three compile tasks.
- **JVM:** `com.zynergylabs.forager.app.domain.SoilMoistureScaleTest: 3 test cases, 3 ran, 0 failed` then
  `OK: all 1 classes ran`.
- **Simulator:** `... on the iOS simulator, 3 test cases, 3 ran, 0 skipped, 0 failed ...` then
  `OK on the iOS simulator: all 1 classes ran (shared/build/test-results/iosSimulatorArm64Test)`.
- **Same results:** `OK: the 3 mapped tests ran on the JVM and on the iOS simulator with the same results (3 passed on
  each)`. Locally, with `--android-source` on the Android file at the pin, the three Android names match the map.
- **The revert, `shared-ios`:** the fetch line names a82598b7c… and tree 745a047d…; on the simulator, one of three
  red, `the proposed thresholds are the ones the report names`, with a kotlin.test message naming 0.3 expected and
  0.25 actual; the other two pass (they read the constants). The same on the JVM. A build log with no `e:` line. The
  comparison gate still prints OK (the same one test failed on both), and the job is red from the two test tasks.
- **Unchanged B against C:** the engine's counts (jvm 262 in 116; jvm-production 3; ios-smoke 61 and 7 in 32;
  ios-memory 3, 1 and 1) and its gate lines; A1's and A2-2's gate lines in `app.yml`'s `app-bundle`, the same text
  as RECORD -232 lists.
- **Dependency resolution of `:brouter` and `:app`:** unchanged, by a local diff of `gradle :brouter:dependencies
  :app:dependencies` before and after.

## 4. Stops considered

- **A version to move or add:** none foreseen. The plugin is the catalog's; `kotlin("test")` is already used.
- **The engine's or the app's dependency resolution:** not expected to change, since nothing depends on `:shared`;
  checked locally before pushing C. If it changes, stop.
- **Something this file does not allow:** the `paths-ignore` lines are the one change to an existing gate's reach;
  the dispatch asks to keep the revert off the engine workflow "if you can", and they narrow the engine's triggers
  only by files the engine's build does not read. Listed under "decided beyond scope".

## 5. Disclosures (before building)

### Confirmed against inferred

- Confirmed by reading: every premise in section 1 with its file and line or command.
- Inferred, to be shown by the build: that the partial fetch works on GitHub's runners without a credential (seen in
  this container through its proxy; see step 2); that Kotlin/Native accepts the comma-free names (F1's probe, not
  repeated); that the test case names in the simulator's XML equal the function names, as in the engine's XML.

### Could not determine

- Whether this container's proxy adds a credential to requests to github.com. The local test runs git with no
  credential helper and no askpass; what the proxy does is not visible from here.

### Premises that were wrong

- None found so far.

### Decided beyond scope

- The `paths-ignore` lines in `brouter.yml` (section 2).
- The controls also run in the Linux job, not only in the macOS one.
- `--android-source` in the mapping script, run locally only: CI does not fetch Forager's Android test file, since the
  dispatch fetches `shared/` only.
- `ui/availability/SeasonalChartModelsTest.kt` in Forager also names `SoilMoistureScale` (proposal line 384); it is a
  UI test with `java.time` and is not copied.

## 6. Step 2, interim (appended while the macOS jobs wait for runners)

- Commits on `app-shared-1`: report 5ec0792; baseline B b5f326d; change C b875956. On `app-shared-1-revert`: 566d2d2,
  one file (`shared/forager.pin`) above C.
- Runs: B app 46558869549, B brouter 46558869546; C app 46559472182, C brouter 46559471547, C shared 46559471643;
  revert shared 46559485114 (no brouter or app run on the revert branch, as designed).
- C `shared-linux`, job 142342914163, attempt 1, success: the three control OK lines (log lines 177, 182, 187), the
  fetch's OK line naming fafdc9de2 and tree fa9f807a (227), the compile gate OK (265), `OK: all 1 classes ran` (293).
- Revert `shared-linux`, job 142342962132, attempt 1, failure as intended: the fetch names a82598b7c and tree 745a047d
  (225); the compile gate OK with 0 `e:` lines (278); `the proposed thresholds are the ones the report names[jvm]
  FAILED` (246), message "Expected <0.3> with absolute tolerance <0.0>, actual <0.25>." (301).
- Locally, before pushing: `:brouter:dependencies :app:dependencies` printed 14696 lines on B and on C, identical
  (`diff` empty). The three Android names match the map (`tools/shared-tests.py --android-source` on the file at the pin).
- C `shared-ios`, job 142342914534, attempt 1, success (simulator-checked): the controls OK (203, 208, 213); the fetch
  OK, fafdc9de2, tree fa9f807a (245); compile gate OK over five compile tasks, 0 `e:` lines (315);
  `OK on the iOS simulator: all 1 classes ran (shared/build/test-results/iosSimulatorArm64Test)` (365);
  `OK: all 1 classes ran` (376); `OK: the 3 mapped tests ran on the JVM and on the iOS simulator with the same results
  (JVM: 3 passed; iOS simulator: 3 passed)` (389).
- Revert `shared-ios`, job 142342962437, attempt 1, failure as intended (simulator-checked): the fetch names a82598b7c,
  tree 745a047d (245); compile gate OK, 0 `e:` lines (349); `the proposed thresholds are the ones the report
  names[iosSimulatorArm64] FAILED` (302) with "kotlin.AssertionError: Expected <0.3> with absolute tolerance <0.0>,
  actual <0.25>." (440); the same test FAILED on the JVM (284); the comparison prints OK with 1 failed and 2 passed on
  each (508).

## 7. Step 3: the completed report

### Branches and commits

- `app-shared-1`: 5ec0792 (this report, step 1), b5f326d (baseline B), b875956 (change C), a719bcb and cace444 (this
  report, interim), and the commit carrying this section. Every commit above C changes this file only.
- `app-shared-1-revert`: 566d2d2, above C, changing `shared/forager.pin` only. Never to merge. After its runs,
  `origin/app-shared-1`'s pin still names fafdc9de2 and tree fa9f807a (`git show origin/app-shared-1:shared/forager.pin`),
  and the revert differs from C in that one file (`git diff --stat`).

### Runs, all attempt 1, no rerun needed

| Commit | Workflow | Run | Jobs (conclusion) |
|---|---|---|---|
| B b5f326d | app | 46558869549 | app-klibs 142340842987, png-region 142340843234, app-framework 142340843290, app-bundle 142340843361 (all success) |
| B b5f326d | brouter | 46558869546 | jvm 142340842935, jvm-production 142340843307, ios-smoke 142340843399, ios-memory 142340843258 (all success) |
| C b875956 | app | 46559472182 | app-klibs 142342916428, png-region 142342916702, app-framework 142342916652, app-bundle 142342916809 (all success) |
| C b875956 | brouter | 46559471547 | jvm 142342914253, jvm-production 142342914297, ios-smoke 142342914395, ios-memory 142342913890 (all success) |
| C b875956 | shared | 46559471643 | shared-linux 142342914163, shared-ios 142342914534 (both success) |
| revert 566d2d2 | shared | 46559485114 | shared-linux 142342962132, shared-ios 142342962437 (both failure, as intended) |

No macOS job was cancelled for want of a runner. No brouter or app run started on the revert branch.

### The new gate lines, as printed (log line numbers from the job logs)

On C, `shared-ios` 142342914534, simulator-checked:
- 203 `OK: the control: a pin with a wrong tree was refused (exit 1) and left no folder`, after its `REFUSED: shared/
  at fafdc9de2... is tree fa9f807a..., pinned e3bb1fb0...` (202).
- 208 `OK: the control: a folder fetched for another pin was refused and replaced; it now holds tree
  e3bb1fb03b626296bb543e577f3063d63d29dac5`.
- 213 `OK: the control: a folder fetched for another pin was refused and removed when the new pin's fetch failed (exit
  1), and nothing was left`.
- 245 `OK: /Users/runner/work/Forager-iOS/Forager-iOS/shared/build/fetched/shared holds shared/ of
  https://github.com/slayer8366/Forager.git at fafdc9de221cc5fde409597ed53e96b9b34dbdc6, tree
  fa9f807a739a10e87a3393d764fea3f2ea340a48, read back from disk (2 files); fetched`.
- 315 `OK: 0 lines match '^e: ', and these tasks ran: :shared:compileKotlinJvm :shared:compileKotlinIosArm64
  :shared:compileKotlinIosSimulatorArm64 :shared:compileTestKotlinJvm :shared:compileTestKotlinIosSimulatorArm64`.
- 364 `...SoilMoistureScaleTest: on the iOS simulator, 3 test cases, 3 ran, 0 skipped, 0 failed (...)`; 365
  `OK on the iOS simulator: all 1 classes ran (shared/build/test-results/iosSimulatorArm64Test)`.
- 375 `...SoilMoistureScaleTest: 3 test cases, 3 ran, 0 failed (...)`; 376 `OK: all 1 classes ran`.
- 389 `OK: the 3 mapped tests ran on the JVM and on the iOS simulator with the same results (JVM: 3 passed; iOS
  simulator: 3 passed)`.

On C, `shared-linux` 142342914163: the same three control lines (177, 182, 187), the fetch line (227), `OK: 0 lines
match '^e: ', and these tasks ran: :shared:compileKotlinJvm :shared:compileKotlinIosArm64
:shared:compileKotlinIosSimulatorArm64` (265), `OK: all 1 classes ran` (293).

The test case names in the XML carry the Kotlin plugin's target suffix (`[jvm]`, `[iosSimulatorArm64]`), which
`tools/shared-tests.py` removes before comparing; seen locally first, and on the runner in both folders.

### The planted change

On the revert, `shared-ios` 142342962437 (simulator-checked): the fetch names a82598b7c70ce649d22e9dcaafb8465c219e6d0c
and tree 745a047d07b3708f981898deefc7be16ff13fe95 (245); the compile gate prints OK with 0 `e:` lines over the same
five compile tasks (349), so the build compiled; then
`com.zynergylabs.forager.app.domain.SoilMoistureScaleTest.the proposed thresholds are the ones the report
names[iosSimulatorArm64] FAILED` (302), `> Task :shared:iosSimulatorArm64Test FAILED` (305), message
`kotlin.AssertionError: Expected <0.3> with absolute tolerance <0.0>, actual <0.25>.` (440). The JVM: the same test
FAILED (284), `java.lang.AssertionError: Expected <0.3> ...` (373). The other two tests pass on both, since they read
the constants. The comparison: `OK: the 3 mapped tests ran on the JVM and on the iOS simulator with the same results
(JVM: 1 failed, 2 passed; iOS simulator: 1 failed, 2 passed)` (508). This failure is the one this pin causes: the
message names 0.25, Forager a82598b7c's value, and no other edit is in the revert. `shared-linux` 142342962132: the
same JVM failure (246, message at 301) and a compile gate OK (278).

How the plant was made, since the file is fetched: the pin names Forager's own planted commit on
`shared-soil-moisture-revert`, whose only change from fafdc9de2 is `WET_FROM_M3M3` 0.30 to 0.25; it went through the
same fetch and tree check as the real pin.

### Baseline against change: everything that ran before

Read by `extract.py` (scratch) from each job's log, comparing gate lines and the JUnit test case lists:
- **Engine.** `jvm`: `TOTAL: tests 262, failures 0, errors 0, skipped 0 in 116 files` on B (1715) and C (1715), the 262
  case names identical, gate lines identical apart from build durations. `jvm-production`: `TOTAL: tests 3 ... in 2
  files` and `OK: all 2 classes ran` on both (434, 552), cases identical. `ios-smoke`: `TOTAL: tests 61 ... in 30
  files` (B 562, C 565), `OK on the iOS simulator: all 25 classes ran` (B 2228, C 2231), `TOTAL: tests 7 ... in 2
  files` and `OK: all 2 classes ran` (B 2364 and 2367, C 2367 and 2370), 68 case names identical, `w:` lines identical,
  0 `e:` lines on both. `ios-memory`: `TOTAL` 3, 1 and 1 (B 475, 558, 667; C 476, 560, 670), `OK on the iOS simulator:
  all 3 classes ran (.../ios-memory-groups)` and `all 1 classes ran (.../ios-r-fallback)` (B 739, 741; C 742, 744),
  five case names identical. All simulator-checked.
- **One difference in the engine's task lists:** with `:shared` in the build, the engine's simulator test invocations
  also run `> Task :shared:serializeSwiftPMDependenciesMetadataForLockFiles` (ios-smoke C line 507; three times in
  ios-memory C, twice `UP-TO-DATE`), beside the `:app:` and `:brouter:` tasks of the same name that B already runs.
  It is the Kotlin plugin's own task, run for every project of the build; it is not the fetch (no fetch line appears in
  any engine or app log) and changes no count. This is the only line by which the engine's task list differs (`diff`
  of the `> Task` lines of ios-smoke B and C).
- **App.** `app-klibs` and `app-framework`: gate lines identical apart from build durations. `app-bundle` B 142340843361
  against C 142342916809: every OK, FAIL, PASS and A1/A2 gate line identical in text: `OK: the selected Xcode is Xcode
  26.2` (C 179), the bundle line (1387), the control's `png-region: FAIL: 98/2530188 ...` and its OK (2213, 2214), `OK:
  the app printed 'A1: first frame drawn'` (2253), the E0218A PASS and OK (2284, 2285), the symbol gate (2312), `OK:
  the app printed 'A2: style loaded' (a2-local launch)` (2545), the 0000FF PASS and OK (2587, 2588), the E0218A check
  failing as intended and its OK (2608, 2609), `OK: no 'A2: map failed' line ...` (2634). Two kinds of difference,
  neither a gate: the before-launch screenshot's top-three colour counts (the simulator's home screen, printed, not
  gated), and two more stdout lines (`A2: resource requests seen by the interceptor: 0`, `A2: map idle`) caught in the
  printed copy of the app's output on C, which depends on when it is printed.
- **Dependency resolution** of `:brouter` and `:app`: identical B against C locally (14696 lines of
  `gradle -q :brouter:dependencies :app:dependencies`, `diff` empty). Not re-checked in CI.

### The mapping file

`shared/test-map.tsv`:

| Android (Forager, `SoilMoistureScaleTest`) | Here (`SoilMoistureScaleTest`, same package) |
|---|---|
| `below the dry threshold is Dry, and the threshold itself is Moist` | `below the dry threshold is Dry and the threshold itself is Moist` |
| `below the wet threshold is Moist, and the threshold itself and above is Wet` | `below the wet threshold is Moist and the threshold itself and above is Wet` |
| `the proposed thresholds are the ones the report names` | `the proposed thresholds are the ones the report names` |

Checked locally with `--android-source` on the Android file at fafdc9de2: `the map's 3 Android names are exactly the
@Test names in ...`. CI checks only the side here.

### Predictions scored

All the predicted lines appeared, with these differences: the fetch line ends `; fetched` (or `; present, not fetched
again`), words added while building; the compile gate on macOS names five tasks, not three; the stale-folder check
also requires a stamp naming the pin (below). The revert's message was predicted in substance and matched.

### What this does not show

- Nothing ran on an iPhone. Every iOS result here is simulator-checked; `iosArm64` was compiled to a klib, never linked
  or run.
- The app does not use the shared code. Nothing depends on `:shared`; the app's screens do not show the soil moisture
  scale.
- One file with no arithmetic beyond comparisons and a subtraction in its tests says nothing about trigonometry or
  number formatting across platforms.
- The Android tests and the copies here can drift: CI does not read Forager's Android test file, so a changed Android
  test with an unchanged copy fails nothing here (RECORD -234 names this).
- The fetch's proof rests on git's SHA-1 object ids; an empty folder inside the fetched folder is invisible to it.

### Disclosures, final

**Confirmed against inferred.** Confirmed from job logs: every line quoted in this section. Confirmed locally: the
fetch with git's credential helper and askpass removed (`env -u GIT_ASKPASS GIT_CONFIG_COUNT=0`), through this
container's proxy, including the controls, a folder edited after fetching (refused and fetched again), a commit
that does not exist (`not our ref`, exit 1, nothing left), and dependency resolution. On the runners the workflow
configures no credential for the fetch, and the script's git runs in a repository of its own with `credential.helper`
empty; that the checkout action's stored token did not reach it is inferred, not proved.

**Could not determine.** Whether this container's proxy adds a credential for github.com. Why the Kotlin plugin
runs a SwiftPM metadata task for every project during a test invocation of one; its effect here is one extra task
line and no change in counts.

**Premises that were wrong.**
- My own design in section 2 said a folder already present is kept when its tree matches the pin. Testing it locally
  showed that a pin with a different commit but the same tree (a mistyped or nonexistent commit) was then accepted
  without the commit ever being fetched. The script now also writes `<dest>.fetched-pin` after a fetch passes, beside
  the folder and outside its tree, and keeps a present folder only if that stamp names the whole pin. Seen locally:
  such a pin is refused, the folder removed, and the fetch fails on the missing commit, leaving nothing.
- Section 2 predicted the XML names would equal the function names; they carry a target suffix, handled by the script.
- None in the dispatch.

**Decided beyond scope.**
- `brouter.yml`'s `paths-ignore` gained `shared/src/**`, `shared/forager.pin`, `shared/test-map.tsv` and
  `.github/workflows/shared.yml`, so the revert ran no engine job, as the dispatch asked "if you can".
- `tools/compile-gate.sh`, a small new script for the `e:` gate, rather than an inline step.
- The controls run in both jobs; the macOS job also runs the JVM tests, so the comparison needs no new action.
- The Xcode for `shared-ios` is 26.0.1, as `brouter.yml`'s simulator jobs, not 26.2 as `app.yml`.
- `shared.yml` has no branch list, so it runs on any branch whose push touches its paths.
- One read of slayer8366/Forager's API (run 46505100149) and its repository record, both GET.
