# Dispatch 2026-12-01: the first piece's seven should-fix items, then the second shared piece (NavigationWords) on iOS

For a coder session. Governing rules: this repository's `CLAUDE.md`, and through it Forager's `CLAUDE.md`
(slayer8366/Forager, `pre-main`), including its rule on the Restricted Object. Record: RECORD -238.

## The owner's word

"Start with the should-fix items and second shared piece" (2026-12-01). Asked which file is the second piece:
**"NavigationWords (Recommended)"**. Earlier, in force: "Pin file plus fetch script (Recommended)"; "Keep going on
the port and cascade the branches so we can cleanly merge"; and "Go ahead and merge", under which `app-shared-1`
was merged into `app` at 5ca09b8.

## Bases

Branch `app-shared-2`, cut from `origin/app` at 5ca09b8. If it moved, stop. Push the branch at its base first.

The Forager half is dispatch 2026-12-01-02 in Forager (branch `shared-navigation-words`, stacked on
`shared-soil-moisture`). Part B below waits for its report, which names the commit and tree to pin. Part A does not.

## Read first, as premises to check

- `docs/audits/2026-12-01-shared-first-piece-ios-review.md` (merged into `app`): S1 to S7, each in its own words.
- `docs/research/2026-11-29-sharing-proposal.md` on `main`: finding F1 (test names Kotlin/Native refuses) and
  candidate 2.
- `shared/build.gradle.kts`, `shared/forager.pin`, `shared/test-map.tsv`, `tools/fetch-shared.sh`,
  `tools/fetch-shared-controls.sh`, `tools/shared-tests.py`, `tools/compile-gate.sh`, `tools/junit-ran.py`, and
  `.github/workflows/{shared,app,brouter}.yml` as they are at 5ca09b8.

## Part A: the seven should-fix items, against today's pin (fafdc9de2)

Each item gets a check that is shown failing once, on a build that compiled, before it is trusted. Finish lines,
the planner's; the design of each is yours, stated in the first report:

- **S1.** A push that changes only `shared/forager.pin` (or anything under `shared/`) runs every workflow whose
  result could change once something depends on `:shared`. Today that is at least `app.yml`; say whether
  `brouter.yml` needs it and why.
- **S2.** Any path under a folder named `.git` inside the fetched folder fails the fetch, whatever Gradle's default
  excludes do. A control shows it.
- **S3.** `:shared` compiles only what the pin proves. A file under this repository's own `shared/src/` outside the
  test sources fails the build, with a control, unless you find a reason it must be allowed; then stop and report.
- **S4.** A fourth control that breaks the stamp check alone and one that breaks the commit check alone, each turning
  the controls red. No new Forager commit is needed.
- **S5.** CI reads each Android class and test name in `shared/test-map.tsv` from Forager at the pinned commit and fails
  on any that is missing, with a control (a misspelt name).
- **S6.** The comparison prints OK only when both sides ran the mapped test and both passed; a red build or a test
  skipped on both sides prints a failing line. A control for each.
- **S7.** The Linux job's compile gate also names `compileTestKotlinJvm`, so "the task ran here" is checked, not only
  "no error line".

Stop after Part A's first report if an item needs a version change, a change to the engine's or the app's dependency
resolution, or a new outside service.

## Part B: NavigationWords on iOS, after the Forager half reports

- Move the pin to the commit and tree the Forager half's report names, after reading its CI run yourself. If that run
  is not green or the report stops, stop here.
- Copy `NavigationWordsTest`'s 8 tests to `kotlin.test` in this repository's iOS test sources, renamed only as far as
  Kotlin/Native requires (F1: commas and the other refused characters), every assertion unchanged, and add 8 rows to
  `shared/test-map.tsv`. Name every rename in the report.
- The degree sign and the `Float` remainder and `roundToInt` paths run on the simulator and on the JVM with the same
  results. If any case differs, that is the finding: stop and report it with both values; do not adjust a test.
- A planted change on `app-shared-2-revert`, never merged: pin Forager's `shared-navigation-words-revert` commit (its
  report names it) and show the named test red on the JVM and on the simulator, on a build that compiled.

## Evidence, for both parts

Baseline run ids before any change. For every gate: its log line in the change run, and its control's red line. The
engine's counts unchanged (jvm 262 in 116; jvm-production 3; ios-smoke 61 and 7 in 32; ios-memory 3, 1 and 1); A1's
and A2-2's gate lines unchanged. macOS runners are scarce: a job cancelled with "not acquired by Runner" is an outside
failure; rerun it with `gh api -X POST repos/slayer8366/Forager-iOS/actions/runs/<id>/rerun-failed-jobs`; never push a
commit to restart CI.

## Reports

`docs/audits/2026-12-01-shared-second-piece-ios.md`: a first report before any build file changes (premises with file
and line, each design, your prediction of every gate line, the four disclosure sections), then completed per part.
State what this does not show: nothing ran on an iPhone; the app's screens do not use the shared code; and the iOS test
copies can still drift from the Android tests in ways S5 does not catch (it checks names, not assertions).

## Rules

- Your own clone. GitHub through `gh api` REST only. No pull request. No merge. No force push, rebase, amend or reset;
  on a rejected push, fetch and merge with a message carrying the trailer.
- Nothing is written to slayer8366/Forager. Do not edit `RECORD.md` or `CLAUDE.md`. Publish nothing outside the
  repository.
- Never ignore, remove or loosen a test or a gate.
- Every commit ends with exactly `Co-Authored-By: Claude <noreply@anthropic.com>`; no model name, no session link.
- No coordinates in anything committed, and no number with four or more decimals in prose.
- Commit and push after every step. Two failed attempts on one symptom: stop and report.
- Do not hand back before the runs finish or a stop is hit. Every iOS result is "simulator-checked".
- Every claim names a file and line, a run and job, or a source, or is marked unverified.
