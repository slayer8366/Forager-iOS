#!/usr/bin/env bash
# The selected Xcode and the iOS simulator the gates rely on, checked before any build (RECORD -355; docs/audits/
# 2026-12-07-ci-trim-ios.md, part 5). Run after a job's `xcode-select -s`.
#
#     tools/ios-sim-check.sh <xcode-version> [--gradle-default]
#
# Fails unless `xcodebuild -version` names Xcode <xcode-version> and `xcrun simctl list runtimes` lists an available iOS
# 26.2 runtime (com.apple.CoreSimulator.SimRuntime.iOS-26-2), the one app-bundle and app-ui create their simulators from.
# With --gradle-default (a job whose Gradle runs iosSimulatorArm64Test on the device the Kotlin Gradle plugin picks): the
# plugin, when no device is set, takes the first device listed under the first "-- iOS ... --" section of
# `xcrun simctl list devices available` (XcodeDefaultTestDevicesValueSource, read from kotlin-gradle-plugin 2.4.21); this
# fails unless that section is iOS 26.2, as on the macos-26 image, so the tests cannot move to another iOS without a red.
# Prints the runner's macOS, the runtimes and the device it expects Gradle to take. Exit 1 on any failure.
set -u
want="${1:?usage: ios-sim-check.sh <xcode-version> [--gradle-default]}"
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
if [ "${2:-}" = "--gradle-default" ]; then
  pick=$(xcrun simctl list devices available | awk '
    /^-- / { sec = $0; next }
    sec ~ /^-- iOS / && match($0, /[0-9A-F]{8}(-[0-9A-F]{4}){3}-[0-9A-F]{12}/) { print sec " | " $0; exit }')
  echo "The device the Kotlin Gradle plugin takes by default: ${pick:-none}"
  case "$pick" in
    "-- iOS 26.2 --"*) echo "OK: Gradle's default simulator device is on iOS 26.2" ;;
    *) echo "FAIL: Gradle's default simulator device is not on iOS 26.2, so the simulator tests would run on another iOS"; fail=1 ;;
  esac
fi
exit "$fail"
