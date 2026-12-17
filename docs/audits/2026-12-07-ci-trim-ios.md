# Less macOS CI per feature-branch push, nothing loosened at merge

Dispatch `docs/dispatches/2026-12-07-ci-trim-ios.md` (on `records-after-236`), RECORD -343 (the owner's word), -344 (the
owner's confirmation). Branch `ci-trim`, cut from `origin/app` at `b347bb1`. Every iOS result here is "simulator-checked",
never "checked".

The owner's words:
- RECORD -343: **"Trim CI per push (Recommended)"**: "cut macOS work on feature-branch pushes, for example running the slow
  brouter iOS jobs only when brouter code changes, plus cancelling superseded runs. Full checks still run before every merge.
  Free; nothing loosened at merge time."
- The framing, 2026-12-07, relayed by the planner verbatim: "Would it be easier to test only what needs to be tested, like
  what was changed, and then have the merge be the final full check?" The planner's reading: on feature-branch pushes run only
  the jobs whose inputs changed (path-based, per workflow and where practical per job), with test-first and plant runs never
  cancelled; then exactly one full run of every gate on the branch's final head with `origin/app` already merged in,
  triggered by the planner, before the merge, so `app` never goes red; plus the full run on every push to `app`.
- RECORD -344: "Yes if we can keep it safe while trimming it, would be the best of both worlds." Safety is the bar: the path
  filters err on the side of running (when unsure whether a file feeds a job, it runs), and no gate is lost from the final
  full run.

## Part 1. The pre-build section (committed before any workflow change)

### 1.1 What runs today, on what, and for how long (read)

Durations are the medians of every completed job attempt in the last 200 runs (2026-12-05 05:37Z to 2026-12-07 05:45Z),
read with `gh api repos/<repo>/actions/runs/<id>/jobs`, success and failure counted separately (failures are similar or
shorter). No job in any of the three workflows has a job-level `if:` or `needs:`: when a workflow runs, every job in it runs,
so a workflow's trigger is each of its jobs' trigger.

| Workflow | Job | Runner | What it checks (its gating steps, in short) | Median minutes (n) |
|---|---|---|---|---|
| app | png-region | Linux | `tools/png-region.py`'s self-test | 0.1 (82) |
| app | app-klibs | Linux | both iOS klibs of `:app` compile; error counts | 1.9 (79) |
| app | app-framework | macOS | the debug framework links; MapLibre, the shared database and Room, ReturnWatch in it; the G/H wrapper, adapter and holder tests on the simulator and their XML; one SQLite (iOS's) in the test executable | 6.0 (36) |
| app | app-release-device | macOS | the unsigned Release device build; its executable scanned: manifest, required-reason APIs, no disk-space API, network tripwire, one SQLite, the device tbd | 12.9 (8) |
| app | app-bundle | macOS | the simulator app bundle; launch and the colour check, with its control; IosAlerts' two launch calls; MapLibre and one SQLite in the app's code; a2-local launch and its checks; Info.plist location and motion keys with controls; the privacy manifest with six controls; the G route, cancel and denial gates | 18.3 (64) |
| app | app-ui | macOS | the map frame's XCUITests, light and dark; every planned UI test ran | 22.2 (6) |
| shared | shared-linux | Linux | the fetch's controls and mutations; S1/SF2 (`tools/shared-reach.py`); S5; compiles and JVM tests; KSP schemas; S2/S3 and the pins' controls; byte-for-byte copies; the gates' controls | 8.0 (48) |
| shared | shared-ios | macOS | the fetch's controls; the three compiles; commonTest on the simulator and the JVM; every class ran on each; KSP schemas; mapped tests; the cross-platform and leaves comparisons with their controls | 11.4 (44) |
| brouter | jvm | Linux | the engine's JVM tests against the oracle; iOS klibs | 41.0 (36) |
| brouter | ios-smoke | macOS | commonTest on the simulator; every SIMULATOR_CLASSES class ran; the arm64 JVM step | 21.1 (36) |
| brouter | ios-memory | macOS | the memory groups, R's fallback and the stack ladder on the simulator; they ran | 58.9 (35) |
| brouter | jvm-production | Linux | the production run; both classes ran | 30.2 (36) |

macOS minutes when a workflow runs: app 59.4, shared 11.4, brouter 80.0; all three 150.8.

Triggers today (read from the three files at `b347bb1`):
- **app.yml**: `push` only, on a hand-kept list of 26 branches (`app` and 25 feature, plant and CI branches), with a
  `paths` allowlist (`app/**`, the root build files, `gradle/**`, `iosApp/**`, `shared/**`, its tools, itself). No
  `workflow_dispatch`. Every new piece adds its branches to the list, which is why every piece conflicts here at merge.
- **shared.yml**: `push` on every branch, with a `paths` allowlist (`shared/**`, its tools, `app/src/iosDatabase/**`, every
  `*.kts`/`*.gradle`/`*.toml`, the root build files, and app.yml, brouter.yml and itself, which `tools/shared-reach.py`
  reads). No `workflow_dispatch`.
- **brouter.yml**: `push` on every branch with a `paths-ignore` list (`docs/**`, `app/src/**`, `iosApp/**`, app.yml,
  shared.yml): it runs unless every changed file is ignored. Also `pull_request` (unfiltered). No `workflow_dispatch`.
- No workflow has a `concurrency` key: a superseded run always runs to the end.
- GitHub's path filter is a two-dot diff of a push's `before` and `after`; for a new branch, against "the parent of the ancestor
  of the deepest commit pushed" (GitHub's workflow syntax, "Git diff comparisons"; a push of more than 1,000 commits always
  runs). A push to `app` is filtered the same way, so today a merge whose changes are all under `app/src/` does not run brouter on `app`.

What actually ran: 96 head commits in those 200 runs, 91 of them on feature branches. Per head: all three workflows 46,
app only 38, app and shared 10, brouter and shared 2. What started brouter on its 46 heads (files changed against the
parent, not ignored by brouter.yml): a `.github/workflows/brouter.yml` comment line 16 times (the "touch" lines coders add
so the engine runs on a head), a file under `shared/` 12 or more, `app/build.gradle.kts` 7, `gradle/libs.versions.toml` 4,
and app-only tools (`tools/xcresult-tests.py` 3, `tools/network-tripwire.py` 2, `tools/privacy-manifest-check.py` 2,
`tools/g-location-check.py` 1). shared ran on most app.yml edits, because each feature's first push adds its branch to
app.yml's list and app.yml is in shared.yml's `paths`.

**Before, per typical feature push** (91 feature heads that started a run, each workflow at its median above): mean
**103.4** macOS minutes, median 70.8. Superseded runs: 23 runs on feature branches with no test-first or plant marker were
still running or queued when the next push to the same branch started a run of the same workflow; they used 885 of the
5,591 feature-branch macOS minutes in the window (another 563 were superseded runs that carried a marker and must finish).

### 1.2 The proposal

1. **Feature-branch pushes keep GitHub's own path filters, as they are.** The `paths` and `paths-ignore` lists stay where
   they are and in the shape `tools/shared-reach.py` reads (S1, SF2, SF-3 unchanged): they already run a workflow only when
   one of its inputs changed, and they err on running (brouter.yml is an ignore list: any file it does not name runs it).
   What made feature pushes run more than their inputs was not the filters but two habits the merge-time full run makes
   unnecessary: the branch-list edits to app.yml (which also start shared.yml) and the touch lines in brouter.yml.
   - app.yml's branch list becomes patterns: `app`, `app-*`, `ci-*`. Every branch in today's list matches one. A branch
     matching `app-*` that is not in today's list (the old `-revert` and `-control` branches) will run app.yml on its next
     push: more running, never less. No piece needs to edit app.yml to be built any more.
   - No touch lines: brouter.yml's header says a head no longer needs one, because the full run (3) covers every head that
     is merged.
   - brouter.yml's ignore list gains six app-only tools, each read only by app.yml (`git grep` finds no other reader outside
     `docs/`: not brouter.yml, not shared.yml, not any build script, not another tool): `tools/png-region.py`,
     `tools/png-region-test.py`, `tools/g-location-check.py`, `tools/privacy-manifest-check.py`,
     `tools/network-tripwire.py`, `tools/xcresult-tests.py`. Their first path segment is `tools`, so `tools/shared-reach.py`'s
     shared/ coverage rule is not touched. Nothing else is narrowed.
   - Per job: not done. All four macOS jobs in app.yml build the app from `:app`, `:shared` and `iosApp/`; brouter's two iOS
     jobs build the engine from the same Gradle build. No file under their inputs can be shown to feed one job and not the
     others, so a per-job filter would be a guess, and the rule is that a guess runs. Splitting a job so a cheap failure
     stops an expensive one: not done either. app-klibs (Linux, 2 min) failed 2 times in the window; app-framework failed 37
     times, and on those runs app-bundle passed 29 times: its failures are its own gates (often a test-first red), not a
     broken build, and making the others wait on it would hide their results on a red-first run.
2. **Superseded feature pushes are cancelled; test-first, plant and every non-feature run are not.** Each of the three
   workflows gets a `concurrency` group with `cancel-in-progress: true`. Cancellation only happens inside one group, and a run
   that must finish is given a group of its own (its run ID), so no later push can cancel it. A run gets its own group when
   any of these holds: the event is not a push (a manual dispatch, the full run, a pull request); the branch is `app`; the
   branch name contains `-plant`, `-revert`, `-control` or `probe`; or the head commit's message contains `predicted red`,
   `plant`, `test-first`, `red-first` or `[keep-run]` (GitHub's `contains` ignores case). Every test-first commit in `app`'s
   history read for this says "(predicted red ...)", so today's habit is already the marker; `[keep-run]` is for any other
   run a coder needs to finish. Every other push to a feature branch shares the group `<workflow>-<branch>-push`, so a newer
   push cancels the older run of the same workflow on the same branch, never another branch's. Runs started from workflow
   files without this key (every branch until it merges `app`) are untouched.
3. **The merge-time full run.** A new workflow `full.yml` with `workflow_dispatch`. The planner, on the branch's final head
   with `origin/app` already merged in, runs `gh workflow run full.yml --ref <branch>`. It refuses unless the head contains
   `app`'s head, then dispatches app.yml, shared.yml and brouter.yml on that ref (each gains `workflow_dispatch:`; a
   dispatched run has no path filter and every job of it runs), and prints the three run IDs, refusing if a dispatched run
   is not on the same commit (the branch moved). Those three runs green is the merge condition. The planner may also dispatch
   any one workflow directly (`gh workflow run <file> --ref <branch>`): that is a full run of it too.
4. **Every push to `app` runs every gate.** `full.yml` also runs on every push to `app`: it waits a minute, asks the API which
   of the three workflows already has a push run for that commit (their path filter matched), and dispatches the others on
   `app`. So each workflow runs once in full on every `app` commit, whatever it changed. A race (the API slow to show a run)
   can only start a second run, never none.

What this does not change: no step, check, control or `if:` inside any job; no runner, Xcode, timeout or cache key; the
cache saves stay on a green push to `app` (a dispatched run on `app` does not save, as the push run there does).

Where each gate runs, after:

| Gate (job) | Feature-branch push | Final full run (planner, before merge) | Push to `app` |
|---|---|---|---|
| png-region, app-klibs, app-framework, app-release-device, app-bundle, app-ui | when the push changes a file in app.yml's `paths` (unchanged list) | always | always (push run, or dispatched) |
| shared-linux, shared-ios | when the push changes a file in shared.yml's `paths` (unchanged list) | always | always |
| jvm, ios-smoke, ios-memory, jvm-production | unless every changed file is in brouter.yml's ignore list (today's list plus six app-only tools) | always | always |

None is lost from the final full run: a `workflow_dispatch` run has no path filter and no job in the three workflows has a
condition, so every job of every workflow runs on that commit.

The estimate, after (the same 91 heads, each push re-read with the branch-list edit and the brouter touch lines removed and
the six tools ignored): mean **78.3** macOS minutes per feature push (median 59.4: a typical push runs app only), and the
superseded-run cancellations remove up to 885 more of the window's 5,591 (up to about 9.7 per push), so about **69-78**
against 103.4. Added: one full run per merged branch (150.8) and, per merge to `app`, the workflows its diff did not start.
Not estimated: the queue wait, which falls with the minutes but depends on how many coders push at once.

The test-first plan (part 2 reports each):
- **A skip and a run, planted.** A throwaway branch `ci-trim-plant` from `ci-trim`: one commit changing only a comment in
  `tools/xcresult-tests.py`, predicted: app.yml runs (its `paths`), shared.yml and brouter.yml do not start (not in shared's
  `paths`; in brouter's new ignore list). This is the planted control that a change which should trigger a job does: the
  same push run on today's files would also have run brouter.
- **A docs-only push** on `ci-trim-plant`: predicted no run of any of the three.
- **Concurrency**, on a throwaway branch `ci-trim-conc` (no `-plant`, so the rule is the commit marker's): three pushes each
  changing a comment in `tools/png-region-test.py` (app.yml only), the first with `predicted red` in its message, the next
  two without. Predicted: the first run is not cancelled by either later push; the second is cancelled by the third. The
  test runs are cancelled by hand afterwards if still queued (this branch's runs only).
- **The full run:** `full.yml` dispatched on `ci-trim` itself (it carries `app`'s head): predicted three dispatched runs on
  the head, every job of each run, green. And a refusal control: `full.yml` dispatched on a branch that does not contain
  `app`'s head, predicted refused before any dispatch.
- **Every existing gate unchanged:** the pushes of the workflow changes run all three workflows (each file is in its own
  workflow's inputs), green, with the S1/SF2/SF-3 gate and its controls in shared-linux green on the new files.

Coordination: after this merges, a new piece needs no edit to app.yml to be built, and no touch line in brouter.yml; a
branch's runs follow the new rules once it has merged `app`.

## Part 2. What was built, and what the runs showed

Commits on `ci-trim`: `6ab3192` (part 1), `85267c3` (the workflows and `full.yml`), `b31b44b` (brouter.yml ignores
`full.yml`, which builds nothing: added after part 1, the one change to its proposal; without it a change to `full.yml`
alone would start the engine), and this part.

What changed, file by file:
- `app.yml`: `branches: [app, 'app-*', 'ci-*']` in place of the list and its 23 comment lines; `workflow_dispatch:`; the
  `concurrency` key. Its `paths` list is as it was.
- `shared.yml`: `workflow_dispatch:`; the `concurrency` key. Its `paths` list is as it was.
- `brouter.yml`: seven ignore entries (the six app-only tools, `full.yml`), each after the existing five; `workflow_dispatch:`
  after `pull_request:` (so `pull_request:` still follows the push block, as `tools/shared-gate-controls.sh`'s SF-3 copies
  expect); the `concurrency` key; a header line saying a head needs no touch line.
- `full.yml`: new, as part 1, 1.2 (3) and (4).
No step, check, control or condition inside any job changed. `tools/shared-reach.py` passes on the new files, and its
S1, SF2 and SF-3 controls in `tools/shared-gate-controls.sh` were each refused as before, run locally on this tree (the
later S5 to S7 controls need the build's outputs and run in shared-linux).

### 2.1 The controls (each run ID read from `gh run list`)

| Control | Push or dispatch | Predicted | Seen |
|---|---|---|---|
| Plant 1, a run and two skips (`ci-trim-plant` at `aed58ec`): a comment in `tools/xcresult-tests.py`, and `full.yml`'s push trigger set to this branch so it stands in for `app` | push | app.yml starts; shared.yml and brouter.yml do not (today's brouter.yml would have started: the file was not ignored); `full.yml` dispatches the two the push did not start | app push run 47760657952 started; no push run of shared or brouter on `aed58ec`; `full` run 47760658350 printed "app.yml: the push started it", dispatched shared 47760798079 and brouter 47760801413, each checked on `aed58ec`. As predicted |
| Plant 2, a docs-only push (`ci-trim-plant` at `14fc1a4`), `full.yml` back to `app` alone | push | no run of any workflow | `gh run list --commit 14fc1a4…` lists none. As predicted |
| Concurrency (`ci-trim-conc`): three pushes, each a comment in `tools/png-region-test.py` (app.yml only); the first's message holds "predicted red", the others none of the markers | push x3 | the first run is not cancelled by either later push; the second is cancelled by the third | run 47760918891 (`6b82e73`, marked) still queued after both later pushes; run 47760942833 (`5e40304`) cancelled when run 47760958416 (`0a773f2`) started. As predicted |
| Refusal (`ci-trim-stale-control` at `ca8bd57`: `app`'s first parent before `b347bb1`, plus `full.yml`) | `gh workflow run full.yml --ref ci-trim-stale-control` | `full.yml` refuses before any dispatch | run 47761125513 failed: "FAIL: ci-trim-stale-control at ca8bd57… does not contain app's head b347bb1…"; nothing dispatched. As predicted |
| The full run on this branch (`ci-trim` at `b31b44b`) | `gh workflow run full.yml --ref ci-trim` | `full.yml` dispatches all three on `b31b44b`; every job runs; green | `full` run 47760890247: "OK: ci-trim at b31b44b… contains app's head b347bb1…", app 47760909478, shared 47760912565, brouter 47760916409, each on `b31b44b`. At 09:58Z: shared and brouter green (all six jobs); app's app-klibs, png-region, app-framework and app-ui green, app-release-device and app-bundle still queued for a macOS runner since 06:04Z |

The superseded-run rule also showed itself unasked: `85267c3`'s message names "test-first" and "plant" (it describes the
rule), so its runs took a group of their own and `b31b44b`'s did not cancel them. The marker words are broad on purpose
(when unsure, a run finishes); the cost is that a commit describing a plant is kept too.

Cancelled by hand, this branch's and its throwaway branches' own runs only, once each had shown what it was for: the
push runs of `85267c3` (47760445252, 47760445306, 47760445309) and `b31b44b` (47760607052, 47760607070), which the full run
on `b31b44b` replaces; plant 1's three runs (its trigger was the evidence; the full run covers the same gates on a tree
that differs by one comment); the two surviving concurrency runs; and the refusal branch's brouter push run 47761098172
(that base's brouter.yml does not ignore `full.yml`). No other coder's run was touched.

### 2.2 Minutes, before and after

Per typical feature push, macOS job-minutes at each job's median (part 1): before, mean 103.4 (median 70.8) over the 91
feature heads read; after, by the same heads re-read under the new rules, mean 78.3 (median 59.4), less up to about 9.7
more from cancelled superseded runs: about 69 to 78. Plant 1 is one such push: 59.4 now against 139.4 under today's files
(app and brouter). Per merged branch, one full run is added: 150.8. Per push to `app`, every workflow its diff did not start
now runs, up to 150.8 (a docs-only merge included).

### 2.3 For the planner

The merge-time full run: on the branch's final head, with `origin/app` merged in and pushed,
`gh workflow run full.yml --ref <branch>`; its log lists the three run IDs (`gh run list --branch <branch> --event
workflow_dispatch` lists them too). Merge when all three are green on that head. The dispatch runs the branch's own copy of the
four files, which it carries once it has merged `app`. (GitHub found `full.yml` by name only after it had run once, which
plant 1's run did; until then `gh workflow run full.yml` answered 404.)

Decisions left to the planner: whether a docs-only push to `app` should start the full run (it does now, as "every push to
`app`" reads); and whether app-release-device and app-ui, the two app jobs no file can be shown to feed alone, should run on
feature pushes at all or only in the full run (35.1 of app's 59.4 minutes; not done, since it is not path-based).

## Part 3. The owner's two answers (RECORD -347)

The owner, verbatim: **"Yes, final check only"**: app-release-device and app-ui run only in the full check (full.yml's
dispatches and pushes to `app`), not on feature-branch pushes; and **"Skip for docs-only (Recommended)"**: a push to `app`
that changes only `docs/` does not run the full check. Both answered the two questions part 2, 2.3 left to the planner.

Built in `95d81c9`:
- app.yml: app-release-device and app-ui each gain one job-level line,
  `if: github.event_name == 'workflow_dispatch' || github.ref == 'refs/heads/app'`. Their steps are unchanged. app.yml has
  no other trigger, so they run on a manual dispatch, on `full.yml`'s dispatches and on every push to `app`, and are skipped on
  any other push.
- full.yml: its push trigger gains `paths-ignore: ['docs/**']`, so a push to `app` whose every file is under `docs/` starts
  nothing (app.yml's and shared.yml's `paths` never named `docs/`, and brouter.yml ignores it, so none of the three starts on
  such a push either). Any other push to `app` runs it as before.

Where each gate runs, from `95d81c9` (part 1's table, with the two jobs moved):

| Gate (job) | Feature-branch push | Final full run | Push to `app` outside docs/ | Docs-only push to `app` |
|---|---|---|---|---|
| png-region, app-klibs, app-framework, app-bundle | when app.yml's `paths` match | always | always | none |
| app-release-device, app-ui | never | always | always | none |
| shared-linux, shared-ios | when shared.yml's `paths` match | always | always | none |
| jvm, ios-smoke, ios-memory, jvm-production | unless every changed file is ignored | always | always | none |

The final full run still runs every job of every workflow: a dispatched run has no path filter, and the only two job
conditions admit `workflow_dispatch`.

### 3.1 The controls

| Control | Predicted | Seen |
|---|---|---|
| A feature push: `95d81c9` itself on `ci-trim` (it changes app.yml, so app.yml and shared.yml start) | app.yml's app-release-device and app-ui skipped, the other four queued or run | app run 47798351156: app-release-device and app-ui "completed skipped" at once, app-framework and app-bundle queued, png-region green. As predicted |
| A docs-only push to a stand-in for `app`: `ci-trim-docs-stage` at `92ab6b1` sets `full.yml`'s push branches to `[app, ci-trim-docs-plant]` (pushed under the stage's name, so its own push matches nothing), then `ci-trim-docs-plant` at `cc4d977` adds one file under `docs/` | no run of full, app, shared or brouter on either commit | `gh run list --commit` lists none for `92ab6b1` and none for `cc4d977`. As predicted |
| Its positive: `bd6dcca` on `ci-trim-docs-plant`, a comment in `full.yml` (outside `docs/`) | full runs and dispatches all three (no push run of any) | full run 47798472815 green: dispatched app 47798662086, shared 47798666391, brouter 47798670237, each checked on `bd6dcca`. As predicted |
| The full run on this branch's head | every job of the three runs, app-release-device and app-ui included; green | `full` 47798807442 dispatched app 47798826443, shared 47798830797 and brouter 47798836582 on `e266aec`; app and shared green, every job `success` (app-release-device and app-ui included); brouter's ios-smoke still queued at hand-back. Superseded by part 4's run |

Cancelled by hand, my own runs only: the feature push's app and shared runs (47798351156, 47798351194; the skip was the
evidence, the full run replaces them) and the positive control's three dispatched runs (their dispatch was the evidence).

### 3.2 Minutes, after RECORD -347

Per typical feature push, the same 91 heads re-read: app now costs 24.3 macOS minutes when it runs (app-framework and
app-bundle), so mean **44.7** (median 24.3), less up to about 9.7 from cancelled superseded runs: about **35 to 45**, against
103.4 before. Per merged branch, the full run (150.8) is unchanged; per docs-only push to `app`, nothing.

## Part 4. The review's fixes (RECORD -349)

The review: `docs/audits/2026-12-07-ci-trim-ios-review.md` on `review-ci-trim` (nothing blocking; S1, S2 should-fix; N1 to
N7 notes). The owner, verbatim (RECORD -349): **"Wait and give the verdict (Recommended)"**. Built in `6e2138c`:

- **S1, the verdict.** `full.yml` no longer goes green on dispatching. After finding the three runs it runs
  `tools/full-verdict.py`, which polls them every minute and passes only if each is on the dispatched commit, concluded
  `success`, and every job in it concluded `success`; a `skipped`, `cancelled` or `failure` job fails it as soon as that job
  completes, without waiting for the rest. Then, for a dispatch on a branch, it fetches `app` again and fails if the head no
  longer contains `app`'s head (`app` moved). The job's timeout is 360 minutes, a hosted runner's limit; a run still queued
  then is red, never green. So `full` green is the merge condition by itself.
- **S2, the push-to-`app` count.** The "did the push start it" query now asks for push runs on `branch=app` at the commit, and
  counts only runs not `cancelled`, `failure` or `startup_failure`; it takes the latest such run's ID, and the verdict waits
  on it as on a dispatch. A cancelled, failed or refused push run is replaced by a dispatch.
- **N2, the concurrency markers.** The exemption reads every commit message of the push
  (`join(github.event.commits.*.message, ' | ')`) as well as the head commit's, and the markers are now `predicted red`,
  `predicted-red`, `plant`, `test-first`, `test first`, `red-first`, `red first` and `[keep-run]`.
- `tools/full-verdict.py` is read only by `full.yml`, so brouter.yml ignores it as it ignores `full.yml`.
- The report's "see 3.2" slip (3.1, the full-run row) is replaced by that run's IDs and state.
Not changed: N1 (the oldest-first pick of a dispatched run; the SHA check still holds, and the verdict then reads the run it
names), N3 to N7 (notes, no change asked).

Local checks of `tools/full-verdict.py --once` against existing runs: app 47798826443 and shared 47798830797 on `e266aec`,
exit 0, "every job success"; app 47798351156 (a feature push, jobs cancelled and skipped) exit 1; app 47798826443 against
another commit, exit 1 ("is on e266aec…, not b31b44b…"); a failed app run, exit 1 ("job app-ui concluded failure"); brouter
47798836582 while queued, exit 3 ("queued, 3 of 4 jobs done").

### 4.1 The controls

| Control | Predicted | Seen |
|---|---|---|
| A failed job: `ci-trim-red-plant` at `0ee0f84`, `tools/png-region-test.py` exits 1 before any case; `full.yml` dispatched on it | `full` red on png-region's failure, without waiting for the macOS jobs | `full` 47820163851 failure: "FAIL: app run 47820209320: job png-region concluded failure", shared and brouter still queued. As predicted |
| A skipped job: `ci-trim-skip-plant` at `8e19014`, app.yml's png-region given `if: github.event_name == 'push'`; `full.yml` dispatched on it | `full` red on the skipped job | `full` 47820168230 failure: "FAIL: app run 47820196749: job png-region concluded skipped". As predicted |
| S2: `ci-trim-s2-stage` at `b586b20` names `ci-trim-s2-plant` in `full.yml`'s push trigger (pushed under the stage's name); `ci-trim-s2-plant` at `e6258b4` changes a comment in `tools/png-region-test.py`, and its app push run 47820355893 is cancelled by hand within ten seconds | `full` does not count the cancelled run and dispatches app (and shared and brouter, which the push did not start) | `full` 47820355717: "app.yml: dispatched on ci-trim-s2-plant", then shared and brouter; runs 47820570688, 47820575763, 47820580017 on `e6258b4`. I then cancelled those three, and the verdict failed on the cancelled jobs ("job app-ui concluded cancelled"), as a cancelled run must |
| N2: `ci-trim-conc2`, one push of `9b45dc7` (message holds "red first") then `74aefc0` (unmarked, the push's last), then two unmarked pushes `0287968` and `2180f32` | the first push's run is not cancelled by either later push (the marker is on a commit that is not the last); the third push's run is cancelled by the fourth | run 47820408867 (`74aefc0`) still queued after both later pushes; run 47820444257 (`0287968`) cancelled when 47820470387 (`2180f32`) started. As predicted |
| The full run on this branch's head | green: every run on the head, every job `success`, `app` not moved | the run ID is in the hand-back (this file is part of the head it runs on) |

Cancelled by hand, my own runs only: the push runs of `6e2138c` (47819991298, 47819991359, 47819991437) and of the plants
(47820142425, 47820146982, 47820147061), the plants' dispatched runs once their verdict was in (47820196749, 47820201557,
47820207297, 47820209320, 47820214094, 47820218448), the S2 plant's (above), the N2 runs 47820408867 and 47820470387, the
superseded full-run brouter 47798836582 on `e266aec`, and the full run dispatched on `6e2138c` (`full` 47820061655, app
47820082899, shared 47820086818, brouter 47820090475), replaced by the run on the head that carries this part.

## Part 5. macOS 15 runners (RECORD -355): the pre-build section

The second full check on `19f508f` (`full` 47859609021) timed out red with nothing failed: GitHub's macOS 26 arm64 pool
could not place its jobs ("not acquired by Runner… capacity constraints"). The owner, verbatim (RECORD -355): **"Try macOS 15
runners (Recommended)"**.

### 5.1 What the macOS jobs depend on (read)

Seven jobs run on `macos-26` (arm64): app-framework, app-release-device, app-bundle, app-ui (app.yml), shared-ios
(shared.yml), ios-smoke and ios-memory (brouter.yml); `app-diagnose.yml` (manual, diagnostic only) is an eighth. Their last
green runs were on image `macos-26-arm64` 20261130.0538.1 (app 47798826443, shared 47798830797 on `e266aec`; brouter
47760916409 on `b31b44b`). What each one selects and needs:
- **The four app jobs** select Xcode 26.2 (`sudo xcode-select -s /Applications/Xcode_26.2.app`) and fail unless
  `xcodebuild -version` says "Xcode 26.2". app-bundle gates on a device type "iPhone 17" and the runtime
  `com.apple.CoreSimulator.SimRuntime.iOS-26-2`, and creates `a1-sim` from them; app-ui creates `ui-sim` from the same pair.
  app-framework's simulator tests (`:app:iosSimulatorArm64Test`) run on the device Gradle picks. app-release-device builds
  for devices with the iOS 26.2 SDK and its `libsqlite3.tbd`.
- **shared-ios, ios-smoke, ios-memory** select Xcode 26.0.1 (the path only; the step prints `xcodebuild -version` and the
  runtimes but does not compare them) and run `iosSimulatorArm64Test` on the device Gradle picks.

GitHub's image READMEs (read 2026-12-07 from `actions/runner-images`, `images/macos/`):

| | macos-26-arm64 20261130.0538 | macos-15-arm64 20261130.0572 (macOS 15.8.2) |
|---|---|---|
| Xcode 26.2 at `/Applications/Xcode_26.2.app` | yes (17C52) | yes (17C52) |
| Xcode 26.0.1 at `/Applications/Xcode_26.0.1.app` | yes (17A400) | yes (17A400) |
| iOS simulator runtimes | 26.2, 26.4, 26.5 | 18.5, 18.6, 26.0, 26.1, 26.2 |
| iPhone 17 on iOS 26.2 | yes | yes |
| iOS 26.2 SDK (device and simulator) | yes | yes |

So every Xcode path, SDK and named simulator the gates use exists on macos-15, and the default Xcode is not used. What can
differ: the runtime Gradle's own simulator tests land on (on macos-26 the newest runtime is 26.5; on macos-15 it is 26.2),
so values the iOS runtime supplies may differ in recorded lines, for example the database tests' `sqlite_version`
(3.51.0 on macos-26), which is iOS's own libsqlite3; and the host macOS (15.8.2 against 26.x) under the simulator.

### 5.2 The proposal

1. The seven jobs, and `app-diagnose.yml`, take their label from one place:
   `runs-on: ${{ vars.IOS_MACOS_RUNNER || 'macos-15' }}`. The default in the files is `macos-15`; setting the repository
   variable `IOS_MACOS_RUNNER` (for example back to `macos-26`) switches every job without a commit. Nothing else in any job
   changes.
2. Loud checks before the build, one per job, added after each Xcode selection: fail unless `xcodebuild -version`'s first line
   is the Xcode the job pins (26.2 or 26.0.1; the app jobs already do this), and unless `xcrun simctl list runtimes` lists an
   available iOS 26.2 runtime (the one runtime both images share, and the one app-bundle and app-ui create their simulators
   from); each prints the runner image and the runtimes. These add checks; they change no existing one.
3. A recorded, not gating, line after each Gradle simulator test task: the booted simulator devices and their runtime, so the
   runtime the tests ran on is in the log.
4. The comparison, after a full run on macos-15: for every macOS job, its gating OK/FAIL lines and test counts (JUnit totals,
   classes run, mapped tests, the comparisons) against the macos-26 runs above, line by line where the text should be equal,
   and each difference named. If a difference changes what a gate asserts (rather than a recorded value such as a version),
   I stop and ask before going further.

### 5.3 What was built (RECORD -355, -356)

- `4177227`: every macOS job, and `app-diagnose.yml`, runs on `${{ vars.IOS_MACOS_RUNNER || 'macos-15' }}` (the repository
  variable is not set; setting it, for example to `macos-26`, moves every job without a commit). Before each build,
  `tools/ios-sim-check.sh` fails unless the pinned Xcode (26.2 or 26.0.1) is the one selected and an iOS 26.2 simulator runtime
  is available, and records the host macOS and image. No existing step or assertion changed.
- Read before any run, from kotlin-gradle-plugin 2.4.21 (`XcodeDefaultTestDevicesValueSource`): with no device set, the
  simulator tests take the first device of the first iOS runtime `xcrun simctl list devices available` lists. On macos-26
  that is iPhone 17 Pro on iOS 26.2; on macos-15 it is iOS 18.5. The planner's ruling (RECORD -356): the tests stay on iOS
  26.2. No runner was spent showing the red; the first macos-15 verdict run (`full` 47930640779) was cancelled before any
  macOS job started.
- `96d2176`: the build files (`app/`, `shared/`, `brouter/build.gradle.kts`) set every `KotlinNativeSimulatorTest`'s `device`
  from `IOS_TEST_SIMULATOR` when it is set (a local build keeps the plugin's choice). In the four jobs with Gradle simulator
  tests (app-framework, shared-ios, ios-smoke, ios-memory), `ios-sim-check.sh --gradle-device` finds the image's own iPhone 17
  Pro under iOS 26.2 (the model macos-26's default took), fails if there is none, exports its UDID as `IOS_TEST_SIMULATOR`,
  and records the device the plugin would have taken. A recorded step after each Gradle simulator run (`--after`, never
  failing) prints that device's runtime and state. This replaces 5.2 (3)'s recorded line. `tools/shared-reach.py` needed no
  change (the new lines name no project); shared-linux ran it and its controls green on `96d2176`.

### 5.4 The comparison: macos-15 against the last green macos-26 runs

`full` 47931203812 on `96d2176`, green: app 47931231188, shared 47931235355, brouter 47931239820, every job `success`, image
`macos-15-arm64` 20261130.0572.1 (macOS 15.8.2). Against app 47798826443 and shared 47798830797 (`e266aec`) and brouter
47760916409 (`b31b44b`), image `macos-26-arm64` 20261130.0538.1. Every job log read in full; lines compared after removing
timestamps, durations, UDIDs, runner temporary paths, JUnit `timestamp`/`hostname`/`time` attributes and nanosecond clocks.

| Job | Test suites / tests / skipped / failed (macos-26 → macos-15) | Gate and recorded lines |
|---|---|---|
| app-framework | 25 / 134 / 0 / 0 → the same 25 suites, 134 / 0 / 0 | equal, apart from the new check lines and the archive hash below |
| app-release-device | (no JUnit) | equal, apart from the new check lines and the archive hash |
| app-bundle | (no JUnit) | equal (67 OK and the 14 controls' expected FAIL texts), apart from the new check lines and the archive hash |
| app-ui | (XCUITest) | equal (every planned UI test ran, light and dark), apart from the new check lines and the archive hash |
| shared-ios | 49 / 384 / 0 / 0 → the same | equal, apart from the new check lines and the fetch controls' throwaway commit IDs |
| ios-smoke | 32 / 68 / 0 / 0 → the same; "all 25 classes ran" | equal, apart from the new check lines |
| ios-memory | the same counts (61, 7, 3, 1 tests by step); "all 3 classes", "all 1 classes" | equal, the stack ladder's lines included (MP64-0002, deepest 3378, every thread size) |

The device: every simulator job printed "OK: the simulator tests run on iPhone 17 Pro, iOS 26.2, 7A2652BF-…", and "the
device the Kotlin Gradle plugin would take with none set: -- iOS 18.5 -- | iPhone 16 Pro", the drift the pin prevents. In
app-framework the holder's FILES lines name the standalone folder `com.apple.CoreSimulator.SimDevice.7A2652BF-….Standalone`,
the pinned device, read from the test itself. iOS's own SQLite in the simulator tests: `sqlite_version=3.51.0` in all six
lines on both pools (the JVM's bundled 3.50.1 in twelve on both), as iOS 26.2's.

What differs, all recorded, none gating:
- the new lines: the host ("macOS 15.8.2 (24H232), arm64, ImageOS=macos15"), the selected Xcode, the iOS 26.2 runtime, the
  pinned device, and the plugin's default device on iOS 18.5;
- the stripped framework archives' `after` SHA-256 in strip-maplibre-sqlite's OK lines (the `before` hash, the member removed
  and the member counts are equal). It is not stable on macos-26 either: app-framework, app-bundle and app-ui on the same
  commit there printed three different `after` hashes;
- shared-ios's fetch-control commit IDs (throwaway repositories made in the job; the tree IDs are equal);
- the `--after` step's "newest file under the device's data": a file in app-framework (the frame placement test's
  preferences), none in the Kotlin-only jobs, whose standalone runs write to a temporary folder instead.
Job minutes, macos-26 → macos-15: app-framework 6 → 8, app-release-device 9 → 13, app-bundle 20 → 27, app-ui 28 → 13,
shared-ios 11 → 13, ios-smoke 21 → 21, ios-memory 61 → 57 (one run each; not a benchmark).

No gate's meaning changed. Not shown: a run on macos-26 since the device pin (no macos-26 capacity; it would take
`IOS_MACOS_RUNNER=macos-26` around one dispatch); there the pin names the same model and runtime the plugin's default took.

## Part 6. Less macOS demand: the final check's brouter iPhone jobs, docs-only moves of app, no duplicate runs (RECORD -358)

The planner measured about two macOS jobs running at a time across both pools, so demand has to fall. The owner, verbatim
(RECORD -358): **"Dedupe + one piece at a time (Recommended)"**, which includes: "The final check skips the brouter iPhone jobs
when a branch didn't change brouter (brouter is still fully checked on app)." Branch `ci-trim-2`, from `origin/app` at
`b209336`. Pre-build section, committed before any workflow change.

### 6.1 What is there now (read)

- `full.yml`, on a dispatch on a branch: checks the head contains `app`'s head, dispatches app.yml, shared.yml and brouter.yml
  on the branch, finds the three runs, waits for the verdict (`tools/full-verdict.py`: every run on the commit, `success`,
  every job `success`, a skipped job a FAIL), then fetches `app` again and fails unless the head still contains `app`'s head.
- brouter.yml's macOS jobs, ios-smoke (21 min) and ios-memory (57 to 61 min), are about 80 of the full check's 150 macOS
  minutes. Its trigger on a push is a `paths-ignore` list: it runs unless every changed file is on the list (docs, the app's
  sources and iosApp, app.yml, shared.yml, the app-only tools, full.yml and its verdict reader).
- The end check fails whenever `app` moved past the head, even by a docs-only merge: `b209336` (docs only) would have failed
  every check in flight at the time.
- A branch's own push of its final head starts its push runs (by their path filters); a full check dispatched on that head
  while they are queued starts a second copy of each. A feature push of app.yml skips app-release-device and app-ui (RECORD
  -347), so its app run is never a full check; shared.yml's and brouter.yml's push runs run every job.

### 6.2 The proposal

1. **brouter's iPhone jobs in the final check.** brouter.yml's `workflow_dispatch` gains a boolean input `ios`, default
   `true`; ios-smoke and ios-memory gain `if: github.event_name != 'workflow_dispatch' || inputs.ios`. So a push, a pull
   request, a manual dispatch and every dispatch on `app` run them as now. On a dispatch on a branch, `full.yml` runs a new
   `tools/full-plan.py brouter-ios`, which lists the files of `git diff app...<head>` and reads brouter.yml's own push
   `paths-ignore` list from the head; it answers "skip" only if the diff is not empty and every file is on that list, and
   "run" otherwise, including when the list cannot be read in the one block shape (any other shape, a `!` entry, or a
   character class or brace in an entry is "cannot tell", so "run"). On "skip", brouter.yml is dispatched with `ios=false`;
   its Linux jobs (jvm, jvm-production) still run. `full.yml` prints the decision and every file it read.
   The verdict: `tools/full-verdict.py` gains `--skip-ok <run-id>:<job>[,<job>]`. A job named there, in that run only, may
   conclude `skipped`; concluding anything else (failure, cancelled) still fails, and every other job of every run must be
   `success` as before. `full.yml` passes `--skip-ok <brouter run>:ios-smoke,ios-memory` only when it dispatched brouter with
   `ios=false`, and prints that it did. On a push to `app` nothing changes: no input, every job, no `--skip-ok`.
   `tools/full-plan.py` is read only by `full.yml`, so brouter.yml ignores it, as it ignores `full.yml`.
2. **`app` moved only by docs.** The first check records `app`'s head (`APP_AT_START`). At the end, if the head no longer
   contains `app`'s current head, `tools/full-plan.py app-moved` passes only if the head contains `APP_AT_START`, that commit is
   an ancestor of the new `app` head, and every file changed between them (`git diff --name-only`) is under `docs/`; it prints
   the files. Anything else fails as now.
3. **No duplicate runs: reuse for shared and brouter, cancel-and-replace for app, same branch and commit only.** Before
   dispatching on a branch, `full.yml` lists each workflow's push runs on that branch at that commit (`tools/full-plan.py
   push-run` decides from the API's list):
   - shared.yml and brouter.yml: a push run that is queued, in progress or concluded `success` runs every job, so it is the
     same check: it is reused (its ID goes to the verdict, nothing is dispatched). A run that failed or was cancelled is not
     reused, and a fresh dispatch replaces it. A reused brouter push run includes its iPhone jobs, so no `--skip-ok` applies.
   - app.yml: a feature push run skips app-release-device and app-ui, so it can never stand for the full check; reusing it
     and adding the two jobs would need a partial dispatch mode and a second kind of allowed skip in the verdict. Instead,
     a queued or in-progress app push run on the same branch and commit is cancelled and replaced by the dispatch (the
     dispatch runs the same four jobs and the two more). A completed one is left alone.
   Why not reuse everywhere: an app push run is not a full check. Why not cancel everywhere: a shared or brouter push run is
   one, and cancelling it would throw away minutes already spent. Only runs of the same workflow, on the same branch, at the
   same commit are touched.

The controls (run locally; no full check is dispatched, the planner slots it):
- `tools/full-plan-test.py`, also run by `full.yml` before it dispatches anything (a FAIL stops it): in a throwaway git
  repository with this tree's brouter.yml, `brouter-ios` answers skip for a change under `app/src/` and one under `docs/`,
  and run for a change under `brouter/`, `shared/`, `gradle/`, to brouter.yml itself, an empty diff, and a brouter.yml whose
  list is in flow form; `app-moved` passes a docs-only move and fails a move touching code, a non-ancestor and a head that
  lacks the start; `push-run` answers reuse, replace and dispatch for each status and workflow.
- `tools/full-verdict-test.py`: the verdict on made-up runs: two skipped iPhone jobs allowed by `--skip-ok` pass; the same
  without `--skip-ok` fail; a skipped job not named, or in another run, fails; a named job that failed or was cancelled
  fails.
- On the real history: `brouter-ios` on recent merged branches (each against its merge base with `app`), and `app-moved` on
  `24b866d..b209336` (docs only, pass) and on a code merge (fail).

### 6.3 What was built, and the controls (local; no full check dispatched, the planner slots it)

Built as 6.2, with these details:
- brouter.yml: `workflow_dispatch.inputs.ios` (boolean, default `true`); ios-smoke and ios-memory each
  `if: github.event_name != 'workflow_dispatch' || inputs.ios`. Its push ignore list gains `tools/full-plan.py`,
  `tools/full-plan-test.py` and `tools/full-verdict-test.py`, read only by `full.yml`. No step changed.
- `full.yml`, on a branch dispatch: records `APP_AT_START`; runs both control scripts before anything is dispatched (a FAIL
  stops it); for each workflow asks the API for its push runs on the branch at the commit and lets `full-plan.py push-run`
  decide (reuse a shared or brouter run that is queued, running or green; cancel and replace a queued or running app run;
  else dispatch); if brouter is to be dispatched, prints `full-plan.py brouter-ios`'s per-file reading and dispatches with
  `-f ios=false` only on "skip"; passes `--skip-ok <that run>:ios-smoke,ios-memory` to the verdict only then; at the end runs
  `full-plan.py app-moved`. A push to `app` takes none of these branches: as before, every job, no input, no `--skip-ok`.
- How the verdict treats the two jobs: they are dispatched, and conclude `skipped` by their `if:`. The verdict passes a
  skipped job only if its run ID and job name were given in `--skip-ok`; any other skipped job, in that run or another, is a
  FAIL as before, and a named job that fails or is cancelled is a FAIL. `full.yml` prints the allowance before waiting.

Controls, each predicted and seen (run locally with this tree; the same two scripts run in `full.yml`):
- `python3 -I tools/full-plan-test.py`, 30 cases, all as predicted. brouter-ios: skip for `app/src/` only, `docs/` only, and
  `app/src/` + `iosApp/` + app.yml; run for `brouter/`, `shared/forager.pin`, `gradle/libs.versions.toml`,
  `app/build.gradle.kts`, a tool not on the list, a mix of `app/src/` and one brouter file, an empty diff, brouter.yml itself,
  the list in flow form, a `!` entry, and a missing file. app-moved: pass when the head contains app, and when app moved by
  docs only; fail for docs and code, for a rewritten app, and for a head without the start. push-run: reuse for queued,
  in-progress and green shared or brouter runs (the newest live one when an older one failed); dispatch for a cancelled or
  failed one and for none; replace for a queued or in-progress app run; dispatch for a finished app run and for none.
- `python3 -I tools/full-verdict-test.py`, 9 cases on made-up runs, all as predicted: both iPhone jobs skipped and allowed,
  green; the same without `--skip-ok`, red; `--skip-ok` naming another run, red; only one of the two allowed, red; an app job
  skipped while brouter's are allowed, red; an allowed job that failed or was cancelled, red; allowed jobs that ran and passed,
  green; `--skip-ok` for a run not given, red.
- `full.yml`'s dispatch step, run with `gh` stubbed: on `app-record-screen`'s changes (33 files, all on the list) with an app
  push run queued and a shared push run running, it cancels the app run, reuses the shared one, dispatches app and dispatches
  brouter with `ios=false`; on `app-mgrs` (shared/ build files) with no push runs, it dispatches all three with the iPhone jobs;
  with a green brouter push run and a finished app run, it reuses brouter and dispatches app and shared.
- On the real history, brouter-ios against `origin/app`: app-record-screen and app-frame-part2, skip (every file on the
  list); app-night-mode, run (it touched brouter.yml); app-mgrs, run (shared/ build files); app-ellipsoid-height, run
  (`tools/clocation-guard.py`, an app-only tool not yet on brouter's list: it runs, as it should when unsure). app-moved on
  `24b866d` to `b209336` (docs only), pass; `b347bb1` to `24b866d` (code), fail.
Not shown in CI: a real `full` run in each mode; it is the planner's to slot. What it should show: on this branch (which
changes brouter.yml), "run" and both iPhone jobs.

### 6.4 The independent review's fixes: pre-build (before any code change)

The review of `ci-trim-2` at `7d1042e` asked, before the branch is checked: S1, S2, S4 below, then S3's two end-to-end runs.
- **S1, the ignore list came from the branch.** `full-plan.py brouter-ios` read brouter.yml's ignore list from the head, so a
  branch that adds its own files (or brouter.yml itself) to that list would get "skip". Fix: the list is read from `app`
  (`git show <app-ref>:.github/workflows/brouter.yml`; a failed read is "run"), and any diff that includes
  `.github/workflows/brouter.yml` is "run" whatever the list says. The command becomes `brouter-ios <app-ref> <head>` (the
  file argument goes). Test first: a planted control, a branch whose brouter.yml ignores `brouter/**` and which changes a
  file under `brouter/`, predicted "run"; it is added to `tools/full-plan-test.py` and run against the current code, where
  it must be red, before the fix.
- **S2, two full runs on one branch could take each other's dispatched runs** (each picks the oldest dispatched run of a
  workflow on the branch since its own start). Choice: a `concurrency` group on `full.yml`, not an unambiguous match. Why: an
  unambiguous match needs a marker carried by each dispatched run (an input on app.yml, shared.yml and brouter.yml, or a
  run name), which changes the three gate workflows and their triggers' files for a bookkeeping need; one full run at a time
  per branch removes the overlap at its source. The group is `full-<ref>` for a dispatch, `cancel-in-progress: false`, so a
  second dispatch on the same branch waits for the first to finish; GitHub keeps at most one waiting run per group, so a
  third dispatch replaces the waiting second (the newest is the one that matters). A push to `app` keeps a group of its own
  (its run ID): a push run waiting behind another, then replaced, would leave that `app` commit without its full run.
- **S4, more cases in `tools/full-plan-test.py`:** a rename from `brouter/` into `docs/` and from `docs/` into `brouter/`
  (both "run": the old or new path feeds brouter); a branch that merged `app` after `app` changed `brouter/` (only the
  branch's own changes count, "skip" when they are all on the list); a bad app ref and a failed git (both "run"); a quoted
  non-ASCII path under `app/src/` (predicted "skip": today git quotes it, so it reads as unlisted and gives "run" — test
  first, then read paths with `-z`); app moved by several docs-only commits, and by a code commit and its revert between docs
  commits (net change docs only: pass).
- **S3, end to end**, from the fixed head, on throwaway branches whose names end `-control`, the only two macOS runs to start:
  (a) a comment in one `app/src/` Kotlin file (outside `app/src/iosDatabase/`), then `full.yml` dispatched: predicted green,
  brouter dispatched with `ios=false`, the verdict allowing exactly ios-smoke and ios-memory; the branch's own app push run,
  if still queued, cancelled and replaced by the dispatch. (b) the same plus app.yml's png-region given
  `if: github.event_name == 'push'`, dispatched once (a) has its macOS jobs: predicted red on "job png-region concluded
  skipped". `full` 48040425810 on `7d1042e` and its three runs are cancelled when the fix is pushed; no other run.

### 6.5 The review's fixes: what was built, and the controls

`deec15f` (code; 6.4 was committed before it as `d5c584a`):
- **S1.** `full-plan.py brouter-ios <app-ref> <head>` reads the ignore list with `git show <app-ref>:.github/workflows/brouter.yml`
  (a failed read, or a list it cannot read, is "run"), and answers "run" whenever the diff includes
  `.github/workflows/brouter.yml`. `full.yml` calls it as `brouter-ios origin/app "$SHA"`.
- **S4.** Paths are read with `git diff -z` in both `brouter-ios` and `app-moved`, so git never quotes one.
- **S2.** `full.yml`: `concurrency: {group: full-<ref>-dispatch, cancel-in-progress: false}` for a dispatch; a push to `app`
  has the group `full-<ref>-<run ID>` (6.4 says why).

Test first. The two new cases were added to `tools/full-plan-test.py` against the code at `7d1042e` and run before the fix:
- the S1 plant (a branch whose brouter.yml ignores `brouter/**` and itself, and which changes `brouter/`), predicted "run":
  red, "skip: every one of the 2 changed files is on brouter.yml's ignore list";
- a new file `app/src/iosMain/kotlin/café.kt`, predicted "skip": red, "run: … (first: "app/src/iosMain/kotlin/caf\303\251.kt")",
  the quoted path.
After the fix both are green, and the whole script is 39 cases (corrected from "40": 30 before, 9 added), all as predicted, including the review's S4 cases: a rename
from `brouter/` into `docs/` and one from `docs/` into `brouter/` (both run); a branch of `app/src/` changes that merged `app`
after `app` changed `brouter/` (skip: only the branch's own changes count); a bad app ref and a bad head (both run); app's own
brouter.yml in flow form, with a `!` entry, or missing (all run); app moved by three docs commits (pass), and by docs, a code
commit and its revert (pass: the net change is docs only). `tools/full-verdict-test.py`: 9 of 9 as before. On the real
history with `origin/app`'s list: app-record-screen and app-frame-part2 skip; app-night-mode runs ("the branch changes
.github/workflows/brouter.yml itself"); app-mgrs and app-ellipsoid-height run.

**S3, not run: its prediction (a) cannot hold before this branch is merged.** A throwaway branch cut from this head carries
this branch's own change to `.github/workflows/brouter.yml` (the `ios` input) in `git diff app...<head>`, so after S1 every
such branch answers "run": (a) would be green with both iPhone jobs run, not skipped, and would show nothing about the skip
while using about five macOS jobs. (b) (a skipped png-region turns the verdict red) was shown on macOS 26 by `full`
47820168230 (RECORD -349) and is covered by `full-verdict-test.py`; started alone, it would also leave its dispatched macOS
runs going after the red. Both are left for the planner: run (a) and (b) on branches cut from `app` once this branch is
merged, where an `app/src/`-only change gives "skip".

## Part 7. msunReference's download, retried (pre-build)

Branch `ci-msun-retry`, from `app` at `94ca14f`. The planner accepted the proposal in 6.7: `tools/msun-ref/build-ref.sh` fetches
each of bionic's msun sources from android.googlesource.com with `curl -sS --fail` and no retry, and that download returned
HTTP 503 in five brouter jobs on 2026-12-08 (6.7 lists them).

The change: that one `curl` gains `--retry 3 --retry-all-errors --retry-delay 10`. To test that exact command without the
rest of the build (Java, clang, gcc), it moves into `tools/msun-ref/fetch-source.sh <url> <out>`, which `build-ref.sh` calls in
its place; nothing else in `build-ref.sh` changes. The decoding, `tools/fetch-pinned.sh`'s size and SHA-256 checks and
`sources.tsv` are unchanged: a retry can only fetch again, never let a file through that does not match its pins.

The control, `tools/msun-ref/fetch-source-test.sh`, run locally (it serves a stub on 127.0.0.1 with Python's standard
library and needs no network), each predicted:
- a source that answers 503 twice and then the base64 file: fetched on the third try, decoded, and accepted by
  `fetch-pinned.sh` against its true size and SHA-256 (three requests seen by the stub);
- the same with a wrong SHA-256 pin: fetched, and refused by `fetch-pinned.sh` (exit non-zero, the file not written);
- a source that answers 503 every time: `fetch-source.sh` fails after four requests (one and three retries);
- a test first: the old command (`curl -sS --fail`, no retry) against the twice-503 source fails on the first request.
The control is not added to a workflow (that would change brouter.yml); the branch's own brouter runs build the real
sources through the new helper. Pushed once; no full check dispatched (the planner slots it).

### 7.1 What was built, and the control

- `tools/msun-ref/fetch-source.sh <url> <out>`: `curl -sS --fail --retry 3 --retry-all-errors --retry-delay 10 -o <out> <url>`.
- `tools/msun-ref/build-ref.sh`: its one `curl -sS --fail -o "$work/dl/$name.b64" "$base/$path?format=TEXT"` line is now
  `bash "$here/fetch-source.sh" "$base/$path?format=TEXT" "$work/dl/$name.b64"`, and its comment says so. Nothing else changed:
  the decode, `fetch-pinned.sh` and `sources.tsv` are as they were.
- `tools/msun-ref/fetch-source-test.sh`: the control, run locally (about 50 s, from the ten-second retry delays). It was written
  and run before `fetch-source.sh` existed: the old command's case passed and the three helper cases were red ("No such file
  or directory"). After the helper, all four as predicted:

      OK: the old command on a twice-503 source fails: curl: (22) The requested URL returned error: 503, after 1 request(s)
      OK: a twice-503 source is fetched and accepted: 3 requests; stub.c: fetched from file:///…/new.c, matches its pins (35 bytes, SHA-256 155b3449…2c3a)
      OK: a wrong SHA-256 pin is refused: REFUSED stub.c from file:///…/new.c: stub.c has SHA-256 155b3449…2c3a, pinned 266c455a…3d4b
      OK: an always-503 source fails: after 4 requests (predicted 4): curl: (22) The requested URL returned error: 503
      OK: every fetch-source case as predicted

- The real source, fetched locally through the helper: `s_cos.c` from android.googlesource.com at bionic `06356e41`, decoded,
  "matches its pins (2167 bytes, SHA-256 b9ebcab1…d818)".
The branch changes `tools/msun-ref/`, which brouter.yml does not ignore, so its push runs brouter in full; the full check is the
planner's to slot.

## Part 8. A macOS job GitHub never placed: rerun, not red (pre-build)

Branch `ci-trim-3`, from `app` at `94ca14f`. Seen on 2026-12-08: GitHub cancels a macOS job it could not place, with the
annotation "The job was not acquired by Runner of type hosted even after multiple attempts" (level `failure`, beside a
`notice` about macOS arm64 capacity), and `tools/full-verdict.py` then fails at once on "job … concluded cancelled" while the
other jobs still run: `full` 48095028791 (ci-msun-retry: app-release-device in 48095088657, and ios-memory in the reused
brouter run 48094905511), `full` 48098200095 (app-frame-part2), app run 48077495489 (the skip control; app-release-device and
app-ui), and app-mgrs's app-ui. The job's annotations are read with `GET /repos/{repo}/check-runs/{job id}/annotations` (a
job's ID is its check run's ID; checked on 48094905511's ios-memory and 48095088657's app-release-device, both carrying that
text at level `failure`).

The change, in `tools/full-verdict.py` only (`full.yml` already grants `actions: write`, which a rerun needs):
- A job counts as **unplaced** only if it concluded `cancelled` and one of its annotations has exactly that message at level
  `failure`. A cancelled job without it (cancelled by a person, or by a concurrency group), a job that failed or was skipped
  (unless `--skip-ok` names it), and a failed job carrying the same text all stay an immediate FAIL, as today.
- An unplaced job does not fail the verdict. The verdict keeps waiting for that run to complete (its other jobs may still be
  running, and a rerun is only possible then), then reruns its failed jobs with `gh run rerun <run> --failed`, printing
  "rerun <n> of 2: run <id> (unplaced: <jobs>)", and keeps waiting on the run's new attempt. Every other rule is unchanged: a
  genuine failure anywhere is still an immediate FAIL, and the verdict still requires every job `success` (or allowed
  skipped) on the same SHA.
- Limits: at most two reruns per run, and a job unplaced on its third attempt (`run_attempt` 3) is a FAIL; so a run gets
  its first attempt and two reruns, and the review's "unplaced three times" is red.
- `--once` (a check by hand) never reruns: an unplaced job there reads "waiting: … a rerun is due", exit 3.

Test first, in `tools/full-verdict-test.py` (made-up runs; the API and the rerun stubbed), each predicted:
- unplaced, then success after one rerun: green, one rerun;
- unplaced on three attempts: red after two reruns, naming the third;
- cancelled without the annotation: red at once, no rerun;
- the annotation on a failed (not cancelled) job: red at once, no rerun;
- the annotation text at another level (`notice` only): red at once, no rerun;
- an unplaced job while its run is still in progress: no rerun yet (with `--once`, exit 3);
- an unplaced job in one run and a genuine failure in another: red at once;
- an unplaced job and `--once`: exit 3, no rerun.
`tools/msun-ref/` is not touched. Pushed once; no full check dispatched.

### 8.1 What was built, and the controls

`tools/full-verdict.py` only (no workflow file and nothing under `tools/msun-ref/` changed):
- `unplaced(job)`: true only for a job that concluded `cancelled` and whose check run's annotations include exactly
  "The job was not acquired by Runner of type hosted even after multiple attempts" at level `failure`.
- `check()`: an unplaced job does not fail the run; a run whose only jobs not `success` (or allowed skipped) are unplaced is
  "going" until it completes, then "rerun". A job unplaced on its third attempt (`run_attempt` 3) fails.
- `main()`: on "rerun", unless a genuine FAIL is anywhere in this pass (then no rerun is requested), runs
  `gh run rerun <run> --failed -R <repo>` and prints "rerun <n> of 2: <run> (attempt <k>) complete; not placed on a runner, to be
  rerun: <jobs>"; a third is a FAIL ("already rerun 2 times"). It does not rerun an attempt it has already rerun while the API
  still lists that attempt (it waits for the new one). `--once` never reruns: "a rerun is due", exit 3.

Test first. The eight cases listed in part 8 were added to `tools/full-verdict-test.py` and run against the verdict as it
was: four red as predicted for the reason predicted (unplaced then success; unplaced three times; unplaced while running;
unplaced with `--once`: each "FAIL: app run 1: job app-ui concluded cancelled", no rerun), and the four that must stay red
were red. A ninth case (the API listing the old attempt after a rerun) was added with the change. After the change, all 18
cases as predicted (9 earlier, 9 new; corrected from "19 … 10 new", the review's S2):

| Case (made-up runs, API and rerun stubbed) | Predicted | Seen |
|---|---|---|
| unplaced, then success after one rerun | green, 1 rerun | exit 0, 1 rerun |
| unplaced on three attempts | red, 2 reruns | exit 1, 2 reruns, "job app-ui was not placed on a runner on its attempt 3 either" |
| cancelled without the annotation | red at once, no rerun | exit 1, 0, "job app-ui concluded cancelled" |
| the annotation on a failed job | red at once, no rerun | exit 1, 0, "job app-ui concluded failure" |
| the text at `notice` level only | red at once, no rerun | exit 1, 0, "job app-ui concluded cancelled" |
| unplaced while the run is still in progress | no rerun until done, then 1, green | exit 0, 1 rerun |
| unplaced in one run, a genuine failure in another | red at once, no rerun | exit 1, 0, "shared run 2: job shared-ios concluded failure" (one rerun before this case's fix) |
| unplaced, `--once` | exit 3, no rerun | exit 3, 0, "a rerun is due (--once never reruns)" |
| unplaced, the API listing the old attempt twice more after the rerun | green, 1 rerun | exit 0, 1 rerun; with the wait removed, red after 2 reruns (checked, then restored) |

On the real API, `unplaced()` reads: app-release-device of 48095088657 and ios-memory of 48094905511, true (both carry the
annotation); app-framework of 48081754800 (cancelled by hand on 2026-12-08), false.
Pushed once; no full check dispatched.

### 8.2 The independent review's fixes: pre-build

The review of `ci-trim-3` at `618d848` found no way to turn a red or a cancellation green, and asked for S1 to S4 before merge.
- **S1, a transient API error ends the verdict.** `api()` raised on any non-zero `gh api` exit, and nothing caught it: a 502
  from the jobs API ended frame part 2's verdict after hours. Fix: `api()` becomes one call (`gh_api()`) wrapped in up to five
  tries, 5, 10, 20 and 40 seconds apart, on any non-zero exit (a 5xx, a rate limit, a network error alike); if the fifth fails,
  the verdict is a FAIL naming the path and the error (fail closed). The annotations read goes through the same `api()`.
- **S2.** 8.1's counts corrected (above); the new count is given in 8.3.
- **S3, more cases**, each predicted: one run with an unplaced job and a failed job, red, no rerun; the same with a plainly
  cancelled job, red, no rerun; `gh run rerun` failing, red; the annotations API failing twice then answering, the rerun goes
  ahead; the annotations API failing every time, red with the message; the exact text with a prefix or a suffix, red, no rerun.
  For S1: the jobs API failing twice then answering, continues to green; failing every time, red with the message; failing
  once right after a successful rerun, keeps waiting and ends green.
- **S4, a deadline.** `full-verdict.py --deadline-minutes N`: when N minutes have passed and runs are still pending, it prints
  each pending run (what it is waiting for) and fails; it cancels nothing. `full.yml` passes 340, before its 360-minute job
  timeout, so a slow queue ends in a readable FAIL rather than a bare timeout. Case: a run still going with a deadline of 0,
  red, naming the run.
Test first: the new cases are added and run against `618d848`'s verdict before the change. Then `origin/app` (`2a9a840`) is
merged in, the branch pushed once, and `full.yml` dispatched on it.

### 8.3 The review's fixes: what was built, and the controls

`tools/full-verdict.py`: `gh_api()` is one call; `api()` tries it up to five times, 5, 10, 20 and 40 s apart, printing each
failure, then raises `ApiError`, which the wait loop turns into "FAIL: run <id>: the GitHub API could not be read, so nothing
can be shown green: gh api <path> failed 5 times: <error>" (the annotations read uses the same `api()`). `--deadline-minutes N`
fails once N minutes have passed with runs pending, printing "still pending: …" for each, and cancels nothing; `full.yml`
passes `--deadline-minutes 340`.

Test first: the eleven new cases (8.2) were run against `618d848`'s verdict before the change. Six were red for the predicted
reason: the four API-fault cases ended in an uncaught "RuntimeError: gh api …: gh: HTTP 502: Bad Gateway" (a crash, not a
verdict), the annotations-retry case likewise, and the deadline case did not know the option; the five that must stay red were
red. The faults are injected at the `gh` command, below `api()`, so the retry itself is what is tested. After the change, all
29 cases as predicted (9 --skip-ok, 9 rerun, 11 fault and deadline):

| New case | Predicted | Seen |
|---|---|---|
| the jobs API fails twice, then answers | green | exit 0 |
| the jobs API fails every time | red, "failed 5 times" | exit 1, "the GitHub API could not be read … failed 5 times: gh: HTTP 502" |
| the jobs API fails once right after a rerun | keeps waiting, green, 1 rerun | exit 0, 1 rerun |
| an unplaced job and a failed job in one run | red, no rerun | exit 1, 0, "job app-bundle concluded failure" |
| an unplaced job and a plainly cancelled job in one run | red, no rerun | exit 1, 0, "job app-bundle concluded cancelled" |
| `gh run rerun` fails | red | exit 1, "the rerun failed: gh run rerun 1 --failed: gh: HTTP 502" |
| the annotations API fails twice, then answers | rerun goes ahead, green | exit 0, 1 rerun |
| the annotations API fails every time | red, "failed 5 times" | exit 1, "… check-runs/…/annotations failed 5 times" |
| the exact text with a prefix | red, no rerun | exit 1, 0, "job app-ui concluded cancelled" |
| the exact text with a suffix | red, no rerun | exit 1, 0, "job app-ui concluded cancelled" |
| a deadline of 0 minutes, a run still going | red, naming the run | exit 1, "still pending: app run 1: in_progress, 0 of 1 jobs done" |

Then `origin/app` (`2a9a840`, frame part 2) was merged in (no conflict; none of these files changed there) and `full.yml`
dispatched on the merged head; its run IDs are in the hand-back.

### 8.4 The first live run of the rerun: `full` 48118523464 on `5538979`

Dispatched on the merged head (8.3). shared 48118899025 green; brouter 48118904196 green with its iPhone jobs skipped and
allowed; app 48118892518 waited for runners for hours. The verdict step's own lines, verbatim (timestamps kept):

    2026-12-08T17:29:47.9901743Z Allowed to conclude skipped (RECORD -358): run 48118904196's ios-memory, ios-smoke
    2026-12-08T17:50:33.4430462Z OK: shared run 48118899025 on 55389796e25abc0d137384edf1baa25978bb094b: success, every job success (shared-linux, shared-ios)
    2026-12-08T18:14:28.6535030Z OK: brouter run 48118904196 on 55389796e25abc0d137384edf1baa25978bb094b: success, every job success (jvm-production, jvm); skipped as allowed (--skip-ok): ios-smoke, ios-memory
    2026-12-08T20:38:01.3068457Z waiting: app run 48118892518: queued, 3 of 6 jobs done; not placed on a runner, to be rerun: app-bundle
    2026-12-08T20:42:13.2215338Z waiting: app run 48118892518: queued, 4 of 6 jobs done; not placed on a runner, to be rerun: app-bundle, app-release-device
    2026-12-08T20:45:23.5173928Z waiting: app run 48118892518: queued, 5 of 6 jobs done; not placed on a runner, to be rerun: app-bundle, app-release-device, app-framework
    2026-12-08T21:16:09.2149393Z rerun 1 of 2: app run 48118892518 (attempt 1) complete; not placed on a runner, to be rerun: app-bundle, app-release-device, app-framework, app-ui
    2026-12-08T21:16:09.2150129Z waiting: app run 48118892518 (attempt 1) complete; not placed on a runner, to be rerun: app-bundle, app-release-device, app-framework, app-ui; rerun 1 requested
    2026-12-08T21:17:11.8600717Z waiting: app run 48118892518: queued, 2 of 6 jobs done
    2026-12-08T21:44:22.0925515Z FAIL: app run 48118892518: job app-ui concluded failure

So, live: all four macOS app jobs of attempt 1 were unplaced (the annotation, level `failure`), and the verdict waited for the
run to complete rather than failing at 20:38; it reran once, as `github-actions[bot]` (the run's own token; attempt 2 began
21:16:09Z); on attempt 2, app-bundle, app-release-device and app-framework passed and app-ui failed a real test
(MapFramePositionUITests.testTheDotFollowsAnInjectedLocation, line 76; the frame piece's, not this change), and the verdict
failed at once on that genuine failure. There is no "rerun 2 of 2" line: a failed job is never rerun. The end check (step 8)
was skipped after the red, as a failed step stops the job. The rule this branch adds did what it is for, and nothing in it
turned the red green.

`app` has since moved to `65ef2ab` (the height fix); the owner kept the rule "Keep the rule: re-check on the new head". It is
merged here locally and not pushed: the planner sequences ci-flaky-proven first, which will move `app` again.

## Part 9. A run that finished before its unplaced job read as finished (pre-build)

Branch `ci-trim-4`, from `app` at `ad94b90`. Seen on 2026-12-10: `full` 48599443699 on app-journal-followup `5c1c98e` ended red
on a run whose only failure was a job GitHub never placed; the coder reran by hand and all three runs went green.

### 9.1 The evidence (read)

The verdict step's lines, verbatim:

    2026-12-10T17:07:39.6189029Z waiting: app run 48599520894: queued, 3 of 6 jobs done
    2026-12-10T17:18:02.6813815Z waiting: app run 48599520894: queued, 4 of 6 jobs done; not placed on a runner, to be rerun: app-bundle
    2026-12-10T17:18:02.6814475Z FAIL: shared run 48599526945 concluded failure

The runs' first attempts as the API gives them now (`/runs/<id>/attempts/1/jobs`, and each job's check-run annotations):
- shared 48599526945, attempt 1 `completed failure`, updated 17:17:47Z: shared-linux `success` (17:10:26Z); shared-ios
  `cancelled`, completed_at 17:14:04Z, no runner, annotations "The job was not acquired by Runner of type hosted even after
  multiple attempts" (`failure`) and the capacity `notice`.
- app 48599520894, attempt 1: app-ui and app-bundle `cancelled`, completed_at 17:14:02Z, no runner, the same annotations;
  app-release-device ran 17:09–17:37Z; the run finished 17:37:47Z.

Why the verdict said "concluded failure". `check()` (`tools/full-verdict.py`, at `ad94b90`) returns that text only from its
line `if run["conclusion"] != "success": return "fail", f"… concluded {run['conclusion']}"`, which it reaches only when no
job in the jobs list is completed and not `success`. With shared-linux `success`, that means shared-ios was *not* listed as
completed at 17:18:02Z, although the run read `completed failure` (if it had been listed `cancelled` with the annotation the
verdict would have said "to be rerun: shared-ios"; listed `cancelled` without it, or `failure`, the FAIL would have named
the job). The same read shows the lag on the app side: app-ui's completed_at is 17:14:02Z, yet at 17:18:02Z the app run
counted 4 of 6 jobs done (png-region, app-klibs, app-framework, app-bundle) and app-ui was not among the jobs to rerun, so it
too was not yet listed as completed. So: the run's record finished before its unplaced job's record did (the jobs endpoint
lagged the run endpoint by minutes for jobs GitHub cancels for want of a runner), and `check()` took the run-level
conclusion as final. This is read from the log, the code and today's API answers; the lagging job record itself was not
captured at 17:18:02Z (the API now shows the settled values). Not shared.yml's shape, and the unplaced job's conclusion is
`cancelled`, not `failure`.

### 9.2 The proposal

In `check()`, a run that reads `completed` while one of its jobs does not yet read `completed` is treated as still going:
"waiting: … run reads completed but job(s) X not yet; waiting for them to settle". Only when every job reads completed is the
run-level conclusion used, as today. If the jobs still have not settled after `LAG_GRACE_SECONDS` (20 minutes) of reads, it
is a FAIL naming them. Unchanged: a job that reads `failure` (or cancelled without the annotation, or skipped and not
allowed) is a FAIL at once and never rerun; at most two reruns per run; `--once` never reruns.

Test first, in `tools/full-verdict-test.py`, with the shape of 9.1: a shared run that reads `completed failure` with
shared-linux `success` and shared-ios still `queued`, then shared-ios `cancelled` with the annotation, then green after a
rerun. Predicted before the change: "FAIL: shared run 1 concluded failure", no rerun (the live failure); after: green, one
rerun. And: the same lag never settling, with a grace of 0: red, naming shared-ios; a lagging run beside a real failure in
another job: red at once.

### 9.3 Step 2's dark screenshot after a crashed Night Mode test (a proposal, not built)

App run 48451898081: in the dark pass (app.yml, "The map frame's UI tests, dark"), NightModeUITests'
`testNightModeInADarkAppearance` taps Light partway (`settings.night.light`), and its `tearDown()` clears the stored choice by
launching with `night-mode-reset` (`NightModeUITests.swift`, `tearDown`). When the test crashed mid-test that launch did not
clear it, the stored "LIGHT" (`UserDefaultsAppThemePreferences.KEY`, `forager.theme.mode`) outlived it, and
`Step2ScreenUITests.testStep2ScreenshotsInDark` (`launchFrame([...])`, no reset) drew light in a dark simulator. Proposal:
1. Every UI test starts from a known appearance choice, not from the previous test's: `launchFrame` appends
   `night-mode-reset` by default, as it already appends `FrameLaunch.resetPlacement` (`resetNight: Bool = true`), and the one
   test that needs a stored choice to survive a relaunch (`testDarkChosenInALightAppearanceIsShownAndKeptAcrossARelaunch`)
   passes `resetNight: false` for that relaunch only.
2. app.yml clears the key before each pass as well, so even a test that launches the app another way starts clean:
   `xcrun simctl spawn "$UDID" defaults delete com.zynergylabs.forager.ios.dev forager.theme.mode || true` before the light
   pass, the dark pass and the large-text pass.
3. The Night Mode dark test runs last in the dark pass (its own `-only-testing` call after the screenshot tests), so a crash in
   it cannot touch the screenshots.
Control: a planted stored "LIGHT" (`simctl spawn … defaults write … forager.theme.mode LIGHT`) before the dark pass; predicted
today: Step 2's dark test red ("not dark"); after 1 and 2: green.

### 9.4 What was built, and the controls

`tools/full-verdict.py`, `check()`: after the per-job pass (unchanged: a job reading `failure`, `cancelled` without the
annotation, or skipped and not allowed, fails at once), if the run reads `completed` but any job does not, the run is
"going": "<run> reads completed failure, but job(s) X not yet completed; waiting for them to settle". The run's own
conclusion is used only once every job reads completed. If the jobs have not settled after `LAG_GRACE_SECONDS` (20 minutes,
counted per run attempt) it fails: "… not yet completed after 20 minutes of reads". Reruns (at most two), `--once` (never
reruns) and the API retries are as in part 8.

Test first: the two new cases were run against `ad94b90`'s verdict and were red for the live reason:
"FAIL: shared run 1 concluded failure", no rerun, in both. After the change, all 32 cases as predicted (29 from part 8, and 3
new: two in the rerun table `cases8`, one in a block of its own, the grace case; the wording corrected after the review):

| Case | Predicted | Seen |
|---|---|---|
| the run reads `completed failure` while shared-ios still reads `queued`, then `cancelled` with the annotation (9.1's data) | green, 1 rerun | exit 0, 1 rerun |
| the same lag beside a real failure (app-framework `failure`) | red at once, no rerun | exit 1, 0, "job app-framework concluded failure" |
| the lag never settles (grace 0) | red, naming the job, no rerun | exit 1, 0, "shared run 1 reads completed failure, but job(s) shared-ios not yet completed after 0 minutes of reads" |

Pushed once; no full check dispatched (the Macs are taken one piece at a time). 9.3 is a proposal only.

### 9.5 The review of `ci-trim-4`: L1 to L3 (predictions written before the runs)

The independent review of `dfc880a`: "merge", low-severity items only. `origin/app` (`a3db60ee`, the record screen) merged in
first (`0d6fb21`).
- **L1, the grace's edge.** A new case with a nonzero grace (300 s) and an injected clock (`sleep()` advances it by the poll,
  1 s; no real sleeping): the run reads `completed failure` with shared-ios `queued` on every read. Predicted: at t = 299 s
  the run is still "going" ("… not yet completed; waiting for them to settle"), at t = 300 s it is a FAIL ("… not yet
  completed after 5 minutes of reads"), exit 1, no rerun. Revert check: with the comparison made strict (`>` for `>=`) the
  case must go red (still going at 300 s); with the lag handling of `16acc30` removed it must go red ("concluded failure"
  at t = 0).
- **L2.** `LAG_SINCE` (and `ATTEMPT`) are cleared at the start of each test case, so one case's lag clock cannot carry into
  the next.
- **L3, a known gap, not built and not observed.** If a job reads `completed` + `cancelled` before its annotation is
  readable through the check-run annotations API, `unplaced()` returns false and the verdict fails at once on "job …
  concluded cancelled", with no rerun. That errs red, never green: a person reruns by hand, as before part 8. Not seen in any
  run so far (in every unplaced job read, the annotation was there when the job read cancelled); a fix would treat a
  cancelled job with no annotations at all as "not settled" for the same grace, and is left until it is seen.

What the runs showed (`tools/full-verdict-test.py`, 33 cases, all as predicted: 32 before, and the L1 case):
- L1 as predicted: "OK: L1: the grace's edge (300 s, clock injected): t=299 going, t=300 fail, exit 1 (predicted 1), reruns 0
  (predicted 0): shared run 1 reads completed failure, but job(s) shared-ios not yet completed after 5 minutes of reads".
- Revert check, the comparison made strict (`>` for `>=`): the L1 case red, "t=299 going, t=300 going" (the grace-0 case
  stays green, as 0 > 0 is false only at the first read and the next read is later). Restored.
- Revert check, `tools/full-verdict.py` as at `540b121` (before `16acc30`): the L1 case red, "shared run 1 concluded failure
  (last read at t=0)", and both part 9 lag cases red with the live message. Restored; all 33 green again.
- L2: `reset_state()` clears `LAG_SINCE` and `ATTEMPT` at the start of every `run()` and `run8()` case and before the L1
  case (the fault cases load a fresh copy of the module, so start empty).
Local only; not pushed, no full check dispatched.

### 9.6 Two full checks on one `app` head (a proposal, not built)

What happened on `a3db60ee` (read from `gh run list --commit`): the push to `app` started `full` 48713710451 (push), and the
planner dispatched `full` 48713719555 on `app` four seconds later. The dispatched one took the branch-dispatch path (its
event is `workflow_dispatch`, whatever the ref): it cancelled the app push run 48713710549 as "a feature push run of app.yml"
and dispatched app 48713770369 and brouter 48713773790, reusing shared 48713710495. The push-started one, after its 60 s wait,
found no live app push run (just cancelled) and no brouter push run, and dispatched app 48713868606 and brouter 48713871813.
Each then took, for each workflow, the oldest dispatched run on `app` since its own start (`full.yml`, "The dispatched runs,
each on this commit"), so both took app 48713770369 (red: the Journal's lost tap) and brouter 48713773790; the second pair
ran unused, and 48713868606 was green on the same head. The review of `ci-trim` named this pairing as N1; the concurrency
group of RECORD -358 does not cover it, because a push to `app` has a group of its own.

Proposal: a `workflow_dispatch` of `full.yml` on a head that already has a `full` run started by a push, queued or in
progress, refuses at once, before it cancels or dispatches anything: "refused: full <id> (push) is already checking <sha>;
follow it" (red, so it is seen). A dispatch on a feature branch is unaffected (pushes to a feature branch do not start
`full.yml`). And, separately, each `full` should find the runs it dispatched unambiguously, not the oldest since its start:
`gh workflow run` gives no run ID, but each dispatch could pass a `full_run_id` input that the three workflows put in their
`run-name`, and `full.yml` would match on it. That changes the three gate workflows' triggers, so it is for the planner to
weigh; the refusal alone removes today's case.

## Part 10. A dispatch on `app` while a push-started full checks the same head: refused (pre-build)

Branch `ci-trim-5`, from `app` at `eca2f567`, carrying 9.6 (`f0aea63`). The owner, on 9.6's proposal: **"Build it
(Recommended)"**. Not the `full_run_id`/`run-name` change; that stays a proposal.

The change:
- `tools/full-plan.py push-full <ref> <sha> <runs.json> [<own-run-id>]`: given `full.yml`'s push runs on `app` at that commit
  (the API's list), prints "refuse <id>" when `<ref>` is `app` and one of them, not this run, is `queued`, `in_progress`,
  `waiting`, `requested` or `pending`; else "proceed". On any other ref it always proceeds ("not app: unaffected"), whatever
  the list holds: pushes to a feature branch do not start `full.yml`, and a feature branch's check is its own.
- `full.yml`: a new step, the first after the checkout, on a `workflow_dispatch` only: it lists `full.yml`'s push runs on
  `app` at `$SHA`, asks `push-full`, and on "refuse" fails: "FAIL: refused: full <id> (push) is already checking <sha> on
  app; follow it". It runs before the step that runs the controls and before the step that cancels and dispatches, so a
  refusal cancels nothing and dispatches nothing. A push-started `full` never takes this step.

Predictions, written before the runs:
- `tools/full-plan-test.py`, new `push-full` cases: on `app`, a push full `in_progress` at the same commit → "refuse <id>";
  `queued` → refuse; `completed` (any conclusion) → proceed; none → proceed; only this run's own ID listed → proceed; on a
  feature branch with a push full `in_progress` listed → proceed. Before `push-full` exists all of them are red (usage error,
  exit 2).
- A control of the order, local, with `gh` stubbed and `full.yml`'s steps run in order from the file: a dispatch on `app`
  with a live push full at `$SHA` → the run stops at the new step, red, with the message naming the id and the sha, and the
  stub records no `gh run cancel` and no `gh workflow run`. A dispatch on a feature branch (`ci-x` containing `app`), with
  the same live push full listed → the new step proceeds, the controls run, and the stub records the dispatches of the
  three workflows.

### 10.1 What was built, and the controls

`9d90119`: `tools/full-plan.py push-full` and its eight cases; `full.yml`'s new step "Not while a push-started full checks
this head (a dispatch on app; part 10)", the first step after the checkout, on a `workflow_dispatch` only. It reads
`GET actions/workflows/full.yml/runs?head_sha=<sha>&event=push&branch=app` and passes its own run ID, so it never refuses
itself.

Test first: the eight cases were added to `tools/full-plan-test.py` before `push-full` existed and all eight were red with a
usage error (exit 2), as predicted. After: `tools/full-plan-test.py`, 47 cases (39 before, 8 new), all as predicted:

| Case | Predicted | Seen |
|---|---|---|
| app, a push full in progress | refuse 77 | refuse 77 |
| app, a push full queued | refuse 77 | refuse 77 |
| app, a push full completed (success) | proceed | proceed |
| app, a push full completed (failure) | proceed | proceed |
| app, no push full | proceed | proceed |
| app, only this run listed | proceed | proceed |
| app, one finished and one in progress | refuse 77 | refuse 77 |
| a feature branch, a push full in progress listed | proceed | proceed ("ci-x is not app …") |

`tools/full-verdict-test.py` unchanged, 33 cases as predicted; `tools/shared-reach.py` OK.

The order control (local; `full.yml`'s `run:` steps executed in file order by a small harness, `gh` stubbed and every call
logged; not committed, as it needs PyYAML, which the runner's `python3 -I` does not offer):
- (a) a dispatch on `app` with a push full 4242 `in_progress` at the commit: the first step printed "FAIL: refused: full 4242
  (push) is already checking <sha> on app; follow it (…/runs/4242)" and stopped the job; the stub recorded no `gh run cancel`
  and no `gh workflow run`. As predicted.
- (b) a dispatch on a feature branch `ci-x` (containing `app`) with the same push full listed: "OK: proceed: ci-x is not app
  …", then the containment check, the controls and the dispatch step, which dispatched app.yml, shared.yml and brouter.yml
  (`gh workflow run … --ref ci-x`). As predicted.
- (c) a dispatch on `app` with that push full completed: proceeds and dispatches the three. (In the harness the head is this
  branch's, one docs commit past `app`, so `brouter-ios` read "skip"; on `app` itself the diff is empty and reads "run".)
Local only: not pushed, no full check dispatched; the `full_run_id`/`run-name` matching stays a proposal.

### 10.2 The review of `ci-trim-5` (at `1b5dda9`): "merge, with one doc fix first"

**What the refusal does not close.** It narrows the race of 9.6; it does not close it.
- If the push-started `full` is not yet visible to the API when the dispatched one lists `full.yml`'s push runs (GitHub can
  take seconds to list a run a push has just started), the refusal does not fire, and the two fulls can still cross as on
  `a3db60ee`: each takes the oldest dispatched run since its start, so both may read the same app run.
- Dispatch first, push second is not guarded at all: a push-started `full` never takes this step, so it starts beside a
  dispatched one already running on the same head.
- What would close it is the matching left as a proposal in 9.6: each dispatched run carries the dispatching `full`'s run ID
  (a `full_run_id` input in its `run-name`), and each `full` reads only its own.
- "Nothing is cancelled or dispatched on a refusal" rests on two things only: the step's place in `full.yml` (first after
  the checkout, before the controls and before the step that cancels and dispatches; a failed step ends the job), and the
  local, uncommitted harness of 10.1, which ran the steps in order with `gh` stubbed and saw no `gh run cancel` and no
  `gh workflow run`. No committed test holds the order.

**Two changes, test first.**
- The listing runs on `app` only. The step's condition becomes `github.event_name == 'workflow_dispatch' && github.ref ==
  'refs/heads/app'`, so a feature branch's dispatch never calls the API here and a transient API error cannot block it for
  nothing. On `app` it keeps failing closed: if `gh api` fails, the step fails (bash `-e`) and the dispatch is red, with a
  comment saying so. A case in `tools/full-plan-test.py` reads `full.yml` as text and requires that condition on that step;
  predicted red against `1b5dda9` (its condition names only the event).
- A case pinning the filter beyond the usage error: a live push full listed at *another* commit (a different `head_sha`)
  must give "proceed" (the commit filter). Then each part of the rule is held by a named case, shown by mutation
  (predicted: each mutation turns exactly the cases named red):
  - live statuses only: "app, a push full completed (success)" and "(failure)" (mutation: count completed runs as live);
  - not this run: "app, only this run listed" (mutation: ignore the own run ID);
  - the same commit only: the new "app, a live push full at another commit" (mutation: drop the `head_sha` filter);
  - app only: "a feature branch, a push full in progress listed" (mutation: drop the ref check);
  - refuse when live: "in progress", "queued", "one finished and one in progress" (mutation: never refuse).

What the runs showed:
- Test first: the condition case was red against `1b5dda9` ("FAIL: the step's condition: if: github.event_name ==
  'workflow_dispatch'"), as predicted; green after the change. The new commit case ("app, a live push full at another
  commit" → proceed) was green from the start: it pins a part of the rule already there, shown by its mutation below.
- `tools/full-plan-test.py`: 49 cases (47 before, 2 new), all as predicted. `tools/full-verdict-test.py`: 33, unchanged.
- The mutations, each applied alone to `push_full()` and undone (all 49 green again after each):

| Mutation | Predicted red | Seen red |
|---|---|---|
| completed runs counted as live | completed (success), completed (failure) | those two, and "one finished and one in progress" ("refuse 76": the finished run, older, was taken) — one more case than predicted, holding the same part |
| own run ID ignored | only this run listed | that one ("refuse 99") |
| `head_sha` filter dropped | a live push full at another commit | that one ("refuse 77") |
| ref check dropped | a feature branch, a push full in progress listed | that one ("refuse 77") |
| never refuse | in progress, queued, one finished and one in progress | those three ("proceed") |

### 10.3 The review of `b3a4cf15`: S1 and S2 (`ci-trim-6`)

Review: `notes/ios-reviews/2026-12-14-ci-refusal.md`. Nothing blocking; two should-fix items, built here. N1 to N4 are not
built.

- **S1.** Before: `full.yml`'s dispatch step chose its path by event alone, so a dispatch on `app` that passed the refusal
  took the feature-branch path. `push-run app.yml` then said "replace", and app's own app.yml push run at that commit was
  cancelled (for example, a rerun of its failed jobs). Now `tools/full-plan.py dispatch-path <event> <github-ref>`
  chooses the path: a push takes "push", a dispatch on `refs/heads/app` takes "push", and a dispatch on any other ref
  takes "branch". That includes a tag named `app`. On the push path, a dispatch on `app` reuses app's own push run of
  each workflow at the commit when that run is live or green, and never cancels one. It dispatches only the workflows that
  have none. It skips the 60 s wait, which is for a push only.
- **S2.** New cases in `tools/full-plan-test.py`:
  - push-full refuses on `waiting`, `requested` and `pending`;
  - a live run with no `head_sha` refuses;
  - a JSON `null` listing, an error object and an empty file each exit non-zero and print no decision (under `bash -e`,
    `act=$(…)` fails the step);
  - in `full.yml` the refusal step comes before "Gating - the controls" and before the dispatch step (read as text, no
    PyYAML).
- **Red first** (`5c01432`): the new cases were committed before the fix. Predicted and seen: every S2 case green (they
  pin what the code already does), and the S1 case red (usage error, exit 2; the step still chose by event).
- **After:** `python3 -I tools/full-plan-test.py` passes 58 cases (49 before, 9 new): "OK: every full-plan case as
  predicted". `python3 -I tools/full-verdict-test.py` passes 33 cases, unchanged: "OK: every --skip-ok, rerun and fault
  case as predicted".
- **Plant** (`ci-trim-6-plant`, never merged): the old line `if [ "$GITHUB_EVENT_NAME" = push ]; then` is restored in
  place of the choice by path. Predicted and seen: red in the S1 case only ("FAIL: 1 case(s) not as predicted"); the
  other 57 cases OK.
