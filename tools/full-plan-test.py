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
side = tempfile.mkdtemp(prefix="full-plan-test-side-")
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

import re
BI = ["brouter-ios", "app", "HEAD"]
text = open(yml, encoding="utf-8").read()


def on_app(content, msg):
    """Commit a brouter.yml to the app branch; return the commit."""
    git("checkout", "-q", "-f", "app")
    os.makedirs(os.path.dirname(by), exist_ok=True)
    open(by, "w", encoding="utf-8").write(content)
    git("add", "-A")
    git("commit", "-q", "--allow-empty", "-m", msg)
    return git("rev-parse", "HEAD")


print("== brouter-ios: skip only when every changed file is on app's brouter.yml ignore list")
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
    git("checkout", "-q", "-f", "-B", "b", base)
    for p in paths:
        commit(p)
    expect(name, BI, 0, want)
git("checkout", "-q", "-f", "-B", "b", base)
expect("an empty diff", BI, 0, "run")
git("checkout", "-q", "-f", "-B", "b", base)
with open(by, "a", encoding="utf-8") as f:
    f.write("# touched\n")
git("add", "-A")
git("commit", "-q", "-m", "brouter.yml")
expect("brouter.yml itself changed", BI, 0, "run")

print("== test first (RECORD -358, review S1, S4): a self-ignoring brouter.yml, and a quoted non-ASCII path")
git("checkout", "-q", "-f", "-B", "b", base)
t = text.replace("      - 'docs/**'\n", "      - 'docs/**'\n      - 'brouter/**'\n      - '.github/workflows/brouter.yml'\n", 1)
open(by, "w", encoding="utf-8").write(t)
git("add", "-A")
git("commit", "-q", "-m", "brouter.yml ignores brouter/ and itself")
commit("brouter/src/commonMain/kotlin/B.kt")
expect("S1 plant: the branch's brouter.yml ignores brouter/ and itself, and it changes brouter/", BI, 0, "run")
git("checkout", "-q", "-f", "-B", "b", base)
commit("app/src/iosMain/kotlin/caf\u00e9.kt")
expect("S4: a non-ASCII path under app/src/", BI, 0, "skip")

print("== S4: renames, a branch that merged app, a bad ref, a failed git")
git("checkout", "-q", "-f", "app")
commit("brouter/src/R.kt")
with_files = commit("docs/moved.md")
git("checkout", "-q", "-f", "-B", "b", with_files)
git("mv", "brouter/src/R.kt", "docs/R.kt")
git("commit", "-q", "-m", "rename brouter/ into docs/")
expect("a rename from brouter/ into docs/", BI, 0, "run")
git("checkout", "-q", "-f", "-B", "b", with_files)
git("mv", "docs/moved.md", "brouter/moved.md")
git("commit", "-q", "-m", "rename docs/ into brouter/")
expect("a rename from docs/ into brouter/", BI, 0, "run")
git("checkout", "-q", "-f", "-B", "b", with_files)
commit("app/src/merged.kt")
git("checkout", "-q", "-f", "app")
commit("brouter/src/AppMoved.kt")
git("checkout", "-q", "-f", "b")
git("merge", "-q", "--no-edit", "app")
expect("a branch (app/src only) that merged app after app changed brouter/", BI, 0, "skip")
expect("a bad app ref", ["brouter-ios", "no-such-ref", "HEAD"], 0, "run")
expect("a bad head", ["brouter-ios", "app", "no-such-head"], 0, "run")

print("== app's own brouter.yml in a shape the reader refuses, or missing: run")
flowed = re.sub(r"(?ms)^    paths-ignore:\n.*?(?=^  pull_request:)", "    paths-ignore: ['docs/**', 'app/src/**']\n", text)
for name, content in [("the list in flow form (cannot tell)", flowed),
                      ("a '!' entry (cannot tell)", text.replace("      - 'docs/**'\n", "      - 'docs/**'\n      - '!docs/k/**'\n", 1))]:
    tip = on_app(content, name)
    git("checkout", "-q", "-f", "-B", "b", tip)
    commit("app/src/z.kt")
    expect(name, BI, 0, "run")
git("checkout", "-q", "-f", "app")
git("rm", "-q", by)
git("commit", "-q", "-m", "no brouter.yml")
git("checkout", "-q", "-f", "-B", "b", "app")
commit("app/src/z2.kt")
expect("no brouter.yml on app", BI, 0, "run")
on_app(text, "brouter.yml back")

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

print("== S4: app moved by several docs commits, and by code and its revert between docs commits")
git("checkout", "-q", "-f", "app")
s0 = commit("app-code-2.kt")
git("checkout", "-q", "-f", "-B", "head2", s0)
h2 = commit("feature-2.kt")
git("checkout", "-q", "-f", "app")
commit("docs/a.md")
commit("docs/b.md")
many = commit("docs/c.md")
expect("app moved by three docs commits", ["app-moved", s0, many, h2], 0, "OK: app moved")
code = commit("app/src/temp.kt")
git("rm", "-q", "app/src/temp.kt")
git("commit", "-q", "-m", "revert temp")
reverted = commit("docs/d.md")
expect("app moved by docs, a code commit and its revert (net docs only)", ["app-moved", s0, reverted, h2], 0, "OK: app moved")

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

print("== push-full (part 10): refuse a dispatch on app while a push-started full checks the same head")
SHA10 = "c" * 40
def pushfulls(*rs):
    p = os.path.join(side, "push-fulls.json")
    with open(p, "w", encoding="utf-8") as f:
        json.dump([{"id": r[0], "status": r[1], "conclusion": r[2], "head_sha": r[3] if len(r) > 3 else SHA10,
                    "event": "push", "head_branch": "app"} for r in rs], f)
    return p
for name, ref, rs, own, want in [
    ("app, a push full in progress", "app", [(77, "in_progress", None)], "99", "refuse 77"),
    ("app, a push full queued", "app", [(77, "queued", None)], "99", "refuse 77"),
    ("app, a push full completed (success)", "app", [(77, "completed", "success")], "99", "proceed"),
    ("app, a push full completed (failure)", "app", [(77, "completed", "failure")], "99", "proceed"),
    ("app, no push full", "app", [], "99", "proceed"),
    ("app, only this run listed", "app", [(99, "in_progress", None)], "99", "proceed"),
    ("app, one finished and one in progress", "app", [(76, "completed", "success"), (77, "in_progress", None)], "99",
     "refuse 77"),
    ("a feature branch, a push full in progress listed", "ci-x", [(77, "in_progress", None)], "99", "proceed"),
    ("app, a live push full at another commit", "app", [(77, "in_progress", None, "d" * 40)], "99", "proceed"),
]:
    expect(name, ["push-full", ref, SHA10, pushfulls(*rs), own], 0, want)

print("== full.yml (the review of ci-trim-5): the listing step runs on a dispatch on app only")
wf = open(os.path.join(root, ".github", "workflows", "full.yml"), encoding="utf-8").read().splitlines()
at = next((i for i, l in enumerate(wf) if l.strip().startswith("- name: Not while a push-started full checks this head")), None)
cond = wf[at + 1].strip() if at is not None and at + 1 < len(wf) else "(no such step)"
want_cond = "if: github.event_name == 'workflow_dispatch' && github.ref == 'refs/heads/app'"
ok = cond == want_cond
bad += not ok
print(f"{'OK' if ok else 'FAIL'}: the step's condition: {cond}")

print("== the review of b3a4cf15, S2: the other live statuses, and listings that must fail red")
for name, rs, want in [
    ("app, a push full waiting", [(77, "waiting", None)], "refuse 77"),
    ("app, a push full requested", [(77, "requested", None)], "refuse 77"),
    ("app, a push full pending", [(77, "pending", None)], "refuse 77"),
]:
    expect(name, ["push-full", "app", SHA10, pushfulls(*rs), "99"], 0, want)
nohead = os.path.join(side, "push-fulls-nohead.json")
with open(nohead, "w", encoding="utf-8") as f:
    json.dump([{"id": 77, "status": "in_progress", "conclusion": None, "event": "push", "head_branch": "app"}], f)
expect("app, a live push full with no head_sha (fails closed)", ["push-full", "app", SHA10, nohead, "99"], 0, "refuse 77")
for name, content in [("a JSON null listing", "null"), ("an error object", '{"message": "Bad credentials"}'),
                      ("an empty file", "")]:
    p = os.path.join(side, "push-fulls-bad.json")
    with open(p, "w", encoding="utf-8") as f:
        f.write(content)
    r = sh(sys.executable, "-I", plan, "push-full", "app", SHA10, p, "99")
    said = [l for l in r.stdout.splitlines() if l.startswith(("proceed", "refuse"))]
    ok = r.returncode != 0 and not said
    bad += not ok
    print(f"{'OK' if ok else 'FAIL'}: {name}: exit {r.returncode} (predicted non-zero, so act=$(...) fails the step under "
          f"bash -e), decision printed: {said[0] if said else 'none'}")
steps = [l.strip()[len("- name: "):] for l in wf if l.strip().startswith("- name: ")]
def step_at(prefix):
    return next((i for i, s in enumerate(steps) if s.startswith(prefix)), None)
r_at, g_at, d_at = (step_at("Not while a push-started full checks this head"), step_at("Gating - the controls"),
                    step_at("Dispatch app.yml, shared.yml and brouter.yml"))
ok = None not in (r_at, g_at, d_at) and r_at < g_at and r_at < d_at
bad += not ok
print(f"{'OK' if ok else 'FAIL'}: full.yml's step order: the refusal (step {r_at}) before the controls (step {g_at}) and "
      f"the dispatch (step {d_at})")

print("== the review of b3a4cf15, S1: a dispatch on app takes the push path (reuse app's push runs, never cancel them)")
problems = []
for event, ref, want in [("push", "refs/heads/app", "push"), ("workflow_dispatch", "refs/heads/app", "push"),
                         ("workflow_dispatch", "refs/heads/ci-x", "branch"), ("workflow_dispatch", "refs/tags/app", "branch")]:
    r = sh(sys.executable, "-I", plan, "dispatch-path", event, ref)
    got = (r.stdout.strip().splitlines() or ["(no line)"])[-1]
    if r.returncode != 0 or got.split(":")[0] != want:
        problems.append(f"dispatch-path {event} {ref}: exit {r.returncode}: {got} (predicted {want})")
if d_at is None:
    problems.append("no dispatch step")
else:
    s0 = next(i for i, l in enumerate(wf) if l.strip() == "- name: " + steps[d_at])
    s1 = next((i for i, l in enumerate(wf[s0 + 1:], s0 + 1) if l.strip().startswith("- name: ")), len(wf))
    body = [l.strip() for l in wf[s0:s1]]
    if 'path=$(python3 -I tools/full-plan.py dispatch-path "$GITHUB_EVENT_NAME" "$GITHUB_REF")' not in body:
        problems.append("the dispatch step does not ask full-plan.py dispatch-path")
    if 'if [ "$path" = push ]; then' not in body:
        problems.append("the dispatch step does not choose by $path")
    if 'if [ "$GITHUB_EVENT_NAME" = push ]; then' in body:
        problems.append("the dispatch step still chooses its path by event alone")
ok = not problems
bad += not ok
print(f"{'OK' if ok else 'FAIL'}: S1: push->push, a dispatch on app->push, on a branch->branch, on a tag app->branch; "
      f"full.yml chooses by it" + ("" if ok else ": " + "; ".join(problems)))

shutil.rmtree(work, ignore_errors=True)
shutil.rmtree(side, ignore_errors=True)
print("OK: every full-plan case as predicted" if not bad else f"FAIL: {bad} case(s) not as predicted")
raise SystemExit(1 if bad else 0)
