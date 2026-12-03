# SF2 closed, then the third shared piece (CivilTwilight) on iOS: report

Dispatch: `docs/dispatches/2026-12-02-shared-third-piece-ios.md` on `records-after-236` (read with `git show
origin/records-after-236:...` on 2026-12-02), under RECORD -241. Branch `app-shared-3`, cut from `origin/app` at
c991a11. Coder session (Linden Caliper), 2026-12-02, working in a clone on the owner's Linux desktop. Every iOS result
in this file is "simulator-checked", never "checked". Local results are "run locally on Linux"; they never stand in for
the CI run matched to a pushed commit.

Part A (SF2) is built. Part B (CivilTwilight) is a report and one throwaway probe branch, `app-shared-3-probe`, never
merged; nothing else of Part B is built.

This is the first report, committed and pushed before any build file or gate changes. Sections 1 and 2 are written
before building; later sections complete the file, and nothing in 1 and 2 is rewritten after building, only corrected
by an appended note.

## The owner's word, as the dispatch quotes it

"Merge when ready, begin the next part"; asked which part, "Third shared piece"; asked which file, "CivilTwilight
(Recommended)". `app-shared-2` was merged into `app` at c991a11 on the first of these words.

## 1. Premises checked (Part A)

- **The base.** After `git fetch origin`, `git rev-parse origin/app` printed c991a117ed6533ecdd55e78960de871bbf832f26,
  whose message is the merge of `app-shared-2` at d4da305. No `app-shared-3` existed on the remote (`git branch -r`
  listed `app-shared-1`, `-1-revert`, `-2`, `-2-revert` only). The branch was cut at c991a11 and pushed before anything
  else. Read.
- **SF2's premise.** `tools/shared-reach.py` at c991a11 reads two build scripts, `brouter/build.gradle.kts` and the root
  `build.gradle.kts` (the `for script in (...)` loop), and matches `NAMES_SHARED = ["']:shared["']|\bprojects\.shared\b`
  per line. Read. So `project(":shared:x")` (the closing quote is not right after `shared`), the two concatenations and
  `files("../shared/...")` cannot match, and nothing in `app/`, `settings.gradle.kts` or `gradle/` is read at all.
  Inferred from the code; the review ran the seven variants
  (`docs/audits/2026-12-01-shared-second-piece-ios-review.md` lines 104 to 107).
- **The seven variants**, as the review names them (line 105 to 106): `project(":shared")`, `project(path = ":shared")`,
  `projects.shared`, `project(":shared:x")`, `project(":" + "shared")`, `project(":sh" + "ared")`, and a file dependency
  on `../shared/build/libs/x.jar`. Read. The dispatch's count, "four of seven" missed, matches. Read.
- **The files the gate must read.** `git ls-files` at c991a11 lists 18 files ending `.kts`, `.gradle` or `.toml`; 17
  are outside `shared/` (the root and `settings.gradle.kts`, `app/`, `brouter/`, `gradle/libs.versions.toml`, and 12 under
  `docs/audits/`: 11 in probe projects and one `mirror.init.gradle.kts`). No `.gradle` file is tracked. Read.
- **The real tree today.** `grep -in shared` over those 17 finds `settings.gradle.kts:23` (a comment), `:24`
  (`include(":shared")`) and `brouter/build.gradle.kts:149` (a comment, "shared by jvmTest and e3Strata"). Read. So
  the real tree must stay green with the `include` line excepted, and a gate that matched the bare word would refuse a
  comment; the gate below does not match bare words.
- **What runs the gate.** `shared.yml`'s push `paths` list `brouter/build.gradle.kts`, `build.gradle.kts`,
  `settings.gradle.kts`, `gradle/**`, but not `app/build.gradle.kts` or the probes' scripts (`shared.yml` lines 11 to
  34). Read. A push changing only `app/build.gradle.kts` does not run the gate today.

## 2. The mechanism prediction (Part A), before building

**T (controls over the gate as it is, expected red).** `tools/shared-gate-controls.sh` gains: a positive control (a
copy of every tracked `*.kts`, `*.gradle`, `*.toml` outside `shared/` plus the two workflows, unplanted, must exit 0 with
the gate's `OK:` line), and seven controls V1 to V7, each planting one variant in its own copy and expecting exit 1
with a FAIL line naming the file. Each variant goes into a file the gate as it is either does not read or reads with a
pattern that misses it, so each can bite:

| Control | Planted text | File |
|---|---|---|
| V1 | `project(":shared")` | `app/build.gradle.kts` |
| V2 | `project(path = ":shared")` | `settings.gradle.kts` |
| V3 | `projects.shared` | a new `brouter/engine-deps.gradle.kts` |
| V4 | `project(":shared:x")` | `brouter/build.gradle.kts` |
| V5 | `project(":" + "shared")` | `brouter/build.gradle.kts` |
| V6 | `project(":sh" +` then `"ared")` on the next line | a new Groovy `gradle/engine.gradle` |
| V7 | `files("../shared/build/libs/x.jar")` | `brouter/build.gradle.kts` |

Predicted at T: the positive control and S1 (a), (b) OK; V1 to V7 each `FAIL: the control 'V..' was not refused` with
the gate's exit 0; the controls step red; the real tree's S1 step green. The macOS job is untouched by the change.

**C (the fix).** The gate walks every file ending `.kts`, `.gradle` or `.toml` under the root, outside the top-level
`shared/` and any `.git`, prints how many it read, and for each:
1. keeps the old per-line test (`["']:shared["']` or `projects.shared`) on every line, comments included, so nothing
   the old gate refused is now accepted;
2. lexes the file (strings in `"`, `"""`, and for `.gradle` and `.toml` also `'`; comments `//`, `/* */`, or `#` in
   TOML), joins string literals separated only by `+` and white space (across lines), and refuses any joined literal
   whose text has `shared` as a whole path or project segment (`(^|[:/\\])shared($|[:/\\])`);
3. refuses `projects.shared` in code with white space around the dot.
The one exception is a line of the root `settings.gradle.kts` that is exactly `include(":shared")`. A file it cannot
lex (an unterminated string or comment) is a FAIL, never skipped. `shared.yml`'s paths gain `**/*.kts`, `**/*.gradle`
and `**/*.toml`, so a change to any file the gate reads runs it.

Predicted at C: V1 to V7 each `OK: the control ... was refused (exit 1)` with a FAIL line naming its file and line;
the positive control OK; the real tree green with the count of files read equal to `git ls-files`' 17. Not covered,
said now: a project path built from a variable whose literal is not `shared` alone or a segment (for example
`"sha" + x`), string templates (`":${n}"` with `n` set elsewhere is caught only through `n`'s own literal), and
configuration-time reads of the pin.

## 3. Part A: what was built and what CI shows

Commits on `app-shared-3`: c35fa93 (this report's sections 1 and 2), 255faab (T, the controls), 0c0bd72 (C, the fix).
Line numbers below are lines of the job log as `gh api .../actions/jobs/<id>/logs` returns it.

**T, 255faab: `shared` run 46957573271, job `shared-linux` 143736097614, failure, red as predicted.** The step "the
controls of the S1, S5, S6 and S7 gates" is the only failed step. Read:
- real tree, step 6: L 265 `OK: a push changing only shared/** runs app.yml; ... the engine's build does not name :shared`;
- positive control: L 467 `OK: the SF2 positive control: the unplanted copy passed (exit 0)`;
- V1 to V7, each its own red line: L 475 `FAIL: the control 'V1' was not refused as it must be (exit 0; expected a FAIL
  line naming app/build.gradle.kts and :shared)`; L 483 V2 (`settings.gradle.kts`); L 491 V3
  (`brouter/engine-deps.gradle.kts`); L 499 V4, L 507 V5 and L 523 V7 (`brouter/build.gradle.kts`); L 515 V6
  (`gradle/engine.gradle`); each "exit 0";
- every other control OK (S1 (a) and (b), S5 (a) and (b), S6's three, S7's two), then L 611 `FAIL: the gates' controls`.
That matches section 2's prediction line for line; no control failed for a reason other than its own.

**C, 0c0bd72: `shared` run 46958363115, job `shared-linux` 143739022227, success.** Read:
- real tree, step 6: L 263 `build files read (every .kts, .gradle and .toml outside shared/): 17`, the count
  `git ls-files` gives (section 1); L 281 `OK: ... no build file outside shared/ names :shared`;
- positive control: L 533 OK;
- V1 to V7, each refused with exit 1 and a FAIL line naming its file and line: L 558 V1 `app/build.gradle.kts:30`; L 583
  V2 `settings.gradle.kts:26`; L 609 V3 `brouter/engine-deps.gradle.kts:2`; L 633 V4 `brouter/build.gradle.kts:213
  ... (literal ':shared:x')`; L 657 V5 `... (literal ':shared')`, the two literals joined; L 682 V6
  `gradle/engine.gradle:2 ... (literal ':shared')`, joined across the line break; L 706 V7 `... (literal
  '../shared/build/libs/x.jar')`. The copies read 17 files, or 18 where the variant adds one (L 588, 662);
- L 794 `OK: every control of the S1, SF2, S5, S6 and S7 gates behaved`.
- How each was caught: V1 to V3 by the old per-line test, now that their files are read; V4 to V7 by the lexed literal
  test, which the old gate did not have. Read from the `(line)` and `(literal ...)` tags in the FAIL lines.

The macOS job of each run (`shared-ios`) is outside Part A's change (no step reads `shared-reach.py`); its result is in
section 9.

Run locally on Linux before pushing (not evidence, for the record): the same seven red at T and refused at C; a file
with an unterminated string is a `FAIL: ... could not be read as a build file`; a bare `"shared"` literal (for a
`project(":$n")` built from a variable) is refused.

## 4. Part B: premises checked

- **Forager's base.** After `git fetch origin` in the reading clone, `origin/pre-main` is
  d4475197b0e5378d0dcba12d112cf9f28a863bd2 (the merge of PR #518, NavigationWords). Every Forager file below is read at
  that commit with `git show d4475197b:<path>`. Read.
- **The Forager report does not exist yet.** `origin/shared-civil-twilight` is d4475197b itself (`git rev-parse`), with
  no commit on it (`git log origin/pre-main..origin/shared-civil-twilight` prints nothing). So there is no "Forager
  report's what moves options" to read. The options below are the ones Forager's dispatch 2026-12-02-01 asks its report
  to lay out (`prompts/preserved/2026-12-02-01-shared-civil-twilight-prebuild.md` on Forager's `records-after-173`,
  section "The pre-build report"): (a) `CivilTwilight.kt` alone with `sunAltitudeDegrees` made public, (b) with the
  callers that can move unchanged, (c) any other shape. Read. When Forager's report lands, this section is to be
  re-read against it; a shape it adds is not covered here.
- **`CivilTwilight.kt`** (124 lines): imports `kotlin.math` `acos`, `asin`, `cos`, `sin`, `tan` only (lines 3 to 7);
  `internal fun sunAltitudeDegrees` (65); `isNight` compares it with `<=` against `NIGHT_ALTITUDE_DEGREES` (54, 55);
  names no other project file. Read.
- **Its callers in `app/src/main`** (`git grep CivilTwilight`): `SunCrossing.kt:154` (`isAbove`, `>`),
  `ComputeSundownCountdownUseCase.kt:79` and `SundownLine.kt:126` (both call `sunAltitudeDegrees`), plus
  `NIGHT_ALTITUDE_DEGREES` at `ComputeSundownCountdownUseCase.kt:60` and `SundownLine.kt:119`. `SunCrossing.kt` (176
  lines) has no import line. `ComputeSundownCountdownUseCase.kt` (97 lines) and `SundownLine.kt` (168 lines) import
  `domain.model.LatLng` and `domain.model.SundownCountdown` (lines 3, 4 of each); those two files have no import line
  (13 and 78 lines); 156 files in `app/src/main` name `domain.model.LatLng` (`git grep -l`, a name match). Read.
- **Forager's `shared/`** at d4475197b holds `build.gradle.kts`, `NavigationWords.kt`, `SoilMoistureScale.kt`; its build
  says "No tests live here: the Android tests of what moves stay in `:app` by name" (`shared/build.gradle.kts` lines 14
  and 15). Read.
- **This repository's `:shared`**: the fetched folder is `commonMain`'s source folder and this repository's own tests
  are `commonTest` of the same module (`shared/build.gradle.kts`, the `sourceSets` block). Read.

## 5. What the iOS side would need, per option

Common to every option (read from this repository's files at c991a11; the work itself inferred):
- **Pin.** `shared/forager.pin`: `commit=` the Forager commit that moves the file(s), once Forager's CI has run on it,
  and `tree=` git's id of its `shared/`. A push changing only the pin runs `app.yml` and `shared.yml` (S1).
- **Test copies** in `shared/src/commonTest/kotlin/com/zynergylabs/forager/app/domain/`, as `kotlin.test`.
- **Map rows** in `shared/test-map.tsv`, one per Android test; the class added to `SHARED_CLASSES` in `shared.yml`
  (the env block); the S5 gate reads the Android names at the pin by itself.
- **Visibility does not bind here.** This repository's copies compile in the same module as the fetched `commonMain`,
  so an `internal` `sunAltitudeDegrees` is visible to them whichever way Forager rules. Option (a)'s `public` change
  is needed by Forager's `:app`, not by this side. Inferred from Kotlin's rule that a module's tests see its
  `internal`s; not compiled here.
- **Beyond the import swap, the copies need argument reordering.** The previous two copies changed imports only
  (`docs/audits/2026-12-01-shared-second-piece-ios-review.md`, section 3). These two tests use JUnit's message-first
  forms, which `kotlin.test` puts last: `assertTrue("...", cond)` (CivilTwilightTest 47, 54, 66, 67, 91, 92, 120),
  `assertFalse("...", cond)` (53, 78, 113), `assertEquals("...", expected, actual, delta)` (SunCrossingTest 90 to
  93), `assertNotNull("...", x)` (88, 107, 159), `assertNull("...", x)` (118, 126), `assertTrue("...", cond)` (SunCrossingTest 76, 108, 175, 177). Each is a compile error until
  reordered (`kotlin.test`'s `assertTrue(actual: Boolean, message: String?)`), so a missed one cannot pass silently.
  The three-argument `assertEquals(expected, actual, tolerance)` (CivilTwilightTest 35, 38, 46, 100, 105) has the same
  positional order in both. Read for the JUnit side; the `kotlin.test` signatures inferred from its API, not compiled.
- **Coordinates.** Both Android tests hold place coordinates as numbers (CivilTwilightTest 24, 25; SunCrossingTest 33
  to 48, 114, 115). This dispatch's rule is "No coordinates in anything committed". A copy that keeps every assertion
  unchanged, as the previous copies did, commits them. **That is a conflict for the planner, not mine to resolve.**
  Options, none chosen: an exception for verbatim test copies; copies with the rows changed (then they are not the
  same tests, and S6 compares names only); or copies made at build time from the Android file at the pin and never
  committed (a new kind of fetch, with its own gates).

**(a) `CivilTwilight.kt` alone.** Pin as above. Copy `CivilTwilightTest` only: 8 tests, 4 renamed for F1 (below), 8 map
rows, one class in `SHARED_CLASSES`. `SunCrossingTest` cannot be copied: `SunCrossing` stays in Forager's `:app`, so it
is not in the fetched tree and a copy would not compile here unless `SunCrossing.kt` were copied too, which is not the
pinned code. So the one assertion that checks `sunAltitudeDegrees` at a computed crossing (SunCrossingTest 89 to 93)
does not run on iOS. Inferred.

**(b) `CivilTwilight.kt` with the callers that can move unchanged.** `SunCrossing.kt` has no imports and names only
`CivilTwilight` (154) and its own constants, so it can move unchanged with it; its `internal` call is then inside one
module. Read for the imports; "unchanged" is inferred. `ComputeSundownCountdownUseCase.kt` and `SundownLine.kt` need
`LatLng` and `SundownCountdown`, which 156 main files import; moving the models keeps the package and so the imports,
but is a far larger move (inferred). iOS for `CivilTwilight` and `SunCrossing`: pin; both copies, 15 tests, 5 renamed (4 and 1),
15 map rows, two classes in `SHARED_CLASSES`. If the two use-case files and the models move too,
`ComputeSundownCountdownUseCaseTest` (10 tests; `java.time` at 142, 143) and `SundownLineTest` (12 tests) would need
copies as well; their names were not checked against F1 and their bodies not read. Could not determine their cost here.

**(c) Another shape found.** No Forager move at all for the iOS side's first look: the probe of section 7, kept as a
throwaway, already runs Forager's `CivilTwilight.kt` (byte for byte, as a test source) on the simulator. It measures
the comparison question without a pin move; it is not a share, and it puts a copy of a main file in a test folder. Its
cost is what this dispatch spent on it. Named so the planner can weigh it, not proposed.

## 6. The two tests: JVM-only APIs, replacements, names refused

**JVM-only uses** (read at d4475197b):

| File, line | Use | Replacement in `commonTest` |
|---|---|---|
| CivilTwilightTest 3 to 6 | `org.junit.Assert.assertEquals`, `assertFalse`, `assertTrue`, `org.junit.Test` | `kotlin.test`, with the reordering of section 5 |
| CivilTwilightTest 7, 8, 21, 22 | `java.time.LocalDateTime`, `ZoneOffset`; `utc()` = `LocalDateTime.of(...).toInstant(ZoneOffset.UTC).toEpochMilli()`, called at 34, 37, 44, 47, 53, 54, 65, 71, 80, 89, 90, 99, 110 | either of the two below |
| SunCrossingTest 4 to 8 | `org.junit.Assert.assertEquals`, `assertNotNull`, `assertNull`, `assertTrue`, `org.junit.Test` | `kotlin.test`, reordered |
| SunCrossingTest 180 to 184 | `java.time.LocalDate.of(...).atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()`, fully qualified (no import line), called at 117, 125 | either of the two below |

`kotlin.math.abs` (SunCrossingTest 3; CivilTwilightTest 92) is common. Nothing else JVM-only was found in either file.

- **kotlinx-datetime, a new dependency.** Version **0.8.0**, the newest plain release on Maven Central
  (`maven-metadata.xml`: `<release>` is `0.8.0-0.6.x-compat`, a compatibility build; `0.8.0` is the last plain
  version listed). Its POM depends on `kotlin-stdlib` 2.1.20, and an `iossimulatorarm64` artifact exists for 0.8.0 (HTTP
  200). Read. It would be a `commonTest`-only entry in `gradle/libs.versions.toml`, exact version. `utc()` becomes
  `LocalDateTime(y, m, d, h, min).toInstant(TimeZone.UTC).toEpochMilliseconds()`. Inferred from its API; not compiled
  against Kotlin 2.4.21 here. Whether 0.8.0 is right for the owner to add is the owner's call.
- **Plain epoch arithmetic, no dependency.** Days from the civil date (Hinnant's `days_from_civil`) times 86,400,000
  plus hours and minutes. The probe (section 7) uses exactly this and asserts it on both targets (2000-01-01 is day
  10957; 1969-12-31 is day -1), so it covers the pre-epoch instant CivilTwilightTest 99 needs. Its result on the JVM and
  the simulator is in section 7.

**Names Kotlin/Native refuses (F1:** `, ( ) % & ? # * @ $ | ~ {` refused, per
`docs/audits/2026-12-01-shared-second-piece-ios.md` line 521). A script over the backticked `@Test` names:

| File | Tests | Refused | Which (line), the character |
|---|---|---|---|
| CivilTwilightTest | 8 | 4 | 42 "the sun is below the horizon at London midnight in midsummer, but not by much"; 63 "Tromso in polar night is not night mode at midday, though the sun never rises"; 75 "Tromso in polar day is never night, including at local midnight"; 104 "the threshold is civil twilight, not sunset"; all a comma |
| SunCrossingTest | 7 | 1 | 164 "sunset at zero degrees would be measurably earlier, which is why it is not zero"; a comma |

Read. Each would be renamed as before, the commas dropped and nothing else; "the window's" (147) holds `'`, accepted.

## 7. The comparison question

**Which assertions compare floating results exactly.** None compares a trig-derived `Double` for equality.
- Exact, but on a constant: CivilTwilightTest 105, `assertEquals(-6.0, NIGHT_ALTITUDE_DEGREES, 0.0)`.
- With a tolerance: 0.6 degrees (CivilTwilightTest 35, 38, 46, 100); 0.01 degrees (SunCrossingTest 92); 60,000 ms
  (SunCrossingTest 72, 160).
- Threshold decisions on a computed altitude, exact at the boundary: `isNight`'s `<=` (CivilTwilight.kt 55), asserted
  at CivilTwilightTest 47, 53, 54, 71, 80, 115; strict comparisons at 66, 69, 91, 92 and the selector at 112; and
  `SunCrossing`'s `>` (SunCrossing.kt 154), which steers the bisection whose returned millisecond is asserted at
  SunCrossingTest 108 (`dusk > sunset`), 175, 177 and the null checks (118 to 131, 139 to 143, 159).
Read. Inferred: a last-bit difference can change one of these only when the altitude lies within that difference of
the threshold; at a bisection step that moves the returned instant by at most the step, inside the 60 s tolerance.

**What Phase 1's finding H says** (`docs/audits/2026-10-28-brouter-port-verify.md`, read):
- The probe ran on HotSpot, Kotlin/Native `linuxX64` and `linuxArm64` under qemu, never on iOS (part 6, lines 1302 to
  1327). Differences (1330 to 1336): `cos` 8 of 1,800 table rows JVM against `linuxX64`, 3 against `linuxArm64`;
  `atan2` 50,215 and 50,150 of 299,974; `exp`, `sin`, `cos` together 64 and 53 of 27,601. The cause it names:
  "Kotlin/Native's `cos` is a direct call to C's `cos`" (1333). The JVM is not one answer either: `Math.cos` and
  `StrictMath.cos` differ at 60 of 1,800 rows (1344, 1345).
- For iOS: a Linux run "cannot stand for `cos`, `sin`, `exp` and `atan2`. On iOS these are Apple's C library" (1391,
  1392); whether the simulator equals a phone "could not be determined" (1394).
- **H never measured `tan`, `acos` or `asin`,** and its `sin` figure is pooled with `exp` and `cos` (1335). The sharing
  proposal's "whose last bits can differ between the JVM and iOS (Phase 1, H)" for all five (proposal lines 404 to 406)
  widens H past what it measured. Inferred from the two texts.

**What the brouter port's msun work says** (read):
- The port does not use `kotlin.math` `cos` or `atan2`: it ships its own Kotlin ports of bionic's FreeBSD msun,
  `brouter/src/commonMain/.../msun/MsunCos.kt` and `MsunAtan2.kt`, built against a C reference by
  `tools/msun-ref/build-ref.sh`. `MsunCosTableTest` asserts the port's `cos` against bionic's C bit for bit at 1,800
  rows, no tolerance (lines 6 to 26); `MsunAtan2PairsTest` asserts a SHA-256 over 299,974 pairs. Both passed on the
  iOS simulator (`docs/audits/2026-11-12-brouter-port-step10/ios-smoke-run3-43170250016.txt` lines 7, 8;
  simulator-checked).
- So that work shows the **port's own** `cos` and `atan2` agree bit for bit across the JVM and the simulator. It says
  nothing about `kotlin.math`'s, which is what `CivilTwilight.kt` calls. `sin` (except the private kernel inside
  `cos`), `tan`, `acos` and `asin` were never ported, and no committed run compares them between the JVM and
  Kotlin/Native on iOS. `grep` finds no `kotlin.math` trig in `brouter/src/commonMain` (only `exp` in `StdPath.kt`).
- **Can a probe measure it now? Yes**, and it did: section 8.

## 8. The probe (throwaway branch `app-shared-3-probe`, 79fbb91, never merged)

**What it is.** One commit on c991a11, two files in `shared/src/commonTest/kotlin/com/zynergylabs/forager/app/domain/`:
`CivilTwilight.kt`, Forager's file at d4475197b byte for byte (git blob 0f4883859, the same id `git rev-parse
d4475197b:app/src/main/.../CivilTwilight.kt` prints), and `CivilTwilightProbeTest.kt`, which prints the raw bits of
`sunAltitudeDegrees` and `isNight` for 6 dates (the four 2026 equinoxes and solstices, 1969-06-21, 2000-01-01), 16
instants each (every 90 minutes from UTC midnight) and 8 places given in words and built from a right angle (the
equator at the prime meridian and a quarter turn east; a third, a half and two thirds of the way to the north pole at
various longitudes; halfway to the south pole; both poles): 768 lines. Instants come from plain epoch arithmetic, which
the test asserts on both targets. `shared.yml` ran unchanged; the JUnit XML it prints carries each line in
`<system-out>`, on the simulator too. Read.

**Runs.** `shared` run 46958286395: job `shared-ios` 143738737931, success (macos-26-arm64, L 17; Temurin 21.0.13
aarch64, L 173; Xcode 26.0.1, L 177): `CivilTwilightProbeTest: tests 1, failures 0` on the JVM (L 349) and on the
simulator (L 1155), `PROBE-COUNT|768` on each (L 1126, 1932); simulator-checked. Job `shared-linux` failed at attempt 1
on Maven Central's 429 at plugin resolution, before any compile (143738738518); rerun once with `rerun-failed-jobs`,
attempt 2 job 143756445503 success, `PROBE-COUNT|768` (L 1169), every gate and control OK.

**The figures side by side**, raw bits in hex for all 768: `docs/audits/2026-12-02-shared-third-piece-ios/probe-bits.tsv`
(Linux x64 JVM, macOS arm64 JVM, simulator). Counted by a script over the three logs:

| Pair | Results with different bits, of 768 | Largest difference |
|---|---|---|
| JVM (arm64) against simulator | 176 | 14 units in the last place of 90 degrees (each 2^-46 degree), under 2 × 10^-13 degree |
| JVM (x64) against simulator | 162 | 8 such units |
| JVM (x64) against JVM (arm64) | 53 | 14 such units |

- All three agree bit for bit on 574 of 768. `isNight` agrees on all 768 (314 night).
- Every difference is a whole number of units of 2^-46 degree or half of one, whatever the altitude's size, so the
  difference arises before the last step `90.0 - acos(...).deg` (CivilTwilight.kt 107), whose result is spaced that
  finely. Inferred from the counts; which of the five functions differs was not isolated.
- Four sample rows (all `jvm_arm64` against `simulator`; the TSV has them all): 2026-03-20 minute 0, the
  equator a quarter turn east, `bffe52a19cc8c880` against `bffe52a19cc8c840`; 2026-06-21 minute 720, the equator a
  quarter turn east, `3fdac7b57fbc1200` against `3fdac7b57fbc1300`; 2026-09-22 minute 1080, the equator a quarter turn
  east, `c0560a3e0715640c` against `c0560a3e071563fe` (the 14-unit one); 2026-03-20 minute 0, the equator at the prime
  meridian, `c05605bb52325026` on all three.

**What it shows and does not.** `kotlin.math` trig on Kotlin/Native on the simulator and on the JVM give different last
bits for `sunAltitudeDegrees` in about a fifth of cases, and two JVMs on two CPUs disagree with each other too, as H
found for `cos` on Linux. Simulator-checked; whether a phone gives the simulator's bits is not determined (H, line 1394,
still stands). The size is many orders below every tolerance in the two tests (0.6 and 0.01 degrees). No sampled altitude
was near the `isNight` threshold (the closest was about 0.27 degrees away), so the probe says nothing about a threshold
flip; at this size one needs an altitude within about 2 × 10^-13 degree of -6, inferred. So "exact equality" of
floating results across platforms would fail today on this sample; a stated tolerance or a comparison of derived
decisions would pass on it. Which to use is the owner's call (section 7 of Forager's dispatch); not chosen here.

## 9. Other runs on these commits

- T's `shared-ios` (143736097258, run 46957573271) was still queued, never acquired, 30 minutes after it was created,
  while later runs' macOS jobs ran. Not rerun (nothing failed to rerun) and not waited on; it carries no Part A evidence.
- C's `shared-ios` (143739021283): success; simulator-checked. So C's run 46958363115 is green on both jobs.
- `brouter` runs on T (46957573287) and C (46958363325) started because `tools/` changed. Job `jvm-production` on T
  (143736098671, L 203) and `jvm` on C (143739020610, L 198) failed on Maven Central's 429 at plugin resolution, before any
  task. Not rerun; reported. Their other jobs had not finished when this was written.

## 10. Disclosures

**Confirmed against inferred.**
- Confirmed from CI: T red with V1 to V7 each its own FAIL line and every other control OK; C green with all seven
  refused and the real tree read at 17 files; the probe's figures and counts on both JVMs and the simulator
  (simulator-checked).
- Read: every line citation above, in this repository at c991a11 and in Forager at d4475197b.
- Inferred: that internal visibility does not bind the iOS copies; the `kotlin.test` reordering signatures; the
  kotlinx-datetime call shape; that the trig differences arise before line 107; what a threshold flip would need.

**Could not determine.**
- Forager's own report: it does not exist yet, so the options here are its dispatch's, not its findings.
- Whether a phone gives the simulator's bits; which of the five functions accounts for the differences.
- kotlinx-datetime 0.8.0 with Kotlin 2.4.21 (not compiled).
- The F1 names and bodies of `ComputeSundownCountdownUseCaseTest` and `SundownLineTest`.

**Premises that were wrong.**
- "The Forager report's 'what moves' options": there is no Forager report yet (`shared-civil-twilight` has no commit
  past d4475197b).
- The sharing proposal's attribution of last-bit differences in all five functions to Phase 1's H: H measured `cos`,
  `atan2`, and `exp`, `sin`, `cos` pooled, on Linux only. The probe now shows differences in the composite on the
  simulator; it does not attribute them per function.
- Part A's premises held: four of seven missed, the gate reading two scripts.

**Decided beyond the dispatch's words.**
- The gate keeps the old per-line test on every file, comments included, so it refuses everything it did before; and it
  refuses a bare `"shared"` literal, which catches a variable later spliced into a project path. A comment holding
  `":shared"` in quotes in any build file would now turn it red.
- The gate reads every build file under the root, probe projects under `docs/` included; the day `:app` depends on
  `:shared`, it turns red while `brouter.yml` ignores parts of `shared/`, as the dispatch's "every" implies.
- `shared.yml` now runs on `**/*.kts`, `**/*.gradle` and `**/*.toml`, so a change to any file the gate reads runs it.
- Each variant was planted in a different file, to show the newly read files; two of the seven (V3, V6) go in new files.
- The probe copies Forager's `CivilTwilight.kt` into a test folder (no pin holds it); its places are fractions of a
  right angle in words, my reading of "places written in words" under the rule on coordinates.
- The probe's Linux job was rerun once on a 429; the rule names macOS jobs only.
- The coordinates in both Android tests against this dispatch's rule (section 5) are raised, not resolved.

## 11. The build, pre-build report (dispatch `2026-12-02-shared-third-piece-build-ios.md`, step 1)

Dispatch read with `git show origin/records-after-236:docs/dispatches/2026-12-02-shared-third-piece-build-ios.md` on
2026-12-02, under RECORD -246 (the owner's four choices) and -247 (this intent). Branch `app-shared-3` at 37a7eb9 when
this section was written, as the dispatch requires. Written before any source change, before the pin moves, and before
Forager's move commit exists: after `git fetch origin` in the reading clone, `origin/shared-civil-twilight` is
2a3af2940 (Hazel's pre-build report on d4475197b), with no move commit on it. Sections 1 to 10 are not rewritten; where
this section corrects one, it says so.

### 11.1 Step 0: the outside failure

Run 46958363325 (`brouter`, on 0c0bd72): job `jvm` 143739020610 failed on Maven Central's 429 (section 9). When this
section was written the run was not finished (`ios-smoke` and `ios-memory` in progress, `jvm-production` success), so
`rerun-failed-jobs` could not be sent yet; it is sent once, when the run completes, and its result is appended as 11.6.

### 11.2 The premises, checked at Forager `pre-main` d4475197b

Read with `git show d4475197b:app/src/test/java/com/zynergylabs/forager/app/domain/<file>`. The two test files are the
same at the current pin 24fca83 (`git diff --stat 24fca83 d4475197b` on each prints nothing), which matters for T (11.4).

1. **Counts and comma names: holds.** `CivilTwilightTest.kt`: 8 `@Test` (29, 42, 51, 63, 75, 86, 96, 104);
   `SunCrossingTest.kt`: 7 (54, 80, 98, 113, 135, 147, 164). A script over the backticked names, with F1's refused set
   (`, ( ) % & ? # * @ $ | ~ {`, section 6), finds exactly `CivilTwilightTest.kt:42`, `:63`, `:75`, `:104` and
   `SunCrossingTest.kt:164`, each a comma and nothing else. The apostrophe in "the window's" (147) is accepted (F1).
   Read.
2. **JVM-only uses: holds, and the list is longer than the premise's.** Every one:
   - `java.time`: `CivilTwilightTest.kt:7`, `:8` (imports `LocalDateTime`, `ZoneOffset`), used only in `utc()` at `:22`
     (`LocalDateTime.of(...).toInstant(ZoneOffset.UTC).toEpochMilli()`); `SunCrossingTest.kt:181` to `:184`,
     `java.time.LocalDate.of(...).atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()`, fully qualified
     with no import, so a search of the imports alone misses it. `LocalDate` and `atStartOfDay` are not in the premise.
   - JUnit 4 imports and `@Test`: `CivilTwilightTest.kt:3` to `:6`; `SunCrossingTest.kt:4` to `:8`.
   - Message-first forms, each needing the message moved last: `assertTrue(String, Boolean)` at CivilTwilightTest 47,
     54, 66, 67, 91, 92, 120 and SunCrossingTest 76, 108, 175, 177; **`assertFalse(String, Boolean)`** at
     CivilTwilightTest 53, 78, 113; **`assertNotNull(String, Any?)`** at SunCrossingTest 88, 107, 159;
     **`assertNull(String, Any?)`** at SunCrossingTest 118, 126; `assertEquals(String, Double, Double, Double)` at
     SunCrossingTest 90 to 93 only. The three in bold are not in the premise; section 5 listed them.
   - Same order in both libraries, no change: `assertEquals(Double, Double, Double)` at CivilTwilightTest 35, 38, 46,
     100, 105; `assertFalse(Boolean)` at 71; `assertTrue(Boolean)` at SunCrossingTest 160; `assertNull(Any?)` at 139.
   - Common already: `kotlin.math.abs` (SunCrossingTest 3; CivilTwilightTest 92), `Long`/`Double` `mod` in the code
     under test. Read.
3. **The only exact floating comparison: holds.** `CivilTwilightTest.kt:105`, `assertEquals(-6.0,
   CivilTwilight.NIGHT_ALTITUDE_DEGREES, 0.0)`, against `const val NIGHT_ALTITUDE_DEGREES: Double = -6.0`
   (`CivilTwilight.kt:51`). Every other `assertEquals` on a `Double` has a tolerance (0.6 degree, CivilTwilightTest
   26; 0.01 degree, SunCrossingTest 92); the other comparisons are inequalities (`<`, `>`, `<=`) or `Long` compares.
   Read.
4. **The fixtures' places: does not hold as stated. For the planner.** The nine cities hold: London
   (CivilTwilightTest 24; SunCrossingTest 33, 34), Tromsø (CivilTwilightTest 25; SunCrossingTest 114, 115), New York,
   Seattle, Quito, Sydney, Reykjavik, Singapore, Ushuaia (SunCrossingTest 35 to 48), each with the values commonly
   published for the city's centre. But **`CivilTwilightTest.kt:89` and `:90` hold two more fixtures that are not
   cities**: points on the equator, one on the prime meridian and one a quarter turn east, written as round numbers in
   the call. They are no one's place (open sea, the same two the probe used in words, section 8), and they reveal
   nothing about the owner; but they are not "well-known public places" in the owner's words ("Allow public city
   fixtures"), and the dispatch says to stop and tell the planner if any fixture is not one. **So step 2 waits for the
   planner's word on these two lines as well as on the pin.** Options, none chosen: read the owner's exception as
   covering them (they are reference places copied as Android has them); or ask the owner. Correction to section 5,
   which listed the coordinates at CivilTwilightTest 24, 25 and SunCrossingTest 33 to 48, 114, 115 and missed 89 and 90.

None of the four changes the shape of the work: the copies, the helper and the comparison are as the dispatch says.
Premise 4 changes only whether two lines may be committed as they are.

### 11.3 What the move must deliver for the copies (to check at the pin, step 2)

- `shared/src/commonMain/kotlin/com/zynergylabs/forager/app/domain/CivilTwilight.kt` and `SunCrossing.kt` in the
  fetched tree, package unchanged, `sunAltitudeDegrees` public (Forager dispatch 2026-12-02-02, step 2). Visibility
  does not bind here (section 5), so the copies compile whether or not the keyword went.
- `CivilTwilightTest.kt` and `SunCrossingTest.kt` still in Forager's `app/src/test` at the pin with the same 15 names,
  so S5 reads them there. To check with `git show <pin>:<path>`, not assumed.

### 11.4 Predictions for step 2 (T and C)

**T, the copies committed, the pin at 24fca83.** What T holds: the two copies (15 tests, the five renamed), the epoch
helper and its test, the comparison test, 15 rows in `shared/test-map.tsv`, the new classes in `SHARED_CLASSES`, and
the comparing step and its script in `shared.yml`.
- `shared-linux`: the fetch's controls and mutations OK (the pin is unchanged); the reach gate OK; **S5 OK**, because
  both Android files exist with the same 15 names at 24fca83 (11.2). The Gradle step fails at
  `:shared:compileTestKotlinJvm` with `e:` lines "Unresolved reference 'CivilTwilight'" and "'SunCrossing'" in the
  copies and the comparison: neither file is in the fetched `commonMain` at 24fca83. The helper's own file compiles but
  shares the failed task, so no test runs: the compile gate is red (the `e:` lines), and `junit-ran.py` is red for every
  class, the two earlier pieces' included, since `jvmTest` never ran. S3's control and the gate controls: expected OK
  (they read their own copies); not certain for the S7 control, which reads `build/shared-linux.log`. Inferred.
- `shared-ios`: the same compile failure in its Gradle step (the JVM test compile or the simulator test compile,
  whichever Gradle reaches first; without `--continue` the second may not run, so the log may hold only one target's
  `e:` lines); every later gate red for lack of XML; the comparing step red for lack of output. Inferred.

**C, the pin moved to the sent commit and tree.**
- Both jobs green. Per target (`jvm` on Linux, `jvm` and `iosSimulatorArm64` on macOS), from the XML:
  `CivilTwilightTest` 8, `SunCrossingTest` 7, the helper's test class at least 3 (2000-01-01 midnight, 946684800000;
  the leap day 2024-02-29 noon, 1709208000000; 1969-06-21 noon, -16718400000, the pre-1970 instant
  CivilTwilightTest 99 needs), the comparison 1, and the earlier 3 and 8: 30 or more on each, no failure, no skip.
  Simulator-checked for the simulator column.
- The copies pass on both targets because every assertion's margin dwarfs the measured platform difference: the probe
  (section 8) found at most 14 units of 2^-46 degree, under 2 × 10^-13 degree, against tolerances of 0.6 and 0.01
  degree; the sunset references' worst offset is 13 s against 60 s (below). Inferred from the probe and the local
  figure.
- **The comparison.** It prints, for the probe's 6 dates × 16 instants × 8 places (the places as fractions of a right
  angle, as in the probe, so it commits no coordinates), the altitude as raw bits in hex (not `Double.toString`, whose
  text can differ between Kotlin/JVM and Kotlin/Native), `isNight`, and the next and previous descending crossing at
  -0.833 and -6 degrees within a day, as a millisecond or `null`. Both outputs come from the `shared-ios` job (its JVM
  and the simulator), so no artifact crosses jobs. Predicted: every altitude within 1e-6 degree (largest about
  2 × 10^-13); every `isNight` and every null-or-not equal; every crossing equal to the millisecond, and at worst within
  1000 ms. Reason for the bound: a crossing can differ only if a bisection midpoint lies within about 2 × 10^-13 degree
  of the threshold, which puts that midpoint within far less than a millisecond of the true crossing, and both results
  are then the midpoint of a final bracket of at most 1 s around it, each within 500 ms. Inferred.
- **The planted control in the comparing script**, seen red: three separate plants on a copy of one output, each its
  own FAIL line naming the row and field: an altitude moved by 2e-6 degree (past 1e-6), a crossing moved by 1001 ms
  (past 1000), one `isNight` flipped. The real comparison stays OK in the same step.

### 11.5 Predictions for step 3

1. **T red, C green**: as 11.4, by run and job, counts read from the XML.
2. **The map**: S5 OK at C, both Android files present at the pin with the 15 names (11.3, to be read).
3. **The planted revert** (`app-shared-3-revert` from C, the pin at Hazel's `shared-civil-twilight-revert` commit).
   Her change is not chosen yet; her dispatch's two examples are the aberration term (`CivilTwilight.kt:81`) or a
   minute in `trueSolarTime` (`:99`). Figures from a Python transliteration of `sunAltitudeDegrees` and
   `nextDescendingCrossing`, run locally on Linux (not evidence; Python's `math` is the C library), for the 16 sunset
   references, offsets from the published times in seconds:
   - unchanged: 7, -2, 10, 1, 10, 0, 0, -5, -2, -2, 4, -11, 0, -4, 11, 13 (worst 13 s; the test allows 60 s);
   - one minute **added** to `trueSolarTime`: every sunset about 60 s earlier; 9 of 16 past 60 s (worst -70 s).
     Red: `sunset matches published times at every latitude checked` only. London 2026-09-12 is at -54 s, so `a
     crossing in the window's final partial step is still found` stays green;
   - one minute **subtracted**: about 60 s later; 13 of 16 past 60 s (worst 73 s), London 2026-09-12 at 67 s. Red:
     the sunset test **and** the final-partial-step test (`SunCrossingTest.kt:160`);
   - the aberration term removed: worst 14 s; **no red at all**. If Hazel plants that, her E2 control shows nothing
     on either side; I would say so rather than call it a match.
   - In every case the other 13 tests stay green: `the returned instant is actually on the threshold` is
     self-consistent (the planted body computes both the crossing and the altitude at it); the polar, window and
     zero-degree tests have margins of degrees or minutes; `CivilTwilightTest`'s 0.6 degree tolerance absorbs a
     quarter-degree hour-angle shift at noon, where altitude is flat. Inferred.
   - **The iOS copies go red exactly where Android does**, on `jvm` and on the simulator, by the same names (none of
     the reds carries a comma, so the names are unchanged), because each copy keeps Android's assertions and
     tolerances and the platform difference (at most about 1 s on a crossing, far less on an altitude) cannot move a
     reference across the 60 s line unless one sits within 1 s of it (in the add-a-minute case, rows at about 58, 60
     and 62 s do; they change the failure message's list, not the test's outcome, since rows at 64 to 70 s fail on
     any platform). The comparison stays green on the revert branch: both platforms run the same planted body.
     Simulator-checked once run.
4. **The reach gate (SF2) and S1 to S7**: green at C. The pin is under `shared/`, so S1 runs `app.yml` and `shared.yml`;
   no build file outside `shared/` changes. If the comparing step needs a new script in `tools/`, `brouter.yml` runs
   too, as on T and C before (section 9).
5. **`app-shared-3-probe`** (79fbb91): left as is, never merged.

### 11.6 Local drafts

None. Hazel's move commit did not exist when this was written (`origin/shared-civil-twilight` at 2a3af2940), so nothing
was drafted; nothing of step 2 is committed here.

### 11.7 Disclosures

**Confirmed against inferred.**
- Read: every line cited in 11.2 at d4475197b, the sameness of both test files at 24fca83, `CivilTwilight.kt:51`,
  `:65` to `:107` and `SunCrossing.kt:49`, `:59`, `:62`, `:153` to `:175` at d4475197b; `shared.yml` and the gate
  scripts at 37a7eb9; the three epoch instants (Python's `datetime`, UTC).
- Run locally on Linux, not evidence: the sunset offsets of 11.5, from a Python transliteration.
- Inferred: every prediction in 11.4 and 11.5, including the T log's exact `e:` lines, which target's compile fails
  first on macOS, and the crossing bound.

**Could not determine.**
- Hazel's planted change and therefore which Android reds to match; her move commit and its tree; whether her CI
  verifies.
- Whether the S7 gate control behaves at T, where the log it reads holds `e:` lines.
- Whether a phone gives the simulator's bits (section 8 still stands).

**Premises that were wrong.**
- Premise 2 is incomplete: `assertFalse`, `assertNotNull` and `assertNull` also have message-first uses, and
  `java.time.LocalDate` with `atStartOfDay` is used fully qualified (11.2). The work is the same.
- Premise 4: two fixtures (`CivilTwilightTest.kt:89`, `:90`) are not public cities. For the planner (11.2).
- My own section 5 missed those two lines among the coordinates.

**Decided beyond the dispatch's words.**
- The helper's and the comparison's test classes go in `SHARED_CLASSES`, so "it ran" is gated for them too; they get no
  map rows (no Android counterpart), so S6's "no unmapped test in a mapped class" does not reach them.
- The comparison writes altitudes as raw bits and parses them in the script, and its places are fractions of a right
  angle in words, as in the probe, not the copies' city fixtures: the owner's exception covers the copies only.
- The comparison runs inside `shared-ios` (its JVM against the simulator), not Linux's JVM against the simulator.
- Step 0's rerun waits for the run to finish, since GitHub refuses `rerun-failed-jobs` on a run in progress.

**Correction to 11.5, item 3, appended:** the counts of references past 60 s were miscounted from the offsets printed
beside them. With a minute added it is **6 of 16** (-62, -65, -62, -62, -70, -64; three more sit at -60 when rounded),
not 9; with a minute subtracted it is **7 of 16** (67, 70, 62, 70, 64, 71, 73; three at 60), not 13. The predicted
reds are unchanged: each case has rows well past 60 s.

**11.1, continued (step 0's result), appended.** Run 46958363325 completed with `ios-smoke` 143739020096, `ios-memory`
143739020790 and `jvm-production` 143739020597 successes and `jvm` 143739020610 the one failure. `rerun-failed-jobs` was
sent once: attempt 2, job `jvm` 143798162442, **success**. The run is now green on all four jobs; no second outside
failure. (11.1 said this would be appended "as 11.6"; 11.6 is the drafts, so it is here instead.)

**11.6, continued (local drafts), appended.** After this section was first pushed, the planner sent the pin (Forager
42bde72bae, `shared/` tree d59ceb8de2, Forager CI run 46969343719 success, read back here: `git rev-parse
42bde72b:shared` prints that tree) and the revert (0780f88fe, five minutes added in `trueSolarTime`). Drafts now exist in
this clone's working tree, **uncommitted**, with the pin left at 24fca83: the two copies, `EpochMillis.kt` with
`EpochMillisTest` (4 tests), `CrossPlatformComparisonTest`, `tools/shared-compare.py`, 15 map rows, and `shared.yml`
(four classes in `SHARED_CLASSES`, the comparing step and its controls). Run locally on Linux, not evidence: with the pin
moved in the working tree, `jvmTest` 31 tests, no failure; `compileTestKotlinIosSimulatorArm64` compiles (no `e:`); the
compile gate, S5, the reach gate and every S1 to S7 control OK; the comparison's three plants each refused and its
positive control OK on the JVM's 768 rows. With the pin at 24fca83: `compileTestKotlinJvm` fails with 59 `e:` lines, all
unresolved references in the copies and the comparison, as 11.4 predicts. Step 2 is not committed by this session.

## 12. The build, results against section 11

**Who committed what.** T, C and the revert were committed and pushed by the planner from my drafts, not by me: my
own commit of T was refused twice by this session's permission check, and the owner then chose "Planner commits it
(Recommended)" (to be recorded as RECORD -251; the go-ahead and the equator fixtures are RECORD -250). Read and
checked here:
- **T, dddd188** (`app-shared-3`): the eight files it adds are byte for byte my drafts (each compared with `git show
  dddd188:<path>` against the working tree: all eight the same). Pin unchanged at 24fca83.
- **C, a7620b7**: changes `shared/forager.pin` only: `commit=` 42bde72bae5e6f432d94302172d1fdd69f48a2cf, `tree=`
  d59ceb8de2ba2393f8602b5a60a7d8e363c6303a, and the comment's run id 46826243937 to 46969343719 (`git diff dddd188
  a7620b7`).
- **Revert, ab41dd6** on `app-shared-3-revert` from C: the pin only, `commit=` 0780f88fe (Hazel's +5 minutes in
  `trueSolarTime`, `CivilTwilight.kt:99`), `tree=` 050880ab541f (`git rev-parse 0780f88fe:shared` gives the same). Never
  merged; left as it is. `app-shared-3-probe` (79fbb91) is left as it is too.

Line numbers below are in each job's log as `gh api .../actions/jobs/<id>/logs` returns it.

### 12.1 T, dddd188: `shared` run 46982723965, failure on both jobs, as predicted

- **`shared-linux` 143827983537.** The fetch's controls and mutations OK (L 178 to 249); the reach gate OK (L 281);
  **S5 OK at 24fca83** (L 297, L 324: "the map's 26 Android names in 4 classes"), as 11.4 predicted. The Gradle step:
  `> Task :shared:compileTestKotlinJvm FAILED` (L 384), 79 `e:` lines (34 in CivilTwilightTest, 31 in SunCrossingTest, 14
  in CrossPlatformComparisonTest; none in `EpochMillis.kt` or its test). The first are "Unresolved reference
  'CivilTwilight'" (L 385, 386); the rest follow from them (type inference and `compareTo` on the unresolved results,
  e.g. L 397, 402). Compile gate FAIL (L 635, 636); `junit-ran.py` FAIL, 6 of 6 classes did not run, the earlier two
  included (L 664 to 670). S3's control OK.
- **`shared-ios` 143827984182.** Same compile failure. With `--continue`, **both** test compiles ran and failed:
  `compileTestKotlinIosSimulatorArm64 FAILED` (L 290) and `compileTestKotlinJvm FAILED` (L 682), 139 `e:` lines. 11.4
  allowed for only one; both is the stronger result. The compile gate FAILs both tasks (L 761 to 763). Every later gate is
  red for lack of XML: `junit-ran` on the simulator and the JVM (6 of 6), S6 (every mapped test "JVM missing, iOS
  simulator missing"), and the comparison and its controls ("no ...CrossPlatformComparisonTest.xml").
- **The S7 control at T** (11.7 "could not determine"): `FAIL: the control could not be planted` for s7a and s7b, then
  `FAIL: the gates' controls` (L 1088 to 1092). Why: the S7 control plants a change into the line `> Task
  :shared:compileTestKotlinJvm` of the real log, which at T reads `... FAILED`. The plant must apply exactly once, so the
  control refuses to run, which is a red rather than a pass. At C it planted and was refused correctly (12.2). Read from
  the log; why the plant missed is read from `tools/shared-gate-controls.sh` (`plant` and S7's header pattern) and
  inferred.
- `brouter` run 46982723815 on T: job `jvm` 143827984707 failed on a 429 (the planner's account; not read here). Attempt
  2 was started by the planner: `jvm-production` 143873728797, `ios-smoke` 143873729646 and `ios-memory` 143873817397
  are successes, and `jvm` 143873726774 was **still in progress** when this was written. Not waited on.

### 12.2 C, a7620b7: `shared` run 46982823978, success on both jobs

- **`shared-linux` 143828356990.** Reach gate OK (L 281); S5 OK at 42bde72b, 26 names in 4 classes (L 324);
  `BUILD SUCCESSFUL` (L 395); the compile gate OK, the test compile included (L 413). From the XML: CivilTwilightTest 8,
  SunCrossingTest 7, EpochMillisTest 4, CrossPlatformComparisonTest 1, NavigationWordsTest 8, SoilMoistureScaleTest 3,
  **total 31, no failure or skip** (L 430 to 436); all 6 classes ran (L 1285). **S1 to S7 controls**: S1 (a), (b); the SF2
  positive control and V1 to V7, each refused at the file and line of section 3; S5 (a), (b); the S6 positive control and
  (a), (b); S7 (a), (b); then "every control of the S1, SF2, S5, S6 and S7 gates behaved" (L 1331 to 1716).
- **`shared-ios` 143828357504** (macos-26-arm64, L 17; Xcode 26.0.1, L 177). `BUILD SUCCESSFUL` (L 326); compile gate OK
  with both test compiles (L 344). From the XML, the same 31 on the JVM (L 361 to 367) and on the simulator (L 1210 to
  1216), no failure or skip; all 6 classes ran on each (L 2074, 2090); **S6: "the 26 mapped tests ran and passed on the
  JVM and on the iOS simulator"** (L 2126). Simulator-checked.
- **The comparison** (L 2136, 2137): "768 rows compared; altitudes with different bits: 176; largest altitude difference
  1.99e-13 degree; largest crossing difference 0 ms", then OK. Every `isNight` and null-or-not equal. Simulator-checked.
  Against 11.4: within 1e-6 (largest about 2 × 10^-13, predicted); crossings equal to the millisecond (predicted, with
  1000 ms as the bound). The 176 is the probe's own count for macOS arm64 JVM against the simulator (section 8), on the
  same 768 instants and places.
- **Its controls** (L 2147 to 2153): the positive control OK; the altitude moved by 2e-6, the crossing moved by 1001 ms
  and the flipped `isNight` were each refused with one FAIL line naming the row and field. As predicted.

So step 3.1 and 3.2 hold: T red and C green on both jobs; every Android test in the map exists at the pin.

### 12.3 The planted revert, ab41dd6: `shared` run 46982826452, failure as Android's

My predictions in 11.5 covered ±1 minute, not +5. At +5 the same reasoning gives about 300 s on every reference, so
both SunCrossingTest reds were expected. London 2026-09-12 was predicted at about 293 s from its unchanged 7 s. Hazel's
Android reds, per the planner: exactly those two SunCrossingTest cases (plus two `ComputeSundownCountdownUseCaseTest`
cases that are not copied here).
- **`shared-ios` 143828363045.** `SunCrossingTest[jvm] > sunset matches published times at every latitude checked
  FAILED` (L 311) and `> a crossing in the window's final partial step is still found FAILED` (L 314); the same two
  `[iosSimulatorArm64] FAILED` (L 333, 336). From the XML: 31 tests, **2 failures, both in SunCrossingTest**, on the JVM
  (L 402 to 408) and on the simulator (L 1355 to 1361); the other 29 pass on each. S6 names the same two, "JVM failed,
  iOS simulator failed" (L 2330, 2331). The failure messages are the same on both targets: every reference off by 289 to
  309 s, **London 2026-09-12 off by 293 s**, as predicted. The second test fails at its `<= toleranceMillis` assertion
  (`SunCrossingTest.kt:173` in the copy). Simulator-checked.
- **`shared-linux` 143828363533.** The same two reds on the JVM (L 394, 397), XML 31 tests / 2 failures (L 448 to 454);
  S5 OK at 0780f88fe (L 324); every gate control behaved (L 1838).
- **The comparison on the revert is green**, as predicted, because both targets run the same planted body: 768 rows, 167
  with different altitude bits, largest 1.42e-13 degree, crossings 0 ms apart (L 2342, 2343); its controls refused each
  plant (L 2353 to 2359).
- **`:shared:checkOwnSources FAILED` on `shared-linux`** (L 1418) is not a failure of the build. It is S3's control,
  `tools/shared-own-sources-control.sh`: it plants a file in this repository's `shared/src/commonMain` and requires the
  build to refuse it. The next two lines are `REFUSED: 1 file(s) under shared/src outside the test source sets'
  folders ...` and `OK: the control: a file in this repository's shared/src/commonMain was refused (Gradle exit 1) and
  :shared:compileKotlinJvm did not run` (L 1419, 1420). The same line appears in every run of this job, on T (L 682)
  and on C (12.2 lists its OK among the controls); it is the control's expected red.

### 12.4 The reach gate and S1 to S7 (step 3.4)

Green at C (12.2) and on the revert (12.3). At T, everything ran OK except S7's control, for the reason in 12.1.

### 12.5 What this does not show

- Anything on an iPhone. Every iOS result here is simulator-checked; whether a phone gives the simulator's bits is not
  determined (section 8).
- The app's screens: nothing in the app reads `:shared` yet.
- The comparison covers 768 instants at 8 places in words, not the copies' city fixtures. A threshold flip between
  platforms was not observed and was not sought; at these sizes one needs an altitude within about 2 × 10^-13 degree of
  a threshold.
- `brouter` attempt 2 on T: its `jvm` job had not finished.

### 12.6 Disclosures

**Confirmed against inferred.**
- Confirmed from CI, by run, job and line: T red on both jobs at the test compile; C green on both jobs with 31 tests on
  each target from the XML; S6 26 of 26 on both; the comparison and its three controls; the revert's two reds on both
  targets with the same messages; every S1 to S7 control at C and on the revert. Simulator results are
  simulator-checked.
- Read: that T's eight files are my drafts and C and the revert change the pin only (git, as above).
- Inferred: why the S7 control could not plant at T; that 1000 ms bounds any crossing difference (none was observed).

**Could not determine.**
- `brouter` run 46982723815 attempt 2's `jvm` result; I did not read attempt 1's 429 myself.
- Whether a phone gives the simulator's bits.

**Premises that were wrong.**
- None at this stage. 11.4 said only one test compile might run on macOS at T; both did. That was a hedge in a
  prediction, not a premise.
- 11.5's figures were for ±1 minute; Hazel's plant is +5. The predicted names held.

**Decided beyond the dispatch's words.**
- As 11.7. In addition, these commits were made by the planner (on the owner's word), not by me: this session's
  permission check refused my commit twice. This section is my only commit in this step.

## 13. The review's should-fix 1, 3 and 5 (RECORD -255), results

The owner's word (RECORD -255, verbatim): "Fix 1, 3, 5, then merge both (Recommended)". Item 4 (SF2's lexer) is the next
piece's and is not touched; nor are the copies, the pin or `CivilTwilight`. Every commit below is mine (author slayer8366,
trailer `Co-Authored-By: Claude <noreply@anthropic.com>`), pushed to `app-shared-3` one at a time. Line numbers are in
each job's log as `gh api .../actions/jobs/<id>/logs` returns it. iOS results are simulator-checked.

| Commit | What | `shared` run | `app` run |
|---|---|---|---|
| T, f861771 | the controls only, gates unchanged (expected red) | 47000571502: failure, both jobs | none (no app path) |
| F3, cb49be0 | `tools/shared-reach.py` fails closed | 47000753611: linux success, ios failure (5's control, expected) | none |
| F5, 460faea | `EXPECTED_ROWS = 768` in `tools/shared-compare.py` | 47000782333: success, both jobs | none |
| F1, 07d0ea5 | `app-shared-3` in `app.yml`'s `branches:` | 47000806239: success, both jobs | 47000806310: success |

### 13.1 Should-fix 3: the reach gate fails closed

- **Controls (T, `tools/shared-gate-controls.sh`).** Four copies of the tree, each with `settings.gradle.kts` given
  `val a = project(":shared")` and brouter.yml's push ignore list reshaped: **R**, the review's reproduction (`paths-ignore:
  ['docs/**', 'shared/src/**']`); **Q**, the key quoted (`'paths-ignore':`); **I**, the key indented six spaces, as its
  entries; **G**, the three `shared/` lines written as `*/src/**`, `*/forager.pin`, `*/test-map.tsv`.
- **Red over the gate as it was** (T, `shared-linux` 143891752319): the gate printed `brouter.yml: push paths-ignore lists
  under shared/: none` and OK for each (L 1557, 1563, 1569, 1575), and each control `was not refused as it must be` (L 1559,
  1565, 1571, 1577); `FAIL: the gates' controls` (L 1740). The job's only failing step is the controls step.
- **The fix (F3).** `push_lists` reads one shape of `on.push` and returns every place it cannot read; each is a FAIL line
  `brouter.yml: the gate cannot read its push trigger (...)` (or `app.yml: ...`): a missing file, no `on:`/`push:`, a line
  inside `push:` it cannot place, `paths`/`paths-ignore` other than a bare key with `- ` entries, or any other non-comment
  line naming either key. While brouter.yml is unreadable the build-file scan still runs. An ignore entry counts as
  covering `shared/` when it starts with `shared` or its first segment holds `*`, `?`, `[` or `{`.
- **Refused in CI** (F3 `shared-linux` 143892410664, and again at F1 143892603611): R, Q and I each `refused (exit 1): FAIL:
  brouter.yml: the gate cannot read its push trigger` (L 1579, 1613, 1647), G `refused (exit 1): FAIL:
  settings.gradle.kts:26 names :shared while brouter.yml ignores ['*/src/**', ...]` (L 1672); `OK: every control of the S1,
  SF2, SF-3, S5, S6 and S7 gates behaved` (L 1835). The real tree still passes (L 262, 281), as does the SF2 positive
  control and V1 to V7.

### 13.2 Should-fix 5: the comparison pins 768 rows

- **Control (T, in `tools/shared-compare.py --controls`).** The JVM's real rows less one place's (672 rows), written the same
  on both sides with `COMPARE-COUNT|672`, as a shrunk `places` list would print; the comparison itself (`main`) is run on
  them and must exit 1 with a FAIL line on the row count. A positive control runs the JVM's whole file against itself.
- **Red over the gate as it was** (T `shared-ios` 143891752824, and F3 `shared-ios` 143892410800): `672 rows compared ...`
  then `OK: the JVM and the iOS simulator agree` (L 2157, 2158), and `FAIL: the control 'a shrunk row set, the place 'two
  thirds of the way to the north pole a third of a quarter turn east' dropped on both sides (672 rows, COMPARE-COUNT 672)'
  was not refused as it must be (exit 0 ...)` (L 2159). The failing step is the comparison's controls step only.
- **The fix (F5).** `EXPECTED_ROWS = 768`, stated once (a comment citing RECORD -255 and 6 dates x 16 instants x 8 places);
  `read` refuses any other count.
- **Refused in CI** (F5 `shared-ios` 143892515313, and F1 143892603344): the real comparison `768 rows compared;
  altitudes with different bits: 176; largest altitude difference 1.99e-13 degree; largest crossing difference 0 ms` and
  OK (L 2136, 2137); the three earlier controls refused (L 2149, 2151, 2153); `OK: the row-count positive control` (L 2156);
  the shrunk set `refused: FAIL: ...: 672 rows, not the 768 the comparison is pinned to (EXPECTED_ROWS, RECORD -255)` (L 2159).

### 13.3 Should-fix 1: the app runs on the branch

- **Before:** `gh api .../actions/runs?branch=app-shared-3` listed 0 runs named `app` (only `shared` and `brouter`).
- **F1, 07d0ea5:** `app-shared-3` appended to `branches:` with a comment line in the existing style citing RECORD -255.
  The push changed `app.yml`, which is in its own `paths`, so `app` ran on the branch's final code tree (pin 42bde72ba):
  run 47000806310, **success**: `app-klibs` 143892604320 success; `png-region` 143892604429 success; `app-framework`
  143892604008 success (`:shared` among the included projects, L 231; `OK: the framework was linked in this job and its
  binary is arm64`, L 1534); `app-bundle` 143892604353 success (`** BUILD SUCCEEDED **` L 1299, the bundle OK L 1388,
  `OK: the app printed 'A1: first frame drawn'` L 2189, after.png's colour OK L 2221, the A2 local-style launch OK L 2481 to
  2570). Simulator-checked.

### 13.4 Other runs

- **`brouter` 46982723815 (T of the third piece, dddd188), should-fix 2:** concluded **success** on attempt 2 at
  2026-12-03T00:12:28Z; `jvm` 143873726774 success (23:32:20Z to 00:12:27Z), `jvm-production`, `ios-smoke`, `ios-memory`
  success. Attempt 1's `jvm` 143827984707 is the failure.
- **`brouter` on these commits** (tools/ is not in its ignore list; app.yml is, so F1 has none): f861771 47000571590,
  cb49be0 47000753637, 460faea 47000782354. On cb49be0 `jvm` 143892411117 and `jvm-production` 143892411193 failed at
  Gradle configuration on `Received status code 429 from server: Too Many Requests` from repo.maven.apache.org (L 185 to
  200 in the first), no compile involved: an outside failure, not rerun. On f861771 and 460faea `jvm`, `jvm-production` and
  `ios-smoke` succeeded; `ios-memory` was still running when this was written.

### 13.5 Disclosures

**Confirmed against inferred.** Confirmed from CI by run, job and line: each control red over the gate as it was, then
refused after the fix; the real tree and the real 768-row comparison still OK; the app run green on the branch. Read: the
"before" listing of no app run. Inferred: that the cb49be0 brouter failures are only the 429 (both stop at configuration,
before any compile, on that line).

**Could not determine.** The final conclusions of the three new brouter runs' `ios-memory` jobs, and a cb49be0 brouter
result free of the 429 (not rerun). Anything on an iPhone.

**Premises that were wrong.** None. The review's reproduction behaved exactly as it said over the old script (OK, scan
skipped).

**Decided beyond the dispatch's words.** (1) Three SF-3 controls beyond the review's reproduction (quoted, indented, globs),
since the review names quoting and indentation and the dispatch says "any other form" and "otherwise would skip its scan";
the glob rule (an ignore entry with a glob in its first segment counts as covering `shared/`) answers the last. (2) The strict
reader is shared by app.yml's check too, so an app.yml push trigger in a form it cannot read is now also a FAIL. (3) The
row-count control lives in `--controls`, beside the comparison's other three, and runs the real `main`; it also adds a
positive control (the whole file passes). (4) No gate was added for `app.yml`'s branch list (the review's "also consider");
the dispatch asked only for the branch entry.
