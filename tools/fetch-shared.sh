#!/usr/bin/env bash
# Fetches one folder of Forager at a pinned commit and refuses it unless the files on disk are that folder's pinned git
# tree (dispatch 2026-12-01-shared-first-piece-ios; RECORD -234, the owner: "Pin file plus fetch script
# (Recommended)"). Design: docs/audits/2026-12-01-shared-first-piece-ios.md, section 2.
#
#   tools/fetch-shared.sh <pin-file> <dest>
#
# The pin file holds key=value lines (# starts a comment): repository (a git URL), commit and tree (40 lowercase hex
# characters each) and path (the folder inside the repository). <dest> ends up holding exactly that folder's files
# (an empty folder holds no file and is not seen).
#
# - A <dest> already present is kept only if the git tree id of the files on disk equals the pinned tree and the stamp
#   beside it (<dest>.fetched-pin, written after a fetch passes) names this pin. Anything else (a folder fetched for
#   another pin, or edited since) is refused and removed before fetching, so a failed fetch never leaves an old copy.
# - The fetch is git's: the one commit, its trees, and only the file contents under <path>. It is refused unless the
#   fetched commit is the pinned commit and its <path> is the pinned tree, and the files written are checked again by
#   their tree id, from disk, before and after they are moved to <dest>.
# - Git never adds a path with a component named .git, so its tree id cannot see one. Any such path under <dest>, or in
#   the files written, is refused like a wrong tree (dispatch 2026-12-01-shared-second-piece-ios, S2).
# - Every failure exits non-zero with a REFUSED or FAILED line and leaves no <dest>. There is no fallback.
#
# No credential is used: the repository is public. No GNU-only flags, so it runs on the macOS runners too.
set -euo pipefail

pin=${1:?usage: fetch-shared.sh <pin-file> <dest>}
dest=${2:?usage: fetch-shared.sh <pin-file> <dest>}

fail() { echo "FAILED: $*" >&2; exit 1; }
refuse() { echo "REFUSED: $*" >&2; exit 1; }

[ -f "$pin" ] || fail "no pin file $pin"
value() {
  # The value of key $1 in the pin file; exactly one line must carry it.
  local lines
  lines=$(grep -E "^$1=" "$pin" || true)
  [ -n "$lines" ] || fail "the pin file $pin has no '$1=' line"
  [ "$(printf '%s\n' "$lines" | wc -l | tr -d ' ')" = 1 ] || fail "the pin file $pin has more than one '$1=' line"
  printf '%s' "${lines#*=}"
}
repository=$(value repository)
commit=$(value commit)
path=$(value path)
tree=$(value tree)
printf '%s' "$commit" | grep -qE '^[0-9a-f]{40}$' || fail "commit '$commit' in $pin is not 40 lowercase hex characters"
printf '%s' "$tree" | grep -qE '^[0-9a-f]{40}$' || fail "tree '$tree' in $pin is not 40 lowercase hex characters"
case "$path" in ''|/*|*..*) fail "path '$path' in $pin must be a relative folder" ;; esac

# Git's settings are fixed here so the user's or the runner's configuration cannot change what is fetched or hashed.
g() {
  git -c core.autocrlf=false -c core.filemode=true -c core.symlinks=true -c core.excludesFile=/dev/null \
    -c credential.helper= -c advice.detachedHead=false "$@"
}

work=""
cleanup() { if [ -n "$work" ]; then rm -rf "$work"; fi; }
trap cleanup EXIT

# Prints the git tree id of the files under folder $1, computed from disk with a throwaway repository and index.
disk_tree() {
  local d
  d=$(mktemp -d)
  g init --quiet "$d/repo"
  GIT_DIR="$d/repo/.git" GIT_INDEX_FILE="$d/index" GIT_WORK_TREE="$1" g add -A -f .
  GIT_DIR="$d/repo/.git" GIT_INDEX_FILE="$d/index" GIT_WORK_TREE="$1" g write-tree
  rm -rf "$d"
}
file_count() { find "$1" -type f | wc -l | tr -d ' '; }
# Prints the first path under folder $1 named .git in any case (macOS's git also skips .GIT), or nothing. sed reads all
# of find's output, so pipefail never sees a SIGPIPE.
git_path() { find "$1" -iname .git | sed -n 1p; }

# The pin a folder was fetched for, written beside it (outside it, so it is not part of its tree) after a fetch passes.
stamp="$dest.fetched-pin"
want_stamp="$repository $commit $path $tree"
if [ -e "$dest" ]; then
  [ -d "$dest" ] || fail "$dest exists and is not a folder"
  found=$(disk_tree "$dest")
  had=$(cat "$stamp" 2>/dev/null || echo "none")
  dotgit=$(git_path "$dest")
  if [ -z "$dotgit" ] && [ "$found" = "$tree" ] && [ "$had" = "$want_stamp" ]; then
    echo "OK: $dest holds $path/ of $repository at $commit, tree $tree, read back from disk ($(file_count "$dest") files); present, not fetched again"
    exit 0
  fi
  if [ -n "$dotgit" ]; then
    echo "REFUSED the folder at $dest: it holds $dotgit, a path named .git, which git's tree id cannot see; removing it" >&2
  elif [ "$found" != "$tree" ]; then
    echo "REFUSED the folder at $dest: its files are tree $found, pinned $tree (fetched for another pin, or changed since); removing it" >&2
  else
    echo "REFUSED the folder at $dest: its files are the pinned tree, but it was fetched for '$had', not '$want_stamp'; removing it" >&2
  fi
  rm -rf "$dest"
fi
rm -f "$stamp"

parent=$(dirname "$dest")
mkdir -p "$parent"
work=$(mktemp -d "$parent/.fetch-shared.XXXXXX")
g init --quiet "$work/repo"
if ! g -C "$work/repo" fetch --quiet --depth 1 --filter=blob:none --no-tags "$repository" "$commit"; then
  fail "git could not fetch commit $commit from $repository"
fi
got=$(g -C "$work/repo" rev-parse 'FETCH_HEAD^{commit}')
[ "$got" = "$commit" ] || refuse "fetched commit $got from $repository, pinned $commit"
got_tree=$(g -C "$work/repo" rev-parse "FETCH_HEAD:$path" 2>/dev/null || echo "none")
[ "$got_tree" = "$tree" ] || refuse "$path/ at $commit in $repository is tree $got_tree, pinned $tree"

# Only the blobs under $path are downloaded here (the fetch above brought none).
mkdir -p "$work/stage"
g -C "$work/repo" --work-tree="$work/stage" checkout --quiet FETCH_HEAD -- "$path"
staged=$(disk_tree "$work/stage/$path")
[ "$staged" = "$tree" ] || refuse "the files written for $path/ are tree $staged, pinned $tree"
dotgit=$(git_path "$work/stage/$path")
[ -z "$dotgit" ] || refuse "the files written for $path/ hold $dotgit, a path named .git"
mv "$work/stage/$path" "$dest"
final=$(disk_tree "$dest")
dotgit=$(git_path "$dest")
if [ "$final" != "$tree" ] || [ -n "$dotgit" ]; then
  rm -rf "$dest"
  refuse "the files moved to $dest are tree $final, pinned $tree${dotgit:+, and hold $dotgit, a path named .git}; removed"
fi
printf '%s\n' "$want_stamp" > "$stamp"
echo "OK: $dest holds $path/ of $repository at $commit, tree $tree, read back from disk ($(file_count "$dest") files); fetched"
