#!/usr/bin/env python3
"""The full check's verdict (RECORD -349; the review's S1, docs/audits/2026-12-07-ci-trim-ios-review.md).

    full-verdict.py [--once] [--poll SECONDS] [--deadline-minutes N] [--skip-ok <run-id>:<job>[,<job>]]... <repo> <sha>
                    <run-id>...

Waits until every run is done, and exits 0 only if each run is on <sha>, concluded success, and every one of its jobs
concluded success. A skipped job is a FAIL: under a dispatch or on app no job may be skipped (app-release-device and app-ui
are skipped only on feature-branch pushes). It fails as soon as any job or run has concluded otherwise, without waiting
for the rest. RECORD -358: --skip-ok lets the named jobs of the named run, and only those, conclude skipped (full.yml
passes it for brouter's ios-smoke and ios-memory when it dispatched brouter with ios=false); a named job concluding
anything else than success or skipped still fails, and a run's skipped job not named fails as before. With --once it
does not wait: a run still going exits 3. Reads the runs with `gh api`; exit 2 on a usage
error. Standard library only.

Part 8 of docs/audits/2026-12-07-ci-trim-ios.md: a job GitHub never placed on a runner is rerun, not failed. A job is
unplaced only if it concluded cancelled and carries the annotation UNPLACED (level failure; read from the check-run
annotations API). The verdict then waits for its run to complete, reruns the run's failed jobs (`gh run rerun <run>
--failed`, logged), and waits on the new attempt: at most two reruns per run, and a job unplaced on its third attempt fails.
Any other cancelled job, and a failed job with that text, fail at once as before. --once never reruns: exit 3.
The review's S1, S4: every API read is tried up to five times before the verdict fails closed on it, and
--deadline-minutes N fails, naming the runs still pending (cancelling nothing), once N minutes have passed.
"""
import json
import subprocess
import sys
import time

UNPLACED = "The job was not acquired by Runner of type hosted even after multiple attempts"
MAX_RERUNS = 2
ATTEMPT = {}  # run ID -> the run_attempt check() last read
# Part 9 of docs/audits/2026-12-07-ci-trim-ios.md: the jobs endpoint can show a job GitHub cancelled for want of a runner as
# not yet completed for minutes after the run reads completed (full 48599443699, shared run 48599526945). The run's own
# conclusion is used only once every job reads completed; a lag longer than this fails, naming the jobs.
LAG_GRACE_SECONDS = 20 * 60
LAG_SINCE = {}  # run ID -> when the run was first read completed with jobs not yet completed


class ApiError(Exception):
    pass


API_TRIES = 5


def gh_api(path):
    """One `gh api` call: (ok, stdout or the error)."""
    out = subprocess.run(["gh", "api", "--paginate", path], capture_output=True, text=True)
    if out.returncode != 0:
        return False, (out.stderr.strip() or f"exit {out.returncode}")
    return True, out.stdout


def api(path):
    """gh_api() tried up to API_TRIES times, 5, 10, 20 and 40 s apart, on any failure (a 5xx, a rate limit, a network
    error); then ApiError, which the verdict turns into a FAIL (the review's S1: fail closed, never crash)."""
    err = ""
    for k in range(API_TRIES):
        ok, text = gh_api(path)
        if ok:
            return text
        err = text
        print(f"(gh api {path} failed, try {k + 1} of {API_TRIES}: {err})", flush=True)
        if k + 1 < API_TRIES:
            time.sleep(5 * 2 ** k)
    raise ApiError(f"gh api {path} failed {API_TRIES} times: {err}")


def jobs_of(repo, run_id):
    text = api(f"repos/{repo}/actions/runs/{run_id}/jobs?per_page=100")
    jobs = []
    # --paginate prints one JSON document per page.
    for doc in split(text):
        jobs.extend(doc["jobs"])
    return jobs


def unplaced(repo, job):
    """True only for a cancelled job whose check run carries UNPLACED at level failure."""
    if job.get("conclusion") != "cancelled":
        return False
    anns = []
    for doc in split(api(f"repos/{repo}/check-runs/{job['id']}/annotations")):
        anns.extend(doc if isinstance(doc, list) else [doc])
    return any(a.get("annotation_level") == "failure" and a.get("message") == UNPLACED for a in anns)


def rerun(repo, run_id):
    out = subprocess.run(["gh", "run", "rerun", str(run_id), "--failed", "-R", repo], capture_output=True, text=True)
    if out.returncode != 0:
        raise RuntimeError(f"gh run rerun {run_id} --failed: {out.stderr.strip()}")


def split(text):
    dec, i, docs = json.JSONDecoder(), 0, []
    while i < len(text):
        while i < len(text) and text[i].isspace():
            i += 1
        if i >= len(text):
            break
        doc, i = dec.raw_decode(text, i)
        docs.append(doc)
    return docs


def check(repo, sha, run_id, skip_ok=()):
    """('fail', why) | ('going', what) | ('rerun', what) | ('ok', what). skip_ok: job names of this run that may conclude
    skipped. 'rerun': the run is complete and its only jobs not success are unplaced (part 8)."""
    run = json.loads(api(f"repos/{repo}/actions/runs/{run_id}"))
    name = run.get("name", "?")
    ATTEMPT[run_id] = run.get("run_attempt", 1)
    if run["head_sha"] != sha:
        return "fail", f"{name} run {run_id} is on {run['head_sha']}, not {sha}"
    jobs = jobs_of(repo, run_id)
    waiting_for_runner = []
    for job in jobs:
        if job["status"] == "completed" and job["conclusion"] != "success":
            if job["conclusion"] == "skipped" and job["name"] in skip_ok:
                continue
            if unplaced(repo, job):
                if job.get("run_attempt", 1) >= 3:
                    return "fail", (f"{name} run {run_id}: job {job['name']} was not placed on a runner on its attempt "
                                    f"{job.get('run_attempt')} either")
                waiting_for_runner.append(job["name"])
                continue
            return "fail", f"{name} run {run_id}: job {job['name']} concluded {job['conclusion']}"
    note = f"; not placed on a runner, to be rerun: {', '.join(waiting_for_runner)}" if waiting_for_runner else ""
    if run["status"] != "completed":
        done = sum(1 for j in jobs if j["status"] == "completed")
        return "going", f"{name} run {run_id}: {run['status']}, {done} of {len(jobs)} jobs done{note}"
    unsettled = [j["name"] for j in jobs if j["status"] != "completed"]
    if unsettled:
        first = LAG_SINCE.setdefault((run_id, run.get("run_attempt", 1)), time.monotonic())
        what = (f"{name} run {run_id} reads {run['status']} {run['conclusion']}, but job(s) {', '.join(unsettled)} not yet "
                f"completed")
        if time.monotonic() - first >= LAG_GRACE_SECONDS:
            return "fail", f"{what} after {LAG_GRACE_SECONDS // 60} minutes of reads"
        return "going", f"{what}; waiting for them to settle{note}"
    if waiting_for_runner:
        return "rerun", f"{name} run {run_id} (attempt {run.get('run_attempt', 1)}) complete{note}"
    if run["conclusion"] != "success":
        return "fail", f"{name} run {run_id} concluded {run['conclusion']}"
    if not jobs:
        return "fail", f"{name} run {run_id} has no jobs"
    skipped = [j["name"] for j in jobs if j["conclusion"] == "skipped"]
    ran = [j["name"] for j in jobs if j["conclusion"] == "success"]
    note = f"; skipped as allowed (--skip-ok): {', '.join(skipped)}" if skipped else ""
    return "ok", f"{name} run {run_id} on {sha}: success, every job success ({', '.join(ran)}){note}"


def main(argv):
    once, poll, skip_ok, deadline = False, 60, {}, None
    while argv and argv[0].startswith("--"):
        if argv[0] == "--once":
            once, argv = True, argv[1:]
        elif argv[0] == "--poll" and len(argv) > 1:
            poll, argv = int(argv[1]), argv[2:]
        elif argv[0] == "--deadline-minutes" and len(argv) > 1:
            deadline, argv = float(argv[1]), argv[2:]
        elif argv[0] == "--skip-ok" and len(argv) > 1 and ":" in argv[1]:
            rid, names = argv[1].split(":", 1)
            skip_ok.setdefault(rid, set()).update(n for n in names.split(",") if n)
            argv = argv[2:]
        else:
            break
    if len(argv) < 3:
        print(__doc__.strip().splitlines()[2].strip())
        return 2
    repo, sha, ids = argv[0], argv[1], argv[2:]
    for rid, names in skip_ok.items():
        if rid not in ids:
            print(f"FAIL: --skip-ok names run {rid}, which is not one of the runs given")
            return 1
        print(f"Allowed to conclude skipped (RECORD -358): run {rid}'s {', '.join(sorted(names))}")
    last, reruns, rerun_of = {}, {i: 0 for i in ids}, {}
    started = time.monotonic()
    while True:
        results = {}
        for i in ids:
            try:
                results[i] = check(repo, sha, i, skip_ok.get(i, ()))
            except ApiError as e:
                results[i] = ("fail", f"run {i}: the GitHub API could not be read, so nothing can be shown green: {e}")
        # A genuine failure anywhere ends the verdict before any rerun is requested.
        for i, (state, what) in list(results.items()):
            if state != "rerun" or any(s == "fail" for s, _ in results.values()):
                continue
            if once:
                results[i] = ("going", what + "; a rerun is due (--once never reruns)")
            elif rerun_of.get(i) == ATTEMPT.get(i):
                # The API still shows the attempt already rerun: wait for the new one, do not rerun it twice.
                results[i] = ("going", what + f"; rerun {reruns[i]} requested, its attempt not listed yet")
            elif reruns[i] >= MAX_RERUNS:
                results[i] = ("fail", what + f"; already rerun {MAX_RERUNS} times")
            else:
                reruns[i] += 1
                try:
                    rerun(repo, i)
                except RuntimeError as e:
                    results[i] = ("fail", f"{what}; the rerun failed: {e}")
                    continue
                rerun_of[i] = ATTEMPT.get(i)
                print(f"rerun {reruns[i]} of {MAX_RERUNS}: {what}", flush=True)
                results[i] = ("going", what + f"; rerun {reruns[i]} requested")
        for i, (state, what) in results.items():
            if last.get(i) != (state, what):
                print(("FAIL: " if state == "fail" else "OK: " if state == "ok" else "waiting: ") + what, flush=True)
        last = results
        if any(s == "fail" for s, _ in results.values()):
            return 1
        if all(s == "ok" for s, _ in results.values()):
            print(f"OK: all {len(ids)} runs on {sha} concluded success, every job success", flush=True)
            return 0
        if once:
            return 3
        if deadline is not None and time.monotonic() - started >= deadline * 60:
            pending = "; ".join(what for s, what in results.values() if s != "ok")
            print(f"FAIL: the deadline of {deadline:g} minutes passed with runs still pending (none cancelled): still pending: "
                  f"{pending}", flush=True)
            return 1
        time.sleep(poll)


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
