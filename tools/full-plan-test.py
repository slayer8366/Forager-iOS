#!/usr/bin/env python3
"""Controls for tools/full-plan.py (RECORD -358), in a throwaway git repository made here; no network. Run from the
repository root: python3 -I tools/full-plan-test.py. Uses this tree's .github/workflows/brouter.yml. Prints one line per
case; exit 1 if any case is not as predicted."""
import json
import os
import shutil
import subprocess
import sys
import tempfile

root = os.getcwd()
plan = os.path.join(root, "tools", "full-plan.py")
yml = os.path.join(root, ".github", "workflows", "brouter.yml")
work = tempfile.mkdtemp(prefix="full-plan-test-")
bad = 0


def sh(*args, cwd=None):
    return subprocess.run(args, cwd=cwd or work, capture_output=True, text=True)


def git(*args):
    r = sh("git", "-c", "user.name=t", "-c", "user.email=t@t", *args)
    if r.returncode:
        raise SystemExit(f"FAIL: git {' '.join(args)}: {r.stderr}")
    return r.stdout.strip()


def commit(path, text="x\n"):
    p = os.path.join(work, path)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, "a", encoding="utf-8") as f:
        f.write(text)
    git("add", "-A")
    git("commit", "-q", "-m", path)
    return git("rev-parse", "HEAD")


def expect(name, args, want_code=None, want_prefix=None):
    global bad
    r = sh(sys.executable, "-I", plan, *args)
    lines = [l for l in r.stdout.splitlines() if not l.startswith("  ")]
    last = lines[-1] if lines else "(no line)"
    ok = (want_code is None or r.returncode == want_code) and (want_prefix is None or last.startswith(want_prefix))
    bad += not ok
    print(f"{'OK' if ok else 'FAIL'}: {name}: exit {r.returncode}: {last}")


git("init", "-q", "-b", "app")
os.makedirs(os.path.join(work, ".github", "workflows"))
shutil.copy(yml, os.path.join(work, ".github", "workflows", "brouter.yml"))
base = commit("README", "base\n")
by = os.path.join(work, ".github", "workflows", "brouter.yml")

print("== brouter-ios: skip only when every changed file is on brouter.yml's ignore list")
for name, paths, want in [
    ("app/src only", ["app/src/iosMain/kotlin/A.kt"], "skip"),
    ("docs only", ["docs/audits/x.md"], "skip"),
    ("app/src, iosApp and app.yml", ["app/src/x.kt", "iosApp/project.yml", ".github/workflows/app.yml"], "skip"),
    ("brouter/ source", ["brouter/src/commonMain/kotlin/B.kt"], "run"),
    ("shared/ pin", ["shared/forager.pin"], "run"),
    ("gradle catalog", ["gradle/libs.versions.toml"], "run"),
    ("app/build.gradle.kts (outside app/src)", ["app/build.gradle.kts"], "run"),
    ("a tool not on the list", ["tools/fetch-tiles.sh"], "run"),
    ("app/src and one brouter file", ["app/src/x.kt", "brouter/build.gradle.kts"], "run"),
]:
    git("checkout", "-q", "-B", "b", base)
    for p in paths:
        commit(p)
    expect(name, ["brouter-ios", "app", "HEAD", by], 0, want)
git("checkout", "-q", "-B", "b", base)
expect("an empty diff", ["brouter-ios", "app", "HEAD", by], 0, "run")
git("checkout", "-q", "-B", "b", base)
with open(by, "a", encoding="utf-8") as f:
    f.write("# touched\n")
git("add", "-A")
git("commit", "-q", "-m", "brouter.yml")
expect("brouter.yml itself changed", ["brouter-ios", "app", "HEAD", by], 0, "run")
flow = os.path.join(work, "flow.yml")
text = open(yml, encoding="utf-8").read()
import re
with open(flow, "w", encoding="utf-8") as f:
    f.write(re.sub(r"(?ms)^    paths-ignore:\n.*?(?=^  pull_request:)", "    paths-ignore: ['docs/**', 'app/src/**']\n", text))
git("checkout", "-q", "-B", "b", base)
commit("app/src/x.kt")
expect("the list in flow form (cannot tell)", ["brouter-ios", "app", "HEAD", flow], 0, "run")
neg = os.path.join(work, "neg.yml")
with open(neg, "w", encoding="utf-8") as f:
    f.write(text.replace("      - 'docs/**'\n", "      - 'docs/**'\n      - '!docs/keep/**'\n", 1))
expect("a '!' entry (cannot tell)", ["brouter-ios", "app", "HEAD", neg], 0, "run")
expect("no such file", ["brouter-ios", "app", "HEAD", os.path.join(work, "none.yml")], 0, "run")

print("== app-moved: pass only when app moved by docs/ only and the head has the start")
git("checkout", "-q", "app")
start = commit("app-code.kt")
git("checkout", "-q", "-B", "head", start)
head = commit("feature.kt")
git("checkout", "-q", "app")
docs_now = commit("docs/RECORD-ish.md")
expect("app unmoved for the head (contains it)", ["app-moved", start, start, head], 0, "OK")
expect("app moved by docs only", ["app-moved", start, docs_now, head], 0, "OK: app moved")
code_now = commit("app/src/y.kt")
expect("app moved by docs and code", ["app-moved", start, code_now, head], 1, "FAIL")
git("checkout", "-q", "-B", "other", base)
other = commit("docs/elsewhere.md")
expect("app rewritten (start not an ancestor of now)", ["app-moved", start, other, head], 1, "FAIL")
git("checkout", "-q", "-B", "stale", base)
stale = commit("feature2.kt")
expect("a head without the start", ["app-moved", start, docs_now, stale], 1, "FAIL")

print("== push-run: reuse shared/brouter, replace a live app run, else dispatch")
def runs(*rs):
    p = os.path.join(work, "runs.json")
    with open(p, "w", encoding="utf-8") as f:
        json.dump([{"id": i, "status": s, "conclusion": c, "created_at": f"2026-12-08T00:00:0{i}Z"} for i, s, c in rs], f)
    return p
for name, wf, rs, want in [
    ("shared, a queued push run", "shared.yml", [(1, "queued", None)], "reuse 1"),
    ("brouter, in progress", "brouter.yml", [(1, "in_progress", None)], "reuse 1"),
    ("shared, concluded success", "shared.yml", [(1, "completed", "success")], "reuse 1"),
    ("shared, failed then queued", "shared.yml", [(1, "completed", "failure"), (2, "queued", None)], "reuse 2"),
    ("brouter, cancelled", "brouter.yml", [(1, "completed", "cancelled")], "dispatch"),
    ("shared, failed", "shared.yml", [(1, "completed", "failure")], "dispatch"),
    ("shared, none", "shared.yml", [], "dispatch"),
    ("app, queued", "app.yml", [(1, "queued", None)], "replace 1"),
    ("app, in progress", "app.yml", [(1, "in_progress", None)], "replace 1"),
    ("app, concluded success (skips two jobs)", "app.yml", [(1, "completed", "success")], "dispatch"),
    ("app, none", "app.yml", [], "dispatch"),
]:
    expect(name, ["push-run", wf, runs(*rs)], 0, want)

shutil.rmtree(work, ignore_errors=True)
print("OK: every full-plan case as predicted" if not bad else f"FAIL: {bad} case(s) not as predicted")
raise SystemExit(1 if bad else 0)
