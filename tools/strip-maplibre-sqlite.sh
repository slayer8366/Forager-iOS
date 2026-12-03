#!/usr/bin/env bash
# Removes MapLibre Native's own SQLite from the app's static framework, so Room and MapLibre both use androidx's bundled
# SQLite 3.50.1 (RECORD -273, the owner: "One SQLite: androidx's (Recommended)"). Run by app/build.gradle.kts after every
# framework link task, on the framework's binary (a static archive whose members keep their library's object names).
#
#   tools/strip-maplibre-sqlite.sh <framework-binary>
#
# MapLibre Native FFI 0.202610.0's libmaplibre-native-c.a carries SQLite 3.45.3 as its member sqlite3.c.o, under the same
# _sqlite3_* names as androidx.sqlite 2.7.1's (member sqlite3.o, 3.50.1). Every SQLite function MapLibre's other members
# call is one androidx's defines (read from both libraries; docs/audits/2026-12-03-shared-database-ios.md, section 7).
# Refused, with nothing changed, unless: the archive has exactly one member named sqlite3.c.o, that member carries
# MapLibre's SQLite source id, and exactly one member named sqlite3.o carries androidx's. After the removal it checks that
# the member list is the old one less that one entry, that no member carries MapLibre's source id, and prints the
# archive's SHA-256 before and after and the removed member's. No GNU-only flags (macOS).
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
[ "$a" = 1 ] || refuse "$bin has $a members named sqlite3.o (androidx's bundled SQLite), not 1"
(cd "$work" && ar x "$bin" sqlite3.c.o sqlite3.o)
grep -qF "$maplibre_id" <(strings -a "$work/sqlite3.c.o") || refuse "its sqlite3.c.o does not carry MapLibre Native's SQLite source id"
grep -qF "$androidx_id" <(strings -a "$work/sqlite3.o") || refuse "its sqlite3.o does not carry androidx's SQLite source id"
before=$(sum "$bin")
removed=$(sum "$work/sqlite3.c.o")
ar d "$bin" sqlite3.c.o
ranlib "$bin" 2> "$work/ranlib.err" || { cat "$work/ranlib.err" >&2; refuse "ranlib failed on $bin after the removal"; }
ar t "$bin" > "$work/after.txt"
grep -vx 'sqlite3.c.o' "$work/before.txt" | grep -v '^__\.SYMDEF' > "$work/want.txt" || true
grep -v '^__\.SYMDEF' "$work/after.txt" > "$work/got.txt" || true
cmp -s "$work/want.txt" "$work/got.txt" || refuse "after the removal the member list is not the old one less sqlite3.c.o ($(wc -l < "$work/want.txt" | tr -d ' ') wanted, $(wc -l < "$work/got.txt" | tr -d ' ') present)"
if grep -qF "$maplibre_id" <(strings -a "$bin"); then refuse "MapLibre Native's SQLite source id is still in $bin"; fi
grep -qF "$androidx_id" <(strings -a "$bin") || refuse "androidx's SQLite source id is no longer in $bin"
echo "OK: strip-maplibre-sqlite: removed MapLibre Native's SQLite 3.45.3 (member sqlite3.c.o, sha256 $removed) from $bin; members $(grep -cv '^__\.SYMDEF' "$work/before.txt") to $(grep -cv '^__\.SYMDEF' "$work/after.txt"), every other member kept; archive sha256 $before before, $(sum "$bin") after; androidx's SQLite 3.50.1 (sqlite3.o) is the one left"
