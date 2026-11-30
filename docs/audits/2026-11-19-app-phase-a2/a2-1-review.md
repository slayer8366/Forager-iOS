# A2-1: independent review (branch `app-a2-1` at 272e607)

Reviewer session for dispatch `docs/dispatches/2026-11-30-a2-1-review.md` (record branch `ccr-8ee6e614-32enzt`). A
fresh session that did not write the work under review. Code is read only; this file is the only file changed.

Marks: **[read]** a file, log or published source read in this session; **[computed]** produced by this session's own
code or commands; **[inferred]** reasoned, not observed. Every iOS result is "simulator-checked", never "checked".
Nothing here ran on an iPhone.

The owner's words, as the dispatch carries them: "Keep going on the port and cascade the branches so we can cleanly
merge"; "Map first (Recommended)"; "Move Kotlin to 2.4.20", then "2.4.21"; "World view only (Recommended)". This review
merges nothing.

## 0. Starting state

- `git ls-remote origin` at the start: `app` 820224b, `app-kotlin` e427d84, `app-a2-1` 272e607, `app-a2-1-revert`
  e0f2937 **[computed]**. None moved from what the dispatch names, so the stop did not fire.
- Read before this section was written: the two dispatches, RECORD -225 to -229, the coder's report
  (`docs/audits/2026-11-19-app-phase-a2/a2-1.md`, 449 lines) and `git diff origin/app-kotlin..272e607`. No log, artifact
  or outside source had been downloaded when this section was committed.

## 1. Mechanism prediction, written before any download

Each is scored in the last section.

- **P1, the diff.** Eight files differ from `app-kotlin`, as -227 says. The workflow edits are additions only: no
  existing step's text, order, `if:` or exit path changes. The three new steps sit after A1's gating steps in their
  jobs. Expected weak point: the two new `app-bundle` steps run under `!cancelled()`, so they also run after an A1 gate
  has failed; that adds failures and removes none.
- **P2, the gates.** The framework gate reads a global defined text symbol, so it passes only if an object defining
  `_mln_c_version` is in the framework binary. It cannot tell the engine from a stub that defines that one name; the
  printed count of `mln_` functions (315, equal to the archive's count in the coder's report) is what speaks against a
  stub, and that count is printed, not gated. The app gate proves one small function reached the app's code and no more.
  The printed line proves that one function ran on the simulator and returned zero. Left unshown, predicted: a link of
  the whole engine; that the nine linker flags are needed or sufficient (the one object pulled in has no undefined
  symbols, and the revert kept the flags and still built); anything about the device target (`iosArm64`), whose
  framework is never linked in CI. The revert's logs will show the revert commit checked out, a successful build and
  the three FAIL lines, each a message only this revert produces.
- **P3, the counts.** B and C agree: jvm 262 tests in 116 suites; jvm-production 3 in 2; ios-smoke 61 and 7, 68 in 32
  suites; ios-memory 3, 1 and 1. Case lists identical. The logs of carried-over jobs in later attempts repeat attempt
  one's text.
- **P4, the lift.** `:brouter` resolves the same on both sides. In `:app` the lifted libraries do reach code that
  already runs: Compose's runtime uses coroutines and its iOS view controller uses the lifecycle artifacts, so A1's
  screen runs on the lifted versions, and A1's gates on C are the only evidence it still works. Licences: all
  permissive (Apache 2.0, BSD two and three clause, MIT, and the notices bundled with the engine such as ICU's); none
  copyleft; attribution notices are owed in a shipped app and are not yet in the tree.
- **P5, version fit.** A klib built by an older patch of the same Kotlin line read by a newer compiler is inside
  Kotlin's stated compatibility. Compose Multiplatform one patch apart is resolved upward by Gradle and is the normal
  case, but I expect to find no statement from the wrapper's publisher that it supports anything but the versions it
  was built with: accepted, not stated as supported. The newer SDK risks, at a full link, references to C++ library
  symbols the older SDK's library does not export, and linker warnings; not a refusal as such.
- **P6, size.** The framework is a static debug binary and its growth is mostly not what ships. I predict the app's
  debug dylib does grow by megabytes, more than the coder's "a few hundred bytes", because the Kotlin code of the
  wrapper and its dependencies is linked in a debug build whether called or not, while the engine's C code is not. The
  logs will not show a release size at all.
- **P7, the report.** Its sections 5 to 9 are stale on `app-bundle`, ios-smoke and ios-memory, as the dispatch says.
  The claim that the remaining 31 MB of framework growth is Kotlin code is marked inferred and I expect it to stay
  unverifiable from logs.
