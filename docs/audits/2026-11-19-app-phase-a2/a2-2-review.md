# A2-2: independent review (branch `app-a2-2` at 9c4c181)

Reviewer session for dispatch `docs/dispatches/2026-12-01-a2-2-review.md` (record branch `ccr-8ee6e614-32enzt`). A
fresh session that did not write the work under review. Code is read only; this file is the only file changed.

Marks: **[read]** a file, log or published source read in this session; **[computed]** produced by this session's own
code or commands; **[inferred]** reasoned, not observed. Every iOS result is "simulator-checked", never "checked".
Nothing here ran on an iPhone.

The owner's words, as the dispatch carries them: "Keep going on the port and cascade the branches so we can cleanly
merge"; "Map first (Recommended)"; "World view only (Recommended)"; "Share it, keep address out of the repo". This
review merges nothing.

## 0. Starting state

- `git ls-remote origin` at the start: `app` 820224b, `app-kotlin` e427d84, `app-a2-1` 6411ae8, `app-a2-2` 9c4c181,
  `app-a2-2-revert` 941b5e4 **[computed]**. None moved from what the dispatch names, so the stop did not fire.
- Read before this section was written: the two dispatches, RECORD -227 to -232, the coder's report
  (`docs/audits/2026-11-19-app-phase-a2/a2-2.md`, 379 lines), the head of `a2-1-review.md`,
  `git diff origin/app-a2-1 origin/app-a2-2` for `.github` and `app`, the same diff against the revert branch, and the
  head of `tools/png-region.py`. No log, artifact, sources jar or outside source had been downloaded or opened when
  this section was committed.

## 1. Mechanism prediction, written before any download

Each is scored in the last section.

- **P1, the diff.** Seven files, as -232 says. In `app.yml` one step is removed (the stdout gate on the version line)
  and seven steps are appended after the last A1 step; no other step's text, order, `if:` or exit path changes. Every
  new gate exits non-zero on its failure. Expected weak points: every new step runs under
  `!cancelled() && env.UDID != ''`, the same condition A1's later steps use, so the A2 gates are skipped, not failed,
  if the simulator was never created; that is safe only if the step that creates it fails the job, which I expect it
  does. The default launch no longer calls the engine at all, so on the no-argument path nothing of the engine runs.
- **P2, the removed gate.** I expect the coder's reading to hold: the binding compares the C version with a constant
  and throws, with no debug-only guard, on the one path that creates a runtime. Two things I expect to find that the
  report does not say. First, the old gate printed the number and matched it exactly on the default launch; the new
  one shows it only by inference, on the argument launch, so the claim "the engine's function runs at an ordinary
  launch" is no longer covered, and nothing needs it. Second, a thrown mismatch has to surface as a missing
  `A2: style loaded` (a crash, or a `Failed` state); I expect one of the two and will say which the source gives.
- **P3, the new gates.** `A2: style loaded` alone does not prove a drawn map: it is a state the wrapper sets, and I
  expect it is set from an engine callback, not from the app's own input. The colour gate is the proof, for two
  reasons I expect to confirm: the composable sits on a box of A1's colour, so an empty or transparent map view cannot
  give blue, and the colour exists in the app only as text inside the style, so only something that parsed the style
  can paint it; the revert moving the screen to green with the gate text unchanged shows the screen follows the style.
  A placeholder painted by the wrapper in the style's colour would need the wrapper to parse the background layer
  itself; I expect no such code. The logs will add a wrapper line naming Metal and the first frame. The negative check
  at 24 is not a weakness: a wider tolerance counts more pixels as A1's colour, so it is the stricter side of a
  must-fail check; but the check is nearly redundant, since a band that is 98 percent within 8 of blue cannot be 98
  percent within 24 of E0218A. Its own threshold is weak in isolation (a band 97 percent E0218A would still "fail" it).
  The `map failed` gate would fire on style text the engine rejects (broken JSON, an unknown version or layer type);
  I expect nothing in any run shows that, so the gate is unproved in the failing direction, and I expect the wait
  loop to exit early on it as written.
- **P4, the revert.** One line of app code differs. The logs will show the revert commit checked out, a compiled
  build, every gate OK up to and including `A2: style loaded`, and one FAIL whose text names blue wanted and green
  found. The real branch's `A2LocalMap.kt` at 9c4c181 equals the one at a69db17.
- **P5, the counts.** B and C agree: jvm 262 in 116; jvm-production 3 in 2; ios-smoke 61 and 7, 68 in 32; ios-memory
  3, 1 and 1. Lists identical. A1's gate lines identical in text between B and C apart from the removed pair.
- **P6, network.** No tile host in the tree or in any log. The wrapper's library holds a default demo style address
  (the report says so); it is a string in the dependency, not in this repository, and the app passes its own style.
  The interceptor's zero is worth little by itself: I expect the interceptor is consulted only for requests that reach
  the wrapper's resource provider, and with an empty style none is made, so the same zero would print whether or not
  the counter works. What carries the claim is the style having nothing to fetch. The runner has network, so the run
  cannot show that the app works without it. I expect the simulator's log for the process to show no connection.
- **P7, size.** The framework is static and the debug build links per-library objects, so the app holds only what is
  reachable. A2-1 reached one C function and through it most of the engine's C++; A2-2 reaches the wrapper's Compose
  map code and the rest of the Kotlin binding. I predict the 21 MB is mostly Kotlin code (the wrapper, its binding,
  and the libraries they pull: coroutines, serialization, an HTTP client if the resource provider uses one) with its
  debug information, and a smaller part further engine members (the renderer backend). I expect the artifact's symbol
  listing to let me split it by name prefix, not by exact bytes.
- **P8, attribution.** Nothing is owed for what this step shows on screen: no map data and no tiles. What is owed in
  any distributed binary is the engine's and wrapper's licence notices (already a should-fix from A2-1). A2-3 must
  show the data's attribution visibly on the map and should keep the attribution control; the engine's own licence
  does not require its logo.
- **P9, the report.** Its lines will match the logs. Candidates for unsupported claims: "the engine drew 0000FF
  exactly" (true of the band only, four fifths of the height); "no network needed" read as "no network used"; the
  framework growth explained as "the wrapper's Kotlin code now reachable" before measurement.
