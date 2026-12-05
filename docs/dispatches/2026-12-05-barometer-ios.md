# Dispatch 2026-12-05: the iPhone barometer (CMAltimeter) as the recording's pressure provider

For an iOS coder. Record: RECORD -311, -312. Rules as in `docs/dispatches/2026-12-04-repositories-ios-build.md`.

## The owner's words
- The barometer: "Before the release (Recommended)" (-311): a separate small piece, not blocking J or K.
- "To get done faster" (-312): it starts now.

## What exists
`RecordingSession` takes a pressure provider (Forager `:shared`); Android's `AndroidPressureProvider` emits readings or a single
`null` when there is no barometer. The iOS holder uses `NoBarometer` (`IosRecordingInputs.kt` on `app-recording-session`,
being fixed by Linden Caliper) and an uptime clock.

## Branch
`app-barometer` from `origin/app-recording-session` (latest). Build the provider in a new file; the one-line wiring in
`IosRecordingInputs.kt` waits until Linden's fixes are merged into `app`, then is yours.

## Before building
A pre-build section in `docs/audits/2026-12-05-barometer-ios.md`: Android's provider line by line (units, rate, timestamps, the
no-barometer path); `CMAltimeter` (absolute altitude vs relative altitude/pressure, units in kPa, the timestamp's clock and
whether it equals the uptime clock the holder uses — check Apple's documentation and say what you read); availability
checks; permission (Motion & Fitness, an `NSMotionUsageDescription` string: draft it, the owner approves the words before
it ships); what a simulator cannot show (it has no barometer). Commit before code.

## Build, test-first
The provider behind a small seam so tests feed it readings: units converted to Android's, timestamps on the session's clock,
unavailable → Android's no-barometer path, a denied permission → the same. A planted control red for the predicted reason. CI
green on all three workflows (macOS runners may queue).
