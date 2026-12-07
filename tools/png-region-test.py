#!/usr/bin/env python3
# S2 control (RECORD -349): app.yml starts on this push; its run is cancelled by hand, so full.yml must dispatch it.
"""Self-test for tools/png-region.py on synthetic PNGs made here, standard library only. Runs on Linux (app.yml's
png-region job). Usage: python3 tools/png-region-test.py. Prints one line per case and exits 1 if any case fails.

The PNGs are written by an encoder in this file that applies each of the five row filters forward, so the reader's
inverse filters are checked against pixels known in advance, byte for byte, including filter type 3 (Average) on rows
whose left and upper neighbours are not zero.
"""
import importlib.util
import os
import random
import struct
import subprocess
import sys
import tempfile
import zlib

HERE = os.path.dirname(os.path.abspath(__file__))
TOOL = os.path.join(HERE, "png-region.py")
_spec = importlib.util.spec_from_file_location("png_region", TOOL)
png_region = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(png_region)

APP = (0xE0, 0x21, 0x8A)
WHITE = (0xFF, 0xFF, 0xFF)


def chunk(ctype, body):
    return struct.pack(">I", len(body)) + ctype + body + struct.pack(">I", zlib.crc32(ctype + body) & 0xFFFFFFFF)


def filter_row(ftype, line, prev, bpp):
    out = bytearray(len(line))
    for i in range(len(line)):
        left = line[i - bpp] if i >= bpp else 0
        up = prev[i]
        upleft = prev[i - bpp] if i >= bpp else 0
        if ftype == 0:
            pred = 0
        elif ftype == 1:
            pred = left
        elif ftype == 2:
            pred = up
        elif ftype == 3:
            pred = (left + up) >> 1
        else:
            pred = png_region.paeth(left, up, upleft)
        out[i] = (line[i] - pred) & 0xFF
    return out


def encode(pixels, width, height, alpha=False, filters=(0,), depth=8, colour_type=None, interlace=0, extra=()):
    """pixels: list of rows, each a list of (r, g, b) tuples. Row y uses filters[y % len(filters)]."""
    bpp = 4 if alpha else 3
    raw = bytearray()
    prev = bytearray(width * bpp)
    for y in range(height):
        line = bytearray()
        for px in pixels[y]:
            line += bytes(px) + (b"\xff" if alpha else b"")
        ftype = filters[y % len(filters)]
        raw.append(ftype)
        raw += filter_row(ftype, line, prev, bpp)
        prev = line
    ct = colour_type if colour_type is not None else (6 if alpha else 2)
    ihdr = struct.pack(">IIBBBBB", width, height, depth, ct, 0, 0, interlace)
    out = png_region.SIGNATURE + chunk(b"IHDR", ihdr)
    for ctype, body in extra:
        out += chunk(ctype, body)
    return out + chunk(b"IDAT", zlib.compress(bytes(raw))) + chunk(b"IEND", b"")


def solid(colour, w, h):
    return [[colour] * w for _ in range(h)]


results = []


def case(name, ok, detail=""):
    results.append(ok)
    print("%s %s%s" % ("ok  " if ok else "FAIL", name, (": " + detail) if detail else ""))


def write(tmp, name, data):
    path = os.path.join(tmp, name)
    with open(path, "wb") as f:
        f.write(data)
    return path


def run(path, *args):
    p = subprocess.run([sys.executable, "-I", TOOL, path] + list(args), capture_output=True, text=True)
    return p.returncode, p.stdout + p.stderr


def main():
    rnd = random.Random(20261118)
    with tempfile.TemporaryDirectory() as tmp:
        # 1. Decoding, byte for byte: random pixels, each filter type alone and all five mixed, RGB and RGBA.
        w, h = 37, 23
        pixels = [[tuple(rnd.randrange(256) for _ in range(3)) for _ in range(w)] for _ in range(h)]
        for alpha in (False, True):
            for filters in ((0,), (1,), (2,), (3,), (4,), (0, 1, 2, 3, 4), (3, 4, 1, 2, 0)):
                kind = "RGBA" if alpha else "RGB"
                path = write(tmp, "rand.png", encode(pixels, w, h, alpha, filters))
                header, _, rows, ch = png_region.read_png(path)
                got = [[tuple(r[x:x + 3]) for x in range(0, w * ch, ch)] for r in rows]
                bad = sum(1 for y in range(h) for x in range(w) if got[y][x] != pixels[y][x])
                case("decode %s filters %s" % (kind, filters), bad == 0 and header["colour_type"] == (6 if alpha else 2),
                     "%d of %d pixels differ" % (bad, w * h))

        # 2. Verdicts through the command line: exit status and the verdict line.
        for alpha in (False, True):
            for f in range(5):
                path = write(tmp, "app.png", encode(solid(APP, 40, 50), 40, 50, alpha, (f,)))
                code, out = run(path, "--colour", "0xFFE0218A")
                case("solid app colour, %s, filter %d passes at tolerance 0" % ("RGBA" if alpha else "RGB", f),
                     code == 0 and "PASS: 1600/1600" in out and "common colour E0218A: 1600 pixels" in out, out.strip().splitlines()[-1])
        path = write(tmp, "white.png", encode(solid(WHITE, 40, 50), 40, 50, False, (3,)))
        code, out = run(path, "--colour", "E0218A", "--tolerance", "24")
        case("white fails with exit 1", code == 1 and "FAIL: 0/1600" in out and "common colour FFFFFF" in out, out.strip().splitlines()[-1])
        half = [[APP if x < 20 else WHITE for x in range(40)] for _ in range(50)]
        path = write(tmp, "half.png", encode(half, 40, 50, True, (0, 1, 2, 3, 4)))
        code, out = run(path, "--colour", "E0218A")
        case("half app colour fails with exit 1", code == 1 and "FAIL: 800/1600" in out, out.strip().splitlines()[-1])
        near = (0xE2, 0x1F, 0x8C)  # two units off in every channel
        path = write(tmp, "near.png", encode(solid(near, 40, 50), 40, 50, False, (4,)))
        code4, out4 = run(path, "--colour", "E0218A", "--tolerance", "2")
        code1, out1 = run(path, "--colour", "E0218A", "--tolerance", "1")
        case("two units off passes at tolerance 2, fails at 1", code4 == 0 and code1 == 1,
             "%d / %d" % (code4, code1))
        # The band: 50 rows, band 0.8 skips 5 rows at each end. Outside it white, inside the colour.
        banded = [[WHITE] * 40 if y < 5 or y >= 45 else [APP] * 40 for y in range(50)]
        path = write(tmp, "band.png", encode(banded, 40, 50, False, (3,)))
        code, out = run(path, "--colour", "E0218A")
        case("white outside the middle band is not read", code == 0 and "band rows 5 to 44 (40 rows, 1600 pixels)" in out,
             out.strip().splitlines()[-1])
        inv = [[APP] * 40 if y < 5 or y >= 45 else [WHITE] * 40 for y in range(50)]
        path = write(tmp, "inv.png", encode(inv, 40, 50, False, (3,)))
        code, out = run(path, "--colour", "E0218A")
        case("the colour only outside the band fails", code == 1 and "FAIL: 0/1600" in out, out.strip().splitlines()[-1])
        three = [[APP] * 20 + [WHITE] * 15 + [(0, 0, 0)] * 5 for _ in range(50)]
        path = write(tmp, "three.png", encode(three, 40, 50, False, (2,)))
        code, out = run(path, "--colour", "E0218A", "--band", "1")
        lines = [l for l in out.splitlines() if "common colour" in l]
        # Expected lines built with the tool's own format, so no fraction is written out here (the E1 scan reads
        # four-decimal numbers as possible coordinates).
        want = ["png-region: common colour %s: %d pixels (%.4f)" % (c, n, n / 2000)
                for c, n in (("E0218A", 1000), ("FFFFFF", 750), ("000000", 250))]
        case("the three commonest colours, in order", lines == want, " | ".join(lines))
        path = write(tmp, "chunks.png", encode(solid(APP, 4, 4), 4, 4, extra=((b"sRGB", b"\x00"),)))
        code, out = run(path, "--colour", "E0218A", "--band", "1")
        case("ancillary chunk names are printed", "ancillary chunks: sRGB" in out, "")

        # 3. Unsupported kinds exit 2, never 0 or 1.
        good = encode(solid(APP, 4, 4), 4, 4)
        bad_crc = bytearray(good)
        bad_crc[-20] ^= 0xFF  # inside IDAT's body
        for name, data in (
            ("16-bit", encode(solid(APP, 4, 4), 4, 4, depth=16)),
            ("palette", encode(solid(APP, 4, 4), 4, 4, colour_type=3)),
            ("interlaced", encode(solid(APP, 4, 4), 4, 4, interlace=1)),
            ("bad CRC", bytes(bad_crc)),
            ("not a PNG", b"GIF89a" + b"\x00" * 40),
        ):
            path = write(tmp, "u.png", data)
            code, out = run(path, "--colour", "E0218A")
            case("%s is refused with exit 2" % name, code == 2 and "UNSUPPORTED" in out, out.strip().splitlines()[-1])
        code, out = run(os.path.join(tmp, "missing.png"), "--colour", "E0218A")
        case("a missing file is refused with exit 2", code == 2, out.strip())

        # 4. Review 6 S1: broken files that used to raise (a traceback, exit 1) or measure nothing (FAIL: 0/0, exit 1).
        # Exit 1 is what the control in app.yml reads as "the check failed on the colour", so each must be exit 2.
        short_ihdr = png_region.SIGNATURE + chunk(b"IHDR", struct.pack(">IIBBBB", 4, 4, 8, 2, 0, 0))  # 12 bytes
        short_ihdr += chunk(b"IDAT", zlib.compress(b"\x00" * 13 * 4)) + chunk(b"IEND", b"")
        for name, data, args in (
            ("a file cut inside IEND's CRC", good[:-2], ()),
            ("a 12-byte header chunk", short_ihdr, ()),
            ("width 0", encode(solid(APP, 0, 4), 0, 4), ()),
            ("height 0", encode([], 4, 0), ()),
            ("a band that holds no pixels", encode(solid(APP, 4, 2), 4, 2), ("--band", "0.01")),
        ):
            path = write(tmp, "s1.png", data)
            code, out = run(path, "--colour", "E0218A", *args)
            lines = out.strip().splitlines()
            case("%s is refused with exit 2" % name, code == 2 and "UNSUPPORTED" in out,
                 "exit %d: %s" % (code, lines[-1] if lines else "(no output)"))

        # 5. Review 6 S2. (a) One channel out by tolerance + 1, the other two exact, one case per channel: a pixel
        # matches only when every channel is within the tolerance. Two cases are needed to catch either `and` alone
        # made `or`; the third is the remaining channel.
        for i, name in enumerate(("R", "G", "B")):
            px = list(APP)
            px[i] = px[i] + 9 if px[i] + 9 <= 255 else px[i] - 9
            path = write(tmp, "chan.png", encode(solid(tuple(px), 40, 50), 40, 50, False, (0,)))
            code, out = run(path, "--colour", "E0218A", "--tolerance", "8")
            case("only %s out by 9 fails at tolerance 8" % name, code == 1 and "FAIL: 0/1600" in out,
                 "exit %d: %s" % (code, out.strip().splitlines()[-1]))
        # (b) The threshold between whole and half: 97, 98 and 99 of every 100 pixels, threshold 0.98, band 1.
        for k, want_code in ((97, 1), (98, 0), (99, 0)):
            mixed = [[APP if x < k else WHITE for x in range(100)] for _ in range(10)]
            path = write(tmp, "mix.png", encode(mixed, 100, 10, False, (1,)))
            code, out = run(path, "--colour", "E0218A", "--threshold", "0.98", "--band", "1")
            case("%d of 100 the colour exits %d at threshold 0.98" % (k, want_code),
                 code == want_code and "%d/1000 pixels" % (k * 10) in out,
                 "exit %d: %s" % (code, out.strip().splitlines()[-1]))
        # (c) Paeth from hand-written bytes, not through png_region.paeth or this file's encoder. 2x2 RGB; row 0 filter 0,
        # row 1 filter 4. Row 0 is (20,20,60) (25,10,50). Row 1, pixel 0: the predictor is the byte above (a = c = 0), so
        # raw 246, 5, 40 decode to 10, 25, 100. Pixel 1, a = left, b = up, c = up-left, p = a + b - c:
        #   R: a 10, b 25, c 20; pa |b-c| 5, pb |a-c| 10, pc |p-c| 5. Tie pa = pc: the rule takes a, 10. Raw 190 -> 200.
        #   G: a 25, b 10, c 20; pa 10, pb 5, pc 5. Tie pb = pc: the rule takes b, 10. Raw 191 -> 201.
        #   B: a 100, b 50, c 60; pa 10, pb 40, pc 30. No tie: a, 100. Raw 102 -> 202.
        raw = bytes([0, 20, 20, 60, 25, 10, 50, 4, 246, 5, 40, 190, 191, 102])
        data = (png_region.SIGNATURE + chunk(b"IHDR", struct.pack(">IIBBBBB", 2, 2, 8, 2, 0, 0, 0))
                + chunk(b"IDAT", zlib.compress(raw)) + chunk(b"IEND", b""))
        path = write(tmp, "paeth.png", data)
        _, _, rows, _ = png_region.read_png(path)
        want_rows = [bytearray([20, 20, 60, 25, 10, 50]), bytearray([10, 25, 100, 200, 201, 202])]
        case("Paeth against hand-written bytes, both ties", rows == want_rows, " | ".join(r.hex() for r in rows))

        # 6. The refusals review 6 S2 lists as untested, each with its own message.
        ihdr4 = chunk(b"IHDR", struct.pack(">IIBBBBB", 4, 4, 8, 2, 0, 0, 0))
        rows4 = b"\x00" + bytes(APP) * 4
        idat4 = chunk(b"IDAT", zlib.compress(rows4 * 4))
        iend = chunk(b"IEND", b"")
        sig = png_region.SIGNATURE
        for name, data, msg in (
            ("a file cut in half", good[:len(good) // 2], "truncated"),
            ("no IEND chunk", good[:-12], "no IEND chunk"),
            ("no IDAT chunk", sig + ihdr4 + iend, "no IDAT chunk"),
            ("image data that does not inflate", sig + ihdr4 + chunk(b"IDAT", b"not a zlib stream") + iend,
             "does not inflate"),
            ("image data one byte too long", sig + ihdr4 + chunk(b"IDAT", zlib.compress(rows4 * 4 + b"\x00")) + iend,
             "image data is 53 bytes, expected 52"),
            ("an unknown filter byte", sig + ihdr4 + chunk(b"IDAT", zlib.compress(rows4 * 3 + b"\x07" + bytes(APP) * 4))
             + iend, "row 3 has filter type 7"),
        ):
            path = write(tmp, "r.png", data)
            code, out = run(path, "--colour", "E0218A")
            case("%s is refused with exit 2" % name, code == 2 and "UNSUPPORTED" in out and msg in out,
                 "exit %d: %s" % (code, out.strip().splitlines()[-1]))

        # 7. --band must lie in (0, 1]: 1.2 used to read rows outside the image's middle and pass.
        path = write(tmp, "app.png", encode(solid(APP, 40, 50), 40, 50))
        for band in ("1.2", "0", "nan"):
            code, out = run(path, "--colour", "E0218A", "--band", band)
            case("--band %s is refused with exit 2" % band, code == 2 and "band must be" in out,
                 "exit %d: %s" % (code, out.strip().splitlines()[-1]))

        # 8. Recorded, not a ruling (review 6 N8): alpha is ignored by design (png-region.py's docstring), so a fully
        # transparent image of the colour passes. This case pins today's behaviour; the planner may rule otherwise.
        clear = b"".join(b"\x00" + (bytes(APP) + b"\x00") * 4 for _ in range(4))
        data = (sig + chunk(b"IHDR", struct.pack(">IIBBBBB", 4, 4, 8, 6, 0, 0, 0))
                + chunk(b"IDAT", zlib.compress(clear)) + iend)
        path = write(tmp, "clear.png", data)
        code, out = run(path, "--colour", "E0218A", "--band", "1")
        case("alpha 0 everywhere: today it passes (alpha ignored)", code == 0 and "PASS: 16/16" in out,
             "exit %d: %s" % (code, out.strip().splitlines()[-1]))

    failed = results.count(False)
    print("png-region-test: %d cases, %d failed" % (len(results), failed))
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
