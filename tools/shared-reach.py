#!/usr/bin/env python3
"""Fails unless a push that changes only files under shared/ runs every workflow whose result could change once something
depends on :shared (dispatch 2026-12-01-shared-second-piece-ios, S1).

    tools/shared-reach.py <repository-root>

1. app.yml: its push trigger's `paths` must list 'shared/**' and 'tools/fetch-shared.sh', and it must have no
   `paths-ignore`. The app is the planned user of :shared, so a pin move must run it.
2. brouter.yml may ignore paths under shared/ (it ignored shared/src/**, shared/forager.pin and shared/test-map.tsv until
   RECORD -269, when :app came to name :shared and those lines went), which is right only while no build file depends on
   :shared. So while it ignores any path under shared/, no build file may name the project.
   SF2 (dispatch 2026-12-02-shared-third-piece-ios): "build file" is every file ending .kts, .gradle or .toml under the
   root, outside the top-level shared/ and any .git folder (settings.gradle.kts, gradle/ and app/ included). Each is
   read three ways, and any one refuses it:
   a. per line, comments included, the old test: ":shared" or ':shared' in quotes, or projects.shared;
   b. lexed: string literals joined across `+` and white space (lines included); a joined literal whose text has
      `shared` as a whole project or path segment (":shared", ":shared:x", "../shared/x.jar", "shared") names it;
   c. lexed: `projects . shared` in code, white space allowed.
   The one line allowed is the root settings.gradle.kts's `include(":shared")`, exactly. A file that cannot be lexed
   (an unterminated string or comment) is a FAIL, never skipped. The day a build file names :shared, this fails, and
   brouter.yml's ignore lines must go.
The workflow files are read as text, line by line (no YAML library on the runner's python3 -I). Exit 1 on any failure,
2 on a usage error; every line is printed before the exit.
SF-3 (RECORD -255; review 2026-12-02-shared-third-piece-review.md): the gate fails closed. It reads only one shape of a
push trigger: a top-level `on:`, `push:` under it at two spaces, its keys at four, and `paths` and `paths-ignore` as bare
keys with `- ` entries deeper than four. A workflow file that is missing, has no such `on.push`, has a line inside
`push:` it cannot place, a `paths` or `paths-ignore` key in any other form (flow, quoted, indented otherwise), or any
other non-comment line naming either key, is a FAIL, never read as "no list". And a brouter.yml ignore entry counts as
covering shared/ when it starts with `shared` or its first path segment holds a glob character (`*`, `?`, `[`, `{`), so a
glob that matches shared/ cannot skip the build-file scan; while brouter.yml is unreadable the scan runs as well.
"""
import pathlib
import re
import sys

NAMES_SHARED = re.compile(r"""["']:shared["']|\bprojects\.shared\b""")
SEGMENT = re.compile(r"(?:^|[:/\\])shared(?:$|[:/\\])")
ACCESSOR = re.compile(r"\bprojects\s*\.\s*shared\b")
SUFFIXES = (".kts", ".gradle", ".toml")
ALLOWED = ("settings.gradle.kts", 'include(":shared")')


class Unreadable(Exception):
    pass


def lex(text, suffix):
    """(literals, code): each string literal as (offset, text), and the text outside strings and comments, with every
    string and comment replaced by spaces of the same length (newlines kept). Kotlin's single quotes are characters,
    Groovy's and TOML's are strings; TOML's comments are #, the others // and /* */."""
    singles = suffix in (".gradle", ".toml")
    toml = suffix == ".toml"
    literals, code, i, n = [], list(text), 0, len(text)

    def blank(a, b):
        for k in range(a, b):
            if code[k] != "\n":
                code[k] = " "

    while i < n:
        c = text[i]
        if toml and c == "#" or not toml and text.startswith("//", i):
            j = text.find("\n", i)
            j = n if j < 0 else j
            blank(i, j)
            i = j
        elif not toml and text.startswith("/*", i):
            j = text.find("*/", i + 2)
            if j < 0:
                raise Unreadable(f"an unterminated /* comment at offset {i}")
            blank(i, j + 2)
            i = j + 2
        elif c == '"' or c == "'" and singles:
            quote = c * 3 if text.startswith(c * 3, i) else c
            j, chars, depth = i + len(quote), [], 0
            while True:
                if j >= n:
                    raise Unreadable(f"an unterminated string at offset {i}")
                if depth == 0 and text.startswith(quote, j):
                    break
                ch = text[j]
                if ch == "\\" and len(quote) == 1:
                    chars.append(text[j:j + 2])
                    j += 2
                    continue
                if text.startswith("${", j):
                    depth += 1
                elif ch == "}" and depth:
                    depth -= 1
                elif ch == "\n" and len(quote) == 1 and not depth:
                    raise Unreadable(f"an unterminated string at offset {i}")
                chars.append(ch)
                j += 1
            literals.append((i, j + len(quote), "".join(chars)))
            blank(i, j + len(quote))
            i = j + len(quote)
        elif c == "'":
            j = text.find("'", i + 1 + (text[i + 1:i + 2] == "\\"))
            if j < 0 or j - i > 8:
                raise Unreadable(f"an unterminated character literal at offset {i}")
            blank(i, j + 1)
            i = j + 1
        else:
            i += 1
    code = "".join(code)
    joined = []
    for start, end, s in literals:
        if joined and re.fullmatch(r"\s*\+\s*", code[joined[-1][1]:start]):
            joined[-1] = (joined[-1][0], end, joined[-1][2] + s)
        else:
            joined.append((start, end, s))
    return [(start, s) for start, _, s in joined], code


def names_shared(path, rel):
    """Each place in one build file that names :shared, as 'file:line (how): text'."""
    text = path.read_text(encoding="utf-8")
    lines = text.splitlines()

    def allowed(line_no):
        return rel == ALLOWED[0] and lines[line_no - 1].strip() == ALLOWED[1]

    hits = []
    for n, line in enumerate(lines, 1):
        if NAMES_SHARED.search(line) and not allowed(n):
            hits.append(f"{rel}:{n} (line): {line.strip()}")
    literals, code = lex(text, path.suffix)
    for start, s in literals:
        n = text.count("\n", 0, start) + 1
        if SEGMENT.search(s) and not allowed(n):
            hits.append(f"{rel}:{n} (literal {s!r}): {lines[n - 1].strip()}")
    for m in ACCESSOR.finditer(code):
        n = text.count("\n", 0, m.start()) + 1
        hits.append(f"{rel}:{n} (accessor): {lines[n - 1].strip()}")
    return hits


def build_files(root):
    """Every file ending .kts, .gradle or .toml under root, outside the top-level shared/ and any .git folder, sorted."""
    found = []
    for path in root.rglob("*"):
        rel = path.relative_to(root)
        if rel.parts[0] == "shared" or ".git" in rel.parts or not path.is_file():
            continue
        if path.name.endswith(SUFFIXES):
            found.append(path)
    return sorted(found)


def push_lists(path):
    """(lists, unread): the list entries under on.push.paths and on.push.paths-ignore as {key: [entries]}, and each place
    the file could not be read in the one shape above, as text (SF-3: any entry in unread is a FAIL, so nothing the
    reader does not understand is taken for an absent list)."""
    if not path.is_file():
        return {}, [f"no file {path}"]
    lists, unread, accepted, placed = {}, [], set(), set()
    top, in_push, push_found, key, other_key = None, False, False, None, False
    lines = path.read_text(encoding="utf-8").splitlines()
    for no, line in enumerate(lines, 1):
        stripped = line.strip()
        if not stripped or stripped.startswith("#"):
            continue
        indent = len(line) - len(line.lstrip())
        if indent == 0:
            top, in_push, key, other_key = stripped, False, None, False
            continue
        if indent == 2:
            in_push, key, other_key = top == "on:" and stripped == "push:", None, False
            push_found = push_found or in_push
            continue
        if not in_push:
            continue
        if indent == 4:
            m = re.fullmatch(r"([A-Za-z][A-Za-z_-]*):(?:\s+(.*))?", stripped)
            key, other_key = None, False
            if not m:
                unread.append(f"line {no} inside push: is not a key it can read: {stripped}")
                placed.add(no)
            elif m.group(1) in ("paths", "paths-ignore"):
                if m.group(2) and not m.group(2).startswith("#"):
                    unread.append(f"line {no}: {m.group(1)} is not a block list of '- ' entries: {stripped}")
                    placed.add(no)
                else:
                    key = m.group(1)
                    lists.setdefault(key, [])
                    accepted.add(no)
            else:
                other_key = True
            continue
        if indent > 4 and key and stripped.startswith("- "):
            lists[key].append(stripped[2:].split(" #")[0].strip().strip("'\""))
        elif indent > 4 and other_key:
            continue
        else:
            unread.append(f"line {no} inside push: is not where it can place it: {stripped}")
            placed.add(no)
    if not push_found:
        unread.append("no on.push at the top level and two spaces")
    for no, line in enumerate(lines, 1):
        if no not in accepted | placed and not line.strip().startswith("#") and re.search(r"\bpaths(-ignore)?\b", line):
            unread.append(f"line {no} names paths or paths-ignore outside the one shape it reads: {line.strip()}")
    return lists, unread


def covers_shared(entry):
    """SF-3: whether a paths-ignore entry is under shared/ or may match a path there (a glob in its first segment)."""
    first = entry.split("/", 1)[0]
    return entry.startswith("shared") or any(c in first for c in "*?[{")


def main(argv):
    if len(argv) != 1:
        print("usage: shared-reach.py <repository-root>")
        return 2
    root = pathlib.Path(argv[0])
    problems = []

    app, unread = push_lists(root / ".github/workflows/app.yml")
    for u in unread:
        problems.append(f"app.yml: the gate cannot read its push trigger ({u}), so it cannot tell what a push runs")
    paths = app.get("paths", [])
    for want in ("shared/**", "tools/fetch-shared.sh"):
        if want in paths:
            print(f"app.yml: push paths list '{want}'")
        else:
            problems.append(f"app.yml: push paths do not list '{want}', so a push changing only it does not run the app")
    if "paths-ignore" in app:
        problems.append(f"app.yml: has a push paths-ignore {app['paths-ignore']}")

    brouter, unread = push_lists(root / ".github/workflows/brouter.yml")
    for u in unread:
        problems.append(f"brouter.yml: the gate cannot read its push trigger ({u}), so it cannot tell whether shared/ is "
                        "ignored; it fails closed")
    ignored = [p for p in brouter.get("paths-ignore", []) if covers_shared(p)]
    print(f"brouter.yml: push paths-ignore entries under shared/ or globs that may match it: {ignored or 'none'}"
          f"{'; the trigger could not be read, so the scan runs' if unread else ''}")
    if unread and not ignored:
        ignored = ["an ignore list the gate cannot read"]
    if ignored:
        files = build_files(root)
        print(f"build files read (every .kts, .gradle and .toml outside shared/): {len(files)}")
        for path in files:
            rel = path.relative_to(root).as_posix()
            try:
                hits = names_shared(path, rel)
            except (Unreadable, UnicodeDecodeError) as e:
                problems.append(f"{rel}: could not be read as a build file ({e}), so it was not checked")
                continue
            for hit in hits:
                where, how = hit.split(" ", 1)
                problems.append(f"{where} names :shared while brouter.yml ignores {ignored}: {how}")
            print(f"  {rel}: {'names :shared' if hits else 'does not name :shared'}")

    if problems:
        for p in problems:
            print(f"FAIL: {p}")
        return 1
    print("OK: a push changing only shared/** runs app.yml, and no build file outside shared/ names :shared while "
          "brouter.yml ignores a path under shared/")
    return 0


sys.exit(main(sys.argv[1:]))
