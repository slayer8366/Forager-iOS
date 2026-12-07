#!/usr/bin/env bash
# The selected Xcode and the iOS simulator the gates rely on, checked before any build (RECORD -355; docs/audits/
# 2026-12-07-ci-trim-ios.md, part 5). Run after a job's `xcode-select -s`.
#
#     tools/ios-sim-check.sh <xcode-version> [--gradle-device]
#     tools/ios-sim-check.sh --after
#
# Fails unless `xcodebuild -version` names Xcode <xcode-version> and `xcrun simctl list runtimes` lists an available iOS
# 26.2 runtime (com.apple.CoreSimulator.SimRuntime.iOS-26-2), the one app-bundle and app-ui create their simulators from.
# With --gradle-device (a job whose Gradle runs iosSimulatorArm64Test): RECORD -356 (the planner: the tests stay on iOS
# 26.2). The Kotlin Gradle plugin, when no device is set, takes the first device under the first "-- iOS ... --" section of
# `xcrun simctl list devices available` (XcodeDefaultTestDevicesValueSource, read from kotlin-gradle-plugin 2.4.21): on the
# macos-26 image that is iPhone 17 Pro on iOS 26.2, on macos-15 a device on iOS 18.5. So the build takes its device from
# IOS_TEST_SIMULATOR (app/, shared/ and brouter/build.gradle.kts), and this finds the image's own iPhone 17 Pro on iOS 26.2,
# fails if there is none, and writes its UDID to $GITHUB_ENV as IOS_TEST_SIMULATOR. The plugin's default is printed beside
# it, recorded. With --after (recorded, never failing): that device's state and runtime, and when its data last changed, so
# the log shows the tests ran on it. Prints the runner's macOS and the runtimes. Exit 1 on any failure.
set -u
if [ "${1:-}" = "--after" ]; then
  udid="${IOS_TEST_SIMULATOR:-}"
  [ -n "$udid" ] || { echo "Recorded: IOS_TEST_SIMULATOR is not set"; exit 0; }
  xcrun simctl list devices | awk -v u="$udid" '/^-- / { sec = $0 } index($0, u) { print "Recorded: " sec " " $0 }'
  d="$HOME/Library/Developer/CoreSimulator/Devices/$udid/data"
  newest=$(find "$d" -type f -mmin -180 2>/dev/null | head -n 2000 | xargs stat -f '%m %N' 2>/dev/null | sort -n | tail -n 1)
  echo "Recorded: the newest file under the device's data in the last 3 hours: ${newest:-none} (now $(date +%s))"
  exit 0
fi
want="${1:?usage: ios-sim-check.sh <xcode-version> [--gradle-device] | --after}"
fail=0
echo "Recorded: macOS $(sw_vers -productVersion) ($(sw_vers -buildVersion)), $(uname -m), ImageOS=${ImageOS:-?} ImageVersion=${ImageVersion:-?}"
first=$(xcodebuild -version | head -n 1)
echo "xcodebuild -version: $first ($(xcodebuild -version | sed -n 2p)) at $(xcode-select -p)"
if [ "$first" = "Xcode $want" ]; then echo "OK: Xcode $want is selected"; else echo "FAIL: Xcode $want is not the one selected ($first)"; fail=1; fi
runtimes=$(xcrun simctl list runtimes)
printf '%s\n' "$runtimes"
if printf '%s\n' "$runtimes" | grep -E '^iOS 26\.2 ' | grep -q 'com.apple.CoreSimulator.SimRuntime.iOS-26-2'; then
  echo "OK: an iOS 26.2 simulator runtime is available"
else
  echo "FAIL: no available iOS 26.2 simulator runtime (com.apple.CoreSimulator.SimRuntime.iOS-26-2)"; fail=1
fi
if [ "${2:-}" = "--gradle-device" ]; then
  devices=$(xcrun simctl list devices available)
  pick=$(printf '%s\n' "$devices" | awk '
    /^-- / { sec = $0; next }
    sec ~ /^-- iOS / && match($0, /[0-9A-F]{8}(-[0-9A-F]{4}){3}-[0-9A-F]{12}/) { print sec " | " $0; exit }')
  echo "Recorded: the device the Kotlin Gradle plugin would take with none set: ${pick:-none}"
  udid=$(printf '%s\n' "$devices" | awk '
    /^-- / { sec = $0; next }
    sec == "-- iOS 26.2 --" && $0 ~ /^ +iPhone 17 Pro \(/ {
      if (match($0, /[0-9A-F]{8}(-[0-9A-F]{4}){3}-[0-9A-F]{12}/)) { print substr($0, RSTART, RLENGTH); exit } }')
  if [ -n "$udid" ]; then
    echo "OK: the simulator tests run on iPhone 17 Pro, iOS 26.2, $udid (IOS_TEST_SIMULATOR)"
    [ -n "${GITHUB_ENV:-}" ] && echo "IOS_TEST_SIMULATOR=$udid" >> "$GITHUB_ENV"
  else
    echo "FAIL: no available iPhone 17 Pro on iOS 26.2, so the simulator tests have no iOS 26.2 device"; fail=1
  fi
fi
exit "$fail"
