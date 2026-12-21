#!/usr/bin/env python3
"""Self-test for tools/ui-gate-coverage.py on a made-up workflow and made-up Swift test classes, standard library only.
Runs on Linux (app.yml's png-region job). Usage: python3 tools/ui-gate-coverage-test.py. One line per case; exit 1 if any
case fails.

The check: every UI test method a pass runs is named in the gate that reads that pass's result bundle (the review of
2026-12-14, S4, again after offline maps P4: tests a pass ran but the gate did not name could be deleted unnoticed).
"""
import importlib.util
import os
import sys
import tempfile

HERE = os.path.dirname(os.path.abspath(__file__))
TOOL = os.path.join(HERE, "ui-gate-coverage.py")
_spec = importlib.util.spec_from_file_location("ui_gate_coverage", TOOL)
cov = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(cov)

WORKFLOW = """
jobs:
  ui:
    steps:
      - name: light
        run: |
          xcodebuild -project P -scheme S -destination "id=$UDID" -resultBundlePath build/ui/light.xcresult \\
            -skip-testing:ForagerAppUITests/BTests/testDark \\
            -skip-testing:ForagerAppUITests/OtherJobTests \\
            -parallel-testing-enabled NO test-without-building 2>&1 | tee build/ui/test.log
      - name: dark
        run: |
          xcodebuild -project P -scheme S -resultBundlePath build/ui/dark.xcresult \\
            -only-testing:ForagerAppUITests/BTests/testDark \\
            test-without-building
      - name: gate
        run: |
          xcrun xcresulttool get test-results tests --path build/ui/light.xcresult > build/ui/light.json
          xcrun xcresulttool get test-results tests --path build/ui/dark.xcresult > build/ui/dark.json
          python3 -I tools/xcresult-tests.py build/ui/light.json,build/ui/dark.json \\
            ATests/testOne \\
            ATests/testTwo \\
            BTests/testDark \\
            BTests/testLight
  other:
    steps:
      - name: pass
        run: |
          xcodebuild -project P -resultBundlePath build/o/p.xcresult \\
            -only-testing:ForagerAppUITests/OtherJobTests \\
            test-without-building
      - name: gate
        run: |
          xcrun xcresulttool get test-results tests --path build/o/p.xcresult > build/o/p.json
          python3 -I tools/xcresult-tests.py build/o/p.json \\
            OtherJobTests/testOnly
"""

SWIFT = {
    "Base.swift": "import XCTest\n\nclass BaseCase: XCTestCase {\n    func helper() {}\n}\n",
    "A.swift": ("import XCTest\n\nfinal class ATests: BaseCase {\n    func testOne() {\n    }\n\n"
                "    func testTwo() throws {\n    }\n\n    private func testLikeHelper(_ x: Int) {}\n}\n"),
    "B.swift": ("import XCTest\n\nfinal class BTests: XCTestCase {\n    func testLight() {}\n    func testDark() {}\n}\n"
                "\n/// Not a test case: its methods are not tests.\nstruct Fixture {\n    func testNotATest() {}\n}\n"),
    "Other.swift": "import XCTest\n\nfinal class OtherJobTests: XCTestCase {\n    func testOnly() {}\n}\n",
}

failures = 0


def case(name, ok, detail=""):
    global failures
    print(("PASS " if ok else "FAIL ") + name + ("" if ok else ": " + detail))
    if not ok:
        failures += 1


def tree(extra=None):
    d = tempfile.mkdtemp()
    files = dict(SWIFT)
    for k, v in (extra or {}).items():
        files[k] = files.get(k, "") + v
    for k, v in files.items():
        with open(os.path.join(d, k), "w") as f:
            f.write(v)
    return d


# The test methods, per test-case class (subclasses of a test case in the folder count; a struct's do not).
methods = cov.test_methods(tree())
case("test methods per class", methods == {"ATests": {"testOne", "testTwo"}, "BTests": {"testLight", "testDark"},
                                          "OtherJobTests": {"testOnly"}}, repr(methods))

# The workflow as written above: every test a pass runs is named in its gate.
gates = cov.gates(WORKFLOW)
case("two gates found", len(gates) == 2, repr(gates))
missing = cov.missing(WORKFLOW, tree())
case("nothing missing", missing == [], repr(missing))

# A test method added to a class the light pass runs, not named in the gate: missing, by gate.
missing = cov.missing(WORKFLOW, tree({"A.swift": "\nextension ATests {\n    func testPlantedUnlisted() {}\n}\n"}))
case("a planted unlisted method in an extension is missing", [m[1] for m in missing] == ["ATests/testPlantedUnlisted"],
     repr(missing))
planted = SWIFT["B.swift"].replace("    func testDark() {}\n", "    func testDark() {}\n    func testPlanted() {}\n")
d = tree()
with open(os.path.join(d, "B.swift"), "w") as f:
    f.write(planted)
missing = cov.missing(WORKFLOW, d)
case("a planted unlisted method in a class is missing", [m[1] for m in missing] == ["BTests/testPlanted"], repr(missing))

# A method the light pass skips and the dark pass does not run is run by no pass: not missing.
wf = WORKFLOW.replace("            -only-testing:ForagerAppUITests/BTests/testDark \\\n",
                      "            -only-testing:ForagerAppUITests/BTests/testLight \\\n")
wf = wf.replace("            BTests/testDark \\\n", "")
missing = cov.missing(wf, tree())
case("a test no pass runs is not required", missing == [], repr(missing))

# A class the light pass skips but another job's pass runs: required in that job's gate only.
wf = WORKFLOW.replace("            OtherJobTests/testOnly\n", "            OtherJobTests/testGone\n")
missing = cov.missing(wf, tree())
case("a method missing from the other job's gate", [m[1] for m in missing] == ["OtherJobTests/testOnly"], repr(missing))

# The command line: exit 1 and the missing names printed on a planted tree; exit 0 on the clean one.
wfile = os.path.join(tempfile.mkdtemp(), "w.yml")
with open(wfile, "w") as f:
    f.write(WORKFLOW)
case("main exits 0 when nothing is missing", cov.main([wfile, tree()]) == 0)
case("main exits 1 when a method is missing",
     cov.main([wfile, tree({"A.swift": "\nextension ATests {\n    func testPlantedUnlisted() {}\n}\n"})]) == 1)

# The control's class (app-retap plant B, app 50584430539: the step planted into JournalUITests, which no pass of that plant
# ran, so the check rightly passed the planted copy and the control looked quiet): taken from what the passes run.
RESTRICTED = """
jobs:
  ui:
    steps:
      - name: light
        run: |
          xcodebuild -project P -resultBundlePath build/ui/light.xcresult \\
            -only-testing:ForagerAppUITests/ETests \\
            -only-testing:ForagerAppUITests/CTests \\
            -only-testing:ForagerAppUITests/DTests \\
            test-without-building
      - name: dark
        run: |
          xcodebuild -project P -resultBundlePath build/ui/dark.xcresult \\
            -only-testing:ForagerAppUITests/JournalUITests/testOne \\
            test-without-building
      - name: gate
        run: |
          xcrun xcresulttool get test-results tests --path build/ui/light.xcresult > build/ui/light.json
          xcrun xcresulttool get test-results tests --path build/ui/dark.xcresult > build/ui/dark.json
          python3 -I tools/xcresult-tests.py build/ui/light.json,build/ui/dark.json \\
            CTests/testC \\
            DTests/testD \\
            ETests/testE \\
            JournalUITests/testOne
"""
RESTRICTED_SWIFT = {
    "Journal.swift": "import XCTest\n\nfinal class JournalUITests: XCTestCase {\n    func testOne() {}\n    func testTwo() {}\n}\n",
    "C.swift": "import XCTest\n\nfinal class CTests: XCTestCase {\n    func testC() {}\n}\n",
    "D.swift": "import XCTest\n\nfinal class DTests: XCTestCase {\n    func testD() {}\n}\n",
    "E.swift": "import XCTest\n\nfinal class ETests: XCTestCase {\n    func testE() {}\n}\n",
}


def restricted_tree():
    d = tempfile.mkdtemp()
    for k, v in RESTRICTED_SWIFT.items():
        with open(os.path.join(d, k), "w") as f:
            f.write(v)
    return d


d = restricted_tree()
picked = cov.control_class(RESTRICTED, d)
case("the control class is one a pass runs whole (only-testing of three classes, none Journal)", picked == ("CTests", "C.swift"),
     repr(picked))
with open(os.path.join(d, picked[1]), "a") as f:
    f.write("\nextension %s {\n    func testPlantedUnlistedControl() {}\n}\n" % picked[0])
missing = cov.missing(RESTRICTED, d)
case("a method planted in the control class is missing", [m[1] for m in missing] == ["CTests/testPlantedUnlistedControl"],
     repr(missing))
d = restricted_tree()
with open(os.path.join(d, "Journal.swift"), "a") as f:
    f.write("\nextension JournalUITests {\n    func testPlantedUnlistedControl() {}\n}\n")
case("planted in a class no pass runs whole, it is not required (the quiet control)", cov.missing(RESTRICTED, d) == [])
case("the full light pass gives the first class it does not skip", cov.control_class(WORKFLOW, tree()) == ("ATests", "A.swift"),
     repr(cov.control_class(WORKFLOW, tree())))
case("a class the light pass skips whole is not taken",
     cov.control_class(WORKFLOW.replace("-skip-testing:ForagerAppUITests/OtherJobTests", "-skip-testing:ForagerAppUITests/ATests"), tree())
     == ("BTests", "B.swift"))

# The refusal: no pass runs any class whole, so no control can be planted.
NONE_WHOLE = RESTRICTED.replace("-only-testing:ForagerAppUITests/ETests \\\n", "").replace(
    "-only-testing:ForagerAppUITests/CTests \\\n", "").replace("-only-testing:ForagerAppUITests/DTests \\\n",
                                                               "-only-testing:ForagerAppUITests/DTests/testD \\\n")
case("no class run whole: no control class", cov.control_class(NONE_WHOLE, restricted_tree()) is None,
     repr(cov.control_class(NONE_WHOLE, restricted_tree())))
wfile2 = os.path.join(tempfile.mkdtemp(), "w.yml")
with open(wfile2, "w") as f:
    f.write(NONE_WHOLE)
case("--control-class refuses (exit 1) when no pass runs a class whole",
     cov.main(["--control-class", wfile2, restricted_tree()]) == 1)
with open(wfile2, "w") as f:
    f.write(RESTRICTED)
case("--control-class exits 0 when a class is run whole", cov.main(["--control-class", wfile2, restricted_tree()]) == 0)

print("ui-gate-coverage-test: %s" % ("FAILED, %d case(s)" % failures if failures else "all cases passed"))
sys.exit(1 if failures else 0)
