#!/usr/bin/env python3
"""Fails unless a push that changes only files under shared/ runs every workflow whose result could change once something
depends on :shared (dispatch 2026-12-01-shared-second-piece-ios, S1).

    tools/shared-reach.py <repository-root>

1. app.yml: its push trigger's `paths` must list 'shared/**' and 'tools/fetch-shared.sh', and it must have no
   `paths-ignore`. The app is the planned user of :shared, so a pin move must run it.
2. brouter.yml ignores shared/src/**, shared/forager.pin and shared/test-map.tsv, which is right only while the engine's
   build does not depend on :shared. So while it ignores any path under shared/, no script of the engine's build
   (brouter/build.gradle.kts, the root build.gradle.kts) may name the project (":shared" or projects.shared). The day
   one does, this fails, and those ignore lines must go.
The workflow files are read as text, line by line (no YAML library on the runner's python3 -I). Exit 1 on any failure,
2 on a usage error; every line is printed before the exit.
"""
import pathlib
import re
import sys

NAMES_SHARED = re.compile(r"""["']:shared["']|\bprojects\.shared\b""")


def push_lists(path):
    """The list entries under on.push.paths and on.push.paths-ignore, as {key: [entries]}."""
    lists, key, in_push = {}, None, False
    for line in path.read_text(encoding="utf-8").splitlines():
        stripped = line.strip()
        if not stripped or stripped.startswith("#"):
            continue
        indent = len(line) - len(line.lstrip())
        if indent == 0:
            in_push, key = False, None
            continue
        if indent == 2:
            in_push, key = stripped == "push:", None
            continue
        if not in_push:
            continue
        if indent == 4:
            m = re.fullmatch(r"(paths|paths-ignore):", stripped)
            key = m.group(1) if m else None
            if key:
                lists.setdefault(key, [])
            continue
        if key and stripped.startswith("- "):
            lists[key].append(stripped[2:].split(" #")[0].strip().strip("'\""))
    return lists


def main(argv):
    if len(argv) != 1:
        print("usage: shared-reach.py <repository-root>")
        return 2
    root = pathlib.Path(argv[0])
    problems = []

    app = push_lists(root / ".github/workflows/app.yml")
    paths = app.get("paths", [])
    for want in ("shared/**", "tools/fetch-shared.sh"):
        if want in paths:
            print(f"app.yml: push paths list '{want}'")
        else:
            problems.append(f"app.yml: push paths do not list '{want}', so a push changing only it does not run the app")
    if "paths-ignore" in app:
        problems.append(f"app.yml: has a push paths-ignore {app['paths-ignore']}")

    brouter = push_lists(root / ".github/workflows/brouter.yml")
    ignored = [p for p in brouter.get("paths-ignore", []) if p.startswith("shared/")]
    print(f"brouter.yml: push paths-ignore lists under shared/: {ignored or 'none'}")
    if ignored:
        for script in ("brouter/build.gradle.kts", "build.gradle.kts"):
            text = (root / script).read_text(encoding="utf-8")
            hits = [f"{script}:{n}" for n, line in enumerate(text.splitlines(), 1) if NAMES_SHARED.search(line)]
            if hits:
                problems.append(f"{', '.join(hits)} names :shared while brouter.yml ignores {ignored}")
            else:
                print(f"{script}: does not name :shared")

    if problems:
        for p in problems:
            print(f"FAIL: {p}")
        return 1
    print("OK: a push changing only shared/** runs app.yml; brouter.yml ignores parts of shared/ and the engine's build "
          "does not name :shared")
    return 0


sys.exit(main(sys.argv[1:]))
