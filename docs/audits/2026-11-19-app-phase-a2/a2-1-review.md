# A2-1: independent review (branch `app-a2-1` at 272e607)

Reviewer session for dispatch `docs/dispatches/2026-11-30-a2-1-review.md` (record branch `ccr-8ee6e614-32enzt`). A
fresh session that did not write the work under review. Code is read only; this file is the only file changed.

Marks: **[read]** a file, log or published source read in this session; **[computed]** produced by this session's own
code or commands; **[inferred]** reasoned, not observed. Every iOS result is "simulator-checked", never "checked".
Nothing here ran on an iPhone.

The owner's words, as the dispatch carries them: "Keep going on the port and cascade the branches so we can cleanly
merge"; "Map first (Recommended)"; "Move Kotlin to 2.4.20", then "2.4.21"; "World view only (Recommended)". This review
merges nothing.

## 0. Starting state

- `git ls-remote origin` at the start: `app` 820224b, `app-kotlin` e427d84, `app-a2-1` 272e607, `app-a2-1-revert`
  e0f2937 **[computed]**. None moved from what the dispatch names, so the stop did not fire.
- Read before this section was written: the two dispatches, RECORD -225 to -229, the coder's report
  (`docs/audits/2026-11-19-app-phase-a2/a2-1.md`, 449 lines) and `git diff origin/app-kotlin..272e607`. No log, artifact
  or outside source had been downloaded when this section was committed.

## 1. Mechanism prediction, written before any download

Each is scored in the last section.

- **P1, the diff.** Eight files differ from `app-kotlin`, as -227 says. The workflow edits are additions only: no
  existing step's text, order, `if:` or exit path changes. The three new steps sit after A1's gating steps in their
  jobs. Expected weak point: the two new `app-bundle` steps run under `!cancelled()`, so they also run after an A1 gate
  has failed; that adds failures and removes none.
- **P2, the gates.** The framework gate reads a global defined text symbol, so it passes only if an object defining
  `_mln_c_version` is in the framework binary. It cannot tell the engine from a stub that defines that one name; the
  printed count of `mln_` functions (315, equal to the archive's count in the coder's report) is what speaks against a
  stub, and that count is printed, not gated. The app gate proves one small function reached the app's code and no more.
  The printed line proves that one function ran on the simulator and returned zero. Left unshown, predicted: a link of
  the whole engine; that the nine linker flags are needed or sufficient (the one object pulled in has no undefined
  symbols, and the revert kept the flags and still built); anything about the device target (`iosArm64`), whose
  framework is never linked in CI. The revert's logs will show the revert commit checked out, a successful build and
  the three FAIL lines, each a message only this revert produces.
- **P3, the counts.** B and C agree: jvm 262 tests in 116 suites; jvm-production 3 in 2; ios-smoke 61 and 7, 68 in 32
  suites; ios-memory 3, 1 and 1. Case lists identical. The logs of carried-over jobs in later attempts repeat attempt
  one's text.
- **P4, the lift.** `:brouter` resolves the same on both sides. In `:app` the lifted libraries do reach code that
  already runs: Compose's runtime uses coroutines and its iOS view controller uses the lifecycle artifacts, so A1's
  screen runs on the lifted versions, and A1's gates on C are the only evidence it still works. Licences: all
  permissive (Apache 2.0, BSD two and three clause, MIT, and the notices bundled with the engine such as ICU's); none
  copyleft; attribution notices are owed in a shipped app and are not yet in the tree.
- **P5, version fit.** A klib built by an older patch of the same Kotlin line read by a newer compiler is inside
  Kotlin's stated compatibility. Compose Multiplatform one patch apart is resolved upward by Gradle and is the normal
  case, but I expect to find no statement from the wrapper's publisher that it supports anything but the versions it
  was built with: accepted, not stated as supported. The newer SDK risks, at a full link, references to C++ library
  symbols the older SDK's library does not export, and linker warnings; not a refusal as such.
- **P6, size.** The framework is a static debug binary and its growth is mostly not what ships. I predict the app's
  debug dylib does grow by megabytes, more than the coder's "a few hundred bytes", because the Kotlin code of the
  wrapper and its dependencies is linked in a debug build whether called or not, while the engine's C code is not. The
  logs will not show a release size at all.
- **P7, the report.** Its sections 5 to 9 are stale on `app-bundle`, ios-smoke and ios-memory, as the dispatch says.
  The claim that the remaining 31 MB of framework growth is Kotlin code is marked inferred and I expect it to stay
  unverifiable from logs.

## 2. Runs, attempts and logs used

Read from `GET /actions/runs/<id>` and `/runs/<id>/attempts/<n>/jobs` **[read]**. B is 89807be, C is cb5ee99, R is
e0f2937 (the revert branch). Each log names its own commit four times and no other of the three **[computed: a count of
each full hash in each log]**.

| Job | B: run, attempt, job id | C: run, attempt, job id | R: run, job id |
|---|---|---|---|
| `app-klibs` | 46506713317, 1, 142158838160 | 46507169504, 1, 142160426160 | 46507756684, 142162483338 |
| `app-framework` | 46506713317, 1, 142158838282 | 46507169504, 1, 142160425577 | 46507756684, 142162483848 |
| `app-bundle` | 46506713317, **3**, 142219358933 | 46507169504, **3**, 142199840316 | 46507756684, 142162483795 |
| `jvm` | 46506713338, 1, 142158838827 | 46507169530, 1, 142160426056 | not read |
| `jvm-production` | 46506713338, 1, 142158837906 | 46507169530, 1, 142160426500 | not read |
| `ios-smoke` | 46506713338, **2**, 142219338556 | 46507169530, **3**, 142243980578 | cancelled, never ran |
| `ios-memory` | 46506713338, 1, 142158838540 | 46507169530, 1, 142160426057 | cancelled, never ran |

- Cancelled for want of a runner (empty `runner_name`, read from the jobs lists): `app-bundle` on B and C in attempts 1
  and 2; `ios-smoke` on B in attempt 1 and on C in attempts 1 and 2; `ios-smoke` and `ios-memory` on R.
- Later attempts list the jobs that had already succeeded under new job ids with attempt 1's start and end times and
  runner names **[read]**. I used attempt 1's ids for those and did not download the copies.
- Each log is in its own directory under this session's scratch; the scripts are in another. 18 logs, counting M's
  `app-bundle` (job 135387284420, commit 6cdab88) which the coder's report used as a stand-in.
- No log holds a Kotlin compile-error line: 0 lines matching the timestamp then `e: ` in every one of the 17 B, C and R
  logs **[computed]**. Every framework and bundle log of B, C and R holds its `BUILD SUCCESSFUL` and, for the bundle,
  `** BUILD SUCCEEDED **`, so the results below are from builds that compiled.
- This review's own pushes touch only `docs/` and started no run: the branch's run list held only the four B and C runs
  after the first push **[read]**.

## 3. Question 1: the diff

`git diff e427d84..272e607` **[computed]**: eight files, as RECORD -227 says.

- `gradle/libs.versions.toml`: one version line with a three-line comment, one library line.
- `app/build.gradle.kts`: one `implementation` line and a comment, in `commonMain`.
- `app/src/iosMain/.../MapEngineLink.kt`: new, eleven lines, one function.
- `app/src/iosMain/.../MainViewController.kt`: the one-expression function becomes a block that prints the line and
  returns the same view controller. `App.kt` is untouched.
- `iosApp/project.yml`: `OTHER_LDFLAGS` gains nine entries after `-framework ForagerApp`, and a comment.
- `.github/workflows/brouter.yml`: one comment line.
- `.github/workflows/app.yml`: the branch list gains `app-a2-1` with a comment; three new steps. The diff has exactly
  one removed line in the workflows, the old branch list. No existing step's `run`, `if`, name, order or exit path
  changes.
- `docs/audits/2026-11-19-app-phase-a2/a2-1.md`: the report.

Placement **[read, `app.yml` at 272e607]**: the framework gate is at line 123, after "The framework, its binary and
lipo -info" (102) and before the non-gating record step (137). The two bundle gates are at 310 and 328, after "The
colour check on after.png (gating)" (300) and before the non-gating print step (337). Nothing is made non-fatal: no new
`continue-on-error`, and the `|| true` forms inside the new steps guard only the printing greps and the `nm` call, with
the decision taken by a separate `grep -q` that fails closed.

Is it what the dispatch allows? The dispatch lists no files; it asks for "the wrapper as a dependency of the app,
linked into the framework and the app bundle. No map composable, no style, no network. A1's screen and gates
unchanged." Three things go beyond a bare dependency line, all disclosed by the coder and accepted by the planner in
RECORD -227: the call and its printed line in app code, the linker flags, and the `brouter.yml` comment. I find
nothing undisclosed. A1's screen (`App.kt`) and A1's gate steps are unchanged.

Two small points, neither blocking:

- The second bundle gate is skipped, not failed, when `UDID` is empty (`app.yml:329`). That cannot make a red job
  green, because `UDID` is empty only when "Create and boot" failed, which fails the job. It is the same condition A1's
  own later steps use.
- The first bundle gate writes the whole `nm` listing into `build/a1-3/`, which is uploaded. The `a1-3-simulator`
  artifact grew from 2,906,372 bytes on B to 4,540,489 on C (`/runs/<id>/artifacts`) **[read]**. Harmless, and it is
  what let this review look inside the app (section 5).

## 4. Question 3: baseline against change, my own extraction

**How [computed].** A script of this session reads each log, drops the echoed script lines, and collects every
`<testsuite ...>` line with its four counts, every `<testcase name= classname=>` line with the suite it sits under,
every `<failure`, `<error` or `<skipped` element, and the `TOTAL:` and `OK` lines. The sample for each figure is the
whole of the one log named in section 2.

| Job | Suites B / C | Tests B / C | Failures, errors, skipped | Suite lists equal | Case lists equal |
|---|---|---|---|---|---|
| `jvm` | 116 / 116 | 262 / 262 | 0, 0, 0 on both | yes, same order | yes, 262 distinct cases each |
| `jvm-production` | 2 / 2 | 3 / 3 | 0, 0, 0 on both | yes | yes |
| `ios-smoke` | 32 / 32 | 68 / 68 | 0, 0, 0 on both | yes | yes, 68 distinct cases each |
| `ios-memory` | 5 / 5 | 5 / 5 | 0, 0, 0 on both | yes | yes, 5 distinct cases each |

- The printed totals agree with the extraction. `jvm`: `TOTAL: tests 262 ... in 116 files` (B line 1715, C line 1713).
  `jvm-production`: `TOTAL: tests 3 ... in 2 files` (436 on both) and `OK: all 2 classes ran` (554 on both).
  `ios-smoke`: `TOTAL: tests 61 ... in 30 files` (B 564, C 563) and `TOTAL: tests 7 ... in 2 files` (B 2366, C 2365),
  with `OK on the iOS simulator: all 25 classes ran` (B 2230, C 2229) and `OK: all 2 classes ran` (B 2369, C 2368).
  `ios-memory`: `TOTAL: tests 3 ... in 3 files`, then 1 in 1, then 1 in 1 (B 496, 579, 688; C 476, 559, 668), with
  `OK on the iOS simulator: all 3 classes ran` and `all 1 classes ran` (B 760 and 762; C 740 and 742).
- The sums match the totals in every job (for example 61 and 7 make the 68 case lines), so the extraction saw every
  case the jobs counted. `ios-memory` had been compared by nobody (RECORD -229); it is the same on both sides,
  simulator-checked.
- R's engine jobs were not read: its two simulator jobs never ran and the comparison is B against C.

**A1's gate lines in `app-bundle`, simulator-checked** (B attempt 3, C attempt 3, R; log line then text):

| Line | B 142219358933 | C 142199840316 | R 142162483795 |
|---|---|---|---|
| `OK: the selected Xcode is Xcode 26.2` | 179 | 179 | 179 |
| `** BUILD SUCCEEDED **` | 1298 | 1298 | 1298 |
| `OK: ForagerApp.app built unsigned for the simulator, ...` | 1387 | 1387 | 1387 |
| `OK: the control: the colour check failed on before.png (exit 1)` | 2161 | 2056 | 2287 |
| `A1: first frame drawn` | 2198 | 2094 | 2324 |
| `OK: the app printed 'A1: first frame drawn'` | 2200 | 2096 | 2326 |
| `png-region: PASS: 2530188/2530188 pixels ... within 8 of E0218A` | 2231 | 2127 | 2357 |
| `OK: the colour check passed on after.png (E0218A, tolerance 8, threshold 0.98)` | 2232 | 2128 | 2358 |

The text of each line is identical on B, C and R. So B's `app-bundle` did run in the end (attempt 3), and the coder's
stand-in from M is no longer needed. `app-klibs` on B, C and R each print both compile task headers and
`lines matching '^e: ': 0` **[read]**.

## 5. Question 2: do the new gates prove what they claim, and can they fail?

### The gate lines, as printed

| Gate | C (cb5ee99) | R (e0f2937) |
|---|---|---|
| Framework, job `app-framework` | 142160425577: 1545 `nm lines: 367438`; 1546 `0000000000000000 T _mln_c_version`; 1547 `OK: the framework defines _mln_c_version (MapLibre Native's C library is in it; 315 mln_ functions defined)` | 142162483848: 1418 `nm lines: 326862`; 1419 `FAIL: the framework does not define _mln_c_version (0 mln_ functions defined)`; 1420 exit code 1 |
| App's code, job `app-bundle` | 142199840316: 2152 the debug dylib, 52,440,536 bytes; 2153 `00000000008bc94c T _mln_c_version`; 2155 `OK: the app's code defines _mln_c_version (in ForagerApp.debug.dylib)` | 142162483795: 2382 the debug dylib, 39,911,096 bytes; 2384 `FAIL: neither the app's executable nor its debug dylib defines _mln_c_version`; 2385 exit code 1 |
| Printed line, job `app-bundle` | 2093 `A2-1: MapLibre Native C ABI version 0` (the app's stdout, before `A1: first frame drawn` at 2094); 2172 `OK: the app printed 'A2-1: MapLibre Native C ABI version 0'` | 2401 `FAIL: no line 'A2-1: MapLibre Native C ABI version 0' in the app's stdout`; 2402 exit code 1 |

All **[read]**; the bundle results are simulator-checked, the framework results are built on the macOS runner and run
nothing.

### The revert is a real control

- R differs from C in four files only: the dependency line, `MapEngineLink.kt` deleted, the print removed, and its own
  branch name in `app.yml`'s list (`git diff cb5ee99 e0f2937`) **[computed]**. The catalog lines, the linker flags and
  the three gates are kept.
- R's logs name e0f2937 and no other commit. R's framework log has `BUILD SUCCESSFUL in 3m 32s` (1347) and R's bundle
  log has `** BUILD SUCCEEDED **` (1298); both have 0 compile-error lines **[computed]**. So the reverted build ran.
- Each of the three failures is one that only this revert produces: no `_mln_` symbol, no `_mln_c_version`, no A2-1
  line. A1's eight lines are all still OK on R (section 4), so nothing else broke. R's framework binary is
  214,879,872 bytes (1380), the same size as B's (1380).
- So each gate is shown able to fail on a build that compiled. I agree with the coder here.

### Could the symbol gate pass on a stub?

- The framework gate needs a global text symbol named exactly `_mln_c_version` in the framework binary. Kotlin's
  bridge for the call has a different name (`_org_maplibre_nativeffi_internal_c_mln_c_version_wrapper...`, seen in the
  app's symbol list), so the name can only come from the C library's own object **[inferred from the names read]**.
- The count beside it, 315, equals what I count in the publisher's archive: I downloaded the runtime klib from Maven
  Central (24,449,551 bytes, SHA-256 `bbde23ec...2487a0`, equal to its `.module`), and `llvm-nm -g --defined-only` on
  its `libmaplibre-native-c.a` (72,793,760 bytes, 546 members) gives 315 `T _mln_` symbols **[computed]**. A stub
  would not carry 315. But the count is printed, not gated: the gate would still pass at a count of one.
- So: not a stub today, on the evidence of the count; the gate itself only checks the one name.

### What the app actually holds: more than the report and the record say

This is the main finding of the review.

- The coder's report says the call "pulls one tiny member of the engine into the app ... and pulls in nothing else"
  (`a2-1.md:104-106`), the comment in `MapEngineLink.kt:8-9` says the same, and RECORD -228 says "Not shown: ... a
  full link of the engine (one small function is pulled in)".
- The first bundle gate saves the app's whole `nm` listing in the `a1-3-simulator` artifact. I downloaded C's
  (artifact 15427247111) and R's (15422699276) and compared them with my own script **[computed]**:
  - C's debug dylib defines **303** `_mln_` text symbols; R's defines 0. Of the archive's 315 exported C functions,
    300 are in the app; the 15 missing are all named `mln_adapter_...`.
  - Symbols defined in C's dylib and not in R's: 25,939. Of those, 12,655 are in the engine's C++ namespace, 478 are
    HarfBuzz, 321 FreeType, 303 the C functions, about 7,500 other C++.
  - The Kotlin side barely grew: the only `org.maplibre.nativeffi` Kotlin symbols are those of `Maplibre.cVersion`.
  - The dylib grew from 39,911,096 bytes (B 1340, R 2382) to 52,440,536 (C 1340, 2152), which is 12,529,440 more.
- **So the app's code already holds most of the engine, not one function.** Why the linker brought it in is not
  determined; the app's link command (C 1256) has `-dead_strip` and no `-all_load` **[read]**, so my inference is
  that one object of the framework refers to the whole C interface and the engine's own static data keeps the rest
  alive **[inferred]**.
- What follows, good: the link of nearly the whole engine against Xcode 26.2's SDK has in fact been done, with no
  linker error and no new linker warning (one `ld: warning` on B, C and R alike, the same one, about an ICU data
  object in Compose's Skia) **[computed]**, and the app then loaded and ran on the iOS 26.2 simulator with no crash
  report (C 2172 and the "none in ~/Library/Logs/DiagnosticReports" line). The engine's HarfBuzz symbols do not
  collide with Skia's, which carry a `_skiko` suffix **[computed from the two listings]**.
- What follows, to state plainly: the "scaffolding" line costs the app about twelve and a half megabytes of engine
  code from this step on, and "the full link is A2-2's question" is no longer accurate. A2-2's open question is whether
  the engine works when asked to draw, not whether it links for the simulator.

### Is one printed line enough to say the engine is linked and callable?

- Linked: yes for the simulator, and by more than the line. The two symbol gates and the listing above carry that.
- Callable: the line shows one C function was called and returned zero, because `Maplibre.cVersion()` is
  `mln_c_version().toLong()` (`nativeMain/org/maplibre/nativeffi/Maplibre.kt:49` in the FFI's sources jar from Maven
  Central) and the function's code is `mov w0, #0; ret` **[computed: `llvm-objdump -d` on `version.cpp.o`]**. Zero is
  the least telling value a call can return, so the line alone is weak; with the symbol at a real address in the
  dylib it is adequate for what A2-1 claims.
- Left unshown by the three gates:
  - that any engine function beyond that one runs (no runtime made, no Metal use, no map);
  - that the nine linker flags are needed (R builds with them and without the engine; nothing built C without them);
  - anything for the device target: `iosArm64` is compiled in `app-klibs` but its framework is never linked in CI, and
    the engine's device archive (a separate 24,058,758-byte klib, read from its `.module`) was not linked by anyone;
  - a Release configuration;
  - anything on an iPhone.

## 6. Question 4: the lifted libraries

### The resolution diff, reproduced

**How [computed].** Two `git archive` copies in scratch, e427d84 and cb5ee99. In each,
`./gradlew -q --console=plain :app:dependencies :brouter:dependencies`, exit 0 with no `FAILED` line on the first try.
A parser of this session takes every dependency line's module and final version per project and configuration; 8
lines did not parse, all `unspecified (n)`.

- **`:brouter`: 0 differing rows** across 143 listed configurations, 53 of them with any dependency, 294 distinct
  (configuration, module, version) rows on each side. The engine module's resolution is unchanged. (The coder counts
  55 configurations and 365 rows; the counting differs, the result does not.)
- **`:app` changed in place**, exactly as the coder lists: `kotlinx-coroutines-core` 1.9.0 to 1.11.0,
  `kotlinx-serialization-core` 1.7.3 to 1.11.0 and `atomicfu` 0.28.0 to 0.33.0 (32 configurations each, and 6 each for
  the two per-target artifacts); five `org.jetbrains.androidx.lifecycle` modules 2.9.6 to 2.11.0 (32 each); the two
  `lifecycle-runtime-compose-uikit...` artifacts at 2.9.6 gone (6 each).
- **`:app` added: 49 module names**, the same list as the coder's. No module resolves to two versions inside one
  configuration. `kotlin-stdlib` resolves to 2.4.21 and the Compose artifacts to 1.12.2 wherever the wrapper asks for
  2.4.20 and 1.12.1; `components-resources` is new and stays at 1.12.1, one patch behind the rest of Compose.
- The wrapper's published metadata asks for these versions with `requires` (`maplibre-compose-iossimulatorarm64-0.20.0.module`,
  read from Maven Central), including the FFI and its Metal runtime at 202610.0 with a leading `0.`.

### Do the lifted libraries reach code that already runs?

Yes **[computed and read]**. In the base resolution `androidx.compose.runtime:runtime` itself depends on
`kotlinx-coroutines-core` and `atomicfu`, and Compose's UI depends on the lifecycle modules. In the app's symbol
listings, R holds 3,962 lines naming `kotlinx.coroutines`, 184 naming `kotlinx.atomicfu` and 588 naming
`androidx.lifecycle`; C holds 3,995, 184 and 592. So A1's screen runs on coroutines 1.11.0, atomicfu 0.33.0 and
lifecycle 2.11.0 after this change. `kotlinx.serialization` is all but absent from the app on both sides (1 and 2
lines), so its lift is not exercised at all.

The evidence that the running code still works on them is A1's lines on C attempt 3 (section 4): the app launches,
prints its first-frame line and fills the screen with the one colour. That is a narrow witness: one static screen, no
state, no input, no navigation.

### Licences, from the publishers' own files

Read from each module's POM on Maven Central **[read]**:

| Modules | Licence |
|---|---|
| `org.maplibre.compose` `maplibre-compose`, `location` | BSD-3-Clause (and `LICENSE` at tag `v0.20.0`) |
| `org.maplibre.nativeffi` `maplibre-native-ffi`, `...-runtime-metal` | BSD 2-Clause |
| `org.maplibre.spatialk` `geojson`, `units` | MIT |
| `be.digitalia.compose.htmlconverter` `htmlconverter` | Apache 2.0 |
| `kotlinx-io-core`, `kotlinx-io-bytestring`, `kotlinx-serialization-json`, `-core`, `kotlinx-coroutines-core`, `atomicfu` | Apache 2.0 |
| `components-resources`, `org.jetbrains:annotations`, the five JetBrains lifecycle modules | Apache 2.0 |
| `org.kobjects.ktxml:core` | Apache 2.0 |

Compiled into the engine binary, from the notices inside the runtime klib (`resources/licenses/maplibre-native-c/`,
five files, 1,999 lines, headings read and the text searched) **[read]**: MapLibre Native (BSD 2-Clause), ICU,
nunicode (MIT-style), FastPFOR (Apache 2.0), PMTiles (BSD-3), and in `maplibre-native.md` Boost, RapidJSON, FreeType
(the FreeType Project Licence), HarfBuzz ("Old MIT"), Apple's metal-cpp (Apache 2.0), FSST (MIT), SIMD Everywhere,
nlohmann JSON and the Mapbox header libraries. No line in the five files names the GNU licences or the Mozilla Public
Licence.

- **Compatible with shipping in an App Store app: yes, on what I read.** All are permissive. None requires source
  release or forbids static linking.
- **They do carry a duty the tree does not yet meet:** the BSD, MIT, Apache and FreeType terms require the notices to
  be reproduced with a binary distribution (FreeType asks for a credit in the documentation). The app has no
  acknowledgements screen or bundled notices file. That is owed before any build leaves the project, not at this merge.
- Not done: I did not read every notice in full, and I am not giving legal advice.

### Was the planner's acceptance sound?

- In substance, yes. Its condition was that the engine module's resolution does not change and no catalog pin
  resolves away from its pin (RECORD -227). I reproduced both: 0 differences in `:brouter`; `okio`, the Compose three,
  and `atomicfu` at their pins (`atomicfu` in `:app` moves onto the catalog's pin, not away from it).
- In order, it was early. -227 accepted the lift "by the coder's account" at a time when C's `app-bundle` had not run,
  so nothing yet showed A1's screen working on the lifted libraries. That evidence arrived with attempt 3 (-228). The
  acceptance was right, on evidence that came afterwards.
- Not covered by the acceptance: the engine binary arrives through Maven with no size or hash pinned in this
  repository (no Gradle dependency verification file exists under `gradle/`), where the pre-build's route would have
  pinned both through `fetch-pinned.sh`. That is how Compose's Skia already arrives, so it is not new in kind. Whether
  Gradle checks a downloaded file against the hash in the `.module` is not determined, by the coder or by me. A call for
  the planner or the owner, not a defect of this branch.

## 7. Question 5: version fit

- **Kotlin 2.4.20 library, 2.4.21 compiler.** The wrapper's klib manifest says `abi_version=2.4.0`,
  `metadata_version=2.4.0`, `compiler_version=2.4.20`; the 2.4.21 compiler's own standard library manifest says
  `abi_version=2.4.0`, `metadata_version=2.4.0` **[computed: both manifests read]**. Same format version, a newer
  patch reading an older patch's output. C compiled and linked with 0 error lines. I found no sentence in Kotlin's
  documentation that names patch-to-patch klib use; the pages I fetched from JetBrains' documentation repositories did
  not address it. **Supported by the format and by the build; not found stated.**
- **Compose Multiplatform 1.12.1 library, 1.12.2 app.** JetBrains' "Compatibility and versions" page (fetched from
  the `kotlin-multiplatform-dev-docs` repository) sets one condition on libraries: "depend on libraries based on
  Compose Multiplatform only if they are compiled against at least Kotlin 2.1.0" **[read]**. The wrapper meets it.
  The Compose Gradle plugin's own task `checkIosSimulatorArm64MainComposeLibrariesCompatibility` ran inside C's
  `xcodebuild` (C bundle log 1022) and printed nothing before the next task **[read]**.
- **The wrapper's publisher** states an iOS minimum ("Requires iOS 15.5 or later", `getting-started.mdx:91` at tag
  `v0.20.0`) and the linker flags, and nothing about which Kotlin or Compose versions a consumer may use; its README
  shows only badges of the versions it builds with **[read]**. So from the wrapper's side the pairing is **accepted by
  the tools, not stated as supported**. The usual reading, that a library built on one patch runs on the next, is an
  inference.
- **The engine built with a newer SDK.** All 546 members of the archive say `platform iossimulator, sdk 26.5, minos
  15.5` **[computed]**; the app is built with Xcode 26.2's SDK for iOS 16.0. The risks at a full link are references
  to symbols the older SDK's libraries do not export, and at load the same against the older runtime. As section 5
  shows, most of the engine was linked into C's app and the app loaded on the iOS 26.2 simulator, with no error and no
  new warning. **For the simulator the risk did not materialise at link or load.** What it leaves: code paths that run
  only when a map is drawn; the device archive, never linked; and I could not list the archive's outside references
  myself, because the `llvm-nm` here (LLVM 18) could read only 169 of the 546 members' symbol tables (the rest fail
  on newer embedded bitcode), so any list of mine would have been drawn from a sample missing most of the engine.

## 8. Question 6: size and time

### Size

| | B | C | R | Source |
|---|---|---|---|---|
| Framework binary, bytes | 214,879,872 | 319,092,032 | 214,879,872 | framework logs, lines 1380, 1506, 1380 |
| App debug dylib, bytes | 39,911,096 | 52,440,536 | 39,911,096 | bundle logs, line 1340 in each |
| App executable, bytes | 39,640 | 39,640 | 39,640 | bundle logs, line 1339 |
| App bundle, KB by `du -sk` | not printed | 51,820 | 39,044 | C 2154, R 2383 |

- The framework grew by 104,212,160 bytes. It is a static archive that never ships as such. The engine archive inside
  it is 72,793,760 bytes, of which `__bitcode` sections are 40,802,352 bytes and `__text` is 11,226,320 **[computed:
  `llvm-objdump -h` over all 546 members]**; the rest of the archive is symbol and relocation tables and data. No
  member has a `__debug_` section. So most of the framework's growth is neither debug symbols nor shipped code: it is
  embedded bitcode and link-time tables. The remaining 31 MB or so is not measured by anyone; the coder marks its
  attribution to Kotlin code as inferred, and it stays so.
- **The app is the figure that matters, and the logs do show it:** the debug dylib grew by 12,529,440 bytes and the
  bundle by about 12,776 KB (C against R, which builds B's app code). The dylib's growth is linked code and data, the
  engine's (section 5), not debug symbols. The bundle also gained the wrapper's `compose-resources` folder of
  localised strings (C 1338; 32 `values-` lines in C's log, none in B's). The coder's prediction of "a few hundred
  bytes" (`a2-1.md:171`) was wrong, and the report's later sections never had the figure because the job had not run.
- Not determined: the size of a Release build; the device slice; what App Store thinning would deliver; how much of
  the twelve megabytes dead-stripping would remove once a map composable is used in place of the one call.

### Time

| | B | C | R |
|---|---|---|---|
| `app-framework`: Gradle total | 3m 31s (1347) | 13m 57s (1473) | 3m 32s (1347) |
| `app-framework`: link task header to end of build | 2m 11s | 9m 03s | 2m 09s |
| `app-framework`: job start to Gradle's task selection | 48 s | 177 s | about 47 s |
| `app-bundle`: Gradle inside Xcode, same compile and link tasks | 5m 40s (1081) | 4m 31s (1081) | 12m 11s (1081) |
| `app-bundle`: `xcodebuild` start to `** BUILD SUCCEEDED **` | 6m 00s | 4m 46s | 12m 44s |

All **[computed]** from the log timestamps and the jobs lists.

- **"The link grew from about three and a half minutes to about fourteen" is not supported.** It rests on one job
  each. C's framework runner was slow before the link began (177 seconds against 48 to reach the same point), and the
  same link ran again inside C's `app-bundle`, where the whole Gradle build with the engine took 4m 31s, less than B's
  5m 40s without it. R, with no engine, took 12m 11s in its bundle job. The spread between runners is larger than any
  effect of the change that these six jobs can show.
- What can be said: the change adds a download of at least 27 MB of klibs and a larger link; its cost in time is not
  measurable from this sample.

## 9. Question 7: claims in the coder's report that the logs or the tree do not support

1. **"Pulls in nothing else"** (`a2-1.md:104-106`; `MapEngineLink.kt:8-9`; echoed in RECORD -228). Contradicted by
   C's own artifact: 303 engine C functions and over twelve thousand engine C++ symbols are in the app (section 5).
2. **"`cb5ee99`'s link of the whole engine is not shown ... stay A2-2's question"** (`a2-1.md:435-436`). Largely
   shown, for the simulator, by the same artifact.
3. **Size prediction, "a few hundred bytes"** (`a2-1.md:171`). The app's code grew by 12,529,440 bytes.
4. **The link time** (`a2-1.md:419`, and the dispatch's question 6 as it was put to me). Not attributable to the
   change (section 8).
5. **Configuration and row counts** (`a2-1.md:262-265`: 50 and 55 configurations, 365 rows). I count differently (49
   and 53 with dependencies; 294 rows in `:brouter`). The conclusion, zero differences in `:brouter`, is reproduced;
   the figures are not.
6. **Stale, as the dispatch warned:** the title still reads "first report, before any build file changes"; sections 7
   and 8 say `app-bundle` never ran on B or C and that `ios-smoke` and `ios-memory` are not compared; section 7 uses M
   as a stand-in baseline. RECORD -228 and -229 and this review supersede those. A reader of the branch alone would be
   misled.
7. **Reproduced, for the record:** the wrapper's coordinates, version list and `lastUpdated`; the klib sizes and
   hashes; 546 members, 315 `mln_` and 497 HarfBuzz exports; `version.cpp.o` at 520 bytes returning zero; the SDK and
   minimum OS lines; the licences in the POMs; the linker flags in the docs and in the klib's manifest; every gate
   line and line number in its section 7 for the framework jobs and for R's bundle job; the `jvm` and
   `jvm-production` counts and lines.

## 10. What I could not verify

- Why the linker kept most of the engine in the app (section 5): inferred only.
- The engine's full list of outside references, and so whether any is absent from the 26.2 SDK: my tool read 169 of
  546 members. The link and launch on the simulator are the evidence instead.
- Whether Gradle verifies downloaded files against the hashes in a `.module`.
- Any statement by Kotlin's publisher on patch-to-patch klib use; I did not find one, which is not proof there is none.
- The 31 MB of framework growth outside the engine archive.
- Release size, device builds, behaviour on an iPhone, and anything that needs a map to be drawn.
- R's engine jobs on the simulator: never ran.
- The copies of already-succeeded jobs listed under later attempts: judged carried over from identical times and
  runner names in the jobs lists; their logs were not downloaded.

## 11. Departures from the dispatch

- The directory for my clone already existed, as a clean clone of this repository with the right origin and no
  `app-a2-1` branch. I fetched into it and used it; I did not delete and re-clone.
- Beyond the endpoints listed to me, I downloaded three artifact archives with `GET /actions/artifacts/<id>/zip`.
  Reads only; no POST of any kind.
- Kotlin's and Compose's documentation were read from JetBrains' documentation repositories on GitHub (raw files),
  not from the rendered sites.

## 12. The prediction, scored

- **P1, held.** Eight files; additions only in the workflows apart from the branch list; placement as predicted; the
  `!cancelled()` point as predicted.
- **P2, half held.** The gates read as predicted, the count is printed and not gated, and the revert is a true
  control. But I predicted, with the coder, that one small function reaches the app "and no more". The gate proves no
  more than that; the app holds far more. I also predicted the flags' sufficiency would stay unshown: it is largely
  shown, since most of the engine linked with them.
- **P3, held.** Every count and list as predicted. The carried-over logs were judged from the jobs lists, not
  downloaded.
- **P4, held.** `:brouter` unchanged; the lifted libraries do reach A1's running code; all licences permissive;
  notices owed and absent.
- **P5, held, with the risk smaller than I expected.** No statement of support from the wrapper's publisher. The
  newer-SDK risk did not show at link or load on the simulator.
- **P6, right figure, wrong mechanism.** The app did grow by megabytes and the logs show no release size. But the
  growth is the engine's C and C++ code, which I predicted would stay out, not the wrapper's Kotlin code, which is
  almost entirely absent from the app.
- **P7, held and exceeded.** The stale sections as predicted; the one-function claim and the link-time claim I did
  not predict.

## 13. Verdict

**Blocking: none.** The diff is what was disclosed and accepted; no existing gate is weakened; the three new gates
pass on C and fail on a compiled revert for reasons only that revert causes; the engine's four jobs and A1's eight
lines are the same on baseline and change, simulator-checked.

**Should-fix (none needs a change to this branch's code before a merge; each needs saying or recording):**

1. Correct the record and the report: the app does not hold "one small function" of the engine. It holds most of it,
   about twelve and a half megabytes in the debug build, from this step on. The comment in `MapEngineLink.kt:8-9` says
   the opposite and should be corrected when A2-2 next touches that file.
2. Withdraw the link-time figure as an effect of the change. It is runner variance on this sample.
3. Bring the coder's report up to date or mark it superseded where it says `app-bundle` never ran, so the branch does
   not carry a stale account into `app`.
4. Before any build leaves the project: the licence notices for the wrapper, the engine and what the engine bundles
   must ship with the app. Nothing in the tree does that yet.

**Notes:**

- The framework gate could gate on the count it already prints, so that a single stray symbol could not pass it.
- The device target is compiled but never linked, as in A1; with a prebuilt engine per target that gap now matters
  more than it did.
- The engine binary arrives through Maven with no pin in this repository; a ruling on Gradle dependency verification
  would settle it.
- The lifted libraries are evidenced only by A1's one static screen; `kotlinx-serialization` is not exercised at all.
- The printed line is scaffolding that prints on every launch; the coder proposes A2-2 removes it, and nothing has
  ruled on that yet.
- The `a1-3-simulator` artifact now carries a 13 MB symbol listing per run.

**One line:** yes, the evidence supports merging `app-a2-1` into `app` after `app-kotlin`, on the owner's word, with
these caveats stated to the owner: every result is simulator-checked and nothing ran on an iPhone; no map is drawn;
the app already carries most of the map engine (about twelve and a half megabytes more in the debug build), not one
function; four libraries under A1's screen moved to newer versions and only A1's one-colour screen vouches for them;
the build-time cost is unknown; the device build was never linked; and licence notices are owed before any release.
