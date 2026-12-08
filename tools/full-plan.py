#!/usr/bin/env python3
"""full.yml's three decisions (RECORD -358; docs/audits/2026-12-07-ci-trim-ios.md, part 6). Standard library only.

    full-plan.py brouter-ios <app-ref> <head> <brouter.yml>
        Prints "skip: ..." only if `git diff --name-only <app-ref>...<head>` is not empty and every file in it is on
        brouter.yml's push paths-ignore list, read from the given file in the one block shape; else "run: ...". When
        unsure (no list, another shape, an entry with '!', '[', or '{'), "run". Every file is printed. Exit 0.
    full-plan.py app-moved <app-at-start> <app-now> <head>
        Exit 0 if <head> contains <app-now>; or if <head> contains <app-at-start>, <app-at-start> is an ancestor of <app-now>,
        and every file changed between them is under docs/. Exit 1 otherwise. Prints why.
    full-plan.py push-run <workflow-file> <runs.json>
        <runs.json>: the API's workflow_runs list of one workflow's push runs on the branch at the commit. Prints
        "reuse <id>" (shared.yml, brouter.yml: the newest run that is queued, in progress or concluded success), "replace
        <id>" (app.yml: the newest run still queued or in progress, to be cancelled: a feature push run of app.yml skips
        app-release-device and app-ui), or "dispatch". Exit 0.
Exit 2 on a usage error.
"""
import json
import re
import subprocess
import sys


def git(*args):
    return subprocess.run(["git", *args], capture_output=True, text=True)


def ignore_list(path):
    """brouter.yml's on.push.paths-ignore entries, or None if it cannot be read in the block shape."""
    try:
        lines = open(path, encoding="utf-8").read().splitlines()
    except OSError:
        return None
    top, in_push, key, entries, found = None, False, None, [], False
    for line in lines:
        s = line.strip()
        if not s or s.startswith("#"):
            continue
        ind = len(line) - len(line.lstrip())
        if ind == 0:
            top, in_push, key = s, False, None
        elif ind == 2:
            in_push, key = top == "on:" and s == "push:", None
        elif in_push and ind == 4:
            key = s.split(":")[0]
            if key == "paths-ignore":
                if s != "paths-ignore:":
                    return None
                found = True
        elif in_push and key == "paths-ignore" and ind > 4:
            if not s.startswith("- "):
                return None
            entries.append(s[2:].split(" #")[0].strip().strip("'\""))
    if not found or not entries or any(c in e for e in entries for c in "![{"):
        return None
    return entries


def glob_re(pat):
    out, i = "", 0
    while i < len(pat):
        if pat.startswith("**/", i):
            out, i = out + "(?:.*/)?", i + 3
        elif pat.startswith("**", i):
            out, i = out + ".*", i + 2
        elif pat[i] == "*":
            out, i = out + "[^/]*", i + 1
        elif pat[i] == "?":
            out, i = out + "[^/]", i + 1
        else:
            out, i = out + re.escape(pat[i]), i + 1
    return re.compile(out + r"\Z")


def brouter_ios(app_ref, head, yml):
    entries = ignore_list(yml)
    if entries is None:
        print(f"run: cannot read brouter.yml's push paths-ignore list in {yml} in the block shape, so the iPhone jobs run")
        return 0
    d = git("diff", "--name-only", "--no-renames", f"{app_ref}...{head}")
    if d.returncode != 0:
        print(f"run: git diff {app_ref}...{head} failed ({d.stderr.strip()}), so the iPhone jobs run")
        return 0
    files = [f for f in d.stdout.splitlines() if f]
    if not files:
        print(f"run: git diff {app_ref}...{head} lists no file, so the iPhone jobs run")
        return 0
    rx = [(e, glob_re(e)) for e in entries]
    feeding = []
    for f in files:
        hit = next((e for e, r in rx if r.match(f)), None)
        print(f"  {f}: " + (f"ignored by brouter.yml ('{hit}')" if hit else "not ignored by brouter.yml"))
        if not hit:
            feeding.append(f)
    if feeding:
        print(f"run: {len(feeding)} of {len(files)} changed files are not on brouter.yml's ignore list (first: {feeding[0]})")
    else:
        print(f"skip: every one of the {len(files)} changed files is on brouter.yml's ignore list")
    return 0


def app_moved(start, now, head):
    def anc(a, b):
        return git("merge-base", "--is-ancestor", a, b).returncode == 0
    if anc(now, head):
        print(f"OK: {head} contains app's head {now}")
        return 0
    if not anc(start, head):
        print(f"FAIL: {head} does not contain app's head at the start {start}")
        return 1
    if not anc(start, now):
        print(f"FAIL: app's head at the start {start} is not an ancestor of app's head now {now} (app was rewritten)")
        return 1
    d = git("diff", "--name-only", "--no-renames", start, now)
    files = [f for f in d.stdout.splitlines() if f] if d.returncode == 0 else None
    if files is None:
        print(f"FAIL: git diff {start} {now} failed: {d.stderr.strip()}")
        return 1
    for f in files:
        print(f"  app changed {f}")
    code = [f for f in files if not f.startswith("docs/")]
    if code:
        print(f"FAIL: app moved from {start} to {now}, which {head} does not contain, and changed {len(code)} file(s) outside "
              f"docs/ (first: {code[0]}); merge origin/app, push, and dispatch again")
        return 1
    print(f"OK: app moved from {start} to {now} by docs/ only ({len(files)} file(s)); {head} contains {start}, so its check stands")
    return 0


def push_run(wf, runs_file):
    runs = json.load(open(runs_file, encoding="utf-8"))
    runs = sorted(runs, key=lambda r: r.get("created_at", ""))
    if wf == "app.yml":
        live = [r for r in runs if r.get("status") != "completed"]
        if live:
            print(f"replace {live[-1]['id']}")
            return 0
    else:
        good = [r for r in runs if r.get("status") != "completed" or r.get("conclusion") == "success"]
        if good:
            print(f"reuse {good[-1]['id']}")
            return 0
    print("dispatch")
    return 0


def main(argv):
    if len(argv) == 4 and argv[0] == "brouter-ios":
        return brouter_ios(*argv[1:])
    if len(argv) == 4 and argv[0] == "app-moved":
        return app_moved(*argv[1:])
    if len(argv) == 3 and argv[0] == "push-run":
        return push_run(*argv[1:])
    print(__doc__.strip().splitlines()[2].strip())
    return 2


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
