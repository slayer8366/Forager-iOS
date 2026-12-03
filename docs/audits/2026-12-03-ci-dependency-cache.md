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

## Part 2. The change and the evidence

### 2.1 Commits

- `6daeea6` this report's Part 1, pushed before any workflow change (docs only; no workflow ran).
- `2061f86` the change, workflow files only: `app.yml`, `brouter.yml`, `shared.yml`. In each Gradle job, after setup-java, a
  restore of `~/.gradle/caches/modules-2` and `~/.gradle/wrapper/dists` (`actions/cache@55cc834`, v6.1.0, Forager's pin); in
  each Kotlin/Native job also a step reading the Kotlin version from the catalog and a restore of `~/.konan` without
  `*/klib/cache`. Each step carries a comment citing RECORD -263. `app.yml:2-3`'s "No cache (T8)" line replaced by one citing
  RECORD -263; `ci-cache` added to `app.yml`'s branch list. No Gradle flag, property or invocation changed.
- Throwaway `ci-cache-offline-check`, never to be merged: `cd58d00` adds the branch to `app.yml`'s list, `7b048a5` a comment
  line in `brouter.yml` (so the engine runs cold there and writes that branch's entries; a new branch reads no other
  branch's cache), `6f31c70` the offline check: `--offline` on every `./gradlew` in the three workflows, and in every Gradle
  job, after the restores, a step that points repo.maven.apache.org, repo1.maven.org, plugins.gradle.org,
  plugins-artifacts.gradle.org, services.gradle.org, downloads.gradle.org, dl.google.com, maven.google.com,
  download.jetbrains.com, download-cdn.jetbrains.com and cache-redirector.jetbrains.com at 0.0.0.0 and :: in `/etc/hosts`
  and fails unless Maven Central and download.jetbrains.com then fail to answer. That covers the Gradle calls `--offline`
  in a workflow cannot reach: the one inside `xcodebuild` (`iosApp/project.yml:64`) and the one in
  `tools/shared-own-sources-control.sh:19`.

### 2.2 Runs and jobs

| | app | shared | brouter |
|---|---|---|---|
| baseline, `app` at `0c2fe0a` (cold, no cache steps) | 47023982275 | 47023982173 | 47023982171 |
| cold, `ci-cache` at `2061f86`, attempt 1 | 47055359767 | 47055359835 | 47055359725 |
| warm, the same runs, attempt 2 (full rerun) | 47055359767 | 47055359835 | 47055359725 |
| cold, `ci-cache-offline-check` (writes that branch's entries) | 47055472108 | 47055472152, 47055541693 | 47055541602 |
| offline, `ci-cache-offline-check` at `6f31c70` | 47065366785 | 47065366567 | 47065366676 |

Every job success in every run, first attempt; no rerun was needed (no 429, no "not acquired").

Job ids, cold (attempt 1) / warm (attempt 2) / offline: app-klibs 144077220496 / 144084776678 / 144110871556; app-framework
144077220606 / 144084777144 / 144110871621; app-bundle 144077220219 / 144084776895 / 144110871745; png-region 144077220524 /
144084777051 / 144110871262; shared-linux 144077220182 / 144084781534 / 144110871460; shared-ios 144077220714 /
144084781815 / 144110871209; jvm 144077220665 / 144105719445 / 144110871992; jvm-production 144077220702 / 144105719421 /
144110871700; ios-smoke 144077220583 / 144105719436 / 144110872074; ios-memory 144077220257 / 144105719079 / 144110872085.

**Restore lines.** Cold: "Cache not found for input keys: deps-v1-<os>-<arch>-<workflow>-<job>-<hash>, ...-" in every
Gradle job and "Cache not found for input keys: konan-v1-<os>-<arch>-2.4.21" in every Kotlin/Native job; then "Cache saved
with key" for each job's entry and for one Linux and one macOS `konan` entry, the other jobs "Failed to save: Unable to reserve
cache with key konan-v1-..., another job may be creating this cache" (a warning; the job green). Warm: "Cache hit for:" and
"Cache restored from key:" on the exact key for every entry in every job, and "Cache hit occurred on the primary key ...,
not saving cache." As predicted (1.5).

### 2.3 Cold against warm, and the offline proofs

Compared from the job logs (timestamps removed; durations, temp paths and 40-hex commit ids normalised, the last because
`tools/fetch-shared-controls.sh` makes fresh throwaway commits for its controls in every run). "Gate lines" are every line
starting `OK`, `FAIL`, `TOTAL`, `REFUSED`, `FAILED`, `lines matching`, `nm lines`, `ladder: ` and `BUILD`; task lines are every
`> Task` header, as a sorted list; test cases are every `<testcase name=... classname=...>` in the printed JUnit XML.

| Job | Gate lines cold = warm | Task headers cold = warm | Test cases cold = warm = offline | Gradle `Downloading https://` cold / warm / offline | Kotlin/Native downloads cold / warm / offline |
|---|---|---|---|---|---|
| png-region | equal (none) | equal (none) | - | 0 / 0 / 0 | - |
| app-klibs | equal, 3 | equal, 37 | - | 1 / 0 / 0 (the wrapper) | 0 / 0 / 0 |
| app-framework (`--info`) | equal, 5 | equal, 30 | - | 491 / 0 / 0 | 3 / 0 / 0 |
| app-bundle | equal, 13 | equal, 54 | - | 1 / 0 / 0 | 3 / 0 / 0 |
| shared-linux | equal, 131 | equal, 24 | 31 | 1 / 0 / 0 | 0 / 0 / 0 |
| shared-ios | equal, 45 | 44 / 43 (below) | 62 | 1 / 0 / 0 | 3 / 0 / 0 |
| jvm | equal, 3 | equal, 26 | 262 | 1 / 0 / 0 | 0 / 0 / 0 |
| jvm-production | equal, 3 | equal, 21 | 3 | 1 / 0 / 0 | - |
| ios-smoke | equal, 8 | equal, 64 | 68 | 1 / 0 / 0 | 3 / 0 / 0 |
| ios-memory | equal, 99 | equal, 91 | 5 | 1 / 0 / 0 | 3 / 0 / 0 |

The counts, equal in the baseline, cold, warm and offline runs: jvm `TOTAL: tests 262, failures 0, errors 0, skipped 0 in 116
files`; jvm-production `TOTAL: tests 3 ... in 2 files`, `OK: all 2 classes ran`; ios-smoke `TOTAL: tests 61 ... in 30 files`,
`OK on the iOS simulator: all 25 classes ran (...)`, `TOTAL: tests 7 ... in 2 files`, `OK: all 2 classes ran`; ios-memory 3, 1, 1
with `OK on the iOS simulator: all 3 classes ran (.../ios-memory-groups)` and `all 1 classes ran (.../ios-r-fallback)` and every
`ladder:` line; shared's junit-ran, shared-tests, compare and control lines; app's A1, A2-1 (`_mln_c_version`, its count
included) and A2-2 lines. All iOS results simulator-checked.

The baseline (`0c2fe0a`) against the cold run on `ci-cache`: every gate line, task header and download count equal in all ten
jobs, so the cache steps change nothing on a miss.

**The one task-header difference, and why it is not an outcome.** shared-ios cold prints `> Task
:shared:downloadKotlinNativeDistribution` twice, warm once. Gradle reprints a task's header when its output resumes after
another task's; on the cold run the second header heads the LLVM download lines ("Downloading native dependencies ..."),
which the warm run does not print. The set of distinct headers, and every outcome, is the same. The offline run of
jvm-production shows the same effect for `:brouter:msunReference` (one header fewer, both runs executing it).

**No compile or test task FROM-CACHE or UP-TO-DATE that was not so cold.** 0 `FROM-CACHE` headers in every warm and offline
log; the `UP-TO-DATE` headers (in ios-smoke and ios-memory, from their later Gradle calls in the same job) are the cold run's,
line for line. The link gate, both compile gates and every junit-ran gate passed in all three runs.

**Offline.** Run 47065366785/47065366567/47065366676, every job green with `--offline` on every `./gradlew` and the dependency
hosts resolved to nowhere; each job's check printed `OK: Maven Central and download.jetbrains.com do not answer` before any
Gradle call. Linux: app-klibs, shared-linux, jvm, jvm-production. macOS: app-framework, shared-ios, ios-smoke, ios-memory, and
app-bundle, whose only Gradle call is the one inside `xcodebuild` (its gate `> Task :app:linkDebugFrameworkIosSimulatorArm64`
in the xcodebuild log passed). shared-linux's S3 control (Gradle inside `tools/`) passed. Gate lines equal to the cold run's
apart from that added OK line and, in shared-linux, the SF3 controls' quoted line numbers of `brouter.yml`, one higher because
of the throwaway's comment line (`7b048a5`).

**Duration, cold / warm** (seconds, job start to end): app-klibs 85 / 56; app-framework 475 / 460; app-bundle 928 / 852;
shared-linux 161 / 112; shared-ios 200 / 199; jvm 2440 / 2090; jvm-production 1800 / 1815; ios-smoke 1289 / 1386; ios-memory
3602 / 4074. The download time saved is small against the engine's tests, and runner-to-runner variance is larger than it
on the long macOS jobs. The point of the cache is the 429s, not speed.

### 2.4 The caches' sizes (`gh api repos/slayer8366/Forager-iOS/actions/caches`, after the runs)

Per branch, eleven entries; `ci-cache`'s total 5,259,756,162 bytes:

| Key (prefix) | Bytes |
|---|---|
| deps-v1-Linux-X64-app-app-klibs | 661,341,524 |
| deps-v1-Linux-X64-brouter-jvm | 457,955,951 |
| deps-v1-Linux-X64-brouter-jvm-production | 237,753,354 |
| deps-v1-Linux-X64-shared-shared-linux | 456,286,171 |
| deps-v1-macOS-ARM64-app-app-bundle | 629,820,490 |
| deps-v1-macOS-ARM64-app-app-framework | 629,776,399 |
| deps-v1-macOS-ARM64-brouter-ios-memory | 526,971,516 |
| deps-v1-macOS-ARM64-brouter-ios-smoke | 526,968,102 |
| deps-v1-macOS-ARM64-shared-shared-ios | 525,606,278 |
| konan-v1-Linux-X64-2.4.21 | 203,562,797 |
| konan-v1-macOS-ARM64-2.4.21 | 403,713,580 |

`actions/cache/usage` with both branches: 22 entries, 10,519,264,426 bytes, past the 10 GB limit, so GitHub will begin
evicting the least recently used entries. The throwaway branch's eleven entries are now dead weight; deleting them
(`DELETE .../actions/caches?key=...&ref=refs/heads/ci-cache-offline-check`) is the planner's call, not done here. Per active
branch about 5.3 GB, so one branch at a time stays fully warm, as estimated in 1.3.

### 2.5 What still reaches the network on a warm run

Read from the warm logs' URLs: github.com for the checkout, Temurin (setup-java, adoptium/temurin21-binaries; 9 jobs), the
pinned `shared/` (slayer8366/Forager, git), the oracle (abrensch/brouter releases), this repository's tile releases and
XcodeGen; raw.githubusercontent.com (slayer8366/Forager, the Android test names, shared-linux); GitHub's cache service
itself. None of these is Maven Central, the plugin portal, Google's Maven, services.gradle.org or download.jetbrains.com:
the offline run blocked all of those and stayed green. Not cached on purpose: the pinned fetches, whose cold fetch and
checks are gates (1.4). Temurin could be cached by setup-java's own tool cache but is not in scope (it is a GitHub download,
not one that failed).

### Disclosure (Part 2)

**Confirmed vs inferred.** Confirmed from the run logs: every line of 2.2 and 2.3; from the API: 2.4. Inferred: that the
reprinted headers (2.3) are Gradle's console interleaving, from where the second header sits in each log; that the warm
runs' duration differences on macOS are runner variance.

**Could not determine.** Whether `~/.konan/*/klib/cache` existed to be excluded (the cache's archive is not listable through
the API; the logs name no such folder). Whether Kotlin's plugin needs the prebuilt tarball in `modules-2` once `~/.konan`
holds it unpacked (not tried; both kept, about 290 MB per macOS Gradle entry). The 429 rate itself: no cold run here hit one,
so "the cache ends them" is shown for warm runs (no request reaches those hosts), not by a before-and-after failure count.

**Premises that were wrong.** As Part 1: T8 is A1's, not A2's; fifteen failed job attempts here, not seven across both
repositories. No other.

**Decided beyond scope.** As Part 1 (D1 to D3), and: D4, the offline check also blackholes the dependency hosts, beyond the
dispatch's `--offline`, so the Gradle calls inside `xcodebuild` and `tools/` are proven too. D5, the throwaway branch carries
a comment line in `brouter.yml` so the engine ran cold there first. D6, the throwaway branch's caches are left in place
(2.4), pushing the repository past 10 GB; they are for the planner to delete or let expire.

**For the planner.** (a) The first run on each new branch is still cold (1.3); making `app` the default branch, or a warming
workflow on `main`, would close that, on the owner's word. (b) Delete `ci-cache-offline-check`'s cache entries (and the
branch) so `ci-cache`'s are not evicted. (c) The merge of `ci-cache` into `app` is on the owner's word; it touches `app.yml`'s
branch list, as `app-k4-xcode` does, so the two may conflict on that line.
