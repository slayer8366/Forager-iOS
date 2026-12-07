# Dispatch 2026-12-07: step 2 on iOS, part 2: the screen (the evening lines, the quick-settings panel, Back by's sheet)

For K's coder. Record: RECORD -321, -323, -327, -329, -332, -341, -345. Rules as in `docs/dispatches/2026-12-04-repositories-ios-build.md`.

## The owner's words (step 2, -321 and -323)
The panel "as Android" from a 36 pt three-dot button; iPhone controls (switches, a segmented darkness margin, time wheels for
"Pick a time…"); Back by's sheet with both buttons on a tap; W6 widened as the standing line at the foot of the quick settings; N3
("Notifications are off for Forager, so your Back by alert won't reach you. Turn them on in Settings.") when Back by is set with
notifications off; no battery saver; the evening lines in the strip as Android's.

## What exists
Your merged alerts (step 2 part 1, `app` 08173f9): `IosAlerts.backByTaps`, `backByResponses`, `backBy.set` with `iosBackByAtFor`,
`IosSundownPreferences`. The frame's new seams on `app-frame-part2` (78055a1, not yet in `app`): `MapFrameSlots.eveningLines`,
`quickSettings: FrameQuickSettings`, sheets with `FrameSheetHeights`, all in `com.zynergylabs.forager.app.frame`.

## Branch
`app-step2-screen` from `origin/app-frame-part2` (merge `origin/app` too); rebase onto `app` once part 2 merges.

## Do
Pre-build section in `docs/audits/2026-12-07-step2-screen-ios.md`: Android's lines, panel and sheet line by line (words, order,
states, TalkBack) and the iPhone form of each under the rulings; stop and ask where a ruling doesn't cover a path. Then test-first
(Kotlin and XCUITest coordinate taps), a planted control, screenshots light and dark, CI green. Words exactly as approved.
