# Step 1 research (dispatch 2026-12-02 R-1): method and predictions, committed before any source is read

Madrone Gauge, 2026-12-02. Written after reading only: this repository's `CLAUDE.md`, Forager's `CLAUDE.md` and both
researcher profiles, the dispatch, and RECORD -241 to -245 on `records-after-236`. No production file, port map,
schema or web source has been read yet for this dispatch.

## Bases verified
- Forager `pre-main` = d4475197b (matches the dispatch).
- Forager-iOS `app` = c991a11 (matches the dispatch); this branch is cut from `main` b9ef87e.

## Method
1. **Pieces (Q1).** Start from the names the dispatch gives. For each, read the file at d4475197b, list its imports with
   `git grep`, and follow every project import one level at a time until the closure stops growing (a script in this
   folder prints the closure; its output is stored). Classify each import line as Kotlin/kotlinx (portable) or
   `android.*`/`androidx.*`/Hilt/Room/other JVM-only. Compare with the port map's class
   (`docs/research/2026-11-28-port-map`), and record every disagreement. Callers checked with `git grep` before any
   claim that a path runs ("who calls this?").
2. **Database (Q2).** Read `ForagerDatabase`, its migrations and exported schema JSON; count migrations from the code,
   not from the dispatch. Read the pinned versions in both version catalogs. For Room KMP and SQLDelight read the
   maintainers' own documentation and release notes (URLs cited); licences quoted at source. Backup format and track
   byte layout by file and line.
3. **Fix rule (Q3).** `git grep` for the provider/accuracy gates; read the rule and its record entries
   (`RECORD.md` on Forager's records branch, read-only). Apple's `CLLocation` documentation for what a fix carries.
   Threshold derivation stated as arithmetic from the Android figures, marked inferred.
4. **Background (Q4).** Apple's documentation pages for background location, each cited by URL; Kotlin/Native and
   Compose Multiplatform needs from JetBrains documentation. Mapping of the 15-second watches read from the Android
   code first.
5. **Order (Q5).** Derived from 1 to 4. Each step states what the simulator cannot show.

Web reads are bounded: single documentation pages, no bulk pulls, no sign-ups. Every claim is marked **read** (file and
line or URL), **computed** (script here), **inferred**, or **could not determine**. No coordinates are committed.

## Predictions (scored in the report)
- P1. `TrackRecordingViewModel` is over 800 lines and imports Android lifecycle/Hilt but little else Android-only;
  most of its logic is plain coroutines.
- P2. `ReturnWatch`, `ComputeReturnToStartUseCase` and `ReturnWalkingTime` import nothing Android-only beyond
  `javax.inject` and possibly `android.location.Location`.
- P3. The fix filter is a provider check (`"gps"` provider string) rather than an accuracy threshold, so it has no
  direct iOS equivalent; the Android record will hold accuracy figures for accepted and rejected fixes from which a
  threshold can be read, but the two populations will overlap.
- P4. The database version is 22 (21 migrations), with exported schema JSON in the repository.
- P5. Room's KMP support exists at the pinned Room version and supports iOS with the bundled SQLite driver, but needs
  KSP per target and non-Android `@Database` construction; DAOs with blocking (non-suspend) functions will need edits.
- P6. Track points are stored as rows, not a packed byte blob; "byte layout" will turn out to mean either a blob
  column or the backup file's layout.
- P7. Screen-off recording on iOS needs the `location` background mode plus `allowsBackgroundLocationUpdates = true`
  and works with When In Use authorisation if started in the foreground; no 15-second timer is guaranteed in the
  background, so the watches must be driven by location deliveries.
- P8. The simulator will be able to feed a GPX route with positions but not realistic accuracy values.
