#!/usr/bin/env python3
"""Probe B: compares a Room-exported schema JSON with Android's, field by field.

    schema-compare.py <android 24.json> <exported 24.json> [<another exported 24.json> ...]

Prints every JSON path whose value differs, and the identity hashes. Exit 0 only when the identity hashes are equal and
nothing differs; a byte comparison is printed too, so a difference only in layout is seen as such.
"""
import json
import sys


def walk(a, b, path, out):
    if type(a) is not type(b):
        out.append((path, a, b))
    elif isinstance(a, dict):
        for k in sorted(set(a) | set(b)):
            if k not in a or k not in b:
                out.append((f"{path}.{k}", a.get(k, "<absent>"), b.get(k, "<absent>")))
            else:
                walk(a[k], b[k], f"{path}.{k}", out)
    elif isinstance(a, list):
        if len(a) != len(b):
            out.append((f"{path}[len]", len(a), len(b)))
        for i, (x, y) in enumerate(zip(a, b)):
            walk(x, y, f"{path}[{i}]", out)
    elif a != b:
        out.append((path, a, b))


def main():
    android = sys.argv[1]
    a_bytes = open(android, "rb").read()
    a = json.loads(a_bytes)
    ok = True
    for exported in sys.argv[2:]:
        e_bytes = open(exported, "rb").read()
        e = json.loads(e_bytes)
        diffs = []
        walk(a, e, "$", diffs)
        ah, eh = a["database"]["identityHash"], e["database"]["identityHash"]
        print(f"== {exported}")
        print(f"identityHash: Android {ah}, exported {eh}: {'EQUAL' if ah == eh else 'DIFFERENT'}")
        print(f"bytes: {'EQUAL' if a_bytes == e_bytes else 'DIFFERENT'} ({len(a_bytes)} and {len(e_bytes)})")
        print(f"JSON values differing: {len(diffs)}")
        for p, x, y in diffs:
            print(f"  {p}: Android {x!r} / exported {y!r}")
        ok = ok and ah == eh and not diffs
    print("OK: every exported schema equals Android's in every JSON value" if ok else "DIFFERENT: see above")
    sys.exit(0 if ok else 1)


if __name__ == "__main__":
    main()
