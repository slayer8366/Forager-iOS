# Dispatch 2026-12-05: step 1's K on iOS: the off-track alert, end to end

For an iOS coder. Record: RECORD -305, -306, -311, -312. Rules as in `docs/dispatches/2026-12-04-repositories-ios-build.md`.

## The owner's words
- The alert's interruption: "Ordinary (your ruling)" (not Time Sensitive). Telling of silence or a Focus: "Once, then a
  standing line (Recommended)", with W6; notifications off: W7; the notification prompt at "First Record" (-305, -306).
- "No release until K (Recommended)" (-311): the off-track, sundown, Back-by and way-home alerts wired before any build with
  recording goes out.
- "To get done faster" (-312): K starts now, beside J and I's fixes.

## What exists
`ReturnWatch` (and the sundown/Back-by evaluations) in `:shared`; Android wires them in `TrackRecordingService` as the
session's listener and posts notifications. The iOS holder passes `NoWatches` and empty `evaluateSundownNow` /
`evaluateBackByNow` (`IosRecording.kt`, on `app-recording-session`, being fixed by Linden Caliper under -311). Yarrow Legend's
proposal on `design-j1` covers K's alert.

## Branch
`app-off-track-alert` from `origin/app-recording-session` (latest); merge `origin/app` once I is merged. Put the watches'
iOS side in new files (an iOS listener, a `UNUserNotificationCenter` poster, haptics/sound as Android's); the one-line
swap of `NoWatches` in `IosRecording.kt` waits until Linden's fixes are merged, then is yours. Do not edit J's screen files
(dispatch 2026-12-05-record-screen-ios); W6/W7's on-screen lines are J's, the facts they need (authorization, Focus status)
are yours to expose.

## Before building
A pre-build section in `docs/audits/2026-12-05-off-track-alert-ios.md`: Android's alert path line by line (which watch fires
what, with what text, sound, vibration, repeat and clear); the iOS equivalent for each; background delivery while recording
with the screen off (what iOS allows: local notifications from a background-location app); what a simulator cannot show;
the tests red first. Commit before code.

## Build, test-first
Tests on the JVM/simulator driving a walk off the track through the real `ReturnWatch` and the iOS listener, asserting the
notification requests made (content, interruption level ordinary, identifiers, clear on return); the same for sundown,
Back-by and way-home where Android has them. A planted control red for the predicted reason. CI green on all three
workflows (macOS runners may queue).
