#!/usr/bin/env bash
# SPDX-FileCopyrightText: 2027 CrossWalk Data
# SPDX-License-Identifier: Apache-2.0
# Self-test of scripts/next-tag.py and scripts/tag-run.sh against a local bare "origin" in a temporary directory
# (nothing leaves the machine), and a check that tagging is off by default in both workflows.
set -euo pipefail
here="$(cd "$(dirname "$0")/.." && pwd)"
t="$(mktemp -d)"; trap 'rm -rf "$t"' EXIT
nt() { python3 "$here/scripts/next-tag.py" "$@"; }
[ "$(printf '' | nt 20270102)" = registry-20270102-1 ]
[ "$(printf 'registry-20270102-1\nregistry-20270102-3\nregistry-20270101-9\nv1.0\nregistry-20270102-x\n' | nt 20270102)" = registry-20270102-4 ]
if echo | nt 2027-01-02 >/dev/null 2>&1; then echo "expected a bad date to fail"; exit 1; fi

# tag-run.sh: a local bare origin with two manifest commits of run 42 and one of run 7
id() { git -c user.name=t -c user.email=t@localhost "$@"; }
git init -q --bare "$t/origin.git"; git init -q "$t/w"; cd "$t/w"; git checkout -q -b main
git remote add origin "$t/origin.git"
echo a > README; git add -A; id commit -qm base
mkdir manifests; echo 1 > manifests/a-1.json; git add -A; id commit -qm "Manifests of run 42"
echo 1 > manifests/b-1.json; git add -A; id commit -qm "Manifests of run 7"
echo 1 > manifests/c-1.json; git add -A; id commit -qm "Manifests of run 42"
last42="$(git rev-parse HEAD)"; git push -q origin main
day="$(date -u +%Y%m%d)"
out="$(bash "$here/scripts/tag-run.sh" 42 https://example.invalid/runs/42 --dry-run)"
echo "$out" | grep -qx "would tag $last42 as registry-$day-1"
echo "$out" | grep -qx 'manifests/a-1.json'; echo "$out" | grep -qx 'manifests/c-1.json'
if echo "$out" | grep -q 'manifests/b-1.json'; then echo "run 7's manifest in run 42's tag"; exit 1; fi
[ -z "$(git ls-remote --tags origin)" ]   # a dry run pushes nothing
bash "$here/scripts/tag-run.sh" 42 https://example.invalid/runs/42 | grep -qx "tagged $last42 as registry-$day-1"
bash "$here/scripts/tag-run.sh" 7 https://example.invalid/runs/7 | grep -q "as registry-$day-2"
[ "$(git ls-remote --tags origin | grep -c "registry-$day-[0-9]*$")" -eq 2 ]
bash "$here/scripts/tag-run.sh" 99 https://example.invalid/runs/99 | grep -qx 'run 99 committed no manifest: no tag'
cd "$here"

# off by default: both tag inputs default to false; the chain also tags push runs only when the variable says on
python3 - "$here" <<'PY'
import re, sys
here = sys.argv[1]
b = open(f'{here}/.github/workflows/build.yml').read()
c = open(f'{here}/.github/workflows/chain.yml').read()
for text in (b, c):
    m = re.search(r'\n      tag:\n((?:        .*\n)+)', text)
    assert m and 'type: boolean' in m.group(1) and 'default: false' in m.group(1), m and m.group(0)
assert "github.event_name == 'workflow_dispatch' && inputs.tag == true && github.ref == 'refs/heads/main'" in b
assert "(inputs.tag == true || vars.REGISTRY_TAG_RUNS == 'on')" in c
PY
echo "tags self-test ok"
