#!/usr/bin/env bash
# The control of :shared:fetchForagerSchemas's consistency check (review S2, RECORD -272): shared/forager-schemas.pin must
# name forager.pin's commit, so the schemas the tests read are never another commit's than the code under test.
#
#   tools/shared-schemas-pin-control.sh <log-prefix>     (run from the repository root, after the real build)
#
# 1. The plant: forager-schemas.pin's commit set to 42bde72bae (an older Forager commit whose schema folder is the same
#    tree, c16a3d47, so tools/fetch-shared.sh alone would accept it). :shared:fetchForagerSchemas must fail with the
#    check's "REFUSED: forager-schemas.pin names commit ..." line, and no schemas fetch for the planted commit may happen.
# 2. The mutation: the same plant with the check removed from a copy of shared/build.gradle.kts (its `if (code != schemas)`
#    made `if (false)`). The task must then pass, fetching the planted commit, which shows the plant is caught by the check
#    and by nothing else. A mutation the edit cannot apply exactly once is a FAIL.
# Both files are restored on exit, whatever happens. Exits 0 only when both behave.
set -uo pipefail

prefix=${1:?usage: shared-schemas-pin-control.sh <log-prefix>}
pin=shared/forager-schemas.pin
build=shared/build.gradle.kts
planted=42bde72bae5e6f432d94302172d1fdd69f48a2cf
[ -f "$pin" ] && [ -f "$build" ] || { echo "FAIL: run from the repository root (no $pin or $build)"; exit 2; }
work=$(mktemp -d)
cp "$pin" "$work/pin" && cp "$build" "$work/build"
restore() { cp "$work/pin" "$pin"; cp "$work/build" "$build"; rm -rf "$work"; }
trap restore EXIT
real=$(sed -nE 's/^commit=([0-9a-f]{40})$/\1/p' shared/forager.pin)
[ -n "$real" ] && [ "$real" != "$planted" ] || { echo "FAIL: forager.pin's commit '$real' is missing or is the planted one"; exit 1; }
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

echo "== 1: forager-schemas.pin names $planted, forager.pin $real"
if plant "$pin" "commit=$real" "commit=$planted"; then
  ./gradlew --no-daemon --console=plain :shared:fetchForagerSchemas > "$prefix-1.log" 2>&1
  code=$?
  grep -E 'REFUSED|^OK: |^> Task :shared:fetchForagerSchemas' "$prefix-1.log" | cut -c1-300
  refused=$(grep -F "REFUSED: forager-schemas.pin names commit $planted, forager.pin $real" "$prefix-1.log" | head -n 1)
  fetched=$(grep -cF "at $planted" "$prefix-1.log" || true)
  if [ "$code" != 0 ] && [ -n "$refused" ] && [ "$fetched" = 0 ]; then
    echo "OK: the control: a schemas pin naming another commit was refused (Gradle exit $code) and nothing was fetched for it"
  else
    echo "FAIL: the control: a schemas pin naming another commit was not refused as it must be (exit $code; refusal ${refused:+present}${refused:-absent}; fetch lines for it: $fetched)"
    status=1
  fi
else
  echo "FAIL: the control could not be planted in $pin"; status=1
fi

echo "== 2: the same plant, the check removed from a copy of $build"
if plant "$build" "if (code != schemas) {" "if (false) {"; then
  ./gradlew --no-daemon --console=plain :shared:fetchForagerSchemas > "$prefix-2.log" 2>&1
  code=$?
  grep -E 'REFUSED|^OK: |^> Task :shared:fetchForagerSchemas' "$prefix-2.log" | cut -c1-300
  fetched=$(grep -cE "^OK: .* at $planted, tree " "$prefix-2.log" || true)
  if [ "$code" = 0 ] && [ "$fetched" -ge 1 ]; then
    echo "OK: the mutation: with the check removed, the mismatched schemas pin was accepted and fetched (exit 0), so the check is what refuses it"
  else
    echo "FAIL: the mutation did not behave (exit $code; fetch lines for $planted: $fetched)"
    status=1
  fi
else
  echo "FAIL: the mutation could not be planted in $build"; status=1
fi

[ "$status" = 0 ] && echo "OK: the schemas pin's consistency check refuses a mismatch, and only it does"
exit "$status"
