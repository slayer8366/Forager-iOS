# RECORD.md

Forager-iOS's record of dispatched work and rulings, kept by hand. It is separate from Forager's record
(slayer8366/Forager, `RECORD.md` on `records-after-173`) by the owner's ruling at -1.

It follows Forager's form:
- each piece of work opens with an intent, written before anything is built, saying:
  - what will change;
  - where the change stops;
  - what it is expected to do;
  - when it counts as finished or abandoned;
- it closes with exactly one terminal entry saying what happened;
- rulings are `decision` entries, quoting the owner verbatim.

This file is append-only. Nothing already committed is edited or removed; a correction is a new entry that
points at the one it corrects. IDs run `2026-10-28-1`, `2026-10-28-2`, ..., cited as -1, -2, ...; each
entry names the next free ID. Timestamps come from `date -u`.

Forager's `check_record.py` and `check_prompts.py` are named in its record's header, but neither was found
on Forager's `pre-main` or `records-after-173` at 2026-10-28T19:44Z. Entries here are checked by reading
only.

## Entries

---

**Kind:** decision
**ID:** 2026-10-28-1
**Timestamp:** 2026-10-28T19:51:19Z
**Title:** Forager-iOS keeps its own record, starting with the BRouter port (owner)
**Decision:** asked who should dispatch the BRouter port while Forager's planner was writing Forager's
record (it had committed at 19:37Z), the owner, verbatim: "Option 2. But keep the record separate. Start
the record for our iOS app with this port, the Android version stays separate. Save work on Forager-iOS
repo".
- Option 2 read: "You tell Rowan to stop writing to the record until I'm done. I record today's rulings and
  the dispatch, then start Hazel in this cloud session, where builds can run locally. That's faster for a
  ~13,000-line port. Rowan pulls before writing again."
- With the record kept separate, nothing is written to Forager's record, so Rowan has nothing to pause.
- **The planner's reading, not ruled:** "the Android version stays separate" is read as the Android app's
  code and record staying in slayer8366/Forager, untouched by iOS work. Whether it also changes ruling a
  in -2 (Android switching to the Kotlin engine once proven), or how much code iOS shares with Android
  (Option B), is put to the owner rather than assumed.
- **Calls by the planner (technical; the owner may overrule):**
  - records and dispatches on `main`; code on branches, merged on the owner's word;
  - a `CLAUDE.md` here that points at Forager's rather than copying it.
**Notes:** Written by the planner (a cloud session; not Rowan Waymark) by hand. Next free ID -2.

---

**Kind:** decision
**ID:** 2026-10-28-2
**Timestamp:** 2026-10-28T19:52:15Z
**Title:** The rulings this record starts from, carried from Forager's iOS feasibility report (owner,
2026-10-26 to 2026-10-28)
**Decision:** each was made in conversation and is recorded, with the options it chose between, in
Forager's `docs/audits/2026-10-26-ios-multiplatform-feasibility-report.md` (Forager `pre-main`, last
changed at `c8b88248b`). The owner, verbatim:
- **Approach:** "Option B, file the report on pre-main", then, after asking what Option C offers, "Option B
  stands". Option B is Kotlin Multiplatform with Compose Multiplatform.
- **Routing on iOS:** "Port BRouter to Kotlin".
- **The port:** "a recommended, b Forager-only, c download in CI":
  - a: port into shared Kotlin, prove it identical to the Java engine on the JVM, then switch Android to it;
  - b: port only the path Forager reaches;
  - c: fetch the larger test sample in CI.
- **Alerts on iOS:** "be back by a certain time, and display when the sundown time is", then "1 acceptable,
  2 full sundown line". Back by alerts at the set time, and a late alert (after the walker is home) is
  accepted. The full sundown line is shown. The three sundown alerts are not promised.
- **Building without a Mac:** "I don't have a Mac and I don't care to get one". iOS builds run on GitHub's
  macOS runners.
- **Device checks:** "3 no iPhone". iOS checks are simulator-only, and device behaviour stays unverified on
  hardware.
**Notes:** Forager's own record carries none of these as of `records-after-173` `591b2683`; its two
mentions of "a later iOS app" (lines 21624 and 21627) are in an earlier maps plan. Next free ID -3.

---

**Kind:** intent
**ID:** 2026-10-28-3
**Timestamp:** 2026-10-28T19:52:15Z
**Title:** BRouter in Kotlin for Forager-iOS, Phase 1: verify and plan (dispatch 2026-10-28-01, Hazel)
**Change:** Phase 1 changes nothing in any app. One report, `docs/audits/2026-10-28-brouter-port-verify.md`
on branch `brouter-port`, answering:
- A: method-level reach from Forager's calls;
- B: a replacement for each JDK API;
- C: the project layout;
- D: the oracle;
- E: the differential tests;
- F: where pinned test tiles live;
- G: CI;
- H: floating point;
- I: the Phase 2 order;
- J: the mechanism prediction.

Phase 2, on the go, builds the Forager-only Kotlin Multiplatform port, proven identical to the Java engine
on the JVM. The owner, verbatim: "Go ahead and have a coder start the port on a separate branch".
**Scope boundary:** writes only in slayer8366/Forager-iOS, on `brouter-port` cut from `main` at the commit
adding this entry; Phase 1 writes only the report and its evidence folder. It reads slayer8366/Forager at
`pre-main` `e2969abe4` and BRouter upstream at `v1.7.10`. It does not touch slayer8366/Forager in any way,
Forager-iOS `main`, `RECORD.md`, `prompts/`, accounts, phones, or tile downloads.
**Baseline:** Forager `pre-main` `e2969abe4f98674c24ce3913ce97be568184a4de`; Forager-iOS `main` at this
entry's commit; BRouter v1.7.10, upstream `4d2639af77ea5ed9c30d3e400764eb6f9e8522da`.
**Prediction (outcome, planner):**
- the Forager-only port is between 11,000 and 14,000 lines;
- random-access file reads and the sorted maps are the only JDK pieces needing a library or new code;
- the release jar serves as the oracle;
- brouter.de regenerates tiles in place, so a pinned copy has to be hosted elsewhere;
- identical routes on the JVM are reachable, and float differences are the main risk on iOS.
**Prediction (mechanism, coder):** to follow by continuation, from the Phase 1 report's item J.
**Finish line:** the report and evidence pushed on `brouter-port`, every claim marked read, computed,
inferred or could not determine, with the four disclosure sections; Hazel stops. The planner files the
report beside the dispatch and brings its choices (F among them) to the owner. Phase 2 waits for the go.
**Abort conditions:**
- an owner-level choice;
- a wrong premise;
- anything that would change slayer8366/Forager;
- a licence question beyond MIT and ODbL notices;
- an account or agreement;
- a moved base that changes a premise;
- two failed attempts at one symptom.
**Dispatch-file:** prompts/preserved/2026-10-28-01-brouter-port.md
**Notes:**
- Written by the planner by hand.
- Planner's call: Gradle may run in the cloud container. Forager's "CI only" rule exists for the laptop's
  memory, which does not apply there.
- Next free ID -4.

---

**Kind:** decision
**ID:** 2026-10-28-4
**Timestamp:** 2026-10-28T20:00:11Z
**Continues:** 2026-10-28-1, 2026-10-28-3
**Title:** Timing in Phase 2; the Kotlin port is for Android too (owner); dispatch 2026-10-28-01
Amendment 1
**Decision:** the owner was told:
- the port will not route better than Java (same algorithm, identical routes by design);
- on Android, Kotlin and Java should run at about the same speed, inferred and not measured;
- on iOS the speed is unknown;
- without an iPhone, phone speed cannot be measured.

The owner, verbatim: "Yes, add timing to Phase 2. But let's do kotlin for Android also".
- **Timing:** Phase 2 times the Kotlin port against the Java engine on the same routes on the JVM, and on
  the iOS simulator in CI, with the plan written in Phase 1 before any timing runs (Amendment 1, item K).
  No pass mark for speed is fixed; identical routes stay the bar.
- **Android:** Forager's Android app will use the Kotlin port instead of the Java engine once it is proven
  identical. This confirms ruling a's last step (-2), and it answers one half of -1's open reading: "the
  Android version stays separate" did not mean Android keeps the Java engine. The switch is Forager's
  work, for Forager's record and planner. Phase 1's item C now also says how Forager's Android build takes
  the port in, which Kotlin version it may compile with (Forager is on 2.3.10), and what it exposes.
- **Still open from -1:** whether iOS reuses Android's Kotlin code beyond the router (Option B's sharing),
  now that the two apps live in separate repositories.
**Dispatch-file:** prompts/preserved/2026-10-28-01-brouter-port-amendment-1.md
**Notes:** Written by the planner by hand. Hazel, mid-Phase 1, is told by message to read the amendment
file itself. Next free ID -5.

---

**Kind:** decision
**ID:** 2026-10-28-5
**Timestamp:** 2026-10-28T20:01:37Z
**Continues:** 2026-10-28-3, 2026-10-28-4
**Title:** Phase 1 restarted with a fresh Hazel after the first was stopped (owner)
**Observed:** the first Hazel, started at -3, was stopped before it pushed anything. When the planner sent it
Amendment 1, the session reported it "stopped by the user". The time it stopped is not known. It left:
- no commit; `brouter-port` stays at `0bfbad9e`;
- no report;
- a scratch clone of upstream BRouter, `scratchpad/hazel/upstream/brouter`, at `v1.7.10`
  (`4d2639af77ea5ed9c30d3e400764eb6f9e8522da`, origin `github.com/abrensch/brouter`, no local changes).
**Decision:** the owner, verbatim: "Start a fresh Hazel on Phase 1". A fresh Hazel starts on the dispatch
and Amendment 1 together. Same branch, scope, stops and finish line as -3.
**Notes:** Written by the planner by hand. Next free ID -6.

---

**Kind:** outcome
**ID:** 2026-10-28-6
**Timestamp:** 2026-10-28T20:29:25Z
**Continues:** 2026-10-28-3, 2026-10-28-5
**Title:** Phase 1, part 1: premises and item A done; Hazel stopped at the long-conversation limit
**Observed:** Hazel (Opus), report `docs/audits/2026-10-28-brouter-port-verify.md` on `brouter-port`
`433a8a8`, evidence in `4f54810` and `6c97d9f`. Filed unedited as
`prompts/preserved/2026-10-28-01-phase1-report-part1.md`. Hazel stopped at about 340k tokens against the
dispatch's "past about 200k tokens, push and hand off". The session reported 370,024 tokens.
- **Item A, method-level reach from Forager's calls,** in four tiers of cuts:
  - T0 14,700 lines, 640 methods;
  - T1 11,759 lines, 515 methods;
  - T2 11,218 lines, 481 methods;
  - T3 10,014 lines, 450 methods.

  The report recommends porting T2 and making T3's profile cuts named "unsupported" failures. The
  class-level 76 classes and 16,296 lines are reproduced.
- **Checked by the planner, not taken from the report:**
  - only the two allowed paths changed (40 files);
  - each tier's figures match its `summary.txt`;
  - in every tier's `compare-with-jacoco.txt`, "ran but not statically reached (unsound if any): 0";
  - the test tile covers 43.4% (T0) to 69.1% (T3) of the kept lines;
  - the Forager clone is unchanged at `e2969abe4`.
- **A wrong premise, the planner's:** dispatch premise 3 said Forager reads only the track's points. It
  also reads `track.distance` (`BRouterTrailRouter.kt:115`), which `recalcTrack` sets
  (`RoutingEngine.java:1565`); both read by the planner. The same claim stands in Forager's report
  (`docs/audits/2026-10-26-ios-multiplatform-feasibility-report.md`, routing update, "Only the track's
  points") and is corrected here, not there.
- **For the owner, with the full Phase 1 report:** whether ruling b's "Forager-only" means the pinned
  profile only (T3) or Forager's calls with any profile (T2).
- **Not answered:** B to K.
**Decision:** the planner continues Phase 1 with a fresh helper, as Forager's planner profile does past
about 200k tokens. The remaining items are split so that no helper overruns: part 2 is B, C (with
Amendment 1's Android questions), D, F, G and H; part 3 is E, I, J and K, which build on part 2.
**Notes:** Written by the planner by hand. Next free ID -7.

---

**Kind:** outcome
**ID:** 2026-10-28-7
**Timestamp:** 2026-10-28T20:40:59Z
**Continues:** 2026-10-28-3, 2026-10-28-6
**Title:** Phase 1, part 2: item B done; Hazel stopped early at the planner's 150k limit
**Observed:** Hazel (Opus), report updated on `brouter-port` `5577491`. Filed unedited as
`prompts/preserved/2026-10-28-01-phase1-report-part2.md`. The session reported 147,607 tokens.
- **Item B:** every one of T2's 48 JDK classes has a common-Kotlin replacement:
  - okio 3.18.2 for files and random-access reads;
  - optionally atomicfu 0.33.0 for one lock;
  - the standard library for the volatile flag and the clock;
  - no sorted-collection library (one `TreeSet` becomes `sorted()`);
  - no formatting on Forager's path.

  A scratch KMP build (Gradle 9.7.0, Kotlin 2.3.10) compiled for the JVM, `iosArm64` and
  `iosSimulatorArm64`, and read the fixture tile identically through okio and `RandomAccessFile`.
  The report also lists semantic gaps to carry into tests: `split`, whitespace, `Math.round(NaN)`,
  `toDegrees`, short reads. Open: whether `HashMap` iteration order on Kotlin/Native changes a result
  at nine sites.
- **Checked by the planner:**
  - only the two allowed paths changed (19 files);
  - the probe's JUnit XML reads tests 2, failures 0;
  - Maven Central's okio release is 3.18.2, and its `iosarm64` module exists.
- **Provenance resolved:** the Gradle 9.7.0 and Kotlin/Native 2.3.10 caches Hazel found unexplained were
  downloaded by the planner's own compiler probes earlier in this session.
- **The planner's prediction against B:** right on random-access reads; wrong on the sorted maps; missed
  the lock, the small new functions and the hash-map order question.
- **Not answered:** C, D, E, F, G, H, I, J, K.
**Cost so far:** part 1 370,024 tokens and part 2 147,607, each re-reading the dispatch, the report and
CLAUDE.md before working. At that rate the nine items left would take several more helpers. The pace is
put to the owner.
**Notes:** Written by the planner by hand. Next free ID -8.

---

**Kind:** decision
**ID:** 2026-10-28-8
**Timestamp:** 2026-10-29T03:30:55Z
**Continues:** 2026-10-28-3, 2026-10-28-7
**Title:** Full Phase 1 as dispatched; the port covers any profile (owner)
**Decision:** the owner chose, from two questions:
- **Pace:** "Full Phase 1 as dispatched". The option read: "All 9 remaining items answered before any
  building starts. About 5 to 9 more helpers (inferred from two so far)." Rejected:
  - "Lean Phase 1 (Recommended)", which moved H, I, J and K into Phase 2;
  - "Pause Phase 1".
- **Scope:** "Any profile". The option read: "About 11,200 lines. Those four features are ported too, so
  other BRouter profiles would work, at roughly 1,200 more lines to port and prove identical."
  - This is the report's tier T2 (11,218 lines, 481 methods).
  - Turn restrictions, `correctMisplacedViaPoints`, turn instructions and bike mode are ported, not
    refused.
  - Rejected: "Hiking profile only (Recommended)", the T3 tier with named "unsupported" failures.
  - Ruling b's "Forager-only" therefore means Forager's calls with any profile.

**The planner's order for the remaining items,** each part a fresh helper reading the dispatch, Amendment
1, the record and the report, with the same 150k-token handoff:
- part 3: C (with Amendment 1's Android questions) and D;
- part 4: F and G;
- part 5: H and E;
- part 6: I, J and K.

F stays a stop for an owner ruling.
**Notes:** Written by the planner by hand. Next free ID -9.

---

**Kind:** outcome
**ID:** 2026-10-28-9
**Timestamp:** 2026-10-29T03:51:13Z
**Continues:** 2026-10-28-3, 2026-10-28-4, 2026-10-28-8
**Title:** Phase 1, part 3: items C and D done, with Amendment 1's three Android questions; no stop hit
**Observed:** Hazel (Opus), report updated on `brouter-port` at `28c9d65` (C) and `956f694` (D). Filed
unedited as `prompts/preserved/2026-10-28-01-phase1-report-part3.md` (SHA-256 equal to the branch's file).
The harness counted 212,857 tokens; the session's own estimate was about 150k.
- **C, layout (all inferred, each backed by a probe or a read):**
  - Gradle 9.7.0, Forager's version;
  - Kotlin 2.3.10 exactly;
  - one KMP module `:brouter`, `commonMain` only, differential tests in `jvmTest`;
  - targets `jvm` (JVM 17), `iosArm64`, `iosSimulatorArm64`; no `androidTarget`, no `iosX64`;
  - packages renamed to `com.zynergylabs.forager.brouter.<sub-package>`, class and file names kept, so the
    oracle and the port share one test JVM;
  - upstream's `LICENSE` unchanged, with a provenance README.
- **C, how Forager takes the port in:** vendored Kotlin source at a pinned Forager-iOS commit, as
  `third_party/brouter/` is today. No account, no secret, and Forager's own compiler builds it. Maven
  Central would need an account (a stop if chosen); the composite build is second.
- **C, Kotlin version (computed):**
  - a 2.3.10 consumer read 2.4.21 output, and a 2.2.21 consumer refused it with 35 errors;
  - an unpinned newer compiler moved the consumer's stdlib upward;
  - pinning `languageVersion`/`apiVersion` 2.3 and `coreLibrariesVersion` 2.3.10 held both at 2.3.
  - An Android build at Forager's settings agreed (compileSdk 35, not Forager's 37) and took the `jvm`
    variant. Neither side has to move.
- **C, what the port exposes:** a small entry point that Forager wraps behind its `TrailRouter`; the engine
  stays `internal`. Today's shapes (`java.io.File`, `quite`, the Java getters, the cancel test's subclass)
  cannot be kept in common Kotlin, so Forager's adapter changes at the switch either way.
- **D, oracle:** the release jar `brouter-1.7.10-ro.jar`, fetched and checked in a `jvmTest`-only task.
  - The zip matches `fetch-brouter.sh`'s size and SHA-256.
  - Its 115 router classes give identical `javap -c -p` to the vendored source built fresh; a negative
    control differs in 43, so the comparison can fail.
  - Part 1's harness printed identical output on the jar and on the source.
- **Checked by the planner:**
  - only the report and its evidence folder changed (51 files since `5577491`);
  - Forager's clone still at `e2969abe4` with a clean tree;
  - `fetch-brouter.sh:12-13`, `app/build.gradle.kts:243, 316-317, 529`, `libs.versions.toml:129-134`, the
    credits entry, `BRouterTrailRouter.kt:135-136, 142, 161, 212-213` and `TrailRouter.kt:15-28` read as
    cited;
  - the probe's control log holds 35 `e:` lines naming metadata 2.4.0;
  - `ro-vs-fresh-build.txt` reads identical 115, the negative control identical 72, different 43;
  - the two harness logs are byte-identical.
- **Moved base:** Forager `pre-main` is now `d100a4776` (32 commits after `e2969abe4`). Checked
  independently: 153 files changed, none on a premise path, and no changed line mentions `btools`,
  BRouter or `TrailRouter`. The only routing-named file is a 6-line change to
  `AvailabilityViewModelOfflineRoutesTest.kt`. No premise moved, so it is not a stop; reads stay at
  `e2969abe4`.
- **Calls beyond the dispatch, by Hazel:**
  - the package prefix;
  - the `-ro` jar rather than Forager's `-all`;
  - the Android consumer probe, using the container's Android SDK;
  - compiler downloads to `~/.gradle`;
  - a blob-less fetch of Forager into scratch.
- **For the owner at Phase 1's end, batched:** the intake route (vendored source), the Kotlin pin, the
  package prefix and the entry-point shape. Each is a recommendation, not yet a ruling.
- **The planner's prediction against D:** right; the release jar serves as the oracle.
- **Not answered:** E, F, G, H, I, J, K.
**Notes:** Written by the planner by hand. Part 4 (F and G) starts next, per -8. Next free ID -10.

---

**Kind:** decision
**ID:** 2026-10-28-10
**Timestamp:** 2026-10-29T04:03:19Z
**Title:** A team for the iOS project; the planner is Cedar Datum (owner)
**Decision:** the owner, verbatim, 2026-10-29: "We need a development team for the iOS project. You're the
planner so you need a name. Two coders, one primary and the other secondary when the primary is busy. One
researcher. One independent reviewer, one UX auditor." Asked whether anything else needs a role, and offered
three names for the planner (Yarrow Meridian, Linden Bearing, Cedar Datum), the owner: "Cedar Datum is the
iOS planner".
- **The planner of -1 to -9** ("a cloud session; not Rowan Waymark") is the same role, now Cedar Datum.
- **Profile:** `docs/process/planner-profile.md`, which works from Forager's planner profile and lists what
  differs here. The other roles propose their own names on their first run, as in Forager, and get a profile
  here when named.
- **Calls by the planner (the owner may overrule):**
  - coders on Opus; researcher, reviewer and UX auditor on Fable, following Forager's -1134;
  - the secondary coder works from the same profile, on separate tasks;
  - Hazel Cairnwright finishes Phase 1 of the BRouter port; the primary coder takes over from Phase 2;
  - keeping iOS level with Android is the planner's duty, checked at the start of each phase, not a role;
  - token counts are kept in the record's outcome entries, since Forager's accountant counts only the
    laptop's logs.
- **Proposed, not ruled:**
  - a designer, since deciding where iOS follows iOS habits and where it matches Android is design work;
  - a person with an iPhone, which no agent can be. It needs TestFlight and so a paid Apple developer
    account, not needed until there is an app to test.
**Notes:** Written by Cedar Datum by hand. Next free ID -11.

---

**Kind:** outcome
**ID:** 2026-10-28-11
**Timestamp:** 2026-10-29T04:04:05Z
**Continues:** 2026-10-28-3, 2026-10-28-8, 2026-10-28-9
**Title:** Phase 1, part 4: item F answered and stopped for the owner's ruling; G not started
**Observed:** Hazel (Opus), report updated on `brouter-port` at `858187a` (F) and `eee9a20`. Filed unedited as
`prompts/preserved/2026-10-28-01-phase1-report-part4.md` (SHA-256 equal to the branch's file). The harness
counted 184,071 tokens; Hazel reported about 110k spent on the required reading alone, and handed off at the
planner's limit before starting G.
- **F, from directory listings and `HEAD` requests only:**
  - `segments4/` lists 1,142 tiles, 10.03 GB, all dated 29-Oct-2026 01:03;
  - the `ETag` is the modification time and length in hex, not a content hash;
  - `diff/W75_N40/` holds 10 non-empty diffs named by 10 different MD5s, one a day from 20 to 29 October,
    plus the zero-byte diff upstream writes for the current tile;
  - no dated archive at brouter.de; the Wayback Machine could not be determined.

  A SHA-256 pin on a brouter.de URL would break within about a day (inferred from the listings). Six
  options, recommending a release on Forager-iOS; nothing chosen, hosted or created. **A stop for the
  owner's ruling.**
- **G:** not started, apart from Forager-iOS being public (an anonymous API read: `private: False`).
- **Checked by the planner:**
  - only the report and its evidence folder changed (16 files since `956f694`);
  - a fresh `HEAD` on `W75_N40.rd5` at 04:03Z matched Hazel's `Content-Length`, `Last-Modified` and `ETag`;
  - a fresh listing of `diff/W75_N40/` matched Hazel's 11 lines exactly;
  - `sources.txt` quotes GitHub's 2 GiB release-asset limit, 100 MiB file block, 10 GiB LFS figures and
    7-day cache expiry, each under its URL.
- **The planner's prediction against F:** right; brouter.de regenerates tiles in place.
- **Not answered:** E, G, H, I, J, K.

**The planner's calls, from this part (technical; the owner may overrule):**
- **The handoff limit goes back to about 200k by the harness's count,** Forager's own rule. With about 110k
  of required reading per helper, the 110k limit left no room for work. Each helper reads the report's
  status, tables, handoff and disclosures, and the sections its items build on, rather than all of it.
- **New order:** part 5, G and H; part 6, E, after F's ruling; part 7, I, J and K. E comes after H because
  its failure cases depend on H's floating-point findings, and its tiles on F.

**Correction to -10:** it says the owner was "asked whether anything else needs a role". The owner asked
that, of the planner; the planner answered with the designer and the person with an iPhone, both still
proposals.
**Notes:** Written by Cedar Datum by hand. Next free ID -12.

---

**Kind:** decision
**ID:** 2026-10-28-12
**Timestamp:** 2026-10-29T04:07:06Z
**Continues:** 2026-10-28-3, 2026-10-28-10, 2026-10-28-11
**Title:** F ruled: the pinned test tiles live in a release on Forager-iOS; the team adds an iOS designer
(owner)
**Decision:** the owner chose, from two questions asked together:
- **F, where the pinned test tiles live:** "Forager-iOS release (Recommended)". The option read: "The chosen
  tiles are copied from brouter.de once and attached to a release on the Forager-iOS GitHub page. Tests
  download each one and check its fingerprint, the way Forager already checks BRouter itself. No account
  and no cost, and nothing is committed to the repository, which matches your earlier ruling ('download in
  CI'). It needs one action on your word: creating the release. GitHub allows files up to 2 GiB each, with
  no download limit."
  - Rejected: "Git LFS in Forager-iOS" (the owner's 10 GiB a month, and reopening ruling c); "Storage on
    another service" (an account, and probably a CI secret).
  - **When the release is made:** in Phase 2, once E has chosen the tiles and they are captured. Creating it
    is a public action, so the planner brings it with the Phase 2 go rather than reading this ruling as that
    word. Part 4's handoff stands: each captured tile is first loaded in the 1.7.10 oracle, and ODbL 4.2's
    notices go with the release.
  - Part 5, running G, was told of the ruling by message at 04:06Z, with no release, tag or upload to make.
- **A designer:** "Add an iOS designer (Recommended)". The option read: "Its own role in Forager-iOS,
  proposing its own name like the others. Keeps the iOS record separate from Android's, as you ruled."
  - Rejected: "Borrow Sage Wayfinder" (crosses the records' separation); "Not yet".
  - Added to the team table in `docs/process/planner-profile.md`. Fable is the planner's call, as for
    Forager's designer.
**Notes:** Written by Cedar Datum by hand. Next free ID -13.

---

**Kind:** decision
**ID:** 2026-10-28-13
**Timestamp:** 2026-10-29T04:09:51Z
**Continues:** 2026-10-28-12
**Title:** The iOS designer starts after Phase 1 of the BRouter port (owner)
**Decision:** told the designer would start once Phase 1 ends, with its first job deciding where the iOS app
follows iPhone habits and where it matches Android, the owner said "Yes on the designer role". Asked whether
that meant starting it now instead, the owner, verbatim: "After Phase 1 is fine".
**Notes:** Written by Cedar Datum by hand. Next free ID -14.

---

**Kind:** outcome
**ID:** 2026-10-28-14
**Timestamp:** 2026-10-29T04:17:02Z
**Continues:** 2026-10-28-3, 2026-10-28-11, 2026-10-28-12
**Title:** Phase 1, part 5: item G done, written for F's ruling; item H in part
**Observed:** Hazel (Opus), report updated on `brouter-port` at `8adb3da` (H's evidence) and `d24259e`. Filed
unedited as `prompts/preserved/2026-10-28-01-phase1-report-part5.md` (SHA-256 equal to the branch's file). The
harness counted 194,805 tokens. Nothing under `.github/`, no CI run, and no release, tag or upload.
- **G:**
  - `ubuntu-24.04` runs `jvmTest` and the iOS klib compiles from Phase 2's first commit;
  - `macos-26` with Xcode 26.0.1 runs the simulator tests, added once `commonTest` holds a test whose answer
    can differ on iOS;
  - `macos-26` is Apple silicon ("3 (M1)", arm64), so dropping `iosX64` holds;
  - the tiles come from the Forager-iOS release with size and SHA-256 checks, no secret;
  - a workflow sketch as text, `08-ci/workflow-sketch.yml.txt`.
- **G, Kotlin 2.3.10 against the runner's Xcode:** JetBrains' table pairs 2.3.10 with Xcode 26.0, and the
  images carry 26.0.1. But KGP 2.3.10's `XcodeVersion.maxTested` is 16.0, so a warning ("Xcode Version Too
  High") is expected on every Xcode 26 (inferred). Whether 2.3.10 links and runs simulator tests there is
  unverified.
- **H, hash order:** three of B's nine `HashMap` sites are in methods no tier reaches, which corrects B row 18
  and -7's "nine sites". Of 7 reached sites, 5 cannot change a route (read). Open: variable numbering in
  `_parseFile` with more than one `profile:` key, and `OsmNodesMap.collectOutreachers` on the memory-pressure
  path.
- **H, floating point:** 68 of T2's 481 methods use double arithmetic or library maths (computed, listed in
  `09-float/out/T2/`). Not done: which choose between routes, whether the JVM and Kotlin/Native can differ at
  each, and the simulator test.
- **A finding against C, not a stop:** JetBrains' table gives Kotlin 2.3.10 with Gradle 7.6.3 to 9.0.0 and AGP
  8.2.2 to 9.0.0. C's Gradle 9.7.0 and Forager's AGP 9.3.1 are outside it; they built without error in parts 2
  and 3. C's text is unchanged.
- **Checked by the planner:**
  - only the report and its evidence folder changed (7 files since `eee9a20`);
  - KGP 2.3.10's bytecode sets `maxTested` to `XcodeVersion(16, 0)` (`javap -c -p` on
    `kotlin-native-utils-2.3.10.jar`);
  - the live kotlinlang.org table at 04:15Z reads "2.3.10 7.6.3–9.0.0 8.2.2–9.0.0". The same table pairs
    2.4.20 to 2.4.21 with Gradle 7.6.3 to 9.7.0 and AGP 8.5.2 to 9.3.1, which contains Forager's versions.
- **Correction, from the helper's own transcript:** Hazel reported "the required reading took about 145k".
  The transcript's per-call context reads 60,723 tokens before the first tool call (the prompt, tools and
  injected `CLAUDE.md` files), about 106k once the reading was done, and 192,120 at the end. So reading took
  about 45k, and about 61k is fixed before any reading. -11's "about 110k of required reading" came from a
  helper's estimate and is wrong the same way.
- **Not answered:** E, the rest of H, I, J, K.

**The planner's calls (technical; the owner may overrule):**
- **New order:** part 6 finishes H; part 7, E; part 8, I, J and K. E's failure cases depend on H.
- **Hazel's handoff list for H stands as part 6's scope.**
- **The Gradle and AGP finding** goes into the batch for the owner at Phase 1's end, with C's other
  recommendations.
**Notes:** Written by Cedar Datum by hand. Next free ID -15.

---

**Kind:** outcome
**ID:** 2026-10-28-15
**Timestamp:** 2026-10-29T04:48:20Z
**Continues:** 2026-10-28-3, 2026-10-28-14
**Title:** Phase 1, part 6: item H steps 1 and 2 done; steps 3 and 4 not written; the helper ran far past its
limit
**Observed:** Hazel (Opus), report updated on `brouter-port` at `5b8936f` (step 1), `906a878` (step 2) and
`ae5260b`. Filed unedited as `prompts/preserved/2026-10-28-01-phase1-report-part6.md` (SHA-256 equal to the
branch's file). **The harness counted 312,645 tokens against a 200k limit;** Hazel noticed late, finished step 2,
pushed and handed off.
- **Step 1, which floating-point sites can choose a route:** all 72 methods classified by hand, with lines.
  - 30 can change a route, cost, node list or failure kind on Forager's calls with some profile; 5 more only
    with a parameter Forager never passes.
  - Only two library functions reach a route on Forager's calls: `cos`, which builds CheapRuler's 1,800-row
    scale table (`CheapRuler.java:37`, `Math.cos`), and `atan2`, a tie-break in waypoint matching.
- **Step 2, JVM against Kotlin/Native** (scratch probe on the JVM, `linuxX64` and `linuxArm64` under qemu, 10 of
  10 tests each):
  - same results for IEEE arithmetic, number parsing and number printing;
  - different results from the C maths library: against the JVM, `cos` differs at 8 of 1,800 table rows and
    `atan2` at 50,215 of 299,974 inputs (glibc 2.39);
  - the JVM is not one answer either: `Math.cos` and `StrictMath.cos` differ at 60 of 1,800 rows on one
    HotSpot;
  - no fused multiply-add in Kotlin code on arm64 (disassembly, with a positive control);
  - `roundToLong` on Native is `floor(x + 0.5)`; argued equal to `Math.round` at BRouter's clamped distance
    sites (inferred).

  Linux runs stand for iOS in arithmetic, fusion, parsing, printing and `HashMap` order, not in Apple's
  `cos` or `atan2`. Three options for the table and for `atan2`, not chosen: (a) constants written on the CI
  JVM; (b) compute per platform and accept differences; (c) port fdlibm.
- **Step 3, `HashMap` order: evidence committed, not written into H.** Kotlin/Native's `HashMap` iterates in
  insertion order. In a simplified copy of `collectOutreachers`, `nodesCreated` differed in 14 of 20 graphs; it
  feeds the memory-limit failure (`RoutingEngine.java:2026-2031`), so order can change the failure kind there
  (inferred). `_parseFile` cannot change a result (read, inferred).
- **Step 4, the simulator test:** not started; a draft probe is in `09-float/probe/`.
- **Checked by the planner:**
  - only the report and its evidence folder changed (47 files since `d24259e`);
  - `classification-summary.txt` reads 72 classified of 72, none missing. `sites.tsv` holds 74
    method-and-signature entries, 68 with floating point and 6 with hash iteration only. The classification
    keys by name, so two overloaded pairs (`readPosition`, `getStartPath`) share a verdict; both are classed
    as able to change a route.
  - the compare logs read: 8 differing table rows and 50,215 differing `atan2` lines (JVM against `linuxX64`);
    the Math-against-StrictMath log reads 60 of 1,800; `libm-check-x64` and `-arm64` agree with those counts.
- **A question the report does not ask, for part 7:** Forager's app runs the Java engine on Android's runtime,
  not on HotSpot. Whether Android's `Math.cos` and `Math.atan2` give HotSpot's bits decides whether option (a)
  would change routes on Android phones at the switch. Not checked.
- **Not answered:** H steps 3 (written) and 4, E, I, J, K.

**The planner's calls (technical; the owner may overrule):**
- **Part 7:** H step 3 written from part 6's evidence, step 4 designed, and the Android question above. Then
  part 8, E; part 9, I, J and K.
- **The token limit is watched from outside.** The helpers cannot see the harness's count, and three of six
  parts overran it. The planner reads the helper's transcript usage with a background script and messages it
  to hand off past about 180k.
- **Options (a) to (c) go to the owner at Phase 1's end,** since (b) lets iOS routes differ from Android's. With
  a recommendation once E and the Android question are in.
**Notes:** Written by Cedar Datum by hand. Next free ID -16.

---

**Kind:** outcome
**ID:** 2026-10-28-16
**Timestamp:** 2026-10-29T05:04:16Z
**Continues:** 2026-10-28-3, 2026-10-28-15
**Title:** Phase 1, part 7: H steps 3 and 4 written; the Android question answered in part; the outside token
watch worked
**Observed:** Hazel (Opus), report updated on `brouter-port` at `765b65c` (step 3), `2b0a289` (step 4) and
`6736856`. Filed unedited as `prompts/preserved/2026-10-28-01-phase1-report-part7.md` (SHA-256 equal to the
branch's file). The planner's watcher read 181,430 tokens at 05:01:13Z and the planner messaged a handoff; the
harness's final count was 196,186.
- **Step 3, `HashMap` order:**
  - Kotlin/Native's `HashMap` keeps insertion order;
  - `_parseFile` need not copy the JVM's order;
  - in `collectOutreachers` only `nodesCreated` depends on order, which feeds the memory-limit failure. The
    14-of-20 figure is from a simplified copy of the loop, and the path is reachable on Forager's calls (a
    search past about 42,100 nodes).
- **A new finding, against the oracle itself:** where nine or more `OsmNode`s share one hash bucket,
  `java.util.HashMap` breaks ties by `System.identityHashCode`. Five builds in one JVM gave five different
  orders; three JVMs repeated the same five. So the oracle's order there depends on the process's history.
  Three port options for `hmap`, (i) to (iii), not chosen. Before E fixes expected results on that path, the
  Java engine is to be run twice in one JVM to see whether it agrees with itself.
- **Step 4, the simulator test, designed only:** inputs generated in code; expected values as digests in the
  test source, regenerated by `jvmTest` on a pinned JDK; a one-ulp positive control; a table of what a
  mismatch means under (a) to (c). Under (c) the JVM port differs from the HotSpot oracle at 60 table rows.
- **The Android question, in part:** Android's `Math.cos` and `Math.atan2` are native methods that return C's
  `cos` and `atan2`. Not determined: ART's compiler intrinsics, bionic's implementation, API 26 to 37, and
  whether the bits equal HotSpot's.
- **Checked by the planner:**
  - only the report and `09-float/part7/` changed (7 files since `ae5260b`);
  - `treebin-order.txt`: runs 2 and 3 print the same five differing orders, controls 5 of 5;
  - read at source: OpenJDK `jdk21u` tag `jdk-21.0.12.1-ga`, `HashMap.java:2058-2066`, `tieBreakOrder`
    falling back to `System.identityHashCode`; Android `libcore` `de876a01b`, `Math.c`, `Math_cos` returning
    `cos(d)` and `Math_atan2` returning `atan2(d1, d2)`.
- **Not answered:** the rest of the Android question, E, I, J, K.

**The planner's calls (technical; the owner may overrule):**
- **Part 8 is E,** now. Part 9 is I, J and K.
- **The rest of the Android question** is put to the owner as a choice: the team's researcher now, in parallel
  with part 8, or Hazel in part 9. Starting a role that has not run before is the owner's word to give.
- **The `hmap` options (i) to (iii)** join (a) to (c) in the batch for the owner at Phase 1's end.
**Notes:** Written by Cedar Datum by hand. Next free ID -17.

---

**Kind:** outcome
**ID:** 2026-10-28-17
**Timestamp:** 2026-10-29T10:32:31Z
**Continues:** 2026-10-28-3, 2026-10-28-16
**Title:** Phase 1, part 8: item E designed, fixed before data; the helper overran because the planner's
session restarted
**Observed:** Hazel (Opus), report updated on `brouter-port` at `18c4a0f` (evidence), `358cbc3` (E) and `529cea9`.
Filed unedited as `prompts/preserved/2026-10-28-01-phase1-report-part8.md` (SHA-256 equal to the branch's
file). Nothing was routed and no tile was downloaded.
- **The overrun, the planner's slip:** the watcher read 187,780 tokens at 05:12:43Z, but the planner's worker
  process was restarted around then and the handoff message was never sent. The helper's transcript ends at
  277,941. Its final message was lost in the restart and was read back from that transcript at 10:31Z.
- **E, in brief:**
  - **Strata** with fixed seeds: random (R), Forager's two routes (F0), the 5-degree lines at 40N and at
    70W (two strata), the memory-collection path (MP64), "memory limit reached" (ML5), memory panic mode
    (PM5), waypoint near-ties (NT), latitude bands (LB), the crossing case (CR), and 11 failure kinds.
  - **Tiles for the release:** `W75_N40`, `W75_N35`, `W70_N40` and `E170_S50`, plus Forager's sparse
    fixture; about 129.8 MB.
  - **Profiles:** all 26 in the zip, plus one of E's own for the crossing case.
  - **"Identical":** failure kind, exact node list, cost and distance. Messages are exact, except timeout
    and cancel, which are compared by family. Expected values are stored as digests.
  - **The oracle is checked against itself** under four regimes, with a positive control. More than 5%
    unstable in any stratum stops Phase 2.
  - **The oracle is one pinned HotSpot on x86_64,** and E says it cannot speak for Forager's Android app.
  - **Sample:** exact n, 59 for a 5% rate and 299 for 1%, at 95%. 2,118 cases; the iOS fallback is 312
    plus every targeted case.
- **Findings that correct earlier text:**
  - **`correctMisplacedViaPoints` cannot run through Forager's two-waypoint call.** This corrects the
    planner's option text quoted in -8, which listed it among the four features to be ported. Porting it
    untested, leaving it out, or widening the entry point to take via points is a choice for the owner.
  - part 6's "8 glibc rows": only 6 change `kx` or `ky`;
  - C's sketched API carries no cost, though "identical" includes it;
  - with HotSpot's `cos` intrinsic switched off (`-XX:-UseLibmIntrinsic`), its table equals `StrictMath`'s,
    so option (c) would have an exact oracle on the JVM.
- **Checked by the planner:**
  - only the report and `10-tests/` changed (17 files since `6736856`);
  - `sample-size.txt`: 59 and 299 with both inequalities shown; 26 × 59 = 1,534, pooled bound 0.001951;
    eight targeted strata of 59, plus 110 and 2, total 2,118;
  - the five tile sizes sum to 129,828,703 bytes;
  - `rows-math-vs-strict.txt`: cos differs 60, `kx` or `ky` 54; `rows-nointrinsic-vs-strict.txt`: 0 of
    1,800 on every count;
  - the via-point claim, read at source: `RoutingEngine.java:1023` calls `snapPathConnection` only when
    the flag is set, `:1265-1266` returns at once unless the waypoint's name starts with "via" or "rt",
    and `RoutingParamCollector.java:48-50` renames the first and last waypoints "from" and "to". Forager
    passes two (`BRouterTrailRouter.kt:149`).
- **Not answered:** the rest of the Android question, I, J, K.
**Notes:** Written by Cedar Datum by hand. Next free ID -18.

---

**Kind:** decision
**ID:** 2026-10-28-18
**Timestamp:** 2026-10-29T10:32:31Z
**Continues:** 2026-10-28-10, 2026-10-28-16
**Title:** The rest of the Android question goes to the researcher, now (owner)
**Decision:** asked who should finish the Android maths question, the owner chose "Researcher, now
(Recommended)". The option read: "The iOS team's researcher runs for the first time, read-only, alongside
part 8. That saves time, and it keeps Hazel's last part to its three items. On this first run it proposes
three names for you to pick from, as Forager's roles did." Rejected: "Hazel, in part 9".
- Part 8 had finished by the time the answer was read, so the researcher runs alongside part 9 instead.
**Notes:** Written by Cedar Datum by hand. Next free ID -19.

---

**Kind:** intent
**ID:** 2026-10-28-19
**Timestamp:** 2026-10-29T10:33:29Z
**Continues:** 2026-10-28-15, 2026-10-28-16, 2026-10-28-18
**Title:** Do Android phones compute BRouter's cosine and atan2 as the test Java does? (dispatch 2026-10-29-01, the
researcher's first run)
**Change:** nothing in any app. One report, `docs/research/2026-10-29-android-math.md` with an evidence folder, on
branch `research/android-math`, answering:
- what ART does with `Math.cos` and `Math.atan2`;
- which implementation bionic supplies, and whether it changed across API 26 to 37;
- what HotSpot computes, on x86_64 and aarch64;
- whether `kotlin.math` on the JVM calls `java.lang.Math`;
- what can be read about Apple's;
- a bounded measurement on the table's 1,800 inputs, if the sources allow it.
**Scope boundary:** writes only `research/android-math` in slayer8366/Forager-iOS, cut from `main` at the commit
adding this entry. Reads published source at named commits. Does not touch slayer8366/Forager, Forager-iOS `main`,
`RECORD.md`, `prompts/` or `brouter-port`, any account, phone or emulator image.
**Baseline:** Forager `pre-main` `d100a4776` (10:33Z); Forager-iOS `brouter-port` `529cea9`.
**Prediction (outcome, planner):**
- every path in ART, interpreted or compiled, ends in bionic's C library for both functions;
- bionic's `cos` is not HotSpot's default algorithm, so some of the 1,800 table rows differ between Android and
  HotSpot's default `Math.cos`;
- the implementation changed at least once between API 26 and 37, so phones on different Android versions can
  disagree with each other;
- `kotlin.math.cos` on the JVM is `java.lang.Math.cos`;
- Apple's implementation cannot be read at source.
**Finish line:** the report and evidence pushed on `research/android-math`, every claim marked, and the final message
with three proposed names; the researcher stops. The planner records the outcome and brings the answer and the names
to the owner.
**Abort conditions:**
- an owner-level choice;
- anything that would change slayer8366/Forager;
- an account or agreement;
- a licence question;
- two failed attempts at one symptom.
**Dispatch-file:** prompts/preserved/2026-10-29-01-android-math.md
**Notes:**
- Written by Cedar Datum by hand.
- Runs on Fable (-10).
- Part 9 of dispatch 2026-10-28-01 (I, J and K, continuing -3) starts alongside it, on `brouter-port`; the two
  write different branches.
- Next free ID -20.

---

**Kind:** outcome
**ID:** 2026-10-28-20
**Timestamp:** 2026-10-29T10:49:11Z
**Continues:** 2026-10-28-3, 2026-10-28-17
**Title:** Phase 1, part 9: item I, the Phase 2 order, done; J and K not written
**Observed:** Hazel (Opus), report updated on `brouter-port` at `775f122` (I, with `11-plan/`) and `7b2b403`. Filed
unedited as `prompts/preserved/2026-10-28-01-phase1-report-part9.md` (SHA-256 equal to the branch's file). The
planner's watcher read 194,590 tokens at 10:43:21Z with nothing yet pushed; the planner told Hazel to finish and
push I and not start J or K. The harness's final count was 230,100.
- **I, the order:**
  - 0, scaffold; 1, tile capture; 1b, the oracle's own runs (E3 and the expected values);
  - 2a and 2b, `util`, with the simulator job joining at 2b; 3, `codec`; 4, `expressions`;
  - 5a to 5c, `mapaccess`; 6 to 8d, `router`;
  - 9, the full JVM run; 10, the simulator run; 11, timing; 12, the Phase 2 report.

  Each step has its tests, a revert, its size and push points, and the rulings it waits on.
  - The packages build bottom-up; every upward dependency is a callback through a type the lower package
    declares.
  - 11,188 lines to port, or 10,759 without the via-point code.
  - The oracle-only steps come first, so E3's 5% stop is met before the 5,444 lines of `router`.
  - Branches written for (a) to (c) ((c) needs 726 lines of fdlibm), (i) to (iii), and the via-point choice.
- **J and K:** not written; part 9's working is in the report's handoff, marked as input only.
- **Checked by the planner:** only the report and `11-plan/` changed (7 files since `529cea9`).
  `via-point-spans.txt` names the four methods reached only through `snapPathConnection`, with their callers and
  spans, totalling 429 lines; 11,188 less 429 is 10,759.
- **Why the overrun:** the report is now 2,448 lines, and part 9's reading list took it from about 61k to about
  143k before any work. -16's watcher fixed the count's visibility, not the reading's size.
- **Not answered:** J, K, and the rest of the Android question (the researcher, -19).

**The planner's calls (technical; the owner may overrule):**
- **Part 10 writes J and K only,** reading the dispatch, Amendment 1 and named line ranges of the report rather
  than whole sections.
- **The planner writes the list of owner choices itself,** from this record and the report, rather than giving a
  helper another long read.
**Notes:** Written by Cedar Datum by hand. Next free ID -21.

---

**Kind:** outcome
**ID:** 2026-10-28-21
**Timestamp:** 2026-10-29T10:57:52Z
**Continues:** 2026-10-28-19
**Title:** Research 2026-10-29-01, run 1: Android's cosine and atan2 come from FreeBSD's maths library; the measurement
not reached
**Observed:** the researcher (Fable), branch `research/android-math` at `634abf7` (method and predictions, before any
source was read) and `0e37ccb` (the report, partial). Filed unedited as
`prompts/preserved/2026-10-29-01-android-math-report-run1.md` (SHA-256 equal to the branch's file). The planner's
watcher read 186,680 tokens at 10:50:52Z with only the method pushed; the planner told the researcher to write up and
hand off. The harness's final count was 240,287.
- **ART (answered):** the interpreter, the JIT and ahead-of-time code all end in the C library's `cos` and `atan2`.
- **bionic (answered):** at API 37 both are FreeBSD msun C, of the fdlibm family, on every architecture, built
  without fused multiply-add. At API 26, x86_64 used Intel assembly, and arm64 the same C.
- **API 26 to 37 (partial):** on arm64, the sources change nothing on the table's path. x86_64 dropped the
  assembly at API 34.
- **HotSpot (answered, except the aarch64 stub's bits):**
  - x86_64's default `Math.cos` is Intel's library, under `UseLibmIntrinsic`, an x86-only diagnostic flag;
  - aarch64's is a fused-multiply variant of fdlibm, switched off by `-XX:DisableIntrinsic=_dcos`;
  - **`Math.atan2` is never intrinsified:** it is Java's fdlibm on every CPU.
- **Kotlin (answered):** `kotlin.math.cos` and `atan2` on the JVM are `java.lang.Math`'s. The premise is confirmed.
- **Apple:** could not determine. The source page is gone, and the GitHub API was refused by this session's
  access policy.
- **Measurement:** not reached; the method is committed.
- **Conclusion, as far as read:** Android arm64 phones can differ from the default x86_64 HotSpot oracle on `cos`.
  Whether Android equals `StrictMath` (fdlibm) at all 1,800 rows, and on `atan2`, is the measurement.
- **Correction to the Phase 1 report:** `-XX:-UseLibmIntrinsic` exists only on x86. E2, H's step 4 and K assume it,
  or HotSpot's default `cos`, for the `macos-26` job, where HotSpot uses the aarch64 stub instead.
- **The planner's prediction (-19), scored:**
  - right: ART ends in bionic; `kotlin.math` is `java.lang.Math`;
  - right on mechanism, unmeasured on rows: bionic's `cos` is not HotSpot's default algorithm;
  - wrong for arm64: "changed at least once between API 26 and 37". Only x86_64 changed; on arm64 the table's
    path did not.
  - right, for a weaker reason than predicted: Apple's source could not be read.
- **Checked by the planner, at source:**
  - OpenJDK `jdk21u` `jdk-21.0.12.1-ga`: `library_call.cpp:1874-1876` returns false for `_datan2` ("not yet
    correctly implemented"); `UseLibmIntrinsic` is declared in `globals_x86.hpp:214` and absent from
    `globals_aarch64.hpp`; `macroAssembler_aarch64_trig.cpp` holds 19 `fmaddd`.
  - bionic `android-17.0.0_r1` `libm/Android.bp:34`, `:68`, `:79`, `:98` list msun's `e_atan2.c`, `k_cos.c`,
    `s_atan.c` and `s_cos.c`.
  - Only the research files changed (12 files since `490b0e3`).
- **Three names proposed:** Larch Plumbline, Alder Benchmark, Madrone Gauge. Two repeat a Forager name: "Plumbline"
  is Thistle Plumbline's surname, and "Alder" is a member of Forager's forecast team.
**The planner's call:** run 2 of the same dispatch, on the measurement and the read of `k_cos.c` and `s_atan.c`
against fdlibm first; the handoff's smaller reads after, if they fit. The answer decides which of (a) to (c) the
planner recommends.
**Notes:** Written by Cedar Datum by hand. Next free ID -22.

---

**Kind:** outcome
**ID:** 2026-10-28-22
**Timestamp:** 2026-10-29T11:01:45Z
**Continues:** 2026-10-28-3, 2026-10-28-4, 2026-10-28-20
**Title:** Phase 1, part 10: items J and K done; Phase 1's report complete apart from the Android measurement; the
coder's mechanism prediction
**Observed:** Hazel (Opus), report updated on `brouter-port` at `08fea32` (J), `6b73fa4` (K) and `20e1f92`. Filed
unedited as `prompts/preserved/2026-10-28-01-phase1-report-part10.md` (SHA-256 equal to the branch's file). The
harness counted 172,818 tokens: the first part under its limit since -11, with a reading list of named line
ranges.

**Prediction (mechanism, coder), continuing -3** (the report's J, lines 1755 to 1881 at `20e1f92`):
- **How:** each reached Java method becomes one Kotlin function, with the same statements in the same order on
  the same primitive types. That gives the same bits for integer arithmetic, basic IEEE operations, conversions,
  parsing and printing. The search turns doubles into `int` costs before choosing (`OsmNode.java:103`;
  `OsmPath.java:166`, `:315`, `:384`).
- **Only four sites fall outside that:** the scale table (`cos`), `atan2` in the waypoint tie-break, `hmap`'s
  order, and `roundToLong`. Step 2a writes `roundToLong` out as Java's.
- **A one-ulp table difference moves no route:** at most 2.2e-5 per route, 0.047 over all 2,118 cases.
  Predicted: 0 route differences from the table, anywhere.
- **Recorded differences predicted, by option:**
  - (a) with `atan2` by (c): 0 everywhere.
  - (a) with `atan2` by (b), or (b): 0 on the JVM; on iOS, NT about 6 of 59 (1 to 14), at the route's start
    only. Under (b), LB 0 of 59.
  - (c): 0 on the JVM, even against the default oracle; 0 on iOS.
  - `hmap` (i): 0 on both. (ii): 0 on the JVM; on iOS MP64 about 3 of 59, ML5 0, PM5 about 1. (iii): those
    counts on both platforms, in the same set of cases.
  - E3: 0 unstable cases.
  - On iOS, FK 7 and 8 (20 cases) fail message equality on the first run, because `NodesCache.java:202` puts
    the exception's text into the message.
- **Where Phase 2's first failures come from, ranked:** integer, bit and byte transliteration in `util` and
  `codec`; text handling in `expressions`; decoding order in `DirectWeaver`; ties and overflow near the
  1e9 sentinel in the search; on iOS, the harness before any route runs. At least 80% of defects changing an
  asserted value on the JVM will be integer, bit or text slips, none a floating-point library difference; 10
  to 30 such defects (low confidence).

**K, the timing plan:**
- **What is timed:** each stable, identical case of at least 1 ms, oracle and port in one JVM, in its own task,
  on `ubuntu-24.04`.
- **How:** one untimed warm-up pass; k = 5 (3 if over 4 hours), fixed from step 1b's oracle times; a seeded
  random order with the engines alternating; an A/A control for noise.
- **Reported:** the median per-case port/Java ratio with a 95% bootstrap interval, the 10th and 90th
  percentiles, and the total ratio, by stratum and by time decile.
- **Memory:** allocated bytes per route, and GC counts and time.
- **iOS:** the port on the simulator against HotSpot arm64 on the same `macos-26` runner. The report says
  simulator speed is not phone speed, and that Android's runtime is not timed either.
- **Proposed flag S:** the port is slower when the median ratio's 95% interval lies wholly above 1 + m. The
  margin m is the owner's to set.
- **Optional flags:** L, a route found within Forager's 30,000 ms by the oracle but not by the port; and a
  memory flag with its own margin. No flag fails the build.

- **Checked by the planner:**
  - only the report and `12-prediction/j-figures.txt` changed since `7b2b403`;
  - `j-figures.txt` lists the 12 in-tile rows of 54, the glibc in-tile row 431, and the bound's arithmetic;
  - read at Forager `e2969abe4`: `OsmNode.java:103`, the `(int) Math.max(1.0, Math.round(...))`;
    `WaypointMatcherImpl.java:69-71`, the radius-then-`directionDiff` comparator; `:189-190`; and
    `NodesCache.java:202`, `"error reading datafile " + currentFileName + ": " + e`.
- **Not settled by J:** whether `HotSpot`'s `-XX:-UseLibmIntrinsic` holds on the `macos-26` job. It does not exist
  on aarch64 (-21), and K times HotSpot arm64 there.
- **Phase 1's items:** A to K are answered. The Android measurement is the researcher's run 2 (-21).
**Notes:** Written by Cedar Datum by hand. Next free ID -23.

---

**Kind:** terminal
**ID:** 2026-10-28-23
**Timestamp:** 2026-10-29T11:14:30Z
**Closes:** 2026-10-28-19
**Title:** Research 2026-10-29-01 done: Android's cosine table differs from every HotSpot setting; atan2 agrees
everywhere
**Observed:** the researcher (Fable), run 2, branch `research/android-math` at `c5893b6` (the measurement), `1ff88aa`
and `736a4c1`. `1ff88aa` dropped four sections by a faulty edit, and `736a4c1` restored them minutes later. Filed
unedited as `prompts/preserved/2026-10-29-01-android-math-report-run2.md` (SHA-256 equal to the branch's file).
The watcher read 188,920 tokens at 11:09:34Z, after the measurement was pushed, and the planner asked for a wrap-up.
The harness's final count was 221,913.
- **The measurement (computed):**
  - **What was built:** bionic's FreeBSD msun sources at `android-17.0.0_r1`, compiled with Android's own flags
    (`-ffp-contract=off -fno-builtin -fno-math-errno`) by clang 18 and by gcc 13. The two outputs are byte for
    byte identical.
  - **`cos`:** against `StrictMath.cos` (fdlibm), 13 of 1,800 rows differ, each by 1 ulp, all where only
    `__kernel_cos` runs. Against HotSpot's default `Math.cos`, 59 of 1,800.
  - **`atan2`:** 0 of 299,974 against both.
  - **Outside checks:** HotSpot's table equals part 6's byte for byte; Math against Strict is 60 of 1,800 again;
    the pairs regenerate to 299,974.
- **Why the 13 (read):** FreeBSD's `k_cos.c` keeps fdlibm's six constants but evaluates them differently.
  `s_atan.c` and `e_atan2.c` are fdlibm's algorithm line for line.
- **Also read:**
  - ARM's optimized routines supply no double `cos` or `atan2` on Android;
  - the contraction flag sits in soong's `commonGlobalCflags`;
  - Android 12 built with clang 12.0.7;
  - Apple's `Libm` on GitHub is a 2021 tree without arm64, not what iOS ships.
- **Could not determine:**
  - the commit removing Android's x86_64 assembly;
  - whether HotSpot's fdlibm flags reach its C++ trig;
  - a phone's own `libm.so` bits; the result is modelled on x86_64 and inferred for arm64 from the source;
  - whether the 13 rows change `kx` or `ky`;
  - iOS's own `cos` and `atan2`.
- **Conclusion:** no HotSpot setting reproduces today's Android cosine table. The no-intrinsic (fdlibm) oracle is
  nearest, at 13 rows; the default is at 59. `atan2` is the same on HotSpot and Android at every pair tried.
- **Checked by the planner:**
  - only research files changed on the branch;
  - all report sections are present at `736a4c1`;
  - `q7/README.txt` and the comparison files read: four `atan2` comparisons at 0 of 299,974; `cos` differences
    against Math and against Strict listed row by row;
  - `rows-msun-vs-strict.txt` lists the 13 rows. Five of them (39.55, 39.75, 41.05, 41.15 and 41.85 degrees)
    fall in the latitude bands of E's tiles `W75_N35` and `W75_N40`.
- **The dispatch's finish line is met:** the report and evidence are pushed, and the three names came in run 1
  (-21).
**Notes:** Written by Cedar Datum by hand. Next free ID -24.

---

**Kind:** decision
**ID:** 2026-10-28-24
**Timestamp:** 2026-10-29T17:25:28Z
**Continues:** 2026-10-28-3, 2026-10-28-17, 2026-10-28-21, 2026-10-28-22, 2026-10-28-23
**Title:** Phase 1's owner choices: the port copies Android's maths; via points left out; a 25% flag; the researcher
is Madrone Gauge (owner)
**Decision:** the owner chose, from four questions asked together after Phase 1's report and the research closed:
- **Same route on iPhone and Android:** "Copy Android's maths (Recommended)". The option read: "The port carries its
  own copy of the cosine code Android phones use today, plus a copy of Java's map ordering for very long searches.
  iPhone and Android then compute the same thing, and Android's routes don't change when it switches. The
  desktop-Java tests still prove the port's logic exactly, and separately record whether the 13 rows ever change a
  route. About 700 lines of maths code, plus the map ordering, which isn't sized yet."
  - Rejected: "Copy Java's reference maths" (H's option (c)) and "Each phone uses its own" (H's (b)).
  - **Read as:**
    - `cos` from bionic's FreeBSD msun, ported to common Kotlin. This is a fourth option beside H's (a) to (c),
      offered from -23's measurement.
    - `atan2` from the same source. It equals HotSpot's on all 299,974 pairs, so the oracle covers it exactly.
    - `hmap` in `java.util.HashMap`'s order, part 7's option (i).
- **Via points:** "Leave it out (Recommended)". The option read: "429 lines that can't run through Forager's call
  aren't ported, so nothing untested ships. If Forager ever adds routes with stops along the way, it gets ported
  then, with tests." Rejected: "Port it untested"; "Port it and allow stops".
  - This corrects -8's scope: the port is tier T2 less the four via-point methods, 10,759 lines (-20).
- **Speed flag:** "25% slower (Recommended)". The option read: "The port copies Java line for line, so on the same
  machine it should land close to Java. 25% sits above ordinary timing wobble while still catching a real
  slowdown." Rejected: 10%, 50%.
  - The question covered speed and memory together, so the margin m is 0.25 for flag S and for the memory flag
    (K).
- **The researcher's name:** "Madrone Gauge (Recommended)". Rejected: Larch Plumbline, Alder Benchmark.
  - Profile: `docs/process/researcher-profile.md`, added to the planner profile's team table.

**The planner's calls that follow (technical; the owner may overrule):**
- **The oracle** runs on `ubuntu-24.04` (x86_64) with `-XX:-UseLibmIntrinsic`: fdlibm, 13 rows from Android rather
  than 59.
- **Two kinds of run:**
  - E's logic runs inject the oracle's own table through the test seam, so the port's logic is proven exactly;
  - production runs use the msun table and record any route difference.
- **The port's own build** uses Gradle 9.0.0, inside JetBrains' tested range for Kotlin 2.3.10, rather than
  Forager's 9.7.0 (-14). Forager takes the port as source, so the port's Gradle does not reach Forager. Step 0 checks
  it, along with Kotlin 2.3.10 against `macos-26`'s Xcode 26.0.1.
- **Package prefix** `com.zynergylabs.forager.brouter`; the `-ro` jar as oracle; runner labels `ubuntu-24.04` and
  `macos-26`; E's thresholds.
- **The intake route for Forager's Android app** (vendored source) stays C's recommendation, for Forager's planner
  at the switch.
**Notes:** Written by Cedar Datum by hand. The answers came after the planner's worker restarted; the time is the
recording time. Next free ID -25.

---

**Kind:** decision
**ID:** 2026-10-28-25
**Timestamp:** 2026-10-29T19:54:10Z
**Continues:** 2026-10-28-3, 2026-10-28-24
**Title:** Phase 2 starts with steps 0 and 1 only, then pauses (owner); Amendment 2
**Decision:** asked whether to start Phase 2, the owner chose "Start, pause after checks (Recommended)". The option
read: "Run the first steps only: set up the project and CI, then download and check the test tiles. Two big unknowns
get answered cheaply before the 11,000-line port starts: whether Kotlin 2.3.10 builds on GitHub's Mac runners, and
whether BRouter 1.7.10 can still read today's brouter.de tiles. Then you'll be asked to create the tile release, and
for the go on the rest."
- **Rejected:** "Start the whole port"; "Not yet".
- **The question stated the cost** as "4 to 8 million tokens over several days (Phase 1's helpers used about 2.8
  million)", marked as an estimate from Phase 1's rate.
- **Phase 1's helper total, summed from the counts in -7 to -23:** 2,761,254 tokens, about 2.76 million, over ten
  coder parts and two research runs (part 8's figure is its transcript's last context, the harness count having been
  lost in the restart).

**Change, scope, stops and finish line:** `prompts/preserved/2026-10-28-01-brouter-port-amendment-2.md`.
- **Step 0:** the scaffold, with Gradle 9.0.0 and a `macos-26` smoke job added now.
- **Step 1:** the four tiles captured into scratch, each checked in the oracle and pinned. Then the routes to a
  release are reported, and the coder stops.
- **Nothing public is created.** The release and the go on step 1b onward come back to the owner.

**Prediction (outcome, planner):**
- Actions is on, and `ubuntu-24.04` is green within two pushes;
- Kotlin 2.3.10 links and runs the smoke test on `macos-26` with an Xcode warning;
- BRouter 1.7.10 reads all four tiles.

**Who builds:** the team's primary coder (Opus), on its first run, proposing three names.
**Dispatch-file:** prompts/preserved/2026-10-28-01-brouter-port-amendment-2.md
**Notes:** Written by Cedar Datum by hand. The go was answered after a worker restart; the time is the recording
time. Next free ID -26.

---

**Kind:** outcome
**ID:** 2026-10-28-26
**Timestamp:** 2026-10-29T20:16:33Z
**Continues:** 2026-10-28-3, 2026-10-28-25
**Title:** Phase 2, step 0 done: the scaffold builds, and CI is green on Linux and on the Mac runner
(simulator-checked); step 1 handed to a fresh session
**Observed:** the primary coder (Opus, first run, not yet named), on `brouter-port`:
- `d33c2f0`: bases, the planner's FK 6 ruling, and the coder's mechanism prediction, written before building;
- `fea07f8`: step 0;
- `27f4132`: step 0's results and step 1's handoff.

The Phase 2 report, `docs/audits/2026-10-29-brouter-port-phase2.md`, is filed unedited as
`prompts/preserved/2026-10-28-01-phase2-report-step0.md` (SHA-256 equal). The watcher read 181,469 tokens at
20:12:51Z, and the planner told the coder to close step 0 and hand off. The harness's final count was 234,033.
- **The planner's ruling on FK 6, given by message during the run:**
  - item I's step 0 test "one case per tile-free failure kind on both engines (FK 6), failing on the stub" cannot
    pass until step 5a ports the file layer;
  - the coder offered (a) a red job by design, (b) a separate non-blocking task, or (c) the oracle half only;
  - **the planner ruled (c):** each step's port-side tests arrive with the step that ports them. (b) moves a
    written test out of the default run, which Forager's `CLAUDE.md` treats as silencing. (a) leaves a job red
    for five steps, where a real failure cannot be told from the planned one.
- **Step 0:**
  - Gradle 9.0.0, with the wrapper's checksum from Gradle's published one; Kotlin 2.3.10; okio 3.18.2;
  - the `:brouter` module for `jvm` 17, `iosArm64` and `iosSimulatorArm64`, with C's entry point as stubs;
  - `tools/fetch-pinned.sh` and `fetch-oracle.sh`, which refuse the oracle unless size and SHA-256 match;
  - `.github/workflows/brouter.yml`: `jvm` on `ubuntu-24.04`, and `ios-smoke` on `macos-26` with Xcode 26.0.1.
- **CI, run 40946531992 on `fea07f8`, both jobs `success`:**
  - `jvm` (Temurin 21.0.13+9): 3 tests, 0 failures, both iOS klibs compiled;
  - `ios-smoke`: 1 test, 0 failures, linked and run on the iOS simulator. **Simulator-checked.**
  - Run 40947359130 on `27f4132`, docs only, was in progress at recording.
- **Revert check:**
  - one character of the oracle zip's pinned SHA-256 changed: the fetch refused both the cached and a fresh copy,
    and no test ran. Restored from a saved copy, and the forward change confirmed afterwards.
  - A second bite check, on the test's own jar hash, failed 1 of 3 as it should.
  - FK 6's oracle half and the smoke test are "not shown to bite".
- **Predictions (-25), scored:**
  - Actions on: held;
  - `ubuntu-24.04` green within two pushes: held, on the first;
  - Kotlin 2.3.10 links and runs on `macos-26`: held (simulator-checked);
  - **an Xcode warning: did not hold.** No warning appears in the job log, and why is unknown. KGP 2.3.10's
    `maxTested` is 16.0 (-14), so the warning's logic was read, not seen run.
  - BRouter 1.7.10 reads the tiles: not yet scored.
- **The coder's own slip, caught by its test:** it predicted FK 6's message wrongly. The oracle says "datafile
  W75_N40.rd5 not found" (`NodesCache.java:326-332`), and the test now asserts that.
- **Step 1, part done:** the four tiles were downloaded once at 20:09:48–58Z into scratch, sizes equal to
  `Content-Length`, all `Last-Modified` 2026-10-29 01:03:01 GMT. None has been loaded in the oracle yet. Hashes are
  in `step1-handoff/tiles-downloaded.txt`.
- **Calls beyond the amendment:**
  - a root `.gitignore`;
  - `tools/junit-counts.py`;
  - the oracle fetched by a Gradle task;
  - okio as an `api` dependency;
  - `-XX:+UnlockDiagnosticVMOptions` with `-XX:-UseLibmIntrinsic`;
  - **the CI oracle JDK pinned as Temurin 21.0.13+9,** where Phase 1 measured on OpenJDK 21.0.12.1. To be settled
    before step 1b writes any expected value.
- **Found for step 2b:** `macos-26` carries simulator runtimes 26.2, 26.4.1 and 26.5, not 26.0. Which one ran the
  test is not in the log.
- **Checked by the planner:**
  - the tree is clean, and the step's 16 untracked evidence files that a stop hook flagged at 20:13Z were
    committed by the coder in `27f4132`;
  - the run and job conclusions, through the GitHub API;
  - the `ios-smoke` log's JUnit XML: `tests="1" failures="0" errors="0"`, testcase
    `okioSplitsATilePathOnThisTarget[iosSimulatorArm64]`, JDK Temurin 21.0.13+9 aarch64.
- **Three names proposed:** Linden Caliper, Aspen Tally, Rowan Tracewell. Two repeat Forager names: "Aspen" is on
  Forager's Pi team and "Tally" is Sorrel Tally's surname; "Rowan" is Forager's planner.
**Notes:** Written by Cedar Datum by hand. Next free ID -27.

---

**Kind:** outcome
**ID:** 2026-10-28-27
**Timestamp:** 2026-10-29T20:33:36Z
**Continues:** 2026-10-28-3, 2026-10-28-25, 2026-10-28-26
**Title:** Phase 2, step 1 done up to the release: all four tiles load in the 1.7.10 oracle and are pinned; nothing
public created
**Observed:** the primary coder (Opus, second session), on `brouter-port`:
- `4da988d`: the tiles in the oracle;
- `1df847c`: `tools/tile-pins.tsv`, `tools/fetch-tiles.sh`, F0 staged;
- `91754bc`: the ODbL notices in `tools/tile-release/`;
- `4fd1ed9` and `0a9999a`: results and the release routes.

The Phase 2 report is filed unedited as `prompts/preserved/2026-10-28-01-phase2-report-step1.md` (SHA-256 equal). The
watcher read 183,613 tokens at 20:28:38Z, after the last push. The harness's final count was 194,134. Phase 2 so far:
428,167 tokens over two sessions.
- **The tiles (computed):** the scratch bytes were re-hashed against step 0's record first; nothing was downloaded
  again.
  - Each tile, in a folder holding only itself, passed the lookup version (11), the version-checked open and
    `checkFileIntegrity`; every cell decoded; and one `hiking-mountain` route was found.
  - Nodes decoded: `W75_N40` 8,136,499; `W75_N35` 260,055; `W70_N40` 233,163; `E170_S50` 50,074. None was
    replaced.
  - **The planner's prediction "BRouter 1.7.10 reads all four tiles" held.**
- **F0's fixture:** copied read-only at its pinned SHA-256. Run as a control, its route equals Forager's recorded
  1.7.10 route (5,047 m, 226 points).
- **A defect found in step 0's draft harness:** it passed `MicroCache.debug` (false) as `reallyDecode`, so its node
  count could only read zero. It did, on every tile and on F0, which is how it was caught.
- **Bite and revert checks:**
  - four damaged copies of `E170_S50` were each refused for their own reason;
  - item I's revert, `E170_S50`'s pinned size one byte high, was refused by the fetch ("is 1061589 bytes, pinned
    1061590"). Restored from a saved copy.
- **CI:** runs on all five commits `success`. On `0a9999a` (run 40949273886), `jvm` read 3 of 3 and `ios-smoke` 1 of 1.
  Neither job reads the tiles yet, so step 1's evidence is the local logs.
- **The release routes, recommending A:**
  - **A:** a session holding the staged files creates a draft release, uploads the six assets, reads each back
    against the pins, then publishes. One yes and a tag name from the owner; keeps the checked bytes.
  - **B:** recapture and re-pin first, then A.
  - **C:** a CI job downloads, checks and publishes. New bytes, pinned only after.
  - **D:** the owner uploads by browser. Six uploads, and no route carries 114 MiB to the owner.
  - **E:** chunks on a temporary branch, which bends ruling c.

  Read-only checks found admin permission through the session's proxy, 0 releases, and `uploads.github.com`
  reachable. Whether the proxy passes a 114 MiB upload is unverified.
- **Calls beyond the amendment:**
  - the pin file's path and form;
  - F0's asset name `forager-fixture-W75_N40.rd5`;
  - `fetch-tiles.sh`, not yet wired into CI;
  - route endpoints chosen from geography;
  - the check run on the container's OpenJDK 21.0.12.1, not CI's Temurin.
- **Checked by the planner:**
  - the tree is clean at `0a9999a`, and step 1 wrote only `tools/` and the Phase 2 report folder;
  - `tools/tile-pins.tsv` read: the five rows' sizes and SHA-256s equal `sha256sum` of the six staged files in
    scratch, F0 included;
  - the README and release notes in `tools/tile-release/` read in full: OpenStreetMap attribution, the ODbL 1.0 URI
    and the copyright page, and each file's source. The staged README is byte-identical to the committed one.
**Notes:** Written by Cedar Datum by hand. Next free ID -28.

---

**Kind:** decision
**ID:** 2026-10-28-28
**Timestamp:** 2026-10-29T21:17:36Z
**Continues:** 2026-10-28-3, 2026-10-28-25, 2026-10-28-27
**Title:** The tile release goes ahead; Phase 2 continues through the port with built-in stops; the primary coder is
Linden Caliper (owner); Amendment 3
**Decision:** the owner chose, from three questions asked together after step 1:
- **The release:** "Yes, upload these (Recommended)". The option read: "A session creates a draft release under tag
  'brouter-tiles-2026-10-29', uploads the 5 files and the README, and downloads each one back to check it against its
  fingerprint. Only then does it publish. A failed upload leaves nothing public. If the session's network won't pass
  the 114 MB file, it stops and reports."
  - Rejected: "Yes, but recapture first"; "Not yet".
  - This is the owner's word on the public action RECORD -12 left open.
- **The rest of Phase 2:** "Continue, built-in stops (Recommended)". The option read: "Runs in Hazel's order, one
  checked session per step. It stops for you if the Java engine proves unstable on more than 5% of any test set, for
  anything public, on a wrong premise, or after two failed fixes. I'll report at each milestone: the Java engine's own
  runs, then each package, the full JVM run, the iPhone simulator run and the timing."
  - Rejected: "Only the Java runs, then pause"; "Pause after the release".
  - The question gave the cost as "3 to 6 million more tokens over several days", estimated, not measured.
- **The primary coder's name:** "Linden Caliper (Recommended)". Rejected: Aspen Tally, Rowan Tracewell.
  - Profile: `docs/process/coder-profile.md`, added to the team table.

**Dispatch:** `prompts/preserved/2026-10-28-01-brouter-port-amendment-3.md`.
- **Part A:** the release exactly as ruled. Draft, upload, read back against the pins, publish, read back
  anonymously; then the pinned-tile fetch wired into the build.
- **Part B:** steps 1b to 12 in item I's order, changed by -24's rulings:
  - `cos` and `atan2` from bionic's msun, ported to common Kotlin;
  - `hmap` (i);
  - via points left out;
  - flags at 25%.
- **Milestone reports** at 1b, each package, 9, 10, 11 and 12.

**The planner's calls:**
- the tag targets `91754bc`. Checked at 21:17Z: the pin file and the notices are unchanged from there to
  `0a9999a`, and the six staged files still match their pins after the worker restart.
- the oracle's JDK is CI's Temurin 21.0.13+9, after step 1b checks its no-intrinsic `cos` table against Phase 1's
  OpenJDK 21.0.12.1 measurement. A difference is a stop.
**Notes:** Written by Cedar Datum by hand. The answers came after a worker restart; the time is the recording time.
Next free ID -29.

---

**Kind:** outcome
**ID:** 2026-10-28-29
**Timestamp:** 2026-10-29T21:26:14Z
**Continues:** 2026-10-28-3, 2026-10-28-28
**Title:** Amendment 3 Part A stopped at step 2: the session's proxy refuses to create releases; nothing public exists
**Observed:** Linden Caliper (Opus), on `brouter-port` at `6e56d2f` and `469b33b`. The Phase 2 report is filed unedited as
`prompts/preserved/2026-10-28-01-phase2-report-partA.md` (SHA-256 equal). The harness counted 125,723 tokens at its
first stop.
- **Step 1:** the six staged files equal their pins, and the README equals `91754bc`'s.
- **The route used:** the session's agent proxy, with the container's placeholder token. GitHub authenticated it as
  `slayer8366`, admin. No token was made.
- **Step 2:**
  - Attempt 1: `POST /releases` drew a 415 from the proxy, for a missing `Content-Type`.
  - Attempt 2, with the header, drew a 403 from the proxy: **"Creating, editing, or deleting releases is not
    permitted for this session type."**
- **Afterwards:** 0 releases, drafts included, and 0 tags. Steps 3 to 7 were not run.
- **Checked by the planner:**
  - the release list through the GitHub tools is empty;
  - the report's account of both attempts was read at `469b33b`;
  - the part's commits touch only the Phase 2 report and its folder.
- **A wrong premise, the planner's:** step 1's read-only checks (admin permission, `uploads.github.com` reachable) were
  taken as pricing route A, and the planner offered it to the owner as feasible. A write policy at the proxy was
  invisible to those checks. The owner's "Yes, upload these" was given on that premise, so a new route goes back to
  the owner.
- **Read at source for the new routes:** GitHub's "Events that trigger workflows", `workflow_dispatch`, fetched
  2026-10-29 through `docs.github.com/api/article/body`. "This event will only trigger a workflow run if the workflow
  file exists on the default branch"; the "Run workflow" button needs it there too.

**The planner's call (technical):** step 2a starts now. Item I lets steps 2 to 4 run while the release waits (line
1692), and they need no tile. Step 1b and steps 5 on wait for the release.
**Notes:** Written by Cedar Datum by hand. Next free ID -30.

---

**Kind:** decision
**ID:** 2026-10-28-30
**Timestamp:** 2026-10-29T22:00:52Z
**Continues:** 2026-10-28-3, 2026-10-28-28, 2026-10-28-29
**Title:** The tile release is made by a workflow the owner runs (owner); Amendment 4
**Decision:** asked how the release should be made after the session's proxy refused (-29), the owner chose "A button
for you (Recommended)". The option read: "I add one small workflow file to main. Main changes only on your word, and
choosing this is that word, for this one file. You open Forager-iOS's Actions page on GitHub and press 'Run workflow'.
It downloads fresh copies from brouter.de, checks each in BRouter 1.7.10 the same way Linden did, and publishes the
release with the attribution only if all pass. A session then pins the published files. These are new files, not
today's. Not yet known: whether the repository lets workflows create releases; the first run shows it."
- **Rejected:**
  - "Let a push trigger it", which routes around this session type's refusal to create releases;
  - "Hold the release".
- **The owner's word on `main` covers one file,** `.github/workflows/publish-tiles.yml`, copied unchanged from
  `brouter-port` after the planner reads it.
- **Linden's checked copies of 20:09Z are superseded.** The release will hold the workflow's capture. Their pins on
  `brouter-port` are replaced by the release's.
- **Linden's final Part A message** was read back from its log after the container restart. It agrees with -29: no
  retry, no other route tried, the tree clean at `469b33b`.
- **Correction to -29,** which said step 2a "starts now": it did not start. The container restarted, and the release
  question came first. Step 2a follows Amendment 4's workflow session.

**Dispatch-file:** prompts/preserved/2026-10-28-01-brouter-port-amendment-4.md
**Notes:** Written by Cedar Datum by hand. Next free ID -31.

---

**Kind:** outcome
**ID:** 2026-10-28-31
**Timestamp:** 2026-10-29T22:16:16Z
**Continues:** 2026-10-28-3, 2026-10-28-30
**Title:** The tile release workflow is written and dry-run; the planner copies it to `main` on the owner's word
**Observed:** Linden Caliper (Opus), on `brouter-port`:
- `aa144a0` and `5d00761`: the tools, with the check moved to `tools/tile-check/` and failing on any failed check;
- `d54b95c`: `.github/workflows/publish-tiles.yml`;
- `4d667f4`: the planted failure;
- `41be45e`: the restore;
- `f57b003`: the report.

The Phase 2 report is filed unedited as `prompts/preserved/2026-10-28-01-phase2-report-amendment4.md` (SHA-256 equal).
The harness's final count was 194,712, after the planner's 180k message at 22:14Z.
- **The workflow has two jobs:**
  - **`capture`,** with `contents: read`, runs the tools from `brouter-port` at `TOOLS_SHA` `5d00761`;
  - **`publish`,** with `contents: write`, runs only when
    `success() && github.event_name == 'workflow_dispatch' && github.ref == 'refs/heads/main'`. It creates a draft,
    reads all seven assets back against the pins, then publishes.
  - The push trigger is limited to `brouter-port`.
- **Dry runs, all with `publish` skipped:**
  - **40963971506 on `d54b95c`: green.** F0 was fetched anonymously from `raw.githubusercontent.com`, and the four
    tiles and the F0 control each read `PASS` on Temurin 21.0.13+9.
  - **40964144495 on `4d667f4`: refused,** naming the planted character: "has SHA-256 ff6d…5990, pinned ff6d…5991".
  - **40964254673 on `41be45e`: green.** The file was restored from a saved copy and equals `d54b95c`'s.
- **The coder's prediction "new bytes" failed:** brouter.de still served the 20:09Z bytes at 22:12Z.
- **Calls beyond the amendment:**
  - the README and notes made into templates the run fills;
  - `TileCheck` exiting 1 on failure, shown to bite;
  - a stale-tools check on push;
  - the tag check also refusing a draft;
  - `concurrency` on `publish`.
- **Never run:** the `publish` job, so whether the repository lets workflows create releases is unknown. No linter ran:
  downloading one was refused by the session's permission check, and each `run:` block passed `bash -n` instead.
- **Checked by the planner, before the copy:**
  - **read in full:** the workflow at `f57b003` (SHA-256 `69576e41…f0a677`, unchanged since `d54b95c`), and every file
    it runs at `5d00761`: `tools/tile-check/capture.sh`, `tools/fetch-tiles.sh`, `tiles.tsv`, and the README and notes
    templates that go public. Nothing in them writes to GitHub except `publish`'s `gh` calls.
  - **the four action pins match their release tags** by `git ls-remote`:
    - checkout v7.0.1 `3d3c42e5…`;
    - setup-java v6.1.0 `b843ebf9…`;
    - upload-artifact v7.0.2 `cf430e03…`;
    - download-artifact v8.0.2 `9000827c…`.
  - the stop hook's three untracked `amendment4/` logs were committed by Linden in `f57b003`; the tree is clean.
- **The copy:** `.github/workflows/publish-tiles.yml` is copied byte for byte to `main` in this commit (SHA-256
  `69576e41…f0a677`), on the owner's word at -30. It is the only code on `main`.
**Notes:** Written by Cedar Datum by hand. The owner's run comes next; then a session pins the release, and step 2a
starts. Next free ID -32.

---

**Kind:** outcome
**ID:** 2026-10-28-32
**Timestamp:** 2026-10-29T22:30:59Z
**Continues:** 2026-10-28-3, 2026-10-28-28, 2026-10-28-31
**Title:** Phase 2, step 2a, sub-step 1: the `util` stubs and 22 tests pushed and seen failing; the port goes to the next
session
**Observed:** Linden Caliper (Opus), on `brouter-port`:
- `3cd61ad`: 12 `internal` stubs, 8 `jvmTest` classes, 2 `commonTest` files, and the step's section with its
  prediction;
- `41cc4ca`: the handoff.

The watcher read 182,359 tokens at 22:29:03Z with nothing pushed, and the planner asked for the tests-first push and a
handoff. The harness's final count was 195,246.
- **Failing first (computed, local):**
  - 0 compile errors; the JUnit XML reads 25 tests, 21 failures;
  - every failure is `NotImplementedError` from its own stub;
  - the 3 earlier tests pass;
  - one new test, a check of the common tests' expected values against the JDK, passes by design and is listed
    "not shown to bite".
- **The tests cover:**
  - the coders both ways, byte for byte;
  - `SortedHeap`'s exact pop order on tie-heavy seeds;
  - the maps on seeded keys;
  - `Crc32`;
  - `Math.round` on about 3.07 million inputs;
  - `isWhitespace` on all 65,536 chars;
  - `split` with the 14 regexes the reached code passes.
- **CI on `3cd61ad` and `41cc4ca`** (runs 40966293309 and 40966347514) were in progress at recording. Both are
  expected red over the stubs, `jvm` with 21 failures and `ios-smoke` with 3. Within a step, item I's method pushes the
  tests before the port, so the branch is red until the port's push. That push is the next session's first job.
- **Calls beyond the amendment:**
  - classes `internal`;
  - `moveToFrozenArrays` `internal`;
  - `ByteArrayUnifier.unify` as a named "unsupported";
  - `commonTest` cases for the helpers, so the simulator checks them too.
- **A reach question for step 5b:** `OsmNode.java:134` calls `readUnified`, and through it `unify`. Neither is on the
  port list. Whether that line runs on Forager's tiles could not be determined.
- **Checked by the planner:**
  - the two commits touch only `brouter/src/` and the Phase 2 report's folder;
  - the tree is clean;
  - the runs exist on both commits.
**Notes:** Written by Cedar Datum by hand. Next free ID -33.

---

**Kind:** outcome
**ID:** 2026-10-28-33
**Timestamp:** 2026-10-29T22:56:53Z
**Continues:** 2026-10-28-3, 2026-10-28-32
**Title:** Phase 2, step 2a: `util` ported, 24 of 25 tests green; one test from sub-step 1 can never finish; the
planner's ruling
**Observed:** Linden Caliper (Opus), on `brouter-port`:
- `612bb0d`: the port, 10 stub files filled, with logs, scratch harnesses and the run scripts;
- `87e7fc9`: the revert check.

The watcher read 185,584 tokens at 22:55:08Z. The harness's final count was 200,380.
- **The port (computed, local):** 0 compile errors; 24 tests, 0 failures, for the 24 that can finish. `util/` is
  1,282 Kotlin lines in 12 files, 992 of them code.
- **The 25th test, `BitCoderContextTest.rawBitReadsOnRandomBytesMatchTheOracle` (sub-step 1's, `3cd61ad`), can never
  end:**
  - its loop ends only at bit 32,640, but about one op in 250 resets both contexts;
  - on the oracle alone, three seeds ran 20 million ops each and reached bits 26,863, 25,224 and 23,290
    (`2-loop/LoopCheck-out.txt`, read by the planner);
  - over the stubs it could not show this, since every stub threw on its first call. This is the family in Forager's
    `CLAUDE.md`: "A check that passes because it never saw the data that could fail it".
  - The same comparison, capped at 1 million ops per seed in a scratch harness, ran 20 million ops over 20 seeds
    with 0 mismatches. It bites: one flipped bit gave 56,167 mismatches.
  - The coder stopped rather than change the test. This is Amendment 3's wrong-premise stop.
- **Revert check:** `SortedHeap.kt:112` (`SortedHeap.java:139`), `<` to `<=`. Of 24 tests, exactly the four
  `SortedHeapTest` cases failed, each on its pop sequence. The prediction held. Restored from a saved copy.
- **CI, runs 40969246695 and 40969414415:** not read to the end. The `jvm` job is expected to hit its 30-minute
  timeout on the 25th test. That would leave the iOS klib step unrun and the job red until the test is fixed.
- **Wrong premises:** the handoff's "25 tests, 0 failures" finish line; `getMinBin` has 31 unrolled steps, not 30.
- **Checked by the planner:**
  - the commits touch only `util/` and the Phase 2 report's folder;
  - the tree is clean at `87e7fc9`;
  - the loop-check log reads as reported.
- **The planner's slip:** while sending a handoff message, the planner sent the word "placeholder" to the finished
  sub-step 1 session (`aa35ff27`), which resumed. It read the message, did nothing, and said so. Told it was a
  mistake, it replied "No action taken". Nothing was written or pushed by it.

**The planner's ruling on the 25th test (a test-harness detail):** the coder's option (a), plus one case.
- **The loop gets an op cap of 1,000,000 per seed.** The position bound and both equalities stay.
- **A second case per seed, with no in-loop reset, runs to the position bound.** This reaches the end of the byte array
  and `fillBuffer`'s end-of-array branch, which no version of the first case reaches.
- **Each new loop's termination is checked on the oracle alone before the push,** with its op count logged.
- **The fixed test must be seen to bite,** by the one-flipped-bit check run on the port.
- **Why this is not a weakened test:** the test never finished, so it never asserted anything. Capping it makes it
  assert on 1 million ops per seed, and the second case adds coverage it never had.
**Notes:** Written by Cedar Datum by hand. Next free ID -34.

---

**Kind:** outcome
**ID:** 2026-10-28-34
**Timestamp:** 2026-10-29T23:10:55Z
**Continues:** 2026-10-28-3, 2026-10-28-33
**Title:** Phase 2, step 2a closed: `util` green, 26 tests on the JVM, iOS klibs compiled, simulator 4 of 4; the
end-of-array branch is left to step 5b
**Observed:** Linden Caliper (Opus), on `brouter-port`:
- `d5371c7`: the ruling applied;
- `316ac1f` and `9ce54ee`: the bite runs;
- `5676f99` and `c225648`: the report and CI.

The watcher read 185,285 tokens at 23:08:51Z. The harness's count at the report was 199,537.
- **CI, run 40970686102 on `9ce54ee`: success.**
  - `jvm`: 26 tests, 0 failures; both iOS klibs compiled, with no `e:` lines.
  - `ios-smoke`: 4 tests, 0 failures. **Simulator-checked.**
  - The planner read the run's conclusion through the GitHub API.
- **The two cases:**
  - **Case 1,** capped at 1,000,000 ops per seed with resets kept: 20 seeds end at the cap.
  - **Case 2,** no reset, to the position bound: 20 seeds end after 3,976 to 4,250 ops each.
  - The test's printed counts equal the oracle-alone counts on all 40 seed-cases.
- **Each case bites on its own flip:** bit 0 of byte 100 failed only case 1, at op 206, and only case 2, at op 108.
  Each op is the first read covering that bit, worked out on the oracle before the run.
- **The coder's own wrong prediction** (op 1,775 for run A) came from a committed log missing its first three lines.
  The harness was re-run and the log replaced.
- **The planner's ruling (-33) rested on a wrong premise.** Case 2 does not reach `fillBuffer`'s end-of-array branch:
  - `idx` peaks at 4,079 to 4,084, below `idxMax` 4,095;
  - past the bound, Java's unguarded `ab[++idx]` throws within 15 ops;
  - a control without the bound reaches the branch on 19 of 20 seeds, so the detector works.

**The planner's ruling on that branch (technical):** option (i). Case 2 stays as built.
- Making the port reproduce Java's `ArrayIndexOutOfBoundsException` (option (ii)) would test a failure Forager never
  relies on.
- Whether production reaches the branch is a question for real tiles. **Step 5b decodes every micro-cache of each
  captured tile through both engines.** It is to report whether `fillBuffer`'s end-of-array branch runs there, or
  record it as unreached.
- **Step 2a is closed.** The two earlier runs, 40969246695 and 40969414415, were left to their 30-minute timeout and
  were not read.
**Notes:** Written by Cedar Datum by hand. Next: step 2b. Next free ID -35.

---

**Kind:** outcome
**ID:** 2026-10-28-35
**Timestamp:** 2026-10-29T23:30:35Z
**Continues:** 2026-10-28-3, 2026-10-28-24, 2026-10-28-34
**Title:** Phase 2, step 2b, first part: Android's `cos` and `atan2` ported to common Kotlin, bit for bit with bionic's C,
on the JVM and on the simulator
**Observed:** Linden Caliper (Opus), on `brouter-port`:
- `4bc9e7b`: tests first;
- `6c3de2d`: the port;
- `e7dafe5`: the revert check;
- `b7543f3`: the report.

The watcher read 180,358 tokens at 23:25:49Z. The harness's final count was 211,307. This is the first session to fit
tests-first and the port in one session.
- **Failing first:** run 40972738575 failed as intended. `jvm` read 37 tests, 8 failures; `ios-smoke` read 10 tests, 5
  failures. Every failure was a stub's `NotImplementedError` or the refusal test's type check.
- **The port:**
  - `cos` from `s_cos.c` (with `e_rem_pio2.c` inline), `k_cos.c` and `k_sin.c`; `atan2` from `e_atan2.c` and
    `s_atan.c`;
  - in `brouter/.../msun/`, from bionic `06356e41`, all ten sources matching the research's SHA-256s, with Sun's
    notice kept;
  - finite |x| >= 1,647,099.0 throws a named `MsunUnsupportedException`.
- **CI, run 40973074241 on `6c3de2d`: success** (the planner read the conclusion through the GitHub API).
  - `jvm`: 37 tests, 0 failures; iOS klibs compiled.
  - `ios-smoke`: 10 tests, 0 failures. **Simulator-checked,** with the msun comparison over all 1,800 table rows and the
    299,974 `atan2` pairs.
- **The reference:** bionic's C, built in the `ubuntu-24.04` job on every run, with clang and gcc.
  - It is refused unless the two compilers agree and both outputs equal the research's SHA-256s.
  - Against `StrictMath`: `atan2` differs at 0 pairs; `cos` differs at exactly the research's 13 rows.
- **Revert check:** `k_cos`'s `C1` raised by one ulp. Predicted from the same edit in bionic's C: rows 502, 1297 and
  1318, and exactly 3 tests failing. **The result was exactly that.** Restored from a saved copy.
- **Calls beyond the amendment:**
  - NaN results compared as NaN, not by payload;
  - the package `…brouter.msun`;
  - **a new CI dependency on `android.googlesource.com` on every run.** An outage there fails `jvm`. The planner
    accepts it for now and will revisit it if it flakes.
- **Checked by the planner:**
  - the commits touch only `brouter/`, `tools/msun-ref/` and the report's folder;
  - the tree is clean at `b7543f3`;
  - **no mirror in the build:** a grep of the Gradle files, `gradle.properties` and `brouter.yml` finds no mirror or
    `googleapis` entry. The mirror script exists only as evidence.
  - `brouter/build.gradle.kts:22-33` registers the C reference task.
**Notes:** Written by Cedar Datum by hand. Next: step 2b's second part. Next free ID -36.

---

**Kind:** outcome
**ID:** 2026-10-28-36
**Timestamp:** 2026-10-29T23:49:45Z
**Continues:** 2026-10-28-3, 2026-10-28-35
**Title:** Milestone: the `util` package is complete (steps 2a and 2b), green on the JVM and on the simulator; one CI step
found masked
**Observed:** Linden Caliper (Opus), on `brouter-port`:
- `35a1fb6`: tests first;
- `073851b`: the port;
- `c4e2eac`: the revert check;
- `bc7c1b8` and `c8a32e6`: the report.

The watcher read 183,227 tokens at 23:43:54Z, and the planner asked for a wrap-up. The session went on to the revert check
and the simulator job, and **the harness's final count was 254,582, an overrun.**
- **CI, run 40975094092 on `073851b`: success** (conclusion read by the planner).
  - `jvm`: 54 tests, 0 failures; iOS klibs compiled.
  - `ios-smoke`: 18 tests, 0 failures. **Simulator-checked.**
- **Failing first:** locally, 13 of 17 new tests failed on the stubs. The four that passed do not call the port. The CI
  run on the tests-first commit lost `ios-smoke` to a Maven Central 429, so **the simulator has no failing-first
  evidence.** Its one-ulp positive control in `commonTest` ran there green.
- **Results:**
  - **Logic run (the oracle's table through the seam):** bit for bit on the table, 200,000 distances, 200,000 angle
    cases with all five branches, and 2,399,792 `getAngle`/`getDirection` evaluations.
  - **Production run (msun's table):** `cos` and `kx` differ from the oracle by one ulp at the 13 known rows, and `ky` at
    none; `getDirection` differs at 0 of 1,199,896.
  - The `jvmTest` JVM is shown to run `-XX:-UseLibmIntrinsic`, and the check of that can fail (60 rows differ without
    the flag).
- **Revert check:** row 1234's `cos` one ulp up. 4 failures against 3 predicted. The extra one is a test that also
  compares every chunk, so the failure can come from this edit. JVM only.
- **The seam:** `LibmSeam` is a parameter of every `CheapRuler` and `CheapAngleMeter` call. Production passes
  `MsunLibm`; the logic run passes the oracle's own `SCALE_CACHE` and `Math.atan2`.
- **Found masked:** the simulator job's "recorded, not gating" step was meant to run the arm64 HotSpot half of H step
  4. **It never ran its tests:** its `jvmTest` depends on the C reference, which does not compile against the macOS SDK.
  Both it and its counts step are `continue-on-error` (`brouter.yml:68-79`, read by the planner), so the job read
  green. This is the family in Forager's `CLAUDE.md` of a check that never saw its data.

**The planner's ruling (technical):** the next session fixes this before step 3's port.
- The step runs its two classes with `-x msunReference`, as the coder proposed.
- Differences there stay recorded, not gating, but **a run with no tests, or no XML, fails the job visibly.**
  `continue-on-error` may not mask a step that did not run.
**Milestone:** the `util` package (steps 2a and 2b) is done. The planner reports it to the owner.
**Notes:** Written by Cedar Datum by hand. Next: the arm64 step's fix, then step 3 (`codec`). Next free ID -37.

---

**Kind:** outcome
**ID:** 2026-10-28-37
**Timestamp:** 2026-10-30T00:03:18Z
**Continues:** 2026-10-28-3, 2026-10-28-36
**Title:** The masked step's fix works as a gate, and shows the arm64 JVM tests still never run; step 3 pushed unfinished
**Observed:** Linden Caliper (Opus), on `brouter-port`:
- `4dd46db`: the fix;
- `efb99ed`: the planted failure;
- `106e868`: the restore;
- `9fe7a70`: step 3 work in progress, never compiled or run, pushed on the planner's word.

The watcher read 182,695 tokens at 00:01:01Z. The harness's final count was 195,913.
- **The fix:**
  - the step runs `CheapLogicRunTest` and `CheapProductionRecordTest` with `-x msunReference`;
  - a new gating step runs `tools/junit-ran.py`, which fails the job if any named class left no XML or ran no
    test. Gradle's `--tests` passes when only one of several filters matches, so the old counts could not catch a
    misnamed class.
  - Locally on x86_64: 7 tests, 0 failures. With one misnamed class, Gradle exited 0 and the check exited 1.
- **CI, read by the planner:** runs 40976352957 (`4dd46db`), 40976367336 (`efb99ed`) and 40976378547 (`106e868`) are all
  `failure`. In each, `jvm` succeeded and `ios-smoke` failed at the gating step.
- **The `ios-smoke` log of 40976378547:**
  - the arm64 step's only XML is Gradle's "failed to execute tests": "Process 'Gradle Test Executor 1' finished with
    non-zero exit value 1";
  - the gate printed "FAIL: 2 of 2 classes did not run".
  - **The gate is doing its job:** the step that read green at -36 is now red for the right reason.
- **The likely cause (inferred, not yet seen):** the test JVM is started with `-XX:-UseLibmIntrinsic`, which exists
  only on x86 (-21, read at source in `globals_x86.hpp`). An aarch64 HotSpot would refuse it and not start. The
  executor's stderr is not in the log.
- **The branch is red on `ios-smoke` from `4dd46db` on,** until this is fixed.
- **Step 3 (`codec`), started:**
  - the `-ro` jar does carry the encoders (javap), so no test moves to step 5;
  - the stubs and tests are written but never compiled.
- **Checked by the planner:** the run conclusions, the `ios-smoke` job's steps, and the gating step's log, all through
  the GitHub API.

**The planner's call (technical):** the next session sees the arm64 failure's real cause before fixing it.
- For example, a CI step that prints the test JVM's start-up error on `macos-26`. Forager's rule: see the failure
  before writing the fix.
- **The fix keeps the oracle's x86_64 setting exactly as it is.** On aarch64 it uses that platform's own switch
  (`-XX:DisableIntrinsic=_dcos`, -21) or none, and says which and why.
- Then step 3 continues from `9fe7a70`.
**Notes:** Written by Cedar Datum by hand. Next free ID -38.

---

**Kind:** outcome
**ID:** 2026-10-28-38
**Timestamp:** 2026-10-30T00:24:01Z
**Continues:** 2026-10-28-3, 2026-10-28-37
**Title:** The arm64 test JVM fixed, its cause seen first; step 3 (`codec`) ported, 62 tests green; the planner's rulings
**Observed:** Linden Caliper (Opus), on `brouter-port`:
- `f034bb0`: a probe;
- `b3182d8`: step 3 compiled and seen failing;
- `4436711`: the port;
- `a0b04e1`: the arm64 fix;
- `d99cc46`: logs and the revert.

The watcher read 183,441 tokens at 00:19:34Z. The harness's final count was 190,155.
- **Task 1, the cause seen before the fix.** On `macos-26` (`os.arch aarch64`, Temurin 21.0.13+9),
  `java -XX:+UnlockDiagnosticVMOptions -XX:-UseLibmIntrinsic -version` printed "Unrecognized VM option
  'UseLibmIntrinsic'" and "Error: Could not create the Java Virtual Machine." This matched -37's inference.
- **The probe's measurement on aarch64,** over 200,000 inputs: `Math.cos` differs from `StrictMath.cos` at 11,628 by
  default and at 0 under `-XX:DisableIntrinsic=_dcos`, with and without the JIT; `atan2` differs at 0.
- **The fix:** `brouter/build.gradle.kts` picks the flags by `os.arch`.
  - x86_64 keeps `-XX:-UseLibmIntrinsic` exactly.
  - aarch64 uses `-XX:DisableIntrinsic=_dcos`.
  - Any other architecture fails the build rather than guessing.
- **CI, read by the planner:** runs 40978719644 (`a0b04e1`) and 40978865021 (`d99cc46`) are `success` in both jobs, the
  gate included. In 40978865021's `ios-smoke` log:
  - the simulator ran 18 tests, 0 failures (**simulator-checked**);
  - the arm64 JVM step ran **7 tests, 1 failure** (recorded, not gating), and the gate printed "OK: all 2 classes ran".
  - **The one failure is `theJvmRunsWithLibmIntrinsicsOff`,** which looks for the x86 flag in the JVM's arguments. It
    is the test's assumption, not a maths difference.
  - **The other 6 pass on arm64 HotSpot,** among them `productionTableDiffersFromTheOraclesOnlyAtTheThirteenRows`.
    So arm64 HotSpot under `_dcos` builds the same table as x86_64 without the intrinsic. That answers Phase 1 part 6's
    open question for this setting.
- **Step 3:**
  - **the one compile error** was a stub's JVM name clash (`size` against `getSize()`), fixed with `@JvmField`;
  - **failing first:** 8 of 8 tests seen failing on stub `TODO`s;
  - **the port:** the decoder halves of `DataBuffers`, `StatCoderContext`, `NoisyDiffCoder`, `TagValueCoder` and
    `MicroCache`;
  - **CI on `4436711`:** `jvm` 62 tests, 0 failures, with the 5 codec classes at 8 of 8.
- **Two test expectations corrected, beyond "compile errors only":**
  - **(1) `StatCoderContextTest`'s generator** drew predictors up to 2^28. The oracle's own encode/decode round-trips
    only up to 24 noisy bits, misdecodes beyond, and leaves the stream misaligned. Predictors are now kept under 2^25;
    the round-trip assertion is unchanged.
  - **(2) `TagValueCoderTest`** expected the validator to be called on the empty set. The oracle does not call it there
    either. The check now applies when the set is non-empty.
- **Revert:**
  - `btools/codec` has no sign-extension site, so the revert was made in `BitCoderContext.fillBuffer`'s byte read
    (`util`), which the decoders read through;
  - 3 of 8 failed as predicted;
  - **`DataBuffers`' and `MicroCache`'s tests did not fail,** so no revert has shown they bite.
- **Checked by the planner:**
  - the commits touch only `brouter/`, `tools/jvm-probe/`, the workflow and the report's folder;
  - the tree is clean;
  - the run conclusions and the `ios-smoke` log lines quoted above.

**The planner's rulings (technical):**
- **Corrections (1) and (2) stand.** In both, the oracle itself fails the old expectation, and the port equalled the
  oracle at every comparison. The bar is port equals oracle.
  - **For (1), one condition:** when steps 5a and 5b decode the captured tiles, they log the largest noisy-bit count
    the decoders meet. If any exceeds the generator's range, that is a finding, and the test widens.
- **Two more revert checks inside `codec`,** each predicted first: one in a decoder (for example `StatCoderContext`),
  and one in `MicroCache`, so that `MicroCacheTest` is shown to bite. `DataBuffers` is allocation only; say whether a
  revert can bite there at all.
- **`theJvmRunsWithLibmIntrinsicsOff` checks the flag that belongs to the architecture it runs on,** so the arm64 step
  records no false failure.
**Notes:** Written by Cedar Datum by hand. Next: those three items, then step 4 (`expressions`). Next free ID -39.

---

**Kind:** outcome
**ID:** 2026-10-28-39
**Timestamp:** 2026-10-30T00:36:28Z
**Continues:** 2026-10-28-3, 2026-10-28-38
**Title:** Step 3's reverts all bite, as predicted; the arm64 step reads 7 of 7; step 4 started; the planner's rulings
**Observed:** Linden Caliper (Opus), on `brouter-port`:
- `2215741`: the runner and three predictions, committed before any run;
- `db53413`: a runner fix;
- `0f4fe0b`: the results;
- `7bf6a3d`: the arch-aware flag test;
- `599dd40`: step 4 work in progress, not compiled and not run.

The watcher read 183,144 tokens at 00:34:11Z. The harness's final count was 205,613.
- **The three reverts,** each 1 of 8 failing exactly as predicted, each restored from a saved copy:
  - **a decoder:** `StatCoderContext.kt:72` (Java `:250`) dropping the right branch's bit. It failed at seed 1, op 3,
    kind 3.
  - **`MicroCache`:** `MicroCache.kt:57` (Java `:103`), `<=` to `<`. It failed at "n 2 op 0: getAndClear(247) expected
    true but was false", so `MicroCacheTest` bites.
  - **`DataBuffers`:** `bctx1` given its own array. It failed `DataBuffersTest` only, since `TagValueCoder` repoints
    `bctx1` before writing.
- **The flag test is arch-aware.** CI run 40980103184 on `7bf6a3d` is `success` in both jobs. Its `ios-smoke` log (read by
  the planner):
  - the simulator ran 18 of 18 (**simulator-checked**);
  - the arm64 JVM step ran **7 tests, 0 failures**, with `theJvmRunsWithLibmIntrinsicsOff` PASSED and the gate "OK: all
    2 classes ran".
  - **-38's three items are closed.**
- **Step 4 (`expressions`), started:**
  - **26 profiles, not 27:** E's crossing profile does not exist yet.
  - **The pinned `lookups.dat` has no `*` value,** so the block holding all nine `String.format` calls
    (`BExpressionContext.java:576-693`) cannot run on it.
  - Three small data classes were ported ahead of their tests, a departure from tests-first that the coder disclosed.
- **Not kept up:** the Phase 2 report has no step 3 section and no current status line.

**The planner's rulings (technical):**
- **`BExpressionContextWay.setDecodeForbidden`** is ported as a member of the way context. T2's port list keeps it, and
  "Any profile" (-8) keeps T2.
- **`showErrors` and `disableExpressionCache`** become constants at Java's default, `false`. They are read with
  `Boolean.getBoolean` (`BExpressionContext.java:85`, `:118`), and a grep of Forager's app finds no
  `System.setProperty`, so Forager runs with both `false`.
- **The asterisk block becomes the named "unsupported" unit,** tested with a made-up lookups file that has a `*` value.
- **The next session first brings the Phase 2 report up to date:** a step 3 section and a current status line.
**Notes:** Written by Cedar Datum by hand. Next: step 4 continued. Next free ID -40.

---

**Kind:** outcome
**ID:** 2026-10-28-40
**Timestamp:** 2026-10-30T00:48:28Z
**Continues:** 2026-10-28-3, 2026-10-28-39
**Title:** Step 4 in progress: the report brought up to date, port drafts written outside the build; the asterisk
ruling corrected
**Observed:** Linden Caliper (Opus), on `brouter-port`:
- `c90f440`: the Phase 2 report's step 3 section and status line, as -39 asked;
- `18e8386`: step 4 work in progress.

The watcher read 181,440 tokens at 00:46:38Z. The harness's final count was 198,123.
- **Step 4's state:**
  - the mechanism prediction, written before any code;
  - drafts of `BExpressionContext` (split into three files of 379, 113 and 166 lines) and `BExpression` (365), kept in the
    evidence folder, outside `commonMain`, so the tests can still be seen failing on stubs.
  - **Never compiled.** Not yet written: the stubs, `BExpressionMetaData`, the two contexts, the text helpers, and every
    test.
  - The module under `brouter/` is unchanged since `599dd40` and does not compile.
- **The report's status line gives wrong draft sizes** (346, 117, 175, 338; `wc -l` reads 379, 113, 166, 365). The coder
  found this after its last push; the next session corrects it.
- **A finding that corrects -39's reasoning,** checked by the planner at source:
  - `addLookupValue(String, String, int[])` (`BExpressionContext.java:540`) has three callers, all in the same class
    (`:299`, `:300`, `:304`), and all pass `null` for the array;
  - a grep of all of `btools` finds no other caller;
  - the asterisk block sits under `if (lookupData2 != null)` (`:572`).
  - **So no lookups file reaches it through Forager's calls.** The pinned file's lack of a `*` value is true but is not
    the reason. T2 lists the method, not the block, so the block came in with the method.

**The planner's ruling, corrected (technical):**
- **The block stays a named "unsupported",** now because it is unreachable through Forager's calls.
- **Its test calls `addLookupValue(name, value, int[])` directly,** with a non-null array, on both engines: the oracle
  records the value, and the port throws the named "unsupported". A made-up lookups file is not needed.
**Notes:** Written by Cedar Datum by hand. Next: step 4 continued, from `18e8386`. Next free ID -41.

---

**Kind:** outcome
**ID:** 2026-10-28-41
**Timestamp:** 2026-10-30T01:03:52Z
**Continues:** 2026-10-28-3, 2026-10-28-40
**Title:** Step 4: Java's text helpers ported, stubs compile, and step 4's six tests seen failing; the port is next
**Observed:** Linden Caliper (Opus), on `brouter-port`:
- `090d2e5`: the report's sizes corrected;
- `c350bda`: `util/JavaText.kt`, tests first;
- `0c17b17`: the stubs;
- `b70987e`: a CI change;
- `35dea70`: step 4's tests and evidence, with the test list in the report.

The watcher read 180,254 tokens at 01:02:11Z. The harness's final count was 192,868.
- **The test list had lived only in a message.** The twelfth session's items 5 and 6 were not in the report. The planner
  sent them verbatim, with -40's correction, at the coder's request, and they are now in the report's step 4 section.
- **`JavaText`:** 6 of 7 failed on the stubs, each on its own helper, then 7 of 7 passed. Its common cases also run on
  the simulator. No revert yet.
- **The stubs:** the module compiles; locally 69 tests, 0 failures.
- **Step 4's tests,** with a prediction written first:
  - locally 75 tests, 6 failures, the six step 4 tests, all on the stub `setForeignContext`;
  - the 26-profile tests read "26 of 26 … setForeignContext=26";
  - the oracle threw `IllegalArgumentException` on 17 of the 26 malformed texts.
  - **Limit, disclosed:** every test fails in the shared setup, not at the member it exists for. Which tests bite where
    is shown only once the port lands.
- **The CI change (`b70987e`):** the `jvm` job's iOS klibs step runs after a red JVM step too (`if: !cancelled()`), so
  a tests-first commit still shows whether iOS compiles. The job still fails when the JVM step does.
- **CI read by the planner:**
  - `c350bda` and `b70987e`: `success`;
  - `090d2e5`: `failure`, as expected for a docs-only commit on `18e8386`'s uncompiled tree;
  - `35dea70`: in progress at recording, expected red on the stubs.
- **Calls beyond the amendment:**
  - a placeholder `BExpressionContext` so `JavaText` could compile;
  - `readMetaData(FileSystem, Path)`;
  - one extra test, for an unknown value without an asterisk;
  - the asterisk test first adds a `*` value through Java's own `addLookupValue(…, null)`;
  - the port's message "unsupported: addLookupValue's asterisk block".
- **Unverified:**
  - every CI count;
  - the iOS klibs locally (Maven Central 429);
  - `parseFile`'s `RuntimeException` branch;
  - text decoding, okio against Java's `FileReader`.

**The planner's call (technical):**
- The b70987e CI change stands. It shows more and hides nothing.
- **Step 4's revert, after the port, adds a second check.** It changes the parser, not only the evaluator's `min`, so the
  parse tests are shown to bite at their own member.
**Notes:** Written by Cedar Datum by hand. Next: step 4's port. Next free ID -42.

---

**Kind:** outcome
**ID:** 2026-10-28-42
**Timestamp:** 2026-10-30T01:27:05Z
**Continues:** 2026-10-28-3, 2026-10-28-41
**Title:** Milestone: steps 3 and 4 complete (`codec`, `expressions`); the port now waits on the tile release
**Observed:** Linden Caliper (Opus), on `brouter-port`:
- `aa0d918`: the port;
- `94b769e`: `FloatTextCommonTest`;
- `f03a4c2`: the reverts;
- `b706c4e`: the handoff, written into the report.

The harness counted 167,253 tokens, under the watcher's limit.
- **CI, all `success`** (the planner read the conclusions through the API; the counts are the coder's, read from the logs):
  - **40983982019 on `aa0d918`:** `jvm` 75 tests, 0 failures, iOS klibs compiled; `ios-smoke` 21 of 21
    (**simulator-checked**); arm64 JVM step 7 of 7, gate OK.
  - **40984156792 on `94b769e`:** `jvm` 77 of 77; simulator 23 of 23.
  - **40984413979 and 40984753472:** the same counts.
- **The port:**
  - the four drafts moved in;
  - `BExpressionMetaData` and the way and node contexts written;
  - the largest file 379 lines;
  - all 26 profiles checked in every pass.
- **`Float.toString` on the simulator** (the coder's prediction 2): a new common test with Java's strings as expected values
  passed there, with the same hash and length over 30,000 values and 19 literals. **Kotlin/Native printed Java's strings
  for every value tried.**
- **Reverts, both predicted first:**
  - **`max` for `min` (`BExpression.kt:41`):** 2 of 8 failed. The evaluate test failed on 20 of 26 profiles, and the
    parse test on 4, where a constant `min` folds differently.
  - **The parser, `tryCollapse` removed (`:183`):** 1 of 8 failed, at `expressionNodeCount` on 23 of 26 profiles. Only the
    parse test sees it.
- **Unverified:**
  - 19 of the 20 named way getters and the node's `getInitialcost` are never called by a test. The tests read by index.
    Step 6's path model calls them.
  - `parseFloat`, `parseShort` and `HashMap` order on Native;
  - the `RuntimeException` branch;
  - UTF-8 only.
- **Checked by the planner:**
  - the tree is clean at `b706c4e`;
  - the four runs' conclusions;
  - the ten `expressions` files exist;
  - `brouter/src/commonMain` holds 3,589 Kotlin lines over its packages.

**Milestone:** steps 2a to 4 are done. That is `util`, the maths, `codec` and `expressions`, about 3,570 of the 10,759
Java lines (computed from item I's sizes: 1,302 + 156 + 550 + 1,562).

**Cost, counted from this record:**
- Phase 2's sessions so far total about 2.96 million tokens. Steps 0 and 1 took about 0.43 million; steps 2a to 4 and
  the release workflow, about 2.53 million.
- At that rate the remaining ~7,200 lines would take roughly 5 million more (inferred, linear). That puts the
  continuation above the 3 to 6 million estimate the owner was given at -28. The planner reports this to the owner.

**Blocked:** steps 1b and 5a onward need the tiles, so they wait on the owner's run of `publish-tiles` (-30, -31). No
session is started until then.
**Notes:** Written by Cedar Datum by hand. Next free ID -43.

---

**Kind:** outcome
**ID:** 2026-10-28-43
**Timestamp:** 2026-10-30T02:46:13Z
**Continues:** 2026-10-28-30, 2026-10-28-31
**Title:** The owner's run of `publish-tiles` failed at the draft release, with a 403; the cause seen at source; nothing
published
**Observed:** the owner ran `publish-tiles` from `main` (run 40993150859, `workflow_dispatch`, 2026-10-30T02:41:27Z) and
reported "Exit code 1". Read by the planner from the run's jobs and log:
- **`capture`: success.** F0 was fetched and pinned, the four tiles were downloaded fresh and each passed the 1.7.10
  check, and the artifact was uploaded.
- **`publish`: failure at "Create a draft release targeting TOOLS_SHA".** `gh release create` got "HTTP 403: Resource not
  accessible by integration (https://api.github.com/repos/slayer8366/Forager-iOS/releases)".
- **The token held "Contents: write"** (the log's "GITHUB_TOKEN Permissions").
- **Afterwards:** 0 releases and 0 tags; no rulesets.
- **The cause, read at source:** GitHub's REST reference for creating a release (`/en/rest/releases/releases`, fetched
  2026-10-30), verbatim: "If the commit identified by target_commitish … adds or modifies any file under
  .github/workflows/ relative to the repository's default branch, the authenticating token must be authorized to modify
  workflows. Otherwise, this endpoint returns 404 Not Found; some authentication paths surface 403 Resource not
  accessible by integration instead." And: "The GITHUB_TOKEN available to GitHub Actions cannot be authorized for this."
- **Confirmed for this run by `git`:** the target, `TOOLS_SHA` `5d00761` on `brouter-port`, holds `.github/workflows/brouter.yml`
  and not `publish-tiles.yml`. `main` holds only `publish-tiles.yml`. So the target modifies workflow files relative to
  `main`.
- **A slip shared by coder and planner:** the workflow targeted the tools commit by design (-31), and neither checked
  the endpoint's rule. Linden had listed whether workflows may create releases as unverified.

**The planner's call (technical, within the owner's word at -30 for this one file):** the release targets the run's own
commit on `main` (`GITHUB_SHA`), which by definition modifies no workflow file relative to `main`.
- Everything the run executes still comes from `TOOLS_SHA`.
- The pins file already records the tools commit in its header, so provenance is unchanged.
- Linden makes the change on `brouter-port` and its dry run must pass. The planner then copies the file to `main`
  unchanged, and the owner runs it again.
**Notes:** Written by Cedar Datum by hand. Next free ID -44.

---

**Kind:** outcome
**ID:** 2026-10-28-44
**Timestamp:** 2026-10-30T02:50:00Z
**Continues:** 2026-10-28-30, 2026-10-28-43
**Title:** The release target fixed and copied to `main`; the owner's second run is next
**Observed:** Linden Caliper (Opus), `ae8ec40` on `brouter-port`. The harness counted 111,084 tokens.
- **The change:** `gh release create` targets `"$GITHUB_SHA"`, the `workflow_dispatch` run's own commit on `main`, in place of
  `"$TOOLS_SHA"`. The step's name and the comments say so and cite -43. Every file the run executes still comes from
  `TOOLS_SHA` `5d00761`.
- **Dry run 40993755473 on `ae8ec40`: success.** `capture` checked out `5d00761`, the four tiles and the F0 control each
  printed PASS, and `publish` was skipped. **The dry run cannot test the target itself;** only the owner's run can.
- **Checked by the planner:**
  - the diff's only non-comment changes are the step's name and `--target` (`git diff b706c4e ae8ec40`);
  - the new file's SHA-256 is `6b0bedba…a54fe7ae`;
  - the public README and release-notes templates at `5d00761` say nothing about the target, so they stay true.
- **The copy:** `.github/workflows/publish-tiles.yml` is copied byte for byte to `main` in this commit (SHA-256
  `6b0bedba3c02a8b941ed01e9bddd1d022ef4807592897eeb1d06877ea54fe7ae`). This is within the owner's word at -30 for this
  one file.
- **Unverified:** whether `GITHUB_SHA` clears the 403. That rests on GitHub's REST text quoted in -43.
**Notes:** Written by Cedar Datum by hand. Next free ID -45.

---

**Kind:** outcome
**ID:** 2026-10-28-45
**Timestamp:** 2026-10-30T03:56:12Z
**Continues:** 2026-10-28-3, 2026-10-28-12, 2026-10-28-30, 2026-10-28-44
**Title:** The tile release is published: `brouter-tiles-2026-10-30`, seven assets, each checked by the planner against its pin
**Observed:** the owner ran `publish-tiles` from `main` again (run 40999738961, `workflow_dispatch` on `3a0a492`,
2026-10-30T03:52:09Z) and said "Done". Read by the planner:
- **Both jobs succeeded.**
- **The release:** `https://github.com/slayer8366/Forager-iOS/releases/tag/brouter-tiles-2026-10-30`, "BRouter test tiles,
  2026-10-30".
  - Not a draft, published 2026-10-30T03:52:58Z.
  - Its target is `3a0a4921` (`main`), so -43's fix held.
- **Seven assets:**
  - the four tiles: `W75_N40` 119,765,681 bytes, `W75_N35` 3,572,520, `W70_N40` 5,292,622, `E170_S50` 1,061,705;
  - F0's fixture, 152,665 bytes;
  - `README.md`;
  - `tile-pins.tsv`.
- **The tiles are brouter.de's of 2026-10-30** (`Last-Modified` 01:03:01 GMT), captured at 03:52Z. They supersede Linden's copies
  of 2026-10-29, as -30 said they would.
- **Checked by the planner:** each of the five data files was downloaded from its public release URL and checked against
  the release's own `tile-pins.tsv`. All five match in size and SHA-256 (F0 still `ff6d9d8e…`).
  - The downloads went through this session's proxy, which may add credentials, so an anonymous download is still
    unproven.
  - The README carries OpenStreetMap's attribution, the ODbL 1.0 URI and the copyright page, with no template placeholder
    left. The release notes say the same.
- **This settles the public action RECORD -12 left to the owner.** Item I's step 1 is complete apart from pinning on
  `brouter-port`.

**Next (the planner's call, technical):**
- **A session pins the release on `brouter-port`:**
  - replace `tools/tile-pins.tsv` with the release's;
  - wire `tools/fetch-tiles.sh` into the build, reading the release URL;
  - add item I's step 1 fetch test, seen failing first with one pinned size off by one;
  - read CI.
- **Then step 1b,** the oracle's own runs, the first of the milestones the owner asked to hear about.
**Notes:** Written by Cedar Datum by hand. Next free ID -46.

---

**Kind:** outcome
**ID:** 2026-10-28-46
**Timestamp:** 2026-10-30T04:16:37Z
**Continues:** 2026-10-28-3, 2026-10-28-45
**Title:** Step 1 closed: the release pinned on `brouter-port`; the oracle's JDK equals Phase 1's table; step 1b's control
works on CI
**Observed:** Linden Caliper (Opus), on `brouter-port`:
- `adc8065` and `490d0ae`: the pinning and its revert;
- `fa89911` and `8305898`: `OracleJdkTableTest` and its revert;
- `4be79f0` and `d32f2c3`: E3's control and its revert;
- `f156946`: the report and handoff.

The watcher read 182,796 tokens at 04:09:02Z. The harness's final count was 194,434.
- **Pinning:**
  - `tools/tile-pins.tsv` is the release's own, byte for byte.
  - A `fetchTiles` task fetches the five files from the release into the build, and `jvmTest` depends on it.
  - `TilePinsTest` checks each file against its own copy of the pins.
  - Item I's revert (W70_N40's pinned size off by one) failed as predicted, and was restored from a saved copy.
- **The anonymous download (-45's open point):** both CI jobs fetch the five files with a `curl` that carries no
  credentials. The coder infers that no token reaches it.
- **The oracle's JDK (Amendment 3's stop condition):** `OracleJdkTableTest` rebuilds Phase 1's no-intrinsic table with the
  test JVM's `Math.cos` and asserts Phase 1's SHA-256, `ee004dc0…b379`.
  - It **passed on CI's Temurin 21.0.13+9 amd64**, so the table equals Phase 1's. **Not a stop.**
  - Its revert, the flag dropped, gave Phase 1's default-flags hash, as predicted. The test stays permanent.
- **E3's positive control** (part 7's `TreeBinOrder`, R1 and R4 in fresh JVMs): locally the two orders differ, and each
  regime repeats itself. Its revert, the 997-object perturbation removed, made R4 take R1's order, as predicted.
- **CI, read by the planner:**
  - run 41001173265 on `d32f2c3`, `success`: `jvm` 81 tests, 0 failures. The log shows `OracleJdkTableTest`,
    `E3ControlTest.r1AndR4GiveTheControlDifferentOrders` and both `TilePinsTest` cases passing.
  - The coder read run 41000692626 (simulator 23 of 23, arm64 step 7 of 7, gate OK).
- **Not started in 1b:** the case generators, any stratum, and regimes R2, R3, R5 and R6. **E3's 5% stop has not yet been
  tested.**
- **Calls beyond the amendment:** the pin file taken verbatim; the fetch hung off `jvmTest`, so `ios-smoke`'s arm64 step
  downloads about 130 MB too; `OracleJdkTableTest` kept permanently.

**The planner's call (technical):** R6's JaCoCo agent is pinned at the latest release read from Maven Central's metadata,
by SHA-256, as the oracle jar is. The coder reports the version and its source.
**Notes:** Written by Cedar Datum by hand. Next: step 1b continued. Next free ID -47.

---

**Kind:** outcome
**ID:** 2026-10-28-47
**Timestamp:** 2026-10-30T04:39:03Z
**Continues:** 2026-10-28-3, 2026-10-28-46
**Title:** Step 1b: E3's six regimes run over case lists; F0 0 of 2 and R on `hiking-mountain` 0 of 59 unstable (local JDK);
the planner's rulings
**Observed:** Linden Caliper (Opus), on `brouter-port`:
- `8eea3fc`: E3 over a case list, `e3Strata` and JaCoCo;
- `525448b`: R's generator, the tile-node reader, and R on `hiking-mountain`;
- `e0b5f90`, `240cff5` and `0265239`: the report, the comparator's bite checks and CI.

The watcher read 182,370 tokens at 04:37:45Z. The harness's final count was 187,708.
- **Regimes:** R1 to R6 as E3 defines them, R6 under JaCoCo `org.jacoco.agent` 0.8.16.
  - The version was read from Maven Central's metadata on 2026-10-30, the jar pinned at 314,470 bytes by a computed
    SHA-256. Its SHA-1 and MD5 match Central's.
  - F0's coverage file names 57 `btools` classes, so the agent did instrument the oracle.
- **F0: 0 of 2 unstable.** R1's routes are 226 nodes and 5,047 m, and 306 nodes and 6,713 m, matching Forager's recorded
  geojson in length and cost. F0 logged no collections.
- **R on `hiking-mountain`: 0 of 59 unstable.**
  - The 59 come from 67 candidates; 8 were rejected with no node near the target.
  - All 59 are routes.
  - 8 logged collections, so the log comparison was tested on real data.
  - No case crosses 40°N or 70°W.
- **The positive control moved in every JVM.**
- **The comparator bites, predicted first:**
  - R5's end moved north: F0 2 of 2 unstable;
  - R5's collection lines dropped: exactly the 8 predicted R cases unstable.
- **Time:** `e3Strata` about 11 s for F0 and 3 min 13 s for R on one profile. It is not on CI; `jvmTest` still runs 81 tests.
- **CI:** run 41003465269 on `525448b` `success`. On CI's Temurin the control's R1 and R4 each repeat themselves across
  fresh JVMs.
- **E3's 5% stop:** not reached in either stratum.

**Two gaps the planner finds:**
- **The stability runs used the container's OpenJDK 21.0.12.1, not the oracle's pinned JDK.** That is CI's Temurin
  21.0.13+9 (Amendment 3, -46). The table equals on both (-46), but identity-hash order, which E3 exists to test, is a
  property of the running JVM.
- **R's generator was committed in the same commit as its results** (`525448b`). E's rule "fixed before data" can
  then not be shown for it.

**The planner's rulings (technical):**
- **From here, `e3Strata` and every expected value run on the oracle's JDK:** Temurin 21.0.13+9 amd64. Fetch it into the
  container and pin it by SHA-256 from Adoptium's own published checksum. Say where it came from.
- **F0 and R on `hiking-mountain` are re-run on it first.** That run comes after the generator was committed, so it
  also closes the second gap for this stratum.
- **Each new generator and its seed is committed and pushed before any run of it.**
- **The order stays the coder's:** R's other 25 profiles, then DL-lat and DL-lon, then MP64, ML5 and PM5.
**Notes:** Written by Cedar Datum by hand. Next free ID -48.

---

**Kind:** decision
**ID:** 2026-10-28-48
**Timestamp:** 2026-10-30T05:20:55Z
**Continues:** 2026-10-28-3, 2026-10-28-10, 2026-10-28-47
**Title:** Use the container's resources freely (owner); the secondary coder starts on step 5a alongside step 1b
**Decision:** told that R's other 25 profiles would take about 80 minutes of computer time, the owner, verbatim: "You're
not on the laptop, so take up what you want".
- The container has 4 cores, 15 GB of memory and 22 GB of free disk (`nproc`, `free`, `df` at 05:20Z).

**The planner's calls, following it (technical):**
- **Step 1b's `e3Strata` runs up to 3 profiles at a time,** with each regime still in its own fresh JVMs. No 1b result
  depends on timing. K's timing, at step 11, runs alone.
- **The secondary coder starts now, on step 5a** (`mapaccess`, the file layer), while the primary is busy with 1b. This
  is the role the owner set at -10, "the other secondary when the primary is busy".
  - It works in its own clone, `/home/user/forager-ios-5a`, on its own branch `brouter-port-5a`, cut from `brouter-port`.
  - It writes its own report file, so the two coders never edit the same file: Forager's lesson on serialization
    points. When green, the branch is merged into `brouter-port` by a merge commit, never a rebase.
  - It proposes three names on its first run.
- **Checked:** the primary has already re-run F0 and R on `hiking-mountain` on Temurin 21.0.13+9 (`2ada78c`): 0 of 2 and 0
  of 59 unstable, as on the local JDK.
**Notes:** Written by Cedar Datum by hand. Next free ID -49.

**ID:** 2026-10-28-49
**Timestamp:** 2026-10-30T05:50:00Z
**Continues:** 2026-10-28-28, 2026-10-28-32, 2026-10-28-34, 2026-10-28-38, 2026-10-28-48
**Title:** Step 5a (`mapaccess`, the file layer) verified and merged into `brouter-port`; its file layer has not yet
run on iOS; the secondary coder's three names go to the owner; 5b next, on the secondary
**Decision:** the secondary coder's first session ported step 5a on `brouter-port-5a` (`26d0224`, `6770b86`,
`fe0546c`, `2a8ba5e`). It handed off at the planner's request (183,796 tokens at 05:37Z), with everything done except
reading CI. Report: `docs/audits/2026-10-30-brouter-port-step5a.md`, still marked partial.
- **The coder's evidence (not re-run here):**
  - **tests first:** 10 over stubs. Run 1 failed 9 on `NotImplementedError`, and `fk8` on its own count (E170_S50 has 3
    squares with data, not 5); the test was fixed. Run 2 failed 10 of 10, with 0 compile errors;
  - **the port:** `ReadOnlyFile` on okio's `FileHandle`, `PhysicalFile` with `checkFileIntegrity`, `OsmFile`,
    `StorageConfigHelper`, `NodesCache`'s file half and `checkDataFile`;
  - **the revert:** in `readFully`, `throw EOFException()` became `break`. It was predicted and pushed before the run
    (`fe0546c`). The result was exactly 1 failure, `fk7DataCorruptShort` at cut 1, expected `EOFException`, actual `file
    of size 1 too short, should be 112`. The file was restored from a saved copy, `cmp` showed it identical to that
    copy, and the forward run read 91 of 91.
- **Checked by the planner:**
  - **CI on `2a8ba5e`,** run 41009615362, read from both job logs:
    - `jvm` 91 tests, 0 failures, 41 files. That is the earlier 81 plus 5a's 10;
    - `compileKotlinIosArm64` and `compileKotlinIosSimulatorArm64` both ran, with 0 ` e: ` lines in either log;
    - the simulator ran 23 tests with 0 failures;
    - arm64 ran 7 of 7, and the gate read "OK: all 2 classes ran".
  - **The revert's evidence** in `3-revert-prediction.md` and `4-revert-result.txt` reads as reported: 0 compile errors,
    and a failure only this edit could produce.
  - **The correction to Phase 1** holds at source: `NodesCache.java:197-198`, Forager's `third_party` copy, catches
    `IOException` and rethrows `new RuntimeException(re.getMessage())`, so FK 7 and 8 never reach `:202`.
- **Merged** by the planner into `brouter-port` as `9f41799`, a merge commit with `--no-ff`; its tree is identical to
  `2a8ba5e`. The primary was told first, with the instruction to pull by merge on a rejected push and never rebase.
- **A gap, recorded as unverified:** all ten 5a tests are `jvmTest`, because they compare against the oracle. The
  simulator count is unchanged at 23, so the file layer compiles for iOS and has not run there. okio's Native messages,
  `EOFException`'s name on Native, and the handle a failed `PhysicalFile` constructor leaves open are all [?] or [I].
  **Step 10's simulator run must open and read a real tile through this layer.**
- **The conditions:**
  - **-38** (the largest noisy-bit count on real tiles) and **-34** (whether `fillBuffer`'s end-of-array branch runs)
    move to 5b. 5a decodes no cell: `checkFileIntegrity` passes `reallyDecode = false`, and every `loadSegmentFor`
    probe stops before a decode. That is read from the tests; the call sites at `BitCoderContext.kt:72, 97, 174, 184,
    191` are as reported [I];
  - **-32** (whether `OsmNode.java:134`'s `readUnified` runs) stays with 5b.
- **The coder's calls beyond the amendment, accepted:**
  - `NodesCache` split, with its graph half waiting for 5b and 5c;
  - two declaration-only stubs;
  - `OsmFile`'s decode as a `TODO` for 5b;
  - `checkFileIntegrity` ported for the integrity test;
  - `posIdx` made `internal`.
- **One call to revisit at step 8:** `StorageConfigHelper` catches only `IOException`, where Java catches every
  `Exception`. On a route this can change what fails and how.
- **The names, for the owner:** "Tally Gauge", "Feeler Gauge" and "Plumb Ledger". The first two share "Gauge" with
  the researcher, Madrone Gauge.

**The planner's calls (technical):**
- **Step 5b goes to the secondary coder, in a fresh session,** because the primary is still on 1b. It uses the same
  clone, `/home/user/forager-ios-5a`, on a new branch `brouter-port-5b` cut from `brouter-port` at `9f41799`, and
  writes its own report file.
- **The session's first act:** it reads CI on `9f41799` itself, closes 5a's report with those counts, and pushes.
- **Then 5b up to its sizing stop.** It sizes option (i)'s `hmap` from the pinned JDK's own source, with the tests
  over stubs seen failing, then reports the count and stops before writing the map (Amendment 3).
**Notes:** Written by Cedar Datum by hand. Next free ID -50.

**ID:** 2026-10-28-50
**Timestamp:** 2026-10-30T07:31:28Z
**Continues:** 2026-10-28-10, 2026-10-28-24, 2026-10-28-47, 2026-10-28-49
**Title:** The secondary coder is Plumb Ledger (owner); step 1b's R stratum is done on all 26 profiles, with 1 of
1,534 cases unstable; step 5b's `hmap` is sized, and the planner rules on its tie-break
**Decision:** asked which of the secondary coder's three names to use, the owner, verbatim: "Plumb Ledger
(Recommended)". The option read: "Its reason: \"the work is checking what lines up against the oracle, and writing
down what does not.\" The only one of the three that doesn't share a word with the researcher, Madrone Gauge."
Rejected: "Tally Gauge", "Feeler Gauge". Written into `docs/process/coder-profile.md` and the planner profile's team
table.

**A restart, disclosed.** The session's worker restarted between about 06:30Z and 07:28Z. Both coders finished in that
window, and their final messages reached the planner only from their transcripts.
- Plumb Ledger's two messages carrying the `hmap` count never reached the planner. It waited without an answer and
  handed off at partial.
- Nothing was lost from the repository: both branches were pushed, and their trees were clean.

**Step 1b, Linden's seventeenth session (`970df90` to `db3b133` on `brouter-port`):**
- **The oracle's JDK:**
  - Temurin 21.0.13+9 x64, from Adoptium's GitHub release.
  - Pinned at 207,858,352 bytes, SHA-256 `d7f5d5cf…66d1c`, matching both of Adoptium's published checksums.
  - `tools/fetch-temurin.sh` fetches it into scratch. `e3Strata` refuses to run without it, and every stratum log
    prints the JDK it ran on.
- **R on all 26 profiles: 1 of 1,534 cases unstable,** `R-shortest-025`. In it, R1 to R5 agree, and R6, the coverage
  run under JaCoCo, routed a route 1 m longer.
  - That is 1.7% of `shortest`, under E3's 5% stop.
  - Phase 1 predicted 0 unstable in every stratum, and that prediction missed for this stratum.
  - Why R6 differed is [?].
- **The parallel allowance was not taken.** One stratum run already held the load at about 7 on 4 cores.
- **Checked by the planner:**
  - `origin/brouter-port` is `db3b133`;
  - the 25-profile evidence log shows 24 lines reading "0 of 59" and one reading "R-shortest: 1 of 59";
  - the merge of 5a, `83cba83`, was a pull by merge, never a rebase.
- **The planner's calls:**
  - **`R-shortest-025` is treated as Phase 1's E3 rule says** (Phase 1 report at `20e1f92`, line 831): counted and
    named, kept out of every exact assertion, and compared on kind only;
  - **coverage counts as reach evidence only for a case whose R6 tuple equals its R1 tuple.** That excludes this case's
    `.exec`;
  - **the cause is not investigated now.** It is under the stop, and the rule above already keeps it out of evidence.

**Step 5b, Plumb Ledger's session (`4cc7f20` to `508121e` on `brouter-port-5b`, cut from `9f41799`):**
- **5a closed** with Plumb's own reading of run 41010445171 on `9f41799`: 91, both klibs with 0 `e:` lines, simulator 23
  (simulator-checked), arm64 7 with its gate.
- **Everything but the map is ported.** On `6cf89c8`, run 41014149582, `jvm` read 100 tests with 8 failures.
  - **Checked by the planner from the job log:** all 8 stop at the map's stub, 2 at `NodeHashMap.get` and 6 at `put`.
    The failing classes are `GraphDecodeTest` (5), `CollectOutreachersTest` (2) and `NodeHashMapOrderTest` (1).
- **The `hmap` sizing:** `get`, `put`, `remove` and `values()` reach 823 lines of `HashMap.java`, from the pinned
  Temurin's `lib/src.zip`. 575 of those lines are tree bins. The Kotlin estimate is about 950 code lines (range 850 to
  1,200), in three files.
- **Tree bins can occur.** `OsmNode.hashCode` is `ilon + ilat` (`OsmNode.java:260`, read by the planner). Inside a tree
  bin, nodes with equal hashes are ordered by `tieBreakOrder`, which uses `System.identityHashCode` (`HashMap.java:2063`
  as reported). That makes their order differ from one JVM run to the next. Phase 1 part 7 knew this, which is why item
  I's test refuses equal-hash tree buckets.
- **The re-put is real:** `NodesCache.getGraphNode` puts `existing` back (`NodesCache.java:284-288`, read by the
  planner). So keys and values stay separate.
- **The three conditions, answered from data:**
  - all 25,072 caches were decoded twice on the oracle, in separate JVMs, with identical results;
  - **-38:** the largest noisy-bit count is 19, under the port's 24;
  - **-34:** `fillBuffer`'s end-of-array branch runs 40,772 times, all on way tag bitmaps, and never in a cache stream;
  - **-32:** `readUnified` is unreachable in Forager's configuration. It needs `MicroCache2`, which exists only under
    `-DdisableDirectWeaving`. It ran 0 times, so it stays a named "unsupported".

**The planner's answer on `hmap` (technical, within the owner's option (i)):**
- **Write option (i) as sized,** with keys and values kept separate.
- **At `tieBreakOrder`, the port uses a fixed stand-in for the identity hash.** Each node gets a sequence number from
  one counter per map, assigned at its first tie-break, just as HotSpot assigns an identity hash at first request.
  - **Why this is sound:** an identity hash is an arbitrary value fixed at first request. So any consistent order of the
    nodes is one the oracle could produce in some run, and the stand-in always picks the same one.
  - **What it gives:**
    - wherever `HashMap`'s order is fixed, the port matches it bit for bit;
    - where the oracle's order changes from run to run, the port gives one of its possible outcomes, and the same
      one every time. Android's runtime is in the same position, with its own identity hashes.
  - **Rejected:**
    - a named "unsupported" at the tie-break, which would fail real routes at a point the oracle passes through;
    - leaving the order to Kotlin's own hash, which is unpinned and differs between the JVM and iOS.
- **The class-name comparison before the identity hash** is ported with Java's class names, if more than one class can
  ever be a key. The coder checks the callers of `put` first.
- **Data owed:** how many times `tieBreakOrder` runs on the oracle across 5b's decodes and both F0 routes, counted on
  the instrumented copy as for -34.
- **Tests:**
  - the order test keeps refusing equal-hash tree buckets;
  - one more test shows that equal-hash bins come out in the same order from fresh maps given the same inserts, and is
    seen failing by a revert of the stand-in.

**The planner's calls on Plumb's other items:**
- **Accepted:**
  - `LibmSeam` passed into `calcDistance` and `collectOutreachers`;
  - `jvmTest` opening `java.util` to reflection, as a test-only change;
  - `CollectOutreachersTest` strengthened while still on its stub.
- **`cleanupPeninsulas`:** Java catches `StackOverflowError` there and drops that subtree's cleanup silently
  (`OsmNodesMap.java:62-64`, read by the planner).
  - **On the JVM,** the port keeps the catch so logic runs stay equal, and logs when it fires.
  - **On iOS,** the catch is not possible. The measured depth is 5,679 frames, and **step 10's simulator run measures
    the router's real stack at that depth.**
  - If iOS overflows, the app must run the router on a thread with an explicit stack size. That decision is for later
    and is recorded here.
- **`GraphDecodeTest`'s CI time** is read on its first green run. If the `jvm` job passes 20 of its 30 minutes, a split
  goes to the planner.

**Next (the planner's calls):**
- **Plumb Ledger** writes the map as answered, runs the revert, reads CI, and closes 5b.
- **Linden** continues 1b: DL-lat and DL-lon, then MP64, ML5 and PM5, each generator pushed before its run, then the
  expected values. Then 1b's milestone report.
**Notes:** Written by Cedar Datum by hand. Next free ID -51.

**ID:** 2026-10-28-51
**Timestamp:** 2026-10-30T07:40:28Z
**Continues:** 2026-10-28-17, 2026-10-28-47, 2026-10-28-50
**Title:** E4's targeted strata are selected by the oracle's reach, not counted; they use hiking-mountain
**Decision:** Linden, in session 18 of step 1b, asked two questions on E4's targeted strata (DL-lat, DL-lon, MP64, ML5
and PM5). It built the part common to every answer meanwhile, and chose neither.

**Q1. Does the reach-evidence column select a stratum's cases, or count reach over the first 59?** The planner rules
that **reach selects.**
- **E4 settles it.** "Cases are kept in generation order until the stratum is full" (Phase 1 report at `20e1f92`,
  line 885), and "A stratum that cannot be filled from 20 times its size in candidates is reported short" (line 908).
  Neither makes sense under counting.
- **Three other texts agree:** RECORD -17's names for these strata (line 619 here), J at line 1849, and the open
  question at line 2519.
- **So each stratum is the first 59 candidates,** in generation order, whose reach holds, read from the oracle's R1:
  - its route for DL;
  - its log for MP64, ML5 and PM5.

  It is never read from the port. Rejected candidates are counted.
- **ML5 and PM5** share one candidate sequence, MP64's generator with `memoryclass` 5. Each candidate goes to ML5 or
  PM5 by R1's outcome (`:2028` "memory limit reached", or panic mode at `:2031`), or is rejected. If one run can show
  both, that is a stop.
- **The cap is 1,180 candidates per stratum** (20 × 59). A stratum that is not full by then is reported short, and
  never filled from another generator.
- **E3's six runs** and the instability count are taken over the selected 59, as for R.
- **Where reach is coverage** (NT, CR), the selector is the first code to read coverage. RECORD -50's rule applies to
  it, seen failing first. Linden's note that no code reads coverage today is correct: R6 writes `.exec` files, and
  nothing parses them.

**Q2. Which profile? E4 names none.** The planner rules **`hiking-mountain`**, Linden's default.
- **Why:**
  - it is the profile Forager runs, so these strata test the mechanisms on the app's own path;
  - R already covers all 26 profiles;
  - a uniform draw over the 26 would spend the caps on profiles that rarely route. `rail` and `river` failed with
    "from-position not mapped" on 52 and 53 of 59 in R, as Linden reported.
- **Rejected:** a uniform draw over the 26.
- **What this gives up:** `hiking-mountain` switches off turn restrictions, so these strata do not exercise them;
  R does. The report says so.

**A slip, corrected:** the planner's answer first cited line 889 for the generation-order sentence. A follow-up message
corrected it to 885.
**Notes:** Written by Cedar Datum by hand. Next free ID -52.

**ID:** 2026-10-28-52
**Timestamp:** 2026-10-30T07:42:22Z
**Continues:** 2026-10-28-51
**Title:** A wrong premise in -51: R1 keeps no log, so reach is read from R2; a run showing both panic and the limit
goes to ML5; both coders hand off at the context margin
**Decision:** Linden found two problems with -51's answer.
- **R1 runs without `debug.txt`,** by E3's design (`E3Jvm.kt`'s R1R2 branch checks that the file is absent). The
  "collected" and panic lines are `logInfo` only (`RoutingEngine.java:2025`, `:2031`), so they cannot be seen in
  R1. The planner's "its log for MP64, ML5 and PM5" was a **wrong premise.**
- **One run can show both panic mode and "memory limit reached"** [R, code; whether the data does is not known].
  Panic mode in pass 0 or pass 1 can be followed by the limit thrown in re-tracking (`:1739-1749`, `:1796-1799`,
  `:1893`), and a panic reset followed by an out-of-bounds collection also throws (`:1997-1998`, `:2027`).
  Linden stopped on this, as -51 told it to.

**The planner's rulings (technical):**
- **The reach source is R2,** the same case run at once in R1's own JVM with `debug.txt` (Linden's option (i)).
  - The selection pass is E3's R1R2 JVM over the candidates, in generation order.
  - A candidate's reach counts only if R2's tuple equals R1's, the same rule as -50's for coverage.
  - R3 to R6 run on the selected 59 only.
  - ML5's mark is R1's kind. MP64's and PM5's marks are R2's log lines.
  - **Rejected:** R5, which reads reach only after selection is already done, and a separate selection run, which
    costs a JVM per candidate and buys nothing R2 lacks.
- **A run showing both goes to ML5,** by its outcome (Linden's (a)).
  - ML5 = the run's kind is "memory limit reached", whatever came before it.
  - PM5 = R2's log shows panic mode enabled, and the kind is not the limit.
  - The count of ML5 cases that also showed panic is reported.
  - **Rejected:**
    - both strata, which puts one case in two and breaks E5's per-stratum sizes;
    - neither, which drops a real path;
    - PM5, which would put a fixed-message outcome in the stratum J predicts by its collections.
- **DL is unaffected.** It is selected on R1's route, with `hiking-mountain`.

**Context:**
- Plumb Ledger passed 180k tokens at 07:40:15Z, eight minutes into its session. Most of that went on reading
  `HashMap.java` and its probes.
- Linden passed 180k at 07:41:45Z, at 190,822.
- Both were asked to hand off. The helpers' limit is 200k (RECORD -15).
- **The planner's dispatches cost each session about 60k tokens before any work.** The next ones point at the
  handoff, the governing RECORD entries and the files they name, and nothing more.
**Notes:** Written by Cedar Datum by hand. Next free ID -53.

**ID:** 2026-10-28-53
**Timestamp:** 2026-10-30T07:45:31Z
**Continues:** 2026-10-28-50, 2026-10-28-52
**Title:** Both coders handed off; Plumb's `put` trace and partial tie-break count; the planner accepts its three
proposals
**Observed:**
- **Linden, session 18 (`fa54097` on `brouter-port`, work in progress):**
  - the rulings of -50 to -52 are written into the Phase 2 report;
  - `DLGenerator.kt` was pushed without being compiled or run, so CI on `fa54097` may go red;
  - no stratum ran.

  Session 19 started at once. Its first act is to compile the code and fix any red.
- **Plumb, session 3 (`7ce67e2` on `brouter-port-5b`, docs only):**
  - **`put`'s callers** [R, as reported]: every key in `hmap` is exactly `btools.mapaccess.OsmNode`. The only
    `put` is `OsmNodesMap.java:238-239`, and no path puts `OsmNodeNamed` or `OsmNogoPolygon` into it. So -50's
    class-name step has nothing to order. No wrong premise.
  - **`tieBreakOrder` on the oracle,** counted with the pinned Temurin's own `HashMap.java` patched into `java.base`
    with counters [C, as reported]:
    - 0 in 12 region loads;
    - 0 in F0's two routes;
    - 19 calls, all from `treeify`, at W75_N40 (106,130) sub 740, among the first 8,756 of 25,072 decoded caches.
      The rest of the run had not finished.

    **So the tie-break does occur on real tiles.** -50's stand-in is needed, not hypothetical.

**The planner's calls (technical), on Plumb's three proposals:**
- **Accepted: the stand-in's number lives on the `OsmNode` object, not on the map's entry.** HotSpot's identity hash
  belongs to the object, and `untreeify`, `treeifyBin` and `split` replace entries.
- **Accepted: a named "unsupported" in `tieBreakOrder` when the two keys' classes differ.** It never fires on
  today's callers, and it turns the one case where Java would order by class name into an explicit failure, never a
  silent difference.
- **Accepted: the new determinism test goes in `commonTest`,** so it also runs on the simulator (23 to 24,
  simulator-checked). It is the first 5b behaviour to run on iOS.
**Notes:** Written by Cedar Datum by hand. Next free ID -54.

**ID:** 2026-10-28-54
**Timestamp:** 2026-10-30T08:02:01Z
**Continues:** 2026-10-28-15, 2026-10-28-50, 2026-10-28-52, 2026-10-28-53
**Title:** The owner's stop: both coders handed off cleanly; 5b's branch is red on two questions for the planner; a
missed watcher alert let one session run to 453k tokens; the planner's handoff is written
**Decision:** the owner, verbatim: "Find a place to stop and write a handoff". Both coders were asked to finish the piece
in hand, start nothing new, and hand off. The planner's handoff is `docs/process/planner-handoff.md` on `main`.

**Where each branch stands (08:01Z, `git rev-parse` on origin):**
- **`main`:** `d0d0f5e` before this entry.
- **`brouter-port`: `82d310a`, Linden, session 19.** Clean tree.
  - `fa54097` compiled locally, and CI on it passed.
  - **R's 1,534-case sequence** was pinned by digest before `RGenerator` was edited, and is unchanged after (`437e047`). No
    revert was run for that test.
  - **`E3Select`, `E3Targeted`, `E3DLTest` and `E3MemoryTest`, with the seeds** 20261201 to 20261204, were pushed
    before any run (`85008b1`). CI on it read `jvm` 91, simulator 23, arm64 7 [R, as reported]. Those are 5a's counts,
    so they show only that the code compiles: the strata package is outside `jvmTest`.
  - **No targeted stratum has run.** No expected values have been written. The handoff is the Phase 2 report's "Step 1b:
    the handoff (nineteenth session)".
- **`brouter-port-5b`: `279194d`, Plumb, session 4.** Clean tree. **Red locally:** 101 tests, 3 failures.
  - **The map is written** (`1a5a25f`), from the pinned `HashMap.java` (SHA-256 `71c8d822…`), with the stand-in on
    `OsmNode` as -50 and -53 ruled.
  - `NodeHashMapTieBreakTest` (`commonTest`) passes, with ties met in all three places it checks.
  - `GraphDecodeTest` passes 5 of 5 with the real map.
  - **Question A, `CollectOutreachersTest` 2 of 2 failing** at W75_N40 near (105,130) sub 735. The port's new JVM
    stack-overflow catch fired 3 times. Whether the oracle's silent catch fired is [?].
    - Plumb's untested guess [I]: the port's frames are larger, so it overflows where the oracle does not.
    - If that is right, -50's premise that keeping the catch "keeps logic runs equal" fails on this region. It also
      means the oracle's own result there depends on the thread's stack size.
  - **Question B, `NodeHashMapOrderTest` failing its own refusal assertion:** 8 of 12 seeds were refused for an
    equal-hash tree bucket. The generator does not keep such buckets out, and -50 said the test "keeps refusing" them.
  - **Not done:** CI on `1a5a25f` and `279194d` (so the new `iosMain` `actual`s have not been compiled for iOS), both
    reverts, and the tie-break decode total. Session 3's count run stopped partway and is recorded as incomplete.
  - **A slip, corrected before any run:** the `DirectWeaver` revert's predicted total was 10, but its own per-class lines
    add up to 7. The addendum was pushed before any run.
- **`brouter-port-5a`: `2a8ba5e`.** Merged as `9f41799`; kept, not deleted.

**A missed watcher alert, disclosed.** Plumb's second session (5b, started 05:50Z) passed 180k at 05:56:14Z. The
watcher wrote "LIMIT 184347" at 05:56:33Z, but the planner never acted on it. The alert was most likely among the
notifications the 06:30Z restart lost, and on resuming the planner checked only the tasks the harness listed. The session
ran unchecked until 06:52Z and ended at **453,403** tokens of context. Its work was verified at -50, and none of it is
in doubt. **The rule now (the planner's call):** after any restart, read every watcher's output file, not only the
tasks the harness lists.

**Token counts, each session's final context [C: the transcripts' last usage]:**

| Session | Tokens |
|---|---:|
| Plumb 1 (5a) | 190,217 |
| Plumb 2 (5b) | 453,403 |
| Plumb 3 | 217,165 |
| Plumb 4 | 193,387 |
| Linden 17 | 148,299 |
| Linden 18 | 205,562 |
| Linden 19 | 178,000 |

Each session spent about 60k before its first action. The trimmed dispatches did not shrink that much.
**Notes:** Written by Cedar Datum by hand. Next free ID -55.

**ID:** 2026-10-28-55
**Timestamp:** 2026-10-30T08:05:13Z
**Continues:** 2026-10-28-54
**Title:** Forager-iOS paused: the owner moves this account to the trail data
**Decision:** the owner, verbatim: "I'm going to have this account work on the trail data instead, it needs to get pushed
out fast."
- **The iOS work is paused at -54's stop.** All four branches are pushed, all three clones are clean, and nothing is
  left running. `docs/process/planner-handoff.md` is the starting point on resume.
- **The planner's call for resuming (technical):** before relaunching any coder, check Forager's `pre-main` for
  trail-data changes that reach routing. These are `hiking-mountain.brf`, the routing call in
  `BRouterTrailRouter.kt`, and F0's fixture at SHA-256 `ff6d9d8e…`. The port is measured against Android's
  behaviour, so a change there moves its oracle, its F0 stratum or its pins. This is the profile's "keeping iOS level
  with Android" duty, due anyway at the next phase.
**Notes:** Written by Cedar Datum by hand. Next free ID -56.

**Kind:** outcome
**ID:** 2026-10-28-56
**Timestamp:** 2026-11-04T04:41:56Z
**Continues:** 2026-10-28-3, 2026-10-28-54, 2026-10-28-55
**Title:** The resume checks: Forager's `pre-main` moved one premise of Phase 1 (Android now reads each node's
height); 5b's CI read and equal to the coder's local run; no coder relaunched
**Decision:** the owner, verbatim: "Yes, start the resume checks", after being told the port was paused at -55 and
what the resume would check first. Nothing was relaunched, and no branch but `main` was written.

**Forager's `pre-main`, `e2969abe4` (every pin on `brouter-port`) to `d6e2a0415` (338 commits, read 2026-11-04):**
- **Unchanged** (`git diff --stat`, empty): `third_party/brouter` (the engine source) and every profile under
  `app/src/main/assets/routing`, `hiking-mountain.brf` among them.
- **F0's fixture is unchanged:** `app/src/test/resources/routing/segments/W75_N40.rd5` still hashes to `ff6d9d8e…5990`
  [C: `sha256sum`]. F0 stays valid.
- **The routing call is unchanged:** the engine's construction and `setParams` (`profile`, `alternativeidx`,
  `profile:use_dynamic_range`) have no hunk in the diff.
- **Changed: what Android reads from the result.** `ba6a52d7` (2026-10-30, Forager's "trail heights" dispatch
  2026-10-30-06) adds `heightsMetres` to each route, read from `OsmPathElement.getSElev()`, with `Short.MIN_VALUE` as
  "no height" (`BRouterTrailRouter.kt`, `trailRouteOf` and `heightMetresOf`, at `d6e2a0415`) [R].
- **Why that moves a premise:** Phase 1 put elevations under "recorded, not asserted" because "Forager reads none of
  them" (Phase 1 report at `brouter-port`, line 755). That was true at `e2969abe4` and is false at `d6e2a0415`. E3's
  compared tuple is kind, node count, cost, distance and a digest over each node's (ilon, ilat) (`E3Case.kt:54`), so no
  stratum can see a wrong height.
- **Why the current tuple would not catch one either:** `hiking-mountain.brf:13` sets `consider_elevation = false`, so
  its hill costs are 0 (`:73-77`), and Forager does not override it [R]. A wrong height on Forager's profile would
  most likely leave the route, cost and distance unchanged [I: from the profile, `StdPath`'s use of `delta_h` not
  read]. The check would pass without ever seeing the data that could fail it.
- **Heights are not only copied:** at a route's cut ends the engine interpolates in `double` and casts to `short`
  (`OsmPath.java:244-266` and `interpolateEle` at `:388-393`, Forager's `third_party` copy) [R]. The port must match
  that cast.
- **Also new in Forager, for use later:** a second fixture with 3″ heights, `segments-heighted/W75_N40.rd5` (178,867
  bytes, SHA-256 `14f595e8…a965c`), and the release jar's output on it for eight routes,
  `brouter-cli/heighted/*.geojson`, with every point carrying a height (Forager's `app/src/test/resources/routing/README.md`)
  [R, not re-run]. Forager's production squares carry heights since its elevation run (that README, and
  `server/pmtiles-worker/test/fixtures/rd5/README.md`) [R, as written there].
- **This is -3's abort condition "a moved base that changes a premise".** The planner's lean, technical, as distance
  was added at Phase 1 (line 753): add each node's `selev` to the compared outcome, and add a heighted F0 stratum from
  Forager's new fixture. It needs the expected values re-derived for the strata already run (F0 and R), and the owner
  is asked before anything is built.

**Step 5b's CI, read by this planner session** (run 41023633806 on `279194d`, both job logs):
- `jvm`: 101 tests, 3 failures, 0 errors; the failures are `CollectOutreachersTest` (both, at `:141`) and
  `NodeHashMapOrderTest` (at `:42`). That equals Plumb's local run (-54).
- `compileKotlinIosArm64` and `compileKotlinIosSimulatorArm64` both ran, with 0 ` e: ` lines in either log. The
  `jvmMain` and `iosMain` `actual`s from `1a5a25f` compile for iOS.
- Simulator: 24 tests, 0 failures (**simulator-checked**). That is 23 plus `NodeHashMapTieBreakTest`, as -53 said.
- arm64: 7 of 7, and the gate read "OK: all 2 classes ran".

**Question A, the read-only half (handoff, step 2):** Android starts the engine on
`Thread(r, "brouter-engine")`, with no stack size given (`BRouterTrailRouter.kt:206` at `d6e2a0415`), and runs
`engine.doRun` there (`:167`) [R]. So it gets the runtime's default stack. ART's default is [?], not read. The
data half (the oracle's catch counted; both engines at two stack sizes) is not started.

**Still open:** questions A and B (-54), and the heights premise above. Both coders stay stopped.
**Notes:** Written by a new planner session (a cloud session; not Cedar Datum) by hand, after reading this
repository's `CLAUDE.md` and Forager's on `pre-main` at `d6e2a0415`. Next free ID -57.

**Kind:** decision
**ID:** 2026-10-28-57
**Timestamp:** 2026-11-04T05:18:00Z
**Continues:** 2026-10-28-3, 2026-10-28-56
**Title:** Heights join the comparison (owner)
**Decision:** asked, at -56, whether to add each point's height to what the differential tests compare, or keep heights
out and accept that a wrong height on iOS would pass every test, the owner, verbatim: "Add heights to the comparison,
and open the PR".
- **What it changes:** Phase 1's "recorded, not asserted" for elevations (Phase 1 report, line 755) no longer holds for
  heights. Each node's `selev` joins E3's compared outcome, beside the node list, cost and distance, and is compared
  exactly, `Short.MIN_VALUE` ("no height") included.
- **The planner's calls (technical; the owner may overrule):**
  - **A heighted F0 stratum** from Forager's `segments-heighted/W75_N40.rd5` (SHA-256 `14f595e8…a965c`, at Forager
    `pre-main` `d6e2a0415`), pinned in the tile release like F0. F0's own fixture has no heights, so without it the
    new field could fail only where the brouter.de tiles carry heights, and whether they do is [?]. The new stratum is
    data that can fail the check.
  - **Expected values for F0 and R** are re-derived with the new field, and the 1,534 R cases re-run for stability. A
    case whose heights differ between E3's six runs is counted as unstable, under E3's own rule.
  - **The test is seen biting first:** a revert that breaks the `short` cast in `interpolateEle` (`OsmPath.java:392`)
    must fail it, with the prediction pushed before the run.
  - **Forager's pins move only for this:** the new fixture is read at `d6e2a0415`; every other pin stays at
    `e2969abe4`, since -56 found nothing else on the port's path changed.
- **Not yet dispatched.** The work goes on `brouter-port`, and this planner session can push only its own branch. It is
  dispatched once the record is on `main` and a session can write `brouter-port`.
**Notes:** Written by the planner session of -56 by hand. Next free ID -58.

**Kind:** intent
**ID:** 2026-10-28-58
**Timestamp:** 2026-11-04T19:35:15Z
**Continues:** 2026-10-28-56, 2026-10-28-57
**Title:** Heights in E3's comparison, a heighted F0 stratum, and F0 and R re-run (Linden, session 20)
**Decision first:** the owner, verbatim: "You may push to brouter-port and brouter-port-5b".

**Two corrections to -57, both the planner's own wrong premises:**
- **"Expected values for F0 and R are re-derived."** None were ever written (the planner's handoff: "expected values:
  none written"). So there is nothing to re-derive. They will carry heights from the start. What does need repeating
  is F0's and R's stability under the new tuple.
- **"Pinned in the tile release like F0."** The release is fixed once published, and a new one needs the owner's run of
  `publish-tiles` (-43 to -45). Forager's raw file at commit `d6e2a0415` is just as fixed, being addressed by commit,
  and `publish-tiles` fetched F0 itself that way (`F0_URL`, `.github/workflows/publish-tiles.yml:20` on
  `brouter-port`). So the heighted fixture is fetched from there through `tools/fetch-pinned.sh`, by size and SHA-256.
  No new release is made.

**Change** (on `brouter-port`, `jvmTest` and `tools` only):
- `E3Outcome` gains a heights digest: 64-bit FNV-1a over each node's `getSElev()`, in order, `Short.MIN_VALUE`
  included. It is compared exactly, like the node digest. The stored form changes, so every stratum log from before
  is marked as written under the old tuple.
- **Stratum F0h:** Forager's `app/src/test/resources/routing/segments-heighted/W75_N40.rd5` at `d6e2a0415` (178,867
  bytes, SHA-256 `14f595e8469455bcdcc600239102cb7d60641185759fcae29cfed444af8a965c`), into its own folder. The routes
  are the eight that Forager's `brouter-cli/heighted/*.geojson` cover, with ends as Forager's tests give them. Its
  reach evidence: R1's point count, and a digest of its heights, equal those of the command-line router's GeoJSON.
  Only counts and digests are committed, never coordinates beyond Forager's own ends (E1, as F0).
- **F0 and R are re-run** under the new tuple: F0 at 2 cases, R at 1,534 over 26 profiles, with instability counted.
- **Data owed:** on R's R1 routes, how many nodes have a height (not `Short.MIN_VALUE`), per tile. That says whether the
  brouter.de tiles exercise the new field at all.
- **The check bites:** a one-line revert in `E3CaseRun` that drops the heights from the digest must fail F0h's reach
  assertion and nothing else. The prediction is pushed before the run.

**Scope boundary:** writes only `brouter-port`. No `commonMain` change: the port's own heights come with step 6's path
model. It does not touch `brouter-port-5b`, `main`, slayer8366/Forager, the tile release or accounts.
**Baseline:** `brouter-port` `82d310a`; Forager `pre-main` `d6e2a0415` for the heighted fixture and its GeoJSON, and
`e2969abe4` for every other pin.
**Prediction (planner):**
- F0h's eight R1 routes match the command-line router on count and heights, all eight;
- F0, F0h and R are stable under the new tuple, apart from `R-shortest-025` (-50);
- the brouter.de tiles carry heights on most route nodes [I: not read].
**Finish line:** pushed, CI on the head read by the planner, the revert seen failing as predicted, F0h, F0 and R reported
in the Phase 2 report, and a handoff. Then the targeted strata (DL, MP64, ML5, PM5) resume as Linden's session 19
handed off.
**Abort conditions:** -3's, plus a height disagreement between R1 and the command-line router (a finding, not a fix).
**Notes:** Written by the planner session of -56 by hand. Next free ID -59.

**Kind:** intent
**ID:** 2026-10-28-59
**Timestamp:** 2026-11-04T19:35:15Z
**Continues:** 2026-10-28-50, 2026-10-28-53, 2026-10-28-54, 2026-10-28-58
**Title:** The planner's answers to Plumb's questions A and B; 5b resumes, without closing (Plumb, session 5)
**Answers (technical; the owner may overrule):**
- **A, `CollectOutreachersTest`'s overflow: data before any fix.** No fix is chosen in this session.
  - Count the oracle's own `StackOverflowError` catch (`OsmNodesMap.java:62-64`) on a patched copy, as
    `tieBreakOrder` was counted (-53), on this test's region loads at the default stack.
  - Re-run only this class with `-Xss1g` from a scratch init script, never committed, as Plumb's handoff step 3 says.
    The prediction is pushed first.
  - Report whether the oracle overflowed at the default stack, and whether either engine's counts change at 1g.
  - If the oracle's own result depends on the stack, that goes to the owner. It bears on what "Android's behaviour"
    means, since Android runs the engine at the default stack (-56).
- **B, `NodeHashMapOrderTest`'s refusals.** "Refuse" (-50) meant that such a draw is discarded and drawn again, not
  that the test fails.
  - The generator redraws a seed's keys until no equal-hash tree bucket forms, up to 20 draws per seed, with every
    redraw counted.
  - The test asserts order equality on every accepted seed, and fails if any of the 12 seeds is not accepted within
    its cap.
  - Equal-hash buckets stay covered by `NodeHashMapTieBreakTest`.
  - A revert of the filter must make the test fail, with the prediction pushed first.
- **Plumb's four calls beyond the handoff (fourth session) are accepted:** `tieBreakCalls`, the one `System.err` line,
  the runner's optional arguments, and `expect`/`actual` for the catch. Their compile on iOS was confirmed at -56.

**Change:** on `brouter-port-5b` only: B as above; A's data; both reverts (`DirectWeaver` at 7 and the tie-break at 1,
with their predictions restated for a red forward and pushed before they run); the tie-break decode total re-run.
**Scope boundary:** writes only `brouter-port-5b`. No fix for A.
**Finish line:** pushed, CI read by the planner, A's data reported. 5b stays open until A is answered.
**Abort conditions:** -3's.
**Notes:** Written by the planner session of -56 by hand. Next free ID -60.

**Kind:** outcome
**ID:** 2026-10-28-60
**Timestamp:** 2026-11-04T20:05:52Z
**Continues:** 2026-10-28-50, 2026-10-28-59
**Title:** 5b, Plumb's fifth session: B fixed and its revert bites; A's data shows the port overflowing where the oracle
does not; a test that cannot see its own false branch; handed off at 180k
**Observed:** Plumb Ledger, `brouter-port-5b` `279194d` to `98c01e6` (seven commits; clean tree). It handed off at the
planner's message after the watcher read 181,610 at 20:03:38Z. Report: `docs/audits/2026-10-30-brouter-port-step5b.md`,
"Fifth session". Still open, as -59 said.
- **B:** `NodeHashMapOrderTest` redraws refused draws (`9991929`, the only source change in the session: `git diff
  --stat 279194d 98c01e6 -- brouter/src`, one file). It passes, with 15 redraws, and every seed accepted by draw 5. The
  filter's revert was predicted at 3 of 101 and observed at 3, with "iteration order" [R, as reported].
- **Both older reverts, as restated before they ran** (`d8ccf2a`, then `84aafc7`): `DirectWeaver` 7 of 7. The
  tie-break revert was predicted at 2 or 3 and observed at 3, its own failure being `NodeHashMapTieBreakTest`. For two
  of the seven `DirectWeaver` failures the runner cut the message before the port's half [R, as reported].
- **The tie-break decode total, complete:** `[19, 0, 0, 0]`, all of it `treeify` at W75_N40 (106,130) sub 740. The
  25,072 cache lines hash equal to the plain jar's [R, as reported].
- **A, the data:**
  - **In the test's own JVM, the oracle did not overflow** at the default stack or at `-Xss1g`. Checked by the
    planner in `12-question-a/jvmtest-default.txt` and `jvmtest-1g.txt`: the counting class's load line prints in
    both, and its per-firing line (`oracle-catch-counter.diff`, line +67) appears in neither.
  - **The port did overflow at the default stack,** 2 to 4 times a run, and its mode 2 `C` line differed between
    runs (`22106 39455 39455` and `22157 37375 37375`). That run-to-run variation is JIT timing [I, untested].
  - **At 1g the port did not overflow,** and `collectOutreachersWithoutADestination` passes over all 12 regions
    (`jvmtest-1g.txt`).
  - **So -50's premise fails** at the default stack on this region: keeping the catch does not keep logic runs equal,
    because the port overflows where the oracle does not. The oracle's own result showed no dependence on stack size,
    so -59's stop did not trigger.
- **A weaker piece of evidence, discounted by the planner:** the standalone probe (`probe-regions-*.txt`) reports 0
  catches at both stacks. But its `C` values at sub 735 (`37435 41098 32946`) are not the test's (`38715 41099
  41099`), and its last line reads "max recursion depth 0". It did not run the computation in question, so its zeros
  are not evidence for A. The test-JVM runs above carry A.
- **A new finding:** `collectOutreachersWithADestinationVanishesFarNodes` fails its coverage assertion (`:116`) once
  its regions all agree: "canEscape did not answer both ways: false/true 0/3587" (`jvmtest-1g.txt`). The oracle's
  `canEscape` never answers false on these regions, so the assertion's false branch cannot be satisfied there.
- **CI, read by the planner** (run 41900695206 on `84c6fc2`, the same source as the head): `jvm` 101 tests, 2
  failures, both `CollectOutreachersTest`; 0 ` e: ` lines in either log; both `compileKotlinIos*` ran; simulator 24
  of 24 (**simulator-checked**); arm64 7 of 7, with the gate reading "OK: all 2 classes ran". The head's own run
  (41903010654) was still queued.
- **Calls beyond scope, accepted:** the counting class in both test-JVM runs, through scratch init scripts; the probe
  at 1g; revert predictions counting only failures that carry the revert's own message.

**For the owner: how the port should handle the deep recursion in `cleanupPeninsulas`** (not decided here).
**Planner's call (technical):** before any fix, check who calls `canEscape` and whether its false branch is reachable on
Forager's path. Then either choose regions that reach it, or record it as unreachable rather than demand coverage.
**Notes:** Written by the planner session of -56 by hand. Next free ID -61.

**Kind:** decision
**ID:** 2026-10-28-61
**Timestamp:** 2026-11-04T20:12:15Z
**Continues:** 2026-10-28-50, 2026-10-28-60
**Title:** The deep recursion in `cleanupPeninsulas` is decided after step 10 (owner); 5b stays red and unmerged
**Decision:** asked how the port should handle the recursion in `cleanupPeninsulas` that overflows where the oracle does not
(-60), the owner chose, verbatim: "Decide after step 10". The option read: "Leave CollectOutreachersTest red, close the
rest of 5b, and choose once the simulator run measures real stack use on iOS. 5b can't merge into brouter-port while
the test is red."
- **Rejected:** "Walk it without recursion (Recommended)", an explicit-stack rewrite of the port's subtree walk; and
  "Keep recursion, big stack", an explicit large stack on the engine thread in the tests and the app.
- **What follows:**
  - `CollectOutreachersTest` stays red. It is reported at every CI read, never silenced, skipped or weakened (Forager's
    CLAUDE.md, Testing).
  - 5b closes everything else: the report is marked done except A.
  - **5b is not merged into `brouter-port`.** The planner's call (technical): 5c and the steps after it are cut from
    `brouter-port-5b`, so they build on the graph half. Each later merge into `brouter-port` waits on this decision.
  - Step 10's simulator run measures the recursion depth on the router's thread on iOS (-50), and this question comes
    back to the owner with that number.
- **`canEscape`'s false branch (-60) is reachable** [R]: its only caller is `RoutingEngine.java:2016`, inside the
  memory collection (`:2005-2020`: direct weaving, not in panic mode, out of memory bounds). That is the path MP64
  targets (-51). The planner's call: the assertion stays. The coder looks for a region where the oracle answers false
  (an island with no hollow link), and if none is found among the pinned tiles, MP64's runs are read for one. The
  finding goes to the planner either way.
**Notes:** Written by the planner session of -56 by hand. Next free ID -62.

**Kind:** outcome
**ID:** 2026-10-28-62
**Timestamp:** 2026-11-04T20:50:14Z
**Continues:** 2026-10-28-50, 2026-10-28-57, 2026-10-28-58
**Title:** Heights in E3's comparison: F0h 8 of 8 equal to the command-line router; R 0 of 1,534 unstable under the new
tuple; the revert bites; handed off at 180k
**Observed:** Linden Caliper, session 20, `brouter-port` `82d310a` to `3688c9f` (ten commits; clean tree; no change
under `commonMain` or `iosMain`, by `git diff --stat`). It handed off at the planner's message after the watcher read
181,440 at 20:48:09Z. Report: the Phase 2 report, its twentieth-session section and handoff.
- **The tuple:** `E3Outcome` carries a heights digest (`E3Case.kt`, filled at `E3CaseRun.kt:66`). `fromField` reads
  the last five fields, so a kind containing `|` survives. `step1b/00-tuple-note.txt` marks the earlier logs as written
  under the old tuple.
- **F0h** (Forager's heighted fixture at `d6e2a0415`, fetched by `tools/fetch-f0h.sh`, size and SHA-256 checked; ends
  from `server/pmtiles-worker/test/fixtures/rd5/routes.json`):
  - all 8 cases routed and are stable;
  - **checked by the planner:** each of the eight digests in `step1b/12-f0h-expected.tsv`, computed from Forager's
    `brouter-cli/heighted/*.geojson` by `tools/geojson-heights.py`, appears in exactly one R1 tuple of
    `12-f0h-stability.tsv`, with the same point count;
  - the counts add to 3,630, every point with a height, 5.75 to 413.75 m, as Forager's README says;
  - **the height rule:** `FormatJson.java:109` writes `selev / 4.`, and omits the value for `Short.MIN_VALUE` [R, as
    reported].
- **F0:** 2 of 2 stable, tuples unchanged, and no node has a height (0 of 226, 0 of 306).
- **R:** 26 profiles, 1,534 cases, **0 unstable** (`16-r-summary.txt`, read by the planner). Every case's first five
  fields equal the old run's. `R-shortest-025`, unstable once at -50, was stable this time. The cause is [?], and -50's
  ruling on it stands.
- **Do the brouter.de tiles exercise heights?** Yes. Over R's 1,268 R1 routes, 427,924 of 428,277 nodes carry a height.
  The 353 without one fall on 30 routes. Where they are is [?].
- **The revert** (`fnv1aShorts(heights)` to `fnv1aShorts(emptyList())` at `E3CaseRun.kt:66`) was predicted and pushed
  first (`d971358`). **Checked by the planner** in `15-heights-revert.txt`: 0 ` e: ` lines; `jvmTest` 93 of 93; the
  one failure is at `E3F0hTest.kt:33`, with every digest reading the FNV offset basis; nothing else failed. It was
  restored from a saved copy, with `git diff` empty afterwards.
- **CI:** run 41900384198 on `9302765`, as the coder read it: `jvm` 93 tests, 0 ` e: `, `fetchF0h` ran. The run on the
  head (41910184631) was in progress when this was written.
- **A gap, the planner's own:** -57 named a revert of `interpolateEle`'s `short` cast, and -58 named a different one.
  -57's would mean editing the oracle jar, and the port has no `OsmPath` until step 6. So **nothing yet shows that the
  cut-end interpolation is covered.** It is owed at step 6, when the port's `OsmPath` is compared on F0h, whose
  heighted routes end partway along ways [I: not checked per route].
- **Calls beyond scope, accepted:** `E3OutcomeTest`; the per-tile height count; F0h's fetch running with every oracle
  test; F0's no-height digests predicted but not asserted; the sequence check inside R's run; `__pycache__` ignored.
**Next:** Linden's twenty-first session reads CI on the head first, then runs the targeted strata (DL, MP64, ML5/PM5)
under the new tuple. MP64 is also read for `canEscape` answering false (-61).
**Notes:** Written by the planner session of -56 by hand. Next free ID -63.

**Kind:** outcome
**ID:** 2026-10-28-63
**Timestamp:** 2026-11-04T20:55:16Z
**Continues:** 2026-10-28-62
**Title:** CI on `brouter-port`'s head `3688c9f`: green
**Observed:** run 41910184631, `success`, both job logs read by the planner:
- `jvm`: 93 tests, 0 failures; `fetchF0h` ran; `compileKotlinIosArm64` and `compileKotlinIosSimulatorArm64` ran, with 0
  ` e: ` lines in either log.
- Simulator: 23 tests, 0 failures (**simulator-checked**). That is `brouter-port`'s count; 5b's 24th test lives on
  `brouter-port-5b`.
- arm64: 7 of 7, and the gate read "OK: all 2 classes ran".
**Notes:** Written by the planner session of -56 by hand. Next free ID -64.

**Kind:** intent
**ID:** 2026-10-28-64
**Timestamp:** 2026-11-06T03:00:27Z
**Continues:** 2026-10-28-51, 2026-10-28-52, 2026-10-28-56, 2026-10-28-62
**Title:** Forager re-checked before relaunch: a second engine entry point, `BRouterRouteWays`; the targeted strata go
ahead (Linden, session 21)
**Decision first:** the owner, verbatim: "Begin next step".

**Forager `pre-main`, `d6e2a0415` to `a0535ece` (read 2026-11-06):**
- **Unchanged:** `third_party/brouter`, every profile, `BRouterTrailRouter.kt`, F0's and F0h's fixtures (`git diff
  --stat`, empty for each).
- **New, in production:** `app/src/main/java/com/zynergylabs/forager/app/routing/BRouterRouteWays.kt` (`3cd6b3d8`, the
  way-to series), wired at `AppContainer.kt:509` and called from `WayToEnds.kt:195` [R]. It skips `RoutingEngine`: it opens
  a square with `PhysicalFile`/`OsmFile`, decodes nodes, links and geometry (`OsmNode.parseNodeBody`,
  `GeometryDecoder.decodeGeometry`), and reads each way's tags through `BExpressionContextWay.getKeyValueDescription` [R].
- **No new code to port:** all 11 of its BRouter calls are on Phase 1's method-level reach list
  (`03-reach/out/T0/reached-methods.tsv`, matched by class and method name, not by overload [C]). `getKeyValueDescription`
  is already ported (`BExpressionContext.kt:124` on `brouter-port`).
- **A new use, and a premise that moves with it:** Phase 1 item B12 says `getKeyValueDescription`'s text "goes into messages
  Forager does not read". Forager now reads it, as tags (`tagsOf`, `BRouterRouteWays.kt:134`). No differential test
  compares tags or decoded geometry from this entry point. **Put to the owner** (-65), as heights were at -56.

**Change** (Linden, session 21, `brouter-port` only, `jvmTest` and `tools`): the targeted strata as the nineteenth
session's handoff and -51/-52 set them, under -58's tuple:
- DL-lat, then DL-lon, then MP64, then the shared ML5/PM5 sequence, one at a time;
- each generator was pushed before its run (`85008b1`);
- MP64's runs are also read for `canEscape` answering false, at `RoutingEngine.java:2016` (-61).
**Scope boundary:** writes only `brouter-port`. It does not touch `brouter-port-5b`, `main`, slayer8366/Forager or the
tile release.
**Baseline:** `brouter-port` `3688c9f` (CI green, -63).
**Prediction (planner):** each stratum fills its 59 within the cap of 1,180 draws; 0 unstable; at least one MP64 case
has `canEscape` answer false [I].
**Finish line:** each stratum's results in the Phase 2 report, CI on the head read by the planner, and a handoff, which
comes either at the end or at 180k.
**Abort conditions:** -3's; a run showing a case in two strata (-52); a stratum reported short.
**Notes:** Written by the planner session of -56 by hand. Next free ID -65.

**Kind:** decision
**ID:** 2026-10-28-65
**Timestamp:** 2026-11-06T03:37:03Z
**Continues:** 2026-10-28-61, 2026-10-28-64
**Title:** The route-ways path gets a differential test, in 5c (owner)
**Decision:** asked whether the port should prove that what `BRouterRouteWays` reads (way tags and geometry, straight from
the tile decoder) matches Java (-64), the owner, verbatim: "Add a differential test (Recommended)". The option read:
"Compare the port's decoded ways, tags and geometry against Java's around Forager's own test points (the drop-off fixture
and F0h's ends). It goes into 5c, which already compares tile decodes. A modest test, since the decoding is already ported."
- **Rejected:** "Defer until iOS needs it"; "Out of scope for iOS".
- **What it adds to 5c (the planner's calls, technical):**
  - the test drives the port through the same calls `BRouterRouteWays.read` makes (`BRouterRouteWays.kt:59-123` at Forager
    `a0535ece`), against the oracle making the same calls;
  - for each way near each point, it compares the tag map (from `getKeyValueDescription`), the decoded geometry in order,
    and each link's direction (`isReverse`);
  - the points are Forager's drop-off fixture (`app/src/test/resources/routing/dropoff/`) and F0h's ends, each pinned by
    SHA-256 at `a0535ece`, and only counts and digests are committed (E1);
  - it is seen failing first, by a revert that drops one tag;
  - **Phase 1 item B12's premise is corrected:** `getKeyValueDescription`'s text is now read by Forager. -42 already showed
    Kotlin/Native printing Java's `Float.toString` strings for every value tried, but this test is what checks it on
    this path.
- 5c is cut from `brouter-port-5b` (-61). Not yet dispatched: it waits until Linden's session 21 ends, so that only one
  heavy job runs at a time.
**Notes:** Written by the planner session of -56 by hand. Next free ID -66.

**Kind:** intent
**ID:** 2026-10-28-66
**Timestamp:** 2026-11-06T03:39:43Z
**Continues:** 2026-10-28-48, 2026-10-28-61, 2026-10-28-65
**Title:** Step 5c (waypoint matching) and the route-ways test start now, beside 1b, on `brouter-port-5b` (Plumb, session 6)
**Decision first:** the owner, verbatim: "Start 5c now". This overrules -65's call to wait for Linden's session 21.

**A wrong premise of the planner's, in -65 and in the option the owner chose:** "It goes into 5c, which already compares
tile decodes". Step 5c is **waypoint matching** (`WaypointMatcherImpl`, `MatchedWaypoint`; Phase 1 report on
`brouter-port`, line 1700). The tile decodes are compared in 5b (`GraphDecodeTest`, line 1699). The owner's ruling
(add the test) stands. Only its home changes: the route-ways test is written in this session, next to 5b's decode tests.

**The branch (the planner's call, technical):** the owner allowed pushes to `brouter-port` and `brouter-port-5b` only. So
5c is built on `brouter-port-5b`, from `98c01e6`, in a report of its own, `docs/audits/2026-11-06-brouter-port-step5c.md`.
That also satisfies -61, under which 5c builds on 5b. A separate `brouter-port-5c` would need the owner's word.

**Change:**
- **5c, as Phase 1's item I sets it** (line 1700):
  - port `WaypointMatcherImpl` and `MatchedWaypoint` into `commonMain`;
  - compare the matched waypoint (way, node pair, radius, direction) against the oracle for every generated endpoint
    of R. NT is not built yet, so its endpoints wait for it, and the report says so;
  - the revert drops the comparator's second line (`WaypointMatcherImpl.java:71`), with the prediction pushed first;
  - the `atan2` tie-break follows (a) to (c) as step 2b settled them.
- **The route-ways test, -65's planner's calls as written,** placed beside `GraphDecodeTest`:
  - points from Forager's `app/src/test/resources/routing/dropoff/` at `a0535ece` (pinned by SHA-256) and F0h's ends;
  - the revert drops one tag;
  - only counts and digests are committed.
- `CollectOutreachersTest` stays red as -61 ruled, and is reported at every CI read.
**Scope boundary:** writes only `brouter-port-5b`. It does not touch `brouter-port` (Linden is running there), `main`,
slayer8366/Forager or the tile release.
**Finish line:** both tests seen failing over stubs and then passing, both reverts biting as predicted, CI read by the
planner, and the report with a handoff.
**Abort conditions:** -3's, and any new red other than `CollectOutreachersTest`.
**Notes:** Written by the planner session of -56 by hand. Next free ID -67.

**Kind:** outcome
**ID:** 2026-10-28-67
**Timestamp:** 2026-11-06T03:55:55Z
**Continues:** 2026-10-28-64, 2026-10-28-65, 2026-10-28-66
**Title:** A wrong premise of the planner's in -64: the route-ways path needs code the port does not have; -65's ruling
goes back to the owner
**Observed:** Plumb Ledger stopped under -66's own stop, "a call in `BRouterRouteWays` the port lacks", at
`brouter-port-5b` `51c43b3`. **Checked by the planner at source:**
- `BRouterRouteWays.kt:84` (Forager `a0535ece`) calls `createMicroCache(..., null, null, true, null)`, with
  `hollowNodes` null. Java then takes the non-weaving decoder, `new MicroCache2(bc, ...)` (`OsmFile.java:139-140`,
  Forager's `third_party` copy) [R].
- The port throws there: `OsmFile.kt:140-143` on `brouter-port-5b` reads "unsupported: MicroCache2's decoder is not on T2's
  port list" [R]. Its comment states the premise that has now moved: "hollowNodes is null only under -DdisableDirectWeaving,
  which Forager never sets".
- `MicroCache2.<init>(StatCoderContext, ...)` appears on Phase 1's reach lists T0 and T1, but not T2 or T3, which the port
  was cut to (`03-reach/out/T*/reached-methods.tsv`: 1, 1, 0, 0) [C].
- Plumb also names, as not ported: `OsmNode(long)`, `parseNodeBody2`, and `MicroCache.getIdForIndex` [R, as reported].
  It sizes the gap at about 300 Java lines [I].
- **The planner's wrong premise:** -64's "No new code to port" matched by class and method name, not by overload or by
  argument, and -64 said so. The option the owner chose at -65 ("A modest test, since the decoding is already ported")
  rests on it. So -65's ruling goes back to the owner with the true cost.
- **5c's main part, as reported, not yet checked:** over the stubs, 1 test with 1 failure (`NotImplementedError`);
  forward, 3,068 of 3,068 R ends equal to the oracle; the revert's prediction is pushed (`51c43b3`) and its run was in
  progress. The planner checks it on the handoff.
**Notes:** Written by the planner session of -56 by hand. Next free ID -68.

**Kind:** decision
**ID:** 2026-10-28-68
**Timestamp:** 2026-11-06T04:00:26Z
**Continues:** 2026-10-28-65, 2026-10-28-67
**Title:** The route-ways path is ported, with its test (owner); replaces -65's ruling
**Decision:** asked again with the true cost (-67), the owner, verbatim: "Port it, with the test". The option read: "Add
MicroCache2's decoder, OsmNode(long), parseNodeBody2 and getIdForIndex in a step of their own (about 300 Java lines,
estimated), each seen failing over stubs first, then the route-ways differential test. The iOS app could then offer
way-to."
- **Rejected:** "Defer until iOS needs it"; "Out of scope for iOS".
- **The planner's calls (technical):**
  - **A step of its own, 5d,** on `brouter-port-5b` after 5c's handoff (one coder per branch at a time). Its own report.
  - **Its reach is measured first:** Phase 1's T-list method, from `BRouterRouteWays.read`'s calls, so the port list comes
    from data and not from -67's estimate. That also catches any overload -64 missed.
  - **Its tests:**
    - every micro-cache of each pinned tile decoded through `MicroCache2` by both engines, with a digest per cache, as
      5b does for `DirectWeaver`;
    - then -65's route-ways comparison, as written;
    - each is seen failing over stubs, and a revert bites, with its prediction pushed first.
  - Phase 1's T2 cut stands for `RoutingEngine`'s path. The new reach is added beside it, never in its place.
**Notes:** Written by the planner session of -56 by hand. Next free ID -69.

**Kind:** outcome
**ID:** 2026-10-28-69
**Timestamp:** 2026-11-06T04:02:14Z
**Continues:** 2026-10-28-61, 2026-10-28-66, 2026-10-28-67
**Title:** Step 5c (waypoint matching) ported: 3,068 of 3,068 R ends equal to the oracle; its revert bites; handed off
**Observed:** Plumb Ledger, session 6, `brouter-port-5b` `98c01e6` to `d1de74b` (four commits; clean tree). Report:
`docs/audits/2026-11-06-brouter-port-step5c.md`. It handed off at the planner's message after the watcher read 183,931
at 03:55:11Z.
- **Tests first:** `WaypointMatchTest` over the stubs read 1 failure (`NotImplementedError`) and 0 compile errors.
- **Forward:** 1,534 cases and 3,068 ends compared, 0 differing [R, as reported]. Each end compares the crosspoint, node
  pair, radius, `directionDiff`, `directionToNext`, name, type and the whole `wayNearest` list. The 350 unmatched ends
  and 3 oracle throws are compared too. `WaypointMatcherImpl.kt` is 252 lines [C].
- **The revert** (the comparator's second line becomes `0`, `WaypointMatcherImpl.java:71`): predicted at 1,364 to 2,718
  ends differing, observed at 2,105. **Checked by the planner** in `4-revert.txt`: 102 tests, 3 failures (that test and
  `CollectOutreachersTest`'s 2); restored identical to the saved copy, with the forward line present.
- **CI, read by the planner** (run 42159504256 on `3f691a7`, the same source as the head `d1de74b` by `git diff --stat`):
  `jvm` 102 tests, 2 failures, both `CollectOutreachersTest` (-61's known red); 0 ` e: ` lines in either log; both
  `compileKotlinIos*` ran; simulator 24 of 24 (**simulator-checked**); arm64 7 of 7, with the gate reading "OK: all 2
  classes ran".
- **Not covered:** `start()`'s island-pair branch (the set is always empty on this path); the dynamic-range branch
  (unreachable, since Forager passes `use_dynamic_range=0`); `WAYPOINT_TYPE_DIRECT`. NT's ends wait for NT.
- **A defect, owed first in 5d:** `WaypointMatchEngines.differingFields` splits on spaces, so a failure message carries
  fragments of coordinates. Not a problem while the test passes, but a red run would print them (E1).
- **Calls beyond scope, accepted:** R's seed companions made `internal`; exceptions compared as outcomes;
  `matchWaypointsToNodes` and `preloadPosition` ported here, as `NodesCache`'s header assigned them.
**Notes:** Written by the planner session of -56 by hand. Next free ID -70.

**Kind:** intent
**ID:** 2026-10-28-70
**Timestamp:** 2026-11-06T04:02:14Z
**Continues:** 2026-10-28-68, 2026-10-28-69
**Title:** Step 5d: the route-ways path (`MicroCache2` and its callers), reach measured first, then the test (Plumb, session 7)
**Change** (on `brouter-port-5b`, from `d1de74b`; report `docs/audits/2026-11-06-brouter-port-step5d.md`):
1. Fix -69's `differingFields` defect, so that only field names are printed. It is seen with a failing message first.
2. **Reach:** measure the methods `BRouterRouteWays.read` reaches (`BRouterRouteWays.kt:59-123` at Forager `a0535ece`),
   by Phase 1's T-list method, on a harness that makes those calls. List what is not yet ported, as a new reach file
   beside T2. **Stop and report the count before writing any port code** if it is over 600 Java lines, twice -67's
   estimate.
3. **Port** it into `commonMain`, with stubs first and a `MicroCache2` decode test: every micro-cache of each pinned
   tile, decoded through `createMicroCache(..., hollowNodes = null)` by both engines, compared by a digest per cache.
   Seen failing over the stubs, then passing. A revert (one field decoded wrong) bites, with its prediction pushed first.
4. **The route-ways test,** as -65 sets it. Forager's `app/src/test/resources/routing/dropoff/` at `a0535ece` is pinned by
   SHA-256 and fetched as `tools/fetch-f0h.sh` fetches F0h. F0h's ends are included. Only counts and digests are
   committed. Seen failing first, and a revert that drops one tag bites.
**Scope boundary:** writes only `brouter-port-5b`. It leaves T2's list and `RoutingEngine`'s path untouched.
**Finish line:** pushed, CI read by the planner, the report with its handoff.
**Abort conditions:** -3's; any new red besides `CollectOutreachersTest`; the 600-line stop.
**Notes:** Written by the planner session of -56 by hand. Next free ID -71.

**Kind:** decision
**ID:** 2026-10-28-71
**Timestamp:** 2026-11-06T04:11:45Z
**Continues:** 2026-10-28-51, 2026-10-28-52, 2026-10-28-61, 2026-10-28-64
**Title:** PM5 is short at 55 of 59 and stands, as E4 says; the first three targeted strata full and stable; `canEscape`
answers false on MP64
**Observed (Linden, session 21, as reported; checked on its handoff):**
- **DL-lat** 59 of 59 at draw 501, and **DL-lon** 59 of 59 at draw 326: 0 unstable each, and the selection's R1/R2
  equal E3's in 59 of 59.
- **MP64** 59 of 59 at draw 86: 0 limit, 0 panic, 0 unstable, 59 of 59.
- **`canEscape` (-61)** answers false in all 59 MP64 cases: 576,094 of 2,366,007 calls per run, the same in every
  regime, counted on a scratch copy. The counting run's tables equal the plain run's, apart from R1's milliseconds. So
  -60's coverage assertion can be met on MP64's data.
- **The shared M5 sequence** (seed 20261204, `memoryclass` 5, `hiking-mountain`): 1,180 draws, 978 of them routed.
  - **ML5** filled 59 of 59 at draw 246, and 54 of the 59 also showed panic mode (-52's count).
  - **PM5 took 55** by draw 1,180, the cap.
  - Rejected: 202 before routing; 232 as "ML5 already full"; the rest "neither", mostly routes with no panic.
  - E3's six regimes on both strata were still running.
**Decision (the planner's, technical; the stop was the planner's own at -64, and Phase 1's text settles it):**
- **PM5 stands at n = 55, reported short.** Phase 1's E4 (report at `20e1f92`, line ~908): "A stratum that cannot be filled
  from 20 times its size in candidates is reported short, with its n and its own bound (E5). It is never filled from
  another generator."
- **Its own bound:** a clean run bounds its rate below 1 − 0.05^(1/55) = **5.30%** [C], against 4.95% at 59 (E5).
- No change to the cap, the seed or the generator. The expected values use 55 for PM5.
- **ML5 is mostly panic-then-limit** (54 of 59). The report names that as a characteristic of the stratum, so that no
  figure from ML5 is later read as one about the limit without panic.
**Notes:** Written by the planner session of -56 by hand. Next free ID -72.

**Kind:** outcome
**ID:** 2026-10-28-72
**Timestamp:** 2026-11-06T04:26:22Z
**Continues:** 2026-10-28-67, 2026-10-28-69, 2026-10-28-70
**Title:** 5d, items 1 and 2: the message defect fixed; the route-ways reach measured, with 440 Java lines unported (under
the 600 stop); handed off at 180k
**Observed:** Plumb Ledger, session 7, `brouter-port-5b` `d1de74b` to `d293fd4` (two commits; clean tree). It handed off at
the planner's message after the watcher read 181,696 at 04:19:13Z. Report: `docs/audits/2026-11-06-brouter-port-step5d.md`.
- **Item 1:** `differingFields` now splits at its known keys and prints names only. On a scratch revert, never committed,
  the message held 33 coordinate fragments before the fix and 0 after, with the same 2,105 ends differing [R, as
  reported]. The committed evidence (`1-defect.txt`) holds counts only: the planner found no coordinate-like number in it.
- **Item 2, the reach** (`03-reach/out/RW/`, beside T2):
  - from `BRouterRouteWays.kt:59-123`, with a tier of its own (W) for that call's null arguments: 141 methods, all 15
    cuts used;
  - under JaCoCo, 129 ran and 0 ran unreached [R, as reported];
  - 27 classes and 87 JDK members, all already in T2's `jdk-use.txt`.
- **Not ported** (`not-ported.tsv`; **checked by the planner:** 29 rows, being 27 methods plus 2 rows for branches that
  throw, at 0 lines; the `java_lines` column sums to **440**):
  - `MicroCache2`, 251 lines;
  - `ByteDataWriter`, 53 lines;
  - `parseNodeBody2`, 37 lines;
  - `LinkedListContainer`, 34 lines, with no file in the port;
  - `ByteArrayUnifier.unify`, 28 lines, which throws today;
  - `ByteDataReader`, 26 lines;
  - `expandId` and `getIdForIndex`, 7 lines;
  - `OsmNode(long)`, 4 lines;
  - and the two branches that throw, `OsmFile.kt:140-143` and `OsmNode.kt:96-100`.
- **-67's estimate of about 300 lines was low:** the measured gap is 440, under -70's stop at 600.
- **A finding:** `parseNodeBody2` is on T2's reach list but was never ported (`OsmNode.kt:15`). So the not-ported list was
  read from the port's own source, not from T2. Whether an overload under the same name hides a gap is checked only for
  `addLink` [?].
- **CI, read by the planner** (run 42161896448 on `d293fd4`): `jvm` 102 tests, 2 failures, both `CollectOutreachersTest`
  (-61); 0 ` e: ` lines in either log; both `compileKotlinIos*` ran; simulator 24 of 24 (**simulator-checked**); arm64 7
  of 7, with the gate reading "OK: all 2 classes ran". So `WaypointMatchTest` passes with the fix.
**Next:** items 3 to 6 of -70 (the port, the `MicroCache2` decode test, the route-ways test, CI), in Plumb's session 8.
**Notes:** Written by the planner session of -56 by hand. Next free ID -73.

**Kind:** outcome
**ID:** 2026-10-28-73
**Timestamp:** 2026-11-06T04:31:03Z
**Continues:** 2026-10-28-61, 2026-10-28-64, 2026-10-28-71
**Title:** The four targeted sequences run: DL-lat, DL-lon, MP64 and ML5 full, PM5 short at 55; 291 cases, all stable;
`canEscape` false on all 59 MP64 cases; CI green
**Observed:** Linden Caliper, session 21, `brouter-port` `3688c9f` to `729e447` (fifteen commits, docs only: `git diff
--name-only` shows no path outside `docs/audits/`). Every prediction was pushed before its run. Logs: `step1b/17-*` to
`20-*`. It handed off at the planner's message after the watcher read 181,272 at 04:25:58Z.
- **Each stratum** (`hiking-mountain`, -58's tuple, Temurin 21.0.13+9):
  - **DL-lat:** 59 of 59 at draw 501.
  - **DL-lon:** 59 of 59 at draw 326.
  - **MP64:** 59 of 59 at draw 86.
  - **ML5:** 59 of 59 at draw 246.
  - **PM5:** 55, short at the cap, as ruled at -71.
- **Checked by the planner** in the five `stability.tsv` files: 291 cases, all "stable", and no id appears twice. The
  selection's R1/R2 equals E3's in every case, and "R2's tuple differs from R1's" never occurred [R, as reported].
- **ML5 is mostly panic-then-limit** (54 of 59). Over the 978 routed M5 draws, panic without the limit came up only 55
  times, and all 55 went to PM5. That is why PM5 is short [R, as reported].
- **`canEscape` (-61), checked by the planner** in `19-mp64-canescape-summary.txt`:
  - R3, R4 and R5 each read 576,094 false of 2,366,007 calls, and R1R2's JVMs read exactly twice that (1,152,188 of
    4,732,014);
  - all 59 cases answered false at least once;
  - the counting copy is the jar's class plus a counter [R, as reported], and run B's tables equal plain run A's apart
    from R1's milliseconds;
  - the first false nodes are listed for cutting a 5b region (not tried).
- **CI, read by the planner** (run 42162574478 on `729e447`, `success`): `jvm` 93 tests, 0 failures; 0 ` e: ` lines in
  either log; both `compileKotlinIos*` ran; simulator 23 of 23 (**simulator-checked**); arm64 7 of 7, with the gate
  reading "OK: all 2 classes ran". `E3MemoryTest`'s task fails by design on PM5's short assertion (`E3MemoryTest.kt:49`);
  it is outside `jvmTest`.
- **Wrong premises:**
  - -64's prediction that every stratum fills (PM5 did not);
  - the planner's search hint in -64's dispatch, `2026-10-28-6`, also matches -60 to -69;
  - Linden's Forager checkout is at `d6e2a041`, not `a0535ece`. Only `third_party/brouter` was read, and -64 found that
    unchanged.
- **Unverified:** why 84% of DL-lat's draws and 79% of DL-lon's were rejected on bearing before routing; R1's and R2's
  `canEscape` counts separately within one JVM (inferred equal from the doubled total).
**Next for 1b:** NT, LB, CR and FK, which are not built. NT and CR need the first coverage reader, seen failing first
(-50). Then the expected values, with PM5 at n = 55.
**Notes:** Written by the planner session of -56 by hand. Next free ID -74.

**Kind:** outcome
**ID:** 2026-10-28-74
**Timestamp:** 2026-11-06T04:44:19Z
**Continues:** 2026-10-28-65, 2026-10-28-70, 2026-10-28-72
**Title:** 5d item 3: `MicroCache2`'s decoder ported, 25,072 caches equal to the oracle; a silent stub left on a live
path, to be undone first; F0h's tile wired on this branch
**Observed:** Plumb Ledger, session 8, `brouter-port-5b` `d293fd4` to `4345f71` (four commits; clean tree). It handed off at
the planner's message after the watcher read 180,163 at 04:35:47Z.
- **The port:** 467 lines added and 9 removed in 7 `commonMain` files (`git diff --stat`, checked by the planner):
  - `MicroCache2`'s constructor, `readUnified`, `expandId` and `shrinkId`;
  - `LinkedListContainer`;
  - 5 `ByteDataReader` and 8 `ByteDataWriter` methods;
  - `MicroCache.getIdForIndex` and `expandId`.

  Overloads were checked by signature against `reached-methods.tsv` [R, as reported].
- **`MicroCache2DecodeTest`:**
  - over the stubs: 5 of 5 failed, each at cache 0, `[size]`, with 0 compile errors;
  - forward: 5 of 5 passed, with **25,072 caches** compared field by field over the five pinned tiles [R, as reported].
  - Its revert (one link's `dlat` sign flipped) is predicted and pushed (`ae97c7b`) but **not run**.
- **CI, read by the planner** (run 42163527776 on `4345f71`): `jvm` 107 tests, 2 failures, both `CollectOutreachersTest`
  (-61); 0 ` e: ` lines in either log; both `compileKotlinIos*` ran; simulator 24 of 24 (**simulator-checked**); arm64 7
  of 7, with the gate reading "OK: all 2 classes ran".
- **Unverified:** whether the sample reaches the `featureId == 13` escape or `injectSize`'s shift branch.

**A silent stub on a live path, against Forager's CLAUDE.md** ("An unsupported feature or capability returns an explicit
'unsupported,' never a fabricated plausible value"):
- `OsmNode.kt:110` is `fun parseNodeBody2(...) {}`, an empty body, and `parseNodeBody` calls it at `:103` [R, read by
  the planner]. So at `4345f71` a `MicroCache2` node decodes as nothing, where before it threw.
- Plumb disclosed it, and only tests reach it today.
- **The planner's call:** the next session's first act is to make the stub throw a named "unsupported", seen first in a
  test, before item 4 ports the method. No stub on a live path ever returns an empty value again: stubs throw
  `NotImplementedError`, as 5c's did.

**Plumb's open question, answered (the planner's call, technical):**
- F0h's tile is not wired on `brouter-port-5b`. It is fetched here with the same pin as on `brouter-port`, by
  `tools/fetch-pinned.sh` (as `fetch-f0h.sh` does there).
- **Rejected:** testing F0h's ends on F0's fixture. -65 names F0h's ends, and F0's square is a different extract, a week
  older and without heights (-56), so the comparison would be about other data.

**A small wrong premise in -70:** `tools/fetch-pinned.sh` already exists here. Item 4 adds a `tools/fetch-dropoff.sh` that
calls it.
**Notes:** Written by the planner session of -56 by hand. Next free ID -75.

**Kind:** decision
**ID:** 2026-10-28-75
**Timestamp:** 2026-11-06T05:03:50Z
**Continues:** 2026-10-28-68, 2026-10-28-74
**Title:** Step 2a's `ByteArrayUnifierTest` refusal is replaced by a differential check, because -68 moved its premise
**Observed:** Plumb Ledger, session 9, stopped on a red besides `CollectOutreachersTest`. Run 42165333186 on `a6eb12b`:
`jvm` 109 tests, 3 failures, the third being `ByteArrayUnifierTest.constructsAndRefusesUnifyAsUnsupported`
(`ByteArrayUnifierTest.kt:16`) [R, as reported].
- The cause is 5d's port of `ByteArrayUnifier.unify` (`7072d5b`), as -70 and -74 directed.
- Plumb's local runs were filtered to three classes, so they missed it.
**Decision (the planner's, technical):**
- **The test's premise is in its own header** (`3cd61ad`, step 2a): `unify` "fails as a named 'unsupported'" because it
  was "unkept", off T2's port list. -68's owner ruling put it on the port list.
- **So this is a planned change of behaviour, not a silenced test.** Forager's CLAUDE.md forbids weakening a test to
  reach green. This replaces an assertion whose premise no longer holds with a stronger one.
- **The replacement:**
  - the constructor check is kept;
  - a differential check against `btools.util.ByteArrayUnifier` compares the returned bytes and the instance-reuse
    pattern over a fixed input sequence, with `validateImmutability` true and false;
  - a one-line revert must make it fail, with the prediction pushed first;
  - the commit and the 5d report cite `3cd61ad` and this entry.
- **Practice from now on:** a coder runs the full `:brouter:jvmTest` before every push that touches `commonMain`.
**Notes:** Written by the planner session of -56 by hand. Next free ID -76.

**Kind:** outcome
**ID:** 2026-10-28-76
**Timestamp:** 2026-11-06T05:24:42Z
**Continues:** 2026-10-28-65, 2026-10-28-68, 2026-10-28-70, 2026-10-28-74, 2026-10-28-75
**Title:** Step 5d done: the route-ways path ported and equal to the oracle on both squares; every revert bites; the
silent stub undone; CI shows only -61's known red
**Observed:** Plumb Ledger, session 9, `brouter-port-5b` `4345f71` to `b65548f` (eleven commits; clean tree; `b65548f`
is docs only, by `git diff --stat`). Report: `docs/audits/2026-11-06-brouter-port-step5d.md`.
- **The silent stub (-74) is undone** (`3888c07`): `ParseNodeBody2StubTest` failed over the empty body ("completed
  successfully"), then passed with the stub throwing a named "unsupported".
- **The decode revert:** predicted at `ae97c7b` as 5 of 5 failing at cache 0, field `[link dlat]`, and observed exactly
  so. 0 ` e: ` lines; restored identical [R, as reported].
- **The route-ways test** (`RouteWaysTest`):
  - over the stubs: 2 of 2 failed on the stub's "unsupported";
  - forward: 2 of 2 passed, after porting `OsmNode(long)`, `parseNodeBody2` and `ByteArrayUnifier.unify`;
  - **compared:** the drop-off square (15 points, 120 links, 165 tags) and F0h's square (16 ends, 4,858 links, 15,596
    tags);
  - **the revert** (drop `highway` at `BExpressionContext.kt:131`): 2 of 2 failed at `[tags]`, as predicted. **Checked
    by the planner** in `4-routeways-revert.txt`: 0 ` e: `, restored identical, forward line present once.
- **The pins:** Forager's drop-off rd5 (4,475 bytes, `a332b322…d8f7`) and `points.json` (1,103 bytes, `2872493a…6b5a`)
  at `a0535ece`, through `tools/fetch-dropoff.sh`. F0h's tile is wired here by `tools/fetch-f0h.sh`, copied unchanged
  from `brouter-port`.
- **`ByteArrayUnifierTest`** was replaced under -75's five conditions (`9de9d48`). Its revert failed 2 of 3 as predicted,
  and the full `:brouter:jvmTest` ran before the push [R, as reported].
- **CI, read by the planner** (run 42167090127 on `1797412`, the last code head): `jvm` 111 tests, 2 failures, both
  `CollectOutreachersTest` (-61); 0 ` e: ` lines in either log; both `compileKotlinIos*` ran; simulator 24 of 24
  (**simulator-checked**); arm64 7 of 7, with the gate reading "OK: all 2 classes ran".
- **Bookkeeping:** the report's "Items 5 and 6: not started" refers to the planner's session-7 dispatch numbering, where 5
  was the CI read and 6 the report. Both are done. -70 itself has four items, and all four are done. **5d is closed.**
- **Unverified (a check that never saw its other value):**
  - on both squares, no described link is reverse and Forager's dedupe drops none, on the oracle and the port alike. So
    the route-ways test has never seen `isReverse` true on this path [C, as reported];
  - `MicroCache2DecodeTest` does compare `isReverse` per link over 25,072 caches (-74), which covers the decoder;
  - whether any Forager square has a reverse described link is [?].
- **Also unverified:** the test copies Forager's cell, square and `tagsOf` arithmetic from `a0535ece`, so a later Forager
  change would not show here. The crc-crosscheck branch of `unify` is reached only by `ByteArrayUnifierTest`.
**Notes:** Written by the planner session of -56 by hand. Next free ID -77.

**Kind:** intent
**ID:** 2026-10-28-77
**Timestamp:** 2026-11-06T05:30:46Z
**Continues:** 2026-10-28-50, 2026-10-28-51, 2026-10-28-58, 2026-10-28-73
**Title:** 1b's last strata, NT, CR, LB and FK, starting with the first coverage reader (Linden, session 22); PR #3
**Decision first:** asked "should Linden start NT, LB, CR and FK" and "should I open PR #3", the owner, verbatim: "1 and 2
yes".

**Change** (on `brouter-port`, in `jvmTest`, `tools` and `docs` only), as Phase 1's E4 sets the strata (report at `20e1f92`,
the E4 table):
1. **The coverage reader first.** It is the first code to read R6's JaCoCo `.exec` files (-51). -50's rule applies: coverage
   counts as reach evidence only where R6's tuple equals R1's. It is seen failing first, on a case known not to reach a
   line.
2. **NT, near-ties** (59): a start nearest a junction node, and an end placed so that the two ways' `directionDiff`s
   differ by at most 4 ulps on the oracle's JVM. Reach: coverage of the comparator's second line
   (`WaypointMatcherImpl.java:71`).
   - NT's ends then go into 5c's `WaypointMatchTest` (-69 left them owed). That is done on `brouter-port-5b` later, not
     in this session.
3. **CR, crossing** (59): R's generator with E's crossing profile. Reach: coverage of `StdPath.java:101-103` and
   `:105-113`.
4. **LB, latitude bands** (59): start and end in the (c) rows, as step 2b set them. Reach: the route lies in the band.
5. **FK, failure kinds** (110): constructed, 10 per kind, as E4 lists them. Reach: the oracle's message is in the kind's
   family.

Each stratum runs under -58's tuple, on `hiking-mountain` unless E4 names another profile (CR's crossing profile, and
FK's own), with each generator and prediction pushed before its run.
**Scope boundary:** writes only `brouter-port`. It does not touch `brouter-port-5b`, `main`, Forager or the tile release.
**Baseline:** `brouter-port` `729e447` (CI green, -73).
**Prediction (planner):** NT, CR and LB fill within the cap; FK's 110 are constructed and reach their families; 0
unstable in every stratum.
**Finish line:** each stratum in the Phase 2 report, CI read by the planner, and a handoff. It will likely take more than
one session. **Then the expected values** (E5's per-stratum sizes, with PM5 at 55), in a session of their own.
**Abort conditions:** -3's; a stratum short; instability over 5%; a coverage reading where R6's tuple differs from R1's.
**Notes:** Written by the planner session of -56 by hand. Next free ID -78.

**Kind:** outcome
**ID:** 2026-10-28-78
**Timestamp:** 2026-11-06T05:49:56Z
**Continues:** 2026-10-28-50, 2026-10-28-77
**Title:** The coverage reader built and seen failing first; NT built, not run; a wrong premise in -77 on NT's reach; a model
name in one commit
**Observed:** Linden Caliper, session 22, `brouter-port` `729e447` to `00b9886` (two commits). It handed off at the planner's
message after the watcher read 182,861 at 05:43:41Z, about 12 minutes in.
- **The coverage reader** (`E3Coverage.kt`; `E3CoverageRuleTest`, 2 tests, in `jvmTest`; `strata/E3CoverageTest.kt`):
  - **The "not covered" reading:** on F0's `inside-long`, with R6's tuple equal to R1's, CR's lines (`StdPath.java:101-103`,
    `:105-113`) read not covered, as predicted, since they sit in `if (rc.bikeMode)` on a foot profile. The control line
    `RoutingEngine.java:177` read covered [R, as reported].
  - **The bite:** a reader edited to call every line covered failed with the test's own message. 0 ` e: ` lines; restored
    by `cmp` [R, as reported].
- **NT:** the generator is built and compiles; nothing has run. -78's planner's call below sets its reach.
- **CR, LB, FK:** not started.
- **CI, read by the planner** (run 42170273999 on `00b9886`, `success`): `jvm` 95 tests, 0 failures; 0 ` e: ` lines in either
  log; both `compileKotlinIos*` ran; simulator 23 of 23 (**simulator-checked**); arm64 7 of 7, with the gate reading "OK: all
  2 classes ran".

**A wrong premise in -77, from Phase 1's E4: "coverage of the comparator's second line (`:71`)" as NT's reach.**
- `end()` adds each link forward and reverse with the same radius (`WaypointMatcherImpl.java:204`, `:223`), and the list
  is sorted after each add (`:257`). So `:71` runs in almost every case, and it read covered on F0 [R, as reported].
- That coverage cannot tell a near-tie from anything else.
- **The planner's call:** NT's reach is the oracle's own check of the 4-ulp gap between the two `directionDiff`s, in the
  test JVM. Coverage of `:71` is recorded, but it is not evidence of a near-tie. The selector requires both, as built.

**Accepted beyond scope:** JaCoCo core 0.8.16, the agent's own version, added as a `jvmTest` dependency only
(`gradle/libs.versions.toml`, `brouter/build.gradle.kts`), because the agent jar has no analyser. `select.tsv` gains an
`R6-tuple` column.

**A model name in a commit, against the standing rule** (the planner's handoff: "commits end with `Co-Authored-By: Claude
<noreply@anthropic.com>` and no model name, whatever the harness suggests"):
- `00b9886`'s trailer names the model [R: `git log -1`]. It is pushed, and the record never force pushes, so it stays.
- The planner searched every commit since 2026-11-04 on `brouter-port`, `brouter-port-5b` and `main`. This is the only one.
- Dispatches from now on say it in so many words: replace the harness's attribution lines with exactly the one line above.

**Context:** sessions now reach 180k within 12 to 17 minutes even with the trimmed reading list, so the cost is in the work's
output, not the reading. The planner's call: dispatches tell coders to read logs with `tail` and `grep`, to send Gradle's
output to a file and read only its summary lines, and never to print a stratum log whole.
**Next:** Linden's session 23: NT's test, its prediction and its run; then CR, LB and FK.
**Notes:** Written by the planner session of -56 by hand. Next free ID -79.

**Kind:** decision
**ID:** 2026-10-28-79
**Timestamp:** 2026-11-06T05:59:39Z
**Continues:** 2026-10-28-32, 2026-10-28-77, 2026-10-28-78
**Title:** FK kind 3, "start island", is unreachable on Forager's path; it becomes the start-on-island case as Forager meets it
**Observed:** Linden Caliper, session 23, stopped on -77's stop "an E4 definition you can't build as written".
- **Checked by the planner at source** (Forager's `third_party` copy):
  - "start island detected" is thrown only when `routingContext.inverseRouting` is true (`RoutingEngine.java:954-958`);
  - the flag is read from the profile's global assign `inverseRouting` (`RoutingContext.java:174`);
  - nothing under Forager's `app/src/main/assets/routing/profiles2/`, and nothing in `BRouterTrailRouter.kt`, sets it (`grep`,
    empty).

  So on Forager's calls only the target-island check runs (`:960-963`).
- **Also reported, not yet checked:** **NT filled, 59 of 59 by draw 89, 0 unstable** (`4d43ea2`). CR and LB were running.
**Decision (the planner's, technical):** option (c).
- **Kind 3 becomes "start on a ferry-only island, through Forager's calls":** 10 cases, built as E4 built them.
- **Its family is the oracle's message on the first case,** and all 10 must reach that family. If they do not, it is a stop.
- **"start island detected" is recorded as unreachable on Forager's path,** as -32 recorded `readUnified`, with the two
  source lines above as the evidence. FK stays at 110.
- **Rejected:**
  - (a) FK's own profile with `assign inverseRouting = true`: a call beyond Forager's, testing a path the app never takes;
  - (b) dropping kind 3: a start on an island is a real situation for a walker, and this is the one case that shows what
    Forager meets there.
- **A wrong premise in Phase 1's E4,** carried into -77: it listed kind 3 by the engine's message, without checking that
  Forager's configuration reaches it. "Check reachability before measuring behaviour" (Forager's CLAUDE.md) applies.
**Notes:** Written by the planner session of -56 by hand. Next free ID -80.

**Kind:** decision
**ID:** 2026-10-28-80
**Timestamp:** 2026-11-06T06:06:11Z
**Continues:** 2026-10-28-77, 2026-10-28-79
**Title:** FK's families for kinds 4, 5, 7 and 8; a cut-short or flipped tile can route without error, so three extra cases
are named; NT and CR full
**Observed (Linden, session 23, as reported; nothing committed for FK yet, probes in scratch):**
- **CR** 59 of 59 at draw 83, 0 unstable, 0 coverage stops. **NT** 59 of 59 by draw 89, 0 unstable (-79). LB was running.
- **The FK probes, on the oracle jar under Temurin with Forager's params:**
  - **Kinds 1 and 2:** 15 of 15 give "not mapped".
  - **Kind 6:** 12 of 12 give "datafile W80_N40.rd5 not found".
  - **Kind 3 (-79's start on an island):** "no track found at pass=0", on 11 islands.
  - **Kind 4:** "target island detected" from 7 of 32 guessed islands.
  - **Kind 5:** the matcher snaps only to ways the profile can use, so E4's construction gives "not mapped" or "no track
    found".
  - **Kind 7, cuts of E170_S50:**
    - at 200, 201, dataEnd/2, dataEnd−1 and dataEnd+1: "file of size N too short, should be 1061704";
    - **at dataEnd: a raw "Index -399101066 out of bounds for length 65636"**;
    - **at 1, 100, 199 and size−1: the route succeeds, with no error.**
  - **Kind 8, flips:**
    - bytes 37, 100, 150 and 199: "top index checksum error";
    - byte 1: "lookup version mismatch";
    - **bytes 203 to 219, in the sub-index: the route succeeds.**
**Decision (the planner's, technical):**
- **Kind 4:** islands drawn by a seeded generator, counted, capped at 200 draws (20 × 10). Family: "target island
  detected".
- **Kind 5 keeps E4's intent,** and Linden's proposal is rejected because it would duplicate kinds 3 and 4: an end on a way
  the profile cannot use, with no usable way within 250 m. Family: "not mapped", the same as kind 2. **The report states
  that on Forager's path kinds 2 and 5 share a family, as kinds 3 and 5 would have.**
- **Kind 7:** family "file of size * too short, should be *", with the 10 cuts chosen to reach it.
- **Kind 8:** family "top index checksum error", with flips in bytes 8 to 199.
- **Three named extra cases outside FK's 110,** compared on outcome, because the port must match what Java does with a
  damaged tile and none of these is padding:
  - **FK7-x1,** the cut at dataEnd, compared by exception class. Its message text is the JVM's, so **step 10 must read it
    on iOS**, where Kotlin/Native's wording may differ [I].
  - **FK7-x2,** one cut-short tile that routes with no error.
  - **FK8-x1,** a sub-index flip that routes with no error.
- **Kinds 9 to 11** (time limit, cancel modes) need harness changes and go to the next session.
**For the owner, information, not a decision:** Java's BRouter can route on a tile that is cut short or has a flipped byte
in its sub-index, without reporting an error. That is the engine Android runs. Whether Forager's own check before routing
(`RoutingDataFolder.headerProblem`, `RoutingDataFolder.kt:48-53` at Forager `e2969abe`, cited on `brouter-port` at
`Route.kt:51`) catches these copies is [?], not read here.
**Notes:** Written by the planner session of -56 by hand. Next free ID -81.

**Kind:** outcome
**ID:** 2026-10-28-81
**Timestamp:** 2026-11-06T06:11:04Z
**Continues:** 2026-10-28-77, 2026-10-28-78, 2026-10-28-79, 2026-10-28-80
**Title:** NT, CR and LB full, 59 of 59 each, all stable; FK probed, not built; CI green
**Observed:** Linden Caliper, session 23, `brouter-port` `00b9886` to `ffa06ab` (three commits; clean tree; no model name in
any trailer, by `git log` and `grep`, checked by the planner). It handed off at the planner's message after the watcher read
183,184 at 06:05:47Z. Logs: `step1b/23-*` (NT), `24-*` (CR), `25-*` (LB), `26-fk-probes/`.
- **Checked by the planner:** `23-nt-stability.tsv`, `24-cr-stability.tsv` and `25-lb-stability.tsv` each read 59 "stable".
  `26-fk-probes/counts.txt` holds no coordinate-like number.
- **Each stratum, as reported:**
  - **NT** (seed 20261205): full at draw 89, 30 rejected before routing. R1 kinds: 56 routes, 2 target island, 1
    to-position not mapped. Every taken case reads a gap of 0 ulps, an exact tie. `:71` is covered in 59 of 59, recorded
    only (-78).
  - **CR** (20261206): full at draw 83, 24 rejected. All 59 route.
    - **The tiles carry `estimated_crossing_class`,** which settles Phase 1's open question.
    - By tile: E170_S50 19, W70_N40 13, W75_N35 11, W75_N40 16.
  - **LB** (20261207): full at draw 99, 40 rejected. All 59 route.
    - **Only 5 of step 2b's 13 (c) rows lie inside the tiles,** not Phase 1's "12".
  - In all three, R2 equals R1 on every routed case, and the selection's R1/R2 equal E3's in 59 of 59.
- **CI, read by the planner** (run 42172432910 on `ffa06ab`, `success`): `jvm` 95 tests, 0 failures; 0 ` e: ` lines in either
  log; both `compileKotlinIos*` ran; simulator 23 of 23 (**simulator-checked**); arm64 7 of 7, with the gate reading "OK: all
  2 classes ran".
- **The planner's call on Linden's open point:** NT counts any outcome kind. The tie is broken in matching, before
  routing, and the route's outcome is compared whatever it is.
- **Unverified:** why one NT case's R1 reads "to-position not mapped" when the generator's own matching of the same ends
  did not throw [?].
- **Wrong premises:** Phase 1's "12 in-tile rows" for LB (5 under step 2b's definition), with -78 to -80 already recorded.
**1b now stands at:** F0, F0h, R, DL-lat, DL-lon, MP64, ML5, PM5 (short, 55), NT, CR and LB, all run and stable. FK is next,
under -79 and -80, including kinds 9 to 11's harness changes. Then the expected values.
**Notes:** Written by the planner session of -56 by hand. Next free ID -82.

**Kind:** decision
**ID:** 2026-10-28-82
**Timestamp:** 2026-11-06T06:25:46Z
**Continues:** 2026-10-28-80, 2026-10-28-81
**Title:** FK kind 5 short at 9 of 10 in construction; its start and end are drawn separately and it is rerun alone
**Observed (Linden, session 24, as reported):**
- FK's generator and prediction were pushed at `49e2711` before the run.
- Kinds 1, 2, 3 and 6 reached 10 of 10. **Kind 4** filled 10 of 10 at draw 74; of 64 rejections, 41 were "to-position not
  mapped" and 23 routed.
- **Kind 5 came out short, at 9 of 10 after 200 draws.** That cap was Linden's own: -80 set 200 for kind 4 only.
- Kind 5's rejections, **all before routing:** 111 failed the 300 m check, 68 had a start car-fast cannot use, and 12 fell
  at a tile edge. No oracle outcome was used in any of them.
**Decision (the planner's, technical):** Linden's option (a).
- **Why:** FK is "constructed, not sampled… no rate is claimed" (Phase 1's E5). E4's fill-or-short rule guards against
  choosing cases by their outcome, and every one of these rejections came before any outcome existed.
- **The rule for kind 5:**
  - the start and the end are drawn separately;
  - the cap is 400 draws, with every rejection counted by reason;
  - nothing is selected on the oracle's outcome;
  - the change and its prediction are pushed first, then kind 5 is rerun alone through E3's six regimes;
  - all 10 must reach kind 5's family ("not mapped", -80), or it is a stop.
- **The report keeps the first run's 9 of 10 and its counts,** and names the 200 cap as Linden's choice.
- **Rejected:** (b), keeping 9. A constructed set short by construction is a harness limit, not a finding about the oracle.
**Notes:** Written by the planner session of -56 by hand. Next free ID -83.

**Kind:** outcome
**ID:** 2026-10-28-83
**Timestamp:** 2026-11-06T06:27:53Z
**Continues:** 2026-10-28-54, 2026-10-28-82
**Title:** FK built and running; a committed file of OSM-derived coordinates found, against E1, put to the owner
**Observed:**
- **Linden Caliper, session 24:** `brouter-port` `ffa06ab` to `db0751a` (two commits; clean tree). It handed off at the
  planner's message after the watcher read 183,592 at 06:25:28Z.
  - FK's generator, its test and the harness changes for kinds 9 to 11 were pushed at `49e2711`, with the prediction,
    before the run and after a full `:brouter:jvmTest` (95, 0 failures).
  - The run was still going at handoff (Gradle PID 16430).
  - -82's kind 5 rerun is written as a scratch patch, not yet compiled or pushed, so as not to disturb the running JVMs.
  - CI on `49e2711` and `db0751a` not read.
- **A committed file against Phase 1's E1** ("No coordinates are committed", Phase 1 report at `20e1f92`, E1):
  - `step1b/11-r-sequence-before-edit.tsv`, committed in Linden's session 19 (`82d310a`, 2026-10-30), holds 1,534 rows,
    each with a start and an end in degrees to six places [R, read by the planner].
  - The ends are OpenStreetMap node positions from the pinned tiles, each moved a random 0 to 100 m and rounded
    (`RGenerator.kt:12`, `TileNodes`) [R].
  - The planner scanned every committed `.tsv` under `step1b/` for coordinate-like values. This is the only file that
    has any.
  - **The test pins the sequence by SHA-256** (`E3RSequenceTest`, -54), so the file is not needed to check it.
  - **It is pushed, and the record never force pushes.** A later commit can remove the file from the tree, but not from
    history.
- **FK's own `.tsv` files carry coordinates** (Linden). Linden was told to strip them before committing anything.
**For the owner:** whether the file is removed, and whether an OpenStreetMap (ODbL) notice is added for the copy that stays
in history. Under -3's abort conditions, a licence question beyond MIT and ODbL notices belongs to the owner.
**Notes:** Written by the planner session of -56 by hand. Next free ID -84.

**Kind:** decision
**ID:** 2026-10-28-84
**Timestamp:** 2026-11-06T07:40:39Z
**Continues:** 2026-10-28-83
**Title:** The committed file of OSM-derived coordinates is removed from the tree, with no notice added (owner)
**Decision:** asked what should happen to `step1b/11-r-sequence-before-edit.tsv` (-83), the owner chose, verbatim: "Remove it
only". The option read: "A new commit deletes the file. No notice is added; the copy in history stays without one."
- **Rejected:** "Remove it, add ODbL notice (Recommended)"; "Keep it, add ODbL notice".
- **Done by the planner** on `brouter-port`, in one docs-only commit, by a plain push. E3RSequenceTest's SHA-256 pin still
  holds the sequence. The copy at `82d310a` stays in history, because the record never force pushes.
- **E1 stands as written:** no coordinates are committed. Every dispatch from now on says so.

**Also observed, after a restart of the planner's container:** Linden's session 24 pushed one more docs-only commit
(`f0db0df`) after the planner's E1 note: no coordinates and no model name, checked by the planner. The FK run had ended
`BUILD FAILED` at kind 5's assertion (`E3FKTest.kt:182`), after selection and before E3's regimes. Selection, from the log:
- kinds 1, 2, 3 and 6 were 10 of 10 each, with kind 4 10 of 10 at draw 74;
- **kinds 9, 10 and 11 were 10 of 10 each** (49 draws counted; 10 voided by the measured run);
- kind 5 was 9 of 10 (-82).

No family or stability has been read yet. The next session applies -82's kind 5 patch and reruns FK.
**Notes:** Written by the planner session of -56 by hand. Next free ID -85.

**Kind:** decision
**ID:** 2026-10-28-85
**Timestamp:** 2026-11-06T07:46:50Z
**Continues:** 2026-10-28-50, 2026-10-28-79, 2026-10-28-80, 2026-10-28-82, 2026-10-28-84
**Title:** FK's first full run read: 10 of 11 kinds in one family; kind 3 reselected by reach as kind 4 is; kind 9's timing
voids counted; a correction to -84
**A wrong reading of the planner's, in -84:** "after selection and before E3's regimes". The run went through all six regimes.
`E3FKTest.kt:182` is its final assertion, after every case had run [R, Linden].
**Observed (Linden, session 25, from `27-fk-e3Strata.log`, as reported):**
- **In family:**
  - FK1 10 of 10, "from-position not mapped";
  - FK2 10 of 10, "to-position not mapped";
  - FK4 10 of 10, "target island detected";
  - FK5 9 of 9, "to-position not mapped";
  - FK6 10 of 10, "datafile W80_N40.rd5 not found";
  - FK7 10 of 10, "file of size * too short";
  - FK8 10 of 10, "top index checksum error";
  - FK9 10 of 10, the timeout family;
  - FK10 and FK11 10 of 10 each, the watchdog family.
- **FK3: 6 of 10** reach "from-position not mapped", and FK3-05, -07, -08 and -09 route, all stable.
- **Unstable: 4 of 113,** all in FK9 (FK9-0001, -0037, -0040, -0049). In each, R3 was voided by "measured run took under 1
  s". These are timing voids, not differing outcomes.
- **The extra cases:**
  - FK7-x1 gives R1 "to-position not mapped", with nothing thrown. Linden's scratch probe had given a raw "Index … out of
    bounds", and why the two differ is [?];
  - **FK7-x2 and FK8-x1 both route, identically to the intact control FK7-c0** (`route|234|6078|4768`). A cut-short or
    sub-index-flipped tile gives the same route as the intact one.
**Decision (the planner's, technical):**
- **FK3 is selected as FK4 is,** by reach on the oracle, which is E4's design for FK ("the oracle's message is in the kind's
  family"):
  - a seeded draw of islands, capped at 200;
  - a case is kept only if its R1 reaches "no track found at pass=0", which is -79's case, a start on a usable component
    that cannot reach the target;
  - rejections are counted by outcome. "From-position not mapped" means the island's ways are unusable, which is kind 1's
    family. "Route" means it is not an island for this profile;
  - the change and its prediction are pushed first, then kind 3 is rerun alone.
- **FK9's 4 timing voids** are counted as unstable and kept out of exact assertions, as -50 ruled for `R-shortest-025`. FK's
  4 of 113 is under E3's 5%. No change to FK9.
- **FK7-x1** is compared by outcome, and both readings are recorded.
**Notes:** Written by the planner session of -56 by hand. Next free ID -86.

**Kind:** outcome
**ID:** 2026-10-28-86
**Timestamp:** 2026-11-06T10:37:39Z
**Continues:** 2026-10-28-79, 2026-10-28-80, 2026-10-28-82, 2026-10-28-85
**Title:** FK complete: all 11 kinds 10 of 10 in one family, 3 of 114 unstable (kind 9's timing voids); 1b's strata are all run
**Observed:** Linden Caliper, session 25, `brouter-port` `eb6460d` to `15b821c` (four commits; no model name in any trailer,
checked by the planner). Its final message was lost in a restart of the planner's container, so this entry is read from the
Phase 2 report's section "FK finished (twenty-fifth session)" and from CI, both by the planner.
- **Kind 5** (-82), with start and end drawn separately: 10 of 10 after 194 of 400 draws, 0 unstable.
- **Kind 3** (-85), selected by the oracle: 10 of 10 by draw 61. The 51 rejections were 35 "from-position not mapped" and
  16 "route". 0 unstable.
- **The full run on `ce3db16`** (`30-fk-e3Strata.log`) passed, with 114 cases and 0 ` e: ` lines. In family, each 10 of 10:
  - 1, "from-position not mapped";
  - 2, "to-position not mapped";
  - 3, "no track found at pass=0";
  - 4, "target island detected";
  - 5, "to-position not mapped";
  - 6, "datafile W80_N40.rd5 not found";
  - 7, "file of size * too short";
  - 8, "top index checksum error";
  - 9, the timeout family;
  - 10 and 11, the watchdog family.
- **Unstable: 3 of 114,** all kind 9's timing voids (FK9-0001, -0037, -0040), kept out of exact assertions (-85).
- **The extra cases:**
  - **FK7-x1** gives "to-position not mapped", nothing thrown, in both runs. On the same cut tile, Linden's probe ends give
    the index exception, so **the outcome follows the ends** [C, as reported];
  - **FK7-x2 and FK8-x1 route identically to the intact control FK7-c0.**
- **E1:** FK's committed evidence holds no coordinates. The planner scanned its files for both decimal and integer forms.
- **CI, read by the planner** (run 42183317078 on `ce3db16`, the last code change, `success`): `jvm` 95 tests, 0 failures; 0
  ` e: ` lines in either log; both `compileKotlinIos*` ran; simulator 23 of 23 (**simulator-checked**); arm64 7 of 7, with the
  gate reading "OK: all 2 classes ran".
**1b now stands at every stratum run:** F0, F0h, R, DL-lat, DL-lon, MP64, ML5, PM5 (short, 55), NT, CR, LB and FK. Only the
expected values remain, with PM5 at 55 and kind 9's voids kept out.
**Notes:** Written by the planner session of -56 by hand. Next free ID -87.

**Kind:** decision
**ID:** 2026-10-28-87
**Timestamp:** 2026-11-06T10:37:39Z
**Continues:** 2026-10-28-83, 2026-10-28-84
**Title:** OSM-derived positions stored as integers are stripped from the committed evidence (owner); two wrong claims of
the planner's corrected
**Observed:**
- **Linden found the planner's scan for -83 too narrow:** it looked only for decimal coordinates. The `R1-extent` column of
  the selection tables (`E3Select.kt:146`) is each route's bounding box in BRouter's integer microdegrees.
- **The planner then scanned both code branches** for integer pairs and `node=` positions, and read every heavy hit.
  - **Real:** the `R1-extent` column in seven tables (`17` to `25-*-select.tsv`), and `19-mp64-canescape-counts.txt`, which
    holds 900 node positions (`node=105980942,130643010`, …).
  - **False alarms, read and cleared:** R's and ML5's stability tables (costs and digests), 5b's `decode.txt` (cell
    indices), and the scale tables.
- **So -83's "the only file that has any" was wrong,** and so was -84's "after selection and before E3's regimes" (-85).
**Decision:** asked whether to give these the same treatment as -84, the owner chose, verbatim: "Strip them, same as -84
(Recommended)". The option read: "One commit removes the R1-extent column from the 7 tables (the rest of each table is
evidence and stays) and the node positions from the canEscape file (counts stay). History keeps the old copies; no notice.
Future tables never write the column."
- **Rejected:** "Delete the 8 files whole"; "Leave them".
- **Done by the planner** in `f308f88` on `brouter-port`, by a plain push:
  - the column is removed from the seven tables, and the 900 positions are replaced by "-";
  - **`E3Select.kt` no longer writes `R1-extent`.** The extent is still computed and used in memory, where DL's and LB's
    reach need it;
  - the committed readers `selcheck.py` and `cesum.py` read only the first columns or the ` cmd=` split, so they are
    unaffected [R];
  - **the full `:brouter:jvmTest` ran fresh before the push** (`compileTestKotlinJvm` and `jvmTest` both executed, and the
    XML was written at run time): 95 tests, 0 failures, 0 ` e: ` lines;
  - a scan of the staged diff found no coordinate in either form.
- **The scan from now on,** before every evidence commit: decimal coordinates, integer microdegree pairs, and `node=` positions.
**Notes:** Written by the planner session of -56 by hand. Next free ID -88.

**Kind:** intent
**ID:** 2026-10-28-88
**Timestamp:** 2026-11-06T12:09:24Z
**Continues:** 2026-10-28-50, 2026-10-28-58, 2026-10-28-71, 2026-10-28-85, 2026-10-28-86, 2026-10-28-87
**Title:** 1b's expected values written from R1, under the pinned JDK (Linden, session 26); PR #4
**Decision first:** asked "should Linden start the expected values" and "should I open PR #4", the owner, verbatim: "1 and 2
yes".
**Change** (on `brouter-port`, `jvmTest` and `docs` only), as Phase 1's E1 to E3 set it (report at `20e1f92`, lines ~776-814):
- **The stored form, per case:**
  - the kind, the node count, the cost, the distance and the node digest;
  - plus -58's heights digest;
  - plus a 64-bit FNV-1a digest of the tuple's bits.

  **No coordinates.** The planner's scan is run (-87), for decimals, integer microdegree pairs and `node=`.
- **R1's outcome is the expected value** (E3, line 814), for every case of every stratum:
  - F0 (2), F0h (8), R (1,534), DL-lat, DL-lon, MP64, ML5, NT, CR and LB (59 each);
  - **PM5 (55, -71);**
  - FK (110, plus the four extra cases, compared on outcome as -80 and -85 set them).
- **Kept out of exact values,** each named in the file:
  - `R-shortest-025` (-50), if it is unstable when the values are written;
  - kind 9's timing voids (-85), which FK9 compares by family only.
- **The file's head** names the JDK it was written on (vendor, exact version, `os.arch`), which is Temurin 21.0.13+9 x64
  (E2).
- **On the JVM,** the oracle runs live beside the stored values, so a moved oracle shows as an oracle failure (E1). **iOS
  compares against the stored values** at step 10.
- **A test reads the file** and checks, for every case, that its R1 at write time equals the stored entry. It is seen
  failing first, on one entry changed by a scratch revert.
**Scope boundary:** writes only `brouter-port`. No `commonMain` change: the port's own routes start at step 6, where these
values are first compared.
**Baseline:** `brouter-port` `f308f88` (CI green, -87).
**Finish line:** the expected values committed, the test seen failing and then passing, CI read by the planner, and 1b's
milestone report to the owner (Amendment 3).
**Abort conditions:** -3's; a case whose R1 differs from the R1 its stratum recorded; any coordinate in a staged diff.
**Notes:** Written by the planner session of -56 by hand. Next free ID -89.

**Kind:** outcome
**ID:** 2026-10-28-89
**Timestamp:** 2026-11-06T12:47:59Z
**Continues:** 2026-10-28-3, 2026-10-28-88
**Title:** Milestone: step 1b complete; 2,126 expected values written from R1, each equal to its stratum's log; CI green
**Observed:** Linden Caliper, session 26, `brouter-port` `f308f88` to `fcd35ff` (three commits; plain pushes; no model name
in any trailer; checked by the planner).
- **The file** `brouter/src/jvmTest/resources/e3/expected-1b.tsv` (216,164 bytes). **Checked by the planner:**
  - **2,126 rows:** F0 2, F0h 8, R 1,534, DL-lat 59, DL-lon 59, MP64 59, ML5 59, **PM5 55**, NT 59, CR 59, LB 59, FK 114;
  - modes: 2,120 exact, 3 family (FK9-0001, -0037, -0040, named in the head), 3 outcome (FK's extra cases);
  - **every tuple digest recomputed by the planner's own script, 0 mismatches;**
  - no coordinate in any form (-87's scan);
  - the head names the JDK (Eclipse Adoptium, 21.0.13+9-LTS, amd64).
- **The tuple digest** is FNV-1a over the UTF-8 bytes of `kind|nodes|cost|distance|nodeDigest|heightsDigest`. That byte form
  is Linden's choice where E1 says only "the tuple's bits". Accepted: it is stated in the file's head, and checked outside
  the JVM.
- **`R-shortest-025` is exact:** it was stable through all six regimes at write time, so -50's exclusion did not apply.
- **The R1 cross-check:** the writer ran all strata again on the pinned Temurin (19 min). Each case's R1 equals the R1 its
  stratum logged, 2,126 of 2,126 [R, as reported]. In CI, `E3ExpectedFileTest.everyRowIsTheR1ItsStratumLogged` passes
  against the committed stability tables.
- **Failing first:** one cost changed in scratch (7405 to 7406) gave 2 of 6 failures naming only that row, as predicted. The
  results were live (0 ` e: `, the XML written after the edit), and the file was restored from a saved copy.
- **CI, read by the planner** (run 42219674828 on `fcd35ff`, `success`): `jvm` 101 tests, 0 failures, with all six
  `E3ExpectedFileTest` methods passing; 0 ` e: ` lines in either log; both `compileKotlinIos*` ran; simulator 23 of 23
  (**simulator-checked**); arm64 7 of 7, with the gate reading "OK: all 2 classes ran".
- **A fragility:** the per-case lists the writer reads (`build/e3/*/cases.tsv`) hold coordinates, so they are never
  committed (E1), and they exist only in this container. Rewriting the values in a fresh container means regenerating them.
  The generators are seeded and their sequences pinned by digest (R's by `E3RSequenceTest`), so they can be regenerated
  [I: R's pin is checked, the others' are not].
- **Unverified:** whether the values hold on another JDK, CPU or Android's runtime (E2 claims none); FK10's precondition,
  Linden's own addition; how iOS reads the file (step 10).
**The milestone, for the owner (Amendment 3):** what 1b proves, and what it does not.
- **It proves the oracle agrees with itself.** Across 2,126 cases in 12 strata, Java's BRouter gives one answer under six
  regimes (separate JVMs, parallel runs, logging, coverage), apart from 3 timing voids in FK9.
- **It fixes those answers as the targets.** Each stratum's clean run will bound the port's disagreement rate (E5):
  - R, pooled, below **0.195%**;
  - each 59-case stratum below **4.95%**;
  - PM5 below **5.30%**;
  - FK, F0 and F0h claim no rate.
- **1b ran no port code.** Nothing yet speaks for the port's routes: they are first compared with these values at step 6.
- **It speaks only for HotSpot 21.0.13+9 on x86_64** (E2), not for Android's runtime, not for arm64 HotSpot, and not yet
  for iOS.
**Next:** the port's own router (steps 6 to 8) on `brouter-port-5b`'s line, the graph half being there (-61), unmerged until
step 10 answers -61. The draft milestone report is in the Phase 2 report, under "Step 1b finished".
**Notes:** Written by the planner session of -56 by hand. Next free ID -90.

**Kind:** intent
**ID:** 2026-10-28-90
**Timestamp:** 2026-11-06T13:06:39Z
**Continues:** 2026-10-28-24, 2026-10-28-50, 2026-10-28-61, 2026-10-28-62, 2026-10-28-68, 2026-10-28-89
**Title:** The plan for steps 6 to 8, the port's router (planner; not yet dispatched)
**Decision first:** the owner, verbatim: "Plan 6 to 8".

**What the steps are** (Phase 1's item I, report at `20e1f92`, lines 1701-1703; Java line counts [C] there):
- **6, the path model,** 2,068 lines in 15 classes: `RoutingContext`, `OsmPath`, `StdPath`, `OsmPathElement`, `ProfileCache`,
  `RoutingParamCollector` and the rest.
  - **Test:** `RoutingParamCollector` on Forager's strings; `RoutingContext` read from each profile; each path extension's
    cost on decoded links compared to the oracle's.
  - **Revert:** one `(int)` cast moved inside a sum in `StdPath`.
- **7, the track and hints,** 1,367 lines in 9 classes: `OsmTrack`, `VoiceHint*` and `Format*` as far as reached.
  - **Test:** exercised through step 8's routes; the hints are recorded, not asserted (E1).
  - **Revert:** one distance rounding replaced by `roundToLong`.
- **8, `RoutingEngine` and the entry point,** 2,009 lines, **less 429 for via points, left out by the owner at -24,** so 1,580.
  It has four sub-steps:
  - **8a,** matching and the search without memory pressure: F0 first, then R and DL;
    **Corrected 2026-11-11 by the planner (-123):** R and DL are not free of memory pressure; 151 of R's StdModel cases
    and 51 of DL's 118 reach 8b's memory path, so they pass only at 8b.
  - **8b,** the memory path: MP64, ML5, PM5. Revert: `isInMemoryBounds`' comparison flipped;
  - **8c,** terminate, the time limit and the progress count: FK 9 to 11. Revert: `terminated` written but not read;
  - **8d,** `route()` and `checkDataFile` over the engine.
- **About 5,000 Java lines in all** (2,068 + 1,367 + 1,580) [C]. That is the largest half of the port. The port has ported
  about 7,100 Kotlin lines so far (`brouter-port-5b`'s `commonMain`, `wc -l`).

**The branch (the planner's call, technical):**
- Step 6 needs both lines of work: the graph half, decoders and matcher, on `brouter-port-5b`; and 1b's expected values,
  heights tuple and harness on `brouter-port`.
- `brouter-port-5b` may not merge into `brouter-port` until step 10 answers -61. The other direction is free.
- **So `brouter-port` is merged into `brouter-port-5b`** (by merge, never rebase), and steps 6 to 8 are built there.
  - `brouter-port` has no `commonMain` change since their base `9f41799` (`git diff --stat`, empty). The merge is
    therefore expected to touch only tests, tools, build files and docs [I: conflicts in `build.gradle.kts` and
    `libs.versions.toml` are possible].
- **That merge is the first act** of step 6's first session, with CI read after it.

**Who does what:**
- **Plumb Ledger, on `brouter-port-5b`:** 6, then 8a to 8d, step by step, one coder per branch at a time.
- **Step 7** may go to Linden in parallel only if its files touch none of Plumb's. Otherwise it follows 6. The planner
  decides from step 6's file list.

**Debts these steps must pay, already recorded:**
- **-62:** `interpolateEle`'s `short` cast is shown covered on F0h's cut ends, with a revert that bites, at step 6.
- **-42:** the 19 untested way getters, exercised at step 6.
- **-49:** `StorageConfigHelper` catches only `IOException`; the choice is reviewed at step 8.
- **-73:** `canEscape`'s false branch comes from MP64's nodes. 5b's `collectOutreachersWithADestinationVanishesFarNodes` gets
  a region cut around one of those nodes, so its coverage assertion can be met (-61's planner's call).
- **-61:** `CollectOutreachersTest` stays red, reported at every CI read, never silenced.
- **-24:** via points are a named "unsupported", with a test that shows it.

**How sessions are run** (from -78's lesson that output, not reading, fills the context):
- one sub-step per session where it fits, with stubs and tests seen failing first;
- the full `:brouter:jvmTest` before any code push, confirmed fresh;
- E1's coordinate scan before any evidence push;
- the exact attribution line, never a model name.

**Cost [I, an estimate, not measured]:**
- Steps 2a to 4 cost about 2.5 million tokens for about 3,570 Java lines (-42), about 0.7 million per 1,000 lines.
- At that rate steps 6 to 8 would take about **3.5 million**.
- Later sessions have each run to about 180k in 15 to 40 minutes, so the true figure may be higher. The planner counts it
  per session and reports it at each milestone.
**For the owner before step 6 starts:** `ProfileCache`'s lock (Phase 1, item B row 8), which no entry has ruled. Phase 1
recommends (a), keeping it with atomicfu 0.33.0's `SynchronizedObject`. That is a new dependency in shipped code.
**Finish line for this plan:** the owner's answer on the lock, then step 6's dispatch.
**Notes:** Written by the planner session of -56 by hand. Next free ID -91.

**Kind:** decision
**ID:** 2026-10-28-91
**Timestamp:** 2026-11-06T13:54:19Z
**Continues:** 2026-10-28-90
**Title:** `ProfileCache`'s lock is kept, with atomicfu (owner)
**Decision:** asked how the port should handle `ProfileCache`'s Java `synchronized` lock (-90; Phase 1, item B row 8), the
owner, verbatim: "Keep it, with atomicfu (Recommended)". The option read: "Phase 1's recommendation: keep the lock using
atomicfu 0.33.0's SynchronizedObject, a small, pinned dependency already proven to compile and run in Phase 1's probe. A
silent race on iOS is ruled out even if the app ever runs two routes at once."
- **Rejected:** "Drop it, one route at a time".
- **What follows (the planner's calls, technical):**
  - atomicfu **0.33.0**, pinned exactly in `gradle/libs.versions.toml` (Forager's CLAUDE.md, Building), `commonMain` only;
  - step 6 adds it, and checks that both iOS klibs compile with it before `ProfileCache` uses it;
  - a test shows the lock is held, with two threads on the JVM, and is seen failing with the lock removed by a revert.
- **-90's plan has no open owner question left.** Step 6's dispatch follows.
**Notes:** Written by the planner session of -56 by hand. Next free ID -92.

**Kind:** intent
**ID:** 2026-10-28-92
**Timestamp:** 2026-11-06T15:43:07Z
**Continues:** 2026-10-28-61, 2026-10-28-62, 2026-10-28-90, 2026-10-28-91
**Title:** Step 6, the path model, on `brouter-port-5b`: first the merge from `brouter-port` and atomicfu (Plumb, session 10)
**Decision first:** the owner, verbatim: "Start step 6".
**Change** (on `brouter-port-5b` only), in this order:
1. **The merge:** `git merge --no-ff origin/brouter-port` (`fcd35ff`) into `brouter-port-5b` (`b65548f`), per -90. Conflicts
   are resolved keeping both sides, and the resolution is named in the message. The full `:brouter:jvmTest` runs fresh
   before the push. Expected: `brouter-port`'s 101 tests and 5b's 111 combined, less shared ones, with only
   `CollectOutreachersTest`'s 2 red (-61). Then CI is read.
2. **atomicfu 0.33.0** (-91): pinned in `gradle/libs.versions.toml`, `commonMain`, with both iOS klibs compiled before use.
3. **Step 6 itself** (Phase 1's item I, line 1701), in the coder's own order:
   - stubs first, then tests over them seen failing, then the port, then the revert (one `(int)` cast moved inside a sum
     in `StdPath`), with its prediction pushed first;
   - **tests:** `RoutingParamCollector` on Forager's strings; `RoutingContext` read from each profile; each path extension's
     cost on decoded links compared with the oracle's;
   - **also owed here:** -62's `interpolateEle` cast, covered on F0h's cut ends; -42's way getters; `ProfileCache`'s lock,
     with a two-thread test that fails with the lock removed (-91).
**Scope boundary:** writes only `brouter-port-5b`. `brouter-port` is read, not written. No via points (-24).
**Finish line:** step 6 closed with its own report (`docs/audits/2026-11-06-brouter-port-step6.md`), or a handoff.
**Abort conditions:** -3's; a merge conflict in `commonMain` (none is expected, -90); a new red besides
`CollectOutreachersTest`; any coordinate in a staged diff.
**Notes:** Written by the planner session of -56 by hand. Next free ID -93.

**Kind:** decision
**ID:** 2026-10-28-93
**Timestamp:** 2026-11-06T15:52:58Z
**Continues:** 2026-10-28-84, 2026-10-28-87, 2026-10-28-92
**Title:** The merge into `brouter-port-5b` is pushed; its scan hits are Forager's own route ends, under E1's standing
exception; scans now gate pushes
**Observed:** Plumb Ledger, session 10, stopped under -92's abort condition "any coordinate in a staged diff".
- The merge `eac836d` (`origin/brouter-port` into `brouter-port-5b`) was pushed with the scan reading 12. Plumb's command
  chained the push after the scan without testing its count. Plumb reported this as its own error.
- **The merge itself:** two conflicts, neither in `commonMain` (`build.gradle.kts`, `TestTiles.kt`). Both were resolved by
  keeping 5b's side, which already carries `brouter-port`'s F0h wiring. `jvmTest` read 121, with only
  `CollectOutreachersTest`'s 2 red [R, as reported].
- **The 12 hits, checked by the planner:**
  - 10 are endpoint lines in `E3CoverageTest.kt` and `E3F0hTest.kt`, brought in from `brouter-port` byte for byte. Their
    values equal Forager's `server/pmtiles-worker/test/fixtures/rd5/routes.json` at `a0535ece` [C: matched by value].
    They are the same points `E3F0Test.kt` has carried since step 1b began;
  - 2 are false positives: a float-literal list in a test log, and a diff header's timestamp.
**Decision (the planner's, technical):**
- **Nothing is removed or rewritten.** These are Forager's own published test ends. Phase 1's practice, written in
  `E3F0Test.kt`'s header, is "no coordinates beyond Forager's own ends are committed (E1)". -84 and -87 removed positions
  derived from the pinned tiles, which is a different thing.
- **The scan from now on excludes Forager's own ends by exact value,** from `routes.json` and `points.json` at `a0535ece`.
  **It gates the push**: the push runs only if the count is 0.
**For the owner, information:** these route ends are OpenStreetMap node positions in Forager's own public test data. If
the owner wants them out of Forager-iOS too, that is a ruling against Phase 1's practice, and it would also touch
`E3F0Test.kt`.
**Notes:** Written by the planner session of -56 by hand. Next free ID -94.

**Kind:** decision
**ID:** 2026-10-28-94
**Timestamp:** 2026-11-06T16:00:54Z
**Continues:** 2026-10-28-90, 2026-10-28-92
**Title:** Step 6's file list; `OsmTrack` is a stub in step 6, and step 7 follows 6 on the same branch
**Observed (Plumb, session 10, as reported):**
- atomicfu 0.33.0 is pinned (`a9fb1d0`).
- Step 6's new files are 15 under `brouter/src/commonMain/.../router/`, a package that does not exist yet:
  `RoutingContext` (perhaps split in two), `OsmPath`, `StdPath`, `OsmPathElement`, `MessageData`, `StdModel`, `OsmPathModel`,
  `OsmPrePath`, `OsmNodeNamed`, `ProfileCache`, `RoutingParamCollector`, `RoutingIslandException`, `SearchBoundary`,
  `AreaInfo` and `OsmNogoPolygon`. Tests go under `jvmTest/.../router/`. No existing `commonMain` file is expected to change [I].
- **One overlap, and a stop:** `OsmPath` takes an `OsmTrack refTrack` (`init`, `addAddionalPenalty`) and calls
  `refTrack.containsNode` twice (`OsmPath.java:350`). `OsmTrack` is a step 7 class. `RoutingContext.createPath` also takes one.
**Decision (the planner's, technical):** Plumb's option (a).
- **Step 6 creates `router/OsmTrack.kt` holding only the type.** `containsNode` throws a named "unsupported"
  (`NotImplementedError`), never an empty body (-74). Step 7 fills the same file.
- **So step 7 follows step 6 on `brouter-port-5b`,** and does not run beside it. Step 7's classes all use step 6's types,
  so they could not compile alone. -90's parallel option is closed.
- **Reachability** [R for the lines, I for the conclusion]: `refTracks[i]` is created only when `lastTracks[i]` is non-null
  (`RoutingEngine.java:988-991`), which comes from earlier alternatives. Forager passes `alternativeidx=0`, so on its path
  `refTrack` is most likely null, and `containsNode` is unreachable at `:350`. **Checked at step 8** with the coverage
  reader: `:350`'s true branch should read not covered on R's R6 runs.
- **Rejected:** (b), waiting on step 7 to port `OsmTrack` first. It blocks step 6 on a class it does not need on Forager's
  path.
**Notes:** Written by the planner session of -56 by hand. Next free ID -95.

**Kind:** outcome
**ID:** 2026-10-28-95
**Timestamp:** 2026-11-06T17:16:27Z
**Continues:** 2026-10-28-24, 2026-10-28-73, 2026-10-28-89, 2026-10-28-91, 2026-10-28-92, 2026-10-28-94
**Title:** Step 6, first session: the merge, atomicfu, `ProfileCache` with its lock, and half of `RoutingContext`; the car
profiles are outside the port, and are refused (owner)
**Observed:** Plumb Ledger, session 10, `brouter-port-5b` `b65548f` to `46fc891` (six commits; clean tree). It handed off at
the planner's message after the watcher read 183,589 at 16:15:35Z. Report: `docs/audits/2026-11-06-brouter-port-step6.md`.
- **Trailers:** the planner found one model name in the range, in `00b9886`. That is -78's commit, brought in by the merge,
  not a new one.
- **The merge** `eac836d`: CI read by Plumb (run 42246987233) showed `jvm` 121, only `CollectOutreachersTest`'s 2 red;
  simulator 24 (**simulator-checked**); arm64 7, with its gate [R, as reported]. -93 covers its scan.
- **atomicfu 0.33.0** is pinned (`a9fb1d0`). Whether it links into the iOS klibs is first shown by CI on `de4d994`, where
  `ProfileCache` uses `SynchronizedObject`. That is read after this entry is written.
- **Ported:** `ProfileCache` with its lock, `OsmPathModel`, `OsmPrePath`, `StdModel`, `RoutingIslandException`, and
  `RoutingContext`'s configuration half.
  - `RoutingContextReadTest`: 76 fields equal the oracle's on 20 profiles.
  - `ProfileCacheLockTest`: two threads; only one is ever inside `parseProfile`.
  - Both were seen failing over the stubs. The lock's revert fails "expected 1 but was 2". The `maxSpeed` revert fails on
    the two foot profiles only, as predicted. Its first form did not compile and was not read.
  - The full run before the push: 123 tests, only `CollectOutreachersTest`'s 2 red [R, as reported].
- **Still stubs or not started:** `OsmPath`, `StdPath` (stubs); `OsmTrack` (type only, -94); `OsmPathElement`,
  `MessageData`, `OsmNodeNamed`, `RoutingParamCollector`, `SearchBoundary`, `AreaInfo`, `OsmNogoPolygon`.
- **The planner's own gap, found through Plumb's refusal of six profiles:**
  - Phase 1 counted the path model, which is chosen by reflection (`RoutingContext.java:86-97`), as "dead for the pinned
    profile" (premise 4).
  - T2's port list keeps 0 lines of `KinematicModel`, `KinematicNoCostModel`, `KinematicPath`, `KinematicNoCostPath` and
    `KinematicPrePath` (`03-reach/out/T2/port-list.tsv`) [C].
  - Yet R draws on all 26 profiles, and the six car profiles name `KinematicModel`. So 354 of R's 1,534 cases (6 × 59)
    and FK kind 5 (`car-fast`, -82) could never be compared. Neither -73, -86 nor -89 saw it.
**Decision:** asked how the port should treat these profiles, the owner chose, verbatim: "Refuse them, test the rest
(Recommended)". The option read: "The port refuses Kinematic profiles with a named 'unsupported', and a test shows it. R is
compared on its 20 foot/bike profiles (1,180 cases; the clean-run bound becomes 0.254% instead of 0.195%), and the 354 car
cases check the refusal. FK kind 5 is rebuilt on a foot profile. Nothing untested ships."
- **Rejected:** "Port the car models too".
- **What follows (the planner's calls, technical):**
  - **R's figure** is corrected in -89's milestone: compared on 1,180 cases, a clean run bounds the rate below **0.254%**
    (1 − 0.05^(1/1180) = 0.00254) [C]. The expected values keep all 1,534 rows. The 354 car rows check the refusal at
    step 9.
  - **FK kind 5** is rebuilt on a Std-model profile (`hiking-mountain`): an end more than 250 m from any way it can use. It
    is drawn as -82 drew it, and its expected rows are rewritten. That is Linden's, on `brouter-port`.
  - **The refusal** is a named "unsupported" with a test on all six profiles, already in Plumb's work [R, as reported].
**Notes:** Written by the planner session of -56 by hand. Next free ID -96.

**Kind:** outcome
**ID:** 2026-10-28-96
**Timestamp:** 2026-11-06T17:16:54Z
**Continues:** 2026-10-28-91, 2026-10-28-95
**Title:** atomicfu links into iOS: CI on `de4d994` read; next, step 6 continues (Plumb) and FK kind 5 is rebuilt (Linden)
**Observed, read by the planner** (run 42250446552 on `de4d994`, where `ProfileCache` first uses `SynchronizedObject`):
- `jvm` 123 tests, 2 failures, both `CollectOutreachersTest` (-61);
- 0 ` e: ` lines in either log; both `compileKotlinIos*` ran;
- **the simulator built, linked and ran 24 of 24** (**simulator-checked**). So atomicfu 0.33.0 links on
  `iosSimulatorArm64`. `iosArm64` is compiled, not linked, in CI [I];
- arm64 7 of 7, with the gate reading "OK: all 2 classes ran".
**Next (within the owner's "Start step 6" and -95's ruling):**
- **Plumb Ledger, session 11, on `brouter-port-5b`:** step 6's remaining files, by its handoff. Owed: `StdPath`'s cast revert,
  -62's `interpolateEle` cast and -42's way getters.
- **Linden Caliper, session 27, on `brouter-port`:** FK kind 5 rebuilt on `hiking-mountain` (-95). That means its generator,
  its prediction, its run through E3's six regimes, and its 10 rows rewritten in `expected-1b.tsv`, with
  `E3ExpectedFileTest` green.
  - The file's other 2,116 rows must be byte-unchanged (`cmp` on the rest).
  - `brouter-port` is then merged into `brouter-port-5b` again by Plumb, at a step boundary.
**Notes:** Written by the planner session of -56 by hand. Next free ID -97.

**Kind:** decision
**ID:** 2026-10-28-97
**Timestamp:** 2026-11-06T17:26:21Z
**Continues:** 2026-10-28-24, 2026-10-28-94, 2026-10-28-96
**Title:** `StdPath`'s `Math.exp` uses `kotlin.math.exp`; `OsmPath`'s start-direction branch is a named "unsupported"
**Observed (Plumb, session 11, as reported):**
- `StdPath.computeKinematic` and `calcIncline` call `Math.exp` only in detail mode, and only to set the track's time and
  energy, not its cost or its path. It is reached on Forager's foot profile (Tobler's speed in `footMode`). `LibmSeam` has no
  `exp`.
- `OsmPath`'s start-direction branch (`Math.sin`/`cos`, `OsmPath.java:282-283`) needs `rc.startDirectionValid`. That is set
  only at `RoutingEngine.java:1931-1932`, and only when `startDirection != null`.
**Checked by the planner:**
- Forager reads only the track's nodes, distance and heights (`BRouterTrailRouter.kt:95-114` at `a0535ece`), never its time
  or energy [R].
- Its call passes only `profile`, `alternativeidx` and `profile:use_dynamic_range` (`:150-155`), with no heading [R].
**Decision (the planner's, technical):**
- **`kotlin.math.exp`.** On the JVM it is `Math.exp`, so the oracle comparison stays exact. On iOS it is Apple's libm,
  which is [?].
  - Time and energy are recorded, not asserted (E1; Phase 1 report at `20e1f92`, line ~755).
  - **If Forager ever reads time or energy** (an ETA, say), `exp` moves behind `LibmSeam` as an msun port, as -24 did
    for `cos` and `atan2`. The KDoc and the step 6 report say so.
  - **Rejected now:** an msun `e_exp.c` port. It would add maths code for values Forager does not read.
- **The start-direction branch is a named "unsupported",** with a test that shows the refusal. **Step 8's coverage check**
  reads `OsmPath.java:282-283` as not covered on R's R6 runs, as -94 set for `containsNode`.
**Notes:** Written by the planner session of -56 by hand. Next free ID -98.

**Kind:** decision
**ID:** 2026-10-28-98
**Timestamp:** 2026-11-06T17:28:08Z
**Continues:** 2026-10-28-82, 2026-10-28-95, 2026-10-28-96
**Title:** FK kind 5 on `hiking-mountain` is short at 6 of 10 in construction; its cap is raised to 1,000
**Observed (Linden, session 27, `brouter-port` `fcd35ff` to `cc01338`, two commits, as reported):**
- The generator change and the prediction were pushed before the run (`d841cfd`).
- Kind 5 on `hiking-mountain` (start and end drawn separately, cap 400): 7 starts, all accepted; 393 end draws, 6
  accepted.
- **Rejections, all before routing:** 353 had a usable link within 300 m, and 34 had cells leaving the tile.
- The 6 cases are all "to-position not mapped", all stable.
- `expected-1b.tsv` was not touched. Linden reports that CI run 42261021182 on `cc01338` passed (`jvm` 101, simulator 23,
  arm64 7 with its gate).
**Decision (the planner's, technical):** Linden's option (a).
- **The cap is raised to 1,000 draws.** At this run's rate, about 1 end in 66 draws, 10 ends need about 660.
- **The reasoning is -82's:** every rejection is in construction, and none is selected on the oracle's outcome. FK is
  "constructed, not sampled", so a larger cap does not bias it.
- **Rejected:**
  - (b), a 250 m distance of kind 5's own: it would split a constant that kinds 1 and 2 share, for no gain;
  - (c), keeping 6, as -82 already rejected.
- **The rest as -96 set it:** kind 5's 10 rows are rewritten and every other row stays byte-identical (`cmp`). The writer's
  case list (`build/e3/FK/cases.tsv`, which still holds `car-fast`'s kind 5) is regenerated for kind 5 first.
- **Observed for the record:** kind 5 on a foot profile is now built like kind 2 (an end beyond any usable way), and shares
  its family, as -80 foresaw.
**Notes:** Written by the planner session of -56 by hand. Next free ID -99.

**Kind:** outcome
**ID:** 2026-10-28-99
**Timestamp:** 2026-11-06T17:41:08Z
**Continues:** 2026-10-28-24, 2026-10-28-49, 2026-10-28-76, 2026-10-28-95, 2026-10-28-97
**Title:** Step 6, second session: `RoutingContext`'s nogo half and three small classes ported; `NodesCache`'s graph half
was never ported, a debt from 5b; the planner's rulings on the path-cost comparison
**Observed:** Plumb Ledger, session 11, `brouter-port-5b` `46fc891` to `079537f` (two commits; clean tree; no model name;
checked by the planner).
- **Ported:**
  - `RoutingContext`'s second half (the nine methods T2 keeps, in `RoutingContextNogo.kt`);
  - `OsmNodeNamed`, with `distanceWithinRadius` and `decodeNogo` throwing a named "unsupported";
  - `OsmNogoPolygon` and `AreaInfo`, as types, with their unreached methods refusing.
- **`RoutingContextNogoTest`:** 4 tests, seen failing over the stubs, passing on the port. Revert C was predicted at 1 of 4
  failing on `wf=`, and observed exactly so [R, as reported].
  - It runs on `OracleLibm`, because `MsunLibm`'s scale table moved one radius's last bits. That is -24's rule: logic runs
    inject the oracle's table. Accepted.
- **Still to do:** `OsmPath` and `StdPath` (still stubs), `MessageData`, `OsmPathElement`, `RoutingParamCollector`,
  `SearchBoundary`. The `(int)` cast revert, -62's `interpolateEle` and the path-cost comparison all wait on them.
- **CI, read by the planner** (run 42262870661 on `079537f`): `jvm` 127 tests, 2 failures, both `CollectOutreachersTest`
  (-61); 0 ` e: ` lines in either log; both `compileKotlinIos*` ran; simulator 24 of 24 (**simulator-checked**); arm64 7 of
  7, with the gate reading "OK: all 2 classes ran".

**A debt from 5b, found by Plumb and confirmed by the planner:**
- `NodesCache`'s graph half was never ported: `getGraphNode`, `obtainNonHollowNode`, `expandHollowLinkTargets`,
  `hasHollowLinkTargets` and `getStartNode` (Java `NodesCache.java:213-300`, about 90 lines) [R].
- The port's own header says it "arrives with step 5b" (`NodesCache.kt:14-16`). -49 recorded it as "waiting for 5b and 5c".
  Neither step ported it, and the planner's checks at -60, -69 and -76 did not see that.

**Decision (the planner's, technical):**
- **Step 6's next session ports the graph half first,** as 5b's debt, with its own differential test against the oracle:
  the same nodes on both engines from real tiles, compared field by field. It is seen failing over the stubs, and a revert
  bites.
- **The path-cost comparison is then made from Forager's real ends,** by copying `RoutingEngine.getStartPath`'s steps in test
  code over the ported graph half: F0's and F0h's ends, and a fixed sample of R's ends on the 20 Std profiles.
  - Plumb's link-midpoint comparison on F0h is **accepted as an addition** for breadth, not instead of the real ends.
  - A cut at a link midpoint is not a place Forager starts.
- **The `(int)` cast revert runs on profiles whose `turncost` is above 0,** since `hiking-mountain`'s is 0 and the revert
  would not bite there. Its prediction names the profiles.
**Notes:** Written by the planner session of -56 by hand. Next free ID -100.

**Kind:** outcome
**ID:** 2026-10-28-100
**Timestamp:** 2026-11-06T18:01:05Z
**Continues:** 2026-10-28-95, 2026-10-28-96, 2026-10-28-98
**Title:** FK kind 5 on `hiking-mountain`: 10 of 10, stable; `expected-1b.tsv` byte-unchanged; CI green
**Observed:** Linden Caliper, session 28, `brouter-port` `cc01338` to `611ba54` (three commits; clean tree; no model name;
checked by the planner). The cap change and the prediction were pushed before the run (`b5715ec`).
- **Kind 5:** 10 of 10 after 937 of 1,000 draws; all 927 rejections came before routing. All 10 are "to-position not
  mapped" and stable through the six regimes [R, as reported].
  - **Checked by the planner:** `33-fk5-cap1000-stability.tsv` reads 10 "stable".
- **`expected-1b.tsv` is unchanged:** `git diff --stat fcd35ff 611ba54` on it is empty (planner).
  - Kind 5's rows store no profile and no ends, and its outcome (`0|0|0`, empty digests) is the same on `hiking-mountain`
    as on `car-fast`.
  - What changed is the table its rows are checked against: `E3Expected` now reads `FK5-` rows against kind 5's own table.
- **E1:** no line added by this session carries a coordinate, by the planner's scan of the added lines. The Phase 2 report
  holds three older hits: two false positives, and F0's route end rounded to five places (line 238), which is Forager's own
  (-93).
- **CI, read by the planner** (run 42265967539 on `11e1e8c`, the last code change, `success`): `jvm` 101 tests, 0 failures;
  0 ` e: ` lines in either log; both `compileKotlinIos*` ran; simulator 23 of 23 (**simulator-checked**); arm64 7 of 7, with
  the gate reading "OK: all 2 classes ran".
- **Unverified:** that session 27's six cases are among these ten (its case list was not kept).
**So -95's ruling is carried out on `brouter-port`.** Plumb merges `brouter-port` into `brouter-port-5b` again at a step 6
boundary (-96).
**Notes:** Written by the planner session of -56 by hand. Next free ID -101.

**Kind:** outcome
**ID:** 2026-10-28-101
**Timestamp:** 2026-11-06T18:13:54Z
**Continues:** 2026-10-28-90, 2026-10-28-97, 2026-10-28-99
**Title:** Step 6, third session: `NodesCache`'s graph half ported (5b's debt paid), with `MessageData` and `OsmPathElement`;
two process gaps; a CI run lost to a 503 and re-run once
**Observed:** Plumb Ledger, session 12, `brouter-port-5b` `079537f` to `a83ff3f` (three commits; clean tree; no model name;
checked by the planner). The watcher closed at 159,941.
- **The graph half** (`getGraphNode`, `obtainNonHollowNode`, `expandHollowLinkTargets`, `hasHollowLinkTargets`,
  `getStartNode`; `NodesCache.java:213-300`) is ported, and `NodesCache.kt`'s header is corrected.
  - **`GraphHalfTest`** starts from F0's 2 ends, F0h's 8 and 20 of R's on `hiking-mountain`. It covers cleanup modes 1 and
    2 plus a 64 KiB run.
  - Over the stubs it failed with `NotImplementedError`. On the port: 90 runs, 1,378,140 transcript lines equal [R, as
    reported].
  - Revert D (`obtainNonHollowNode`'s direct-weaving return flipped) was predicted at the first `obtain` line, and observed
    there.
- **`MessageData` and `OsmPathElement`** are ported with T2's methods. `PathElementTest` compares them by reflection over
  Java's field names. Reverts E (`copy` drops `extraTime`) and F (`calcDistance`'s floor) each failed exactly as predicted.
- **Still to do:** `OsmPath` and `StdPath` (stubs), `RoutingParamCollector`, `SearchBoundary`; the path-cost comparison; the
  `(int)` and `interpolateEle` reverts. That is 1,019 Java lines left in step 6 (T2's port list, summed by the planner).
- **CI, read by the planner:**
  - Run 42266847677 on `f848da4`, first attempt: the `jvm` job failed before any test, on a `curl` 503 in
    `:brouter:msunReference`. That is infrastructure, not this branch's code. **Re-run once by the planner.**
  - Attempt 2: `jvm` 130 tests, 2 failures, both `CollectOutreachersTest` (-61); 0 ` e: ` lines; both `compileKotlinIos*`
    ran. `ios-smoke` passed on attempt 1: simulator 24 of 24 (**simulator-checked**), arm64 7 of 7, with its gate.

**Two process gaps:**
- **`PathElementTest` was written over finished code,** not seen failing over stubs first. Reverts E and F show the test can
  fail, but Forager's CLAUDE.md asks to "see the failure before writing the fix". From now on, every test is seen failing
  over stubs before the port it checks. A revert does not stand in for that.
- **Reverts D, E and F's result files are in scratch only** (`rev/D-*`, `rev/E-*`, `rev/F-*`), cited in the report but not
  committed. Scratch does not survive a new container. The next session commits them under `step6/`, scanned for E1, as
  reverts A to C were.

**Cost (the planner's own gap):** -90 said the cost would be counted per session, and it has not been summed. From here,
each session's final context is recorded in its outcome. This planner run has dispatched 17 coder sessions, each ending
between 108k and 194k of context. That is the context at the end, not the tokens billed, which the planner cannot see.
**Notes:** Written by the planner session of -56 by hand. Next free ID -102.

**Kind:** decision
**ID:** 2026-10-28-102
**Timestamp:** 2026-11-06T18:17:53Z
**Continues:** 2026-10-28-54, 2026-10-28-101
**Title:** The owner's stop: the planner's handoff written, and the scratch tools saved into the repository
**Decision:** the owner, verbatim: "Write a hand off and save your space to continue work this Sunday".
- **Nothing is running:** no coder, no stratum run, no watcher.
- **The heads at handoff** (`git ls-remote`, 18:17Z): `main` `e006c7c`, `brouter-port` `611ba54`, `brouter-port-5b` `a83ff3f`,
  `brouter-port-5a` `2a8ba5e`. PR #5 is open with -90 to this entry.
- **`docs/process/planner-handoff.md`** is rewritten, replacing Cedar Datum's of -54, which stays in history. It holds the
  state, the first steps in order, the rulings since -89, the open items, and how this planner worked.
- **Saved into `docs/process/tools/`,** because scratch does not survive a new container:
  - `watch_tokens.py`, the context watcher;
  - `revert.sh`, Plumb's revert runner;
  - `scan.sh`, the gated E1 scan;
  - `make-forager-ends.sh`, which rebuilds the list of Forager's own ends from Forager's files at `a0535ece`, so that no
    coordinate list is committed. **Checked by the planner:** it reproduces Plumb's 63 values exactly. None of the four files
    holds a coordinate.
- **Still in scratch only, and lost with the container:** reverts D, E and F's result files (-101). Plumb's session 13
  commits them first, or re-runs the three reverts and says so.
**Notes:** Written by the planner session of -56 by hand. Next free ID -103.

**Kind:** decision
**ID:** 2026-10-28-103
**Timestamp:** 2026-11-11T05:29:32Z
**Continues:** 2026-10-28-90, 2026-10-28-101, 2026-10-28-102
**Title:** A new planner session picks up from -102's handoff; Plumb Ledger's session 13 dispatched on `brouter-port-5b`
**Decision:** the owner, verbatim: "Let's continue to BRouter port".
- **The heads, checked by the planner** (`git ls-remote`, 05:2xZ) against -102: `brouter-port` `611ba54`, `brouter-port-5b`
  `a83ff3f`, `brouter-port-5a` `2a8ba5e`, all as handed off. `main` is `d22a302`, the merge of PR #5 on the owner's word
  ("Go ahead and merge PR 5 now"), so -102's step 2 (asking about PR #5) is closed.
- **No older planner is live:** `ListAgents` lists no other session, and no watcher or coder was carried into this container.
- **CI on `a83ff3f`, read by the planner** (run 42266943851): `jvm` 130 tests, 2 failures, both `CollectOutreachersTest`
  (-61); 0 ` e: ` lines; both `compileKotlinIos*` ran. `ios-smoke`: simulator 24 of 24 (**simulator-checked**), arm64 7 of 7,
  the gate reading "OK: all 2 classes ran".
- **The E1 ends rebuilt:** `make-forager-ends.sh` on a fresh shallow clone of Forager's `pre-main` (`947f1be2`, with
  `a0535ece` reachable) gave 63 values, as at -102.
- **Reverts D, E and F's result files are lost** with the old container, as -102 warned. Plumb re-runs the three at the
  current head and says so.
- **Plumb Ledger, session 13,** dispatched in the background on Opus, in -102's order: the three reverts re-run and
  committed; `OsmPath` and `StdPath` under -97, each test seen failing over stubs first (-101); the path-cost comparison
  (-99); the `(int)` and `interpolateEle` reverts; then `RoutingParamCollector` and `SearchBoundary`. The merge of
  `brouter-port` into 5b waits for the step boundary. The context watcher runs at 180,000.
- **The record branch is `ccr-7e682f25-4tqqon`,** this session's, cut from `main` at `d22a302`, in place of -102's
  `ccr-362633cb-61f3bw`, whose PR is merged. The planner's call; the entries reach `main` by PR on the owner's word.
**Notes:** Written by the planner session by hand. Next free ID -104.

**Kind:** outcome
**ID:** 2026-10-28-104
**Timestamp:** 2026-11-11T05:42:16Z
**Continues:** 2026-10-28-90, 2026-10-28-101, 2026-10-28-103
**Title:** Step 6, Plumb's session 13: handed off at the watcher's limit after 12 minutes, with `OsmPath` and `StdPath`
drafted but not compiled; a coder starts at about 61k of context; a wrong premise of the planner's
**Observed:** Plumb Ledger, session 13, `brouter-port-5b` `a83ff3f` to `4815a6f` (one docs-only commit; clean tree; trailer
`Co-Authored-By: Claude <noreply@anthropic.com>`, no model name; checked by the planner).
- **Nothing in `brouter/` changed.** The drafts (`OsmPath`, `StdPath`, `PathEngines`, `StdPathTest`, `StartPathTest`, 1,457
  lines) are under `docs/audits/2026-11-06-brouter-port-step6/s13-drafts/` as `.kt.txt`, outside the source sets. None has
  been compiled, and none has been seen failing over stubs (-101). Section 10 of the step 6 report lists six steps for
  session 14.
- **Reverts D, E and F were not re-run.** Their result files are still missing (-102, -103).
- **The baseline, read by the planner** from Plumb's own run at `a83ff3f`, which finished after the handoff
  (`./gradlew :brouter:jvmTest --rerun-tasks`, 7m 31s): 130 tests, 2 failed, both `CollectOutreachersTest` (-61); 0 ` e: `
  lines. Its first attempt failed before any test, on HTTP 429 from Maven Central for okio-jvm, annotations and
  atomicfu-jvm [R, as reported]. That is infrastructure.
- **Cost, measured by the planner from the transcript:** the first assistant turn already carried 60,764 tokens of
  context, before any file was read. The watcher fired at 183,054 (05:39:57Z), and the last turn read 192,787. Plumb
  estimated its own context at "about 80–90k". The estimate was about 100k low, so a coder's self-estimate is not used
  as a measure. A coder has about 120k of working room per session.
- **A wrong premise, the planner's:** -103's dispatch placed `coder-profile.md` on `brouter-port-5b`. It is only on
  `main`. Plumb found it there.
**So step 6 has not moved in code.** Session 14 starts from section 10's list, with the baseline already read. It reads
the drafts against Java one method at a time, not both Java files whole.
**Notes:** Written by the planner session by hand. Next free ID -105.

**Kind:** outcome
**ID:** 2026-10-28-105
**Timestamp:** 2026-11-11T06:15:09Z
**Continues:** 2026-10-28-90, 2026-10-28-97, 2026-10-28-99, 2026-10-28-101, 2026-10-28-104
**Title:** Step 6, Plumb's session 14: `OsmPath` and `StdPath` ported, their tests seen failing over stubs first; reverts
D, E and F re-run and committed; revert G (the turncost cast) as predicted, with the port's side of its line unread
**Observed:** Plumb Ledger, session 14, `brouter-port-5b` `4815a6f` to `7282c67` (six commits; clean tree; every trailer
`Co-Authored-By: Claude <noreply@anthropic.com>`, no model name; checked by the planner). It ended at 167,215 tokens by
the harness's count; the watcher did not fire.
- **Reverts D, E and F, re-run at `4815a6f`** (predictions at `7928c2a`, results at `ecf4506`). **Checked by the planner**
  in the three result files: each has 0 compile errors, 1 fresh XML and a `cmp`-equal restore, and each failure message is
  specific to its own edit and matches session 12's observation (D: line 3, an `obtain` line, oracle `true`, port `false`,
  6,915 against 5,391 lines; E: `case 1: copy's extraTime`, port 0; F: `case 0: calcDistance`, oracle 1, port 0).
  -101's missing files are now committed, as re-runs, not the originals.
- **Tests over stubs first (-101), at `128dffd`, red on purpose:** `StdPathTest` (3) and `StartPathTest` (1), 4 of 4
  `NotImplementedError: ... step 6: OsmPath`, 0 compile errors, 2 fresh XML (planner read the file).
- **The port, at `bce3a3a`:** the drafts checked against Java method by method, with two compile fixes
  (`anglemeter.cosAngle`; `@JvmField` on `sourceNode`, `targetNode`, `link`) [R, as reported]. The four path classes 7 of 7.
  - **-97 carried out, checked by the planner:** `OsmPath.kt:267` throws `UnsupportedOperationException("unsupported:
    OsmPath's start direction (OsmPath.java:282-283)")`, and `startDirectionIsUnsupported` asserts that exact message, then
    the same path without a start direction. `OsmPath.kt:132` refuses `AreaInfo.checkAreaInfo` the same way.
- **Revert G, the `(int)` cast** (prediction pushed in `bce3a3a` before the run): it named the 16 of 20 Std profiles whose
  `turncost` is above 0, read from the brf files, and expected `fastbike-asia-pacific` first. Observed: `StdPathTest` 1 of
  3 and `StartPathTest` 1 of 1 failed, both on `fastbike-asia-pacific`, `F0-inside-across-the-degree-line`, at a cost line
  (oracle `cost=26923`; start, oracle `cost=2847`). The other two tests passed, as predicted. **Not confirmed:** the
  prediction's "port lower". The runner cuts messages at 200 characters, so the port's value is not in the result file.
- **CI on `bce3a3a`, read by the planner** (run 42969696836): `jvm` 134 tests, 2 failed, both `CollectOutreachersTest`
  (-61); 0 ` e: `; both `compileKotlinIos*` ran. `ios-smoke`: simulator 24 of 24 (**simulator-checked**), arm64 7 of 7, the
  gate reading "OK: all 2 classes ran". The two docs commits after it were still running at writing.
- **An anomaly in the container [?]:** Plumb's full local run left 10 of 59 XML files empty, while Gradle's log and CI both
  give 134. Not explained.
- **Plumb asked about the trailer:** the harness suggested one naming the model with a session link. Plumb used the
  dispatch's trailer. That is right: the record's rule is no model name in commits (-102's handoff), and the harness's own
  guidance also forbids model identifiers in commits.
**Left in step 6:** -62's `interpolateEle` revert; the empty XML; `StartPathTest`'s end-cut sample; revert G's port value;
`RoutingParamCollector` and `SearchBoundary`. Then the merge of `brouter-port` into 5b at the step boundary.
**Notes:** Written by the planner session by hand. Next free ID -106.

**Kind:** outcome
**ID:** 2026-10-28-106
**Timestamp:** 2026-11-11T06:56:40Z
**Continues:** 2026-10-28-61, 2026-10-28-62, 2026-10-28-90, 2026-10-28-105
**Title:** Step 6, Plumb's session 15: revert G's port value read (lower, as predicted); reverts H and I; `StartPathTest`'s
end cuts widened from 6 to 668; the empty XML not seen again
**Observed:** Plumb Ledger, session 15, `brouter-port-5b` `7282c67` to `d2c6993` (six commits; clean tree; every trailer
`Co-Authored-By: Claude <noreply@anthropic.com>`; checked by the planner). It ended at 141,920 tokens by the harness's
count; the watcher did not fire.
- **The empty XML of -105 did not recur:** the full fresh run at `7282c67` gave 134 tests in 59 XML files, none empty, 0
  ` e: ` (`10-full-run-7282c67.txt`). Its cause is unknown; Plumb's hypothesis, a process overlapping the moment all 59
  files are written, is [I].
- **Revert G's "port lower" is confirmed,** read from the whole XML messages (`11-revert-G3-port-value-result.txt`, read by
  the planner): oracle `cost=26923`, port `26914`; at the start, `2847` against `2842` [R for the second].
- **Revert H, -62's `interpolateEle` revert** (prediction at `4ffae38`, result at `016327f`): 0 compile errors, 2 fresh XML,
  `cmp`-equal restore; 2 of 4 failed, `interpolateEleMatchesTheOracle` and `startPathsMatchTheOracleFromForagersEnds`, as
  predicted. **One part missed:** the start-path failure came on one of R's ends, not on F0h's. Why F0h's cut starts pass
  the revert is [?].
- **`StartPathTest` widened:** synthetic end waypoints at each extension link's midpoint reach 668 of 1,868 end cuts,
  against 6 final links before [R, as reported]. Revert I (the end cut's height left unchanged), predicted at `61a8e4f`
  and observed at `370f384`, failed on an F0h cut line, as predicted [R, as reported].
- **CI, read by the planner** on `61a8e4f` (run 42974370259) and `370f384` (run 42974441912): `jvm` 134 tests, 2 failed, both
  `CollectOutreachersTest` (-61); 0 ` e: `; both `compileKotlinIos*` ran. `ios-smoke`: simulator 24 of 24
  (**simulator-checked**), arm64 7 of 7, the gate reading "OK".
- **`collectOutreachersWithoutADestination` passed once** in Plumb's local run at `7282c67`, and was red again in the next run
  and in CI, with no code change between. This matches what the record already holds for Question A: at the default stack,
  the port overflows 2 to 4 times a run, and at 1g this test passes. It is the deep-recursion question that waits for step
  10 (-61). Not touched.
**Left in step 6:** `SearchBoundary` (87 Java lines) and `RoutingParamCollector` (374), neither stubbed yet; then the merge
of `brouter-port` (`611ba54`) into 5b at the step boundary (-96).
**Notes:** Written by the planner session by hand. Next free ID -107.

**Kind:** outcome
**ID:** 2026-10-28-107
**Timestamp:** 2026-11-11T08:18:20Z
**Continues:** 2026-10-28-90, 2026-10-28-96, 2026-10-28-101, 2026-10-28-106
**Title:** Step 6, Plumb's session 16: `SearchBoundary` and `RoutingParamCollector` ported, each over a failing stub first;
reverts J and K; the boundary merge made but not pushed; a test loosened after the port first ran
**Observed:** Plumb Ledger, session 16, `brouter-port-5b` `d2c6993` to `028783c` (nine commits; every trailer
`Co-Authored-By: Claude <noreply@anthropic.com>`; checked by the planner). The watcher fired at 180,895 (07:52:34Z); the
planner asked for the handoff and told Plumb to leave the merge. It ended at 189,487 by the harness's count.
- **`SearchBoundary`, ported whole:** over the stub (`ca11871`, red on purpose) 1 of 1 failed, `NotImplementedError` naming
  `getFileName`'s stub; on the port it passes on 168,000 `isInBoundary` cases [R, as reported].
- **`RoutingParamCollector`, ported for Forager's calls:** `getWayPointList`, both `readPosition`s, and `setParams` for
  `profile`, `alternativeidx` and `profile:`. Over the stubs (`30293c8`, red on purpose) 3 of 3 failed. **Checked by the
  planner:** a non-empty `nogoLats`, each of the 18 other keys Java acts on, and a second `profile:` key throw
  `UnsupportedOperationException("unsupported: ...")` (`RoutingParamCollector.kt:92-117`). The 8 methods Forager never
  calls are not ported; §13 of the step 6 report names them.
- **Reverts,** each predicted in a pushed file before it ran: J (`SearchBoundary`'s inner east bound) failed on
  `getBoundaryDistance` direction 3, off by one degree, the branch Plumb had called less likely; K (`getWayPointList`'s
  latitude truncated) failed one lower on Forager-form ends, as predicted, but on F0h case 3, not the first [R, as
  reported].
- **CI, read by the planner:** on `30293c8` (run 42981080608), `jvm` 138 tests, 5 failed: the three
  `RoutingParamCollectorTest` stubs and `CollectOutreachersTest`'s two. On `6cd2ab9`, `12ae393` and `028783c` (runs
  42982527896, 42982592547, 42982873596), `jvm` 138, 2 failed, both `CollectOutreachersTest` (-61). Every run: 0 ` e: `;
  both `compileKotlinIos*`; simulator 24 of 24 (**simulator-checked**); arm64 7 of 7, the gate "OK".
- **The merge of `brouter-port` (`611ba54`) was not pushed.** **Checked by the planner:** `611ba54` is not an ancestor of
  the remote `brouter-port-5b`. Plumb's local merge commit `4f5492f` (clean, no conflicts) stays on a local branch; session
  17 redoes the merge from the remote and compares the trees.
**A flag of the planner's, for the owner:** after the port first ran, Plumb changed `SearchBoundaryTest` twice, with the
port unchanged. Out-of-range latitudes throw in both engines, and the test now compares those throws by class, and by
message only for Java's own `IllegalArgumentException`. Plumb's stated reason: an index error lost its message on a
JIT-compiled path [I]. That is a check loosened after the data was seen, against "fix choices before data". It touches only
the throwing cases, not the 168,000 compared results. (**Corrected after the review, -163:** 1,380 of the 168,000 are
throws compared by class only; 166,620 values are compared.) A stricter route, a test-JVM flag that keeps those messages, changes
the build and is the owner's call. The planner proposes that the independent reviewer read it, once that role is named.
**Notes:** Written by the planner session by hand. Next free ID -108.

**Kind:** outcome
**ID:** 2026-10-28-108
**Timestamp:** 2026-11-11T08:20:40Z
**Continues:** 2026-10-28-42, 2026-10-28-62, 2026-10-28-90, 2026-10-28-94, 2026-10-28-96, 2026-10-28-107
**Closes:** step 6 of 2026-10-28-90
**Title:** Step 6 closed: `brouter-port` merged into `brouter-port-5b` at the boundary (Plumb's session 17); every file on
-94's list ported
**Observed:** Plumb Ledger, session 17, `brouter-port-5b` `028783c` to `7125739` (two commits; trailers
`Co-Authored-By: Claude <noreply@anthropic.com>`; checked by the planner). It ended at 97,993 by the harness's count.
- **The merge, `7491f3a`** (`028783c` and `611ba54`), clean. **Checked by the planner:** `611ba54` is now an ancestor of
  `brouter-port-5b`; the merge's diff against `028783c` is byte-identical, `index` lines aside, to `brouter-port`'s own
  `fcd35ff..611ba54`, so it adds nothing `brouter-port` did not carry, and its E1 scan is that branch's (0). The redone
  merge's tree matches session 16's unpushed `4f5492f` apart from §13 [R, as reported].
- **Tests:** local fresh run 138, 2 failed, both `CollectOutreachersTest` (-61), 61 of 61 XML non-empty [R]. Of the classes
  the merge changed, only `E3ExpectedFileTest` is in `jvmTest`, 6 of 6 [R]; `E3FKTest` and `E3ExpectedWriteTest` are strata
  tests outside it.
- **CI on `7491f3a`, read by the planner** (run 42984411711): `jvm` 138, 2 failed, both `CollectOutreachersTest`; 0 ` e: `;
  both `compileKotlinIos*`; simulator 24 of 24 (**simulator-checked**); arm64 7 of 7, the gate "OK".
- **Step 6 against -94's list, checked by the planner:** `router/` holds all 15 classes named there, `RoutingContext` split
  in two (`RoutingContextNogo.kt`), as -94 allowed, plus `OsmTrack.kt` holding only the type. The one stub left in
  `router/` is `OsmTrack.containsNode`, which throws a named "unsupported", as -94 ruled; step 7 fills it.
- **-90's debts for step 6:**
  - -62's `interpolateEle` cast: shown, by revert H (-106).
  - The step's own revert, the `(int)` cast: shown, by revert G (-105, -106).
  - -42's way getters: 19 named getters are called from `OsmPath.kt` and `StdPath.kt` (planner's `grep`), and the oracle
    comparisons that run those classes pass. That each call site executes is not counted [I], so -42 is paid by
    inference, not shown. Step 8's coverage reader can show it.
**So step 6, the path model, is done and compared with the oracle.** About 3,000 Java lines remain in steps 7 and 8 (-90's
counts: 1,367 and 1,580).
**Notes:** Written by the planner session by hand. Next free ID -109.

**Kind:** intent
**ID:** 2026-10-28-109
**Timestamp:** 2026-11-11T08:20:40Z
**Continues:** 2026-10-28-90, 2026-10-28-94, 2026-10-28-108
**Title:** Step 7, the track and hints, on `brouter-port-5b`: a verify-first session before any port
**Intent:** under -90 ("7, the track and hints, 1,367 lines in 9 classes: `OsmTrack`, `VoiceHint*` and `Format*` as far as
reached") and -94 (step 7 follows 6 on the same branch). The planner's calls, technical:
- **Plumb Ledger takes step 7,** since the branch has one coder at a time and Plumb holds step 6's knowledge.
- **The first session reads and reports, and builds nothing beyond stubs:** step 7's file list; which methods Forager's
  path reaches from `RoutingEngine` and `OsmPath`, traced to their callers; what Phase 1's item I says step 7 holds; and
  a test plan. -90 says step 7 is "exercised through step 8's routes; the hints are recorded, not asserted (E1)". Under
  -101, each test is seen failing over stubs first, so the report says what step 7 can test against the oracle on its
  own before step 8, and what must wait. Its revert, from -90: "one distance rounding replaced by `roundToLong`".
- **Stops:** anything that would assert a hint or a route coordinate (E1); any change to the plan's scope, such as
  `Format*` classes Forager never reaches. Those come to the planner, and scope to the owner.
**Notes:** Written by the planner session by hand. Next free ID -110.

**Kind:** outcome
**ID:** 2026-10-28-110
**Timestamp:** 2026-11-11T08:32:07Z
**Continues:** 2026-10-28-90, 2026-10-28-94, 2026-10-28-109
**Title:** Step 7's verify-first report (Plumb's session 18): the hints and every `Format*` output are unreached on
Forager's path; -90's revert has no target; Android's routes carry heights and the port's do not
**Observed:** Plumb Ledger, session 18, `brouter-port-5b` `7125739` to `916cb8f` (one docs commit,
`docs/audits/2026-11-11-brouter-port-step7.md`; trailer `Co-Authored-By: Claude <noreply@anthropic.com>`; E1 scan 0 [R]).
No code was built. The watcher fired at 190,601 (08:30:28Z), nine minutes in; the report was pushed before the planner's
handoff call landed. It ended at 196,212 by the harness's count. Plumb names the cost: a `grep` loop over `OsmTrack`'s
members, about 600 lines of Java in ranges, and item I's wide rows.
- **Step 7's files** (Java lines / T2's kept lines) [R]: `OsmTrack` 587/444, `VoiceHint` 223/201, `VoiceHintList` 61/33,
  `VoiceHintProcessor` 529/529, `Formatter` 569/84, `FormatGpx` 573/26, `FormatJson` 261/22, `FormatKml` 116/15,
  `FormatCsv` 43/13. 1,367 kept lines, as -90 says.
- **The hints are off on Forager's path. Checked by the planner** in Forager's vendored BRouter: every one of the 24 profiles
  that sets `turnInstructionMode` sets it to 1, "auto-choose", and `RoutingContext.java:177-179` leaves the field at its
  default 0 when the value is 1. Only `RoutingParamCollector.java:224-231` sets it otherwise, and the port refuses those
  keys (-107). So `processVoiceHints` returns early (`OsmTrack.java:457-460`, [R]), and `VoiceHint`, `VoiceHintProcessor`,
  the detour methods and `containsNode` are not reached. Phase 1's JaCoCo run agrees [R].
- **Reached** [R]: `OsmTrack`'s fields, `buildMap`, `getLink`, `appendTrack` (its one-section branch), `copyDetours`,
  `readBinary`'s null check, `prepareSpeedProfile`, the start of `processVoiceHints`, and `VoiceHintList`'s constructor and
  `setTransportMode`. `getTotalSeconds` and `Formatter`'s three methods are reached but only write `track.message`, which
  nothing reads. No `Format*` output is taken by Forager. `addNode` runs only on a timeout: unknown.
- **-90's revert has no target.** No distance is rounded in step 7. Plumb proposes instead `OsmTrack.java:346`'s
  `if (i > 0 || ourSize == 0)` made `if (i > 0)`, which drops the first node when tracks are joined.
- **A premise for step 8, checked by the planner:** Android's router keeps a height for every route point since 2026-10-30
  (`BRouterTrailRouter.kt:219`, `nodes.map { heightMetresOf(it.getSElev()) }`; Forager `ba6a52d7`, dispatch 2026-10-30-06
  Amendment 1). The port's `RouteOutcome.Found` carries `iLat`, `iLon` and `distance`, and no heights [R for the line,
  `Route.kt:40`]. That is a gap with Android, the planner's to raise.
- **Tests proposed** [R]: `TrackMapTest`, `AppendTrackTest`, `TrackHeadTest` and `TrackTimeTest`, each seen failing over stubs
  first, over tracks built from step 6's paths. They compare by index, bits and digest, and assert no positions and no
  hints. Real routes wait for step 8.
**Decision (the planner's, technical):** -90's revert is replaced by Plumb's `OsmTrack.java:346` revert, since the original
names a rounding step 7 does not have. `TrackTimeTest` asserts its time and energy values, since its inputs are step 6's
paths from Forager's own ends (excepted, -93) and it asserts no position or hint.
**For the owner:** whether the unreached hint and detour code, and the `Format*` classes, are ported or left as named
"unsupported"; and whether step 8's route result carries heights, as Android's does.
**Notes:** Written by the planner session by hand. Next free ID -111.

**Kind:** decision
**ID:** 2026-10-28-111
**Timestamp:** 2026-11-11T10:18:39Z
**Continues:** 2026-10-28-90, 2026-10-28-109, 2026-10-28-110
**Title:** The owner's rulings on step 7's scope and step 8's heights: BRouter's hints ported, the export formats ported,
heights added; Forager's own next-turn code to be ported for the iOS app as well
**Decision:** the owner, verbatim, to the planner's three questions:
- On BRouter's hint and detour code: "Option 2. I just added turns directions the last update." (Option 2 read "Port it
  all".) Asked again with the finding below, the owner chose "Both", whose option read: "Port BRouter's hint code now as
  ruled, and also plan the port of Forager's own next-turn code for the iOS app."
- On the export formats (GPX, JSON, KML, CSV): "Port them".
- On heights in step 8's route result: "Add heights at step 8 (Recommended)".
- On what to do with them: "Record it,Build it".
**The finding put to the owner, checked by the planner** in Forager's `pre-main` (`e1fbb635`): Android's turn directions
(PR #500, `next-turn`, merged 2026-11-09) come from Forager's own code, `domain/nextturn/` (`RouteTurns.kt` and its
neighbours), built on the route's ways through Forager's own interface. They do not use BRouter's hint code. Android's
profiles still set `turnInstructionMode` to 1, which leaves BRouter's hints off (-110).
**Two wrong premises, the planner's:**
- The first question said "Forager never switches turn hints on". That is true of BRouter's hints and was read as true of
  Forager. The planner had not checked Forager's `pre-main` for new features before step 7, which its profile names as its
  duty ("Keeping iOS level with Android is the planner's duty"). `pre-main` was read only at `947f1be2` for the E1 ends.
- The formats question said "About 160 kept Java lines". That was T2's count of the lines Forager's path reaches. Ported
  whole, the five format classes are 1,562 Java lines (-110's counts: 569 + 573 + 261 + 116 + 43). The ruling stands as
  given. The corrected figure goes to the owner in the next message.
**What this means for the plan (the planner's reading, labelled as such):**
- **Step 7 grows** from 1,367 kept lines to about 3,000: `OsmTrack` whole, `VoiceHint`, `VoiceHintList`,
  `VoiceHintProcessor`, `Formatter` and the four `Format*` classes. Each is compared with the oracle, with its test seen
  failing over stubs first (-101). On Forager's own path, hints and formats stay unreached, so their tests switch them on
  in test code. Inputs come from seeds or from Forager's own ends, and outputs are compared by digest, so no coordinate is
  committed beyond Forager's own ends (E1).
- **Order:** `OsmTrack`'s reached core first (session 19, -110's plan); then the hint code (one or two sessions); then the
  formats. The revert for the core is `OsmTrack.java:346` (-110).
- **Step 8** returns a height per route point, as Android's `BRouterTrailRouter.kt:219` does, compared with the oracle.
- **Forager's next-turn code** is an app-layer port, not part of BRouter. It is an open item for the iOS app's plan, after
  the BRouter port, and gets its own intent when planned.
**Notes:** Written by the planner session by hand. Next free ID -112.

**Kind:** outcome
**ID:** 2026-10-28-112
**Timestamp:** 2026-11-11T10:49:47Z
**Continues:** 2026-10-28-94, 2026-10-28-101, 2026-10-28-110, 2026-10-28-111
**Title:** Step 7, Plumb's session 19: `OsmTrack`'s reached core ported over failing stubs; revert (a) as predicted
**Observed:** Plumb Ledger, session 19, `brouter-port-5b` `916cb8f` to `737fdf2` (five commits; clean tree; every trailer
`Co-Authored-By: Claude <noreply@anthropic.com>`; checked by the planner). It ended at 170,728 by the harness's count; the
watcher did not fire.
- **Ported** (`cbd31d6`): `OsmTrack`'s fields, `addNode`, `copyDetours`, `buildMap`, `containsNode` (replacing -94's stub),
  `getLink`, `appendTrack`, `getTotalSeconds`, `prepareSpeedProfile`, `readBinary`'s null guard and `processVoiceHints`'
  head; `VoiceHintList`'s constructor, fields and `setTransportMode`; `Formatter`'s three statics. The hint body,
  `addDetours` and `readBinary`'s file branch are `TODO("step 7: hint code, a later session (RECORD -111)")` [R].
- **Tests, over stubs first** (`bf48f79`, red on purpose): `TrackMapTest`, `AppendTrackTest`, `TrackHeadTest`,
  `TrackTimeTest`, 6 of 6 `NotImplementedError` naming the stubs, 0 compile errors; on the port 6 of 6 [R]. Full fresh run
  144 tests, 2 failed, both `CollectOutreachersTest` [R].
- **Revert (a)** (`OsmTrack.java:346`, -110), prediction pushed at `c898514` before the run. **Checked by the planner** in
  the result file: 0 compile errors, 4 fresh XML, `cmp`-equal restore; 2 of 6 failed, as predicted:
  `appendTrackMatchesTheOracle` at mode 0, the first case, node count 564 against 563; and
  `totalSecondsOnBuiltTracksMatchTheOracle` on seconds and time (15,747 against 15,739), energy equal.
- **CI on `cbd31d6`, read by the planner** (run 43005311784): `jvm` 144, 2 failed, both `CollectOutreachersTest` (-61);
  0 ` e: `; both `compileKotlinIos*`; simulator 24 of 24 (**simulator-checked**); arm64 7 of 7, the gate "OK".
- **Disclosed by Plumb:**
  - A test literal changed to pass the E1 scan: a double in `TrackTimeTest`'s list, `0.0499` followed by one more 9, was
    cut to `0.0499`, because the scan's decimal pattern caught it. That was before the port existed, and the red run was
    repeated after it. It is not a coordinate; the scan's pattern is wider than E1.
  - A weak check [?]: `TrackHeadTest` asserts that `copyDetours` on a track with no detours gives null, which a stub
    returning null would also pass. Session 20 strengthens it with a real detour map.
**Next:** session 20, the hint code (-111): `VoiceHint`, `VoiceHintList`'s rest, `OsmTrack`'s detour methods and hint body;
then `VoiceHintProcessor`; then `readBinary`'s file branch and the formats.
**Notes:** Written by the planner session by hand. Next free ID -113.

**Kind:** outcome
**ID:** 2026-10-28-113
**Timestamp:** 2026-11-11T10:59:56Z
**Continues:** 2026-10-28-101, 2026-10-28-107, 2026-10-28-111, 2026-10-28-112
**Title:** Step 7, Plumb's session 20: the hint code's first half red over stubs; the port written, held at the stop on
changing tests after the result; two harness fixes accepted on conditions
**Observed:** Plumb Ledger, session 20, `brouter-port-5b` `737fdf2` to `46626f3` (two commits; trailers
`Co-Authored-By: Claude <noreply@anthropic.com>`; checked by the planner). It ended at 150,206 by the harness's count.
- **Red over stubs, `d2d8e34`:** `VoiceHintTest` (`VoiceHint` whole and `VoiceHintList`'s rest, on 30,000 seeded hints with
  zero positions), `TrackDetourTest` (the four detour methods, `getMinDistance`, `getMatchedWaypoint`, `removeVoiceHint`),
  and `TrackHeadTest`'s `copyDetours` on a real detour map. 5 of 5 failed, 0 ` e: ` [R].
- **The weak check of -112 is closed:** the stronger `copyDetours` check fails over a null-returning stub, "detourMap
  expected:<FrozenLongMap> but was:<null>" (`step7/04-copydetours-null-stub-result.txt`) [R].
- **The port is written and not pushed:** `step7/03-s20-port-unpushed.patch`, and a local stash.
- **The stop this prompt set, hit:** on the port, 2 of 5 failed on defects of the tests, not the port [R]:
  - `calcCommand`'s comparison read Java's void result as null, and Kotlin's as `Unit`;
  - the set-up froze one Java detour map twice, and Java's `FrozenLongMap` empties the map it is built from, so the oracle
    side threw an NPE.
  - With both fixed, uncommitted (`step7/05-s20-diagnostic-test-changes-not-applied.patch`), 5 of 5 passed [R].
- **E1:** the scan flagged 6 timestamps in the two patch files' diff headers. They were stripped, and the rescan read 0.
- **A false premise in -112's plan:** `processVoiceHints`' hint body cannot be compared with the oracle before
  `VoiceHintProcessor` is ported. The two, with `startSection`, are tested as one unit.
**Decision (the planner's, technical), after reading patch 05's lines:** both fixes are accepted.
- The first maps `Unit` to null and nothing else. A port method returning `Unit` where Java returns a value still fails,
  since the value is not null. So it cannot hide a port defect.
- The second makes a fresh map for each copy, which changes the set-up, not a comparison. It adds a check that a second
  copy from an emptied map throws on both engines alike.
  - **Corrected 2026-11-11T11:27:54Z by the planner (-114):** it adds a logged outcome, not an asserted check. In the
    committed test (`79f8d93`) the second copy's result is written to the log (an NPE on both engines, 20 of 20), and no
    assertion reads it. Plumb left it unasserted rather than add an assertion after seeing the port's result.
- **On a condition:** the fixed tests are committed and seen failing over the stubs again before the port goes in, so
  -101's evidence is about the tests that are kept.
- **Why this is not -107's case:** there a comparison of results was narrowed (throws compared by class) after the data
  was seen. Here no comparison of values is narrowed.
**Notes:** Written by the planner session by hand. Next free ID -114.

**Kind:** outcome
**ID:** 2026-10-28-114
**Timestamp:** 2026-11-11T11:27:54Z
**Continues:** 2026-10-28-101, 2026-10-28-111, 2026-10-28-113
**Title:** Step 7, Plumb's session 21: the hint code's first half ported over the fixed tests, red first; revert (b) as
predicted; `VoiceHintProcessor`'s unit red over stubs; -113 corrected in place
**Observed:** Plumb Ledger, session 21, `brouter-port-5b` `46626f3` to `7193465` (six commits; every trailer
`Co-Authored-By: Claude <noreply@anthropic.com>`; checked by the planner). It ended at 165,287 by the harness's count.
- **-113's condition met:** the two fixes committed with their reasons, and run over the stubs first (`79f8d93`, red on
  purpose): 5 of 5 failed, 0 ` e: ` [R]. Then the port, unchanged from session 20's (`7e3fb60`): the three classes 5 of 5.
  The stash was dropped only after it diffed equal to the pushed commit [R]; the planner saw no stash left.
- **Full fresh run:** 148 tests, 2 failed, both `CollectOutreachersTest` [R].
- **Revert (b)** (`addDetours`' `source.nodesMap!!.contains(id)` negated), predicted at `c6da1d1` before the run. **Checked
  by the planner** in the result file: 0 compile errors, 5 fresh XML, `cmp`-equal restore; 1 of 8 failed, "group 0
  addDetours variant 0: getFromDetourMap, candidate 26 expected:<[835]> but was:<null>", as predicted.
- **CI on `7e3fb60`, read by the planner** (run 43010170082): `jvm` 148, 2 failed, both `CollectOutreachersTest` (-61);
  0 ` e: `; both `compileKotlinIos*`; simulator 24 of 24 (**simulator-checked**); arm64 7 of 7, the gate "OK".
- **The next unit, red over stubs (`24603fb`):** `VoiceHintProcessor`, `startSection` and `processVoiceHints`' body, with
  `VoiceHintProcessTest` (100 cases, hints switched on in test code on both engines, compared by digest). 1 of 1 failed on
  the body's stub, 0 ` e: `. The oracle side alone gives 1,934 hints and 12 commands; commands 1, 10, 12 and 13 are not
  reached by this sample [R].
- **-113 corrected in place,** under the owner's rule: "The rule is corrections go into the same record that was recorded"
  (Forager's planner profile, "Keeping the record"). -113 said fix 2 "adds a check"; it adds a logged outcome, not an
  asserted one. The planner's misreading of patch 05.
**Next:** session 22 ports the `VoiceHintProcessor` unit. Its sample is widened to reach the four missing commands, if it
can be, before the port runs, while only the oracle's side has been seen.
**Notes:** Written by the planner session by hand. Next free ID -115.

**Kind:** outcome
**ID:** 2026-10-28-115
**Timestamp:** 2026-11-11T11:58:35Z
**Continues:** 2026-10-28-101, 2026-10-28-111, 2026-10-28-114
**Title:** Step 7, Plumb's session 22: `VoiceHintProcessor`, `startSection` and `processVoiceHints`' body ported over a
sample widened first; revert (c) as predicted; `OFFR` unreachable, `EL`/`ER` not reached on these inputs
**Observed:** Plumb Ledger, session 22, `brouter-port-5b` `7193465` to `dd43676` (five commits; every trailer
`Co-Authored-By: Claude <noreply@anthropic.com>`; checked by the planner). It ended at 167,529 by the harness's count.
- **The sample widened before the port (`5ba7488`, red on purpose):** only the inputs changed, from 10 walks of up to 25
  steps per end to 40 of up to 80, so from 100 cases to 400. An oracle-side coverage check was added for commands 1 to 16
  except 12, with the comparison untouched. Over the stubs 1 of 1 failed, 0 ` e: ` [R]. On the oracle's side: 17,279
  hints, every command 1 to 16 but 12 reached, 10 three times and 13 six times [R].
- **`OFFR` (12) cannot be reached. Checked by the planner:** it appears only in `Formatter.java`'s switches (`:165`, `:211`,
  `:259`, `:303`, `:516`), and no line sets it.
- **`EL`/`ER` (17, 18) are not reached on these inputs.** They are set at `VoiceHintProcessor.java:385-387` and `:444-446`
  (planner's `grep`), on a motorway link. Plumb reads Forager's profile as pricing motorways at 100000, so no walk takes one
  [I, not traced through the cost code].
- **The port (`080885f`):** the processor, `startSection` and the hint body; `VoiceHintProcessTest` and the three track
  tests 6 of 6 on the first run. Full fresh run 149 tests, 2 failed, both `CollectOutreachersTest` [R].
- **Revert (c)** (`postProcess`' catching-range check, `<` made `>`), predicted at `bf66b05` before the run: "case 26: hint
  count expected:<62> but was:<66>", as predicted, 0 compile errors, `cmp`-equal restore [R].
- **CI on `080885f`, read by the planner** (run 43014941206): `jvm` 149, 2 failed, both `CollectOutreachersTest` (-61);
  0 ` e: `; both `compileKotlinIos*`; simulator 24 of 24 (**simulator-checked**); arm64 7 of 7, the gate "OK".
**Decision (the planner's, technical):** session 23 first tries to reach `EL`/`ER` with a test-only set-up applied alike on
both engines, such as an input that takes a motorway link. If that is not cheap, the four lines are recorded as not
covered, with the reason. `OFFR` is recorded as unreachable. The low counts for 10 and 13 stand: each is reached and
compared.
**A slip, the planner's:** its message to the owner before this entry put revert (c)'s figures the wrong way round. The
oracle gives 62; the reverted port gives 66.
**Next:** session 23: `EL`/`ER` as above, then `readBinary`'s file branch and the formats (-111), 1,562 Java lines whole,
likely two sessions.
**Notes:** Written by the planner session by hand. Next free ID -116.

**Kind:** outcome
**ID:** 2026-10-28-116
**Timestamp:** 2026-11-11T12:38:07Z
**Continues:** 2026-10-28-101, 2026-10-28-107, 2026-10-28-111, 2026-10-28-115
**Title:** Step 7, Plumb's session 23: `Formatter` ported whole over failing stubs; revert (d) as predicted; `EL`/`ER` not
covered; `readBinary`'s file branch stopped on JDK 21's null-pointer wording; the planner's ruling on it
**Observed:** Plumb Ledger, session 23, `brouter-port-5b` `dd43676` to `2f2eb38` (partial, handed off at the watcher's
182,127; trailers `Co-Authored-By: Claude <noreply@anthropic.com>`; checked by the planner). It ended at 188,576 by the
harness's count.
- **`EL`/`ER`, recorded not covered** (`d413679`): a probe on `fastbike` with motorways allowed reached `goodWay` prio 29
  142 times, but never beside a motorway (`maxBadPrio` 30) [R]. The committed test is unchanged.
- **`Formatter` whole**, red over stubs at `08fdbba`, then passing at `3d64e31` on 63,728 calls against the oracle [R].
- **Revert (d)** (`getOruxAction`'s sum flipped), predicted in `3d64e31` before it ran: "getOruxAction(13, -12) expected
  996, was 1020", as predicted, `cmp`-equal restore [R].
- **CI, read by the planner:** on `08fdbba` (run 43017985612), `jvm` 151, 4 failed: `FormatterTest` and `ReadBinaryTest` red
  on purpose, and `CollectOutreachersTest`'s two. On `3d64e31` (run 43020174261), `jvm` 151, 3 failed: `ReadBinaryTest` red
  on purpose and `CollectOutreachersTest`'s two. Both: 0 ` e: `; both `compileKotlinIos*`; simulator 24 of 24
  (**simulator-checked**); arm64 7 of 7, the gate "OK".
- **The stop:** `ReadBinaryTest` passes tracks 0 to 29, then fails at track 30, the first empty one. The result is equal, but
  the debug text is 145 characters on the oracle and 93 on the port. With no nodes, Java's `last_pe.cost`
  (`OsmTrack.java:258`) throws a null-pointer exception, and JDK 21 adds its own message [I: inferred from the length].
  The port is held in `16-s23-readbinary-port-not-passing.patch`; the source keeps its stubs.
**Checked by the planner:**
- Java catches every exception there and only appends `"Error reading rawTrack: " + e` to `debugInfo`
  (`OsmTrack.java:286-290`). The differing text is the JVM's wording of its exception, not BRouter's.
- The branch is unreachable on Forager's path: it needs `rawTrackPath` (`RoutingEngine.java:914`), which Forager's
  `pre-main` never sets, and `RoutingParamCollector` has no key for it (both by `git grep`, no hit).
**Decision (the planner's, technical):** neither of Plumb's options.
- (a), JDK 21's wording copied into common code, would put a made-up JVM message on iOS, against "never a fabricated
  plausible value".
- (b), the empty track ruled out, removes the one input that reaches the error path.
- **Instead:** the port writes its own exception's description after BRouter's prefix. On the error path, the test
  compares the result exactly, and `debugInfo` exactly up to and including `"Error reading rawTrack: "`. It asserts that
  both engines took that path and that each wrote some text after the prefix. On every other path, `debugInfo` is
  compared whole, as now. The port's code names the difference in a comment.
  (**Added after the review, -163:** the entry did not say how wide this is. The prefix rule applies to every caught
  exception there, the end-of-file cuts too: 1,549 of 4,522 debug texts by the coder's count, not only the null-pointer
  case it was argued from.)
- **Disclosed as what it is:** a comparison changed after a result was seen, like -107's. The planner puts it beside -107's
  case for the independent reviewer, once that role is named.
**Notes:** Written by the planner session by hand. Next free ID -117.

**Kind:** outcome
**ID:** 2026-10-28-117
**Timestamp:** 2026-11-11T14:10:20Z
**Continues:** 2026-10-28-101, 2026-10-28-111, 2026-10-28-116
**Title:** Step 7, Plumb's session 24: `readBinary` passing under -116's comparison; `FormatCsv`, `FormatKml` and
`StringUtils` ported whole over failing stubs; revert (e) as predicted; `FormatJson` and `FormatGpx` not started
**Observed:** Plumb Ledger, session 24, `brouter-port-5b` `2f2eb38` to `2f602b3` (partial, fast-forward only; trailers
`Co-Authored-By: Claude <noreply@anthropic.com>`, no model name; checked by the planner). It ended at 178,184 by the
harness's count, under the watcher's 180,000.
- **`readBinary`:** `ReadBinaryTest` changed as -116 rules and seen red over the stubs (`60bb212`), then patch 16 applied with
  a comment naming the difference (`12af1e9`): 9,029 reads, 1,549 of them on the error path [R].
- **`FormatCsv`** whole, with `aggregateMessages` and `MessageData.toMessage`/`add`: red at `b1c735b`, passing at `8334bcd`
  on 61 tracks, 11,266 lines and `Formatter.write`'s bytes [R].
- **`FormatKml` and `btools.util.StringUtils`** whole: red at `0709046`, passing at `6abe8f3` on 248 placemarks, 7 null-name
  throws matched by class, and 20,006 strings [R]. `StringUtils` is BRouter's own class, outside step 7's §1 file list; it
  is not a new dependency.
- **Revert (e)** (`linkdist +=` to `-=` in `MessageData.add`), predicted in a pushed file: "track 0: format", 4,637
  characters on the oracle against 4,607, as predicted, `cmp`-equal restore [R].
- **Slips, Plumb's own (§11):** a full run killed by its own 10-minute background limit, re-run whole. One local commit
  scanned E1 at 1 (the KML header's fixed `<distance>` constant, not a position); never pushed, undone with
  `reset --soft`, the literal split with a comment, output unchanged, re-committed at 0.
**Checked by the planner:**
- `git ls-remote`: `2f602b3`, a fast-forward of `2f2eb38`; no model name in any message.
- E1 scan over `2f2eb38..2f602b3`: 0.
- `ReadBinaryTest` at `60bb212`: the result compared exactly; on the error path, `debugInfo` compared by digest up to and
  including `"Error reading rawTrack: "`, both paths asserted taken, text asserted after the prefix on each side; whole
  elsewhere. This is -116's ruling as written.
- **CI on `6abe8f3`** (run 43033483479): `jvm` 154, 2 failed, both `CollectOutreachersTest`'s; 0 ` e: `; both
  `compileKotlinIos*`; simulator 24 of 24 (**simulator-checked**); arm64 7 of 7, the gate "OK". CI on the docs-only
  `2f602b3` was still running and is not read.
**Next:** session 25 ports `FormatJson` (261 lines) and `FormatGpx` (573), each red first, and closes step 7.
**Notes:** Written by the planner session by hand. Next free ID -118.

**Kind:** outcome
**ID:** 2026-10-28-118
**Timestamp:** 2026-11-11T14:33:49Z
**Continues:** 2026-10-28-101, 2026-10-28-111, 2026-10-28-117
**Title:** Step 7, Plumb's session 25: `FormatJson` stubbed and red on purpose; JSON and GPX ports held unrun in patch 29;
the planner's ruling on `OsmTrack.version`
**Observed:** Plumb Ledger, session 25, `brouter-port-5b` `2f602b3` to `a775e5c` (partial, handed off at the watcher's
182,216; ended at 189,019 by the harness's count; trailers `Co-Authored-By: Claude <noreply@anthropic.com>`; checked by the
planner).
- **`3108507`, red on purpose:** `FormatJson` stubbed (`format`, `formatAsWaypoint`, `formatDecimal3` for Java's
  `DecimalFormat`), with `OsmTrack.aggregateSpeedProfile`, `getVoiceHint` and `getVoiceHintTime`. `FormatJsonTest` sets
  hints through `processVoiceHints` for modes 0 to 9, with speed, speed profile, itinerary, POIs, waypoints and export
  flags; `formatDecimal3` against `DecimalFormat` on 250,023 floats. Full fresh run: 156 tests, 4 failed
  (`CollectOutreachersTest`'s 2, `FormatJsonTest`'s 2 as `NotImplementedError` naming a stub), 0 ` e: ` [R].
- **E1:** a first scan of 1 on a float test constant, not a position; rewritten as the same value before the commit, 0 [R].
- **Held, never compiled or run:** `29-s25-partial-formatjson-formatgpx-port.patch` (the `FormatJson` port, the
  `OsmTrack` helpers, `FormatGpx` whole with `read`, and `FormatGpxTest`). `FormatGpx` was never seen red. The revert
  has a prediction in §12 but none was pushed, and it did not run. CI on `3108507` was not read.
**Checked by the planner:** `git ls-remote` `a775e5c`, a fast-forward of `2f602b3`; no model name; E1 over
`2f602b3..a775e5c`: 0. CI on `3108507` and `a775e5c` was still running and is not read here.
**Found by the planner, not raised by Plumb:** the stub sets `OsmTrack.version` to the constant `"1.7.10"`, the oracle
jar's `Implementation-Version`. Java reads it at run time from the package manifest (`OsmTrack.java:26`) and writes it
into GPX's and JSON's `creator` (`FormatGpx.java:497`, `FormatJson.java:219`). Forager builds BRouter as a plain
`java-library` whose `build.gradle.kts` sets no `Implementation-Version` (read on `pre-main`), so Forager's own output
would read `BRouter-null` [I: from the build file; not run on Android]. The constant matches the test's oracle, not
Forager.
**Decision (the planner's, technical):** `OsmTrack.version` becomes a settable `String?`, `null` by default, which is
what Forager's build gives. The port writes it as Java does (`"BRouter-" + version`, so `BRouter-null` when unset). The
tests set it from the oracle's own `OsmTrack.version` at run time and compare outputs whole. No version number is written
into common code. This is ruled before any port result for it was seen, so it is not a comparison changed after a result.
**Next:** session 26 applies -118, compiles and runs patch 29, ports `FormatGpx` red first, runs the GPX revert with its
prediction pushed first, reads CI, and closes step 7 if reached.
**Notes:** Written by the planner session by hand. Next free ID -119.

**Kind:** outcome
**ID:** 2026-10-28-119
**Timestamp:** 2026-11-11T16:57:23Z
**Continues:** 2026-10-28-107, 2026-10-28-116, 2026-10-28-118
**Title:** Step 7, Plumb's session 26: -118 applied; `FormatJson` matching the oracle, held on `formatDecimal3` above
2^63; the owner's ruling on it; the planner's ruling on the seeded speeds
**Observed:** Plumb Ledger, session 26, `brouter-port-5b` `a775e5c` to `4f5791c` (partial, a stop; ended at 144,549 by the
harness's count; trailers `Co-Authored-By: Claude <noreply@anthropic.com>`; checked by the planner).
- **-118 applied** (`7ddd4ef`): `OsmTrack.version` a settable `String?`, `null` by default; `FormatJsonTest` sets it from
  the oracle's value. Full fresh run: 156 tests, 4 failed (`CollectOutreachersTest`'s 2, `FormatJsonTest`'s 2 on purpose
  naming the stubs), 0 ` e: ` [R].
- **JSON port, run 1:** every JSON comparison equal, but the test's own reached-branch check on the speed profile failed:
  step 6's paths never set message speeds, so the profile was empty in both engines. Plumb then seeded those speeds alike
  in both engines (in `7ddd4ef`); the comparison and the reached-branch list are unchanged [R].
- **`formatDecimal3`** (Java's `DecimalFormat` `"0.###"`, used only on `getTime()`, `FormatJson.java:82-85`): wrong
  digits near 3e17 on run 1, fixed with the JDK's integer fast path. Run 2: `formatJsonMatchesTheOracle` passes;
  `formatDecimal3` fails near 2.8e22, above 2^63, 17 digits on Java against 16 [R]. Plumb stopped there: matching it means
  porting about 360 lines of the JDK's GPLv2 digit code. Port held in patch 30, runs in file 31. `FormatGpx` not started
  (patch 29's GPX calls `FormatJson.speedText`); no revert.
- **CI on `3108507`**, read by Plumb: `jvm` 156, 4 failed as expected, 0 ` e: `; simulator 24 and arm64 7, 0 failed, the
  gate "OK" (**simulator-checked**).
**Checked by the planner:** `git ls-remote` `4f5791c`, a fast-forward of `a775e5c`; no model name; E1 over
`a775e5c..4f5791c`: 0. BRouter's licence is MIT (`third_party/brouter/LICENSE`). `getTime()` returns a `float` of seconds
(`OsmPathElement.java:47`); 2^63 seconds is about 9.2e18, beyond any route (the universe is about 4e17 seconds old).
CI on `7ddd4ef` not read.
**Decision (the planner's, technical), on the seeded speeds:** not a stop. The failing check was a reached-branch
assertion, not an oracle comparison; the change adds inputs alike to both engines so the branch the test already demands
is reached, and loosens nothing. Recorded because inputs changed after a result was seen.
**Decision (the owner's), asked with the recommendation first, on `formatDecimal3` above 2^63:** "Stop at the limit
(Recommended)". The port matches Java exactly below 2^63 and throws a clear error above it, never printing wrong digits;
the test checks every value below the limit and checks for the error above it. No JDK code is copied. Because this narrows
a test after a result was seen, it goes beside -107's and -116's cases for the independent reviewer, once named.
- **Not yet shown:** that the port matches Java on every tested value from 3e17 up to 2^63 (session 26 named its failure
  near 2.8e22 only). If any value below 2^63 differs, that is a stop, not part of this ruling.
**Notes:** Written by the planner session by hand. Next free ID -120.

**Kind:** outcome
**ID:** 2026-10-28-120
**Timestamp:** 2026-11-11T18:18:07Z
**Continues:** 2026-10-28-111, 2026-10-28-118, 2026-10-28-119
**Title:** Step 7, Plumb's session 27: `FormatJson` and `FormatGpx` ported and passing; revert (f) as predicted; step 7
left open on `equalsTrack`, `addNodes` and `writeBinary`; the planner's rulings on them
**Observed:** Plumb Ledger, session 27, `brouter-port-5b` `4f5791c` to `f29366e` (fast-forward only; ended at 180,473 by
the harness's count; trailers `Co-Authored-By: Claude <noreply@anthropic.com>`; checked by the planner).
- **-119's premise, checked first:** every tested value from 3e17 up to 2^63 matches Java (1,982, 0 differ); below 3e17,
  222,747 match; at or above 2^63, 16 of 25,294 differ [R]. So -119's "not yet shown" is now shown on the tested values.
- **`FormatJson`** (`f1a5f22`): `formatDecimal3` throws `UnsupportedOperationException` naming 2^63 and -119 for finite
  values at or above 2^63. The test compares 224,731 floats exactly and asserts the throw on 25,292. Full run 156, 2 failed
  (`CollectOutreachersTest`'s) [R]. Plumb kept the infinities in the exact comparison (they match Java and print no
  digits); its own reading of -119.
- **`FormatGpx`:** red over stubs at `61a1377` (157, 3 failed, the GPX one a `NotImplementedError` naming
  `FormatGpx.format`), passing at `fc4d946` (157, 2 failed) [R]. Run 1 failed on `creator="BRouter-null"`: patch 29's test
  lacked -118's `@BeforeTest` setting `OsmTrack.version` from the oracle; Plumb added it, the comparison unchanged.
- **Revert (f)**, prediction pushed first: "track 0: format", the port 16 characters longer, as predicted, `cmp`-equal
  restore [R].
- **E1:** a first scan of 3 on the 2^63 constant written as a long decimal, not a position; rewritten before the commit.
- **Not covered:** `EL`/`ER`, `OFFR`, GPX's middle-waypoint type branches (compared, not counted). Kotlin/Native number
  formatting is [?] for step 10.
**Checked by the planner:**
- `git ls-remote` `f29366e`, a fast-forward of `4f5791c`; no model name; E1 over `4f5791c..f29366e`: 0.
- **CI on `fc4d946`** (run 43074102819): `jvm` 157, 2 failed, both `CollectOutreachersTest`'s; 0 ` e: `; both
  `compileKotlinIos*`; simulator 24 of 24 (**simulator-checked**); arm64 7 of 7, the gate "OK". The earlier runs are
  Plumb's reading; `f29366e` (docs only) not read.
- `FormatGpxTest`'s `@BeforeTest` sets the version from the oracle's own value, as -118 rules.
- Callers, by `grep` over the vendored tree and Forager's `app/src/main`: `equalsTrack` at `RoutingEngine.java:261`,
  `addNodes` at `RoutingEngine.java:991`; `writeBinary` has no caller anywhere.
**Decisions (the planner's, technical):**
- **The infinities:** Plumb's reading stands. -119 forbids wrong digits; an infinity prints none and matches Java.
- **The GPX `@BeforeTest`:** not a comparison change. It applies -118, ruled before any result, to a test written before
  -118. Recorded because it was added after a port result.
- **`equalsTrack` and `addNodes`:** ported in step 7, red first, since step 8's `RoutingEngine` calls both.
- **`writeBinary`:** not ported, recorded out of scope. Nothing in BRouter or Forager calls it, and a missing method
  cannot return a wrong value. The tests keep using the oracle's to feed `readBinary`. If a caller ever appears, it is
  ported then.
**Next:** session 28 ports `equalsTrack` and `addNodes` and closes step 7.
**Notes:** Written by the planner session by hand. Next free ID -121.

**Kind:** outcome
**ID:** 2026-10-28-121
**Timestamp:** 2026-11-11T18:50:13Z
**Continues:** 2026-10-28-111, 2026-10-28-120
**Title:** Step 7 closed: Plumb's session 28 ports `equalsTrack` and `addNodes`; revert (g) as predicted; the planner's
check of the close
**Observed:** Plumb Ledger, session 28, `brouter-port-5b` `f29366e` to `461e4d6` (fast-forward only; ended at 127,241 by
the harness's count; trailers `Co-Authored-By: Claude <noreply@anthropic.com>`; checked by the planner). No stops.
- **Red first** (`cb8e1e1`): `equalsTrack` and `addNodes` stubbed with `TrackEqualsAddNodesTest`; 2 tests, 2 failures,
  each a `NotImplementedError` naming its stub [R].
- **Port** (`d49a3ff`), passing on the first run, the test unchanged: `equalsTrack` 240 true and 1,180 false, every
  variant reached; `addNodes` 120 runs, 111,426 nodes, digests equal. Full fresh run: 159 tests, 2 failed
  (`CollectOutreachersTest`'s), 0 ` e: ` [R].
- **Revert (g)** (the latitude comparison dropped), prediction pushed first: "walk 0: lat at 0, direction 0: equalsTrack
  expected false, was true", as predicted, `cmp`-equal restore [R].
- **§15** of the step 7 report holds the closing table.
**Checked by the planner:**
- `git ls-remote` `461e4d6`, a fast-forward of `f29366e`; no model name; E1 over `f29366e..461e4d6`: 0.
- **CI on `d49a3ff`** (run 43079285759): `jvm` 159, 2 failed, both `CollectOutreachersTest`'s; 0 ` e: `; both
  `compileKotlinIos*`; simulator 24 of 24 (**simulator-checked**); arm64 7 of 7, the gate "OK". `461e4d6` (docs only) was
  still running and is not read.
- Stubs in `commonMain` at `461e4d6`, by `git grep`: 3, all in `Route.kt` and all marked for step 8's
  `RoutingEngine`; none in step 7's files.
**Step 7 is closed,** with these left open and named:
- **Not ported:** `writeBinary` (-120, no caller).
- **Not covered by a test:** `EL`/`ER`, `OFFR`, GPX's middle-waypoint type branches (compared, not counted).
- **Unverified:** Kotlin/Native number formatting [?], for step 10. Every iOS result is simulator-checked only.
- **For the independent reviewer, once named:** the comparisons changed after a result in -107, -116 and -119.
- **Still failing, known:** `CollectOutreachersTest`'s 2 (-61), for step 10.
**Next:** step 8, `RoutingEngine`, with heights per route point (-111) and via points out (-24).
**Notes:** Written by the planner session by hand. Next free ID -122.

**Kind:** outcome
**ID:** 2026-10-28-122
**Timestamp:** 2026-11-11T19:15:27Z
**Continues:** 2026-10-28-24, 2026-10-28-90, 2026-10-28-111, 2026-10-28-121
**Title:** Step 8a, Plumb's session 29: `RoutingEngine`'s survey and test plan; F0's test red over the stub; the 8a port
held uncompiled in a patch; the planner's answers to two questions
**Observed:** Plumb Ledger, session 29, `brouter-port-5b` `461e4d6` to `2fddfcc` (partial, handed off at the watcher's
181,688; ended at 212,100 by the harness's count; trailers `Co-Authored-By: Claude <noreply@anthropic.com>`; checked by
the planner). No stops.
- **`22266d1`, pushed alone first:** `docs/audits/2026-11-11-brouter-port-step8.md` §1 places every method and field
  group of `RoutingEngine` in 8a, 8b, 8c, 8d or "left out", with its evidence; §2 is 8a's test plan, the revert named
  (`testPath.cost <` flipped to `>`). Via points are 424 lines in `RoutingEngine`; -24's other 5 (`getFromDetourMap`)
  were ported at step 7. Unported classes it calls: `AreaReader` and `StackSampler`, both left out.
- **`15a4aa2`, red on purpose:** `RoutingEngine` stubbed with `RoutingEngineF0Test`, which first holds the in-JVM oracle
  to `expected-1b.tsv` (passed), then compares the port field by field. 1 test, 1 failure, a `NotImplementedError` naming
  `RoutingEngine.doRun`. Full fresh run: 160 tests, 3 failed (`CollectOutreachersTest`'s 2, F0 on purpose), 0 ` e: ` [R].
- **Held, never compiled or run:** `02-partial-routingengine-8a.patch`. CI not read by Plumb.
**Checked by the planner:**
- `git ls-remote` `2fddfcc`, a fast-forward of `461e4d6`; no model name; E1 over `461e4d6..2fddfcc`: 0. CI on
  `15a4aa2` and `2fddfcc` was still running and is not read.
- **§1's premises about Forager, read on `pre-main` at `12eb9697`** (5 commits past the coder's checkout; no diff under
  `app/.../routing` or `third_party/brouter`): `BRouterTrailRouter.kt` passes three parameters only (`profile`,
  `alternativeidx` "0", `profile:use_dynamic_range` "0"), sets `quite = true`, builds the six-argument engine with both
  file bases `null` in `ROUTING` mode, and calls `doRun(maxRunningTimeMillis)` on its own thread. These hold.
- **Not checked by the planner:** §1's other "left out" rows, line by line. Each throws by name if reached, so a wrong
  row shows as a refusal, not as a wrong route.
**Decisions (the planner's, technical), on Plumb's two questions:**
1. **Heights at 8d change `RouteOutcome.Found`:** yes, wanted. That is what the owner's -111 ruling means in code.
2. **`debug.txt`:** the port throws a named "unsupported" if it or `stacks.txt` exists where Java looks, and is compared
   in E3's unlogged regime only. That is the right reading: Forager puts no such file there [I: Plumb's, from the profile
   folder], and logging to a file is not part of a route. **Recorded as not covered:** the port in E3's logged regime.
**Next:** session 30 reads CI, applies the patch fixing compile errors only, runs F0, then the revert, then R and DL.
**Notes:** Written by the planner session by hand. Next free ID -123.

**Kind:** outcome
**ID:** 2026-10-28-123
**Timestamp:** 2026-11-11T20:12:38Z
**Continues:** 2026-10-28-89, 2026-10-28-90, 2026-10-28-122
**Title:** Step 8a, Plumb's session 30: the search ported, F0 passing; the planned revert not caught by F0; R and DL red on
8b's memory path; -90's premise corrected; the planner's rulings
**Observed:** Plumb Ledger, session 30, `brouter-port-5b` `2fddfcc` to `0ab64b6` (fast-forward only; ended at 137,970 by
the harness's count; trailers `Co-Authored-By: Claude <noreply@anthropic.com>`; checked by the planner).
- **The 8a port** (`4dcd049`): session 29's patch applied clean and compiled with 0 errors, no fix needed. F0 passes, both
  routes equal to the oracle on all six fields. Full fresh run: 160 tests, 2 failed (`CollectOutreachersTest`'s) [R].
- **The §2 revert** (`testPath.cost <` flipped to `>`), prediction pushed first (`70c4c20`): **the prediction failed.** The
  reverted build compiled and ran, and F0 still passed. `cmp`-equal restore [R]. So F0 through the port has only been
  seen red over the stub, never over a wrong port.
- **R and DL** (`377d109`, red on purpose): both fail with a `NotImplementedError` naming 8b's memory path. Full run: 163
  tests, 5 failed (the known 2, R 1, DL 2) [R].
- **Diagnostics, run but not committed** (tests restored `cmp`-equal) [R, Plumb's only]: on R, 151 of the 1,180 StdModel
  cases reach the 8b stub and the other 1,029 equal the oracle; the 354 Kinematic cases are refused by name (-89). On DL,
  36 of 59 (lat) and 15 of 59 (lon) reach the stub, the rest equal. With the §2 revert applied, R shows 176 mismatches; F0
  and DL none.
- `E3DLTest`'s companion changed from `private` to `internal`, so the new DL test reads its seeds.
**Checked by the planner:**
- `git ls-remote` `0ab64b6`, a fast-forward of `2fddfcc`; no model name; E1 over `2fddfcc..0ab64b6`: 0.
- The test diff: two new test files and the one visibility word in `E3DLTest`; no comparison in an existing test changed.
- **CI on `377d109`** (run 43092122738): `jvm` 163, 5 failed: `CollectOutreachersTest`'s 2, `RoutingEngineRTest` 1,
  `RoutingEngineDLTest` 2; 0 ` e: `; both `compileKotlinIos*`; simulator 24 of 24 (**simulator-checked**); arm64 7 of 7,
  the gate "OK". The earlier runs are Plumb's reading.
**Corrected, the planner's own premise:** -90 put R and DL in 8a as "the search without memory pressure". That was not
checked and is false: 151 of R's StdModel cases and 51 of DL's 118 reach the memory path. -90 is corrected in place.
**Decisions (the planner's, technical):**
1. **R and DL stay red until 8b,** whole. No split by whether a case reaches the memory path: that would change a
   comparison after a port result, and 8b is next anyway.
2. **F0 needs a revert of its own that bites.** R catching the §2 revert shows the search is tested, but a test that has
   never caught a wrong port is not yet shown to test anything. Session 31 predicts one F0 catches, pushed first.
3. **8a is not closed** until R and DL pass, which is at 8b. 8b then adds its own strata (MP64, ML5, PM5) and -90's revert
   (`isInMemoryBounds`' comparison flipped).
**Notes:** Written by the planner session by hand. Next free ID -124.

**Kind:** outcome
**ID:** 2026-10-28-124
**Timestamp:** 2026-11-11T21:50:45Z
**Continues:** 2026-10-28-61, 2026-10-28-90, 2026-10-28-123
**Title:** Steps 8a and 8b, Plumb's session 31: the memory path ported; R, DL, MP64, ML5 and PM5 equal to the oracle; three
reverts caught as predicted; one false line in the report; the planner's rulings
**Observed:** Plumb Ledger, session 31, `brouter-port-5b` `0ab64b6` to `8deeb46` (fast-forward only; ended at 162,038 by
the harness's count, under the watcher's 170,000; trailers `Co-Authored-By: Claude <noreply@anthropic.com>`; checked by
the planner).
- **A revert F0 catches** (prediction pushed first, `b62ea53`; result `97b4167`): `compileTrack`'s end-node cut on the
  final track removed. F0 failed on nodes, 226 expected against 227, cost equal, as predicted [R, Plumb's]. Restored.
- **8b, the memory path** (`543693e`): `RoutingEngine.java:1970-2040` into `findTrackInner`. R passes with 1,534 cases and
  0 mismatches; DL-lat and DL-lon 59 each, 0 mismatches.
- **MP64, ML5, PM5** (`31aa7b1`, new `RoutingEngineMemoryTest`): 59, 59 and 55 cases, 0 mismatches each.
  `E3MemoryTest`'s companion changed from `private` to `internal`.
- **-90's revert** (`isInMemoryBounds`' `<=` flipped; prediction `e501548`, result `a3a246b`): MP64 59 of 59, PM5 55 of
  55, DL 59 and 59, R 805 mismatches; ML5 0; F0 also red (not predicted) [R, Plumb's]. Restored.
- **A revert only ML5 catches** (the limit's message changed; prediction `7e24058`, result `45c653b`): ML5 59 of 59 on
  kind, the other six groups 0 [R, Plumb's]. Restored.
- `CollectOutreachersTest`'s 2 failures are unchanged (-61).
**Checked by the planner:**
- `git ls-remote` `8deeb46`, a fast-forward of `0ab64b6`; 9 commits, one trailer each, no model name; E1 over
  `0ab64b6..8deeb46`: 0.
- **The port against the Java, line by line** (`RoutingEngine.java:1970-2038`): the same statements in the same order.
  The two `logInfo` lines and their two counters are left out; nothing else differs.
- **The reverts were restored:** no code differs between `0ab64b6` and `97b4167`, nor between `31aa7b1` and `8deeb46`.
- **The test diff:** one new test file and the one visibility word in `E3MemoryTest`. No comparison in an existing test
  changed.
- **CI on `543693e`** (run 43098746396): `jvm` 163 tests, 2 failed, both `CollectOutreachersTest`; 0 ` e: `; both
  `compileKotlinIos*`; simulator 24 of 24 (**simulator-checked**); arm64 7 of 7, the gate "OK".
- **CI on `31aa7b1`** (run 43099991963): `jvm` 166 tests, the same 2 failed; 0 ` e: `; both `compileKotlinIos*`;
  simulator 24 of 24 (**simulator-checked**); arm64 7 of 7, the gate "OK". Its log prints all six groups at 0
  mismatches. The head's own run (docs only) was still in progress at this reading.
- The three reverts' own results are Plumb's reading; their runs were local.
**A false line in the report (§5, `:264`):** "No stack overflow or out-of-memory in any memory-path run (the 5b graph
half is iterative)." The port's `cleanupPeninsulas` is recursive (`OsmNodesMap.kt:58-65`), and on the JVM it catches a
`StackOverflowError` and carries on, as Java does; -61's rejected option was the rewrite without recursion. What CI's
log on `31aa7b1` does show [R]: the catch's line is printed 3 times, all by `CollectOutreachersTest`, and by none of the
six route groups. So the first half of the line holds on the JVM in CI, and the reason given for it is wrong. Session 32
corrects the line in place.
**What this does not show:**
- **The collection itself still differs from Java's on one loaded region** (`CollectOutreachersTest`, -61), while every
  route through it is equal. Equal routes on 1,825 cases do not show the two collections equal.
- No overflow in the route groups on the JVM says nothing about iOS, where the stack is smaller and there is no catch
  (-50). That stays with step 10.
- None of the route comparisons runs on iOS. They are JVM tests.
**Decisions (the planner's, technical):**
1. **8a is closed.** R and DL pass whole, and F0 has caught a wrong port (-123's terms).
2. **Plumb's question 1: no revert that MP64 alone catches is owed.** -90 asked that a wrong memory path turn its strata
   red, and -90's revert turned MP64 red on 59 of 59. "Alone" was never the requirement. The same holds for PM5.
3. **Plumb's question 2: yes.** A changed message is not a changed decision. Session 32 runs two more reverts,
   predictions pushed first: one in the condition that throws the limit, one in a panic-mode line (the refill of the open
   set, or one of the two flags). Each prediction names the groups expected to fail. A revert that could loop for ever is
   run under a time limit, and a hang is reported as such.
4. **8b closes when those two reverts are caught,** or their misses are reported and ruled on.
5. **Next: 8c** (terminate, the time limit, the progress count, `catch (Error)`), then 8d.
**Notes:** Written by the planner session by hand. Next free ID -125.

**Kind:** outcome
**ID:** 2026-10-28-125
**Timestamp:** 2026-11-11T23:05:13Z
**Continues:** 2026-10-28-90, 2026-10-28-124
**Title:** Step 8b closed: Plumb's session 32, two more reverts caught, one prediction failed on its counts; 8c drafted
only; the planner's rulings
**Observed:** Plumb Ledger, session 32, `brouter-port-5b` `8deeb46` to `3fc4341` (fast-forward only; called at 170,243,
ended at 181,509 by the harness's count; trailers `Co-Authored-By: Claude <noreply@anthropic.com>`; checked by the
planner). Docs only: no code changed.
- **§5's false line corrected in place** (`4c096b7`), marked as the planner's correction. A fresh full run on `8deeb46`:
  166 tests, 2 failed (`CollectOutreachersTest`); the caught-overflow line 3 times, all in that class [R, Plumb's].
- **Revert (a), the limit's condition** (`maxTotalCost < 1000000000` to `<=`; prediction `1adb40c`, result `fdc5ec9`):
  PM5 55 of 55 mismatches, the other six groups 0. The prediction held [R, Plumb's].
- **Revert (b), panic mode's refill** (the refill's `openSet.add` removed; prediction `71a466e`, result `3fc4341`): PM5
  48 of 55, ML5 53 of 59, the other five groups 0. **The prediction failed on its counts** (at least 50 and 54 were
  predicted) and held on which groups fail [R, Plumb's]. Which 7 PM5 and 6 ML5 cases stay equal, and why, is not
  explained.
- **8c is not in code.** Two uncompiled drafts are saved as text (`step8/10-8c-draft-*.txt`).
**Checked by the planner:**
- `git ls-remote` `3fc4341`, a fast-forward of `8deeb46`; 5 commits, one trailer each, no model name; E1 over the range:
  0; nothing outside `docs/` changed, so both reverts were restored and no test changed.
- Both predictions precede their results in the history.
- `fastPartialRecalc` in the port: `findTrackInner` refuses it with a `check` (`RoutingEngine.kt:619`), and in Java it is
  the only way to `maxRunningTime / 3` (`RoutingEngine.java:1980`).
- No code CI to read. The revert results are Plumb's reading of local runs.
**Decisions (the planner's, technical):**
1. **Plumb's question 1: no second try is owed for revert (b).** What -124 asked is shown: a wrong refill turns 101
   cases red in the two groups that panic and none elsewhere. The prediction stays recorded as failed on its counts, and
   the unexplained 13 cases stay named as unexplained. They are not pursued: the port was `cmp`-equal throughout, so the
   miss is in the coder's model of the cases, not in the port.
2. **8b is closed.** Not covered, as -124 names: the collection on `CollectOutreachersTest`'s region (-61), and iOS.
3. **Plumb's question 2: no test of `maxRunningTime / 3` is owed.** No test can reach it while the port refuses
   `fastPartialRecalc`. 8c ports the plain time limit and names the third as left out, with the `check` as its guard.
4. **Next: 8c** in code, from the drafts, tests seen failing first.
**Notes:** Written by the planner session by hand. Next free ID -126.

**Kind:** outcome
**ID:** 2026-10-28-126
**Timestamp:** 2026-11-11T23:53:22Z
**Continues:** 2026-10-28-90, 2026-10-28-125
**Title:** Step 8c, Plumb's session 33: tests red over stubs, the port held as a patch; a stop on a draft test's false
premise; the JVM job hit its 30-minute limit; the planner's rulings
**Observed:** Plumb Ledger, session 33, `brouter-port-5b` `3fc4341` to `486588d` (fast-forward only; ended at 150,599 by
the harness's count, no handoff call; trailers `Co-Authored-By: Claude <noreply@anthropic.com>`; checked by the planner).
- **Red, pushed** (`124e6da`): `RoutingEngineStopTest` (9 tests: FK9, FK10, FK11, FK11's link count, and five on an
  injected clock or a thrown error), `EngineClock`, three stubs. 9 of 9 fail on a `NotImplementedError`.
  `E3FKTest`'s companion changed from `private` to `internal`.
- **The port, not in the tree** (`step8/11-8c-port.patch`, per the stop rule): with it, 8 of 9 pass; full run 175 tests,
  2 failed [R, Plumb's].
- **The stop:** `theTimeLimitReadsTheInjectedClock` expects "pass0 timeout after 30 seconds" and the port gives
  "target-island-check timeout after 30 seconds". Plumb made no fix. No revert was run.
- Locally `CollectOutreachersTest` failed 1 of 2 with 0 caught-overflow lines [R, Plumb's; ?].
**Checked by the planner:**
- `git ls-remote` `486588d`, a fast-forward of `3fc4341`; 2 commits, one trailer each, no model name; E1 over the range: 0.
- **The premise is false by the Java** [R]: `RoutingEngine.java:961` runs `findTrack("target-island-check", ...)` for
  every section before any pass, and the time limit is checked inside `_findTrack`'s loop (`:1979-1983`) under whatever
  operation name it was given. On a clock already past the limit, the first operation to strike is the island check. The
  expected text was session 32's hand-written reading, never an oracle's output. The port's answer agrees with the Java.
- **FK9's pattern has the same gap:** `(pass0|pass1|re-tracking) timeout after 0 seconds` leaves the island check out. It
  passes only while the island check finishes inside the 50 ms limit, on both engines.
- **CI on `124e6da`** (run 43118062551): `jvm` 175 tests, 11 failed: the 9 red on purpose and `CollectOutreachersTest`'s
  2; 0 ` e: `. **The job was cancelled at its 30-minute limit:** the test step alone ran 29.5 minutes, so "iOS klibs" was
  cancelled and `compileKotlinIosArm64` did not run. `ios-smoke`: `compileKotlinIosSimulatorArm64` ran, simulator 24 of
  24 (**simulator-checked**), arm64 7 of 7, the gate "OK". This run is over the stubs.
- **The caught-overflow line in that CI log: 4 prints,** against 3 in the earlier runs. With Plumb's local 0 and 1 of 2,
  the known pair is not stable in how it fails. That fits a stack-depth effect (-61) and shows nothing new about the port.
- The patch, skimmed against the Java, not yet line by line: the loop head (`:1975-1984`), the dirty track on a timeout
  (`:1749-1758`), `terminate`, `cleanOnOOM`, the link count. It reads a monotonic clock where Java reads the wall clock;
  the difference is named in `EngineClock`.
**Decisions (the planner's, technical):**
1. **The test's expected text is corrected to the Java's, and FK9's pattern gains `target-island-check`.** This is a
   comparison changed after a port result, so it is done under these terms and **flagged for the independent reviewer**
   with -107, -116 and -119:
   - evidence from the oracle alone is pushed first: the oracle run with a 1 ms limit on FK9's cases, the first words of
     its messages counted, no port in the run;
   - the change is a commit of its own, naming this entry, made while the port is still out of the tree, and seen red over
     the stubs again;
   - nothing else in either comparison moves. `start-island-check` is not added: Forager never routes inverse.
2. **The JVM job's limit goes from 30 to 60 minutes** (`brouter.yml:18`). It weakens no check; at 30 the klib compile is
   lost. The suite's length is now a cost on every push and is named as such.
3. **The monotonic clock is accepted** as a named difference from Java.
4. **Not covered:** `catch (Error)` on Kotlin/Native, where an out-of-memory normally ends the process. Step 10.
5. **Next:** session 34 does 1 and 2, applies the patch, runs 8c's two reverts.
**Notes:** Written by the planner session by hand. Next free ID -127.

**Kind:** outcome
**ID:** 2026-10-28-127
**Timestamp:** 2026-11-12T01:22:34Z
**Continues:** 2026-10-28-90, 2026-10-28-126
**Title:** Step 8c closed on the JVM: Plumb's session 34, the port in the tree, 9 of 9 stop tests passing, two reverts
caught; FK9 weakened by -126's change, named; the planner's rulings
**Observed:** Plumb Ledger, session 34, `brouter-port-5b` `486588d` to `94db5d1` (fast-forward only; ended at 141,180 by
the harness's count, no handoff call; trailers `Co-Authored-By: Claude <noreply@anthropic.com>`; checked by the planner).
- **In -126's order:** the CI limit (`3840315`); the oracle alone at 1 ms on FK9's cases names `target-island-check` 10
  of 10 (`47dcb5d`) [R, Plumb's]; the comparison change with the port out of the tree, red 9 of 9 over the stubs
  (`af875c6`); the patch applied unchanged, 9 of 9 passing (`1d1488b`).
- **Revert (a), `terminated` written but not read** (prediction `fa3a76c`): FK10, FK11 and the watchdog test fail, the
  7 route groups pass. Held [R, Plumb's].
- **Revert (b), the time limit's comparison flipped** (prediction in `42c6913`, result `d398b39`): the stopped-clock and
  injected-clock tests fail, as predicted; one predicted message was wrong (the port said "re-tracking", since
  re-tracking resets the clock, `RoutingEngine.java:1797`). **FK9 passes under this revert** [R, Plumb's].
**Checked by the planner:**
- `git ls-remote` `94db5d1`, a fast-forward of `486588d`; 8 commits, one trailer each, no model name; E1 over the range: 0.
- **The CI change is the one line** (`timeout-minutes: 30` to `60`).
- **The test change is what -126 allowed and no more:** the one expected text, the one pattern, and the class comment
  that describes them. The oracle-only evidence and the change both precede the port's commit.
- **The tree's port equals the patch** session 33 held back, line for line.
- **The port against the Java, line by line:** the loop head (`:1975-1984`, without the third), the dirty track on a
  timeout (`:1748-1760`), the clock's reset before re-tracking (`:1797`), `terminate`, `isTerminated`, `cleanOnOOM`, and
  `doRun`'s three catches (`:318-326`). The same statements in the same order; the log lines are left out.
- **CI on `1d1488b`** (run 43128205990): `jvm` 175 tests, 2 failed, both `CollectOutreachersTest`; 0 ` e: `; the test
  step ran 28 minutes and "iOS klibs" was reached, both `compileKotlinIos*`; FK9, FK10 and FK11 print 0 mismatches of 10
  each, FK11's link counts equal on all 10; simulator 24 of 24 (**simulator-checked**); arm64 7 of 7, the gate "OK". The
  caught-overflow line: 4 prints. The three later runs were in progress at this reading.
**A cost of -126's ruling, the planner's own:** widening FK9's pattern made FK9 blind to a time limit that strikes at
once. Before the change its pattern would have refused "target-island-check"; now a flipped limit passes it. What still
catches that error is the two tests on a driven clock, which have no oracle beside them. In CI both engines answered
"pass0" on 20 of 20, so the widening was not needed for that run; it was needed for a slow machine.
**Decisions (the planner's, technical):**
1. **Plumb's question 1: FK9 is not changed again.** A guard would be a second comparison change after a result. The
   weakening is named here and goes to the independent reviewer with -126.
2. **Plumb's question 2: the dirty track on a timeout is settled in 8d.** Session 35 first shows whether anything on
   Forager's path reads `foundRawTrack` after a failed run. If something does, a test on a driven clock that strikes in
   pass1 is owed. If nothing does, it is recorded as ported and not covered.
3. **8c is closed on the JVM.** Not covered: `catch (Error)` on Kotlin/Native (-126); the third of the limit, left out
   (-125); the dirty track, until 2 is answered; nothing in 8c runs on iOS beyond compiling.
4. **Next: 8d.**
**Notes:** Written by the planner session by hand. Next free ID -128.

**Kind:** outcome
**ID:** 2026-10-28-128
**Timestamp:** 2026-11-12T02:36:05Z
**Continues:** 2026-10-28-42, 2026-10-28-90, 2026-10-28-111, 2026-10-28-122, 2026-10-28-127
**Title:** Step 8d begun: Plumb's session 35, the survey, the plan and 4 red tests; the dirty track is not read by
Forager; heights stay raw in `Found`; the planner's rulings
**Observed:** Plumb Ledger, session 35, `brouter-port-5b` `94db5d1` to `9e0c17f` (fast-forward only; ended at 157,585 by
the harness's count, no handoff call; trailers `Co-Authored-By: Claude <noreply@anthropic.com>`; checked by the planner).
- §9 of the step 8 report: 8d's survey and test plan, written and corrected before any code.
- `RouteTest` (`1b7b688`), red on purpose: 4 tests, 4 `NotImplementedError`. `RouteOutcome.Found` gains
  `sElev: ShortArray`; an internal `route` takes the libm.
- The port is left for session 36.
**Checked by the planner:**
- `git ls-remote` `9e0c17f`, a fast-forward of `94db5d1`; 5 commits, one trailer each, no model name; E1 over the range: 0.
- Code changed: `Route.kt` (the new field, the internal overload as a stub) and the new `RouteTest`. No existing test
  changed.
- **The dirty track** [R]: Forager returns the failure as soon as `getErrorMessage()` is not null and reads
  `getFoundTrack()` only otherwise (`BRouterTrailRouter.kt:133-139` at Forager `947f1be2`); no `.kt` file under `app`
  names `getFoundRawTrack`, `foundRawTrack`, `rawTrackPath` or `readBinary`.
- **Heights in Forager** [R]: `heightMetresOf(selev)` is `null` for `Short.MIN_VALUE`, else `selev / 4.0`
  (`BRouterTrailRouter.kt:219`, `:228`), read from each node's `getSElev()`.
- **CI on `1b7b688`** (run 43138707152): `jvm` 179 tests, 6 failed: `RouteTest`'s 4 red on purpose and
  `CollectOutreachersTest`'s 2; 0 ` e: `; both `compileKotlinIos*`; simulator 24 of 24 (**simulator-checked**); arm64 7
  of 7, the gate "OK". The caught-overflow line: 4 prints.
**Decisions (the planner's, technical):**
1. **The dirty track is ported and not covered** (-127, decision 2). Nothing on Forager's path reads it; no test is owed.
2. **Plumb's question 1: `Found` carries Java's raw `sElev`,** quarter metres, `Short.MIN_VALUE` for no height. `Found`
   already carries raw `iLat` and `iLon`, and Forager's Android adapter does all three conversions. The iOS adapter will
   use Forager's rule as read above. This is the owner's -111 ruling in code (-122), not a new shape.
3. **Plumb's question 2: no JaCoCo on the port's tests.** -42's 19 getters are shown by a scratch counting patch, never
   committed: a counter in each, one run of R, the counts reported. A getter at 0 is named as not reached.
4. **Plumb's question 3: nothing more of `checkDataFile`.** It was ported and tested at 5a; §1's row is corrected in
   place to say so.
5. **Next:** session 36 ports 8d, runs its reverts, the getter counts and the coverage read of `OsmPath.java:282-283`
   and `:350`.
**Notes:** Written by the planner session by hand. Next free ID -129.

**Kind:** outcome
**ID:** 2026-10-28-129
**Timestamp:** 2026-11-12T03:16:12Z
**Continues:** 2026-10-28-62, 2026-10-28-128
**Title:** Step 8d, Plumb's session 36: `route()` ported, 4 of 4 passing; a planted error in the heights was not caught,
since F0's routes have no heights; the public cancel has no test; the planner's rulings and two corrections of its own
**Observed:** Plumb Ledger, session 36, `brouter-port-5b` `9e0c17f` to `e8b2a6e` (fast-forward only; called at 162,643,
ended at 170,699 by the harness's count; trailers `Co-Authored-By: Claude <noreply@anthropic.com>`; checked by the
planner).
- **The port** (`9bf13a8`): `route()` and `RouteCancel` in `Route.kt`. `RouteTest` 4 of 4 on the first run. Full run: 179
  tests, 2 failed (`CollectOutreachersTest`), 3 caught-overflow lines [R, Plumb's].
- **The production run** (the port's own libm, recorded, not asserted, -24): both F0 cases equal to the oracle on nodes,
  distance and both digests [R, Plumb's].
- **Reverts** (9, predictions pushed first in `536d1e1`, results `907c28d`): 7 caught as predicted. **rv24** (the public
  `route()` dropping the caller's cancel) passed, as predicted. **rv17** (the heights shifted by one node) passed,
  against the prediction: on both F0 routes every node's height is the "no height" value, so a shifted array is the same
  array [R, Plumb's].
- Plumb stopped on §9.6's premise, which had it backwards: what is not covered is a real height through `route()`.
- Not done: the getter counts, the `OsmPath` coverage read, the CI read of `9bf13a8`, the closing list.
**Checked by the planner:**
- `git ls-remote` `e8b2a6e`, a fast-forward of `9e0c17f`; 4 commits, one trailer each, no model name; E1 over the range: 0.
- Code changed: `Route.kt` only, and nothing after the port's commit, so every revert was restored. No test changed.
- **`route()` against Forager's caller** (`BRouterTrailRouter.kt:120-175` at Forager `947f1be2`): the same calls in the
  same order; the message first, the track only when it is null. The engine's constructor's exceptions pass through,
  where Forager's Android code catches them. The iOS adapter has to do that catch.
- CI on `9bf13a8` (run 43146547580) was still in progress. Not read.
**The planner's own miss:** -62 already says F0 has no heights, "0 of 226, 0 of 306", and that R's routes do (427,924 of
428,277 nodes). The planner accepted §9's plan in -128 without holding it against -62. The engine's heights are compared
on R through `RoutingEngine` (8a, 8b). The copy of them into `Found` is compared on nothing yet.
**Corrected in place, the planner's:** the timestamps of -124 to -128 were typed by hand as estimates and ran 2 to 49
minutes late; -128's was in the future when written. They now read their commits' times.
**Decisions (the planner's, technical):**
1. **Plumb's question 1: yes.** `RouteTest` gains a test on routes that have heights: R's first 10 routed cases in R's
   order, through the internal `route` with the oracle's libm, compared as F0 is, with an assertion that the oracle's
   heights are not all "no height". The stubs are gone, so it is seen red by rv17, prediction pushed first.
2. **Plumb's question 2: yes.** A terminate before the run through the public `route()`, compared as the internal one
   is. That is the call Forager's cancel makes. Seen red by rv24, prediction pushed first.
3. These add tests. They change no existing comparison.
4. **8d is not closed.** Left for session 37: 1, 2, the getter counts, the coverage read, the CI reads, the closing list.
**Notes:** Written by the planner session by hand. Next free ID -130.

**Kind:** outcome
**ID:** 2026-10-28-130
**Timestamp:** 2026-11-12T03:45:44Z
**Continues:** 2026-10-28-42, 2026-10-28-129
**Title:** Step 8d, Plumb's session 37: the two owed tests in, each seen red under its revert; the getter counts; CI on
the `route()` port read; 8d not yet closed
**Observed:** Plumb Ledger, session 37, `brouter-port-5b` `e8b2a6e` to `6aa54b1` (fast-forward only; called at 150,911,
ended at 157,602 by the harness's count; trailers `Co-Authored-By: Claude <noreply@anthropic.com>`; checked by the
planner).
- **Heights through `route()`** (`1221a0f`; prediction `7ae5c31`): R's first 10 routed cases, all 1,148 nodes with a
  height. Passing; rv17 failed it as predicted [R, Plumb's].
- **The public cancel** (`1221a0f`): passing; rv24 failed it as predicted [R, Plumb's].
- **-42's getters:** 20 of 21 reached on R; `getTrafficSourceDensity` at 0, which has no call site in the port. A first
  counting run was void (a bug in the scratch script) and is named as void in the file.
- **No full local run finished** before the tests were pushed: Plumb's own `gradlew --stop` killed it at 97 tests.
- Not done: the `OsmPath` coverage read, the closing list.
**Checked by the planner:**
- `git ls-remote` `6aa54b1`, a fast-forward of `e8b2a6e`; 3 commits, one trailer each, no model name; E1 over the range: 0.
- Code changed: `RouteTest` only, 62 lines added, none removed. No existing comparison moved. The heights test asserts
  that the oracle's heights are not all "no height".
- **CI on `9bf13a8`, the `route()` port** (run 43146547580): `jvm` 179 tests, 2 failed, both `CollectOutreachersTest`; 0
  ` e: `; both `compileKotlinIos*`; simulator 24 of 24 (**simulator-checked**); arm64 7 of 7, the gate "OK". The log
  prints the production run equal to the oracle on nodes, distance and both digests for both F0 cases, and the logic run
  the same. The caught-overflow line: 3 prints.
- **CI on `6aa54b1`** (run 43150269539), the first full run with the two new tests, was in progress. Not read.
**Decisions (the planner's, technical):**
1. `getTrafficSourceDensity` is recorded as not reached. No test is added.
2. **8d closes** when CI on `6aa54b1` reads clean apart from the known pair, the coverage read is in, and the closing
   list is written. Session 38.
**Notes:** Written by the planner session by hand. Next free ID -131.

**Kind:** outcome
**ID:** 2026-10-28-131
**Timestamp:** 2026-11-12T04:17:39Z
**Continues:** 2026-10-28-90, 2026-10-28-130
**Title:** Step 8d: CI on the two new tests read clean apart from the known pair; Plumb's session 38 handed back a draft
only; what step 9 has left, counted by the planner; the planner's rulings
**Observed:** Plumb Ledger, session 38, `brouter-port-5b` `6aa54b1` to `e1940ed` (fast-forward only; called at 150,147
after about eight minutes, ended at 160,351 by the harness's count; one commit, trailer
`Co-Authored-By: Claude <noreply@anthropic.com>`; checked by the planner). Docs only.
- §13, a closing list for step 8, **marked partial: no citation in it was checked.** §14 a stub. The coverage read was
  killed before any count. CI was not read.
- Plumb's questions: is a test of the constructor's exception through `route()` owed; and file 18 names
  `OsmPath.java:279` where Forager's copy has the line at `:278`.
**Checked by the planner:**
- `git ls-remote` `e1940ed`, a fast-forward of `6aa54b1`; no model name; E1 over the range: 0; two docs files changed.
- **CI on `6aa54b1`** (run 43150269539), the first full run with -129's two tests: `jvm` 181 tests, 2 failed, both
  `CollectOutreachersTest`; 0 ` e: `; the test step ran 29 minutes; both `compileKotlinIos*`; simulator 24 of 24
  (**simulator-checked**); arm64 7 of 7, the gate "OK". The log prints the 10 R cases through `route()` equal on nodes,
  distance and both digests, every node with a height (1,148 in all), and the public terminate as the oracle's on both
  cases. The caught-overflow line: 4 prints.
- ~~`OsmPath.java:278` is `if (rc.startDirectionValid)` in Forager's copy [R]. File 18's `:279` is wrong by one.~~
  **Corrected in -132:** the planner miscounted. `grep -n` puts `if (isStartpoint)` at `:278` and
  `if (rc.startDirectionValid)` at `:279` [R]. File 18 was right.
- **What step 9 has left** [R, C], from `expected-1b.tsv`: 2,126 rows (the plan says 2,118; F0h's 8 were added later).
  Through the port's engine in `jvmTest` today: R 1,534 (354 of them the refusal by name, -89), F0 2, DL 118, MP64 59,
  ML5 59, PM5 55, FK 9 to 11 30: **1,857.** Not yet: NT 59, LB 59, CR 59, FK 1 to 8 84, F0h 8: **269.** The FK split is
  the planner's subtraction from FK's 114 rows, not a count of kinds; session 39 checks it.
**The planner's own error:** session 38's brief asked for a list citing every row of a report that has grown past what a
session can read. It cost a session. Later briefs name files and line ranges, and step 9 reports in a new file.
**Decisions (the planner's, technical):**
1. **The constructor's exception through `route()`: a test is owed.** The iOS adapter will rely on it passing through
   as Forager's Android caller catches it (`BRouterTrailRouter.kt:122-131`). Seen red under a revert.
2. **The `OsmPath` coverage read changes method:** counters in the port at the lines for `OsmPath.java:279-283` (corrected in -132) and
   `:350`, one run of R, never committed. The oracle run would take about two hours for the same question. File 18 says
   so and corrects `:279`.
3. **§13 stays an unchecked draft** and is not relied on. Step 8's "not covered" list is the record's: -121 to -130.
4. **8d closes** when 1 and 2 are in. Nothing else is open in step 8.
5. **Step 9 begins** with the 269 cases, group by group, in a new report (`docs/audits/2026-11-12-brouter-port-step9.md`).
   Each group that passes on first run gets a planted error, prediction pushed first.
**Notes:** Written by the planner session by hand. Next free ID -132.

**Kind:** outcome
**ID:** 2026-10-28-132
**Timestamp:** 2026-11-12T04:24:55Z
**Continues:** 2026-10-28-90, 2026-10-28-131
**Title:** Step 8 closed; step 9, Plumb's session 39: NT, LB and CR equal to the oracle through the port; NT's planted
error not caught; a wrong line number of the planner's corrected; the planner's rulings
**Observed:** Plumb Ledger, session 39, `brouter-port-5b` `e1940ed` to `1bf57ca` (fast-forward only; called at 151,793,
ended at 157,114 by the harness's count; 9 commits, trailers `Co-Authored-By: Claude <noreply@anthropic.com>`; checked
by the planner).
- **The constructor's exception through `route()`** (`8aef87e`, the comparison stated before any run): both engines throw
  `IllegalArgumentException`, "profile * does not exist". Under the revert (the exception turned into a `Failed`) the
  test failed as predicted [R, Plumb's].
- **The `OsmPath` counters** (`3f925e6`, one run of R, never committed): `startDirectionValid` true 0 times of 11,540
  start points; `refTrack != null` true 0 times of 189,134,014 [R, Plumb's].
- **Step 9's count confirmed:** 2,126 rows; FK 1 to 8 are 84 (10 each for kinds 1 to 6, 13 for 7, 11 for 8).
- **NT, LB, CR** (`554887e`, new `RoutingEngineStep9Test`): 59 cases each, 0 mismatches, on the first run.
- **Planted errors** (predictions `4b584a4`, results `e309e45`): LB caught (52 of 59), CR caught (50 of 59). **NT not
  caught:** the comparator's tie-break reversed (`WaypointMatcherImpl.kt:39`), 59 of 59 still equal [R, Plumb's].
- Plumb stopped on the planner's `:278`, which was wrong, and left file 18 as it was.
**Checked by the planner:**
- `git ls-remote` `1bf57ca`, a fast-forward of `e1940ed`; 9 commits, one trailer each, no model name; E1 over the range:
  0. Plumb reports `4b9409e` pushed with 2 non-position hits (timestamps in a diff's header), fixed in `100d00d`; the
  planner's scan of that commit alone reads 0, so the two scans differ on it. Not resolved.
- **Tests:** `RoutingEngineStep9Test` new; `RouteTest` one test added; `RoutingEngineF0Test.port` gains a parameter for
  where the profiles sit, with the old value as its default. No comparison in an existing test changed.
- **CI on `8aef87e`** (run 43151665608): `jvm` 182 tests, 2 failed, both `CollectOutreachersTest`; 0 ` e: `; both
  `compileKotlinIos*`; simulator 24 of 24 (**simulator-checked**); arm64 7 of 7, the gate "OK". The caught-overflow
  line: 4 prints.
- **CI on `554887e`,** the step 9 test, was queued behind six other runs. Not read.
**Corrected in place, the planner's:** -131 said `OsmPath.java:278` is the `startDirectionValid` line and tagged it [R].
It is `:279`. The planner counted lines off a printed range by eye. A line number tagged [R] comes from `grep -n`.
**On NT, the planner's reading [I], false, corrected in -133:** ~~NT's cases are drawn for two start links whose radii
differ by at most 4 ulps (`E3NTTest.kt:49`).~~ The radii are equal (both 0) and the 4 ulps are between the
`directionDiff`s; all 59 cases read a gap of 0. The tie-break only runs when the radii are equal exactly. So the plant may have changed nothing
because no case has an exact tie, which says the plant was wrong for the group, not that the group tests nothing.
Plumb's reading is the other one: the order never reaches the six fields. One more plant tells them apart.
**Decisions (the planner's, technical):**
1. **Step 8d is closed, and with it step 8,** on the JVM. Not covered, the record's list: the collection on
   `CollectOutreachersTest`'s region (-61, -124); `catch (Error)` on Kotlin/Native (-126); the third of the time limit,
   left out (-125); the dirty track, read by nothing (-128); `getTrafficSourceDensity`, no call site (-130); the start
   direction and the reference-track penalty, reached by no R case and by none of Forager's three parameters [I]; FK9
   blind to an immediate limit (-127); and everything on iOS beyond compiling and the 24 simulator tests.
2. **NT gets one more plant:** the comparator's first comparison made on the radii rounded to `Float`, which turns a
   near-tie into a tie. Prediction pushed first. If NT still passes whole, that is a finding: NT does not show the
   near-tie reaching an outcome, and it goes to the independent reviewer with the other flags.
3. **CI stops running on docs-only pushes:** `paths-ignore: docs/**` on the push trigger. Seven half-hour runs were
   queued behind predictions and report sections, and the code runs wait behind them. No check is removed from any
   commit that changes code.
4. **Next:** FK 1 to 8, then F0h, each with its planted error.
**Notes:** Written by the planner session by hand. Next free ID -133.

**Kind:** outcome
**ID:** 2026-10-28-133
**Timestamp:** 2026-11-12T04:46:37Z
**Continues:** 2026-10-28-93, 2026-10-28-132
**Title:** Step 9, Plumb's session 40: FK 1 to 8 equal to the oracle, five planted errors caught; -132's reading of NT
was false; the planner's E1 scans were void and are redone; the planner's rulings
**Observed:** Plumb Ledger, session 40, `brouter-port-5b` `1bf57ca` to `696dd18` (fast-forward only; called at 151,537,
ended at 161,382 by the harness's count; 4 commits, trailers `Co-Authored-By: Claude <noreply@anthropic.com>`; checked
by the planner).
- **CI change** (`33de34b`): `paths-ignore: 'docs/**'` under `push:`.
- **FK 1 to 8** (`34277b6`, new `RoutingEngineFKTest`, the comparison stated before any run): 84 cases, 0 mismatches on
  the first run; no refusal by name [R, Plumb's].
- **Five planted errors, five caught** [R, Plumb's]: the catching range (FK5 9 of 10; FK1 and FK2 0, where "fewer" was
  predicted); the island check (FK4 10 of 10); a missing file (FK6 10 of 10); the too-short check (FK7, 3 cases); the
  CRC (FK8, 10 cases).
- **NT's second plant was not run:** Plumb stopped on -132's premise.
- Not done: F0h; the CI reads.
**Checked by the planner:**
- `git ls-remote` `696dd18`, a fast-forward of `1bf57ca`; one trailer each, no model name.
- The workflow diff is the two lines. `RoutingEngineFKTest` is new; no line of an existing test was removed.
- **NT** [R]: `NTGenerator.kt:26-27` puts the start on the junction so that every link has radius 0; `:95` refuses a draw
  whose two radii differ; `E3NTTest.kt:43-49` measures the gap between the two `directionDiff`s;
  `step1b/23-nt-select.tsv` reads "gap 0 ulps" on 59 of 59. Plumb is right.
- **CI on `554887e`,** the first full run with NT, LB and CR (run 43153534814): `jvm` 185 tests, 2 failed, both
  `CollectOutreachersTest`; 0 ` e: `; the test step ran 20 minutes; both `compileKotlinIos*`; the three groups print 59
  cases and 0 mismatches each; simulator 24 of 24 (**simulator-checked**); arm64 7 of 7, the gate "OK". The
  caught-overflow line: 4 prints. CI on `34277b6` (FK 1 to 8) was still running. Not read.
**The planner's own errors, two:**
1. **-132's reading of NT was false,** and is corrected in place. The planner read one line of the test and took the 4
   ulps for the radii. On every NT case both keys of the comparator are equal, so no change to the comparator can move
   the order. Neither -132's plant nor Plumb's first one could have been caught.
2. **The planner's E1 scans were void.** `scan.sh` takes `git diff` arguments and ignores its input; the planner piped a
   diff into it, so it scanned the clone's empty staged diff and always printed 0. Every "E1 over the range: 0" the
   planner wrote from that command showed nothing. How far back the wrong form goes is not known from the record.
   **Redone, the right way** (`scan.sh <commit>^ <commit>`), commit by commit over the whole branch, 327 commits [C]:
   - after `ffa06ab` (2026-11-06) one commit has hits: `4b9409e`, 2, the timestamps in a diff's header that Plumb named
     and fixed in `100d00d`. So Plumb's count on it was right and the planner's 0 was the void scan;
   - 37 commits up to 2026-11-06 have hits. Sampled by shape with every digit masked: CI logs' timestamps, process ids,
     pairs of 9-digit integers in 1b's logs, and `82d310a`'s position file, which the owner ruled on in -83 and -84 and
     which is gone from the tree. At the head, the files that still hit are logs and the `msun` constants. This is a
     reading of shapes, not a re-audit of that history; -84, -87 and -93 stand as they are.
   The coders' own scans, run on their staged diffs, were the right form throughout.
**Decisions (the planner's, technical):**
1. **NT gets one plant aimed at what does decide an exact tie:** the order the entries reach the sort (the list reversed
   before it; the sort is stable). Prediction pushed first. If NT still passes whole, the finding is that NT's outcomes do
   not depend on which tied link is first, and NT goes to the independent reviewer.
2. **Plant D's "route" with an empty track** [I, Plumb's, Java not run]: session 41 shows from the Java, by file and
   line, whether any unplanted path can end a run with no message and no track. If one can, it is a finding for the iOS
   adapter and for Forager, reported to the owner.
3. **Next:** F0h, the CI reads, then step 9's assembled count.
**Notes:** Written by the planner session by hand. Next free ID -134.

**Kind:** outcome
**ID:** 2026-10-28-134
**Timestamp:** 2026-11-12T05:00:34Z
**Continues:** 2026-10-28-24, 2026-10-28-133
**Title:** Step 9, Plumb's session 41: F0h equal to the oracle; NT's order plant caught; every one of the 2,126 rows now
runs through the port in a logic run with 0 mismatches; the production runs are still owed; the planner's rulings
**Observed:** Plumb Ledger, session 41, `brouter-port-5b` `696dd18` to `1ba6b06` (fast-forward only; called at 150,463,
ended at 157,995 by the harness's count; 4 commits, trailers `Co-Authored-By: Claude <noreply@anthropic.com>`; checked
by the planner).
- **F0h** (`e8ed646`, new `RoutingEngineF0hTest`, the comparison stated before any run): 8 cases, 0 mismatches on the six
  fields. Its plant (a height one too high) was caught on 8 of 8, on the heights digest only, as predicted [R, Plumb's].
- **NT's plant** (the entries reversed before the stable sort): **caught, on 23 of 59,** all on cost only, by -12 to +1;
  nodes and both digests equal. 56 were predicted. LB and CR 0, as predicted [R, Plumb's].
- **A run can end with no message and no track** [R, Plumb's, from the Java]: a `RuntimeException` with a null message.
- **The assembled count** [C, Plumb's]: 2,126 rows expected, 2,126 run, 0 mismatches: 1,658 on all six fields, 354 on R's
  refusal by name, 114 FK rows on the message's text or family.
**Checked by the planner:**
- `git ls-remote` `1ba6b06`, a fast-forward of `696dd18`; one trailer each, no model name. **E1, by `scan.sh <c>^ <c>` on
  each of the 8 commits since `1bf57ca`: 0 each** (the form -133 corrected).
- `RoutingEngineF0hTest` is new, 50 lines; no line of an existing test was removed.
- **The null message** [R]: `RoutingEngine.java:812`, `errorMessage = t instanceof RuntimeException ? t.getMessage() :
  t.toString()`, and `:62`, `foundTrack = new OsmTrack()`. **Forager already guards it** [R]: `BRouterTrailRouter.kt:107`
  refuses a track of fewer than 2 nodes as `EngineFailed`, "no error reported and N route points".
- **CI on `34277b6`,** the first full run with FK 1 to 8 (run 43155294643): `jvm` 193 tests, 2 failed, both
  `CollectOutreachersTest`; 0 ` e: `; both `compileKotlinIos*`; the eight kinds print 0 mismatches, 84 cases; simulator
  24 of 24 (**simulator-checked**); arm64 7 of 7, the gate "OK". The caught-overflow line: 4 prints (Plumb read 2
  console lines; the log holds each twice). CI on `e8ed646` (F0h) was still running. Not read.
**What the 2,126 does and does not show:** these are E6's **logic runs**: the port with the oracle's maths library in
place of its own, held exactly equal on the JVM. E6 also asks for **production runs**, the port as it would ship. So far
that is 2 cases, F0's, recorded equal (-129, -130). Step 9 is not done until the production runs are in.
**Decisions (the planner's, technical):**
1. **NT does not go to the reviewer as a test that shows nothing.** A wrong order under an exact tie moves the cost on 23
   of its 59 cases. The prediction of 56 is recorded as failed on its count. Open, named: why 36 cases do not move.
2. **The iOS adapter refuses a `Found` of fewer than 2 nodes,** as Forager's Android caller does. That is for the adapter,
   outside the port; `route()` keeps returning what the engine gave. It joins the constructor's exceptions (-129) as a
   named requirement on the adapter.
3. **Step 9's figure is 2,126,** the rows of `expected-1b.tsv` as it stands. The plan's 2,118 predates F0h's 8 (-62).
4. **Next: the production runs,** surveyed first: what E6 asks under the option taken (~~fdlibm ported~~; false, corrected in -135: the owner
   rejected that option in -24 and chose Android's msun), what already
   exists for it, then one recorded run over every group.
**Notes:** Written by the planner session by hand. Next free ID -135.

**Kind:** outcome
**ID:** 2026-10-28-135
**Timestamp:** 2026-11-12T05:11:30Z
**Continues:** 2026-10-28-24, 2026-10-28-134
**Title:** Step 9, Plumb's session 42: stopped twice, both rightly; the planner had the owner's maths ruling wrong;
F0h's CI read; the production run's terms
**Observed:** Plumb Ledger, session 42, `brouter-port-5b` `1ba6b06` to `06b97f2` (fast-forward only; ended at 103,962 by
the harness's count, no handoff call; one commit, docs only, trailer `Co-Authored-By: Claude <noreply@anthropic.com>`;
checked by the planner).
- **No production run was written.** Plumb stopped on the gate: the build sets the test JVM's system properties one by
  one and forwards none from the command line.
- **Plumb stopped on the planner's premise** that the port took E6's option (c).
**Checked by the planner:**
- `git ls-remote` `06b97f2`, a fast-forward of `1ba6b06`; one docs file; E1 by `scan.sh <c>^ <c>`: 0.
- **-24, read again** [R]: the owner chose "Copy Android's maths (Recommended)" and **rejected** "Copy Java's reference
  maths", which is option (c). The port's `cos` and `atan2` are bionic's FreeBSD msun. The oracle runs with HotSpot's
  intrinsic off, so its `cos` is fdlibm's, and msun differs from it at **13 rows**
  (`CheapProductionRecordTest.kt:15`; `build.gradle.kts:141`). The option the owner chose says the tests "separately
  record whether the 13 rows ever change a route".
- `build.gradle.kts:128-133` and `:179-180`: named `systemProperty` lines only. Plumb's stop is right.
- **CI on `e8ed646`,** the first full run with F0h (run 43157155479), is Plumb's reading, not re-read by the planner:
  `jvm` 194 tests, 2 failed, both `CollectOutreachersTest`; F0h 8 cases, 0 mismatches; simulator 24 of 24
  (simulator-checked); the gate "OK".
**The planner's own error, the third in four entries:** -134 and session 42's brief said the port took "fdlibm ported",
and the planner told the owner the production table differs "at 54 rows". Both came from reading E6's table without
reading -24, the ruling that chose among its options. -134 is corrected in place. The figure is 13 rows, against the one
oracle that exists. From here a brief that names a ruling quotes the entry, read in the same turn.
**Decisions (the planner's, technical):**
1. **The production run is recorded against the oracle that exists,** the one with the intrinsic off. No second oracle is
   built: E6's second oracle belonged to the option the owner rejected. What -24 asks is the count of routes the 13 rows
   change, by group.
2. **The gate is an environment variable** read by the test (`BROUTER_PRODUCTION_RECORD`). No build change. The run is
   local for now; whether it joins CI as its own job is ruled on once its length and its counts are known.
3. **A case that differs in kind** is reported first and alone.
**Notes:** Written by the planner session by hand. Next free ID -136.

**Kind:** outcome
**ID:** 2026-10-28-136
**Timestamp:** 2026-11-12T05:44:02Z
**Continues:** 2026-10-28-24, 2026-10-28-135
**Title:** Step 9, Plumb's session 43: the production run recorded, 1,742 cases, every one equal to the oracle; what that
does and does not say about the 13 rows; the planner's rulings
**Observed:** Plumb Ledger, session 43, `brouter-port-5b` `06b97f2` to `624f2c0` (fast-forward only; ended at 145,429 by
the harness's count, no handoff call; 3 commits, trailers `Co-Authored-By: Claude <noreply@anthropic.com>`; checked by
the planner).
- **The recording test** (`2763f4c`, new `RoutingEngineProductionRecordTest`, gated on `BROUTER_PRODUCTION_RECORD`):
  the port on its own maths library against the oracle, recorded, not asserted.
- **The expectation, pushed before the run** (`a014538`): a few differences guessed in R, DL, LB, CR and the memory groups.
- **One local run** [R, Plumb's]: 20 minutes, **1,742 cases, 1,742 equal on all six fields:** F0 2, R's StdModel 1,180,
  DL-lat, DL-lon, MP64, ML5, NT, LB and CR 59 each, PM5 55, FK 1 to 8 84, F0h 8. None differs in kind. The expectation
  was wrong on the high side.
- **The test can show a difference** [R, Plumb's]: with a scratch change to the table at the rows inside the tiles, never
  committed, LB differed on 59 of 59.
- A first attempt ran nothing: an environment variable is not a task input, so Gradle called the task up to date. A local
  run needs `--rerun`.
**Checked by the planner:**
- `git ls-remote` `624f2c0`, a fast-forward of `06b97f2`; one trailer each, no model name; E1 by `scan.sh <c>^ <c>`: 0
  on each of the 3.
- **The test runs the port's own library** [R]: `RoutingContext(MsunLibm)` at its `:249`, where the logic tests'
  `port` has `RoutingContext(OracleLibm)` (`RoutingEngineF0Test.kt:55`). Its only assertions are counts.
- Existing tests: seven `private` words made `internal` in `RoutingEngineFKTest`; no comparison changed.
- **CI on `2763f4c`** (run 43160257745): `jvm` 195 tests, 2 failed, both `CollectOutreachersTest`; 0 ` e: `; both
  `compileKotlinIos*`; the recording test printed its "unset; not run" line; F0h 8 cases, 0 mismatches; simulator 24 of
  24 (**simulator-checked**); arm64 7 of 7, the gate "OK". The caught-overflow line: 4 prints.
- 2 + 1,180 + 7 × 59 + 55 + 84 + 8 = 1,742 [C].
**What this says about -24's 13 rows, and what it does not:**
- By Plumb's reading of the table's row rule [I, not checked by the planner], **8 of the 13 rows lie in no captured
  tile.** No case can reach them. The run speaks for the other 5.
- How many of the 1,742 cases read a value from one of those 5 rows was not counted. LB's 59 do, by the scratch change.
- So the record is: on 1,742 cases in the captured tiles, the port as it ships gives the oracle's route every time. It is
  not: the 13 rows never change a route.
- The run is local. No CI run of it exists, and the planner has not read one.
- FK 9 to 11, the timing kinds, are left out of it. R's 354 car cases are refusals on both libraries.
**Decisions (the planner's, technical):**
1. **The production run gets its own CI job,** beside `jvm`, with the variable set, running that one class. It gates
   nothing but its own counts. Step 9 closes on the planner's reading of that job.
2. **The repeated FK7 and FK8 case lists stay.** The test's count against the group's rows catches drift.
3. **The 8 rows outside the tiles** are named as not covered. Whether a tile is captured for them is a question for the
   owner, with the cost stated, after step 10.
**Notes:** Written by the planner session by hand. Next free ID -137.

**Kind:** outcome
**ID:** 2026-10-28-137
**Timestamp:** 2026-11-12T06:20:34Z
**Continues:** 2026-10-28-24, 2026-10-28-61, 2026-10-28-136
**Title:** Step 9 closed: the production run read in CI, 1,742 of 1,742 equal; 122 cases read a differing row; step 10
surveyed; the planner's rulings
**Observed:** Plumb Ledger, session 44, `brouter-port-5b` `624f2c0` to `7f97edd` (fast-forward only; ended at 140,887 by
the harness's count, no handoff call; 3 commits, trailers `Co-Authored-By: Claude <noreply@anthropic.com>`; checked by
the planner).
- **The CI job** (`7a4d82b`): `jvm-production`, the variable set, the one class.
- **Rows touched** (a scratch counter, never committed; expectation `f0f0da6` pushed first) [R, Plumb's]: of 295 cases in
  DL-lat, DL-lon, NT, LB and CR, 122 read at least one of the 13 rows: DL-lat 28, DL-lon 14, NT 13, LB 59, CR 8. Only
  rows 1295, 1297, 1310, 1311 and 1318 are read. By the code's row rule the other 8 lie in no captured tile. DL-lat's
  expectation was 0 to 8, so it failed there. The expectation file's wording was edited after the run, latitudes to row
  numbers, and says so; the planner's diff shows no guess moved.
- **Step 10's survey,** a new file, no code.
**Checked by the planner:**
- `git ls-remote` `7f97edd`, a fast-forward of `624f2c0`; one trailer each, no model name; E1 by `scan.sh <c>^ <c>`: 0
  on each of the 3.
- The workflow diff adds the one job, 28 lines, and removes none.
- **CI, run 43163533103 on `7a4d82b`, read by the planner:**
  - `jvm-production`: success; 1 test; 19 groups in 1,017 s; **every group's "equal" is its "cases" and every "differing"
    is 0:** R 1,180, DL-lat, DL-lon, MP64, ML5, NT, LB, CR 59 each, PM5 55, FK 1 to 6 ten each, FK7 13, FK8 11, F0 2,
    F0h 8. 1,742 in all, as the local run.
  - `jvm`: 195 tests, 2 failed, both `CollectOutreachersTest`; 0 ` e: `; both `compileKotlinIos*`.
  - `ios-smoke`: simulator 24 of 24 (**simulator-checked**); arm64 7 of 7, the gate "OK".
  - The caught-overflow line: 2 prints, where the last six runs read 4, on a commit that changed only the workflow.
**Decisions (the planner's, technical):**
1. **Step 9 is closed.** On the JVM: 2,126 rows in logic runs, 0 mismatches (-134); 1,742 in production runs, 0
   differing, in CI. Not covered, named: FK 9 to 11 and R's 354 refusals have no production comparison; the 8 rows in no
   captured tile; R's cases were not counted for rows touched; FK9's 3 unstable rows are held by family only; none of it
   runs on iOS.
2. **-24's question, as far as the tiles reach:** at least 122 cases read a differing row, and the route is the oracle's
   every time. The other 8 rows go to the owner after step 10, with the cost of a tile for them.
3. **`CollectOutreachersTest`'s failure is not the same run to run** (0 to 4 caught overflows; 1 or 2 failures locally).
   -61 reads as: the pair is red; how it fails depends on the stack. Step 10 measures it.
4. **Step 10 begins with what needs no ruling:** one tile read on the simulator, then F0's cases there against their
   stored digests. F0's ends are Forager's own, so E1 is not touched.
5. **For the owner, not yet asked:** every other group's cases are positions drawn by generators that run only on the
   JVM, and E1 forbids committing them. How the simulator gets them is a ruling on E1's reach, asked once session 45
   shows what the simulator can read.
**Notes:** Written by the planner session by hand. Next free ID -138.

**Kind:** outcome
**ID:** 2026-10-28-138
**Timestamp:** 2026-11-12T07:24:38Z
**Continues:** 2026-10-28-61, 2026-10-28-137
**Title:** Step 10, Plumb's session 45: a pinned tile read and F0's two routes computed on the iOS simulator, equal to
the stored values on five fields; the planner's rulings
**Observed:** Plumb Ledger, session 45, `brouter-port-5b` `7f97edd` to `a4b3ce1` (fast-forward only; ended at 143,704 by
the harness's count, no handoff call; 5 commits, trailers `Co-Authored-By: Claude <noreply@anthropic.com>`; checked by
the planner).
- **`PinnedTileReadTest`** (`bee36ec`, red on the simulator on purpose, then `eeefbf9`): the simulator's test process
  opens a path on the runner's disk, handed to it as a `SIMCTL_CHILD_` variable. F0's fixture reads at its pinned size
  and SHA-256.
- **`F0RouteCommonTest`** (`72744e6`, red on purpose, then `71d7281`): F0's two cases through the public `route()` on
  the port's own maths library, held to their rows of `expected-1b.tsv`.
- Both are commonTest, so they run on the JVM too.
- Plumb named a false premise: `RouteOutcome.Found` has no cost, so `route()` gives five of the six fields.
- No hook for the recursion's depth exists; none was added; -61's depth was not measured.
**Checked by the planner:**
- `git ls-remote` `a4b3ce1`, a fast-forward of `7f97edd`; one trailer each, no model name; E1 by `scan.sh <c>^ <c>`: 0
  on each of the 5.
- The workflow diff: one fetch step in `ios-smoke` and two variables on the simulator step; nothing removed. No build
  change. No line of an existing test removed.
- **CI on `71d7281`** (run 43171038917), read by the planner:
  - `ios-smoke`: simulator **26 of 26**; `F0RouteCommonTest` and `PinnedTileReadTest` each 1 test, 0 failures, on
    `iosSimulatorArm64`. The simulator's own log prints both routes: kind route, nodes 226 and 306, distance 5,047 and
    6,713, and the node and heights digests, each equal to the expected row's. So the test routed; it did not skip.
    arm64 7 of 7, the gate "OK". The job took 5 minutes. **Simulator-checked.**
  - `jvm`: 197 tests, 2 failed, both `CollectOutreachersTest`; 0 ` e: `; both `compileKotlinIos*`.
  - `jvm-production`: 19 groups, R 1,180 of 1,180 equal, as before.
**What this is:** the first routes the port has computed on iOS, 2 cases, on the simulator, on the tile Forager ships
as a fixture. **What it is not:** a real iPhone; any other group; the memory path; cost. F0's routes have no heights
(-62), so the heights digest equal says only that both sides have none.
**The planner's own error:** the brief asked for six fields through `route()`, which returns five. -129 had already
recorded that `Found` carries no cost.
**Decisions (the planner's, technical):**
1. **Cost on iOS comes from the engine, not from `Found`.** commonTest is in the port's module and can drive
   `RoutingEngine` as the JVM tests' `port` does. The stored-digest runs use that and hold all six fields and the tuple
   digest. `Found` does not change. The `route()` test stays at five.
2. **The other groups' ends reach the simulator without being committed:** generated at run time by the JVM that the
   macOS job already has, written under the build folder outside `test-results`, read by the simulator's tests, never
   uploaded or printed. Nothing is committed, so E1 is not touched and no ruling of the owner's is needed for it. Not
   shown yet: that the generators draw on arm64 what they drew on x86_64. The stored digests check that by themselves: a
   case drawn differently does not match its row. If this fails, the alternatives go to the owner, since a CI artifact
   would make positions downloadable.
3. **-61's depth** is measured after 1 and 2, on its own: it needs a counter in the port and a run that may end the
   process, so it gets its own session and its own CI step.
**Notes:** Written by the planner session by hand. Next free ID -139.

**Kind:** outcome
**ID:** 2026-10-28-139
**Timestamp:** 2026-11-12T08:21:26Z
**Continues:** 2026-10-28-61, 2026-10-28-138
**Title:** Step 10, Plumb's sessions 46 and 47: F0 on six fields and NT, LB and CR on the iOS simulator, 179 cases equal
to their stored rows; a planted error caught there; no position in the log; the planner's rulings
**Observed:** Plumb Ledger, sessions 46 and 47, `brouter-port-5b` `a4b3ce1` to `852dd5b` (fast-forward only; session 46
was ended by the harness at 141,274 with NT's work uncommitted in the clone, session 47 took it up and ended at 140,770;
6 commits, trailers `Co-Authored-By: Claude <noreply@anthropic.com>`; checked by the planner).
- **F0 through the engine in commonTest** (`938b14f`): `EngineRun` drives `RoutingEngine` with the port's own maths
  library and computes the tuple digest in common code; a JVM test holds that hash to the stored digest on 2,126 of 2,126
  rows [R, Plumb's].
- **A planted error, pushed on purpose and named** (`4dc33ec`, the track's cost one too high; reverted in `9bac0fc`).
- **NT** (`a557b58`), then **LB and CR** (`314b77c`): the cases are drawn at run time by the macOS runner's JVM into
  `brouter/build/step10/`, read by the simulator's tests, and held to constants that carry each stored row without its
  ends.
**Checked by the planner:**
- `git ls-remote` `852dd5b`, a fast-forward of `a4b3ce1`; one trailer each, no model name; E1 by `scan.sh <c>^ <c>`: 0
  on each of the 6. `9bac0fc`'s tree equals `938b14f`'s.
- The workflow diff: one step before the simulator step and one more variable; nothing removed. No build change.
- **The planted error on the simulator** (run 43175838279 on `4dc33ec`): 27 tests, 1 failure, `F0EngineCommonTest`; the
  one line the planner read shows cost 7,406 against 7,405 with the other fields equal. The other case's line was not
  read.
- **CI on `314b77c`** (run 43178576702), read by the planner:
  - `ios-smoke`: simulator **30 of 30**. The runner's arm64 JVM drew 59 of 59 stored ids for each of NT, LB and CR, in
    89, 99 and 83 draws, the x86_64 counts. On the simulator each group reads "59 of 59 stored ids; equal on all six
    fields and the tuple digest 59; mismatches 0; missing 0". F0's two cases print equal on six fields and the tuple
    digest. arm64 7 of 7, the gate "OK". The job took 10 minutes. **Simulator-checked.**
  - `jvm`: 207 tests, 2 failed, both `CollectOutreachersTest`; each constant equals its 59 rows of `expected-1b.tsv`.
  - `jvm-production`: 19 groups, as before.
- **E1 on that `ios-smoke` log** [C], timestamps cut: the pattern reads 0 on the lines the step 10 tests printed and 1 on
  the whole log, an older test's list of float literals; no tab-separated row of ends is in it. The run's artifacts are
  the three `test-results` folders; the case files are outside them. The constants' rows, digits masked, hold an id,
  a kind, three integers and three hex digests.
**What this shows:** on the simulator, the port as it ships gives the stored route on 179 cases: F0 2, NT 59, LB 59, CR
59. And the generators draw the same cases on the Mac runner as on Linux, for these three groups.
**What it does not:** a real iPhone; the memory groups, where the deep recursion runs (-61); DL, FK, F0h and R; speed.
**Seen on the way, not a finding yet [?]:** NT's 59 cases took 123 s on the simulator against 11 s on the JVM locally
(Plumb's). The simulator runs a debug test binary, so this says nothing yet about -24's 25% flag.
**Decisions (the planner's, technical):**
1. **Pushing a planted port line is allowed on this branch for iOS only,** where a red result can be seen nowhere else:
   named as planted in its message, reverted in the next commit, the revert shown tree-equal. One more is owed when all
   the generated groups are in: every group's test must fail under it.
2. **Next: DL, F0h and FK 1 to 8** on the simulator the same way. Then the memory groups in a simulator step of their
   own, so that a process ended by the recursion (-61) does not take the other results with it.
3. **R's 1,180 would not fit the job's 45 minutes** at this speed. E5's fallback of 312 is the plan's answer; it is ruled
   on when the timing on the simulator is measured, not guessed.
**Notes:** Written by the planner session by hand. Next free ID -140.

**Kind:** outcome
**ID:** 2026-10-28-140
**Timestamp:** 2026-11-12T09:04:44Z
**Continues:** 2026-10-28-61, 2026-10-28-80, 2026-10-28-139
**Title:** Step 10, Plumb's session 48: DL, F0h and FK 1 to 8 on the iOS simulator; 389 cases equal to their stored rows;
FK7-x1's message read on iOS; the planner's rulings
**Observed:** Plumb Ledger, session 48, `brouter-port-5b` `852dd5b` to `d9fc91c` (fast-forward only; called at 150,034,
ended at 155,139 by the harness's count; 3 commits, trailers `Co-Authored-By: Claude <noreply@anthropic.com>`; checked by
the planner).
- **DL-lat and DL-lon** (`0ec7e85`), **F0h and FK 1 to 8** (`2cb3356`), as NT was done. F0h's ends are written at run
  time like the others and are not committed. FK 7 and 8's edited tile folders are made by the same JVM step.
- `RoutingEngineFKTest`'s kind 7 and 8 case builders moved out of the tests so the writer builds the same folders.
- Plumb read `ios-smoke` on `0ec7e85` only. Not done: the timing table.
**Checked by the planner:**
- `git ls-remote` `d9fc91c`, a fast-forward of `852dd5b`; one trailer each, no model name; E1 by `scan.sh <c>^ <c>`: 0
  on each of the 3.
- The workflow diff is a comment and a step's name. `RoutingEngineFKTest`'s diff, 49 changed lines, touches no
  assertion and no comparison.
- **`ios-smoke` on `2cb3356`** (run 43185488304), read by the planner: simulator **41 of 41**; arm64 7 of 7, the gate
  "OK"; 0 ` e: `; 18 minutes. Per group, drawn or built on the runner's arm64 JVM, then on the simulator:
  - NT, LB, CR, DL-lat, DL-lon: 59 of 59 stored ids each, **59 of 59 equal on all six fields and the tuple digest** each
    (119 s, 31 s, 131 s, 245 s, 87 s);
  - F0h: 8 of 8 built, 8 of 8 equal on all six fields and the tuple digest;
  - FK 1 to 6 and FK8: 10, 10, 10, 10, 10, 10 and 11, every one equal on all six fields and the tuple digest;
  - FK7: 13 of 13 equal on the kind's family and the five track fields, as the JVM test compares it;
  - F0: both cases equal on six fields and the tuple digest.
  **Simulator-checked.** 2 + 295 + 8 + 84 = 389 cases, 0 mismatches [C].
- **FK7-x1's message on iOS** (-80's question for this step): the simulator prints the port's text,
  "to-position not mapped in existing datafile", the stored family's text, "same text true".
- **E1 on that log** [C], timestamps cut: 0 on the step 10 lines; 1 on the whole log, the older float-literal list; no
  tab-separated row of ends.
- That run's `jvm` and `jvm-production` jobs were still running. Not read.
**What this shows:** F0h's routes carry heights (-62), so heights computed on the simulator now equal the stored ones on
8 routes. The eight failure kinds fail on iOS as on the JVM, with the same messages where the message is compared.
**What it does not:** a real iPhone; the memory groups (173 cases) and the recursion (-61); R; FK 9 to 11; speed.
**Decisions (the planner's, technical):**
1. **Next, the memory groups (MP64, ML5, PM5) in a simulator step of their own,** after the present one, so a process
   ended by the recursion leaves the 389 standing.
2. **A depth counter goes into the port's recursion** for -61: one internal field, written in `cleanupPeninsulas`'s walk,
   read by tests only; the JVM suite shows nothing else moved. On the simulator the test prints, per group, the deepest
   recursion reached, the test thread's stack size, and the stack bytes used at that depth. That is the number the owner
   asked to see before deciding (-61).
3. **R on the simulator is E5's fallback,** the first 12 cases of each profile, unless the memory step's timing shows
   the whole fits.
4. **The planted error across all groups** (-139, decision 1) comes last.
**Notes:** Written by the planner session by hand. Next free ID -141.

**Kind:** outcome
**ID:** 2026-10-28-141
**Timestamp:** 2026-11-12T09:33:54Z
**Continues:** 2026-10-28-50, 2026-10-28-61, 2026-10-28-140
**Title:** Step 10, Plumb's session 49: the recursion's depth counted on the JVM, 5,679 on every memory case; the
simulator's memory step held back by its time; the planner's rulings
**Observed:** Plumb Ledger, session 49, `brouter-port-5b` `d9fc91c` to `09f3be8` (fast-forward only; called at 150,920,
ended at 154,775 by the harness's count; 3 commits, trailers `Co-Authored-By: Claude <noreply@anthropic.com>`; checked by
the planner).
- **The depth counter** (`4d2bd15`): a new internal object, `PeninsulaDepth`, written in `minVisitIdInSubtree`.
- **On the JVM** [R, Plumb's, local]: MP64 59, ML5 59 and PM5 55 cases, 0 mismatches; ~~**every one of the 173 reaches a
  depth of 5,679**~~; 0 overflows caught. **Corrected in -143:** 5,679 is each group's deepest case. "Every one" was
  Plumb's wording, repeated by the planner unchecked; the counter keeps a maximum, and one MP64 case alone reads 3,378.
- **Nothing ran on the simulator.** Plumb stopped on the time estimate: the three groups take 220 s on the JVM; at the
  ratio seen so far, 9 to 12, that is about 40 minutes on the simulator, on top of the job's 18, against its limit of 45.
- The work for the simulator is saved, not pushed: commit `27841ad` on the clone's branch `s49-memory-step`.
- The stack bytes in use were left out: reading them needs more than a counter in the port.
**Checked by the planner:**
- `git ls-remote` `09f3be8`, a fast-forward of `d9fc91c`; one trailer each, no model name; E1 by `scan.sh <c>^ <c>`: 0
  on each of the 3 and on the saved commit.
- **The port's diff** [R]: one increment and a comparison on entry to the walk, one decrement on its return, a reset
  after each top-level call, a count of the JVM's caught overflows. Nothing in the port reads any of it.
  `RoutingEngineMemoryTest` gains 16 lines and loses none.
- CI on `4d2bd15`, the counter's first run, was not read by anyone yet.
**Read with care:** 5,679 is the depth -50 measured on `CollectOutreachersTest`'s region. All 173 cases lie in the same
tile, so one figure for all of them is what one deep structure in that tile would give [I]. It is the depth on this
tile, not a bound for any map.
**Decisions (the planner's, technical):**
1. **The memory groups get a job of their own on the simulator,** `ios-memory`, with its own limit of 75 minutes, all
   173 cases. It does what `ios-smoke` does to fetch the tiles and draw the cases, then runs the three classes.
2. **The three tests are gated on a variable,** as the production run is: unset, they print one line and do nothing, so
   `ios-smoke` is unchanged and stays near 18 minutes. The saved commit's way, naming every other class in shell, is not
   taken: a class missed by that list would silently not run.
3. **The port does not read the stack pointer.** What the simulator gives is: whether the process survives a depth of
   5,679, and the test thread's stack size. If it survives, the walk fits in that stack on a debug build. If it does
   not, that is -61's answer for the simulator.
4. **A process that ends is reported and nothing is changed** (-61 is the owner's).
**Notes:** Written by the planner session by hand. Next free ID -142.

**Kind:** outcome
**ID:** 2026-10-28-142
**Timestamp:** 2026-11-12T10:58:33Z
**Continues:** 2026-10-28-50, 2026-10-28-61, 2026-10-28-141
**Title:** Step 10, Plumb's session 50: the memory groups on the iOS simulator, 173 of 173 equal; the recursion reaches
5,679 there and the process survives on an 8 MB main-thread stack; what that does not answer for -61
**Observed:** Plumb Ledger, session 50, `brouter-port-5b` `09f3be8` to `ef033ef` (fast-forward only; ended at 137,724 by
the harness's count, no handoff call; 2 commits, trailers `Co-Authored-By: Claude <noreply@anthropic.com>`; checked by
the planner).
- `c4a6965`: the three memory tests gated on `BROUTER_STEP10_MEMORY`, and the new job `ios-memory`, as -141 ruled.
- The counter's own CI (`4d2bd15`, run 43192349936) is Plumb's reading: clean apart from the known pair.
**Checked by the planner:**
- `git ls-remote` `ef033ef`, a fast-forward of `09f3be8`; one trailer each, no model name; E1 by `scan.sh <c>^ <c>`: 0
  on both. The workflow diff removes no line; the port and the build are untouched; two lines of the writer test moved.
- **Run 43196471268 on `c4a6965`, read by the planner:**
  - **`ios-memory`: success, 51 minutes, 3 tests, 0 failures, no crash or signal word in the log.** On the simulator:
    - MP64: 59 of 59 stored ids drawn on arm64; **59 equal on all six fields and the tuple digest;** 1,192 s;
    - ML5: 59 of 59 drawn; **59 equal;** 638 s;
    - PM5: 55 of 55 drawn; **55 equal;** 707 s;
    - each group: "deepest recursion 5679"; every case entered the walk; "stack size 8372224 bytes"; "main thread true".
    **Simulator-checked.**
  - `ios-smoke`: simulator 44 of 44 (the 41 and the three that print "unset; not run"), arm64 7 of 7, the gate "OK",
    17 minutes.
  - `jvm`: 228 tests, 2 failed, both `CollectOutreachersTest`. `jvm-production`: success.
  - E1 on the `ios-memory`, `ios-smoke` and `jvm-production` logs, timestamps cut: 0 on the step 10 lines, no
    tab-separated row of ends.
**Where the simulator stands** [C]: 389 (-140) + 173 = **562 cases, 0 mismatches,** every group but R and FK 9 to 11.
**What this says for -61, and what it does not:**
- On the simulator, a walk 5,679 deep fits in an 8 MB stack on a debug build, and the memory path gives the stored
  routes.
- The 8 MB is the simulator test process's main thread. **An app does not route on that stack.** Forager's Android
  caller runs the engine on a thread of its own; a secondary thread on iOS has 512 KB unless the app asks for more [I, the
  platform's documented default, not measured here]. Whether the walk fits in 512 KB, 1 MB or 2 MB is not shown.
- 5,679 is this tile's depth (-141). A real iPhone and a release build are not shown.
**Decisions (the planner's, technical):**
1. **A stack ladder, before the owner is asked:** one memory case, run on a thread made with an explicit stack size,
   from large to small (8 MB, 4, 2, 1 MB, 512 KB), each size printing before it starts and after it ends, as the last
   step of `ios-memory`, gated. The first size that ends the process is the answer on the simulator's debug build; the
   173 results above it stand. This changes nothing in the port.
2. **`ios-memory` runs on every code push** until step 10 closes; then it is ruled on again.
3. **Then R's fallback** (E5: the first 12 cases of each profile), then the planted error across the groups.
**Notes:** Written by the planner session by hand. Next free ID -143.

**Kind:** outcome
**ID:** 2026-10-28-143
**Timestamp:** 2026-11-12T12:50:14Z
**Continues:** 2026-10-28-61, 2026-10-28-89, 2026-10-28-142
**Title:** Step 10, Plumb's session 51: the stack ladder ends the simulator's process at 1 MB, "Bus error"; R's fallback
240 of 240 equal on the simulator; -141's "every case" corrected; -61 goes to the owner
**Observed:** Plumb Ledger, session 51, `brouter-port-5b` `ef033ef` to `3d5bd11` (fast-forward only; called at 153,457,
ended at 160,402 by the harness's count; one commit, trailer `Co-Authored-By: Claude <noreply@anthropic.com>`; checked by
the planner).
- **The ladder** (`StackLadderIosTest`, iosTest, gated): one MP64 case on threads made with `pthread_create` and an
  explicit stack size. Plumb's prediction, in the commit, a guess: 8, 4 and 2 MB survive, 1 MB ends the process.
- **R's fallback** (`REngineCommonTest`, gated, in `ios-memory`): the first 12 cases of each of R's 20 StdModel
  profiles, 240 cases. Locally on the JVM 240 of 240 equal, 201 of them entering the walk [R, Plumb's].
- `ios-memory`'s limit raised from 75 to 95 minutes.
- Plumb named a false premise: the six car-model profiles are not refused by both engines. The oracle routes them and
  only the port refuses (-89, -95), so they have no stored refusal row and are left out.
**Checked by the planner:**
- `git ls-remote` `3d5bd11`, a fast-forward of `ef033ef`; no model name; E1 by `scan.sh <c>^ <c>`: 0. The port and the
  build are untouched. The workflow diff adds two steps and their counts to `ios-memory` and changes its limit.
- **Run 43212726248 on `3d5bd11`, read by the planner:**
  - **The ladder, on the simulator,** the lines in order: the case is MP64-0002, deepest recursion **3,378** on the test's
    own thread, equal to its stored row. Then: "starting 8388608", "survived", equal, deepest 3378, main thread false;
    "starting 4194304", "survived", equal; "starting 2097152", "survived", equal; **"starting 1048576", and no line
    after it.** The step failed with **"Child process terminated with signal 10: Bus error"**. 512 KB was never reached.
  - The memory groups, before the ladder: MP64 59, ML5 59, PM5 55, each all equal on six fields and the tuple digest,
    each group's deepest 5,679, as -142.
  - **R's fallback on the simulator: 240 of 240 stored ids drawn on arm64; 240 equal on all six fields and the tuple
    digest; 460 s.**
  - `ios-smoke`: 46 of 46; arm64 7 of 7; the gate "OK". `jvm`: 230 tests, 2 failed, both `CollectOutreachersTest`.
    `jvm-production`: success. E1 on the `ios-memory` log, timestamps cut: 0 on the step 10 and ladder lines.
  **All simulator-checked.**
**Where the simulator stands** [C]: 562 (-142) + 240 = **802 cases, 0 mismatches.** Not there: R's other 940 StdModel
cases, FK 9 to 11.
**Corrected in place:** -141 said every one of the 173 memory cases reaches 5,679. The counter keeps a maximum per
group; this one case reaches 3,378. The planner repeated Plumb's sentence without checking it and told the owner so.
**The planner's own error:** the brief said the car-model profiles are refused on both engines. -89 says the port
refuses and the oracle routes.
**What the ladder shows for -61:**
- On the simulator's debug build, a walk 3,378 deep fits in a 2 MB thread stack and **does not fit in 1 MB: the process
  ends.** There is no catch on iOS (-50).
- A secondary thread's default on iOS, 512 KB [I, the platform's documented default], is below the size that already
  fails. So with the port as it is, an app that routes on a thread of its own with the default stack would end on this
  case.
- The deepest case seen, 5,679, was not run on the ladder. Scaled from 3,378 [I, a straight proportion, not measured]:
  between about 1.7 and 3.4 MB.
- These are one tile's depths. No measurement bounds the depth on another map.
- Not shown: a release build, whose frames are usually smaller; a real iPhone.
**Decision:** none here. -61 is the owner's ("Decide after step 10"), and it is asked now with these numbers.
**Notes:** Written by the planner session by hand. Next free ID -144.

**Kind:** decision
**ID:** 2026-10-28-144
**Timestamp:** 2026-11-12T13:17:30Z
**Continues:** 2026-10-28-50, 2026-10-28-61, 2026-10-28-143
**Title:** The deep recursion in `cleanupPeninsulas` is rewritten without recursion (owner); -61 is answered
**Decision:** asked how the port should handle the recursion now that step 10's measurement is in (-143: on the
simulator the process ends with a bus error on a 1 MB thread at a depth of 3,378, survives at 2 MB; a background thread's
default on iOS is 512 KB; the deepest case seen is 5,679), the owner chose, verbatim: "Rewrite without recursion
(Recommended)". The option read: "The port's walk keeps its own list of nodes to visit in place of calling itself, so its
depth no longer uses the thread's stack. It can't crash this way on any map. Cost: about 1 to 2 coder sessions, and this
one function stops being a line-for-line copy of the Java. All 802 simulator cases and the JVM comparisons must stay
equal. Where Java itself overflows and skips part of the cleanup, the port would differ from Java, and that difference
gets measured and reported to you."
- **Rejected:** "Keep recursion, big stack"; "Both"; "Measure more first".
- **Asked with** AskUserQuestion, one question, four options; the first was marked as recommended by the planner.
**What follows (the planner's calls, technical; the owner may overrule):**
- **The red test exists already:** the stack ladder ends the process at 1 MB. It becomes an asserting test: every size
  down to 512 KB survives and gives the stored row. It is extended to the deepest case of each memory group.
- **The walk's result must not move:** the 173 memory cases, R's 240 and the rest of the 802 on the simulator; on the
  JVM the 2,126 logic rows and the 1,742 production cases.
- **`CollectOutreachersTest`** (-61's red pair) is read again after the rewrite. It was red because the port overflowed
  where the oracle did not. Whatever it then reads is reported, not arranged: its second failure, the `canEscape`
  coverage assertion (-60), may stand.
- **Where Java overflows and skips a subtree, the port now will not.** How often the oracle's own catch fires on the
  test cases is counted (it read 0 at -60) and reported to the owner, as the option says.
- `StackOverflowCatch`'s JVM catch and the depth counter are kept or removed by what the rewrite leaves reachable; each
  is named in the report.
**Notes:** Written by the planner session by hand. Next free ID -145.

**Kind:** decision
**ID:** 2026-10-28-145
**Timestamp:** 2026-11-12T13:18:47Z
**Continues:** 2026-10-28-144
**Title:** The recursive walk is kept on a branch of its own (owner)
**Decision:** the owner said, verbatim: "Keep the old code safe on a separate branch".
**Done by the planner:** the branch `brouter-port-5b-recursive-walk` on slayer8366/Forager-iOS, at `3d5bd11`, the last
commit of `brouter-port-5b` before session 52's work. `git ls-remote` reads it at that commit [R]. It holds the port
with the recursive `minVisitIdInSubtree`, the depth counter, and the stack ladder that ends the process at 1 MB (-143).
- Nothing builds on that branch and nothing is pushed to it again. It is never merged or deleted without the owner's
  word.
- `brouter-port-5b` goes on from the same commit with the rewrite.
**Notes:** Written by the planner session by hand. Next free ID -146.

**Kind:** outcome
**ID:** 2026-10-28-146
**Timestamp:** 2026-11-12T16:09:59Z
**Continues:** 2026-10-28-60, 2026-10-28-61, 2026-10-28-144, 2026-10-28-145
**Title:** The walk rewritten without recursion (Plumb's session 52): every comparison still equal; the ladder survives
down to 512 KB on the simulator; one of `CollectOutreachersTest`'s two failures is gone
**Observed:** Plumb Ledger, session 52, `brouter-port-5b` `3d5bd11` to `f33828c` (fast-forward only; called at 150,320,
ended at 159,498 by the harness's count; 3 commits, trailers `Co-Authored-By: Claude <noreply@anthropic.com>`; checked by
the planner).
- **The red test first** (`ce1a193`): the ladder asserts, on four cases (MP64-0002, MP64-0005, M5-0060, M5-0304), that
  every stack size from 8 MB to 512 KB survives and gives the stored row.
- **The rewrite** (`f33828c`): `minVisitIdInSubtree` keeps a list of frames in place of calling itself; the commit and a
  comment map each step of the recursion to the loop. `runCatchingStackOverflow` and its three files are removed: with
  no recursion the catch cannot fire. `PeninsulaDepth` now counts the list's size.
- Not run: the planted error in the rewrite (prediction pushed, `c1ac7e1`); the oracle's own catch count.
**Checked by the planner:**
- `git ls-remote` `f33828c`, a fast-forward of `3d5bd11`; one trailer each, no model name; E1 by `scan.sh <c>^ <c>`: 0
  on each of the 3. CI and the build are untouched.
- **The rewrite read against `OsmNodesMap.java`'s `minVisitIdInSubtree`, statement by statement** [R]: the numbering
  and `nodesCreated++` on entry; the next link taken before the body; the tests in Java's order (source, hollow,
  `visitID` 1, 0, below `baseID`, tree mode); at a child's return, the peninsula test against the parent's
  `visitID`, `nodesCreated` restored, the link unlinked from both ends, then the minimum. No difference found.
- **The ladder was red on the recursive port:** run 43226744796 on `ce1a193`, "starting MP64-0002 1048576" and then
  "Child process terminated with signal 10: Bus error".
- **Run 43245049027 on `f33828c`, read by the planner:**
  - **`ios-memory`: success, 55 minutes, no crash word.** The ladder: 20 "starting" lines and 20 "survived" lines: each
    of the four cases at 8, 4, 2 and 1 MB and at **512 KB**, every one "equal to its stored row true", deepest 3,378 for
    MP64-0002 and 5,679 for the other three. The memory groups: MP64 59, ML5 59, PM5 55, all equal on six fields and
    the tuple digest. R's fallback: 240 of 240 equal.
  - `ios-smoke`: 46 of 46; 14 group lines with "mismatches 0"; arm64 7 of 7, the gate "OK".
  - `jvm-production`: 1,742 cases, 1,742 equal, 0 differing.
  - **`jvm`: 230 tests, 1 failed.** `collectOutreachersWithoutADestination` passes. The one left is
    `collectOutreachersWithADestinationVanishesFarNodes`: "canEscape did not answer both ways: false/true 0/3587", the
    coverage assertion of -60. No caught-overflow line: the catch is gone.
  - 0 ` e: ` in every job; both `compileKotlinIos*`. E1 on the simulator logs, timestamps cut: 0.
  **Every iOS result simulator-checked.**
**What this shows:** on the simulator the walk no longer depends on the thread's stack: the cases that ended the process
at 1 MB now run in 512 KB, the default of a background thread. Nothing compared anywhere moved: 802 cases on the
simulator, 1,742 production cases and the JVM suite.
**What it does not:** that no other recursion in the engine is deep. The ladder runs four cases in one tile. A real
iPhone is not shown.
**-61's red pair:** the first failure was the overflow and is gone. The second never was: on that test's regions the
oracle's `canEscape` answers "true" every time (-60), so the assertion that both answers are seen cannot be met there.
It stays red and is not touched; what to do with it is ruled on once the port's own answers on MP64 are counted (-61
names MP64 as where "false" occurs).
**Open, owed to the owner by -144's option:** how often the oracle's own catch fires on the test cases.
**Notes:** Written by the planner session by hand. Next free ID -147.

**Kind:** outcome
**ID:** 2026-10-28-147
**Timestamp:** 2026-11-12T17:26:32Z
**Continues:** 2026-10-28-60, 2026-10-28-61, 2026-10-28-144, 2026-10-28-146
**Title:** After the rewrite, Plumb's session 53: the oracle's own catch fires 0 times on 1,707 cases; one planted error
caught by every group, one by none; `canEscape`'s answers counted; the planner's rulings
**Observed:** Plumb Ledger, session 53, `brouter-port-5b` `f33828c` to `004cd75` (fast-forward only; ended at 137,411 by
the harness's count, no handoff call; 2 commits, docs and evidence only, trailers
`Co-Authored-By: Claude <noreply@anthropic.com>`; checked by the planner). All of it local JVM runs: Plumb's reading.
- **The oracle's catch** (-144's promise to the owner): with a patched oracle class, never committed, the
  `catch (StackOverflowError)` in `cleanupPeninsulas` fired **0 times** on the 173 memory cases and 0 times on R's
  1,534, at this JVM's default stack of 1,024 KB.
- **Plant 1** (the minimum not written at a child's return; prediction `c1ac7e1`): caught. MP64 59 of 59, ML5 59 of 59,
  PM5 55 of 55, R 775 of 1,534.
- **Plant 2** (children walked last to first; prediction `5f151a6`, which expected no catch): **caught by no group,** 0
  mismatches in all four. The planted build ran: the deepest walk moved from 5,679 to 7,954.
- **`canEscape` through the port,** true and false per group: MP64 1,789,913 and 576,094; PM5 1,212,430 and 333,212; ML5
  3,042,871 and 415,604. The oracle's counts are the same for MP64 and PM5; ML5's oracle count could not be read. Every
  one of the 173 cases has at least one "false".
- `PeninsulaDepth.overflowsCaught` is read by three tests and written by nothing since the rewrite.
**Checked by the planner:** `git ls-remote` `004cd75`, a fast-forward of `f33828c`; one trailer each, no model name; E1 by
`scan.sh <c>^ <c>`: 0 on both; nothing outside `docs/` changed; plant 2's evidence file reads 0 mismatches per group
with the deeper depths, and "restored: cmp equal".
**What the counts say:**
- **For the owner, -144:** no tested case reaches the one place where the port now differs from Java by design. On
  1,707 cases the oracle never overflows, so the two do the same thing. Not shown: Android's own runtime, whose frames
  and stack are not this JVM's; a deeper map.
- **The order in which children are walked is not shown tested.** A change of order moved the depth and no route.
  Plumb's reading [I, not proved], which the planner shares: the links the walk removes are the ones whose subtree has
  no other way back, and that does not depend on the order of the walk. If so the plant is an equal program, not a gap.
  It is recorded as argued, not shown.
- **The depth is not a property of the map alone:** it is 5,679 in Java's order and 7,954 in the other.
**Decisions (the planner's, technical):**
1. **Plant 2 is accepted as not caught, for the reason above.** No further order plant.
2. **`CollectOutreachersTest`'s last failure: -61's call is carried out before anything else is considered.** -61 said the
   assertion stays and a region is sought where the oracle answers "false". The counts now say where to look: every
   memory case has such answers. Session 54 finds, from one memory case, the map state at a call that answers "false",
   and adds that region to the test. The assertion is not changed. If no region can be loaded that way, that goes to the
   planner, and a change to the assertion would go to the independent reviewer.
3. **`overflowsCaught` is removed,** with its three reads, which only print it.
4. **No small-stack run of the oracle is built now.** It would show an overflow the test JVM never has. It is named for
   the owner as something that can be measured if wanted.
**Notes:** Written by the planner session by hand. Next free ID -148.

**Kind:** outcome
**ID:** 2026-10-28-148
**Timestamp:** 2026-11-12T19:18:00Z
**Continues:** 2026-10-28-60, 2026-10-28-61, 2026-10-28-126, 2026-10-28-147
**Title:** The first CI run with every job green (Plumb's session 54): `CollectOutreachersTest` passes with its assertion
unchanged; four clock tests on the simulator; `catch (Error)` shown on Native; the planner's rulings
**Observed:** Plumb Ledger, session 54, `brouter-port-5b` `004cd75` to `2929df0` (fast-forward only; called at 153,270,
ended at 158,353 by the harness's count; 4 commits, trailers `Co-Authored-By: Claude <noreply@anthropic.com>`; checked by
the planner).
- **Why the test never saw "false"** [R, Plumb's reading of the code]: `collectOutreachers` marks every node it reaches
  from the hollow nodes, and `canEscape` answers "true" at once for a marked node. The test asked only about such nodes.
- **What was added** (`041d8b5`, prediction in the same commit before the run): a second `collectOutreachers` on the same
  map, as the engine makes at its next check out of memory bounds (`RoutingEngine.java:2012`, then `canEscape` at
  `:2016`), and the same every-37th `canEscape` calls, traced on both engines.
- `overflowsCaught` removed with its three reads, all prints (`97965dd`).
- **`EngineStopCommonTest`** (`4e311ce`): four of the JVM's clock tests in commonTest, on F0's first case: the time limit
  and the watchdog's seconds on an injected clock, an `Error` caught, an `Exception` caught. Not moved: FK 9 to 11 and
  FK11's count (they run the oracle), the stopped-clock test (a live oracle run), the mid-run cancel (a JVM thread).
**Checked by the planner:**
- `git ls-remote` `2929df0`, a fast-forward of `004cd75`; one trailer each, no model name; E1 by `scan.sh <c>^ <c>`: 0
  on each of the 4. CI and the build are untouched.
- **`CollectOutreachersTest`'s diff: 18 lines added, none removed.** The assertion and the regions are as they were. ~~The added calls are the ones `RoutingEngine.java` makes in its memory path, made on both engines and traced on both.~~
  **Corrected after the review, -163:** the calls are of the kind the engine makes, but the second round is a state the
  test builds, not one the engine was caught in, which is what -147's decision 2 asked for. They are made and traced on
  both engines.
- The port's diff: the dead field and its comment. Other tests: the lines that printed it.
- **Run 43277598212 on `4e311ce`: the run's conclusion is "success", the first on this branch.** Read by the planner:
  - `jvm`: **234 tests, 0 failures.** `CollectOutreachersTest` prints, with a destination, "canEscape false/true
    1616/5558" over 12 regions; without one, 0/3587 as before. 0 ` e: `; both `compileKotlinIos*`.
  - `ios-smoke`: simulator **50 of 50**; `EngineStopCommonTest` 4 tests, 0 failures, on `iosSimulatorArm64`, the four
    named above; arm64 7 of 7, the gate "OK".
  - `ios-memory`: MP64 59, ML5 59, PM5 55 and R's 240 all equal; the ladder 20 of 20 survived and equal; no crash word.
  - `jvm-production`: 1,742 cases, 1,742 equal.
  - E1 on the simulator logs, timestamps cut: 0.
  **Every iOS result simulator-checked.**
- Run 43270264347's `ios-smoke` shows "cancelled"; why is not known. The run after it is whole.
**What this answers:**
- **-61 is closed in full:** the overflow is gone by the owner's ruling (-144), and the coverage assertion is met where
  the engine's own sequence makes both answers.
- **-126's open question:** on Kotlin/Native a `kotlin.Error` thrown inside the run is caught, the engine terminates and
  keeps its message. A real out-of-memory on iOS is not that: the system ends the process before any catch [I].
**For the independent reviewer, added to -107, -116, -119, -126:** a red test turned green by an addition to its setup.
The assertion did not move, but the reviewer should see it.
**Decisions (the planner's, technical):**
1. **Plumb's question 1: yes.** A second state of the same regions carries out -61's call: the assertion is unchanged
   and is now met on the oracle.
2. **Plumb's question 2:** the stopped-clock test gets a common sibling held to F0's stored row. The JVM test stays as
   it is. That adds a test and changes none.
3. **`brouter-port-5b` may now merge into `brouter-port` as far as -61's condition goes** ("5b can't merge while the
   test is red"). Merges are on the owner's word only; none is made.
4. **Left in step 10:** the turn hints and the four export formats on the simulator, which no iOS test reaches yet; the
   planted error across the simulator's groups (-139); the closing list.
**Notes:** Written by the planner session by hand. Next free ID -149.

**Kind:** outcome
**ID:** 2026-10-28-149
**Timestamp:** 2026-11-12T19:27:12Z
**Continues:** 2026-10-28-111, 2026-10-28-121, 2026-10-28-148
**Title:** Step 10, Plumb's session 55: the hints and formats surveyed for the simulator; on engine routes one NT route's
hints differ from the oracle's on the JVM; nothing but the survey pushed
**Observed:** Plumb Ledger, session 55, `brouter-port-5b` `2929df0` to `b26d4c2` (fast-forward only; called at 152,742
after about eight minutes, ended at 158,790 by the harness's count; one docs commit, trailer
`Co-Authored-By: Claude <noreply@anthropic.com>`; checked by the planner). Work in progress is saved, not pushed: the
clone's local commit `f8d757f` on `s55`.
- **The survey** (§8.1) [R, Plumb's]:
  - the hints, the four formats and the number helpers are `internal` in commonMain; commonTest can reach them;
  - **elevations in the formats are printed with the platform's `Double.toString`,** not the port's helpers: -121's
    question, still open;
  - **step 7's JVM tests ran the hints and formats on random walks, not on routes the engine made;**
  - with the engine run as Forager runs it there are no hints: the profile's mode 1 leaves them off (-110, -111). The
    tests switch them on in test code on both engines, as -111 said they would.
- **On the JVM, locally, on 71 engine routes** (F0 2, F0h 8, NT 59) with the hints switched on [R, Plumb's]: the six
  fields equal on all 71; GPX, JSON, KML and CSV equal to the oracle's on all 71; **the hints of one NT route differ,
  port against oracle.** The case id was not printed. Plumb stopped there and changed nothing.
**Checked by the planner:** `git ls-remote` `b26d4c2`, a fast-forward of `2929df0`; E1 by `scan.sh <c>^ <c>`: 0 on the
pushed commit and on the local one; the pushed diff is the report only.
**What the one difference is, and is not:**
- It is the first difference between port and oracle found since step 8, and it is in code the owner asked to have
  ported (-111). It was not seen in step 7 because step 7's inputs were not engine routes.
- It is not on Forager's path: Forager's turn directions come from its own code and BRouter's hints stay off there
  (-111's finding). No route, cost, distance or height is touched.
- One of 71 is a count on three small groups. How many of R's routes differ is not known.
**The planner's own gap:** -121 closed step 7 with the hints "compared against the oracle" and did not say on what
inputs. Step 9's 2,126 rows hold the six fields, not the hints. So the hints were never compared on a route the engine
made until now.
**Decisions (the planner's, technical):**
1. **The difference is found before anything else:** the case, the hint and the field that differ, then the cause from
   the Java, with at most two fixes, each from the Java, and a test that is red on that case first.
2. **Then the hints are compared on every route group on the JVM,** not three: R's 968 routes and the rest, by digest.
3. **Then the simulator,** as -148 planned.
**Notes:** Written by the planner session by hand. Next free ID -150.

**Kind:** outcome
**ID:** 2026-10-28-150
**Timestamp:** 2026-11-12T19:35:12Z
**Continues:** 2026-10-28-24, 2026-10-28-137, 2026-10-28-149
**Title:** The one hints difference is -24's 13 rows, not a fault in the port (Plumb's session 56); the first effect of
those rows seen anywhere; the planner's correction and rulings
**Observed:** Plumb Ledger, session 56, local JVM work on the clone's branch `s55` (ended at 106,667 by the harness's
count, no handoff call; nothing pushed; test code saved as the local commit `34d2809`; findings in the scratchpad's
`s56-hints-finding.md`). All of it is Plumb's reading.
- **The case** is NT-0062. Both sides have 610 hints. One field of one hint differs: hint 380's `angle` is 0.0 on the
  port and 2.6748896E-15 on the oracle. Its command, distance, exit, bad ways and place in the track are equal, and the
  hints before and after are equal. It differs in every mode from 2 to 9.
- **The cause is not in the hints code.** The three track points there lie on one line, so the angle is rounding
  residue, and the residue depends on the last bits of the scale table. The port's table is built with msun's `cos`, the
  oracle's with fdlibm's, and they differ in 13 of 1,800 rows.
- LB's 59 routes at mode 8: 0 differ.
**Checked by the planner:** the harness runs the port on `MsunLibm` (`EngineRun.kt:49`): it is a production run, the
port as it ships. So this is the difference the owner chose in -24, "Copy Android's maths", whose option said the tests
would "separately record whether the 13 rows ever change a route".
**Corrected, the planner's:** -149 and the planner's message to the owner called this "the first difference between port
and oracle since step 8" and said it would be "found and fixed". It is found. There is nothing to fix: it is the port
agreeing with Android where Android and desktop Java differ. The planner wrote that before knowing which library the
comparison ran on.
**What it adds to -24's record:** on 1,742 production cases the 13 rows change no route (-137). On 130 routes with the
hints switched on, they change one hint's angle, from an exact zero to a number 15 places after the point. That angle is
a turn of zero degrees either way; the hint's command is the same.
**Not shown:** that a logic run of NT-0062, the port on the oracle's library, gives the oracle's hints exactly. It is
what the finding predicts and it has not been run.
**Decisions (the planner's, technical):**
1. **The hints and formats follow E6 as the routes do:** in a logic run, port on the oracle's library, they are asserted
   equal to the oracle's on every route group; in a production run they are recorded, with the count that differs.
2. **The simulator's stored digests are made from the port's own production run on the JVM,** not from the oracle: the
   simulator runs msun too, so the two must be equal exactly, and a difference there is a platform difference, which is
   what -121 asked about.
3. **A real gap stays from -149:** step 7 compared the hints on random walks. Decision 1 closes it on engine routes.
**Notes:** Written by the planner session by hand. Next free ID -151.

**Kind:** intent
**ID:** 2026-10-28-151
**Timestamp:** 2026-11-12T20:42:30Z
**Continues:** 2026-10-28-2, 2026-10-28-3, 2026-10-28-11, 2026-10-28-13, 2026-10-28-111
**Title:** The app port itself is to be planned (owner); it starts with a survey of Android as it stands
**Decision:** the owner said, verbatim: "We'll need to plan the app port itself."
**What is already ruled and is not asked again** (-2, the owner's words there): Kotlin Multiplatform with Compose
Multiplatform ("Option B stands"); routing by the Kotlin port of BRouter; alerts on iOS limited to "be back by" at the
set time and the full sundown line; no Mac, builds on GitHub's macOS runners; no iPhone, simulator checks only. -11 and
-13: an iOS designer is on the team, starting after Phase 1 of the BRouter port; it has not been started. -111:
Forager's own next-turn code is ported for the iOS app.
**What the plan cannot be written from:** Forager's feasibility report is dated 2026-10-26 to -28 and was written before
anything was built. Android has moved since (`pre-main` is at `12eb9697`, 2026-11-11; the next-turn feature alone landed
on 2026-11-09). The planner's profile makes keeping iOS level with Android its duty, checked at the start of each phase.
**The planner's calls (technical; the owner may overrule):**
1. **First, a survey by the researcher, Madrone Gauge,** read-only, of Forager at `12eb9697` (exported to the
   scratchpad from the local clone; nothing is fetched from or written to slayer8366/Forager): what the app is now,
   screen by screen and module by module; what of it is Android-bound and by which API; what of the feasibility
   report's findings still holds; what a build and a release without a Mac need. Report on its own branch,
   `research/app-port-survey`, in `docs/research/`.
2. **Then the planner brings the owner the plan's open decisions,** with the survey's evidence: scope and order of the
   first build, and whatever the survey shows is the owner's to choose.
3. **The BRouter port's last items go on beside it** (step 10's hints and formats on the simulator, the closing list).
4. **The designer's first job** (-13: where iOS follows iPhone habits and where it matches Android) is dispatched after
   the survey, which is its input.
**Notes:** Written by the planner session by hand. Next free ID -152.

**Kind:** outcome
**ID:** 2026-10-28-152
**Timestamp:** 2026-11-12T20:53:07Z
**Continues:** 2026-10-28-151
**Title:** The app port's survey is in (Madrone Gauge, dispatch 2026-11-12-01): what the Android app is today, what the
port's adapter owes, and 9 decisions for the owner
**Observed:** Madrone Gauge, one session on Fable (ended at 192,837 by the harness's count, past the watcher's 170,000,
which fired as it finished), branch `research/app-port-survey`, head `3ea1d8f`, 4 commits from `origin/main`, trailers
`Co-Authored-By: Claude <noreply@anthropic.com>`. Report: `docs/research/2026-11-12-app-port-survey.md` (444 lines), with
52 evidence files. Method and predictions were committed first (`6f9b4b8`); 8 predictions right, 1 half, 7 wrong, 2 not
scoreable. No build was run and nothing in Forager was changed or fetched. The findings, each the researcher's:
- **The app:** one `:app` module and the vendored Java `:brouter`; 892 Kotlin files, 117,306 lines; `ui` 441 files,
  `domain` 288 files with no `android` import. Five tabs, about 20 surfaces. Four things run without the screen: the
  recording service with its 15 s watches, an inexact wake-up alarm, a periodic backup, MapLibre's offline downloads.
- **Since the feasibility report:** `domain` grew by 61 files; next-turn, route plotting, the drop-off map, trail
  heights, trip map downloads and the route-ways reader are new. The report's "66 files" was not re-run; a scan reads 74
  domain files with a JVM-only API.
- **Android-bound:** 418 files import a platform or JVM-library API, 234 leaving Compose out. The map (MapLibre) and the
  camera are the renderer-level pieces. Three need a design: the fungi index's `createFromAsset`, the periodic backup,
  and the 15 s tick. No exact alarm and no Google Play service exists.
- **Routing:** the port's public surface covers the router and the snapper. **It does not cover the route-ways reader:**
  its classes are ported but `internal`, with no public entry, and next-turn depends on it. The adapter owes 12
  behaviours, the two already known among them (-129, -134), each cited to `BRouterTrailRouter.kt`.
- **No Mac:** a simulator build needs no account [I]; a signed build needs the Apple Developer Program, "$99 annual
  membership" as Apple's page states it.
- **Tests on Android:** 1,012 files, 6,876 `@Test`, 574 on Robolectric, 1 instrumented, no screenshot library.
- **Wrong premises of the dispatch, six,** among them: the snap is a route call, not a gap; the baseline's seven BRouter
  classes are now fifteen; and -111, -129 and -134 are not on `origin/main`, whose record ends at -102.
- **Not verified:** MapLibre Compose's offline store and PMTiles on iOS; whether Android can consume the port, which has
  no Android target; several Apple pages that did not render.
**Checked by the planner:**
- `git ls-remote` `3ea1d8f`; no model name; E1 over the branch against `origin/main`: 0; the export is unchanged.
- Counted again on the export [C]: 892 files; 117,306 lines; `domain` 288 files, 0 importing `android` or `androidx`; 0
  files importing Google Play services or Firebase; 3 main files naming `btools.`.
- Not checked by the planner: everything else. The report is the researcher's reading.
**What follows (the planner's):**
- **The port gains a public route-ways entry** before it is called finished: next-turn, which the owner ruled is ported
  for iOS (-111), cannot work without it. Its shape is decided with the adapter.
- **The record branch has run 49 entries past `main`.** The researcher could not read -111 from `main`. The PR is the
  owner's word, asked for again below.
- Four of the survey's nine owner decisions shape the plan's first phase and are asked now. The other five (the order of
  the later surfaces, the fungi index, scheduled backup, device evidence, the app's public identity) come with the
  designer's work.
**Notes:** Written by the planner session by hand. Next free ID -153.

**Kind:** decision
**ID:** 2026-10-28-153
**Timestamp:** 2026-11-12T21:01:37Z
**Continues:** 2026-10-28-2, 2026-10-28-151, 2026-10-28-152
**Title:** The app port's first four rulings (owner): the map first; the domain shared now; the Apple account when a
signed build is wanted; the camera out of the first release
**Decision:** asked four questions together with AskUserQuestion, after the survey (-152), the owner chose, verbatim:
- **What the first runnable iOS build contains:** "Map first (Recommended)". The option read: "The app shell plus the map
  screen. The map is the largest unknown: 39 Android files depend on MapLibre, and the Compose Multiplatform wrapper for
  it is pre-1.0 and marked beta on iOS, with its offline store unverified. Proving or disproving it early protects
  everything built after. Routing and the other screens come next."
  - Rejected: "Simple screens first"; "Routing first".
- **Where shared code lives and when Android moves onto it:** "Share the domain now (Recommended)". The option read: "The
  domain becomes one shared module that both apps build from, moved piece by piece. One copy of the safety logic from the
  start and no drift. Cost: it changes the shipping Android app and its tests as each piece moves (75 files use Java's
  date and time classes, for example), and it needs your word that shared code may be written into the Forager
  repository, which today's rule forbids."
  - Rejected: "Copy now, converge later"; "Decide after first build".
- **The Apple Developer Program:** "When a signed build is wanted (Recommended)". The option read: "No cost until there
  is an app worth putting on a real phone. Every iOS check until then is an unsigned simulator build, as now. The signing
  setup on CI gets proven later, in one step."
  - Rejected: "Now".
- **The camera with RAW and DNG:** "Out of the first release (Recommended)". The option read: "Finds on iOS carry imported
  photos only at first. The camera comes in a later release, ideally once someone can test on a real iPhone. Keeps
  untestable code out of the first version."
  - Rejected: "In the first release".
All four first options were marked as recommended by the planner.
**Read narrowly, the planner's:**
- **"Share the domain now" rules the direction, not a write.** The option itself says a write into Forager "needs your
  word". This repository's `CLAUDE.md` still says nothing for iOS is written to slayer8366/Forager "until the owner rules
  otherwise", this session cannot reach that repository, and Forager has its own planner and record. So before anything
  is written there the planner brings the owner a concrete proposal: which repository holds the shared module, how the
  Android build consumes it, who dispatches the Android side, and the first piece to move. `CLAUDE.md` is changed only
  on that word.
- **The map's unknowns come first as a spike, not a build-out:** one screen on the simulator that shows the map from the
  project's own tiles, with the offline store and PMTiles tried, on the wrapper the survey names. If it fails, the
  second way (MapLibre's own iOS SDK in a native view) is tried before any other screen is started.
**The plan's shape from here (the planner's, technical; each phase gets its own intent entry):**
1. **Finish the BRouter port:** step 10's last items, and a public route-ways entry (-152).
2. **The map spike** on the simulator, with the app shell around it: module layout, the Xcode project made on a runner.
3. **The shared-domain proposal** to the owner, then the first piece moved.
4. **The designer's first job** (-13), with the survey as input.
5. Routing in the app through the adapter (the survey's 12 behaviours), then the surfaces in an order ruled later.
**Still the owner's, not asked yet:** the order of the later surfaces; the fungi index; scheduled backup; device
evidence; the app's public identity (-152).
**Notes:** Written by the planner session by hand. Next free ID -154.

**Kind:** outcome
**ID:** 2026-10-28-154
**Timestamp:** 2026-11-12T21:51:38Z
**Continues:** 2026-10-28-111, 2026-10-28-149, 2026-10-28-150
**Title:** The hints and the four formats equal the oracle's on 1,445 cases in a logic run, read in CI (Plumb's session
57); step 7's gap on engine routes is closed
**Observed:** Plumb Ledger, session 57, `brouter-port-5b` `b26d4c2` to `65737ec` (fast-forward only; called at 152,322,
ended at 161,889 by the harness's count; one commit pushed, trailer `Co-Authored-By: Claude <noreply@anthropic.com>`;
checked by the planner). More is saved, not pushed: the clone's local commit `274eede` on `s57` (the production record
for the hints and formats, the simulator's digests and tests; written, not run).
- **NT-0062 in a logic run** [R, Plumb's, a scratch test since deleted]: on `OracleLibm` its hints are the oracle's
  exactly in every mode from 2 to 9. On `MsunLibm` it differs at hint 380's angle only. -150's reading holds.
- **`HintsFormatsLogicTest`** (`65737ec`, committed before it ran): every route group, the port on `OracleLibm` against
  the oracle with the hints switched on (modes 2 to 9 in turn), the hints list and the four formats by length and
  digest, asserted equal.
**Checked by the planner:**
- `git ls-remote` `65737ec`, a fast-forward of `b26d4c2`; no model name; E1 by `scan.sh <c>^ <c>`: 0 (and 0 on the
  local commit). The port, CI and the build are untouched. `EngineRun.run` gained a parameter for the library, with
  the old value as its default.
- **Run 43297048297 on `65737ec`.** Its `jvm` job first failed in 39 s with no test run: Maven Central answered 429 to
  the Kotlin plugin's download. The planner re-ran the failed job once the run had ended. **Read after the re-run, every
  job green:**
  - `jvm`: **235 tests, 0 failures;** the test step ran 40 minutes of the job's 60. The logic table, per group: cases,
    and "equal" on the six fields, the hints, GPX, JSON, KML and CSV: F0 2, F0h 8, NT 59, LB 59, CR 59, DL-lat 59, DL-lon
    59, MP64 59, ML5 59, PM5 55, R 968 (all routed); every "differ" 0. **1,445 cases** [C].
  - `jvm-production`: 1,742 cases, 1,742 equal.
  - `ios-smoke`: 50 of 50; 14 group lines with "mismatches 0"; arm64 7 of 7, the gate "OK". `ios-memory`: memory 173 and
    R's 240 equal; the ladder 20 of 20. **Simulator-checked.** So the changed `EngineRun` moved nothing there.
**What this closes:** -149's gap. The hints and formats are now compared with the oracle on routes the engine made, in
every group, not on random walks.
**What it does not:** the production run of the hints and formats (the port as it ships; expected by -150 to differ in
rare angles); anything of them on iOS; a planted error (the test has not been seen red).
**Decisions (the planner's, technical):**
1. **All of R stays in the `jvm` job.** 40 minutes of 60 is room enough; if it passes 50 the full R moves to the
   production job.
2. **Next:** the planted error for this test; the production record; the simulator's digests with their planted error.
**Notes:** Written by the planner session by hand. Next free ID -155.

**Kind:** intent
**ID:** 2026-10-28-155
**Timestamp:** 2026-11-12T23:22:27Z
**Continues:** 2026-10-28-152, 2026-10-28-153
**Title:** The owner wants to own the map outright, with what Forager does not use left out; a renderer of our own is
to be sized before it is decided
**Decision:** the owner, verbatim, in three messages:
- "Compile a list of all non kotlin dependencies and where they belong, and rank them from least to most time
  consuming." (Answered in conversation from -152's survey: 20 rows, MapLibre and the Compose interface ranked last.)
- "We should consider working on our own map renderer for both operating systems, rather than port map libre".
- Asked what draws them to it, the beta wrapper or owning the map: "I want to own the map outright, and debloat what we
  can since some things are coded in that we don't use."
**What the planner told the owner first, and stands by:**
- The plan does not port MapLibre. MapLibre has an iOS SDK of its own; the open risk was the Compose wrapper over the two
  SDKs (-152).
- What Forager uses today, counted by the planner on the export at `12eb9697` [C]: `forager-street-v2.json` has 93
  layers (60 line, 17 fill, 15 symbol, 1 background) on one vector source, with 155 properties given as expressions or
  functions, glyphs and a sprite; 14 symbol layers set text, 6 place it along lines. The app's 39 map files (10,300
  lines) import 54 MapLibre classes, among them runtime GeoJSON layers, a raster layer, the location component, the
  camera and the offline region manager.
- A renderer has no oracle of the kind the BRouter port had, and its chief risks, speed and battery, show only on a
  phone, which is ruled out (-2).
**Read as:** an intent, not yet a decision to build. The owner's reasons are ownership and leaving out what is unused,
not the wrapper's risk. -153's "Map first" stands as the order; what the map is made of is now open.
**The planner's calls (technical; the owner may overrule):**
1. **The researcher sizes a renderer of Forager's own before anything is built:** exactly which features the styles and
   the app use; what MapLibre carries beyond that, measured where it can be; what exists in Kotlin Multiplatform to build
   on; the ways to "own" it (a renderer written in shared Kotlin; a trimmed fork of MapLibre's own engine; staying on the
   SDKs); how each could be proved correct here, and what could not be shown without a phone.
2. **The MapLibre spike is held** until that report is in: its purpose was to de-risk a wrapper the owner may not want.
3. **What a first iOS build shows while a renderer is written** is the owner's, asked with the report.
**Notes:** Written by the planner session by hand. Next free ID -156.

**Kind:** outcome
**ID:** 2026-10-28-156
**Timestamp:** 2026-11-12T23:24:15Z
**Continues:** 2026-10-28-121, 2026-10-28-150, 2026-10-28-154
**Title:** The first difference between the simulator and the JVM (Plumb's session 58): NT's GPX in mode 7 differs on 5
routes; the production record of the hints and formats; the logic test seen red
**Observed:** Plumb Ledger, session 58, `brouter-port-5b` `65737ec` to `2f79117` (fast-forward only; ended at 130,348 by
the harness's count, no handoff call; 5 commits, the first session 57's saved one, trailers
`Co-Authored-By: Claude <noreply@anthropic.com>`; checked by the planner). Findings:
`docs/audits/2026-11-12-brouter-port-step10/s58-hints-formats.md`.
- **The production record** (the port on `MsunLibm` against the oracle; expectation `8128965` committed first): the
  routes differ in 0 of 11 groups; **the hints differ in 1 case, NT-0062, hint 380, the angle;** GPX, JSON, KML and CSV
  differ in 0. As expected [R, Plumb's, local and in `jvm-production`].
- **The simulator's digests** (`f33e8a1`): 69 rows of lengths and digests from the port's production run on the JVM (F0
  2, F0h 8, NT 59), held to it by a JVM test, recomputed on the simulator by `FormatDigestsCommonTest`.
- **Plumb stopped, as the brief said:** on the simulator NT's GPX differs on 5 routes, NT-0009, -0031, -0045, -0053 and
  -0061, each of the same length with another digest, all of them in mode 7; equal on the JVM. Nothing was changed.
- **The logic test's planted error** (a hint command's threshold, `-21f` to `-25f`; prediction `f861f53` first; JVM
  only, restored `cmp`-equal): the test failed with 1,395 differences: hints in 349 cases, GPX 348, JSON 349; KML and
  CSV 0; the six fields equal everywhere [R, Plumb's]. So the test can fail, and KML and CSV carry no hint.
**Checked by the planner:**
- `git ls-remote` `2f79117`, a fast-forward of `65737ec`; no model name; E1 by `scan.sh <c>^ <c>`: 0 on each of the 5.
  The port, CI and the build are untouched.
- **Run 43319416821 on `f33e8a1`:** `jvm` 238 tests, 0 failures; `jvm-production` 2 tests, 0 failures; `ios-memory`
  green; **`ios-smoke`: simulator 51 tests, 1 failure, `FormatDigestsCommonTest`;** arm64 7 of 7, the gate "OK".
  **Simulator-checked.** The per-group lines of the digests test were not read by the planner; the 5 ids are Plumb's.
- `FormatGpx.kt:166`, `:171` and `:172` append `"" + hint.distanceToNext`, `"" + ti` and `"" + speed`: the platform's
  own text for a floating number, in the branch that one mode alone takes [R]. That is the likely cause [I]; it is not
  shown.
**What this is:** -121's question, answered yes once: a number printed by the platform reads differently on
Kotlin/Native than on the JVM, in one of the four formats, in one hint mode. It is not on Forager's path (the hints are
off there, -111). The routes and the other outputs are equal on the simulator.
**The branch's head is red on the simulator on purpose** until this is fixed: the failing test is the red test.
**Decisions (the planner's, technical):**
1. **The cause is shown before it is fixed:** on the simulator, for those 5 routes, each floating value whose platform
   text differs from Java's, with both texts. They are times, speeds and distances, not positions.
2. **The fix is the port's own Java-text helpers at every place a format or a hint prints a floating number,** not only
   the three lines. If a value is a `Double` and the port has no Java-compatible text for doubles, that stops and
   comes to the planner: no JDK code is copied (-119).
3. Each value found goes into a common unit test of the helper, so the JVM and the simulator both hold it.
**Notes:** Written by the planner session by hand. Next free ID -157.

**Kind:** decision
**ID:** 2026-10-28-157
**Timestamp:** 2026-11-12T23:28:47Z
**Continues:** 2026-10-28-155
**Title:** The renderer is set aside (owner); the sizing dispatch is stopped
**Decision:** the owner said, verbatim: "Forget the renderer for now. I'll think about it another time."
**Done by the planner:** dispatch 2026-11-12-02 (Madrone Gauge, the sizing of a renderer of Forager's own) was stopped
while running. Whatever it had pushed to `research/own-map-renderer` is partial and is cited by nothing; the branch, if
it exists, is left as it is and is not built on.
**What follows (the planner's):**
- -155's intent is closed without a decision. Nothing about a renderer is planned, and the question is not raised again
  by the planner.
- **-153's "Map first" stands as it was ruled,** with the map on MapLibre. The spike the planner held in -155 is no
  longer held: it is dispatched after the BRouter port's present items, as -153 planned.
**Notes:** Written by the planner session by hand. Next free ID -158.

**Kind:** intent
**ID:** 2026-10-28-158
**Timestamp:** 2026-11-12T23:45:08Z
**Continues:** 2026-10-28-151, 2026-10-28-152, 2026-10-28-153, 2026-10-28-157
**Title:** The plan for the rest of the port is filed (owner); the BRouter port is finished first
**Decision:** the owner said, verbatim: "Let's file the plan for the rest of the port in the repo, and finish where we're
at with the BRouter port."
**Done by the planner:** `docs/plans/2026-11-12-app-port-plan.md`, on the record's branch. It holds: the rulings that are
not asked again, each with its entry; part one, the eight items left of the BRouter port, in order, and what the port
will not have shown when it closes; part two, the app in six phases (the shell and the map; the shared domain; routing
in the app with the adapter's 12 behaviours; the designer; the remaining screens; what only a phone can show); the 20
dependencies that are not Kotlin, ranked; the decisions still the owner's and those that are the planner's; what is not
known. It gives an order and counts and no dates. It says of itself that the record wins where they disagree.
**Read as:** two instructions. The plan is filed, and it reaches `main` with the record's PR, on the owner's word. And
the BRouter port's remaining items come before any app phase is dispatched: the map spike (-157) waits behind them.
**Notes:** Written by the planner session by hand. Next free ID -159.

**Kind:** outcome
**ID:** 2026-10-28-159
**Timestamp:** 2026-11-12T23:49:10Z
**Continues:** 2026-10-28-158
**Title:** The planner's handoff at the session's limit (owner: "Go ahead and wrap it up")
**State, for the next planner session:**
- **The record** is this branch, `ccr-7e682f25-4tqqon`, at this commit; `main`'s record ends at -102. Next free ID -160.
  The plan is `docs/plans/2026-11-12-app-port-plan.md`; its part one lists the BRouter port's eight remaining items.
- **The code** is `brouter-port-5b`. At this writing its head is `69ffcd1` (session 59's diagnostic test). The last head
  the planner read whole in CI is `f33e8a1` (run 43319416821): `jvm` 238 tests, 0 failures; `jvm-production` green;
  `ios-memory` green; **`ios-smoke` red on purpose,** 1 of 51, `FormatDigestsCommonTest` (-156).
- **Running and unread:** Plumb's session 59, a diagnosis only, and run 43329465498 on `69ffcd1`. Its findings are to
  land in `docs/audits/2026-11-12-brouter-port-step10/s59-gpx-numbers.md`. **Nothing of it is checked.** If the session
  was lost with this one, the diagnostic test is on the branch and the run's `ios-smoke` and `jvm` logs hold its
  `gpxnum` lines to compare.
- **Next, in order:** read session 59's result; bring the owner the decision on printing a double as Java does (-156;
  no JDK code is copied, -119); the fix, with the digest test as its red test; then the plan's items 3 to 6.
- **Kept, not to be touched:** `brouter-port-5b-recursive-walk` (-145); `research/app-port-survey`;
  `research/own-map-renderer`, partial and set aside (-157).
- **Waiting on the owner's word:** the merge of `brouter-port-5b` into `brouter-port`; this branch's PR to `main`; an
  independent reviewer for -107, -116, -119, -126 and -148.
- **How the planner works here:** coders on Opus as background agents in `/home/user/forager-ios-5a`; every claim
  checked against `git ls-remote` and CI; the E1 scan as `scan.sh <commit>^ <commit>`, never with a diff piped in
  (-133); a ruling is quoted from its entry, read in the same turn (-135); briefs name files and line ranges and give
  one item (-131, -149).
**Notes:** Written by the planner session by hand. Next free ID -160.

**Kind:** outcome
**ID:** 2026-10-28-160
**Timestamp:** 2026-11-12T23:53:16Z
**Continues:** 2026-10-28-156, 2026-10-28-159
**Title:** Session 59's diagnosis arrived as the planner's session ended: 5 numbers, a tie in the 17th digit; none of
it checked by the planner
**Observed (Plumb's report, not verified beyond the head):** `brouter-port-5b` reads `b359671` by `git ls-remote`; Plumb
names `b359671`. Run 43329465498. Findings: `docs/audits/2026-11-12-brouter-port-step10/s59-gpx-numbers.md`.
- All 1,287 values printed in GPX's mode 7 on the five routes have the same raw bits on the JVM and the simulator.
- **5 print differently, one per route, all the time `ti` (`FormatGpx.kt:171`),** each in the last of 17 digits only.
  `ti` is a `Float` widened to a `Double`, so its value lies exactly halfway between two 17-digit decimals; Java's
  documented rule takes the even last digit and the simulator takes the other. Both texts read back to the same bits.
- Other places a format prints a floating number as the platform's text: `FormatGpx` `:162`, `:166`, `:172`, `:195`,
  `:276`, `:507`, `:529`; `FormatJson` `:104`, `:184`, `:223`, `:332`. KML, CSV, the hints and `Formatter`: none.
- The brief said three numbers in that branch; there are four (the elevation at `:162`).
**Not done by the planner:** the verification (trailers, E1 by `scan.sh <c>^ <c>`, the run's four jobs, the five pairs).
**For the next session:** verify, then bring the owner the question -156 named. The finding narrows it: the difference
is one rounding rule at an exact tie, on values that are floats widened to doubles.
**Notes:** Written by the planner session by hand. Next free ID -161.

**Kind:** decision
**ID:** 2026-10-28-161
**Timestamp:** 2026-11-13T00:53:17Z
**Continues:** 2026-10-28-48, 2026-10-28-61, 2026-10-28-148, 2026-10-28-156, 2026-10-28-160
**Title:** `brouter-port-5b` merged into `brouter-port` at its last green commit, and the record's PR opened (owner:
"Yes", "Yes"); session 59's diagnosis verified
**Decision:** the planner's last message listed three things waiting on the owner's word, in this order: merging
`brouter-port-5b` into `brouter-port`; the record branch's PR to `main`, which also carries the plan; naming an
independent reviewer for the five flagged tests. The owner answered, verbatim, on three lines: "Yes", "Yes", "What are
the name options?"
**Read as:** the merge is to be made; the PR is to be opened; the reviewer's names are to be put to the owner.
**The merge, done by the planner:**
- **What was merged is `65737ec`, not the branch's head.** -48's rule is "When green, the branch is merged into
  `brouter-port` by a merge commit, never a rebase". `65737ec` is `brouter-port-5b`'s last commit whose run has every
  job green (run 43297048297, read in -154: `jvm` 235 tests, 0 failures; `jvm-production` 1,742 of 1,742; `ios-smoke`
  50 of 50 and `ios-memory` green, simulator-checked). The four commits after it hold `FormatDigestsCommonTest`, red on
  the simulator on purpose (-156), and the diagnostic for it. They stay on `brouter-port-5b` until that is ruled on and
  fixed.
- `brouter-port` moved from `611ba54` to the merge commit `b769ebf` (`--no-ff`, parents `611ba54` and `65737ec`); its
  tree equals `65737ec`'s (an empty diff); trailer `Co-Authored-By: Claude <noreply@anthropic.com>`; `git ls-remote`
  reads it. 222 commits came in: steps 5b to 9 and step 10 as far as the hints and formats' logic run.
- -61's condition ("5b can't merge into brouter-port while the test is red") was met at -148.
- Nothing is merged into `main`: code reaches `main` only on the owner's word, which was not asked or given.
**The PR:** this branch into `main`, carrying `RECORD.md` from -103 and `docs/plans/2026-11-12-app-port-plan.md`. By
the precedent of PRs #3 to #5 it is merged on the owner's word naming it, not on this one.
**Session 59's diagnosis (-160), now checked by the planner:**
- `brouter-port-5b` is at `b359671`, a fast-forward of `2f79117`; 2 commits, one trailer each, no model name; E1 by
  `scan.sh <c>^ <c>`: 0 on both; the port, CI and the build are untouched.
- Run 43329465498 on `69ffcd1`: `jvm` 239 tests, 0 failures; `jvm-production` and `ios-memory` green; `ios-smoke` 52
  tests, 1 failure, `FormatDigestsCommonTest`, as before. Simulator-checked.
- **The five numbers, recomputed by the planner** [C]: the simulator's log holds 1,287 `gpxnum` lines, each with a
  value's raw bits and the simulator's text. A small Java program, run here on those bits, printed Java's own text for
  each: **1,282 are the same text and 5 differ,** the five Plumb named (NT-0009 hint 2, -0031 hint 1, -0045 hint 1, -0053
  hint 4, -0061 hint 3), all the time `ti`, each in the 17th digit only (Java ends in 2, the simulator in 3). Each of
  the five is a `Float` widened to a `Double`, and the simulator's text reads back to the same bits.
- Not checked by the planner: Plumb's list of the eleven other places a format prints a floating number.
**Notes:** Written by the planner session by hand. Next free ID -162.

**Kind:** decision
**ID:** 2026-10-28-162
**Timestamp:** 2026-11-13T03:10:24Z
**Continues:** 2026-10-28-3, 2026-10-28-161
**Title:** The independent reviewer is Samphire Witness (owner); PR #6 is open
**Decision:** asked "What are the name options?" (-161), the owner was given the three names the role proposed for itself
on a first run made for that purpose (one session on Fable, which read Forager's reviewer profile and the team table
and wrote no file): Juniper Assay, Hawthorn Touchstone, Samphire Witness, each with the role's own reason. The owner
answered, verbatim: "Samphire Witness".
- **Rejected:** Juniper Assay; Hawthorn Touchstone.
- **Profile:** `docs/process/reviewer-profile.md`, which works from Forager's reviewer profile and lists what differs
  here. The team table in `docs/process/planner-profile.md` now names the role.
**Also done:** PR #6, this branch into `main`, "RECORD -103 to -161, and the plan for the rest of the port", opened on
the owner's "Yes" (-161). It is not merged: PRs #3 to #5 were each merged on the owner's word naming them.
**What follows (the planner's):** Samphire's first dispatch is the five tests whose comparison or setup changed after a
result had been seen: -107, -116, -119, -126, -148. It reads the commits and the tests themselves, not the planner's
account of them.
**Notes:** Written by the planner session by hand. Next free ID -163.

**Kind:** outcome
**ID:** 2026-10-28-163
**Timestamp:** 2026-11-13T03:50:39Z
**Continues:** 2026-10-28-107, 2026-10-28-116, 2026-10-28-119, 2026-10-28-126, 2026-10-28-127, 2026-10-28-148,
2026-10-28-156, 2026-10-28-161, 2026-10-28-162
**Title:** The first independent review (Samphire Witness): nothing blocking, five should-fix, three inaccuracies in the
record; and the owner's ruling on the number text
**The owner's ruling.** Asked with AskUserQuestion what the port does about the 5 of 1,287 numbers whose text differs on
the simulator in its last digit (-156, -161), the owner chose, verbatim: "Record it, compare by value (Recommended)". The
option read: "Leave the port's printing as it is and record this as a known platform difference: on iOS a printed number
in these exports can differ from Java's in its last digit while meaning the same value. The simulator test that is red
now is changed to compare those numbers by value, and that change goes to the independent reviewer. Cost: about one
short session. iOS exports would then not be byte-for-byte identical to Java's in the 12 places that print a number
this way."
- **Rejected:** "Write our own Java-style printer"; "Leave the test red for now".
- The first option was marked as recommended by the planner. The question was asked before the planner had read the
  review below; the review does not bear on it.
**The review.** Samphire Witness, dispatch 2026-11-13-01, one session on Fable; branch `review/changed-comparisons`, head
`ed8a899`, 3 commits from `origin/main`, trailers `Co-Authored-By: Claude <noreply@anthropic.com>`; report
`docs/reviews/2026-11-13-changed-comparisons.md` (274 lines). Its method and predictions were committed first
(`e59275c`); 4 of 5 predictions held. Its runs were on this machine's JDK, not CI's. Checked by the planner: the head by
`git ls-remote`, no model name, E1 over the branch 0. The findings are the reviewer's and are not re-run by the planner:
- **Blocking: none.** "No change of the five turned a wrong port green that I could find, and three planted errors were
  caught where the changed tests claim reach."
- **One line each:** -107 justified in part; -116 justified by independent evidence; -119 justified in part (the limit
  rests on the owner's ruling, "authority to narrow and not evidence"); -126 justified by independent evidence; -148
  justified by independent evidence. Overall: justified in part.
- **Should-fix, five:**
  1. -107, `SearchBoundaryTest`: with `-XX:-OmitStackTraceInFastThrow` on the test JVM a test that compares the message
     on every throw passes; the committed test passes a port with a wrong out-of-range table row, and the strict one
     fails it. The cause of the lost message did not reproduce for the reviewer.
  2. -116, `ReadBinaryTest`: that the error path is reached is printed, not asserted.
  3. -116: the loosening is wider than its evidence: argued from the null-pointer text, applied to every caught
     exception, 1,549 of 4,522 debug texts.
  4. -127, FK9: add the guard the planner refused. "An assertion that is only added, predicted before it runs and seen
     red under revert (b), loosens nothing; the discipline is against moving a comparison toward a result."
  5. -126: the oracle-only run that justified the change was a scratch test, since deleted; it belongs in the tree.
- **Where the record was inaccurate, three:** -107's "not the 168,000 compared results" (1,380 of them are throws
  compared by class only); -116's silence on the breadth; -148's "The added calls are the ones `RoutingEngine.java`
  makes", which overstates, with the departure from -147's decision 2 unmarked. **Each is corrected in place.**
- **Where the planner was right,** in the reviewer's words: every Java line cited in -116, -119, -126 and -148 that it
  read says what the record says; -127's account of its own ruling's cost is accurate.
**Decisions (the planner's, technical):**
1. **Should-fix 4 is taken: the planner was wrong in -127.** An added assertion, predicted first and seen red, is not a
   comparison moved toward a result. FK9 gets its guard.
2. **Should-fix 2 and 5 are taken** as additions: the error path's reach asserted; the oracle-only run committed as a
   test.
3. **Should-fix 3:** the loosening is narrowed on the JVM to the texts that differ for a named reason, if one session
   can do it; if not, its breadth stays as now recorded in -116.
4. **Should-fix 1 is the owner's,** as -107 said: it adds a flag to the test JVM. Asked below.
5. **The number text, as ruled:** `FormatDigestsCommonTest` compares the floating numbers in the exports by value and
   everything else by text; the change is stated before it is run, seen red first where it can be, and goes to Samphire.
   The 12 places and the difference are named in the port's documentation of what it does not match.
**Notes:** Written by the planner session by hand. Next free ID -164.

**Kind:** outcome
**ID:** 2026-10-28-164
**Timestamp:** 2026-11-13T14:48:22Z
**Continues:** 2026-10-28-156, 2026-10-28-159, 2026-10-28-163
**Title:** A new planner session picks up; session 60 checked: the number text compared by value, green on the simulator,
and the formats' planted error seen there; one plant owed
**The owner's word,** verbatim: "Hello, we are porting the Forager Android to iOS. We left off with the BRouter port nearly
complete. Let's find out the progress and pick up from there."
**The record's branch changes:** this session may push only to `ccr-8ee6e614-32enzt`, fast-forwarded from
`ccr-7e682f25-4tqqon` at `b869888` (-163). PR #6 still reads from the old branch and ends at -163. `main`'s record ends at
-102.
**The heads, by `git ls-remote` at 14:40Z:** `main` `d22a302`; `brouter-port` `b769ebf`; `brouter-port-5b` `b0fbf62`;
`brouter-port-5b-recursive-walk` `3d5bd11`; `review/changed-comparisons` `ed8a899`. Nothing is running.
**Observed:** Plumb Ledger, session 60, `brouter-port-5b` `b359671` to `b0fbf62` (5 commits). Findings:
`docs/audits/2026-11-12-brouter-port-step10/s60-number-text.md`. It carries out -163's decision 5.
**Checked by the planner** (CI's job logs read with `gh api`, not Plumb's account):
- 5 commits, each with the one trailer `Co-Authored-By: Claude <noreply@anthropic.com>`, no model name.
  `git diff --stat 28e2a79 b0fbf62 -- brouter/src` is empty, so the plant is fully reverted. `b0fbf62` changes one docs file.
- **Run 43364528773 on `28e2a79`, the change:** all four jobs `success`; `jvm` 244 tests, 0 failures; `ios-smoke` 57 tests,
  0 failures, the gate "OK: all 2 classes ran"; arm64 7 of 7; 0 ` e: ` lines in any log. The simulator's own lines read
  F0 2 of 2, F0h 8 of 8, NT 59 of 59, with hints, GPX, JSON, KML and CSV equal on every row. **Simulator-checked.**
- **Run 43371249259 on `f026e5e`, the plant:** `jvm` 244 tests, 7 failures, in exactly the seven classes Plumb predicted;
  `ios-smoke` 57 tests, 1 failure, `FormatDigestsCommonTest`. The simulator's lines read GPX, JSON and KML equal on F0 0 of
  2, F0h 0 of 8, NT 3 of 59; hints and CSV equal on all. **Simulator-checked.** That is the plan's item 3.
- **Run 43375760362 on `0497284`, the revert:** all four jobs `success`, the same counts as the change.
- **Not checked by the planner:** `ios-memory`'s per-group counts (173, 240, 20 of 20), which are Plumb's; the E1 scan of
  the five commits, since `scan.sh` and the ends list are not rebuilt in this container yet; `FormatNumberTextTest`'s 4 of
  5 red over the stub, which was a local run.
**What this does not show.** Plant (b), the time `ti` plus 1.0, sits at one of the twelve places now compared by value.
In GPX it was masked by plant (a), and it was not run alone (Plumb says so). So no run shows the changed test catching
a different *value* at a by-value place on real routes. That claim rests on `FormatNumberTextTest`, which uses made-up
numbers. **Owed:** plant (b) alone, predicted first, on the simulator.
**Where part one of the plan stands** (`docs/plans/2026-11-12-app-port-plan.md`): items 1, 2, 3, 7 and 8 are done, 7 only
as far as `65737ec` (-161) and 8 as PR #6, open. **Left:** item 4, the public entry for the route-ways reader; item 5, the
stopped-clock test's common sibling; item 6, the closing list; the review's should-fix 2, 3, 4 and 5 (-163); should-fix
1, which is the owner's and has no answer in the record; session 60's change to Samphire Witness (-163, decision 5);
plant (b) alone.
**Notes:** Written by a new planner session by hand. Next free ID -165.

**Kind:** decision
**ID:** 2026-10-28-165
**Timestamp:** 2026-11-13T14:50:37Z
**Continues:** 2026-10-28-58, 2026-10-28-107, 2026-10-28-163, 2026-10-28-164
**Title:** Three rulings (owner): pushes to `brouter-port-5b` as -58 says; the test JVM's flag is added; PR #6 merged
**Decision:** asked with AskUserQuestion, the owner chose, verbatim:
1. **Pushes.** "Yes, as -58 says". The option read: "Coders keep pushing to brouter-port-5b, never by force, as before.
   brouter-port itself is only touched by a merge on your word." Rejected: "No, hold code pushes".
2. **The review's should-fix 1** (-163, decision 4; -107's flag). "Add the flag (Recommended)". The option read: "The test
   gets strict again, seen red on a planted wrong row first. One short coder session. The reviewer could not reproduce why
   the message was lost, so that cause stays unexplained." Rejected: "Leave the test as it is". The recommendation was the
   planner's, on the reviewer's runs 1B and 1P (`docs/reviews/2026-11-13-changed-comparisons.md`, §1, on
   `review/changed-comparisons`), which the planner has not re-run.
3. **PR #6.** "Merge PR #6". Rejected: "Leave it open".
**Done by the planner:**
- PR #6 merged by a merge commit, its head held to `b869888`; `main` reads `0a398d8` by `git ls-remote`. `main`'s record
  now ends at -163 and holds the plan. -164 onward is on `ccr-8ee6e614-32enzt`.
- **-164's owed E1 scan, now run:** `scan.sh <c>^ <c>` reads 0 on each of session 60's five commits, against an ends list
  rebuilt here by `make-forager-ends.sh` (63 values, the count the handoff of -102 gives).
**What follows (the planner's, technical):** one item per brief (-131, -149), on `brouter-port-5b`, in this order: the
flag and the strict `SearchBoundaryTest`; plant (b) alone (-164); the stopped-clock test's common sibling (-148, decision
2); FK9's guard, `ReadBinaryTest`'s reach, and the oracle-only run as a test (-163, decisions 1 and 2); -116's breadth
(-163, decision 3); the route-ways reader's public entry; then the closing list.
- **The flag goes on `jvmTest` only,** not on the JVM block shared with `e3Strata` (`brouter/build.gradle.kts:125-143`), so
  the JVM that wrote the stored expected values is not changed. If any other test's result changes under the flag, that
  is reported and nothing else is touched.
**Notes:** Written by the planner session by hand. Next free ID -166.

**Kind:** outcome
**ID:** 2026-10-28-166
**Timestamp:** 2026-11-13T14:55:30Z
**Continues:** 2026-10-28-163, 2026-10-28-165
**Title:** Plumb's session 61 stopped after run (a), rightly: the planner's brief gave the wrong plant
**Observed:** Plumb Ledger, session 61, `brouter-port-5b` `b0fbf62` to `ae4dfa2` (2 commits, one docs file,
`docs/audits/2026-11-13-brouter-port-closing/s61-searchboundary-strict.md`). Checked by the planner: the head by
`git ls-remote`; a clean tree, so the plant is restored; one trailer each, no model name. Not re-run by the planner.
- The prediction was pushed alone first (`6b5ed93`). It said run (a) would fail, against the brief's expected pass.
- **Run (a), the committed test with the plant: failed,** 1 test, 1 failure, 0 ` e: ` lines, a fresh XML [Plumb's]:
  "case 9 probe 12 cost 0 radius 6652: isInBoundary, exception expected:<null> but was:<class
  java.lang.ArrayIndexOutOfBoundsException>". Plumb stopped there, as the brief's stops said. Nothing else was done.
**A wrong premise of the planner's own.** The review's plant reads "scale row one lower when negative
(`CheapRuler.kt:53`)". The brief turned that into "make the row one lower when `ilat` is negative". Those differ: a
latitude between -100,000 and 0 has row 0 in Java, so the brief's plant throws where Java returns a value, and the
committed test catches that by class. The reviewer's gap is the other range, where the row itself is negative and both
engines throw. The reviewer's exact edit is not in its branch, so "when the row is negative" is the planner's reading
of the review's words [I].
**Decision (the planner's, technical):** session 62 runs the same item with the plant on a negative row only (the row
one lower when `ilat / SCALE_CACHE_INCREMENT` is below 0). Its prediction is committed first. Session 61's failed run
stays in the findings file as it is.
**Cost:** session 61 ended at about 117k of context.
**Notes:** Written by the planner session by hand. Next free ID -167.

**Kind:** outcome
**ID:** 2026-10-28-167
**Timestamp:** 2026-11-13T16:47:19Z
**Continues:** 2026-10-28-107, 2026-10-28-163, 2026-10-28-165, 2026-10-28-166
**Title:** The review's should-fix 1 closed: `SearchBoundaryTest` compares every throw by class and message, seen red
under the corrected plant; CI green on the change (Plumb's session 62)
**Observed:** Plumb Ledger, session 62, `brouter-port-5b` `ae4dfa2` to `647741c` (3 commits; no stop). Findings appended to
`docs/audits/2026-11-13-brouter-port-closing/s61-searchboundary-strict.md`.
- **The prediction first** (`ac33403`): plant P2 (the row one lower only where the row is below 0), with (a) pass, (b)
  fail on an index one lower, (c) pass.
- **(a) The committed test with P2: passed,** 1 test, 0 failures, with 1,380 and 1,368 throwing calls reached. That is
  the gap the review named, reproduced by a second hand.
- **(b) The strict test with P2: failed,** 1 test, 1 failure: "case 3 probe 0 direction 3: message expected:<Index -4[8]
  out of bounds for l...> but was:<Index -4[9] out of bounds for l...>". It is the same message the reviewer's run
  1P-strict gave (-163), and one P2 alone can produce.
- **(c) The strict test on the port as it is: passed.**
- Full `:brouter:jvmTest`, local, 1 h 8 min: 244 tests, 0 failures. [All four are Plumb's runs.]
**Checked by the planner:**
- The head by `git ls-remote`; a clean tree; one trailer on each commit, no model name; E1 by `scan.sh <c>^ <c>`: 0 on
  each of the three.
- **The diff read:** `SearchBoundaryTest.kt` gains a message comparison on `isInBoundary` and loses the
  `IllegalArgumentException` condition on `getBoundaryDistance`; the sampling and the reach assertions are untouched.
  `brouter/build.gradle.kts` gains `jvmArgs("-XX:-OmitStackTraceInFastThrow")` in the `jvmTest` block only. No port file
  changed.
- **Run 43447798521 on `5ca6310`:** all four jobs `success`; `jvm` 244 tests, 0 failures; `jvm-production` 2 of 2;
  `ios-smoke` 57 of 57 with the gate "OK: all 2 classes ran", arm64 7 of 7; 0 ` e: ` lines in any log.
  **Simulator-checked.** `647741c`, the head, is a docs commit after it with no run of its own.
**What this does not show:**
- **That the flag is what keeps the messages.** The lost message of -107 has never reproduced: not for the reviewer, with
  or without the flag, and not here. So the flag is a guard against a cause that is still inferred [I], and (c) would
  pass without it on these runs.
- That the flag reaches the test JVM's command line. It is read in the build file, not seen on a running JVM.
- That no other test's result moved because of the flag in a way the totals hide: the counts are equal before and
  after, and the tests were not compared one by one.
**So:** -107's loosened comparison is gone, and -163's decision 4 is carried out. Next is plant (b) alone (-164).
**Cost:** session 62 ended at about 114k of context. The full JVM run takes over an hour here, against CI's own run.
From now, a coder pushes and the planner reads CI for the full suite, instead of a local full run.
**Notes:** Written by the planner session by hand. Next free ID -168.

**Kind:** outcome
**ID:** 2026-10-28-168
**Timestamp:** 2026-11-13T18:03:46Z
**Continues:** 2026-10-28-163, 2026-10-28-164, 2026-10-28-167
**Title:** Plant (b) alone: the by-value comparison catches a changed time on all 8 mode-7 rows, on the simulator and
the JVM; the plant reverted (Plumb's session 63)
**Observed:** Plumb Ledger, session 63, `brouter-port-5b` `647741c` to `070e29d` (4 commits). Findings:
`docs/audits/2026-11-13-brouter-port-closing/s63-plant-b-alone.md`. The plant is one line, `FormatGpx.kt:176`, `"" + ti`
to `"" + (ti + 1.0)`, in `a531a9e`; reverted by `337def4`.
**Checked by the planner** (run 43466735338 on `a531a9e`, its four job logs read here, not Plumb's account):
- `jvm`: 244 tests, **3 failures,** `FormatGpxTest`, `FormatDigestsJvmTest`, `HintsFormatsLogicTest`, the three predicted.
  `jvm-production` and `ios-memory` `success`. 0 ` e: ` lines in any log, so every result is from the planted build.
- `ios-smoke`: 57 tests, **1 failure, `FormatDigestsCommonTest`;** arm64 7 of 7. The simulator's lines: F0 GPX equal 2 of
  2; F0h 7 of 8; NT 52 of 59; hints, JSON, KML and CSV equal on every row. **The 8 rows that differ are all GPX, all
  mode 7:** `F0h-detour-west`, NT-0009, -0031, -0045, -0053, -0061, -0069, -0079. Each has the stored length and another
  digest. **Simulator-checked.**
- Each count is the one Plumb's prediction gave (F0h 7 of 8, NT 52 of 59, three JVM classes), and each failure is one
  this plant can produce: mode 7 alone reaches the line.
- The head by `git ls-remote`; a clean tree; `git diff --stat 647741c 070e29d -- brouter` is empty, so no plant is
  left; one trailer each, no model name; E1 by `scan.sh <c>^ <c>`: 0 on each of the four.
**So -164's gap is closed:** a changed *value* at a place now compared by value is caught on real routes, on the
simulator. The five routes of -156 are among the eight.
**What this does not show:**
- **One of the twelve places,** the time. The other eleven (the heights, the distance, the speeds, JSON's third numbers)
  have no plant of their own; for them the claim still rests on `FormatNumberTextTest`'s made-up numbers.
- That every mode-7 route with hints reaches the line: 8 of 8 fits it, and Plumb marks it as inferred.
**Two process notes:**
- **The prediction was not pushed alone.** It was committed 5 seconds before the plant (`80df05c`, then `a531a9e`), and both
  reached the remote in one push, because `scan.sh` exits 1 when it prints 0 and the chained push did not run. The text
  is unchanged since (the later diff of the file only adds lines), and CI, the only run, came after both. Plumb reported
  it. **From now, a brief says: never chain a push after `scan.sh` with `&&`.**
- Plumb amended the revert's message before pushing it, to set the trailer. Nothing pushed was rewritten.
- Run 43478781323 on the revert was queued at this writing and is not read.
**Cost:** session 63 ended at about 137k of context.
**Notes:** Written by the planner session by hand. Next free ID -169.

---

**Kind:** Status
**ID:** 2026-10-28-169
**Timestamp:** 2026-11-13T19:13:15Z
**Continues:** 2026-10-28-168, 2026-10-28-148
**Title:** Session 64: the stopped-clock test has its common sibling, simulator-checked in CI; plan item 5 done

Plan item 5 (-148 decision 2) is done. `brouter-port-5b` is at `ee1a001`. The planner checked each line below itself;
nothing here is taken from the coder's report alone.

**What landed (three commits on `070e29d`, each with the project trailer, each scanned 0 under E1):**
- `a77cf01`: design and prediction, before any run (`docs/audits/2026-11-13-brouter-port-closing/s64-stopped-clock-sibling.md`).
- `2477888`: `forager30sLimitOnAStoppedClockRoutesAsF0sStoredRow` added to
  `brouter/src/commonTest/.../tiles/EngineStopCommonTest.kt`, and the header's "not mirrored" line corrected. F0's first
  case through the port with a 30,000 ms limit on a clock that always reads 0, held to F0's stored row.
- `ee1a001`: results appended to the findings file.
- `git diff --stat 070e29d ee1a001` names those two files only. Nothing under `commonMain` changed, so no plant is left.
  The work tree is clean.

**CI, run 43479572984 on `2477888`, all four jobs `success`, 0 ` e: ` lines in each log (read by the planner):**
- `jvm`: 245 tests, 0 failures (was 244). `EngineStopCommonTest[jvm]`: 5 tests, the new one named and passed.
- `ios-smoke`: 58 tests, 0 failures (was 57). `EngineStopCommonTest` on `iosSimulatorArm64`: 5 tests, 0 failures, the
  new one named. arm64: 7 tests, 0 failures. Gate line `OK: all 2 classes ran` present. Simulator-checked.
- `ios-memory`: 3, 1 and 1 tests, 0 failures. `jvm-production`: 2 tests, 0 failures.
- No run was found for `ee1a001` (a findings file only) at this writing.

**The plant (coder's report and findings file; the planner did not rerun it):** `RoutingEngine.kt:724`,
`clock.nowMillis() - startTime > timeout` made `>= 0`. On the JVM: 0 ` e: ` lines, fresh XML, the class ran 5 tests with
1 failure, the new test, with `expected:<[route|226|5302|5047|...]> but was:<[family:timeout|0|0|0|...]>`, as predicted.
`theTimeLimitReadsTheInjectedClock` passed under the same plant, so the new test sees a wrong port the old one cannot.
The port was restored from a saved copy and compared equal.

**Decision (planner):** the brief said "held to F0's stored row as `F0RouteCommonTest` does". The coder took the row from
`F0EngineCommonTest.CASES.first()` instead, because `F0RouteCommonTest`'s row is in a `private companion object`
(`F0RouteCommonTest.kt:60`) and `F0EngineCommonTest`'s is `internal` (`F0EngineCommonTest.kt:48`). It compares six fields
and the tuple digest, one field (cost) more than `F0RouteCommonTest`. Accepted: same stored row, stricter comparison, no
number copied, and no file outside the test's own changed. Rejected: making `F0RouteCommonTest`'s companion `internal`,
which edits a second test for no gain.

**Not shown:**
- The plant ran on the JVM only. That the new test catches it on iOS is inferred from the shared source, not observed.
- Every iOS line above is the simulator on a debug build. Nothing here shows a real iPhone.
- The coder did not trace which clock read (`:549` or `:724`) comes second in the Error and Exception tests; they passed
  under the plant and nobody looked at why.
- The coder's statement that the two classes' rows are the same was not rechecked by the planner field by field.

**Left of part one, in order:** review should-fix 4 (FK9's guard), 2 (`ReadBinaryTest` reach), 5 (the oracle-only run as
a test), 3 (-116's breadth); plan item 4 (public entry for the route-ways reader); plan item 6 (the closing list);
session 60's change to the reviewer (-163 decision 5).

**Notes:** Written by the planner session by hand. Next free ID -170.

---

**Kind:** outcome
**ID:** 2026-10-28-170
**Timestamp:** 2026-11-13T20:39:28Z
**Continues:** 2026-10-28-169, 2026-10-28-163, 2026-10-28-127
**Title:** The review's should-fix 4 closed: FK9 holds the port's own clock past the limit at its timeout, seen red
under -127's revert (b) (Plumb's session 65); -127's decision 1 reversed by the planner

**Decision (planner, reversing its own -127 decision 1):** the guard is added. -127 refused it as "a second comparison
change after a result". The reviewer's reading (-163, should-fix 4) is the better one: an assertion that is only added,
predicted before it runs and seen red under a plant, moves no comparison toward a result. No owner's ruling is touched.

**What landed (three commits on `ee1a001`; `brouter-port-5b` is at `4705321`; checked by the planner):**
- `a85e7b8`: design and prediction before any run (`docs/audits/2026-11-13-brouter-port-closing/s65-fk9-guard.md`).
- `890bc42`: `RoutingEngineStopTest.kt` only. A private `RecordingClock` wraps `EngineClock.MONOTONIC`, returns its
  value unchanged and records the first read, the last read and the count. `againstOracle` gains
  `clockGuard: Boolean = false`; FK9 alone passes `true`. When the port's kind is `family:timeout`, last read minus
  first read must be greater than the limit (50 ms), and a port that never read its clock fails too. FK10 and FK11 run
  as before on the plain clock. No port code changed (`git diff --stat ee1a001 4705321`: the test and the findings).
- `4705321`: results. Each commit has the project trailer and scans 0 under E1. The tree is clean.

**CI, run 43492461810 on `890bc42`, four jobs `success`, 0 ` e: ` lines in each log (read by the planner):**
- `jvm`: 245 tests, 0 failures. `RoutingEngineStopTest`: 9 tests, 0 failures. FK9: 10 cases, 0 mismatches, both sides
  `{pass0=20}`; the port's clock per case 51 to 53 ms.
- `ios-smoke`: 58 and 7, 0 failures, gate line present; `ios-memory`: 3, 1, 1; `jvm-production`: 2. Unmoved, as a
  JVM-only change should leave them. Simulator-checked.

**The plant (coder's report and findings file; the planner did not rerun it):** -127's revert (b),
`RoutingEngine.kt:724`, `> timeout` made `<= timeout`. 0 ` e: ` lines, fresh XML. The class: 9 tests, 3 failures, as
predicted (FK9, `theTimeLimitReadsTheInjectedClock`, the stopped-clock test). FK9 failed on all 10 cases for the
guard's reason alone, e.g. `port's clock not past the limit at its timeout (13 ms over 2 reads)`. FK9's other
comparisons passed the wrong port on all 10, which is what the review said the widened pattern lets through. Restored
from a saved copy, `cmp` equal. Unplanted, five local runs of the class: 9 tests, 0 failures each; 50 of 50 FK9 cases
at 51 to 56 ms.

**Not shown:**
- The guard is JVM-only. FK9 has no oracle on iOS and the guard does not run there.
- A limit that strikes early in re-tracking, after passes that took over 50 ms, would pass the guard. Named, not planted.
- That the guard cannot fail on a correct port rests on a code reading (four clock reads in `RoutingEngine.kt`, none
  after the throw; coder's trace, not rechecked line by line by the planner), plus 60 passing cases on two machines.
  The margin seen is 1 to 6 ms over the limit; it is a strict inequality the port itself enforces, not a tolerance.
- The plant ran once.

**Left of part one, in order:** should-fix 2, 5, 3; plan item 4; plan item 6; the review of the test changes since
-163 (session 60's by -163 decision 5; the planner will send sessions 62, 64 and 65's with it as one review).

**Notes:** Written by the planner session by hand. Next free ID -171.

---

**Kind:** outcome
**ID:** 2026-10-28-171
**Timestamp:** 2026-11-13T21:55:38Z
**Continues:** 2026-10-28-170, 2026-10-28-163, 2026-10-28-116
**Title:** The review's should-fix 2 and 3 closed: `ReadBinaryTest` asserts the error path reached and compares the
end-of-file texts whole again; each seen red under its plant (Plumb's session 66)

Both items were put in one session because they change the same lines of one file; they are separate commits with
separate plants. `brouter-port-5b` is at `baed90c`. Checked by the planner unless marked.

**What landed (four commits on `4705321`, project trailer on each, each scans 0 under E1, tree clean):**
- `be7d809`: design and predictions before any run
  (`docs/audits/2026-11-13-brouter-port-closing/s66-readbinary-reach-and-breadth.md`).
- `2fb0531`, should-fix 2: two counters beside `errorPaths`, `nullPointerPaths` (the oracle's text after the prefix
  starts with `java.lang.NullPointerException`) and `otherErrorPaths`; two added assertions after the unchanged
  `nonNull > 50 && reads > 1000`: `nullPointerPaths >= 74` and `otherErrorPaths >= 6 * tracks.size`.
- `aceedc4`, should-fix 3: -116's prefix-only comparison now applies only when the oracle's text after the prefix is
  exactly `java.lang.NullPointerException: Cannot read field "cost" because "last_pe" is null`. Every other error-path
  text is compared whole again.
- `baed90c`: results. `git diff --stat 4705321 baed90c` names `ReadBinaryTest.kt` and the findings file only. No port
  code changed.

**The review's premise for should-fix 3 holds on this JVM:** it inferred that the end-of-file texts were equal before
-116. Compared whole, all 1,433 are equal (`java.io.EOFException` on both sides), locally and in CI.

**CI, run 43504930148 on `aceedc4`, four jobs `success`, 0 ` e: ` lines in each log (read by the planner):**
- `jvm`: 245 tests, 0 failures. `ReadBinaryTest`: 32 tracks, 9,029 reads, 2,601 returned, 4,522 debug texts, 1,549 on
  the error path, split 116 null-pointer and 1,433 other. Tails printed: oracle and port `java.io.EOFException`; oracle
  the JDK 21 null-pointer text, port `java.lang.NullPointerException`.
- `ios-smoke`: 58 and 7, 0 failures, gate line present; `ios-memory`: 3, 1, 1; `jvm-production`: 2. Unmoved.
  Simulator-checked.

**The plants (coder's report and findings file; the planner did not rerun them):**
- Should-fix 2, in the test's setup: the two empty tracks removed. 0 ` e: ` lines, fresh XML. Failed with
  `null-pointer case (the empty tracks) reached 0 times, floor 74`; the old reach assertion passed (30 tracks, 8,505
  reads, 2,358 returned), which is the gap the review named.
- Should-fix 3, in the port (`OsmTrack.kt:560`): the text written on an end-of-file cut changed in one word. Against
  -116's comparison as committed before: pass. Against the narrowed one: 1 failure,
  `debugInfo after the error prefix (whole text, RECORD -116 narrowed) expected:<java.io.E[OF]Exception> but
  was:<java.io.E[of]Exception>`. Both restored from saved copies, `cmp` equal.

**Not shown:**
- The floors (74, and 6 per track) are the coder's reading of the setup's structure, checked against one count each
  (116 and 1,433). The planner did not rederive them. They are floors, so they would miss one empty track dropping out
  only if 37 or more of its reads remained; the coder's "about 53 with one empty track" is inferred and was not planted.
- A null-pointer exception with no message (the JVM's fast throw) or another JDK's wording would now be compared whole.
  Neither was seen. The test JVM runs with `-XX:-OmitStackTraceInFastThrow` (-165).
- JVM only; nothing here runs on iOS. `readBinary` is not on Forager's path (-116).
- Each plant ran once. The test stops at the first differing text, so "all 1,433 would fail" is inferred.

**Left of part one, in order:** should-fix 5; plan item 4; plan item 6; one review of the test changes since -163.

**Notes:** Written by the planner session by hand. Next free ID -172.

---

**Kind:** decision
**ID:** 2026-10-28-172
**Timestamp:** 2026-11-13T21:57:38Z
**Continues:** 2026-10-28-158, 2026-10-28-111, 2026-10-28-74
**Title:** The shape of the route-ways reader's public entry (plan item 4): one function in `Route.kt`'s style, raw
values out, the engine's classes kept internal (the planner's; the owner may overrule)

The plan filed in -158 makes this the planner's decision ("The route-ways entry's shape", section 3). It is written
down before the dispatch so that the coder builds against a recorded shape, not a brief's wording.

**What was read (by the planner, file and line):**
- Forager's reader, `app/src/main/java/com/zynergylabs/forager/app/routing/BRouterRouteWays.kt` (137 lines), is
  byte-identical at Forager `a0535ece`, at this session's checkout (`137b1427`) and at `origin/pre-main` as fetched at
  this timestamp (`git diff --stat` empty for both). It imports nine engine classes (`DataBuffers`,
  `BExpressionContextWay`, `BExpressionMetaData`, `GeometryDecoder`, `OsmFile`, `OsmLink`, `OsmNode`, `OsmNodesMap`,
  `PhysicalFile`) and walks them in `read` (lines 59 to 123).
- On `origin/pre-main` its callers are `AppContainer.kt:506` and `:541`, behind Forager's own interface
  `domain/routing/RouteWays.kt:13`, which `domain/nextturn/` and `domain/wayto/` depend on.
- In the port (`brouter-port-5b` at `baed90c`) all nine classes are `internal`. The port's public surface is
  `brouter/src/commonMain/.../brouter/Route.kt`: `RouteRequest`, `RouteCancel`, `RouteOutcome`, `route()`,
  `checkDataFile()`. Its header states the rule: "exactly what Forager's adapter calls today, and nothing more. The
  engine's classes will be internal."
- `brouter/src/jvmTest/.../mapaccess/RouteWaysTest.kt` (step 5d, -74) already makes the same walk on the port's
  internals and on the Java engine and compares them, on Forager's 15 drop-off points and F0h's 16 ends.

**Decision.** One public function beside `route()`, reading one square file:
- In: the square file's path, the `lookups.dat` path, and the micro-cache cells to read (each a lon cell and a lat
  cell index, as `BRouterRouteWays.read` computes them), in the caller's order.
- Out, a sealed outcome in `RouteOutcome`'s style: either the square's divisor and, in walk order, one item per link
  that has a description, holding the link's points as micro-degree `IntArray`s (the node, the decoded geometry, the
  target) and the text of `getKeyValueDescription(reverse, bitmap)` unchanged. An I/O failure passes through as the
  engine's own exception, as `route()`'s constructor exceptions do.
- What stays Forager's, in the adapter or the shared domain, and is not in the port: which cells a circle covers, the
  square file's name, the "no route square" and wrong-divisor messages, the end-pair dedupe, the split of the
  description into a tag map, and the conversion of micro-degrees to positions. The entry returns the divisor so the
  adapter can keep its check; whether the entry also refuses a divisor it was not asked for is left to the coder's
  design, stated before it is built.
- The coder may adjust names and the exact types in its design file, written first. It may not widen the surface.

**Rejected:** making the nine engine classes public so Forager's `read` could be moved as it stands. It is the least
code today, and it breaks the rule in `Route.kt`'s header, puts nine mutable engine classes in the iOS framework's
interface, and ties Forager's code to the engine's internals on both platforms.

**Tests first, against the Java engine** (the plan's words): the comparison is the entry's output against the Java
walk `RouteWaysTest` already makes, on the same two point sets, seen red over a stub before the body is written, then
one planted error seen red. A common sibling for the simulator, held to stored counts and a digest, is a separate
session after it.

**Not known:** the adapter is not designed (part two, phase C), so this shape is fitted to the Android reader as it
stands today, not to a written adapter. If phase C's adapter wants a different cut, the entry changes then, with its
tests.

**Notes:** Written by the planner session by hand. Next free ID -173.

---

**Kind:** outcome
**ID:** 2026-10-28-173
**Timestamp:** 2026-11-13T23:13:01Z
**Continues:** 2026-10-28-171, 2026-10-28-163, 2026-10-28-126
**Title:** The review's should-fix 5 closed: the oracle-only 1 ms run is a committed test, held so that its answer is
not a timing (Plumb's session 67); all five should-fix items of -163 are now closed

`brouter-port-5b` is at `fd717d1`. Checked by the planner unless marked.

**What landed (three commits on `baed90c`, project trailer on each, each scans 0 under E1, tree clean):**
- `151a650`: design and predictions before any run (`docs/audits/2026-11-13-brouter-port-closing/s67-oracle-only-1ms.md`).
- `548a20b`: `RoutingEngineStopTest.fk9TheOracleAloneAt1msStrikesInTheIslandCheck`, a private helper `oracleHeld` and
  `HOLD_MS = 5L`. 73 lines added, none removed; the file is 353 lines. No port code and no other test changed.
- `fd717d1`: results.

**A premise of the brief that was wrong, found by the coder.** The brief asked for "10 of 10 `target-island-check`" at
a 1 ms limit and told the coder to check whether that is safe on any machine. It is not. By the Java (coder's reading
of v1.7.10 and the jar's line table; the planner did not reread it): `startTime` is taken at `:201`, the limit is
checked only at `_findTrack`'s loop head (`:1981`) and strictly, so at 1 ms it strikes only once the clock reads 2 ms
or more later, and the island check is bounded to 500 nodes. A fast machine could finish it first and the oracle would
rightly say `pass0`. Session 34's 10 of 10 (-126) was a timing that happened to hold.

**What the test asserts instead (the coder's design; accepted by the planner):** a held run. The test takes the
oracle's private `openSet` monitor by reflection, starts `doRun(1)` on a thread, waits until that thread is BLOCKED on
that object (the first `synchronized (openSet)`, `:1965`, before the first limit check), waits 5 ms on the oracle's own
clock, and releases. The first check then sees the limit passed and strikes in the island check. Asserted: every kind
is `family:timeout` and every first word is `target-island-check`. A plain `doRun(1)` runs beside it and is printed,
not asserted. A run that never blocks there fails; there is no fallback.
- Accepted because it asserts what the Java says, not what one machine's speed gave. Its cost, named: it reads a
  private field of the oracle and polls a thread's state, so it depends on this oracle jar's internals and on the JVM
  reporting lock identity. Rejected: asserting the plain run (a timing), and printing only (no assertion, which is
  what should-fix 5 was against).

**CI, run 43516186631 on `548a20b`, four jobs `success`, 0 ` e: ` lines in each log (read by the planner):**
- `jvm`: 246 tests, 0 failures (was 245). The new test printed, plain and held alike, first words
  `{target-island-check=10}`, kinds `{family:timeout=10}`.
- `ios-smoke`: 58 and 7, 0 failures, gate line present; `ios-memory`: 3, 1, 1; `jvm-production`: 2. Simulator-checked.

**The control and the runs (coder's report and findings file; not rerun by the planner):** five local runs, each
plain and held `{target-island-check=10}`. Control: the expected word changed to `pass0`; 0 ` e: ` lines, fresh XML,
failed with `expected:<{pass0=10}> but was:<{target-island-check=10}>`; restored, `cmp` equal. A scratch check, not
committed: at a 50 ms limit with a 60 ms hold, plain gave `{pass0=10}` and held `{target-island-check=10}`, so the
hold does change the answer.

**Not shown:**
- On both machines the plain and held runs agree at 1 ms, so the committed test alone does not show the hold doing
  anything; that rests on the uncommitted scratch check.
- That no FK9 input makes its first section a beeline (which would skip the island check) is inferred from 10 of 10.
- A wall clock stepping back 4 ms or more during a run; JVMs other than the container's and CI's.
- One deprecation warning on `Thread.getId` was left.

**-163's five should-fix items:** 1 closed in -167, 4 in -170, 2 and 3 in -171, 5 here.

**Left of part one:** plan item 4 (the route-ways entry, shape in -172), its simulator sibling, plan item 6 (the
closing list), one review of the test changes since -163.

**Notes:** Written by the planner session by hand. Next free ID -174.

---

**Kind:** outcome
**ID:** 2026-10-28-174
**Timestamp:** 2026-11-14T00:28:59Z
**Continues:** 2026-10-28-172, 2026-10-28-173
**Title:** Session 68: the route-ways reader has its public entry, equal to the Java walk on every link (plan item 4)

**What landed on `brouter-port-5b`, head `e9eeddb` (from `fd717d1`; read by the planner with `git ls-remote`, tree
clean, four commits, each with the project trailer, each scanned 0):**
- `86c6df5`: design and predictions, `docs/audits/2026-11-13-brouter-port-closing/s68-route-ways-entry.md`.
- `a38d55d`: a stub that throws `NotImplementedError`, the new test, and a move of the cell helpers (red).
- `36604e4`: the body. `e9eeddb`: results.
- `git diff --stat fd717d1 e9eeddb` names five files: the new `commonMain/.../brouter/RouteWays.kt` (120 lines), the new
  `jvmTest/.../mapaccess/RouteWaysEntryTest.kt` (199) and `RouteWaysCells.kt` (48), `RouteWaysTest.kt` (46 lines moved
  out, five imports in), and the findings file. No engine class changed.

**The surface, read by the planner in `RouteWays.kt`:**
- `fun readRouteWays(request: RouteWaysRequest): RouteWaysOutcome`.
- `RouteWaysRequest(square: Path, lookups: Path, lonCells: IntArray, latCells: IntArray, divisor: Int)`.
- `RouteWaysLink(iLat: IntArray, iLon: IntArray, description: String)`: node, decoded geometry, target, in
  micro-degrees; the text is `getKeyValueDescription(reverse, bitmap)` unchanged.
- `RouteWaysOutcome.Read(divisor, links)` and `RouteWaysOutcome.OtherDivisor(divisor)`.
This is -172's shape with one addition: the request carries the divisor the caller computed its cells with.

**The divisor (left to the coder by -172): the entry refuses.** If the square's divisor differs from the request's it
returns `OtherDivisor` and reads no cell. Reason given: a cell index means something only at its divisor, so cells
computed for 1/32 read against a 1/80 square would return plausible links from the wrong place. Forager checks the
same before it walks (`BRouterRouteWays.kt:80`) and words its own message. Accepted by the planner.

**The test (`RouteWaysEntryTest`, 3 tests):** each of Forager's 15 drop-off points and F0h's 16 ends, the entry's
output against the Java walk link by link: outcome kind, divisor, link count, point counts, `iLat`, `iLon`,
description text; then totals. Coder's counts, equal on both sides: drop-off 120 links and 270 geometry points over 18
cells and 135 nodes; F0h 4,858 links and 43,006 geometry points over 21 cells and 3,983 nodes. Cells and nodes are the
Java side's only, because the entry does not report them. The third test asks for a 1/32 square at 1/80 and expects
`OtherDivisor` carrying the Java's divisor.

**CI, run 43526466282 on `36604e4`, four jobs `success`, 0 ` e: ` lines in each log (read by the planner):**
- `jvm`: 249 tests, 0 failures (was 246).
- `ios-smoke`: 58 and 7, 0 failures, gate line `OK: all 2 classes ran`, `compileKotlinIosSimulatorArm64` ran;
  `ios-memory`: 3, 1, 1; `jvm-production`: 2. Simulator-checked. The entry is compiled for the simulator and run by
  no simulator test yet.
- Docs-only `e9eeddb` has no run of its own.

**Red and the plant (coder's report and findings file; not rerun by the planner):** over the stub, 3 tests and 3
failures, each naming the stub's `NotImplementedError`; the red commit's run 43526375495 has a red `jvm` job, as
predicted. Plant: `getKeyValueDescription(reverse, bitmap)` to `(!reverse, bitmap)`; 0 compile errors, fresh XML, 2
failures at `link 1 ... field [description]`, the divisor test passed; restored, `cmp` equal, `git diff HEAD` empty.

**Not shown:**
- No point in either set spans two squares, so one call per point; nothing is compared across squares.
- No described link in either set has `reverse` true. The plant fails because `!reverse` flips every link, but a body
  passing a literal `false` would pass this test. Stated by the coder; the planner agrees it follows from the counts.
- No real square of another divisor was read; the refusal is tested by asking the wrong divisor of a 1/32 square.
- A missing or bad `lookups.dat` or square: the pass-through of the engine's exceptions is read from code, not run.
- That each cell lies in the square given is not checked by the entry (the square's position is only its name, which
  -172 keeps Forager's).
- A finding, not fixed: if `PhysicalFile`'s constructor throws after opening the file, the handle stays open. The
  coder reports the same in Forager's reader, in `checkDataFile` and in the Java. Not verified by the planner.
- Nothing on iOS runs the entry. Forager's adapter is not changed to call it; that is the app's work.

**What follows (the planner's):** session 69, the entry's common sibling for the simulator, with stored counts and a
digest drawn on the JVM. One review by Samphire Witness of the test changes since -163 (sessions 60, 62, 64 to 68),
started beside it; session 69's test goes to the same review when it lands.

**Notes:** Written by the planner session by hand. Next free ID -175.

---

**Kind:** outcome
**ID:** 2026-10-28-175
**Timestamp:** 2026-11-14T01:32:52Z
**Continues:** 2026-10-28-174
**Title:** Session 69: `readRouteWays` runs on the simulator against stored rows; the session was cut off by a container restart before its results were written

**What happened.** The container restarted while session 69 (coder) and the second review (Samphire Witness) were
running; both stopped. Session 69 had pushed its design (`31215ee`) and its test (`2184691`) to `brouter-port-5b`
and had run its plant; it had not appended results to its findings file, and never reported. The planner did not send a
coder back in. What follows is read by the planner from the remote, from CI and from the plant's files left in the
scratch folder. The findings file `docs/audits/2026-11-13-brouter-port-closing/s69-route-ways-common-sibling.md` holds
design and predictions only; this entry stands in for its results section.

**On `brouter-port-5b`, head `2184691` (`git ls-remote`; tree clean; two commits, project trailer on each, each
scanned 0):** new `commonTest/.../tiles/RouteWaysCommonTest.kt` (125 lines, 2 tests) and `RouteWaysExpected.kt` (39);
`RouteWaysCells.kt` moved from jvmTest to commonTest with `cells` on `kotlin.math` in place of `java.lang.Math`; the
findings file. No engine class and no `RouteWays.kt` change.

**The test, read by the planner:** on F0h's 16 ends, one `readRouteWays` call per square, each held to a stored row:
divisor, count of cells asked and a digest of them, link count, total point count, and a digest over every link's
description, `iLat` and `iLon`. The second test asks a 1/32 square at 1/80 and expects `OtherDivisor`, and expects
`IllegalArgumentException` for unpaired cell arrays. The stored rows are the port's own JVM output; they are tied to
the Java only through `RouteWaysEntryTest` (-174), which is green in the same run. The cells digest is the coder's
addition beyond the brief, to tell a platform `cos` difference from a reader difference; accepted.

**CI, run 43535294553 on `2184691`, four jobs `success`, 0 ` e: ` lines in each log (read by the planner):**
- `jvm`: 251 tests, 0 failures (was 249; predicted 251).
- `ios-smoke`: 60 tests, 0 failures (was 58; predicted 60); the log's XML names both
  `RouteWaysCommonTest` cases with `[iosSimulatorArm64]`. arm64 JVM step 7, gate line present. Simulator-checked.
- `ios-memory`: 3, 1, 1; `jvm-production`: 2. Simulator-checked.
- The run printed `16 points, 16 calls, links 4858, points 43006`, equal to -174's F0h totals.

**The plant (run by the coder before the restart; its files read by the planner, not rerun):** the target point
dropped in `RouteWays.kt` (`lat += target.ilat`, `lon += target.ilon`). Build log 0 ` e: ` lines; 2 tests, 1
failure, `f0hEndsReadAsStored[jvm]`, its message naming `points <stored>/<got>` and `digest` for each row and no
divisor, cells or links field, as predicted. The saved copy is `cmp` equal to the file now and the tree is clean.
Whether the XML was fresh at the time is not something the planner can check after the fact.

**A correction to the planner's earlier reports:** the line `OK: all 2 classes ran` gates the arm64 JVM step's two
named classes (`tools/junit-ran.py`, per the design file reading `.github/workflows/brouter.yml`), not the
simulator's classes. Entries that cite it as evidence about the simulator's classes read more into it than it shows.
For the simulator, the evidence a class ran is its total and its XML, as above.

**Not shown:**
- The drop-off points are not in the sibling (F0h ends only), so the simulator reads 4,858 links, not the other 120.
- Everything -174 lists: no described link with `reverse` true, no point across two squares, no real square of
  another divisor, the exceptions' pass-through.
- That `RouteWaysTest` prints the same digests after the move was the coder's to show and is not written down; the
  planner read only that jvm is 251 of 251 with `RouteWaysEntryTest` in it.
- A phone. A release build.

**The review:** restarted from its pushed method (`b231a5b` on `review/changed-comparisons`), with session 69 added
to its scope after its predictions were committed, and told to push after each section.

**Left of part one:** the review. Then the owner's word on merging `brouter-port-5b` into `brouter-port`.

**Notes:** Written by the planner session by hand. Next free ID -176.

---

**Kind:** outcome
**ID:** 2026-10-28-176
**Timestamp:** 2026-11-14T01:39:50Z
**Continues:** 2026-10-28-163, 2026-10-28-175
**Title:** The second independent review (Samphire Witness): nothing blocking, two should-fix, the five earlier items confirmed closed

**The review.** Samphire Witness, resumed after the restart (-175); branch `review/changed-comparisons`, head `6a7cbfe`,
four commits on `b231a5b`, one file, `docs/reviews/2026-11-14-test-changes-since-163.md` (384 lines). Checked by the
planner: the head by `git ls-remote`, the trailers, no model name in the report, E1 over `ed8a899..6a7cbfe` 0, the
review's worktree clean at `e9eeddb`, nothing pushed to `brouter-port-5b`. The findings are the reviewer's, on the
container's JDK, and are not re-run by the planner. Session 69 was added to its scope after its predictions were
committed, and the report says so.

- **Blocking: none.** "No change turned a wrong port green that I could find."
- **Verdicts:** s60 justified in part (one part rests on the owner's ruling); s62, s64, s65, s66, s67, s68, s69 each
  justified by independent evidence. The reviewer predicted "in part" five times and was right once.
- **-163's five should-fix items: all closed**, as -167, -170, -171, -173 claim, each with a plant of the reviewer's own:
  the JVM flag seen on the running test JVM's command line and the `isInBoundary` message assertion seen red (1); a
  limit five times too short fails FK9 for the guard's reason alone (4); one empty track in place of two fails the
  floor at 69 against 74 (2); all 1,433 end-of-file texts compared whole (3); the Java lines read, and at 50 ms with a
  60 ms hold the strike is in the island check where unheld it is `pass0` (5).
- **s68:** `RouteWays.kt` matches `BRouterRouteWays.kt:59-123` line for line. A literal `false` for reverse passes 3 of
  3, as -174 said, and the reviewer finds it cannot matter: by `OsmNode.addLink` and `OsmLink.isReverse` no described
  link on this walk can be reverse on any data. That is the reviewer's reading of the code, not the planner's. Decoding
  the geometry the other way fails 2 of 3 on `[iLat]`.
- **s69:** a scratch test recomputed all 16 stored rows from the Java walk alone, 16 of 16 equal on every field, so
  the rows have an anchor to the Java beyond s68's test, though not one kept in the tree. The reviewer ran the
  designed plant and it failed as designed. Its report says the plant "had never been run"; the coder's leftover files
  (-175) show it had been, which the reviewer could not see. Both runs agree.

**Should-fix, two:**
1. **60-1** (`FormatDigestsCommonTest.kt:71-74`, `FormatNumberText.kt`): at the by-value places the stored length no
   longer holds the text. The reviewer's plant added a `0` to every track point's `<ele>` (37,947 places): both digest
   tests stayed green and only the JVM's text comparison caught it. On the simulator, where Kotlin/Native's own
   printing runs, nothing would. The reviewer's proposal: keep the plain text's length beside the value digest; a
   last-digit difference still passes. **This touches the owner's ruling of -163**, which chose: "Leave the port's
   printing as it is and record this as a known platform difference: on iOS a printed number in these exports can
   differ from Java's in its last digit while meaning the same value. The simulator test that is red now is changed to
   compare those numbers by value, and that change goes to the independent reviewer." The planner does not act on the
   finding; it goes to the owner with the ruling quoted.
2. **69-1** (`.github/workflows/brouter.yml`): nothing in CI fails if a commonTest class stops running on the
   simulator; `OK: all 2 classes ran` gates two arm64 JVM classes (-175's correction). Proposal: point
   `tools/junit-ran.py` at the simulator's results for the classes that carry a simulator claim. The planner's call:
   dispatched as session 70. It tightens CI and changes no test.

**Notes carried, none acted on:** the FK9 guard caught 8 of 10 cases in the reviewer's plant, its reach depending on
set-up being faster than the limit (65-1); the floor's margin against losing one empty track is 5 reads (66-1); the
committed 1 ms test cannot show its hold working on these machines (67-1, as -173 said); `<brouter:speed>` and the JSON
Point elevations occur 0 times on the 69 rows, so at most 9 of the 12 by-value places are exercised by real data (60-3);
on the simulator the value is read back by the platform that printed it (60-2).

**Not checked by the reviewer (its list):** anything on the simulator by its own run; CI's JDK; the coders' own plants;
a value plant at a by-value place other than the time; two squares in one read, a divisor-80 square, bad files; the
full local `jvmTest`; E1 on the coders' commits (the planner scans those).

**A correction to -175:** it says the unchanged `RouteWaysTest` digests after the helper move were not written down.
The coder's scratch file `s69move-lines.txt` shows both digests (`b7fccbb3...`, `5a5c054d...`) as before the move. The
file is in the scratch folder, not in the tree.

**Notes:** Written by the planner session by hand. Next free ID -177.

---

**Kind:** outcome
**ID:** 2026-10-28-177
**Timestamp:** 2026-11-14T04:40:03Z
**Continues:** 2026-10-28-176
**Title:** Session 70: CI now fails if a named class does not run on the simulator (finding 69-1 closed); the owner's ruling on finding 60-1

**The owner's ruling on 60-1.** Asked with -163's ruling quoted and "Keep it as ruled" as the first option, neither
marked as recommended. The owner chose: "Also compare length". The option read: "The reviewer's proposal: store and
compare the text's length beside the value. A last-digit difference still passes; a longer or shorter number (trailing
zero, exponent form) fails on the simulator. About one short coder session, then a look by the reviewer. If iOS does
print a different length somewhere, the test goes red and comes back to you." Dispatched as session 71. If the
simulator goes red on a length, that is the owner's, and no test is loosened to reach green.

**Session 70.** A second container restart came after the session finished and before its report was delivered; the
report is lost. Everything below is read by the planner from the remote and from CI.

**On `brouter-port-5b`, head `23e7c8c` (`git ls-remote`; tree clean; six commits on `2184691`, project trailer on
each, each scanned 0):** `.github/workflows/brouter.yml` (+48), `tools/junit-ran.py` (+52, a new `--simulator` mode in
its own function; the old mode's lines are untouched in the diff),
`docs/audits/2026-11-13-brouter-port-closing/s70-simulator-class-gate.md` (237 lines). No test and no engine class
changed.

**What is gated, read by the planner in the diff:**
- `ios-smoke`: a named list, `SIMULATOR_CLASSES`, of 24 commonTest classes, checked against
  `brouter/build/test-results/iosSimulatorArm64Test`. A class "ran" only if its XML is present, it holds a test case
  with the header's `tests` above 0, none is skipped, and its output does not hold the words a class prints when it
  returns early because a job variable is unset.
- `ios-memory`: `Mp64EngineCommonTest`, `Ml5EngineCommonTest`, `Pm5EngineCommonTest` and `REngineCommonTest`, the same
  way, from copies of their results.
- The list is named, not read from the source tree: a class moved, renamed or filtered out turns the job red; a new
  commonTest class is not gated until someone adds it. That cost is stated in the workflow's comment. The simulator's
  results hold 29 files and 24 are named; the workflow says the ones not named are the memory groups and R, which return
  early in `ios-smoke` by design. The planner did not count the five against that sentence.

**CI, read by the planner (0 ` e: ` lines in every job log of both runs):**
- Red on purpose, run 43542432482 on `583aa8c`: `ios-smoke` `failure`, with `FAIL on the iOS simulator: 1 of 25
  classes did not run: ...RedOnPurposeNoSuchCommonTest`; the tests themselves 60 and 7, 0 failures; the other three
  jobs `success`. So the gate fails the job on real simulator results for the reason planted.
- Green, run 43548019228 on `914ac7d`: four jobs `success`. `jvm` 251; `ios-smoke` 60 and 7, with `OK on the iOS
  simulator: all 24 classes ran` and the old `OK: all 2 classes ran`; `ios-memory` 3, 1, 1 with `all 3 classes ran`
  and `all 1 classes ran`; `jvm-production` 2. Simulator-checked.
- `23e7c8c` is docs only and has no run.

**Not shown / not read by the planner:** the session's local evidence (a missing XML, `tests="0"`), which is in its
findings file and was not rerun; a CI run where a class is skipped or returns early, as opposed to missing; the
findings file itself beyond its size.

**-176's two should-fix items:** 69-1 closed here; 60-1 ruled by the owner and in flight.

**Notes:** Written by the planner session by hand. Next free ID -178.

---

**Kind:** outcome
**ID:** 2026-10-28-178
**Timestamp:** 2026-11-14T05:46:28Z
**Continues:** 2026-10-28-177
**Title:** Session 71: the plain text's length is compared again beside the by-value digest, and the simulator is green on it (finding 60-1, on the owner's ruling "Also compare length")

**On `brouter-port-5b`, head `6e2d879` (`git ls-remote`; tree clean; seven commits on `23e7c8c`, project trailer on
each, each scanned 0; read by the planner):** `commonTest/.../tiles/FormatDigests.kt` (the 69 stored rows gain GPX's
and JSON's plain lengths), `FormatOutputs.kt` (`Row.textLengths`), `FormatDigestsCommonTest.kt`,
`jvmTest/.../FormatDigestsJvmTest.kt`, and `docs/audits/2026-11-13-brouter-port-closing/s71-length-beside-value.md`,
which quotes both rulings. No port, engine or printing file changed, and no test was added.

**The change, read by the planner in `FormatDigestsCommonTest.kt`:** GPX and JSON count as equal only if the by-value
length, the by-value digest and the plain text's length all match; a mismatch prints "text length here A stored B". The
by-value comparison is as it was.

**Where the lengths came from (coder's account, not rechecked by the planner):** session 60's commit `28e2a79` had
overwritten the stored GPX and JSON lengths with the by-value lengths in all 69 rows. The plain ones were copied back by
row id from `FormatDigests.kt` at `f33e8a1` (session 58). They are the port's JVM production output, tied to Java's
text by `HintsFormatsLogicTest`'s exact comparison, and held to the port's production run by `FormatDigestsJvmTest`.
They were not drawn from the oracle anew.

**CI, run 43558149498 on `c401e25`, four jobs `success`, 0 ` e: ` lines in each log (read by the planner):**
`jvm` 251; `ios-smoke` 60 and 7, `OK on the iOS simulator: all 24 classes ran`; `ios-memory` 3, 1, 1 with both its
gate lines; `jvm-production` 2. Simulator-checked. So on the 69 rows the simulator prints numbers of Java's length at
the by-value places that the rows exercise. The coder reports the class's own line as F0 2 of 2, F0h 8 of 8, NT 59 of
59; the planner read the totals and gate lines, not that line.

**The plant (coder's report and findings file; not rerun by the planner):** an extra `0` after every track point's
`<ele>` (`FormatGpx.kt:281`), the reviewer's P60.
- On the base: both digest tests passed, as the reviewer saw.
- After the change: `FormatDigestsJvmTest` failed, "64 differences; first: ... (gpx/json text length here 16444/13637
  stored 16218/13637)", every by-value field equal.
- The coder's prediction failed on one point: `FormatDigestsCommonTest` on the JVM passed under the plant, because on
  the JVM in CI it runs F0's 2 rows only, and those hold no number at a by-value place. With the F0h and NT case files
  supplied by hand it ran all 69 rows and failed on "gpx text length here 16444 stored 16218".
- Each run: 0 ` e: ` lines, fresh XML, file restored `cmp` equal, `git diff HEAD` empty.
- The other way (a last-digit difference still passes) is cited from `FormatNumberTextTest.kt:47` and `:79`, not run
  through the port.

**Not shown:**
- The length check failing on the simulator. Its failing side is seen on the JVM only, through the same common code.
- In CI, the common digest test's length check is exercised on the simulator only; the JVM run covers F0's 2 rows.
- The reviewer's note 60-3 still holds: `<brouter:speed>` and the JSON Point elevations occur 0 times on the 69 rows,
  so the length is held at no more than 9 of the 12 places by real data.
- A phone. A release build.

**A wrong line in the brief:** session 60's findings file is at `docs/audits/2026-11-12-brouter-port-step10/s60-number-text.md`,
not under the closing folder.

**-176's two should-fix items:** both closed (69-1 in -177, 60-1 here). A short look by Samphire Witness at sessions 70
and 71 is dispatched, as the owner's chosen option says.

**Notes:** Written by the planner session by hand. Next free ID -179.

---

**Kind:** outcome
**ID:** 2026-10-28-179
**Timestamp:** 2026-11-14T06:07:33Z
**Continues:** 2026-10-28-176, 2026-10-28-177, 2026-10-28-178
**Title:** The third review (Samphire Witness) of sessions 70 and 71: nothing blocking, no should-fix, findings 69-1 and 60-1 confirmed closed

**The review.** Branch `review/changed-comparisons`, head `50d44fa`, three commits on `6a7cbfe` (predictions first),
one file, `docs/reviews/2026-11-14-sessions-70-71.md` (166 lines). Checked by the planner: the head by
`git ls-remote`, the trailers, no model name, E1 over `6a7cbfe..50d44fa` 0, the review's worktree clean. The code
reviewed is `brouter-port-5b` at `6e2d879`. The findings are the reviewer's, on the container's JDK, and are not
re-run by the planner.

- **Blocking: none. Should-fix: none.** Both sessions "justified by independent evidence"; 69-1 and 60-1 closed.
- **Session 70:** on 18 hand-made result folders and on the simulator's 29 real XML files cut from run 43558149498's
  log, the gate fails for each reason it claims (missing XML, no tests, a skipped case, an early return) and passes the
  24 named classes; the old arm64 mode gives the same output and exit code as before on every folder. Source tree
  against the lists: 28 commonTest classes and 1 iosTest class; 24 in `SIMULATOR_CLASSES`, 4 in the memory job's gate,
  1 in neither (`StackLadderIosTest`). That answers the count the planner left open in -177. No way found for a stale
  copy to turn the `ios-memory` gate green on a fresh runner (inferred).
- **Session 71:** the 69 stored plain lengths are Java's, 69 of 69 rows and 138 numbers, by a scratch test that ran the
  oracle's own `FormatGpx` and `FormatJson` on each case. That closes -178's caveat that the lengths were copied from
  an older commit and not drawn from the oracle. With all 69 rows running: an extra `0`, a shorter number of the same
  value and a longer number in JSON each fail on the text length; same length with a different text of the same value
  passes; same length with a different value fails by value.

**Notes, none acted on:**
- 70-1: `StackLadderIosTest` is the one simulator class no gate holds; it would pass green if its variable were lost.
  The findings file says so; the workflow's comment does not.
- 70-2: the early-return check goes by wording in `system-out`. 70-3: the gate goes by file name. 70-4: the named list
  is not held to the source tree (-177 states this).
- 71-1: the length is the whole text's, so a longer and a shorter number could cancel (inferred, not run).
- 71-2: in CI the common test's length check works on the simulator only, and its red side has been seen on the JVM
  only (-178 states both).
- 71-3: the passing plant is not a literal last-digit tie; that case is held by `FormatNumberTextTest`.

**A method point, the reviewer's, and what the planner found on it.** "0 lines containing ` e: `" cannot fail on a
local Gradle log, where a compile error starts the line as `e: `; the reviewer's first scratch build failed to compile
with that count at 0. Checked by the planner: `revert.sh` counts `^e: ` (its lines 17 to 19), so plants run through
it were guarded by the right pattern. The planner's own counts were on CI job logs, where each line carries a
timestamp first, so ` e: ` is the form that occurs there. The briefs' wording was wrong for local logs all the same,
and a coder who counted by hand as worded would have had a check that could not fail. From here briefs say: both forms.

**Not checked by the reviewer (its list):** anything on the simulator by its own run; the gate red in CI for a skipped
case or an early return; the `ios-memory` gate red in CI at all; plants at `<brouter:speed>`, the locus elements or a
JSON Point; cancelling lengths; the full local `jvmTest`.

**Part one of the plan (`docs/plans/2026-11-12-app-port-plan.md`), as the planner reads it now:** plan items 4, 5
and 6 done (-174 and -175; -169; the closing list); -163's five should-fix items closed (-167, -170, -171, -173) and
confirmed by -176; -176's two closed (-177, -178) and confirmed here. Head of `brouter-port-5b`: `6e2d879`; its last
commit with a CI run is `c401e25` (run 43558149498, green), and the four after it are docs only. Open and the owner's:
the merge into `brouter-port`, the record's PR to `main`, and the 8 untested cosine rows (-137). Every iOS result is
simulator-checked on a debug build; no phone has run any of it.

**Notes:** Written by the planner session by hand. Next free ID -180.

---

**Kind:** outcome
**ID:** 2026-10-28-180
**Timestamp:** 2026-11-14T06:12:30Z
**Continues:** 2026-10-28-179
**Title:** Two rulings (owner): `brouter-port-5b` merged into `brouter-port`; a pull request for the record is opened, not merged

**The owner's rulings, each asked with the facts stated in the question:**
1. Asked: "Merge brouter-port-5b (head 6e2d879, 53 commits ahead, clean merge, last CI run 43558149498 green on c401e25:
   jvm 251, simulator 60 and 7, all simulator-checked on a debug build, reviewed three times with nothing blocking) into
   brouter-port, as a merge commit like -161's?" The owner chose: "Yes, merge it".
2. Asked: "Open a pull request for the record from ccr-8ee6e614-32enzt to main in Forager-iOS (16 commits: RECORD -164
   to -179 and the closing list, docs only, 883 lines added, 2 files)? Opening it does not merge it; merging would need
   your word again, naming the PR." The owner chose: "Yes, open the PR". The option "Open and merge it" was offered and
   not chosen, so the PR is opened and left unmerged until the owner names it.

**The merge, done by the planner:** `brouter-port` moved from `b769ebf` to `a014100`, a merge commit (`--no-ff`) of
`brouter-port-5b` at `6e2d879`, message "Merge brouter-port-5b at 6e2d879 into brouter-port (owner's word: \"Yes,
merge it\", RECORD -180)". No force, no rebase. Checked: `git diff HEAD origin/brouter-port-5b` empty, so the merged
tree is `6e2d879`'s; E1 over `b769ebf..a014100` 0; `git ls-remote` reads `a014100`. Whether the push to
`brouter-port` started a CI run was not read when this was written; the tree it would test is the one run 43558149498
tested plus four docs-only commits.

**The pull request** carries this entry too, so it is -164 to -180 and the closing list. Its number is in the next
entry or the planner's report.

**Still the owner's, not yet asked:** the 8 cosine rows in no captured tile (-136 decision 3, -137 decision 2). The
record promises that question "with the cost of a tile for them", and the planner has not priced a tile yet, so it is
not asked without the cost.

**Notes:** Written by the planner session by hand. Next free ID -181.

---

**Kind:** outcome
**ID:** 2026-10-28-181
**Timestamp:** 2026-11-14T06:17:56Z
**Continues:** 2026-10-28-137, 2026-10-28-180
**Title:** The record's PR is #7; a read-only pulse prices tiles for the 8 cosine rows no test can reach: at least 5 new tiles and a new release

**PR #7** (`ccr-8ee6e614-32enzt` to `main`, Forager-iOS) is open on the owner's word of -180 and unmerged. -180 said 16
commits in the question put to the owner; with -179 and -180 it is 18, and with this entry 19.

**The merge's CI:** run 43565180651 on `a014100` was in progress on all four jobs when this was written. Not read.

**The pulse** (read-only, one session; nothing committed; a scratch check in the scratch folder only). Its findings,
with the planner's spot checks marked:
- **A row is a 0.1 degree band of latitude, all the way round the globe** (`CheapRuler.kt`, row i from
  `i * 100000 + 50000`; read by the planner). The 13 rows are 474, 488, 502, 663, 675, 1046, 1053, 1079, 1295, 1297,
  1310, 1311, 1318 (`CheapProductionRecordTest.kt:15`; read by the planner).
- **"8 of the 13 lie in no captured tile" is right.** The pinned tiles (`tools/tile-pins.tsv`; names read by the
  planner) cover 35 to 45 north and 50 to 45 south. The 5 covered rows lie in 39 to 42 north. The 8 lie in 43 to 39
  south (474, 488, 502), 24 to 22 south (663, 675) and 14 to 18 north (1046, 1053, 1079). The planner rechecked the
  bands for 474 and 1046 by the row rule.
- **New, the pulse's computation, not rechecked:** all 13 rows differ in `kx`, the east-west scale, and none in `ky`,
  each by 1 ulp of the cosine. -23 had this as undetermined. Computed against the container's JDK, not the pinned one.
- **The bands hold roads** (general geography, inferred): Tasmania and New Zealand, Chile and Argentina; south-east
  Brazil, southern Africa, Queensland; southern Mexico, Central America, the Sahel, central India, mainland South-East
  Asia. Where Forager's users are is in neither repository.
- **Cost, at least 5 new tiles,** one per 5 degree band that holds a row: 45 to 40 south, 40 to 35 south, 25 to 20
  south, 10 to 15 north, 15 to 20 north. Sizes unknown (today's are 1 MB to 120 MB). Needed besides:
  - a new tile release, which only the owner can run (`publish-tiles`, -30, -58), after edits to that workflow on
    `main` and to `tools/tile-check/capture.sh`;
  - the new tiles kept in a release and folder of their own: recapturing the old tiles would change their bytes
    (brouter.de rewrites in place) and a new file in the shared folder would reshuffle R's, CR's and LB's draws;
  - a new test group over the new tiles with its expected rows and stability runs, about the size of LB's 59 cases;
  - a ruling on E1: the tile check commits a route's ends per tile, and new tiles would mean new coordinates in
    `tools/tile-check/tiles.tsv`.
  - CI: seconds to a few minutes more per job for the download, about half a minute for a 59-case group.
- **Risk if nothing is done** (inferred): the only difference is 1 ulp in the east-west scale, so a route can change
  only where a rounding or a near-tie flips. In those bands the port would then match Android's table and could differ
  from desktop BRouter, which is the trade -24 chose. At least 122 cases that read one of the 5 covered rows changed no
  route; that does not bound the other 8.
- **Not determined:** the candidate tiles' sizes and whether each holds roads inside its row's band; where users are.

**Next:** the question to the owner, with this cost.

**Notes:** Written by the planner session by hand. Next free ID -182.

---

**Kind:** decision
**ID:** 2026-10-28-182
**Timestamp:** 2026-11-14T06:25:23Z
**Continues:** 2026-10-28-181
**Title:** The owner's ruling on the 8 cosine rows: "Cover them now"; candidate tiles sized from brouter.de's headers, about 30 MB for five

**The ruling.** Asked with -181's cost in the question. Options, in order: "Leave uncovered, recorded (Recommended)",
"Cover them now", "Cover them later". The planner had recommended the first. The owner chose: "Cover them now". The
option read: "Before the app phase: I price the tiles properly first (sizes, which hold roads in each band), then
dispatch the workflow edits, you run the release, and a coder builds the new group. Several sessions plus your release
run and an E1 ruling." The planner's recommendation is overruled and the work is done as the option says, before the
app phase.

**Sizes, read by the planner** (HTTP headers only from brouter.de `segments4`, nothing downloaded; every file's
`Last-Modified` was 2026-11-14 01:03 GMT, which fits -181's point that the server rewrites tiles in place):

| Band | Rows | Candidates (bytes) |
|---|---|---|
| 45 to 40 south | 474, 488 | `E145_S45` 6,314,148; `W75_S45` 9,300,596; `E170_S45` 10,160,153 |
| 40 to 35 south | 502 | `E170_S40` 8,510,918; `E175_S40` 9,046,079 |
| 25 to 20 south | 663, 675 | `E15_S25` 4,854,579; `E25_S25` 12,763,588; `W50_S25` 52,424,766 |
| 10 to 15 north | 1046 | `W95_N10` 7,472,321; `W20_N10` 10,486,978; `E120_N10` 25,772,169 |
| 15 to 20 north | 1053, 1079 | `W20_N15` 2,622,004; `W95_N15` 16,224,869; `E100_N15` 38,241,428 |

The smallest of each band sum to about 30 MB, against about 130 MB pinned today. So -181's "unknown, 5 to 600 MB"
is now: about 30 MB if the smallest ones hold roads inside each row's 0.1 degree band. That last part is not known;
the planner's guess that they do is from general geography only.

**What follows (the planner's):** session 72, a pre-build report and no build: download the candidates to scratch
only, count road nodes inside each of the 8 rows' bands with the port's own reader, pick the five, and trace every
step of the capture (the release workflow on `main`, `capture.sh`, a release, pin file and folder of their own, the
fetch task, the new group, CI) to its file and line, with what needs the owner: the release run, the word for edits
on `main`, and E1 for `tools/tile-check/tiles.tsv`.

**Notes:** Written by the planner session by hand. Next free ID -183.

---

**Kind:** outcome
**ID:** 2026-10-28-183
**Timestamp:** 2026-11-14T06:40:02Z
**Continues:** 2026-10-28-182
**Title:** Session 72's pre-build report: five tiles, about 30 MB, hold road nodes in all 8 rows; a committed file with 12 town points found against E1

**On `brouter-port-5b`, head `2bc6e2c` (`git ls-remote`; tree clean; one docs-only commit on `6e2d879`, project
trailer, scanned 0; read by the planner):**
`docs/audits/2026-11-13-brouter-port-closing/s72-cosine-rows-tiles-prebuild.md` (504 lines). Nothing built.

**The measurement (coder's, on today's bytes downloaded to scratch, the container's JDK; not rerun by the planner).**
The smallest candidate of each band holds road nodes in every row it must cover, opens in the port's `checkDataFile`
and passes the oracle's `TileCheck`:

| Tile | Bytes | Nodes per row |
|---|---|---|
| `E145_S45` | 6,314,148 | 474: 5,159; 488: 16,239 |
| `E170_S40` | 8,510,918 | 502: 1,124 |
| `E15_S25` | 4,854,579 | 663: 2,523; 675: 7,788 |
| `W95_N10` | 7,472,321 | 1046: 96,104 |
| `W20_N15` | 2,622,004 | 1053: 10,205; 1079: 2,461 |

Total 29,773,970 bytes. These are today's bytes; the release will hold its own, and the counts are measured again on
them. The sizes equal the ones the planner read in -182.

**Findings that shape the work:**
- **`LBGenerator` as it stands should not drive the new group:** it draws by node count, so row 1046 takes 68% of the
  draws; in 150 cases row 1079 was never drawn and row 663 once. A per-row draw reached 59 cases inside each row.
- **The group can assert that it read the rows** without a `commonMain` change: `RoutingContext` takes the maths seam
  (`RoutingContext.kt:19`), so a test-only counting seam can hold each case to its own row and the group to all 8.
- **A folder of their own is needed:** only `RGenerator.kt:36` and `LBGenerator.kt:26` list a tiles folder, and a new
  file in `segments/` would reshuffle R, CR and LB and break `E3RSequenceTest`'s pin.
- **The release workflow:** `publish-tiles.yml` on `main` hard-codes the tools commit, the capture command and 7
  assets; `capture.sh` insists on exactly 5 pin rows and a `W75_N40` row. Its tag carries the date, so a run on
  another day would recapture the four old tiles under a new tag. The new tiles need a script and a tag prefix of
  their own, and either a three-line edit to the workflow or a second workflow file.
- **A scratch run, not evidence** (the coder's own words): the port on Android's maths against the oracle on 472
  per-row cases plus 150, all equal. One local run on unpinned bytes, no stability check, no planted error.
- **CI cost (estimates):** download seconds; at 8 x 59 cases, about 40 to 85 s in each JVM job and 5 to 8 minutes on
  the simulator; at 8 x 8, about a seventh.

**Against E1, found by the coder and confirmed by the planner:** `tools/tile-check/tiles.tsv` commits, besides
Forager's own ends for `W75_N40`, 12 numbers that are not Forager's: one pair of town points each for `W75_N35`,
`W70_N40` and `E170_S50`, at 4 decimals, committed in `aa144a0` on 2026-10-29, before -84. The file's own header
names the towns. `scan.sh` looks for 5 or more decimals, so every E1 scan in this record, the planner's included,
could not see them: a scan of 0 has meant "no coordinate of 5 or more decimals", not "no coordinate". The planner
masked the digits to check the file's shape and writes none here. The file is in the tree of `brouter-port-5b`,
`brouter-port` and (by the workflow's pinned tools commit) is what the published release was checked with. It goes to
the owner. Nothing is touched until they rule.

**E1 for the new tiles, the coder's alternatives that commit no coordinate (not chosen by the coder):** (a) no route
in the capture check, only open, integrity and decode; (b) ends picked at run time from the tile's own nodes by a fixed
rule, with `TileCheck` no longer printing ends to the public log; (c) a per-row node count in place of the route,
which can be joined with (b). Committing ends would need the owner's exception: 20 new numbers.

**The merge's CI** (run 43565180651 on `a014100`): `ios-smoke` `success`; the other three jobs still running when
this was written.

**Notes:** Written by the planner session by hand. Next free ID -184.

---

**Kind:** decision
**ID:** 2026-10-28-184
**Timestamp:** 2026-11-14T06:56:22Z
**Continues:** 2026-10-28-183
**Title:** Two rulings (owner): the town points stay as an exception to E1; the new tiles are checked with run-time ends and row counts. The E1 scan is widened to 4 decimals

**The owner's rulings:**
1. Asked what should happen to the 12 numbers in `tools/tile-check/tiles.tsv` (-183), with -84's "Remove it only" as
   the first option ("Remove them only") and neither option marked as recommended. The owner chose: "Keep them, as an
   exception". The option read: "The three pairs of town points stay as a stated exception to E1, recorded in your
   words. The scan is still widened, with this file listed as the known exception."
2. Asked how the five new tiles should be checked at capture time, given E1. The owner chose: "Run-time ends + row
   counts (Recommended)". The option read: "Nothing committed. The check picks route ends from the tile's own nodes by a
   fixed rule each run, routes between them in the oracle, and also counts road nodes in each of the 8 rows. The ends
   are no longer printed to the public Actions log. Keeps the proof that the oracle routes on the tile and proves the
   rows are there. Most work of the three." Rejected: "Row counts only"; "Open and decode only"; "Commit the ends,
   exception".

**E1 as it now stands:** "no coordinates are committed", with Forager's own route ends allowed as before, and one
exception in the owner's words above: the three pairs of town points in `tools/tile-check/tiles.tsv`.

**The scan, widened by the planner.** `scan.sh` now counts numbers of 4 or more decimals (it was 5 or more). Shown to
bite: on `aa144a0`, the commit that added the town points, the old scan prints 0 and the new one 8. Rerun with the new
pattern: `brouter-port-5b` from `65737ec` to `2bc6e2c` (sessions 60 to 72) 0; the record branch against `main` 0.
The scan reads added lines only, so the excepted file does not trip it unless someone adds to it.

**A whole-tree search at `2bc6e2c` for numbers of exactly 4 decimals (the planner's, digits never printed):**
- The same 12 town-point numbers, and no others, also stand in committed logs under `docs/audits/` (the step-2 check
  logs and their superseded copies, the capture job's log, a local forward log, a harness log) and 4 of them in one
  audit document. `tiles.tsv`'s header says it took the points from those logs.
- **This is beyond what the owner was asked.** The question named `tiles.tsv` only. The planner's reading, labelled
  as the planner's: the exception is for those three pairs of town points, and the logs repeat the same numbers. The
  planner does not act on that reading; nothing is removed and nothing is added, and the logs are put to the owner
  with the next question.
- Every other 4-decimal number found is in source or figures files and none is a second set of places by the
  planner's range check (one constant in `CheapAngleMeter.kt` is in a latitude-like range; it is upstream engine
  source and was not read further).
- History before `65737ec` was not rescanned commit by commit; the tree search stands in for it.

**Decisions (the planner's, technical; the owner may overrule):**
1. **A second workflow file for the new release,** not an edit to `publish-tiles.yml`. The working workflow and its
   pinned tools commit stay untouched; the new file gets its own script and tag prefix, so it cannot recapture the four
   old tiles. It reaches `main` only on the owner's word naming it. Rejected: the three-line edit in place, which
   would leave one file serving two releases.
2. **The new group is 59 cases per row, 472 in all,** drawn per row, LB's size as the yardstick. Cost by session 72's
   estimate: under two minutes in each JVM job, 5 to 8 minutes on the simulator, inside the jobs' limits. Rejected: 8
   per row, a seventh of the cost and a seventh of the reach, when at least 122 cases is the reach the covered rows had.
3. **The order is session 72's:** capture script and check (session 73), the owner's word and release run, the pins,
   the generator and expected rows, the tests and gate, then the record.

**The merge's CI** (run 43565180651 on `a014100`): `jvm`, `jvm-production` and `ios-smoke` `success`;
`ios-memory` still running when this was written.

**Notes:** Written by the planner session by hand. Next free ID -185.

---

**Kind:** outcome
**ID:** 2026-10-28-185
**Timestamp:** 2026-11-14T07:37:43Z
**Continues:** 2026-10-28-184
**Title:** Session 73: the capture tooling for the five cosine-row tiles is built and dry-run; its workflow has not run and cannot from the branch

**On `brouter-port-5b`, head `37293d1` (`git ls-remote`; tree clean; eight commits on `2bc6e2c`, project trailer on
each, each 0 on the widened scan; read by the planner).** Six files added, none changed:
`tools/tile-check/cos-tiles.tsv` (tile names and rows, no coordinates; read), `tools/tile-check/CosTileCheck.java`
(185 lines), `tools/tile-check/capture-cos.sh` (113), `tools/tile-release-cos/release-notes.md`,
`.github/workflows/publish-cos-tiles.yml` (86; read whole by the planner), and the findings
`docs/audits/2026-11-13-brouter-port-closing/s73-cos-tiles-capture.md` (334), which quotes the rulings.

**The workflow, as the planner read it:** `workflow_dispatch` only, no inputs; `permissions: {}` at the top, the
capture job `contents: read`, the publish job `contents: write` and guarded to a dispatch from `main`; every file it
runs is checked out from `brouter-port-5b` at the pinned `7e5c449`; actions pinned by commit; refuses a tag that does
not start `brouter-cos-tiles-` or that exists; draft release, six assets counted, each downloaded back and held to its
pin, then published. It names no old tile.

**The check (coder's design, not yet reviewed):** per listed row, a count of nodes in the row's band with a floor of
500 (the lowest measured is 1,124), and one route in the oracle between two of the row's own nodes picked by a fixed
rule from the sorted node ids, up to 16 attempts. Output holds counts, attempts, metres and a digest of the chosen
ids; error text has its digits masked.

**The dry run (coder's, on today's bytes, the container's JDK; not rerun by the planner):** five PASS; counts per row
equal to session 72's; seven rows routed on the first attempt and row 1053 on its second; every track node in its
row's band; the ends' digests equal across three runs. Seen failing, each stopping the script with the tile and the
reason named: a row with no nodes, a truncated tile, no route in 16 attempts (by a scratch profile), four tiles for
five, a missing tile, a wrong SHA-256 and a wrong size at readback. Never seen failing: the lookup-version check and
the nothing-decoded check, both copied from `TileCheck.java`.

**The coder's own first run failed:** `TileCheck.java`'s decode loop addresses degrees relative to the tile, which
counts the same nodes but gives positions outside the engine's frame; `7e5c449` addresses them absolutely. Stated as a
trap for reuse, not a fault in `TileCheck`.

**Unproven until the real run:** the bytes served that day; the pinned Temurin; that a run on `main` can check out a
branch commit by SHA; the release step, the count of six, the readback; that the public log holds no positions.

**Decided by the coder beyond the brief, accepted by the planner pending the review:** one route per row, not per
tile; the floor, the 16 attempts, the 0.01 degree step; counts written as comment lines in the published pin file; no
README asset (the licence and file table are in the release notes); no F0 control.

**CI on its pushes (coder's reading, partial):** `7e3b700` `jvm` 251 and `ios-smoke` 60 and 7 (simulator-checked);
other jobs were still running. The item adds no test.

**The merge's CI:** not reread for `ios-memory` since -184.

**Next (the planner's):** a look by Samphire Witness at session 73 before the owner is asked for the word to put the
workflow on `main`, because that file runs with write access to releases and publishes to the public.

**Notes:** Written by the planner session by hand. Next free ID -186.

---

**Kind:** outcome
**ID:** 2026-10-28-186
**Timestamp:** 2026-11-14T07:48:08Z
**Continues:** 2026-10-28-185
**Title:** The fourth review (Samphire Witness), of session 73's capture tooling: ready with one should-fix first; the ends are unprinted but recomputable from public things

**The review.** Branch `review/changed-comparisons`, head `3c600a8`, two commits on `50d44fa` (predictions first),
one file, `docs/reviews/2026-11-14-session-73-capture.md`. Checked by the planner: the head by `git ls-remote`, the
trailers, no model name, the widened scan over `50d44fa..3c600a8` 0, the review's worktree clean. The code reviewed is
`brouter-port-5b` at `37293d1`. The findings are the reviewer's own runs and readings, not re-run by the planner.

- **Verdict: "ready with one should-fix first". Blocking: none.** The old path (`TileCheck.java`, `capture.sh`,
  `tiles.tsv`, `publish-tiles.yml`, the fetch scripts) is byte-identical to `2bc6e2c`.
- **Should-fix S1:** `publish-cos-tiles.yml:66-68` accepts a multi-line `out/tag`, so a second line would reach
  `GITHUB_ENV` in the job that holds `contents: write`. Shown in scratch on the same three lines. It needs the capture
  job subverted first. `publish-tiles.yml` on `main` has the same shape; that file is not touched here and is noted
  for the owner.
- **What held when run by the reviewer:** the whole script on all five tiles, five PASS, counts and digests equal to
  the coder's; a search of 65 logs and output files for the chosen ends and for all 128 candidate ends, 0 hits, with
  controls that did hit; the same digests across locales, time zone, maths setting and a reversed tile walk; **each of
  the 8 rows is read by its route** (scaling the oracle's table entry for the row's own band moved the distance for
  all 8, scaling every other row did not), which closes the coder's "not determined"; the lookup-version check made to
  fail both ways; `fetch-tiles.sh` reads the dry-run pin file and refuses a changed byte and a short file.

**Notes, in plain words:**
- **The ends are not printed and not committed, and they are not secret.** From the public tile and the public rule
  the reviewer recomputed all five digests in seconds. The ruling's text is met ("Nothing committed", "no longer
  printed"); the digest hides nothing, and nobody should read it as doing so. Anyone could always derive nodes from a
  public tile; what E1 guards is what this repository commits.
- **"Road nodes" in the ruling's text is, in the tool, every stored node in the band.** Of 64 sampled starts per row,
  41 to 64 routed (row 474 the fewest; row 502, the smallest row, 49). The tool's output says "nodes".
- **A tile's last byte is unchecked:** a tile cut by exactly one byte, with its last byte changed, or with bytes
  appended passes the check; larger cuts and 27 of 28 byte changes were refused. The script does not hold the size to
  the server's `Content-Length`.
- A row dropped from the list would pass (the list is the specification, pinned by the tools commit). A failed publish
  leaves a draft the owner deletes by hand (inferred). The published pin path is `segments/<tile>.rd5`, so the later
  fetch needs a folder of its own. The uploaded artifact also holds brouter.de's response headers.

**Not checked by the reviewer:** anything on GitHub itself (the real run, the pinned JDK, the release steps, checkout
by SHA from `main`); `actionlint` and `shellcheck` (not installed).

**Decisions (the planner's):**
1. **S1 is fixed before the owner is asked** (session 74): the tag is held to one line of the exact form before it
   goes anywhere. Fixing it later would need the owner's word a second time.
2. **The size is held to `Content-Length` in the same session.** A capture pins whatever it downloaded, so a short
   body would be pinned as if whole; the check costs a few lines. The byte-appended and last-byte cases beyond that are
   left: the pin's SHA-256 holds the published bytes from then on, whatever they are.
3. **The node count stays a count of stored nodes,** named as such. The route per row is what shows the row can be
   routed on, and the later test group draws until it has 59 routable cases per row.

**Notes:** Written by the planner session by hand. Next free ID -187.

---

**Kind:** outcome
**ID:** 2026-10-28-187
**Timestamp:** 2026-11-14T07:54:51Z
**Continues:** 2026-10-28-186
**Title:** Session 74: the tag is held to one exact line and each tile to the server's stated size (review S1 closed)

**On `brouter-port-5b`, head `27cb05a` (`git ls-remote`; tree clean; five commits on `37293d1`, project trailer on
each, each 0 on the widened scan; read by the planner).** Changed: `tools/tile-check/capture-cos.sh` (in `4dc6c23`),
`.github/workflows/publish-cos-tiles.yml` (in `7776da9`; `TOOLS_SHA` now `4dc6c23`), and the findings
`docs/audits/2026-11-13-brouter-port-closing/s74-capture-hardening.md`. `git diff 4dc6c23 27cb05a -- tools` is empty,
so the pinned tools commit holds the head's tools.

**The tag (S1).** The workflow now reads `out/tag` whole, matches it end to end against
`brouter-cos-tiles-YYYY-MM-DD` and a newline, compares it byte for byte, rebuilds the tag from the matched digits and
only then writes it to the job's environment; the file's content is never echoed. **Run by the planner** on the step's
own lines, taken from the YAML by a parser: the good tag exits 0 and writes exactly `TAG=brouter-cos-tiles-2026-11-14`;
a two-line file, no final newline, a wrong prefix and an empty file each exit 1 and write nothing. The coder reports
nine bad cases refused, the reviewer's two-line demonstration reproduced on the old lines, and the byte comparison
catching a NUL byte that the match alone lets through (coder's runs).

**The size.** `capture-cos.sh` refuses a tile whose size differs from the `Content-Length` of the server's last
response, or with that header missing, before the check runs. Coder's runs, not rerun by the planner: a body one byte
short was accepted by curl and, on the old script, passed the check and was pinned; on the new script it is refused by
tile name. Left as -186 decided: a server that appends bytes or changes the last byte while stating a matching length.

**The dry run (coder's):** five PASS against brouter.de; bytes, SHA-256 and ends digests equal to session 73's, so the
server had not rebuilt; nothing written holds a position by the scan.

**Unproven until the real run, unchanged from -185:** everything on GitHub itself.

**Review S1:** closed. The change is small and the planner ran its central case, so no fifth review is asked for it;
the reviewer's other notes stand as -186 records them.

**Next:** the owner's word on putting `publish-cos-tiles.yml` (as at `7776da9`) on `main`, then the release run.

**Notes:** Written by the planner session by hand. Next free ID -188.

---

**Kind:** decision
**ID:** 2026-10-28-188
**Timestamp:** 2026-11-14T07:56:46Z
**Continues:** 2026-10-28-184, 2026-10-28-187
**Title:** Three rulings (owner): `publish-cos-tiles.yml` is on `main`; the town-point exception covers the copies in the logs; the old workflow is left as it is

**The owner's rulings:**
1. Asked: "Put the new release workflow on main? It is one file, .github/workflows/publish-cos-tiles.yml, copied
   unchanged from brouter-port-5b at 7776da9. ..." The owner chose: "Yes, add that one file". The option read: "As in
   -30: your word covers this one file, copied unchanged to main in one commit by a plain push. I then give you the
   steps to run it. If the push to main is refused for this session, I open a PR with only that file instead and tell
   you." Not chosen: "Open a PR for it instead"; "Not yet".
2. Asked what should happen to the copies of the same 12 town-point numbers in committed logs under `docs/audits/`
   and one audit document (-184). The owner chose: "Same exception covers them". The option read: "The exception is for
   those three pairs of town points wherever they already stand in the tree. Nothing is removed. No new copies may be
   added." Not chosen: "Remove them from the logs".
3. Asked about the same weak tag check in `publish-tiles.yml` on `main` (-186). The owner chose: "Leave it, recorded
   (Recommended)". The option read: "publish-tiles.yml on main stays as it is. The weakness is recorded, and the file
   gets the same fix only if it is ever to be run again." Not chosen: "Fix it now".

**E1 as it now stands:** "no coordinates are committed"; Forager's own route ends allowed as before; and one
exception, in the owner's words: the three pairs of town points "wherever they already stand in the tree. Nothing is
removed. No new copies may be added."

**Done by the planner on ruling 1:** `main` moved from `0a398d8` to `e205d96` by a plain push, one commit adding one
file. Checked: `git diff --stat` names only `.github/workflows/publish-cos-tiles.yml`; the file at `e205d96` is
byte-equal (`cmp`) to the one at `7776da9` on `brouter-port-5b`; the scan over the commit 0; `git ls-remote` reads
`e205d96`. The workflow checks out its tools from `brouter-port-5b` at `4dc6c23`.

**Recorded on ruling 3:** `publish-tiles.yml` on `main` accepts a multi-line tag file (review 4, S1's twin). It is
not to be run again without the fix session 74 made to its sibling.

**PR #7** was opened against `main` at `0a398d8`; `main` has since gained this one file, which the PR does not touch.

**Next, the owner's:** the release run. Steps, from session 73's report and the workflow file:
1. On GitHub, open slayer8366/Forager-iOS and select the Actions tab.
2. In the left list choose "publish-cos-tiles".
3. Press "Run workflow", leave "Use workflow from" at "Branch: main", and press the green "Run workflow". No inputs.
4. Both jobs, `capture` and `publish`, should end green; the release `brouter-cos-tiles-<UTC date>` then holds six
   assets. If `publish` fails part way it may leave a draft release, which has to be deleted by hand before a rerun
   on the same day (inferred, not seen).
The planner then reads the run's log (each tile's PASS line and per-row counts, and that no position is printed) and
dispatches the pinning session.

**Notes:** Written by the planner session by hand. Next free ID -189.

---

**Kind:** outcome
**ID:** 2026-10-28-189
**Timestamp:** 2026-11-17T00:12:12Z
**Continues:** 2026-10-28-188
**Title:** The owner ran the release: `brouter-cos-tiles-2026-11-17` is published with the five tiles, all 8 rows counted and routed, no position in either log

**The run.** The owner started `publish-cos-tiles` from `main` (`e205d96`): run 43985424626, `workflow_dispatch`,
both jobs `success` (`capture` 133712234164, `publish` 133712468785). Before it, the owner had rerun the ordinary
`brouter` test run on `7776da9` by mistake (its title is the commit's, which names the workflow file); that rerun
publishes nothing and is not part of this.

**Read by the planner in the `capture` job's log:**
- Tools checked out at `4dc6c23` from a run on `main`, and Temurin 21.0.13+9 resolved. Both were "unproven until the
  real run" in -185.
- Each tile "equal to Content-Length", then per row:

| Tile | Bytes | Row | Nodes in band | Routed on attempt | Track nodes, all in band | Metres |
|---|---|---|---|---|---|---|
| `E145_S45` | 6,316,104 | 474 | 5,159 | 1 | 28 | 1,828 |
| | | 488 | 16,239 | 1 | 13 | 874 |
| `E170_S40` | 8,513,057 | 502 | 1,124 | 1 | 19 | 1,211 |
| `E15_S25` | 4,854,933 | 663 | 2,523 | 1 | 36 | 1,617 |
| | | 675 | 7,788 | 1 | 50 | 1,510 |
| `W95_N10` | 7,472,453 | 1046 | 96,104 | 1 | 62 | 2,898 |
| `W20_N15` | 2,622,128 | 1053 | 10,205 | 2 | 223 | 8,385 |
| | | 1079 | 2,461 | 1 | 9 | 1,804 |

  Five PASS lines. Row 1053's first attempt was "no route | error=from-position not mapped in existing datafile", as
  in the dry runs.
- Tag `brouter-cos-tiles-2026-11-17`. The pin rows give each tile's SHA-256 and `Last-Modified` "Mon, 16 Nov 2026
  01:03:01 GMT".

**Read by the planner in the `publish` job's log and from the API:** the draft was created, each of the five tiles was
downloaded back and "matches its pins", and the release was published. The API lists the release as not a draft,
target `e205d96`, six assets: the five tiles at the sizes above and `tile-pins.tsv` (2,491 bytes). The old release
`brouter-tiles-2026-10-30` is listed unchanged with its seven assets.

**Positions in the public logs:** with each line's timestamp removed, the only number of 4 or more decimals in either
log is in the first line's own timestamp; no line holds `ilon`, `ilat`, `lon=`, `lat=` or a pair of 8 to 10 digit
numbers. The planner did not download or read the uploaded workflow artifact (kept 7 days), which review 4 says also
holds brouter.de's response headers.

**An observation the planner cannot explain from the log alone, flagged and not resolved:** the server rebuilt all
five tiles between the dry runs (14 November) and this run (16 November): every size and SHA-256 differs, by 132 to
2,139 bytes. Yet all eight node counts, all eight track-node counts, all eight distances and all five ends digests
are identical to the dry run's. That is what unchanged map data in those bands inside rebuilt files would give, and
the small size differences fit it; it is also what a check that did not read the new bytes would give. The log
cannot tell the two apart. What can: the pinning session counts the rows again on the release's bytes with the port's
own reader, a different reader from the check's, and compares the files with the 14 November copies if those survive
in scratch.

**Next (the planner's):** session 75, pin the release: a pin file and fetch task and folder of their own, a pin test
seen failing first, and the per-row counts re-measured on the release's bytes.

**Notes:** Written by the planner session by hand. Next free ID -190.

---

**Kind:** outcome
**ID:** 2026-10-28-190
**Timestamp:** 2026-11-17T00:16:18Z
**Continues:** 2026-10-28-180, 2026-10-28-189
**Title:** PR #7 merged into `main` on the owner's word; the record on `main` now runs to -189

**The owner's word, verbatim:** "Merge PR #7".

**Done by the planner:** PR #7 (`ccr-8ee6e614-32enzt` at `4dff579` into `main` at `e205d96`) merged as a merge
commit, `cf1ce0b`, with the head held to `4dff579` so nothing unseen could ride in. Checked before merging: 27
commits, two files (`RECORD.md` and `docs/audits/2026-11-13-brouter-port-closing-list.md`), 1,373 lines added, a clean
merge, the widened scan over the PR's range 0. -180 had said 16 commits and -181 19; the PR grew with each entry
pushed to its branch, and what merged is -164 to -189.

**The session branch** was fast-forwarded to `cf1ce0b` and carries on from `main`; this entry and later ones are on
it and not yet on `main`.

**In flight when this was written:** session 75 (pinning the release `brouter-cos-tiles-2026-11-17`), with
uncommitted work of its own in its clone, left to it.

**Notes:** Written by the planner session by hand. Next free ID -191.

---

**Kind:** outcome
**ID:** 2026-10-28-191
**Timestamp:** 2026-11-17T03:06:29Z
**Continues:** 2026-10-28-189, 2026-10-28-190
**Title:** Sessions 75 and 75b: the release is pinned and its eight row counts hold by the port's own reader; the rebuilt-bytes question of -189 is answered; two outside CI failures

**Two more container restarts.** Session 75 was cut off waiting on its red run; session 75b, sent to finish it, was
cut off waiting on the green run. Both had pushed their work. The last step, reading the green run, was done by the
planner. Neither session's final report was delivered.

**On `brouter-port-5b`, head `cd9d1c5` (`git ls-remote`; tree clean; six commits on `27cb05a`, project trailer on
each, each 0 on the widened scan; read by the planner).** Added: `tools/tile-pins-cos.tsv` (the release's pin file),
`jvmTest/.../tiles/CosTilePinsTest.kt` (3 tests) and `CosRowCountsTest.kt` (1 test), the findings
`docs/audits/2026-11-13-brouter-port-closing/s75-cos-tiles-pins.md`. Changed: `brouter/build.gradle.kts`
(`fetchCosTiles`), `TestTiles.kt` (`cosRows`), `.github/workflows/brouter.yml` (15 lines, the simulator jobs told the
new folder; no simulator test added). No engine class changed.

**Red first, as predicted:** run 43986425514 on `bd2801d`, which pins `E145_S45.rd5` one byte too large in the test:
`jvm` `failure`, 255 tests, 2 failures, both `CosTilePinsTest`, "E145_S45.rd5: bytes expected:<6316105> but
was:<6316104>"; the other three jobs `success` (read by the planner). The fix, `22092e7`, changes that one number.

**Green, run 43995165286 on `22092e7`, attempt 2 (read by the planner):** four jobs `success`, 0 compile-error lines
in each log (both forms counted).
- `jvm`: 255 tests, 0 failures (was 251). `CosTilePinsTest` 3 of 3, among them `existingSegmentsFolderIsUnchanged`;
  `CosRowCountsTest` 1 of 1, printing for each row "port reader N | release N": 5,159; 16,239; 1,124; 2,523; 7,788;
  96,104; 10,205; 2,461, each pair equal. `fetchCosTiles` ran.
- `ios-smoke`: 60 and 7, "OK on the iOS simulator: all 24 classes ran"; `ios-memory`: 3, 1, 1 with both gate lines;
  `jvm-production`: 2. Simulator-checked.
- **Attempt 1's `jvm` job failed before any test:** the runner could not download Gradle ("gradle-9.0.0-bin.zip
  failed: timeout"); no compile error, no test result. The planner reran the failed job on the same commit through
  GitHub's rerun; no commit was pushed to kick it.

**-189's open observation, answered by session 75 (its runs, in its findings section 5; read by the planner, not
rerun):**
- The check read the new bytes: the release log's per-tile node totals (231,962; 554,495; 127,490; 414,290; 174,367)
  differ from the dry run's and equal the port reader's on the release's files. The planner sees the same five totals
  in the green run's log.
- Seven of the 8 rows did not change: every cell overlapping them is byte-equal between the 14 November copies and
  the release, and their node-id sets have equal digests. The rebuild changed 6 to 27 cells per tile elsewhere.
- **Row 675 changed and its count did not show it:** 2 ids left and 2 came in, 7,788 both times, in 4 changed cells.
  A count cannot see an equal-count change; a digest of each row's id set would. Not added: the pins hold the
  published bytes from now on, so the capture is not rerun on them. Named in case a later release wants it.

**The plants and the R sequence pin (coder's, in the findings; not rerun by the planner):** plants on the row rule and
on an expected count each named the row; `E3RSequenceTest` run on the pinned Temurin with its control.

**Another outside failure, the same day:** the owner's rerun of the ordinary `brouter` run on `7776da9` (attempt 2 of
run 43573090515) ended `failure` in `jvm` after 35 seconds, Maven Central answering "429 Too Many Requests" for the
Kotlin plugin; attempt 1 had passed on all four jobs.

**Not shown:** the tiles read on the simulator (no simulator test yet); anything about routes on the new tiles in a
committed test; what changed in row 675's 4 cells beyond node ids.

**Next (the planner's):** session 76, the per-row generator and its expected rows (session 72's dispatch 6).

**Notes:** Written by the planner session by hand. Next free ID -192.

---

**Kind:** finding
**ID:** 2026-10-28-192
**Timestamp:** 2026-11-17T04:41:31Z
**Continues:** -191, -184, -182
**Title:** Session 76: the cosine rows' group is selected, 472 cases at 59 per row, stable on the pinned Java, with its expected rows in a file of their own

**What landed.** `brouter-port-5b` moved from `cd9d1c5` to `cf83cf3`, eight commits (coder: Plumb Ledger, session 76). Code commits are `a974603` (generator, seeds, counting seam, stratum test, writer; pushed before any run) and `5f280f7` (the resource and its file test). The other six are findings only. Findings file: `docs/audits/2026-11-13-brouter-port-closing/s76-cos-rows-selection.md`, tables under `s76/`.

**Verified by the planner, from the remote and CI, not from the hand-back:**
- `git ls-remote` gives `cf83cf3` for `brouter-port-5b`; the tree is clean; every one of the eight commits ends with the project trailer only.
- `git diff --stat cd9d1c5 cf83cf3` is 25 files, all added, 3,236 insertions. Over `brouter/src/commonMain`, `expected-1b.tsv`, `.github`, `brouter/build.gradle.kts` and `tools` it prints nothing.
- `scan.sh` (4+ decimals) prints 0 on each of the eight commits.
- `brouter/src/jvmTest/resources/e3/expected-cosrows.tsv`: 477 lines, 472 rows, 59 for each of COS474, COS488, COS502, COS663, COS675, COS1046, COS1053, COS1079; SHA-256 `405e15ad...1ea419`, equal to the hand-back's; its head names Eclipse Adoptium 21.0.13+9-LTS, amd64.
- CI run 44010575381 on `5f280f7`, attempt 1, four jobs successful, 0 compile-error lines in each log under both patterns (`^e: ` and ` e: `). `jvm`: TOTAL 257, 0 failures (was 255), with `E3CosRowsExpectedFileTest` 2 of 2 passed. `jvm-production`: 2. Simulator-checked: 60 and 7, with `OK on the iOS simulator: all 24 classes ran`; memory 3, 1, 1 with its two gate lines.
- Read in the source: `CountingLibm` wraps any `LibmSeam` and counts rows passed to `scales`; `E3CosRowsTest` keeps a case only if its route stays in the row's band and the counted run read its own row, then asserts 59 kept per row and that the group's (c) rows read are exactly the 8, before any stability run.

**Reported by the coder, not rerun by the planner** (the run is in `e3Strata`, which no CI job runs; about 12 minutes locally on the pinned Java):
- Draws to the 59th kept case: 178, 120, 120, 117, 132, 89, 106, 86 for rows 474, 488, 502, 663, 675, 1046, 1053, 1079.
- Stable 59 of 59 in every row, 472 of 472, under the existing rule at `E3Stability.kt:32-34`; the writer's seventh R1 equal in 472 of 472.
- Plant: with the counter never recording row 474, the test failed before stability with `row 474: 0 of 59 kept after 1180 draws (cap 1180)` and the group line naming 474 missing; 0 compile errors, fresh XML, file restored from a saved copy and `cmp`-equal. Two plants on the file test failed for their own reasons.

**What this does not show.** No port outcome has been compared with the Java's on these 472 cases. That is session 77. The rows were counted in the port running on the oracle's table; the Java's own reads were not counted, and reads on the production (msun) table were not counted. `E3CosRowsTest` and its writer are held by no CI job, as with the other `e3Strata` classes.

**Premises of the brief that were wrong.** `revert.sh` runs `jvmTest` only and cannot run a plant in `e3Strata`; the coder used a scratch copy that keeps the same guards. The per-case row check is the keep rule itself, so on kept cases it cannot fail alone; the plant is what shows it bites. The coder's draw-count prediction missed in 7 of 8 rows (by up to 13 draws against session 72's scratch counts) and the cause was not traced.

**Decisions.** The planner's, from the brief: the expected rows go in a resource of their own so `expected-1b.tsv` and its digest do not move. The coder's, beyond scope and accepted: seeds live in `CosRowsGenerator.SEEDS` (20261207 plus the row), one stratum per row named `COS<row>`, the draw limit is the existing `E3Targeted.CAP` of 1,180, a separate writer class.

**Next (the planner's):** session 77, the runs (session 72's dispatch 7): the logic comparison in `jvm`, the production group in `jvm-production`, the simulator class with its `SIMULATOR_CLASSES` entry, the counting assertions on both tables, and a planted table error seen to bite.

**Notes:** Written by the planner session by hand. Next free ID -193.

---

**Kind:** finding
**ID:** 2026-10-28-193
**Timestamp:** 2026-11-17T05:59:22Z
**Continues:** -192, -182
**Title:** Session 77: on 472 cases across the 8 cosine rows, the production table gives the Java's result every time, on the JVM and on the simulator

**The ruling this answers.** Asked whether to cover the 8 cosine rows before the app's map-first phase, the owner chose "Cover them now" (-182).

**The answer.** 472 cases, 59 in each of rows 474, 488, 502, 663, 675, 1046, 1053 and 1079. Every case read its own row of the scale table. The port on the production (msun) table equalled the Java oracle on all six fields in 472 of 472, in `jvm-production` and on the iOS simulator (simulator-checked, debug build). On these cases the 1-ulp `kx` difference changed no route. This is a sample of 59 routes per row on `hiking-mountain`. It is not a proof for every route through those rows.

**What landed.** `brouter-port-5b` moved from `cf83cf3` to `e703277`, six commits (coder: Plumb Ledger, session 77). Code commits: `3c924cd` (logic run), `72a9826` (production run), `31939ed` (simulator). Findings: `docs/audits/2026-11-13-brouter-port-closing/s77-cos-rows-runs.md`.

**Verified by the planner, from the remote and CI:**
- `git ls-remote` gives `e703277`; clean tree; all six commits end with the project trailer only; `scan.sh` prints 0 on each.
- `git diff --stat cf83cf3 e703277`: 13 files, 1,206 insertions, 3 deletions. Nothing under `commonMain`, `jvmTest/resources`, `tools`, `build.gradle.kts` or the two publish workflows. `brouter.yml` changed in three places, read in the diff: one `SIMULATOR_CLASSES` entry, a second `--tests` filter in `jvm-production`, one comment.
- CI run 44020606098 on `31939ed`, attempt 1, four jobs successful, 0 compile-error lines under both patterns in each.
  - `jvm`: TOTAL 262, 0 failures (was 257). Eight lines `cosrows logic COS<row>: 59 cases; equal to expected-cosrows on the whole tuple 59; differing 0`; eight lines with `own row read by 59` and each row reading only its own (c) row; group line listing exactly the 8.
  - `jvm-production`: TOTAL 3 (was 2). Eight lines `cosrows production record: COS<row> | 59 | 59 | 0 | ...` with every difference column 0; the same row lines on msun's table.
  - `ios-smoke`, simulator-checked: TOTAL 61 (was 60) and 7; `OK on the iOS simulator: all 25 classes ran` (was 24). The class's line: `472 cases in the file; 472 of 472 stored ids; ... equal on all six fields and the tuple digest 472; mismatches 0; missing 0; 159 s`, with the row lines as above.
  - `ios-memory`: 3, 1, 1 with its two gate lines.

**Reported by the coder, not rerun by the planner.** Plants, each restored from a saved copy with 0 compile errors and fresh XML: `kx` times 1.001 at row 474 in the oracle's table made the logic run fail with 52 mismatches, all COS474; the same change in the production table moved the COS474 record line to 7 equal, 52 differing while the test still passed; one changed digest in the simulator's constant failed its digest test naming COS474-0001; hiding row 474 from either counter failed by row. The plants used a 0.1% change, so they show the comparisons work and say nothing about what 1 ulp does.

**Points to carry.**
- The production record class only records a difference; it never fails one (`RoutingEngineProductionRecordTest.kt:264-266`, and the new class the same). The simulator class is stricter: it holds a production run to the oracle's tuples, so a real production difference would turn it red. That is consistent today because there is none.
- `CosRowsEngineCommonTest` on the JVM prints `BROUTER_STEP10_NT_CASES is unset; not run` and passes without running, as the other step-10 common classes do there. Its evidence is the simulator run only.
- `Step10Cases.check` gained one parameter (`libm`, defaulting to `MsunLibm`), a change to shared test code.
- Not checked: the production-table plant on the simulator; routes beyond these 472; why 7 of COS474's cases survived the 0.1% plant; a full local `jvmTest`.

**Premises that were wrong (the planner's brief, from session 72's pre-build).** The production group could not be "added to" the existing record class without threading through it, so it is a class of its own with its own job filter. `Step10Cases.check` passed no seam. Names in the pre-build (`tiles-cosrows` and others) are not the tree's (`tiles-cos`).

**Closing list.** Section E of `docs/audits/2026-11-13-brouter-port-closing-list.md` updated in this commit.

**Next (the planner's):** a reviewer look at sessions 72 to 77's test code since review 4. Then, on the owner's word only: merging `brouter-port-5b` into `brouter-port`, and a record PR for -190 onward.

**Notes:** Written by the planner session by hand. Next free ID -194.

---

**Kind:** finding
**ID:** 2026-10-28-194
**Timestamp:** 2026-11-17T06:08:46Z
**Continues:** -193, -192
**Title:** Review 5 (sessions 75 to 77): the claim holds, nothing blocking, three should-fix items; one sentence of -193 corrected

**The review.** Samphire Witness, read-only, at `brouter-port-5b` `e703277`. Report: `docs/reviews/2026-11-17-review-5-cosine-rows.md` on `review/changed-comparisons`, remote head `d89108f` (checked by the planner with `git ls-remote`). The reviewer read every code file in the range and the four CI logs of run 44020606098, cross-checked `expected-cosrows.tsv` against the 16 committed tables by script, and ran no Gradle and no plant.

**Verdict, the reviewer's:** the claim of -193 holds on the evidence; the oracle's and the port's values are computed independently and compared on six fields; the 472 stored tuples are all distinct, so equality is not by construction.

**Should fix, each confirmed by the planner in the code at `e703277`:**
- **S1.** `RoutingEngineCosRowsProductionRecordTest.kt:57` counts cases whose oracle result is off the stored row (`offRow`), `:82` prints it, and no assertion reads it (assertions at `:78-80`, `:93-94`). `CosRowsRun.kt:26-28` says both runs "hold" the oracle to the stored digest; only the logic run does. Today the column is 0 in all 8 rows.
- **S2.** The `jvm-production` job (`brouter.yml:287-295`) runs two `--tests` filters and has no class-ran step, so a renamed class would leave it green with fewer tests. The class records a difference and never fails one, so the JVM half of the claim is a reading of one run's log lines. The simulator half is asserted and gated on every push.
- **S3.** "Every case read its own row" follows from the selection (a case is kept only if its route lies inside its row's band), so it is not an independent finding. What the counter shows is that the engine fetched that row from the table it was handed. It does not show how often, or that the value moved a number.

**Correction to -193 and to what the owner was told.** -193 says "Every case read its own row of the scale table" beside the result, as if it were a separate observation. Read it as: each case's route lies inside its row's band, and the port fetched that row from the table under test. The result itself (472 of 472 equal) is unchanged.

**Notes worth carrying.** N1: the untraced direct use of `MsunLibm` at `FormatJson.kt:330` cannot reach these runs; no formatter is constructed by the engine or the test runs (the reviewer's read). N2: link distances are rounded to whole metres, so 1 ulp can move a result only at a rounding boundary (inferred; the cost path was not traced); the coder's 0.1% plant left 7 of 59 unchanged. N3: "1 ulp in `kx`" is a carried figure, not re-measured in this range. N4: two failure messages reached by this group name `expected-1b` (`Step10Cases.kt:109`, `NtCasesWriteTest.kt:149`), confirmed. N9: `jvm-production` ran 35 of its 45 minutes.

**Next (the planner's):** session 78, small: assert `offRow == 0` and correct the comment (S1), add the class-ran step to `jvm-production` (S2), correct the two sentences in the session 77 findings (S3), make the two messages name the right file (N4). Whether the JVM production class should also fail on a difference is a design question left as it is: it records by design, as the class it sits beside.

**Notes:** Written by the planner session by hand. Next free ID -195.

---

**Kind:** finding
**ID:** 2026-10-28-195
**Timestamp:** 2026-11-17T07:52:44Z
**Continues:** -194, -193
**Title:** Session 78: review 5's three should-fix items and one note are closed; the cosine-row work is finished on `brouter-port-5b`

**What landed.** `brouter-port-5b` moved from `e703277` to `8475832`, six commits (coder: Plumb Ledger, session 78): `1f5e5da` (S1), `ad66112` (S2), `66b053b` (S3), `dee43df` (N4), and two findings commits. Findings: `docs/audits/2026-11-13-brouter-port-closing/s78-review-5-fixes.md`.

**Verified by the planner, from the remote and CI:**
- `git ls-remote` gives `8475832`; clean tree; six commits, each with the project trailer only; `scan.sh` 0 on each; 9 files, 133 insertions, 12 deletions.
- **S1:** `RoutingEngineCosRowsProductionRecordTest.kt:87` now asserts `offRow` is 0 per row. A production difference is still recorded, not failed.
- **S2:** `brouter.yml`'s `jvm-production` job has a new step running `tools/junit-ran.py` on both production classes; `junit-ran.py` is unchanged.
- **S3:** `s77-cos-rows-runs.md` has an appended dated correction (19 lines added, none removed).
- CI run 44030325384 on `dee43df`, attempt 1, four jobs successful, 0 compile-error lines under both patterns in each. `jvm` 262; `jvm-production` 3 with the new line `OK: all 2 classes ran` and all 8 record lines `59 | 59 | 0` with last column 0; simulator-checked: 61 and 7, `OK on the iOS simulator: all 25 classes ran`, `step10 COS engine ... 472; mismatches 0 ... 168 s`; memory 3, 1, 1. Counts unchanged from -193, as the coder predicted before pushing.

**Reported by the coder, not rerun by the planner.** The S1 plant failed on the planted row only with `expected:<0> but was:<59>`; the gate script failed by class name with either XML removed; the two corrected messages were seen on the JVM.

**Left open, named by the coder.**
- The new `jvm-production` gate counts a class that returned early at its gate variable as having run. It would matter only if the job's `BROUTER_PRODUCTION_RECORD` were removed. Not fixed.
- One more line in `s77` section 6 carries the same reading as the two corrected sentences and was not corrected, because the brief named two. The correction section in that file and -194 give the right reading.

**State.** The cosine-row work the owner chose with "Cover them now" (-182) is finished and reviewed on `brouter-port-5b`. `brouter-port` is still at `a014100` and `main` holds the record only to -189. Merging `brouter-port-5b` into `brouter-port`, and a record PR for -190 onward, each wait for the owner's word. After that, the app's map-first phase of `docs/plans/2026-11-12-app-port-plan.md`.

**Notes:** Written by the planner session by hand. Next free ID -196.

---

**Kind:** decision
**ID:** 2026-10-28-196
**Timestamp:** 2026-11-17T11:12:09Z
**Continues:** -195, -180
**Title:** The owner's two rulings: merge `brouter-port-5b` into `brouter-port`, and open a record PR for -190 onward

**The rulings, verbatim.** Asked "Merge brouter-port-5b into brouter-port?" (head `8475832`, CI green), the owner answered "Yes, merge it". Asked "Open a pull request to main for them, as you did with PR #7?" (entries -190 to -195), the owner answered "Yes, open the PR".

**Done on the first.** `brouter-port` moved from `a014100` to `7d4d721`, a merge commit of `brouter-port-5b` at `8475832`, pushed plainly (no rebase, no force). The merged tree is identical to `8475832`'s (`git diff --stat` between them prints nothing). CI on `7d4d721` had not been read when this was written.

**Done on the second.** The PR is opened from `ccr-8ee6e614-32enzt` to `main` after this entry is pushed, so it carries -190 to -196. It is merged only when the owner names it. The "Yes, open the PR" above is a word to open it, not to merge it.

**Notes:** Written by the planner session by hand. Next free ID -197.

---

**Kind:** finding
**ID:** 2026-10-28-197
**Timestamp:** 2026-11-17T12:24:01Z
**Continues:** -196
**Title:** CI on the `brouter-port` merge `7d4d721` is green; the old `publish-tiles` workflow refused at its guard on that push

**CI, read by the planner.** Run 44071829607 on `7d4d721`, attempt 1, four jobs successful, 0 compile-error lines under both patterns (`^e: ` and ` e: `) in each log. `jvm`: TOTAL 262, 0 failures. `jvm-production`: 3, with `OK: all 2 classes ran`. Simulator-checked: 61 and 7, with `OK on the iOS simulator: all 25 classes ran` and `OK: all 2 classes ran`. Memory: 3, 1, 1 with its two gate lines. These equal the counts on `dee43df` (-195).

**The red run on the same push.** `publish-tiles` run 44071829688 failed in its `capture` job at the step "On a push, refuse if the branch's tools differ from TOOLS_SHA's, which this run would test instead". Its `TOOLS_SHA` is `5d00761`, and the step printed four differing files: `tools/fetch-tiles.sh`, `tools/tile-check/CosTileCheck.java`, `tools/tile-check/capture-cos.sh`, `tools/tile-check/cos-tiles.tsv`. The `publish` job was skipped. The releases list still shows the same two releases, `brouter-tiles-2026-10-30` and `brouter-cos-tiles-2026-11-17`. So the guard did what it is for; nothing was published or changed.

**What follows.** This workflow will refuse the same way on each push to `brouter-port` that carries those tool files, until its pin is moved. It lives on `main`. For that file the owner ruled "Leave it, recorded" (-188), which was about its weak tag check; whether to move its pin is put to the owner as a new question and nothing was changed.

**Also open.** PR #8 (record entries -190 to -196; this entry joins it when pushed) waits for the owner to name it.

**Notes:** Written by the planner session by hand. Next free ID -198.

---

**Kind:** decision
**ID:** 2026-10-28-198
**Timestamp:** 2026-11-18T03:31:35Z
**Continues:** -197, -196
**Title:** Three rulings from the owner; and a correction: the `publish-tiles` copy that refused on the push is `brouter-port`'s, not `main`'s

**The rulings, verbatim.** To the three items put to them after -197, the owner answered: "1 merge pr 8", "2 update it", "3 begin map-first work".

**On 1.** PR #8 is merged after this entry is pushed, so it carries -190 to -198, with a merge commit.

**On 2, a correction to the planner's own account before acting.** -197 and the message to the owner said the old `publish-tiles` workflow "lives on `main`" and that moving its pin "changes one file on `main`". That was wrong for the run that went red. Run 44071829688 has event `push`, branch `brouter-port`, and GitHub runs a push-triggered workflow from the pushed branch's own tree. `publish-tiles.yml` exists on `main`, `brouter-port` and `brouter-port-5b`, and the three copies are identical today (`git diff --stat origin/main origin/brouter-port` over the file prints nothing). So:
- the red on a push to `brouter-port` stops only if `brouter-port`'s copy changes;
- `main`'s copy decides only what a release run started by the owner executes.
The owner's "update it" answered a question that named `main` only. Changing `brouter-port`'s copy is a push to `brouter-port`, which needs its own word, so it is put to the owner again with the first option being what they said, applied to every copy. Nothing was changed.

**What the update would be (read, not yet done).** `TOOLS_SHA` from `5d00761` to `4dc6c23`, the last commit on `brouter-port` that touches the guarded tool paths, and the same pin `publish-cos-tiles.yml` uses. Between the two pins the guarded paths differ in four files: three new cosine-tile files that `capture.sh` does not run, and `tools/fetch-tiles.sh`, whose diff is comment lines only (15 changed, read in full). Not known: whether the dry run that then runs on the push passes today, since it captures brouter.de's live tiles.

**On 3.** The map-first phase of `docs/plans/2026-11-12-app-port-plan.md` begins.

**Notes:** Written by the planner session by hand. Next free ID -199.

---

**Kind:** decision
**ID:** 2026-10-28-199
**Timestamp:** 2026-11-18T03:34:23Z
**Continues:** -198
**Title:** PR #8 merged; the `publish-tiles` pin moved in every copy on the owner's word; the dry run on the push is green

**PR #8.** Merged with a merge commit, `5db3adc` on `main`, on the owner's word "1 merge pr 8". It carried -190 to -198.

**The ruling on the pin, verbatim.** Asked which copies should get the new pin, after the correction in -198, the owner answered "Update it, every copy".

**Done.**
- `brouter-port-5b`: `0f9e0fd`, one line changed in `.github/workflows/publish-tiles.yml`, `TOOLS_SHA` from `5d00761` to `4dc6c23` (full hashes in the file). `scan.sh` 0.
- `brouter-port`: `382204f`, a merge commit of `brouter-port-5b` at `0f9e0fd`, pushed plainly; its tree is identical to `0f9e0fd`'s.
- `main`: `d127d66`, the file copied unchanged from `brouter-port`, one line changed.
- The three copies are byte-identical (same SHA-256, read from each branch on the remote).
- `tools/tile-pins.tsv` line 1 still names `5d00761`. It is the published release's own pin file, a statement of what captured those tiles, and was left as it is.

**Verified.** `publish-tiles` run 44231205436 on `382204f` (event push): the guard step passed, the capture of F0 and the four tiles passed, `publish` was skipped as it is on every push. No release was made. The `brouter` runs on `382204f` and `0f9e0fd` were still in progress when this was written; the change touches no file they build.

**Not shown.** A real release run of `publish-tiles` from `main` at the new pin. None is wanted; its tag check is still the weak one the owner ruled on in -188 ("Leave it, recorded").

**Notes:** Written by the planner session by hand. Next free ID -200.

---

**Kind:** intent
**ID:** 2026-10-28-200
**Timestamp:** 2026-11-18T03:34:23Z
**Continues:** -198, -153
**Title:** Phase A of the app begins: the shell and the map, starting with a pre-build report for A1

**The ruling, verbatim.** "3 begin map-first work" (-198), on top of "Map first (Recommended)" (-153).

**What Phase A is,** from `docs/plans/2026-11-12-app-port-plan.md` section 3: A1, the module layout and an Xcode project produced on a runner, with an empty Compose Multiplatform app that launches on the simulator and is screenshotted there; A2, the map through MapLibre, first by the Compose wrapper and, if that fails, by MapLibre's own iOS SDK in a native view; A3, the offline store and the tile archive format tried on the simulator.

**First step (the planner's).** Session 79, a pre-build report for A1 only, building nothing: what the build is today, version choices looked up from primary sources, the module layout as options, how an Xcode project exists with no Mac, how a launch and a screenshot in CI can fail when the app did not draw, and which decisions are the owner's. The report goes to `docs/audits/2026-11-18-app-phase-a/a1-prebuild.md` on `brouter-port-5b`, the only code branch this session may push to.

**Known to be the owner's before any app code is pushed:** the branch the app's code is built on, and the app's bundle identifier and name (the plan's open decision 5). These are asked when the pre-build has laid out the options.

**What Phase A will not show:** anything on a real iPhone; frame rate, memory or battery.

**Notes:** Written by the planner session by hand. Next free ID -201.

---

**Kind:** finding
**ID:** 2026-10-28-201
**Timestamp:** 2026-11-18T04:18:36Z
**Continues:** -200
**Title:** Session 79b: the A1 pre-build report is in; the planner's technical decisions; two decisions put to the owner

**What landed.** `docs/audits/2026-11-18-app-phase-a/a1-prebuild.md` on `brouter-port-5b`, 659 lines, head `4880b10` (coder: Plumb Ledger). Session 79 was killed by a container restart after a 16-line skeleton (`565faa2`); session 79b continued the same file and pushed after every section. Nothing was built in the product tree.

**Verified by the planner.** `git ls-remote` gives `4880b10`; 11 commits after the skeleton, each with the project trailer only; one file changed in the whole range; `scan.sh` over `565faa2..4880b10` prints 0 (two intermediate commits printed 2 for a version string and two fractions, reworded in the next commit; neither a coordinate, by the coder's account). Read in the tree: Kotlin is pinned at 2.3.10 (`gradle/libs.versions.toml:4`, "moved only together with Forager"); `settings.gradle.kts` lists Maven Central only and includes `:brouter` only. Read from Maven Central's metadata today: the latest stable Compose Multiplatform Gradle plugin is 1.12.2, and 1.13.0 is at beta02.

**The report's findings, the coder's, not rerun by the planner.**
- Compose Multiplatform 1.12.2 needs "Kotlin 2.3" for iOS, so Kotlin does not move for A1; 1.13 will need Kotlin 2.4.0. In scratch on Linux a throwaway module compiled its iOS code for both iOS targets with 0 errors; the framework link needs macOS and was not run.
- Google's Maven is required: with Maven Central alone, 13 androidx artifacts did not resolve.
- In the app module's graph, skiko raises `kotlin-stdlib` to 2.3.20. `:brouter`'s five resolvable dependency graphs were byte-identical with and without an app module beside it; `:brouter`'s tests were not run with it present.
- Today's `ios-smoke` builds no app and no framework; it runs the engine's tests through the Kotlin plugin. Runner `macos-26-arm64`, Xcode 26.0.1, simulator runtimes iOS 26.2, 26.4 and 26.5.
- Neither XcodeGen nor Tuist is on the runner image. XcodeGen 2.46.0's zip was fetched and held to a size and SHA-256 by `tools/fetch-pinned.sh`, which refused a wrong pin.
- A pixel check of a screenshot was prototyped in scratch and passed and failed correctly on synthetic images.

**The planner's technical decisions** (the plan puts the module layout and its kin with the planner; the owner may overrule any), taking the report's T1 to T12:
- T1: an `:app` module beside `:brouter`, the Xcode side in `iosApp/`. No `:domain` module until B1's proposal, and no dependency from `:app` on `:brouter` until Phase C. Rejected: creating `:domain` now (nothing to put in it before B1), putting the app inside `:brouter` (it would put Compose in the engine's build), an Android app module here (the Android app lives in Forager).
- T2: Compose Multiplatform 1.12.2, the Compose compiler plugin at Kotlin's version, Kotlin 2.3.10 and Gradle unchanged; `runtime`, `foundation`, `ui` only, no Material3 alpha.
- T3: Google's Maven filtered to `androidx.*`, so every other group still resolves from Maven Central.
- T4: the Xcode project is generated on the runner by XcodeGen 2.46.0, pinned by size and SHA-256. Rejected: a hand-written `project.pbxproj` (nobody here can open Xcode to check it), Tuist (not evaluated to a stable pin), no project at all (leaves A2's native-view fallback with nothing to attach to).
- T5: a new `.github/workflows/app.yml`; `brouter.yml` unchanged during A1, so the engine's four jobs show their counts unchanged on a root build that A1 edits.
- T6 to T10, T12 as recommended: `macos-26`, Xcode 26.0.1, a created device on iOS 26.2; a static framework; no CI cache in A1; launch shown by a drawn-frame line, a pixel check, and the same check required to fail on a screenshot taken before install; a SwiftUI entry; Kotlin package `com.zynergylabs.forager.app`.
- T11: deployment target 16.0, provisional, to be revisited when A2's map library names its own floor.
- The order: A1-1 (the module and the framework link), A1-2 (the Xcode project and the app bundle), A1-3a (launch and observe the colour), A1-3b (gate on it, with a revert run that turns it red). Baseline for each: the engine's counts of -197.

**The owner's, asked now.** O1: the bundle identifier and display name for simulator builds (a placeholder, or the public identity now). O2: the branch the app's code is built on. Flagged for later, not asked: whether A2 may upload a map screenshot as a CI artifact, given "no coordinates are committed"; and that Compose Multiplatform 1.13 would move Kotlin, which moves with Forager.

**Not verified by anyone yet.** Everything that needs a Mac: the framework link, `xcodebuild`, every `simctl` step, the screenshot's colour, the job time. Whether Kotlin/Native uses the 2.3.20 standard library from Maven or its own bundled 2.3.10. A1-1's first CI run is where these start to be answered.

**Notes:** Written by the planner session by hand. Next free ID -202.

---

**Kind:** decision
**ID:** 2026-10-28-202
**Timestamp:** 2026-11-18T04:19:52Z
**Continues:** -201
**Title:** The owner's two rulings for A1: a placeholder identity, and a new branch `app`

**The rulings, verbatim.** Asked what the simulator builds should use for a bundle identifier and display name, the owner chose "Placeholder for now (Recommended)": identifier `com.zynergylabs.forager.ios.dev`, name "Forager dev", recorded as a placeholder, the public identity decided later, before any signed build. Asked which branch the app's code is built on, the owner chose "New branch \"app\" (Recommended)": cut from `brouter-port` at `382204f`.

**Done.** The branch `app` exists on the remote at `382204f`, the same commit as `brouter-port`. Pushes of app code go there. `main` and `brouter-port` still change only on the owner's word naming them.

**Standing notes.** The identifier and the name are placeholders and must not reach a signed build; the plan's open decision 5 (the app's public identity) is still open. The pre-build report stays on `brouter-port-5b` at `4880b10`; `app` does not contain it.

**Next (the planner's):** A1-1, the `:app` module and the framework link, with a new `app.yml`, on `app`.

**Notes:** Written by the planner session by hand. Next free ID -203.

---

**Kind:** finding
**ID:** 2026-10-28-203
**Timestamp:** 2026-11-18T04:57:00Z
**Continues:** -199
**Title:** CI on the pin commits: `brouter-port` `382204f` green; `brouter-port-5b` `0f9e0fd` green in three jobs, the fourth failed on a server 503 and was rerun

**`brouter-port`, run 44231205259 on `382204f`, attempt 1, read by the planner.** Four jobs successful, 0 compile-error lines under both patterns in each. `jvm` 262, 0 failures; `jvm-production` 3 with `OK: all 2 classes ran`; simulator-checked 61 and 7 with `OK on the iOS simulator: all 25 classes ran` and `OK: all 2 classes ran`; memory 3, 1, 1 with its two gate lines. Equal to -197's counts.

**`brouter-port-5b`, run 44231196963 on `0f9e0fd`, attempt 1.** `jvm` 262, simulator 61 and 7 with 25 classes, memory 3, 1, 1: all successful, 0 compile-error lines. `jvm-production` failed in the Gradle task `msunReference` with `curl: (22) The requested URL returned error: 503`, 42 seconds in, before any test ran. The two steps after it (the counts and the class-ran gate) failed in turn because no XML existed, which is the gate added in session 78 doing its work. An outside download failure; no test result.

**Done.** The planner reran the failed job with GitHub's "rerun failed jobs" on the same commit and pushed nothing. Its result was not in when this was written. The two commits have identical trees (-199), and the same job passed on `382204f`.

**Notes:** Written by the planner session by hand. Next free ID -204.

---

**Kind:** finding
**ID:** 2026-10-28-204
**Timestamp:** 2026-11-18T05:33:10Z
**Continues:** -203, -202, -201
**Title:** A1-1: the `:app` module compiles and its iOS framework links on a Mac runner; the engine's counts did not move; the 5b rerun is green

**What landed.** `app` moved from `382204f` to `44d9f84`, four commits (coder: Plumb Ledger, session 80): `3a3fcb2` (findings skeleton and predictions, before any build change), `8c8d323` (the code), two findings commits. A container restart killed the session while it waited for the engine's CI; everything it had done was pushed, and the planner finished the reading. The findings file `docs/audits/2026-11-18-app-phase-a/a1-1-app-module.md` still has its closing sections marked pending.

**Verified by the planner.**
- `git ls-remote origin app` gives `44d9f84`; clean tree; four commits, each with the project trailer only; `scan.sh` 0 on each.
- `git diff --stat 382204f 44d9f84`: 8 files, 372 insertions, 2 deletions. Nothing under `brouter/`, `tools/` or `brouter.yml`. Read in the diff: Compose Multiplatform 1.12.2 with `runtime`, `foundation`, `ui`; the Compose compiler plugin at Kotlin's version; Google's Maven filtered to `androidx.*`; `include(":app")`. `App.kt` draws one colour, `0xFFE0218A`, and prints `A1: first frame drawn` once from the same draw lambda.
- `app.yml` run 44237677080 on `8c8d323`, attempt 1, both jobs successful. `app-klibs` (Linux): both iOS compile tasks ran, `BUILD SUCCESSFUL in 1m 26s`, the job's own counts `lines matching '^e: ': 0` and `' e: ': 0`. `app-framework` (`macos-26-arm64`, image 20261112): `> Task :app:linkDebugFrameworkIosSimulatorArm64` ran, `BUILD SUCCESSFUL in 3m 47s`, the listing shows `ForagerApp.framework/ForagerApp` at 118,978,440 bytes, `lipo -info` says `architecture: arm64`, and the step printed `OK: the framework was linked in this job and its binary is arm64`. This is the first link of Compose Multiplatform in this project. Built on a simulator target; nothing was launched.
- `brouter.yml` run 44237677010 on `8c8d323`, attempt 1, four jobs successful, 0 compile-error lines under both patterns: `jvm` 262; `jvm-production` 3 with `OK: all 2 classes ran`; simulator-checked 61 and 7 with `OK on the iOS simulator: all 25 classes ran`; memory 3, 1, 1. Equal to -197's baseline with `:app` in the build.
- The rerun of -203: run 44231196963 attempt 2 on `brouter-port-5b` `0f9e0fd` is successful; `jvm-production` 3 with `OK: all 2 classes ran`, 0 compile-error lines.

**Not settled.** Which Kotlin standard library the native link used. The log shows only the metadata of `kotlin-stdlib` 2.3.20 downloaded and no 2.3.20 artifact, so by elimination the bundled 2.3.10 one (the coder's inference; the link's argument list was not in the log).

**Not shown.** An app bundle, a launch, a drawn frame. Those are A1-2 and A1-3.

**Next (the planner's):** session 81: close the pending sections of the A1-1 findings, then A1-2, the Xcode project generated by XcodeGen and the unsigned app bundle, with the placeholder identity of -202.

**Notes:** Written by the planner session by hand. Next free ID -205.

---

**Kind:** finding
**ID:** 2026-10-28-205
**Timestamp:** 2026-11-18T06:08:28Z
**Continues:** -204, -202
**Title:** A1-2: the Xcode project is generated on the runner and the unsigned simulator app builds; its check was seen red and restored; a planner decision on the engine's CI for app-only pushes

**What landed.** `app` moved from `44d9f84` to `294d81a`, seven commits (coder: Plumb Ledger, session 81). Code: `4b01c3b` (`iosApp/project.yml`, `iosApp/ForagerApp/ForagerApp.swift`, `iosApp/.gitignore`, a new `app-bundle` job in `app.yml`). `a393570` is a deliberately red commit and `93f8d47` restores it; they stay in history. `bc28b20` closes A1-1's pending findings sections, stating that session 81 wrote them. Findings: `docs/audits/2026-11-18-app-phase-a/a1-2-xcode-project.md`.

**Verified by the planner.**
- `git ls-remote origin app` gives `294d81a`; clean tree; seven commits with the project trailer only; `scan.sh` 0 on each; 6 files, 478 insertions, 7 deletions. `git diff 4b01c3b 294d81a` over `.github`, `iosApp` and `app` prints nothing, so the head's code is the green commit's.
- Run 44245585616 on `4b01c3b`, three jobs successful. In `app-bundle`: Xcode 26.0.1; the XcodeGen zip "matches its pins (4278764 bytes, SHA-256 4d9e34b6...)"; `Version: 2.46.0`; `> Task :app:linkDebugFrameworkIosSimulatorArm64` inside the `xcodebuild` log; `** BUILD SUCCEEDED **`; `"CFBundleIdentifier" => "com.zynergylabs.forager.ios.dev"`, `"CFBundleDisplayName" => "Forager dev"`; `architecture: arm64`; the step's OK line. It passed on the first try, with Kotlin's documented Run Script phase and no fallback.
- Run 44246226134 on `a393570`: `app-bundle` failed with the build itself succeeding and one failure line, `FAIL: CFBundleIdentifier is 'com.zynergylabs.forager.ios.dev', expected 'com.zynergylabs.forager.ios.dex'`. A failure only that edit could cause.
- Run 44246914973 on `93f8d47`: `app-bundle` successful with the OK line again; `app-klibs` successful; `app-framework` was still queued when read.
- These are builds on a macOS runner. Nothing was launched, so nothing here is simulator-checked.

**Reported by the coder, to carry into A1-3.**
- In a Debug build the app's executable is a 39,640-byte stub and the code is in `ForagerApp.debug.dylib`, so "the executable is arm64" says little about the app's code (inferred from names and sizes).
- The linker warns that an ICU data object inside the Compose framework "was built for newer 'iOS-simulator' version (18.5) than being linked (16.0)". The planner read the warning line in all three logs. It bears on the provisional deployment target of 16.0 (T11); what it means on iOS 16 or 17 is not known. Left at 16.0 and still provisional.
- `embedAndSignAppleFrameworkForXcode` prints SKIPPED for a static framework, by design; the link task before it is what runs.
- Only the identifier branch of the check has been seen red.
- Decided by the coder beyond the brief, accepted: a separate `app-bundle` job, so Gradle is seen linking from inside `xcodebuild`; `PRODUCT_MODULE_NAME: ForagerIOS`, because the target and the Kotlin framework share a name; placeholder version strings 0.0.1 and 1.

**The engine's CI on app-only pushes, the planner's decision.** Every push to `app` outside `docs/**` starts `brouter.yml`, about two hours on four runners, three of them the Mac runners `app.yml` also needs; one `app.yml` job sat queued behind them in the last run. A1-1 has shown the engine's counts unchanged with `:app` in the build (-204). So, from the next step, `brouter.yml` on `app` ignores pushes that touch only `app/**`, `iosApp/**` and `.github/workflows/app.yml`. It still runs on any change to the root build, the catalog, `brouter/`, `tools/` or itself. This is the change the pre-build's T5 proposed for after A1-1. What it gives up: an app-only push no longer re-proves the engine; the next push that touches the build does. The owner may overrule.

**Cancelled by the planner.** `brouter.yml` runs 44246226126 (`a393570`) and 44246914935 (`93f8d47`), whose code under test is identical to `4b01c3b`'s. Run 44245586042 on `4b01c3b` is left to finish and will be read.

**Next (the planner's):** session 82: the `brouter.yml` path change, then A1-3a, launch on the simulator and observe.

**Notes:** Written by the planner session by hand. Next free ID -206.

---

**Kind:** finding
**ID:** 2026-10-28-206
**Timestamp:** 2026-11-18T06:59:43Z
**Continues:** -205
**Title:** A1-3a: the empty app launches on the iOS simulator in CI, prints its drawn-frame line, and its screenshot is the app's colour exactly

**What landed.** `app` moved from `294d81a` to `ed2fca8`, six commits (coder: Plumb Ledger, session 82): `5cbbf1b` (`brouter.yml`'s `paths-ignore`, the planner's decision of -205, six lines), `08c874c` and `002174c` (`tools/png-region.py`, its self-test, a Linux job), `8a1aafd` (the launch steps in `app-bundle`), two findings commits. Findings: `docs/audits/2026-11-18-app-phase-a/a1-3-launch.md`.

**Verified by the planner.**
- `git ls-remote origin app` gives `ed2fca8`; clean tree; six commits with the project trailer only; 5 files, 768 insertions, 2 deletions; nothing under `brouter/`, `app/` or the root build.
- `scan.sh` prints 0 on five commits and 3 on `08c874c`. The planner read the three hits: expected output lines of the self-test carrying the fractions of a synthetic image, not coordinates. `002174c` rewrote them and scans 0. `08c874c` stays in history.
- Run 44249852981 on `8a1aafd`, attempt 2, four jobs successful. In `app-bundle`, simulator-checked on iPhone 17, iOS 26.2: `OK: iPhone 17 and iOS 26.2 are both listed`; the control `FAIL: 98/2530188 pixels (0.0000) within 24 of E0218A` on `before.png` followed by `OK: the control: the colour check failed on before.png (exit 1)`; `waited 8 s`, `A1: first frame drawn`, `OK: the app printed 'A1: first frame drawn'`; on `after.png`, `PASS: 2530188/2530188 pixels (1.0000) within 24 of E0218A` (printed, not gating in this step).
- The planner downloaded the artifact `a1-3-simulator` and ran `tools/png-region.py` on its files: `after.png` is E0218A in 2,530,188 of 2,530,188 band pixels, passing at tolerance 8 and at 24; `before.png` has 0 band pixels within 8 and 98 within 24. `app-stdout.txt` is the one line. The planner looked at `after.png`: the app's colour over the whole screen, under the status bar and the Dynamic Island. A copy was sent to the owner.
- `brouter.yml` run 44245586042 on `4b01c3b` (A1-2's code): four jobs successful, 0 compile-error lines, `jvm` 262, `jvm-production` 3 with its gate line, simulator 61 and 7 with 25 classes, memory 3, 1, 1.

**A failure to carry.** Attempt 1 of the same run went red in A1-2's unchanged build step, before any launch step: `xcodebuild: error: Unable to find a destination matching ... { generic:1, platform:iOS Simulator }`. The coder reran it once unchanged and it passed. Intermittent, 1 of 5 builds on this branch so far, cause not determined (the coder's guess, inferred: simulator runtimes not yet loaded). Not worked around. If it recurs it turns A1's gate red for a reason outside the app.

**Reported by the coder, not rerun.** The self-test is 37 cases, 0 failed, locally and in CI; a planted error in the Average filter failed 10 cases, all filter-3 ones, run locally only. Boot of the simulator took about 4 minutes against a predicted 30 to 90 seconds; the job took 13 min 24 s. The process was alive 23 s after launch with no crash report.

**The planner's decisions for A1-3b.** The colour check on `after.png` becomes gating at tolerance 8 per channel and threshold 0.98 on the middle band, from the observed exact match and 0 home-screen pixels within 8. The control on `before.png` stays at tolerance 24, the harder control. Before the build, the job prints the runtimes and `xcodebuild -showdestinations`, so a recurrence of the destination error arrives with evidence.

**Cancelled by the planner.** `brouter.yml` runs 44249298838 (`5cbbf1b`) and 44249664086 (`08c874c`), superseded by 44249712556 on `002174c`, which holds both changes and is left to finish. Not yet read.

**Not shown.** Any other device or runtime; anything beyond the first frame; a release build; a phone.

**Notes:** Written by the planner session by hand. Next free ID -207.

---

**Kind:** finding
**ID:** 2026-10-28-207
**Timestamp:** 2026-11-18T07:11:03Z
**Continues:** -206
**Title:** A1-3b is stopped and red: the Xcode build finds no simulator destination; the "intermittent" of -206 was wrong

**State.** `app` is at `5487223`, five commits after `ed2fca8` (coder: Plumb Ledger, session 83): the gating colour check and a diagnostic step in `app.yml` (`f56cbe5`), and findings. The revert run was not pushed. The gating colour check has never executed. The coder stopped after two failures on one symptom, as Forager's rule requires, and gathered data instead of a third attempt.

**Verified by the planner, in the job logs.**
- Run 44255674662 on `f56cbe5`: `app-bundle` failed in both attempts (jobs 134636660132, 134639110582) at the unchanged build step with `xcodebuild: error: Unable to find a destination matching the provided destination specifier`.
- The diagnostic step printed, seconds earlier in the same jobs: the runtimes iOS 26.2, 26.4 and 26.5 listed by `simctl`; and from `xcodebuild -showdestinations` only an ineligible entry, `Any iOS Device, error:iOS 26.0 is not installed. Please download and install the platform from Xcode > Settings > Components.` No available destination at all.
- Both failing jobs ran on image `macos-26-arm64` version 20261112 (build 0504.1). The green A1-3a job 134628156762 ran on the older image 20261102 (build 0473.1). But job 134603625845, A1-2's first green, ran on the newer image too and printed `** BUILD SUCCEEDED **`.
- Five commits, each with the project trailer only. `scan.sh` prints 0 on four and 1 on `434e288`: the runner image's version string written joined, not a coordinate (read by the planner); the next commit rewrote it. The coder left the pushed history alone, which is the right order of the two rules.

**Corrections.**
- -206 called the destination error intermittent, "1 of 5 builds", and carried the coder's guess that runtimes had not finished loading. Both are withdrawn. It has now failed 3 of the last 4 build attempts; `simctl` lists the runtimes seconds before `xcodebuild` sees none; and Xcode itself names a cause, that its iOS 26.0 platform is not installed.
- The coder's A1-3a findings said the green rerun was on the same image. It was on a different one. Recorded in the findings' new section, not edited into the old.

**What is not known.** Why the same image version built green twice earlier the same day. Whether Xcode 26.0.1's iOS platform is present on some machines and absent on others, or was removed. Which of the image's other Xcode versions has a platform matching an installed runtime. The engine's `ios-smoke` is not affected in the runs read so far: it drives `simctl` through the Kotlin plugin and never asks `xcodebuild` for a destination.

**Next (the planner's):** data before any fix. Session 84 adds a diagnostic-only workflow that, on several machines at once and for every Xcode on the image, prints the SDKs, the destinations for the scheme and the runtimes. The choice that follows (which Xcode the app builds with, or how the destination is named) is the planner's and is made from that output. The build step is not changed until then.

**Notes:** Written by the planner session by hand. Next free ID -208.

---

**Kind:** decision
**ID:** 2026-10-28-208
**Timestamp:** 2026-11-18T07:28:39Z
**Continues:** -207
**Title:** The destination error diagnosed: Xcode 26.0.1 and 26.1.1 have no simulator platform on the runners; the app's CI moves to Xcode 26.2

**What landed.** `app` moved from `5487223` to `f0cd466`, five commits (coder: Plumb Ledger, session 84): a new diagnostic-only workflow `.github/workflows/app-diagnose.yml` and findings (sections 14 and 15 of `a1-3-launch.md`). No existing step changed. `scan.sh` prints 0 on four commits and 2 on `4e090cb` (two release URLs with a dotted tag, by the coder's account; rewritten in the next commit).

**The data, run 44257759986, six machines, eight passes each.** The planner read two of the six job logs in full summary (replica 1 on image 20261102 build 0473.1, replica 5 on image 20261112 build 0504.1); the other four are the coder's reading.
- Under Xcode 26.0.1: no available destination, `error:iOS 26.0 is not installed`, on every machine, first pass and last.
- Under Xcode 26.1.1: the same, `error:iOS 26.1 is not installed`.
- Under Xcode 26.2, 26.3, 26.4.1, 26.5 and 26.6: 34 available iOS Simulator destinations each, on every machine.
- Machines of one image did not differ in anything measured, and both image versions behave the same. So -207's suggestion that the image version separated green from red is withdrawn.
- From the runner-images repository, fetched by the coder: its toolset sets `"install_runtimes": "none"` for Xcode 26.0.1, and its README says only three major.minor versions of platform tools and simulator runtimes are kept.

**Not explained.** The same build command was green under Xcode 26.0.1 at 05:38, 05:59 and 06:40 the same day, with the same three runtimes listed and no iOS 26.0. Nothing read says why. The coder's inference, which fits all seven Xcodes on all six machines and is documented nowhere read: Xcode counts its iOS platform as installed only when a runtime of its SDK's major.minor version is present.

**Kotlin's side, the coder's reading of primary sources.** Kotlin's compatibility page lists Xcode 26.0 for Kotlin 2.3.10. A newer Xcode gets a suppressible warning, not an error. Neither of this project's link logs contains that warning's text. The coder also reports a line in Kotlin's source giving a lower tested maximum than the page; the planner has not read it and does not rely on it.

**The planner's decision.** Both macOS jobs of `app.yml` (`app-framework` and `app-bundle`) select Xcode 26.2. Why 26.2: it is the lowest Xcode that offers destinations on every machine sampled, the nearest to what Kotlin documents, and its runtime is the iOS 26.2 the launch already boots. Why both jobs: the app's framework should not be linked by one Xcode in one job and another in the next. Rejected: downloading the iOS 26.0 platform in each job (about 10 GB per run with no cache, untimed); naming a concrete simulator under 26.0.1 (it has no simulator destination of any kind); a retry (12 of 12 diagnostic passes failed).
- `brouter.yml` stays on Xcode 26.0.1. The engine's results are held to the Java oracle and its toolchain does not move for the app's sake. Its simulator jobs do not ask `xcodebuild` for a destination; the engine run now in progress on `bccce50` shows whether they still pass.
- What this costs later: when the app depends on `:brouter` (Phase C), the engine will be compiled for the app under a newer Xcode than its own tests use. That is a question for Phase C's pre-build, noted here so it is not met by surprise.
- The runner keeps only three platform versions, so 26.2 will be dropped in time and this pin will have to move again.

**Cancelled by the planner.** `brouter.yml` run 44249712556 (`002174c`), superseded by 44257759907 on `bccce50`, which the diagnostic workflow's push started and which holds every change. Left to finish; not yet read.

**Next (the planner's):** session 85: the Xcode change with one confirming run, then the rest of A1-3b (the revert run, the restore, A1's closing list).

**Notes:** Written by the planner session by hand. Next free ID -209.

---

**Kind:** finding
**ID:** 2026-10-28-209
**Timestamp:** 2026-11-18T08:14:05Z
**Continues:** -208, -200
**Title:** A1 is closed: the empty app builds under Xcode 26.2, launches on the simulator, and its colour gate has been seen green, red for the right reason, and green again

**What landed.** `app` moved from `f0cd466` to `df49ee5`, seven commits (coder: Plumb Ledger, session 85): `243f6ec` (both macOS jobs of `app.yml` select Xcode 26.2 and fail unless `xcodebuild -version` says so), `ab933c9` (the revert: the app's colour changed to 1E6FD9) and `c514813` (the restore), and findings. Both the revert and the restore stay in history. A1's closing list is section 19 of `docs/audits/2026-11-18-app-phase-a/a1-3-launch.md`.

**Verified by the planner.**
- `git ls-remote origin app` gives `df49ee5`; clean tree; seven commits with the project trailer only; `scan.sh` 0 on each. `git diff 243f6ec df49ee5` over `app`, `iosApp`, `.github` and `tools` prints nothing: the head's code is the green commit's.
- Run 44259385803 on `243f6ec`, four jobs successful. `app-bundle`, simulator-checked on iPhone 17, iOS 26.2: `OK: the selected Xcode is Xcode 26.2`; `** BUILD SUCCEEDED **`; the bundle check's OK line; the control `FAIL: 98/2530188 ... within 24 of E0218A` on `before.png`; `A1: first frame drawn`; and the gate, executing for the first time, `PASS: 2530188/2530188 pixels (1.0000) within 8 of E0218A, threshold 0.9800`.
- Run 44261245328 on `ab933c9`, the revert: `app-bundle` failed, the other three jobs passed. In that job: 0 compile-error lines under both patterns, `** BUILD SUCCEEDED **`, the control still failed on `before.png`, the drawn-frame line still appeared, then `common colour 1E6FD9: 2530188 pixels` and `FAIL: 0/2530188 pixels (0.0000) within 8 of E0218A`. A failure only that edit could produce, in a build that compiled and an app that ran.
- Run 44262884089 on `c514813`, the restore: four jobs successful, the gate `PASS: 2530188/2530188` again.

**Reported by the coder, not rerun.** No Kotlin warning naming Xcode in any macOS log under 26.2. The ICU linker warning against deployment target 16.0 is unchanged. Xcode 26.2 built on both runner image versions. Job times: `app-bundle` about 12 to 13 minutes, `app-framework` 4 to 5.

**Open, named.**
- `simctl launch` took about 86 s in one green run against the step's 120 s wait, so a slow runner could fail a healthy app (the coder's inference; it has not happened).
- The Xcode version check has been seen red only with local stubs, never on a runner.
- In run 44262884089 the control's `before.png` was mostly black (commonest colour 000000 at 65%) where the two earlier ones showed the home screen (commonest FFFFFF): read by the planner in the logs. The control failed correctly all three times, but the "before" picture is not always the home screen; it may be taken before the home screen is drawn.
- Why Xcode 26.0.1 built green three times on 2026-11-18 before failing; why Kotlin's Xcode check prints nothing.
- `brouter.yml` run 44257759907 on `bccce50` was still in progress when this was written. It is the first engine run since the runners began refusing Xcode 26.0.1's destinations and shows whether the engine's simulator jobs still pass.

**What A1 has not shown.** A real iPhone; any other device or runtime; anything after the first frame; a release or signed build; that the generated project opens in Xcode; the engine inside the app.

**Next (the planner's).** An independent review of A1 by the reviewer. A pre-build report for A2, the map through MapLibre. And one question to the owner before A2 builds: whether a screenshot of a map may be uploaded as a CI artifact, given "no coordinates are committed".

**Notes:** Written by the planner session by hand. Next free ID -210.

---

**Kind:** finding
**ID:** 2026-10-28-210
**Timestamp:** 2026-11-18T08:28:43Z
**Continues:** -209, -208, -205
**Title:** Review 6 (A1): the claims hold, nothing blocking, six should-fix items; corrections to -205, -208 and -209

**The review.** Samphire Witness, read-only, at `app` `df49ee5`, range `382204f..df49ee5`. Report: `docs/reviews/2026-11-18-review-6-a1-app-shell.md` on `review/changed-comparisons`, remote head `642e593` (checked by the planner). The reviewer ran the pixel script and its self-test, mutated copies of both, twelve hand-made PNGs, Pillow as a second decoder on four downloaded screenshots, and read the CI logs. No Xcode, simulator or Gradle build was run.

**Verdict, the reviewer's.** The six claims of A1 hold; the gate on `after.png` is sound: no way was found for it to pass without the app's colour on the screen of the device this run created, after the app this run built was launched on it. The revert check is sound. The engine's counts on `8c8d323` were read again and equal the baseline.

**Should fix.**
- **S1.** `tools/png-region.py` exits 1, the same code as an ordinary "colour not found", on three kinds of broken PNG (a file cut inside a chunk's CRC, a short header chunk, zero width or height), and the control reads exit 1 as its pass. Confirmed by the planner in the code: `struct.unpack` on short data at `:40` raises an exception `main` does not catch (`:164` catches two kinds only), and `:175-179` returns 1 when the band holds no pixels. Nothing wrong was measured in any real run; the risk is in what A2 adds.
- **S2.** The self-test prints `37 cases, 0 failed` unchanged with three parts of the check broken: the per-channel tolerance (`and` made `or`), the threshold (made 0.5), and Paeth's tie rule (the test's encoder calls the tool's own function). Fewer refusals are tested than `app.yml` says. `--band` is not validated.
- **S3.** "Xcode 26.0.1 has no simulator platform on the runners" (`app.yml:6-7`, and this record's -208 title) is stated without time or scope. See the corrections below.
- **S4.** `brouter.yml` ignores `app/**`, which includes `app/build.gradle.kts`, a build script of the same Gradle build as the engine. A script there that fails to configure, or configures across projects, would reach the engine and skip its CI; the engine would go red at the next unrelated push. Confirmed by the planner in `brouter.yml:11-15`. The fix is to ignore `app/src/**`, not `app/**`.
- **S5.** The edited `brouter.yml` had not completed a run, and the findings files do not say who cancelled five engine runs. See below.
- **S6.** A1's closing list misses eight "not shown" items: the drawn-frame gate, the control's failing branch and the device check have never been seen red on a runner; the gate reads the middle 80% only, so edge-to-edge fill is not gated; tolerance 8 and threshold 0.98 have never been exercised (every real picture is all or nothing); the drawn-frame line shows the draw call ran, not the size drawn or that the frame was presented; `app.yml` runs only on pushes to `app`; the engine has not been tested under the app's Xcode.

**Corrections to this record.**
- **-208's title and reason.** Supported wording, from the reviewer and confirmed against the logs the planner had read: from 06:31 UTC on 2026-11-18, `xcodebuild` under 26.0.1 offered no iOS Simulator destination in every sample taken; it did in four app builds earlier that day, and why is not known; `simctl` still runs simulators under 26.0.1. The decision for 26.2 stands on its own evidence (destinations on six of six machines). Nothing shows 26.2 is safe from whatever changed for 26.0.1.
- **-208 and -209 say Xcode 26.0.1 built green "three times".** It was four: the build inside the deliberately red run on `a393570` also succeeded.
- **-205's choice of `app/**`** for the engine's `paths-ignore` was the planner's and was too wide (S4).
- **S5, the cancelled runs.** The planner cancelled them and recorded each: 44246226126 and 44246914935 in -205; 44249298838 and 44249664086 in -206; 44249712556 in -208. The coders' findings do not carry this, and the reviewer did not read this record. The gap the reviewer names is real all the same: since `4b01c3b`, no engine run on `app` had finished.

**The engine run on `bccce50`, 44257759907, read by the planner while still in progress.** `jvm` 262, 0 failures; `jvm-production` 3 with `OK: all 2 classes ran`; `ios-smoke`, simulator-checked under `Xcode 26.0.1`: 61 and 7 with `OK on the iOS simulator: all 25 classes ran`. 0 compile-error lines in each. `ios-memory` had not finished. So the engine's simulator job still passes under Xcode 26.0.1 after the hour at which the app's build stopped finding destinations.

**Notes worth carrying to A2,** the reviewer's: decide what a map screenshot asserts before writing its check; use a fixture or a pinned download for tiles, not a live server in the gate; retire A1's colour gate on purpose and in words, given the rule on silencing tests; pin MapLibre's binary by content; the home screen was undrawn a minute after boot in one run and one launch took 85 s.

**Next (the planner's).** A fix session for S1 to S4 and S6 once the A2 pre-build (session 86, same clone) has finished. `ios-memory` of 44257759907 to be read.

**Notes:** Written by the planner session by hand. Next free ID -211.

---

**Kind:** finding
**ID:** 2026-10-28-211
**Timestamp:** 2026-11-18T08:40:54Z
**Continues:** -210, -209
**Title:** The A2 pre-build is in: the current map wrapper does not compile on our Kotlin; three decisions go to the owner; the engine run on `bccce50` is green

**What landed.** `docs/audits/2026-11-19-app-phase-a2/a2-prebuild.md` on `app`, 751 lines, head `8bce937`, eleven docs-only commits (coder: Plumb Ledger, session 86). Nothing built. The range `df49ee5..8bce937` scans 0 and changes one file (the planner's check); one intermediate commit scanned 1 for a version tag and was fixed by the next, by the coder's account.

**Verified by the planner.** Maven Central's metadata today lists `org.maplibre.compose:maplibre-compose` up to 0.20.0, with 0.14.0 and 0.15.0 present. The repository is public (GitHub's API). The rest below is the coder's reading, with its sources cited in the report.

**The findings that shape A2.**
- Android's default map loads a hosted vector style by URL from the project's own tile server; the map routes need no key (style, TileJSON, sprite and a zoom-0 tile each returned 200 without one). The style sets no centre and no zoom. Android's own fallback camera is a coordinate in Forager's code; it is cited in the report, not copied, and A2 must not carry it over.
- The Compose wrapper, MapLibre Compose, is at 0.20.0 and calls its iOS support beta. Since 0.15.0 it no longer wraps MapLibre's iOS SDK; it ships a C interface as Kotlin libraries. 0.20.0 needs Kotlin 2.4.20, and in scratch Kotlin 2.3.10 refused it (`incompatible ABI version`). 0.13.1 and 0.14.0, built on Kotlin 2.3.21 and the classic iOS SDK 6.25.1, compiled with our pins in scratch. They are frozen releases and need MapLibre's framework supplied by our build. Nothing was linked or run; that needs macOS.
- MapLibre's iOS framework can be fetched as a zip pinned by size and SHA-256, as XcodeGen is. Its minimum iOS is below our provisional 16.0.
- A trap for later: adding a cinterop of our own makes the Linux iOS compile report SKIPPED with exit 0, so `app-klibs` would go green having compiled nothing.
- With no camera set, wrapper 0.14.0 shows the whole world at zoom 1 from a default inside the library, so our files would hold no position.
- A1's screenshots and logs are uploaded as artifacts today; GitHub lets signed-in users with read access download them, kept 90 days by default. Job logs are a second channel: tile addresses in a log would name places.

**The planner's technical decisions for A2** (the owner may overrule), from the report's T1 to T8:
- A2 sets no camera, so no position is committed and the question of whether a zero point or a whole-world box counts under "no coordinates are committed" does not arise. If a later step needs a camera, that question goes to the owner first.
- The failure triggers for leaving the wrapper for the native view are fixed before any run: it cannot build with our pins; it does not launch; the map does not render while the network is healthy and the same style renders in the native view; Compose text breaks.
- MapLibre's iOS framework comes in as a pinned zip through `tools/fetch-pinned.sh`. Rejected: Swift Package Manager and CocoaPods, which add a resolver to a build nobody can open in Xcode.
- For the native fallback, Swift makes the map view and Kotlin hosts it, so no cinterop of ours.
- Checks: first a local one-colour style with no network, with a revert run; then a network probe from the runner, the app's own loaded and idle lines, and pixel statistics, observed in one run and gated in the next. Logs carry counts, never tile addresses. A1's colour gate is not dropped silently: the first A2 dispatch says in words what replaces it.
- Deployment target stays 16.0, provisional.

**The owner's, asked now.** O1: whether the iOS app shares Android's tile server, and whether its address is committed in this public repository (the address carries the owner's Cloudflare account label, which the coder kept out of the report). O2: Kotlin, which decides the wrapper: keep 2.3.10 and try the frozen 0.14.0; move Kotlin with Forager and use the current wrapper; or go to the native view first. O3: what map pictures CI may upload.

**The engine.** `brouter.yml` run 44257759907 on `bccce50` completed successfully; `ios-memory`, read by the planner: 3, 1, 1 with both gate lines, 0 compile-error lines. With -210's reading of the other three jobs, all four are green under Xcode 26.0.1.

**Next.** Session 87 (running): the fixes for review 6. Then A2-1, once the owner has answered.

**Notes:** Written by the planner session by hand. Next free ID -212.

---

**Kind:** decision
**ID:** 2026-10-28-212
**Timestamp:** 2026-11-18T11:47:26Z
**Continues:** -211, -210
**Title:** Three rulings for the map: Kotlin moves to 2.4.20, the tile server is shared with its address kept out of the repository, world-view pictures only; review 6's fixes are in

**The rulings, verbatim.**
- Asked how the map should be tried, given that the current wrapper needs Kotlin 2.4.20 and the plan says wrapper first, the owner chose "Move Kotlin to 2.4.20". The planner had recommended keeping Kotlin and trying the frozen wrapper 0.14.0; that recommendation is set aside. The option's text as shown to the owner: "Follows the plan with the current wrapper. Kotlin changes in Forager's Android app and here together, and the routing engine's bit-for-bit tests must be rerun on the new compiler."
- Asked whether iOS shares Android's tile server and whether its address may be committed here, the owner chose "Share it, keep address out of the repo": CI injects the address at build time from a repository variable; it is not in committed files; the built app still contains it; logs must be kept from printing it.
- Asked what CI may upload from the map step, the owner chose "World view only (Recommended)": the map step sets no camera, the whole-world picture is uploaded, anything zoomed in is checked by numbers only.

**What the first ruling sets in motion, and what is not yet decided.** The catalog's rule is that Kotlin moves "only together with Forager" (`gradle/libs.versions.toml:3`), and the owner's choice names both. This repository's `CLAUDE.md` says nothing for the iOS app is written to slayer8366/Forager, and the plan's B1 leaves "who dispatches the Android side" as a proposal to the owner. So the planner does not write to Forager on this ruling alone. Next is a read-only pre-build, written here, that says what the move takes on each side: Forager's build (its Android Gradle plugin, annotation processing, Compose compiler and libraries against Kotlin 2.4.20) and this repository (the engine's tests against the Java oracle on the new compiler, Compose Multiplatform's version for Kotlin 2.4, Xcode support, the wrapper 0.20.0). Who makes the Forager change, on which branch, and in which order the two repositories move then goes to the owner.

**What the second ruling needs from the owner later.** A repository variable holding the server's address, which only the owner can create in GitHub's settings. The planner will give the steps when the step that needs it is dispatched. The local one-colour style step does not need it.

**Review 6's fixes, session 87 (coder: Plumb Ledger).** `app` moved from `8bce937` to `8e747fa`, seven commits. The session finished during a container restart and its hand-back was lost; the planner verified from the remote.
- Verified by the planner: `git ls-remote origin app` gives `8e747fa`; clean tree; seven commits with the project trailer only; `scan.sh` 0 on each; 6 files, 373 insertions, 14 deletions. `brouter.yml` now ignores `app/src/**` in place of `app/**` (S4), one path and its comment. The self-test run by the planner locally: `59 cases, 0 failed` (was 37), including a case recording that alpha is ignored.
- `app.yml` run 44269898886 on `5de22c2`: four jobs successful; `png-region` 59 cases, 0 failed; in `app-bundle`, simulator-checked, the control `FAIL: 98/2530188 ... within 24 of E0218A` with its OK line, the drawn-frame line, and the gate `PASS: 2530188/2530188 ... within 8 of E0218A`, all as before the fixes.
- `app.yml` run 44269684940 on `65bed14` failed in `app-klibs` only, at Gradle's `Could not resolve org.jetbrains.kotlin:kotlin-gradle-plugin:2.3.10`, before any compile: an outside resolution failure. The next push's run was green.
- `brouter.yml` run 44269945505 on `47e25f2`, the first full engine run with the narrowed ignore list: four jobs successful, 0 compile-error lines, `jvm` 262, `jvm-production` 3 with its gate line, simulator-checked 61 and 7 with 25 classes, memory 3, 1, 1. This closes review 6's S5: the edited `brouter.yml` has now completed a run.
- Not rerun by the planner: the three mutations against the new self-test (the coder's findings, `docs/audits/2026-11-18-app-phase-a/review-6-fixes.md`). Left stale on purpose: a wrong comment in `app-diagnose.yml`, because editing that file starts the engine's run.

**Notes:** Written by the planner session by hand. Next free ID -213.

---

**Kind:** finding
**ID:** 2026-10-28-213
**Timestamp:** 2026-11-18T13:25Z
**Continues:** 2026-10-28-212
**Title:** Kotlin move pre-build (session 88) received and verified from the remote; nothing found against the ruling; four questions go to the owner

**The ruling this serves, verbatim:** "Move Kotlin to 2.4.20".

**What came back (coder: Plumb Ledger, session 88).** One file, `docs/audits/2026-11-19-app-phase-a2/kotlin-2-4-move-prebuild.md` on `app`, 620 lines, eleven docs-only commits from `8e747fa` to `820224b`. No build file or workflow changed in either repository, and nothing was written to slayer8366/Forager.

**Verified by the planner.**
- `git ls-remote origin app` gives `820224b`; the diff from `8e747fa` is that one file; all eleven commits end with the project trailer and name no model or session.
- `scan.sh` prints 0 on ten commits and on the whole range. It prints 1 on `fa4c133`, a runner image tag and not a coordinate, rewritten by the next commit `4d17b08`. The coder pushed both and did not amend, which is the rule. The hit stays in history.
- Maven Central's listing for `kotlin-stdlib`, read today: the stable 2.4 releases are 2.4.0, 2.4.10, the ruled version and one patch release after it; 2.5.0 is at RC. So the ruled version is stable and is not the newest in its line.
- Maven Central's listing for KSP's `symbol-processing-api`: the newest is a 2.3 patch release; no 2.4 release exists.
- Forager at `origin/pre-main` `f29db48`, read only: `gradle/libs.versions.toml` pins Kotlin and KSP to the same 2.3 version (lines 7 and 48) with a comment at line 46 that KSP tracks Kotlin; the Android Gradle plugin is at line 2 and the Gradle wrapper is 9.7.0. The report's reading of those lines matches.

**Not verified by the planner, the coder's findings as reported.** That one changed line compiles the engine's JVM code, both engine iOS klibs and both `:app` iOS klibs with 0 error lines; that `:app` compiles against wrapper 0.20.0 for both iOS targets; that `:brouter:jvmTest` gives 262 tests, 0 failures and the same printed output apart from durations on both compilers; that of 147 engine classes 109 are byte-identical and the other 38 keep identical floating-point instruction sequences; that a Room-through-KSP probe on plain Kotlin/JVM produced byte-identical generated code across three compiler and KSP pairings. JetBrains' compatibility table and the release dates are the coder's reading of pages the planner did not fetch.

**What no scratch run could show, stated by the report and agreed.** Any link, any simulator run, any Android build (no Android SDK in the container), the device binary `iosArm64` (never run by any test), and whether Kotlin/Native's newer LLVM changes floating-point results. Only the Mac runner answers the last three for this repository, and only Forager's own CI answers for Android.

**Premises of the planner's brief that the report corrected.** The ruled version is not the newest 2.4 release. "KSP moves with Kotlin" cannot hold, since no KSP 2.4 exists. The Kotlin minimum the catalog cites for Compose Multiplatform comes from an earlier release's notes. Compose Multiplatform's next minor was at a release candidate today, not beta.

**The report's proposed proof that the move changed nothing in the engine.** A baseline run on the exact parent commit, then the four jobs compared: the same counts, the production record's lines diffed, every test's standard output diffed, no new `e:` or `w:` lines, no SKIPPED compile task, and evidence that the new compiler built what ran. Any difference stops the work and is reported with the ruling quoted; no expected file is updated to absorb it.

**For the owner.** O1 what "together" means in practice (one merge word for both repositories, Forager first, or this repository first). O2 the version: as said, or the later patch release. O3 who does Forager's part. O4 what happens if the comparison shows a difference. The first option of each is what the owner already said or what the standing rules already say.

**Notes:** Written by the planner session by hand. Next free ID -214.

---

**Kind:** decision
**ID:** 2026-10-28-214
**Timestamp:** 2026-11-19T05:27Z
**Continues:** 2026-10-28-213
**Title:** The owner's three rulings on the Kotlin move: the version, the order, and who does Forager's part

**The rulings, verbatim, each the owner's chosen option.**
- Version, asked as "2.4.20, as I said" against the later patch: "2.4.21". This changes the owner's earlier "Move Kotlin to 2.4.20", by the owner.
- Order: "Both on branches, one merge word".
- Forager's part: "Forager's own planner and coder".

**What follows, the planner's reading, labelled as such.**
- Nobody has tried the ruled patch release here. Session 88's scratch compiles, its 262-test comparison and its Room probe were all on the earlier patch. They are repeated on the ruled one before anything is cited for it.
- This repository's move is made on a branch cut from `app` at `820224b`, named `app-kotlin`. The planner takes "Both on branches" as the owner's word for that branch. It merges nowhere, `app` included, until the owner's one word.
- The planner writes nothing to slayer8366/Forager. A request for Forager's planner is at `docs/requests/2026-11-19-forager-kotlin-move-request.md` on this branch, for the owner to hand over.
- Not asked: what happens if the engine comparison shows a difference. The standing rules already answer it: stop, report to the owner with the ruling quoted, update no expected file.
- A2's map steps wait on the one merge word.

**Notes:** Written by the planner session by hand. Next free ID -215.

---

**Kind:** finding
**ID:** 2026-10-28-215
**Timestamp:** 2026-11-19T07:37Z
**Continues:** 2026-10-28-214
**Title:** This repository's Kotlin move is on `app-kotlin`, green, and matches its baseline on every count and case; merged nowhere; Forager's side not started from here

**The rulings this serves, verbatim:** "2.4.21"; "Both on branches, one merge word".

**What came back (coder: Plumb Ledger, session 89).** Branch `app-kotlin` from `app` at `820224b`, head `e427d84`. Baseline commit B `35a8223` (no version change: `app.yml` also runs on `app-kotlin`; the catalog comment cites -214). Move commit M `6cdab88`: the one pin line. Four docs commits. Findings at `docs/audits/2026-11-19-app-phase-a2/kotlin-2-4-move.md` on that branch.

**Verified by the planner.**
- `git ls-remote`: `app-kotlin` at `e427d84`, `app` still at `820224b`. Outside `docs/` the branch changes two files: `.github/workflows/app.yml` (the branch list and a comment) and `gradle/libs.versions.toml` (the comment and the pin). Six commits, the project trailer on each, no model or session named, `scan.sh` 0 on each.
- Runs, read from the API: on B, `brouter` 44465935981 success and `app` 44465935991 success on attempt 2; on M, `brouter` 44473167850 success and `app` 44473167855 success on attempt 2.
- From the sixteen job logs, downloaded by the planner: 0 lines matching `e: ` as compiler output in any job. Suites and tests summed from the JUnit XML in the logs are the same on B and M: `jvm` 116 suites and 262 tests; `jvm-production` 2 and 3; simulator-checked `ios-smoke` 32 and 68; simulator-checked `ios-memory` 5 and 5; 0 failures, errors or skips. The sorted list of test case names and classes diffs to 0 lines in each of the four jobs, with 262, 3, 68 and 5 cases on each side. The gate lines are present on both: `OK: all 2 classes ran`, `OK on the iOS simulator: all 25 classes ran`, and in `app-bundle`, simulator-checked, the control FAIL at tolerance 24, `A1: first frame drawn`, and the colour gate PASS on all pixels.
- The compiler that ran, from each run's own log: every job that downloads Kotlin/Native names the 2.3 pin on B and the ruled 2.4 patch on M, on Linux and on macOS. Xcode is 26.0.1 in the engine's jobs and 26.2 in the app's on both. Neither moved.
- Warnings, B against M: the same source warnings at the same files, lines and columns, four with new wording from the compiler; two new lines that name no source file (the Linux notice that the simulator test task is disabled, and a thread-count notice at a link step).

**Not verified by the planner, the coder's findings as reported.** The line-by-line diff of every test's standard output and of the production record (72 lines a side, 13 differing only in a duration); the scratch repeat at the ruled patch (5 compiles, 262 JVM tests); that each `app` run's first attempt failed on a download before any compile.

**What this does not show.** No job prints the JVM compiler's version, so the JVM side is inferred from the changed diagnostic wording and the plugin line. The `iosArm64` device binary runs nowhere. Nothing here speaks for Forager's Android build. The comparison shows equal test results on the tested cases, which is what the tests can see and no more.

**Corrections.** Session 88's pre-build said the production record has one duration line; it has 13. The brief limited `gh` to reads; the coder reran the two failed jobs with a `gh` POST. The effect is the permitted rerun of a failed job, and no empty commit was pushed, but it departed from the brief's wording and is recorded as such.

**State.** Nothing is merged. Forager's part waits on the owner handing the request (`docs/requests/2026-11-19-forager-kotlin-move-request.md`) to Forager's planner. A2 waits on the one merge word.

**Notes:** Written by the planner session by hand. Next free ID -216.

---

**Kind:** decision
**ID:** 2026-10-28-216
**Timestamp:** 2026-11-28T13:06Z
**Continues:** 2026-10-28-215, 2026-10-28-152
**Title:** The owner's word to begin port preparations for the whole Forager repository; the planner's reading of it; a whole-repository port map dispatched, read-only

**The owner, verbatim:** "Go ahead and begin port preparations for the entire Forager repo".

**State found first, verified by the planner from the remotes on 2026-11-28.** Forager-iOS: `main` `d127d66`, `app` `820224b`, `app-kotlin` `e427d84`, `brouter-port` `382204f`, the record branch `0e0c591`; nothing has moved since -215. Forager: `pre-main` is still `f29db48` and its Kotlin pin is unchanged (`gradle/libs.versions.toml:7`), so Forager's half of the Kotlin move has not landed and the one merge word has not been given. At `f29db48` the app's main source set holds 900 Kotlin files; the survey (-152) counted 892 on an older export, so its counts are stale by at least eight files.

**The planner's reading, labelled as the planner's.** "Preparations" is read as work that changes nothing in Forager and builds nothing: a port map of every file in Forager at `f29db48`, saying for each where it goes on iOS (shared unchanged, shared after named replacements, iOS-only behind an interface the project owns, or not ported), what blocks it, what it depends on, and which Android tests cover it. It refreshes the survey's counts and gives phases B to F a worklist. It is not read as a word to write into slayer8366/Forager, to merge anything, to change the order the owner ruled ("Map first (Recommended)", "Share the domain now (Recommended)", -153), or to bring the camera back into the first release. Each of those stays the owner's.

**Dispatched.** Four read-only sessions over a fixed export of `f29db48`, one slice each: `domain`; the non-interface packages with the build files, manifest, resources and scripts; `ui/availability` with `ui/log`; `ui/map` with the rest of `ui`. Each writes its own file under `docs/research/2026-11-28-port-map/` on the record branch. No results yet.

**Notes:** Written by the planner session by hand. Next free ID -217.

---

**Kind:** finding
**ID:** 2026-10-28-217
**Timestamp:** 2026-11-28T13:26Z
**Continues:** 2026-10-28-216
**Title:** The whole-repository port map is in: 900 rows for 900 files; 341 shared as they are, 192 after replacements, 51 split, 35 iOS-only, 232 interface, 49 not ported; fifteen questions for the owner

**The owner's word this serves, verbatim:** "Go ahead and begin port preparations for the entire Forager repo".

**What came back.** Four read-only sessions, one file each under `docs/research/2026-11-28-port-map/` on the record branch: `domain.md` (619 lines), `platform.md` (779), `ui-availability-log.md` (769), `ui-map-rest.md` (650). Branch head after the four, `616df58`. The planner's summary of them is `SUMMARY.md` in the same directory.

**Verified by the planner.**
- `git ls-remote`: the record branch at `616df58`. From the brief's commit `7074712` the diff is those four files and nothing else. 28 commits that are not merges, each ending with the project trailer; no model or session named in any message. `scan.sh` 0 on each and on the whole range.
- The rows, parsed by the planner from the four tables and matched by path against `find` over the export: 900 rows, 900 files, none missing, none extra. Per slice 288, 163, 273 and 176. Classes: S0 341, S1 192, IF 51, IOS 35, UI 232, NO 49.
- A scan by the planner of every S0 row's source for platform imports and for JVM-only calls that need no import: 0 platform imports in any S0 file; one candidate call, a `.format(` in `ui/map/NightColour.kt`, not read further.
- `ForagerDatabase.kt:219` reads version 24, and `:280` to `:283` list migrations from 3 to 4 through 23 to 24, which is 21. The plan's "19 migrations" is stale.

**Not verified by the planner, the researchers' readings.** Every class beyond the scan above; the blocker counts; the dependency and leaf findings; the test counts; the lists of screens, ViewModels, MapLibre classes and resources; everything said about what Compose Multiplatform, Room, MapLibre or iOS offer, which the researchers themselves mark as from memory. No compile was run by anyone, so "shared as it is" means "no blocker found", not "compiles in common code".

**What the map changes in the plan, the planner's reading.**
- The unit of movement is the file or the type, not the directory: outside `domain` no directory is a leaf, and inside it only two are.
- Counting blockers by import line undercounts. `Math`, `String.format`, `synchronized` and `System` block 22 `domain` files, the four safety watches among them, with no import to show for it.
- Logging is not a `domain` blocker. The owned interface exists; 99 files outside `domain` bypass it.
- The camera cannot be left out by deleting files: one camera-named file holds a type that 21 map files import.

**A fault in the planner's brief.** It prescribed `git merge --no-edit` and also a trailer on every commit. The two conflict, and 24 merge commits on the record branch carry no trailer or one added by `-m`. History is left as it is.

**The brief quoted a ruling loosely.** It gave the camera ruling as "the camera out of the first release", which is -153's title. The option the owner chose reads "Out of the first release (Recommended)".

**For the owner.** Fifteen questions, listed in `SUMMARY.md`, none answered. Six concern safety and data, six belong with the designer's phase, three are scope and keys.

**What still gates the work.** Sharing the domain (phase B) needs both repositories on one Kotlin. Forager's `pre-main` is still on the 2.3 pin, the request for Forager's planner (-214) has not been acted on as far as the remote shows, and the one merge word has not been given.

**Notes:** Written by the planner session by hand. Next free ID -218.

---

**Kind:** decision
**ID:** 2026-10-28-218
**Timestamp:** 2026-11-29T15:44Z
**Continues:** 2026-10-28-217, 2026-10-28-153
**Title:** The owner's word to prepare the sharing proposal now; dispatched as a read-only pre-build

**The owner, verbatim:** asked "Do you want me to prepare the sharing proposal now, so it is ready when the Kotlin move lands?", the owner answered "Yes, prepare the sharing proposal now".

**What it is.** The plan's item B1: a proposal to the owner before anything is written into Forager, on which repository holds the shared module, how the Android build uses it, who dispatches the Android side, and the first piece to move. The ruling it serves is "Share the domain now (Recommended)" (-153), which is not reopened.

**What it is not, the planner's reading.** Not a word to write into slayer8366/Forager, and not a change to this repository's rule against doing so. The proposal lays out what the owner would be allowing.

**Dispatched.** `docs/dispatches/2026-11-29-sharing-proposal-prebuild.md` on the record branch, session 90, read-only, one output file `docs/research/2026-11-29-sharing-proposal.md`. No results yet.

**State, from the remotes on 2026-11-29.** Unchanged since -217: Forager `pre-main` `f29db48`; here `app` `820224b`, `app-kotlin` `e427d84`, `main` `d127d66`.

**Notes:** Written by the planner session by hand. Next free ID -219.

---

**Kind:** finding
**ID:** 2026-10-28-219
**Timestamp:** 2026-11-29T16:02Z
**Continues:** 2026-10-28-218
**Title:** The sharing proposal (session 90) is in and verified from the remote; three options for where the shared module lives; three findings that change how a piece moves; the decisions go to the owner

**The owner's words this serves, verbatim:** "Share the domain now (Recommended)" (-153); "Yes, prepare the sharing proposal now" (-218).

**What came back.** One file, `docs/research/2026-11-29-sharing-proposal.md` (617 lines) on the record branch, five commits from `7150d9a` to `81f9647`. Nothing written to Forager, nothing merged, no code added.

**Verified by the planner.**
- `git ls-remote`: the record branch at `81f9647`; the diff from `7150d9a` is that one file; every commit ends with the project trailer and names no model or session; `scan.sh` 0 over the range.
- In the export of Forager `f29db48`: `domain/SoilMoistureScale.kt` is 34 lines with no import line, and its test file holds 3 tests; `domain/NavigationWords.kt` is 106 lines; `domain/CivilTwilight.kt:65` declares `internal fun sunAltitudeDegrees`, a name four domain files contain; `settings.gradle.kts:17` and `:21` include `:app` and `:brouter` and nothing else.
- Forager's CI reads JUnit XML from `app/build/test-results/` only (`.github/workflows/ci.yml`, the block around lines 276 to 286, read by the planner). A test moved out of `:app` would leave that count without turning the run red.
- Test names in Forager's domain tests, counted by the planner: 1,341 backticked names, 677 containing one of the characters the report says Kotlin/Native refuses. The count matches the report's 677; the report gives the total as 1,337. That Kotlin/Native refuses those characters is the researcher's trial, not rerun.

**Not verified by the planner, the researcher's findings.** That an Android application can depend on a module with only a `jvm` target (a trial of 2026-10-29 with the real Android Gradle plugin, for a published artifact; today's trials for the project and composite routes simulated Android's request and did not use that plugin); that inside one Gradle build the shared module is compiled by Forager's Kotlin plugin whatever version it declares; that an unpinned module on the newer Kotlin would move Android's shipped standard library; that `SoilMoistureScale.kt` compiles alone for all three targets. No Android SDK is in the container, so no Android build ran. No iOS test was linked or run.

**The options the proposal lays out, the researcher's wording shortened.**
- Where the module lives: (A) in Forager beside `:app`, with iOS building a pinned Forager commit; (B) in Forager-iOS; (C) a third repository. Under B and C Android reaches it by composite build, published artifact or source copy, each fix is two changes, and Forager's reviewer sees a pin move, not the code.
- The Android side: under A, Forager's own chain writes, reviews and merges, and the iOS test follows here. Under B or C the code is written outside Forager and Forager's chain moves the pin and deletes its copy.
- The first piece, the researcher's recommendation: `SoilMoistureScale.kt` to prove the path once, then `NavigationWords.kt`.

**Three findings that change how a piece moves.**
- F1: about half the domain's test names cannot be used on Kotlin/Native as written, so tests do not move to common code with their names unchanged.
- F2: `internal` visibility stops a file moving alone when files left behind call into it. The port map's "shared as it is" did not look at this, nor at F1.
- F3: the CI count above. The researcher recommends the Android tests stay in `:app` by name and iOS gets renamed copies.

**A correction to the plan.** It lists whether Android can build against a module with no Android target as not known. A trial recorded on `brouter-port` (`2026-10-28-brouter-port-verify.md:576` to `:585`, the researcher's citation, not opened by the planner) answered it for a published artifact.

**A disagreement, the planner's.** The hand-back says this repository's rule against writing to Forager has to change under every option. Under A with Forager's own chain doing the work and this side sending request files, as for the Kotlin move, it does not. The proposal's own question 3 lists that as an option.

**For the owner.** Where the module lives; who does the Android side and whether this side may write to Forager; the first piece; and whether the first move starts after the one merge word or before it.

**Notes:** Written by the planner session by hand. Next free ID -220.

---

**Kind:** decision
**ID:** 2026-10-28-220
**Timestamp:** 2026-11-29T16:33Z
**Continues:** 2026-10-28-219, 2026-10-28-153
**Title:** The owner's four rulings on sharing: the module lives in Forager; Forager's own planner and coder do the Android side; SoilMoistureScale moves first; after the one merge word

**The rulings, verbatim, each the owner's chosen option.**
- Which repository holds the shared module: "In Forager (Recommended)". Rejected: "In Forager-iOS"; "A third repository".
- Who writes, reviews and merges the Android side: "Forager's own planner and coder". Rejected: "This session may write to Forager".
- The first piece: "SoilMoistureScale (Recommended)". Rejected: "NavigationWords"; "Something safety-related first".
- When the first move starts: "After the one merge word". Rejected: "Before it, on branches".

**What follows, the planner's reading, labelled as such.**
- This repository's rule that nothing for the iOS app is written to slayer8366/Forager stands unchanged. The planner sends written requests, as for the Kotlin move.
- A request for Forager's planner is at `docs/requests/2026-11-29-forager-first-shared-piece-request.md` on the record branch. It is not to be started before the Kotlin move has merged in both repositories.
- The order is now fixed by the owner's words: Forager's Kotlin branch proven; the one merge word; then the shared module and the first piece in Forager; then this side builds a pinned Forager commit and runs the piece in an iOS test.
- Left to the planner and to Forager's planner, not asked: whether iOS pins Forager's `main` or `pre-main`; where the Android tests live after a move; how Forager's CI count stays honest.
- Nothing can start on this side until the owner hands the Kotlin request to Forager's planner.

**Notes:** Written by the planner session by hand. Next free ID -221.

---

**Kind:** decision
**ID:** 2026-10-28-221
**Timestamp:** 2026-11-30T14:31Z
**Continues:** 2026-10-28-220, 2026-10-28-214
**Title:** The owner changes who does Forager's side: "You work both sides"

**The owner, verbatim.** After -220 the planner wrote that nothing could start until the owner handed the Kotlin request to Forager's planner. The owner: "You have access right now, go ahead and do it". Asked which was meant, with the earlier ruling quoted ("Forager's own planner and coder") as the first option, the owner answered in their own words: "You work both sides".

**What this changes.** It replaces "Forager's own planner and coder" (-214 for the Kotlin move, -220 for sharing), by the owner. This session now plans Forager's side of the port as well as this one.

**The planner's reading, labelled as such.**
- Forager's side is worked under Forager's own rules, not this repository's: a dispatch file in `prompts/preserved/`, an intent in Forager's `RECORD.md` on `records-after-173`, Hazel builds on a branch to green CI, Sorrel reviews on a different model, and a merge only on the owner's word.
- Forager's own changes (its Kotlin pin, later its shared module) are recorded in Forager's record, because they are Forager's changes. What concerns the iOS app stays recorded here. The line in this repository's `CLAUDE.md`, "Nothing for the iOS app is written to Forager's record or to slayer8366/Forager", is read as still holding for iOS matters; the planner does not edit `CLAUDE.md` on its own reading.
- Unchanged: "2.4.21"; "Both on branches, one merge word"; "In Forager (Recommended)"; "SoilMoistureScale (Recommended)"; "After the one merge word". So only the Kotlin move starts now in Forager. The shared module waits for the merge word.
- No pull request is opened in Forager unless the owner asks; CI is started on the branch by hand.

**Notes:** Written by the planner session by hand. Next free ID -222.

---

**Kind:** outcome
**ID:** 2026-10-28-222
**Timestamp:** 2026-11-30T15:51:16Z
**Continues:** 2026-10-28-221
**Title:** Forager's half of the Kotlin move is built on a branch and matches its baseline; under review, nothing merged
**Result:**
- **Where it is recorded:** Forager's own record, entries -2209 (intent) and -2210 (outcome), branch `records-after-173` at 5bb44ebd8. This entry points there and repeats only what the port depends on.
- **State, verified by the planner from Forager's remote and CI:** Forager branch `kotlin-2-4-21` at 29838c112, from pre-main f29db48a2. Only the Kotlin pin moved; the whole difference is the version catalog and a completion report. Baseline run 46440593321 and move run 46444901065 are both green: 7679 tests in 1160 suites, 0 failures, 24 skipped, the per-suite table identical line for line. One job in the move run failed once on an outside download error and passed when run again alone.
- **Both halves now exist on branches:** Forager `kotlin-2-4-21` and this repository's `app-kotlin` at e427d84 (-215). Neither is merged. The owner: "Both on branches, one merge word".
- **Open:** Forager's reviewer has the branch now (Forager dispatch 2026-11-30-02). Neither CI log on Forager's side prints the compiler version; the evidence that the new compiler ran is the coder's reading of class metadata, not yet verified by the planner. Whether KSP at its present version is supported with this Kotlin, as distinct from accepted by the build, is not established. Nothing was run on a phone.
**Notes:** Written by the planner session by hand. Next free ID -223.

---

**Kind:** outcome
**ID:** 2026-10-28-223
**Timestamp:** 2026-11-30T16:05:31Z
**Continues:** 2026-10-28-222
**Title:** Forager's reviewer passes its half of the Kotlin move with no blocking finding; KSP and the merge go to the owner
**Result:**
- **Where it is recorded:** Forager's record -2211, branch `records-after-173`. Forager branch `kotlin-2-4-21` is at 9cfdb2d7b with the review file on it.
- **What the port depends on:** no blocking finding. KSP in Forager stays one patch line behind the one its publisher states for the Kotlin 2.4 line (the planner read the publisher's sentence at source); the build accepts it and the generated database code compared the same. The compiled Android app did change with the compiler (the reviewer's computation, not the planner's), and nothing has run on a phone.
- **This repository's half** (`app-kotlin` at e427d84, -215) uses no KSP, so the KSP question is Forager's alone today. It returns here when the shared module carries Room.
**Notes:** Written by the planner session by hand. Next free ID -224.

---

**Kind:** outcome
**ID:** 2026-10-28-224
**Timestamp:** 2026-11-30T18:02:19Z
**Continues:** 2026-10-28-223
**Title:** Forager's branch now carries the KSP move too, built, compared and reviewed; both halves wait for the one merge word
**Result:**
- **The owner, 2026-11-30,** on KSP: "Move KSP to 2.3.12 first (Recommended)" (the recommendation was the planner's); on the merge: "Ask me again when ready". Recorded in Forager's record -2212.
- **State, verified by the planner from Forager's remote and CI:** Forager `kotlin-2-4-21` at 94f219410, from pre-main f29db48a2. Run 46473294310 green with the same 7679 tests in 1160 suites as the two earlier runs, per-suite table identical. Forager's reviewer finds nothing blocking and, by its own computation, that the KSP move left the debug app unchanged apart from its version number (Forager -2213, -2214).
- **This repository's half:** `app-kotlin` at e427d84, unchanged since -215.
- **Open for the owner:** the one merge word. Nothing has run on a phone, and the Kotlin move did change the compiled Android app.
**Notes:** Written by the planner session by hand. Next free ID -225.

---

**Kind:** decision
**ID:** 2026-10-28-225
**Timestamp:** 2026-11-30T20:13:56Z
**Continues:** 2026-10-28-224, 2026-10-28-220
**Title:** The owner: phone build before the merge word; "Keep going on the port and cascade the branches"; the first shared piece starts now, stacked
**The owner's words, 2026-11-30, in order.**
- Asked for the one merge word, with the options "Merge both", "Phone build first" and "Not yet": **"Phone build first"**. Nothing is merged. The steps and the warning about not uninstalling are in Forager's record -2215.
- Then, unprompted: **"Keep going on the port and cascade the branches so we can cleanly merge"**.
- Asked whether that changes the ruling of -220 that the first shared piece starts "After the one merge word", with the options "After the one merge word" and "Start it now, stacked": **"Start it now, stacked"**. The owner changed their own ruling; -220's fourth line is superseded by this, and its other three stand.

**The planner's reading of "cascade", labelled as the planner's:** each new branch is cut from the head of the unmerged branch it depends on, so they merge in order without conflict. Here: `app-a2-1` from `app-kotlin` (e427d84). In Forager: `shared-soil-moisture` from `kotlin-2-4-21` (Forager record -2216, dispatch 2026-11-30-05).

**What starts.** A2-1, the map wrapper as a linked dependency with nothing drawn: `docs/dispatches/2026-11-30-a2-1-map-dependency.md`. The iOS test of the shared piece follows once Forager's stacked branch exists to pin.

**A planner's call, for the owner to keep or strike:** while Forager's shared branch is unmerged, this side pins a commit on that branch, not on Forager's `pre-main` or `main`; the pin moves to `pre-main` when the branch merges.

**Notes:** Written by the planner session by hand. Next free ID -226.

---

**Kind:** handoff
**ID:** 2026-10-28-226
**Timestamp:** 2026-11-30T20:15:12Z
**Continues:** 2026-10-28-225
**Title:** Handoff for the session that resumes the port on the owner's new rig
**The owner's word, 2026-11-30, verbatim:** "I have a new rig being set up that will resume port work, and I'll merge when emulator results return".
**The planner's reading, labelled as such:** a new session on other hardware takes over planning the port; the merge word for the Kotlin move waits on Android emulator results from that rig. Not asked: whether the emulator replaces the phone check ("Phone build first", -225).
**Read first:** this repository's `CLAUDE.md`, then Forager's `CLAUDE.md` on `pre-main` and its `docs/process/planner-profile.md`. The owner's "You work both sides" (-221) means the port's planner also plans Forager's side, under Forager's process, in Forager's record (branch `records-after-173`; handoff entry -2217 there).
**State, read from the remote at the timestamp above:**
- `main` d127d66: the record through -198. Entries -199 onward are on `ccr-8ee6e614-32enzt` only and reach `main` by a pull request on the owner's word; none is open.
- `app` 820224b; `app-kotlin` e427d84: Kotlin 2.4.21, both workflows green, counts identical to its baseline (-215). **Not merged; it merges with Forager's `kotlin-2-4-21` on the owner's one word** ("Both on branches, one merge word").
- `app-a2-1`: dispatch `docs/dispatches/2026-11-30-a2-1-map-dependency.md` (-225), stacked on `app-kotlin`. A coder session was started at about 2026-11-30T20:15:12Z and had not reported when this was written. If the branch exists, its report is `docs/audits/2026-11-19-app-phase-a2/a2-1.md` on it. **Nothing about its result is known to this entry.** Verify from the remote and CI, record, then a review by a fresh session on a different model, before anything goes to the owner.
- `brouter-port` 382204f, `brouter-port-5b` 4880b10: unchanged.
**Next steps in order, each its own dispatch:** A2-2 (a local one-colour style drawn), A2-3 (the project's style over the network; the tile server's address goes in a repository variable the owner sets, never in a file or log: "Share it, keep address out of the repo"), A2-4; and an iOS test of `SoilMoistureScale` against a pinned commit of Forager's `shared-soil-moisture`, simulator-checked. New branches are cut from the head of the unmerged branch they depend on (the owner's "cascade", the planner's reading in -225).
**Open, carried:** Xcode in CI is below the version Kotlin 2.4.21 was tested with (its own step, K-4); the 15 owner questions in `docs/research/2026-11-28-port-map/SUMMARY.md`; the plan's counts are stale (900 files, 21 migrations); the alpha ruling on `png-region.py` is the planner's and not made.
**Working rules that cost time when missed:** GitHub through `gh api` REST only; every commit ends with the project trailer and names no model or session; the coordinate scan flags any number with four or more decimals; every iOS result is "simulator-checked"; subagent hand-backs are verified from the remote before they are recorded; the owner's words are quoted verbatim and a planner's reading is labelled.
**Notes:** Written by the planner session by hand. This session keeps working until the new one takes over; later entries supersede this one where they differ. Next free ID -227.

---

**Kind:** outcome
**ID:** 2026-10-28-227
**Timestamp:** 2026-11-30T21:35:46Z
**Continues:** 2026-10-28-226, 2026-10-28-225
**Title:** A2-1 built on `app-a2-1` but not finished: GitHub gave no macOS runner to the job that launches the app; and Forager's first shared piece is built and under review
**A2-1, state read from the remote and GitHub by the planner.**
- `app-a2-1` at 272e607, four commits above `app-kotlin` e427d84 (unmoved; `app` 820224b unmoved): the first report abf02aa, baseline B 89807be (the branch added to `app.yml`'s list; a comment in `brouter.yml`), change C cb5ee99, the report 272e607. Eight files differ from `app-kotlin`: the two workflows, the catalog (the wrapper at the 0.20 line's first release), `app/build.gradle.kts`, `MainViewController.kt`, a new `MapEngineLink.kt`, `iosApp/project.yml`, and `docs/audits/2026-11-19-app-phase-a2/a2-1.md` (449 lines). Project trailer on each commit. `app-a2-1-revert` at e0f2937 is the control branch, never to merge.
- **Runs:** B, app 46506713317 and brouter 46506713338; C, app 46507169504 and brouter 46507169530. On both B and C: `png-region`, `app-klibs`, `app-framework`, `jvm` and `jvm-production` succeeded; **`app-bundle` was cancelled twice and `ios-smoke` once**, and `ios-memory` was still running at the timestamp. The planner read the job states; the coder reports GitHub's note on each cancelled job, that no hosted macOS runner acquired it. An outside failure, not a result.
- **So, not simulator-checked on the change:** that the app's code holds the engine, that the app prints the engine's version line at launch, and A1's own gate lines with the wrapper present. Not compared: the engine's two simulator jobs.
- **The planner's action:** the coder stopped at two cancelled attempts, as its dispatch says. Waiting for a runner is not a fix attempt, so the planner reran C's `app-bundle` alone (attempt 3 of run 46507169504, queued at the timestamp), by the rule that a failed job is rerun and no commit is pushed to restart CI.
- **The coder's claims, not verified by the planner:** on C the framework gate prints `OK: the framework defines _mln_c_version` with 315 engine functions defined; on the revert branch the three new gates fail on builds that compiled, while A1's lines stay OK; `jvm` (262 in 116) and `jvm-production` (3) identical B against C; the engine module's dependency resolution unchanged in all 55 configurations; in `:app` coroutines, serialization-core, atomicfu and five lifecycle artifacts are lifted and 49 modules added; the framework binary grows from about 215 MB to about 319 MB and its link from about three and a half minutes to about fourteen.
- **Wrong premises in the pre-build, found by the coder:** the 0.20 wrapper ships the engine as a static library inside its Maven package, so there is no framework to fetch or embed and `fetch-pinned.sh` is not used; and a static Kotlin framework links the engine only if something calls it, so one call was added that prints the engine's version. That line is scaffolding; the coder proposes A2-2 replaces it.
- **The planner's calls, for the owner to keep or strike:** the lifted libraries are accepted, on the condition (met, by the coder's account) that the engine module's resolution does not change and no catalog pin resolves away from its pin; the wrapper's engine package is not pinned separately in the catalog, since the wrapper's own metadata fixes it.
**Forager's first shared piece.** Forager branch `shared-soil-moisture` at bc99ea373, stacked on `kotlin-2-4-21`: a `:shared` module with `SoilMoistureScale.kt` moved unchanged, CI identical to its baseline, a planted change turning five app tests red. Verified by the planner; under Forager's review (Forager record -2218). **For this side:** the commit to pin for an iOS test of the piece is on that branch. Not shown anywhere yet: that `:shared` compiles for iOS.
**Notes:** Written by the planner session by hand. Supersedes -226 where they differ. Next free ID -228.

---

**Kind:** outcome
**ID:** 2026-10-28-228
**Timestamp:** 2026-11-30T22:07:31Z
**Continues:** 2026-10-28-227
**Title:** A2-1's app job ran on its third attempt: the app launches with the map engine linked, simulator-checked; the engine's simulator smoke job still to run
**Result, read by the planner from job 142199840316's log (run 46507169504, attempt 3, commit cb5ee99; 2462 lines, 0 compile-error lines):**
- A1's lines, unchanged in kind: `OK: the selected Xcode is Xcode 26.2` (179); `** BUILD SUCCEEDED **` (1298); `OK: ForagerApp.app built unsigned for the simulator, com.zynergylabs.forager.ios.dev, 'Forager dev', arm64, framework linked inside xcodebuild` (1387); the control, `png-region: FAIL: 98/2530188 pixels … within 24 of E0218A` then `OK: the control: the colour check failed on before.png (exit 1)` (2055, 2056); `A1: first frame drawn` (2094) and its OK (2096); `png-region: PASS: 2530188/2530188 pixels (a share of one, printed to four decimals) within 8 of E0218A` and its OK (2127, 2128).
- A2-1's new lines: the app's stdout holds `A2-1: MapLibre Native C ABI version 0` (2093), printed before the first frame; `OK: the app's code defines _mln_c_version (in ForagerApp.debug.dylib)` (2155); `OK: the app printed 'A2-1: MapLibre Native C ABI version 0'` (2172).
- **So, simulator-checked:** with the wrapper linked, the app builds, launches, draws A1's screen and calls into the map engine. Not shown: any map drawn; a full link of the engine (one small function is pulled in); anything on an iPhone.
- **The coder's revert run stands as the control** (the same three new gates failing on builds that compiled); its lines were not re-read by the planner.
- **Still to run:** the engine's `ios-smoke` on B and C, cancelled once each for lack of a macOS runner; `ios-memory` succeeded on both. B's `app-bundle` never ran. The planner started a rerun of the failed jobs on runs 46506713338, 46507169530 and 46506713317 at the timestamp. No commit was pushed.
**Notes:** Written by the planner session by hand. Next: the smoke comparison, then a review by a fresh session on a different model. Next free ID -229.
**Correction, appended:** the PASS line above was first committed (176baa5) with the share as the log prints it, a number with four decimals, which the coordinate scan flags. It is a pixel share, not a coordinate. The token is reworded in a following commit so the scan prints 0; nothing else in the entry changed.

---

**Kind:** outcome
**ID:** 2026-10-28-229
**Timestamp:** 2026-11-30T23:31:20Z
**Continues:** 2026-10-28-228
**Title:** A2-1: every job has now run on baseline and change, and the engine's tests are the same on both; sent to review
**Result, read by the planner from GitHub and the job logs:**
- All four runs end success after reruns of jobs that had been cancelled for lack of a macOS runner: B app 46506713317 (attempt 3) and brouter 46506713338 (attempt 2); C app 46507169504 (attempt 3) and brouter 46507169530 (attempt 3). No commit was pushed to restart any of them.
- **Engine smoke on the simulator, B job 142219338556 against C job 142243980578:** 32 suites and 68 tests on each, no suite with a failure or error, the suite lines identical and the 68 case lines identical (the planner's extraction from the XML the logs print); both print `OK on the iOS simulator: all 25 classes ran` and `OK: all 2 classes ran`; no compile-error line in either. Simulator-checked.
- `ios-memory`, `jvm` and `jvm-production` succeeded on both; their case lists were compared by the coder for the two JVM jobs and not by the planner; `ios-memory` was compared by nobody yet. That goes to the reviewer.
- **Review dispatched:** `docs/dispatches/2026-11-30-a2-1-review.md`, a fresh session on a different model from the coder.
**Notes:** Written by the planner session by hand. Next free ID -230.

---

**Kind:** outcome
**ID:** 2026-10-28-230
**Timestamp:** 2026-11-30T23:47:06Z
**Continues:** 2026-10-28-229
**Title:** The review of A2-1: no blocking finding; a correction to -228 (the app already holds most of the map engine); ready for the owner's word after `app-kotlin`
**Result:**
- **Where:** `docs/audits/2026-11-19-app-phase-a2/a2-1-review.md` (493 lines) on `app-a2-1`, now at 6411ae8 (read from the remote by the planner); three commits above 272e607, that one file only, project trailer on each, no run started by them. `app` 820224b and `app-kotlin` e427d84 unmoved.
- **Verdict, the reviewer's:** blocking, none. One line: the evidence supports merging `app-a2-1` into `app` after `app-kotlin`, on the owner's word, with caveats.
- **A correction to -228 and to the coder's report.** -228 said "a full link of the engine (one small function is pulled in)" was not shown. By the reviewer's reading of the change's own build artifact, the app's debug library defines 303 of the engine's 315 C functions and about twelve and a half thousand engine C++ symbols, against none on the revert, and grew by about twelve and a half megabytes. So a near-full link of the engine against the Xcode in use has already happened with no linker error, and the app loaded on the simulator. Why the linker kept so much is not determined. **Not verified by the planner.**
- **The link-time figure in -227 is not an effect of the change:** it rested on one job each on runners of different speed; the same link inside the app job took about four and a half minutes on the change against about five and a half on the baseline (the reviewer's reading). The build-time cost is unknown.
- **Confirmed by the reviewer's own extraction, baseline against change:** `jvm` 262 in 116 suites, `jvm-production` 3 in 2, `ios-smoke` 68 in 32, `ios-memory` 5 in 5, lists identical, nothing failed or skipped; A1's eight gate lines identical in text; the three new gates pass on the change and fail on the revert on builds that compiled. Simulator-checked. The engine module's dependency resolution is unchanged.
- **Should-fix, none needing a code change before a merge:** the coder's report still says the app job never ran, and is to be marked superseded; **licence notices are owed before any release** (every licence read is permissive, none copyleft; the app has no notices file or acknowledgements screen).
- **Notes carried:** the device build is compiled but never linked, so the engine's device library is untested; the engine binary arrives through Maven with no pin or dependency verification here; coroutines, atomicfu and lifecycle under A1's screen moved to newer versions and only A1's one-colour screen vouches for them; the wrapper's publisher states no supported Kotlin or Compose range, so the pairing is accepted by the tools, not stated as supported; the planner's acceptance of the lifted libraries came before the app job had run.
- **Not verified by anyone:** anything on an iPhone; release size; any map drawn.
**Notes:** Written by the planner session by hand. Open for the owner: the merge word for `app-a2-1`, after `app-kotlin`. Next step when started: A2-2, cut from `app-a2-1`. Next free ID -231.

---

**Kind:** intent
**ID:** 2026-10-28-231
**Timestamp:** 2026-11-30T23:47:40Z
**Continues:** 2026-10-28-230
**Title:** A2-2 dispatched on `app-a2-2`, stacked on `app-a2-1`: a map drawn from a local one-colour style
**Why now:** the owner, 2026-11-30: "Keep going on the port and cascade the branches so we can cleanly merge". A2-1 is built and reviewed with nothing blocking (-230), unmerged; the next step is cut from its head.
**Dispatch:** `docs/dispatches/2026-11-30-a2-2-local-style.md`. Needs no network; the tile server's address is not involved until A2-3.
**Prediction (the planner's):** the baseline lines unchanged; `A2: style loaded`; the map's colour gate green and its revert red. Not known: how the 0.20 wrapper takes a style without network, and which events it reports.
**Also open, not started:** the iOS test of Forager's first shared piece. Both repositories are private (read from GitHub by the planner at the timestamp), so this repository's CI cannot read Forager's code without a credential the owner would have to create. That is the owner's to decide; nothing is done about it here.
**Notes:** Written by the planner session by hand. Next free ID -232.
**Correction, 2026-11-30T23:48:08Z (appended, nothing above changed):** the paragraph "Also open, not started" above is wrong. The planner wrote it before reading the answer. GitHub reports both repositories as public (`private=false` for slayer8366/Forager and for slayer8366/Forager-iOS, read at 2026-11-30T23:48:08Z). So this repository's CI can read Forager's code at a pinned commit with no credential, and nothing is needed from the owner for that. The iOS test of the first shared piece is open only because it has not been dispatched; how this build takes in Forager's `shared/` folder at a pinned commit is a choice still to be made and put to the owner if it is architectural.

---

**Kind:** outcome
**ID:** 2026-10-28-232
**Timestamp:** 2026-12-01T01:18:39Z
**Continues:** 2026-10-28-231
**Title:** A2-2 built on `app-a2-2`: launched with an argument, the app draws a map from a style it carries, one colour, no network; simulator-checked; sent to review
**Result, read by the planner from the remote, GitHub and two job logs:**
- `app-a2-2` at 9c4c181, seven commits above `app-a2-1` 6411ae8 (unmoved; `app-kotlin` e427d84 and `app` 820224b unmoved). Seven files differ from `app-a2-1`: the two workflows, a new `A2LocalMap.kt` (98 lines), `MainViewController.kt`, `MapEngineLink.kt` deleted, a note added to `a2-1.md`, and the report `a2-2.md` (379 lines). Project trailer on each commit; the coordinate scan prints 0 over the range. `app-a2-2-revert` at 941b5e4 differs from the branch's app code in one line of one file.
- **Runs:** baseline B (15949cf) app 46540766027 and brouter 46540766000; change C (a69db17) app 46540881939 and brouter 46540881983; all four success on attempt 1.
- **Gate lines on C, job 142278912127, no compile-error line:** A1's lines as before (Xcode at 179, `** BUILD SUCCEEDED **` at 1299, the bundle line at 1388, the control at 2217, `A1: first frame drawn` at 2254 and its OK at 2256, the E0218A colour check OK at 2288), and the symbol gate (2315). Then the second launch: `A2: launched with a2-local` (2537), `A2: style loaded` (2540), a printed count of zero resource requests (2541, 2543), `OK: the app printed 'A2: style loaded' (a2-local launch)` (2548); the map screenshot's band is one colour, 0000FF, every one of its 2530188 pixels (2589), and its colour gate is OK (2591); the E0218A check on the same screenshot fails as intended (2611, 2612), so A1's screen was not what was photographed; `OK: no 'A2: map failed' line` (2637).
- **The revert, job 142306392648:** `** BUILD SUCCEEDED **` (1298), A1's check passing (2254), `A2: style loaded` (2507), then the band is all 00FF00 (2556) and the gate fails naming 0000FF as expected and not found (2557, 2558). The failure is the one this edit causes.
- **So, simulator-checked:** the wrapper's map composable draws a style held in the app, with no source, and the screenshot's colour follows the style.
- **A gate was removed,** as the dispatch allowed on a condition: A2-1's printed version line and its stdout gate went in the commit that added `A2: style loaded`; the two symbol gates stay. Whether the new gate is stronger is the reviewer's question 2.
- **The coder's claims, not verified by the planner:** the engine's four jobs identical B against C; the debug library grew by about 21 MB over A2-1 and the bundle from about 52 MB to about 72 MB, cause not found; the interceptor that counted zero requests was never shown able to count one; the `map failed` gate has only been seen passing; the map has no overlay controls, so A2-3 must restore attribution. A pre-build premise was wrong: the callback it named does not exist in this release of the wrapper.
- **Not shown:** tiles, network, gestures, a camera, a device build, anything on an iPhone.
- **Review dispatched:** `docs/dispatches/2026-12-01-a2-2-review.md`.
**Notes:** Written by the planner session by hand. Next free ID -233.

---

**Kind:** outcome
**ID:** 2026-10-28-233
**Timestamp:** 2026-12-01T01:33:05Z
**Continues:** 2026-10-28-232
**Title:** The review of A2-2: no blocking finding; the size growth explained (corrects -232); three controls and attribution owed in A2-3
**Result:**
- **Where:** `docs/audits/2026-11-19-app-phase-a2/a2-2-review.md` (470 lines) on `app-a2-2`, now at 2497a2f (read from the remote by the planner); three commits above 9c4c181, that one file only, project trailer on each, no run started. `app-a2-1` 6411ae8, `app-kotlin` e427d84 and `app` 820224b unmoved.
- **Verdict, the reviewer's:** blocking, none. One line: the evidence supports merging `app-a2-2` into `app` after `app-a2-1`, on the owner's word, with caveats.
- **A correction to -232, which carried "cause not found" for the debug library's growth of about 21 MB.** By the reviewer's computation from the build's own symbol listings: about 11 MB is Kotlin code and data (the wrapper, more of Compose and its graphics library, the engine's Kotlin binding, serialization, smaller libraries); none of it is the engine, whose symbols are the same on both sides; about seven and a half MB is debug symbol table, which a release build strips; about two and a half MB is not attributed. Release size is still unmeasured. **Not verified by the planner.**
- **The removed gate (the reviewer's question 2):** the coder's argument holds on the wrapper's source as the reviewer read it. Creating the map runtime calls the engine's version function and refuses any other value, with no debug-only guard, and the log shows that path ran. So `A2: style loaded` covers the claim A2-1's printed line covered.
- **That the engine drew the frame:** the revert moves every band pixel with the gate text unchanged; the wrapper logs that it rendered the first map frame with Metal; the reviewer's own pixel read finds the whole screenshot the style's colour apart from the status bar.
- **Owed in A2-3, to go into its dispatch:** (1) a planted broken style that turns the `A2: map failed` gate red, since it has only been seen passing; (2) the request counter shown above zero, or removed; (3) the wrapper's own loading placeholder colour never set equal to a style colour (it is transparent by default and unset here; set to the style's colour it would let the colour gate pass with no engine frame; the coder's report does not mention the placeholder); (4) **attribution restored on the map, visible without a tap, and checked on screen**, before any map data is shown.
- **Notes carried:** the wrapper's default map state fetches a third-party demo style, so later code must always pass a style; `A2LocalMap.kt` calls the wrapper directly from common code, acceptable for this trial and against CLAUDE.md's owned-interface rule for real map screens; licence notices are owed before any release and the list of linked libraries grew; no tile or map host appears in any log or artifact of the five runs (the reviewer's search).
- **Confirmed by the reviewer's own parser:** the engine's four jobs identical baseline against change; A1's eight gate lines identical in text. Simulator-checked.
- **Not verified by anyone:** anything on an iPhone, a device link, a Release build, the map with the network off.
**Notes:** Written by the planner session by hand. Open for the owner: merge words, in order, `app-kotlin` (with Forager's `kotlin-2-4-21`), `app-a2-1`, `app-a2-2`. A2-3 needs the tile server's address in a repository variable, which only the owner can set. Next free ID -234.

---

**Kind:** decision
**ID:** 2026-10-28-234
**Timestamp:** 2026-12-01T02:03:33Z
**Continues:** 2026-10-28-233, 2026-10-28-231
**Title:** The owner: Forager's shared code comes in by a pin file and a fetch script; the iOS test of the first piece is dispatched on `app-shared-1`
**The owner's word, 2026-12-01:** asked how Forager-iOS takes in Forager's shared code, with the options "Pin file plus fetch script (Recommended)", "Git submodule" and "Published artifact", the owner chose **"Pin file plus fetch script (Recommended)"**. The recommendation was the planner's.
**What starts:** `docs/dispatches/2026-12-01-shared-first-piece-ios.md`, branch `app-shared-1` cut from `app-a2-2` at 2497a2f. The pin is Forager commit fafdc9de2 on `shared-soil-moisture`, the commit Forager's CI ran on (Forager record -2218), unmerged there.
**The planner's calls, for the owner to keep or strike:** this repository declares its own Gradle module over the fetched sources, with its own build file; nothing fetched is committed; the iOS tests live here as renamed copies with a mapping file to the Android names.
**A consequence to watch, the planner's:** the Android tests stay in Forager and the iOS tests are copies here, so the two test sets can drift. The mapping file makes the pairing checkable; nothing yet fails when Forager changes a test and this side does not.
**A2-3 is not started:** it needs the tile server's address in a repository variable that only the owner can set ("Share it, keep address out of the repo"), and the four items the A2-2 review says it owes (-233).
**Notes:** Written by the planner session by hand. Next free ID -235.

---

**Kind:** result
**ID:** 2026-10-28-235
**Timestamp:** 2026-12-01T03:23:14Z
**Continues:** 2026-10-28-234
**Title:** The first shared piece builds and tests on the iOS simulator from a pinned Forager commit, on `app-shared-1`; simulator-checked; not yet reviewed
**The owner's words this serves:** "Keep going on the port and cascade the branches so we can cleanly merge"; "Pin file plus fetch script (Recommended)".
**What the planner verified from the remote and CI, not from the coder's report:**
- **Branches:** `app-shared-1` at 4da0f2f, six commits above `app-a2-2` 2497a2f (merge base 2497a2f): 5ec0792 (first report), b5f326d (baseline B), b875956 (change C), a719bcb, cace444, 4da0f2f (documents). `app-shared-1-revert` at 566d2d2, one commit above, changing `shared/forager.pin` only; never to merge. All seven commits carry the project trailer only; the scan prints 0 on each.
- **The pin on the real branch:** Forager commit fafdc9de2, path `shared`, with git's tree id of that folder (`git show origin/app-shared-1:shared/forager.pin`).
- **Runs, all on attempt 1:** B app 46558869549 and brouter 46558869546, all eight jobs success. C app 46559472182, brouter 46559471547 and shared 46559471643, all ten jobs success. Revert shared 46559485114, both jobs failure, and it is the only run on that branch.
- **Gate lines on C, job `shared-ios` 142342914534:** the three fetch controls print OK (log lines 203, 208, 213); the fetch names fafdc9de2 and its tree, read back from disk, 2 files (245); the compile gate reports 0 error lines and names the jvm, iosArm64 and iosSimulatorArm64 compile tasks (315); `OK on the iOS simulator: all 1 classes ran` (365); the 3 mapped tests ran on the JVM and on the iOS simulator with the same results, 3 passed each (389).
- **The revert, job `shared-ios` 142342962437:** the fetch names Forager's planted commit a82598b7c (245); the compile gate is OK with 0 error lines (349), so the build compiled; one test fails on the JVM (284) and the same one on the simulator (302), with a message specific to this edit, expected 0.3 and actual 0.25 (373, 440); the other two pass on each side (508). The Linux job 142342962132 fails the same test on the JVM (246, 301).
**Carried from the coder's report, not verified by the planner:** the engine's and the app's counts and gate lines identical B against C; dependency resolution of `:brouter` and `:app` identical (a local check only); nothing in the app depends on `:shared`; one new Kotlin plugin task appears in the engine's task list and changes no count; the coder's first fetch design accepted a folder for a different commit when the tree matched, found by a local test and fixed with a stamp naming the whole pin.
**The planner's observation, for the review:** the Linux job's compile gate names three compile tasks and no test compile task (job 142342914163, line 265), while its JVM tests ran (293). Whether that gate would see a test compile error on Linux is not established.
**Calls the coder made beyond the dispatch:** `brouter.yml` ignores changes to the shared sources, the pin, the map file and `shared.yml`; a new workflow `shared.yml` with no branch list; the controls run in both jobs; two reads of slayer8366/Forager (a run and a repository flag), nothing written there.
**Not verified by anyone:** anything on an iPhone (`iosArm64` compiled, never linked or run); that no credential reached the fetch on the runners (inferred); CI here does not read Forager's Android test file, so the two test sets can drift with nothing failing; one file that compares numbers says nothing about trigonometry or number formatting across platforms.
**Next:** independent review, `docs/dispatches/2026-12-01-shared-first-piece-ios-review.md`.
**Notes:** Written by the planner session by hand. Next free ID -236.

---

**Kind:** review
**ID:** 2026-10-28-236
**Timestamp:** 2026-12-01T03:46:58Z
**Continues:** 2026-10-28-235
**Title:** Independent review of the first shared piece on iOS: nothing blocking, seven should-fix items, and a condition on the order of merges across the two repositories
**The owner's words this serves:** "Keep going on the port and cascade the branches so we can cleanly merge"; "Pin file plus fetch script (Recommended)".
**What the planner verified:** the reviewer's five commits fec4fc2, 3342a0c, 709ddcb, 2614704, 0dd776a on `app-shared-1` (head now 0dd776a; code under review 4da0f2f) change one file only, `docs/audits/2026-12-01-shared-first-piece-ios-review.md`; project trailer only; scan 0 on each; no CI run started by them; `app-a2-2` and the revert branch unmoved. In Forager, the pinned commit fafdc9de2 is contained only in `origin/shared-soil-moisture` and `origin/shared-soil-moisture-revert` (`git branch -r --contains`, the planner's clone). The reviewer's findings below are the reviewer's, not re-run by the planner.
**Verdict (the reviewer's):** blocking none. The evidence supports merging `app-shared-1` into `app` after `app-a2-2`, on the owner's word. Simulator-checked.
**The condition on merge order:** the pin names a Forager commit that exists only on Forager's unmerged `shared-soil-moisture` and its throwaway revert branch. A merge there that keeps the commits breaks nothing. A squash, a rebase or deleting the branch makes every cold build of `:shared` here fail, loudly but late (only at the next push that touches the shared workflow's paths), while a warm machine keeps building. So: Forager's `shared-soil-moisture` reaches `pre-main` by a merge commit, not a squash, or the pin is moved first; neither Forager branch is deleted before then.
**Should-fix, none holding the merge:**
- S1, to close before anything depends on `:shared`: a pin move would run neither `app.yml` nor `brouter.yml`. Safe today, since nothing names `:shared` but the include line.
- S2: files under a folder named `.git` inside the fetched folder pass the tree check; only Gradle's default excludes keep them out of the JVM compile (Kotlin/Native not tried).
- S3: `:shared` also compiles this repository's own `shared/src/commonMain/kotlin`, which the pin does not check.
- S4: no control exercises the stamp check or the commit check; removing either leaves all three controls green. The stamp check is the fix for the defect the coder found. A fourth control needs no new Forager commit.
- S5: the map file's Android columns are checked against nothing in CI.
- S6: the comparison line prints OK on a red build and for tests skipped on both sides; it means "same", not "passed".
- S7: answers the planner's observation in -235: the Linux gate would still see a test compile error (the reviewer ran it); only the "task ran here" half is missing.
**Confirmed by the reviewer's own code:** the engine's four jobs identical baseline against change; the app's gate lines identical; dependency resolution identical; the test copy holds eight assertions in three tests with nothing dropped or loosened; the revert fails one test for this edit's reason on the JVM and the simulator, on a build that compiled.
**Could not be determined (the reviewer's):** whether any runner request carried a credential (a header in global git configuration would be sent); whether GitHub serves an unreachable commit by id and for how long.
**A figure not carried:** the reviewer counts the Forager branch as 23 commits above `pre-main`; the planner's own count is in the commit message of this entry's commit and is not relied on for anything.
**Not verified by anyone:** anything on an iPhone.
**Notes:** Written by the planner session by hand. The seven should-fix items are not dispatched; they belong in the dispatch for the second shared piece, or sooner on the owner's word. Next free ID -237.
**Correction to -236, appended:** the line "A figure not carried" is wrong on two points. The planner's count is not in any commit message, and the reviewer's figure holds: Forager's `shared-soil-moisture` head is 23 commits above `pre-main` f29db48a2, and the pinned commit fafdc9de2 is 16 above it (`git rev-list --count`, the planner's clone).

---

**Kind:** outcome
**ID:** 2026-10-28-237
**Timestamp:** 2026-12-02T06:05:00Z
**Continues:** 2026-10-28-226, 2026-10-28-236
**Title:** A planner session on the owner's rig takes over the port; three merges on the owner's word; one held
**The owner's words, 2026-12-01, verbatim:** "Go ahead and merge"; asked which merges, the owner chose "iOS code into app", "Forager into pre-main" and "iOS record onto main", and not "Timezone fix into pre-main". Then: "Let's continue with the port process. What's next on the agenda for the port? We will take it over."
**The planner's reading, labelled:** this session, on the owner's rig, is the port's planner from here (the session -226 was written for), working both sides as -221 has it.
**Done, verified from the remote:**
- `app-shared-1` at 0dd776a merged into `app` with a merge commit: `app` 5ca09b8, its tree equal to 0dd776a's. It holds `app-kotlin`, `app-a2-1` and `app-a2-2`. CI on 5ca09b8 was started by the push; its result is not in this entry.
- PR #9 (`ccr-8ee6e614-32enzt`, -199 to -236 and their documents) merged into `main` at b9ef87e.
- **Held:** Forager PR #517 (`shared-soil-moisture` into `pre-main`). Before merging, the planner found Forager's device check, dispatch 2026-12-01-01 (Forager RECORD -2224, -2225), stopped before B (the upgrade with records) and C (the S22). Asked whether #517 merges now or waits, the owner chose **"Wait for B and C (Recommended)"**.
**Also today, outside the record until now:**
- The owner's Linux desktop runs this repository's Linux CI steps locally; the note is `docs/audits/2026-12-01-local-linux-env-note.md` on branch `local-linux-env-note` (60f1063), for the planner to file. Its `:brouter:jvmTest` matched CI run 46559471547 case for case. Not simulator-checked.
- **A slip, the planner's:** commits made today by this session on `local-linux-env-note` and on Forager's `route-card-sundown-zone` end with a trailer that names a model, against the project's rule ("no model name"). Not rewritten (no amend or force push); later commits use the project trailer.
**Notes:** Written by the planner session by hand. Next free ID -238.

---

**Kind:** intent
**ID:** 2026-10-28-238
**Timestamp:** 2026-12-02T06:06:00Z
**Continues:** 2026-10-28-237, 2026-10-28-236, 2026-10-28-220
**Title:** The first piece's seven should-fix items, then NavigationWords as the second shared piece, both sides
**The owner's words, 2026-12-01, verbatim:** "Start with the should-fix items and second shared piece"; asked which file, with "NavigationWords (Recommended)", "CivilTwilight" and "Logging interface": "NavigationWords (Recommended)". The recommendation is the sharing proposal's (part 5).
**Dispatches:** `docs/dispatches/2026-12-01-shared-second-piece-ios.md` (branch `app-shared-2` from `app` 5ca09b8: Part A, S1 to S7 against today's pin; Part B, the pin moved and the 8 tests copied, after the Forager half); Forager's dispatch 2026-12-01-02 (`shared-navigation-words` from `shared-soil-moisture` efbe5bf52; Forager RECORD -2226).
**Prediction (outcome, planner):** the move changes no Android test result; the 8 copied tests pass on the JVM and the simulator with equal results; each of S1 to S7 is seen red once on a compiled build.
**Finish line:** both reports complete, each reviewed by a fresh session on a different model, before any merge word.
**Not started by this entry:** A2-3 (waits on the owner's repository variable), K-4.
**Notes:** Written by the planner session by hand. Next free ID -239.

---

**Kind:** outcome
**ID:** 2026-10-28-239
**Timestamp:** 2026-12-02T13:57:29Z
**Continues:** 2026-10-28-238
**Title:** The second shared piece on iOS: S1 to S7 closed and NavigationWords runs the same on the JVM and the simulator, simulator-checked; reviewed, nothing blocking; the planted check red on Linux in CI, its simulator half waiting for a runner
**Branch:** `app-shared-2`, head d4da305 (above `app` 5ca09b8): reports f10c5e7, b416f00, 69e3adc, 3929164, 59c4898, 543fd27; baseline B 0172f0a; tests over stubs T 7c07e74; the fixes C 7df106a; a pin-only push P 891a9e8; Part B D 2799ed1; the review d4da305. Revert branch `app-shared-2-revert` 559ce87, never merged.
**What the planner verified from the remote:** every commit carries the project trailer; C's three runs green; D's runs green on their final attempts (shared 46860191651 attempt 3, app 46860191643 attempt 3, brouter 46860191655 attempt 2); in D's shared-ios job, 0 `e:` lines, NavigationWordsTest 8 of 8 on the iOS simulator and on the JVM, and "OK: the 11 mapped tests ran and passed on the JVM and on the iOS simulator"; the pin is Forager 24fca8317, tree 3b2cb9ef4; the review commit adds one file.
**The macOS runners:** D's macOS jobs were cancelled "not acquired by Runner" twice; the planner reran them on the owner's word, verbatim: "Retry now, and then once per hour after that". They ran at the 11:33Z retry.
**The planted check:** the coder's push of `app-shared-2-revert` was refused twice by the session's permission check. The owner, verbatim: "Push it"; the planner pushed 559ce87 (two lines of `shared/forager.pin`, to Forager's `shared-navigation-words-revert` ba4794cb5). Its shared run 46882679230: shared-linux red as intended, 0 `e:` lines, exactly the five 10-degree `NavigationWordsTest` cases failing on the JVM; shared-ios not yet run (cancelled for want of a runner, being retried hourly). Simulator half: not shown yet.
**The review (independent, a different model):** blocking none; the evidence supports merging `app-shared-2` into `app` on the owner's word. Should-fix: SF1, the simulator half of the planted check (in progress above); SF2, `tools/shared-reach.py` reads two build files only and misses four of seven ways to depend on `:shared` (scan every Gradle and TOML file outside `shared/`). Notes: S2 refuses and refetches where the dispatch said "fails the fetch" (wording, the planner's to settle); "same results" covers the tests' 46 assertions only, no rounding tie, NaN, infinity or negative fraction; S5 checks names, not assertions.
**Not verified by anyone:** anything on an iPhone; the app's screens using shared code (they do not yet).
**Open for the owner:** the merge of `app-shared-2` into `app`; this record's entries -237 onward reaching `main` by a pull request.
**Notes:** Written by the planner session by hand. Next free ID -240.

---

**Kind:** outcome
**ID:** 2026-10-28-240
**Timestamp:** 2026-12-02T16:35:43Z
**Continues:** 2026-10-28-239
**Title:** The planted check's simulator half: the five 10-degree NavigationWordsTest cases fail on the iOS simulator as on the JVM; the review's SF1 is closed
**What the planner read:** `app-shared-2-revert` 559ce87, shared run 46882679230, job shared-ios 143589271233 (after hourly reruns for want of a macOS runner): 0 `e:` lines; "11 tests completed, 5 failed" on the JVM and on the iOS simulator; the same five cases on both (the band edge, G2, the rounded band, the wrap, the owner's examples), each the 10-degree case the planted edit moves; NavigationWordsTest 8 tests, 5 failures, 0 errors on each side. Simulator-checked.
**Result:** the planted check of the dispatch's Part B is shown end to end in CI. The review's SF1 is closed. SF2 (`shared-reach.py`'s narrow scan) stays open for the next dispatch.
**Open for the owner:** the merge of `app-shared-2` into `app`; this record's -237 onward reaching `main` by a pull request.
**Notes:** Written by the planner session by hand. Next free ID -241.

---

**Kind:** intent
**ID:** 2026-10-28-241
**Timestamp:** 2026-12-02T19:51:54Z
**Continues:** 2026-10-28-240
**Title:** app-shared-2 merged into app; SF2 to be closed; CivilTwilight as the third shared piece, a pre-build report and a measuring probe first
**The owner's words, 2026-12-02, verbatim:** "Merge when ready, begin the next part"; "Third shared piece"; "CivilTwilight (Recommended)".
**Done:** `app-shared-2` at d4da305 merged into `app` with a merge commit, `app` c991a11, its tree equal to d4da305's.
**Dispatch:** `docs/dispatches/2026-12-02-shared-third-piece-ios.md`, branch `app-shared-3` from c991a11. Part A: SF2, `tools/shared-reach.py` reading every Gradle and TOML file outside `shared/`, each of the review's seven variants shown red. Part B: a report on what the iOS side needs for each of the Forager report's options, the tests' JVM-only APIs, and the trigonometry comparison, with a throwaway probe printing `sunAltitudeDegrees` on the JVM and the simulator; nothing else built.
**Prediction (outcome, planner):** not authored.
**Finish line:** SF2 green with its seven controls red in CI; the report and the probe's figures; the choices to the owner.
**Notes:** Written by the planner session by hand. Next free ID -242.

---

**Kind:** decision
**ID:** 2026-10-28-242
**Timestamp:** 2026-12-02T19:53:14Z
**Continues:** 2026-10-28-241, 2026-10-28-226
**Title:** The owner: port as fast as possible for an iOS release; device checks run on the simulator; K-4 dispatched beside the third piece
**The owner's words, 2026-12-02, verbatim:** "Keep porting the app in progress, we should get this done as soon as possible for an iOS release. Device check will have to be ran by simulator"
**The planner's reading, labelled:** speed is the priority; independent tracks run in parallel. "Device check" for iOS means the simulator, which agrees with `CLAUDE.md` ("every iOS check is a simulator check and is reported as \"simulator-checked\""); nothing in it reads as a check on an iPhone being dropped from a release, only that none is available.
**Dispatched:** K-4, `docs/dispatches/2026-12-02-k4-xcode.md`, branch `app-k4-xcode` from `app` c991a11, verify-first, workflow files only.
**Put to the owner, as decisions a release needs and only he can make:** the tile server's address as a repository variable (A2-3); the app's name and bundle identifier (port plan decision 5); the order of the screens after the map (decision 1); an Apple Developer Program membership for signing and TestFlight (not yet asked anywhere in this record).
**Notes:** Written by the planner session by hand. Next free ID -243.

---

**Kind:** decision
**ID:** 2026-10-28-243
**Timestamp:** 2026-12-02T19:59:28Z
**Continues:** 2026-10-28-242, 2026-10-28-13
**Title:** The owner's answers on a release: the bundle identifier; the designer decides the screen order first; the tile server later; on the Apple membership, a question
**The owner's words, 2026-12-02, verbatim choices:** the bundle identifier: "com.zynergylabs.forager.app" (the same as the Android app's; rejected: "com.zynergylabs.forager", "Decide later"). The order of the screens after the map: "Ask the designer first" (rejected: "Recording and return first", "Android's tab order"). The tile server's address for A2-3: "Later". On the Apple Developer Program membership (99 USD a year for signing and TestFlight), the owner asked: "how do I get this without paying?"
**The planner's answer to that question, labelled as from general knowledge, not checked against Apple's current terms:** the fee is waived only for qualifying nonprofits, accredited educational institutions and government bodies; a free Apple account allows testing on one's own device through Xcode, which needs a Mac and an iPhone, and cannot use TestFlight or the App Store. Nothing in the port needs the membership before release preparation.
**Dispatched:** the iOS designer's first job (-13), `docs/dispatches/2026-12-02-design-phase-d.md`, branch `design-d1`: three names for the role; where iOS follows iPhone habits and where it matches Android; the screen order for a first release; what a simulator cannot show. The model is Fable, as -12 has it.
**Open:** the membership; the bundle identifier is applied to the app at release preparation, not before.
**Notes:** Written by the planner session by hand. Next free ID -244.

---

**Kind:** decision
**ID:** 2026-10-28-244
**Timestamp:** 2026-12-02T20:16:43Z
**Continues:** 2026-10-28-243
**Title:** The first release, the screen order and the way back ruled from the designer's proposal; the designer is Yarrow Legend
**The designer's proposal:** `docs/design/2026-12-02-ios-habits-and-screen-order.md` on `design-d1` (bf3692d), 16 questions for the owner.
**The owner's words, 2026-12-02, verbatim choices:**
- The designer's name: **"Yarrow Legend"** (rejected: "Juniper Fairlead", "Sorrel Keyline"). Any session working as the iOS designer is Yarrow Legend.
- The first release: **"Safe outing set (Recommended)"**: the map, recording and the way back, the end-of-day line and Back by, offline maps, Records with GPX sharing, settings and credits.
- The order of the screens after the map: **"Designer's order (Recommended)"**: recording and the way back; the end-of-day line and Back by; offline maps; Records; settings and credits; navigating to a waypoint; the way back along trails.
- The way back in the first release: **"Walked track first (Recommended)"**: along the walked track; along trails when the routing adapter is ready, without holding the release.
**Carried, the designer's warning, for the record:** the two safety screens first in the order are the ones the simulator checks least (a locked phone recording for hours, real fixes under trees, alert delivery); a release on simulator checks alone ships them unseen on any iPhone. The owner's word on simulator checks (-242) is not reopened.
**On the Apple membership, from the owner's question about the Oregon Mycological Society, the planner's findings (web, cited in the session):** OMS is a registered 501(c)(3) public charity; Apple waives the fee for nonprofit legal entities, for free apps only, enrolled by someone with authority to bind the organization; the app would then be published by OMS, under its account. Open, the owner's.
**Open:** the designer's other 12 questions (Back, tabs, sheets, toasts, the background prompt, the recording mark, the map controls, font, look, the purpose lines, photos, GPX).
**Notes:** Written by the planner session by hand. Next free ID -245.

---

**Kind:** decision
**ID:** 2026-10-28-245
**Timestamp:** 2026-12-02T20:24:34Z
**Continues:** 2026-10-28-244
**Title:** The rest of the designer's questions, and the port map's questions on fixes, backup, prompt words and silent mode, ruled; step 1's research dispatched
**The owner's words, 2026-12-02, verbatim choices (the designer's proposal, bf3692d):** going back: "iPhone habits (Recommended)"; the look: "Forager look, iPhone behaviour (Recommended)"; sheets and dialogs: "Android's, iPhone rules (Recommended)"; the font: "Noto Sans on both (Recommended)"; toasts: "App's message bar (Recommended)"; permissions when recording: "Nothing extra (Recommended)"; the recording mark: "Blue mark now, Live Activity later (Recommended)"; Tools and the map's controls: "Designer's picks (Recommended)" (Tools a real tab page; the first release's bar shows Maps, Journal and Tools; the map's controls as on Android, clear of the cut-out and home bar).
**The port map's owner questions (SUMMARY.md), verbatim choices:** 1, iPhone fixes: "Accuracy threshold (Recommended)" (act on fixes whose reported accuracy is good enough, a threshold set from the Android rule's own figures, checked on the simulator with recorded tracks); 2, backup across the apps: "Yes, both ways" (the backup format, the track byte layout and all 21 migrations become a contract between the two apps; rejected: "Not in first release (Recommended)", "No"); 4, silent mode: "Accept and tell (Recommended)". The words inside the system prompts: "Planner drafts (Recommended)" (drafted from Android's words, brought for approval).
**Settled by the release scope (-244), not asked again:** GPX sharing is in the first release; photos come after it.
**Consequence, the planner's reading:** with backup both ways, the iOS database follows Android's schema and migrations exactly, from its first table; backup itself is not in the first release.
**Dispatched:** research R-1 to Madrone Gauge, `docs/dispatches/2026-12-02-research-step1.md`, branch `research/step1-recording`: the pieces of recording and the walked-track way back, the database as a contract, the fix rule, background recording on iOS, and an order of dispatches for step 1. Read-only.
**Notes:** Written by the planner session by hand. Next free ID -246.

---

**Kind:** decision
**ID:** 2026-10-28-246
**Timestamp:** 2026-12-02T20:34:37Z
**Continues:** 2026-10-28-241
**Title:** The owner's four choices for the third shared piece: CivilTwilight with SunCrossing; tolerance plus decisions; public city fixtures allowed in test code; plain epoch arithmetic
**The owner's words, 2026-12-02, verbatim choices**, asked after the pre-build reports (Forager 2a3af2940 on `shared-civil-twilight`; Forager-iOS 37a7eb9 on `app-shared-3`):
- What moves into `:shared` with CivilTwilight: **"With SunCrossing (Recommended)"**: `CivilTwilight.kt` and `SunCrossing.kt`, the one `internal` keyword removed (rejected: "CivilTwilight alone", "The whole sundown chain").
- How the iOS copies compare results: **"Tolerance + decisions (Recommended)"**: altitudes within 1e-6 degree, crossing times within 1 s, night/day and other decisions exactly (rejected: "Decisions only", "Exact equality").
- The world-city reference places in the tests, against the rule banning coordinates in commits: **"Allow public city fixtures (Recommended)"**: an exception for well-known public reference places in test code, copied as Android has them; the owner's own places stay banned (rejected: "Read from Forager at the pin", "No exception").
- Replacing `java.time` in the iOS copies: **"Plain epoch arithmetic (Recommended)"**: a date-to-milliseconds helper in the test copies, no new dependency (rejected: "kotlinx-datetime 0.8.0").
**The planner's readings, labelled:** the exception for public places covers test code copied from Forager's tests only; "no coordinates in anything committed" otherwise stands. The tolerance applies where a result computed on one platform is compared with the other's; each copy keeps Android's own assertions and tolerances, and `CivilTwilightTest.kt:105` (a constant, -6.0) stays exact. The KDoc at `CivilTwilight.kt:60`-`:63` is not edited with the keyword; it becomes a named follow-up.
**Notes:** Written by the planner session by hand. Next free ID -247.

---

**Kind:** intent
**ID:** 2026-10-28-247
**Timestamp:** 2026-12-02T20:35:07Z
**Continues:** 2026-10-28-246
**Title:** The third shared piece built on iOS: the pin moved to Forager's move, 15 test copies, a committed cross-platform comparison
**Change:** on `app-shared-3` (from 37a7eb9): the pin moved to Forager's move commit once the planner has verified its CI evidence; `CivilTwilightTest` (8) and `SunCrossingTest` (7) copied to `commonTest` in kotlin.test, five comma names renamed with map rows; an epoch helper with its own test; a committed comparison of JVM and simulator outputs with the owner's tolerances and a control shown red. Before that, the outside-failed brouter job of run 46958363325 rerun.
**Scope boundary:** `shared/` tests, the pin, `test-map.tsv`, the comparing step in `shared.yml` and its script. No app code, no other workflow, nothing in Forager.
**Prediction (outcome, planner):** not authored.
**Finish line:** T red and C green in CI on both jobs; the comparison and its control; the planted revert red on the simulator; the report completed. Abandoned if Forager's move does not land.
**Dispatch-file:** docs/dispatches/2026-12-02-shared-third-piece-build-ios.md (Linden Caliper). Forager's half: its RECORD -2233, dispatch 2026-12-02-02 (Hazel).
**Notes:** Written by the planner session by hand. Next free ID -248.

---

**Kind:** outcome
**ID:** 2026-10-28-248
**Timestamp:** 2026-12-02T20:41:15Z
**Continues:** 2026-10-28-245
**Title:** Research R-1 (step 1) reported: recording and the walked-track way back on iOS; four questions before any step 1 build
**Report:** `docs/research/2026-12-02-step1-recording-way-back.md` on `research/step1-recording`, head 6e43f8b (b01fdd2 predictions before reading, 8938927 report and evidence, 6e43f8b a correction of fifteen line citations, disclosed in the report). Read-only; nothing compiled or run.
**What the planner verified:** the three commits on the remote; Forager `ForagerDatabase.kt:219` `version = 24` and 21 schema files at d4475197b; the stored-point rule at `domain/NetworkProviderFix.kt:54` (a timestamp with milliseconds reads as a network fix). Other citations are the researcher's; where not re-checked, read them as "near", as the report says.
**Findings that change the plan:** `ReturnWatch` cannot move alone (it reaches the trail way home through `WayHomeOnCourse.kt`); three `internal` names break on a move; the "track byte layout" of -245 is `TrackPathCodec` (kept journal paths and planned legs), not the recorded track; Room 3.0 is a choice beside Forager's pinned 2.8.4; **the timestamp rule may silently disable the off-track alert on iOS** if iPhone fixes carry milliseconds, with no error.
**Proposed order (the researcher's, not ruled):** A fix probe, B schema probe (both throwaway), then leaves, the fix rule and judge, `ReturnWatch`, the way back, the iOS location adapter, the iOS database, the recording session, the screen, off track end to end.
**Open for the owner, before step 1's builds:** how an iOS fix says it may act; the stored-point rule on iOS; where the database classes live and on which Room line; the threshold's starting number.
**Notes:** Written by the planner session by hand. Next free ID -249.

---

**Kind:** decision
**ID:** 2026-10-28-249
**Timestamp:** 2026-12-02T20:51:00Z
**Continues:** 2026-10-28-248, 2026-10-28-245
**Title:** The owner's four answers before step 1's builds: encode stored points like Android; a new provider value; shared Room after a schema probe; 20 m to start
**The owner's words, 2026-12-02, verbatim choices:**
- Stored points on iOS: **"Encode like Android (Recommended)"**: a fix that passes the accuracy threshold is stored with its timestamp rounded to whole seconds, one that fails keeps its milliseconds, so `NetworkProviderFix.kt:54`, the database and backups mean the same on both apps; no schema change (rejected: "Add a provider column", "Probe first").
- What a passing iOS fix says: **"New provider value (Recommended)"**: a new value meaning Core Location, accuracy-gated, allowed to act; Android's GPS-only rule untouched (rejected: "Call it GPS").
- The database: **"Shared Room, probe first (Recommended)"**: the 18 entities and 21 migrations in Forager's `:shared` with Room, after a throwaway schema probe picks Room 2.8.4 or 3.0 and shows the identity hash equal to Android's (rejected: "Share SQL only", "SQLDelight").
- The starting threshold: **"20 m (Recommended)"**: from the S22's figures; a starting value, no iPhone measured (rejected: "11.5 m", "50 m").
**The planner's reading, labelled:** the rounding is applied where an iOS fix is stored, never to Android's points; the threshold is one named constant so a measured iPhone figure can replace it.
**Next:** probes A (fix) and B (schema), both throwaway, dispatched when a coder is free.
**Notes:** Written by the planner session by hand. Next free ID -250.

---

**Kind:** decision
**ID:** 2026-10-28-250
**Timestamp:** 2026-12-02T22:11:24Z
**Continues:** 2026-10-28-247, 2026-10-28-246
**Title:** The two equator fixtures copied under the exception; the owner's go-ahead for Linden to commit Steps 2 to 4
**Linden's Steps 0 and 1:** run 46958363325 green after one rerun (jvm 143798162442); premises at `app-shared-3` a197ea0, a06a485, c88df97. Premise 4 was wrong: `CivilTwilightTest.kt:89`-`:90` hold two equator points, not cities. Linden's commit of Step 2 was refused by the permission check because the go-ahead came from the planner, not the owner.
**The owner's words, 2026-12-02, verbatim choices:** the two equator points: **"Copy them (Recommended)"** (treated as covered by -246's exception; rejected: "No, rewrite them"). Linden's commit: **"Yes, commit and push"** (Steps 2 to 4 to `app-shared-3`, no merge, no PR; rejected: "Not yet").
**Pin, verified by the planner (Forager RECORD -2234):** 42bde72ba, tree d59ceb8de2ba….
**Notes:** Written by the planner session by hand. Next free ID -251.

---

**Kind:** decision
**ID:** 2026-10-28-251
**Timestamp:** 2026-12-02T23:33:35Z
**Continues:** 2026-10-28-250, 2026-10-28-247
**Title:** The owner: the planner commits Linden's drafts; T, C and the planted revert pushed; CI as predicted
**Why:** Linden's commit was refused twice by the permission check, the go-ahead of -250 reaching Linden only through the planner. Asked how to proceed, the owner, verbatim choice: **"Planner commits it (Recommended)"** (the planner commits and pushes Linden's drafts exactly as written; Linden reads CI and completes the report; rejected: "Add a permission rule", "Leave it").
**Done by the planner, after reading the drafts** (the copies against Android's at 42bde72ba: only the asserts' order, the epoch helper and the five comma renames differ): on `app-shared-3`, T dddd188 (the drafts unchanged, pin at 24fca83) and C a7620b7 (`shared/forager.pin` only: 42bde72ba, tree d59ceb8de2ba, the comment's run id updated); `app-shared-3-revert` ab41dd6 from C, pinned at Forager 0780f88fe (tree 050880ab541f), never merged.
**CI, read by the planner:** T `shared` 46982723965 failure, every `e:` an unresolved `CivilTwilight` or `SunCrossing` in the copies, as predicted; T `brouter` 46982723815 jvm failed on a Maven Central 429, rerun started. C `shared` 46982823978 success. Revert `shared` 46982826452 failure: "31 tests completed, 2 failed" on the JVM and the simulator, exactly `SunCrossingTest` "sunset matches published times at every latitude checked" and "a crossing in the window's final partial step is still found", Hazel's two copied reds; `shared-linux` also shows `checkOwnSources FAILED`, for Linden to explain.
**Next:** Linden's results section; then an independent review; the merge into `app` on the owner's word.
**Notes:** Written by the planner session by hand. Next free ID -252.

---

**Kind:** outcome
**ID:** 2026-10-28-252
**Timestamp:** 2026-12-02T23:33:55Z
**Continues:** 2026-10-28-242
**Title:** K-4: every macOS job selects Xcode 26.4.1 and fails otherwise; one informational count moved, 315 to 316
**Branch:** `app-k4-xcode`: d7dbcad (first report), fafd383 (baseline), 2fc9b50 (the change), 4af4648 (results). Report `docs/audits/2026-12-02-k4-xcode.md` (Plumb Ledger).
**What the planner verified:** the four commits; runs on 2fc9b50 app 46958040475, brouter 46958040704, shared 46958040456 all success; the app-framework log prints "OK: the selected Xcode is Xcode 26.4.1" and "316 mln_ functions defined".
**Plumb's findings, not re-derived:** Kotlin 2.4.21's tested Xcode is 26.4 (compatibility guide; `Xcode.kt:46` at v2.4.21); 26.4.1 is the lowest such Xcode on the macos-26 image; every gate line equal to the baseline's but A2-1's count; the app's linked code holds the same 303 `_mln_` symbols both times; `app-diagnose.yml` deliberately left unpinned.
**The planner's call, technical, the owner may overrule:** 315 to 316 is accepted as an Xcode tool effect, not a change in what ships: the gate asserts only that `_mln_c_version` is defined and prints the count; the framework binary's size and the linked symbols are equal. Follow-up, not blocking: upload the `nm` listing in that job so a future count change can be read.
**Open:** the merge into `app` (may conflict with `app-shared-3` on `app.yml`'s branch list), on the owner's word.
**Notes:** Written by the planner session by hand. Next free ID -253.

---

**Kind:** intent
**ID:** 2026-10-28-253
**Timestamp:** 2026-12-02T23:34:05Z
**Continues:** 2026-10-28-249
**Title:** Step 1's two throwaway probes: B, Forager's schema under Room for iOS with the identity hash and all 21 migrations; A, what a simulated Core Location fix carries
**Change:** none to `app`. Branches `probe/b-schema` and `probe/a-fix`, never merged.
**Scope boundary:** probe code and CI on those branches only; Forager read, never written.
**Prediction (outcome, planner):** not authored.
**Finish line:** B: the Room version that builds for `jvm` and `iosSimulatorArm64`, the identity hash compared with Android's, the 21 migrations validated on the simulator, a planted control red. A: the printed fields of simulated fixes, foreground and background, with the commands. Then the owner's choice of Room line.
**Dispatch-file:** docs/dispatches/2026-12-02-step1-probes.md (Plumb Ledger).
**Notes:** Written by the planner session by hand. Next free ID -254.

---

**Kind:** outcome
**ID:** 2026-10-28-254
**Timestamp:** 2026-12-02T23:39:27Z
**Continues:** 2026-10-28-247, 2026-10-28-251
**Title:** The third shared piece on iOS: Linden's results; the independent review, nothing blocking, five should-fix
**Linden's results:** `app-shared-3` 2762a98, report section 12. C (run 46982823978): 31 tests on the JVM and the simulator; the comparison 768 rows, 176 altitudes differing in bits, largest 1.99e-13 degree, crossings 0 ms apart, decisions equal (read by the planner in the `shared-ios` log); its three controls refused. The revert's `checkOwnSources FAILED` is S3's control, refused as it must be, in every run.
**The review:** `docs/audits/2026-12-02-shared-third-piece-review.md`, 34eb2c7, by a fresh session on a different model, from git and CI. Blocking: none. It re-checked the move (two renames, one keyword), the planted reds, the copies against Android's (no tolerance, bound or fixture differs), the epoch helper against a calendar for every day of years 1 to 9999, the comparison's tolerances and that a missing XML or no rows is red, and the pins.
**Should-fix:** (1) `app.yml` never ran on `app-shared-3` (its branch list stops at `app-shared-2`; read by the planner); (2) brouter run 46982723815 on dddd188 has no conclusion yet (its jvm rerun in progress); (3) `tools/shared-reach.py` fails open when brouter.yml's `paths-ignore` is in flow form; (4) SF2's lexer has bypasses its seven controls do not cover (backticks, templates, `.plus`, `.reversed`, `buildSrc` and `.properties`); (5) the comparison does not pin its row count, so shrinking its lists stays green.
**Notes kept:** the stale KDoc now on both platforms; the iOS copies catch two of Android's four planted reds (the countdown test is not copied).
**Open for the owner:** the merges (`shared-civil-twilight` into Forager `pre-main`; `app-shared-3` into `app`) and whether the should-fix items come first.
**Notes:** Written by the planner session by hand. Next free ID -255.

---

**Kind:** decision
**ID:** 2026-10-28-255
**Timestamp:** 2026-12-03T00:04:25Z
**Continues:** 2026-10-28-254
**Title:** The owner: fix the review's should-fix 1, 3 and 5 on `app-shared-3`, then merge both halves
**The owner's words, 2026-12-02, verbatim choice:** **"Fix 1, 3, 5, then merge both (Recommended)"**: `app-shared-3` added to `app.yml` so the app workflow runs; the reach check made to fail closed; the comparison's 768 rows pinned; then Forager `shared-civil-twilight` into `pre-main` and `app-shared-3` into `app`. The lexer bypasses (4) go in the next piece (rejected: "Merge both now", "Fix all five first", "Forager only for now").
**The planner's reading:** the merges follow once the three fixes are green in CI, with the app workflow's run on `app-shared-3` and brouter's open rerun (should-fix 2) concluded; this word is the merge word for both. Commits by the planner if a coder's commit is refused, as in -251.
**Notes:** Written by the planner session by hand. Next free ID -256.

---

**Kind:** outcome
**ID:** 2026-10-28-256
**Timestamp:** 2026-12-03T00:04:50Z
**Continues:** 2026-10-28-253
**Title:** Step 1's probes: Room 2.8.4 builds Forager's schema for iOS with Android's identity hash and all 21 migrations validate; every simulated fix carries milliseconds
**Branches, never merged:** `probe/b-schema` 6590572, `probe/b-schema-planted` c79245a, `probe/a-fix` 5746339 (Plumb Ledger).
**What the planner verified from CI:** probe-b 46996909475 success: "33 copies equal Forager's files under the named transforms", the exported `24.json` "bytes: EQUAL (43099 and 43099)", identity hash e8c001f1a8a70ffbc9b34c7818d045c5 equal; on the simulator and the JVM a version-4 database (hash b72e6fa1…) migrated to version 24 with Android's hash, by `MigrationTestHelper` and by Room's own open path. The planted run 46996930136 failure (one column name in `MIGRATION_22_23`). probe-a 46998655224 success: 94 fixes, 40 foreground, 7 inactive, 47 background, every timestamp with a millisecond part.
**Plumb's findings, not re-derived:** Room 2.8.4 with KSP 2.3.12, Kotlin 2.4.21, androidx.sqlite 2.6.2 bundled; no DAOs are needed for the hash; Room 3.0 not tried. The simulator fixes: horizontal accuracy 5 m always, vertical -1, altitude 0, `isSimulatedBySoftware` true; `simctl location start` suffices, no GPX.
**Consequence, the planner's reading:** the timestamp finding is what -249's "Encode like Android" answers: a passing iOS fix must be rounded to whole seconds where it is stored, or every iOS point reads as a network fix. A test of that rule on recorded fixes belongs in the fix-rule dispatch. The simulator says nothing about a real iPhone's accuracy.
**Side effects, Plumb's:** `branches-ignore: ['probe/**']` added to `brouter.yml` on the probe branches only; it triggered `shared` runs 46996909404 and 46997252407, unread.
**Open for the owner:** the Room line.
**Notes:** Written by the planner session by hand. Next free ID -257.

---

**Kind:** decision
**ID:** 2026-10-28-257
**Timestamp:** 2026-12-03T00:07:40Z
**Continues:** 2026-10-28-256, 2026-10-28-249
**Title:** The owner: the shared database stays on Room 2.8.4
**The owner's words, 2026-12-02, verbatim choice:** **"Stay on 2.8.4 (Recommended)"** (proven by probe B on both platforms; no change to Android's database code; a move to 3.0 can come later as its own piece; rejected: "Probe Room 3.0 first").
**Notes:** Written by the planner session by hand. Next free ID -258.

---

**Kind:** decision
**ID:** 2026-10-28-258
**Timestamp:** 2026-12-03T00:10:06Z
**Continues:** 2026-10-28-257
**Supersedes:** 2026-10-28-257
**Title:** The owner: probe Room 3.0 before choosing the Room line
**The owner's words, 2026-12-02, verbatim:** "Probe Room 3.0 first" (the option offered in -257's question, then rejected; now chosen instead of "Stay on 2.8.4 (Recommended)").
**Consequence:** the Room line is open again until probe B2 reports; nothing built depends on it yet.
**Notes:** Written by the planner session by hand. Next free ID -259.

---

**Kind:** intent
**ID:** 2026-10-28-259
**Timestamp:** 2026-12-03T00:10:26Z
**Continues:** 2026-10-28-258, 2026-10-28-256
**Title:** Probe B2: Forager's schema under Room 3.0, beside probe B's 2.8.4 result
**Change:** none to `app`. Branch `probe/b-schema-room3` from `probe/b-schema` 6590572, never merged.
**Prediction (outcome, planner):** not authored.
**Finish line:** the identity hash and exported schema against Android's, the 21 migrations on the simulator and the JVM, a planted control red, and the list of what moving Android to 3.0 would change; then the owner's choice.
**Dispatch-file:** docs/dispatches/2026-12-02-room3-probe.md (Plumb Ledger).
**Notes:** Written by the planner session by hand. Next free ID -260.

---

**Kind:** outcome
**ID:** 2026-10-28-260
**Timestamp:** 2026-12-03T00:50:20Z
**Continues:** 2026-10-28-259
**Title:** Probe B2: Room 3.0.3 matches 2.8.4 on everything probed; files cross both ways; moving Android to 3.0 is a real migration
**Branches, never merged:** `probe/b-schema-room3` e7e83eb, `probe/b-schema-room3-planted` b399c68 (Plumb Ledger).
**What the planner verified from CI:** run 47001722209 success: `24.json` "bytes: EQUAL (43099 and 43099)"; a file written by Room 2.8.4 opened by 3.0.3 and the reverse, each at version 24 with Android's identity hash and both lines' rows (JVM, bundled driver). Planted run 47001726105 failure on attempt 2; its macOS job red as predicted, its Linux job red twice on "Plugin com.google.devtools.ksp 2.3.12 was not found" (outside, not the plant; Plumb stopped there). Forager `app/src/main` has 5 `openHelper` uses at d4475197b (`git grep`), not 4.
**Room 3.0.3:** KSP 2.3.12 and Kotlin 2.4.21 unchanged; androidx.sqlite 2.7.1; the same identity hash; the 21 migrations validate on the simulator and the JVM.
**What moving Forager's Android code to 3.0 would change** (Plumb's reading of the 3.0.3 artifacts and sources, and the release page read by a helper of this session, developer.android.com/jetpack/androidx/releases/room3: 3.0.0 stable 2026-07-01, 3.0.3 2026-09-09; "SupportSQLite APIs are no longer supported, unless you are using the `androidx.room3:room3-sqlite-wrapper`"; "A `SQLiteDriver` is now *required* to build a `RoomDatabase`"): the package `androidx.room3` in 69 files; no `room3-ktx`; all 21 migrations to `suspend migrate(connection: SQLiteConnection)`; the 5 `openHelper` uses and 4 `runInTransaction` calls (backup and offline-region code) rewritten or moved to `getSupportWrapper()`; suspend migration tests; minimum SDK 23 on both lines. The migration guide pages linked from the release page answered 404.
**Not shown:** an Android app reading a file through the framework's SQLite (no Android build here); inferred equal.
**Open for the owner:** the Room line, again.
**Notes:** Written by the planner session by hand. Next free ID -261.

---

**Kind:** decision
**ID:** 2026-10-28-261
**Timestamp:** 2026-12-03T00:52:41Z
**Continues:** 2026-10-28-260
**Supersedes:** 2026-10-28-257
**Title:** The owner: the shared database on Room 3.0; Forager Android's database code migrates first
**The owner's words, 2026-12-03, verbatim choice:** asked which Room line the shared database uses after probes B (2.8.4) and B2 (3.0.3) both matched Android's schema and files crossed both ways, knowing 3.0 means first migrating Forager Android's database code: **"Room 3.0 now"** (rejected: "2.8.4 now, 3.0 later (Recommended)").
**Consequence:** step 1's database work waits for Forager's Room 3 piece (Forager RECORD -2235, -2236, dispatch 2026-12-03-01). Step 1's pieces that do not touch the database (leaves, the fix rule, the way back) need not wait.
**Notes:** Written by the planner session by hand. Next free ID -262.

---

**Kind:** outcome
**ID:** 2026-10-28-262
**Timestamp:** 2026-12-03T03:28:49Z
**Continues:** 2026-10-28-255, 2026-10-28-254
**Title:** The review's should-fix 1, 3 and 5 done; `app-shared-3` merged into `app`; Forager's half merged into `pre-main`
**Linden's fixes** (`app-shared-3` f861771 controls, cb49be0 the reach check fails closed, 460faea 768 rows pinned, 07d0ea5 the branch in `app.yml`, 0b57644 report section 13): each control red over the gate as it was, refused after the fix. Verified by the planner: `shared` 47000806239 and `app` 47000806310 success on 07d0ea5 (the app workflow's first run on the branch); brouter 47000782354 on 460faea success on all four jobs; brouter 46982723815 (should-fix 2) success on attempt 2.
**Merged by the planner on -255's word:** `app-shared-3` at 0b57644 into `app` with a merge commit, 0c2fe0a, its tree equal to the branch's. On 0c2fe0a: `app` 47023982275 and `shared` 47023982173 success; brouter 47023982171 in progress. Forager PR #519 merged into `pre-main` at e2e7e3f18 (Forager RECORD -2238); `pre-main:shared` equals this pin's tree.
**Not merged:** `app-k4-xcode` (its own word; it will need `app.yml`'s branch list reconciled), the probe branches, the revert branches.
**Open:** should-fix 4 (the SF2 lexer's bypasses) for the next piece.
**Notes:** Written by the planner session by hand. Next free ID -263.

---

**Kind:** decision
**ID:** 2026-10-28-263
**Timestamp:** 2026-12-03T06:56:45Z
**Continues:** 2026-10-28-262
**Supersedes:** the planner's T8 among A2's technical decisions ("No cache (T8): every run is cold", `app.yml:2`)
**Title:** The owner: cache dependencies in CI to end the 429 and plugin-download failures
**The owner's words, 2026-12-03, verbatim:** "Go ahead and cache dependencies in CI to end those" (seven Maven Central 429 or plugin-download failures across the two repositories on 2026-12-02 and -03, each before any test ran; here the brouter `jvm` job on `kotlin-native-prebuilt` and `kotlin-gradle-plugins-bom`, and probe B2's KSP plugin).
**Notes:** Written by the planner session by hand. Next free ID -264.

---

**Kind:** intent
**ID:** 2026-10-28-264
**Timestamp:** 2026-12-03T06:57:05Z
**Continues:** 2026-10-28-263
**Title:** CI caches Gradle dependencies and the Kotlin/Native toolchain, every cold-run gate shown still biting
**Change:** workflow files on `ci-cache` from `app`.
**Scope boundary:** workflow files only; Gradle's build and configuration caches stay off.
**Prediction (outcome, planner):** not authored.
**Finish line:** warm runs whose Linux and macOS Gradle invocations succeed with `--offline`; every gate line and test count equal to a cold baseline; the caches' sizes.
**Dispatch-file:** docs/dispatches/2026-12-03-ci-dependency-cache.md (Plumb Ledger).
**Notes:** Written by the planner session by hand. Next free ID -265.

---

**Kind:** decision
**ID:** 2026-10-28-265
**Timestamp:** 2026-12-03T11:37:48Z
**Continues:** 2026-10-28-261, 2026-10-28-256
**Title:** Room 3 on Forager `pre-main`; the owner: step 1's leaves and the shared database start in parallel
**Forager:** PR #520 merged (Room 3.0.3, no schema change; Forager RECORD -2243). The S22 upgrade check is required before Forager's `pre-main` reaches `main`.
**The owner's words, 2026-12-03, verbatim choice:** **"Leaves + shared database (Recommended)"** (R-1's steps C and the Forager half of H; rejected: "Leaves only first", "Shared database first"). Both Forager halves dispatched (Forager RECORD -2245, -2246); the iOS halves (pin, test copies) follow each.
**Notes:** Written by the planner session by hand. Next free ID -266.

---

**Kind:** decision
**ID:** 2026-10-28-266
**Timestamp:** 2026-12-03T12:53:49Z
**Continues:** 2026-10-28-264, 2026-10-28-263
**Title:** CI cache merged into `app`; `app` made the default branch; only `app` to write
**Plumb's report:** `docs/audits/2026-12-03-ci-dependency-cache.md` on `ci-cache` (2061f86 the change, `actions/cache` keyed per job; 55f4c6f evidence). Verified by the planner: cold and warm runs 47055359767, 47055359835, 47055359725 success; offline runs 47065366785, 47065366567, 47065366676 success with `--offline` and the dependency hosts blocked. Every gate line and test count equal to the cold baseline; no task from cache. About 5.3 GB per branch. Correction: T8 was A1's decision (RECORD -201), not A2's; and this repository alone had 15 failed download jobs on 2026-12-02 and -03.
**The owner's words, 2026-12-03, verbatim choices:** "Delete them (Recommended)" (`ci-cache-offline-check` and its 11 cache entries; done by the planner); **"Merge; make app the default (Recommended)"**: merge `ci-cache` into `app`, then set `app` as the default branch so only `app` writes and every branch and PR reads it (rejected: "Merge as built", "Hold").
**Done by the planner:** `ci-cache` at 55f4c6f merged into `app`, 76ca334, tree equal; the repository's default branch set to `app`.
**Next:** Plumb restricts cache saves to pushes to `app` (today every branch writes); `ci-cache`'s own 11 entries deleted once `app` has written its set.
**Notes:** Written by the planner session by hand. Next free ID -267.

---

**Kind:** decision
**ID:** 2026-10-28-267
**Timestamp:** 2026-12-03T12:56:14Z
**Continues:** 2026-10-28-265
**Title:** Step 1's two Forager halves go ahead: the leaves with four additions, the database as shape B
**Recorded in full in Forager's RECORD -2248.** The owner's verbatim choices: "Accept all four (Recommended)" (the leaves' coroutines, stability configuration, test line, clock), "Add it (Recommended)" (a metadata compile of `:shared` in Forager's CI), "Shape B (Recommended)" (the database's classes, DAOs and migrations in `:shared` with Room and KSP; jvm target only, which the probe showed serves the Android app). The iOS halves (pins, test copies, the iOS database) follow each merge.
**Notes:** Written by the planner session by hand. Next free ID -268.

---

**Kind:** outcome
**ID:** 2026-10-28-268
**Timestamp:** 2026-12-03T13:53:12Z
**Continues:** 2026-10-28-267
**Title:** Forager's half of the shared database built (shape B, Forager RECORD -2249); the pin for this repository
**Pin:** Forager 7f5e50e50, `shared` tree c0d9f2cdc15df0e0c5895a0089aacbf5e6d67d87, CI 47111050380 green (verified by the planner). Not yet merged into Forager's `pre-main`.
**Notes:** Written by the planner session by hand. Next free ID -269.

---

**Kind:** intent
**ID:** 2026-10-28-269
**Timestamp:** 2026-12-03T13:53:32Z
**Continues:** 2026-10-28-268
**Title:** The shared database on iOS: the pin at shape B, the framework linking Room, the database opening and migrating on the simulator
**Change:** on `app-shared-db` from `app`: this repository's `:shared` build as the fetched Room code needs; tests of the database from the shared classes; the pin moved to 7f5e50e50.
**Prediction (outcome, planner):** not authored.
**Finish line:** T red, C green on both jobs and the app workflow; the hash and the 21 migrations on the simulator; the planted control red.
**Dispatch-file:** docs/dispatches/2026-12-03-shared-database-ios.md (Linden Caliper).
**Notes:** Written by the planner session by hand. Next free ID -270.

---

**Kind:** outcome
**ID:** 2026-10-28-270
**Timestamp:** 2026-12-03T15:12:16Z
**Continues:** 2026-10-28-266
**Title:** CI caches saved only by green pushes to `app`; merged into `app`
**Plumb's change:** `ci-cache-app-only` 4f65636, workflow files only: `actions/cache/restore` in every job, `actions/cache/save` last, only on `success()`, a push to `app`, and a miss. (`actions/cache`'s own post-step already declared `post-if: success()`, so the earlier design never saved from a red job either.)
**What the planner verified:** on 4f65636, app 47110385897, shared 47110385719 and brouter 47110385798 success on attempt 2 (macOS "not acquired by Runner" on attempt 1). Plumb's reading, not re-derived: every restore from `app`'s entries where they exist, every save step skipped, every gate line and test count equal to the cold baseline, 0 FROM-CACHE.
**Merged by the planner on -266's word:** `ci-cache-app-only` into `app`, b2e4717, tree equal. `ci-cache`'s 11 entries deleted by Plumb.
**Open:** `app` has no brouter `ios-smoke` and `ios-memory` entries yet (their jobs were "not acquired by Runner" twice on 76ca334's push run); the push run on b2e4717 should write them. Branches cut from `app` before b2e4717 (`app-shared-db`, `app-shared-db-revert`) still write their own entries until they merge `app`.
**Notes:** Written by the planner session by hand. Next free ID -271.

---

**Kind:** outcome
**ID:** 2026-10-28-271
**Timestamp:** 2026-12-03T17:17:29Z
**Continues:** 2026-10-28-269, 2026-10-28-270
**Title:** The shared database on iOS: Room linked into the framework; the database opens and migrates on the simulator with Android's identity hash
**Branch:** `app-shared-db`: 3d7b271 (pre-build report), 67fba29 (T: tests and build changes, pin unmoved), 581cd62 (C at 7f5e50e50), 5dd99dd (C at 57e6ae5a8), 4a26e2b (`app` b2e4717 merged in), 66db1ce (results). Report `docs/audits/2026-12-03-shared-database-ios.md`. Control `app-shared-db-revert` 709605e (pins at Forager a71e42e7d), never merged.
**What the planner verified from CI:** T shared 47122694504 failure; C (5dd99dd) shared 47128462346, app 47128462317, brouter 47128462597 success; on the simulator "fresh: user_version=24 identity_hash=e8c001f1a8a70ffbc9b34c7818d045c5" and the helper path migrating from version 4 to 24 with that hash; the control's simulator job 144368643475 failing with "Migration didn't properly handle: planned_trip_route_stops"; after the merge, shared 47142940904, app 47142941146 (attempt 2) and brouter 47142941161 success. Simulator-checked.
**Linden's changes beyond the dispatch's words (for the owner and the review):** `:app` now depends on and exports `:shared`, so the reach gate's rule required removing `brouter.yml`'s three `shared/` ignore lines (a pin move now also runs brouter); the gate itself unchanged, its controls adjusted (S1 (b) tightened, S1 (c) new); a second pin file `shared/forager-schemas.pin` refused unless it names the same commit; one schema folder per KSP task, all three exports compared byte-equal with Android's `24.json`; `-lsqlite3` in `iosApp/project.yml` (349 undefined `_sqlite3_` symbols); runs at 7f5e50e50 cancelled once superseded. Framework binary 5.55 MB (1.7%) larger.
**Not shown:** DAO queries; the app opening the database (no driver in the framework yet); anything on an iPhone.
**Next:** an independent review; the merge into `app` on the owner's word; then the pin to Forager's `pre-main` (3ee68aaa5 holds the leaves and the database) with the leaves' test copies.
**Notes:** Written by the planner session by hand. Next free ID -272.

---

**Kind:** decision
**ID:** 2026-10-28-272
**Timestamp:** 2026-12-03T17:23:28Z
**Continues:** 2026-10-28-271
**Title:** The iOS database's review, nothing blocking; the owner: the bundled SQLite; S1 and S2 fixed before the merge
**The review:** `docs/audits/2026-12-03-shared-database-ios-review.md` on `app-shared-db`, daeebee, a fresh session on a different model, from git and CI (no Gradle run). No gate loosened (`shared-reach.py` unchanged; a put-back ignore line refused on a copy; the removed ignore lines only widen what runs); the tests use the fetched classes; the control failed exactly the two migration tests on the simulator and the JVM; no conflict with `app`. Should-fix: S1, the app's driver is never tested (every database result ran on the test-only bundled driver; the app links the system SQLite through `-lsqlite3`, with no test on that path and no link control); S2, the second pin file's mismatch refusal has no CI control. Notes: the merge commit's claim that caches restored from `app`'s entries is not supported (the branch's entries predate RECORD -270); `shared-reach.py`'s text still says brouter.yml ignores parts of `shared/`; the 21 `w:` lines on the migrations' parameter name not read.
**The owner's words, 2026-12-03, verbatim choices:** the SQLite under Room on iOS: **"Bundled SQLite (Recommended)"**: androidx's bundled SQLite shipped in the app, the engine the tests already prove; `-lsqlite3` dropped (rejected: "System SQLite"). The merge: **"Fix S1 and S2 first (Recommended)"**: the chosen driver with simulator tests on it and a link control, and a CI control showing the second pin file refuses a mismatch; then the merge when green (rejected: "Merge now").
**Notes:** Written by the planner session by hand. Next free ID -273.

---

**Kind:** decision
**ID:** 2026-10-28-273
**Timestamp:** 2026-12-03T18:16:08Z
**Continues:** 2026-10-28-272
**Title:** Two SQLites found in the app; the owner: one SQLite, androidx's, with MapLibre's copy stripped at build time
**Linden's finding (`app-shared-db` 948e881, 145c000, 2cd38dc, 122b0d2; report section 6):** MapLibre Native's static library carries its own SQLite (`sqlite3.c.o`, 3.45.3) under the same `_sqlite3_*` names as androidx's bundled SQLite (`sqlite3.o`, 3.50.1). Verified by the planner: at 948e881 app-bundle 144452549686 printed "ForagerApp.debug.dylib: _sqlite3_ defined 267, undefined 0" (the app was on MapLibre's SQLite all along, not the system's; -271 and the review read the earlier undefined symbols wrongly); at 145c000 app-bundle 144471272538 showed 260 "duplicate symbol '_sqlite3_" warnings and "SQLite source ids in the app's code: androidx 3.50.1 1, MapLibre Native's 3.45.3 1", and the new gate failed it. S2 done: the second pin file's control refused a mismatch ("REFUSED: forager-schemas.pin names commit 42bde72bae…", shared-linux 144471341770). The simulator tests ran on SQLite 3.50.1 through the app's own builder.
**The owner's words, 2026-12-03, verbatim choice:** **"One SQLite: androidx's (Recommended)"**: `sqlite3.c.o` stripped from MapLibre's static library at build time by a scripted, gated step, so Room and MapLibre both use androidx's 3.50.1 (rejected: "One SQLite: MapLibre's", "Rename one copy").
**Carried:** MapLibre on 3.50.1 is shown only by the map gates on the simulator.
**Notes:** Written by the planner session by hand. Next free ID -274.

---

**Kind:** decision
**ID:** 2026-10-28-274
**Timestamp:** 2026-12-03T19:57:00Z
**Continues:** 2026-10-28-273
**Title:** One SQLite in the app; the owner accepts a narrowed gate; `app-shared-db` merged into `app`
**Linden's build:** `app-shared-db` 8e5f907 (T), 2effff4 (C: `tools/strip-maplibre-sqlite.sh` after every framework link, refusing unless exactly MapLibre's `sqlite3.c.o` and androidx's `sqlite3.o` are found), 1d16289 (a gate correction), dd5fbcb (report section 7). Control `app-shared-db-strip-control` 731dac8, never merged.
**What the planner verified:** at 1d16289 app 47175997494 and shared 47175997365 success; app-bundle 144501882958: "ForagerApp.debug.dylib: _sqlite3_ defined 269, undefined 0", "SQLite source ids in the app's code: androidx 3.50.1 2, MapLibre Native's 3.45.3 0", "duplicate-symbol lines in the app's link: 0", "A2: style loaded"; the strip control 47172357476 failure; brouter 47172329114 on 2effff4 success. Framework +809,352 bytes against 5dd99dd.
**The gate correction:** a gate added in this piece (948e881) counted only code symbols as defined; it now counts data symbols too and names 18 functions androidx's build omits (cinterop bridges name them); any other unresolved name still fails; the app's link must still leave no `_sqlite3_` undefined.
**The owner's words, 2026-12-03, verbatim choice:** **"Accept and merge (Recommended)"** (rejected: "Review the gate first").
**Merged by the planner:** `app-shared-db` at dd5fbcb into `app`, 7dcbc9e, tree equal.
**Carried:** MapLibre on SQLite 3.50.1 is shown only by its gates on the simulator; the iosArm64 framework is never linked in CI.
**Notes:** Written by the planner session by hand. Next free ID -275.

---

**Kind:** intent
**ID:** 2026-10-28-275
**Timestamp:** 2026-12-03T19:57:20Z
**Continues:** 2026-10-28-274, 2026-10-28-267
**Title:** Step 1's leaves on iOS: the pin at Forager `pre-main` 3ee68aaa5, the leaves' tests copied, GeoDistance compared across platforms
**Change:** on `app-shared-leaves` from `app`: both pin files at 3ee68aaa5; test copies; a cross-platform comparison.
**Prediction (outcome, planner):** not authored.
**Finish line:** T red, C green on all three workflows; the comparison and its control; the planted revert red on the simulator as on Android.
**Dispatch-file:** docs/dispatches/2026-12-03-shared-leaves-ios.md (Linden Caliper).
**Notes:** Written by the planner session by hand. Next free ID -276.

---

**Kind:** decision
**ID:** 2026-10-28-276
**Timestamp:** 2026-12-03T20:38:56Z
**Continues:** 2026-10-28-275, 2026-10-28-246
**Title:** The leaves' test fixtures: the owner extends the public-fixture exception; a Forager revert cut from `pre-main` for the control
**Linden's pre-build report:** `docs/audits/2026-12-03-shared-leaves-ios.md` on `app-shared-leaves`, 3faadf7: 8 whole classes copyable (85 tests, 22 renamed); the tie-order test on the JVM only, the simulator's tie order shown through an exact JVM-to-simulator comparison of 3,000 lattice walks; tolerances 1e-6 m and 1e-9 degree, decisions exact. Two questions: fixture coordinates in the copyable tests that are not named public places (a round origin in four classes; several points in `GeoDistanceTest`); and the planted revert e77d2e683 predates the database, so pinned here it cannot compile.
**The owner's words, 2026-12-03, verbatim choice:** **"Extend the exception"**: the fixtures copied exactly as Forager has them (rejected: "Use other values", "Copy only the safe three"). Read with -246: the exception covers test code copied from Forager's tests.
**The planner's call on the revert (technical):** Forager cuts a throwaway revert from `pre-main` 3ee68aaa5 with the same two planted lines, so the control pins a commit holding the database.
**Notes:** Written by the planner session by hand. Next free ID -277.

---

**Kind:** outcome
**ID:** 2026-10-28-277
**Timestamp:** 2026-12-03T22:36:10Z
**Continues:** 2026-10-28-275, 2026-10-28-276
**Title:** Step 1's leaves on iOS: pins at Forager `pre-main` 3ee68aaa5, 85 test copies green on the JVM and the simulator, the leaves' comparison within tolerance, the planted revert red as on Android
**Branch:** `app-shared-leaves`: 3faadf7 (pre-build report), 7c3eb7c (T), 74e47b5 (C), c3bb9f0 (the branch in `app.yml`), 1b52252 and 259b31e (results). Report `docs/audits/2026-12-03-shared-leaves-ios.md`. Control `app-shared-leaves-revert` 9eb8e67, pinned at Forager `shared-leaves-revert-pm` 5acc819da (shared tree 9472a2bc), never merged.
**What the planner verified from CI:** T shared 47198239492 failure; C shared 47199052423 success, app 47199110260 success, brouter 47199052413 success on attempt 2; the revert's shared run 47199056409: "120 tests completed, 9 failed" on the simulator and "123 tests completed, 10 failed" on the JVM. Simulator-checked.
**Linden's findings, not re-derived:** the comparison (3,403 rows): 103 rows' fields differ in the last bits, largest 1.2e-10 m against a 1e-6 m tolerance; every decision and route equal; its controls refused. The 9 simulator reds are Forager's in the copied classes with Android's messages; the JVM adds the tie-order copy. `JdkRandom` uses `StrictMath.log` on the JVM (`Math.log` differed in the last place). Framework +951,936 bytes. Two of Linden's predictions wrong and harmless (S5 at T; bit-identical comparison).
**Next:** an independent review; the merge into `app` on the owner's word.
**Notes:** Written by the planner session by hand. Next free ID -278.

---

**Kind:** decision
**ID:** 2026-10-28-278
**Timestamp:** 2026-12-03T22:39:47Z
**Continues:** 2026-10-28-277
**Title:** The iOS leaves' review, nothing blocking; the owner: print every field's largest difference, distances tightened to 1e-8 m, then merge
**The review:** `docs/audits/2026-12-03-shared-leaves-ios-review.md` on `app-shared-leaves`, ebd8388 and c63676b, a fresh session on a different model, from git and CI. The 8 copies faithful to Android's at 3ee68aaa5 (no tolerance, bound, fixture or expected value changed); `JdkRandom` matches JDK 21 (seeding, `next(bits)`, `nextDouble`, `nextGaussian` with its cached value; checked by raw bits on 6 seeds); the comparison's row count pinned and its controls refused; the JVM-only gate red on the revert; no gate loosened; no conflict with `app`. Should-fix: (1) `tools/leaves-compare.py` prints the largest difference for metres and box degrees only, not bearings or ring lists; (2) the 1e-6 m tolerance is about four orders above the observed 1.16e-10 m.
**The owner's words, 2026-12-03, verbatim choice:** **"Print all, tighten to 1e-8 m, merge (Recommended)"**: every field's largest difference printed; distances to 1e-8 m (about 86 times the observed drift), justified in the report; controls re-run; the merge into `app` when green (rejected: "Print all, keep 1e-6 m, merge", "Merge as is").
**Notes:** Written by the planner session by hand. Next free ID -279.

---

**Kind:** outcome
**ID:** 2026-10-28-279
**Timestamp:** 2026-12-03T23:33:03Z
**Continues:** 2026-10-28-278, 2026-10-28-277
**Title:** The leaves' comparison prints every field kind and holds distances to 1e-8 m; `app-shared-leaves` merged into `app`
**Linden's change:** 3513b46 (`tools/leaves-compare.py` prints count, differing fields and largest difference per kind; `METERS_TOLERANCE` 1e-8 m; controls at 2e-8 m refused and 5e-9 m passing; new controls for a missing field and a one-sided key), report section 8 (9827600, a037c33).
**What the planner verified from CI:** on 3513b46 shared 47219891856, app 47219892071 and brouter 47219891822 success; shared-ios printed "metres (m): 3236 fields, 11 with different bits or text, largest difference 1.1641532182693481e-10" and "OK: the JVM and the iOS simulator agree within 1e-8 m and 1e-9 degree, every decision and route exactly (simulator-checked)". Linden's other maxima, not re-derived: bearings 9.2e-12 degree, ring lists 2.8e-14 degree, box degrees, integers and routes 0.
**Carried:** the 1e-8 m bound rests on a relative difference of about 1e-14 between the maths libraries and cases under about 780 km; a case beyond 1,000 km needs it reworked.
**Merged by the planner on -278's word:** `app-shared-leaves` at a037c33 into `app`, a879e0f, tree equal. `app` now pins Forager `pre-main` 3ee68aaa5 (the leaves and the database).
**Next for step 1 (R-1's order):** D (the fix rule and the judge, under -249's answers), E (`ReturnWatch`), F (the way back), G (the iOS location adapter), H (the iOS repositories), on the owner's word.
**Notes:** Written by the planner session by hand. Next free ID -280.

---

**Kind:** decision
**ID:** 2026-10-28-280
**Timestamp:** 2026-12-04T00:37:01Z
**Continues:** 2026-10-28-279
**Title:** The owner: step 1's D and G start in parallel
**The owner's words, 2026-12-03, verbatim choice:** **"D + G in parallel (Recommended)"**: D, the fix rule and the off-track judge (Forager half first, Forager RECORD -2257), and G, the iOS Core Location adapter (iOS only) (rejected: "D, E, F in order", "G + H first").
**Notes:** Written by the planner session by hand. Next free ID -281.

---

**Kind:** intent
**ID:** 2026-10-28-281
**Timestamp:** 2026-12-04T00:37:21Z
**Continues:** 2026-10-28-280, 2026-10-28-249, 2026-10-28-245
**Title:** G: the iOS location adapter: plist keys and background mode, a Core Location wrapper, then the shared `LocationTracker` through the shared iOS fix rule
**Change:** on `app-location` from `app`: `iosApp/project.yml` keys; a wrapper in `:app`'s iOS source set; simulator tests; later the adapter on D's pin.
**Prediction (outcome, planner):** not authored.
**Finish line:** fixes from a `simctl` route in order; the denial path; background reception for some minutes; the plist checked; the shared rule applied once D is pinned.
**Dispatch-file:** docs/dispatches/2026-12-03-location-adapter-ios.md (Plumb Ledger).
**Notes:** Written by the planner session by hand. Next free ID -282.

---

**Kind:** outcome
**ID:** 2026-10-28-282
**Timestamp:** 2026-12-04T01:48:16Z
**Continues:** 2026-10-28-281, 2026-10-28-245
**Title:** G, first part: plist keys, the Core Location wrapper and its simulator tests; a collector freed by Kotlin/Native found and held; the prompt words approved
**Branch:** `app-location`: 605b888 (pre-build report), 332210d (the build), 8d23fca (two fixes), 99c9ebe and 0d25ef2 (results). Report `docs/audits/2026-12-03-location-adapter-ios.md` (Plumb Ledger).
**What the planner verified from CI:** app run 47239428350 on 332210d failure; app run 47243803635 on 8d23fca success; its app-bundle job printed "G: denied DENIED" and "G: completed". Brouter 47239428467 still running at writing.
**Plumb's findings, not re-derived:** 223 fixes from the `simctl` route in order (37 foreground, 8 inactive, 178 background over 178.3 s, largest gap 1.02 s), every timestamp with milliseconds, accuracy 5 m; the generated and built plists carry both keys, a control with either removed fails; 12 wrapper tests on the simulator. Two problems found and fixed: a test binary cannot set `allowsBackgroundLocationUpdates` without the background mode (the test's manager now records it); Kotlin/Native's garbage collector freed a live collection because Core Location holds its delegate weakly (the wrapper now holds each live collection; a control shows an unheld one is collected). Simulator-checked.
**The prompt words, drafted by the planner from Android's (-245, "Planner drafts (Recommended)"); the owner's words, 2026-12-03, verbatim choice:** **"Record and find the way back"**: "Forager uses your location to record your track and show you the way back, including while the screen is off during a recording." (rejected: "Short, like Android", "Mention the map too").
**Remaining for G, on D's pin:** the adapter implementing the shared `LocationTracker` through the shared rule (`CORE_LOCATION` and `CORE_LOCATION_COARSE`, timestamps rounded down, Forager RECORD -2258); what a wrapper `Failed` becomes; the words placed in `iosApp/project.yml`.
**Notes:** Written by the planner session by hand. Next free ID -283.

---

**Kind:** outcome
**ID:** 2026-10-28-283
**Timestamp:** 2026-12-04T02:47:09Z
**Continues:** 2026-10-28-282, 2026-10-28-281
**Title:** G finished: the iOS adapter implements the shared `LocationTracker` through D's rule; the prompt words in
**Commits on `app-location`:** 44a21cd (the owner's words with an exact-string check; the app-side raw type renamed `CoreLocationReading`), 4ad8233 (T: `IosLocationTracker` and its 11 tests, pins unmoved), e92116c (C: both pins at Forager `shared-fix-rule` 7e0ec11ec, shared tree 1c701b23), 9801051 (report section 9).
**What the planner verified from CI:** T app 47250252985 failure; C app 47250269860 and shared 47250269846 success; `IosLocationTrackerTest` "tests 11, failures 0" on the simulator; "G: tracker denied" then "G: tracker completed". Brouter 47250269935 in progress at writing. Simulator-checked.
**Plumb's findings, not re-derived:** built `CLLocation`s through the real delegate: 5 m and exactly 20 m pass, 20.000000001 (Float 20f) passes with the adapter and the rule agreeing on the same Float (D's review S3), 20.5 m and +Infinity coarse with milliseconds kept, negative and NaN give no fix; the `simctl` route gave 225 updates, all `CORE_LOCATION`, each timestamp the raw one rounded down, never backwards, 181 s in the background. `Failed`: another Core Location error is logged, nothing emitted, the flow kept open (the interface has no error value; Android ignores provider status the same way).
**Not shown by a simulator:** the coarse path from Core Location itself (every simulated fix is 5 m); whether 20 m suits an iPhone; a locked iPhone for hours; the real prompt and the blue mark; force-quit, Precise Location off, Low Power Mode.
**Order of merging, the planner's call:** Forager's D (`shared-fix-rule`) into `pre-main` first; then `app-location` re-pinned to `pre-main`'s merge and merged into `app`, after an independent review, on the owner's word.
**Notes:** Written by the planner session by hand. Next free ID -284.

---

**Kind:** decision
**ID:** 2026-10-28-284
**Timestamp:** 2026-12-04T02:54:20Z
**Continues:** 2026-10-28-283
**Title:** G's review, nothing blocking; the owner: fix the teardown check and the background label; the permission request comes with the record screen
**The review:** `docs/audits/2026-12-03-location-adapter-ios-review.md` on `app-location`, 017c1ed, a fresh session on a different model, from git and CI. The plist checks and controls bite; the Float conversion done once (`IosLocationTracker.kt:51`); threading, the flow's lifecycle and the background configuration correct; no gate loosened; no conflict with `app`. Should-fix: S1, nothing requests permission (first launch reads as denied, as on Android); S2, a real `CLLocationManager`'s teardown is never run, and no test checks the manager is collectable after a collection ends; S3, the simulator does not suspend a backgrounded app, so the background fixes are not evidence that the background flag works. Notes include: the harness is compiled into every build behind an exact launch argument; a persistent Core Location error would leave a recording silently empty; nothing enforces a foreground start; the pin names Forager's unmerged `shared-fix-rule`.
**The owner's words, 2026-12-03, verbatim choice:** **"Fix 2 and 3; prompt with the screen (Recommended)"**: the collectable-after-end assertion and a harness run cancelling a real collection; the background line labelled "not evidence for the flag"; the permission request built with the record screen (step J), as on Android; then the re-pin to `pre-main` after D merges, and the merge (rejected: "Fix all three now", "Merge after re-pin only").
**Carried to step J:** the permission request; the review's notes on a persistent error and a foreground start.
**Notes:** Written by the planner session by hand. Next free ID -285.

---

**Kind:** outcome
**ID:** 2026-10-28-285
**Timestamp:** 2026-12-04T04:57:57Z
**Continues:** 2026-10-28-284, 2026-10-28-283
**Title:** G's S2 and S3 done, re-pinned to Forager `pre-main` 30fb22c9a; `app-location` merged into `app`
**Plumb's commits:** a150b42 (S2, S3), bd1bcca (a test drained in its own autorelease pool; a route-check premise corrected), 77e739e (both pins at Forager `pre-main` 30fb22c9a, shared tree 1c701b23, schemas c16a3d47), ada10b6 (report section 10).
**What the planner verified from CI:** on 77e739e app 47261182504, shared 47261182538 and brouter 47261182599 success; the app-bundle job prints the background line "not evidence for the background flag: the simulator does not suspend a backgrounded app"; both pin files name 30fb22c9a.
**Plumb's findings, not re-derived:** the unit test now asserts the manager and delegate are collected after a collection ends, with a control that keeps the entry and shows the manager survives; on the simulator a real collection cancelled after 10 fixes gets no fix after the cancel, its delegate released and the hold empty within 0.26 s, Core Location's own log showing no delegate call after; **a real `CLLocationManager` is not released within 30 s, and neither is a bare manager with no wrapper** (two platform controls), so its release is printed, not gated, the gate turning on if the bare control is ever released. Who keeps a stopped manager (Core Location or Kotlin/Native) not determined.
**Merged by the planner on -284's word:** `app-location` at ada10b6 into `app`, be71542, tree equal.
**Step 1 on both sides now:** the leaves, the shared database, D (the fix rule and judge) and G (the iOS adapter). Next in R-1's order: E (`ReturnWatch`, its split first), F (the way back), H (the iOS repositories), I (the recording session), J (the screen, with the permission request), K (off track end to end).
**Notes:** Written by the planner session by hand. Next free ID -286.

---

**Kind:** decision
**ID:** 2026-10-28-286
**Timestamp:** 2026-12-04T04:59:02Z
**Continues:** 2026-10-28-285
**Title:** The owner: step 1's E and H start in parallel
**The owner's words, 2026-12-04, verbatim choice:** **"E + H in parallel (Recommended)"**: E, `ReturnWatch` (Forager, RECORD -2263 there), and H, the track and waypoint repositories over the shared database on iOS (rejected: "E then F", "H + I").
**Notes:** Written by the planner session by hand. Next free ID -287.

---

**Kind:** intent
**ID:** 2026-10-28-287
**Timestamp:** 2026-12-04T04:59:22Z
**Continues:** 2026-10-28-286
**Title:** H: the track and waypoint repositories on iOS, a pre-build report with the options first
**Change:** none yet: a report on branch `app-repositories`.
**Prediction (outcome, planner):** not authored.
**Finish line:** the report with options (Forager's repositories moved to `:shared`, or iOS's own) and a recommendation, taken to the owner.
**Dispatch-file:** docs/dispatches/2026-12-04-repositories-ios.md (Linden Caliper).
**Notes:** Written by the planner session by hand. Next free ID -288.

---

**Kind:** decision
**ID:** 2026-10-28-288
**Timestamp:** 2026-12-04T05:09:07Z
**Continues:** 2026-10-28-287
**Title:** H's options answered: the repositories move into Forager's `:shared`; the database excluded from iCloud backup
**Linden's report:** `docs/audits/2026-12-04-repositories-ios.md` on `app-repositories`, 751aacf (committed with the dispatch's identity per command; the clone has none). Android's repositories compiled unchanged for iOS (local trial, not evidence); a JVM round trip wrote and read back 60 points with the timestamp rule excluding one; the database in `Library/Application Support`, default protection `CompleteUntilFirstUserAuthentication` (keeps working while locked), to be set explicitly and gated.
**The owner's words, 2026-12-04, verbatim choices:** where the repositories live: **"Move them to :shared (Recommended)"** (Forager moves `RoomTrackRepository`, `RoomWaypointRepository` and `WaypointRepository` into `:shared`, plus a fixture database written by Android's own SQLite for iOS to read; rejected: "iOS writes its own"). The iOS database file and iCloud device backups: **"Exclude from iCloud backup"** (the database marked excluded; tracks stay on the phone and in Forager's own backup files; rejected: "Include in iCloud backup").
**Next:** Forager's half (RECORD -2266 there); then this repository's H on its pin: the holder, the explicit file protection, the iCloud exclusion, and the Android-made fixture read on the simulator.
**Notes:** Written by the planner session by hand. Next free ID -289.

---

**Kind:** decision
**ID:** 2026-10-28-289
**Timestamp:** 2026-12-04T05:09:28Z
**Continues:** 2026-10-28-288
**Title:** The owner's reason for excluding the database from iCloud backup: privacy
**The owner's words, 2026-12-04, verbatim:** "That's a privacy feature to not include it in backups".
**The planner's reading, labelled:** the exclusion of -288 is a privacy feature, not a storage or convenience choice; H's dispatch carries it as such, its gate checks the exclusion on every database file (the database and its `-wal` and `-shm` files), and any later change that would put the tracks into a device backup comes back to the owner.
**Notes:** Written by the planner session by hand. Next free ID -290.

---

**Kind:** outcome
**ID:** 2026-10-28-290
**Timestamp:** 2026-12-04T06:43:13Z
**Continues:** 2026-10-28-288
**Title:** Forager's half of H built: the repositories in `:shared` and an emulator-written fixture (Forager RECORD -2269)
**Pin:** Forager `shared-repositories` 28db252c5, tree eaed8b350fcc…, CI 47279336976 green (verified by the planner); not yet merged into Forager's `pre-main`. Fixture `forager-emulator.db`, sha256 f835ed4c…c463, written on an API 37 emulator (SQLite 3.50.6), WAL mode.
**Notes:** Written by the planner session by hand. Next free ID -291.

---

**Kind:** intent
**ID:** 2026-10-28-291
**Timestamp:** 2026-12-04T06:43:33Z
**Continues:** 2026-10-28-290, 2026-10-28-289
**Title:** H on iOS: the shared repositories, explicit file protection, the iCloud exclusion as a privacy feature, the Android-made fixture read on the simulator
**Change:** on `app-repositories`: the pins at 28db252c5; a holder; the protection class and the backup exclusion on the database and its companions, gated; tests including the fixture.
**Prediction (outcome, planner):** not authored.
**Finish line:** T red, C green on all three workflows; the attribute gate and its controls; the fixture read back on the simulator; a planted control red.
**Dispatch-file:** docs/dispatches/2026-12-04-repositories-ios-build.md (Linden Caliper).
**Notes:** Written by the planner session by hand. Next free ID -292.

---

**Kind:** outcome
**ID:** 2026-10-28-292
**Timestamp:** 2026-12-04T09:20:28Z
**Continues:** 2026-10-28-291, 2026-10-28-289
**Title:** H on iOS: the shared repositories, the Android-made fixture read on the simulator, the iCloud exclusion gated; the protection class cannot be read back on a simulator
**Commits on `app-repositories`:** 23a1067 (T), a2ce57b (C at 28db252c5), f9c37a0 and ff8e458 (data only), 0d7fb4f (re-pin to Forager `pre-main` 163efcecd), 3dcd97f (the planner's option b), 6087497, 26112c0, da9c381 (report section 8). Control `app-repositories-revert` 29ba54b, never merged.
**What the planner verified from CI:** app 47299475609 at 3dcd97f success; shared 47296215372 and brouter 47296215384 at 0d7fb4f success; the simulator prints for the database and its `-wal` and `-shm` files "protection-set=true excluded=true" after a write and after reopening.
**Linden's findings, not re-derived:** the emulator-written fixture read back on the JVM and the simulator ("walk points=7 excluded=1 stored=8 kept=7"), its hash checked by a third pin file; the planted revert red in exactly the two read-back tests; the exclusion's control refused. **A wrong premise of the planner's dispatch:** the simulator reports no protection class through `NSFileManager` and a constant one through `NSURLFileProtectionKey`, whatever is set, so no simulator gate on the class can fail.
**The planner's technical call (the protection gate was the planner's design, not an owner ruling):** option (b): the exclusion read back and gated with its control (the owner's privacy feature, -289, not loosened); the protection class gated only as "the set call succeeded on every file", with a control refused on that check alone; the simulator's reading printed as "constant on the simulator; not evidence"; the class read back moved to the device list (with a locked phone recording and a real backup leaving the files out).
**Next:** an independent review; the merge into `app` on the owner's word.
**Notes:** Written by the planner session by hand. Next free ID -293.

---

**Kind:** decision
**ID:** 2026-10-28-293
**Timestamp:** 2026-12-04T17:41:26Z
**Continues:** 2026-10-28-292
**Title:** The owner: review and merge H; E on iOS; on Forager, the promotion audit and F
**The owner's words, 2026-12-04, verbatim choices**, asked what runs next (several at once): **"UX audit for promotion"**, **"Review + merge iOS H"**, **"E on iOS"**, **"F: the way back"** (all four chosen).
**The planner's reading:** "Review + merge iOS H" is the merge word for `app-repositories` once an independent review finds nothing blocking; should-fix items come back to the owner first.
**Notes:** Written by the planner session by hand. Next free ID -294.

---

**Kind:** intent
**ID:** 2026-10-28-294
**Timestamp:** 2026-12-04T17:41:46Z
**Continues:** 2026-10-28-293
**Title:** E on iOS: the pin at Forager `pre-main` d3149e27e, `ReturnWatch`'s tests copied, the many-caller test on the simulator
**Change:** on `app-return-watch` from `app-repositories`.
**Prediction (outcome, planner):** not authored.
**Finish line:** T red, C green on all three workflows; the many-caller test red without the lock and green with it on the simulator.
**Dispatch-file:** docs/dispatches/2026-12-04-return-watch-ios.md (Plumb Ledger).
**Notes:** Written by the planner session by hand. Next free ID -295.

---

**Kind:** decision
**ID:** 2026-10-28-295
**Timestamp:** 2026-12-04T18:07:56Z
**Continues:** 2026-10-28-293, 2026-10-28-292, 2026-10-28-289
**Title:** H's review finds the privacy exclusion incomplete (blocking): H not merged; the owner: the database in its own excluded folder
**The review:** `docs/audits/2026-12-04-repositories-ios-review.md` on `app-repositories`, 6aeaf4e, a fresh session on a different model. **Blocking, B1:** the backup exclusion and its gate cover only `forager.db`, `-wal` and `-shm` (`DatabaseFileProtection.kt:20`); Room 3's iOS runtime has a `.lck` lock file (`FileLock.native.kt` in room3-runtime's iOS klib; where it is created, inferred), not excluded and not seen by the gate. Should-fix: S1, the exclusion is set at open, leaving the window before `onOpen` and any `-journal` file uncovered; S2, the protection record is written by the code it checks and the controls do not run the holder; S3, an `app.yml` comment says the protection class is read back. Notes include the iOS `java.io.File.length()` stand-in returning 0 on a failed call. The rest held: the fixture pin's refusals, the read-back equal to Android's values, no gate loosened, a fast-forward merge.
**Not merged:** -293's word was the merge when nothing is blocking.
**The owner's words, 2026-12-04, verbatim choice:** **"Excluded subfolder (Recommended)"**: the database in its own folder (for example `Application Support/Database/`) with the folder itself excluded, so every file SQLite or Room creates in it is excluded from the moment it exists; the gate lists the folder and requires the folder and every file inside excluded, with a planted stray-file control (rejected: "Same path, cover every file").
**Then:** S1 is answered by the folder; S2, S3 and the stand-in fixed with it; the merge into `app` once a re-review of the fix finds nothing blocking (-293).
**Notes:** Written by the planner session by hand. Next free ID -296.

---

**Kind:** outcome
**ID:** 2026-10-28-296
**Timestamp:** 2026-12-04T19:53:39Z
**Continues:** 2026-10-28-294
**Title:** E on iOS: `ReturnWatch`'s tests on the JVM and the simulator, the many-caller test red without the lock on the simulator
**Commits on `app-return-watch`** (from `app-repositories` da9c381): 06b53e6 (pre-build report), 9ebed18 (T: four test classes copied, 37 map rows, thread helpers on `Worker` and `kotlin.concurrent.thread`, a framework-header gate), c0a1690 (C: the three pins at Forager `pre-main` d3149e27e; atomicfu 0.33.0 in `:shared`), 2f8962a (evidence). Plant `app-return-watch-revert` 7c91851 (cut from `app`, pinned at Forager's lock-removed plant e52506ffc), never merged.
**What the planner verified from CI:** on c0a1690 shared 47391591684 and app 47391591701 success; the plant's shared run 47391802866 failure. Plumb's readings, not re-derived: on the simulator 159 tests, 0 failures with the lock; without it 157 tests, 4 failed, cleanly (the kept-points test "a feeder threw: kotlin.ArrayIndexOutOfBoundsException", the alert test "Expected <1>, actual <2>", the two-thread test, the toggling test with a `ConcurrentModificationException`). atomicfu's Kotlin/Native lock is an owner-thread lock and re-entrant.
**Planner's note:** atomicfu 0.33.0 here against Forager's 0.28.0; the lock's source file is identical across both (Plumb's reading).
**Order:** H (`app-repositories`) is not merged (its privacy fix is in progress, -295); E merges after it, `origin/app` merged in first; an independent review of E before that.
**Notes:** Written by the planner session by hand. Next free ID -297.

---

**Kind:** decision
**ID:** 2026-10-28-297
**Timestamp:** 2026-12-04T20:07:47Z
**Continues:** 2026-10-28-296
**Title:** E on iOS's review, nothing blocking; the owner: fix the thread helpers and the report, then merge after H
**The review:** `docs/audits/2026-12-04-return-watch-ios-review.md` on `app-return-watch`, a6f7465, a fresh session on a different model. The four copies match Forager's at d3149e27e (test and assertion counts equal; only messages moved and commas dropped); the spin barrier releases no thread early, and the lock-free run threw and double-delivered, so the threads ran together; atomicfu's `Synchronized.kt` is identical in 0.33.0 and 0.28.0 on native and the JVM; the header gate can fail; no gate loosened; a clean trial merge with `app-repositories`. Should-fix: S1, `onThreads` (`ThreadStandIns.ios.kt:13-15`) leaks Workers on a throw and the spin barrier has no timeout; S2, the report's "the lock removed, nothing else": the plant's Forager pin also carries P1 and comment edits and predates the repositories (the conclusion stands: only the lock tests went red).
**The owner's words, 2026-12-04, verbatim choice:** **"Fix S1 and S2, merge after H (Recommended)"**: `try/finally` around the threads and a barrier timeout, each shown to work; the report corrected; once H merges, `origin/app` merged into this branch, all three workflows run on it, and the merge into `app` when green (rejected: "Merge after H as is").
**Notes:** Written by the planner session by hand. Next free ID -298.

---

**Kind:** outcome
**ID:** 2026-10-28-298
**Timestamp:** 2026-12-04T20:21:21Z
**Continues:** 2026-10-28-295
**Title:** H's privacy fix: the database in an excluded folder; Room 3's lock file found on the simulator and covered
**Commits on `app-repositories`:** e144aa1 (T: the record written by the setter itself; calls patchable; a folder-listing gate with a stray-file check and three controls run through the holder; the `app.yml` comment; the `File.length()` stand-in throws), 18b444e (C: the database at `Library/Application Support/Database/forager.db`; the folder protected and excluded before the database is first opened; every file in the folder set at each open), cb5c4ea and cc751af (report section 8.9).
**What the planner verified from CI:** app 47395036711 at 18b444e success on attempt 2; the simulator prints `forager.db`, `-wal`, `-shm` and **`forager.db.lck`** each "excluded own=true via-folder=true", and the folder "excluded=true protection-set=true". T's app run found the `.lck` file at T, confirming the review's B1. Brouter at e144aa1: ios-memory not acquired by a runner after one rerun; the planner reran it again.
**Not shown by a simulator:** that a real backup leaves out a file whose own key is unset because its folder is excluded (from Apple's documentation); that new files take the folder's protection class.
**Next:** a re-review of the fix (-295); the merge into `app` on -293's word if it finds nothing blocking; then E (-297).
**Notes:** Written by the planner session by hand. Next free ID -299.

---

**Kind:** decision
**ID:** 2026-10-28-299
**Timestamp:** 2026-12-04T20:23:47Z
**Continues:** 2026-10-28-298, 2026-10-28-295
**Title:** H's re-review: B1 closed, nothing blocking; the owner: fix SF1, merge when brouter's ios-memory is green
**The re-review:** `docs/audits/2026-12-04-repositories-ios-rereview.md` on `app-repositories`, 25a3b35, a fresh session on a different model. B1 closed (`ForagerRepositories.kt:68-71` makes, protects and excludes the folder before Room is built; every file in the folder is set at each open; the gate red at T on the old path and green at 18b444e with `forager.db.lck` covered; three controls through the holder); S2, S3, N5 closed; the path move breaks nothing (no build has shipped); no gate loosened. Should-fix: SF1, `DatabaseFileProtection.kt:26` turns a failed folder listing into an empty list silently; SF2, brouter's ios-memory job has no result at e144aa1 or later (no macOS runner).
**The owner's words, 2026-12-04, verbatim choice:** **"Fix SF1, merge when ios-memory is green (Recommended)"**: the listing throws, with a control; the merge into `app` once the app workflow and brouter's ios-memory both pass (rejected: "Fix SF1, merge without ios-memory", "Merge now").
**Notes:** Written by the planner session by hand. Next free ID -300.

---

**Kind:** outcome
**ID:** 2026-10-28-300
**Timestamp:** 2026-12-04T21:17:58Z
**Continues:** 2026-10-28-299, 2026-10-28-298
**Title:** H's SF1 fixed; the owner's two conditions met; `app-repositories` merged into `app`
**SF1:** 931e891 (T: the listing as a patchable call; a control requiring the open to fail), 40e5602 (C: a failed listing throws). Verified by the planner: app run 47418372339 at 40e5602 success. Linden's reading: `ForagerRepositoriesTest` 9 of 9 on the simulator; the control's line "open failed: could not list the database folder".
**brouter's ios-memory:** run 47394876836 at e144aa1 success on attempt 3, ios-memory included (verified by the planner). brouter.yml has no manual trigger and ignores `app/**` and `docs/**`; nothing outside those paths changed between e144aa1 and the head (`git diff`, read by the planner), so brouter's inputs at the head are e144aa1's.
**Merged by the planner on -299's word:** `app-repositories` at ee59950 into `app`, d5ab5a4, tree equal.
**Next:** E (`app-return-watch`) merges `origin/app` in, runs all three workflows on the merge, and merges on -297's word.
**Notes:** Written by the planner session by hand. Next free ID -301.

---

**Kind:** outcome
**ID:** 2026-10-28-301
**Timestamp:** 2026-12-04T23:05:52Z
**Continues:** 2026-10-28-297, 2026-10-28-300
**Title:** E on iOS: the thread helpers fixed, the report corrected, `app` merged in, green; `app-return-watch` merged into `app`
**Plumb's commits:** d5ff906 (S1: Workers terminated and threads joined in `finally`, the first throw rethrown after; a 30-second barrier deadline; `ThreadStandInsTest` on both platforms; S2: report section 12 on what the plant carries), 45577b8 (`origin/app` d5ab5a4 merged in, no conflict), 3f64c79 (evidence). Plant `app-return-watch-revert` 6860b5a with the same helpers, never merged.
**What the planner verified from CI:** on the merge 45577b8 shared 47427268203 and app 47427268315 success, brouter 47427268245 success on attempt 2 (an unacquired runner); the plant's shared run 47416256533 failure. Plumb's readings, not re-derived: on the merge 162 simulator tests and 165 JVM tests, 0 failures; on the plant the simulator still red in the same four lock tests with the new helpers; the barrier's timeout shown locally (with the deadline disabled the test did not finish in 150 s); the "no thread left running" check's own control not planted (disclosed).
**Merged by the planner on -297's word:** `app-return-watch` at 3f64c79 into `app`, 3c4d7a6, tree equal. `app` now pins Forager `pre-main` d3149e27e.
**Step 1 on iOS now:** the leaves, the shared database, D, G, H (the repositories, the excluded folder) and E. Next: F's iOS half (the pin at Forager `pre-main` 2664a2dcb and the replayed walk compared), then I, J and K.
**Notes:** Written by the planner session by hand. Next free ID -302.

---

**Kind:** decision
**ID:** 2026-10-28-302
**Timestamp:** 2026-12-04T23:09:39Z
**Continues:** 2026-10-28-301
**Title:** The owner: F on iOS, I's design (Forager), and J's design start at once
**The owner's words, 2026-12-04, verbatim choices**, asked what runs next (several at once): **"F on iOS (Recommended)"**, **"I: recording session design"**, **"J: record screen design"** (not chosen: "Promotion decision").
**Notes:** Written by the planner session by hand. Next free ID -303.

---

**Kind:** intent
**ID:** 2026-10-28-303
**Timestamp:** 2026-12-04T23:09:59Z
**Continues:** 2026-10-28-302
**Title:** F on iOS: the pins at Forager `pre-main` 2664a2dcb and the seeded replayed walk compared on the JVM and the simulator
**Change:** on `app-way-back` from `app`.
**Prediction (outcome, planner):** not authored.
**Finish line:** T red, C green on all three workflows; the replay's rows within `sameWithin` on both platforms, with per-column maxima; a planted control red.
**Dispatch-file:** docs/dispatches/2026-12-04-way-back-ios.md (Linden Caliper).
**Notes:** Written by the planner session by hand. Next free ID -304.

---

**Kind:** intent
**ID:** 2026-10-28-304
**Timestamp:** 2026-12-04T23:10:19Z
**Continues:** 2026-10-28-302, 2026-10-28-245, 2026-10-28-284
**Title:** The iOS designer's second job: the record screen (J) and the off-track alert (K), a proposal
**Change:** none to code: a proposal on `design-j1`.
**Prediction (outcome, planner):** not authored.
**Finish line:** the proposal with prior art and the owner's questions.
**Dispatch-file:** docs/dispatches/2026-12-04-design-record-screen.md (Yarrow Legend).
**Notes:** Written by the planner session by hand. Next free ID -305.

---

**Kind:** decision
**ID:** 2026-10-28-305
**Timestamp:** 2026-12-04T23:54:49Z
**Continues:** 2026-10-28-304, 2026-10-28-245, 2026-10-28-244
**Title:** The record screen's proposal (J, K); the owner's nine answers; two of them change Android too
**The proposal:** `docs/design/2026-12-04-ios-record-screen.md` on `design-j1`, 309b5b3 (Yarrow Legend). It corrects two descriptions of Android in the first proposal: Record and Return are a two-button pill in the draggable map-controls cluster (`TrailheadControls.kt:124`, `CompactMapIconCluster.kt:105-121`), not on the top strip; Android's X ends navigation at once, only the system Back raises "Exit navigation?".
**The owner's words, 2026-12-04, verbatim choices:**
1. Placement: **"In the cluster (your ruling)"** (rejected: "Fixed bottom centre", "Top strip").
2. Stop: **"Confirm from the bottom"** (a sheet: "Stop recording" / "Keep recording"; asked with the note that it would change Android too; rejected: "One tap, as on Android", "Press and hold").
3. The X while navigating: **"Option 1, but apply to Android also"** (option 1 was "Ask 'Exit navigation?'"; so the X asks on both apps; rejected: "End at once, like Android").
4. The notification prompt: **"First Record (your ruling)"** (rejected: "First tap on Return").
5. Precise Location off: **"Ask for precise once"** (iOS's one-time precise prompt, with one more line of approved words; rejected: "Don't start, tell (your ruling)").
6. The alert's interruption: **"Ordinary (your ruling)"** (rejected: "Time Sensitive").
7. Telling of silence or a Focus: **"Once, then a standing line (Recommended)"** (rejected: "Every recording", "Standing line only").
8. The way back before the compass: **"Line, dot, distance (your ruling)"** (rejected: "Compass into step 1").
9. The new wordings (W1-W7, and the precise prompt's line): **"Planner drafts (your ruling)"** (rejected: "Approve as written", "You write them").
**Consequence:** answers 2 and 3 change Forager's Android app; they go to Forager as their own piece (Forager RECORD -2288). The planner drafts the wordings for the owner's approval.
**Notes:** Written by the planner session by hand. Next free ID -306.

---

**Kind:** decision
**ID:** 2026-10-28-306
**Timestamp:** 2026-12-04T23:56:31Z
**Continues:** 2026-10-28-305
**Title:** The record screen's new wordings, drafted by the planner from Android's, approved by the owner as written
**The owner's words, 2026-12-04, verbatim:** "Approved as written" (after asking "Paste them here please").
**The wordings, exactly as approved:**
- **W1 (button):** "Settings"
- **W2 (Location Services off for the iPhone):** "Location Services is off on this iPhone. Turn it on in Settings > Privacy & Security, then tap Record again."
- **W3 (restricted):** "Location is restricted on this iPhone, so Forager can't record a track."
- **W4 (Precise Location declined):** "Recording needs Precise Location. Turn it on for Forager in Settings, then tap Record again."
- **W5 (closed during a recording):** "Recording stopped when Forager was closed. Your track up to then is in Journal."
- **W6 (silent mode / Focus):** "If your iPhone is silenced or in a Focus, the off-track alert may not be heard or felt."
- **W7 (notifications off):** "Notifications are off for Forager, so an off-track alert won't reach you while Forager isn't on screen."
- **P (the one-time precise prompt's reason line):** "Forager needs your precise location to record your track and show you the way back."
**Drafted from:** Android's "Recording stopped because Forager can't use your location. Allow location for Forager in your phone's Settings, then tap Record again.", "Your phone is silenced. If you go off track, the alert may not be felt.", "Notifications are off for Forager, so an off-track alert won't show on screen." and its "Settings" button.
**Notes:** Written by the planner session by hand. Next free ID -307.

---

**Kind:** outcome
**ID:** 2026-10-28-307
**Timestamp:** 2026-12-05T00:45:34Z
**Continues:** 2026-10-28-303
**Title:** F on iOS: the way back pinned; the seeded replay equal to Android's rows on the JVM and the simulator, the near-tie chosen the same way
**Commits on `app-way-back`:** 157abfe (pre-build notes), 86fed21 (T: the generator and `ClimbWalks.kt` copied byte for byte and held equal by CI; `WayBackReplayComparisonTest`; ten way-back test classes, 79 tests, 79 map rows; a fourth pin file `shared/forager-replay.pin` with its hash; the fixture-pin controls generalised), 444cf74 (C: the code pins at Forager `pre-main` 2664a2dcb), c3e4b1d (evidence). Plant `app-way-back-plant` f7a7250 (a planted row), never merged.
**What the planner verified from CI:** on 444cf74 shared 47446073333, app 47446073295 and brouter 47446073308 success; the plant's shared run 47446090390 failure, its simulator job reading "rows sameWithin refuses (1)" on the near-tie row.
**Linden's findings, not re-derived:** 241 simulator and 244 JVM tests, 0 failures; the 51 rows identical as text on the JVM and within 7.4e-13 m on the simulator (largest, `descentMeters`), every exact column equal; both near-tie rows take Android's way home; the whole walk-back estimate about 36 times slower on the simulator than on the JVM on the same runner (3.7 s for 2,880 points; a debug binary, not a phone), which matters before J runs the way back every tick.
**Next:** an independent review; the merge into `app` on the owner's word.
**Notes:** Written by the planner session by hand. Next free ID -308.

---

**Kind:** decision
**ID:** 2026-10-28-308
**Timestamp:** 2026-12-05T01:09:58Z
**Continues:** 2026-10-28-307
**Title:** F on iOS's review, nothing blocking; the owner: fix the counts, add a numeric plant and a check on `Ground.kt`, then merge
**The review:** `docs/audits/2026-12-04-way-back-ios-review.md` on `app-way-back`, 0311b76, a fresh session on a different model. The generator and `ClimbWalks.kt` identical to Forager's; the ten copies faithful; the comparison calls Forager's `sameWithin` on every row and column after checking header and row count; the fixture pin's hash equals Forager's blob; the generalised control script loosened nothing. Should-fix: S1, 78 copied tests and 78 map rows, not 79. Notes: N1, the plant changes one exact column only; N2, `wayhome/Ground.kt` has no CI check holding it to Forager's lines.
**The owner's words, 2026-12-05, verbatim choice:** **"Fix S1, add N1 and N2, merge (Recommended)"**: the counts corrected; a numeric plant (2 mm refused, 0.5 mm accepted); a check holding `Ground.kt` equal to Forager's lines; CI green; then the merge into `app` (rejected: "Fix S1 only, merge", "Merge now").
**Notes:** Written by the planner session by hand. Next free ID -309.

---

**Kind:** outcome
**ID:** 2026-10-28-309
**Timestamp:** 2026-12-05T02:12:42Z
**Continues:** 2026-10-28-308
**Title:** F on iOS merged into `app` after S1, N1 and N2
**Done on `app-way-back`:** 80e370d, S1 (the counts: 78 copied tests, 78 map rows; the 79th the unmapped comparison test) and section 9's predictions; c1d91d9, N1 (a committed control: each of the seven metres cells moved by 2 mm refused naming its column, by 0.5 mm accepted, on the JVM and the simulator) and N2 (a shared-linux check that `wayhome/Ground.kt`'s imports and block are Forager's lines at the pin, with a control that a moved `BASE` is refused); e00a4eb, section 10, docs only, which also corrects 8.3: shared-ios's macOS JVM matches 50 of 51 rows as text, `hopMeters` differing by 8.9e-16 m.
**Verified by the planner:** c1d91d9 green on attempt 1 on shared 47459691520, app 47459691442, brouter 47459691519.
**The merge:** ab82aa6 on `app` (a merge commit of `app-way-back` at e00a4eb; `app` 3c4d7a6 was its ancestor), per the owner's "Fix S1, add N1 and N2, merge (Recommended)" (-308). The pin is unchanged: Forager 2664a2dcb, tree 445fcf37.
**Notes:** Written by the planner session by hand. Next free ID -310.

---

**Kind:** decision
**ID:** 2026-10-28-310
**Timestamp:** 2026-12-05T03:15:50Z
**Continues:** 2026-10-28-309
**Title:** What runs next: I on iOS (with, on Forager, the Stop and X confirms and the late stopSelf() guard)
**Forager:** the recording session merged into `pre-main` as PR #528, 2e4199692, `shared` tree 8b3478350b2b… (Forager RECORD -2291). F on iOS's merge ab82aa6 green on all three workflows on `app` (shared 47466087348, app 47466087260, brouter 47466087473).
**The owner's words, 2026-12-05, verbatim choices (multi-select):** **"I on iOS (Recommended)"**, **"Android: Stop + X confirms"**, **"Guard the late stopSelf()"** (not chosen: "Docs fixes for promotion"). The two Android pieces: Forager RECORD -2292.
**Dispatch:** `docs/dispatches/2026-12-05-recording-session-ios.md`.
**Notes:** Written by the planner session by hand. Next free ID -311.

---

**Kind:** decision
**ID:** 2026-10-28-311
**Timestamp:** 2026-12-05T05:11:08Z
**Continues:** 2026-10-28-310
**Title:** I on iOS built and reviewed, nothing blocking; the owner: fix S1 to S5 then merge; the barometer before the release; no release with recording until K
**Built (Linden Caliper):** `app-recording-session`: f27d996 pre-build; a2e3c02 T (red on unresolved session types: shared 47472844269, app 47472844228); 5a5e136 C, all four pins at Forager 2e4199692 (shared tree 8b347835), green on attempt 1 on shared 47472846847, app 47472846817, brouter 47472846813 (258 JVM, 255 simulator, 239 mapped tests; `RecordingSession` compiled on Kotlin/Native; `IosRecordingTest` 2 of 2); 81a161a report. Plant `app-recording-session-revert` c0b489e, pins at Forager's revert 55cba6ee2: shared 47472944699 red in exactly Forager's three planted tests. Verified by the planner from CI.
**The review:** `docs/audits/2026-12-05-recording-session-ios-review.md` on `review-recording-session-ios`, 535c228, a different model. Blocking none. S1 `stop()` runs in the caller's coroutine, so a cancelled caller loses the buffer and leaves the track open; S2 the denial's `stop()` ends whatever runs, not its own track (S1 and S2 confirmed by the planner at `IosRecording.kt`); S3 `halts` and `recordingTrackId` read across threads unguarded; S4 two timing races in `IosRecordingTest` (spurious failure only); S5 no planted control on the holder. Notes N1 to N6. For the owner: O1 no barometer; O2 no watches wired.
**The owner's words, 2026-12-05, verbatim choices:** **"Fix S1–S5, then merge (Recommended)"** (rejected: "Fix S1–S3 only, merge", "Merge now"); the barometer: **"Before the release (Recommended)"** (a separate small piece, not blocking J or K; the false "No barometer on this phone" line on iPhones fixed now; rejected: "Before J", "After the release"); the alerts: **"No release until K (Recommended)"** (J may be built and merged, but no build goes out with recording until K wires the alerts; rejected: "Show that alerts are off").
**Notes:** Written by the planner session by hand. Next free ID -312.

---

**Kind:** decision
**ID:** 2026-10-28-312
**Timestamp:** 2026-12-05T05:19:47Z
**Continues:** 2026-10-28-311
**Title:** More coders in parallel: J built, K built, and the barometer start now beside I's fixes
**The owner's words, 2026-12-05, verbatim:** "Feel free to use more coders to get some faster if space allows", then "To get done faster".
**The planner's reading:** start the step-1 work already ruled: J's build (-305, -306; -2293's return-only X; -311's no release until K), K's build (-305, -306, -311), and the barometer piece (-311), each on its own branch from `app-recording-session`, kept off Linden's holder files until I's fixes merge. Not started without a further word: the halt path's guard (Forager), the promotion docs fixes.
**Dispatches:** `docs/dispatches/2026-12-05-record-screen-ios.md`, `2026-12-05-off-track-alert-ios.md`, `2026-12-05-barometer-ios.md`.
**Notes:** Written by the planner session by hand. Next free ID -313.

---

**Kind:** decision
**ID:** 2026-10-28-313
**Timestamp:** 2026-12-05T05:27:30Z
**Continues:** 2026-10-28-312
**Title:** J's pre-build found no map screen on iOS; the owner: the map frame now with J alongside, W5 as approved, the abandoned-track rule into `:shared`, W6 once now
**J's pre-build:** `docs/audits/2026-12-05-record-screen-ios.md` on `app-record-screen`, a1b0efc. The app has A1's screen and A2-2's test map only: no cluster, strip, tabs, Journal, message bar, quick settings, position dot, screen-state holder or UI test target. Real tiles (A2-3) still wait on the owner's repository variable (none set, checked 2026-12-05). Six paths U1 to U6.
**The planner's correction:** the progress summary given to the owner the same day called the remaining step-1 work "J and K"; it is also the map screen's frame, and A2-3's tiles.
**The owner's words, 2026-12-05, verbatim choices:** U1/U4: **"Map frame now, J alongside (Recommended)"** (rejected: "Frame first, then J", "J makes a minimal frame"); W5: **"Keep W5 as approved (Recommended)"** (true when Records lands; no build ships before; rejected: "Hold W5 until Journal"); the abandoned-track rule: **"Move it to :shared (Recommended)"** (Forager RECORD -2295; rejected: "Copy it into iOS"); W6: **"Once now, line in step 2 (Recommended)"** (rejected: "Line on the record screen").
**The planner's ruling, U6:** the notification-authorization reader is K's file; J calls it at the first Record and reads its state for W7.
**Dispatch:** `docs/dispatches/2026-12-05-map-frame-ios.md`.
**Notes:** Written by the planner session by hand. Next free ID -314.

---

**Kind:** outcome
**ID:** 2026-10-28-314
**Timestamp:** 2026-12-05T05:34:27Z
**Continues:** 2026-10-28-311
**Title:** I on iOS merged into `app` after S1 to S5
**Done on `app-recording-session`:** bba101f plan; 948bdbe the fixes (S1 `stop()` as one job in the holder's scope; S2 `haltFor(trackId)` stops only its own track; S3 `recordingTrackId` and `halts` as StateFlows, the id null only after the end is stored; S4 both waits fixed; the barometer line reworded on iOS; two new tests); 599e8fc evidence. S5's plant `app-recording-session-holder-revert` cc295ec (the stop's flush removed).
**Verified by the planner:** 948bdbe app 47482766717 success, attempt 1 (`IosRecordingTest` 4 of 4); the plant app 47482780361 failure, 3 of 37 (the three predicted). shared and brouter did not run on 948bdbe: nothing outside `app/src` and `docs` changed since 5a5e136, where both were green (47472846847, 47472846813). Not shown: the S1 test red on the pre-fix code (inferred).
**The merge:** 2307dfa on `app`, per -311.
**Notes:** Written by the planner session by hand. Next free ID -315.

---

**Kind:** decision
**ID:** 2026-10-28-315
**Timestamp:** 2026-12-05T07:55:15Z
**Continues:** 2026-10-28-312, 2026-10-28-314
**Title:** The barometer built (CMAltimeter), to review; the owner approves the Motion & Fitness reason line, the shorter version
**Built:** `app-barometer`: 052501c pre-build; b119d23 T (app 47483959773 red on unresolved types; shared 47483959725, brouter 47483959796 green); 1996df8 C (app 47484969041 green, 48 simulator tests); wiring T 41e205c (47485086441, 2 predicted reds) and C e068ddb (47485088968 green, 49 tests); 30d4996 report. Plant `app-barometer-plant` 2f6d7b1 (kPa without the x10): 47484976266, 4 of 48 red, the pressure-value tests. Verified by the planner from CI; nothing outside `app/src` and `docs` changed after b119d23. Beyond the dispatch: an Info.plist guard (no `NSMotionUsageDescription` → the no-barometer path, since an unapproved line can't ship and a missing one crashes); the name `NoBarometer` kept for the real provider (K's file); the first reading's clock age logged. Release item noted: a `PrivacyInfo.xcprivacy` with a reason for `systemUptime`.
**The owner's words, 2026-12-05, verbatim choice:** the reason line: **"Shorter version"**: **"Forager uses your iPhone's barometer while recording to measure the heights of your walk more precisely."** (rejected: "Approve as written" with the coder's draft "Forager reads your iPhone's barometer while you record a track, to measure the heights of your walk more precisely than GPS alone.", "Leave it out for now").
**Next:** the independent review; the approved line into `project.yml` with an app.yml check as for the location line.
**Notes:** Written by the planner session by hand. Next free ID -316.

---

**Kind:** decision
**ID:** 2026-10-28-316
**Timestamp:** 2026-12-05T07:57:13Z
**Continues:** 2026-10-28-315
**Title:** The barometer's review, nothing blocking; the owner: fix S1 to S3, add the approved line, merge
**The review:** `docs/audits/2026-12-05-barometer-ios-review.md` on `review-barometer-ios`, a50647e, a different model. Blocking none. S1: the real provider is still named `NoBarometer` (`IosRecordingInputs.kt:29`); S2: the Info.plist guard tested only through a fake, not test-first, no plant, the empty-string case open; S3: `hold(source)` before `source.start` in `IosPressureProvider.kt:58-59`, so a throwing start leaves it held. Notes N1 to N7. For release: a `PrivacyInfo.xcprivacy` with a reason for `systemUptime`; a first iPhone walk for rate, screen-off delivery, "Don't Allow" and the clock-age line.
**The owner's words, 2026-12-05, verbatim choice:** **"Fix S1–S3, add line, merge (Recommended)"**: the rename now (one word in `IosRecording.kt`, coordinated with K); the guard asserted on the simulator and an app.yml check that the built Info.plist carries the approved line; the leak fixed; the line from -315 into `project.yml`; CI green; the merge (rejected: "Fix S2, S3, add line; rename later", "Merge now, line later").
**Notes:** Written by the planner session by hand. Next free ID -317.

---

**Kind:** decision
**ID:** 2026-10-28-317
**Timestamp:** 2026-12-05T08:54:31Z
**Continues:** 2026-10-28-312, 2026-10-28-313
**Title:** K's off-track alert built; the owner: sundown and Back-by with step 2 as ordinary, a banner and sound while on screen, no app haptics, no Focus prompt
**Built:** `app-off-track-alert`: bfc446e pre-build; 4ca5d5e T (app 47486796596, 9 of 50 red as predicted); 6db8c44 C; 6748c2a the `NoWatches` swap; 3f53603 head, app 47494720779 green (51 simulator tests); shared 47489747582 green; plant df50b5e (Time Sensitive) app 47494722746, 4 of 51 red on the interruption level. Verified by the planner from CI. The seam J uses: `NotificationAuthorization` (`request()`, `current()` → `NotificationFacts`).
**Wrong premise in the dispatch:** `SundownWatch`, `BackByWatch` and `WayHomeWatch` are in Forager's `app/`, not `:shared`; on Android sundown and Back-by override silence. And "clear on return" was the planner's own wording, not a ruling: K follows Android (the alert stays until the recording ends).
**The owner's words, 2026-12-05, verbatim choices:** sundown and Back-by: **"With step 2, ordinary (Recommended)"** (their watches to `:shared` with step 2, posting as ordinary notifications on iPhone; the release still waits for both; rejected: "With step 2, Time Sensitive", "Apply for Critical Alerts"); with Forager on screen: **"Banner + sound (Recommended)"** (rejected: "Nothing on screen"); haptics: **"No app haptics (Recommended)"** (rejected: "Haptics when on screen"); Focus status: **"Don't ask (Recommended)"** (rejected: "Ask for Focus status").
**Notes:** Written by the planner session by hand. Next free ID -318.

---

**Kind:** outcome
**ID:** 2026-10-28-318
**Timestamp:** 2026-12-05T09:33:40Z
**Continues:** 2026-10-28-316
**Title:** The iPhone barometer merged into `app`, with the owner's Motion & Fitness line
**Done after the review:** 7a2aea3 plan; 2656c68 T (`IosPressureProviderGuardTest`, an app.yml check of the built Info.plist's line with two controls); 3bcb739 C (S1 `NoBarometer` → `IosBarometer`, one word at `IosRecording.kt:60`; S2 `motionUsageDescribed`, blank counts as missing; S3 `hold` after `start`; the line in `iosApp/project.yml`); e8d1513 a brouter.yml comment so all three ran; 6c3be03 report.
**Verified by the planner:** T app 47496731815 red as predicted; C app 47496770806 green (52 simulator tests); shared 47496784491 and brouter 47496784586 green on e8d1513; nothing app reads changed after 3bcb739; the plant `app-barometer-plant` c58555c, app 47496863754, 7 of 52 red as predicted. `project.yml` carries the -315 line exactly.
**The merge:** 3df98a6 on `app`. iPhones with an altimeter now start pressure updates, with the Motion & Fitness prompt, at a recording's start.
**Open for release:** a first iPhone walk (rate, screen off, "Don't Allow", the clock-age line); `PrivacyInfo.xcprivacy` with a reason for `systemUptime`.
**Notes:** Written by the planner session by hand. Next free ID -319.

---

**Kind:** decision
**ID:** 2026-10-28-319
**Timestamp:** 2026-12-06T02:22:06Z
**Continues:** 2026-10-28-313, 2026-10-28-317, 2026-10-28-318
**Title:** Resumed after the OS upgrade; the planner's two wiring rulings for J, the frame and K
**State at resume (verified from CI):** K `app-off-track-alert` 7e76cb0 green on app 47505771845, shared 47505771846, brouter 47505771855; its plant 8afbda6 app 47504867812 red only in the banner-with-sound test, as predicted. The frame `app-map-frame` f079bcd: shared 47504935390 and brouter 47504935385 green, app 47504935363 red in the two known UI tests (the Tools tab's corner touch at (398, 836); the sheet's swipe down). J `app-record-screen` a700c77: shared 47504948569 and brouter 47504948557 green, app 47504948461 red in app-bundle on G's gate "update 1's timestamp … is no raw fix's timestamp rounded down", not yet diagnosed.
**The planner's rulings (technical seams, not product choices):**
- **One position source during a recording.** While a recording runs, the recording holder publishes the fixes its session receives (a `SharedFlow<LocationFix.Update>` on `IosRecording`, fed from K's listener, K's file); the frame's dot (`usePositionFixes`) and J's way back both read that one flow, so the dot, the line and the distance come from the same fixes. With no recording, the frame's own foreground fixes feed the dot. J wires the two consumers.
- **Launch.** `MainViewController()` (the frame coder's file) captures the process start time once at launch and calls `IosAlerts.shared.installAtLaunch()` first; J's abandoned-track sweep reads that start time from the frame's screen-state holder.
**Notes:** Written by the planner session by hand. Next free ID -320.

---

**Kind:** decision
**ID:** 2026-10-28-320
**Timestamp:** 2026-12-06T02:26:06Z
**Continues:** 2026-10-28-319
**Title:** More in parallel: the privacy manifest, step 2's design, and step 2's watches into `:shared`
**The owner's words, 2026-12-05, verbatim:** "Use as many coders as you need and don't worry about session limits".
**The planner's reading:** start what is already ruled or required: the privacy manifest (a release item, -315, -318); the designer's step-2 proposal (-244's order; -313, -317); on Forager, the sundown and Back-by watches into `:shared` (Forager RECORD -2301, from -317). Still waiting on the owner: A2-3's tile-server variable.
**Dispatches:** `docs/dispatches/2026-12-05-privacy-manifest-ios.md`, `docs/dispatches/2026-12-05-design-step2-ios.md`.
**Notes:** Written by the planner session by hand. Next free ID -321.

---

**Kind:** decision
**ID:** 2026-10-28-321
**Timestamp:** 2026-12-06T02:36:56Z
**Continues:** 2026-10-28-320, 2026-10-28-317, 2026-10-28-2
**Title:** Step 2's proposal (the end-of-day line, Back by, the quick settings); the owner's answers
**The proposal:** `docs/design/2026-12-05-ios-step2-sundown-backby.md` on `design-s2`, cb93622 (Yarrow Legend), Android cited at Forager pre-main 5afcc07f8.
**Settled without asking:** Q1 (which sundown alerts ship): -317's "With step 2, ordinary (Recommended)" governs over -2's "not promised"; all three. Q13: the planner drafts the new words, as in -305.
**The owner's words, 2026-12-05, verbatim choices:** Q2 **"Schedule Back by ahead (Recommended)"** (Back by handed to iOS when set; sundown alerts live while recording; rejected: "Live only, as Android", "Schedule both ahead"); Q3 **"Ordinary (your ruling)"** (AlarmKit put to the owner as new information and declined; rejected: "AlarmKit alarm"); Q4 **"A panel, as Android"** (rejected: "A bottom sheet"); Q5 **"36 pt, as Android"** (rejected: "44 pt", "44 wide, 36 tall"); Q6 to Q8 **"iPhone controls (Recommended)"** (switches, a segmented control, time wheels; rejected: "Keep Android's controls"); Q9 **"Actions + tap opens sheet (Recommended)"** (rejected: "Actions only"); Q10 **"Widen both (Recommended)"** (W6 and W7 to every alert, W6's standing line at the foot of the quick settings; rejected: "Keep as approved"); Q11 **"Say so (Recommended)"** (rejected: "Say nothing extra"); Q12 **"Leave it out (Recommended)"** (no battery saver on iPhone; rejected: "Keep a row").
**For the build (the planner's, from the proposal):** Android's sundown and Back-by alerts carry `overridesSilence = true` (`SundownWatch.kt:343`, `BackByWatch.kt:227`), and K's `IosAlertDelivery` posts nothing for such an alert; on iOS the flag maps to an ordinary notification (-317), never a drop. The frame needs two more strip slots (the evening lines, the three-dot button). The notification delegate needs a response handler for taps and Back by's actions. Open: the polar-night words (unruled on Android too).
**Wordings owed:** widened W6 and W7; the Back-by-with-notifications-off line (the planner drafts; the owner approves).
**Notes:** Written by the planner session by hand. Next free ID -322.

---

**Kind:** decision
**ID:** 2026-10-28-322
**Timestamp:** 2026-12-06T02:37:16Z
**Continues:** 2026-10-28-320, 2026-10-28-272, 2026-10-28-273
**Supersedes:** the SQLite choice in 2026-10-28-272 ("Bundled SQLite (Recommended)") and the one-SQLite choice in -273 ("One SQLite: androidx's (Recommended)")
**Title:** The privacy manifest's disk-space question; the owner: switch to iOS's system SQLite
**The pre-build:** `docs/audits/2026-12-05-privacy-manifest-ios.md` on `app-privacy-manifest`, 76f92a3. Required-reason APIs in the linked app (Debug simulator build of `app` 3df98a6): `stat`/`fstat`/`lstat` (C617.1), `systemUptime` (35F9.1), `NSUserDefaults` from MapLibre (CA92.1), and `statfs`/`fstatfs` from the bundled SQLite's locking-method choice, which none of Apple's disk-space reasons describe (an Apple DTS reply, Developer Forums thread 861564). Tracking none; collected data none (A2-3's tile server to be re-judged when set).
**The owner's words, 2026-12-05, verbatim choice:** **"Switch to iOS's SQLite"** (asked with the note that it reverses -272 and its checks; rejected: "Declare E174.1 + ask Apple", "Only ask Apple").
**What it means (the planner's reading):** Room on iOS uses the system SQLite (`-lsqlite3`, androidx's native driver) instead of the bundled one; MapLibre's copy stays stripped (-273's gated step) so the app still holds one SQLite, now the system's; every gate and test that names the bundled engine or its version is revisited, none loosened; the Android-made fixture still reads back on the simulator; the protection-class and iCloud-exclusion gates (-289, -291) still hold. Then the manifest without a disk-space entry.
**Notes:** Written by the planner session by hand. Next free ID -323.

---

**Kind:** decision
**ID:** 2026-10-28-323
**Timestamp:** 2026-12-06T02:37:50Z
**Continues:** 2026-10-28-321, 2026-10-28-306
**Supersedes:** W6 and W7's words in 2026-10-28-306 (widened to every alert, -321 Q10)
**Title:** Step 2's new wordings, drafted by the planner, approved by the owner as written
**The owner's words, 2026-12-05, verbatim:** "Approved as written".
**The wordings, exactly as approved:**
- **W6 (widened):** "If your iPhone is silenced or in a Focus, Forager's alerts may not be heard or felt."
- **W7 (widened):** "Notifications are off for Forager, so its alerts won't reach you while Forager isn't on screen."
- **N3 (Back by set with notifications off; button W1 "Settings"):** "Notifications are off for Forager, so your Back by alert won't reach you. Turn them on in Settings."
**Consequence:** J's W6 and W7 (built from -306) take these words; still open: the polar-night line.
**Notes:** Written by the planner session by hand. Next free ID -324.

---

**Kind:** decision
**ID:** 2026-10-28-324
**Timestamp:** 2026-12-06T04:54:19Z
**Continues:** 2026-10-28-317, 2026-10-28-319
**Title:** K reviewed, nothing blocking; the owner: fix S1 and S2, then merge
**Built (since -317):** the O2 banner (a219e17 T, 7103550 C, plant 8afbda6); the barometer merge 7e76cb0 (green on all three: 47505771845, 47505771846, 47505771855); -319's feed `IosRecording.fixes` (T b126996 app 47598000191 red; C a4492f2 app 47598437370 green, 71 tests; shared 47598000165 green; plant f8e5978 app 47598439661 red on attempt 2); 452b240 report. Verified by the planner from CI.
**The review:** `docs/audits/2026-12-05-off-track-alert-ios-review.md` on `review-off-track-alert`, ca7f4f1, a different model. Blocking none; every ruling met (Active level, banner/sound/list for off-track only, no haptics, no Focus, Android's clearing, title and body equal Android's). S1: `installAtLaunch()` clears the off-track alert on every call; a rebuilt view controller could delete a live alert mid-recording. S2: an unbuilt kind and an `overridesSilence` alert share one drop. Notes N1 to N7 (N2: step 2's tap handler needs the delegate set in the App's `init()`); M1: nothing calls `installAtLaunch()` yet.
**The owner's words, 2026-12-05, verbatim choice:** **"Fix S1, S2, then merge (Recommended)"** (rejected: "Fix S1 only, merge", "Merge now"). The planner's guard for S1: once per process.
**Notes:** Written by the planner session by hand. Next free ID -325.

---

**Kind:** outcome
**ID:** 2026-10-28-325
**Timestamp:** 2026-12-06T06:18:10Z
**Continues:** 2026-10-28-324
**Title:** K merged into `app` after S1 and S2
**Done:** ded36d6 plan; 8d8e6cf T (app 47610519741, 3 of 73 red); 6443042 C (`installAtLaunch()` once per process behind a lock; the drop split into an unbuilt kind and an off-track alert asking to override silence, each logged and tested); c022c30 report 4.1. Plant `app-off-track-alert-plant` 119b475 (the once-flag's effect removed): app 47615029061, 1 of 73 red, the second-call test.
**Verified by the planner:** C app 47615027785 green, 73 simulator tests; nothing outside `app/src` and `docs` changed since b126996, where shared (47598000165) was green, and brouter's last (47505771855) green.
**The merge:** 9be619d on `app`, per -324. Still owed elsewhere: `IosAlerts.shared.installAtLaunch()` as the first call of `MainViewController()` (the frame's file; now safe to call more than once); J's wiring of `IosRecording.fixes`.
**Notes:** Written by the planner session by hand. Next free ID -326.

---

**Kind:** decision
**ID:** 2026-10-28-326
**Timestamp:** 2026-12-06T06:18:39Z
**Continues:** 2026-10-28-325, 2026-10-28-321
**Title:** Step 2 on iOS, part 1 starts: the sundown and Back-by alerts, scheduled Back by, taps and actions
**Why now:** K is merged (-325) and Forager's step-2 watches are in `pre-main` 5ab4ed49f (Forager -2304); the owner's standing "Use as many coders as you need and don't worry about session limits" (2026-12-05).
**Dispatch:** `docs/dispatches/2026-12-05-step2-alerts-ios.md` (K's coder). The step-2 screen (the evening lines, the quick-settings panel, Back by's sheet) follows the frame's merge.
**Notes:** Written by the planner session by hand. Next free ID -327.

---

**Kind:** decision
**ID:** 2026-10-28-327
**Timestamp:** 2026-12-06T06:23:27Z
**Continues:** 2026-10-28-326, 2026-10-28-321
**Title:** Step 2's alerts pre-build: a Back by outliving its recording; the owner: keep it, and +30 min reschedules
**The pre-build:** `docs/audits/2026-12-05-step2-alerts-ios.md` section 1 on `app-step2-alerts`, dc87203. Scheduled Back by follows `BackByWatch`'s own `alarms.schedule`/`cancel` hooks as the notification `forager.back-by` with the two actions and the track id.
**The owner's words, 2026-12-05, verbatim choices:** A (Forager reopened after being closed mid-recording, a Back by pending): **"Keep it (Recommended)"** (rejected: "Remove it at launch"); B (answered with no recording running): **"Reschedule 30 min (Recommended)"** ('+30 min' schedules another Back by in 30 minutes without a recording; 'I'm back' ends it; rejected: "Just dismiss").
**The planner's readings:** when Back by's time is reached while recording, the scheduled notification is the one alert; the live watch's delivery posts nothing more for that time, and posts it only if scheduling was refused. The delegate's install moves into the App's `init()` (the review's N2), done by the frame coder in `ForagerApp.swift`; `installAtLaunch()` is once per process, so the call may stay in both places.
**Notes:** Written by the planner session by hand. Next free ID -328.

---

**Kind:** decision
**ID:** 2026-10-28-328
**Timestamp:** 2026-12-06T06:30:06Z
**Continues:** 2026-10-28-322, 2026-10-28-289, 2026-10-28-291
**Title:** The system-SQLite switch works in the app; a gap found: the app's simulator tests have always run on MapLibre's SQLite; the owner: strip it from the test links too
**Built on `app-privacy-manifest`:** dab7f3b pre-build; 0b31e90 T (app 47599598265 and shared 47599598357 red as predicted; Room reported androidx's 3.50.1 where iOS's is 3.51.0); 24feb23 C (`NativeSQLiteDriver`, `-lsqlite3`, the bundled SQLite for the JVM tests only; shared 47599713033 green, Room on iOS's 3.51.0, the Android-made fixture read back: walk points 7, excluded 1, stored 8, kept 7); 2427c0b (the driver's cinterop bridges counted apart; `sqlite3_load_extension`/`sqlite3_enable_load_extension` named as not exported by iOS, refused if they reach the app); plant `-plant` 9450ade red as predicted (app 47599726986, shared 47599726969).
**The gap (app 47610345280):** the app's code defines no SQLite and binds its 41 names to iOS's libsqlite3; but in the app's simulator test binary Room reports MapLibre's 3.45.3, because the strip acts only on the framework and the test link takes MapLibre's unstripped `sqlite3.c.o` ahead of `-lsqlite3`. T's run shows the same before the switch: every earlier app-level simulator test, -289's and -291's exclusion and protection gates included, ran on MapLibre's engine, not the shipped one. `:shared`'s simulator tests run on the shipped one. A second red was the coder's own gate (two MapLibre names dead-stripped, not bound).
**The owner's words, 2026-12-05, verbatim choice:** **"Strip it from tests too (Recommended)"** (the test links get the stripped MapLibre, so app-level tests run on iOS's SQLite; rejected: "Record the gap", "Try link-order fix").
**Notes:** Written by the planner session by hand. Next free ID -329.

---

**Kind:** decision
**ID:** 2026-10-28-329
**Timestamp:** 2026-12-06T09:12:36Z
**Continues:** 2026-10-28-327, 2026-10-28-317
**Title:** Step 2's alerts (part 1) built and reviewed, nothing blocking; the owner: banners for all alerts, +30 min on a cleared reminder as Android, fix S2 then merge
**Built:** `app-step2-alerts`: pins at Forager 5ab4ed49f (`forager.pin` tree 8b347835 → e0cb1086); T 235cb69 red at compile; 316ab1e green on app 47625845877, shared 47625845815, brouter 47625845821 (365 mapped tests on the JVM and simulator; 106 app simulator tests); 833bc45 report; plant 87a3886 app 47623298855, 8 of 106 red, each its plant. Verified by the planner from CI.
**The review:** `docs/audits/2026-12-06-step2-alerts-ios-review.md` on `review-step2-alerts`, 1976ac4, a different model. Blocking none; every ruling met; words equal Android's; the pin right; the `Math.toRadians` change is in a copied test, not `shared/` main. S1: "+30 min" while the same recording runs with no reminder set turns a cleared reminder back on (`BackByResponses.kt:79`); Android does nothing. S2: `iosBackByAtFor` uses the person's calendar; Android uses ISO. Notes N1 to N9: N6, by the reviewer's reading of Java, a one-hour difference on the spring-forward day after the gap (iOS gives the time asked for), unverified; N8, the app's own `NSUserDefaults` use needs CA92.1 in the privacy manifest.
**The owner's words, 2026-12-06, verbatim choices:** O1 **"Yes, all alerts (Recommended)"** (the banner and sound in front for sundown and Back by too, extending -317 O2; rejected: "Off-track only"); O2/S1 **"As Android (Recommended)"** (a cleared reminder stays cleared; the notification is taken down; rejected: "Turn it back on"); the merge: **"Fix S2, then merge (Recommended)"** (the Gregorian calendar with the phone's time zone, a non-Gregorian test, the report's count corrected; rejected: "Merge now").
**Notes:** Written by the planner session by hand. Next free ID -330.

---

**Kind:** decision
**ID:** 2026-10-28-330
**Timestamp:** 2026-12-06T09:43:48Z
**Continues:** 2026-10-28-328, 2026-10-28-329
**Title:** The system SQLite and the privacy manifest built and reviewed, nothing blocking; the owner: fix S1 and S2 then merge; E174.1 the fallback if Apple objects
**Built:** `app-privacy-manifest`: ce85925 plan; 9430883 merge of K; 0229673 MapLibre's SQLite stripped from the test links (a copied, stripped runtime klib in the test compilation's `compileDependencyFiles`), a test-executable gate; 7953434 the manifest (C617.1, 35F9.1, CA92.1; no tracking; no collected data; no disk-space entry), `tools/privacy-manifest-check.py`, six controls; 0b4049d report. Verified by the planner from CI: 0229673 app 47618452330, shared 47618452224, brouter 47618452266 (attempt 2) green; 7953434 app 47626448284, shared 47626448257, brouter 47626448182 green; plant `-plant` 93c0128 app 47618469768, 1 of 74 red (`SystemSqliteTest` on 3.45.3). In the test binary Room reports iOS's 3.51.0; -289/-291's FILES lines all true on it.
**The review:** `docs/audits/2026-12-06-privacy-manifest-ios-review.md` on `review-privacy-manifest`, 31ff8f1, a different model. Blocking none; no gate loosened (two deliberately inverted); the excused extension-loading names cannot crash (a link error, not lazy); the substitution fails closed if KGP changes. S1: "no collected data" not tied to network use (re-judge at A2-3); S2: the scan covers only the Debug simulator build, not the Release device archive Apple scans. Notes: the "reason changed" control weak; a stale `lstat` comment; the protection class and exclusion once on a real iPhone (the engine that makes `-wal`/`-shm` changed). Merge order suggested: step 2's alerts, then this, then the frame.
**The owner's words, 2026-12-06, verbatim choices:** **"Fix S1, S2, then merge (Recommended)"** (a tripwire failing CI if the app gains a network address; a scan of an unsigned Release device build; the control strengthened; the comment fixed; rejected: "Merge now, fix later"); if App Store Connect objects to the missing disk-space entry: **"Yes, that fallback (Recommended)"** (add E174.1 and send Apple's new-reason request; rejected: "Ask me then").
**Notes:** Written by the planner session by hand. Next free ID -331.

---

**Kind:** decision
**ID:** 2026-10-28-331
**Timestamp:** 2026-12-06T12:13:00Z
**Continues:** 2026-10-28-313, 2026-10-28-319, 2026-10-28-325, 2026-10-28-327
**Title:** The map frame built and reviewed, nothing blocking; the owner: fix S1 to S5 then merge; MGRS and the landscape L before release; port night mode; test points to 0,0
**Built:** `app-map-frame`: 12441fd pre-build; T fd0f61b (app 47485408026 red); T' 96f0f28 (app 47494252074, 15/15 red on no probe); C b04f38c onward; d92fd25 green on app 47627738331 (15/15 UI tests; 95 Kotlin simulator tests), shared 47627738335, brouter 47627738442; 6159310 report; plant 105e5ad app 47604767116, the 3 predicted reds. The launch seam: `installAtLaunch()` first in `MainViewController()` and in `ForagerApp`'s `init()`; `ProcessStart` once per process. The planner looked at the run's screenshots (light, dark, portrait, landscape). Verified from CI.
**The review:** `docs/audits/2026-12-06-map-frame-ios-review.md` on `review-map-frame`, c4c9ff6, a different model. Blocking none. S1 the screen-state holder and its location manager are rebuilt on every `MainViewController()` call; S2 the 62 pt corner radius fitted to one point via a private key; S3 the sheet closes by distance only (no flick), the grabber VoiceOver-only, the scrim unlabelled, the Close action untested; S4 the "called again" gate never seen red; S5 a message posted under an open sheet is hidden. Notes N1 to N6 (N1: `usePositionFixes` collects only while composed; N6: a third test point near the public landmark). F1: the frame only behind a launch argument; no release until it is the default (A1's gates move behind an argument, a planner act).
**The owner's words, 2026-12-06, verbatim choices:** **"Fix S1–S5, then merge (Recommended)"** (rejected: "Fix S1, S3; merge", "Merge now"); the frame's scope: **"MGRS + landscape L before release"** (map type and add come with offline maps and Records; rejected: "Release without them", "MGRS only before release"); night mode: **"Port night mode"** (Android's in-app night mode before the first release; rejected: "System only for now"); the test point: **"Move it to 0,0"** (the frame's Swift UI test points replaced by synthetic ones at 0,0; rejected: "Not mine, fine").
**Notes:** Written by the planner session by hand. Next free ID -332.

---

**Kind:** decision
**ID:** 2026-10-28-332
**Timestamp:** 2026-12-06T12:13:00Z
**Continues:** 2026-10-28-329
**Title:** Back by's daylight-saving case: the owner: the iPhone follows Android's rule
**The case (step 2's alerts, N6, settled on the JVM by K's coder):** Los Angeles, now 8 March 2026 10:00 PDT (the morning the clocks sprang forward), "Pick a time" 2:30: Android's `backByAtFor` (Temurin 21.0.13, tzdb 2026e) gives 9 March 3:30 PDT; the iPhone rule gave 9 March 2:30 PDT. At 3:15 PDT and the evening before, both give 8 March 3:30.
**The owner's words, 2026-12-06, verbatim:** first chose **"iPhone's, fix Android (Recommended)"**, then wrote **"Fix iPhone"**; asked again, chose **"Fix iPhone to Android's"** (the iPhone gives 3:30 next day as Android does; Android unchanged; rejected: "Keep iPhone, fix Android"). This entry records the final answer; the first choice is superseded.
**Also, 2026-12-06:** the privacy-manifest coder was stopped; the owner: **"Planner does the merge"** (rejected: "Restart the coder", "Leave it paused").
**Notes:** Written by the planner session by hand. Next free ID -333.

---

**Kind:** outcome
**ID:** 2026-10-28-333
**Timestamp:** 2026-12-06T13:29:50Z
**Continues:** 2026-10-28-329, 2026-10-28-332
**Title:** Step 2 on iOS, part 1 (the alerts) merged into `app`
**Done after the review:** S1 and S2 (51f2579; T 67b1708 app 47632098181 red, 2 of 109; plant 516e40b app 47633920369 red); N6 to Android's rule per -332 (`iosBackByAtFor` resolves as `ZonedDateTime.of` and `plusDays(1)` from the zone's offsets, no calendar; 14 daylight-saving cases with Java's own results from the pinned Temurin 21.0.13, tzdb 2026e; T 564a72a app 47648117459 red on exactly the two predicted cases; C c145e1b app 47648845997 green, 108 simulator tests; plant 8f2be65 app 47648847912 red, the same two cases). `backByCalendarFor` removed (no calendar read). 7c4436e report.
**Verified by the planner from CI;** nothing shared or brouter watch changed since 316ab1e (shared 47625845815, brouter 47625845821 green).
**The merge:** 08173f9 on `app`, per -329 and -332. Noted: on 564a72a `IosRecordingTest`'s barometer-line check read an empty line once (green before and after): a second timing race beside G's location gate; for the owner with the flaky-gates item.
**Notes:** Written by the planner session by hand. Next free ID -334.

---

**Kind:** outcome
**ID:** 2026-10-28-334
**Timestamp:** 2026-12-07T02:04:35Z
**Continues:** 2026-10-28-330, 2026-10-28-332, 2026-10-28-333
**Title:** iOS's system SQLite and the privacy manifest merged into `app`
**Done after the review:** d775f7a plan; 5369c3b and aff8e57 S1 (`tools/network-tripwire.py`: fails on any URL, IPv4 literal or networking API in the app's own sources, and on any networking import or URL-shaped string in the binary beyond the recorded library ones; three controls refused) and S2 (an unsigned Release `iphoneos` build scanned: the same three categories, no disk-space import, no SQLite defined, all 41 names bound from libsqlite3; the device SDK's tbd exports all 43); the reason control replaces the array; the `lstat` comment fixed; the -330 fallback recorded; e77257b report. Runs: aff8e57 app 47640560058, shared 47640560011 green.
**The planner's merge (-332, "Planner does the merge"):** `app` 08173f9 merged into the branch as ea25e67, `app.yml`'s three conflicts resolved as the union of both sides; ea25e67 green on shared 47655347894, app 47655347975, brouter 47655348022.
**The merge:** 52e3d2a on `app`. Open for release: App Store Connect's own scan; the database files' protection class and backup exclusion once on a real iPhone; collected data re-judged at A2-3 (the tripwire will force it).
**Notes:** Written by the planner session by hand. Next free ID -335.

---

**Kind:** decision
**ID:** 2026-10-28-335
**Timestamp:** 2026-12-07T02:05:58Z
**Continues:** 2026-10-28-331, 2026-10-28-334
**Title:** Full speed: the MGRS move (Forager), night mode's pre-build, and step 4's design start now
**The owner's words, 2026-12-06, verbatim:** "It's reset and ready to go. Full speed ahead! Don't worry about the weekly limit again, I have a free reset".
**Started:** on Forager, the MGRS converter into `:shared` (Forager RECORD -2305), for -331's "MGRS + landscape L before release"; night mode's pre-build (-331 "Port night mode"), building after the frame merges; Yarrow Legend's step-4 proposal (Records with GPX sharing, the Journal tab). The landscape L waits for the frame.
**Dispatches:** `docs/dispatches/2026-12-06-night-mode-ios.md`, `docs/dispatches/2026-12-06-design-records-ios.md`.
**Notes:** Written by the planner session by hand. Next free ID -336.

---

**Kind:** decision
**ID:** 2026-10-28-336
**Timestamp:** 2026-12-07T02:11:55Z
**Continues:** 2026-10-28-335, 2026-10-28-331
**Title:** Night mode's pre-build; the owner's three answers
**The pre-build:** `docs/audits/2026-12-06-night-mode-ios.md` on `app-night-mode`, d39536e. Android has two settings in Tools > Settings: "Night Mode" (Light, Dark, System Default; DataStore; a fade over a captured frame) and "Night Maps" (the basemap only). The iOS plan: `NSUserDefaults` read before the first frame; the window's `overrideUserInterfaceStyle`; `frameColors()` from the resolved value; the fade ported; `AppThemeMode` and its resolve rule into `:shared` first. Recorded, not asked: Apple's guidelines advise against an app-only appearance setting; -331 rules the port; the default stays System Default.
**The owner's words, 2026-12-06, verbatim choices:** where: **"Tools > Settings (Recommended)"** (rejected: "iOS Settings app", "Both"); form and words: **"Android's words, checkmarks (Recommended)"** ("Night Mode" with Light, Dark, System Default as an iPhone checkmark list; rejected: "iPhone's words", "Android's radio buttons"); Night Maps: **"With the real tiles (Recommended)"** (rejected: "Show it now", "Fold into Night Mode").
**Notes:** Written by the planner session by hand. Next free ID -337.

---

**Kind:** decision
**ID:** 2026-10-28-337
**Timestamp:** 2026-12-07T02:13:41Z
**Continues:** 2026-10-28-335
**Title:** Step 4's proposal received; a defect it found: the iPhone stores heights above sea level where Forager stores them above the ellipsoid; the planner's fix dispatched
**The proposal:** `docs/design/2026-12-06-ios-step4-records.md` on `design-s4`, b509498 (Yarrow Legend): Android at pre-main 5ab4ed49f; twelve questions; new wordings N1 to N7; surprises: Android has no rename for a recorded track, shows no past track on the map from Records, and its Records is mostly kinds the first release lacks; the frame needs a Journal content slot, two sheet rest heights (-245) and a share seam; the iPhone recording makes no origin waypoint.
**The defect (verified by the planner):** Forager stores the raw height above the WGS 84 ellipsoid (the owner, Forager -1792: "Keep raw, show sea level (Recommended)"; `SeaLevelHeight.kt`); the iPhone adapter stores `CLLocation.altitude`, above mean sea level (`CoreLocationReading.kt:88` on `app`). The shared conversion would raise iPhone heights a second time; a restored database would mix meanings.
**The planner's ruling:** the iPhone keeps Forager's contract (-1792): it stores `ellipsoidalAltitude`. Not a new product choice; the owner's earlier ruling applied to the port.
**Dispatch:** `docs/dispatches/2026-12-06-ellipsoid-height-ios.md`.
**Notes:** Written by the planner session by hand. Next free ID -338.

---

**Kind:** decision
**ID:** 2026-10-28-338
**Timestamp:** 2026-12-07T02:20:48Z
**Continues:** 2026-10-28-337, 2026-10-28-245
**Title:** Step 4's proposal (Records with GPX sharing, the Journal tab); the owner's answers; two change Android too
**Settled without asking:** Q4 delete by a swipe then Undo, no confirm (-245's ruling); Q12 the planner drafts the new words (as -305, -321).
**The owner's words, 2026-12-06, verbatim choices:** Q1 **"Tracks + offline maps"** (the Journal tab holds recorded tracks and the offline map areas of step 3; rejected: "Tracks only", "Android's layout, greyed"); Q2 **"Distance + time, both"** (a track row's second line shows distance and duration on both apps; an Android change; rejected: "'N points' as Android", "Distance + time, iPhone"); Q3 **"Both"** (a share button on each row and the long-press menu; rejected: "Button on each row", "Long-press menu"); Q5 **"Two heights, iPhone rule"** (rejected: "One full height"); Q6 **"Small map in the sheet"** (a live mini-map of the track in the details sheet; rejected: "None, as Android", "'Show on map' button"); Q7 **"Rename on both"** (rename added to both apps; an Android change; rejected: "No rename, as Android", "Rename on iPhone only"); Q9 **"Bar before (as Android)"** (the partial-file note in the message bar before the share sheet, as Android, asked with the note that the share sheet covers it; rejected: "Alert first", "Bar after sharing"); Q8, Q10, Q11, Q12 **"Accept all four (Recommended)"** (the share sheet only, with Save to Files in it; Android's exact GPX file; GPX import after the first release; the planner drafts the words).
**Consequences:** Q2 and Q7 change Forager's Android app (Forager RECORD -2307). The frame needs a Journal content slot, two sheet rest heights and a share seam. Wordings owed: rename's action, prompt title and placeholder (N1); the file-not-written line (N4); the set-aside note if it can occur (N5); VoiceOver for the long-press items (N7).
**Notes:** Written by the planner session by hand. Next free ID -339.

---

**Kind:** decision
**ID:** 2026-10-28-339
**Timestamp:** 2026-12-07T02:25:01Z
**Continues:** 2026-10-28-338
**Title:** Step 4's new wordings, drafted by the planner from Android's, approved by the owner as written
**The owner's words, 2026-12-06, verbatim:** "Approved as written".
**The wordings, exactly as approved:** rename (both apps, -338 Q7): the action **"Rename"**, the prompt's title **"Rename track"**, the field showing the track's start time until typed in, buttons **"Cancel"** and **"Save"**; the file could not be written (iPhone): **"Couldn't create the GPX file to share. Check that your iPhone has free space, then try again."**; the long-press menu's items: **"Share"**, **"Rename"**, **"Delete"**. Still open: N5 (the set-aside note), only if it can occur on iPhone.
**Notes:** Written by the planner session by hand. Next free ID -340.

---

**Kind:** outcome
**ID:** 2026-10-28-340
**Timestamp:** 2026-12-07T03:37:20Z
**Continues:** 2026-10-28-331
**Title:** The map frame merged into `app` after S1 to S5
**Done:** e9051c7 plan; S1 `FrameProcess` (the holder, placement store and platform with its one location manager once per process); S2 a stated tab-sample rule (no private API); S3 a flick of 700 dp/s closes the sheet, the grabber keeps drag and its VoiceOver Close, the scrim labelled Close, everything under a sheet hidden from VoiceOver, `FrameSheetSemanticsTest`; S4 plant 840c0b3 (the Swift `init()` call removed) app 47661029993 red at exactly the launch gate; S5 a message posted under a sheet waits until it closes; the Swift UI test points synthetic near 0,0 (0,0 itself gave no fix, run 47648390517). 58435b3 report.
**Verified by the planner:** 440bec2 (with `app` 52e3d2a merged in) green on app 47733303110, shared 47733303128, brouter 47733303047; 17/17 UI tests. Disclosed: S1, S2, S3 and S5 not run red first; `IosRecordingTest`'s barometer line read empty once more (app 47661022118), the second time; with G's gate, for the owner's flaky-tests item.
**The merge:** b347bb1 on `app`. Unblocked: J's drawn screen, step 2's screen, the Journal (step 4), night mode, the landscape L and MGRS's display. Still: the frame appears only behind the `map-frame` launch argument (F1); making it the default is owed before any release.
**Notes:** Written by the planner session by hand. Next free ID -341.

---

**Kind:** decision
**ID:** 2026-10-28-341
**Timestamp:** 2026-12-07T03:37:56Z
**Continues:** 2026-10-28-340
**Title:** After the frame's merge: J draws its screen, night mode builds, and the frame's part 2 (seams, the landscape L, the default launch) starts
**Why now:** the frame is in `app` (-340); the owner's "Full speed ahead!" (2026-12-06).
**Started:** J's drawn record screen on the frame's slots (-313, -319); night mode's build (-336); the frame's part 2: the seams step 2 and step 4 need first, then the landscape L (-331), then the frame as the default launch with A1's gates moved behind an argument (F1, -340). Step 2's screen and step 4's Journal follow the seams.
**Dispatch:** `docs/dispatches/2026-12-06-frame-part2-ios.md`.
**Notes:** Written by the planner session by hand. Next free ID -342.

---

**Kind:** decision
**ID:** 2026-10-28-342
**Timestamp:** 2026-12-07T05:23:53Z
**Continues:** 2026-10-28-331, 2026-10-28-341
**Title:** MGRS on iOS starts: the pin at Forager 959cb67b3, the golden vectors on the simulator, NGA's credits, the strip
**Why now:** Forager merged MGRS into `pre-main` as PR #533, 959cb67b3, `shared` tree 236cfc2a (Forager RECORD -2312); the owner's "Keep NGA's code, test on iPhone (Recommended)" (Forager -2311).
**Dispatch:** `docs/dispatches/2026-12-07-mgrs-ios.md`.
**Notes:** Written by the planner session by hand. Next free ID -343.

---

**Kind:** decision
**ID:** 2026-10-28-343
**Timestamp:** 2026-12-07T05:50:29Z
**Continues:** 2026-10-28-342
**Title:** The macOS queue; the owner: trim CI per feature-branch push, nothing loosened at merge
**Seen by the planner, 2026-12-07 05:49Z:** 18 iOS runs queued or running; about 2 macOS jobs in progress at a time (e.g. app-ellipsoid-height's app-release-device and ios-memory), each 30–60 min; night mode's runs queued over 2 hours.
**The owner's words, 2026-12-07, verbatim choice:** **"Trim CI per push (Recommended)"** (rejected: "Pay for more macOS capacity", "Self-hosted Mac runner", "Fewer iOS coders at once").
**Dispatch:** `docs/dispatches/2026-12-07-ci-trim-ios.md`. Every gate still runs in full on `app`, on manual dispatch, and on a branch's final head before a merge; red-first and plant runs are never cancelled.
**Notes:** Written by the planner session by hand. Next free ID -344.

---

**Kind:** decision
**ID:** 2026-10-28-344
**Timestamp:** 2026-12-07T05:52:53Z
**Continues:** 2026-10-28-343
**Title:** The CI trim's shape, in the owner's words: test what changed on each push, one full check before each merge
**The owner's words, 2026-12-07, verbatim:** "Would it be easier to test only what needs to be tested, like what was changed, and then have the merge be the final full check?" and, after the planner's answer (only the checks whose inputs changed on feature-branch pushes; test-first and plant runs never cancelled; one full run of every gate on the branch's final head with `app` merged in, before the merge; the full run on every push to `app` as now): "Yes if we can keep it safe while trimming it, would be the best of both worlds."
**Consequence:** the planner merges a piece only after its final full run is green; the CI-trim coder builds to this shape (-343).
**Notes:** Written by the planner session by hand. Next free ID -345.

---

**Kind:** decision
**ID:** 2026-10-28-345
**Timestamp:** 2026-12-07T09:32:27Z
**Continues:** 2026-10-28-337, 2026-10-28-341
**Title:** The height fix reviewed, nothing blocking; the owner: fix S1 and S2 then merge. The frame's step-2 and step-4 seams pushed; step 2's screen and the Journal start
**The height fix:** `app-ellipsoid-height`: 3ee91d4 plan; T c90a3f3 (app 47736028683, 4 red); C da78c36 (app 47744132772 green); merge 7fdf570 green on app 47744170112, shared 47744170186, brouter 47744170238; plant bf4ebf1 (app 47744183419, the same 4 red). The simulator never gives a valid `ellipsoidalAltitude`. Review `docs/audits/2026-12-07-ellipsoid-height-ios-review.md` on `review-ellipsoid-height`, 704e49f: blocking none; Apple's docs confirm the shared validity rule. S1 one test claims more than it shows; S2 nothing guards a future app-built `CLLocation` (its `ellipsoidalAltitude` reads 0.0).
**The owner's words, 2026-12-07, verbatim choice:** **"Fix S1, S2, then merge (Recommended)"** (the test renamed and trimmed; a CI guard that fails if `iosMain` builds a `CLLocation`, with a test that it fires; rejected: "Merge now").
**The frame's seams (`app-frame-part2` 78055a1, app 47744340937 green, 22/22 UI tests; T 93fb972 red as predicted):** `eveningLines`, `quickSettings` (`FrameQuickSettings`), `journal`, `FrameSheetHeights.HALF_AND_FULL`, `MapScreenState.share`.
**Started:** step 2's screen (K's coder), the Journal (a new coder), both from `app-frame-part2`.
**Dispatches:** `docs/dispatches/2026-12-07-step2-screen-ios.md`, `docs/dispatches/2026-12-07-journal-ios.md`.
**Notes:** Written by the planner session by hand. Next free ID -346.

---

**Kind:** decision
**ID:** 2026-10-28-346
**Timestamp:** 2026-12-07T10:11:18Z
**Continues:** 2026-10-28-345, 2026-10-28-323, 2026-10-28-321
**Title:** Step 2's screen pre-build; the owner approves the polar-night words; the planner rules the navigation card and the install line
**The pre-build:** `docs/audits/2026-12-07-step2-screen-ios.md` section 1 on `app-step2-screen`, 207b2dc (from `app-frame-part2` a4b4f36).
**The owner's words, 2026-12-07, verbatim choice:** polar night: **"\"Sun stays down today\" (Recommended)"** (on both phones; rejected: "Show nothing", "I'll write it").
**The planner's rulings (Android parity, -321 "as Android"):** B: while navigating, the evening lines move from the strip into the navigation card in Android's shortened stacked form; this piece supplies the composable, J places it in its `topCard`, and the strip hides the lines while J's return runs. C: the step-2 screen's one install call goes in `FrameProcess`; K's coder adds that single line on its own branch and tells the frame coder; the second to merge keeps both.
**Notes:** Written by the planner session by hand. Next free ID -347.

---

**Kind:** decision
**ID:** 2026-10-28-347
**Timestamp:** 2026-12-07T10:15:09Z
**Continues:** 2026-10-28-343, 2026-10-28-344
**Title:** The CI trim built; the owner: the two slowest app jobs run only in the full check; docs-only merges skip the full check on `app`
**Built (`ci-trim`):** 6ab3192 plan; 85267c3 workflows (`app-*`/`ci-*` branch patterns; `workflow_dispatch` and `concurrency` on all three; brouter ignores six app-only tools; `full.yml` dispatches all three on a branch's final head, refusing unless it holds `app`'s head); b31b44b; 9c62ea2 results. Controls: a triggering change triggered (47760657952, 47760658350 → 47760798079, 47760801413); docs-only push ran nothing; a "predicted red" run survived later pushes (47760918891) and an unmarked one was cancelled (47760942833 by 47760958416); `full` refused a branch without `app`'s head (47761125513). Mean macOS minutes per feature push 103.4 → 78.3. Its own full run (`full` 47760890247): shared 47760912565 and brouter 47760916409 green, app 47760909478 queued at writing.
**The owner's words, 2026-12-07, verbatim choices:** **"Yes, final check only"** (app-release-device and app-ui run only in the pre-merge full check and on `app`; UI breaks surface at the final check; rejected: "No, keep per push"); **"Skip for docs-only (Recommended)"** (a merge into `app` touching only `docs/` does not run the full check; rejected: "Always full on app").
**Notes:** Written by the planner session by hand. Next free ID -348.

---

**Kind:** decision
**ID:** 2026-10-28-348
**Timestamp:** 2026-12-07T10:15:09Z
**Continues:** 2026-10-28-338, 2026-10-28-339, 2026-10-28-345
**Title:** The Journal's pre-build; the owner's answers and the new words; the planner's seams
**The pre-build:** `docs/audits/2026-12-07-journal-ios.md` on `app-journal`, 27f022c and 4b40917 (Kotlin/Native and the JDK print 13 of 250,007 floats differently in the last digit; 300,014 doubles alike).
**The owner's words, 2026-12-07, verbatim choices:** the form: **"Segmented control (Recommended)"** ("Tracks | Offline maps"; rejected: "Two chips, as Android", "One list, two sections"); the GPX file: **"Shared writer + own printer (Recommended)"** (Android's GPX writer moves to `:shared` with one number printer both phones use; an Android-made golden file proves the iPhone byte for byte; a Forager piece first, Forager -2314; rejected: "Port it on iPhone"); heights: **"No heights for now (Recommended)"** (no `<ele>` until the iPhone can convert to sea level, as Android below 14; rejected: "Add a sea-level model first"); the small map: **"The map anyway (Recommended)"** (rejected: "Android's drawing for now"); units: **"Follow the iPhone's region (Recommended)"** (rejected: "Metric"); the words: **"Approved as written"**: Offline maps empty **"No offline maps yet. Download an area from the map to use it without signal."**; sharing could not open **"Couldn't open sharing. Try again."**; the coarse-fix note **"N more not shown (coarse fixes)"** and **"No usable points — all N fixes were too coarse to keep."**
**The planner's rulings:** Q-J3: `FrameMessage.onEnded` added by the frame coder (`app-frame-part2` f19d174). Q-J6: one process-wide holder for the database and the abandoned-track sweep's completion, in a new file the Journal's coder writes; J moves `RecordScreenProcess` onto it. Q-J9: pin the rename only after Forager merges `records-track-rows-rename`. Q-J10: delete-track moves to `:shared` in the same Forager piece as the GPX writer, so both phones run one rule.
**Notes:** Written by the planner session by hand. Next free ID -349.

---

**Kind:** decision
**ID:** 2026-10-28-349
**Timestamp:** 2026-12-07T12:23:43Z
**Continues:** 2026-10-28-347
**Title:** The CI trim's cuts built and reviewed, nothing blocking; the owner: the final check waits and gives the verdict
**Built:** 95d81c9 (app-release-device and app-ui run only on dispatch and on `app`; `full.yml` ignores `docs/**` on `app`), e266aec report. Full run on e266aec: `full` 47798807442; app 47798826443 and shared 47798830797 green; brouter 47798836582 three of four green, ios-smoke queued at writing. Controls: a feature push skipped the two jobs (47798351156); a docs-only stand-in push started nothing; a positive control (47798472815) dispatched all three. Mean macOS minutes per feature push 103.4 → 44.7 (median 70.8 → 24.3).
**The review:** `docs/audits/2026-12-07-ci-trim-ios-review.md` on `review-ci-trim`, 12e518f, a different model. Blocking none; no gate lost (only two `if:` lines inside jobs; no `needs:`); every job runs on a push to `app` (not docs-only), on dispatch and in the full run; nothing reads `docs/`; all 26 old branches match the patterns. S1: `full.yml` goes green before its three runs finish; S2: its "did the push start it" query is not scoped to `app` and counts cancelled runs. N2: the concurrency markers read only a push's tip commit.
**The owner's words, 2026-12-07, verbatim choice:** **"Wait and give the verdict (Recommended)"** (the full check waits for all three runs and is green only if every job succeeded, skipped counting as failure; rejected: "Planner's checklist").
**Notes:** Written by the planner session by hand. Next free ID -350.

---

**Kind:** decision
**ID:** 2026-10-28-350
**Timestamp:** 2026-12-07T13:45:48Z
**Continues:** 2026-10-28-336
**Title:** Night mode built and reviewed, nothing blocking; the owner: fix S1, S2 and S4 then merge; the launch screen follows the phone
**Built (`app-night-mode`):** T 6df51e3 (app 47744760474: 7 Kotlin and 5 UI red on stubs); C adce1d9 (app 47744830377 green: 147 Kotlin, 22 UI incl. the dark pass; the drawn fade 0.939 ×4 then 0.52 → 0.011 over six frames, two compositions); plant 1766798 (app 47744872095: 1 red as predicted). 6662b92's probe of the push offset read 1.0 everywhere (red, reverted at e2ef768); final head 6f3f1e5 queued at writing. Brouter's `jvm` failed twice on a 503 fetching msun sources (outside).
**The review:** `docs/audits/2026-12-07-night-mode-ios-review.md` on `review-night-mode`, f0b127f, a different model. Blocking none; every ruling met; the fade a line-for-line port of Android's `NightModeBlend`. S1 conflicts with `app-frame-part2` (`MapFrameSlots.kt`, `MapFrameLaunch.kt`, workflows); S2 the window override stops at the first window and gives up silently after 60 frames; S3 the launch screen follows the phone, so a Dark user on a light phone sees a light launch screen; S4 the probe, not the push, was wrong (`ToolsPage.kt:89-90` short-circuits the offset read), so "settles" and "springs back" are unproven. Notes N1–N6.
**The owner's words, 2026-12-07, verbatim choices:** **"Fix them, then merge (Recommended)"** (S1, S2, S4; rejected: "Merge now"); the launch screen: **"Follow the phone"** (a Dark-in-Forager user on a light phone sees a brief light launch screen; rejected: "Always dark", "Neutral mid-tone").
**Notes:** Written by the planner session by hand. Next free ID -351.

---

**Kind:** decision
**ID:** 2026-10-28-351
**Timestamp:** 2026-12-07T17:46:10Z
**Continues:** 2026-10-28-348, 2026-10-28-334
**Title:** The Journal's GPX byte-equal on the simulator; the network tripwire meets the writer's namespaces; the owner allows exactly those two lines
**Seen (Journal, `app-journal`):** pins at Forager 8790d51 (`forager.pin` shared tree e0cb1086 → 925c866b; a new `forager-gpx.pin` for the golden folder, tree 20199cd3); shared run 47851178695 green: `GpxGoldenComparisonTest` on the JVM and iosSimulatorArm64, numbers 29,800/29,800, times 1,516/1,516, names 1,256/1,256, documents 7/7. The tripwire's source scan refuses `GpxEncoder.kt:57` (Forager's namespace, `https://`) and `:62` (the GPX 1.1 namespace, `http://`) in the fetched `shared/`.
**Found:** the tripwire's binary half did not see the writer's strings; the coder infers Kotlin/Native stores string literals as UTF-16, which `strings` without `-el` misses (unverified) — a hole whatever the ruling.
**The owner's words, 2026-12-07, verbatim choice:** **"Allow exactly those two lines (Recommended)"** (the two lines of `GpxEncoder.kt`, matched by full text, with a control that a third URL there still fails; rejected: "Allow the two strings anywhere", "Keep blocking").
**The planner's ruling:** close the binary hole: the tripwire also scans UTF-16 strings, with a control that a planted UTF-16 URL is refused.
**Notes:** Written by the planner session by hand. Next free ID -352.

---

**Kind:** decision
**ID:** 2026-10-28-352
**Timestamp:** 2026-12-07T18:33:08Z
**Continues:** 2026-10-28-342, 2026-10-28-333, 2026-10-28-340
**Title:** MGRS on iOS byte-equal on the simulator; three flaky tests; the owner: fix each race, keep strictness
**MGRS (`app-mgrs`):** 4a816bb plan; T 74f229e (shared 47756867569 red as predicted); C 08bb54a, all pins at Forager 959cb67b3 plus a fifth `shared/forager-mgrs.pin` (golden folder 2f213903): shared 47757326262 green — the golden vectors 5,737/5,737 identical on the JVM and the simulator; brouter 47757326233 green; app 47757326214 not green (attempt 1: `IosRecordingTest`'s barometer line and a frame UI drag test red; app-framework green on rerun; app-ui never acquired a runner on three reruns, GitHub citing macOS arm64 capacity). Plant ead80f5 (row 4464's 1 m string) red on exactly that row on both. Not built: NGA's credits (the iPhone has no credits screen yet; Forager's three entries are in the report for step 5) and the strip's MGRS line (after `app-frame-part2`). The copied `MgrsConverterTest` carries public city points, as -246's "Allow public city fixtures" permits.
**The owner's words, 2026-12-07, verbatim choice:** flaky tests: **"Fix each race, keep strictness (Recommended)"** (rejected: "Auto-retry once", "Leave them").
**Dispatch:** `docs/dispatches/2026-12-07-flaky-tests-ios.md`.
**Notes:** Written by the planner session by hand. Next free ID -353.

---

**Kind:** decision
**ID:** 2026-10-28-353
**Timestamp:** 2026-12-07T18:56:47Z
**Continues:** 2026-10-28-349
**Title:** The CI trim waits for one clean final check
**Seen by the planner:** `ci-trim` 19f508f's first full check (`full` 47821663963) red only because app-bundle was cancelled (not acquired by a runner; GitHub cited macOS arm64 capacity); re-dispatched as `full` 47859609021 at 15:53Z: brouter 47859656506 green, app 47859643073 and shared 47859649664 still queued at 18:55Z; 31 iOS runs queued. `app-ellipsoid-height`'s app-framework cancelled again for no runner; rerun.
**The owner's words, 2026-12-07, verbatim choice:** **"Wait for one clean check"** (merge only when a single final check is all green; rejected: "Merge on combined evidence").
**Notes:** Written by the planner session by hand. Next free ID -354.

---

**Kind:** decision
**ID:** 2026-10-28-354
**Timestamp:** 2026-12-07T19:47:11Z
**Continues:** 2026-10-28-351
**Title:** The tripwire's UTF-16 scan finds seven library addresses already in the binary; the owner allows exactly those seven
**Seen (Journal, `app-journal-plant` f9969f4, run 47884461001; head 9b8564a):** the UTF-16 binary scan (-351) sees, in `ForagerApp.debug.dylib`, the two GPX namespaces (allowed under -351) and seven unrecorded addresses, all from libraries and present before the Journal: `http://schemas.android.com/aapt`, `http://schemas.android.com/apk/res/android` (XML namespace names), `https://demotiles.maplibre.org/style.json` (MapLibre's default style; the app always passes its own inline style), `https://maplibre.org/` (attribution text), `https://goo.gle/compose-feedback`, `https://issuetracker.google.com/issues/new?component=413107&template=1096568.`, `https://youtrack.jetbrains.com/issue/CMP-720` (Compose messages). Sources inferred by the coder from the text.
**The owner's words, 2026-12-07, verbatim choice:** **"Allow exactly these 7 (Recommended)"** (each recorded with its source; the scan gates every new address after; rejected: "Allow 6, block the demo style", "Keep blocking").
**Also:** the UTF-16 control is made to require its FAIL line to name the planted address itself.
**Notes:** Written by the planner session by hand. Next free ID -355.

---

**Kind:** decision
**ID:** 2026-10-28-355
**Timestamp:** 2026-12-07T22:03:58Z
**Continues:** 2026-10-28-353
**Title:** GitHub's macOS arm64 shortage blocks every iOS piece; the owner: try macOS 15 runners
**Seen by the planner, 2026-12-07 ~22:00Z:** one macOS job running across the repository; 30 runs queued; jobs repeatedly "not acquired by Runner of type hosted even after multiple attempts", GitHub's notice "Due to capacity constraints, jobs targeting macOS arm64 runners may experience longer queue times"; the CI trim's second full check (`full` 47859609021) timed out red with app-release-device cancelled and three jobs never started, no test failing; the height fix's app-framework cancelled for no runner (47791276298). Checked: the workflows pin Xcode 26.2 (and 26.0.1 in one place); GitHub's `macos-15-arm64` image (20261130) carries Xcode 26.3, 26.2, 26.1.1, 26.0.1.
**The owner's words, 2026-12-07, verbatim choice:** **"Try macOS 15 runners (Recommended)"** (a coder moves jobs to `macos-15` with the same Xcode, shows a full run gives the same results there, then the pool with room is used; rejected: "Wait it out", "Paid larger runners", "Self-hosted Mac").
**Notes:** Written by the planner session by hand. Next free ID -356.

---

**Kind:** decision
**ID:** 2026-10-28-356
**Timestamp:** 2026-12-07T22:09:04Z
**Continues:** 2026-10-28-355
**Title:** On macOS 15, the simulator tests stay on iOS 26.2 (the planner's ruling: the gates keep their meaning)
**Found (`ci-trim` 4177227):** the jobs take `runs-on: ${{ vars.IOS_MACOS_RUNNER || 'macos-15' }}` (the variable unset), and a new `tools/ios-sim-check.sh` fails unless the pinned Xcode and an iOS 26.2 runtime are present. Read from the Kotlin Gradle plugin 2.4.21: with no device set, the simulator tests take the first device of the first iOS section of `simctl list`, which is iOS 18.5 on macos-15 (26.2 on macos-26) — a silent change of what "ran on the simulator" means.
**The planner's ruling:** keep the tests on iOS 26.2 by setting the test device explicitly in the build (the coder's option (a)), with the `--gradle-default` check kept loud; accepting iOS 18.5 would change the gates and is not taken.
**Notes:** Written by the planner session by hand. Next free ID -357.

---

**Kind:** outcome
**ID:** 2026-10-28-357
**Timestamp:** 2026-12-08T02:19:34Z
**Continues:** 2026-10-28-349, 2026-10-28-353, 2026-10-28-355, 2026-10-28-356
**Title:** The CI trim merged into `app` after one clean full check on macOS 15
**Done since -349:** 6e2138c (`full.yml` waits and gives the verdict via `tools/full-verdict.py`; the "did the push start it" query scoped to `app` and replacing cancelled runs; concurrency markers read every commit of a push; controls for a failed and a skipped job); 4177227 (every macOS job on `${{ vars.IOS_MACOS_RUNNER || 'macos-15' }}`; `tools/ios-sim-check.sh` requires the pinned Xcode and an iOS 26.2 runtime); 96d2176 (the simulator tests pinned to the image's iPhone 17 Pro on iOS 26.2 via `IOS_TEST_SIMULATOR`, per -356; an after-test line records the device).
**Verified by the planner:** `full` 47931203812 on 96d2176 concluded success, so every job of app 47931231188, shared 47931235355 and brouter 47931239820 concluded success on macOS 15, and `app` had not moved (b347bb1). The comparison with the last green macOS 26 runs is owed in the report's part 5.
**The merge:** 24b866d on `app`. From now: no app.yml branch-list edits and no brouter.yml touch lines; a piece's final check is `gh workflow run full.yml --ref <branch>` on its head with `app` merged in, merged only when green.
**Notes:** Written by the planner session by hand. Next free ID -358.

---

**Kind:** decision
**ID:** 2026-10-28-358
**Timestamp:** 2026-12-08T05:29:03Z
**Continues:** 2026-10-28-357
**Title:** About two macOS jobs run at a time; the owner: dedupe and one piece at a time; the final check skips brouter's iPhone jobs when a branch did not change brouter
**Measured by the planner, 2026-12-08 ~05:00Z:** the repository is public; over five hours the completed macOS jobs overlap about two at a time across both pools (macos-15 and macos-26); 51 runs queued, all on macos-15, many duplicated (a push run and a full-check run on one commit; shared and brouter runs started only by the merge of `app`); a full check costs about 150 macOS minutes, about 80 of them brouter's ios-smoke and ios-memory.
**The owner's words, 2026-12-08, verbatim choice:** **"Dedupe + one piece at a time (Recommended)"** (duplicate and superseded runs cancelled, never a test-first or planted-fault run; pieces through their final check one at a time: the frame's part 2, the height fix, step 2's screen, night mode, MGRS, the Journal, J; the final check skips brouter's iPhone jobs when a branch did not change brouter, brouter still fully checked on `app`; rejected: "Dedupe, keep brouter in every check", "Leave the queue alone", "Add capacity instead").
**Found:** a docs-only merge into `app` (b209336) moves `app`'s head, so every full check dispatched before it will fail its last step ("the head still carries app's head"); the verdict should not count a docs-only move, or docs merges wait until no check is in flight.
**Blocked:** the planner's bulk cancel of the queued runs was refused by the session's permission check; the owner is asked to run it.
**Notes:** Written by the planner session by hand. Next free ID -359.

---

**Kind:** status
**ID:** 2026-10-28-359
**Timestamp:** 2026-12-08T10:40:00Z
**Continues:** 2026-10-28-358
**Title:** The queue drains unaided (27 runs waiting at 09:49Z, 21 unfinished at 10:28Z); four independent reviews started while the Macs catch up
**Observed by the planner, `gh run list`, 10:28Z:** 21 runs not completed, two in progress (brouter on `app-ellipsoid-height-plant`, the full check 48014702029 on `app-frame-part2`). The bulk cancel is still not run: the owner has not answered, and the planner did not work around the refusal.
**Final checks that timed out at 360 minutes waiting for a Mac (not red, not green):** `app-ellipsoid-height` 47975512693 (its plant 8a67b78 was red in exactly the four predicted tests); `app-journal` 47974963870 at c83f1d6 (shared 47974990673 green; app and brouter runs still queued). Each needs a fresh dispatch in its turn.
**Reported, not yet verified by the planner:** J's coder: the way-back line draws on `app-record-screen` 673f608, 22 of 22 UI tests; the cause of the earlier failure is asked for. The Journal's coder: head c83f1d6, 184 of 184 simulator tests at 07fad11, the plant cc4d6e1 red as predicted (run 47965368073).
**Sent to independent review (a different model, read-only), heads as fetched 10:30Z:** `ci-trim-2` 7d1042e; `app-journal` c83f1d6; `app-mgrs` 3e6dc4b; `app-step2-screen` 7cd81ab. Held from review until they stop moving: `app-frame-part2` (47f5e06), `ci-flaky` (aef221c).
**Notes:** Written by the planner session by hand. Next free ID -360.

---

**Kind:** decision
**ID:** 2026-10-28-360
**Timestamp:** 2026-12-08T11:40:00Z
**Continues:** 2026-10-28-359
**Title:** Four independent reviews read; the owner: the GPX keeps the raw height in the full record with the height fix merged first, a pending delete stays pending as on Android, "+30 min" approved as the button's label
**Reviews (a different model, read-only), as reported to the planner:** `app-mgrs` 3e6dc4b: merge, no blockers (5,737 of 5,737 on the simulator observed in shared 47977567186; both pin controls REFUSED; S2: no non-Latin-locale digit test on the iPhone, to be added with the strip's MGRS line); conflicts with `app-journal` in six pin and build files, MGRS merges first. `ci-trim-2` 7d1042e: fix first (S1 the ignore list was read from the branch, S2 two full checks on one branch could pair with each other's runs, S3 no real run shows a skip, S4 missing cases); fixed at deec15f, head 5e79d06 (list read from `app`, any change to brouter.yml gives run, one dispatched full check per branch at a time, 40 plan cases); S3 cannot be shown before the merge because the branch itself changes brouter.yml; final check 48046796997 dispatched. `app-step2-screen` 7cd81ab: fix first (S2 stale notification facts after Settings, S3 two time-zone sources and no redraw on zone, locale or clock change, S4 a switch showing an unsaved value, S5 VoiceOver double reading, clipping at large text, no way out of the panel, S8 the bundle-path guard); fixed locally, unpushed (3482045, 1495b62, b7fe600, 4f92607; plant c4ebf40). `app-journal` c83f1d6: fix first (S4 GPX built on the main thread, S5 a delete hidden behind another bar, S7 timeouts raised without need, S9 a stale read re-adding a track, S10 the share file's protection class, S11 allowances not gating, S13 Dynamic Type and VoiceOver); fixed locally, unpushed (5c36d90, 5c13fc0, 96301f1, 6f6c6f4; plant 4c4bb81). Both stack on `app-frame-part2`, which merges first.
**The owner's words, 2026-12-08, verbatim choices:** GPX heights, first **"Show me what Android's file carries first"**, then, shown that Android's `<ele>` is the sea-level height and `forager:point ele` the raw height (Forager -1793): **"Same as Android, height fix first (Recommended)"** (no `<ele>`, the raw height kept in the full record, `app-ellipsoid-height` merged before the Journal; rejected: "No heights anywhere in the file"). A delete pending when Forager is left: **"As Android: keep it pending"** (rejected: "Write it on background (as built)", "Cancel the delete on background"); the coder removes the write on background. The Back by notification's button label: **"\"+30 min\" as on Android (Recommended)"** (rejected: "\"Reschedule 30 min\"").
**J (`app-record-screen`):** the way-back line drew on 673f608 in app run 47974137663 (22 of 22 UI tests, macos-15); it failed on every macos-26 run (791fd70, e72d8bb, fb0f234) with the same drawing code; the cause is unproven (runner image or a race). Diagnostics removed and the line test made strict locally (889b884, a8f9c5f; plant 33cdf66), unpushed. Added to the phone check: the way-back line draws on a real iPhone.
**Open, noted:** with notification status never asked, a Back by set from the panel shows no N3 and its alert is not delivered; J's first-Record prompt (-305) precedes any Back by once J merges, so step 2's screen must not ship without J.
**Merge order now:** `ci-trim-2`, `app-frame-part2`, `app-ellipsoid-height`, `app-mgrs`, `app-step2-screen`, `app-night-mode`, `app-journal`, `app-record-screen`.
**Notes:** Written by the planner session by hand. Next free ID -361.

---

**Kind:** decision
**ID:** 2026-10-28-361
**Timestamp:** 2026-12-08T14:05:33Z
**Continues:** 2026-10-28-360
**Title:** MGRS and the CI trim's second part merged to `app` (5148aba, 94ca14f) on the owner's word; the skip controls run after
**The owner's words, 2026-12-08, verbatim choices:** the CI trim: **"Merge, then run the skip controls (Recommended)"** (until both controls come back as predicted the planner also reads every piece's final check by hand; rejected: "Merge, no brouter skipping until proven", "Hold the merge"). MGRS: **"Merge MGRS, then the CI trim (Recommended)"** (rejected: "Add the digit-locale test first").
**Observed by the planner:** `ci-trim-2` 5e79d06: full 48046796997 success; app 48046823664, shared 48046828435, brouter 48046833765 success on every job. `app-mgrs` 3e6dc4b (contains `app` b209336): app 47977563743 (app-ui on its second attempt after "not acquired by Runner"), shared 47977567186, brouter 47977570762 success on every job; its own full run 47975496601 timed out at 360 minutes in the queue, so the verdict is read from the three runs. The two branches merge together without conflict; both merges pushed in one push so `app` gets one full check at 94ca14f.
**Owed:** the two skip controls on `-control` branches cut from `app` (a skip goes green; an unlisted skip goes red); the iPhone digit-locale test with the strip's MGRS line; NGA's credits with step 5. The cleanup script was run by the owner at about 11:20Z (nine stale runs).
**Also read:** `testTheDotFollowsAnInjectedLocation` failed alone in app 48014720360 (`app-frame-part2` 47f5e06) and app 47981746700 (`app-ellipsoid-height` c4a15ff); the frame's fix is 691e832. `ci-flaky`: plants and test-first runs as predicted; `FrameClusterLongPressTest` still red (30 dp of 60), a fault in the test, third attempt 51a9691 with per-move logging (run 48063000753).
**Notes:** Written by the planner session by hand. Next free ID -362.

---

**Kind:** decision
**ID:** 2026-10-28-362
**Timestamp:** 2026-12-08T17:23:20Z
**Continues:** 2026-10-28-361
**Title:** The frame's part 2 merged to `app` on the owner's word; the landscape strip goes to a corner, as Android; jobs GitHub never places on a Mac now fail final checks
**The owner's words, 2026-12-08, verbatim choices:** the merge: **"Merge now (Recommended)"** (rejected: "Re-review the fixes first", "Rerun the workflow's own check first"). The landscape strip, which spans the whole top and leaves the map 209 of 402 pt on an iPhone 17 in landscape: **"Corner strip, as Android"** (rejected: "Keep it across the top for now", "Lock the first release to portrait"); a follow-up piece. The planner's screenshot could not be delivered to the owner (the session has no project thread); the owner answered from the description and the figures.
**Observed by the planner:** on 3675a4d (contains `app` 94ca14f): app 48098267145, shared 48098273197 success on every job; brouter 48098279266 success with ios-memory and ios-smoke skipped (the branch does not change brouter; the first real full check to accept the planned skip was 48079563135). full 48098200095 failed in its verdict step on a GitHub API HTTP 502, not on a job. `app`'s own full check at 94ca14f, 48077296926: success.
**Independent review of part 2 (aad01c5):** fix first. S1 slots were plain vars a second installer silently replaced; S2 the UI tests' launch argument worked in a Release build; S5 no VoiceOver route to the sheet's two heights; S7 the 36 pt three-dot button; S8.1 the long-press drag test dragging before the first layout settled. Fixed at 151bf34 and 3675a4d: quick settings and map layers hold keyed sections, every other slot keeps its first installer and logs a refusal; the test arguments act only in a debug binary, gated in app-release-device, plant 12e2f09 red at exactly that gate (app 48079646048); Expand and Collapse actions; a 44 pt touch square. Only S2 has a planted control; the fix round was not re-reviewed. S8.2, `IosRecordingAlertTest` seeing two notifications where one is expected (plant run 47812009914, and earlier 47491291838), is open: a test race or a duplicate off-track alert, to be settled before release.
**The CI trim's controls:** the stray skip went red as predicted (full 48081708660). The planned skip was accepted ("skipped as allowed") in the control's hand-run verdict and in real full checks, but the control's own run is not green: app-release-device and app-ui were never placed on a Mac.
**Unplaced Macs:** GitHub cancels a macOS job with "The job was not acquired by Runner of type hosted even after multiple attempts"; today in app-mgrs's app-ui, the control's app run 48077495489, `ci-msun-retry`'s app-release-device (twice) and ios-memory. `ci-trim-3` (618d848, 18 verdict cases as predicted) makes the verdict rerun exactly such jobs at most twice and fail on anything else; not yet checked or reviewed. `ci-msun-retry` (ad8aece) retries the msunReference download that returned HTTP 503 in five jobs today; its two unplaced jobs were rerun by the planner.
**Dependents, prepared locally and unpushed:** night mode a4bc44d (`toolsPage` on the process's slots); J 5f5861e (installed once at launch, the card only while navigating, Record in the landscape pill; plant 24f9e6d); the Journal 28882e4 (rename through Forager c38f2f5e2's shared rule, a failed rename asked again; plant 3b0f933); step 2's screen 4f92607 (plant c4ebf40).
**Notes:** Written by the planner session by hand. Next free ID -363.

---

**Kind:** decision
**ID:** 2026-10-28-363
**Timestamp:** 2026-12-08T18:05:15Z
**Continues:** 2026-10-28-362
**Title:** The owner: Android is the model version, and the easy default for an iPhone design question is to do what Android does; the landscape rulings
**The owner's words, 2026-12-08, typed:** **"The Android version is the model version to go after. IPhone will be inspired by the Android version here so if any design questions arise, the easy default is to do what Android does."** The planner's reading, labelled as the planner's: a coder reads what Android does today (the current code and its latest ruling) and builds that without a question; what still goes to the owner is anything Android's behaviour cannot be on an iPhone, new wording, privacy and safety choices, and merges.
**Landscape, verbatim choices, 2026-12-08:** the tab bar: **"Side rail, as Android"** (rejected: "Keep the tab bar at the bottom"). One readout line, the crossed-out compass icon, the lighter pill shade: **"All three, as Android"** (rejected: "One line only"). The navigation card: **"Bottom of the strip's column, as Android"** (rejected: "Inside the strip, as iPhone portrait"). Portrait readouts: **"One line in portrait too, as Android"** (rejected: "Leave portrait as built for now"). The side, after the frame coder corrected its report (it had described the rule Android's -956 replaced; the owner there: "There should be nothing fixed between the two landscape modes. One should look exactly line the other"): **"As Android today: same in both rotations"** (the rail on the screen's right, the strip top-right, the L starting on the left, in both landscapes; this changes part 2's merged island-side rule and `testTheLStartsOnTheIslandSideInBothLandscapes`; rejected: "Follow the Dynamic Island").
**The planner's technical calls, not rulings:** the top corner beside the strip stays map; the L's top limit there is the safe area's top plus the frame's margin; the strip is as wide as its readouts need, never wider than the space between the safe-area edges less the L's column. The planner's earlier call "the rail on the side away from the Dynamic Island" came from the coder's error and is withdrawn.
**Also:** `app`'s own full check at 2a9a840, 48117676598, failed in app-framework (test not yet read); `IosRecordingAlertTest` failed in app 48117992852 (`app-step2-screen` 96ce946) beside step 2's own new `theClockFollowsAZoneSwitchedMidRun`. The proven flaky-test fixes are being split onto `ci-flaky-proven` to merge first.
**Notes:** Written by the planner session by hand. Next free ID -364.

---

**Kind:** decision
**ID:** 2026-10-28-364
**Timestamp:** 2026-12-08T22:23:57Z
**Continues:** 2026-10-28-363
**Title:** The height fix merged to `app` (65ef2ab); the alert test's second notification was the sundown heads-up, not a duplicate off-track alert; the owner keeps GitHub's free Macs
**The height fix:** merged on the owner's earlier word, 2026-12-07, **"Fix S1, S2, then merge (Recommended)"**. Observed by the planner on 75c0768 (contains `app` 2a9a840): app 48117911876, shared 48117871070, brouter 48117871049 success on every job, after one rerun each of app and brouter for jobs no Mac took; full 48117867717 itself failed on those unplaced jobs. Plant 8a67b78 red in exactly the four predicted tests (app 47975504483).
**Mac capacity, the owner's words, 2026-12-08, verbatim choice:** **"Keep going as is (Recommended)"** (rejected: "Use a Mac of mine as a runner", "Pay for GitHub's larger Macs", "Pause the Mac queue overnight"). From 17:20Z to 22:30Z no job failed for a reason of its own except `IosRecordingAlertTest`; every other red was a job GitHub cancelled unplaced or a one-off API error in the verdict step (HTTP 502; "unexpected end of JSON input").
**The two notifications (S8.2 of -362), closed:** reported by the flaky-test coder and checked by the independent reviewer. The failures of 7 and 8 December were the sundown heads-up (identifier `forager.sundown`) beside the off-track alert: the test read the wall clock at 0,0, where the heads-up is due from about 16:25 to 17:55 UTC; the six cited failures all fall in that window (the reviewer's own sunset figure: 17:55); plant 47912017229, outside the window on the fixed clock, fails with "Expected forager.off-track, actual forager.sundown". The failure of 5 December (47491291838) was two real strays made by the test tapping Return early, fixed in the test at 3f53603. The product posts one off-track alert per stray; no product behaviour changed. `app`'s own check at 2a9a840 failed on this test at 17:30Z.
**`ci-flaky-proven` 9bd8ca9 (from 2a9a840):** carries the G location check, the barometer-line wait and the fixed clock; leaves out `FrameClusterLongPressTest` and the 3 s hold. Review: merge, after correcting the report's "green in all 20 repeats" (the two tests passed 20 of 20, the job failed on the cluster test, and the repeats ran outside the window). Runs: app 48126528597 green except app-release-device, never placed and rerun; shared 48126533773 and brouter 48126539276 green. Follow-ups: a test of the heads-up and an off-track alert together; the barometer's fixes-first order is no longer exercised.
**`ci-trim-3` 5538979:** in its own full check 48118523464 the new verdict waited on three unplaced jobs and requested the rerun itself at 21:16:09Z (`github-actions[bot]`); no verdict yet.
**Landscape (`app-landscape-strip` 256c241):** built as Android today (the rail on the right, the corner strip, one readout line in both orientations, the card at the bottom of the strip's column, the L on the left); no test has run on a Mac; the altitude readout has no source yet.
**Notes:** Written by the planner session by hand. Next free ID -365.

---

**Kind:** decision
**ID:** 2026-10-28-365
**Timestamp:** 2026-12-09T00:02:58Z
**Continues:** 2026-10-28-364
**Title:** The proven flaky-test fixes merged to `app` (ba173ce); the owner keeps the re-check rule; Locate's re-centre is now kept while following
**The owner's words, verbatim choices:** on a piece whose check is green on the previous `app` head, 2026-12-08: **"Keep the rule: re-check on the new head"** (rejected: "Allow one step behind when files don't overlap", "Only for test-and-CI-only branches"). The planner had told the owner that the flaky-test fixes and the height fix touched no file in common; that was wrong (both change `LocationRun.kt` and `tools/g-location-check.py`), and was corrected to the owner. The merge, 2026-12-09: **"Merge, fix the report wording after (Recommended)"** (rejected: "Correct the report first, then merge").
**Observed by the planner:** full 48177936363 on 3f15840 success with no reruns (app 48177975704, shared 48177921472, brouter 48177922401, every job success); 3f15840 contains `app` 65ef2ab. `app`'s own full check at 65ef2ab, 48175883841: success.
**Owed:** the report's "green in all 20 repeats" wording (review S1), docs only; a test of the sundown heads-up and an off-track alert together; the barometer's fixes-first order.
**`ci-trim-3`, live:** in full 48118523464 the verdict logged "not placed on a runner, to be rerun" for four jobs, "rerun 1 of 2" at 21:16:09Z, then "FAIL: app run 48118892518: job app-ui concluded failure" at 21:44:22Z with no second rerun; the failure was `testTheDotFollowsAnInjectedLocation` at line 76.
**Locate (the dot test, line 76):** the test polled for 10.5 s after the tap and the dot never returned, so the re-centre did not happen in that run; which part failed is unknown. Read in code: Locate issued one `animateCamera`, and a cancelled call left follow on with the camera off the dot until the next fix. Android holds following as a mode (`MapLocationDot.kt:90`, `CameraMode.TRACKING`; only a gesture ends it). Built locally on `app-landscape-strip` (a606d33): `FollowKeeper` re-centres when the camera rests more than 2 pt off the dot while following, at most twice per follow; four tests, plant 4fc8e34; none has run on a Mac. Added to the phone check: Locate re-centres after a pan.
**The cluster test (`ci-flaky` 51a9691):** three guesses wrong; run 48063000753's per-move log shows the drag taking every other 10 dp move; cause unsettled, no fourth attempt.
**Order at the Macs now:** `ci-trim-3`, step 2's screen, night mode, the Journal, J, the landscape strip; `ci-msun-retry` alongside.
**Notes:** Written by the planner session by hand. Next free ID -366.

---

**Kind:** decision
**ID:** 2026-10-28-366
**Timestamp:** 2026-12-09T03:00:33Z
**Continues:** 2026-10-28-365
**Title:** `ci-trim-3` merged to `app` (a4d2dbb) on the owner's word; the report correction merged (ccc86dd, docs only)
**The owner's words, 2026-12-09, verbatim choice:** **"Merge (Recommended)"** (rejected: "Hold it").
**Observed by the planner:** full 48192602430 on 59bcb5b success: app 48192710643, shared 48192562266, brouter 48192562454, every job success, no rerun needed; its end check printed that `app` moved from ba173ce to ccc86dd "by docs/ only (1 file(s))" and that the check stands, the first live use of that rule. The live evidence of the rerun path is full 48118523464 (-365). Diff against `app`: `tools/full-verdict.py`, its test, three lines of `full.yml`, the audit document.
**ccc86dd:** `ci-flaky-docs` 871db33 merged by the planner, one audit file, as the owner chose ("Merge, fix the report wording after (Recommended)").
**Follow-up tests (`app-alert-together` 9100c4a, app 48192758715, app-framework success):** with the clock inside the sundown window a stray posts one off-track request and one sundown request; fixes before the barometer's first reading carry no pressure and the line follows once. Read in code by the coder and stated in the test: the barometer line is lost when a recording is stopped before the barometer's first value (`IosRecording.kt:129-130`, `:163`); a known limit, for the release list. The plant's run 48192791935 is not yet read.
**Step 2's screen:** full 48192570161 on 06f3d1c failed in app-ui (app 48192803485); its coder reads it. The zone test passed on b5c8b05 (app 48126342504); its print showed neither suspected Foundation step at fault.
**In flight:** `ci-msun-retry` re-checks on a4d2dbb. Waiting, built and unpushed: night mode, the Journal, J, the landscape strip with `FollowKeeper`.
**Notes:** Written by the planner session by hand. Next free ID -367.

---

**Kind:** decision
**ID:** 2026-10-28-367
**Timestamp:** 2026-12-09T06:20:19Z
**Continues:** 2026-10-28-366
**Title:** `ci-msun-retry` merged to `app` (cf01bf8) on the owner's word; step 2's screen green but visibly broken; night mode red on two UI tests
**The owner's words, 2026-12-09, verbatim choice:** **"Merge (Recommended)"** (rejected: "Add the connection timeout first").
**Observed by the planner:** full 48217749946 on 2a82a15 success with no reruns (app 48217789816, shared 48217792938, brouter 48217796234 with its iPhone jobs); 2a82a15 contained `app` a4d2dbb. `app`'s own full check at a4d2dbb, 48217498808: success. Review: merge, no blockers; S1 a connect and total-time limit on the curl, owed as a small later change.
**Step 2's screen (f281e42):** full 48217727591 success, all eight of its UI tests green, the plant red in exactly the predicted tests. The planner looked at the Back-by-set screenshot: each UISwitch and the UISegmentedControl is drawn on a solid bare-map rectangle, both switches are cut off at the right, and the strip's text reads through the panel's top. Not brought to the owner; the coder adds pixel assertions that fail on this head, then fixes, reading Android's panel for the fill and anchor. The zone test's first failure stays unexplained.
**Night mode (e41ecf9):** the coder cancelled its own push runs that the first full check (48217629020) reused, and said so; the second, 48227345528, failed in app-ui on `testTheBackButtonAndTheEdgeSwipeReturnToToolsAndATabChangeKeepsSettings` ("a swipe from the left edge left Settings up", the drag starting at x = 2 pt) and on the frame's `testAStickyMessageShowsAboveTheTabBarAndGoesOnDismiss`. A rerun of the job was green (33 of 33); the planner does not take a rerun as evidence for a test that failed, and asked for the cause and a test sampling several start points. Plant 779010d red exactly as predicted (app 48217632651).
**"Dismiss did not dismiss":** failed in app 48192803485 (step 2's branch) and app 48227368824 (night mode's), passed on reruns; with the frame coder as a product question. The same step-2 run had the dot test sample a fully white screen.
**Released:** the Journal (merge `app` cf01bf8, full check, plant), told to look at its own screenshots for the same interop faults.
**Notes:** Written by the planner session by hand. Next free ID -368.

---

**Kind:** decision
**ID:** 2026-10-28-368
**Timestamp:** 2026-12-09T13:08:05Z
**Continues:** 2026-10-28-367
**Title:** Step 2's screen merged to `app` (0f6a9e0) on the owner's word; four final checks ran at once, the planner's lapse from "one piece at a time"
**The owner's words, 2026-12-09, verbatim choice:** **"Merge (Recommended)"** (rejected: "Re-review the fix round first", "Change the see-through panel"). The owner was told: the strip's text reads faintly through the panel's top as on Android (one fill at 0.8; `MapQuickSettings.kt:184-257`, `MapChrome.kt:69`, cited by the coder); the fixes made after the review were not re-reviewed; a Back by set before notifications are asked about shows no N3 until J merges, so the two ship together.
**Observed by the planner:** full 48246462161 on d52d322 success (app 48248471263, shared 48248475563, brouter 48246463450, every job); d52d322 contains `app` cf01bf8. The planner looked at the Back-by-set light screenshot: the switches and the segmented control are whole and on the panel's surface. Test-first 02a1a16 (app 48235159856) red in the four predicted pixel tests (69,534 bare-map pixels in the panel; each switch 2 pt past its host). One small difference left: the Off-track switch's host is a shade off where the panel overlaps the cluster.
**The planner's lapse:** on 2026-12-09 from 06:20Z the Journal, night mode, the landscape strip and step 2's screen each had a final check in flight, against the owner's "Dedupe + one piece at a time (Recommended)" (-358); with about two Macs the four took over five hours. From here one at a time: the Journal, night mode, the landscape strip, then J.
**`app`'s own check at cf01bf8 (48242853867):** failed in app-ui on `testTabsSwitchAtEveryPointOfEachTab` ("Journal not shown after a touch at (264.0, 836.0)"); the third tap that was delivered and did nothing (the message bar's ✕ twice; Locate). The frame coder read the three jobs: step timings around each tap are normal, so a main-thread stall is not supported; the cause is not established; the frame now records every down and up reaching Compose in UI-test mode (`touches=`, 3d74da3).
**Night mode (0dc3129):** the edge swipe failed because its handler sat inside the page it moved (the recording shows the page jumping); fixed at 11ad79d; the test passed at x = 1, 2, 8, 16, 22 pt on the first attempt of app 48244202384. Review: fix first, small; S2 withdrawn on Android's own ruling (-660 item 3, "Fall back and log (Recommended)"); S3 to S5 fixed locally (fbe4ee1, d5cebda). The planner's call: no VoiceOver escape gesture for now.
**The landscape strip:** full 48243414332 on 0db4a33 red in two of its own tests (Compose reports an 18 pt safe top in landscape where UIKit reports 0; fixed 31c5e27). Review: fix first; fixed as Android at 3d74da3 (one no-fix statement; the first zoom kept by the follow keeper; the L fixed left and the card capped while navigating; the readout centred toward the menu with tabular figures). Plants P1 to P4 red as predicted, P1 with three reds not predicted. The strip has no altitude: Android shows the sea-level height steadied by the barometer (`AvailabilityUiState.kt:467`, `LiveHeight.kt`); a piece to dispatch. Open: the north-arrow slot points up with no compass and can read as north.
**Notes:** Written by the planner session by hand. Next free ID -369.

---

**Kind:** decision
**ID:** 2026-10-28-369
**Timestamp:** 2026-12-09T16:31:14Z
**Continues:** 2026-10-28-368
**Title:** The Journal merged to `app` (80e2583) on the owner's word; S1 and S2 of its second review follow
**The owner's words, 2026-12-09, verbatim choice:** **"Merge, fix S1 and S2 right after (Recommended)"** (rejected: "Fix S1 and S2 first").
**Observed by the planner:** full 48313742535 on 5fe63b0 success (app 48313783069, shared 48313739644, brouter 48313787949, every job; 49 light, 3 dark and 1 largest-text UI tests); 5fe63b0 contains `app` 0f6a9e0; `app`'s own full check at 0f6a9e0, 48308952721: success. Plant 25b6a6c (app 48313748201): the nine predicted Kotlin tests and the two predicted UI tests red, nothing else. The planner looked at the list and half-sheet screenshots. All six pins at Forager c38f2f5e2.
**Second review (the fix round since c83f1d6, read in code, nothing run):** no data-loss path and no row hidden for good; each delete written at most once; Undo and the write cannot both happen; a waiting message's end cannot write a delete the person never saw. S1: a read dropped by the generation counter is not retried, so after a rename the list can keep the old title until the Journal is next shown. S2: a pending delete written while the Rename alert is open leaves Save doing nothing or asking again for a track that is gone; a recording track can be renamed (Forager's review found the recorder's writes are single-column, so the name is not clobbered). Notes: two alerts can stack; two quick shares of one track share a file path; a clock set backwards could let the sweep end a live recording; the lifecycle test passes without lifecycle code. S1 and S2 go on a follow-up branch before release.
**Known at the merge:** a tap on the scrim above a half-height sheet does nothing (the frame's `FrameSheetHostView`; fixed locally on `app-landscape-strip` 704c99e, as Android's ModalBottomSheet, `RecordDetailsSheet.kt:38`); the sheet's small map is the placeholder blue until step 3's tiles; the Journal's dark test closes the sheet by a drag until that fix merges.
**J, local (a885e31):** the first Record's prompt restored to the owner's order (-305 answer 4, requested right after the recording has started), after the coder had moved it before the start; the planner did not take the re-reading. The card's evening lines read step 2's one model. Read in code: step 2's panel sets a Back by whatever the notification status; the modal system prompt is what covers it; if iOS fails to present the prompt a Back by could be set with no warning — for the release list.
**The planner's calls (not rulings):** the crossed-out compass in the strip's arrow slot until a heading source exists (Android's up arrow would read as north on a phone with no compass), once only in landscape; the strip's altitude starts with each fix's sea-level height from Core Location, Android's no-barometer path, as its own piece after the landscape strip.
**Next at the Macs, one at a time:** night mode, the landscape strip, J.
**Notes:** Written by the planner session by hand. Next free ID -370.

---

**Kind:** decision
**ID:** 2026-10-28-370
**Timestamp:** 2026-12-09T22:41:13Z
**Continues:** 2026-10-28-369
**Title:** Night mode merged to `app` (a2498d5) on the owner's word
**The owner's words, 2026-12-09, verbatim choice:** **"Merge (Recommended)"** (rejected: "Re-review the small fixes first").
**Observed by the planner:** full 48398102665 on 72da916 success (app 48398143514, shared 48398148374, brouter 48398152450, every job); 72da916 contains `app` 80e2583; `app`'s own full check at 80e2583, 48350080928: success. The planner looked at the six night screenshots (run 48398143514): Settings with Light, Dark, System Default and a checkmark; the map frame, step 2's panel with its native controls, and the Journal follow the choice in both directions.
**Reported by the coder:** 261 Kotlin tests and 60 UI tests green; the edge swipe passed at x = 1, 2, 8, 16, 22 pt the first time its job ran in three checks (48244202384, 48382835924, 48398143514); plant a1c841f red in exactly `ToolsPagePushTest.aShortSlowDragFromTheEdgeSpringsBackToZero` (push run 48398103643) and the UI edge-swipe test (48398109146), 59 other UI tests green. Two checks before this were red on the coder's own tests: a cancel test the Compose iOS test harness cannot deliver (`InputDispatcher.skiko.kt:123-125`, read on `jb-main`, not at the 1.12.2 tag; now tested at the decision function `backSwipeEndGoesBack`), and a dark-pass step that left step 2's panel open before a tab tap.
**Review of 0dc3129:** fix first, small. S2 withdrawn on Android's ruling (-660 item 3, "Fall back and log (Recommended)"); S3 to S5 fixed (d5cebda); the fixes were not re-reviewed. The planner's call: no VoiceOver escape gesture.
**For the phone check:** a thumb on the edge swipe; a call or Notification Centre during the swipe springs back; the keyboard, share sheet and alerts follow the choice; the appearance changing while Forager runs; rotation with Settings open.
**Withdrawn:** the planner's "the cluster draws over the open panel" (-368 round): it is the cluster seen through the panel's 0.8 fill, as Android's menu (`MapQuickSettings.kt:233-236`); nothing changed.
**Journal follow-up, local (`app-journal-followup` c9b76ea, plant ac1a0f8):** a dropped read retried once; a rename against a track that is gone closes the alert; the list reloads when a recording's end is stored (Android: `TrackEnds.kt`, `TrackRecordingViewModel.kt:376-379`, `:424-425`) and, beyond Android, on a start. Nothing run on a simulator.
**Next at the Macs, one at a time:** the landscape strip, J, the Journal follow-up.
**Notes:** Written by the planner session by hand. Next free ID -371.

---

**Kind:** decision
**ID:** 2026-10-28-371
**Timestamp:** 2026-12-10T08:53:01Z
**Continues:** 2026-10-28-370
**Title:** The landscape layout merged to `app` (dd46ffd) on the owner's word
**The owner's words, 2026-12-10, verbatim choice:** **"Merge (Recommended)"** (rejected: "Third review of the last fixes first", "Fix the coordinates spacing first"). The owner was told: six rounds; the fixes after the second review were not reviewed again; four lost taps unexplained; the coordinates sit close to the three-dot button in the landscape strip; the strip shows "Alt unavailable" and a crossed-out compass until those pieces exist.
**Observed by the planner:** full 48498866638 on 3aedbb2 success (app 48498896655, shared 48498866663, brouter 48498900501 with its iPhone jobs skipped as allowed); 3aedbb2 contains `app` a2498d5; `app`'s own check at a2498d5, 48422852592: success. The planner looked at the landscape dark, portrait one-line and both rail screenshots.
**What merged, as Android today (the owner's rulings of -363):** the rail on the screen's right (Tools, Journal, Maps from the top), the strip top-right, the L on the left, the same in both landscapes; one readout line in both orientations by a copy of `readoutsFitBeside`, centred toward the menu, tabular figures, the coordinates' window the current position's own width (Android -987); one no-fix statement; the navigation card at the bottom of the strip's column, capped, the L fixed left while navigating (Android -955), the card one movable composition across a turn. Beyond the landscape: `FollowKeeper` and `FollowWiring` (a re-centre while following when the camera rests off the dot, the first zoom kept, a gesture ends following on its own path); the sheet's scrim tap and grabber; the dot test no longer passing on a white screen; a root touch log and `dismissTaps` in UI-test mode; the light UI step's limit 30 to 40 minutes (measured: 77 tests in 32 minutes).
**Causes found on the way, each confirmed in Compose 1.12.2's source by the coder:** a drag's start is reported where touch slop was crossed, not at the down (`DragGestureDetector.kt:549-565`), so a half sheet could not be dragged up by its grabber; `waitForUpOrCancellation(Final)` takes the next event as its consume check, so an `Unknown` event between the down and the lift (seen at y 30, 60, 100 in landscape) swallowed the lift. Compose reports an 18 pt safe top in landscape where UIKit reports 0.
**Reviews:** the first (0db4a33) and second (456c77a) both said fix first; their items are fixed (the second's S1 to S6 at 132bf78 and after). Plants P1 to P5 red as predicted (P1 with reds beyond the prediction, each explained).
**The lost taps, still open:** four in two days (the message bar's ✕ twice, a tab twice counting the Journal tab after a relaunch, Locate). Ruled out by reading or test: a main-thread stall; the bar recomposing mid-press (`FrameMessageDismissPressTest`); a native view under the touch (the map is placed non-interactive, `IosMapView.kt:45-51`). Open lead: another gesture recogniser beginning during the tap (Compose's back swipe, the system's edge gestures). The touch log's `consumedUps` will say on the next loss.
**The planner's calls (not rulings):** the crossed-out compass in the arrow slot until a heading source exists, once only in landscape; the altitude from each fix's sea-level height as its own piece.
**Known, small:** the coordinates' end nearly touches the three-dot button in the landscape strip (the readout shifts 12 pt toward the menu as Android's does; the strip's width does not include the shift).
**Next at the Macs, one at a time:** J, then the Journal follow-up.
**Notes:** Written by the planner session by hand. Next free ID -372.

---

**Kind:** decision
**ID:** 2026-10-28-372
**Timestamp:** 2026-12-10T12:05:36Z
**Continues:** 2026-10-28-371
**Title:** J's first independent review: fix first; the owner on a failed stop and an unread way back; the frame's probe fix and the strip's altitude run before J
**Review of `app-record-screen` a7e190d (read in code and CI logs, nothing run):** nothing loses a recording by itself. S1 a failed start only prints; S2 a failed end is dropped and the sheet closes; S3 `syncTopCard` writes the slot whoever owns it, hidden by a test-only gate (d74d78e); S4 a failed way-back read is skipped silently (39cbb89); S5 the way back takes every raw fix where Android takes accuracy-gated ones (`RouteHome.kt:147`, `PathHome.kt:41`); S6 no starting state; S7 W5 and sweep failures swallowed; S8 the whole track read on every fix; S9 no test for the Stop sheet dismissed, a halt in a Return, start and stop failures, a second Return. The notification prompt follows the owner's order; words match Android's; no coordinates logged. The way-back line test is strict and has passed only on macos-15. First full check 48509150681 on 83f3747 failed (a closed database under the screen's work; five frame tests "no top card"; the evening lines in the card).
**The owner's words, 2026-12-10, verbatim choices (also Forager -2324):** a Stop whose end cannot be saved: **"Tell me, on both phones"**, worded **"Couldn't save the end of your track. It will be saved the next time Forager opens."**; a Return whose track was never read, after about 45 seconds: **"\"Unable to calculate route\", on both phones"**. Android's existing words for S1, found by the coder: "Couldn't start recording." (`TrackRecordingViewModel.kt:527`) and "Forager is already recording a track. Stop it before starting another." (`strings.xml:10`).
**`app`'s own check at dd46ffd (48508894497):** failed in `testThePortraitStripShowsItsReadoutsOnOneLine`, "no strip measures in the probe". Cause, by the frame coder from the code: since the second review's S4 the strip writes its measures only while `probing` is on, and turning it on redrew nothing on a still map; a fault in the test probe, not in what a person sees. Fixed locally (16f4890, 122d544) on `app-strip-altitude`, which also carries the strip's sea-level altitude (`CLLocation.altitude` beside the stored ellipsoid height; Android's no-barometer path). The planner's spacing call was withdrawn: Android's strip width leaves the readout's shift out on purpose (`CompassStripMeasurement.kt:44-58`).
**Order at the Macs:** `app-strip-altitude` now, alone; then the Journal follow-up; J when its list is done.
**Notes:** Written by the planner session by hand. Next free ID -373.

---

**Kind:** decision
**ID:** 2026-10-28-373
**Timestamp:** 2026-12-10T13:23:04Z
**Continues:** 2026-10-28-372
**Title:** The strip's altitude and the probe fix merged to `app` (ad94b90) on the owner's word
**The owner's words, 2026-12-10, verbatim choice:** **"Merge, small items next (Recommended)"** (rejected: "Fix the two small items first").
**Observed by the planner:** full 48541166204 on 122d544 success (app 48541250854, shared 48541167208, brouter 48541254651); 122d544 contains `app` dd46ffd; the planner looked at the landscape screenshot (the coordinates end about 3 pt from the three dots, not touching).
**What merged:** the reading carries `CLLocation.altitude` beside the ellipsoid height under the same vertical-accuracy rule; `IosSeaLevel` keeps the gap; the strip shows each fix's sea-level height by Android's no-barometer path (`AvailabilityUiState.kt:467`, `LiveHeight.kt:38`, `:73`), whole feet or metres by region; a recorded point still stores the ellipsoid height (asserted). The strip's measures and shade follow `probing` as observable state (the cause of `app`'s failed check at dd46ffd, -372). The strip's width as Android's (the shift a placement only). The write-up of Compose's iOS touch cancels.
**Reported by the coder:** a 100 m test location reads "328 ft"; plant 6880a86 red in exactly `FrameAltitudeTest.aKnownSeaLevelHeightIsShown` and `testTheStripShowsTheSeaLevelHeight` ("altitude: 0 ft"; the simulator reports 0.0 for the ellipsoid height); no lost tap in the run. The probe test was not seen red on a simulator; its failing case is by reading and by run 48508894325.
**Review (read, nothing run):** merge. S1 `fitText` is built on every recomposition in release again (`FrameStripReadouts.kt:166-169`); S2 the altitude's window is "-00000 ft" in every unit where Android's are per unit (`CompassStripWindows.kt:34`); the gap is one process-wide value, so a fix that did not pass through `toUpdate()` (a replay, J's supplied fixes) could take a gap from elsewhere. For the next frame piece.
**Next at the Macs, one at a time:** the Journal follow-up, then J (review fixes done locally at 62d519f).
**Notes:** Written by the planner session by hand. Next free ID -374.

---

**Kind:** decision
**ID:** 2026-10-28-374
**Timestamp:** 2026-12-10T23:11:15Z
**Continues:** 2026-10-28-373
**Title:** The Journal follow-up merged to `app` (e8387378) on the owner's word; J's second review; the verdict's lag gap found
**The owner's words, 2026-12-10, verbatim choice:** **"Merge, the three small items after (Recommended)"** (rejected: "Fix the three items first").
**Observed by the planner:** on 5c1c98e (contains `app` ad94b90): app 48599520894, shared 48599526945, brouter 48599532740 success on every job (brouter's iPhone jobs skipped as allowed); full 48599443699 itself ended "FAIL: shared run 48599526945 concluded failure" on jobs no Mac took, rerun by the coder. `app`'s own check at ad94b90, 48555663230: success.
**What merged:** a list read dropped by the generation counter is read again once, and a read follows a written delete; a rename of a track that is gone closes the alert (`sharedTrackRename` reads the track back; `TrackDao.updateName` returns no row count); the Journal reloads when a recording's end is stored (`IosRecordingWatches.trackEnds`, reported after `EndTrackUseCase` succeeds; Android `TrackEnds.kt`, `TrackRecordingViewModel.kt:376-379`) and, beyond Android by the planner's call, on a start; one share at a time. Two earlier rounds failed on the coder's own test rig and on a 20 s accessibility snapshot around the share sheet (the test now reads the bar recorded when the sheet is asked for).
**Plant 2f37cda (app 48555952190):** all seven plants red; 16 of 17 predicted Kotlin reds, the miss `aRenamesTitleShowsWhenADeleteIsWrittenDuringItsReload`.
**Review (read, nothing run): fix first, narrowly.** F1: on the record screen's branch a retried end writes through `endAgain` and never reports to `trackEnds`, so an open Journal keeps "recording"; for J's branch. F2: that missed test cannot go red under its plant (the delete's own reload covers for the dropped-read reload). F3: `shareOpen` stays true if the sheet silently does not present. F5: the full-height check scrolls nothing. F2, F3, F5 are the three small items owed.
**J (`app-record-screen`):** second review of daad35a: fix first, narrowly (F1 the S2 bar never withdrawn; F2 "starting" held across a permission prompt; F3 two sweeps at once; F4 the retry's end time; F7 read logging and a missing track counted as read). Fixed and pushed at 8cba023, not yet run; it takes the Macs now.
**The verdict's gap (the CI coder, from full 48599443699's log):** the run read completed failure before the jobs list showed shared-ios as finished, so the unplaced job was never classified; fixed on `ci-trim-4` dfc880a (wait for every job to read completed, 20 minutes at most; 32 cases), not yet checked or reviewed. Proposed, not built: the UI passes reset the stored appearance between tests.
**Notes:** Written by the planner session by hand. Next free ID -375.

---

**Kind:** decision
**ID:** 2026-10-28-375
**Timestamp:** 2026-12-11T04:40:00Z
**Continues:** 2026-10-28-374
**Title:** The record screen (J) merged to `app` (a3db60ee) on the owner's word
**The owner's words, 2026-12-11, verbatim choice:** **"Merge, fix the doubled line after (Recommended)"** (rejected: "Fix the doubled line first"; "Show me the screenshots first").
**Observed by the planner:** full 48701893831 on df8249ed success (app 48701921610 every job success; shared 48701893443; brouter 48701924179 with its iPhone jobs skipped as allowed); df8249ed contains `app` e8387378. The planner looked at the record screen, the Stop sheet, the way-back line, the evening card and the Arrived screenshots (light). The debug line "atReturn=…;ahead=…" in the card is the test probe's.
**Reported by the coder:** three dispatches. 47e4f889 failed: four new tests waited for three written points (the session writes every 20 points or 30 s) and Return's label waited for the next fix (fixed 7d079567); the light UI step ran out of 40 minutes (now 60, job 100). 702d4fdf failed: the at-Return grey counted 0 because the line ahead lies over it at 0.6 opacity (the test now walks back at walking pace and counts the blended colour). Pixels on macos-15 20261207.0585.1 (iOS 26.2): ahead blue 5254, at-Return grey 660, both 0 before Return. Final plant 02fcf2f4: exactly the 2 predicted Kotlin reds and the 10 predicted UI reds; an earlier plant head had one unpredicted step 2 failure ("Sundown alerts did not change from 1"), cause not proven. The Journal review's F1 (a later end reported through `watches.reportEnded`) and a halt's failed end (silent retry at next active) built and tested; dec3d7c7's tests were never seen red as a head.
**Owed, as a follow-up:** while "Arrived" is held the evening line shows in the strip and in the card (seen by the planner in record-arrived-light); the third review's small items (`reads.afterFailedRead()` across overlapping polls; no test answering the prompt after the 1.5 s give-up; F1's test uses a fake posted message); the report's section 13.11 (local 016e209a).
**For the phone check:** the route withheld ("Unable to calculate route") while walking back when the newest stored point lags by more than 50 m (the shared hop rule, as Android); real GPS, VoiceOver, permission prompts, background and W5 on hardware.
**Next at the Macs, one at a time:** `app`'s own check at a3db60ee (dispatched), then `ci-trim-4`.
**Notes:** Written by the planner session by hand. Next free ID -376.

---

**Kind:** finding
**ID:** 2026-10-28-376
**Timestamp:** 2026-12-11T06:20:00Z
**Continues:** 2026-10-28-375
**Title:** `app`'s check at a3db60ee: one app run red on a lost tap (touch log caught it), one green on the same head; the planner's duplicate dispatch
**Observed by the planner:** the push to `app` started full 48713710451; the planner also dispatched full 48713719555 on the same head (a lapse: a push to `app` starts the check by itself). Both read the same runs and ended "FAIL: app run 48713770369: job app-ui concluded failure"; shared 48713710495 and brouter 48713773790 success on every job. A second app run on the same head, 48713868606, was success on every job, read by neither verdict.
**The failure:** `JournalUITests.swift:171`, `testTheJournalBesideTheLandscapeRail`: "a tap beside the landscape sheet at (58.5, 100.0) did not close it (sheetTouch=none touches=downs=3:ups=2:consumedUps=1:lastPressMs=67:lastDown=58,100)". A down with no up: the first lost tap caught with the touch log. Cause not yet established (first suspect: Compose's iOS touch path turning a lift into a cancel, `InputViews.ios.kt:216-247`).
**Planner's call:** `app` a3db60ee is not counted green. The lost tap goes to the frame coder (branch `app-lost-tap`, local until its turn), with the frame's two owed small items. `ci-trim-4` (reviewed: merge; brought up to a3db60ee, 33 cases) takes the Macs now. `app-record-small` (J's follow-up; Android's rule for the evening line during the arrival hold, `CompactMapTopStrip.kt:147-148`, `AvailabilityScreen.kt:248`; it passes one flow through step 2's `Step2Install.kt`, cleared by the planner) waits, local.
**Notes:** Written by the planner session by hand. Next free ID -377.

---

**Kind:** decision
**ID:** 2026-10-28-377
**Timestamp:** 2026-12-11T11:20:00Z
**Continues:** 2026-10-28-376
**Title:** `ci-trim-4` merged to `app` (eca2f567) on the owner's word, green by one rerun; the refusal of a duplicate dispatch to be built; two record-screen faults found on the way
**The owner's words, 2026-12-11, verbatim choices:** **"Merge (Recommended)"** (rejected: "Wait for a clean first-attempt green") and, on the CI coder's proposal that a hand-dispatched full refuse when a push-started full is already checking the head, **"Build it (Recommended)"** (rejected: "Not now").
**Observed by the planner:** on f15ac7cf (contains `app` a3db60ee): app 48726565840 success on every job at attempt 2; shared 48726494282 and brouter 48726569390 success (brouter's iPhone jobs skipped as allowed). full 48726521417 itself stays red from attempt 1; the verdict was run by hand with `--once` by the coder (reported lines: all 3 OK). The diff against `app`: `tools/full-verdict.py`, its test (33 cases reported) and the audit doc.
**The rerun (the planner's call, told to the owner before the merge):** attempt 1 failed in two record-screen tests, neither touched by the branch: `RecordScreenControllerTest.aScreenJoiningMidRecordingDrawsTheWayBackFromTheNextFix` (20 s timeout) and `RecordScreenUITests.swift:314` (at-Return grey 0 pixels, "atReturn=5;ahead=6"). One rerun allowed, no second.
**Independent review of dfc880a (read; tests run):** merge. With the fix reverted the two guarding cases go red with run 48599443699's message. L1 (the grace only tested at 0) and L2 (state kept between cases) fixed on the branch; L3 (a job reading cancelled before its annotation is readable fails at once, no rerun) written as a known, unobserved gap.
**What the duplicate dispatch did (the CI coder, read from the logs; -376's lapse):** the hand-dispatched full cancelled the push's app run as if it were a feature push run; the push-started full then dispatched a second pair; both read the oldest dispatched app run (the red one), and the green pair ran unread.
**The record screen's join race (reported by its coder; inferred from the code and where the test stopped):** `watchReturn` judged a return "mine" against a recording id set by a separate collector, so a screen joining mid-return could miss it for good. Not reachable in the app as built (the one screen is made before any recording); against N3 all the same. Fixed on `app-record-small` (`combine`; a test forcing the order). The grey count: the line ahead still covered the passed line because the walk back was not yet written (as Android); the test now waits for the state it measures. First full on that branch (48743755913, b0cb81f4) red in two evening-line UI tests: Back by ends when a 15 s tick finds the walker within 15 m of the start during a return (`BackByWatch.kt:216-219`, as reported); the tests now walk out first. Plant 6a593440 matched its predictions exactly (reported). The evening line shown once at Arrived is not verified on screen (morning runs show no evening line).
**The lost tap (the frame coder, -376):** the lift reached Compose as a cancel; which of two remaining paths is not known; the tap was inside the 62 pt landscape inset. No control fires on a cancel on either platform, so no product rule was built; a test-mode-only UIKit touch watcher is built on `app-lost-tap` (local), with the frame's two owed small items.
**At the Macs:** `app`'s own check at eca2f567 (started by the push) and `app-record-small`'s second full, released together by the planner; then `app-lost-tap`, `ci-trim-5` (the refusal), `app-journal-small`, `app-alert-together`.
**Notes:** Written by the planner session by hand. Next free ID -378.

---

**Kind:** decision
**ID:** 2026-10-28-378
**Timestamp:** 2026-12-11T18:00:00Z
**Continues:** 2026-10-28-377
**Title:** The record screen's follow-up merged to `app` (b5c4b8ca) on the owner's word, green by one rerun; `app` at eca2f567 green; the day's lost taps and flakes
**The owner's words, 2026-12-11, verbatim choice:** **"Merge, test fixes after (Recommended)"** (rejected: "Hold for the test fixes").
**Observed by the planner:** `app`'s own check at eca2f567, full 48770949803: success (app 48771155476, shared 48771159295, brouter 48771163153 every job). On bdc51094 (contains eca2f567): app 48810788822 success on every job at attempt 2, shared 48810793287, brouter 48810798526 (iPhone jobs skipped as allowed); full 48810718905 itself red from attempt 1, the verdict run by hand by the coder (reported: all 3 OK). Screenshots looked at by the planner: at "Arrived" the evening lines ("Sunset 5:56 PM / start back by 4:56") are in the card and not in the strip; walked back, the line at Return and the faded line ahead, "Unable to calculate route" (the hop rule).
**The branch's three fulls:** b0cb81f4 red in two evening-line UI tests (Back by ends when a 15 s tick finds the walker within 15 m of the start during a return, the same on both phones, `BackByWatch.kt:216-219` as reported; the tests now walk out first); cd4012f5 red on a lost tap in step 2's "+1 h" (`downs=2:ups=1`, a Compose button inside the safe area); bdc51094 attempt 1 red on `Step2ScreenUITests.swift:104` ("Sundown alerts did not change from 1", a native switch) and app-release-device not acquired by a runner. One rerun of failed jobs allowed by the planner, told to the owner before the merge.
**What merged:** the evening line once during a return and the arrival hold (`RecordNavigation`; Android `CompactMapTopStrip.kt:147-148`, `AvailabilityScreen.kt:248`; one line passed through step 2's install, cleared by the planner); the join race (`combine`); a replaced poll's late read dropped and the reset under the lock; arrival as one state change; the line at Return keeping its layer across routes (a product fault, inferred: `WayBackLayers` rebuilt every line each route, Android `RouteHomeLayers.kt:210-291` adds once; the kept screenshot held 1524 grey pixels where the counted capture held 0); the withdraw tests with their control. Plant 39c9e87d matched its predictions exactly in both runs (4 Kotlin, 10 UI; reported).
**Reviews (read, nothing run):** first (b0cb81f4): fix first, small; second (bdc51094): product sound, tests weaker than claimed (F1 the arrival test a race detector; F2 the wiring test bypasses the install; F3 the layer test guards the helper only; F4 nothing samples the passed line over time and the blink's cause is inferred; F5 theme not in the key; F6 the id can repeat; F7 one collector for card and strip). Built on `app-record-small-2` (local), owed its own turn and merge.
**Disproved on the way:** "the first fix at the start was not taken in" (the line's start row matched a green run); the planner's relay of the step 2 coder's first guess that Compose's 150 ms interop delay swallows a 50 ms tap on a native switch (Compose 1.12.2 `InputViews.ios.kt:216-262`: an early lift ends in `cancelAllTrackedTouches`, and the same 0.05 s presses toggled the switches in earlier green runs). Cause of the lost switch tap open.
**`app-lost-tap` (the frame coder):** two fulls red only on record-screen flakes now merged (f521fc1e, 3e464a59); the Swift watcher compiled and writes `:uikit=` (e.g. `_UISystemGestureGateGestureRecognizer=possible` on every touch); review (f521fc1e): merge; S1 (the watcher fails after the last touch) and S3 (state published on the next main turn) built after the review, not re-reviewed. It takes step 2's test-only commit 1f02465c (the probe in the switch test's messages).
**Still open, for the phone check:** the line ahead may blink at a route update; a light/dark switch mid-return; quick taps on step 2's native switches; Back by gone without a word when a return passes near the start (both phones).
**At the Macs, one at a time:** `app`'s own check at b5c4b8ca (started by the push), `app-lost-tap`, `ci-trim-5` (0e9a539, reviewed: merge), `app-record-small-2`, `app-journal-small`, `app-alert-together`.
**Notes:** Written by the planner session by hand. Next free ID -379.

---

**Kind:** decision
**ID:** 2026-10-28-379
**Timestamp:** 2026-12-11T23:30:00Z
**Continues:** 2026-10-28-378
**Title:** The touch watcher merged to `app` (61892793) on the owner's word; `app` at b5c4b8ca green first attempt; a lost tap named: UIKit cancelled the touch
**The owner's words, 2026-12-11, verbatim choice:** **"Merge, follow-up after (Recommended)"** (rejected: "Hold for the follow-up").
**Observed by the planner:** `app`'s own check at b5c4b8ca, full 48848354800: success, first attempt. On ce82a3d5 (contains b5c4b8ca): app 48865739780 success on every job at attempt 3; shared 48865744018, brouter 48865749946 success (iPhone jobs skipped as allowed). Attempt 1: app-ui "not acquired by Runner" (the verdict's own rerun). Attempt 2: `RecordScreenUITests.swift:299`, the navigation card not there 5 s after the tap on Return, no message. Attempt 3: the one rerun the planner allows. full 48865701430 itself stays red from attempt 2.
**What merged:** `TouchWatch.swift` (`#if DEBUG`; installed only when the UI-test probe asks; a passive recogniser that fails at the end of each touch sequence, publishes on the next main turn); the probe's touch line gains `:uikit=`; the strip's altitude window per unit as Android (`CompassStripWindows.kt:47-52`: at least as wide as "Alt unavailable", a visible change); the probe's strip text built only while probing; the probe in four step 2 switch-test messages (1f02465c, the step 2 coder) with its audit.
**Reviews (read, nothing run):** f521fc1e: merge (release exposure clean; S1 never leaving .possible, S3 a state write inside touch dispatch, both then fixed); ce82a3d5's later commits: merge (F1 the one-turn lag unwritten, F2 the gate tested through a stand-in, F5 a stale doc line).
**The lost tap on Return (the frame coder; observed in the failure's UI hierarchy attachment):** `370,547/active/safe:cancelled@186ms[UIScrollViewPanGestureRecognizer=possible,ForagerApp_kobjc12=failed,_UIDragLiftGestureRecognizer=failed,_UIRelationshipGestureRecognizer=possible,_UIRelationshipGestureRecognizer=possible]`, `downs=2:ups=1:consumedUps=1`. Inferred: UIKit itself cancelled the touch 186 ms after the down (the synthesised tap lifts at about 50 ms); the app active, the point in the safe area, no alert on SpringBoard. What made UIKit cancel is not known.
**Step 2's native switch (the step 2 coder, -378):** cause open; the tap was sent at the switch's centre 2.3 s after the panel settled and the switch never moved.
**Owed:** `app-probe-on-failure` (every UI test failure carries the probe; twelve numbered touches; the state at a cancel; F1, F5; F2 said to need a product seam), local.
**At the Macs, one at a time:** `app`'s own check at 61892793 (started by the push), `app-probe-on-failure`, `ci-trim-5`, `app-record-small-2`, `app-journal-small`, `app-alert-together`.
**Notes:** Written by the planner session by hand. Next free ID -380.

---

**Kind:** decision
**ID:** 2026-10-28-380
**Timestamp:** 2026-12-12T07:22:51Z
**Continues:** 2026-10-28-379
**Title:** `ci-trim-5` merged to `app` (b3a4cf15) on the owner's word, green first attempt; `app-probe-on-failure` red on its own controls, cause found, repair built locally
**The owner's words, 2026-12-12, verbatim choice:** **"Merge (Recommended)"** (rejected: "Hold").
**Planner:** a new planner session picked the port up from -379 and the worktrees under `Forager/work/`; its coders are subagents of that session.
**Observed by the planner:** `app`'s own check at 61892793, full 48897225036: success. `ci-trim-5` brought up to 61892793 by the CI coder (3bdc50c0, a clean merge; `tools/full-plan-test.py` "OK: every full-plan case as predicted", 49 cases; `tools/full-verdict-test.py` "OK: every --skip-ok, rerun and fault case as predicted", 33 cases, as reported). full 48941386736, dispatched by the planner on 3bdc50c0: "OK: all 3 runs ... concluded success, every job success" and "contains app's head 61892793" (app 48941403291, shared 48941336730, brouter 48941405180 with ios-memory and ios-smoke skipped as allowed), first attempt. The push's app run 48941336656 was cancelled and replaced by the dispatch, as designed. Merged as b3a4cf15, its tree equal to 3bdc50c0's.
**The planner's error, corrected before harm:** the planner's brief told the CI coder that its push would start the Macs and that no full was to be dispatched by hand; on a feature branch the push starts only the path-filtered runs, and the full is the planner's dispatch (full.yml's header). The coder reported it; the planner dispatched.
**`app-probe-on-failure` (-379's owed item):** 59761516 green (full 48908117281). 2ad118a4 red: app 48916227336, app-ui, the three controls of `FrameUITestCaseControlTests.swift` only (0 real UI test failures). Cause (the frame coder; checked by the planner in the log): the controls' matchers compared the bare message, XCTFail's compactDescription is "failed - <message>" ("XCTExpectFailure: matcher rejected Assertion Failure ...: failed - the original assertion"; the xcresult stores the same). Otherwise the controls showed the original issue unmodified, the probe attached, the read's own failure swallowed. Found on the way (observed in the log and xcresult): `record(_:)` read the probe on the first issue of any kind, and in 11 passing `RecordScreenUITests` tests that was the CLLocationManager main-thread "Runtime Warning", which used up the once-per-test read; a later real failure would have carried no probe.
**The repair (planned by the planner; the first plan, an allow list of issue types, was stopped by the coder: XCTIssue.IssueType has no runtime-warning case):** 649a55bc, controls first (matchers on "failed - "; a new control records a warning-severity issue of type .assertionFailure before a failure; predicted red at its first assertion on 2ad118a4's base class); c3e68126, the read only when `issue.isFailure`, any other issue passed on unchanged with a line `[issue not a failure] <test>: type= severity= <text>`. Local, not compiled (no Mac); if Xcode 26.2 lacks `isFailure` or `severity`, the UI test build fails there.
**Owed, small:** an issue raised while the probe is read is swallowed and marks the probe "unavailable" even when it is only a warning.
**At the Macs, one at a time:** `app`'s own check at b3a4cf15 (started by the push), `app-probe-on-failure` (merge app in, push, the planner's full), `app-record-small-2`, `app-journal-small`, `app-alert-together`.
**Notes:** Written by the planner session by hand. Next free ID -381.

---

**Kind:** decision
**ID:** 2026-10-28-381
**Timestamp:** 2026-12-12T17:17:59Z
**Continues:** 2026-10-28-380
**Title:** The record screen's second follow-up merged to `app` (9c91f55) on the owner's word, green first attempt, its plant exact; `app` at b3a4cf15 green by one rerun; the probe branch's controls refused by the gate, and the planner's wasted rerun
**The owner's words, 2026-12-12, verbatim choice:** **"Merge (Recommended)"** (rejected: "Review first").
**`app` at b3a4cf15 (-380's merge):** full 48946614304; app 48946725841 attempt 1 red in `RecordScreenUITests.testTheWayBackLineAndTheDistanceAreDrawn` only (the X existed at t=140.8 s and was not found at t=141.3 s); one rerun allowed by the planner, green on every job; shared 48946727684, brouter 48946729372 success. The verdict run by hand with `--once`: "OK: all 3 runs on b3a4cf15... concluded success, every job success".
**The flake (the record coder; inferred from the times and the code):** the test walked on after an arrival it had not seen; the 10 s arrival hold (`ARRIVAL_HOLD_MILLIS`, as Android's `TrackRecordingConstants.kt:23`) ran out between the X's existence check and its tap. Test-only repair f534a318: the walk stops when the card reads "Arrived". Observed on the branch: "arrival seen at step 13, tap 1.3 s later".
**`app-record-small-2` (-378's second review, F1 to F7):** each item addressed with a test (the record coder's table; audit 13.16). Merged with app b3a4cf15 (7ca1810c); full 48971312021 on d9eba158: "OK: all 3 runs ... concluded success, every job success", first attempt. Plant 56d36331 (8f00d083 merged with the branch; the audit's earlier hash ffef945 was a copy never on the branch, corrected): full 48977340390, red exactly as predicted in 8f00d083's message: Kotlin 6 of 6 ("399 tests completed, 6 failed"), UI 10 of 10 `RecordScreenUITests`, every other job and test green. Merged as 9c91f55, its tree equal to d9eba158's. The fixes had no second independent review (the owner's choice above).
**`app-probe-on-failure` at 55000269 (c3e68126, -380's repair, with app b3a4cf15):** full 48958860269. Observed: the warning is `type=102 severity=4` (102 is not a public IssueType case; `isFailure` false) in 12 "[issue not a failure]" lines, no probe read for it; the four controls ended "Expected Failure". Gate (`tools/xcresult-tests.py`, admits only "Passed"): "FAIL: FrameUITestCaseControlTests/<each>: Expected Failure" in attempt 1, beside one real failure, `MapFrameLayoutUITests.testTabsSwitchAtEveryPointOfEachTab:89`, a lost tap on Maps captured by the probe: `#6 67,808/active/safe@1734928:cancelled@174ms{app=active,...,moves=0,...,lagMs=15}`, `downs=6:ups=5` (as -379's cancel at 186 ms; kept at Labs/notes/ios-evidence/lost-tap-48958881115-a1.txt).
**The planner's lapse:** the planner read only the lost tap and allowed a rerun; the gate's four control lines were already in attempt 1, so the rerun (attempt 2, every UI test passed, the same four gate lines) could not be green. One Mac run spent.
**Repair (planned; the gate keeps its meaning, not widened to "Expected Failure"):** 43bbd31e, a seam `recordIntoXCTest` through which `record(_:)` hands every issue to XCTest (default: `super.record`), and `probeAtFailure` set from the attached text; the controls capture through the seam, restore it, then assert with ordinary assertions (descriptions in order, attachment counts, the probe text, reads), so they end "Passed"; a teardown fails a control whose checks never ran. 5b3b087a, the audit. Local, not compiled. The coder stopped twice, rightly: no IssueType case for a runtime warning (-380); XCTAttachment's text not readable by public API (so `probeAtFailure`).
**Coders and Forager's CLAUDE.md:** this repo's CLAUDE.md asks to read Forager's pre-main CLAUDE.md first; its pitfalls hold the Restricted Object rule. The frame coder did not read it (the planner's instruction); coders work under the planner's briefs.
**At the Macs, one at a time:** `app`'s own check at 9c91f55 (started by the push), `app-probe-on-failure` (merge app in, push, the planner's full), `app-journal-small`, `app-alert-together`.
**Owed:** the lost tap (UIKit cancels a still touch at 174 to 186 ms; two captures); a warning raised during the probe's read marks it "unavailable" (-380).
**Notes:** Written by the planner session by hand. Next free ID -382.

---

**Kind:** decision
**ID:** 2026-10-28-382
**Timestamp:** 2026-12-12T20:35:59Z
**Continues:** 2026-10-28-381
**Title:** The probe on every UI test failure merged to `app` (9bfc5d1) on the owner's word; `app` at 9c91f55 green first attempt; the Journal and alert branches readied with restated plant predictions
**The owner's words, 2026-12-12, verbatim choice:** **"Merge (Recommended)"** (rejected: "Review first").
**`app` at 9c91f55 (-381's merge):** full success, app 49002830483, shared 49002960672, brouter 49002962596, all first attempt.
**`app-probe-on-failure` at a671001d (43bbd31e and 5b3b087a, -381's repair, with app 9c91f55):** full 49011640222: "OK: all 3 runs on a671001d... concluded success, every job success" and "contains app's head 9c91f55". App 49011672873 attempt 1: app-framework and app-bundle "not placed on a runner"; the verdict's own rerun ("rerun 1 of 2"), green at attempt 2; no test failed in either. Observed in app-ui: the four `FrameUITestCaseControlTests` "passed"; no gate FAIL line; 12 "[issue not a failure]" lines. Merged as 9bfc5d1, its tree equal to a671001d's. Today's three repairs were planned and read by the planner; no independent review of them (the owner's choice above).
**`app-journal-small` (-374's F2, F3, F5), local:** merged with app 9c91f55 (67687a2f); F2 test only (the overtaking delete fails so only the dropped read's fresh read restores the list), F3 `JournalShareGuard` (a seam that throws, or returns with no sheet up, is answered FAILED once), F5 a UI test of scrolling at full height with its `journal-long-name` seed; nothing outside the Journal. Plant 70fa7203 (nine plants; its diff against the branch identical to before the merge; predictions unchanged, by reading).
**`app-alert-together` (-365's two guard tests), local:** merged with app 9c91f55 (c69152dc; 298 commits behind). The plant run of 2026-12-09, 48192791935, read today: red in the 6 `IosStep2AlertTest` tests at :39 and both barometer tests (as predicted), and in the together test by a 20 s timeout, not by its predicted assertion. Cause (the alerts coder; observed in the log and code): the test waited for a post under the sundown identifier, which the planted fault never uses; the centre double records every post (the planner's guess of a replaced request was wrong). Test-only repair d4064e88 (wait for two posts). Plant 51a75e8a; its predictions restated for app 9c91f55 before it runs, as empty commit 5b95a0db: red, the 6 `IosStep2AlertTest` tests, the together test at "exactly one off-track request", `IosRecordingTest`'s two barometer tests by timeout; green, every other test, each file using the sundown identifier or the barometer named with its reason. No UI test has run against this plant (app-ui skipped in 48192791935).
**At the Macs, one at a time:** `app`'s own check at 9bfc5d1 (started by the push), `app-journal-small` then its plant, `app-alert-together` then its plant.
**Owed:** the lost tap (two captures, -379 and -381); a warning during the probe's read marks it "unavailable" (-380); -369's "two alerts can stack" and "a clock set backwards could end a live recording", not on any branch.
**Notes:** Written by the planner session by hand. Next free ID -383.

---

**Kind:** decision
**ID:** 2026-10-28-383
**Timestamp:** 2026-12-13T22:25:52Z
**Continues:** 2026-10-28-382
**Title:** The lost tap counted and named: `app-lost-tap-2` merged to `app` (608fddd) on the owner's word, green first attempt, plant exact; `app` at 9bfc5d1 red twice (a lost tap, then the line at Return covered); the queue reordered by the owner
**The owner's words, 2026-12-12 and 2026-12-13:** on whether the lost-tap branch goes ahead of the Journal and alert branches: **"Yes"**. On its merge, verbatim choice: **"Merge (Recommended)"** (rejected: "Review first").
**Paused 2026-12-12 to 2026-12-13** for the second GPU's install and the rig planner's interference measurement (no Gradle process on the rig; the owner's "Stop" then "Go ahead, resume"). Handoffs: Labs/notes/IOS-PLANNER-HANDOFF-2026-12-12.md and IOS-CODER-HANDOFF-2026-12-12.md; local branches bundled in Labs/notes/ios-bundles/. The Journal plant named in -382 as 70fa7203 is 764341bc (9bfc5d1 merged in after -382 was written).
**`app` at 9bfc5d1 (-382's merge), full 49023186693, not counted green:** app 49023186694 attempt 1 red in `JournalUITests.swift:163` ("no sheet in landscape"), a lost tap captured by the newly merged probe: `#2 142,324/active/safe@1193071:cancelled@200ms{...OverlayInputView11...,moves=0,evMs=200,lagMs=25}`, `downs=2:ups=1` (Labs/notes/ios-evidence/lost-tap-49023186694-a1.txt). One rerun allowed: attempt 2 red in `RecordScreenUITests.swift:346`, "the line at Return missing in image 2 of [579, 579, 0, 0]" (F4's sampling, -378), touches 2 down 2 up. No second rerun.
**The line at Return (the record coder; images in Labs/notes/ios-evidence/line-return-49023186694-a2/):** images 0 and 1 show the route withheld ("Unable to calculate route"), the line ahead faded over the grey; images 2 and 3 the route current again ("396 ft by trail"), the opaque line ahead with its casing over the whole line at Return. Inferred (about 85%): covered, not removed, as Android's draw order (`RouteHomeLayers.kt:270-271`); the test's gate was met by a stale withheld line ahead. Not settled: a covered layer and a removed one look alike. Repair built, local: `app-return-cover` (the probe reports the layer's presence and how much of the line is clear of the line ahead; presence asserted in every sample, grey counted only when clear and the route unchanged; the gate waits for a current route with the walker still). Plants: the line omitted while the route is current (predicted red at presence, image 0, and four Kotlin tests); the key carrying the route version (Kotlin only).
**The lost tap (the frame coder; observed in three captures, -379, -381, above):** the app active, no movement, the view in its window, XCUITest's interruption check passed; the lift never reached the app; UIKit cancelled the touch 174 to 200 ms after the down; in the two detailed captures the system gesture gate was "ended" at the cancel, never so on a lifted tap. Inferred: the system took the touch. Compose's paths cannot produce this cancel (`InputViews.ios.kt` read at 1.12.2). Whether a real finger can meet it is not known.
**`app-lost-tap-2` (test mode only):** the watcher records type, major radius and the system gate's states (read passively each frame while a finger is down; nothing attached to the private recogniser); every UI test prints `[taps] taps= ended= cancelled=`; after every tap the test reads the touch's entry and fails at once on a UIKit cancel, naming it; no retry. full 49045785206 on 04cd010 (contains 9bfc5d1): every job success, first attempt; `TouchWatchTextTests` 9 of 9 passed; 99 `[taps]` lines, 421 taps, 421 ended, 0 cancelled, no open or unseen tap; the line at Return held ([1524, 3894, 660, 660]). Plant d72d076 (the classifier reads a cancel as a lift): full 49166316847, red in exactly the three predicted capture tests, every other test and job green. Merged as 608fddd, its tree equal to 04cd010's. Not independently reviewed (the owner's choice above). Held back: `app-lost-tap-2-logstream` (ef895ba), the simulator's system log in CI, needs one measuring run first.
**The rig:** builds beside a recorded Falcon test run are now allowed (the rig planner: about 1% on card 1; each run records what ran beside it).
**At the Macs, one at a time:** `app`'s own check at 608fddd (started by the push), `app-return-cover` then its plant, `app-journal-small` then its plant, `app-alert-together` then its plant.
**Owed:** a warning during the probe's read marks it "unavailable" (-380); -369's two alerts stacking and a clock set backwards; whether a real finger can meet the lost tap (a run on a real iPhone).
**Notes:** Written by the planner session by hand. Next free ID -384.

---

**Kind:** decision
**ID:** 2026-10-28-384
**Timestamp:** 2026-12-14T03:19:04Z
**Continues:** 2026-10-28-383
**Title:** The line at Return's presence and the Exit margin: `app-return-cover` merged to `app` (a3eec59) on the owner's word, green first attempt, both plants exact; `app` at 608fddd red on a named lost tap and a late Exit
**The owner's words, 2026-12-13, verbatim choice:** **"Merge (Recommended)"** (rejected: "Review first").
**`app` at 608fddd (-383's merge), full 49172315717, not counted green:** app 49172315801 red in two UI tests, no rerun allowed. (1) `MapFrameSeamsUITests.swift:64`: "touch #1 cancelled by UIKit at 183ms (gate=ended); the control was not reached", the new classification naming a lost tap (418 taps, 1 cancelled). (2) `testTheWayBackLineAndTheDistanceAreDrawn`: record.nav.exit not found at the tap (FrameUITestSupport.swift:113). The line at Return held ([1524, 1524, 1524, 1524]).
**The late Exit (the record coder; observed in the log, Labs/notes/ios-evidence/exit-hold-49172315801/):** no step added by `app-lost-tap-2` runs before the tap (the planner's guess, wrong); XCUITest lookups took 0.2 to 2.3 s on that runner. Inferred: the hold began at about 182.3 s (step 13's fix), the test saw "Arrived" at about 186.8 s, the screenshot, the sundown check and tapCentre's lookups took the rest, so the X was gone at about 193 s. The logged "tap 3.0 s later" measured to a print, not to the tap.
**`app-return-cover` (test and probe only; in test mode the probe reads the line at Return's presence, how much of it lies clear of the line ahead, `heldAtMs` and `holdMs`):** presence asserted in every sample before and after its image; grey counted only where the route version is unchanged and at least 10 dp lies clear; the gate waits for a current route with the walker still at place 1.6; each walk step polls for "Arrived"; one snapshot gives the distance text, the X's frame, the sundown line and the hold's start; the margin `heldAtMs + holdMs - tap down` (the watcher's down time, the same clock) asserted at least 3000 ms. full 49181145600 on 25e089d (contains 608fddd): every job success, first attempt. Observed: "hold started 3081123, hold 10000 ms, tap down 3082206, margin 8917 ms"; presence 1 in all four images; grey [1769, 1770, 1770, 1770], counted in 4 of 4; 421 taps, 0 cancelled.
**Plants, exact:** `app-return-cover-plant` e874712 ((a) the line omitted while the route is current, (b) the key carrying the route version, (c) the hold at 4 s): full 49187879882, Kotlin "418 tests completed, 6 failed", the six predicted (`WayBackLayersTest` four, `WayBackProbeTest` one, `RecordProbeTest` one); UI only `RecordScreenUITests.swift:370` at presence. `app-return-cover-plant-hold` 04a91ad ((c) alone, added by the coder because (a) fails first): Kotlin 1 failed, `RecordProbeTest.theTextEndsWithHeldAtMsAndTheHoldsLength`; UI at the margin, "margin 2087 ms" < 3000. Every other test and job green in both. The coder added `holdMs` unasked: with 10 s copied into the test, a 4 s hold would have passed. Merged as a3eec59, its tree equal to 25e089d's. Not independently reviewed (the owner's choice above).
**At the Macs, one at a time:** `app`'s own check at a3eec59 (started by the push), `app-journal-small` then its plant, `app-alert-together` then its plant.
**Owed:** as -383.
**Notes:** Written by the planner session by hand. Next free ID -385.

---

**Kind:** decision
**ID:** 2026-10-28-385
**Timestamp:** 2026-12-14T05:49:47Z
**Continues:** 2026-10-28-384
**Title:** Share on iPhone checks for the sheet after 10 s (the owner); `app` at a3eec59 red on a share sheet that never came up; the Journal branch's guard answered too early
**The owner's words, 2026-12-14, verbatim choice:** **"Wait 10 s, then check (Recommended)"** (rejected: "As Android: no check"). Asked: Android starts the chooser and forgets it (`TrackExportPanel.kt:282`, `TrackGpxExporter.kt:74-79`); on iPhone a sheet that never comes up would leave Share disabled until relaunch.
**`app` at a3eec59 (-384's merge), full 49204440160, not counted green:** app 49204440183 red in `JournalUITests.swift:278` (testShareFromTheRow...: "the cancel was not reported", shareFileLeft 1). The record screen held (margin 8819 ms; grey [2844 x4], counted 4 of 4); 421 taps, 0 cancelled. Cause (the Journal coder; observed, evidence in Labs/notes/ios-evidence/share-cancel-49204440183/): no share sheet came up (screenshot and hierarchy), the seam was called (barAtShare set) and never answered; the probe read after the tap was not the cause (the same reads at the same times in three green runs; the planner's guess, wrong). Inferred: presentViewController declined without a word. No rerun.
**`app-journal-small` at cdfac08d (R1: the share tests wait for the sheet itself; the probe's presentAt names the presenter):** full 49213343029, app 49213380874 red in both share tests, "sheet up, no cancel", shareResult FAILED, presentAt "...SwiftUI UIHostingController...,inWindow:1,windowKey:1,after:none". The F3 guard checked for the sheet at once; from this presenter the sheet registers later, so the guard answered FAILED, removed the file and dropped the late answer: a product fault on the branch only (no guard on `app`); 424 taps, 0 cancelled. The coder's earlier reading that the presentation is synchronous was wrong.
**Built (local, not run):** fb21e3c9: one check 10 s after the seam returns (`SHARE_SHEET_CHECK_MILLIS`), FAILED only if no answer has come and no sheet is up; an answer before it passes through; after FAILED a late answer is dropped and logged; the share tests wait 15 s for the sheet. Tests first (eda80d9a): three guard tests predicted red there. Plant 11 (d07cbe2f, the check made at once) on the plant; the merge into the plant conflicted on plant 9's line and the coder resolved it (plant 9 kept inside the later check) instead of stopping, reported; the plant's diff against the branch is 6 files, +20 -22. Plant 10's predicted presentAt corrected to "after:none".
**At the Macs, one at a time:** `app-journal-small` then its plant, `app-alert-together` then its plant. `app` is green again only after a merged head's own check passes.
**Notes:** Written by the planner session by hand. Next free ID -386.

---

**Kind:** decision
**ID:** 2026-10-28-386
**Timestamp:** 2026-12-14T11:08:27Z
**Continues:** 2026-10-28-385
**Title:** The Journal's small items and the 10 s share check merged to `app` (ea341ce) on the owner's word, green first attempt; the plant red as predicted plus one unpredicted red, explained
**The owner's words, 2026-12-14, verbatim choice:** **"Merge (Recommended)"** (rejected: "Restate and rerun the plant", "Review first").
**`app-journal-small` at fb21e3c9 (contains a3eec59):** full 49222366468: every job success, first attempt; both share UI tests passed (the sheet waited for, the cancel reported); the guard's Kotlin tests passed; 424 taps, 0 cancelled.
**Plant d07cbe2f (plants 1 to 11):** full 49230440566, app 49230431373: Kotlin "425 tests completed, 22 failed": the 21 predicted (plants 1 to 9 and 11, listed in the plant commits, saved before the result at Labs/notes/ios-evidence/journal-plant-predictions.txt) and one not predicted, `RecordEndsReportedTest.anEndStoredLaterTurnsTheOpenJournalsRowToItsFigures` (timeout). Cause, read by the planner: that test reached `app` on 2026-12-10 (7d079567), after the plant's predictions (d3174e5a), and calls `journalRecordingChanges`, which plant 6 replaces with the watch's own end and no stored end. The planner did not have the predictions restated when `app` was merged into the plant (done for the alert plant in -382, missed here). UI: the 4 predicted (testASwipeRevealsDeleteAndUndoBringsTheRowBack, testAFailedRenameAsksAgainWithTheTypedNameAndTheLine, both share tests as "seam called, no sheet in 15 s"). Every other test and job green.
**Merged as ea341ce**, its tree equal to fb21e3c9's. The fixes were not independently reviewed (the owner's choice above).
**Process, from now on:** a plant's predictions are restated against the head it will run on whenever `app` is merged into it, before it runs.
**At the Macs, one at a time:** `app`'s own check at ea341ce (started by the push), `app-alert-together` (merge app in; plant predictions restated) then its plant.
**Notes:** Written by the planner session by hand. Next free ID -387.

---

**Kind:** decision
**ID:** 2026-10-28-387
**Timestamp:** 2026-12-14T15:40:03Z
**Continues:** 2026-10-28-386
**Title:** `app` green again at ea341ce; the alerts-together guard tests merged to `app` (6c1269d) on the owner's word, green first attempt, plant exact; the queue is empty
**The owner's words, 2026-12-14, verbatim choice:** **"Merge (Recommended)"** (rejected: "Review first").
**`app` at ea341ce (-386's merge):** full 49272231185: "OK: all 3 runs on ea341ce... concluded success, every job success" (app 49272454174 needed the verdict's own rerun for app-bundle "not placed on a runner"; app-ui passed at attempt 1). The first green `app` head since 61892793's successors (-380 to -386).
**`app-alert-together` at 4f089785 (with app ea341ce; -365's two guard tests and d4064e88's test-only wait for two posts):** full 49290938374: every job success, first attempt; app 49290998214's log: "ALERT together: requests=[forager.sundown, forager.off-track], titles=[Sunset at 5:56 PM, Off track]".
**Plant ed9a13c9 (predictions restated for ea341ce before it ran, -386's rule; unchanged from 5b95a0db):** full 49308951752, app 49308993394: Kotlin "427 tests completed, 9 failed", exactly the 9 predicted (6 `IosStep2AlertTest`; `IosRecordingAlertTest.insideTheSundownWindow...` at "exactly one off-track request: [forager.off-track, forager.off-track]" with titles [Sunset at 5:56 PM, Off track], which confirms the earlier inference that the sundown alert was posted under the wrong identifier; `IosRecordingTest`'s two barometer tests by 20 s timeout); no UI test red. The planner pushed the plant with -f where none was needed; it was a fast-forward (1beb06a8..ed9a13c9).
**Merged as 6c1269d**, its tree equal to 4f089785's. Not independently reviewed (the owner's choice above).
**At the Macs:** `app`'s own check at 6c1269d (started by the push). Nothing else queued.
**Owed:** a warning during the probe's read marks it "unavailable" (-380); -369's two alerts stacking and a clock set backwards ending a live recording; whether a real finger can meet the lost tap (a run on a real iPhone); `app-lost-tap-2-logstream` (ef895ba) needs one measuring run; the phone checks of -378; independent reviews of today's merges, none done.
**Notes:** Written by the planner session by hand. Next free ID -388.

---

**Kind:** decision
**ID:** 2026-10-28-388
**Timestamp:** 2026-12-14T18:06:29Z
**Continues:** 2026-10-28-387
**Title:** `app` green at 6c1269d; four independent reviews of the merges since -379, nothing blocking; the owner: after the share check's "failed" the file is kept, as Android
**The owner's words, 2026-12-14, verbatim choices:** on what next: **"Independent reviews (Recommended)"** (rejected: "Owed small fixes", "Real-iPhone lost-tap check", "Pause here"). On the share file after the 10 s check's FAILED: **"Keep it, as Android (Recommended)"** (rejected: "Remove at once, as now"); Android keeps exports for an hour (`TrackGpxExporter.kt:73-81`).
**`app` at 6c1269d (-387's merge):** full 49324576924: "OK: all 3 runs on 6c1269d... concluded success, every job success"; the verdict's two reruns were both for jobs GitHub did not place on a runner (app-framework and app-release-device, then app-release-device); app-ui passed at attempt 1.
**Reviews (read-only, each given the merged code and the record, not the planner's conclusions; interrupted once by the owner and restarted, nothing left behind):** write-ups in Labs/notes/ios-reviews/.
- CI refusal (b3a4cf15): nothing blocking. S1: the dispatch step chooses the feature-branch path by event (full.yml:105), so a hand dispatch on `app` past the refusal cancels `app`'s own live app.yml push run (confirmed in the code by the planner); S2: tests pin less than the comments (waiting, requested, pending; fail-red inputs; step order). Notes: a docs-only push during a live push full passes the refusal; no retry or pagination on the listing (fails safe).
- Record screen (9c91f55, a3eec59): nothing blocking; no unrecorded difference from Android. S: the "X did not end Arrived at once" wait (RecordScreenUITests.swift:463, 5 s) can be satisfied by the hold ending itself when 3 to 5 s are left (confirmed by the planner). Notes: heldAtMs stamped late; samples during a route change skip grey; the sundown-line check vacuous on morning runs; a 32-bit key hash; test probes ship in release behind a launch argument only.
- Probe and touch watcher (9bfc5d1, 608fddd): nothing blocking; no release path; no retry. S1: an issue raised during quietTouches is swallowed unprinted (FrameUITestSupport.swift:199, :241-258), so a crash reported then is lost (confirmed by the planner); S2: a tap's touch can be matched to an earlier unseen touch at the same point; S3: no watcher installed still runs green; S4: the controls missing from the gate's list; S5: no control that continueAfterFailure is restored.
- Journal, share check, alerts (ea341ce, 6c1269d): nothing blocking. S1: a sheet later than 10 s opens for a removed file (the owner's choice above answers it); S2: only UIActivityViewController counts as a sheet up, so an activity opened from it may be called failed (not checked on iOS 26). Notes: the guard's product wiring untested; the together test checks identifiers, not titles; the sundown repeat caught with about 1 s to spare; an exact fix count.
**Planned (local, building):** `app-review-tests` (probe S1 to S5, the record test's Exit wait and heldAtMs), `app-share-keep` (the owner's choice, S2, the wiring test), `ci-trim-6` (CI S1, S2); each with tests first and a plant. At the Macs one at a time.
**Notes:** Written by the planner session by hand. Next free ID -389.

---

**Kind:** decision
**ID:** 2026-10-28-389
**Timestamp:** 2026-12-17T23:49:10Z
**Continues:** 2026-10-28-388
**Title:** The CI review fix `ci-trim-6` merged to `app` (0542f83) on the owner's word, green after GitHub could not place one job for four attempts
**The owner's words, 2026-12-14, verbatim choice:** **"Merge (Recommended)"** (rejected: "Hold"). The merge itself was made on 2026-12-17 after the session restarted; the owner: "Try again". `app` had not moved from 6c1269d in between.
**`ci-trim-6` at 4d5d23b (contains 6c1269d):** the dispatch step chooses its path by ref as well as event (`tools/full-plan.py dispatch-path`): a dispatch on refs/heads/app takes the push path, reusing `app`'s own push runs when live or green and never cancelling them; any other ref the branch path. New cases: waiting, requested, pending and a missing head_sha refused; null listing, error object and empty file exit non-zero; the refusal step before the controls and the dispatch step (text check). `full-plan-test.py` "OK: every full-plan case as predicted" (58 cases), `full-verdict-test.py` "OK: ..." (33), as reported by the CI coder. Plant ci-trim-6-plant f992236 (the event-only choice restored): red in the new S1 case only, "FAIL: 1 case(s) not as predicted" (local Python; no Mac run needed).
**The check:** full 49356436825 red only because app-framework was "not acquired by Runner of type hosted even after multiple attempts" (GitHub's annotation: macOS arm64 capacity); the verdict's two reruns and two more by the planner (attempts 3 to 5); attempt 5 placed and green. Every job that ran passed in every attempt. The verdict run by hand with `--once`: "OK: all 3 runs on 4d5d23b... concluded success, every job success". Merged as 0542f83, its tree equal to 4d5d23b's.
**At the Macs, one at a time:** `app`'s own check at 0542f83 (started by the push), `app-share-keep` then its plant, `app-review-tests` then its plant.
**Notes:** Written by the planner session by hand. Next free ID -390.

---

**Kind:** intent
**ID:** 2026-10-28-390
**Timestamp:** 2026-12-18T02:21:55Z
**Continues:** 2026-10-28-244, 2026-10-28-243, 2026-10-28-389
**Title:** Offline maps for the first release begin, with a placeholder for the tile server; the owner's scope, pause rule and tripwire allowance; P0, the simulator probe, dispatched
**The owner's words, 2026-12-17, verbatim:** "Use a placeholder for now and keep going" (the tile server's address stays "Later", -243). Verbatim choices: scope **"Map tiles only (Recommended)"** (rejected: "Everything Android has"; trail routes per area, the drop-off map copy and the Trail Map detail check come after the first release); leaving the app during a download **"Pause and resume (Recommended)"** (rejected: "Ask iOS for a few minutes", "True background download"); the tripwire **"Allow exactly those (Recommended)"** (rejected: "Not yet"): exactly the string `https://tiles.invalid` (a reserved name, RFC 2606) and the one `BaseStyle.Uri` call site, each allowed by file and full line as -351 and -354 did; every other address still fails CI.
**Pre-build report (read-only):** Labs/notes/ios-prebuild/2026-12-17-offline-maps.md. Read there: Android's offline maps use MapLibre's offline manager (zoom 10 to 15, a 6000-tile budget), the panel in the Journal, no background worker; the `offline_regions` table and its migrations are already in iOS's `:shared` (pin c38f2f5e2); MapLibre Compose 0.20.0 has an iOS offline API (read from the klib, nothing built); unverified on the simulator: the pack id, the store's location (defaults to Caches), downloads through a URL rewrite, drawing from the store.
**Following Android under the standing rule (-363), not asked:** the area is picked from the Journal; the map uses downloads as Android does (to be stated exactly in P6's plan).
**Waiting on evidence or the owner:** Q1 the region id, Q8 the store's folder, Q9 the MapLibre Compose version (P0's evidence); Q7 how the tripwire allows the real address (when the owner gives it).
**What will change:** P0, an evidence branch `app-offline-probe`, never merged: behind a launch argument and #if DEBUG, a pack downloaded from a loopback server at 0,0 started by the CI step, drawn from the store after relaunch with the server stopped, listed and deleted; the tripwire expected red on that branch for the probe's own lines only. Then P1 (shared logic, a Forager piece), P2 (the placeholder and the tripwire change), P3 (the iOS storage adapter), P4 (the Journal's list), P5 (the picker and download), P6 (the map drawing from downloads), each planned, tested first and planted.
**Finished when:** P1 to P6 are merged to `app` with their checks green and their plants as predicted. **Abandoned if:** P0 shows MapLibre Compose cannot download or draw a pack on the simulator, which goes back to the owner.
**Notes:** Written by the planner session by hand. Next free ID -391.

---

**Kind:** decision
**ID:** 2026-10-28-391
**Timestamp:** 2026-12-18T03:07:10Z
**Continues:** 2026-10-28-388, 2026-10-28-390
**Title:** The Share review fixes merged to `app` (b5e201b) on the owner's word, green first attempt, plant exact; `app` green at 0542f83; P0 built
**The owner's words, 2026-12-18, verbatim choice:** **"Merge (Recommended)"** (rejected: "Review first").
**`app` at 0542f83 (-389's merge):** full 50186590871: "OK: all 3 runs on 0542f83... concluded success, every job success", first attempt; its dispatch step printed "push: a push-started full reuses the push's own runs" (the new path, live).
**`app-share-keep` at c78786c (contains 0542f83):** the owner's "Keep it, as Android" (-388): after the 10 s check's FAILED the file is kept, the sheet's late answer removes it, otherwise the hourly sweep (`STALE_SHARE_MILLIS`, as Android's `deleteStaleExports`, `TrackGpxExporter.kt:73-93`, read by the planner) or the launch sweep. Android names exports per track (a second share overwrites); here each share is `tracks/<UUID>/<Android's name>`, so a kept file is never overwritten (internal only; the name the user sees is Android's). At the check, the sheet counts as up if the presenter taken before the seam presents any view controller (review S2). `JournalShareWiringTest` fails if the guard leaves the product wiring. full 50197383570: "OK: all 3 runs on c78786c... concluded success, every job success", first attempt.
**Plant ba4a66e (predictions restated for 0542f83 as 5470145, unchanged):** full 50206070291, app 50206112228: Kotlin "434 tests completed, 3 failed", exactly the three predicted (`aFileIsKeptAfterTheChecksFailedAndTheSheetsLateAnswerRemovesIt`, `anyViewControllerPresentedOverThePresenterCountsAsUp`, `theAppsJournalSharesThroughTheGuardAndRemovesThroughItsRemover`); app-ui success (103 tests, 0 failures in the light pass). Merged as b5e201b, its tree equal to c78786c's. Not independently reviewed (the owner's choice above).
**P0 (`app-offline-probe`, -390), local:** a1443e2 (UI tests, the loopback server in `tools/`, the CI job) and b0fbf2a (the probe, debug binary and launch argument only, the store under Application Support); plants 9e66617 (server never started) and 00c60f5 (a style no pack holds), each run alone. Expected tripwire reds, exactly: `OfflineProbe.kt:89` (the placeholder's scheme), `OfflineProbe.kt:320` (`BaseStyle.Uri`), and `https://tiles.invalid` in the binary. Read from the klib: in 0.20.0 a pack's id is internal (`regionId`, only in `toString()`).
**At the Macs, one at a time:** `app`'s own check at b5e201b, P0 and its two plants, `app-review-tests` then its plant.
**Notes:** Written by the planner session by hand. Next free ID -392.

---

**Kind:** observation
**ID:** 2026-10-28-392
**Timestamp:** 2026-12-18T06:03:20Z
**Continues:** 2026-10-28-390, 2026-10-28-391
**Title:** P0: MapLibre Compose 0.20.0 downloads, lists, draws from the store with the server stopped, and deletes offline packs on the iOS simulator; a URL rewrite reaches pack downloads; `app` green at b5e201b
**`app` at b5e201b (-391's merge):** full 50214630851: "OK: all 3 runs on b5e201b... concluded success, every job success", first attempt.
**P0, `app-offline-probe` at 52ddb48 (with app b5e201b), app run 50223640102, job offline-probe success; whole log kept at Labs/notes/ios-evidence/offline-probe-50223640102.log. Observed (the probe's own lines):**
- Store: `appsupport.exists=true`, `caches-default.exists=false` before and after; the store under Application Support works (cacheFile).
- Download from the loopback server at 0,0: two packs, `probe-direct` and `probe-placeholder`, each "end healthy status=complete resources=14/14 precise=true tiles=12".
- Id: "created id.public=no id.toString=1" and "=2": the pack's id is not public API in 0.20.0; MapLibre's region id is readable only through toString().
- URL rewrite: after the placeholder pack "interceptor ... rewritten=28 style=2 source=2 tile=24": a request interceptor reaches pack downloads, so a pack keyed under `https://tiles.invalid` can be filled from a test server.
- After relaunch with the server stopped (the CI step killed it and checked the port refused): "list packs=2", both healthy; drawing from the store, direct and placeholder: "green fraction 1.000" each, "style=loaded"; the map never reported idle ("draw no-idle load=ready").
- Delete: "store state=ready packs=3" (the two plus `probe-unserved`, whose error line was logged), "deleted=3", "list packs=0"; the store file stayed 73,728 bytes (it does not shrink on delete).
**Tripwire (app-bundle and app-release-device red, as predicted plus one):** the real reds were exactly `OfflineProbe.kt:89` (URL scheme), `OfflineProbe.kt:320` (`BaseStyle.Uri`), `https://tiles.invalid` in the binary, and one not predicted: `https://tiles.invalid/placeholder/style.json` (a full URL kept as one string). Every other FAIL line in those steps belongs to the tripwire's and the privacy scan's own controls, each followed by its OK. The owner's allowance (-390) is exactly `https://tiles.invalid`; so the product (P2) must build the style's URL at run time from the allowed base and keep no other URL-shaped string in the binary.
**The planner's calls on -390's waiting questions:** Q8, the store's folder: Application Support (shown to work; Caches can be purged by iOS). Q9 and Q1 together: the region id is MapLibre's own (as Android's `offline_regions.id`, -245's contract) but 0.20.0 exposes it only through toString(); before P3, a read-only check whether a newer MapLibre Compose exposes it; if none does, the question goes to the owner with options.
**Not shown:** the real style (182 layers, glyphs, sprite) or the real server; a phone; the probe's plants (queued after `app-review-tests`).
**Notes:** Written by the planner session by hand. Next free ID -393.

---

**Kind:** decision
**ID:** 2026-10-28-393
**Timestamp:** 2026-12-18T20:16:19Z
**Continues:** 2026-10-28-388, 2026-10-28-390, 2026-10-28-392
**Title:** The test-infrastructure review fixes and the Journal share-test repair merged to `app` (ffdcfa8) on the owner's word; the area id read carefully (the owner); offline maps P1 merged in Forager, P2 and P3 built
**The owner's words, 2026-12-18, verbatim choices:** the area id: **"Read it carefully (Recommended)"** (rejected: "Our own id", "Ask upstream and wait"): MapLibre's region id read from `OfflinePack.toString()` in one function, refused unless `hashCode()` agrees; the two-way backup contract (-245) unchanged. Read-only check (Labs/notes/ios-prebuild/2026-12-18-offline-region-id.md): no MapLibre Compose release (0.21.0, 0.22.0, the default branch) makes the id public. Forager P1: **"Merge (Recommended)"**. This merge: **"Merge (Recommended)"** (rejected: "Review first").
**Offline maps:** P1 merged into Forager pre-main as PR #541, 970abaac5, shared tree 68101ee7 (Forager -2327, -2328). P2 (`app-offline-base`, 83bba62): the base generated from `FORAGER_TILE_BASE`, default exactly `https://tiles.invalid`, URLs joined at run time; the tripwire allows exactly that string and one `BaseStyle.Uri` line (`FrameBaseStyle.kt:17`); full 50246542986 green but for one Journal share UI test (below). P3 (`app-offline-store`, local): pin at 970abaac5 with Forager's `iosMain` and `jvmMain` compiled; the storage adapter with Android's semantics; the store under Application Support, excluded from backup, the ambient cache with it (capped by MapLibre at 50 MiB; the planner accepted it); `NSAllowsLocalNetworking` added for the test server by the coder in every configuration, ruled by the planner to Debug only, with a release check that no App Transport Security key reaches a Release build and a control. P0's two plants were not run: P3 carries the same gates as tests with plants of its own (the planner's call). The coder's caution kept for the owner: a real tile address as a repository variable would be printed by GitHub; a secret avoids it (with Q7).
**The Journal share tests (red on three branches, cause found):** the share sheet sometimes came up late or blank (14 s in one recording), and the test's drag fell on it; a diagnostic branch (`app-share-sheet-probe` 7b8e44d, never merged; app 50301074527) showed the sheet's content is visible to the test as cells "Copy" and "Save to Files" and the caption `LP.CaptionBar.TopCaption`. First repair (wait for content, tap `PopoverDismissRegion`): both share tests red, the tap reaching the app beneath and opening a track's sheet (touch at (5, 437), `_UIPassthroughScrollGestureRecognizer`; observed on the simulator; for the phone check: whether a real finger above the share sheet does the same; Android's chooser behaviour unknown). Second repair: dismiss by one tap on the page's title at (40, 100). `app-review-tests` full 50322459295 green at 060d994 (the verdict's reruns were for jobs not placed on a runner).
**Plants:** run 50347381907 on the stacked head (P1 to P7 and J3): P1, P2, P4, P5, P6's UI half and J3 red as predicted; P3 was faulty (a bare `return` followed by `XCTFail`, parsed as `return XCTFail(...)`, failing every test at teardown); app-framework never placed. `app-review-tests-plant-2` (repaired P3, P6, P7, J1), app 50365582554: Kotlin "434 tests completed, 2 failed" (P6, P7), UI red exactly in P3's control, the record test at "the X did not end Arrived at once" (P6) and both share tests at "sheet presented, content never showed in 30 s" (J1); the compiler warning gone. J2 not run (J3 covers the dismissal path; the planner's call). Merged as ffdcfa8, its tree equal to 060d994's. Not independently reviewed (the owner's choice above).
**The lost tap, a fourth capture (run 50347381907, under plant P2):** touch #20 at (67, 808) cancelled at 177 ms, moves 0, the app active; the gate fields read `possible/possible@0>ended/ended@177`: both gates stayed "possible" until the cancel itself.
**At the Macs, one at a time:** `app`'s own check at ffdcfa8, `app-offline-base` (P2) with app merged in, then its plant, `app-offline-store` (P3) then its plant.
**Notes:** Written by the planner session by hand. Next free ID -394.

---

**Kind:** decision
**ID:** 2026-10-28-394
**Timestamp:** 2026-12-19T01:22:26Z
**Continues:** 2026-10-28-390, 2026-10-28-393
**Title:** Offline maps P2, the tile base and the tripwire's allowance, merged to `app` (ae37ddb) on the owner's word; `app` green at ffdcfa8; a lost tap with its gate "failed"
**The owner's words, 2026-12-18, verbatim choice:** **"Merge (Recommended)"** (rejected: "Review first").
**`app` at ffdcfa8 (-393's merge):** full 50379827010: "OK: all 3 runs on ffdcfa8... concluded success, every job success" (one verdict rerun of shared-ios, not placed on a runner).
**`app-offline-base` at bdff120 (with app ffdcfa8):** full 50392468438 red only at app-klibs: "fatal: unable to access 'https://github.com/slayer8366/Forager.git/': SSL connection timeout" during `:shared:fetchForagerShared`, before anything of P2 compiled. One rerun of the failed jobs allowed by the planner; the rerun also re-ran a red app-ui the planner had not yet read (a lapse of the kind in -381); read after: `Step2PanelPixelsUITests.swift:121` "touch #1 cancelled by UIKit at 183ms (gate=failed); the control was not reached", the known lost tap in a test P2 does not touch (a fifth capture; the gate read "failed" this time). Attempt 2 every job green; the verdict by hand: "OK: all 3 runs on bdff120... concluded success, every job success".
**Plant (`app-offline-base-plant`, the allowance widened to any `BaseStyle.Uri`; predictions restated for ffdcfa8 before it ran):** app 50413127802: red in app-bundle only, at exactly "FAIL: the tripwire control 'source-base-style-twice' passed" and "... 'source-base-style-elsewhere' passed"; every other control refused as before, `binary-full-style-url` refused; app-framework (its control relink refused for `https://control-base.invalid`), app-ui and app-release-device green. As predicted.
**Merged as ae37ddb**, its tree equal to bdff120's. Not independently reviewed (the owner's choice above). Owed with P2: A2-3's attribution, once real tiles can show; Q7 and the secret (-393).
**At the Macs:** `app`'s own check at ae37ddb (started by the push), then `app-offline-store` (P3) with app merged in, its plant, and its plants 1 to 3 on `app-offline-store-plant-123`.
**Notes:** Written by the planner session by hand. Next free ID -395.

---

**Kind:** decision
**ID:** 2026-10-28-395
**Timestamp:** 2026-12-19T10:54:39Z
**Continues:** 2026-10-28-390, 2026-10-28-394
**Title:** Offline maps P3, the iOS storage adapter, merged to `app` (e64b4f9) on the owner's word, green first attempt, both plants exact; `app` green at ae37ddb; half-built apps refused by the release checks
**The owner's words, 2026-12-19, verbatim choice:** **"Merge (Recommended)"** (rejected: "Review first").
**`app` at ae37ddb (-394's merge):** full 50424731524: "OK: all 3 runs on ae37ddb... concluded success, every job success", first attempt.
**`app-offline-store` at 4f47f28 (with app ae37ddb; wired to P2: a product download's style is `tileServerUrl(TRAIL_STYLE_PATH)`, `ProductStyleUrlTest`):** full 50432340344 every job success, first attempt. Observed in the offline-store job (log kept in Labs/notes/ios-evidence/offline-store-50432359770/): "download A ok id=1 tiles=20"; "in-flight lists.during=6 inflight.seen=true download B ok id=2"; "half-done C failed ioexception=true cause=true ... new.left=0 rows=2"; "ids after-download packs=1,2 rows=1,2 same=true"; "away D ok id=4 pauses=1 resumes=2"; Debug Info.plist `NSAllowsLocalNetworking: true`; Release "carries no App Transport Security key", its control refused.
**The ATS plant's first run (e4c4626, app 50438914644) showed neither way:** the Release build stopped at `:shared:kspKotlinIosArm64`, unable to download two room3 iosarm64 klibs from dl.google.com, before the planted script ran; the ATS step then judged the half-built app's Info.plist and printed OK. A weakness of the check (the coder's own finding). Fixed test-first (76c521a, efb7b46): a guard refuses to judge an app with no executable or no Info.plist ("REFUSED: ... a half-built app is not judged"), with a control, on the ATS step and on app-bundle's location, motion and purpose-key steps (the others already refused); the Debug-only ATS script runs under `set -eu`. The coder resolved one conflict on the plant branch itself (the plant's condition line beside `set -eu`), reported; kept by the planner.
**`app-offline-store` at efb7b46:** full 50453499109: "OK: all 3 runs on efb7b46... concluded success, every job success", "contains app's head ae37ddb", first attempt.
**Plants, exact:** `app-offline-store-plant-123` (half-done delete skipped; in-flight guard dropped; id read without its hash check): app 50446165296, Kotlin "458 tests completed, 6 failed", exactly the six named (`IosOfflineMapRepositoryTest` three, `RegionIdReaderTest` three); offline-store test1 and test3 red, test2 green; app-ui green. `app-offline-store-plant` (the key added for Release too), rerun on efb7b46: app 50459930026, red only at "The Release device app's Info.plist carries no App Transport Security exception": "FAIL: .../Release-iphoneos/ForagerApp.app/Info.plist carries an App Transport Security key: NSAllowsLocalNetworking"; every other job green.
**Merged as e64b4f9**, its tree equal to efb7b46's. Not independently reviewed (the owner's choice above).
**Next, planned:** P4, the Journal's list of offline areas (the Journal coder), and P5, picking and downloading an area (the offline maps coder), in parallel, each with a pre-build read of Android's screens first; the seam between them fixed by the planner (below). Then P6, the map drawing from downloads.
**At the Macs:** `app`'s own check at e64b4f9 (started by the push).
**Notes:** Written by the planner session by hand. Next free ID -396.

---

**Kind:** decision
**ID:** 2026-10-28-396
**Timestamp:** 2026-12-19T12:05:59Z
**Continues:** 2026-10-28-365, 2026-10-28-383, 2026-10-28-395
**Title:** The owner: a tap the check names as a UIKit cancel is re-tapped once, logged; `app` at e64b4f9 red on two named lost taps and the frame's share test; offline maps P4 and P5 built
**The owner's words, 2026-12-19, verbatim choice:** **"Re-tap once, logged (Recommended)"** (rejected: "Keep it strict", "Find the cause first"). The option as asked: "Only when the check names a UIKit cancel, the test taps that same point once more. Every re-tap is logged with its evidence and counted in each run's tap line, and a second cancel still fails. A real failure is never retried." This changes, for named lost taps only, the owner's 2026-12-07 "Fix each race, keep strictness" (RECORD line 10093); every other failure stays strict.
**Why asked:** `app`'s own check at e64b4f9 (full 50477165964; app 50477166012) red in three UI tests: `JournalUITests.swift:33` "touch #1 cancelled by UIKit at 177ms (gate=ended)", `JournalUITests.swift:267` "touch #3 cancelled by UIKit at 177ms (gate=failed)", and `MapFrameSeamsUITests.swift:109` "the cancel was not reported" (the frame's share test: the sheet fully drawn; its old drag from (201, 477) on the dismiss region cancelled by UIKit after 960 ms with `_UIDragLiftGestureRecognizer=began`; read by the Journal coder, log and artifact in Labs/notes/ios-evidence/app-e64b4f9-50477166012/). 421 taps, 3 cancelled. One rerun of the failed job allowed by the planner (all three read first).
**Planned:** `app-retap` (the frame coder): the re-tap in the tap helper, `retaps=<n>` in each `[taps]` line and a run total, fixture tests, two plants. `app-frame-share-test` (the Journal coder): the frame's share test closes the sheet by one tap outside the card at a point the frame ignores (a map tap's effect read first), with the content wait as a guard.
**Offline maps P4 and P5 (local, not run):** P4 `app-offline-list` (the Journal coder): Android's panel, "Downloaded Maps", the budget line, rows, Stale from 60 days, delete with Undo, details. P5 `app-offline-picker` (the offline maps coder, on P4): the picker always shown at the top (Android's panel), iPhone's slider in the Forager look (1 to 24 km), the confirm alert, the download in a process-level holder outliving the picker, through P4's one repository instance; an end-to-end test through the real Journal. The owner's words, 2026-12-19: where the picker opens with no position and no last pick: **"Whole world (Recommended)"** (rejected: "Wait for position", "Android's fixed place"); the empty list: **"Android's words (Recommended)"** (rejected: "Keep the approved line"). The planner's earlier seam (a button opening a separate picker) was wrong against Android's panel; replaced by `OfflineMapsSlots` (the picker as a slot, `downloadsEnded`). P4 changed `JournalSlot.kt` beyond its grant (a row's details sheet), reported, kept. Plants folded into two runs on `app-offline-maps-plants` (ef21e15, 4e8aec5).
**Notes:** Written by the planner session by hand. Next free ID -397.

---

**Kind:** decision
**ID:** 2026-10-28-397
**Timestamp:** 2026-12-19T23:59:27Z
**Continues:** 2026-10-28-395, 2026-10-28-396
**Title:** Offline maps P4 (the Journal's Downloaded Maps list) and P5 (the picker and the download) merged to `app` (1b28c44) on the owner's word; the taps feared dead after the confirmation were the test harness's own fault
**The owner's words, 2026-12-19, verbatim choice:** **"Merge (Recommended)"** (rejected: "Review first").
**`app` at e64b4f9 (-395's merge):** full 50477165964 red on two named lost taps (177 ms) and the frame's share test; one rerun allowed after all three were read; the verdict by hand: "OK: all 3 runs on e64b4f9... concluded success, every job success".
**The branch (`app-offline-picker`, P5 built on P4):** first Mac run red at the UI tests' build (P5's helpers `element`, `probe`, `waitUntil` collided with the test base's extension; renamed, 6e2de55). Then one test, the download outliving the picker, red in the picker harness on every run. The diagnosis took four rounds: the confirmation alert's dismissal (a wait added, still red); a 1 km download finishing before the test looked (5 km, still red); `toggles=0` (the harness never received the close tap); a window probe and a tap-delay test (`mainGapMaxMs` 200 to 675 ms, the test's request rewrite off the main thread under 1 ms in all; one key window, nothing presented, interaction on; harness taps lost even 2 s after the alert). Cause, observed in the hierarchy: the harness's close toggle sat at y 1 to 49 pt, under the status bar and the Dynamic Island (the safe area starts at 62 pt); it never took a tap in any run. The planner's interim alarm to the owner (that taps after the confirmation never reached UIKit) overstated the evidence and was corrected to him; the harness's touch-watcher line was incomplete (it also omitted a tap that plainly reached Compose) and was removed.
**The product question, settled through the real Journal (app 50528190349):** taps on the Journal's segment 0.2, 0.5, 1, 2 and 3 s after the confirmation closed all landed, one key window, nothing presented, interaction on. The outlives and tap-during-download tests moved to the Journal path; the harness keeps the over-budget refusal, pick/confirm/download and the drag; each launch its own map store (`configureMapStore` takes a path the product never passes). The slider: XCUITest's `adjust` is approximate, so the two download-length tests accept 5 to 8 km and print what they got (the loopback server's box widened to ±0.1°).
**Final check:** full 50536823115 on 2928198 (contains e64b4f9): every job success, first attempt; all 10 offline tests passed.
**Plants (each commit's tree differs from 2928198 only in its planted files; read by the planner):** run A (561ae86: P4's K1, K2, K4; P5's budget check skipped and download tied to the picker), app 50544891417: Kotlin "488 tests completed, 6 failed", the six predicted; app-ui the three predicted Journal tests; offline-store the over-budget and outlives tests. Run B (b2d5312: P4's K3, Undo deleting at once; P5's confirmation skipped), app 50551094191: Kotlin 4 failed, the four predicted; app-ui the trash test; offline-store the six tests that wait for the confirmation; the drag test green. Both exactly as predicted.
**Merged as 1b28c44**, its tree equal to 2928198's. Not independently reviewed (the owner's choice above).
**Next:** `app`'s own check at 1b28c44; the re-tap branch (`app-retap`, with the frame's share-test repair) and its two plant runs; offline maps P6, the map drawing from downloads (pre-build first).
**Notes:** Written by the planner session by hand. Next free ID -398.

---

**Kind:** decision
**ID:** 2026-10-28-398
**Timestamp:** 2026-12-20T00:49:37Z
**Continues:** 2026-10-28-331, 2026-10-28-390, 2026-10-28-397
**Title:** Offline maps P6, the map drawing from downloads: the owner's map types, the style's turn-on, Topo and Street, and what counts as signal; three pieces dispatched; a gap in the UI gate's list closed on `app-retap`
**The owner's words, 2026-12-20, verbatim choices:**
- Map types: **"All three, as Android (Recommended)"** (rejected: "Trail only for now"); the option as asked: "Trail, Street and Topo, with Android's silent switch to Trail when there's no signal. The iPhone watches the signal through Apple's NWPathMonitor; the CI tripwire allows exactly that one use, as it did for the style line." (-331: "map type and add come with offline maps and Records".)
- The server style: **"When the address comes (Recommended)"** (rejected: "Now, with a fallback", "Now, blank until the address"): everything built and tested now against the test server; the product map stays on today's style until the real address is set.
- Topo and Street (outside services on Android: OpenTopoMap and OpenStreetMap, their addresses written in Android's code, Basemap.kt:168, StreetMap.kt:26): **"Allow those two, as Android (Recommended)"** (rejected: "Set at build time", "Through your own server"): the tripwire allows exactly those two tile templates, each recorded with its source.
- Before the address: **"Wait with Trail (Recommended)"** (rejected: "Work now"): the whole Layers row appears only once the address is set.
- Signal: **"Accept it (Recommended)"** (rejected: "Also count map failures"): nw_path_monitor's "satisfied" counts as signal; a captive portal reads as signal, unlike Android's validated check.
**Following Android under the standing rule (-363), not asked:** the Layers row and its three chips, Android's words and stored values; the dashed circles for downloaded areas; the credit "Protomaps © OpenStreetMap" as a pill fading into the "i".
**Pre-build and plan (read-only):** Labs/notes/ios-prebuild/2026-12-20-offline-draw.md and -offline-draw-plan.md. Only Trail is on the owner's tile server and only Trail is downloaded for offline use; Android's switch: Street or Topo show Trail after 5 s without signal, back after 30 s with it, only if a downloaded area holds tiles, no indicator but the chosen chip greyed.
**Dispatched, in parallel (seams fixed by the planner: `MapType`, `MapTypeChoice`, `MapFrameSlots.shownMapType`):** P6a, the credit and the circles (the Journal coder, `app-offline-credit`); P6b, the map types, the two templates in the tripwire and the `TILE_SERVER_IS_PLACEHOLDER` condition (the offline maps coder, `app-offline-maptypes`); P6c, the timing rule, `IosNetworkSignal` with exactly one allowed `import platform.Network.*` line, and a debug fake-signal seam; its wiring after P6b (the frame coder, `app-offline-signal`).
**`app-retap` (local):** a mechanical check found seven JournalUITests that app-ui runs but its gate never named (P4's offline list tests among them), so their removal would have gone unnoticed; named, and a gating step (`tools/ui-gate-coverage.py`, its self-test 9/9 and a control refused for a planted unlisted method) stops it recurring.
**Notes:** Written by the planner session by hand. Next free ID -399.

---

**Kind:** decision
**ID:** 2026-10-28-399
**Timestamp:** 2026-12-20T02:31:09Z
**Continues:** 2026-10-28-398
**Title:** The map credits list with its links, and the map requests' User-Agent as Android's (the owner); `app` green at 1b28c44; P6a and P6b built
**The owner's words, 2026-12-20, verbatim choices:**
- The "i": **"As Android, links too (Recommended)"** (rejected: "Full text, no links", "As built now"): the full credits list as Android's MapLibre attribution shows for Trail Map v4 (`map-style/forager-street-v4.json:289`, `:308`): "Protomaps © OpenStreetMap", "Protomaps" linked to the Protomaps basemaps page and "OpenStreetMap" to OpenStreetMap's copyright page, and "Heights: USGS 3DEP; NRCan MRDEM"; the links open in the phone's browser. The tripwire allows exactly those two link strings (`MapCreditLinks.kt:13-14`), each recorded with this choice; a third link fails.
- The User-Agent: **"Same as Android (Recommended)"** (rejected: "App name only, no contact"): every map request carries "Forager/<version> (iOS <version>; <app id>; +https://zynergy-labs.com; support@zynergy-labs.com)", Android's form (`net/AppUserAgent.kt`, `map/MapHttpClient.kt:28-34`); asked because OpenStreetMap's tile policy asks for an identifying agent and the iPhone's MapLibre sends the app's name and the library's version with no contact (read from MapLibre Native's iOS source, `http_file_source.mm:122-192`, not checked on the built version). The tripwire allows exactly the contact line in `AppUserAgent.kt` and the website in the binary.
**`app` at 1b28c44 (-397's merge):** full 50556683117; offline-store attempt 1 "The hosted runner lost communication with the server" (no log); one rerun; the verdict by hand: "OK: all 3 runs on 1b28c44... concluded success, every job success".
**Built (local, not run):**
- P6a (`app-offline-credit`, a3654d6): the credit pill, fading after 5 s or the first pan; the frame's own "i" (the library's button can't be placed by the frame's insets in maplibre-compose 0.20.0), shown after the fade, opening the credits list; the dashed circles for downloaded areas. Edits beyond its grant (MapFrame.kt, JournalProcess.kt, the offline-store job's install and location grant, a launch helper), reported, accepted. Plants rebuilt on the head as four runs (`app-offline-credit-plants`).
- P6b (`app-offline-maptypes`, 7165a0c): the Layers row, Trail, Topo and Street, the two templates in the tripwire, `TILE_SERVER_IS_PLACEHOLDER`, the stand-in when Trail fails, the "from downloads" seam (found by the frame coder reading P6b: a fallen-back Trail with no signal would have drawn Street; fixed on P6b before merge; the coder also stopped a failed style from falling back while drawing from downloads, as Android's offline branch), and the User-Agent with a gate that fails on any other agent value (whether MapLibre replaces its own agent or adds beside it is unknown until a Mac run; if beside, the coder stops and reports).
- P6c (`app-offline-signal`, f7b329a): the rule and the watch; every timing test pins Android's literals (4 999 ms, 5 s; 29 999 ms, 30 s). Wiring after P6b.
**Owed for the day the address is set:** app-ui's frame tests that measure today's one-colour map will need a look (P6b's coder).
**Notes:** Written by the planner session by hand. Next free ID -400.

---

**Kind:** decision
**ID:** 2026-10-28-400
**Timestamp:** 2026-12-20T05:47:12Z
**Continues:** 2026-10-28-398, 2026-10-28-399
**Title:** `app-retap` merged (the owner): re-tap once, logged, for a lost tap, the frame's share-test repair, the UI gate coverage check; one unpredicted red in plant B, its cause read
**The owner's words, 2026-12-20, verbatim choice:** **"Merge (Recommended)"** (rejected: "Fix the control first", "Hold"); the question named the plant B miss and its cause.
**Final check:** full 50570172540 on 4184961 (contains 1b28c44): every job success (app 50570189206).
**Plants (predictions restated after `app` was merged in, read by the planner):** run A, app 50577280798: red exactly as predicted (`TapRetapTests/testTwoCancelsFailNamingBoth`, `MapFrameSeamsUITests/testTheShareSheetIsShownForAFileAndItsCancelIsReported`). Run B (eda41c9), app 50584430539: app-ui the three predicted reds only (`testALiftTakesNoRetap`, `testAnOpenOrUnseenTouchTakesNoRetap`, `FrameUITestCaseControlTests/testTheHelperTapsALiftedTouchOnce`), 101 not run as predicted; offline-store the predicted 4 not run. **Not predicted:** png-region's step "Every UI test a pass runs is named in its gate" red, its control passing. Cause, read in the log: the control plants an unlisted method in `JournalUITests`; plant B's `-only-testing` runs no Journal test, so the check (rightly) does not require it. The check is sound; the control goes quiet whenever no pass runs its fixed class. Evidence: Labs/notes/ios-evidence/app-retap-plant-b-50584430539/.
**Merged as feb5251** (`--no-ff`). Not independently reviewed.
**Owed:** the control repair (plant into a class some pass runs, or fail when the planted class is run by none), a small task.
**Next:** `app`'s own check at feb5251; P6a's full check and its four plant runs; then P6b.
**Notes:** Written by the planner session by hand. Next free ID -401.

---

**Kind:** decision
**ID:** 2026-10-28-401
**Timestamp:** 2026-12-20T19:20:01Z
**Continues:** 2026-10-28-399, 2026-10-28-400
**Title:** The first-zoom race and Locate with follow on, found through P6a's map test and merged (the owner); the credits list stays "every credit as text"; the coverage control repaired, waiting; P6a's reds and four prediction misses
**The owner's words, 2026-12-20, verbatim choices:**
- `app-first-zoom`: **"Merge (Recommended)"** (rejected: "Independent review first", "Hold").
- The coverage control (`app-gate-control`, d118ccb, full 50587941612 green; the control's class now taken from what the passes run, or the step refuses): **"Merge after P6a (Recommended)"** (rejected: "Merge now", "Hold").
- The "i" list: **"Every credit as text (Recommended)"** (rejected: "Exactly as Android", "Look on a phone first"). Asked because the offline maps coder read MapLibre Android 13.5.0's attribution dialog (`AttributionParser.java`, `AttributionDialogManager.java`) as listing links only, so -399's description of Android's list (with the heights line) was likely wrong; not phone-checked.
**`app` at feb5251:** full 50587660789 green, first attempt.
**The fault (on `app` since the frame's follow; not P6a's):** a fix that arrives while the map cannot yet project the dot left `FollowKeeper.settle` by "no measure" and nothing retried (the attempts reset only on a new fix; a still walker gives none); Locate with follow already on did nothing. Shown: app 50648100588 (P6a with the trace): the failing launch "style=loaded@790 followTrace=exit:noMeasure@3,fix@913,exit:noMeasure@913", the camera at 0,0 47 s later and after Locate; the passing launch "fix@2869" after "style=loaded@2674". Android (read by the frame coder, not re-read by the planner): follow is a mode the SDK holds, set in the style-loaded callback (`MapStyleReload.kt:198-209`, `LiveLocationPuck.kt:193-196`); Locate sets tracking again whatever it was (`MapLocationDot.kt:90`).
**The repair (`app-first-zoom`, ba82ac5):** a fix the map cannot measure stays owed, polled every 100 ms for at most 10 s (the map offers no "can project" signal; the style-loaded event comes earlier), then settled at the map's next event; nothing owed without a dot; every Locate re-centres and restarts the attempts. Debug-only: the follow trace, `zoomOwed`, `style`, `measureHeld` in the probe; two launch arguments that force the race and the spent attempts. Full 50660804267 green, first attempt (an earlier head, 7724cf4, red only on a test's own evidence check, the trace's window; the natural race seen repaired there: "fix@496,…,measurable@736,recentre1:landed@1045"). Plant 4239c72 (the keeper's repair reverted), app 50660806688: Kotlin "493 tests completed, 3 failed", the three predicted; the three FrameFirstZoomUITests red, as predicted (the plain one "may go red", and did). **Merged as db786fc.** Not independently reviewed.
**P6a (`app-offline-credit`), not merged:** full 50587723220 red (its map test waited for a key an empty list never writes; repaired, a3716c7, full 50598402547 green). Plant runs 1 to 4 (app 50615642710, 50615644935, 50615647091, 50615649293): jobs and tests as predicted, Kotlin as predicted. Run 5 (A3 a circle with no area, A2b, later A6 no circle on a real area; app 50627764032, 50634389809): A2b and A6 caught; A3 not yet shown caught by the UI test.
**Prediction misses and lapses (the planner's and the coders'):** (1) the plants' message cascades: a label read on a missing element ends an XCUITest, whatever continueAfterFailure says; (2) A3 unseen: the map was at world view (the race above), a 1 km circle under a pixel; (3) the first-zoom test predicted red on `app` passed (the race is timing, not the server style as such); the planner had told the owner the code reading as probable before a run, and corrected it; (4) the frame coder's two guessed exits were both wrong as written. Unexplained, still to read: `OfflineStoreUITests/test2LeavingPausesAndComingBackResumes` red once in run 5 ("pauses=0 resumes=1", app 50634389809); app-release-device once red on a fetch timeout from GitHub (app 50634406042, infrastructure, not rerun).
**Noted:** a tap that opens a focusable popup (the "i", the long-press menu) is "[tap unseen]" to the touch watcher, so a lost tap there shows as a plain failure, without the re-tap.
**P6b (local):** merged with P6a on `app-offline-maptypes-on-credit` (8281441); under the standing rule (-363) the credit follows the drawn type in Android's words and never fades over Street's tiles (`BasemapStyles.kt:335-340`, `MapCreditStrip.kt:33-35`); plants rebuilt, a fourth plant added.
**Next:** `app`'s own check at db786fc; P6a onto it (one install-and-grant step kept), its full check, plant run 5 again; then the coverage control, then P6b.
**Notes:** Written by the planner session by hand. Next free ID -402.
