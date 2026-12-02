#!/usr/bin/env python3
"""Import closure of Forager's recording pieces (dispatch 2026-12-02 R-1, question 1).

Usage: python3 closure.py <forager-checkout> <seed-file-basename>...
Reads only .kt files under app/src/main and shared/src/commonMain. For each file reached it prints: depth, lines,
path, and its non-portable import lines. A project reference is found two ways: an `import` naming a top-level
declaration, and (same package, no import needed) a word in the file equal to a top-level name declared in another
file of the same package. The second way can over-match on common words; over-matches are kept, not hidden.
Limits: wildcard imports, extension functions called without import from the same package (caught by the word match),
and reflection are not followed. Comments are stripped before the word match.
"""
import os, re, sys
root = sys.argv[1]; seeds = sys.argv[2:]
files = {}
for base in ("app/src/main/java", "shared/src/commonMain/kotlin"):
    for d, _, fs in os.walk(os.path.join(root, base)):
        for f in fs:
            if f.endswith(".kt"):
                p = os.path.join(d, f); files[os.path.relpath(p, root)] = open(p, encoding="utf-8").read()
DECL = re.compile(r"^(?:(?:public|internal|private|data|sealed|abstract|open|enum|annotation|value|fun|inline|suspend|const|operator|infix|tailrec|expect|actual|@\w+(?:\([^)]*\))?)\s+)*(?:class|object|interface|typealias|fun|val|var)\s+(?:<[^>]*>\s*)?(?:[\w.<>?, ]+\.)?(\w+)", re.M)
def strip(src):
    src = re.sub(r"/\*.*?\*/", "", src, flags=re.S)
    return re.sub(r"//[^\n]*", "", src)
pkg, decls, byname = {}, {}, {}
for p, s in files.items():
    m = re.search(r"^package\s+([\w.]+)", s, re.M); pkg[p] = m.group(1) if m else ""
    names = set()
    for m in DECL.finditer(strip(s)):
        line_start = s.rfind("\n", 0, 0)  # top-level only: regex is anchored at column 0
        names.add(m.group(1))
    decls[p] = names
    for n in names: byname.setdefault((pkg[p], n), set()).add(p)
PORTABLE = ("kotlin.", "kotlinx.coroutines", "kotlinx.serialization", "kotlinx.datetime", "com.zynergylabs.")
def refs(p):
    s = files[p]; out = set(); foreign = []
    for m in re.finditer(r"^import\s+([\w.]+)(?:\s+as\s+\w+)?", s, re.M):
        q = m.group(1)
        if q.startswith("com.zynergylabs."):
            parts = q.split(".")
            for cut in range(len(parts) - 1, 2, -1):
                hit = byname.get((".".join(parts[:cut]), parts[cut]))
                if hit: out |= hit; break
        elif not q.startswith(PORTABLE): foreign.append(q)
    words = set(re.findall(r"\b[A-Za-z_]\w*\b", strip(s)))
    for (k, n), ps in byname.items():
        if k == pkg[p] and n in words: out |= ps
    out.discard(p); return out, foreign
start = [p for p in files if os.path.basename(p)[:-3] in seeds]
depth = {p: 0 for p in start}; queue = list(start); info = {}
while queue:
    p = queue.pop(0); r, f = refs(p); info[p] = (r, f)
    for q in sorted(r):
        if q not in depth: depth[q] = depth[p] + 1; queue.append(q)
print(f"seeds: {sorted(start)}"); print(f"files reached: {len(depth)} of {len(files)} production files")
for p in sorted(depth, key=lambda x: (depth[x], x)):
    r, f = info[p]
    print(f"{depth[p]}\t{files[p].count(chr(10))}\t{p}\t{';'.join(sorted(set(f))) or '-'}")
