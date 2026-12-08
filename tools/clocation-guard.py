#!/usr/bin/env python3
"""Fails if the app's own iOS code builds a CLLocation (RECORD -337; the review's S2, RECORD -345).

    tools/clocation-guard.py <source folder>...
    tools/clocation-guard.py --self-test

Why: the adapter stores `CLLocation.ellipsoidalAltitude` (CoreLocationReading.kt), and no Apple initializer sets it. A
CLLocation built by the app reads `ellipsoidalAltitude` 0.0 even with a valid vertical accuracy (shown on the simulator,
docs/audits/2026-12-06-ellipsoid-height-ios.md, section 6), so the adapter would store 0.0 as a real height, silently. Only
Core Location's own fixes may reach the adapter. A future need to build one (a last-known cache, a replay) is a decision to
bring to the planner, not a reason to widen this guard.

What counts: in any .kt file under the folders, outside comments, a call of the initializer `CLLocation(` (which also
matches a subclass's supertype call, `: CLLocation(`) or `CLLocation.alloc`. `CLLocationManager(`, `CLLocationCoordinate2DMake(`
and other longer names do not match. Comment lines (starting `//`, `*` or `/*`) and the rest of a line after `//` are
skipped, so KDoc may name the rule.

--self-test: the check on made-up files in a temporary folder, each control expected to fail and each clean case to pass;
exits 1 if any verdict is not the expected one. Exit codes: 0 pass, 1 fail, 2 usage. Standard library only.
"""
import os
import re
import sys
import tempfile

BUILD = re.compile(r"\bCLLocation\s*(\(|\.\s*alloc\b)")


def code_part(line):
    stripped = line.lstrip()
    if stripped.startswith(("//", "*", "/*")):
        return ""
    return line.split("//", 1)[0]


def scan(folders, out=print):
    hits, files = [], 0
    for folder in folders:
        if not os.path.isdir(folder):
            out(f"FAIL: {folder} is not a folder")
            return False
        for root, _, names in os.walk(folder):
            for name in sorted(names):
                if not name.endswith(".kt"):
                    continue
                files += 1
                path = os.path.join(root, name)
                with open(path, encoding="utf-8") as f:
                    for n, line in enumerate(f, 1):
                        if BUILD.search(code_part(line)):
                            hits.append(f"{path}:{n}: {line.strip()}")
    out(f"{files} .kt files read under {', '.join(folders)}")
    if files == 0:
        out("FAIL: no .kt file read: the guard would pass on nothing")
        return False
    for hit in hits:
        out(f"FAIL: the app builds a CLLocation (its ellipsoidalAltitude would read 0.0): {hit}")
    if not hits:
        out("OK: no CLLocation is built in the app's code")
    return not hits


def self_test():
    cases = [
        ("clean: manager, coordinate, a type and KDoc naming the rule", True,
         "val m = CLLocationManager()\nval c = CLLocationCoordinate2DMake(0.0, 0.0)\nfun f(l: CLLocation): CLLocation? = l\n"
         "/** never call CLLocation(...) here */\n// CLLocation( in a comment\nval x = 1 // CLLocation(\n"),
        ("control: the initializer", False, "val l = CLLocation(latitude = 0.0, longitude = 0.0)\n"),
        ("control: the initializer with a space", False, "val l = CLLocation (latitude = 0.0, longitude = 0.0)\n"),
        ("control: a subclass", False, "class L : CLLocation(coordinate = c, altitude = 0.0) {}\n"),
        ("control: alloc", False, "val l = CLLocation.alloc()\n"),
    ]
    bad = 0
    for label, expect, text in cases:
        with tempfile.TemporaryDirectory() as d:
            with open(os.path.join(d, "Sample.kt"), "w", encoding="utf-8") as f:
                f.write(text)
            got = scan([d], out=lambda _: None)
        ok = got == expect
        bad += not ok
        print(f"{'OK' if ok else 'WRONG'}: {label}: verdict {'pass' if got else 'fail'}, expected {'pass' if expect else 'fail'}")
    with tempfile.TemporaryDirectory() as d:
        got = scan([d], out=lambda _: None)
        bad += got
        print(f"{'WRONG' if got else 'OK'}: control: an empty folder: verdict {'pass' if got else 'fail'}, expected fail")
    return bad == 0


def main(argv):
    if argv == ["--self-test"]:
        return 0 if self_test() else 1
    if not argv or any(a.startswith("-") for a in argv):
        print(__doc__)
        return 2
    return 0 if scan(argv) else 1


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
