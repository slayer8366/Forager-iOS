# The first piece's seven should-fix items, then the second shared piece, on iOS: report

Dispatch: `docs/dispatches/2026-12-01-shared-second-piece-ios.md` on `records-after-236` (read with `git show
origin/records-after-236:...` on 2026-12-01), under RECORD -238. Branch `app-shared-2`, cut from `origin/app` at
5ca09b8. Coder session (Linden Caliper), 2026-12-01, working in a clone on the owner's Linux desktop. Every iOS result
in this file is "simulator-checked", never "checked". Local results are "run locally on Linux at commit X"; they never
stand in for the CI run matched to a pushed commit.

This session carries out **Part A only** (S1 to S7). Part B (NavigationWords) waits for the Forager half's report and
is not started here.

This is the first report, committed and pushed before any build file changes. Sections 1 to 6 are written before the
build files are committed. Later sections complete it; nothing in sections 1 to 6 is rewritten after building, only
corrected by an appended note.

## The owner's word, as the dispatch quotes it

"Start with the should-fix items and second shared piece" (2026-12-01). Asked which file is the second piece:
"NavigationWords (Recommended)". Earlier, in force: "Pin file plus fetch script (Recommended)"; "Keep going on the
port and cascade the branches so we can cleanly merge"; and "Go ahead and merge", under which `app-shared-1` was merged
into `app` at 5ca09b8.

## 1. Premises checked

- **The base.** `git rev-parse origin/app` printed 5ca09b862d457236b577da025cd69622a2813911 after `git fetch origin`,
  the commit the dispatch names; its message is the merge of `app-shared-1` at 0dd776a. No `app-shared-2` existed on
  the remote (`git ls-remote origin 'refs/heads/app-shared-2*'` printed nothing). The branch was cut there and pushed
  at its base before anything else (`git ls-remote` then printed 5ca09b8 for it). Read.
- **Today's pin.** `shared/forager.pin` at 5ca09b8: commit fafdc9de221cc5fde409597ed53e96b9b34dbdc6, path `shared`,
  tree fa9f807a739a10e87a3393d764fea3f2ea340a48. Read.
- **The review's seven items** (`docs/audits/2026-12-01-shared-first-piece-ios-review.md`, lines 116 to 120 (S1), 157
  (S2), 167 (S3), 233 (S4), 304 (S5), 327 (S6), 354 (S7), and the table at 588 to 598). Read, each in its own words.
  Each premise the review states was re-checked against the files at 5ca09b8:
  - S1: `app.yml` runs only on its branch list (line 19: `app, app-kotlin, app-a2-1, app-a2-2, app-shared-1`) and its
    `paths` (lines 20 to 30), which hold no `shared/` entry. `brouter.yml` ignores `shared/src/**`,
    `shared/forager.pin`, `shared/test-map.tsv` and `shared.yml` (lines 25 to 28). Read. **`app-shared-2` is not in
    `app.yml`'s branch list**, so `app.yml` runs on this branch only once it is added (the baseline below).
  - S2: `tools/fetch-shared.sh` refuses on a tree id that git computes with `git add -A -f` (`disk_tree`, lines 56
    to 63); git never adds a path with a `.git` component, so such a path is invisible to it. Read; the review ran
    it.
  - S3: `shared/build.gradle.kts` line 51 adds the fetched folder with `kotlin.srcDir(...)`, which adds to the source
    set's default folders. Read.
  - S4: the stamp check is line 73 (`[ "$had" = "$want_stamp" ]`) with its message at 80; the commit check is line
    94. The three controls of `tools/fetch-shared-controls.sh` exercise neither alone. Read.
  - S5: `tools/shared-tests.py` has `--android-source`, and `shared.yml` (lines 111 to 115) does not pass it. Read.
  - S6: `tools/shared-tests.py` line 87, `same = got["jvm"] == got["ios"] and got["jvm"] != "missing"`, so the same
    failure or the same skip on both sides is OK. Read.
  - S7: the Linux gate names three tasks (`shared.yml` lines 54 and 55); the macOS gate names five (93 to 95). Read.
- **The Android test file.** Forager at fafdc9de2 has
  `app/src/test/java/com/zynergylabs/forager/app/domain/SoilMoistureScaleTest.kt` (`git ls-tree -r`), in the same
  commit as the pinned `shared/`. Read.
- **What the engine's and the app's workflows build.** Every `./gradlew` line in `brouter.yml` names `:brouter` tasks
  only (lines 52, 57, 132, 140, 151, 175, 215, 219, 228, 249, 266, 312); `app.yml` names `:app` tasks only (69, 106,
  and the Xcode build's `embedAndSignAppleFrameworkForXcode`). No `*.kts` outside `shared/` names `:shared` except
  `settings.gradle.kts:24`, the `include` line (`grep` over every `*.kts`). Read.
- **No annotated tag in Forager.** `git ls-remote --tags` lists four `backup/...` tags and no peeled `^{}` line, so
  all four are lightweight. Read. This matters to S4's commit-only control below.
- **`efbe5bf`**, the commit the review proposed for the stamp control: its `shared/` is tree fa9f807a, the pinned
  tree (`git rev-parse efbe5bf:shared`). Read. Not used, for the reason given under S4.
- **The local toolchain.** `source /home/brandon/Zynergy/Labs/iOS/env.sh` gives Temurin 21.0.13 (`java -version`);
  the Linux job's Gradle command at 5ca09b8 runs green here (`OK` fetch line, nine tasks executed). Run locally on
  Linux at 5ca09b8.

## 2. The designs

### S1: a push that changes only `shared/` runs every workflow whose result it could change

- `app.yml`'s `paths` gains `shared/**` and `tools/fetch-shared.sh`. The app is the planned user of `:shared`; once it
  depends on it, the pin, the module's build script and the fetch script all change what the app compiles.
  `tools/fetch-shared.sh` is beyond the dispatch's words (it says `shared/`), listed under "decided beyond scope".
- **`brouter.yml` does not need it today, and why.** Its jobs build only `:brouter` tasks (section 1), and `:brouter`
  does not depend on `:shared`, so a pin move cannot change any engine result. It would need it the day the engine's
  build depends on `:shared`. Its ignore lines stay; it still runs on `shared/build.gradle.kts` and on
  `tools/fetch-shared.sh`, which it never ignored.
- **The gate, `tools/shared-reach.py <root>`** (Linux job): fails unless `app.yml`'s push `paths` list both entries
  and it has no `paths-ignore`; and, while `brouter.yml` ignores any path under `shared/`, fails if
  `brouter/build.gradle.kts` or the root `build.gradle.kts` names `":shared"` or `projects.shared`. So the "today"
  answer for `brouter.yml` is enforced, not only stated.
- **Its controls** (in `tools/shared-gate-controls.sh`): a copy of the tree with `app.yml`'s `shared/**` line
  removed; a copy with `brouter/build.gradle.kts` depending on `project(":shared")`. Each must exit 1 with its FAIL
  line.
- **GitHub's own reading, once.** After the change, one commit that changes only a comment line in
  `shared/forager.pin` must start `app` and `shared` runs and no `brouter` run. The text check above cannot show how
  GitHub evaluates the globs; this does.

### S2: a path named `.git` inside the fetched folder fails the fetch

- `tools/fetch-shared.sh` gains `git_path <folder>`, the first path under it named `.git` in any case
  (`find -iname .git`, since git on macOS also skips `.GIT`), read through `sed -n 1p` so `pipefail` never sees a
  broken pipe. A folder already present that holds one is refused like a wrong tree ("REFUSED the folder at ...: it
  holds ..., a path named .git, which git's tree id cannot see; removing it"), removed and fetched again. The staged
  files and the moved files are checked again; either holding one is REFUSED and exits 1.
- The header's claim that `<dest>` holds "exactly that folder's files" now says an empty folder is not seen.
- **Its control, control 6:** fetch the real pin, put `src/commonMain/kotlin/.git/Planted.kt` inside, run the fetch
  again: it must print the `.git` refusal, fetch again, and a third run must say "present, not fetched again" with no
  `.git` path left.

### S3: `:shared` compiles only what the pin proves

- `shared/build.gradle.kts` gains a task `checkOwnSources`, never up to date, on which `fetchForagerShared` depends,
  so it runs in every build that compiles the module (every compilation includes `commonMain`, whose source folder is
  built by the fetch). It refuses any file under `shared/src/` that is not under the folder of one of the module's
  test source sets (the `kotlin.sourceSets` whose names end in `Test`), with `REFUSED: N file(s) under shared/src
  outside the test source sets' folders (...): <paths>`, and otherwise prints `OK: shared/src holds N files, all under
  test source sets' folders; ...`.
- I found no reason a file there must be allowed: today `shared/src/` holds the one test copy.
- **Its control, `tools/shared-own-sources-control.sh`** (Linux job, after the real build): puts a valid Kotlin file
  in `shared/src/commonMain/kotlin/...`, runs `:shared:compileKotlinJvm`, and passes only if Gradle fails, the REFUSED
  line names the file, and `> Task :shared:compileKotlinJvm` never ran. The file is valid Kotlin, so a red build there
  cannot be a compile error. It is removed on exit.

### S4: the stamp check and the commit check, each with a control of its own

- **Control 4, stamp only:** a folder fetched for commit A, then a pin naming commit B whose folder is the same tree.
  Only the stamp can refuse it; it must, and B must then be fetched.
- **Control 5, commit only:** a pin whose `commit=` is an annotated tag's id (40 hex characters, so the format check
  accepts it), the tag on a commit whose folder is the pinned tree. `FETCH_HEAD` is then the tag, `FETCH_HEAD^{commit}`
  the commit, and `FETCH_HEAD:shared` still the pinned tree, so only line 94 can refuse it. It must, leaving no folder.
- **Both use a repository the controls script makes in its work folder** (two commits with the same `shared/` tree,
  and an annotated tag), fetched over `file://` through git's upload-pack as a remote is. Why not Forager efbe5bf, as
  the review proposed: Forager has no annotated tag (section 1), so control 5 needs a made repository anyway; and a
  control 4 on efbe5bf works only while the pin's tree is fafdc9de2's, so it would stop being stamp-only the day Part B
  moves the pin. No Forager commit is needed either way.
- **"Each turning the controls red": `tools/fetch-shared-mutations.sh`** (Linux job). For each of three mutations it
  copies the fetch script and the controls into a folder of its own, applies one exact text edit (which must occur
  exactly once, or the mutation is FAIL, since a mutation that did not apply cannot show a control biting), prints the
  `diff`, runs the six controls against the copy, and passes only if the controls exit 1 with a FAIL line in the
  section of the control named for it: the stamp test removed (control 4), the commit check removed (control 5), the
  present-folder `.git` check removed (control 6, S2's). The copies are made fresh from the real script; nothing is
  restored from git.

### S5: CI reads the map's Android names from Forager at the pinned commit

- **`tools/fetch-android-tests.sh <pin> <map> <dest>`:** fetches the pinned commit (depth 1, no blobs), refuses unless
  `FETCH_HEAD^{commit}` is the pinned commit, and for each `android_class` in the map writes the file at
  `app/src/test/java/<package path>/<Class>.kt` (or `app/src/test/kotlin/...`) to `<dest>/<class>.kt`. A class at
  neither path is FAILED.
- **`tools/android-test-names.py <map> <dir>`:** per class, the file must declare its package and class; every `@Test`
  annotation must yield a name (backticked or plain; arguments such as `@Test(expected = ...)`, other annotations and
  comments between `@Test` and `fun` are read), and the count of names read must equal the count of `@Test`
  annotations, so a test the pattern cannot read is a FAIL, not a test passed unseen. Then the map's Android names for
  that class must be exactly the names read: a name in the map and not in the file fails (the dispatch's finish line),
  and an `@Test` in the file and not in the map fails too (so a test Forager adds is not missed; beyond the dispatch's
  words, listed below). Names only, never bodies.
- Checked on every Android test file in Forager at `pre-main` (1026 files): with the pattern as committed, one file's
  count differs, `photo/FileProviderCacheReset.kt`, whose only `@Test` is in a comment ("every `@Test` method"); that
  is a FAIL, which fails closed, and the file is not a mapped class. Run locally.
- **Its controls** (in `tools/shared-gate-controls.sh`): the map with one Android name misspelt (one character added)
  must FAIL naming that row; the map with one Android class misspelt must FAIL with "no Android test file".

### S6: the comparison prints OK only when both sides ran and passed

- `tools/shared-tests.py`: a row passes only if its test `passed` on the JVM and on the simulator. Anything else
  (failed or skipped on both, different, or missing) prints the row with `<- not passed on both sides` and a line
  `FAIL: <class> / <test>: JVM <outcome>, iOS simulator <outcome>; both must have passed`. The OK line becomes
  `OK: the N mapped tests ran and passed on the JVM and on the iOS simulator (...)`.
- **Its controls** (in `tools/shared-gate-controls.sh`), on JUnit XML written for the map's classes with the target
  suffixes the plugin adds: the first row failed on both sides (a red build) must FAIL; skipped on both sides must
  FAIL; and a positive control, every row passed on both, must print OK (so the S6 controls cannot pass on a script
  that refuses everything).

### S7: the Linux compile gate names the test compile

- The `shared-linux` job gets `LINUX_COMPILE_TASKS`, the three main compiles plus `:shared:compileTestKotlinJvm`,
  read by the gate step and by its control.
- **Its controls** (in `tools/shared-gate-controls.sh`), on copies of that run's own log: the test compile's header
  marked `UP-TO-DATE` must FAIL "did not run here"; the header removed must FAIL "no header".

### Wiring in `shared.yml`

`shared-linux`, in order: the six fetch controls; the mutations; S1's gate; S5's fetch and gate; the build; the compile
gate (S7); the JVM class gate; S3's control; the controls of the S1, S5, S6 and S7 gates. `shared-ios`: the six fetch
controls; the build; its gates as before, the comparison now S6's. Every step after the first gets
`if: ${{ !cancelled() }}`, the build steps included (they had none), so one red step does not hide the others' lines.
That runs more, never less; no step is removed or made non-fatal. `shared.yml`'s `paths` gain the new scripts and the
files `shared-reach.py` reads (`app.yml`, `brouter.yml`, `brouter/build.gradle.kts`).

### Commits and runs

1. **R**, this report (`docs/**` only: no workflow runs).
2. **B, the baseline:** `app-shared-2` added to `app.yml`'s branch list, and one comment line each in `brouter.yml`
   and `shared.yml` (the touch A2-2 and the first piece used). Nothing the build reads changes. Runs `app`, `brouter`
   and `shared`: the baseline run ids.
3. **T, the controls over stubs:** every new control, the mutation runner, the gate wiring and S5's fetch, with the
   fixes absent: `fetch-shared.sh`, `shared-tests.py`, `shared/build.gradle.kts` and `app.yml`'s paths as at B;
   `LINUX_COMPILE_TASKS` without the test compile; `android-test-names.py` a stub that prints `STUB` and exits 0.
   `shared-reach.py` is the real gate, so it meets the real `app.yml`. The `shared` run must be red, each control for
   its own reason (predicted below). `brouter` also runs (the `tools/` change); `app` does not (its paths at B do not
   match).
4. **C, the change:** the fixes. Runs `app` (its own file changed), `brouter` (`tools/`, `shared/build.gradle.kts`)
   and `shared`.
5. **P:** one comment line in `shared/forager.pin`, nothing else. Must run `app` and `shared` and not `brouter`.
6. This report completed.

## 3. Predictions, written before building

Line texts are abridged where they carry a run's own path; the run's log line numbers are added after.

**B.** All three workflows green with the counts and gate lines of the first piece's change run (its report, section
7): the engine's jvm 262 in 116, jvm-production 3, ios-smoke 61 and 7 in 32, ios-memory 3, 1 and 1; `app-bundle`'s A1
and A2-2 lines (`OK: the app printed 'A1: first frame drawn'`, the E0218A PASS and OK, `OK: the app printed 'A2: style
loaded' (a2-local launch)`, the 0000FF PASS and OK, the E0218A check failing as intended and its OK, `OK: no 'A2: map
failed' line ...`); `shared` with its three control OK lines, the fetch OK (2 files), the compile gates OK (three tasks
on Linux, five on macOS), `OK: all 1 classes ran`, and the comparison's old line `OK: the 3 mapped tests ran on the JVM
and on the iOS simulator with the same results (JVM: 3 passed; iOS simulator: 3 passed)`.

**T, `shared-linux` red, by step:**
- fetch controls: controls 1 to 5 OK; control 6 `FAIL: the control: a folder holding a path named .git was kept (exit
  0; then: OK: ... present, not fetched again; left: .../src/commonMain/kotlin/.git)`. Step red.
- mutations: the stamp and commit mutations OK (their checks exist at T); `FAIL: mutation 'present-folder .git check
  removed' did not apply` (the text is not in the script at T). Step red.
- S1's gate: `FAIL: app.yml: push paths do not list 'shared/**', ...` and the same for `tools/fetch-shared.sh`. Red.
- S5: the fetch OK; the stub prints `STUB` and exits 0. Green, which is why it is a stub.
- the build, the compile gate (three tasks), the JVM class gate: green.
- S3's control: `FAIL: the control: a file in this repository's shared/src/commonMain was not refused as it must be
  (Gradle exit 0; refusal line: absent; compile task ran: 1)`. Red.
- the gate controls: S1 (a) `FAIL: the control could not be planted` (`app.yml` has no `shared/**` line to remove at
  T; red for that reason, not the gate's); S1 (b) OK (the real gate refuses the engine naming `:shared`); S5 (a) and
  (b) FAIL (the stub refuses nothing); S6 positive FAIL (the old OK line does not say "ran and passed"); S6 (a) and (b)
  FAIL (the old script prints OK); S7 (a) and (b) FAIL (the old task list does not name the test compile). Red.

**T, `shared-ios`:** control 6 FAIL as above, so the controls step red; the build and its gates green, with the old
comparison line. **T, `brouter`:** green, counts as B.

**C, all green.** New lines:
- `shared-linux` and `shared-ios`: six `OK: the control: ...` lines, of which the new three: `... a folder fetched for
  commit A was refused by its stamp alone for commit B, whose folder is the same tree, and B was fetched`; `... a pin
  naming a tag, not a commit, was refused by the commit check (exit 1) and left no folder`, after `REFUSED: fetched
  commit <A> from file://..., pinned <tag>`; `... a folder holding a path named .git was refused and fetched again; no
  .git path is left`, after `REFUSED the folder at ...: it holds .../src/commonMain/kotlin/.git, a path named .git,
  ...`.
- `shared-linux`: three `OK: mutation '...' turned the controls red (exit 1) at control N: FAIL: the control: ...`
  lines (N = 4, 5, 6), each after its one-line `diff`, then `OK: each of the 3 mutations turned its control red`.
- `shared-linux`: S1 `OK: a push changing only shared/** runs app.yml; brouter.yml ignores parts of shared/ and the
  engine's build does not name :shared`; S5 `OK: the map's 3 Android names in 1 classes are exactly the @Test names of
  those classes in Forager at fafdc9de221cc5fde409597ed53e96b9b34dbdc6`.
- both jobs: `OK: shared/src holds 1 files, all under test source sets' folders; no main source of this repository's
  own`, before the fetch's OK line (2 files).
- `shared-linux`: `OK: 0 lines match '^e: ', and these tasks ran: :shared:compileKotlinJvm :shared:compileKotlinIosArm64
  :shared:compileKotlinIosSimulatorArm64 :shared:compileTestKotlinJvm`.
- `shared-linux`: S3's control `REFUSED: 1 file(s) under shared/src outside the test source sets' folders (...):
  src/commonMain/kotlin/com/zynergylabs/forager/app/domain/PlantedByControl.kt. ...` then `OK: the control: a file in
  this repository's shared/src/commonMain was refused (Gradle exit 1) and :shared:compileKotlinJvm did not run`.
- `shared-linux`: eight `OK: the control '...' was refused (exit 1): FAIL: ...` lines and the positive control's OK
  line, then `OK: every control of the S1, S5, S6 and S7 gates behaved`. The red lines quoted inside them: `FAIL:
  app.yml: push paths do not list 'shared/**', ...`; `FAIL: brouter/build.gradle.kts:<n> names :shared while
  brouter.yml ignores [...]`; `FAIL: .../s5a.tsv:3: ... / below the dry threshold is Dry, and the threshold itself is
  Moistx is not an @Test ...` (the one-character misspelling is appended to the name); `FAIL: ...SoilMoistureScaleTestx:
  no Android test file ...`; `FAIL: ... / below the dry threshold is Dry and the threshold itself is Moist: JVM failed,
  iOS simulator failed; both must have passed` and the same with `skipped`; `FAIL: :shared:compileTestKotlinJvm did
  not run here: '> Task :shared:compileTestKotlinJvm UP-TO-DATE'`; `FAIL: no header for :shared:compileTestKotlinJvm
  in ...`.
- `shared-ios`: `OK: the 3 mapped tests ran and passed on the JVM and on the iOS simulator (JVM: 3 passed; iOS
  simulator: 3 passed)`.
- **Unchanged B against C:** the engine's counts and gate lines as above; `app-bundle`'s A1 and A2-2 lines, same text.
  The engine's and the app's task lists may gain `:shared:checkOwnSources`? No: the fetch is not on their graphs (the
  first piece's review, section 4: no fetch line in any engine or app log), and the new task hangs from the fetch.
  Predicted: no `checkOwnSources` line in any engine or app log.
- **Dependency resolution** of `:brouter` and `:app`: identical at B and C (`gradle -q :brouter:dependencies
  :app:dependencies`, run locally).

**P:** runs `app` and `shared` for P's commit, no `brouter` run; both green with C's lines.

## 4. Stops considered

- **A version change:** none. No line of `gradle/libs.versions.toml` changes; the new task uses Gradle's own API.
- **The engine's or the app's dependency resolution:** not expected to change (nothing depends on `:shared`); checked
  locally at B and C before C is pushed. If it changes, stop.
- **A new outside service:** none. S5 fetches from GitHub, already read by the fetch; S4's controls use a local
  repository over `file://`.
- **S3, a file that must be allowed:** none found.

## 5. Disclosures (before building)

### Confirmed against inferred

- Confirmed by reading: every premise in section 1, with its file and line or command.
- Run locally on Linux, on the working tree that will become C (uncommitted when run): every gate and control of the
  Linux job, in the job's order, all OK; the three mutations each turning only their own control red; the S3 control
  red with the check unwired (Gradle exit 0, the planted file compiled, 0 `e:` lines) and green with it; the S1 gate
  red on today's `app.yml`; the S5 checker red on a misspelt name.
- Inferred, to be shown by the runs: that `file://` fetches and `find -iname` behave the same on the macOS runner;
  that GitHub starts `app` and not `brouter` on a pin-only push (P).

### Could not determine

- Nothing yet.

### Premises that were wrong

- None in the dispatch. One of my own, found while building: control 4's first pattern assumed the repository URL
  held no space; the mutation runner's folders had spaces in their names, and control 4 then failed under every
  mutation, not only its own. Caught because a mutation of the commit check cannot touch the stamp. The folders are
  now named by control number and the pattern no longer depends on spaces; rerun with a work folder whose name holds a
  space, each mutation turns only its own control red.
- A second, in the S5 pattern: the first version read no name for `@Test(expected = ...)` or for a comment between
  `@Test` and `fun` (15 of 1026 Forager test files counted differently). Widened; one file remains, for the reason in
  section 2.

### Decided beyond scope

- `tools/fetch-shared.sh` in `app.yml`'s paths, beside `shared/**`.
- S1's gate in CI and the observed pin-only push P, beyond a sentence on `brouter.yml`.
- S5 fails on an Android `@Test` that the map lacks, not only on a mapped name the file lacks.
- S4's controls on a repository made in the controls' work folder rather than on Forager efbe5bf; S4's mutation
  runner in CI.
- `if: ${{ !cancelled() }}` on both jobs' build steps.
- The tests-first commit T, which spends one more `shared` and `brouter` run.

## 6. What this does not show

- Nothing ran on an iPhone. Every iOS result is simulator-checked; `iosArm64` is compiled to a klib, never linked or
  run.
- The app's screens do not use the shared code. Nothing depends on `:shared`.
- The iOS test copies can still drift from the Android tests in ways S5 does not catch: it checks names, not
  assertions.
- The fetch's proof still rests on git's SHA-1 object ids, and an empty folder inside the fetched folder is still
  invisible to it.

## 7. Part A completed

### Commits on `app-shared-2`

| Commit | What | Files |
|---|---|---|
| f10c5e7 | R, the first report (sections 1 to 6) | this file |
| 0172f0a | B, the baseline | `app.yml` (branch list), one comment line in `brouter.yml` and `shared.yml` |
| 7c07e74 | T, the controls over stubs | `shared.yml`, `fetch-shared-controls.sh`, six new `tools/` files (`android-test-names.py` a stub) |
| 7df106a | C, the seven items | `app.yml`, `brouter.yml`, `shared.yml`, `shared/build.gradle.kts`, `fetch-shared.sh`, `shared-tests.py`, the real `android-test-names.py` |
| 891a9e8 | P, one comment line in `shared/forager.pin` | `shared/forager.pin` only |

No `-revert` branch was needed for Part A. The pin still names fafdc9de2 and tree fa9f807a.

### Runs

| Commit | Workflow | Run, attempt | Jobs (conclusion) |
|---|---|---|---|
| B 0172f0a | app | 46823644125, 1 | app-bundle 143263241680, app-framework 143263241985, png-region 143263242085, app-klibs 143263242226 (all success) |
| B 0172f0a | brouter | 46823644072, 1 | ios-memory 143263241830, ios-smoke 143263242170, jvm-production 143263242178, jvm 143263242360 (all success) |
| B 0172f0a | shared | 46823644165, 1 | shared-ios 143263241764, shared-linux 143263242307 (both success) |
| T 7c07e74 | shared | 46823734318, 1 | shared-ios 143263549116, shared-linux 143263549400 (both failure, as intended) |
| T 7c07e74 | brouter | 46823734293, 1 then 2 | attempt 1: jvm 143263549018 and jvm-production 143263548493 failure from outside (below), ios-smoke 143263549017 and ios-memory 143263548954 success; attempt 2 (failed jobs rerun): jvm 143299820386 success (`TOTAL: tests 262 ... in 116 files`), jvm-production 143299820800 failure from outside again |
| C 7df106a | app | 46823786909, 1 | png-region 143263730861, app-framework 143263731245, app-klibs 143263731309, app-bundle 143263732211 (all success) |
| C 7df106a | brouter | 46823786964, 1 | ios-smoke 143263731398, jvm 143263731805, jvm-production 143263731814, ios-memory 143263731817 (all success) |
| C 7df106a | shared | 46823786920, 1 | shared-linux 143263731046, shared-ios 143263731319 (both success) |
| P 891a9e8 | app | 46823800404, 1 | app-klibs 143263777789, png-region 143263778076, app-framework 143263778197, app-bundle 143263778267 (all success) |
| P 891a9e8 | shared | 46823800465, 1 | shared-ios 143263777963, shared-linux 143263778509 (both success) |

No macOS job was cancelled for want of a runner. **T's brouter attempt 1** failed from outside the repository:
`jvm` could not configure the root project because Maven Central answered `Received status code 429 from server: Too
Many Requests` for the Kotlin Gradle plugin's POMs (job 143263549018, lines 187 to 216); `jvm-production` failed in
`:brouter:msunReference` on `curl: (22) The requested URL returned error: 503` (job 143263548493, lines 246 to 248).
T changes no file the engine's build reads. I reran the failed jobs with `rerun-failed-jobs` (a call beyond the
dispatch, which names the rerun for runner cancellations only). In attempt 2, `jvm` passed (262 in 116) and
`jvm-production` failed again from outside: Maven Central's `429 Too Many Requests` while configuring the root project
(job 143299820800, lines 192 to 221). That is two failed attempts on that job, so under the two-attempts rule I did not
rerun it a third time. T's brouter run is not part of the B against C comparison, and C's `jvm-production`
(143263731814) is green with B's lines. **T's brouter run therefore ends red from outside causes**, and is left so.

### Each item: its gate's line in the change run, and its control's red line

Line numbers are of the job logs; L is `shared-linux` 143263731046, M is `shared-ios` 143263731319 (simulator-checked),
both in C's run. "T" lines are from T's `shared-linux` 143263549400 and `shared-ios` 143263549116.

- **S1.** Gate: L 265 `OK: a push changing only shared/** runs app.yml; brouter.yml ignores parts of shared/ and the
  engine's build does not name :shared`. Controls: L 426 (red line 425) `FAIL: app.yml: push paths do not list
  'shared/**', so a push changing only it does not run the app`; L 433 (red line 432) `FAIL: brouter/build.gradle.kts:213
  names :shared while brouter.yml ignores ['shared/src/**', 'shared/forager.pin', 'shared/test-map.tsv']`. Before the
  fix, the gate on the real `app.yml`: T 244 and 245, the same two `app.yml` FAIL lines. **GitHub's own reading:** P,
  which changes one comment line of `shared/forager.pin` and nothing else, started `app` (46823800404) and `shared`
  (46823800465) and no `brouter` run; P's commit carries exactly those two Actions check suites (`gh api
  .../commits/<P>/check-suites`). B to T, by contrast, started no `app` run for T (its paths at B do not match).
  `brouter.yml` does not need `shared/**` today: its jobs build `:brouter` tasks only and `:brouter` does not depend on
  `:shared`, so a pin move cannot change an engine result; the S1 gate turns that into a failure the day it stops
  being true.
- **S2.** Control 6's refusal: L 200 `REFUSED the folder at .../c6/shared: it holds .../c6/shared/src/commonMain/kotlin/.git,
  a path named .git, which git's tree id cannot see; removing it`, then L 202 `OK: the control: a folder holding a path
  named .git was refused and fetched again; no .git path is left`; the same on M (225, 227). Red line: the mutation
  removing the present-folder check, L 248 `OK: mutation 'present-folder .git check removed' turned the controls red
  (exit 1) at control 6: FAIL: the control: a folder holding a path named .git was kept ...`. Before the fix: T 201 (and line
  226 of T's macOS job) `FAIL: the control: a folder holding a path named .git was kept (exit 0; ...)`.
- **S3.** Gate: L 323 and M 259 `OK: shared/src holds 1 files, all under test source sets' folders; no main source of
  this repository's own`, each before the fetch line. Control's red line: L 408 `> REFUSED: 1 file(s) under shared/src
  outside the test source sets' folders (appleTest, commonTest, iosArm64Test, iosSimulatorArm64Test, iosTest, jvmTest,
  nativeTest): src/commonMain/kotlin/com/zynergylabs/forager/app/domain/PlantedByControl.kt. ...`, then L 409 `OK: the
  control: ... was refused (Gradle exit 1) and :shared:compileKotlinJvm did not run`. Before the fix: T 383 `FAIL: the
  control: ... not refused as it must be (Gradle exit 0; refusal line: absent; compile task ran: 1)`, a build that
  compiled (T's Linux log holds 0 `e:` lines).
- **S4.** Controls: L 192 and 194 (stamp only: `REFUSED the folder at .../c4/shared: its files are the pinned tree, but
  it was fetched for '... <A> shared 08585692...', ...`; `OK: the control: a folder fetched for commit A was refused by
  its stamp alone for commit B, ...`); L 196 and 197 (commit only: `REFUSED: fetched commit 10e614eb... from
  file://..., pinned 860db3be...`, the tag's id; `OK: the control: a pin naming a tag, not a commit, was refused by the
  commit check (exit 1) and left no folder`); the same on M (217 to 222). Red lines, each mutation turning only its own
  control red: L 224 `OK: mutation 'stamp check removed' turned the controls red (exit 1) at control 4: FAIL: the
  control: a folder fetched for commit A was kept for commit B, or not replaced ...`; L 236 `OK: mutation 'commit check
  removed' turned the controls red (exit 1) at control 5: FAIL: the control: a pin naming a tag was not refused by the
  commit check (exit 0; folder present: yes)`; L 249 `OK: each of the 3 mutations turned its control red`. Each
  mutation's one-line `diff` is printed above its result (L 214 to 217, 226 to 229, 238 to 241).
- **S5.** Gate: L 278 `OK: the Android test files of 1 mapped classes fetched from https://github.com/slayer8366/Forager.git
  at fafdc9de221cc5fde409597ed53e96b9b34dbdc6` and L 282 `OK: the map's 3 Android names in 1 classes are exactly the
  @Test names of those classes in Forager at fafdc9de221cc5fde409597ed53e96b9b34dbdc6`. Controls' red lines: L 438
  `FAIL: .../s5a.tsv:3: ...SoilMoistureScaleTest / below the dry threshold is Dry, and the threshold itself is Moistx is
  not an @Test in Forager's file at fafdc9de2...` (and 439, the real name now missing from the map), L 440 the control's
  OK; L 445 `FAIL: ...SoilMoistureScaleTestx: no Android test file ...`, L 446 its OK. Before the fix (the stub): T 407
  and 410, both controls FAIL.
- **S6.** Gate: M 407 `OK: the 3 mapped tests ran and passed on the JVM and on the iOS simulator (JVM: 3 passed; iOS
  simulator: 3 passed)`. Controls' red lines: L 457 `FAIL: ...SoilMoistureScaleTest / below the dry threshold is Dry and
  the threshold itself is Moist: JVM failed, iOS simulator failed; both must have passed` (a red build), L 458 its OK;
  L 463, the same with `skipped`, L 464 its OK; the positive control L 451 and 452. Before the fix: T 416, 422 and 428,
  all three FAIL (the old script printed its old OK line).
- **S7.** Gate: L 366 `OK: 0 lines match '^e: ', and these tasks ran: :shared:compileKotlinJvm :shared:compileKotlinIosArm64
  :shared:compileKotlinIosSimulatorArm64 :shared:compileTestKotlinJvm`, with `> Task :shared:compileTestKotlinJvm` at L
  341. Controls' red lines: L 470 `FAIL: :shared:compileTestKotlinJvm did not run here: '> Task
  :shared:compileTestKotlinJvm UP-TO-DATE'`, L 472 its OK; L 478 `FAIL: no header for :shared:compileTestKotlinJvm in
  ...`, L 480 its OK; L 481 `OK: every control of the S1, S5, S6 and S7 gates behaved`. Before the fix (the old task
  list): T 435 and 442, both FAIL.

Every compile in C's and T's `shared` jobs had 0 `e:` lines (counted over each whole log), so no red above is a compile
error. The fetch, on L and M: `OK: ... holds shared/ of https://github.com/slayer8366/Forager.git at fafdc9de2..., tree
fa9f807a..., read back from disk (2 files); fetched` (L 326, M 262). Controls 1 to 3 as before (L 178, 183, 188; M 203,
208, 213). P's `shared-linux` 143263778509 prints the same four new gate lines (S1, S5, the mutations, the gate controls).

### Baseline against change: what ran before

- **The engine** (B against C, all simulator-checked where iOS): `jvm` `TOTAL: tests 262, failures 0, errors 0, skipped
  0 in 116 files` (B 1713, C 1715); `jvm-production` `TOTAL: tests 3 ... in 2 files` (436 on both) and `OK: all 2
  classes ran` (554 on both); `ios-smoke` `TOTAL: tests 61 ... in 30 files` (B 564, C 566), `OK on the iOS simulator:
  all 25 classes ran` (B 2230, C 2232), `TOTAL: tests 7 ... in 2 files` (B 2366, C 2368) and `OK: all 2 classes ran`
  (B 2369, C 2371); `ios-memory` `TOTAL` 3, 1 and 1 (B 478, 562, 672; C 477, 561, 671), `OK on the iOS simulator: all
  3 classes ran (.../ios-memory-groups)` and `all 1 classes ran (.../ios-r-fallback)` (B 744 and 746, C 743 and 745).
  In every job: the OK, FAIL, PASS and TOTAL lines identical in text apart from durations; the test case lists
  identical (262, 3, 68 and 5 names); 0 `e:` lines on both; the `w:` lines identical. No `checkOwnSources` or
  `fetchForagerShared` line in any engine log.
- **The app**, `app-bundle` B 143263241680 against C 143263732211: 68 gate and status lines each, identical in text
  except the before-launch screenshot's three most common colours (printed, not gated). A1's and A2-2's lines: `OK:
  the app printed 'A1: first frame drawn'` (B 2179, C 2226); `OK: the colour check passed on after.png (E0218A,
  tolerance 8, threshold 0.98)` (B 2211, C 2258); `OK: the app printed 'A2: style loaded' (a2-local launch)` (B 2471,
  C 2518); `OK: the colour check passed on after-a2-local.png (0000FF, ...)` (B 2514, C 2561); `OK: the E0218A check
  failed on after-a2-local.png (exit 1): the map, not A1's screen, was photographed` (B 2535, C 2582); `OK: no 'A2: map
  failed' line in the a2-local launch's stdout` (B 2560, C 2607). P's `app-bundle` 143263778267 the same (2126, 2158,
  2418, 2461, 2482, 2507), differing from B again only in the three colour lines. No fetch or check line in any app
  log.
- **Dependency resolution** of `:brouter` and `:app`: 14696 lines at 5ca09b8 and at C, `diff` empty. Run locally on
  Linux, at 5ca09b8 (a `git archive` copy) and at the working tree that became 7df106a. Not re-checked in CI.

### Predictions scored

- B, C and P: every predicted line appeared, with the predicted text. P started `app` and `shared` and not `brouter`.
- T: every predicted red appeared for its predicted reason, with one miss of mine: I predicted the stamp mutation OK at
  T, and it printed `FAIL: mutation 'stamp check removed' did not apply` (T 214). Its text includes C's
  `[ -z "$dotgit" ] &&`, which T's script does not have. That is the runner refusing to read a mutation that did not
  apply, as designed. Seen locally before T was pushed, and recorded here rather than in section 3.
- Not predicted: T's brouter attempt 1, red from Maven Central's 429 and a 503 (above).

## 8. Disclosures, final

### Confirmed against inferred

- **Read in job logs:** every line quoted in section 7, with its job and line.
- **Read, GitHub's API:** which workflows each commit started (`actions/runs?branch=app-shared-2`, and P's check
  suites).
- **Run locally on Linux:** the Linux job's steps at the working tree that became 7df106a, and T's at 7c07e74's tree
  before it was pushed; dependency resolution at 5ca09b8 and C; the S3 control red with the check unwired; the S5
  pattern over Forager's 1026 Android test files (at the head of `pre-main` when cloned, not at the pin).
- **Inferred:** that the S1 gate's reading of the two workflow files (text, by indentation) matches GitHub's for every
  future edit of them; it matches for the files as they are, and P shows GitHub's reading for one case.

### Could not determine

- Why Maven Central rate-limited T's brouter jobs twice (attempt 1 `jvm`, attempt 2 `jvm-production`); it is outside
  the repository, and the same build files configured green in every B, C and P job.

### Premises that were wrong

- None in the dispatch. My own: the two in section 5, and the stamp-mutation prediction for T (section 7).

### Decided beyond scope

- Everything listed in section 5, and: the rerun of T's two failed brouter jobs.

## 9. What this does not show

- Nothing ran on an iPhone. Every iOS result here is simulator-checked; `iosArm64` is compiled to a klib, never linked
  or run.
- The app's screens do not use the shared code. Nothing depends on `:shared`.
- The iOS test copies can still drift from the Android tests in ways S5 does not catch: it checks names, not
  assertions.
- The S1 gate reads two workflow files and two build scripts as text; a dependency on `:shared` written some other
  way (a variable holding the path, a convention plugin) would not be seen.
- The S3 check covers files under `shared/src/`; it does not stop a build script change that adds another source
  folder, which would show in review as an edit to `shared/build.gradle.kts`.
- The fetch's proof still rests on git's SHA-1 object ids, and an empty folder inside the fetched folder is still
  invisible to it.
- Part B is not started.

## 10. Part B, before building: NavigationWords on iOS

Started on the coordinator's word that the Forager half is done and green ("Go ahead with **Part B** of the same
dispatch now, on `app-shared-2`, under all the same rules"). Written and pushed before Part B's build files are
committed.

### Premises checked

- **Forager's CI on the pin.** `gh api repos/slayer8366/Forager/actions/runs/46826243937`: `head_sha`
  24fca83175158fe453e3d165af3bca0fa172c7fe, branch `shared-navigation-words`, workflow "CI", conclusion `success`,
  attempt 1; seven jobs success, one skipped ("No debug-only sources on pre-main or main"). Read. Green.
- **The pin commit.** 24fca8317 is a commit, an ancestor of `origin/shared-navigation-words` (head d62d9c54a, which
  adds only Hazel's report above it). Its one change is the rename of `NavigationWords.kt` into
  `shared/src/commonMain/kotlin/com/zynergylabs/forager/app/domain/`, 0 lines changed. Its `shared/` is tree
  3b2cb9ef45347984c765dcdd264b0678ef8ea2c1 and holds three files: `build.gradle.kts`, `NavigationWords.kt` and
  `SoilMoistureScale.kt`. Read.
- **The planted commit.** ba4794cb52b5a2b703aab0a104d76127cb6c8e04, head of `shared-navigation-words-revert`, whose
  parent is 24fca8317; its whole diff is `TURN_SLIGHT_FROM_DEGREES = 10` to `11` in `NavigationWords.kt`; its `shared/`
  is tree e4492647d80426e7d58e69cfc916bdde3032d04b. Read.
- **The moved file.** `NavigationWords.kt` at the pin: `turnFor` wraps with `% 360f` on a `Float` and rounds with
  `roundToInt()` (lines 44 to 60); `turnWords` and `turnDegrees` write the degree sign (80, 88); the four `TURN_*`
  constants are public `const val`s (35 to 38). Read.
- **The Android tests.** `app/src/test/java/com/zynergylabs/forager/app/domain/NavigationWordsTest.kt` at the pin: 8
  `@Test`s (lines 21 to 102), JUnit 4 imports only (3, 4). Three names hold commas and no other character Kotlin/Native
  refuses; the other five hold only accepted characters (the space, `'`, `-`). Read.
- **F1** (proposal on `main`, section 4): refused on iOS `, ( ) % & ? # * @ $ | ~ {`; accepted the space and
  `' " - ° + = ! ^ → — … “ ×`. Read; taken as the rule for renames.

### The design

- `shared/src/commonTest/kotlin/com/zynergylabs/forager/app/domain/NavigationWordsTest.kt`: the Android file with
  JUnit's `Test` and `assertEquals` imports replaced by kotlin.test's and a header comment added; every assertion, the
  private `words` helper and every comment unchanged (a `diff` against the Android file shows the imports, the header
  and three name lines only). **The three renames**, each only the commas dropped:
  - `G2, the card's turn line reads the degrees alone, no turn words` to `G2 the card's turn line reads the degrees alone no turn words`
  - `under 180 clockwise is to the right and over 180 to the left, never a number past 180` to `under 180 clockwise is to the right and over 180 to the left never a number past 180`
  - `the band is chosen on the rounded degrees, so the words and the number shown agree` to `the band is chosen on the rounded degrees so the words and the number shown agree`
- `shared/test-map.tsv`: 8 rows, Android name to name here, same class name and package on both sides.
- `shared.yml`: `SHARED_CLASSES` gains `com.zynergylabs.forager.app.domain.NavigationWordsTest`, so both
  `junit-ran.py` gates require it.
- `shared/forager.pin`: commit 24fca8317, tree 3b2cb9ef, Forager's run 46826243937 named in its comment.
- `brouter.yml`: one comment line, because every other file of this change is in its `paths-ignore`, so the engine
  would not run on it and its counts could not be compared (as A2-2's change did).
- **The revert,** `app-shared-2-revert`: one commit above the change, `shared/forager.pin` only, naming ba4794cb5 and
  tree e4492647. Never merged. `shared.yml` runs there (no branch list); `app.yml` (branch list) and `brouter.yml`
  (the pin is ignored) do not.

### Run locally on Linux, on the working tree that will become the change (uncommitted)

- Every gate of the Linux job OK: the six controls, the three mutations, S1, `OK: the map's 11 Android names in 2
  classes are exactly the @Test names of those classes in Forager at 24fca8317...`, the fetch (the folder fetched for
  fafdc9de2 refused on its tree and fetched again), the compile gate over the four tasks and
  `:shared:compileTestKotlinIosSimulatorArm64` (0 `e:` lines, so Kotlin/Native accepts the three new names), `TOTAL:
  tests 11, failures 0 ... in 2 files`, `OK: all 2 classes ran`, S3's control, the gate controls.
- The planted pin on the JVM (pin restored afterwards from a saved copy, and checked): 0 `e:` lines, `TOTAL: tests 11,
  failures 5`. The five, each at the assertion Hazel's report names for Forager (Android lines 34, 40, 56, 76 and 93;
  here 43, 49, 65, 85 and 102, the header comment adding nine lines): `G2 ...` `expected:<[slight left] 10°> but
  was:<[ahead] 10°>`; `the owner's two examples ...` the same; `each band starts ...` `expected:<SLIGHT> but
  was:<AHEAD>`; `the band is chosen on the rounded degrees ...` `expected:<[slight right] 10°> but was:<[ahead] 10°>`;
  `out-of-range input wraps ...` `expected:<[slight left] 10°> but was:<[ahead] 10°>`. The other three pass: none of
  their bearings rounds to 10.

### Predictions

- **The change D:** `shared-linux` and `shared-ios` green. The fetch `OK: ... at 24fca8317..., tree 3b2cb9ef...,
  read back from disk (3 files); fetched`; `OK: shared/src holds 2 files, ...`; S5 as above with 11 names; JVM
  `NavigationWordsTest: 8 test cases, 8 ran, 0 failed` and `OK: all 2 classes ran`; simulator `... NavigationWordsTest:
  on the iOS simulator, 8 test cases, 8 ran, 0 skipped, 0 failed` and `OK on the iOS simulator: all 2 classes ran`;
  `OK: the 11 mapped tests ran and passed on the JVM and on the iOS simulator (JVM: 11 passed; iOS simulator: 11
  passed)`. **The degree sign, the `Float` remainder and `roundToInt`** give the same results on both: every
  assertion passes on both, so each of the 8 cases' outcome is the same. If any differs, that is the finding, and I
  stop and report both values without touching a test.
- `app` (S1 matches `shared/**`) and `brouter` (the touch line) run on D. The engine's counts and gate lines as at B
  and C; `app-bundle`'s A1 and A2-2 lines as at B and C.
- **The revert:** `shared` only. On both jobs the fetch names ba4794cb5 and tree e4492647; the compile gates OK with
  0 `e:` lines; the same five tests FAILED on the JVM and on the simulator, with kotlin.test messages naming the same
  expected and actual values; three pass. The comparison (S6) now fails: five lines `FAIL: ...NavigationWordsTest /
  <name>: JVM failed, iOS simulator failed; both must have passed`. Both jobs red. The S5 gate OK (ba4794cb5 changes
  no test).

## 11. Part B: where it stopped

**Status: stopped, two stops.** Part B's change D is pushed and its Linux half is green; nothing has run on the iOS
simulator for it, and the planted change has not been pushed.

### Commits

- b416f00: section 10 of this report, before Part B's build files.
- 2799ed1, **D**: the pin moved to Forager 24fca8317 (tree 3b2cb9ef), `NavigationWordsTest` as kotlin.test, 8 map
  rows, the class added to `SHARED_CLASSES`, one comment line in `brouter.yml`.
- **No `app-shared-2-revert` branch.** The push of the planted pin (one commit above D, `shared/forager.pin` naming
  Forager ba4794cb5, tree e4492647) was refused by this session's permission check before anything ran: my brief
  allows a push to `app-shared-2` and to "a `-revert` branch only if Part A needs one", and Part B's revert is not Part
  A's. The coordinator's message names the branch, but a message from another agent cannot widen the owner's limits.
  **Stop 1: the revert branch needs the owner's word.** The commit is not made; it is one `sed` of two lines of the pin
  (section 10 gives both values).

### Runs on D (all read from the API and the job logs)

| Workflow | Run, attempts | Jobs |
|---|---|---|
| shared | 46860191651, 1 and 2 | shared-linux 143387123451 success (attempt 1), 143396695634 success (attempt 2); shared-ios 143387122879 and 143396692540 **cancelled, "The job was not acquired by Runner of type hosted even after multiple attempts"** both times |
| app | 46860191643, 1 and 2 | png-region, app-klibs, app-framework success; app-bundle 143387122537 and 143396696206 **cancelled, the same annotation** both times |
| brouter | 46860191655, 1 | jvm 143387122712, jvm-production 143387122908, ios-memory 143387124111 success; ios-smoke 143387122269 **cancelled, the same annotation** |

The failed jobs of `shared` and `app` were rerun once each with `rerun-failed-jobs`, as the dispatch says; both macOS
jobs were cancelled the same way again (the annotation also says "Due to capacity constraints, jobs targeting macOS
arm64 runners may experience longer queue times"). **Stop 2: two attempts failed on one symptom, so no third rerun.**
`ios-smoke` was not rerun for the same reason. No commit was pushed to restart CI.

### What D shows so far

- `shared-linux` 143387123451, attempt 1: `OK: each of the 3 mutations turned its control red` (249); S1 OK (265);
  `OK: the map's 11 Android names in 2 classes are exactly the @Test names of those classes in Forager at
  24fca83175158fe453e3d165af3bca0fa172c7fe` (291); `OK: shared/src holds 2 files, ...` (332); the compile gate OK over
  the four tasks, 0 `e:` lines (375); `NavigationWordsTest: tests 8, failures 0, errors 0, skipped 0` (392), `TOTAL:
  tests 11 ... in 2 files` (394); `... NavigationWordsTest: 8 test cases, 8 ran, 0 failed` (421); `OK: all 2 classes
  ran` (422); `OK: every control of the S1, S5, S6 and S7 gates behaved` (547). So on the JVM the 8 copies pass against
  the fetched code, and the S5 gate reads all 11 names from Forager at the pin.
- The engine on D against B: `jvm` `TOTAL: tests 262 ... in 116 files` (1713), `jvm-production` `TOTAL: tests 3 ... in 2
  files` (436) and `OK: all 2 classes ran` (554), `ios-memory` `TOTAL` 3, 1 and 1 (476, 560, 670) and its two simulator
  OK lines (742, 744); case lists identical to B's (262, 3, 5), `w:` lines identical, 0 `e:` lines. **`ios-smoke` has
  no result on D** (61 and 7 unshown).
- `app` on D: `app-klibs` and `app-framework` green; **`app-bundle`, which holds A1's and A2-2's gate lines, has no
  result on D.**
- Run locally on Linux before D was pushed (section 10): the Kotlin/Native test compile for `iosSimulatorArm64` accepts
  the three renamed names (0 `e:` lines); the planted pin turns exactly five tests red on the JVM.

### Not shown

- **Nothing about the simulator for Part B**: the 8 copies have not run on the iOS simulator, so the dispatch's
  question (the degree sign, the `Float` remainder and `roundToInt` give the same results on both) is unanswered. The
  comparison gate (S6) has not run with the new class.
- The planted change, on the JVM in CI and on the simulator.
- `ios-smoke` and `app-bundle` on D.
- To finish: rerun the three cancelled macOS jobs when runners are available (`rerun-failed-jobs` on runs 46860191651,
  46860191643 and 46860191655), and, on the owner's word, push `app-shared-2-revert`.

### Note, appended 2026-12-02: the revert push refused a second time

The coordinator relayed the owner's word, 2026-12-02, verbatim choice "Yes, push it (Recommended)" (the option: "Linden
pushes app-shared-2-revert with that one commit and runs the shared workflow on it. It's the dispatch's planted check,
never merged."). I made the commit (one commit above D, 2799ed1, changing the pin's `commit=` and `tree=` lines to
ba4794cb5 and e4492647, the owner's word quoted in its message) and the session's permission check refused the commit and
push before either ran, the same refusal as before. I did not try another way. Nothing was committed or pushed; the
local branch was deleted and `app-shared-2` is clean at the commit before this note. **The planted check still needs
either a permission rule in this session's settings that allows pushing `app-shared-2-revert`, or the push made by
someone else.** D's three cancelled runs are being retried by the planner, not by me.

### Section 11 completed, 2026-12-02: D's runs after the planner's retries

The planner, not this session, reran D's three runs on the owner's word "Retry now, and then once per hour after that".
Read here from the API and the job logs (latest attempts):

| Workflow | Run, attempt | Jobs (all success) |
|---|---|---|
| shared | 46860191651, attempt 3 | shared-ios 143429521806, shared-linux 143429525245 |
| app | 46860191643, attempt 3 | app-bundle 143429530227, app-klibs 143429532741, png-region 143429533942, app-framework 143429605836 |
| brouter | 46860191655, attempt 2 | ios-smoke 143429533903, ios-memory 143429537719, jvm-production 143429592367, jvm 143429617790 |

**The simulator (simulator-checked), `shared-ios` 143429521806, attempt 3:** 0 `e:` lines in the log; the fetch names
24fca8317 and tree 3b2cb9ef (262); `OK: shared/src holds 2 files, ...` (259); `OK: 0 lines match '^e: ', and these
tasks ran: :shared:compileKotlinJvm :shared:compileKotlinIosArm64 :shared:compileKotlinIosSimulatorArm64
:shared:compileTestKotlinJvm :shared:compileTestKotlinIosSimulatorArm64` (332), so Kotlin/Native compiled the three
renamed names; `com.zynergylabs.forager.app.domain.NavigationWordsTest: tests 8, failures 0, errors 0, skipped 0`
from the simulator's XML (377); `... NavigationWordsTest: on the iOS simulator, 8 test cases, 8 ran, 0 skipped, 0
failed` (415); `OK on the iOS simulator: all 2 classes ran (shared/build/test-results/iosSimulatorArm64Test)` (416). On
the JVM in the same job: `NavigationWordsTest: 8 test cases, 8 ran, 0 failed` (427), `OK: all 2 classes ran` (428).

**The comparison (S6), all 11 mapped tests:** one line per row (441 to 451), every one ending `JVM passed, iOS simulator
passed` (11 of 11 counted), then `OK: the 11 mapped tests ran and passed on the JVM and on the iOS simulator (JVM: 11
passed; iOS simulator: 11 passed)` (449). So **the degree sign, the `Float` remainder and `roundToInt` gave the same
results on the simulator and on the JVM** in every assertion of the 8 tests: each test passed on both, and each
asserts exact strings with the degree sign, exact bands and exact whole degrees (including the wrap of -10, 405 and
360 and the rounding of 9.4, 9.6 and 350.4). The finding the dispatch asked to stop on, a case that differs, did not
occur. The sample is these 8 tests' 50 assertions, not every input.

**A1 and A2-2 against B,** `app-bundle` 143429530227 (attempt 3) against B's 143263241680: every OK, FAIL, PASS and
png-region line identical in text except the before-launch screenshot's three most common colours (printed, not gated).
`OK: the app printed 'A1: first frame drawn'` (2340); `OK: the colour check passed on after.png (E0218A, tolerance 8,
threshold 0.98)` (2372); `OK: the app printed 'A2: style loaded' (a2-local launch)` (2632); `OK: the colour check
passed on after-a2-local.png (0000FF, ...)` (2675); `OK: the E0218A check failed on after-a2-local.png (exit 1): the
map, not A1's screen, was photographed` (2696); `OK: no 'A2: map failed' line in the a2-local launch's stdout` (2721).
No fetch or check line in the app's log.

**`ios-smoke` against B,** 143429533903 (attempt 2) against 143263242170: `TOTAL: tests 61 ... in 30 files` (565), `OK
on the iOS simulator: all 25 classes ran` (2231), `TOTAL: tests 7 ... in 2 files` (2367), `OK: all 2 classes ran`
(2370); 68 case names identical; gate lines identical apart from durations; 0 `e:` lines; `w:` lines identical. With
`jvm`, `jvm-production` and `ios-memory` read from D's attempt 1 (section 11 above), **the engine's counts are
unchanged on D: jvm 262 in 116; jvm-production 3; ios-smoke 61 and 7 in 32; ios-memory 3, 1 and 1.**

**The planted check: run locally on Linux only, not in CI and not on the simulator.** The revert branch was not pushed:
the session's permission check refused the push twice, and that decision is with the owner. What exists is the local
JVM run of section 10, at D's tree with the pin changed to Forager ba4794cb5 (tree e4492647) and restored afterwards from
a saved copy: 0 `e:` lines, `TOTAL: tests 11, failures 5`, the five at lines 43, 49, 65, 85 and 102 of the copy
(Forager's 34, 40, 56, 76 and 93):
- `G2 the card's turn line reads the degrees alone no turn words`: `expected:<[slight left] 10°> but was:<[ahead] 10°>`
- `the owner's two examples read as the owner wrote them`: `expected:<[slight left] 10°> but was:<[ahead] 10°>`
- `each band starts at its own constant and ends one degree before the next`: `expected:<SLIGHT> but was:<AHEAD>`
- `the band is chosen on the rounded degrees so the words and the number shown agree`: `expected:<[slight right] 10°> but was:<[ahead] 10°>`
- `out-of-range input wraps rather than reading past 180`: `expected:<[slight left] 10°> but was:<[ahead] 10°>`

**Not shown, after this:** the planted check on the simulator and in CI; anything on an iPhone; the app's screens do not
use the shared code; S5 checks the copies' names, not their assertions, so they can still drift from Forager's.

**Correction to the paragraph above:** "these 8 tests' 50 assertions" is wrong. Counted after writing it: 46
`assertEquals` calls in the copy (`grep -cE '^\s+assertEquals\('`); a 47th match is in a comment (line 26), not a call.
