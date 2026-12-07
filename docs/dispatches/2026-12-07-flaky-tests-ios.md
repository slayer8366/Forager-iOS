# Dispatch 2026-12-07: three flaky iOS tests, each race fixed, nothing loosened beyond it

For an iOS coder. Record: RECORD -352. Rules as in `docs/dispatches/2026-12-04-repositories-ios-build.md`.

## The owner's word
"Fix each race, keep strictness (Recommended)": "A coder diagnoses each and fixes the test's timing (e.g. wait for the log line,
accept the unmatched-fix case in both directions as G's coder proposed), with a planted fault showing each test still catches real
breaks. Nothing loosened beyond the race."

## The three
1. G's location gate (`tools/g-location-check.py`): "update N's timestamp … is no raw fix's timestamp rounded down" when the tracker's
   and the wrapper's location managers see different fixes (J's diagnosis, `docs/audits/2026-12-05-record-screen-ios.md` §12.8; app
   47504948461, 47604759714).
2. `IosRecordingTest`'s barometer log line read empty (app 47648117459, 47661022118, 47757326214).
3. `MapFrameClusterUITests.testALongPressDragMovesTheClusterDown…`, "the cluster did not follow the drag down" (0.0 against 60 ± 3),
   once (app 47757326214).

## Do
Branch `ci-flaky` from `origin/app`. A pre-build section in `docs/audits/2026-12-07-flaky-tests-ios.md`: for each, the cause from logs
and code (not guessed), and the fix that removes the race without accepting a real fault; for each, a planted real fault that still
turns it red. Test-first where possible. Run each fixed test repeatedly in CI (say how many times) to show it is stable. Stop and ask
if a fix would accept something a real fault produces.
