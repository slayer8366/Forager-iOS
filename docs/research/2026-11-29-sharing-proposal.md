# The sharing proposal: where the shared domain lives, how Android builds it, who moves it, what moves first

Session 90, read-only researcher, 2026-11-29. Dispatch: `docs/dispatches/2026-11-29-sharing-proposal-prebuild.md`
(this branch, `ccr-8ee6e614-32enzt`, at `7150d9a`), under RECORD -218. Plan item B1 of
`docs/plans/2026-11-12-app-port-plan.md`. Nothing in slayer8366/Forager was changed, nothing was merged, and no code
was added to either repository. Trials ran in scratch only, and none of their files is committed.

Marks: **[C]** confirmed in this session by a command and its output, or a file read; **[R]** read in a document
written by someone else (a report, a web page), not re-run here; **[I]** inferred; **[?]** not determined. Every iOS
result is **simulator-checked** at best; nothing in this session ran on iOS at all.

## The owner's words, verbatim

- On where shared code lives and when Android moves onto it (RECORD -153, `RECORD.md:5850`-`:5855`): "Share the domain
  now (Recommended)". The option read: "The domain becomes one shared module that both apps build from, moved piece by
  piece. One copy of the safety logic from the start and no drift. Cost: it changes the shipping Android app and its
  tests as each piece moves (75 files use Java's date and time classes, for example), and it needs your word that
  shared code may be written into the Forager repository, which today's rule forbids." Rejected: "Copy now, converge
  later"; "Decide after first build".
- On the Kotlin move (RECORD -214, `RECORD.md:8157`-`:8178`): "2.4.21"; "Both on branches, one merge word"; "Forager's
  own planner and coder".
- On this proposal (RECORD -218): "Yes, prepare the sharing proposal now".

*My reading, labelled as mine:* "Share the domain now" is not reopened here. Every option below is a way of doing it.
This repository's `CLAUDE.md` still says nothing for the iOS app is written to slayer8366/Forager; the proposal lays
out what the owner would be allowing and assumes none of it.

## 0. Bases, checked first

- Forager `pre-main`: `git -C /home/user/Forager ls-remote origin pre-main` printed `f29db48a2…` **[C]**. The export
  `/home/user/forager-export-f29db48` is still `pre-main`'s head, so there is no gap.
- Forager-iOS, from `git fetch` in this clone **[C]**: `app-kotlin` `e427d84`, `app` `820224b`, `brouter-port`
  `382204f`, `main` `d127d66`, this branch `7150d9a`. These match RECORD -218's state line.
- Forager's `CLAUDE.md` in the export was read first. It is not byte-identical to the copy at `/home/user/Forager`
  (`diff -q` says they differ; that checkout is at `137b1427c`, a later commit) **[C]**. The export is the one the
  dispatch fixes, so the export's copy governs this document.
- Read in Forager, and nothing else in its `docs/`, `prompts/` or top-level documents: `settings.gradle.kts`,
  `build.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml`, `gradle/wrapper/gradle-wrapper.properties`,
  `gradle/older-sdk-tests.gradle.kts` (its header), `app/build.gradle.kts`, `third_party/brouter/build.gradle.kts`,
  `.github/workflows/ci.yml`, and `docs/process/planner-profile.md` lines 72 to 112 ("Branches and the road to main"
  and the "Reviews and merges" section after it). The source files named in part 4 were read in `app/src`.

## 1. Which repository holds the shared module

### What Forager's build is today [C]

- One Android module, `:app`, plus `:brouter`, a plain Java library vendored from source
  (`settings.gradle.kts:16`-`:22`; `third_party/brouter/build.gradle.kts`, `java-library` with `options.release = 11`).
  `:app` takes it as `implementation(project(":brouter"))` (`app/build.gradle.kts:543`). So Forager already builds its
  APK from a non-Android library module in its own tree, and already carries third-party source with a check
  (`third_party/brouter/README.md`, cited in the Phase 1 report; not re-read here).
- The domain is a package inside `:app`, `app/src/main/java/com/zynergylabs/forager/app/domain/`: 288 files with no
  Android import (port map `domain.md` part 2, re-counted there by `find`).
- Kotlin 2.3.10, AGP 9.3.1, KSP 2.3.10 (`gradle/libs.versions.toml:2`, `:7`, `:48`); Gradle 9.7.0
  (`gradle/wrapper/gradle-wrapper.properties:3`); `android.builtInKotlin=false` and `android.newDsl=false`
  (`gradle.properties:9`, `:13`); JVM target 17 (`app/build.gradle.kts:316`-`:317`, `:529`).
- Repositories are fixed in settings with `RepositoriesMode.FAIL_ON_PROJECT_REPOS`, Google and Maven Central only
  (`settings.gradle.kts:8`-`:14`).
- CI's build job runs `./gradlew assembleDebug`, then `./gradlew testDebugUnitTest testDebugUnitTestOlderSdks`
  (`.github/workflows/ci.yml:147`, `:221`), and its summary reads JUnit XML from exactly two folders,
  `app/build/test-results/testDebugUnitTest` and `.../testDebugUnitTestOlderSdks` (`ci.yml:276`-`:286`). The app's
  `versionCode` is the commit count and a dirty tree marks the build `.dirty` (`ci.yml:48`-`:54`, `:97`-`:106`).

### What the engine's build here is [C, `git show origin/app-kotlin:…`]

- `:brouter` is one Kotlin Multiplatform library with `jvm` (JVM target 17), `iosArm64` and `iosSimulatorArm64`, and
  no Android target (`brouter/build.gradle.kts:110`-`:117`). `:app` is the Compose Multiplatform iOS app
  (`settings.gradle.kts`, `include(":brouter")`, `include(":app")`).
- Kotlin 2.4.21 on `app-kotlin` (`gradle/libs.versions.toml`, the `kotlin` line), 2.3.10 on `app`; Gradle 9.0.0
  (`gradle/wrapper/gradle-wrapper.properties`). Repositories: the plugin portal and Maven Central, with Google's
  Maven filtered to `androidx` groups.
- CI: `brouter.yml` (Linux JVM tests and iOS klibs; two macOS jobs on the simulator) and `app.yml` (klibs, framework,
  bundle on the simulator).

### The options

Three places, each with the ways the other app's build can reach it. Common to all: the module is a Kotlin
Multiplatform library with `commonMain`, a `jvm` target that Android consumes (part 2), and the two iOS targets.

**A. In Forager.** A new module in Forager's tree, say `:shared` (name open), included in Forager's
`settings.gradle.kts` beside `:app` and `:brouter`.
- *Android reaches it:* `implementation(project(":shared"))`, as `:brouter` is reached today. No second checkout, no
  token.
- *iOS reaches it:* one of (A1) a git submodule of Forager in this repository, pinned to a Forager commit, built as an
  included build or as a source set; (A2) a CI step that checks out Forager at a pinned commit; (A3) a published
  artifact from Forager (iOS klibs and the metadata); (A4) a source copy here with a byte-identity check, as Forager's
  `third_party/brouter/README.md` does for BRouter. A1 and A2 need Forager readable from this repository's CI; it is
  private or public, not checked **[?]**.
- *What an Android contributor does differently:* the domain files that have moved are edited in `shared/src/commonMain`
  instead of `app/src/main/java/.../domain`. The package can stay `com.zynergylabs.forager.app.domain`, so no caller in
  `:app` changes an import (shown in scratch, part 2's trials) **[C]**. Code in `commonMain` cannot use `java.*`, so
  a contributor cannot reach for `java.time` or `String.format` there; the compiler refuses it **[I, from the
  multiplatform rule; not provoked here]**. Every moved file's `internal` declarations become invisible to `:app`
  (Kotlin's `internal` is per module), which part 4 counts.
- *Where the module's tests run:* JVM tests in Forager's CI on Linux. iOS tests cannot run there: linking an iOS test
  binary needs macOS and Xcode (`linkDebugTestIosSimulatorArm64` printed `SKIPPED` on this Linux container, trial T1)
  **[C]**. So iOS tests of the shared code run in this repository's macOS jobs, against Forager's code.
- *What CI must do:* Forager's `ci.yml` must name the new module's test task and read its XML, or moved tests silently
  leave the count (part 4, finding F3) **[C]**. Running `check` would also compile the iOS test klibs on Linux, which
  downloads Kotlin/Native's toolchain (about 220 MB: `kotlin-native-prebuilt-2.4.21-linux-x86_64.tar.gz`,
  219,973,234 bytes, `kotlin-2-4-move.md` section 1 on `app-kotlin`) **[R]**; a JVM-only task list does not (trial T1:
  the Kotlin/Native data folder stayed empty) **[C]**. This repository's CI must check out Forager, or update the
  copy, at a pinned commit.
- *Forager's promotion rule:* "Main changes only by a promotion from pre-main" (Forager `CLAUDE.md`, Known pitfalls;
  `docs/process/planner-profile.md:76`-`:81`). The shared code is Forager code, so it lands on `pre-main` and reaches
  `main` by promotion, with CI, the UX auditor and the owner's approval. The rule is untouched. The open question is
  which Forager commit iOS builds from: `main` (only promoted code; iOS waits for each promotion) or `pre-main`
  (current, but not yet approved for public use). That is a choice for the owner (part 8).
- *Who writes it:* Forager's own chain (part 3). This repository's rule that nothing for iOS is written to
  slayer8366/Forager would have to change, which is exactly the word -153's option says it "needs".

**B. In Forager-iOS.** The shared module lives here beside `:brouter`, say `:domain`.
- *Android reaches it:* (B1) a Gradle composite build, `includeBuild` of a Forager-iOS checkout pinned by a git
  submodule or a CI step; (B2) a published artifact, read from Maven Central (an account and signing keys), GitHub
  Packages (a read token in Forager's CI), or a Maven layout committed here and read at a commit-pinned URL; (B3) a
  source copy in Forager with a byte-identity check. These are the routes the Phase 1 report laid out for the BRouter
  port (`docs/audits/2026-10-28-brouter-port-verify.md`, "Amendment 1: how Forager's Android app takes the port in",
  on `brouter-port`) **[R]**.
- *What an Android contributor does differently:* a change to a moved domain file is made in Forager-iOS, merged
  there, and then reaches Android by moving the pin (B1, B2) or re-copying (B3) in a second change in Forager. Every
  fix to shared logic is two pull requests in two repositories. A contributor to Android needs write access here.
- *Where the module's tests run:* all of them here, JVM and iOS. Forager's CI sees only the tests left in `:app`.
- *What CI must do:* Forager's CI must fetch the pinned Forager-iOS commit (B1), resolve the artifact (B2), or run the
  copy check (B3). A submodule or a checkout inside Forager's workspace has to stay clean, because a dirty tree marks
  the APK's version `.dirty` (`ci.yml:48`-`:54`) **[I]**. Under B1, Forager's build would configure this repository's
  build, iOS targets and fetch tasks included, with Forager's Gradle (9.7.0) running it **[I: composite builds run
  under the including build's Gradle; the trial ran both under 9.7.0, not this repository's 9.0.0]**.
- *Forager's promotion rule:* the rule holds for the pin change, which lands on `pre-main` and is promoted. But the
  code behind the pin is written, reviewed and merged under this repository's rules, not Forager's. Forager's reviewer
  and UX auditor would see a one-line pin diff, not the domain change it carries, unless their review is extended to
  read the diff here **[I]**. The rule "Every Play build comes from main" stays true in letter; what main contains
  would then be partly decided elsewhere.
- *Who writes it:* this repository's chain for the module; Forager's chain for each pin move (part 3). The
  "no writing to Forager" rule still has to change for the pin moves and the deletion of the moved files from `:app`.

**C. In a third repository,** for example a new `forager-domain` (name open).
- *Both apps reach it* by the same means B gives Android: submodule plus composite, a published artifact, or a copy.
- *What an Android contributor does differently:* as B, in a third place, with its own CI and permissions.
- *Where the tests run:* JVM tests in its own CI on Linux; iOS tests need a macOS job there too, or in this
  repository against a pinned commit.
- *What CI must do:* a new workflow set in the new repository; both apps' CI fetch a pinned commit or artifact.
- *Forager's promotion rule:* as B. The third repository needs its own rules, record and review chain, none of which
  exists; the owner would be creating them.
- *Who writes it:* not settled by any rule today (part 3).

**The source copy, whichever side holds it (A4, B3), against the ruling.** The option the owner chose says "one
shared module that both apps build from" and "One copy of the safety logic from the start and no drift". A copy with a
byte-identity check stops drift at the check, but there are two copies on disk and one app does not build from the
module. *My reading:* it may not be what the ruling describes, so it is listed for completeness and not recommended;
whether it counts as "one copy" is the owner's to say, not mine.

| | A. In Forager | B. In Forager-iOS | C. Third repository |
|---|---|---|---|
| Android build reaches it by | a project dependency, as `:brouter` today | composite (submodule or CI checkout), artifact, or copy | as B |
| iOS build reaches it by | submodule or CI checkout, artifact, or copy | a project dependency | as B |
| Android fix to shared logic | one PR in Forager | a PR here, then a pin PR in Forager | a PR there, then a pin PR in each app |
| JVM tests run in | Forager CI (after a CI change) | here | there |
| iOS tests run in | here, against Forager's code | here | there or here |
| Kotlin that compiles it for Android | Forager's, whatever the module declares (trial C3) | its own (trial C1), unless copied | its own |
| Forager's main rule | untouched; covers the code | covers the pin, not the code's review | as B |
| New accounts, tokens, repositories | none for Android; iOS needs read access to Forager | none for a submodule if Forager can read this repository; a token or account for an artifact | a new repository, and as B |
| "Nothing for iOS is written to Forager" | must change | must change, for the pins and deletions | must change, for the pins and deletions |

## 2. How the Android build uses it

### The question, and the answer

The plan lists as not known "Whether the Android app can build against the port as it is built today, which has no
Android target" (`docs/plans/2026-11-12-app-port-plan.md`, section 4). **It was already answered for a published
artifact on 2026-10-29, by a trial with a real Android build, and today's trials add the project and composite
routes by simulation.** Neither ran Forager's own tree.

**Evidence 1, the Phase 1 Android consumer [R: run by the Phase 1 researcher, session "Hazel", part 3; its files read
here at `docs/audits/2026-10-28-brouter-port-verify/05-layout/` on `brouter-port`].**
- An Android app at Forager's settings (AGP 9.3.1, `kotlin-android` 2.3.10, `builtInKotlin=false`, `newDsl=false`,
  JVM target 17, minSdk 26; compileSdk 35, not Forager's 37, because 35 was the only platform that container had),
  `clean :app:assembleDebug`, against a small KMP library published to a file repository from three producers:
  Kotlin 2.3.10 with the iOS targets, 2.4.21, and 2.4.21 pinned to language and API 2.3 with `coreLibrariesVersion`
  2.3.10 (`kotlin-probe/run-android.sh`, `kotlin-probe/android/`).
- Its summary, `kotlin-probe/logs/android-summary.txt`, verbatim in part: "android against k2310ios: exit 0;
  compileDebugKotlin ran: 1; dex ran: 3; apk: 1; e-lines: 0", and the same for the other two; "android against
  k2421 … resolved: kotlin-stdlib:2.3.10 -> 2.4.21".
- The report's reading: "The dependency tree resolves `portprobe` to `portprobe-jvm`, so an Android build takes the
  KMP `jvm` variant" (`2026-10-28-brouter-port-verify.md:582`).

**Evidence 2, why it resolves [R: Kotlin's source].** Kotlin's attribute rule lets an Android consumer take a `jvm`
variant. `KotlinPlatformType.CompatibilityRule`, lines 80-81 at tag `v2.4.21`:
"`if (producerValue == jvm && consumerValue == androidJvm) compatible()`". Read 2026-11-29 at
<https://raw.githubusercontent.com/JetBrains/kotlin/v2.4.21/libraries/tools/kotlin-gradle-plugin-api/src/common/kotlin/org/jetbrains/kotlin/gradle/plugin/KotlinPlatformType.kt>.
The same line is at tag `v2.3.10` (`grep -n` printed line 80) **[C: fetched and grepped here]**.

**Evidence 3, today's trials T1 [C, in scratch `s90/t1/`; Gradle 9.7.0, Forager's; OpenJDK 21.0.12.1, this
container's, not CI's Temurin].**
- *The producer:* a KMP module with `jvm` (JVM target 17), `iosArm64` and `iosSimulatorArm64`, holding two of
  Forager's domain files copied unchanged from the export, `SoilMoistureScale.kt` and `NavigationWords.kt`, in their
  own package `com.zynergylabs.forager.app.domain`; their two Forager test files unchanged in `jvmTest` (JUnit 4); and
  a `kotlin.test` copy of each in `commonTest`.
- *The consumer:* a Kotlin/JVM application standing in for Forager's `:app`, with Forager's two test files unchanged
  in its own `test` source set, calling the shared code from `main`. Plus a resolvable configuration that asks, by
  attributes, for what an Android runtime classpath asks for (`org.jetbrains.kotlin.platform.type=androidJvm`,
  `org.gradle.jvm.environment=android`, Java runtime usage, library category). **That configuration is a simulation of
  AGP's request, not AGP:** there is no Android SDK here (part 7).
- *Four runs, each after `clean`, each with an empty Kotlin/Native data folder; predictions written first
  (`s90/logs/c-predictions.txt`).* Results, from `s90/logs/c-summary.txt`:

| Run | Layout | Consumer Kotlin | Shared Kotlin declared | Result | Consumer tests | Runtime stdlib | "androidJvm" request selected |
|---|---|---|---|---|---|---|---|
| C1 | composite (`includeBuild`) | 2.3.10 | 2.4.21 | exit 0, 43 s, 0 `e:` lines | 11 of 11 | 2.3.10 -> 2.4.21 | `jvmRuntimeElements` |
| C2 | composite | 2.4.21 | 2.4.21 | exit 0, 20 s | 11 of 11 | 2.4.21 | `jvmRuntimeElements` |
| C3 | one build (subproject) | 2.3.10 | 2.4.21 | exit 0, 19 s | 11 of 11 | 2.3.10 | `jvmRuntimeElements` |
| C4 | one build | 2.4.21 | 2.4.21 | exit 0, 17 s | 11 of 11 | 2.4.21 | `jvmRuntimeElements` |

- In every run the dependency tree printed `com.zynergylabs.forager:shared:0 -> project ':shared'` or
  `project ':shared'`, the program printed `turnText(350)=10°`, `words(109)=right 109°` and `soil(0.22)=MOIST`, no
  Kotlin/Native task ran, and the Kotlin/Native data folder stayed empty (0 entries).
- **C3's prediction failed, and what it showed instead.** I predicted one build could not hold two Kotlin plugin
  versions and would fail. It built, silently: the shared module's class `SoilMoistureScale` carries `@Metadata`
  `mv=[2,3,0]` (`javap -v` on `shared-jvm-0.jar` after a repeat run, C3b), and its stdlib is 2.3.10. **In one Gradle
  build the shared module is compiled by the Kotlin plugin the build already loaded, whatever version the module asks
  for, with no warning** **[C]**. The check was not wrong; my model of Gradle was.
- **Which tests a task name reaches [C].** In the one-build layout, `gradle test --dry-run` lists only `:app:test`;
  `gradle check --dry-run` lists `:shared:jvmTest`, `:shared:allTests`, and `:shared:compileTestKotlinIosSimulatorArm64`
  with `:shared:linkDebugTestIosSimulatorArm64`. So Forager's CI command, `testDebugUnitTest testDebugUnitTestOlderSdks`,
  would not run a shared module's tests at all **[I: from the same Gradle rule, a task name runs in each project that
  has a task of that name; the KMP module has `jvmTest`, not `testDebugUnitTest`]**.
- *Separately, the producer alone (`s90/logs/t1-shared.log`):* `jvmTest` ran 22 tests, 0 failures (3 and 8 in the
  JUnit 4 copies, 3 and 8 in the `kotlin.test` copies). The iOS test klibs then failed to compile, which is finding F1
  in part 4.

### Does the Android app need an Android target in the shared module?

**No, by the evidence above: an Android app takes the `jvm` variant [C for a published artifact on 2026-10-29 by
another session; C by simulation for project and composite dependencies today; not shown on Forager's own tree].**

What adding one would cost, if it were ever wanted (for Android-only `actual`s, or Android resources):
- The Android Gradle plugin in the shared module's build. Google's page: "The com.android.kotlin.multiplatform.library
  Gradle plugin is the officially supported tool for adding an Android target to a Kotlin Multiplatform (KMP) library
  module", with prerequisites "Android Gradle Plugin (AGP) : 8.10.0 Kotlin Gradle Plugin (KGP) : 2.0.0". Read
  2026-11-29 at <https://developer.android.com/kotlin/multiplatform/plugin>.
- Its `android {}` block sets `compileSdk` and `minSdk` (same page), so building it needs an Android SDK: in Forager's
  CI that already exists (`scripts/setup-android-sdk.sh`, `ci.yml:130`-`:137`); in this repository's CI it would be
  new, on every job that configures the module **[I]**.
- Under option A it would be a third Android module in Forager, with AGP's own configuration of it **[I]**.
- Nothing found needs it. The domain has no Android import (port map, `domain.md` part 2) **[R]**.

**What does follow from the `jvm` route [I unless marked]:**
- Android's D8 dexes the `jvm` classes, compiled at JVM target 17, as it dexes `:brouter` today; the Phase 1 trial
  dexed at minSdk 26 **[R]**.
- The JVM target of the shared module must stay at 17 or below, to match Forager's `jvmTarget` 17
  (`app/build.gradle.kts:529`).
- The shared code runs on Android's runtime, not HotSpot. The JVM tests in either repository run on HotSpot. Phase 1
  found that Android's `Math.cos` and `Math.atan2` are native methods on the platform's C library
  (`2026-10-28-brouter-port-verify.md`, part 7) **[R]**. A shared file with trigonometry is tested on a different
  runtime from the one that ships it, exactly as it is today in `:app`; moving it changes nothing there.

### The Kotlin versions on each side

Today: Forager 2.3.10 (`gradle/libs.versions.toml:7`); this repository 2.3.10 on `app` and 2.4.21 on `app-kotlin`,
unmerged; the owner's ruling "Both on branches, one merge word" (RECORD -214). Forager's half has not landed:
`pre-main` is at `f29db48`, the 2.3 pin **[C]**.

| Layout | Which compiler compiles the shared code for Android | What must hold |
|---|---|---|
| One build (option A, or B and C if Android builds the source) | Forager's, whatever the module declares (C3) **[C]** | The source compiles under Forager's version. Until the move lands, that is 2.3.10. |
| iOS building option A's source (submodule or checkout) | this repository's, 2.4.21 after the merge word | The same source compiles under both. Code written to 2.3.10's language level does **[I: Phase 1 showed the reverse direction, source compiled by a consumer, `consumer-c2310-vendored.log`; 2.4 reading 2.3 source is the ordinary upgrade path, not tried here]**. |
| Composite or artifact (options B and C) | the shared module's own (C1: 2.4.21 compiled it while the consumer was 2.3.10) **[C]** | Forager's compiler reads metadata one minor version newer and refuses two (Phase 1: 2.2.21 refused 2.4.0 with "The binary version of its metadata is 2.4.0, expected version is 2.2") **[R]**. So a 2.4 module works for Forager's 2.3.10, and a 2.5 module would not. |
| Composite or artifact, unpinned | as above | **Android's runtime stdlib moves to the module's** (C1: 2.3.10 -> 2.4.21) **[C]**. Forager would ship a newer stdlib than its compiler by nobody's choice. Phase 1 showed `languageVersion`/`apiVersion` 2.3 with `coreLibrariesVersion` 2.3.10 prevents it **[R]**. |

**My reading:** the cleanest state is both repositories on the ruled 2.4.21, which is where the owner's one merge word
puts them. Until then, any layout works at 2.3.10's language level, but options B and C with an unpinned 2.4.21 module
move Forager's shipped stdlib, which is a change to the Android app no one ruled. **Forager's Kotlin move has a
dependency of its own:** Forager pins KSP equal to Kotlin, with the comment "KSP2's versioning tracks Kotlin directly"
(`gradle/libs.versions.toml:46`-`:48`), and Maven Central's KSP metadata lists `<latest>2.3.14` and no 2.4 release
(the mirror's `com/google/devtools/ksp/symbol-processing-gradle-plugin/maven-metadata.xml`, `lastUpdated`
`20261113183911`, read 2026-11-29) **[C]**. Whether KSP 2.3.14 runs under Kotlin 2.4.21 for Room is Forager's Kotlin
move's question, not this one; the request to Forager's planner already names it
(`docs/requests/2026-11-19-forager-kotlin-move-request.md`).

**Gradle.** In a composite build the included build runs under the including build's Gradle
**[I: the trials ran both builds under one Gradle 9.7.0, so this was not distinguished]**. Under B1, Forager's 9.7.0
would run this repository's build, which pins 9.0.0. JetBrains' row for Kotlin 2.4.20 to 2.4.21 gives Gradle 7.6.3 to
9.7.0 and AGP 8.5.2 to 9.3.1 (quoted in `kotlin-2-4-move-prebuild.md:44`-`:45` on `app`) **[R]**, so both Gradle
versions are inside it at 2.4.21.

## 3. Who dispatches the Android side

**Forager's chain, as its profile states it [R: `docs/process/planner-profile.md`, export].** A planner (Rowan
Waymark), the app coder (Hazel Cairnwright, Opus), an independent reviewer (Sorrel Tally, never on the coder's model)
and, for each promotion to `main`, a UX auditor on a different model (`:19`-`:31`, `:89`). "Every app PR gets an
independent review by Sorrel before any build reaches the owner … a merge on the owner's word" (`:96`); "Merges happen
only on the owner's word" (`:97`); "pre-main is the working branch. Small tasks merge into it directly" (`:85`).
Forager keeps its own record (`RECORD.md` there). Lines 19 to 31 were outside the section the dispatch names; they
were read for the role names (disclosed below).

**This repository's chain [R: `RECORD.md` here].** A planner (Cedar Datum), coders (Plumb Ledger among them), a
researcher, an independent reviewer; records and dispatches on `main`; code on its own branch, merged on the owner's
word (`CLAUDE.md` here).

**The nearest ruling.** For the Kotlin move, asked who does Forager's part, the owner chose "Forager's own planner and
coder" (RECORD -214). *My reading:* that was asked about the Kotlin move, not about moving domain files. It is the
owner's latest word on the same kind of question, so part 8 puts it first, but it is not taken as already covering
this.

What one move involves, under each answer to question 1 (a move: a domain file and its tests leave `:app`, the shared
module gains them, both builds stay green, and an iOS test runs the same code):

| Step | A. In Forager | B. In Forager-iOS | C. Third repository |
|---|---|---|---|
| Write the move of the file | Forager's coder, in Forager, on a branch | this repository's coder, here | whoever that repository's rules name |
| Delete the file from `:app`, wire the dependency, keep Android tests passing | the same Forager change | a second change, in Forager, by Forager's coder (the pin and the deletion) | as B |
| Add the iOS test of the moved code | this repository's coder, here, against a pinned Forager commit | this repository's coder, in the same change as the move | there, or here |
| Review | Sorrel, on Forager's diff, which contains the code | this repository's reviewer on the code; Sorrel on a pin diff that does not show the code, unless told to read here | split three ways |
| Merge | the owner's word, into `pre-main`; reaches Android's `main` by promotion | the owner's word here; then the owner's word in Forager for the pin | the owner's word in each |
| Recorded in | Forager's record for the move; this record for the iOS side | both | three records |
| Who sequences the two sides | the two planners, through the owner (no planner here can write to Forager, `CLAUDE.md` here) | the same | the same |

**What each costs in people, my reading:** A puts each domain change under one coder, one reviewer and one record,
the ones that already know the Android app, and puts the iOS side's work in a follow-up here. B and C put the shared
code's authoring here or there and require Forager's chain to accept changes it did not write and whose code its
reviewer does not see in its own diff. Under every option, a move touches Forager, so Forager's planner is involved
and this repository's rule against writing to Forager has to change for at least the pins and deletions.

**The handover.** No planner session here can reach slayer8366/Forager, and the Kotlin move set the pattern: a
request file in this repository (`docs/requests/2026-11-19-forager-kotlin-move-request.md`), handed to Forager's
planner by the owner. The same would work for moves **[I]**. That request has not been acted on as far as Forager's
remote shows: `pre-main` is still on the 2.3 pin (part 2) **[C]**.

## 4. Which piece moves first

### Three findings that shape any first piece

**F1. Kotlin/Native refuses most of Forager's test names [C].** Forager names tests in backticks with commas and
parentheses. Copied into `commonTest`, `compileTestKotlinIosSimulatorArm64` failed with five errors of the form
"Name contains illegal characters: ","" (`s90/logs/t1-shared.log`; `NavigationWordsTestCommon.kt:22:9` the first). The
same names compile and run on the JVM (22 tests green in the same run). A probe of 29 characters in test names on
Kotlin 2.4.21 (`s90/t2/`, `s90/logs/t2-names.log`) refused 13 on iOS: `, ( ) % & ? # * @ $ | ~ {`; and accepted the
space, `' " - ° + = ! ^ → — … “ ×`. A script over the export's test sources (`@Test` followed by a backticked name)
counted:

| Scope | Files | Backticked `@Test` names | Names with a refused character | Files holding one |
|---|---|---|---|---|
| `app/src/test/.../domain` | 191 | 1,337 | 677 | 166 |
| all of `app/src/test` | 1,024 | 6,573 | 3,574 | 831 |

(The port map counted 1,341 `@Test` methods in the domain's tests, `domain.md` part 5; the 4 not here are not
backticked or not matched by this pattern, not checked.) **So a test cannot move to `commonTest` with its name
unchanged in about half the cases, and a renamed test breaks a before-and-after test-list comparison by name.** This
decides part 6's standard: the Android tests stay as they are, by name, and the iOS test is a separate, renamed
`kotlin.test` copy.

**F2. `internal` stops a file from moving alone [C for the instance; the count is a name match].** Kotlin's
`internal` is per module. `CivilTwilight.kt:65` declares `internal fun sunAltitudeDegrees`, called from
`ComputeSundownCountdownUseCase.kt:79`, `SunCrossing.kt:154` and `SundownLine.kt:126`, all staying in `:app` if
`CivilTwilight.kt` moves alone; they would stop compiling. A script found 33 domain files declaring `internal`, 80
names, 42 of them spelled in some other main or test file. That is a name match, not a reference trace (common words
such as `anchor` and `rank` inflate it), so it says only that the problem is not rare. **The port map's classes do not
cover this:** `CivilTwilight.kt` is S0, "(imports only)" (`domain.md`, row 18), and none of its blocker families is
visibility.

**F3. Forager's CI would not see a moved test [C, from `ci.yml`].** CI runs `testDebugUnitTest
testDebugUnitTestOlderSdks` (`ci.yml:221`) and its summary reads XML only from `app/build/test-results/` for those two
tasks (`ci.yml:276`-`:286`). It hardcodes no count, and says so: "No expected count is hardcoded … so the per-suite
table above is what makes a drop visible to a human" (`ci.yml:336`-`:338`, comment). A test moved into a shared
module's `jvmTest` would stop running in Forager's CI and the run would stay green with a smaller total, unless the
same change adds the module's test task and its XML folder. This is the family Forager's `CLAUDE.md` names, "A check
that passes because it never saw the data that could fail it". **Keeping the Android tests in `:app` avoids it
entirely:** they test the shared code through the dependency (trial C1 to C4: Forager's two test files, unchanged,
11 tests green in the consumer against the shared jar).

### What a first piece must do

From the dispatch: small; plain JVM tests; depends on nothing blocked; exercises the whole path once (move, both
builds green, Android tests still passing, the same code running in an iOS test). From the findings: no `internal`
used from outside the file; nothing it names left behind in `:app`; its Android tests left in `:app` by name.

### Candidates (premises from the port map checked here; each file opened)

**Candidate 1, `domain/SoilMoistureScale.kt`** (34 lines; `enum class SoilMoistureLevel` and `object
SoilMoistureScale` with two thresholds and `levelOf`).
- Port map: S0, "(imports only)" (`domain.md`, row 149) **[R]**. Here: no import, no `internal`, no reference to any
  other domain file; it compiled alone in `commonMain` for `jvm`, `iosArm64` and `iosSimulatorArm64` (trial T1)
  **[C]**.
- Tests: `domain/SoilMoistureScaleTest.kt`, 3 tests, JUnit 4, imports only `org.junit` **[C]**. Also named by
  `ui/availability/SeasonalChartModelsTest.kt` (plain JUnit with `java.time`, no runner annotation in its imports)
  **[C]**.
- Callers in `:app`: `ui/availability/AvailabilityTripWindowsUi.kt`, `AvailabilitySeasonalUi.kt`,
  `SeasonalBarChart.kt`, `SeasonalChartModels.kt` (`grep -rlE "SoilMoistureScale|SoilMoistureLevel"`) **[C]**.
- What it exercises: the whole path, with the least that can go wrong. Not safety logic; its thresholds are marked
  in the file as "a proposal awaiting the owner" (`SoilMoistureScale.kt:12`).

**Candidate 2, `domain/NavigationWords.kt`** (106 lines; the turn bands, `turnFor`, `turnWords`, `turnDegrees`,
`turnText`, `DistanceKind`).
- Port map: S0, "(imports only)" (`domain.md`, row 107) **[R]**. Here: one import, `kotlin.math.roundToInt`; no
  `internal`; no reference to another domain file outside KDoc (`[RouteHome]`, `[relativeBearingDegrees]` are KDoc
  links and do not compile); compiled alone in all three targets (T1) **[C]**.
- Tests: `domain/NavigationWordsTest.kt`, 8 tests, JUnit 4 only **[C]**. Its names hold commas, so its iOS copy is
  renamed (F1). 24 test files name one of its declarations, 10 of them with a `@RunWith` (Robolectric UI tests); all
  stay in `:app` and keep running against the moved code **[C, by grep]**.
- Callers: 17 main files in `:app`, in `domain/nextturn/` and `ui/availability/` (the navigation card) **[C]**.
- What it exercises beyond candidate 1: a file the navigation card reads on screen, `Float` remainder and
  `roundToInt` on both runtimes, and a degree sign in strings.

**Candidate 3, not first: `domain/CivilTwilight.kt`** (124 lines, the sun's altitude for night mode and the sundown
line). Port map S0 (row 18) **[R]**. It cannot move alone, because of F2, and it carries `acos`, `asin`, `cos`, `sin`
and `tan` (`CivilTwilight.kt:3`-`:7`), whose last bits can differ between the JVM and iOS (Phase 1, H). Its test
imports `java.time.LocalDateTime` and `ZoneOffset` (`CivilTwilightTest.kt:7`-`:8`), which is fine in `:app` and not in
`commonTest`. *My reading:* it is a good second or third move, together with its three callers or with
`sunAltitudeDegrees` made public, and the first that would show whether the sundown arithmetic agrees across
platforms. Not first.

**My recommendation (mine, not a ruling): candidate 1 first, as a pipe-cleaner; candidate 2 next, in its own move.**
Candidate 1 proves the path with nothing at stake. If the owner wants the first move to carry something a user sees,
candidate 2 alone is the smallest such file found.

### What would prove the move changed nothing on Android, per candidate

The general standard is part 6. For these two specifically:
- **The test list:** the sorted `(classname, name)` list from both Forager test tasks' JUnit XML, before and after,
  diffs to 0 lines, and every count (tests, failures, errors, skipped, suites) is equal. With the tests left in `:app`
  this is a direct comparison, which F1 and F3 would otherwise break.
- **The class still ships:** `com.zynergylabs.forager.app.domain.SoilMoistureScale` and `SoilMoistureLevel` (for
  candidate 2, `NavigationWordsKt`, `Turn`, `TurnBand`, `TurnSide`, `DistanceKind`) are present in the debug APK's dex
  before and after, read from the APK, not assumed from the build **[I: the means, for example `apkanalyzer dex
  packages`, not tried here]**.
- **The outputs:** the tests already pin literal outputs (`SoilMoistureScaleTest`'s thresholds,
  `NavigationWordsTest`'s "slight left 10°" and its band edges), so equal test results are equal outputs on the tested
  cases. A planted change, one threshold in the moved file, must turn a named test red in `:app`, read from a build
  log with no compile errors, with the file then restored from a saved copy, not from git (Forager's `CLAUDE.md`,
  Testing, the revert-runner rule).
- **The stdlib:** `releaseRuntimeClasspath` resolves the same `kotlin-stdlib` version before and after (part 2's
  stdlib movement).

## 5. What stays true while a piece is in flight

**Android keeps shipping from `main` [R: Forager's rules; I: how they apply].** Under every option the move is a
change on a Forager branch, merged into `pre-main` on the owner's word and promoted to `main` by the gate
(`planner-profile.md:76`-`:81`). Until promotion, `main` and the Play builds hold the file in `:app` as today. An
urgent Android fix "starts from main" (`:88`); if it touches a file mid-move, it is made where `main` has it, in
`:app`, and carried into `pre-main`, where the move must absorb it **[I]**.

**If the two repositories disagree** (the iOS side expects a piece Forager has not moved, or the code differs):
- *A:* there is one copy, in Forager. iOS builds a pinned Forager commit, so "disagree" means iOS's pin is behind or
  ahead of what iOS's tests expect. iOS moves its pin; Android is unaffected **[I]**.
- *B and C:* Forager pins a commit or version of the module. A fix merged here is not in Android until the pin
  moves, and the pin can sit behind indefinitely: the drift the ruling's "no drift" rules out, made visible as a pin
  age **[I]**. A check could show it (for example, iOS CI failing when Forager's pin is older than this repository's
  module head), but it would be read from Forager's tree, which this side cannot reach today.
- *Kotlin:* if Forager is on 2.3.10 while the module is compiled at 2.4.21 (B or C, composite or artifact), Android's
  stdlib moves unless pinned (part 2). If Forager moves to 2.4.21 and this side does not, A's source must still
  compile under 2.3.10 here. The owner's "one merge word" keeps the two in step **[I]**.

**How a revert works.**
- *A:* one revert commit in Forager restores the file to `:app` and removes it from the module; iOS's pin stays on the
  old commit until it is moved. History is not rewritten (Forager's `CLAUDE.md`, "Push before you tidy") **[I]**.
- *B and C:* the pin in Forager is moved back (one line), which restores Android at once; the change here is reverted
  separately. If the move also deleted the file from `:app`, the pin revert alone does not bring it back, so the move
  and the deletion should land as one Forager commit that reverts as one **[I]**.
- *Any option:* because the Android tests stay in `:app` by name (part 4), a revert is checked by the same test-list
  comparison as the move.

## 6. The evidence standard for a move, proposed before any move

Modelled on the Kotlin move's baseline comparison (`docs/audits/2026-11-19-app-phase-a2/kotlin-2-4-move.md` on
`app-kotlin`, sections 2 to 4): a baseline commit B that changes nothing the build reads, a move commit M, both run in
CI, the logs compared by a script whose self-test can turn non-empty.

**On Android (Forager's CI, B and M):**
1. **Both compile with no error line:** 0 lines matching `^e: ` in the build and test logs; the compile task headers
   for `:app` and the shared module's `jvm` compile printed unsuffixed (not `UP-TO-DATE`, not `SKIPPED`).
2. **The test list:** the sorted `(classname, name)` from every JUnit XML in
   `app/build/test-results/testDebugUnitTest/` and `.../testDebugUnitTestOlderSdks/` diffs to 0 lines, with the same
   number of suites and tests, and 0 failures, errors and unallowed skips on both. The skipped set equals
   `SKIPPED_TESTS_ALLOWLIST` on both (`ci.yml`'s own check). If any test moved into the shared module, its XML folder is
   added to the comparison and to CI's summary in the same change, and the union is compared (F3).
3. **The tests ran on the moved code, not a stale copy:** the moved class is absent from `:app`'s compiled classes and
   present in the shared module's jar, read from the build directories of M.
4. **What ships:** the debug APK's dex holds the moved classes on both; `releaseRuntimeClasspath`'s resolved
   `kotlin-stdlib` is the same version on both; `verifyCreditsCoverEveryDependency` and
   `verifyNothingTestOnlyReachesTheApk` print their "Verified" lines on both.
5. **A planted change bites:** one edit to the moved file (a threshold, a band edge) turns a named test red in `:app`
   on a build log with no compile errors; the file is restored from a saved copy and the forward change confirmed
   present afterwards (Forager's `CLAUDE.md`, the revert-runner rule).
6. **The other CI jobs** (lint, release compile, the Street-map-deleted build) are green on both and their counts
   equal where they print counts.

**On iOS (this repository's CI, simulator-checked):**
7. `compileKotlinIosArm64` and `compileKotlinIosSimulatorArm64` of the shared module with no `e:` line.
8. The renamed `commonTest` copies run on the simulator, with a gate line in the style of `brouter.yml`'s
   (`OK on the iOS simulator: all N classes ran`), and the same JVM copies run in `jvmTest` with the same results.
9. A mapping file pairs each Android test name with its iOS name, so "the same tests" is checked, not asserted (F1).
10. The planted change of step 5, made in the iOS build's copy of the code (the same file under option A), turns the
    named `commonTest` red on the simulator.

**What the standard cannot see, stated with every move:** behaviour on a phone, on either platform; Android's
runtime (the JVM tests run on HotSpot); cases the tests do not cover. "Equal test results" means equal on the tested
cases, as the Kotlin move's record says of itself (RECORD -215).

## 7. What this proposal cannot show

- **No Android SDK here [C]:** `echo $ANDROID_HOME` printed an empty value, and `which sdkmanager` found nothing. None
  was installed. So no Android build ran in this session, and Forager's tree was not configured or compiled at all.
- **Resting on documentation or another session's trial, not on a run here:**
  - that AGP 9.3.1 dexes and packages a KMP `jvm` variant: the 2026-10-29 trial, at compileSdk 35, against a published
    artifact (part 2, evidence 1) **[R]**;
  - that an Android app's runtime classpath selects the `jvm` variant through a project or composite dependency: shown
    here only by a configuration that copies Android's attributes (trials C1 to C4), and by Kotlin's source rule
    (evidence 2). AGP's real request has other attributes (build type, AGP version), which the simulation lacks **[I]**;
  - that an Android target needs the Android Gradle plugin and an SDK: Google's page (part 2) **[R]**;
  - that `testDebugUnitTest` does not reach a KMP module's tests: inferred from the `test` and `check` dry runs (part 2),
    not run with AGP **[I]**;
  - that a composite build runs the included build under the including build's Gradle: not distinguished by the
    trials **[I]**.
- **Not run anywhere:** any iOS test of shared code (the iOS test binaries were compiled as klibs on Linux; linking
  printed `SKIPPED`); a git submodule, a published artifact or a copy check in either repository's CI; Forager's CI
  with a second module; Kotlin 2.4.21 on Forager's own build (Forager's Kotlin move); KSP for 2.4.
- **The trials' code:** two Forager files copied into scratch. Their tests are Forager's own; the `kotlin.test` copies
  differ by imports, class names and the 13 refused characters replaced by spaces.

## 8. The decisions for the owner

Where the owner has spoken, the first option is the owner's words, and nothing that departs from a ruling is marked
recommended. Recommendations on the rest are mine and labelled so.

**Q1. Which repository holds the shared module?** Not ruled. The ruling it serves: "Share the domain now
(Recommended)", whose option says it "needs your word that shared code may be written into the Forager repository".
- (a) In Forager, as a module beside `:app`; iOS builds a pinned Forager commit. *Mine: recommended.* One copy, one
  review chain that sees the code, no new account or token for Android, Forager's main rule untouched, and it matches
  the option's own words about writing into Forager.
- (b) In Forager-iOS; Android takes it by a composite build or an artifact at a pinned commit.
- (c) In a new third repository.
- (d) Either side, as a source copy with a check. *Mine:* may not meet "one copy" (part 1); listed, not recommended.

**Q2. If (a): which Forager commit does iOS build from?**
- (a) `main`, so iOS ships only domain code that has passed Forager's promotion gate. *Mine: recommended.*
- (b) `pre-main`, current but not yet approved for public use.

**Q3. The word that changes this repository's `CLAUDE.md` rule** ("Nothing for the iOS app is written to Forager's
record or to slayer8366/Forager"). Every answer to Q1 needs some writing into Forager (part 1). Only the owner changes
it:
- (a) Keep the rule; each move in Forager is Forager's own work, asked for by a request file the owner hands over, as
  the Kotlin move was.
- (b) Change it so this repository's sessions may write to Forager, under Forager's rules.

**Q4. Who writes, reviews and merges the Android side of a move?** Not ruled for this. The owner's word for the Kotlin
move: "Forager's own planner and coder" (RECORD -214).
- (a) "Forager's own planner and coder", as the owner said for the Kotlin move: Forager's planner dispatches, its
  coder builds, Sorrel reviews, the owner gives the merge word.
- (b) This repository's planner and coder, under Forager's rules.

**Q5. Which piece moves first?** Not ruled.
- (a) `SoilMoistureScale.kt`, as a pipe-cleaner. *Mine: recommended.*
- (b) `NavigationWords.kt`, which a user sees on the navigation card.
- (c) Another the owner names.

**Q6. Do the Android tests stay in `:app` when their code moves?** Not ruled.
- (a) Yes: they keep their names and Forager's CI keeps counting them; the iOS side gets renamed copies. *Mine:
  recommended (F1, F3).*
- (b) No: they move with the code and are renamed, and Forager's CI is changed to count the module.

**Q7. When does the first move start?** The owner's ruling on the Kotlin move: "Both on branches, one merge word"
(RECORD -214).
- (a) After the one merge word lands both repositories on "2.4.21". *My reading:* this keeps one compiler on both
  sides and is the plan's own gate (RECORD -217, "Sharing the domain (phase B) needs both repositories on one
  Kotlin").
- (b) Before it, at 2.3.10's language level, accepting part 2's stdlib caveat for options (b) and (c) of Q1.

## Disclosures

### Confirmed against inferred

Confirmed in this session by command and output: the bases (part 0); every Forager build and CI line cited; the four
consumer trials and the producer run (part 2, T1, C1 to C4, C3b), each after `clean` with predictions written first;
C3's silent compile by the 2.3 plugin, from `@Metadata` in the jar; the `test` and `check` dry runs; the 13 characters
Kotlin/Native refused and the test-name counts (F1); the `internal` instance in `CivilTwilight.kt` and its three
callers (F2; the count of 42 is a name match); CI's two XML folders (F3); the candidates' imports, callers and tests;
KSP's Maven metadata; the empty `ANDROID_HOME`. Read and not re-run: the 2026-10-29 Android consumer trial and the
Phase 1 report; the Kotlin move audit; Kotlin's `KotlinPlatformType.kt` at two tags; Google's KMP plugin page.
Inferred: everything marked **[I]**, notably the CI and review consequences of options B and C, the revert paths, and
that `testDebugUnitTest` would not reach the module under AGP.

### Could not determine

- Whether a real Android build resolves the `jvm` variant through a project or composite dependency (only through a
  published artifact, by another session). Needs an Android SDK.
- Whether Forager is readable from this repository's CI (option A1 and A2), and whether this repository is readable
  from Forager's (B1).
- Whether a git submodule inside Forager's checkout leaves `git status --porcelain` empty in CI, so the APK's version
  is not marked `.dirty`.
- Whether KSP 2.3.14 runs Room under Kotlin 2.4.21 (Forager's Kotlin move's question).
- How many of the 42 `internal` names are real cross-file references.
- The 4 domain `@Test` methods the name script did not match.

### Premises in this dispatch, the plan or the port map that were wrong

- **The plan:** "Whether the Android app can build against the port as it is built today, which has no Android
  target" is listed as not known (section 4). It was answered for a published artifact on 2026-10-29, with an Android
  build at Forager's settings, and recorded in the Phase 1 report (`2026-10-28-brouter-port-verify.md:576`-`:585`).
  Not known is only the project and composite route under real AGP.
- **The dispatch** says the plan lists this as not known, which is true of the plan; the premise behind it, that no
  trial exists, is not.
- **The port map:** S0 ("shared as it is") does not account for `internal` visibility. `CivilTwilight.kt` is S0 and
  cannot move alone (F2). It also does not account for test names: 166 of the 191 domain test files hold a name
  Kotlin/Native refuses, so "plain JVM, common imports only … yes, after JUnit 4 is replaced" (`domain.md` part 5) is
  short of what a `commonTest` needs.
- **My own prediction for C3** (one build cannot hold two Kotlin plugin versions) was wrong; part 2 records what
  happened instead.

### Decided beyond scope

- Two trials (T1, the consumer runs; T2, the name characters) and two scripts (candidates, and test names and
  `internal`) were written in scratch and are not committed. Gradle 9.7.0 was downloaded into scratch, checked against
  its published SHA-256.
- `planner-profile.md` lines 5 and 19 to 31 (the role names) were read, beyond the section the dispatch names.
- `ci.yml` was read beyond its build steps, for the summary's XML folders and the skip allowlist.
- Questions Q2, Q6 and Q7 in part 8 were added to the dispatch's four, because each changes what a move does.
- Commit trailer: the dispatch's `Co-Authored-By: Claude <noreply@anthropic.com>` was used on every commit, as it
  requires, in place of the session's default attribution lines.
