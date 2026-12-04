#!/usr/bin/env python3
"""Reads the app's stdout from a g-location launch (LocationRun.kt) and gates G's simulator evidence.

    tools/g-location-check.py route <stdout> [--min-background-span-s N] [--max-background-gap-s N]
    tools/g-location-check.py denied <stdout>
    tools/g-location-check.py --self-test

route: fails unless there are fixes in the active (foreground) state and in the background; every fix's number follows the
one before and its timestamp is later than the one before (in order); the background fixes span at least N seconds of
their own timestamps (default 150) with no gap between consecutive background fixes over N seconds (default 10); and there
is no 'G: denied' or 'G: failed' line. Prints counts and the set of each field's values, not gating.
The shared LocationTracker's collection beside it ('G: update' lines, IosLocationTracker): updates in the foreground and the
background, numbered from 1 without a gap, timestamps never decreasing, every one CORE_LOCATION (every simulated fix is 5 m)
with a whole-second timestamp equal to some raw fix's timestamp rounded down; the background updates span the same minimum;
no 'G: tracker denied' and no 'G: tracker completed'.

denied: fails unless there is exactly one 'G: denied' line, then a 'G: completed' line after it, and no 'G: fix'; and, for
the tracker, exactly one 'G: tracker denied', then 'G: tracker completed', and no 'G: update'.

--self-test: the checks on made-up outputs, each control expected to fail; exits 1 if any verdict is not the expected one.
Exit codes: 0 pass, 1 fail, 2 usage. Dispatch 2026-12-03-location-adapter-ios (RECORD -281). Standard library only.
"""
import sys

FIX = "G: fix"
UPDATE = "G: update"
UCOLS = ["tag", "n", "state", "received", "timestamp", "lat", "lng", "acc", "alt", "speed", "speedacc", "provider"]
COLS = ["tag", "n", "state", "received", "timestamp", "lat", "lng", "hacc", "vacc", "alt", "speed", "speedacc",
        "course", "courseacc", "simulated"]


def parse(lines):
    """(fixes, updates, other): other is (kind, line), kind the words after 'G: ' ('tracker denied' is two)."""
    fixes, updates, other = [], [], []
    for line in lines:
        line = line.rstrip("\n")
        for tag, cols, into in ((FIX, COLS, fixes), (UPDATE, UCOLS, updates)):
            if line.startswith(tag + "\t"):
                parts = line.split("\t")
                if len(parts) != len(cols):
                    other.append(("malformed", line))
                    break
                row = dict(zip(cols, parts))
                for k in ("n", "timestamp", "received"):
                    row[k] = int(row[k])
                into.append(row)
                break
        else:
            if line.startswith("G: "):
                words = line[3:].split(" ")
                kind = " ".join(words[:2]) if words[0] == "tracker" else words[0]
                other.append((kind, line))
    return fixes, updates, other


def check_updates(updates, fixes, min_span_s, out):
    fail = []
    active = [u for u in updates if u["state"] == "active"]
    background = [u for u in updates if u["state"] == "background"]
    out(f"updates {len(updates)}: active {len(active)}, inactive {sum(u['state'] == 'inactive' for u in updates)}, "
        f"background {len(background)}; providers {sorted({u['provider'] for u in updates})}")
    if not active:
        fail.append("no update in the active (foreground) state")
    if not background:
        fail.append("no update in the background")
    if updates and updates[0]["n"] != 1:
        fail.append(f"the first update is number {updates[0]['n']}, not 1")
    same_second = 0
    for prev, cur in zip(updates, updates[1:]):
        if cur["n"] != prev["n"] + 1:
            fail.append(f"update {cur['n']} follows update {prev['n']}")
        if cur["timestamp"] < prev["timestamp"]:
            fail.append(f"update {cur['n']}'s timestamp {cur['timestamp']} is earlier than update {prev['n']}'s")
        same_second += cur["timestamp"] == prev["timestamp"]
    out(f"consecutive updates on the same whole second (printed, not gating): {same_second}")
    floors = {f["timestamp"] // 1000 * 1000 for f in fixes}
    for u in updates:
        if u["provider"] != "CORE_LOCATION":
            fail.append(f"update {u['n']} carries {u['provider']}, not CORE_LOCATION (every simulated fix is 5 m)")
        if u["timestamp"] % 1000 != 0:
            fail.append(f"update {u['n']}'s timestamp {u['timestamp']} is not on a whole second")
        elif u["timestamp"] not in floors:
            fail.append(f"update {u['n']}'s timestamp {u['timestamp']} is no raw fix's timestamp rounded down")
    if background:
        span = (background[-1]["timestamp"] - background[0]["timestamp"]) / 1000.0
        out(f"background updates span {span:.3f} s of their own timestamps")
        if span < min_span_s:
            fail.append(f"the background updates span {span:.3f} s, under {min_span_s} s")
    return fail


def check_route(lines, min_span_s=150.0, max_gap_s=10.0, out=print):
    fixes, updates, other = parse(lines)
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
    fail += check_updates(updates, fixes, min_span_s, out)
    for kind, line in other:
        if kind in ("denied", "failed", "malformed", "tracker denied", "tracker completed"):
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
    fixes, updates, other = parse(lines)
    kinds = [k for k, _ in other]
    fail = []
    out(f"fixes {len(fixes)}, updates {len(updates)}; G lines: {', '.join(line for _, line in other) or 'none'}")
    if fixes:
        fail.append(f"{len(fixes)} fix line(s)")
    if updates:
        fail.append(f"{len(updates)} update line(s)")
    for denied, completed in (("denied", "completed"), ("tracker denied", "tracker completed")):
        if kinds.count(denied) != 1:
            fail.append(f"{kinds.count(denied)} 'G: {denied}' lines, expected 1")
        elif completed not in kinds[kinds.index(denied):]:
            fail.append(f"no 'G: {completed}' line after 'G: {denied}'")
    for message in fail:
        out(f"FAIL: {message}")
    return not fail


def _fix(n, state, t):
    return "\t".join([FIX, str(n), state, str(t), str(t), "40.78", "-73.968", "5.0", "null", "null", "1.4", "null",
                      "90.0", "null", "true"])


def _update(n, state, t, provider="CORE_LOCATION"):
    return "\t".join([UPDATE, str(n), state, str(t), str(t), "40.78", "-73.968", "5.0", "null", "1.4", "null", provider])


def self_test():
    quiet = lambda *_: None
    raw = [_fix(i + 1, "active", 1000 + i * 1010 + 7) for i in range(5)] + \
        [_fix(i + 6, "background", 6057 + i * 1010) for i in range(200)]
    ups = [_update(i + 1, l.split("\t")[2], int(l.split("\t")[4]) // 1000 * 1000) for i, l in enumerate(raw)]
    good = ["G: launched with g-location"] + raw + ups
    shifted = [_fix(n, "background", t + 30000) for n, t in ((int(l.split("\t")[1]), int(l.split("\t")[4])) for l in raw[100:])]
    cases = [
        ("route: a good run", check_route(good, out=quiet), True),
        ("route: control, out of order", check_route(good[:3] + [good[4], good[3]] + good[5:], out=quiet), False),
        ("route: control, a repeated timestamp", check_route(good[:205] + [_fix(206, "background", 6057 + 199 * 1010)] + ups,
                                                            out=quiet), False),
        ("route: control, no background", check_route(good[:6], out=quiet), False),
        ("route: control, background too short", check_route(good[:60] + ups[:59], out=quiet), False),
        ("route: control, a 30 s gap", check_route(good[:101] + shifted + ups, out=quiet), False),
        ("route: control, a failed line", check_route(good + ["G: failed kCLErrorDomain 2 x"], out=quiet), False),
        ("route: control, no update", check_route(good[:206], out=quiet), False),
        ("route: control, an update with milliseconds", check_route(good + [_update(206, "background", 210001)],
                                                                    out=quiet), False),
        ("route: control, a coarse update", check_route(good + [_update(206, "background", 210000, "CORE_LOCATION_COARSE")],
                                                         out=quiet), False),
        ("route: control, an update no fix rounds to", check_route(good + [_update(206, "background", 999000000)],
                                                                   out=quiet), False),
        ("route: control, the tracker completed", check_route(good + ["G: tracker completed"], out=quiet), False),
        ("denied: a good run", check_denied(["G: launched with g-location", "G: denied DENIED", "G: tracker denied",
                                             "G: completed", "G: tracker completed"], out=quiet), True),
        ("denied: control, a fix", check_denied(["G: denied DENIED", _fix(1, "active", 1000), "G: completed",
                                                 "G: tracker denied", "G: tracker completed"], out=quiet), False),
        ("denied: control, an update", check_denied(["G: denied DENIED", "G: completed", _update(1, "active", 1000),
                                                     "G: tracker denied", "G: tracker completed"], out=quiet), False),
        ("denied: control, two denials", check_denied(["G: denied DENIED", "G: denied DENIED", "G: completed",
                                                       "G: tracker denied", "G: tracker completed"], out=quiet), False),
        ("denied: control, not completed", check_denied(["G: denied DENIED", "G: tracker denied", "G: tracker completed"],
                                                        out=quiet), False),
        ("denied: control, no tracker denial", check_denied(["G: denied DENIED", "G: completed", "G: tracker completed"],
                                                            out=quiet), False),
        ("denied: control, tracker not completed", check_denied(["G: denied DENIED", "G: completed", "G: tracker denied"],
                                                                out=quiet), False),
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
