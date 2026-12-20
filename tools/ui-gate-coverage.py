#!/usr/bin/env python3
"""Every UI test a pass runs is named in its gate (the review of 2026-12-14, S4; again after offline maps P4).

    ui-gate-coverage.py <workflow.yml> <UI test folder>
    ui-gate-coverage.py --control-class <workflow.yml> <UI test folder>

Reads the workflow's text: each xcodebuild that writes a result bundle (-resultBundlePath) with its -only-testing and
-skip-testing selections; each `xcresulttool get test-results tests --path <bundle> > <json>`; each gate,
`tools/xcresult-tests.py <json>[,<json>...] <Suite/test>...`. Reads the Swift test classes in the folder: a class whose
superclass is XCTestCase or a test-case class of the folder, and its `func test...()` methods with no parameters (in the
class or in an extension of it). For each gate, the tests its bundles' passes run (all tests of the folder's test classes
minus what -skip-testing names, or only what -only-testing names) must all be among the gate's names. Prints each one
missing, by gate, and exits 1 if any is; exits 0 otherwise. Names the gate lists that no pass runs are printed, not
failed (xcresult-tests.py fails those at run time). Standard library only.

--control-class prints "<Class> <file>": the first test-case class (by name) that some pass feeding a gate runs whole (named
whole by -only-testing, or, in a pass with no -only-testing, not skipped whole), and the file that declares it. A test
method planted there is run by that pass, so the check must refuse it: the CI step's control plants there. With no such
class it prints a refusal to stderr and exits 1, so the control can never be planted where no pass looks and pass quietly
(app-retap plant B, app 50584430539: planted into JournalUITests, which that plant's passes did not run).
"""
import os
import re
import sys

PREFIX = "ForagerAppUITests/"


def logical_lines(text):
    """The workflow's lines with backslash continuations joined."""
    out, cur = [], ""
    for raw in text.split("\n"):
        line = raw.rstrip()
        if line.endswith("\\"):
            cur += line[:-1] + " "
        else:
            out.append(cur + line)
            cur = ""
    if cur:
        out.append(cur)
    return out


def passes(text):
    """{bundle path: (only, skip)}, each a set of "Class" or "Class/method"."""
    found = {}
    for line in logical_lines(text):
        if "xcodebuild" not in line:
            continue
        m = re.search(r"-resultBundlePath\s+(\S+)", line)
        if not m:
            continue
        only = {a[len(PREFIX):] if a.startswith(PREFIX) else a for a in re.findall(r"-only-testing:(\S+)", line)}
        skip = {a[len(PREFIX):] if a.startswith(PREFIX) else a for a in re.findall(r"-skip-testing:(\S+)", line)}
        found[m.group(1)] = (only, skip)
    return found


def bundles_of_json(text):
    found = {}
    for line in logical_lines(text):
        m = re.search(r"xcresulttool get test-results tests --path\s+(\S+)\s*>\s*(\S+)", line)
        if m:
            found[m.group(2)] = m.group(1)
    return found


def gates(text):
    """[(json paths, names)] for each xcresult-tests.py call."""
    out = []
    for line in logical_lines(text):
        m = re.search(r"tools/xcresult-tests\.py\s+(\S+)((?:\s+[A-Za-z0-9_]+/[A-Za-z0-9_]+)*)", line)
        if m:
            out.append((m.group(1).split(","), set(m.group(2).split())))
    return out


def test_methods(folder):
    """{class: set of test method names} for the folder's test-case classes."""
    supers, methods = {}, {}
    for name in sorted(os.listdir(folder)):
        if not name.endswith(".swift"):
            continue
        with open(os.path.join(folder, name)) as f:
            current = None
            for line in f:
                m = re.match(r"(?:(?:final|public|open|internal|private|fileprivate)\s+)*class\s+(\w+)\s*:\s*(\w+)", line)
                if m:
                    current = m.group(1)
                    supers[current] = m.group(2)
                    continue
                m = re.match(r"(?:(?:public|private|fileprivate)\s+)?extension\s+(\w+)", line)
                if m:
                    current = m.group(1)
                    continue
                if re.match(r"(?:(?:final|public|private|fileprivate)\s+)*(?:struct|enum|protocol)\s+\w+", line):
                    current = None
                    continue
                m = re.match(r"    (?:override\s+)?func\s+(test\w*)\s*\(\s*\)", line)
                if m and current:
                    methods.setdefault(current, set()).add(m.group(1))

    def is_case(c, seen=()):
        s = supers.get(c)
        if s is None or c in seen:
            return False
        return s == "XCTestCase" or is_case(s, seen + (c,))

    return {c: ms for c, ms in methods.items() if is_case(c) and ms}


def class_files(folder):
    """{class: the file (its name in [folder]) that declares it}."""
    files = {}
    for name in sorted(os.listdir(folder)):
        if not name.endswith(".swift"):
            continue
        with open(os.path.join(folder, name)) as f:
            for line in f:
                m = re.match(r"(?:(?:final|public|open|internal|private|fileprivate)\s+)*class\s+(\w+)\s*:\s*(\w+)", line)
                if m:
                    files.setdefault(m.group(1), name)
    return files


def control_class(text, folder):
    """(class, file) for the control: the first test-case class some gated pass runs whole, or None."""
    methods = test_methods(folder)
    files = class_files(folder)
    by_bundle = passes(text)
    json_bundle = bundles_of_json(text)
    whole = set()
    for jsons, _ in gates(text):
        for j in jsons:
            b = json_bundle.get(j)
            if b not in by_bundle:
                continue
            only, skip = by_bundle[b]
            if only:
                whole |= {o for o in only if "/" not in o and o in methods}
            else:
                whole |= {c for c in methods if c not in skip}
    for c in sorted(whole):
        if c in files:
            return c, files[c]
    return None


def runs(only, skip, methods):
    if only:
        sel = set()
        for o in only:
            if "/" in o:
                sel.add(o)
            else:
                sel |= {o + "/" + m for m in methods.get(o, ())}
        return sel
    every = {c + "/" + m for c, ms in methods.items() for m in ms}
    return {t for t in every if t not in skip and t.split("/")[0] not in skip}


def missing(text, folder):
    """[(gate's first json, "Class/test")] for each test a pass runs that its gate does not name."""
    methods = test_methods(folder)
    by_bundle = passes(text)
    json_bundle = bundles_of_json(text)
    out = []
    for jsons, names in gates(text):
        ran = set()
        for j in jsons:
            b = json_bundle.get(j)
            if b in by_bundle:
                ran |= runs(*by_bundle[b], methods)
        out += [(jsons[0], t) for t in sorted(ran - names)]
    return out


def main(argv):
    if argv and argv[0] == "--control-class":
        if len(argv) != 3:
            print("usage: ui-gate-coverage.py --control-class <workflow.yml> <UI test folder>", file=sys.stderr)
            return 2
        with open(argv[1]) as f:
            picked = control_class(f.read(), argv[2])
        if picked is None:
            print("REFUSED: the control class is run by no pass: no gated pass runs any UI test class whole, so a planted "
                  "method would be required by no gate", file=sys.stderr)
            return 1
        print("%s %s" % picked)
        return 0
    if len(argv) != 2:
        print("usage: ui-gate-coverage.py <workflow.yml> <UI test folder>", file=sys.stderr)
        return 2
    with open(argv[0]) as f:
        text = f.read()
    methods = test_methods(argv[1])
    print("UI test classes read: %d, test methods: %d" % (len(methods), sum(len(m) for m in methods.values())))
    for jsons, names in gates(text):
        print("gate on %s: %d names" % (",".join(jsons), len(names)))
    gone = missing(text, argv[1])
    for gate, t in gone:
        print("MISSING from the gate on %s: %s" % (gate, t))
    every = {c + "/" + m for c, ms in methods.items() for m in ms}
    for jsons, names in gates(text):
        for n in sorted(names - every):
            print("note: the gate on %s names %s, which no test class here has" % (jsons[0], n))
    if gone:
        print("FAILED: %d UI test(s) a pass runs are not named in its gate" % len(gone))
        return 1
    print("OK: every UI test a pass runs is named in its gate")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
