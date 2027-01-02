#!/usr/bin/env bash
# SPDX-FileCopyrightText: 2026 CrossWalk Data
# SPDX-License-Identifier: Apache-2.0
# Self-test of scripts/check-pdi-build-collisions.py: it must pass on this repository and fail on broken copies.
set -euo pipefail
here="$(cd "$(dirname "$0")/.." && pwd)"
t="$(mktemp -d)"; trap 'rm -rf "$t"' EXIT
check() { python3 "$here/scripts/check-pdi-build-collisions.py" "$@" >/dev/null 2>&1; }
check "$here"
fresh() { rm -rf "$t/r"; mkdir "$t/r"; cp -R "$here/ours" "$here/sources.yml" "$here/scripts" "$t/r/"; }
expect_fail() { if "$@"; then echo "expected a failure: $*"; exit 1; fi; }
# a bare version on a Kettle artifact
fresh; sed -i.bak 's/release_version: "10.1.0.0-helix1"/release_version: "10.1.0"/' "$t/r/sources.yml"
expect_fail check "$t/r"
# a legacy four-part version
fresh; python3 -c "import sys; p=sys.argv[1]; s=open(p).read(); open(p,'w').write(s.replace('release_version: \"10.1.0.0-helix1\"','release_version: \"10.1.0.0-3\"',1))" "$t/r/sources.yml"
expect_fail check "$t/r"
# a release candidate version on an ours/ module
fresh; echo 2.0.0-rc.1 > "$t/r/ours/encryption-support/VERSION"
expect_fail check "$t/r"
# an exact match with a made-up pdi-build file list
printf '# header\norg/pentaho/oak-shaded-guava/2.8.0/oak-shaded-guava-2.8.0.pom\t1\tx\t\n' > "$t/files.tsv"
fresh; expect_fail check --published "$t/files.tsv" "$t/r"
printf 'org/pentaho/other/2.8.0/other-2.8.0.pom\t1\tx\t\n' > "$t/files.tsv"
fresh; check --published "$t/files.tsv" "$t/r"
# CWDI-610: kettle-engine at a pdi-build component version fails, at its registry version passes
fresh; python3 -c "import re,sys; p=sys.argv[1]; s=open(p).read(); s2=re.sub(r'(- name: pentaho-kettle-engine\n(?:    .*\n)*?    release_version: )\"10.1.0.0-helix2\"', r'\1\"2.1.0\"', s); assert s2!=s; open(p,'w').write(s2)" "$t/r/sources.yml"
expect_fail check "$t/r"
fresh; grep -A12 'name: pentaho-kettle-engine' "$t/r/sources.yml" | grep -q 'release_version: "10.1.0.0-helix2"'; check "$t/r"
printf 'org/pentaho/di/kettle-engine/2.1.0/kettle-engine-2.1.0.pom\t1\tx\t\n' > "$t/files.tsv"
fresh; mkdir "$t/r/manifests"
echo '{"artifacts": [{"gav": "org.pentaho.di:kettle-engine:2.1.0", "file": "kettle-engine-2.1.0.jar", "sha256": "0"}]}' > "$t/r/manifests/pentaho-kettle-engine-2.1.0.json"
expect_fail check --published "$t/files.tsv" "$t/r"
fresh; mkdir "$t/r/manifests"
echo '{"artifacts": [{"gav": "org.pentaho.di:kettle-engine:10.1.0.0-helix2", "file": "kettle-engine-10.1.0.0-helix2.jar", "sha256": "0"}]}' > "$t/r/manifests/pentaho-kettle-engine-10.1.0.0-helix2.json"
check --published "$t/files.tsv" "$t/r"
echo "check-pdi-build-collisions self-test ok"
