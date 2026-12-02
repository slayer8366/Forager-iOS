#!/usr/bin/env bash
# Probe B: Forager's database files at d4475197b (pre-main, as the dispatch names it), read-only, into <dest>.
# Forager is public; no credential. Refused unless HEAD is that commit.
set -euo pipefail
dest=${1:?usage: fetch-forager.sh <dest>}
commit=d4475197b0e5378d0dcba12d112cf9f28a863bd2
rm -rf "$dest"
git clone --quiet --filter=blob:none --no-checkout https://github.com/slayer8366/Forager.git "$dest"
git -C "$dest" sparse-checkout set --no-cone \
  /app/schemas/com.zynergylabs.forager.app.data.local.ForagerDatabase/ \
  /app/src/main/java/com/zynergylabs/forager/app/data/local/
git -C "$dest" -c advice.detachedHead=false checkout --quiet "$commit"
got=$(git -C "$dest" rev-parse HEAD)
[ "$got" = "$commit" ] || { echo "REFUSED: Forager HEAD $got, expected $commit"; exit 1; }
echo "OK: Forager at $got"
