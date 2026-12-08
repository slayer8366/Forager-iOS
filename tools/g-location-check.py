#!/usr/bin/env python3
"""Reads the app's stdout from a g-location launch (LocationRun.kt) and gates G's simulator evidence.

    tools/g-location-check.py route <stdout> [--min-background-span-s N] [--max-background-gap-s N]
    tools/g-location-check.py denied <stdout>
    tools/g-location-check.py cancel <stdout> <log.json> <pid>
    tools/g-location-check.py --self-test

route: fails unless there are fixes in the active (foreground) state and in the background; every fix's number follows the
one before and its timestamp is later than the one before (in order); the background fixes span at least N seconds of
their own timestamps (default 150) with no gap between consecutive background fixes over N seconds (default 10); and there
is no 'G: denied' or 'G: failed' line. Prints counts and the set of each field's values, not gating.
The shared LocationTracker's collection beside it ('G: update' lines, IosLocationTracker): updates in the foreground and the
background, numbered from 1 without a gap, timestamps never decreasing, every one CORE_LOCATION (every simulated fix is 5 m)
with a whole-second timestamp equal to the timestamp, rounded down, of the reading the tracker's own manager delivered for
it ('G: traw <k> <ms>', one per update, in order; RECORD -352: each manager is handed its own first fix, so the wrapper's
fixes are compared only in a printed line); the background updates span the same minimum; no 'G: tracker denied' and no
'G: tracker completed'.

denied: fails unless there is exactly one 'G: denied' line, then a 'G: completed' line after it, and no 'G: fix'; and, for
the tracker, exactly one 'G: tracker denied', then 'G: tracker completed', and no 'G: update'.

cancel (the review's S2, a g-cancel launch): fails unless the stdout names the manager ('G: cancel manager <...: 0x...>'),
holds at least 10 'G: fix' lines, then 'G: cancelling at <ms>', no 'G: fix' after it, the wrapper's 'collection end' line
after it, and a 'G: manager released true' line; and unless Core Location's own log (`log show --style json`, process <pid>)
shows that manager's delegate called with didUpdateLocations at least 5 times before the cancel (so the log can show them)
and never more than 1 s after it. Calls in that last second are printed (already queued), not gating.

--self-test: the checks on made-up outputs, each control expected to fail; exits 1 if any verdict is not the expected one.
Exit codes: 0 pass, 1 fail, 2 usage. Dispatch 2026-12-03-location-adapter-ios (RECORD -281). Standard library only.
"""
import datetime
import json
import re
import sys

FIX = "G: fix"
UPDATE = "G: update"
TRAW = "G: traw"
TCOLS = ["tag", "n", "timestamp"]
UCOLS = ["tag", "n", "state", "received", "timestamp", "lat", "lng", "acc", "alt", "speed", "speedacc", "provider"]
COLS = ["tag", "n", "state", "received", "timestamp", "lat", "lng", "hacc", "vacc", "alt", "speed", "speedacc",
        "course", "courseacc", "simulated"]


def parse(lines, traws=None):
    """(fixes, updates, other): other is (kind, line), kind the words after 'G: ' ('tracker denied' is two). With traws (a
    list), the tracker manager's own readings ('G: traw' lines) are appended to it."""
    fixes, updates, other = [], [], []
    if traws is None:
        traws = []
    for line in lines:
        line = line.rstrip("\n")
        for tag, cols, into in ((FIX, COLS, fixes), (UPDATE, UCOLS, updates), (TRAW, TCOLS, traws)):
            if line.startswith(tag + "\t"):
                parts = line.split("\t")
                if len(parts) != len(cols):
                    other.append(("malformed", line))
                    break
                row = dict(zip(cols, parts))
                for k in ("n", "timestamp", "received"):
                    if k in row:
                        row[k] = int(row[k])
                into.append(row)
                break
        else:
            if line.startswith("G: "):
                words = line[3:].split(" ")
                kind = " ".join(words[:2]) if words[0] == "tracker" else words[0]
                other.append((kind, line))
    return fixes, updates, other


def check_updates(updates, fixes, traws, min_span_s, out):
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
    # RECORD -352: each manager is handed its own first fix (runs 47504948461, 47604759714: the tracker's update 1 from a
    # fix the wrapper's manager never had, newer or older than the wrapper's first). So update k is matched against the
    # k-th reading the tracker's own manager delivered ('G: traw'), rounded down; the wrapper's fixes are compared only
    # in a printed line.
    if len(traws) != len(updates):
        fail.append(f"{len(traws)} readings from the tracker's manager ('G: traw') but {len(updates)} updates")
    floors = {f["timestamp"] // 1000 * 1000 for f in fixes}
    out(f"updates equal to some wrapper fix rounded down (printed, not gating): "
        f"{sum(u['timestamp'] in floors for u in updates)} of {len(updates)}")
    for u in updates:
        if u["provider"] != "CORE_LOCATION":
            fail.append(f"update {u['n']} carries {u['provider']}, not CORE_LOCATION (every simulated fix is 5 m)")
        if u["timestamp"] % 1000 != 0:
            fail.append(f"update {u['n']}'s timestamp {u['timestamp']} is not on a whole second")
    for t, u in zip(traws, updates):
        if t["n"] != u["n"]:
            fail.append(f"tracker reading {t['n']} is paired with update {u['n']}")
        elif u["timestamp"] % 1000 == 0 and u["timestamp"] != t["timestamp"] // 1000 * 1000:
            fail.append(f"update {u['n']}'s timestamp {u['timestamp']} is not tracker reading {t['n']}'s "
                        f"{t['timestamp']} rounded down")
    if background:
        span = (background[-1]["timestamp"] - background[0]["timestamp"]) / 1000.0
        out(f"background updates span {span:.3f} s of their own timestamps")
        if span < min_span_s:
            fail.append(f"the background updates span {span:.3f} s, under {min_span_s} s")
    return fail


def check_route(lines, min_span_s=150.0, max_gap_s=10.0, out=print):
    traws = []
    fixes, updates, other = parse(lines, traws)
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
        out("  (not evidence for the background flag: the simulator does not suspend a backgrounded app)")
        if span < min_span_s:
            fail.append(f"the background fixes span {span:.3f} s, under {min_span_s} s")
        if biggest > max_gap_s:
            fail.append(f"a gap of {biggest:.3f} s between background fixes, over {max_gap_s} s")
    fail += check_updates(updates, fixes, traws, min_span_s, out)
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
    # Printed, not gating (the ellipsoid-height pre-build, section 3): the raw heights of the process's latest fix.
    heights = sorted({line[len("G: heights"):].strip() for kind, line in other if kind == "heights"})
    out(f"heights lines (altitude, ellipsoidalAltitude, verticalAccuracy): {len(heights)} distinct: {'; '.join(heights) or 'none'}")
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


def delegate_calls(log_entries, pid, address):
    """Epoch ms of each Core Location 'invoking #delegate' didUpdateLocations entry for this process and manager."""
    out = []
    for e in log_entries:
        msg = e.get("eventMessage", "")
        if e.get("processID") != pid or "invoking #delegate" not in msg or "didUpdateLocations" not in msg:
            continue
        if f'"self":"{address}"' not in msg.lower():
            continue
        t = datetime.datetime.strptime(e["timestamp"], "%Y-%m-%d %H:%M:%S.%f%z")
        out.append(round(t.timestamp() * 1000))
    return out


def check_cancel(lines, log_entries, pid, out=print):
    fail = []
    lines = [l.rstrip("\n") for l in lines]
    address = None
    for l in lines:
        m = re.match(r"G: cancel manager .*?(0x[0-9a-fA-F]+)", l)
        if m:
            address = m.group(1).lower()
    cancel_index = next((i for i, l in enumerate(lines) if l.startswith("G: cancelling at ")), None)
    if address is None:
        fail.append("no 'G: cancel manager' line with an address")
    if cancel_index is None:
        fail.append("no 'G: cancelling at' line")
        cancelled_at = None
    else:
        cancelled_at = int(lines[cancel_index].split()[3])
        before = sum(l.startswith(FIX + "\t") for l in lines[:cancel_index])
        after = [l for l in lines[cancel_index:] if l.startswith(FIX + "\t")]
        out(f"manager {address}; fixes before the cancel {before}; fix lines after it {len(after)}; cancelled at {cancelled_at} ms")
        if before < 10:
            fail.append(f"{before} fixes before the cancel, expected 10")
        if after:
            fail.append(f"{len(after)} fix line(s) after the cancel line")
        if not any(l.startswith("CoreLocationWrapper: collection end") for l in lines[cancel_index:]):
            fail.append("no 'collection end' line after the cancel (stopUpdatingLocation and the delegate's removal)")
    released = [l for l in lines if l.startswith("G: manager released")]
    for l in released:
        out(l)
    controls = {m.group(1): m.group(2) == "true" for m in (re.match(r"G: control (\w+) released (true|false)", l) for l in lines) if m}
    out(f"platform controls (a bare manager started, stopped and dropped): {controls or 'none'}")
    if not any(l.startswith("G: cancel run done") for l in lines):
        fail.append("no 'G: cancel run done' line")
    if not any(re.search(r"delegate released true; held 0\b", l) for l in released):
        fail.append("no line with the delegate released and nothing in the hold")
    manager_released = any(l.startswith("G: manager released true") for l in released)
    if controls.get("background") is True:
        if not manager_released:
            fail.append("the manager was never released, though Core Location released a bare manager run the same way")
    elif "background" in controls:
        out(f"the manager's own release is printed, not gated (released: {manager_released}): Core Location did not "
            "release a bare manager it had run with background updates either")
    else:
        fail.append("no 'G: control background' line")
    if address is not None and cancelled_at is not None:
        calls = delegate_calls(log_entries, pid, address)
        pre = [t for t in calls if t <= cancelled_at]
        queued = [t for t in calls if cancelled_at < t <= cancelled_at + 1000]
        late = [t for t in calls if t > cancelled_at + 1000]
        out(f"Core Location's didUpdateLocations calls to this manager's delegate: {len(pre)} before the cancel, "
            f"{len(queued)} within 1 s after it (already queued, printed), {len(late)} later")
        for t in queued:
            out(f"  within 1 s after the cancel: {t} ms (+{t - cancelled_at} ms)")
        if len(pre) < 5:
            fail.append(f"only {len(pre)} delegate calls before the cancel in the log, so the log cannot show their end")
        if late:
            fail.append(f"{len(late)} delegate calls more than 1 s after the cancel, the first at +{late[0] - cancelled_at} ms")
    for message in fail:
        out(f"FAIL: {message}")
    return not fail


def _fix(n, state, t):
    return "\t".join([FIX, str(n), state, str(t), str(t), "40.78", "-73.968", "5.0", "null", "null", "1.4", "null",
                      "90.0", "null", "true"])


def _update(n, state, t, provider="CORE_LOCATION"):
    return "\t".join([UPDATE, str(n), state, str(t), str(t), "40.78", "-73.968", "5.0", "null", "1.4", "null", provider])


def _traw(k, t):
    return "\t".join([TRAW, str(k), str(t)])


def _two_managers(tracker_first, update_first=None):
    """The shape of runs 47504948461 and 47604759714 (RECORD -352): the wrapper's manager is handed fix 1, then nothing for
    9.7 s, then the route once a second; the tracker's manager is handed its own first fix (tracker_first), then the same
    route. update_first replaces update 1's timestamp (a control)."""
    times = [99916] + [109612 + i * 1010 for i in range(204)]
    states = ["active"] * 5 + ["background"] * 200
    fixes = [_fix(i + 1, s, t) for i, (s, t) in enumerate(zip(states, times))]
    own = [tracker_first] + times[1:]
    traws = [_traw(i + 1, t) for i, t in enumerate(own)]
    ups = [_update(i + 1, s, t // 1000 * 1000) for i, (s, t) in enumerate(zip(states, own))]
    if update_first is not None:
        ups[0] = _update(1, "active", update_first)
    return ["G: launched with g-location"] + fixes + traws + ups


def self_test():
    quiet = lambda *_: None
    raw = [_fix(i + 1, "active", 1000 + i * 1010 + 7) for i in range(5)] + \
        [_fix(i + 6, "background", 6057 + i * 1010) for i in range(200)]
    ups = [_update(i + 1, l.split("\t")[2], int(l.split("\t")[4]) // 1000 * 1000) for i, l in enumerate(raw)]
    traws = [_traw(i + 1, int(l.split("\t")[4])) for i, l in enumerate(raw)]
    good = ["G: launched with g-location"] + raw + traws + ups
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
        ("route: control, an update with milliseconds", check_route(good + [_traw(206, 210001), _update(206, "background", 210001)],
                                                                    out=quiet), False),
        ("route: control, a coarse update", check_route(good + [_traw(206, 210000), _update(206, "background", 210000, "CORE_LOCATION_COARSE")],
                                                         out=quiet), False),
        # RECORD -352: each manager's first fix is its own, older or newer than the wrapper's first; every update is matched
        # against the fix its own manager was handed ('G: traw'), so neither direction needs an excuse.
        ("route: the tracker's first fix newer than the wrapper's first (run 47504948461)",
         check_route(_two_managers(100040), out=quiet), True),
        ("route: the tracker's first fix older than the wrapper's first (run 47504948461, attempt 2)",
         check_route(_two_managers(98950), out=quiet), True),
        ("route: control, update 1 not its own fix rounded down, after the wrapper's first",
         check_route(_two_managers(100040, update_first=101000), out=quiet), False),
        ("route: control, update 1 not its own fix rounded down, before the wrapper's first",
         check_route(_two_managers(98950, update_first=97000), out=quiet), False),
        ("route: control, an update a second late (rounded to the nearest second)",
         check_route(good[:-205] + ups[:2] + [_update(3, "active", 4000)] + ups[3:], out=quiet), False),
        ("route: control, a tracker fix with no update", check_route(good + [_traw(206, 209000)], out=quiet), False),
        ("route: control, an update no fix rounds to", check_route(good + [_traw(206, 210000), _update(206, "background", 999000000)],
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
    addr = "0x600000005900"

    def entry(t_ms, a=addr, pid=42, sel="locationManager:didUpdateLocations:"):
        ts = datetime.datetime.fromtimestamp(t_ms / 1000, datetime.timezone.utc).strftime("%Y-%m-%d %H:%M:%S.%f") + "+0000"
        return {"processID": pid, "timestamp": ts,
                "eventMessage": '{"msg":"#CLLocationManager invoking #delegate", "self":"%s", "selector":%s}' % (a, sel)}

    t0 = 1_796_000_000_000
    cancel_out = [f"G: cancel manager <CLLocationManager: {addr}>"] + [_fix(i + 1, "active", t0 + i * 1000) for i in range(10)] + \
        [f"G: cancelling at {t0 + 9500} after 10 fixes", "CoreLocationWrapper: collection end: fixes 10",
         f"G: manager released false at {t0 + 11500}; delegate released false; held 0 (active)",
         f"G: manager released true at {t0 + 13500}; delegate released true; held 0 (active)",
         "G: control plain released true", "G: control background released true", "G: cancel run done"]
    kept_by_platform = [l.replace("G: manager released true", "G: manager released false") for l in cancel_out]
    kept_by_platform = [l.replace("control plain released true", "control plain released false")
                        .replace("control background released true", "control background released false") for l in kept_by_platform]
    cancel_log = [entry(t0 + i * 1000) for i in range(10)] + [entry(t0 + 9800), entry(t0 + 20000, pid=7),
                                                             entry(t0 + 20000, a="0x6000000059ff")]
    cases += [
        ("cancel: a good run", check_cancel(cancel_out, cancel_log, 42, out=quiet), True),
        ("cancel: control, a fix after the cancel", check_cancel(cancel_out + [_fix(11, "active", t0 + 11000)], cancel_log, 42,
                                                                out=quiet), False),
        ("cancel: control, a delegate call 3 s after", check_cancel(cancel_out, cancel_log + [entry(t0 + 12500)], 42,
                                                                   out=quiet), False),
        ("cancel: control, the manager never released while the platform releases a bare one",
         check_cancel([l.replace("G: manager released true", "G: manager released false") for l in cancel_out], cancel_log,
                      42, out=quiet), False),
        ("cancel: the platform keeps every manager it ran: the manager's release not gated",
         check_cancel(kept_by_platform, cancel_log, 42, out=quiet), True),
        ("cancel: control, the delegate never released",
         check_cancel([l.replace("delegate released true", "delegate released false") for l in cancel_out], cancel_log, 42,
                      out=quiet), False),
        ("cancel: control, an entry left in the hold",
         check_cancel([l.replace("held 0", "held 1") for l in cancel_out], cancel_log, 42, out=quiet), False),
        ("cancel: control, the run did not finish",
         check_cancel([l for l in cancel_out if "cancel run done" not in l], cancel_log, 42, out=quiet), False),
        ("cancel: control, no end line", check_cancel([l for l in cancel_out if "collection end" not in l], cancel_log, 42,
                                                     out=quiet), False),
        ("cancel: control, the log shows no calls", check_cancel(cancel_out, [], 42, out=quiet), False),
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
    if len(argv) == 5 and argv[1] == "cancel":
        with open(argv[2], encoding="utf-8", errors="replace") as f:
            lines = f.readlines()
        with open(argv[3], encoding="utf-8") as f:
            entries = json.load(f)
        return 0 if check_cancel(lines, entries, int(argv[4])) else 1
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
