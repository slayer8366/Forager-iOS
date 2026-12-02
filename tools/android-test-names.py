#!/usr/bin/env python3
"""Fails unless every Android class and test name in the mapping file is in Forager's Android test file of that class,
and every @Test in those files is in the map (dispatch 2026-12-01-shared-second-piece-ios, S5).

    tools/android-test-names.py <map.tsv> <android-dir>

<android-dir> is what tools/fetch-android-tests.sh writes: <class>.kt for each android_class, and a file `commit`.
For each class: its file must exist, declare its package and its class; every @Test annotation in it must be followed by
a function whose name is read (backticked or plain), and the count of names read must equal the count of @Test
annotations, so a test the pattern cannot read fails instead of passing unseen. Then the map's android_test names of
that class must be exactly the names read. Names only: test bodies are not compared. Exit 1 on any failure, 2 on a usage
error; every line is printed before the exit.
"""
import pathlib
import re
import sys

TEST_ANNOTATION = re.compile(r"@Test\b(?!\w)")
TEST_FUN = re.compile(
    r"@Test\b(?:\([^)]*\))?(?:\s+|//[^\n]*|/\*.*?\*/|@[\w.]+(?:\([^)]*\))?)*"
    r"(?:(?:public|internal|override|suspend|open)\s+)*fun\s+(?:`([^`]+)`|(\w+))",
    re.S,
)


def main(argv):
    if len(argv) != 2:
        print("usage: android-test-names.py <map.tsv> <android-dir>")
        return 2
    map_path, root = pathlib.Path(argv[0]), pathlib.Path(argv[1])
    commit_file = root / "commit"
    commit = commit_file.read_text(encoding="utf-8").strip() if commit_file.is_file() else "an unknown commit"

    by_class = {}
    for n, line in enumerate(map_path.read_text(encoding="utf-8").splitlines(), 1):
        if not line.strip() or line.startswith("#"):
            continue
        cols = line.split("\t")
        if len(cols) != 4 or not all(cols):
            print(f"FAIL: {map_path}:{n} does not have four non-empty tab-separated columns")
            return 1
        by_class.setdefault(cols[0], []).append((n, cols[1]))
    if not by_class:
        print(f"FAIL: {map_path} has no rows")
        return 1

    problems = []
    total = 0
    for cls in sorted(by_class):
        src = root / f"{cls}.kt"
        if not src.is_file():
            problems.append(f"{cls}: no Android test file {src} (Forager at {commit})")
            continue
        text = src.read_text(encoding="utf-8")
        package, _, simple = cls.rpartition(".")
        if not re.search(rf"^package\s+{re.escape(package)}\s*$", text, re.M):
            problems.append(f"{cls}: {src} does not declare package {package}")
        if not re.search(rf"\bclass\s+{re.escape(simple)}\b", text):
            problems.append(f"{cls}: {src} does not declare class {simple}")
        annotations = len(TEST_ANNOTATION.findall(text))
        names = [a or b for a, b in TEST_FUN.findall(text)]
        if len(names) != annotations:
            problems.append(f"{cls}: {annotations} @Test annotations in {src}, but {len(names)} test names read")
        if len(set(names)) != len(names):
            problems.append(f"{cls}: a test name occurs twice in {src}")
        mapped = [name for _, name in by_class[cls]]
        for n, name in by_class[cls]:
            ok = name in names
            print(f"{cls} / {name}: {'an @Test in' if ok else 'NOT an @Test in'} Forager's file at {commit}")
            if not ok:
                problems.append(f"{map_path}:{n}: {cls} / {name} is not an @Test in Forager's file at {commit}")
        for name in names:
            if name not in mapped:
                problems.append(f"{cls} / {name}: an @Test in Forager's file at {commit}, not in {map_path}")
        if len(set(mapped)) != len(mapped):
            problems.append(f"{cls}: a name occurs twice in {map_path}")
        total += len(mapped)

    if problems:
        for p in problems:
            print(f"FAIL: {p}")
        return 1
    print(f"OK: the map's {total} Android names in {len(by_class)} classes are exactly the @Test names of those classes "
          f"in Forager at {commit}")
    return 0


sys.exit(main(sys.argv[1:]))
