# Dispatch 2026-11-30: A2-2, a map drawn from a local one-colour style, stacked on `app-a2-1`

For a coder session. Governing rules: Forager's `CLAUDE.md` (slayer8366/Forager, `pre-main`), including its rule on
the Restricted Object. Record: RECORD -231 on branch `ccr-8ee6e614-32enzt`.

## The owner's word

"Keep going on the port and cascade the branches so we can cleanly merge". In force: "Map first (Recommended)";
"World view only (Recommended)"; "Share it, keep address out of the repo". The planner's reading of "cascade":
this branch is cut from the head of `app-a2-1`, which is not merged, and merges after it.

## Branch

`app-a2-2`, cut from `origin/app-a2-1` at 6411ae8. If that head, `app-kotlin` (e427d84) or `app` (820224b) moved,
stop. Nothing is merged anywhere.

## What A2-2 is

Read on `app-a2-1`: `docs/audits/2026-11-19-app-phase-a2/a2-prebuild.md`, section 6 (the camera and R1's style)
and section 8 ("The baseline every step keeps", "A2-2"); `a2-1.md` and `a2-1-review.md` beside it. The pre-build
was written for an older wrapper; A2-1 found two of its premises wrong. Treat every claim as a premise.

The step: launched with the argument `a2-local`, the app shows the wrapper's map composable with a style held in
the app itself, one background colour, no source, no network, no camera set. Launched with no argument it shows
A1's screen exactly as today. The check reads the screenshot's colour.

## Step 1: a first report, committed and pushed before any build file changes

`docs/audits/2026-11-19-app-phase-a2/a2-2.md`:
- premises checked, each with its source: how the 0.20 wrapper takes a style from memory or a bundled file with
  no network; which events it reports for "style loaded" and "map failed", and from where they can be printed;
  how a launch argument reaches Kotlin; whether a map with no source makes any network request (the tile
  server's address must appear in no file and no log, and this step needs none);
- which files change; what happens to A2-1's scaffolding line `A2-1: MapLibre Native C ABI version 0` and its
  two gates (the coder of A2-1 proposed A2-2 replaces them with `A2: style loaded`; decide, and say why; a gate
  is only removed in the same commit that adds a stronger one covering the same claim, and the report names both);
- your prediction of every gate line, including those that must not change;
- the four disclosure sections: confirmed against inferred; could not determine; premises that were wrong;
  decided beyond scope.

Stop after the report if a second version has to move, if the wrapper cannot take a style without network, or if
any existing gate would have to be loosened.

## Step 2: build

- A baseline commit that only adds `app-a2-2` to the workflow branch list (and whatever the engine workflow
  needs to run on it, as A2-1 did); keep its run ids. Then the change.
- A1's launch and gate lines run first, unchanged. The `a2-local` launch follows in the same job on the same
  booted simulator.
- New gates, all fatal: the app prints `A2: style loaded` within 120 seconds and no `A2: map failed`; the colour
  check passes on the map screenshot for the style's colour; the E0218A check on that same screenshot fails
  (so the map, not A1's screen, is what was photographed). Choose the style's colour far from E0218A and from
  the simulator's home screen, and say how far.
- A revert run on a throwaway branch `app-a2-2-revert`, never merged: one edit to the style's colour; red at
  the colour gate, naming the colour it found, on a build that compiled; the real branch confirmed unchanged
  afterwards.
- The engine workflow's counts unchanged (jvm 262 in 116; jvm-production 3; ios-smoke 61 and 7 in 32;
  ios-memory 3, 1 and 1).
- macOS runners are scarce: a job cancelled with "not acquired by Runner" is an outside failure, not an
  attempt. Rerun it with `gh api -X POST repos/slayer8366/Forager-iOS/actions/runs/<id>/rerun-failed-jobs` and
  wait; do not stop for it and never push a commit to restart CI. Do not start the revert branch's engine jobs
  if they can be avoided; they compete for runners and are not needed.

## Step 3: complete the report

Run and job ids with attempt numbers; each gate line as printed with its log line; baseline against change
(engine case lists, A1's lines); app and framework size before and after; what you could not verify; calls made
beyond this file. Also mark `a2-1.md` superseded where it says the app job never ran, by an added note, not by
rewriting (the review's should-fix 3). Every result is "simulator-checked". State what this does not show: no
tiles, no network, no gesture, nothing on an iPhone.

## Rules

- Your own clone (`/home/user/forager-ios-5a`). GitHub through `gh api` REST only. No pull request. No merge.
  No force push, rebase, amend or reset; on a rejected push, fetch and merge with a message carrying the trailer.
- Never ignore, remove or loosen a test or a gate, except as step 1 allows for the scaffolding line. Do not
  edit `RECORD.md` or `CLAUDE.md`. Publish nothing outside the repository.
- Every commit ends with exactly `Co-Authored-By: Claude <noreply@anthropic.com>`; no model name, no session link.
- No coordinates in anything committed, and no number with four or more decimals: write such figures in words.
- Commit and push after every step; the container restarts. Two failed attempts on one symptom: stop and report.
- Do not hand back before the runs finish or a stop is hit.
- Every claim names a file and line, a run and job, or a source, or is marked unverified.
