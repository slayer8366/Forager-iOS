# The frame's follow after an interrupted recentre (2026-12-08)

## 1. What failed [observed]

`MapFramePositionUITests.testTheDotFollowsAnInjectedLocation`, line 76, app run 48118892518 (ci-trim-3), app-ui attempt 2:
"Center on my location did not bring the dot back to the centre". The job's log shows the locate tap at t=17.50 s and the
bounded wait reading the probe about 35 times from t=17.90 s to t=28.40 s: not one check before the animation ended. The
message carried no probe, the run kept no screenshot after the tap, and the screen recording was not decoded here, so which
part failed (follow flag, camera, dot's point) is not known. Commit 4c3d4cf makes the next failure carry the probe and a
screenshot.

## 2. The gap, by reading [read]

`locate()` sets `isFollowing` (MapFrame.kt); the follow effect in `FrameCameraEffects` (FrameMap.kt) issues one
`animateCamera` keyed on the fix and the flag. maplibre-compose 0.20.0 documents that accepted input, full camera assignment
or attachment loss cancels that call (`MapRuntime.kt`, `animateCamera`'s comment above line 1351). Nothing issued it again: a
cancelled recentre left follow on and the camera off the dot until the next fix.

## 3. What Android does [read, Android pre-main 6e3ffd0b6]

Following is a mode the map holds, not one move: locate sets `locationComponent.cameraMode = CameraMode.TRACKING`
(`ui/map/MapLocationDot.kt:90`), and MapLibre's location component keeps the camera on the puck while the mode lasts;
breaking out of it is MapLibre's own gesture detection, which drops to `CameraMode.NONE` when the user pans, drags or zooms
(`ui/map/LiveLocationPuck.kt:150` to `:154`). So: while following, the camera ends on the dot; only a gesture ends following.

## 4. Built (4504b20, test-first 86ed287)

`FollowKeeper` (commonMain): when the camera comes to rest while following and more than 2 pt off the dot, it re-centres, at
most twice per fix (the count starts again on each new fix and on Locate); on the dot, with no dot, or under a gesture, no
call. `followAfterCameraMove`: a gesture ends follow, nothing else does (unchanged rule, now a named function). Wired in
`FrameCameraEffects`: on every moving-to-still change of `isCameraMoving`, and after the follow effect's own animation is
cancelled by the map (not by the effect), once the camera is still. Tests: `FollowKeeperTest` (four cases, in app.yml's gate
list).

## 5. The second branch of the inference: a stale gesture flag switching follow straight back off [read; answer: no]

maplibre-compose sets the move reason to Gesture when a gesture starts (`MapRuntime.kt:1002` to `:1005`) and back to
Programmatic only when a camera change starts with no gesture active (`:1011` to `:1014`), so after a pan the reason stays
Gesture while the camera is still. That alone does not switch follow off after Locate: the frame's listener fires on
`isCameraMoving && cameraMoveReason == Gesture` turning true, and Locate's animation start raises the move count and sets
Programmatic in the same main-thread call (`cameraChangeStarted`, `:1011`), so the condition stays false. A gesture flag
left set would keep `isCameraMoving` true (`:870`, `gestureActiveState || activeCameraChanges > 0`), which gives no new
true for the listener's `distinctUntilChanged`, so it would not switch follow off again either. One way such a flag could be
left set is visible: the native session drops a gesture-end report when no render lease is held (`MlnFfiMapSession.kt:1215`
to `:1218`, called from `finishPendingGesture`, `:1197`). Not observed; not a second bug in the frame's follow by this
reading. If it happens, the keeper sees `gestureActive` and does not recentre, which the next run's probe would show as
follow 1 with the camera off the dot.

## 6. Planted control and its prediction (written before it runs)

**P4, the re-centre removed** (local branch `app-landscape-strip-plant-follow`, not pushed): `FollowKeeper.onCameraIdle` returns
before re-centring. Predicted red: `aCancelledRecentreIsIssuedAgainWhenTheCameraRestsAndEndsOnTheDot` (at "no second recentre")
and `aRecentreCancelledEveryTimeStopsAtItsBoundAndANewFollowStartsAgain` (at "the recentres were not bounded", 0 for 2).
Predicted green: `aGestureTurnsFollowOffAndNothingRecentres`, `alreadyOnTheDotNothingIsCalled`. Run by a push of that branch
(the Kotlin tests run on a push) once the planner allows.

## 7. Revised after the independent review (S2), and the plant restated (written before it runs)

The review found three faults in section 4's build, all now fixed (b700009 test-first, 866f24a): the first position's zoom was
marked done before its animation, so a cancel lost it (now owed until an animation carrying it lands); the gesture guard read
at rest was always false (removed: one `FollowWiring` takes every change of the camera's motion in order, so a gesture's
follow-off is handled before its rest, and that wiring is tested); the keeper never checked its own recentre's result (now
each recentre is followed by a wait for the camera to be still and a fresh check, within the bound). The bound is twice per
fix, not per follow. `FollowKeeperTest` now has seven cases.

**P4 restated, the re-centre removed** (`FollowKeeper.settle` returns 0 at its start): predicted red
`aCancelledLocateIsIssuedAgainAndTheCameraEndsOnTheDot`, `aKeeperRecentreCancelledWithoutMovingIsCheckedAndIssuedAgain`,
`theFirstPositionsZoomIsCarriedUntilAnAnimationLands`, `aRecentreCancelledEveryTimeStopsAtItsBoundPerFix`; predicted green
`aGestureTurnsFollowOffBeforeItsRestIsHandledAndNothingRecentres`, `aProgrammaticMoveLeavesFollowOn`,
`alreadyOnTheDotNothingIsCalled`. (The first P4, on 0db4a33, ran in app 48243421879: the two predicted cases red, the two
others green, as predicted.)
