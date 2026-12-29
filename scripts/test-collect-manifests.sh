#!/usr/bin/env bash
# SPDX-FileCopyrightText: 2026 CrossWalk Data
# SPDX-License-Identifier: Apache-2.0
# Self-test of scripts/collect-manifests.py on made-up build folders.
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
t="$(mktemp -d)"; trap 'rm -rf "$t"' EXIT
mkdir -p "$t/in/manifest-a" "$t/in/manifest-b" "$t/in/manifest-c"
echo '{"name":"a","build":{"release_version":"10.1.0.0-helix1"},"artifacts":[]}' > "$t/in/manifest-a/manifest-a.json"; touch "$t/in/manifest-a/built.ok"
echo '{"name":"b","build":{"release_version":null},"artifacts":[{"gav":"g:x:jar:10.1.0.0-SNAPSHOT"},{"gav":"g:x:pom:10.1.0.0-SNAPSHOT"}]}' > "$t/in/manifest-b/manifest-b.json"; touch "$t/in/manifest-b/built.ok"
echo '{"name":"c","build":{"release_version":"1"},"artifacts":[]}' > "$t/in/manifest-c/manifest-c.json"   # no built.ok: failed build
python3 "$here/collect-manifests.py" "$t/in" "$t/out" >/dev/null
test -f "$t/out/a-10.1.0.0-helix1.json"
test -f "$t/out/b-10.1.0.0-SNAPSHOT.json"
test "$(ls "$t/out" | wc -l)" -eq 2
# two versions in one SNAPSHOT row, or an unsafe name, must fail
echo '{"name":"d","build":{"release_version":null},"artifacts":[{"gav":"g:x:jar:1"},{"gav":"g:y:jar:2"}]}' > "$t/in/manifest-c/manifest-c.json"; touch "$t/in/manifest-c/built.ok"
if python3 "$here/collect-manifests.py" "$t/in" "$t/out2" >/dev/null 2>&1; then echo "expected a failure"; exit 1; fi
echo "collect-manifests self-test ok"
