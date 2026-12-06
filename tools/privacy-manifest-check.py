#!/usr/bin/env python3
"""Checks the app's privacy manifest against the expected keys and against a scan of the app's binary.

RECORD -315, -318, -320, -322; docs/audits/2026-12-05-privacy-manifest-ios.md, sections 1 to 7. Standard library only.

    privacy-manifest-check.py --manifest PrivacyInfo.xcprivacy --nm NM.txt [--nm NM2.txt ...] --strings S.txt [...]

--nm files hold `nm` output of the app's code (executable and debug dylib); --strings files hold `strings -a` of the same.
Fails (exit 1) unless:
  1. the manifest is a property list whose top level is exactly NSPrivacyTracking false, NSPrivacyTrackingDomains [],
     NSPrivacyCollectedDataTypes [] and NSPrivacyAccessedAPITypes, which maps exactly the EXPECTED categories to exactly
     their reasons (no category twice, no other category, no other reason);
  2. every required-reason API category the binary references (Apple's lists, read 2026-12-05: undefined C functions in
     nm, Foundation constants and the NSUserDefaults class in nm, selectors as whole lines of strings) is declared.
Every finding is printed with the name that matched. Exit 2 on a usage or read error.
"""
import argparse
import plistlib
import re
import sys

EXPECTED = {
    "NSPrivacyAccessedAPICategoryFileTimestamp": ["C617.1"],
    "NSPrivacyAccessedAPICategorySystemBootTime": ["35F9.1"],
    "NSPrivacyAccessedAPICategoryUserDefaults": ["CA92.1"],
}

FT = "NSPrivacyAccessedAPICategoryFileTimestamp"
BT = "NSPrivacyAccessedAPICategorySystemBootTime"
DS = "NSPrivacyAccessedAPICategoryDiskSpace"
AK = "NSPrivacyAccessedAPICategoryActiveKeyboards"
UD = "NSPrivacyAccessedAPICategoryUserDefaults"

# Apple's NSPrivacyAccessedAPIType page (read 2026-12-05). C functions, as undefined symbols (any $-suffixed variant).
C_FUNCTIONS = {
    "_stat": [FT], "_fstat": [FT], "_fstatat": [FT], "_lstat": [FT],
    "_getattrlist": [FT, DS], "_getattrlistbulk": [FT], "_fgetattrlist": [FT, DS], "_getattrlistat": [FT, DS],
    "_statfs": [DS], "_statvfs": [DS], "_fstatfs": [DS], "_fstatvfs": [DS],
    "_mach_absolute_time": [BT],
}
# Foundation constants and classes, as symbols in nm (defined or not).
SYMBOLS = {
    "_NSURLContentModificationDateKey": [FT], "_NSURLCreationDateKey": [FT],
    "_NSFileCreationDate": [FT], "_NSFileModificationDate": [FT],
    "_NSURLVolumeAvailableCapacityKey": [DS], "_NSURLVolumeAvailableCapacityForImportantUsageKey": [DS],
    "_NSURLVolumeAvailableCapacityForOpportunisticUsageKey": [DS], "_NSURLVolumeTotalCapacityKey": [DS],
    "_NSFileSystemFreeSize": [DS], "_NSFileSystemSize": [DS],
    "_OBJC_CLASS_$_NSUserDefaults": [UD],
}
# Objective-C selectors and Swift property names, as whole lines of strings.
SELECTORS = {
    "systemUptime": [BT], "creationDate": [FT], "modificationDate": [FT], "fileModificationDate": [FT],
    "fileCreationDate": [FT], "activeInputModes": [AK], "standardUserDefaults": [UD],
}


def check_manifest(m):
    errors = []
    if not isinstance(m, dict):
        return ["the manifest's top level is not a dictionary"]
    want_keys = {"NSPrivacyTracking", "NSPrivacyTrackingDomains", "NSPrivacyCollectedDataTypes", "NSPrivacyAccessedAPITypes"}
    if set(m) != want_keys:
        errors.append(f"top-level keys are {sorted(m)}, expected {sorted(want_keys)}")
    if m.get("NSPrivacyTracking") is not False:
        errors.append(f"NSPrivacyTracking is {m.get('NSPrivacyTracking')!r}, expected false")
    if m.get("NSPrivacyTrackingDomains") != []:
        errors.append(f"NSPrivacyTrackingDomains is {m.get('NSPrivacyTrackingDomains')!r}, expected an empty array")
    if m.get("NSPrivacyCollectedDataTypes") != []:
        errors.append(f"NSPrivacyCollectedDataTypes is {m.get('NSPrivacyCollectedDataTypes')!r}, expected an empty array")
    declared = {}
    types = m.get("NSPrivacyAccessedAPITypes")
    if not isinstance(types, list):
        errors.append("NSPrivacyAccessedAPITypes is not an array")
        types = []
    for entry in types:
        if not isinstance(entry, dict) or set(entry) != {"NSPrivacyAccessedAPIType", "NSPrivacyAccessedAPITypeReasons"}:
            errors.append(f"an NSPrivacyAccessedAPITypes entry is not exactly a type and its reasons: {entry!r}")
            continue
        t, r = entry["NSPrivacyAccessedAPIType"], entry["NSPrivacyAccessedAPITypeReasons"]
        if t in declared:
            errors.append(f"{t} is declared twice")
        declared[t] = r
    for t, r in declared.items():
        if t not in EXPECTED:
            errors.append(f"{t} is declared, not expected")
        elif not isinstance(r, list) or sorted(r) != sorted(EXPECTED[t]) or len(set(r)) != len(r):
            errors.append(f"{t} has reasons {r!r}, expected {EXPECTED[t]}")
    for t in EXPECTED:
        if t not in declared:
            errors.append(f"{t} is expected, not declared")
    return errors, declared


def scan(nm_lines, strings_lines):
    found = {}  # category -> set of names
    undefined = set()
    symbols = set()
    for line in nm_lines:
        parts = line.split()
        if not parts:
            continue
        name = parts[-1]
        symbols.add(name)
        if len(parts) >= 2 and parts[-2] == "U":
            undefined.add(re.sub(r"\$.*$", "", name))
    for name, cats in C_FUNCTIONS.items():
        if name in undefined:
            for c in cats:
                found.setdefault(c, set()).add(name + " (undefined)")
    for name, cats in SYMBOLS.items():
        if name in symbols:
            for c in cats:
                found.setdefault(c, set()).add(name)
    words = set(s.strip() for s in strings_lines)
    for name, cats in SELECTORS.items():
        if name in words:
            for c in cats:
                found.setdefault(c, set()).add(name + " (string)")
    return found


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--manifest", required=True)
    ap.add_argument("--nm", action="append", default=[])
    ap.add_argument("--strings", action="append", default=[])
    a = ap.parse_args()
    if not a.nm or not a.strings:
        print("REFUSED: give at least one --nm and one --strings file")
        return 2
    try:
        with open(a.manifest, "rb") as f:
            m = plistlib.load(f)
        nm_lines = [l for p in a.nm for l in open(p, encoding="utf-8", errors="replace")]
        strings_lines = [l for p in a.strings for l in open(p, encoding="utf-8", errors="replace")]
    except Exception as e:  # noqa: BLE001 - any read error is a refusal
        print(f"REFUSED: cannot read the inputs: {e}")
        return 2
    if len(nm_lines) < 1000:
        print(f"REFUSED: only {len(nm_lines)} nm lines; not the app's code")
        return 2
    result = check_manifest(m)
    if isinstance(result, list):
        errors, declared = result, {}
    else:
        errors, declared = result
    found = scan(nm_lines, strings_lines)
    for c in sorted(found):
        print(f"binary references {c}: {', '.join(sorted(found[c]))}")
    for c in sorted(set(EXPECTED) - set(found)):
        print(f"declared, not found in the binary (recorded, not gating): {c}")
    for c in sorted(found):
        if c not in declared:
            errors.append(f"the binary references {c} ({', '.join(sorted(found[c]))}) and the manifest does not declare it")
    print(f"declared: {', '.join(f'{t} {declared[t]}' for t in sorted(declared)) or 'nothing'}")
    if errors:
        for e in errors:
            print(f"FAIL: {e}")
        return 1
    print("OK: the manifest has the expected keys and declares every required-reason category the binary references")
    return 0


if __name__ == "__main__":
    sys.exit(main())
