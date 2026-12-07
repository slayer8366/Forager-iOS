# Dispatch 2026-12-06: the iPhone stores the same height Android does (above the ellipsoid)

For an iOS coder. Record: RECORD -337; Forager RECORD -1792. Rules as in `docs/dispatches/2026-12-04-repositories-ios-build.md`.

## Why (verified by the planner)
Forager stores a fix's raw height above the WGS 84 ellipsoid and converts to sea level only to show it and to write GPX `<ele>`
(the owner, Forager -1792: "Keep raw, show sea level (Recommended)"; `shared/.../SeaLevelHeight.kt`). The iPhone adapter stores
`CLLocation.altitude` (`CoreLocationReading.kt:88` on `app`), which Apple defines as above mean sea level. So iOS heights in the
shared database mean something else, and the shared sea-level conversion would raise them a second time (about 21 m in western
Oregon); a database restored across phones (-245, backup both ways) would mix the two meanings. Found by Yarrow Legend's step-4
proposal (`design-s4`, b509498), surprise 1.

## Do
Branch `app-ellipsoid-height` from `origin/app`. Pre-build section in `docs/audits/2026-12-06-ellipsoid-height-ios.md`: every place an
iOS height enters (the adapter, the recording session, the barometer's pairing, the way back's climbs, any test or fixture);
`CLLocation.ellipsoidalAltitude` (iOS 15+; the app's floor is 16) and its validity (`verticalAccuracy`); what the simulator gives for it
(check, do not assume); whether any shared rule depended on the old meaning. Then test-first: the adapter stores
`ellipsoidalAltitude`; a test that a reading with distinct `altitude` and `ellipsoidalAltitude` stores the ellipsoidal one; the shown
sea-level height and GPX `<ele>` for a known geoid offset equal Android's for the same raw input. A planted control red as predicted.
CI green on all three workflows. If the simulator cannot give an ellipsoidal altitude, say what that leaves unshown.
