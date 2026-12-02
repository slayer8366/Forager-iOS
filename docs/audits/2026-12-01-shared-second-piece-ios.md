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
