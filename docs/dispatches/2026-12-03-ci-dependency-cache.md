# Dispatch 2026-12-03: CI caches dependencies and the Kotlin/Native toolchain

For Plumb Ledger, coder. Record: RECORD -263 (the owner's word), -264 (this intent). Rules as in
`docs/dispatches/2026-12-02-k4-xcode.md`.

## The owner's word, 2026-12-03, verbatim
"Go ahead and cache dependencies in CI to end those" (seven Maven Central 429 or plugin-download failures across both
repositories on 2026-12-02 and -03, every one before any test ran; here: brouter `jvm` on `kotlin-native-prebuilt` and on
`kotlin-gradle-plugins-bom`, and probe-b's KSP plugin). This supersedes the planner's T8 in A2 ("No cache: every run is
cold", `app.yml:2`).

## Branch
`ci-cache` from `origin/app` (0c2fe0a or later; name it). Merges into `app` on the owner's word.

## Step 1: pre-build report, pushed before any workflow change
`docs/audits/2026-12-03-ci-dependency-cache.md`: for `app.yml`, `brouter.yml` and `shared.yml`, each job's downloads
(Gradle distribution, plugins, Maven dependencies, the Kotlin/Native prebuilt and its dependencies under `~/.konan`, the
fetched Forager `shared/`) and their hosts; which failures each cache would have prevented; your design: which branches
write and which read (GitHub's scope: own branch, the default branch `main`, a PR's base; this repository's work lands on
`app`, not `main`, so say how runs on `app-*` branches get a warm cache), keys and invalidation (Kotlin version, the
version catalog, the wrapper), Linux and macOS caches kept apart, size against the 10 GB limit. Gradle's build cache and
configuration cache must stay off: tests and compiles execute. **What T8 protected must still be protected:** the reasons
recorded for cold runs (read `app.yml:2` and RECORD around the A2 decisions, -2xx) and how each gate that relied on a cold
run (the pin fetch's controls, the reach gate, the own-sources control, the Xcode gate) still bites with a cache. Your
mechanism prediction; the four disclosures.

## Step 2: the change
Workflow files only, pinned SHAs (the same `gradle/actions/setup-gradle` and `actions/cache` SHAs Forager uses, unless you
say why not). A comment line per change citing RECORD -263.

## Step 3: evidence
1. A cold and a warm run of each workflow, by run and job, with the restore lines; a warm run of one Linux and one macOS
   Gradle invocation with `--offline` that succeeds (throwaway branch `ci-cache-offline-check` if it needs a workflow edit).
2. Every gate line equal to the cold baseline's (as K-4 compared them), test counts equal, no test or compile task
   FROM-CACHE or UP-TO-DATE.
3. The caches' sizes (`gh api repos/slayer8366/Forager-iOS/actions/caches`).
4. What still reaches the network on a warm run.
