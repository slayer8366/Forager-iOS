#!/usr/bin/env python3
"""The full check's verdict (RECORD -349; the review's S1, docs/audits/2026-12-07-ci-trim-ios-review.md).

    full-verdict.py [--once] [--poll SECONDS] <repo> <sha> <run-id>...

Waits until every run is done, and exits 0 only if each run is on <sha>, concluded success, and every one of its jobs
concluded success. A skipped job is a FAIL: under a dispatch or on app no job may be skipped (app-release-device and app-ui
are skipped only on feature-branch pushes). It fails as soon as any job or run has concluded otherwise, without waiting
for the rest. With --once it does not wait: a run still going exits 3. Reads the runs with `gh api`; exit 2 on a usage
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


def check(repo, sha, run_id):
    """('fail', why) | ('going', what) | ('ok', what)."""
    run = json.loads(api(f"repos/{repo}/actions/runs/{run_id}"))
    name = run.get("name", "?")
    if run["head_sha"] != sha:
        return "fail", f"{name} run {run_id} is on {run['head_sha']}, not {sha}"
    jobs = jobs_of(repo, run_id)
    for job in jobs:
        if job["status"] == "completed" and job["conclusion"] != "success":
            return "fail", f"{name} run {run_id}: job {job['name']} concluded {job['conclusion']}"
    if run["status"] != "completed":
        done = sum(1 for j in jobs if j["status"] == "completed")
        return "going", f"{name} run {run_id}: {run['status']}, {done} of {len(jobs)} jobs done"
    if run["conclusion"] != "success":
        return "fail", f"{name} run {run_id} concluded {run['conclusion']}"
    if not jobs:
        return "fail", f"{name} run {run_id} has no jobs"
    return "ok", f"{name} run {run_id} on {sha}: success, every job success ({', '.join(j['name'] for j in jobs)})"


def main(argv):
    once, poll = False, 60
    while argv and argv[0].startswith("--"):
        if argv[0] == "--once":
            once, argv = True, argv[1:]
        elif argv[0] == "--poll" and len(argv) > 1:
            poll, argv = int(argv[1]), argv[2:]
        else:
            break
    if len(argv) < 3:
        print(__doc__.strip().splitlines()[2].strip())
        return 2
    repo, sha, ids = argv[0], argv[1], argv[2:]
    last = {}
    while True:
        results = {i: check(repo, sha, i) for i in ids}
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
