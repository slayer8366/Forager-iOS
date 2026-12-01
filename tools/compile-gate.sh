#!/usr/bin/env bash
# Fails unless a Gradle log (run with --console=plain) has no compile-error line and shows each named task run in it
# (dispatch 2026-12-01-shared-first-piece-ios, step 2: "no e: line"). A task ran only if its header is printed with no
# outcome after it: UP-TO-DATE, SKIPPED, NO-SOURCE or FROM-CACHE mean it did not compile here.
#
#   tools/compile-gate.sh <log> <task>...
set -uo pipefail

log=${1:?usage: compile-gate.sh <log> <task>...}
shift
[ "$#" -gt 0 ] || { echo "usage: compile-gate.sh <log> <task>..."; exit 2; }
[ -f "$log" ] || { echo "FAIL: no log $log"; exit 1; }
status=0
errors=$(grep -cE '^e: ' "$log" || true)
echo "lines matching '^e: ': $errors"
grep -E '^e: ' "$log" | head -n 20
[ "$errors" = 0 ] || status=1
for task in "$@"; do
  header=$(grep -E "^> Task ${task}( |$)" "$log" | tail -n 1)
  if [ -z "$header" ]; then
    echo "FAIL: no header for $task in $log"
    status=1
  elif [ "$header" != "> Task $task" ]; then
    echo "FAIL: $task did not run here: '$header'"
    status=1
  else
    echo "$header"
  fi
done
if [ "$status" = 0 ]; then
  echo "OK: 0 lines match '^e: ', and these tasks ran: $*"
else
  echo "FAIL: the compile gate on $log"
fi
exit $status
