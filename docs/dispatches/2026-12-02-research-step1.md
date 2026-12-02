# Research dispatch 2026-12-02 R-1: what step 1 (recording and the way back along the walked track) takes on iOS

For Madrone Gauge, researcher. Governing rules: this repository's `CLAUDE.md` and through it Forager's (`pre-main`),
including its rule on the Restricted Object; the researcher profile. Record: RECORD -245. Read-only: no code anywhere.

## The owner's words (RECORD -244, -245)
The first release is the "Safe outing set"; step 1 of the screen order is recording and the way back, "Walked track
first". iPhone fixes: "Accuracy threshold (Recommended)" (act on fixes whose reported accuracy is good enough, a threshold
set from the Android rule's own figures). Backup: "Yes, both ways" (the backup format, the track layout and the 21
migrations become a contract between the apps). Permissions: "Nothing extra (Recommended)". Recording mark: "Blue mark
now, Live Activity later (Recommended)". Silent mode: "Accept and tell (Recommended)". Device checks: by simulator.

## Questions, each answered with file and line in Forager `pre-main` (d4475197b) and Forager-iOS `app` (c991a11), or a cited source
1. **The pieces.** Every production file the recording and the walked-track way back reach on Android: the ViewModel
   (`TrackRecordingViewModel`, said to be 860 lines and to need splitting first), the service, `ReturnWatch`,
   `ComputeReturnToStartUseCase`, `ReturnWalkingTime`, the track and waypoint tables and their DAOs, the fix filter. For
   each: the port map's class (S0 shared as is, S1 after replacements, split, iOS-only, interface), re-checked; what it
   imports that is Android-only; the order they could move to `:shared` with the fewest edits.
2. **The database.** What it would take for iOS to use the same schema and the same 21 migrations as a contract (Room's
   Kotlin Multiplatform support at the versions pinned in both repositories, or SQLDelight, or another); the versions'
   sources; what the backup format and the track byte layout are (file and line), so the contract can be written down.
3. **The fix rule.** Android's rule that the safety alerts act only on GPS fixes: where it lives, its figures, and the
   tracks it was built from (Forager's record). What iOS's Core Location reports per fix (horizontal accuracy and what
   else), from Apple's documentation, and how a threshold could be derived from the Android rule's figures. What a
   simulator can feed (a GPX route, a simulated location) and what that cannot show.
4. **Background recording on iOS.** What keeps a recording running with the screen off (background location mode,
   `allowsBackgroundLocationUpdates`, the blue mark, "While Using the App" without "Always"), from Apple's documentation;
   what Compose Multiplatform and Kotlin/Native need for it; how Forager's 15-second watches map to iOS's update model.
5. **A proposed order of dispatches** for step 1, smallest safe steps first, each with what it moves, what it builds on iOS,
   and the evidence that would show it works on the simulator. State what the simulator cannot show for each.

## Output
`docs/research/2026-12-02-step1-recording-way-back.md` on a new branch `research/step1-recording` from `main`. Every claim
marked as read (file and line, or source), inferred, or could not determine. Licences of any library quoted at source.

## Rules
Your own clones; read-only on both repositories except your own branch; no PR, no merge, no force push; nothing written to
slayer8366/Forager; no `RECORD.md`. Commits end with exactly `Co-Authored-By: Claude <noreply@anthropic.com>`, author
slayer8366 with the no-reply address. No coordinates in anything committed.
