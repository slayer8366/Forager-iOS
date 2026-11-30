# Dispatch 2026-11-30: A2-1, the map dependency linked, nothing drawn yet, stacked on `app-kotlin`

For a coder session. `CLAUDE.md` here points to Forager's `CLAUDE.md` (slayer8366/Forager, branch `pre-main`; a
local clone is at `/home/user/Forager`, read with `git show origin/pre-main:CLAUDE.md`). It governs, including its
rule on the Restricted Object. Record: RECORD -225 on branch `ccr-8ee6e614-32enzt`.

## The owner's word

"Keep going on the port and cascade the branches so we can cleanly merge". Earlier, in force: "Map first
(Recommended)"; "Move Kotlin to 2.4.20", then "2.4.21"; "World view only (Recommended)"; "Share it, keep address
out of the repo"; "Both on branches, one merge word". The planner's reading of "cascade": this branch is cut from
the head of `app-kotlin`, which is not merged, and merges after it.

## Branch

`app-a2-1`, cut from `origin/app-kotlin` at e427d84. `origin/app` is 820224b. If either moved, stop. Nothing is
merged into `app`, `app-kotlin`, `brouter-port` or `main`.

## What A2-1 is

Read, on `app-kotlin`: `docs/audits/2026-11-19-app-phase-a2/a2-prebuild.md`, section 8 ("The baseline every step
keeps" and "A2-1"), and `docs/audits/2026-11-19-app-phase-a2/kotlin-2-4-move-prebuild.md` (K-3 and what it says the
wrapper at the 0.20 line needs), and `kotlin-2-4-move.md` beside it. Those were written before the Kotlin move was
built; treat every claim as a premise.

The step: the MapLibre Compose wrapper, the 0.20 line's first release, as a dependency of the app, linked into the
framework and the app bundle. No map composable, no style, no network. A1's screen and gates unchanged.

## Step 1: a first report, committed and pushed before any build file changes

`docs/audits/2026-11-19-app-phase-a2/a2-1.md` with:
- the premises you checked, each with its source: the wrapper's exact coordinates and version on Maven Central;
  the Kotlin and Compose Multiplatform versions it was built with, against ours (Kotlin 2.4.21, Compose
  Multiplatform 1.12.2); what it needs at link time on iOS under that release (a native MapLibre framework to
  fetch and embed, or nothing; which linker flags); its licence and its transitive dependencies;
- A2-1 restated for that release: exactly which files change;
- your prediction of every gate line, including the ones that must not change;
- the four disclosure sections: confirmed against inferred; could not determine; premises that were wrong;
  decided beyond scope.

If the wrapper needs a second version to move (Compose, Gradle, Xcode, the deployment target), stop after the
report. If it needs a native binary fetched, it goes through `fetch-pinned.sh` with a pinned size and hash, as
the pre-build says.

## Step 2: build

- A baseline commit first that changes nothing the build reads except adding `app-a2-1` to the workflows' branch
  lists, so CI runs here; let it run and keep its run ids. Then the change, in as few commits as it needs.
- Every A1 gate line in the pre-build's baseline list must still print, in the same jobs, unchanged. The engine
  workflow's counts must be unchanged (jvm 262 in 116 suites; jvm-production 3; ios-smoke 61 and 7 in 32 suites;
  ios-memory 3, 1 and 1).
- New gate: a line that proves the dependency is really in the build, not merely declared. The pre-build
  proposed `OK: MapLibre.framework is embedded and the app links it`; under this release the right proof may
  differ. Choose a check that would fail if the dependency were removed, and show it failing once (a control in
  the same job, or a revert run on a throwaway branch `app-a2-1-revert`, never merged), on a build that compiled.
- A job that fails on an outside error (a download) may be rerun alone with a `gh api` POST to
  `.../jobs/<id>/rerun`. Never push an empty commit to restart CI.

## Step 3: complete the report

Run ids and job ids, each gate line as printed with its log line number, the comparison of baseline against
change (test lists and counts), build time and app size before and after, what you could not verify, calls made
beyond this file. Every result is "simulator-checked", never "checked". State what this does not show: no map is
drawn; nothing ran on an iPhone.

## Rules

- Your own clone (`/home/user/forager-ios-5a`). GitHub through `gh api` REST only. No pull request. No merge.
  No force push, rebase, amend or reset; on a rejected push, fetch and merge with a message carrying the trailer.
- Never ignore, remove or loosen a test or a gate. Do not edit `RECORD.md` or `CLAUDE.md`.
- The tile server's address appears in no committed file and no log. This step needs no network at run time.
- Every commit ends with exactly `Co-Authored-By: Claude <noreply@anthropic.com>`; no model name, no session link.
- No coordinates in anything committed; write version strings with four or more decimals split or in words.
- Commit and push after every step; the container restarts. Two failed attempts on one symptom: stop and report.
- Every claim names a file and line, a run and job, or a source, or is marked unverified.
