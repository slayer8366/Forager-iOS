# CI caches Gradle's dependencies and the Kotlin/Native toolchain

Dispatch `docs/dispatches/2026-12-03-ci-dependency-cache.md` (on `records-after-236`), RECORD -263 (the owner's word), -264
(the intent). Coder: Plumb Ledger. Branch `ci-cache`, cut from `origin/app` at `0c2fe0a` (read from the remote before the first
action: `0c2fe0a0fdc9878c4ac3d08a6b0b76e8adc9c8d5`; `ci-cache` did not exist). Every iOS result here is "simulator-checked",
never "checked".

The owner's word, quoted by RECORD -263: "Go ahead and cache dependencies in CI to end those".

## Part 1. The pre-build report (written and pushed before any workflow change)

### 1.1 What each job downloads today, and from where (read from the cold baseline)

The baseline is the last run of each workflow on `0c2fe0a`, all attempt 1, all success: `app` 47023982275, `shared`
47023982173, `brouter` 47023982171. Logs read through `gh api .../actions/jobs/<id>/logs`. Only `app-framework` runs Gradle
with `--info`, so only it lists every Gradle download (496 `Downloading https://` lines: 321 repo.maven.apache.org, 114
dl.google.com, 60 plugins.gradle.org, 1 services.gradle.org). The other jobs print the wrapper's and Kotlin/Native's
downloads only; that they resolve from the same repositories is read from `settings.gradle.kts:2-18` (plugin portal and
Maven Central for plugins; Google's Maven filtered to `androidx.*`, then Maven Central, for dependencies).

| Download | Where it lands on the runner | Host | Jobs |
|---|---|---|---|
| Temurin 21.0.13+9 (setup-java) | runner tool cache | github.com (adoptium/temurin21-binaries) | every job but png-region |
| Gradle 9.0.0 distribution, 134,491,514 bytes (`gradle/wrapper/gradle-wrapper.properties`, SHA-256 pinned there) | `~/.gradle/wrapper/dists` | services.gradle.org | every Gradle job |
| Gradle plugins (Kotlin 2.4.21 multiplatform, Compose compiler, Compose Multiplatform 1.12.2, atomicfu, and their POMs and BOMs) | `~/.gradle/caches/modules-2` | plugins.gradle.org, redirected to repo.maven.apache.org for the Kotlin artifacts (the failure texts below show both) | every Gradle job |
| Maven dependencies (Kotlin stdlib and compiler jars, kotlinx, Compose and MapLibre Compose klibs, androidx klibs) | `~/.gradle/caches/modules-2` | repo.maven.apache.org; dl.google.com for `androidx.*` | every Gradle job; the androidx and Compose ones only where `:app` is configured and resolved |
| Kotlin/Native prebuilt 2.4.21, resolved as a Gradle dependency (`:brouter:kotlinNativeBundleConfiguration`), then unpacked: macos-aarch64 290,160,802 bytes, linux-x86_64 219,973,234 bytes (Content-Length read 2026-12-03) | the tarball in `~/.gradle/caches/modules-2`, unpacked to `~/.konan/kotlin-native-prebuilt-<host>-2.4.21` (`app-framework` log, lines 1152-1159) | repo.maven.apache.org | brouter jvm, app-klibs, shared-linux (linux-x86_64); ios-smoke, ios-memory, app-framework, app-bundle, shared-ios (macos-aarch64). Not jvm-production (no Kotlin/Native line in its log) |
| Kotlin/Native's own dependencies: `llvm-21-aarch64-macos-essentials-97.tar.gz` (151,150,049 bytes) and `libffi-3.3-1-macos-arm64.tar.gz` | `~/.konan/dependencies` (archive under `dependencies/cache`) | download.jetbrains.com | the five macOS jobs. None on Linux (no such line in the three Linux logs) |
| Forager's `shared/` at the pinned commit (`tools/fetch-shared.sh`, git) | `shared/build/fetched` in the workspace (`shared/build.gradle.kts:24`) | github.com (slayer8366/Forager) | every job that configures and builds `:shared` |
| Android test names (`tools/fetch-android-tests.sh`) | `$RUNNER_TEMP/android-tests` | raw.githubusercontent.com / github.com | shared-linux |
| The oracle jar and profiles (`tools/fetch-oracle.sh`), the pinned tiles (`tools/fetch-tiles.sh`), msun's reference (`tools/fetch-pinned.sh`) | `brouter/build/...` in the workspace | github.com (abrensch/brouter, this repository's releases) | the four brouter jobs |
| XcodeGen 2.46.0 (`tools/fetch-pinned.sh`) | `build/xcodegen` in the workspace | github.com | app-bundle |

### 1.2 The failures, and which cache would have prevented each (read)

Every failed job in this repository from 2026-12-02 to 2026-12-03 06:00 UTC was scanned for a resolution error (all
attempts; `gh api .../runs/<id>/attempts/<n>/jobs`). Fifteen job attempts failed on a download, every one in Gradle's
configuration, before any task ran, every one on a Linux runner:

| Run / attempt / job | What failed | Would have been prevented by |
|---|---|---|
| brouter 46823734293 / 1 / jvm; / 2 / jvm-production; brouter 46957573287 / 1 / jvm-production; 46957857483 / 1 / jvm; 46958040704 / 1 / jvm; 46958363325 / 1 / jvm; 46982723815 / 1 / jvm; 47000753637 / 1 / jvm and jvm-production | `classpath`: `kotlin-gradle-plugin:2.4.21` POM, whose parent `kotlin-gradle-plugins-bom:2.4.21` answered "Received status code 429 from server: Too Many Requests" at repo.maven.apache.org (via plugins.gradle.org) | the Gradle dependency cache (`modules-2`) |
| shared 46958040456 / 1 / shared-linux; 46958286395 / 1 / shared-linux; 46997252407 / 1 / shared-linux | the same plugin classpath 429 | the same |
| brouter 46956364193 / 1 / jvm (on `app`, `c991a11`) | `:brouter:kotlinNativeBundleConfiguration`: `kotlin-native-prebuilt-2.4.21.pom`, 429 | the Gradle dependency cache (the prebuilt is a Gradle dependency) together with `~/.konan` (else it is unpacked again from the cached tarball, no network) |
| probe-b 47001726105 / 1 and 2 / probe-b-linux | "Plugin [id: 'com.google.devtools.ksp', version: '2.3.12'] was not found" | a cache of the probe branch's own Gradle home; the probe workflow is not on `app` and is not changed here |

The planner's count is seven across both repositories; mine is fifteen job attempts in this repository alone, counted by job
rather than by occurrence. Each was rerun green or was a probe; none was a code failure. No macOS job failed on a download in
that window (read).

### 1.3 The design

**What is cached, per job, and nothing else.**
- `~/.gradle/caches/modules-2` (downloaded artifacts and their metadata) and `~/.gradle/wrapper/dists` (the Gradle
  distribution), in every job that runs Gradle (every job but png-region).
- `~/.konan`, without `~/.konan/*/klib/cache` (the toolchain's own precompiled stdlib and platform-library caches, which
  Kotlin/Native writes when it links), in every job that runs Kotlin/Native (every Gradle job but jvm-production).
- Not cached: `~/.gradle/caches/build-cache-1` (Gradle's build cache), `transforms-*`, `jars-*`, the compiled build scripts
  under `~/.gradle/caches/<version>/`, `~/.gradle/gradle.properties`, any `.gradle/` or `build/` folder in the workspace
  (task outputs, test results, configuration cache), the fetched `shared/`, tiles, oracle and XcodeGen. So everything
  generated is generated in the job, and only what was downloaded is restored.

**Why `actions/cache` alone, not `gradle/actions/setup-gradle`.** The dispatch asks for Forager's pins unless I say why not.
`actions/cache` is at Forager's SHA, `55cc8345863c7cc4c66a329aec7e433d2d1c52a9` (v6.1.0; Forager `pre-main`
`.github/workflows/ci.yml:124`, `:565`; the tag `v6.1.0` resolves to that commit, read with `gh api`). `setup-gradle`
(`67621b124fd2e251c5e8a0e6e3b91318f2287669`, v6.3.0, Forager `ci.yml:117`) is not used, for four reasons read from its
`action.yml` and `docs/setup-gradle.md` at that SHA:
1. It writes only on the default branch unless told otherwise (`cache-read-only` defaults to true off `main`, `action.yml:25-30`).
   Here `main` runs none of these workflows (`main`'s `.github/workflows` holds only `publish-tiles.yml` and
   `publish-cos-tiles.yml`, read), so by default nothing would ever be written.
2. It caches only paths inside Gradle's user home (`gradle-home-cache-includes`, `action.yml:65-70`), so `~/.konan` needs
   `actions/cache` anyway.
3. Its default provider, `enhanced`, is "powered by proprietary technology" (`docs/setup-gradle.md:7`, `:134`), and it keys
   each entry by job and commit (`docs/setup-gradle.md:236`), so it writes a new entry per job per run.
4. It saves `caches` and `notifications` wholesale (`action.yml:65-70`), which includes transforms and compiled scripts:
   generated content I want generated in each job (above). Explicit keys also make the invalidation the dispatch asks for
   visible in the workflow.
Lost by not using it: its wrapper-jar validation (the distribution itself stays checked by `distributionSha256Sum`,
`gradle-wrapper.properties:3`) and its job summary.

**Keys and invalidation.**
- Gradle: `deps-v1-<runner.os>-<runner.arch>-<workflow>-<job>-<hash>`, the hash over `gradle/wrapper/gradle-wrapper.properties`,
  `gradle/libs.versions.toml`, every `*.gradle.kts` and `gradle.properties`. A new wrapper, Kotlin version, catalog entry or
  build-script change makes a new key; the restore key `deps-v1-<os>-<arch>-<workflow>-<job>-` restores the newest older
  entry for that job, the build downloads only what is new, and the job saves a new entry. One entry per job, because the
  jobs resolve different sets (brouter alone, `:app`'s Compose and MapLibre klibs, `:shared`), and a shared entry would be
  written by whichever job finished first.
- Kotlin/Native: `konan-v1-<runner.os>-<runner.arch>-<kotlin>`, `<kotlin>` read from the catalog's `kotlin = "..."` line by a
  step that fails if it finds none. No restore key: another Kotlin's toolchain is no use. One entry per OS shared by every
  job on it, because the toolchain and its dependencies are the same for every job on a host (1.1: the five macOS jobs
  download the same two archives; the Linux jobs none). If two jobs miss at once, the first to finish saves and the others'
  saves are refused with a warning, not a failure.
- `actions/cache` saves only when the job succeeds (`post-if: success()`, its `action.yml`), and only on a key miss, so a
  failed or partial job never writes, and an entry is never overwritten.

**Linux and macOS apart.** `runner.os` and `runner.arch` lead every key, so an entry is restored only on the same OS and
architecture (Linux X64; macOS ARM64).

**Which branches write and which read.** GitHub lets a run restore entries from its own branch, then from the default branch
(`main`); a pull request's run also reads its base branch. Every branch here both reads and writes (on a miss). So:
- The first run of a workflow on a new branch (`app-*`, a revert branch, a probe) is cold, and is the one exposed to 429s.
  Every later run on that branch is warm.
- Runs on `app-*` branches cannot read `app`'s entries: work lands on `app`, not `main`, and `main` runs none of these
  workflows. Within workflow files nothing closes that gap. Two ways that would, each the owner's or the planner's to choose
  and neither done here: make `app` the default branch, so every branch reads `app`'s entries; or a workflow on `main` that
  warms the same keys. A pull request into `app` would also read `app`'s entries (brouter.yml has a `pull_request` trigger).

**Size against the 10 GB limit.** Estimated before any run (measured in Part 2): per branch, nine Gradle entries (four Linux
at a few hundred MB, the Linux prebuilt tarball 220 MB in three of them; five macOS, the macOS tarball 290 MB in each, the
wrapper distribution 134 MB in all nine) and two Kotlin/Native entries (macOS: the unpacked toolchain and LLVM; Linux: the
unpacked toolchain). Compressed, perhaps 4 to 7 GB per branch. Over 10 GB in total GitHub evicts the least recently used
entries; nothing fails, an evicted job runs cold. So about one active branch stays fully warm at a time. If the measured
sizes say otherwise, Part 2 says so; shrinking (dropping the tarball from `modules-2` once `~/.konan` holds it unpacked) is
not tried here, because whether Kotlin's plugin then resolves it again is not known.

**Gradle's build cache and configuration cache stay off.** Neither is set in `gradle.properties` (read: two lines, JVM
arguments and code style) nor on any command line; `app-framework`'s `--info` log prints "Build cache is disabled" (baseline
line 221 and on). The cache adds no Gradle property and no flag. And the folders those caches would use are not in any cached
path, so even if one were switched on, a runner would start with it empty.

### 1.4 What T8 protected, and how each gate that relied on a cold run still bites

T8 is A1's, not A2's: A1's pre-build report, section 7, row T8, "Caching `~/.konan` and `~/.gradle`": "**None in A1.** The
first runs should show the cold time and cannot be fooled by a stale cache; a pinned `actions/cache` can follow with numbers
to justify it" (commit `52d32a9`, `docs/audits/2026-11-18-app-phase-a/a1-prebuild.md`), adopted in RECORD -201 ("no CI cache
in A1") and carried as `app.yml:2`. A2's T8 is "Logging: counts, never tile URLs" (`a2-prebuild.md:600`). RECORD -263 calls
it A2's.

What a cold run was relied on for, and what holds it with this cache:

| What relied on a cold run | Where | How it still bites |
|---|---|---|
| "Cannot be fooled by a stale cache": a task's output could be reused instead of executed | T8 | Only downloads are restored (1.3). Task outputs live in the workspace's `build/` and `.gradle/`, new on every runner; the build cache is off and its folder is not restored. Evidence (Part 2): every task header line in every job equal cold and warm, no compile or test task FROM-CACHE or UP-TO-DATE that was not so in the cold run. |
| The framework link ran in this job | `app.yml` app-framework, "The framework, its binary and lipo -info" (fails on SKIPPED, UP-TO-DATE, NO-SOURCE, FROM-CACHE) | Unchanged; its input is the workspace log. Same for `tools/compile-gate.sh` (fails unless each named compile task's header has no outcome) in both shared jobs. |
| "A fresh runner has no earlier test output, so the task cannot be up to date here" | `brouter.yml` jvm-production comment | Still true: test results are in `brouter/build/`, not cached. `junit-ran.py` reads that folder. |
| The pin fetch's controls, and "every cold build of `:shared` fails ... while a warm machine keeps building" (RECORD, review of the first shared piece) | `tools/fetch-shared-controls.sh`, `fetch-shared-mutations.sh` (in `$RUNNER_TEMP`); the build's fetch into `shared/build/fetched` | Neither path is cached: every CI build of `:shared` still fetches the pinned tree from github.com and checks it, so a pin to a vanished commit still fails in CI on the next run. The "warm machine" of that entry was a developer's workspace, not Gradle's home. |
| The reach gate (S1, SF2) | `tools/shared-reach.py` | Reads the repository's files only; the cache adds no `*.kts`, `*.gradle` or `*.toml` and leaves every push `paths`/`paths-ignore` list as it was (only `app.yml`'s branch list gains `ci-cache`). |
| The own-sources control (S3) | `tools/shared-own-sources-control.sh` | Runs a Gradle compile of a planted file in the workspace and requires it refused; the restored `modules-2` cannot supply a source file. |
| The Xcode gate | app-framework and app-bundle select step; the `xcodebuild -version` print in the others | No Xcode state is cached. |
| A1-1's P6 inference: the native stdlib is the bundle's own, "by elimination" because the job started cold and downloaded no `kotlin-stdlib` klib | `a1-1-app-module.md:155-165` | Cannot be repeated on a warm run, since nothing is downloaded. It stays true of the run it was made on; a later reading of the same question needs a cold run, which the first run on any new branch, or a run with a changed Kotlin version, still is. Disclosed, not closed. |
| Toolchain integrity: a corrupt or wrong `~/.konan` restored | new | Keyed by Kotlin version and host; written only by a successful job; `klib/cache` (compiled by the toolchain) is not restored. Not checked beyond that (disclosed). |

### 1.5 Mechanism prediction (before any run)

- First run on `ci-cache`: every restore misses ("Cache not found for input keys"), the jobs download as in the baseline,
  and each successful job saves its Gradle entry; one Linux and one macOS job save the Kotlin/Native entry, the others
  warn that the key is being created or exists.
- A full rerun of that run (the warm run): every restore hits its exact key. Gradle resolves every static version from
  `modules-2` without a request; the wrapper finds its distribution; Kotlin's plugin finds the unpacked bundle and its
  dependencies in `~/.konan` and downloads nothing. `app-framework`'s 496 `Downloading https://` lines become 0, and no
  macOS log prints "Downloading native dependencies". With `--offline` on every Gradle command, and the dependency hosts
  resolved to nowhere, every job still succeeds.
- Every gate line and test count equal to the cold run's, apart from durations and the fetched commit's temp paths: brouter
  jvm 262, jvm-production 3, ios-smoke 61 and 7 with all 25 classes, ios-memory 3, 1, 1 with both gate lines; shared's
  junit-ran, shared-tests, compare and controls lines; app's A1, A2-1 and A2-2 lines. Every Gradle task header line equal
  cold and warm, except perhaps the toolchain's own `downloadKotlinNativeDistribution`.
- The warm jobs are faster by the download time (seconds on Linux; on macOS the 151 MB LLVM, its unpacking and the 290 MB
  bundle's unpacking, about 30 s in the baseline, `app-framework` lines 1152-1175), offset by the restore.

### 1.6 The evidence planned

1. On `ci-cache`: the run of the change (cold) and a full rerun of it (warm), every job of the three workflows, with the
   restore and save lines.
2. On `ci-cache-offline-check` (throwaway, never merged): a first push that only adds the branch to `app.yml`'s list, run
   cold to write that branch's entries; then a commit adding `--offline` to every Gradle command in the three workflows and a
   step that points the dependency hosts at nothing (`/etc/hosts`) and requires a request to Maven Central to fail, so the
   Gradle calls made inside `xcodebuild` and inside `tools/shared-own-sources-control.sh`, which `--offline` in a workflow
   cannot reach, are covered too. That run must be green.
3. Every gate line and count of the warm run against the cold run, as K-4 compared them; every task header line.
4. `gh api repos/slayer8366/Forager-iOS/actions/caches`.
5. What still reaches the network on a warm run.

### Disclosure (Part 1)

**Confirmed vs inferred.** Confirmed by reading: 1.1's downloads and hosts (baseline logs, line numbers given where used);
1.2's failures (job logs); `setup-gradle`'s and `actions/cache`'s inputs (their `action.yml` at the pinned SHAs); T8's text.
Inferred: that the non-`--info` jobs resolve from the same hosts (from `settings.gradle.kts`); that every macOS job needs the
same Kotlin/Native dependencies (the same two archives in all five baseline logs); the sizes in 1.3.

**Could not determine.** Whether Kotlin's plugin needs the prebuilt tarball in `modules-2` once `~/.konan` holds it unpacked
(not tried; both are kept). Whether `~/.konan/*/klib/cache` is where Kotlin 2.4.21 writes its compiled stdlib caches on
these runners (Part 2 reads it from the cache listing).

**Premises that were wrong.** RECORD -263 and the dispatch name T8 as one of A2's technical decisions; it is A1's (1.4).
The planner counts seven download failures across both repositories; this repository alone had fifteen failed job attempts
in that window (1.2), counted by job.

**Decided beyond scope.** D1: `actions/cache` instead of `setup-gradle` (1.3). D2: every branch writes its own entries,
since `main` runs none of these workflows; how `app-*` branches could read `app`'s entries is left to the owner (1.3).
D3: `ci-cache` is added to `app.yml`'s push branch list, so the app runs on the branch.
