#!/usr/bin/env python3
"""P6b's User-Agent check (the owner, 2026-12-20: "Same as Android (Recommended)").

    user-agent-check.py <agents.json> <app id> <route>...    the loopback server's tally (offline-test-server.py)
    user-agent-check.py selftest

Fails (exit 1) unless each named route has requests, and every request on every route in the tally carried exactly one
User-Agent value, the app's in Android's form (Android's net/AppUserAgent.kt, with iOS in place of Android):
    Forager/<version> (iOS <version>; <app id>; <contact>)
A value with MapLibre's own beside the app's, or no header, fails. Prints each distinct value with its contact part replaced
by "<contact>", so the support address goes into no log. Standard library only.
"""
import json
import re
import sys

CONTACT = "+https" + "://zynergy-labs.com; support@zynergy-labs.com"


def pattern(app_id):
    return re.compile(r"^Forager/[^ ;(),]+ \(iOS [0-9]+(\.[0-9]+)*; " + re.escape(app_id) + "; " + re.escape(CONTACT) + r"\)$")


def masked(value):
    return value.replace(CONTACT, "<contact>").replace("support@zynergy-labs.com", "<contact>")


def check(agents, app_id, routes):
    rx, fails = pattern(app_id), []
    for route in sorted(agents):
        for value, n in sorted(agents[route].items()):
            ok = bool(rx.match(value))
            print(f"MAP-TYPES user-agent {route} {n} {'ok' if ok else 'NOT the app form'}: {masked(value)}")
            if not ok:
                fails.append(f"{route}: {n} request(s) carried a User-Agent not in the app's form: {masked(value)}")
    for route in routes:
        if not agents.get(route):
            fails.append(f"{route}: no request recorded")
    return fails


def selftest():
    good = "Forager/0.0.1 (iOS 26.2; a.b; " + CONTACT + ")"
    cases = [
        ({"style": {good: 2}, "tile": {good: 5}}, ["style", "tile"], 0),
        ({"style": {good: 2}}, ["style", "tile"], 1),  # a route with no request
        ({"style": {good + ", ForagerApp/0.0.1 MapLibreNative/0.0.0": 1}}, ["style"], 1),  # MapLibre's beside it
        ({"style": {"(none)": 1}}, ["style"], 1),
        ({"style": {good.replace("a.b", "c.d"): 1}}, ["style"], 1),  # another app id
        ({"style": {good: 1, "ForagerApp/0.0.1 MapLibreNative/0.0.0 (x) iOS/26.2 (arm64)": 1}}, ["style"], 1),
    ]
    bad = 0
    for agents, routes, want in cases:
        got = 1 if check(agents, "a.b", routes) else 0
        if got != want:
            bad += 1
            print(f"FAIL: user-agent-check selftest: {agents} gave {got}, not {want}")
    print("OK: user-agent-check selftest" if not bad else f"FAIL: {bad} selftest failures")
    return 1 if bad else 0


def main():
    if sys.argv[1:] == ["selftest"]:
        return selftest()
    if len(sys.argv) < 4:
        print(__doc__, file=sys.stderr)
        return 2
    try:
        with open(sys.argv[1]) as f:
            agents = json.load(f)
    except (OSError, ValueError) as e:
        print(f"FAIL: the tally could not be read: {e}")
        return 1
    fails = check(agents, sys.argv[2], sys.argv[3:])
    for x in fails:
        print(f"FAIL: {x}")
    print("OK: every map request carried the app's User-Agent in Android's form" if not fails else "FAIL: the User-Agent check")
    return 1 if fails else 0


if __name__ == "__main__":
    sys.exit(main())
