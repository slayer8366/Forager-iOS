# Dispatch 2026-12-06: night mode on iOS (Android's in-app night mode), pre-build first

For an iOS coder. Record: RECORD -245, -331, -335. Rules as in `docs/dispatches/2026-12-04-repositories-ios-build.md`.

## The owner's words
- "Port night mode" (-331): Android's in-app night mode on iOS before the first release.
- "Forager look, iPhone behaviour (Recommended)" (-245).

## What exists
Android: the night mode in the availability ViewModel and the theme (`AvailabilityViewModelNightModeTest`, `NightModeFadeTest`,
and the code they test; find the setting, its control, its colours and its fade). The iOS map frame (`app-map-frame`, merging soon)
follows only the iPhone's light/dark.

## Do, in order
1. A pre-build section in `docs/audits/2026-12-06-night-mode-ios.md`: Android's night mode line by line (what it changes, where the
   control is, how it fades, how it relates to the system dark theme, what is stored); the iOS form; what can move to `:shared`
   (state and rules) and what is platform UI; questions where iPhone habits differ (stop and list them; the planner asks the owner).
   Commit it on `app-night-mode` from `origin/app` and hand back.
2. Build only after the planner confirms the frame is merged and any questions are ruled.
