# The port map, all four slices: the planner's summary

Forager `pre-main` at `f29db48`, read from a fixed export. Written by the planner on 2026-11-28 under
RECORD -216 and -217. The four slice files beside this one hold the rows; this file adds nothing they do
not say, except the combined totals, which the planner computed.

## Combined totals (computed by the planner from the four tables)

900 rows for 900 Kotlin files, matched by path with none missing and none extra.

| Class | Meaning | domain | platform | ui availability, log | ui map, rest | All |
|---|---|---|---|---|---|---|
| S0 | shared as it is | 204 | 27 | 69 | 41 | 341 |
| S1 | shared after named replacements | 73 | 75 | 26 | 18 | 192 |
| IF | logic shared, platform part behind an interface | 5 | 15 | 4 | 27 | 51 |
| IOS | rewritten for iOS | 0 | 27 | 0 | 8 | 35 |
| UI | Compose interface | 0 | 1 | 149 | 82 | 232 |
| NO | not ported (the camera, RECORD -153) | 6 | 18 | 25 | 0 | 49 |
| | | 288 | 163 | 273 | 176 | 900 |

Of the 232 UI files the researchers class 149 as using only what Compose Multiplatform has and 83 as
naming at least one Android-only piece (45 and 37 in the two `ui` slices, 1 in `platform`). That split
rests on package names and on the researchers' memory of Compose Multiplatform. Nothing was compiled.

## What the classes do and do not say

- A class is one researcher's reading of one file. 323 rows across the slices are marked as classed from
  imports and a scan, not from a full read.
- S0 means no blocking import and no JVM-only call found. It does not mean the file compiles in a common
  source set: an S0 file that uses an S1 type moves only after that type does. No compile was run.
- The four researchers applied the classes with rules of their own where the brief was silent (each file's
  "decided beyond scope"). The two that differ most: `domain` classed platform interfaces as S0;
  `ui-map-rest` classed a ViewModel blocked only by `androidx.lifecycle` as S1.

## Blockers, as the slices rank them (files; a file can appear under several)

| Blocker | domain | platform | ui availability, log | ui map, rest |
|---|---|---|---|---|
| `java.time` | 29 | see file | 30 | see file |
| `java.io` | 21 | 46 | see file | see file |
| `android.util.Log` | 0 | 35 | 24 | 40 |
| `android.content` (mostly `Context`) | 0 | 51 | 17 (`LocalContext`) | 20 |
| `org.maplibre.android` | 0 | see file | see file | 35 |
| JVM-only calls with no import (`Math`, `String.format`, `synchronized`, `System`) | 22 | see file | see file | 17 |

The project's own logging interface, `domain/ErrorLog.kt:25`, already exists; 99 files outside `domain`
call Android's `Log` directly.

## Corrections to the plan (`docs/plans/2026-11-12-app-port-plan.md`), each from a slice file

- 900 Kotlin files, not 892; `ui` 449, not 441.
- 21 migrations and schema version 24, not 19 migrations.
- The plan's blocker counts are by import line. Calls that need no import block files it does not count.
- The plan's B2 counts are for the whole app. Inside `domain`: 40 files import `java.util`, `java.io` or
  `java.nio`, and 27 import `java.time`. Logging blocks no `domain` file.
- The camera is not a clean cut along files: `ui/log/CameraArrangement.kt` holds a type 21 map files import.
- No directory outside `domain` is a leaf, and inside `domain` only `raw/` and `referencetrails/` are.
  Moving code "directory by directory" is not available; the unit of movement is the file or the type.

## Tests (each slice's count of the test files in its own packages)

| | domain | platform | ui availability, log | ui map, rest |
|---|---|---|---|---|
| Test files | 191 | 182 | 499 | 181 |
| Need Robolectric or an Android class | 6 | 121 | 411 | 82 |
| Plain JVM | 173 and 12 helpers | 61 | 88 | 99 |

Nearly all plain JVM tests use JUnit 4, so none runs as a common test until it moves to `kotlin.test`.

## Decisions the slices raise for the owner (questions only; none is answered here)

Safety and data:
1. How the safety alerts treat an iPhone's location fix. Android acts only on GPS fixes, by a rule that
   rests on tracks from one Android phone.
2. Whether a backup made on Android restores on iOS and the reverse. If yes, the backup format, the track
   byte layout and all 21 migrations become a contract between the two apps.
3. Where an iOS backup goes, and whether the Android ruling that platform backup stays off carries to iCloud.
4. Alerts through silent mode on iOS (needs an Apple entitlement, unverified), or accept and tell the user.
5. Wake-up alerts: iOS cannot wake the app at a set time; a notification scheduled ahead has its text
   fixed when scheduled.
6. Scheduled backup on iOS, with or without the folder picker and the notification prompt.

Interface, for the designer's phase:
7. What replaces Android's Back on each surface, and whether double-Back-to-exit is dropped.
8. What replaces toasts.
9. Material Expressive on iOS, or iPhone conventions.
10. The bundled Noto Sans font, or the system font.
11. Which app opens directions and iNaturalist links.
12. What the background-run prompt asks for on iPhone.

Scope and keys:
13. Which photo features ship without the camera.
14. Whether sharing a track as GPX is in the first release.
15. The same routing app key as Android, or its own.

The planner's questions (40 across the four files: 12, 9, 11 and 8) are in each file's part 6.
