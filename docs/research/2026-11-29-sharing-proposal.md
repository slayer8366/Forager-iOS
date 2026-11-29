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
  `app/build/test-results/testDebugUnitTest` and `.../testDebugUnitTestOlderSdks` (`ci.yml:274`-`:286`). The app's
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
