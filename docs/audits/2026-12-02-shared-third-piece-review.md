# Review: the third shared piece (CivilTwilight with SunCrossing), Forager move and Forager-iOS copies

Reviewer: independent, 2026-12-02. I did not build this. Evidence is git (both clones, fetched) and CI logs and
artifacts read through `gh api`; the builders' reports were read only to know what was claimed. Nothing was built
locally, so every iOS result below is "simulator-checked" (CI on macos-26-arm64), never "checked". Log line numbers
are those of `gh api repos/<repo>/actions/jobs/<id>/logs`.

## Verdict

Nothing blocks the merge on the evidence read. The Android move is exactly what is claimed, the equality and the
planted reds are real, the 15 iOS copies are faithful, the epoch helper is right, the pin and tree are right, and the
comparison can fail on every one of its three tolerances. Five should-fix items follow, the first two about CI that did
not run or has not finished, and the rest about gates that fail open.

## Blocking

None.

## Should-fix

**SF-1. `app.yml` never ran on `app-shared-3`, and the report predicts it did.** `.github/workflows/app.yml` (push
trigger, `branches: [app, app-kotlin, app-a2-1, app-a2-2, app-shared-1, app-shared-2]`) does not list `app-shared-3`,
and has no `workflow_dispatch`. `gh api .../actions/runs?branch=app-shared-3` shows only `shared` and `brouter` runs, none
named `app`, for any commit including C (a7620b7). The pre-build report (section 11.5 item 4, and section 5) says a
pin-only push "runs `app.yml` and `shared.yml` (S1)". S1's gate (`tools/shared-reach.py:176-184`) checks the `paths` list
and never the `branches` list, so it cannot see this. Section 12.2 reports C green on the `shared` run alone and does
not mention the missing app run. Earlier pieces added their branch to this list (the comment lines in `app.yml`).
Effect: the app build (framework link, app bundle, simulator launch) has not been run with the new pin. The merge into
`app` will run it, so the exposure is small (nothing in the app reads `:shared` yet, report 12.5), but the claim "a pin
move runs the app" is false for this branch and the record should say so. Fix: either add the branch in a follow-up
before merge so one app run exists on the final tree, or state in the record that it ran first on `app`. Also consider
making `shared-reach.py` fail if the branch filter excludes the working branch, or has no `workflow_dispatch`.

**SF-2. The `brouter` run on T (46982723815, dddd188) has no conclusion.** Run status is `in_progress` at 23:37Z; jobs
`jvm-production`, `ios-smoke`, `ios-memory` succeeded on attempt 2, and `jvm` (143873726774) restarted at 23:32Z. Attempt 1's
`jvm` job failed on a 429 per the report (not read by the builders, and not re-read by me). T is the last commit that
touched anything brouter does not ignore (`tools/*`, `.github/workflows/shared.yml`), so this is the only brouter evidence
for the branch. C and the report commits are in brouter's `paths-ignore`. Wait for it, or rerun, before merge.

**SF-3. `tools/shared-reach.py` fails open when brouter.yml's ignore list is not in the expected shape.** `push_lists`
(`:142-166`) reads YAML by indent and by `- ` prefix. I took the tree at 2762a98, replaced the block `paths-ignore:` with the
flow form `paths-ignore: ['docs/**', 'shared/src/**']`, and appended `val a = project(":shared")` to `settings.gradle.kts`:
the gate printed `brouter.yml: push paths-ignore lists under shared/: none` and `OK` (`:187-189`, the whole scan sits under
`if ignored:`). The same happens if the key is quoted or indented differently. The gate's purpose is to refuse exactly this
combination. Fix: if `brouter.yml` contains `shared/` in an ignore context the parser did not understand, or the `push`
block was not found at all, FAIL. The controls (`shared-gate-controls.sh`, V1 to V7) do not plant a reshaped workflow.

**SF-4. SF2's lexer (`shared-reach.py:39-127`) has bypasses V1 to V7 do not cover.** Run against the real script, each of
these in a `.gradle.kts` file reports no hit: `projects.`shared`` (backticks, valid Kotlin; `ACCESSOR` at `:30` and
`NAMES_SHARED` at `:28` need `projects` `.` `shared` with nothing between); `project(":${"shared"}")` (a literal nested
in a template is part of the outer literal's text, so `SEGMENT` at `:29` sees `:${"shared"}`, where `shared` is preceded by
a quote); `project(":sha".plus("red"))`; `project(":$s")` with the name built elsewhere other than as a lone literal;
`project("derahs:".reversed())`. Also unread by file type: `.kt` in `buildSrc/` or `build-logic/` (none exist today; `:96`
suffix list is `.kts`, `.gradle`, `.toml` only), `.properties`, and Groovy slashy strings (`/:shared/`). A static lexer cannot
be complete; the honest statement is that SF2 closes the seven named routes and not Gradle's dynamic ones. The docstring
(`:1-22`) and report should say "tripwire for ordinary edits", and the backtick accessor is cheap to add to `ACCESSOR`
(allow an optional backtick) and `.kt` under `buildSrc`/`build-logic` to the file set.

**SF-5. The comparison does not pin its own row count.** `tools/shared-compare.py:41-43` requires `COMPARE-COUNT` to equal
the rows read and be above zero, but the count is printed by `CrossPlatformComparisonTest` itself
(`CrossPlatformComparisonTest.kt`, the `COMPARE-COUNT` line, asserted only against `dates.size * 16 * places.size`). Shrinking the
`dates` or `places` lists keeps every gate green on both sides (`junit-ran`, S6, and the comparison). Both sides must agree
and nothing is lost silently today (768 rows, run 46982823978 job 143828357504 L 1156, L 2005, L 2136), but a one-line
`EXPECTED_ROWS = 768` in the script, or in the workflow, would make a truncated comparison red. Related, lower priority:
nothing records that the 768 rows include crossings and not only nulls; I counted in that log 1152 non-null `next_sunset`
or `next_civil` values and 628 `night=true`, so it does today.

## Notes

**N-1. The move is exactly as claimed.** `git show -M 42bde72ba`: two renames, `similarity 98%` for `CivilTwilight.kt` and
`100%` for `SunCrossing.kt`, from `app/src/main/java/...` to `shared/src/commonMain/kotlin/...`; the one changed line is
`CivilTwilight.kt:65`, `internal fun` to `fun` (1 insertion, 1 deletion). Nothing else in the commit. Parent is the
prediction commit 82ae0842d, which is before the move, as the dispatch required; `2a3af2940` is the baseline. Author and
trailer are as required on all four commits (`git log` bodies). `git rev-parse 42bde72ba:shared` and
`origin/shared-civil-twilight:shared` are both `d59ceb8de2ba2393f8602b5a60a7d8e363c6303a`; `origin/pre-main` is still
`d4475197b`. The head (43fd1ea12) differs from the move only by the report.

**N-2. The Android runs.** Baseline 46965107686 (2a3af2940), move 46969343719 (42bde72ba) and planted 46969349303
(0780f88fe, branch `shared-civil-twilight-revert`) are `workflow_dispatch` runs on those exact SHAs. The move is green only on
attempt 3 (eight jobs success, `gh api .../attempts/3/jobs`); attempts 1 and 2 failed on the Kotlin plugin "was not found"
and a Maven Central 429, both named outside failures with no compile involved, and each was rerun on failed jobs only. I did
not re-derive the 7,679-row equality (the artifacts were not downloaded); I read its description and the planner's check of
the remote. What I did re-read: the planted diff is one line (`CivilTwilight.kt:99`, `+ 5` added into `trueSolarTime`),
not on the real branch; the build job 143785994532 L 2609, 2612, 2615, 2618 names exactly four `FAILED` tests
(`ComputeSundownCountdownUseCaseTest` twice, `SunCrossingTest` twice), L 2621 "7655 tests completed, 4 failed, 24 skipped",
no ` e: ` line; these are the four the prediction (section 10 item 5, written before the move) named, with the same reasons.
The run conclusion `failure` is attempt 2's. The planted change was five minutes not one; the report says why (one minute
sits on the 60 s tolerances) and it is still a single edit, so within the dispatch's "one change".

**N-3. The iOS copies are faithful.** I diffed each of the two test files against Android's at 42bde72ba. Differences, all:
imports (`org.junit` to `kotlin.test`); a header comment; `utc` and `epoch` now call `utcEpochMillis`; message arguments moved
last in every JUnit-style assert (each re-read: `assertEquals(expected, actual, 0.01, message)` and the `assertTrue`,
`assertFalse`, `assertNotNull`, `assertNull` forms); five comma names renamed. No tolerance (`tolerance`, `0.01`, `0.0`,
60 s, 0.6 degree), loop bound, fixture or branch differs. The header says "four name(s)" and "one name(s)": the counts are
right (4 in CivilTwilightTest, 1 in SunCrossingTest) but the wording is clumsy. 15 tests (8 and 7), `shared/test-map.tsv`
lists 26 with the earlier 11, and `android-test-names.py` ran at the pin: "the map's 26 Android names in 4 classes are exactly the
@Test names" (shared-linux 143828356990 L 324).

**N-4. The epoch helper is correct.** `EpochMillis.kt` is Hinnant's `days_from_civil`. I ported it line for line to Python
with C-style truncating division and compared it against `datetime` for every day from 0001-01-01 to 9999-12-31 (3,652,058
days): 0 mismatches, so leap years, the 100 and 400 year rules and pre-1970 are right. The test's literals agree
(`2024-02-29T12:00Z` = 1709208000000, `1969-06-21T12:00Z` = -16718400000, `2026-06-21` = 1782000000000). `hour` and `minute`
are not range-checked; every call site passes calendar values.

**N-5. The comparison can fail, and its tolerances are the owner's.** `shared-compare.py:26-27`: altitude 1e-6 degree
(`<=`, so NaN fails), crossings 1000 ms (`>` fails, so 1000 passes), booleans and null-or-not exact, unknown fields fail,
a row on one side only fails, a missing XML or zero rows fails (`read`, `:30-45`). Matches RECORD -246 ("altitudes within 1e-6
degree, crossing times within 1 s, decisions exactly"). The controls run the real `compare()` against copies of the JVM's
rows with one value planted each (2e-6, 1001 ms, a flipped decision) and a positive control, and they ran in CI
(143828357504 L 2147 to 2153, each refused with one FAIL line naming row and field). Real difference seen: 176 of 768
altitudes differ in bits, largest 1.99e-13 degree, crossings 0 ms apart (L 2136); so the bound has about seven orders of
margin and the crossing bound is not exercised. Limit: the controls prove the script, not that the platforms can
diverge; no run shows it red on real data (the builders say so, 12.5). On the planted revert the comparison is green by
design, because both targets run the same edited body (L 2342); the mapped tests are what go red there.

**N-6. The gating would catch a missing or skipped comparison.** `shared.yml` adds the four classes to `SHARED_CLASSES`;
`junit-ran.py --simulator` fails on missing XML, zero cases, any skip, or `NOT_RUN`; the JVM mode fails on missing XML or
nothing run; `shared-compare.py` fails separately on a missing file. At T (dddd188, run 46982723965) everything is red
for lack of XML (`shared-ios` 143827984182, `e:` lines at L 291 onward, "Unresolved reference 'CivilTwilight'"), which is
the predicted red. The step is `if: ${{ !cancelled() }}`, so an earlier failure does not hide it. One reading hazard
for whoever reads the log: `:shared:checkOwnSources FAILED` and several `FAIL:` lines inside `fetch-shared-mutations` and
the gate controls are the controls' expected reds (shared-linux 143828356990 L 221 to 248, L 1296), each followed by an
`OK: ... was refused`.

**N-7. The pin and tree are right.** `shared/forager.pin` at a7620b7 and at 2762a98: `commit=42bde72bae5e...`,
`tree=d59ceb8de2ba...`, the same tree as Forager's move and head; the comment's run id is the move's 46969343719. C changes
that file only (and the same three lines at 2762a98 as at C). The throwaway `app-shared-3-revert` (ab41dd6) changes only the
pin to 0780f88fe, `tree=050880ab541f...`, which equals `git rev-parse 0780f88fe:shared` in Forager; run 46982826452 failed
with two `SunCrossingTest` cases red on both the JVM and the simulator (shared-ios 143828363045 L 311, 314, 333, 336; "31
tests completed, 2 failed"), as the report says. These are the two Android tests that are copied; the other two Android
reds are in `ComputeSundownCountdownUseCaseTest`, which is not copied, so the iOS copies catch the planted edit through
half of Android's four reds.

**N-8. SF2's seven controls ran.** `shared-gate-controls.sh` positive control and V1 to V7 are in C's `shared-linux` log
(L 1357 to 1553), each "was refused (exit 1)" with the file and line, then "every control of the S1, SF2, S5, S6 and S7
gates behaved" (L 1716). Scope: file-name coverage is every `.kts`, `.gradle`, `.toml` outside the top-level `shared/`, which
includes about 20 probe projects under `docs/audits/`; they pass today, but a future probe under `docs/` that names `:shared`
would fail the gate. Cheap to exclude `docs/`.

**N-9. Stale text carried forward (Forager).** `CivilTwilight.kt:60-63` KDoc still says "`internal` rather than private so the
tests can check it", and `:10` and `:40` say night mode reads this file; the builders name them as follow-ups. The shared
tree is what iOS fetches, so the stale comments are now on both platforms.

**N-10. Coordinates.** The 15 copies carry Android's public city fixtures under the owner's exception (RECORD -246) and are
copied as Android has them. `CrossPlatformComparisonTest.kt` builds its eight places from `rightAngle` fractions "in words"; they are
still numeric coordinates, but none is stated as a number and none is the owner's place that I can tell. `probe-bits.tsv`
(773 lines) holds hex bits with places in words and no coordinates.

**N-11. Who committed.** The builders' report 12 says T, C and the revert were committed by the planner from the coder's
drafts after the coder's own commit was refused; the author on all of them is `slayer8366 <5448109+...>` with the trailer
`Co-Authored-By: Claude <noreply@anthropic.com>` and no model name (`git log c991a11..2762a98`). Read, not a finding.

## What this review did not do

- No local build or test. Nothing on a phone or an iPhone Simulator that I ran; CI only.
- The 7,679-row Android equality and the dex evidence (27 dex files, class move, renamed method, four invoke sites,
  `$stable` loss) were not re-derived; I did not download the APK or XML artifacts. I read the claims and checked the commit,
  the run SHAs, the job conclusions, and the planted run's four reds in the log.
- Brouter attempt 1's 429 on T was not read.
- I did not verify that no other Forager workflow was changed on the branch beyond the diff shown (`git diff --stat
  42bde72ba origin/shared-civil-twilight` lists the report only).
