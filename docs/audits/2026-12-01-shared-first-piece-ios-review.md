# Review 2026-12-01: the first shared piece on iOS (branch `app-shared-1`)

Independent review under `docs/dispatches/2026-12-01-shared-first-piece-ios-review.md` (branch `ccr-8ee6e614-32enzt`).
The reviewer is a fresh session that did not write the code. Every iOS result below is "simulator-checked".

Heads confirmed before any work, by `git fetch origin <branch>` and `git rev-parse`: `app-shared-1` 4da0f2f,
`app-a2-2` 2497a2f, `app-shared-1-revert` 566d2d2. They match the dispatch.

## 0. Mechanism prediction (committed and pushed before any CI log or artifact was downloaded)

Written after reading only the tree at 4da0f2f (the workflows, `shared/build.gradle.kts`, the three scripts under
`tools/`, `tools/shared-tests.py`, the test copy and the map), the two dispatches and RECORD -234 and -235. No CI
log, job list or artifact had been read, and the coder's report had not been read beyond its file name. Each item is
a prediction of what the later sections will find, to be scored at the end.

P1. **Diff.** The diff against `app-a2-2` holds only what the dispatch allows. `app.yml` changes in its branch list
only. `brouter.yml` changes in `paths-ignore` only, and every gate step is still there. The new ignore lines are safe
today, because the engine's tasks read none of the four ignored paths, with one thing to state: the engine's Gradle
build does configure `:shared` (it is in `settings.gradle.kts`), so the claim rests on configuration reading no file
under `shared/src`, the pin or the map.

P2. **Fetch script.** The tree id is recomputed from files on disk (a throwaway index and `git add -A -f`), not read
from the object store. I expect it to refuse a short id, a branch name and an uppercase id (the forty lowercase hex
test, `tools/fetch-shared.sh:41`). I expect three weaknesses when I try it:
 (a) anything on disk under a folder named `.git` inside the fetched folder is invisible to `git add`, so it would
     not change the tree id; I predict Gradle also skips it by its default excludes, so it is not compiled, but this
     needs trying;
 (b) inside `$(disk_tree ...)` bash clears `set -e`, so a failing `git add` does not stop the function; I predict
     this still fails closed (the tree printed is not the pinned one);
 (c) a file added after the check and before the compile is not seen (nothing rechecks after the fetch task), and a
     source file committed in this repository under `shared/src/commonMain/kotlin` would be compiled beside the
     fetched ones without being part of the checked tree.
I predict no credential is sent (the fetch runs in a new repository of its own, so the checkout's local
configuration does not apply) and that the only writes outside `<dest>`'s parent are short-lived `mktemp` folders.
Some failures (a failing checkout, for one) will exit non-zero with git's message but with no `FAILED` or `REFUSED`
line, against the script's header.

P3. **Controls.** Each of the three controls fails at the line it names. Control 3 is named "failed fetch" but its
fetch does not fail; it is refused on the tree, the same refusal as control 1. Refusals no control exercises: the
commit mismatch (`fetch-shared.sh:94`), the stamp mismatch with a matching tree (`:80`, the very case the coder says
a local test found), the staged and final tree checks (`:102`, `:107`), the pin format failures and a real network
failure (`:91`).

P4. **Fetch on every build.** The CI logs will show `> Task :shared:fetchForagerShared` with no outcome suffix
before the first compile task in every job, because the source folder is declared `builtBy` the task and the task is
never up to date. Nothing fetched is committed on either branch.

P5. **Tests.** The copy drops and loosens nothing: same nine assertions in three tests, with two names losing a
comma. `shared/test-map.tsv` is checked in CI only by `tools/shared-tests.py`, only in the macOS job, and only
against the two result folders, never against Forager's Android file. The comparison line can print OK when a mapped
test is skipped on both sides, or fails on both sides, since it compares outcomes for equality; it cannot print OK
when a mapped test is missing on one side. A whole test class added here with no row in the map is not seen by it.

P6. **Compile gate.** On Linux a compile error in the test sources would be seen twice over (the Gradle step itself
exits non-zero under `pipefail`, and the `^e: ` count runs over the whole log), though the gate does not require the
test compile task's header there. An error whose line does not begin `e: ` (a linker error, an `error:` line) is not
seen by the pattern on either job; only Gradle's exit status catches it.

P7. **Revert.** One test fails on the JVM and on the simulator, the thresholds test, with expected 0.3 and actual
0.25, on a build whose compile tasks all ran. The other two tests pass because they are written relative to the
constants. The real branch's pin is unchanged.

P8. **Baseline against change.** The engine's four jobs give identical case lists and counts (262 in 116; 3; 61 and
7 in 32; 3, 1 and 1). The new Kotlin plugin task is one the multiplatform plugin registers at the root when a second
multiplatform project joins the build; I do not know its name yet.

P9. **Merging.** If Forager's branch is merged with a merge commit, nothing breaks. If it is squashed or rebased and
the branch deleted, the pinned commit becomes unreachable and the fetch fails loudly some time later, breaking
`shared.yml` only (the app and the engine do not depend on `:shared`).

P10. **The coder's report.** At least one claim will be stronger than its evidence, most likely about credentials or
about "every failure" printing a named line.
