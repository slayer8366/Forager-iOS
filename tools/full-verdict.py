#!/usr/bin/env python3
"""The full check's verdict (RECORD -349; the review's S1, docs/audits/2026-12-07-ci-trim-ios-review.md).

    full-verdict.py [--once] [--poll SECONDS] [--skip-ok <run-id>:<job>[,<job>]]... <repo> <sha> <run-id>...

Waits until every run is done, and exits 0 only if each run is on <sha>, concluded success, and every one of its jobs
concluded success. A skipped job is a FAIL: under a dispatch or on app no job may be skipped (app-release-device and app-ui
are skipped only on feature-branch pushes). It fails as soon as any job or run has concluded otherwise, without waiting
for the rest. RECORD -358: --skip-ok lets the named jobs of the named run, and only those, conclude skipped (full.yml
passes it for brouter's ios-smoke and ios-memory when it dispatched brouter with ios=false); a named job concluding
anything else than success or skipped still fails, and a run's skipped job not named fails as before. With --once it
does not wait: a run still going exits 3. Reads the runs with `gh api`; exit 2 on a usage
error. Standard library only.
"""
import json
import subprocess
import sys
import time


def api(path):
    out = subprocess.run(["gh", "api", "--paginate", path], capture_output=True, text=True)
    if out.returncode != 0:
        raise RuntimeError(f"gh api {path}: {out.stderr.strip()}")
    return out.stdout


def jobs_of(repo, run_id):
    text = api(f"repos/{repo}/actions/runs/{run_id}/jobs?per_page=100")
    jobs = []
    # --paginate prints one JSON document per page.
    for doc in split(text):
        jobs.extend(doc["jobs"])
    return jobs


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
    """('fail', why) | ('going', what) | ('ok', what). skip_ok: job names of this run that may conclude skipped."""
    run = json.loads(api(f"repos/{repo}/actions/runs/{run_id}"))
    name = run.get("name", "?")
    if run["head_sha"] != sha:
        return "fail", f"{name} run {run_id} is on {run['head_sha']}, not {sha}"
    jobs = jobs_of(repo, run_id)
    for job in jobs:
        if job["status"] == "completed" and job["conclusion"] != "success":
            if job["conclusion"] == "skipped" and job["name"] in skip_ok:
                continue
            return "fail", f"{name} run {run_id}: job {job['name']} concluded {job['conclusion']}"
    if run["status"] != "completed":
        done = sum(1 for j in jobs if j["status"] == "completed")
        return "going", f"{name} run {run_id}: {run['status']}, {done} of {len(jobs)} jobs done"
    if run["conclusion"] != "success":
        return "fail", f"{name} run {run_id} concluded {run['conclusion']}"
    if not jobs:
        return "fail", f"{name} run {run_id} has no jobs"
    skipped = [j["name"] for j in jobs if j["conclusion"] == "skipped"]
    ran = [j["name"] for j in jobs if j["conclusion"] == "success"]
    note = f"; skipped as allowed (--skip-ok): {', '.join(skipped)}" if skipped else ""
    return "ok", f"{name} run {run_id} on {sha}: success, every job success ({', '.join(ran)}){note}"


def main(argv):
    once, poll, skip_ok = False, 60, {}
    while argv and argv[0].startswith("--"):
        if argv[0] == "--once":
            once, argv = True, argv[1:]
        elif argv[0] == "--poll" and len(argv) > 1:
            poll, argv = int(argv[1]), argv[2:]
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
    last = {}
    while True:
        results = {i: check(repo, sha, i, skip_ok.get(i, ())) for i in ids}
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
        time.sleep(poll)


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
