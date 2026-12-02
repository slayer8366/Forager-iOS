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
# 4. stamp only: a folder fetched for one commit, then a pin naming another commit whose folder is the same tree: only
#    the stamp check can refuse it, and it must, then fetch the new commit.
# 5. commit only: a pin whose commit is an annotated tag's id (40 hex characters, the tag on a commit whose folder is the
#    pinned tree): only the commit check can refuse it, and it must, leaving no folder.
# 6. a .git path: a folder fetched for the real pin, then a file put under a folder named .git inside it: git's tree id
#    cannot see it, so the .git check must refuse the folder and fetch it again.
# Controls 4 and 5 (dispatch 2026-12-01-shared-second-piece-ios, S4) use a repository made here, in <workdir>, so they
# need no Forager commit and do not depend on the pin. Control 6 is S2.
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

# A local repository for controls 4 and 5: commit A holds shared/a.txt; commit B adds a file outside shared/, so shared/
# is the same tree at both; an annotated tag points at A. Fetched over file://, through git's upload-pack, as a remote is.
lg() {
  git -C "$work/local" -c user.name=control -c user.email=control@invalid -c commit.gpgsign=false -c tag.gpgsign=false \
    "$@"
}
git init --quiet "$work/local"
lg config uploadpack.allowFilter true
mkdir -p "$work/local/shared"
echo a > "$work/local/shared/a.txt"
lg add -A && lg commit --quiet -m A
echo b > "$work/local/outside.txt"
lg add -A && lg commit --quiet -m B
lg tag -a tagged -m tag HEAD~1
local_a=$(lg rev-parse HEAD~1)
local_b=$(lg rev-parse HEAD)
local_tag=$(lg rev-parse tagged)
local_tree=$(lg rev-parse HEAD:shared)
pin_for() { printf 'repository=file://%s\ncommit=%s\npath=shared\ntree=%s\n' "$work/local" "$1" "$2"; }
pin_for "$local_a" "$local_tree" > "$work/local-a.pin"
pin_for "$local_b" "$local_tree" > "$work/local-b.pin"
pin_for "$local_tag" "$local_tree" > "$work/local-tag.pin"
echo "the local repository: A $local_a, B $local_b, tag $local_tag, shared/ tree $local_tree at A and at B ($(lg rev-parse HEAD~1:shared))"

echo "== control 4: stamp only (same tree, another commit)"
bash "$fetch" "$work/local-a.pin" "$work/c4/shared" || { echo "FAIL: the control: the local pin A did not fetch"; status=1; }
bash "$fetch" "$work/local-b.pin" "$work/c4/shared" > "$work/c4.out" 2>&1
code=$?
cat "$work/c4.out"
after=$(bash "$fetch" "$work/local-b.pin" "$work/c4/shared" 2>&1 | tail -n 1)
if [ "$code" = 0 ] && grep -q "^REFUSED the folder at .*: its files are the pinned tree, but it was fetched for '.* $local_a shared $local_tree', not '.* $local_b shared $local_tree'; removing it" "$work/c4.out" \
  && grep -q "at $local_b, tree $local_tree, read back from disk .*; fetched" "$work/c4.out" \
  && printf '%s' "$after" | grep -q "at $local_b, tree $local_tree, read back from disk .*present, not fetched again"; then
  echo "OK: the control: a folder fetched for commit A was refused by its stamp alone for commit B, whose folder is the same tree, and B was fetched"
else
  echo "FAIL: the control: a folder fetched for commit A was kept for commit B, or not replaced (exit $code; then: $after)"
  status=1
fi

echo "== control 5: commit only (an annotated tag's id as the commit)"
bash "$fetch" "$work/local-tag.pin" "$work/c5/shared" > "$work/c5.out" 2>&1
code=$?
cat "$work/c5.out"
if [ "$code" != 0 ] && grep -q "^REFUSED: fetched commit $local_a from .*, pinned $local_tag" "$work/c5.out" && [ ! -e "$work/c5/shared" ]; then
  echo "OK: the control: a pin naming a tag, not a commit, was refused by the commit check (exit $code) and left no folder"
else
  echo "FAIL: the control: a pin naming a tag was not refused by the commit check (exit $code; folder present: $([ -e "$work/c5/shared" ] && echo yes || echo no))"
  status=1
fi

echo "== control 6: a path named .git inside the fetched folder"
bash "$fetch" "$pin" "$work/c6/shared" || { echo "FAIL: the control: the real pin did not fetch"; status=1; }
mkdir -p "$work/c6/shared/src/commonMain/kotlin/.git"
printf 'package planted\n\nval planted = 1\n' > "$work/c6/shared/src/commonMain/kotlin/.git/Planted.kt"
bash "$fetch" "$pin" "$work/c6/shared" > "$work/c6.out" 2>&1
code=$?
cat "$work/c6.out"
after=$(bash "$fetch" "$pin" "$work/c6/shared" 2>&1 | tail -n 1)
left=$(find "$work/c6/shared" -iname .git | sed -n 1p)
if [ "$code" = 0 ] && grep -q "^REFUSED the folder at .*: it holds .*/src/commonMain/kotlin/.git, a path named .git" "$work/c6.out" \
  && printf '%s' "$after" | grep -q "tree $real_tree, read back from disk .*present, not fetched again" && [ -z "$left" ]; then
  echo "OK: the control: a folder holding a path named .git was refused and fetched again; no .git path is left"
else
  echo "FAIL: the control: a folder holding a path named .git was kept (exit $code; then: $after; left: ${left:-none})"
  status=1
fi

exit $status
