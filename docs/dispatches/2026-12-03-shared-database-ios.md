# Dispatch 2026-12-03: the shared database on iOS: the pin at Forager's shape B, the framework linking Room, the database opening on the simulator

For Linden Caliper, coder. Record: RECORD -268, -269. Rules as in `docs/dispatches/2026-12-02-shared-third-piece-build-ios.md`.

## What exists
Forager `shared-database` at 7f5e50e50 (`shared` tree c0d9f2cdc15df0e0c5895a0089aacbf5e6d67d87; Forager RECORD -2249): the
database class, 18 entities, 8 DAOs and 21 migrations in Forager's `shared/` `commonMain`, with Room 3.0.3 and KSP for
`jvm`, `iosArm64` and `iosSimulatorArm64`; Forager's CI 47111050380 green; Forager ran the iOS KSP and klib compiles on
Linux but cannot link or run on iOS. Probe B2 here (`probe/b-schema-room3` e7e83eb) showed the same schema on the simulator
from copies. Not yet merged into Forager's `pre-main`: pinning an unmerged commit is allowed as before, with the merge
waiting on the owner.

## Branch
`app-shared-db` from `origin/app` (76ca334 or later; name it). `app` is now the default branch and the only one that
writes CI caches (RECORD -266).

## Step 1: pre-build report, pushed before any change
What this repository's `:shared` build needs to compile the fetched `shared/` now that it carries Room and KSP (this
module's own Gradle file; the reach gate and own-sources gate's view of it; the bundled SQLite driver); what the framework
link needs; what tests to add (the probe's: fresh database hash, `MigrationTestHelper` 4 to 24, Room's own open path; run
on `jvm` and `iosSimulatorArm64` from the shared classes, not copies); your mechanism predictions; the four disclosures.

## Step 2: test-first, as before
T: the tests committed with the pin unmoved, predicted red; C: the pin moved to 7f5e50e50 with any build changes the
report named; green on both jobs; the app workflow's framework and bundle jobs green with Room linked.

## Step 3: evidence
CI by run and job: the hash read from a database created on the simulator, the 21 migrations validated on the simulator
and the JVM; a planted control (the pin at Forager's `shared-database-revert` a71e42e7d) red on the simulator for the
predicted reason; every existing gate as before; the framework's size against `app`'s. All "simulator-checked".

## Rules
As before. If a commit or push is refused, stop and report.
