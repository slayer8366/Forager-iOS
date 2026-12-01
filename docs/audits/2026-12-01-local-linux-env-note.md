# Note for Cedar (planner) and Linden (coder): the local Linux environment, and what it can and cannot check

**Written against:** `app-shared-1` at `0dd776a`; `main` at `d127d66`. Read 2026-12-01. No code was changed. This note is on its own branch, `local-linux-env-note`, for Cedar to file.
**Status:** not in RECORD.md. Cedar files it or not. **Nothing here is simulator-checked.**

## What exists
The owner's Linux desktop can now run CI's Linux steps. `source Labs/iOS/env.sh` sets Temurin 21.0.13+9 (CI's pin), its own
`GRADLE_USER_HOME` and `KONAN_DATA_DIR`, and a clang (21.0.0, from a Swift toolchain). Android's env is separate: source one, not both.
Its parallel-test default does not apply here. Cloud containers do not have any of this.

## Measured on `0dd776a`
| Step | Result | Local time |
|---|---|---|
| `png-region-test.py`; `fetch-shared-controls.sh` | pass | 1s; 4s |
| `:shared` JVM and both iOS compiles, `jvmTest` | pass, 3 of 3, compile-gate and junit-ran pass | 52s |
| `:app` both iOS klibs | pass | 34s |
| `:brouter` both iOS klibs | pass | 12s |
| `:brouter:jvmTest` | 262 of 262 | 25m 1s (CI 39m 29s) |

No compile-error lines. First runs include downloads. The 262 match CI run 46559471547 (`b875956`) test for test; only two report
documents differ between that and `0dd776a`. clang 21 and gcc 13.3 gave equal msun outputs and the build accepted them.

## Not done
- `jvm-production` (`BROUTER_PRODUCTION_RECORD=1`, the two `RoutingEngine*ProductionRecordTest` classes): not run locally.
- `e3Strata`: needs its own JDK (`tools/fetch-temurin.sh`, RECORD -47). Not run.
- Framework link, app bundle, simulator tests: macOS CI only.
- `app-a2-2` and every other branch.

## For the planner
1. **Ask the owner which branch the local clone should be on:** `app-shared-1` or `app-a2-2`. It is on `main`, which has no code.
2. **Possible dispatch, only on the owner's word:** a Compose desktop target for `:app`, to see the shared UI on Linux without waiting for
   CI. It is not iOS (no UIKit, Metal or iOS map view). Verify first: whether MapLibre Compose 0.20.0 supports it. Not checked.
3. **Local test speed, if wanted:** `HintsFormatsLogicTest` is 8m 51s of the 25m, so parallel classes cannot go below that. One class is
   a memory test; do not parallelise without a verify-first dispatch.
4. The Android note of the same date has a finding that may matter here: UI tests that pin an instant but not a zone.

## For the coder
- Local JVM results can be cited as "run locally on Linux, commit X". They do not replace the CI run matched to your pushed commit.
- Use `--no-daemon` as CI does. Confirm the branch head before relying on the table above.
- Not needed on this machine, and not to be set up: Xcode, a macOS VM (Apple's license allows macOS only on Apple computers).
