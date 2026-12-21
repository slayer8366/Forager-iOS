#!/usr/bin/env python3
"""A tripwire for the privacy manifest's "no collected data" (the review's S1; RECORD -330; report section 10).

    network-tripwire.py [--source DIR ...] [--nm NM.txt ...] [--strings S.txt ...]

Fails (exit 1) if:
  1. a file under a --source folder (code and configuration: .kt .kts .swift .yml .yaml .plist .xcprivacy .json .strings;
     generated Xcode projects skipped), outside comment lines, holds a URL scheme, an IPv4 literal, or a networking API name
     (SOURCE_PATTERNS), other than Apple's property-list DTD line;
  2. an `nm` file of the app's code imports a networking symbol (NETWORK_IMPORT) outside EXPECTED_IMPORTS;
  3. a `strings` file of the app's code holds a URL-shaped string outside EXPECTED_URLS.
The expected lists are what the app's code carried at 7953434 (app run 47626448284, artifact privacy-manifest): MapLibre
Native's HTTP file source and reachability monitor, and library constants, none a request the app makes (its map style is
inline with no sources). A new entry is a decision for the owner (collected data), not an update to this list.

Since RECORD -351 (the owner: "Allow exactly those two lines (Recommended)"):
- two source lines are allowed, each by its file's name and its whole text (ALLOWED_SOURCE_LINES): the GPX writer's two XML
  namespace identifiers in Forager's shared GpxEncoder.kt, which nothing fetches; any other URL in that file still fails;
- with `--binary`, each of the GPX namespace allowances must be seen in the binaries read, or the run fails (the review's
  S11), so an allowance the code no longer needs cannot stay on the list unnoticed;
- a `--binary` file is read directly and its strings taken in both encodings: runs of printable ASCII (as `strings -a`) and
  runs of printable UTF-16LE (as `strings -el`), since Kotlin/Native keeps a string constant as UTF-16, which `strings`
  never shows (the planner's ruling, RECORD -351). Their URLs are checked against EXPECTED_URLS as --strings files' are.
Since RECORD -390 (the owner: "Allow exactly those (Recommended)"):
- the binary may carry exactly the string https://tiles.invalid (TILE_PLACEHOLDER_URLS), the tile server's placeholder base
  that app/build.gradle.kts generates when FORAGER_TILE_BASE is unset; with `--binary` it must be seen, as the GPX
  allowances must; any URL built on it (a path after it) is still refused;
- one source line is allowed once (ALLOWED_ONCE_SOURCE_LINES): the frame's BaseStyle.Uri call site, by its file's name and
  its whole text; a second copy of it, in that file or any other scanned file, fails as any BaseStyle.Uri line does.
Since the owner's 2026-12-20 answer for P6b ("Allow those two, as Android (Recommended)"):
- two source lines are allowed, each by its file's name and its whole text (ALLOWED_SOURCE_LINES): the OpenTopoMap and the
  OpenStreetMap tile templates Android draws its Topo and Street maps from, in the frame's MapTypeTiles.kt; any other URL in
  that file, or a third template anywhere, still fails;
- the binary may carry exactly those two templates (MAP_TYPE_TILE_URLS), each recorded with its Android source; with
  `--binary` each must be seen, as the GPX and placeholder allowances must.
Since the owner's 2026-12-21 answer for the User-Agent ("Set it under the library (Recommended)"):
- two Swift source lines are allowed, by file name and whole text (ALLOWED_SOURCE_LINES): the two lines of iosApp's
  MapNetworkAgent.swift that name URLSessionConfiguration, the configuration it hands the map library's network layer with
  the app's agent; a third such line, or one of them in another file, still fails.
Since the owner's 2026-12-20 answer for the User-Agent ("Same as Android (Recommended)"):
- one source line is allowed (ALLOWED_SOURCE_LINES): the app's User-Agent contact in map/AppUserAgent.kt, Android's
  AppUserAgent.CONTACT word for word; any other URL in that file still fails;
- the binary may carry exactly the website the scanner reads in it (APP_USER_AGENT_URLS); with `--binary` it must be seen.
Since the owner's "As Android, links too (Recommended)" (2026-12-20):
- two source lines are allowed, by file name and whole text (ALLOWED_SOURCE_LINES): the map credits list's two links in
  MapCreditLinks.kt, Trail Map's style attribution as Android's "i" shows it (Protomaps' basemaps page, OpenStreetMap's
  copyright page), each opened in the phone's browser on a tap, never fetched by the app;
- the binary may carry exactly those two strings, whole (CREDIT_LINK_URLS): Kotlin/Native keeps each constant whole as
  UTF-16LE; with `--binary` each must be seen, as the GPX allowances must; any other link still fails.
Since the owner's "Tolerate tails on that one (Recommended)" (2026-12-20):
- in the UTF-16LE scan only, Compose resources' XML namespace http://schemas.android.com/aapt (UTF16_TAIL_TOLERANT_URL) is
  accepted with characters run on after it (a neighbouring constant's start), and each such find is printed with its tail;
  every other entry, and that one in ASCII, --strings files or the sources, stays exact. `--self-test` runs the cases.
Since the owner's ruling of 2026-12-20 (offline maps P6c: "The iPhone watches the signal through Apple's NWPathMonitor; the
CI tripwire allows exactly that one use, as it did for the style line"):
- one more source line is allowed once (ALLOWED_ONCE_SOURCE_LINES): `import platform.Network.*` in IosNetworkSignal.kt, by
  file name and whole text; a second platform.Network line, in that file or any other, fails. The symbols it links
  (`_nw_path_monitor_*`, `_nw_path_get_status`) are already in EXPECTED_IMPORTS (MapLibre Native's reachability); any
  other `_nw_` import still fails.
Standard library only. Exit 2 on a usage or read error.
"""
import argparse
import os
import re
import sys

EXPECTED_URLS = {
    "https://demotiles.maplibre.org",  # MapLibre Native's tile_server_options and MapLibre Compose's default; unused
    "pmtiles://",  # MapLibre Native's pmtiles source's scheme
    "maplibre://maps/style",  # MapLibre Native's tile_server_options: its own style-URL template, resolved, not fetched as is
    "http://www.unicode.org/copyright.html",  # ICU
    "http://www.w3.org/1999/xlink", "http://www.w3.org/2000/svg", "http://www.w3.org/2000/xmlns/",
    "http://www.w3.org/XML/1998/namespace",  # XML namespaces (Skia's SVG, expat)
    "http://www.iec.ch", "http://ns.adobe.com/xap/1.0/", "http://scripts.sil.org/OFL",  # colour profiles, XMP, font licence
    "https://youtrack.jetbrains.com/issue/KT-42254", "https://youtrack.jetbrains.com/issue/KT-85559",  # Kotlin runtime messages
}
# RECORD -351 (the owner: "Allow exactly those two lines (Recommended)", the same word for the binary): the GPX writer's two
# XML namespace identifiers (Forager's shared GpxEncoder.kt), written into a shared file and never fetched. Whether the binary
# scan sees each is printed on every run.
GPX_NAMESPACE_URLS = {"https://zynergy-labs.com/forager/gpx/1", "http://www.topografix.com/GPX/1/1"}
EXPECTED_URLS |= GPX_NAMESPACE_URLS
# RECORD -354 (the owner: "Allow exactly these 7 (Recommended)"): the UTF-16LE strings the first --binary scan found in the
# app's code (plant run 47884461001), each with its suspected source, read from its text, not checked in the libraries.
EXPECTED_URLS |= {
    "http://schemas.android.com/aapt", "http://schemas.android.com/apk/res/android",  # XML namespace names: Compose resources' vector parser
    "https://demotiles.maplibre.org/style.json",  # MapLibre Compose's default style; the app passes its own inline style
    "https://maplibre.org/",  # MapLibre Compose's attribution text
    "https://goo.gle/compose-feedback",  # a Compose error message
    "https://issuetracker.google.com/issues/new?component=413107&template=1096568.",  # a Compose error message
    "https://youtrack.jetbrains.com/issue/CMP-720",  # a Compose Multiplatform message
}
# RECORD -390 (the owner: "Allow exactly those (Recommended)"): the tile server's placeholder base, a reserved name (RFC 2606)
# that never resolves; source: app/build.gradle.kts (generateTileServerBase) writes it into the generated TileServerBase.kt
# when FORAGER_TILE_BASE is unset, and map/TileServer.kt builds every tile-server URL from it at run time, so the base alone is
# in the binary. Whether the binary scan sees it is printed on every run and, with --binary, gated.
TILE_PLACEHOLDER_URLS = {"https://tiles.invalid"}
EXPECTED_URLS |= TILE_PLACEHOLDER_URLS
# P6b (the owner, 2026-12-20: "Allow those two, as Android (Recommended)"): Topo's and Street's tile templates, written whole as
# Android writes them; source: the frame's MapTypeTiles.kt, the two lines allowed below. Whether the binary scan sees each is
# printed on every run and, with --binary, gated.
MAP_TYPE_TILE_URLS = {
    "https://a.tile.opentopomap.org/{z}/{x}/{y}.png",  # Topo: Android's ui/map/Basemap.kt:168 (OpenTopoMap)
    "https://tile.openstreetmap.org/{z}/{x}/{y}.png",  # Street: Android's ui/map/street/StreetMap.kt:26 (OpenStreetMap)
}
EXPECTED_URLS |= MAP_TYPE_TILE_URLS
# The owner, 2026-12-20, for the User-Agent: "Same as Android (Recommended)": every map request carries the app's User-Agent,
# whose contact is "+<website>; <support address>" (Android's net/AppUserAgent.kt CONTACT); source: map/AppUserAgent.kt, the
# line allowed below. The URL-shaped part the scanner reads in the binary is the website alone. Seen or failed, with --binary.
APP_USER_AGENT_URLS = {"https://zynergy-labs.com"}
EXPECTED_URLS |= APP_USER_AGENT_URLS
# The owner, 2026-12-20, "Tolerate tails on that one (Recommended)" (rejected: "Read exact text lengths", "Record '…/aaptq' as
# seen"): this one recorded entry, Compose resources' XML namespace (a label the vector parser compares, never fetched), may be
# found with extra characters run on after it, and only by the UTF-16LE scan. Cause: app 50669110331 and 50669083623 read
# "http://schemas.android.com/aaptq": Kotlin/Native keeps string constants as UTF-16LE side by side, and with no break between
# this one and the next the scan's printable run took the next one's first character. Every other entry stays exact, in
# every scan, and the source scan is unchanged. One name, not a list: a second entry would need a code change.
UTF16_TAIL_TOLERANT_URL = "http://schemas.android.com/aapt"
# The owner, 2026-12-20, "As Android, links too (Recommended)": the map credits list's two links (source: MapCreditLinks.kt, the
# attribution Trail Map v4's style declares, map-style/forager-street-v4.json:289 at Forager pre-main 970abaac5; opened in the
# phone's browser on a tap, never fetched by the app). Whole strings, UTF-16LE in the app's code. Seen, with --binary, or the run fails.
CREDIT_LINK_URLS = {"https://github.com/protomaps/basemaps", "https://osm.org/copyright"}
EXPECTED_URLS |= CREDIT_LINK_URLS
EXPECTED_IMPORTS = {
    "_OBJC_CLASS_$_NSURL", "_OBJC_CLASS_$_NSURLComponents", "_OBJC_CLASS_$_NSURLQueryItem",
    "_OBJC_CLASS_$_NSURLSession", "_OBJC_CLASS_$_NSURLSessionConfiguration",  # MapLibre Native's HTTPFileSource
    "_nw_path_get_status", "_nw_path_monitor_cancel", "_nw_path_monitor_create", "_nw_path_monitor_set_queue",
    "_nw_path_monitor_set_update_handler", "_nw_path_monitor_start",  # MapLibre Native's reachability
}
NETWORK_IMPORT = re.compile(
    r"^(_OBJC_CLASS_\$_NS(URL|Stream|Net|Host|InputStream|OutputStream)[A-Za-z]*|_nw_[a-z_]+|"
    r"_CF(Network|HTTP|Stream|Socket|Host|URLRequest)[A-Za-z]*|"
    r"_(getaddrinfo|socket|connect|gethostbyname|gethostbyname2|send|recv|sendto|recvfrom|sendmsg|recvmsg|bind|listen|accept))$"
)
URL_IN_STRINGS = re.compile(r"[a-z][a-z0-9+.-]*://[A-Za-z0-9./_{}%?=&:@~#-]*")
SOURCE_PATTERNS = [
    ("URL scheme", re.compile(r"\b[a-z][a-z0-9+.-]*://")),
    ("IPv4 literal", re.compile(r"(?<![\d.])(\d{1,3}\.){3}\d{1,3}(?![\d.])")),
    ("networking API", re.compile(
        r"NSURLSession|URLSession|NSURLConnection|NSURLRequest|CFNetwork|CFStream|platform\.Network|nw_connection|"
        r"nw_endpoint|NSStream|\bktor\b|HttpClient|java\.net|okhttp|WebSocket|BaseStyle\.Uri|getaddrinfo|\bsocket\(")),
]
SOURCE_SUFFIXES = (".kt", ".kts", ".swift", ".yml", ".yaml", ".plist", ".xcprivacy", ".json", ".strings")
# RECORD -351: exactly these lines, by file name and whole text (indentation included, the line ending excluded).
ALLOWED_SOURCE_LINES = {
    # The owner, 2026-12-20: the credits list's two links.
    ("MapCreditLinks.kt", 'internal const val PROTOMAPS_BASEMAPS_URL = "https://github.com/protomaps/basemaps"'),
    ("MapCreditLinks.kt", 'internal const val OSM_COPYRIGHT_URL = "https://osm.org/copyright"'),
    ("GpxEncoder.kt", '    private const val FORAGER_NAMESPACE = "https://zynergy-labs.com/forager/gpx/1"'),
    ("GpxEncoder.kt", '            "<gpx version=\\"1.1\\" creator=\\"Forager\\" xmlns=\\"http://www.topografix.com/GPX/1/1\\" " +'),
    # P6b (the owner, 2026-12-20): exactly these two template lines.
    ("MapTypeTiles.kt", 'private const val OPEN_TOPO_MAP_TILES = "https://a.tile.opentopomap.org/{z}/{x}/{y}.png"'),
    ("MapTypeTiles.kt", 'private const val OPEN_STREET_MAP_TILES = "https://tile.openstreetmap.org/{z}/{x}/{y}.png"'),
    # The owner, 2026-12-20 ("Same as Android (Recommended)"): exactly this User-Agent contact line.
    ("AppUserAgent.kt", 'const val APP_USER_AGENT_CONTACT = "+https://zynergy-labs.com; support@zynergy-labs.com"'),
    # The owner, 2026-12-21, "Set it under the library (Recommended)": "A small Swift piece hands the library's network layer
    # our agent before the first map. Covers every request, Android's exact form. Uses an interface the library doesn't
    # publish, and needs two Swift lines naming URLSessionConfiguration allowed in the tripwire. The gate catches it if it
    # ever stops working." Exactly these two lines, in iosApp's MapNetworkAgent.swift; it fetches nothing itself.
    ("MapNetworkAgent.swift", '    @objc func sessionConfiguration() -> URLSessionConfiguration {'),
    ("MapNetworkAgent.swift", '        let configuration = URLSessionConfiguration.default'),
}
# RECORD -390: the frame's base-style seam, the one BaseStyle.Uri call site (P6 draws downloaded areas through it), by file
# name and whole text, allowed once across every source scanned.
ALLOWED_ONCE_SOURCE_LINES = {
    ("FrameBaseStyle.kt", "private fun serverStyle(): BaseStyle = BaseStyle.Uri(tileServerUrl(TRAIL_STYLE_PATH))"),
    # The owner, 2026-12-20 (offline maps P6c): the signal watch on nw_path_monitor, its one import line.
    ("IosNetworkSignal.kt", "import platform.Network.*"),
}
ALLOWED_SOURCE_LINE = re.compile(r'<!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1\.0//EN" "http://www\.apple\.com/DTDs/PropertyList-1\.0\.dtd">')
COMMENT = re.compile(r"^\s*(//|/\*|\*|#|<!--)")


def scan_sources(roots):
    findings, files = [], 0
    allowed_once_seen = set()
    for root in roots:
        if not os.path.isdir(root):
            raise OSError(f"no folder {root}")
        for d, dirs, names in os.walk(root):
            dirs[:] = [x for x in dirs if not x.endswith(".xcodeproj") and x != "build"]
            for n in sorted(names):
                if not n.endswith(SOURCE_SUFFIXES):
                    continue
                p = os.path.join(d, n)
                files += 1
                with open(p, encoding="utf-8", errors="replace") as f:
                    in_xml_comment = False
                    for i, line in enumerate(f, 1):
                        if "<!--" in line:
                            in_xml_comment = "-->" not in line.split("<!--", 1)[1]
                            continue
                        if in_xml_comment:
                            in_xml_comment = "-->" not in line
                            continue
                        if COMMENT.match(line) or ALLOWED_SOURCE_LINE.search(line):
                            continue
                        if (n, line.rstrip("\r\n")) in ALLOWED_SOURCE_LINES:
                            continue
                        key = (n, line.rstrip("\r\n"))
                        if key in ALLOWED_ONCE_SOURCE_LINES and key not in allowed_once_seen:
                            allowed_once_seen.add(key)
                            continue
                        for what, rx in SOURCE_PATTERNS:
                            m = rx.search(line)
                            if m:
                                findings.append(f"{p}:{i}: {what} '{m.group(0)}'")
    return findings, files


ASCII_RUN = re.compile(rb"[\x20-\x7e]{4,}")
UTF16_RUN = re.compile(rb"(?:[\x20-\x7e]\x00){4,}")


def binary_urls(data):
    """The URL-shaped strings in [data]'s printable ASCII runs and in its printable UTF-16LE runs, at either byte alignment."""
    ascii_urls, utf16_urls = set(), set()
    for m in ASCII_RUN.finditer(data):
        ascii_urls.update(URL_IN_STRINGS.findall(m.group(0).decode("ascii")))
    for start in (0, 1):
        for m in UTF16_RUN.finditer(data, start):
            if m.start() % 2 != start:
                continue
            utf16_urls.update(URL_IN_STRINGS.findall(m.group(0).decode("utf-16-le")))
    return ascii_urls, utf16_urls


def self_test():
    """The tail tolerance's cases (the owner, 2026-12-20, "Tolerate tails on that one (Recommended)"), each on a made-up binary
    holding every allowance the scan must see, run through this tool as a separate process. Prints each case; exit 1 if any
    case is not as expected."""
    import subprocess
    import tempfile

    def u16(text):
        return b"\x00\x00" + text.encode("utf-16-le") + b"\x00\x00"

    seen_needed = sorted(GPX_NAMESPACE_URLS | TILE_PLACEHOLDER_URLS | CREDIT_LINK_URLS | MAP_TYPE_TILE_URLS | APP_USER_AGENT_URLS)
    base = b"".join(u16(x) for x in seen_needed)
    aapt = "http://schemas.android.com/aapt"
    cases = [
        # (name, extra binary bytes, source file text or None, expected exit, a line the output must hold)
        ("a clean binary passes", u16(aapt), None, 0, "OK: the network tripwire"),
        ("the aapt namespace with a tail, UTF-16LE, passes and is named", u16(aapt + "q"), None, 0,
         "the binary's UTF-16LE scan found 'http://schemas.android.com/aaptq': the allowed 'http://schemas.android.com/aapt' with the tail 'q'"),
        ("the tile placeholder with a tail, UTF-16LE, fails", u16("https://tiles.invalid/style/trail-v4.json"), None, 1,
         "the binary carries the URL 'https://tiles.invalid/style/trail-v4.json'"),
        ("a credit link with a tail, UTF-16LE, fails", u16("https://osm.org/copyrightq"), None, 1,
         "the binary carries the URL 'https://osm.org/copyrightq'"),
        ("another library URL with a tail, UTF-16LE, fails", u16("https://maplibre.org/q"), None, 1,
         "the binary carries the URL 'https://maplibre.org/q'"),
        # P6b's allowances stay exact (the planner, 2026-12-20: a tail on one of them must fail).
        ("a map type tile template with a tail, UTF-16LE, fails", u16("https://tile.openstreetmap.org/{z}/{x}/{y}.pngq"), None, 1,
         "the binary carries the URL 'https://tile.openstreetmap.org/{z}/{x}/{y}.pngq'"),
        ("the User-Agent website with a tail, UTF-16LE, fails", u16("https://zynergy-labs.com/q"), None, 1,
         "the binary carries the URL 'https://zynergy-labs.com/q'"),
        ("the aapt namespace with a tail, ASCII, fails", b"\x00" + (aapt + "q").encode("ascii") + b"\x00", None, 1,
         "the binary carries the URL 'http://schemas.android.com/aaptq'"),
        ("the aapt namespace in a source file fails", b"", 'private const val NS = "http://schemas.android.com/aaptq"\n', 1,
         "URL scheme 'http://'"),
        # The owner, 2026-12-21: exactly the two allowed URLSessionConfiguration lines, in MapNetworkAgent.swift only.
        ("the two allowed URLSessionConfiguration lines pass", b"",
         ("MapNetworkAgent.swift", "    @objc func sessionConfiguration() -> URLSessionConfiguration {\n"
                                   "        let configuration = URLSessionConfiguration.default\n"), 0, "OK: the network tripwire"),
        ("a third URLSessionConfiguration line in that file fails", b"",
         ("MapNetworkAgent.swift", "    @objc func sessionConfiguration() -> URLSessionConfiguration {\n"
                                   "        let configuration = URLSessionConfiguration.default\n"
                                   "        let other = URLSessionConfiguration.ephemeral\n"), 1, "MapNetworkAgent.swift:3: networking API 'URLSession'"),
        ("an allowed URLSessionConfiguration line in another file fails", b"",
         ("OtherAgent.swift", "        let configuration = URLSessionConfiguration.default\n"), 1, "OtherAgent.swift:1: networking API 'URLSession'"),
    ]
    bad = 0
    with tempfile.TemporaryDirectory() as d:
        for i, (name, extra, source, want, line) in enumerate(cases):
            binary = os.path.join(d, f"binary-{i}")
            with open(binary, "wb") as f:
                f.write(base + extra)
            args = [sys.executable, "-I", os.path.abspath(__file__), "--binary", binary]
            if source is not None:
                src = os.path.join(d, f"src-{i}")
                os.makedirs(src)
                # A source is its text, planted as Planted.kt, or (file name, text).
                file_name, text = source if isinstance(source, tuple) else ("Planted.kt", source)
                with open(os.path.join(src, file_name), "w") as f:
                    f.write(text)
                args += ["--source", src]
            r = subprocess.run(args, capture_output=True, text=True)
            ok = r.returncode == want and line in r.stdout
            bad += 0 if ok else 1
            print(f"{'PASS' if ok else 'FAIL'} {name}: exit {r.returncode} (expected {want}); {'the line' if line in r.stdout else 'NOT the line'} '{line}'")
            if not ok:
                print(r.stdout)
    print("network-tripwire self-test: " + ("all cases as expected" if bad == 0 else f"{bad} case(s) not as expected"))
    return 1 if bad else 0


def main():
    if sys.argv[1:] == ["--self-test"]:
        return self_test()
    ap = argparse.ArgumentParser()
    ap.add_argument("--source", action="append", default=[])
    ap.add_argument("--nm", action="append", default=[])
    ap.add_argument("--strings", action="append", default=[])
    ap.add_argument("--binary", action="append", default=[])
    a = ap.parse_args()
    if not (a.source or a.nm or a.strings or a.binary):
        print("REFUSED: nothing to scan")
        return 2
    fail = []
    try:
        if a.source:
            found, files = scan_sources(a.source)
            print(f"sources: {files} files under {', '.join(a.source)}; findings: {len(found)}")
            if files == 0:
                print("REFUSED: no source file read")
                return 2
            fail += [f"the app's sources: {x}" for x in found]
        imports = set()
        for p in a.nm:
            with open(p, encoding="utf-8", errors="replace") as f:
                for line in f:
                    parts = line.split()
                    if len(parts) >= 2 and parts[-2] == "U" and NETWORK_IMPORT.match(parts[-1]):
                        imports.add(parts[-1])
        urls = set()
        for p in a.strings:
            with open(p, encoding="utf-8", errors="replace") as f:
                for line in f:
                    urls.update(URL_IN_STRINGS.findall(line))
        for p in a.binary:
            with open(p, "rb") as f:
                data = f.read()
            ascii_urls, utf16_urls = binary_urls(data)
            # UTF16_TAIL_TOLERANT_URL with a tail, found UTF-16LE only: taken as the entry itself, and said so every time.
            for x in sorted(utf16_urls):
                if x != UTF16_TAIL_TOLERANT_URL and x.startswith(UTF16_TAIL_TOLERANT_URL):
                    print(f"the binary's UTF-16LE scan found '{x}': the allowed '{UTF16_TAIL_TOLERANT_URL}' with the tail "
                          f"'{x[len(UTF16_TAIL_TOLERANT_URL):]}' (the owner, 2026-12-20: tolerated on this entry only)")
                    utf16_urls = (utf16_urls - {x}) | {UTF16_TAIL_TOLERANT_URL}
            print(f"{p}: URL-shaped strings, ASCII: {len(ascii_urls)}; UTF-16LE: {len(utf16_urls)}: {' '.join(sorted(utf16_urls))}")
            urls.update(ascii_urls)
            urls.update(utf16_urls)
    except OSError as e:
        print(f"REFUSED: cannot read the inputs: {e}")
        return 2
    if a.nm:
        print(f"networking imports in the binary: {len(imports)}: {' '.join(sorted(imports))}")
        fail += [f"the binary imports {x}, not on the recorded list" for x in sorted(imports - EXPECTED_IMPORTS)]
    if a.strings or a.binary:
        print(f"URL-shaped strings in the binary: {len(urls)}: {' '.join(sorted(urls))}")
        for x in sorted(GPX_NAMESPACE_URLS):
            print(f"RECORD -351's GPX namespace {x}: {'seen' if x in urls else 'not seen'} in the binary scan")
        # The review's S11: with the binaries read (--binary), an allowance not seen there fails, so a stale one cannot stay.
        for x in sorted(TILE_PLACEHOLDER_URLS):
            print(f"RECORD -390's tile placeholder {x}: {'seen' if x in urls else 'not seen'} in the binary scan")
        for x in sorted(MAP_TYPE_TILE_URLS):
            print(f"P6b's map type tile template {x}: {'seen' if x in urls else 'not seen'} in the binary scan")
        for x in sorted(APP_USER_AGENT_URLS):
            print(f"P6b's User-Agent website {x}: {'seen' if x in urls else 'not seen'} in the binary scan")
        for x in sorted(CREDIT_LINK_URLS):
            print(f"the map credits link {x}: {'seen' if x in urls else 'not seen'} in the binary scan")
        if a.binary:
            fail += [f"'{x}' is allowed (the owner, 2026-12-20) but not seen in the binary scan" for x in sorted(CREDIT_LINK_URLS - urls)]
            fail += [f"'{x}' is allowed (RECORD -351) but not seen in the binary scan" for x in sorted(GPX_NAMESPACE_URLS - urls)]
            fail += [f"'{x}' is allowed (RECORD -390) but not seen in the binary scan" for x in sorted(TILE_PLACEHOLDER_URLS - urls)]
            fail += [f"'{x}' is allowed (P6b, the owner's 2026-12-20 answer) but not seen in the binary scan" for x in sorted(MAP_TYPE_TILE_URLS - urls)]
            fail += [f"'{x}' is allowed (P6b's User-Agent, the owner's 2026-12-20 answer) but not seen in the binary scan" for x in sorted(APP_USER_AGENT_URLS - urls)]
        fail += [f"the binary carries the URL '{x}', not on the recorded list" for x in sorted(urls - EXPECTED_URLS)]
    if fail:
        for x in fail:
            print(f"FAIL: {x}")
        print("FAIL: the network tripwire: the app may now send data off the phone; the manifest's collected data is the owner's call")
        return 1
    print("OK: the network tripwire: no URL or networking API in the app's own sources, and the binary's networking imports and URL strings are only the recorded library ones")
    return 0


if __name__ == "__main__":
    sys.exit(main())
