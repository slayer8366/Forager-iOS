# Dispatch 2026-12-07: less macOS CI per feature-branch push, nothing loosened at merge

For an iOS coder. Record: RECORD -343. Rules as in `docs/dispatches/2026-12-04-repositories-ios-build.md`.

## The owner's word
Asked how to speed up the macOS queue (18 runs queued, about 2 macOS jobs at a time, each 30–60 min; night mode waited over 2 hours):
**"Trim CI per push (Recommended)"**: "cut macOS work on feature-branch pushes, for example running the slow brouter iOS jobs only
when brouter code changes, plus cancelling superseded runs. Full checks still run before every merge. Free; nothing loosened at
merge time."

## Do
Branch `ci-trim` from `origin/app`. A pre-build section in `docs/audits/2026-12-07-ci-trim-ios.md` first: for each workflow (app.yml,
shared.yml, brouter.yml) and each macOS job, what it checks, its typical minutes (from recent runs), and what triggers it today; then
the proposal, which must keep every gate running in full (a) on every push to `app`, (b) on a manual dispatch, and (c) on a branch's
final head before the planner merges (say how the planner triggers that: e.g. a `full` workflow_dispatch input, or a label/commit
marker you define). Candidates:
- path filters so a workflow's macOS jobs run on a feature branch only when its inputs change (brouter's iOS jobs when brouter code
  changes; shared's when `shared/` or the pins change);
- per-branch concurrency with cancel-in-progress for superseded pushes, EXCEPT that a commit marked as test-first or a plant must not
  be cancelled (the evidence rule: a red-first run must complete — design how);
- branch patterns (`app-*`) instead of the hand-kept branch lists in every workflow (these lists also cause a merge conflict on every
  piece);
- splitting a job so a cheap failure stops the expensive one early.
Measure: before and after, macOS job-minutes per typical feature push. Build test-first where it can be (a controlled push that should
skip, one that should run). Every existing gate unchanged in what it asserts. CI green. Coordinate: other coders edit the branch
lists in app.yml; after this merges they need not. Stop and ask if a cut would drop a gate from a merge-time run.
