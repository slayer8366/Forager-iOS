#!/usr/bin/env bash
# Fetches Forager's Android test file of each android_class in the mapping file, at the commit in the pin file, for
# tools/android-test-names.py (dispatch 2026-12-01-shared-second-piece-ios, S5). The files are in the same commit as the
# pinned shared/ folder, outside it.
#
#   tools/fetch-android-tests.sh <pin-file> <map.tsv> <dest>
#
# A class a.b.C is looked for at app/src/test/java/a/b/C.kt, then app/src/test/kotlin/a/b/C.kt; a class at neither is
# FAILED. Each file is written to <dest>/<class>.kt, and <dest>/commit holds the commit. The fetch is refused unless the
# fetched commit is the pinned one. <dest> is emptied first. Every failure exits 1 with a FAILED or REFUSED line.
set -euo pipefail

pin=${1:?usage: fetch-android-tests.sh <pin-file> <map.tsv> <dest>}
map=${2:?usage: fetch-android-tests.sh <pin-file> <map.tsv> <dest>}
dest=${3:?usage: fetch-android-tests.sh <pin-file> <map.tsv> <dest>}

fail() { echo "FAILED: $*" >&2; exit 1; }
refuse() { echo "REFUSED: $*" >&2; exit 1; }
[ -f "$pin" ] || fail "no pin file $pin"
[ -f "$map" ] || fail "no map $map"
value() {
  local lines
  lines=$(grep -E "^$1=" "$pin" || true)
  [ "$(printf '%s\n' "$lines" | grep -c .)" = 1 ] || fail "the pin file $pin must have exactly one '$1=' line"
  printf '%s' "${lines#*=}"
}
repository=$(value repository)
commit=$(value commit)
printf '%s' "$commit" | grep -qE '^[0-9a-f]{40}$' || fail "commit '$commit' in $pin is not 40 lowercase hex characters"

classes=$(grep -vE '^(#|[[:space:]]*$)' "$map" | cut -f1 | sort -u)
[ -n "$classes" ] || fail "the map $map names no android_class"

g() { git -c core.autocrlf=false -c credential.helper= -c advice.detachedHead=false "$@"; }
rm -rf "$dest"
mkdir -p "$dest"
g init --quiet "$dest/repo"
g -C "$dest/repo" fetch --quiet --depth 1 --filter=blob:none --no-tags "$repository" "$commit" \
  || fail "git could not fetch commit $commit from $repository"
got=$(g -C "$dest/repo" rev-parse 'FETCH_HEAD^{commit}')
[ "$got" = "$commit" ] || refuse "fetched commit $got from $repository, pinned $commit"

for cls in $classes; do
  rel=$(printf '%s' "$cls" | tr . /).kt
  found=""
  for root in app/src/test/java app/src/test/kotlin; do
    if g -C "$dest/repo" cat-file -e "FETCH_HEAD:$root/$rel" 2>/dev/null; then found="$root/$rel"; break; fi
  done
  [ -n "$found" ] || fail "the android_class $cls has no file at app/src/test/java/$rel or app/src/test/kotlin/$rel in $repository at $commit"
  g -C "$dest/repo" show "FETCH_HEAD:$found" > "$dest/$cls.kt"
  echo "fetched $found (blob $(g -C "$dest/repo" rev-parse "FETCH_HEAD:$found")) for $cls"
done
printf '%s\n' "$commit" > "$dest/commit"
rm -rf "$dest/repo"
echo "OK: the Android test files of $(printf '%s\n' "$classes" | wc -l | tr -d ' ') mapped classes fetched from $repository at $commit"
