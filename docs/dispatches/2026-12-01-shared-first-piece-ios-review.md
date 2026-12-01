# Dispatch 2026-12-01: independent review of the first shared piece on iOS (branch `app-shared-1`)

For a reviewer: a fresh session, on a different model from the coder. Governing rules: Forager's `CLAUDE.md`
(slayer8366/Forager, `pre-main`), including its rule on the Restricted Object. Read-only for code: you change no
file except your own report.

## What is under review

Dispatch `docs/dispatches/2026-12-01-shared-first-piece-ios.md` and RECORD -234, -235 (branch
`ccr-8ee6e614-32enzt`). Branch `app-shared-1` at 4da0f2f, stacked on `app-a2-2` 2497a2f. If either moved, stop.
Commits: 5ec0792 (first report), b5f326d (baseline B), b875956 (change C), a719bcb, cace444, 4da0f2f
(documents). Control branch `app-shared-1-revert` 566d2d2. Runs: B app 46558869549, brouter 46558869546; C app
46559472182, brouter 46559471547, shared 46559471643; revert shared 46559485114. The coder's report:
`docs/audits/2026-12-01-shared-first-piece-ios.md`. The pin names Forager commit fafdc9de2 on Forager's branch
`shared-soil-moisture` (unmerged there); the revert names Forager's a82598b7c on `shared-soil-moisture-revert`.

The owner's words: "Keep going on the port and cascade the branches so we can cleanly merge"; "Pin file plus
fetch script (Recommended)"; "SoilMoistureScale (Recommended)". You merge nothing.

## Questions, in order

1. **The diff** against `app-a2-2`: is it what the dispatch allows and nothing more? Is every existing gate in
   `app.yml` and `brouter.yml` still present, fatal and in the same order? The coder added `paths-ignore` lines
   to `brouter.yml`: can any change that the engine's build reads now skip the engine's CI?
2. **The fetch script** (`tools/fetch-shared.sh`). Can it ever leave, or accept, sources that are not the pinned
   commit's `shared/` folder: a stale folder, a partial fetch, a tree id that matches for a different commit, a
   pin naming a branch or a short id, a file added on disk after the check? Is the tree id recomputed from the
   files Gradle will compile, or from git's object store? Try it yourself in your clone and say what you ran.
   Does the script send any credential to GitHub, and does it write anything outside its own folder?
3. **The controls** (`tools/fetch-shared-controls.sh`). Does each one fail for the reason it names? Is there a
   refusal the script can make that no control exercises?
4. **Is the fetch on the path of every build?** Can `:shared` compile without the fetch task having run in that
   build (task wiring, configuration cache, an up-to-date check)? Is anything fetched committed, on either
   branch?
5. **The tests.** Compare `shared/src/commonTest/.../SoilMoistureScaleTest.kt` with Forager's
   `SoilMoistureScaleTest` at fafdc9de2, assertion by assertion: is anything dropped or loosened in the copy?
   Is `shared/test-map.tsv` checked by anything in CI, and against what? The comparison line says the JVM and
   the simulator agree: could it print OK when a mapped test did not run on one side?
6. **The compile gate** (`tools/compile-gate.sh`). The Linux job's gate names three compile tasks and no test
   compile task (job 142342914163, line 265) while its JVM tests ran. Would that gate see a compile error in
   the test sources on Linux? Would either gate see an error whose line does not begin as the pattern expects?
7. **The revert.** Does it fail only at the test the planted value causes, with a message specific to this
   edit, on a build that compiled, on both the JVM and the simulator? Is the real branch's pin unchanged
   afterwards?
8. **Baseline against change, with your own code:** the engine's four jobs' case lists and counts, and the
   app's gate lines. State the sample for each figure. The coder reports one new Kotlin plugin task in the
   engine's task list: say what it does, from the plugin's source or documentation, or say you could not
   determine it.
9. **What merging this commits the project to.** `:shared` here builds from an unmerged Forager commit. What
   breaks, and how loudly, if Forager's branch is merged, rewritten or deleted? State what the owner should
   know about the order of the merges across the two repositories.
10. **The report:** any claim the logs or tree do not support.

## Report

`docs/audits/2026-12-01-shared-first-piece-ios-review.md` on branch `app-shared-1`. Mechanism prediction first,
committed and pushed before you download anything; scored at the end. Verdict: blocking, should-fix, notes. End
with one line: does the evidence support merging `app-shared-1` into `app` after `app-a2-2`, on the owner's
word, and with what caveats stated to the owner? Every iOS result is "simulator-checked", never "checked".

## Rules

- Your own clone. No pull request, no merge, no force push, rebase, amend or reset. Do not start or rerun CI;
  `gh api` reads only. Publish nothing outside the repository. Nothing is written to slayer8366/Forager.
- Do not edit `RECORD.md`, `CLAUDE.md` or any file but your report.
- Every commit ends with exactly `Co-Authored-By: Claude <noreply@anthropic.com>`; no model name, no session link.
- No coordinates in anything committed, and no number with four or more decimals: write such figures in words.
- Push after each section; the container restarts.
- Every claim names a file and line, a run and job, or a source, or is marked unverified.
