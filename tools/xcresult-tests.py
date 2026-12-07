#!/usr/bin/env python3
# Plant (RECORD -343): a comment only, so app.yml runs on this push and brouter.yml and shared.yml do not.
"""Gates an XCUITest run by name (dispatch 2026-12-05-map-frame-ios; RECORD -313).

    xcresult-tests.py <tests.json>[,<tests.json>...] <Suite/testName>...

Each <tests.json> is `xcrun xcresulttool get test-results tests --path <bundle>`'s output; several bundles (a light and a
dark pass) are read as one run, and a test skipped in one pass must have passed in another. Every test case found is printed
with its result. Exit 0 only if every named test ran and passed and no test case anywhere failed or was skipped; a test
that silently did not run fails the gate as surely as one that failed. Exit 2 if the file cannot be read.
Standard library only.
"""
import json
import sys


def cases(node, suite=None):
    kind = node.get("nodeType")
    name = node.get("name", "")
    if kind == "Test Suite":
        suite = name
    if kind == "Test Case":
        ident = node.get("nodeIdentifier") or f"{suite}/{name}"
        yield ident.replace("()", ""), node.get("result", "unknown")
    for child in node.get("children", []) or []:
        yield from cases(child, suite)


def main(argv):
    if len(argv) < 2:
        print("usage: xcresult-tests.py <tests.json> <Suite/testName>...", file=sys.stderr)
        return 2
    found = {}
    for path in argv[1].split(","):
        try:
            with open(path) as f:
                data = json.load(f)
        except (OSError, ValueError) as e:
            print(f"FAILED: cannot read {path}: {e}", file=sys.stderr)
            return 2
        for top in data.get("testNodes", []):
            for ident, result in cases(top):
                # A pass in one bundle stands over a skip in another; a failure anywhere stands.
                if found.get(ident) == "Failed" or (result == "Skipped" and ident in found):
                    continue
                found[ident] = result
    for ident in sorted(found):
        print(f"{found[ident]:>10}  {ident}")
    counts = {}
    for result in found.values():
        counts[result] = counts.get(result, 0) + 1
    print("counts: " + ", ".join(f"{k} {v}" for k, v in sorted(counts.items())) + f"; total {len(found)}")
    fail = False
    for want in argv[2:]:
        if want not in found:
            print(f"FAIL: {want} did not run")
            fail = True
        elif found[want] != "Passed":
            print(f"FAIL: {want}: {found[want]}")
            fail = True
    for ident, result in found.items():
        if result != "Passed" and ident not in argv[2:]:
            print(f"FAIL: {ident}: {result}")
            fail = True
    if not fail:
        print(f"OK: all {len(argv) - 2} named tests ran and passed, and nothing else failed")
    return 1 if fail else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
