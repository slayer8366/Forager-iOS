#!/usr/bin/env python3
"""JVM-only constructs with and without imports, per file in a closure listing (dispatch 2026-12-02 R-1, question 1).

Usage: python3 jvmscan.py <forager-checkout> <closure-*.txt>...
For each file named in the closure listings: non-portable imports, and import-free JVM-only calls found by pattern
after comments are stripped. The patterns are a list, not a compiler: a hit is a line to read, a miss is not proof.
"""
import re, sys, os
root = sys.argv[1]; paths = set()
for listing in sys.argv[2:]:
    for line in open(listing):
        parts = line.rstrip("\n").split("\t")
        if len(parts) == 4: paths.add(parts[2])
PAT = [("synchronized", r"\bsynchronized\s*\("), ("Math.", r"\bMath\.\w+"), ("System.", r"\bSystem\.\w+"),
       ("String.format/.format(", r"String\.format|\"\.format\(|\.format\("), ("@Volatile", r"@Volatile"),
       ("@Synchronized", r"@Synchronized"), ("@Throws", r"@Throws"), ("@Jvm*", r"@Jvm\w+"),
       ("java./javax. inline", r"(?<![\w.])javax?\.\w+\.\w+"), ("android. inline", r"(?<![\w.])android\.\w+\.\w+"),
       ("::class.java", r"::class\.java"), ("Thread", r"\bThread\b"), ("UUID", r"\bUUID\b"), ("Locale", r"\bLocale\b"),
       ("Dispatchers.IO", r"Dispatchers\.IO"), ("runBlocking", r"\brunBlocking\b"), ("Any() lock", r"=\s*Any\(\)")]
PORT = ("kotlin.", "kotlinx.coroutines", "kotlinx.serialization", "kotlinx.datetime", "com.zynergylabs.")
clean = blocked = 0
for p in sorted(paths):
    s = open(os.path.join(root, p), encoding="utf-8").read()
    imps = sorted({m.group(1) for m in re.finditer(r"^import\s+([\w.]+)", s, re.M) if not m.group(1).startswith(PORT)})
    body = re.sub(r"/\*.*?\*/", "", s, flags=re.S); body = re.sub(r"//[^\n]*", "", body)
    body = re.sub(r"^import[^\n]*", "", body, flags=re.M)
    hits = [f"{n} x{len(re.findall(rx, body))}" for n, rx in PAT if re.search(rx, body)]
    if imps or hits: blocked += 1
    else: clean += 1
    print(f"{s.count(chr(10))}\t{p.replace('app/src/main/java/com/zynergylabs/forager/app/','')}\t{';'.join(imps) or '-'}\t{'; '.join(hits) or '-'}")
print(f"# files {len(paths)}: no hit {clean}, at least one hit {blocked}")
