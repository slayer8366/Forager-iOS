# Dispatch 2026-12-05: step 1's I on iOS: the pin at Forager `pre-main` with the shared RecordingSession, its tests, and an iOS holder

For Linden Caliper, coder. Record: RECORD -310. Rules as in `docs/dispatches/2026-12-04-repositories-ios-build.md`.

## The owner's word
Asked what runs next (2026-12-05): **"I on iOS (Recommended)"**. On Forager: "A: the loop only (Recommended)",
"Accept it (Recommended)", "Virtual-time tests (Recommended)" (Forager RECORD -2287); merged as PR #528 (Forager RECORD -2291).

## What exists
Forager `pre-main` 2e4199692 (`shared` tree 8b3478350b2b3b47051fbdf6ec152c0fa7838d93) holds `RecordingSession` in
`:shared` (`domain/RecordingSession.kt`, `RecordingLog.kt`): the recording loop only (sampler, per-session buffer, barometer
reading, collector, 30 s flush, the per-fix guard) behind three small interfaces; the Android service holds it. Its tests are
in Forager `:app` (`RecordingSessionBarometerTest`, `RecordingSessionFixOrderTest`, `RecordingSessionFlushTest`, the rig
`RecordingSessionRig.kt`). Forager's report `docs/audits/2026-12-04-shared-recording-session.md` section 14 lists what an
iOS holder must supply and S1 (a late stop, Android-only).

## Branch
`app-recording-session` from `origin/app` (ab82aa6 or later).

## Before building
A short pre-build section in `docs/audits/2026-12-05-recording-session-ios.md`: what the iOS holder supplies for each of the
three interfaces (the location adapter you already have; the barometer: `CMAltimeter` or none, and what Android does when
there is none; the clock), who owns the session's scope and its cancellation on iOS, what happens on app termination and
background (no UI here: J builds the screen), and the tests that will be red first. Commit before code.

## Build, test-first
All pin files at 2e4199692 (say what moved in each). The session's tests copied to commonTest where they test only shared
code (kotlin.test, renames, map rows in `test-map.tsv`), run on the JVM and the simulator under virtual time; the Kotlin/Native
compile of `RecordingSession` shown. An iOS holder in `:app`'s iOS source set that builds a `RecordingSession` from the iOS
adapters and the shared repositories (the database holder from H), with a simulator test that drives fake fixes through it and
reads the track back from the database. A planted control red for the predicted reason. T red, C green on all three workflows.

## Evidence
As before. Simulator-checked; say what a simulator cannot show (real GPS, background location over a long walk, the
barometer). Note the way back's simulator cost (about 36x) if any test here runs it.
