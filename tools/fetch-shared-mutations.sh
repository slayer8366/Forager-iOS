#!/usr/bin/env bash
# Shows that the controls of tools/fetch-shared.sh can fail (dispatch 2026-12-01-shared-second-piece-ios, S2 and S4): each
# mutation below removes one check from a copy of the fetch script, and the controls, run against that copy, must turn
# red at the control named for it. The review found two checks whose removal left every control green.
#
#   tools/fetch-shared-mutations.sh <pin-file> <workdir>
#
# Each mutation is an exact text edit that must apply exactly once, and the copy must then differ from the real script
# by the lines printed, or the mutation is FAIL (a mutation that did not apply cannot be read as a control that bit).
# The copies are made from the real script on each run, never restored from git. Exits 1 unless every mutation applied
# and turned its control red.
set -uo pipefail

pin=${1:?usage: fetch-shared-mutations.sh <pin-file> <workdir>}
work=${2:?usage: fetch-shared-mutations.sh <pin-file> <workdir>}
here=$(cd "$(dirname "$0")" && pwd)
pin=$(cd "$(dirname "$pin")" && pwd)/$(basename "$pin")
rm -rf "$work"
mkdir -p "$work"
status=0

# mutate <name> <control> <old> <new>: the copy in $work/control-<control>/ with <old> replaced by <new>.
mutate() {
  local name=$1 control=$2 old=$3 new=$4 dir="$work/control-$2" code bad
  mkdir -p "$dir"
  cp "$here/fetch-shared.sh" "$here/fetch-shared-controls.sh" "$dir/"
  if ! python3 -I - "$dir/fetch-shared.sh" "$old" "$new" <<'EOF'
import sys
path, old, new = sys.argv[1], sys.argv[2], sys.argv[3]
text = open(path, encoding="utf-8").read()
n = text.count(old)
if n != 1:
    print(f"the text to change occurs {n} times, not once")
    sys.exit(1)
open(path, "w", encoding="utf-8").write(text.replace(old, new))
EOF
  then
    echo "FAIL: mutation '$name' did not apply"
    status=1
    return
  fi
  echo "== mutation '$name' (control $control must fail); the copy differs from the script by:"
  diff "$here/fetch-shared.sh" "$dir/fetch-shared.sh"
  bash "$dir/fetch-shared-controls.sh" "$pin" "$dir/controls" > "$dir/controls.out" 2>&1
  code=$?
  bad=$(awk -v c="== control $control:" 'index($0, c) == 1 { f = 1; next } /^== control / { f = 0 } f && /^FAIL: the control/' \
    "$dir/controls.out")
  grep -E '^(OK|FAIL): the control' "$dir/controls.out" | sed 's/^/  /'
  if [ "$code" != 0 ] && [ -n "$bad" ]; then
    echo "OK: mutation '$name' turned the controls red (exit $code) at control $control: $bad"
  else
    echo "FAIL: mutation '$name' left control $control green (controls exit $code)"
    status=1
  fi
}

mutate "stamp check removed" 4 \
  '[ -z "$dotgit" ] && [ "$found" = "$tree" ] && [ "$had" = "$want_stamp" ]' \
  '[ -z "$dotgit" ] && [ "$found" = "$tree" ]'
mutate "commit check removed" 5 \
  '[ "$got" = "$commit" ] || refuse "fetched commit $got from $repository, pinned $commit"' \
  ':'
mutate "present-folder .git check removed" 6 \
  '  dotgit=$(git_path "$dest")
  if [ -z "$dotgit" ]' \
  '  dotgit=""
  if [ -z "$dotgit" ]'

if [ "$status" = 0 ]; then
  echo "OK: each of the 3 mutations turned its control red"
else
  echo "FAIL: the mutations of the fetch script"
fi
exit $status
