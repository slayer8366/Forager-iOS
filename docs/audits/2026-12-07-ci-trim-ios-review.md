# Review of `ci-trim` (head e266aec) against `app` (b347bb1)

Independent review of RECORD -343, -344, -347 and `docs/audits/2026-12-07-ci-trim-ios.md`. The dispatch
`docs/dispatches/2026-12-07-ci-trim-ios.md` is not on `ci-trim` or `app`; the report cites it as living on `records-after-236`, and
the three RECORDs were read there (`RECORD.md`, entries -343, -344, -347). Evidence was read with `gh run view`. Items marked
UNVERIFIED were not seen.

**Verdict: nothing blocking.** No gate is lost. Two should-fix items on `full.yml` (it reports green without waiting; its
"did the push start it" count is not scoped to `app`), and notes.

## Findings

### Blocking
None.

### Should-fix

**S1. `full.yml` goes green without waiting for the three runs it dispatches.** `full.yml:53-94` dispatches, finds each run's
ID and head SHA, and exits; there is no `gh run watch` or poll of a conclusion. Seen: `full` 47798807442 completed/success at
10:18Z, in about 15 s, while brouter 47798836582 still had `ios-smoke` queued at 12:21Z (about two hours later; the run is
`queued`). So a green `full` run means "dispatched on the right commit", not "gates green". The report says so in words
(2.3: "Merge when all three are green on that head", `full.yml:10`), but the one workflow named `full` is green first, and the
merge rule depends on the planner reading three more runs, every job of each. Fix, either: (a) add a final step that waits on
the three IDs (`gh run watch <id> --exit-status`, or poll `.conclusion`) with a `timeout-minutes` above the macOS queue (today
15 would fail a queued run; the queue was hours), failing on any conclusion other than success, or (b) keep it a pure
dispatcher, rename or document it as one, and give the planner one command that checks all three runs: same `head_sha`,
`conclusion == success`, and every job `success` (a `skipped` job reads as green in a run summary; here `app-release-device` and
`app-ui` are skipped on feature pushes, so a run that is green because they were skipped would be wrong; a dispatch must show
them `success`, as 47798826443 does). Also have the planner re-check, at merge time, that `origin/app` has not moved since the
dispatch (`full.yml:41-48` tests containment only at dispatch time).

**S2. The push-to-`app` "did the push start it" count is not scoped to `app`.** `full.yml:61-62` asks
`.../workflows/$wf/runs?head_sha=$SHA&event=push` with no `branch`. A fast-forward merge puts `app` on the same SHA that a
feature branch's push already ran on, so those feature-branch runs count as "the push started it" and the workflow is not
dispatched on `app`. On a feature-branch push `app-release-device` and `app-ui` are skipped (47798351156), so the count can be met
by a run that did not run every job. It is narrow, because `app`'s own push runs when its diff matches the filter, and that diff
is the union of the branch's pushes; but it is a hole in "every gate runs on every `app` commit", and the fix is one flag:
`-f branch=app`. Related, `total_count` includes cancelled, failed and `startup_failure` runs, so a push run cancelled by hand is
never replaced by a dispatch (the run is visibly not green, so it is Note-grade; counting only non-cancelled runs or checking
`conclusion` would close it).

### Note

**N1. Push to `app`: moving head and overlapping `full` runs** (`full.yml:51-58, 66-92`). The dispatch is `--ref app`, i.e. the
head at dispatch time, not `$SHA`. If `app` moves during the 60 s sleep, the older `full` run fails ("the branch moved",
`full.yml:90`), which is correct and loud, but the older commit gets no gate run of its own; the newer head contains it, so its
tree is covered. With two `full` runs close together, the oldest-first pick (`.[0]`, `full.yml:79`) can attach one run to the
other's dispatch, so an "OK" can name a run its own job did not start; the SHA check still holds. No false green was found.
The 60 s wait is an assumption (UNVERIFIED how long a push's runs take to list; a late listing only gives a second run).

**N2. Concurrency markers read only the tip commit of a push** (`app.yml:59`, same line in `shared.yml:62`, `brouter.yml:64`;
`github.event.head_commit` is the last commit pushed). A test-first or plant commit that is not the tip of a multi-commit push
is not exempt, and a later unmarked push to that branch cancels it. The exemptions otherwise hold, read from the expression:
non-push events, `app`, branch names holding `-plant`, `-revert`, `-control`, `probe`, and tip messages holding `predicted red`,
`plant`, `test-first`, `red-first`, `[keep-run]` get a group of their own (the run ID), so no concurrency rule can cancel them.
Spelling matters: "red first", "test first" and "predicted-red" are not markers. A manual cancel is always possible. Seen:
marked run 47760918891 outlived two later pushes (it shows `cancelled` now; the report says it was cancelled by hand afterwards
and I could not tell from the API who did it, UNVERIFIED); unmarked 47760942833 was cancelled when 47760958416 started.

**N3. A merge-time run cannot be cancelled by a later push.** Dispatched runs have `event_name != 'push'`, so their group is
their run ID (`app.yml:59`). The same holds for any run on `app`. Verified from the expression, not from a run.

**N4. A branch's own copy of the workflows is what a dispatch runs.** `gh workflow run --ref <branch>` uses the branch's
`app.yml`, `shared.yml`, `brouter.yml`. The containment check means they include `app`'s versions, but a branch that edited a
gate would be tested by its edited gate. The planner's review of the branch diff must cover `.github/workflows/` and `tools/`.
Not new, but the full run now leans on it.

**N5. Cache saves** are `event_name == 'push' && ref == app` (`app.yml:139,147,448,456,1314,1322`, and the same in `shared.yml`
and `brouter.yml`). A workflow dispatched by `full` on `app` therefore does not save its cache; the report says so
(Part 1.2, "What this does not change"). Speed only.

**N6. Evidence on e266aec is not complete.** `full` 47798807442 green (OK lines for the containment and all three SHAs read in
its log); app 47798826443 success, all six jobs `success`, none skipped, including `app-release-device` and `app-ui` (so they run
under a dispatch); shared 47798830797 success, both jobs; brouter 47798836582: `jvm`, `jvm-production`, `ios-memory` success,
`ios-smoke` still queued at 12:21Z. So the final head has no complete brouter result yet; wait for it before treating the
branch as merge-ready (the same rule the branch introduces). Controls: 47798351156 shows `app-release-device` and `app-ui`
"skipped" on a feature push; 47798472815 (positive control) green; the docs-only stand-in left no runs (not independently
re-queried by me, the report's `gh run list --commit` result is UNVERIFIED by me); 47760657952/47760658350, 47760918891,
47760942833, 47761125513 behave as the report says (the last failed on the containment check, nothing dispatched).
The push-to-`app` path was exercised only through stand-in branches, never on `app` itself (it cannot be before merge).

**N7. A branch named outside `app`, `app-*`, `ci-*`** never runs `app.yml` on a push, as before; only the full run covers it.
Pieces named otherwise (for example `records-*`, `design-*`) get app.yml only at the dispatch.

## Answers to the seven questions

### 1. No gate lost
`git diff origin/app -- .github/workflows/`: `app.yml` has two hunks inside job bodies, one added `if:` line each at
`app.yml:476` (`app-release-device`) and `app.yml:1338` (`app-ui`); every other hunk is the `on:` block, the `concurrency` key,
or comments. `shared.yml` and `brouter.yml` change only `on:` additions and the `concurrency` key (plus brouter's ignore list).
No step, assertion or control inside any job changed (read from the diff, which has no other hunk below `jobs:` except those
two lines). No job has `needs:` (`grep needs:` over the three files finds none).

| Job | push to `app`, not docs-only | manual `workflow_dispatch` | `full.yml`'s dispatch |
|---|---|---|---|
| png-region, app-klibs, app-framework, app-bundle | yes (push run if `paths` match, else dispatched by `full`) | yes, no path filter | yes |
| app-release-device, app-ui | yes (`ref == app`, `app.yml:476, 1338`), push run or dispatch | yes (`workflow_dispatch`) | yes (dispatch) |
| shared-linux, shared-ios | yes, same rule | yes | yes |
| jvm, ios-smoke, ios-memory, jvm-production | yes, same rule | yes | yes |

Caveat for the "push to `app`" column: it rests on S2 being closed for the dispatched-on-`app` half; with it open, the push run
or the dispatch is what runs, and the narrow miss is described there. Seen running under dispatch on e266aec: app six of six,
shared two of two, brouter three of four finished.

### 2. `full.yml`
Refuses unless the branch contains `app`'s head: yes, for a dispatch on any branch but `app` (`full.yml:35-46`,
`merge-base --is-ancestor origin/app $SHA`, `fetch-depth: 0`); seen refusing in 47761125513. It is skipped for `ref == app` and
for a push event, by design. It dispatches all three with `--ref $REF` and fails if the found run's `head_sha` is not `$SHA`
(`full.yml:85-91`) or none appears in 30 tries of 10 s. It does not wait and can be green while a dispatched run is queued,
running or failed (S1, seen). On a push to `app` the holes are S2 and N1; a started-then-cancelled push run counts as started
(S2), a run listed after 60 s gives a harmless second run.

### 3. The two `if:` conditions
`github.event_name == 'workflow_dispatch' || github.ref == 'refs/heads/app'` at `app.yml:476, 1338`. `app.yml` triggers are
`push` and `workflow_dispatch` only (`app.yml:16-48`), so the skipped cases are exactly pushes to `app-*`, `ci-*` branches.
At merge time every event the planner uses is a dispatch or a push to `app`, so neither job is skipped. No `needs:` anywhere, so
a skipped job cannot silently skip a dependent. The `app` branch has no protection or required status checks (API: 404), so a
skipped job cannot satisfy or block a required check. Seen: skipped on a feature push (47798351156), `success` under dispatch
(47798826443).

### 4. Path filters
brouter's six new ignores: `grep` over the tree outside `docs/` finds each tool named only in `app.yml` and the tool itself (and
the ignore lines); no build script, `*.kts`, other tool, or other workflow reads them. `shared-reach.py`'s coverage rule looks
only at `shared/` and is unaffected (shared green on e266aec, 47798830797). `full.yml` as an ignore entry is sound: it builds
nothing. `full.yml`'s `paths-ignore: docs/**`: `grep` for `docs/` in the workflows, `tools/`, build files and `app/src` finds
only comments, ID strings in tool headers, brouter's own ignore line and `tools/shared-gate-controls.sh:195` (a text pattern in a
control). No gate reads a file under `docs/`. Before this change a docs-only push to `app` ran no gate either (app and shared
`paths` never named `docs/`, brouter ignored it), so the docs-only skip loses nothing against today.

### 5. Concurrency
See N2, N3. Test-first and plant runs are protected by marker or branch name, not by construction; a tip-only marker rule and
exact spellings are the weak spot. A merge-time or `app` run cannot be cancelled by a later push.

### 6. Branch patterns
All 26 branches of the old list match `app`, `app-*` or `ci-*` (every name starts `app-` or `ci-`, or is `app`); nothing that
ran before stops running. More runs: `-revert` and `-control` names under `app-` now run `app.yml`. N7 for names outside.

### 7. Evidence
See N6.

## For the owner
- Whether `full` should wait for the three runs and carry the merge verdict itself (S1), or stay a dispatcher with a named
  planner check. It is a choice between a long-running Linux job (it holds a runner through the macOS queue) and a manual
  step.
- Nothing else needs a decision.
