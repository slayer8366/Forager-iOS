# Dispatch 2026-12-05: step 2 on iOS, part 1: the sundown and Back-by alerts, scheduled Back by, and taps

For K's coder. Record: RECORD -317, -321, -323, -324, -325, -326; Forager RECORD -2302, -2304. Rules as in `docs/dispatches/2026-12-04-repositories-ios-build.md`.

## The owner's words
- "With step 2, ordinary (Recommended)" (-317): sundown's three alerts and Back by post as ordinary notifications on iPhone.
- Step 2's answers (-321): Q2 "Schedule Back by ahead (Recommended)" (Back by handed to iOS when set, so it arrives even if
  Forager was closed; sundown alerts live while recording); Q3 "Ordinary (your ruling)"; Q9 "Actions + tap opens sheet
  (Recommended)" (both of Back by's notification actions kept; a tap opens Forager with a sheet of both buttons; the sheet is the
  screen's, built with the frame; you deliver the tap); Q11 "Say so (Recommended)" (N3's words, -323).
- "Pick a time" stays in Android (Forager -2302): iPhone needs its own rule.
- "Use as many coders as you need" (2026-12-05): this starts now.

## What exists
Forager `pre-main` 5ab4ed49f (PR #532, Forager -2304): `SundownWatch`, `BackByWatch`, `BackBy`, `SundownLine`,
`ComputeSundownCountdownUseCase`, `DecideSundownAlertUseCase`, `SundownPreferencesRepository`, `SundownCountdown`, `WakeUpAlarms`,
`LastKnownLocationSource` in `:shared` (tree e0cb1086). Your `IosAlertDelivery` refuses unbuilt kinds and maps nothing yet; the
delegate implements only `willPresent` and is installed from `MainViewController()` (review N2: taps and actions need it set in the
App's `init()` or an app-delegate adaptor).

## Branch
`app-step2-alerts` from `origin/app` (9be619d or later).

## Before building
A pre-build section in `docs/audits/2026-12-05-step2-alerts-ios.md`: Android's sundown and Back-by paths line by line (kinds,
words, ids, actions, repeat and clear); the iOS form of each (Active level; `overridesSilence` posted as ordinary); the
scheduled Back by (a calendar or time-interval trigger; what happens when Back by is changed, cleared, or reached while
recording); the iPhone "Pick a time" rule (Foundation's calendar, across daylight saving, against Android's `backByAtFor` cases);
the tap and action handler (`didReceive`) and where the delegate is installed so taps on a cold launch arrive; what the sheet seam
is for the screen; the pins moved to 5ab4ed49f (say what moves in each); the tests red first. Commit before code. If a ruling does
not cover a path, stop and ask.

## Build, test-first
Tests on the JVM and simulator through your port seam: each kind posts ordinary with Android's words and ids; Back by scheduled,
replaced and removed; the actions' identifiers and what each does; the tap's routing; the "Pick a time" rule's cases; the shared
watches' own tests copied (kotlin.test, map rows). A planted control red for the predicted reason. CI green on all three workflows.
