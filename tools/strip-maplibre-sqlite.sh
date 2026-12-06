#!/usr/bin/env bash
# Removes MapLibre Native's own SQLite from the app's static framework (RECORD -273), so the app holds one SQLite: from
# RECORD -322 (the owner: "Switch to iOS's SQLite", superseding -273's "One SQLite: androidx's"), iOS's own libsqlite3, from
# which the app's link binds every sqlite3 name Room's native driver and MapLibre Native's other members leave undefined.
# Run by app/build.gradle.kts after every framework link task, on the framework's binary (a static archive whose members
# keep their library's object names).
#
#   tools/strip-maplibre-sqlite.sh <framework-binary>
#
# MapLibre Native FFI 0.202610.0's libmaplibre-native-c.a carries SQLite 3.45.3 as its member sqlite3.c.o. Refused, with
# nothing changed, unless: the archive has exactly one member named sqlite3.c.o and it carries MapLibre's SQLite source id,
# and the archive carries no other SQLite: no member named sqlite3.o (androidx's bundled SQLite, the app's until RECORD
# -322) and no androidx source id. After the removal it checks that the member list is the old one less that one entry,
# that neither source id is left, and that no member defines any _sqlite3_ symbol (nm: code or data, T D S B C) other than
# the Kotlin cinterop bridges of androidx.sqlite's sqlite-framework (named _sqlite3_..._wrapperN, which call SQLite, not
# implement it; 285 of them, app.yml run 47599712960), and
# prints the archive's SHA-256 before and after and the removed member's. No GNU-only flags (macOS).
set -euo pipefail

bin=${1:?usage: strip-maplibre-sqlite.sh <framework-binary>}
maplibre_id='2024-04-15 13:34:05 8653b758870e6ef0c98d46b3ace27849054af85da891eb121e9aaa537f1e8355'
androidx_id='2025-06-06 14:52:32 b77dc5e0f596d2140d9ac682b2893ff65d3a4140aa86067a3efebe29dc914c95'
refuse() { echo "REFUSED: strip-maplibre-sqlite: $*" >&2; exit 1; }
[ -f "$bin" ] || refuse "no file $bin"
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
sum() { shasum -a 256 "$1" | cut -c1-64; }

ar t "$bin" > "$work/before.txt" || refuse "$bin is not an archive ar can read"
n=$(grep -cx 'sqlite3.c.o' "$work/before.txt" || true)
[ "$n" = 1 ] || refuse "$bin has $n members named sqlite3.c.o, not 1"
a=$(grep -cx 'sqlite3.o' "$work/before.txt" || true)
[ "$a" = 0 ] || refuse "$bin has $a members named sqlite3.o (androidx's bundled SQLite); the app runs iOS's SQLite (RECORD -322)"
(cd "$work" && ar x "$bin" sqlite3.c.o)
grep -qF "$maplibre_id" <(strings -a "$work/sqlite3.c.o") || refuse "its sqlite3.c.o does not carry MapLibre Native's SQLite source id"
if grep -qF "$androidx_id" <(strings -a "$bin"); then refuse "$bin carries androidx's bundled SQLite's source id; the app runs iOS's SQLite (RECORD -322)"; fi
before=$(sum "$bin")
removed=$(sum "$work/sqlite3.c.o")
ar d "$bin" sqlite3.c.o
ranlib "$bin" 2> "$work/ranlib.err" || { cat "$work/ranlib.err" >&2; refuse "ranlib failed on $bin after the removal"; }
ar t "$bin" > "$work/after.txt"
grep -vx 'sqlite3.c.o' "$work/before.txt" | grep -v '^__\.SYMDEF' > "$work/want.txt" || true
grep -v '^__\.SYMDEF' "$work/after.txt" > "$work/got.txt" || true
cmp -s "$work/want.txt" "$work/got.txt" || refuse "after the removal the member list is not the old one less sqlite3.c.o ($(wc -l < "$work/want.txt" | tr -d ' ') wanted, $(wc -l < "$work/got.txt" | tr -d ' ') present)"
if grep -qF "$maplibre_id" <(strings -a "$bin"); then refuse "MapLibre Native's SQLite source id is still in $bin"; fi
if grep -qF "$androidx_id" <(strings -a "$bin"); then refuse "androidx's SQLite source id is in $bin"; fi
nm "$bin" 2>/dev/null | grep -E ' [TDSBC] _sqlite3_' | grep -vE ' _sqlite3_[A-Za-z0-9_]*_wrapper[0-9]+$' > "$work/defined.txt" || true
[ -s "$work/defined.txt" ] && refuse "after the removal $(wc -l < "$work/defined.txt" | tr -d ' ') _sqlite3_ symbols are still defined in $bin (first: $(head -1 "$work/defined.txt"))"
echo "OK: strip-maplibre-sqlite: removed MapLibre Native's SQLite 3.45.3 (member sqlite3.c.o, sha256 $removed) from $bin; members $(grep -cv '^__\.SYMDEF' "$work/before.txt") to $(grep -cv '^__\.SYMDEF' "$work/after.txt"), every other member kept; archive sha256 $before before, $(sum "$bin") after; no member defines a _sqlite3_ symbol, so every sqlite3 name is left for iOS's libsqlite3 (RECORD -322)"
