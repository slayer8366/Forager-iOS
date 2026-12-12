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


def reset_state(m):
    """The review of ci-trim-4, L2: no case's lag clock or attempt memory carries into the next."""
    for name in ("LAG_SINCE", "ATTEMPT"):
        if hasattr(m, name):
            getattr(m, name).clear()


def run(runs, args):
    reset_state(v)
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
        # Time passes for a run still going, and for one whose jobs do not all read completed yet (part 9: the jobs
        # endpoint lagging the run's).
        if status != "completed" or any(st != "completed" for _, st, _, _ in jobs):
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
    reset_state(v)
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
    ("part 9: the run reads completed failure while its unplaced job still reads queued (full 48599443699's shared run)",
     {"1": ("shared", [("completed", "failure", [j8("shared-linux", "success"), j8("shared-ios", None, status="queued")]),
                       ("completed", "failure", [j8("shared-linux", "success"),
                                                 j8("shared-ios", "cancelled", ("failure", UNPLACED), NOTE)]),
                       ("completed", "success", [j8("shared-linux", "success"), j8("shared-ios", "success")])])},
     False, 0, 1),
    ("part 9: the same lag beside a real failure in another job of the run",
     {"1": ("app", [("completed", "failure", [j8("app-framework", "failure"), j8("app-ui", None, status="queued")]),
                    GREEN])}, False, 1, 0),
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

# Part 9: a lag that never settles fails after the grace, naming the job (grace 0 here).
LAGGING = ("completed", "failure", [j8("shared-linux", "success"), j8("shared-ios", None, status="queued")])
saved = getattr(v, "LAG_GRACE_SECONDS", None)
v.LAG_GRACE_SECONDS = 0
code, out, reruns = run8({"1": ("shared", [LAGGING, LAGGING, LAGGING])})
if saved is not None:
    v.LAG_GRACE_SECONDS = saved
want_text = "shared-ios"
ok = code == 1 and not reruns and "not yet" in out and want_text in out
bad += not ok
shown = [l for l in out.splitlines() if l.startswith("FAIL")][:1] or ["(no FAIL line)"]
print(f"{'OK' if ok else 'FAIL'}: part 9: the lag never settles (grace 0): exit {code} (predicted 1), reruns {len(reruns)} "
      f"(predicted 0), naming shared-ios as not yet completed: {shown[0][:160]}")

# The review of ci-trim-4, L1: the grace's edge, on an injected clock (no real sleeping). Predicted (part 9.5): still going
# at t = 299 s, FAIL at t = 300 s naming shared-ios, exit 1, no rerun.
import types as _types
clock = {"t": 0.0}
seen = []
real_time, real_check, saved_grace = v.time, v.check, getattr(v, "LAG_GRACE_SECONDS", None)
reset_state(v)
v.time = _types.SimpleNamespace(monotonic=lambda: clock["t"], sleep=lambda s: clock.__setitem__("t", clock["t"] + s))
v.LAG_GRACE_SECONDS = 300
reruns_l1 = []
v.api, v.rerun = fake8({"1": ("shared", [LAGGING, LAGGING])}, reruns_l1)


def logged_check(*a, **k):
    r = real_check(*a, **k)
    seen.append((clock["t"], r[0], r[1]))
    return r


v.check = logged_check
out = io.StringIO()
with contextlib.redirect_stdout(out):
    code = v.main(["--poll", "1", "r/r", SHA, "1"])
v.time, v.check, v.LAG_GRACE_SECONDS = real_time, real_check, saved_grace
at = {t: (state, what) for t, state, what in seen}
before, edge = at.get(299.0), at.get(300.0)
ok = (code == 1 and not reruns_l1 and before is not None and before[0] == "going" and "waiting for them to settle" in before[1]
      and edge is not None and edge[0] == "fail" and "shared-ios not yet completed after 5 minutes" in edge[1]
      and max(t for t, _, _ in seen) == 300.0)
bad += not ok
print(f"{'OK' if ok else 'FAIL'}: L1: the grace's edge (300 s, clock injected): t=299 {before[0] if before else 'unread'}, "
      f"t=300 {edge[0] if edge else 'unread'}, exit {code} (predicted 1), reruns {len(reruns_l1)} (predicted 0): "
      f"{(edge or before or (seen[-1][1:] if seen else ('', '(no read)')))[1][:120]}"
      + ("" if (edge or before) or not seen else f" (last read at t={seen[-1][0]:g})"))

# The review's S1, S3, S4: faults below api(), at the `gh` command itself, so the retry in full-verdict.py is what is tested.
import subprocess
import types

spec2 = importlib.util.spec_from_file_location("verdict2", os.path.join(here, "full-verdict.py"))


def fresh():
    """A fresh copy of the module, so earlier stubs of api() and rerun() are gone."""
    m = importlib.util.module_from_spec(spec2)
    spec2.loader.exec_module(m)
    return m


def run_gh(runs, faults, once=False, extra=()):
    """faults: kind ('jobs', 'run', 'ann', 'rerun') -> a function of (call number of that kind, reruns so far) that is
    True when that call fails."""
    m = fresh()
    reruns = []
    api, rerun = fake8(runs, reruns)
    calls = {}

    def run(args, **kw):
        if args[:2] == ["gh", "api"]:
            path = args[-1]
            kind = "ann" if "/check-runs/" in path else "jobs" if path.endswith("/jobs?per_page=100") else "run"
        elif args[:3] == ["gh", "run", "rerun"]:
            kind = "rerun"
        else:
            raise AssertionError(f"unexpected command {args}")
        n = calls[kind] = calls.get(kind, -1) + 1
        if faults.get(kind, lambda n, r: False)(n, len(reruns)):
            return subprocess.CompletedProcess(args, 1, "", "gh: HTTP 502: Bad Gateway")
        if kind == "rerun":
            rerun("r/r", args[3])
            return subprocess.CompletedProcess(args, 0, "", "")
        return subprocess.CompletedProcess(args, 0, api(path), "")

    m.subprocess = types.SimpleNamespace(run=run, CompletedProcess=subprocess.CompletedProcess)
    m.time = types.SimpleNamespace(sleep=lambda s: None, monotonic=__import__("time").monotonic)
    out = io.StringIO()
    with contextlib.redirect_stdout(out):
        try:
            code = m.main((["--once"] if once else ["--poll", "0"]) + list(extra) + ["r/r", SHA, *runs.keys()])
        except Exception as e:
            code = f"crash ({type(e).__name__}: {str(e)[:80]})"
    return code, out.getvalue(), reruns


always = lambda n, r: True
first_two = lambda n, r: n < 2


def once_after_rerun():
    state = {"failed": False}

    def f(n, r):
        if r >= 1 and not state["failed"]:
            state["failed"] = True
            return True
        return False
    return f


PREFIXED = j8("app-ui", "cancelled", ("failure", "Note: " + UNPLACED), NOTE)
SUFFIXED = j8("app-ui", "cancelled", ("failure", UNPLACED + "."), NOTE)
casesG = [
    ("S1: the jobs API fails twice, then answers", {"1": ("app", [GREEN])}, {"jobs": first_two}, (), 0, 0, None),
    ("S1: the jobs API fails every time", {"1": ("app", [GREEN])}, {"jobs": always}, (), 1, 0, "failed 5 times"),
    ("S1: the jobs API fails once right after a rerun", {"1": ("app", [RED_UNP, GREEN])}, {"jobs": once_after_rerun()}, (),
     0, 1, None),
    ("S3: an unplaced job and a failed job in one run", {"1": ("app", [("completed", "failure",
                                                                       [UNP, j8("app-bundle", "failure")]), GREEN])},
     {}, (), 1, 0, "app-bundle concluded failure"),
    ("S3: an unplaced job and a plainly cancelled job in one run",
     {"1": ("app", [("completed", "failure", [UNP, j8("app-bundle", "cancelled", NOTE)]), GREEN])}, {}, (), 1, 0,
     "app-bundle concluded cancelled"),
    ("S3: gh run rerun fails", {"1": ("app", [RED_UNP, GREEN])}, {"rerun": always}, (), 1, 0, "the rerun failed"),
    ("S3: the annotations API fails twice, then answers", {"1": ("app", [RED_UNP, GREEN])}, {"ann": first_two}, (), 0, 1,
     None),
    ("S3: the annotations API fails every time", {"1": ("app", [RED_UNP, GREEN])}, {"ann": always}, (), 1, 0,
     "failed 5 times"),
    ("S3: the text with a prefix", {"1": ("app", [("completed", "failure", [OKJOB, PREFIXED]), GREEN])}, {}, (), 1, 0,
     "app-ui concluded cancelled"),
    ("S3: the text with a suffix", {"1": ("app", [("completed", "failure", [OKJOB, SUFFIXED]), GREEN])}, {}, (), 1, 0,
     "app-ui concluded cancelled"),
    ("S4: a deadline of 0 minutes with a run still going",
     {"1": ("app", [("in_progress", None, [j8("app-framework", None, status="in_progress")])])}, {},
     ("--deadline-minutes", "0"), 1, 0, "still pending: app run 1"),
]
for name, runs, faults, extra, want, want_reruns, text in casesG:
    code, out, reruns = run_gh(runs, faults, extra=extra)
    lines = out.splitlines()
    shown = [l for l in lines if l.startswith("FAIL")][:1] or [l for l in lines if l.startswith(("OK", "waiting"))][-1:] or ["(no line)"]
    ok = code == want and len(reruns) == want_reruns and (text is None or text in out)
    bad += not ok
    print(f"{'OK' if ok else 'FAIL'}: {name}: exit {code} (predicted {want}), reruns {len(reruns)} (predicted {want_reruns})"
          + (f", text '{text}' {'seen' if text in out else 'NOT seen'}" if text else "") + f": {shown[0][:150]}")
print("OK: every --skip-ok, rerun and fault case as predicted" if not bad else f"FAIL: {bad} case(s) not as predicted")
raise SystemExit(1 if bad else 0)
