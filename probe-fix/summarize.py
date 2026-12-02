#!/usr/bin/env python3
"""Probe A: counts and ranges of each field in fixes.tsv, split by app state."""
import collections
import sys

rows, header = [], None
for line in open(sys.argv[1], encoding="utf-8"):
    line = line.rstrip("\n")
    if line.startswith("#"):
        print(line)
        continue
    cols = line.split("\t")
    if header is None:
        # The "# start" line prints UIBackgroundModes over several lines; the header is the line that starts "n<tab>".
        if cols[0] == "n" and "appState" in cols:
            header = cols
        else:
            print(f"# (continued) {line}")
        continue
    rows.append(dict(zip(header, cols)))
by = collections.defaultdict(list)
for r in rows:
    by[r["appState"]].append(r)
print(f"fixes: {len(rows)}; by app state: {', '.join(f'{k} {len(v)}' for k, v in by.items())}")
for state, rs in by.items():
    print(f"== {state}: {len(rs)} fixes")
    for field in ("timestampMillisPart", "horizontalAccuracy", "verticalAccuracy", "speed", "speedAccuracy", "course",
                  "courseAccuracy", "altitude", "ellipsoidalAltitude", "floor", "isSimulatedBySoftware",
                  "isProducedByAccessory"):
        vals = collections.Counter(r[field] for r in rs)
        shown = ", ".join(f"{v} x{n}" for v, n in vals.most_common(8))
        more = "" if len(vals) <= 8 else f" ... ({len(vals)} distinct)"
        print(f"  {field}: {shown}{more}")
    gaps = []
    for a, b in zip(rs, rs[1:]):
        gaps.append(round(float(b["timestampRaw"]) - float(a["timestampRaw"]), 3))
    print(f"  timestamp steps (s): {collections.Counter(gaps).most_common(6)}")
    lag = [round(float(r["receivedAt"]) - float(r["timestampRaw"]), 3) for r in rs]
    if lag:
        print(f"  receivedAt minus timestamp (s): min {min(lag)}, max {max(lag)}")
