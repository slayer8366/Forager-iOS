# Dispatch 2026-12-04: step 1's E on iOS: the pin at Forager `pre-main` with ReturnWatch, its tests copied, atomicfu's lock on iOS

For Plumb Ledger, coder. Record: RECORD -293, -294. Rules as in `docs/dispatches/2026-12-03-location-adapter-ios.md`.

## The owner's word
Asked what runs next (2026-12-04): **"E on iOS"** among four chosen.

## What exists
Forager `pre-main` d3149e27e (Forager RECORD -2275) holds `ReturnWatch` behind `ReturnTrail`, with atomicfu 0.28.0's lock,
and `ReturnWatchManyCallersTest` (red without the lock in 20 of 20 JVM runs). This repository's `:shared` build has its own
`shared/build.gradle.kts` and pins atomicfu (check which version; Forager's is 0.28.0).

## Branch
`app-return-watch` from `app-repositories` (H's branch, not yet merged into `app`; it pins 163efcecd). H merges first; then
merge `origin/app` into this branch.

## Build, test-first as before
Both pins at d3149e27e (and the fixture pin, if its file is unchanged there, else say); the `ReturnWatch` tests that test
only moved code copied to `commonTest` (kotlin.test, renames for Kotlin/Native, map rows), the many-caller test included:
on the simulator it needs threads (`kotlin.native.concurrent.Worker` or `newFixedThreadPoolContext`): say what you use and
show it red with the lock removed (a throwaway branch pinned at a Forager plant if one exists, else a local plant here
recorded as such) and green with it; atomicfu's lock on Kotlin/Native: which implementation, whether reentrant. T red, C
green on all three workflows; every existing gate as before. Simulator-checked.
