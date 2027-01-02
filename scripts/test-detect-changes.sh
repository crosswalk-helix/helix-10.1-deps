#!/usr/bin/env bash
# SPDX-FileCopyrightText: 2027 CrossWalk Data
# SPDX-License-Identifier: Apache-2.0
# Self-test of scripts/detect-changes.py on a scratch git copy of this repository's sources.yml, patches/ and ours/,
# and a check that the chain has one job per stage, in the script's order.
set -euo pipefail
here="$(cd "$(dirname "$0")/.." && pwd)"
t="$(mktemp -d)"; trap 'rm -rf "$t"' EXIT
r="$t/r"
g() { git -C "$r" "$@"; }
plan() { python3 "$here/scripts/detect-changes.py" --root "$r" "$@" 2>"$t/why" | sed -n 's/^plan=//p'; }
# the rows the plan builds, "stage:name" sorted
built() { plan "$@" | python3 -c 'import json,sys; p=json.load(sys.stdin); print(" ".join(sorted(f"{s}:{n}" for s,v in p.items() for n in v.split())))'; }
expect() { local want="$1"; shift; local got; got="$(built "$@")"
  if [ "$got" != "$want" ]; then echo "expected [$want], got [$got] for: $*"; cat "$t/why"; exit 1; fi; }
edit() { python3 - "$r/$1" "$2" "$3" <<'PY'
import sys; p, a, b = sys.argv[1:]; s = open(p).read(); assert a in s, a; open(p, 'w').write(s.replace(a, b, 1))
PY
}
fresh() {
  rm -rf "$r"; mkdir "$r"; cp -R "$here/ours" "$here/patches" "$here/sources.yml" "$here/versions.lock" "$here/README.md" "$r/"
  g init -q; g add -A; g -c user.name=t -c user.email=t@localhost commit -qm base; base="$(g rev-parse HEAD)"
}
commit() { g add -A; g -c user.name=t -c user.email=t@localhost commit -qm change; }

# one row changed: that row only
fresh; edit sources.yml "commit: d61ff8b8d30f02c6b425cab85a67368947767600" "commit: 1111111111111111111111111111111111111111"; commit
expect "2:pentaho-mongo-utils" diff "$base" HEAD
# a patch changed: its row only
fresh; echo "# x" >> "$r/patches/pentaho-modeler.patch"; commit
expect "9:pentaho-modeler" diff "$base" HEAD
# an ours/ module changed: its row only
fresh; echo "// x" >> "$r/ours/nbmdr-compile-stub/src/main/java/org/netbeans/mdr/NBMDRepositoryImpl.java"; commit
expect "3:nbmdr-compile-stub" diff "$base" HEAD
# README only, patches/README.md, a comment, a stage move, an exception text or a needs line: nothing
fresh; echo x >> "$r/README.md"; echo x > "$r/patches/README.md"; edit sources.yml "# stage 0: build plugins" "# stage 0 (edited): build plugins"
edit sources.yml 'stage: 5' 'stage: 6'; edit sources.yml '(reviewer exception)"' '(reviewer exception, edited)"'; commit
expect "" diff "$base" HEAD
grep -q 'nothing to build' "$t/why"
# a new row builds; a removed row builds nothing
fresh; python3 - "$r/sources.yml" <<'PY'
import sys; p = sys.argv[1]; s = open(p).read()
i = s.index('  - name: pentaho-reportwizard-core'); j = s.index('  - name:', i + 1)
s = s[:i] + s[j:]   # removed
s += '  - name: brand-new\n    stage: 7\n    repository: pentaho/brand-new\n    ref: "10.1"\n    commit: abc\n    modules: ""\n    jdk: "11"\n'
open(p, 'w').write(s)
PY
commit
expect "7:brand-new" diff "$base" HEAD
# dependents: a SNAPSHOT row that needs a changed row is rebuilt, a release row is reported and left out
fresh; edit sources.yml 'modules: ":flute,:libbase,:libcss,:libdocbundle,:libfonts,:libformat,:libformula,:libloader,:libpixie,' 'needs: "pentaho-commons-json"
    modules: ":flute,:libbase,:libcss,:libdocbundle,:libfonts,:libformat,:libformula,:libloader,:libpixie,'
g add -A; g -c user.name=t -c user.email=t@localhost commit -qm needs; base="$(g rev-parse HEAD)"
expect "" diff "$base" HEAD
edit sources.yml "commit: 0d6f90380a20b39a8276ad37c27bee08552bd97e" "commit: 2222222222222222222222222222222222222222"
echo "# x" >> "$r/patches/pentaho-platform-helix-10.1.patch" 2>/dev/null || true; commit
expect "2:pentaho-commons-json 3:pentaho-reporting-libraries 8:pentaho-platform-helix-10.1" diff "$base" HEAD
grep -q 'pentaho-modeler .*release version (not rebuilt)' "$t/why"
# the metaverse rows changed in one push build in three stages, one after the other, never side by side
fresh; for f in pentaho-metaverse pentaho-metaverse-core pentaho-metaverse-plugin; do echo "# x" >> "$r/patches/$f.patch"; done; commit
expect "4:pentaho-metaverse 4b:pentaho-metaverse-core 4c:pentaho-metaverse-plugin" diff "$base" HEAD
# the manual path: named rows, with their dependents
fresh; expect "3:nbmdr-compile-stub" rows "nbmdr-compile-stub"
grep -q 'pentaho-metadata .*not rebuilt' "$t/why"
if plan rows "no-such-row" >/dev/null 2>&1; then echo "expected an unknown row to fail"; exit 1; fi
# a push with no usable base fails with a message instead of guessing
fresh; if plan diff 0000000000000000000000000000000000000000 HEAD >/dev/null 2>&1; then echo "expected a zero base to fail"; exit 1; fi
# needs must point to an earlier stage; a stage the chain does not know fails
fresh; edit sources.yml 'needs: "nbmdr-compile-stub"' 'needs: "pentaho-modeler"'; if plan rows "mondrian" >/dev/null 2>&1; then echo "expected a later-stage need to fail"; exit 1; fi
fresh; edit sources.yml 'stage: 9' 'stage: 10'; if plan rows "mondrian" >/dev/null 2>&1; then echo "expected an unknown stage to fail"; exit 1; fi

# the chain: one job per stage, in the script's order, each needing the one before
python3 - "$here" <<'PY'
import re, subprocess, sys
here = sys.argv[1]
stages = subprocess.run(['python3', f'{here}/scripts/detect-changes.py', 'stages'], capture_output=True, text=True).stdout.split()
chain = open(f'{here}/.github/workflows/chain.yml').read()
jobs = re.findall(r'^  stage-(\S+):\n    needs: \[([^\]]*)\]', chain, re.M)
assert [j for j, _ in jobs] == stages, (jobs, stages)
for i, (s, needs) in enumerate(jobs):
    want = ['detect', 'approve'] + ([f'stage-{stages[i-1]}'] if i else [])
    assert [n.strip() for n in needs.split(',')] == want, (s, needs)
    assert f"stage: \"{s}\"" in chain and f"plan)['{s}']" in chain, s
# the publish gate: one job in the release environment, and every stage waits for its success
assert re.search(r'^  approve:\n    needs: detect\n(?:    .*\n)*?    environment: release\n', chain, re.M), 'no approve job in release'
for s in stages:
    block = chain.split(f'\n  stage-{s}:\n', 1)[1].split('\n\n', 1)[0]
    assert "needs.approve.result == 'success'" in block, s
assert chain.count('environment:') == 1
build = open(f'{here}/.github/workflows/build.yml').read()
assert 'workflow_dispatch:' in build and 'only:' in build and 'workflow_call:' in build
PY
echo "detect-changes self-test ok"
