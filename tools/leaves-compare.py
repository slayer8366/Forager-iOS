#!/usr/bin/env python3
"""Compares the leaves' cross-platform comparison on the JVM and on the iOS simulator (dispatch
2026-12-03-shared-leaves-ios; the owner's "Tolerance + decisions (Recommended)", RECORD -246, as the planner carries it).

    tools/leaves-compare.py <jvm-results-dir> <ios-results-dir>
    tools/leaves-compare.py --controls <jvm-results-dir>

Reads the LEAVES lines LeavesComparisonTest prints into its JUnit XML in each folder. Each line is kind|key|fields; a
field's name says how it is compared:
  m_  metres, a double's raw bits in hex: within 1e-8 m (the owner, RECORD -278: tightened from 1e-6 m);
  d_  degrees, raw bits: within 1e-9 degree;
  b_  a bearing in degrees, raw bits: within 1e-9 degree on the circle (359.9999999995 and 0.0000000002 are close);
  dl_ a list of degrees, raw bits, comma-separated: the same length, each within 1e-9 degree;
  i_  an integer: exactly;
  r_  a route, comma-separated indices: exactly, order included.
Fails (exit 1) unless both files hold the same keys, as many as their LEAVES-COUNT line says and exactly EXPECTED_ROWS, with
the same fields, every field within its rule. Tolerances: docs/audits/2026-12-03-shared-leaves-ios.md, section 3.

--controls compares the JVM's rows against planted copies, each changed in one row: a metres value moved by 2e-8 m, a
degrees value by 2e-9 degree, a bearing by 2e-9 degree across 0/360, a route with two entries swapped, a joinsOnRoute
changed by one, a field missing from one side's row, a key present on one side only. Each must be refused with a FAIL line
naming it. Positive controls (the rows against themselves, a metres value moved by 5e-9 m, and a bearing moved by 5e-10
degree across 0/360) must pass. Every comparison prints the largest difference per field kind (metres, box degrees,
bearings on the circle, ring lists) and the count of fields whose bits differ per kind (RECORD -278: "Print all"). Then the row count: the JVM's rows less one key on both sides,
LEAVES-COUNT to match, must be refused on the count. Exit 2 on a usage error. Every line is printed before the exit.
"""
import contextlib
import io
import pathlib
import struct
import sys
import tempfile
import xml.etree.ElementTree as ET

CLASS = "com.zynergylabs.forager.app.domain.LeavesComparisonTest"
METERS_TOLERANCE = 1e-8
DEGREES_TOLERANCE = 1e-9
# 6 x 5 places x (7 pairs + 4 boxes + 2 rings), 13 latitudes, 3,000 walks: LeavesComparisonTest.EXPECTED_LINES. Stated here
# too, so a shrunk list is red, not a smaller green; a change to the test's lists changes this line in the same commit.
EXPECTED_ROWS = 6 * 5 * (7 + 4 + 2) + 13 + 3000


def from_bits(h):
    return struct.unpack(">d", int(h, 16).to_bytes(8, "big"))[0]


def to_bits(x):
    return format(struct.unpack(">Q", struct.pack(">d", x))[0], "x")


def parse(text, where):
    rows, count = {}, None
    for line in text.splitlines():
        line = line.strip()
        if line.startswith("LEAVES-COUNT|"):
            count = int(line.split("|", 1)[1])
        elif line.startswith("LEAVES|"):
            parts = line.split("|")
            key = f"{parts[1]} | {parts[2]}"
            if key in rows:
                return None, f"row {key} twice in {where}"
            rows[key] = dict(p.split("=", 1) for p in parts[3:])
    if count is None or count != len(rows) or count == 0:
        return None, f"{where}: {len(rows)} rows against LEAVES-COUNT {count}"
    if len(rows) != EXPECTED_ROWS:
        return None, f"{where}: {len(rows)} rows, not the {EXPECTED_ROWS} the comparison is pinned to (EXPECTED_ROWS)"
    return rows, where


def read(results):
    path = pathlib.Path(results) / f"TEST-{CLASS}.xml"
    if not path.is_file():
        return None, f"no {path}"
    text = "\n".join(e.text or "" for e in ET.parse(path).getroot().iter() if e.tag in ("system-out", "testsuite", "testcase"))
    return parse(text, str(path))


def field_fails(key, name, a, b):
    """FAIL lines for one field, JVM value a against simulator value b."""
    where = f"{key}: {name}"
    if name.startswith("m_") or name.startswith("d_"):
        tol = METERS_TOLERANCE if name.startswith("m_") else DEGREES_TOLERANCE
        x, y = from_bits(a), from_bits(b)
        if not abs(x - y) <= tol:
            return [f"FAIL: {where} {x!r} (jvm) against {y!r} (simulator), {abs(x - y)!r} apart, past {tol}"]
    elif name.startswith("b_"):
        x, y = from_bits(a), from_bits(b)
        d = abs(x - y) % 360.0
        d = min(d, 360.0 - d)
        if not d <= DEGREES_TOLERANCE:
            return [f"FAIL: {where} {x!r} (jvm) against {y!r} (simulator), {d!r} apart on the circle, past {DEGREES_TOLERANCE}"]
    elif name.startswith("dl_"):
        xs, ys = a.split(","), b.split(",")
        if len(xs) != len(ys):
            return [f"FAIL: {where} {len(xs)} values (jvm) against {len(ys)} (simulator)"]
        out = []
        for i, (p, q) in enumerate(zip(xs, ys)):
            x, y = from_bits(p), from_bits(q)
            if not abs(x - y) <= DEGREES_TOLERANCE:
                out.append(f"FAIL: {where}[{i}] {x!r} (jvm) against {y!r} (simulator), {abs(x - y)!r} apart, past {DEGREES_TOLERANCE}")
        return out
    elif name.startswith("i_") or name.startswith("r_"):
        if a != b:
            return [f"FAIL: {where} {a} (jvm) against {b} (simulator), must be equal"]
    else:
        return [f"FAIL: {where} has no comparison rule (field prefix)"]
    return []


KINDS = {"m_": "metres (m)", "d_": "box degrees", "b_": "bearings on the circle (degree)", "dl": "ring lists (degree)",
         "i_": "integers", "r_": "routes"}


def difference(name, a, b):
    """The largest absolute difference between two values of a field (0.0 for exact kinds when equal, 1.0 when not)."""
    if name.startswith("m_") or name.startswith("d_"):
        return abs(from_bits(a) - from_bits(b))
    if name.startswith("b_"):
        d = abs(from_bits(a) - from_bits(b)) % 360.0
        return min(d, 360.0 - d)
    if name.startswith("dl_"):
        xs, ys = a.split(","), b.split(",")
        if len(xs) != len(ys):
            return float("inf")
        return max((abs(from_bits(p) - from_bits(q)) for p, q in zip(xs, ys)), default=0.0)
    return 0.0 if a == b else 1.0


def compare(jvm, ios):
    """(FAIL lines, {kind: [largest difference, fields compared, fields whose text differs]})."""
    fails, stats = [], {k: [0.0, 0, 0] for k in KINDS}
    for key in sorted(set(jvm) | set(ios)):
        if key not in jvm or key not in ios:
            fails.append(f"FAIL: row {key} only on the {'jvm' if key in jvm else 'simulator'}")
            continue
        a, b = jvm[key], ios[key]
        if set(a) != set(b):
            fails.append(f"FAIL: row {key} has fields {sorted(a)} (jvm) against {sorted(b)} (simulator)")
            continue
        for name in sorted(a):
            fails += field_fails(key, name, a[name], b[name])
            kind = name[:2]
            if kind in stats:
                st = stats[kind]
                st[0] = max(st[0], difference(name, a[name], b[name]))
                st[1] += 1
                st[2] += a[name] != b[name]
    return fails, stats


def print_stats(stats):
    for kind, label in KINDS.items():
        largest, n, differing = stats[kind]
        print(f"  {label}: {n} fields, {differing} with different bits or text, largest difference {largest!r}")


def run(jvm_dir, ios_dir):
    jvm, where_j = read(jvm_dir)
    ios, where_i = read(ios_dir)
    if jvm is None or ios is None:
        for w in (where_j if jvm is None else None, where_i if ios is None else None):
            if w:
                print(f"FAIL: {w}")
        return 1
    fails, stats = compare(jvm, ios)
    for f in fails:
        print(f)
    print(f"rows: {len(jvm)}; per field kind:")
    print_stats(stats)
    if fails:
        print(f"FAIL: {len(fails)} differences past the owner's tolerances or in a decision")
        return 1
    print("OK: the JVM and the iOS simulator agree within 1e-8 m and 1e-9 degree, every decision and route exactly "
          "(simulator-checked)")
    return 0


def controls(jvm_dir):
    jvm, where = read(jvm_dir)
    if jvm is None:
        print(f"FAIL: {where}")
        return 1
    status = 0

    def first(kind, field):
        for key in sorted(jvm):
            if key.startswith(kind + " |") and field in jvm[key]:
                return key
        raise SystemExit(f"FAIL: no {kind} row with {field}")

    def planted(key, field, value):
        rows = {k: dict(v) for k, v in jvm.items()}
        rows[key][field] = value
        return rows

    def expect(name, rows, want):
        nonlocal status
        fails, *_ = compare(jvm, rows)
        hit = [f for f in fails if want in f]
        if hit and len(fails) == 1:
            print(f"OK: the control '{name}' was refused: {hit[0][:300]}")
        else:
            print(f"FAIL: the control '{name}' was not refused as it must be ({len(fails)} FAIL lines; wanted one holding {want!r})")
            status = 1

    k = first("pair", "m_meters")
    expect("metres moved by 2e-8 m", planted(k, "m_meters", to_bits(from_bits(jvm[k]["m_meters"]) + 2e-8)), "m_meters")
    fails, *_ = compare(jvm, planted(k, "m_meters", to_bits(from_bits(jvm[k]["m_meters"]) + 5e-9)))
    if not fails:
        print("OK: the positive control: a metres value moved by 5e-9 m passed")
    else:
        print(f"FAIL: the positive control: a metres value moved by 5e-9 m was refused: {fails[0]}")
        status = 1
    k = first("box", "d_north")
    expect("degrees moved by 2e-9", planted(k, "d_north", to_bits(from_bits(jvm[k]["d_north"]) + 2e-9)), "d_north")
    k = first("pair", "b_bearing")
    near_zero = to_bits(359.9999999995)
    across = {kk: dict(v) for kk, v in jvm.items()}
    across[k]["b_bearing"] = near_zero
    base = {kk: dict(v) for kk, v in jvm.items()}
    base[k]["b_bearing"] = to_bits(0.0000000015)  # 2e-9 from 359.9999999995 across 0/360
    fails, *_ = compare(across, base)
    if len(fails) == 1 and "b_bearing" in fails[0]:
        print(f"OK: the control 'a bearing moved by 2e-9 across 0/360' was refused: {fails[0][:300]}")
    else:
        print(f"FAIL: the control 'a bearing moved by 2e-9 across 0/360' was not refused as it must be ({len(fails)} FAIL lines)")
        status = 1
    base[k]["b_bearing"] = to_bits(0.0)  # 5e-10 from 359.9999999995 across 0/360: within tolerance
    fails, *_ = compare(across, base)
    if not fails:
        print("OK: the positive control: a bearing 5e-10 degree away across 0/360 passed")
    else:
        print(f"FAIL: the positive control: a bearing 5e-10 degree away across 0/360 was refused: {fails[0]}")
        status = 1
    k = next(key for key in sorted(jvm) if key.startswith("walk |") and len(jvm[key]["r_route"].split(",")) >= 3)
    route = jvm[k]["r_route"].split(",")
    route[1], route[2] = route[2], route[1]
    expect("two route entries swapped", planted(k, "r_route", ",".join(route)), "r_route")
    k = first("walk", "i_joinsOnRoute")
    expect("joinsOnRoute changed by one", planted(k, "i_joinsOnRoute", str(int(jvm[k]["i_joinsOnRoute"]) + 1)), "i_joinsOnRoute")
    k = first("walk", "i_joins")
    missing = {kk: dict(v) for kk, v in jvm.items()}
    del missing[k]["i_joins"]
    expect("a field missing from one side's row", missing, "has fields")
    renamed = {kk: dict(v) for kk, v in jvm.items()}
    renamed[k + " (renamed)"] = renamed.pop(k)
    fails, *_ = compare(jvm, renamed)
    if len(fails) == 2 and all("only on the" in f for f in fails):
        print(f"OK: the control 'a key on one side only' was refused: {fails[0][:200]}")
    else:
        print(f"FAIL: the control 'a key on one side only' was not refused as it must be ({len(fails)} FAIL lines)")
        status = 1
    fails, *_ = compare(jvm, jvm)
    if fails:
        print(f"FAIL: the positive control: the JVM's rows against themselves gave {len(fails)} FAIL lines")
        status = 1
    else:
        print(f"OK: the positive control: the JVM's {len(jvm)} rows against themselves passed")
    # The row count: one key dropped on both sides, the count line to match.
    drop = sorted(jvm)[0]
    with tempfile.TemporaryDirectory() as d:
        lines = [f"LEAVES|{k.split(' | ', 1)[0]}|{k.split(' | ', 1)[1]}|" + "|".join(f"{n}={v}" for n, v in jvm[k].items())
                 for k in sorted(jvm) if k != drop]
        body = "\n".join(lines + [f"LEAVES-COUNT|{len(lines)}"])
        for side in ("jvm", "ios"):
            p = pathlib.Path(d, side)
            p.mkdir()
            (p / f"TEST-{CLASS}.xml").write_text(
                f'<testsuite name="{CLASS}"><system-out><![CDATA[{body}]]></system-out></testsuite>', encoding="utf-8")
        out = io.StringIO()
        with contextlib.redirect_stdout(out):
            code = run(pathlib.Path(d, "jvm"), pathlib.Path(d, "ios"))
        text = out.getvalue()
        if code == 1 and "not the" in text and "EXPECTED_ROWS" in text:
            print(f"OK: the control 'a shrunk case list ({len(lines)} rows, LEAVES-COUNT {len(lines)}) on both sides' was refused on the row count")
        else:
            print(f"FAIL: the control 'a shrunk case list' was not refused on the row count (exit {code}): {text.strip()[:300]}")
            status = 1
    print("OK: every control of the leaves' comparison behaved" if status == 0 else "FAIL: a control of the leaves' comparison did not behave")
    return status


def main(argv):
    if len(argv) == 2 and argv[0] == "--controls":
        return controls(argv[1])
    if len(argv) == 2:
        return run(argv[0], argv[1])
    print(__doc__)
    return 2


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
