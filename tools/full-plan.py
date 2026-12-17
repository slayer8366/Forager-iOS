#!/usr/bin/env python3
"""full.yml's three decisions (RECORD -358; docs/audits/2026-12-07-ci-trim-ios.md, part 6). Standard library only.

    full-plan.py brouter-ios <app-ref> <head>
        Prints "skip: ..." only if `git diff --name-only <app-ref>...<head>` is not empty, does not include brouter.yml,
        and every file in it is on brouter.yml's push paths-ignore list as <app-ref> has it (`git show`, never the
        branch's own copy: the review's S1), read in the one block shape; else "run: ...". When unsure (a failed git, no
        list, another shape, an entry with '!', '[', or '{'), "run". Paths are read with -z, so none is quoted. Every file
        is printed. Exit 0.
    full-plan.py app-moved <app-at-start> <app-now> <head>
        Exit 0 if <head> contains <app-now>; or if <head> contains <app-at-start>, <app-at-start> is an ancestor of <app-now>,
        and every file changed between them is under docs/. Exit 1 otherwise. Prints why.
    full-plan.py push-run <workflow-file> <runs.json>
        <runs.json>: the API's workflow_runs list of one workflow's push runs on the branch at the commit. Prints
        "reuse <id>" (shared.yml, brouter.yml: the newest run that is queued, in progress or concluded success), "replace
        <id>" (app.yml: the newest run still queued or in progress, to be cancelled: a feature push run of app.yml skips
        app-release-device and app-ui), or "dispatch". Exit 0.
    full-plan.py push-full <ref> <sha> <runs.json> [<own-run-id>]
        Part 10: <runs.json> is the API's list of full.yml's push runs on app at <sha>. On <ref> app, prints "refuse <id>"
        if one of them other than <own-run-id> is not completed (queued, in progress, waiting, requested, pending), else
        "proceed". On any other ref, "proceed" (a feature branch's dispatch is unaffected). Exit 0.
    full-plan.py dispatch-path <event> <github-ref>
        The review of b3a4cf15, S1: which path full.yml's dispatch step takes. "push" for a push, and for a dispatch on
        refs/heads/app: app's own push runs at the commit are reused when live or green, never cancelled or replaced.
        "branch" for a dispatch on any other ref (a tag named app included): a live feature push run of app.yml is
        replaced. Exit 0.
Exit 2 on a usage error.
"""
import json
import re
import subprocess
import sys


def git(*args):
    return subprocess.run(["git", *args], capture_output=True, text=True)


BROUTER_YML = ".github/workflows/brouter.yml"


def ignore_list(text):
    """brouter.yml's on.push.paths-ignore entries, or None if it cannot be read in the block shape."""
    if text is None:
        return None
    lines = text.splitlines()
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


def names(*args):
    """The paths git prints with -z (never quoted), or None if git fails."""
    d = git(*args, "-z")
    if d.returncode != 0:
        return None
    return [f for f in d.stdout.split("\0") if f]


def brouter_ios(app_ref, head):
    shown = git("show", f"{app_ref}:{BROUTER_YML}")
    entries = ignore_list(shown.stdout if shown.returncode == 0 else None)
    if entries is None:
        print(f"run: cannot read brouter.yml's push paths-ignore list from {app_ref}:{BROUTER_YML} in the block shape, so "
              f"the iPhone jobs run")
        return 0
    files = names("diff", "--name-only", "--no-renames", f"{app_ref}...{head}")
    if files is None:
        print(f"run: git diff {app_ref}...{head} failed, so the iPhone jobs run")
        return 0
    if not files:
        print(f"run: git diff {app_ref}...{head} lists no file, so the iPhone jobs run")
        return 0
    if BROUTER_YML in files:
        for f in files:
            print(f"  {f}")
        print(f"run: the branch changes {BROUTER_YML} itself, so the iPhone jobs run whatever its list says")
        return 0
    rx = [(e, glob_re(e)) for e in entries]
    feeding = []
    for f in files:
        hit = next((e for e, r in rx if r.match(f)), None)
        print(f"  {f}: " + (f"ignored by brouter.yml ('{hit}')" if hit else "not ignored by brouter.yml"))
        if not hit:
            feeding.append(f)
    if feeding:
        print(f"run: {len(feeding)} of {len(files)} changed files are not on {app_ref}'s brouter.yml ignore list "
              f"(first: {feeding[0]})")
    else:
        print(f"skip: every one of the {len(files)} changed files is on {app_ref}'s brouter.yml ignore list")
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
    files = names("diff", "--name-only", "--no-renames", start, now)
    if files is None:
        print(f"FAIL: git diff {start} {now} failed")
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


def push_full(ref, sha, runs_file, own=""):
    if ref != "app":
        print(f"proceed: {ref} is not app, so a push-started full does not concern this dispatch")
        return 0
    runs = json.load(open(runs_file, encoding="utf-8"))
    live = [r for r in runs if str(r.get("id")) != str(own) and r.get("head_sha", sha) == sha
            and r.get("status") != "completed"]
    if live:
        r = sorted(live, key=lambda r: r.get("created_at", ""))[0]
        print(f"refuse {r['id']}")
        return 0
    print("proceed")
    return 0


def dispatch_path(event, ref):
    if event == "push":
        print("push: a push-started full reuses the push's own runs")
    elif ref == "refs/heads/app":
        print("push: a dispatch on app reuses app's own push runs (live or green) and never cancels them")
    else:
        print(f"branch: a dispatch on {ref}; a live feature push run of app.yml is replaced")
    return 0


def main(argv):
    if len(argv) == 3 and argv[0] == "dispatch-path":
        return dispatch_path(*argv[1:])
    if len(argv) == 3 and argv[0] == "brouter-ios":
        return brouter_ios(*argv[1:])
    if len(argv) == 4 and argv[0] == "app-moved":
        return app_moved(*argv[1:])
    if len(argv) in (4, 5) and argv[0] == "push-full":
        return push_full(*argv[1:])
    if len(argv) == 3 and argv[0] == "push-run":
        return push_run(*argv[1:])
    print(__doc__.strip().splitlines()[2].strip())
    return 2


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
