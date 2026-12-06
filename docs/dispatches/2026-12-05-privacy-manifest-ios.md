# Dispatch 2026-12-05: the app's privacy manifest (`PrivacyInfo.xcprivacy`)

For an iOS coder. Record: RECORD -315, -318, -320. Rules as in `docs/dispatches/2026-12-04-repositories-ios-build.md`.

## Why
A release item named in -315 and -318: the recording holder uses `systemUptime`, a "required reason" API; App Store submission needs
a privacy manifest declaring the reason for every such API the app and its frameworks use, and its data collection (none leaves the
phone: the database is excluded from iCloud backup, RECORD -289).

## Do
Pre-build section `docs/audits/2026-12-05-privacy-manifest-ios.md`: every required-reason API the app, the shared framework and the
linked frameworks (MapLibre, the bundled SQLite) use, found by searching the code and the built binary's symbols; for each, Apple's
reason code that fits and why (cite Apple's documentation, read on the web); tracking none; collected data none (say what that rests
on). Commit before code. Then `PrivacyInfo.xcprivacy` in the app target via `project.yml`, an app.yml check that the built app carries
it with the expected keys (and a control that a missing key is refused), CI green on all three workflows. If a reason is unclear or a
data question needs the owner, stop and ask. Branch `app-privacy-manifest` from `origin/app`.
