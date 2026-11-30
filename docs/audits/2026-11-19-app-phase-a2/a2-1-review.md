# A2-1: independent review (branch `app-a2-1` at 272e607)

Reviewer session for dispatch `docs/dispatches/2026-11-30-a2-1-review.md` (record branch `ccr-8ee6e614-32enzt`). A
fresh session that did not write the work under review. Code is read only; this file is the only file changed.

Marks: **[read]** a file, log or published source read in this session; **[computed]** produced by this session's own
code or commands; **[inferred]** reasoned, not observed. Every iOS result is "simulator-checked", never "checked".
Nothing here ran on an iPhone.

The owner's words, as the dispatch carries them: "Keep going on the port and cascade the branches so we can cleanly
merge"; "Map first (Recommended)"; "Move Kotlin to 2.4.20", then "2.4.21"; "World view only (Recommended)". This review
merges nothing.

## 0. Starting state

- `git ls-remote origin` at the start: `app` 820224b, `app-kotlin` e427d84, `app-a2-1` 272e607, `app-a2-1-revert`
  e0f2937 **[computed]**. None moved from what the dispatch names, so the stop did not fire.
- Read before this section was written: the two dispatches, RECORD -225 to -229, the coder's report
  (`docs/audits/2026-11-19-app-phase-a2/a2-1.md`, 449 lines) and `git diff origin/app-kotlin..272e607`. No log, artifact
  or outside source had been downloaded when this section was committed.

## 1. Mechanism prediction, written before any download

Each is scored in the last section.

- **P1, the diff.** Eight files differ from `app-kotlin`, as -227 says. The workflow edits are additions only: no
  existing step's text, order, `if:` or exit path changes. The three new steps sit after A1's gating steps in their
  jobs. Expected weak point: the two new `app-bundle` steps run under `!cancelled()`, so they also run after an A1 gate
  has failed; that adds failures and removes none.
- **P2, the gates.** The framework gate reads a global defined text symbol, so it passes only if an object defining
  `_mln_c_version` is in the framework binary. It cannot tell the engine from a stub that defines that one name; the
  printed count of `mln_` functions (315, equal to the archive's count in the coder's report) is what speaks against a
  stub, and that count is printed, not gated. The app gate proves one small function reached the app's code and no more.
  The printed line proves that one function ran on the simulator and returned zero. Left unshown, predicted: a link of
  the whole engine; that the nine linker flags are needed or sufficient (the one object pulled in has no undefined
  symbols, and the revert kept the flags and still built); anything about the device target (`iosArm64`), whose
  framework is never linked in CI. The revert's logs will show the revert commit checked out, a successful build and
  the three FAIL lines, each a message only this revert produces.
- **P3, the counts.** B and C agree: jvm 262 tests in 116 suites; jvm-production 3 in 2; ios-smoke 61 and 7, 68 in 32
  suites; ios-memory 3, 1 and 1. Case lists identical. The logs of carried-over jobs in later attempts repeat attempt
  one's text.
- **P4, the lift.** `:brouter` resolves the same on both sides. In `:app` the lifted libraries do reach code that
  already runs: Compose's runtime uses coroutines and its iOS view controller uses the lifecycle artifacts, so A1's
  screen runs on the lifted versions, and A1's gates on C are the only evidence it still works. Licences: all
  permissive (Apache 2.0, BSD two and three clause, MIT, and the notices bundled with the engine such as ICU's); none
  copyleft; attribution notices are owed in a shipped app and are not yet in the tree.
- **P5, version fit.** A klib built by an older patch of the same Kotlin line read by a newer compiler is inside
  Kotlin's stated compatibility. Compose Multiplatform one patch apart is resolved upward by Gradle and is the normal
  case, but I expect to find no statement from the wrapper's publisher that it supports anything but the versions it
  was built with: accepted, not stated as supported. The newer SDK risks, at a full link, references to C++ library
  symbols the older SDK's library does not export, and linker warnings; not a refusal as such.
- **P6, size.** The framework is a static debug binary and its growth is mostly not what ships. I predict the app's
  debug dylib does grow by megabytes, more than the coder's "a few hundred bytes", because the Kotlin code of the
  wrapper and its dependencies is linked in a debug build whether called or not, while the engine's C code is not. The
  logs will not show a release size at all.
- **P7, the report.** Its sections 5 to 9 are stale on `app-bundle`, ios-smoke and ios-memory, as the dispatch says.
  The claim that the remaining 31 MB of framework growth is Kotlin code is marked inferred and I expect it to stay
  unverifiable from logs.

## 2. Runs, attempts and logs used

Read from `GET /actions/runs/<id>` and `/runs/<id>/attempts/<n>/jobs` **[read]**. B is 89807be, C is cb5ee99, R is
e0f2937 (the revert branch). Each log names its own commit four times and no other of the three **[computed: a count of
each full hash in each log]**.

| Job | B: run, attempt, job id | C: run, attempt, job id | R: run, job id |
|---|---|---|---|
| `app-klibs` | 46506713317, 1, 142158838160 | 46507169504, 1, 142160426160 | 46507756684, 142162483338 |
| `app-framework` | 46506713317, 1, 142158838282 | 46507169504, 1, 142160425577 | 46507756684, 142162483848 |
| `app-bundle` | 46506713317, **3**, 142219358933 | 46507169504, **3**, 142199840316 | 46507756684, 142162483795 |
| `jvm` | 46506713338, 1, 142158838827 | 46507169530, 1, 142160426056 | not read |
| `jvm-production` | 46506713338, 1, 142158837906 | 46507169530, 1, 142160426500 | not read |
| `ios-smoke` | 46506713338, **2**, 142219338556 | 46507169530, **3**, 142243980578 | cancelled, never ran |
| `ios-memory` | 46506713338, 1, 142158838540 | 46507169530, 1, 142160426057 | cancelled, never ran |

- Cancelled for want of a runner (empty `runner_name`, read from the jobs lists): `app-bundle` on B and C in attempts 1
  and 2; `ios-smoke` on B in attempt 1 and on C in attempts 1 and 2; `ios-smoke` and `ios-memory` on R.
- Later attempts list the jobs that had already succeeded under new job ids with attempt 1's start and end times and
  runner names **[read]**. I used attempt 1's ids for those and did not download the copies.
- Each log is in its own directory under this session's scratch; the scripts are in another. 18 logs, counting M's
  `app-bundle` (job 135387284420, commit 6cdab88) which the coder's report used as a stand-in.
- No log holds a Kotlin compile-error line: 0 lines matching the timestamp then `e: ` in every one of the 17 B, C and R
  logs **[computed]**. Every framework and bundle log of B, C and R holds its `BUILD SUCCESSFUL` and, for the bundle,
  `** BUILD SUCCEEDED **`, so the results below are from builds that compiled.
- This review's own pushes touch only `docs/` and started no run: the branch's run list held only the four B and C runs
  after the first push **[read]**.

## 3. Question 1: the diff

`git diff e427d84..272e607` **[computed]**: eight files, as RECORD -227 says.

- `gradle/libs.versions.toml`: one version line with a three-line comment, one library line.
- `app/build.gradle.kts`: one `implementation` line and a comment, in `commonMain`.
- `app/src/iosMain/.../MapEngineLink.kt`: new, eleven lines, one function.
- `app/src/iosMain/.../MainViewController.kt`: the one-expression function becomes a block that prints the line and
  returns the same view controller. `App.kt` is untouched.
- `iosApp/project.yml`: `OTHER_LDFLAGS` gains nine entries after `-framework ForagerApp`, and a comment.
- `.github/workflows/brouter.yml`: one comment line.
- `.github/workflows/app.yml`: the branch list gains `app-a2-1` with a comment; three new steps. The diff has exactly
  one removed line in the workflows, the old branch list. No existing step's `run`, `if`, name, order or exit path
  changes.
- `docs/audits/2026-11-19-app-phase-a2/a2-1.md`: the report.

Placement **[read, `app.yml` at 272e607]**: the framework gate is at line 123, after "The framework, its binary and
lipo -info" (102) and before the non-gating record step (137). The two bundle gates are at 310 and 328, after "The
colour check on after.png (gating)" (300) and before the non-gating print step (337). Nothing is made non-fatal: no new
`continue-on-error`, and the `|| true` forms inside the new steps guard only the printing greps and the `nm` call, with
the decision taken by a separate `grep -q` that fails closed.

Is it what the dispatch allows? The dispatch lists no files; it asks for "the wrapper as a dependency of the app,
linked into the framework and the app bundle. No map composable, no style, no network. A1's screen and gates
unchanged." Three things go beyond a bare dependency line, all disclosed by the coder and accepted by the planner in
RECORD -227: the call and its printed line in app code, the linker flags, and the `brouter.yml` comment. I find
nothing undisclosed. A1's screen (`App.kt`) and A1's gate steps are unchanged.

Two small points, neither blocking:

- The second bundle gate is skipped, not failed, when `UDID` is empty (`app.yml:329`). That cannot make a red job
  green, because `UDID` is empty only when "Create and boot" failed, which fails the job. It is the same condition A1's
  own later steps use.
- The first bundle gate writes the whole `nm` listing into `build/a1-3/`, which is uploaded. The `a1-3-simulator`
  artifact grew from 2,906,372 bytes on B to 4,540,489 on C (`/runs/<id>/artifacts`) **[read]**. Harmless, and it is
  what let this review look inside the app (section 5).

## 4. Question 3: baseline against change, my own extraction

**How [computed].** A script of this session reads each log, drops the echoed script lines, and collects every
`<testsuite ...>` line with its four counts, every `<testcase name= classname=>` line with the suite it sits under,
every `<failure`, `<error` or `<skipped` element, and the `TOTAL:` and `OK` lines. The sample for each figure is the
whole of the one log named in section 2.

| Job | Suites B / C | Tests B / C | Failures, errors, skipped | Suite lists equal | Case lists equal |
|---|---|---|---|---|---|
| `jvm` | 116 / 116 | 262 / 262 | 0, 0, 0 on both | yes, same order | yes, 262 distinct cases each |
| `jvm-production` | 2 / 2 | 3 / 3 | 0, 0, 0 on both | yes | yes |
| `ios-smoke` | 32 / 32 | 68 / 68 | 0, 0, 0 on both | yes | yes, 68 distinct cases each |
| `ios-memory` | 5 / 5 | 5 / 5 | 0, 0, 0 on both | yes | yes, 5 distinct cases each |

- The printed totals agree with the extraction. `jvm`: `TOTAL: tests 262 ... in 116 files` (B line 1715, C line 1713).
  `jvm-production`: `TOTAL: tests 3 ... in 2 files` (436 on both) and `OK: all 2 classes ran` (554 on both).
  `ios-smoke`: `TOTAL: tests 61 ... in 30 files` (B 564, C 563) and `TOTAL: tests 7 ... in 2 files` (B 2366, C 2365),
  with `OK on the iOS simulator: all 25 classes ran` (B 2230, C 2229) and `OK: all 2 classes ran` (B 2369, C 2368).
  `ios-memory`: `TOTAL: tests 3 ... in 3 files`, then 1 in 1, then 1 in 1 (B 496, 579, 688; C 476, 559, 668), with
  `OK on the iOS simulator: all 3 classes ran` and `all 1 classes ran` (B 760 and 762; C 740 and 742).
- The sums match the totals in every job (for example 61 and 7 make the 68 case lines), so the extraction saw every
  case the jobs counted. `ios-memory` had been compared by nobody (RECORD -229); it is the same on both sides,
  simulator-checked.
- R's engine jobs were not read: its two simulator jobs never ran and the comparison is B against C.

**A1's gate lines in `app-bundle`, simulator-checked** (B attempt 3, C attempt 3, R; log line then text):

| Line | B 142219358933 | C 142199840316 | R 142162483795 |
|---|---|---|---|
| `OK: the selected Xcode is Xcode 26.2` | 179 | 179 | 179 |
| `** BUILD SUCCEEDED **` | 1298 | 1298 | 1298 |
| `OK: ForagerApp.app built unsigned for the simulator, ...` | 1387 | 1387 | 1387 |
| `OK: the control: the colour check failed on before.png (exit 1)` | 2161 | 2056 | 2287 |
| `A1: first frame drawn` | 2198 | 2094 | 2324 |
| `OK: the app printed 'A1: first frame drawn'` | 2200 | 2096 | 2326 |
| `png-region: PASS: 2530188/2530188 pixels ... within 8 of E0218A` | 2231 | 2127 | 2357 |
| `OK: the colour check passed on after.png (E0218A, tolerance 8, threshold 0.98)` | 2232 | 2128 | 2358 |

The text of each line is identical on B, C and R. So B's `app-bundle` did run in the end (attempt 3), and the coder's
stand-in from M is no longer needed. `app-klibs` on B, C and R each print both compile task headers and
`lines matching '^e: ': 0` **[read]**.
