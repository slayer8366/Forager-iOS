# Dispatch 2026-12-04: step 1's H on iOS: the shared repositories, the database file's protection and iCloud exclusion, the Android-made fixture read on the simulator

For Linden Caliper, coder. Record: RECORD -288, -289, -290, -291. Rules as in `docs/dispatches/2026-12-03-shared-database-ios.md`.

## The owner's words
- "Move them to :shared (Recommended)" and "Exclude from iCloud backup" (RECORD -288); "That's a privacy feature to not
  include it in backups" (RECORD -289): the exclusion is a privacy feature; its gate covers the database and its `-wal` and
  `-shm` files.
- "Emulator file + Robolectric check (Recommended)" (Forager RECORD -2268): iOS reads the emulator-written file.

## The pin
Forager `shared-repositories` 28db252c5737593b6132edfb2d5a84121bfe21f3 (`shared` tree eaed8b350fcc…; Forager RECORD -2269),
not yet merged into `pre-main`; pin both pin files there. The fixture: Forager
`app/src/test/resources/fixtures/android-made-database/forager-emulator.db` at that commit, sha256 f835ed4c…c463, in WAL
mode (copy before opening); the expected values in `app/src/test/.../data/repository/AndroidMadeDatabase.kt` and the
reading in `AndroidMadeDatabaseTest.assertReadsBack`.

## Branch
Continue `app-repositories` (751aacf, your report) after merging `origin/app`.

## Build, test-first as before
- A holder in `:app`'s iOS source set that opens the database at `Library/Application Support/forager.db` with the builder
  you already have, and builds the shared repositories.
- File protection set explicitly to `NSFileProtectionCompleteUntilFirstUserAuthentication` on the folder (or the file and
  its companions), and the iCloud backup exclusion (`NSURLIsExcludedFromBackupKey`) on the database and its `-wal` and `-shm`
  files, applied whenever they are created; a simulator gate reading both attributes back from the files after a write,
  with a control that turns each off and is refused.
- Tests on the simulator and the JVM: write a track, points and waypoints through the shared repositories and read them
  back, the timestamp rule excluding a millisecond point; the Android-made fixture fetched at the pin, its hash checked,
  copied, opened and read back with the same expected values as Android's test.
- A planted control: the pin at a throwaway Forager revert if one exists, else a planted read on a throwaway branch here,
  red for the predicted reason.

## Evidence
T red, C green on all three workflows; the attribute gate and its controls; the fixture read on the simulator; every
existing gate as before. Simulator-checked. Say what a simulator cannot show (data protection is likely not enforced
there; a locked iPhone; a real iCloud backup).
