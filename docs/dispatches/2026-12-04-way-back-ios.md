# Dispatch 2026-12-04: step 1's F on iOS: the pin at Forager `pre-main` with the way back, and the replayed walk compared

For Linden Caliper, coder. Record: RECORD -302, -303. Rules as in `docs/dispatches/2026-12-04-repositories-ios-build.md`.

## The owner's word
Asked what runs next (2026-12-04): **"F on iOS (Recommended)"**.

## What exists
Forager `pre-main` 2664a2dcb (Forager RECORD -2284) holds the walked-track way back in `:shared` and, in `:app`'s tests, the
seeded replayed walk: the generator `app/src/test/java/com/zynergylabs/forager/app/domain/WayBackReplayWalk.kt` (common
Kotlin, blob 1b0db8eb…) and Android's rows
`app/src/test/resources/fixtures/way-back-replay/way-back-replay.tsv` (blob d5eeefe4…, 51 rows, no positions, with a
`case` column), and the comparison rule `sameWithin` in the generator's file (metres within 1 mm; indices, counts, bands,
reasons exact; the rest as Forager's report section 20 says).

## Branch
`app-way-back` from `origin/app` (3c4d7a6 or later).

## Build, test-first
All pin files at 2664a2dcb (say what moved in each); the generator copied byte for byte and held equal to Forager's by CI
(as `AndroidMadeDatabase.kt` is); the fixture fetched at the pin with its hash checked; a test on the JVM and the simulator
that computes the rows and compares them with Android's by `sameWithin`, printing per column the largest difference; the
way back's own tests copied where they test only moved code (kotlin.test, renames, map rows). A planted control (a pin at a
Forager revert carrying a way-back change, or a planted row here) red for the predicted reason. T red, C green on all three
workflows. Simulator-checked; say what the near-tie case did on the simulator.
