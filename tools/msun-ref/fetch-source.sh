#!/usr/bin/env bash
# One msun source for build-ref.sh, from android.googlesource.com (docs/audits/2026-12-07-ci-trim-ios.md, part 7).
#
#   tools/msun-ref/fetch-source.sh <url> <out>
#
# The host answered HTTP 503 in five brouter jobs on 2026-12-08, so the download is retried: three more tries, ten seconds
# apart, on any error (--retry-all-errors; curl's plain --retry skips a 503). It only fetches; build-ref.sh decodes the file
# and tools/fetch-pinned.sh refuses it unless its size and SHA-256 match sources.tsv, as before.
set -euo pipefail
url=${1:?usage: fetch-source.sh <url> <out>}
out=${2:?usage: fetch-source.sh <url> <out>}
curl -sS --fail --retry 3 --retry-all-errors --retry-delay 10 -o "$out" "$url"
