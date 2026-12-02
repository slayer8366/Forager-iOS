#!/usr/bin/env bash
# The controls of tools/fetch-shared.sh (dispatch 2026-12-01-shared-first-piece-ios, step 2): each shows a gate of the
# fetch failing, or refusing, when it must. Run in CI beside the real fetch, in a folder of its own.
#
#   tools/fetch-shared-controls.sh <pin-file> <workdir>
#
# 1. wrong hash: the real pin with its tree replaced by another tree id, into an empty folder: must exit non-zero with
#    REFUSED and leave no folder.
# 2. stale folder, new pin: a folder fetched for the real pin, then another real pin: the folder must be refused and
#    end holding the new pin's tree.
# 3. stale folder, failed fetch: a folder fetched for the real pin, then the wrong-hash pin: must exit non-zero and
#    leave no folder, so the old copy is not used.
#
# The other pin is Forager f407ab05974ec189b81dad66b5fd00d920dbe945, where :shared was added with no sources, an
# ancestor of the pinned commit; its shared/ tree is e3bb1fb03b626296bb543e577f3063d63d29dac5. Exits 1 unless every
# control behaves.
set -uo pipefail

pin=${1:?usage: fetch-shared-controls.sh <pin-file> <workdir>}
work=${2:?usage: fetch-shared-controls.sh <pin-file> <workdir>}
here=$(cd "$(dirname "$0")" && pwd)
fetch="$here/fetch-shared.sh"
other_commit=f407ab05974ec189b81dad66b5fd00d920dbe945
other_tree=e3bb1fb03b626296bb543e577f3063d63d29dac5

rm -rf "$work"
mkdir -p "$work"
real_tree=$(grep -E '^tree=' "$pin" | cut -d= -f2)
sed -e "s/^tree=.*/tree=$other_tree/" "$pin" > "$work/wrong-tree.pin"
sed -e "s/^commit=.*/commit=$other_commit/" -e "s/^tree=.*/tree=$other_tree/" "$pin" > "$work/other.pin"
status=0

echo "== control 1: wrong hash"
bash "$fetch" "$work/wrong-tree.pin" "$work/c1/shared" > "$work/c1.out" 2>&1
code=$?
cat "$work/c1.out"
if [ "$code" != 0 ] && grep -q '^REFUSED' "$work/c1.out" && [ ! -e "$work/c1/shared" ]; then
  echo "OK: the control: a pin with a wrong tree was refused (exit $code) and left no folder"
else
  echo "FAIL: the control: a pin with a wrong tree was not refused as it must be (exit $code; folder present: $([ -e "$work/c1/shared" ] && echo yes || echo no))"
  status=1
fi

echo "== control 2: stale folder, new pin"
bash "$fetch" "$pin" "$work/c2/shared" || { echo "FAIL: the control: the real pin did not fetch"; status=1; }
bash "$fetch" "$work/other.pin" "$work/c2/shared" > "$work/c2.out" 2>&1
code=$?
cat "$work/c2.out"
after=$(bash "$fetch" "$work/other.pin" "$work/c2/shared" 2>&1 | tail -n 1)
if [ "$code" = 0 ] && grep -q "^REFUSED the folder at .* tree $real_tree, pinned $other_tree" "$work/c2.out" \
  && printf '%s' "$after" | grep -q "tree $other_tree, read back from disk .*present, not fetched again"; then
  echo "OK: the control: a folder fetched for another pin was refused and replaced; it now holds tree $other_tree"
else
  echo "FAIL: the control: a folder fetched for another pin was not refused and replaced (exit $code; then: $after)"
  status=1
fi

echo "== control 3: stale folder, failed fetch"
bash "$fetch" "$pin" "$work/c3/shared" || { echo "FAIL: the control: the real pin did not fetch"; status=1; }
bash "$fetch" "$work/wrong-tree.pin" "$work/c3/shared" > "$work/c3.out" 2>&1
code=$?
cat "$work/c3.out"
if [ "$code" != 0 ] && grep -q "^REFUSED the folder at .* tree $real_tree" "$work/c3.out" && [ ! -e "$work/c3/shared" ]; then
  echo "OK: the control: a folder fetched for another pin was refused and removed when the new pin's fetch failed (exit $code), and nothing was left"
else
  echo "FAIL: the control: a stale folder survived a failed fetch, or the fetch did not fail (exit $code; folder present: $([ -e "$work/c3/shared" ] && echo yes || echo no))"
  status=1
fi

exit $status
