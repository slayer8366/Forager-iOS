#!/usr/bin/env python3
"""Controls for tools/full-verdict.py's --skip-ok (RECORD -358) and its rerun of jobs GitHub never placed (part 8 of
docs/audits/2026-12-07-ci-trim-ios.md), on made-up runs; no network, the rerun stubbed. Run: python3 -I
tools/full-verdict-test.py. Prints one line per case; exit 1 if any case is not as predicted."""
import importlib.util
import io
import json
import os
import contextlib

here = os.path.dirname(os.path.abspath(__file__))
spec = importlib.util.spec_from_file_location("verdict", os.path.join(here, "full-verdict.py"))
v = importlib.util.module_from_spec(spec)
spec.loader.exec_module(v)

SHA = "a" * 40


def job(name, conclusion):
    return {"id": name, "name": name, "status": "completed", "conclusion": conclusion}


def brouter(ios):
    return [job("jvm", "success"), job("jvm-production", "success"), job("ios-smoke", ios), job("ios-memory", ios)]


def fake(runs):
    def api(path):
        if "/check-runs/" in path:
            return "[]"
        rid = path.split("/runs/")[1].split("/")[0].split("?")[0]
        name, jobs = runs[rid]
        if path.endswith("/jobs?per_page=100"):
            return json.dumps({"jobs": jobs})
        return json.dumps({"name": name, "head_sha": SHA, "status": "completed", "conclusion": "success"})
    return api


def run(runs, args):
    v.api = fake(runs)
    out = io.StringIO()
    with contextlib.redirect_stdout(out):
        code = v.main(["--once", *args, "r/r", SHA, *runs.keys()])
    return code, out.getvalue()


APP = ("app", [job(n, "success") for n in ("app-framework", "app-release-device", "app-bundle", "app-ui")])
cases = [
    ("the two iPhone jobs skipped, allowed by --skip-ok", {"1": APP, "2": ("brouter", brouter("skipped"))},
     ["--skip-ok", "2:ios-smoke,ios-memory"], 0),
    ("the same without --skip-ok", {"1": APP, "2": ("brouter", brouter("skipped"))}, [], 1),
    ("--skip-ok naming another run", {"1": APP, "2": ("brouter", brouter("skipped"))},
     ["--skip-ok", "1:ios-smoke,ios-memory"], 1),
    ("only ios-smoke allowed, ios-memory skipped", {"1": APP, "2": ("brouter", brouter("skipped"))},
     ["--skip-ok", "2:ios-smoke"], 1),
    ("an app job skipped, brouter's allowed", {"1": ("app", APP[1][:3] + [job("app-ui", "skipped")]),
                                              "2": ("brouter", brouter("skipped"))},
     ["--skip-ok", "2:ios-smoke,ios-memory"], 1),
    ("an allowed job failed", {"1": APP, "2": ("brouter", brouter("failure"))}, ["--skip-ok", "2:ios-smoke,ios-memory"], 1),
    ("an allowed job cancelled", {"1": APP, "2": ("brouter", brouter("cancelled"))},
     ["--skip-ok", "2:ios-smoke,ios-memory"], 1),
    ("allowed jobs that ran and passed", {"1": APP, "2": ("brouter", brouter("success"))},
     ["--skip-ok", "2:ios-smoke,ios-memory"], 0),
    ("--skip-ok for a run not given", {"1": APP, "2": ("brouter", brouter("success"))},
     ["--skip-ok", "9:ios-smoke"], 1),
]
bad = 0
for name, runs, args, want in cases:
    code, out = run(runs, args)
    lines = out.splitlines()
    last = [l for l in lines if l.startswith("FAIL")][:1] or [l for l in lines if l.startswith("OK")][-1:] or ["(no line)"]
    ok = code == want
    bad += not ok
    print(f"{'OK' if ok else 'FAIL'}: {name}: exit {code}, predicted {want}: {last[0]}")

# Part 8: a job GitHub never placed. A run is a list of attempts; each attempt is (run status, run conclusion, jobs), each
# job (name, status, conclusion, annotations). The stubbed rerun moves a run to its next attempt.
UNPLACED = "The job was not acquired by Runner of type hosted even after multiple attempts"
NOTE = ("notice", "Due to capacity constraints, jobs targeting macOS arm64 runners may experience longer queue times.")


def j8(name, conclusion, *annotations, status="completed"):
    return (name, status, conclusion, list(annotations))


def fake8(runs, reruns, stale=0):
    """A run's entries are read in order: an entry whose run status is not completed moves on to the next entry at the
    next read of the run (time passing); a completed entry moves on only when the stubbed rerun is called."""
    at = {rid: 0 for rid in runs}
    attempt = {rid: 1 for rid in runs}
    advance = set()

    def api(path):
        if "/check-runs/" in path:
            jid = path.split("/check-runs/")[1].split("/")[0]
            rid, n, k = jid.split("-")
            ann = runs[rid][1][int(n)][2][int(k)][3]
            return json.dumps([{"annotation_level": lvl, "message": msg} for lvl, msg in ann])
        rid = path.split("/runs/")[1].split("/")[0].split("?")[0]
        name, attempts = runs[rid]
        if not path.endswith("/jobs?per_page=100") and rid in advance:
            advance.discard(rid)
            at[rid] = min(at[rid] + 1, len(attempts) - 1)
        status, conclusion, jobs = attempts[at[rid]]
        if path.endswith("/jobs?per_page=100"):
            return json.dumps({"jobs": [{"id": f"{rid}-{at[rid]}-{k}", "name": n, "status": st, "conclusion": c,
                                         "run_attempt": attempt[rid]} for k, (n, st, c, _) in enumerate(jobs)]})
        if status != "completed":
            advance.add(rid)
        return json.dumps({"name": name, "head_sha": SHA, "status": status, "conclusion": conclusion,
                           "run_attempt": attempt[rid]})

    lag = {rid: 0 for rid in runs}
    owed = {rid: 0 for rid in runs}

    def rerun(repo, rid):
        reruns.append(rid)
        owed[rid] += 1
        lag[rid] = stale

    def api_lagged(path):
        # A rerun shows its new attempt at the next read of the run, or, with stale=n, n reads later (the API catching up).
        if "/runs/" in path and not path.endswith("/jobs?per_page=100"):
            rid = path.split("/runs/")[1].split("/")[0].split("?")[0]
            if owed[rid]:
                if lag[rid] > 0:
                    lag[rid] -= 1
                else:
                    owed[rid] -= 1
                    attempt[rid] += 1
                    at[rid] = min(at[rid] + 1, len(runs[rid][1]) - 1)
        return api(path)

    return api_lagged, rerun


def run8(runs, once=False, stale=0):
    reruns = []
    v.api, v.rerun = fake8(runs, reruns, stale)
    v.time.sleep = lambda s: None
    out = io.StringIO()
    with contextlib.redirect_stdout(out):
        code = v.main((["--once"] if once else ["--poll", "0"]) + ["r/r", SHA, *runs.keys()])
    return code, out.getvalue(), reruns


OKJOB = j8("app-framework", "success")
UNP = j8("app-ui", "cancelled", ("failure", UNPLACED), NOTE)
GREEN = ("completed", "success", [OKJOB, j8("app-ui", "success")])
RED_UNP = ("completed", "failure", [OKJOB, UNP])
cases8 = [
    ("unplaced, then success after one rerun", {"1": ("app", [RED_UNP, GREEN])}, False, 0, 1),
    ("unplaced on three attempts", {"1": ("app", [RED_UNP, RED_UNP, RED_UNP])}, False, 1, 2),
    ("cancelled without the annotation", {"1": ("app", [("completed", "cancelled", [OKJOB, j8("app-ui", "cancelled", NOTE)]),
                                                         GREEN])}, False, 1, 0),
    ("the annotation on a failed job", {"1": ("app", [("completed", "failure",
                                                       [OKJOB, j8("app-ui", "failure", ("failure", UNPLACED))]), GREEN])},
     False, 1, 0),
    ("the text at notice level only", {"1": ("app", [("completed", "failure",
                                                      [OKJOB, j8("app-ui", "cancelled", ("notice", UNPLACED))]), GREEN])},
     False, 1, 0),
    ("unplaced while its run is still in progress, then done, rerun, green",
     {"1": ("app", [("in_progress", None, [j8("app-framework", None, status="in_progress"), UNP]), RED_UNP, GREEN])},
     False, 0, 1),
    ("unplaced in one run, a genuine failure in another", {"1": ("app", [RED_UNP, GREEN]),
                                                          "2": ("shared", [("completed", "failure",
                                                                            [j8("shared-ios", "failure")])])}, False, 1, 0),
    ("unplaced, checked with --once", {"1": ("app", [RED_UNP, GREEN])}, True, 3, 0),
    ("unplaced, then the API lists the old attempt twice more after the rerun", {"1": ("app", [RED_UNP, GREEN])}, False, 0, 1,
     2),
]
for name, runs, once, want, want_reruns, *stale in cases8:
    code, out, reruns = run8(runs, once, *stale)
    lines = out.splitlines()
    shown = [l for l in lines if l.startswith("FAIL")][:1] or [l for l in lines if l.startswith(("OK", "waiting"))][-1:] or ["(no line)"]
    ok = code == want and len(reruns) == want_reruns
    bad += not ok
    print(f"{'OK' if ok else 'FAIL'}: {name}: exit {code} (predicted {want}), reruns {len(reruns)} (predicted {want_reruns}): "
          f"{shown[0]}")
print("OK: every --skip-ok and rerun case as predicted" if not bad else f"FAIL: {bad} case(s) not as predicted")
raise SystemExit(1 if bad else 0)
