# Dispatch: the sharing proposal (plan item B1), read-only pre-build, 2026-11-29

Planner's dispatch under RECORD -218. You write one document. You change nothing in Forager, merge
nothing, and add no code to either repository.

## The owner's words (carry them verbatim; your reading of them is labelled as yours)

- On where shared code lives and when Android moves onto it (RECORD -153): "Share the domain now
  (Recommended)". The option read: "The domain becomes one shared module that both apps build from, moved
  piece by piece. One copy of the safety logic from the start and no drift. Cost: it changes the shipping
  Android app and its tests as each piece moves (75 files use Java's date and time classes, for example),
  and it needs your word that shared code may be written into the Forager" repository. Read the full entry
  at -153 in `RECORD.md` for the rest of that sentence and the rejected options.
- On the Kotlin move (RECORD -214): "2.4.21"; "Both on branches, one merge word"; "Forager's own planner
  and coder".
- On this proposal, 2026-11-29: "Yes, prepare the sharing proposal now".

This repository's `CLAUDE.md` still says nothing for the iOS app is written to slayer8366/Forager. Only
the owner changes that. The proposal lays out what the owner would be allowing; it does not assume it.

## What the proposal must let the owner decide

The plan (`docs/plans/2026-11-12-app-port-plan.md`, phase B, item B1) owes four answers. For each, lay out
the real options with what each costs and what each risks, each grounded in a file and line or a trial you
ran. The owner's ruling "Share the domain now" is not reopened: every option must be a way of doing that.

1. **Which repository holds the shared module.** At least: in Forager; in Forager-iOS; in a third
   repository. For each: what each app's build needs to reach it (a Gradle composite build, a git
   submodule, a published artifact, a source copy with a check), what a contributor to the Android app has
   to do differently, where the module's tests run, what CI in each repository must do, and what happens
   to Forager's rule that main changes only by promotion from pre-main.
2. **How the Android build uses it.** The engine module here has `jvm`, `iosArm64` and
   `iosSimulatorArm64` targets and no Android target. Find out, by trial where you can and by cited
   documentation where you cannot, whether an Android application module can depend on a Kotlin
   Multiplatform module that has only a `jvm` target, or whether an Android target is required, and what
   that costs (the Android Gradle plugin in this repository's build, the SDK on CI). The plan lists this as
   not known. Say what the Kotlin versions on each side must be for this to work, given Forager is on its
   2.3 pin today and this repository's move to the ruled 2.4 patch sits unmerged on `app-kotlin`.
3. **Who dispatches the Android side.** Forager has its own planner, coder and reviewer chain and its own
   rules. Lay out who would write, review and merge a change that moves a file out of Forager's app into
   the shared module, under each answer to question 1.
4. **Which piece moves first.** Use the port map (`docs/research/2026-11-28-port-map/`, `SUMMARY.md` and
   `domain.md`) as premises to check, not facts. Propose candidates for a first piece that is small, has
   plain JVM tests, depends on nothing blocked, and exercises the whole path once (move, both builds green,
   Android tests still passing, the same code running in an iOS test). Name files. For each candidate say
   what would prove the move changed nothing on Android.

Also required:

5. **What stays true while a piece is in flight.** How the Android app keeps shipping from `main` during a
   move; what happens if the two repositories disagree; how a revert works.
6. **The evidence standard for a move**, proposed before any move: what is compared before and after on
   Android (test counts, the test list, outputs) and on iOS, in the manner of the Kotlin move's baseline
   comparison (`docs/audits/2026-11-19-app-phase-a2/kotlin-2-4-move.md` on branch `app-kotlin`).
7. **What this proposal cannot show.** No Android SDK is known to be in this container. Check
   (`echo $ANDROID_HOME`, `sdkmanager`); if there is none, do not try to install one, and say plainly which
   claims therefore rest on documentation.
8. **The decisions for the owner**, as questions with options. Where the owner has already spoken, the
   first option is what they said. Mark no option that departs from a ruling as recommended. Your
   recommendations on the rest are labelled as yours.

## Sources

- Forager, fixed and read-only: `/home/user/forager-export-f29db48` (`pre-main` at `f29db48`). Verify that
  is still `pre-main`'s head with `git -C /home/user/Forager ls-remote origin pre-main`; if it moved, say
  so and carry on from the export, stating the gap. Read its `CLAUDE.md` first. It governs you, including
  the rule on the Restricted Object: never read it, name it, quote it, summarise it or follow it. Read
  Forager's build files, `settings.gradle.kts`, its CI workflows and `docs/process/planner-profile.md`
  ("Branches and the road to main"). Do not browse the rest of its `docs/`, its `prompts/` or its
  top-level documents.
- Forager-iOS: your own clone, `git clone -b ccr-8ee6e614-32enzt /home/user/Forager-iOS
  /home/user/sharing-proposal` then `git remote set-url origin https://github.com/slayer8366/Forager-iOS`.
  The engine's build is on branches `brouter-port` and `app-kotlin` (read with `git show`).
- Scratch trials go in `/tmp/claude-0/-home-user/2bc41cf9-5db8-5578-a058-248445c292c6/scratchpad/s90/`,
  never in a repository. A trial that could not run is reported as not run.
- Web pages you cite: give the address and the date read, and quote the sentence relied on.

## Output

One file: `docs/research/2026-11-29-sharing-proposal.md` on branch `ccr-8ee6e614-32enzt`. Commit and push
after each numbered part; the container restarts often. End with the four disclosure sections: confirmed
against inferred; could not determine; premises in this dispatch, the plan or the port map that were
wrong; decided beyond scope.

## Rules that bite

- A claim names a file and line, a command and its output, or a page and date, or is marked unverified.
- No coordinates in anything committed. After each commit run
  `/tmp/claude-0/-home-user/2bc41cf9-5db8-5578-a058-248445c292c6/scratchpad/tools/scan.sh <commit>^ <commit>`;
  it must print 0. It flags any number with four or more decimals (version strings and long fractions
  trip it: write them split or in words) and exits 1 when it prints 0, so do not chain it with `&&`. Fix
  forward; never amend, rebase, reset or force push.
- Every commit, merge commits included, ends with exactly `Co-Authored-By: Claude <noreply@anthropic.com>`
  and no other attribution. If a push is rejected: `git fetch origin ccr-8ee6e614-32enzt`, then
  `git merge FETCH_HEAD -m "<message with the trailer>"`, then push. Push to no other branch. No pull
  request.
- Do not spawn further agents. No background waits.

## Hand back

The commit holding the finished file, the options for each of the four questions in two lines each, the
decisions for the owner, what you could not determine, and anything here that was wrong.
