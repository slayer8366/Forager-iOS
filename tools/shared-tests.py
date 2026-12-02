#!/usr/bin/env python3
"""Checks that the shared module's tests ran on the JVM and on the iOS simulator with the same results, and that they
are the tests the mapping file pairs with Forager's Android tests (dispatch 2026-12-01-shared-first-piece-ios; the
sharing proposal, part 6 items 8 and 9).

    tools/shared-tests.py <map.tsv> <jvm-results-dir> <ios-results-dir> [--android-source <file>]...

The map has one row per test: android_class, android_test, class_here, test_here, tab-separated; lines starting with #
are comments. Fails (exit 1) unless the map has at least one row; every row's test_here is a test case in its class's
JUnit XML in both folders (the target suffix the Kotlin Gradle plugin adds to each name, such as "[jvm]", removed);
it passed in both (since dispatch 2026-12-01-shared-second-piece-ios, S6: the same failure or the same skip on both sides
is a FAIL line, not agreement); and no test case in a mapped class's XML is missing from the map. With --android-source
(Forager's Android test file, read locally; in CI, tools/android-test-names.py checks the map's Android names per class
against the files at the pinned commit), the backticked @Test names in the files given must be exactly the map's
android_test column.
Exit 2 on a usage error. Every line is printed before the exit.
"""
import pathlib
import re
import sys
import xml.etree.ElementTree as ET

TARGET = re.compile(r"\[[A-Za-z0-9]+\]$")


def outcome(case):
    if case.find("skipped") is not None:
        return "skipped"
    if case.find("failure") is not None or case.find("error") is not None:
        return "failed"
    return "passed"


def cases_of(results, cls):
    path = results / f"TEST-{cls}.xml"
    if not path.is_file():
        return None, path
    # The Kotlin Gradle plugin suffixes each test case's name with its target, "[jvm]" or "[iosSimulatorArm64]".
    return {TARGET.sub("", c.get("name", "")): outcome(c) for c in ET.parse(path).getroot().findall("testcase")}, path


def main(argv):
    android_sources = []
    args = []
    i = 0
    while i < len(argv):
        if argv[i] == "--android-source":
            if i + 1 >= len(argv):
                print("usage: shared-tests.py <map.tsv> <jvm-results-dir> <ios-results-dir> [--android-source <file>]...")
                return 2
            android_sources.append(pathlib.Path(argv[i + 1]))
            i += 2
        else:
            args.append(argv[i])
            i += 1
    if len(args) != 3:
        print("usage: shared-tests.py <map.tsv> <jvm-results-dir> <ios-results-dir> [--android-source <file>]...")
        return 2
    map_path, jvm, ios = pathlib.Path(args[0]), pathlib.Path(args[1]), pathlib.Path(args[2])

    rows = []
    for n, line in enumerate(map_path.read_text(encoding="utf-8").splitlines(), 1):
        if not line.strip() or line.startswith("#"):
            continue
        cols = line.split("\t")
        if len(cols) != 4 or not all(cols):
            print(f"FAIL: {map_path}:{n} does not have four non-empty tab-separated columns")
            return 1
        rows.append(cols)
    if not rows:
        print(f"FAIL: {map_path} has no rows")
        return 1

    problems = []
    tally = {"jvm": {}, "ios": {}}
    found = {}
    for label, results in (("jvm", jvm), ("ios", ios)):
        for cls in sorted({r[2] for r in rows}):
            cases, path = cases_of(results, cls)
            if cases is None:
                problems.append(f"{cls}: no {path}")
                cases = {}
            found[(label, cls)] = cases
    for android_class, android_test, cls, test in rows:
        got = {}
        for label in ("jvm", "ios"):
            got[label] = found[(label, cls)].get(test, "missing")
            tally[label][got[label]] = tally[label].get(got[label], 0) + 1
        passed = got["jvm"] == "passed" and got["ios"] == "passed"
        print(f"{android_class} / {android_test} -> {cls} / {test}: JVM {got['jvm']}, iOS simulator {got['ios']}"
              f"{'' if passed else '  <- not passed on both sides'}")
        if not passed:
            problems.append(f"{cls} / {test}: JVM {got['jvm']}, iOS simulator {got['ios']}; both must have passed")
    mapped = {(r[2], r[3]) for r in rows}
    for (label, cls), cases in sorted(found.items()):
        for name in sorted(cases):
            if (cls, name) not in mapped:
                problems.append(f"{cls} / {name}: in the {label} results, not in {map_path}")

    if android_sources:
        names = set()
        for src in android_sources:
            text = src.read_text(encoding="utf-8")
            names |= set(re.findall(r"@Test\s+fun\s+`([^`]+)`", text))
        wanted = {r[1] for r in rows}
        if names != wanted:
            problems.append(f"the Android sources' @Test names differ from the map: only in the sources "
                            f"{sorted(names - wanted)}, only in the map {sorted(wanted - names)}")
        else:
            print(f"the map's {len(wanted)} Android names are exactly the @Test names in "
                  + ", ".join(str(s) for s in android_sources))

    if problems:
        for p in problems:
            print(f"FAIL: {p}")
        return 1

    def fmt(t):
        return ", ".join(f"{v} {k}" for k, v in sorted(t.items()))
    print(f"OK: the {len(rows)} mapped tests ran and passed on the JVM and on the iOS simulator "
          f"(JVM: {fmt(tally['jvm'])}; iOS simulator: {fmt(tally['ios'])})")
    return 0


sys.exit(main(sys.argv[1:]))
