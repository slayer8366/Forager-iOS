#!/usr/bin/env python3
"""Compares the cross-platform comparison's output on the JVM and on the iOS simulator (dispatch
2026-12-02-shared-third-piece-build-ios; the owner's "Tolerance + decisions (Recommended)", RECORD -246).

    tools/shared-compare.py <jvm-results-dir> <ios-results-dir>
    tools/shared-compare.py --controls <jvm-results-dir>

Reads the COMPARE lines CrossPlatformComparisonTest prints into its JUnit XML in each folder. Fails (exit 1) unless both
hold the same rows, as many as the COMPARE-COUNT line says and exactly EXPECTED_ROWS; every altitude (raw bits in hex) within
1e-6 degree of the other side's; every night decision equal; every crossing null on both sides or a millisecond on both,
within 1000 ms. Every difference is a FAIL line naming the row and the field.

--controls feeds the comparison the JVM's rows against three planted copies of them, each changed in one row: an
altitude moved by 2e-6 degree, a crossing moved by 1001 ms, a night decision flipped. It exits 0 only if each plant is
refused with a FAIL line naming its field, and the unplanted rows against themselves are OK (a positive control).
SF-5 (RECORD -255): it also writes the JVM's rows less one place's, the same on both sides with COMPARE-COUNT to match
(a shrunk `places` list), and runs the comparison itself on them: it must be refused with a FAIL line on the row count,
while the JVM's whole file against itself is OK.
Exit 2 on a usage error. Every line is printed before the exit.
"""
import contextlib
import io
import pathlib
import struct
import sys
import tempfile
import xml.etree.ElementTree as ET

CLASS = "com.zynergylabs.forager.app.domain.CrossPlatformComparisonTest"
ALTITUDE_TOLERANCE = 1e-6
CROSSING_TOLERANCE_MS = 1000
# SF-5 (RECORD -255, the owner's "Fix 1, 3, 5, then merge both"): the rows the comparison must read on each target, 6
# dates x 16 instants x 8 places in CrossPlatformComparisonTest. Stated here only, so a shrunk list is red, not a smaller
# green; a change to the test's lists changes this line in the same commit.
EXPECTED_ROWS = 768


def read(results):
    path = pathlib.Path(results) / f"TEST-{CLASS}.xml"
    if not path.is_file():
        return None, f"no {path}"
    text = "\n".join(e.text or "" for e in ET.parse(path).getroot().iter() if e.tag in ("system-out", "testsuite", "testcase"))
    rows, count = {}, None
    for line in text.splitlines():
        line = line.strip()
        if line.startswith("COMPARE-COUNT|"):
            count = int(line.split("|", 1)[1])
        elif line.startswith("COMPARE|"):
            parts = line.split("|")
            key = f"{parts[1]} | {parts[2]}"
            if key in rows:
                return None, f"row {key} twice in {path}"
            rows[key] = dict(p.split("=", 1) for p in parts[3:])
    if count is None or count != len(rows) or count == 0:
        return None, f"{path}: {len(rows)} rows against COMPARE-COUNT {count}"
    if len(rows) != EXPECTED_ROWS:
        return None, f"{path}: {len(rows)} rows, not the {EXPECTED_ROWS} the comparison is pinned to (EXPECTED_ROWS, RECORD -255)"
    return rows, str(path)


def bits_to_double(hexbits):
    return struct.unpack(">d", int(hexbits, 16).to_bytes(8, "big"))[0]


def compare(a, b, name_a, name_b):
    fails = []
    for key in sorted(set(a) ^ set(b)):
        fails.append(f"FAIL: row {key} is on one side only")
    largest_altitude, largest_crossing, differing_bits = 0.0, 0, 0
    for key in sorted(set(a) & set(b)):
        ra, rb = a[key], b[key]
        if set(ra) != set(rb):
            fails.append(f"FAIL: {key}: fields differ, {sorted(ra)} against {sorted(rb)}")
            continue
        for field in sorted(ra):
            va, vb = ra[field], rb[field]
            if field == "altitude":
                if va != vb:
                    differing_bits += 1
                da, db = bits_to_double(va), bits_to_double(vb)
                diff = abs(da - db)
                largest_altitude = max(largest_altitude, diff)
                if not diff <= ALTITUDE_TOLERANCE:
                    fails.append(f"FAIL: {key}: altitude {da!r} ({name_a}) against {db!r} ({name_b}), {diff:.3g} degree apart, past {ALTITUDE_TOLERANCE}")
            elif field == "night":
                if va != vb:
                    fails.append(f"FAIL: {key}: night {va} ({name_a}) against {vb} ({name_b})")
            elif field.startswith(("next_", "previous_")):
                if (va == "null") != (vb == "null"):
                    fails.append(f"FAIL: {key}: {field} {va} ({name_a}) against {vb} ({name_b}), null on one side only")
                elif va != "null":
                    diff = abs(int(va) - int(vb))
                    largest_crossing = max(largest_crossing, diff)
                    if diff > CROSSING_TOLERANCE_MS:
                        fails.append(f"FAIL: {key}: {field} {va} ({name_a}) against {vb} ({name_b}), {diff} ms apart, past {CROSSING_TOLERANCE_MS}")
            else:
                fails.append(f"FAIL: {key}: unknown field {field}")
    summary = (f"{len(set(a) & set(b))} rows compared; altitudes with different bits: {differing_bits}; largest altitude "
               f"difference {largest_altitude:.3g} degree; largest crossing difference {largest_crossing} ms")
    return fails, summary


def controls(jvm):
    rows, where = read(jvm)
    if rows is None:
        print(f"FAIL: {where}")
        return 1
    status = 0
    fails, summary = compare(rows, rows, "jvm", "jvm")
    if fails:
        print("FAIL: the positive control (the JVM's rows against themselves) was not OK")
        status = 1
    else:
        print(f"OK: the positive control: {summary}")
    keys = sorted(rows)
    with_crossing = next(k for k in keys if rows[k]["next_sunset"] != "null")

    def planted(key, field, change):
        copy = {k: dict(v) for k, v in rows.items()}
        copy[key][field] = change(copy[key][field])
        return copy

    def moved_altitude(hexbits):
        return format(struct.unpack(">Q", struct.pack(">d", bits_to_double(hexbits) + 2e-6))[0], "x")

    plants = [
        ("an altitude moved by 2e-6 degree", keys[0], "altitude", moved_altitude, ": altitude "),
        ("a crossing moved by 1001 ms", with_crossing, "next_sunset", lambda v: str(int(v) + 1001), ": next_sunset "),
        ("a night decision flipped", keys[0], "night", lambda v: "false" if v == "true" else "true", ": night "),
    ]
    for name, key, field, change, want in plants:
        fails, _ = compare(rows, planted(key, field, change), "jvm", "planted")
        for line in fails:
            print(f"  {line}")
        if len(fails) == 1 and key in fails[0] and want in fails[0]:
            print(f"OK: the control '{name}' was refused: {fails[0]}")
        else:
            print(f"FAIL: the control '{name}' was not refused as it must be (expected one FAIL line for {key} holding '{want.strip()}')")
            status = 1
    return status | shrunk_control(jvm, rows)


def run_main(argv):
    out = io.StringIO()
    with contextlib.redirect_stdout(out):
        code = main(argv)
    for line in out.getvalue().splitlines():
        print(f"  {line}")
    return code, out.getvalue().splitlines()


def shrunk_control(jvm, rows):
    """SF-5: the comparison run on the JVM's whole file against itself must be OK, and on a shrunk row set (one place's
    rows dropped on both sides, COMPARE-COUNT matching) must be refused on the row count."""
    status = 0
    code, _ = run_main([jvm, jvm])
    if code == 0:
        print(f"OK: the row-count positive control: the JVM's whole file ({len(rows)} rows) against itself passed")
    else:
        print(f"FAIL: the row-count positive control: the JVM's whole file ({len(rows)} rows) against itself did not pass (exit {code})")
        status = 1
    dropped = sorted({k.split(" | ", 1)[1] for k in rows})[-1]
    kept = [k for k in sorted(rows) if k.split(" | ", 1)[1] != dropped]
    lines = [f"COMPARE|{k.replace(' | ', '|', 1)}|" + "|".join(f"{f}={v}" for f, v in rows[k].items()) for k in kept]
    lines.append(f"COMPARE-COUNT|{len(kept)}")
    with tempfile.TemporaryDirectory() as work:
        for side in ("jvm", "ios"):
            folder = pathlib.Path(work) / side
            folder.mkdir()
            suite = ET.Element("testsuite", name=CLASS, tests="1")
            ET.SubElement(suite, "testcase", name="shrunk", classname=CLASS)
            ET.SubElement(suite, "system-out").text = "\n".join(lines) + "\n"
            ET.ElementTree(suite).write(folder / f"TEST-{CLASS}.xml", encoding="utf-8", xml_declaration=True)
        code, out = run_main([str(pathlib.Path(work) / "jvm"), str(pathlib.Path(work) / "ios")])
    name = f"a shrunk row set, the place '{dropped}' dropped on both sides ({len(kept)} rows, COMPARE-COUNT {len(kept)})"
    line = next((l for l in out if l.startswith("FAIL: ") and "rows, not the " in l), None)
    if code == 1 and line:
        print(f"OK: the control '{name}' was refused: {line}")
    else:
        print(f"FAIL: the control '{name}' was not refused as it must be (exit {code}; expected a FAIL line holding 'rows, not the ')")
        status = 1
    return status


def main(argv):
    if len(argv) == 2 and argv[0] == "--controls":
        return controls(argv[1])
    if len(argv) != 2 or argv[0].startswith("--"):
        print(__doc__.split("\n\n")[1])
        return 2
    jvm, jvm_where = read(argv[0])
    ios, ios_where = read(argv[1])
    if jvm is None or ios is None:
        for where in (w for r, w in ((jvm, jvm_where), (ios, ios_where)) if r is None):
            print(f"FAIL: {where}")
        return 1
    fails, summary = compare(jvm, ios, "jvm", "iosSimulatorArm64")
    for line in fails:
        print(line)
    print(summary)
    if fails:
        print(f"FAIL: {len(fails)} difference(s) past the owner's tolerances between the JVM and the iOS simulator")
        return 1
    print("OK: the JVM and the iOS simulator agree within the owner's tolerances, every decision and null exactly (simulator-checked)")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
