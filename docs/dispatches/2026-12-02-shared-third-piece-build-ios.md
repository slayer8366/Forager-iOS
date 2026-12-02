# Dispatch 2026-12-02: the third shared piece on iOS, CivilTwilight with SunCrossing: the pin, 15 test copies, the cross-platform comparison

For Linden Caliper, coder. Governing rules: this repository's `CLAUDE.md` and through it Forager's `CLAUDE.md`
(`pre-main`), including its rule on the Restricted Object. Record: RECORD -246 (the owner's choices), -247 (this intent).

## The owner's word, 2026-12-02, verbatim choices

- What moves: **"With SunCrossing (Recommended)"**: `CivilTwilight.kt` and `SunCrossing.kt`, the one `internal` keyword
  removed. Forager's half: Forager dispatch 2026-12-02-02, branch `shared-civil-twilight` (Hazel).
- How the iOS copies compare results: **"Tolerance + decisions (Recommended)"**: altitudes within 1e-6 degree, crossing
  times within 1 s, night/day and other decisions exactly.
- Test places: **"Allow public city fixtures (Recommended)"**: an exception for well-known public reference places in
  test code, copied as Android has them; the owner's own places stay banned.
- Dates: **"Plain epoch arithmetic (Recommended)"**: a date-to-milliseconds helper in the test copies; no new dependency.

## Branch

Continue `app-shared-3` from 37a7eb9 (your report; SF2 at 0c0bd72). If it moved, stop.

## Step 0, now: the outside failure

Run 46958363325's brouter job (jvm, job 143739020610) failed on a Maven Central 429. Rerun the failed jobs of that run
once with `rerun-failed-jobs`; report its result. A second outside failure: name it and go on.

## Step 1, now, before the pin: pre-build report, pushed before any source change

Append to `docs/audits/2026-12-02-shared-third-piece-ios.md` (a new section; nothing above rewritten):
- each premise below, checked at Forager's `pre-main` d4475197b (the tests are not moved, so they read the same there);
- your mechanism prediction for every check in step 3, including which copy fails for the planted revert and why;
- the four disclosure sections.

**Premises, to check and not to trust:**
1. `CivilTwilightTest.kt` has 8 tests, `SunCrossingTest.kt` 7; their names with commas (refused by Kotlin/Native, F1)
   are at `CivilTwilightTest.kt:42`, `:63`, `:75`, `:104` and `SunCrossingTest.kt:164`, and no others.
2. Their JVM-only uses are `java.time` (`LocalDateTime`, `ZoneOffset`, and whatever else you find) and JUnit 4's
   message-first `assertEquals(String, double, double, double)` and `assertTrue(String, boolean)`; list every one.
3. The only exact floating comparison is `CivilTwilightTest.kt:105` (the -6.0 constant), and it stays exact: it compares
   a constant, not a computed result.
4. The fixtures' places are the public cities your report named (London, Tromsø, New York, Seattle, Quito, Sydney,
   Reykjavik, Singapore, Ushuaia); if any fixture is not a well-known public place, stop and tell the planner.

You may write the copies and the epoch helper in this step against a local checkout of Hazel's branch once her move
commit exists, but commit them only in step 2, after the pin.

## Step 2, after the planner sends the pin: the build

The planner sends the commit and `shared/` tree id once Hazel's CI evidence is verified. Do not pin an unverified
commit. Then, test-first as before:
- **T (red):** the test copies and map rows committed with the pin still at the old commit; predicted red (the moved
  files are not in the fetched `commonMain`, so `commonTest` does not compile); shown in CI.
- **C (green):** `shared/forager.pin` moved to the sent commit and tree; the copies compile and pass on `jvm` and
  `iosSimulatorArm64`.

What the copies are:
- `shared/src/commonTest/.../CivilTwilightTest.kt` and `SunCrossingTest.kt`, 15 tests, kotlin.test. Each assertion and
  its tolerance as Android's; JUnit's message-first form reordered to kotlin.test's (`assertEquals(expected, actual,
  absoluteTolerance, message)`); the five comma names renamed with the comma removed and nothing else changed, each
  renaming a row in `shared/test-map.tsv`.
- **Dates:** one small helper in the test source set (`daysFromCivil` style, proleptic Gregorian, UTC) that turns the
  fixtures' date and time into epoch milliseconds; its own test with at least three known instants, including a leap
  day and a date before 1970 if any fixture needs one. No kotlinx-datetime, no new dependency.
- **Places:** the fixtures' coordinates copied exactly as Android has them, under the owner's exception for public
  reference places in test code. This exception covers these copies only; the rule "no coordinates in anything
  committed" otherwise stands, and no place of the owner's is ever committed.
- **The cross-platform comparison** (the owner's "Tolerance + decisions"): a committed `commonTest` that computes, for a
  fixed set of instants and public places (the probe's set is fine), the altitude, `isNight`, and the next and previous
  descending crossings at -0.833 and -6 degrees, and writes them in a stable text form on `jvm` and
  `iosSimulatorArm64`; a CI step compares the two outputs: altitudes within 1e-6 degree, crossing instants within
  1000 ms, every boolean and every null-or-not exactly. Show the comparison can fail: one planted control in the
  comparing script (a value moved past each tolerance and one flipped decision), seen red.

## Step 3: evidence

1. T red and C green in CI on `shared-linux` and `shared-ios`, by run and job, with the test counts read from the XML:
   15 copies plus the helper's and the comparison's tests on each target.
2. The map: every Android test named in `test-map.tsv` exists at the pin (the existing gate).
3. **Planted revert:** on a throwaway branch `app-shared-3-revert` from C, the pin moved to Hazel's
   `shared-civil-twilight-revert` commit (her planted body change); the named copies go red on the simulator, matching
   her Android reds; never merged; leave it and name it.
4. The reach gate (SF2) and S1 to S7 stay green.
5. The probe branch `app-shared-3-probe` is left as is, never merged.

## Step 4: complete the report and stop

Results against each prediction, the four disclosures, and what this does not show (anything on an iPhone; the app's
screens). Then stop and hand back; the planner commissions the independent review.

## Rules

Your own clone. GitHub through `gh api` REST only. No pull request. No merge. No force push. Nothing written to
slayer8366/Forager. Do not edit `RECORD.md` or `CLAUDE.md`. Never loosen a test or a gate. Commits end with exactly
`Co-Authored-By: Claude <noreply@anthropic.com>`, author slayer8366 with the no-reply address. No coordinates in
anything committed except the copied public fixtures above, and no number with four or more decimals in prose. macOS
jobs "not acquired by Runner": rerun once with `rerun-failed-jobs`, then tell the planner the run id and stop waiting on
it. Push after every step. Every iOS result is "simulator-checked". Every claim with file and line, run and job, or
marked unverified.
