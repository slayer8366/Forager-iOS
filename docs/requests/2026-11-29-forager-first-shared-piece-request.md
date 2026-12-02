# Request to Forager's planner: a shared module in Forager, and the first piece to move into it

From the Forager-iOS planner, 2026-11-29. This file lives in Forager-iOS on purpose: nothing for the iOS
app is written to slayer8366/Forager from this side. The owner hands it over. It is a request, not a
dispatch. Forager's planner decides how Forager's work is done under Forager's rules.

**Not to be started before the Kotlin move has merged in both repositories.** The owner ruled "After the
one merge word". The Kotlin request is `docs/requests/2026-11-19-forager-kotlin-move-request.md`.

## The owner's words

- "Share the domain now (Recommended)" (Forager-iOS RECORD -153).
- Where the shared module lives: "In Forager (Recommended)".
- Who does the Android side: "Forager's own planner and coder".
- The first piece: "SoilMoistureScale (Recommended)".
- When: "After the one merge word".

## What is asked

1. A Kotlin Multiplatform module in Forager beside `:app`, which `:app` depends on the way it depends on
   `:brouter`, with a `jvm` target for Android and the two iOS targets for the iOS app.
2. `domain/SoilMoistureScale.kt` moved into it, as the one piece that proves the path: the move, Forager's
   build green, Forager's tests still passing with the same test list, and the same code compiling for iOS.

The iOS side then builds a pinned Forager commit and runs the piece in an iOS test, simulator-checked,
in Forager-iOS. That part is ours.

## What the iOS side found, as premises for Forager to check, not facts

Read at `pre-main` `f29db48`. The reasoning and the trials are in Forager-iOS, branch
`ccr-8ee6e614-32enzt`, `docs/research/2026-11-29-sharing-proposal.md`.

- Verified by the iOS planner in an export of `f29db48`: `SoilMoistureScale.kt` is 34 lines with no import
  line; its test file has 3 tests; `settings.gradle.kts` includes `:app` and `:brouter` only.
- **Forager's CI counts tests from `app/build/test-results/` only** (`.github/workflows/ci.yml`, the block
  around lines 276 to 286, read by the iOS planner). A test moved out of `:app` leaves that count and the
  run stays green. The iOS researcher's recommendation is that the Android tests stay in `:app` by name.
  How Forager keeps its count honest is Forager's call.
- **About half of the domain's test names cannot be used on Kotlin/Native as written** (677 of 1,341
  backticked names contain a character the iOS researcher's trial found refused; the count is the iOS
  planner's, the refusal is the researcher's trial). So tests do not move to common code unchanged.
- **`internal` visibility stops some files moving alone.** `CivilTwilight.kt:65` is the example: files
  left in `:app` call its internal function. Not an issue for the first piece.
- The iOS researcher's findings, not verified by the iOS planner: an Android application can depend on a
  module with only a `jvm` target (trialled with the real Android Gradle plugin for a published artifact
  only; the in-build project route was simulated, with no Android SDK available); inside one Gradle build
  the module is compiled by Forager's Kotlin plugin; `SoilMoistureScale.kt` compiles alone for all three
  targets.
- Nothing here shows Forager's app building, passing its tests or starting on a phone with the module in.

## The evidence the iOS side would ask for, as a suggestion

Before and after the move, on the exact parent commit and the move commit: the same test counts, the same
list of test names, and no new compile errors or warnings, in the manner of the Kotlin move's comparison.
