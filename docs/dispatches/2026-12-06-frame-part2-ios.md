# Dispatch 2026-12-06: the map frame, part 2: the slots steps 2 and 4 need, the landscape L, and the frame as the default launch

For the frame's coder. Record: RECORD -321, -331, -338, -340, -341. Rules as in `docs/dispatches/2026-12-04-repositories-ios-build.md`.

## The owner's words
- "MGRS + landscape L before release" (-331): the landscape L-shaped cluster, as Android's.
- Step 2 (-321): the evening lines in the strip, the three-dot button (36 pt, "36 pt, as Android") opening the quick-settings panel
  ("A panel, as Android").
- Step 4 (-338): the Journal tab holds tracks and offline map areas; the details sheet has two rest heights ("Two heights, iPhone
  rule"); sharing through the system share sheet.
- "Full speed ahead!" (2026-12-06).

## Do, in this order, pushing each seam as soon as it is green so the other coders can build on it
1. **Seams first** (one commit set, pushed early; tell the planner): strip slots for the evening lines and the three-dot button; a
   quick-settings panel host; the Journal page's content slot; the sheet host's two rest heights (half and full) with the existing
   one-height behaviour kept for sheets that ask for it; a share seam that presents iOS's share sheet from Kotlin (an activity item
   for a file URL), with a test seam.
2. **The landscape L**, as Android's (`CompactMapIconCluster.kt` and its landscape ruling), with UI tests and screenshots.
3. **The frame as the default launch** (F1): the app opens on the frame; A1's single-colour screen and its gates move behind a
   launch argument, every gate kept and none loosened (the planner's act, -340); say each gate's before and after.
Pre-build section in `docs/audits/2026-12-06-frame-part2-ios.md` first. Test-first, plants, CI green on all three workflows.

## Coordination
J (`app-record-screen`), night mode (`app-night-mode`, which changes `frameColors()`), step 2's screen and step 4's Journal build on
these seams. Keep the seams small and stable; announce changes through your report.
