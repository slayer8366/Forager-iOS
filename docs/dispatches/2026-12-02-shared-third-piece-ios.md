# Dispatch 2026-12-02: SF2 closed, then the third shared piece (CivilTwilight) on iOS: pre-build report only, then stop

For a coder session. Governing rules: this repository's `CLAUDE.md` and through it Forager's `CLAUDE.md` (`pre-main`),
including its rule on the Restricted Object. Record: RECORD -241.

## The owner's word
"Merge when ready, begin the next part"; asked which part, "Third shared piece"; asked which file,
**"CivilTwilight (Recommended)"**. `app-shared-2` was merged into `app` at c991a11 on the first of these words.

## Bases
Branch `app-shared-3`, cut from `origin/app` at c991a11. If it moved, stop. Push the branch at its base first.

## Part A: SF2, built now
The review of the second piece (`docs/audits/2026-12-01-shared-second-piece-ios-review.md`, SF2): `tools/shared-reach.py`
reads only `brouter/build.gradle.kts` and the root build file, and missed four of seven ways to depend on `:shared`
(`project(":shared:x")`, a concatenated project path, another concatenation, a file dependency on a `shared/` jar).
Finish line: the gate reads every `*.kts`, `*.gradle` and `*.toml` outside `shared/` (including `settings.gradle.kts`,
`gradle/` and `app/build.gradle.kts`), and each of the seven variants turns it red on a copy, shown in CI, with the
real tree green. The same tests-first order as Part A of the last dispatch: controls over stubs seen red, then the fix.

## Part B: CivilTwilight, report only
The Forager half is a pre-build report too (Forager dispatch 2026-12-02-01, branch `shared-civil-twilight`); nothing has
moved. Write, in `docs/audits/2026-12-02-shared-third-piece-ios.md`, after reading Forager's `pre-main` d4475197b:
- what the iOS side would need for each of the Forager report's "what moves" options (pin, test copies, map rows);
- `CivilTwilightTest` and `SunCrossingTest`: every use of `java.time` or another JVM-only API, and how each could be
  replaced in `commonTest` (kotlinx-datetime is a new dependency: name its version and say so; plain epoch arithmetic is
  another way); every name Kotlin/Native refuses (F1);
- the comparison question: which assertions compare floating results exactly; what Phase 1's finding H and the
  brouter port's msun work (the `MsunCosTableTest` and `MsunAtan2PairsTest` path, `tools/msun-ref/`) say about
  `cos`, `sin`, `tan`, `acos` and `asin` on Kotlin/Native against the JVM; and whether a probe can measure it now
  (a commonTest that prints, on the JVM and the simulator, `sunAltitudeDegrees` for a fixed set of instants and places
  written in words, run in CI on a throwaway branch `app-shared-3-probe`, never merged). The probe is allowed; nothing
  else of Part B is built.
Then stop and hand back. The planner takes the options to the owner.

## Rules
Your own clone. GitHub through `gh api` REST only. No pull request. No merge. No force push. Nothing written to
slayer8366/Forager. Do not edit `RECORD.md` or `CLAUDE.md`. Never loosen a test or a gate. Commits end with exactly
`Co-Authored-By: Claude <noreply@anthropic.com>`, author slayer8366 with the no-reply address. No coordinates in anything
committed, and no number with four or more decimals in prose. macOS jobs "not acquired by Runner": rerun once with
`rerun-failed-jobs`, then tell the planner the run id and stop waiting on it. Push after every step. Every iOS result is
"simulator-checked". Every claim with file and line, run and job, or marked unverified.
