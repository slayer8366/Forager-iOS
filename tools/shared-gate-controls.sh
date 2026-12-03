#!/usr/bin/env bash
# The controls of the shared module's gates (dispatch 2026-12-01-shared-second-piece-ios): each feeds a gate a planted
# input it must refuse, and fails unless the gate exits 1 with the FAIL line named for it. Run in shared.yml's Linux
# job after the build, from the repository root.
#
#   tools/shared-gate-controls.sh <workdir> <gradle-log> <android-dir> <compile-task>...
#
# S1  tools/shared-reach.py: (a) app.yml without 'shared/**'; (b) the engine's build script naming :shared; (c) the real
#     build scripts, which name :shared in app/build.gradle.kts from RECORD -269, with brouter.yml's shared/ ignores put back.
# SF2 tools/shared-reach.py again: a positive control (the real tree's scripts, unplanted, pass), and V1 to V7, the seven
#     ways to depend on :shared of the second piece's review, each planted in its own copy and each refused.
# SF-3 (RECORD -255; review 2026-12-02-shared-third-piece-review.md): tools/shared-reach.py once more, brouter.yml's push
#     ignore list reshaped and settings.gradle.kts naming :shared, each in its own copy and each refused: R, the review's
#     reproduction (the list in flow form); Q, the key quoted; I, the key indented differently; G, the shared/ lines
#     written as globs that still cover shared/.
# S5  tools/android-test-names.py on <android-dir> (from tools/fetch-android-tests.sh): (a) a misspelt Android test
#     name in the map; (b) a misspelt Android class.
# S6  tools/shared-tests.py on JUnit XML written here for the map's classes: (a) a mapped test failed on both sides
#     (a red build); (b) skipped on both sides; and a positive control, every test passed on both, which must be OK.
# S7  tools/compile-gate.sh with the given tasks on copies of the real <gradle-log>: (a) the header of
#     :shared:compileTestKotlinJvm marked UP-TO-DATE; (b) that header removed.
# Each planted edit must apply exactly once, or the control is FAIL. Exits 1 unless every control behaves.
set -uo pipefail

work=${1:?usage: shared-gate-controls.sh <workdir> <gradle-log> <android-dir> <compile-task>...}
log=${2:?usage: shared-gate-controls.sh <workdir> <gradle-log> <android-dir> <compile-task>...}
android=${3:?usage: shared-gate-controls.sh <workdir> <gradle-log> <android-dir> <compile-task>...}
shift 3
[ "$#" -gt 0 ] || { echo "usage: shared-gate-controls.sh <workdir> <gradle-log> <android-dir> <compile-task>..."; exit 2; }
here=$(cd "$(dirname "$0")" && pwd)
map=shared/test-map.tsv
rm -rf "$work"
mkdir -p "$work"
status=0

# expect <name> <text> <command...>: the command must exit 1 and print a line that starts "FAIL: " and holds <text>
# (a fixed string, so test names need no escaping).
expect() {
  local name=$1 want=$2 out code line
  shift 2
  out=$("$@" 2>&1)
  code=$?
  printf '%s\n' "$out" | sed 's/^/  /'
  line=$(printf '%s\n' "$out" | grep -E '^FAIL: ' | grep -F -- "$want" | head -n 1)
  if [ "$code" = 1 ] && [ -n "$line" ]; then
    echo "OK: the control '$name' was refused (exit 1): $line"
  else
    echo "FAIL: the control '$name' was not refused as it must be (exit $code; expected a FAIL line holding: $want)"
    status=1
  fi
}

# plant <file> <old> <new>: replaces the one occurrence of <old>; the control is FAIL unless it occurs exactly once.
plant() {
  if python3 -I -c '
import sys
path, old, new = sys.argv[1], sys.argv[2], sys.argv[3]
text = open(path, encoding="utf-8").read()
if text.count(old) != 1:
    print(f"the text to plant occurs {text.count(old)} times in {path}, not once")
    sys.exit(1)
open(path, "w", encoding="utf-8").write(text.replace(old, new))
' "$1" "$2" "$3"; then
    return 0
  fi
  echo "FAIL: the control could not be planted in $1"
  status=1
  return 1
}

nl='
'
rows() { grep -vE '^(#|[[:space:]]*$)' "$map"; }

# copy_tree <dir>: the two workflows, and every tracked *.kts, *.gradle and *.toml outside shared/ at its own path
# (SF2: the gate reads all of them, so a copy of two would hide what it misses).
copy_tree() {
  mkdir -p "$1/.github/workflows"
  cp .github/workflows/app.yml .github/workflows/brouter.yml "$1/.github/workflows/"
  git ls-files -z -- '*.kts' '*.gradle' '*.toml' | while IFS= read -r -d '' f; do
    case $f in shared/*) continue ;; esac
    mkdir -p "$1/$(dirname "$f")"
    cp "$f" "$1/$f"
  done
}

# put_back_ignores <dir>: in a copy, brouter.yml's three shared/ ignore lines as they were before RECORD -269 removed them
# (when :app came to name :shared), after its app.yml line. The S1 (b), S1 (c), SF2 and SF-3 controls read a brouter.yml
# that ignores shared/, the condition the gate refuses; without these lines the real one no longer does.
put_back_ignores() {
  plant "$1/.github/workflows/brouter.yml" "      - '.github/workflows/app.yml'$nl" \
    "      - '.github/workflows/app.yml'$nl      - 'shared/src/**'$nl      - 'shared/forager.pin'$nl      - 'shared/test-map.tsv'$nl"
}

# expect_at <name> <file> <command...>: as expect, and the FAIL line must start "FAIL: <file>:" and say it names :shared.
expect_at() {
  local name=$1 file=$2 out code line
  shift 2
  out=$("$@" 2>&1)
  code=$?
  printf '%s\n' "$out" | sed 's/^/  /'
  line=$(printf '%s\n' "$out" | grep -F -- "FAIL: $file:" | grep -F -- " names :shared while brouter.yml ignores" | head -n 1)
  if [ "$code" = 1 ] && [ -n "$line" ]; then
    echo "OK: the control '$name' was refused (exit 1): $line"
  else
    echo "FAIL: the control '$name' was not refused as it must be (exit $code; expected a FAIL line naming $file and :shared)"
    status=1
  fi
}

echo "== S1 (a): app.yml without 'shared/**'"
copy_tree "$work/s1a"
if plant "$work/s1a/.github/workflows/app.yml" "      - 'shared/**'$nl" ""; then
  expect "S1 app.yml without shared/**" "app.yml: push paths do not list 'shared/**'" python3 -I "$here/shared-reach.py" "$work/s1a"
fi

echo "== S1 (b): the engine's build script names :shared"
copy_tree "$work/s1b"
put_back_ignores "$work/s1b"
printf '\ndependencies { "commonMainImplementation"(project(":shared")) }\n' >> "$work/s1b/brouter/build.gradle.kts"
# expect_at, so the refusal must name the planted brouter/build.gradle.kts, not app/build.gradle.kts (RECORD -269).
expect_at "S1 the engine depends on :shared" brouter/build.gradle.kts python3 -I "$here/shared-reach.py" "$work/s1b"

echo "== S1 (c): the real tree's build scripts (app/build.gradle.kts names :shared), brouter.yml's shared/ ignores put back"
copy_tree "$work/s1c"
if put_back_ignores "$work/s1c"; then
  expect_at "S1 the shared/ ignores put back" app/build.gradle.kts python3 -I "$here/shared-reach.py" "$work/s1c"
fi

echo "== SF2 positive: a copy of the real tree's build scripts, unplanted, passes"
copy_tree "$work/sf2p"
out=$(python3 -I "$here/shared-reach.py" "$work/sf2p" 2>&1)
code=$?
printf '%s\n' "$out" | sed 's/^/  /'
if [ "$code" = 0 ] && printf '%s\n' "$out" | grep -q '^OK: '; then
  echo "OK: the SF2 positive control: the unplanted copy passed (exit 0)"
else
  echo "FAIL: the SF2 positive control: the unplanted copy did not pass (exit $code)"
  status=1
fi

# sf2 <name> <file> <text>: appends <text> to <file> (created if absent) in a fresh copy; the gate must refuse it there.
sf2() {
  copy_tree "$work/$1"
  put_back_ignores "$work/$1"
  mkdir -p "$(dirname "$work/$1/$2")"
  printf '\n%s\n' "$3" >> "$work/$1/$2"
  expect_at "$1" "$2" python3 -I "$here/shared-reach.py" "$work/$1"
}
# SF2 (dispatch 2026-12-02-shared-third-piece-ios): the review's seven ways to depend on :shared, each in its own copy.
echo "== SF2 V1: project(\":shared\") in app/build.gradle.kts"
sf2 V1 app/build.gradle.kts 'dependencies { "commonMainImplementation"(project(":shared")) }'
echo "== SF2 V2: project(path = \":shared\") in settings.gradle.kts"
sf2 V2 settings.gradle.kts 'gradle.beforeProject { if (path == ":brouter") dependencies.add("commonMainImplementation", project(path = ":shared")) }'
echo "== SF2 V3: projects.shared in a new brouter/engine-deps.gradle.kts"
sf2 V3 brouter/engine-deps.gradle.kts 'dependencies { "commonMainImplementation"(projects.shared) }'
echo "== SF2 V4: project(\":shared:x\") in brouter/build.gradle.kts"
sf2 V4 brouter/build.gradle.kts 'dependencies { "commonMainImplementation"(project(":shared:x")) }'
echo "== SF2 V5: project(\":\" + \"shared\") in brouter/build.gradle.kts"
sf2 V5 brouter/build.gradle.kts 'dependencies { "commonMainImplementation"(project(":" + "shared")) }'
echo "== SF2 V6: project(\":sh\" + \"ared\") across two lines in a new Groovy gradle/engine.gradle"
sf2 V6 gradle/engine.gradle 'dependencies { commonMainImplementation project(":sh" +
    "ared") }'
echo "== SF2 V7: a file dependency on a shared/ jar in brouter/build.gradle.kts"
sf2 V7 brouter/build.gradle.kts 'dependencies { "commonMainImplementation"(files("../shared/build/libs/x.jar")) }'

# sf3 <name> <want> <python-regex> <replacement>: in a fresh copy, brouter.yml's text matching <python-regex> (exactly
# once, or the control is FAIL) becomes <replacement>, and settings.gradle.kts gets a line naming :shared. The gate must
# refuse it: with a FAIL line holding <want> if given, else (expect_at) one naming settings.gradle.kts and :shared.
sf3() {
  copy_tree "$work/$1"
  put_back_ignores "$work/$1"
  if python3 -I -c '
import re, sys
path, pattern, new = sys.argv[1], sys.argv[2], sys.argv[3]
text = open(path, encoding="utf-8").read()
found = len(re.findall(pattern, text, flags=re.M | re.S))
if found != 1:
    print(f"the text to plant matches {found} times in {path}, not once")
    sys.exit(1)
open(path, "w", encoding="utf-8").write(re.sub(pattern, lambda m: new, text, flags=re.M | re.S))
' "$work/$1/.github/workflows/brouter.yml" "$3" "$4"; then
    printf '\nval a = project(":shared")\n' >> "$work/$1/settings.gradle.kts"
    if [ -n "$2" ]; then
      expect "$1" "$2" python3 -I "$here/shared-reach.py" "$work/$1"
    else
      expect_at "$1" settings.gradle.kts python3 -I "$here/shared-reach.py" "$work/$1"
    fi
  else
    echo "FAIL: the control could not be planted in $work/$1/.github/workflows/brouter.yml"
    status=1
  fi
}
echo "== SF-3 R: the review's reproduction, brouter.yml's push paths-ignore in flow form, settings.gradle.kts naming :shared"
sf3 SF3-R "brouter.yml: the gate cannot read" '^    paths-ignore:\n.*?(?=^  pull_request:)' "    paths-ignore: ['docs/**', 'shared/src/**']$nl"
echo "== SF-3 Q: the key quoted, 'paths-ignore':"
sf3 SF3-Q "brouter.yml: the gate cannot read" '^    paths-ignore:$' "    'paths-ignore':"
echo "== SF-3 I: the key indented six spaces, as its entries"
sf3 SF3-I "brouter.yml: the gate cannot read" '^    paths-ignore:$' "      paths-ignore:"
echo "== SF-3 G: the three shared/ lines written as globs that still cover shared/"
sf3 SF3-G "" "^      - 'shared/src/\*\*'\n      - 'shared/forager.pin'\n      - 'shared/test-map.tsv'\n" \
  "      - '*/src/**'$nl      - '*/forager.pin'$nl      - '*/test-map.tsv'$nl"

echo "== S5 (a): a misspelt Android test name in the map"
cp "$map" "$work/s5a.tsv"
first=$(rows | head -n 1 | cut -f2)
if plant "$work/s5a.tsv" "	$first	" "	${first}x	"; then
  expect "S5 misspelt name" " / ${first}x is not an @Test in Forager's file at " \
    python3 -I "$here/android-test-names.py" "$work/s5a.tsv" "$android"
fi

echo "== S5 (b): a misspelt Android class in the map"
cp "$map" "$work/s5b.tsv"
line1=$(rows | head -n 1)
cls=$(printf '%s' "$line1" | cut -f1)
if plant "$work/s5b.tsv" "$line1" "${cls}x	${line1#*	}"; then
  expect "S5 misspelt class" "${cls}x: no Android test file" python3 -I "$here/android-test-names.py" "$work/s5b.tsv" "$android"
fi

# results <dir> <outcome-of-the-first-row>: JUnit XML for every class_here in the map, every test passed except the
# first row's, with the target suffixes the Kotlin plugin adds.
results() {
  python3 -I -c '
import pathlib, sys
from xml.sax.saxutils import quoteattr
rows = [l.split("\t") for l in open(sys.argv[1], encoding="utf-8").read().splitlines() if l.strip() and not l.startswith("#")]
out, first = pathlib.Path(sys.argv[2]), sys.argv[3]
for side, suffix in (("jvm", "[jvm]"), ("ios", "[iosSimulatorArm64]")):
    (out / side).mkdir(parents=True, exist_ok=True)
    for cls in sorted({r[2] for r in rows}):
        cases = []
        for r in (x for x in rows if x[2] == cls):
            body = ""
            if r == rows[0] and first == "failed":
                body = "<failure message=\"planted\">planted</failure>"
            elif r == rows[0] and first == "skipped":
                body = "<skipped/>"
            cases.append(f"<testcase name={quoteattr(r[3] + suffix)} classname={quoteattr(cls)}>{body}</testcase>")
        (out / side / f"TEST-{cls}.xml").write_text(
            f"<?xml version=\"1.0\"?><testsuite name={quoteattr(cls)} tests=\"{len(cases)}\">" + "".join(cases)
            + "</testsuite>", encoding="utf-8")
' "$map" "$1" "$2"
}
test1=$(rows | head -n 1 | cut -f4)

echo "== S6 positive: every mapped test passed on both sides"
results "$work/s6p" passed
out=$(python3 -I "$here/shared-tests.py" "$map" "$work/s6p/jvm" "$work/s6p/ios" 2>&1)
code=$?
printf '%s\n' "$out" | sed 's/^/  /'
if [ "$code" = 0 ] && printf '%s\n' "$out" | grep -q '^OK: the [0-9]* mapped tests ran and passed'; then
  echo "OK: the positive control: every mapped test passed on both sides, and the comparison printed OK"
else
  echo "FAIL: the positive control: every mapped test passed on both sides, and the comparison did not print OK (exit $code)"
  status=1
fi

echo "== S6 (a): a mapped test failed on both sides (a red build)"
results "$work/s6a" failed
expect "S6 failed on both sides" " / $test1: JVM failed, iOS simulator failed; both must have passed" \
  python3 -I "$here/shared-tests.py" "$map" "$work/s6a/jvm" "$work/s6a/ios"

echo "== S6 (b): a mapped test skipped on both sides"
results "$work/s6b" skipped
expect "S6 skipped on both sides" " / $test1: JVM skipped, iOS simulator skipped; both must have passed" \
  python3 -I "$here/shared-tests.py" "$map" "$work/s6b/jvm" "$work/s6b/ios"

echo "== S7 (a): the test compile's header marked UP-TO-DATE"
cp "$log" "$work/s7a.log"
if plant "$work/s7a.log" "> Task :shared:compileTestKotlinJvm$nl" "> Task :shared:compileTestKotlinJvm UP-TO-DATE$nl"; then
  expect "S7 test compile UP-TO-DATE" \
    ":shared:compileTestKotlinJvm did not run here: '> Task :shared:compileTestKotlinJvm UP-TO-DATE'" \
    bash "$here/compile-gate.sh" "$work/s7a.log" "$@"
fi

echo "== S7 (b): the test compile's header removed"
cp "$log" "$work/s7b.log"
if plant "$work/s7b.log" "> Task :shared:compileTestKotlinJvm$nl" ""; then
  expect "S7 test compile absent" "no header for :shared:compileTestKotlinJvm" bash "$here/compile-gate.sh" "$work/s7b.log" "$@"
fi

if [ "$status" = 0 ]; then echo "OK: every control of the S1, SF2, SF-3, S5, S6 and S7 gates behaved"; else echo "FAIL: the gates' controls"; fi
exit $status
