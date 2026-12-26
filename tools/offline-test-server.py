#!/usr/bin/env python3
"""The offline store's loopback tile server (P3, RECORD -390; P0's server, evidence branch app-offline-probe, RECORD -392,
with zoom 15 served and an optional delay per tile).

    offline-test-server.py serve <port-file> <counts-file> [<tile-delay-ms>]  serve on the loopback interface, a free port
    offline-test-server.py deadport <port-file>                               a loopback port bound, then released: nothing listens
    offline-test-server.py selftest                                           start one in a thread and check every route

Serves a synthetic map at 0,0 and nothing else, generated in memory (no fixture files, no real place):
  /direct/style.json       a raster style whose TileJSON URL is this server's own base
  /direct/tiles.json       its TileJSON, tiles under this server's own base
  /placeholder/style.json  the same style with every URL under the placeholder base (the pre-build's section 4.2), so the
  /placeholder/tiles.json  app reaches it only through its request interceptor's rewrite
  /slow/style.json         the direct style again, its TileJSON at /slow/tiles.json, whose tiles are /slowtiles/…: the
  /slow/tiles.json         pause test's area D alone downloads against it (OfflineStoreTestRun.away), so D's tiles are held
  /slowtiles/{z}/{x}/{y}.png  SLOW_TILE_DELAY_S (1.5 s) each, whatever the pass's delay, and no other test is slowed
  /style/trail-v4.json     the placeholder style again, at the product's own style path (P5's picker, rewritten here)
  /tiles/{z}/{x}/{y}.png   a solid #00C000 256 px PNG for every tile z0..15 that meets the box -0.1..0.1 (after the
                           delay, if one is given); 404 elsewhere
  /topo/{z}/{x}/{y}.png    P6b: Topo's raster as the app's test interceptor sends it here, a solid #C06000 tile for every
                           tile z0..19, everywhere (after the delay, if one is given)
  /street/{z}/{x}/{y}.png  P6b: Street's raster the same way, a solid #8000C0 tile
  /agents                  P6b: the User-Agent header of every request above, by route (Topo's and Street's rasters apart, as
                           raster:topo and raster:street): each distinct value with its count
                           (JSON); this route is not itself counted. The header's value is all that is kept of a request.
  /guard-control/...       P6b: a 404, tallied apart as guard-control (the guard's control must never reach it)
  /slowcount               the pause test's firm evidence: "arrivals=<n>", the requests that have ARRIVED on /slowtiles/
                           (counted as each one comes in, before its 1.5 s hold, whether or not it is then served); this
                           route is not itself counted. The same number is written to <counts-file>-slowarrivals (0 at
                           start), which the UI test reads: the network tripwire refuses any networking API in iosApp's
                           sources, the tests' among them, so the test reads the file the server writes, not the route.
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
import time
import socket
import tempfile
import urllib.error
import urllib.request
import zlib

HOST = "127.0.0.1"
PLACEHOLDER_BASE = "https://tiles.invalid"  # P2's placeholder base (unused by P3's tests; kept from P0)
BOX = (-0.1, -0.1, 0.1, 0.1)  # west, south, east, north (P5: every tile of an area up to 8 km at 0,0 is inside)
MAX_ZOOM = 15
TILE_DELAY_S = 0.0
# The pause test's room (app 50831495785: the app left D with 7 of 94 to go and D finished 63 ms later): every /slowtiles/ tile
# held this long, so D lasts well past the moment Home lands. At 0.3 s a tile D ran about 18.6 resources a second (82 resources
# from "D started" to "left D" in about 4.4 s, so about 5.6 requests at a time); at 1.5 s that is about 3.7 a second, so its 94
# take about 25 s, and at Home (about 4.4 s after "D started") about 78 remain, about 21 s.
SLOW_TILE_DELAY_S = 1.5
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
# P6b: Topo's and Street's test colours, far from the Trail tiles' green, the background's grey and each other.
RASTER_MAX_ZOOM = 19
RASTER_TILES = {"topo": png(256, 256, (0xC0, 0x60, 0x00)), "street": png(256, 256, (0x80, 0x00, 0xC0))}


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
        self.path, self.lock, self.n = path, threading.Lock(), {"style": 0, "tilejson": 0, "tile": 0, "raster": 0, "missing": 0}
        # P6b: route -> User-Agent value -> count (OpenStreetMap's tile policy asks apps to identify themselves).
        self.agents = {}
        # P6b's diagnosis: the X-Forager-Probe header's values -> count, over every request (test launches only send it).
        self.probe = {}
        # The pause test: requests arrived on /slowtiles/, counted on arrival (before the hold).
        self.slow_arrivals = 0
        self.write_slow_arrivals()

    def write_slow_arrivals(self):
        if self.path:
            with open(self.path + "-slowarrivals.tmp", "w") as f:
                f.write(f"{self.slow_arrivals}\n")
            os.replace(self.path + "-slowarrivals.tmp", self.path + "-slowarrivals")

    def slow_arrived(self):
        with self.lock:
            self.slow_arrivals += 1
            self.write_slow_arrivals()

    def slow_count(self):
        with self.lock:
            return self.slow_arrivals

    def agents_json(self):
        with self.lock:
            return json.dumps(self.agents, sort_keys=True).encode()

    def add(self, what, agent=None, label=None, probe=None):
        with self.lock:
            self.n[what] += 1
            key = probe if probe is not None else "(none)"
            self.probe[key] = self.probe.get(key, 0) + 1
            if self.path:
                with open(self.path + "-probeheader.tmp", "w") as f:
                    f.write(json.dumps(self.probe, sort_keys=True) + "\n")
                os.replace(self.path + "-probeheader.tmp", self.path + "-probeheader")
            by = self.agents.setdefault(label or what, {})
            key = agent if agent is not None else "(none)"
            by[key] = by.get(key, 0) + 1
            if self.path:
                with open(self.path + "-agents.tmp", "w") as f:
                    f.write(json.dumps(self.agents, sort_keys=True) + "\n")
                os.replace(self.path + "-agents.tmp", self.path + "-agents")
            if self.path:
                with open(self.path + ".tmp", "w") as f:
                    f.write(" ".join(f"{k}={v}" for k, v in self.n.items()) + "\n")
                os.replace(self.path + ".tmp", self.path)


def handler(counts):
    class H(http.server.BaseHTTPRequestHandler):
        def log_message(self, *args):
            pass

        def send(self, code, body, kind, what, label=None):
            counts.add(what, self.headers.get("User-Agent"), label, self.headers.get("X-Forager-Probe"))
            self.send_response(code)
            self.send_header("Content-Type", kind)
            self.send_header("Content-Length", str(len(body)))
            self.end_headers()
            self.wfile.write(body)

        def do_GET(self):
            own = f"http://{HOST}:{self.server.server_address[1]}"
            parts = self.path.split("?")[0].strip("/").split("/")
            if parts == ["slowcount"]:
                body = f"arrivals={counts.slow_count()}".encode()
                self.send_response(200)
                self.send_header("Content-Type", "text/plain")
                self.send_header("Content-Length", str(len(body)))
                self.end_headers()
                self.wfile.write(body)
                return
            if parts == ["agents"]:
                body = counts.agents_json()
                self.send_response(200)
                self.send_header("Content-Type", "application/json")
                self.send_header("Content-Length", str(len(body)))
                self.end_headers()
                self.wfile.write(body)
                return
            if parts == ["style", "trail-v4.json"]:
                # P5: the product's own style path (P2's TRAIL_STYLE_PATH) on the placeholder base, which the app's test
                # interceptor sends here: the placeholder style, so its TileJSON and tiles come here the same way.
                body = json.dumps(style(PLACEHOLDER_BASE + "/placeholder")).encode()
                return self.send(200, body, "application/json", "style")
            if len(parts) == 2 and parts[0] == "slow" and parts[1] in ("style.json", "tiles.json"):
                if parts[1] == "style.json":
                    doc = style(own + "/slow")
                else:
                    doc = {"tilejson": "2.2.0", "name": "offline-probe-slow", "minzoom": 0, "maxzoom": MAX_ZOOM,
                           "bounds": [-180, -85, 180, 85], "tiles": [own + "/slowtiles/{z}/{x}/{y}.png"]}
                body = json.dumps(doc).encode()
                return self.send(200, body, "application/json", "style" if parts[1] == "style.json" else "tilejson")
            if len(parts) == 4 and parts[0] == "slowtiles" and parts[3].endswith(".png"):
                counts.slow_arrived()
                try:
                    z, x, y = int(parts[1]), int(parts[2]), int(parts[3][:-4])
                except ValueError:
                    z, x, y = -1, -1, -1
                if served(z, x, y):
                    time.sleep(SLOW_TILE_DELAY_S)
                    return self.send(200, TILE, "image/png", "tile")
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
                    if TILE_DELAY_S:
                        time.sleep(TILE_DELAY_S)
                    return self.send(200, TILE, "image/png", "tile")
            if len(parts) == 4 and parts[0] in RASTER_TILES and parts[3].endswith(".png"):
                try:
                    z, x, y = int(parts[1]), int(parts[2]), int(parts[3][:-4])
                except ValueError:
                    z, x, y = -1, -1, -1
                if 0 <= z <= RASTER_MAX_ZOOM and 0 <= x < (1 << z) and 0 <= y < (1 << z):
                    if TILE_DELAY_S:
                        time.sleep(TILE_DELAY_S)
                    return self.send(200, RASTER_TILES[parts[0]], "image/png", "raster", "raster:" + parts[0])
            if parts and parts[0] == "guard-control":
                # P6b: the guard's control sends Topo here under another name; reaching this route means the guard let it by.
                return self.send(404, b"", "text/plain", "missing", "guard-control")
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
    print("offline-test-server: stopped")


def selftest():
    server = start(None)
    own = f"http://{HOST}:{server.server_address[1]}"
    fails = []

    def get(path, agent="offline-test-server-selftest/1"):
        try:
            with urllib.request.urlopen(urllib.request.Request(own + path, headers={"User-Agent": agent}), timeout=5) as r:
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
    code, body = get("/style/trail-v4.json")
    doc = json.loads(body) if code == 200 else {}
    if code != 200 or doc.get("sources", {}).get("probe", {}).get("url") != PLACEHOLDER_BASE + "/placeholder/tiles.json":
        fails.append("the product's style path")
    code, body = get("/placeholder/tiles.json")
    if code != 200 or not json.loads(body)["tiles"][0].startswith(PLACEHOLDER_BASE + "/tiles/"):
        fails.append("placeholder tilejson")
    # z11 around 0,0: x and y 1023 and 1024 meet the box; 1030 does not. z15 is served now; z16 is not.
    for z, x, y, want in ((0, 0, 0, 200), (11, 1023, 1023, 200), (11, 1024, 1024, 200), (11, 1030, 1024, 404),
                          (15, 16384, 16384, 200), (15, 16400, 16384, 404), (16, 32768, 32768, 404)):
        code, body = get(f"/tiles/{z}/{x}/{y}.png")
        if code != want or (want == 200 and body[:8] != b"\x89PNG\r\n\x1a\n"):
            fails.append(f"tile {z}/{x}/{y} answered {code}")
    # P6b: Topo's and Street's rasters at any zoom 0..19, everywhere, each its own colour; nothing past 19 or off the grid.
    for route in ("topo", "street"):
        for z, x, y, want in ((0, 0, 0, 200), (19, 524287, 0, 200), (3, 8, 0, 404), (20, 0, 0, 404)):
            code, body = get(f"/{route}/{z}/{x}/{y}.png")
            if code != want or (want == 200 and body != RASTER_TILES[route]):
                fails.append(f"{route} {z}/{x}/{y} answered {code}")
    if RASTER_TILES["topo"] == RASTER_TILES["street"] or RASTER_TILES["topo"] == TILE:
        fails.append("the raster colours are not distinct")
    if get("/style/missing.json")[0] != 404:
        fails.append("the failed Trail style's route answers")
    # P6b: every request's User-Agent is tallied by route, and /agents is not itself counted.
    get("/street/0/0/0.png", agent="Probe-Agent/2 (test)")
    code, body = get("/agents")
    agents = json.loads(body) if code == 200 else {}
    if agents.get("raster:street", {}).get("Probe-Agent/2 (test)") != 1 or "agents" in agents:
        fails.append(f"the agents tally: {agents}")
    if get("/agents")[0] != 200 or json.loads(get("/agents")[1]) != agents:
        fails.append("reading the agents counted a request")
    get("/guard-control/topo/0/0/0.png")
    if get("/agents")[0] != 200 or "guard-control" not in json.loads(get("/agents")[1]):
        fails.append("the guard-control route is not tallied apart")
    code, body = get("/slow/style.json")
    doc = json.loads(body) if code == 200 else {}
    if code != 200 or doc.get("sources", {}).get("probe", {}).get("url") != own + "/slow/tiles.json":
        fails.append("slow style")
    code, body = get("/slow/tiles.json")
    doc = json.loads(body) if code == 200 else {}
    if code != 200 or doc.get("tiles") != [own + "/slowtiles/{z}/{x}/{y}.png"]:
        fails.append("slow tilejson")
    if get("/slowcount") != (200, b"arrivals=0"):
        fails.append(f"the slow arrivals before any slow tile: {get('/slowcount')}")
    began = time.monotonic()
    code, _ = get(f"/slowtiles/15/{tile_x(0.0, 15)}/{tile_y(0.0, 15)}.png")
    held = time.monotonic() - began
    if code != 200 or held < SLOW_TILE_DELAY_S:
        fails.append(f"slow tile answered {code} after {held:.2f} s")
    if get("/slowcount") != (200, b"arrivals=1"):
        fails.append(f"the slow arrivals after one slow tile (and a read of the count, not counted): {get('/slowcount')}")
    # Counted on ARRIVAL: a slow tile still held reads as arrived before it is answered.
    held_tile = threading.Thread(target=get, args=(f"/slowtiles/15/{tile_x(0.0, 15)}/{tile_y(0.0, 15)}.png",))
    held_tile.start()
    time.sleep(0.5)
    mid = get("/slowcount")
    held_tile.join()
    if mid != (200, b"arrivals=2"):
        fails.append(f"a held slow tile was not counted on arrival: {mid}")
    # An ordinary tile is not a slow arrival.
    get(f"/tiles/15/{tile_x(0.0, 15)}/{tile_y(0.0, 15)}.png")
    if get("/slowcount") != (200, b"arrivals=2"):
        fails.append(f"an ordinary tile counted as a slow arrival: {get('/slowcount')}")
    # The file the UI test reads: 0 at start, then each arrival.
    with tempfile.TemporaryDirectory() as tmp:
        filed = start(os.path.join(tmp, "counts"))
        try:
            path = os.path.join(tmp, "counts-slowarrivals")
            first = open(path).read() if os.path.exists(path) else "absent"
            fport = filed.server_address[1]
            urllib.request.urlopen(f"http://{HOST}:{fport}/slowtiles/0/0/0.png", timeout=5).read()
            after = open(path).read() if os.path.exists(path) else "absent"
            if first != "0\n" or after != "1\n":
                fails.append(f"the slow arrivals file: {first!r} at start, {after!r} after one")
        finally:
            filed.shutdown()
    began = time.monotonic()
    code, _ = get(f"/tiles/15/{tile_x(0.0, 15)}/{tile_y(0.0, 15)}.png")
    if code != 200 or time.monotonic() - began >= SLOW_TILE_DELAY_S:
        fails.append("the ordinary tile was held as a slow one")
    if get("/direct/style-wrong.json")[0] != 404:
        fails.append("the wrong style is served")
    server.shutdown()
    for f in fails:
        print(f"FAIL: offline-test-server selftest: {f}")
    print("OK: offline-test-server selftest" if not fails else f"FAIL: {len(fails)} selftest failures")
    return 1 if fails else 0


def deadport(port_file):
    s = socket.socket()
    s.bind((HOST, 0))
    port = s.getsockname()[1]
    s.close()
    with open(port_file, "w") as f:
        f.write(f"{port}\n")


if __name__ == "__main__":
    if sys.argv[1:2] == ["serve"] and len(sys.argv) in (4, 5):
        if len(sys.argv) == 5:
            TILE_DELAY_S = int(sys.argv[4]) / 1000.0
        serve(sys.argv[2], sys.argv[3])
    elif sys.argv[1:2] == ["deadport"] and len(sys.argv) == 3:
        deadport(sys.argv[2])
    elif sys.argv[1:] == ["selftest"]:
        sys.exit(selftest())
    else:
        print(__doc__, file=sys.stderr)
        sys.exit(2)
