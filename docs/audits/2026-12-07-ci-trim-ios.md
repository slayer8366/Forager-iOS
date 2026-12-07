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
