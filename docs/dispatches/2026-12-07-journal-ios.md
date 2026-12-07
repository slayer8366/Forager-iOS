# Dispatch 2026-12-07: step 4 on iOS: the Journal tab (tracks and offline map areas), the details sheet, sharing GPX, rename, delete

For an iOS coder. Record: RECORD -338, -339, -341; Forager RECORD -2307 to -2309. Rules as in `docs/dispatches/2026-12-04-repositories-ios-build.md`.

## The owner's words (-338, -339)
Journal holds "Tracks + offline maps"; a track row shows distance and time ("Distance + time, both"; Android's matching change is on
Forager `records-track-rows-rename`); share from a button on each row and the long-press menu ("Both"); delete by a swipe then Undo
(-245); the details sheet at two heights ("Two heights, iPhone rule") with "Small map in the sheet"; "Rename on both" (all tracks; a
blank name shows the start time; Forager -2309); the partial-file note in the message bar before the share sheet ("Bar before (as
Android)"); the share sheet only; Android's exact GPX file; import after the first release. Words: "Rename", "Rename track",
"Cancel", "Save", "Couldn't rename track.", "Couldn't create the GPX file to share. Check that your iPhone has free space, then try
again.", the long-press items "Share", "Rename", "Delete". A recording track's row says only "recording" (Forager -2309).

## What exists
The shared repositories and Room on iOS's SQLite; the frame's seams on `app-frame-part2` (78055a1): `journal` content slot,
`FrameSheetHeights.HALF_AND_FULL`, `MapScreenState.share` (`shareFile`). Android's GPX writer is in Forager's `:app`; the file must
equal Android's byte for byte (say how: a shared writer move on Forager, or a golden-file test against Android's output — stop and ask
if a move is needed). Offline map areas: none exist on iOS until step 3 (tiles); show the section's empty state only, honestly.

## Branch
`app-journal` from `origin/app-frame-part2` (merge `origin/app`); rebase onto `app` once part 2 merges.

## Do
Pre-build first (Android's Records screens line by line, the iPhone form under the rulings, the GPX question, the small map in the
sheet given no tiles yet); stop and ask on uncovered paths. Test-first, a planted control, screenshots light and dark, CI green.
