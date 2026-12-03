# Dispatch 2026-12-03: step 1's leaves on iOS: the pin at Forager `pre-main`, the leaves' tests copied, GeoDistance compared across platforms

For Linden Caliper, coder. Record: RECORD -274, -275. Rules as in `docs/dispatches/2026-12-02-shared-third-piece-build-ios.md`.

## What exists
Forager `pre-main` 3ee68aaa5 (`shared` tree c5672c53d07a6cca44243ecef31b7f20ebc497f7; Forager RECORD -2255) holds the
database (already pinned here at 57e6ae5a8, merged into `app` at 7dcbc9e) and step 1's leaves: 24 domain files (the track
models, `GeoDistance`, `AlertDelivery`, `BarometricHeight`, `LocationSampler`, `NetworkProviderFix`, `TrackRepository`,
`MovingPace`, `LiveHeight`, `TrackSelfJoin` with `QueueEntryHeap`, and others), plus `kotlinx-coroutines-core` in
`commonMain`. Forager's report `docs/audits/2026-12-03-shared-leaves.md` names the tests that exercise each file.

## Branch
`app-shared-leaves` from `origin/app` (7dcbc9e or later).

## Step 1: pre-build report, pushed first
Which Android tests exercise only moved code (and so can be copied), with their JVM-only APIs and the names Kotlin/Native
refuses; what this repository's `:shared` build needs (coroutines); the planner's reading for comparisons, carried from the
owner's CivilTwilight ruling (RECORD -246, "Tolerance + decisions"): `GeoDistance` results compared between the JVM and the
simulator with a tolerance you propose and justify from the functions' arithmetic, decisions (on route or not, joins found,
route order) exactly; the tie-order test (`TrackSelfJoinTieOrderTest`) copied if it can run on Kotlin/Native (it compares
with `java.util.PriorityQueue`, which cannot: say what replaces that); predictions; the four disclosures.

## Step 2: T then C
T: the copies, map rows and comparison with the pin unmoved, predicted red; C: the pin (both pin files) at 3ee68aaa5;
green on all three workflows.

## Step 3: evidence
Counts on the JVM and the simulator; the comparison and a control seen red; a planted revert: the pin at Forager's
`shared-leaves-revert` (e77d2e683), its named reds on the simulator matching Android's; every existing gate as before
(the one-SQLite gates included). Simulator-checked.
