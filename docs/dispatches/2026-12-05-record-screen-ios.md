# Dispatch 2026-12-05: step 1's J on iOS: the record screen, built

For an iOS coder. Record: RECORD -304 to -306, -311, -312. Rules as in `docs/dispatches/2026-12-04-repositories-ios-build.md`.

## The owner's words
- The nine answers on Yarrow Legend's proposal (RECORD -305) and the wordings W1 to W7 and P, approved as written (-306).
  Use those strings exactly.
- On Forager's same controls (Forager RECORD -2293): the X and the lit Return ask "Exit navigation?" during the return only;
  no prompt while "Arrived" is held. Build iOS the same way; if iOS has a path Android lacks, stop and ask.
- "No release until K (Recommended)" (-311): J may be built and merged; no build goes out with recording until K.
- "Feel free to use more coders to get some faster if space allows" / "To get done faster" (-312): J starts now, beside
  I's fixes.

## What exists
The proposal: `docs/design/2026-12-04-ios-record-screen.md` on `design-j1` (309b5b3). The recording holder: `IosRecording`
on `app-recording-session` (being fixed under -311 by Linden Caliper: `stop()` made non-cancellable, the denial bound to its
own track, `recordingTrackId` and `halts` as `StateFlow`). The way back and `ReturnWatch` are in `:shared`.

## Branch
`app-record-screen` from `origin/app-recording-session` (latest); merge `origin/app` once I is merged into it. Keep to new
files where you can; do not edit `IosRecording.kt` or `IosRecordingInputs.kt` (Linden's) or the alert wiring (K's coder,
dispatch 2026-12-05-off-track-alert-ios); if J needs a change there, stop and say what.

## Before building
A pre-build section in `docs/audits/2026-12-05-record-screen-ios.md`: each of the nine answers mapped to the screen states,
controls and strings; the permission flow (when-in-use, then always if the proposal says so; precise once with P; W2 to W4);
W5 on relaunch after a closed recording; W6 once then a standing line; W7; the notification prompt at first Record; the way
back's "line, dot, distance"; VoiceOver labels; the tests red first. Commit before code.

## Build, test-first
Simulator tests (XCUITest or the repo's existing UI test harness) for: Record starts a recording through the holder; Stop
raises the sheet, "Stop recording" stops and the track is in Journal, "Keep recording" keeps; the X and the lit Return during
the return ask "Exit navigation?"; each of W2 to W7 shown in its state (location states via the simulator's privacy
settings or an injected adapter); the way back's line, dot and distance drawn. Screenshots light and dark. A planted control
red for the predicted reason. CI green on all three workflows (macOS runners may queue: three iOS coders are running).

## Evidence
As before; simulator-checked; say what a simulator cannot show.
