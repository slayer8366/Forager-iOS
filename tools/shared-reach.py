#!/usr/bin/env python3
"""Fails unless a push that changes only files under shared/ runs every workflow whose result could change once something
depends on :shared (dispatch 2026-12-01-shared-second-piece-ios, S1).

    tools/shared-reach.py <repository-root>

1. app.yml: its push trigger's `paths` must list 'shared/**' and 'tools/fetch-shared.sh', and it must have no
   `paths-ignore`. The app is the planned user of :shared, so a pin move must run it.
2. brouter.yml ignores shared/src/**, shared/forager.pin and shared/test-map.tsv, which is right only while the engine's
   build does not depend on :shared. So while it ignores any path under shared/, no build file may name the project.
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
    print("OK: a push changing only shared/** runs app.yml; brouter.yml ignores parts of shared/ and no build file outside "
          "shared/ names :shared")
    return 0


sys.exit(main(sys.argv[1:]))
