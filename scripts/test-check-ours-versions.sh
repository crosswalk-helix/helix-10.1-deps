#!/usr/bin/env bash
# SPDX-FileCopyrightText: 2026 CrossWalk Data
# SPDX-License-Identifier: Apache-2.0
# Self-test of scripts/check-ours-versions.py: it must pass on this repository and fail on broken copies.
set -euo pipefail
here="$(cd "$(dirname "$0")/.." && pwd)"
check() { python3 "$here/scripts/check-ours-versions.py" "$1" >/dev/null 2>&1; }
t="$(mktemp -d)"; trap 'rm -rf "$t"' EXIT
check "$here"
fresh() { rm -rf "$t/r"; mkdir "$t/r"; cp -R "$here/ours" "$here/sources.yml" "$t/r/"; }
expect_fail() { if check "$t/r"; then echo "expected a failure: $1"; exit 1; fi; }
fresh; rm "$t/r/ours/encryption-support/VERSION"; expect_fail "missing VERSION"
fresh; echo 10.1.0.0 > "$t/r/ours/encryption-support/VERSION"; expect_fail "VERSION differs from release_version"
fresh; echo 2.0.0 > "$t/r/ours/encryption-support/VERSION"; sed -i.bak 's/release_version: "10.1.0.0-helix1"/release_version: "2.0.0"/' "$t/r/sources.yml"; expect_fail "bare number on org.pentaho"
fresh; printf '1.0.0\n2.0.0\n' > "$t/r/ours/nbmdr-compile-stub/VERSION"; expect_fail "two lines"
fresh; sed -i.bak 's#<groupId>com.crosswalkdata</groupId>#<groupId>com.crosswalkdatax</groupId>#' "$t/r/ours/crosswalk-license-api/pom.xml"; expect_fail "bare number on a look-alike group"
echo "check-ours-versions self-test ok"
