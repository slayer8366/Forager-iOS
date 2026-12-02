#!/usr/bin/env python3
"""Move order for a set of seeds (dispatch 2026-12-02 R-1, question 1): layers, leaves first.

Usage: python3 order.py <forager-checkout> --cut A,B -- <seed basenames>...
Same reference finding as closure.py (imports, plus same-package words). Files named in --cut are listed but not
followed (a planned split). Layer 0 references no other file in the set; layer n references only layers below it;
files in a reference cycle share a layer and are marked. Also lists `internal` declarations per file, because Kotlin's
`internal` stops at the module (the sharing proposal's F2).
"""
import os, re, sys
root = sys.argv[1]; cut = set(sys.argv[3].split(",")) if sys.argv[2] == "--cut" else set()
seeds = sys.argv[sys.argv.index("--") + 1:]
files = {}
for base in ("app/src/main/java", "shared/src/commonMain/kotlin"):
    for d, _, fs in os.walk(os.path.join(root, base)):
        for f in fs:
            if f.endswith(".kt"):
                p = os.path.join(d, f); files[os.path.relpath(p, root)] = open(p, encoding="utf-8").read()
DECL = re.compile(r"^(?:(?:public|internal|private|data|sealed|abstract|open|enum|annotation|value|fun|inline|suspend|const|operator|infix|tailrec|expect|actual|@\w+(?:\([^)]*\))?)\s+)*(?:class|object|interface|typealias|fun|val|var)\s+(?:<[^>]*>\s*)?(?:[\w.<>?, ]+\.)?(\w+)", re.M)
def strip(s): return re.sub(r"//[^\n]*", "", re.sub(r"/\*.*?\*/", "", s, flags=re.S))
pkg, byname = {}, {}
for p, s in files.items():
    m = re.search(r"^package\s+([\w.]+)", s, re.M); pkg[p] = m.group(1) if m else ""
    for m in DECL.finditer(strip(s)): byname.setdefault((pkg[p], m.group(1)), set()).add(p)
def refs(p):
    s = files[p]; out = set()
    for m in re.finditer(r"^import\s+([\w.]+)", s, re.M):
        parts = m.group(1).split(".")
        for c in range(len(parts) - 1, 2, -1):
            hit = byname.get((".".join(parts[:c]), parts[c]))
            if hit: out |= hit; break
    words = set(re.findall(r"\b[A-Za-z_]\w*\b", strip(s)))
    for (k, n), ps in byname.items():
        if k == pkg[p] and n in words: out |= ps
    out.discard(p); return out
name = lambda p: os.path.basename(p)[:-3]
todo = [p for p in files if name(p) in seeds]; g = {}
while todo:
    p = todo.pop()
    if p in g: continue
    g[p] = set() if name(p) in cut else refs(p)
    todo += [q for q in g[p] if q not in g]
layer = {}; left = dict(g); n = 0
while left:
    ready = [p for p in left if all(q in layer for q in left[p])]
    cyc = not ready
    if cyc:  # a cycle: take the files with the fewest unresolved references together
        k = min(len([q for q in left[p] if q not in layer]) for p in left)
        ready = [p for p in left if len([q for q in left[p] if q not in layer]) == k]
    for p in ready: layer[p] = (n, cyc)
    for p in ready: del left[p]
    n += 1
short = lambda p: p.replace("app/src/main/java/com/zynergylabs/forager/app/", "").replace("shared/src/commonMain/kotlin/com/zynergylabs/forager/app/", "[shared] ")
print(f"files: {len(g)}; cut (not followed): {sorted(cut)}")
for p in sorted(g, key=lambda x: (layer[x][0], x)):
    internals = sorted(set(re.findall(r"^\s*internal\s+(?:\w+\s+)*?(?:class|object|fun|val|var|const val|interface)\s+(?:[\w.<>?]+\.)?(\w+)", strip(files[p]), re.M)))
    print(f"{layer[p][0]}{'*' if layer[p][1] else ''}\t{files[p].count(chr(10))}\t{short(p)}\t{'CUT' if name(p) in cut else ''}\tinternal: {','.join(internals) or '-'}")
