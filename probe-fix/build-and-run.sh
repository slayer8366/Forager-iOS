#!/usr/bin/env bash
# Probe A: builds the app with swiftc, runs it on a fresh simulator, feeds a made-up walk through `simctl location`,
# sends the app to the background, and prints every fix it logged. Every command is echoed (set -x) so the log is the
# exact record. Usage: probe-fix/build-and-run.sh <out-dir>
set -euo pipefail
out=${1:?usage: build-and-run.sh <out-dir>}
mkdir -p "$out"
here=$(cd "$(dirname "$0")" && pwd)
BUNDLE=com.zynergylabs.forager.probefix
FG_SECONDS=${FG_SECONDS:-30}
BG_SECONDS=${BG_SECONDS:-45}
set -x

xcodebuild -version
xcrun simctl help location 2>&1 | tee "$out/simctl-help-location.txt" || true

# The app: one Swift file, an Info.plist, ad-hoc signed.
app="$out/ProbeFix.app"
rm -rf "$app"; mkdir -p "$app"
cp "$here/Info.plist" "$app/Info.plist"
xcrun -sdk iphonesimulator swiftc -parse-as-library -O -target arm64-apple-ios17.0-simulator \
  -o "$app/ProbeFix" "$here/main.swift"
codesign --force --sign - --timestamp=none "$app"
plutil -p "$app/Info.plist"

# A fresh iPhone on the newest iOS runtime installed.
runtime=$(xcrun simctl list runtimes -j | python3 -c '
import json,sys
rs=[r for r in json.load(sys.stdin)["runtimes"] if r["platform"]=="iOS" and r["isAvailable"]]
rs.sort(key=lambda r:[int(x) for x in r["version"].split(".")])
print(rs[-1]["identifier"])')
devtype=$(xcrun simctl list devicetypes -j | python3 -c '
import json,sys
ts=[t["identifier"] for t in json.load(sys.stdin)["devicetypes"] if t["name"].startswith("iPhone 16") or t["name"].startswith("iPhone 17")]
print(sorted(ts)[0])')
udid=$(xcrun simctl create probe-fix "$devtype" "$runtime")
echo "device $udid ($devtype, $runtime)" | tee "$out/device.txt"
xcrun simctl bootstatus "$udid" -b

xcrun simctl install "$udid" "$app"
xcrun simctl privacy "$udid" grant location-always "$BUNDLE" || echo "privacy grant location-always refused"
# A starting point (a public place: the south-west corner of the Great Lawn in Central Park, New York).
xcrun simctl location "$udid" set 40.7800,-73.9680

# The device's log for the app's lines, beside the file the app writes.
xcrun simctl spawn "$udid" log stream --style compact --predicate 'eventMessage CONTAINS "PROBEFIX"' > "$out/device-log.txt" 2>&1 &
logpid=$!

xcrun simctl launch "$udid" "$BUNDLE"
sleep 5
# A made-up walk round the Great Lawn at 1.4 m/s, one fix a second (waypoints in the repository, prose gives them in words).
xcrun simctl location "$udid" start --speed=1.4 --interval=1 \
  40.7800,-73.9680 40.7825,-73.9660 40.7835,-73.9640 40.7815,-73.9625 40.7795,-73.9650 40.7800,-73.9680
date -u +"%Y-%m-%dT%H:%M:%S.%3NZ" 2>/dev/null || date -u
sleep "$FG_SECONDS"

# To the background: open Settings over the app.
echo "BACKGROUND at $(python3 -c 'import time;print(f"{time.time():.3f}")')"
xcrun simctl launch "$udid" com.apple.Preferences
sleep "$BG_SECONDS"
echo "END at $(python3 -c 'import time;print(f"{time.time():.3f}")')"

xcrun simctl location "$udid" clear || true
kill "$logpid" || true
container=$(xcrun simctl get_app_container "$udid" "$BUNDLE" data)
cp "$container/Documents/fixes.tsv" "$out/fixes.tsv"
set +x
echo "== fixes.tsv"
cat "$out/fixes.tsv"
