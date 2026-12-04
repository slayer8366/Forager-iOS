# Dispatch 2026-12-04: step 1's H, the track and waypoint repositories over the shared database on iOS: pre-build report first

For Linden Caliper, coder. Record: RECORD -286, -287. Rules as in `docs/dispatches/2026-12-03-shared-database-ios.md`.

## The owner's word
Step 1's next pieces (2026-12-04): **"E + H in parallel (Recommended)"**. This is H.

## What exists
- `app` (be71542 or later) pins Forager `pre-main` 30fb22c9a: the shared database (`ForagerDatabase`, 18 entities, 8 DAOs,
  21 migrations), the leaves (`TrackRepository` interface, the track models), D (the fix rule, `LocationTracker`) and G (the
  iOS adapter). The app's builder (`foragerDatabaseBuilder`, bundled SQLite) is in `:app`'s iOS source set.
- On Android, `RoomTrackRepository` and the waypoint repository live in Forager's `:app` data layer over the same DAOs.

## Branch
`app-repositories` from `origin/app`.

## Step 1: pre-build report only, then stop
`docs/audits/2026-12-04-repositories-ios.md`: what step 1 needs from the repositories (from R-1 and the recording path:
start, append points, end, read a track, waypoints); Android's implementations with file and line and their JVM-only or
Android-only uses; the options, at least: (a) Forager moves its Room repositories into `:shared` so both apps run the same
code (a Forager half first); (b) iOS writes its own implementations over the shared DAOs; each with what changes where,
the evidence it would carry (points written and read back on the simulator; a database made by Android's tests read on
iOS), and its risk; where the database file lives on iOS and its file protection (a locked phone recording); your
recommendation. Then stop: (a) changes Forager and is the owner's choice.
