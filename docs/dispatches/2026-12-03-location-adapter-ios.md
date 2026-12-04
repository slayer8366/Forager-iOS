# Dispatch 2026-12-03: step 1's G, the iOS location adapter (Core Location), iOS only

For Plumb Ledger, coder. Record: RECORD -280, -281. Rules as in `docs/dispatches/2026-12-02-step1-probes.md`.

## The owner's words
"D + G in parallel (Recommended)" (2026-12-03). From RECORD -249: a passing fix is stored rounded to whole seconds and
carries a new provider value; the threshold starts at 20 m. From RECORD -245: "Nothing extra (Recommended)" for
permissions when recording (While Using the App), "Blue mark now, Live Activity later (Recommended)", "Accept and tell
(Recommended)" for silent mode. Research R-1 section 4 (Apple's requirements, read by its helpers): the `location`
background mode; `allowsBackgroundLocationUpdates = true` (fatal without the plist key);
`pausesLocationUpdatesAutomatically = false`; updates started in the foreground.

## Depends on D
The `LocationTracker` interface, its fix types and the iOS fix rule move into Forager's `:shared` in D (Forager dispatch
2026-12-03-05). Until the planner sends that pin, build what does not need them: the plist keys and background mode in
`iosApp/project.yml` with a CI check of the generated `Info.plist`; a Core Location wrapper in `:app`'s iOS source set
that produces raw fixes; its simulator tests. Then, on the pin, the adapter implementing the shared `LocationTracker`
through the shared rule.

## Branch
`app-location` from `origin/app` (a879e0f or later).

## Step 1: pre-build report, pushed first
What the interface expects (read Forager `pre-main` and D's report when it exists); the wrapper's design (delegate as a
Kotlin class over `platform.CoreLocation`, threading, authorization states, errors, start and stop); what CI can show
(probe A's `simctl location` commands, foreground and background); your predictions; the four disclosures.

## Evidence
A `simctl` route produces fixes in order through the wrapper (later through the shared rule: rounded timestamps and the
new provider value for passing fixes; milliseconds kept and not allowed to act for failing ones, using a route whose
accuracy can be varied if `simctl` allows it, else say so); denied permission produces one denial and completes; the app
sent to the background keeps receiving for some minutes, shown by timestamps; the generated plist checked; every existing
gate as before. Simulator-checked. What a simulator cannot show, listed (a locked iPhone for hours, real accuracy, the real
prompt, the blue mark, a force-quit).
