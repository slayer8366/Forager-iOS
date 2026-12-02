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
