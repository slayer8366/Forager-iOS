#!/usr/bin/env python3
"""Controls for tools/full-verdict.py's --skip-ok (RECORD -358), on made-up runs; no network. Run: python3 -I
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
    return {"name": name, "status": "completed", "conclusion": conclusion}


def brouter(ios):
    return [job("jvm", "success"), job("jvm-production", "success"), job("ios-smoke", ios), job("ios-memory", ios)]


def fake(runs):
    def api(path):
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
print("OK: every --skip-ok case as predicted" if not bad else f"FAIL: {bad} case(s) not as predicted")
raise SystemExit(1 if bad else 0)
