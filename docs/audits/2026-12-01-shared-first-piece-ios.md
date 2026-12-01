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
