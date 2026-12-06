# Review: `app-privacy-manifest` (iOS's SQLite, the stripped test links, the privacy manifest)

Reviewed 2026-12-06 by an independent session, from git and CI logs (no Gradle or Xcode run here). Branch head 0b4049d (docs
only above 7953434); code head 7953434; base `app` 9be619d. Marks: **read** (source or log line), **inferred**,
**unverified**. Run logs read: app 47618452330 (0229673), 47626448284 (7953434), plant 47618469768, T 47599598265; run
conclusions checked for the others. Apple pages read as JSON on developer.apple.com on 2026-12-06.

## Verdict

Nothing blocking. The switch is complete and the gates are at least as strict as before, with two deliberate inversions and
one named exception. The test-link substitution works, fails closed, and is proved by three independent checks. The manifest
is correct for what the binary references today. Two should-fix items concern what the manifest gate cannot see (network use;
the Release archive), neither blocks the merge.

## Blocking

None.

## Should-fix

**S1. "No collected data" is asserted, not gated.** `tools/privacy-manifest-check.py` requires `NSPrivacyCollectedDataTypes`
to be `[]` (check_manifest) but nothing ties that to the app's behaviour. The report rests it on "no URL in `app/src`, no
sources in the style" (report section 3, read at that commit). Apple's definition (read, app-privacy-details page): "Collect"
means transmitting data off the device in a way that lets you or your third-party partners access it for longer than needed
to service the request in real time; "third-party partners" includes SDKs whose code you added. Today that holds. The first
change that sets a tile server (A2-3) makes it a judgement about the server's logging, and no gate will notice. Ask: add a
cheap tripwire to the manifest step (fail if the app's code names a style/tile URL scheme or an `NSURLSession` caller of the
app's own, or a recorded list of expected network symbols changes), and put "re-judge collected data" on A2-3's finish line.
(Whether the MapLibre HTTP stack is already in the binary: unverified; the check did not print it.)

**S2. The scan is of the Debug simulator build; App Store Connect scans the Release device archive.** Report section 2 says so
and infers "Release only drops code" (inferred, not shown). The gate cannot catch a required-reason API reached only in a
Release/arm64 link (different Kotlin/Native release optimisation, different SDK slices). Ask: before the first upload, run
`tools/privacy-manifest-check.py` on an unsigned Release `iosArm64` build (or archive), and record it; ideally a CI job.
Also the tbd gate reads the simulator SDK's `libsqlite3.tbd` (app.yml line 296 area), not the device SDK's: names are expected
identical, unverified.

## Notes

**N1. Gates revisited (item 1), none loosened.** Compared each changed gate before/after (app.yml diff, strip script,
tests):
- Framework gate: "defines `_sqlite3_open_v2`" and "androidx id present" are inverted (now "defines none" and "androidx id
  absent"), as the switch requires. "Every undefined `_sqlite3_` name is defined by another member, except 18 named" became
  "every undefined name is exported by the SDK's `libsqlite3.tbd`, except two" (app.yml 304-305): stricter in the new world,
  the 18-name exemption `SQLITE_OMITTED_BY_ANDROIDX` is gone. New: no `NativeSQLiteDriver`-less framework, no bundled driver
  symbol (lines 311-316), and the framework must name MapLibre's `sqlite3.cpp.o` undefined names.
- App-code gate (line 669): "defines open_v2 / none undefined / no libsqlite3 / androidx present, MapLibre absent" became
  "defines none (bridges excepted) / all undefined bound `(from libsqlite3)` / loads libsqlite3 / both ids absent". Kept: strip
  OK line, no duplicate symbol. One relaxation inside a new gate: MapLibre names absent from the app's code (dead-stripped)
  are not required bound (lines 706-714); present ones must be, at least one present, and the two absent ones are named in
  the log (`sqlite3_mprintf`, `sqlite3_temp_directory`, run 47618452330, 29 of 31 present). Reasonable; it was a gate the
  branch itself introduced (run 47610345280 had it red for exactly this).
- Strip script: refuses now if any `sqlite3.o` or androidx id is present (lines 33, 36, 46) and if any non-bridge
  `_sqlite3_` symbol is still defined (47-48). The bridge exclusion is by name pattern `_sqlite3_..._wrapperN`; a SQLite
  symbol named that way would slip through, negligible.
- Tests: `ForagerDatabaseTest` JVM keeps `assertEquals("3.50.1", version)` (unchanged strength). iOS compares Room's version
  and source id to `sqlite3_libversion/sourceid` read from `/usr/lib/libsqlite3.dylib` by `dlopen` and asserts neither
  bundled prefix: no assertion removed; the iOS absolute version pin necessarily went (iOS's varies). New `SystemSqliteTest`.
  `sqlite-bundled` moved from `commonTest` to `jvmTest` (shared/build.gradle.kts), so the iOS test binary cannot carry it.
- Assertions removed: none outright; the inverted ones above. The "no `-lsqlite3`" project.yml comment/rule inverted.
- Not asserted anywhere: a minimum SQLite version. Deployment target is iOS 16.0 (project.yml line 9), whose SQLite is older
  than the 3.51.0 the simulator runtime tests on; Android's Room already runs on far older SQLite, so risk is low (inferred).

**N2. The two excused names (item 1): cannot crash at run time (inferred, strong).** `_sqlite3_enable_load_extension` and
`_sqlite3_load_extension` are named only by sqlite-framework's cinterop bridges. An undefined name that the linked dylib does
not export is a link error (two-level namespace, no `-undefined dynamic_lookup`: grep of project.yml and build files finds
none), not a lazy runtime failure. The app link succeeded, `nm` of the app's code names neither (app.yml line 683 fails if it
did), and Room's `NativeSQLiteDriver` has no extension API. A future call from Kotlin would fail the link, not crash a user.

**N3. Test-link substitution (item 2), scope.** `app/build.gradle.kts` lines 21-35 replace `compileDependencyFiles` of the
`test` compilation only; the framework binary comes from the main compilation and keeps its own post-link strip (line ~80).
`original.filter{}` carries its task dependencies, and the log shows the strip task running before
`linkDebugTestIosSimulatorArm64` (job log, "Task :app:stripMapLibreSqliteKlibIosSimulatorArm64Test"). `:shared`'s tests do not
link MapLibre and are unaffected. Not shown: the arm64 device test link (CI only links the simulator one).

**N4. Test-link robustness (item 2): what breaks if KGP changes.** It depends on (a) `KotlinNativeLink.libraries` being derived
from `compilation.compileDependencyFiles` (KGP 2.4.21, observed to hold), (b) that property staying assignable, (c) the klib
name containing `Cinterop-maplibreNativeRuntimeMain` (task refuses unless exactly one match, build.gradle.kts line 115), (d)
the `.a` sitting inside the klib zip and exactly one `libmaplibre-native-c.a`. Failure modes: (b) breaks configuration, loudly;
(a) silently links the unstripped klib, which three separate checks turn red (the plant shows all three: `SystemSqliteTest`,
the test-executable gate with "defined 66", and the missing OK lines, run 47618469768); (c)/(d) the task throws. So it fails
closed. Cosmetic: the re-zipped klib has fresh timestamps so it is never byte-reproducible, which only costs cache hits.

**N5. `SystemSqliteTest` proves the test binary's Room runs libsqlite3 (item 2).** Room's `sqlite_source_id()` must equal
`sqlite3_sourceid()` of the dylib opened by path, and not start with either bundled id. Observed green 3.51.0 vs 3.51.0 (job
log of 47618452330) and red with 3.45.3 when the substitution is removed (47618469768, 1 of 74). A bundled copy cannot report
Apple's id. With the nm/otool gate (test.kexe: defined 0, undefined 29, bound from libsqlite3 29, otool names the dylib) it is
strong for the simulator runtime's SQLite; it says nothing about device iOS versions.

**N6. Data protection and backup exclusion (item 3): pass.** In app run 47618452330 every `FILES` line for `forager.db`, `-wal`,
`-shm`, `.lck` and the folder shows `excluded own=true via-folder=true protection-set own=true via-folder=true` after a write,
after closing, and after reopening (52 of 108 lines are those, the rest are the planted controls); the controls
(`stray`, "per-file exclusion patched out") show `own=false`, so the gate can read false. Run 7953434 shows the same counts.
The tests now run on iOS's SQLite (SQLITE line 3.51.0). Caveats, both pre-existing: the simulator reports a constant
`url-protection` ("not evidence", in the line itself), and the protection class is only the app's setting, never read back.
**Device item:** the engine that creates `-wal`/`-shm` changed, so the class and the exclusion on a real device should be
looked at once (a first-device-walk check). Unverified.

**N7. Manifest reason codes (item 4): correct.** From Apple's JSON of `NSPrivacyAccessedAPIType`: C617.1 "access the
timestamps, size, or other metadata of files inside the app container, app group container, or the app's CloudKit container";
35F9.1 "measure the amount of time that has elapsed between events that occurred within the app or ... timers", derived data not
sent off-device (nothing is: `elapsedRealtimeNanos` is only compared to now, IosPressureProvider.kt line 63); CA92.1 "read and
write information that is only accessible to the app itself ... not information written by other apps or the system". MapLibre
reads one own key; step 2 and the map frame add the app's own keys in standard defaults (both branches, grep of the diffs),
which CA92.1 covers. 8FFB.1 not needed (no absolute timestamp). Disk space dropped is consistent with the nm count 0 for
`statfs/fstatfs/statvfs/fstatvfs` in run 7953434; the system library's own calls are outside the manifest (Apple DTS forum
reply, read by the coder, not re-read here). C617.1's wording says app container; Skia/ICU may stat bundle files (inferred,
report says "not read line by line"); MapLibre's own SDK manifest declares the same code C617.1. File comment still says
"stat, fstat and lstat"; `lstat` is gone (log line "_fstat, _stat").

**N8. Required keys and frameworks (item 4).** All four top-level keys are present; `NSPrivacyTracking` false, tracking
domains and collected types empty arrays (domains are only needed when tracking is true; empty is valid). The Kotlin framework
and MapLibre are static, linked into the executable; the built app has no `Frameworks/` folder in the logged listing, so no
second manifest is needed (Apple: the manifest goes with each executable or dynamic library that uses the API; there is none
but the app's). Whether MapLibre or Skia is on Apple's "commonly used SDKs" signature list: unverified, not looked up.

**N9. Checker coverage (item 4).** The API tables match Apple's page for file timestamp (`stat`, `fstat`, `fstatat`, `lstat`,
`getattrlist*`, the four date keys/selectors), boot time (`systemUptime`, `mach_absolute_time`), disk space (the capacity
keys, `statfs` family, `NSFileSystemFreeSize/Size`) and active keyboards (`activeInputModes`), user defaults. Gaps: it finds
Objective-C selectors and Foundation constants as whole `strings` lines and symbols, so an API reached by a runtime string
(`objc_getClass`, `dlsym`) or in a different spelling is missed; `systemFreeSize`/`systemSize` are matched only through the
`NSFileSystem*` constants. It only reads the app's executable and debug dylib. Over-declaring fails the check (strict
equality, good) and "declared, not found" is recorded not gating.

**N10. The six controls (item 4): meaningful, one weak.** Each fails for its own reason in run 7953434 (log lines): key
removed, tracking true, category removed (also trips the binary-vs-declared check), disk space added ("declared, not
expected"), `_statfs` added to nm ("binary references ... DiskSpace"). The "reason changed" control used `plutil -replace` at
an array index and ended with `['8FFB.1','35F9.1']` (an insert), so it tests "extra reason", not "swapped reason"; still
refused for the right class of cause. No control shows the file-missing branch (`[ ! -f "$M" ]`) or the project.yml wiring
red; the root placement is shown green (`PrivacyInfo.xcprivacy` 2052 bytes at the app root, plus the CpResource line).

**N11. Runs (item 5), all as stated.** 0229673: app 47618452330 success (jobs klibs, framework, bundle, png-region), shared
47618452224 success, brouter 47618452266 success on attempt 2 (an outside upload failure, per the report). 7953434: app
47626448284, shared 47626448257, brouter 47626448182 success. Plant `app-privacy-manifest-plant` 93c0128: app 47618469768
failure in `app-framework` only (1 of 74: `SystemSqliteTest`, plus the test-executable gate; bundle green since the app is
unchanged), shared 47618469789 and brouter 47618469790 success. T 0b31e90: app 47599598265 red, shared 47599598357 red (per
the report; T's log shows MapLibre's 3.45.3 in the test binary). Head 0b4049d (report only) has no runs; nothing needed.
The tvOS runtime's `libsqlite3` line in the manifest step is recorded as "not iOS" by the report; agreed, it proves nothing.

**N12. Merging with the other branches (item 6): no blocker; mechanical conflicts.** A trial merge of each into this branch:
`app-step2-alerts` conflicts only in `.github/workflows/app.yml`; `app-map-frame` conflicts only in `app.yml` (auto-merges
`iosApp/project.yml`). The conflicts are the branch list and recorded steps (inferred from the file; not resolved here). After
`app-step2-alerts` lands, `IosSundownPreferences` uses `NSUserDefaults.standardUserDefaults`; `app-map-frame`'s
`UserDefaultsClusterPlacementStore` does too: both already covered by the declared CA92.1, and the scan will list them under
the same category (no new category). Neither adds a stat, boot-time or disk API in app code (diff grep; test code calls
`systemUptime` but is not in the app). Merge order suggestion: step 2 first, then this branch (rerun its scan on the merged
head, since the scan reads the merged binary), then the map frame.

## For the owner

1. Collected data (S1): at A2-3, when a tile server is set, decide whether it logs requests; until then "none" stands.
2. Before the first store upload (S2): one scan of a Release device build.
3. Device walk: check the database files' protection class and backup exclusion on a real iPhone once (the simulator cannot).
4. Whether Apple's silence on a system library's own `statfs` calls (a forum reply, not a rule) is enough to keep a
   disk-space reason out of the manifest; if App Store Connect objects, E174.1 plus Apple's request form is the fallback the
   report already names.
