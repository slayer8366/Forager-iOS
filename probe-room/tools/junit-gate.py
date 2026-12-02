#!/usr/bin/env python3
"""Probe B: OK only when the three SchemaProbeTest tests ran and passed in <results dir>; prints their PROBE lines."""
import pathlib
import sys
import xml.etree.ElementTree as ET

WANT = {
    "generatedIdentityHashForVersion24IsAndroids",
    "version4MigratesThroughAll21StepsAndValidatesAgainstAndroids24Json",
    "generatedDatabaseOpensAVersion4FileThroughAll21Migrations",
}
d = pathlib.Path(sys.argv[1])
seen, failed = {}, []
for f in sorted(d.glob("*.xml")):
    root = ET.parse(f).getroot()
    for out in root.iter("system-out"):
        for line in (out.text or "").splitlines():
            if line.startswith("PROBE"):
                print(line)
    for tc in root.iter("testcase"):
        name = tc.get("name").split("[")[0]
        bad = tc.find("failure") is not None or tc.find("error") is not None
        skipped = tc.find("skipped") is not None
        seen[name] = "skipped" if skipped else ("failed" if bad else "passed")
        if bad:
            el = tc.find("failure") if tc.find("failure") is not None else tc.find("error")
            failed.append(f"{name}: {(el.get('message') or '')[:400]}")
for n in sorted(WANT):
    print(f"{n}: {seen.get(n, 'NOT RUN')}")
for line in failed:
    print("FAILURE " + line)
ok = all(seen.get(n) == "passed" for n in WANT)
print(f"{'OK' if ok else 'FAILED'}: {sum(seen.get(n) == 'passed' for n in WANT)} of 3 passed in {d}")
sys.exit(0 if ok else 1)
