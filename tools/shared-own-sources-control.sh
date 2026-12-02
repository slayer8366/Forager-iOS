#!/usr/bin/env bash
# The control of :shared:checkOwnSources (dispatch 2026-12-01-shared-second-piece-ios, S3): a valid Kotlin file is put in
# this repository's own shared/src/commonMain/kotlin, where the Kotlin plugin would compile it beside the fetched code,
# and :shared:compileKotlinJvm must then fail with the check's REFUSED line naming it, without the compile task running.
# The file is valid Kotlin, so a red build here cannot be a compile error. It is removed on exit, whatever happens.
#
#   tools/shared-own-sources-control.sh <log>     (run from the repository root, after the real build)
set -uo pipefail

log=${1:?usage: shared-own-sources-control.sh <log>}
planted=shared/src/commonMain/kotlin/com/zynergylabs/forager/app/domain/PlantedByControl.kt
[ -d shared/src ] || { echo "FAIL: run from the repository root (no shared/src here)"; exit 2; }
[ ! -e "$planted" ] || { echo "FAIL: $planted already exists; not overwritten"; exit 1; }
cleanup() { rm -f "$planted"; rmdir -p "$(dirname "$planted")" 2>/dev/null || true; }
trap cleanup EXIT
mkdir -p "$(dirname "$planted")"
printf 'package com.zynergylabs.forager.app.domain\n\nval plantedByControl: Int = 1\n' > "$planted"

./gradlew --no-daemon --console=plain :shared:compileKotlinJvm > "$log" 2>&1
code=$?
grep -E '^(OK|REFUSED|FAILED)|REFUSED: |^> Task :shared:(checkOwnSources|fetchForagerShared|compileKotlinJvm)' "$log" | cut -c1-400
refused=$(grep -E 'REFUSED: [0-9]+ file\(s\) under shared/src outside the test source sets' "$log" | grep -F "src/commonMain/kotlin/com/zynergylabs/forager/app/domain/PlantedByControl.kt" | head -n 1)
compiled=$(grep -cE '^> Task :shared:compileKotlinJvm$' "$log" || true)
if [ "$code" != 0 ] && [ -n "$refused" ] && [ "$compiled" = 0 ]; then
  echo "OK: the control: a file in this repository's shared/src/commonMain was refused (Gradle exit $code) and :shared:compileKotlinJvm did not run"
  exit 0
fi
echo "FAIL: the control: a file in this repository's shared/src/commonMain was not refused as it must be (Gradle exit $code; refusal line: ${refused:+present}${refused:-absent}; compile task ran: $compiled)"
exit 1
