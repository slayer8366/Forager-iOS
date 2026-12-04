#!/usr/bin/env python3
"""Reads the app's stdout from a g-location launch (LocationRun.kt) and gates G's simulator evidence.

    tools/g-location-check.py route <stdout> [--min-background-span-s N] [--max-background-gap-s N]
    tools/g-location-check.py denied <stdout>
    tools/g-location-check.py --self-test

route: fails unless there are fixes in the active (foreground) state and in the background; every fix's number follows the
one before and its timestamp is later than the one before (in order); the background fixes span at least N seconds of
their own timestamps (default 150) with no gap between consecutive background fixes over N seconds (default 10); and there
is no 'G: denied' or 'G: failed' line. Prints counts and the set of each field's values, not gating.

denied: fails unless there is exactly one 'G: denied' line, then a 'G: completed' line after it, and no 'G: fix'.

--self-test: the checks on made-up outputs, each control expected to fail; exits 1 if any verdict is not the expected one.
Exit codes: 0 pass, 1 fail, 2 usage. Dispatch 2026-12-03-location-adapter-ios (RECORD -281). Standard library only.
"""
import sys

FIX = "G: fix"
COLS = ["tag", "n", "state", "received", "timestamp", "lat", "lng", "hacc", "vacc", "alt", "speed", "speedacc",
        "course", "courseacc", "simulated"]


def parse(lines):
    fixes, other = [], []
    for line in lines:
        line = line.rstrip("\n")
        if line.startswith(FIX + "\t"):
            parts = line.split("\t")
            if len(parts) != len(COLS):
                other.append(("malformed", line))
                continue
            row = dict(zip(COLS, parts))
            row["n"] = int(row["n"])
            row["timestamp"] = int(row["timestamp"])
            row["received"] = int(row["received"])
            fixes.append(row)
        elif line.startswith("G: "):
            other.append((line.split(" ")[1], line))
    return fixes, other


def check_route(lines, min_span_s=150.0, max_gap_s=10.0, out=print):
    fixes, other = parse(lines)
    fail = []
    active = [f for f in fixes if f["state"] == "active"]
    background = [f for f in fixes if f["state"] == "background"]
    out(f"fixes {len(fixes)}: active {len(active)}, inactive {sum(f['state'] == 'inactive' for f in fixes)}, "
        f"background {len(background)}")
    if not active:
        fail.append("no fix in the active (foreground) state")
    if not background:
        fail.append("no fix in the background")
    for prev, cur in zip(fixes, fixes[1:]):
        if cur["n"] != prev["n"] + 1:
            fail.append(f"fix {cur['n']} follows fix {prev['n']}")
        if cur["timestamp"] <= prev["timestamp"]:
            fail.append(f"fix {cur['n']}'s timestamp {cur['timestamp']} is not later than fix {prev['n']}'s {prev['timestamp']}")
    if fixes and fixes[0]["n"] != 1:
        fail.append(f"the first fix is number {fixes[0]['n']}, not 1")
    if background:
        span = (background[-1]["timestamp"] - background[0]["timestamp"]) / 1000.0
        gaps = [(b["timestamp"] - a["timestamp"]) / 1000.0 for a, b in zip(background, background[1:])]
        biggest = max(gaps) if gaps else 0.0
        out(f"background fixes span {span:.3f} s of their own timestamps; largest gap {biggest:.3f} s")
        if span < min_span_s:
            fail.append(f"the background fixes span {span:.3f} s, under {min_span_s} s")
        if biggest > max_gap_s:
            fail.append(f"a gap of {biggest:.3f} s between background fixes, over {max_gap_s} s")
    for kind, line in other:
        if kind in ("denied", "failed", "malformed"):
            fail.append(f"a '{kind}' line: {line}")
    # Printed, not gating: what the simulated fixes carry.
    with_ms = sum(f["timestamp"] % 1000 != 0 for f in fixes)
    out(f"timestamps with a non-zero millisecond part: {with_ms} of {len(fixes)}")
    for col in ("hacc", "vacc", "alt", "speed", "speedacc", "course", "courseacc", "simulated"):
        values = sorted({f[col] for f in fixes})
        shown = values if len(values) <= 6 else values[:3] + ["..."] + values[-2:]
        out(f"{col}: {len(values)} distinct: {', '.join(shown)}")
    for message in fail:
        out(f"FAIL: {message}")
    return not fail


def check_denied(lines, out=print):
    fixes, other = parse(lines)
    kinds = [k for k, _ in other]
    fail = []
    out(f"fixes {len(fixes)}; G lines: {', '.join(line for _, line in other) or 'none'}")
    if fixes:
        fail.append(f"{len(fixes)} fix line(s)")
    if kinds.count("denied") != 1:
        fail.append(f"{kinds.count('denied')} 'G: denied' lines, expected 1")
    elif "completed" not in kinds[kinds.index("denied"):]:
        fail.append("no 'G: completed' line after the denial")
    for message in fail:
        out(f"FAIL: {message}")
    return not fail


def _fix(n, state, t):
    return "\t".join([FIX, str(n), state, str(t), str(t), "40.78", "-73.968", "5.0", "null", "null", "1.4", "null",
                      "90.0", "null", "true"])


def self_test():
    quiet = lambda *_: None
    good = ["G: launched with g-location"] + [_fix(i + 1, "active", 1000 + i * 1000) for i in range(5)] + \
        [_fix(i + 6, "background", 6000 + i * 1000) for i in range(200)]
    cases = [
        ("route: a good run", check_route(good, out=quiet), True),
        ("route: control, out of order", check_route(good[:3] + [good[4], good[3]] + good[5:], out=quiet), False),
        ("route: control, a repeated timestamp", check_route(good[:-1] + [_fix(205, "background", 6000 + 198 * 1000)],
                                                            out=quiet), False),
        ("route: control, no background", check_route(good[:6], out=quiet), False),
        ("route: control, background too short", check_route(good[:60], out=quiet), False),
        ("route: control, a 30 s gap", check_route(good[:100] + [_fix(n, "background", t + 30000) for n, t in
                                                                 ((int(l.split('\t')[1]), int(l.split('\t')[4])) for l in good[100:])],
                                                   out=quiet), False),
        ("route: control, a failed line", check_route(good + ["G: failed kCLErrorDomain 2 x"], out=quiet), False),
        ("denied: a good run", check_denied(["G: launched with g-location", "G: denied DENIED", "G: completed"], out=quiet), True),
        ("denied: control, a fix", check_denied(["G: denied DENIED", _fix(1, "active", 1000), "G: completed"], out=quiet), False),
        ("denied: control, two denials", check_denied(["G: denied DENIED", "G: denied DENIED", "G: completed"], out=quiet), False),
        ("denied: control, not completed", check_denied(["G: denied DENIED"], out=quiet), False),
    ]
    bad = 0
    for name, got, want in cases:
        ok = got == want
        bad += not ok
        print(f"{'OK' if ok else 'FAIL'}: {name}: verdict {'pass' if got else 'fail'}, expected {'pass' if want else 'fail'}")
    return bad == 0


def main(argv):
    if argv[1:] == ["--self-test"]:
        return 0 if self_test() else 1
    if len(argv) < 3 or argv[1] not in ("route", "denied"):
        print(__doc__)
        return 2
    with open(argv[2], encoding="utf-8", errors="replace") as f:
        lines = f.readlines()
    if argv[1] == "denied":
        return 0 if check_denied(lines) else 1
    opts = dict(zip(argv[3::2], argv[4::2]))
    ok = check_route(lines, float(opts.get("--min-background-span-s", 150)), float(opts.get("--max-background-gap-s", 10)))
    return 0 if ok else 1


if __name__ == "__main__":
    sys.exit(main(sys.argv))
