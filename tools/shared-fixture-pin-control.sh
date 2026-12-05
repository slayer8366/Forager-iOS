#!/usr/bin/env bash
# The controls of :shared:fetchForagerFixture's two checks (dispatch 2026-12-04-repositories-ios-build; RECORD -291):
# shared/forager-fixture.pin must name forager.pin's commit, and the fetched file's SHA-256 must be the pin's sha256=.
#
#   tools/shared-fixture-pin-control.sh <log-prefix> [<pin> <task>]     (run from the repository root, after the real build)
#
# <pin> and <task> default to shared/forager-fixture.pin and fetchForagerFixture; step 1's F (dispatch
# 2026-12-04-way-back-ios) runs the same two controls on shared/forager-replay.pin and fetchForagerReplay.
#
# 1. The fixture pin's commit set to 42bde72bae (an older Forager commit, without the fixture, never forager.pin's): the task must fail with the
#    check's "REFUSED: forager-fixture.pin names commit ..." line before any fetch for that commit.
# 2. The fixture pin's sha256 with its last hex digit changed: the task must fetch the pinned tree and then fail with the
#    "REFUSED: forager-emulator.db is SHA-256 ..." line.
# The pin file is restored on exit, whatever happens. Exits 0 only when both are refused as they must be.
set -uo pipefail

prefix=${1:?usage: shared-fixture-pin-control.sh <log-prefix> [<pin> <task>]}
pin=${2:-shared/forager-fixture.pin}
task=${3:-fetchForagerFixture}
pinname=$(basename "$pin")
[ -f "$pin" ] || { echo "FAIL: run from the repository root (no $pin)"; exit 2; }
work=$(mktemp -d)
cp "$pin" "$work/pin"
restore() { cp "$work/pin" "$pin"; rm -rf "$work"; }
trap restore EXIT
planted=42bde72bae5e6f432d94302172d1fdd69f48a2cf
real=$(sed -nE 's/^commit=([0-9a-f]{40})$/\1/p' "$pin")
sha=$(sed -nE 's/^sha256=([0-9a-f]{64})$/\1/p' "$pin")
file=$(sed -nE 's/^file=(.+)$/\1/p' "$pin")
[ -n "$real" ] && [ "$real" != "$planted" ] && [ -n "$sha" ] && [ -n "$file" ] || { echo "FAIL: $pin's commit '$real' or sha256 '$sha' is missing, or the commit is the planted one"; exit 1; }
last=${sha: -1}
if [ "$last" = 0 ]; then other=1; else other=0; fi
wrong="${sha%?}$other"
status=0

plant() {
  python3 -I -c '
import sys
path, old, new = sys.argv[1], sys.argv[2], sys.argv[3]
text = open(path, encoding="utf-8").read()
if text.count(old) != 1:
    print(f"the text to plant occurs {text.count(old)} times in {path}, not once")
    sys.exit(1)
open(path, "w", encoding="utf-8").write(text.replace(old, new))
' "$@"
}

run() {
  ./gradlew --no-daemon --console=plain ":shared:$task" > "$1" 2>&1
  code=$?
  grep -E "REFUSED|^OK: |^> Task :shared:$task" "$1" | cut -c1-300
}

echo "== 1: $pinname names $planted"
if plant "$pin" "commit=$real" "commit=$planted"; then
  run "$prefix-1.log"
  refused=$(grep -F "REFUSED: $pinname names commit $planted, forager.pin " "$prefix-1.log" | head -n 1)
  fetched=$(grep -cF "at $planted" "$prefix-1.log" || true)
  if [ "$code" != 0 ] && [ -n "$refused" ] && [ "$fetched" = 0 ]; then
    echo "OK: control 1: a fixture pin naming another commit was refused (Gradle exit $code) and nothing was fetched for it"
  else
    echo "FAIL: control 1 was not refused as it must be (exit $code; refusal ${refused:+present}${refused:-absent}; fetch lines: $fetched)"
    status=1
  fi
else
  echo "FAIL: control 1 could not be planted"; status=1
fi
cp "$work/pin" "$pin"

echo "== 2: $pinname's sha256 ends in $other, not $last"
if plant "$pin" "sha256=$sha" "sha256=$wrong"; then
  run "$prefix-2.log"
  refused=$(grep -F "REFUSED: $file is SHA-256 $sha, $pinname says $wrong" "$prefix-2.log" | head -n 1)
  if [ "$code" != 0 ] && [ -n "$refused" ]; then
    echo "OK: control 2: a fixture whose SHA-256 is not the pin's was refused (Gradle exit $code)"
  else
    echo "FAIL: control 2 was not refused as it must be (exit $code; refusal ${refused:+present}${refused:-absent})"
    status=1
  fi
else
  echo "FAIL: control 2 could not be planted"; status=1
fi

[ "$status" = 0 ] && echo "OK: $pinname's commit check and hash check each refuse their plant"
exit "$status"
