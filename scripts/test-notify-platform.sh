#!/usr/bin/env bash
# SPDX-FileCopyrightText: 2027 CrossWalk Data
# SPDX-License-Identifier: Apache-2.0
# Self-test of scripts/notify-platform.py on a scratch repository with made-up manifests. No token is set and every
# proxy points at a closed port, so nothing can leave the machine.
set -euo pipefail
here="$(cd "$(dirname "$0")/.." && pwd)"
t="$(mktemp -d)"; trap 'rm -rf "$t"' EXIT
export https_proxy=http://127.0.0.1:9 HTTPS_PROXY=http://127.0.0.1:9 http_proxy=http://127.0.0.1:9
unset HELIX_DISPATCH_TOKEN GITHUB_STEP_SUMMARY
n() { python3 "$here/scripts/notify-platform.py" --pins "$t/pins.txt" "$@"; }
id() { git -c user.name=t -c user.email=t@localhost "$@"; }
s1=$(printf 'a%.0s' {1..64}); s2=$(printf 'b%.0s' {1..64}); s3=$(printf 'c%.0s' {1..64}); s4=$(printf 'd%.0s' {1..64})
cat > "$t/pins.txt" <<EOF
# comment
pentaho-kettle:kettle-core:10.1.0.0-helix2  $s4
pentaho-kettle:kettle-core:10.1.0.0-helix2:tests  $s4
org.pentaho:pentaho-metadata:10.1.0.0-helix1  $s2
EOF
git init -q --bare "$t/origin.git"; git init -q "$t/w"; cd "$t/w"; git checkout -q -b main; git remote add origin "$t/origin.git"
echo a > README; git add -A; id commit -qm base
mkdir manifests
cat > manifests/pentaho-kettle-engine-10.1.0.0-helix3.json <<EOF
{"name": "pentaho-kettle-engine", "build": {"release_version": "10.1.0.0-helix3"}, "artifacts": [
 {"gav": "pentaho-kettle:kettle-core:10.1.0.0-helix3", "file": "kettle-core-10.1.0.0-helix3.jar", "sha256": "$s1"},
 {"gav": "pentaho-kettle:kettle-core:10.1.0.0-helix3", "file": "kettle-core-10.1.0.0-helix3-tests.jar", "sha256": "$s2"},
 {"gav": "pentaho-kettle:kettle-core:10.1.0.0-helix3", "file": "kettle-core-10.1.0.0-helix3-sources.jar", "sha256": "$s3"},
 {"gav": "pentaho-kettle:kettle-core:10.1.0.0-helix3", "file": "kettle-core-10.1.0.0-helix3.pom", "sha256": "$s3"},
 {"gav": "pentaho-kettle:kettle-new:jar:10.1.0.0-helix3", "file": "kettle-new-10.1.0.0-helix3.jar", "sha256": "$s3"}]}
EOF
git add -A; id commit -qm "Manifests of run 11"
cat > manifests/pentaho-reporting-libraries-10.1.0.0-SNAPSHOT.json <<EOF
{"name": "pentaho-reporting-libraries", "build": {"release_version": null}, "artifacts": [
 {"gav": "org.pentaho.reporting.library:libbase:10.1.0.0-SNAPSHOT", "file": "libbase-10.1.0.0-SNAPSHOT.jar", "sha256": "$s1"}]}
EOF
git add -A; id commit -qm "Manifests of run 12"
cat > manifests/pentaho-metadata-10.1.0.0-helix1.json <<EOF
{"name": "pentaho-metadata", "build": {"release_version": "10.1.0.0-helix1"}, "artifacts": [
 {"gav": "org.pentaho:pentaho-metadata:10.1.0.0-helix1", "file": "pentaho-metadata-10.1.0.0-helix1.jar", "sha256": "$s2"}]}
EOF
git add -A; id commit -qm "Manifests of run 11"
git push -q origin main; git fetch -q origin

# dry run: release manifests of run 11 only; jars and test jars, no sources or poms; compared with today's pins
out="$(n --dry-run 11 https://example.invalid/runs/11)"
echo "$out" | grep -qx "pentaho-kettle:kettle-core:10.1.0.0-helix3  $s1   # was 10.1.0.0-helix2"
echo "$out" | grep -qx "pentaho-kettle:kettle-core:10.1.0.0-helix3:tests  $s2   # was 10.1.0.0-helix2"
echo "$out" | grep -qx "pentaho-kettle:kettle-new:10.1.0.0-helix3  $s3   # new pin"
echo "$out" | grep -qx "org.pentaho:pentaho-metadata:10.1.0.0-helix1  $s2   # unchanged"
if echo "$out" | grep -q 'sources\|libbase\|\.pom'; then echo "sources, poms or SNAPSHOTs listed"; exit 1; fi
echo "$out" | grep -q '^dry run, would send: .*"event_type": "helix-10.1-deps-published"'
echo "$out" | grep -q '"manifests": \["manifests/pentaho-kettle-engine-10.1.0.0-helix3.json", "manifests/pentaho-metadata-10.1.0.0-helix1.json"\]'
# no token: the manual path is printed, the step succeeds, nothing is sent
export GITHUB_STEP_SUMMARY="$t/summary.md"
out="$(n 11 https://example.invalid/runs/11)"
echo "$out" | grep -q '::notice::HELIX_DISPATCH_TOKEN is not set'
grep -q 'Manual path' "$t/summary.md"; grep -q "kettle-core:10.1.0.0-helix3  $s1" "$t/summary.md"
# a SNAPSHOT-only run and a run with no manifest ask for nothing
n 12 https://example.invalid/runs/12 | grep -qx 'Run 12 published no release version: no pin bump.'
n 99 https://example.invalid/runs/99 | grep -qx 'Run 99 committed no manifest: no pin bump.'
cd "$here"
echo "notify-platform self-test ok"
