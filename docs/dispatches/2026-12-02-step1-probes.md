# Dispatch 2026-12-02: step 1's two throwaway probes, B (the schema) then A (the fix)

For Plumb Ledger, coder. Governing rules: this repository's `CLAUDE.md` and through it Forager's `CLAUDE.md` (`pre-main`).
Record: RECORD -248 (research R-1), -249 (the owner's answers), -253 (this intent).

## The owner's word, 2026-12-02 (-249), verbatim choices
- The database: **"Shared Room, probe first (Recommended)"**: the 18 entities and 21 migrations in Forager's `:shared`
  with Room, after a throwaway schema probe picks Room 2.8.4 or 3.0 and shows the identity hash equal to Android's.
- Stored points: **"Encode like Android (Recommended)"**. A passing iOS fix: **"New provider value (Recommended)"**.
  The starting threshold: **"20 m (Recommended)"**.

Read first: `docs/research/2026-12-02-step1-recording-way-back.md` on `research/step1-recording` (6e43f8b), sections 2
and 3 and its "could not determine" list. Forager is read at `pre-main` d4475197b, never written.

## Probe B: the schema (first)
Throwaway branch `probe/b-schema` from `app` (its tip when you start; name it). Nothing is ever merged.
1. A `commonMain` copy, in a probe module or folder of your choosing, of Forager's 18 entities, their DAOs only as far as
   Room needs them to compile, and the database class at version 24, with the 21 migrations rewritten from
   `SupportSQLiteDatabase` to `SQLiteConnection` with the SQL text unchanged character for character.
2. Build it with Room 2.8.4 (Forager's pin) against Kotlin 2.4.21 and KSP 2.3.12 for `jvm` and `iosSimulatorArm64`. If
   2.8.4 cannot, try the current Room 3.0.x; say which version and why.
3. Show: the generated identity hash for version 24 equals Android's `e8c001f1a8a70ffbc9b34c7818d045c5` (read Forager's
   `app/schemas/.../24.json`); the exported schema JSON equals Android's apart from fields you name; on the simulator, a
   database created at version 4 from Forager's `4.json` and migrated through all 21 steps validates against version 24
   (Room's own validation, run in a `commonTest` on `iosSimulatorArm64` and on `jvm`). Each shown in CI, with one planted
   control seen red (a migration's SQL changed by one column name).
4. Answer research question 4 if it falls out (can a Room database in a `jvm`-target module serve the Android app); do
   not build anything for it.

## Probe A: the fix (after B)
Throwaway branch `probe/a-fix`. A minimal iOS app or test host on the simulator that starts Core Location with
`allowsBackgroundLocationUpdates`, the `location` background mode, and `pausesLocationUpdatesAutomatically = false`, fed a
recorded track through `simctl location` (or Xcode's GPX if `simctl` cannot), and prints for each fix: timestamp with its
milliseconds, horizontal and vertical accuracy, speed, course, altitude, and any simulated-fix flag, in the foreground and
after the app goes to the background. Report the exact commands. No coordinate of the owner's: use a public place or a
track you make up, given in words in prose.

## Evidence and stop
CI runs by run and job; every result "simulator-checked". The four disclosure sections. Then stop and hand back: the
planner takes the Room line and anything the simulator shows about timestamps to the owner.

## Rules
Your own clone (`/home/brandon/Zynergy/Labs/Forager/work/plumb-k4` may be reused on new branches). GitHub through `gh api`
REST only. No pull request, no merge, no force push. Nothing written to slayer8366/Forager. Do not edit `RECORD.md` or
`CLAUDE.md`. Commits end with exactly `Co-Authored-By: Claude <noreply@anthropic.com>`, author slayer8366 with the no-reply
address. No coordinates of the owner's places in anything committed; no number with four or more decimals in prose. macOS
jobs "not acquired by Runner" or a Maven Central 429: rerun the failed jobs once, then tell the planner. Push after every
step. Two failed attempts on one symptom: stop and report.
