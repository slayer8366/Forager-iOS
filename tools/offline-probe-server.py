#!/usr/bin/env python3
"""The offline maps probe's loopback tile server (P0; evidence branch app-offline-probe, never merged).

    offline-probe-server.py serve <port-file> <counts-file>    serve on the loopback interface, a free port
    offline-probe-server.py selftest                           start one in a thread and check every route

Serves a synthetic map at 0,0 and nothing else, generated in memory (no fixture files, no real place):
  /direct/style.json       a raster style whose TileJSON URL is this server's own base
  /direct/tiles.json       its TileJSON, tiles under this server's own base
  /placeholder/style.json  the same style with every URL under the placeholder base (the pre-build's section 4.2), so the
  /placeholder/tiles.json  app reaches it only through its request interceptor's rewrite
  /tiles/{z}/{x}/{y}.png   a solid #00C000 256 px PNG for every tile z0..14 that meets the box -0.05..0.05; 404 elsewhere
Anything else is a 404 (the probe's "wrong" style among them).

The bound port is written to <port-file> once listening. <counts-file> is rewritten after every request with counts by route
(style, tilejson, tile, missing): counts only, never a path. The server prints no request line. It stops on SIGTERM or SIGINT.
This file is not under a folder the network tripwire scans (app.yml: app/src, iosApp, the fetched shared/), and it is the only
place that names the loopback interface: the app reads the base from its environment.
Standard library only.
"""
import http.server
import json
import math
import os
import signal
import struct
import sys
import threading
import urllib.request
import zlib

HOST = "127.0.0.1"
PLACEHOLDER_BASE = "https://tiles.invalid"  # the app's PROBE_PLACEHOLDER_BASE; must match OfflineProbe.kt
BOX = (-0.05, -0.05, 0.05, 0.05)  # west, south, east, north
MAX_ZOOM = 14
TILE_RGB = (0x00, 0xC0, 0x00)
BACKGROUND = "#404040"


def png(width, height, rgb):
    raw = b"".join(b"\x00" + bytes(rgb) * width for _ in range(height))

    def chunk(kind, data):
        body = kind + data
        return struct.pack(">I", len(data)) + body + struct.pack(">I", zlib.crc32(body) & 0xFFFFFFFF)

    return (b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", width, height, 8, 2, 0, 0, 0))
            + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))


TILE = png(256, 256, TILE_RGB)


def tile_x(lng, z):
    return int((lng + 180.0) / 360.0 * (1 << z))


def tile_y(lat, z):
    r = math.radians(lat)
    return int((1.0 - math.log(math.tan(r) + 1.0 / math.cos(r)) / math.pi) / 2.0 * (1 << z))


def served(z, x, y):
    if not 0 <= z <= MAX_ZOOM:
        return False
    w, s, e, n = BOX
    return tile_x(w, z) <= x <= tile_x(e, z) and tile_y(n, z) <= y <= tile_y(s, z)


def style(base):
    return {
        "version": 8,
        "name": "offline-probe",
        "sources": {"probe": {"type": "raster", "url": base + "/tiles.json", "tileSize": 256}},
        "layers": [
            {"id": "probe-background", "type": "background", "paint": {"background-color": BACKGROUND}},
            {"id": "probe-tiles", "type": "raster", "source": "probe"},
        ],
    }


def tilejson(base):
    return {"tilejson": "2.2.0", "name": "offline-probe", "minzoom": 0, "maxzoom": MAX_ZOOM,
            "bounds": [-180, -85, 180, 85], "tiles": [base + "/tiles/{z}/{x}/{y}.png"]}


class Counts:
    def __init__(self, path):
        self.path, self.lock, self.n = path, threading.Lock(), {"style": 0, "tilejson": 0, "tile": 0, "missing": 0}

    def add(self, what):
        with self.lock:
            self.n[what] += 1
            if self.path:
                with open(self.path + ".tmp", "w") as f:
                    f.write(" ".join(f"{k}={v}" for k, v in self.n.items()) + "\n")
                os.replace(self.path + ".tmp", self.path)


def handler(counts):
    class H(http.server.BaseHTTPRequestHandler):
        def log_message(self, *args):
            pass

        def send(self, code, body, kind, what):
            counts.add(what)
            self.send_response(code)
            self.send_header("Content-Type", kind)
            self.send_header("Content-Length", str(len(body)))
            self.end_headers()
            self.wfile.write(body)

        def do_GET(self):
            own = f"http://{HOST}:{self.server.server_address[1]}"
            parts = self.path.split("?")[0].strip("/").split("/")
            if len(parts) == 2 and parts[0] in ("direct", "placeholder") and parts[1] in ("style.json", "tiles.json"):
                base = (own if parts[0] == "direct" else PLACEHOLDER_BASE) + "/" + parts[0]
                if parts[1] == "style.json":
                    doc = style(base)
                else:
                    doc = tilejson((own if parts[0] == "direct" else PLACEHOLDER_BASE))
                body = json.dumps(doc).encode()
                return self.send(200, body, "application/json", "style" if parts[1] == "style.json" else "tilejson")
            if len(parts) == 4 and parts[0] == "tiles" and parts[3].endswith(".png"):
                try:
                    z, x, y = int(parts[1]), int(parts[2]), int(parts[3][:-4])
                except ValueError:
                    z, x, y = -1, -1, -1
                if served(z, x, y):
                    return self.send(200, TILE, "image/png", "tile")
            return self.send(404, b"", "text/plain", "missing")

    return H


def start(counts_path):
    server = http.server.ThreadingHTTPServer((HOST, 0), handler(Counts(counts_path)))
    threading.Thread(target=server.serve_forever, daemon=True).start()
    return server


def serve(port_file, counts_file):
    server = start(counts_file)
    stop = threading.Event()
    for sig in (signal.SIGTERM, signal.SIGINT):
        signal.signal(sig, lambda *_: stop.set())
    with open(port_file + ".tmp", "w") as f:
        f.write(f"{server.server_address[1]}\n")
    os.replace(port_file + ".tmp", port_file)
    stop.wait()
    server.shutdown()
    print("offline-probe-server: stopped")


def selftest():
    server = start(None)
    own = f"http://{HOST}:{server.server_address[1]}"
    fails = []

    def get(path):
        try:
            with urllib.request.urlopen(own + path, timeout=5) as r:
                return r.status, r.read()
        except urllib.error.HTTPError as e:
            return e.code, b""

    code, body = get("/direct/style.json")
    doc = json.loads(body) if code == 200 else {}
    if code != 200 or doc.get("sources", {}).get("probe", {}).get("url") != own + "/direct/tiles.json":
        fails.append("direct style")
    code, body = get("/placeholder/style.json")
    doc = json.loads(body) if code == 200 else {}
    if code != 200 or not doc.get("sources", {}).get("probe", {}).get("url", "").startswith(PLACEHOLDER_BASE + "/"):
        fails.append("placeholder style")
    code, body = get("/placeholder/tiles.json")
    if code != 200 or not json.loads(body)["tiles"][0].startswith(PLACEHOLDER_BASE + "/tiles/"):
        fails.append("placeholder tilejson")
    # z11 around 0,0: x and y 1023 and 1024 meet the box; 1030 does not.
    for z, x, y, want in ((0, 0, 0, 200), (11, 1023, 1023, 200), (11, 1024, 1024, 200), (11, 1030, 1024, 404),
                          (15, 16384, 16384, 404)):
        code, body = get(f"/tiles/{z}/{x}/{y}.png")
        if code != want or (want == 200 and body[:8] != b"\x89PNG\r\n\x1a\n"):
            fails.append(f"tile {z}/{x}/{y} answered {code}")
    if get("/direct/style-wrong.json")[0] != 404:
        fails.append("the wrong style is served")
    server.shutdown()
    for f in fails:
        print(f"FAIL: offline-probe-server selftest: {f}")
    print("OK: offline-probe-server selftest" if not fails else f"FAIL: {len(fails)} selftest failures")
    return 1 if fails else 0


if __name__ == "__main__":
    if sys.argv[1:2] == ["serve"] and len(sys.argv) == 4:
        serve(sys.argv[2], sys.argv[3])
    elif sys.argv[1:] == ["selftest"]:
        sys.exit(selftest())
    else:
        print(__doc__, file=sys.stderr)
        sys.exit(2)
