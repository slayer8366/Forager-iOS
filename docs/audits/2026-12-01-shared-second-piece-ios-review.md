# Review 2026-12-01: the first piece's seven should-fix items and the second shared piece, on iOS (branch `app-shared-2`)

Independent review under `docs/dispatches/2026-12-01-shared-second-piece-ios.md` (on `records-after-236`; RECORD -238).
The reviewer is a fresh session that did not write the code. Every iOS result below is "simulator-checked", never
"checked". Head reviewed: `app-shared-2` at 543fd27 (the coder's last report commit); base `app` at 5ca09b8.

Method, stated plainly: I read the repository's `CLAUDE.md`, Forager's `CLAUDE.md` and the reviewer profile, the dispatch,
the first piece's review and the coder's report, then the diff against 5ca09b8, then the job logs (downloaded by job id
with `gh api .../actions/jobs/<id>/logs`, log line numbers counted after the timestamp prefix, which match the report's).
I wrote no mechanism prediction before reading the report; this review's own checks are listed in section 9.

## Verdict

**Blocking: none.**

**Should-fix**

- **SF1. Part B's planted check never ran in CI.** The dispatch's last Part B bullet (the revert branch, the named
  test red on the JVM and on the simulator, on a build that compiled) is unmet, for a reason outside the coder (the
  session's permission check refused the push twice; the owner's word was relayed). It is the owner's to waive or to
  satisfy by pushing `app-shared-2-revert` (one commit, `shared/forager.pin` only). I reproduced the JVM half locally
  (question 6). Not blocking a merge, because nothing depends on `:shared` and the mechanism was shown end to end for
  the first piece; but the simulator half for NavigationWords is not shown.
- **SF2. S1's gate sees only two build scripts.** `tools/shared-reach.py` reads `brouter/build.gradle.kts` and the root
  `build.gradle.kts` and matches `":shared"` or `projects.shared` on a line. The coder's own premise check (report
  section 1) grepped every `*.kts`; the gate does not. I ran variants (question 2): a dependency written as
  `project(":" + "shared")`, `project(":shared:x")` or reached through a third file is not seen. Cheap fix: scan every
  `*.kts`, `*.gradle` and `*.toml` outside `shared/` for the two patterns (excluding the `include(":shared")` line in
  `settings.gradle.kts`), or add the day-of-dependency review to the dispatch that makes `:app` depend on `:shared`.
  Today the gate answers correctly (no file names `:shared` but `settings.gradle.kts:24`); the weakness is about the day it
  matters.

**Notes**

- **N1. S2 refuses, then repairs; it does not fail the fetch.** The dispatch's finish line says a `.git` path "fails the
  fetch". The change (`tools/fetch-shared.sh`, the `git_path` lines) prints `REFUSED the folder at ...` for a present
  folder, removes it and fetches again, and the build is green (C, L 200 and 201). That closes the defect (the stray
  file is gone, never compiled) and matches how a wrong-tree folder is already handled, but the exit status is 0. Only
  the present-folder refusal has a control and a mutation; the two refusals after the fetch (staged files, moved files)
  have neither and cannot be reached by a real Forager tree (git stores no `.git` path). Decision for the planner: is
  "refused and replaced, exit 0" what S2 meant?
- **N2. S3's control prints a wrong word on its own failure path.** `tools/shared-own-sources-control.sh`, the final
  `echo`: `${refused:+present}${refused:-absent}` prints "present" followed by the whole matched line when the refusal
  line was found (and "absent" when not). Cosmetic, failure path only; the pass condition is right.
- **N3. The mutation runner is coupled to the exact text of `fetch-shared.sh`.** Each mutation must find its text exactly
  once, or it is FAIL (T 214, "did not apply"). That is the right way to fail, but any later edit to those three lines
  turns CI red until the runner is updated. Worth one sentence in the script header.
- **N4. S5 compares names only, and also fails on a test Forager adds that the map lacks.** The second is beyond the
  dispatch and is a good addition; it means every pin move that adds a test to a mapped class needs a map row first. An
  `@Ignore`d or otherwise skipped Android test would be read as a test by the pattern. The report's "1026 files, one
  differs" figure I did not recompute (unverified).
- **N5. "Same results on both platforms" is a statement about 46 `assertEquals` calls**, not about the arithmetic
  (question 4).
- **N6. T's `brouter` run ends red from outside** (Maven Central 429 twice, a 503 once; question 7). Not part of any
  comparison; C's and D's engine jobs are green.
- **N7. Forager's run 46826243937 was a `workflow_dispatch` run on `shared-navigation-words`**, not a push run; it is
  Forager's CI workflow, head 24fca83, all seven jobs success and one skipped ("No debug-only sources on pre-main or
  main").
- **N8. D needed the planner's reruns** (shared and app attempt 3, brouter attempt 2) because the macOS jobs were not
  acquired; the final attempts are green. The dispatch allows `rerun-failed-jobs` for that; the coder did one rerun and
  stopped on the second symptom, as the two-attempts rule says.

## 1. S1 to S7: finish lines, red on a compiling build, can a check pass with its defect present

T is 7c07e74 (controls over stubs), C is 7df106a (the fixes). T's `shared-linux` is job 143263549400 (red as intended),
C's is 143263731046, C's `shared-ios` is 143263731319. T's Linux log holds 0 lines beginning `e: ` (counted by me), so
no red below is a compile error; T's build step and compile gate are green (T 340).

| Item | Finish line met? | Red seen once, on a build that compiled, for its own reason | Could the check pass with the defect present? |
|---|---|---|---|
| S1 | Yes for `app.yml` (`shared/**` and `tools/fetch-shared.sh` in `paths`, `app.yml` lines 34 to 37); `brouter.yml` answered with a reason (question 2) | The gate on the real `app.yml` at T: T 244 and 245 `FAIL: app.yml: push paths do not list ...`. Control (b) red at T (T 403) and C (C 432). Control (a) was red at T for a different reason (T 397, "could not be planted": no `shared/**` line to remove), as the coder predicted; its own red is C 425 | Yes, in the ways of SF2. GitHub's reading is shown by P, not by the gate |
| S2 | Partly: refused and repaired, not failed (N1) | T 201 `FAIL: the control: a folder holding a path named .git was kept (exit 0 ...)`; mutation red at C 247 and 248, "at control 6" only | An empty folder is invisible (disclosed). Staged and moved checks have no control |
| S3 | Yes (`shared/build.gradle.kts` `checkOwnSources`, never up to date, `fetchForagerShared` depends on it) | T 383 `FAIL: the control: ... not refused ... (Gradle exit 0; refusal line: absent; compile task ran: 1)`, the planted file being valid Kotlin; C 408 `> REFUSED: 1 file(s) under shared/src outside ...` and 409 OK | No file under `shared/src` outside a test source set's folder passes (a file directly in `src/` is refused too). A build-script change adding a source folder passes; it shows as an edit to the script (disclosed) |
| S4 | Yes: control 4 (stamp only) and control 5 (commit only) plus the mutation runner | C 224, 236, 248: each mutation turns only its own control red (the other controls print OK inside it: C 218 to 223, 230 to 235, 242 to 247). T 214: the stamp mutation "did not apply" at T, because its text is C's | The three mutations cover the stamp, the commit check and the present-folder `.git` check; the pin format, the staged and final tree checks have no mutation |
| S5 | Yes: `tools/fetch-android-tests.sh` and `tools/android-test-names.py`; the commit is checked (`FETCH_HEAD^{commit}` must equal the pin) | T 407 and 410 red (the stub prints `STUB: ... checks nothing yet`, T 260); C 438 to 440 and 445, 446 | Names only, never bodies; an ignored test counts as a test (N4) |
| S6 | Yes: `passed` on both sides or a FAIL line | T 416, 422, 428 red; the T log shows the defect itself: T 421 `OK: ... (JVM: 1 failed, 2 passed; ...)` printed on a red build. C 451 to 464 | A test that appears twice in an XML file collapses to the last outcome (not new). `junit-ran.py` still prints OK on a failed case (first review, noted there) |
| S7 | Yes: `LINUX_COMPILE_TASKS` names `:shared:compileTestKotlinJvm` (C 366, header at C 341) | T 435 and 442 (the old list) red | A test compile only Kotlin/Native reports is seen on the macOS job alone (D_ios 332 names `compileTestKotlinIosSimulatorArm64`) |

Every control hangs off a real mutation or a real log: the S7 controls plant their edit into a copy of that run's own
Gradle log, and each plant must occur exactly once or the control is FAIL (`tools/shared-gate-controls.sh`, `plant`).
The S6 controls write JUnit XML with the plugin's target suffixes and include a positive control (C 451, 452), so a
script that refuses everything would not pass them. I found no check that is green without having been red.

## 2. S1 in particular: P, and `brouter.yml`

- **P (891a9e8) changes one file, `shared/forager.pin`, one line** (`git show --stat`). Runs started for 891a9e8 on
  `app-shared-2` (`actions/runs?branch=app-shared-2`): `app` 46823800404 (all four jobs success) and `shared`
  46823800465 (both success); **no `brouter` run**. For T (7c07e74) the list shows `shared` and `brouter` and no `app`
  run, as predicted (`app.yml`'s paths at B did not match). So GitHub's own reading, once: a pin-only push now runs
  `app.yml`. It started only because `shared/**` is in `paths`, since nothing else changed. Caveat: `app.yml` has a
  branch list, so the same push on a branch not in it (the planted `app-shared-2-revert`, a future `app-shared-3`)
  does not run it; that is pre-existing and the S1 gate does not look at `branches`.
- **Is the argument that `brouter.yml` need not run on `shared/**` sound today? Yes.** Every `./gradlew` line in
  `brouter.yml` names `:brouter` tasks; `grep` over every `*.kts`, `*.toml` and `*.properties` outside `shared/` finds
  `:shared` only at `settings.gradle.kts:24`, the `include` line (I ran it). `brouter.yml` still runs on
  `shared/build.gradle.kts` (not ignored), on `tools/fetch-shared.sh` and on the root build, so anything the engine's
  configuration of `:shared` reads from a script still triggers it; the ignored files (`shared/src/**`,
  `forager.pin`, `test-map.tsv`) are read only by tasks that are not in the engine's graph. I also ran dependency
  resolution of `:brouter` and `:app` at 5ca09b8 and at this head: both 14696 lines, `diff` empty.
- **What would make it unsound:** the engine's build depending on `:shared` (directly, through `:app`, a convention
  plugin, the version catalog, or settings-level substitution), or `shared/build.gradle.kts` reading the pin or the
  map at configuration time (today they are lazy: `inputs.file`). **Does `tools/shared-reach.py` catch that?** Partly.
  It catches `project(":shared")`, `project(path = ":shared")` and `projects.shared` in `brouter/build.gradle.kts` or
  the root `build.gradle.kts` (the two controls, C 425 and 432, and my variants). I ran seven variants on a copy:
  the three forms above exit 1; `project(":shared:x")`, `project(":" + "shared")`, `project(":sh" + "ared")` and a
  file dependency on `../shared/build/libs/x.jar` exit 0. It does not read `settings.gradle.kts`, `gradle/` or
  `app/build.gradle.kts`, and does not see configuration-time reads of the pin. That is SF2. Today's answer is
  enforced; the day's is only partly.

## 3. Part B: the pin and the test copy

- **Pin.** `shared/forager.pin` at this head: `commit=24fca83175158fe453e3d165af3bca0fa172c7fe`,
  `tree=3b2cb9ef45347984c765dcdd264b0678ef8ea2c1`. I fetched that commit from Forager myself: `FETCH_HEAD^{commit}` is
  24fca83..., `FETCH_HEAD:shared` is 3b2cb9ef..., and the tree holds three files (`shared/build.gradle.kts`,
  `NavigationWords.kt`, `SoilMoistureScale.kt`). Its message is "Move NavigationWords.kt into :shared's commonMain,
  unchanged"; the GitHub API lists one file, renamed, 0 additions and 0 deletions. Forager run 46826243937: head_sha
  24fca83..., workflow CI, conclusion success, attempt 1, seven jobs success, one skipped (N7). Yes to all.
- **The copy.** I fetched `app/src/test/java/com/zynergylabs/forager/app/domain/NavigationWordsTest.kt` at 24fca83 and
  ran `diff` against `shared/src/commonTest/kotlin/.../NavigationWordsTest.kt`: the differences are the two imports
  (JUnit's `Test` and `assertEquals` replaced by `kotlin.test`'s), an 11-line header comment, and three name lines, each
  the Android name with only its commas removed (`G2, the card's turn line ... alone, no turn words`; `... to the left,
  never a number past 180`; `... rounded degrees, so the words and the number shown agree`). Every assertion, helper
  and comment is unchanged. Both files hold 46 lines matching `^\s+assertEquals\(`. The map's 8 new rows pair each
  Android name with the copy's name (`shared/test-map.tsv`), and the S5 gate reads all 11 Android names from Forager at
  the pin (D_lin 291). Yes.

## 4. D's `shared-ios` (job 143429521806, attempt 3; simulator-checked) and the S6 line

- **Ran and passed:** 0 `e: ` lines; fetch at 24fca83, tree 3b2cb9ef (L 262, 3 files); `OK: shared/src holds 2 files`
  (259); the compile gate names five tasks, `compileTestKotlinIosSimulatorArm64` among them, so Kotlin/Native compiled
  the three renamed names and the apostrophes (332); simulator XML `NavigationWordsTest: tests 8, failures 0, errors 0,
  skipped 0` (377, case names suffixed `[iosSimulatorArm64]`, 384 to 391); `on the iOS simulator, 8 test cases, 8 ran, 0
  skipped, 0 failed` (415); `OK on the iOS simulator: all 2 classes ran` (416). JVM in the same job: 8 cases (349,
  356 to 363), 8 ran (427), `OK: all 2 classes ran` (428).
- **S6, all 11:** lines 441 to 451, each ending `JVM passed, iOS simulator passed`; `OK: the 11 mapped tests ran and
  passed on the JVM and on the iOS simulator (JVM: 11 passed; iOS simulator: 11 passed)` (449). The Linux job agrees
  (D_lin 394, 421 to 422).
- **Is "same results on both platforms" a fair reading of 8 passing tests?** Fair for what they assert, and no more.
  The 46 assertions use exact strings with the degree sign, exact bands, exact whole degrees, the wrap of -10, 405 and
  360, and the rounding of 9.4, 9.6 and 350.4. They do not cover: an input that lands exactly on .5 (the one place
  `roundToInt` implementations have differed between platforms; none is tested), NaN or infinity, very large
  magnitudes (where a `Float` remainder loses precision), or negative fractions. Whole-number `Float` remainders are
  exact on every IEEE platform, so most of these inputs could not differ. The simulator is `iosSimulatorArm64` on an
  arm64 runner; `iosArm64` is compiled to a klib and never linked or run, and nothing ran on an iPhone. The dispatch's
  stop condition ("if any case differs") did not trigger; it was not tested at the edges either. The report's 50
  assertions was corrected by the coder to 46; I count 46.

## 5. Did anything that ran before change?

I recomputed this from the logs, comparing B (0172f0a), C (7df106a) and D (2799ed1, latest attempts) job by job: the
`TOTAL`, `OK`, `FAIL`, `PASS`, `e:` and `w:` lines normalised for durations and paths, and the sorted list of
`<testcase name=` entries.

- **Engine, B against C against D, identical in all three:** `jvm` `TOTAL: tests 262 ... in 116 files` (262 names, same
  checksum); `jvm-production` 3 in 2 files, `OK: all 2 classes ran` (3 names); `ios-smoke` 61 in 30 files and
  `OK on the iOS simulator: all 25 classes ran`, then 7 in 2 files and `OK: all 2 classes ran` (68 names);
  `ios-memory` 3, 1 and 1 with its two simulator OK lines (5 names). The gate-line sets are equal (36, 32, 37 and 36
  lines), no `e:` line, no `checkOwnSources` or `fetchForagerShared` line in any engine log (C 0, D 0).
- **`app-bundle`, B 143263241680 against C 143263732211, D 143429530227 and P 143263778267:** 72 gate and status lines
  each, identical except three `png-region: common colour` lines (the simulator's home screen before the app is
  launched, `before.png`, printed and not gated). A1's and A2-2's lines in D: `OK: the app printed 'A1: first frame
  drawn'` (2340), the E0218A colour check (2372), `A2: style loaded` (2632), the 0000FF check (2675), the E0218A check
  failing as intended (2696), `OK: no 'A2: map failed' line` (2721). Same text as B.
- **Dependency resolution:** unchanged (section 2).
- **Not comparable:** T's `brouter` run (red from outside).

## 6. The planted check ran only locally on Linux: how much does that weaken Part B?

What the check is for: showing that the test copies bite, that is, that a change in the pinned code turns the named
tests red on the JVM and on the simulator, through the real fetch and in a build that compiled.

- **What I did:** I reproduced the JVM half on my own scratch copy of this head: pin changed to Forager ba4794cb5
  (tree e4492647, the head of `shared-navigation-words-revert`, whose only change from 24fca83 is
  `TURN_SLIGHT_FROM_DEGREES` 10 to 11; I fetched it and checked the tree), `./gradlew :shared:jvmTest`: 0 `e: ` lines,
  `11 tests completed, 5 failed`, the five being `each band starts ...`, `G2 ...`, `the band is chosen on the rounded
  degrees ...`, `out-of-range input wraps ...` and `the owner's two examples ...`. That matches the coder's list. Three
  tests pass (none of their bearings rounds to 10), so the constant changed bites five of eight.
- **What is weakened:** (1) the simulator half for NavigationWords is not shown at all; the claim "the copies run the
  fetched code on the simulator" rests on D's green run (the fetch names 24fca83 and the 8 cases ran), not on a red one.
  (2) The CI path of a pin move to a failing commit is not shown for this piece: the new S6 FAIL lines
  (`JVM failed, iOS simulator failed; both must have passed`) have been seen only in the control's synthetic XML (C 457),
  not on a real red build. (3) A local Linux run is not a CI run matched to a pushed commit, by the repository's own rule.
- **What still stands:** the first piece's revert branch (`app-shared-1-revert`, planted SoilMoistureScale change, red
  on the JVM and the simulator, reviewed in the first review) shows the chain pin, fetch, compile, test, red through
  the same workflow and scripts; the S6 controls show the comparison refusing a red pair; D shows the fetch and the
  8 tests green. The missing piece is specific to NavigationWords on the simulator. The weakening is real but bounded;
  it is SF1.

## 7. The calls beyond the dispatch (report sections 5, 8 and 10)

| Call | Verdict |
|---|---|
| `tools/fetch-shared.sh` in `app.yml`'s paths | Accept. The app will build through the fetch; the S1 gate requires it. |
| S1's gate in CI, and P | Accept. P is what the dispatch's "say whether" needed; the gate turns the answer into a check (limits: SF2). |
| S5 also fails on an Android `@Test` not in the map | Accept (N4); it makes a silent addition loud. |
| S4's controls on a repository made in the controls' work folder, not on efbe5bf | Accept. Forager has only four lightweight `backup/...` tags (I listed them), so an annotated tag for control 5 must be made, and a control on efbe5bf would stop being stamp-only the day the pin moved, as it now has. |
| S4's mutation runner in CI | Accept; N3 (coupling). It is what turns "each turning the controls red" into a CI line. |
| `if: ${{ !cancelled() }}` on both jobs' build steps | Accept. It runs more, removes nothing and makes no step non-fatal; each job's conclusion is still red if any step is. Reading the diff, no step lost a gate. |
| The tests-first commit T | Accept; it is the source of every "before" red above. |
| Rerun of T's two failed `brouter` jobs (dispatch names reruns for runner cancellations only) | Accept with a note. The failures were Maven Central's 429 (jobs 143263549018 and 143299820800, "Received status code 429") and a 503 from a download (143263548493); a rerun is not a push and stopped at two attempts. T's `brouter` ends red, left so. |
| A header comment in the test copy | Accept; my `diff` shows it is comment only. |
| `brouter.yml` comment lines at B and at D | Accept; the A2-2 precedent, so the engine runs and its counts are comparable. The diff holds comments only. |
| No `app-shared-2-revert` push after the permission refusal (twice) | Right call. The coder did not try another route and states the need (SF1). |
| Correcting "50 assertions" to 46 in the report | Accept; it is a correction by appended note, as the record rule asks. |

## 8. What I could not determine

- The simulator half of the planted check for NavigationWords (SF1): no CI run exists.
- Whether the S1 gate's line-by-line reading of the two workflow files matches GitHub's for every future edit; P shows
  GitHub's reading for one case only.
- The report's "1026 Android test files, one differs" figure (not recomputed).
- Why the macOS runners were not acquired for D's first two attempts; outside the repository.
- Whether Kotlin/Native and the JVM agree on a `roundToInt` tie or on non-finite input: no test asks, and I ran no
  iOS code.
- Anything on an iPhone, and anything about the app's screens: the app does not use the shared code, and nothing
  depends on `:shared`.

## 9. What I ran myself

On Linux, after `source /home/brandon/Zynergy/Labs/iOS/env.sh` (Temurin 21.0.13): `diff` of the Android and iOS
copies; fetch of Forager 24fca83 and ba4794cb5 and their trees; `tools/fetch-android-tests.sh` and
`tools/android-test-names.py` against the real pin (OK, 11 names in 2 classes); `tools/shared-reach.py` on seven
variants of the engine script; `./gradlew :shared:jvmTest` with the planted pin (section 6); dependency resolution of
`:brouter` and `:app` at 5ca09b8 and at the head (14696 lines each, no difference); and a line-by-line comparison of
the engine and app job logs (section 5). No CI was started or rerun. No iOS check was run.

## 10. One-line answers

- **Do the first piece's seven items meet the dispatch's finish lines?** Six yes, S2 with the N1 difference.
- **Was each check red once, on a build that compiled, for its own reason?** Yes, with S1's control (a) red at T for a
  different reason and its own red at C (section 1).
- **Does the evidence support merging `app-shared-2` into `app`?** Yes on the owner's word, with SF1 (the planted
  check) and SF2 (the S1 gate's reach) as follow-ups; no blocking finding.
