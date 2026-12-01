# Dispatch 2026-12-01: the first shared piece built and tested on iOS, stacked on `app-a2-2`

For a coder session. Governing rules: Forager's `CLAUDE.md` (slayer8366/Forager, `pre-main`), including its rule on
the Restricted Object. Record: RECORD -234 on branch `ccr-8ee6e614-32enzt`.

## The owner's word

Asked how Forager-iOS takes in Forager's shared code, with the options "Pin file plus fetch script
(Recommended)", "Git submodule" and "Published artifact": "Pin file plus fetch script (Recommended)". Earlier, in
force: the module lives "In Forager (Recommended)"; the first piece is "SoilMoistureScale (Recommended)"; "Start
it now, stacked"; "Keep going on the port and cascade the branches so we can cleanly merge".

## Bases

Branch `app-shared-1`, cut from `origin/app-a2-2` at 2497a2f. Nothing is merged anywhere. If that head moved, stop.

The code to take in: slayer8366/Forager, folder `shared/`, at commit fafdc9de221cc5fde409597ed53e96b9b34dbdc6
(branch `shared-soil-moisture`, unmerged; Forager's CI ran on exactly this commit, run 46505100149). It holds one
source file, `shared/src/commonMain/kotlin/com/zynergylabs/forager/app/domain/SoilMoistureScale.kt`. The pin is
that commit, not a branch name. Both repositories are public; no credential is used or added.

## Read first, as premises to check

- `docs/research/2026-11-29-sharing-proposal.md` on `ccr-8ee6e614-32enzt`: part 4 (findings F1, F2, F3) and part
  6, items 7 to 10 (the iOS half of the evidence standard).
- In Forager at the pinned commit: `shared/build.gradle.kts`, the moved file, and the Android tests that stay in
  Forager, `app/src/test/java/com/zynergylabs/forager/app/domain/SoilMoistureScaleTest.kt` (three tests).
  A local clone is at `/home/user/Forager`; read with `git show`, change nothing there.
- This repository's `fetch-pinned.sh` and how `brouter.yml` gates its simulator tests.

## The planner's calls, labelled, for the owner to keep or strike

- This repository declares its own Gradle module for the shared code, with its own build file here (targets
  `jvm`, `iosArm64`, `iosSimulatorArm64`), whose main sources are the fetched `shared/src`. Forager's own
  `shared/build.gradle.kts` is not used here, because it depends on Forager's root build.
- Nothing fetched is committed here. The fetched folder is ignored by git.
- The iOS tests live here, as `kotlin.test` copies of the Android tests under names Kotlin/Native accepts
  (finding F1), with a mapping file pairing each Android test name with its name here.

## Step 1: a first report, committed and pushed before any build file changes

`docs/audits/2026-12-01-shared-first-piece-ios.md`:
- premises checked, each with file and line or source;
- the design: the pin file's name and format; how the script fetches only `shared/` at the pinned commit and how
  it proves it got that commit's content (a tree or content hash pinned beside the commit, so a moved or
  rewritten commit cannot pass); what happens when the fetch fails (the build fails loudly; no fallback to a
  stale copy, and a stale copy from an earlier fetch must not be accepted for a different pin); where the module
  sits in the build and which workflow jobs build and test it;
- your prediction of every gate line;
- the four disclosure sections: confirmed against inferred; could not determine; premises that were wrong;
  decided beyond scope.

Stop after the report if a version has to move or be added, if the engine module's or the app's dependency
resolution would change, or if the design needs something this file does not allow.

## Step 2: build

- A baseline commit that only lets CI run on this branch; keep its run ids. Then the change.
- The module compiles for `iosArm64` and `iosSimulatorArm64` with no `e:` line, and for `jvm`.
- The tests run on the iOS simulator and on the JVM, with the same results, and a gate line in the style of the
  engine's (`OK on the iOS simulator: all N classes ran`), fatal if a class is missing or a count is zero.
- A gate that the fetched content is the pinned content, shown failing once (a control in the same job against
  a deliberately wrong hash is enough), and a gate that a stale fetched folder is not accepted for a new pin.
- A planted change: on a throwaway branch `app-shared-1-revert`, never merged, make the build use the moved
  file with one threshold changed (say how, since the file is fetched, not committed) and show the named test
  red on the simulator, on a build that compiled. Confirm the real branch is unchanged afterwards.
- Everything that ran before still runs and prints the same: A1's and A2-2's gate lines, the engine's counts
  (jvm 262 in 116; jvm-production 3; ios-smoke 61 and 7 in 32; ios-memory 3, 1 and 1).
- The app does not have to use the shared code yet. Say plainly whether it does.
- macOS runners are scarce: a job cancelled with "not acquired by Runner" is an outside failure; rerun with
  `gh api -X POST repos/slayer8366/Forager-iOS/actions/runs/<id>/rerun-failed-jobs` and wait. Never push a
  commit to restart CI. Keep the revert branch off the engine workflow if you can.

## Step 3: complete the report

Run and job ids with attempts; each gate line with its log line; baseline against change; the mapping file; what
you could not verify; calls made beyond this file. Every iOS result is "simulator-checked". State what this does
not show: nothing ran on an iPhone; the app's screens do not use the shared code; one file with no arithmetic
beyond comparisons says nothing about trigonometry or number formatting across platforms.

## Rules

- Your own clone (`/home/user/forager-ios-5a`). GitHub through `gh api` REST only. No pull request. No merge.
  No force push, rebase, amend or reset; on a rejected push, fetch and merge with a message carrying the trailer.
- Nothing is written to slayer8366/Forager. Do not edit `RECORD.md` or `CLAUDE.md`. Publish nothing outside the
  repository.
- Never ignore, remove or loosen a test or a gate.
- Every commit ends with exactly `Co-Authored-By: Claude <noreply@anthropic.com>`; no model name, no session link.
- No coordinates in anything committed, and no number with four or more decimals in prose: write such figures
  in words. A commit hash or content hash is not such a number.
- Commit and push after every step; the container restarts. Two failed attempts on one symptom: stop and report.
- Do not hand back before the runs finish or a stop is hit.
- Every claim names a file and line, a run and job, or a source, or is marked unverified.
