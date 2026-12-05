# Dispatch 2026-12-05: the map screen's frame on iOS (the cluster, the top strip, the tab bar shell, the message bar, the position dot)

For an iOS coder. Record: RECORD -244, -245, -305, -313. Rules as in `docs/dispatches/2026-12-04-repositories-ios-build.md`.

## The owner's words
- "Map frame now, J alongside (Recommended)" (-313): this frame is built now; J builds its parts beside it and plugs in.
- The look and habits: -245 ("iPhone habits (Recommended)", "Forager look, iPhone behaviour (Recommended)", "Android's, iPhone
  rules (Recommended)" for sheets and dialogs, "Noto Sans on both (Recommended)", "App's message bar (Recommended)").
- The map controls: "Designer's picks (Recommended)": the map's controls as on Android, clear of the cut-out and home bar;
  Record and Return "In the cluster" (-305).

## What exists
Two screens only: A1's single-colour screen and A2-2's test map (`a2-local`, one background layer, no tiles). Android's
frame: `CompactMapIconCluster.kt`, `TrailheadControls.kt`, the top strip, the bottom tabs (Maps / Journal / Tools), the message
bar, the position dot. The designer's proposals: `design-d1` (`docs/design/2026-12-02-ios-habits-and-screen-order.md`) and
`design-j1` (`docs/design/2026-12-04-ios-record-screen.md`). Real tiles (A2-3) wait on the owner's repository variable; the
frame goes over the current test map and must not depend on tiles.

## Branch
`app-map-frame` from `origin/app` (latest). J's coder works on `app-record-screen`; agree the seams through this file: the frame
exposes slots J fills (the cluster's Record/Return pill slot, the top card slot, the message bar's post call, the sheet host)
and a screen-state holder J's state plugs into. Do not build J's controls, words or permission flow. Keep to new files.

## Before building
A pre-build section in `docs/audits/2026-12-05-map-frame-ios.md`: each Android element, its iOS form under -245's rulings,
placement against the safe area, the slots J needs, VoiceOver, light and dark, and how it is tested. Since the app has no UI
test target, say how you will test (an XCUITest target added to the project and run in CI, or the existing launch-and-print
checks), and add it. Commit before code; if a ruling does not cover a path, stop and ask.

## Build, test-first
Simulator tests for each element's presence, placement inside the safe area, the cluster's drag if Android's drags, the tabs
switching (Journal and Tools empty for now), the message bar showing and dismissing, the position dot following an injected
location. Screenshots light and dark. A planted control red for the predicted reason. CI green on all three workflows.
