#!/usr/bin/env bash
# The control for tools/msun-ref/fetch-source.sh (docs/audits/2026-12-07-ci-trim-ios.md, part 7). Serves a stub on
# 127.0.0.1 (Python's standard library; no network) and checks, each against its prediction:
#   1. the old command (curl -sS --fail, no retry) fails on a source that answers 503 twice, at its first request;
#   2. fetch-source.sh fetches that source on its third request, and fetch-pinned.sh accepts the decoded file against
#      its true size and SHA-256;
#   3. the same file with a wrong SHA-256 pin is refused by fetch-pinned.sh and not written;
#   4. fetch-source.sh fails on a source that answers 503 every time, after four requests.
# Run from anywhere: bash tools/msun-ref/fetch-source-test.sh. Prints one line per case; exit 1 if any is not as predicted.
set -u
here=$(cd "$(dirname "$0")" && pwd)
work=$(mktemp -d)
trap 'kill "$server" 2>/dev/null; rm -rf "$work"' EXIT
printf 'int msun_stub(void) { return 17; }\n' > "$work/stub.c"
size=$(wc -c < "$work/stub.c" | tr -d ' ')
if command -v sha256sum >/dev/null 2>&1; then sha=$(sha256sum "$work/stub.c" | cut -d' ' -f1); else sha=$(shasum -a 256 "$work/stub.c" | cut -d' ' -f1); fi
base64 < "$work/stub.c" > "$work/stub.b64"

# /flaky-N answers 503 to its first two requests and then the base64 file; /dead answers 503 always. Every request is
# appended to requests.log as its path.
python3 -I -c '
import http.server, sys, os
work = sys.argv[1]
body = open(os.path.join(work, "stub.b64"), "rb").read()
counts = {}
class H(http.server.BaseHTTPRequestHandler):
    def do_GET(self):
        path = self.path.split("?")[0]
        with open(os.path.join(work, "requests.log"), "a") as f:
            f.write(path + "\n")
        counts[path] = counts.get(path, 0) + 1
        if path.startswith("/flaky") and counts[path] > 2:
            self.send_response(200); self.send_header("Content-Length", str(len(body))); self.end_headers()
            self.wfile.write(body)
        else:
            self.send_response(503); self.send_header("Content-Length", "0"); self.end_headers()
    def log_message(self, *a):
        pass
s = http.server.HTTPServer(("127.0.0.1", 0), H)
open(os.path.join(work, "port"), "w").write(str(s.server_address[1]))
s.serve_forever()
' "$work" &
server=$!
for _ in $(seq 1 50); do [ -s "$work/port" ] && break; sleep 0.1; done
port=$(cat "$work/port")
url="http://127.0.0.1:$port"
bad=0
requests() { local n; n=$(grep -c "^$1\$" "$work/requests.log" 2>/dev/null) || true; echo "${n:-0}"; }
report() { # report <name> <ok:0|1> <what was seen>
  if [ "$2" = 0 ]; then echo "OK: $1: $3"; else echo "FAIL: $1: $3"; bad=$((bad + 1)); fi
}

# 1. Test first: the old command, as build-ref.sh had it.
if curl -sS --fail -o "$work/old.b64" "$url/flaky-old?format=TEXT" 2>"$work/old.err"; then
  report "the old command on a twice-503 source fails" 1 "it succeeded"
else
  report "the old command on a twice-503 source fails" 0 "$(head -n 1 "$work/old.err"), after $(requests /flaky-old) request(s)"
fi

# 2. The new helper on the same kind of source, then the unchanged pin check.
if bash "$here/fetch-source.sh" "$url/flaky-new?format=TEXT" "$work/new.b64" 2>"$work/new.err"; then
  base64 -d < "$work/new.b64" > "$work/new.c"
  if out=$(bash "$here/../fetch-pinned.sh" "$work/src/stub.c" "file://$work/new.c" "$size" "$sha" 2>&1); then
    report "a twice-503 source is fetched and accepted" 0 "$(requests /flaky-new) requests; $out"
  else
    report "a twice-503 source is fetched and accepted" 1 "fetched, but refused: $out"
  fi
else
  report "a twice-503 source is fetched and accepted" 1 "fetch-source.sh failed after $(requests /flaky-new) request(s): $(head -n 1 "$work/new.err")"
fi

# 3. The same file against a wrong SHA-256 pin.
wrong=$(printf '%s' "$sha" | tr '0-9a-f' '1-9a-f0')
if [ ! -s "$work/new.c" ]; then
  report "a wrong SHA-256 pin is refused" 1 "no fetched file to check (case 2 did not fetch it)"
elif out=$(bash "$here/../fetch-pinned.sh" "$work/src2/stub.c" "file://$work/new.c" "$size" "$wrong" 2>&1); then
  report "a wrong SHA-256 pin is refused" 1 "accepted: $out"
elif [ -e "$work/src2/stub.c" ]; then
  report "a wrong SHA-256 pin is refused" 1 "refused, but the file was written"
else
  report "a wrong SHA-256 pin is refused" 0 "$(printf '%s\n' "$out" | tail -n 1)"
fi

# 4. A source that never recovers.
if bash "$here/fetch-source.sh" "$url/dead?format=TEXT" "$work/dead.b64" 2>"$work/dead.err"; then
  report "an always-503 source fails" 1 "it succeeded"
else
  n=$(requests /dead)
  [ "$n" = 4 ] && ok=0 || ok=1
  report "an always-503 source fails" "$ok" "after $n requests (predicted 4): $(head -n 1 "$work/dead.err")"
fi

[ "$bad" = 0 ] && echo "OK: every fetch-source case as predicted" || echo "FAIL: $bad case(s) not as predicted"
exit $((bad > 0))
